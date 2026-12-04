<template>
  <view class="product-detail-page">
    <view class="app-viewport">
      <!-- 1. 顶部工业导航条 -->
      <view class="detail-nav">
        <view class="nav-back-circle" @tap="navigateBack">
          <text class="back-arrow">‹</text>
        </view>
        <view class="nav-center">
          <text class="nav-title">生产阶段跟踪与用料档案</text>
          <text class="nav-sub">{{ currentProduct.productNumber }} · {{ currentProduct.productName }}</text>
        </view>
        <view class="nav-share-btn" @tap="refreshCurrentBundle">
          <text class="share-icon">🔄</text>
        </view>
      </view>

      <!-- 2. 扎单快速切换栏 (真实在制扎单列表，点击切换追踪对象) -->
      <view class="bundle-selector-card">
        <view class="sel-title-row">
          <text class="sel-label">在制扎单列表 (点击切换追踪对象):</text>
          <text class="sel-input-btn" @tap="handleManualInputBundle">手动查扎 ›</text>
        </view>
        <view class="bundle-chip-list">
          <view 
            v-for="b in candidateBundles" 
            :key="b.no"
            class="bundle-chip"
            :class="{ active: currentBundleNo === b.no }"
            @tap="switchBundle(b.no)"
          >
            <text class="chip-no">{{ b.no }}</text>
            <text class="chip-status" :class="b.statusClass">{{ b.statusText }}</text>
          </view>
        </view>
      </view>

      <!-- 3. 【核心：根据报工动态计算的宏观生产大阶段进度】 -->
      <view class="stage-macro-card">
        <view class="macro-header-row">
          <view class="macro-title-wrap">
            <view class="pulse-dot" :class="macroStageStatusClass"></view>
            <text class="macro-title-txt">{{ macroStageTitle }}</text>
          </view>
          <text class="progress-pct-badge">总进度 {{ progressPercentage }}%</text>
        </view>

        <!-- 四大宏观工段横向进度轴 (根据各工段内工序的真实报工完成度动态渲染) -->
        <view class="macro-stages-row">
          <view 
            v-for="(st, sIdx) in macroStages" 
            :key="sIdx"
            class="macro-stage-item"
          >
            <view class="stage-node" :class="st.status">
              <view class="node-circle" :class="st.status">
                <text v-if="st.status === 'done'">✓</text>
                <text v-else-if="st.status === 'current'" class="current-lightning">⚡</text>
                <text v-else>{{ sIdx + 1 }}</text>
              </view>
              <text class="node-name" :class="st.status">{{ st.name }}</text>
              <text class="node-status" :class="st.status">{{ st.statusText }}</text>
            </view>
            <view v-if="sIdx < macroStages.length - 1" class="stage-link-line" :class="macroStages[sIdx].status === 'done' ? 'done' : 'pending'"></view>
          </view>
        </view>
      </view>

      <!-- 4. 主体详细内容区：平板宽屏下自适应双列，手机端保持单列瀑布流 -->
      <view class="detail-body-grid">
        <!-- 左列：车间在制与报工追踪 -->
        <view class="detail-grid-col">
          <!-- 扎单车间在制快照 -->
          <view class="active-bundle-plate">
            <view class="bundle-left">
              <text class="bundle-icon">🏷️</text>
              <view class="bundle-meta">
                <view class="bundle-tag-row">
                  <text class="bundle-no-mono">{{ bundleDetail.bundleNo || currentBundleNo }}</text>
                  <text class="bundle-status-badge" :class="bundleStatusBadgeClass">{{ bundleStatusLabel }}</text>
                </view>
                <text class="bundle-desc">
                  第 {{ bundleDetail.bedNo || '—' }} 床 · 每扎 {{ bundleDetail.qty || '—' }} 件 · {{ bundleDetail.colorName || '—' }} / {{ bundleDetail.sizeCode || '—' }}
                </text>
              </view>
            </view>
            <view class="operator-avatar-pill">
              <text class="op-label">当前流转:</text>
              <text class="op-name">{{ bundleDetail.teamName || '—' }}</text>
            </view>
          </view>

          <!-- 【工艺路线各工序生产阶段明细 (完全根据真实报工件数动态匹配)】 -->
          <view class="info-card">
            <view class="card-title-row">
              <view class="card-title-left">
                <text class="dot-indicator orange"></text>
                <text class="card-main-title">工艺路线工序报工进度 ({{ dynamicSteps.length }}道工序)</text>
              </view>
              <text class="time-pill" v-if="bundleDetail.routingName">{{ bundleDetail.routingName }}</text>
            </view>

            <view class="process-step-timeline">
              <view 
                v-for="(st, sIdx) in dynamicSteps" 
                :key="st.stepId || sIdx"
                class="timeline-step-row"
                :class="st.stageStatus"
              >
                <!-- 左侧状态图标 -->
                <view class="step-status-icon" :class="st.stageStatus">
                  <text v-if="st.stageStatus === 'done'">✓</text>
                  <text v-else-if="st.stageStatus === 'current'">⚡</text>
                  <text v-else>{{ sIdx + 1 }}</text>
                </view>

                <!-- 中间工序详情 -->
                <view class="step-info-main">
                  <view class="step-title-line">
                    <text class="step-name-text" :class="st.stageStatus">{{ st.stepSeq }}. {{ st.stepName }}</text>
                    <text class="step-status-tag" :class="st.stageStatus">{{ st.statusText }}</text>
                  </view>
                  <view class="step-meta-row">
                    <text class="step-price-tag">计件: ¥{{ Number(st.piecePrice || 0).toFixed(2) }}/件</text>
                    <text class="step-qty-status">已报 {{ Number(st.reportedQty || 0) }} / {{ Number(bundleDetail.qty || 0) }} 件</text>
                    <text class="qc-flag" v-if="st.isQcPoint">品质管控点</text>
                  </view>
                </view>

                <!-- 右侧工段标签 -->
                <text class="step-dept-tag" :class="st.stageStatus">{{ st.categoryName || '工段' }}</text>
              </view>
            </view>
          </view>

          <!-- 【核心新增：真实工序报工流转流水 (谁在何时报了哪个工序)】 -->
          <view class="info-card">
            <view class="card-title-row">
              <view class="card-title-left">
                <text class="dot-indicator green"></text>
                <text class="card-main-title">该扎单工序报工记录 ({{ traceList.length }} 笔报工)</text>
              </view>
              <text class="category-badge">不可变账本</text>
            </view>

            <view class="trace-empty-box" v-if="traceList.length === 0">
              <text class="empty-icon">⏳</text>
              <text class="empty-txt">当前扎单尚未产生扫码报工记录，处于初始待开工阶段</text>
            </view>

            <view class="trace-flow-list" v-else>
              <view 
                v-for="(tr, tIdx) in traceList" 
                :key="tr.id || tIdx"
                class="trace-item-row"
              >
                <view class="trace-time-col">
                  <text class="trace-time-txt">{{ formatTime(tr.occurredTime) }}</text>
                  <text class="trace-action-pill" :class="tr.action === 'REPORT' ? 'report' : 'issue'">
                    {{ tr.actionLabel || tr.action }}
                  </text>
                </view>
                <view class="trace-line-indicator">
                  <view class="trace-dot" :class="tr.action === 'REPORT' ? 'report' : 'issue'"></view>
                  <view class="trace-v-line" v-if="tIdx < traceList.length - 1"></view>
                </view>
                <view class="trace-content-box">
                  <view class="trace-step-name">
                    {{ tr.stepName || (tr.action === 'ISSUE' ? '车间发扎入库' : '车间工序流转') }}
                  </view>
                  <view class="trace-operator-line">
                    <text class="op-txt">操作人: {{ tr.operatorName || '车间工人' }}</text>
                    <text class="op-qty" v-if="tr.qty > 0">完成: {{ Number(tr.qty) }}件 (合格: {{ Number(tr.qualifiedQty || tr.qty) }})</text>
                  </view>
                </view>
              </view>
            </view>
          </view>
        </view>

        <!-- 右列：产品属性档案与 BOM 物料定额 -->
        <view class="detail-grid-col">
          <!-- 服装产品属性卡片 -->
          <view class="info-card">
            <view class="card-title-row">
              <view class="card-title-left">
                <text class="dot-indicator blue"></text>
                <text class="card-main-title">服装产品属性</text>
              </view>
            </view>

            <view class="attribute-grid">
              <view class="attr-cell">
                <text class="cell-lbl">产品款号</text>
                <text class="cell-val mono highlight">{{ currentProduct.productNumber || '—' }}</text>
              </view>
              <view class="attr-cell">
                <text class="cell-lbl">品名规格</text>
                <text class="cell-val bold">{{ currentProduct.productName || '—' }}</text>
              </view>
              <view class="attr-cell">
                <text class="cell-lbl">生产主色</text>
                <text class="cell-val">{{ currentProduct.colorName || bundleDetail.colorName || '—' }}</text>
              </view>
              <view class="attr-cell">
                <text class="cell-lbl">尺码</text>
                <text class="cell-val">{{ currentProduct.sizeName || bundleDetail.sizeCode || '—' }}</text>
              </view>
              <view class="attr-cell">
                <text class="cell-lbl">规格型号</text>
                <text class="cell-val">{{ currentProduct.model || '—' }}</text>
              </view>
              <view class="attr-cell">
                <text class="cell-lbl">品牌 / 基本单位</text>
                <text class="cell-val success">{{ (currentProduct.brandName || '—') }}{{ currentProduct.baseUnitName ? ' · ' + currentProduct.baseUnitName : '' }}</text>
              </view>
            </view>
          </view>

          <!-- 物料明细卡片（BOM 清单：主料、辅料、缝线、标识） -->
          <view class="info-card">
            <view class="card-title-row">
              <view class="card-title-left">
                <text class="dot-indicator green"></text>
                <text class="card-main-title">加工物料明细 (BOM 用料分录)</text>
              </view>
              <text class="count-pill">共 {{ bomItems.length }} 种物料</text>
            </view>

            <view class="bom-list-wrap">
              <view 
                v-for="(item, idx) in bomItems" 
                :key="idx"
                class="bom-item-plate"
              >
                <view class="item-kind-badge" :class="item.typeClass">
                  {{ item.materialType }}
                </view>

                <view class="item-content-col">
                  <view class="item-top-name-row">
                    <text class="item-name">{{ item.materialName }}</text>
                  </view>
                  <text class="item-spec">{{ item.spec }}</text>
                  <view class="item-usage-bar">
                    <text class="usage-prefix">单件定额：</text>
                    <text class="usage-value-text">{{ item.usage }} {{ item.unit }}</text>
                    <text class="loss-tip" v-if="item.lossRate"> (含损耗 {{ item.lossRate }}%)</text>
                  </view>
                </view>
              </view>
            </view>
          </view>
        </view>
      </view>

      <!-- 9. 【核心优化：暗色工业风自定义查扎弹窗（杜绝原生白框）】 -->
      <dark-modal
        :visible="searchModalVisible"
        title="手动查询扎单"
        icon="🔍"
        :is-input="true"
        :input-value="searchBundleInput"
        placeholder="请输入扎单条码，例如 B202611200001"
        confirm-text="立即查询"
        @cancel="searchModalVisible = false"
        @confirm="handleConfirmSearchBundle"
      />

    </view>
  </view>
</template>

<script>
import DarkModal from '../../components/DarkModal.vue'
import { sewApi, productApi } from '../../api/index.js'

export default {
  components: {
    DarkModal
  },
  data() {
    return {
      searchModalVisible: false,
      searchBundleInput: '',
      currentBundleNo: '',
      candidateBundles: [],
      bundleDetail: {},
      currentProduct: {
        productNumber: '',
        productName: '',
        colorName: '',
        sizeName: '',
        model: '',
        brandName: '',
        baseUnitName: ''
      },
      dynamicSteps: [],
      traceList: [],
      bomItems: []
    }
  },

  computed: {
    // 完工百分比：根据已完成的工序数 / 总工序数计算
    progressPercentage() {
      if (!this.dynamicSteps || this.dynamicSteps.length === 0) return 0
      const doneCount = this.dynamicSteps.filter(s => s.stageStatus === 'done').length
      return Math.round((doneCount / this.dynamicSteps.length) * 100)
    },

    // 扎单状态徽章文案
    bundleStatusLabel() {
      if (this.bundleDetail.status === 'FINISHED') return '全流程完工 · 待入库'
      if (this.bundleDetail.status === 'ISSUED') return '已发扎 · 待报工'
      if (this.bundleDetail.status === 'WAIT_ISSUE') return '待发扎'
      return '车间在制生产中'
    },

    bundleStatusBadgeClass() {
      if (this.bundleDetail.status === 'FINISHED') return 'done'
      if (this.bundleDetail.status === 'ISSUED') return 'ready'
      return 'working'
    },

    // 宏观四大生产大工段 (1. 裁剪 -> 2. 车缝 -> 3. 整烫 -> 4. 包装质检)
    // 根据各个工段所包含的工序报工实际情况动态聚合！
    macroStages() {
      const stagesDef = [
        { key: 'CUT', name: '1. 裁剪', filterKeys: ['裁剪', 'CUT'] },
        { key: 'SEW', name: '2. 车缝', filterKeys: ['缝制', 'SEW', '车缝'] },
        { key: 'IRON', name: '3. 整烫', filterKeys: ['整烫', 'IRON'] },
        { key: 'PACK', name: '4. 质检', filterKeys: ['包装', 'PACK', '质检', 'QC'] }
      ]

      return stagesDef.map(def => {
        // 找出属于该大工段的工序
        const stepsInStage = this.dynamicSteps.filter(s => {
          const cat = s.categoryName || ''
          const code = s.stepCode || ''
          return def.filterKeys.some(k => cat.includes(k) || code.includes(k))
        })

        if (stepsInStage.length === 0) {
          return { name: def.name, status: 'pending', statusText: '待流转' }
        }

        const allDone = stepsInStage.every(s => s.stageStatus === 'done')
        const hasCurrent = stepsInStage.some(s => s.stageStatus === 'current')
        const anyDone = stepsInStage.some(s => s.stageStatus === 'done')

        let status = 'pending'
        let statusText = '待流转'

        if (allDone) {
          status = 'done'
          statusText = '已完工'
        } else if (hasCurrent || anyDone) {
          status = 'current'
          statusText = '正在生产'
        } else {
          status = 'pending'
          statusText = '待流转'
        }

        return {
          name: def.name,
          status,
          statusText
        }
      })
    },

    // 宏观大阶段标题
    macroStageTitle() {
      if (this.progressPercentage >= 100) {
        return '生产全流程已 100% 报工完工，质检包装入库！'
      }
      const curStage = this.macroStages.find(s => s.status === 'current')
      if (curStage) {
        return `全流程生产处于：${curStage.name}（正在生产）`
      }
      return '生产处于初始准备工段，待首道工序扫码报工'
    },

    macroStageStatusClass() {
      if (this.progressPercentage >= 100) return 'green'
      return 'blue'
    }
  },

  onLoad(options) {
    if (options.bundleNo) {
      this.currentBundleNo = options.bundleNo
    }
    if (options.productName) {
      this.currentProduct.productName = decodeURIComponent(options.productName)
    }
    if (options.productNumber) {
      this.currentProduct.productNumber = options.productNumber
    }

    this.loadBundleCandidates()
    this.loadBundleData(this.currentBundleNo)
    this.loadRealProductData()
    this.loadRealBomData()
  },

  methods: {
    navigateBack() {
      uni.navigateBack()
    },

    refreshCurrentBundle() {
      this.loadBundleData(this.currentBundleNo)
      uni.showToast({ title: '已刷新生产阶段与报工记录', icon: 'none' })
    },

    switchBundle(bundleNo) {
      this.currentBundleNo = bundleNo
      this.loadBundleData(bundleNo)
    },

    handleManualInputBundle() {
      this.searchBundleInput = this.currentBundleNo
      this.searchModalVisible = true
    },

    handleConfirmSearchBundle(val) {
      if (val && val.trim()) {
        this.switchBundle(val.trim())
      }
    },

    // 核心方法：调用后端 scan 和 trace 接口，完全根据报工来推演各阶段
    async loadBundleData(bundleNo) {
      if (!bundleNo) return
      uni.showLoading({ title: '加载报工阶段...' })
      try {
        // 1. 调用扫码解析接口，获取工艺路线和各工序实际报工进度
        const scanRes = await sewApi.scan(bundleNo).catch(() => null)
        if (scanRes && scanRes.bundleNo) {
          const prevProductNumber = this.currentProduct.productNumber
          this.bundleDetail = {
            bundleNo: scanRes.bundleNo,
            bedNo: scanRes.bedNo,
            qty: scanRes.qty,
            status: scanRes.status,
            teamName: scanRes.teamName,
            colorName: scanRes.colorName,
            sizeCode: scanRes.sizeCode,
            routingName: scanRes.routingName,
            currentStepName: scanRes.currentStepName
          }

          if (scanRes.productNumber) {
            this.currentProduct.productNumber = scanRes.productNumber
          }
          if (scanRes.productName) {
            this.currentProduct.productName = scanRes.productName
          }
          if (scanRes.colorName) {
            this.currentProduct.colorName = scanRes.colorName
          }
          if (scanRes.sizeCode) {
            this.currentProduct.sizeName = scanRes.sizeCode
          }

          // 商品切换后刷新商品档案与 BOM
          if (this.currentProduct.productNumber && this.currentProduct.productNumber !== prevProductNumber) {
            this.loadRealProductData()
            this.loadRealBomData()
          }

          // 动态解析每道工序的报工阶段状态
          const rawSteps = scanRes.steps || []
          const bundleQty = Number(scanRes.qty || 0)

          let foundCurrent = false
          this.dynamicSteps = rawSteps.map(step => {
            const repQty = Number(step.reportedQty || 0)
            let stageStatus = 'pending'
            let statusText = '待流转 ⏱️'

            // 规则 1: 如果后端的工序 status 已经是 DONE，或者报工件数达到整扎件数，为已完工
            if (step.status === 'DONE' || (bundleQty > 0 && repQty >= bundleQty)) {
              stageStatus = 'done'
              statusText = '已完工 ✓'
            } else if (!foundCurrent && (step.status === 'READY' || repQty < bundleQty)) {
              // 规则 2: 第一道尚未报满的工序，为当前正在在制/待报工
              stageStatus = 'current'
              statusText = repQty > 0 ? `报工中 (${repQty}/${bundleQty}件)` : '当前在制待报 ⚡'
              foundCurrent = true
            } else {
              // 规则 3: 后续排队工序
              stageStatus = 'pending'
              statusText = '待流转 ⏱️'
            }

            return {
              ...step,
              stageStatus,
              statusText
            }
          })

          // 同步刷新切换栏中当前扎单的真实状态
          this.upsertCurrentChip({
            status: scanRes.status,
            currentStepName: scanRes.currentStepName
          })
        }

        // 2. 调用单扎追溯接口，获取真实的不可变流转流水账本
        const traceRes = await sewApi.trace(bundleNo).catch(() => null)
        if (Array.isArray(traceRes)) {
          this.traceList = traceRes.slice().reverse() // 最新的显示在最前
        } else {
          this.traceList = []
        }
      } catch (e) {
        console.error('加载扎单报工数据异常:', e)
      } finally {
        uni.hideLoading()
      }
    },

    // 真实在制扎单列表（切换栏数据源，操作工/组长按所在班组精准隔离）
    async loadBundleCandidates() {
      try {
        const profile = appStorage.get('user_profile', null)
        const teamName = (profile && (profile.teamName || profile.deptName)) || ''
        const mobileView = ((profile && profile.mobileView) || 'WORKER').toUpperCase()
        const isManagement = Boolean(profile && (profile.admin || profile.isAdmin === 1 || mobileView === 'BOSS' || mobileView === 'MANAGER'))

        let res = null
        // 操作工/班组长：优先获取发给本班组的专属在制扎单
        if (!isManagement && teamName) {
          res = await sewApi.getIssued({ page: 1, size: 10, teamName }).catch(() => null)
        }
        // 若本班组暂无在制扎单或管理层视角，回退到全局看板
        if (!res || !res.records || res.records.length === 0) {
          res = await sewApi.getBoard({ page: 1, size: 10 }).catch(() => null)
        }

        const rows = (res && res.records) || []
        this.candidateBundles = rows.map(r => ({
          no: r.bundleNo,
          statusText: this.bundleChipStatusText(r),
          statusClass: this.bundleChipStatusClass(r.status)
        }))
        if (this.currentBundleNo && !this.candidateBundles.some(c => c.no === this.currentBundleNo)) {
          this.candidateBundles.unshift({ no: this.currentBundleNo, statusText: '当前追踪', statusClass: 'working' })
        }
        if (!this.currentBundleNo && this.candidateBundles.length > 0) {
          this.currentBundleNo = this.candidateBundles[0].no
          this.loadBundleData(this.currentBundleNo)
        }
      } catch (e) {
        console.error('加载在制扎单列表异常:', e)
      }
    },

    bundleChipStatusText(row) {
      if (row.status === 'FINISHED') return '已全工序完工'
      if (row.status === 'WAIT_ISSUE') return '待发扎'
      if (row.status === 'ISSUED') return '已发扎待开工'
      return row.currentStepName ? `在制 · ${row.currentStepName}` : '在制中'
    },

    bundleChipStatusClass(status) {
      if (status === 'FINISHED') return 'done'
      if (status === 'WAIT_ISSUE') return 'pending'
      if (status === 'ISSUED') return 'ready'
      return 'working'
    },

    // 用 scan 返回的真实状态刷新当前扎单在切换栏中的卡片
    upsertCurrentChip(row) {
      const idx = this.candidateBundles.findIndex(c => c.no === this.currentBundleNo)
      const chip = {
        no: this.currentBundleNo,
        statusText: this.bundleChipStatusText(row),
        statusClass: this.bundleChipStatusClass(row.status)
      }
      if (idx >= 0) {
        this.candidateBundles.splice(idx, 1, chip)
      } else {
        this.candidateBundles.unshift(chip)
      }
    },

    // 格式化发生时间
    formatTime(timeStr) {
      if (!timeStr) return ''
      try {
        const parts = timeStr.split('T')
        if (parts.length === 2) {
          const datePart = parts[0].slice(5) // MM-DD
          const timePart = parts[1].slice(0, 5) // HH:mm
          return `${datePart} ${timePart}`
        }
        return timeStr
      } catch (e) {
        return timeStr
      }
    },

    // 真实商品档案（本地 MES 商品主档）
    async loadRealProductData() {
      const pn = this.currentProduct.productNumber
      if (!pn) return
      try {
        const res = await productApi.getProducts({ page: 1, pageSize: 10, search: pn }).catch(() => null)
        const rows = (res && res.records) || []
        const row = rows.find(r => r.number === pn) || rows[0]
        if (row) {
          if (!this.currentProduct.productName && row.name) {
            this.currentProduct.productName = row.name
          }
          this.currentProduct.model = row.model || ''
          this.currentProduct.brandName = row.brandName || ''
          this.currentProduct.baseUnitName = row.baseUnitName || ''
        }
      } catch (e) {
        console.error('加载商品档案异常:', e)
      }
    },

    // 真实 BOM 用料明细：按当前款号查 BOM，再取用料分录
    async loadRealBomData() {
      const pn = this.currentProduct.productNumber
      if (!pn) return
      try {
        const pageRes = await productApi.getLocalBoms({ page: 1, pageSize: 10, search: pn }).catch(() => null)
        const rows = (pageRes && pageRes.records) || []
        const row = rows.find(r => r.productNumber === pn) || rows[0]
        if (!row) {
          this.bomItems = []
          return
        }
        // BOM 行上的真实颜色/尺码补充产品信息
        if (row.colorName) this.currentProduct.colorName = row.colorName
        if (row.sizeName) this.currentProduct.sizeName = row.sizeName

        const det = await productApi.getBomDetail(row.id).catch(() => null)
        const items = (det && det.items) || []
        this.bomItems = items.map(it => {
          const name = it.materialName || it.materialNumber || '物料'
          let mType = '辅料'
          let tClass = 'type-rib'
          if (name.includes('面料') || name.includes('棉')) {
            mType = '主料'
            tClass = 'type-main'
          } else if (name.includes('线')) {
            mType = '缝线'
            tClass = 'type-thread'
          } else if (name.includes('标') || name.includes('唛')) {
            mType = '标识'
            tClass = 'type-accessory'
          }

          return {
            materialType: mType,
            typeClass: tClass,
            materialName: name,
            spec: it.materialModel || '',
            usage: it.unitUsage != null ? String(it.unitUsage) : '—',
            unit: it.unitName || '',
            lossRate: it.lossRate || ''
          }
        })
      } catch (e) {
        console.error('加载BOM数据异常:', e)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.product-detail-page {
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
  gap: 20rpx;
  padding: 24rpx 16rpx 140rpx;
}

.detail-body-grid {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.detail-grid-col {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

/* 宽体平板横屏高分辨率响应式适配 (>= 768px) */
@media screen and (min-width: 768px) {
  .product-detail-page {
    padding: 20rpx 40rpx 60rpx;
  }

  .app-viewport {
    max-width: 1160px;
    padding: 20rpx 20rpx 140rpx;
    gap: 24rpx;
  }

  .detail-body-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 24rpx;
    align-items: start;
  }
}

/* 1. 顶部导航 */
.detail-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 8rpx 16rpx;

  .nav-back-circle {
    width: 68rpx;
    height: 68rpx;
    border-radius: 50%;
    background: #FFFFFF;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 3rpx solid #DDE3EA;

    .back-arrow { color: #1B2129; font-size: 40rpx; margin-top: -4rpx; }
  }

  .nav-center {
    display: flex;
    flex-direction: column;
    align-items: center;

    .nav-title { font-size: 30rpx; font-weight: 800; color: #1B2129; }
    .nav-sub { font-size: 22rpx; color: #56616F; margin-top: 4rpx; }
  }

  .nav-share-btn {
    width: 68rpx;
    height: 68rpx;
    border-radius: 50%;
    background: #FFFFFF;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 3rpx solid #DDE3EA;

    .share-icon { font-size: 28rpx; }
  }
}

/* 2. 扎单选择器 */
.bundle-selector-card {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 16rpx 18rpx;
  display: flex;
  flex-direction: column;
  gap: 12rpx;

  .sel-title-row {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .sel-label {
      font-size: 20rpx;
      color: #56616F;
    }

    .sel-input-btn {
      font-size: 20rpx;
      color: #2148E0;
      font-weight: 600;
    }
  }

  .bundle-chip-list {
    display: flex;
    gap: 12rpx;
    overflow-x: auto;
    padding-bottom: 4rpx;

    .bundle-chip {
      background: #EEF1F5;
      border: 3rpx solid #DDE3EA;
      border-radius: 12rpx;
      padding: 8rpx 14rpx;
      display: flex;
      flex-direction: column;
      gap: 4rpx;
      white-space: nowrap;
      flex-shrink: 0;

      &.active {
        background: #EEF1F5;
        border-color: #2148E0;
      }

      .chip-no {
        font-size: 22rpx;
        font-family: monospace;
        font-weight: 700;
        color: #1B2129;
      }

      .chip-status {
        font-size: 18rpx;
        font-weight: 600;

        &.done { color: #0A7C3D; }
        &.pending { color: #C2620A; }
        &.ready { color: #2148E0; }
        &.working { color: #2148E0; }
      }
    }
  }
}

/* 3. 【宏观生产大阶段进度舱】 */
.stage-macro-card {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 24rpx 20rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.macro-header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.macro-title-wrap {
  display: flex;
  align-items: center;
  gap: 12rpx;

  .pulse-dot {
    width: 14rpx;
    height: 14rpx;
    border-radius: 50%;
    animation: pulseGlow 1.8s infinite;

    &.blue {
      background: #2148E0;
    }
    &.green {
      background: #0A7C3D;
    }
  }

  .macro-title-txt {
    font-size: 23rpx;
    font-weight: 700;
    color: #1B2129;
  }
}

@keyframes pulseGlow {
  0% { transform: scale(0.9); opacity: 0.7; }
  50% { transform: scale(1.2); opacity: 1; }
  100% { transform: scale(0.9); opacity: 0.7; }
}

.progress-pct-badge {
  font-size: 20rpx;
  background: #2148E0;
  color: #FFFFFF;
  border: 3rpx solid #2148E0;
  padding: 2rpx 10rpx;
  border-radius: 999rpx;
  font-weight: 700;
}

.macro-stages-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4rpx 2rpx;
}

.macro-stage-item {
  display: flex;
  align-items: center;
  flex: 1;

  &:last-child {
    flex: 0;
  }
}

.stage-node {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;

  .node-circle {
    width: 48rpx;
    height: 48rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22rpx;
    font-weight: 800;

    &.done {
      background: #0A7C3D;
      color: #FFFFFF;
    }
    &.current {
      background: #2148E0;
      color: #FFFFFF;
      border: 3rpx solid #2148E0;

      .current-lightning {
        font-size: 24rpx;
      }
    }
    &.pending {
      background: #EEF1F5;
      color: #56616F;
      border: 3rpx solid #DDE3EA;
    }
  }

  .node-name {
    font-size: 19rpx;
    font-weight: 600;
    white-space: nowrap;

    &.done { color: #0A7C3D; }
    &.current { color: #2148E0; font-weight: 800; }
    &.pending { color: #56616F; }
  }

  .node-status {
    font-size: 17rpx;
    white-space: nowrap;

    &.done { color: #0A7C3D; }
    &.current { color: #2148E0; font-weight: 700; }
    &.pending { color: #56616F; }
  }
}

.stage-link-line {
  flex: 1;
  height: 4rpx;
  margin: 0 6rpx;
  margin-top: -30rpx;

  &.done {
    background: #2148E0;
  }
  &.pending {
    background: #DDE3EA;
  }
}

/* 4. 当前关联扎单追踪栏 */
.active-bundle-plate {
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 18rpx 22rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16rpx;

  .bundle-left {
    display: flex;
    align-items: center;
    gap: 14rpx;
    flex: 1;

    .bundle-icon { font-size: 34rpx; }
    .bundle-meta {
      display: flex;
      flex-direction: column;
      gap: 2rpx;

      .bundle-tag-row {
        display: flex;
        align-items: center;
        gap: 10rpx;

        .bundle-no-mono {
          font-size: 24rpx;
          font-weight: 800;
          color: #2148E0;
          font-family: monospace;
        }
        .bundle-status-badge {
          font-size: 18rpx;
          padding: 2rpx 8rpx;
          border-radius: 999rpx;
          font-weight: 600;

          &.done { background: #0A7C3D; color: #FFFFFF; }
          &.ready { background: #C2620A; color: #FFFFFF; }
          &.working { background: #2148E0; color: #FFFFFF; }
        }
      }
      .bundle-desc {
        font-size: 20rpx;
        color: #56616F;
      }
    }
  }

  .operator-avatar-pill {
    background: #FFFFFF;
    border: 3rpx solid #DDE3EA;
    padding: 6rpx 12rpx;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    gap: 6rpx;

    .op-label { font-size: 18rpx; color: #56616F; }
    .op-name { font-size: 20rpx; color: #1B2129; font-weight: 600; }
  }
}

/* 通用卡片容器 */
.info-card {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 22rpx;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.card-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title-left {
  display: flex;
  align-items: center;
  gap: 10rpx;

  .dot-indicator {
    width: 10rpx;
    height: 10rpx;
    border-radius: 50%;

    &.blue { background: #2148E0; }
    &.green { background: #0A7C3D; }
    &.orange { background: #C2620A; }
  }

  .card-main-title {
    font-size: 25rpx;
    font-weight: 700;
    color: #1B2129;
  }
}

.category-badge, .count-pill, .time-pill {
  font-size: 19rpx;
  background: #EEF1F5;
  color: #56616F;
  padding: 2rpx 10rpx;
  border-radius: 999rpx;
}

/* 5. 【工序路线各工序阶段高亮时间轴】 */
.process-step-timeline {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.timeline-step-row {
  display: flex;
  align-items: center;
  gap: 16rpx;
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 16rpx 18rpx;
  transition: all 0.2s ease;

  &.done {
    background: #EEF1F5;
    border-color: #0A7C3D;
  }

  &.current {
    background: #EEF1F5;
    border-color: #2148E0;
  }
}

.step-status-icon {
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22rpx;
  font-weight: 800;
  flex-shrink: 0;

  &.done {
    background: #0A7C3D;
    color: #FFFFFF;
  }
  &.current {
    background: #2148E0;
    color: #FFFFFF;
  }
  &.pending {
    background: #DDE3EA;
    color: #56616F;
  }
}

.step-info-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.step-title-line {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.step-name-text {
  font-size: 25rpx;
  font-weight: 600;
  color: #1B2129;

  &.done { color: #0A7C3D; }
  &.current { color: #2148E0; font-weight: 800; font-size: 26rpx; }
  &.pending { color: #56616F; }
}

.step-status-tag {
  font-size: 18rpx;
  padding: 2rpx 8rpx;
  border-radius: 12rpx;
  font-weight: 700;

  &.done { background: #0A7C3D; color: #FFFFFF; }
  &.current { background: #2148E0; color: #FFFFFF; border: 3rpx solid #2148E0; }
  &.pending { background: #EEF1F5; color: #56616F; border: 3rpx solid #DDE3EA; }
}

.step-meta-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  font-size: 20rpx;

  .step-price-tag {
    color: #C2620A;
    font-weight: 600;
  }

  .step-qty-status {
    color: #56616F;
  }

  .qc-flag {
    font-size: 17rpx;
    background: #C81E1E;
    color: #FFFFFF;
    padding: 1rpx 6rpx;
    border-radius: 12rpx;
  }
}

.step-dept-tag {
  font-size: 18rpx;
  padding: 2rpx 8rpx;
  border-radius: 12rpx;
  flex-shrink: 0;

  &.done { background: #0A7C3D; color: #FFFFFF; }
  &.current { background: #2148E0; color: #FFFFFF; }
  &.pending { background: #EEF1F5; color: #56616F; }
}

/* 6. 【工序报工流转实录流水】 */
.trace-empty-box {
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 30rpx 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;

  .empty-icon { font-size: 40rpx; }
  .empty-txt { font-size: 21rpx; color: #56616F; text-align: center; }
}

.trace-flow-list {
  display: flex;
  flex-direction: column;
  gap: 0;
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 18rpx 16rpx;
}

.trace-item-row {
  display: flex;
  align-items: flex-start;
  gap: 14rpx;
  position: relative;
  padding-bottom: 20rpx;

  &:last-child {
    padding-bottom: 0;
  }
}

.trace-time-col {
  width: 130rpx;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4rpx;
  flex-shrink: 0;

  .trace-time-txt {
    font-size: 19rpx;
    font-family: monospace;
    color: #56616F;
  }

  .trace-action-pill {
    font-size: 16rpx;
    padding: 1rpx 6rpx;
    border-radius: 999rpx;
    font-weight: 600;

    &.report {
      background: #2148E0;
      color: #FFFFFF;
    }
    &.issue {
      background: #0A7C3D;
      color: #FFFFFF;
    }
  }
}

.trace-line-indicator {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 20rpx;
  flex-shrink: 0;
  padding-top: 8rpx;

  .trace-dot {
    width: 14rpx;
    height: 14rpx;
    border-radius: 50%;

    &.report { background: #2148E0; }
    &.issue { background: #0A7C3D; }
  }

  .trace-v-line {
    width: 2rpx;
    flex: 1;
    min-height: 40rpx;
    background: #DDE3EA;
    margin-top: 6rpx;
  }
}

.trace-content-box {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4rpx;

  .trace-step-name {
    font-size: 23rpx;
    font-weight: 700;
    color: #1B2129;
  }

  .trace-operator-line {
    display: flex;
    align-items: center;
    gap: 12rpx;
    font-size: 19rpx;

    .op-txt { color: #56616F; }
    .op-qty { color: #0A7C3D; font-weight: 600; }
  }
}

/* 7. 属性网格 */
.attribute-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12rpx 16rpx;
  background: #EEF1F5;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 16rpx;
}

.attr-cell {
  display: flex;
  flex-direction: column;
  gap: 4rpx;

  .cell-lbl { font-size: 19rpx; color: #56616F; }
  .cell-lbl-row {
    display: flex;
    align-items: center;
    gap: 8rpx;

    .color-dot {
      width: 16rpx;
      height: 16rpx;
      border-radius: 50%;
    }
  }

  .cell-val {
    font-size: 23rpx;
    color: #1B2129;
    word-break: break-all;

    &.mono { font-family: monospace; }
    &.highlight { color: #2148E0; font-weight: 700; }
    &.bold { font-weight: 700; }
    &.success { color: #0A7C3D; font-size: 20rpx; }
  }
}

/* 8. 物料 BOM 清单 */
.bom-list-wrap {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.bom-item-plate {
  display: flex;
  align-items: center;
  gap: 16rpx;
  background: #EEF1F5;
  border-radius: 12rpx;
  padding: 16rpx;
  border: 3rpx solid #DDE3EA;

  .item-kind-badge {
    font-size: 19rpx;
    font-weight: 700;
    padding: 6rpx 12rpx;
    border-radius: 999rpx;
    flex-shrink: 0;

    &.type-main { background: #2148E0; color: #FFFFFF; }
    &.type-rib { background: #56616F; color: #FFFFFF; }
    &.type-thread { background: #C2620A; color: #FFFFFF; }
    &.type-accessory { background: #0A7C3D; color: #FFFFFF; }
  }

  .item-content-col {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 4rpx;

    .item-top-name-row {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .item-name {
        font-size: 24rpx;
        font-weight: 700;
        color: #1B2129;
      }
    }

    .item-spec {
      font-size: 20rpx;
      color: #56616F;
    }

    .item-usage-bar {
      display: flex;
      align-items: center;
      gap: 6rpx;
      margin-top: 4rpx;

      .usage-prefix { font-size: 20rpx; color: #56616F; }
      .usage-value-text {
        font-size: 22rpx;
        font-weight: 700;
        color: #2148E0;
      }
      .loss-tip {
        font-size: 18rpx;
        color: #56616F;
      }
    }
  }
}

/* 9. 底部呼叫操作 */
.bottom-action-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #FFFFFF;
  padding: 16rpx 20rpx calc(16rpx + env(safe-area-inset-bottom));
  display: flex;
  justify-content: center;
  border-top: 3rpx solid #DDE3EA;
  z-index: 100;

  .call-material-btn {
    width: 100%;
    max-width: 480px;
    height: 80rpx;
    background: #2148E0;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12rpx;
    border: 3rpx solid #2148E0;

    .btn-icon { font-size: 30rpx; }
    .btn-text { font-size: 26rpx; font-weight: 700; color: #FFFFFF; }

    &:active {
      transform: scale(0.98);
      opacity: 0.9;
    }
  }
}
</style>
