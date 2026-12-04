<template>
  <div class="message-center-page">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">系统业务通知中心</h2>
        <p class="page-desc">聚合展示生产任务下发、质检待办、金蝶同步及研发变动等系统内部业务流转提醒。</p>
      </div>
      <div class="header-right">
        <a-space>
          <a-button type="outline" :loading="loading" @click="loadData">
            <template #icon><icon-refresh /></template>
            刷新
          </a-button>
          <a-button type="primary" status="warning" :disabled="unreadTotal === 0" @click="handleReadAll">
            <template #icon><icon-check /></template>
            全部标为已读
          </a-button>
        </a-space>
      </div>
    </div>

    <!-- 筛选面板 -->
    <a-card class="filter-card" :bordered="false">
      <div class="filter-wrapper">
        <div class="type-tabs">
          <a-radio-group v-model="activeBizType" type="button" size="large" @change="onTypeChange">
            <a-radio value="">全部类型 ({{ total }})</a-radio>
            <a-radio value="TEAM_PLAN">
              <span class="tab-label"><span class="dot dot-blue" />生产任务</span>
            </a-radio>
            <a-radio value="BOM_CHANGE">
              <span class="tab-label"><span class="dot dot-cyan" />BOM变更</span>
            </a-radio>
            <a-radio value="PRODUCT_CHANGE">
              <span class="tab-label"><span class="dot dot-magenta" />款式变更</span>
            </a-radio>
            <a-radio value="QC_RECORD">
              <span class="tab-label"><span class="dot dot-orange" />质量检验</span>
            </a-radio>
            <a-radio value="KINGDEE_SYNC">
              <span class="tab-label"><span class="dot dot-green" />金蝶同步</span>
            </a-radio>
            <a-radio value="DEV_DESIGN">
              <span class="tab-label"><span class="dot dot-purple" />研发设计</span>
            </a-radio>
          </a-radio-group>
        </div>

        <div class="filter-extra">
          <a-space size="medium">
            <span class="switch-label">仅看未读</span>
            <a-switch v-model="unreadOnly" @change="onUnreadOnlyChange" />
          </a-space>
        </div>
      </div>
    </a-card>

    <!-- 消息列表区 -->
    <a-card class="list-card" :bordered="false">
      <a-spin :loading="loading" style="width: 100%">
        <div v-if="messages.length === 0" class="empty-state">
          <a-empty description="暂无符合条件的业务消息通知" />
        </div>

        <div v-else class="message-list">
          <div
            v-for="msg in messages"
            :key="msg.id"
            :class="['message-item', { 'is-unread': msg.isRead === 0 }]"
            @click="handleViewDetail(msg)"
          >
            <!-- 状态竖条 -->
            <div class="status-indicator" :class="{ unread: msg.isRead === 0 }" />

            <div class="item-main">
              <div class="item-header">
                <div class="title-row">
                  <a-tag :color="getTypeTagColor(msg.bizType)" size="small" class="type-tag">
                    {{ getTypeLabel(msg.bizType) }}
                  </a-tag>
                  <span class="msg-title">{{ msg.title }}</span>
                  <span v-if="msg.isRead === 0" class="unread-badge">未读</span>
                </div>
                <div class="time-text">{{ msg.createdTime }}</div>
              </div>

              <div class="item-content">
                {{ msg.content }}
              </div>

              <div class="item-footer">
                <div class="meta-info">
                  <span v-if="msg.targetName" class="meta-item">
                    接收对象：<strong>{{ msg.targetName }}</strong>
                    <span v-if="msg.targetType === 'TEAM'" class="team-sub">（班组）</span>
                  </span>
                  <span v-if="msg.senderName" class="meta-item">
                    发起方：{{ msg.senderName }}
                  </span>
                </div>

                <div class="item-actions" @click.stop>
                  <a-button
                    v-if="msg.routePath"
                    type="text"
                    size="small"
                    class="action-btn action-jump"
                    @click="handleViewDetail(msg)"
                  >
                    <template #icon><icon-link /></template>
                    查看单据
                  </a-button>
                  <a-button
                    v-if="msg.isRead === 0"
                    type="text"
                    size="small"
                    class="action-btn"
                    @click="handleMarkRead(msg)"
                  >
                    标为已读
                  </a-button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <div v-if="total > 0" class="pagination-wrapper">
          <a-pagination
            :total="total"
            :current="page"
            :page-size="size"
            :page-size-options="[10, 20, 50]"
            show-total
            show-page-size
            @change="onPageChange"
            @page-size-change="onPageSizeChange"
          />
        </div>
      </a-spin>
    </a-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import {
  IconRefresh,
  IconCheck,
  IconLink
} from '@arco-design/web-vue/es/icon'
import { enumLabel, enumTone } from '@/utils/enums'
import {
  fetchUserMessages,
  fetchUnreadCount,
  markMessagesAsRead,
  markAllMessagesAsRead
} from '@/api/message'

const router = useRouter()

const loading = ref(false)
const messages = ref([])
const total = ref(0)
const unreadTotal = ref(0)
const page = ref(1)
const size = ref(10)
const activeBizType = ref('')
const unreadOnly = ref(false)

onMounted(() => {
  loadData()
  loadUnreadCount()
})

async function loadData() {
  loading.value = true
  try {
    const res = await fetchUserMessages({
      page: page.value,
      size: size.value,
      bizType: activeBizType.value || undefined,
      unreadOnly: unreadOnly.value || undefined
    })
    messages.value = res.records || []
    total.value = res.total || 0
  } catch (e) {
    Message.error(e.message || '加载消息失败')
  } finally {
    loading.value = false
  }
}

async function loadUnreadCount() {
  try {
    const res = await fetchUnreadCount()
    unreadTotal.value = res || 0
  } catch (ignored) {}
}

function onTypeChange() {
  page.value = 1
  loadData()
}

function onUnreadOnlyChange() {
  page.value = 1
  loadData()
}

function onPageChange(newPage) {
  page.value = newPage
  loadData()
}

function onPageSizeChange(newSize) {
  size.value = newSize
  page.value = 1
  loadData()
}

async function handleMarkRead(msg) {
  try {
    await markMessagesAsRead([msg.id])
    msg.isRead = 1
    if (unreadTotal.value > 0) {
      unreadTotal.value--
    }
    Message.success('已标为已读')
  } catch (e) {
    Message.error(e.message || '操作失败')
  }
}

async function handleReadAll() {
  try {
    await markAllMessagesAsRead()
    Message.success('全部消息已标为已读')
    unreadTotal.value = 0
    loadData()
  } catch (e) {
    Message.error(e.message || '操作失败')
  }
}

function normalizeRoutePath(path) {
  if (!path) return ''
  if (path.startsWith('/basicdata/bom')) {
    return path.replace('/basicdata/bom', '/app/master/bom')
  }
  if (path.startsWith('/basicdata/product')) {
    return path.replace('/basicdata/product', '/app/master/product')
  }
  return path
}

async function handleViewDetail(msg) {
  if (msg.isRead === 0) {
    try {
      await markMessagesAsRead([msg.id])
      msg.isRead = 1
      if (unreadTotal.value > 0) {
        unreadTotal.value--
      }
    } catch (ignored) {}
  }

  const targetPath = normalizeRoutePath(msg.routePath)
  if (targetPath) {
    router.push(targetPath)
  }
}

function getTypeLabel(bizType) {
  return enumLabel('bizType', bizType, '系统通知')
}

function getTypeTagColor(bizType) {
  return enumTone('bizType', bizType)
}
</script>

<style scoped>
.message-center-page {
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background-color: var(--color-fill-2);
  height: 100%;
  min-height: 0;
  overflow: hidden;
  box-sizing: border-box;
}

.page-header {
  flex: none;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-1);
}

.page-desc {
  margin: 4px 0 0 0;
  font-size: 13px;
  color: var(--color-text-3);
}

.filter-card {
  flex: none;
  border-radius: 8px;
}

.filter-wrapper {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  display: inline-block;
}

.dot-blue { background-color: #165dff; }
.dot-cyan { background-color: #14c9c9; }
.dot-magenta { background-color: #eb2f96; }
.dot-orange { background-color: #ff7d00; }
.dot-green { background-color: #00b42a; }
.dot-purple { background-color: #722ed1; }

.switch-label {
  font-size: 14px;
  color: var(--color-text-2);
}

.list-card {
  border-radius: 8px;
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.list-card :deep(.arco-card-body) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 16px 20px 12px;
  overflow: hidden;
}

.list-card :deep(.arco-spin) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

.list-card :deep(.arco-spin-children) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

.empty-state {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px 0;
}

.message-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-right: 6px;
}

.message-item {
  position: relative;
  display: flex;
  flex-shrink: 0;
  min-height: 110px;
  border: 1px solid var(--color-neutral-3);
  border-radius: 8px;
  background: var(--color-bg-2);
  transition: all 0.2s cubic-bezier(0.34, 0.69, 0.1, 1);
  overflow: hidden;
  cursor: pointer;
}

.message-item:hover {
  border-color: #165dff;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  transform: translateY(-1px);
}

.status-indicator {
  width: 4px;
  background: transparent;
  flex-shrink: 0;
}

.status-indicator.unread {
  background: #165dff;
}

.item-main {
  flex: 1;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.type-tag {
  font-weight: 500;
}

.msg-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
}

.message-item.is-unread .msg-title {
  color: #1d2129;
}

.unread-badge {
  font-size: 11px;
  background-color: #ff4d4f;
  color: #fff;
  padding: 1px 6px;
  border-radius: 10px;
  font-weight: 500;
  line-height: 16px;
}

.time-text {
  font-size: 12px;
  color: var(--color-text-4);
}

.item-content {
  font-size: 13.5px;
  color: var(--color-text-2);
  line-height: 1.6;
}

.item-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 4px;
  padding-top: 8px;
  border-top: 1px dashed var(--color-neutral-3);
}

.meta-info {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--color-text-3);
}

.team-sub {
  color: var(--color-text-4);
}

.item-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.action-btn {
  font-size: 13px !important;
  color: var(--color-text-3);
  height: 28px !important;
  line-height: 28px !important;
  padding: 0 8px !important;
  display: inline-flex !important;
  align-items: center !important;
}

.action-btn:hover {
  color: #165dff;
}

.action-jump {
  color: #165dff !important;
  font-weight: 500;
}

.pagination-wrapper {
  flex: none;
  display: flex;
  justify-content: flex-end;
  padding: 12px 0 0;
  margin-top: 8px;
  border-top: 1px solid var(--color-border-1, #f2f3f5);
  background: var(--color-bg-2, #ffffff);
}
</style>
