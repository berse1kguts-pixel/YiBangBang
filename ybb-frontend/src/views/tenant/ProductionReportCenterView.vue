<template>
  <div class="bi-host">
    <iframe
      class="bi-frame"
      :src="biUrl"
      title="织造工场 · 智能生产 BI 与报表平台"
      allow="fullscreen"
    ></iframe>
  </div>
</template>

<script setup>
// 直接挂载 bi-factory（原样 React BI 应用），本文件只做宿主，不改造其内部
const biUrl = `${import.meta.env.BASE_URL || '/'}bi-factory/index.html`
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
