<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索工厂编码 / 名称 / 联系人"
        allow-clear
        style="width: 260px"
        @press-enter="search"
      />
      <a-select v-model="status" placeholder="全部状态" allow-clear style="width: 130px">
        <a-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
          {{ item.label }}
        </a-option>
      </a-select>
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">新增工厂</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1100 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="工厂编码" :width="140">
          <template #cell="{ record }"><span class="mono bold">{{ record.factoryCode }}</span></template>
        </a-table-column>
        <a-table-column title="工厂名称" :width="200" ellipsis>
          <template #cell="{ record }"><span>{{ record.factoryName }}</span></template>
        </a-table-column>
        <a-table-column title="联系人" :width="110" align="center">
          <template #cell="{ record }"><span>{{ record.contactPerson || '-' }}</span></template>
        </a-table-column>
        <a-table-column title="联系电话" :width="130" align="center">
          <template #cell="{ record }"><span>{{ record.contactPhone || '-' }}</span></template>
        </a-table-column>
        <a-table-column title="地址" :width="200" ellipsis>
          <template #cell="{ record }"><span class="text-muted">{{ record.address || '-' }}</span></template>
        </a-table-column>
        <a-table-column title="操作" :width="150" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-button
                type="text"
                size="small"
                @click="toggleStatus(record)"
              >{{ record.status === 'ENABLED' ? '停用' : '启用' }}</a-button>
              <a-popconfirm content="确定删除该工厂档案？" @ok="remove(record)">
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
    :title="editingId ? '编辑工厂' : '新增工厂'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="680px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <div class="form-grid">
        <a-form-item label="工厂编码">
          <a-input v-model="form.factoryCode" placeholder="留空则自动生成 FAC_xxx" :disabled="!!editingId" />
        </a-form-item>
        <a-form-item label="工厂名称" required>
          <a-input v-model="form.factoryName" placeholder="如 外协半成品缝纫加工厂" />
        </a-form-item>
        <a-form-item label="联系人">
          <a-input v-model="form.contactPerson" placeholder="请输入联系人" />
        </a-form-item>
        <a-form-item label="联系电话">
          <a-input v-model="form.contactPhone" placeholder="请输入联系电话" />
        </a-form-item>
        <a-form-item label="地址" class="grid-full">
          <a-input v-model="form.address" placeholder="请输入地址" />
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
import {
  createFactory,
  deleteFactory,
  fetchFactories,
  toggleFactoryStatus,
  updateFactory
} from '@/api/factory'

const STATUS_OPTIONS = [
  { value: 'ENABLED', label: '启用', color: 'green' },
  { value: 'DISABLED', label: '停用', color: 'gray' }
]

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const status = ref(undefined)
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive(emptyForm())

function emptyForm() {
  return {
    factoryCode: '',
    factoryName: '',
    contactPerson: '',
    contactPhone: '',
    address: '',
    processCaps: [],
    settleType: 'PIECE',
    status: 'ENABLED',
    remark: ''
  }
}

onMounted(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  try {
    const data = await fetchFactories({
      page: current.value,
      size: pageSize.value,
      keyword: keyword.value,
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

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    factoryCode: record.factoryCode || '',
    factoryName: record.factoryName || '',
    contactPerson: record.contactPerson || '',
    contactPhone: record.contactPhone || '',
    address: record.address || '',
    processCaps: record.processCaps ? String(record.processCaps).split(',').map(Number) : [],
    settleType: record.settleType || 'PIECE',
    status: record.status || 'ENABLED',
    remark: record.remark || ''
  })
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.factoryName.trim()) {
    Message.warning('请输入工厂名称')
    return false
  }
  saving.value = true
  try {
    const payload = {
      factoryCode: form.factoryCode.trim() || undefined,
      factoryName: form.factoryName.trim(),
      contactPerson: form.contactPerson,
      contactPhone: form.contactPhone,
      address: form.address,
      processCaps: form.processCaps,
      settleType: form.settleType,
      status: form.status,
      remark: form.remark
    }
    if (editingId.value) {
      await updateFactory(editingId.value, payload)
      Message.success('工厂档案已更新')
    } else {
      await createFactory(payload)
      Message.success('工厂档案已创建')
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

async function toggleStatus(record) {
  try {
    await toggleFactoryStatus(record.id, record.status === 'ENABLED' ? 'DISABLED' : 'ENABLED')
    Message.success('状态已更新')
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}

async function remove(record) {
  try {
    await deleteFactory(record.id)
    Message.success('工厂档案已删除')
    if (rows.value.length === 1 && current.value > 1) current.value -= 1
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
.grid-full {
  grid-column: 1 / -1;
}
</style>
