<template>
  <PageLayout>
    <div class="process-dict-page">
      <!-- 左侧: 工艺大类导航面板 -->
      <div class="category-sidebar">
        <div class="category-sidebar-header">
          <span class="category-sidebar-title">
            <icon-apps style="margin-right: 6px;" />工艺大类
          </span>
          <a-button type="text" size="mini" status="success" @click="openAddCategoryModal">
            <template #icon><icon-plus /></template>新增大类
          </a-button>
        </div>

        <div class="category-list-box">
          <div
            class="category-item"
            :class="{ active: selectedCategoryId === null }"
            @click="selectCategory(null)"
          >
            <div class="cat-left">
              <span class="cat-icon-badge all-cat"><icon-apps /></span>
              <span class="cat-name">全部工序</span>
            </div>
            <span class="cat-count">{{ allProcessCount }}</span>
          </div>

          <div
            v-for="cat in processCategories"
            :key="cat.id"
            class="category-item"
            :class="{ active: selectedCategoryId === cat.id }"
            @click="selectCategory(cat.id)"
          >
            <div class="cat-left">
              <div class="cat-icon-badge" :style="{ backgroundColor: resolveCategoryBg(cat.categoryName) }">
                <component :is="resolveCategoryIconComponent(cat)" />
              </div>
              <div class="cat-text-group">
                <span class="cat-name">{{ cat.categoryName }}</span>
                <span class="cat-code mono">[{{ cat.categoryCode }}]</span>
              </div>
            </div>
            <div class="cat-right">
              <div class="cat-actions" @click.stop>
                <a-button type="text" size="mini" class="cat-action-btn" @click="openEditCategoryModal(cat)">
                  <template #icon><icon-edit /></template>
                </a-button>
                <a-popconfirm
                  content="确定要删除此工艺大类吗？"
                  type="warning"
                  @ok="handleDeleteCategory(cat.id)"
                >
                  <a-button type="text" status="danger" size="mini" class="cat-action-btn">
                    <template #icon><icon-delete /></template>
                  </a-button>
                </a-popconfirm>
              </div>
            </div>
          </div>
        </div>

        <div class="category-sidebar-footer">
          <a-button
            type="primary"
            size="small"
            long
            style="margin-bottom: 8px; font-weight: 600;"
            @click="openAddProcessModal"
          >
            <template #icon><icon-plus /></template>新增工序
          </a-button>
        </div>
      </div>

      <!-- 右侧: 工序列表与管理主面板 -->
      <div class="process-main-content">
        <!-- 工具栏 -->
        <div class="process-toolbar">
          <div class="toolbar-left-capsule">
            <h3 class="list-title">工序字典</h3>
            <span class="list-count">{{ filteredProcessTableData.length }} 项</span>
            <div class="search-composite" style="width: 240px;">
              <icon-search class="search-ico" style="margin-left: 10px;" />
              <input
                v-model="processSearchText"
                class="composite-input"
                placeholder="搜索工序名称、工序编码..."
                @keyup.enter="fetchProcesses"
              />
              <button
                v-if="processSearchText"
                class="search-clear"
                type="button"
                @click="processSearchText = ''"
              >×</button>
            </div>
            <a-button type="primary" @click="fetchProcesses">查询</a-button>
            <a-button @click="handleResetProcess">重置</a-button>
          </div>
          <div class="process-toolbar-right">
            <div class="disabled-toggle-pill">
              <a-checkbox v-model="includeDisabledProcess" @change="fetchProcesses">
                显示已停用工序
              </a-checkbox>
            </div>
          </div>
        </div>

        <!-- 工序表格 -->
        <div ref="processTableWrap" class="process-table-wrap">
          <a-table
            :data="pagedProcessData"
            :loading="processLoading"
            :pagination="false"
            row-key="id"
            bordered
            :scroll="{ x: '100%', y: processTableHeight }"
            class="process-table"
          >
          <template #columns>
            <a-table-column title="序号" :width="70" align="center">
              <template #cell="{ rowIndex }">{{ (processPage.current - 1) * processPage.size + rowIndex + 1 }}</template>
            </a-table-column>
            <a-table-column title="大类" :width="80" align="center">
              <template #cell="{ record }">
                <a-tag :color="resolveCategoryColor(record.categoryName)" size="small">
                  {{ record.categoryName || '缝制' }}
                </a-tag>
              </template>
            </a-table-column>
            <a-table-column title="工序编码" data-index="processCode" :width="120">
              <template #cell="{ record }">
                <span class="mono code-pill">{{ record.processCode }}</span>
              </template>
            </a-table-column>
            <a-table-column title="工序名称" data-index="processName" :min-width="180">
              <template #cell="{ record }">
                <span class="bold" style="color: var(--color-text-1);">{{ record.processName }}</span>
              </template>
            </a-table-column>
            <a-table-column title="标准工时" data-index="stdManHour" :width="100" align="right">
              <template #cell="{ record }">
                <span class="mono">{{ record.stdManHour }} 秒</span>
              </template>
            </a-table-column>
            <a-table-column v-if="canViewPrice" title="参考工价" data-index="piecePrice" :width="100" align="right">
              <template #cell="{ record }">
                <span class="mono bold" style="color: #ff5722;">¥ {{ Number(record.piecePrice).toFixed(2) }}</span>
              </template>
            </a-table-column>
            <a-table-column title="状态" :width="80" align="center">
              <template #cell="{ record }">
                <a-badge
                  :status="record.status === 1 ? 'success' : 'default'"
                  :text="record.status === 1 ? '启用' : '停用'"
                />
              </template>
            </a-table-column>
            <a-table-column title="操作" :width="110" align="center" fixed="right">
              <template #cell="{ record }">
                <a-space size="4">
                  <a-button type="text" size="small" @click="openEditProcessModal(record)">
                    编辑
                  </a-button>
                  <a-popconfirm
                    content="确定停用或删除此工序吗？"
                    type="warning"
                    @ok="handleDeleteProcess(record.id)"
                  >
                    <a-button type="text" status="danger" size="small">
                      删除
                    </a-button>
                  </a-popconfirm>
                </a-space>
              </template>
            </a-table-column>
          </template>
          </a-table>
        </div>
      </div>
    </div>

    <template #footer>
      <a-pagination
        :total="filteredProcessTableData.length"
        :current="processPage.current"
        :page-size="processPage.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handleProcessPageChange"
        @page-size-change="handleProcessPageSizeChange"
      />
    </template>

    <!-- 弹窗: 新增/编辑工艺大类表单 -->
    <a-modal
      v-model:visible="categoryModalVisible"
      :title="categoryForm.id ? '编辑工艺大类' : '新增工艺大类'"
      width="520px"
      @ok="handleSaveCategoryForm"
      :ok-loading="categoryFormSubmitting"
    >
      <a-form :model="categoryForm" layout="vertical" size="small">
        <a-form-item label="大类名称" required>
          <a-input v-model="categoryForm.categoryName" placeholder="如：裁床工段、特种缝制、锁钉包装" />
        </a-form-item>
        <a-form-item label="大类编码" required>
          <a-input v-model="categoryForm.categoryCode" placeholder="如：CUTTING、SPECIAL_SEWING" class="mono" />
        </a-form-item>
        <a-form-item label="选择系统专属图标">
          <div class="icon-selector-grid">
            <div
              v-for="item in AVAILABLE_CATEGORY_ICONS"
              :key="item.key"
              class="icon-grid-item"
              :class="{ selected: categoryForm.icon === item.key }"
              @click="categoryForm.icon = item.key"
            >
              <component :is="item.component" />
              <span class="icon-grid-label">{{ item.label }}</span>
            </div>
          </div>
        </a-form-item>
        <a-form-item label="排序序号">
          <a-input-number v-model="categoryForm.sortNo" :min="1" :max="999" style="width: 160px;" />
        </a-form-item>
        <a-form-item label="备注说明">
          <a-textarea v-model="categoryForm.remark" placeholder="大类适用工艺场景说明..." />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 弹窗: 新增/编辑工序表单 -->
    <a-modal
      v-model:visible="processModalVisible"
      :title="processForm.id ? '编辑标准工序' : '新增标准工序'"
      width="560px"
      @ok="handleSaveProcessForm"
      :ok-loading="processFormSubmitting"
    >
      <a-form :model="processForm" layout="vertical" size="small">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="所属工艺大类" required>
              <a-select v-model="processForm.categoryId" placeholder="选择工艺大类" allow-clear>
                <a-option
                  v-for="cat in processCategories"
                  :key="cat.id"
                  :value="cat.id"
                  :label="cat.categoryName"
                />
              </a-select>
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="工序编码" tooltip="系统按工艺大类与CAS版本号自动颁发单租户唯一流水编码，禁止手动篡改">
              <a-input v-model="processForm.processCode" placeholder="系统自动颁发..." class="mono" :disabled="true">
                <template #suffix>
                  <a-tooltip v-if="!processForm.id" content="重新生成下一个唯一流水号">
                    <a-button size="mini" type="text" @click="refreshNextProcessCode">
                      <template #icon><icon-refresh /></template>
                    </a-button>
                  </a-tooltip>
                </template>
              </a-input>
              <div style="font-size: 11px; color: var(--color-text-4); margin-top: 3px;">
                系统按大类规则自动颁发单租户唯一编码
              </div>
            </a-form-item>
          </a-col>
        </a-row>

        <a-form-item label="工序名称" required>
          <a-input v-model="processForm.processName" placeholder="如：领口罗纹与主标拼缝" />
        </a-form-item>

        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="标准工时 (秒)" required>
              <a-input-number v-model="processForm.stdManHour" :min="1" :step="5" style="width: 100%;">
                <template #suffix>秒</template>
              </a-input-number>
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="计件单价 (元)">
              <a-input-number v-model="processForm.piecePrice" :min="0" :precision="4" :step="0.05" style="width: 100%;">
                <template #prefix>¥</template>
              </a-input-number>
            </a-form-item>
          </a-col>
        </a-row>

        <a-form-item label="工序状态">
          <a-radio-group v-model="processForm.status" type="button" size="small">
            <a-radio :value="1">启用</a-radio>
            <a-radio :value="0">停用</a-radio>
          </a-radio-group>
        </a-form-item>
      </a-form>
    </a-modal>
  </PageLayout>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, nextTick } from 'vue'
import { Message } from '@arco-design/web-vue'
import {
  IconApps,
  IconPlus,
  IconEdit,
  IconDelete,
  IconCheck,
  IconScissor,
  IconSkin,
  IconCheckCircle,
  IconFire,
  IconTool,
  IconTag,
  IconArchive,
  IconExperiment
} from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchProcessCategories,
  saveProcessCategory,
  deleteProcessCategory,
  fetchProcessList,
  saveProcess,
  fetchNextCode
} from '@/api/bom'
import { fetchQcItemOptions } from '@/api/qc'
import { authState, canViewPiecePrice } from '@/stores/auth'

const canViewPrice = computed(() => canViewPiecePrice(authState.profile))

const AVAILABLE_CATEGORY_ICONS = [
  { key: 'scissor', label: '裁切/剪刀', component: IconScissor },
  { key: 'skin', label: '车缝/服装', component: IconSkin },
  { key: 'fire', label: '整烫/高温', component: IconFire },
  { key: 'archive', label: '包装/装箱', component: IconArchive },
  { key: 'check-circle', label: '终检/质检', component: IconCheckCircle },
  { key: 'tool', label: '特种设备', component: IconTool },
  { key: 'tag', label: '吊牌/辅料', component: IconTag },
  { key: 'experiment', label: '水洗/印花', component: IconExperiment }
]

function resolveCategoryIconComponent(cat) {
  if (cat?.icon) {
    const match = AVAILABLE_CATEGORY_ICONS.find(i => i.key === cat.icon)
    if (match) return match.component
  }
  const name = cat?.categoryName || ''
  if (name.includes('裁') || name.includes('剪')) return IconScissor
  if (name.includes('缝') || name.includes('车') || name.includes('拼')) return IconSkin
  if (name.includes('烫') || name.includes('定型')) return IconFire
  if (name.includes('包') || name.includes('箱') || name.includes('检')) return IconArchive
  return IconTool
}

function resolveCategoryBg(name) {
  if (!name) return '#f2f3f5'
  if (name.includes('裁') || name.includes('剪')) return '#fff7e6'
  if (name.includes('缝') || name.includes('车')) return '#e8ffea'
  if (name.includes('烫')) return '#fff0f6'
  if (name.includes('包') || name.includes('检')) return '#e8f3ff'
  return '#f2f3f5'
}

function resolveCategoryColor(name) {
  if (!name) return 'arcoblue'
  if (name.includes('裁') || name.includes('剪')) return 'orange'
  if (name.includes('缝') || name.includes('车')) return 'green'
  if (name.includes('烫')) return 'magenta'
  if (name.includes('包') || name.includes('检')) return 'arcoblue'
  return 'gray'
}

const processCategories = ref([])
const selectedCategoryId = ref(null)
const processTableData = ref([])
const processLoading = ref(false)
const processSearchText = ref('')
const includeDisabledProcess = ref(false)

const allProcessCount = computed(() => processTableData.value.length)

const filteredProcessTableData = computed(() => {
  let list = processTableData.value || []
  if (selectedCategoryId.value !== null) {
    list = list.filter(p => p.categoryId === selectedCategoryId.value)
  }
  if (!includeDisabledProcess.value) {
    list = list.filter(p => p.status === 1)
  }
  if (processSearchText.value && processSearchText.value.trim()) {
    const q = processSearchText.value.trim().toLowerCase()
    list = list.filter(p =>
      (p.processName && p.processName.toLowerCase().includes(q)) ||
      (p.processCode && p.processCode.toLowerCase().includes(q)) ||
      (p.categoryName && p.categoryName.toLowerCase().includes(q))
    )
  }
  return list
})

const processPage = reactive({ current: 1, size: 10 })

const pagedProcessData = computed(() => {
  const list = filteredProcessTableData.value || []
  const start = (processPage.current - 1) * processPage.size
  return list.slice(start, start + processPage.size)
})

function handleProcessPageChange(page) {
  processPage.current = page
}

function handleProcessPageSizeChange(size) {
  processPage.size = size
  processPage.current = 1
}

watch([processSearchText, selectedCategoryId, includeDisabledProcess], () => {
  processPage.current = 1
})

watch(filteredProcessTableData, (list) => {
  const maxPage = Math.max(1, Math.ceil((list?.length || 0) / processPage.size))
  if (processPage.current > maxPage) processPage.current = maxPage
})

async function fetchCategories() {
  try {
    const res = await fetchProcessCategories()
    processCategories.value = res?.data || res || []
  } catch (err) {
    Message.error('加载工艺大类失败: ' + (err.message || '网络异常'))
  }
}

async function fetchProcesses() {
  processLoading.value = true
  try {
    const res = await fetchProcessList({ includeDisabled: true })
    processTableData.value = res?.data || res || []
  } catch (err) {
    Message.error('加载工序列表失败: ' + (err.message || '网络异常'))
  } finally {
    processLoading.value = false
  }
}

function handleResetProcess() {
  processSearchText.value = ''
  includeDisabledProcess.value = false
  selectedCategoryId.value = null
  fetchProcesses()
}

function selectCategory(id) {
  selectedCategoryId.value = id
}

/* 工艺大类表单 */
const categoryModalVisible = ref(false)
const categoryFormSubmitting = ref(false)
const categoryForm = reactive({
  id: null,
  categoryName: '',
  categoryCode: '',
  icon: 'skin',
  sortNo: 10,
  remark: ''
})

function openAddCategoryModal() {
  categoryForm.id = null
  categoryForm.categoryName = ''
  categoryForm.categoryCode = ''
  categoryForm.icon = 'skin'
  categoryForm.sortNo = (processCategories.value.length + 1) * 10
  categoryForm.remark = ''
  categoryModalVisible.value = true
}

function openEditCategoryModal(cat) {
  categoryForm.id = cat.id
  categoryForm.categoryName = cat.categoryName
  categoryForm.categoryCode = cat.categoryCode
  categoryForm.icon = cat.icon || 'skin'
  categoryForm.sortNo = cat.sortNo || 10
  categoryForm.remark = cat.remark || ''
  categoryModalVisible.value = true
}

async function handleSaveCategoryForm() {
  if (!categoryForm.categoryName.trim()) {
    Message.warning('请输入大类名称')
    return false
  }
  if (!categoryForm.categoryCode.trim()) {
    Message.warning('请输入大类编码')
    return false
  }
  categoryFormSubmitting.value = true
  try {
    await saveProcessCategory({
      id: categoryForm.id,
      categoryName: categoryForm.categoryName.trim(),
      categoryCode: categoryForm.categoryCode.trim().toUpperCase(),
      icon: categoryForm.icon,
      sortNo: categoryForm.sortNo,
      remark: categoryForm.remark
    })
    Message.success(categoryForm.id ? '更新工艺大类成功' : '新增工艺大类成功')
    categoryModalVisible.value = false
    await fetchCategories()
    return true
  } catch (e) {
    Message.error('保存大类失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    categoryFormSubmitting.value = false
  }
}

async function handleDeleteCategory(id) {
  try {
    await deleteProcessCategory(id)
    Message.success('工艺大类已删除')
    if (selectedCategoryId.value === id) selectedCategoryId.value = null
    await fetchCategories()
    await fetchProcesses()
  } catch (e) {
    Message.error('删除大类失败: ' + (e.message || '网络异常'))
  }
}

/* 工序表单 */
const processModalVisible = ref(false)
const processFormSubmitting = ref(false)

const processForm = reactive({
  id: null,
  categoryId: null,
  processCode: '',
  processName: '',
  stdManHour: 120,
  piecePrice: 1.0,
  status: 1
})

async function openAddProcessModal() {
  processForm.id = null
  processForm.categoryId = selectedCategoryId.value || (processCategories.value[0]?.id || null)
  processForm.processCode = ''
  processForm.processName = ''
  processForm.stdManHour = 120
  processForm.piecePrice = 1.0
  processForm.status = 1
  processModalVisible.value = true
  await refreshNextProcessCode()
}

// 通过 CAS 发号服务获取下一个单租户唯一流水编码
async function refreshNextProcessCode() {
  if (processForm.id) return
  const cat = processCategories.value.find(c => c.id === processForm.categoryId)
  const prefix = (cat?.categoryCode || 'PROC').toUpperCase()
  try {
    const res = await fetchNextCode('PROCESS', prefix, 3)
    processForm.processCode = res?.data || res || ''
  } catch (_) {
    processForm.processCode = `${prefix}_${Date.now().toString().slice(-4)}`
  }
}

// 监听工序所属大类变动，自动刷新编码
watch(() => processForm.categoryId, (newCatId) => {
  if (!processForm.id && processModalVisible.value && newCatId) {
    refreshNextProcessCode()
  }
})

function openEditProcessModal(p) {
  processForm.id = p.id
  processForm.categoryId = p.categoryId
  processForm.processCode = p.processCode
  processForm.processName = p.processName
  processForm.stdManHour = p.stdManHour ?? 0
  processForm.piecePrice = p.piecePrice || 0
  processForm.status = p.status === 0 ? 0 : 1
  processModalVisible.value = true
}

async function handleSaveProcessForm() {
  if (!processForm.processName.trim()) {
    Message.warning('请输入工序名称')
    return false
  }
  if (!processForm.processCode.trim()) {
    Message.warning('请输入工序编码')
    return false
  }
  processFormSubmitting.value = true
  try {
    await saveProcess({
      id: processForm.id,
      categoryId: processForm.categoryId,
      processCode: processForm.processCode.trim().toUpperCase(),
      processName: processForm.processName.trim(),
      stdManHour: processForm.stdManHour,
      piecePrice: processForm.piecePrice,
      status: processForm.status
    })
    Message.success(processForm.id ? '更新工序成功' : '新增工序成功')
    processModalVisible.value = false
    await fetchProcesses()
    return true
  } catch (e) {
    Message.error('保存工序失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    processFormSubmitting.value = false
  }
}

async function handleDeleteProcess(id) {
  try {
    await saveProcess({ id, status: 0 })
    Message.success('工序已停用')
    await fetchProcesses()
  } catch (e) {
    Message.error('停用工序失败: ' + (e.message || '网络异常'))
  }
}

const processTableWrap = ref(null)
const processTableHeight = ref(400)
let processTableResizeObserver = null

function measureProcessTableHeight() {
  if (processTableWrap.value) {
    processTableHeight.value = Math.max(120, processTableWrap.value.clientHeight - 48)
  }
}

onMounted(async () => {
  await fetchCategories()
  await fetchProcesses()
  nextTick(() => {
    measureProcessTableHeight()
    if (window.ResizeObserver && processTableWrap.value) {
      processTableResizeObserver = new ResizeObserver(() => measureProcessTableHeight())
      processTableResizeObserver.observe(processTableWrap.value)
    }
  })
})
</script>

<style scoped>
.process-dict-page {
  display: flex;
  gap: 16px;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 12px;
  padding: 16px;
  box-sizing: border-box;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.category-sidebar {
  width: 260px;
  flex: none;
  border-right: 1px solid var(--color-border-2);
  padding-right: 16px;
  display: flex;
  flex-direction: column;
}

.category-sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--color-border-2);
}

.category-sidebar-title {
  font-size: 14px;
  font-weight: 700;
  display: flex;
  align-items: center;
  color: var(--color-text-1);
}

.category-list-box {
  flex: 1;
  overflow-y: auto;
  padding: 10px 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.category-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  border-radius: 8px;
  cursor: pointer;
  border: 1px solid transparent;
  transition: all 0.15s ease;
}

.category-item:hover {
  background: var(--color-fill-2);
}

.category-item.active {
  background: rgba(var(--primary-6), 0.08);
  border-color: rgba(var(--primary-6), 0.3);
}

.cat-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.cat-icon-badge {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex: none;
}

.cat-icon-badge.all-cat {
  background: var(--color-fill-3);
  color: var(--color-text-2);
}

.cat-text-group {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.cat-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.cat-code {
  font-size: 10.5px;
  color: var(--color-text-3);
}

.cat-count {
  font-size: 11px;
  font-family: var(--mono);
  background: var(--color-fill-3);
  border-radius: 10px;
  padding: 1px 6px;
  color: var(--color-text-2);
}

.cat-actions {
  display: flex;
  align-items: center;
  gap: 2px;
}

.category-sidebar-footer {
  padding-top: 12px;
  border-top: 1px solid var(--color-border-2);
}

.process-main-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.process-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.toolbar-left-capsule {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.03);
}

.toolbar-left-capsule .list-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  white-space: nowrap;
}

.toolbar-left-capsule .list-count {
  font-size: 12px;
  color: #64748b;
  white-space: nowrap;
  padding-right: 4px;
}

.process-toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: auto;
  flex-shrink: 0;
}

.disabled-toggle-pill {
  display: inline-flex;
  align-items: center;
  height: 34px;
  padding: 0 12px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
  user-select: none;
  transition: border-color 0.15s ease;
}

.disabled-toggle-pill:hover {
  border-color: #cbd5e1;
}

.btn-highlight-add {
  font-weight: 600;
  box-shadow: 0 2px 6px rgba(var(--primary-6), 0.3);
  border-radius: 6px;
}

.code-pill {
  background: var(--color-fill-2);
  border-radius: 4px;
  padding: 2px 6px;
  font-size: 13px;
}

.process-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.process-table {
  width: 100%;
}

.icon-selector-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.icon-grid-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px;
  border-radius: 6px;
  border: 1px solid var(--color-border-2);
  cursor: pointer;
  transition: all 0.15s;
}

.icon-grid-item:hover {
  background: var(--color-fill-2);
}

.icon-grid-item.selected {
  border-color: rgb(var(--primary-6));
  background: rgba(var(--primary-6), 0.08);
  color: rgb(var(--primary-6));
}

.icon-grid-label {
  font-size: 11px;
}

/* 一体化搜索栏风格对齐 */
.search-composite {
  display: inline-flex;
  align-items: center;
  height: 32px;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  box-sizing: border-box;
  padding: 0 8px 0 0;
  transition: all 0.2s ease;
}
.search-composite:hover {
  border-color: var(--color-border-3, #c9cdd4);
}
.search-composite:focus-within {
  border-color: rgb(var(--primary-6));
  box-shadow: 0 0 0 2px rgba(var(--primary-6), 0.12);
  background: var(--color-bg-2, #ffffff);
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
