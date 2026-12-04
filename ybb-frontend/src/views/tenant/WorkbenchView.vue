<template>
  <PageLayout>
    <template #toolbar>
      <a-radio-group v-model="activeTab" type="button" class="tab-switch">
        <a-radio value="schedule">生产任务</a-radio>
        <a-radio value="cutting">裁剪任务</a-radio>
        <a-radio value="issued">发扎任务</a-radio>
        <a-radio value="board">在制看板</a-radio>
      </a-radio-group>
      <div class="toolbar-right">
        <a-button @click="loadAll">
          <template #icon><icon-refresh /></template>刷新
        </a-button>
      </div>
    </template>

    <div class="workbench-body">
      <!-- ============ 生产排产 ============ -->
      <div v-show="activeTab === 'schedule'" class="pane">
        <div class="stat-row stat-row-3">
          <div class="stat-card">
            <span class="stat-label">生产中排产单</span>
            <span class="stat-value">{{ inProdScheduleCount }}</span>
          </div>
          <div class="stat-card">
            <span class="stat-label">排产总件数</span>
            <span class="stat-value">{{ formatQty(totalPlanQty) }}</span>
          </div>
          <div class="stat-card">
            <span class="stat-label">成品完成</span>
            <span class="stat-value">{{ formatQty(totalFinishedQty) }}</span>
          </div>
        </div>
        <div class="section-title">
          排产单
          <a-link @click="goto('/app/production/schedule')">查看全部 →</a-link>
        </div>
        <div ref="scheduleTableWrap" class="table-scroll">
          <a-table :data="schedules" :loading="scheduleLoading" :pagination="false" row-key="id" size="small" :scroll="{ x: 1200, y: scheduleTableHeight }">
          <template #columns>
            <a-table-column title="序号" :width="70" align="center">
              <template #cell="{ rowIndex }">{{ (schedulePagination.current - 1) * schedulePagination.pageSize + rowIndex + 1 }}</template>
            </a-table-column>
            <a-table-column title="排产单号" :width="170">
              <template #cell="{ record }">
                <a-link @click="gotoSchedule(record.id)"><span class="mono bold">{{ record.scheduleNo }}</span></a-link>
              </template>
            </a-table-column>
            <a-table-column title="商品" ellipsis>
              <template #cell="{ record }"><span>{{ record.productSummary || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="状态" :width="100" align="center">
              <template #cell="{ record }"><a-tag size="small" :color="scheduleStatusColor(record.status)">{{ scheduleStatusLabel(record.status) }}</a-tag></template>
            </a-table-column>
            <a-table-column title="计划数量" :width="110" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.totalPlanQty) }}</span></template>
            </a-table-column>
            <a-table-column title="成品进度" :width="180">
              <template #cell="{ record }">
                <div class="finish-progress-cell">
                  <div class="finish-progress-track"><div class="finish-progress-bar" :style="{ width: finishPercent(record) + '%', background: finishPercent(record) >= 100 ? 'rgb(var(--success-6))' : undefined }"></div></div>
                  <span class="progress-text">{{ finishPercent(record) }}% · 成品 {{ formatQty(record.finishedQty) }} / {{ formatQty(record.totalPlanQty) }}</span>
                </div>
              </template>
            </a-table-column>
            <a-table-column title="计划工期" :width="185">
              <template #cell="{ record }"><span>{{ formatDate(record.planStartDate) }} ~ {{ formatDate(record.planEndDate) }}</span></template>
            </a-table-column>
          </template>
          </a-table>
        </div>
      </div>

      <!-- ============ 裁剪下达 ============ -->
      <div v-show="activeTab === 'cutting'" class="pane">
        <div class="stat-row stat-row-3">
          <div class="stat-card">
            <span class="stat-label">裁剪单</span>
            <span class="stat-value">{{ cuttingPagination.total }} <small>张</small></span>
          </div>
          <div class="stat-card">
            <span class="stat-label">裁剪计划数量</span>
            <span class="stat-value">{{ formatQty(cuttingPlanQty) }} <small>件</small></span>
          </div>
          <div class="stat-card">
            <span class="stat-label">剩余裁剪数量</span>
            <span class="stat-value">{{ formatQty(cuttingRemainQty) }} <small>件</small></span>
          </div>
        </div>
        <div class="filter-bar">
          <a-input v-model="cuttingQuery.teamName" placeholder="搜索裁剪班组" allow-clear style="width: 180px" @press-enter="loadCutting" />
          <a-button type="primary" @click="loadCutting"><template #icon><icon-search /></template>查询</a-button>
          <a-link @click="goto('/app/production/cut-plan')" style="margin-left: auto">查看全部 →</a-link>
        </div>
        <div ref="cuttingTableWrap" class="table-scroll">
          <a-table :data="cuttingList" :loading="cuttingLoading" :pagination="false" row-key="id" size="small" :scroll="{ x: 1120, y: cuttingTableHeight }">
          <template #columns>
            <a-table-column title="序号" :width="70" align="center">
              <template #cell="{ rowIndex }">{{ (cuttingPagination.current - 1) * cuttingPagination.pageSize + rowIndex + 1 }}</template>
            </a-table-column>
            <a-table-column title="裁剪单号" :width="170">
              <template #cell="{ record }"><a-link @click="gotoCutPlan(record.id)"><span class="mono bold">{{ record.cutPlanNo }}</span></a-link></template>
            </a-table-column>
            <a-table-column title="裁剪班组" :width="140">
              <template #cell="{ record }"><a-tag size="small" color="arcoblue">{{ record.teamName || '未分配' }}</a-tag></template>
            </a-table-column>
            <a-table-column title="裁剪日期" :width="120">
              <template #cell="{ record }"><span>{{ formatDate(record.cutDate) }}</span></template>
            </a-table-column>
            <a-table-column title="计划裁剪" :width="110" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.planCutQty) }}</span></template>
            </a-table-column>
            <a-table-column title="已报工" :width="110" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.actualCutQty) }}</span></template>
            </a-table-column>
            <a-table-column title="床数" :width="80" align="center">
              <template #cell="{ record }"><span class="mono">{{ record.bedCount || 0 }}</span></template>
            </a-table-column>
            <a-table-column title="裁剪进度" :width="180">
              <template #cell="{ record }">
                <div class="finish-progress-cell">
                  <div class="finish-progress-track"><div class="finish-progress-bar" :style="{ width: cutPercent(record) + '%', background: cutPercent(record) >= 100 ? 'rgb(var(--success-6))' : undefined }"></div></div>
                  <span class="progress-text">{{ cutPercent(record) }}% · 已裁 {{ formatQty(record.actualCutQty) }} / {{ formatQty(record.planCutQty) }}</span>
                </div>
              </template>
            </a-table-column>
          </template>
          </a-table>
        </div>
      </div>

      <!-- ============ 发扎管理 ============ -->
      <div v-show="activeTab === 'issued'" class="pane">
        <div class="stat-row stat-row-3">
          <div class="stat-card">
            <span class="stat-label">在制扎数</span>
            <span class="stat-value">{{ issuedTotal }} <small>扎</small></span>
          </div>
          <div class="stat-card">
            <span class="stat-label">涉及班组</span>
            <span class="stat-value">{{ issuedTeamCount }} <small>个</small></span>
          </div>
          <div class="stat-card">
            <span class="stat-label">在制件数</span>
            <span class="stat-value">{{ formatQty(issuedQty) }} <small>件</small></span>
          </div>
        </div>
        <div class="filter-bar">
          <a-input v-model="issuedQuery.teamName" placeholder="搜索班组" allow-clear style="width: 180px" @press-enter="loadIssued" />
          <a-input v-model="issuedQuery.productNumber" placeholder="搜索商品编码" allow-clear style="width: 180px" @press-enter="loadIssued" />
          <a-button type="primary" @click="loadIssued"><template #icon><icon-search /></template>查询</a-button>
        </div>
        <div ref="issuedTableWrap" class="table-scroll">
          <a-table :data="issuedRows" :loading="issuedLoading" :pagination="false" row-key="bundleId" size="small" :scroll="{ x: 1050, y: issuedTableHeight }">
          <template #columns>
            <a-table-column title="序号" :width="70" align="center">
              <template #cell="{ rowIndex }">{{ (issuedPagination.current - 1) * issuedPagination.pageSize + rowIndex + 1 }}</template>
            </a-table-column>
            <a-table-column title="扎号" :width="160">
              <template #cell="{ record }"><a-link @click="gotoTrace(record.bundleNo)"><span class="mono">{{ record.bundleNo }}</span></a-link></template>
            </a-table-column>
            <a-table-column title="班组" :width="130">
              <template #cell="{ record }"><a-tag size="small" color="green">{{ record.teamName || '-' }}</a-tag></template>
            </a-table-column>
            <a-table-column title="商品" :width="150" ellipsis>
              <template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="颜色/尺码" :width="120">
              <template #cell="{ record }"><span>{{ record.colorName || '-' }} / {{ record.sizeCode || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="件数" :width="90" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.qty) }}</span></template>
            </a-table-column>
            <a-table-column title="状态" :width="100" align="center">
              <template #cell="{ record }"><a-tag size="small" :color="bundleStatusColor(record.status)">{{ bundleStatusLabel(record.status) }}</a-tag></template>
            </a-table-column>
            <a-table-column title="当前工序" :width="150">
              <template #cell="{ record }"><span>{{ record.currentStepName || '-' }}</span></template>
            </a-table-column>
          </template>
          </a-table>
        </div>
      </div>

      <!-- ============ 在制看板 ============ -->
      <div v-show="activeTab === 'board'" class="pane">
        <div class="stat-row stat-row-3">
          <div class="stat-card">
            <span class="stat-label">在制扎数</span>
            <span class="stat-value">{{ boardTotal }} <small>扎</small></span>
          </div>
          <div class="stat-card">
            <span class="stat-label">待发扎</span>
            <span class="stat-value">{{ boardWaitIssue }} <small>扎</small></span>
          </div>
          <div class="stat-card">
            <span class="stat-label">在制件数</span>
            <span class="stat-value">{{ formatQty(boardQty) }} <small>件</small></span>
          </div>
        </div>
        <div class="filter-bar">
          <a-input v-model="boardQuery.productNumber" placeholder="搜索商品编码" allow-clear style="width: 180px" @press-enter="loadBoard" />
          <a-input v-model="boardQuery.stepCode" placeholder="搜索当前工序编码" allow-clear style="width: 180px" @press-enter="loadBoard" />
          <a-button type="primary" @click="loadBoard"><template #icon><icon-search /></template>查询</a-button>
        </div>
        <div ref="boardTableWrap" class="table-scroll">
          <a-table :data="boardRows" :loading="boardLoading" :pagination="false" row-key="bundleId" size="small" :scroll="{ x: 1050, y: boardTableHeight }">
          <template #columns>
            <a-table-column title="序号" :width="70" align="center">
              <template #cell="{ rowIndex }">{{ (boardPagination.current - 1) * boardPagination.pageSize + rowIndex + 1 }}</template>
            </a-table-column>
            <a-table-column title="扎号" :width="160">
              <template #cell="{ record }"><a-link @click="gotoTrace(record.bundleNo)"><span class="mono">{{ record.bundleNo }}</span></a-link></template>
            </a-table-column>
            <a-table-column title="商品" :width="150" ellipsis>
              <template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="颜色/尺码" :width="120">
              <template #cell="{ record }"><span>{{ record.colorName || '-' }} / {{ record.sizeCode || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="件数" :width="90" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.qty) }}</span></template>
            </a-table-column>
            <a-table-column title="班组" :width="130">
              <template #cell="{ record }"><a-tag size="small" color="arcoblue">{{ record.teamName || '-' }}</a-tag></template>
            </a-table-column>
            <a-table-column title="当前工序" :width="150">
              <template #cell="{ record }"><span>{{ record.currentStepName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="状态" :width="100" align="center">
              <template #cell="{ record }"><a-tag size="small" :color="bundleStatusColor(record.status)">{{ bundleStatusLabel(record.status) }}</a-tag></template>
            </a-table-column>
          </template>
          </a-table>
        </div>
      </div>
    </div>

    <template #footer>
      <a-pagination
        v-model:current="currentPagination.current"
        v-model:page-size="currentPagination.pageSize"
        :total="currentPagination.total"
        :show-total="true"
        show-size-changer
        size="small"
        @change="handlePageChange"
        @page-size-change="handlePageSizeChange"
      />
    </template>
  </PageLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import { IconRefresh, IconSearch } from '@arco-design/web-vue/es/icon'
import { fetchSchedules } from '@/api/schedule'
import { fetchCutPlansUnfinished } from '@/api/cutting'
import { fetchSewBoard, fetchSewIssued } from '@/api/sew'
import { enumLabel, enumTone } from '@/utils/enums'

const router = useRouter()
const activeTab = ref('schedule')

// 各表格滚动容器高度（只让表格内部滚动，卡片/筛选栏固定）
const scheduleTableWrap = ref(null)
const cuttingTableWrap = ref(null)
const issuedTableWrap = ref(null)
const boardTableWrap = ref(null)
const scheduleTableHeight = ref(400)
const cuttingTableHeight = ref(400)
const issuedTableHeight = ref(400)
const boardTableHeight = ref(400)
let resizeObserver = null

const schedules = ref([])
const scheduleLoading = ref(false)
const schedulePagination = reactive({ current: 1, pageSize: 10, total: 0 })
const cuttingList = ref([])
const cuttingLoading = ref(false)
const cuttingQuery = reactive({ teamName: '' })
const cuttingPagination = reactive({ current: 1, pageSize: 10, total: 0 })
const issuedRows = ref([])
const issuedLoading = ref(false)
const issuedQuery = reactive({ teamName: '', productNumber: '' })
const issuedPagination = reactive({ current: 1, pageSize: 10, total: 0 })
const boardRows = ref([])
const boardLoading = ref(false)
const boardQuery = reactive({ productNumber: '', stepCode: '' })
const boardPagination = reactive({ current: 1, pageSize: 10, total: 0 })

// 当前 Tab 对应的分页对象（统一底部分页）
const currentPagination = computed(() => ({
  schedule: schedulePagination,
  cutting: cuttingPagination,
  issued: issuedPagination,
  board: boardPagination
}[activeTab.value] || schedulePagination))

const inProdScheduleCount = computed(() => schedules.value.filter((s) => s.status === 'IN_PROD').length)
const totalPlanQty = computed(() => schedules.value.reduce((sum, s) => sum + Number(s.totalPlanQty || 0), 0))
const totalFinishedQty = computed(() => schedules.value.reduce((sum, s) => sum + Number(s.finishedQty || 0), 0))
const cuttingPlanQty = computed(() => cuttingList.value.reduce((sum, c) => sum + Number(c.planCutQty || 0), 0))
const cuttingRemainQty = computed(() => cuttingList.value.reduce(
  (sum, c) => sum + Math.max(0, Number(c.planCutQty || 0) - Number(c.actualCutQty || 0)), 0))
const issuedTotal = computed(() => issuedPagination.total)
const issuedTeamCount = computed(() => new Set(issuedRows.value.map((r) => r.teamName).filter(Boolean)).size)
const issuedQty = computed(() => issuedRows.value.reduce((sum, r) => sum + Number(r.qty || 0), 0))
const boardTotal = computed(() => boardPagination.total)
const boardWaitIssue = computed(() => boardRows.value.filter((r) => r.status === 'WAIT_ISSUE').length)
const boardQty = computed(() => boardRows.value.reduce((sum, r) => sum + Number(r.qty || 0), 0))

function formatQty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatDate(value) {
  if (!value) return '-'
  return String(value).slice(0, 10)
}

function finishPercent(record) {
  const p = Number(record?.progressPercent || 0)
  if (Number.isNaN(p)) return 0
  return Math.min(100, Math.max(0, p))
}

function cutPercent(record) {
  const plan = Number(record?.planCutQty || 0)
  const actual = Number(record?.actualCutQty || 0)
  if (plan <= 0) return 0
  return Math.min(100, Math.max(0, Math.round(actual / plan * 100)))
}

const SCHEDULE_STATUS = {
  DRAFT: { label: '草稿', color: 'gray' },
  AUDITED: { label: '已审核', color: 'arcoblue' },
  IN_PROD: { label: '生产中', color: 'blue' },
  FINISHED: { label: '已完工', color: 'green' },
  CLOSED: { label: '已关闭', color: 'gray' }
}
function scheduleStatusLabel(s) { return enumLabel('scheduleStatus', s) }
function scheduleStatusColor(s) { return enumTone('scheduleStatus', s) }

const BUNDLE_STATUS = {
  WAIT_ISSUE: { label: '待发扎', color: 'orange' },
  ISSUED: { label: '已发扎', color: 'arcoblue' },
  IN_PROGRESS: { label: '在制', color: 'blue' },
  FINISHED: { label: '已完工', color: 'green' },
  VOID: { label: '已作废', color: 'gray' }
}
function bundleStatusLabel(s) { return enumLabel('bundleStatus', s) }
function bundleStatusColor(s) { return enumTone('bundleStatus', s) }

function goto(path) { router.push(path) }
function gotoSchedule(id) { router.push({ path: '/app/production/schedule', query: { id } }) }
function gotoCutPlan(id) { router.push({ path: '/app/production/cut-plan', query: { id } }) }
function gotoTrace(bundleNo) { router.push({ path: '/app/production/bundle', query: { tab: 'trace', bundleNo } }) }

async function loadSchedules() {
  scheduleLoading.value = true
  try {
    const data = await fetchSchedules({ page: schedulePagination.current, size: schedulePagination.pageSize })
    schedules.value = data?.records || []
    schedulePagination.total = data?.total || 0
  } catch (e) { Message.error('加载排产单失败') } finally { scheduleLoading.value = false }
}

async function loadCutting() {
  cuttingLoading.value = true
  try {
    const data = await fetchCutPlansUnfinished({
      page: cuttingPagination.current,
      size: cuttingPagination.pageSize,
      status: 'CONFIRMED',
      teamName: cuttingQuery.teamName || undefined
    })
    cuttingList.value = data?.records || []
    cuttingPagination.total = data?.total || 0
  } catch (e) { Message.error('加载裁剪计划失败') } finally { cuttingLoading.value = false }
}

async function loadIssued() {
  issuedLoading.value = true
  try {
    const data = await fetchSewIssued({
      page: issuedPagination.current,
      size: issuedPagination.pageSize,
      teamName: issuedQuery.teamName || undefined,
      productNumber: issuedQuery.productNumber || undefined
    })
    issuedRows.value = data?.records || []
    issuedPagination.total = data?.total || 0
  } catch (e) { Message.error('加载已发扎失败') } finally { issuedLoading.value = false }
}

async function loadBoard() {
  boardLoading.value = true
  try {
    const data = await fetchSewBoard({
      page: boardPagination.current,
      size: boardPagination.pageSize,
      productNumber: boardQuery.productNumber || undefined,
      stepCode: boardQuery.stepCode || undefined
    })
    boardRows.value = data?.records || []
    boardPagination.total = data?.total || 0
  } catch (e) { Message.error('加载在制看板失败') } finally { boardLoading.value = false }
}

function loadAll() {
  loadSchedules()
  loadCutting()
  loadIssued()
  loadBoard()
}

function handlePageChange() {
  const tab = activeTab.value
  if (tab === 'schedule') loadSchedules()
  else if (tab === 'cutting') loadCutting()
  else if (tab === 'issued') loadIssued()
  else if (tab === 'board') loadBoard()
}

function handlePageSizeChange() {
  currentPagination.value.current = 1
  handlePageChange()
}

watch(activeTab, () => nextTick(measureTableHeights))

function measureTableHeights() {
  const pairs = [
    [scheduleTableWrap.value, scheduleTableHeight],
    [cuttingTableWrap.value, cuttingTableHeight],
    [issuedTableWrap.value, issuedTableHeight],
    [boardTableWrap.value, boardTableHeight]
  ]
  pairs.forEach(([wrap, height]) => {
    if (wrap) height.value = Math.max(120, wrap.clientHeight)
  })
}

onMounted(async () => {
  loadAll()
  await nextTick()
  measureTableHeights()
  resizeObserver = new ResizeObserver(() => measureTableHeights())
  ;[scheduleTableWrap.value, cuttingTableWrap.value, issuedTableWrap.value, boardTableWrap.value]
    .filter(Boolean).forEach((el) => resizeObserver.observe(el))
})

onBeforeUnmount(() => {
  if (resizeObserver) resizeObserver.disconnect()
})
</script>

<style scoped>
.workbench-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 12px 0;
}

.pane {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.table-scroll {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.stat-row-4 { grid-template-columns: repeat(4, minmax(0, 1fr)); }
.stat-row-3 { grid-template-columns: repeat(3, minmax(0, 1fr)); }

.stat-row {
  flex: none;
  display: grid;
  gap: 12px;
  margin-bottom: 12px;
}

.stat-card {
  background: var(--color-fill-1);
  border: 1px solid var(--color-neutral-3);
  border-radius: 8px;
  padding: 10px 14px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.stat-label { font-size: 12px; color: var(--color-text-3); }
.stat-value { font-size: 20px; font-weight: 700; font-family: monospace, SFMono-Regular, Consolas; color: var(--color-text-1); }
.stat-value small { font-size: 12px; font-weight: 400; color: var(--color-text-3); }

.section-title {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 8px;
  padding-left: 8px;
  border-left: 3px solid rgb(var(--primary-6));
}

.filter-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.finish-progress-cell { display: flex; flex-direction: column; gap: 3px; width: 100%; }
.finish-progress-track { width: 100%; height: 6px; background: var(--color-fill-2); border-radius: 3px; overflow: hidden; }
.finish-progress-bar { height: 100%; background: rgb(var(--primary-6)); border-radius: 3px; }
.progress-text { font-size: 11px; color: var(--color-text-2); white-space: nowrap; }
.mono { font-family: monospace, SFMono-Regular, Consolas; }
.bold { font-weight: 700; }

.tab-switch { flex: none; }
.toolbar-right { display: flex; align-items: center; gap: 8px; }
</style>
