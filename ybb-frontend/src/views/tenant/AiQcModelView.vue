<template>
  <PageLayout>
    <div class="ai-qc-page">
      <div class="top-grid">
        <!-- 左侧：模型提供商与参数设置 -->
        <div class="panel-card">
          <div class="card-head">
            <div>
              <div class="card-title">质检视觉大模型配置</div>
              <div class="card-sub">配置用于成衣拍照快检与成衣终检的多模态大模型（支持通义千问、OpenAI、DeepSeek 等）</div>
            </div>
            <a-switch
              :model-value="qcAiForm.isEnabled === 1"
              :loading="qcAiSaving"
              checked-text="已启用"
              unchecked-text="已停用"
              @change="handleToggleQcAiStatus"
            />
          </div>

          <a-spin :loading="qcAiLoading" style="width: 100%">
            <div class="cred-box">
              <div class="cred-row">
                <span class="cred-label">模型类型</span>
                <a-select v-model="qcAiForm.provider" size="small" style="max-width: 260px">
                  <a-option value="openai-compatible">OpenAI 兼容协议 (通义千问/GPT-4o/DeepSeek)</a-option>
                  <a-option value="mock">仿真 Mock (测试免 Key 演练)</a-option>
                </a-select>
              </div>
              <div class="cred-row">
                <span class="cred-label">常用预设</span>
                <a-space size="mini">
                  <a-button size="mini" type="outline" @click="applyPreset('dashscope')">阿里云 DashScope</a-button>
                  <a-button size="mini" type="outline" @click="applyPreset('deepseek')">DeepSeek VL</a-button>
                  <a-button size="mini" type="outline" @click="applyPreset('openai')">OpenAI GPT-4o</a-button>
                </a-space>
              </div>
              <div class="cred-row">
                <span class="cred-label">API 端点</span>
                <a-input v-model="qcAiForm.endpoint" size="small" placeholder="https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions" />
              </div>
              <div class="cred-row">
                <span class="cred-label">模型名称</span>
                <a-input v-model="qcAiForm.modelName" size="small" placeholder="qwen-vl-plus" style="max-width: 260px" />
              </div>
              <div class="cred-row">
                <span class="cred-label">API Key</span>
                <div class="cred-val-wrap">
                  <a-input
                    v-model="qcAiForm.apiKey"
                    :type="showQcKey ? 'text' : 'password'"
                    size="small"
                    placeholder="sk-..."
                    style="max-width: 260px"
                  />
                  <a-button size="mini" type="text" @click="showQcKey = !showQcKey">
                    {{ showQcKey ? '隐藏' : '查看' }}
                  </a-button>
                  <a-button size="mini" type="text" @click="copyText(qcAiForm.apiKey, 'API Key')">复制</a-button>
                </div>
              </div>
              <div class="cred-row">
                <span class="cred-label">调用超时(ms)</span>
                <a-input-number v-model="qcAiForm.timeoutMs" size="small" :min="5000" :max="60000" :step="1000" style="max-width: 180px" />
              </div>
              <div class="cred-row" style="align-items: flex-start">
                <span class="cred-label" style="margin-top: 4px">质检提示词</span>
                <a-textarea
                  v-model="qcAiForm.promptTemplate"
                  size="small"
                  :auto-size="{ minRows: 3, maxRows: 6 }"
                  placeholder="支持变量: {bundleNo} 代表扎号, {productName} 代表款名"
                />
              </div>
            </div>

            <div class="card-actions">
              <a-button type="primary" size="small" :loading="qcAiSaving" @click="handleSaveQcAiConfig">
                保存模型配置
              </a-button>
              <a-button size="small" @click="loadQcAiConfig">
                重置更改
              </a-button>
            </div>
          </a-spin>
        </div>

        <!-- 右侧：模型在线联调与连通性测试 -->
        <div class="panel-card">
          <div class="card-head">
            <div>
              <div class="card-title">在线联调与模型实测</div>
              <div class="card-sub">直接向视觉大模型发送测试文本或成衣图片，检验 API Key 与网络连通性</div>
            </div>
            <a-tag :color="testStatusColor" size="small">{{ testStatusText }}</a-tag>
          </div>

          <div class="test-box">
            <div class="test-field">
              <span class="cred-label">测试图片 URL（可选）</span>
              <a-input
                v-model="testPhotoUrl"
                size="small"
                placeholder="可填成衣实拍图 URL，为空时仅进行对话连通性测试"
                allow-clear
              />
            </div>
            <div class="test-field">
              <span class="cred-label">测试提示语</span>
              <a-textarea
                v-model="testPrompt"
                size="small"
                :auto-size="{ minRows: 2, maxRows: 4 }"
                placeholder="测试提示语..."
              />
            </div>

            <div class="test-actions">
              <a-button
                type="primary"
                status="success"
                size="small"
                :loading="testing"
                @click="handleRunTest"
              >
                ▶ 发起连通性与识别实测
              </a-button>
            </div>

            <!-- 测试响应结果展示 -->
            <div v-if="testResult" class="test-result-card" :class="{ 'is-err': !testResult.success }">
              <div class="tr-head">
                <span class="tr-title">
                  {{ testResult.success ? '✓ 模型连通成功' : '✕ 模型调用异常' }}
                </span>
                <a-space size="mini">
                  <a-tag size="small" :color="testResult.success ? 'green' : 'red'">
                    HTTP {{ testResult.statusCode }}
                  </a-tag>
                  <a-tag size="small" color="arcoblue">
                    耗时 {{ testResult.durationMs }} ms
                  </a-tag>
                </a-space>
              </div>
              <div class="tr-msg">{{ testResult.message }}</div>
              <div v-if="testResult.modelReply" class="tr-reply-box">
                <div class="tr-reply-label">模型实时回复：</div>
                <pre class="tr-reply-content">{{ testResult.modelReply }}</pre>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </PageLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchQcAiConfig,
  updateQcAiConfig,
  testQcAiConnection
} from '@/api/qcAiConfig'

const qcAiLoading = ref(false)
const qcAiSaving = ref(false)
const showQcKey = ref(false)
const qcAiForm = reactive({
  provider: 'openai-compatible',
  endpoint: 'https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions',
  apiKey: '',
  modelName: 'qwen-vl-plus',
  timeoutMs: 25000,
  isEnabled: 1,
  promptTemplate: ''
})

const testing = ref(false)
const testPrompt = ref('你好，这是一次测试。请确认你是否能作为服装质检助手工作，直接输出简短中文回复检查结果')
const testPhotoUrl = ref('')
const testResult = ref(null)

const testStatusText = computed(() => {
  if (testing.value) return '测试中...'
  if (!testResult.value) return '待实测'
  return testResult.value.success ? '连通正常' : '连通失败'
})

const testStatusColor = computed(() => {
  if (testing.value) return 'arcoblue'
  if (!testResult.value) return 'gray'
  return testResult.value.success ? 'green' : 'red'
})

async function loadQcAiConfig() {
  qcAiLoading.value = true
  try {
    const data = await fetchQcAiConfig()
    if (data) {
      qcAiForm.provider = data.provider || 'openai-compatible'
      qcAiForm.endpoint = data.endpoint || 'https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions'
      qcAiForm.apiKey = data.apiKey || ''
      qcAiForm.modelName = data.modelName || 'qwen-vl-plus'
      qcAiForm.timeoutMs = data.timeoutMs || 25000
      qcAiForm.isEnabled = data.isEnabled !== undefined ? data.isEnabled : 1
      qcAiForm.promptTemplate = data.promptTemplate || ''
    }
  } catch (e) {
    Message.error(e.message || '加载 AI 视觉模型配置失败')
  } finally {
    qcAiLoading.value = false
  }
}

function applyPreset(type) {
  if (type === 'dashscope') {
    qcAiForm.provider = 'openai-compatible'
    qcAiForm.endpoint = 'https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions'
    qcAiForm.modelName = 'qwen-vl-plus'
    Message.info('已应用阿里云通义千问 DashScope 预设')
  } else if (type === 'deepseek') {
    qcAiForm.provider = 'openai-compatible'
    qcAiForm.endpoint = 'https://api.deepseek.com/chat/completions'
    qcAiForm.modelName = 'deepseek-chat'
    Message.info('已应用 DeepSeek 预设')
  } else if (type === 'openai') {
    qcAiForm.provider = 'openai-compatible'
    qcAiForm.endpoint = 'https://api.openai.com/v1/chat/completions'
    qcAiForm.modelName = 'gpt-4o'
    Message.info('已应用 OpenAI GPT-4o 预设')
  }
}

async function handleSaveQcAiConfig() {
  qcAiSaving.value = true
  try {
    const updated = await updateQcAiConfig({
      provider: qcAiForm.provider,
      endpoint: qcAiForm.endpoint,
      apiKey: qcAiForm.apiKey,
      modelName: qcAiForm.modelName,
      timeoutMs: qcAiForm.timeoutMs,
      isEnabled: qcAiForm.isEnabled,
      promptTemplate: qcAiForm.promptTemplate
    })
    if (updated) {
      qcAiForm.apiKey = updated.apiKey || qcAiForm.apiKey
    }
    Message.success('AI 视觉模型配置已保存')
  } catch (e) {
    Message.error(e.message || '保存模型配置失败')
  } finally {
    qcAiSaving.value = false
  }
}

async function handleToggleQcAiStatus(val) {
  qcAiSaving.value = true
  try {
    const updated = await updateQcAiConfig({
      isEnabled: val ? 1 : 0
    })
    qcAiForm.isEnabled = updated?.isEnabled ?? (val ? 1 : 0)
    Message.success(val ? 'AI 视觉质检模型已启用' : 'AI 视觉质检模型已停用')
  } catch (e) {
    Message.error(e.message || '切换状态失败')
  } finally {
    qcAiSaving.value = false
  }
}

async function handleRunTest() {
  if (!qcAiForm.apiKey) {
    Message.warning('请先输入有效的 API Key')
    return
  }
  testing.value = true
  testResult.value = null
  try {
    const res = await testQcAiConnection({
      provider: qcAiForm.provider,
      endpoint: qcAiForm.endpoint,
      apiKey: qcAiForm.apiKey,
      modelName: qcAiForm.modelName,
      timeoutMs: qcAiForm.timeoutMs,
      prompt: testPrompt.value,
      photoUrl: testPhotoUrl.value
    })
    testResult.value = res
    if (res?.success) {
      Message.success('连通性测试通过！')
    } else {
      Message.error(res?.message || '模型调用失败')
    }
  } catch (e) {
    testResult.value = {
      success: false,
      statusCode: 500,
      durationMs: 0,
      message: e.message || '调用异常'
    }
    Message.error(e.message || '调用异常')
  } finally {
    testing.value = false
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
  loadQcAiConfig()
})
</script>

<style scoped>
.ai-qc-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  width: 100%;
  box-sizing: border-box;
}

.top-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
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

.card-actions {
  margin-top: 16px;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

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
