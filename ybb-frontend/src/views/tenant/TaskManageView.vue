<template>
  <PageLayout>
    <template #toolbar>
      <a-tabs v-model:active-key="activeTab" type="line" class="page-tabs" @change="handleTabChange">
        <a-tab-pane key="tasks" title="任务管理" />
        <a-tab-pane key="logs" title="执行记录" />
      </a-tabs>
    </template>

    <div class="page-content">
      <!-- 任务管理 -->
      <div v-show="activeTab === 'tasks'" class="tab-panel">
        <div class="filter-bar">
          <a-input
            v-model="taskQuery.keyword"
            placeholder="搜索任务名称 / 说明"
            allow-clear
            style="width: 240px"
            @press-enter="searchTasks"
          >
            <template #prefix><icon-search /></template>
          </a-input>
          <a-select v-model="taskQuery.enabled" placeholder="全部状态" style="width: 140px" @change="searchTasks">
            <a-option value="">全部状态</a-option>
            <a-option :value="1">已启用</a-option>
            <a-option :value="0">已停用</a-option>
          </a-select>
          <a-button type="primary" @click="searchTasks">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-button @click="resetTaskFilter">
            <template #icon><icon-refresh /></template>重置
          </a-button>
        </div>

        <div ref="taskTableWrap" class="table-wrap">
          <a-table
            :data="tasks"
            :loading="taskLoading"
            :pagination="false"
            row-key="id"
            :scroll="{ x: 1050, y: taskTableHeight }"
          >
            <template #columns>
              <a-table-column title="任务名称" :width="250">
                <template #cell="{ record }">
                  <div class="task-name-cell">
                    <span class="task-icon">{{ syncTypeIcon(record.syncType) }}</span>
                    <div class="task-name-text">
                      <span class="task-name">{{ record.taskName }}</span>
                      <span class="task-desc">{{ record.description || '-' }}</span>
                    </div>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="同步对象" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag :color="record.syncType === 'BOM' ? 'purple' : 'arcoblue'" size="small">
                    {{ syncTypeLabel(record.syncType) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="每日执行时间" :width="130" align="center">
                <template #cell="{ record }">
                  <span class="mono bold">{{ record.scheduleTime }}</span>
                </template>
              </a-table-column>
              <a-table-column title="下次执行" :width="170">
                <template #cell="{ record }">
                  <span class="text-muted">
                    {{ record.enabled === 1 ? formatTime(record.nextRunTime) : '已停用' }}
                  </span>
                </template>
              </a-table-column>
              <a-table-column title="同步模式" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag :color="record.syncMode === 'FULL' ? 'orange' : 'green'" size="small">
                    {{ modeLabel(record.syncMode) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="启用" :width="90" align="center">
                <template #cell="{ record }">
                  <a-switch
                    :model-value="record.enabled === 1"
                    :loading="record._toggling"
                    @change="(value) => toggleEnabled(record, value)"
                  />
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="190" align="center" fixed="right">
                <template #cell="{ record }">
                  <div class="op-cell">
                    <a-dropdown trigger="click" position="br" @select="(mode) => handleRun(record, mode)">
                      <a-button type="text" size="small">
                        <template #icon><icon-play-arrow /></template>执行一次
                        <icon-down class="dropdown-arrow" />
                      </a-button>
                      <template #content>
                        <a-doption value="INCREMENTAL">
                          <span class="op-item"><icon-swap />增量执行</span>
                        </a-doption>
                        <a-doption value="FULL">
                          <span class="op-item"><icon-sync />全量执行</span>
                        </a-doption>
                      </template>
                    </a-dropdown>
                    <a-button type="text" size="small" @click="openConfig(record)">
                      <template #icon><icon-settings /></template>配置
                    </a-button>
                  </div>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>

      <!-- 执行记录 -->
      <div v-show="activeTab === 'logs'" class="tab-panel">
        <div class="filter-bar">
          <a-select v-model="logQuery.taskId" placeholder="全部任务" allow-clear style="width: 160px" @change="searchLogs">
            <a-option v-for="item in taskOptions" :key="item.id" :value="item.id">{{ item.taskName }}</a-option>
          </a-select>
          <a-select v-model="logQuery.status" placeholder="全部状态" allow-clear style="width: 140px" @change="searchLogs">
            <a-option value="SUCCESS">成功</a-option>
            <a-option value="PARTIAL">部分成功</a-option>
            <a-option value="FAILED">失败</a-option>
          </a-select>
          <a-select
            v-model="logQuery.triggerType"
            placeholder="全部触发方式"
            allow-clear
            style="width: 160px"
            @change="searchLogs"
          >
            <a-option value="AUTO">定时</a-option>
            <a-option value="TASK">任务触发</a-option>
            <a-option value="MANUAL">页面手动</a-option>
            <a-option value="STARTUP">服务启动</a-option>
          </a-select>
          <a-button type="primary" :loading="logLoading" @click="searchLogs">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-button @click="resetLogFilter">
            <template #icon><icon-refresh /></template>重置
          </a-button>
        </div>

        <div ref="logTableWrap" class="table-wrap">
          <a-table
            :data="logRows"
            :loading="logLoading"
            :pagination="false"
            row-key="id"
            :scroll="{ x: 1180, y: logTableHeight }"
          >
            <template #columns>
              <a-table-column title="任务" :width="140">
                <template #cell="{ record }">
                  <span>{{ syncTypeLabel(record.syncType) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="开始时间" :width="170">
                <template #cell="{ record }">
                  <span class="text-muted">{{ formatTime(record.startTime) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="触发方式" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag size="small" :color="record.triggerType === 'AUTO' ? 'blue' : 'gray'">
                    {{ triggerLabel(record.triggerType) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="同步模式" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag size="small" :color="record.syncMode === 'FULL' ? 'orange' : 'green'">
                    {{ modeLabel(record.syncMode) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="状态" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag :color="runStatusColor(record.status)" size="small">
                    {{ runStatusLabel(record.status) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="成功 / 总数" :width="120" align="center">
                <template #cell="{ record }">
                  <span class="mono">{{ record.successCount }} / {{ record.totalCount }}</span>
                </template>
              </a-table-column>
              <a-table-column title="失败" :width="90" align="center">
                <template #cell="{ record }">
                  <span :class="record.failCount > 0 ? 'fail-count' : 'text-muted'">{{ record.failCount }}</span>
                </template>
              </a-table-column>
              <a-table-column title="耗时" :width="110" align="right">
                <template #cell="{ record }">
                  <span class="text-muted">{{ formatCost(record.costMs) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="结果摘要" :width="240">
                <template #cell="{ record }">
                  <a-tooltip :content="record.responseSummary || '-'" position="top" :disabled="!record.responseSummary">
                    <span class="message-text">{{ record.responseSummary || '-' }}</span>
                  </a-tooltip>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>
    </div>

    <template #footer>
      <a-pagination
        v-if="activeTab === 'tasks'"
        :total="taskTotal"
        :current="taskQuery.page"
        :page-size="taskQuery.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handleTaskPageChange"
        @page-size-change="handleTaskPageSizeChange"
      />
      <a-pagination
        v-else
        :total="logTotal"
        :current="logQuery.page"
        :page-size="logQuery.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handleLogPageChange"
        @page-size-change="handleLogPageSizeChange"
      />
    </template>

    <!-- 任务配置 -->
    <a-modal
      v-model:visible="configVisible"
      title="任务配置"
      width="520px"
      :on-before-ok="saveConfig"
      :ok-loading="configSaving"
      :mask-closable="false"
      unmount-on-close
    >
      <a-form :model="configForm" layout="vertical">
        <a-form-item label="任务名称">
          <a-input :model-value="configForm.taskName" disabled />
        </a-form-item>
        <a-form-item>
          <template #label>
            <span class="form-label">
              每日执行时间
              <a-tooltip content="按服务器时间（Asia/Shanghai）每天执行一次" position="top">
                <icon-question-circle class="hint-icon" />
              </a-tooltip>
            </span>
          </template>
          <a-time-picker
            v-model="configForm.scheduleTime"
            format="HH:mm"
            :disable-confirm="true"
            placeholder="请选择每天执行时间"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item>
          <template #label>
            <span class="form-label">
              同步模式
              <a-tooltip
                content="全量同步会拉取金蝶全部数据并做删除对账；增量同步只拉取上次同步后变更的数据，执行更快"
                position="top"
              >
                <icon-question-circle class="hint-icon" />
              </a-tooltip>
            </span>
          </template>
          <a-radio-group v-model="configForm.syncMode" type="button">
            <a-radio value="INCREMENTAL">增量同步</a-radio>
            <a-radio value="FULL">全量同步</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item>
          <template #label>
            <span class="form-label">
              任务状态
              <a-tooltip content="停用后不参与每日定时调度" position="top">
                <icon-question-circle class="hint-icon" />
              </a-tooltip>
            </span>
          </template>
          <div class="switch-row">
            <a-switch v-model="configForm.enabled" />
            <span class="switch-label">{{ configForm.enabled ? '启用' : '停用' }}</span>
          </div>
        </a-form-item>
        <a-form-item>
          <template #label>
            <span class="form-label">
              启动时执行
              <a-tooltip content="服务启动后自动执行一次，用于快速校准数据" position="top">
                <icon-question-circle class="hint-icon" />
              </a-tooltip>
            </span>
          </template>
          <div class="switch-row">
            <a-switch v-model="configForm.runOnStartup" />
            <span class="switch-label">{{ configForm.runOnStartup ? '开启' : '关闭' }}</span>
          </div>
        </a-form-item>
      </a-form>
    </a-modal>
  </PageLayout>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import {
  IconDown,
  IconPlayArrow,
  IconQuestionCircle,
  IconRefresh,
  IconSearch,
  IconSettings,
  IconSwap,
  IconSync
} from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import { fetchSyncTasks, updateSyncTask, runSyncTask, fetchSyncLogs } from '@/api/task'

const activeTab = ref('tasks')

// --------------------- 任务列表 ---------------------
const tasks = ref([])
const taskLoading = ref(false)
const taskTotal = ref(0)
const taskQuery = reactive({
  page: 1,
  size: 10,
  keyword: '',
  enabled: ''
})
const taskOptions = ref([])

// --------------------- 执行记录 ---------------------
const logRows = ref([])
const logLoading = ref(false)
const logTotal = ref(0)
const logQuery = reactive({
  page: 1,
  size: 10,
  taskId: '',
  status: '',
  triggerType: ''
})

// --------------------- 表格高度 ---------------------
const taskTableWrap = ref(null)
const logTableWrap = ref(null)
const taskTableHeight = ref(400)
const logTableHeight = ref(400)
let resizeObserver = null

function measureHeights() {
  if (taskTableWrap.value) {
    taskTableHeight.value = Math.max(1, taskTableWrap.value.clientHeight - 48)
  }
  if (logTableWrap.value) {
    logTableHeight.value = Math.max(1, logTableWrap.value.clientHeight - 48)
  }
}

function syncTypeLabel(type) {
  return { MATERIAL: '商品档案', BOM: 'BOM', MO_TASK: '生产任务单' }[type] || type
}

function syncTypeIcon(type) {
  return { MATERIAL: '👕', BOM: '🧵', MO_TASK: '🏭' }[type] || '🔗'
}

function modeLabel(mode) {
  return { FULL: '全量', INCREMENTAL: '增量', SINGLE: '单条' }[mode] || '-'
}

function triggerLabel(type) {
  return { AUTO: '定时', TASK: '任务触发', MANUAL: '页面手动', STARTUP: '服务启动', RETRY: '单条重试' }[type] || '-'
}

function runStatusLabel(status) {
  return { RUNNING: '执行中', SUCCESS: '成功', PARTIAL: '部分成功', FAILED: '失败' }[status] || '未执行'
}

function runStatusColor(status) {
  return { RUNNING: 'arcoblue', SUCCESS: 'green', PARTIAL: 'orange', FAILED: 'red' }[status] || 'gray'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').substring(0, 19)
}

function formatCost(ms) {
  if (ms == null) return '-'
  if (ms < 1000) return `${ms} ms`
  return `${(ms / 1000).toFixed(1)} s`
}

async function loadTasks() {
  taskLoading.value = true
  try {
    const data = await fetchSyncTasks({
      page: taskQuery.page,
      size: taskQuery.size,
      keyword: taskQuery.keyword || undefined,
      enabled: taskQuery.enabled === '' ? undefined : taskQuery.enabled
    })
    tasks.value = data?.records || []
    taskTotal.value = data?.total || 0
  } catch (e) {
    Message.error('加载同步任务失败: ' + (e.message || '网络异常'))
  } finally {
    taskLoading.value = false
  }
}

async function loadTaskOptions() {
  try {
    const data = await fetchSyncTasks({ page: 1, size: 100 })
    taskOptions.value = data?.records || []
  } catch (e) {
    // 下拉选项加载失败不阻塞主流程
  }
}

function searchTasks() {
  taskQuery.page = 1
  loadTasks()
}

function resetTaskFilter() {
  taskQuery.keyword = ''
  taskQuery.enabled = ''
  taskQuery.page = 1
  loadTasks()
}

function handleTaskPageChange(page) {
  taskQuery.page = page
  loadTasks()
}

function handleTaskPageSizeChange(size) {
  taskQuery.size = size
  taskQuery.page = 1
  loadTasks()
}

async function toggleEnabled(record, value) {
  record._toggling = true
  try {
    const updated = await updateSyncTask(record.id, { enabled: value ? 1 : 0 })
    Object.assign(record, updated)
    Message.success(value ? '任务已启用' : '任务已停用')
    loadTaskOptions()
  } catch (e) {
    Message.error('更新任务状态失败: ' + (e.message || '网络异常'))
  } finally {
    record._toggling = false
  }
}

async function handleRun(record, mode) {
  try {
    await runSyncTask(record.id, mode)
    Message.success(`${record.taskName} 已提交${modeLabel(mode)}执行，可在「执行记录」页签查看结果`)
  } catch (e) {
    Message.error('触发执行失败: ' + (e.message || '网络异常'))
  }
}

// --------------------- 执行记录 ---------------------
async function loadLogs() {
  logLoading.value = true
  try {
    const data = await fetchSyncLogs({
      page: logQuery.page,
      size: logQuery.size,
      taskId: logQuery.taskId === '' ? undefined : logQuery.taskId,
      status: logQuery.status || undefined,
      triggerType: logQuery.triggerType || undefined
    })
    logRows.value = data?.records || []
    logTotal.value = data?.total || 0
  } catch (e) {
    Message.error('加载执行记录失败: ' + (e.message || '网络异常'))
  } finally {
    logLoading.value = false
  }
}

function searchLogs() {
  logQuery.page = 1
  loadLogs()
}

function resetLogFilter() {
  logQuery.taskId = ''
  logQuery.status = ''
  logQuery.triggerType = ''
  logQuery.page = 1
  loadLogs()
}

function handleLogPageChange(page) {
  logQuery.page = page
  loadLogs()
}

function handleLogPageSizeChange(size) {
  logQuery.size = size
  logQuery.page = 1
  loadLogs()
}

function handleTabChange(key) {
  if (key === 'logs') {
    loadLogs()
  }
  nextTick(measureHeights)
}

// --------------------- 配置 ---------------------
const configVisible = ref(false)
const configSaving = ref(false)
const configForm = reactive({
  id: null,
  taskName: '',
  scheduleTime: '03:00',
  syncMode: 'FULL',
  enabled: true,
  runOnStartup: false
})

function openConfig(record) {
  Object.assign(configForm, {
    id: record.id,
    taskName: record.taskName,
    scheduleTime: record.scheduleTime,
    syncMode: record.syncMode,
    enabled: record.enabled === 1,
    runOnStartup: record.runOnStartup === 1
  })
  configVisible.value = true
}

async function saveConfig() {
  if (!configForm.scheduleTime) {
    Message.warning('请选择每日执行时间')
    return false
  }
  configSaving.value = true
  try {
    await updateSyncTask(configForm.id, {
      scheduleTime: toHourMinute(configForm.scheduleTime),
      syncMode: configForm.syncMode,
      enabled: configForm.enabled ? 1 : 0,
      runOnStartup: configForm.runOnStartup ? 1 : 0
    })
    Message.success('任务配置已保存')
    await loadTasks()
    loadTaskOptions()
    return true
  } catch (e) {
    Message.error('保存任务配置失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    configSaving.value = false
  }
}

function toHourMinute(value) {
  const text = String(value || '')
  return text.length >= 5 ? text.substring(0, 5) : text
}

onMounted(() => {
  loadTasks()
  loadTaskOptions()
  nextTick(() => {
    measureHeights()
    if (window.ResizeObserver) {
      resizeObserver = new ResizeObserver(() => measureHeights())
      ;[taskTableWrap.value, logTableWrap.value].forEach((el) => el && resizeObserver.observe(el))
    }
  })
})

onBeforeUnmount(() => {
  if (resizeObserver) {
    resizeObserver.disconnect()
  }
})
</script>

<style scoped>
.page-tabs {
  width: 100%;
}

.page-tabs :deep(.arco-tabs-header) {
  margin-bottom: 0;
}

.page-content {
  height: 100%;
  min-height: 0;
  display: flex;
}

.tab-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 14px 16px;
  gap: 12px;
}

.filter-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.task-name-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.task-icon {
  width: 32px;
  height: 32px;
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background: var(--color-fill-2);
  font-size: 16px;
}

.task-name-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.task-name {
  font-weight: 600;
  color: var(--color-text-1);
}

.task-desc {
  font-size: 11px;
  color: var(--color-text-4);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-text {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--color-text-2);
}

.mono {
  font-family: monospace, SFMono-Regular, Consolas;
}

.bold {
  font-weight: 600;
}

.text-muted {
  color: var(--color-text-4);
}

.op-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  white-space: nowrap;
}

.op-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.dropdown-arrow {
  font-size: 12px;
  margin-left: 2px;
}

.form-label {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.hint-icon {
  color: var(--color-text-4);
  cursor: help;
  font-size: 14px;
}

.switch-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.switch-label {
  font-size: 13px;
  color: var(--color-text-3);
}

.fail-count {
  color: rgb(var(--danger-6));
  font-weight: 600;
}
</style>
