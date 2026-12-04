<template>
  <div
    class="broadcast-bar"
    :class="{ collapsed }"
    @mouseenter="stopTimer"
    @mouseleave="startTimer"
  >
    <button
      type="button"
      class="broadcast-icon"
      :title="collapsed ? '展开播报' : '收起播报'"
      @click="toggle"
    >
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
        <path d="m3 11 18-5v12L3 14v-3Z" fill="currentColor" fill-opacity="0.92" stroke="none" />
        <path d="M11.6 16.8a3 3 0 1 1-5.8-1.6" />
      </svg>
    </button>

    <template v-if="!collapsed">
      <span class="broadcast-divider"></span>

      <div class="broadcast-viewport">
        <transition name="broadcast-slide" mode="out-in">
          <div :key="currentIndex" class="broadcast-item">
            <span class="broadcast-tag" :class="`tone-${current.tone}`">{{ current.tag }}</span>
            <span class="broadcast-text">{{ current.text }}</span>
          </div>
        </transition>
      </div>

      <div class="broadcast-dots">
        <button
          v-for="(item, i) in broadcasts"
          :key="i"
          type="button"
          class="broadcast-dot"
          :class="{ active: i === currentIndex }"
          :title="`第 ${i + 1} 条：${item.text}`"
          @click="select(i)"
        />
      </div>

      <button
        type="button"
        class="broadcast-sound-btn"
        :title="soundOn ? '新通知提醒已开启，点击关闭' : '新通知提醒已关闭，点击开启'"
        @click="toggleSound"
      >
        {{ soundOn ? '🔊' : '🔇' }}
      </button>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { BROADCAST_COLLAPSED_KEY } from '@/api/http'
import { fetchUserMessages } from '@/api/message'
import {
  readCachedMessages,
  writeCachedMessages,
  diffNewMessages,
  isSoundEnabled,
  setSoundEnabled
} from '@/utils/messageCache'
import { announceMessage, installAudioUnlock, unlockAudio } from '@/utils/messageSound'
import { enumLabel } from '@/utils/enums'

const MAX_BROADCASTS = 8
const FALLBACK = [
  { id: 'empty', tag: '消息', tone: 'blue', text: '暂无新通知，收到站内业务消息后会在此播报' }
]

function getBizTagLabel(bizType) {
  return enumLabel('bizType', bizType, '业务通知')
}

function getTone(bizType) {
  switch (bizType) {
    case 'TEAM_PLAN': return 'blue'
    case 'BOM_CHANGE': return 'orange'
    case 'PRODUCT_CHANGE': return 'purple'
    case 'QC_RECORD': return 'green'
    case 'DEV_DESIGN': return 'purple'
    case 'KINGDEE_SYNC': return 'blue'
    default: return 'orange'
  }
}

function toBroadcast(item) {
  const tag = getBizTagLabel(item.bizType)
  const title = item.title || ''
  const content = (item.content || '').replace(/\s+/g, ' ').trim()
  const text = `${title}${title && content ? '：' : ''}${content}`.slice(0, 100) || tag
  return { id: item.id, tag, tone: getTone(item.bizType), text, title, content }
}

function byTimeDesc(a, b) {
  return String(b.createdTime || '').localeCompare(String(a.createdTime || ''))
}

// 先用本地缓存渲染，接口回来后再同步最新消息
const cachedAtStart = readCachedMessages()
let hasCached = cachedAtStart.length > 0
const broadcasts = ref(hasCached ? cachedAtStart.map(toBroadcast) : FALLBACK)

const soundOn = ref(isSoundEnabled())

const collapsed = ref(false)
try {
  collapsed.value = localStorage.getItem(BROADCAST_COLLAPSED_KEY) === '1'
} catch (_) {
  /* 隐私模式下读取失败时按展开处理 */
}

const currentIndex = ref(0)
const current = computed(() => broadcasts.value[currentIndex.value] || FALLBACK[0])

let carouselTimer = null
let refreshTimer = null

function stopTimer() {
  if (carouselTimer) {
    clearInterval(carouselTimer)
    carouselTimer = null
  }
}

function startTimer() {
  if (collapsed.value) return
  stopTimer()
  carouselTimer = setInterval(() => {
    currentIndex.value = (currentIndex.value + 1) % broadcasts.value.length
  }, 5000)
}

/** 拉取最近通知：更新缓存 + 轮播内容，发现新通知时播报 */
async function refreshMessages() {
  try {
    const res = await fetchUserMessages({ page: 1, size: 30 })
    const records = (res?.records || []).slice().sort(byTimeDesc)
    if (!records.length) return

    const latest = records.slice(0, MAX_BROADCASTS)
    // 首次打开不把历史消息当成「新消息」播报
    const fresh = hasCached ? diffNewMessages(latest) : []
    hasCached = true
    writeCachedMessages(latest)

    broadcasts.value = latest.map(toBroadcast)
    if (currentIndex.value >= broadcasts.value.length) currentIndex.value = 0

    if (fresh.length && soundOn.value) {
      const newest = fresh.slice().sort(byTimeDesc)[0]
      announceMessage(toBroadcast(newest))
    }
  } catch (_) {
    // 接口异常时继续用本地缓存轮播
  }
}

function toggle() {
  unlockAudio()
  collapsed.value = !collapsed.value
  try {
    if (collapsed.value) {
      localStorage.setItem(BROADCAST_COLLAPSED_KEY, '1')
    } else {
      localStorage.removeItem(BROADCAST_COLLAPSED_KEY)
    }
  } catch (_) {
    /* 隐私模式下写入失败时仅本次会话生效 */
  }
  if (collapsed.value) {
    stopTimer()
  } else {
    startTimer()
  }
}

function select(index) {
  unlockAudio()
  currentIndex.value = index
  startTimer()
}

function toggleSound() {
  unlockAudio()
  soundOn.value = !soundOn.value
  setSoundEnabled(soundOn.value)
  if (!soundOn.value && typeof window !== 'undefined' && 'speechSynthesis' in window) {
    window.speechSynthesis.cancel()
  }
}

onMounted(() => {
  installAudioUnlock()
  if (!collapsed.value) startTimer()
  refreshMessages()
  refreshTimer = window.setInterval(refreshMessages, 30000)
})

onUnmounted(() => {
  stopTimer()
  if (refreshTimer) clearInterval(refreshTimer)
})
</script>

<style scoped>
.broadcast-bar {
  position: absolute;
  left: clamp(260px, 22vw, 360px);
  top: 50%;
  transform: translateY(-50%);
  width: clamp(420px, 48vw, 820px);
  height: 34px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 12px 0 9px;
  border-radius: 999px;
  background: var(--accent-soft);
  border: 1px solid var(--accent-border);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.7), 0 2px 8px rgba(15, 23, 42, 0.04);
  overflow: hidden;
  user-select: none;
  transition: width 0.25s ease, padding 0.25s ease;
}

.broadcast-bar.collapsed {
  width: 34px;
  padding: 0;
  justify-content: center;
}

.broadcast-icon {
  flex: none;
  width: 22px;
  height: 22px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: var(--accent-gradient);
  color: var(--text-on-accent);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 6px rgba(29, 78, 216, 0.25);
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.broadcast-icon:hover {
  transform: scale(1.08);
  box-shadow: 0 3px 10px rgba(29, 78, 216, 0.35);
}

.broadcast-icon svg {
  width: 14px;
  height: 14px;
}

.broadcast-divider {
  flex: none;
  width: 1px;
  height: 14px;
  background: var(--accent-border);
}

.broadcast-viewport {
  flex: 1;
  min-width: 0;
  height: 100%;
  display: flex;
  align-items: center;
  overflow: hidden;
}

.broadcast-item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  min-width: 0;
}

.broadcast-tag {
  flex: none;
  font-size: 11px;
  font-weight: 600;
  line-height: 17px;
  padding: 0 6px;
  border-radius: 4px;
}

.tone-blue { color: #1d4ed8; background: #dbeafe; }
.tone-green { color: #047857; background: #d1fae5; }
.tone-orange { color: #b45309; background: #fef3c7; }
.tone-purple { color: #7c3aed; background: #ede9fe; }

.broadcast-text {
  font-size: 12.5px;
  color: var(--text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.broadcast-dots {
  flex: none;
  display: flex;
  align-items: center;
  gap: 4px;
}

.broadcast-dot {
  width: 5px;
  height: 5px;
  padding: 0;
  border: none;
  border-radius: 999px;
  background: var(--border-strong);
  cursor: pointer;
  transition: all 0.25s ease;
}

.broadcast-dot.active {
  width: 14px;
  background: var(--accent-primary);
}

.broadcast-sound-btn {
  flex: none;
  width: 20px;
  height: 20px;
  padding: 0;
  margin-left: 2px;
  border: none;
  border-radius: 50%;
  background: transparent;
  font-size: 12px;
  line-height: 1;
  opacity: 0.62;
  cursor: pointer;
  transition: opacity 0.15s ease, background 0.15s ease;
}

.broadcast-sound-btn:hover {
  opacity: 1;
  background: rgba(255, 255, 255, 0.55);
}

.broadcast-slide-enter-active,
.broadcast-slide-leave-active {
  transition: opacity 0.3s ease, transform 0.3s ease;
}

.broadcast-slide-enter-from {
  opacity: 0;
  transform: translateY(10px);
}

.broadcast-slide-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

@media (max-width: 1180px) {
  .broadcast-bar {
    display: none;
  }
}
</style>
