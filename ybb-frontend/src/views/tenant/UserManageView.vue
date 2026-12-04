<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索账号 / 姓名"
        allow-clear
        style="width: 240px"
        @press-enter="search"
      />
      <a-select v-model="status" placeholder="全部状态" allow-clear style="width: 130px">
        <a-option :value="1">正常</a-option>
        <a-option :value="0">停用</a-option>
      </a-select>
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">新建用户</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1080 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="账号" data-index="username" :width="160">
          <template #cell="{ record }">
            <span class="mono">{{ record.username }}</span>
            <a-tag v-if="record.isAdmin === 1" color="arcoblue" size="small" style="margin-left: 8px">
              超管
            </a-tag>
          </template>
        </a-table-column>
        <a-table-column title="姓名" data-index="realName" :width="120" />
        <a-table-column title="部门" data-index="deptName" :width="150">
          <template #cell="{ record }">
            <span class="text-muted">{{ record.deptName || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="角色" data-index="roleNames" :width="200">
          <template #cell="{ record }">
            <template v-if="record.roleNames && record.roleNames.length">
              <a-tag v-for="name in record.roleNames" :key="name" size="small" style="margin-right: 4px">
                {{ name }}
              </a-tag>
            </template>
            <span v-else class="text-muted">-</span>
          </template>
        </a-table-column>
        <a-table-column title="手机号" data-index="phone" :width="140">
          <template #cell="{ record }">
            <span class="text-muted">{{ record.phone || '-' }}</span>
          </template>
        </a-table-column>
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
        <a-table-column title="操作" :width="170" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-popconfirm content="确定删除该用户？" @ok="remove(record)">
                <a-button type="text" size="small" status="danger" :disabled="record.isAdmin === 1">
                  删除
                </a-button>
              </a-popconfirm>
              <a-dropdown trigger="click" position="br">
                <a-button type="text" size="small">
                  <span class="more-label">更多<icon-down /></span>
                </a-button>
                <template #content>
                  <a-doption @click="openResetPassword(record)">
                    <span class="op-item"><icon-lock />重置密码</span>
                  </a-doption>
                  <a-doption :disabled="record.isAdmin === 1" @click="toggleStatus(record)">
                    <span class="op-item">
                      <icon-poweroff />{{ record.status === 1 ? '停用账号' : '启用账号' }}
                    </span>
                  </a-doption>
                </template>
              </a-dropdown>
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
    :title="editingId ? '编辑用户' : '新建用户'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="560px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <div class="form-grid">
        <a-form-item label="账号" required>
          <a-input v-model="form.username" :disabled="!!editingId" placeholder="登录账号" />
        </a-form-item>
        <a-form-item v-if="!editingId" label="初始密码">
          <a-input-password v-model="form.password" placeholder="不填默认 123456" />
        </a-form-item>
      </div>
      <div class="form-grid">
        <a-form-item label="姓名" required>
          <a-input v-model="form.realName" placeholder="请输入姓名" />
        </a-form-item>
        <a-form-item label="手机号">
          <a-input v-model="form.phone" placeholder="选填" />
        </a-form-item>
      </div>
      <div class="form-grid">
        <a-form-item label="部门">
          <a-tree-select
            v-model="form.deptId"
            :data="deptTreeData"
            placeholder="请选择部门"
            allow-clear
          />
        </a-form-item>
        <a-form-item label="角色">
          <a-select v-model="form.roleIds" multiple placeholder="请选择角色" allow-clear>
            <a-option v-for="role in roleOptions" :key="role.id" :value="role.id">
              {{ role.roleName }}
            </a-option>
          </a-select>
        </a-form-item>
      </div>
      <div class="form-grid">
        <a-form-item label="移动端工位视角">
          <a-select v-model="form.mobileView" placeholder="决定工位端登录后看到的界面">
            <a-option value="WORKER">加工工人</a-option>
            <a-option value="QC">质检工人</a-option>
            <a-option value="LEADER">组长</a-option>
            <a-option value="MANAGER">车间主任</a-option>
            <a-option value="BOSS">老板</a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="邮箱">
          <a-input v-model="form.email" placeholder="选填" />
        </a-form-item>
      </div>
      <a-form-item label="状态">
        <a-radio-group v-model="form.status">
          <a-radio :value="1">正常</a-radio>
          <a-radio :value="0">停用</a-radio>
        </a-radio-group>
      </a-form-item>
    </a-form>
  </a-modal>

  <a-modal
    v-model:visible="passwordVisible"
    title="重置密码"
    :on-before-ok="submitPassword"
    :ok-loading="passwordSaving"
    width="440px"
    unmount-on-close
  >
    <div class="text-muted" style="margin-bottom: 12px">
      正在重置用户「{{ activeUser?.realName }}」的密码
    </div>
    <a-input-password v-model="newPassword" placeholder="请输入新密码（至少 6 位）" />
  </a-modal>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import { IconDown, IconLock, IconPoweroff } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  createUser,
  deleteUser,
  fetchAllRoles,
  fetchDeptTree,
  fetchUsers,
  resetUserPassword,
  updateUser,
  updateUserStatus
} from '@/api/tenant'
import { formatDateTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const status = ref(undefined)
const loading = ref(false)

const roleOptions = ref([])
const deptTreeData = ref([])

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({
  username: '',
  password: '',
  realName: '',
  phone: '',
  email: '',
  deptId: null,
  roleIds: [],
  mobileView: 'WORKER',
  status: 1
})

const activeUser = ref(null)
const passwordVisible = ref(false)
const newPassword = ref('123456')
const passwordSaving = ref(false)

onMounted(() => {
  loadData()
  loadOptions()
})

async function loadData() {
  loading.value = true
  try {
    const data = await fetchUsers({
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

async function loadOptions() {
  try {
    const [roles, depts] = await Promise.all([fetchAllRoles(), fetchDeptTree()])
    roleOptions.value = roles || []
    deptTreeData.value = toDeptTree(depts || [])
  } catch (e) {
    Message.error(e.message)
  }
}

function toDeptTree(nodes) {
  return nodes.map((node) => ({
    key: node.id,
    title: node.deptName,
    children: node.children && node.children.length ? toDeptTree(node.children) : undefined
  }))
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
  Object.assign(form, {
    username: '',
    password: '',
    realName: '',
    phone: '',
    email: '',
    deptId: null,
    roleIds: [],
    mobileView: 'WORKER',
    status: 1
  })
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    username: record.username,
    password: '',
    realName: record.realName,
    phone: record.phone || '',
    email: record.email || '',
    deptId: record.deptId || null,
    roleIds: record.roleIds || [],
    mobileView: record.mobileView || 'WORKER',
    status: record.status
  })
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.username.trim()) {
    Message.warning('请输入账号')
    return false
  }
  if (!form.realName.trim()) {
    Message.warning('请输入姓名')
    return false
  }
  if (!editingId.value && form.password && form.password.length < 6) {
    Message.warning('密码至少 6 位')
    return false
  }
  saving.value = true
  try {
    const payload = {
      username: form.username.trim(),
      password: form.password || undefined,
      realName: form.realName.trim(),
      phone: form.phone,
      email: form.email,
      deptId: form.deptId || null,
      roleIds: form.roleIds,
      mobileView: form.mobileView,
      status: form.status
    }
    if (editingId.value) {
      await updateUser(editingId.value, payload)
      Message.success('用户已更新')
    } else {
      await createUser(payload)
      Message.success('用户已创建')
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
  const next = record.status === 1 ? 0 : 1
  try {
    await updateUserStatus(record.id, next)
    Message.success(next === 1 ? '用户已启用' : '用户已停用')
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}

async function remove(record) {
  try {
    await deleteUser(record.id)
    Message.success('用户已删除')
    if (rows.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}

function openResetPassword(record) {
  activeUser.value = record
  newPassword.value = '123456'
  passwordVisible.value = true
}

async function submitPassword() {
  if (!newPassword.value || newPassword.value.length < 6) {
    Message.warning('密码至少 6 位')
    return false
  }
  passwordSaving.value = true
  try {
    await resetUserPassword(activeUser.value.id, newPassword.value)
    Message.success('密码已重置')
    passwordVisible.value = false
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    passwordSaving.value = false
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
