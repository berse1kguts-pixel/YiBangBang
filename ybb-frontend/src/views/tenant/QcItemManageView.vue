<template>
  <PageLayout>
    <!-- 顶部统一标准工具栏（对齐全系统风格） -->
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="list-title">质检项库</h3>
          <span class="list-count">{{ totalCount }} 项</span>

          <div class="search-composite">
            <!-- 缺陷等级：宽度适中，完整展示文字 -->
            <a-select
              v-model="searchGrade"
              class="composite-select"
              placeholder="缺陷等级"
              allow-clear
              :bordered="false"
              style="width: 120px; flex: 0 0 120px;"
              @change="handleFilterChange"
            >
              <a-option value="CRITICAL">{{ enumLabel('grade', 'CRITICAL') }}</a-option>
              <a-option value="MAJOR">{{ enumLabel('grade', 'MAJOR') }}</a-option>
              <a-option value="MINOR">{{ enumLabel('grade', 'MINOR') }}</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <!-- 启用状态：宽度适中，完整展示文字 -->
            <a-select
              v-model="searchStatus"
              class="composite-select"
              placeholder="启用状态"
              allow-clear
              :bordered="false"
              style="width: 116px; flex: 0 0 116px;"
              @change="handleFilterChange"
            >
              <a-option :value="1">已启用</a-option>
              <a-option :value="0">已停用</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <!-- 搜索框：融为一体 -->
            <icon-search class="search-ico" />
            <input
              v-model="searchKeyword"
              class="composite-input"
              placeholder="搜索编码、质检项名称、判定要求..."
              @keyup.enter="handleSearch"
            />
            <button
              v-if="searchKeyword"
              class="search-clear"
              type="button"
              @click="searchKeyword = ''; handleSearch()"
            >×</button>
          </div>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button @click="handleReset">重置</a-button>
        </div>

        <div class="toolbar-right">
          <!-- 高度融合的轻质感操作按钮 -->
          <button
            type="button"
            class="btn-action-blend btn-create"
            @click="openAddModal"
          >
            <icon-plus class="action-ico" />
            <span>新增质检项</span>
          </button>
        </div>
      </div>
    </template>

    <div class="qc-item-page">
      <!-- 左侧: 工段大类侧边栏 (与工艺大类打通，支持新增与编辑) -->
      <div class="category-sidebar">
        <div class="category-sidebar-header">
          <span class="category-sidebar-title">
            <icon-apps style="margin-right: 6px;" />工段大类
          </span>
          <a-button type="text" size="mini" status="success" @click="openAddCategoryModal">
            <template #icon><icon-plus /></template>新增大类
          </a-button>
        </div>

        <div class="category-list-box">
          <div
            class="category-item"
            :class="{ active: selectedCategoryCode === null }"
            @click="selectCategory(null)"
          >
            <div class="cat-left">
              <span class="cat-icon-badge all-cat"><icon-apps /></span>
              <span class="cat-name">全部工段</span>
            </div>
            <span class="cat-count">{{ totalCount }}</span>
          </div>

          <div
            v-for="cat in processCategories"
            :key="cat.id"
            class="category-item"
            :class="{ active: selectedCategoryCode === cat.categoryCode }"
            @click="selectCategory(cat.categoryCode)"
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
              <span class="cat-count">{{ getCategoryCount(cat.categoryCode) }}</span>
              <div class="cat-actions" @click.stop>
                <a-button type="text" size="mini" class="cat-action-btn" title="编辑大类" @click="openEditCategoryModal(cat)">
                  <template #icon><icon-edit /></template>
                </a-button>
                <a-popconfirm
                  content="确定要删除此工段大类吗？"
                  type="warning"
                  @ok="handleDeleteCategory(cat.id)"
                >
                  <a-button type="text" status="danger" size="mini" class="cat-action-btn" title="删除大类">
                    <template #icon><icon-delete /></template>
                  </a-button>
                </a-popconfirm>
              </div>
            </div>
          </div>
        </div>

        <div class="category-sidebar-footer">
          <a-button
            type="outline"
            size="small"
            long
            :loading="resetLoading"
            class="preset-btn"
            @click="handleResetPresets"
          >
            <template #icon><icon-sync /></template>重置恢复行业预设
          </a-button>
          <div class="preset-tip">包含裁剪/缝制/整烫/包装 16 项标杆标准</div>
        </div>
      </div>

      <!-- 右侧: 质检项主体表格（表头固定、表体纵向滚动、底部分页固定，风格对齐基础资料） -->
      <div class="qc-main-content">
        <div class="table-wrap">
          <a-table
            :data="itemList"
            :loading="loading"
            :pagination="false"
            row-key="id"
            size="small"
            :bordered="{ cell: true, wrapper: true }"
            :scroll="{ x: 1360, y: '100%' }"
            class="data-table"
          >
            <template #columns>
              <a-table-column title="排序" data-index="sortNo" :width="65" align="center">
                <template #cell="{ record }">
                  <span class="mono text-muted">{{ record.sortNo }}</span>
                </template>
              </a-table-column>

              <a-table-column title="项编码" data-index="itemCode" :width="140">
                <template #cell="{ record }">
                  <span class="code-mono">{{ record.itemCode }}</span>
                </template>
              </a-table-column>

              <a-table-column title="质检项名称" data-index="itemName" :width="180">
                <template #cell="{ record }">
                  <span class="font-medium text-main">{{ record.itemName }}</span>
                </template>
              </a-table-column>

              <a-table-column title="所属工段" data-index="category" :width="110" align="center">
                <template #cell="{ record }">
                  <span class="stage-dot-cell">
                    <span class="stage-dot" :style="{ backgroundColor: resolveCategoryDotColor(record.category) }"></span>
                    <span class="stage-label">{{ resolveCategoryName(record.category) }}</span>
                  </span>
                </template>
              </a-table-column>

              <a-table-column title="检验方式" data-index="checkMethod" :width="110" align="center">
                <template #cell="{ record }">
                  <span class="method-tag">
                    {{ resolveMethodLabel(record.checkMethod) }}
                  </span>
                </template>
              </a-table-column>

              <a-table-column title="检验标准与判定要求" data-index="standardDesc" :min-width="320">
                <template #cell="{ record }">
                  <span class="standard-desc" :title="record.standardDesc">{{ record.standardDesc || '-' }}</span>
                </template>
              </a-table-column>

              <a-table-column title="缺陷等级" :width="110" align="center">
                <template #cell="{ record }">
                  <span class="grade-badge" :class="gradeClassOf(record.defectGrade)">
                    {{ resolveGradeName(record.defectGrade) }}
                  </span>
                </template>
              </a-table-column>

              <a-table-column title="启用" :width="75" align="center">
                <template #cell="{ record }">
                  <a-switch
                    :model-value="record.status === 1"
                    size="small"
                    @change="(val) => handleToggleStatus(record, val)"
                  />
                </template>
              </a-table-column>

              <a-table-column title="操作" :width="150" align="center" fixed="right">
                <template #cell="{ record }">
                  <div class="table-actions">
                    <a-button type="text" size="small" class="table-act-btn" @click="openEditModal(record)">
                      <template #icon><icon-edit /></template>编辑
                    </a-button>
                    <a-popconfirm
                      content="确认删除该质检项吗？已在质检方案中引用的项请谨慎操作！"
                      type="warning"
                      @ok="handleDelete(record.id)"
                    >
                      <a-button type="text" status="danger" size="small" class="table-act-btn">
                        <template #icon><icon-delete /></template>删除
                      </a-button>
                    </a-popconfirm>
                  </div>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>

      </div>
    </div>

    <!-- 新增 / 编辑质检项弹窗 -->
    <a-modal
      v-model:visible="formModalVisible"
      :title="modalMode === 'add' ? '新增质检项' : '编辑质检项'"
      :width="620"
      :ok-loading="submitLoading"
      unmount-on-close
      @ok="handleFormSubmit"
      @cancel="formModalVisible = false"
    >
      <a-form :model="formData" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="所属工段" required>
              <a-select v-model="formData.category" placeholder="请选择所属工段大类">
                <a-option
                  v-for="c in processCategories"
                  :key="c.id"
                  :value="c.categoryCode"
                >
                  {{ c.categoryName }} ({{ c.categoryCode }})
                </a-option>
              </a-select>
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="质检项编码" tooltip="系统按所属工段与CAS版本号自动颁发单租户唯一流水编码，禁止手动篡改">
              <a-input v-model="formData.itemCode" placeholder="系统自动颁发..." class="mono" :disabled="true">
                <template #suffix>
                  <a-tooltip v-if="!editingId" content="重新生成下一个唯一流水号">
                    <a-button size="mini" type="text" @click="refreshNextItemCode">
                      <template #icon><icon-refresh /></template>
                    </a-button>
                  </a-tooltip>
                </template>
              </a-input>
              <div style="font-size: 11px; color: var(--color-text-4); margin-top: 3px;">
                系统按工段规则自动颁发单租户唯一编码
              </div>
            </a-form-item>
          </a-col>
        </a-row>

        <a-form-item label="质检项名称" required>
          <a-input v-model="formData.itemName" placeholder="如 裁片刀口与层差、跳针断线、左右对称等" />
        </a-form-item>

        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="检验方式" required>
              <a-select v-model="formData.checkMethod">
                <a-option value="VISUAL">{{ enumLabel('method', 'VISUAL') }}</a-option>
                <a-option value="RULER">{{ enumLabel('method', 'RULER') }}</a-option>
                <a-option value="INSTRUMENT">{{ enumLabel('method', 'INSTRUMENT') }}</a-option>
                <a-option value="HAND">{{ enumLabel('method', 'HAND') }}</a-option>
              </a-select>
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="缺陷等级" required>
              <a-select v-model="formData.defectGrade">
                <a-option value="CRITICAL">🔴 致命缺陷 (一票否决/断针破损)</a-option>
                <a-option value="MAJOR">🟠 严重缺陷 (跳针/不对称/开线)</a-option>
                <a-option value="MINOR">🔵 轻微缺陷 (微小线头/浮线)</a-option>
              </a-select>
            </a-form-item>
          </a-col>
        </a-row>

        <a-form-item label="检验标准与合格判定要求" required>
          <a-textarea
            v-model="formData.standardDesc"
            placeholder="详细描述合格要求与公差限制，例如：层差不超过2mm，对位刀口吻合；线迹平服紧密，3cm内12-14针..."
            :auto-size="{ minRows: 2, maxRows: 4 }"
          />
        </a-form-item>

        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="排序号">
              <a-input-number v-model="formData.sortNo" :min="1" :max="9999" placeholder="10" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="启用状态">
              <a-radio-group v-model="formData.status" type="button" size="small">
                <a-radio :value="1">启用</a-radio>
                <a-radio :value="0">停用</a-radio>
              </a-radio-group>
            </a-form-item>
          </a-col>
        </a-row>

        <a-form-item label="备注说明">
          <a-input v-model="formData.remark" placeholder="补充使用场景或特殊工艺注意事项" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 新增 / 编辑工段大类弹窗 -->
    <a-modal
      v-model:visible="categoryModalVisible"
      :title="categoryForm.id ? '编辑工段大类' : '新增工段大类'"
      :ok-loading="categorySubmitting"
      :width="460"
      unmount-on-close
      @ok="handleSaveCategory"
      @cancel="categoryModalVisible = false"
    >
      <a-form :model="categoryForm" layout="vertical">
        <a-form-item label="大类名称" required>
          <a-input v-model="categoryForm.categoryName" placeholder="如 裁剪、缝制、整烫、包装、特检" />
        </a-form-item>
        <a-form-item label="大类编码" required tooltip="建议使用简短英文字母，如 CUT, SEW, IRON, PACK">
          <a-input v-model="categoryForm.categoryCode" placeholder="如 CUT, SEW, IRON, PACK, SAFETY" class="mono" />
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
        <a-form-item label="排序号">
          <a-input-number v-model="categoryForm.sortNo" :min="1" :max="9999" placeholder="10" />
        </a-form-item>
        <a-form-item label="备注说明">
          <a-input v-model="categoryForm.remark" placeholder="如 产线缝制检验主要工段" />
        </a-form-item>
      </a-form>
    </a-modal>

    <template #footer>
      <a-pagination
        :total="totalCount"
        :current="pagination.page"
        :page-size="pagination.pageSize"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="onPageChange"
        @page-size-change="onPageSizeChange"
      />
    </template>
  </PageLayout>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  IconApps,
  IconPlus,
  IconRefresh,
  IconEdit,
  IconDelete,
  IconSearch,
  IconSync,
  IconScissor,
  IconSkin,
  IconFire,
  IconArchive,
  IconSafe,
  IconCheckCircle,
  IconTool,
  IconTag,
  IconExperiment
} from '@arco-design/web-vue/es/icon'
import {
  fetchQcItems,
  createQcItem,
  updateQcItem,
  toggleQcItemStatus,
  deleteQcItem,
  resetQcItemPresets,
  fetchNextCode
} from '@/api/qc'
import {
  fetchProcessCategories,
  saveProcessCategory,
  deleteProcessCategory
} from '@/api/bom'
import { enumLabel, stageLabel as enumStageLabel } from '@/utils/enums'

// 工段大类动态列表（与工艺大类打通）
const processCategories = ref([])
const selectedCategoryCode = ref(null)

// 质检项列表与分页
const itemList = ref([])
const loading = ref(false)
const totalCount = ref(0)
const resetLoading = ref(false)

const pagination = reactive({
  page: 1,
  pageSize: 15
})

// 搜索栏状态
const searchGrade = ref(undefined)
const searchStatus = ref(undefined)
const searchKeyword = ref('')

// 新增/编辑质检项表单
const formModalVisible = ref(false)
const modalMode = ref('add')
const editingId = ref(null)
const submitLoading = ref(false)
const formData = reactive({
  category: 'CUT',
  itemCode: '',
  itemName: '',
  checkMethod: 'VISUAL',
  standardDesc: '',
  defectGrade: 'MAJOR',
  sortNo: 10,
  status: 1,
  remark: ''
})

// 工段大类表单
const categoryModalVisible = ref(false)
const categorySubmitting = ref(false)
const categoryForm = reactive({
  id: null,
  categoryName: '',
  categoryCode: '',
  icon: 'skin',
  sortNo: 10,
  remark: ''
})

// 加载工艺大类列表
async function loadCategories() {
  try {
    const res = await fetchProcessCategories()
    processCategories.value = res?.data || res || []
  } catch (err) {
    Message.error('加载工段大类失败: ' + (err.message || '网络异常'))
  }
}

// 统计各工段下的质检项数量
function getCategoryCount(code) {
  if (!code) return 0
  const normalized = code.toUpperCase()
  return itemList.value.filter(item => {
    const cat = (item.category || '').toUpperCase()
    return cat === normalized || cat.startsWith(normalized) || normalized.startsWith(cat)
  }).length
}

// 工段分类图标与背景映射
function resolveCategoryBg(name) {
  if (!name) return '#f2f3f5'
  if (name.includes('裁')) return '#fff7e6'
  if (name.includes('缝')) return '#e8ffea'
  if (name.includes('烫')) return '#fff0f6'
  if (name.includes('包')) return '#e8f3ff'
  if (name.includes('特') || name.includes('检') || name.includes('安')) return '#fff1f0'
  return '#f2f3f5'
}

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
  const iconKey = typeof cat === 'object' ? cat?.icon : null
  if (iconKey) {
    const match = AVAILABLE_CATEGORY_ICONS.find(i => i.key === iconKey)
    if (match) return match.component
  }
  const name = (typeof cat === 'object' ? cat?.categoryName : cat) || ''
  if (name.includes('裁') || name.includes('剪')) return IconScissor
  if (name.includes('缝') || name.includes('车') || name.includes('拼')) return IconSkin
  if (name.includes('烫') || name.includes('定型')) return IconFire
  if (name.includes('包') || name.includes('箱')) return IconArchive
  if (name.includes('特') || name.includes('检') || name.includes('安')) return IconCheckCircle
  return IconTool
}

function resolveCategoryDotColor(catCode) {
  if (!catCode) return '#64748b'
  const c = catCode.toUpperCase()
  if (c.includes('CUT')) return '#ca8a04'
  if (c.includes('SEW')) return '#16a34a'
  if (c.includes('IRON')) return '#9333ea'
  if (c.includes('PACK')) return '#2563eb'
  if (c.includes('SAFE')) return '#dc2626'
  return '#64748b'
}

function resolveCategoryTagColor(catCode) {
  if (!catCode) return 'gray'
  const c = catCode.toUpperCase()
  if (c.includes('CUT')) return 'gold'
  if (c.includes('SEW')) return 'green'
  if (c.includes('IRON')) return 'magenta'
  if (c.includes('PACK')) return 'arcoblue'
  if (c.includes('SAFE')) return 'red'
  return 'cyan'
}

function resolveCategoryName(catCode) {
  if (!catCode) return '-'
  const match = processCategories.value.find(
    c => c.categoryCode?.toUpperCase() === catCode.toUpperCase() ||
         catCode.toUpperCase().startsWith(c.categoryCode?.toUpperCase())
  )
  if (match) return match.categoryName
  return enumStageLabel(catCode)
}

function resolveMethodLabel(method) {
  return enumLabel('method', method)
}

function resolveGradeName(grade) {
  return enumLabel('grade', grade)
}

function gradeClassOf(grade) {
  switch (grade) {
    case 'CRITICAL': return 'grade-critical'
    case 'MAJOR': return 'grade-major'
    case 'MINOR': return 'grade-minor'
    default: return ''
  }
}

// 获取质检项列表
async function fetchList() {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.pageSize,
      keyword: searchKeyword.value?.trim() || undefined,
      category: selectedCategoryCode.value || undefined,
      defectGrade: searchGrade.value || undefined,
      status: searchStatus.value !== undefined ? searchStatus.value : undefined
    }
    const res = await fetchQcItems(params)
    const data = res?.data || res
    itemList.value = data?.records || data?.list || (Array.isArray(data) ? data : [])
    totalCount.value = data?.total || itemList.value.length
  } catch (err) {
    Message.error('加载质检项失败: ' + (err.message || '网络异常'))
  } finally {
    loading.value = false
  }
}

function selectCategory(code) {
  selectedCategoryCode.value = code
  pagination.page = 1
  fetchList()
}

function handleFilterChange() {
  pagination.page = 1
  fetchList()
}

function handleSearch() {
  pagination.page = 1
  fetchList()
}

function handleReset() {
  searchGrade.value = undefined
  searchStatus.value = undefined
  searchKeyword.value = ''
  pagination.page = 1
  fetchList()
}

function onPageChange(page) {
  pagination.page = page
  fetchList()
}

function onPageSizeChange(newSize) {
  pagination.pageSize = newSize
  pagination.page = 1
  fetchList()
}

// 质检项 Switch 切换
async function handleToggleStatus(record, val) {
  const newStatus = val ? 1 : 0
  try {
    await toggleQcItemStatus(record.id, newStatus)
    record.status = newStatus
    Message.success(newStatus === 1 ? '已启用该质检项' : '已停用该质检项')
  } catch (err) {
    Message.error('状态修改失败: ' + (err.message || '网络异常'))
  }
}

// 质检项删除
async function handleDelete(id) {
  try {
    await deleteQcItem(id)
    Message.success('质检项删除成功')
    fetchList()
  } catch (err) {
    Message.error('删除失败: ' + (err.message || '网络异常'))
  }
}

// 恢复行业预设
async function handleResetPresets() {
  resetLoading.value = true
  try {
    await resetQcItemPresets()
    Message.success('已成功恢复制衣行业 16 项标杆标准质检项！')
    await fetchList()
  } catch (err) {
    Message.error('恢复预设失败: ' + (err.message || '网络异常'))
  } finally {
    resetLoading.value = false
  }
}

// 打开新增质检项弹窗
async function openAddModal() {
  modalMode.value = 'add'
  editingId.value = null
  const defaultCat = selectedCategoryCode.value || (processCategories.value[0]?.categoryCode || 'CUT')
  Object.assign(formData, {
    category: defaultCat,
    itemCode: '',
    itemName: '',
    checkMethod: 'VISUAL',
    standardDesc: '',
    defectGrade: 'MAJOR',
    sortNo: (itemList.value.length + 1) * 10,
    status: 1,
    remark: ''
  })
  formModalVisible.value = true
  await refreshNextItemCode()
}

// 通过 CAS 发号服务获取下一个单租户唯一流水编码
async function refreshNextItemCode() {
  if (editingId.value) return
  const cat = (formData.category || 'CUT').toUpperCase()
  const prefix = `${cat}_QC`
  try {
    const res = await fetchNextCode('QC_ITEM', prefix, 3)
    formData.itemCode = res?.data || res || ''
  } catch (_) {
    formData.itemCode = `${prefix}_${Date.now().toString().slice(-4)}`
  }
}

// 监听工段切换自动刷新编码
watch(() => formData.category, (newCat) => {
  if (!editingId.value && formModalVisible.value && newCat) {
    refreshNextItemCode()
  }
})

// 打开编辑质检项弹窗
function openEditModal(record) {
  modalMode.value = 'edit'
  editingId.value = record.id
  Object.assign(formData, {
    category: record.category || 'CUT',
    itemCode: record.itemCode || '',
    itemName: record.itemName || '',
    checkMethod: record.checkMethod || 'VISUAL',
    standardDesc: record.standardDesc || '',
    defectGrade: record.defectGrade || 'MAJOR',
    sortNo: record.sortNo ?? 10,
    status: record.status ?? 1,
    remark: record.remark || ''
  })
  formModalVisible.value = true
}

// 提交质检项保存
async function handleFormSubmit() {
  if (!formData.itemName?.trim()) {
    Message.warning('请输入质检项名称')
    return false
  }
  if (!formData.standardDesc?.trim()) {
    Message.warning('请输入检验标准与合格判定要求')
    return false
  }

  // 若未填写编码则自动按工段前缀生成
  if (!formData.itemCode?.trim()) {
    const prefix = (formData.category || 'QC').toUpperCase()
    formData.itemCode = `${prefix}_${Date.now().toString().slice(-4)}`
  }

  submitLoading.value = true
  try {
    if (modalMode.value === 'add') {
      await createQcItem(formData)
      Message.success('质检项新增成功')
    } else {
      await updateQcItem(editingId.value, formData)
      Message.success('质检项更新成功')
    }
    formModalVisible.value = false
    fetchList()
    return true
  } catch (err) {
    Message.error('保存失败: ' + (err.message || '网络异常'))
    return false
  } finally {
    submitLoading.value = false
  }
}

// 工段大类维护
function openAddCategoryModal() {
  Object.assign(categoryForm, {
    id: null,
    categoryName: '',
    categoryCode: '',
    icon: 'skin',
    sortNo: (processCategories.value.length + 1) * 10,
    remark: ''
  })
  categoryModalVisible.value = true
}

function openEditCategoryModal(cat) {
  Object.assign(categoryForm, {
    id: cat.id,
    categoryName: cat.categoryName || '',
    categoryCode: cat.categoryCode || '',
    icon: cat.icon || 'skin',
    sortNo: cat.sortNo ?? 10,
    remark: cat.remark || ''
  })
  categoryModalVisible.value = true
}

async function handleSaveCategory() {
  if (!categoryForm.categoryName?.trim()) {
    Message.warning('请输入大类名称')
    return false
  }
  if (!categoryForm.categoryCode?.trim()) {
    Message.warning('请输入大类编码')
    return false
  }
  categorySubmitting.value = true
  try {
    await saveProcessCategory({
      id: categoryForm.id,
      categoryName: categoryForm.categoryName.trim(),
      categoryCode: categoryForm.categoryCode.trim().toUpperCase(),
      icon: categoryForm.icon,
      sortNo: categoryForm.sortNo || 10,
      remark: categoryForm.remark?.trim()
    })
    Message.success(categoryForm.id ? '工段大类修改成功' : '工段大类新增成功')
    categoryModalVisible.value = false
    await loadCategories()
    return true
  } catch (err) {
    Message.error('工段大类保存失败: ' + (err.message || '网络异常'))
    return false
  } finally {
    categorySubmitting.value = false
  }
}

async function handleDeleteCategory(id) {
  try {
    await deleteProcessCategory(id)
    Message.success('工段大类删除成功')
    await loadCategories()
  } catch (err) {
    Message.error('删除工段大类失败: ' + (err.message || '网络异常'))
  }
}

onMounted(async () => {
  await loadCategories()
  await fetchList()
})
</script>

<style scoped>
/* 顶部标准工具栏（系统级一致性样式） */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 10px 14px;
  margin-bottom: 12px;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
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

.list-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1, #1d2129);
  white-space: nowrap;
}

.list-count {
  font-size: 12px;
  color: var(--color-text-3, #86909c);
  white-space: nowrap;
}

/* 一体化融合搜索栏 */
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
  flex-shrink: 0;
}

.search-composite :deep(.composite-select .arco-select-view) {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  padding: 0 2px 0 10px !important;
  font-size: 13px !important;
  height: 30px !important;
  line-height: 30px !important;
}

.search-composite :deep(.composite-select .arco-select-view-value) {
  font-size: 13px !important;
  color: var(--color-text-2, #4e5969) !important;
  font-weight: 400 !important;
  overflow: visible !important;
  white-space: nowrap !important;
  text-overflow: clip !important;
}

.search-composite :deep(.composite-select .arco-select-view-suffix) {
  color: var(--color-text-4, #86909c) !important;
  font-size: 12px !important;
  padding-right: 4px !important;
}

/* 融入背景的轻质感操作按钮 */
.btn-action-blend {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--color-text-2, #4e5969);
  background: var(--color-fill-2, #f2f3f5);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.15s ease;
  white-space: nowrap;
  font-weight: 500;
}

.btn-action-blend:hover {
  background: var(--color-fill-3, #e5e6eb);
  color: var(--color-text-1, #1d2129);
  border-color: var(--color-border-3, #c9cdd4);
}

.btn-action-blend.btn-create {
  color: rgb(var(--primary-6));
  background: rgba(var(--primary-6), 0.08);
  border: 1px solid rgba(var(--primary-6), 0.24);
  font-weight: 600;
}

.btn-action-blend.btn-create:hover {
  background: rgba(var(--primary-6), 0.16);
  border-color: rgba(var(--primary-6), 0.45);
  color: rgb(var(--primary-7));
  transform: translateY(-1px);
  box-shadow: 0 2px 6px rgba(var(--primary-6), 0.15);
}

.btn-action-blend .action-ico {
  font-size: 14px;
}

.composite-divider {
  width: 1px;
  height: 16px;
  background: var(--color-border-2, #e5e6eb);
  flex: 0 0 1px;
  margin: 0 4px;
}

.search-composite .search-ico {
  color: var(--color-text-4, #86909c);
  font-size: 14px;
  flex: 0 0 14px;
  margin: 0 6px 0 8px;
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
  color: var(--color-text-1, #1d2129);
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
  color: var(--color-text-3, #86909c);
  background: var(--color-fill-2, #f2f3f5);
  border: none;
  border-radius: 50%;
  cursor: pointer;
  padding: 0;
  margin-left: 6px;
  flex: 0 0 16px;
}

.search-composite .search-clear:hover {
  background: var(--color-fill-3, #e5e6eb);
  color: var(--color-text-1, #1d2129);
}

/* 主体左右布局：充满容器无外层滚动条 */
.qc-item-page {
  display: flex;
  gap: 16px;
  height: 100%;
  min-height: 0;
  overflow: hidden;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 10px;
  padding: 16px;
  box-sizing: border-box;
}

/* 左侧工段大类面板 */
.category-sidebar {
  width: 250px;
  flex: 0 0 250px;
  display: flex;
  flex-direction: column;
  background: var(--color-fill-1, #f7f8fa);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  overflow: hidden;
}

.category-sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border-bottom: 1px solid var(--color-border-2, #e5e6eb);
  background: var(--color-bg-2, #ffffff);
}

.category-sidebar-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-1, #1d2129);
  display: flex;
  align-items: center;
}

.category-list-box {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.category-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  margin-bottom: 4px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.15s ease;
  user-select: none;
}

.category-item:hover {
  background: var(--color-fill-2, #f2f3f5);
}

.category-item.active {
  background: rgba(var(--primary-6), 0.1);
  color: rgb(var(--primary-6));
}

.cat-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  flex: 1;
}

.cat-icon-badge {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.cat-icon-badge.all-cat {
  background: #f2f3f5;
  color: #4e5969;
}

.cat-text-group {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.cat-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-1, #1d2129);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.category-item.active .cat-name {
  color: rgb(var(--primary-6));
  font-weight: 600;
}

.cat-code {
  font-size: 11px;
  color: var(--color-text-4, #86909c);
}

.cat-right {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.cat-count {
  font-size: 12px;
  padding: 1px 6px;
  border-radius: 10px;
  background: var(--color-fill-3, #e5e6eb);
  color: var(--color-text-2, #4e5969);
  font-family: monospace;
}

.category-item.active .cat-count {
  background: rgb(var(--primary-6));
  color: #ffffff;
}

.cat-actions {
  display: none;
  align-items: center;
  gap: 2px;
}

.category-item:hover .cat-actions {
  display: flex;
}

.category-item:hover .cat-count {
  display: none;
}

.cat-action-btn {
  padding: 0 4px !important;
  height: 20px !important;
  line-height: 20px !important;
}

.category-sidebar-footer {
  padding: 10px 12px;
  border-top: 1px solid var(--color-border-2, #e5e6eb);
  background: var(--color-bg-2, #ffffff);
}

.preset-btn {
  font-size: 12px;
  border-radius: 6px;
}

.preset-tip {
  margin-top: 6px;
  font-size: 11px;
  color: var(--color-text-4, #86909c);
  text-align: center;
}

/* 右侧表格区：弹性拉伸，表头固定、表体滚动 */
.qc-main-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.table-wrap :deep(.arco-table) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.table-wrap :deep(.arco-table-container) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--color-border-2, #e5e6eb) !important;
  border-radius: 8px;
  background: var(--color-bg-2, #ffffff);
  box-sizing: border-box;
}

.table-wrap :deep(.arco-table-content) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.table-wrap :deep(.arco-table-body) {
  flex: 1;
  min-height: 0;
  overflow-y: auto !important;
}

/* 表头背景统一继承系统主题色 */
.table-wrap :deep(.arco-table-th) {
  background-color: var(--bg-subtle) !important;
  color: var(--text-muted);
  font-weight: 600;
}

.table-wrap :deep(.arco-table-th.arco-table-col-fixed-right) {
  background-color: var(--bg-subtle) !important;
}

.table-wrap :deep(.arco-table-td.arco-table-col-fixed-right) {
  background-color: var(--color-bg-2, #ffffff) !important;
  box-shadow: -6px 0 10px -8px rgba(15, 23, 42, 0.25);
}



.table-actions {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  white-space: nowrap;
}

.table-actions .table-act-btn {
  padding: 0 4px !important;
  font-size: 12px;
  height: 24px !important;
  line-height: 24px !important;
}

.mono {
  font-family: monospace;
}
.code-mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  color: #374151;
}
.stage-dot-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.stage-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.stage-label {
  font-size: 12.5px;
  color: #1f2937;
  font-weight: 500;
}
.grade-badge {
  font-size: 12.5px;
  font-weight: 500;
}
.grade-critical {
  color: #dc2626;
  font-weight: 700;
}
.grade-major {
  color: #ea580c;
  font-weight: 600;
}
.grade-minor {
  color: #6b7280;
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
</style>
