<template>
  <view class="proxy-report-page">
    <view class="app-viewport">

      <!-- 顶部导航 -->
      <view class="proxy-nav">
        <view class="nav-back-circle" @tap="navigateBack">
          <text class="back-arrow">‹</text>
        </view>
        <view class="nav-center">
          <text class="nav-title">现场代报工</text>
          <text class="nav-sub">组长 / 主管专用 · 为组员代录</text>
        </view>
        <view class="nav-placeholder"></view>
      </view>

      <!-- 代报工说明 -->
      <view class="proxy-hint-card">
        <text class="hint-icon">📌</text>
        <text class="hint-txt">代报工将把报工记账到所选员工名下，用于计件工资核算，系统会在备注中自动记录代报人。</text>
      </view>

      <!-- 步骤一：选择报工类型 -->
      <view class="step-card">
        <view class="step-title-row">
          <view class="step-no">1</view>
          <text class="step-title">选择报工类型</text>
        </view>
        <view class="type-grid">
          <view
            class="type-cell"
            :class="{ active: reportType === 'PROD' }"
            @tap="selectType('PROD')"
          >
            <text class="type-icon">⚡</text>
            <text class="type-name">生产工序报工</text>
            <text class="type-desc">扫码扎单 · 工序计件报工</text>
            <view class="type-check" v-if="reportType === 'PROD'">✓</view>
          </view>
          <view
            class="type-cell"
            :class="{ active: reportType === 'QC' }"
            @tap="selectType('QC')"
          >
            <text class="type-icon">🛡️</text>
            <text class="type-name">质检报工</text>
            <text class="type-desc">扫码扎单 · 检验判定记录</text>
            <view class="type-check" v-if="reportType === 'QC'">✓</view>
          </view>
        </view>
      </view>

      <!-- 步骤二：选择代报员工 -->
      <view class="step-card">
        <view class="step-title-row">
          <view class="step-no">2</view>
          <text class="step-title">选择代报员工（是谁）</text>
        </view>

        <view class="search-row">
          <text class="search-icon">🔍</text>
          <input
            class="search-input"
            v-model="keyword"
            :placeholder="reportType === 'QC' ? '搜索质检员姓名 / 工号' : '搜索员工姓名 / 工号'"
            placeholder-class="search-ph"
            @confirm="loadEmployees"
          />
          <view class="search-btn" @tap="loadEmployees">搜索</view>
        </view>

        <view class="employee-list">
          <view v-if="loading" class="empty-box">
            <text class="empty-txt">加载员工列表...</text>
          </view>
          <view v-else-if="employees.length === 0" class="empty-box">
            <text class="empty-icon">📂</text>
            <text class="empty-txt">{{ reportType === 'QC' ? '暂无质检人员，请先在部门管理中配置质检人员' : '暂无可选员工' }}</text>
          </view>
          <view
            v-for="emp in employees"
            :key="emp.id"
            class="employee-row"
            :class="{ selected: selectedEmployee && selectedEmployee.id === emp.id }"
            @tap="selectEmployee(emp)"
          >
            <view class="emp-avatar">
              <text class="emp-char">{{ (emp.realName || '员').substring(0, 1) }}</text>
            </view>
            <view class="emp-meta">
              <view class="emp-name-line">
                <text class="emp-name">{{ emp.realName }}</text>
                <text class="emp-dept-tag">{{ emp.deptName || '车间' }}</text>
              </view>
              <text class="emp-sub">{{ emp.displayText || emp.username || '' }}</text>
            </view>
            <view class="emp-check" :class="{ on: selectedEmployee && selectedEmployee.id === emp.id }">
              <text v-if="selectedEmployee && selectedEmployee.id === emp.id">✓</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 底部确认 -->
      <view class="proxy-bottom-bar">
        <view
          class="confirm-btn"
          :class="{ disabled: !selectedEmployee }"
          @tap="handleConfirm"
        >
          <text class="confirm-txt">
            {{ selectedEmployee ? `进入代报工 · 为【${selectedEmployee.realName}】代录` : '请先选择代报员工' }}
          </text>
        </view>
      </view>

    </view>
  </view>
</template>

<script>
import { teamApi, qcApi } from '../../api/index.js'

export default {
  data() {
    return {
      reportType: 'PROD',
      keyword: '',
      loading: false,
      employees: [],
      selectedEmployee: null
    }
  },

  onLoad() {
    this.loadEmployees()
  },

  methods: {
    navigateBack() {
      uni.navigateBack()
    },

    selectType(type) {
      if (this.reportType === type) return
      this.reportType = type
      this.selectedEmployee = null
      this.keyword = ''
      this.loadEmployees()
    },

    selectEmployee(emp) {
      this.selectedEmployee = emp
    },

    async loadEmployees() {
      this.loading = true
      try {
        if (this.reportType === 'PROD') {
          const res = await teamApi.getEmployees({
            page: 1,
            size: 50,
            keyword: this.keyword.trim() || undefined
          })
          this.employees = (res && res.records) || []
        } else {
          const res = await qcApi.getInspectors()
          const kw = this.keyword.trim()
          this.employees = (res || [])
            .map(m => ({
              id: m.userId,
              realName: m.realName,
              username: m.username,
              deptName: m.deptName,
              displayText: m.displayText
            }))
            .filter(e => !kw || (e.realName || '').includes(kw) || (e.username || '').includes(kw))
        }
      } catch (e) {
        console.error('加载员工列表异常:', e)
        this.employees = []
      } finally {
        this.loading = false
      }
    },

    handleConfirm() {
      if (!this.selectedEmployee) {
        uni.showToast({ title: '请选择代报员工', icon: 'none' })
        return
      }
      const id = this.selectedEmployee.id
      const name = encodeURIComponent(this.selectedEmployee.realName || '')
      const target = this.reportType === 'QC' ? '/pages/work/qc-inspection' : '/pages/work/scan-report'
      uni.navigateTo({
        url: `${target}?proxyId=${id}&proxyName=${name}`
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.proxy-report-page {
  min-height: 100vh;
  background-color: #EEF1F5;
  display: flex;
  justify-content: center;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
}

.app-viewport {
  width: 100%;
  max-width: 480px;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
  padding: 24rpx 20rpx 160rpx;
}

/* 导航 */
.proxy-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 0 8rpx;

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

    .nav-title { font-size: 30rpx; font-weight: 800; color: #1B2129; }
    .nav-sub { font-size: 22rpx; color: #56616F; margin-top: 4rpx; }
  }

  .nav-placeholder { width: 68rpx; }
}

/* 说明卡 */
.proxy-hint-card {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 18rpx 20rpx;
  display: flex;
  align-items: flex-start;
  gap: 12rpx;

  .hint-icon { font-size: 26rpx; margin-top: 2rpx; }
  .hint-txt { flex: 1; font-size: 22rpx; color: #56616F; line-height: 1.6; }
}

/* 步骤卡 */
.step-card {
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 24rpx;
  padding: 22rpx;
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.step-title-row {
  display: flex;
  align-items: center;
  gap: 12rpx;

  .step-no {
    width: 36rpx;
    height: 36rpx;
    border-radius: 50%;
    background: #2148E0;
    color: #FFFFFF;
    font-size: 21rpx;
    font-weight: 800;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .step-title { font-size: 26rpx; font-weight: 700; color: #1B2129; }
}

/* 报工类型 */
.type-grid {
  display: flex;
  gap: 16rpx;

  .type-cell {
    flex: 1;
    background: #EEF1F5;
    border: 3rpx solid #DDE3EA;
    border-radius: 12rpx;
    padding: 24rpx 16rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8rpx;
    position: relative;

    &.active {
      background: #2148E0;
      border-color: #2148E0;

      .type-name, .type-desc { color: #FFFFFF; }
    }

    .type-icon { font-size: 44rpx; }
    .type-name { font-size: 25rpx; font-weight: 700; color: #1B2129; }
    .type-desc { font-size: 19rpx; color: #56616F; text-align: center; }

    .type-check {
      position: absolute;
      top: 10rpx;
      right: 12rpx;
      width: 32rpx;
      height: 32rpx;
      border-radius: 50%;
      background: #FFFFFF;
      color: #2148E0;
      font-size: 19rpx;
      display: flex;
      align-items: center;
      justify-content: center;
    }
  }
}

/* 搜索 */
.search-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 12rpx 16rpx;

  .search-icon { font-size: 24rpx; }

  .search-input {
    flex: 1;
    font-size: 25rpx;
    color: #1B2129;
  }

  .search-btn {
    font-size: 21rpx;
    color: #2148E0;
    font-weight: 700;
    padding: 4rpx 10rpx;
  }
}

.search-ph { color: #56616F; }

/* 员工列表 */
.employee-list {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
  max-height: 520rpx;
  overflow-y: auto;
}

.empty-box {
  padding: 40rpx 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;

  .empty-icon { font-size: 40rpx; }
  .empty-txt { font-size: 22rpx; color: #56616F; text-align: center; }
}

.employee-row {
  display: flex;
  align-items: center;
  gap: 16rpx;
  background: #FFFFFF;
  border: 3rpx solid #DDE3EA;
  border-radius: 12rpx;
  padding: 16rpx 18rpx;

  &.selected {
    border-color: #2148E0;
    background: #EEF1F5;
  }

  .emp-avatar {
    width: 72rpx;
    height: 72rpx;
    border-radius: 50%;
    background: #EEF1F5;
    border: 3rpx solid #DDE3EA;
    display: flex;
    align-items: center;
    justify-content: center;

    .emp-char { font-size: 28rpx; font-weight: 700; color: #2148E0; }
  }

  .emp-meta {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 4rpx;

    .emp-name-line {
      display: flex;
      align-items: center;
      gap: 10rpx;

      .emp-name { font-size: 26rpx; font-weight: 700; color: #1B2129; }

      .emp-dept-tag {
        font-size: 18rpx;
        background: #EEF1F5;
        color: #56616F;
        padding: 2rpx 10rpx;
        border-radius: 6rpx;
      }
    }

    .emp-sub { font-size: 20rpx; color: #56616F; }
  }

  .emp-check {
    width: 40rpx;
    height: 40rpx;
    border-radius: 50%;
    border: 3rpx solid #DDE3EA;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #FFFFFF;
    font-size: 22rpx;

    &.on {
      background: #2148E0;
      border-color: #2148E0;
    }
  }
}

/* 底部确认 */
.proxy-bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #FFFFFF;
  padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  display: flex;
  justify-content: center;
  border-top: 3rpx solid #DDE3EA;

  .confirm-btn {
    width: 100%;
    max-width: 480px;
    height: 88rpx;
    background: #2148E0;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;

    &.disabled {
      background: #DDE3EA;

      .confirm-txt { color: #56616F; }
    }

    .confirm-txt { font-size: 27rpx; font-weight: 700; color: #FFFFFF; }
  }
}

@media screen and (min-width: 768px) {
  .app-viewport {
    max-width: 720px;
  }

  .type-grid .type-cell {
    padding: 32rpx 20rpx;
  }
}
</style>
