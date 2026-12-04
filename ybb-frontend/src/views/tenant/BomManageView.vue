<template>
  <PageLayout>
    <div class="bom-container">
      <!-- Tab 1: 金蝶云星辰 BOM 列表 -->
      <div v-if="activeTab === 'kingdee'" class="tab-content">
        <div class="toolbar-ux">
          <div class="toolbar-left">
            <h3 class="list-title">金蝶 BOM 源数据</h3>
            <span class="list-count">{{ kdTotal }} 项</span>

            <div class="search-composite">
              <a-select
                v-model="kdQuery.enable"
                class="composite-select"
                placeholder="全部状态"
                allow-clear
                :bordered="false"
                style="width: 112px; flex: 0 0 112px;"
                @change="fetchKdList"
              >
                <a-option value="1">已启用</a-option>
                <a-option value="0">已禁用</a-option>
              </a-select>
              <div class="composite-divider"></div>
              <icon-search class="search-ico" />
              <input
                v-model="kdQuery.search"
                class="composite-input"
                placeholder="搜索 BOM 编码 / 父件商品编码或名称..."
                @keyup.enter="fetchKdList"
              />
              <button
                v-if="kdQuery.search"
                class="search-clear"
                type="button"
                @click="kdQuery.search = ''; fetchKdList()"
              >×</button>
            </div>
            <a-button type="primary" @click="fetchKdList">查询</a-button>
            <a-button @click="resetKdFilter">重置</a-button>
          </div>

          <div class="toolbar-right">
            <!-- 数据源滑动分段切换器 -->
            <div class="segmented-switch" role="tablist" aria-label="数据源切换">
              <div
                class="segmented-thumb"
                :style="{ transform: activeTab === 'kingdee' ? 'translateX(100%)' : 'translateX(0)' }"
              ></div>
              <button
                type="button"
                role="tab"
                :aria-selected="activeTab === 'local'"
                class="segmented-item"
                :class="{ 'is-active': activeTab === 'local' }"
                @click="activeTab = 'local'; handleTabChange('local')"
              >
                <icon-storage class="seg-ico" />
                <span>本地 MES 配方库</span>
              </button>
              <button
                type="button"
                role="tab"
                :aria-selected="activeTab === 'kingdee'"
                class="segmented-item"
                :class="{ 'is-active': activeTab === 'kingdee' }"
                @click="activeTab = 'kingdee'; handleTabChange('kingdee')"
              >
                <icon-cloud class="seg-ico" />
                <span>金蝶云 BOM 源数据</span>
              </button>
            </div>

            <a-button size="small" @click="openProductQueryModal">
              <template #icon><icon-filter /></template>成衣反查
            </a-button>
            <a-button type="primary" size="small" :loading="syncBatchLoading" @click="handleBatchSync">
              <template #icon><icon-sync /></template>一键增量同步全部
            </a-button>
          </div>
        </div>

        <a-table
          :data="kdRows"
          :loading="kdLoading"
          :pagination="false"
          row-key="id"
          :scroll="{ x: 1320, y: '100%' }"
          class="data-table kd-bom-table"
        >
          <template #columns>
            <a-table-column title="序号" :width="70" align="center">
              <template #cell="{ rowIndex }">
                <span class="text-muted">{{ (kdQuery.page - 1) * kdQuery.pageSize + rowIndex + 1 }}</span>
              </template>
            </a-table-column>
            <a-table-column title="BOM 编码" :width="160">
              <template #cell="{ record }">
                <span class="mono bold">{{ record.number }}</span>
              </template>
            </a-table-column>
            <a-table-column title="父件成衣编码" :width="180">
              <template #cell="{ record }">
                <span class="mono">{{ record.product_number || record.productNumber || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="父件成衣名称" :width="180">
              <template #cell="{ record }">
                <span>{{ record.product_name || record.productName || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="成衣规格" :width="130" align="center">
              <template #cell="{ record }">
                <a-space size="4">
                  <a-tag v-if="resolveProductColor(record)" color="orangered" size="small">
                    {{ resolveProductColor(record) }}
                  </a-tag>
                  <a-tag v-if="resolveProductSize(record)" color="purple" size="small">
                    {{ resolveProductSize(record) }}
                  </a-tag>
                  <span v-if="!resolveProductColor(record) && !resolveProductSize(record)" class="text-muted">-</span>
                </a-space>
              </template>
            </a-table-column>
            <a-table-column title="单位" :width="80" align="center">
              <template #cell="{ record }">
                <a-tag size="small">{{ record.product_unit_name || record.productUnitName || '件' }}</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="版本" :width="85" align="center">
              <template #cell="{ record }">
                <a-tag color="blue" size="small">{{ formatVersion(record.version, 'v1.0') }}</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="成品率" :width="90" align="right">
              <template #cell="{ record }">
                <span>{{ record.yield != null ? record.yield + '%' : '100%' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="状态" :width="90" align="center">
              <template #cell="{ record }">
                <a-tag v-if="record.enable === '1' || record.enable === 1" color="green" size="small">已启用</a-tag>
                <a-tag v-else color="gray" size="small">已禁用</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="金蝶修改时间" :width="160">
              <template #cell="{ record }">
                <span class="text-muted">{{ record.modify_time || record.modifyTime || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="MES 同步状态" :width="160" align="center">
              <template #cell="{ record }">
                <a-tooltip v-if="record.syncStatus === 'OUTDATED'" content="金蝶端已发生用料或版本更新，本地 MES 为旧版，建议重新同步">
                  <a-tag color="orange" size="small" style="font-weight: 600; cursor: pointer;">
                    <template #icon><icon-sync /></template>待更新 (金蝶有改动)
                  </a-tag>
                </a-tooltip>
                <a-tag v-else-if="record.syncStatus === 'UP_TO_DATE'" color="green" size="small">
                  <template #icon><icon-check-circle-fill /></template>已同步 (最新)
                </a-tag>
                <a-tag v-else color="gray" size="small">
                  未同步至 MES
                </a-tag>
              </template>
            </a-table-column>
            <a-table-column title="操作" :width="230" align="center" fixed="right">
              <template #cell="{ record }">
                <div class="op-wrap"><a-space size="4">
                  <a-button type="text" size="mini" @click="viewKdDetail(record)">
                    <template #icon><icon-eye /></template>明细
                  </a-button>
                  <a-button
                    type="text"
                    size="mini"
                    :status="record.syncStatus === 'OUTDATED' ? 'warning' : 'success'"
                    :loading="record._syncing"
                    @click="syncSingleBom(record)"
                  >
                    <template #icon>
                      <icon-sync v-if="record.syncStatus === 'OUTDATED'" />
                      <icon-import v-else />
                    </template>
                    {{ record.syncStatus === 'OUTDATED' ? '更新' : (record.syncStatus === 'UP_TO_DATE' ? '重同步' : '同步') }}
                  </a-button>
                </a-space></div>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>

      <!-- Tab 2: 本地 MES BOM 列表 (修复列宽重叠、穿透与删余截断) -->
      <div v-else-if="activeTab === 'local'" class="tab-content">
        <div class="toolbar-ux">
          <div class="toolbar-left">
            <h3 class="list-title">本地 MES 配方库</h3>
            <span class="list-count">{{ localTotal }} 项</span>

            <div class="search-composite" style="width: 300px;">
              <icon-search class="search-ico" style="margin-left: 10px;" />
              <input
                v-model="localQuery.search"
                class="composite-input"
                placeholder="搜索 BOM 编码 / 商品编码或名称..."
                @keyup.enter="fetchLocalList"
              />
              <button
                v-if="localQuery.search"
                class="search-clear"
                type="button"
                @click="localQuery.search = ''; fetchLocalList()"
              >×</button>
            </div>
            <a-button type="primary" @click="fetchLocalList">查询</a-button>
            <a-button @click="resetLocalFilter">重置</a-button>
          </div>

          <div class="toolbar-right">
            <!-- 数据源滑动分段切换器 -->
            <div class="segmented-switch" role="tablist" aria-label="数据源切换">
              <div
                class="segmented-thumb"
                :style="{ transform: activeTab === 'kingdee' ? 'translateX(100%)' : 'translateX(0)' }"
              ></div>
              <button
                type="button"
                role="tab"
                :aria-selected="activeTab === 'local'"
                class="segmented-item"
                :class="{ 'is-active': activeTab === 'local' }"
                @click="activeTab = 'local'; handleTabChange('local')"
              >
                <icon-storage class="seg-ico" />
                <span>本地 MES 配方库</span>
              </button>
              <button
                type="button"
                role="tab"
                :aria-selected="activeTab === 'kingdee'"
                class="segmented-item"
                :class="{ 'is-active': activeTab === 'kingdee' }"
                @click="activeTab = 'kingdee'; handleTabChange('kingdee')"
              >
                <icon-cloud class="seg-ico" />
                <span>金蝶云 BOM 源数据</span>
              </button>
            </div>
          </div>
        </div>

        <!-- 内容区次级头部：将 3 档视图切换下放至此，彻底避免顶部拥挤 -->
        <div class="bom-local-subhead">
          <span class="subhead-info">
            {{ localViewMode === 'card' ? '款式卡片视图' : (localViewMode === 'tree' ? '多级树形结构视图' : '平铺明细列表') }} · 共 {{ localTotal }} 项配方
          </span>
          <div class="segmented-switch segmented-switch-3" role="tablist" aria-label="BOM视图切换">
            <div
              class="segmented-thumb segmented-thumb-3"
              :style="{
                transform:
                  localViewMode === 'tree'
                    ? 'translateX(100%)'
                    : localViewMode === 'flat'
                      ? 'translateX(200%)'
                      : 'translateX(0)'
              }"
            ></div>
            <button
              type="button"
              role="tab"
              :aria-selected="localViewMode === 'card'"
              class="segmented-item"
              :class="{ 'is-active': localViewMode === 'card' }"
              @click="localViewMode = 'card'; fetchLocalList()"
            >
              <icon-apps class="seg-ico" />
              <span>款式卡片</span>
            </button>
            <button
              type="button"
              role="tab"
              :aria-selected="localViewMode === 'tree'"
              class="segmented-item"
              :class="{ 'is-active': localViewMode === 'tree' }"
              @click="localViewMode = 'tree'; fetchLocalList()"
            >
              <icon-mind-mapping class="seg-ico" />
              <span>多级树形结构</span>
            </button>
            <button
              type="button"
              role="tab"
              :aria-selected="localViewMode === 'flat'"
              class="segmented-item"
              :class="{ 'is-active': localViewMode === 'flat' }"
              @click="localViewMode = 'flat'; fetchLocalList()"
            >
              <icon-list class="seg-ico" />
              <span>平铺列表</span>
            </button>
          </div>
        </div>

        <!-- 树形视图模式：左树右明细，简单直观 -->
        <div v-if="localViewMode === 'tree'" class="bom-tree-workspace">
          <!-- 左侧：BOM 血缘结构树 -->
          <aside class="bom-tree-aside">
            <div class="tree-aside-head">
              <div class="tree-aside-title">
                <span>BOM 结构树</span>
                <span class="tree-aside-sub">{{ localRows.length }} 套主配方</span>
              </div>
              <div class="tree-aside-actions">
                <a-button type="text" size="mini" @click="expandAllTree(true)">全展</a-button>
                <a-button type="text" size="mini" @click="expandAllTree(false)">全收</a-button>
              </div>
            </div>
            <div class="tree-aside-body">
              <a-spin :loading="localLoading" style="width: 100%; min-height: 160px;">
                <a-empty v-if="!localLoading && !bomTreeData.length" description="暂无 BOM 结构数据" />
                <a-tree
                  v-else
                  ref="bomTreeRef"
                  v-model:selected-keys="selectedTreeKeys"
                  v-model:expanded-keys="expandedTreeKeys"
                  :data="bomTreeData"
                  :show-line="true"
                  block-node
                  @select="handleTreeSelect"
                >
                  <template #title="nodeData">
                    <div class="tree-node-row">
                      <span class="tree-node-icon">{{ getTreeNodeIcon(nodeData.raw?.bomType) }}</span>
                      <span class="tree-node-name" :title="nodeData.raw?.productName || nodeData.raw?.number">
                        {{ nodeData.raw?.productName || nodeData.raw?.productNumber || nodeData.raw?.number }}
                      </span>
                      <a-tag
                        v-if="nodeData.raw?.colorName || nodeData.raw?.sizeName"
                        size="small"
                        color="orangered"
                        class="tree-node-spec"
                      >
                        {{ [nodeData.raw?.colorName, nodeData.raw?.sizeName].filter(Boolean).join('/') }}
                      </a-tag>
                      <span v-if="nodeData.raw?.bomType === 'MATERIAL'" class="tree-node-qty">
                        {{ nodeData.raw?.number }} {{ nodeData.raw?.productUnitName || '' }}
                      </span>
                      <span v-else class="tree-node-code mono">
                        {{ nodeData.raw?.number }}
                      </span>
                    </div>
                  </template>
                </a-tree>
              </a-spin>
            </div>
          </aside>

          <!-- 右侧：当前选中节点详情与直属用料明细 -->
          <section class="bom-tree-detail">
            <a-empty v-if="!selectedTreeNode" description="请在左侧选择任意层级的 BOM 或原料节点" style="margin-top: 80px;" />

            <!-- 选中：外购原材料/辅料叶子节点 -->
            <template v-else-if="selectedTreeNode.bomType === 'MATERIAL'">
              <div class="detail-hero-card">
                <div class="detail-hero-info">
                  <div class="detail-hero-badges">
                    <a-tag color="green" size="small">外购原辅料</a-tag>
                    <span class="mono detail-code">{{ selectedTreeNode.productNumber }}</span>
                  </div>
                  <h3 class="detail-hero-title">{{ selectedTreeNode.productName }}</h3>
                  <div class="detail-hero-meta">
                    <span>用量定额：<strong>{{ selectedTreeNode.number }}</strong> {{ selectedTreeNode.productUnitName || '件' }}</span>
                    <span v-if="selectedTreeNode.parentProductNumber">所属上级：{{ selectedTreeNode.parentProductNumber }}</span>
                  </div>
                </div>
                <div class="detail-hero-actions">
                  <a-tag color="gray">采购件 · 无需工艺路线</a-tag>
                </div>
              </div>
            </template>

            <!-- 选中：成衣 / 半成品 / 裁片 BOM 节点 -->
            <template v-else>
              <div class="detail-hero-card">
                <div class="detail-hero-thumb">
                  <a-image
                    v-if="treePanelImage"
                    :src="treePanelImage"
                    width="68"
                    height="68"
                    fit="cover"
                    style="border-radius: 8px; border: 1px solid var(--color-border-2);"
                  />
                  <div v-else class="detail-thumb-empty">
                    {{ getTreeNodeIcon(selectedTreeNode.bomType) }}
                  </div>
                </div>
                <div class="detail-hero-info">
                  <div class="detail-hero-badges">
                    <a-tag v-if="selectedTreeNode.bomType === 'CUT_PIECE'" color="cyan" size="small">裁片 BOM</a-tag>
                    <a-tag v-else-if="selectedTreeNode.bomType === 'SEMI_FINISHED'" color="orange" size="small">半成品 BOM</a-tag>
                    <a-tag v-else color="arcoblue" size="small">成衣成品 BOM</a-tag>
                    <span class="mono detail-code">{{ selectedTreeNode.number }}</span>
                    <a-tag color="blue" size="small">{{ formatVersion(selectedTreeNode.version, 'v1.0') }}</a-tag>
                    <a-tag v-if="selectedTreeNode.colorName" color="orangered" size="small">{{ selectedTreeNode.colorName }}</a-tag>
                    <a-tag v-if="selectedTreeNode.sizeName" color="purple" size="small">{{ selectedTreeNode.sizeName }}</a-tag>
                  </div>
                  <h3 class="detail-hero-title">
                    {{ selectedTreeNode.productName || selectedTreeNode.productNumber }}
                    <span class="mono detail-prod-no">({{ selectedTreeNode.productNumber }})</span>
                  </h3>
                  <div class="detail-hero-meta">
                    <span>单位：{{ selectedTreeNode.productUnitName || '件' }}</span>
                    <span>成品率：{{ selectedTreeNode.yield ? selectedTreeNode.yield + '%' : '100%' }}</span>
                    <span>
                      状态：
                      <a-tag v-if="selectedTreeNode.enable === 1" color="green" size="small">正常</a-tag>
                      <a-tag v-else color="gray" size="small">停用</a-tag>
                    </span>
                    <span v-if="selectedTreeNode.routingName">
                      工艺路线：<a-tag color="green" size="small">{{ selectedTreeNode.routingName }}</a-tag>
                    </span>
                  </div>
                </div>
                <div class="detail-hero-actions">
                  <a-button type="primary" size="small" @click="openBomCard(selectedTreeNode)">
                    <template #icon><icon-eye /></template>完整BOM卡片
                  </a-button>
                  <a-popconfirm
                    content="确定要删除本地该 BOM 配方及对应物料明细吗？"
                    type="warning"
                    @ok="handleDeleteLocal(selectedTreeNode)"
                  >
                    <a-button type="outline" status="danger" size="small">
                      <template #icon><icon-delete /></template>删除
                    </a-button>
                  </a-popconfirm>
                </div>
              </div>

              <div class="detail-sub-card">
                <div class="detail-sub-head">
                  <span class="sub-head-title">直属子件用料清单</span>
                  <span class="sub-head-count">共 {{ treePanelItems.length }} 项</span>
                </div>
                <a-table
                  :data="treePanelItems"
                  :loading="treePanelLoading"
                  :pagination="false"
                  row-key="id"
                  size="small"
                  class="sub-items-table"
                >
                  <template #columns>
                    <a-table-column title="序号" :width="60" align="center">
                      <template #cell="{ rowIndex }">{{ rowIndex + 1 }}</template>
                    </a-table-column>
                    <a-table-column title="子件编码" data-index="materialNumber" :width="160">
                      <template #cell="{ record }">
                        <span class="mono bold">{{ record.materialNumber }}</span>
                      </template>
                    </a-table-column>
                    <a-table-column title="子件名称" data-index="materialName" :min-width="180" />
                    <a-table-column title="规格/属性" data-index="auxPropName" :width="130" align="center">
                      <template #cell="{ record }">
                        <a-tag v-if="record.auxPropName" color="orangered" size="small">{{ record.auxPropName }}</a-tag>
                        <span v-else class="text-muted">-</span>
                      </template>
                    </a-table-column>
                    <a-table-column title="标准用量" :width="120" align="right">
                      <template #cell="{ record }">
                        <span class="mono bold">{{ formatItemDosage(record) }}</span>
                      </template>
                    </a-table-column>
                    <a-table-column title="单位" data-index="materialUnitName" :width="80" align="center">
                      <template #cell="{ record }">
                        <a-tag size="small">{{ record.materialUnitName || '件' }}</a-tag>
                      </template>
                    </a-table-column>
                    <a-table-column title="损耗率" :width="90" align="right">
                      <template #cell="{ record }">
                        <span>{{ record.lossRate != null ? record.lossRate + '%' : '0%' }}</span>
                      </template>
                    </a-table-column>
                  </template>
                </a-table>
              </div>
            </template>
          </section>
        </div>

        <!-- 卡片视图模式 (按成衣款式成套展示 BOM) -->
        <div v-else-if="localViewMode === 'card'" class="bom-card-workspace">
          <div v-if="localLoading" class="loading-wrap">
            <a-spin :size="32" tip="加载本地配方库中..." />
          </div>

          <div v-else-if="localRows.length === 0" class="empty-wrap">
            <a-empty description="当前暂无匹配的 BOM 配方" />
          </div>

          <div v-else class="bom-grid">
            <div
              v-for="b in localRows"
              :key="b.id"
              class="bom-style-card"
              :class="{
                'card-garment': b.bomType === 'GARMENT' || !b.bomType,
                'card-semi': b.bomType === 'SEMI_FINISHED',
                'card-cut': b.bomType === 'CUT_PIECE'
              }"
              @click="openBomCard(b)"
            >
              <div class="bcard-main">
                <!-- 缩略图 -->
                <div class="bcard-thumb">
                  <img
                    v-if="getBomThumb(b)"
                    :src="getBomThumb(b)"
                    :alt="b.productName"
                    class="bcard-image"
                    loading="lazy"
                    @error="(e) => e.target.style.display = 'none'"
                  />
                  <div v-else class="bcard-thumb-empty">
                    <icon-skin v-if="b.bomType !== 'CUT_PIECE'" class="placeholder-icon" />
                    <icon-layers v-else class="placeholder-icon" />
                  </div>
                </div>

                <!-- 信息 -->
                <div class="bcard-info">
                  <div class="bcard-head">
                    <span class="bcard-head-left">
                      <span class="bcard-no mono" :title="b.number">{{ b.number }}</span>
                      <span class="bcard-ver mono" :title="`版本 ${formatVersion(b.version, 'v1.0')}`">
                        {{ formatVersion(b.version, 'v1.0') }}
                      </span>
                    </span>
                    <span
                      class="bcard-status"
                      :class="b.enable === 1 ? 'status-enabled' : 'status-disabled'"
                    >
                      {{ b.enable === 1 ? '已启用' : '已禁用' }}
                    </span>
                  </div>

                  <div class="bcard-product-name" :title="b.productName || b.name">
                    {{ b.productName || b.name || '未命名产品' }}
                  </div>

                  <div class="bcard-product-sub">
                    <span class="bcard-product-no mono" :title="b.productNumber || '-'">
                      {{ b.productNumber || '-' }}
                    </span>
                    <span v-if="b.colorName || b.sizeName" class="bcard-sku-pill">
                      {{ [b.colorName, b.sizeName].filter(Boolean).join(' / ') }}
                    </span>
                  </div>

                  <!-- 配方指标 -->
                  <div class="bcard-metrics">
                    <span class="metric">
                      <em>成品率</em>
                      <b>{{ b.yield != null ? b.yield + '%' : '100%' }}</b>
                    </span>
                    <span class="metric">
                      <em>单位</em>
                      <b>{{ b.productUnitName || '件' }}</b>
                    </span>
                    <span class="metric">
                      <em>子料数</em>
                      <b class="highlight">{{ (b.itemCount != null ? b.itemCount : (b.children ? b.children.length : '-')) }} 项</b>
                    </span>
                  </div>
                </div>
              </div>

              <!-- 底部操作 -->
              <div class="bcard-foot" @click.stop>
                <span class="bcard-type">
                  {{ b.bomType === 'CUT_PIECE' ? '裁片 BOM' : (b.bomType === 'SEMI_FINISHED' ? '半成品 BOM' : '成衣成品 BOM') }}
                </span>
                <div class="bcard-foot-actions">
                  <a-button type="text" size="small" class="bcard-cta" @click="openBomCard(b)">
                    <template #icon><icon-idcard /></template>
                    <span>查看配方卡片</span>
                    <icon-right class="cta-arrow" />
                  </a-button>
                  <a-popconfirm content="确定要删除本地该 BOM 配方吗？" @ok="handleDeleteLocal(b)">
                    <a-button type="text" status="danger" size="small" class="bcard-del">
                      <template #icon><icon-delete /></template>
                    </a-button>
                  </a-popconfirm>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 平铺列表模式：保留完整分页表格 -->
        <a-table
          v-else
          :data="localRows"
          :loading="localLoading"
          :pagination="false"
          row-key="id"
          :scroll="{ x: 1720, y: '100%' }"
          class="data-table local-bom-table"
        >
          <template #columns>
            <a-table-column title="ID" data-index="id" :width="70" align="center">
              <template #cell="{ record }">
                <span v-if="record.bomType === 'MATERIAL'" class="text-muted">子料</span>
                <span v-else>{{ record.id }}</span>
              </template>
            </a-table-column>
            <a-table-column title="物料层级/类型" :width="130" align="center">
              <template #cell="{ record }">
                <a-tag v-if="record.bomType === 'MATERIAL'" color="green" size="small">
                  外购原辅料
                </a-tag>
                <a-tag v-else-if="record.bomType === 'CUT_PIECE'" color="cyan" size="small">
                  裁片 BOM
                </a-tag>
                <a-tag v-else-if="record.bomType === 'SEMI_FINISHED'" color="orange" size="small">
                  半成品 BOM
                </a-tag>
                <a-tag v-else color="arcoblue" size="small">
                  成衣成品 BOM
                </a-tag>
              </template>
            </a-table-column>
            <a-table-column title="BOM 编码" data-index="number" :width="160">
              <template #cell="{ record }">
                <span v-if="record.bomType === 'MATERIAL'" class="text-muted mono">{{ record.number }}</span>
                <span
                  v-else
                  class="mono bold bom-name"
                  @mouseenter="handlePeekEnter(record, $event)"
                  @mouseleave="schedulePeekHide"
                >{{ record.number }}</span>
              </template>
            </a-table-column>
            <a-table-column title="父件物料编码" data-index="productNumber" :width="160">
              <template #cell="{ record }">
                <span class="mono">{{ record.productNumber || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="父件物料名称" :width="160">
              <template #cell="{ record }">
                <span>{{ record.productName || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="规格 / 属性" :width="130" align="center">
              <template #cell="{ record }">
                <a-space size="4">
                  <a-tag v-if="record.colorName" color="orangered" size="small">{{ record.colorName }}</a-tag>
                  <a-tag v-if="record.sizeName" color="purple" size="small">{{ record.sizeName }}</a-tag>
                  <span v-if="!record.colorName && !record.sizeName" class="text-muted">-</span>
                </a-space>
              </template>
            </a-table-column>
            <a-table-column title="单位" data-index="productUnitName" :width="70" align="center">
              <template #cell="{ record }">
                <a-tag size="small">{{ record.productUnitName || '件' }}</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="版本" data-index="version" :width="80" align="center">
              <template #cell="{ record }">
                <span v-if="record.bomType === 'MATERIAL'" class="text-muted">-</span>
                <a-tag v-else color="arcoblue" size="small">{{ formatVersion(record.version, 'v1.0') }}</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="成品率" data-index="yield" :width="80" align="right">
              <template #cell="{ record }">
                <span v-if="record.bomType === 'MATERIAL'" class="text-muted">-</span>
                <span v-else>{{ record.yield ? record.yield + '%' : '100%' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="状态" :width="80" align="center">
              <template #cell="{ record }">
                <span v-if="record.bomType === 'MATERIAL'" class="text-muted">-</span>
                <a-tag v-else-if="record.enable === 1" color="green" size="small">正常</a-tag>
                <a-tag v-else color="gray" size="small">停用</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="最后同步时间" data-index="syncTime" :width="170" align="center">
              <template #cell="{ record }">
                <span v-if="record.bomType === 'MATERIAL'" class="text-muted">-</span>
                <span v-else class="text-muted mono nowrap">{{ formatTime(record.syncTime) }}</span>
              </template>
            </a-table-column>
            <a-table-column title="操作" :width="130" align="center" fixed="right">
              <template #cell="{ record }">
                <span v-if="record.bomType === 'MATERIAL'" class="text-muted" style="font-size: 12px;">外购子料</span>
                <div v-else class="op-actions">
                  <a-button type="text" size="mini" @click="openBomCard(record)">
                    <template #icon><icon-eye /></template>明细
                  </a-button>
                  <a-popconfirm
                    content="确定要删除本地该 BOM 配方及对应物料明细吗？"
                    type="warning"
                    @ok="handleDeleteLocal(record)"
                  >
                    <a-button type="text" status="danger" size="mini">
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

    <template #footer>
      <a-pagination
        v-if="activeTab === 'kingdee'"
        :total="kdTotal"
        :current="kdQuery.page"
        :page-size="kdQuery.pageSize"
        :page-size-options="[10, 20, 50, 100]"
        show-total
        show-page-size
        @change="handleKdPageChange"
        @page-size-change="handleKdPageSizeChange"
      />
      <a-pagination
        v-else-if="activeTab === 'local' && (localViewMode === 'flat' || localViewMode === 'card')"
        :total="localTotal"
        :current="localQuery.page"
        :page-size="localQuery.pageSize"
        :page-size-options="[10, 12, 20, 50, 100]"
        show-total
        show-page-size
        @change="handleLocalPageChange"
        @page-size-change="handleLocalPageSizeChange"
      />
    </template>

    <!-- BOM 用料明细 Drawer (金蝶 / 本地通用明细抽屉) -->
    <a-drawer
      v-model:visible="drawerVisible"
      :title="drawerTitle"
      width="780px"
      :footer="false"
      unmount-on-close
    >
      <div v-if="detailLoading" class="loading-box">
        <a-spin tip="正在拉取 BOM 完整用料清单..." />
      </div>
      <div v-else class="drawer-body">
        <a-descriptions :column="2" bordered size="medium" title="BOM 主单信息" style="margin-bottom: 20px;">
          <a-descriptions-item label="BOM 单号">
            <span class="mono bold">{{ currentBom?.number }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="父件成衣款号">
            <span class="mono">{{ currentBom?.product_number || currentBom?.productNumber || '-' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="成衣名称">
            <span>{{ currentBom?.product_name || currentBom?.productName || '-' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="成衣规格">
            <a-space size="4">
              <a-tag v-if="resolveProductColor(currentBom)" color="orangered" size="small">
                颜色: {{ resolveProductColor(currentBom) }}
              </a-tag>
              <a-tag v-if="resolveProductSize(currentBom)" color="purple" size="small">
                尺码: {{ resolveProductSize(currentBom) }}
              </a-tag>
              <span v-if="!resolveProductColor(currentBom) && !resolveProductSize(currentBom)" class="text-muted">通用规格 (无辅助属性)</span>
            </a-space>
          </a-descriptions-item>
          <a-descriptions-item label="计量单位">
            <span>{{ currentBom?.product_unit_name || currentBom?.productUnitName || '件' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="BOM 版本">
            <a-tag color="arcoblue" size="small">{{ formatVersion(currentBom?.version, 'v1.0') }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="成品率">
            <span>{{ currentBom?.yield != null ? currentBom?.yield : 100 }}%</span>
          </a-descriptions-item>
        </a-descriptions>

        <div class="detail-table-header">
          <div class="table-title">用料清单明细</div>
          <a-radio-group v-if="multiLevelTreeList.length" v-model="detailViewMode" type="button" size="mini">
            <a-radio value="tree">
              <icon-mind-mapping style="margin-right: 2px;" />多级物料展开树 ({{ countAllTreeNodes(multiLevelTreeList) }})
            </a-radio>
            <a-radio value="flat">
              <icon-list style="margin-right: 2px;" />单层直接子件 ({{ detailItems.length }})
            </a-radio>
          </a-radio-group>
          <a-tag v-else color="cyan" size="small">直接子件 ({{ detailItems.length }})</a-tag>
        </div>

        <!-- 视图 A: 多级递归物料展开树 (成衣 -> 半成品 -> 裁片 -> 外购面辅料) -->
        <a-table
          v-if="detailViewMode === 'tree' && multiLevelTreeList.length"
          :data="multiLevelTreeList"
          :pagination="false"
          row-key="materialNumber"
          :scroll="{ x: 800 }"
          size="small"
          bordered
          class="multi-level-bom-table"
        >
          <template #columns>
            <a-table-column title="物料层级与名称" :width="240">
              <template #cell="{ record }">
                <div style="display: inline-flex; align-items: center; gap: 6px;">
                  <a-tag v-if="record.nodeType === 'FINISHED'" color="arcoblue" size="mini">L{{ record.level }} 成衣</a-tag>
                  <a-tag v-else-if="record.nodeType === 'SEMI_FINISHED'" color="orange" size="mini">L{{ record.level }} 半成品</a-tag>
                  <a-tag v-else-if="record.nodeType === 'CUT_PIECE'" color="cyan" size="mini">L{{ record.level }} 裁片</a-tag>
                  <a-tag v-else-if="record.nodeType === 'ACCESSORY'" color="gray" size="mini">L{{ record.level }} 辅料</a-tag>
                  <a-tag v-else color="green" size="mini">L{{ record.level }} 原料</a-tag>
                  <span class="bold">{{ record.materialName }}</span>
                </div>
                <div class="mono text-muted" style="font-size: 11px; margin-top: 2px;">{{ record.materialNumber }}</div>
              </template>
            </a-table-column>
            <a-table-column title="规格 / 属性" :width="110" align="center">
              <template #cell="{ record }">
                <span v-if="record.colorName || record.sizeName">
                  {{ [record.colorName, record.sizeName].filter(Boolean).join(' / ') }}
                </span>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>
            <a-table-column title="单件定额" :width="100" align="center">
              <template #cell="{ record }">
                <span class="bold mono">{{ record.dosage }}</span>
                <span class="text-muted" style="margin-left: 2px;">{{ record.unitName || '' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="损耗率" :width="75" align="center">
              <template #cell="{ record }">
                <span>{{ record.scrap ? record.scrap + '%' : '0%' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="用料位置" :width="90" align="center">
              <template #cell="{ record }">
                <span>{{ record.machinepos || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="下级配方/路线" :width="160">
              <template #cell="{ record }">
                <div v-if="record.bomNumber" class="mono" style="font-size: 11px; color: #165dff;">
                  配方: {{ record.bomNumber }}
                </div>
                <div v-if="record.routingName" style="font-size: 11px; color: #00b42a;">
                  工艺: {{ record.routingName }}
                </div>
                <span v-if="!record.bomNumber && !record.routingName" class="text-muted" style="font-size: 11px;">
                  采购入库无需加工
                </span>
              </template>
            </a-table-column>
          </template>
        </a-table>

        <!-- 视图 B: 单层直接用料明细表 -->
        <a-table
          v-else
          :data="detailItems"
          :pagination="false"
          row-key="id"
          :scroll="{ x: 720 }"
          size="small"
          bordered
        >
          <template #columns>
            <a-table-column title="项次" :width="70" align="center">
              <template #cell="{ record, rowIndex }">
                <span>{{ record.seq != null ? record.seq : rowIndex + 1 }}</span>
              </template>
            </a-table-column>
            <a-table-column title="子件物料编码" :width="150">
              <template #cell="{ record }">
                <span class="mono">{{ record.material_number || record.materialNumber || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="子件物料名称" :width="160">
              <template #cell="{ record }">
                <span>{{ record.material_name || record.materialName || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="颜色" :width="100" align="center">
              <template #cell="{ record }">
                <a-tag v-if="resolveColor(record)" color="orangered" size="small">
                  {{ resolveColor(record) }}
                </a-tag>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>
            <a-table-column title="尺码" :width="90" align="center">
              <template #cell="{ record }">
                <a-tag v-if="resolveSize(record)" color="purple" size="small">
                  {{ resolveSize(record) }}
                </a-tag>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>
            <a-table-column title="单位" :width="80" align="center">
              <template #cell="{ record }">
                <span>{{ record.material_unit_name || record.materialUnitName || record.material_unit_id || record.materialUnitId || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="用量 (分子/分母)" :width="160" align="center">
              <template #cell="{ record }">
                <span class="mono bold" style="color: var(--accent-primary);">
                  {{ record.dosage_numerator != null ? record.dosage_numerator : record.dosageNumerator != null ? record.dosageNumerator : 1 }}
                  /
                  {{ record.dosage_denominator != null ? record.dosage_denominator : record.dosageDenominator != null ? record.dosageDenominator : 1 }}
                </span>
                <span v-if="formatDosageCalc(record)" class="text-muted" style="margin-left: 4px; font-size: 11px;">
                  ({{ formatDosageCalc(record) }})
                </span>
              </template>
            </a-table-column>
            <a-table-column title="损耗率" :width="90" align="right">
              <template #cell="{ record }">
                <span>{{ (record.scrap != null ? record.scrap : 0) + '%' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="位号 / 用料部位" :width="130" align="center">
              <template #cell="{ record }">
                <span>{{ record.machinepos || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="规格型号" :width="120" align="center">
              <template #cell="{ record }">
                <span class="text-muted">{{ record.model || '-' }}</span>
              </template>
            </a-table-column>
            <a-table-column title="备注" :width="120" align="center">
              <template #cell="{ record }">
                <span class="text-muted">{{ record.material_remark || record.materialRemark || '-' }}</span>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>
    </a-drawer>

    <!-- 款式反查 BOM 弹窗 -->
    <a-modal
      v-model:visible="productModalVisible"
      title="按成衣产品反查金蝶关联 BOM"
      width="720px"
      :footer="false"
      unmount-on-close
    >
      <div class="product-query-box">
        <a-form layout="inline" style="margin-bottom: 16px;">
          <a-form-item label="成衣物料 ID / 编码">
            <a-input
              v-model="productQueryMaterialId"
              placeholder="输入金蝶父件物料 ID"
              style="width: 280px;"
              @press-enter="handleProductQuery"
            />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" :loading="productQueryLoading" @click="handleProductQuery">
              反查
            </a-button>
          </a-form-item>
        </a-form>

        <a-table
          :data="productQueryResults"
          :loading="productQueryLoading"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #columns>
            <a-table-column title="BOM 单号" data-index="number">
              <template #cell="{ record }">
                <span class="mono bold">{{ record.number }}</span>
              </template>
            </a-table-column>
            <a-table-column title="版本" data-index="version" :width="80" align="center" />
            <a-table-column title="金蝶内码 ID" data-index="id" :width="200" align="center">
              <template #cell="{ record }">
                <span class="mono nowrap">{{ record.id }}</span>
              </template>
            </a-table-column>
            <a-table-column title="操作" :width="100" align="center" fixed="right">
              <template #cell="{ record }">
                <a-button type="text" size="small" @click="syncSingleBom(record)">
                  同步至MES
                </a-button>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>
    </a-modal>

    <!-- 工艺路线详情总览大卡：100% 沿用 BOM 明细大卡视觉与实体工单规范 -->
    <Teleport to="body">
      <transition name="peek-fade">
        <div v-if="routingDrawerVisible" class="bom-card-layer" @click.self="routingDrawerVisible = false">
          <article class="bom-card routing-card">
            <!-- 经典深绿刺绣织唛顶栏 -->
            <div class="woven">
              <div class="brand"><span class="mark"></span> YBB · MES &nbsp;/&nbsp; 工艺路线流转看板</div>
              <div class="right">
                <span class="label-type"><i></i> 工艺路线 · 标准工步</span>
                <button class="close" type="button" aria-label="关闭" @click="routingDrawerVisible = false">×</button>
              </div>
            </div>

            <!-- 待核验警告提示条 (若有) -->
            <div v-if="currentRoutingBom?.routingStatus === 'NEED_REVIEW'" class="bom-card-alert-banner">
              <div class="bcab-left">
                <icon-exclamation-circle-fill class="bcab-icon" />
                <span class="bcab-text">
                  <b>BOM 版本更新提示：</b>该成衣配方已由金蝶云同步新版本（{{ formatVersion(currentRoutingBom?.version) }}），生产工艺工序与工价可能发生变动，请技术科及时核验！
                </span>
              </div>
              <a-button size="mini" type="primary" status="success" :loading="confirmReviewLoading" @click="handleConfirmReviewed">
                确认工序无误
              </a-button>
            </div>

            <!-- 卡片主体滚动区 -->
            <div class="bom-card-main-scroll">
              <div v-if="routingLoading" class="loading-box" style="padding: 60px; text-align: center;">
                <a-spin tip="正在加载工艺路线与工序流程..." />
              </div>
              <template v-else>
                <!-- 头部：成衣身份与右上角操作 -->
                <div class="card-head">
                  <div class="garment-mark">
                    <img v-if="currentRoutingImage" :src="currentRoutingImage" class="garment-img" alt="商品图片" />
                    <span v-else v-html="TEE_SVG"></span>
                  </div>
                  <div class="head-main">
                    <div class="head-row1">
                      <span class="bom-no mono">{{ currentRoutingBom?.number }}</span>
                      <span v-if="currentRoutingBom?.version" class="ver-tag">{{ formatVersion(currentRoutingBom?.version) }}</span>
                      <span v-if="currentRoutingBom?.colorName" class="size-chip" style="color: #c0392b; background: #fff1f0; border-color: #ffa39e;">{{ currentRoutingBom?.colorName }}</span>
                      <span v-if="currentRoutingBom?.sizeName" class="size-chip">{{ currentRoutingBom?.sizeName }}</span>
                      <span class="status-tag bound">
                        <span class="dot"></span>{{ currentRoutingDetail?.routing ? '已配置路线' : '未绑定' }}
                      </span>
                    </div>
                    <div class="product-name">{{ currentRoutingBom?.productName || currentRoutingBom?.product_name || '-' }}</div>
                    <div class="sub-line">
                      <span>款号 <span class="mono">{{ currentRoutingBom?.productNumber || '-' }}</span></span>
                      <span class="sep">|</span>
                      <span>关联路线 <b style="color: var(--sage-700);">{{ currentRoutingDetail?.routing?.routingName || '标准缝制流水' }}</b></span>
                      <span v-if="currentRoutingDetail?.routing?.routingCode" class="mono">({{ currentRoutingDetail?.routing?.routingCode }})</span>
                    </div>
                  </div>
                  <div class="head-side">
                    <div class="hs-label">工艺路线 · {{ currentRoutingDetail?.routing?.routingName || '标准缝制流水' }}</div>
                    <div class="hs-bar">
                      <i v-for="c in currentRoutingCatStats" :key="c.name" :style="{ flex: c.count, background: c.color }"></i>
                    </div>
                    <div class="hs-legend" style="margin-bottom: 6px;">
                      <span>{{ currentRoutingCatStats.map(c => `${c.name} ${c.count}`).join(' · ') }}</span>
                      <b>共 {{ currentRoutingSteps.length }} 道</b>
                    </div>
                    <a-button
                      v-if="currentRoutingDetail?.routing"
                      type="primary"
                      size="mini"
                      class="rm-edit-btn"
                      @click="$router.push({ path: '/app/master/routing/studio', query: { routingId: currentRoutingDetail?.routing?.id } })"
                    >
                      <template #icon><icon-edit /></template>前往设计中心编辑
                    </a-button>
                    <a-button
                      v-else
                      type="primary"
                      status="success"
                      size="mini"
                      :loading="createStdLoading"
                      @click="handleCreateStandardRouting"
                    >
                      一键初始化专属路线
                    </a-button>
                  </div>
                </div>

                <div class="stitch-divider"></div>

                <!-- 指标区：100% 对齐图 3 的平铺 metrics -->
                <div class="metrics" style="grid-template-columns: repeat(4, 1fr);">
                  <div class="metric">
                    <div class="k">工艺总道数</div>
                    <div class="v mono">{{ currentRoutingSteps.length }}<span class="unit">道</span></div>
                    <div class="k" style="margin-top: 3px; font-size: 10px;">裁剪 {{ countByCat('裁剪') }} · 缝制 {{ countByCat('缝制') }} · 包装 {{ countByCat('包装') }}</div>
                  </div>
                  <div class="metric">
                    <div class="k">标准工时合计</div>
                    <div class="v mono">{{ calcTotalHour }}<span class="unit">秒</span></div>
                    <div class="k" style="margin-top: 3px; font-size: 10px;">约 {{ (calcTotalHour / 60).toFixed(1) }} 分钟 / 件</div>
                  </div>
                  <div class="metric" v-if="canViewPrice">
                    <div class="k">计件总工价</div>
                    <div class="v mono" style="color: #b45309;">¥ {{ calcTotalPrice }}</div>
                    <div class="k" style="margin-top: 3px; font-size: 10px;">单件标准计件工价</div>
                  </div>
                  <div class="metric">
                    <div class="k">关键质控点 (QC)</div>
                    <div class="v mono" style="color: #dc2626;">{{ qcPointCount }}<span class="unit">处</span></div>
                    <div class="k" style="margin-top: 3px; font-size: 10px;">{{ qcPointCount > 0 ? '重点质量监控工序' : '未设置专检' }}</div>
                  </div>
                </div>

                <div class="stitch-divider"></div>

                <!-- 看板主体区 -->
                <div class="block-pad">
                  <div class="block-title-row">
                    <div class="btr-left">
                      <h4 class="btr-title">工艺路线</h4>
                      <div class="cat-capsules-inline">
                        <span
                          v-for="c in currentRoutingCatStats"
                          :key="c.name"
                          class="cat-dot-tag"
                          :style="{ color: c.color, background: c.bg }"
                        >
                          ● {{ c.name }} {{ c.count }} 道
                        </span>
                      </div>
                    </div>
                    <div class="sum-chips">
                      <a-radio-group v-model="routingViewMode" type="button" size="mini">
                        <a-radio value="topology"><icon-apps style="margin-right: 3px;" />工段拓扑流转</a-radio>
                        <a-radio value="table"><icon-list style="margin-right: 3px;" />本款工艺明细表</a-radio>
                      </a-radio-group>
                    </div>
                  </div>

                  <!-- 视图 1: 工段拓扑流转 (与图 2 一模一样的通透原生卡片) -->
                  <div v-if="routingViewMode === 'topology'">
                    <div v-if="!currentRoutingSteps.length" class="card-empty-routing">
                      <div class="cer-badge">⚠️ 尚未配置工艺路线</div>
                      <div class="cer-title">该成衣配方暂无生产工艺工序</div>
                      <div class="cer-desc">未配置工艺路线的成衣配方不可用于车间排产与工票派发。</div>
                      <div class="cer-actions">
                        <a-button type="primary" status="success" size="small" :loading="createStdLoading" @click="handleCreateStandardRouting">
                          一键初始化专属路线
                        </a-button>
                      </div>
                    </div>
                    <div v-else class="stage-topology-wrapper">
                      <div class="stage-col-grid">
                        <div
                          v-for="(col, colIdx) in routingStageColumns"
                          :key="col.catName"
                          class="stage-col-panel"
                          :style="{ borderTopColor: col.color }"
                        >
                          <!-- 工段头部标签 -->
                          <div class="scp-header" :style="{ background: col.bg, color: col.color }">
                            <span class="scp-icon">{{ col.icon }}</span>
                            <span class="scp-name">{{ col.catName }}工段</span>
                            <span class="scp-meta">{{ col.steps.length }}道 · {{ col.totalSec }}s</span>
                          </div>

                          <!-- 工段内部工序节点 -->
                          <div class="scp-nodes">
                            <template v-for="(seg, segIdx) in col.segments" :key="segIdx">
                              <!-- 并行分支组 -->
                              <div v-if="seg.isParallel" class="stage-parallel-box">
                                <div class="spb-tag">⚡ 并行分支 ({{ seg.branches?.length || 2 }} 条独立支路同步执行)</div>
                                <div class="spb-branches-row">
                                  <div
                                    v-for="(branch, bIdx) in seg.branches"
                                    :key="bIdx"
                                    class="spb-branch-col"
                                  >
                                    <div class="spb-branch-badge">{{ branch.title }} · {{ branch.steps.length }}道工序</div>
                                    <div class="spb-branch-steps">
                                      <template v-for="(step, sIdx) in branch.steps" :key="step.uid">
                                        <div
                                          class="stage-node-item is-in-parallel"
                                          :class="[catClassOf(step), { 'is-qc': Number(step.isQcPoint) === 1 }]"
                                        >
                                          <div class="sni-header">
                                            <span class="sni-seq">{{ step.displaySeq }}</span>
                                            <span v-if="Number(step.isQcPoint) === 1" class="sni-qc">QC</span>
                                          </div>
                                          <div class="sni-name" :title="step.stepName">{{ step.stepName }}</div>
                                          <div class="sni-meta">
                                            <span class="sni-time">{{ peekNum(step.stdManHour) }}s</span>
                                            <span v-if="canViewPrice" class="sni-price">¥{{ peekPrice(step.piecePrice) }}</span>
                                          </div>
                                        </div>
                                        <div v-if="sIdx < branch.steps.length - 1" class="spb-step-arrow">
                                          <span class="down-arrow">↓</span>
                                        </div>
                                      </template>
                                    </div>
                                  </div>
                                </div>
                                <div v-if="segIdx < col.segments.length - 1" class="sni-inner-arrow">
                                  <span class="down-arrow">↓ 汇流</span>
                                </div>
                              </div>

                              <!-- 顺序单步节点 -->
                              <div v-else class="stage-single-step">
                                <div
                                  class="stage-node-item"
                                  :class="[catClassOf(seg.steps[0]), { 'is-qc': Number(seg.steps[0].isQcPoint) === 1 }]"
                                >
                                  <div class="sni-header">
                                    <span class="sni-seq">{{ seg.steps[0].displaySeq }}</span>
                                    <span v-if="Number(seg.steps[0].isQcPoint) === 1" class="sni-qc">QC</span>
                                  </div>
                                  <div class="sni-name" :title="seg.steps[0].stepName">{{ seg.steps[0].stepName }}</div>
                                  <div class="sni-meta">
                                    <span class="sni-time">{{ peekNum(seg.steps[0].stdManHour) }}s</span>
                                    <span v-if="canViewPrice" class="sni-price">¥{{ peekPrice(seg.steps[0].piecePrice) }}</span>
                                  </div>
                                </div>
                                <div v-if="segIdx < col.segments.length - 1" class="sni-inner-arrow">
                                  <span class="down-arrow">↓</span>
                                </div>
                              </div>
                            </template>
                          </div>

                          <!-- 列间箭头 -->
                          <div v-if="colIdx < routingStageColumns.length - 1" class="scp-col-bridge">
                            <div class="bridge-arrow">→</div>
                          </div>
                        </div>
                      </div>

                      <!-- 旁路直达通道 (若有) -->
                      <div v-if="hasDirectBypass" class="bypass-route-bar">
                        <span class="bypass-badge">★ 旁路直达通道</span>
                        <span class="bypass-desc">裁床拉布与配料剪裁完成后，部分配套辅件免缝纫直接进入【包装终检工段】</span>
                      </div>
                    </div>
                  </div>

                  <!-- 视图 2: 规范整齐的本款工艺明细表 -->
                  <div v-else class="subs-table-wrap" style="max-height: 420px;">
                    <table class="subs-table">
                      <thead>
                        <tr>
                          <th style="width:50px" class="center">序号</th>
                          <th style="width:85px" class="center">工艺大类</th>
                          <th style="width:115px">工步编码</th>
                          <th style="width:170px">工序 / 工步名称</th>
                          <th style="min-width:220px">本款工艺说明 / SOP指导</th>
                          <th style="width:90px" class="center">标准工时</th>
                          <th v-if="canViewPrice" style="width:100px" class="center">计件工价</th>
                          <th style="width:70px" class="center">质控点</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr v-for="(s, i) in currentRoutingSteps" :key="s.id || i">
                          <td class="center mono bold">{{ s.stepSeq != null ? s.stepSeq : (i + 1) }}</td>
                          <td class="center">
                            <span class="stage-chip" :class="catClassOfName(inferCategoryName(s))" style="padding: 2px 8px; font-size: 10.5px;">{{ inferCategoryName(s) }}</span>
                          </td>
                          <td class="mono">{{ s.stepCode }}</td>
                          <td class="bold">{{ s.stepName }}</td>
                          <td class="instruction-td">
                            <div v-if="s.remark" class="instruction-text" :title="s.remark">
                              {{ s.remark }}
                            </div>
                            <div v-if="Number(s.isQcPoint) === 1" class="qc-badge-list">
                              <template v-if="s.qcItemCodes">
                                <span v-for="c in s.qcItemCodes.split(',').filter(Boolean)" :key="c" class="qc-item-sub-tag">
                                  {{ resolveQcItemName(c) }}
                                </span>
                              </template>
                              <span v-else class="qc-default-tag">工段关键质控</span>
                            </div>
                            <span v-if="!s.remark && Number(s.isQcPoint) !== 1" class="muted">-</span>
                          </td>
                          <td class="center mono">{{ s.stdManHour }} 秒</td>
                          <td v-if="canViewPrice" class="qty" style="color: #b45309;">¥ {{ Number(s.piecePrice || 0).toFixed(4) }}</td>
                          <td class="center">
                            <span v-if="Number(s.isQcPoint) === 1" class="sni-qc">QC</span>
                            <span v-else class="muted">-</span>
                          </td>
                        </tr>
                        <tr v-if="!currentRoutingSteps.length">
                          <td :colspan="canViewPrice ? 8 : 7" class="center muted">暂无工序</td>
                        </tr>
                      </tbody>
                    </table>
                  </div>
                </div>
              </template>
            </div>

            <!-- 卡片页脚 -->
            <div class="card-foot">
              <div class="sync"><i></i> 成衣 BOM · 物料装配与生产工艺流转</div>
              <div class="formula">全流程工艺路线拓扑看板 <span class="arrow">→</span></div>
            </div>
          </article>
        </div>
      </transition>
    </Teleport>

    <!-- 弹窗 1: 工序字典配置 (全局工序库管理 - 大视域高质感，像素级对齐，图标可选) -->
    <a-modal
      v-model:visible="processDictModalVisible"
      title="制衣工艺与工序库管理 (全局主数据)"
      :width="1180"
      class="process-dict-modal"
      :footer="false"
      unmount-on-close
    >
      <div class="process-dict-container">
        <!-- 左侧: 工艺大类导航面板 (优雅徽标 + 图标支持，无粗糙 Emoji) -->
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
            <!-- 全部分类项 -->
            <div
              class="category-nav-item"
              :class="{ active: selectedCategoryId === null }"
              @click="handleSelectCategory('all')"
            >
              <div class="cat-left">
                <div class="cat-icon-badge badge-all">
                  <icon-apps />
                </div>
                <span class="cat-name">全部工序</span>
              </div>
              <a-tag size="small" :color="selectedCategoryId === null ? 'arcoblue' : 'gray'">
                {{ processTableData.length }}
              </a-tag>
            </div>

            <!-- 各大类分类项 -->
            <div
              v-for="cat in categoryList"
              :key="cat.id"
              class="category-nav-item"
              :class="{ active: selectedCategoryId === cat.id }"
              @click="handleSelectCategory(cat.id)"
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
              type="outline"
              size="small"
              long
              :loading="initDictLoading"
              class="preset-btn"
              @click="handleInitDefaultDict"
            >
              <template #icon><icon-sync /></template>一键预置标准制衣工序
            </a-button>
            <div class="preset-tip">包含裁剪、缝制、整烫、包装 8 道标准流水</div>
          </div>
        </div>

        <!-- 右侧: 工序列表与管理主面板 (表头与表体严格像素级 1:1 对齐) -->
        <div class="process-main-content">
          <!-- 顶部指标摘要条 -->
          <div class="process-kpi-bar">
            <div class="kpi-item">
              <span class="kpi-label">当前显示工序</span>
              <span class="kpi-value mono bold">{{ filteredProcessTableData.length }} 道</span>
            </div>
            <a-divider direction="vertical" />
            <div class="kpi-item">
              <span class="kpi-label">基准工时合计</span>
              <span class="kpi-value mono bold" style="color: #165dff;">
                {{ dictTotalHour }} 秒 (~{{ (dictTotalHour / 60).toFixed(1) }}分)
              </span>
            </div>
            <template v-if="canViewPrice">
              <a-divider direction="vertical" />
              <div class="kpi-item">
                <span class="kpi-label">参考计件总价</span>
                <span class="kpi-value mono bold" style="color: #ff5722;">
                  ¥ {{ dictTotalPrice }}
                </span>
              </div>
            </template>
          </div>

          <!-- 工具栏 -->
          <div class="process-toolbar">
            <div class="toolbar-left">
              <a-input-search
                v-model="processSearchText"
                placeholder="搜索工序名称、工序编码..."
                style="width: 280px;"
                size="small"
                allow-clear
              />
              <a-checkbox
                v-model="includeDisabledProcess"
                style="margin-left: 16px;"
                @change="fetchProcesses"
              >
                显示已停用工序
              </a-checkbox>
            </div>
            <div class="toolbar-right">
              <a-button type="primary" size="small" @click="openAddProcessModal">
                <template #icon><icon-plus /></template>新增标准工序
              </a-button>
            </div>
          </div>

          <!-- 工序表格 (工序名称自适应撑满，操作列固定在最右侧，彻底消除右侧空缺) -->
          <a-table
            :data="filteredProcessTableData"
            :loading="processLoading"
            :pagination="false"
            row-key="id"
            size="small"
            bordered
            :scroll="{ x: '100%' }"
            class="process-table"
          >
            <template #columns>
              <a-table-column title="大类" :width="76" align="center">
                <template #cell="{ record }">
                  <a-tag :color="resolveCategoryColor(record.categoryName)" size="small">
                    {{ record.categoryName || '缝制' }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="工序编码" data-index="processCode" :width="110">
                <template #cell="{ record }">
                  <span class="mono code-pill">{{ record.processCode }}</span>
                </template>
              </a-table-column>
              <a-table-column title="工序名称" data-index="processName" :min-width="180">
                <template #cell="{ record }">
                  <span class="bold" style="color: var(--color-text-1);">{{ record.processName }}</span>
                </template>
              </a-table-column>
              <a-table-column title="标准工时" data-index="stdManHour" :width="90" align="right">
                <template #cell="{ record }">
                  <span class="mono">{{ record.stdManHour }} 秒</span>
                </template>
              </a-table-column>
              <a-table-column v-if="canViewPrice" title="参考工价" data-index="piecePrice" :width="90" align="right">
                <template #cell="{ record }">
                  <span class="mono bold" style="color: #ff5722;">¥ {{ Number(record.piecePrice).toFixed(2) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="状态" :width="76" align="center">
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
                    <a-button type="text" size="mini" @click="openEditProcessModal(record)">
                      编辑
                    </a-button>
                    <a-popconfirm
                      content="确定停用或删除此工序吗？"
                      type="warning"
                      @ok="handleDeleteProcess(record.id)"
                    >
                      <a-button type="text" status="danger" size="mini">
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
    </a-modal>

    <!-- 弹窗: 新增/编辑工艺大类表单 (提供专属图标点选，高质感表单) -->
    <a-modal
      v-model:visible="categoryModalVisible"
      :title="categoryForm.id ? '编辑工艺大类' : '新增工艺大类'"
      width="520px"
      @ok="handleSaveCategoryForm"
      :ok-loading="categoryFormSubmitting"
    >
      <a-form :model="categoryForm" layout="vertical" size="small">
        <a-form-item label="大类编码 (英文大写)" required>
          <a-input
            v-model="categoryForm.categoryCode"
            placeholder="如 CUT (裁剪), SEW (缝制), PACK (包装), IRON (整烫)"
          />
        </a-form-item>
        <a-form-item label="大类名称 (中文)" required>
          <a-input
            v-model="categoryForm.categoryName"
            placeholder="如 裁剪车间、车缝流水、后道整烫、终检包装"
          />
        </a-form-item>
        <a-form-item label="选择大类专属图标">
          <div class="icon-selector-grid">
            <div
              v-for="iconItem in availableCategoryIcons"
              :key="iconItem.key"
              class="icon-option"
              :class="{ selected: categoryForm.iconKey === iconItem.key }"
              @click="categoryForm.iconKey = iconItem.key"
            >
              <component :is="iconItem.component" class="icon-glyph" />
              <span class="icon-lbl">{{ iconItem.label }}</span>
            </div>
          </div>
        </a-form-item>
        <a-form-item label="展示排序序号">
          <a-input-number v-model="categoryForm.sortNo" :min="0" style="width: 100%;" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 弹窗 2: 单个工序编辑/新增表单 -->
    <a-modal
      v-model:visible="processEditModalVisible"
      :title="processForm.id ? '编辑工序字典' : '新增标准工序'"
      width="640px"
      @ok="handleSaveProcessForm"
      :ok-loading="processFormSubmitting"
    >
      <a-form :model="processForm" layout="vertical" size="small">
        <a-form-item label="所属工艺大类" required>
          <a-select v-model="processForm.categoryId" placeholder="请选择大类">
            <a-option v-for="cat in categoryList" :key="cat.id" :value="cat.id" :label="cat.categoryName" />
          </a-select>
        </a-form-item>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="工序编码" required>
              <a-input v-model="processForm.processCode" placeholder="如 CUT_MAIN" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="工序名称" required>
              <a-input v-model="processForm.processName" placeholder="如 裁床拉布与主料裁剪" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="参考标准工时(秒)">
              <a-input-number v-model="processForm.stdManHour" :min="0" :precision="0" style="width: 100%;" />
            </a-form-item>
          </a-col>
          <a-col v-if="canViewPrice" :span="12">
            <a-form-item label="参考计件工价(元/件)">
              <a-input-number v-model="processForm.piecePrice" :min="0" :precision="4" :step="0.1" style="width: 100%;">
                <template #prefix>¥</template>
              </a-input-number>
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="启用状态">
          <a-switch v-model="processForm.status" :checked-value="1" :unchecked-value="0" checked-text="启用" unchecked-text="停用" />
        </a-form-item>
        <a-form-item label="排序序号">
          <a-input-number v-model="processForm.sortNo" :min="0" style="width: 100%;" />
        </a-form-item>
        <a-form-item label="备注说明">
          <a-textarea v-model="processForm.remark" placeholder="工艺注意要点或技术要求" :rows="2" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 弹窗 3: 从工序库勾选工序导入当前路线 (支持插入到连线中间) -->
    <a-modal
      v-model:visible="selectProcessModalVisible"
      :title="insertTargetIndex != null ? `在第 ${insertTargetIndex} 道工序处插入新工序` : '从工序库勾选添加工序'"
      width="760px"
      @ok="handleConfirmSelectProcesses"
    >
      <div style="margin-bottom: 12px; display: flex; justify-content: space-between; align-items: center;">
        <a-radio-group v-model="selectModalCategoryFilter" type="button" size="small" @change="fetchCandidateProcesses">
          <a-radio value="all">全部</a-radio>
          <a-radio v-for="cat in categoryList" :key="cat.id" :value="cat.id">{{ cat.categoryName }}</a-radio>
        </a-radio-group>
        <span class="text-muted">已选 {{ selectedProcessKeys.length }} 道工序</span>
      </div>
      <a-table
        :data="candidateProcesses"
        :pagination="false"
        row-key="id"
        v-model:selected-keys="selectedProcessKeys"
        :row-selection="{ type: 'checkbox', showCheckedAll: true }"
        size="small"
        bordered
        :scroll="{ y: 360 }"
      >
        <template #columns>
          <a-table-column title="大类" :width="85" align="center">
            <template #cell="{ record }">
              <a-tag :color="resolveCategoryColor(record.categoryName)" size="small">
                {{ record.categoryName || '缝制' }}
              </a-tag>
            </template>
          </a-table-column>
          <a-table-column title="工序编码" data-index="processCode" :width="120" />
          <a-table-column title="工序名称" data-index="processName" :min-width="160" />
          <a-table-column title="参考工时(秒)" data-index="stdManHour" :width="110" align="right" />
          <a-table-column v-if="canViewPrice" title="参考工价" data-index="piecePrice" :width="100" align="right">
            <template #cell="{ record }">
              <span class="mono bold" style="color: #ff5722;">¥{{ Number(record.piecePrice).toFixed(2) }}</span>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </a-modal>

    <!-- 弹窗 4: 更换已有工艺路线 -->
    <a-modal
      v-model:visible="switchRoutingModalVisible"
      title="更换绑定的工艺路线"
      width="600px"
      @ok="handleConfirmSwitchRouting"
      :ok-loading="switchRoutingLoading"
    >
      <div style="margin-bottom: 16px;">
        为款号 <span class="mono bold">{{ currentRoutingBom?.productNumber }}</span> 选择新的工艺路线：
      </div>
      <a-select v-model="selectedNewRoutingId" placeholder="请选择适用的工艺路线" style="width: 100%;">
        <a-option
          v-for="r in candidateRoutings"
          :key="r.id"
          :value="r.id"
          :label="`${r.routingName} (${r.routingCode || '无编码'})`"
        />
      </a-select>
    </a-modal>

    <!-- 悬浮小卡：鼠标停在 BOM 名称上，一眼看清款式与子料 -->
    <Teleport to="body">
      <transition name="peek-fade">
        <div
          v-if="peekVisible && peekRecord"
          class="bom-mini"
          :class="peekStatusClass(peekRecord)"
          :style="{ left: peekPos.left + 'px', top: peekPos.top + 'px' }"
          @mouseenter="cancelPeekHide"
          @mouseleave="schedulePeekHide"
          @click="openBomCard(peekRecord)"
        >
          <div class="mini-bar"></div>
          <div class="mini-head">
            <div class="garment-mark">
              <img v-if="peekImage" :src="peekImage" class="garment-img" alt="商品图片" />
              <span v-else v-html="TEE_SVG"></span>
            </div>
            <div class="head-main">
              <div class="head-row1">
                <span class="bom-no mono">{{ peekRecord.number }}</span>
                <span class="ver-tag">{{ formatVersion(peekRecord.version, 'v1.0') }}</span>
              </div>
              <div class="product-name">{{ peekRecord.productName || peekRecord.productNumber || '-' }}</div>
              <div class="sub-line">
                <span class="mono">{{ peekRecord.productNumber || '-' }}</span>
                <span class="sep">·</span>
                <span class="status-tag" :class="peekStatusClass(peekRecord)">
                  <span class="dot"></span>{{ peekStatusText(peekRecord) }}
                </span>
              </div>
            </div>
          </div>

          <div class="subs-mini">
            <div class="cap-row">
              <span class="cap">子料构成</span>
              <span class="cnt">{{ peekItems.length }} 项</span>
            </div>
            <div v-if="peekLoading" class="sub-row">
              <span class="nm">读取配方...</span>
            </div>
            <template v-else>
              <div v-for="(it, i) in peekItems.slice(0, 3)" :key="i" class="sub-row">
                <span class="nm">{{ peekItemName(it) }}</span>
                <span class="dots"></span>
                <span class="qt">{{ peekItemDosage(it) }}<em v-if="peekItemUnit(it)">{{ peekItemUnit(it) }}</em></span>
              </div>
              <div v-if="peekItems.length > 3" class="sub-more">
                还有 {{ peekItems.length - 3 }} 项 · {{ peekItemName(peekItems[3]) }}
              </div>
            </template>
          </div>

          <div class="mini-foot">
            <span>成品率 {{ peekYield(peekRecord.yield) }}% · {{ peekRecord.colorName || '通用色' }} / {{ peekRecord.sizeName || '通用码' }}</span>
            <span class="go">查看 BOM 明细 →</span>
          </div>
        </div>
      </transition>
    </Teleport>

    <!-- BOM 明细大卡：用料明细 + 工艺路线同屏展示 -->
    <Teleport to="body">
      <transition name="peek-fade">
        <div v-if="bomCardVisible" class="bom-card-layer" @click.self="bomCardVisible = false">
          <article class="bom-card" :class="bomCardStatusClass">
            <!-- 经典深绿刺绣织唛顶栏 -->
            <div class="woven">
              <div class="brand"><span class="mark"></span> YBB · MES &nbsp;/&nbsp; BOM DETAIL</div>
              <div class="right">
                <span class="label-type"><i></i> {{ bomCardTypeLabel }}</span>
                <button class="close" type="button" aria-label="关闭" @click="bomCardVisible = false">×</button>
              </div>
            </div>

            <!-- 卡片主体滚动区 (支持内部平滑滚动，固定织唛顶栏与卡片页脚) -->
            <div class="bom-card-main-scroll">
              <div class="card-head">
                <div class="garment-mark">
                  <img v-if="bomCardImage" :src="bomCardImage" class="garment-img" alt="商品图片" />
                  <span v-else-if="bomCardIsSemiOrCut" class="card-emoji-mark">{{ bomCardRecord?.bomType === 'CUT_PIECE' ? '✂️' : '🧩' }}</span>
                  <span v-else v-html="TEE_SVG"></span>
                </div>
                <div class="head-main">
                  <div class="head-row1">
                    <span class="bom-no mono">{{ bomCardRecord?.number }}</span>
                    <span class="ver-tag">{{ formatVersion(bomCardRecord?.version, 'v1.0') }}</span>
                    <span class="status-tag" :class="bomCardStatusClass">
                      <span class="dot"></span>{{ bomCardStatusText }}
                    </span>
                  </div>
                  <div class="product-name">{{ bomCardRecord?.productName || '-' }}</div>
                  <div class="sub-line">
                    <span>料号 <span class="mono">{{ bomCardRecord?.productNumber || '-' }}</span></span>
                    <span class="sep">|</span>
                    <span>计量单位 <b>{{ bomCardRecord?.productUnitName || '件' }}</b></span>
                    <span class="sep">|</span>
                    <span>来源 金蝶云 · 已同步</span>
                  </div>
                  <div v-if="bomCardParents.length" class="parent-source-bar">
                    <span class="source-label">上级去向/来源：</span>
                    <span v-for="(p, idx) in bomCardParents" :key="idx" class="source-chip">
                      👕 {{ p.productName }} <span class="mono">({{ p.productNumber }})</span>
                    </span>
                  </div>
                </div>
              </div>

              <div class="stitch-divider"></div>

              <div class="metrics">
                <template v-if="bomCardIsSemiOrCut">
                  <div class="metric">
                    <div class="k">物料层级</div>
                    <div class="v small">{{ bomCardTypeLabel }}</div>
                  </div>
                  <div class="metric">
                    <div class="k">工艺路线</div>
                    <div class="v small">{{ bomCardRecord?.routingName || '待配置' }}</div>
                  </div>
                </template>
                <template v-else>
                  <div class="metric">
                    <div class="k">成衣颜色</div>
                    <div class="v small">
                      <span class="swatch" :style="{ background: bomCardColorHex }"></span>{{ bomCardRecord?.colorName || '通用色' }}
                    </div>
                  </div>
                  <div class="metric">
                    <div class="k">成衣尺码</div>
                    <div class="v"><span class="size-chip">{{ bomCardRecord?.sizeName || '-' }}</span></div>
                  </div>
                </template>
                <div class="metric">
                  <div class="k">成品率</div>
                  <div class="v mono">{{ peekYield(bomCardRecord?.yield) }}<span class="unit">%</span></div>
                </div>
                <div class="metric">
                  <div class="k">穿透原料</div>
                  <div class="v mono">{{ bomCardSummary.materials.length }}<span class="unit">种</span></div>
                </div>
              </div>

              <!-- 用料多视图切换区 -->
              <div class="block-pad">
                <div class="block-title-row">
                  <div class="card-tab-bar">
                    <button
                      type="button"
                      class="card-tab-btn"
                      :class="{ active: bomCardTab === 'tree' }"
                      @click="bomCardTab = 'tree'"
                    >🌳 多级树形拆解 ({{ bomCardFlatTreeRows.length }})</button>
                    <button
                      type="button"
                      class="card-tab-btn"
                      :class="{ active: bomCardTab === 'summary' }"
                      @click="bomCardTab = 'summary'"
                    >🧶 原料与半成品汇总</button>
                    <button
                      type="button"
                      class="card-tab-btn"
                      :class="{ active: bomCardTab === 'direct' }"
                      @click="bomCardTab = 'direct'"
                    >📋 直属分录 ({{ bomCardItems.length }})</button>
                  </div>
                  <div class="sum-chips">
                    <span v-for="(u, i) in bomCardUnitSums" :key="i" class="sum-chip">{{ u }}</span>
                  </div>
                </div>

                <!-- 视图 1：多级树形拆解 -->
                <div v-if="bomCardTab === 'tree'" class="subs-table-wrap">
                  <table class="subs-table">
                    <thead>
                      <tr>
                        <th>层级与物料名称</th>
                        <th style="width:128px">物料编码</th>
                        <th style="width:54px" class="center">单位</th>
                        <th style="width:86px" class="center">本层单耗</th>
                        <th style="width:104px" class="center">折合单件总耗</th>
                        <th style="width:68px" class="center">损耗率</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr v-for="(row, i) in bomCardFlatTreeRows" :key="i">
                        <td>
                          <div class="tree-cell" :style="{ paddingLeft: (row.depth * 18) + 'px' }">
                            <span v-if="row.depth > 0" class="tree-branch-line">└─</span>
                            <span class="tree-badge" :class="'tb-' + row.nodeType">{{ nodeTypeLabel(row.nodeType) }}</span>
                            <span class="tree-mat-name">{{ row.materialName || '-' }}</span>
                          </div>
                        </td>
                        <td class="mono">{{ row.materialNumber || '-' }}</td>
                        <td class="center">{{ row.unitName || '件' }}</td>
                        <td class="center mono">{{ formatNum(row.dosage) }}</td>
                        <td class="center mono bold" style="color: var(--color-primary, #165dff);">
                          {{ formatNum(row.totalDosage) }} {{ row.unitName || '' }}
                        </td>
                        <td class="center">{{ row.scrap != null ? formatNum(row.scrap) + '%' : '0%' }}</td>
                      </tr>
                      <tr v-if="!bomCardFlatTreeRows.length">
                        <td colspan="6" class="center muted">{{ bomCardLoading ? '正在拆解多级结构...' : '暂无下级拆解物料' }}</td>
                      </tr>
                    </tbody>
                  </table>
                </div>

                <!-- 视图 2：原料与半成品总耗汇总 (算料 / 成本视角) -->
                <div v-else-if="bomCardTab === 'summary'" class="summary-grid">
                  <div v-if="bomCardSummary.intermediates.length" class="summary-section">
                    <div class="summary-sec-head">
                      <span>🧩 自制半成品 / 裁片需求（车间流转加工）</span>
                      <span class="sec-count">{{ bomCardSummary.intermediates.length }} 项</span>
                    </div>
                    <table class="subs-table">
                      <thead>
                        <tr>
                          <th>部件名称</th>
                          <th style="width:130px">物料编码</th>
                          <th style="width:88px" class="center">类型</th>
                          <th style="width:110px" class="center">单件需用量</th>
                          <th style="width:60px" class="center">单位</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr v-for="(it, idx) in bomCardSummary.intermediates" :key="idx">
                          <td>{{ it.materialName }}</td>
                          <td class="mono">{{ it.materialNumber }}</td>
                          <td class="center">
                            <span class="tree-badge" :class="'tb-' + it.nodeType">{{ nodeTypeLabel(it.nodeType) }}</span>
                          </td>
                          <td class="center mono bold" style="color: #b45309;">{{ formatNum(it.totalDosage) }}</td>
                          <td class="center">{{ it.unitName || '件' }}</td>
                        </tr>
                      </tbody>
                    </table>
                  </div>

                  <div class="summary-section">
                    <div class="summary-sec-head">
                      <span>🧶 外购原材料 / 辅料总耗（投料与成本算料依据）</span>
                      <span class="sec-count">{{ bomCardSummary.materials.length }} 项</span>
                    </div>
                    <table class="subs-table">
                      <thead>
                        <tr>
                          <th>原材料 / 辅料名称</th>
                          <th style="width:130px">物料编码</th>
                          <th style="width:88px" class="center">属性</th>
                          <th style="width:110px" class="center">折合净耗</th>
                          <th style="width:110px" class="center">含损耗总耗</th>
                          <th style="width:60px" class="center">单位</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr v-for="(m, idx) in bomCardSummary.materials" :key="idx">
                          <td class="bold">{{ m.materialName }}</td>
                          <td class="mono">{{ m.materialNumber }}</td>
                          <td class="center">
                            <span class="tree-badge" :class="'tb-' + m.nodeType">{{ nodeTypeLabel(m.nodeType) }}</span>
                          </td>
                          <td class="center mono">{{ formatNum(m.totalDosage) }}</td>
                          <td class="center mono bold" style="color: #15803d;">{{ formatNum(m.grossDosage) }}</td>
                          <td class="center">{{ m.unitName || '件' }}</td>
                        </tr>
                        <tr v-if="!bomCardSummary.materials.length">
                          <td colspan="6" class="center muted">暂无外购原料消耗记录</td>
                        </tr>
                      </tbody>
                    </table>
                  </div>
                </div>

                <!-- 视图 3：直属单层子料明细 -->
                <div v-else class="subs-table-wrap">
                  <table class="subs-table">
                    <thead>
                      <tr>
                        <th style="width:44px">项次</th>
                        <th style="width:92px">物料编码</th>
                        <th>子料名称</th>
                        <th style="width:72px" class="center">颜色</th>
                        <th style="width:56px" class="center">尺码</th>
                        <th style="width:48px" class="center">单位</th>
                        <th style="width:96px" class="center">基数用量</th>
                        <th style="width:110px" class="center">单件定额</th>
                        <th style="width:72px" class="center">损耗率</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr v-for="(it, i) in bomCardItems" :key="i">
                        <td class="center">{{ it.seq != null ? it.seq : i + 1 }}</td>
                        <td class="mono">{{ it.material_number || it.materialNumber || '-' }}</td>
                        <td>{{ peekItemName(it) }}</td>
                        <td class="center">
                          <template v-if="peekItemColor(it)">
                            <span class="mini-swatch"></span>{{ peekItemColor(it) }}
                          </template>
                          <span v-else class="muted">-</span>
                        </td>
                        <td class="center">{{ peekItemSize(it) || '-' }}</td>
                        <td class="center">{{ peekItemUnit(it) || '-' }}</td>
                        <td class="qty">{{ peekItemDosage(it) }}</td>
                        <td class="center mono bold" style="color: var(--color-primary, #165dff);">{{ peekItemPerPiece(it) }}</td>
                        <td class="center">{{ peekItemScrap(it) }}</td>
                      </tr>
                      <tr v-if="!bomCardItems.length">
                        <td colspan="9" class="center muted">暂无用料分录</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>

            <!-- /bom-card-main-scroll 卡片主体滚动区闭合 -->
            </div>

            <div class="card-foot">
              <div class="sync"><i></i> 金蝶同步 {{ formatTime(bomCardRecord?.syncTime) }}</div>
              <div class="formula">{{ bomCardTypeLabel }} · 树形穿透与算料清单 <span class="arrow">→</span></div>
            </div>
          </article>
        </div>
      </transition>
    </Teleport>
  </PageLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import {
  IconCloud,
  IconStorage,
  IconSearch,
  IconFilter,
  IconSync,
  IconEye,
  IconImport,
  IconDelete,
  IconCheckCircleFill,
  IconExclamationCircleFill,
  IconSettings,
  IconPlus,
  IconArrowUp,
  IconArrowDown,
  IconArrowLeft,
  IconArrowRight,
  IconEdit,
  IconSave,
  IconSwap,
  IconBranch,
  IconApps,
  IconScissor,
  IconTags,
  IconFire,
  IconGift,
  IconCheckCircle,
  IconTool,
  IconSkin,
  IconMindMapping,
  IconList,
  IconRight
} from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchKingdeeBomList,
  fetchKingdeeBomDetail,
  queryKingdeeBomByProduct,
  syncKingdeeBomToMes,
  syncBatchKingdeeBomToMes,
  fetchLocalBomPage,
  fetchLocalBomTree,
  fetchMultiLevelBomTree,
  fetchLocalBomDetail,
  deleteLocalBom,
  fetchCandidateRoutings,
  fetchRoutingDetail,
  bindBomRouting,
  confirmRoutingReviewed,
  createStandardRoutingAndBind,
  fetchProcessCategories,
  saveProcessCategory,
  deleteProcessCategory,
  fetchProcessList,
  saveProcess,
  deleteProcess,
  initDefaultProcess,
  saveRoutingSteps
} from '@/api/bom'
import { fetchQcItems } from '@/api/qc'
import { fetchLocalProductPage, fetchLocalProductDetail } from '@/api/product'
import { authState, canViewPiecePrice } from '@/stores/auth'
import { formatVersion } from '@/utils/format'

// 质检项字典缓存 (用于在工序明细中将编码翻译为质检项名称)
const allQcItemsCache = ref([])
async function loadQcItemsCache() {
  try {
    const res = await fetchQcItems({ pageSize: 100 })
    allQcItemsCache.value = res?.data?.records || res?.records || []
  } catch (e) {
    allQcItemsCache.value = []
  }
}

function resolveQcItemName(code) {
  if (!code) return ''
  const match = allQcItemsCache.value.find(i => i.itemCode === code)
  return match?.itemName || code
}

// 工艺大类 → 样式后缀（模板多处调用，置于顶部确保可用）
const catClassOfName = (name) => {
  if (name === '裁剪') return 'cut'
  if (name === '包装') return 'pack'
  return 'sew'
}

// 计件工价属敏感数据：仅技术科 / IE / 管理层可见，其余岗位不渲染任何工价 UI
const canViewPrice = computed(() => canViewPiecePrice(authState.profile))

const route = useRoute()

// 本地 MES 是主要操作界面，默认打开它；金蝶源数据是辅助对照
const activeTab = ref('local')

// --------------------- Tab 1: 金蝶列表 ---------------------
const kdLoading = ref(false)
const kdRows = ref([])
const kdTotal = ref(0)
const kdQuery = reactive({
  page: 1,
  pageSize: 20,
  search: '',
  enable: ''
})

async function fetchKdList() {
  kdLoading.value = true
  try {
    const res = await fetchKingdeeBomList({
      page: kdQuery.page,
      pageSize: kdQuery.pageSize,
      search: kdQuery.search || undefined,
      enable: kdQuery.enable || undefined
    })
    const data = res?.data || res
    kdRows.value = data?.rows || []
    kdTotal.value = Number(data?.total || data?.count || data?.total_count || data?.totalCount || kdRows.value.length || 0)
  } catch (e) {
    Message.error('拉取金蝶 BOM 列表失败: ' + (e.message || '网络异常'))
  } finally {
    kdLoading.value = false
  }
}

function resetKdFilter() {
  kdQuery.page = 1
  kdQuery.search = ''
  kdQuery.enable = ''
  fetchKdList()
}

function handleKdPageChange(page) {
  kdQuery.page = page
  fetchKdList()
}

function handleKdPageSizeChange(size) {
  kdQuery.pageSize = size
  kdQuery.page = 1
  fetchKdList()
}

// --------------------- Tab 2: 本地 MES 列表 ---------------------
const BOM_VIEW_MODE_KEY = 'ybb_bom_local_view_mode'
const localViewMode = ref(localStorage.getItem(BOM_VIEW_MODE_KEY) || 'tree') // 'card' 款式卡片 | 'tree' 多级树形结构 | 'flat' 平铺列表
const bomThumbCache = reactive(new Map())

function getBomThumb(b) {
  if (!b) return ''
  const id = b.id || b.number
  if (bomThumbCache.has(id)) return bomThumbCache.get(id)
  loadProductImage(b).then(url => {
    bomThumbCache.set(id, url || '')
  }).catch(() => {})
  return ''
}

watch(localViewMode, (mode) => {
  localStorage.setItem(BOM_VIEW_MODE_KEY, mode)
  localQuery.page = 1
  if (mode === 'card' && localQuery.pageSize === 10) {
    localQuery.pageSize = 12
  } else if (mode === 'flat' && localQuery.pageSize === 12) {
    localQuery.pageSize = 10
  }
})
const detailViewMode = ref('tree') // 'tree' 多级物料展开树 | 'flat' 单层直接子件
const multiLevelTree = ref(null)
const multiLevelTreeList = computed(() => {
  if (!multiLevelTree.value) return []
  return multiLevelTree.value.children || []
})

function countAllTreeNodes(nodes) {
  if (!nodes || !nodes.length) return 0
  let count = 0
  const walk = (list) => {
    for (const n of list) {
      count++
      if (n.children && n.children.length) walk(n.children)
    }
  }
  walk(nodes)
  return count
}

const localLoading = ref(false)
const localRows = ref([])
const localTotal = ref(0)
const tableHeight = ref(420)
const localQuery = reactive({
  page: 1,
  pageSize: 10,
  search: ''
})

const bomTreeRef = ref(null)
const selectedTreeKeys = ref([])
const expandedTreeKeys = ref([])
const selectedTreeNode = ref(null)
const treePanelItems = ref([])
const treePanelLoading = ref(false)
const treePanelImage = ref('')

function getTreeNodeIcon(bomType) {
  if (bomType === 'MATERIAL') return '🧶'
  if (bomType === 'CUT_PIECE') return '✂️'
  if (bomType === 'SEMI_FINISHED') return '🧩'
  return '👕'
}

function buildTreeNodes(list, parentKey = 'root') {
  if (!Array.isArray(list)) return []
  return list.map((item, idx) => {
    const key = `${parentKey}__${item.id}_${idx}`
    return {
      key,
      raw: item,
      children: Array.isArray(item.children) && item.children.length > 0
        ? buildTreeNodes(item.children, key)
        : undefined
    }
  })
}

const bomTreeData = computed(() => buildTreeNodes(localRows.value))

function collectAllKeys(nodes, acc = []) {
  for (const n of nodes) {
    if (n.children && n.children.length > 0) {
      acc.push(n.key)
      collectAllKeys(n.children, acc)
    }
  }
  return acc
}

function findNodeByKey(nodes, key) {
  for (const n of nodes) {
    if (n.key === key) return n
    if (n.children) {
      const hit = findNodeByKey(n.children, key)
      if (hit) return hit
    }
  }
  return null
}

function expandAllTree(expand) {
  expandedTreeKeys.value = expand ? collectAllKeys(bomTreeData.value) : []
}

async function selectTreeNode(rawNode) {
  selectedTreeNode.value = rawNode || null
  treePanelItems.value = []
  treePanelImage.value = ''
  if (!rawNode || rawNode.bomType === 'MATERIAL') return

  if (rawNode.productNumber) {
    loadProductImage(rawNode).then((url) => {
      if (selectedTreeNode.value && selectedTreeNode.value.id === rawNode.id) {
        treePanelImage.value = url
      }
    }).catch(() => {})
  }

  treePanelLoading.value = true
  try {
    const res = await fetchLocalBomDetail({ id: rawNode.id })
    const detail = res?.data || res
    treePanelItems.value = detail?.materials || detail?.items || []
  } catch (e) {
    treePanelItems.value = []
  } finally {
    if (selectedTreeNode.value && selectedTreeNode.value.id === rawNode.id) {
      treePanelLoading.value = false
    }
  }
}

function handleTreeSelect(keys) {
  if (!keys || !keys.length) return
  const node = findNodeByKey(bomTreeData.value, keys[0])
  if (node && node.raw) {
    selectTreeNode(node.raw)
  }
}

function formatItemDosage(item) {
  if (!item) return '-'
  const num = item.dosageNumerator != null ? Number(item.dosageNumerator) : 1
  const den = item.dosageDenominator != null ? Number(item.dosageDenominator) : 1
  if (den === 1 || den === 0) return String(num)
  return `${num} / ${den}`
}

async function fetchLocalList() {
  localLoading.value = true
  try {
    if (localViewMode.value === 'tree') {
      const res = await fetchLocalBomTree({
        search: localQuery.search || undefined
      })
      const list = res?.data || res || []
      localRows.value = Array.isArray(list) ? list : []
      localTotal.value = countAllTreeNodes(localRows.value) || localRows.value.length
      // 默认展开全部节点并选中第一个根节点
      await nextTick()
      expandedTreeKeys.value = collectAllKeys(bomTreeData.value)
      if (bomTreeData.value.length > 0) {
        selectedTreeKeys.value = [bomTreeData.value[0].key]
        selectTreeNode(bomTreeData.value[0].raw)
      } else {
        selectedTreeKeys.value = []
        selectedTreeNode.value = null
      }
    } else {
      const res = await fetchLocalBomPage({
        page: localQuery.page,
        pageSize: localQuery.pageSize,
        search: localQuery.search || undefined
      })
      const pageData = res?.data || res
      localRows.value = pageData?.records || []
      localTotal.value = pageData?.total || 0
    }
  } catch (e) {
    Message.error('拉取本地 BOM 清单失败: ' + (e.message || '网络异常'))
  } finally {
    localLoading.value = false
  }
}

function resetLocalFilter() {
  localQuery.page = 1
  localQuery.search = ''
  fetchLocalList()
}

function handleLocalPageChange(page) {
  localQuery.page = page
  fetchLocalList()
}

function handleLocalPageSizeChange(size) {
  localQuery.pageSize = size
  localQuery.page = 1
  fetchLocalList()
}

async function handleDeleteLocal(record) {
  try {
    await deleteLocalBom(record.id)
    Message.success('已删除本地 BOM 配方')
    fetchLocalList()
  } catch (e) {
    Message.error('删除失败: ' + (e.message || '系统错误'))
  }
}

// --------------------- 同步操作 ---------------------
async function syncSingleBom(record) {
  record._syncing = true
  try {
    await syncKingdeeBomToMes({
      id: record.id,
      number: record.number
    })
    Message.success(`BOM [${record.number}] 成功同步至本地 MES 库！`)
    fetchKdList()
    fetchLocalList()
  } catch (e) {
    Message.error('同步失败: ' + (e.message || '网络异常'))
  } finally {
    record._syncing = false
  }
}

const syncBatchLoading = ref(false)
async function handleBatchSync() {
  syncBatchLoading.value = true
  try {
    const result = await syncBatchKingdeeBomToMes({ mode: 'INCREMENTAL' })
    const modeLabel = result?.mode === 'FULL' ? '全量' : '增量'
    Message.success(`${modeLabel}同步完成：成功 ${result?.successCount || 0} 条，失败 ${result?.failCount || 0} 条`)
    fetchLocalList()
  } catch (e) {
    Message.error('批量同步失败: ' + (e.message || '网络异常'))
  } finally {
    syncBatchLoading.value = false
  }
}

// --------------------- 用料明细 Drawer ---------------------
const drawerVisible = ref(false)
const drawerTitle = ref('BOM 配方用料明细')
const detailLoading = ref(false)
const currentBom = ref(null)
const detailItems = ref([])

function resolveProductColor(record) {
  if (!record) return null
  return record.color_name || record.colorName || record.product_color || record.productColor || null
}

function resolveProductSize(record) {
  if (!record) return null
  return record.size_name || record.sizeName || record.product_size || record.productSize || null
}

function resolveColor(item) {
  if (!item) return null
  return item.material_color || item.materialColor || item.color || item.auxprop_color || null
}

function resolveSize(item) {
  if (!item) return null
  return item.material_size || item.materialSize || item.size || item.auxprop_size || null
}

function formatDosageCalc(item) {
  const num = Number(item.dosage_numerator != null ? item.dosage_numerator : item.dosageNumerator != null ? item.dosageNumerator : 1)
  const den = Number(item.dosage_denominator != null ? item.dosage_denominator : item.dosageDenominator != null ? item.dosageDenominator : 1)
  if (!den || den === 0) return ''
  const val = num / den
  return val.toFixed(4).replace(/\.?0+$/, '')
}

async function viewKdDetail(record) {
  currentBom.value = record
  drawerTitle.value = `金蝶 BOM 用料明细 · ${record.number} (${record.product_name || record.productName || '-'})`
  drawerVisible.value = true
  detailLoading.value = true
  detailItems.value = []
  try {
    const res = await fetchKingdeeBomDetail({ id: record.id })
    const data = res?.data || res
    detailItems.value = data?.material_entity || data?.materialEntity || []
  } catch (e) {
    Message.error('加载金蝶 BOM 详情失败: ' + (e.message || '网络异常'))
  } finally {
    detailLoading.value = false
  }
}

async function viewLocalDetail(record) {
  currentBom.value = record
  drawerTitle.value = `本地 MES BOM 配方明细 · ${record.number} (${record.productName || '-'})`
  drawerVisible.value = true
  detailLoading.value = true
  detailItems.value = []
  multiLevelTree.value = null
  try {
    const [singleRes, treeRes] = await Promise.allSettled([
      fetchLocalBomDetail({ id: record.id }),
      fetchMultiLevelBomTree({ bomId: record.id, productNumber: record.productNumber })
    ])
    if (singleRes.status === 'fulfilled') {
      const data = singleRes.value?.data || singleRes.value
      detailItems.value = data?.materials || []
    }
    if (treeRes.status === 'fulfilled') {
      multiLevelTree.value = treeRes.value?.data || treeRes.value || null
    }
  } catch (e) {
    Message.error('加载本地 BOM 详情失败: ' + (e.message || '网络异常'))
  } finally {
    detailLoading.value = false
  }
}

// --------------------- 行悬浮速览卡（子料预览） ---------------------
const peekVisible = ref(false)
const peekRecord = ref(null)
const peekItems = ref([])
const peekLoading = ref(false)
const peekPos = reactive({ left: 0, top: 0 })
const peekCache = new Map()
const peekImageCache = new Map()
const peekImage = ref('')
let peekShowTimer = null
let peekHideTimer = null

function peekItemName(item) {
  if (!item) return '-'
  return item.material_name || item.materialName || '-'
}

function peekItemUnit(item) {
  if (!item) return ''
  return item.material_unit_name || item.materialUnitName
    || item.material_unit_id || item.materialUnitId || ''
}

function peekItemDosage(item) {
  if (!item) return '1 / 1'
  const num = item.dosage_numerator != null ? item.dosage_numerator
    : (item.dosageNumerator != null ? item.dosageNumerator : 1)
  const den = item.dosage_denominator != null ? item.dosage_denominator
    : (item.dosageDenominator != null ? item.dosageDenominator : 1)
  return `${num} / ${den}`
}

function peekYield(value) {
  const n = Number(value)
  if (!Number.isFinite(n)) return 100
  return Math.round(n * 100) / 100
}

// 卡片锚定在 BOM 名称正下方：位置固定不跟随鼠标，操作更跟手
function positionPeek(el) {
  const CARD_W = 326
  const CARD_H = 300
  const GAP = 8
  const rect = el && el.getBoundingClientRect ? el.getBoundingClientRect() : null
  if (!rect) {
    peekPos.left = 120
    peekPos.top = 120
    return
  }
  let left = rect.left
  let top = rect.bottom + GAP
  if (left + CARD_W > window.innerWidth - 12) left = window.innerWidth - CARD_W - 12
  if (left < 12) left = 12
  if (top + CARD_H > window.innerHeight - 12) {
    top = Math.max(12, rect.top - CARD_H - GAP)
  }
  peekPos.left = left
  peekPos.top = top
}

async function loadPeek(record) {
  peekRecord.value = record
  peekVisible.value = true
  const targetId = record.id

  // 商品款式图片：有缓存直接用，没有则异步补，不阻塞小卡弹出
  if (peekImageCache.has(targetId)) {
    peekImage.value = peekImageCache.get(targetId)
  } else {
    peekImage.value = ''
    loadProductImage(record).then((url) => {
      peekImageCache.set(targetId, url)
      if (peekRecord.value && peekRecord.value.id === targetId) peekImage.value = url
    }).catch(() => {})
  }

  if (peekCache.has(targetId)) {
    peekItems.value = peekCache.get(targetId)
    peekLoading.value = false
    return
  }
  peekItems.value = []
  peekLoading.value = true
  try {
    const res = await fetchLocalBomDetail({ id: targetId })
    const data = res?.data || res
    const list = data?.materials || data?.items || []
    peekCache.set(targetId, list)
    if (peekRecord.value && peekRecord.value.id === targetId) peekItems.value = list
  } catch (e) {
    if (peekRecord.value && peekRecord.value.id === targetId) peekItems.value = []
  } finally {
    if (peekRecord.value && peekRecord.value.id === targetId) peekLoading.value = false
  }
}

const productImageMetaCache = new Map()

// 按商品编码及 BOM 颜色规格精准获取款式图片（优先匹配 SKU_IMAGE 对应颜色，无则回退主图）
async function loadProductImage(record) {
  if (!record || !record.productNumber) return ''
  const productNumber = record.productNumber
  const colorName = String(record.colorName || record.color_name || '').trim()

  try {
    let meta = productImageMetaCache.get(productNumber)
    if (!meta) {
      const res = await fetchLocalProductPage({ page: 1, pageSize: 1, search: productNumber })
      const pd = res?.data || res
      const rows = pd?.records || pd?.list || pd?.rows || []
      const prod = rows && rows[0] ? rows[0] : null
      const defaultImage = prod ? (prod.imageUrl || prod.image_url || '') : ''
      const skuImageMap = new Map()

      if (prod && prod.kdId) {
        const detailRes = await fetchLocalProductDetail({ kdId: prod.kdId }).catch(() => null)
        const detail = detailRes?.data || detailRes
        const files = Array.isArray(detail?.files) ? detail.files : []
        files
          .filter((f) => (f.fileType || f.file_type) === 'SKU_IMAGE' && f.url)
          .forEach((f) => {
            const cName = String(f.aux1ValueName || f.aux1_value_name || '').trim()
            if (cName && !skuImageMap.has(cName)) {
              skuImageMap.set(cName, f.url)
            }
          })
      }

      meta = { defaultImage, skuImageMap }
      productImageMetaCache.set(productNumber, meta)
    }

    if (colorName && meta.skuImageMap.has(colorName)) {
      return meta.skuImageMap.get(colorName)
    }
    return meta.defaultImage || ''
  } catch (e) {
    return ''
  }
}

function handlePeekEnter(record, ev) {
  if (!record || record.id == null) return
  clearTimeout(peekHideTimer)
  const el = ev && ev.currentTarget
  if (peekVisible.value && peekRecord.value && peekRecord.value.id === record.id) return
  clearTimeout(peekShowTimer)
  peekShowTimer = setTimeout(() => {
    positionPeek(el)
    loadPeek(record)
  }, 90)
}

function schedulePeekHide() {
  clearTimeout(peekHideTimer)
  peekHideTimer = setTimeout(() => {
    peekVisible.value = false
  }, 150)
}

function cancelPeekHide() {
  clearTimeout(peekHideTimer)
}

function closePeekImmediately() {
  clearTimeout(peekShowTimer)
  peekVisible.value = false
}

// --------------------- BOM 明细大卡（用料 + 工艺路线同屏） ---------------------
const TEE_SVG = '<svg viewBox="0 0 48 48" fill="none">'
  + '<path d="M18 8 L14 10 L7 15 L11 22 L15 20 L15 40 L33 40 L33 20 L37 22 L41 15 L34 10 L30 8 '
  + 'C29 11 26 12.6 24 12.6 C22 12.6 19 11 18 8 Z" stroke="currentColor" stroke-width="1.7" '
  + 'stroke-linejoin="round" fill="currentColor" fill-opacity="0.09"/>'
  + '<path d="M19.5 9.5 C20.5 12 22 13.4 24 13.4 C26 13.4 27.5 12 28.5 9.5" '
  + 'stroke="currentColor" stroke-width="1.2" opacity="0.55"/></svg>'

function statusClassOf(record) {
  if (!record) return 'unbound'
  if (record.routingStatus === 'NEED_REVIEW') return 'review'
  return record.routingId ? 'bound' : 'unbound'
}

function statusTextOf(record) {
  if (!record) return '未绑定'
  if (record.routingStatus === 'NEED_REVIEW') return '待核验'
  return record.routingId ? '已绑定' : '未绑定'
}

const peekStatusClass = statusClassOf
const peekStatusText = statusTextOf
const peekItemColor = resolveColor
const peekItemSize = resolveSize

const bomCardVisible = ref(false)
const bomCardLoading = ref(false)
const bomCardRecord = ref(null)
const bomCardItems = ref([])
const bomCardSteps = ref([])
const bomCardImage = ref('')
const bomCardTab = ref('tree')
const bomCardTreeRoot = ref(null)
const bomCardParents = ref([])

const bomCardStatusClass = computed(() => statusClassOf(bomCardRecord.value))
const bomCardStatusText = computed(() => statusTextOf(bomCardRecord.value))
const bomCardIsSemiOrCut = computed(() => {
  const t = bomCardRecord.value?.bomType
  return t === 'SEMI_FINISHED' || t === 'CUT_PIECE'
})
const bomCardTypeLabel = computed(() => {
  const t = bomCardRecord.value?.bomType
  if (t === 'CUT_PIECE') return '裁片 BOM'
  if (t === 'SEMI_FINISHED') return '半成品 BOM'
  return '成衣成品 BOM'
})

function nodeTypeLabel(t) {
  if (t === 'SEMI_FINISHED') return '半成品'
  if (t === 'CUT_PIECE') return '裁片'
  if (t === 'RAW_MATERIAL') return '外购原料'
  if (t === 'ACCESSORY') return '外购辅料'
  return '成品'
}

function formatNum(val) {
  if (val == null || Number.isNaN(Number(val))) return '0'
  return String(Math.round(Number(val) * 10000) / 10000)
}

const bomCardFlatTreeRows = computed(() => {
  const root = bomCardTreeRoot.value
  if (!root || !Array.isArray(root.children)) return []
  const out = []
  function walk(nodes, depth, parentFactor) {
    for (const n of nodes) {
      const d = n.dosage != null ? Number(n.dosage) : 1
      const total = parentFactor * d
      out.push({
        ...n,
        depth,
        dosage: d,
        totalDosage: total
      })
      if (Array.isArray(n.children) && n.children.length > 0) {
        walk(n.children, depth + 1, total)
      }
    }
  }
  walk(root.children, 0, 1)
  return out
})

const bomCardSummary = computed(() => {
  const interMap = new Map()
  const matMap = new Map()
  for (const row of bomCardFlatTreeRows.value) {
    const key = row.materialNumber || row.materialName
    if (!key) continue
    if (row.nodeType === 'SEMI_FINISHED' || row.nodeType === 'CUT_PIECE') {
      const prev = interMap.get(key)
      if (prev) {
        prev.totalDosage += row.totalDosage
      } else {
        interMap.set(key, { ...row })
      }
    } else if (row.nodeType === 'RAW_MATERIAL' || row.nodeType === 'ACCESSORY') {
      const scrapRate = row.scrap != null ? Number(row.scrap) / 100 : 0
      const gross = row.totalDosage * (1 + scrapRate)
      const prev = matMap.get(key)
      if (prev) {
        prev.totalDosage += row.totalDosage
        prev.grossDosage += gross
      } else {
        matMap.set(key, { ...row, grossDosage: gross })
      }
    }
  }
  return {
    intermediates: Array.from(interMap.values()),
    materials: Array.from(matMap.values())
  }
})

function collectParentUsages(targetProductNumber) {
  if (!targetProductNumber || !Array.isArray(localRows.value)) return []
  const hit = new Map()
  function walk(nodes, parent) {
    for (const n of nodes) {
      if (parent && n.productNumber === targetProductNumber) {
        if (!hit.has(parent.productNumber)) {
          hit.set(parent.productNumber, {
            productNumber: parent.productNumber,
            productName: parent.productName || parent.productNumber
          })
        }
      }
      if (Array.isArray(n.children) && n.children.length > 0) {
        walk(n.children, n)
      }
    }
  }
  walk(localRows.value, null)
  return Array.from(hit.values())
}

const CARD_CATEGORY_ORDER = ['裁剪', '缝制', '烫整', '包装']

// 准确识别制衣大类：优先根据工序编码前缀与名称关键词校正，防止历史脏数据将裁剪/包装误标为缝制
function inferCategoryName(step) {
  if (!step) return '缝制'
  const explicit = step.categoryName || step.category_name
  if (explicit && explicit !== 'null' && explicit !== 'undefined') return explicit
  const code = ((step.stepCode || step.step_code || '') + '').toUpperCase()
  const name = (step.stepName || step.step_name || '') + ''
  if (code.startsWith('CUT_') || /裁|拉布|开料/.test(name)) return '裁剪'
  if (code.startsWith('IRON_') || /整烫|立体整烫/.test(name)) return '整烫'
  if (code.startsWith('PACK_') || /包装|终检|线头|修剪|吊牌|挂牌|入箱/.test(name)) return '包装'
  return '缝制'
}

function groupSteps(steps) {
  const map = new Map()
  steps.forEach((s) => {
    const key = inferCategoryName(s)
    if (!map.has(key)) map.set(key, [])
    map.get(key).push(s)
  })
  return Array.from(map.entries())
    .map(([name, list]) => ({ name, list }))
    .sort((a, b) => {
      const ia = CARD_CATEGORY_ORDER.indexOf(a.name)
      const ib = CARD_CATEGORY_ORDER.indexOf(b.name)
      return (ia < 0 ? 98 : ia) - (ib < 0 ? 98 : ib)
    })
}

const bomCardGroups = computed(() => groupSteps(bomCardSteps.value))

// --------------------- BOM 大卡工序泳道与阶段展示 ---------------------
const bomCardViewMode = ref('swimlane') // 'swimlane' (方案一：工序泳道) | 'stage' (方案二：阶段流程) | 'table' (方案三：纵向带状明细)

// 阶段分布与工时占比（裁剪/缝制/包装等）
const bomCardCatStats = computed(() => {
  const list = bomCardSteps.value || []
  const totalSec = list.reduce((acc, s) => acc + (Number(s.stdManHour) || 0), 0)

  const catConf = {
    '裁剪': { icon: '✂', color: '#d97706', bg: '#fef3c7' },
    '缝制': { icon: '🪡', color: '#059669', bg: '#d1fae5' },
    '整烫': { icon: '♨', color: '#ea580c', bg: '#ffedd5' },
    '包装': { icon: '📦', color: '#2563eb', bg: '#dbeafe' }
  }

  const m = {}
  list.forEach((s) => {
    const name = inferCategoryName(s)
    if (!m[name]) {
      const conf = catConf[name] || { icon: '⚙', color: '#475569', bg: '#f1f5f9' }
      m[name] = { name, count: 0, totalSec: 0, ...conf }
    }
    m[name].count++
    m[name].totalSec += (Number(s.stdManHour) || 0)
  })

  return CARD_CATEGORY_ORDER.filter(n => m[n]).map(n => {
    const item = m[n]
    item.percent = totalSec > 0 ? Math.round(item.totalSec / totalSec * 100) : 0
    return item
  })
})

// 泳道矩阵列：按步骤顺序映射为列
const swimlaneColumns = computed(() => {
  return (bomCardSteps.value || []).map((step, idx) => ({
    index: idx,
    colSeq: String(idx + 1).padStart(2, '0'),
    step,
    catName: inferCategoryName(step)
  }))
})

// 泳道连线计算：从 step i 卡片右锚点连至 step i+1 卡片左锚点
const swimlaneLinks = computed(() => {
  const cols = swimlaneColumns.value
  const cats = bomCardCatStats.value
  if (cols.length < 2) return []

  const COL0_W = 90
  const COL_W = 150
  const CARD_W = 132
  const HEADER_H = 34
  const ROW_H = 78
  const padX = (COL_W - CARD_W) / 2

  const catIndexMap = new Map()
  cats.forEach((c, idx) => catIndexMap.set(c.name, idx))

  const links = []
  for (let i = 0; i < cols.length - 1; i++) {
    const cur = cols[i]
    const nxt = cols[i + 1]
    const r1 = catIndexMap.get(cur.catName) ?? 0
    const r2 = catIndexMap.get(nxt.catName) ?? 0

    const x1 = COL0_W + i * COL_W + padX + CARD_W
    const y1 = HEADER_H + r1 * ROW_H + ROW_H / 2

    const x2 = COL0_W + (i + 1) * COL_W + padX
    const y2 = HEADER_H + r2 * ROW_H + ROW_H / 2

    const dx = Math.max(12, (x2 - x1) / 2)
    const d = `M ${x1} ${y1} C ${x1 + dx} ${y1}, ${x2 - dx} ${y2}, ${x2} ${y2}`
    links.push({ id: `link_${i}`, d, isCross: r1 !== r2 })
  }
  return links
})

/* ---------------- BOM 弹窗只读展示：按并行组分段 + 阶段统计 ---------------- */
function buildSegments(list) {
  const segs = []
  let i = 0
  list.forEach((s, idx) => { if (s && s.stepSeq == null) s.stepSeq = (idx + 1) * 10 })
  while (i < list.length) {
    const s = list[i]
    const pg = s ? s.parallelGroup : null
    if (pg) {
      const group = []
      let j = i
      while (j < list.length && list[j] && list[j].parallelGroup) {
        group.push(list[j])
        j++
      }
      segs.push({ isParallel: true, groupKey: pg, steps: group })
      i = j
    } else {
      segs.push({ isParallel: false, groupKey: null, steps: s ? [s] : [] })
      i++
    }
  }
  return segs
}

const routingSegments = computed(() => buildSegments(currentRoutingSteps.value || []))

const routingCatStats = computed(() => {
  const m = {}
  currentRoutingSteps.value.forEach((s) => {
    const name = inferCategoryName(s)
    m[name] = (m[name] || 0) + 1
  })
  return CARD_CATEGORY_ORDER.filter(n => m[n]).map(n => ({ name: n, count: m[n] }))
})

// 大卡工艺路线：按并行组分段，支持并行分支展示
function buildFlowSegments(list) {
  const segs = []
  let i = 0
  while (i < list.length) {
    const s = list[i]
    const pg = s ? s.parallelGroup : null
    if (pg) {
      const group = []
      let j = i
      while (j < list.length && list[j] && list[j].parallelGroup) {
        group.push(list[j])
        j++
      }
      segs.push({ isParallel: true, groupKey: pg, steps: group })
      i = j
    } else {
      segs.push({ isParallel: false, groupKey: null, steps: s ? [s] : [] })
      i++
    }
  }
  return segs
}

const bomCardSegments = computed(() => buildFlowSegments(bomCardSteps.value || []))
const bomCardTotalHour = computed(() =>
  Math.round(bomCardSteps.value.reduce((acc, s) => acc + (Number(s.stdManHour) || 0), 0))
)
const bomCardTotalPrice = computed(() =>
  bomCardSteps.value.reduce((acc, s) => acc + (Number(s.piecePrice) || 0), 0).toFixed(2)
)
const bomCardQcCount = computed(() =>
  bomCardSteps.value.filter(s => Number(s.isQcPoint) === 1).length
)
const bomCardUnitSums = computed(() => {
  const m = {}
  bomCardItems.value.forEach((it) => {
    const unit = peekItemUnit(it) || '件'
    const raw = it.dosage_numerator != null ? it.dosage_numerator : it.dosageNumerator
    const num = Number(raw)
    m[unit] = (m[unit] || 0) + (Number.isFinite(num) ? num : 0)
  })
  return Object.keys(m).map(u => `${Math.round(m[u] * 100) / 100} ${u}`)
})
const bomCardColorHex = computed(() => {
  const rec = bomCardRecord.value
  return rec && (rec.colorName || rec.color_name) ? '#c0392b' : '#94a3b8'
})

function bomCardCatCount(name) {
  const g = bomCardGroups.value.find(x => x.name === name)
  return g ? g.list.length : 0
}

function handlePrintBomCard() {
  window.print()
}

const STAGE_ORDER = [
  { name: '裁剪', key: 'cut', icon: '✂', color: '#d97706', bg: '#fef3c7', seq: 10 },
  { name: '缝制', key: 'sew', icon: '🪡', color: '#059669', bg: '#d1fae5', seq: 20 },
  { name: '整烫', key: 'iron', icon: '♨', color: '#ea580c', bg: '#ffedd5', seq: 30 },
  { name: '包装', key: 'pack', icon: '📦', color: '#2563eb', bg: '#dbeafe', seq: 40 }
]

// 解析 parallelGroup 标识：提取主并行块 key 与 支路 branch key
function parseParallelGroupKey(pg) {
  if (!pg) return { blockKey: null, branchKey: null }
  const s = String(pg).trim()
  if (s.includes('#')) {
    const parts = s.split('#')
    return { blockKey: parts[0] || s, branchKey: parts[1] || '1' }
  }
  return { blockKey: s, branchKey: s }
}

// 将同一工段内的工序按 parallelGroup 分割成顺序步与多支路并行块
function buildStageSegments(stepList) {
  const segs = []
  let i = 0
  while (i < stepList.length) {
    const cur = stepList[i]
    if (cur.parallelGroup) {
      const { blockKey } = parseParallelGroupKey(cur.parallelGroup)
      const groupSteps = [cur]
      let j = i + 1
      while (j < stepList.length && stepList[j].parallelGroup) {
        const nextInfo = parseParallelGroupKey(stepList[j].parallelGroup)
        if (nextInfo.blockKey === blockKey) {
          groupSteps.push(stepList[j])
          j++
        } else {
          break
        }
      }

      // 划分支路
      const branchMap = new Map()
      groupSteps.forEach((st, idx) => {
        const { branchKey } = parseParallelGroupKey(st.parallelGroup)
        const bKey = branchKey || `b_${idx}`
        if (!branchMap.has(bKey)) {
          branchMap.set(bKey, [])
        }
        branchMap.get(bKey).push(st)
      })

      const branches = []
      let bIdx = 1
      branchMap.forEach((sList, bKey) => {
        branches.push({
          branchKey: bKey,
          title: `支路 ${bIdx}`,
          steps: sList
        })
        bIdx++
      })

      segs.push({
        isParallel: branches.length > 1 || groupSteps.length > 1,
        parallelGroup: cur.parallelGroup,
        blockKey,
        steps: groupSteps,
        branches
      })
      i = j
    } else {
      segs.push({
        isParallel: false,
        parallelGroup: null,
        steps: [cur],
        branches: [{ branchKey: 'main', title: '主路', steps: [cur] }]
      })
      i++
    }
  }
  return segs
}

const stageColumns = computed(() => {
  const steps = bomCardSteps.value || []
  return STAGE_ORDER.map(stage => {
    const list = steps
      .map((s, idx) => ({
        ...s,
        displaySeq: String(idx + 1).padStart(2, '0'),
        uid: s.id || `step_${idx}`,
        catName: inferCategoryName(s)
      }))
      .filter(s => s.catName === stage.name)
    const totalSec = list.reduce((acc, s) => acc + (Number(s.stdManHour) || 0), 0)
    return {
      catName: stage.name,
      catKey: stage.key,
      icon: stage.icon,
      color: stage.color,
      bg: stage.bg,
      steps: list,
      segments: buildStageSegments(list),
      totalSec,
      isParallel: list.some(s => !!s.parallelGroup)
    }
  }).filter(col => col.steps.length > 0)
})

const routingStageColumns = computed(() => {
  const steps = currentRoutingSteps.value || []
  return STAGE_ORDER.map(stage => {
    const list = steps
      .map((s, idx) => ({
        ...s,
        displaySeq: String(s.stepSeq != null ? s.stepSeq : idx + 1).padStart(2, '0'),
        uid: s.id || `r_step_${idx}`,
        catName: inferCategoryName(s)
      }))
      .filter(s => s.catName === stage.name)
    const totalSec = list.reduce((acc, s) => acc + (Number(s.stdManHour) || 0), 0)
    return {
      catName: stage.name,
      catKey: stage.key,
      icon: stage.icon,
      color: stage.color,
      bg: stage.bg,
      steps: list,
      segments: buildStageSegments(list),
      totalSec,
      isParallel: list.some(s => !!s.parallelGroup)
    }
  }).filter(col => col.steps.length > 0)
})

const currentRoutingCatStats = computed(() => {
  const list = currentRoutingSteps.value || []
  const totalSec = list.reduce((acc, s) => acc + (Number(s.stdManHour) || 0), 0)

  const catConf = {
    '裁剪': { icon: '✂', color: '#d97706', bg: '#fef3c7' },
    '缝制': { icon: '🪡', color: '#059669', bg: '#d1fae5' },
    '整烫': { icon: '♨', color: '#ea580c', bg: '#ffedd5' },
    '包装': { icon: '📦', color: '#2563eb', bg: '#dbeafe' }
  }

  const m = {}
  list.forEach((s) => {
    const name = inferCategoryName(s)
    if (!m[name]) {
      const conf = catConf[name] || { icon: '⚙', color: '#475569', bg: '#f1f5f9' }
      m[name] = { name, count: 0, totalSec: 0, ...conf }
    }
    m[name].count++
    m[name].totalSec += (Number(s.stdManHour) || 0)
  })

  return CARD_CATEGORY_ORDER.filter(n => m[n]).map(n => {
    const item = m[n]
    item.percent = totalSec > 0 ? Math.round(item.totalSec / totalSec * 100) : 0
    return item
  })
})

const hasDirectBypass = computed(() => {
  const steps = (bomCardSteps.value && bomCardSteps.value.length ? bomCardSteps.value : currentRoutingSteps.value) || []
  const hasCut = steps.some(s => inferCategoryName(s) === '裁剪')
  const hasPack = steps.some(s => inferCategoryName(s) === '包装')
  return hasCut && hasPack
})

// 节点配色按工艺大类：裁剪=赭、缝制=鼠尾草绿、包装=雾蓝
function catClassOf(step) {
  const name = inferCategoryName(step)
  if (name === '裁剪') return 'cat-cut'
  if (name === '包装') return 'cat-pack'
  return 'cat-sew'
}

async function openBomCard(record) {
  if (!record || record.id == null) return
  closePeekImmediately()
  bomCardRecord.value = record
  bomCardVisible.value = true
  bomCardLoading.value = true
  bomCardItems.value = []
  bomCardSteps.value = []
  bomCardTreeRoot.value = null
  bomCardTab.value = 'tree'
  bomCardImage.value = ''
  bomCardParents.value = collectParentUsages(record.productNumber)
  // 按商品编码及当前 BOM 颜色规格获取对应款式图片
  if (record.productNumber) {
    loadProductImage(record)
      .then((url) => {
        if (bomCardRecord.value && bomCardRecord.value.id === record.id) bomCardImage.value = url
      })
      .catch(() => {})
  }
  try {
    const [detailRes, treeRes] = await Promise.all([
      fetchLocalBomDetail({ id: record.id }),
      fetchMultiLevelBomTree({ bomId: record.id }).catch(() => null)
    ])
    const detail = detailRes?.data || detailRes
    bomCardItems.value = detail?.materials || detail?.items || []
    bomCardTreeRoot.value = treeRes?.data || treeRes || null
  } catch (e) {
    Message.error('加载 BOM 明细失败: ' + (e.message || '网络异常'))
  } finally {
    bomCardLoading.value = false
  }
}

function peekItemRatio(item) {
  const list = bomCardItems.value
  if (!list.length) return 0
  const raw = item && (item.dosage_numerator != null ? item.dosage_numerator : item.dosageNumerator)
  const num = Number(raw) || 0
  const max = Math.max.apply(null, list.map(x => {
    const r = x.dosage_numerator != null ? x.dosage_numerator : x.dosageNumerator
    return Number(r) || 0
  }).concat(1))
  return Math.max(2, Math.round(num / max * 100))
}

// 计算单件定额
function peekItemPerPiece(item) {
  if (!item) return '-'
  const num = item.dosage_numerator != null ? item.dosage_numerator : (item.dosageNumerator || 1)
  const den = item.dosage_denominator != null ? item.dosage_denominator : (item.dosageDenominator || 1)
  const n = Number(num) || 0
  const d = Number(den) || 1
  const perPiece = d > 0 ? (n / d) : 0
  const unit = peekItemUnit(item) || ''
  const formatted = perPiece % 1 === 0 ? perPiece.toString() : perPiece.toFixed(4).replace(/\.?0+$/, '')
  return `${formatted} ${unit}/件`
}

// 获取损耗率
function peekItemScrap(item) {
  if (!item) return '0%'
  const s = item.scrap != null ? item.scrap : 0
  return Number(s) > 0 ? `${s}%` : '0%'
}

// 获取该子料绑定的投料工序
function peekItemAllocStep(item) {
  if (!item || !bomCardSteps.value?.length) return null
  const mNum = item.material_number || item.materialNumber
  if (!mNum) return null
  for (const step of bomCardSteps.value) {
    if (!step.materialJson) continue
    try {
      const arr = typeof step.materialJson === 'string' ? JSON.parse(step.materialJson) : step.materialJson
      if (Array.isArray(arr) && arr.some(x => (x.materialNumber || x.material_number) === mNum)) {
        return `[${step.stepSeq || step.stepCode}] ${step.stepName}`
      }
    } catch (e) {
      // ignore
    }
  }
  return null
}

function peekPrice(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}

// 通用数字格式化：工时等默认 0（peekYield 默认 100，只用于成品率）
function peekNum(v, def = 0) {
  const n = Number(v)
  return Number.isFinite(n) ? Math.round(n * 100) / 100 : def
}

// --------------------- 成衣反查 ---------------------
const productModalVisible = ref(false)
const productQueryMaterialId = ref('')
const productQueryLoading = ref(false)
const productQueryResults = ref([])

function openProductQueryModal() {
  productModalVisible.value = true
  productQueryResults.value = []
}

async function handleProductQuery() {
  if (!productQueryMaterialId.value.trim()) {
    Message.warning('请输入成衣物料 ID')
    return
  }
  productQueryLoading.value = true
  try {
    const res = await queryKingdeeBomByProduct({
      materialId: productQueryMaterialId.value.trim()
    })
    const data = res?.data || res
    productQueryResults.value = data?.rows || []
    if (productQueryResults.value.length === 0) {
      Message.info('未反查到该成衣关联的 BOM 单')
    }
  } catch (e) {
    Message.error('反查失败: ' + (e.message || '系统异常'))
  } finally {
    productQueryLoading.value = false
  }
}

// --------------------- 工艺路线 Drawer 与画线流程编排 ---------------------
const routingDrawerVisible = ref(false)
const routingDrawerTitle = ref('成衣工艺路线与工序')
const routingLoading = ref(false)
const currentRoutingBom = ref(null)
const currentRoutingImage = ref('')
const routingViewMode = ref('topology')

function countByCat(catKeyword) {
  if (!currentRoutingSteps.value) return 0
  return currentRoutingSteps.value.filter(s => {
    const cName = inferCategoryName(s) || ''
    return cName.includes(catKeyword)
  }).length
}
const currentRoutingDetail = ref(null)
const currentRoutingSteps = ref([])
const confirmReviewLoading = ref(false)
const createStdLoading = ref(false)
const savingStepsLoading = ref(false)

function resolveCategoryColor(name) {
  if (!name) return 'arcoblue'
  if (name.includes('裁')) return 'green'
  if (name.includes('包')) return 'purple'
  if (name.includes('烫')) return 'orange'
  return 'arcoblue'
}

function resolveCategoryBg(name) {
  if (!name) return '#e8f3ff'
  if (name.includes('裁')) return '#e8ffea'
  if (name.includes('包')) return '#f9e8ff'
  if (name.includes('烫')) return '#fff3e8'
  return '#e8f3ff'
}

const calcTotalHour = computed(() => {
  return currentRoutingSteps.value.reduce((acc, cur) => acc + (Number(cur.stdManHour) || 0), 0)
})

const calcTotalPrice = computed(() => {
  const sum = currentRoutingSteps.value.reduce((acc, cur) => acc + (Number(cur.piecePrice) || 0), 0)
  return sum.toFixed(4)
})

const qcPointCount = computed(() => {
  return currentRoutingSteps.value.filter(s => s.isQcPoint === 1).length
})

function toggleQcPoint(step) {
  step.isQcPoint = step.isQcPoint === 1 ? 0 : 1
}

function moveStep(index, delta) {
  const target = index + delta
  if (target < 0 || target >= currentRoutingSteps.value.length) return
  const temp = currentRoutingSteps.value[index]
  currentRoutingSteps.value[index] = currentRoutingSteps.value[target]
  currentRoutingSteps.value[target] = temp
  currentRoutingSteps.value = [...currentRoutingSteps.value]
}

function removeStep(index) {
  currentRoutingSteps.value.splice(index, 1)
  currentRoutingSteps.value = [...currentRoutingSteps.value]
}

// --------------------- 并行分支（顺序节点 / 并行组 分段渲染） ---------------------
const pendingParallelGroup = ref(null)

// 把工序按 parallelGroup 切成若干段：连续同组=并行组，其余=顺序节点
const flowSegments = computed(() => {
  const list = currentRoutingSteps.value || []
  // 同步全局索引，卡片上的删除/移动/解组按钮按此定位
  list.forEach((s, idx) => { if (s) s._globalIndex = idx })
  const segs = []
  let i = 0
  while (i < list.length) {
    const s = list[i]
    const pg = s ? s.parallelGroup : null
    if (pg) {
      const group = []
      let j = i
      while (j < list.length && list[j] && list[j].parallelGroup) {
        group.push(list[j])
        j++
      }
      segs.push({ isParallel: true, groupKey: pg, steps: group, endIndex: j - 1 })
      i = j
    } else {
      segs.push({ isParallel: false, groupKey: null, steps: s ? [s] : [], endIndex: i })
      i++
    }
  }
  return segs
})

function ungroupParallelStep(index) {
  const list = currentRoutingSteps.value
  if (index == null || !list[index]) return
  list[index].parallelGroup = null
  currentRoutingSteps.value = [...list]
  Message.success('已脱离并行组，该工序变为顺序节点')
}

function openAddParallelBranchModal(groupKey) {
  pendingParallelGroup.value = groupKey || null
  openSelectProcessModal(null)
}

// 在连线中间插入一个新的并行分支组
function openInsertParallelModal(index) {
  pendingParallelGroup.value = `pg_${Date.now()}`
  openSelectProcessModal(index)
}

// 把当前节点与下一道节点合并成一个并行组（可继续加分支）
function groupParallelStep(index) {
  const list = currentRoutingSteps.value
  const a = list[index]
  const b = list[index + 1]
  if (!a || !b) {
    Message.warning('需要至少两道相邻工序才能组成并行组')
    return
  }
  const groupKey = a.parallelGroup || b.parallelGroup || `pg_${Date.now()}`
  a.parallelGroup = groupKey
  b.parallelGroup = groupKey
  currentRoutingSteps.value = [...list]
  Message.success('已组成并行组，可在组内继续添加分支')
}

async function handleSaveRoutingSteps() {
  if (!currentRoutingDetail.value?.routing?.id) {
    Message.warning('尚未生成工艺路线主档，请先初始化或更换路线')
    return
  }
  savingStepsLoading.value = true
  try {
    await saveRoutingSteps({
      routingId: currentRoutingDetail.value.routing.id,
      steps: currentRoutingSteps.value.map((s, idx) => ({
        processId: s.processId || null,
        categoryId: s.categoryId || null,
        categoryName: s.categoryName || '',
        stepSeq: idx + 1,
        stepCode: s.stepCode || `STEP_${(idx + 1) * 10}`,
        stepName: s.stepName,
        stdManHour: Number(s.stdManHour) || 0,
        piecePrice: Number(s.piecePrice) || 0,
        isQcPoint: s.isQcPoint ? 1 : 0,
        remark: s.remark || ''
      }))
    })
    Message.success('成功保存当前工艺路线工序配置！')
    await fetchLocalList()
    const res = await fetchRoutingDetail({ routingId: currentRoutingDetail.value.routing.id })
    const data = res?.data || res
    currentRoutingDetail.value = data
  } catch (e) {
    Message.error('保存工序失败: ' + (e.message || '系统错误'))
  } finally {
    savingStepsLoading.value = false
  }
}

async function openRoutingDrawer(record) {
  currentRoutingBom.value = record
  routingDrawerTitle.value = `工艺路线 · ${record.number} (${record.productName || record.productNumber})`
  routingDrawerVisible.value = true
  currentRoutingDetail.value = null
  currentRoutingSteps.value = []
  currentRoutingImage.value = record.imageUrl || record.image_url || record.image || ''

  // 若已有同一 BOM 卡片图片缓存，优先使用；否则按颜色精准拉取
  if (bomCardImage.value && (!currentRoutingImage.value || bomCardRecord.value?.id === record?.id)) {
    currentRoutingImage.value = bomCardImage.value
  }

  if (record.productNumber) {
    loadProductImage(record)
      .then((url) => {
        if (currentRoutingBom.value && currentRoutingBom.value.id === record.id && url) {
          currentRoutingImage.value = url
        }
      })
      .catch(() => {})
  }

  if (record.routingId) {
    routingLoading.value = true
    try {
      const res = await fetchRoutingDetail({ routingId: record.routingId })
      const data = res?.data || res
      currentRoutingDetail.value = data
      currentRoutingSteps.value = (data?.steps || []).map((s, idx) => ({
        ...s,
        tempKey: s.id || `step_${idx}_${Date.now()}`
      }))
    } catch (e) {
      Message.error('加载工艺工序失败: ' + (e.message || '网络异常'))
    } finally {
      routingLoading.value = false
    }
  }
}

async function handleConfirmReviewed() {
  if (!currentRoutingBom.value?.id) return
  confirmReviewLoading.value = true
  try {
    await confirmRoutingReviewed({ bomId: currentRoutingBom.value.id })
    Message.success('已确认原工艺路线工序工价无误，恢复生效！')
    if (currentRoutingBom.value) {
      currentRoutingBom.value.routingStatus = 'BOUND'
    }
    fetchLocalList()
  } catch (e) {
    Message.error('确认失败: ' + (e.message || '系统错误'))
  } finally {
    confirmReviewLoading.value = false
  }
}

async function handleCreateStandardRouting() {
  if (!currentRoutingBom.value?.id) return
  createStdLoading.value = true
  try {
    await createStandardRoutingAndBind({
      bomId: currentRoutingBom.value.id,
      productNumber: currentRoutingBom.value.productNumber,
      routingName: `${currentRoutingBom.value.productName || currentRoutingBom.value.productNumber} 标准缝制流水`
    })
    Message.success('成功按工序库生成工艺路线！')
    await fetchLocalList()
    const updated = localRows.value.find(r => r.id === currentRoutingBom.value.id)
    if (updated) {
      openRoutingDrawer(updated)
    }
  } catch (e) {
    Message.error('初始化工艺路线失败: ' + (e.message || '系统错误'))
  } finally {
    createStdLoading.value = false
  }
}

// --------------------- 弹窗 1: 工艺与工序字典配置 ---------------------
const processDictModalVisible = ref(false)
const categoryList = ref([])
const selectedCategoryId = ref(null)
const includeDisabledProcess = ref(false)
const processTableData = ref([])
const processLoading = ref(false)
const initDictLoading = ref(false)

// 可选专属图标列表
const availableCategoryIcons = [
  { key: 'scissor', label: '裁剪', component: IconScissor },
  { key: 'tags', label: '缝制', component: IconTags },
  { key: 'fire', label: '整烫', component: IconFire },
  { key: 'gift', label: '包装', component: IconGift },
  { key: 'check', label: '质检', component: IconCheckCircle },
  { key: 'tool', label: '设备', component: IconTool },
  { key: 'skin', label: '成衣', component: IconSkin }
]

function resolveCategoryIconComponent(cat) {
  if (!cat) return IconTags
  const remark = cat.remark || ''
  if (remark.includes('icon:scissor')) return IconScissor
  if (remark.includes('icon:fire')) return IconFire
  if (remark.includes('icon:gift')) return IconGift
  if (remark.includes('icon:check')) return IconCheckCircle
  if (remark.includes('icon:tool')) return IconTool
  if (remark.includes('icon:skin')) return IconSkin
  if (remark.includes('icon:tags')) return IconTags

  // 默认根据名称兜底
  const name = cat.categoryName || ''
  if (name.includes('裁')) return IconScissor
  if (name.includes('烫')) return IconFire
  if (name.includes('包') || name.includes('箱')) return IconGift
  if (name.includes('检') || name.includes('质')) return IconCheckCircle
  if (name.includes('辅') || name.includes('设')) return IconTool
  return IconTags
}

async function fetchCategories() {
  try {
    const res = await fetchProcessCategories()
    categoryList.value = res?.data || res || []
  } catch (e) {
    console.error('加载大类失败', e)
  }
}

async function fetchProcesses() {
  processLoading.value = true
  try {
    const params = {
      includeDisabled: includeDisabledProcess.value
    }
    if (selectedCategoryId.value) {
      params.categoryId = selectedCategoryId.value
    }
    const res = await fetchProcessList(params)
    processTableData.value = res?.data || res || []
  } catch (e) {
    Message.error('加载工序字典失败: ' + (e.message || '网络异常'))
  } finally {
    processLoading.value = false
  }
}

function formatRoutingTitle(record, realCount) {
  if (!record) return ''
  let name = record.routingName || '生产路线'
  // 强力正则：清洗所有单次或多次重复的 (x道工序)
  name = name.replace(/[\(（]\s*\d+\s*道工序\s*[\)）]/g, '').trim()
  const count = realCount != null && realCount > 0 ? realCount : (record.stepCount != null ? record.stepCount : 0)
  return count > 0 ? `${name} (${count}道工序)` : name
}
const formatCleanRoutingName = formatRoutingTitle

const processSearchText = ref('')

const filteredProcessTableData = computed(() => {
  let list = processTableData.value || []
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

const dictTotalHour = computed(() => {
  return filteredProcessTableData.value.reduce((acc, cur) => acc + (Number(cur.stdManHour) || 0), 0)
})

const dictTotalPrice = computed(() => {
  return filteredProcessTableData.value.reduce((acc, cur) => acc + (Number(cur.piecePrice) || 0), 0).toFixed(2)
})

function handleSelectCategory(key) {
  if (key === 'all') {
    selectedCategoryId.value = null
  } else {
    selectedCategoryId.value = Number(key)
  }
  fetchProcesses()
}

// --------------------- 新增/编辑工艺大类标准表单 ---------------------
const categoryModalVisible = ref(false)
const categoryFormSubmitting = ref(false)
const categoryForm = reactive({
  id: null,
  categoryCode: '',
  categoryName: '',
  iconKey: 'tags',
  sortNo: 10
})

function openAddCategoryModal() {
  categoryForm.id = null
  categoryForm.categoryCode = ''
  categoryForm.categoryName = ''
  categoryForm.iconKey = 'tags'
  categoryForm.sortNo = (categoryList.value.length + 1) * 10
  categoryModalVisible.value = true
}

function openEditCategoryModal(cat) {
  categoryForm.id = cat.id
  categoryForm.categoryCode = cat.categoryCode
  categoryForm.categoryName = cat.categoryName
  categoryForm.sortNo = cat.sortNo || 10
  const rem = cat.remark || ''
  const m = rem.match(/icon:([a-z]+)/)
  categoryForm.iconKey = m ? m[1] : 'tags'
  categoryModalVisible.value = true
}

async function handleSaveCategoryForm() {
  if (!categoryForm.categoryCode?.trim()) {
    Message.warning('请输入大类编码')
    return false
  }
  if (!categoryForm.categoryName?.trim()) {
    Message.warning('请输入大类名称')
    return false
  }
  categoryFormSubmitting.value = true
  try {
    const remarkVal = `icon:${categoryForm.iconKey}`
    await saveProcessCategory({
      id: categoryForm.id,
      categoryCode: categoryForm.categoryCode.trim().toUpperCase(),
      categoryName: categoryForm.categoryName.trim(),
      sortNo: categoryForm.sortNo || 0,
      remark: remarkVal
    })
    Message.success(categoryForm.id ? '工艺大类更新成功' : '新增工艺大类成功')
    categoryModalVisible.value = false
    await fetchCategories()
    return true
  } catch (err) {
    Message.error('保存失败: ' + (err.message || '系统错误'))
    return false
  } finally {
    categoryFormSubmitting.value = false
  }
}

async function handleDeleteCategory(catId) {
  try {
    await deleteProcessCategory(catId)
    Message.success('工艺大类删除成功')
    if (selectedCategoryId.value === catId) {
      selectedCategoryId.value = null
    }
    await fetchCategories()
    await fetchProcesses()
  } catch (err) {
    Message.error('删除大类失败: ' + (err.message || '系统错误'))
  }
}

async function openProcessDictModal() {
  processDictModalVisible.value = true
  await fetchCategories()
  await fetchProcesses()
}

async function handleInitDefaultDict() {
  initDictLoading.value = true
  try {
    await initDefaultProcess()
    Message.success('成功预置标准制衣大类与工序！')
    await fetchCategories()
    await fetchProcesses()
  } catch (e) {
    Message.error('预置失败: ' + (e.message || '系统错误'))
  } finally {
    initDictLoading.value = false
  }
}

async function handleDeleteProcess(id) {
  try {
    await deleteProcess(id)
    Message.success('操作成功！')
    fetchProcesses()
  } catch (e) {
    Message.error('删除/停用失败: ' + (e.message || '系统错误'))
  }
}

// --------------------- 弹窗 2: 单个工序编辑表单 ---------------------
const processEditModalVisible = ref(false)
const processFormSubmitting = ref(false)
const processForm = reactive({
  id: null,
  categoryId: null,
  processCode: '',
  processName: '',
  stdManHour: 120,
  piecePrice: 1.0,
  sortNo: 10,
  status: 1,
  remark: ''
})

function openAddProcessModal() {
  processForm.id = null
  processForm.categoryId = selectedCategoryId.value || (categoryList.value[0]?.id || null)
  processForm.processCode = ''
  processForm.processName = ''
  processForm.stdManHour = 120
  processForm.piecePrice = 1.0
  processForm.sortNo = (processTableData.value.length + 1) * 10
  processForm.status = 1
  processForm.remark = ''
  processEditModalVisible.value = true
}

function openEditProcessModal(record) {
  processForm.id = record.id
  processForm.categoryId = record.categoryId
  processForm.processCode = record.processCode
  processForm.processName = record.processName
  processForm.stdManHour = record.stdManHour
  processForm.piecePrice = record.piecePrice
  processForm.sortNo = record.sortNo
  processForm.status = record.status
  processForm.remark = record.remark || ''
  processEditModalVisible.value = true
}

async function handleSaveProcessForm() {
  if (!processForm.categoryId) {
    Message.warning('请选择所属工艺大类')
    return false
  }
  if (!processForm.processCode?.trim()) {
    Message.warning('请输入工序编码')
    return false
  }
  if (!processForm.processName?.trim()) {
    Message.warning('请输入工序名称')
    return false
  }

  processFormSubmitting.value = true
  try {
    await saveProcess({
      id: processForm.id,
      categoryId: processForm.categoryId,
      processCode: processForm.processCode.trim(),
      processName: processForm.processName.trim(),
      stdManHour: Number(processForm.stdManHour) || 0,
      piecePrice: Number(processForm.piecePrice) || 0,
      sortNo: processForm.sortNo || 0,
      status: processForm.status,
      remark: processForm.remark
    })
    Message.success('工序字典保存成功！')
    processEditModalVisible.value = false
    fetchProcesses()
  } catch (e) {
    Message.error('保存失败: ' + (e.message || '系统错误'))
  } finally {
    processFormSubmitting.value = false
  }
}

// --------------------- 弹窗 3: 从工序库添加工序到路线 ---------------------
const selectProcessModalVisible = ref(false)
const candidateProcesses = ref([])
const selectedProcessKeys = ref([])
const selectModalCategoryFilter = ref('all')
const insertTargetIndex = ref(null) // 支持插入到连线中间

async function fetchCandidateProcesses() {
  try {
    const params = { includeDisabled: false }
    if (selectModalCategoryFilter.value !== 'all') {
      params.categoryId = selectModalCategoryFilter.value
    }
    const res = await fetchProcessList(params)
    candidateProcesses.value = res?.data || res || []
  } catch (e) {
    console.error('加载工序候选失败', e)
  }
}

async function openSelectProcessModal(targetIndex = null) {
  insertTargetIndex.value = targetIndex
  selectedProcessKeys.value = []
  selectModalCategoryFilter.value = 'all'
  selectProcessModalVisible.value = true
  await fetchCategories()
  await fetchCandidateProcesses()
}

function openInsertProcessModal(targetIndex) {
  openSelectProcessModal(targetIndex)
}

function handleConfirmSelectProcesses() {
  if (selectedProcessKeys.value.length === 0) {
    Message.warning('请至少勾选一道工序')
    return
  }
  const selectedItems = candidateProcesses.value.filter(p => selectedProcessKeys.value.includes(p.id))
  const newSteps = selectedItems.map(p => ({
    processId: p.id,
    categoryId: p.categoryId,
    categoryName: p.categoryName,
    stepCode: p.processCode,
    stepName: p.processName,
    stdManHour: p.stdManHour || 0,
    piecePrice: p.piecePrice || 0,
    isQcPoint: 0,
    remark: p.remark || '',
    parallelGroup: pendingParallelGroup.value || null,
    tempKey: `new_${p.id}_${Date.now()}_${Math.random()}`
  }))

  if (insertTargetIndex.value != null && insertTargetIndex.value >= 0) {
    currentRoutingSteps.value.splice(insertTargetIndex.value, 0, ...newSteps)
  } else {
    currentRoutingSteps.value.push(...newSteps)
  }
  currentRoutingSteps.value = [...currentRoutingSteps.value]
  Message.success(`已添加 ${selectedItems.length} 道工序至当前路线，请点击【保存路线工序】生效`)
  selectProcessModalVisible.value = false
}

// --------------------- 弹窗 4: 更换已有工艺路线 ---------------------
const switchRoutingModalVisible = ref(false)
const candidateRoutings = ref([])
const selectedNewRoutingId = ref(null)
const switchRoutingLoading = ref(false)

async function openSwitchRoutingModal() {
  if (!currentRoutingBom.value) return
  selectedNewRoutingId.value = currentRoutingDetail.value?.routing?.id || null
  switchRoutingModalVisible.value = true
  try {
    const res = await fetchCandidateRoutings({
      productNumber: currentRoutingBom.value.productNumber
    })
    candidateRoutings.value = res?.data || res || []
  } catch (e) {
    Message.error('查询可选路线失败: ' + (e.message || '网络异常'))
  }
}

async function handleConfirmSwitchRouting() {
  if (!selectedNewRoutingId.value) {
    Message.warning('请选择要绑定的工艺路线')
    return
  }
  switchRoutingLoading.value = true
  try {
    await bindBomRouting({
      bomId: currentRoutingBom.value.id,
      routingId: selectedNewRoutingId.value
    })
    Message.success('成功更换绑定的工艺路线！')
    switchRoutingModalVisible.value = false
    await fetchLocalList()
    const updated = localRows.value.find(r => r.id === currentRoutingBom.value.id)
    if (updated) {
      openRoutingDrawer(updated)
    }
  } catch (e) {
    Message.error('更换路线失败: ' + (e.message || '系统错误'))
  } finally {
    switchRoutingLoading.value = false
  }
}

function handleTabChange(tab) {
  calcTableHeight()
  if (tab === 'kingdee' && kdRows.value.length === 0) {
    fetchKdList()
  } else if (tab === 'local') {
    fetchLocalList()
  }
}

function calcTableHeight() {
  nextTick(() => {
    const el = document.querySelector('.bom-container .tab-content')
    if (!el) return
    const top = el.getBoundingClientRect().top
    // 预留分页器与底边距，让横向滚动条落在分页器正上方
    tableHeight.value = Math.max(220, Math.floor(window.innerHeight - top - 96))
  })
}

function formatTime(t) {
  if (!t) return '-'
  return String(t).replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  if (route.query?.search) {
    localQuery.search = String(route.query.search).trim()
    activeTab.value = 'local'
  }
  fetchKdList()
  fetchLocalList()
  loadQcItemsCache()
  calcTableHeight()
  window.addEventListener('resize', calcTableHeight)
  // 表格内部滚动时浮层会脱离锚点，直接收起（capture 才能捕获内部 scroll）
  document.addEventListener('scroll', closePeekImmediately, true)
})

watch(() => route.query.search, (newSearch) => {
  if (newSearch !== undefined) {
    localQuery.search = String(newSearch || '').trim()
    activeTab.value = 'local'
    fetchLocalList()
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', calcTableHeight)
  document.removeEventListener('scroll', closePeekImmediately, true)
  clearTimeout(peekShowTimer)
  clearTimeout(peekHideTimer)
})
</script>

<style scoped>
.nowrap {
  white-space: nowrap;
}

/* ================= BOM 卡片（与 docs/ui-prototypes/bom-card.html 同源） ================= */
.bom-mini,
.bom-card {
  --sage-900: #1c4a3a;
  --sage-700: #2c6a51;
  --sage-500: #4e8c6d;
  --sage-100: #e7f0ea;
  --sage-050: #f2f7f3;
  --selvedge: #a8542a;
  --stitch: rgba(21, 96, 66, 0.30);
  --c-warning: #b45309;
  --c-warning-bg: #fffbeb;
  --c-neutral: #475569;
  --c-neutral-bg: #f1f5f9;
  --mono: ui-monospace, SFMono-Regular, Consolas, monospace;
}

/* ---- 悬浮小卡 ---- */
.bom-mini {
  position: fixed;
  z-index: 900;
  display: flex;
  flex-direction: column;
  width: 326px;
  overflow: hidden;
  background-color: var(--bg-surface);
  border: 1px solid #dfe7e3;
  border-radius: 14px;
  box-shadow: var(--shadow-float);
  cursor: pointer;
}
.bom-mini .mini-bar { display: block; height: 3px; background: var(--sage-500); }
.bom-mini.review .mini-bar { background: var(--c-warning); }
.bom-mini.unbound .mini-bar { background: var(--border-strong); }

.bom-mini .mini-head { display: flex; gap: 11px; padding: 13px 14px 10px; }
.bom-mini .garment-mark { width: 42px; height: 42px; border-radius: 9px; }
.bom-mini .garment-mark svg { width: 26px; height: 26px; }
.bom-mini .bom-no { font-size: 15px; }
.bom-mini .product-name { font-size: 12px; margin-top: 4px; }
.bom-mini .sub-line { font-size: 10.5px; margin-top: 5px; gap: 6px; }
.bom-mini .ver-tag, .bom-mini .status-tag { font-size: 9.5px; padding: 2px 6px; }
.bom-mini .status-tag .dot { width: 5px; height: 5px; }

.garment-mark {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--sage-050);
  border: 1px solid #d8e7dd;
  color: var(--sage-700);
}
.head-main { flex: 1; min-width: 0; }
.head-row1 { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }
.bom-no {
  font-family: var(--mono);
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--text-primary);
  line-height: 1.2;
}
.ver-tag {
  font-family: var(--mono);
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 5px;
  background: #eef4ff;
  color: #1e3a8a;
  border: 1px solid #cbdcff;
  white-space: nowrap;
}
.status-tag {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 10.5px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 5px;
  white-space: nowrap;
}
.status-tag .dot { width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
.status-tag.bound { background: var(--sage-100); color: var(--sage-900); border: 1px solid #c9dfd0; }
.status-tag.review { background: var(--c-warning-bg); color: var(--c-warning); border: 1px solid #fcd9a1; }
.status-tag.unbound { background: var(--c-neutral-bg); color: var(--c-neutral); border: 1px solid #d9e1ea; }
.product-name {
  overflow: hidden;
  font-weight: 600;
  color: var(--text-secondary);
  letter-spacing: 0.01em;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.sub-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
  color: var(--text-muted);
}
.sub-line .mono { font-family: var(--mono); color: var(--text-secondary); }
.sub-line .sep { color: var(--border-strong); }

.subs-mini {
  margin: 0 14px;
  padding: 9px 0 12px;
  border-top: 1px dashed var(--stitch);
}
.subs-mini .cap-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 5px;
}
.subs-mini .cap { font-size: 10px; letter-spacing: 0.04em; color: var(--text-muted); }
.subs-mini .cnt { font-size: 10px; font-weight: 700; color: var(--sage-700); }
.sub-row {
  display: flex;
  align-items: baseline;
  gap: 5px;
  padding: 3.5px 0;
  font-size: 11.5px;
}
.sub-row .nm {
  flex: 0 1 auto;
  min-width: 0;
  overflow: hidden;
  color: var(--text-secondary);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.sub-row .dots {
  flex: 1 1 auto;
  min-width: 6px;
  border-bottom: 1px dotted #cbd5e1;
  transform: translateY(-3px);
}
.sub-row .qt {
  font-family: var(--mono);
  font-size: 11px;
  font-weight: 700;
  color: var(--text-primary);
  white-space: nowrap;
}
.sub-row .qt em {
  margin-left: 1px;
  font-style: normal;
  font-size: 9.5px;
  font-weight: 500;
  color: var(--text-muted);
}
.sub-more {
  padding: 6px 0 0;
  font-size: 10.5px;
  font-weight: 600;
  color: var(--sage-700);
}

.mini-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: auto;
  padding: 9px 14px;
  border-top: 1px solid #edf1f4;
  background: var(--bg-subtle);
  font-size: 10.5px;
  color: var(--text-muted);
}
.mini-foot .go { flex: none; font-weight: 700; color: var(--sage-700); }

/* ---- 明细大卡 ---- */
.bom-card-layer {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 26px 18px;
  background: rgba(15, 23, 42, 0.44);
  -webkit-backdrop-filter: blur(2px);
  backdrop-filter: blur(2px);
}

.bom-card {
  position: relative;
  width: 840px;
  max-width: 95vw;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: var(--bg-surface);
  border: 1px solid #dfe7e3;
  border-radius: 16px;
  box-shadow: 0 32px 64px -16px rgba(15, 23, 42, 0.34);
}

/* 经典刺绣织唛顶栏与页脚固定 */
.bom-card .woven {
  flex: none;
}
.bom-card .card-foot {
  flex: none;
}

/* 卡片主体平滑滚动区：定制浅茶绿服装工单细滚动条 */
.bom-card-main-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  scrollbar-width: thin;
  scrollbar-color: rgba(44, 106, 81, 0.32) transparent;
}
.bom-card-main-scroll::-webkit-scrollbar {
  width: 6px;
}
.bom-card-main-scroll::-webkit-scrollbar-track {
  background: transparent;
}
.bom-card-main-scroll::-webkit-scrollbar-thumb {
  background-color: rgba(44, 106, 81, 0.28);
  border-radius: 6px;
}
.bom-card-main-scroll::-webkit-scrollbar-thumb:hover {
  background-color: rgba(44, 106, 81, 0.6);
}

/* 织唛条：全卡唯一带织物纹理的区域 (与 docs/ui-prototypes/bom-card.html 原型完全一致) */
.woven {
  position: relative;
  height: 34px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: var(--sage-900, #1c4a3a);
  background-image:
    repeating-linear-gradient(-45deg, transparent 0 3px, rgba(255,255,255,.055) 3px 4px),
    repeating-linear-gradient(0deg, transparent 0 2px, rgba(0,0,0,.10) 2px 3px),
    linear-gradient(100deg, var(--sage-900, #1c4a3a) 0%, var(--sage-700, #2c6a51) 62%, var(--sage-900, #1c4a3a) 100%);
  color: rgba(255,255,255,.92);
  border-top-left-radius: 16px;
  border-top-right-radius: 16px;
}
/* 赤耳：织唛上下两条细织边 */
.woven::before, .woven::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  height: 3px;
  background: repeating-linear-gradient(90deg, var(--selvedge, #a8542a) 0 5px, #f5e6d8 5px 7px, var(--selvedge, #a8542a) 7px 12px);
  opacity: .9;
}
.woven::before { top: 0; }
.woven::after { bottom: 0; }

.woven .brand {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: .16em;
  display: flex;
  align-items: center;
  gap: 9px;
  color: #ffffff;
}
.woven .brand .mark {
  width: 13px;
  height: 13px;
  border: 1.5px solid rgba(255,255,255,.85);
  border-radius: 2px;
  transform: rotate(45deg);
  display: inline-block;
}
.woven .right {
  display: flex;
  align-items: center;
  gap: 10px;
}
.woven .label-type {
  font-size: 10px;
  letter-spacing: .1em;
  color: rgba(255,255,255,.72);
  display: flex;
  align-items: center;
  gap: 6px;
}
.woven .label-type i {
  width: 5px;
  height: 5px;
  background: #e8c9a8;
  border-radius: 50%;
  display: inline-block;
}
.woven .print-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 22px;
  padding: 0 8px;
  border-radius: 4px;
  background: rgba(255,255,255,0.14);
  border: 1px solid rgba(255,255,255,0.28);
  color: #ffffff;
  font-size: 11px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.15s ease;
}
.woven .print-btn:hover {
  background: rgba(255,255,255,0.24);
}
.woven .close {
  width: 20px;
  height: 20px;
  border-radius: 5px;
  border: 1px solid rgba(255,255,255,.32);
  background: rgba(255,255,255,.10);
  color: #fff;
  font-size: 14px;
  line-height: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  padding: 0;
  transition: all 0.15s ease;
}
.woven .close:hover {
  background: rgba(255,255,255,.22);
}

/* 状态 accent：织唛条下方 2px 细线 */
.bom-card::before {
  content: "";
  position: absolute;
  top: 34px;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--sage-500, #4e8c6d);
  z-index: 2;
}
.bom-card.is-review::before {
  background: var(--c-warning, #b45309);
}
.bom-card.is-unbound::before {
  background: var(--c-neutral, #475569);
}

/* overflow-y:auto 会破坏圆角裁切，单独给首尾块补圆角 */
.bom-card-layer .bom-card .woven {
  border-top-left-radius: 16px;
  border-top-right-radius: 16px;
}
.bom-card-layer .bom-card .card-foot {
  border-bottom-left-radius: 16px;
  border-bottom-right-radius: 16px;
}

.card-head { display: flex; align-items: flex-start; gap: 14px; padding: 14px 20px 12px; }
.card-head .garment-mark { width: 56px; height: 56px; border-radius: 10px; }
.card-head .garment-mark svg { width: 34px; height: 34px; }
.card-head .bom-no { font-size: 19px; }
.card-head .product-name { margin-top: 5px; font-size: 13.5px; }
.card-head .sub-line { margin-top: 5px; font-size: 11.5px; gap: 8px; }

.head-side {
  flex: none;
  width: 220px;
  align-self: center;
  padding: 8px 12px;
  border: 1px solid #dce9e0;
  border-radius: 8px;
  background: var(--sage-050);
}
.head-side .hs-label {
  margin-bottom: 6px;
  font-size: 10px;
  letter-spacing: 0.02em;
  color: var(--text-muted);
}
.head-side .hs-bar { display: flex; height: 6px; gap: 2px; }
.head-side .hs-bar i { display: block; min-width: 3px; border-radius: 2px; }
.head-side .hs-bar .cut { background: #c99a5b; }
.head-side .hs-bar .sew { background: var(--sage-500); }
.head-side .hs-bar .pack { background: #7d9bb5; }
.head-side .hs-legend {
  margin-top: 6px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  font-size: 10px;
  color: var(--text-muted);
}
.head-side .hs-legend b { font-weight: 700; color: var(--text-secondary); white-space: nowrap; }

.stitch-divider {
  position: relative;
  height: 1px;
  margin: 0 20px;
  border-top: 1px dashed var(--stitch);
}
.stitch-divider::after {
  content: "";
  position: absolute;
  top: -3px;
  left: 50%;
  width: 7px;
  height: 7px;
  background: var(--bg-surface);
  border: 1px dashed var(--stitch);
  transform: translateX(-50%) rotate(45deg);
}

.metrics { display: grid; grid-template-columns: repeat(5, 1fr); padding: 9px 20px 10px; }
.metric { padding: 1px 10px; border-right: 1px solid #edf1f4; }
.metric:first-child { padding-left: 0; }
.metric:last-child { border-right: none; padding-right: 0; }
.metric .k {
  margin-bottom: 3px;
  font-size: 10px;
  letter-spacing: 0.04em;
  color: var(--text-muted);
}
.metric .v { font-size: 14px; font-weight: 700; color: var(--text-primary); line-height: 1.2; }
.metric .v.small { font-size: 12.5px; }
.metric .v.mono { font-family: var(--mono); }
.metric .v .unit { margin-left: 2px; font-size: 10.5px; font-weight: 500; color: var(--text-muted); }
.swatch {
  display: inline-block;
  width: 11px;
  height: 11px;
  margin-right: 6px;
  vertical-align: -1px;
  border: 1px solid rgba(0, 0, 0, 0.12);
  border-radius: 3px;
  background: #c0392b;
}
.size-chip {
  display: inline-block;
  min-width: 30px;
  padding: 2px 7px;
  font-size: 12px;
  font-weight: 700;
  text-align: center;
  color: #6b3fa0;
  background: #f7f2fd;
  border: 1px solid #d6c9ea;
  border-radius: 5px;
}

.block-pad { padding: 0 20px 16px; }

/* 阶段标识条：裁剪 → 缝制 → 包装 */
.stage-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.stage-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 11px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 700;
  border: 1px solid transparent;
}
.stage-chip.cut { background: #f2e3cd; color: #8a5a24; border-color: #e0c9a4; }
.stage-chip.sew { background: var(--sage-100, #e7f0ea); color: var(--sage-900, #1c4a3a); border-color: #c9dfd0; }
.stage-chip.pack { background: #dde8f2; color: #3a5c78; border-color: #c3d6e6; }
.stage-chip .stage-dot { width: 7px; height: 7px; border-radius: 50%; background: currentColor; }
.stage-chip .stage-count { font-family: var(--font-mono, monospace); font-size: 10px; opacity: .8; }
.read-only-hint { font-size: 11px; color: var(--text-muted); }

/* ================= BOM 弹窗只读展示（工艺路线图 + 工序表） ================= */
.routing-summary {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  margin-bottom: 12px; padding: 9px 14px;
  background: var(--bg-subtle); border: 1px solid var(--border-subtle); border-radius: 8px;
}
.rs-left { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; min-width: 0; }
.rs-no { font-size: 13px; font-weight: 700; }
.rs-name { font-size: 12.5px; font-weight: 600; color: var(--text-secondary); }
.rs-sep { width: 1px; height: 14px; background: var(--border-subtle); }
.rs-routing { font-size: 12px; font-weight: 600; color: var(--accent-primary); }
.rs-right { display: flex; gap: 7px; flex: none; }

.ro-flow {
  padding: 14px 16px 16px; margin-bottom: 12px;
  background: linear-gradient(180deg, var(--bg-subtle) 0%, var(--bg-surface) 100%);
  border: 1px solid var(--border-subtle); border-radius: 11px;
}
.ro-flow-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.ro-flow-head h4 { margin: 0; font-size: 12px; }
.ro-badge {
  padding: 3px 9px; border-radius: 20px; font-size: 10px; font-weight: 700;
  color: var(--sage-700, #2c6a51); background: var(--sage-100, #e7f0ea);
}
.ro-empty {
  padding: 22px; text-align: center; font-size: 11.5px; color: var(--text-muted);
  border: 1px dashed var(--border-subtle); border-radius: 9px;
}

.ro-track { display: flex; flex-wrap: wrap; align-items: center; gap: 9px 5px; }
.ro-node {
  position: relative; width: 186px; padding: 8px 10px 8px 8px;
  background: var(--bg-surface); border: 1px solid var(--border-subtle);
  border-left-width: 3px; border-radius: 9px;
}
.ro-node.cut { border-left-color: #c99a5b; }
.ro-node.sew { border-left-color: var(--sage-500, #4e8c6d); }
.ro-node.pack { border-left-color: #7d9bb5; }
.ro-node-top { display: flex; align-items: center; gap: 5px; margin-bottom: 5px; }
.ro-step {
  padding: 1px 6px; border-radius: 4px; font-family: var(--font-mono, monospace);
  font-size: 9px; font-weight: 700; background: var(--accent-primary); color: #fff;
}
.ro-cat { padding: 1px 5px; border-radius: 4px; font-size: 8.5px; font-weight: 700; }
.ro-cat.cut { background: #f2e3cd; color: #8a5a24; }
.ro-cat.sew { background: var(--sage-100, #e7f0ea); color: var(--sage-900, #1c4a3a); }
.ro-cat.pack { background: #dde8f2; color: #3a5c78; }
.ro-qc { margin-left: auto; font-size: 8px; font-weight: 700; padding: 1px 4px; border-radius: 3px; }
.ro-qc.on { background: #fee2e2; color: #dc2626; }
.ro-qc.off { background: var(--bg-subtle); color: var(--border-strong); }
.ro-name { font-size: 11.5px; font-weight: 600; line-height: 1.35; }
.ro-foot {
  display: flex; gap: 9px; margin-top: 5px;
  font-family: var(--font-mono, monospace); font-size: 9.5px; color: var(--text-muted);
}
.ro-foot b { color: var(--sage-700, #2c6a51); font-weight: 700; }
.ro-arrow {
  position: relative; flex: none; width: 20px; height: 1.5px; background: var(--stitch-color, rgba(21, 96, 66, .3));
}
.ro-arrow::after {
  content: ""; position: absolute; right: -1px; top: -3.5px;
  border-left: 6px solid var(--sage-500, #4e8c6d);
  border-top: 4px solid transparent; border-bottom: 4px solid transparent;
}

.ro-para {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 8px 11px 11px;
  background: rgba(22, 93, 255, .05);
  border: 1.5px dashed var(--accent-primary);
  border-radius: 11px;
}
.ro-para-head {
  align-self: flex-start;
  padding: 1px 8px;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: .06em;
  color: var(--accent-primary);
  background: #e0ebff;
  border-radius: 3px;
}
.ro-para-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.ro-para-lbl {
  writing-mode: vertical-rl; font-size: 9px; font-weight: 700; letter-spacing: .12em;
  color: var(--accent-primary); background: #e0ebff; padding: 3px 2px; border-radius: 3px; margin-right: 6px;
}
.ro-para-fork { flex: none; width: 26px; display: flex; align-items: center; }
.ro-para-col { display: flex; flex-direction: column; gap: 8px; flex: 1; min-width: 0; }

.ro-table-wrap {
  padding: 14px 16px 16px;
  border: 1px solid var(--border-subtle); border-radius: 11px;
}
.ro-table { width: 100%; border-collapse: collapse; font-size: 11.5px; }
.ro-table th {
  padding: 8px 10px; font-size: 10px; font-weight: 700; letter-spacing: .04em; text-align: left;
  color: var(--text-muted); background: var(--bg-subtle); border-bottom: 1px solid var(--border-subtle);
}
.ro-table td { padding: 8px 10px; border-bottom: 1px solid var(--border-subtle); color: var(--text-secondary); }
.ro-table tr:last-child td { border-bottom: none; }
.ro-table .c { text-align: center; }
.ro-table .mono { font-family: var(--font-mono, monospace); font-size: 11px; }
.ro-table .money { font-family: var(--font-mono, monospace); font-weight: 700; color: var(--sage-700, #2c6a51); }
.ro-table .muted { color: var(--text-muted); }
.chip { display: inline-block; padding: 2px 7px; border-radius: 4px; font-size: 10px; font-weight: 700; }
.chip.cut { background: #f2e3cd; color: #8a5a24; }
.chip.sew { background: var(--sage-100, #e7f0ea); color: var(--sage-900, #1c4a3a); }
.chip.pack { background: #dde8f2; color: #3a5c78; }
.qc-dot {
  display: inline-flex; align-items: center; justify-content: center;
  width: 17px; height: 17px; border-radius: 50%; font-size: 9px; font-weight: 700;
}
.qc-on { background: #fee2e2; color: #dc2626; }
.qc-off { background: var(--bg-subtle); color: var(--border-strong); }
.block-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}
.block-title-row h4 {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);
}
.block-empty {
  padding: 18px;
  font-size: 11.5px;
  text-align: center;
  color: var(--text-muted);
  border: 1px dashed var(--border-subtle);
  border-radius: 10px;
  background: var(--bg-subtle);
}
.sum-chips { display: flex; align-items: center; flex-wrap: wrap; gap: 7px; }
.sum-chip {
  padding: 3px 9px;
  font-family: var(--mono);
  font-size: 10.5px;
  font-weight: 700;
  color: var(--sage-900);
  background: var(--sage-050);
  border: 1px solid #d8e7dd;
  border-radius: 5px;
}

/* ================= 方案 A：分层工段拓扑流 (Stage Column Topology) ================= */
.cat-capsules-inline {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.cat-dot-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
}

.stage-topology-wrapper {
  background: #fbfdfc;
  border: 1px solid #dce8e0;
  border-radius: 10px;
  padding: 10px 12px;
  margin-top: 4px;
}
.stage-col-grid {
  display: flex;
  align-items: stretch;
  gap: 10px;
}
.stage-col-panel {
  flex: 1;
  min-width: 0;
  position: relative;
  background: #ffffff;
  border: 1px solid #e2ece5;
  border-top-width: 3px;
  border-radius: 7px;
  display: flex;
  flex-direction: column;
}
.scp-header {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 5px 8px;
  font-size: 11px;
  font-weight: 700;
  border-top-left-radius: 4px;
  border-top-right-radius: 4px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
}
.scp-icon {
  font-size: 12px;
}
.scp-name {
  flex: 1;
}
.scp-meta {
  font-size: 9.5px;
  opacity: 0.85;
  font-family: var(--mono);
}
.scp-nodes {
  padding: 8px 7px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
}

/* 并行分支组：同一工段内多部件并行横向并排 */
.stage-parallel-box {
  background: rgba(78, 140, 109, 0.04);
  border: 1.5px dashed #34d399;
  border-radius: 7px;
  padding: 6px 5px 5px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.spb-tag {
  font-size: 9.5px;
  font-weight: 700;
  color: #059669;
  letter-spacing: 0.03em;
  background: #ecfdf5;
  border-radius: 4px;
  padding: 1.5px 5px;
  align-self: flex-start;
}
.spb-branches-row {
  display: flex;
  flex-direction: row;
  align-items: stretch;
  gap: 6px;
}
.spb-branch-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.75);
  border: 1px solid #d1fae5;
  border-radius: 6px;
  padding: 4px;
  gap: 4px;
}
.spb-branch-badge {
  font-size: 9px;
  font-weight: 700;
  color: #047857;
  text-align: center;
  background: #ecfdf5;
  border-radius: 3px;
  padding: 1.5px 3px;
  letter-spacing: 0.01em;
}
.spb-branch-steps {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
}
.spb-step-arrow {
  text-align: center;
  font-size: 10px;
  color: #10b981;
  line-height: 1;
  margin: 0;
}
.spb-row {
  display: flex;
  align-items: stretch;
  gap: 6px;
}
.stage-node-item.is-in-parallel {
  width: 100%;
}

.stage-node-item {
  position: relative;
  background: #fbfcfc;
  border: 1px solid #d8e5dd;
  border-left-width: 3.5px;
  border-radius: 6px;
  padding: 5px 8px 5px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
  transition: all 0.15s ease;
}
.stage-node-item:hover {
  background: #ffffff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);
  border-color: #cbdad1;
}
.stage-node-item.cat-cut {
  border-left-color: #d97706;
}
.stage-node-item.cat-sew {
  border-left-color: #059669;
}
.stage-node-item.cat-pack {
  border-left-color: #2563eb;
}
.stage-node-item.is-qc {
  background: #fffcf9;
}
.sni-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 2px;
}
.sni-seq {
  font-family: var(--mono);
  font-size: 10px;
  font-weight: 700;
  color: var(--text-muted);
}
.sni-qc {
  font-size: 8.5px;
  font-weight: 700;
  padding: 1px 4px;
  border-radius: 3px;
  color: #dc2626;
  background: #fee2e2;
  border: 1px solid #fecaca;
}
.sni-name {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.35;
  margin-bottom: 3px;
  word-break: break-all;
}
.sni-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-family: var(--mono);
  font-size: 10px;
  color: var(--text-muted);
}
.sni-time {
  color: var(--text-secondary);
}
.sni-price {
  color: #059669;
  font-weight: 600;
}
.sni-inner-arrow {
  display: flex;
  justify-content: center;
  margin-top: 3px;
  color: #94a3b8;
  font-size: 10px;
  line-height: 1;
}
.scp-col-bridge {
  position: absolute;
  right: -9px;
  top: 50%;
  transform: translateY(-50%);
  width: 15px;
  height: 15px;
  border-radius: 50%;
  background: #ffffff;
  border: 1px solid #d2ded7;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 9px;
  color: #4e8c6d;
  font-weight: 700;
  z-index: 5;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}

.bypass-route-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding: 5px 10px;
  background: #fff8eb;
  border: 1px dashed #f59e0b;
  border-radius: 6px;
  font-size: 10.5px;
}
.bypass-badge {
  color: #d97706;
  font-weight: 700;
  flex: none;
}
.bypass-desc {
  color: #92400e;
}

/* 商品图片：有图时替换 T恤剪影 */
.garment-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: inherit;
}

.subs-table-wrap {
  min-height: 220px;
  max-height: 480px;
  overflow-y: auto;
  border: 1px solid #eef2f5;
  border-radius: 8px;
  scrollbar-width: thin;
  scrollbar-color: rgba(44, 106, 81, 0.25) transparent;
}
.subs-table-wrap::-webkit-scrollbar {
  width: 5px;
}
.subs-table-wrap::-webkit-scrollbar-thumb {
  background-color: rgba(44, 106, 81, 0.22);
  border-radius: 4px;
}

.subs-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 11.5px;
}
.subs-table th {
  padding: 6px 9px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-align: left;
  color: var(--text-muted);
  background: var(--bg-subtle);
  border-bottom: 1px solid #e2e9ef;
  position: sticky;
  top: 0;
  z-index: 1;
}
.subs-table td {
  padding: 5px 9px;
  vertical-align: middle;
  color: var(--text-secondary);
  border-bottom: 1px solid #f1f5f8;
}
.subs-table tr:last-child td { border-bottom: none; }
.subs-table .center { text-align: center; }
.subs-table .mono { font-family: var(--mono); font-size: 11px; }
.subs-table .qty {
  font-family: var(--mono);
  font-weight: 700;
  text-align: right;
  white-space: nowrap;
  color: var(--text-primary);
}
.subs-table .bar-cell { width: 90px; }
.subs-table .b {
  height: 4px;
  overflow: hidden;
  background: #edf1f4;
  border-radius: 3px;
}
.subs-table .b i { display: block; height: 100%; background: var(--sage-500); border-radius: 3px; }
.mini-swatch {
  display: inline-block;
  width: 9px;
  height: 9px;
  margin-right: 5px;
  vertical-align: 0;
  border: 1px solid rgba(0, 0, 0, 0.12);
  border-radius: 2px;
  background: #c0392b;
}
.muted { color: #94a3b8; }

.instruction-td {
  max-width: 320px;
}
.instruction-text {
  font-size: 11px;
  color: var(--color-text-2, #4e5969);
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: normal;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.qc-badge-list {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 4px;
}
.qc-item-sub-tag {
  display: inline-flex;
  align-items: center;
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(var(--primary-6), 0.08);
  color: rgb(var(--primary-6));
  border: 1px solid rgba(var(--primary-6), 0.2);
  line-height: 1.3;
}
.qc-default-tag {
  display: inline-flex;
  align-items: center;
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  background: #fff7e8;
  color: #ff7d00;
  border: 1px solid #ffd591;
  line-height: 1.3;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 20px;
  font-size: 11px;
  color: var(--text-muted);
  background: var(--bg-subtle);
  border-top: 1px solid #edf1f4;
}
.card-foot .sync { display: flex; align-items: center; gap: 7px; }
.card-foot .sync i {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--sage-500);
}
.card-foot .formula {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  color: var(--sage-700);
}
.card-foot .formula .arrow { font-family: var(--mono); }

.peek-fade-enter-active,
.peek-fade-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.peek-fade-enter-from,
.peek-fade-leave-to {
  opacity: 0;
  transform: translateY(4px);
}

.op-wrap {
  display: flex;
  justify-content: center;
  width: 100%;
}

.bom-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.tab-content {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 16px;
}

.tab-content > .data-table {
  flex: 1;
  min-height: 0;
}

.tab-content :deep(.arco-table) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.tab-content :deep(.arco-table-container) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.tab-content :deep(.arco-table-content) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.tab-content :deep(.arco-table-body) {
  flex: 1;
  min-height: 0;
  overflow-y: auto !important;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
  flex: none;
}

.filter-actions {
  margin-left: auto;
  display: flex;
  gap: 10px;
}

/* 统一高级工具栏样式 (对齐 ProductArchive / Team 标杆：左独立胶囊搜索条 + 右外部操作) */
.toolbar-ux {
  position: relative !important;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 0;
  margin-bottom: 12px;
  background: transparent;
  border: none;
}

.toolbar-ux .toolbar-left {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.03);
  flex: 0 1 auto;
  min-width: 0;
}

.bom-local-subhead {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 14px;
  margin-bottom: 10px;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 10px 10px 0 0;
}
.bom-local-subhead .subhead-info {
  font-size: 13px;
  color: #64748b;
  font-weight: 500;
}

/* 滑动胶囊分段控制器（2档 / 3档） */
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
.segmented-switch-3 {
  grid-template-columns: repeat(3, 1fr);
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
.segmented-thumb-3 {
  width: calc(33.3333% - 2px);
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

.toolbar-ux .toolbar-right {
  position: static !important;
  top: auto !important;
  right: auto !important;
  display: flex !important;
  align-items: center !important;
  gap: 10px !important;
  margin-left: auto !important;
  flex: none !important;
  z-index: 2;
}

.toolbar-ux .list-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
  white-space: nowrap;
}

.toolbar-ux .list-count {
  font-size: 12px;
  color: var(--color-text-3);
  white-space: nowrap;
}

/* 一体化内嵌搜索栏（完全融入无割裂感） */
.toolbar-ux .search-composite {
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
.toolbar-ux .search-composite:hover {
  border-color: var(--color-border-3, #c9cdd4);
}
.toolbar-ux .search-composite:focus-within {
  border-color: rgb(var(--primary-6));
  box-shadow: 0 0 0 2px rgba(var(--primary-6), 0.12);
  background: var(--color-bg-2, #ffffff);
}

.toolbar-ux .search-composite :deep(.composite-select) {
  width: 112px !important;
  flex: 0 0 112px !important;
}
.toolbar-ux .search-composite :deep(.composite-select .arco-select-view) {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  padding: 0 2px 0 10px !important;
  height: 30px !important;
  line-height: 30px !important;
}
.toolbar-ux .search-composite :deep(.composite-select .arco-select-view-value) {
  font-size: 13px !important;
  color: var(--color-text-2) !important;
  font-weight: 400 !important;
  overflow: visible !important;
  white-space: nowrap !important;
  text-overflow: clip !important;
}
.toolbar-ux .search-composite :deep(.composite-select .arco-select-view-suffix) {
  color: var(--color-text-4) !important;
  font-size: 12px !important;
}

.toolbar-ux .search-composite .composite-divider {
  width: 1px;
  height: 14px;
  background: var(--color-border-2, #e5e6eb);
  flex: 0 0 1px;
  margin: 0 6px 0 2px;
}

.toolbar-ux .search-composite .search-ico {
  color: var(--color-text-4, #86909c);
  font-size: 14px;
  flex: 0 0 14px;
  margin-right: 6px;
  pointer-events: none;
}

.toolbar-ux .search-composite .composite-input {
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
.toolbar-ux .search-composite .composite-input::placeholder {
  color: var(--color-text-4, #86909c);
}

.toolbar-ux .search-composite .search-clear {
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
.toolbar-ux .search-composite .search-clear:hover {
  background: var(--color-fill-3);
  color: var(--color-text-1);
}

.toolbar-ux .filter-select {
  width: 120px !important;
  flex: 0 0 120px !important;
}
.toolbar-ux .filter-select :deep(.arco-select-view) {
  background: var(--color-fill-1);
  border-color: transparent;
  border-radius: 8px;
}

.toolbar-ux .search-box {
  position: relative;
  display: flex;
  align-items: center;
  width: 280px;
  flex: 0 0 280px;
}
.toolbar-ux .search-ico {
  position: absolute;
  left: 10px;
  color: var(--color-text-3);
  pointer-events: none;
}
.toolbar-ux .search-input {
  width: 100%;
  height: 32px;
  padding: 0 30px 0 32px;
  font-size: 13px;
  color: var(--color-text-1);
  background: var(--color-fill-1);
  border: 1px solid transparent;
  border-radius: 8px;
  outline: none;
  transition: all 0.15s;
}
.toolbar-ux .search-input::placeholder {
  color: var(--color-text-4);
}
.toolbar-ux .search-input:focus {
  background: var(--color-bg-2);
  border-color: rgb(var(--primary-6));
}
.toolbar-ux .search-clear {
  position: absolute;
  right: 10px;
  width: 16px;
  height: 16px;
  line-height: 14px;
  text-align: center;
  color: var(--color-text-3);
  background: var(--color-fill-2);
  border: none;
  border-radius: 50%;
  cursor: pointer;
}

.data-table {
  border-radius: 4px;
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

.detail-table-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.table-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-1);
}

/* ================= 主表格固定列防穿透与防截断 ================= */
.op-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  white-space: nowrap;
}

.routing-status-cell {
  display: flex;
  justify-content: center;
  width: 100%;
}

.ellipsis-tag {
  display: inline-flex;
  align-items: center;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 核心修复：固定列实底背景与阴影，表头继承主题微色调，数据行纯白实底，彻底杜绝文字穿透 */
:deep(.arco-table-th-fixed-right) {
  background-color: var(--bg-subtle) !important;
  color: var(--text-muted) !important;
  position: sticky !important;
  right: 0 !important;
  z-index: 12 !important;
}

:deep(.arco-table-td-fixed-right),
:deep(.local-bom-table .arco-table-cell-fixed-right) {
  background-color: var(--color-bg-2, #ffffff) !important;
  box-shadow: -6px 0 10px -8px rgba(15, 23, 42, 0.25);
  position: sticky !important;
  right: 0 !important;
  z-index: 10 !important;
}

/* ================= 工艺路线连线编排 (Flow Studio) ================= */
.routing-studio-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 10px 16px;
  margin-bottom: 14px;
}

.studio-bar-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.flow-kpi-group {
  display: flex;
  align-items: center;
  gap: 14px;
}

.kpi-tag {
  font-size: 13px;
  color: var(--color-text-2);
}

.kpi-num {
  font-weight: 600;
  color: var(--color-text-1);
}

.kpi-num.price {
  color: #ff5722;
}

/* 画线流程画布容器 */
.flow-canvas-container {
  min-height: 480px;
  background-color: #f7f9fc;
  background-image: radial-gradient(#d0d7de 1.5px, transparent 1.5px);
  background-size: 20px 20px;
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 24px;
  overflow-x: auto;
}

.flow-empty-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 0;
}

.flow-pipeline {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: y 24px;
  row-gap: 28px;
}

.flow-node-item {
  display: inline-flex;
}

/* 流程节点卡片 */
.flow-card {
  width: 230px;
  background: #ffffff;
  border: 1.5px solid var(--color-border-2);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  position: relative;
  transition: all 0.2s cubic-bezier(0.34, 0.69, 0.1, 1);
}

.flow-card:hover {
  border-color: #165dff;
  box-shadow: 0 8px 20px rgba(22, 93, 255, 0.15);
  transform: translateY(-2px);
}

.flow-card.is-qc {
  border-color: #ff7d00;
  background: linear-gradient(180deg, #fffcf7 0%, #ffffff 100%);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.step-badge {
  background: #165dff;
  color: #ffffff;
  font-size: 11px;
  font-weight: 700;
  padding: 2px 7px;
  border-radius: 4px;
  letter-spacing: 0.5px;
}

.card-badges {
  display: flex;
  align-items: center;
  gap: 4px;
}

.qc-pill {
  cursor: pointer;
  user-select: none;
}

.card-main {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.card-step-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-step-code {
  font-size: 11px;
  color: var(--color-text-3);
  background: var(--color-fill-2);
  padding: 1px 6px;
  border-radius: 3px;
  display: inline-block;
  align-self: flex-start;
}

.card-params {
  display: flex;
  justify-content: space-between;
  background: var(--color-fill-1);
  border-radius: 6px;
  padding: 6px 8px;
}

.param-row {
  display: flex;
  align-items: center;
  gap: 4px;
}

.param-lbl {
  font-size: 11px;
  color: var(--color-text-3);
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 2px;
  border-top: 1px dashed var(--color-border-2);
  padding-top: 6px;
}

/* 连线与快速插入桩 (画线核心) */
.flow-line-connector {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 4px;
}

.line-inner {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}

.line-svg {
  display: block;
}

.line-insert-btn {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 1px solid #165dff;
  background: #ffffff;
  color: #165dff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  box-shadow: 0 2px 6px rgba(22, 93, 255, 0.2);
  transition: all 0.2s;
  padding: 0;
}

.line-insert-btn:hover {
  background: #165dff;
  color: #ffffff;
  transform: translate(-50%, -50%) scale(1.15);
}

/* 尾部追加工序虚线卡片 */
.flow-append-card {
  width: 140px;
  height: 140px;
  border: 2px dashed #c9cdd4;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.6);
  transition: all 0.2s;
}

.flow-append-card:hover {
  border-color: #165dff;
  background: rgba(22, 93, 255, 0.04);
}

.append-icon-circle {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #e8f3ff;
  color: #165dff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  margin-bottom: 8px;
}

.append-txt {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.append-sub {
  font-size: 11px;
  color: var(--color-text-4);
}

/* ================= 工序字典弹窗 (基础主数据) ================= */
.process-dict-container {
  display: flex;
  gap: 20px;
  min-height: 540px;
}

.category-sidebar {
  width: 260px;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  padding: 14px 12px;
  display: flex;
  flex-direction: column;
}

.category-sidebar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--color-border-2);
}

.category-sidebar-title {
  font-weight: 600;
  font-size: 14px;
  color: var(--color-text-1);
  display: flex;
  align-items: center;
}

.category-list-box {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
  overflow-y: auto;
}

.category-nav-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
}

.category-nav-item:hover {
  background: var(--color-fill-2);
}

.category-nav-item.active {
  background: rgba(22, 93, 255, 0.08);
  border-color: rgba(22, 93, 255, 0.3);
  color: #165dff;
}

.cat-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cat-icon-badge {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  color: #165dff;
}

.cat-icon-badge.badge-all {
  background: #e8f3ff;
  color: #165dff;
}

.cat-text-group {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.cat-name {
  font-size: 13px;
  font-weight: 500;
}

.cat-code {
  font-size: 11px;
  color: var(--color-text-3);
}

.cat-right {
  display: flex;
  align-items: center;
  gap: 6px;
}

.cat-actions {
  display: none;
}

.category-nav-item:hover .cat-actions {
  display: flex;
  align-items: center;
}

.cat-action-btn {
  padding: 0 4px !important;
  height: 20px !important;
}

.category-sidebar-footer {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--color-border-2);
}

.preset-btn {
  font-weight: 500;
  border-color: rgba(22, 93, 255, 0.35);
  background: var(--color-bg-2);
}

.preset-tip {
  margin-top: 6px;
  font-size: 11px;
  color: var(--color-text-4);
  text-align: center;
}

/* 右侧内容面板与工序表格 (自然滚动，表头表体绝对对齐) */
.process-main-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 560px;
  overflow-x: auto;
  overflow-y: auto;
}

.process-table {
  width: 100%;
}
:deep(.process-table .arco-table-container),
:deep(.process-table .arco-table-content) {
  width: 100%;
}

:deep(.process-table .arco-table-th),
:deep(.kd-bom-table .arco-table-th),
:deep(.local-bom-table .arco-table-th) {
  position: sticky;
  top: 0;
  z-index: 2;
  background-color: var(--bg-subtle) !important;
  color: var(--text-muted) !important;
  font-weight: 600;
}

.process-kpi-bar {
  display: flex;
  align-items: center;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  padding: 8px 16px;
  gap: 16px;
}

.kpi-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.kpi-label {
  font-size: 12px;
  color: var(--color-text-3);
}

.kpi-value {
  font-size: 14px;
}

.process-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.toolbar-left {
  display: flex;
  align-items: center;
}

.code-pill {
  display: inline-block;
  padding: 2px 6px;
  background: var(--color-fill-2);
  border-radius: 4px;
  font-size: 12px;
}

/* 工艺大类图标选择器网格 */
.icon-selector-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  width: 100%;
}

.icon-option {
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  padding: 8px 4px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  background: var(--color-bg-2);
}

.icon-option:hover {
  border-color: #165dff;
  background: rgba(22, 93, 255, 0.04);
}

.icon-option.selected {
  border-color: #165dff;
  background: #e8f3ff;
  color: #165dff;
  font-weight: 600;
}

.icon-glyph {
  font-size: 20px;
  margin-bottom: 4px;
}

.icon-lbl {
  font-size: 12px;
}

/* ================= 并行分支组：分叉线 + 多分支并排 ================= */
.flow-parallel-group {
  display: flex;
  align-items: stretch;
  padding: 12px 14px 12px 6px;
  background: rgba(22, 93, 255, 0.05);
  border: 1.5px dashed #165dff;
  border-radius: 12px;
}
.flow-parallel-group::before {
  content: "并行";
  align-self: flex-start;
  margin: -4px 0 0 -2px;
  padding: 1px 7px;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: #165dff;
  background: #e0ebff;
  border-radius: 3px;
  writing-mode: vertical-rl;
}
.parallel-fork {
  flex: none;
  width: 40px;
  display: flex;
  align-items: center;
}
.fork-svg {
  width: 40px;
  overflow: visible;
}
.parallel-cards-col {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex: 1;
  min-width: 0;
}
.parallel-card {
  border-left: 3px solid #165dff;
  background: #f5f8ff;
}
.parallel-label {
  display: inline-block;
  margin-left: 6px;
  padding: 1px 5px;
  font-size: 9px;
  font-weight: 700;
  color: #165dff;
  background: #e0ebff;
  border-radius: 3px;
}
.parallel-add-branch {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 9px;
  font-size: 12px;
  color: #165dff;
  background: transparent;
  border: 1.5px dashed #165dff;
  border-radius: 8px;
  cursor: pointer;
}
.parallel-add-branch:hover {
  background: #eaf1ff;
}
</style>

<style>
/* 全局：弹层遮罩加背景模糊（Arco 弹层渲染到 body，scoped 样式盖不到） */
.arco-modal-mask,
.arco-drawer-mask {
  background-color: rgba(15, 23, 42, 0.45) !important;
  -webkit-backdrop-filter: blur(4px);
  backdrop-filter: blur(4px);
}

/* 工艺路线弹窗：全屏，内容区占满剩余高度 */
.routing-modal {
  padding-bottom: 0;
}

/* 工序字典弹窗：确保 wrapper 全屏并居中，遮罩完全覆盖屏幕，宽度仅作用在内部 modal 上 */
.arco-modal-wrapper.process-dict-modal {
  inset: 0 !important;
  width: 100vw !important;
  max-width: 100vw !important;
  height: 100vh !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
}
.process-dict-modal .arco-modal,
.arco-modal.process-dict-modal {
  width: 1180px !important;
  max-width: 92vw !important;
  margin: 0 auto !important;
}
.process-dict-modal .arco-modal-body {
  max-height: calc(100vh - 140px);
  overflow: auto;
  padding-top: 8px;
}
/* 容器自适应，避免表格把弹窗撑出边界 */
.process-dict-modal .process-dict-container {
  min-width: 0;
}
.process-dict-modal .process-main-content {
  min-width: 0;
  overflow-x: auto;
}
.routing-modal .arco-modal-body {
  max-height: calc(100vh - 108px);
  overflow-y: auto;
  overflow-x: auto;
}
.routing-modal .drawer-body,
.routing-modal .ro-table-wrap,
.routing-modal .ro-flow {
  max-width: 100%;
}
/* 路线名称等长文本正常换行，不要逐字竖排 */
.routing-modal .arco-descriptions-item-value {
  white-space: normal;
  word-break: break-word;
}

/* 醒目提醒与状态增强 */
.routing-status-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}
.unbound-status-box {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.unbound-tag {
  font-weight: 600;
  cursor: pointer;
  border: 1px solid #ff4d4f;
  animation: pulse-border 2s infinite;
}
.quick-config-btn {
  font-size: 11.5px;
  padding: 0 4px;
  font-weight: 600;
}
.tag-urgent {
  font-weight: 700 !important;
  cursor: pointer;
  border: 1px solid #fa8c16 !important;
  background-color: #fff7e6 !important;
}
@keyframes pulse-border {
  0% { box-shadow: 0 0 0 0 rgba(255, 77, 79, 0.4); }
  70% { box-shadow: 0 0 0 4px rgba(255, 77, 79, 0); }
  100% { box-shadow: 0 0 0 0 rgba(255, 77, 79, 0); }
}

/* BOM 明细大卡顶部警示 Banner */
.bom-card-alert-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 16px;
  background: linear-gradient(90deg, #fffbe6 0%, #fff1b8 100%);
  border-bottom: 1px solid #ffe58f;
  color: #ad4e00;
}
.bcab-left {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}
.bcab-icon {
  font-size: 16px;
  color: #fa8c16;
  flex: none;
}
.bcab-text b {
  color: #d46b08;
}

/* BOM 明细大卡内未配置工艺空态 */
.card-empty-routing {
  background: #fff;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  padding: 24px 20px;
  text-align: center;
  margin: 8px 0;
}
.cer-badge {
  display: inline-block;
  padding: 3px 10px;
  font-size: 12px;
  font-weight: 600;
  color: #cf1322;
  background: #fff1f0;
  border: 1px solid #ffa39e;
  border-radius: 12px;
  margin-bottom: 8px;
}
.cer-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-1);
  margin-bottom: 6px;
}
.cer-desc {
  font-size: 12px;
  color: var(--color-text-3);
  max-width: 520px;
  margin: 0 auto 14px;
  line-height: 1.6;
}
.cer-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
}

/* 数据源切换胶囊：更加显眼、高质感、融入卡片 */
.bom-tab-switcher-hero {
  border-radius: 8px;
  background: var(--color-fill-2);
  border: 1px solid var(--color-border-2);
  padding: 3px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
}
.bom-tab-switcher-hero :deep(.arco-radio-button) {
  border-radius: 6px;
  font-weight: 500;
  padding: 0 12px;
  height: 28px;
  line-height: 28px;
  font-size: 13px;
  transition: all 0.2s ease;
  color: var(--color-text-2);
}
.bom-tab-switcher-hero :deep(.arco-radio-button:hover) {
  color: rgb(var(--primary-6));
}
.bom-tab-switcher-hero :deep(.arco-radio-button-checked) {
  background-color: rgb(var(--primary-6)) !important;
  color: #fff !important;
  font-weight: 600 !important;
  box-shadow: 0 2px 6px rgba(var(--primary-6), 0.35) !important;
}

/* 列表视图切换胶囊 (树形 vs 平铺) */
.bom-view-switcher {
  border-radius: 8px;
  background: var(--color-fill-2);
  padding: 2px;
}
.bom-view-switcher :deep(.arco-radio-button) {
  border-radius: 6px;
  font-size: 12px;
  padding: 0 8px;
  height: 26px;
  line-height: 26px;
}

/* ================= 工艺路线详情总览大卡 (100% 继承 BOM 明细大卡视觉与实体工单体系) ================= */
.routing-card {
  width: 1180px;
}
.routing-card .head-side {
  width: 250px;
}
.routing-card .rm-edit-btn {
  width: 100%;
  margin-top: 6px;
  font-weight: 600;
  background-color: var(--sage-700, #2c6a51) !important;
  border-color: var(--sage-700, #2c6a51) !important;
  color: #fff !important;
  box-shadow: 0 2px 6px rgba(44, 106, 81, 0.25);
  border-radius: 6px;
  transition: all 0.2s ease;
}
.routing-card .rm-edit-btn:hover {
  background-color: var(--sage-900, #1c4a3a) !important;
  border-color: var(--sage-900, #1c4a3a) !important;
  box-shadow: 0 4px 10px rgba(28, 74, 58, 0.35);
}

/* 打印专用：A4 纸高清输出，保留背景色，去除阴影蒙层 */
@media print {
  body {
    background: transparent !important;
  }
  .bom-card-layer {
    position: static !important;
    padding: 0 !important;
    background: transparent !important;
    backdrop-filter: none !important;
  }
  .bom-card {
    width: 100% !important;
    max-width: 100% !important;
    max-height: none !important;
    box-shadow: none !important;
    border: 1px solid #000 !important;
    page-break-inside: avoid;
  }
  .bom-card-main-scroll {
    overflow: visible !important;
    height: auto !important;
  }
  .subs-table-wrap {
    max-height: none !important;
    overflow: visible !important;
  }
  .woven .print-btn,
  .woven .close {
    display: none !important;
  }
  .woven {
    -webkit-print-color-adjust: exact !important;
    print-color-adjust: exact !important;
  }
  .stage-topology-wrapper,
  .subs-table {
    -webkit-print-color-adjust: exact !important;
    print-color-adjust: exact !important;
  }
}

/* ================= 左树右明细 BOM 结构树样式 ================= */
.bom-tree-workspace {
  display: flex;
  gap: 14px;
  height: calc(100vh - 210px);
  min-height: 480px;
}

/* ================= BOM 款式卡片网格样式 ================= */
.bom-card-workspace {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px;
}

.bom-grid {
  --card-ink: #0f172a;
  --card-ink-2: #334155;
  --card-ink-3: #64748b;
  --card-line: #dbe1ea;

  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  grid-auto-rows: max-content;
  gap: 12px;
  align-content: start;
}

.bom-style-card {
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
.bom-style-card:hover {
  border-color: #b9c4d4;
  box-shadow: 0 6px 18px -8px rgba(15, 23, 42, 0.28);
}

.bcard-main {
  display: flex;
  gap: 12px;
  padding: 12px 13px 10px;
  min-width: 0;
}

.bcard-thumb {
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
.bcard-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.28s ease;
}
.bom-style-card:hover .bcard-image {
  transform: scale(1.05);
}
.bcard-thumb-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.bcard-thumb-empty .placeholder-icon {
  font-size: 22px;
  color: var(--card-ink-3);
  opacity: 0.45;
}

.bcard-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.bcard-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.bcard-head-left {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.bcard-no {
  font-size: 11px;
  font-weight: 600;
  color: var(--card-ink-2);
  letter-spacing: 0.02em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.bcard-ver {
  flex: none;
  font-size: 11px;
  font-weight: 700;
  color: var(--card-ink);
}
.bcard-ver::before {
  content: '·';
  margin-right: 4px;
  font-weight: 400;
  color: #cbd5e1;
}

.bcard-status {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  font-weight: 600;
  line-height: 16px;
}
.bcard-status::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.status-enabled {
  color: #15803d;
}
.status-disabled {
  color: #64748b;
}

.bcard-product-name {
  font-size: 15px;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: -0.01em;
  color: var(--card-ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.bcard-product-sub {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  font-size: 12.5px;
  color: var(--card-ink-3);
}
.bcard-product-no {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.bcard-sku-pill {
  flex: none;
  color: var(--card-ink-2);
  font-weight: 500;
}
.bcard-sku-pill::before {
  content: '·';
  margin-right: 6px;
  color: #cbd5e1;
}

.bcard-metrics {
  display: flex;
  align-items: center;
  margin-top: 4px;
  font-size: 11px;
  color: var(--card-ink-3);
}
.metric {
  display: inline-flex;
  align-items: baseline;
  gap: 4px;
  white-space: nowrap;
}
.metric + .metric {
  margin-left: 10px;
  padding-left: 10px;
  border-left: 1px solid #e8edf4;
}
.metric em {
  font-style: normal;
  color: var(--card-ink-3);
}
.metric b {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--card-ink);
  font-variant-numeric: tabular-nums;
}
.metric b.highlight {
  color: rgb(var(--primary-6));
}

.bcard-foot {
  margin-top: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 0 8px 8px 13px;
}
.bcard-type {
  font-size: 11px;
  font-weight: 600;
  color: var(--card-ink-3);
}
.bcard-foot-actions {
  display: flex;
  align-items: center;
  gap: 2px;
}
.bcard-cta.arco-btn-text {
  height: 26px;
  padding: 0 8px;
  border-radius: 6px;
  font-size: 12.5px;
  font-weight: 700;
  color: rgb(var(--primary-6));
}
.bcard-cta.arco-btn-text:hover {
  background: rgb(var(--primary-1));
  color: rgb(var(--primary-6));
}
.bcard-cta .cta-arrow {
  margin-left: 2px;
  font-size: 13px;
  opacity: 0.7;
  transition: transform 0.16s ease, opacity 0.16s ease;
}
.bcard-cta:hover .cta-arrow {
  transform: translateX(2px);
  opacity: 1;
}
.bcard-del {
  color: #b91c1c;
}

.bom-tree-aside {
  width: 360px;
  flex: none;
  display: flex;
  flex-direction: column;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 10px;
  overflow: hidden;
}

.tree-aside-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  border-bottom: 1px solid var(--color-border-2);
  background: var(--color-fill-1);
}

.tree-aside-title {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-1);
}

.tree-aside-sub {
  font-size: 12px;
  font-weight: 400;
  color: var(--color-text-3);
}

.tree-aside-actions {
  display: flex;
  align-items: center;
  gap: 2px;
}

.tree-aside-body {
  flex: 1;
  overflow: auto;
  padding: 10px 8px;
}

.tree-node-row {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  min-width: 0;
  padding: 2px 4px;
}

.tree-node-icon {
  flex: none;
  font-size: 13px;
}

.tree-node-name {
  font-size: 13px;
  color: var(--color-text-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  min-width: 0;
}

.tree-node-spec {
  flex: none;
  font-size: 11px !important;
  height: 18px !important;
  line-height: 16px !important;
  padding: 0 5px !important;
}

.tree-node-qty,
.tree-node-code {
  flex: none;
  font-size: 11px;
  color: var(--color-text-3);
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bom-tree-detail {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: auto;
}

.detail-hero-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 20px;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 10px;
}

.detail-hero-thumb {
  flex: none;
}

.detail-thumb-empty {
  width: 68px;
  height: 68px;
  border-radius: 8px;
  background: var(--color-fill-2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
}

.detail-hero-info {
  flex: 1;
  min-width: 0;
}

.detail-hero-badges {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 6px;
}

.detail-code {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.detail-hero-title {
  margin: 0 0 6px;
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-1);
}

.detail-prod-no {
  font-size: 13px;
  font-weight: 400;
  color: var(--color-text-3);
  margin-left: 6px;
}

.detail-hero-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  font-size: 12px;
  color: var(--color-text-2);
}

.detail-hero-actions {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-sub-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: var(--color-bg-2);
  border: 1px solid var(--color-border-2);
  border-radius: 10px;
  padding: 14px 16px;
  min-height: 0;
}

.detail-sub-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.sub-head-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-1);
}

.sub-head-count {
  font-size: 12px;
  color: var(--color-text-3);
}

/* ================= BOM 卡片多级树与原料汇总样式 ================= */
.card-emoji-mark {
  font-size: 28px;
  line-height: 1;
}

.parent-source-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
  font-size: 12px;
}

.source-label {
  color: var(--color-text-3);
}

.source-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  border-radius: 6px;
  background: #e8f3ff;
  color: #165dff;
  font-weight: 500;
}

.card-tab-bar {
  display: flex;
  align-items: center;
  gap: 6px;
}

.card-tab-btn {
  padding: 5px 12px;
  font-size: 12px;
  font-weight: 500;
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  background: var(--color-fill-1);
  color: var(--color-text-2);
  cursor: pointer;
  transition: all 0.15s ease;
}

.card-tab-btn:hover {
  border-color: #1c4a3a;
  color: #1c4a3a;
}

.card-tab-btn.active {
  background: #1c4a3a;
  border-color: #1c4a3a;
  color: #ffffff;
}

.tree-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}

.tree-branch-line {
  color: var(--color-text-4);
  font-family: monospace;
  font-size: 12px;
}

.tree-badge {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
  flex: none;
}

.tb-SEMI_FINISHED {
  background: #fff7e8;
  color: #d97706;
}

.tb-CUT_PIECE {
  background: #e8fffa;
  color: #0d9488;
}

.tb-RAW_MATERIAL {
  background: #e8ffea;
  color: #15803d;
}

.tb-ACCESSORY {
  background: #f2f3f5;
  color: #4e5969;
}

.tree-mat-name {
  font-weight: 500;
  color: var(--color-text-1);
}

.summary-grid {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.summary-section {
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  overflow: hidden;
}

.summary-sec-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: var(--color-fill-1);
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-1);
  border-bottom: 1px solid var(--color-border-2);
}

.sec-count {
  font-weight: 400;
  color: var(--color-text-3);
}
</style>
