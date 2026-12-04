<template>
  <div class="bi-host">
    <iframe
      class="bi-frame"
      :src="biUrl"
      title="织造工场 · 金蝶报表"
      allow="fullscreen"
    ></iframe>
  </div>
</template>

<script setup>
// 金蝶报表独立入口（与 BI 页面分开部署，报表不并入 BI）
const biUrl = `${import.meta.env.BASE_URL || '/'}bi-factory/kingdee.html`
</script>

<style scoped>
.bi-host {
  height: 100%;
  min-height: 0;
  background: transparent;
  border-radius: var(--radius-card);
  overflow: hidden;
}

.bi-frame {
  width: 100%;
  height: 100%;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-card);
  display: block;
  background: transparent;
}
</style>
