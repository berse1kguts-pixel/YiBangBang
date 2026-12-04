<template>
  <PageLayout>
    <template #toolbar>
      <a-input placeholder="按单号 / 款号搜索" allow-clear style="width: 240px" disabled />
      <a-button type="primary" disabled>查询</a-button>
      <div class="toolbar-right">
        <a-tag color="orange" size="small">原型演示</a-tag>
      </div>
    </template>

    <div class="proto-body">
      <div class="stat-grid">
        <div v-for="stat in stats" :key="stat.label" class="stat-card">
          <div class="stat-label">{{ stat.label }}</div>
          <div class="stat-value">{{ stat.value }}</div>
          <div class="stat-hint">{{ stat.hint }}</div>
        </div>
      </div>

      <a-table :data="demoRows" :pagination="false" row-key="id" :scroll="{ x: 860 }">
        <template #columns>
          <a-table-column title="单据编号" data-index="code" :width="160">
            <template #cell="{ record }">
              <span class="mono">{{ record.code }}</span>
            </template>
          </a-table-column>
          <a-table-column title="款号" data-index="styleNo" :width="140" />
          <a-table-column title="数量" data-index="qty" :width="100" />
          <a-table-column title="状态" data-index="state" :width="120">
            <template #cell="{ record }">
              <a-tag :color="record.state === '进行中' ? 'arcoblue' : 'green'" size="small">
                {{ record.state }}
              </a-tag>
            </template>
          </a-table-column>
          <a-table-column title="计划完成" data-index="dueDate" :width="140" />
          <a-table-column title="负责人" data-index="owner" :width="120" />
          <a-table-column title="备注" data-index="remark" />
        </template>
      </a-table>
    </div>

    <template #footer>
      <a-pagination :total="28" :current="1" :page-size="10" show-total disabled />
    </template>
  </PageLayout>
</template>

<script setup>
import PageLayout from '@/components/PageLayout.vue'

const stats = [
  { label: '今日计划', value: '1,280', hint: '件 · 共 6 张生产单' },
  { label: '已完成', value: '860', hint: '件 · 完成率 67%' },
  { label: '在制中', value: '420', hint: '件 · 3 条产线' },
  { label: '异常预警', value: '2', hint: '项 · 待处理' }
]

const demoRows = [
  {
    id: 1,
    code: 'MO-20261111-001',
    styleNo: 'ST-8821',
    qty: 320,
    state: '进行中',
    dueDate: '2026-11-15',
    owner: '张三',
    remark: '面料已到齐'
  },
  {
    id: 2,
    code: 'MO-20261111-002',
    styleNo: 'ST-8835',
    qty: 260,
    state: '进行中',
    dueDate: '2026-11-16',
    owner: '李四',
    remark: '等待裁剪'
  },
  {
    id: 3,
    code: 'MO-20261110-009',
    styleNo: 'ST-8790',
    qty: 180,
    state: '已完成',
    dueDate: '2026-11-10',
    owner: '王五',
    remark: '-'
  }
]
</script>

<style scoped>
.proto-body {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.stat-card {
  border: 1px solid var(--border-subtle);
  border-radius: 10px;
  padding: 14px 16px;
  background: linear-gradient(180deg, var(--bg-surface), var(--bg-subtle));
}

.stat-label {
  font-size: 12px;
  color: var(--text-muted);
}

.stat-value {
  margin-top: 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -0.3px;
}

.stat-hint {
  margin-top: 4px;
  font-size: 11px;
  color: var(--text-muted);
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
