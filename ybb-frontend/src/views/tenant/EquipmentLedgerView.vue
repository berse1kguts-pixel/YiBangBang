<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索设备编码 / 设备名称"
        allow-clear
        style="width: 240px"
        @press-enter="search"
      />
      <a-select v-model="eqType" placeholder="全部类型" allow-clear style="width: 140px">
        <a-option v-for="item in TYPE_OPTIONS" :key="item.value" :value="item.value">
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
        <a-button type="primary" @click="openCreate">新增设备</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1320 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="设备编码" :width="130" ellipsis>
          <template #cell="{ record }">
            <span class="mono bold">{{ record.eqCode }}</span>
          </template>
        </a-table-column>
        <a-table-column title="设备名称" :width="160" ellipsis>
          <template #cell="{ record }">
            <span>{{ record.eqName }}</span>
          </template>
        </a-table-column>
        <a-table-column title="设备类型" :width="110">
          <template #cell="{ record }">
            <span class="text-muted">{{ typeLabel(record.eqType) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="规格型号" :width="130" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.model || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="品牌" :width="110" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.brand || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="所属车间" :width="120" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.workshop || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="安装位置" :width="120" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.location || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="责任人" :width="90" align="center">
          <template #cell="{ record }">
            <span>{{ record.keeper || '-' }}</span>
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
              <a-popconfirm content="确定删除该设备？" @ok="remove(record)">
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
    :title="editingId ? '编辑设备' : '新增设备'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="640px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <div class="form-grid">
        <a-form-item label="设备编码" required>
          <a-input v-model="form.eqCode" placeholder="如 SEW-003" />
        </a-form-item>
        <a-form-item label="设备名称" required>
          <a-input v-model="form.eqName" placeholder="如 电脑平缝机" />
        </a-form-item>
        <a-form-item label="设备类型" required>
          <a-select v-model="form.eqType" placeholder="请选择设备类型">
            <a-option v-for="item in TYPE_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="规格型号">
          <a-input v-model="form.model" placeholder="如 DDL-9000C" />
        </a-form-item>
        <a-form-item label="品牌">
          <a-input v-model="form.brand" placeholder="如 JUKI" />
        </a-form-item>
        <a-form-item label="所属车间">
          <a-input v-model="form.workshop" placeholder="如 缝制一车间" />
        </a-form-item>
        <a-form-item label="安装位置">
          <a-input v-model="form.location" placeholder="如 A 区-01" />
        </a-form-item>
        <a-form-item label="责任人">
          <a-input v-model="form.keeper" placeholder="请输入责任人" />
        </a-form-item>
        <a-form-item label="设备状态">
          <a-select v-model="form.status">
            <a-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="供应商">
          <a-input v-model="form.supplier" placeholder="请输入供应商" />
        </a-form-item>
        <a-form-item label="采购日期">
          <a-date-picker v-model="form.purchaseDate" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
        <a-form-item label="启用日期">
          <a-date-picker v-model="form.enabledDate" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
      </div>
      <a-form-item label="备注">
        <a-textarea v-model="form.remark" :max-length="200" show-word-limit placeholder="选填" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import { createEquipment, deleteEquipment, fetchEquipments, updateEquipment } from '@/api/equipment'

const TYPE_OPTIONS = [
  { value: 'SEWING', label: '缝制设备' },
  { value: 'CUTTING', label: '裁剪设备' },
  { value: 'IRONING', label: '整烫设备' },
  { value: 'PACKING', label: '包装设备' },
  { value: 'QUALITY', label: '质检设备' },
  { value: 'OTHER', label: '其他设备' }
]

const STATUS_OPTIONS = [
  { value: 'NORMAL', label: '正常', color: 'green' },
  { value: 'MAINT', label: '维保中', color: 'orange' },
  { value: 'FAULT', label: '故障', color: 'red' },
  { value: 'SCRAP', label: '报废', color: 'gray' }
]

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const eqType = ref(undefined)
const status = ref(undefined)
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({
  eqCode: '',
  eqName: '',
  eqType: 'SEWING',
  model: '',
  brand: '',
  workshop: '',
  location: '',
  keeper: '',
  supplier: '',
  status: 'NORMAL',
  purchaseDate: '',
  enabledDate: '',
  remark: ''
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchEquipments({
      page: current.value,
      size: pageSize.value,
      keyword: keyword.value,
      eqType: eqType.value,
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
  eqType.value = undefined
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

function typeLabel(value) {
  return TYPE_OPTIONS.find((item) => item.value === value)?.label || value || '-'
}

function statusInfo(value) {
  return STATUS_OPTIONS.find((item) => item.value === value) || { label: value || '-', color: 'gray' }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    eqCode: '',
    eqName: '',
    eqType: 'SEWING',
    model: '',
    brand: '',
    workshop: '',
    location: '',
    keeper: '',
    supplier: '',
    status: 'NORMAL',
    purchaseDate: '',
    enabledDate: '',
    remark: ''
  })
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    eqCode: record.eqCode || '',
    eqName: record.eqName || '',
    eqType: record.eqType || 'SEWING',
    model: record.model || '',
    brand: record.brand || '',
    workshop: record.workshop || '',
    location: record.location || '',
    keeper: record.keeper || '',
    supplier: record.supplier || '',
    status: record.status || 'NORMAL',
    purchaseDate: record.purchaseDate || '',
    enabledDate: record.enabledDate || '',
    remark: record.remark || ''
  })
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.eqCode.trim()) {
    Message.warning('请输入设备编码')
    return false
  }
  if (!form.eqName.trim()) {
    Message.warning('请输入设备名称')
    return false
  }
  saving.value = true
  try {
    const payload = {
      eqCode: form.eqCode.trim(),
      eqName: form.eqName.trim(),
      eqType: form.eqType,
      model: form.model,
      brand: form.brand,
      workshop: form.workshop,
      location: form.location,
      keeper: form.keeper,
      supplier: form.supplier,
      status: form.status,
      purchaseDate: form.purchaseDate || null,
      enabledDate: form.enabledDate || null,
      remark: form.remark
    }
    if (editingId.value) {
      await updateEquipment(editingId.value, payload)
      Message.success('设备已更新')
    } else {
      await createEquipment(payload)
      Message.success('设备已创建')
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
    await deleteEquipment(record.id)
    Message.success('设备已删除')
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
</style>
