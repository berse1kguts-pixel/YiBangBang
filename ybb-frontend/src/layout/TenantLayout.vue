<template>
  <div class="shell">
    <header class="topbar">
      <button type="button" class="brand" title="点击维护企业信息" @click="openCompany">
        <div class="logo">
          <img v-if="tenantInfo.logo" :src="normalizeMediaUrl(tenantInfo.logo)" alt="logo" />
          <img v-else src="@/assets/logo.png" alt="logo" />
        </div>
        <div>
          <div class="brand-line">
            <span class="brand-name">{{ tenantInfo.tenantName || profile?.tenantName || '衣帮帮 MES' }}</span>
            <span class="env-tag tenant">企业端</span>
          </div>
          <div class="brand-sub">制衣生产执行系统 · {{ profile?.tenantId || '-' }}</div>
        </div>
      </button>

      <BroadcastBar />

      <div class="top-right">
        <ThemeSwitcher />
        <NotificationBell />

        <a-dropdown trigger="click" position="br">
          <button type="button" class="user-trigger">
            <span class="user-avatar">
              <img v-if="profile?.avatar" :src="normalizeMediaUrl(profile.avatar)" alt="avatar" />
              <span v-else>{{ avatarText }}</span>
            </span>
            <span class="user-meta">
              <span class="user-name">{{ profile?.realName || profile?.username }}</span>
              <span class="user-role">{{ profile?.admin ? '超级管理员' : '普通用户' }}</span>
            </span>
            <span class="caret">⌄</span>
          </button>
          <template #content>
            <a-doption @click="openProfile">个人信息</a-doption>
            <a-doption @click="handleLogout">退出登录</a-doption>
          </template>
        </a-dropdown>
      </div>
    </header>

    <div class="shell-body">
      <aside class="sidebar">
        <SideMenu v-if="menus.length" :nodes="menus" />
        <div v-else class="side-empty">暂无可用菜单</div>
      </aside>

      <div class="main-area">
        <div class="main-head">
          <PageBreadcrumb />
          <TabsBar zone="tenant" />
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
      <div class="profile-avatar">
        <button type="button" class="avatar-box" :disabled="avatarUploading" @click="avatarInput?.click()">
          <img v-if="profile?.avatar" :src="normalizeMediaUrl(profile.avatar)" alt="avatar" />
          <span v-else class="avatar-text">{{ avatarText }}</span>
          <span class="avatar-mask">{{ avatarUploading ? '上传中...' : '更换头像' }}</span>
        </button>
        <input ref="avatarInput" type="file" accept="image/*" hidden @change="onAvatarPick" />
        <div class="avatar-tip">支持 JPG / PNG，大小不超过 5MB</div>
      </div>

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
          <span class="profile-label">角色</span>
          <a-tag :color="profile?.admin ? 'arcoblue' : 'gray'" size="small">
            {{ profile?.admin ? '超级管理员' : '普通用户' }}
          </a-tag>
        </div>
        <div class="profile-row">
          <span class="profile-label">租户编号</span>
          <span class="mono">{{ profile?.tenantId || '-' }}</span>
        </div>
        <div class="profile-row">
          <span class="profile-label">租户名称</span>
          <span>{{ profile?.tenantName || '-' }}</span>
        </div>
      </div>
    </a-modal>

    <a-modal
      v-model:visible="companyVisible"
      title="企业信息"
      :on-before-ok="saveCompany"
      :ok-loading="companySaving"
      :mask-closable="false"
      width="540px"
      unmount-on-close
    >
      <div class="company-logo">
        <button type="button" class="logo-box" :disabled="logoUploading" @click="logoInput?.click()">
          <img v-if="companyForm.logo" :src="normalizeMediaUrl(companyForm.logo)" alt="logo" />
          <span v-else>YBB</span>
          <span class="avatar-mask">{{ logoUploading ? '上传中...' : '上传 LOGO' }}</span>
        </button>
        <input ref="logoInput" type="file" accept="image/*" hidden @change="onLogoPick" />
        <div class="avatar-tip">建议正方形，支持 JPG / PNG，大小不超过 5MB</div>
      </div>

      <a-form :model="companyForm" layout="vertical">
        <div class="form-grid">
          <a-form-item label="企业名称">
            <a-input :model-value="companyForm.tenantName" disabled />
          </a-form-item>
          <a-form-item label="联系人">
            <a-input v-model="companyForm.contactName" placeholder="请输入联系人" />
          </a-form-item>
        </div>
        <div class="form-grid">
          <a-form-item label="联系电话">
            <a-input v-model="companyForm.contactPhone" placeholder="请输入联系电话" />
          </a-form-item>
          <a-form-item label="企业邮箱">
            <a-input v-model="companyForm.email" placeholder="请输入企业邮箱" />
          </a-form-item>
        </div>
        <a-form-item label="企业地址">
          <a-input v-model="companyForm.address" placeholder="请输入企业地址" />
        </a-form-item>
        <a-form-item label="企业简介">
          <a-textarea v-model="companyForm.intro" :max-length="500" show-word-limit placeholder="选填" />
        </a-form-item>
      </a-form>
      <div class="company-tip">企业名称如需修改，请联系平台管理员在「租户管理」中调整。</div>
    </a-modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import SideMenu from '@/components/SideMenu.vue'
import TabsBar from '@/components/TabsBar.vue'
import PageBreadcrumb from '@/components/PageBreadcrumb.vue'
import { authState, logout, updateProfile } from '@/stores/auth'
import { getTenantProfile, updateTenantAvatar } from '@/api/auth'
import { fetchTenantInfo, updateTenantInfo } from '@/api/tenant'
import { uploadFile } from '@/api/http'
import { normalizeMediaUrl } from '@/utils/format'
import ThemeSwitcher from '@/components/ThemeSwitcher.vue'
import NotificationBell from '@/components/NotificationBell.vue'
import BroadcastBar from '@/components/BroadcastBar.vue'

const router = useRouter()
const profile = computed(() => authState.profile)
const menus = computed(() => authState.profile?.menus || [])
const avatarText = computed(() => {
  const name = profile.value?.realName || profile.value?.username || 'U'
  return name.slice(0, 1).toUpperCase()
})

const profileVisible = ref(false)
const avatarInput = ref(null)
const avatarUploading = ref(false)

const tenantInfo = ref({})
const companyVisible = ref(false)
const companySaving = ref(false)
const logoInput = ref(null)
const logoUploading = ref(false)
const companyForm = reactive({
  tenantName: '',
  logo: '',
  contactName: '',
  contactPhone: '',
  email: '',
  address: '',
  intro: ''
})

onMounted(async () => {
  try {
    const [profileData, info] = await Promise.all([getTenantProfile(), fetchTenantInfo()])
    updateProfile(profileData)
    tenantInfo.value = info || {}
  } catch (e) {
    Message.error(e.message)
  }
})

function openCompany() {
  if (!profile.value?.admin) {
    Message.warning('仅企业超管可维护企业信息')
    return
  }
  Object.assign(companyForm, {
    tenantName: tenantInfo.value.tenantName || profile.value?.tenantName || '',
    logo: tenantInfo.value.logo || '',
    contactName: tenantInfo.value.contactName || '',
    contactPhone: tenantInfo.value.contactPhone || '',
    email: tenantInfo.value.email || '',
    address: tenantInfo.value.address || '',
    intro: tenantInfo.value.intro || ''
  })
  companyVisible.value = true
}

async function onLogoPick(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    Message.warning('请选择图片文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    Message.warning('LOGO 大小不能超过 5MB')
    return
  }
  logoUploading.value = true
  try {
    const res = await uploadFile(file, 'logo')
    companyForm.logo = res.fileUrl
    Message.success('LOGO 上传成功')
  } catch (e) {
    Message.error(e.message || 'LOGO 上传失败')
  } finally {
    logoUploading.value = false
  }
}

async function saveCompany() {
  companySaving.value = true
  try {
    const payload = {
      logo: companyForm.logo,
      contactName: companyForm.contactName,
      contactPhone: companyForm.contactPhone,
      email: companyForm.email,
      address: companyForm.address,
      intro: companyForm.intro
    }
    await updateTenantInfo(payload)
    tenantInfo.value = { ...tenantInfo.value, ...payload }
    Message.success('企业信息已保存')
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    companySaving.value = false
  }
}

function openProfile() {
  profileVisible.value = true
}

function handleLogout() {
  logout()
  router.replace('/login/tenant')
}

async function onAvatarPick(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    Message.warning('请选择图片文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    Message.warning('头像大小不能超过 5MB')
    return
  }
  avatarUploading.value = true
  try {
    const res = await uploadFile(file, 'avatar')
    await updateTenantAvatar(res.fileUrl)
    updateProfile({ avatar: res.fileUrl })
    Message.success('头像已更新')
  } catch (e) {
    Message.error(e.message || '头像更新失败')
  } finally {
    avatarUploading.value = false
  }
}
</script>

<style scoped>
.topbar {
  position: relative;
}

.brand {
  padding: 6px 10px;
  border: none;
  border-radius: 10px;
  background: transparent;
  font: inherit;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s ease;
}

.brand:hover {
  background: var(--bg-subtle);
}

.logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: inherit;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.company-logo {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 4px 0 16px;
  border-bottom: 1px solid var(--border-subtle);
  margin-bottom: 14px;
}

.logo-box {
  position: relative;
  width: 76px;
  height: 76px;
  border-radius: 16px;
  overflow: hidden;
  border: none;
  padding: 0;
  cursor: pointer;
  background: var(--accent-gradient);
  color: var(--text-on-accent);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.company-tip {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-muted);
}
.user-trigger {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 8px 4px 4px;
  border: 1px solid transparent;
  border-radius: 999px;
  background: transparent;
  cursor: pointer;
  transition: all 0.15s ease;
}

.user-trigger:hover {
  background: var(--bg-subtle);
  border-color: var(--border-subtle);
}

.user-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  overflow: hidden;
  flex: none;
  background: var(--accent-border);
  color: var(--accent-primary);
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.user-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.25;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}

.user-role {
  font-size: 10px;
  color: var(--text-muted);
}

.caret {
  font-size: 12px;
  color: var(--text-muted);
}

.side-empty {
  padding: 14px 10px;
  font-size: 12px;
  color: var(--text-muted);
}

.profile-avatar {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 8px 0 18px;
  border-bottom: 1px solid var(--border-subtle);
}

.avatar-box {
  position: relative;
  width: 76px;
  height: 76px;
  border-radius: 50%;
  overflow: hidden;
  border: none;
  padding: 0;
  cursor: pointer;
  background: var(--accent-border);
  color: var(--accent-primary);
  font-size: 26px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-mask {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 4px 0;
  font-size: 11px;
  font-weight: 500;
  color: var(--text-on-accent);
  background: rgba(15, 23, 42, 0.55);
  opacity: 0;
  transition: opacity 0.15s ease;
}

.avatar-box:hover .avatar-mask {
  opacity: 1;
}

.avatar-tip {
  font-size: 11px;
  color: var(--text-muted);
}

.profile-list {
  padding-top: 8px;
}

.profile-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 2px;
  border-bottom: 1px dashed var(--bg-subtle);
  font-size: 13px;
  color: var(--text-secondary);
}

.profile-label {
  color: var(--text-muted);
  font-size: 12px;
}
</style>
