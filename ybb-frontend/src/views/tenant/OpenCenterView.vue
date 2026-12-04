<template>
  <PageLayout>
    <div class="open-center-page">
      <!-- 顶部：多应用切换与新建栏 -->
      <div class="app-selector-bar">
            <div class="app-selector-list">
              <div
                v-for="item in appList"
                :key="item.id"
                class="app-pill"
                :class="{ active: item.id === selectedAppId }"
                @click="selectApp(item)"
              >
                <span class="app-dot" :class="item.status === 1 ? 'on' : 'off'"></span>
                <span class="app-pill-name">{{ item.appName }}</span>
                <a-tag size="small" :color="appTypeColor(item.appType)">{{ appTypeLabel(item.appType) }}</a-tag>
              </div>
            </div>
            <a-button type="primary" size="small" @click="openCreateModal">
              + 新建授权应用
            </a-button>
          </div>

          <div class="top-grid">
            <!-- 左侧：OAuth 2.0 凭证与权限控制 -->
            <div class="panel-card">
              <div class="card-head">
                <div>
                  <div class="card-title">
                    {{ app.appName || '授权应用' }}
                    <a-tag size="small" :color="appTypeColor(app.appType)" style="margin-left: 6px">
                      {{ appTypeLabel(app.appType) }}
                    </a-tag>
                  </div>
                  <div class="card-sub">永久授权码凭证（重置后新密钥同样永久有效）</div>
                </div>
                <a-space>
                  <a-switch
                    :model-value="app.status === 1"
                    :loading="saving"
                    checked-text="已启用"
                    unchecked-text="已停用"
                    @change="handleToggleStatus"
                  />
                  <a-popconfirm
                    v-if="appList.length > 1"
                    content="确定删除该授权应用吗？删除后使用该凭证的系统将无法接入。"
                    @ok="handleDeleteApp"
                  >
                    <a-button size="mini" status="danger" type="text">删除</a-button>
                  </a-popconfirm>
                </a-space>
              </div>

              <a-spin :loading="loading" style="width: 100%">
                <div class="cred-box">
                  <div class="cred-row">
                    <span class="cred-label">应用名称</span>
                    <a-input v-model="form.appName" size="small" style="max-width: 260px" />
                  </div>
                  <div class="cred-row">
                    <span class="cred-label">Client ID</span>
                    <div class="cred-val-wrap">
                      <code class="mono-code">{{ app.clientId || '-' }}</code>
                      <a-button size="mini" type="text" @click="copyText(app.clientId, 'Client ID')">复制</a-button>
                    </div>
                  </div>
                  <div class="cred-row">
                    <span class="cred-label">Client Secret</span>
                    <div class="cred-val-wrap">
                      <code class="mono-code">
                        {{ showSecret ? (app.clientSecret || '-') : maskedSecret }}
                      </code>
                      <a-button size="mini" type="text" @click="showSecret = !showSecret">
                        {{ showSecret ? '隐藏' : '查看' }}
                      </a-button>
                      <a-button size="mini" type="text" @click="copyText(app.clientSecret, 'Client Secret')">复制</a-button>
                      <a-popconfirm
                        content="重置后旧密钥将立即失效，已接入的 AI 工具需更新密钥，确认重置？"
                        @ok="handleResetSecret"
                      >
                        <a-button size="mini" type="text" status="danger">重置密钥</a-button>
                      </a-popconfirm>
                    </div>
                  </div>
                  <div class="cred-row">
                    <span class="cred-label">OAuth Token 地址</span>
                    <div class="cred-val-wrap">
                      <code class="mono-code">{{ oauthTokenUrl }}</code>
                      <a-button size="mini" type="text" @click="copyText(oauthTokenUrl, 'Token 地址')">复制</a-button>
                    </div>
                  </div>
                  <div class="cred-row">
                    <span class="cred-label">自解密永久码</span>
                    <div class="cred-val-wrap">
                      <code class="mono-code">{{ app.permanentToken || '-' }}</code>
                      <a-button size="mini" type="text" @click="copyText(app.permanentToken, '自解密永久授权码')">复制</a-button>
                    </div>
                  </div>
                </div>

                <div class="scope-section">
                  <div class="scope-title">授权数据范围（Scope 白名单，默认仅开放只读查询）</div>
                  <a-checkbox-group v-model="form.scopes" direction="vertical" class="scope-list">
                    <a-checkbox v-for="item in availableScopes" :key="item.code" :value="item.code">
                      <span class="scope-code">{{ item.code }}</span>
                      <span class="scope-desc">{{ item.description }}</span>
                    </a-checkbox>
                  </a-checkbox-group>
                </div>

                <div class="card-actions">
                  <a-button type="primary" size="small" :loading="saving" @click="handleSaveConfig">
                    保存授权配置
                  </a-button>
                  <a-button size="small" :loading="tokenLoading" @click="handleGenerateTestToken">
                    一键生成 Access Token（2小时有效）
                  </a-button>
                </div>
              </a-spin>
            </div>

            <!-- 右侧：按应用类型动态切换接入指引 -->
            <div class="panel-card">
              <!-- 场景 A: 吊挂数采推送应用 (HANGER) -->
              <template v-if="app.appType === 'HANGER'">
                <div class="card-head">
                  <div>
                    <div class="card-title">吊挂数采边缘客户端接入指引</div>
                    <div class="card-sub">工控机 7×24 小时无人值守运行，永久授权码免过期</div>
                  </div>
                  <a-tag color="orangered" size="small">边缘推送</a-tag>
                </div>

                <div class="endpoint-bar">
                  <span class="ep-label">推送网关：</span>
                  <code class="mono-code">{{ originUrl }}/api/open/v1/hanger/push</code>
                  <a-button size="mini" type="text" @click="copyText(`${originUrl}/api/open/v1/hanger/push`, '推送网关')">复制</a-button>
                </div>

                <div class="json-header">
                  <span>数采客户端「云端 MES 对接」填入参数</span>
                  <a-button size="mini" type="outline" @click="copyText(hangerSetupText, '数采对接参数')">
                    一键复制全部参数
                  </a-button>
                </div>
                <pre class="code-preview">{{ hangerSetupText }}</pre>

                <div class="openapi-summary">
                  <div class="scope-title">吊挂开放端点（使用 X-Client-Id 与 X-Client-Secret 请求头鉴权）</div>
                  <div class="api-chips">
                    <a-tag size="small">POST /api/open/v1/hanger/push (批量上报产量)</a-tag>
                    <a-tag size="small">GET /api/open/v1/hanger/ping (校验永久授权)</a-tag>
                  </div>
                </div>
              </template>

              <!-- 场景 B: MCP 智能体应用 (MCP) -->
              <template v-else-if="app.appType === 'MCP'">
                <div class="card-head">
                  <div>
                    <div class="card-title">MCP Server 快速接入（AI 智能体应用）</div>
                    <div class="card-sub">支持 Cursor、Claude、Cherry Studio、Dify 等兼容 Streamable HTTP 的客户端</div>
                  </div>
                  <a-tag color="purple" size="small">JSON-RPC 2.0</a-tag>
                </div>

                <div class="endpoint-bar">
                  <span class="ep-label">MCP 端点：</span>
                  <code class="mono-code">{{ mcpEndpoint }}</code>
                  <a-button size="mini" type="text" @click="copyText(mcpEndpoint, 'MCP 端点')">复制</a-button>
                </div>

                <div class="json-header">
                  <span>客户端 MCP 配置模板（直接复制粘贴即可使用）</span>
                  <a-button size="mini" type="outline" @click="copyText(mcpJsonConfig, 'MCP 配置 JSON')">
                    一键复制配置
                  </a-button>
                </div>
                <pre class="code-preview">{{ mcpJsonConfig }}</pre>
              </template>

              <!-- 场景 C: 三方系统 API 应用 (API) -->
              <template v-else>
                <div class="card-head">
                  <div>
                    <div class="card-title">三方系统 OpenAPI v1 接入</div>
                    <div class="card-sub">支持永久请求头（X-Client-Id / X-Client-Secret）或 Bearer Access Token</div>
                  </div>
                  <a-tag color="arcoblue" size="small">REST OpenAPI</a-tag>
                </div>

                <div class="endpoint-bar">
                  <span class="ep-label">Token 端点：</span>
                  <code class="mono-code">{{ oauthTokenUrl }}</code>
                  <a-button size="mini" type="text" @click="copyText(oauthTokenUrl, 'Token 端点')">复制</a-button>
                </div>

                <div class="json-header">
                  <span>永久授权调用请求头示例（推荐三方系统直连）</span>
                  <a-button size="mini" type="outline" @click="copyText(apiHeaderExample, '请求头示例')">
                    一键复制示例
                  </a-button>
                </div>
                <pre class="code-preview">{{ apiHeaderExample }}</pre>

                <div class="openapi-summary">
                  <div class="scope-title">已发布的 OpenAPI v1 端点</div>
                  <div class="api-chips">
                    <a-tag size="small">GET /api/open/v1/board/boss</a-tag>
                    <a-tag size="small">GET /api/open/v1/board/manager</a-tag>
                    <a-tag size="small">GET /api/open/v1/tasks</a-tag>
                    <a-tag size="small">GET /api/open/v1/products</a-tag>
                    <a-tag size="small">GET /api/open/v1/inventory</a-tag>
                    <a-tag size="small">GET /api/open/v1/qc/summary</a-tag>
                  </div>
                </div>
              </template>
            </div>
          </div>

          <!-- 底部：调用审计日志 -->
          <div class="panel-card audit-card">
            <div class="card-head">
              <div>
                <div class="card-title">开放中心与 MCP 调用审计日志</div>
                <div class="card-sub">全量记录每次 AI 工具调用、OpenAPI 拉数及 OAuth 换票情况</div>
              </div>
              <a-space>
                <a-select
                  v-model="logChannel"
                  placeholder="全部通道"
                  allow-clear
                  size="small"
                  style="width: 130px"
                  @change="loadLogs(1)"
                >
                  <a-option value="MCP">MCP</a-option>
                  <a-option value="OPENAPI">OPENAPI</a-option>
                  <a-option value="OAUTH">OAUTH</a-option>
                </a-select>
                <a-button size="small" @click="loadLogs()">刷新</a-button>
              </a-space>
            </div>

            <a-table
              :data="logs"
              :loading="logsLoading"
              :pagination="false"
              size="small"
              row-key="id"
            >
              <template #columns>
                <a-table-column title="调用时间" :width="170">
                  <template #cell="{ record }">
                    {{ formatDateTime(record.createdTime) }}
                  </template>
                </a-table-column>
                <a-table-column title="通道" :width="100" align="center">
                  <template #cell="{ record }">
                    <a-tag :color="channelColor(record.channel)" size="small">{{ record.channel }}</a-tag>
                  </template>
                </a-table-column>
                <a-table-column title="工具 / 接口" data-index="actionName" :width="240" />
                <a-table-column title="校验 Scope" data-index="scope" :width="160" />
                <a-table-column title="参数摘要" data-index="paramsSummary" ellipsis tooltip />
                <a-table-column title="状态" :width="90" align="center">
                  <template #cell="{ record }">
                    <a-tag :color="record.success === 1 ? 'green' : 'red'" size="small">
                      {{ record.success === 1 ? '成功' : '失败' }}
                    </a-tag>
                  </template>
                </a-table-column>
                <a-table-column title="耗时" :width="90" align="right">
                  <template #cell="{ record }">{{ record.durationMs }} ms</template>
                </a-table-column>
                <a-table-column title="错误信息" data-index="errorMsg" ellipsis tooltip />
              </template>
            </a-table>

            <div class="pagination-bar">
              <a-pagination
                :current="logPage"
                :page-size="logPageSize"
                :total="logTotal"
                size="small"
                show-total
                @change="loadLogs"
              />
            </div>
          </div>


      <!-- 新建授权应用弹窗 -->
      <a-modal
        v-model:visible="createModalVisible"
        title="新建授权应用"
        :ok-loading="creating"
        @ok="handleCreateApp"
      >
        <a-form :model="createForm" layout="vertical">
          <a-form-item label="应用类型" required>
            <a-radio-group v-model="createForm.appType" type="button" style="width: 100%" @change="onCreateTypeChange">
              <a-radio value="API">三方系统 API</a-radio>
              <a-radio value="MCP">MCP 智能体 (Agent)</a-radio>
              <a-radio value="HANGER">吊挂数采推送</a-radio>
            </a-radio-group>
          </a-form-item>
          <a-form-item label="应用名称" required>
            <a-input v-model="createForm.appName" placeholder="如：一车间杰克吊挂采集 / 老板Cursor助手 / 金蝶对接" />
          </a-form-item>
          <a-form-item label="备注说明">
            <a-input v-model="createForm.remark" placeholder="可选，说明该应用部署位置或用途" />
          </a-form-item>
        </a-form>
      </a-modal>
    </div>
  </PageLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import { formatDateTime } from '@/utils/format'
import {
  fetchOpenApps,
  createOpenApp,
  updateOpenApp,
  resetOpenAppSecretById,
  issueOpenAppTestTokenById,
  deleteOpenApp,
  fetchOpenAuditLogs
} from '@/api/openCenter'

// ----------------- 数据开放与 MCP -----------------
const loading = ref(false)
const saving = ref(false)
const tokenLoading = ref(false)
const showSecret = ref(false)
const generatedToken = ref('')

const appList = ref([])
const selectedAppId = ref(null)
const app = ref({})
const availableScopes = ref([])
const form = reactive({
  appName: '',
  scopes: []
})

const createModalVisible = ref(false)
const creating = ref(false)
const createForm = reactive({
  appType: 'HANGER',
  appName: '车间吊挂数采终端',
  remark: ''
})

const logs = ref([])
const logsLoading = ref(false)
const logChannel = ref(undefined)
const logPage = ref(1)
const logPageSize = 10
const logTotal = ref(0)

const originUrl = computed(() => window.location.origin)
const mcpEndpoint = computed(() => `${originUrl.value}/api/open/mcp`)
const oauthTokenUrl = computed(() => `${originUrl.value}/api/open/oauth/token`)

const maskedSecret = computed(() => {
  const s = app.value.clientSecret || ''
  if (s.length <= 8) return '********'
  return `${s.slice(0, 4)}****************${s.slice(-4)}`
})

const mcpJsonConfig = computed(() => {
  const tokenPlaceholder = generatedToken.value || '<先点击左侧“一键生成 Access Token”或用 client_credentials 换取>'
  return JSON.stringify(
    {
      mcpServers: {
        'ybb-mes': {
          url: mcpEndpoint.value,
          transport: 'streamable-http',
          headers: {
            Authorization: `Bearer ${tokenPlaceholder}`
          }
        }
      }
    },
    null,
    2
  )
})

const hangerSetupText = computed(() => {
  const gatewayHost = `${window.location.protocol}//${window.location.hostname}:8089`
  return [
    `# 独立常驻网关地址（与租户后台隔离，7×24 永不停机）`,
    `独立网关地址: ${gatewayHost}/api/open/v1/hanger/push`,
    `自解密永久授权码 (X-Permanent-Token): ${app.value.permanentToken || '-'}`,
    `应用 Client ID: ${app.value.clientId || '-'}`,
    `永久密钥 (Client Secret): ${app.value.clientSecret || '-'}`
  ].join('\n')
})

const apiHeaderExample = computed(() => {
  return [
    `# 方式一：本地自解密永久授权码（0数据库开销，永不过期）`,
    `X-Permanent-Token: ${app.value.permanentToken || '-'}`,
    ``,
    `# 方式二：永久应用凭证请求头`,
    `X-Client-Id: ${app.value.clientId || '-'}`,
    `X-Client-Secret: ${app.value.clientSecret || '<您的Client Secret>'}`,
    ``,
    `# 方式三：标准 OAuth 2.0 Bearer Token`,
    `Authorization: Bearer ${generatedToken.value || '<点击左侧“一键生成 Access Token”>'}`
  ].join('\n')
})

function appTypeLabel(type) {
  if (type === 'MCP') return 'MCP 智能体'
  if (type === 'HANGER') return '吊挂数采推送'
  return '三方 API'
}

function appTypeColor(type) {
  if (type === 'MCP') return 'purple'
  if (type === 'HANGER') return 'orangered'
  return 'arcoblue'
}

function selectApp(item) {
  selectedAppId.value = item.id
  app.value = item
  form.appName = item.appName || ''
  form.scopes = [...(item.scopes || [])]
  generatedToken.value = ''
  showSecret.value = false
}

function openCreateModal() {
  createForm.appType = 'HANGER'
  createForm.appName = '车间吊挂数采终端'
  createForm.remark = ''
  createModalVisible.value = true
}

function onCreateTypeChange(val) {
  if (val === 'HANGER') createForm.appName = '车间吊挂数采终端'
  else if (val === 'MCP') createForm.appName = '老板 AI 智能体助手'
  else createForm.appName = '三方系统 API 对接'
}

function channelColor(ch) {
  if (ch === 'MCP') return 'purple'
  if (ch === 'OPENAPI') return 'arcoblue'
  return 'green'
}

async function loadApp(targetId = null) {
  loading.value = true
  try {
    const data = await fetchOpenApps()
    appList.value = data?.apps || []
    availableScopes.value = data?.availableScopes || []
    if (appList.value.length > 0) {
      const target = (targetId && appList.value.find(a => a.id === targetId))
        || (selectedAppId.value && appList.value.find(a => a.id === selectedAppId.value))
        || appList.value[0]
      selectApp(target)
    }
  } catch (e) {
    Message.error(e.message || '加载开放凭证失败')
  } finally {
    loading.value = false
  }
}

async function handleCreateApp() {
  if (!createForm.appName?.trim()) {
    Message.warning('请填写应用名称')
    return false
  }
  creating.value = true
  try {
    const created = await createOpenApp({
      appType: createForm.appType,
      appName: createForm.appName.trim(),
      remark: createForm.remark
    })
    createModalVisible.value = false
    Message.success('新应用已创建并生成永久授权码')
    await loadApp(created?.id)
  } catch (e) {
    Message.error(e.message || '新建失败')
    return false
  } finally {
    creating.value = false
  }
}

async function handleDeleteApp() {
  if (!app.value?.id) return
  saving.value = true
  try {
    await deleteOpenApp(app.value.id)
    Message.success('授权应用已删除')
    selectedAppId.value = null
    await loadApp()
  } catch (e) {
    Message.error(e.message || '删除失败')
  } finally {
    saving.value = false
  }
}

async function handleSaveConfig() {
  if (!app.value?.id) return
  saving.value = true
  try {
    const data = await updateOpenApp(app.value.id, {
      appName: form.appName,
      scopes: form.scopes
    })
    await loadApp(data?.id)
    Message.success('授权配置已保存')
  } catch (e) {
    Message.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function handleToggleStatus(val) {
  if (!app.value?.id) return
  saving.value = true
  try {
    const data = await updateOpenApp(app.value.id, {
      status: val ? 1 : 0
    })
    await loadApp(data?.id)
    Message.success(val ? '开放凭证已启用' : '开放凭证已停用')
  } catch (e) {
    Message.error(e.message || '切换状态失败')
  } finally {
    saving.value = false
  }
}

async function handleResetSecret() {
  if (!app.value?.id) return
  saving.value = true
  try {
    const data = await resetOpenAppSecretById(app.value.id)
    await loadApp(data?.id)
    generatedToken.value = ''
    showSecret.value = true
    Message.success('密钥已重置，旧密钥立即失效，新密钥同样永久有效')
  } catch (e) {
    Message.error(e.message || '重置失败')
  } finally {
    saving.value = false
  }
}

async function handleGenerateTestToken() {
  if (!app.value?.id) return
  tokenLoading.value = true
  try {
    const res = await issueOpenAppTestTokenById(app.value.id)
    if (res && res.access_token) {
      generatedToken.value = res.access_token
      await copyText(res.access_token, 'Access Token')
      Message.success('测试 Token 已生成并复制到剪贴板，2小时内有效')
    }
  } catch (e) {
    Message.error(e.message || '生成 Token 失败')
  } finally {
    tokenLoading.value = false
  }
}

async function loadLogs(page = logPage.value) {
  logPage.value = page
  logsLoading.value = true
  try {
    const res = await fetchOpenAuditLogs({
      page: logPage.value,
      pageSize: logPageSize,
      channel: logChannel.value
    })
    logs.value = res?.records || []
    logTotal.value = res?.total || 0
  } catch (e) {
    // 审计日志报错静默降级
  } finally {
    logsLoading.value = false
  }
}

async function copyText(text, label = '') {
  if (!text) {
    Message.warning('内容为空')
    return
  }
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text)
    } else {
      const textarea = document.createElement('textarea')
      textarea.value = text
      textarea.style.position = 'fixed'
      textarea.style.left = '-9999px'
      textarea.style.top = '0'
      document.body.appendChild(textarea)
      textarea.focus()
      textarea.select()
      const ok = document.execCommand('copy')
      document.body.removeChild(textarea)
      if (!ok) throw new Error('execCommand copy failed')
    }
    Message.success(`${label ? label + ' ' : ''}已复制到剪贴板`)
  } catch (e) {
    Message.error('复制失败，请手动选中文本复制')
  }
}

onMounted(() => {
  loadApp()
  loadLogs()
})
</script>

<style scoped>
.open-center-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  width: 100%;
  max-width: 100%;
  box-sizing: border-box;
}

.center-tabs {
  background: var(--color-bg-2);
  padding: 12px 16px;
  border-radius: 8px;
}

.app-selector-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 10px 14px;
  margin-top: 8px;
  flex-wrap: wrap;
}
.app-selector-list {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  flex: 1;
}
.app-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 5px 12px;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.15s;
}
.app-pill:hover {
  border-color: rgb(var(--primary-5));
}
.app-pill.active {
  border-color: rgb(var(--primary-6));
  background: rgb(var(--primary-1));
}
.app-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.app-dot.on {
  background: #00b42a;
}
.app-dot.off {
  background: #86909c;
}
.app-pill-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-1);
}

.top-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
  margin-top: 12px;
}

@media (max-width: 1024px) {
  .top-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

.panel-card {
  min-width: 0;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}

.audit-card {
  margin-top: 16px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 14px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
}

.card-sub {
  font-size: 12px;
  color: var(--color-text-3);
  margin-top: 2px;
}

.cred-box {
  background: var(--color-fill-1);
  border-radius: 6px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.cred-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cred-label {
  width: 90px;
  font-size: 12px;
  color: var(--color-text-3);
  flex-shrink: 0;
}

.cred-val-wrap {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
  min-width: 0;
  flex-wrap: wrap;
}

.mono-code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  color: var(--color-text-1);
  background: var(--color-fill-2);
  border: 1px solid var(--color-border-2);
  padding: 2px 8px;
  border-radius: 4px;
  max-width: 100%;
  overflow-x: auto;
  white-space: nowrap;
}

.scope-section {
  margin-top: 14px;
}

.scope-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
  margin-bottom: 8px;
}

.scope-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.scope-code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: rgb(var(--primary-6));
  margin-right: 8px;
}

.scope-desc {
  font-size: 12px;
  color: var(--color-text-2);
}

.card-actions {
  margin-top: 16px;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.endpoint-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.ep-label {
  font-size: 12px;
  color: var(--color-text-3);
}

.json-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--color-text-2);
  margin-bottom: 6px;
}

.code-preview {
  margin: 0;
  padding: 12px;
  border-radius: 8px;
  background: #0f172a;
  color: #e2e8f0;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  line-height: 1.5;
  overflow-x: auto;
  max-height: 220px;
}

.openapi-summary {
  margin-top: 14px;
}

.api-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pagination-bar {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

/* 联调实测面板样式 */
.test-box {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.test-field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.test-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 4px;
}

.test-result-card {
  margin-top: 8px;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-left: 4px solid rgb(var(--success-6));
  border-radius: 6px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.test-result-card.is-err {
  border-left-color: rgb(var(--danger-6));
}

.tr-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.tr-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.tr-msg {
  font-size: 12px;
  color: var(--color-text-2);
}

.tr-reply-box {
  background: var(--color-bg-1);
  border: 1px dashed var(--color-border-3);
  border-radius: 4px;
  padding: 8px 10px;
}

.tr-reply-label {
  font-size: 11px;
  color: var(--color-text-3);
  margin-bottom: 4px;
}

.tr-reply-content {
  margin: 0;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  color: var(--color-text-1);
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
