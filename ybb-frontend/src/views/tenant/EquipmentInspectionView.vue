<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索巡检单号 / 设备 / 巡检人"
        allow-clear
        style="width: 260px"
        @press-enter="search"
      />
      <a-select v-model="result" placeholder="全部结果" allow-clear style="width: 130px">
        <a-option value="NORMAL">正常</a-option>
        <a-option value="ABNORMAL">异常</a-option>
      </a-select>
      <a-select v-model="handleStatus" placeholder="全部处理状态" allow-clear style="width: 150px">
        <a-option value="PENDING">待处理</a-option>
        <a-option value="DONE">已处理</a-option>
      </a-select>
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">新增巡检</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1280 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="巡检单号" :width="175" ellipsis>
          <template #cell="{ record }">
            <span class="mono">{{ record.inspectionNo }}</span>
          </template>
        </a-table-column>
        <a-table-column title="设备编码" :width="130" ellipsis>
          <template #cell="{ record }">
            <span class="mono text-muted">{{ record.eqCode }}</span>
          </template>
        </a-table-column>
        <a-table-column title="设备名称" :width="160" ellipsis>
          <template #cell="{ record }">
            <span>{{ record.eqName }}</span>
          </template>
        </a-table-column>
        <a-table-column title="巡检类型" :width="100">
          <template #cell="{ record }">
            <span class="text-muted">{{ typeLabel(record.inspectType) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="巡检人" :width="90" align="center">
          <template #cell="{ record }">
            <span>{{ record.inspector }}</span>
          </template>
        </a-table-column>
        <a-table-column title="巡检时间" :width="160">
          <template #cell="{ record }">
            <span class="text-muted">{{ formatDateTime(record.inspectTime) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="巡检结果" :width="90" align="center">
          <template #cell="{ record }">
            <a-tag :color="record.result === 'ABNORMAL' ? 'red' : 'green'" size="small">
              {{ record.result === 'ABNORMAL' ? '异常' : '正常' }}
            </a-tag>
          </template>
        </a-table-column>
        <a-table-column title="处理状态" :width="100" align="center">
          <template #cell="{ record }">
            <a-tag v-if="record.handleStatus === 'PENDING'" color="orange" size="small">待处理</a-tag>
            <a-tag v-else-if="record.handleStatus === 'DONE'" color="green" size="small">已处理</a-tag>
            <span v-else class="text-muted">-</span>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="170" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openDetail(record)">详情</a-button>
              <a-button
                v-if="record.result === 'ABNORMAL' && record.handleStatus === 'PENDING'"
                type="text"
                size="small"
                @click="openHandle(record)"
              >
                处理
              </a-button>
              <a-popconfirm content="确定删除该巡检记录？" @ok="remove(record)">
                <a-button type="text" size="small" status="danger">删除</a-button>
              </a-popconfirm>
            </div>
          </template>
        </a-table-column>
      </template>
    </a-table>

    <template #footer>
      <a-pagination
        :total="total"
        :current="current"
        :page-size="pageSize"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handlePageChange"
        @page-size-change="handlePageSizeChange"
      />
    </template>
  </PageLayout>

  <a-modal
    v-model:visible="createVisible"
    title="新增巡检"
    :on-before-ok="submitCreate"
    :ok-loading="saving"
    :mask-closable="false"
    width="620px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <a-form-item label="巡检设备" required>
        <a-select v-model="form.equipmentId" placeholder="请选择设备" allow-search filterable>
          <a-option v-for="eq in equipmentOptions" :key="eq.id" :value="eq.id">
            {{ eq.eqCode }} · {{ eq.eqName }}
          </a-option>
        </a-select>
      </a-form-item>
      <div class="form-grid">
        <a-form-item label="巡检类型" required>
          <a-select v-model="form.inspectType">
            <a-option v-for="item in TYPE_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="巡检人" required>
          <a-input v-model="form.inspector" placeholder="请输入巡检人" />
        </a-form-item>
      </div>
      <a-form-item label="巡检时间" required>
        <a-date-picker
          v-model="form.inspectTime"
          show-time
          value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 100%"
        />
      </a-form-item>
      <a-form-item label="巡检结果" required>
        <a-radio-group v-model="form.result">
          <a-radio value="NORMAL">正常</a-radio>
          <a-radio value="ABNORMAL">异常</a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item v-if="form.result === 'ABNORMAL'" label="异常描述" required>
        <a-textarea
          v-model="form.problemDesc"
          :max-length="500"
          show-word-limit
          placeholder="请描述异常现象"
        />
      </a-form-item>
      <a-form-item label="备注">
        <a-textarea v-model="form.remark" :max-length="200" show-word-limit placeholder="选填" />
      </a-form-item>
    </a-form>
  </a-modal>

  <a-modal
    v-model:visible="handleVisible"
    title="处理巡检异常"
    :on-before-ok="submitHandle"
    :ok-loading="handleSaving"
    :mask-closable="false"
    width="520px"
    unmount-on-close
  >
    <div class="handle-head">
      <div class="handle-title">{{ activeRecord?.eqName }}</div>
      <div class="text-muted">{{ activeRecord?.inspectionNo }} · {{ activeRecord?.problemDesc }}</div>
    </div>
    <a-form :model="handleForm" layout="vertical">
      <a-form-item label="处理人" required>
        <a-input v-model="handleForm.handler" placeholder="请输入处理人" />
      </a-form-item>
      <a-form-item label="处理说明">
        <a-textarea
          v-model="handleForm.handleRemark"
          :max-length="500"
          show-word-limit
          placeholder="请填写处理措施与结果"
        />
      </a-form-item>
    </a-form>
  </a-modal>

  <a-drawer
    v-model:visible="detailVisible"
    title="巡检详情"
    :width="520"
    :footer="false"
    unmount-on-close
  >
    <div class="detail-list">
      <div class="detail-row">
        <span class="detail-label">巡检单号</span>
        <span class="mono">{{ detailRecord.inspectionNo }}</span>
      </div>
      <div class="detail-row">
        <span class="detail-label">设备编码</span>
        <span class="mono">{{ detailRecord.eqCode }}</span>
      </div>
      <div class="detail-row">
        <span class="detail-label">设备名称</span>
        <span>{{ detailRecord.eqName }}</span>
      </div>
      <div class="detail-row">
        <span class="detail-label">巡检类型</span>
        <span>{{ typeLabel(detailRecord.inspectType) }}</span>
      </div>
      <div class="detail-row">
        <span class="detail-label">巡检人</span>
        <span>{{ detailRecord.inspector }}</span>
      </div>
      <div class="detail-row">
        <span class="detail-label">巡检时间</span>
        <span>{{ formatDateTime(detailRecord.inspectTime) }}</span>
      </div>
      <div class="detail-row">
        <span class="detail-label">巡检结果</span>
        <a-tag :color="detailRecord.result === 'ABNORMAL' ? 'red' : 'green'" size="small">
          {{ detailRecord.result === 'ABNORMAL' ? '异常' : '正常' }}
        </a-tag>
      </div>
      <div v-if="detailRecord.problemDesc" class="detail-row">
        <span class="detail-label">异常描述</span>
        <span>{{ detailRecord.problemDesc }}</span>
      </div>
      <div v-if="detailRecord.handleStatus" class="detail-row">
        <span class="detail-label">处理状态</span>
        <a-tag :color="detailRecord.handleStatus === 'DONE' ? 'green' : 'orange'" size="small">
          {{ detailRecord.handleStatus === 'DONE' ? '已处理' : '待处理' }}
        </a-tag>
      </div>
      <div v-if="detailRecord.handler" class="detail-row">
        <span class="detail-label">处理人</span>
        <span>{{ detailRecord.handler }}</span>
      </div>
      <div v-if="detailRecord.handleTime" class="detail-row">
        <span class="detail-label">处理时间</span>
        <span>{{ formatDateTime(detailRecord.handleTime) }}</span>
      </div>
      <div v-if="detailRecord.handleRemark" class="detail-row">
        <span class="detail-label">处理说明</span>
        <span>{{ detailRecord.handleRemark }}</span>
      </div>
      <div v-if="detailRecord.remark" class="detail-row">
        <span class="detail-label">备注</span>
        <span>{{ detailRecord.remark }}</span>
      </div>
    </div>
  </a-drawer>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import { authState } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'
import {
  createInspection,
  deleteInspection,
  fetchEquipmentOptions,
  fetchInspections,
  handleInspection
} from '@/api/equipment'

const TYPE_OPTIONS = [
  { value: 'DAILY', label: '日常巡检' },
  { value: 'WEEKLY', label: '周检' },
  { value: 'MONTHLY', label: '月检' },
  { value: 'SPECIAL', label: '专项检查' }
]

const currentUserName = computed(
  () => authState.profile?.realName || authState.profile?.username || ''
)

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const result = ref(undefined)
const handleStatus = ref(undefined)
const loading = ref(false)

const createVisible = ref(false)
const saving = ref(false)
const equipmentOptions = ref([])
const form = reactive({
  equipmentId: undefined,
  inspectType: 'DAILY',
  inspector: '',
  inspectTime: '',
  result: 'NORMAL',
  problemDesc: '',
  remark: ''
})

const handleVisible = ref(false)
const handleSaving = ref(false)
const activeRecord = ref(null)
const handleForm = reactive({ handler: '', handleRemark: '' })

const detailVisible = ref(false)
const detailRecord = ref({})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchInspections({
      page: current.value,
      size: pageSize.value,
      keyword: keyword.value,
      result: result.value,
      handleStatus: handleStatus.value
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    Message.error(e.message)
  } finally {
    loading.value = false
  }
}

function search() {
  current.value = 1
  loadData()
}

function reset() {
  keyword.value = ''
  result.value = undefined
  handleStatus.value = undefined
  current.value = 1
  loadData()
}

function handlePageChange(page) {
  current.value = page
  loadData()
}

function handlePageSizeChange(size) {
  pageSize.value = size
  current.value = 1
  loadData()
}

function typeLabel(value) {
  return TYPE_OPTIONS.find((item) => item.value === value)?.label || value || '-'
}

function nowText() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(
    d.getMinutes()
  )}:${pad(d.getSeconds())}`
}

async function loadEquipmentOptions() {
  try {
    equipmentOptions.value = await fetchEquipmentOptions()
  } catch (e) {
    Message.error(e.message)
  }
}

async function openCreate() {
  await loadEquipmentOptions()
  if (!equipmentOptions.value.length) {
    Message.warning('请先在设备台账中维护设备')
    return
  }
  Object.assign(form, {
    equipmentId: undefined,
    inspectType: 'DAILY',
    inspector: currentUserName.value,
    inspectTime: nowText(),
    result: 'NORMAL',
    problemDesc: '',
    remark: ''
  })
  createVisible.value = true
}

async function submitCreate() {
  if (!form.equipmentId) {
    Message.warning('请选择巡检设备')
    return false
  }
  if (!form.inspector.trim()) {
    Message.warning('请输入巡检人')
    return false
  }
  if (!form.inspectTime) {
    Message.warning('请选择巡检时间')
    return false
  }
  if (form.result === 'ABNORMAL' && !form.problemDesc.trim()) {
    Message.warning('请填写异常描述')
    return false
  }
  saving.value = true
  try {
    await createInspection({
      equipmentId: form.equipmentId,
      inspectType: form.inspectType,
      inspector: form.inspector.trim(),
      inspectTime: form.inspectTime,
      result: form.result,
      problemDesc: form.problemDesc,
      remark: form.remark
    })
    Message.success('巡检记录已创建')
    createVisible.value = false
    current.value = 1
    loadData()
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    saving.value = false
  }
}

function openHandle(record) {
  activeRecord.value = record
  Object.assign(handleForm, { handler: currentUserName.value, handleRemark: '' })
  handleVisible.value = true
}

async function submitHandle() {
  if (!handleForm.handler.trim()) {
    Message.warning('请输入处理人')
    return false
  }
  handleSaving.value = true
  try {
    await handleInspection(activeRecord.value.id, {
      handler: handleForm.handler.trim(),
      handleRemark: handleForm.handleRemark
    })
    Message.success('异常已处理')
    handleVisible.value = false
    loadData()
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    handleSaving.value = false
  }
}

function openDetail(record) {
  detailRecord.value = record
  detailVisible.value = true
}

async function remove(record) {
  try {
    await deleteInspection(record.id)
    Message.success('巡检记录已删除')
    if (rows.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}
</script>

<style scoped>
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.handle-head {
  margin-bottom: 14px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-subtle);
}

.handle-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.detail-list {
  padding-top: 4px;
}

.detail-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 11px 2px;
  border-bottom: 1px dashed var(--border-subtle);
  font-size: 13px;
  color: var(--text-secondary);
}

.detail-label {
  flex: none;
  width: 76px;
  color: var(--text-muted);
  font-size: 12px;
}

.detail-row > span:last-child {
  flex: 1;
  word-break: break-all;
}
</style>
