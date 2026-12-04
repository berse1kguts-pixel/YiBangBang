<template>
  <view class="mobile-app-page">
    <!-- 顶部状态栏与个人名片区 -->
    <view class="user-profile-header">
      <view class="user-info-row">
        <view class="user-avatar-wrap">
          <text class="user-avatar-text">{{ (userRealName || '员').substring(0, 1) }}</text>
        </view>
        <view class="user-meta">
          <view class="user-name-line">
            <text class="user-realname">{{ userRealName || '车间员工' }}</text>
          </view>
          <text class="user-team-text">
            {{ userTeamName ? `所属班组: ${userTeamName}` : '浙北快反制造车间' }}
          </text>
        </view>
        <view class="user-action-group">
          <view class="refresh-top-btn" @tap="handleRefreshAll">
            <text class="refresh-top-text">🔄 刷新</text>
          </view>
          <view class="logout-btn" @tap="handleLogout">
            <text class="logout-text">切换账号</text>
          </view>
        </view>
      </view>

      <!-- 质检员个人进度速览（今日提交 / 待出结果 / 待办消息） -->
      <view v-if="isQcWorker" class="daily-summary-bar">
        <view class="stat-cell stat-clickable" @tap="navigateTo('/pages/work/qc-progress')">
          <text class="stat-num">{{ qcTodaySummary.inspectBatchCount || 0 }}</text>
          <text class="stat-label">今日提交 ›</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell stat-clickable" @tap="navigateTo('/pages/work/qc-progress')">
          <text class="stat-num" :class="{ highlight: qcTodaySummary.aiPendingCount > 0 }">{{ qcTodaySummary.aiPendingCount || 0 }}</text>
          <text class="stat-label">待出结果 ›</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell stat-clickable" @tap="focusUnreadMessages">
          <text class="stat-num">{{ unreadMsgCount }}</text>
          <text class="stat-label">待办消息 ›</text>
        </view>
      </view>

      <!-- 个人今日报工速览（操作工/班组长） -->
      <view v-else-if="!isManagement" class="daily-summary-bar">
        <view class="stat-cell stat-clickable" @tap="navigateTo('/pages/work/scan-report')">
          <text class="stat-num">{{ todayStats.reportCount || 0 }}</text>
          <text class="stat-label">今日报工/扎 ›</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell stat-clickable" @tap="navigateTo('/pages/work/scan-report')">
          <text class="stat-num">{{ todayStats.pieceCount || 0 }}</text>
          <text class="stat-label">加工件数 ›</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell stat-clickable" @tap="focusUnreadMessages">
          <text class="stat-num highlight">{{ unreadMsgCount }}</text>
          <text class="stat-label">待办消息 ›</text>
        </view>
      </view>

      <!-- 全厂经营概览（管理层/老板/主任专属，支持点击下钻查看明细） -->
      <view v-else class="daily-summary-bar boss-summary-bar">
        <view class="stat-cell stat-clickable" @tap="openBoardDetail('orders')">
          <text class="stat-num">{{ bossBoard.openOrderCount || 0 }}</text>
          <text class="stat-label">在手订单/单 ›</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell stat-clickable" @tap="openBoardDetail('output')">
          <text class="stat-num">{{ bossBoard.todayOutputQty || 0 }}</text>
          <text class="stat-label">今日产出/件 ›</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell stat-clickable" @tap="openBoardDetail('delivery')">
          <text class="stat-num">{{ bossBoard.onTimeRate !== null && bossBoard.onTimeRate !== undefined ? bossBoard.onTimeRate + '%' : '100%' }}</text>
          <text class="stat-label">准时交付率 ›</text>
        </view>
        <view class="stat-divider" />
        <view class="stat-cell stat-clickable" @tap="openBoardDetail('risk')">
          <text class="stat-num highlight">{{ bossBoard.riskCount || unreadMsgCount }}</text>
          <text class="stat-label">预警/待办 ›</text>
        </view>
      </view>
    </view>

    <!-- 手机端快捷功能金刚区（按工位角色权限精准展现） -->
    <view class="action-grid-card">
      <view v-if="canReport" class="grid-item" @tap="navigateTo('/pages/work/scan-report')">
        <view class="grid-icon-box box-blue">
          <text class="grid-icon">📸</text>
        </view>
        <text class="grid-title">扫码报工</text>
        <text class="grid-desc">手机扫码流转</text>
      </view>

      <view v-if="canQc" class="grid-item" @tap="navigateTo('/pages/work/qc-inspection')">
        <view class="grid-icon-box box-orange">
          <text class="grid-icon">🛡️</text>
        </view>
        <text class="grid-title">质检检验</text>
        <text class="grid-desc">首检与巡检录入</text>
      </view>

      <view v-if="canQc" class="grid-item" @tap="navigateTo('/pages/work/qc-progress')">
        <view class="grid-icon-box box-teal">
          <text class="grid-icon">📈</text>
        </view>
        <text class="grid-title">质检进度</text>
        <text class="grid-desc">提交与识别</text>
      </view>

      <view v-if="canProxyReport" class="grid-item" @tap="navigateTo('/pages/work/proxy-report')">
        <view class="grid-icon-box box-purple">
          <text class="grid-icon">📋</text>
        </view>
        <text class="grid-title">代报工</text>
        <text class="grid-desc">组长快速代报</text>
      </view>

      <view v-if="canViewBom" class="grid-item" @tap="navigateTo('/pages/product/detail')">
        <view class="grid-icon-box box-green">
          <text class="grid-icon">📦</text>
        </view>
        <text class="grid-title">BOM用料</text>
        <text class="grid-desc">款式用料查阅</text>
      </view>
    </view>

    <!-- 手机端核心：消息处理中心 -->
    <view class="msg-center-card">
      <view class="msg-center-header">
        <view class="title-wrap">
          <text class="main-title">业务通知与待办处理</text>
          <text v-if="unreadMsgCount > 0" class="unread-pill">{{ unreadMsgCount }} 待处理</text>
        </view>
        <view class="header-actions">
          <text class="act-btn" @tap="fetchMessages">刷新</text>
          <text v-if="unreadMsgCount > 0" class="act-btn mark-all" @tap="handleReadAll">全部已读</text>
        </view>
      </view>

      <!-- 类型分类选项卡（按角色视角展示对应待办） -->
      <scroll-view class="type-scroll" scroll-x :show-scrollbar="false">
        <view class="type-tabs">
          <view
            class="tab-chip"
            :class="{ active: activeBizType === '' }"
            @tap="switchBizType('')"
          >
            <text class="chip-txt">全部</text>
          </view>
          <view
            v-if="canReport || isLeader"
            class="tab-chip"
            :class="{ active: activeBizType === 'TEAM_PLAN' }"
            @tap="switchBizType('TEAM_PLAN')"
          >
            <text class="chip-txt">生产任务</text>
          </view>
          <view
            v-if="canQc"
            class="tab-chip"
            :class="{ active: activeBizType === 'QC_RECORD' }"
            @tap="switchBizType('QC_RECORD')"
          >
            <text class="chip-txt">质量检验</text>
          </view>
          <view
            v-if="isManagement || isLeader"
            class="tab-chip"
            :class="{ active: activeBizType === 'KINGDEE_SYNC' }"
            @tap="switchBizType('KINGDEE_SYNC')"
          >
            <text class="chip-txt">金蝶同步</text>
          </view>
        </view>
      </scroll-view>

      <!-- 仅看未读快捷过滤 -->
      <view class="sub-filter-row">
        <text class="filter-tip">展示本人员及所在班组的专属流转通知</text>
        <view class="unread-toggle" @tap="toggleUnreadOnly">
          <view class="check-box" :class="{ checked: unreadOnly }">
            <text v-if="unreadOnly" class="check-tick">✓</text>
          </view>
          <text class="toggle-txt">仅看未读</text>
        </view>
      </view>

      <!-- 消息列表 -->
      <view v-if="loadingMessages" class="loading-box">
        <text class="loading-txt">加载待办消息中...</text>
      </view>

      <view v-else-if="messageList.length === 0" class="empty-msg-box">
        <text class="empty-emoji">🎉</text>
        <text class="empty-title">当前暂无待处理消息</text>
        <text class="empty-sub">新派工通知或质检待办将第一时间推送到这里</text>
      </view>

      <view v-else class="message-card-list">
        <view
          v-for="msg in messageList"
          :key="msg.id"
          class="msg-card-item"
          :class="{ unread: msg.isRead === 0 }"
          @tap="handleCardAction(msg)"
        >
          <!-- 顶部类型与时间 -->
          <view class="card-head">
            <view class="tag-wrap">
              <text class="biz-badge" :class="getBizTagClass(msg.bizType)">
                {{ getBizTagLabel(msg.bizType) }}
              </text>
              <text class="card-title">{{ msg.title }}</text>
            </view>
            <text class="card-time">{{ formatTime(msg.createdTime) }}</text>
          </view>

          <!-- 内容主体 -->
          <view class="card-content">
            <text class="content-text">{{ msg.content }}</text>
          </view>

          <!-- 底部目标对象与处理按钮 -->
          <view class="card-footer">
            <text v-if="msg.targetName" class="card-target">
              接收对象: {{ msg.targetName }}
            </text>
            <view class="card-btns">
              <button
                v-if="msg.isRead === 0"
                class="btn-mark-read"
                @tap.stop="handleSingleRead(msg)"
              >
                已读
              </button>
              <button class="btn-process" @tap.stop="handleCardAction(msg)">
                {{ getActionBtnText(msg.bizType) }}
              </button>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- 管理层经营概览下钻明细弹窗 -->
    <view v-if="boardModalVisible" class="board-sheet-mask" @tap="boardModalVisible = false">
      <view class="board-sheet-panel" @tap.stop>
        <view class="sheet-header">
          <text class="sheet-title">全厂经营实时概览</text>
          <view class="sheet-close" @tap="boardModalVisible = false">
            <text class="sheet-close-txt">✕</text>
          </view>
        </view>

        <!-- 顶部切换卡 -->
        <view class="sheet-tabs">
          <view
            class="sheet-tab"
            :class="{ active: boardTab === 'orders' }"
            @tap="boardTab = 'orders'"
          >
            <text class="sheet-tab-txt">在手订单</text>
          </view>
          <view
            class="sheet-tab"
            :class="{ active: boardTab === 'output' }"
            @tap="boardTab = 'output'"
          >
            <text class="sheet-tab-txt">产出与质量</text>
          </view>
          <view
            class="sheet-tab"
            :class="{ active: boardTab === 'delivery' }"
            @tap="boardTab = 'delivery'"
          >
            <text class="sheet-tab-txt">交付达成</text>
          </view>
          <view
            class="sheet-tab"
            :class="{ active: boardTab === 'risk' }"
            @tap="boardTab = 'risk'"
          >
            <text class="sheet-tab-txt">预警/待办</text>
          </view>
        </view>

        <!-- 详情内容区 -->
        <scroll-view class="sheet-body" scroll-y>
          <view v-if="boardTab === 'orders' || boardTab === 'risk'">
            <view class="sheet-kpi-grid">
              <view class="sheet-kpi-box">
                <text class="kpi-val">{{ bossBoard.openOrderCount || 0 }}</text>
                <text class="kpi-lbl">在手未完工(单)</text>
              </view>
              <view class="sheet-kpi-box warn">
                <text class="kpi-val">{{ bossBoard.delayedCount || 0 }}</text>
                <text class="kpi-lbl">已逾期(单)</text>
              </view>
              <view class="sheet-kpi-box danger">
                <text class="kpi-val">{{ bossBoard.riskCount || 0 }}</text>
                <text class="kpi-lbl">3天内风险(单)</text>
              </view>
            </view>

            <view class="sheet-sec-title">交期预警订单明细</view>
            <view v-if="bossBoard.riskList && bossBoard.riskList.length" class="risk-list">
              <view v-for="(item, idx) in bossBoard.riskList" :key="idx" class="risk-card">
                <view class="risk-card-top">
                  <text class="risk-bill">{{ item.billNo }}</text>
                  <text class="risk-tag">{{ item.riskTag || '临期风险' }}</text>
                </view>
                <text class="risk-prod">{{ item.productName || '未知款式' }}</text>
                <view class="risk-meta">
                  <text class="risk-date">交期：{{ item.delivery || '-' }}</text>
                  <text class="risk-prog">进度：{{ item.progress ?? 0 }}%</text>
                </view>
              </view>
            </view>
            <view v-else class="sheet-empty">
              <text class="sheet-empty-txt">当前无逾期或临期风险订单 🎉</text>
            </view>

            <view v-if="boardTab === 'risk'" class="sheet-action-bar">
              <button class="sheet-primary-btn" @tap="jumpToUnreadNotices">
                查看待处理业务通知 ({{ unreadMsgCount }})
              </button>
            </view>
          </view>

          <view v-else-if="boardTab === 'output'">
            <view class="sheet-kpi-grid two-col">
              <view class="sheet-kpi-box">
                <text class="kpi-val">{{ bossBoard.todayOutputQty || 0 }}</text>
                <text class="kpi-lbl">今日累计产出(件)</text>
              </view>
              <view class="sheet-kpi-box success">
                <text class="kpi-val">{{ bossBoard.qualityRate !== null && bossBoard.qualityRate !== undefined ? bossBoard.qualityRate + '%' : '100%' }}</text>
                <text class="kpi-lbl">全厂质检合格率</text>
              </view>
            </view>
            <view class="sheet-tip-box">
              <text class="sheet-tip-txt">数据实时汇总自今日车间裁床/缝制报工与质检台核验结果。</text>
            </view>
            <view class="sheet-action-bar">
              <button v-if="canQc" class="sheet-primary-btn" @tap="closeAndNav('/pages/work/qc-inspection')">
                前往质检检验台
              </button>
              <button v-if="canViewBom" class="sheet-secondary-btn" @tap="closeAndNav('/pages/product/detail')">
                查阅款式与BOM用料
              </button>
            </view>
          </view>

          <view v-else-if="boardTab === 'delivery'">
            <view class="sheet-kpi-grid">
              <view class="sheet-kpi-box">
                <text class="kpi-val">{{ bossBoard.monthDueCount || 0 }}</text>
                <text class="kpi-lbl">本月应交(单)</text>
              </view>
              <view class="sheet-kpi-box success">
                <text class="kpi-val">{{ bossBoard.monthDoneCount || 0 }}</text>
                <text class="kpi-lbl">本月已交(单)</text>
              </view>
              <view class="sheet-kpi-box">
                <text class="kpi-val">{{ bossBoard.onTimeRate !== null && bossBoard.onTimeRate !== undefined ? bossBoard.onTimeRate + '%' : '100%' }}</text>
                <text class="kpi-lbl">准时交付率</text>
              </view>
            </view>
            <view class="sheet-tip-box">
              <text class="sheet-tip-txt">本月应交订单中，在交期当天及之前完成入库/完工的订单占比。</text>
            </view>
          </view>
        </scroll-view>
      </view>
    </view>
  </view>
</template>

<script>
import { authApi, sewApi, messageApi, boardApi, qcApi } from '../../api/index.js'
import { appStorage } from '../../utils/storage.js'

export default {
  data() {
    return {
      userProfile: null,
      userRealName: '',
      userRoleName: '操作工',
      userTeamName: '',
      todayStats: {
        reportCount: 0,
        pieceCount: 0
      },
      qcTodaySummary: {
        inspectBatchCount: 0,
        aiPendingCount: 0
      },
      bossBoard: {
        openOrderCount: 0,
        todayOutputQty: 0,
        onTimeRate: 100,
        riskCount: 0,
        delayedCount: 0,
        monthDueCount: 0,
        monthDoneCount: 0,
        qualityRate: 100,
        riskList: []
      },
      boardModalVisible: false,
      boardTab: 'orders',
      unreadMsgCount: 0,
      activeBizType: '',
      unreadOnly: false,
      messageList: [],
      loadingMessages: false
    }
  },
  computed: {
    mobileView() {
      const explicit = ((this.userProfile && this.userProfile.mobileView) || '').toUpperCase()
      if (explicit && explicit !== 'WORKER') return explicit
      const codes = (this.userProfile && Array.isArray(this.userProfile.roleCodes))
        ? this.userProfile.roleCodes.map(c => String(c).toUpperCase())
        : []
      if (codes.some(c => c.includes('QC'))) return 'QC'
      if (codes.some(c => c.includes('BOSS'))) return 'BOSS'
      if (codes.some(c => c.includes('PROD_MANAGER') || c.includes('DIRECTOR'))) return 'MANAGER'
      if (codes.some(c => c.includes('LEADER'))) return 'LEADER'
      return explicit || 'WORKER'
    },
    isAdmin() {
      return Boolean(this.userProfile && (this.userProfile.admin || this.userProfile.isAdmin === 1))
    },
    // 管理层统筹视角：老板(BOSS)、车间主任(MANAGER)、超管(ADMIN)
    isManagement() {
      return this.isAdmin || this.mobileView === 'BOSS' || this.mobileView === 'MANAGER'
    },
    // 组长权限：班组长(LEADER) 或 管理层
    isLeader() {
      return this.isManagement || this.mobileView === 'LEADER'
    },
    // 质检权限：质检员(QC) 或 管理层
    isQc() {
      return this.isManagement || this.mobileView === 'QC'
    },
    // 纯质检员（非管理层）：顶部速览改为本人质检进度，报工/加工件数对其无意义
    isQcWorker() {
      return !this.isManagement && this.mobileView === 'QC'
    },
    // 扫码报工权限：操作工、组长、管理层均可见（纯质检员专注于质检）
    canReport() {
      return this.isManagement || this.mobileView === 'WORKER' || this.mobileView === 'LEADER'
    },
    // 质检检验权限：仅质检员与管理层可见，普通加工工人与组长隐藏
    canQc() {
      return this.isQc
    },
    // 代报工权限：仅组长与管理层可见，普通加工工人与质检员隐藏
    canProxyReport() {
      return this.isLeader
    },
    // 款式BOM用料：全员开放
    canViewBom() {
      return true
    },
    userRoleClass() {
      if (this.isManagement) return 'role-purple'
      if (this.isQc) return 'role-orange'
      if (this.mobileView === 'LEADER') return 'role-cyan'
      return 'role-blue'
    }
  },
  onShow() {
    this.initUserProfile()
    this.fetchHeaderStats()
    this.fetchMessages()
  },
  async onPullDownRefresh() {
    await this.handleRefreshAll(true)
    uni.stopPullDownRefresh()
  },
  methods: {
    async handleRefreshAll(isPullDown = false) {
      this.initUserProfile()
      const p1 = this.fetchHeaderStats()
      const p2 = this.fetchMessages()
      await Promise.allSettled([p1, p2])
      if (!isPullDown) {
        uni.showToast({ title: '已刷新最新数据', icon: 'none' })
      }
    },
    initUserProfile() {
      const profile = appStorage.get('user_profile', null)
      if (profile) {
        this.userProfile = profile
        this.userRealName = profile.realName || profile.username || '员工'
        appStorage.set('username', profile.username || '')
        appStorage.set('real_name', profile.realName || profile.username || '')
        
        // 角色名称权威映射：依据 mobileView 和 admin 判断
        const view = ((profile.mobileView) || '').toUpperCase()
        if (profile.admin || profile.isAdmin === 1 || view === 'ADMIN') {
          this.userRoleName = '管理员'
        } else if (view === 'LEADER') {
          this.userRoleName = '组长'
        } else if (view === 'QC') {
          this.userRoleName = '质检员'
        } else if (view === 'MANAGER') {
          this.userRoleName = '车间主任'
        } else if (view === 'BOSS') {
          this.userRoleName = '管理层'
        } else if (view === 'WORKER') {
          this.userRoleName = '操作工'
        } else if (profile.roles && profile.roles.length > 0) {
          this.userRoleName = profile.roles[0].roleName
        } else {
          this.userRoleName = '操作工'
        }

        this.userTeamName = profile.teamName || profile.deptName || ''
      }
    },

    // 顶部速览按角色取数：管理层看经营看板，纯质检员看本人质检进度，其余看报工
    fetchHeaderStats() {
      if (this.isManagement) return this.fetchBossBoard()
      if (this.isQcWorker) return this.fetchQcTodaySummary()
      return this.fetchTodayStats()
    },

    async fetchQcTodaySummary() {
      try {
        const now = new Date()
        const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
        const res = await qcApi.getSummary({ mine: 1, startTime: today, endTime: today }).catch(() => null)
        if (res) {
          this.qcTodaySummary = {
            inspectBatchCount: Number(res.inspectBatchCount || 0),
            aiPendingCount: Number(res.aiPendingCount || 0)
          }
        }
      } catch (ignored) {}
    },

    async fetchTodayStats() {
      try {
        const res = await sewApi.getTodayStats().catch(() => null)
        if (res) {
          this.todayStats = {
            reportCount: Number(res.reportBundleCount ?? res.reportCount ?? 0),
            pieceCount: Number(res.reportQty ?? res.pieceCount ?? 0)
          }
        }
      } catch (ignored) {}
    },

    async fetchBossBoard() {
      try {
        const res = await boardApi.getBossBoard().catch(() => null)
        if (res) {
          this.bossBoard = {
            openOrderCount: res.openOrderCount || 0,
            todayOutputQty: res.todayOutputQty || 0,
            onTimeRate: res.onTimeRate !== null && res.onTimeRate !== undefined ? res.onTimeRate : 100,
            riskCount: res.riskCount || 0,
            delayedCount: res.delayedCount || 0,
            monthDueCount: res.monthDueCount || 0,
            monthDoneCount: res.monthDoneCount || 0,
            qualityRate: res.qualityRate !== null && res.qualityRate !== undefined ? res.qualityRate : 100,
            riskList: Array.isArray(res.riskList) ? res.riskList : []
          }
        }
      } catch (ignored) {}
    },

    async fetchMessages() {
      this.loadingMessages = true
      try {
        // 1. 获取未读统计
        const unread = await messageApi.getUnreadCount().catch(() => 0)
        this.unreadMsgCount = unread || 0

        // 2. 获取消息列表
        const params = {
          page: 1,
          size: 30,
          bizType: this.activeBizType || undefined,
          unreadOnly: this.unreadOnly || undefined
        }
        const res = await messageApi.getList(params).catch(() => null)
        this.messageList = res?.records || []
      } catch (e) {
        uni.showToast({ title: '加载消息失败', icon: 'none' })
      } finally {
        this.loadingMessages = false
      }
    },

    switchBizType(type) {
      this.activeBizType = type
      this.fetchMessages()
    },

    toggleUnreadOnly() {
      this.unreadOnly = !this.unreadOnly
      this.fetchMessages()
    },

    async handleSingleRead(msg) {
      try {
        await messageApi.markRead([msg.id])
        msg.isRead = 1
        if (this.unreadMsgCount > 0) this.unreadMsgCount--
        uni.showToast({ title: '已标为已读', icon: 'none' })
      } catch (e) {}
    },

    async handleReadAll() {
      try {
        await messageApi.markAllRead()
        uni.showToast({ title: '全部消息已读', icon: 'success' })
        this.unreadMsgCount = 0
        this.fetchMessages()
      } catch (e) {}
    },

    handleCardAction(msg) {
      if (msg.isRead === 0) {
        messageApi.markRead([msg.id]).catch(() => {})
        msg.isRead = 1
        if (this.unreadMsgCount > 0) this.unreadMsgCount--
      }

      // 根据业务类型及当前人员角色权限引导操作
      if (msg.bizType === 'QC_RECORD') {
        if (this.canQc) {
          uni.navigateTo({ url: '/pages/work/qc-inspection' })
        } else {
          uni.showToast({ title: '质检核验请由质检员操作', icon: 'none' })
        }
      } else if (msg.bizType === 'TEAM_PLAN') {
        if (this.canReport) {
          uni.navigateTo({ url: '/pages/work/scan-report' })
        } else {
          uni.showToast({ title: '通知已阅', icon: 'none' })
        }
      } else if (msg.bizType === 'BOM_CHANGE') {
        uni.navigateTo({ url: '/pages/bom/dosage' })
      } else if (msg.bizType === 'PRODUCT_CHANGE' || msg.bizType === 'KINGDEE_SYNC') {
        uni.navigateTo({ url: '/pages/product/detail' })
      } else {
        uni.showToast({ title: '已完成查阅', icon: 'none' })
      }
    },

    navigateTo(url) {
      uni.navigateTo({ url })
    },

    openBoardDetail(tab) {
      this.boardTab = tab || 'orders'
      this.boardModalVisible = true
    },

    closeAndNav(url) {
      this.boardModalVisible = false
      uni.navigateTo({ url })
    },

    jumpToUnreadNotices() {
      this.boardModalVisible = false
      this.focusUnreadMessages()
    },

    focusUnreadMessages() {
      this.activeBizType = ''
      this.unreadOnly = true
      this.fetchMessages()
      uni.pageScrollTo({ scrollTop: 360, duration: 280 })
      uni.showToast({ title: '已为您筛选待办通知', icon: 'none' })
    },

    handleLogout() {
      uni.showModal({
        title: '切换账号',
        content: '确定要退出当前账号并重新登录吗？',
        success: (res) => {
          if (res.confirm) {
            appStorage.remove('token')
            appStorage.remove('user_profile')
            appStorage.remove('username')
            appStorage.remove('real_name')
            uni.reLaunch({ url: '/pages/login/index' })
          }
        }
      })
    },

    getBizTagLabel(bizType) {
      switch (bizType) {
        case 'TEAM_PLAN': return '生产任务'
        case 'BOM_CHANGE': return 'BOM变更'
        case 'PRODUCT_CHANGE': return '款式变更'
        case 'QC_RECORD': return '质量检验'
        case 'KINGDEE_SYNC': return '金蝶同步'
        case 'DEV_DESIGN': return '研发设计'
        default: return '通知'
      }
    },

    getBizTagClass(bizType) {
      switch (bizType) {
        case 'TEAM_PLAN': return 'tag-blue'
        case 'BOM_CHANGE': return 'tag-cyan'
        case 'PRODUCT_CHANGE': return 'tag-pink'
        case 'QC_RECORD': return 'tag-orange'
        case 'KINGDEE_SYNC': return 'tag-green'
        case 'DEV_DESIGN': return 'tag-purple'
        default: return 'tag-gray'
      }
    },

    getActionBtnText(bizType) {
      switch (bizType) {
        case 'TEAM_PLAN': return this.canReport ? '去报工 ›' : '查看 ›'
        case 'BOM_CHANGE': return '看用料 ›'
        case 'PRODUCT_CHANGE': return '看款式 ›'
        case 'QC_RECORD': return this.canQc ? '去质检 ›' : '查看 ›'
        case 'KINGDEE_SYNC': return '查档案 ›'
        default: return '查看 ›'
      }
    },

    formatTime(timeStr) {
      if (!timeStr) return ''
      return timeStr.replace('T', ' ').substring(5, 16)
    }
  }
}
</script>

<style scoped>
.mobile-app-page {
  min-height: 100vh;
  background-color: #F4F6F9;
  padding-bottom: 60rpx;
}

/* 顶部个人名片卡 */
.user-profile-header {
  background: linear-gradient(135deg, #1890FF 0%, #0050B3 100%);
  padding: 40rpx 32rpx 32rpx 32rpx;
  color: #FFFFFF;
}

.user-info-row {
  display: flex;
  align-items: center;
}

.user-avatar-wrap {
  width: 90rpx;
  height: 90rpx;
  border-radius: 50%;
  background: #FFFFFF;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.1);
}

.user-avatar-text {
  font-size: 42rpx;
  font-weight: 700;
  color: #1890FF;
}

.user-meta {
  flex: 1;
}

.user-name-line {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.user-realname {
  font-size: 34rpx;
  font-weight: 700;
}

.user-role-badge {
  font-size: 20rpx;
  padding: 2rpx 14rpx;
  border-radius: 20rpx;
  font-weight: 500;
}

.role-blue { background: rgba(255, 255, 255, 0.25); color: #fff; }
.role-orange { background: #FF7D00; color: #fff; }
.role-cyan { background: #13C2C2; color: #fff; }
.role-purple { background: #722ED1; color: #fff; }

.user-team-text {
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.82);
  margin-top: 6rpx;
}

.user-action-group {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.refresh-top-btn {
  background: rgba(255, 255, 255, 0.22);
  border: 1rpx solid rgba(255, 255, 255, 0.45);
  padding: 8rpx 18rpx;
  border-radius: 30rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.refresh-top-text {
  font-size: 22rpx;
  color: #FFFFFF;
  font-weight: 500;
}

.logout-btn {
  background: rgba(255, 255, 255, 0.18);
  border: 1rpx solid rgba(255, 255, 255, 0.4);
  padding: 8rpx 20rpx;
  border-radius: 30rpx;
}

.logout-text {
  font-size: 22rpx;
  color: #FFFFFF;
}

/* 个人今日小计 */
.daily-summary-bar {
  margin-top: 30rpx;
  background: rgba(255, 255, 255, 0.14);
  border-radius: 16rpx;
  padding: 16rpx 20rpx;
  display: flex;
  align-items: center;
  justify-content: space-around;
}

.stat-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-num {
  font-size: 34rpx;
  font-weight: 700;
  color: #FFFFFF;
}

.stat-num.highlight {
  color: #FFD666;
}

.stat-label {
  font-size: 20rpx;
  color: rgba(255, 255, 255, 0.78);
  margin-top: 2rpx;
}

.stat-divider {
  width: 1rpx;
  height: 40rpx;
  background: rgba(255, 255, 255, 0.25);
}

/* 快捷金刚区 */
.action-grid-card {
  margin: 24rpx 32rpx;
  background: #FFFFFF;
  border-radius: 24rpx;
  padding: 28rpx 16rpx;
  display: flex;
  justify-content: space-around;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
}

.grid-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
}

.grid-icon-box {
  width: 96rpx;
  height: 96rpx;
  border-radius: 28rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12rpx;
}

.box-blue { background: #E6F7FF; }
.box-orange { background: #FFF7E6; }
.box-purple { background: #F9F0FF; }
.box-green { background: #F6FFED; }
.box-teal { background: #E8F6F3; }

.grid-icon {
  font-size: 46rpx;
}

.grid-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #1F2329;
}

.grid-desc {
  font-size: 19rpx;
  color: #8F959E;
  margin-top: 2rpx;
}

/* 消息待办中心 */
.msg-center-card {
  margin: 0 32rpx;
  background: #FFFFFF;
  border-radius: 24rpx;
  padding: 30rpx 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
}

.msg-center-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title-wrap {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.main-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1F2329;
}

.unread-pill {
  background: #FF4D4F;
  color: #FFFFFF;
  font-size: 20rpx;
  padding: 2rpx 12rpx;
  border-radius: 16rpx;
  font-weight: bold;
}

.header-actions {
  display: flex;
  gap: 16rpx;
}

.act-btn {
  font-size: 24rpx;
  color: #1890FF;
}

.act-btn.mark-all {
  color: #FF7D00;
}

/* 分类 Tab */
.type-scroll {
  white-space: nowrap;
  margin-top: 24rpx;
}

.type-tabs {
  display: inline-flex;
  gap: 16rpx;
}

.tab-chip {
  padding: 10rpx 24rpx;
  background: #F4F6F8;
  border-radius: 30rpx;
  border: 1rpx solid #E5E8EB;
}

.tab-chip.active {
  background: #E6F7FF;
  border-color: #1890FF;
}

.chip-txt {
  font-size: 24rpx;
  color: #646A73;
}

.tab-chip.active .chip-txt {
  color: #1890FF;
  font-weight: 600;
}

.sub-filter-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 20rpx;
  padding-bottom: 12rpx;
  border-bottom: 1rpx solid #F0F2F5;
}

.filter-tip {
  font-size: 21rpx;
  color: #8F959E;
}

.unread-toggle {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.check-box {
  width: 28rpx;
  height: 28rpx;
  border: 2rpx solid #C4C8D0;
  border-radius: 6rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.check-box.checked {
  background: #1890FF;
  border-color: #1890FF;
}

.check-tick {
  color: #FFFFFF;
  font-size: 20rpx;
}

.toggle-txt {
  font-size: 23rpx;
  color: #646A73;
}

/* 列表状态 */
.loading-box,
.empty-msg-box {
  padding: 80rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.loading-txt {
  font-size: 24rpx;
  color: #8F959E;
}

.empty-emoji {
  font-size: 64rpx;
}

.empty-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1F2329;
  margin-top: 16rpx;
}

.empty-sub {
  font-size: 22rpx;
  color: #8F959E;
  margin-top: 6rpx;
}

/* 消息卡片流 */
.message-card-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-top: 18rpx;
}

.msg-card-item {
  background: #FAFAFA;
  border: 2rpx solid #EAECEF;
  border-radius: 16rpx;
  padding: 20rpx;
  transition: all 0.2s;
}

.msg-card-item.unread {
  background: #F0F7FF;
  border-color: #BAE7FF;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.tag-wrap {
  display: flex;
  align-items: center;
  gap: 10rpx;
  flex: 1;
}

.biz-badge {
  font-size: 19rpx;
  padding: 2rpx 10rpx;
  border-radius: 6rpx;
  font-weight: 500;
}

.tag-blue { background: #1890FF; color: #FFFFFF; }
.tag-cyan { background: #13C2C2; color: #FFFFFF; }
.tag-pink { background: #EB2F96; color: #FFFFFF; }
.tag-orange { background: #FF7D00; color: #FFFFFF; }
.tag-green { background: #52C41A; color: #FFFFFF; }
.tag-purple { background: #722ED1; color: #FFFFFF; }
.tag-gray { background: #8F959E; color: #FFFFFF; }

.card-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #1F2329;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-time {
  font-size: 20rpx;
  color: #8F959E;
}

.card-content {
  margin-top: 10rpx;
}

.content-text {
  font-size: 24rpx;
  color: #4E5969;
  line-height: 1.5;
}

.card-footer {
  margin-top: 14rpx;
  padding-top: 10rpx;
  border-top: 1rpx dashed #E5E8EB;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-target {
  font-size: 20rpx;
  color: #8F959E;
}

.card-btns {
  display: flex;
  gap: 12rpx;
}

.btn-mark-read {
  height: 48rpx;
  line-height: 48rpx;
  padding: 0 16rpx;
  font-size: 22rpx;
  background: #FFFFFF;
  border: 1rpx solid #D9D9D9;
  border-radius: 24rpx;
  color: #595959;
}

.btn-process {
  height: 48rpx;
  line-height: 48rpx;
  padding: 0 20rpx;
  font-size: 22rpx;
  background: #1890FF;
  border-radius: 24rpx;
  color: #FFFFFF;
  border: none;
  font-weight: 500;
}

.btn-process:active {
  background: #096DD9;
}

.stat-clickable {
  padding: 6rpx 14rpx;
  border-radius: 12rpx;
  transition: background-color 0.15s ease, transform 0.12s ease;
}

.stat-clickable:active {
  background: rgba(255, 255, 255, 0.22);
  transform: scale(0.95);
}

/* 管理层概览下钻弹窗 */
.board-sheet-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(15, 23, 42, 0.48);
  z-index: 999;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.board-sheet-panel {
  width: 100%;
  max-height: 78vh;
  background: #FFFFFF;
  border-radius: 28rpx 28rpx 0 0;
  padding: 28rpx 28rpx calc(32rpx + env(safe-area-inset-bottom));
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}

.sheet-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.sheet-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #1D2129;
}

.sheet-close {
  width: 52rpx;
  height: 52rpx;
  border-radius: 50%;
  background: #F2F3F5;
  display: flex;
  align-items: center;
  justify-content: center;
}

.sheet-close-txt {
  font-size: 26rpx;
  color: #4E5969;
}

.sheet-tabs {
  display: flex;
  background: #F2F3F5;
  border-radius: 14rpx;
  padding: 6rpx;
  gap: 6rpx;
  margin-bottom: 24rpx;
}

.sheet-tab {
  flex: 1;
  text-align: center;
  padding: 12rpx 0;
  border-radius: 10rpx;
}

.sheet-tab.active {
  background: #FFFFFF;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.06);
}

.sheet-tab-txt {
  font-size: 24rpx;
  color: #4E5969;
  font-weight: 500;
}

.sheet-tab.active .sheet-tab-txt {
  color: #1890FF;
  font-weight: 700;
}

.sheet-body {
  flex: 1;
  max-height: 56vh;
}

.sheet-kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
  margin-bottom: 24rpx;
}

.sheet-kpi-grid.two-col {
  grid-template-columns: repeat(2, 1fr);
}

.sheet-kpi-box {
  background: #F7F8FA;
  border-radius: 16rpx;
  padding: 20rpx 12rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.sheet-kpi-box.warn {
  background: #FFF7E8;
}

.sheet-kpi-box.danger {
  background: #FFF2F0;
}

.sheet-kpi-box.success {
  background: #E8FFEA;
}

.kpi-val {
  font-size: 36rpx;
  font-weight: 700;
  color: #1D2129;
}

.sheet-kpi-box.warn .kpi-val {
  color: #D46B08;
}

.sheet-kpi-box.danger .kpi-val {
  color: #CF1322;
}

.sheet-kpi-box.success .kpi-val {
  color: #00B42A;
}

.kpi-lbl {
  font-size: 22rpx;
  color: #86909C;
  margin-top: 6rpx;
}

.sheet-sec-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #1D2129;
  margin-bottom: 14rpx;
}

.risk-list {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.risk-card {
  background: #F7F8FA;
  border-radius: 14rpx;
  padding: 18rpx 20rpx;
  border-left: 6rpx solid #FA8C16;
}

.risk-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.risk-bill {
  font-size: 26rpx;
  font-weight: 700;
  color: #1D2129;
}

.risk-tag {
  font-size: 20rpx;
  padding: 2rpx 12rpx;
  border-radius: 20rpx;
  background: #FFF2F0;
  color: #CF1322;
  font-weight: 500;
}

.risk-prod {
  font-size: 24rpx;
  color: #4E5969;
  display: block;
  margin-bottom: 8rpx;
}

.risk-meta {
  display: flex;
  justify-content: space-between;
  font-size: 22rpx;
  color: #86909C;
}

.sheet-empty {
  padding: 48rpx 0;
  text-align: center;
}

.sheet-empty-txt {
  font-size: 26rpx;
  color: #86909C;
}

.sheet-tip-box {
  background: #F0F5FF;
  border-radius: 12rpx;
  padding: 18rpx 20rpx;
  margin-bottom: 24rpx;
}

.sheet-tip-txt {
  font-size: 24rpx;
  color: #2F54EB;
  line-height: 1.5;
}

.sheet-action-bar {
  display: flex;
  gap: 16rpx;
  margin-top: 20rpx;
}

.sheet-primary-btn {
  flex: 1;
  height: 76rpx;
  line-height: 76rpx;
  border-radius: 38rpx;
  background: #1890FF;
  color: #FFFFFF;
  font-size: 26rpx;
  font-weight: 600;
  border: none;
}

.sheet-secondary-btn {
  flex: 1;
  height: 76rpx;
  line-height: 76rpx;
  border-radius: 38rpx;
  background: #F2F3F5;
  color: #1D2129;
  font-size: 26rpx;
  font-weight: 500;
  border: none;
}
</style>
