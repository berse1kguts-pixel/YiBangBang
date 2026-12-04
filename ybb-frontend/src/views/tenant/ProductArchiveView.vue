<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="list-title">商品档案</h3>
          <span class="list-count">{{ total }} 项</span>

          <!-- 统一白底一体式复合查询条（与工艺路线等页面完全一致） -->
          <div class="search-composite" style="width: 600px;">
            <a-select
              v-model="query.kind"
              class="composite-select"
              placeholder="全部属性"
              :bordered="false"
              style="width: 110px; flex: 0 0 110px;"
              @change="handleSearch"
            >
              <a-option value="">全部属性</a-option>
              <a-option value="GARMENT">自制成衣</a-option>
              <a-option value="SEMI_FINISHED">自制半成品</a-option>
              <a-option value="MATERIAL">外购原辅料</a-option>
              <a-option value="SERVICE">虚拟服务</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <a-select
              v-model="query.routingStatus"
              class="composite-select"
              placeholder="全部路线"
              :bordered="false"
              style="width: 108px; flex: 0 0 108px;"
              @change="handleSearch"
            >
              <a-option value="">全部路线</a-option>
              <a-option value="ROUTED">已配路线</a-option>
              <a-option value="UNROUTED">未配路线</a-option>
              <a-option value="NO_NEED">无需工艺</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <a-select
              v-model="query.bomStatus"
              class="composite-select"
              placeholder="全部BOM"
              :bordered="false"
              style="width: 104px; flex: 0 0 104px;"
              @change="handleSearch"
            >
              <a-option value="">全部BOM</a-option>
              <a-option value="HAS_BOM">已配BOM</a-option>
              <a-option value="NO_BOM">未配BOM</a-option>
              <a-option value="SUB_MATERIAL">配方子料</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <icon-search class="search-ico" />
            <input
              v-model="query.search"
              class="composite-input"
              placeholder="搜索商品编码 / 名称 / 条形码..."
              @keyup.enter="handleSearch"
            />
            <button
              v-if="query.search"
              class="search-clear"
              type="button"
              @click="query.search = ''; handleSearch()"
            >×</button>
          </div>

          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button @click="handleReset">重置</a-button>
        </div>

        <div class="toolbar-right">
          <button
            class="btn-sync-unified"
            :disabled="syncing"
            type="button"
            :title="syncStatus.lastSyncTime ? `上次同步：${syncStatus.lastSyncTime}，点击立即同步` : '点击同步最新数据'"
            @click="handleSync"
          >
            <span class="sync-action-part">
              <icon-sync :spin="syncing" class="sync-ico" />
              <span>{{ syncing ? '同步中...' : '同步数据' }}</span>
            </span>
            <span v-if="!syncing" class="sync-time-chip">
              <span class="sync-live-dot" :class="{ 'is-idle': !syncStatus.lastSyncTime }"></span>
              <span>{{ syncStatus.lastSyncTime ? `已同步 ${syncShortTime}` : '未同步' }}</span>
            </span>
          </button>
        </div>
      </div>
    </template>

    <div class="archive">
      <!-- 左侧商品类别 -->
      <aside class="category-panel">
        <div class="panel-head">商品类别</div>
        <div class="category-list">
          <button
            type="button"
            class="category-item"
            :class="{ active: !query.categoryKdId }"
            @click="selectCategory('')"
          >
            <span class="category-name">全部商品</span>
            <span class="category-count">{{ syncStatus.productCount || total }}</span>
          </button>
          <button
            v-for="node in flatCategories"
            :key="node.kdId"
            type="button"
            class="category-item"
            :class="{ active: query.categoryKdId === node.kdId }"
            :style="{ paddingLeft: 14 + (node.depth - 1) * 14 + 'px' }"
            @click="selectCategory(node.kdId)"
          >
            <span class="category-name">{{ node.name }}</span>
            <span v-if="categoryCountMap.get(node.kdId)" class="category-count">
              {{ categoryCountMap.get(node.kdId) }}
            </span>
          </button>
          <div v-if="!flatCategories.length" class="category-empty">
            金蝶暂未维护商品类别
          </div>
        </div>
      </aside>

      <!-- 右侧商品列表 -->
      <section class="product-main">
        <div class="list-head">
          <div class="list-title-wrap">
            <span class="list-sub">
              当前类别：<strong>{{ currentCategoryName || '全部商品' }}</strong>
              <span style="margin: 0 6px;">·</span>
              共 <strong>{{ displayedRows.length }}</strong> 条记录
            </span>
            <a-tag v-if="currentKindLabel" color="arcoblue" size="small" closable @close="query.kind = ''; handleSearch()">
              属性：{{ currentKindLabel }}
            </a-tag>
            <a-tag v-if="query.routingStatus" color="green" size="small" closable @close="query.routingStatus = ''; handleSearch()">
              路线：{{ query.routingStatus === 'ROUTED' ? '已配路线' : (query.routingStatus === 'UNROUTED' ? '未配路线' : '无需工艺') }}
            </a-tag>
            <a-tag v-if="query.bomStatus" color="orange" size="small" closable @close="query.bomStatus = ''; handleSearch()">
              BOM：{{ query.bomStatus === 'HAS_BOM' ? '已配BOM' : (query.bomStatus === 'NO_BOM' ? '未配BOM' : '配方子料') }}
            </a-tag>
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

        <!-- 卡片视图模式 (与工艺路线同款大图卡片) -->
        <template v-if="viewMode === 'card'">
          <div v-if="loading" class="loading-wrap">
            <a-spin :size="32" tip="加载商品列表中..." />
          </div>

          <div v-else-if="displayedRows.length === 0" class="empty-wrap">
            <a-empty description="当前分类或筛选条件下暂无商品" />
          </div>

          <div v-else class="product-grid">
            <div
              v-for="p in displayedRows"
              :key="p.kdId || p.number"
              class="product-card"
              :class="{
                'card-garment': getProductKindMeta(p).kind === 'GARMENT',
                'card-semi': getProductKindMeta(p).kind === 'SEMI_FINISHED',
                'card-material': getProductKindMeta(p).kind === 'MATERIAL'
              }"
            >
              <div class="pcard-main" @click="openDetail(p)">
                <!-- 缩略图 -->
                <div class="pcard-thumb">
                  <img
                    v-if="p.imageUrl || (p.imageUrls && p.imageUrls.length > 0)"
                    :src="p.imageUrl || p.imageUrls[0]"
                    :alt="p.name"
                    class="pcard-image"
                    loading="lazy"
                    @error="(e) => e.target.style.display = 'none'"
                  />
                  <div v-else class="pcard-thumb-empty">
                    <icon-skin v-if="getProductKindMeta(p).kind === 'GARMENT'" class="placeholder-icon" />
                    <icon-layers v-else class="placeholder-icon" />
                  </div>
                  <span v-if="p.imageUrls && p.imageUrls.length > 1" class="pcard-img-count">
                    {{ p.imageUrls.length }} 图
                  </span>
                </div>

                <!-- 信息 -->
                <div class="pcard-info">
                  <div class="pcard-head">
                    <span class="pcard-no mono" :title="p.number">{{ p.number }}</span>
                    <span class="pcard-status" :class="p.enable === 1 ? 'status-on' : 'status-off'">
                      {{ p.enable === 1 ? '正常' : '停用' }}
                    </span>
                  </div>

                  <div class="pcard-name" :title="p.name">{{ p.name || '-' }}</div>

                  <div class="pcard-sub">
                    <span class="pcard-spec" :title="p.model || p.auxPropName || '标准规格'">
                      {{ p.model || p.auxPropName || '标准规格' }}
                    </span>
                    <span class="pcard-unit">{{ p.baseUnitName || p.unitName || '件' }}</span>
                  </div>

                  <!-- 关联配方与工艺路线摘要 -->
                  <div class="pcard-chips">
                    <span
                      v-if="getBomOf(p)"
                      class="status-chip chip-has"
                      :title="`已配 BOM: ${getBomOf(p).number}`"
                      @click.stop="goBom(p)"
                    >
                      BOM · {{ formatVersion(getBomOf(p).version, 'v1.0') }}
                    </span>
                    <span
                      v-else-if="getProductKindMeta(p).requiresBom"
                      class="status-chip chip-wait"
                      title="点击前往配置 BOM"
                      @click.stop="goBom(p)"
                    >
                      待配 BOM
                    </span>
                    <span v-else class="status-chip chip-na">无须 BOM</span>

                    <span
                      v-if="getRoutingOf(p)"
                      class="status-chip chip-has"
                      :title="`已配工艺路线: ${getRoutingOf(p).name}`"
                      @click.stop="goRouting(p)"
                    >
                      工艺 · 已配
                    </span>
                    <span
                      v-else-if="getProductKindMeta(p).requiresRouting"
                      class="status-chip chip-wait"
                      title="点击前往编排工艺路线"
                      @click.stop="goRouting(p)"
                    >
                      待配工艺
                    </span>
                    <span v-else class="status-chip chip-na">无须工艺</span>
                  </div>
                </div>
              </div>

              <!-- 底部操作区 -->
              <div class="pcard-foot">
                <span
                  class="pcard-kind"
                  :class="{
                    'kind-garment': getProductKindMeta(p).kind === 'GARMENT',
                    'kind-semi': getProductKindMeta(p).kind === 'SEMI_FINISHED',
                    'kind-material': getProductKindMeta(p).kind === 'MATERIAL'
                  }"
                >{{ getProductKindMeta(p).text }}</span>
                <div class="pcard-foot-actions">
                  <a-button type="text" size="small" class="pcard-cta" @click="openDetail(p)">
                    <span>查看详情</span>
                    <icon-right class="cta-arrow" />
                  </a-button>
                  <a-button
                    v-if="getProductKindMeta(p).requiresRouting"
                    type="text"
                    size="small"
                    class="pcard-cta is-alt"
                    @click="goRouting(p)"
                  >
                    工艺
                  </a-button>
                </div>
              </div>
            </div>
          </div>
        </template>

        <!-- 列表表格模式 (保留原有完整数据表格) -->
        <div v-else ref="tableWrapRef" class="table-wrap">
          <a-table
            :data="displayedRows"
            :loading="loading"
            :pagination="false"
            row-key="kdId"
            :scroll="{ x: 1080, y: tableBodyHeight }"
            class="data-table"
          >
          <template #columns>
            <a-table-column title="图片" :width="68" align="center">
              <template #cell="{ record }">
                <div v-if="record.imageUrls && record.imageUrls.length > 1" class="thumb-carousel-wrap">
                  <a-carousel
                    :auto-play="{ interval: 2800, hoverToPause: true }"
                    animation-name="fade"
                    indicator-type="never"
                    show-arrow="never"
                    class="thumb-carousel"
                  >
                    <a-carousel-item v-for="(url, idx) in record.imageUrls" :key="idx">
                      <a-image
                        :src="url"
                        :width="38"
                        :height="38"
                        fit="cover"
                        class="product-thumb-img"
                        :preview-props="{ actionsLayout: ['rotateRight', 'zoomIn', 'zoomOut', 'originalSize'] }"
                      />
                    </a-carousel-item>
                  </a-carousel>
                  <span class="thumb-count-badge" :title="`多图轮播：共 ${record.imageUrls.length} 张图片`">
                    {{ record.imageUrls.length }}
                  </span>
                </div>
                <a-image
                  v-else-if="record.imageUrl || (record.imageUrls && record.imageUrls.length === 1)"
                  :src="record.imageUrl || record.imageUrls[0]"
                  :width="38"
                  :height="38"
                  fit="cover"
                  :preview="true"
                  class="product-thumb-img"
                />
                <div v-else class="thumb-empty">无图</div>
              </template>
            </a-table-column>
            <a-table-column title="商品编码" :width="190">
              <template #cell="{ record }">
                <span class="mono bold">{{ record.number }}</span>
              </template>
            </a-table-column>
            <a-table-column title="商品名称" :min-width="180">
              <template #cell="{ record }">
                <span class="bold">{{ record.name || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="商品属性" :width="115" align="center">
              <template #cell="{ record }">
                <div class="prod-kind-box">
                  <a-tag :color="getProductKindMeta(record).color" size="small" class="kind-tag">
                    <template v-if="getProductKindMeta(record).kind === 'GARMENT'" #icon>
                      <icon-skin />
                    </template>
                    <template v-else-if="getProductKindMeta(record).kind === 'SEMI_FINISHED'" #icon>
                      <icon-layers />
                    </template>
                    {{ getProductKindMeta(record).text }}
                  </a-tag>
                </div>
              </template>
            </a-table-column>
            <a-table-column title="规格 / 属性" :width="110" align="center">
              <template #cell="{ record }">
                <span v-if="record.model" class="text-muted">{{ record.model }}</span>
                <a-tag v-else-if="record.isAsstAttr === 1" size="mini" color="cyan" class="attr-pill">
                  多色多码
                </a-tag>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>
            <a-table-column title="单位" :width="68" align="center">
              <template #cell="{ record }">
                <a-tag v-if="record.baseUnitName" size="small">{{ record.baseUnitName }}</a-tag>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>
            <a-table-column title="BOM 配方" :width="120" align="center">
              <template #cell="{ record }">
                <template v-if="getProductKindMeta(record).requiresRouting">
                  <div v-if="getBomsOf(record).length > 0" class="bom-status-cell">
                    <a-tag color="arcoblue" size="small" style="cursor: pointer;" @click="goBom(record)">
                      {{ getBomsOf(record).length > 1 ? `已配 ${getBomsOf(record).length} 套BOM` : '已配BOM' }}
                    </a-tag>
                  </div>
                  <div v-else class="bom-status-cell">
                    <a-tag color="gray" size="small" style="cursor: pointer;" @click="goBom(record)">
                      未配BOM
                    </a-tag>
                  </div>
                </template>
                <template v-else-if="getProductKindMeta(record).kind === 'MATERIAL'">
                  <span class="text-muted tag-no-routing">配方子料</span>
                </template>
                <template v-else>
                  <span class="text-muted tag-no-routing">-</span>
                </template>
              </template>
            </a-table-column>
            <a-table-column title="工艺路线" :width="148" align="center">
              <template #cell="{ record }">
                <!-- 自制成衣/半成品/裁片：需排布工序流水 -->
                <template v-if="getProductKindMeta(record).requiresRouting">
                  <div v-if="getRoutingOf(record)" class="prod-routing-cell">
                    <a-tag color="green" size="small" style="cursor: pointer;" @click="goRouting(record)">
                      已配置路线
                    </a-tag>
                  </div>
                  <div v-else class="prod-routing-cell">
                    <a-tag color="orange" size="small" style="cursor: pointer;" @click="goRouting(record)">
                      未配置路线
                    </a-tag>
                    <a-button type="text" size="mini" status="warning" @click="goRouting(record)">去配置</a-button>
                  </div>
                </template>
                <!-- 原材料/辅料/服务商品：无需工艺路线 -->
                <template v-else>
                  <span class="text-muted tag-no-routing">无需工艺</span>
                </template>
              </template>
            </a-table-column>
            <a-table-column title="状态" :width="68" align="center">
              <template #cell="{ record }">
                <a-tag v-if="record.enable === 1" color="green" size="small">正常</a-tag>
                <a-tag v-else color="gray" size="small">停用</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="操作" :width="124" align="center" fixed="right">
              <template #cell="{ record }">
                <div class="action-cell" style="display: flex; align-items: center; justify-content: center; gap: 8px; flex-wrap: nowrap; white-space: nowrap;">
                  <a-button type="text" size="mini" style="padding: 0 4px; flex-shrink: 0;" @click="openDetail(record)">查看</a-button>
                  <a-button
                    v-if="getProductKindMeta(record).requiresRouting"
                    type="text"
                    size="mini"
                    status="success"
                    style="padding: 0 4px; flex-shrink: 0;"
                    @click="goRouting(record)"
                  >
                    工艺
                  </a-button>
                </div>
              </template>
            </a-table-column>
          </template>
          </a-table>
        </div>

      </section>
    </div>

    <template #footer>
      <a-pagination
        :total="total"
        :current="query.page"
        :page-size="query.pageSize"
        :page-size-options="[10, 12, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handlePageChange"
        @page-size-change="handlePageSizeChange"
      />
    </template>

    <!-- 商品详情抽屉：基本信息 + 辅助属性 -->
    <a-drawer
      v-model:visible="drawerVisible"
      :title="drawerTitle"
      width="720px"
      :footer="false"
      unmount-on-close
    >
      <div v-if="detailLoading" class="loading-box">
        <a-spin tip="正在加载商品详情..." />
      </div>
      <div v-else-if="product" class="drawer-body">
        <div class="product-overview">
          <div class="overview-image">
            <div class="gallery-main-box">
              <a-image
                v-if="currentDisplayImage"
                :src="currentDisplayImage"
                :width="140"
                :height="140"
                fit="contain"
                :preview="true"
                class="detail-image"
              />
              <span v-else class="image-placeholder">暂无图片</span>
            </div>
            <span v-if="selectedColor" class="current-color-badge">当前款式：{{ selectedColor }}</span>
          </div>
          <div class="overview-meta">
            <div class="overview-name" :title="product.name">{{ product.name || '-' }}</div>
            <div class="overview-code mono">{{ product.number }}</div>
            <div class="overview-tags">
              <a-tag :color="getProductKindMeta(product).color" size="small">
                <template v-if="getProductKindMeta(product).kind === 'GARMENT'" #icon>
                  <icon-skin />
                </template>
                {{ getProductKindMeta(product).text }}
              </a-tag>
              <a-tag :color="typeInfo(product.checkType).color" size="small">
                {{ typeInfo(product.checkType).text }}
              </a-tag>
              <a-tag v-if="product.enable === 1" color="green" size="small">正常启用</a-tag>
              <a-tag v-else color="gray" size="small">停用</a-tag>
              <span class="text-muted">{{ product.parentName || '未分类' }}</span>
            </div>
            <!-- 电商式款式/颜色与尺码点选联动 -->
            <div v-if="skuImages.length || sizeOptions.length" class="sku-selector-box">
              <div v-if="skuImages.length" class="sku-selector-row">
                <span class="sku-selector-label">选择颜色：</span>
                <div class="sku-selector-chips">
                  <button
                    v-for="sku in skuImages"
                    :key="sku.color"
                    type="button"
                    class="sku-chip-btn"
                    :class="{ active: selectedColor === sku.color }"
                    @click="selectColorOption(sku.color)"
                  >
                    <img :src="sku.url" alt="" class="sku-chip-thumb" />
                    <span>{{ sku.color }}</span>
                  </button>
                </div>
              </div>
              <div v-if="sizeOptions.length" class="sku-selector-row">
                <span class="sku-selector-label">选择尺码：</span>
                <div class="sku-selector-chips">
                  <button
                    v-for="sz in sizeOptions"
                    :key="sz"
                    type="button"
                    class="sku-chip-btn size-chip"
                    :class="{ active: selectedSize === sz }"
                    @click="selectSizeOption(sz)"
                  >
                    <span>{{ sz }}</span>
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="section-title">基本信息</div>
        <a-descriptions :column="2" bordered size="small">
          <a-descriptions-item label="商品编码">
            <span class="mono bold">{{ product.number }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="商品名称">{{ product.name || '-' }}</a-descriptions-item>
          <a-descriptions-item label="商品属性">
            <a-tag :color="getProductKindMeta(product).color" size="small">
              {{ getProductKindMeta(product).text }}
            </a-tag>
            <span class="text-muted" style="margin-left: 6px; font-size: 12px;">{{ getProductKindMeta(product).subText }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="商品类别">{{ product.parentName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="计量单位">{{ product.baseUnitName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="条形码">
            <span class="mono">{{ product.barcode || '-' }}</span>
          </a-descriptions-item>
          <a-descriptions-item v-if="product.model" label="规格型号">{{ product.model }}</a-descriptions-item>
          <a-descriptions-item v-if="product.brandName" label="品牌">{{ product.brandName }}</a-descriptions-item>
          <a-descriptions-item v-if="product.stockName" label="默认仓库">{{ product.stockName }}</a-descriptions-item>
          <a-descriptions-item label="金蝶物料ID">
            <span class="mono text-muted">{{ product.kdId }}</span>
          </a-descriptions-item>
        </a-descriptions>

        <!-- 制造与技术资料卡片 -->
        <div class="section-title second">制造与技术属性</div>
        <a-descriptions :column="2" bordered size="small">
          <template v-if="getProductKindMeta(product).requiresRouting">
            <a-descriptions-item label="工艺路线" :span="2">
              <div v-if="getRoutingOf(product)" style="display: flex; align-items: center; gap: 8px;">
                <a-tag color="green" size="small">已配置流水</a-tag>
                <span class="bold">{{ getRoutingOf(product).routingName }}</span>
                <a-button type="text" size="mini" status="success" @click="goRouting(product)">进入编排工作室</a-button>
              </div>
              <div v-else style="display: flex; align-items: center; gap: 8px;">
                <a-tag color="orange" size="small">未配置流水</a-tag>
                <a-button type="outline" size="mini" status="warning" @click="goRouting(product)">立即初始化并进入编排</a-button>
              </div>
            </a-descriptions-item>
            <a-descriptions-item label="BOM 配方总览" :span="2">
              <div v-if="getBomsOf(product).length" style="display: flex; align-items: center; gap: 8px;">
                <a-tag color="arcoblue" size="small">共 {{ getBomsOf(product).length }} 套配方</a-tag>
                <a-button type="text" size="mini" status="primary" @click="goBom(product)">前往 BOM 管理查看结构树</a-button>
              </div>
              <div v-else style="display: flex; align-items: center; gap: 8px;">
                <a-tag color="gray" size="small">未建立BOM</a-tag>
                <a-button type="text" size="mini" status="primary" @click="goBom(product)">前往 BOM 管理同步</a-button>
              </div>
            </a-descriptions-item>
          </template>
          <template v-else-if="getProductKindMeta(product).kind === 'MATERIAL'">
            <a-descriptions-item label="采购检验 (IQC)">
              <a-tag :color="product.isPurInspect === 1 ? 'green' : 'gray'" size="small">
                {{ product.isPurInspect === 1 ? '启用进料采购检验' : '免检 / 未启用' }}
              </a-tag>
            </a-descriptions-item>
            <a-descriptions-item label="批次管理">
              <a-tag :color="product.isBatch === 1 ? 'arcoblue' : 'gray'" size="small">
                {{ product.isBatch === 1 ? '启用批次追踪' : '未启用批次' }}
              </a-tag>
            </a-descriptions-item>
            <a-descriptions-item label="用料属性" :span="2">
              <span class="text-muted">外购原辅材料，作为成衣 BOM 配方子件投料使用，车间无需独立工序流水</span>
            </a-descriptions-item>
          </template>
          <template v-else>
            <a-descriptions-item label="服务属性" :span="2">
              <span class="text-muted">虚拟服务项，不参与实体车间物料采购与流水线生产</span>
            </a-descriptions-item>
          </template>
        </a-descriptions>

        <!-- 关联多色多码 BOM 清单 -->
        <template v-if="getBomsOf(product).length">
          <div class="section-title second" style="display: flex; align-items: center; justify-content: space-between;">
            <span>关联 BOM 配方清单（按规格）</span>
            <a-button v-if="selectedColor || selectedSize" type="text" size="mini" @click="clearSkuSelection">
              当前筛选：{{ [selectedColor, selectedSize].filter(Boolean).join(' / ') }}（点击查看全部）
            </a-button>
          </div>
          <a-table :data="filteredDrawerBoms" :pagination="false" size="small" row-key="id" class="drawer-bom-table">
            <template #columns>
              <a-table-column title="BOM 编码" data-index="number" :width="190">
                <template #cell="{ record: bom }">
                  <a-space size="4">
                    <span class="mono bold">{{ bom.number }}</span>
                    <a-tag
                      v-if="(selectedColor || selectedSize) && isExactMatchedBom(bom)"
                      color="green"
                      size="small"
                    >
                      匹配
                    </a-tag>
                  </a-space>
                </template>
              </a-table-column>
              <a-table-column title="颜色 / 尺码" :width="130" align="center">
                <template #cell="{ record: bom }">
                  <a-space size="4">
                    <a-tag v-if="bom.colorName" color="orangered" size="small">{{ bom.colorName }}</a-tag>
                    <a-tag v-if="bom.sizeName" color="purple" size="small">{{ bom.sizeName }}</a-tag>
                    <span v-if="!bom.colorName && !bom.sizeName" class="text-muted">通用</span>
                  </a-space>
                </template>
              </a-table-column>
              <a-table-column title="版本" :width="95" align="center">
                <template #cell="{ record: bom }">
                  <a-tag color="arcoblue" size="small">{{ formatVersion(bom.version, 'v1.0') }}</a-tag>
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="90" align="center">
                <template #cell>
                  <a-button type="text" size="mini" @click="goBom(product)">查看树</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </template>

        <div class="section-title second">辅助属性</div>
        <div v-if="auxGroups.length" class="aux-list">
          <div v-for="group in auxGroups" :key="group.typeName" class="aux-row">
            <span class="aux-label">{{ group.typeName }}</span>
            <a-space wrap>
              <a-tag v-for="item in group.values" :key="item.valueKdId" color="arcoblue" size="small">
                {{ item.valueName }}
              </a-tag>
            </a-space>
          </div>
        </div>
        <a-empty v-else description="该商品未启用辅助属性" />
      </div>
    </a-drawer>
  </PageLayout>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { IconSearch, IconSync, IconSkin, IconLayers, IconApps, IconList, IconRight } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchProductCategories,
  fetchLocalProductPage,
  fetchLocalProductDetail,
  syncKingdeeProducts,
  fetchProductSyncStatus
} from '@/api/product'
import { fetchCandidateRoutings, createStandardRoutingAndBind, fetchLocalBomPage } from '@/api/bom'
import { formatVersion } from '@/utils/format'

const router = useRouter()
const route = useRoute()

const VIEW_MODE_KEY = 'ybb_product_view_mode'
const viewMode = ref(localStorage.getItem(VIEW_MODE_KEY) === 'table' ? 'table' : 'card')

const routingMap = ref(new Map())
const bomMap = ref(new Map())
const bomListMap = ref(new Map())

function getRoutingOf(record) {
  if (!record || !record.number) return null
  return routingMap.value.get(record.number) || null
}

function getBomOf(record) {
  if (!record || !record.number) return null
  return bomMap.value.get(record.number) || null
}

function getBomsOf(record) {
  if (!record || !record.number) return []
  return bomListMap.value.get(record.number) || []
}

function goBom(record) {
  router.push({ path: '/app/master/bom', query: { search: record.number } })
}

async function goRouting(record) {
  const r = getRoutingOf(record)
  if (r && r.id) {
    router.push({ path: '/app/master/routing/studio', query: { routingId: r.id } })
  } else {
    try {
      Message.loading({ content: '正在为该商品初始化标准工艺路线...', id: 'initRouting' })
      const res = await createStandardRoutingAndBind({
        productNumber: record.number,
        routingName: (record.name ? `${record.name} 标准缝制流水` : `${record.number} 标准工艺路线`)
      })
      const newRouting = res?.data || res
      Message.success({ content: '工艺路线已初始化，正在进入编排工作室...', id: 'initRouting' })
      await loadRoutings()
      router.push({ path: '/app/master/routing/studio', query: { routingId: newRouting?.id } })
    } catch (e) {
      Message.error({ content: '初始化工艺路线失败: ' + (e.message || '网络异常'), id: 'initRouting' })
    }
  }
}

async function loadRoutings() {
  try {
    const res = await fetchCandidateRoutings({})
    const list = res?.data || res || []
    const map = new Map()
    if (Array.isArray(list)) {
      list.forEach(r => {
        if (r.productNumber && Number(r.status ?? 1) === 1) {
          map.set(r.productNumber, r)
        }
      })
    }
    routingMap.value = map
  } catch (_) {
    // ignore
  }
}

async function loadBoms() {
  try {
    const res = await fetchLocalBomPage({ page: 1, pageSize: 500 })
    const data = res?.data || res || {}
    const list = data.records || data.list || (Array.isArray(data) ? data : [])
    const map = new Map()
    const listMap = new Map()
    list.forEach(b => {
      if (b.productNumber) {
        map.set(b.productNumber, b)
        if (!listMap.has(b.productNumber)) {
          listMap.set(b.productNumber, [])
        }
        listMap.get(b.productNumber).push(b)
      }
    })
    bomMap.value = map
    bomListMap.value = listMap
  } catch (_) {
    // ignore
  }
}

const TYPE_MAP = {
  1: { text: '普通', color: 'arcoblue' },
  2: { text: '套装', color: 'purple' },
  3: { text: '服务', color: 'gray' }
}

function getProductKind(record) {
  if (!record) return 'MATERIAL'
  if (Number(record.checkType) === 3) return 'SERVICE'

  const pName = ((record.parentName || '') + ' ' + (record.name || '') + ' ' + (record.number || '')).toLowerCase()
  // 半成品/裁片判定（衣身、裁片、切片、部件等）
  const isSemi = /半成品|裁片|切片|前片|后片|领片|袖片|部件|组件/.test(pName)
  if (isSemi) {
    return 'SEMI_FINISHED'
  }

  // 自制成衣
  if (Number(record.isSelfRestraint) === 1) {
    return 'GARMENT'
  }

  return 'MATERIAL'
}

function getProductKindMeta(record) {
  if (!record) {
    return { kind: 'MATERIAL', text: '外购原料', subText: '主料布匹', color: 'cyan', requiresRouting: false }
  }
  const kind = getProductKind(record)
  if (kind === 'SERVICE') {
    return {
      kind,
      text: '虚拟服务',
      subText: '非实物服务商品',
      color: 'purple',
      requiresRouting: false
    }
  }
  if (kind === 'SEMI_FINISHED') {
    const pName = ((record.name || '') + ' ' + (record.number || '')).toLowerCase()
    const isCut = /裁片|切片|前片|后片|领片|袖片/.test(pName)
    return {
      kind,
      text: isCut ? '自制裁片' : '自制半成品',
      subText: isCut ? '裁剪裁片 · 需加工工序' : '部件半成品 · 需加工工序',
      color: isCut ? 'cyan' : 'orange',
      requiresRouting: true
    }
  }
  if (kind === 'GARMENT') {
    return {
      kind,
      text: '自制成衣',
      subText: '车间缝制生产 · 需工艺路线',
      color: 'blue',
      requiresRouting: true
    }
  }
  // MATERIAL: 根据分类与名称智能细分为原料/辅料
  const pName = (record.parentName || '') + (record.name || '')
  const isFl = pName.includes('辅料') || pName.includes('标') || pName.includes('线') || pName.includes('纽扣') || pName.includes('拉链')
  return {
    kind,
    text: isFl ? '外购辅料' : '外购原料',
    subText: isFl ? '车间用料辅件 · 采购件' : '主料布匹 · 采购件',
    color: isFl ? 'gray' : 'cyan',
    requiresRouting: false
  }
}

const categories = ref([])
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const syncing = ref(false)
const syncStatus = reactive({ lastSyncTime: null, productCount: 0 })

const query = reactive({
  page: 1,
  pageSize: viewMode.value === 'card' ? 12 : 10,
  search: '',
  kind: '',
  routingStatus: '',
  bomStatus: '',
  categoryKdId: ''
})

watch(viewMode, (mode) => {
  localStorage.setItem(VIEW_MODE_KEY, mode)
  query.page = 1
  if (mode === 'card' && query.pageSize === 10) {
    query.pageSize = 12
  } else if (mode === 'table' && query.pageSize === 12) {
    query.pageSize = 10
  }
  loadProducts()
  if (mode === 'table') {
    nextTick(() => measureTableHeight())
  }
})

const currentKindLabel = computed(() => {
  if (query.kind === 'GARMENT') return '自制成衣'
  if (query.kind === 'SEMI_FINISHED') return '自制半成品'
  if (query.kind === 'MATERIAL') return '外购原辅料'
  if (query.kind === 'SERVICE') return '虚拟服务'
  return ''
})

const displayedRows = computed(() => {
  return rows.value.filter(r => {
    const meta = getProductKindMeta(r)
    // 1. 商品属性过滤
    if (query.kind) {
      if (query.kind === 'GARMENT' && meta.kind !== 'GARMENT') return false
      if (query.kind === 'SEMI_FINISHED' && meta.kind !== 'SEMI_FINISHED') return false
      if (query.kind === 'MATERIAL' && meta.kind !== 'MATERIAL') return false
      if (query.kind === 'SERVICE' && meta.kind !== 'SERVICE') return false
    }
    // 2. 工艺路线状态过滤
    if (query.routingStatus) {
      const routing = getRoutingOf(r)
      const requires = meta.requiresRouting
      if (query.routingStatus === 'ROUTED' && (!requires || !routing)) return false
      if (query.routingStatus === 'UNROUTED' && (!requires || !!routing)) return false
      if (query.routingStatus === 'NO_NEED' && requires) return false
    }
    // 3. BOM 配方状态过滤
    if (query.bomStatus) {
      const bom = getBomOf(r)
      const requires = meta.requiresRouting
      if (query.bomStatus === 'HAS_BOM' && (!requires || !bom)) return false
      if (query.bomStatus === 'NO_BOM' && (!requires || !!bom)) return false
      if (query.bomStatus === 'SUB_MATERIAL' && meta.kind !== 'MATERIAL') return false
    }
    return true
  })
})

const countGarment = computed(() => rows.value.filter(r => getProductKindMeta(r).kind === 'GARMENT').length)
const countSemi = computed(() => rows.value.filter(r => getProductKindMeta(r).kind === 'SEMI_FINISHED').length)
const countRaw = computed(() => rows.value.filter(r => getProductKindMeta(r).text === '外购原料').length)
const countAccessory = computed(() => rows.value.filter(r => getProductKindMeta(r).text === '外购辅料').length)
const countMaterial = computed(() => rows.value.filter(r => getProductKindMeta(r).kind === 'MATERIAL').length)
const countService = computed(() => rows.value.filter(r => getProductKindMeta(r).kind === 'SERVICE').length)

const categoryCountMap = computed(() => {
  const map = new Map()
  rows.value.forEach(r => {
    if (r.parentId) {
      map.set(r.parentId, (map.get(r.parentId) || 0) + 1)
    }
  })
  return map
})

const categoryTree = computed(() => buildTree(categories.value))

const flatCategories = computed(() => {
  const result = []
  const walk = (nodes, depth) => {
    nodes.forEach((node) => {
      result.push({ ...node, depth })
      walk(node.children || [], depth + 1)
    })
  }
  walk(categoryTree.value, 1)
  return result
})

const currentCategoryName = computed(() => {
  const hit = flatCategories.value.find((item) => item.kdId === query.categoryKdId)
  return hit ? hit.name : ''
})

function buildTree(list) {
  const map = new Map()
  list.forEach((item) => map.set(item.kdId, { ...item, children: [] }))
  const roots = []
  map.forEach((node) => {
    if (node.parentKdId && map.has(node.parentKdId)) {
      map.get(node.parentKdId).children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

function typeInfo(value) {
  return TYPE_MAP[value] || TYPE_MAP[1]
}

// 工具栏显示「03:00 已同步」的短时间
const syncShortTime = computed(() => {
  const t = syncStatus.lastSyncTime
  if (!t) return ''
  const s = String(t)
  return s.includes(' ') ? s.split(' ')[1].substring(0, 5) : s.substring(11, 16)
})

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').substring(0, 19)
}

async function loadCategories() {
  try {
    const data = await fetchProductCategories()
    categories.value = Array.isArray(data) ? data : []
  } catch (e) {
    Message.error('加载商品类别失败: ' + (e.message || '网络异常'))
  }
}

async function loadProducts() {
  loading.value = true
  try {
    const data = await fetchLocalProductPage({
      page: query.page,
      pageSize: query.pageSize,
      search: query.search || undefined,
      categoryKdId: query.categoryKdId || undefined
    })
    rows.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    Message.error('加载商品列表失败: ' + (e.message || '网络异常'))
  } finally {
    loading.value = false
  }
}

async function loadSyncStatus() {
  try {
    const data = await fetchProductSyncStatus()
    syncStatus.lastSyncTime = data?.lastSyncTime || null
    syncStatus.productCount = data?.productCount || 0
  } catch (e) {
    // 状态信息加载失败不阻断页面
  }
}

async function handleSearch() {
  query.page = 1
  await loadProducts()
}

async function handleReset() {
  query.search = ''
  query.kind = ''
  query.routingStatus = ''
  query.bomStatus = ''
  query.categoryKdId = ''
  query.page = 1
  await loadProducts()
}

function selectCategory(kdId) {
  query.categoryKdId = kdId
  query.page = 1
  loadProducts()
}

function handlePageChange(page) {
  query.page = page
  loadProducts()
}

function handlePageSizeChange(size) {
  query.pageSize = size
  query.page = 1
  loadProducts()
}

async function handleSync() {
  syncing.value = true
  try {
    const result = await syncKingdeeProducts({ mode: 'INCREMENTAL' })
    const modeLabel = result?.mode === 'FULL' ? '全量' : '增量'
    const deleted = result?.deletedCount ? `，标记删除 ${result.deletedCount} 条` : ''
    Message.success(`${modeLabel}同步完成：商品 ${result?.productCount || 0} 条${deleted}`)
    query.page = 1
    await Promise.all([loadCategories(), loadProducts(), loadSyncStatus()])
  } catch (e) {
    Message.error('同步失败: ' + (e.message || '网络异常'))
  } finally {
    syncing.value = false
  }
}

const drawerVisible = ref(false)
const drawerTitle = ref('商品详情')
const detailLoading = ref(false)
const detail = ref(null)
const activeImageIndex = ref(0)
const selectedColor = ref('')
const selectedSize = ref('')

const product = computed(() => detail.value?.product || null)

// 商品全部图片（包含主图、IMAGE附件及各颜色SKU图片，去重并按顺序排列）
const productImages = computed(() => {
  const list = []
  const seen = new Set()

  // 1. 若 product.imageUrl 存在，先作为第一张主图
  if (product.value?.imageUrl) {
    seen.add(product.value.imageUrl)
    list.push({ url: product.value.imageUrl, label: '商品主图' })
  }

  // 2. 遍历 files 附件（IMAGE 与各颜色 SKU_IMAGE）
  const files = (detail.value?.files || [])
    .slice()
    .sort((a, b) => (a.sortNo || 0) - (b.sortNo || 0))

  for (const f of files) {
    if (f.url && !seen.has(f.url)) {
      seen.add(f.url)
      let label = '商品图'
      if (f.aux1ValueName) {
        label = f.aux1ValueName
      } else if (f.fileType === 'SKU_IMAGE') {
        label = '规格图'
      }
      list.push({ url: f.url, label })
    }
  }
  return list
})

// SKU(颜色)图片：详情接口 files 里的 SKU_IMAGE，按颜色名分组，同色取一张
const skuImages = computed(() => {
  const map = new Map()
  ;(detail.value?.files || [])
    .filter((f) => f.fileType === 'SKU_IMAGE' && f.aux1ValueName && f.url)
    .slice()
    .sort((a, b) => (a.sortNo || 0) - (b.sortNo || 0))
    .forEach((f) => {
      if (!map.has(f.aux1ValueName)) {
        map.set(f.aux1ValueName, { color: f.aux1ValueName, url: f.url, count: 0 })
      }
      map.get(f.aux1ValueName).count++
    })
  return Array.from(map.values())
})

const auxGroups = computed(() => {
  const groups = []
  const map = new Map()
  ;(detail.value?.auxValues || []).forEach((item) => {
    let group = map.get(item.typeName)
    if (!group) {
      group = { typeName: item.typeName, values: [] }
      map.set(item.typeName, group)
      groups.push(group)
    }
    group.values.push(item)
  })
  return groups
})

const currentDisplayImage = computed(() => {
  if (selectedColor.value) {
    const sku = skuImages.value.find((s) => s.color === selectedColor.value)
    if (sku && sku.url) return sku.url
  }
  return product.value?.imageUrl || skuImages.value[0]?.url || ''
})

const sizeOptions = computed(() => {
  const list = []
  const seen = new Set()
  auxGroups.value
    .filter((g) => g.typeName && (g.typeName.includes('尺码') || g.typeName.includes('码') || g.typeName.toLowerCase().includes('size')))
    .forEach((g) => {
      ;(g.values || []).forEach((v) => {
        if (v.valueName && !seen.has(v.valueName)) {
          seen.add(v.valueName)
          list.push(v.valueName)
        }
      })
    })
  getBomsOf(product.value).forEach((b) => {
    if (b.sizeName && !seen.has(b.sizeName)) {
      seen.add(b.sizeName)
      list.push(b.sizeName)
    }
  })
  return list
})

const filteredDrawerBoms = computed(() => {
  const boms = getBomsOf(product.value)
  return boms.filter((b) => {
    if (selectedColor.value && b.colorName && b.colorName !== selectedColor.value) {
      return false
    }
    if (selectedSize.value && b.sizeName && b.sizeName !== selectedSize.value) {
      return false
    }
    return true
  })
})

function isExactMatchedBom(bom) {
  const colorOk = !selectedColor.value || bom.colorName === selectedColor.value
  const sizeOk = !selectedSize.value || bom.sizeName === selectedSize.value
  return Boolean((bom.colorName || bom.sizeName) && colorOk && sizeOk)
}

function selectColorOption(color) {
  selectedColor.value = selectedColor.value === color ? '' : color
}

function selectSizeOption(size) {
  selectedSize.value = selectedSize.value === size ? '' : size
}

function clearSkuSelection() {
  selectedColor.value = ''
  selectedSize.value = ''
}

async function openDetail(record) {
  drawerTitle.value = `商品详情 · ${record.number || ''}`
  drawerVisible.value = true
  detailLoading.value = true
  detail.value = null
  activeImageIndex.value = 0
  selectedColor.value = ''
  selectedSize.value = ''
  try {
    detail.value = await fetchLocalProductDetail({ kdId: record.kdId })
  } catch (e) {
    Message.error('加载商品详情失败: ' + (e.message || '网络异常'))
  } finally {
    detailLoading.value = false
  }
}

const tableWrapRef = ref(null)
const tableBodyHeight = ref(400)
let tableResizeObserver = null

function measureTableHeight() {
  const el = tableWrapRef.value
  if (!el) {
    return
  }
  // 预留表头（约 40px）和横向滚动条空间，避免表格总高超出容器把滚动条裁掉
  tableBodyHeight.value = Math.max(1, el.clientHeight - 48)
}

onMounted(() => {
  if (route.query?.search) {
    query.search = String(route.query.search).trim()
  }
  loadCategories()
  loadProducts()
  loadSyncStatus()
  loadRoutings()
  loadBoms()
  nextTick(() => {
    measureTableHeight()
    if (window.ResizeObserver && tableWrapRef.value) {
      tableResizeObserver = new ResizeObserver(() => measureTableHeight())
      tableResizeObserver.observe(tableWrapRef.value)
    }
  })
})

watch(() => route.query.search, (newSearch) => {
  if (newSearch !== undefined) {
    query.search = String(newSearch || '').trim()
    handleSearch()
  }
})

onBeforeUnmount(() => {
  if (tableResizeObserver) {
    tableResizeObserver.disconnect()
  }
})
</script>

<style scoped>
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



/* 标题 + 数量 */
.list-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
  white-space: nowrap;
}
.list-count {
  font-size: 12px;
  color: var(--color-text-3);
  white-space: nowrap;
}

/* 一体化内嵌搜索栏（完全融入无割裂感） */
.search-composite {
  display: inline-flex;
  align-items: center;
  height: 32px;
  width: 440px;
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

/* 下拉框彻底去边框、去底色、去阴影，保持充足宽度完整显示文字 */
.search-composite :deep(.composite-select) {
  flex: 0 0 auto;
}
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
  text-overflow: clip !important;
}
.search-composite :deep(.composite-select .arco-select-view-suffix) {
  color: var(--color-text-4) !important;
  font-size: 12px !important;
}

/* 分割竖线：极淡、精致 */
.search-composite .composite-divider {
  width: 1px;
  height: 14px;
  background: var(--color-border-2, #e5e6eb);
  flex: 0 0 1px;
  margin: 0 6px 0 2px;
}

/* 搜索图标：紧跟分割线 */
.search-composite .search-ico {
  color: var(--color-text-4, #86909c);
  font-size: 14px;
  flex: 0 0 14px;
  margin-right: 6px;
  pointer-events: none;
}

/* 输入框：透明无框，完全自适应充满右侧 */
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

/* 清空按钮 */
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

/* 一体化同步按钮（内部融合同步时间状态） */
.btn-sync-unified {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  padding: 0 5px 0 13px;
  border: 1px solid rgb(var(--primary-6));
  border-radius: 8px;
  background: rgb(var(--primary-6));
  color: #ffffff;
  font-size: 13px;
  cursor: pointer;
  box-shadow: 0 1px 2px rgba(var(--primary-6), 0.18);
  transition: background 0.18s ease, border-color 0.18s ease, transform 0.1s ease, box-shadow 0.18s ease;
  white-space: nowrap;
}
.btn-sync-unified:hover:not(:disabled) {
  background: rgb(var(--primary-7));
  border-color: rgb(var(--primary-7));
  box-shadow: 0 2px 6px rgba(var(--primary-6), 0.25);
}
.btn-sync-unified:active:not(:disabled) {
  transform: scale(0.98);
}
.btn-sync-unified:disabled {
  opacity: 0.7;
  cursor: not-allowed;
  padding-right: 13px;
}
.sync-action-part {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-weight: 600;
}
.sync-action-part .sync-ico {
  font-size: 14px;
}
.sync-time-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 24px;
  padding: 0 8px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.18);
  color: #ffffff;
  font-size: 12px;
  font-weight: 500;
  line-height: 1;
}
.sync-live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 0 2px rgba(52, 211, 153, 0.28);
  flex-shrink: 0;
}
.sync-live-dot.is-idle {
  background: #cbd5e1;
  box-shadow: none;
}

.archive {
  display: flex;
  gap: 0;
  align-items: stretch;
  height: 100%;
  min-height: 0;
  overflow: hidden;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 10px;
}

.category-panel {
  width: 216px;
  flex: none;
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: transparent;
  border-right: 1px solid var(--color-border-2);
  padding: 14px 10px;
}

.panel-head {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
  padding: 0 6px 10px;
  border-bottom: 1px solid var(--color-border-2);
  margin-bottom: 8px;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.category-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 12px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--color-text-2);
  font-size: 13px;
  font-weight: 500;
  text-align: left;
  cursor: pointer;
  transition: all 0.15s ease;
}

.category-item:hover {
  background: var(--color-fill-2);
  color: var(--color-text-1);
}

.category-item.active {
  background: rgb(var(--primary-1));
  color: rgb(var(--primary-6));
  font-weight: 600;
}

.category-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.category-count {
  font-size: 12px;
  color: var(--color-text-4);
}

.category-empty {
  padding: 18px 8px;
  font-size: 12px;
  color: var(--color-text-4);
  text-align: center;
  line-height: 1.6;
}

.product-main {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: transparent;
  padding: 16px;
}

.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.list-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
}

.list-sub {
  font-size: 12px;
  color: var(--color-text-4);
}

.data-table {
  border-radius: 4px;
}

.table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

/* ============= 卡片视图模式样式 ============= */
.view-switch :deep(.arco-radio-button-content) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.loading-wrap,
.empty-wrap {
  flex: 1;
  min-height: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.product-grid {
  --card-ink: #0f172a;
  --card-ink-2: #334155;
  --card-ink-3: #64748b;
  --card-line: #dbe1ea;

  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  grid-auto-rows: max-content;
  gap: 12px;
  align-content: start;
  padding: 4px;
}

.product-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  border-radius: 10px;
  border: 1px solid var(--card-line);
  background: var(--color-bg-2);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
  transition: box-shadow 0.16s ease, border-color 0.16s ease;
  cursor: pointer;
}
.product-card:hover {
  border-color: #b9c4d4;
  box-shadow: 0 6px 18px -8px rgba(15, 23, 42, 0.28);
}

.pcard-main {
  display: flex;
  gap: 12px;
  padding: 12px 13px 10px;
  min-width: 0;
}

.pcard-thumb {
  position: relative;
  flex: none;
  width: 74px;
  height: 74px;
  border-radius: 7px;
  background: #f4f6fa;
  border: 1px solid #e8edf4;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}
.pcard-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.28s ease;
}
.product-card:hover .pcard-image {
  transform: scale(1.05);
}
.pcard-thumb-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.pcard-thumb-empty .placeholder-icon {
  font-size: 22px;
  color: var(--card-ink-3);
  opacity: 0.45;
}
.pcard-img-count {
  position: absolute;
  left: 3px;
  bottom: 3px;
  padding: 0 4px;
  border-radius: 3px;
  font-size: 9.5px;
  font-weight: 600;
  line-height: 14px;
  color: #fff;
  background: rgba(15, 23, 42, 0.72);
}

.pcard-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.pcard-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.pcard-no {
  font-size: 11px;
  font-weight: 600;
  color: var(--card-ink-2);
  letter-spacing: 0.02em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.pcard-status {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  font-weight: 600;
  line-height: 16px;
}
.pcard-status::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.status-on {
  color: #15803d;
}
.status-off {
  color: #64748b;
}

.pcard-name {
  font-size: 15px;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: -0.01em;
  color: var(--card-ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pcard-sub {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  font-size: 12.5px;
  color: var(--card-ink-3);
}
.pcard-spec {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.pcard-unit {
  flex: none;
  font-weight: 500;
  color: var(--card-ink-2);
}
.pcard-unit::before {
  content: '·';
  margin-right: 6px;
  color: #cbd5e1;
  font-weight: 400;
}

.pcard-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 4px;
}
.status-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  font-weight: 600;
  line-height: 16px;
  cursor: pointer;
}
.status-chip::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.status-chip:hover {
  text-decoration: underline;
  text-underline-offset: 2px;
}
.chip-has {
  color: #15803d;
}
.chip-wait {
  color: #b45309;
}
.chip-na {
  color: #64748b;
  font-weight: 500;
  cursor: default;
}
.chip-na:hover {
  text-decoration: none;
}

.pcard-foot {
  margin-top: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 0 8px 8px 13px;
}
.pcard-kind {
  font-size: 11px;
  font-weight: 600;
  color: var(--card-ink-3);
}
.pcard-kind.kind-garment { color: #536b91; }
.pcard-kind.kind-semi { color: #5b7a68; }
.pcard-kind.kind-material { color: #8a765a; }
.pcard-foot-actions {
  display: flex;
  align-items: center;
  gap: 2px;
}
.pcard-cta.arco-btn-text {
  height: 26px;
  padding: 0 8px;
  border-radius: 6px;
  font-size: 12.5px;
  font-weight: 700;
  color: rgb(var(--primary-6));
}
.pcard-cta.arco-btn-text:hover {
  background: rgb(var(--primary-1));
  color: rgb(var(--primary-6));
}
.pcard-cta.is-alt.arco-btn-text {
  color: var(--card-ink-2);
  font-weight: 600;
}
.pcard-cta.is-alt.arco-btn-text:hover {
  background: #f1f5f9;
  color: var(--card-ink);
}
.pcard-cta .cta-arrow {
  margin-left: 2px;
  font-size: 13px;
  opacity: 0.7;
  transition: transform 0.16s ease, opacity 0.16s ease;
}
.pcard-cta:hover .cta-arrow {
  transform: translateX(2px);
  opacity: 1;
}
.product-thumb {
  background: var(--color-fill-2);
}

.product-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-carousel-wrap {
  position: relative;
  width: 38px;
  height: 38px;
  margin: 0 auto;
  border-radius: 6px;
  overflow: hidden;
}

.thumb-carousel {
  width: 38px;
  height: 38px;
}

.thumb-count-badge {
  position: absolute;
  right: 1px;
  bottom: 1px;
  min-width: 14px;
  height: 14px;
  padding: 0 3px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.72);
  color: #fff;
  font-size: 10px;
  line-height: 14px;
  text-align: center;
  pointer-events: none;
  z-index: 2;
}

.product-gallery {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.gallery-main-box {
  width: 140px;
  height: 140px;
  border-radius: 8px;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.current-color-badge {
  font-size: 11px;
  color: rgb(var(--primary-6));
  background: rgb(var(--primary-1));
  padding: 1px 8px;
  border-radius: 10px;
  font-weight: 500;
}

.thumb-empty {
  width: 36px;
  height: 36px;
  margin: 0 auto;
  border-radius: 6px;
  background: var(--color-fill-2);
  color: var(--color-text-4);
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.mono {
  font-family: monospace, SFMono-Regular, Consolas;
}

.bold {
  font-weight: 600;
}

.text-muted {
  color: var(--color-text-4);
}

.loading-box {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 240px;
}

.drawer-body {
  padding-bottom: 8px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
  margin: 4px 0 12px;
  padding-left: 8px;
  border-left: 3px solid rgb(var(--primary-6));
}

.section-title.second {
  margin-top: 24px;
}

.sku-selector-box {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sku-selector-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.sku-selector-label {
  font-size: 12px;
  color: var(--color-text-3);
  flex: none;
}

.sku-selector-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.sku-chip-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px 3px 4px;
  border-radius: 6px;
  border: 1.5px solid var(--color-border-2);
  background: var(--color-bg-2);
  color: var(--color-text-1);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.15s ease;

  &.size-chip {
    padding: 4px 12px;
    min-width: 40px;
    justify-content: center;
  }

  &:hover {
    border-color: rgb(var(--primary-4));
    background: rgb(var(--primary-1));
  }

  &.active {
    border-color: rgb(var(--primary-6));
    background: rgb(var(--primary-1));
    color: rgb(var(--primary-6));
    font-weight: 600;
    box-shadow: 0 2px 6px rgba(var(--primary-6), 0.16);
  }
}

.sku-chip-thumb {
  width: 22px;
  height: 22px;
  border-radius: 4px;
  object-fit: cover;
  display: block;
}

.product-overview {
  display: flex;
  gap: 16px;
  padding: 12px;
  margin-bottom: 16px;
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  background: var(--color-fill-1);
}

.overview-image {
  width: 140px;
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.detail-image {
  object-fit: contain;
  display: block;
}

.image-placeholder {
  font-size: 12px;
  color: var(--color-text-3);
}

.overview-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
}

.overview-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.overview-code {
  font-size: 13px;
  color: var(--color-text-3);
}

.overview-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.aux-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 14px 16px;
}

.aux-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.aux-label {
  width: 72px;
  flex: none;
  font-size: 13px;
  color: var(--color-text-3);
}

.sku-image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 14px 16px;
}

.sku-image-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.sku-image-thumb {
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  object-fit: cover;
}

.sku-image-label {
  font-size: 12px;
  color: var(--color-text-2);
}

.prod-routing-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.prod-kind-box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.kind-tag {
  font-weight: 500;
}

.tag-no-routing {
  display: inline-block;
  padding: 2px 8px;
  font-size: 12px;
  color: var(--color-text-4);
  background: var(--color-fill-2);
  border-radius: 4px;
}

/* 彻底防折行：固定列左右内边距紧凑化 */
:deep(.arco-table-td.arco-table-col-fixed-right .arco-table-cell),
:deep(.arco-table-th.arco-table-col-fixed-right .arco-table-cell) {
  padding-left: 6px !important;
  padding-right: 6px !important;
  overflow: visible !important;
}

.action-cell {
  display: flex !important;
  flex-direction: row !important;
  flex-wrap: nowrap !important;
  align-items: center !important;
  justify-content: center !important;
  gap: 8px !important;
  white-space: nowrap !important;
}

.action-cell :deep(.arco-btn) {
  padding: 0 4px !important;
  flex-shrink: 0 !important;
}

/* 重置筛选按钮 */
.btn-reset-blend {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  font-size: 12px;
  color: var(--color-text-3);
  background: var(--color-fill-2);
  border: none;
  border-radius: 4px;
  cursor: pointer;
  margin-left: 6px;
  transition: all 0.15s ease;
}
.btn-reset-blend:hover {
  background: var(--color-fill-3);
  color: rgb(var(--primary-6));
}

/* 顶部形态胶囊群 */
.list-title-wrap {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.kind-capsule-group {
  display: flex;
  align-items: center;
  gap: 6px;
  background: var(--color-fill-1);
  padding: 3px;
  border-radius: 8px;
  border: 1px solid var(--color-border-2);
}

.kind-capsule {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  font-size: 12px;
  border-radius: 6px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--color-text-3);
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.kind-capsule:hover {
  color: var(--color-text-1);
  background: var(--color-fill-2);
}

.kind-capsule.active {
  background: #ffffff;
  color: rgb(var(--primary-6));
  font-weight: 600;
  border-color: var(--color-border-2);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}

.kind-capsule.capsule-garment.active {
  color: rgb(var(--arcoblue-6));
}

.kind-capsule.capsule-mat.active {
  color: rgb(var(--orange-6));
}

.kind-capsule.capsule-srv.active {
  color: rgb(var(--purple-6));
}

.attr-pill {
  font-size: 11px;
  padding: 0 4px;
}

.bom-status-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
</style>
