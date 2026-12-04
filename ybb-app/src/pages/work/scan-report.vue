<template>
  <view class="scan-work-station">
    <view class="app-viewport">
      <!-- 1. 顶部专业工业导航条 -->
      <view class="station-nav">
        <view class="nav-back-circle" @tap.stop="navigateBack">
          <text class="back-arrow">‹</text>
        </view>
        <view class="nav-center">
          <text class="nav-main-title">车间扫码过站 · 生产报工</text>
          <text class="nav-sub-info">{{ stationInfoText }}</text>
        </view>
        <view class="auto-flow-toggle" :class="{ active: autoSubmitMode }" @tap="toggleAutoMode">
          <text class="auto-icon">⚡</text>
          <text class="auto-txt">{{ autoSubmitMode ? '连扫秒报' : '手动确认' }}</text>
        </view>
      </view>

      <!-- 代报工模式横幅（组长/主管代录） -->
      <view class="proxy-banner" v-if="proxyName">
        <text class="proxy-badge">代报工</text>
        <text class="proxy-text">组长/主管代录 · 本单记账到【{{ proxyName }}】名下</text>
      </view>

      <!-- 2. 激光扫码取景感知舱 -->
      <view class="scan-chamber-card">
        <view class="chamber-box" :class="{ scanning: isScanning, active: isFocused }">
          <view class="cross-corner top-left"></view>
          <view class="cross-corner top-right"></view>
          <view class="cross-corner bottom-left"></view>
          <view class="cross-corner bottom-right"></view>

          <view class="laser-scanner-line" v-if="isScanning"></view>

          <view class="input-inner-wrap">
            <text class="barcode-prefix">扎号:</text>
            <input
              class="hidden-hardware-input"
              v-model="barcode"
              placeholder="扫描或输入分包菲票扎号 (如 B2026...)"
              :focus="autoFocus"
              @focus="onInputFocus"
              @blur="onInputBlur"
              @confirm="handleScanConfirm"
              confirm-type="send"
            />
            <view v-if="barcode" class="clear-circle" @tap="clearCurrent">×</view>
          </view>

          <view class="cam-scan-trigger" @tap="triggerCameraScan">
            <text class="cam-icon">📷</text>
            <text class="cam-label">软扫码</text>
          </view>
        </view>

        <view class="scan-mode-bar">
          <view class="status-indicator">
            <view class="live-dot"></view>
            <text class="hint-text">红外扫码枪已联机 · 扫码自动确权</text>
          </view>
        </view>

        <!-- 3. 【核心防错：作业工段记忆选择器】避免车缝工误点裁剪或包装工序 -->
        <view class="section-selector-bar">
          <text class="sec-label">当前报工工段:</text>
          <view class="sec-capsules">
            <view 
              v-for="sec in workSectionOptions" 
              :key="sec.code"
              class="sec-cap"
              :class="{ active: currentSection === sec.code }"
              @tap="switchSection(sec.code)"
            >
              <text class="sec-cap-txt">{{ sec.name }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 3. 主体工作区：待机态 vs 真实扎单菲票卡片 -->
      <view class="main-stage">
        <!-- 待机态 (无假数据误导) -->
        <view v-if="!bundleData" class="pure-standby-view">
          <view class="radar-scan-graphic">
            <view class="radar-circle c1"></view>
            <view class="radar-circle c2"></view>
            <view class="center-ticket-icon">🏷️</view>
          </view>
          <text class="standby-primary">等待扎单条码就绪</text>
          <text class="standby-secondary">请用扫描枪对准裁床扎单条码，系统将真实调用后端解析工序与工价</text>
          <view class="flow-pill-demo">
            <text class="step-tag">1. 扫菲票</text>
            <text class="step-arrow">→</text>
            <text class="step-tag">2. 确权带出</text>
            <text class="step-arrow">→</text>
            <text class="step-tag">3. 拍击报工</text>
          </view>
        </view>

        <!-- 确权态：拟真工业撕纸菲票 (数据全部真实) -->
        <view v-else class="skeuo-ticket-card">
          <view class="ticket-header-hang">
            <view class="hang-hole"></view>
            <view class="ticket-type-label">裁床标准菲票 (捆扎单)</view>
            <view class="ticket-no-mono">{{ bundleData.bundleNo }}</view>
          </view>

          <view class="ticket-body">
            <view class="style-row">
              <text class="style-title">{{ bundleData.productName || '—' }}</text>
              <view class="style-code-badge">{{ bundleData.productNumber || '—' }}</view>
            </view>

            <view class="color-size-pill-row">
              <view class="color-bubble">
                <view class="color-swatch" :style="{ background: '#C81E1E' }"></view>
                <text class="color-name">{{ bundleData.colorName || '—' }}</text>
              </view>
              <view class="size-bubble">
                <text class="size-lbl">尺码:</text>
                <text class="size-val">{{ bundleData.sizeName || bundleData.sizeCode || '—' }}</text>
              </view>
              <view class="bed-bubble">
                <text class="bed-lbl">扎数:</text>
                <text class="bed-val">{{ bundleData.qty ?? 0 }}件/扎</text>
              </view>
            </view>

            <!-- 数量与工价焦点区 -->
            <view class="ticket-metrics-highlight">
              <view class="highlight-box">
                <text class="box-lbl">本扎数量</text>
                <view class="box-val-row text-orange">
                  <text class="box-num">{{ bundleData.qty ?? 0 }}</text>
                  <text class="box-unit">件</text>
                </view>
              </view>
              <view class="highlight-divider"></view>
              <view class="highlight-box">
                <text class="box-lbl">当前报工工序</text>
                <view class="box-val-row" :class="isBundleAllFinished ? 'text-finished' : 'text-green'">
                  <text class="box-num text-sm" v-if="isBundleAllFinished">全流程完工 ✓ (无需报工)</text>
                  <text class="box-num text-sm" v-else-if="selectedReportSteps.length === 1">
                    {{ selectedReportSteps[0].stepName }} (¥{{ Number(selectedReportSteps[0].piecePrice || 0).toFixed(2) }})
                  </text>
                  <text class="box-num text-sm" v-else-if="selectedReportSteps.length > 1">
                    已选 {{ selectedReportSteps.length }} 道 (¥{{ totalSelectedPrice }})
                  </text>
                  <text class="box-num text-sm text-gray" v-else>请选择待报工序</text>
                </view>
              </view>
            </view>

            <!-- 工序流向选择（按所选工段智能过滤） -->
            <view class="process-flow-track" v-if="filteredSteps && filteredSteps.length">
              <view class="track-header">
                <text class="track-title">【{{ currentSectionName }}】工序：</text>
                <view class="track-actions">
                  <view 
                    class="btn-select-all" 
                    :class="{ 'is-active': isAllSectionSelected }" 
                    @tap="toggleSelectAll"
                    v-if="pendingStepsInCurrentSection.length > 0"
                  >
                    {{ isAllSectionSelected ? '取消全选' : '一键全选' }}
                  </view>
                  <text class="track-filter-hint" v-if="currentSection !== 'ALL'" @tap="switchSection('ALL')">查看全款工序 ›</text>
                </view>
              </view>
              <view class="step-chips-wrap">
                <view
                  v-for="(st, idx) in filteredSteps"
                  :key="idx"
                  class="step-chip"
                  :class="{ 
                    active: isStepSelected(st), 
                    done: st.status === 'DONE',
                    locked: st.status === 'LOCKED'
                  }"
                  @tap="handleSelectStep(st)"
                >
                  <text class="step-chip-name">{{ st.stepName }}</text>
                  <text class="step-chip-status done" v-if="st.status === 'DONE'">已完</text>
                  <text class="step-chip-status selected" v-else-if="isStepSelected(st)">✓ 已选</text>
                  <text class="step-chip-status ready" v-else-if="st.status === 'READY'">待报</text>
                  <text class="step-chip-status locked" v-else-if="st.status === 'LOCKED'">锁定</text>
                </view>
              </view>
            </view>
          </view>

          <view class="ticket-sawtooth-bottom">
            <view class="tooth" v-for="n in 20" :key="n"></view>
          </view>
        </view>
      </view>

      <!-- 4. 底部拍击报工动作条（暗夜工业底栏，未填报完成禁止点击） -->
      <view class="bottom-floating-deck" v-if="bundleData">
        <button
          class="heavy-duty-btn"
          :class="{
            ready: isReportReady,
            disabled: !isReportReady,
            finished: isBundleAllFinished
          }"
          :loading="isSubmitting"
          :disabled="!isReportReady || isSubmitting"
          @tap="handleSubmitReport"
        >
          <view class="btn-front-plate" :class="{ 'disabled-plate': !isReportReady, 'finished-plate': isBundleAllFinished }">
            <text class="btn-main-action">{{ submitButtonActionText }}</text>
            <text class="btn-reward-tip">{{ submitButtonSubText }}</text>
          </view>
        </button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { sewApi } from '../../api/index.js'
import { appStorage } from '../../utils/storage.js'

const barcode = ref('')
const isFocused = ref(false)
const autoFocus = ref(true)
const isScanning = ref(false)
const isSubmitting = ref(false)
const autoSubmitMode = ref(false)
const bundleData = ref(null)
const selectedStepIds = ref([])

// 操作人员响应式状态（工位自适应当前真实登录人身份）
const operatorName = ref('')
const operatorUsername = ref('')
const operatorTeamName = ref('')
const operatorRole = ref('')

function syncOperatorInfo() {
  const profile = appStorage.get('user_profile', null)
  const u = profile?.username || appStorage.get('username') || ''
  const n = profile?.realName || profile?.name || appStorage.get('real_name') || u || '车间工人'
  operatorUsername.value = u
  operatorName.value = n
  operatorTeamName.value = profile?.teamName || ''
  operatorRole.value = profile?.mobileView || appStorage.get('active_role') || ''
}

// 模块初始化同步
syncOperatorInfo()

// 代报工上下文（组长/主管代录：报工记账到指定员工名下）
const proxyId = ref('')
const proxyName = ref('')
onLoad((options) => {
  if (options && options.proxyId) {
    proxyId.value = String(options.proxyId)
    proxyName.value = decodeURIComponent(options.proxyName || '')
  }
})

onShow(() => {
  // 每次页面展现（包括路由切换、账号切换后切回），均精准同步最新登录人身份
  syncOperatorInfo()
})

// 工位展示文案（自适应当前真实登录人身份，杜绝硬编码与跨账号残留）
const stationInfoText = computed(() => {
  const u = operatorUsername.value || 'admin'
  const n = operatorName.value || '车间员工'
  const team = operatorTeamName.value ? ` · ${operatorTeamName.value}` : ''
  const r = operatorRole.value
  const profile = appStorage.get('user_profile', null)
  if (r === 'ADMIN' || u === 'admin' || profile?.admin) {
    return `企业工作台 · ${n} (${u})`
  }
  return `车间工位 · ${n} (${u})${team}`
})

// 【工段记忆与智能工序过滤体系】车间扫码过站服务于分包后流水线，工段由缝制与后道组成（裁剪已在分包前整床报工完成）
const workSectionOptions = [
  { code: 'SEW', name: '缝制工段' },
  { code: 'PACK', name: '后道工段' },
  { code: 'ALL', name: '全厂工序' }
]

const currentSection = ref('SEW')
const currentSectionName = computed(() => {
  return workSectionOptions.find(o => o.code === currentSection.value)?.name || '当前工段'
})

// 判断工序属于哪个工段（依据 categoryName 或 stepName）
function getStepSection(st) {
  const cat = (st.categoryName || '').toLowerCase()
  const name = (st.stepName || '').toLowerCase()
  if (cat.includes('裁') || name.includes('裁') || name.includes('拉布')) return 'CUT'
  if (cat.includes('包') || cat.includes('烫') || name.includes('整烫') || name.includes('包装') || name.includes('修线') || name.includes('吊牌')) return 'PACK'
  return 'SEW' // 默认归属于缝制工段
}

// 经过工段智能过滤后的工序列表（避免车缝工人误点裁剪或包装工序）
const filteredSteps = computed(() => {
  if (!bundleData.value || !bundleData.value.steps) return []
  if (currentSection.value === 'ALL') return bundleData.value.steps
  const matched = bundleData.value.steps.filter(st => getStepSection(st) === currentSection.value)
  // 若当前工段暂无匹配工序，展示全款工序防空
  return matched.length > 0 ? matched : bundleData.value.steps
})

// 切换工段并自动记住本地
function switchSection(secCode) {
  currentSection.value = secCode
  appStorage.set('work_section', secCode)
  // 重新对焦当前工段下的首个待报工序
  if (bundleData.value && filteredSteps.value.length > 0) {
    const nextInSec = filteredSteps.value.find(s => s.status !== 'DONE' && (s.status === 'READY' || Number(s.remainQty || 1) > 0))
    if (nextInSec) {
      setSelectedByStep(nextInSec)
    }
  }
}

// 当前工段可报工序
const pendingStepsInCurrentSection = computed(() => {
  return filteredSteps.value.filter(s => s.status !== 'DONE' && Number(s.remainQty || 1) > 0)
})

// 是否本工段待报工序已全选
const isAllSectionSelected = computed(() => {
  const pending = pendingStepsInCurrentSection.value
  if (pending.length === 0) return false
  return pending.every(s => selectedStepIds.value.includes(s.stepId))
})

// 校验整扎是否全工序已完工
const isBundleAllFinished = computed(() => {
  if (!bundleData.value) return false
  if (bundleData.value.status === 'FINISHED') return true
  const steps = bundleData.value.steps || []
  if (steps.length === 0) return false
  return steps.every(s => s.status === 'DONE')
})

// 严格校验是否已完成所有需要的数据填报（防止未选工序或无效状态下误点击保存）
const isReportReady = computed(() => {
  if (!bundleData.value) return false
  if (isBundleAllFinished.value) return false
  if (selectedReportSteps.value.length === 0) return false
  return true
})

// 选中的全部报工工序（按路线顺序输出，包含多选与并行工序）
const selectedReportSteps = computed(() => {
  if (!bundleData.value || !bundleData.value.steps || selectedStepIds.value.length === 0) return []
  return bundleData.value.steps.filter(s => selectedStepIds.value.includes(s.stepId))
})

// 选中工序合并总工价
const totalSelectedPrice = computed(() => {
  const sum = selectedReportSteps.value.reduce((acc, s) => acc + Number(s.piecePrice || 0), 0)
  return sum.toFixed(2)
})

// 选中工序中最小剩余可报数（整扎过站）
const minRemainQty = computed(() => {
  const steps = selectedReportSteps.value
  if (steps.length === 0) return Number(bundleData.value?.qty || 0)
  const remains = steps.map(s => Number(s.remainQty !== undefined ? s.remainQty : (bundleData.value?.qty || 0)))
  return Math.min(...remains)
})

// 判断卡片是否选中
function isStepSelected(st) {
  return selectedStepIds.value.includes(st.stepId)
}

// 一键全选/取消全选本工段工序
function toggleSelectAll() {
  const pending = pendingStepsInCurrentSection.value
  if (pending.length === 0) {
    uni.showToast({ title: '当前工段暂无可报工序', icon: 'none' })
    return
  }
  if (isAllSectionSelected.value) {
    // 已全选：取消全选，恢复为仅选择第一道待报工序
    setSelectedByStep(pending[0])
    uni.showToast({ title: '已取消全选，保留首道工序', icon: 'none' })
  } else {
    // 全选：将当前工段待报工序与涉及的并行工序整组合并加入
    const all = bundleData.value?.steps || []
    const ids = new Set(pending.map(s => s.stepId))
    all.forEach(s => {
      if (s.parallelGroup && s.status !== 'DONE') {
        if (pending.some(p => p.parallelGroup === s.parallelGroup)) {
          ids.add(s.stepId)
        }
      }
    })
    selectedStepIds.value = Array.from(ids)
    uni.showToast({ title: `已全选本工段 ${ids.size} 道工序`, icon: 'none' })
  }
}

// 智能根据点击的目标工序，连续选取从最早待报工序至该工序（严格符合后端防呆规范）
function setSelectedByStep(st) {
  if (!bundleData.value || !bundleData.value.steps) return
  const allSteps = bundleData.value.steps
  const targetIdx = allSteps.findIndex(s => s.stepId === st.stepId)
  if (targetIdx === -1) return

  const firstPendingIdx = allSteps.findIndex(s => s.status !== 'DONE' && Number(s.remainQty || 1) > 0)
  if (firstPendingIdx === -1) {
    selectedStepIds.value = []
    return
  }

  const start = Math.min(firstPendingIdx, targetIdx)
  const end = Math.max(firstPendingIdx, targetIdx)
  const ids = new Set()
  for (let i = start; i <= end; i++) {
    const step = allSteps[i]
    if (step.status !== 'DONE') {
      ids.add(step.stepId)
      if (step.parallelGroup) {
        allSteps.filter(s => s.parallelGroup === step.parallelGroup && s.status !== 'DONE')
          .forEach(s => ids.add(s.stepId))
      }
    }
  }
  selectedStepIds.value = Array.from(ids)
}

// 底部大按钮主文案
const submitButtonActionText = computed(() => {
  if (!bundleData.value) return '请先扫描或输入扎单条码'
  if (isBundleAllFinished.value) return '本 扎 单 已 全 部 完 工'
  const count = selectedReportSteps.value.length
  if (count === 0) return '请点选上方待报工序'
  if (count === 1) return '拍 击 完 成 报 工'
  return `拍 击 完 成 合 并 报 工 (${count}道工序)`
})

// 底部大按钮辅助提示
const submitButtonSubText = computed(() => {
  if (!bundleData.value) return '等待扎单条码就绪'
  if (isBundleAllFinished.value) return '全流程完工 · 计件已实时落盘'
  const steps = selectedReportSteps.value
  if (steps.length === 0) return '未选定工序 · 请在工序卡片中点击选择'
  if (steps.length === 1) {
    return `报工【${steps[0].stepName}】· 计件实收 ¥${Number(steps[0].piecePrice || 0).toFixed(2)}`
  }
  const nameText = steps.map(s => s.stepName).join(' + ')
  return `合并报工【${nameText}】· 计件实收 ¥${totalSelectedPrice.value}`
})

onMounted(() => {
  syncOperatorInfo()
  // 读取本地记忆的报工工段
  const savedSection = appStorage.get('work_section')
  if (savedSection && workSectionOptions.some(o => o.code === savedSection)) {
    currentSection.value = savedSection
  }
})

function navigateBack() {
  const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
  if (pages && pages.length > 1) {
    uni.navigateBack({
      delta: 1,
      fail: () => {
        uni.reLaunch({ url: '/pages/index/index' })
      }
    })
  } else {
    uni.reLaunch({
      url: '/pages/index/index',
      fail: () => {
        if (typeof window !== 'undefined') {
          window.location.hash = '#/pages/index/index'
        }
      }
    })
  }
}

function onInputFocus() {
  isFocused.value = true
}

function onInputBlur() {
  isFocused.value = false
}

function clearCurrent() {
  barcode.value = ''
  bundleData.value = null
  selectedStepIds.value = []
}

function fillBundle(no) {
  barcode.value = no
  handleScanConfirm()
}

function toggleAutoMode() {
  autoSubmitMode.value = !autoSubmitMode.value
  uni.showToast({
    title: autoSubmitMode.value ? '已开启「连扫秒报」：扫码即完成' : '已恢复「手动确认」模式',
    icon: 'none'
  })
}

function triggerCameraScan() {
  uni.scanCode({
    success: (res) => {
      barcode.value = res.result
      handleScanConfirm()
    }
  })
}

// 点击选择工序：支持单工序点选、多工序连续合并报工及再次点击反选
function handleSelectStep(st) {
  if (st.status === 'DONE') {
    uni.showToast({ title: '该工序已报满完工，无需重复报工', icon: 'none' })
    return
  }
  if (st.status === 'LOCKED') {
    uni.showToast({ title: '前道工序未完成，请按工艺顺序流转', icon: 'none' })
    return
  }

  // 若当前已选且仅选中这道工序，再次点击则反选取消
  if (selectedStepIds.value.length === 1 && selectedStepIds.value.includes(st.stepId)) {
    selectedStepIds.value = []
    return
  }

  // 若当前选中了多道工序，且点击的是选区最末道工序，则缩减末道工序
  if (selectedStepIds.value.length > 1 && selectedStepIds.value[selectedStepIds.value.length - 1] === st.stepId) {
    selectedStepIds.value = selectedStepIds.value.slice(0, -1)
    return
  }

  // 正常连续选取：从首个未报工序连续选至当前工序（符合流水线防跳站与连续报工逻辑）
  setSelectedByStep(st)
}

async function handleScanConfirm() {
  const code = barcode.value.trim()
  if (!code) {
    uni.showToast({ title: '请输入或扫描有效扎单条码', icon: 'none' })
    return
  }

  // 裁剪计划单防呆友好提示
  if (code.toUpperCase().startsWith('CUT')) {
    uni.showModal({
      title: '单号提示',
      content: '当前输入的是裁剪计划单号。车间流转报工需先在电脑后台完成裁剪报工并分包，请扫描或输入贴在裁片包上的分包扎号（以 B 开头，如 B2026...）。',
      showCancel: false,
      confirmText: '我知道了'
    })
    return
  }

  isScanning.value = true
  try {
    const res = await sewApi.scan(code)
    isScanning.value = false
    if (!res) {
      uni.showToast({ title: '扎单数据不存在或解析失败', icon: 'none' })
      return
    }
    bundleData.value = res

    // 【核心防呆：优先在当前选定工段中锁定首个待报工序】
    if (isBundleAllFinished.value) {
      selectedStepIds.value = []
      uni.showToast({ title: '本扎已全流程完工入库', icon: 'none' })
    } else if (filteredSteps.value && filteredSteps.value.length > 0) {
      const nextStep = filteredSteps.value.find(s => s.status !== 'DONE' && (s.status === 'READY' || Number(s.remainQty || 1) > 0))
      if (nextStep) {
        setSelectedByStep(nextStep)
      } else {
        selectedStepIds.value = []
      }
    } else if (bundleData.value.steps && bundleData.value.steps.length > 0) {
      const nextStep = bundleData.value.steps.find(s => s.status !== 'DONE' && (s.status === 'READY' || Number(s.remainQty || 1) > 0))
      if (nextStep) {
        setSelectedByStep(nextStep)
      } else {
        selectedStepIds.value = []
      }
    }

    uni.vibrateShort({ success: () => {} })

    if (autoSubmitMode.value && selectedReportSteps.value.length > 0) {
      setTimeout(() => {
        handleSubmitReport()
      }, 300)
    }
  } catch (err) {
    isScanning.value = false
    const msg = (err && (err.message || err.msg)) || '扎单解析异常，请核对条码'
    uni.showToast({ title: msg, icon: 'none', duration: 2500 })
  }
}

async function handleSubmitReport() {
  if (!bundleData.value || selectedReportSteps.value.length === 0 || isSubmitting.value) {
    if (isBundleAllFinished.value) {
      uni.showToast({ title: '该扎单已全流程完工，不可重复报工', icon: 'none' })
    }
    return
  }

  isSubmitting.value = true
  try {
    // 严格对齐后端 SewReportSubmitReq 数据结构（支持全选/多选多工序合并上报）
    const reportSteps = selectedReportSteps.value
    const payload = {
      bundleNo: bundleData.value.bundleNo,
      routingId: bundleData.value.routingId,
      routingStepIds: reportSteps.map(s => s.stepId),
      qty: Number(minRemainQty.value || bundleData.value.qty || 0),
      source: 'APP'
    }
    // 代报工：报工记账到指定员工名下
    if (proxyId.value) {
      payload.operatorId = Number(proxyId.value)
      payload.operatorName = proxyName.value
    }
    await sewApi.report(payload)

    isSubmitting.value = false
    uni.showToast({
      title: `【${reportSteps.map(s => s.stepName).join('、')}】报工成功！`,
      icon: 'success',
      duration: 1800
    })

    // 重新拉取一次该扎单最新流转状态
    setTimeout(() => {
      handleScanConfirm()
    }, 1000)
  } catch (e) {
    isSubmitting.value = false
    uni.showToast({ title: (e && e.message) || '报工失败，请重试', icon: 'none', duration: 2500 })
  }
}
</script>

<style lang="scss" scoped>
.scan-work-station {
  min-height: 100vh;
  background-color: #EEF1F5;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  box-sizing: border-box;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
}

.app-viewport {
  width: 100%;
  max-width: 480px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
}

/* 宽体平板横屏响应式适配 (>= 768px) */
@media screen and (min-width: 768px) {
  .app-viewport {
    max-width: 1100px;
    padding: 20rpx 30rpx 140rpx;
  }

  .process-flow-track .step-chips-wrap {
    display: grid !important;
    grid-template-columns: repeat(4, 1fr) !important;
    gap: 16rpx !important;

    .step-chip {
      padding: 16rpx 20rpx !important;
      justify-content: space-between !important;
    }
  }

  .bottom-floating-deck .heavy-duty-btn {
    max-width: 800px !important;
  }
}

.station-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 20rpx 16rpx;
  background: #EEF1F5;

  .nav-back-circle {
    width: 68rpx;
    height: 68rpx;
    border-radius: 50%;
    background: #FFFFFF;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 3rpx solid #DDE3EA;

    .back-arrow { color: #2148E0; font-size: 40rpx; margin-top: -4rpx; }
  }

  .nav-center {
    display: flex;
    flex-direction: column;
    align-items: center;

    .nav-main-title { font-size: 30rpx; font-weight: 800; color: #1B2129; }
    .nav-sub-info { font-size: 22rpx; color: #56616F; margin-top: 4rpx; }
  }

  .auto-flow-toggle {
    display: flex;
    align-items: center;
    gap: 6rpx;
    background: #FFFFFF;
    padding: 8rpx 18rpx;
    border-radius: 999rpx;
    border: 3rpx solid #DDE3EA;

    &.active {
      background: #2148E0;
      border-color: #2148E0;
      .auto-icon, .auto-txt { color: #FFFFFF; font-weight: 700; }
    }

    .auto-icon { font-size: 22rpx; color: #56616F; }
    .auto-txt { font-size: 22rpx; color: #1B2129; }
  }
}

.scan-chamber-card {
  padding: 16rpx 20rpx;

  .chamber-box {
    background: #FFFFFF;
    border: 3rpx solid #2148E0;
    border-radius: 24rpx;
    padding: 16rpx 20rpx;
    position: relative;
    display: flex;
    align-items: center;
    gap: 16rpx;

    &.active {
      border-color: #2148E0;
    }

    .cross-corner {
      display: none;
    }

    .laser-scanner-line {
      position: absolute;
      top: 0;
      left: 10%;
      right: 10%;
      height: 4rpx;
      background: #2148E0;
      animation: scanMove 1.2s infinite ease-in-out;
    }

    .input-inner-wrap {
      flex: 1;
      display: flex;
      align-items: center;

      .barcode-prefix {
        font-size: 24rpx;
        color: #2148E0;
        font-weight: 800;
        margin-right: 12rpx;
      }
      .hidden-hardware-input {
        flex: 1;
        font-size: 28rpx;
        font-weight: 600;
        color: #1B2129;
      }
      .clear-circle {
        width: 40rpx;
        height: 40rpx;
        background: #56616F;
        color: #FFFFFF;
        border-radius: 50%;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 24rpx;
      }
    }

    .cam-scan-trigger {
      display: flex;
      flex-direction: column;
      align-items: center;
      background: #2148E0;
      padding: 8rpx 18rpx;
      border-radius: 12rpx;

      .cam-icon { font-size: 24rpx; }
      .cam-label { font-size: 18rpx; color: #FFFFFF; font-weight: 700; }
    }
  }

  .scan-mode-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 12rpx;
    padding: 0 4rpx;

    .status-indicator {
      display: flex;
      align-items: center;
      gap: 8rpx;
      .live-dot {
        width: 10rpx;
        height: 10rpx;
        border-radius: 50%;
        background: #0A7C3D;
      }
      .hint-text { font-size: 20rpx; color: #56616F; }
    }

    .quick-bundle-pills {
      display: flex;
      align-items: center;
      gap: 8rpx;

      .pill-label { font-size: 18rpx; color: #56616F; }
      .quick-pill {
        font-size: 20rpx;
        background: #EEF1F5;
        color: #2148E0;
        padding: 2rpx 10rpx;
        border-radius: 6rpx;
        cursor: pointer;
      }
    }
  }

  .section-selector-bar {
    display: flex;
    align-items: center;
    gap: 12rpx;
    margin-top: 14rpx;
    padding-top: 10rpx;
    border-top: 3rpx solid #DDE3EA;

    .sec-label {
      font-size: 20rpx;
      font-weight: 700;
      color: #56616F;
      white-space: nowrap;
    }

    .sec-capsules {
      display: flex;
      align-items: center;
      gap: 8rpx;
      flex: 1;

      .sec-cap {
        flex: 1;
        padding: 6rpx 12rpx;
        border-radius: 12rpx;
        background: #FFFFFF;
        border: 3rpx solid #DDE3EA;
        display: flex;
        align-items: center;
        justify-content: center;
        cursor: pointer;
        transition: all 0.15s;

        .sec-cap-txt {
          font-size: 20rpx;
          color: #1B2129;
          font-weight: 700;
        }

        &.active {
          background: #2148E0;
          border-color: #2148E0;
          .sec-cap-txt {
            color: #FFFFFF;
          }
        }
      }
    }
  }
}

@keyframes scanMove {
  0% { top: 10%; opacity: 0.3; }
  50% { top: 85%; opacity: 1; }
  100% { top: 10%; opacity: 0.3; }
}

.main-stage {
  flex: 1;
  background: #EEF1F5;
  padding: 24rpx 24rpx 160rpx;
  display: flex;
  flex-direction: column;
}

.pure-standby-view {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60rpx 20rpx;

  .radar-scan-graphic {
    position: relative;
    width: 160rpx;
    height: 160rpx;
    margin-bottom: 28rpx;
    display: flex;
    align-items: center;
    justify-content: center;

    .radar-circle {
      position: absolute;
      border-radius: 50%;
      border: 3rpx solid #DDE3EA;
      &.c1 { width: 100%; height: 100%; }
      &.c2 { width: 68%; height: 68%; border-color: #DDE3EA; }
    }
    .center-ticket-icon { font-size: 64rpx; }
  }

  .standby-primary {
    font-size: 32rpx;
    font-weight: 800;
    color: #1B2129;
    margin-bottom: 8rpx;
  }
  .standby-secondary {
    font-size: 24rpx;
    color: #56616F;
    text-align: center;
    margin-bottom: 28rpx;
  }

  .flow-pill-demo {
    display: flex;
    align-items: center;
    gap: 10rpx;
    background: #FFFFFF;
    padding: 8rpx 20rpx;
    border-radius: 999rpx;
    border: 3rpx solid #DDE3EA;

    .step-tag { font-size: 20rpx; color: #1B2129; font-weight: 700; }
    .step-arrow { font-size: 18rpx; color: #56616F; }
  }
}

.skeuo-ticket-card {
  background: #FFFFFF;
  border-radius: 24rpx;
  border: 3rpx solid #DDE3EA;
  overflow: hidden;

  .ticket-header-hang {
    background: #EEF1F5;
    border-bottom: 3rpx solid #DDE3EA;
    padding: 20rpx 24rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;

    .hang-hole {
      width: 20rpx;
      height: 20rpx;
      border-radius: 50%;
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
    }
    .ticket-type-label { font-size: 22rpx; color: #56616F; font-weight: 700; }
    .ticket-no-mono { font-size: 24rpx; color: #2148E0; font-weight: 800; font-family: monospace; }
  }

  .ticket-body {
    padding: 24rpx;

    .style-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 20rpx;

      .style-title { font-size: 32rpx; font-weight: 900; color: #1B2129; }
      .style-code-badge {
        background: #EEF1F5;
        border: 3rpx solid #DDE3EA;
        color: #1B2129;
        font-size: 20rpx;
        padding: 4rpx 12rpx;
        border-radius: 12rpx;
        font-family: monospace;
      }
    }

    .color-size-pill-row {
      display: flex;
      gap: 12rpx;
      margin-bottom: 24rpx;

      .color-bubble, .size-bubble, .bed-bubble {
        background: #EEF1F5;
        border: 3rpx solid #DDE3EA;
        padding: 8rpx 16rpx;
        border-radius: 999rpx;
        display: flex;
        align-items: center;
        gap: 8rpx;
        font-size: 22rpx;
        font-weight: 700;
        color: #1B2129;
      }
      .color-swatch {
        width: 20rpx;
        height: 20rpx;
        border-radius: 50%;
      }
      .size-lbl, .bed-lbl { color: #56616F; font-weight: 500; }
    }

    .ticket-metrics-highlight {
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 20rpx;
      display: flex;
      justify-content: space-around;
      align-items: center;
      margin-bottom: 24rpx;

      .highlight-box {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 4rpx;
        .box-lbl { font-size: 20rpx; color: #56616F; font-weight: 600; }
        .box-val-row {
          display: flex;
          align-items: baseline;
          .box-num {
            font-size: 40rpx;
            font-weight: 900;
            color: #1B2129;
            font-variant-numeric: tabular-nums;
          }
          .box-unit { font-size: 22rpx; font-weight: 700; margin-left: 4rpx; color: #56616F; }
          &.text-orange .box-num { color: #C2620A; }
          &.text-green .box-num { color: #0A7C3D; }
          &.text-finished .box-num { color: #2148E0; font-weight: 800; font-size: 26rpx; }
          .text-sm { font-size: 28rpx; }
          .text-gray { color: #56616F; }
        }
      }
      .highlight-divider { width: 3rpx; height: 48rpx; background: #DDE3EA; }
    }

    .process-flow-track {
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 18rpx;

      .track-header { 
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 12rpx; 
      }
      .track-title { font-size: 22rpx; font-weight: 700; color: #56616F; }
      .track-actions {
        display: flex;
        align-items: center;
        gap: 16rpx;
      }
      .btn-select-all {
        font-size: 20rpx;
        font-weight: 800;
        padding: 4rpx 16rpx;
        border-radius: 999rpx;
        background: #FFFFFF;
        border: 2rpx solid #2148E0;
        color: #2148E0;
        cursor: pointer;
        transition: all 0.15s;

        &.is-active {
          background: #2148E0;
          color: #FFFFFF;
        }
      }
      .track-filter-hint { font-size: 20rpx; color: #2148E0; font-weight: 700; cursor: pointer; }

      .step-chips-wrap {
        display: flex;
        flex-wrap: wrap;
        gap: 12rpx;

        .step-chip {
          background: #FFFFFF;
          border: 3rpx solid #DDE3EA;
          padding: 8rpx 16rpx;
          border-radius: 12rpx;
          display: flex;
          align-items: center;
          gap: 6rpx;
          cursor: pointer;
          transition: all 0.15s;

          &.active {
            background: #2148E0;
            border-color: #2148E0;
            .step-chip-name { color: #FFFFFF; font-weight: 800; }
          }
          &.done {
            background: #DDE3EA;
            border-color: #DDE3EA;
            cursor: not-allowed;
            .step-chip-name { color: #56616F; }
          }
          &.locked {
            background: #FFFFFF;
            border-color: #DDE3EA;
            cursor: not-allowed;
            .step-chip-name { color: #56616F; }
          }

          .step-chip-name { font-size: 22rpx; color: #1B2129; }
          .step-chip-status { 
            font-size: 18rpx; 
            padding: 2rpx 6rpx; 
            border-radius: 4rpx; 

            &.done { background: #0A7C3D; color: #FFFFFF; }
            &.ready { background: #2148E0; color: #FFFFFF; }
            &.locked { background: #56616F; color: #FFFFFF; }
          }
        }
      }
    }
  }

  .ticket-sawtooth-bottom {
    display: flex;
    background: #FFFFFF;
    height: 12rpx;
    overflow: hidden;

    .tooth {
      flex: 1;
      height: 12rpx;
      position: relative;
      &::after {
        content: '';
        position: absolute;
        bottom: 0;
        left: 0;
        width: 100%;
        height: 12rpx;
        background: #EEF1F5;
        clip-path: polygon(50% 0%, 0% 100%, 100% 100%);
      }
    }
  }
}

.bottom-floating-deck {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 20rpx 28rpx;
  background: #FFFFFF;
  border-top: 3rpx solid #DDE3EA;
  display: flex;
  justify-content: center;

  .heavy-duty-btn {
    width: 100%;
    max-width: 520px;
    height: 100rpx;
    border-radius: 12rpx;
    border: none;
    transition: all 0.2s ease;

    &.ready {
      background: #2148E0;
      cursor: pointer;

      &:active { transform: scale(0.98); }
    }

    &.disabled {
      background: #DDE3EA !important;
      border: 3rpx solid #DDE3EA !important;
      cursor: not-allowed;

      .disabled-plate {
        .btn-main-action { color: #56616F !important; }
        .btn-reward-tip { color: #56616F !important; }
      }
    }

    &.finished {
      background: #0A7C3D !important;
      cursor: not-allowed;

      .finished-plate {
        .finished-txt { color: #FFFFFF !important; font-size: 28rpx; }
        .finished-tip { color: #FFFFFF !important; font-size: 20rpx; }
      }

      .btn-main-action { color: #FFFFFF !important; }
      .btn-reward-tip { color: #FFFFFF !important; }
    }

    .btn-front-plate {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;

      .btn-main-action { font-size: 30rpx; font-weight: 800; color: #FFFFFF; }
      .btn-reward-tip { font-size: 20rpx; color: #FFFFFF; margin-top: 2rpx; }
    }
  }
}

/* 代报工横幅 */
.proxy-banner {
  display: flex;
  align-items: center;
  gap: 12rpx;
  background: #FFFFFF;
  border: 3rpx solid #C2620A;
  border-radius: 12rpx;
  padding: 12rpx 18rpx;

  .proxy-badge {
    font-size: 20rpx;
    font-weight: 700;
    color: #FFFFFF;
    background: #C2620A;
    padding: 2rpx 12rpx;
    border-radius: 12rpx;
  }

  .proxy-text { font-size: 22rpx; color: #1B2129; }
}
</style>
