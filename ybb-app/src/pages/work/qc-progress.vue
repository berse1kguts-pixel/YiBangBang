<template>
  <view class="qc-progress-page">
    <view class="app-viewport">
      <!-- 顶部导航 -->
      <view class="page-nav">
        <view class="nav-back-circle" @tap="navigateBack">
          <text class="back-arrow">‹</text>
        </view>
        <view class="nav-center">
          <text class="nav-title">我的质检进度</text>
          <text class="nav-sub">{{ inspectorName || '质检员' }} · 仅显示本人提交</text>
        </view>
        <view class="nav-refresh" @tap="refreshAll">
          <text class="refresh-txt">{{ refreshing ? '刷新中' : '刷新' }}</text>
        </view>
      </view>

      <!-- 今日概览 -->
      <view class="stat-card">
        <view class="stat-cell">
          <text class="stat-num">{{ summary.inspectBatchCount || 0 }}</text>
          <text class="stat-label">今日提交</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell">
          <text class="stat-num">{{ summary.totalSampleQty || 0 }}</text>
          <text class="stat-label">抽检件数</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell">
          <text class="stat-num">{{ qualifiedRateText }}</text>
          <text class="stat-label">合格率</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell" :class="{ 'stat-warn': summary.aiPendingCount > 0 }">
          <text class="stat-num">{{ summary.aiPendingCount || 0 }}</text>
          <text class="stat-label">待出结果</text>
        </view>
      </view>

      <!-- 筛选 -->
      <scroll-view class="filter-bar" scroll-x :show-scrollbar="false">
        <view class="filter-chips">
          <view
            v-for="f in filters"
            :key="f.key"
            class="filter-chip"
            :class="{ active: activeFilter === f.key }"
            @tap="switchFilter(f.key)"
          >
            <text class="chip-text">{{ f.label }}</text>
          </view>
        </view>
      </scroll-view>

      <!-- 记录列表 -->
      <view class="record-list">
        <view
          v-for="item in records"
          :key="item.id"
          class="record-card"
          @tap="openDetail(item)"
        >
          <view class="rc-head">
            <text class="rc-no">{{ item.recordNo }}</text>
            <text class="rc-time">{{ formatTime(item.inspectTime) }}</text>
          </view>

          <view class="rc-title-row">
            <text class="rc-name">{{ item.productName || '未命名款' }}</text>
            <text class="rc-chip" :class="aiMeta(item).cls">{{ aiMeta(item).text }}</text>
          </view>

          <view class="rc-sub">
            <text class="rc-sub-txt">{{ item.productStyleNo || '—' }}</text>
            <text class="rc-dot">·</text>
            <text class="rc-sub-txt">{{ stageLabel(item.inspectType) }}</text>
            <text class="rc-dot">·</text>
            <text class="rc-sub-txt">{{ item.bundleNo || item.bedNo || '—' }}</text>
          </view>

          <view class="rc-foot">
            <text class="rc-qty">
              抽检 {{ item.sampleQty || 0 }} 件 · 不良 {{ item.defectQty || 0 }} 件
            </text>
            <text v-if="resultMeta(item).text" class="rc-result" :class="resultMeta(item).cls">
              {{ resultMeta(item).text }}
            </text>
          </view>
        </view>
      </view>

      <!-- 状态提示 -->
      <view v-if="loading && records.length === 0" class="state-tip">正在加载质检记录…</view>
      <view v-else-if="!loading && records.length === 0" class="empty-tip">
        <text class="empty-emoji">🧾</text>
        <text class="empty-title">{{ activeFilter === 'ALL' ? '还没有提交过质检' : '当前筛选下暂无记录' }}</text>
        <text class="empty-sub">{{ activeFilter === 'ALL' ? '去质检台扫码完成首检或拍照快检，这里会实时显示识别进度' : '切换到「全部」看看其它记录' }}</text>
      </view>
      <view v-else-if="finished" class="state-tip">共 {{ total }} 条，已全部加载</view>
      <view v-else class="state-tip">上拉加载更多</view>
    </view>

    <!-- 记录详情浮层 -->
    <view v-if="detailVisible" class="detail-mask" @tap="closeDetail">
      <view class="detail-sheet" @tap.stop>
        <view class="sheet-bar" />
        <view class="sheet-head">
          <text class="sheet-title">{{ detailRecord?.recordNo }}</text>
          <text class="sheet-close" @tap="closeDetail">关闭</text>
        </view>

        <scroll-view class="sheet-body" scroll-y>
          <view class="sheet-row">
            <text class="sr-label">款式</text>
            <text class="sr-value">{{ detailRecord?.productName || '—' }}（{{ detailRecord?.productStyleNo || '—' }}）</text>
          </view>
          <view class="sheet-row">
            <text class="sr-label">扎号</text>
            <text class="sr-value">{{ detailRecord?.bundleNo || '—' }}</text>
          </view>
          <view class="sheet-row">
            <text class="sr-label">阶段</text>
            <text class="sr-value">{{ stageLabel(detailRecord?.inspectType) }}</text>
          </view>
          <view class="sheet-row">
            <text class="sr-label">质检方案</text>
            <text class="sr-value">{{ detailRecord?.planName || '—' }}</text>
          </view>
          <view class="sheet-row">
            <text class="sr-label">检验时间</text>
            <text class="sr-value">{{ formatFullTime(detailRecord?.inspectTime) }}</text>
          </view>
          <view class="sheet-row">
            <text class="sr-label">抽检 / 不良</text>
            <text class="sr-value">
              {{ detailRecord?.sampleQty || 0 }} 件 / {{ detailRecord?.defectQty || 0 }} 件
              <text class="rate-txt">（不良率 {{ detailRecord?.defectRate ?? 0 }}%）</text>
            </text>
          </view>

          <view class="sheet-block">
            <text class="block-label">AI 快检结论</text>
            <view class="ai-box" :class="aiMeta(detailRecord || {}).cls">
              <text class="ai-box-title">{{ aiMeta(detailRecord || {}).text }}</text>
              <text class="ai-box-desc">{{ aiConclusion }}</text>
            </view>
          </view>

          <view class="sheet-block">
            <text class="block-label">判定结果</text>
            <text class="block-value" :class="resultMeta(detailRecord || {}).cls">
              {{ resultMeta(detailRecord || {}).text || '等待 AI 判定' }}
            </text>
          </view>

          <view v-if="detailRecord?.disposition" class="sheet-block">
            <text class="block-label">处理意见</text>
            <text class="block-value">{{ detailRecord.disposition }}</text>
          </view>
        </scroll-view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow, onHide, onUnload, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { qcApi } from '../../api/index.js'
import { appStorage } from '../../utils/storage.js'

/** AI 质检状态码（与后端 QcConstants.AI_STATUS_* 保持一致） */
const AI_STATUS = {
  NONE: 'NONE',
  PENDING: 'PENDING',
  PROCESSING: 'PROCESSING',
  SUCCESS: 'SUCCESS',
  FAILED: 'FAILED',
  MANUAL: 'MANUAL'
}

/** 检验结果码（与后端 QcInspectResult 保持一致） */
const INSPECT_RESULT = {
  PASS: 'PASS',
  REWORK: 'REWORK',
  SCRAP: 'SCRAP',
  PENDING: 'PENDING'
}

/** 工段编码 → 中文（含历史别名） */
const STAGE_LABEL = {
  CUT: '裁剪',
  CUTTING: '裁剪',
  FABRIC: '裁剪',
  SEW: '缝制',
  SEWING: '缝制',
  PACK: '包装',
  PACKING: '包装',
  IRON: '整烫',
  SAFE: '安规',
  OUTSOURCE: '外协'
}

/** 筛选档位 → 后端查询条件 */
const FILTERS = [
  { key: 'ALL', label: '全部' },
  { key: 'PENDING', label: '待出结果', aiStatus: `${AI_STATUS.PENDING},${AI_STATUS.PROCESSING}` },
  { key: 'DONE', label: '已出结论', aiStatus: `${AI_STATUS.SUCCESS},${AI_STATUS.FAILED},${AI_STATUS.MANUAL},${AI_STATUS.NONE}` },
  { key: 'DEFECT', label: '有不良', inspectResult: `${INSPECT_RESULT.REWORK},${INSPECT_RESULT.SCRAP},${INSPECT_RESULT.PENDING}` }
]

/** AI 出结论后仍在排队轮询的间隔（毫秒） */
const POLL_INTERVAL_MS = 6000
const PAGE_SIZE = 15

const inspectorName = ref('')
const records = ref([])
const summary = ref({ inspectBatchCount: 0, totalSampleQty: 0, qualifiedRate: 0, aiPendingCount: 0 })
const activeFilter = ref('ALL')
const loading = ref(false)
const refreshing = ref(false)
const finished = ref(false)
const total = ref(0)
const pageNo = ref(1)
const detailVisible = ref(false)
const detailRecord = ref(null)
const visible = ref(true)

let pollTimer = null

const filters = FILTERS

const qualifiedRateText = computed(() => {
  const rate = summary.value.qualifiedRate
  const num = rate === null || rate === undefined ? 0 : Number(rate)
  return `${Number.isFinite(num) ? num.toFixed(2) : '0.00'}%`
})

const aiConclusion = computed(() => {
  const record = detailRecord.value
  if (!record) return '暂无记录'
  const status = record.aiStatus
  if (status === AI_STATUS.PENDING) return '照片已上传，正在排队等待 AI 识别'
  if (status === AI_STATUS.PROCESSING) return 'AI 正在识别照片中的瑕疵，请稍候'
  if (status === AI_STATUS.FAILED) return 'AI 未能识别，请回到质检台人工判定'
  if (status === AI_STATUS.MANUAL) return '已由人工完成判定'
  if (status === AI_STATUS.SUCCESS) return record.remark || 'AI 识别完成'
  return '本条为标准检验，无 AI 快检结论'
})

function stageLabel(code) {
  if (!code) return '—'
  return STAGE_LABEL[String(code).toUpperCase()] || code
}

function aiMeta(record) {
  const status = record.aiStatus
  if (status === AI_STATUS.PENDING) return { text: '排队中', cls: 'chip-wait' }
  if (status === AI_STATUS.PROCESSING) return { text: '识别中', cls: 'chip-running' }
  if (status === AI_STATUS.FAILED) return { text: '待人工', cls: 'chip-plain' }
  if (status === AI_STATUS.MANUAL) return { text: '人工判定', cls: 'chip-manual' }
  if (status === AI_STATUS.SUCCESS) {
    const bad = record.inspectResult === INSPECT_RESULT.REWORK || record.inspectResult === INSPECT_RESULT.SCRAP
    return bad ? { text: '检出瑕疵', cls: 'chip-bad' } : { text: 'AI 合格', cls: 'chip-good' }
  }
  return { text: '标准检验', cls: 'chip-plain' }
}

function resultMeta(record) {
  // AI 排队/识别中时结论尚未产生，列表不展示结果，避免把"待复检"误读成已判定
  if (record.aiStatus === AI_STATUS.PENDING || record.aiStatus === AI_STATUS.PROCESSING) {
    return { text: '', cls: '' }
  }
  const result = record.inspectResult
  if (result === INSPECT_RESULT.REWORK) return { text: '返修返工', cls: 'res-warn' }
  if (result === INSPECT_RESULT.SCRAP) return { text: '报废', cls: 'res-bad' }
  if (result === INSPECT_RESULT.PENDING) return { text: '待复检', cls: 'res-plain' }
  return { text: '合格放行', cls: 'res-good' }
}

function pad(value) {
  return String(value).padStart(2, '0')
}

function formatTime(value) {
  if (!value) return '—'
  const date = new Date(String(value).replace(/-/g, '/'))
  if (Number.isNaN(date.getTime())) return String(value).slice(5, 16)
  return `${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function formatFullTime(value) {
  if (!value) return '—'
  const date = new Date(String(value).replace(/-/g, '/'))
  if (Number.isNaN(date.getTime())) return String(value)
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function todayText() {
  const now = new Date()
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function currentFilterParams() {
  const filter = FILTERS.find(item => item.key === activeFilter.value) || FILTERS[0]
  return { aiStatus: filter.aiStatus, inspectResult: filter.inspectResult }
}

async function fetchSummary() {
  const today = todayText()
  try {
    const res = await qcApi.getSummary({ mine: 1, startTime: today, endTime: today })
    summary.value = res || summary.value
  } catch (e) {
    // 概览失败不阻断列表展示
  }
}

async function fetchRecords(reset = false) {
  if (loading.value) return
  loading.value = true
  try {
    if (reset) {
      pageNo.value = 1
      finished.value = false
    }
    const params = {
      pageNo: pageNo.value,
      pageSize: PAGE_SIZE,
      mine: 1,
      ...currentFilterParams()
    }
    const res = await qcApi.getRecords(params)
    const rows = (res && res.records) || (res && res.rows) || []
    total.value = (res && res.total) || rows.length
    records.value = reset ? rows : records.value.concat(rows)
    finished.value = records.value.length >= total.value || rows.length < PAGE_SIZE
    if (!finished.value) pageNo.value += 1
  } catch (e) {
    finished.value = true
  } finally {
    loading.value = false
  }
}

function schedulePoll() {
  clearTimeout(pollTimer)
  if (!visible.value) return
  const hasPending = records.value.some(
    item => item.aiStatus === AI_STATUS.PENDING || item.aiStatus === AI_STATUS.PROCESSING
  )
  if (!hasPending && !(summary.value.aiPendingCount > 0)) return
  pollTimer = setTimeout(async () => {
    await Promise.all([fetchSummary(), fetchRecords(true)])
    schedulePoll()
  }, POLL_INTERVAL_MS)
}

async function refreshAll() {
  if (refreshing.value) return
  refreshing.value = true
  await Promise.all([fetchSummary(), fetchRecords(true)])
  schedulePoll()
  refreshing.value = false
}

function switchFilter(key) {
  if (activeFilter.value === key) return
  activeFilter.value = key
  records.value = []
  refreshAll()
}

function openDetail(record) {
  if (!record) return
  detailRecord.value = record
  detailVisible.value = true
}

function closeDetail() {
  detailVisible.value = false
  detailRecord.value = null
}

function navigateBack() {
  uni.navigateBack({
    fail: () => uni.reLaunch({ url: '/pages/index/index' })
  })
}

onLoad(() => {
  const profile = appStorage.get('user_profile', null)
  const username = profile?.username || appStorage.get('username') || ''
  inspectorName.value =
    profile?.realName || profile?.name || appStorage.get('real_name') || username || '质检员'
})

onShow(() => {
  visible.value = true
  refreshAll()
})

onHide(() => {
  visible.value = false
  clearTimeout(pollTimer)
})

onUnload(() => {
  clearTimeout(pollTimer)
})

onPullDownRefresh(async () => {
  await refreshAll()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (finished.value || loading.value) return
  fetchRecords(false)
})
</script>

<style lang="scss" scoped>
.qc-progress-page {
  min-height: 100vh;
  background-color: #eef1f5;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  box-sizing: border-box;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}

.app-viewport {
  width: 100%;
  max-width: 1240px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  padding-bottom: 40rpx;
}

.page-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 28rpx 14rpx;
  background: #ffffff;
  border-bottom: 3rpx solid #dde3ea;
}

.nav-back-circle {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 3rpx solid #dde3ea;
}

.back-arrow {
  color: #1b2129;
  font-size: 38rpx;
  margin-top: -4rpx;
}

.nav-center {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.nav-title {
  font-size: 30rpx;
  font-weight: 800;
  color: #1b2129;
}

.nav-sub {
  font-size: 21rpx;
  color: #56616f;
  margin-top: 2rpx;
}

.nav-refresh {
  min-width: 88rpx;
  text-align: right;
}

.refresh-txt {
  font-size: 24rpx;
  font-weight: 600;
  color: #2148e0;
}

.stat-card {
  margin: 20rpx 24rpx 0;
  background: #ffffff;
  border: 3rpx solid #dde3ea;
  border-radius: 16rpx;
  padding: 22rpx 8rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stat-cell {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
}

.stat-num {
  font-size: 38rpx;
  font-weight: 800;
  color: #1b2129;
  font-variant-numeric: tabular-nums;
}

.stat-label {
  font-size: 21rpx;
  color: #56616f;
}

.stat-warn .stat-num {
  color: #b45309;
}

.stat-divider {
  width: 2rpx;
  height: 44rpx;
  background: #e5e9ef;
}

.filter-bar {
  margin: 18rpx 24rpx 0;
  white-space: nowrap;
}

.filter-chips {
  display: inline-flex;
  align-items: center;
  gap: 14rpx;
}

.filter-chip {
  padding: 8rpx 24rpx;
  border-radius: 999rpx;
  border: 3rpx solid #dde3ea;
  background: #ffffff;
}

.chip-text {
  font-size: 23rpx;
  font-weight: 600;
  color: #56616f;
}

.filter-chip.active {
  border-color: #2148e0;
  background: #2148e0;
}

.filter-chip.active .chip-text {
  color: #ffffff;
}

.record-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  padding: 18rpx 24rpx 0;
}

.record-card {
  background: #ffffff;
  border: 3rpx solid #dde3ea;
  border-radius: 16rpx;
  padding: 20rpx 22rpx;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.rc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.rc-no {
  font-size: 22rpx;
  font-weight: 600;
  color: #56616f;
  font-family: 'Courier New', Courier, monospace;
}

.rc-time {
  font-size: 22rpx;
  color: #56616f;
  font-variant-numeric: tabular-nums;
}

.rc-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.rc-name {
  flex: 1;
  min-width: 0;
  font-size: 30rpx;
  font-weight: 800;
  color: #1b2129;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rc-chip {
  flex: none;
  padding: 4rpx 14rpx;
  border-radius: 8rpx;
  font-size: 21rpx;
  font-weight: 700;
  line-height: 30rpx;
}

.chip-good {
  color: #15803d;
  background: #eaf6ee;
}

.chip-bad {
  color: #b91c1c;
  background: #fdeceb;
}

.chip-wait {
  color: #b45309;
  background: #fdf4e3;
}

.chip-running {
  color: #2148e0;
  background: #eaeffe;
}

.chip-manual {
  color: #6d28d9;
  background: #f3ecfe;
}

.chip-plain {
  color: #56616f;
  background: #eef1f5;
}

.rc-sub {
  display: flex;
  align-items: center;
  gap: 8rpx;
  min-width: 0;
  font-size: 23rpx;
  color: #56616f;
}

.rc-sub-txt {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rc-dot {
  color: #c3ccd8;
}

.rc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 2rpx;
  padding-top: 12rpx;
  border-top: 2rpx solid #f0f3f7;
}

.rc-qty {
  font-size: 23rpx;
  color: #56616f;
  font-variant-numeric: tabular-nums;
}

.rc-result {
  font-size: 24rpx;
  font-weight: 800;
}

.res-good {
  color: #15803d;
}

.res-warn {
  color: #b45309;
}

.res-bad {
  color: #b91c1c;
}

.res-plain {
  color: #56616f;
}

.state-tip {
  padding: 28rpx 24rpx;
  text-align: center;
  font-size: 23rpx;
  color: #7a8696;
}

.empty-tip {
  padding: 80rpx 40rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12rpx;
}

.empty-emoji {
  font-size: 64rpx;
}

.empty-title {
  font-size: 28rpx;
  font-weight: 700;
  color: #1b2129;
}

.empty-sub {
  font-size: 23rpx;
  color: #56616f;
  text-align: center;
  line-height: 1.5;
}

.detail-mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  background: rgba(15, 23, 42, 0.45);
  display: flex;
  align-items: flex-end;
  justify-content: center;
  z-index: 99;
}

.detail-sheet {
  width: 100%;
  max-width: 1240px;
  max-height: 78vh;
  background: #ffffff;
  border-radius: 28rpx 28rpx 0 0;
  padding: 12rpx 28rpx 32rpx;
  display: flex;
  flex-direction: column;
}

.sheet-bar {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background: #dde3ea;
  align-self: center;
  margin-bottom: 16rpx;
}

.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 16rpx;
  border-bottom: 2rpx solid #f0f3f7;
}

.sheet-title {
  font-size: 28rpx;
  font-weight: 800;
  color: #1b2129;
  font-family: 'Courier New', Courier, monospace;
}

.sheet-close {
  font-size: 24rpx;
  color: #2148e0;
  font-weight: 600;
}

.sheet-body {
  padding-top: 10rpx;
}

.sheet-row {
  display: flex;
  align-items: flex-start;
  gap: 20rpx;
  padding: 10rpx 0;
}

.sr-label {
  flex: none;
  width: 140rpx;
  font-size: 23rpx;
  color: #56616f;
}

.sr-value {
  flex: 1;
  font-size: 24rpx;
  color: #1b2129;
  line-height: 1.5;
}

.rate-txt {
  color: #56616f;
  font-size: 22rpx;
}

.sheet-block {
  margin-top: 16rpx;
  padding-top: 12rpx;
  border-top: 2rpx solid #f0f3f7;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.block-label {
  font-size: 22rpx;
  font-weight: 700;
  color: #56616f;
}

.block-value {
  font-size: 25rpx;
  font-weight: 700;
  color: #1b2129;
  line-height: 1.5;
}

.ai-box {
  border-radius: 12rpx;
  padding: 16rpx 18rpx;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.ai-box-title {
  font-size: 25rpx;
  font-weight: 800;
}

.ai-box-desc {
  font-size: 23rpx;
  line-height: 1.5;
  color: #334155;
}
</style>
