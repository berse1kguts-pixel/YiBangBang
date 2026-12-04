<template>
  <PageLayout>
    <template #toolbar>
      <a-input
        v-model="keyword"
        placeholder="搜索租户编号 / 企业名称"
        allow-clear
        style="width: 260px"
        @press-enter="search"
      />
      <a-select v-model="status" placeholder="全部状态" allow-clear style="width: 130px">
        <a-option :value="1">正常</a-option>
        <a-option :value="0">停用</a-option>
      </a-select>
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">新建租户</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1120 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="租户编号" data-index="tenantId" :width="130">
          <template #cell="{ record }">
            <span class="tenant-chip mono">{{ record.tenantId }}</span>
          </template>
        </a-table-column>
        <a-table-column title="企业名称" data-index="tenantName" :width="200" />
        <a-table-column title="状态" data-index="status" :width="90">
          <template #cell="{ record }">
            <a-tag v-if="record.status === 1" color="green" size="small">正常</a-tag>
            <a-tag v-else color="gray" size="small">停用</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="备注" data-index="remark" :width="220">
          <template #cell="{ record }">
            <span class="text-muted">{{ record.remark || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="创建时间" data-index="createdTime" :width="160">
          <template #cell="{ record }">
            <span class="text-muted">{{ formatDateTime(record.createdTime) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="170" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-popconfirm content="删除租户将同时清除该租户的用户、角色、部门数据，确定继续？" @ok="remove(record)">
                <a-button type="text" size="small" status="danger">删除</a-button>
              </a-popconfirm>
              <a-dropdown trigger="click" position="br">
                <a-button type="text" size="small">
                  <span class="more-label">更多<icon-down /></span>
                </a-button>
                <template #content>
                  <a-doption @click="openMenuDrawer(record)">
                    <span class="op-item"><icon-menu />分配菜单</span>
                  </a-doption>
                  <a-doption @click="openKingdee(record)">
                    <span class="op-item"><icon-settings />金蝶配置</span>
                  </a-doption>
                  <a-doption @click="openCad(record)">
                    <span class="op-item"><icon-file-image />CAD配置</span>
                  </a-doption>
                  <a-doption @click="openResetPassword(record)">
                    <span class="op-item"><icon-lock />重置密码</span>
                  </a-doption>
                  <a-doption @click="toggleStatus(record)">
                    <span class="op-item">
                      <icon-poweroff />{{ record.status === 1 ? '停用租户' : '启用租户' }}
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
    :title="editingId ? '编辑租户' : '新建租户'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="520px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <a-form-item v-if="editingId" label="租户编号">
        <a-input :model-value="form.tenantId" disabled />
      </a-form-item>
      <a-form-item label="企业名称" required>
        <a-input v-model="form.tenantName" placeholder="请输入企业名称" />
      </a-form-item>
      <a-form-item v-if="!editingId" label="超管初始密码">
        <a-input-password v-model="form.adminPassword" placeholder="不填默认 123456" />
      </a-form-item>
      <a-form-item label="状态">
        <a-radio-group v-model="form.status">
          <a-radio :value="1">正常</a-radio>
          <a-radio :value="0">停用</a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item label="备注">
        <a-textarea v-model="form.remark" :max-length="200" show-word-limit placeholder="选填" />
      </a-form-item>
    </a-form>
    <div v-if="!editingId" class="form-tip">
      租户编号由系统自动生成（从 1001 起依次递增），创建后会自动生成超管账号 admin，并默认授予全部菜单。
    </div>
  </a-modal>

  <a-drawer v-model:visible="menuDrawerVisible" :width="420" title="分配菜单" :mask-closable="false" unmount-on-close>
    <div class="drawer-head">
      <div class="drawer-tenant">{{ activeTenant?.tenantName }}</div>
      <div class="text-muted">租户编号 {{ activeTenant?.tenantId }} · 超管 admin 将拥有勾选的菜单</div>
    </div>
    <a-spin :loading="menuLoading" style="width: 100%">
      <a-tree v-model:checked-keys="checkedMenuIds" :data="menuTreeData" checkable default-expand-all />
    </a-spin>
    <template #footer>
      <div class="drawer-footer">
        <a-button @click="menuDrawerVisible = false">取消</a-button>
        <a-button type="primary" :loading="menuSaving" @click="saveMenus">保存分配</a-button>
      </div>
    </template>
  </a-drawer>

  <a-drawer
    v-model:visible="kingdeeVisible"
    :width="560"
    title="金蝶配置"
    :mask-closable="false"
    unmount-on-close
  >
    <div class="drawer-head">
      <div class="drawer-tenant">{{ activeTenant?.tenantName }}</div>
      <div class="text-muted">
        租户编号 {{ activeTenant?.tenantId }}
        <template v-if="kingdeeForm.lastSyncTime"> · 最近同步 {{ kingdeeForm.lastSyncTime }}</template>
      </div>
    </div>
    <a-spin :loading="kingdeeLoading" style="width: 100%">
      <div class="demo-hint">
        <div class="demo-hint-text">
          没有真实金蝶账套？可载入「华绫制衣」演示账套：模拟登录后返回成衣款式、面料辅料、BOM 用料与即时库存数据。
        </div>
        <a-button size="small" @click="loadKingdeeDemo">载入制衣厂演示账套</a-button>
      </div>
      <a-form :model="kingdeeForm" layout="vertical">
        <a-form-item label="应用ID" required>
          <a-input v-model="kingdeeForm.clientId" placeholder="开放平台「授权信息」中的应用ID" allow-clear />
        </a-form-item>
        <a-form-item label="授权Key" required>
          <a-input v-model="kingdeeForm.appKey" placeholder="开放平台「授权信息」中的授权Key" allow-clear />
        </a-form-item>
        <a-form-item>
          <template #label>
            <span class="label-with-tip">
              授权密钥
              <a-tooltip content="已配置时保持 ****** 即可，留空表示不修改" position="top">
                <icon-question-circle class="label-tip-icon" />
              </a-tooltip>
            </span>
          </template>
          <a-input-password v-model="kingdeeForm.appSecret" placeholder="开放平台「授权信息」中的授权密钥" allow-clear />
        </a-form-item>
        <a-form-item>
          <template #label>
            <span class="label-with-tip">
              签名密钥
              <a-tooltip content="X-Api-Signature 签名密钥，已配置时保持 ****** 即可，留空表示不修改" position="top">
                <icon-question-circle class="label-tip-icon" />
              </a-tooltip>
            </span>
          </template>
          <a-input-password v-model="kingdeeForm.signSecret" placeholder="开放平台「应用详情」中的应用Secret" allow-clear />
        </a-form-item>
        <a-form-item label="API网关">
          <a-input v-model="kingdeeForm.gatewayUrl" placeholder="默认 https://api.kingdee.com" allow-clear />
        </a-form-item>
        <a-form-item label="环境IDC域名">
          <a-input v-model="kingdeeForm.domain" placeholder="如 https://tf.jdy.com" allow-clear />
        </a-form-item>
        <a-form-item label="实例ID">
          <a-input v-model="kingdeeForm.outerInstanceId" placeholder="开放平台「应用详情」中的实例ID，用于同步授权" allow-clear />
        </a-form-item>
        <a-form-item label="账套ID">
          <a-input v-model="kingdeeForm.accountId" placeholder="多账套时用于匹配" allow-clear />
        </a-form-item>
        <a-form-item label="同步策略模式">
          <a-radio-group v-model="kingdeeForm.syncMode" type="button">
            <a-radio value="AUTO">智能双模（公网推荐）</a-radio>
            <a-radio value="POLLING_ONLY">纯定时轮询（本地无公网）</a-radio>
          </a-radio-group>
          <template #extra>
            <div style="font-size: 12px; color: var(--color-text-3); margin-top: 4px; line-height: 1.5;">
              <span v-if="kingdeeForm.syncMode === 'AUTO'">
                🚀 方式1优先：金蝶物料/BOM 发生增改审核时，通过 Webhook 实时秒级精准落库；若订阅失活超 24h 自动激活方式2定时任务兜底接管。
              </span>
              <span v-else>
                🛡️ 适用于工厂内网/无固定公网IP单机部署，完全依赖系统定时任务（或手动点击）由内向外主动拉取金蝶数据。
              </span>
            </div>
          </template>
        </a-form-item>
        <a-form-item label="Webhook 订阅接收状态">
          <div style="display: flex; align-items: center; gap: 8px;">
            <a-tag :color="kingdeeForm.lastWebhookTime ? 'green' : 'gray'">
              {{ kingdeeForm.lastWebhookTime ? '通道活跃' : '暂无心跳' }}
            </a-tag>
            <span style="font-size: 13px; color: var(--color-text-2);">
              {{ kingdeeForm.lastWebhookTime ? `最近收到推送: ${kingdeeForm.lastWebhookTime}` : '尚未接收到金蝶推送（若为本地无公网环境请选择「纯定时轮询」）' }}
            </span>
          </div>
        </a-form-item>
        <div class="form-row">
          <a-form-item label="自动更新密钥">
            <a-switch v-model="kingdeeForm.autoSyncAuth" :checked-value="1" :unchecked-value="0" />
          </a-form-item>
          <a-form-item label="状态">
            <a-switch v-model="kingdeeForm.status" :checked-value="1" :unchecked-value="0" />
          </a-form-item>
        </div>
        <a-form-item label="备注">
          <a-textarea v-model="kingdeeForm.remark" :max-length="200" show-word-limit placeholder="选填" />
        </a-form-item>
      </a-form>
      <div class="form-tip">
        金蝶授权密钥每日刷新：开启「自动更新密钥」后，系统会在每天首次启动及每日 00:10 自动同步最新密钥；
        换取 app-token 失败时也会自动同步一次，无需人工干预。
      </div>
    </a-spin>
    <template #footer>
      <div class="drawer-footer between">
        <div class="footer-left">
          <a-button :loading="kingdeeTesting" @click="testKingdee">测试连接</a-button>
          <a-button :loading="kingdeeSyncing" @click="syncKingdeeAuth">同步授权</a-button>
        </div>
        <div class="footer-right">
          <a-button @click="kingdeeVisible = false">取消</a-button>
          <a-button type="primary" :loading="kingdeeSaving" @click="saveKingdee">保存配置</a-button>
        </div>
      </div>
    </template>
  </a-drawer>

  <a-drawer
    v-model:visible="cadVisible"
    :width="520"
    title="CAD配置"
    :mask-closable="false"
    unmount-on-close
  >
    <div class="drawer-head">
      <div class="drawer-tenant">{{ activeTenant?.tenantName }}</div>
      <div class="text-muted">
        租户编号 {{ activeTenant?.tenantId }} · 状态：{{ activeTenant?.status === 1 ? '已启用' : '已停用' }}
      </div>
    </div>
    <a-spin :loading="cadLoading" style="width: 100%">
      <div class="form-tip">
        用于配置华为云 WebCAD 在线图纸转码授权（AppKey / AppSecret），配置后租户在「制版设计」中可直接在网页免装软件查看版型图纸。
      </div>
      <a-form :model="cadForm" layout="vertical">
        <a-form-item label="服务接入Key (AppKey)" required>
          <a-input v-model="cadForm.appKey" placeholder="请输入 WebCAD 平台的 AppKey" allow-clear />
        </a-form-item>
        <a-form-item>
          <template #label>
            <span class="label-with-tip">
              授权密钥 (AppSecret)
              <a-tooltip content="已配置时保持 ****** 即可，留空表示不修改" position="top">
                <icon-question-circle class="label-tip-icon" />
              </a-tooltip>
            </span>
          </template>
          <a-input-password v-model="cadForm.appSecret" placeholder="请输入 WebCAD 平台的授权密钥" allow-clear />
        </a-form-item>
        <a-form-item label="API网关地址">
          <a-input
            v-model="cadForm.gatewayUrl"
            placeholder="默认 https://2dviewer.apistore.huaweicloud.com/openapi/v1"
            allow-clear
          />
        </a-form-item>
        <a-form-item label="状态">
          <a-radio-group v-model="cadForm.status">
            <a-radio :value="1">启用</a-radio>
            <a-radio :value="0">停用</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item label="备注说明">
          <a-textarea v-model="cadForm.remark" :max-length="200" show-word-limit placeholder="如：用于打样中心 CAD 在线预览" />
        </a-form-item>
      </a-form>
      <div class="form-tip">
        AppSecret 以 AES 密文落库；回显为 ****** 表示已配置过，保持不变即可，输入新值才覆盖。
      </div>
    </a-spin>
    <template #footer>
      <div class="drawer-footer between">
        <div class="footer-left">
          <a-button :loading="cadTesting" @click="testCad">测试连接</a-button>
        </div>
        <div class="footer-right">
          <a-button @click="cadVisible = false">取消</a-button>
          <a-button type="primary" :loading="cadSaving" @click="saveCad">保存</a-button>
        </div>
      </div>
    </template>
  </a-drawer>

  <a-modal
    v-model:visible="passwordVisible"
    title="重置超管密码"
    :on-before-ok="submitPassword"
    :ok-loading="passwordSaving"
    width="440px"
    unmount-on-close
  >
    <div class="text-muted" style="margin-bottom: 12px">
      正在重置「{{ activeTenant?.tenantName }}」超管账号 admin 的密码
    </div>
    <a-input-password v-model="newPassword" placeholder="请输入新密码（至少 6 位）" />
  </a-modal>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import { IconDown, IconFileImage, IconLock, IconMenu, IconPoweroff, IconQuestionCircle, IconSettings } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  assignTenantMenus,
  createTenant,
  deleteTenant,
  fetchMenuTree,
  fetchTenantCadConfig,
  fetchTenantKingdeeConfig,
  fetchTenantMenuIds,
  fetchTenants,
  resetTenantAdminPassword,
  saveTenantCadConfig,
  saveTenantKingdeeConfig,
  syncTenantKingdeeAuth,
  testTenantCadConfig,
  testTenantKingdeeConfig,
  updateTenant,
  updateTenantStatus
} from '@/api/platform'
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
const form = reactive({ tenantId: '', tenantName: '', adminPassword: '', remark: '', status: 1 })

const activeTenant = ref(null)

const menuDrawerVisible = ref(false)
const menuTreeData = ref([])
const checkedMenuIds = ref([])
const menuLoading = ref(false)
const menuSaving = ref(false)

const kingdeeVisible = ref(false)
const kingdeeLoading = ref(false)
const kingdeeSaving = ref(false)
const kingdeeTesting = ref(false)
const kingdeeSyncing = ref(false)
const kingdeeForm = reactive({
  clientId: '',
  appKey: '',
  appSecret: '',
  signSecret: '',
  gatewayUrl: 'https://api.kingdee.com',
  domain: '',
  outerInstanceId: '',
  accountId: '',
  syncMode: 'AUTO',
  lastWebhookTime: '',
  autoSyncAuth: 1,
  status: 1,
  remark: '',
  lastSyncTime: ''
})

// 制衣厂演示账套：与后端 GarmentMockData / KingdeeMockGatewayController 里的常量保持一致。
// gatewayUrl 指向后端自身的模拟网关（SDK 是服务端发起请求，故用 127.0.0.1:8088）。
const KINGDEE_DEMO_CONFIG = {
  clientId: '205022',
  appKey: 'demo_garment_app_key',
  appSecret: 'demo_garment_app_secret',
  signSecret: 'demo_garment_sign_secret',
  gatewayUrl: 'http://127.0.0.1:8088/mock/kingdee',
  domain: 'https://tf.jdy.com',
  outerInstanceId: 'DEMO-GARMENT-2026',
  accountId: 'ACC-HUALING-2026',
  autoSyncAuth: 0,
  status: 1,
  remark: '制衣厂演示账套（模拟金蝶，数据仅供演示，不连真实开放平台）'
}

function loadKingdeeDemo() {
  Object.assign(kingdeeForm, KINGDEE_DEMO_CONFIG)
  Message.success('已载入制衣厂演示账套，点击「测试连接」即可模拟登录金蝶')
}

const passwordVisible = ref(false)
const newPassword = ref('123456')
const passwordSaving = ref(false)

onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const data = await fetchTenants({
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
  Object.assign(form, { tenantId: '', tenantName: '', adminPassword: '', remark: '', status: 1 })
  dialogVisible.value = true
}

function openEdit(record) {
  editingId.value = record.id
  Object.assign(form, {
    tenantId: record.tenantId,
    tenantName: record.tenantName,
    adminPassword: '',
    remark: record.remark || '',
    status: record.status
  })
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.tenantName.trim()) {
    Message.warning('请输入企业名称')
    return false
  }
  saving.value = true
  try {
    const payload = {
      tenantName: form.tenantName.trim(),
      adminPassword: form.adminPassword || undefined,
      remark: form.remark,
      status: form.status
    }
    if (editingId.value) {
      await updateTenant(editingId.value, payload)
      Message.success('租户已更新')
    } else {
      await createTenant(payload)
      Message.success('租户创建成功，超管账号 admin 已开通')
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
    await updateTenantStatus(record.id, next)
    Message.success(next === 1 ? '租户已启用' : '租户已停用')
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}

async function remove(record) {
  try {
    await deleteTenant(record.id)
    Message.success('租户已删除')
    if (rows.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    loadData()
  } catch (e) {
    Message.error(e.message)
  }
}

async function openMenuDrawer(record) {
  activeTenant.value = record
  menuDrawerVisible.value = true
  menuLoading.value = true
  menuTreeData.value = []
  checkedMenuIds.value = []
  try {
    const [tree, ids] = await Promise.all([fetchMenuTree(), fetchTenantMenuIds(record.id)])
    menuTreeData.value = toMenuTreeData(tree)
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
    await assignTenantMenus(activeTenant.value.id, checkedMenuIds.value.map((id) => Number(id)))
    Message.success('菜单分配已保存')
    menuDrawerVisible.value = false
    loadData()
  } catch (e) {
    Message.error(e.message)
  } finally {
    menuSaving.value = false
  }
}

async function openKingdee(record) {
  activeTenant.value = record
  kingdeeVisible.value = true
  kingdeeLoading.value = true
  try {
    const data = await fetchTenantKingdeeConfig(record.id)
    Object.assign(kingdeeForm, {
      clientId: data?.clientId || '',
      appKey: data?.appKey || '',
      appSecret: data?.appSecret || '',
      signSecret: data?.signSecret || '',
      gatewayUrl: data?.gatewayUrl || 'https://api.kingdee.com',
      domain: data?.domain || '',
      outerInstanceId: data?.outerInstanceId || '',
      accountId: data?.accountId || '',
      syncMode: data?.syncMode || 'AUTO',
      lastWebhookTime: data?.lastWebhookTime || '',
      autoSyncAuth: data?.autoSyncAuth ?? 1,
      status: data?.status ?? 1,
      remark: data?.remark || '',
      lastSyncTime: data?.lastSyncTime || ''
    })
  } catch (e) {
    Message.error(e.message)
  } finally {
    kingdeeLoading.value = false
  }
}

function buildKingdeePayload() {
  return {
    clientId: kingdeeForm.clientId,
    appKey: kingdeeForm.appKey,
    appSecret: kingdeeForm.appSecret,
    signSecret: kingdeeForm.signSecret,
    gatewayUrl: kingdeeForm.gatewayUrl,
    domain: kingdeeForm.domain,
    outerInstanceId: kingdeeForm.outerInstanceId,
    accountId: kingdeeForm.accountId,
    syncMode: kingdeeForm.syncMode,
    autoSyncAuth: kingdeeForm.autoSyncAuth,
    status: kingdeeForm.status,
    remark: kingdeeForm.remark
  }
}

async function saveKingdee() {
  if (!kingdeeForm.clientId.trim()) {
    Message.warning('请填写应用ID')
    return
  }
  if (!kingdeeForm.appKey.trim()) {
    Message.warning('请填写授权Key')
    return
  }
  kingdeeSaving.value = true
  try {
    await saveTenantKingdeeConfig(activeTenant.value.id, buildKingdeePayload())
    Message.success('金蝶配置已保存')
    kingdeeVisible.value = false
  } catch (e) {
    Message.error(e.message)
  } finally {
    kingdeeSaving.value = false
  }
}

async function testKingdee() {
  if (!kingdeeForm.clientId.trim() || !kingdeeForm.appKey.trim()) {
    Message.warning('请先填写应用ID与授权Key')
    return
  }
  kingdeeTesting.value = true
  try {
    const res = await testTenantKingdeeConfig(activeTenant.value.id, buildKingdeePayload())
    if (res.success) {
      Message.success(`连接成功（${res.costMs} ms）${res.expireTime ? '，token 有效期至 ' + res.expireTime : ''}`)
    } else {
      Message.error(res.message || '连接失败')
    }
  } catch (e) {
    Message.error(e.message)
  } finally {
    kingdeeTesting.value = false
  }
}

async function syncKingdeeAuth() {
  kingdeeSyncing.value = true
  try {
    const res = await syncTenantKingdeeAuth(activeTenant.value.id)
    if (res.success) {
      Message.success(res.message || '同步授权成功')
      const data = await fetchTenantKingdeeConfig(activeTenant.value.id)
      Object.assign(kingdeeForm, {
        clientId: data?.clientId || '',
        appKey: data?.appKey || '',
        appSecret: data?.appSecret || '',
        signSecret: data?.signSecret || '',
        gatewayUrl: data?.gatewayUrl || 'https://api.kingdee.com',
        domain: data?.domain || '',
        outerInstanceId: data?.outerInstanceId || '',
        accountId: data?.accountId || '',
        syncMode: data?.syncMode || 'AUTO',
        lastWebhookTime: data?.lastWebhookTime || '',
        autoSyncAuth: data?.autoSyncAuth ?? 1,
        status: data?.status ?? 1,
        remark: data?.remark || '',
        lastSyncTime: data?.lastSyncTime || ''
      })
    } else {
      Message.error(res.message || '同步授权失败')
    }
  } catch (e) {
    Message.error(e.message)
  } finally {
    kingdeeSyncing.value = false
  }
}

// ==================== CAD 配置（WebCAD 在线看图授权） ====================
const cadVisible = ref(false)
const cadLoading = ref(false)
const cadSaving = ref(false)
const cadTesting = ref(false)
const cadForm = reactive({
  appKey: '',
  appSecret: '',
  gatewayUrl: 'https://2dviewer.apistore.huaweicloud.com/openapi/v1',
  status: 1,
  remark: ''
})

async function openCad(record) {
  activeTenant.value = record
  cadVisible.value = true
  cadLoading.value = true
  try {
    const data = await fetchTenantCadConfig(record.id)
    Object.assign(cadForm, {
      appKey: data?.appKey || '',
      appSecret: data?.appSecret || '',
      gatewayUrl: data?.gatewayUrl || 'https://2dviewer.apistore.huaweicloud.com/openapi/v1',
      status: data?.status ?? 1,
      remark: data?.remark || ''
    })
  } catch (e) {
    Message.error(e.message)
  } finally {
    cadLoading.value = false
  }
}

function buildCadPayload() {
  return {
    appKey: cadForm.appKey,
    appSecret: cadForm.appSecret,
    gatewayUrl: cadForm.gatewayUrl,
    status: cadForm.status,
    remark: cadForm.remark
  }
}

async function saveCad() {
  if (!cadForm.appKey.trim()) {
    Message.warning('请填写服务接入Key AppKey')
    return
  }
  cadSaving.value = true
  try {
    await saveTenantCadConfig(activeTenant.value.id, buildCadPayload())
    Message.success('CAD 配置已保存')
    cadVisible.value = false
  } catch (e) {
    Message.error(e.message)
  } finally {
    cadSaving.value = false
  }
}

async function testCad() {
  if (!cadForm.appKey.trim()) {
    Message.warning('请先填写服务接入Key AppKey')
    return
  }
  cadTesting.value = true
  try {
    const res = await testTenantCadConfig(activeTenant.value.id, buildCadPayload())
    if (res.success) {
      Message.success(`连接成功（${res.costMs} ms）`)
    } else {
      Message.error(res.message || '连接失败')
    }
  } catch (e) {
    Message.error(e.message)
  } finally {
    cadTesting.value = false
  }
}

function openResetPassword(record) {
  activeTenant.value = record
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
    await resetTenantAdminPassword(activeTenant.value.id, newPassword.value)
    Message.success('超管密码已重置')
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
.tenant-chip {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 5px;
  background: var(--accent-soft);
  border: 1px solid var(--accent-border);
  color: var(--accent-primary);
  font-size: 12px;
  font-weight: 600;
}

.form-tip {
  margin-top: 4px;
  padding: 9px 12px;
  border-radius: 7px;
  background: var(--bg-subtle);
  border: 1px dashed var(--border-subtle);
  font-size: 12px;
  color: var(--text-muted);
}

.drawer-head {
  margin-bottom: 14px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-subtle);
}

.drawer-tenant {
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

.drawer-footer.between {
  justify-content: space-between;
}

.footer-left,
.footer-right {
  display: flex;
  gap: 10px;
}

.form-row {
  display: flex;
  gap: 32px;
}

.label-with-tip {
  display: inline-flex;
  align-items: center;
}

.label-tip-icon {
  margin-left: 4px;
  font-size: 13px;
  color: var(--text-muted);
  cursor: help;
}

.label-tip-icon:hover {
  color: var(--accent-primary);
}

.demo-hint {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 10px 12px;
  border: 1px solid var(--border-color, #e5e6eb);
  border-radius: 6px;
  background-color: var(--bg-surface, #fff);
}

.demo-hint-text {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-muted, #86909c);
}

.demo-hint .arco-btn {
  flex: none;
  white-space: nowrap;
}
</style>
