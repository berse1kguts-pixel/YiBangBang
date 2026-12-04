<template>
  <div class="page">
    <div class="page-card">
      <div v-if="$slots.toolbar" class="page-toolbar">
        <slot name="toolbar" />
      </div>
      <div class="page-body">
        <slot />
      </div>
      <div v-if="$slots.footer" class="page-footer">
        <slot name="footer" />
      </div>
    </div>
  </div>
</template>
