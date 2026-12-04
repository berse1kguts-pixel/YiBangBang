<template>
  <PageLayout>
    <template #toolbar>
      <div class="filter-bar">
        <a-input
          v-model="query.keyword"
          placeholder="搜索报工单号 / 单据号 / 商品"
          allow-clear
          style="width: 250px"
          @press-enter="search"
        >
          <template #prefix><icon-search /></template>
        </a-input>
        <a-select v-model="query.reportType" placeholder="全部报工类型" allow-clear style="width: 150px">
          <a-option value="CUTTING">裁剪报工</a-option>
          <a-option value="SEWING">缝制报工</a-option>
        </a-select>
        <a-range-picker
          v-model="query.dateRange"
          value-format="YYYY-MM-DD"
          style="width: 240px"
          @change="search"
        />
        <a-button type="primary" @click="search">
          <template #icon><icon-search /></template>查询
        </a-button>
        <a-button @click="resetFilter">
          <template #icon><icon-refresh /></template>重置
        </a-button>
      </div>
      <div class="toolbar-right">
        <a-button type="primary" @click="openSew">
          <template #icon><icon-qrcode /></template>扫码报工
        </a-button>
      </div>
    </template>

    <div class="page-content">
      <div class="tab-panel">
        <div ref="tableWrap" class="table-wrap">
          <a-table
            :data="reports"
            :loading="loading"
            :pagination="false"
            row-key="id"
            :scroll="{ x: 2100, y: tableHeight }"
            :style="{ '--table-body-height': tableHeight + 'px' }"
          >
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (query.page - 1) * query.size + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="报工日期" :width="160">
                <template #cell="{ record }"><span class="mono">{{ formatTime(record.reportTime) }}</span></template>
              </a-table-column>
              <a-table-column title="报工单号" :width="170">
                <template #cell="{ record }"><span class="mono bold">{{ record.reportNo }}</span></template>
              </a-table-column>
              <a-table-column title="报工类型" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag size="small" :color="record.reportType === 'SEWING' ? 'green' : 'arcoblue'">
                    {{ reportTypeLabel(record.reportType) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="扎号" :width="150">
                <template #cell="{ record }">
                  <span class="mono">{{ record.reportType === 'SEWING' ? (record.bundleNo || '-') : '-' }}</span>
                </template>
              </a-table-column>
              <a-table-column title="工序" :width="180">
                <template #cell="{ record }">
                  <span>{{ record.reportType === 'SEWING' ? (record.stepName || '-') : '-' }}</span>
                </template>
              </a-table-column>
              <a-table-column title="裁剪单号" :width="170">
                <template #cell="{ record }"><span class="mono">{{ record.cutPlanNo }}</span></template>
              </a-table-column>
              <a-table-column title="床号" :width="80" align="center">
                <template #cell="{ record }"><span class="mono">{{ record.bedNo || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="商品编码" :width="150" ellipsis>
                <template #cell="{ record }"><span class="mono">{{ record.productNumber || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="商品名称" :width="200" ellipsis>
                <template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="颜色" :width="110">
                <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="尺码" :width="90" align="center">
                <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="裁剪班组" :width="110" align="center">
                <template #cell="{ record }"><span>{{ record.teamName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="报工数量" :width="110" align="right">
                <template #cell="{ record }"><span class="cell-num">{{ formatQty(record.totalQty) }}</span></template>
              </a-table-column>
              <a-table-column title="来源" :width="90" align="center">
                <template #cell="{ record }">
                  <a-tag :color="formatSourceColor(record.source)" size="small">
                    {{ formatSourceText(record.source) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="报工人" :width="110" align="center">
                <template #cell="{ record }"><span class="text-muted">{{ record.reportUser || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="操作" :width="90" fixed="right">
                <template #cell="{ record }">
                  <a-button type="text" size="small" @click="openDetail(record)">查看</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>
    </div>

    <template #footer>
      <a-pagination
        :total="total"
        :current="query.page"
        :page-size="query.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handlePageChange"
        @page-size-change="handlePageSizeChange"
      />
    </template>
  </PageLayout>

  <!-- ==================== 报工详情 ==================== -->
  <a-drawer v-model:visible="detailVisible" title="报工详情" width="min(900px, 95vw)" :footer="false" unmount-on-close>
    <div v-if="detail" class="detail-body">
      <a-descriptions :column="2" bordered size="medium">
        <a-descriptions-item label="报工单号">{{ detail.reportNo }}</a-descriptions-item>
        <a-descriptions-item label="报工时间">{{ formatTime(detail.reportTime) }}</a-descriptions-item>
        <a-descriptions-item label="报工类型">{{ reportTypeLabel(detail.reportType) }}</a-descriptions-item>
        <a-descriptions-item label="报工来源">{{ formatSourceDetail(detail.source) }}</a-descriptions-item>
        <a-descriptions-item v-if="detail.reportType === 'SEWING'" label="扎号">{{ detail.bundleNo || '-' }}</a-descriptions-item>
        <a-descriptions-item v-if="detail.reportType === 'SEWING'" label="工序">{{ detail.stepName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="颜色 / 尺码">{{ [detail.colorName, detail.sizeCode].filter(Boolean).join(' / ') || '-' }}</a-descriptions-item>
        <a-descriptions-item label="裁剪单号">{{ detail.cutPlanNo }}</a-descriptions-item>
        <a-descriptions-item label="床号">{{ detail.bedNo }}</a-descriptions-item>
        <a-descriptions-item label="商品">{{ detail.productName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="商品编码">{{ detail.productNumber || '-' }}</a-descriptions-item>
        <a-descriptions-item label="裁剪班组">{{ detail.teamName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="报工人">{{ detail.reportUser || '-' }}</a-descriptions-item>
        <a-descriptions-item label="报工数量">{{ formatQty(detail.totalQty) }}</a-descriptions-item>
        <a-descriptions-item label="备注" :span="2">{{ detail.remark || '-' }}</a-descriptions-item>
      </a-descriptions>

      <div class="detail-section-title">
        {{ detail.reportType === 'SEWING' ? '扎包尺码（一扎=一色一码）' : '尺码明细' }}
        <span v-if="detail.reportType === 'SEWING'" class="section-hint text-muted">缝制按整扎报工，尺码取扎包快照，件数为本次报工量</span>
      </div>
      <a-table :data="detail.sizes || []" :pagination="false" row-key="id" size="small">
        <template #columns>
          <a-table-column title="颜色" :width="140" align="center">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="120" align="center">
            <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="报工件数" :width="140" align="right">
            <template #cell="{ record }"><span class="mono bold">{{ formatQty(record.reportQty) }}</span></template>
          </a-table-column>
        </template>
      </a-table>
    </div>
  </a-drawer>

  <!-- ==================== 新建报工 ==================== -->
  <a-modal
    v-model:visible="reportVisible"
    title="新建裁剪报工"
    width="min(920px, 96vw)"
    :on-before-ok="submitReport"
    :ok-loading="reportSaving"
    :mask-closable="false"
    unmount-on-close
  >
    <div class="report-body">
      <a-form :model="reportForm" layout="vertical">
        <div class="form-grid">
          <a-form-item label="裁剪计划" required>
            <a-select
              v-model="reportForm.cutPlanId"
              placeholder="请选择已下达的裁剪计划"
              allow-search
              @change="handlePlanChange"
            >
              <a-option v-for="plan in planOptions" :key="plan.id" :value="plan.id">
                {{ plan.cutPlanNo }} · {{ plan.productName || '-' }}
              </a-option>
            </a-select>
          </a-form-item>
          <a-form-item label="床次" required>
            <a-select
              v-model="reportForm.bedId"
              placeholder="请选择床次"
              :disabled="!reportForm.cutPlanId"
              @change="handleBedChange"
            >
              <a-option v-for="bed in bedOptions" :key="bed.id" :value="bed.id">
                床次 {{ bed.bedNo }} · 计划 {{ formatQty(bed.planQty) }} / 已报 {{ formatQty(bed.actualQty) }}
              </a-option>
            </a-select>
          </a-form-item>
          <a-form-item label="扫码工票">
            <a-button :disabled="!reportForm.bedId" @click="printSelectedTicket">打印床票</a-button>
          </a-form-item>
          <a-form-item label="备注">
            <a-input v-model="reportForm.remark" :max-length="200" placeholder="选填" />
          </a-form-item>
        </div>
      </a-form>

      <div class="detail-section-title">
        报工尺码明细
        <span class="section-hint text-muted">填写本床实际裁剪件数，不可超过剩余数量</span>
        <span class="total-inline">本床合计：<b>{{ formatQty(reportTotal) }}</b></span>
      </div>
      <div class="size-area">
        <a-table
          :data="bedSizes"
          :pagination="false"
          row-key="id"
          size="small"
          :scroll="{ y: 300 }"
          :loading="sizesLoading"
        >
          <template #columns>
            <a-table-column title="颜色" :width="140" align="center">
              <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="尺码" :width="110" align="center">
              <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="计划件数" :width="120" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.planQty) }}</span></template>
            </a-table-column>
            <a-table-column title="已报工" :width="110" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.actualQty) }}</span></template>
            </a-table-column>
            <a-table-column title="剩余可报" :width="110" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(remainQty(record)) }}</span></template>
            </a-table-column>
            <a-table-column title="本次报工" :width="160" align="center">
              <template #cell="{ record }">
                <a-input-number
                  :model-value="reportForm.qty[record.id]"
                  :min="0"
                  :max="remainQty(record)"
                  :precision="0"
                  :disabled="remainQty(record) <= 0"
                  style="width: 120px"
                  @update:model-value="(value) => setQty(record.id, value)"
                />
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>
    </div>
  </a-modal>

  <!-- ==================== 统一扫码报工 ==================== -->
  <a-modal
    v-model:visible="sewVisible"
    title="扫码报工"
    width="min(860px, 96vw)"
    :footer="false"
    :mask-closable="false"
    unmount-on-close
  >
    <div class="sew-body">
      <div class="scan-bar">
        <a-input
          ref="scanInput"
          v-model="scanNo"
          placeholder="请扫描扎号或床次工票二维码（扫码枪扫码后回车）"
          size="large"
          allow-clear
          @press-enter="doScan"
        >
          <template #prefix><icon-qrcode /></template>
          <template #suffix>
            <a-button type="primary" size="small" :loading="scanLoading" @click="doScan">识别</a-button>
          </template>
        </a-input>
        <div class="scan-hint">
          <a-tooltip content="系统自动识别：扫扎号进入工序报工，扫床次工票进入裁剪报工" position="top">
            <icon-question-circle class="hint-icon" />
          </a-tooltip>
          <a-link size="small" @click="openManualReport">裁剪报工</a-link>
        </div>
      </div>

      <template v-if="scanned && scanType === 'BUNDLE'">
        <div class="sew-bundle-card">
          <div class="bundle-card-top">
            <span class="bundle-no">{{ scanData.bundleNo }}</span>
            <a-tag size="small" color="arcoblue">{{ bundleStatusLabel(scanData.status) }}</a-tag>
            <a-tag size="small" color="green">扎号</a-tag>
          </div>
          <div class="bundle-card-grid">
            <div><span class="k">商品</span><span class="v">{{ scanData.productName || '-' }} <em>{{ scanData.productNumber || '' }}</em></span></div>
            <div><span class="k">颜色 / 尺码</span><span class="v">{{ scanData.colorName || '-' }} / {{ scanData.sizeCode || '-' }}</span></div>
            <div><span class="k">裁剪单 / 床次</span><span class="v mono">{{ scanData.cutPlanNo || '-' }} · {{ scanData.bedNo || '-' }}</span></div>
            <div><span class="k">本扎件数</span><span class="v strong">{{ formatQty(scanData.qty) }} 件</span></div>
          </div>
        </div>

        <div class="detail-section-title">
          工艺路线工序 · {{ scanData.routingName || '-' }}
          <span class="section-hint text-muted">从当前工序起按顺序勾选，可连续选多道；并行工序需整组勾选；裁床拉布与主料裁剪按扎单独立报工，与裁床报工分开统计</span>
        </div>
        <div class="step-grid">
          <button
            v-for="step in scanData.steps"
            :key="step.stepId"
            class="step-card"
            :class="{
              active: selectedStepIds.includes(step.stepId),
              'is-done': step.status === 'DONE'
            }"
            :disabled="step.status === 'DONE'"
            @click="toggleStep(step)"
          >
            <span class="step-seq">{{ step.stepSeq }}</span>
            <span class="step-name">{{ step.stepName }}</span>
            <span class="step-price">{{ step.piecePrice != null ? '¥' + step.piecePrice + '/件' : '未设工价' }}</span>
            <span class="step-progress" v-if="step.status === 'DONE'">已报满</span>
            <span class="step-progress" v-else-if="step.status === 'READY'">待报 {{ formatQty(step.remainQty) }} 件</span>
            <span class="step-tag" v-if="step.parallelGroup">并行</span>
          </button>
          <div v-if="!scanData.steps?.length" class="empty-steps">该工艺路线暂无工序</div>
        </div>

        <div class="sew-submit-bar">
          <span class="submit-summary">
            已选 <b>{{ selectedStepIds.length }}</b> 道工序 · 本次报工数量
            <a-input-number
              v-model="sewQty"
              :min="0"
              :max="qtyLimit"
              :precision="0"
              size="small"
              style="width: 110px; margin: 0 6px"
            />
            件（最多 {{ formatQty(qtyLimit) }}）
          </span>
          <a-button type="primary" :loading="sewSaving" :disabled="!selectedStepIds.length || !(sewQty > 0)" @click="submitSew">
            确认报工
          </a-button>
        </div>
      </template>

      <template v-if="scanned && scanType === 'TICKET'">
        <div class="sew-bundle-card">
          <div class="bundle-card-top">
            <span class="bundle-no">{{ ticketData.cutPlanNo }}</span>
            <a-tag size="small" color="orange">床次工票</a-tag>
            <a-tag size="small" :color="ticketData.reportable ? 'green' : 'gray'">{{ ticketStatusLabel }}</a-tag>
          </div>
          <div class="bundle-card-grid">
            <div><span class="k">商品</span><span class="v">{{ ticketData.productName || '-' }} <em>{{ ticketData.productNumber || '' }}</em></span></div>
            <div><span class="k">床号 / 层数</span><span class="v">{{ ticketData.bedNo || '-' }} / {{ ticketData.layerCount ?? '-' }}</span></div>
            <div><span class="k">裁剪班组</span><span class="v">{{ ticketData.teamName || '-' }}</span></div>
            <div><span class="k">计划 / 已报</span><span class="v strong">{{ formatQty(ticketData.planQty) }} / {{ formatQty(ticketData.actualQty) }} 件</span></div>
          </div>
        </div>

        <div class="detail-section-title">
          报工尺码明细
          <span class="section-hint text-muted">填写本床实际裁剪件数</span>
          <span class="total-inline">本次合计：<b>{{ formatQty(ticketTotal) }}</b></span>
        </div>
        <div class="table-area">
          <a-table :data="ticketData.sizes || []" :pagination="false" row-key="cutPlanSizeId" size="small" :scroll="{ y: 240 }">
            <template #columns>
              <a-table-column title="颜色" :width="120" align="center"><template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template></a-table-column>
              <a-table-column title="尺码" :width="90" align="center"><template #cell="{ record }"><span class="mono">{{ record.sizeCode || '-' }}</span></template></a-table-column>
              <a-table-column title="计划" :width="90" align="right"><template #cell="{ record }"><span class="mono">{{ formatQty(record.planQty) }}</span></template></a-table-column>
              <a-table-column title="已报" :width="90" align="right"><template #cell="{ record }"><span class="mono">{{ formatQty(record.actualQty) }}</span></template></a-table-column>
              <a-table-column title="剩余" :width="90" align="right"><template #cell="{ record }"><span class="mono">{{ formatQty(record.remainQty) }}</span></template></a-table-column>
              <a-table-column title="本次报工" :width="140" align="center">
                <template #cell="{ record }">
                  <a-input-number
                    :model-value="ticketQty[record.cutPlanSizeId]"
                    :min="0"
                    :max="Number(record.remainQty || 0)"
                    :precision="0"
                    :disabled="!ticketData.reportable || Number(record.remainQty || 0) <= 0"
                    size="small"
                    style="width: 110px"
                    @update:model-value="(v) => setTicketQty(record.cutPlanSizeId, v)"
                  />
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>

        <div class="sew-submit-bar">
          <span class="submit-summary">本次报工合计：<b>{{ formatQty(ticketTotal) }}</b> 件</span>
          <a-button type="primary" :loading="sewSaving" :disabled="!ticketData.reportable || ticketTotal <= 0" @click="submitTicket">
            确认报工
          </a-button>
        </div>
      </template>
    </div>
  </a-modal>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import { IconQrcode, IconQuestionCircle, IconRefresh, IconSearch } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchCutPlanDetail,
  fetchCutPlans,
  fetchCutReportDetail,
  fetchCutReports,
  fetchCutBedTicket,
  submitCutReport
} from '@/api/cutting'
import { printBedTickets } from '@/utils/bedTicket'
import { sewScan, sewReport } from '@/api/sew'
import { enumLabel } from '@/utils/enums'

// -------------------- 列表 --------------------
const reports = ref([])
const loading = ref(false)
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', reportType: undefined, dateRange: [] })

const tableWrap = ref(null)
const tableHeight = ref(400)
let resizeObserver = null

function measureHeight() {
  if (tableWrap.value) {
    tableHeight.value = Math.max(120, tableWrap.value.clientHeight - 48)
  }
}

async function loadReports() {
  loading.value = true
  try {
    const [startDate, endDate] = query.dateRange || []
    const data = await fetchCutReports({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      reportType: query.reportType || undefined,
      startDate: startDate || undefined,
      endDate: endDate || undefined
    })
    reports.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    Message.error('加载报工记录失败: ' + (e.message || '网络异常'))
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  loadReports()
}

function resetFilter() {
  query.keyword = ''
  query.reportType = undefined
  query.dateRange = []
  query.page = 1
  loadReports()
}

function handlePageChange(page) {
  query.page = page
  loadReports()
}

function handlePageSizeChange(size) {
  query.size = size
  query.page = 1
  loadReports()
}

// -------------------- 详情 --------------------
const detailVisible = ref(false)
const detail = ref(null)

async function openDetail(record) {
  try {
    detail.value = await fetchCutReportDetail(record.id)
    detailVisible.value = true
  } catch (e) {
    Message.error('加载报工详情失败: ' + (e.message || '网络异常'))
  }
}

// -------------------- 统一扫码报工 --------------------
const sewVisible = ref(false)
const scanInput = ref(null)
const scanNo = ref('')
const scanLoading = ref(false)
const sewSaving = ref(false)
const scanned = ref(false)
const scanType = ref('') // BUNDLE | TICKET
const scanData = ref({ steps: [] })
const selectedStepIds = ref([])
const sewQty = ref(0)
const ticketData = ref(null)
const ticketNo = ref('')
const ticketQty = reactive({})

const selectedSteps = computed(() =>
  (scanData.value.steps || []).filter((s) => selectedStepIds.value.includes(s.stepId))
)
const qtyLimit = computed(() => {
  const list = selectedSteps.value
  if (!list.length) return 0
  return Math.min(...list.map((s) => Number(s.remainQty || 0)))
})
const ticketTotal = computed(() =>
  Object.values(ticketQty).reduce((sum, v) => sum + (Number(v) || 0), 0)
)
const ticketStatusLabel = computed(() => {
  if (ticketData.value?.status === 'CONFIRMED') return '已下达'
  if (ticketData.value?.status === 'DRAFT') return '未下达'
  if (ticketData.value?.status === 'CLOSED') return '已关闭'
  return '-'
})

function openSew() {
  scanNo.value = ''
  scanned.value = false
  scanType.value = ''
  scanData.value = { steps: [] }
  ticketData.value = null
  ticketNo.value = ''
  Object.keys(ticketQty).forEach((k) => delete ticketQty[k])
  selectedStepIds.value = []
  sewQty.value = 0
  sewVisible.value = true
  nextTick(() => scanInput.value?.focus())
}

function openManualReport() {
  sewVisible.value = false
  openReport()
}

/** 从扫码内容中提取床次工票 token（工票二维码是 URL: .../m/cut-report?token=xxx） */
function extractTicketToken(text) {
  try {
    const url = new URL(text)
    const token = url.searchParams.get('token')
    return token || null
  } catch (e) {
    // 不是完整 URL，可能是纯 token 或扎号
    const match = String(text).match(/[?&]token=([^&]+)/)
    if (match) return decodeURIComponent(match[1])
    return null
  }
}

async function doScan() {
  const raw = String(scanNo.value || '').trim()
  if (!raw) {
    Message.warning('请扫描扎号或工票二维码')
    return
  }
  scanLoading.value = true
  const token = extractTicketToken(raw)
  if (token) {
    // 床次工票 → 裁剪报工
    try {
      ticketData.value = await fetchCutBedTicket({ token })
      ticketNo.value = token
      Object.keys(ticketQty).forEach((k) => delete ticketQty[k])
      ;(ticketData.value.sizes || []).forEach((s) => { ticketQty[s.cutPlanSizeId] = 0 })
      scanType.value = 'TICKET'
      scanned.value = true
    } catch (e) {
      scanned.value = false
      Message.error(e.message || '工票识别失败')
    }
  } else {
    // 扎号 → 工序报工
    try {
      scanData.value = await sewScan(raw)
      scanType.value = 'BUNDLE'
      scanned.value = true
      selectedStepIds.value = []
      sewQty.value = Number(scanData.value.reportableQty || 0)
    } catch (e) {
      scanned.value = false
      Message.error(e.message || '扎号识别失败')
    }
  }
  scanLoading.value = false
}

function setTicketQty(sizeId, value) {
  ticketQty[sizeId] = Number(value) || 0
}

/** 勾选工序：并行组整组联动，只能从当前单元起连续选，不能跳 */
function toggleStep(step) {
  if (step.status === 'DONE' || step.status === 'LOCKED') return
  const all = scanData.value.steps || []
  const active = scanData.value.activeUnitIndex
  const checked = selectedStepIds.value.includes(step.stepId)

  // 同单元（并行组）的候选工序
  const unitSteps = all.filter((s) => s.unitIndex === step.unitIndex && s.status !== 'DONE')
  const ids = new Set(selectedStepIds.value)
  if (!checked) {
    // 选中：并行组整组加入
    unitSteps.forEach((s) => ids.add(s.stepId))
    // 连续性：不能跳过当前单元之前的未选单元
    const selectedUnits = new Set(all.filter((s) => ids.has(s.stepId)).map((s) => s.unitIndex))
    for (let u = active; u < step.unitIndex; u++) {
      const unitHasPending = all.some((s) => s.unitIndex === u && s.status !== 'DONE')
      if (unitHasPending && !selectedUnits.has(u)) {
        Message.warning('请先勾选前面未报的工序，不能跳工序')
        return
      }
    }
  } else {
    // 取消：并行组整组移除；若后面单元已选，则不允许取消前面的（保持连续）
    const maxUnit = Math.max(...all.filter((s) => ids.has(s.stepId)).map((s) => s.unitIndex))
    if (step.unitIndex < maxUnit) {
      Message.warning('请先取消后面已选的工序')
      return
    }
    unitSteps.forEach((s) => ids.delete(s.stepId))
  }
  selectedStepIds.value = Array.from(ids)
  const limit = qtyLimit.value
  if (sewQty.value > limit || !(sewQty.value > 0)) sewQty.value = limit
}

async function submitSew() {
  if (!selectedStepIds.value.length) {
    Message.warning('请选择报工工序')
    return
  }
  if (!(sewQty.value > 0)) {
    Message.warning('请输入报工数量')
    return
  }
  sewSaving.value = true
  try {
    const flows = await sewReport({
      bundleNo: scanData.value.bundleNo,
      routingId: scanData.value.routingId,
      routingStepIds: selectedStepIds.value,
      qty: sewQty.value
    })
    const names = (flows || []).map((f) => f.stepName).filter(Boolean).join('、')
    Message.success(`报工成功：${sewQty.value} 件${names ? ' · ' + names : ''}`)
    loadReports()
    resetScan()
  } catch (e) {
    Message.error(e.message || '报工失败')
  } finally {
    sewSaving.value = false
  }
}

async function submitTicket() {
  const sizes = (ticketData.value.sizes || [])
    .filter((s) => Number(ticketQty[s.cutPlanSizeId] || 0) > 0)
    .map((s) => ({ cutPlanSizeId: s.cutPlanSizeId, reportQty: Number(ticketQty[s.cutPlanSizeId]) }))
  if (!sizes.length) {
    Message.warning('请填写报工数量')
    return
  }
  sewSaving.value = true
  try {
    const data = await submitCutReport({
      cutPlanId: ticketData.value.cutPlanId,
      bedId: ticketData.value.bedId,
      sizes
    })
    Message.success(`报工成功：${data?.reportNo || ''}，共 ${formatQty(data?.totalQty)} 件`)
    loadReports()
    resetScan()
  } catch (e) {
    Message.error(e.message || '报工失败')
  } finally {
    sewSaving.value = false
  }
}

function resetScan() {
  scanned.value = false
  scanType.value = ''
  scanNo.value = ''
  selectedStepIds.value = []
  sewQty.value = 0
  ticketData.value = null
  Object.keys(ticketQty).forEach((k) => delete ticketQty[k])
  nextTick(() => scanInput.value?.focus())
}

function bundleStatusLabel(status) {
  return enumLabel('bundleStatus', status)
}

// -------------------- 新建报工 --------------------
const reportVisible = ref(false)
const reportSaving = ref(false)
const planOptions = ref([])
const planDetail = ref(null)
const sizesLoading = ref(false)
const reportForm = reactive({
  cutPlanId: undefined,
  bedId: undefined,
  remark: '',
  qty: {}
})

const bedOptions = computed(() => planDetail.value?.beds || [])

const bedSizes = computed(() =>
  (planDetail.value?.sizes || []).filter((size) => size.bedId === reportForm.bedId)
)

const reportTotal = computed(() =>
  Object.values(reportForm.qty).reduce((sum, value) => sum + (Number(value) || 0), 0)
)

function remainQty(size) {
  return Math.max(0, Number(size.planQty || 0) - Number(size.actualQty || 0))
}

function setQty(sizeId, value) {
  reportForm.qty[sizeId] = Number(value) || 0
}

async function openReport() {
  Object.assign(reportForm, { cutPlanId: undefined, bedId: undefined, remark: '', qty: {} })
  planDetail.value = null
  reportVisible.value = true
  try {
    const data = await fetchCutPlans({ page: 1, size: 100, status: 'CONFIRMED' })
    planOptions.value = data?.records || []
  } catch (e) {
    Message.error('加载裁剪计划失败: ' + (e.message || '网络异常'))
  }
}

async function handlePlanChange() {
  reportForm.bedId = undefined
  reportForm.qty = {}
  planDetail.value = null
  if (!reportForm.cutPlanId) {
    return
  }
  sizesLoading.value = true
  try {
    planDetail.value = await fetchCutPlanDetail(reportForm.cutPlanId)
  } catch (e) {
    Message.error('加载裁剪计划失败: ' + (e.message || '网络异常'))
  } finally {
    sizesLoading.value = false
  }
}

function handleBedChange() {
  reportForm.qty = {}
  bedSizes.value.forEach((size) => {
    reportForm.qty[size.id] = 0
  })
}

async function printSelectedTicket() {
  const plan = planDetail.value
  const bed = bedOptions.value.find((item) => item.id === reportForm.bedId)
  if (!plan || !bed) {
    return
  }
  try {
    await printBedTickets([
      {
        qrToken: bed.qrToken,
        cutPlanNo: plan.cutPlanNo,
        scheduleNo: plan.scheduleNo,
        productNumber: plan.productNumber,
        productName: plan.productName,
        teamName: plan.teamName,
        cutDate: plan.cutDate,
        bedNo: bed.bedNo,
        layerCount: bed.layerCount,
        planQty: bed.planQty,
        actualQty: bed.actualQty,
        sizes: bedSizes.value.map((size) => ({
          colorName: size.colorName,
          sizeCode: size.sizeCode,
          planQty: size.planQty,
          actualQty: size.actualQty,
          remainQty: remainQty(size)
        }))
      }
    ])
  } catch (e) {
    Message.error('打印失败: ' + (e.message || '未知错误'))
  }
}

async function submitReport() {
  if (!reportForm.cutPlanId) {
    Message.warning('请选择裁剪计划')
    return false
  }
  if (!reportForm.bedId) {
    Message.warning('请选择床次')
    return false
  }
  const sizes = bedSizes.value
    .filter((size) => Number(reportForm.qty[size.id] || 0) > 0)
    .map((size) => ({ cutPlanSizeId: size.id, reportQty: Number(reportForm.qty[size.id]) }))
  if (!sizes.length) {
    Message.warning('请填写报工数量')
    return false
  }
  reportSaving.value = true
  try {
    const data = await submitCutReport({
      cutPlanId: reportForm.cutPlanId,
      bedId: reportForm.bedId,
      remark: reportForm.remark,
      sizes
    })
    Message.success(`报工成功：${data?.reportNo || ''}，共 ${formatQty(data?.totalQty)} 件`)
    reportVisible.value = false
    loadReports()
    return true
  } catch (e) {
    Message.error('报工失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    reportSaving.value = false
  }
}

// -------------------- 格式化 --------------------
function formatSourceText(source) {
  if (source === 'APP' || source === 'MOBILE') return '移动端'
  if (source === 'QR') return '扫码'
  if (source === 'PC') return '电脑'
  return source || '移动端'
}

function formatSourceColor(source) {
  if (source === 'APP' || source === 'MOBILE') return 'arcoblue'
  if (source === 'QR') return 'cyan'
  return 'gray'
}

function formatSourceDetail(source) {
  if (source === 'APP' || source === 'MOBILE') return '移动端报工'
  if (source === 'QR') return '扫码报工'
  if (source === 'PC') return '电脑报工'
  return source || '移动端报工'
}

function reportTypeLabel(type) {
  return {
    CUTTING: '裁剪报工',
    SEWING: '缝制报工',
    POST: '后道报工',
    QC: '质检报工'
  }[type] || type || '-'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').substring(0, 19)
}

function formatQty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

// -------------------- 生命周期 --------------------
onMounted(() => {
  loadReports()
  nextTick(measureHeight)
  resizeObserver = new ResizeObserver(measureHeight)
  if (tableWrap.value) {
    resizeObserver.observe(tableWrap.value)
  }
})

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
})
</script>

<style scoped>
:global(.page-body:has(> .page-content)) {
  display: flex;
  flex-direction: column;
}

.page-content {
  flex: 1;
  min-height: 0;
  min-width: 0;
  display: flex;
}

.tab-panel {
  flex: 1;
  min-height: 0;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 14px 16px;
  gap: 12px;
}

.dropdown-arrow {
  font-size: 12px;
  margin-left: 2px;
}

.table-wrap {
  flex: 1;
  min-height: 160px;
  min-width: 0;
  overflow: hidden;
}

.table-wrap :deep(.arco-table-body) {
  min-height: var(--table-body-height) !important;
}

.table-wrap :deep(.arco-table.arco-table-empty .arco-table-header) {
  overflow-x: hidden;
  scrollbar-width: none;
}

.table-wrap :deep(.arco-table.arco-table-empty .arco-table-header::-webkit-scrollbar) {
  display: none;
  height: 0;
}

.filter-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
}

.stack-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.45;
}

.sub-text {
  font-size: 11px;
  color: var(--color-text-4);
}

.mono {
  font-family: monospace, SFMono-Regular, Consolas;
}

.bold {
  font-weight: 600;
}

.text-muted {
  color: var(--color-text-4);
}

.cell-num {
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-1);
}

.detail-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
  padding-top: 4px;
}

.section-hint {
  font-weight: 400;
  font-size: 12px;
}

.total-inline {
  margin-left: auto;
  font-weight: 400;
  color: var(--color-text-2);
}

.total-inline b {
  color: rgb(var(--primary-6));
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 15px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0 16px;
}

.report-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.size-area {
  min-height: 0;
}

/* -------------------- 缝制扫码报工 -------------------- */
.sew-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 240px;
}

.scan-bar {
  padding: 4px 0;
}

.scan-hint {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--color-text-3);
}

.hint-icon {
  font-size: 14px;
  color: var(--color-text-3);
  cursor: help;
}

.hint-icon:hover {
  color: rgb(var(--primary-6));
}

.sew-bundle-card {
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  padding: 14px 16px;
  background: var(--color-fill-1);
}

.bundle-card-top {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.bundle-no {
  font-family: var(--font-mono);
  font-size: 15px;
  font-weight: 700;
}

.bundle-card-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px 24px;
}

.bundle-card-grid .k {
  display: block;
  font-size: 11px;
  color: var(--color-text-3);
  margin-bottom: 2px;
}

.bundle-card-grid .v {
  font-size: 13px;
}

.bundle-card-grid .v em {
  font-style: normal;
  font-size: 11px;
  color: var(--color-text-3);
  margin-left: 4px;
}

.bundle-card-grid .v.strong {
  font-weight: 700;
  font-size: 15px;
  color: rgb(var(--primary-6));
}

.step-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  max-height: 240px;
  overflow-y: auto;
}

.step-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  background: var(--color-bg-1);
  cursor: pointer;
  text-align: left;
  transition: all 0.15s;
}

.step-card:hover {
  border-color: rgb(var(--primary-6));
}

.step-card.active {
  border-color: rgb(var(--primary-6));
  background: rgb(var(--primary-1));
}

.step-card.is-done {
  opacity: 0.55;
  cursor: not-allowed;
  background: var(--color-fill-2);
}

.step-card:disabled {
  cursor: not-allowed;
}

.step-card.is-done:hover {
  border-color: var(--color-border-2);
}

.step-progress {
  font-size: 11px;
  color: rgb(var(--success-6));
  white-space: nowrap;
}

.step-tag {
  font-size: 10px;
  line-height: 16px;
  padding: 0 4px;
  border-radius: 3px;
  color: rgb(var(--warning-6));
  background: rgb(var(--warning-1));
  white-space: nowrap;
}

.step-seq {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--color-fill-2);
  font-size: 11px;
  font-weight: 700;
  flex-shrink: 0;
}

.step-card.active .step-seq {
  background: rgb(var(--primary-6));
  color: #fff;
}

.step-name {
  flex: 1;
  font-size: 13px;
}

.step-price {
  font-size: 11px;
  color: var(--color-text-3);
  white-space: nowrap;
}

.empty-steps {
  grid-column: 1 / -1;
  text-align: center;
  padding: 24px;
  color: var(--color-text-3);
}

.sew-submit-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 12px;
  border-top: 1px solid var(--color-border-2);
}

.submit-summary {
  font-size: 13px;
  color: var(--color-text-2);
}

.submit-summary b {
  color: var(--color-text-1);
  font-size: 15px;
}

.flow-filter {
  margin-bottom: 12px;
}

.trace-item {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.trace-action {
  font-weight: 600;
  color: rgb(var(--primary-6));
}

.trace-step {
  color: var(--color-text-1);
}

.trace-meta {
  font-size: 12px;
  color: var(--color-text-3);
  margin-left: auto;
}
</style>
