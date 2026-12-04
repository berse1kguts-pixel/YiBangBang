<template>
  <div class="bi-host">
    <iframe
      class="bi-frame"
      :src="biUrl"
      title="生产经营报表"
      allow="fullscreen"
    ></iframe>
  </div>
</template>

<script setup>
// 生产经营报表独立入口（与 BI / 金蝶分开，各自菜单直达）
const biUrl = `${import.meta.env.BASE_URL || '/'}bi-factory/reports.html`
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
