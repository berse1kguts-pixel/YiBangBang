<template>
  <PageLayout>
    <template #toolbar>
      <a-select v-model="developWave" placeholder="全部波段" allow-clear style="width: 180px" @change="search">
        <a-option v-for="wave in waveOptions" :key="wave" :value="wave">{{ wave }}</a-option>
      </a-select>
      <a-select v-model="reviewStatus" placeholder="全部审版状态" allow-clear style="width: 150px" @change="search">
        <a-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
          {{ item.label }}
        </a-option>
      </a-select>
      <a-input
        v-model="keyword"
        placeholder="搜索项目编号 / 项目名称 / 款号"
        allow-clear
        style="width: 240px"
        @press-enter="search"
      />
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">新建开发项目</a-button>
      </div>
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1260 }">
      <template #columns>
        <a-table-column title="序号" :width="70" align="center">
          <template #cell="{ rowIndex }">
            <span class="text-muted">{{ (current - 1) * pageSize + rowIndex + 1 }}</span>
          </template>
        </a-table-column>
        <a-table-column title="项目编号" :width="150">
          <template #cell="{ record }">
            <span class="mono bold">{{ record.projectNo }}</span>
          </template>
        </a-table-column>
        <a-table-column title="款式封面" :width="110" align="center">
          <template #cell="{ record }">
            <a-image
              v-if="coverOf(record)"
              :src="coverOf(record)"
              width="64"
              height="64"
              fit="cover"
              style="border-radius: 6px"
            />
            <div v-else class="cover-empty">
              <span class="cover-empty-icon">图</span>
              <span class="cover-empty-text">无封面</span>
            </div>
          </template>
        </a-table-column>
        <a-table-column title="项目名称" :width="180" ellipsis>
          <template #cell="{ record }">
            <span>{{ record.projectName }}</span>
          </template>
        </a-table-column>
        <a-table-column title="开发波段" :width="150" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.developWave || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="设计负责人" :width="110" align="center">
          <template #cell="{ record }">
            <span>{{ record.designLeaderName || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="制版版师" :width="110" align="center">
          <template #cell="{ record }">
            <span>{{ record.patternMakerName || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="审版状态" :width="100" align="center">
          <template #cell="{ record }">
            <a-tag :color="statusInfo(record.reviewStatus).color" size="small">
              {{ statusInfo(record.reviewStatus).label }}
            </a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="300" fixed="right">
          <template #cell="{ record }">
            <div class="op-cell">
              <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
              <a-button type="text" size="small" @click="goLayout(record)">制版工艺</a-button>
              <a-button type="text" size="small" @click="goReview(record)">审版</a-button>
              <a-button type="text" size="small" @click="goPricing(record)">核价</a-button>
              <a-popconfirm content="删除后项目将进入回收状态，确定删除？" @ok="remove(record)">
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
    :title="editingId ? '编辑开发项目' : '新建开发项目'"
    :on-before-ok="submitDialog"
    :ok-loading="saving"
    :mask-closable="false"
    width="760px"
    unmount-on-close
  >
    <a-form :model="form" layout="vertical">
      <div class="form-grid">
        <a-form-item label="项目名称" required>
          <a-input v-model="form.projectName" placeholder="如 2026 秋季工装系列" />
        </a-form-item>
        <a-form-item label="项目编号">
          <a-input v-model="form.projectNo" placeholder="留空自动生成 PRJ + 年月 + 序号" />
        </a-form-item>
        <a-form-item label="款式编号 / 款号">
          <a-input v-model="form.styleNo" placeholder="如 SS26-018" />
        </a-form-item>
        <a-form-item label="开发波段">
          <a-input v-model="form.developWave" placeholder="如 2026秋季第一波段" />
        </a-form-item>
        <a-form-item label="计划上市时间">
          <a-date-picker v-model="form.launchTime" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
        <a-form-item label="品牌定位">
          <a-select v-model="form.brandPosition">
            <a-option v-for="item in BRAND_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="设计负责人">
          <a-input v-model="form.designLeaderName" placeholder="请输入姓名" />
        </a-form-item>
        <a-form-item label="制版版师">
          <a-input v-model="form.patternMakerName" placeholder="指定版师姓名" />
        </a-form-item>
        <a-form-item label="风格主题">
          <a-input v-model="form.styleTheme" placeholder="如 简约复古工装" />
        </a-form-item>
        <a-form-item label="目标客群标签">
          <a-input v-model="form.targetCustomerTags" placeholder="如 25-35岁 / 都市通勤" />
        </a-form-item>
      </div>
      <a-form-item label="项目协同成员">
        <a-input v-model="form.projectMembers" placeholder="多个成员用逗号分隔" />
      </a-form-item>
      <a-form-item label="参考款式图">
        <a-upload
          :custom-request="handleUploadImage"
          :file-list="form.imageFileList"
          list-type="picture-card"
          accept="image/*"
          :limit="6"
          @change="onImageListChange"
        />
      </a-form-item>
      <div class="form-grid">
        <a-form-item label="企划方案 PDF">
          <a-input v-model="form.planFileUrl" placeholder="文档 URL（可粘贴）" />
        </a-form-item>
        <a-form-item label="趋势报告">
          <a-input v-model="form.trendReportUrl" placeholder="报告 URL（可粘贴）" />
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
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  createDevProject,
  deleteDevProject,
  fetchDevProject,
  fetchDevProjects,
  fetchDevWaves,
  updateDevProject,
  uploadImage
} from '@/api/dev'

const router = useRouter()

const STATUS_OPTIONS = [
  { value: 'DRAFT', label: '未提交', color: 'gray' },
  { value: 'PENDING', label: '待审核', color: 'orange' },
  { value: 'APPROVED', label: '已通过', color: 'green' },
  { value: 'REJECTED', label: '已驳回', color: 'red' }
]

const BRAND_OPTIONS = [
  { value: 'LUXURY', label: '高端 LUXURY' },
  { value: 'MID_HIGH', label: '中高端 MID_HIGH' },
  { value: 'MID', label: '中端 MID' },
  { value: 'MASS', label: '大众 MASS' }
]

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const developWave = ref(undefined)
const reviewStatus = ref(undefined)
const waveOptions = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({
  projectName: '',
  projectNo: '',
  styleNo: '',
  developWave: '',
  launchTime: '',
  designLeaderName: '',
  patternMakerName: '',
  projectMembers: '',
  brandPosition: 'MASS',
  styleTheme: '',
  targetCustomerTags: '',
  planFileUrl: '',
  trendReportUrl: '',
  remark: '',
  referenceImages: [],
  imageFileList: []
})

onMounted(() => {
  loadData()
  loadWaves()
})

async function loadData() {
  loading.value = true
  try {
    const data = await fetchDevProjects({
      page: current.value,
      size: pageSize.value,
      developWave: developWave.value,
      reviewStatus: reviewStatus.value,
      keyword: keyword.value
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    Message.error(e.message)
  } finally {
    loading.value = false
  }
}

async function loadWaves() {
  try {
    waveOptions.value = (await fetchDevWaves()) || []
  } catch (e) {
    // 波段下拉加载失败不影响列表
  }
}

function search() {
  current.value = 1
  loadData()
}

function reset() {
  keyword.value = ''
  developWave.value = undefined
  reviewStatus.value = undefined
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

function statusInfo(value) {
  return STATUS_OPTIONS.find((item) => item.value === value) || { label: value || '-', color: 'gray' }
}

function coverOf(record) {
  const images = parseImages(record.referenceImages)
  return images.length ? images[0] : ''
}

function parseImages(raw) {
  if (!raw) return []
  try {
    const parsed = JSON.parse(raw)
    return Array.isArray(parsed) ? parsed : []
  } catch (e) {
    return []
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    projectName: '',
    projectNo: '',
    styleNo: '',
    developWave: '',
    launchTime: '',
    designLeaderName: '',
    patternMakerName: '',
    projectMembers: '',
    brandPosition: 'MASS',
    styleTheme: '',
    targetCustomerTags: '',
    planFileUrl: '',
    trendReportUrl: '',
    remark: '',
    referenceImages: [],
    imageFileList: []
  })
  dialogVisible.value = true
}

async function openEdit(record) {
  editingId.value = record.id
  try {
    const detail = await fetchDevProject(record.id)
    const project = detail.project || record
    const images = detail.referenceImages || parseImages(project.referenceImages)
    Object.assign(form, {
      projectName: project.projectName || '',
      projectNo: project.projectNo || '',
      styleNo: project.styleNo || '',
      developWave: project.developWave || '',
      launchTime: project.launchTime || '',
      designLeaderName: project.designLeaderName || '',
      patternMakerName: project.patternMakerName || '',
      projectMembers: project.projectMembers || '',
      brandPosition: project.brandPosition || 'MASS',
      styleTheme: project.styleTheme || '',
      targetCustomerTags: project.targetCustomerTags || '',
      planFileUrl: project.planFileUrl || '',
      trendReportUrl: project.trendReportUrl || '',
      remark: project.remark || '',
      referenceImages: images,
      imageFileList: images.map((url, index) => ({
        uid: String(index),
        name: `款式图-${index + 1}`,
        url,
        status: 'done'
      }))
    })
  } catch (e) {
    Message.error(e.message)
    return
  }
  dialogVisible.value = true
}

async function handleUploadImage(option) {
  try {
    const res = await uploadImage(option.file, 'product')
    option.onSuccess(res)
    Message.success('款式图上传成功')
  } catch (e) {
    Message.error(e.message)
    option.onError(e)
  }
}

function onImageListChange(fileList) {
  form.imageFileList = fileList
  form.referenceImages = fileList
    .filter((item) => item.status !== 'error')
    .map((item) => item.url || item.response?.fileUrl)
    .filter(Boolean)
}

async function submitDialog() {
  if (!form.projectName.trim()) {
    Message.warning('请输入项目名称')
    return false
  }
  saving.value = true
  try {
    const payload = {
      projectName: form.projectName.trim(),
      projectNo: form.projectNo.trim() || undefined,
      styleNo: form.styleNo,
      developWave: form.developWave,
      launchTime: form.launchTime,
      designLeaderName: form.designLeaderName,
      patternMakerName: form.patternMakerName,
      projectMembers: form.projectMembers,
      brandPosition: form.brandPosition,
      styleTheme: form.styleTheme,
      targetCustomerTags: form.targetCustomerTags,
      planFileUrl: form.planFileUrl,
      trendReportUrl: form.trendReportUrl,
      remark: form.remark,
      referenceImages: form.referenceImages
    }
    if (editingId.value) {
      await updateDevProject(editingId.value, payload)
      Message.success('开发项目已更新')
    } else {
      await createDevProject(payload)
      Message.success('开发项目已创建')
    }
    dialogVisible.value = false
    loadData()
    loadWaves()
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
    await deleteDevProject(record.id)
    Message.success('开发项目已删除')
    if (rows.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    loadData()
    loadWaves()
  } catch (e) {
    Message.error(e.message)
  }
}

function goLayout(record) {
  router.push({ path: '/app/dev/layout', query: { projectId: record.id } })
}

function goReview(record) {
  router.push({ path: '/app/dev/review', query: { projectId: record.id } })
}

function goPricing(record) {
  router.push({ path: '/app/dev/pricing', query: { projectId: record.id } })
}
</script>

<style scoped>
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.cover-empty {
  width: 64px;
  height: 64px;
  margin: 0 auto;
  border: 1px dashed var(--border-subtle);
  border-radius: 6px;
  background: var(--bg-subtle);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: var(--text-muted);
}

.cover-empty-icon {
  font-size: 16px;
  line-height: 1;
}

.cover-empty-text {
  font-size: 11px;
  line-height: 1;
}
</style>
