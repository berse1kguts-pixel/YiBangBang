<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索菜单名称 / 编码"
        allow-clear
        style="width: 240px"
      />
      <a-button type="primary" @click="loadData">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate(null)">新建菜单</a-button>
      </div>
    </template>

    <a-table
      :data="displayRows"
      :loading="loading"
      :pagination="false"
      row-key="id"
      default-expand-all-rows
      hide-expand-button-on-empty
      :scroll="{ x: 1180 }"
    >
      <template #columns>
        <a-table-column title="菜单名称" data-index="menuName" :width="260">
          <template #cell="{ record }">
            <span class="menu-name" :class="{ 'is-dir': record.menuType === 'DIR' }">
              <span class="menu-icon">{{ record.icon || (record.menuType === 'DIR' ? '📁' : '📄') }}</span>
              {{ record.menuName }}
            </span>
          </template>
        </a-table-column>
        <a-table-column title="菜单编码" data-index="menuCode" :width="180">
          <template #cell="{ record }">
            <span class="mono text-muted">{{ record.menuCode }}</span>
          </template>
        </a-table-column>
        <a-table-column title="类型" data-index="menuType" :width="90">
          <template #cell="{ record }">
            <a-tag v-if="record.menuType === 'DIR'" color="arcoblue" size="small">目录</a-tag>
            <a-tag v-else color="gray" size="small">菜单</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="路由地址" data-index="routePath" :width="180">
          <template #cell="{ record }">
            <span class="mono text-muted">{{ record.routePath || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="排序" data-index="sortNo" :width="70" />
        <a-table-column title="状态" data-index="status" :width="80">
          <template #cell="{ record }">
            <a-tag v-if="record.status === 1" color="green" size="small">启用</a-tag>
            <a-tag v-else color="red" size="small">停用</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="210" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-popconfirm content="删除后已分配的租户与角色将同步移除，确定删除？" @ok="remove(record)">
                <a-button type="text" size="small" status="danger">删除</a-button>
              </a-popconfirm>
              <a-button type="text" size="small" @click="openCreate(record)">新增子级</a-button>
            </div>
          </template>
        </a-table-column>
      </template>
    </a-table>
  </PageLayout>

  <a-modal
    v-model:visible="dialogVisible"
    :title="editingId ? '编辑菜单' : '新建菜单'"
    :on-before-ok="submit"
    :ok-loading="saving"
    :mask-closable="false"
    width="560px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <a-form-item label="上级菜单">
        <a-tree-select
          v-model="form.parentId"
          :data="parentTreeData"
          placeholder="不选则为顶级菜单"
          allow-clear
          size="large"
        />
      </a-form-item>
      <div class="form-grid">
        <a-form-item label="菜单名称" required>
          <a-input v-model="form.menuName" placeholder="如 生产管理" />
        </a-form-item>
        <a-form-item label="菜单编码" required>
          <a-input v-model="form.menuCode" placeholder="如 production" />
        </a-form-item>
      </div>
      <div class="form-grid">
        <a-form-item label="菜单类型" required>
          <a-radio-group v-model="form.menuType">
            <a-radio value="DIR">目录</a-radio>
            <a-radio value="MENU">菜单</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item label="图标">
          <a-input v-model="form.icon" placeholder="可填 emoji，如 📋" />
        </a-form-item>
      </div>
      <a-form-item v-if="form.menuType === 'MENU'" label="路由地址">
        <a-input v-model="form.routePath" placeholder="如 /app/production/schedule" />
      </a-form-item>
      <div class="form-grid">
        <a-form-item label="排序">
          <a-input-number v-model="form.sortNo" :min="0" :max="9999" style="width: 100%" />
        </a-form-item>
        <a-form-item label="状态">
          <a-radio-group v-model="form.status">
            <a-radio :value="1">启用</a-radio>
            <a-radio :value="0">停用</a-radio>
          </a-radio-group>
        </a-form-item>
      </div>
      <a-form-item label="备注">
        <a-textarea v-model="form.remark" :max-length="200" show-word-limit placeholder="选填" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import { createMenu, deleteMenu, fetchMenuTree, updateMenu } from '@/api/platform'
import { stripEmptyChildren } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const keyword = ref('')

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({
  parentId: null,
  menuName: '',
  menuCode: '',
  menuType: 'MENU',
  routePath: '',
  icon: '',
  sortNo: 0,
  status: 1,
  remark: ''
})

const totalCount = computed(() => {
  const count = (nodes) =>
    nodes.reduce((sum, node) => sum + 1 + count(node.children || []), 0)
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
          node.menuName.toLowerCase().includes(words) || node.menuCode.toLowerCase().includes(words)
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
      .filter((node) => node.menuType === 'DIR' && node.id !== editingId.value)
      .map((node) => ({
        key: node.id,
        title: node.menuName,
        children: toNode(node.children || [])
      }))
  return [
    { key: 0, title: '顶级菜单', children: toNode(rows.value) }
  ]
})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchMenuTree()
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
    menuName: '',
    menuCode: '',
    menuType: parent ? 'MENU' : 'DIR',
    routePath: '',
    icon: '',
    sortNo: 0,
    status: 1,
    remark: ''
  })
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    parentId: record.parentId || 0,
    menuName: record.menuName,
    menuCode: record.menuCode,
    menuType: record.menuType,
    routePath: record.routePath || '',
    icon: record.icon || '',
    sortNo: record.sortNo ?? 0,
    status: record.status ?? 1,
    remark: record.remark || ''
  })
  dialogVisible.value = true
}

async function submit() {
  if (!form.menuName.trim()) {
    Message.warning('请输入菜单名称')
    return false
  }
  if (!form.menuCode.trim()) {
    Message.warning('请输入菜单编码')
    return false
  }
  if (form.menuType === 'MENU' && !form.routePath.trim()) {
    Message.warning('请输入路由地址')
    return false
  }
  saving.value = true
  try {
    const payload = {
      parentId: form.parentId || 0,
      menuName: form.menuName.trim(),
      menuCode: form.menuCode.trim(),
      menuType: form.menuType,
      routePath: form.menuType === 'MENU' ? form.routePath.trim() : '',
      icon: form.icon,
      sortNo: form.sortNo ?? 0,
      status: form.status,
      remark: form.remark
    }
    if (editingId.value) {
      await updateMenu(editingId.value, payload)
      Message.success('菜单已更新')
    } else {
      await createMenu(payload)
      Message.success('菜单已创建')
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
    await deleteMenu(record.id)
    Message.success('菜单已删除')
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}
</script>

<style scoped>
.menu-name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 500;
}

.menu-name.is-dir {
  font-weight: 700;
  color: var(--text-primary);
}

.menu-icon {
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
