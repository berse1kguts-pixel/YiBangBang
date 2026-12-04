<template>
  <PageLayout>
    <template #toolbar>
      <a-select
        v-model="projectId"
        :loading="projectsLoading"
        placeholder="请选择开发项目"
        allow-search
        style="width: 300px"
        @change="loadPricing"
      >
        <a-option v-for="item in projectOptions" :key="item.id" :value="item.id">
          {{ item.projectNo }} · {{ item.projectName }}
        </a-option>
      </a-select>
      <div v-if="project" class="head-meta">
        <a-tag color="arcoblue" size="small">{{ project.styleNo || '未填款号' }}</a-tag>
        <a-tag :color="project.reviewStatus === 'APPROVED' ? 'green' : 'orange'" size="small">
          {{ project.reviewStatus === 'APPROVED' ? '已通过审版' : '尚未通过审版' }}
        </a-tag>
      </div>
      <div class="toolbar-right">
        <a-button type="primary" :loading="saving" @click="save">保存核价单</a-button>
      </div>
    </template>

    <div v-if="project" class="pricing">
      <div class="pricing-main">
        <!-- 1. 面料用量与单价核算 -->
        <section class="card">
          <div class="card-head">
            <div class="card-title"><span class="step">1</span>面料用量与单价核算</div>
            <div class="card-sum">面料成本 <b class="mono">¥{{ fabricCost }}</b></div>
          </div>
          <a-table :data="fabricBom" :pagination="false" row-key="rowKey" size="small">
            <template #columns>
              <a-table-column title="物料编码" :width="130">
                <template #cell="{ record }">
                  <a-input v-model="record.materialCode" placeholder="如 F-001" size="small" />
                </template>
              </a-table-column>
              <a-table-column title="物料名称">
                <template #cell="{ record }">
                  <a-input v-model="record.materialName" placeholder="如 380g 毛圈布" size="small" />
                </template>
              </a-table-column>
              <a-table-column title="单价(元)" :width="120" align="right">
                <template #cell="{ record }">
                  <a-input-number
                    v-model="record.unitPrice"
                    :min="0"
                    :precision="2"
                    :hide-button="true"
                    placeholder="0.00"
                    size="small"
                    style="width: 100%"
                  />
                </template>
              </a-table-column>
              <a-table-column title="单件用量" :width="120" align="right">
                <template #cell="{ record }">
                  <a-input-number
                    v-model="record.usageQty"
                    :min="0"
                    :precision="3"
                    :hide-button="true"
                    placeholder="0.000"
                    size="small"
                    style="width: 100%"
                  />
                </template>
              </a-table-column>
              <a-table-column title="小计(元)" :width="110" align="right">
                <template #cell="{ record }">
                  <span class="mono sub-value" :class="{ filled: hasValue(record) }">{{ subtotalOf(record) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="" :width="46" align="center">
                <template #cell="{ rowIndex }">
                  <a-button
                    type="text"
                    size="mini"
                    status="danger"
                    title="删除该行"
                    @click="removeRow(fabricBom, rowIndex)"
                  >
                    <icon-delete />
                  </a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
          <div class="card-foot">
            <a-button type="dashed" @click="addRow(fabricBom)">
              <template #icon><icon-plus /></template>
              添加面料行
            </a-button>
            <span class="foot-hint">小计 = 单价 × 单件用量</span>
          </div>
        </section>

        <!-- 2. 辅料单件单耗核算 -->
        <section class="card">
          <div class="card-head">
            <div class="card-title"><span class="step">2</span>辅料单件单耗核算</div>
            <div class="card-sum">辅料成本 <b class="mono">¥{{ accessoryCost }}</b></div>
          </div>
          <a-table :data="accessoryBom" :pagination="false" row-key="rowKey" size="small">
            <template #columns>
              <a-table-column title="物料编码" :width="130">
                <template #cell="{ record }">
                  <a-input v-model="record.materialCode" placeholder="如 A-001" size="small" />
                </template>
              </a-table-column>
              <a-table-column title="物料名称">
                <template #cell="{ record }">
                  <a-input v-model="record.materialName" placeholder="如 主唛 / 拉链 / 纽扣" size="small" />
                </template>
              </a-table-column>
              <a-table-column title="单价(元)" :width="120" align="right">
                <template #cell="{ record }">
                  <a-input-number
                    v-model="record.unitPrice"
                    :min="0"
                    :precision="2"
                    :hide-button="true"
                    placeholder="0.00"
                    size="small"
                    style="width: 100%"
                  />
                </template>
              </a-table-column>
              <a-table-column title="单件用量" :width="120" align="right">
                <template #cell="{ record }">
                  <a-input-number
                    v-model="record.usageQty"
                    :min="0"
                    :precision="3"
                    :hide-button="true"
                    placeholder="0.000"
                    size="small"
                    style="width: 100%"
                  />
                </template>
              </a-table-column>
              <a-table-column title="小计(元)" :width="110" align="right">
                <template #cell="{ record }">
                  <span class="mono sub-value" :class="{ filled: hasValue(record) }">{{ subtotalOf(record) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="" :width="46" align="center">
                <template #cell="{ rowIndex }">
                  <a-button
                    type="text"
                    size="mini"
                    status="danger"
                    title="删除该行"
                    @click="removeRow(accessoryBom, rowIndex)"
                  >
                    <icon-delete />
                  </a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
          <div class="card-foot">
            <a-button type="dashed" @click="addRow(accessoryBom)">
              <template #icon><icon-plus /></template>
              添加辅料行
            </a-button>
            <span class="foot-hint">小计 = 单价 × 单件用量</span>
          </div>
        </section>

        <!-- 3. 加工费 / 制版费 / 物流与杂费 -->
        <section class="card">
          <div class="card-head">
            <div class="card-title"><span class="step">3</span>其他费用与规格</div>
          </div>
          <div class="fee-grid">
            <div class="fee-item">
              <label>车缝加工工价</label>
              <a-input-number
                v-model="form.processingFee"
                :min="0"
                :precision="2"
                :hide-button="true"
                placeholder="0.00"
                style="width: 100%"
              >
                <template #prefix>¥</template>
              </a-input-number>
            </div>
            <div class="fee-item">
              <label>制版打样分摊费</label>
              <a-input-number
                v-model="form.patternFee"
                :min="0"
                :precision="2"
                :hide-button="true"
                placeholder="0.00"
                style="width: 100%"
              >
                <template #prefix>¥</template>
              </a-input-number>
            </div>
            <div class="fee-item">
              <label>后整与物流运输费</label>
              <a-input-number
                v-model="form.logisticsFee"
                :min="0"
                :precision="2"
                :hide-button="true"
                placeholder="0.00"
                style="width: 100%"
              >
                <template #prefix>¥</template>
              </a-input-number>
            </div>
            <div class="fee-item">
              <label>其他杂费 / 税费</label>
              <a-input-number
                v-model="form.otherFee"
                :min="0"
                :precision="2"
                :hide-button="true"
                placeholder="0.00"
                style="width: 100%"
              >
                <template #prefix>¥</template>
              </a-input-number>
            </div>
          </div>

          <div class="scope-grid">
            <div class="fee-item">
              <label>款式颜色（回车添加）</label>
              <a-select
                v-model="form.styleColors"
                multiple
                allow-create
                filterable
                placeholder="如 黑色 / 米白 / 藏青"
                style="width: 100%"
              />
            </div>
            <div class="fee-item">
              <label>款式尺码（回车添加）</label>
              <a-select
                v-model="form.styleSizes"
                multiple
                allow-create
                filterable
                placeholder="如 S / M / L / XL"
                style="width: 100%"
              />
            </div>
          </div>
        </section>
      </div>

      <!-- 右侧：单件确价看板 -->
      <aside class="pricing-side">
        <section class="card summary">
          <div class="summary-title">单件确价</div>

          <div class="summary-label">单件核算成本</div>
          <div class="summary-value mono">¥{{ unitBasePrice }}</div>

          <div class="breakdown">
            <div v-for="part in costParts" :key="part.label" class="breakdown-line">
              <span class="bd-name">{{ part.label }}</span>
              <div class="bd-bar">
                <i :style="{ width: part.percent + '%', opacity: part.opacity }"></i>
              </div>
              <span class="bd-value mono">¥{{ part.value }}</span>
            </div>
          </div>

          <div class="quote-field">
            <label>建议出厂报价</label>
            <a-input-number
              v-model="form.suggestSellingPrice"
              :min="0"
              :precision="2"
              :hide-button="true"
              placeholder="请输入报价"
              size="large"
              style="width: 100%"
            >
              <template #prefix>¥</template>
              <template #suffix>
                <span class="quote-unit">元/件</span>
              </template>
            </a-input-number>
          </div>

          <div class="margin-row">
            <span>毛利率参考</span>
            <b class="mono" :class="marginClass">{{ marginRate === null ? '—' : marginRate + '%' }}</b>
          </div>

          <div class="summary-tip">
            单件核算成本 = 面料 + 辅料 + 加工费 + 制版费 + 物流费 + 其他（保存后由后端复核计算）
          </div>
        </section>
      </aside>
    </div>

    <div v-else class="blank">
      <a-empty description="请先选择开发项目" />
    </div>
  </PageLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { IconDelete, IconPlus } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import { fetchDevProjects, fetchPricing, savePricing } from '@/api/dev'

const route = useRoute()

const projectOptions = ref([])
const projectsLoading = ref(false)
const projectId = ref(route.query.projectId ? Number(route.query.projectId) : undefined)
const project = ref(null)
const pricing = ref(null)
const saving = ref(false)

const fabricBom = ref([])
const accessoryBom = ref([])
const form = reactive({
  processingFee: null,
  patternFee: null,
  logisticsFee: null,
  otherFee: null,
  suggestSellingPrice: null,
  styleColors: [],
  styleSizes: []
})

onMounted(async () => {
  await loadProjects()
  if (projectId.value) {
    await loadPricing()
  }
})

async function loadProjects() {
  projectsLoading.value = true
  try {
    const data = await fetchDevProjects({ page: 1, size: 100 })
    projectOptions.value = data.records || []
    if (!projectId.value && projectOptions.value.length) {
      projectId.value = projectOptions.value[0].id
      await loadPricing()
    }
  } catch (e) {
    Message.error(e.message)
  } finally {
    projectsLoading.value = false
  }
}

async function loadPricing() {
  if (!projectId.value) return
  try {
    const data = await fetchPricing(projectId.value)
    project.value = { ...data }
    pricing.value = data.pricing || null
    fabricBom.value = toRows(data.fabricBom)
    accessoryBom.value = toRows(data.accessoryBom)
    // 首次核价不预填 0，避免误以为已填写
    const saved = data.pricing || null
    Object.assign(form, {
      processingFee: saved ? Number(saved.processingFee || 0) : null,
      patternFee: saved ? Number(saved.patternFee || 0) : null,
      logisticsFee: saved ? Number(saved.logisticsFee || 0) : null,
      otherFee: saved ? Number(saved.otherFee || 0) : null,
      suggestSellingPrice: saved ? Number(saved.suggestSellingPrice || 0) : null,
      styleColors: data.styleColors || [],
      styleSizes: data.styleSizes || []
    })
    if (!fabricBom.value.length) addRow(fabricBom.value)
    if (!accessoryBom.value.length) addRow(accessoryBom.value)
  } catch (e) {
    Message.error(e.message)
  }
}

function toRows(list) {
  return (list || []).map((item, index) => ({
    ...item,
    rowKey: index + '-' + Math.random().toString(36).slice(2),
    unitPrice: item.unitPrice === null || item.unitPrice === undefined ? null : Number(item.unitPrice),
    usageQty: item.usageQty === null || item.usageQty === undefined ? null : Number(item.usageQty)
  }))
}

function addRow(list) {
  list.push({
    rowKey: Date.now() + Math.random(),
    materialCode: '',
    materialName: '',
    unitPrice: null,
    usageQty: null
  })
}

function removeRow(list, index) {
  list.splice(index, 1)
}

function hasValue(record) {
  const priceFilled = record.unitPrice !== null && record.unitPrice !== undefined
  const qtyFilled = record.usageQty !== null && record.usageQty !== undefined
  return priceFilled || qtyFilled
}

function subtotalValue(record) {
  return (Number(record.unitPrice) || 0) * (Number(record.usageQty) || 0)
}

function subtotalOf(record) {
  return hasValue(record) ? subtotalValue(record).toFixed(2) : '—'
}

const fabricCost = computed(() => sumOf(fabricBom.value))
const accessoryCost = computed(() => sumOf(accessoryBom.value))

const unitBasePrice = computed(() => {
  const total =
    Number(fabricCost.value) +
    Number(accessoryCost.value) +
    (Number(form.processingFee) || 0) +
    (Number(form.patternFee) || 0) +
    (Number(form.logisticsFee) || 0) +
    (Number(form.otherFee) || 0)
  return total.toFixed(2)
})

/** 成本构成（右侧看板条形拆解，按占比画长度） */
const costParts = computed(() => {
  const items = [
    { label: '面料', value: Number(fabricCost.value) || 0, opacity: 1 },
    { label: '辅料', value: Number(accessoryCost.value) || 0, opacity: 0.82 },
    { label: '加工费', value: Number(form.processingFee) || 0, opacity: 0.66 },
    { label: '制版费', value: Number(form.patternFee) || 0, opacity: 0.52 },
    { label: '物流费', value: Number(form.logisticsFee) || 0, opacity: 0.38 },
    { label: '其他', value: Number(form.otherFee) || 0, opacity: 0.26 }
  ]
  const total = items.reduce((sum, item) => sum + item.value, 0)
  return items.map((item) => ({
    ...item,
    value: item.value.toFixed(2),
    percent: total > 0 ? (item.value / total) * 100 : 0
  }))
})

const marginRate = computed(() => {
  const suggest = Number(form.suggestSellingPrice) || 0
  const cost = Number(unitBasePrice.value) || 0
  if (!suggest) return null
  return (((suggest - cost) / suggest) * 100).toFixed(2)
})

const marginClass = computed(() => {
  if (marginRate.value === null) return 'neutral'
  return Number(marginRate.value) >= 0 ? 'profit' : 'loss'
})

function sumOf(list) {
  return list.reduce((acc, item) => acc + subtotalValue(item), 0).toFixed(2)
}

async function save() {
  if (!projectId.value) {
    Message.warning('请先选择开发项目')
    return
  }
  saving.value = true
  try {
    const data = await savePricing({
      projectId: projectId.value,
      fabricBom: cleanRows(fabricBom.value),
      accessoryBom: cleanRows(accessoryBom.value),
      processingFee: Number(form.processingFee) || 0,
      patternFee: Number(form.patternFee) || 0,
      logisticsFee: Number(form.logisticsFee) || 0,
      otherFee: Number(form.otherFee) || 0,
      suggestSellingPrice: Number(form.suggestSellingPrice) || 0,
      styleColors: form.styleColors,
      styleSizes: form.styleSizes,
      status: 'CONFIRMED'
    })
    pricing.value = data.pricing || null
    Message.success(`核价单已保存，单件基准成本 ¥${data.pricing?.unitBasePrice ?? unitBasePrice.value}`)
  } catch (e) {
    Message.error(e.message)
  } finally {
    saving.value = false
  }
}

function cleanRows(list) {
  return list
    .filter((item) => item.materialName || item.materialCode)
    .map((item) => ({
      materialCode: item.materialCode,
      materialName: item.materialName,
      unitPrice: Number(item.unitPrice) || 0,
      usageQty: Number(item.usageQty) || 0
    }))
}
</script>

<style scoped>
.pricing {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 330px;
  gap: 14px;
  align-items: start;
  padding: 16px;
}

.pricing-main {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.pricing-side {
  position: sticky;
  top: 0;
  min-width: 0;
}

.card {
  min-width: 0;
  background: var(--bg-surface, #fff);
  border: 1px solid var(--border-subtle);
  border-radius: 12px;
  padding: 14px 16px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary);
}

.step {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 6px;
  background: var(--accent-soft);
  color: var(--accent-primary);
  font-size: 12px;
  font-weight: 700;
}

.card-sum {
  font-size: 12px;
  color: var(--text-muted);
}

.card-sum b {
  font-size: 14px;
  color: var(--text-primary);
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
}

.foot-hint {
  font-size: 12px;
  color: var(--text-muted);
}

.sub-value {
  color: var(--text-muted);
}

.sub-value.filled {
  color: var(--text-primary);
  font-weight: 700;
}

.fee-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px 16px;
}

.scope-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 16px;
  margin-top: 14px;
}

.fee-item label {
  display: block;
  font-size: 12px;
  color: var(--text-muted);
  margin-bottom: 4px;
}

/* 右侧看板 */
.summary {
  background: linear-gradient(160deg, var(--accent-soft), var(--bg-surface, #fff) 55%);
  border-color: var(--accent-border);
}

.summary-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--accent-text);
  margin-bottom: 12px;
}

.summary-label {
  font-size: 12px;
  color: var(--text-muted);
}

.summary-value {
  font-size: 34px;
  font-weight: 800;
  letter-spacing: -1px;
  color: var(--text-primary);
  line-height: 1.2;
  margin: 2px 0 12px;
}

.breakdown {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--bg-surface, #fff);
  border: 1px solid var(--border-subtle);
}

.breakdown-line {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr) 68px;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.bd-name {
  color: var(--text-muted);
}

.bd-bar {
  height: 6px;
  border-radius: 999px;
  background: var(--bg-subtle);
  overflow: hidden;
}

.bd-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: var(--accent-primary);
  transition: width 0.2s ease;
}

.bd-value {
  text-align: right;
  color: var(--text-secondary, #4e5969);
}

.quote-field {
  margin-top: 14px;
}

.quote-field label {
  display: block;
  font-size: 12px;
  color: var(--text-muted);
  margin-bottom: 4px;
}

.quote-unit {
  font-size: 12px;
  color: var(--text-muted);
}

.margin-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
  padding: 8px 12px;
  border-radius: 8px;
  background: var(--bg-surface, #fff);
  border: 1px solid var(--border-subtle);
  font-size: 12px;
  color: var(--text-muted);
}

.margin-row b {
  font-size: 20px;
}

.profit {
  color: var(--status-success);
}

.loss {
  color: var(--status-danger);
}

.neutral {
  color: var(--text-muted);
}

.summary-tip {
  margin-top: 10px;
  font-size: 11px;
  line-height: 1.7;
  color: var(--text-muted);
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

@media (max-width: 1280px) {
  .pricing {
    grid-template-columns: 1fr;
  }

  .pricing-side {
    position: static;
  }

  .fee-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .fee-grid,
  .scope-grid {
    grid-template-columns: 1fr;
  }
}
</style>
