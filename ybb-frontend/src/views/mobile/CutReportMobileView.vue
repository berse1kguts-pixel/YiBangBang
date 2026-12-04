<template>
  <div class="mobile-page">
    <div class="mobile-header">
      <span class="mobile-title">裁剪报工</span>
      <span class="mobile-sub">床次工票扫码报工</span>
    </div>

    <div v-if="loading" class="state-box">正在加载工票...</div>

    <div v-else-if="errorMsg" class="state-box">
      <div class="state-title">工票加载失败</div>
      <div class="state-text">{{ errorMsg }}</div>
      <a-button type="primary" long @click="loadTicket">重新加载</a-button>
    </div>

    <template v-else-if="ticket">
      <div class="card">
        <div class="card-head">
          <div>
            <div class="plan-no">{{ ticket.cutPlanNo }}</div>
            <div class="muted">{{ ticket.productName || '-' }}</div>
          </div>
          <a-tag :color="statusColor" size="small">{{ statusText }}</a-tag>
        </div>
        <div class="meta-grid">
          <div><span class="muted">床号</span><b>{{ ticket.bedNo }}</b></div>
          <div><span class="muted">层数</span><b>{{ ticket.layerCount || '-' }}</b></div>
          <div><span class="muted">计划</span><b>{{ formatQty(ticket.planQty) }}</b></div>
          <div><span class="muted">已报</span><b>{{ formatQty(ticket.actualQty) }}</b></div>
          <div><span class="muted">班组</span><b>{{ ticket.teamName || '-' }}</b></div>
          <div><span class="muted">日期</span><b>{{ ticket.cutDate || '-' }}</b></div>
        </div>
      </div>

      <div v-if="!ticket.reportable" class="notice">
        该床次当前不可报工（计划未下达、已关闭或已报满）。
      </div>

      <div class="card">
        <div class="section-title">
          报工数量
          <span class="muted">按实际裁剪件数填写</span>
        </div>
        <div v-for="size in ticket.sizes" :key="size.cutPlanSizeId" class="size-row">
          <div class="size-label">
            <span class="size-color">{{ size.colorName || '-' }}</span>
            <span class="size-code">{{ size.sizeCode || '-' }}</span>
            <span class="muted size-remain">
              剩余 {{ formatQty(size.remainQty) }} / 计划 {{ formatQty(size.planQty) }}
            </span>
          </div>
          <a-input-number
            v-model="qty[size.cutPlanSizeId]"
            :min="0"
            :max="Number(size.remainQty || 0)"
            :precision="0"
            :disabled="!ticket.reportable || Number(size.remainQty || 0) <= 0"
            size="large"
            style="width: 130px"
          />
        </div>
      </div>

      <div class="card">
        <div class="section-title">备注</div>
        <a-textarea v-model="remark" :max-length="100" placeholder="选填" :auto-size="{ minRows: 2, maxRows: 4 }" />
      </div>

      <div class="bottom-bar">
        <div class="bottom-total">
          合计 <b>{{ formatQty(totalQty) }}</b> 件
        </div>
        <a-button
          type="primary"
          size="large"
          :loading="submitting"
          :disabled="!ticket.reportable || totalQty <= 0"
          @click="submit"
        >
          提交报工
        </a-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { fetchCutBedTicket, submitCutReport } from '@/api/cutting'

const route = useRoute()
const token = String(route.query.token || '')
const loading = ref(false)
const submitting = ref(false)
const errorMsg = ref('')
const ticket = ref(null)
const remark = ref('')
const qty = reactive({})

const totalQty = computed(() =>
  Object.values(qty).reduce((sum, value) => sum + (Number(value) || 0), 0)
)

const statusText = computed(() => {
  return { DRAFT: '未下达', CONFIRMED: '已下达', CLOSED: '已关闭' }[ticket.value?.status] || '-'
})

const statusColor = computed(() => {
  return { DRAFT: 'gray', CONFIRMED: 'cyan', CLOSED: 'gray' }[ticket.value?.status] || 'gray'
})

function formatQty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  return Number.isNaN(num) ? String(value) : String(Math.round(num * 100) / 100)
}

async function loadTicket() {
  if (!token) {
    errorMsg.value = '缺少工票二维码参数，请重新扫描床次工票二维码'
    return
  }
  loading.value = true
  errorMsg.value = ''
  try {
    ticket.value = await fetchCutBedTicket({ token })
    Object.keys(qty).forEach((key) => delete qty[key])
    ;(ticket.value?.sizes || []).forEach((size) => {
      qty[size.cutPlanSizeId] = 0
    })
  } catch (e) {
    errorMsg.value = e.message || '网络异常'
  } finally {
    loading.value = false
  }
}

async function submit() {
  const sizes = (ticket.value?.sizes || [])
    .filter((size) => Number(qty[size.cutPlanSizeId] || 0) > 0)
    .map((size) => ({ cutPlanSizeId: size.cutPlanSizeId, reportQty: Number(qty[size.cutPlanSizeId]) }))
  if (!sizes.length) {
    Message.warning('请填写报工数量')
    return
  }
  submitting.value = true
  try {
    const data = await submitCutReport({ token, remark: remark.value, sizes })
    Message.success(`报工成功：${data?.reportNo || ''}`)
    remark.value = ''
    await loadTicket()
  } catch (e) {
    Message.error('报工失败: ' + (e.message || '网络异常'))
  } finally {
    submitting.value = false
  }
}

onMounted(loadTicket)
</script>

<style scoped>
.mobile-page {
  min-height: 100vh;
  background: var(--color-fill-2);
  padding: 0 12px 96px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.mobile-header {
  padding: 18px 4px 6px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.mobile-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-1);
}

.mobile-sub {
  font-size: 12px;
  color: var(--color-text-4);
}

.state-box {
  margin-top: 40px;
  background: #fff;
  border-radius: 10px;
  padding: 24px 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--color-text-3);
}

.state-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
}

.state-text {
  text-align: center;
  line-height: 1.6;
}

.card {
  background: #fff;
  border-radius: 10px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.plan-no {
  font-size: 16px;
  font-weight: 700;
  font-family: monospace, SFMono-Regular, Consolas;
  color: var(--color-text-1);
}

.muted {
  font-size: 12px;
  color: var(--color-text-4);
}

.meta-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.meta-grid div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 13px;
  color: var(--color-text-1);
}

.notice {
  background: rgb(var(--warning-1));
  color: rgb(var(--warning-7));
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.5;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-1);
}

.size-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 0;
  border-bottom: 1px solid var(--color-neutral-2);
}

.size-row:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.size-label {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.size-color {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-1);
}

.size-code {
  font-size: 13px;
  color: var(--color-text-2);
}

.size-remain {
  font-size: 11px;
}

.bottom-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  background: #fff;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.06);
}

.bottom-total {
  font-size: 13px;
  color: var(--color-text-3);
}

.bottom-total b {
  font-size: 18px;
  color: rgb(var(--primary-6));
  font-family: monospace, SFMono-Regular, Consolas;
}
</style>
