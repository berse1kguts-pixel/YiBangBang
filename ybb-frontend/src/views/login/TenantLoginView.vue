<template>
  <div class="login-page tenant-login">
    <section class="hero">
      <div class="hero-glow glow-a"></div>
      <div class="hero-glow glow-b"></div>
      <div class="hero-inner">
        <div class="hero-brand-logo">
          <img src="@/assets/logo.png" class="hero-logo-img" alt="YBB" />
        </div>
        <div class="hero-badge">YBB · GARMENT MES</div>
        <h1>让每一件成衣<br />都有清晰的进度</h1>
        <p class="hero-desc">
          排产、裁剪、分包、报工、质检一体化协同，登录企业工作台开始今天的生产管理。
        </p>
        <ul class="feature-list">
          <li><span class="dot"></span><span>生产排产与裁剪计划</span></li>
          <li><span class="dot"></span><span>裁片分包与人员报工</span></li>
          <li><span class="dot"></span><span>质量跟踪与设备巡检</span></li>
        </ul>
        <div class="hero-foot">衣帮帮 · 制衣 MES 企业端</div>
      </div>
    </section>

    <section class="panel">
      <div class="form-card">
        <div class="mobile-brand">
          <img class="logo" src="@/assets/logo.png" alt="YBB" />
          <span>衣帮帮 MES</span>
        </div>
        <h2>企业端登录</h2>
        <p class="hint">使用企业分配的租户编号与账号登录</p>

        <form class="login-form" @submit.prevent="handleSubmit">
          <label class="field-label">租户编号</label>
          <a-input v-model="form.tenantId" size="large" placeholder="例如：1001" allow-clear />

          <label class="field-label">账号</label>
          <a-input v-model="form.username" size="large" placeholder="请输入企业账号" allow-clear />

          <label class="field-label">密码</label>
          <a-input-password v-model="form.password" size="large" placeholder="请输入登录密码" allow-clear />

          <a-button class="submit-btn" type="primary" size="large" long :loading="loading" html-type="submit">
            登录企业端
          </a-button>
        </form>

        <div class="demo-tip">
          演示租户 <b>1001</b>
          <span class="divider">·</span>
          超管 <b>admin</b>
          <span class="divider">/</span>
          <b>123456</b>
        </div>

        <div class="switch-link">
          平台运营人员？
          <router-link to="/login/platform">前往平台端登录 →</router-link>
        </div>
      </div>
      <div class="copyright">© 2026 衣帮帮 MES · 企业端</div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { tenantLogin } from '@/api/auth'
import { setAuth } from '@/stores/auth'

const router = useRouter()
const loading = ref(false)
const form = reactive({ tenantId: '1001', username: 'admin', password: '' })

async function handleSubmit() {
  if (!form.tenantId.trim()) {
    Message.warning('请输入租户编号')
    return
  }
  if (!form.username.trim()) {
    Message.warning('请输入账号')
    return
  }
  if (!form.password) {
    Message.warning('请输入密码')
    return
  }
  loading.value = true
  try {
    const data = await tenantLogin({
      tenantId: form.tenantId.trim(),
      username: form.username.trim(),
      password: form.password
    })
    setAuth(data)
    Message.success(`欢迎回来，${data.realName || data.username}`)
    router.replace('/app')
  } catch (e) {
    Message.error(e.message)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(360px, 1.05fr) minmax(420px, 0.95fr);
  background: var(--bg-surface);
}

.hero {
  position: relative;
  overflow: hidden;
  background: linear-gradient(150deg, #0b1220 0%, #14264a 52%, #1e3a8a 100%);
  color: var(--text-on-accent);
  display: flex;
  align-items: center;
  padding: 64px;
}

.hero-glow {
  position: absolute;
  border-radius: 50%;
}

.glow-a {
  width: 420px;
  height: 420px;
  right: -150px;
  top: -120px;
  background: radial-gradient(circle, rgba(45, 212, 191, 0.32), transparent 68%);
}

.glow-b {
  width: 380px;
  height: 380px;
  left: -140px;
  bottom: -170px;
  background: radial-gradient(circle, rgba(14, 165, 233, 0.3), transparent 68%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 480px;
}

.hero-brand-logo {
  margin-bottom: 20px;
}

.hero-logo-img {
  width: 72px;
  height: 72px;
  display: block;
}

.hero-badge {
  display: inline-block;
  padding: 5px 10px;
  border-radius: 6px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 1.6px;
  color: var(--accent-border);
  border: 1px solid rgba(153, 246, 228, 0.32);
  background: rgba(13, 148, 136, 0.18);
}

.hero h1 {
  margin-top: 26px;
  font-size: 36px;
  line-height: 1.35;
  font-weight: 700;
  letter-spacing: -0.5px;
}

.hero-desc {
  margin-top: 16px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--border-strong);
}

.feature-list {
  list-style: none;
  margin-top: 32px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.feature-list li {
  display: flex;
  align-items: center;
  gap: 11px;
  font-size: 13px;
  color: var(--border-subtle);
}

.feature-list .dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--accent-border);
  box-shadow: 0 0 0 4px rgba(45, 212, 191, 0.16);
}

.hero-foot {
  margin-top: 56px;
  font-size: 11px;
  letter-spacing: 1px;
  color: rgba(226, 232, 240, 0.55);
}

.panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 40px 28px;
  background: var(--bg-surface);
}

.form-card {
  width: 100%;
  max-width: 360px;
}

.mobile-brand {
  display: none;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 26px;
}

.form-card h2 {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -0.3px;
}

.hint {
  margin-top: 8px;
  font-size: 13px;
  color: var(--text-muted);
}

.login-form {
  margin-top: 26px;
  display: flex;
  flex-direction: column;
}

.field-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 7px;
}

.login-form :deep(.arco-input-wrapper) {
  margin-bottom: 16px;
  border-radius: 8px;
  background: var(--bg-subtle);
  border-color: var(--border-subtle);
}

.submit-btn {
  margin-top: 8px;
  height: 44px;
  border-radius: 8px;
  font-weight: 600;
}

.demo-tip {
  margin-top: 20px;
  padding: 10px 12px;
  border-radius: 8px;
  background: var(--accent-soft);
  border: 1px dashed var(--accent-border);
  font-size: 12px;
  color: var(--text-secondary);
  text-align: center;
}

.demo-tip b {
  color: var(--accent-primary);
  font-weight: 700;
}

.divider {
  margin: 0 5px;
  color: var(--border-strong);
}

.switch-link {
  margin-top: 20px;
  text-align: center;
  font-size: 12px;
  color: var(--text-muted);
}

.switch-link a {
  color: var(--accent-primary);
  font-weight: 600;
  text-decoration: none;
}

.copyright {
  margin-top: 52px;
  font-size: 11px;
  color: var(--border-strong);
}

.logo {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: linear-gradient(135deg, var(--accent-primary), var(--accent-border));
  color: #fff;
  font-size: 11px;
  font-weight: 800;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .hero {
    display: none;
  }

  .panel {
    padding: 40px 24px;
  }

  .mobile-brand {
    display: flex;
  }
}
</style>
