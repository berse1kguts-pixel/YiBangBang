<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar-wrap">
        <div class="toolbar-left">
          <div class="search-composite hanger-search-composite">
            <a-select
              v-model="query.hangerBrand"
              class="composite-select"
              placeholder="吊挂品牌"
              allow-clear
              :bordered="false"
              style="width: 130px; flex: 0 0 130px;"
              @change="handleSearch"
            >
              <a-option value="JACK">杰克 (JACK)</a-option>
              <a-option value="SRS">圣瑞斯 (SRS)</a-option>
              <a-option value="TGT">特高特 (TGT)</a-option>
              <a-option value="TESHG">特盛 (TESHG)</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <a-input
              v-model="query.workLine"
              class="composite-input-control"
              placeholder="产线/吊挂线别"
              allow-clear
              :bordered="false"
              @press-enter="handleSearch"
            />
            <div class="composite-divider"></div>

            <a-input
              v-model="query.moNo"
              class="composite-input-control"
              placeholder="制单号 / 款号"
              allow-clear
              :bordered="false"
              @press-enter="handleSearch"
            />
            <div class="composite-divider"></div>

            <a-input
              v-model="query.empKeyword"
              class="composite-input-control"
              placeholder="员工姓名 / 工号"
              allow-clear
              :bordered="false"
              @press-enter="handleSearch"
            />
            <div class="composite-divider"></div>

            <a-range-picker
              v-model="dateRange"
              class="composite-date"
              :bordered="false"
              format="YYYY-MM-DD"
              @change="handleSearch"
            />
          </div>

          <a-button type="primary" size="small" @click="handleSearch">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-button size="small" @click="handleReset">重置</a-button>
        </div>

        <div class="toolbar-right">
          <a-button size="small" :loading="exporting" @click="handleExport">
            <template #icon><icon-download /></template>导出报表 (CSV)
          </a-button>
          <a-button size="small" @click="refreshAll">
            <template #icon><icon-refresh /></template>刷新
          </a-button>
        </div>
      </div>
    </template>

    <div class="hanger-report-page">
      <!-- 1. 顶部极简白卡 KPI 汇总 -->
      <div class="kpi-row">
        <div class="kpi-card">
          <div class="kpi-label">今日吊挂总产量</div>
          <div class="kpi-value mono">{{ summary.todayOutputQty ?? 0 }}<span class="kpi-unit">件</span></div>
          <div class="kpi-foot">今日工位过站合格产出</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-label">本周累计产量</div>
          <div class="kpi-value mono">{{ summary.weekOutputQty ?? 0 }}<span class="kpi-unit">件</span></div>
          <div class="kpi-foot">本周一至今全线汇总</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-label">本月累计产量</div>
          <div class="kpi-value mono">{{ summary.monthOutputQty ?? 0 }}<span class="kpi-unit">件</span></div>
          <div class="kpi-foot">当月实时计件总产出</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-label">今日计件总金额</div>
          <div class="kpi-value mono">¥{{ formatMoney(summary.todayTotalMoney) }}</div>
          <div class="kpi-foot">按工位单价自动核算</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-label">今日活跃工位 / 员工</div>
          <div class="kpi-value mono">
            {{ summary.activeStationCount ?? 0 }}
            <span class="kpi-sep">/</span>
            {{ summary.activeWorkerCount ?? 0 }}
          </div>
          <div class="kpi-foot">活跃站位数 / 打卡员工数</div>
        </div>
      </div>

      <!-- 2. 主体双栏区：左侧流水明细 + 右侧人员产量排行榜 -->
      <div class="main-split">
        <!-- 左侧：产量明细流水表 -->
        <div class="panel-card table-panel">
          <div class="panel-head">
            <div class="panel-title-wrap">
              <span class="panel-title">吊挂工位产量流水明细</span>
              <span class="panel-sub">共 {{ total }} 条过站记录</span>
            </div>
          </div>

          <div class="table-wrap">
            <a-table
              :data="records"
              :loading="loading"
              :pagination="false"
              row-key="id"
              size="small"
              :bordered="{ cell: true, wrapper: true }"
              :scroll="{ x: 1220, y: '100%' }"
              class="data-table"
            >
              <template #columns>
                <a-table-column title="吊挂品牌" :width="105" align="center">
                  <template #cell="{ record }">
                    <span class="brand-dot-cell">
                      <span class="brand-dot" :style="{ backgroundColor: brandDotColor(record.hangerBrand) }"></span>
                      <span class="brand-label">{{ brandLabel(record.hangerBrand) }}</span>
                    </span>
                  </template>
                </a-table-column>

                <a-table-column title="产线 / 工位" :width="135">
                  <template #cell="{ record }">
                    <div class="font-medium text-main">{{ record.workLine || '-' }}</div>
                    <div class="cell-sub mono">工位 {{ record.stationNo || '-' }} {{ record.rackCard ? `· 卡 ${record.rackCard}` : '' }}</div>
                  </template>
                </a-table-column>

                <a-table-column title="制单 / 款号" :width="165">
                  <template #cell="{ record }">
                    <div class="font-medium text-main">{{ record.styleNo || '-' }}</div>
                    <div class="cell-sub mono">
                      {{ record.moNo || '-' }}
                      <span v-if="record.colorName || record.sizeName"> · {{ record.colorName }}/{{ record.sizeName }}</span>
                    </div>
                  </template>
                </a-table-column>

                <a-table-column title="员工" :width="105">
                  <template #cell="{ record }">
                    <div class="font-medium text-main">{{ record.empName || '-' }}</div>
                    <div class="cell-sub mono">{{ record.empId || '' }}</div>
                  </template>
                </a-table-column>

                <a-table-column title="工序" :min-width="140">
                  <template #cell="{ record }">
                    <div class="text-main">{{ record.operationName || '-' }}</div>
                    <div v-if="record.operationCode" class="cell-sub mono">{{ record.operationCode }}</div>
                  </template>
                </a-table-column>

                <a-table-column title="合格数" :width="75" align="center">
                  <template #cell="{ record }">
                    <span class="mono font-medium">{{ record.qty ?? 0 }}</span>
                  </template>
                </a-table-column>

                <a-table-column title="返修数" :width="75" align="center">
                  <template #cell="{ record }">
                    <span class="mono" :class="(record.failQty || 0) > 0 ? 'bad-num' : 'text-muted'">
                      {{ record.failQty ?? 0 }}
                    </span>
                  </template>
                </a-table-column>

                <a-table-column title="单价 / 金额" :width="115" align="right">
                  <template #cell="{ record }">
                    <div class="mono font-medium">¥{{ formatMoney(record.totalMoney) }}</div>
                    <div class="cell-sub mono">单价 ¥{{ formatMoney(record.payRate) }}</div>
                  </template>
                </a-table-column>

                <a-table-column title="标准SAM" :width="85" align="right">
                  <template #cell="{ record }">
                    <span class="mono text-muted">{{ record.sam ?? '-' }}</span>
                  </template>
                </a-table-column>

                <a-table-column title="过站时间" :width="150" align="center">
                  <template #cell="{ record }">
                    <span class="mono text-muted">{{ formatTime(record.workTime) }}</span>
                  </template>
                </a-table-column>
              </template>
            </a-table>
          </div>

          <div class="pager-bar">
            <a-pagination
              v-model:current="pagination.page"
              v-model:page-size="pagination.size"
              :total="total"
              size="small"
              show-total
              show-page-size
              :page-size-options="[15, 30, 50, 100]"
              @change="fetchList"
              @page-size-change="handleSizeChange"
            />
          </div>
        </div>

        <!-- 右侧：人员产量排行榜 -->
        <div class="panel-card rank-panel">
          <div class="panel-head">
            <span class="panel-title">员工产量排行榜</span>
            <a-radio-group v-model="periodType" type="button" size="mini" @change="fetchRank">
              <a-radio value="DAY">日榜</a-radio>
              <a-radio value="WEEK">周榜</a-radio>
              <a-radio value="MONTH">月榜</a-radio>
            </a-radio-group>
          </div>

          <a-spin :loading="rankLoading" style="width: 100%; flex: 1; overflow-y: auto">
            <div v-if="rankings.length === 0" class="empty-rank">
              暂无该周期产量排行数据
            </div>
            <div v-else class="rank-list">
              <div v-for="(item, idx) in rankings" :key="item.empId + '_' + idx" class="rank-row">
                <div class="rank-no" :class="idx < 3 ? 'top-' + (idx + 1) : ''">{{ item.rank || (idx + 1) }}</div>
                <div class="rank-info">
                  <div class="rank-name-row">
                    <span class="rank-emp">{{ item.empName || item.empId || '未知员工' }}</span>
                    <span v-if="item.workLine" class="rank-line">{{ item.workLine }}</span>
                  </div>
                  <div class="rank-sub mono">
                    金额 ¥{{ formatMoney(item.totalMoney) }} · SAM {{ item.totalSam ?? 0 }}
                    <span v-if="(item.totalFailQty || 0) > 0" class="bad-num"> · 返修 {{ item.totalFailQty }}</span>
                  </div>
                </div>
                <div class="rank-qty mono">
                  {{ item.totalQty ?? 0 }}<span class="rank-unit">件</span>
                </div>
              </div>
            </div>
          </a-spin>
        </div>
      </div>
    </div>
  </PageLayout>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchHangerYieldPage,
  fetchHangerSummary,
  fetchHangerRankings,
  exportHangerYieldCsv
} from '@/api/hangerYield'

const loading = ref(false)
const rankLoading = ref(false)
const exporting = ref(false)

const dateRange = ref([])
const periodType = ref('DAY')

const query = reactive({
  hangerBrand: undefined,
  workLine: '',
  moNo: '',
  empKeyword: ''
})

const pagination = reactive({
  page: 1,
  size: 15
})

const total = ref(0)
const records = ref([])
const rankings = ref([])
const summary = ref({
  todayOutputQty: 0,
  weekOutputQty: 0,
  monthOutputQty: 0,
  activeStationCount: 0,
  activeWorkerCount: 0,
  todayTotalMoney: 0
})

function buildQueryParams() {
  const params = {
    hangerBrand: query.hangerBrand || undefined,
    workLine: query.workLine?.trim() || undefined,
    moNo: query.moNo?.trim() || undefined,
    empKeyword: query.empKeyword?.trim() || undefined
  }
  if (Array.isArray(dateRange.value) && dateRange.value.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  }
  return params
}

function brandLabel(code) {
  switch ((code || '').toUpperCase()) {
    case 'JACK': return '杰克'
    case 'SRS': return '圣瑞斯'
    case 'TGT': return '特高特'
    case 'TESHG': return '特盛'
    default: return code || '-'
  }
}

function brandDotColor(code) {
  switch ((code || '').toUpperCase()) {
    case 'JACK': return '#2563eb'
    case 'SRS': return '#16a34a'
    case 'TGT': return '#ca8a04'
    case 'TESHG': return '#9333ea'
    default: return '#64748b'
  }
}

function formatMoney(val) {
  if (val === null || val === undefined || val === '') return '0.00'
  const num = Number(val)
  return Number.isNaN(num) ? '0.00' : num.toFixed(2)
}

function formatTime(val) {
  if (!val) return '-'
  return String(val).replace('T', ' ').slice(0, 19)
}

async function fetchList() {
  loading.value = true
  try {
    const res = await fetchHangerYieldPage({
      page: pagination.page,
      size: pagination.size,
      ...buildQueryParams()
    })
    records.value = res?.records || []
    total.value = res?.total || 0
  } catch (e) {
    Message.error(e.message || '加载吊挂产量流水失败')
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  try {
    const res = await fetchHangerSummary({
      workLine: query.workLine?.trim() || undefined
    })
    if (res) summary.value = res
  } catch (e) {
    // 汇总接口失败静默处理
  }
}

async function fetchRank() {
  rankLoading.value = true
  try {
    const res = await fetchHangerRankings({
      periodType: periodType.value,
      ...buildQueryParams()
    })
    rankings.value = Array.isArray(res) ? res : []
  } catch (e) {
    rankings.value = []
  } finally {
    rankLoading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  refreshAll()
}

function handleReset() {
  query.hangerBrand = undefined
  query.workLine = ''
  query.moNo = ''
  query.empKeyword = ''
  dateRange.value = []
  pagination.page = 1
  refreshAll()
}

function handleSizeChange(size) {
  pagination.size = size
  pagination.page = 1
  fetchList()
}

async function handleExport() {
  exporting.value = true
  try {
    await exportHangerYieldCsv(buildQueryParams())
    Message.success('导出成功')
  } catch (e) {
    Message.error(e.message || '导出失败')
  } finally {
    exporting.value = false
  }
}

function refreshAll() {
  fetchList()
  loadSummary()
  fetchRank()
}

onMounted(() => {
  refreshAll()
})
</script>

<style scoped>
.toolbar-wrap {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.toolbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.hanger-search-composite {
  display: flex;
  align-items: center;
  width: 820px;
  max-width: calc(100vw - 590px);
  min-width: 640px;
  height: 40px;
  padding: 0 8px;
  box-sizing: border-box;
  background: #fff;
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  transition: border-color .15s ease, box-shadow .15s ease;
}
.hanger-search-composite:hover { border-color: var(--color-border-3, #c9cdd4); }
.hanger-search-composite:focus-within {
  border-color: rgb(var(--primary-6));
  box-shadow: 0 0 0 2px rgba(var(--primary-6), .1);
}
.hanger-search-composite :deep(.composite-select) { flex: 0 0 130px; }
.hanger-search-composite :deep(.composite-select .arco-select-view),
.hanger-search-composite :deep(.composite-input-control.arco-input-wrapper),
.hanger-search-composite :deep(.composite-input-control.arco-input-wrapper:hover),
.hanger-search-composite :deep(.composite-input-control.arco-input-wrapper.arco-input-focus),
.hanger-search-composite :deep(.composite-date.arco-picker),
.hanger-search-composite :deep(.composite-date.arco-picker:hover),
.hanger-search-composite :deep(.composite-date.arco-picker.arco-picker-focused) {
  height: 30px;
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
}
.hanger-search-composite :deep(.composite-input-control) {
  flex: 1 1 0;
  min-width: 0;
}
.hanger-search-composite :deep(.composite-input-control input) {
  font-size: 13px;
  color: var(--color-text-2, #4e5969);
}
.hanger-search-composite :deep(.composite-date) { flex: 0 0 220px; width: 220px; }
.hanger-search-composite :deep(.composite-date .arco-picker-input input) {
  font-size: 13px;
  color: var(--color-text-2, #4e5969);
}
.hanger-search-composite :deep(.composite-date .arco-picker-suffix) {
  color: var(--color-text-4, #86909c);
}
.hanger-search-composite .composite-divider {
  flex: 0 0 1px;
  width: 1px;
  height: 16px;
  margin: 0 4px;
  background: var(--color-border-2, #e5e6eb);
}
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.hanger-report-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  height: 100%;
  min-height: 0;
}

/* 顶部极简白卡 KPI */
.kpi-row {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
  flex-shrink: 0;
}
.kpi-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
}
.kpi-label {
  font-size: 12px;
  font-weight: 600;
  color: #4b5563;
}
.kpi-value {
  font-size: 24px;
  font-weight: 700;
  color: #111827;
  margin: 6px 0 4px 0;
  line-height: 1.2;
}
.kpi-unit {
  font-size: 12px;
  font-weight: 500;
  color: #6b7280;
  margin-left: 3px;
}
.kpi-sep {
  margin: 0 4px;
  color: #9ca3af;
  font-weight: 400;
}
.kpi-foot {
  font-size: 11px;
  color: #6b7280;
}

/* 主体双栏区 */
.main-split {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 330px;
  gap: 14px;
  flex: 1;
  min-height: 0;
}
@media (max-width: 1200px) {
  .kpi-row { grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .main-split { grid-template-columns: minmax(0, 1fr); }
}

.panel-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}
.panel-head {
  padding: 12px 16px;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-shrink: 0;
}
.panel-title-wrap {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.panel-title {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
}
.panel-sub {
  font-size: 12px;
  color: #6b7280;
}

.table-wrap {
  flex: 1;
  min-height: 0;
  padding: 10px 12px 0 12px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
.table-wrap :deep(.arco-table) {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.table-wrap :deep(.arco-table-container) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.table-wrap :deep(.arco-table-content) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.table-wrap :deep(.arco-table-body) {
  flex: 1;
  min-height: 0;
  overflow-y: auto !important;
}

.pager-bar {
  padding: 10px 16px;
  border-top: 1px solid #f3f4f6;
  display: flex;
  justify-content: flex-end;
  flex-shrink: 0;
}

/* 8px 品牌圆点 */
.brand-dot-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.brand-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.brand-label {
  font-size: 12.5px;
  color: #1f2937;
  font-weight: 500;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}
.font-medium { font-weight: 600; }
.text-main { color: #111827; font-size: 12.5px; }
.text-muted { color: #6b7280; font-size: 12px; }
.cell-sub { font-size: 11px; color: #6b7280; margin-top: 2px; }
.bad-num { color: #dc2626; font-weight: 600; }

/* 右侧排行榜 */
.rank-list {
  padding: 8px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.rank-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border: 1px solid #f3f4f6;
  border-radius: 6px;
  background: #fafafa;
}
.rank-no {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #e5e7eb;
  color: #374151;
  font-size: 11px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.rank-no.top-1 { background: #111827; color: #ffffff; }
.rank-no.top-2 { background: #374151; color: #ffffff; }
.rank-no.top-3 { background: #6b7280; color: #ffffff; }

.rank-info {
  flex: 1;
  min-width: 0;
}
.rank-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.rank-emp {
  font-size: 13px;
  font-weight: 600;
  color: #111827;
}
.rank-line {
  font-size: 11px;
  color: #4b5563;
  background: #e5e7eb;
  padding: 0 5px;
  border-radius: 3px;
}
.rank-sub {
  font-size: 11px;
  color: #6b7280;
  margin-top: 2px;
}
.rank-qty {
  font-size: 14px;
  font-weight: 700;
  color: #111827;
  flex-shrink: 0;
}
.rank-unit {
  font-size: 11px;
  font-weight: 400;
  color: #6b7280;
  margin-left: 2px;
}
.empty-rank {
  text-align: center;
  color: #6b7280;
  font-size: 12.5px;
  padding: 40px 0;
}
</style>
