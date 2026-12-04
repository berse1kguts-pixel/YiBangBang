<template>
  <div class="empty-page">
    <div class="empty-card">
      <div class="empty-icon">📋</div>
      <div class="empty-title">暂无可访问的菜单</div>
      <div class="empty-desc">
        当前账号尚未被分配任何菜单权限，请联系企业超管为你的角色分配菜单后重新登录。
      </div>
    </div>
  </div>
</template>

<script setup>
defineOptions({ name: 'NoMenuView' })
</script>

<style scoped>
.empty-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-card {
  text-align: center;
  padding: 40px 32px;
  background: var(--bg-surface);
  border: 1px solid var(--border-subtle);
  border-radius: 14px;
  max-width: 420px;
}

.empty-icon {
  font-size: 34px;
  margin-bottom: 12px;
}

.empty-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

.empty-desc {
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-muted);
}
</style>
