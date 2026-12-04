<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索角色名称 / 编码"
        allow-clear
        style="width: 240px"
        @press-enter="search"
      />
      <a-select v-model="status" placeholder="全部状态" allow-clear style="width: 130px">
        <a-option :value="1">启用</a-option>
        <a-option :value="0">停用</a-option>
      </a-select>
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">新建角色</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 900 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="角色名称" data-index="roleName" :width="180" />
        <a-table-column title="角色编码" data-index="roleCode" :width="180">
          <template #cell="{ record }">
            <span class="mono text-muted">{{ record.roleCode }}</span>
          </template>
        </a-table-column>
        <a-table-column title="备注" data-index="remark" :width="220">
          <template #cell="{ record }">
            <span class="text-muted">{{ record.remark || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="状态" data-index="status" :width="90">
          <template #cell="{ record }">
            <a-tag v-if="record.status === 1" color="green" size="small">启用</a-tag>
            <a-tag v-else color="gray" size="small">停用</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="创建时间" data-index="createdTime" :width="170">
          <template #cell="{ record }">
            <span class="text-muted">{{ formatDateTime(record.createdTime) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="190" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-popconfirm content="确定删除该角色？" @ok="remove(record)">
                <a-button type="text" size="small" status="danger">删除</a-button>
              </a-popconfirm>
              <a-button type="text" size="small" @click="openMenuDrawer(record)">分配菜单</a-button>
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
    :title="editingId ? '编辑角色' : '新建角色'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="500px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <a-form-item label="角色名称" required>
        <a-input v-model="form.roleName" placeholder="如 生产主管" />
      </a-form-item>
      <a-form-item label="角色编码" required>
        <a-input v-model="form.roleCode" placeholder="如 production_manager" />
      </a-form-item>
      <a-form-item label="状态">
        <a-radio-group v-model="form.status">
          <a-radio :value="1">启用</a-radio>
          <a-radio :value="0">停用</a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item label="备注">
        <a-textarea v-model="form.remark" :max-length="200" show-word-limit placeholder="选填" />
      </a-form-item>
    </a-form>
  </a-modal>

  <a-drawer v-model:visible="menuDrawerVisible" :width="420" title="分配菜单" :mask-closable="false" unmount-on-close>
    <div class="drawer-head">
      <div class="drawer-title">{{ activeRole?.roleName }}</div>
      <div class="text-muted">仅可选择租户已开通的菜单，勾选后该角色用户即可访问</div>
    </div>
    <a-spin :loading="menuLoading" style="width: 100%">
      <div v-if="!menuLoading && !menuTreeData.length" class="page-empty" style="height: 120px">
        租户暂未开通任何菜单
      </div>
      <a-tree
        v-else
        v-model:checked-keys="checkedMenuIds"
        :data="menuTreeData"
        checkable
        default-expand-all
      />
    </a-spin>
    <template #footer>
      <div class="drawer-footer">
        <a-button @click="menuDrawerVisible = false">取消</a-button>
        <a-button type="primary" :loading="menuSaving" @click="saveMenus">保存分配</a-button>
      </div>
    </template>
  </a-drawer>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  assignRoleMenus,
  createRole,
  deleteRole,
  fetchRoleMenuIds,
  fetchRoles,
  fetchTenantMenuTree,
  updateRole
} from '@/api/tenant'
import { formatDateTime, toMenuTreeData } from '@/utils/format'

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
const form = reactive({ roleName: '', roleCode: '', remark: '', status: 1 })

const activeRole = ref(null)
const menuDrawerVisible = ref(false)
const menuTreeData = ref([])
const checkedMenuIds = ref([])
const menuLoading = ref(false)
const menuSaving = ref(false)

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchRoles({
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
  Object.assign(form, { roleName: '', roleCode: '', remark: '', status: 1 })
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    roleName: record.roleName,
    roleCode: record.roleCode,
    remark: record.remark || '',
    status: record.status
  })
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.roleName.trim()) {
    Message.warning('请输入角色名称')
    return false
  }
  if (!form.roleCode.trim()) {
    Message.warning('请输入角色编码')
    return false
  }
  saving.value = true
  try {
    const payload = {
      roleName: form.roleName.trim(),
      roleCode: form.roleCode.trim(),
      remark: form.remark,
      status: form.status
    }
    if (editingId.value) {
      await updateRole(editingId.value, payload)
      Message.success('角色已更新')
    } else {
      await createRole(payload)
      Message.success('角色已创建')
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
    await deleteRole(record.id)
    Message.success('角色已删除')
    if (rows.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}

async function openMenuDrawer(record) {
  activeRole.value = record
  menuDrawerVisible.value = true
  menuLoading.value = true
  menuTreeData.value = []
  checkedMenuIds.value = []
  try {
    const [tree, ids] = await Promise.all([fetchTenantMenuTree(), fetchRoleMenuIds(record.id)])
    menuTreeData.value = toMenuTreeData(tree || [])
    checkedMenuIds.value = (ids || []).map((id) => String(id))
  } catch (e) {
    Message.error(e.message)
  } finally {
    menuLoading.value = false
  }
}

async function saveMenus() {
  menuSaving.value = true
  try {
    await assignRoleMenus(activeRole.value.id, checkedMenuIds.value.map((id) => Number(id)))
    Message.success('菜单分配已保存')
    menuDrawerVisible.value = false
  } catch (e) {
    Message.error(e.message)
  } finally {
    menuSaving.value = false
  }
}
</script>

<style scoped>
.drawer-head {
  margin-bottom: 14px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-subtle);
}

.drawer-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
