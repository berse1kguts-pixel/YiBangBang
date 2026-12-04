<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索产线编码 / 产线名称"
        allow-clear
        style="width: 240px"
        @press-enter="search"
      />
      <a-select v-model="hangerBrand" placeholder="全部吊挂品牌" allow-clear style="width: 160px">
        <a-option v-for="item in BRAND_OPTIONS" :key="item.value" :value="item.value">
          {{ item.label }}
        </a-option>
      </a-select>
      <a-select v-model="status" placeholder="全部状态" allow-clear style="width: 130px">
        <a-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
          {{ item.label }}
        </a-option>
      </a-select>
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">新增产线</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1480 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="产线编码" :width="120" ellipsis>
          <template #cell="{ record }">
            <span class="mono bold">{{ record.lineCode }}</span>
          </template>
        </a-table-column>
        <a-table-column title="产线名称" :width="150" ellipsis>
          <template #cell="{ record }">
            <span>{{ record.lineName }}</span>
          </template>
        </a-table-column>
        <a-table-column title="吊挂品牌" :width="110" align="center">
          <template #cell="{ record }">
            <a-tag :color="brandInfo(record.hangerBrand).color" size="small">
              {{ brandInfo(record.hangerBrand).label }}
            </a-tag>
          </template>
        </a-table-column>
        <a-table-column title="所属车间" :width="120" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.workshop || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="负责人" :width="90" align="center">
          <template #cell="{ record }">
            <span>{{ record.lineLeader || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="服务器地址" :width="170" ellipsis>
          <template #cell="{ record }">
            <span class="mono">{{ addressLabel(record) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="协议" :width="90" align="center">
          <template #cell="{ record }">
            <span class="text-muted">{{ protocolLabel(record.protocol) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="状态" :width="90" align="center">
          <template #cell="{ record }">
            <a-tag :color="statusInfo(record.status).color" size="small">
              {{ statusInfo(record.status).label }}
            </a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="120" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-popconfirm content="确定删除该产线？" @ok="remove(record)">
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
    v-model:visible="dialogVisible"
    :title="editingId ? '编辑产线' : '新增产线'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    :body-style="{ maxHeight: 'calc(100vh - 220px)', overflowY: 'auto' }"
    width="720px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <div class="section-title">基础信息</div>
      <div class="form-grid">
        <a-form-item label="产线编码" required>
          <a-input v-model="form.lineCode" placeholder="如 PL-01" />
        </a-form-item>
        <a-form-item label="产线名称" required>
          <a-input v-model="form.lineName" placeholder="如 缝制一线" />
        </a-form-item>
        <a-form-item label="所属车间">
          <a-input v-model="form.workshop" placeholder="如 缝制一车间" />
        </a-form-item>
        <a-form-item label="负责人">
          <a-input v-model="form.lineLeader" placeholder="请输入产线负责人" />
        </a-form-item>
      </div>

      <div class="section-title">吊挂系统配置</div>
      <div class="form-grid">
        <a-form-item label="吊挂品牌" required>
          <a-select v-model="form.hangerBrand" placeholder="请选择吊挂品牌">
            <a-option v-for="item in BRAND_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="通信协议">
          <a-select v-model="form.protocol" placeholder="请选择通信协议">
            <a-option v-for="item in PROTOCOL_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="服务器地址">
          <a-input v-model="form.ipAddress" placeholder="IP 或域名，如 192.168.1.100" />
        </a-form-item>
        <a-form-item label="端口">
          <a-input-number v-model="form.port" :min="1" :max="65535" placeholder="如 9000" style="width: 100%" />
        </a-form-item>
      </div>

      <div class="section-title">其他信息</div>
      <div class="form-grid">
        <a-form-item label="状态">
          <a-select v-model="form.status">
            <a-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
      </div>
      <a-form-item label="备注">
        <a-textarea v-model="form.remark" :max-length="255" show-word-limit placeholder="选填" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  createProductionLine,
  deleteProductionLine,
  fetchProductionLines,
  updateProductionLine
} from '@/api/productionLine'

const BRAND_OPTIONS = [
  { value: 'INB', label: '衣拿', color: 'blue' },
  { value: 'SRJ', label: '圣瑞思', color: 'green' },
  { value: 'TGT', label: '特高特', color: 'orange' },
  { value: 'JACK', label: '杰克', color: 'purple' },
  { value: 'OTHER', label: '其他', color: 'gray' }
]

const PROTOCOL_OPTIONS = [
  { value: 'TCP', label: 'TCP 私有协议' },
  { value: 'HTTP', label: 'HTTP 接口' },
  { value: 'SERIAL', label: '串口' }
]

const STATUS_OPTIONS = [
  { value: 'ENABLED', label: '启用', color: 'green' },
  { value: 'DISABLED', label: '停用', color: 'gray' }
]

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const hangerBrand = ref(undefined)
const status = ref(undefined)
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive(emptyForm())

function emptyForm() {
  return {
    lineCode: '',
    lineName: '',
    workshop: '',
    lineLeader: '',
    hangerBrand: 'INB',
    protocol: 'TCP',
    ipAddress: '',
    port: undefined,
    status: 'ENABLED',
    remark: ''
  }
}

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchProductionLines({
      page: current.value,
      size: pageSize.value,
      keyword: keyword.value,
      hangerBrand: hangerBrand.value,
      status: status.value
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
  hangerBrand.value = undefined
  status.value = undefined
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

function brandInfo(value) {
  return BRAND_OPTIONS.find((item) => item.value === value) || { label: value || '-', color: 'gray' }
}

function protocolLabel(value) {
  return PROTOCOL_OPTIONS.find((item) => item.value === value)?.label || value || '-'
}

function statusInfo(value) {
  return STATUS_OPTIONS.find((item) => item.value === value) || { label: value || '-', color: 'gray' }
}

function addressLabel(record) {
  if (!record.ipAddress) return '-'
  return record.port ? `${record.ipAddress}:${record.port}` : record.ipAddress
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    lineCode: record.lineCode || '',
    lineName: record.lineName || '',
    workshop: record.workshop || '',
    lineLeader: record.lineLeader || '',
    hangerBrand: record.hangerBrand || 'INB',
    protocol: record.protocol || 'TCP',
    ipAddress: record.ipAddress || '',
    port: record.port ?? undefined,
    status: record.status || 'ENABLED',
    remark: record.remark || ''
  })
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.lineCode.trim()) {
    Message.warning('请输入产线编码')
    return false
  }
  if (!form.lineName.trim()) {
    Message.warning('请输入产线名称')
    return false
  }
  if (!form.hangerBrand) {
    Message.warning('请选择吊挂品牌')
    return false
  }
  if (form.ipAddress && !form.port) {
    Message.warning('填写服务器地址时请同时填写端口')
    return false
  }
  saving.value = true
  try {
    const payload = {
      lineCode: form.lineCode.trim(),
      lineName: form.lineName.trim(),
      workshop: form.workshop,
      lineLeader: form.lineLeader,
      hangerBrand: form.hangerBrand,
      protocol: form.protocol,
      ipAddress: form.ipAddress,
      port: form.port,
      status: form.status,
      remark: form.remark
    }
    if (editingId.value) {
      await updateProductionLine(editingId.value, payload)
      Message.success('产线已更新')
    } else {
      await createProductionLine(payload)
      Message.success('产线已创建')
    }
    dialogVisible.value = false
    loadData()
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    saving.value = false
  }
}

async function remove(record) {
  try {
    await deleteProductionLine(record.id)
    Message.success('产线已删除')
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

.section-title {
  margin: 4px 0 12px;
  padding-left: 8px;
  border-left: 3px solid rgb(var(--primary-6));
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.section-title:not(:first-child) {
  margin-top: 18px;
}
</style>
