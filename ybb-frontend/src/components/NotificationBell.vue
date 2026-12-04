<template>
  <div class="notify-bell-wrap">
    <a-popover
      v-model:popup-visible="visible"
      trigger="click"
      position="br"
      content-class="notify-popover-content"
    >
      <button type="button" class="bell-btn" title="业务消息与待办通知" @click="loadData">
        <span class="bell-icon">🔔</span>
        <span v-if="unreadCount > 0" class="custom-badge-num">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
      </button>

      <template #content>
        <div class="notify-panel">
          <div class="panel-header">
            <div class="panel-title">
              <span>系统业务通知</span>
              <a-tag v-if="unreadCount > 0" color="orangered" size="small">{{ unreadCount }} 条未读</a-tag>
            </div>
            <div class="panel-actions">
              <a-button
                v-if="unreadCount > 0"
                type="text"
                size="mini"
                :loading="marking"
                @click="handleMarkAllRead"
              >
                全部已读
              </a-button>
              <a-button type="text" size="mini" @click="loadData">
                刷新
              </a-button>
            </div>
          </div>

          <div class="filter-bar">
            <a-radio-group v-model="filterType" type="button" size="mini" @change="loadData">
              <a-radio value="all">全部</a-radio>
              <a-radio value="unread">仅未读</a-radio>
            </a-radio-group>
          </div>

          <div class="message-list" :class="{ empty: list.length === 0 }">
            <a-spin :loading="loading" style="width: 100%;">
              <div v-if="list.length === 0 && !loading" class="empty-tip">
                <span>暂无{{ filterType === 'unread' ? '未读' : '' }}业务消息</span>
              </div>
              <div
                v-for="item in list"
                :key="item.id"
                class="message-card"
                :class="{ unread: item.isRead === 0 }"
                @click="handleClickItem(item)"
              >
                <div class="msg-header">
                  <a-tag :color="getBizTagColor(item.bizType)" size="small">
                    {{ getBizTagLabel(item.bizType) }}
                  </a-tag>
                  <span class="msg-title">{{ item.title }}</span>
                  <span v-if="item.isRead === 0" class="unread-dot" title="未读"></span>
                </div>
                <div class="msg-content">{{ item.content }}</div>
                <div class="msg-footer">
                  <span class="msg-target" v-if="item.targetName">接收对象: {{ item.targetName }}</span>
                  <span class="msg-time">{{ formatTime(item.createdTime) }}</span>
                </div>
              </div>
            </a-spin>
          </div>

          <div class="popover-footer">
            <a-button type="text" size="small" long class="all-msg-btn" @click="goToMessageCenter">
              进入通知中心（查看完整历史） →
            </a-button>
          </div>
        </div>
      </template>
    </a-popover>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import {
  fetchUserMessages,
  fetchUnreadCount,
  markMessagesAsRead,
  markAllMessagesAsRead
} from '@/api/message'
import { enumLabel, enumTone } from '@/utils/enums'

const router = useRouter()
const visible = ref(false)
const loading = ref(false)
const marking = ref(false)
const unreadCount = ref(0)
const list = ref([])
const filterType = ref('all') // 'all' | 'unread'

let timer = null

function getBizTagColor(bizType) {
  return enumTone('bizType', bizType)
}

function getBizTagLabel(bizType) {
  return enumLabel('bizType', bizType, '业务流转')
}

function goToMessageCenter() {
  visible.value = false
  router.push('/app/system/message')
}

function formatTime(str) {
  if (!str) return ''
  return str.replace('T', ' ').substring(0, 16)
}

async function refreshUnread() {
  try {
    const count = await fetchUnreadCount()
    unreadCount.value = Number(count) || 0
  } catch (e) {
    // 静默忽略轮询异常
  }
}

async function loadData() {
  loading.value = true
  try {
    const [countRes, pageRes] = await Promise.all([
      fetchUnreadCount(),
      fetchUserMessages({
        page: 1,
        size: 20,
        unreadOnly: filterType.value === 'unread' ? true : undefined
      })
    ])
    unreadCount.value = countRes || 0
    list.value = pageRes?.records || []
  } catch (e) {
    Message.error(e.message || '加载消息失败')
  } finally {
    loading.value = false
  }
}

async function handleMarkAllRead() {
  marking.value = true
  try {
    await markAllMessagesAsRead()
    Message.success('已全部标记为已读')
    await loadData()
  } catch (e) {
    Message.error(e.message || '标记失败')
  } finally {
    marking.value = false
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

async function handleClickItem(item) {
  // 1. 若未读则置为已读
  if (item.isRead === 0) {
    item.isRead = 1
    if (unreadCount.value > 0) unreadCount.value--
    markMessagesAsRead([item.id]).catch(() => {})
  }

  // 2. 跳转路由
  const targetPath = normalizeRoutePath(item.routePath)
  if (targetPath) {
    visible.value = false
    router.push(targetPath)
  }
}

onMounted(() => {
  refreshUnread()
  // 每 30 秒轮询一次未读数
  timer = setInterval(refreshUnread, 30000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.notify-bell-wrap {
  display: flex;
  align-items: center;
}

.bell-btn {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  border: 1px solid var(--color-border-2, #e5e6eb);
  background: var(--color-bg-2, #ffffff);
  cursor: pointer;
  transition: all 0.2s;
}

.custom-badge-num {
  position: absolute;
  top: -6px;
  right: -6px;
  background: #f53f3f;
  color: #ffffff;
  font-size: 11px;
  font-weight: 700;
  min-width: 18px;
  height: 18px;
  line-height: 18px;
  text-align: center;
  border-radius: 9px;
  padding: 0 4px;
  box-shadow: 0 0 0 2px var(--color-bg-2, #ffffff);
  z-index: 9;
  pointer-events: none;
}

.bell-btn:hover {
  background: var(--color-fill-2, #f2f3f5);
  border-color: var(--color-primary-light-2, #94bfff);
}

.bell-icon {
  font-size: 16px;
}

.notify-panel {
  width: 360px;
  display: flex;
  flex-direction: column;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--color-border-2, #e5e6eb);
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 14px;
  color: var(--color-text-1, #1d2129);
}

.filter-bar {
  padding: 8px 0;
  display: flex;
  justify-content: flex-end;
}

.message-list {
  max-height: 380px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.empty-tip {
  padding: 32px 0;
  text-align: center;
  color: var(--color-text-4, #c9cdd4);
  font-size: 13px;
}

.message-card {
  padding: 10px 12px;
  border-radius: 6px;
  border: 1px solid var(--color-border-2, #e5e6eb);
  background: var(--color-bg-2, #ffffff);
  cursor: pointer;
  transition: all 0.15s ease-in-out;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.message-card:hover {
  border-color: var(--color-primary-light-3, #b4d3ff);
  background: var(--color-fill-1, #f7f8fa);
}

.message-card.unread {
  background: var(--color-primary-light-1, #f0f7ff);
  border-color: var(--color-primary-light-2, #c9e0ff);
}

.msg-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.msg-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1, #1d2129);
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unread-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #f53f3f;
}

.msg-content {
  font-size: 12px;
  color: var(--color-text-2, #4e5969);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.msg-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  color: var(--color-text-4, #86909c);
  margin-top: 2px;
}

.popover-footer {
  border-top: 1px solid var(--color-neutral-3, #e5e6eb);
  padding: 8px 12px;
  background: var(--color-bg-2, #fff);
  text-align: center;
}

.all-msg-btn {
  color: #165dff;
  font-weight: 500;
  font-size: 13px;
}

.all-msg-btn:hover {
  background-color: var(--color-fill-2, #f2f3f5);
}
</style>
