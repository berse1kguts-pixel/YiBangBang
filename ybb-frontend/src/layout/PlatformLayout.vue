<template>
  <div class="shell">
    <header class="topbar">
      <div class="brand">
        <div class="logo">YBB</div>
        <div>
          <div class="brand-line">
            <span class="brand-name">衣帮帮 MES</span>
            <span class="env-tag">平台运营端</span>
          </div>
          <div class="brand-sub">SaaS 租户 · 菜单 · 权限配置</div>
        </div>
      </div>

      <div class="top-right">
        <ThemeSwitcher />

        <a-dropdown trigger="click" position="br">
          <button type="button" class="user-trigger">
            <span class="user-name">{{ profile?.realName || profile?.username }}</span>
            <span class="user-role">{{ profile?.admin ? '平台超管' : '平台用户' }}</span>
            <span class="caret">⌄</span>
          </button>
          <template #content>
            <a-doption @click="profileVisible = true">个人信息</a-doption>
            <a-doption @click="handleLogout">退出登录</a-doption>
          </template>
        </a-dropdown>
      </div>
    </header>

    <div class="shell-body">
      <aside class="sidebar">
        <div class="side-label">平台管理</div>
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="side-link"
          active-class="active"
        >
          <span class="side-icon">{{ item.icon }}</span>
          <span>{{ item.name }}</span>
        </router-link>
      </aside>

      <div class="main-area">
        <div class="main-head">
          <PageBreadcrumb />
          <TabsBar zone="platform" />
        </div>
        <main class="content">
          <router-view v-slot="{ Component }">
            <transition name="fade" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </main>
      </div>
    </div>

    <a-modal
      v-model:visible="profileVisible"
      title="个人信息"
      :footer="false"
      width="440px"
      unmount-on-close
    >
      <div class="profile-list">
        <div class="profile-row">
          <span class="profile-label">账号</span>
          <span class="mono">{{ profile?.username }}</span>
        </div>
        <div class="profile-row">
          <span class="profile-label">姓名</span>
          <span>{{ profile?.realName || '-' }}</span>
        </div>
        <div class="profile-row">
          <span class="profile-label">账号类型</span>
          <a-tag color="arcoblue" size="small">
            {{ profile?.admin ? '平台超级管理员' : '平台运营用户' }}
          </a-tag>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup>
import ThemeSwitcher from '@/components/ThemeSwitcher.vue'
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import TabsBar from '@/components/TabsBar.vue'
import PageBreadcrumb from '@/components/PageBreadcrumb.vue'
import { authState, logout } from '@/stores/auth'

const router = useRouter()
const profile = computed(() => authState.profile)
const profileVisible = ref(false)

const navItems = [
  { path: '/platform/tenants', name: '租户管理', icon: '🏢' },
  { path: '/platform/menus', name: '菜单管理', icon: '🧩' },
  { path: '/platform/users', name: '用户管理', icon: '👤' },
  { path: '/platform/slogans', name: '提示语管理', icon: '💬' }
]

function handleLogout() {
  logout()
  router.replace('/login/platform')
}
</script>

<style scoped>
.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border: 1px solid transparent;
  border-radius: 8px;
  background: transparent;
  cursor: pointer;
  transition: all 0.15s ease;
}

.user-trigger:hover {
  background: var(--bg-subtle);
  border-color: var(--border-subtle);
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}

.user-role {
  font-size: 10px;
  color: var(--accent-primary);
  background: var(--accent-soft);
  border: 1px solid var(--accent-border);
  padding: 1px 6px;
  border-radius: 4px;
}

.caret {
  font-size: 12px;
  color: var(--text-muted);
}

.profile-list {
  padding: 4px 0;
}

.profile-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 2px;
  border-bottom: 1px dashed var(--bg-subtle);
  font-size: 13px;
  color: var(--text-secondary);
}

.profile-label {
  color: var(--text-muted);
  font-size: 12px;
}
</style>
