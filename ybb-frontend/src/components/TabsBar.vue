<template>
  <div v-if="tabs.length" class="tabs-bar">
    <div
      v-for="tab in tabs"
      :key="tab.path"
      class="tab"
      :class="{ active: tab.path === route.path }"
      @click="go(tab.path)"
      @contextmenu.prevent.stop="openMenu($event, tab)"
    >
      <span v-if="getTabIcon(tab)" class="tab-icon">{{ getTabIcon(tab) }}</span>
      <span class="tab-text">{{ tab.title }}</span>
      <span class="tab-close" title="关闭" @click.stop="close(tab)">×</span>
    </div>
  </div>

  <Teleport to="body">
    <div
      v-if="menu.visible"
      class="tab-menu"
      :style="{ left: `${menu.x}px`, top: `${menu.y}px` }"
      @click.stop
      @contextmenu.prevent
    >
      <div class="tab-menu-item" @click="doRefresh">
        <icon-refresh />
        <span>刷新</span>
      </div>
      <div class="tab-menu-item" @click="doClose">
        <icon-close />
        <span>关闭标签</span>
      </div>
      <div
        class="tab-menu-item"
        :class="{ disabled: tabs.length <= 1 }"
        @click="doCloseOthers"
      >
        <icon-close-circle />
        <span>关闭其他标签</span>
      </div>
      <div class="tab-menu-divider"></div>
      <div class="tab-menu-item" @click="doMaximize">
        <icon-fullscreen />
        <span>{{ isFullscreen ? '退出全屏' : '最大化' }}</span>
      </div>
      <div class="tab-menu-item" @click="doOpenWindow">
        <icon-launch />
        <span>在新窗口中打开</span>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  IconClose,
  IconCloseCircle,
  IconFullscreen,
  IconLaunch,
  IconRefresh
} from '@arco-design/web-vue/es/icon'
import { authState } from '@/stores/auth'
import { flattenMenus } from '@/utils/format'

const props = defineProps({
  zone: { type: String, required: true }
})

const route = useRoute()
const router = useRouter()

const storageKey = `ybb:tabs:${props.zone}`
const homePath = props.zone === 'platform' ? '/platform/tenants' : '/app'

const tabs = ref(loadTabs())
const menu = reactive({ visible: false, x: 0, y: 0, tab: null })
const isFullscreen = ref(false)

function loadTabs() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(storageKey) || '[]')
    return Array.isArray(saved) ? saved : []
  } catch (e) {
    return []
  }
}

watch(
  () => route.path,
  (path) => {
    if (!path || path === '/app/empty') return
    addTab(path)
  },
  { immediate: true }
)

watch(
  tabs,
  (value) => {
    sessionStorage.setItem(storageKey, JSON.stringify(value))
  },
  { deep: true }
)

onMounted(() => {
  document.addEventListener('click', closeMenu)
  document.addEventListener('contextmenu', closeMenu)
  document.addEventListener('keydown', onKeydown)
  document.addEventListener('fullscreenchange', onFullscreenChange)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', closeMenu)
  document.removeEventListener('contextmenu', closeMenu)
  document.removeEventListener('keydown', onKeydown)
  document.removeEventListener('fullscreenchange', onFullscreenChange)
})

function onKeydown(event) {
  if (event.key === 'Escape') closeMenu()
}

function onFullscreenChange() {
  isFullscreen.value = !!document.fullscreenElement
}

function resolveMenu(path) {
  const menus = flattenMenus(authState.profile?.menus || [])
  return menus.find((menu) => menu.routePath === path) || null
}

function getTabIcon(tab) {
  if (tab.icon) return tab.icon
  if (tab.path === '/app/system/message') return '🔔'
  const menu = resolveMenu(tab.path)
  if (menu?.icon) return menu.icon
  if (tab.path === route.path && route.meta.icon) return route.meta.icon
  return ''
}

function addTab(path) {
  if (tabs.value.some((tab) => tab.path === path)) return
  const menu = resolveMenu(path)
  tabs.value.push({
    path,
    title: menu?.menuName || route.meta.title || '功能页面',
    icon: menu?.icon || route.meta.icon || (path === '/app/system/message' ? '🔔' : '')
  })
}

function go(path) {
  if (path !== route.path) {
    router.push(path)
  }
}

function close(tab) {
  const index = tabs.value.findIndex((item) => item.path === tab.path)
  if (index < 0) return
  tabs.value.splice(index, 1)
  if (route.path === tab.path) {
    const next = tabs.value[index] || tabs.value[index - 1]
    router.push(next ? next.path : homePath)
  }
}

function openMenu(event, tab) {
  const width = 176
  const height = 214
  menu.visible = true
  menu.tab = tab
  menu.x = Math.max(8, Math.min(event.clientX, window.innerWidth - width - 8))
  menu.y = Math.max(8, Math.min(event.clientY, window.innerHeight - height - 8))
}

function closeMenu() {
  menu.visible = false
}

async function doRefresh() {
  const tab = menu.tab
  closeMenu()
  if (!tab) return
  if (route.path !== tab.path) {
    await router.push(tab.path)
  }
  window.location.reload()
}

function doClose() {
  const tab = menu.tab
  closeMenu()
  if (tab) close(tab)
}

function doCloseOthers() {
  const tab = menu.tab
  closeMenu()
  if (!tab || tabs.value.length <= 1) return
  tabs.value = tabs.value.filter((item) => item.path === tab.path)
  if (route.path !== tab.path) {
    router.push(tab.path)
  }
}

async function doMaximize() {
  closeMenu()
  if (document.fullscreenElement) {
    await document.exitFullscreen()
  } else {
    await document.documentElement.requestFullscreen().catch(() => {})
  }
}

function doOpenWindow() {
  const tab = menu.tab
  closeMenu()
  if (!tab) return
  const href = router.resolve(tab.path).href
  window.open(`${window.location.origin}${href}`, '_blank')
}
</script>

<style scoped>
.tabs-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 6px;
  overflow-x: auto;
  scrollbar-width: none;
}

.tabs-bar::-webkit-scrollbar {
  display: none;
}

.tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex: none;
  padding: 5px 9px 5px 10px;
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
  background: var(--bg-surface);
  color: var(--text-muted);
  font-size: 12px;
  font-family: inherit;
  cursor: pointer;
  white-space: nowrap;
  user-select: none;
  transition: all 0.15s ease;
}

.tab:hover {
  border-color: var(--accent-border);
  color: var(--accent-primary);
}

.tab.active {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-primary);
  font-weight: 600;
}

.tab-icon {
  font-size: 12px;
  line-height: 1;
}

.tab-text {
  line-height: 1;
}

.tab-close {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  line-height: 1;
  color: var(--border-strong);
  cursor: pointer;
  transition: all 0.15s ease;
}

.tab-close:hover {
  background: var(--border-subtle);
  color: var(--status-danger);
}

/* 右键菜单 */
.tab-menu {
  position: fixed;
  z-index: 3000;
  width: 168px;
  padding: 5px;
  background: var(--bg-surface);
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
  box-shadow: 0 10px 30px -8px rgba(15, 23, 42, 0.25);
  animation: menu-in 0.12s ease;
}

@keyframes menu-in {
  from {
    opacity: 0;
    transform: translateY(-4px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.tab-menu-item {
  display: flex;
  align-items: center;
  gap: 9px;
  height: 32px;
  padding: 0 9px;
  border-radius: 6px;
  font-size: 13px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.15s ease;
}

.tab-menu-item:hover {
  background: var(--bg-subtle);
  color: var(--accent-primary);
}

.tab-menu-item .arco-icon {
  font-size: 14px;
  color: var(--text-muted);
}

.tab-menu-item:hover .arco-icon {
  color: var(--accent-primary);
}

.tab-menu-item.disabled {
  color: var(--border-strong);
  cursor: not-allowed;
}

.tab-menu-item.disabled:hover {
  background: transparent;
  color: var(--border-strong);
}

.tab-menu-item.disabled:hover .arco-icon {
  color: var(--border-strong);
}

.tab-menu-divider {
  height: 1px;
  margin: 4px 6px;
  background: var(--border-subtle);
}
</style>
