<template>
  <div class="pagination-bar" :class="[`align-${align}`]">
    <a-pagination
      :total="total"
      :current="current"
      :page-size="pageSize"
      :page-size-options="pageSizeOptions"
      :hide-on-single-page="hideOnSinglePage"
      :show-total="showTotal"
      :show-page-size="showPageSize"
      :show-jumper="showJumper"
      :size="size"
      :simple="simple"
      @change="handleChange"
      @page-size-change="handlePageSizeChange"
    >
      <template v-if="$slots.total" #total="scope">
        <slot name="total" v-bind="scope" />
      </template>
    </a-pagination>
  </div>
</template>

<script setup>
defineProps({
  total: {
    type: Number,
    default: 0
  },
  current: {
    type: Number,
    default: 1
  },
  pageSize: {
    type: Number,
    default: 10
  },
  pageSizeOptions: {
    type: Array,
    default: () => [10, 20, 50, 100]
  },
  hideOnSinglePage: {
    type: Boolean,
    default: false
  },
  showTotal: {
    type: Boolean,
    default: true
  },
  showPageSize: {
    type: Boolean,
    default: true
  },
  showJumper: {
    type: Boolean,
    default: true
  },
  size: {
    type: String,
    default: 'medium'
  },
  simple: {
    type: Boolean,
    default: false
  },
  align: {
    type: String,
    default: 'right'
  }
})

const emit = defineEmits([
  'update:current',
  'update:pageSize',
  'change',
  'pageSizeChange'
])

function handleChange(page) {
  emit('update:current', page)
  emit('change', page)
}

function handlePageSizeChange(newSize) {
  emit('update:pageSize', newSize)
  emit('update:current', 1)
  emit('pageSizeChange', newSize)
}
</script>

<style scoped>
.pagination-bar {
  flex: none;
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: var(--color-bg-2, #ffffff);
  border-top: 1px solid var(--color-neutral-3, #f0f0f0);
}
.pagination-bar.align-right {
  justify-content: flex-end;
}
.pagination-bar.align-left {
  justify-content: flex-start;
}
.pagination-bar.align-center {
  justify-content: center;
}
</style>
