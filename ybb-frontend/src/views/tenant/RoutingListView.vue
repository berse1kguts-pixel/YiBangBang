<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="list-title">工艺路线</h3>
          <span class="list-count">{{ currentTotal }} {{ viewMode === 'card' ? '款' : '项' }}</span>

          <div class="search-composite">
            <a-select
              v-model="filterStatus"
              class="composite-select"
              placeholder="全部状态"
              allow-clear
              :bordered="false"
              style="width: 126px; flex: 0 0 126px;"
            >
              <a-option value="ALL">全部状态</a-option>
              <a-option value="ACTIVE">已启用路线</a-option>
              <a-option value="DRAFT">待排布 (未配置)</a-option>
              <a-option value="DISABLED">已停用</a-option>
            </a-select>
            <div class="composite-divider"></div>
            <icon-search class="search-ico" />
            <input
              v-model="keyword"
              class="composite-input"
              :placeholder="viewMode === 'card' ? '搜索商品编码 / 商品名称 / 路线名称...' : '搜索路线名称 / 路线编码 / 商品编码...'"
            />
            <button
              v-if="keyword"
              class="search-clear"
              type="button"
              @click="keyword = ''"
            >×</button>
          </div>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button @click="handleReset">重置</a-button>
        </div>

        <div class="toolbar-right">
          <a-button type="primary" @click="openCreateModal">
            <template #icon><icon-plus /></template>新建工艺路线
          </a-button>
        </div>
      </div>
    </template>

    <!-- 主体容器 -->
    <div class="list-card">
      <div class="list-head">
        <div class="list-head-left">
          <div class="list-title">{{ viewMode === 'card' ? '商品列表' : '路线列表' }}</div>
          <div class="list-sub">
            共 {{ garmentProducts.length }} 款成衣
            <span class="stat-badge stat-active">已排布 {{ activeCount }} 款</span>
            <span v-if="draftCount > 0" class="stat-badge stat-draft">待排布 {{ draftCount }} 款</span>
            <span v-if="keyword || (filterStatus && filterStatus !== 'ALL')">
              · 已筛选 {{ currentTotal }} {{ viewMode === 'card' ? '款' : '项' }}
            </span>
          </div>
        </div>
        <div class="segmented-switch" role="tablist" aria-label="视图切换">
          <div
            class="segmented-thumb"
            :style="{ transform: viewMode === 'table' ? 'translateX(100%)' : 'translateX(0)' }"
          ></div>
          <button
            type="button"
            role="tab"
            :aria-selected="viewMode === 'card'"
            class="segmented-item"
            :class="{ 'is-active': viewMode === 'card' }"
            @click="viewMode = 'card'"
          >
            <icon-apps class="seg-ico" />
            <span>卡片</span>
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="viewMode === 'table'"
            class="segmented-item"
            :class="{ 'is-active': viewMode === 'table' }"
            @click="viewMode = 'table'"
          >
            <icon-list class="seg-ico" />
            <span>列表</span>
          </button>
        </div>
      </div>

      <!-- 风格一：产品主导卡片视图 -->
      <template v-if="viewMode === 'card'">
        <div v-if="loading" class="loading-wrap">
          <a-spin :size="32" tip="加载中..." />
        </div>

        <div v-else-if="filteredProducts.length === 0" class="empty-wrap">
          <a-empty description="暂无匹配的成衣款式" />
        </div>

        <div v-else class="product-grid">
          <article
            v-for="p in pagedProducts"
            :key="p.number"
            class="product-card"
          >
            <div class="card-main">
              <!-- 缩略图 -->
              <div class="card-thumb" @click="onCardClick(p)">
                <img
                  v-if="p.imageUrl"
                  :src="p.imageUrl"
                  :alt="p.name"
                  class="card-image"
                  @error="onImgError"
                />
                <icon-skin v-else class="card-thumb-empty" />
              </div>

              <!-- 信息 -->
              <div class="card-info">
                <div class="card-head">
                  <span class="card-code mono" :title="p.number">{{ p.number }}</span>
                  <span
                    class="card-state"
                    :class="hasActiveRouting(p.number) ? 'state-ready' : 'state-draft'"
                  >
                    {{ hasActiveRouting(p.number) ? '已配置' : '待配置' }}
                  </span>
                </div>

                <div class="card-name" :title="p.name">{{ p.name || '-' }}</div>

                <div v-if="getProductRoutings(p.number).length > 0" class="card-routings">
                  <div
                    v-for="r in getProductRoutings(p.number)"
                    :key="r.id"
                    class="routing-row"
                  >
                    <span class="routing-name" :title="r.routingName">{{ r.routingName }}</span>
                    <span class="routing-meta">
                      <span>{{ formatVersion(r.version, 'v1.0') }}</span>
                      <span v-if="r.totalStdHour != null">{{ r.totalStdHour }} 秒</span>
                      <span
                        v-if="canViewPrice && r.totalPiecePrice != null"
                        class="routing-price"
                      >¥{{ Number(r.totalPiecePrice).toFixed(2) }}</span>
                    </span>
                  </div>
                </div>
                <div v-else class="card-no-routing">尚未配置工艺路线</div>
              </div>
            </div>

            <!-- 操作 -->
            <div class="card-foot">
              <a-button
                v-if="getProductRoutings(p.number).length > 0"
                type="text"
                size="small"
                class="card-cta"
                @click="goStudioByProduct(p.number)"
              >
                <template #icon><icon-edit /></template>
                <span>进入编排工作室</span>
                <icon-right class="cta-arrow" />
              </a-button>
              <a-button
                v-else
                type="text"
                size="small"
                class="card-cta"
                :loading="configuringId === p.number"
                @click="handleQuickCreate(p)"
              >
                <template #icon><icon-plus /></template>
                <span>创建工艺路线</span>
                <icon-right class="cta-arrow" />
              </a-button>
            </div>
          </article>
        </div>
      </template>

      <!-- 风格二：原有列表视图 -->
      <div v-else ref="tableWrapRef" class="table-wrap">
        <a-table
          :data="pagedRows"
          :loading="loading"
          :pagination="false"
          row-key="id"
          :scroll="{ x: 1100, y: tableBodyHeight }"
          class="data-table routing-table"
        >
          <template #columns>
            <a-table-column title="路线编码" data-index="routingCode" :width="140">
              <template #cell="{ record }">
                <span class="mono bold" :class="{ 'text-muted': record.isDraft }">{{ record.routingCode || '-' }}</span>
              </template>
            </a-table-column>

            <a-table-column title="路线名称" data-index="routingName" :min-width="220" ellipsis>
              <template #cell="{ record }">
                <span class="route-name" :class="{ 'text-draft': record.isDraft }">{{ record.routingName }}</span>
              </template>
            </a-table-column>

            <a-table-column title="适用商品 / 编码" :min-width="220">
              <template #cell="{ record }">
                <div class="product-rel-cell">
                  <div class="product-top">
                    <span class="mono bold prod-no">{{ record.productNumber || '-' }}</span>
                    <a-tag size="mini" color="arcoblue" class="prod-tag">
                      <template #icon><icon-skin /></template>成衣
                    </a-tag>
                  </div>
                  <div class="product-sub text-muted ellipsis" :title="getProductName(record)">
                    {{ getProductName(record) }}
                  </div>
                </div>
              </template>
            </a-table-column>

            <a-table-column title="版本" data-index="version" :width="80" align="center">
              <template #cell="{ record }">
                <span class="mono">{{ formatVersion(record.version, 'v1.0') }}</span>
              </template>
            </a-table-column>

            <a-table-column title="标准工时" :width="110" align="right">
              <template #cell="{ record }">
                <span class="mono">{{ record.isDraft ? '-' : (record.totalStdHour != null ? record.totalStdHour + ' 秒' : '-') }}</span>
              </template>
            </a-table-column>

            <a-table-column v-if="canViewPrice" title="计件工价" :width="110" align="right">
              <template #cell="{ record }">
                <span class="mono money">{{ record.isDraft ? '-' : (record.totalPiecePrice != null ? '¥ ' + Number(record.totalPiecePrice).toFixed(2) : '-') }}</span>
              </template>
            </a-table-column>

            <a-table-column title="状态" data-index="status" :width="100" align="center">
              <template #cell="{ record }">
                <a-tag v-if="record.isDraft || record.status === 0" color="orange" size="small">未配置</a-tag>
                <a-tag v-else-if="record.status === 1" color="green" size="small">已启用</a-tag>
                <a-tag v-else color="gray" size="small">已停用</a-tag>
              </template>
            </a-table-column>

            <a-table-column title="最后修改" data-index="updatedTime" :width="170">
              <template #cell="{ record }">
                <span class="text-muted mono nowrap">{{ record.isDraft ? '待排布' : formatTime(record.updatedTime) }}</span>
              </template>
            </a-table-column>

            <a-table-column title="操作" :width="140" align="center" fixed="right">
              <template #cell="{ record }">
                <a-button
                  v-if="record.isDraft"
                  type="text"
                  status="success"
                  size="mini"
                  :loading="configuringId === record.id"
                  @click="handleConfigureDraft(record)"
                >
                  <template #icon><icon-settings /></template>配置路线
                </a-button>
                <a-button
                  v-else
                  type="text"
                  size="mini"
                  @click="goStudio(record)"
                >
                  <template #icon><icon-edit /></template>编辑
                </a-button>
              </template>
            </a-table-column>
          </template>

          <template #empty>
            <a-empty description="暂无工艺路线" />
          </template>
        </a-table>
      </div>
    </div>

    <template #footer>
      <a-pagination
        :total="currentTotal"
        :current="pagination.current"
        :page-size="pagination.pageSize"
        :page-size-options="viewMode === 'card' ? [12, 24, 48] : [10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="onPageChange"
        @page-size-change="onPageSizeChange"
      />
    </template>

    <!-- 新建工艺路线 Modal -->
    <a-modal
      v-model:visible="createModalVisible"
      title="新建工艺路线"
      :ok-loading="createModalLoading"
      @ok="handleConfirmCreate"
      @cancel="createModalVisible = false"
    >
      <a-form :model="createForm" layout="vertical">
        <a-form-item label="适用成衣款号 / 商品" required>
          <a-select
            v-model="createForm.productNumber"
            placeholder="选择成衣款号"
            allow-search
            @change="onProductSelectChange"
          >
            <a-option
              v-for="p in garmentProducts"
              :key="p.number"
              :value="p.number"
            >
              {{ p.number }} - {{ p.name }}
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="工艺路线名称" required>
          <a-input v-model="createForm.routingName" placeholder="如：短袖T恤标准缝制流水" />
        </a-form-item>
        <a-form-item label="版本号" required>
          <a-input v-model="createForm.version" placeholder="默认 V1.0" />
        </a-form-item>
      </a-form>
    </a-modal>
  </PageLayout>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import {
  IconSearch,
  IconRefresh,
  IconEdit,
  IconPlus,
  IconSettings,
  IconSkin,
  IconApps,
  IconList,
  IconRight
} from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import { fetchCandidateRoutings, fetchLocalBomPage, createStandardRoutingAndBind } from '@/api/bom'
import { fetchLocalProductPage } from '@/api/product'
import { authState, canViewPiecePrice } from '@/stores/auth'
import { formatVersion } from '@/utils/format'

const router = useRouter()
const canViewPrice = computed(() => canViewPiecePrice(authState.profile))

const VIEW_MODE_KEY = 'ybb_routing_view_mode'
const viewMode = ref(localStorage.getItem(VIEW_MODE_KEY) === 'table' ? 'table' : 'card')

const loading = ref(false)
const rows = ref([])
const keyword = ref('')
const filterStatus = ref('ALL')
const productNameMap = ref(new Map())
const garmentProducts = ref([])
const productRoutingMap = ref(new Map())

const activeCount = computed(() => {
  return rows.value.filter(r => !r.isDraft && Number(r.status ?? 1) === 1).length
})

const draftCount = computed(() => {
  return rows.value.filter(r => !!r.isDraft).length
})

function hasActiveRouting(productNumber) {
  const list = productRoutingMap.value.get(productNumber) || []
  return list.some(r => Number(r.status ?? 1) === 1)
}

function getProductRoutings(productNumber) {
  return productRoutingMap.value.get(productNumber) || []
}

function getProductName(r) {
  if (!r) return '-'
  if (r.productNumber && productNameMap.value.has(r.productNumber)) {
    return productNameMap.value.get(r.productNumber)
  }
  return r.productName || r.productNumber || '-'
}

// 卡片模式筛选（按款）
const filteredProducts = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  const status = filterStatus.value || 'ALL'
  return garmentProducts.value.filter(p => {
    const routings = getProductRoutings(p.number)
    let okStatus = true
    if (status === 'ACTIVE') {
      okStatus = hasActiveRouting(p.number)
    } else if (status === 'DRAFT') {
      okStatus = !hasActiveRouting(p.number)
    } else if (status === 'DISABLED') {
      okStatus = routings.length > 0 && !hasActiveRouting(p.number)
    }

    const okKw = !kw
      || String(p.number || '').toLowerCase().includes(kw)
      || String(p.name || '').toLowerCase().includes(kw)
      || routings.some(r =>
        String(r.routingName || '').toLowerCase().includes(kw)
        || String(r.routingCode || '').toLowerCase().includes(kw)
      )
    return okStatus && okKw
  })
})

// 列表模式筛选（按路线行）
const filteredRows = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  const status = filterStatus.value || 'ALL'
  return rows.value.filter((r) => {
    let okStatus = true
    if (status === 'ACTIVE') {
      okStatus = !r.isDraft && Number(r.status ?? 1) === 1
    } else if (status === 'DRAFT') {
      okStatus = !!r.isDraft
    } else if (status === 'DISABLED') {
      okStatus = !r.isDraft && Number(r.status) === 0
    }

    const prodName = getProductName(r)
    const okKw = !kw
      || String(r.routingName || '').toLowerCase().includes(kw)
      || String(r.routingCode || '').toLowerCase().includes(kw)
      || String(r.productNumber || '').toLowerCase().includes(kw)
      || String(prodName || '').toLowerCase().includes(kw)
    return okStatus && okKw
  })
})

const currentTotal = computed(() => {
  return viewMode.value === 'card' ? filteredProducts.value.length : filteredRows.value.length
})

// 分页
const pagination = reactive({
  current: 1,
  pageSize: viewMode.value === 'card' ? 12 : 10
})

function onPageChange(page) {
  pagination.current = page
}

function onPageSizeChange(pageSize) {
  pagination.pageSize = pageSize
  pagination.current = 1
}

const pagedProducts = computed(() => {
  const start = (pagination.current - 1) * pagination.pageSize
  return filteredProducts.value.slice(start, start + pagination.pageSize)
})

const pagedRows = computed(() => {
  const start = (pagination.current - 1) * pagination.pageSize
  return filteredRows.value.slice(start, start + pagination.pageSize)
})

watch([keyword, filterStatus], () => {
  pagination.current = 1
})

watch(viewMode, (mode) => {
  localStorage.setItem(VIEW_MODE_KEY, mode)
  pagination.current = 1
  if (mode === 'card' && pagination.pageSize === 10) {
    pagination.pageSize = 12
  } else if (mode === 'table' && pagination.pageSize === 12) {
    pagination.pageSize = 10
  }
  if (mode === 'table') {
    nextTick(() => measureTableHeight())
  }
})

function handleSearch() {
  pagination.current = 1
}

function handleReset() {
  keyword.value = ''
  filterStatus.value = 'ALL'
  pagination.current = 1
}

// ===================== 新建与跳转 =====================

const createModalVisible = ref(false)
const createModalLoading = ref(false)
const configuringId = ref(null)
const createForm = reactive({
  productNumber: '',
  productName: '',
  routingName: '',
  version: '1.0'
})

function openCreateModal() {
  createForm.productNumber = ''
  createForm.productName = ''
  createForm.routingName = ''
  createForm.version = '1.0'
  createModalVisible.value = true
}

function onProductSelectChange(val) {
  const p = garmentProducts.value.find(item => item.number === val)
  if (p) {
    createForm.productName = p.name
    createForm.routingName = p.name ? `${p.name} 标准缝制流水` : `${p.number} 标准工艺路线`
  }
}

async function handleConfirmCreate() {
  if (!createForm.productNumber) {
    Message.warning('请选择适用成衣款号')
    return
  }
  if (!createForm.routingName) {
    Message.warning('请输入工艺路线名称')
    return
  }
  createModalLoading.value = true
  try {
    const res = await createStandardRoutingAndBind({
      productNumber: createForm.productNumber,
      routingName: createForm.routingName,
      version: createForm.version || '1.0'
    })
    Message.success('工艺路线创建成功，正在进入编排工作室...')
    createModalVisible.value = false
    const newRouting = res?.data || res
    await loadRoutings()
    router.push({ path: '/app/master/routing/studio', query: { routingId: newRouting?.id } })
  } catch (e) {
    Message.error('创建工艺路线失败: ' + (e.message || '网络异常'))
  } finally {
    createModalLoading.value = false
  }
}

async function handleQuickCreate(p) {
  configuringId.value = p.number
  try {
    Message.loading({ content: '正在初始化工艺路线...', id: 'qkCreate' })
    const res = await createStandardRoutingAndBind({
      productNumber: p.number,
      routingName: p.name ? `${p.name} 标准缝制流水` : `${p.number} 标准工艺路线`,
      version: '1.0'
    })
    Message.success({ content: '初始化成功，正在进入编排工作室...', id: 'qkCreate' })
    const newRouting = res?.data || res
    await loadRoutings()
    router.push({ path: '/app/master/routing/studio', query: { routingId: newRouting?.id } })
  } catch (e) {
    Message.error({ content: '初始化失败: ' + (e.message || '网络异常'), id: 'qkCreate' })
  } finally {
    configuringId.value = null
  }
}

async function handleConfigureDraft(record) {
  configuringId.value = record.id
  try {
    Message.loading({ content: '正在为该商品初始化工艺路线...', id: 'cfgDraft' })
    const res = await createStandardRoutingAndBind({
      productNumber: record.productNumber,
      routingName: record.routingName || `${record.productNumber} 标准工艺路线`,
      version: record.version || '1.0'
    })
    Message.success({ content: '初始化成功，正在进入编排工作室...', id: 'cfgDraft' })
    const newRouting = res?.data || res
    await loadRoutings()
    router.push({ path: '/app/master/routing/studio', query: { routingId: newRouting?.id } })
  } catch (e) {
    Message.error({ content: '初始化失败: ' + (e.message || '网络异常'), id: 'cfgDraft' })
  } finally {
    configuringId.value = null
  }
}

function onCardClick(p) {
  const routings = getProductRoutings(p.number)
  const active = routings.find(r => Number(r.status ?? 1) === 1) || routings[0]
  if (active) {
    router.push({ path: '/app/master/routing/studio', query: { routingId: active.id } })
  }
}

function goStudioByProduct(productNumber) {
  const routings = getProductRoutings(productNumber)
  const active = routings.find(r => Number(r.status ?? 1) === 1) || routings[0]
  if (active) {
    router.push({ path: '/app/master/routing/studio', query: { routingId: active.id } })
  }
}

function goStudio(record) {
  router.push({ path: '/app/master/routing/studio', query: { routingId: record.id } })
}

function onImgError(e) {
  e.target.style.display = 'none'
  if (e.target.nextElementSibling) {
    e.target.nextElementSibling.style.display = 'flex'
  }
}

function formatTime(t) {
  if (!t) return '-'
  return String(t).replace('T', ' ').substring(0, 19)
}

// ===================== 数据加载 =====================

async function loadRoutings() {
  loading.value = true
  try {
    const [routingsRes, bomRes, prodRes] = await Promise.allSettled([
      fetchCandidateRoutings({}),
      fetchLocalBomPage({ page: 1, pageSize: 200 }),
      fetchLocalProductPage({ page: 1, pageSize: 200 })
    ])

    const pMap = new Map()

    if (bomRes.status === 'fulfilled') {
      const bData = bomRes.value?.data || bomRes.value || {}
      const bList = bData.records || bData.list || (Array.isArray(bData) ? bData : [])
      bList.forEach(b => {
        if (b.productNumber && b.productName && !pMap.has(b.productNumber)) {
          pMap.set(b.productNumber, b.productName)
        }
      })
    }

    let allProds = []
    if (prodRes.status === 'fulfilled') {
      const pData = prodRes.value?.data || prodRes.value || {}
      const pList = pData.records || pData.list || (Array.isArray(pData) ? pData : [])
      allProds = pList
      pList.forEach(p => {
        if (p.number && p.name) {
          pMap.set(p.number, p.name)
        }
      })
    }
    productNameMap.value = pMap

    // 严格筛选自制成衣款式（必须自制属性 isSelfRestraint===1，并排除面料ML、辅料FL、服务LS类物料）
    const garmentList = allProds.filter(p => {
      if (!p || !p.number) return false
      if (Number(p.isSelfRestraint) !== 1) return false
      const num = String(p.number).toUpperCase()
      if (num.startsWith('FL') || num.startsWith('ML') || num.startsWith('LS')) return false
      if (Number(p.checkType) === 3) return false
      return true
    })
    garmentProducts.value = garmentList

    let realRoutings = []
    if (routingsRes.status === 'fulfilled') {
      const res = routingsRes.value
      const list = res?.data || res || []
      realRoutings = Array.isArray(list) ? list : []
    }

    const validProdNumbers = new Set(garmentList.map(p => p.number))
    realRoutings = realRoutings.filter(r => r.productNumber && validProdNumbers.has(r.productNumber))

    // 构建产品 -> 路线列表映射（供卡片视图使用）
    const rMap = new Map()
    realRoutings.forEach(r => {
      if (!rMap.has(r.productNumber)) rMap.set(r.productNumber, [])
      rMap.get(r.productNumber).push(r)
    })
    productRoutingMap.value = rMap

    // 构建列表行（真实路线 + 未配置占位行，供列表视图使用）
    const activeProdNumbers = new Set(
      realRoutings
        .filter(r => Number(r.status ?? 1) === 1 && r.productNumber)
        .map(r => r.productNumber)
    )

    const draftRows = []
    garmentList.forEach(p => {
      if (p.number && !activeProdNumbers.has(p.number)) {
        draftRows.push({
          id: `draft_${p.number}`,
          isDraft: true,
          routingCode: '-',
          routingName: `${p.name || p.number} 标准缝制流水`,
          productNumber: p.number,
          productName: p.name || p.number,
          version: '1.0',
          totalStdHour: null,
          totalPiecePrice: null,
          status: 0,
          updatedTime: null
        })
      }
    })

    rows.value = [...realRoutings, ...draftRows]
  } catch (e) {
    Message.error('加载工艺路线失败: ' + (e.message || '网络异常'))
  } finally {
    loading.value = false
  }
}

// ===================== 表格高度自适应 =====================

const tableWrapRef = ref(null)
const tableBodyHeight = ref(400)
let tableResizeObserver = null

function measureTableHeight() {
  if (tableWrapRef.value) {
    tableBodyHeight.value = Math.max(120, tableWrapRef.value.clientHeight - 48)
  }
}

watch(tableWrapRef, (el) => {
  if (tableResizeObserver) {
    tableResizeObserver.disconnect()
    tableResizeObserver = null
  }
  if (el) {
    nextTick(() => {
      measureTableHeight()
      if (window.ResizeObserver) {
        tableResizeObserver = new ResizeObserver(() => measureTableHeight())
        tableResizeObserver.observe(el)
      }
    })
  }
})

onMounted(() => {
  loadRoutings()
})
</script>

<style scoped>
/* ============= Toolbar ============= */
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
.toolbar-left { display: flex; align-items: center; gap: 10px; flex: 1; min-width: 0; }
.toolbar-right { display: flex; align-items: center; gap: 8px; margin-left: auto; flex: none; }

.view-switch :deep(.arco-radio-button-content) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.list-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
  white-space: nowrap;
}
.list-count { font-size: 12px; color: var(--color-text-3); white-space: nowrap; }

/* ============= Search bar ============= */
.search-composite {
  display: inline-flex;
  align-items: center;
  height: 32px;
  width: 400px;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  box-sizing: border-box;
  padding: 0 8px 0 0;
  transition: all 0.2s ease;
  flex: none;
}
.search-composite:hover { border-color: var(--color-border-3, #c9cdd4); }
.search-composite:focus-within {
  border-color: rgb(var(--primary-6));
  box-shadow: 0 0 0 2px rgba(var(--primary-6), 0.12);
  background: var(--color-bg-2, #ffffff);
}
.search-composite :deep(.composite-select) { width: 112px !important; flex: 0 0 112px !important; }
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
}
.composite-divider {
  width: 1px; height: 14px;
  background: var(--color-border-2, #e5e6eb);
  flex: 0 0 1px; margin: 0 6px 0 2px;
}
.search-ico {
  color: var(--color-text-4, #86909c);
  font-size: 14px; flex: 0 0 14px;
  margin-right: 6px; pointer-events: none;
}
.composite-input {
  flex: 1 1 auto; min-width: 0; height: 100%;
  border: none !important; outline: none !important;
  background: transparent !important;
  font-size: 13px; color: var(--color-text-1); padding: 0;
}
.composite-input::placeholder { color: var(--color-text-4, #86909c); }
.search-clear {
  width: 16px; height: 16px; line-height: 14px; text-align: center;
  color: var(--color-text-3); background: var(--color-fill-2);
  border: none; border-radius: 50%; cursor: pointer;
  padding: 0; margin-left: 6px; flex: 0 0 16px;
}
.search-clear:hover { background: var(--color-fill-3); color: var(--color-text-1); }

/* ============= List card container ============= */
.list-card {
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 10px;
  padding: 14px 16px 16px;
  box-sizing: border-box;
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  flex: none;
}
.list-head-left {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex-wrap: wrap;
}
.list-head .list-title { font-size: 15px; font-weight: 600; }
.list-sub { font-size: 12px; color: var(--color-text-3); }

/* 滑动胶囊分段控制器 */
.segmented-switch {
  position: relative;
  display: inline-grid;
  grid-template-columns: 1fr 1fr;
  align-items: center;
  padding: 3px;
  border-radius: 10px;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  box-shadow: inset 0 1px 2px rgba(15, 23, 42, 0.04);
  user-select: none;
  flex-shrink: 0;
}
.segmented-thumb {
  position: absolute;
  top: 3px;
  left: 3px;
  width: calc(50% - 3px);
  height: calc(100% - 6px);
  border-radius: 7px;
  background: #ffffff;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.1), 0 1px 1px rgba(15, 23, 42, 0.04);
  transition: transform 0.24s cubic-bezier(0.34, 1.56, 0.64, 1);
  pointer-events: none;
}
.segmented-item {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  height: 28px;
  padding: 0 12px;
  border: none;
  background: transparent;
  color: #64748b;
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  border-radius: 7px;
  transition: color 0.2s ease, transform 0.1s ease;
  white-space: nowrap;
}
.segmented-item:hover:not(.is-active) {
  color: #1e293b;
}
.segmented-item:active {
  transform: scale(0.96);
}
.segmented-item.is-active {
  color: rgb(var(--primary-6));
  font-weight: 600;
}
.seg-ico {
  font-size: 13.5px;
}

.stat-badge {
  display: inline-flex; align-items: center;
  padding: 1px 8px; border-radius: 10px;
  font-size: 11.5px; margin-left: 6px; font-weight: 600;
}
.stat-active { background: #e8f3eb; color: #356447; }
.stat-draft { background: #fff3df; color: #8a5a12; }

/* ============= Loading / Empty ============= */
.loading-wrap, .empty-wrap {
  flex: 1;
  display: flex; align-items: center; justify-content: center;
}

/* ============= Product Grid (Card Mode) ============= */
.product-grid {
  --card-ink: #0f172a;
  --card-ink-2: #334155;
  --card-ink-3: #64748b;
  --card-line: #dbe1ea;

  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  grid-auto-rows: max-content;
  gap: 12px;
  align-content: start;
  padding: 2px 6px 10px 2px;
}

.product-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  background: var(--color-bg-2);
  border: 1px solid var(--card-line);
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}
.product-card:hover {
  border-color: #b9c4d4;
  box-shadow: 0 6px 18px -8px rgba(15, 23, 42, 0.28);
}

.card-main {
  display: flex;
  gap: 12px;
  padding: 12px 13px 10px;
  min-width: 0;
}

.card-thumb {
  flex: none;
  width: 74px;
  height: 74px;
  border-radius: 7px;
  background: #f4f6fa;
  border: 1px solid #e8edf4;
  overflow: hidden;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}
.card-image {
  width: 100%; height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.28s ease;
}
.card-thumb:hover .card-image { transform: scale(1.05); }
.card-thumb-empty {
  font-size: 24px;
  color: var(--card-ink-3);
  opacity: 0.45;
}

.card-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.card-code {
  font-size: 11px;
  font-weight: 600;
  color: var(--card-ink-2);
  letter-spacing: 0.02em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.card-state {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  font-weight: 600;
  line-height: 16px;
}
.card-state::before {
  content: '';
  width: 6px; height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.state-ready { color: #15803d; }
.state-draft { color: #b45309; }

.card-name {
  font-size: 15px;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: -0.01em;
  color: var(--card-ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-routings {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-top: 3px;
}
.routing-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
  min-width: 0;
}
.routing-name {
  flex: 0 1 auto;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--card-ink-2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.routing-meta {
  flex: none;
  display: flex;
  align-items: baseline;
  font-size: 11px;
  font-weight: 500;
  color: var(--card-ink-3);
  font-variant-numeric: tabular-nums;
}
.routing-meta > span + span::before {
  content: '·';
  margin: 0 4px;
  color: #cbd5e1;
}
.routing-price {
  color: rgb(var(--primary-6));
  font-size: 12.5px;
  font-weight: 800;
}
.card-no-routing {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--card-ink-3);
  margin-top: 3px;
}

.card-foot {
  margin-top: auto;
  flex: none;
  display: flex;
  justify-content: flex-end;
  padding: 0 10px 10px;
}
.card-cta.arco-btn-text {
  height: 27px;
  padding: 0 9px;
  border-radius: 6px;
  font-size: 12.5px;
  font-weight: 700;
  letter-spacing: 0.01em;
  color: rgb(var(--primary-6));
}
.card-cta.arco-btn-text:hover {
  background: rgb(var(--primary-1));
  color: rgb(var(--primary-6));
}
.card-cta .cta-arrow {
  margin-left: 2px;
  font-size: 13px;
  opacity: 0.7;
  transition: transform 0.16s ease, opacity 0.16s ease;
}
.card-cta:hover .cta-arrow {
  transform: translateX(2px);
  opacity: 1;
}

/* ============= Table Mode ============= */
.table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.route-name { font-weight: 600; color: var(--color-text-1); }
.money { font-weight: 700; color: rgb(var(--primary-6)); }
.text-muted { color: var(--color-text-3); }
.product-rel-cell { display: flex; flex-direction: column; gap: 3px; }
.product-top { display: flex; align-items: center; gap: 6px; }
.prod-no { font-size: 12.5px; color: rgb(var(--primary-6)); }
.product-sub { font-size: 11.5px; max-width: 220px; }
.nowrap { white-space: nowrap; }
.text-draft { color: var(--color-text-3); font-style: normal; }
.prod-tag { font-size: 10.5px; padding: 0 4px; height: 18px; line-height: 18px; }
.mono { font-family: 'Courier New', Courier, monospace; }
</style>
