<template>
  <view class="qc-inspection-desk">
    <view class="app-viewport">
      <!-- 1. 顶部专业质检台标头 -->
      <view class="desk-nav">
        <view class="nav-back-circle" @tap.stop="navigateBack">
          <text class="back-arrow">‹</text>
        </view>
        <view class="nav-center">
          <text class="nav-title">车间质检工作台 · 质检报工</text>
          <text class="nav-sub">{{ inspectorDisplayInfo }}</text>
        </view>
        <view class="stage-status-badge">
          <text class="stage-txt">{{ currentStageConfig.stepName }}</text>
        </view>
      </view>

      <!-- 代报工模式横幅（组长/主管代录） -->
      <view class="proxy-banner" v-if="proxyName">
        <text class="proxy-badge">代报工</text>
        <text class="proxy-text">组长/主管代录 · 本单质检记账到【{{ proxyName }}】名下</text>
      </view>

      <!-- 2. 扫码录入与工段门禁控制舱（视觉轻量化降噪） -->
      <view class="qc-control-deck">
        <!-- 扫码寻单行 -->
        <view class="scan-input-plate">
          <text class="scan-lead-icon">🔍</text>
          <input
            class="scan-field"
            v-model="barcode"
            placeholder="扫描枪扫菲票二维码 / 输入扎单号..."
            @confirm="onScanConfirm"
          />
          <view v-if="barcode" class="btn-clean" @tap="clearScan">×</view>
          <button class="action-scan-btn" @tap="onScanConfirm">识别带入</button>
          <button class="cam-btn" @tap="triggerCam">📷</button>
        </view>

        <!-- 极简工段门禁与模式切换 -->
        <view class="control-sub-bar">
          <!-- 质检模式切换：拍照快检(AI) vs 标准检验 -->
          <view class="mode-seg-bar">
            <view
              class="mode-seg-item"
              :class="{ active: qcMode === 'AI_PHOTO' }"
              @tap="switchQcMode('AI_PHOTO')"
            >
              <text class="mode-txt">📷 拍照快检 (AI)</text>
            </view>
            <view
              class="mode-seg-item"
              :class="{ active: qcMode === 'STANDARD' }"
              @tap="switchQcMode('STANDARD')"
            >
              <text class="mode-txt">📋 标准检验</text>
            </view>
          </view>

          <!-- 工段门禁分段器 (依据后台工段体系) -->
          <view class="stage-seg-bar">
            <view 
              v-for="st in stageOptions" 
              :key="st.code"
              class="stage-seg-item"
              :class="{ active: currentStage === st.code }"
              @tap="switchStage(st.code)"
            >
              <text class="seg-title">{{ st.name }}</text>
              <text class="seg-badge">{{ st.sub }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 3. 主体工作区（自适应宽体大屏与手机端） -->
      <view class="qc-main-scroll">
        <!-- 待机态 -->
        <view v-if="!qcBatch" class="qc-empty-desk">
          <view class="shield-graphic">
            <text class="shield-emoji">🛡️</text>
            <view class="pulse-ring"></view>
          </view>
          <text class="desk-empty-title">质检报工台就绪 · 请扫码扎单</text>
          <text class="desk-empty-sub">支持扫码识别扎单生产订单，依据当前质检工段自动带出质检标准项</text>
        </view>

        <!-- 确权检验任务区：宽屏大屏下左侧为扎单上下文，右侧为标准明细与判定 -->
        <view v-else class="qc-task-container">
          
          <!-- 左侧/卡片 1: 待检扎单与生产上下文概览（340px 固定列，杜绝大屏压扁） -->
          <view class="qc-summary-card">
            <!-- 头部款式与扎号 -->
            <view class="summary-card-head">
              <view class="style-main-info">
                <text class="style-icon">👕</text>
                <view class="style-title-wrap">
                  <text class="prod-name-txt">{{ qcBatch.productName }}</text>
                  <text class="prod-num-txt">{{ qcBatch.productNumber }}</text>
                </view>
              </view>
              <text class="bundle-mono-pill">{{ qcBatch.bundleNo }}</text>
            </view>

            <!-- 规格芯片行：清晰整洁，杜绝大段无用文本 -->
            <view class="spec-chips-row">
              <text class="spec-chip color">{{ qcBatch.colorName || '—' }}</text>
              <text class="spec-chip size">{{ qcBatch.sizeCode || '—' }}</text>
              <text class="spec-chip bed">第{{ qcBatch.bedNo || '—' }}床</text>
              <text class="spec-chip order">{{ qcBatch.cutPlanNo || '—' }}</text>
            </view>

            <!-- 质检方案与质控节点胶囊 -->
            <view class="plan-info-box">
              <view class="plan-row">
                <text class="pi-lbl">质检方案:</text>
                <text class="pi-val">{{ currentStageConfig.planName }}</text>
              </view>
              <view class="plan-row">
                <text class="pi-lbl">质控节点:</text>
                <text class="pi-val">{{ currentStageConfig.stepName }}</text>
              </view>
            </view>

            <!-- 抽样核定数据条 -->
            <view class="sample-rule-plate">
              <view class="srp-col">
                <text class="srp-lbl">本扎报检量</text>
                <view class="srp-val">
                  <text class="val-num">{{ qcBatch.totalBatchQty || qcBatch.qty || 0 }}</text>
                  <text class="val-unit">件</text>
                </view>
              </view>

              <view class="srp-divider"></view>

              <view class="srp-col active">
                <text class="srp-lbl highlight">实际抽检数</text>
                <view class="sample-stepper">
                  <button class="step-btn" @tap="adjustSample(-1)">-</button>
                  <input class="step-input" type="number" v-model.number="sampleQty" />
                  <button class="step-btn" @tap="adjustSample(1)">+</button>
                  <text class="val-unit">件</text>
                </view>
                <text class="srp-hint">方案推荐: {{ suggestedSampleQty }} 件</text>
              </view>
            </view>
          </view>

          <!-- 右侧栏：AI 拍照快检 vs 标准明细判定 -->
          <view class="qc-right-column">

            <!-- 模式 1: AI 拍照快检（一拍即完成，极简零负担） -->
            <view v-if="qcMode === 'AI_PHOTO'" class="ai-photo-qc-card">
              <view class="ai-card-badge">AI 视觉快检模式</view>
              <view class="ai-card-icon-wrap">
                <text class="ai-card-icon">📷</text>
              </view>
              <text class="ai-card-title">拍照上传 · 批量提交质检</text>
              <text class="ai-card-desc">
                已锁定扎包【{{ qcBatch.bundleNo }}】· {{ qcBatch.productName }}（{{ qcBatch.totalBatchQty || qcBatch.qty || 0 }}件）。
                可连续拍照或从相册批量选图（最多 9 张），确认后统一提交，后台 AI 自动识图分析并归档台账。
              </text>

              <!-- 已上传照片暂存预览区 -->
              <view v-if="aiPhotoUrls.length > 0" class="ai-photo-preview-wrap">
                <view class="ai-preview-head">
                  <text class="aph-title">已选现场照片 ({{ aiPhotoUrls.length }}/9)</text>
                  <text class="aph-clear" @tap="aiPhotoUrls = []">清空重选</text>
                </view>
                <view class="ai-preview-grid">
                  <view v-for="(url, idx) in aiPhotoUrls" :key="url + idx" class="ai-preview-item">
                    <image class="ai-preview-img" :src="url" mode="aspectFill" @tap="previewAiPhoto(idx)" />
                    <view class="ai-preview-del" @tap.stop="removeAiPhoto(idx)">×</view>
                  </view>
                  <view v-if="aiPhotoUrls.length < 9" class="ai-preview-add" @tap="chooseAiPhotos">
                    <text class="apa-plus">+</text>
                    <text class="apa-text">继续添加</text>
                  </view>
                </view>
              </view>

              <button
                v-if="aiPhotoUrls.length === 0"
                class="ai-big-upload-btn"
                :loading="isAiSubmitting"
                :disabled="isAiSubmitting"
                @tap="chooseAiPhotos"
              >
                <text class="ai-btn-icon">📸</text>
                <text class="ai-btn-text">拍照 / 选图（最多 9 张）</text>
              </button>

              <button
                v-else
                class="ai-big-upload-btn ai-confirm-btn"
                :loading="isAiSubmitting"
                :disabled="isAiSubmitting"
                @tap="confirmSubmitAiPhotos"
              >
                <text class="ai-btn-icon">✓</text>
                <text class="ai-btn-text">{{ isAiSubmitting ? '正在提交并归档...' : `确认提交质检（已选 ${aiPhotoUrls.length} 张）` }}</text>
              </button>

              <text class="ai-card-footnote">支持手机连拍追加或相册批量多选（最多 9 张），无需填写任何表单</text>

              <!-- 最近提交快检流水 -->
              <view v-if="recentAiList.length > 0" class="recent-ai-stream">
                <view class="stream-head">
                  <text class="sh-title">本次会话快检记录 ({{ recentAiList.length }})</text>
                  <text class="sh-sub" @tap="goQcProgress">查看全部进度 ›</text>
                </view>
                <view
                  v-for="item in recentAiList"
                  :key="item.recordNo || item.bundleNo"
                  class="stream-row"
                  @tap="goQcProgress"
                >
                  <view class="sr-left">
                    <text class="sr-bundle">{{ item.bundleNo }}</text>
                    <text class="sr-time">{{ item.time }}</text>
                  </view>
                  <text class="sr-tag">查看进度 ›</text>
                </view>
              </view>
            </view>

            <!-- 模式 2: 标准检验明细与判定 -->
            <template v-else>
            <!-- 卡片 2: 质检标准执行明细项（极致清爽：行内不展开，专注极速判定） -->
            <view class="qc-items-card">
              <view class="items-card-header">
                <view class="ich-left">
                  <text class="ich-title">质检标准执行明细 ({{ currentRows.length }}项)</text>
                  <text class="ich-sub">依据【{{ currentStageConfig.stageName }}】标准方案</text>
                </view>
                <button class="all-pass-btn" @tap="markAllPass">
                  <text class="ap-icon">✓</text>
                  <text class="ap-txt">一键全部合格</text>
                </button>
              </view>

              <!-- 质检行列表：整洁清爽，行内无杂乱输入框 -->
              <view class="qc-standard-rows">
                <view 
                  v-for="row in currentRows" 
                  :key="row.code"
                  class="qc-item-row"
                  :class="{ 'has-defect': row.hasDefect }"
                >
                  <view class="item-main-flex">
                    <!-- 左侧：序号与信息 -->
                    <view class="item-left-info">
                      <view class="item-lead-line">
                        <text class="item-idx">{{ row.index }}</text>
                        <text class="item-name">{{ row.name }}</text>
                        <text class="grade-tag" :class="row.grade.toLowerCase()">{{ row.tag }}</text>
                        <text class="ac-standard-pill">{{ row.acText }}</text>
                      </view>
                      <text class="item-desc-text">{{ row.desc }}</text>

                      <!-- 如果已登记不良：展示精简的不良快照徽标，点击打开弹窗修改 -->
                      <view 
                        v-if="row.hasDefect" 
                        class="defect-summary-pill"
                        @tap="openDefectModal(row)"
                      >
                        <text class="dsp-dot">🔴</text>
                        <text class="dsp-txt">不良 {{ row.defectQty || 1 }} 件: {{ row.defectReason || '未说明详细原因' }}</text>
                        <text class="dsp-photo-count" v-if="row.photoUrls && row.photoUrls.length > 0">
                          📷 {{ row.photoUrls.length }}张
                        </text>
                        <text class="dsp-edit-link">修改 ›</text>
                      </view>
                    </view>

                    <!-- 右侧：两态开关（合格 / 发现不良） -->
                    <view class="item-actions-zone">
                      <view class="segmented-control">
                        <view 
                          class="seg-btn pass" 
                          :class="{ active: !row.hasDefect }"
                          @tap="setItemPass(row)"
                        >
                          <text class="seg-icon">✓</text>
                          <text class="seg-txt">合格</text>
                        </view>
                        <view 
                          class="seg-btn defect" 
                          :class="{ active: row.hasDefect }"
                          @tap="openDefectModal(row)"
                        >
                          <text class="seg-icon">✕</text>
                          <text class="seg-txt">不良</text>
                        </view>
                      </view>
                    </view>
                  </view>
                </view>
              </view>
            </view>

            <!-- 卡片 3: 底部实时判定看板与最终流转提交 -->
            <view class="qc-decision-board">
              <!-- 缺陷统计指示行 -->
              <view class="stat-metrics-row">
                <view class="metric-tags">
                  <text class="metric-chip">致命 <b class="crit-num">{{ statCrit }}</b></text>
                  <text class="metric-chip">严重 <b class="maj-num">{{ statMaj }}</b></text>
                  <text class="metric-chip">轻微 <b class="min-num">{{ statMin }}</b></text>
                  <text class="metric-chip total">合计不良 <b>{{ statTotal }}</b> 件</text>
                  <text class="metric-chip rate">不良率: <b>{{ statRate }}%</b></text>
                </view>
                <view class="sys-suggestion-chip" :class="sysSuggestedResult.toLowerCase()">
                  <text class="dot-indicator"></text>
                  <text class="sug-txt">{{ sysSuggestedText }}</text>
                </view>
              </view>

              <!-- 最终结论三选一 + 提交按键 -->
              <view class="decision-submit-row">
                <view class="conclusion-radio-group">
                  <text class="cg-label">最终结论:</text>
                  <view class="radio-capsules">
                    <view 
                      class="radio-cap pass" 
                      :class="{ active: finalResult === 'PASS' }"
                      @tap="finalResult = 'PASS'"
                    >
                      合格放行
                    </view>
                    <view 
                      class="radio-cap rework" 
                      :class="{ active: finalResult === 'REWORK' }"
                      @tap="finalResult = 'REWORK'"
                    >
                      返修返工
                    </view>
                    <view 
                      class="radio-cap scrap" 
                      :class="{ active: finalResult === 'SCRAP' }"
                      @tap="finalResult = 'SCRAP'"
                    >
                      报废
                    </view>
                  </view>
                </view>

                <button 
                  class="commit-qc-btn" 
                  :class="finalResult.toLowerCase()"
                  :loading="isSubmitting"
                  @tap="handleSubmitQc"
                >
                  <text class="commit-btn-txt">{{ commitButtonText }}</text>
                </button>
              </view>
            </view>
            </template>

          </view>
        </view>
      </view>

      <!-- ======================================================== -->
      <!-- 4. 独立专属页面弹窗：登记不良缺陷明细 (对齐后端原型) -->
      <!-- ======================================================== -->
      <view class="modal-mask" v-if="showDefectModal" @tap.self="closeDefectModal">
        <view class="defect-modal-window">
          <!-- 弹窗顶栏 -->
          <view class="dm-header">
            <view class="dm-title-wrap">
              <text class="dm-icon">⚠️</text>
              <text class="dm-title">登记不良缺陷明细 · {{ editingRow ? editingRow.name : '' }}</text>
            </view>
            <view class="dm-close-x" @tap="closeDefectModal">✕</view>
          </view>

          <!-- 弹窗表单主体 -->
          <view class="dm-body" v-if="editingRow">
            <!-- 不良数量步进器 -->
            <view class="dm-form-group">
              <view class="dm-label-row">
                <text class="req-star">*</text>
                <text class="dm-label">不良品数量 (件):</text>
                <text class="dm-label-sub">不超过本扎抽检量 ({{ sampleQty }}件)</text>
              </view>
              <view class="dm-stepper">
                <button class="dms-btn" @tap="adjustModalQty(-1)">-</button>
                <input class="dms-input" type="number" v-model.number="modalDefectQty" />
                <button class="dms-btn" @tap="adjustModalQty(1)">+</button>
                <text class="dms-unit">件</text>
              </view>
            </view>

            <!-- 快捷原因点选标签池（依据当前工段自动适配高频缺陷） -->
            <view class="dm-form-group">
              <view class="dm-label-row">
                <text class="req-star">*</text>
                <text class="dm-label">不良原因 / 缺陷现象 (点选快速填入):</text>
              </view>
              <view class="dm-tag-pool">
                <view 
                  v-for="(tag, tIdx) in currentReasonTags" 
                  :key="tIdx"
                  class="dm-tag-pill"
                  @tap="appendReasonTag(tag)"
                >
                  <text class="plus-icon">+</text>
                  <text class="tag-txt">{{ tag }}</text>
                </view>
              </view>
              <textarea
                class="dm-textarea"
                v-model="modalDefectReason"
                placeholder="请输入详细不良现象描述，如：第3层与第5层对位刀口相差3mm / 领口左右不对称高差4mm..."
              />
            </view>

            <!-- 现场照片 / 凭证上传 (真实后端 OSS 接口) -->
            <view class="dm-form-group">
              <view class="dm-label-row">
                <text class="dm-label">现场照片 / 凭证 (选填，最多3张):</text>
                <text class="dm-label-sub">调用后台OSS接口存储</text>
              </view>
              <view class="dm-photo-wall">
                <!-- 上传触发块 -->
                <view 
                  v-if="modalPhotoUrls.length < 3" 
                  class="dm-upload-box" 
                  @tap="chooseAndUploadModalPhoto"
                >
                  <text class="dm-cam-icon">📷</text>
                  <text class="dm-upload-tip">点击拍摄/上传</text>
                  <text class="dm-upload-count">({{ modalPhotoUrls.length }}/3)</text>
                </view>

                <!-- 已上传照片预览小卡片 -->
                <view 
                  v-for="(photoUrl, pIdx) in modalPhotoUrls" 
                  :key="pIdx"
                  class="dm-photo-thumb"
                >
                  <image 
                    class="photo-img" 
                    :src="formatImageUrl(photoUrl)" 
                    mode="aspectFill"
                    @tap="previewModalPhoto(pIdx)"
                  />
                  <view class="photo-del-badge" @tap.stop="removeModalPhoto(pIdx)">✕</view>
                </view>
              </view>
            </view>
          </view>

          <!-- 弹窗底栏动作 -->
          <view class="dm-footer">
            <button class="dm-btn cancel" @tap="closeDefectModal">取消</button>
            <button class="dm-btn confirm" @tap="confirmDefectModal">确认登记不良</button>
          </view>
        </view>
      </view>

    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { qcApi, sewApi, fileApi } from '../../api/index.js'
import { config } from '../../config/index.js'
import { appStorage } from '../../utils/storage.js'

// 检验人员响应式状态
const inspectorName = ref('')
const inspectorUsername = ref('')
const inspectorTeamName = ref('')
const inspectorRole = ref('')

function syncInspectorInfo() {
  const profile = appStorage.get('user_profile', null)
  const u = profile?.username || appStorage.get('username') || ''
  const n = profile?.realName || profile?.name || appStorage.get('real_name') || u || '质检员'
  inspectorUsername.value = u
  inspectorName.value = n
  inspectorTeamName.value = profile?.teamName || ''
  inspectorRole.value = profile?.mobileView || appStorage.get('active_role') || ''
}

// 模块初始化同步
syncInspectorInfo()

// 代报工上下文（组长/主管代录：质检记账到指定员工名下）
const proxyId = ref('')
const proxyName = ref('')
onLoad((options) => {
  if (options && options.proxyId) {
    proxyId.value = String(options.proxyId)
    proxyName.value = decodeURIComponent(options.proxyName || '')
  }
})

onShow(() => {
  syncInspectorInfo()
})

const inspectorDisplayInfo = computed(() => {
  const u = inspectorUsername.value || 'admin'
  const n = inspectorName.value || '质检员'
  const team = inspectorTeamName.value ? ` · ${inspectorTeamName.value}` : ''
  const r = inspectorRole.value
  const profile = appStorage.get('user_profile', null)
  if (r === 'ADMIN' || u === 'admin' || profile?.admin) {
    return `企业质检台 · ${n} (${u})`
  }
  return `检验工位 · ${n} (${u})${team}`
})

// 扫码输入（默认纯净待机态，绝不预填伪数据）
const barcode = ref('')
const qcBatch = ref(null)
const isSubmitting = ref(false)
const isAiSubmitting = ref(false)
const aiPhotoUrls = ref([])
const recentAiList = ref([])

// 质检模式切换（记住本地选择，默认进入极简「拍照快检」）
const qcMode = ref(appStorage.get('qc_inspect_mode', 'AI_PHOTO') || 'AI_PHOTO')
function switchQcMode(mode) {
  qcMode.value = mode
  appStorage.set('qc_inspect_mode', mode)
  uni.showToast({
    title: mode === 'AI_PHOTO' ? '已切换至【AI 拍照快检】模式' : '已切换至【标准质检】模式',
    icon: 'none',
    duration: 1500
  })
}

// 检验工段选项（值域与后端 md_process_category.category_code 及 md_qc_plan.inspect_stage 完全对齐）
const stageOptions = [
  { code: 'CUT', name: '裁剪工段', sub: '裁片完工尾检' },
  { code: 'SEW', name: '缝制工段', sub: '流水线下线中检' },
  { code: 'PACK', name: '后道包装', sub: '成品整烫包装总检' }
]

// 当前所选工段（默认后道包装终检）
const currentStage = ref('PACK')
const sampleQty = ref(5)
const finalResult = ref('PASS')

// 【对齐后端原型与数据库的工段标准方案库】
const stageItemsMap = {
  CUT: {
    stageCode: 'CUT',
    stageName: '裁剪工段 (裁片完工尾检)',
    stepName: '自动裁床裁片检验',
    planName: '裁片面料通用抽检方案',
    ruleDesc: '固定比例 (10%)',
    rate: 0.10,
    quickReasons: ['刀口不齐/层差>2mm', '裁片抽纱/疵点', '同扎明显色差', '裁片关键部位尺寸超差', '污渍/油污'],
    items: [
      { index: '01', name: '裁片刀口与层差', tag: '严重缺陷项', grade: 'MAJOR', code: 'CUT_EDGE', acText: '允收 Ac ≤ 1 件', desc: '上下层裁片层差不超过2mm，对位刀口清晰对齐吻合', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '02', name: '裁片抽纱/破损/疵点', tag: '严重缺陷项', grade: 'MAJOR', code: 'CUT_FLAW', acText: '允收 Ac ≤ 1 件', desc: '裁片表面无断纱、跳纱、破洞与明显织疵', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '03', name: '同批/同扎色差与顺向', tag: '严重缺陷项', grade: 'MAJOR', code: 'CUT_COLOR', acText: '允收 Ac ≤ 1 件', desc: '同件裁片倒顺毛一致，条格对齐，同扎裁片无阴阳色差', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '04', name: '裁片关键部位尺寸', tag: '严重缺陷项', grade: 'MAJOR', code: 'CUT_SIZE', acText: '允收 Ac ≤ 1 件', desc: '裁片衣长、胸围、领圈与样板吻合，公差 ≤ 1.5mm', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] }
    ]
  },
  SEW: {
    stageCode: 'SEW',
    stageName: '缝制工段 (流水线下线中检)',
    stepName: '车缝半成品流水线中检',
    planName: '缝制工段综合质检方案',
    ruleDesc: '固定比例 (10%)',
    rate: 0.10,
    quickReasons: ['跳针/断线/浮线', '左右对称/领口门襟偏斜', '止口不匀与走线歪斜', '安全隐患/断针', '污渍/油污'],
    items: [
      { index: '01', name: '安全隐患 (断针/尖锐异物)', tag: '致命缺陷项', grade: 'CRITICAL', code: 'SEW_NEEDLE', acText: '允收 Ac ≤ 0 件', desc: '成衣与夹层无遗留断针、大头针、拉链尖刺等安全隐患', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '02', name: '止口与明线针距', tag: '严重缺陷项', grade: 'MAJOR', code: 'SEW_STITCH', acText: '允收 Ac ≤ 1 件', desc: '明线顺直无跳针、断线、浮线，针距符合 11-12针/3cm', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '03', name: '领口与袖口对称度', tag: '严重缺陷项', grade: 'MAJOR', code: 'SEW_COLLAR', acText: '允收 Ac ≤ 1 件', desc: '左右领尖对称、袖口高低差 ≤ 3mm，无扭曲起皱', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '04', name: '线头与辅料清洁度', tag: '轻微缺陷项', grade: 'MINOR', code: 'SEW_THREAD', acText: '允收 Ac ≤ 3 件', desc: '表面及内里线头修剪干净 (≤ 5mm)，无粉印与油污', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] }
    ]
  },
  PACK: {
    stageCode: 'PACK',
    stageName: '后道包装 (成品整烫包装总检)',
    stepName: '成品包装整烫总检',
    planName: '成品终检AQL标准方案',
    ruleDesc: '加严比例 (20%)',
    rate: 0.20,
    quickReasons: ['整烫极光/死褶', '主唛/洗水唛错漏', '成衣尺寸超差', '外包装破损/少件', '表面油污'],
    items: [
      { index: '01', name: '成衣整烫外观与平服度', tag: '严重缺陷项', grade: 'MAJOR', code: 'PACK_IRON', acText: '允收 Ac ≤ 1 件', desc: '整烫平整无极光、死褶、波浪纹与明显水渍', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '02', name: '主唛/洗水唛/吊牌准确性', tag: '严重缺陷项', grade: 'MAJOR', code: 'PACK_LABEL', acText: '允收 Ac ≤ 0 件', desc: '款号、尺码、产地标与货号吊牌完全对齐', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] },
      { index: '03', name: '成品规格关键尺寸核对', tag: '严重缺陷项', grade: 'MAJOR', code: 'PACK_SIZE', acText: '允收 Ac ≤ 1 件', desc: '衣长、胸围、肩宽实测符合大货规格允差', hasDefect: false, defectQty: 1, defectReason: '', photoUrls: [] }
    ]
  }
}

// 当前工段配置与执行明细行
const currentStageConfig = computed(() => stageItemsMap[currentStage.value] || stageItemsMap.SEW)
const currentRows = ref(JSON.parse(JSON.stringify(stageItemsMap.SEW.items)))
const currentReasonTags = computed(() => currentStageConfig.value.quickReasons || [])

// 建议抽样数量推算
const suggestedSampleQty = computed(() => {
  const total = qcBatch.value?.totalBatchQty || qcBatch.value?.qty || 0
  return Math.ceil(total * currentStageConfig.value.rate)
})

// ==================== 专属不良登记弹窗状态管理 ====================
const showDefectModal = ref(false)
const editingRow = ref(null)
const modalDefectQty = ref(1)
const modalDefectReason = ref('')
const modalPhotoUrls = ref([])

// 打开不良登记弹窗
function openDefectModal(row) {
  editingRow.value = row
  modalDefectQty.value = row.defectQty && row.defectQty > 0 ? row.defectQty : 1
  modalDefectReason.value = row.defectReason || ''
  modalPhotoUrls.value = row.photoUrls ? [...row.photoUrls] : []
  showDefectModal.value = true
}

// 关闭弹窗
function closeDefectModal() {
  showDefectModal.value = false
  editingRow.value = null
}

// 弹窗不良数量调整
function adjustModalQty(delta) {
  let next = modalDefectQty.value + delta
  if (next < 1) next = 1
  if (next > sampleQty.value) next = sampleQty.value
  modalDefectQty.value = next
}

// 点选快捷原因标签追加
function appendReasonTag(tag) {
  if (!modalDefectReason.value) {
    modalDefectReason.value = tag
  } else if (!modalDefectReason.value.includes(tag)) {
    modalDefectReason.value += `；${tag}`
  }
}

// 弹窗照片上传（高兼容 H5 原生 Input + 小程序 uni.chooseImage）
function chooseAndUploadModalPhoto() {
  if (modalPhotoUrls.value.length >= 3) {
    uni.showToast({ title: '单项最多上传 3 张照片凭证', icon: 'none' })
    return
  }

  // #ifdef H5
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.multiple = true
  input.style.display = 'none'
  document.body.appendChild(input)

  input.onchange = async (e) => {
    const files = e.target.files
    if (!files || files.length === 0) {
      document.body.removeChild(input)
      return
    }

    uni.showLoading({ title: '上传质检凭证...' })
    for (let i = 0; i < files.length && modalPhotoUrls.value.length < 3; i++) {
      const file = files[i]
      try {
        const formData = new FormData()
        formData.append('file', file)
        const token = appStorage.get('token')
        const tenantId = appStorage.get('tenant_id', config.defaultTenantId)
        const headers = { 'tenant-id': String(tenantId) }
        if (token) headers['Authorization'] = `Bearer ${token}`

        const uploadUrl = `${config.baseUrl}/file/upload?category=qc`
        const response = await fetch(uploadUrl, {
          method: 'POST',
          headers,
          body: formData
        })
        const resData = await response.json()
        if (resData && (resData.code === 200 || resData.code === 0 || resData.success)) {
          const url = resData.data?.fileUrl || resData.data
          modalPhotoUrls.value.push(url)
        } else {
          modalPhotoUrls.value.push(URL.createObjectURL(file))
        }
      } catch (err) {
        modalPhotoUrls.value.push(URL.createObjectURL(file))
      }
    }
    document.body.removeChild(input)
    uni.hideLoading()
    uni.showToast({ title: '已添加照片凭证', icon: 'success' })
  }

  input.click()
  // #endif

  // #ifndef H5
  uni.chooseImage({
    count: 3 - modalPhotoUrls.value.length,
    sizeType: ['compressed'],
    sourceType: ['camera', 'album'],
    success: async (res) => {
      uni.showLoading({ title: '上传质检凭证...' })
      for (const tempPath of res.tempFilePaths) {
        try {
          const uploadRes = await fileApi.upload(tempPath, 'qc')
          if (uploadRes && uploadRes.fileUrl) {
            modalPhotoUrls.value.push(uploadRes.fileUrl)
          } else {
            modalPhotoUrls.value.push(tempPath)
          }
        } catch (e) {
          modalPhotoUrls.value.push(tempPath)
        }
      }
      uni.hideLoading()
      uni.showToast({ title: '已添加照片凭证', icon: 'success' })
    }
  })
  // #endif
}

function removeModalPhoto(index) {
  modalPhotoUrls.value.splice(index, 1)
}

function previewModalPhoto(index) {
  uni.previewImage({
    urls: modalPhotoUrls.value.map(u => formatImageUrl(u)),
    current: index
  })
}

// 确认登记不良
function confirmDefectModal() {
  if (!editingRow.value) return
  editingRow.value.hasDefect = true
  editingRow.value.defectQty = modalDefectQty.value
  editingRow.value.defectReason = modalDefectReason.value || '现场检验判定不合格'
  editingRow.value.photoUrls = [...modalPhotoUrls.value]

  syncFinalResult()
  closeDefectModal()
  uni.showToast({ title: '不良已登记', icon: 'none' })
}

// 标记单项合格
function setItemPass(row) {
  row.hasDefect = false
  row.defectQty = 0
  row.defectReason = ''
  row.photoUrls = []
  syncFinalResult()
}

// 一键全数合格
function markAllPass() {
  currentRows.value.forEach(row => {
    row.hasDefect = false
    row.defectQty = 0
    row.defectReason = ''
    row.photoUrls = []
  })
  finalResult.value = 'PASS'
  uni.showToast({ title: '已恢复全数合格', icon: 'success' })
}

// 缺陷统计指标
const statCrit = computed(() => {
  return currentRows.value
    .filter(r => r.hasDefect && r.grade === 'CRITICAL')
    .reduce((sum, r) => sum + (r.defectQty || 1), 0)
})

const statMaj = computed(() => {
  return currentRows.value
    .filter(r => r.hasDefect && r.grade === 'MAJOR')
    .reduce((sum, r) => sum + (r.defectQty || 1), 0)
})

const statMin = computed(() => {
  return currentRows.value
    .filter(r => r.hasDefect && r.grade === 'MINOR')
    .reduce((sum, r) => sum + (r.defectQty || 1), 0)
})

const statTotal = computed(() => statCrit.value + statMaj.value + statMin.value)

const statRate = computed(() => {
  const sQty = Number(sampleQty.value || 0)
  if (!sQty || sQty <= 0) return '0.00'
  return ((statTotal.value / sQty) * 100).toFixed(2)
})

// 系统建议判定
const sysSuggestedResult = computed(() => {
  if (statCrit.value > 0) return 'REWORK'
  if (statMaj.value > 1) return 'REWORK'
  if (statTotal.value > 1) return 'REWORK'
  return 'PASS'
})

const sysSuggestedText = computed(() => {
  if (statCrit.value > 0) return '致命缺陷一票否决 · 建议开具返修单'
  if (statMaj.value > 1) return '严重缺陷超上限 · 建议返修'
  if (statTotal.value > 1) return '不良件数超标 · 建议返修'
  return '所有项均在允收标准内 · 建议合格放行'
})

// 提交按钮文案
const commitButtonText = computed(() => {
  if (finalResult.value === 'PASS') return '确认放行 · 出具检验合格报告'
  if (finalResult.value === 'REWORK') return `确认开具返修单 (发现 ${statTotal.value} 件不良)`
  return '确认报废单'
})

onMounted(() => {
  syncInspectorInfo()
})

// 切换检验工段（联动后台方案）
async function switchStage(stageCode) {
  currentStage.value = stageCode
  const config = stageItemsMap[stageCode] || stageItemsMap.SEW
  
  // 尝试从后台接口拉取当前工段真实的质检方案与项
  try {
    const plans = await qcApi.getPlanOptions({ inspectStage: stageCode }).catch(() => null)
    if (plans && Array.isArray(plans) && plans.length > 0) {
      const topPlan = plans[0]
      const planDetail = await qcApi.getPlanDetail(topPlan.id).catch(() => null)
      if (planDetail && planDetail.items && planDetail.items.length > 0) {
        config.planName = planDetail.planName || config.planName
        // 动态映射后台 items
        config.items = planDetail.items.map((it, idx) => ({
          index: String(idx + 1).padStart(2, '0'),
          name: it.itemName,
          tag: it.grade === 'CRITICAL' ? '致命缺陷项' : it.grade === 'MAJOR' ? '严重缺陷项' : '轻微缺陷项',
          grade: it.grade || 'MAJOR',
          code: it.itemCode || `QC_${idx}`,
          acText: `允收 Ac ≤ ${it.acQty ?? 1} 件`,
          desc: it.standardDesc || it.checkMethod || '符合大货质检验收技术标准',
          hasDefect: false,
          defectQty: 1,
          defectReason: '',
          photoUrls: []
        }))
      }
    }
  } catch (err) {
    // 保持工业兜底方案
  }

  currentRows.value = JSON.parse(JSON.stringify(config.items))
  
  // 重新按方案比例推算抽检件数
  const total = qcBatch.value?.totalBatchQty || qcBatch.value?.qty || 0
  sampleQty.value = Math.ceil(total * config.rate)
  
  // 重置系统判定
  finalResult.value = 'PASS'

  uni.showToast({
    title: `已切换至【${config.stageName}】`,
    icon: 'none',
    duration: 1500
  })
}

// 抽样数量微调
function adjustSample(delta) {
  const max = qcBatch.value?.totalBatchQty || qcBatch.value?.qty || 0
  let next = sampleQty.value + delta
  if (next < 1) next = 1
  if (max > 0 && next > max) next = max
  sampleQty.value = next
}

function formatImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http') || url.startsWith('blob:') || url.startsWith('data:') || url.startsWith('wxfile:')) {
    return url
  }
  const origin = (typeof window !== 'undefined' && window.location && window.location.origin) ? window.location.origin : ''
  return `${origin}${url.startsWith('/') ? '' : '/'}${url}`
}

function syncFinalResult() {
  finalResult.value = sysSuggestedResult.value
}

// 扫码或输入确认
async function onScanConfirm() {
  const code = barcode.value.trim()
  if (!code) return

  uni.showLoading({ title: '识别生产扎单...' })
  try {
    const res = await qcApi.scanBundle(code).catch(() => null)
    uni.hideLoading()

    if (res && (res.found || res.bundleNo)) {
      qcBatch.value = res
    } else {
      const sewRes = await sewApi.scan(code).catch(() => null)
      if (!sewRes) {
        uni.showToast({ title: '未查到扎单数据，请核对条码', icon: 'none' })
        return
      }
      qcBatch.value = {
        bundleNo: code,
        cutPlanNo: sewRes.cutPlanNo || '—',
        bedNo: sewRes.bedNo || '—',
        productName: sewRes.productName || '—',
        productNumber: sewRes.productNumber || '—',
        colorName: sewRes.colorName || '—',
        sizeCode: sewRes.sizeCode || '—',
        totalBatchQty: Number(sewRes.qty || 0)
      }
    }

    sampleQty.value = suggestedSampleQty.value
    markAllPass()
    uni.vibrateShort({ success: () => {} })
  } catch (e) {
    uni.hideLoading()
    uni.showToast({ title: '未查到扎单数据', icon: 'none' })
  }
}

function clearScan() {
  barcode.value = ''
  qcBatch.value = null
  aiPhotoUrls.value = []
}

function fillQcBundle(code) {
  barcode.value = code
  onScanConfirm()
}

// AI 拍照快检：拍照/选图上传即完成质检（零表单负担）
async function submitAiPhotosToServer(uploadedUrls) {
  if (!qcBatch.value || !uploadedUrls || uploadedUrls.length === 0) return
  isAiSubmitting.value = true
  try {
    const payload = {
      bundleNo: qcBatch.value.bundleNo,
      inspectStage: currentStage.value,
      photoUrls: uploadedUrls
    }
    if (proxyId.value) {
      payload.inspectorId = Number(proxyId.value)
      payload.inspectorName = proxyName.value
    } else if (inspectorName.value) {
      payload.inspectorName = inspectorName.value
    }
    const resRecordNo = await qcApi.submitAiPhoto(payload)
    isAiSubmitting.value = false
    
    // 记入本地最近快检流水
    const now = new Date()
    const timeStr = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`
    recentAiList.value.unshift({
      recordNo: resRecordNo,
      bundleNo: qcBatch.value.bundleNo,
      time: timeStr
    })
    if (recentAiList.value.length > 5) recentAiList.value.pop()

    uni.vibrateShort({ success: () => {} })
    uni.showToast({
      title: '已提交，AI 识别中',
      icon: 'success',
      duration: 1800
    })
    setTimeout(() => {
      barcode.value = ''
      qcBatch.value = null
    }, 900)
  } catch (err) {
    isAiSubmitting.value = false
    uni.showToast({
      title: (err && (err.message || err.msg)) || '上传归档失败，请重试',
      icon: 'none',
      duration: 2500
    })
  }
}

function removeAiPhoto(idx) {
  aiPhotoUrls.value.splice(idx, 1)
}

function previewAiPhoto(idx) {
  uni.previewImage({
    current: idx,
    urls: aiPhotoUrls.value
  })
}

async function confirmSubmitAiPhotos() {
  if (!qcBatch.value || aiPhotoUrls.value.length === 0 || isAiSubmitting.value) return
  const urls = [...aiPhotoUrls.value]
  await submitAiPhotosToServer(urls)
  aiPhotoUrls.value = []
}

function chooseAiPhotos() {
  if (!qcBatch.value || isAiSubmitting.value) return
  const remain = 9 - aiPhotoUrls.value.length
  if (remain <= 0) {
    uni.showToast({ title: '最多上传 9 张现场照片', icon: 'none' })
    return
  }

  // #ifdef H5
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.multiple = true
  input.onchange = async (e) => {
    const files = Array.from(e.target.files || []).slice(0, remain)
    if (files.length === 0) return
    uni.showLoading({ title: `正在上传 ${files.length} 张照片...` })
    let successCount = 0
    for (const file of files) {
      try {
        const res = await fileApi.upload(file, 'qc')
        if (res && res.fileUrl && aiPhotoUrls.value.length < 9) {
          aiPhotoUrls.value.push(res.fileUrl)
          successCount++
        }
      } catch (err) {
        console.warn('[AI快检] 照片上传失败:', err)
      }
    }
    uni.hideLoading()
    if (successCount === 0) {
      uni.showToast({ title: '照片上传失败，请检查网络或登录状态后重试', icon: 'none' })
    }
  }
  input.click()
  // #endif

  // #ifndef H5
  uni.chooseImage({
    count: remain,
    sizeType: ['compressed'],
    sourceType: ['camera', 'album'],
    success: async (res) => {
      uni.showLoading({ title: `正在上传 ${res.tempFilePaths.length} 张照片...` })
      let successCount = 0
      for (const tempPath of res.tempFilePaths) {
        try {
          const uploadRes = await fileApi.upload(tempPath, 'qc')
          if (uploadRes && uploadRes.fileUrl && aiPhotoUrls.value.length < 9) {
            aiPhotoUrls.value.push(uploadRes.fileUrl)
            successCount++
          }
        } catch (e) {
          // 忽略单张失败
        }
      }
      uni.hideLoading()
      if (successCount === 0) {
        uni.showToast({ title: '照片上传失败，请重试', icon: 'none' })
      }
    }
  })
  // #endif
}

function triggerCam() {
  uni.scanCode({
    onlyFromCamera: false,
    scanType: ['qrCode', 'barCode'],
    success: (res) => {
      if (res.result) {
        barcode.value = res.result
        onScanConfirm()
      }
    }
  })
}

function goQcProgress() {
  uni.navigateTo({
    url: '/pages/work/qc-progress',
    fail: () => {
      uni.showToast({ title: '打开质检进度失败', icon: 'none' })
    }
  })
}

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
        if (typeof window !== 'undefined' && window.history && window.history.length > 1) {
          window.history.back()
        }
      }
    })
  }
}

// 提交质检报告与工段流转
async function handleSubmitQc() {
  if (!qcBatch.value) {
    uni.showToast({ title: '请先扫码录入扎单', icon: 'none' })
    return
  }

  if (finalResult.value === 'PASS' && statTotal.value > 0) {
    uni.showToast({
      title: '存在未合格的缺陷项，不可强制放行！',
      icon: 'none',
      duration: 2000
    })
    return
  }

  isSubmitting.value = true
  try {
    const details = currentRows.value
      .filter(r => r.hasDefect)
      .map(r => ({
        itemCode: r.code,
        itemName: r.name,
        grade: r.grade,
        defectQty: r.defectQty || 1,
        defectReason: r.defectReason || '现场检验判定不合格',
        photoUrls: r.photoUrls || []
      }))

    const payload = {
      bundleNo: qcBatch.value.bundleNo,
      taskNo: qcBatch.value.bundleNo,
      productStyleNo: qcBatch.value.productNumber,
      productName: qcBatch.value.productName,
      bedNo: qcBatch.value.bedNo,
      stepName: currentStageConfig.value.stepName,
      inspectType: currentStage.value,
      totalBatchQty: qcBatch.value.totalBatchQty || qcBatch.value.qty || 0,
      sampleQty: sampleQty.value,
      inspectorName: proxyName.value || inspectorName.value,
      inspectResult: finalResult.value === 'PASS' ? 'PASS' : 'FAIL',
      disposition: finalResult.value,
      remark: `【${currentStageConfig.value.stageName}】质检报工：合计不良 ${statTotal.value} 件`,
      details: details
    }

    await qcApi.submit(payload)

    isSubmitting.value = false
    uni.showToast({
      title: finalResult.value === 'PASS' ? '检验合格 · 已放行' : '返修单已开具',
      icon: 'success',
      duration: 1800
    })

    setTimeout(() => {
      qcBatch.value = null
      barcode.value = ''
    }, 1500)
  } catch (e) {
    isSubmitting.value = false
    uni.showToast({ title: (e && e.message) || '质检提交失败，请重试', icon: 'none', duration: 2500 })
  }
}
</script>

<style lang="scss" scoped>
.qc-inspection-desk {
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
  max-width: 1240px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
}

/* 1. 顶部专业质检台导航 */
.desk-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 28rpx 14rpx;
  background: #FFFFFF;
  border-bottom: 3rpx solid #DDE3EA;

  .nav-back-circle {
    width: 64rpx;
    height: 64rpx;
    border-radius: 50%;
    background: #FFFFFF;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 3rpx solid #DDE3EA;
    cursor: pointer;

    .back-arrow { color: #1B2129; font-size: 38rpx; margin-top: -4rpx; }
  }

  .nav-center {
    display: flex;
    flex-direction: column;
    align-items: center;

    .nav-title { font-size: 28rpx; font-weight: 800; color: #1B2129; }
    .nav-sub { font-size: 21rpx; color: #56616F; margin-top: 2rpx; }
  }

  .stage-status-badge {
    background: #2148E0;
    border: 3rpx solid #2148E0;
    padding: 6rpx 14rpx;
    border-radius: 999rpx;
    .stage-txt { font-size: 20rpx; color: #FFFFFF; font-weight: 800; }
  }
}

/* 2. 扫码录入与工段门禁控制舱 */
.qc-control-deck {
  padding: 14rpx 24rpx;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  background: #FFFFFF;
  border-bottom: 3rpx solid #DDE3EA;

  .scan-input-plate {
    background: #FFFFFF;
    border: 3rpx solid #2148E0;
    border-radius: 12rpx;
    padding: 8rpx 16rpx;
    display: flex;
    align-items: center;
    gap: 12rpx;

    .scan-lead-icon { font-size: 26rpx; }
    .scan-field { flex: 1; font-size: 24rpx; color: #1B2129; font-family: monospace; }
    .btn-clean { width: 34rpx; height: 34rpx; background: #DDE3EA; color: #1B2129; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 22rpx; cursor: pointer; }
    .action-scan-btn {
      background: #2148E0;
      color: #FFFFFF;
      border-radius: 12rpx;
      font-size: 21rpx;
      font-weight: 700;
      padding: 6rpx 16rpx;
      border: 3rpx solid #2148E0;
      white-space: nowrap;
    }
    .cam-btn { background: #FFFFFF; color: #1B2129; border-radius: 12rpx; font-size: 22rpx; padding: 6rpx 12rpx; border: 3rpx solid #DDE3EA; }
  }

  .control-sub-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: 10rpx;

    .stage-seg-bar {
      display: inline-flex;
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 4rpx;
      gap: 4rpx;

      .stage-seg-item {
        display: flex;
        align-items: center;
        gap: 6rpx;
        padding: 6rpx 14rpx;
        border-radius: 12rpx;
        border: 3rpx solid transparent;
        cursor: pointer;
        transition: all 0.15s;

        .seg-title { font-size: 21rpx; font-weight: 700; color: #56616F; }
        .seg-badge { font-size: 18rpx; color: #56616F; }

        &.active {
          background: #2148E0;
          border-color: #2148E0;

          .seg-title { color: #FFFFFF; }
          .seg-badge { color: #FFFFFF; }
        }
      }
    }

    .quick-qc-pills {
      display: flex;
      align-items: center;
      gap: 6rpx;

      .pill-tip { font-size: 19rpx; color: #56616F; }
      .quick-pill { font-size: 20rpx; background: #EEF1F5; color: #2148E0; padding: 2rpx 10rpx; border-radius: 12rpx; cursor: pointer; font-family: monospace; border: 3rpx solid #DDE3EA; }
    }
  }
}

/* 3. 主体工作区 */
.qc-main-scroll {
  flex: 1;
  background: #EEF1F5;
  padding: 20rpx;
  box-sizing: border-box;
}

.qc-empty-desk {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100rpx 20rpx;

  .shield-graphic {
    position: relative;
    width: 120rpx;
    height: 120rpx;
    display: flex;
    align-items: center;
    justify-content: center;

    .shield-emoji { font-size: 70rpx; z-index: 2; }
    .pulse-ring {
      position: absolute;
      width: 110rpx;
      height: 110rpx;
      border-radius: 50%;
      border: 3rpx solid #DDE3EA;
      animation: pulse 2s infinite;
    }
  }

  .desk-empty-title { font-size: 30rpx; font-weight: 800; color: #1B2129; margin-top: 20rpx; }
  .desk-empty-sub { font-size: 21rpx; color: #56616F; text-align: center; max-width: 500rpx; margin-top: 8rpx; }
}

@keyframes pulse {
  0% { transform: scale(0.9); opacity: 0.8; }
  50% { transform: scale(1.2); opacity: 0.2; }
  100% { transform: scale(0.9); opacity: 0.8; }
}

/* 任务容器：窄屏单列流式，大屏双列网格 */
.qc-task-container {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

/* 左侧/卡片 1: 扎单生产上下文概览（紧凑降噪） */
.qc-summary-card {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 18rpx 20rpx;
  display: flex;
  flex-direction: column;
  gap: 14rpx;
  box-sizing: border-box;
}

.summary-card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 3rpx solid #DDE3EA;
  padding-bottom: 12rpx;

  .style-main-info {
    display: flex;
    align-items: center;
    gap: 12rpx;

    .style-icon { font-size: 36rpx; }
    .style-title-wrap {
      display: flex;
      flex-direction: column;
      .prod-name-txt { font-size: 26rpx; font-weight: 800; color: #1B2129; }
      .prod-num-txt { font-size: 19rpx; color: #56616F; font-family: monospace; }
    }
  }

  .bundle-mono-pill {
    font-size: 22rpx;
    font-family: monospace;
    font-weight: 800;
    color: #2148E0;
    background: #EEF1F5;
    border: 3rpx solid #DDE3EA;
    padding: 4rpx 10rpx;
    border-radius: 999rpx;
  }
}

.spec-chips-row {
  display: flex;
  align-items: center;
  gap: 8rpx;
  flex-wrap: wrap;

  .spec-chip {
    font-size: 20rpx;
    padding: 2rpx 10rpx;
    border-radius: 999rpx;
    font-weight: 700;
    background: #EEF1F5;
    border: 3rpx solid #DDE3EA;
    color: #1B2129;

    &.order { font-family: monospace; }
  }
}

.plan-info-box {
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 10rpx 14rpx;
  display: flex;
  flex-direction: column;
  gap: 6rpx;

  .plan-row {
    display: flex;
    align-items: center;
    gap: 8rpx;
    font-size: 20rpx;

    .pi-lbl { color: #56616F; font-weight: 600; white-space: nowrap; }
    .pi-val { color: #1B2129; font-weight: 700; }
  }
}

.sample-rule-plate {
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 12rpx 16rpx;
  display: flex;
  align-items: center;
  justify-content: space-around;

  .srp-col {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4rpx;

    .srp-lbl {
      font-size: 19rpx;
      color: #56616F;
      &.highlight { color: #2148E0; font-weight: 700; }
    }

    .srp-val {
      display: flex;
      align-items: baseline;
      gap: 2rpx;
      .val-num { font-size: 32rpx; font-weight: 900; color: #1B2129; font-family: monospace; }
      .val-unit { font-size: 19rpx; color: #56616F; }
    }

    .sample-stepper {
      display: inline-flex;
      align-items: center;
      gap: 4rpx;

      .step-btn {
        width: 40rpx;
        height: 40rpx;
        background: #FFFFFF;
        color: #1B2129;
        border: 3rpx solid #DDE3EA;
        border-radius: 12rpx;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 22rpx;
        font-weight: 900;
        cursor: pointer;
      }

      .step-input {
        width: 52rpx;
        height: 40rpx;
        text-align: center;
        font-size: 26rpx;
        font-weight: 900;
        color: #2148E0;
        font-family: monospace;
      }
    }

    .srp-hint { font-size: 18rpx; color: #0A7C3D; }
  }

  .srp-divider {
    width: 1px;
    height: 44rpx;
    background: #DDE3EA;
  }
}

/* 右侧栏包装器 */
.qc-right-column {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  flex: 1;
}

/* 卡片 2: 质检标准明细列表 */
.qc-items-card {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 18rpx 20rpx;
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.items-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 3rpx solid #DDE3EA;
  padding-bottom: 10rpx;

  .ich-left {
    display: flex;
    flex-direction: column;
    gap: 2rpx;

    .ich-title { font-size: 25rpx; font-weight: 800; color: #1B2129; }
    .ich-sub { font-size: 19rpx; color: #56616F; }
  }

  .all-pass-btn {
    display: flex;
    align-items: center;
    gap: 6rpx;
    background: #0A7C3D;
    border: 3rpx solid #0A7C3D;
    border-radius: 12rpx;
    padding: 4rpx 14rpx;
    cursor: pointer;

    .ap-icon { color: #FFFFFF; font-weight: 900; font-size: 20rpx; }
    .ap-txt { color: #FFFFFF; font-size: 19rpx; font-weight: 700; }
  }
}

.qc-standard-rows {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.qc-item-row {
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 14rpx 18rpx;
  transition: all 0.2s ease;

  &.has-defect {
    background: #EEF1F5;
    border-color: #C81E1E;
  }

  .item-main-flex {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16rpx;
  }

  .item-left-info {
    display: flex;
    flex-direction: column;
    gap: 6rpx;
    flex: 1;

    .item-lead-line {
      display: flex;
      align-items: center;
      gap: 10rpx;
      flex-wrap: wrap;

      .item-idx { font-size: 20rpx; font-family: monospace; font-weight: 700; color: #56616F; }
      .item-name { font-size: 23rpx; font-weight: 800; color: #1B2129; }

      .grade-tag {
        font-size: 18rpx;
        padding: 2rpx 8rpx;
        border-radius: 999rpx;
        font-weight: 700;

        &.critical { background: #C81E1E; color: #FFFFFF; }
        &.major { background: #C2620A; color: #FFFFFF; }
        &.minor { background: #2148E0; color: #FFFFFF; }
      }

      .ac-standard-pill {
        font-size: 18rpx;
        color: #56616F;
        background: #FFFFFF;
        border: 3rpx solid #DDE3EA;
        padding: 2rpx 8rpx;
        border-radius: 999rpx;
      }
    }

    .item-desc-text {
      font-size: 20rpx;
      color: #56616F;
      line-height: 1.3;
    }

    .defect-summary-pill {
      display: inline-flex;
      align-items: center;
      gap: 8rpx;
      background: #FFFFFF;
      border: 3rpx solid #C81E1E;
      padding: 4rpx 12rpx;
      border-radius: 12rpx;
      cursor: pointer;
      width: fit-content;
      margin-top: 4rpx;

      .dsp-dot { font-size: 16rpx; }
      .dsp-txt { font-size: 20rpx; color: #C81E1E; font-weight: 700; }
      .dsp-photo-count { font-size: 18rpx; color: #2148E0; background: #EEF1F5; padding: 1rpx 8rpx; border-radius: 12rpx; }
      .dsp-edit-link { font-size: 19rpx; color: #C81E1E; font-weight: 800; text-decoration: underline; margin-left: 4rpx; }
    }
  }

  .item-actions-zone {
    flex-shrink: 0;

    .segmented-control {
      display: inline-flex;
      background: #FFFFFF;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 4rpx;
      gap: 4rpx;

      .seg-btn {
        display: inline-flex;
        align-items: center;
        gap: 4rpx;
        padding: 8rpx 18rpx;
        border-radius: 12rpx;
        font-size: 21rpx;
        font-weight: 700;
        cursor: pointer;
        transition: all 0.15s;
        border: 3rpx solid transparent;

        &.pass {
          color: #56616F;
          &.active {
            background: #0A7C3D;
            color: #FFFFFF;
            border: 3rpx solid #0A7C3D;
          }
        }

        &.defect {
          color: #56616F;
          &.active {
            background: #C81E1E;
            color: #FFFFFF;
            border: 3rpx solid #C81E1E;
          }
        }
      }
    }
  }
}

/* 卡片 3: 底部判定看板 */
.qc-decision-board {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 18rpx 20rpx;
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.stat-metrics-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10rpx;

  .metric-tags {
    display: flex;
    align-items: center;
    gap: 8rpx;
    flex-wrap: wrap;

    .metric-chip {
      font-size: 19rpx;
      color: #56616F;
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
      padding: 4rpx 10rpx;
      border-radius: 12rpx;

      b { font-family: monospace; font-weight: 800; margin-left: 2rpx; }
      .crit-num { color: #C81E1E; }
      .maj-num { color: #C2620A; }
      .min-num { color: #2148E0; }
      &.total b { color: #1B2129; }
      &.rate b { color: #2148E0; }
    }
  }

  .sys-suggestion-chip {
    display: flex;
    align-items: center;
    gap: 6rpx;
    font-size: 19rpx;
    font-weight: 700;
    padding: 4rpx 12rpx;
    border-radius: 999rpx;

    .dot-indicator { width: 10rpx; height: 10rpx; border-radius: 50%; }

    &.pass {
      background: #0A7C3D;
      color: #FFFFFF;
      border: 3rpx solid #0A7C3D;
      .dot-indicator { background: #FFFFFF; }
    }

    &.rework {
      background: #C81E1E;
      color: #FFFFFF;
      border: 3rpx solid #C81E1E;
      .dot-indicator { background: #FFFFFF; }
    }
  }
}

.decision-submit-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16rpx;
  padding-top: 12rpx;
  border-top: 3rpx solid #DDE3EA;
  flex-wrap: wrap;

  .conclusion-radio-group {
    display: flex;
    align-items: center;
    gap: 10rpx;

    .cg-label { font-size: 21rpx; font-weight: 800; color: #1B2129; }

    .radio-capsules {
      display: inline-flex;
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 3rpx;
      gap: 4rpx;

      .radio-cap {
        padding: 6rpx 16rpx;
        font-size: 20rpx;
        font-weight: 700;
        border-radius: 12rpx;
        border: 3rpx solid transparent;
        cursor: pointer;
        color: #56616F;
        transition: all 0.15s;

        &.pass.active {
          background: #0A7C3D;
          border-color: #0A7C3D;
          color: #FFFFFF;
        }

        &.rework.active {
          background: #C81E1E;
          border-color: #C81E1E;
          color: #FFFFFF;
        }

        &.scrap.active {
          background: #56616F;
          border-color: #56616F;
          color: #FFFFFF;
        }
      }
    }
  }

  .commit-qc-btn {
    flex: 1;
    min-width: 260rpx;
    height: 72rpx;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;

    .commit-btn-txt { font-size: 23rpx; font-weight: 900; }

    &.pass { background: #0A7C3D; border: 3rpx solid #0A7C3D; color: #FFFFFF; }
    &.rework { background: #C81E1E; border: 3rpx solid #C81E1E; color: #FFFFFF; }
    &.scrap { background: #56616F; border: 3rpx solid #56616F; color: #FFFFFF; }
  }
}

/* ==================== 4. 专属不良录入模态弹窗样式 ==================== */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(27, 33, 41, 0.5);
  z-index: 999;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24rpx;
}

.defect-modal-window {
  width: 100%;
  max-width: 580px;
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.dm-header {
  padding: 20rpx 24rpx;
  background: #EEF1F5;
  border-bottom: 3rpx solid #DDE3EA;
  display: flex;
  align-items: center;
  justify-content: space-between;

  .dm-title-wrap {
    display: flex;
    align-items: center;
    gap: 10rpx;

    .dm-icon { font-size: 30rpx; }
    .dm-title { font-size: 26rpx; font-weight: 800; color: #1B2129; }
  }

  .dm-close-x {
    width: 44rpx;
    height: 44rpx;
    border-radius: 50%;
    background: #DDE3EA;
    color: #56616F;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 26rpx;
    cursor: pointer;

    &:hover { color: #1B2129; background: #DDE3EA; }
  }
}

.dm-body {
  padding: 24rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
  max-height: 75vh;
  overflow-y: auto;

  .dm-form-group {
    display: flex;
    flex-direction: column;
    gap: 10rpx;

    .dm-label-row {
      display: flex;
      align-items: center;
      gap: 6rpx;

      .req-star { color: #C81E1E; font-weight: 900; font-size: 22rpx; }
      .dm-label { font-size: 22rpx; font-weight: 700; color: #1B2129; }
      .dm-label-sub { font-size: 19rpx; color: #56616F; margin-left: 6rpx; }
    }

    .dm-stepper {
      display: inline-flex;
      align-items: center;
      gap: 8rpx;
      background: #FFFFFF;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 4rpx;
      width: fit-content;

      .dms-btn {
        width: 48rpx;
        height: 48rpx;
        background: #DDE3EA;
        color: #1B2129;
        border: 3rpx solid #DDE3EA;
        border-radius: 12rpx;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 26rpx;
        font-weight: 900;
        cursor: pointer;
      }

      .dms-input {
        width: 72rpx;
        height: 48rpx;
        text-align: center;
        font-size: 28rpx;
        font-weight: 900;
        color: #C81E1E;
        font-family: monospace;
      }

      .dms-unit { font-size: 20rpx; color: #56616F; padding-right: 8rpx; }
    }

    .dm-tag-pool {
      display: flex;
      flex-wrap: wrap;
      gap: 10rpx;
      padding: 10rpx;
      background: #EEF1F5;
      border-radius: 12rpx;
      border: 3rpx solid #DDE3EA;

      .dm-tag-pill {
        display: inline-flex;
        align-items: center;
        gap: 4rpx;
        background: #FFFFFF;
        border: 3rpx solid #DDE3EA;
        border-radius: 12rpx;
        padding: 6rpx 14rpx;
        cursor: pointer;
        transition: all 0.15s;

        .plus-icon { font-size: 20rpx; color: #2148E0; font-weight: 900; }
        .tag-txt { font-size: 20rpx; color: #1B2129; }

        &:hover { border-color: #2148E0; background: #FFFFFF; }
      }
    }

    .dm-textarea {
      width: 100%;
      height: 120rpx;
      background: #FFFFFF;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 12rpx;
      font-size: 22rpx;
      color: #1B2129;
      box-sizing: border-box;
    }

    .dm-photo-wall {
      display: flex;
      align-items: center;
      gap: 14rpx;
      flex-wrap: wrap;

      .dm-upload-box {
        width: 120rpx;
        height: 120rpx;
        border: 3rpx solid #DDE3EA;
        border-radius: 12rpx;
        background: #EEF1F5;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        gap: 2rpx;
        cursor: pointer;

        .dm-cam-icon { font-size: 32rpx; }
        .dm-upload-tip { font-size: 16rpx; color: #56616F; }
        .dm-upload-count { font-size: 16rpx; color: #56616F; }

        &:hover { border-color: #2148E0; }
      }

      .dm-photo-thumb {
        position: relative;
        width: 120rpx;
        height: 120rpx;
        border-radius: 12rpx;
        overflow: hidden;
        border: 3rpx solid #DDE3EA;

        .photo-img { width: 100%; height: 100%; }

        .photo-del-badge {
          position: absolute;
          top: 6rpx;
          right: 6rpx;
          width: 32rpx;
          height: 32rpx;
          border-radius: 50%;
          background: #C81E1E;
          color: #FFFFFF;
          font-size: 20rpx;
          font-weight: 900;
          display: flex;
          align-items: center;
          justify-content: center;
          cursor: pointer;
        }
      }
    }
  }
}

.dm-footer {
  padding: 16rpx 24rpx;
  background: #EEF1F5;
  border-top: 3rpx solid #DDE3EA;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 14rpx;

  .dm-btn {
    padding: 10rpx 28rpx;
    border-radius: 12rpx;
    font-size: 22rpx;
    font-weight: 700;
    cursor: pointer;

    &.cancel { background: #FFFFFF; border: 3rpx solid #DDE3EA; color: #1B2129; }
    &.confirm { background: #C81E1E; border: 3rpx solid #C81E1E; color: #FFFFFF; }
  }
}

/* ==================== 5. 宽屏平板自适应适配 (>= 768px) ==================== */
@media (min-width: 768px) {
  .app-viewport {
    max-width: 1240px;
    padding: 0 16px;
  }

  .qc-task-container {
    display: grid;
    /* 关键修复：左侧固定 340px 工业卡片宽度，右侧自适应铺开，绝不用 rpx 导致大屏压扁！ */
    grid-template-columns: 340px minmax(0, 1fr);
    gap: 20px;
    align-items: start;

    .qc-summary-card {
      position: sticky;
      top: 16px;
    }
  }
}

/* 代报工横幅 */
.proxy-banner {
  display: flex;
  align-items: center;
  gap: 12rpx;
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 12rpx 18rpx;
  margin-bottom: 20rpx;

  .proxy-badge {
    font-size: 20rpx;
    font-weight: 700;
    color: #FFFFFF;
    background: #C2620A;
    padding: 2rpx 12rpx;
    border-radius: 999rpx;
  }

  .proxy-text { font-size: 22rpx; color: #C2620A; }
}

/* 模式切换分段器 */
.mode-seg-bar {
  display: inline-flex;
  background: #EBF0F7;
  border-radius: 14rpx;
  padding: 6rpx;
  gap: 6rpx;
  margin-right: 16rpx;

  .mode-seg-item {
    padding: 10rpx 20rpx;
    border-radius: 10rpx;
    font-size: 23rpx;
    font-weight: 600;
    color: #5A677A;
    transition: all 0.2s ease;

    &.active {
      background: #1B4B9B;
      color: #FFFFFF;
      box-shadow: 0 2rpx 8rpx rgba(27, 75, 155, 0.22);
    }
  }
}

/* AI 拍照快检极简卡片 */
.ai-photo-qc-card {
  background: #FFFFFF;
  border-radius: 20rpx;
  border: 2rpx solid #DCE3EE;
  padding: 48rpx 36rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  box-shadow: 0 6rpx 24rpx rgba(18, 38, 63, 0.05);

  .ai-card-badge {
    font-size: 22rpx;
    font-weight: 700;
    color: #1B4B9B;
    background: #EAF1FC;
    padding: 6rpx 20rpx;
    border-radius: 999rpx;
    margin-bottom: 24rpx;
  }

  .ai-card-icon-wrap {
    width: 120rpx;
    height: 120rpx;
    border-radius: 50%;
    background: linear-gradient(135deg, #EEF4FF 0%, #DCE8FD 100%);
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 20rpx;

    .ai-card-icon { font-size: 56rpx; }
  }

  .ai-card-title {
    font-size: 34rpx;
    font-weight: 800;
    color: #1B2838;
    margin-bottom: 12rpx;
  }

  .ai-card-desc {
    font-size: 24rpx;
    color: #5C6B7F;
    line-height: 1.6;
    max-width: 580rpx;
    margin-bottom: 36rpx;
  }

  .ai-big-upload-btn {
    width: 100%;
    max-width: 560rpx;
    height: 104rpx;
    line-height: 104rpx;
    border-radius: 18rpx;
    background: linear-gradient(135deg, #1E56B3 0%, #143D84 100%);
    color: #FFFFFF;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 14rpx;
    font-size: 30rpx;
    font-weight: 700;
    box-shadow: 0 8rpx 20rpx rgba(27, 75, 155, 0.28);
    border: none;
    margin-bottom: 20rpx;

    &::after { border: none; }
    .ai-btn-icon { font-size: 34rpx; }
    .ai-btn-text { color: #FFFFFF; }
  }

  .ai-card-footnote {
    font-size: 22rpx;
    color: #8B97A8;
  }

  .ai-photo-preview-wrap {
    width: 100%;
    max-width: 560rpx;
    background: #F7F9FC;
    border: 2rpx solid #E3E9F2;
    border-radius: 16rpx;
    padding: 20rpx;
    margin-bottom: 24rpx;
    box-sizing: border-box;

    .ai-preview-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16rpx;
      .aph-title { font-size: 24rpx; font-weight: 700; color: #1B2838; }
      .aph-clear { font-size: 22rpx; color: #D93025; }
    }

    .ai-preview-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 14rpx;
    }

    .ai-preview-item {
      position: relative;
      width: 100%;
      aspect-ratio: 1;
      border-radius: 12rpx;
      overflow: hidden;
      background: #E9EEF5;

      .ai-preview-img { width: 100%; height: 100%; }
      .ai-preview-del {
        position: absolute;
        top: 6rpx;
        right: 6rpx;
        width: 36rpx;
        height: 36rpx;
        line-height: 34rpx;
        text-align: center;
        border-radius: 50%;
        background: rgba(0, 0, 0, 0.58);
        color: #FFFFFF;
        font-size: 26rpx;
        font-weight: 700;
      }
    }

    .ai-preview-add {
      width: 100%;
      aspect-ratio: 1;
      border-radius: 12rpx;
      border: 2rpx dashed #B6C5DC;
      background: #FFFFFF;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      color: #1E56B3;
      .apa-plus { font-size: 40rpx; line-height: 1; font-weight: 500; }
      .apa-text { font-size: 20rpx; margin-top: 6rpx; }
    }
  }

  .ai-confirm-btn {
    background: linear-gradient(135deg, #12805C 0%, #0C5F44 100%);
    box-shadow: 0 8rpx 20rpx rgba(18, 128, 92, 0.28);
  }

  .recent-ai-stream {
    width: 100%;
    margin-top: 28rpx;
    background: #F8FAFC;
    border-radius: 14rpx;
    border: 1rpx solid #E2E8F0;
    padding: 16rpx 20rpx;
    text-align: left;

    .stream-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12rpx;
      .sh-title { font-size: 22rpx; font-weight: 700; color: #334155; }
      .sh-sub { font-size: 20rpx; color: #2148E0; font-weight: 600; }
    }

    .stream-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 10rpx 0;
      border-top: 1rpx dashed #E2E8F0;
      .sr-left {
        display: flex;
        align-items: center;
        gap: 12rpx;
        .sr-bundle { font-size: 22rpx; font-weight: 600; color: #1E293B; }
        .sr-time { font-size: 20rpx; color: #94A3B8; }
      }
      .sr-tag {
        font-size: 20rpx;
        font-weight: 600;
        color: #2148E0;
        background: #EAF0FE;
        padding: 4rpx 14rpx;
        border-radius: 999rpx;
      }
    }
  }
}
</style>