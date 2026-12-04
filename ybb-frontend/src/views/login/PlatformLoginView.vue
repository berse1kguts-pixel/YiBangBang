<template>
  <div class="login-page platform-login">
    <section class="hero">
      <div class="hero-glow glow-a"></div>
      <div class="hero-glow glow-b"></div>
      <div class="hero-inner">
        <div class="hero-badge">YBB · SAAS PLATFORM</div>
        <h1>平台运营控制台</h1>
        <p class="hero-desc">
          统一管理租户开通、企业菜单与平台账号，为每一家制衣工厂提供独立、安全的 MES 空间。
        </p>
        <ul class="feature-list">
          <li><span class="index">01</span><span>租户生命周期与独立菜单授权</span></li>
          <li><span class="index">02</span><span>企业 MES 菜单统一维护</span></li>
          <li><span class="index">03</span><span>金蝶账套配置模版</span></li>
        </ul>
        <div class="hero-foot">衣帮帮 · 制衣 MES</div>
      </div>
    </section>

    <section class="panel">
      <div class="form-card">
        <div class="mobile-brand">
          <span class="logo">YBB</span>
          <span>衣帮帮 MES</span>
        </div>
        <h2>平台端登录</h2>
        <p class="hint">面向 SaaS 运营人员，管理租户与菜单配置</p>

        <form class="login-form" @submit.prevent="handleSubmit">
          <label class="field-label">账号</label>
          <a-input v-model="form.username" size="large" placeholder="请输入平台账号" allow-clear />

          <label class="field-label">密码</label>
          <a-input-password v-model="form.password" size="large" placeholder="请输入登录密码" allow-clear />

          <a-button class="submit-btn" type="primary" size="large" long :loading="loading" html-type="submit">
            登录平台端
          </a-button>
        </form>

        <div class="demo-tip">
          默认账号 <b>admin</b>
          <span class="divider">/</span>
          密码 <b>admin123</b>
        </div>

        <div class="switch-link">
          企业用户？
          <router-link to="/login/tenant">前往企业端登录 →</router-link>
        </div>
      </div>
      <div class="copyright">© 2026 衣帮帮 MES · 平台运营端</div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { platformLogin } from '@/api/auth'
import { setAuth } from '@/stores/auth'

const router = useRouter()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '' })

async function handleSubmit() {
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
    const data = await platformLogin({
      username: form.username.trim(),
      password: form.password
    })
    setAuth(data)
    Message.success('登录成功')
    router.replace('/platform/tenants')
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
  background: linear-gradient(155deg, #062e2a 0%, #0b4f46 48%, #0e7490 100%);
  color: var(--text-on-accent);
  display: flex;
  align-items: center;
  padding: 64px;
}

.hero-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(10px);
  opacity: 0.5;
}

.glow-a {
  width: 420px;
  height: 420px;
  right: -140px;
  top: -120px;
  background: radial-gradient(circle, rgba(96, 165, 250, 0.45), transparent 68%);
}

.glow-b {
  width: 360px;
  height: 360px;
  left: -120px;
  bottom: -160px;
  background: radial-gradient(circle, rgba(37, 99, 235, 0.4), transparent 68%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 480px;
}

.hero-badge {
  display: inline-block;
  padding: 5px 10px;
  border-radius: 6px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 1.6px;
  color: var(--accent-border);
  border: 1px solid rgba(147, 197, 253, 0.35);
  background: rgba(37, 99, 235, 0.16);
}

.hero h1 {
  margin-top: 26px;
  font-size: 36px;
  line-height: 1.25;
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
  margin-top: 34px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.feature-list li {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
  color: var(--border-subtle);
}

.feature-list .index {
  width: 28px;
  height: 28px;
  flex: none;
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 700;
  color: var(--accent-border);
}

.hero-foot {
  margin-top: 58px;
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
  margin-top: 30px;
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
  margin-bottom: 18px;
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
  margin-top: 22px;
  padding: 10px 12px;
  border-radius: 8px;
  background: var(--bg-subtle);
  border: 1px dashed var(--border-subtle);
  font-size: 12px;
  color: var(--text-muted);
  text-align: center;
}

.demo-tip b {
  color: var(--accent-primary);
  font-weight: 700;
}

.divider {
  margin: 0 6px;
  color: var(--border-strong);
}

.switch-link {
  margin-top: 22px;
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
  margin-top: 56px;
  font-size: 11px;
  color: var(--border-strong);
}

.logo {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: linear-gradient(135deg, var(--accent-primary), var(--accent-primary));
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
