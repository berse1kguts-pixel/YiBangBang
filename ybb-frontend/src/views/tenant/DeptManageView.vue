<template>
  <PageLayout>
    <template #toolbar>
      <a-input v-model="keyword" placeholder="搜索部门名称 / 负责人" allow-clear style="width: 240px" />
      <a-button type="primary" @click="loadData">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate(null)">新建部门</a-button>
      </div>
    </template>

    <a-table
      :data="displayRows"
      :loading="loading"
      :pagination="false"
      row-key="id"
      default-expand-all-rows
      hide-expand-button-on-empty
      :scroll="{ x: 980 }"
    >
      <template #columns>
        <a-table-column title="部门名称" data-index="deptName" :width="260">
          <template #cell="{ record }">
            <span class="dept-name" :class="{ 'is-parent': record.children && record.children.length }">
              <span class="dept-icon">{{ record.icon || (record.children && record.children.length ? '🏢' : '👥') }}</span>
              {{ record.deptName }}
            </span>
          </template>
        </a-table-column>
        <a-table-column title="负责人" data-index="leader" :width="140">
          <template #cell="{ record }">
            <span class="text-muted">{{ record.leader || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="联系电话" data-index="phone" :width="150">
          <template #cell="{ record }">
            <span class="text-muted">{{ record.phone || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="排序" data-index="sortNo" :width="80" />
        <a-table-column title="状态" data-index="status" :width="90">
          <template #cell="{ record }">
            <a-tag v-if="record.status === 1" color="green" size="small">正常</a-tag>
            <a-tag v-else color="gray" size="small">停用</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="创建时间" data-index="createdTime" :width="170">
          <template #cell="{ record }">
            <span class="text-muted">{{ formatDateTime(record.createdTime) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="210" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-popconfirm content="确定删除该部门？" @ok="remove(record)">
                <a-button type="text" size="small" status="danger">删除</a-button>
              </a-popconfirm>
              <a-button type="text" size="small" @click="openCreate(record)">新增子部门</a-button>
            </div>
          </template>
        </a-table-column>
      </template>
    </a-table>
  </PageLayout>

  <a-modal
    v-model:visible="dialogVisible"
    :title="editingId ? '编辑部门' : '新建部门'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="500px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <a-form-item label="上级部门">
        <a-tree-select
          v-model="form.parentId"
          :data="parentTreeData"
          placeholder="不选则为顶级部门"
          allow-clear
        />
      </a-form-item>
      <a-form-item label="部门名称" required>
        <a-input v-model="form.deptName" placeholder="如 生产部" />
      </a-form-item>
      <div class="form-grid">
        <a-form-item label="负责人">
          <a-input v-model="form.leader" placeholder="选填" />
        </a-form-item>
        <a-form-item label="联系电话">
          <a-input v-model="form.phone" placeholder="选填" />
        </a-form-item>
      </div>
      <div class="form-grid">
        <a-form-item label="排序">
          <a-input-number v-model="form.sortNo" :min="0" :max="9999" style="width: 100%" />
        </a-form-item>
        <a-form-item label="状态">
          <a-radio-group v-model="form.status">
            <a-radio :value="1">正常</a-radio>
            <a-radio :value="0">停用</a-radio>
          </a-radio-group>
        </a-form-item>
      </div>
    </a-form>
  </a-modal>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import { createDept, deleteDept, fetchDeptTree, updateDept } from '@/api/tenant'
import { formatDateTime, stripEmptyChildren } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const keyword = ref('')

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({ parentId: 0, deptName: '', leader: '', phone: '', sortNo: 0, status: 1 })

const totalCount = computed(() => {
  const count = (nodes) => nodes.reduce((sum, node) => sum + 1 + count(node.children || []), 0)
  return count(rows.value)
})

const displayRows = computed(() => {
  const words = keyword.value.trim().toLowerCase()
  if (!words) return rows.value
  const filterTree = (nodes) =>
    nodes
      .map((node) => {
        const children = filterTree(node.children || [])
        const matched =
          node.deptName.toLowerCase().includes(words) ||
          (node.leader || '').toLowerCase().includes(words)
        if (matched || children.length) {
          return { ...node, children: children.length ? children : undefined }
        }
        return null
      })
      .filter(Boolean)
  return filterTree(rows.value)
})

const parentTreeData = computed(() => {
  const toNode = (nodes) =>
    nodes
      .filter((node) => node.id !== editingId.value)
      .map((node) => ({
        key: node.id,
        title: node.deptName,
        children: toNode(node.children || [])
      }))
  return [{ key: 0, title: '顶级部门', children: toNode(rows.value) }]
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchDeptTree()
    rows.value = stripEmptyChildren(data || [])
  } catch (e) {
    Message.error(e.message)
  } finally {
    loading.value = false
  }
}

function reset() {
  keyword.value = ''
  loadData()
}

function openCreate(parent) {
  editingId.value = null
  Object.assign(form, {
    parentId: parent ? parent.id : 0,
    deptName: '',
    leader: '',
    phone: '',
    sortNo: 0,
    status: 1
  })
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    parentId: record.parentId || 0,
    deptName: record.deptName,
    leader: record.leader || '',
    phone: record.phone || '',
    sortNo: record.sortNo ?? 0,
    status: record.status ?? 1
  })
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.deptName.trim()) {
    Message.warning('请输入部门名称')
    return false
  }
  saving.value = true
  try {
    const payload = {
      parentId: form.parentId || 0,
      deptName: form.deptName.trim(),
      leader: form.leader,
      phone: form.phone,
      sortNo: form.sortNo ?? 0,
      status: form.status
    }
    if (editingId.value) {
      await updateDept(editingId.value, payload)
      Message.success('部门已更新')
    } else {
      await createDept(payload)
      Message.success('部门已创建')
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
    await deleteDept(record.id)
    Message.success('部门已删除')
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}
</script>

<style scoped>
.dept-name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 500;
}

.dept-name.is-parent {
  font-weight: 700;
  color: var(--text-primary);
}

.dept-icon {
  width: 20px;
  text-align: center;
  font-size: 13px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}
</style>
