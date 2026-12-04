<template>
  <a-config-provider :locale="zhCN">
    <router-view />
  </a-config-provider>
</template>

<script setup>
import zhCN from '@arco-design/web-vue/es/locale/lang/zh-cn'
import '@/styles/theme.css'
import '@/styles/theme-overrides.css'
import '@/stores/theme'
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html,
body,
#app {
  height: 100%;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, "PingFang SC", "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  background-color: var(--bg-canvas);
  color: var(--text-primary);
  -webkit-font-smoothing: antialiased;
}

/* 页面骨架：内容自适应高度，分页固定在底部 */
.page {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 0;
}

/* 内容区顶部：面包屑 + 页签（与列表同宽的白色卡片） */
.main-head {
  flex: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 12px 20px 0;
  padding: 9px 14px 10px;
  background: var(--bg-surface);
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
}

.page-crumb {
  font-size: 12px;
  line-height: 1.2;
}

.page-crumb .arco-breadcrumb-item {
  color: var(--text-muted);
}

.page-crumb .arco-breadcrumb-item:last-child {
  color: var(--text-secondary);
  font-weight: 600;
}

.crumb-link {
  color: var(--text-muted);
  text-decoration: none;
  transition: color 0.15s ease;
}

.crumb-link:hover {
  color: var(--accent-primary);
}

.page-card {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: var(--bg-surface);
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  overflow: hidden;
}

.page-toolbar {
  flex: none;
  position: relative;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  padding: 14px 16px;
  padding-right: 120px;
  border-bottom: 1px solid var(--border-subtle);
  background: var(--bg-surface);
}

.page-body {
  flex: 1;
  min-height: 0;
  overflow: auto;
}

.page-body .arco-table {
  border-radius: 0;
}

.page-footer {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding: 12px 16px;
  border-top: 1px solid var(--border-subtle);
  background: var(--bg-surface);
}

.page-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--text-muted);
  font-size: 13px;
}

/* 工具栏右上角：主操作按钮 */
.toolbar-right {
  position: absolute;
  top: 14px;
  right: 16px;
  display: flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}

/* 操作列：固定按钮 + 更多，不换行 */
.op-cell {
  display: flex;
  align-items: center;
  gap: 2px;
  flex-wrap: nowrap;
  white-space: nowrap;
}

.op-cell .arco-btn {
  padding: 0 6px;
}

.more-label {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  line-height: 1;
}

.more-label .arco-icon {
  font-size: 12px;
}

/* 下拉操作项：图标 + 文字 */
.op-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  line-height: 1;
}

.op-item .arco-icon {
  font-size: 14px;
  color: var(--text-muted);
}

/* 表格观感 */
.page-body .arco-table-th {
  background: var(--bg-subtle);
  color: var(--text-muted);
  font-weight: 600;
  font-size: 12px;
}

.page-body .arco-table-td {
  font-size: 13px;
}

.text-muted {
  color: var(--text-muted);
  font-size: 12px;
}

.mono {
  font-family: "SFMono-Regular", Consolas, "Liberation Mono", Menlo, monospace;
}

/* 滚动条 */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-thumb {
  background: var(--border-strong);
  border-radius: 99px;
}

::-webkit-scrollbar-thumb:hover {
  background: var(--border-strong);
}

::-webkit-scrollbar-track {
  background: transparent;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* 双端应用外壳 */
.shell {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--bg-canvas);
}

.topbar {
  height: 58px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 20px;
  background: var(--bg-surface);
  border-bottom: 1px solid var(--border-subtle);
  box-shadow: var(--shadow-card);
  z-index: 10;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.logo {
  width: 34px;
  height: 34px;
  flex: none;
  border-radius: 9px;
  background: var(--accent-gradient);
  color: var(--text-on-accent);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.5px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-line {
  display: flex;
  align-items: center;
  gap: 8px;
}

.brand-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.env-tag {
  font-size: 10px;
  font-weight: 600;
  padding: 1px 6px;
  border-radius: 4px;
  background: var(--accent-soft);
  color: var(--accent-primary);
  border: 1px solid var(--accent-border);
}

.env-tag.tenant {
  background: var(--status-success-bg);
  color: var(--status-success);
  border-color: var(--status-success);
}

.brand-sub {
  margin-top: 1px;
  font-size: 11px;
  color: var(--text-muted);
}

.top-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: none;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}

.user-role {
  font-size: 10px;
  color: var(--text-muted);
  background: var(--bg-subtle);
  padding: 2px 6px;
  border-radius: 4px;
}

.shell-body {
  flex: 1;
  display: flex;
  min-height: 0;
  /* 侧栏白底向下兜底，菜单列表末尾到底部之间不再露出织物斜纹 */
  background-color: var(--bg-surface);
}

.main-area {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.sidebar {
  width: 224px;
  flex: none;
  background: var(--bg-sidebar);
  border-right: 1px solid var(--border-subtle);
  padding: 14px 10px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.side-label {
  padding: 4px 10px 8px;
  font-size: 10px;
  letter-spacing: 1px;
  font-weight: 700;
  color: var(--text-muted);
}

.side-link {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 10px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  text-decoration: none;
  transition: all 0.15s ease;
}

.side-link:hover {
  background: var(--bg-subtle);
  color: var(--text-primary);
}

.side-link.active {
  background: var(--accent-soft);
  color: var(--accent-primary);
  font-weight: 600;
}

.side-icon {
  width: 22px;
  height: 22px;
  border-radius: 6px;
  background: var(--bg-subtle);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  flex: none;
}

.content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  padding: 12px 20px 20px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: var(--bg-canvas);
}

.content > * {
  flex: 1;
  min-height: 0;
}

/* ==========================================================================
 * 表格：右侧操作列吸边固定 + 横向滚动条沉到卡片最底部
 * 之前表格高度只包住数据行，列展示不完时横向滚动条贴在表头下方；
 * 这里让表格撑满 .page-body，滚动条自然落在内容区底部（分页栏上方）。
 * ========================================================================== */
.page-body {
  display: flex;
  flex-direction: column;
}

/* 常规列表页：表格是 .page-body 的直接子元素 */
.page-body > .arco-table {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.page-body > .arco-table > .arco-table-container {
  flex: 1;
  min-height: 0;
}

/* BOM 这类「统计条 + 过滤栏 + 表格」的复合页面 */
.page-body > .bom-container {
  flex: 1;
  min-height: 0;
}
.page-body > .bom-container > .tab-content {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.page-body > .bom-container > .tab-content > .filter-bar {
  flex: none;
}
.page-body > .bom-container > .tab-content > .arco-table {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.page-body > .bom-container > .tab-content > .arco-table > .arco-table-container {
  flex: 1;
  min-height: 0;
}

/* 全局表格表头统一主题同色：随主题自适应淡色微调（var(--bg-subtle)），彻底告别死灰或生硬纯白 */
.page-body .arco-table-th,
.arco-table-th {
  background-color: var(--bg-subtle) !important;
  color: var(--text-muted) !important;
  font-weight: 600;
}

/* 固定列必须有实底，横向滚动时内容不会从底下透出来 */
.page-body .arco-table-th.arco-table-col-fixed-right,
.arco-table-th.arco-table-col-fixed-right,
.page-body .arco-table-th.arco-table-col-fixed-left,
.arco-table-th.arco-table-col-fixed-left {
  background-color: var(--bg-subtle) !important;
}
.page-body .arco-table-td.arco-table-col-fixed-right {
  background-color: var(--bg-surface) !important;
  box-shadow: -6px 0 10px -8px rgba(15, 23, 42, 0.35);
}

/* 固定操作列：单元格内容铺满并居中，避免列宽富余时右侧露出一块空缺 */
.page-body .arco-table-td.arco-table-col-fixed-right .arco-table-cell,
.page-body .arco-table-th.arco-table-col-fixed-right .arco-table-cell {
  width: 100%;
  justify-content: center !important;
  padding-left: 6px;
  padding-right: 6px;
}

.page-body .arco-table-td.arco-table-col-fixed-right .arco-space {
  display: flex;
  width: 100%;
  justify-content: center;
  align-items: center;
}

/* 底部横向与纵向滚动条：加粗到 8px，明确可见且位于表格最下方 */
.arco-table-content-scroll-x::-webkit-scrollbar,
.arco-table-body::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}
.arco-table-content-scroll-x::-webkit-scrollbar-track,
.arco-table-body::-webkit-scrollbar-track {
  background: var(--bg-subtle);
}
.arco-table-content-scroll-x::-webkit-scrollbar-thumb,
.arco-table-body::-webkit-scrollbar-thumb {
  background: var(--border-strong);
  border-radius: 8px;
}
.arco-table-content-scroll-x::-webkit-scrollbar-thumb:hover,
.arco-table-body::-webkit-scrollbar-thumb:hover {
  background: var(--accent-primary);
}

/* --------------------------------------------------------------------------
 * 横向滚动条不再压住最后一行：表格内容与滚动容器底边之间留出滚动条高度
 * （原生滚动条会占用容器底部空间，内容贴底时就会盖住行文字）
 * 弹窗内的表格不在 .page-body 里，所以这里不加作用域限制。
 * -------------------------------------------------------------------------- */
.arco-table-body .arco-table-element,
.arco-table-content-scroll-x .arco-table-element {
  margin-bottom: 10px;
}

/* ==========================================================================
 * 全局统一按钮与交互圆角：对齐 8px 现代工业设计风格（与 search-composite / 卡片等同）
 * ========================================================================== */
.arco-btn {
  border-radius: 8px !important;
}

.arco-btn-size-mini {
  border-radius: 6px !important;
}

.arco-btn-shape-circle {
  border-radius: 50% !important;
}

.arco-btn-shape-round {
  border-radius: 99px !important;
}

/* 工具栏查询与重置按钮质感 */
.toolbar .arco-btn-secondary,
.toolbar-ux .arco-btn-secondary,
.process-toolbar .arco-btn-secondary,
.toolbar .arco-btn-default,
.toolbar-ux .arco-btn-default,
.process-toolbar .arco-btn-default {
  background: var(--color-fill-2, #f2f3f5);
  border: 1px solid var(--color-border-2, #e5e6eb);
  color: var(--color-text-2, #4e5969);
  border-radius: 8px !important;
}

.toolbar .arco-btn-secondary:hover,
.toolbar-ux .arco-btn-secondary:hover,
.process-toolbar .arco-btn-secondary:hover,
.toolbar .arco-btn-default:hover,
.toolbar-ux .arco-btn-default:hover,
.process-toolbar .arco-btn-default:hover {
  background: var(--color-fill-3, #e5e6eb);
  border-color: var(--color-border-3, #c9cdd4);
  color: var(--color-text-1, #1d2129);
}
</style>
