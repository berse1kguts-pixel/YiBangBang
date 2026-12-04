<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="list-title">生产班组</h3>
          <span class="list-count">{{ total }} 个</span>

          <div class="search-composite">
            <a-select
              v-model="processCode"
              class="composite-select"
              placeholder="全部职责"
              allow-clear
              :bordered="false"
              style="width: 112px; flex: 0 0 112px;"
              @change="search"
            >
              <a-option v-for="item in PROCESS_OPTIONS" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <div class="composite-divider"></div>
            <a-select
              v-model="status"
              class="composite-select"
              placeholder="全部状态"
              allow-clear
              :bordered="false"
              style="width: 112px; flex: 0 0 112px;"
              @change="search"
            >
              <a-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-option>
            </a-select>
            <div class="composite-divider"></div>
            <icon-search class="search-ico" />
            <input
              v-model="keyword"
              class="composite-input"
              placeholder="搜索班组编码 / 名称 / 班组长..."
              @keyup.enter="search"
            />
            <button v-if="keyword" class="search-clear" type="button" @click="keyword = ''; search()">×</button>
          </div>
          <a-button type="primary" @click="search">查询</a-button>
          <a-button @click="reset">重置</a-button>
        </div>

        <div class="toolbar-right">
          <a-button type="primary" size="medium" class="btn-create-integrated" @click="openCreate">
            <template #icon><icon-plus /></template>新增班组
          </a-button>
        </div>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1200 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="班组编码" :width="130" ellipsis>
          <template #cell="{ record }">
            <span class="mono bold">{{ record.teamCode }}</span>
          </template>
        </a-table-column>
        <a-table-column title="班组名称" :width="160" ellipsis>
          <template #cell="{ record }">
            <span>{{ record.teamName }}</span>
          </template>
        </a-table-column>
        <a-table-column title="所属车间" :width="120" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.workshop || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="班组职责" :width="230">
          <template #cell="{ record }">
            <div class="process-tags">
              <a-tag v-for="code in record.processCodes" :key="code" size="small" color="arcoblue">
                {{ processLabel(code) }}
              </a-tag>
              <span v-if="!record.processCodes?.length" class="text-muted">-</span>
            </div>
          </template>
        </a-table-column>
        <a-table-column title="班组长" :width="110" align="center">
          <template #cell="{ record }">
            <span>{{ record.leaderName || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="成员数" :width="90" align="center">
          <template #cell="{ record }">
            <span class="text-muted">{{ record.memberCount || 0 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="状态" :width="90" align="center">
          <template #cell="{ record }">
            <a-tag :color="record.status === 'DISABLED' ? 'gray' : 'green'" size="small">
              {{ record.status === 'DISABLED' ? '停用' : '启用' }}
            </a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="120" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-popconfirm content="确定删除该班组？" @ok="remove(record)">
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
    :title="editingId ? '编辑班组' : '新增班组'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="860px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <div class="form-grid">
        <a-form-item label="班组编码" required>
          <a-input v-model="form.teamCode" placeholder="如 CUT-02" />
        </a-form-item>
        <a-form-item label="班组名称" required>
          <a-input v-model="form.teamName" placeholder="如 裁剪二组" />
        </a-form-item>
        <a-form-item label="所属车间">
          <a-input v-model="form.workshop" placeholder="如 裁剪车间" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model="form.status">
            <a-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
      </div>
      <div class="form-grid">
        <a-form-item label="班组职责" required>
          <a-select v-model="form.processCodes" multiple placeholder="请选择裁剪、缝制、包装等职责">
            <a-option v-for="item in PROCESS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="备注">
          <a-textarea v-model="form.remark" :max-length="200" show-word-limit placeholder="选填" />
        </a-form-item>
      </div>
      <a-form-item label="班组成员" required>
        <div class="member-panel">
          <div class="member-toolbar">
            <span class="text-muted">已选 {{ form.members.length }} 人，班组长需在成员中指定</span>
            <a-button type="outline" size="small" @click="openEmployeePicker">选择员工</a-button>
          </div>
          <div class="member-body">
            <a-table
              :data="form.members"
              :pagination="false"
              row-key="userId"
              size="small"
              :scroll="{ y: 132 }"
            >
              <template #columns>
                <a-table-column title="序号" :width="60" align="center">
                  <template #cell="{ rowIndex }">
                    <span class="text-muted">{{ rowIndex + 1 }}</span>
                  </template>
                </a-table-column>
                <a-table-column title="账号" :width="120" ellipsis>
                  <template #cell="{ record }">
                    <span class="mono">{{ record.loginAccount || '-' }}</span>
                  </template>
                </a-table-column>
                <a-table-column title="姓名" :width="100" ellipsis>
                  <template #cell="{ record }">
                    <span>{{ record.userName || '-' }}</span>
                  </template>
                </a-table-column>
                <a-table-column title="部门" :width="130" ellipsis>
                  <template #cell="{ record }">
                    <span class="text-muted">{{ record.deptName || '-' }}</span>
                  </template>
                </a-table-column>
                <a-table-column title="手机号" :width="125">
                  <template #cell="{ record }">
                    <span class="text-muted">{{ record.phone || '-' }}</span>
                  </template>
                </a-table-column>
                <a-table-column title="班组长" :width="85" align="center">
                  <template #cell="{ record }">
                    <a-radio v-model="form.leaderId" :value="record.userId" />
                  </template>
                </a-table-column>
                <a-table-column title="操作" :width="75" align="center">
                  <template #cell="{ record }">
                    <a-button type="text" size="small" status="danger" @click="removeMember(record)">
                      移除
                    </a-button>
                  </template>
                </a-table-column>
              </template>
            </a-table>
          </div>
        </div>
      </a-form-item>
    </a-form>
  </a-modal>

  <a-modal
    v-model:visible="pickerVisible"
    title="选择员工"
    :on-before-ok="confirmPicker"
    :mask-closable="false"
    width="780px"
    unmount-on-close
  >
    <div class="picker-toolbar">
      <a-input
        v-model="pickerKeyword"
        placeholder="搜索账号 / 姓名 / 手机号（仅启用员工）"
        allow-clear
        style="width: 300px"
        @press-enter="searchEmployees"
      />
      <a-button @click="searchEmployees">查询</a-button>
      <span class="text-muted picker-count">已选 {{ pickerSelectedKeys.length }} 人</span>
    </div>
    <div class="picker-body">
      <a-table
        v-model:selected-keys="pickerSelectedKeys"
        :data="employeeRows"
        :loading="employeeLoading"
        :pagination="false"
        :row-selection="{ type: 'checkbox', showCheckedAll: true }"
        row-key="id"
        :scroll="{ y: 300 }"
      >
        <template #columns>
          <a-table-column title="账号" :width="130" ellipsis>
            <template #cell="{ record }">
              <span class="mono">{{ record.username }}</span>
            </template>
          </a-table-column>
          <a-table-column title="姓名" :width="110" ellipsis>
            <template #cell="{ record }">
              <span>{{ record.realName || '-' }}</span>
            </template>
          </a-table-column>
          <a-table-column title="部门" :width="150" ellipsis>
            <template #cell="{ record }">
              <span class="text-muted">{{ record.deptName || '-' }}</span>
            </template>
          </a-table-column>
          <a-table-column title="手机号" :width="140">
            <template #cell="{ record }">
              <span class="text-muted">{{ record.phone || '-' }}</span>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </div>
    <div class="picker-footer">
      <a-pagination
        :total="employeeTotal"
        :current="employeePage"
        :page-size="employeePageSize"
        show-total
        @change="handleEmployeePageChange"
      />
    </div>
  </a-modal>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  createTeam,
  deleteTeam,
  fetchTeamDetail,
  fetchTeamEmployees,
  fetchTeams,
  updateTeam
} from '@/api/team'

const PROCESS_OPTIONS = [
  { value: 'CUTTING', label: '裁剪' },
  { value: 'SEWING', label: '缝制' },
  { value: 'IRONING', label: '整烫' },
  { value: 'PACKING', label: '包装' },
  { value: 'QUALITY', label: '质检' },
  { value: 'WAREHOUSE', label: '仓储' },
  { value: 'OTHER', label: '其他' }
]

const STATUS_OPTIONS = [
  { value: 'ENABLED', label: '启用' },
  { value: 'DISABLED', label: '停用' }
]

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const processCode = ref(undefined)
const status = ref(undefined)
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({
  teamCode: '',
  teamName: '',
  workshop: '',
  processCodes: [],
  leaderId: undefined,
  members: [],
  status: 'ENABLED',
  remark: ''
})

const pickerVisible = ref(false)
const pickerKeyword = ref('')
const pickerSelectedKeys = ref([])
const employeeRows = ref([])
const employeeTotal = ref(0)
const employeePage = ref(1)
const employeePageSize = ref(10)
const employeeLoading = ref(false)
const employeeMap = ref({})

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchTeams({
      page: current.value,
      size: pageSize.value,
      keyword: keyword.value,
      processCode: processCode.value,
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
  processCode.value = undefined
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

function processLabel(code) {
  return PROCESS_OPTIONS.find((item) => item.value === code)?.label || code
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    teamCode: '',
    teamName: '',
    workshop: '',
    processCodes: [],
    leaderId: undefined,
    members: [],
    status: 'ENABLED',
    remark: ''
  })
  dialogVisible.value = true
}

async function openEdit(record) {
  try {
    const detail = await fetchTeamDetail(record.id)
    editingId.value = record.id
    Object.assign(form, {
      teamCode: detail.teamCode || '',
      teamName: detail.teamName || '',
      workshop: detail.workshop || '',
      processCodes: detail.processCodes || [],
      leaderId: detail.leaderId || undefined,
      members: (detail.members || []).map((member) => ({
        userId: member.userId,
        loginAccount: member.loginAccount,
        userName: member.userName,
        deptName: member.deptName,
        phone: member.phone
      })),
      status: detail.status || 'ENABLED',
      remark: detail.remark || ''
    })
    dialogVisible.value = true
  } catch (e) {
    Message.error(e.message)
  }
}

function removeMember(member) {
  form.members = form.members.filter((item) => item.userId !== member.userId)
  if (form.leaderId === member.userId) {
    form.leaderId = undefined
  }
}

function openEmployeePicker() {
  employeeMap.value = {}
  pickerSelectedKeys.value = []
  pickerKeyword.value = ''
  employeePage.value = 1
  pickerVisible.value = true
  loadEmployees()
}

async function loadEmployees() {
  employeeLoading.value = true
  try {
    const data = await fetchTeamEmployees({
      page: employeePage.value,
      size: employeePageSize.value,
      keyword: pickerKeyword.value
    })
    employeeRows.value = data.records || []
    employeeTotal.value = data.total || 0
    employeeRows.value.forEach((user) => {
      employeeMap.value[user.id] = user
    })
  } catch (e) {
    Message.error(e.message)
  } finally {
    employeeLoading.value = false
  }
}

function searchEmployees() {
  employeePage.value = 1
  loadEmployees()
}

function handleEmployeePageChange(page) {
  employeePage.value = page
  loadEmployees()
}

function confirmPicker() {
  if (!pickerSelectedKeys.value.length) {
    Message.warning('请先勾选员工')
    return false
  }
  let added = 0
  pickerSelectedKeys.value.forEach((id) => {
    const user = employeeMap.value[id]
    if (!user || form.members.some((member) => member.userId === id)) {
      return
    }
    form.members.push({
      userId: user.id,
      loginAccount: user.username,
      userName: user.realName || user.username,
      deptName: user.deptName,
      phone: user.phone
    })
    added += 1
  })
  Message.success(added ? `已添加 ${added} 名成员` : '所选员工已在班组中')
  return true
}

async function submitDialog() {
  if (!form.teamCode.trim()) {
    Message.warning('请输入班组编码')
    return false
  }
  if (!form.teamName.trim()) {
    Message.warning('请输入班组名称')
    return false
  }
  if (!form.processCodes.length) {
    Message.warning('请选择班组职责')
    return false
  }
  if (!form.members.length) {
    Message.warning('请选择班组成员')
    return false
  }
  if (!form.leaderId) {
    Message.warning('请在成员中指定班组长')
    return false
  }

  saving.value = true
  try {
    const payload = {
      teamCode: form.teamCode.trim(),
      teamName: form.teamName.trim(),
      workshop: form.workshop,
      processCodes: form.processCodes,
      leaderId: form.leaderId,
      memberIds: form.members.map((member) => member.userId),
      status: form.status,
      remark: form.remark
    }
    if (editingId.value) {
      await updateTeam(editingId.value, payload)
      Message.success('班组已更新')
    } else {
      await createTeam(payload)
      Message.success('班组已创建')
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
    await deleteTeam(record.id)
    Message.success('班组已删除')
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

:deep(.arco-form-item) {
  margin-bottom: 12px;
}

.process-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.member-panel {
  width: 100%;
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
  overflow: hidden;
}

.member-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 12px;
  background: var(--bg-subtle);
  border-bottom: 1px solid var(--border-subtle);
  font-size: 12px;
}

.member-body {
  height: 180px;
  overflow: hidden;
}

.picker-body {
  height: 342px;
  overflow: hidden;
}

.picker-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.picker-count {
  margin-left: auto;
}

.picker-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

/* 统一高级工具栏样式 (对齐 ProductArchive 标杆) */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 10px 14px;
  margin-bottom: 12px;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 10px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  min-width: 0;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  flex: none;
}

.btn-create-integrated {
  border-radius: 8px;
  font-weight: 600;
  box-shadow: 0 2px 6px rgba(var(--primary-6), 0.22);
  transition: all 0.2s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.btn-create-integrated:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 10px rgba(var(--primary-6), 0.32);
}

.list-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
  white-space: nowrap;
}

.list-count {
  font-size: 12px;
  color: var(--color-text-3);
  white-space: nowrap;
}

/* 一体化内嵌搜索栏（完全融入无割裂感） */
.search-composite {
  display: inline-flex;
  align-items: center;
  height: 32px;
  width: 550px;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  box-sizing: border-box;
  padding: 0 8px 0 0;
  transition: all 0.2s ease;
  flex: none;
}
.search-composite:hover {
  border-color: var(--color-border-3, #c9cdd4);
}
.search-composite:focus-within {
  border-color: rgb(var(--primary-6));
  box-shadow: 0 0 0 2px rgba(var(--primary-6), 0.12);
  background: var(--color-bg-2, #ffffff);
}

.search-composite :deep(.composite-select) {
  width: 112px !important;
  flex: 0 0 112px !important;
}
.search-composite :deep(.composite-select .arco-select-view) {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  padding: 0 2px 0 10px !important;
  height: 30px !important;
  line-height: 30px !important;
}
.search-composite :deep(.composite-select .arco-select-view-value) {
  font-size: 13px !important;
  color: var(--color-text-2) !important;
  font-weight: 400 !important;
  overflow: visible !important;
  white-space: nowrap !important;
  text-overflow: clip !important;
}
.search-composite :deep(.composite-select .arco-select-view-suffix) {
  color: var(--color-text-4) !important;
  font-size: 12px !important;
}

.search-composite .composite-divider {
  width: 1px;
  height: 14px;
  background: var(--color-border-2, #e5e6eb);
  flex: 0 0 1px;
  margin: 0 6px 0 2px;
}

.search-composite .search-ico {
  color: var(--color-text-4, #86909c);
  font-size: 14px;
  flex: 0 0 14px;
  margin-right: 6px;
  pointer-events: none;
}

.search-composite .composite-input {
  flex: 1 1 auto;
  min-width: 0;
  height: 100%;
  border: none !important;
  outline: none !important;
  background: transparent !important;
  font-size: 13px;
  color: var(--color-text-1);
  padding: 0;
  box-sizing: border-box;
}
.search-composite .composite-input::placeholder {
  color: var(--color-text-4, #86909c);
}

.search-composite .search-clear {
  width: 16px;
  height: 16px;
  line-height: 14px;
  text-align: center;
  color: var(--color-text-3);
  background: var(--color-fill-2);
  border: none;
  border-radius: 50%;
  cursor: pointer;
  padding: 0;
  margin-left: 6px;
  flex: 0 0 16px;
}
.search-composite .search-clear:hover {
  background: var(--color-fill-3);
  color: var(--color-text-1);
}
</style>
