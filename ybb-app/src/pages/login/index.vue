<template>
  <view class="mobile-login-container">
    <!-- 顶部品牌装饰背景 -->
    <view class="brand-header-bg">
      <view class="brand-circle-decor decor-1" />
      <view class="brand-circle-decor decor-2" />
      <view class="brand-info">
        <view class="app-logo">
          <image class="logo-image" src="/static/logo.png" mode="aspectFit" />
        </view>
        <text class="brand-title">衣帮帮 MES</text>
        <text class="brand-subtitle">移动生产协同与消息中心</text>
      </view>
    </view>

    <!-- 手机端登录主卡片 -->
    <view class="login-card">
      <view class="card-title">员工登录</view>
      <view class="card-sub">请使用企业分配的工号或账号登录</view>

      <view class="form-group">
        <!-- 租户代码 -->
        <view class="input-item">
          <text class="input-icon">🏢</text>
          <input
            v-model="form.tenantId"
            class="input-control"
            placeholder="企业租户号 (如 1001)"
            placeholder-class="input-placeholder"
          />
        </view>

        <!-- 账号 -->
        <view class="input-item">
          <text class="input-icon">👤</text>
          <input
            v-model="form.username"
            class="input-control"
            placeholder="工号 / 登录账号"
            placeholder-class="input-placeholder"
          />
        </view>

        <!-- 密码 -->
        <view class="input-item">
          <text class="input-icon">🔒</text>
          <input
            v-model="form.password"
            class="input-control"
            :password="!showPassword"
            placeholder="登录密码"
            placeholder-class="input-placeholder"
          />
          <view
            class="eye-btn"
            :class="{ active: showPassword }"
            @tap="showPassword = !showPassword"
          >
            <!-- 闭眼（隐藏遮蔽状态）：斜杠眼睛 -->
            <svg
              v-if="!showPassword"
              class="eye-svg"
              viewBox="0 0 24 24"
              width="22"
              height="22"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24" />
              <line x1="1" y1="1" x2="23" y2="23" />
            </svg>

            <!-- 睁眼（明文可见状态） -->
            <svg
              v-else
              class="eye-svg"
              viewBox="0 0 24 24"
              width="22"
              height="22"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
              <circle cx="12" cy="12" r="3" />
            </svg>
          </view>
        </view>

        <!-- 记住登录状态 -->
        <view class="form-options">
          <view class="remember-box" @tap="rememberMe = !rememberMe">
            <view class="checkbox" :class="{ checked: rememberMe }">
              <text v-if="rememberMe" class="check-mark">✓</text>
            </view>
            <text class="remember-label">记住登录账号</text>
          </view>
        </view>

        <!-- 登录大按钮 -->
        <button
          class="submit-login-btn"
          :class="{ loading: submitting }"
          :disabled="submitting"
          @tap="handleLogin"
        >
          <text v-if="!submitting">登 录</text>
          <text v-else>登录中...</text>
        </button>
      </view>

      <!-- 快捷提示 -->
      <view class="login-footer-hint">
        <text class="hint-text">💡 登录后即可实时接收班组生产任务、质检流转及审批通知</text>
      </view>
    </view>

    <!-- 底部版权 -->
    <view class="copyright-bar">
      <text class="copy-text">衣帮帮 · 智能制衣云 MES</text>
    </view>
  </view>
</template>

<script>
import { authApi } from '../../api/index.js'
import { appStorage } from '../../utils/storage.js'
import { config } from '../../config/index.js'

export default {
  data() {
    return {
      form: {
        tenantId: '1001',
        username: '',
        password: ''
      },
      showPassword: false,
      rememberMe: true,
      submitting: false
    }
  },
  onLoad() {
    // 读取历史保存的租户与账号
    const savedTenantId = appStorage.get('tenant_id', config.defaultTenantId || '1001')
    const savedUsername = appStorage.get('saved_username', '')
    this.form.tenantId = savedTenantId
    this.form.username = savedUsername

    // 如果已登录，自动跳转主页
    const token = appStorage.get('token')
    if (token) {
      uni.reLaunch({ url: '/pages/index/index' })
    }
  },
  methods: {
    async handleLogin() {
      const { tenantId, username, password } = this.form
      if (!tenantId || !tenantId.trim()) {
        uni.showToast({ title: '请输入租户编号', icon: 'none' })
        return
      }
      if (!username || !username.trim()) {
        uni.showToast({ title: '请输入工号或账号', icon: 'none' })
        return
      }
      if (!password || !password.trim()) {
        uni.showToast({ title: '请输入登录密码', icon: 'none' })
        return
      }

      this.submitting = true
      try {
        const payload = {
          tenantId: tenantId.trim(),
          username: username.trim(),
          password: password.trim()
        }
        const res = await authApi.login(payload)
        const token = res.token || res.accessToken
        if (!token) {
          throw new Error('未获取到有效认证凭证')
        }

        // 彻底清理上一账号历史缓存，杜绝跨账号身份污染
        appStorage.clear()

        // 保存登录凭证与租户
        appStorage.set('token', token)
        appStorage.set('tenant_id', tenantId.trim())

        if (this.rememberMe) {
          appStorage.set('saved_username', username.trim())
        } else {
          appStorage.remove('saved_username')
        }

        // 获取用户个人资料画像
        const profile = await authApi.getProfile().catch(() => null)
        const finalUsername = profile?.username || username.trim()
        const finalRealName = profile?.realName || profile?.name || finalUsername
        appStorage.set('username', finalUsername)
        appStorage.set('real_name', finalRealName)
        if (profile) {
          appStorage.set('user_profile', profile)
        }

        uni.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => {
          uni.reLaunch({ url: '/pages/index/index' })
        }, 300)
      } catch (err) {
        uni.showToast({
          title: err.message || '登录失败，请检查账号密码',
          icon: 'none',
          duration: 2500
        })
      } finally {
        this.submitting = false
      }
    }
  }
}
</script>

<style scoped>
.mobile-login-container {
  min-height: 100vh;
  background-color: #F4F6F9;
  display: flex;
  flex-direction: column;
}

.brand-header-bg {
  position: relative;
  background: linear-gradient(135deg, #1890FF 0%, #0050B3 100%);
  padding: 80rpx 40rpx 140rpx 40rpx;
  overflow: hidden;
  display: flex;
  justify-content: center;
  align-items: center;
}

.brand-circle-decor {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}

.decor-1 {
  width: 300rpx;
  height: 300rpx;
  top: -60rpx;
  right: -60rpx;
}

.decor-2 {
  width: 200rpx;
  height: 200rpx;
  bottom: -40rpx;
  left: -40rpx;
}

.brand-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  z-index: 1;
}

.app-logo {
  width: 148rpx;
  height: 148rpx;
  background: #FFFFFF;
  border-radius: 36rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 12rpx 32rpx rgba(0, 0, 0, 0.15);
  margin-bottom: 24rpx;
  overflow: hidden;
  box-sizing: border-box;
  padding: 8rpx;
}

.logo-image {
  width: 100%;
  height: 100%;
  display: block;
}

.brand-title {
  color: #FFFFFF;
  font-size: 40rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
}

.brand-subtitle {
  color: rgba(255, 255, 255, 0.82);
  font-size: 24rpx;
  margin-top: 8rpx;
}

.login-card {
  margin: -70rpx 32rpx 40rpx 32rpx;
  background: #FFFFFF;
  border-radius: 28rpx;
  padding: 48rpx 36rpx;
  box-shadow: 0 16rpx 48rpx rgba(24, 144, 255, 0.08);
  z-index: 2;
}

.card-title {
  font-size: 36rpx;
  font-weight: 700;
  color: #1F2329;
}

.card-sub {
  font-size: 24rpx;
  color: #8F959E;
  margin-top: 8rpx;
  margin-bottom: 36rpx;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 28rpx;
}

.input-item {
  display: flex;
  align-items: center;
  background: #F8F9FA;
  border: 2rpx solid #E5E8EB;
  border-radius: 16rpx;
  padding: 0 24rpx;
  height: 96rpx;
}

.input-item:focus-within {
  border-color: #1890FF;
  background: #FFFFFF;
}

.input-icon {
  font-size: 32rpx;
  margin-right: 18rpx;
}

.input-control {
  flex: 1;
  font-size: 30rpx;
  color: #1F2329;
  height: 100%;
}

/* 彻底隐藏 Edge / IE / WebKit 原生密码框自带的显隐与清除图标，避免与自定义眼睛按钮重复 */
.input-control input::-ms-reveal,
.input-control input::-ms-clear,
.input-control :deep(input::-ms-reveal),
.input-control :deep(input::-ms-clear),
.input-control :deep(.uni-input-input::-ms-reveal),
.input-control :deep(.uni-input-input::-ms-clear),
input::-ms-reveal,
input::-ms-clear {
  display: none !important;
  width: 0 !important;
  height: 0 !important;
}

.input-placeholder {
  color: #B2B7C0;
  font-size: 28rpx;
}

.eye-btn {
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12rpx;
  transition: all 0.2s ease;
  flex-shrink: 0;
  cursor: pointer;
  color: #8F959E;
}

.eye-btn:active {
  transform: scale(0.92);
  background-color: rgba(24, 144, 255, 0.08);
}

.eye-btn.active {
  color: #1890FF;
}

.eye-svg {
  width: 40rpx;
  height: 40rpx;
  display: block;
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 4rpx;
}

.remember-box {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.checkbox {
  width: 34rpx;
  height: 34rpx;
  border: 2rpx solid #C4C8D0;
  border-radius: 8rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #FFFFFF;
}

.checkbox.checked {
  background: #1890FF;
  border-color: #1890FF;
}

.check-mark {
  color: #FFFFFF;
  font-size: 24rpx;
  font-weight: bold;
}

.remember-label {
  font-size: 26rpx;
  color: #646A73;
}

.submit-login-btn {
  margin-top: 24rpx;
  height: 96rpx;
  background: linear-gradient(135deg, #1890FF 0%, #096DD9 100%);
  color: #FFFFFF;
  border-radius: 18rpx;
  font-size: 32rpx;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  box-shadow: 0 10rpx 24rpx rgba(24, 144, 255, 0.3);
}

.submit-login-btn:active {
  opacity: 0.9;
}

.submit-login-btn.loading {
  opacity: 0.7;
}

.login-footer-hint {
  margin-top: 36rpx;
  background: #F0F7FF;
  border-radius: 12rpx;
  padding: 18rpx 20rpx;
}

.hint-text {
  font-size: 23rpx;
  color: #096DD9;
  line-height: 1.4;
}

.copyright-bar {
  margin-top: auto;
  padding: 30rpx 0;
  text-align: center;
}

.copy-text {
  font-size: 22rpx;
  color: #B2B7C0;
}
</style>
