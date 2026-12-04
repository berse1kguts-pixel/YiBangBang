<template>
  <PageLayout>
    <template #toolbar>
      <a-select
        v-model="projectId"
        :loading="projectsLoading"
        placeholder="请选择开发项目"
        allow-search
        style="width: 300px"
        @change="loadDetail"
      >
        <a-option v-for="item in projectOptions" :key="item.id" :value="item.id">
          {{ item.projectNo }} · {{ item.projectName }}
        </a-option>
      </a-select>
      <div v-if="project" class="head-meta">
        <a-tag color="arcoblue" size="small">{{ project.styleNo || '未填款号' }}</a-tag>
        <a-tag :color="statusColor(project.reviewStatus)" size="small">
          {{ statusLabel(project.reviewStatus) }}
        </a-tag>
      </div>
      <div class="toolbar-right">
        <a-button :loading="saving" @click="saveLayout">保存说明</a-button>
        <a-button type="primary" :loading="submitting" @click="submitReview">保存并提交审版</a-button>
      </div>
    </template>

    <div v-if="project" class="studio">
      <!-- 左：款式参考图 + 部位放码尺寸 -->
      <div class="col">
        <section class="panel">
          <div class="panel-head">
            <div class="panel-title">款式参考图</div>
            <span v-if="referenceImages.length" class="panel-count">{{ referenceImages.length }} 张</span>
          </div>
          <div v-if="referenceImages.length" class="ref-grid">
            <div v-for="(url, index) in referenceImages" :key="index" class="ref-item">
              <a-image :src="url" fit="cover" style="width: 100%; height: 100%; border-radius: 8px" />
            </div>
          </div>
          <div v-else class="mini-empty">
            <icon-image class="mini-empty-icon" />
            <span>暂无参考图</span>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div class="panel-title">部位放码尺寸</div>
            <span class="panel-count">{{ sizeRows.length }} 行</span>
          </div>
          <div class="size-head">
            <span>部位</span>
            <span>尺码</span>
            <span>数值</span>
            <span>单位</span>
            <span></span>
          </div>
          <div class="size-list">
            <div v-for="(record, index) in sizeRows" :key="record.rowKey" class="size-row">
              <a-input v-model="record.part" placeholder="如 胸围" size="small" />
              <a-input v-model="record.sizeLabel" placeholder="M" size="small" />
              <a-input v-model="record.value" placeholder="96" size="small" />
              <a-input v-model="record.unit" placeholder="cm" size="small" />
              <a-button
                type="text"
                size="mini"
                status="danger"
                class="row-del"
                title="删除该行"
                @click="removeSizeRow(index)"
              >
                <icon-delete />
              </a-button>
            </div>
          </div>
          <a-button type="dashed" long class="add-row" @click="addSizeRow">
            <template #icon><icon-plus /></template>
            添加尺寸行
          </a-button>
        </section>
      </div>

      <!-- 中：WebCAD 在线图纸预览 -->
      <section class="panel panel-center">
        <div class="panel-head">
          <div class="panel-title">
            <span>WebCAD 在线图纸</span>
            <a-tag v-if="layout.cadConvertStatus" :color="convertColor" size="small">
              {{ convertLabel }}
            </a-tag>
          </div>
          <div class="panel-actions">
            <a-upload
              v-if="layout.cadOcfUrl"
              :custom-request="handleUploadCad"
              accept=".dwg,.dxf"
              :show-file-list="false"
            >
              <a-button size="small" :loading="cadUploading">重新上传</a-button>
            </a-upload>
            <span class="panel-hint">.dwg / .dxf</span>
          </div>
        </div>

        <a-alert
          v-if="layout.cadConvertStatus === 'FAILED'"
          type="error"
          class="cad-alert"
          show-icon
        >
          <template #title>在线转码未完成</template>
          <div class="cad-alert-body">
            <span>{{ cadErrorMsg || '图纸原图已保存，可稍后重新上传重试' }}</span>
            <a-link v-if="layout.cadFileUrl" :href="layout.cadFileUrl" target="_blank">查看已保存的原图</a-link>
          </div>
        </a-alert>

        <div class="cad-stage">
          <iframe v-if="layout.cadOcfUrl" :src="layout.cadOcfUrl" allowfullscreen></iframe>
          <div v-else-if="layout.cadConvertStatus === 'CONVERTING'" class="cad-state">
            <a-spin :size="32" />
            <div class="cad-state-title">图纸正在转码</div>
            <div class="cad-state-desc">通常 10–30 秒完成，稍后刷新即可查看</div>
          </div>
          <div v-else class="cad-state">
            <div class="cad-state-icon"><icon-file /></div>
            <div class="cad-state-title">还没有在线图纸</div>
            <div class="cad-state-desc">上传后自动转成矢量图纸，可在浏览器里缩放、平移、切换视图</div>
            <a-upload :custom-request="handleUploadCad" accept=".dwg,.dxf" :show-file-list="false">
              <a-button type="primary" :loading="cadUploading">
                <template #icon><icon-upload /></template>
                上传 CAD 图纸
              </a-button>
            </a-upload>
            <div class="cad-state-note">支持 .dwg / .dxf，单文件建议不超过 50MB</div>
          </div>
        </div>

        <div v-if="layout.cadOcfUrl" class="cad-tip">滚轮缩放 · 按住拖拽平移 · 右上角可切换视图</div>
      </section>

      <!-- 右：工艺说明 + 图纸相册 -->
      <div class="col">
        <section class="panel">
          <div class="panel-head">
            <div class="panel-title">款式说明与工艺</div>
          </div>
          <div class="form-stack">
            <div class="field">
              <label>廓形特征</label>
              <a-input v-model="layout.silhouette" placeholder="如 H型落肩 / A型收腰" allow-clear />
            </div>
            <div class="field">
              <label>面料特性</label>
              <a-textarea v-model="layout.fabricFeature" placeholder="如 380g毛圈微弹 / 平整抗皱" :rows="2" />
            </div>
            <div class="field">
              <label>核心工艺要求</label>
              <a-textarea v-model="layout.craftRequirement" placeholder="止口公差 / 压线要求 / 线迹密度" :rows="2" />
            </div>
            <div class="field">
              <label>工艺详细说明</label>
              <div class="rich-bar">
                <a-button size="mini" @click="exec('bold')">加粗</a-button>
                <a-button size="mini" @click="exec('insertUnorderedList')">项目符号</a-button>
                <a-button size="mini" @click="exec('formatBlock', 'h3')">小标题</a-button>
              </div>
              <div ref="richEditor" class="rich-editor" contenteditable="true"></div>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div class="panel-title">工艺图纸相册</div>
            <span class="panel-count">{{ craftImages.length }} 张</span>
          </div>
          <a-upload
            :custom-request="handleUploadImage"
            list-type="picture-card"
            accept="image/*"
            :file-list="imageFileList"
            @change="onImageListChange"
          >
          </a-upload>
          <div class="panel-note">
            提交审版后进入设计评审，由设计总监核对版型与工艺。
          </div>
        </section>
      </div>
    </div>

    <div v-else class="blank">
      <a-empty description="请先选择开发项目" />
    </div>
  </PageLayout>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { IconDelete, IconFile, IconImage, IconPlus, IconUpload } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchDevLayoutDetail,
  fetchDevProjects,
  saveCraftImage,
  saveDevLayout,
  submitDevReview,
  uploadDevCad,
  uploadImage
} from '@/api/dev'

const route = useRoute()

const projectOptions = ref([])
const projectsLoading = ref(false)
const projectId = ref(route.query.projectId ? Number(route.query.projectId) : undefined)
const project = ref(null)
const referenceImages = ref([])
const layout = reactive({
  silhouette: '',
  fabricFeature: '',
  craftRequirement: '',
  craftDescRich: '',
  cadFileUrl: '',
  cadOcfUrl: '',
  cadConvertStatus: 'NONE'
})
const sizeRows = ref([])
const craftImages = ref([])
const imageFileList = ref([])
const richEditor = ref(null)
const saving = ref(false)
const submitting = ref(false)
const cadUploading = ref(false)
const cadErrorMsg = ref('')

const convertColor = computed(() => ({
  NONE: 'gray',
  CONVERTING: 'orange',
  SUCCESS: 'green',
  FAILED: 'red'
}[layout.cadConvertStatus] || 'gray'))

const convertLabel = computed(() => ({
  NONE: '未转码',
  CONVERTING: '转换中',
  SUCCESS: '已转码',
  FAILED: '转码失败'
}[layout.cadConvertStatus] || layout.cadConvertStatus))

watch(() => layout.craftDescRich, (value) => {
  if (richEditor.value && value !== richEditor.value.innerHTML) {
    richEditor.value.innerHTML = value || ''
  }
})

onMounted(async () => {
  await loadProjects()
  if (projectId.value) {
    await loadDetail()
  }
})

async function loadProjects() {
  projectsLoading.value = true
  try {
    const data = await fetchDevProjects({ page: 1, size: 100 })
    projectOptions.value = data.records || []
    if (!projectId.value && projectOptions.value.length) {
      projectId.value = projectOptions.value[0].id
      await loadDetail()
    }
  } catch (e) {
    Message.error(e.message)
  } finally {
    projectsLoading.value = false
  }
}

async function loadDetail() {
  if (!projectId.value) return
  try {
    const detail = await fetchDevLayoutDetail(projectId.value)
    project.value = detail.project || null
    referenceImages.value = detail.referenceImages || []
    Object.assign(layout, {
      silhouette: detail.layout?.silhouette || '',
      fabricFeature: detail.layout?.fabricFeature || '',
      craftRequirement: detail.layout?.craftRequirement || '',
      craftDescRich: detail.layout?.craftDescRich || '',
      cadFileUrl: detail.layout?.cadFileUrl || '',
      cadOcfUrl: detail.layout?.cadOcfUrl || '',
      cadConvertStatus: detail.layout?.cadConvertStatus || 'NONE'
    })
    sizeRows.value = (detail.sizeParams || []).map((item, index) => ({ ...item, rowKey: index }))
    if (!sizeRows.value.length) {
      addSizeRow()
    }
    craftImages.value = detail.craftImages || []
    imageFileList.value = craftImages.value.map((item) => ({
      uid: String(item.id),
      name: item.imageName || '工艺图',
      url: item.imageUrl,
      status: 'done'
    }))
    await nextTick()
    if (richEditor.value) {
      richEditor.value.innerHTML = layout.craftDescRich || ''
    }
  } catch (e) {
    Message.error(e.message)
  }
}

function addSizeRow() {
  sizeRows.value.push({
    rowKey: Date.now() + Math.random(),
    part: '',
    sizeLabel: '',
    value: '',
    unit: 'cm',
    remark: ''
  })
}

function removeSizeRow(index) {
  sizeRows.value.splice(index, 1)
}

function exec(command, value) {
  document.execCommand(command, false, value)
  if (richEditor.value) {
    layout.craftDescRich = richEditor.value.innerHTML
  }
}

async function saveLayout() {
  if (!projectId.value) {
    Message.warning('请先选择开发项目')
    return null
  }
  saving.value = true
  try {
    const saved = await saveDevLayout({
      projectId: projectId.value,
      silhouette: layout.silhouette,
      fabricFeature: layout.fabricFeature,
      craftRequirement: layout.craftRequirement,
      craftDescRich: richEditor.value ? richEditor.value.innerHTML : layout.craftDescRich,
      sizeParams: sizeRows.value.filter((row) => row.part || row.value)
    })
    layout.cadConvertStatus = saved?.cadConvertStatus || layout.cadConvertStatus
    Message.success('款式说明已保存')
    return saved
  } catch (e) {
    Message.error(e.message)
    return null
  } finally {
    saving.value = false
  }
}

async function submitReview() {
  const saved = await saveLayout()
  if (!saved) return
  submitting.value = true
  try {
    await submitDevReview(projectId.value)
    Message.success('已提交审版，等待设计总监审核')
    await loadDetail()
  } catch (e) {
    Message.error(e.message)
  } finally {
    submitting.value = false
  }
}

async function handleUploadCad(option) {
  if (!projectId.value) {
    Message.warning('请先选择开发项目')
    option.onError(new Error('未选择开发项目'))
    return
  }
  cadUploading.value = true
  cadErrorMsg.value = ''
  try {
    const saved = await uploadDevCad(option.file, projectId.value)
    layout.cadFileUrl = saved?.cadFileUrl || ''
    layout.cadOcfUrl = saved?.cadOcfUrl || ''
    layout.cadConvertStatus = saved?.cadConvertStatus || 'FAILED'
    option.onSuccess(saved)
    if (layout.cadConvertStatus === 'SUCCESS') {
      Message.success('CAD 已转码为 OCF，可在中部在线预览')
    } else if (layout.cadConvertStatus === 'CONVERTING') {
      Message.info('CAD 已上传，正在转码，请稍后刷新查看')
    } else {
      cadErrorMsg.value = '图纸已保存，但在线转码未完成，请稍后重新上传重试'
      Message.warning('CAD 原图已保存，但在线转码未完成')
    }
  } catch (e) {
    // 后端先落库原图再转码，失败时只回读 CAD 字段，避免冲掉未保存的尺寸与工艺说明
    cadErrorMsg.value = friendlyCadError(e)
    layout.cadConvertStatus = 'FAILED'
    Message.error(cadErrorMsg.value)
    option.onError(e)
    await refreshCadState()
  } finally {
    cadUploading.value = false
  }
}

/** 仅回读 CAD 相关字段，失败时把已保存的原图同步到界面 */
async function refreshCadState() {
  if (!projectId.value) return
  try {
    const detail = await fetchDevLayoutDetail(projectId.value)
    layout.cadFileUrl = detail.layout?.cadFileUrl || layout.cadFileUrl
    layout.cadOcfUrl = detail.layout?.cadOcfUrl || ''
    layout.cadConvertStatus = detail.layout?.cadConvertStatus || 'FAILED'
  } catch (ignore) {
    // 回读失败不覆盖已有失败提示
  }
}

/** 把网关原始报错翻译成版师看得懂、知道下一步该做什么的提示 */
function friendlyCadError(error) {
  const raw = error?.message || 'CAD 上传失败，请稍后重试'
  if (/quota|配额/i.test(raw)) {
    return '在线转码服务配额已用尽，请先在华为云续购或提额后再重新上传'
  }
  if (/not authorized|未授权|APIG\.0304/i.test(raw)) {
    return '在线转码服务未授权当前凭据，请联系管理员在华为云完成 API 授权'
  }
  if (/APIG\.0101|does not exist/i.test(raw)) {
    return '在线转码接口未发布或网关地址有误，请联系管理员检查配置'
  }
  if (/超时/.test(raw)) {
    return '在线转码超时，请稍后重新上传；多次超时请联系管理员排查'
  }
  return raw
}

async function handleUploadImage(option) {
  try {
    const res = await uploadImage(option.file, 'doc')
    await saveCraftImage({
      projectId: projectId.value,
      imageUrl: res.fileUrl,
      imageName: option.file.name,
      sortOrder: craftImages.value.length * 10 + 10
    })
    option.onSuccess(res)
    Message.success('工艺图纸已添加')
    await loadDetail()
  } catch (e) {
    Message.error(e.message)
    option.onError(e)
  }
}

function onImageListChange() {
  // 相册数据以 loadDetail 为准，避免与服务端 ID 失配
}

function statusLabel(value) {
  return { DRAFT: '未提交', PENDING: '待审核', APPROVED: '已通过', REJECTED: '已驳回' }[value] || value || '-'
}

function statusColor(value) {
  return { DRAFT: 'gray', PENDING: 'orange', APPROVED: 'green', REJECTED: 'red' }[value] || 'gray'
}
</script>

<style scoped>
.studio {
  display: grid;
  grid-template-columns: 330px minmax(0, 1fr) 356px;
  gap: 14px;
  align-items: start;
  padding: 16px;
}

.col {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.panel {
  min-width: 0;
  background: var(--bg-surface, #fff);
  border: 1px solid var(--border-subtle);
  border-radius: 12px;
  padding: 14px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary);
}

.panel-count {
  font-size: 12px;
  color: var(--text-muted);
}

.panel-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.panel-hint {
  font-size: 12px;
  color: var(--text-muted);
}

.panel-note {
  margin-top: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  background: var(--bg-subtle);
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-muted);
}

/* 参考图 */
.ref-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  max-height: 240px;
  overflow: auto;
}

.ref-item {
  aspect-ratio: 4 / 3;
  border-radius: 8px;
  overflow: hidden;
  background: var(--bg-subtle);
}

.mini-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-height: 96px;
  border: 1px dashed var(--border-subtle);
  border-radius: 8px;
  background: var(--bg-subtle);
  color: var(--text-muted);
  font-size: 12px;
}

.mini-empty-icon {
  font-size: 22px;
  opacity: 0.5;
}

/* 尺寸表 */
.size-head,
.size-row {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) 56px 62px 54px 26px;
  gap: 6px;
  align-items: center;
}

.size-head {
  padding: 0 2px 6px;
  font-size: 11px;
  color: var(--text-muted);
}

.size-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.size-row {
  padding: 6px;
  border-radius: 8px;
  background: var(--bg-subtle);
}

.row-del {
  color: var(--text-muted);
}

.row-del:hover {
  color: var(--status-danger);
}

.add-row {
  margin-top: 8px;
}

/* CAD 预览 */
.panel-center {
  display: flex;
  flex-direction: column;
}

.cad-alert {
  margin-bottom: 10px;
}

.cad-alert-body {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.cad-stage {
  display: flex;
  min-height: 520px;
  border: 1px solid var(--border-subtle);
  border-radius: 10px;
  background: var(--bg-subtle);
  overflow: hidden;
}

.cad-stage iframe {
  flex: 1;
  width: 100%;
  height: 560px;
  border: 0;
  background: #fff;
  display: block;
}

.cad-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 24px;
  text-align: center;
}

.cad-state-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 14px;
  border: 1px dashed var(--border-strong);
  background: var(--bg-surface);
  font-size: 26px;
  color: var(--text-muted);
  margin-bottom: 4px;
}

.cad-state-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.cad-state-desc {
  max-width: 360px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-muted);
  margin-bottom: 8px;
}

.cad-state-note {
  font-size: 11px;
  color: var(--text-muted);
}

.cad-tip {
  margin-top: 8px;
  font-size: 12px;
  color: var(--text-muted);
}

/* 右栏表单 */
.form-stack {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.field label {
  display: block;
  font-size: 12px;
  color: var(--text-muted);
  margin-bottom: 4px;
}

.rich-bar {
  display: flex;
  gap: 6px;
  margin-bottom: 6px;
}

.rich-editor {
  min-height: 140px;
  max-height: 260px;
  overflow: auto;
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
  padding: 8px 10px;
  font-size: 13px;
  line-height: 1.8;
  background: var(--bg-surface, #fff);
}

.rich-editor:focus {
  outline: 1px solid var(--accent-primary);
}

.head-meta {
  display: flex;
  align-items: center;
  gap: 6px;
}

.blank {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 60px 0;
}

@media (max-width: 1400px) {
  .studio {
    grid-template-columns: 300px minmax(0, 1fr) 320px;
  }
}

@media (max-width: 1180px) {
  .studio {
    grid-template-columns: 1fr;
  }

  .cad-stage {
    min-height: 380px;
  }

  .cad-stage iframe {
    height: 420px;
  }
}
</style>
