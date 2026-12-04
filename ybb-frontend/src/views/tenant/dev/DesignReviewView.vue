<template>
  <PageLayout>
    <template #toolbar>
      <a-select v-model="developWave" placeholder="全部波段" allow-clear style="width: 180px" @change="search">
        <a-option v-for="wave in waveOptions" :key="wave" :value="wave">{{ wave }}</a-option>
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
    </template>

    <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 1100 }">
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
        <a-table-column title="项目名称" :width="200" ellipsis>
          <template #cell="{ record }">
            <span>{{ record.projectName }}</span>
          </template>
        </a-table-column>
        <a-table-column title="款号" :width="130" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.styleNo || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="开发波段" :width="160" ellipsis>
          <template #cell="{ record }">
            <span class="text-muted">{{ record.developWave || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="制版版师" :width="110" align="center">
          <template #cell="{ record }">
            <span>{{ record.patternMakerName || '-' }}</span>
          </template>
        </a-table-column>
        <a-table-column title="制版完成" :width="160">
          <template #cell="{ record }">
            <span class="text-muted">{{ formatDateTime(record.patternTime) }}</span>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="110" fixed="right">
          <template #cell="{ record }">
            <a-button type="primary" size="small" @click="openReview(record)">审版</a-button>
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

  <a-drawer v-model:visible="drawerVisible" :width="960" title="设计评审 · 审版" :mask-closable="false" unmount-on-close>
    <a-spin :loading="detailLoading" style="width: 100%">
      <div class="review-grid">
        <!-- 左：版师成果 -->
        <section class="review-left">
          <div class="section-title">{{ detail.project?.projectName }}</div>
          <div class="meta-row">
            <span>项目编号：{{ detail.project?.projectNo }}</span>
            <span>款号：{{ detail.project?.styleNo || '-' }}</span>
            <span>波段：{{ detail.project?.developWave || '-' }}</span>
            <span>版师：{{ detail.project?.patternMakerName || '-' }}</span>
          </div>

          <div class="section-title" style="margin-top: 14px">款式参考图</div>
          <div class="image-row">
            <a-image
              v-for="(url, index) in detail.referenceImages"
              :key="index"
              :src="url"
              width="120"
              height="120"
              fit="cover"
              style="border-radius: 6px"
            />
            <a-empty v-if="!detail.referenceImages?.length" description="暂无参考图" />
          </div>

          <div class="section-title" style="margin-top: 14px">部位放码尺寸</div>
          <a-table :data="detail.sizeParams || []" :pagination="false" size="small" row-key="part">
            <template #columns>
              <a-table-column title="部位" data-index="part" :width="110" />
              <a-table-column title="尺码" data-index="sizeLabel" :width="80" />
              <a-table-column title="数值" data-index="value" :width="90" />
              <a-table-column title="单位" data-index="unit" :width="70" />
            </template>
          </a-table>

          <div class="section-title" style="margin-top: 14px">工艺说明</div>
          <div class="meta-row">
            <span>廓形：{{ detail.layout?.silhouette || '-' }}</span>
            <span>面料：{{ detail.layout?.fabricFeature || '-' }}</span>
          </div>
          <div class="craft-box" v-html="detail.layout?.craftDescRich || detail.layout?.craftRequirement || '暂无工艺说明'"></div>

          <div class="section-title" style="margin-top: 14px">工艺图纸</div>
          <div class="image-row">
            <a-image
              v-for="item in detail.craftImages"
              :key="item.id"
              :src="item.imageUrl"
              width="90"
              height="90"
              fit="cover"
              style="border-radius: 6px"
            />
            <a-empty v-if="!detail.craftImages?.length" description="暂无工艺图纸" />
          </div>
        </section>

        <!-- 右：审版操作 -->
        <section class="review-right">
          <div class="section-title">审版意见</div>
          <div class="quick-tags">
            <a-tag
              v-for="preset in PRESET_OPINIONS"
              :key="preset"
              color="arcoblue"
              size="small"
              style="cursor: pointer"
              @click="appendOpinion(preset)"
            >
              {{ preset }}
            </a-tag>
          </div>
          <a-textarea
            v-model="reviewRemark"
            :rows="8"
            placeholder="请填写审版意见与修改要求，可点击上方快捷意见快速填入"
            :max-length="500"
            show-word-limit
          />

          <div class="decision-bar">
            <a-button
              type="primary"
              size="large"
              status="success"
              :loading="submitting"
              @click="submit('APPROVED')"
            >
              审版通过
            </a-button>
            <a-button
              size="large"
              status="danger"
              :loading="submitting"
              @click="submit('REJECTED')"
            >
              驳回修改
            </a-button>
          </div>

          <div class="section-title" style="margin-top: 18px">历史审版流转</div>
          <a-timeline v-if="detail.reviews?.length" style="margin-top: 8px">
            <a-timeline-item
              v-for="item in detail.reviews"
              :key="item.id"
              :dot-color="item.reviewStatus === 'APPROVED' ? 'green' : 'red'"
            >
              <div class="timeline-head">
                <a-tag :color="item.reviewStatus === 'APPROVED' ? 'green' : 'red'" size="small">
                  {{ item.reviewStatus === 'APPROVED' ? '通过' : '驳回' }}
                </a-tag>
                <span class="text-muted">{{ item.reviewerName }} · {{ formatDateTime(item.reviewTime) }}</span>
              </div>
              <div class="timeline-body">{{ item.reviewRemark || '（无意见）' }}</div>
            </a-timeline-item>
          </a-timeline>
          <a-empty v-else description="暂无审版记录" />
        </section>
      </div>
    </a-spin>
  </a-drawer>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import { formatDateTime } from '@/utils/format'
import {
  fetchPendingReviews,
  fetchReviewDetail,
  fetchReviewRecords,
  fetchDevWaves,
  submitReviewResult
} from '@/api/dev'

const PRESET_OPINIONS = [
  '尺寸合格，同意封样',
  '版型偏大，需收小 1-2cm',
  '工艺线迹要求补充说明',
  '面料效果与企划不符，需重新确认',
  '效果图与实物色差较大，需打色样'
]

const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const developWave = ref(undefined)
const waveOptions = ref([])
const loading = ref(false)

const drawerVisible = ref(false)
const detailLoading = ref(false)
const submitting = ref(false)
const activeProjectId = ref(null)
const reviewRemark = ref('')
const detail = reactive({
  project: null,
  referenceImages: [],
  sizeParams: [],
  craftImages: [],
  reviews: [],
  layout: null
})

onMounted(() => {
  loadData()
  loadWaves()
})

async function loadData() {
  loading.value = true
  try {
    const data = await fetchPendingReviews({
      page: current.value,
      size: pageSize.value,
      developWave: developWave.value,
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
    // 忽略
  }
}

function search() {
  current.value = 1
  loadData()
}

function reset() {
  keyword.value = ''
  developWave.value = undefined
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

async function openReview(record) {
  activeProjectId.value = record.id
  reviewRemark.value = ''
  drawerVisible.value = true
  detailLoading.value = true
  try {
    const [data, records] = await Promise.all([
      fetchReviewDetail(record.id),
      fetchReviewRecords(record.id)
    ])
    Object.assign(detail, {
      project: data.project || null,
      referenceImages: data.referenceImages || [],
      sizeParams: data.sizeParams || [],
      craftImages: data.craftImages || [],
      layout: data.layout || null,
      reviews: records || []
    })
  } catch (e) {
    Message.error(e.message)
  } finally {
    detailLoading.value = false
  }
}

function appendOpinion(preset) {
  reviewRemark.value = reviewRemark.value ? `${reviewRemark.value}；${preset}` : preset
}

async function submit(status) {
  if (status === 'REJECTED' && !reviewRemark.value.trim()) {
    Message.warning('驳回时请填写修改要求')
    return
  }
  submitting.value = true
  try {
    await submitReviewResult({
      projectId: activeProjectId.value,
      reviewStatus: status,
      reviewRemark: reviewRemark.value.trim()
    })
    Message.success(status === 'APPROVED' ? '审版通过，已进入核价环节' : '已驳回，版师将收到修改要求')
    drawerVisible.value = false
    loadData()
  } catch (e) {
    Message.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.review-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.section-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  font-size: 12px;
  color: var(--text-muted);
}

.image-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  min-height: 40px;
}

.craft-box {
  margin-top: 8px;
  padding: 10px 12px;
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
  font-size: 13px;
  line-height: 1.8;
  max-height: 200px;
  overflow: auto;
  background: var(--bg-subtle);
}

.quick-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 10px;
}

.decision-bar {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.timeline-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.timeline-body {
  font-size: 12px;
  color: var(--text-secondary, #4e5969);
  line-height: 1.7;
}
</style>
