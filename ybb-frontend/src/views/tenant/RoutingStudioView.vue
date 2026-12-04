<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <button type="button" class="btn-subtle" @click="$router.push('/app/master/routing')">
            <icon-arrow-left style="margin-right: 4px;" />返回
          </button>

          <h3 class="list-title">工艺路线编排</h3>
          <span class="list-count">{{ steps.length }} 道工序 · {{ links.length }} 条连线</span>

          <!-- 路线来源标识胶囊 (去除多余下拉，直接呈现当前编辑路线) -->
          <div class="route-badge-pill">
            <span v-if="currentRouting?.productNumber" class="rb-prod">{{ currentRouting.productNumber }} · </span>
            <span class="rb-name">{{ currentRouting?.routingName || '标准流水线' }}</span>
            <span v-if="currentRouting?.routingCode" class="rb-code mono">({{ currentRouting.routingCode }})</span>
          </div>

          <button type="button" class="btn-subtle" :disabled="!currentRoutingId" @click="autoLayoutClean">
            <icon-apps style="margin-right: 4px;" />自动整理排版
          </button>
        </div>

        <div class="toolbar-right">
          <div class="studio-action-cluster">
            <button type="button" class="btn-subtle" :disabled="!currentRoutingId" @click="resetSteps">
              <icon-refresh style="margin-right: 4px;" />重置
            </button>
            <button
              type="button"
              class="btn-save-hero"
              :disabled="!currentRoutingId || saving"
              @click="saveSteps"
            >
              <a-spin v-if="saving" :size="12" style="margin-right: 4px;" />
              <icon-save v-else style="margin-right: 4px;" />保存路线
            </button>
          </div>
        </div>
      </div>
    </template>

    <div v-if="!currentRoutingId" class="empty-box">
      <a-empty description="请先选择一条工艺路线开始编辑" />
    </div>

    <div v-else class="studio">
      <!-- 左侧：工序字典库（可收起/展开，释放超大画布空间） -->
      <aside class="pane-left" :class="{ 'is-collapsed': leftCollapsed }">
        <div class="pane-head">
          <span v-if="!leftCollapsed" class="pane-title">工序字典库</span>
          <div class="pane-head-ops">
            <a-button v-if="!leftCollapsed" size="mini" type="text" @click="openProcessForm(null)">
              <template #icon><icon-plus /></template>新增
            </a-button>
            <a-button size="mini" type="text" :title="leftCollapsed ? '展开工序库' : '收起工序库'" @click="leftCollapsed = !leftCollapsed">
              <template #icon>
                <icon-menu-fold v-if="!leftCollapsed" />
                <icon-menu-unfold v-else />
              </template>
            </a-button>
          </div>
        </div>

        <template v-if="!leftCollapsed">
          <a-input v-model="dictKeyword" size="small" placeholder="搜索工序" allow-clear style="margin-bottom: 8px;" />
          <div class="drag-hint">💡 点击或拖拽工序加入画布</div>
          <div v-if="dictLoading" class="pane-loading"><a-spin :size="16" /></div>
          <div v-else class="dict-list">
            <div v-for="cat in groupedDict" :key="cat.id" class="dict-cat">
              <div class="dict-cat-h clickable" :class="catClassOfName(cat.name)" @click="toggleCatCollapse(cat.name)">
                <div class="dict-cat-h-left">
                  <icon-down v-if="!isCatCollapsed(cat.name)" class="cat-arrow" />
                  <icon-right v-else class="cat-arrow" />
                  <span>{{ cat.name }}</span>
                </div>
                <span class="n">{{ cat.items.length }}</span>
              </div>
              <div v-show="!isCatCollapsed(cat.name)" class="dict-cat-body">
                <div
                  v-for="p in cat.items"
                  :key="p.id"
                  class="dict-item"
                  draggable="true"
                  :title="`拖拽或点击加入画布：${p.processName}`"
                  @dragstart="onDictDragStart($event, p)"
                  @click="addStepFromDict(p)"
                >
                  <span class="grip">⋮⋮</span>
                  <span class="nm">{{ p.processName }}</span>
                  <span class="h">{{ p.stdManHour }}s</span>
                </div>
                <div v-if="!cat.items.length" class="dict-empty">暂无工序</div>
              </div>
            </div>
          </div>
        </template>
        <template v-else>
          <div class="collapsed-bar" @click="leftCollapsed = false">
            <span>工序库 ({{ dictList.length }})</span>
          </div>
        </template>
      </aside>

      <!-- 中间：无限拓扑画布 -->
      <main class="pane-mid">
        <div class="canvas-bar">
          <div class="l">
            <span class="stat">工序 <b>{{ steps.length }}</b> 道</span>
            <span class="stat">连线 <b>{{ links.length }}</b> 条</span>
            <span class="stat">基准工时 <b>{{ totalHour }}</b> 秒</span>
            <span v-if="canViewPrice" class="stat">计件工价 <b>¥{{ totalPrice }}</b></span>
            <span class="stat">QC点 <b>{{ qcCount }}</b> 处</span>
          </div>
          <div class="r">
            <a-space size="small">
              <a-button size="mini" @click="zoomDelta(0.1)">
                <template #icon><icon-zoom-in /></template>
              </a-button>
              <span class="zoom-text">{{ Math.round(scale * 100) }}%</span>
              <a-button size="mini" @click="zoomDelta(-0.1)">
                <template #icon><icon-zoom-out /></template>
              </a-button>
              <a-button size="mini" type="outline" @click="fitView">
                <template #icon><icon-fullscreen /></template>全览适应
              </a-button>
              <a-button size="mini" @click="loadRouting">
                <template #icon><icon-refresh /></template>刷新
              </a-button>
            </a-space>
          </div>
        </div>

        <div
          ref="canvasViewportRef"
          class="canvas-viewport"
          tabindex="0"
          @dragover.prevent="onCanvasDragOver"
          @drop.prevent="onCanvasDrop"
          @mousedown="onViewportMouseDown"
          @wheel.passive="onViewportWheel"
          @keydown="onKeyDown"
        >
          <!-- 画布实际平移与缩放层 -->
          <div
            class="canvas-world"
            :style="{
              transform: `translate(${panX}px, ${panY}px) scale(${scale})`,
              transformOrigin: '0 0'
            }"
          >
            <!-- SVG 连线层 -->
            <svg class="canvas-svg-layer">
              <defs>
                <marker
                  id="flow-arrow-marker"
                  viewBox="0 0 10 10"
                  refX="8"
                  refY="5"
                  markerWidth="7"
                  markerHeight="7"
                  orient="auto-start-reverse"
                >
                  <path d="M 1 2 L 8 5 L 1 8 z" fill="#165dff" />
                </marker>
                <marker
                  id="flow-arrow-marker-selected"
                  viewBox="0 0 10 10"
                  refX="8"
                  refY="5"
                  markerWidth="8"
                  markerHeight="8"
                  orient="auto-start-reverse"
                >
                  <path d="M 1 2 L 8 5 L 1 8 z" fill="#ff4d4f" />
                </marker>
              </defs>

              <!-- 已固化连线 -->
              <g v-for="(lk, li) in computedLinks" :key="lk.id || li">
                <path
                  :d="lk.d"
                  class="link-hitarea"
                  @click.stop="selectLink(lk)"
                />
                <path
                  :d="lk.d"
                  class="link-line"
                  :class="{ selected: selectedLinkId === lk.id }"
                  :marker-end="selectedLinkId === lk.id ? 'url(#flow-arrow-marker-selected)' : 'url(#flow-arrow-marker)'"
                  @click.stop="selectLink(lk)"
                />
                <g
                  v-if="selectedLinkId === lk.id"
                  class="link-del-btn"
                  :transform="`translate(${lk.midX}, ${lk.midY})`"
                  @click.stop="deleteLink(lk.id)"
                  @mousedown.stop
                >
                  <circle class="del-circle" r="12" fill="#ff4d4f" />
                  <text text-anchor="middle" dy="4" fill="#ffffff" font-size="12" font-weight="bold">✕</text>
                </g>
              </g>

              <!-- 正在拉出的动态连线 -->
              <path
                v-if="connectingLine"
                :d="connectingLine.d"
                class="link-line-draft"
                marker-end="url(#flow-arrow-marker)"
              />
            </svg>

            <!-- 节点空态引导 -->
            <div v-if="!steps.length" class="canvas-empty-state">
              <div class="empty-guide-card">
                <div class="guide-icon">＋</div>
                <div class="guide-title">当前路线画布尚无工序节点</div>
                <div class="guide-desc">从左侧工序库直接拖拽工序卡片到此处，或</div>
                <a-button type="primary" size="small" style="margin-top: 12px;" @click="initStandard">
                  按工序字典一键初始化标准流水
                </a-button>
              </div>
            </div>

            <!-- 节点层 -->
            <div
              v-for="s in steps"
              :key="s.tempKey"
              class="topo-node"
              :class="[
                catClassOfName(s.categoryName),
                {
                  'is-selected': selectedKey === s.tempKey,
                  'is-qc': Number(s.isQcPoint) === 1,
                  'is-parallel': !!s.parallelGroup
                }
              ]"
              :style="{
                transform: `translate(${s.x}px, ${s.y}px)`
              }"
              @mousedown.stop="onNodeMouseDown($event, s)"
              @click.stop="selectStep(s)"
            >
              <!-- 4个方位端口（支持从右、下、上、左各个方向灵活拉线） -->
              <div
                class="port-anchor port-in-l"
                :class="{ 'can-drop': connectingLine && connectingLine.sourceKey !== s.tempKey }"
                title="左端点（输入）"
                @mouseup.stop="onPortInMouseUp(s, 'left')"
              ></div>
              <div
                class="port-anchor port-out-r"
                title="右端点：按住拖出连线"
                @mousedown.stop="onPortOutMouseDown($event, s, 'right')"
              ></div>
              <div
                class="port-anchor port-out-b"
                title="底端点：按住向下拖出连线（折行或下分流）"
                @mousedown.stop="onPortOutMouseDown($event, s, 'bottom')"
              ></div>
              <div
                class="port-anchor port-in-t"
                :class="{ 'can-drop': connectingLine && connectingLine.sourceKey !== s.tempKey }"
                title="顶端点（输入）"
                @mouseup.stop="onPortInMouseUp(s, 'top')"
              ></div>

              <!-- 节点卡片头部 -->
              <div class="node-head">
                <div class="node-seq">STEP {{ String(s.displaySeq || 1).padStart(2, '0') }}</div>
                <span class="cat-pill" :class="catClassOfName(s.categoryName)">
                  {{ s.categoryName || '缝制' }}
                </span>
                <span
                  class="qc-pill"
                  :class="Number(s.isQcPoint) === 1 ? 'qc-on' : 'qc-off'"
                  @click.stop="toggleQcPoint(s)"
                >
                  {{ Number(s.isQcPoint) === 1 ? 'QC' : '普通' }}
                </span>
                <span v-if="s.parallelGroup" class="para-pill" title="并行分支组">
                  并行
                </span>
              </div>

              <!-- 节点卡片标题与编码 -->
              <div class="node-title" :title="s.stepName">{{ s.stepName }}</div>
              <div class="node-code mono">{{ s.stepCode }}</div>

              <!-- 节点卡片工时工价信息 -->
              <div class="node-kpis">
                <span>工时: <b>{{ s.stdManHour }}</b>s</span>
                <span v-if="canViewPrice">工价: <b>¥{{ Number(s.piecePrice || 0).toFixed(2) }}</b></span>
              </div>

              <!-- 节点右上角快速删除 -->
              <div class="node-actions" @click.stop>
                <span class="node-del" title="删除节点" @click="removeStep(s)">✕</span>
              </div>
            </div>
          </div>
        </div>
      </main>

      <!-- 右侧：节点属性与拓扑关系配置（支持收起/展开） -->
      <aside class="pane-right" :class="{ 'is-collapsed': rightCollapsed }">
        <div class="pane-head">
          <div class="pane-head-ops">
            <a-button size="mini" type="text" :title="rightCollapsed ? '展开属性栏' : '收起属性栏'" @click="rightCollapsed = !rightCollapsed">
              <template #icon>
                <icon-menu-unfold v-if="!rightCollapsed" />
                <icon-menu-fold v-else />
              </template>
            </a-button>
          </div>
          <span v-if="!rightCollapsed" class="pane-title">节点属性</span>
        </div>

        <template v-if="!rightCollapsed">
          <div v-if="!selectedStep" class="pane-empty">
            点击画布中的工序卡片或连线查看 / 修改属性
          </div>
          <div v-else class="prop">
            <!-- 1. 顶部工序只读主数据卡片 (锁死主数据标准) -->
            <div class="step-summary-card">
              <div class="step-summary-header">
                <a-tag color="arcoblue" size="small">{{ selectedStep.categoryName || '缝制' }}</a-tag>
                <span class="step-summary-code mono">{{ selectedStep.stepCode }}</span>
              </div>
              <div class="step-summary-name">{{ selectedStep.stepName }}</div>
            </div>

            <!-- 2. 三大核心板块（同屏全览展示，支持自由折叠收起，彻底杜绝翻页遮挡） -->
            <div class="prop-sections">
              <!-- 板块 1: 工序参数 (工时/工价/计件计时/流转) -->
              <div class="prop-sec">
                <div class="sec-head" @click="togglePropSec('basic')">
                  <div class="sec-head-left">
                    <icon-down v-if="!isPropSecCollapsed('basic')" class="sec-arrow" />
                    <icon-right v-else class="sec-arrow" />
                    <span class="sec-title">1. 工序参数 (工时 / 工价)</span>
                  </div>
                </div>

                <div v-show="!isPropSecCollapsed('basic')" class="sec-body">
                  <!-- 计薪方式切换: 计件制 vs 计时制 -->
                  <div class="field" style="margin-bottom: 8px;">
                    <div class="wage-mode-row">
                      <span class="wage-mode-lbl">计薪方式:</span>
                      <a-radio-group
                        :model-value="selectedStep.wageType || 'PIECE'"
                        type="button"
                        size="mini"
                        @change="(val) => { selectedStep.wageType = val }"
                      >
                        <a-radio value="PIECE">计件 (元/件)</a-radio>
                        <a-radio value="TIME">计时 (元/时)</a-radio>
                      </a-radio-group>
                    </div>
                  </div>

                  <!-- 标准工时 vs 工艺工时 -->
                  <div class="param-row-box">
                    <div class="param-item">
                      <label>标准工时 (基准)</label>
                      <div class="benchmark-val">{{ dictBenchmark?.stdManHour != null ? dictBenchmark.stdManHour : '-' }} 秒</div>
                    </div>
                    <div class="param-item">
                      <label>工艺工时 (本款)</label>
                      <a-input-number v-model="selectedStep.stdManHour" :min="0" :precision="0" size="small" style="width: 100%;" />
                    </div>
                  </div>

                  <!-- 计件/计时单价对比 (权限受控) -->
                  <div v-if="canViewPrice" class="param-row-box" style="margin-top: 8px;">
                    <div class="param-item">
                      <label>{{ (selectedStep.wageType || 'PIECE') === 'PIECE' ? '基准计件价' : '基准计时价' }}</label>
                      <div class="benchmark-val">
                        ¥{{ dictBenchmark?.piecePrice != null ? Number(dictBenchmark.piecePrice).toFixed(4) : '-' }}
                        <span class="unit-tail">{{ (selectedStep.wageType || 'PIECE') === 'PIECE' ? '/件' : '/时' }}</span>
                      </div>
                    </div>
                    <div class="param-item">
                      <label>{{ (selectedStep.wageType || 'PIECE') === 'PIECE' ? '本款计件单价' : '本款计时单价' }}</label>
                      <a-input-number v-model="selectedStep.piecePrice" :min="0" :precision="4" size="small" style="width: 100%;" />
                    </div>
                  </div>

                  <!-- 并行分支操作 -->
                  <div class="field" style="margin-top: 10px;">
                    <label>并行分支组操作</label>
                    <div class="para-ctrl-box">
                      <div v-if="selectedStep.parallelGroup" class="para-active-info">
                        <a-tag color="arcoblue" size="small">组: {{ selectedStep.parallelGroup }}</a-tag>
                        <a-button size="mini" type="text" @click="selectedStep.parallelGroup = null">
                          脱离并行
                        </a-button>
                      </div>
                      <div v-else class="para-none-info">
                        <span class="text-muted" style="font-size: 11px;">当前为顺序节点</span>
                        <a-button size="mini" type="outline" @click="createParallelBranchForSelected">
                          <template #icon><icon-branch /></template>设为并行分支
                        </a-button>
                      </div>
                    </div>
                  </div>

                  <!-- 拓扑连接详情 -->
                  <div class="field">
                    <label>前置工序 ({{ selectedStepInLinks.length }})</label>
                    <div v-if="!selectedStepInLinks.length" class="link-tag-empty">无前置节点（起始工序）</div>
                    <div v-else class="link-tag-list">
                      <a-tag
                        v-for="lk in selectedStepInLinks"
                        :key="lk.id"
                        color="blue"
                        size="small"
                        closable
                        @close="deleteLink(lk.id)"
                      >
                        {{ lk.sourceName }} →
                      </a-tag>
                    </div>
                  </div>

                  <div class="field">
                    <label>后置工序 ({{ selectedStepOutLinks.length }})</label>
                    <div v-if="!selectedStepOutLinks.length" class="link-tag-empty">无后置节点（终点工序）</div>
                    <div v-else class="link-tag-list">
                      <a-tag
                        v-for="lk in selectedStepOutLinks"
                        :key="lk.id"
                        color="green"
                        size="small"
                        closable
                        @close="deleteLink(lk.id)"
                      >
                        → {{ lk.targetName }}
                      </a-tag>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 板块 2: 工序投料 (⭐ 核心新功能) -->
              <div class="prop-sec">
                <div class="sec-head" @click="togglePropSec('material')">
                  <div class="sec-head-left">
                    <icon-down v-if="!isPropSecCollapsed('material')" class="sec-arrow" />
                    <icon-right v-else class="sec-arrow" />
                    <span class="sec-title">2. 工序投料 ({{ selectedStepMaterials.length }})</span>
                  </div>
                  <a-popover v-model:popup-visible="materialPickerVisible" trigger="click" position="br" content-class="mat-tree-popover">
                    <a-button size="mini" type="primary" @click.stop>
                      <template #icon><icon-plus /></template>分配物料
                    </a-button>
                    <template #content>
                      <div class="mat-tree-picker" @click.stop>
                        <div class="mat-picker-head">
                          <span>选择 BOM 物料（树形结构）</span>
                          <span class="text-muted" style="font-size: 11px;">点击即可分配</span>
                        </div>
                        <a-empty v-if="!bomMaterialTreeData.length" description="暂无可用 BOM 物料" style="padding: 16px 0;" />
                        <a-tree
                          v-else
                          :data="bomMaterialTreeData"
                          :show-line="true"
                          default-expand-all
                          block-node
                          @select="handleSelectMaterialTreeNode"
                        >
                          <template #title="nodeData">
                            <div class="mat-tree-node" :class="{ 'is-assigned': nodeData.assigned }">
                              <a-tag v-if="nodeData.raw?.nodeType === 'SEMI_FINISHED'" size="mini" color="orange">半成品</a-tag>
                              <a-tag v-else-if="nodeData.raw?.nodeType === 'CUT_PIECE'" size="mini" color="cyan">裁片</a-tag>
                              <a-tag v-else-if="nodeData.raw?.nodeType === 'ACCESSORY'" size="mini" color="gray">辅料</a-tag>
                              <a-tag v-else-if="nodeData.raw?.nodeType === 'RAW_MATERIAL'" size="mini" color="green">面料原料</a-tag>
                              <span class="bold">{{ nodeData.raw?.materialName || nodeData.raw?.material_name }}</span>
                              <span class="mono text-muted" style="font-size: 11px;">({{ nodeData.raw?.materialNumber || nodeData.raw?.material_number }})</span>
                              <span v-if="nodeData.assigned" class="assigned-flag">已选</span>
                            </div>
                          </template>
                        </a-tree>
                      </div>
                    </template>
                  </a-popover>
                </div>

                <div v-show="!isPropSecCollapsed('material')" class="sec-body">
                  <!-- 已配置的投料物料列表 -->
                  <div v-if="selectedStepMaterials.length" class="mat-list">
                    <div v-for="(mat, mi) in selectedStepMaterials" :key="mi" class="mat-card">
                      <div class="mat-card-h">
                        <span class="mat-name" :title="mat.materialName">{{ mat.materialName }}</span>
                        <a-button size="mini" type="text" status="danger" @click="removeMaterialFromStep(mi)">
                          <template #icon><icon-delete /></template>
                        </a-button>
                      </div>
                      <div class="mat-card-code mono">{{ mat.materialNumber }}</div>
                      <div class="mat-card-badge-row">
                        <a-tag size="small" color="arcoblue" bordered>随 BOM 尺码自动核算用量</a-tag>
                        <span v-if="mat.unitName" class="mat-unit-lbl">单位: {{ mat.unitName }}</span>
                      </div>
                      <a-input v-model="mat.remark" size="mini" placeholder="投料部位/工序做工说明 (选填，如 领圈拼缝)" style="margin-top: 6px;" />
                    </div>
                  </div>
                  <div v-else class="mat-empty">
                    <div class="mat-empty-icon">📦</div>
                    <div class="mat-empty-txt">本工序暂未分配投料物料</div>
                    <div class="mat-empty-sub">若此工步需投入面料、辅料或商标，请点击右上角分配</div>
                  </div>
                </div>
              </div>

              <!-- 板块 3: 质控与SOP规范 -->
              <div class="prop-sec">
                <div class="sec-head" @click="togglePropSec('qc')">
                  <div class="sec-head-left">
                    <icon-down v-if="!isPropSecCollapsed('qc')" class="sec-arrow" />
                    <icon-right v-else class="sec-arrow" />
                    <span class="sec-title">3. 质控与SOP规范</span>
                  </div>
                </div>

                <div v-show="!isPropSecCollapsed('qc')" class="sec-body">
                  <div class="field">
                    <label>QC 关键质控点</label>
                    <a-switch v-model="selectedStep.isQcPoint" :checked-value="1" :unchecked-value="0" @change="onQcPointChange" />
                    <span class="tog-txt">
                      {{ isLastStepOfSection ? '工段末道出段放行门禁（质检合格方可出段）' : '工序过程/首件质控点（抽检自检）' }}
                    </span>
                  </div>

                  <!-- 关联质检方案（替换原 qcItemCodes 零散勾选） -->
                  <div v-if="Number(selectedStep.isQcPoint) === 1" class="field qc-plan-field">
                    <div class="qc-bind-head">
                      <span class="qc-bind-label">关联质检方案</span>
                      <div class="qc-bind-actions">
                        <a-button size="mini" type="text" :disabled="!selectedStep.qcPlanId" @click="openPlanPreview">
                          <template #icon><icon-eye /></template>查看方案
                        </a-button>
                        <a-button size="mini" type="text" @click="openPlanManage">
                          <template #icon><icon-plus /></template>新建
                        </a-button>
                      </div>
                    </div>
                    <a-select
                      v-model="selectedStep.qcPlanId"
                      allow-search
                      size="small"
                      placeholder="选择本工序执行的质检方案"
                      style="width: 100%;"
                      @change="onQcPlanChange"
                    >
                      <a-option
                        v-for="p in availableQcPlans"
                        :key="p.id"
                        :value="p.id"
                      >
                        [{{ stageLabel(p.inspectStage) }}] {{ p.planName }}（{{ sampleBrief(p) }}）
                      </a-option>
                    </a-select>

                    <div v-if="selectedStep.qcPlanId" class="qc-guard-hint" :class="isLastStepOfSection ? 'success' : 'info'">
                      {{ isLastStepOfSection ? '🎯 出段门禁：该工序作为工段末道工序，质检合格方可放行流转至下一工段。' : '💡 过程质控点：质检员可在现场针对本工序加工部位及相关标准进行抽检自检。' }}
                    </div>

                    <div v-if="!availableQcPlans.length && qcPlanOptions.length" class="qc-bind-empty">
                      该工序属于「{{ selectedStep.categoryName || '未分工段' }}」，暂无对应检验阶段的启用方案。
                    </div>
                    <div v-else-if="!availableQcPlans.length" class="qc-bind-empty">
                      暂无启用的质检方案，请到「质检方案」菜单创建。
                    </div>
                    <div v-else-if="!selectedStep.qcPlanId" class="qc-bind-empty">
                      未挂载方案：该工序的质检内容将无标准可依，请选择一个方案。
                    </div>
                  </div>

                  <div class="field spec-field">
                    <div class="spec-head">
                      <label>车工做工要求 (机台SOP)</label>
                      <a-button
                        size="mini"
                        type="text"
                        class="sync-spec-btn"
                        title="从工序库拉取该工序的标准作业指导文本"
                        @click="syncSpecFromDict"
                      >
                        <template #icon><icon-sync /></template>引用工序库标准
                      </a-button>
                    </div>
                    <a-textarea
                      v-model="selectedStep.remark"
                      :rows="3"
                      size="small"
                      placeholder="供缝纫工/操作工参考的车缝动作指导（如：先顺缝再回针，明线边距0.1cm）"
                    />
                    <div class="spec-hint">指导车间工人在本工序的具体操作动作与机台要求</div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 3. 底部常驻删除按钮 -->
            <div class="prop-foot">
              <a-button type="outline" status="danger" size="small" long @click="removeStep(selectedStep)">
                <template #icon><icon-delete /></template>删除此工序节点
              </a-button>
            </div>
          </div>
        </template>
        <template v-else>
          <div class="collapsed-bar" @click="rightCollapsed = false">
            <span>属性面板</span>
          </div>
        </template>
      </aside>
    </div>
  </PageLayout>

  <!-- 工序字典编辑弹窗 -->
  <a-modal v-model:visible="processFormVisible" :title="processForm.id ? '编辑工序' : '新增工序'" :width="520" :footer="false">
    <a-form :model="processForm" layout="vertical">
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item label="所属大类" required>
            <a-select v-model="processForm.categoryName" placeholder="裁剪 / 缝制 / 包装">
              <a-option v-for="c in categoryNames" :key="c" :value="c" :label="c" />
            </a-select>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="工序编码" required>
            <a-input v-model="processForm.processCode" placeholder="如 SEW_COLLAR" />
          </a-form-item>
        </a-col>
      </a-row>
      <a-form-item label="工序名称" required>
        <a-input v-model="processForm.processName" placeholder="如 领口罗纹与主标拼缝" />
      </a-form-item>
      <a-row :gutter="12">
        <a-col :span="12">
          <a-form-item label="标准工时（秒）">
            <a-input-number v-model="processForm.stdManHour" :min="0" :precision="0" style="width: 100%;" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="计件工价（元）">
            <a-input-number v-model="processForm.piecePrice" :min="0" :precision="4" style="width: 100%;" />
          </a-form-item>
        </a-col>
      </a-row>
      <div style="display: flex; justify-content: flex-end; gap: 8px; margin-top: 8px;">
        <a-button @click="processFormVisible = false">取消</a-button>
        <a-button type="primary" :loading="processSaving" @click="saveProcessForm">保存</a-button>
      </div>
    </a-form>
  </a-modal>

  <!-- 挂载质检方案只读预览抽屉（工艺员不离开画布查看质检内容） -->
  <a-drawer
    v-model:visible="planPreviewVisible"
    :title="`质检方案预览 · ${planPreview?.planName || ''}`"
    :width="820"
    :footer="false"
    unmount-on-close
  >
    <a-spin :loading="planPreviewLoading" style="width: 100%;">
      <template v-if="planPreview">
        <div class="pv-meta">
          <span>方案编码 <b class="mono">{{ planPreview.planCode }}</b></span>
          <span>检验阶段 <b>{{ stageLabel(planPreview.inspectStage) }}</b></span>
          <span>抽检方式 <b>{{ sampleBrief(planPreview) }}</b></span>
          <span>质检项 <b>{{ planPreview.items?.length || 0 }} 项</b></span>
        </div>
        <div v-if="planPreview.remark" class="pv-remark">{{ planPreview.remark }}</div>
        <a-table :data="planPreview.items || []" :pagination="false" row-key="id" size="small" :bordered="{ cell: true, wrapper: true }">
          <template #columns>
            <a-table-column title="质检项" data-index="itemName" :min-width="150" />
            <a-table-column title="等级" :width="80" align="center">
              <template #cell="{ record }">
                <a-tag :color="record.grade === 'CRITICAL' ? 'red' : (record.grade === 'MAJOR' ? 'orange' : 'arcoblue')" size="small">
                  {{ record.grade === 'CRITICAL' ? '致命' : (record.grade === 'MAJOR' ? '严重' : '轻微') }}
                </a-tag>
              </template>
            </a-table-column>
            <a-table-column title="检验方式" :width="80" align="center">
              <template #cell="{ record }">
                {{ { VISUAL: '目测', MEASURE: '尺量', TOUCH: '手感', TEST: '仪器' }[record.inspectMethod] || record.inspectMethod }}
              </template>
            </a-table-column>
            <a-table-column title="质检指导 / 判定公差" data-index="standardDesc" :min-width="240" />
            <a-table-column title="允许不良(Ac)" data-index="allowDefectQty" :width="100" align="center" />
          </template>
        </a-table>
      </template>
      <a-empty v-else-if="!planPreviewLoading" description="暂无方案数据" />
    </a-spin>
  </a-drawer>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import {
  IconPlus,
  IconSave,
  IconRefresh,
  IconSync,
  IconCheck,
  IconApps,
  IconBranch,
  IconZoomIn,
  IconZoomOut,
  IconFullscreen,
  IconDelete,
  IconMenuFold,
  IconMenuUnfold,
  IconRight,
  IconDown,
  IconEye
} from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  fetchCandidateRoutings,
  fetchRoutingDetail,
  saveRoutingSteps,
  fetchLocalBomDetail,
  fetchCandidateBomMaterials,
  fetchMultiLevelBomTree,
  fetchProcessList,
  fetchProcessCategories,
  saveProcess,
  initDefaultProcess
} from '@/api/bom'
import { fetchQcItemOptions, fetchQcPlanOptions, fetchQcPlanDetail } from '@/api/qc'
import { authState, canViewPiecePrice } from '@/stores/auth'
import { stageLabel as enumStageLabel, enumLabel } from '@/utils/enums'

const route = useRoute()
const router = useRouter()
const canViewPrice = computed(() => canViewPiecePrice(authState.profile))

/* ---------------- 节点尺寸规格常量（高紧凑） ---------------- */
const NODE_WIDTH = 180
const NODE_HEIGHT = 80

/* ---------------- 栏目折叠状态 ---------------- */
const leftCollapsed = ref(false)
const rightCollapsed = ref(false)

/* ---------------- 路线主数据 ---------------- */
const routingList = ref([])
const currentRouting = computed(() => routingList.value.find(r => r.id === currentRoutingId.value) || null)
const listLoading = ref(false)
const currentRoutingId = ref(null)
const steps = ref([])
const links = ref([])
const selectedKey = ref(null)
const selectedLinkId = ref(null)
const saving = ref(false)

/* ---------------- 画布平移缩放视口状态 ---------------- */
const canvasViewportRef = ref(null)
const panX = ref(40)
const panY = ref(40)
const scale = ref(0.9)

/* ---------------- 连线拉出草稿状态 ---------------- */
const connectingLine = ref(null)

async function loadRoutings() {
  listLoading.value = true
  try {
    const res = await fetchCandidateRoutings({})
    routingList.value = res?.data || res || []
    const qid = Number(route.query.routingId)
    if (qid && routingList.value.some(r => r.id === qid)) {
      currentRoutingId.value = qid
      await loadRouting()
    } else if (routingList.value.length) {
      currentRoutingId.value = routingList.value[0].id
      await loadRouting()
    }
  } catch (e) {
    Message.error('加载工艺路线失败: ' + (e.message || '网络异常'))
  } finally {
    listLoading.value = false
  }
}

function handleRoutingChange(val) {
  if (!val) return
  currentRoutingId.value = val
  router.replace({ path: '/app/master/routing/studio', query: { routingId: val } })
  loadRouting()
}

async function loadRouting() {
  if (!currentRoutingId.value) return
  try {
    const res = await fetchRoutingDetail({ routingId: currentRoutingId.value })
    const detail = res?.data || res
    const rawSteps = detail?.steps || []

    // 尝试读取本地已保存的自定义连线与画布节点排布
    let cached = null
    try {
      const savedStr = localStorage.getItem(`ybb_canvas_${currentRoutingId.value}`)
      if (savedStr) cached = JSON.parse(savedStr)
    } catch (_) {}

    const initialSteps = []
    const initialLinks = []

    rawSteps.forEach((s, idx) => {
      const tempKey = s.id ? `k_${s.id}` : `n_${Date.now()}_${idx}`
      
      // 检查是否有匹配的缓存坐标
      const cachedStep = cached?.steps?.find(cs => 
        (cs.processId && cs.processId === s.processId) || 
        (cs.stepCode && cs.stepCode === s.stepCode) ||
        cs.tempKey === tempKey
      )

      const defRow = Math.floor(idx / 4)
      const defCol = idx % 4
      const x = cachedStep ? cachedStep.x : (60 + defCol * 240)
      const y = cachedStep ? cachedStep.y : (60 + defRow * 130)

      let mats = []
      if (s.materialJson) {
        try {
          mats = typeof s.materialJson === 'string' ? JSON.parse(s.materialJson) : s.materialJson
        } catch (_) {}
      }

      initialSteps.push({
        ...s,
        categoryName: s.categoryName || '缝制',
        displaySeq: idx + 1,
        isQcPoint: Number(s.isQcPoint) || 0,
        parallelGroup: s.parallelGroup || null,
        materials: Array.isArray(mats) ? mats : [],
        tempKey,
        x,
        y
      })
    })

    // 恢复连线
    if (cached?.links && cached.links.length) {
      const keyMap = new Map()
      cached.steps?.forEach(cs => {
        const found = initialSteps.find(s => 
          (cs.processId && cs.processId === s.processId) || 
          (cs.stepCode && cs.stepCode === s.stepCode)
        )
        if (found) keyMap.set(cs.tempKey, found.tempKey)
      })

      cached.links.forEach(lk => {
        const src = keyMap.get(lk.sourceKey) || lk.sourceKey
        const tgt = keyMap.get(lk.targetKey) || lk.targetKey
        if (initialSteps.some(s => s.tempKey === src) && initialSteps.some(s => s.tempKey === tgt)) {
          initialLinks.push({
            ...lk,
            id: `link_${src}_${tgt}`,
            sourceKey: src,
            targetKey: tgt
          })
        }
      })
    }

    // 若无连线缓存且存在工序，默认流水线从左至右自然连接
    if (!initialLinks.length && initialSteps.length > 1) {
      for (let i = 0; i < initialSteps.length - 1; i++) {
        const cur = initialSteps[i]
        const nxt = initialSteps[i + 1]
        const isRowEnd = (i + 1) % 4 === 0
        initialLinks.push({
          id: `link_${cur.tempKey}_${nxt.tempKey}`,
          sourceKey: cur.tempKey,
          targetKey: nxt.tempKey,
          sourceSide: isRowEnd ? 'bottom' : 'right',
          targetSide: isRowEnd ? 'top' : 'left'
        })
      }
    }

    steps.value = initialSteps
    // 兼容历史数据：把连续的并行节点归一化成同一个组名
    normalizeParallelGroups(steps.value)
    links.value = initialLinks
    cleanOrphanLinks()
    selectedKey.value = null
    selectedLinkId.value = null
    updateDisplaySequence()

    // 尝试拉取本工艺路线关联款号/BOM的多级候选物料清单与树形结构供工序投料选择
    bomMaterials.value = []
    bomMaterialTreeRoot.value = null
    const targetBomId = detail?.routing?.bomId || currentRouting.value?.bomId
    const targetProductNumber = detail?.routing?.productNumber || currentRouting.value?.productNumber
    if (targetBomId || targetProductNumber) {
      try {
        const [bRes, treeRes] = await Promise.all([
          fetchCandidateBomMaterials({
            bomId: targetBomId || undefined,
            productNumber: targetProductNumber || undefined
          }),
          fetchMultiLevelBomTree({
            bomId: targetBomId || undefined,
            productNumber: targetProductNumber || undefined
          }).catch(() => null)
        ])
        const list = bRes?.data || bRes || []
        bomMaterials.value = Array.isArray(list) ? list : []
        bomMaterialTreeRoot.value = treeRes?.data || treeRes || null
      } catch (err) {
        console.warn('拉取路线关联BOM候选物料失败，尝试回退单层拉取', err)
        if (targetBomId) {
          try {
            const bRes = await fetchLocalBomDetail({ id: targetBomId })
            const bData = bRes?.data || bRes
            bomMaterials.value = bData?.materials || bData?.items || []
          } catch (_) {}
        }
      }
    }
  } catch (e) {
    Message.error('加载路线工序失败: ' + (e.message || '网络异常'))
  }
}

function resetSteps() {
  try {
    localStorage.removeItem(`ybb_canvas_${currentRoutingId.value}`)
  } catch (_) {}
  loadRouting()
  Message.info('已重置为初始流水状态')
}

/* ---------------- 拓扑排序计算保存 ---------------- */
function updateDisplaySequence() {
  const inDegree = new Map()
  const adj = new Map()
  steps.value.forEach(s => {
    inDegree.set(s.tempKey, 0)
    adj.set(s.tempKey, [])
  })

  links.value.forEach(lk => {
    if (adj.has(lk.sourceKey) && inDegree.has(lk.targetKey)) {
      adj.get(lk.sourceKey).push(lk.targetKey)
      inDegree.set(lk.targetKey, inDegree.get(lk.targetKey) + 1)
    }
  })

  const queue = steps.value
    .filter(s => inDegree.get(s.tempKey) === 0)
    .sort((a, b) => steps.value.indexOf(a) - steps.value.indexOf(b))

  let seq = 1
  const visited = new Set()

  while (queue.length) {
    const cur = queue.shift()
    if (!visited.has(cur.tempKey)) {
      visited.add(cur.tempKey)
      cur.displaySeq = seq++
      const neighbors = adj.get(cur.tempKey) || []
      neighbors.forEach(nxtKey => {
        inDegree.set(nxtKey, inDegree.get(nxtKey) - 1)
        if (inDegree.get(nxtKey) === 0) {
          const nxtNode = steps.value.find(s => s.tempKey === nxtKey)
          if (nxtNode) queue.push(nxtNode)
        }
      })
      queue.sort((a, b) => steps.value.indexOf(a) - steps.value.indexOf(b))
    }
  }

  steps.value.forEach(s => {
    if (!visited.has(s.tempKey)) {
      s.displaySeq = seq++
    }
  })
}

async function saveSteps() {
  if (!currentRoutingId.value) return
  saving.value = true
  try {
    updateDisplaySequence()
    const sortedSteps = [...steps.value].sort((a, b) => (a.displaySeq || 0) - (b.displaySeq || 0))

    // 智能识别并行分支拓扑关系：同时覆盖【汇流并行】与【分叉并行】，支持多工序支路流水
    const inMap = new Map()  // targetKey -> [sourceKeys] (多前驱汇流)
    const outMap = new Map() // sourceKey -> [targetKeys] (多分叉出流)
    links.value.forEach(lk => {
      if (!inMap.has(lk.targetKey)) inMap.set(lk.targetKey, [])
      inMap.get(lk.targetKey).push(lk.sourceKey)
      if (!outMap.has(lk.sourceKey)) outMap.set(lk.sourceKey, [])
      outMap.get(lk.sourceKey).push(lk.targetKey)
    })

    // 辅助函数：从某个直接前驱逆向回溯该支路上的所有工序节点
    function traceBranchNodes(startKey) {
      const branch = [startKey]
      let curr = startKey
      while (true) {
        const preds = inMap.get(curr) || []
        if (preds.length === 1) {
          const prev = preds[0]
          const prevOut = outMap.get(prev) || []
          // 若前驱的出度也是1，且前驱尚未被其他支路占用，则同属于该串行支路
          if (prevOut.length === 1 && !branch.includes(prev)) {
            branch.unshift(prev)
            curr = prev
            continue
          }
        }
        break
      }
      return branch
    }

    // 1. 汇流并行（多支路汇入同一个目标节点）
    inMap.forEach((preds, targetKey) => {
      if (preds.length > 1) {
        const groupBase = `PG_join_${String(targetKey).slice(-6)}`
        preds.forEach((pKey, pIdx) => {
          const branchNodes = traceBranchNodes(pKey)
          const branchKey = `${groupBase}#${pIdx + 1}`
          branchNodes.forEach(bNodeKey => {
            const st = sortedSteps.find(s => s.tempKey === bNodeKey)
            if (st && (!st.parallelGroup || st.parallelGroup.startsWith('PG_'))) {
              st.parallelGroup = branchKey
            }
          })
        })
      }
    })

    // 2. 分叉并行（一个节点分出多个分支节点）
    outMap.forEach((targets, sourceKey) => {
      if (targets.length > 1) {
        const groupBase = `PG_fork_${String(sourceKey).slice(-6)}`
        targets.forEach((tKey, tIdx) => {
          const st = sortedSteps.find(s => s.tempKey === tKey)
          if (st && !st.parallelGroup) {
            st.parallelGroup = `${groupBase}#${tIdx + 1}`
          }
        })
      }
    })

    await saveRoutingSteps({
      routingId: currentRoutingId.value,
      steps: sortedSteps.map((s, i) => ({
        processId: s.processId || null,
        stepSeq: (i + 1) * 10,
        stepCode: s.stepCode,
        stepName: s.stepName,
        stdManHour: Number(s.stdManHour) || 0,
        piecePrice: Number(s.piecePrice) || 0,
        isQcPoint: Number(s.isQcPoint) || 0,
        qcItemCodes: s.qcItemCodes || '',
        qcPlanId: s.qcPlanId || null,
        qcPlanName: s.qcPlanName || '',
        categoryId: s.categoryId || null,
        categoryName: s.categoryName || null,
        parallelGroup: s.parallelGroup || null,
        materialJson: (s.materials && s.materials.length) ? JSON.stringify(s.materials) : null,
        remark: s.remark || ''
      }))
    })

    // 同步将当前画布坐标与自定义连线持久化到本地
    try {
      const canvasState = {
        steps: steps.value.map(s => ({
          tempKey: s.tempKey,
          processId: s.processId,
          stepCode: s.stepCode,
          x: s.x,
          y: s.y
        })),
        links: links.value
      }
      localStorage.setItem(`ybb_canvas_${currentRoutingId.value}`, JSON.stringify(canvasState))
    } catch (_) {}

    Message.success('工艺路线流程已成功保存！')
  } catch (e) {
    Message.error('保存失败: ' + (e.message || '网络异常'))
  } finally {
    saving.value = false
  }
}

/* ---------------- 工序字典 ---------------- */
const dictList = ref([])
const dictLoading = ref(false)
const dictKeyword = ref('')
const categoryNames = ['裁剪', '缝制', '整烫', '包装']

const groupedDict = computed(() => {
  const kw = dictKeyword.value.trim()
  return categoryNames.map(name => ({
    id: name,
    name,
    items: dictList.value.filter(p => {
      const okCat = (p.categoryName || '缝制') === name
      const okKw = !kw || (p.processName || '').includes(kw) || (p.processCode || '').includes(kw)
      return okCat && okKw
    })
  }))
})

async function loadDict() {
  dictLoading.value = true
  try {
    const res = await fetchProcessList({ includeDisabled: false })
    dictList.value = res?.data || res || []
  } catch (e) {
    Message.error('加载工序字典失败: ' + (e.message || '网络异常'))
  } finally {
    dictLoading.value = false
  }
}

function catClassOfName(name) {
  if (name === '裁剪') return 'cut'
  if (name === '包装') return 'pack'
  if (name === '整烫') return 'iron'
  return 'sew'
}

/* ---------------- 连线几何计算（支持多锚点：左右、上下） ---------------- */
function getPortCoord(step, side) {
  if (side === 'left') {
    return { x: step.x, y: step.y + NODE_HEIGHT / 2 }
  }
  if (side === 'top') {
    return { x: step.x + NODE_WIDTH / 2, y: step.y }
  }
  if (side === 'bottom') {
    return { x: step.x + NODE_WIDTH / 2, y: step.y + NODE_HEIGHT }
  }
  return { x: step.x + NODE_WIDTH, y: step.y + NODE_HEIGHT / 2 }
}

const computedLinks = computed(() => {
  const stepMap = new Map()
  steps.value.forEach(s => stepMap.set(s.tempKey, s))

  return links.value
    .map(lk => {
      const src = stepMap.get(lk.sourceKey)
      const tgt = stepMap.get(lk.targetKey)
      if (!src || !tgt) return null

      // 自适应判断连接端点方向（如果目标在正下方，且没有显式侧，使用上下端点）
      let srcSide = lk.sourceSide || 'right'
      let tgtSide = lk.targetSide || 'left'

      if (!lk.sourceSide && !lk.targetSide) {
        if (tgt.y > src.y + 40 && Math.abs(tgt.x - src.x) < 80) {
          srcSide = 'bottom'
          tgtSide = 'top'
        }
      }

      const p1 = getPortCoord(src, srcSide)
      const p2 = getPortCoord(tgt, tgtSide)

      let d = ''
      if (srcSide === 'bottom' && tgtSide === 'top') {
        const dy = (p2.y - p1.y) * 0.5
        d = `M ${p1.x} ${p1.y} C ${p1.x} ${p1.y + dy}, ${p2.x} ${p2.y - dy}, ${p2.x} ${p2.y}`
      } else {
        const dx = Math.max(30, Math.abs(p2.x - p1.x) * 0.5)
        d = `M ${p1.x} ${p1.y} C ${p1.x + dx} ${p1.y}, ${p2.x - dx} ${p2.y}, ${p2.x} ${p2.y}`
      }

      const linkId = lk.id || `link_${src.tempKey}_${tgt.tempKey}`
      lk.id = linkId
      return {
        id: linkId,
        sourceKey: lk.sourceKey,
        targetKey: lk.targetKey,
        sourceName: src.stepName,
        targetName: tgt.stepName,
        d,
        midX: (p1.x + p2.x) / 2,
        midY: (p1.y + p2.y) / 2
      }
    })
    .filter(Boolean)
})

const totalHour = computed(() => Math.round(steps.value.reduce((a, s) => a + (Number(s.stdManHour) || 0), 0)))
const totalPrice = computed(() => steps.value.reduce((a, s) => a + (Number(s.piecePrice) || 0), 0).toFixed(2))
const qcCount = computed(() => steps.value.filter(s => Number(s.isQcPoint) === 1).length)

const selectedStep = computed(() => steps.value.find(s => s.tempKey === selectedKey.value) || null)

/* ---------------- 节点属性三大板块折叠状态（默认全展开，同屏全显） ---------------- */
const collapsedPropSecs = ref(new Set())
function togglePropSec(secKey) {
  if (collapsedPropSecs.value.has(secKey)) {
    collapsedPropSecs.value.delete(secKey)
  } else {
    collapsedPropSecs.value.add(secKey)
  }
}
function isPropSecCollapsed(secKey) {
  return collapsedPropSecs.value.has(secKey)
}

/* ---------------- 左侧工序字典库分类折叠状态 ---------------- */
const collapsedCats = ref(new Set(['整烫']))
function toggleCatCollapse(catName) {
  if (collapsedCats.value.has(catName)) {
    collapsedCats.value.delete(catName)
  } else {
    collapsedCats.value.add(catName)
  }
}
function isCatCollapsed(catName) {
  return collapsedCats.value.has(catName)
}

const propActiveTab = ref('basic')
const bomMaterials = ref([])
const bomMaterialTreeRoot = ref(null)
const materialPickerVisible = ref(false)

const bomMaterialTreeData = computed(() => {
  const assigned = new Set((selectedStep.value?.materials || []).map(m => m.materialNumber))
  const root = bomMaterialTreeRoot.value
  if (root && Array.isArray(root.children) && root.children.length > 0) {
    let seq = 0
    const buildNodes = (nodes, prefix = 'm') => nodes.map((n, idx) => {
      const mNum = n.materialNumber || n.material_number || ''
      const isAssigned = assigned.has(mNum)
      const key = `${prefix}_${idx}_${seq++}`
      return {
        key,
        raw: n,
        assigned: isAssigned,
        selectable: !isAssigned,
        children: Array.isArray(n.children) && n.children.length > 0 ? buildNodes(n.children, key) : undefined
      }
    })
    return buildNodes(root.children)
  }
  // 兜底：若无树形接口返回，则把平铺候选转单层树
  return (bomMaterials.value || []).map((bm, idx) => {
    const mNum = bm.material_number || bm.materialNumber || ''
    const isAssigned = assigned.has(mNum)
    return {
      key: `flat_${idx}`,
      raw: bm,
      assigned: isAssigned,
      selectable: !isAssigned
    }
  })
})

function handleSelectMaterialTreeNode(_keys, data) {
  const node = data?.node
  if (!node || !node.raw || node.assigned) return
  handleAddMaterialFromBom(node.raw)
  materialPickerVisible.value = false
}

// 从工序字典中反查基准标准工时与基准工价
const dictBenchmark = computed(() => {
  if (!selectedStep.value) return null
  const cur = selectedStep.value
  return dictList.value.find(p => (cur.processId && p.id === cur.processId) || (p.processCode && p.processCode === cur.stepCode)) || null
})

// 当前选中工步关联的投料物料清单
const selectedStepMaterials = computed(() => {
  if (!selectedStep.value) return []
  if (!selectedStep.value.materials) {
    selectedStep.value.materials = []
  }
  return selectedStep.value.materials
})

// 当前可选的 BOM 子件清单（过滤掉已选的物料）
const availableBomMaterials = computed(() => {
  if (!bomMaterials.value?.length) return []
  const currentAssigned = new Set((selectedStep.value?.materials || []).map(m => m.materialNumber))
  return bomMaterials.value.filter(bm => {
    const mNum = bm.material_number || bm.materialNumber
    return !currentAssigned.has(mNum)
  })
})

// 从 BOM 分配物料到工步
function handleAddMaterialFromBom(bm) {
  if (!selectedStep.value) return
  if (!selectedStep.value.materials) selectedStep.value.materials = []
  const quota = bm.dosage != null ? Number(bm.dosage) : (
    bm.dosage_numerator != null && bm.dosage_denominator != null && Number(bm.dosage_denominator) > 0
      ? Number((Number(bm.dosage_numerator) / Number(bm.dosage_denominator)).toFixed(4))
      : 1
  )
  selectedStep.value.materials.push({
    materialNumber: bm.material_number || bm.materialNumber,
    materialName: bm.material_name || bm.materialName,
    quotaQty: quota,
    unitName: bm.unitName || bm.material_unit_name || bm.materialUnitName || '件',
    scrapRate: Number(bm.scrap) || 0,
    remark: bm.machinepos || ''
  })
}

// 移除工步投料物料
function removeMaterialFromStep(idx) {
  if (selectedStep.value?.materials) {
    selectedStep.value.materials.splice(idx, 1)
  }
}

/* ---------------- 质检项联动与大类配置 ---------------- */
const categoryList = ref([])
const qcItemOptionsCache = ref({})

async function loadCategories() {
  try {
    const res = await fetchProcessCategories()
    categoryList.value = res?.data || res || []
  } catch (_) {}
}

const selectedCategoryCode = computed(() => {
  if (!selectedStep.value) return ''
  const catName = selectedStep.value.categoryName
  const catId = selectedStep.value.categoryId
  if (catId) {
    const found = categoryList.value.find(c => c.id === catId)
    if (found?.categoryCode) return found.categoryCode
  }
  if (catName) {
    const found = categoryList.value.find(c => c.categoryName === catName)
    if (found?.categoryCode) return found.categoryCode
    if (catName.includes('裁')) return 'CUT'
    if (catName.includes('缝')) return 'SEW'
    if (catName.includes('烫')) return 'IRON'
    if (catName.includes('包')) return 'PACK'
    if (catName.includes('检')) return 'SAFETY'
  }
  return ''
})

const categoryQcItems = computed(() => {
  const code = selectedCategoryCode.value
  if (!code) return []
  return qcItemOptionsCache.value[code] || []
})

watch(selectedCategoryCode, async (code) => {
  if (!code || qcItemOptionsCache.value[code]) return
  try {
    const res = await fetchQcItemOptions(code)
    qcItemOptionsCache.value[code] = res?.data || res || []
  } catch (_) {}
}, { immediate: true })

function isQcItemSelected(code) {
  if (!selectedStep.value || !selectedStep.value.qcItemCodes) return false
  const list = String(selectedStep.value.qcItemCodes).split(',').map(s => s.trim())
  return list.includes(code)
}

function toggleQcItem(code) {
  if (!selectedStep.value) return
  let list = selectedStep.value.qcItemCodes
    ? String(selectedStep.value.qcItemCodes).split(',').map(s => s.trim()).filter(Boolean)
    : []
  if (list.includes(code)) {
    list = list.filter(c => c !== code)
  } else {
    list.push(code)
  }
  selectedStep.value.qcItemCodes = list.join(',')
}

function selectAllQcItems() {
  if (!selectedStep.value || !categoryQcItems.value.length) return
  const codes = categoryQcItems.value.map(i => i.itemCode)
  selectedStep.value.qcItemCodes = codes.join(',')
}

function clearQcItems() {
  if (!selectedStep.value) return
  selectedStep.value.qcItemCodes = ''
}

function syncSpecFromDict() {
  if (!selectedStep.value) return
  const cur = selectedStep.value
  const found = dictList.value.find(p =>
    (cur.processId && p.id === cur.processId) ||
    (cur.stepCode && p.processCode === cur.stepCode) ||
    (cur.stepName && p.processName === cur.stepName)
  )
  if (!found) {
    Message.warning('工序字典中未匹配到此工序的标准数据')
    return
  }
  // 仅引用工序库的标准 SOP 文本。质检控制点状态与质检方案归路线节点自身管理，
  // 不被工序字典反向覆盖（字典的 isQcPoint 只在工序初次加入路线时作默认值）。
  cur.remark = found.remark || ''
  Message.success(`已引用工序「${found.processName}」的标准作业指导`)
}

/* ---------------- 质检方案挂载（工艺节点挂载方案，方案定义质检内容） ---------------- */
const qcPlanOptions = ref([])
const planPreviewVisible = ref(false)
const planPreview = ref(null)
const planPreviewLoading = ref(false)

async function loadQcPlanOptions() {
  try {
    const res = await fetchQcPlanOptions({})
    qcPlanOptions.value = Array.isArray(res) ? res : (res?.records || [])
  } catch (_) {
    qcPlanOptions.value = []
  }
}

function stageLabel(stage) {
  // 检验阶段 = 工艺工段编码，字典名称优先，其余走统一枚举（含 ALL 全工段）
  return enumStageLabel(stage, categoryList.value)
}

// 节点工段 → 可挂载的质检方案：只允许同工段方案或全工段方案，杜绝"裁剪工序挂缝制方案"
const availableQcPlans = computed(() => {
  if (!selectedStep.value) return qcPlanOptions.value
  const code = selectedCategoryCode.value
  if (!code) return qcPlanOptions.value
  return qcPlanOptions.value.filter(p => p.inspectStage === code || p.inspectStage === 'ALL')
})

function sampleBrief(plan) {
  if (!plan) return ''
  if (plan.sampleType === 'FULL') return enumLabel('sampleType', 'FULL')
  if (plan.sampleType === 'AQL') return String(plan.aqlStandard || '').replace('AQL_', 'AQL ')
  if (plan.sampleType === 'FIXED_QTY') return `固定 ${plan.fixedSampleQty ?? 5} 件`
  return `比例 ${plan.sampleRate ?? 10}%`
}

function getStepCategoryCode(step) {
  if (!step) return ''
  const catId = step.categoryId
  if (catId) {
    const found = categoryList.value.find(c => c.id === catId)
    if (found?.categoryCode) return found.categoryCode
  }
  const catName = step.categoryName
  if (catName) {
    const found = categoryList.value.find(c => c.categoryName === catName)
    if (found?.categoryCode) return found.categoryCode
    if (catName.includes('裁')) return 'CUT'
    if (catName.includes('缝')) return 'SEW'
    if (catName.includes('烫')) return 'IRON'
    if (catName.includes('包')) return 'PACK'
    if (catName.includes('检')) return 'SAFETY'
  }
  return ''
}

// 智能判断当前工序是否为该工段的【末道工序】（基于工艺拓扑后置依赖与工序顺序）
const isLastStepOfSection = computed(() => {
  if (!selectedStep.value) return false
  const currentKey = selectedStep.value.tempKey
  const catCode = selectedCategoryCode.value || getStepCategoryCode(selectedStep.value)
  if (!catCode) return false

  const sameSectionSteps = steps.value.filter(s => getStepCategoryCode(s) === catCode)
  if (sameSectionSteps.length <= 1) return true

  // 拓扑连线判断：如果有连线指向同工段的另一节点，说明该节点不是最后一道
  const hasSubsequentSameSection = computedLinks.value.some(lk => {
    if (lk.sourceKey !== currentKey) return false
    const targetStep = steps.value.find(s => s.tempKey === lk.targetKey)
    if (!targetStep) return false
    return getStepCategoryCode(targetStep) === catCode
  })
  if (!hasSubsequentSameSection) return true

  // 兜底：若同工段都有连线，则按工序数组最后一条为准
  return sameSectionSteps[sameSectionSteps.length - 1].tempKey === currentKey
})

// 判断方案是否为“工段综合质检方案 / 出段总检”
function isComprehensivePlan(plan) {
  if (!plan) return false
  const name = String(plan.planName || '')
  return name.includes('综合') || plan.inspectType === 'FINAL' || plan.inspectStage === 'ALL'
}

// 关闭 QC 开关时清空方案引用，避免残留脏数据
function onQcPointChange(val) {
  if (Number(val) !== 1 && selectedStep.value) {
    selectedStep.value.qcPlanId = null
    selectedStep.value.qcPlanName = ''
  }
}

function onQcPlanChange(planId) {
  if (!selectedStep.value) return
  const found = qcPlanOptions.value.find(p => p.id === planId)
  selectedStep.value.qcPlanName = found?.planName || ''
}

async function openPlanPreview() {
  const planId = selectedStep.value?.qcPlanId
  if (!planId) return
  planPreviewLoading.value = true
  planPreviewVisible.value = true
  try {
    planPreview.value = await fetchQcPlanDetail(planId)
  } catch (err) {
    Message.error('加载质检方案详情失败: ' + (err.message || '网络异常'))
  } finally {
    planPreviewLoading.value = false
  }
}

function openPlanManage() {
  const win = window.open('/app/quality/plans', '_blank')
  if (!win) Message.info('请在新标签页打开质检方案菜单创建方案')
}

const selectedStepInLinks = computed(() => {
  if (!selectedKey.value) return []
  return computedLinks.value.filter(lk => lk.targetKey === selectedKey.value)
})

const selectedStepOutLinks = computed(() => {
  if (!selectedKey.value) return []
  return computedLinks.value.filter(lk => lk.sourceKey === selectedKey.value)
})

function selectStep(s) {
  selectedKey.value = s.tempKey
  selectedLinkId.value = null
}

function selectLink(lk) {
  if (!lk || !lk.id) return
  selectedLinkId.value = lk.id
  selectedKey.value = null
}

function cleanOrphanLinks() {
  const stepKeys = new Set(steps.value.map(s => s.tempKey))
  links.value = links.value.filter(l => l && stepKeys.has(l.sourceKey) && stepKeys.has(l.targetKey))
}

function deleteLink(linkId) {
  if (!linkId) return
  links.value = links.value.filter(l => l && l.id !== linkId && `link_${l.sourceKey}_${l.targetKey}` !== linkId)
  if (selectedLinkId.value === linkId) selectedLinkId.value = null
  cleanOrphanLinks()
  updateDisplaySequence()
  Message.info('连线已删除')
}

function toggleQcPoint(s) {
  s.isQcPoint = Number(s.isQcPoint) === 1 ? 0 : 1
}

function removeStep(s) {
  const key = s.tempKey
  steps.value = steps.value.filter(x => x.tempKey !== key)
  cleanOrphanLinks()
  if (selectedKey.value === key) selectedKey.value = null
  updateDisplaySequence()
  Message.info(`工序「${s.stepName}」已移除`)
}

/* ---------------- 设为并行分支辅助 ---------------- */
function createParallelBranchForSelected() {
  if (!selectedStep.value) return
  const s = selectedStep.value
  const pgName = `PG_${Date.now().toString().slice(-4)}`
  s.parallelGroup = pgName

  // 复制一个平行分支节点
  const clone = {
    ...s,
    tempKey: `n_${Date.now()}_${Math.floor(Math.random() * 1000)}`,
    stepName: `${s.stepName} (分支B)`,
    x: s.x,
    y: s.y + 105,
    parallelGroup: pgName
  }

  // 自动复制前置与后置连线给分支B
  const inLks = links.value.filter(l => l.targetKey === s.tempKey)
  const outLks = links.value.filter(l => l.sourceKey === s.tempKey)

  steps.value.push(clone)

  inLks.forEach(l => {
    links.value.push({
      id: `link_${l.sourceKey}_${clone.tempKey}`,
      sourceKey: l.sourceKey,
      targetKey: clone.tempKey,
      sourceSide: 'right',
      targetSide: 'left'
    })
  })
  outLks.forEach(l => {
    links.value.push({
      id: `link_${clone.tempKey}_${l.targetKey}`,
      sourceKey: clone.tempKey,
      targetKey: l.targetKey,
      sourceSide: 'right',
      targetSide: 'left'
    })
  })

  updateDisplaySequence()
  Message.success('已自动生成并行分流工序卡片并接入流程')
}

/* ---------------- 拖拽工序从字典到画布 ---------------- */
function onDictDragStart(ev, p) {
  ev.dataTransfer.setData('application/json', JSON.stringify(p))
}

function onCanvasDragOver(ev) {
  ev.dataTransfer.dropEffect = 'copy'
}

function onCanvasDrop(ev) {
  const data = ev.dataTransfer.getData('application/json')
  if (!data) return
  try {
    const p = JSON.parse(data)
    const rect = canvasViewportRef.value.getBoundingClientRect()
    const worldX = Math.round((ev.clientX - rect.left - panX.value) / scale.value - NODE_WIDTH / 2)
    const worldY = Math.round((ev.clientY - rect.top - panY.value) / scale.value - NODE_HEIGHT / 2)

    const newStep = {
      processId: p.id,
      categoryId: p.categoryId,
      categoryName: p.categoryName || '缝制',
      stepCode: p.processCode,
      stepName: p.processName,
      stdManHour: p.stdManHour || 0,
      piecePrice: p.piecePrice || 0,
      isQcPoint: 0,
      qcItemCodes: p.qcItemCodes || '',
      remark: p.remark || '',
      parallelGroup: null,
      tempKey: `n_${Date.now()}_${Math.floor(Math.random() * 1000)}`,
      x: Math.max(10, worldX),
      y: Math.max(10, worldY)
    }

    steps.value.push(newStep)
    selectedKey.value = newStep.tempKey
    updateDisplaySequence()
    Message.success(`工序「${p.processName}」已添加`)
  } catch (err) {
    console.error('拖拽工序异常', err)
  }
}

function addStepFromDict(p) {
  let maxX = 40
  let targetY = 60
  if (steps.value.length) {
    const last = steps.value[steps.value.length - 1]
    maxX = Math.max(...steps.value.map(s => s.x)) + 230
    targetY = last.y
  }
  const newStep = {
    processId: p.id,
    categoryId: p.categoryId,
    categoryName: p.categoryName || '缝制',
    stepCode: p.processCode,
    stepName: p.processName,
    stdManHour: p.stdManHour || 0,
    piecePrice: p.piecePrice || 0,
    isQcPoint: 0,
    qcItemCodes: p.qcItemCodes || '',
    remark: p.remark || '',
    parallelGroup: null,
    tempKey: `n_${Date.now()}_${Math.floor(Math.random() * 1000)}`,
    x: maxX,
    y: targetY
  }
  const prevKey = selectedKey.value || (steps.value.length ? steps.value[steps.value.length - 1].tempKey : null)

  steps.value.push(newStep)
  if (prevKey) {
    links.value.push({
      id: `link_${prevKey}_${newStep.tempKey}`,
      sourceKey: prevKey,
      targetKey: newStep.tempKey,
      sourceSide: 'right',
      targetSide: 'left'
    })
  }

  selectedKey.value = newStep.tempKey
  updateDisplaySequence()
  // 插入后自动按网格重排，避免新节点与已有节点重叠/跑出画布
  relayoutGrid()
  Message.success(`已添加并连接「${p.processName}」`)
}

/* ---------------- 节点拖动 ---------------- */
function onNodeMouseDown(ev, s) {
  if (ev.button !== 0) return
  selectedKey.value = s.tempKey
  selectedLinkId.value = null

  const startMouseX = ev.clientX
  const startMouseY = ev.clientY
  const startNodeX = s.x
  const startNodeY = s.y

  function onMouseMove(e) {
    const dx = (e.clientX - startMouseX) / scale.value
    const dy = (e.clientY - startMouseY) / scale.value
    s.x = Math.max(0, Math.round(startNodeX + dx))
    s.y = Math.max(0, Math.round(startNodeY + dy))
  }

  function onMouseUp() {
    window.removeEventListener('mousemove', onMouseMove)
    window.removeEventListener('mouseup', onMouseUp)
    updateDisplaySequence()
  }

  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onMouseUp)
}

/* ---------------- 锚点拖拽拉线 ---------------- */
function onPortOutMouseDown(ev, s, side = 'right') {
  ev.stopPropagation()
  selectedKey.value = s.tempKey

  const rect = canvasViewportRef.value.getBoundingClientRect()
  const p = getPortCoord(s, side)

  connectingLine.value = {
    sourceKey: s.tempKey,
    sourceSide: side,
    currentX: p.x,
    currentY: p.y,
    d: `M ${p.x} ${p.y} L ${p.x} ${p.y}`
  }

  function onMouseMove(e) {
    const mouseWorldX = (e.clientX - rect.left - panX.value) / scale.value
    const mouseWorldY = (e.clientY - rect.top - panY.value) / scale.value
    const dx = Math.max(30, Math.abs(mouseWorldX - p.x) * 0.5)

    connectingLine.value.currentX = mouseWorldX
    connectingLine.value.currentY = mouseWorldY
    connectingLine.value.d = `M ${p.x} ${p.y} C ${p.x + dx} ${p.y}, ${mouseWorldX - dx} ${mouseWorldY}, ${mouseWorldX} ${mouseWorldY}`
  }

  function onMouseUp() {
    window.removeEventListener('mousemove', onMouseMove)
    window.removeEventListener('mouseup', onMouseUp)
    connectingLine.value = null
  }

  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onMouseUp)
}

function onPortInMouseUp(targetStep, targetSide = 'left') {
  if (!connectingLine.value) return
  const srcKey = connectingLine.value.sourceKey
  const srcSide = connectingLine.value.sourceSide || 'right'
  const tgtKey = targetStep.tempKey

  if (srcKey === tgtKey) {
    Message.warning('不能连接自身')
    return
  }

  const exists = links.value.some(l => l.sourceKey === srcKey && l.targetKey === tgtKey)
  if (exists) {
    Message.warning('这两道工序之间已存在连线')
    return
  }

  if (createsCycle(srcKey, tgtKey)) {
    Message.warning('不能建立循环回路（工艺路线必须是有向无环图）')
    return
  }

  links.value.push({
    id: `link_${srcKey}_${tgtKey}`,
    sourceKey: srcKey,
    targetKey: tgtKey,
    sourceSide: srcSide,
    targetSide: targetSide
  })

  updateDisplaySequence()
  Message.success('成功连接工序')
  connectingLine.value = null
}

function createsCycle(newSrc, newTgt) {
  const adj = new Map()
  links.value.forEach(l => {
    if (!adj.has(l.sourceKey)) adj.set(l.sourceKey, [])
    adj.get(l.sourceKey).push(l.targetKey)
  })
  if (!adj.has(newSrc)) adj.set(newSrc, [])
  adj.get(newSrc).push(newTgt)

  const visited = new Set()
  const recStack = new Set()

  function dfs(node) {
    visited.add(node)
    recStack.add(node)
    const neighbors = adj.get(node) || []
    for (const nxt of neighbors) {
      if (!visited.has(nxt)) {
        if (dfs(nxt)) return true
      } else if (recStack.has(nxt)) {
        return true
      }
    }
    recStack.delete(node)
    return false
  }

  for (const s of steps.value) {
    if (!visited.has(s.tempKey)) {
      if (dfs(s.tempKey)) return true
    }
  }
  return false
}

/* ---------------- 画布平移与滚轮缩放 ---------------- */
function onViewportMouseDown(ev) {
  if (ev.button === 1 || ev.button === 0) {
    selectedKey.value = null
    selectedLinkId.value = null

    const startX = ev.clientX
    const startY = ev.clientY
    const origPanX = panX.value
    const origPanY = panY.value

    function onMouseMove(e) {
      panX.value = origPanX + (e.clientX - startX)
      panY.value = origPanY + (e.clientY - startY)
    }

    function onMouseUp() {
      window.removeEventListener('mousemove', onMouseMove)
      window.removeEventListener('mouseup', onMouseUp)
    }

    window.addEventListener('mousemove', onMouseMove)
    window.addEventListener('mouseup', onMouseUp)
  }
}

function onViewportWheel(ev) {
  const zoomFactor = ev.deltaY < 0 ? 1.08 : 0.92
  const newScale = Math.min(2.0, Math.max(0.3, scale.value * zoomFactor))

  const rect = canvasViewportRef.value.getBoundingClientRect()
  const mouseX = ev.clientX - rect.left
  const mouseY = ev.clientY - rect.top

  panX.value = mouseX - (mouseX - panX.value) * (newScale / scale.value)
  panY.value = mouseY - (mouseY - panY.value) * (newScale / scale.value)
  scale.value = Number(newScale.toFixed(2))
}

function zoomDelta(delta) {
  scale.value = Number(Math.min(2.0, Math.max(0.3, scale.value + delta)).toFixed(2))
}

/* ---------------- 自动全览适应画布 (Fit View) ---------------- */
function fitView() {
  if (!steps.value.length || !canvasViewportRef.value) return

  const minX = Math.min(...steps.value.map(s => s.x))
  const maxX = Math.max(...steps.value.map(s => s.x + NODE_WIDTH))
  const minY = Math.min(...steps.value.map(s => s.y))
  const maxY = Math.max(...steps.value.map(s => s.y + NODE_HEIGHT))

  const contentW = maxX - minX + 80
  const contentH = maxY - minY + 80

  const rect = canvasViewportRef.value.getBoundingClientRect()
  const vpW = rect.width || 800
  const vpH = rect.height || 600

  const sX = vpW / contentW
  const sY = vpH / contentH
  const newScale = Math.min(1.0, Math.max(0.4, Math.min(sX, sY) * 0.9))

  scale.value = Number(newScale.toFixed(2))
  panX.value = Math.round((vpW - contentW * newScale) / 2 - minX * newScale + 40 * newScale)
  panY.value = Math.round((vpH - contentH * newScale) / 2 - minY * newScale + 40 * newScale)
}

function onKeyDown(ev) {
  if (ev.key === 'Delete' || ev.key === 'Backspace') {
    if (selectedLinkId.value) {
      deleteLink(selectedLinkId.value)
    } else if (selectedKey.value) {
      const s = steps.value.find(x => x.tempKey === selectedKey.value)
      if (s) removeStep(s)
    }
  }
}

/* ---------------- 归一化并行组名（兼容历史数据组名各自不同的情况） ---------------- */
function normalizeParallelGroups(list) {
  let i = 0
  while (i < list.length) {
    if (list[i] && list[i].parallelGroup) {
      const groupName = list[i].parallelGroup
      let j = i + 1
      while (j < list.length && list[j] && list[j].parallelGroup) {
        list[j].parallelGroup = groupName
        j++
      }
      i = j
    } else {
      i++
    }
  }
}

/* ---------------- 网格重排（只调整坐标，不动连线） ---------------- */
function relayoutGrid() {
  if (!steps.value.length) return
  const COLS = 4
  const COL_W = 240
  const ROW_H = 130
  const START_X = 60
  const START_Y = 60
  const sorted = [...steps.value].sort((a, b) => (a.displaySeq || 0) - (b.displaySeq || 0))
  sorted.forEach((s, idx) => {
    s.x = START_X + (idx % COLS) * COL_W
    s.y = START_Y + Math.floor(idx / COLS) * ROW_H
  })
}

/* ---------------- 智能规整排版（标准流水线逻辑，保持 100% 舒适原尺寸） ---------------- */
function autoLayoutClean() {
  if (!steps.value.length) return

  updateDisplaySequence()
  const sorted = [...steps.value].sort((a, b) => (a.displaySeq || 0) - (b.displaySeq || 0))

  const COLS = 4 // 每行4个工序
  relayoutGrid()

  // 只重排节点坐标，保留用户已连好的连线（含并行分支等手工连线），不再重建
  const existed = new Set(links.value.map(l => `${l.sourceKey}->${l.targetKey}`))
  // 对完全没有连线的新节点补一条顺序连线，已有连线一律不动
  for (let i = 0; i < sorted.length - 1; i++) {
    const cur = sorted[i]
    const nxt = sorted[i + 1]
    const hasFrom = links.value.some(l => l.sourceKey === cur.tempKey)
    const key = `${cur.tempKey}->${nxt.tempKey}`
    if (!hasFrom && !existed.has(key)) {
      const isRowEnd = (i + 1) % COLS === 0
      links.value.push({
        id: `link_${cur.tempKey}_${nxt.tempKey}`,
        sourceKey: cur.tempKey,
        targetKey: nxt.tempKey,
        sourceSide: isRowEnd ? 'bottom' : 'right',
        targetSide: isRowEnd ? 'top' : 'left'
      })
    }
  }

  // 保持清晰舒适的 100% 原始大小，不强行压缩成蚂蚁
  scale.value = 1.0
  panX.value = 40
  panY.value = 40
  Message.success('画布已规整排版（原有连线保持不变）')
}

/* ---------------- 布局2: 并行多分支层次拓扑排版 ---------------- */
function autoLayoutParallel() {
  if (!steps.value.length) return

  const inDegree = new Map()
  const adj = new Map()
  steps.value.forEach(s => {
    inDegree.set(s.tempKey, 0)
    adj.set(s.tempKey, [])
  })
  links.value.forEach(lk => {
    if (adj.has(lk.sourceKey) && inDegree.has(lk.targetKey)) {
      adj.get(lk.sourceKey).push(lk.targetKey)
      inDegree.set(lk.targetKey, inDegree.get(lk.targetKey) + 1)
    }
  })

  const rankMap = new Map()
  let queue = steps.value.filter(s => inDegree.get(s.tempKey) === 0)
  queue.forEach(s => rankMap.set(s.tempKey, 0))

  while (queue.length) {
    const cur = queue.shift()
    const r = rankMap.get(cur.tempKey)
    const nxts = adj.get(cur.tempKey) || []
    nxts.forEach(nk => {
      const curRank = rankMap.get(nk) || 0
      rankMap.set(nk, Math.max(curRank, r + 1))
      inDegree.set(nk, inDegree.get(nk) - 1)
      if (inDegree.get(nk) === 0) {
        const nxtNode = steps.value.find(s => s.tempKey === nk)
        if (nxtNode) queue.push(nxtNode)
      }
    })
  }

  const layers = []
  steps.value.forEach(s => {
    const r = rankMap.get(s.tempKey) || 0
    if (!layers[r]) layers[r] = []
    layers[r].push(s)
  })

  layers.forEach((nodes, layerIdx) => {
    const layerHeight = (nodes.length - 1) * 110
    nodes.forEach((s, rowIdx) => {
      s.x = 50 + layerIdx * 230
      // 垂直居中对齐
      s.y = 80 + rowIdx * 110 - layerHeight / 2 + 100
    })
  })

  updateDisplaySequence()
  fitView()
  Message.success('已应用分层并行拓扑排版')
}

/* ---------------- 一键初始化标准流水 ---------------- */
async function initStandard() {
  try {
    await initDefaultProcess()
    await loadDict()
    Message.success('工序字典标准库已就绪，请从左侧拖拽加入')
  } catch (e) {
    Message.error('初始化失败: ' + (e.message || '网络异常'))
  }
}

/* ---------------- 工序字典编辑 ---------------- */
const processFormVisible = ref(false)
const processSaving = ref(false)
const processForm = reactive({
  id: null,
  categoryName: '缝制',
  processCode: '',
  processName: '',
  stdManHour: 0,
  piecePrice: 0
})

function openProcessForm(p) {
  if (p) {
    Object.assign(processForm, {
      id: p.id,
      categoryName: p.categoryName || '缝制',
      processCode: p.processCode,
      processName: p.processName,
      stdManHour: p.stdManHour || 0,
      piecePrice: p.piecePrice || 0
    })
  } else {
    Object.assign(processForm, {
      id: null,
      categoryName: '缝制',
      processCode: '',
      processName: '',
      stdManHour: 0,
      piecePrice: 0
    })
  }
  processFormVisible.value = true
}

async function saveProcessForm() {
  if (!processForm.processCode || !processForm.processName) {
    Message.warning('请填写工序编码与名称')
    return
  }
  processSaving.value = true
  try {
    await saveProcess({ ...processForm })
    Message.success('工序已保存')
    processFormVisible.value = false
    await loadDict()
  } catch (e) {
    Message.error('保存失败: ' + (e.message || '网络异常'))
  } finally {
    processSaving.value = false
  }
}

onMounted(() => {
  loadRoutings()
  loadDict()
  loadCategories()
  loadQcPlanOptions()
})
</script>

<style scoped>
/* 对齐 ProductArchive 标杆的高级工具栏 */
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

/* 路线标识胶囊 */
.route-badge-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  font-size: 12.5px;
  color: var(--color-text-1);
  white-space: nowrap;
}
.rb-prod {
  font-weight: 600;
  color: var(--color-text-2);
}
.rb-name {
  font-weight: 600;
}
.rb-code {
  font-size: 11px;
  color: var(--color-text-3);
}

/* 融入背景的轻质感按钮 (对齐 UX 呼吸自然感) */
.btn-subtle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 30px;
  padding: 0 12px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--color-text-2);
  background: var(--color-fill-2);
  border: 1px solid transparent;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.15s ease;
  white-space: nowrap;
}
.btn-subtle:hover:not(:disabled) {
  background: var(--color-fill-3);
  color: var(--color-text-1);
}
.btn-subtle.btn-save {
  color: rgb(var(--primary-6));
  background: rgba(var(--primary-6), 0.08);
  border: 1px solid rgba(var(--primary-6), 0.2);
  font-weight: 600;
}
.btn-subtle.btn-save:hover:not(:disabled) {
  background: rgba(var(--primary-6), 0.16);
  color: rgb(var(--primary-7));
}

/* 融入工作台画布背景的高质感操作群 */
.studio-action-cluster {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 3px 4px;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
}
.btn-save-hero {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 30px;
  padding: 0 14px;
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, rgb(var(--primary-6)) 0%, rgb(var(--primary-7)) 100%);
  border: none;
  border-radius: 6px;
  cursor: pointer;
  box-shadow: 0 2px 6px rgba(var(--primary-6), 0.3);
  transition: all 0.2s ease;
  white-space: nowrap;
}
.btn-save-hero:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 10px rgba(var(--primary-6), 0.4);
}
.btn-save-hero:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  box-shadow: none;
}
.btn-subtle:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.shortcut-tip {
  font-size: 12px;
  color: var(--color-text-4);
  margin-right: 6px;
}
.empty-box { display: flex; align-items: center; justify-content: center; padding: 100px 0; }

.studio {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  gap: 0;
  height: calc(100vh - 145px);
  min-height: 600px;
  background: var(--bg-surface);
  border: 1px solid var(--border-subtle);
  border-radius: 12px;
  overflow: hidden;
}

/* 左侧栏 */
.pane-left {
  width: 230px;
  border-right: 1px solid var(--border-subtle);
  background: var(--bg-subtle);
  padding: 10px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  transition: width .2s ease, padding .2s ease;
}
.pane-left.is-collapsed {
  width: 38px;
  padding: 8px 4px;
  overflow: hidden;
  cursor: pointer;
}
.pane-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.pane-head-ops { display: flex; align-items: center; gap: 2px; }
.pane-title { font-size: 12.5px; font-weight: 700; letter-spacing: .02em; }
.pane-loading { display: flex; justify-content: center; padding: 30px 0; }
.pane-empty { padding: 30px 10px; text-align: center; font-size: 11.5px; color: var(--text-muted); }
.drag-hint { font-size: 10px; color: var(--text-muted); margin-bottom: 6px; line-height: 1.3; }

.collapsed-bar {
  writing-mode: vertical-rl;
  font-size: 11px;
  color: #64748b;
  letter-spacing: .15em;
  padding: 16px 2px;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}

.dict-cat { margin-bottom: 10px; }
.dict-cat-h {
  display: flex; align-items: center; justify-content: space-between;
  padding: 4px 8px; border-radius: 5px; font-size: 10.5px; font-weight: 700; margin-bottom: 4px;
}
.dict-cat-h.cut { background: #fbeee0; color: #8a5a24; }
.dict-cat-h.sew { background: #eaf3ee; color: #1c4a3a; }
.dict-cat-h.iron { background: #fff0e6; color: #b25900; }
.dict-cat-h.pack { background: #e6f0fa; color: #23527c; }
.dict-cat-h .n { font-family: var(--font-mono, monospace); font-size: 9.5px; opacity: .8; }

.dict-item {
  display: flex; align-items: center; gap: 5px;
  padding: 6px 8px; margin-bottom: 4px; background: var(--bg-surface);
  border: 1px solid var(--border-subtle); border-radius: 6px; font-size: 11px; cursor: grab;
  transition: all .15s ease;
  user-select: none;
}
.dict-item:hover { border-color: var(--accent-primary, #165dff); background: #f0f6ff; transform: translateY(-1px); }
.dict-item:active { cursor: grabbing; }
.dict-item .grip { color: var(--border-strong); letter-spacing: -2px; font-size: 11px; }
.dict-item .nm { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 500; }
.dict-item .h { font-family: var(--font-mono, monospace); font-size: 9.5px; color: var(--text-muted); }
.dict-empty { padding: 6px; font-size: 10.5px; color: var(--text-muted); text-align: center; }

/* 中间视口 */
.pane-mid { display: flex; flex-direction: column; min-width: 0; position: relative; }
.canvas-bar {
  display: flex; align-items: center; justify-content: space-between;
  padding: 7px 14px; border-bottom: 1px solid var(--border-subtle); background: var(--bg-surface);
  z-index: 5;
}
.canvas-bar .l { display: flex; gap: 14px; }
.canvas-bar .stat { font-size: 11px; color: var(--text-muted); }
.canvas-bar .stat b { color: var(--text-primary); font-family: var(--font-mono, monospace); }
.zoom-text { font-size: 11px; font-family: var(--font-mono, monospace); min-width: 36px; text-align: center; }

.canvas-viewport {
  flex: 1;
  position: relative;
  overflow: hidden;
  background-color: #fafbfc;
  background-image:
    radial-gradient(circle, #cbd5e1 1.2px, transparent 1.2px);
  background-size: 20px 20px;
  outline: none;
  cursor: grab;
}
.canvas-viewport:active { cursor: grabbing; }

.canvas-world {
  position: absolute;
  top: 0;
  left: 0;
  width: 5000px;
  height: 5000px;
  pointer-events: none;
}

/* SVG 连线层 */
.canvas-svg-layer {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  overflow: visible;
}

.link-hitarea {
  fill: none;
  stroke: transparent;
  stroke-width: 18;
  cursor: pointer;
  pointer-events: stroke;
}

.link-line {
  fill: none;
  stroke: #165dff;
  stroke-width: 2.2;
  stroke-dasharray: 5 3;
  pointer-events: stroke;
  cursor: pointer;
  transition: stroke .15s ease;
}
.link-line:hover {
  stroke: #ff7d00;
  stroke-width: 3;
}
.link-line.selected {
  stroke: #ff4d4f;
  stroke-width: 3;
  stroke-dasharray: none;
}

.link-line-draft {
  fill: none;
  stroke: #165dff;
  stroke-width: 2.4;
  stroke-dasharray: 4 2;
  pointer-events: none;
}

.link-del-btn {
  cursor: pointer;
  pointer-events: all;
}
.link-del-btn .del-circle {
  transition: r 0.12s ease, fill 0.12s ease;
}
.link-del-btn:hover .del-circle {
  r: 13px;
  fill: #cf1322;
}

/* 空态卡片 */
.canvas-empty-state {
  position: absolute;
  left: 80px;
  top: 80px;
  pointer-events: all;
}
.empty-guide-card {
  padding: 26px 36px;
  background: rgba(255, 255, 255, .95);
  backdrop-filter: blur(8px);
  border: 1.5px dashed #4e8c6d;
  border-radius: 12px;
  text-align: center;
  box-shadow: 0 4px 16px rgba(0, 0, 0, .05);
}
.guide-icon {
  width: 40px; height: 40px; margin: 0 auto 10px; border-radius: 50%;
  background: #e7f0ea; color: #2c6a51; font-size: 22px;
  display: flex; align-items: center; justify-content: center;
}
.guide-title { font-size: 13.5px; font-weight: 700; color: #1c4a3a; margin-bottom: 4px; }
.guide-desc { font-size: 11.5px; color: var(--text-muted); }

/* 拓扑节点卡片（紧凑尺寸，180 x 80） */
.topo-node {
  position: absolute;
  top: 0;
  left: 0;
  width: 180px;
  height: 80px;
  padding: 6px 8px;
  background: #ffffff;
  border: 1px solid #d9e2ec;
  border-left-width: 4px;
  border-radius: 7px;
  box-shadow: 0 3px 10px rgba(15, 23, 42, .08);
  pointer-events: all;
  cursor: move;
  user-select: none;
  transition: box-shadow .15s ease, border-color .15s ease;
  box-sizing: border-box;
}
.topo-node:hover {
  box-shadow: 0 5px 16px rgba(15, 23, 42, .14);
  border-color: #165dff;
}
.topo-node.is-selected {
  border-color: #165dff;
  box-shadow: 0 0 0 3px rgba(22, 93, 255, .25);
  z-index: 10;
}
.topo-node.is-parallel {
  border-style: dashed;
}

.topo-node.cut { border-left-color: #d97706; }
.topo-node.sew { border-left-color: #059669; }
.topo-node.iron { border-left-color: #ea580c; }
.topo-node.pack { border-left-color: #2563eb; }

/* 4方位锚点 */
.port-anchor {
  position: absolute;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #ffffff;
  border: 2px solid #165dff;
  cursor: crosshair;
  z-index: 20;
  transition: transform .12s ease, background-color .12s ease;
}
.port-anchor:hover {
  transform: scale(1.4);
  background: #165dff;
}
.port-in-l { left: -6px; top: 50%; transform: translateY(-50%); }
.port-out-r { right: -6px; top: 50%; transform: translateY(-50%); }
.port-out-b { bottom: -6px; left: 50%; transform: translateX(-50%); }
.port-in-t { top: -6px; left: 50%; transform: translateX(-50%); }

.port-in-l.can-drop, .port-in-t.can-drop {
  border-color: #00b42a;
  box-shadow: 0 0 0 4px rgba(0, 180, 42, .3);
  animation: pulse-anchor .8s infinite alternate;
}

@keyframes pulse-anchor {
  from { transform: scale(1); }
  to { transform: scale(1.4); }
}

.node-head { display: flex; align-items: center; gap: 4px; margin-bottom: 2px; }
.node-seq {
  font-family: var(--font-mono, monospace);
  font-size: 9px;
  font-weight: 700;
  background: #165dff;
  color: #fff;
  padding: 1px 4px;
  border-radius: 3px;
}
.cat-pill { font-size: 8.5px; font-weight: 700; padding: 1px 3px; border-radius: 3px; }
.cat-pill.cut { background: #fef3c7; color: #92400e; }
.cat-pill.sew { background: #d1fae5; color: #065f46; }
.cat-pill.iron { background: #ffedd5; color: #9a3412; }
.cat-pill.pack { background: #dbeafe; color: #1e40af; }

.qc-pill {
  margin-left: auto;
  font-size: 8px;
  font-weight: 700;
  padding: 1px 3px;
  border-radius: 3px;
  cursor: pointer;
}
.qc-pill.qc-on { background: #fee2e2; color: #dc2626; }
.qc-pill.qc-off { background: #f1f5f9; color: #94a3b8; }

.para-pill {
  font-size: 8px;
  font-weight: 700;
  background: #e0ebff;
  color: #165dff;
  padding: 1px 3px;
  border-radius: 3px;
}

.node-title {
  font-size: 11px;
  font-weight: 600;
  color: #1e293b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.25;
}
.node-code { font-size: 8.5px; color: #64748b; margin-top: 1px; }

.node-kpis {
  display: flex;
  justify-content: space-between;
  margin-top: 4px;
  font-family: var(--font-mono, monospace);
  font-size: 9px;
  color: #64748b;
}
.node-kpis b { color: #059669; }

.node-actions {
  position: absolute;
  top: 3px;
  right: 3px;
  display: none;
}
.topo-node:hover .node-actions { display: block; }
.node-del {
  width: 15px;
  height: 15px;
  border-radius: 3px;
  background: #fee2e2;
  color: #dc2626;
  font-size: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.node-del:hover { background: #ef4444; color: #fff; }

/* 右侧栏 */
.pane-right {
  width: 300px;
  border-left: 1px solid var(--border-subtle);
  background: var(--bg-subtle);
  padding: 10px;
  overflow-y: auto;
  transition: width .2s ease, padding .2s ease;
}
.pane-right.is-collapsed {
  width: 38px;
  padding: 8px 4px;
  overflow: hidden;
  cursor: pointer;
}

/* 左侧字典库分类折叠 */
.dict-cat-h.clickable {
  cursor: pointer;
  user-select: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.dict-cat-h-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.cat-arrow {
  font-size: 11px;
  color: var(--color-text-3);
  transition: transform .2s ease;
}

/* 顶部工序只读主数据卡片 */
.step-summary-card {
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-left: 3px solid #165dff;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
}
.step-summary-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}
.step-summary-code {
  font-size: 11px;
  color: #86909c;
}
.step-summary-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1, #1d2129);
  line-height: 1.4;
}

/* 右侧三大核心板块（卡片式平铺手风琴，同屏全显无翻页遮挡） */
.prop-sections {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.prop-sec {
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.02);
}
.sec-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 8px;
  background: var(--color-fill-2, rgba(0, 0, 0, 0.02));
  border-bottom: 1px solid var(--color-border-2, #f2f3f5);
  cursor: pointer;
  user-select: none;
}
.sec-head-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.sec-arrow {
  font-size: 10px;
  color: #86909c;
}
.sec-title {
  font-size: 11.5px;
  font-weight: 600;
  color: #1d2129;
}
.sec-body {
  padding: 8px;
}

/* 计薪方式行 */
.wage-mode-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--color-fill-2, rgba(0, 0, 0, 0.02));
  padding: 4px 6px;
  border-radius: 4px;
}
.wage-mode-lbl {
  font-size: 11px;
  font-weight: 600;
  color: #475569;
}
.unit-tail {
  font-size: 10px;
  color: #86909c;
  margin-left: 2px;
}

/* 工时工价对比行 */
.param-row-box {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  background: var(--color-fill-2, rgba(0, 0, 0, 0.02));
  padding: 8px;
  border-radius: 6px;
  border: 1px solid var(--color-border-2, #f2f3f5);
}
.param-item label {
  display: block;
  font-size: 10.5px;
  font-weight: 600;
  color: #475569;
  margin-bottom: 4px;
}
.benchmark-val {
  font-size: 12px;
  font-weight: 600;
  color: #86909c;
  line-height: 28px;
  padding: 0 8px;
  background: var(--color-fill-3, rgba(0, 0, 0, 0.04));
  border-radius: 4px;
  font-family: var(--font-family-mono, monospace);
}

/* 工序投料样式 */
.mat-head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.mat-sub-title {
  font-size: 11px;
  font-weight: 600;
  color: #475569;
}
.mat-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.mat-card {
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 6px;
  padding: 8px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
}
.mat-card-h {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.mat-name {
  font-size: 12px;
  font-weight: 600;
  color: #1d2129;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mat-card-code {
  font-size: 10.5px;
  color: #86909c;
  margin-bottom: 6px;
}
.mat-card-badge-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}
.mat-unit-lbl {
  font-size: 11px;
  color: var(--color-text-3, #86909c);
}
.mat-empty {
  text-align: center;
  padding: 24px 8px;
  background: var(--color-fill-2, rgba(0, 0, 0, 0.02));
  border: 1px dashed var(--color-border-3, #c9cdd4);
  border-radius: 6px;
  margin-top: 4px;
}
.mat-empty-icon {
  font-size: 24px;
  margin-bottom: 4px;
}
.mat-empty-txt {
  font-size: 12px;
  font-weight: 600;
  color: #4e5969;
  margin-bottom: 2px;
}
.mat-empty-sub {
  font-size: 10.5px;
  color: #86909c;
  display: block;
  line-height: 1.4;
}

/* 底部操作区 */
.prop-foot {
  margin-top: 14px;
  padding-top: 10px;
  border-top: 1px solid var(--color-border-2, #f2f3f5);
}
.prop .field { margin-bottom: 10px; }
.prop .field label { display: block; font-size: 10.5px; font-weight: 600; color: #475569; margin-bottom: 3px; }
.prop .field.two { display: flex; gap: 6px; }
.prop .field.two > div { flex: 1; }
.tog-txt { margin-left: 6px; font-size: 10.5px; color: var(--text-muted); }
.para-ctrl-box { margin-top: 2px; }
.para-active-info { display: flex; align-items: center; justify-content: space-between; }
.para-none-info { display: flex; align-items: center; justify-content: space-between; }

.link-tag-list { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 2px; }
.link-tag-empty { font-size: 10.5px; color: #94a3b8; }

/* 质检项多选与工艺规范样式 */
.qc-bind-field {
  background: var(--color-fill-2, rgba(0, 0, 0, 0.02));
  border: 1px dashed var(--color-border-3);
  border-radius: 6px;
  padding: 8px 10px;
  margin-top: 6px;
  margin-bottom: 10px;
}
.qc-bind-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}
.qc-bind-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-text-2);
}
.qc-tag-checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.qc-tag-checkbox {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 8px;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s ease;
  user-select: none;
}
.qc-tag-checkbox:hover {
  border-color: rgb(var(--primary-6));
}
.qc-tag-checkbox.active {
  background: rgba(var(--primary-6), 0.08);
  border-color: rgb(var(--primary-6));
}
.qc-tag-check {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 12px;
  height: 12px;
  border-radius: 2px;
  border: 1px solid var(--color-border-3);
  font-size: 9px;
  color: #ffffff;
  background: var(--color-bg-2, #ffffff);
}
.qc-tag-checkbox.active .qc-tag-check {
  background: rgb(var(--primary-6));
  border-color: rgb(var(--primary-6));
}
.qc-tag-title {
  font-size: 11px;
  font-weight: 500;
  color: var(--color-text-1);
}
.qc-tag-grade {
  font-size: 9px;
  padding: 0 3px;
  border-radius: 2px;
}
.qc-tag-grade.critical {
  background: #ffece8;
  color: #f53f3f;
}
.qc-tag-grade.major {
  background: #fff7e8;
  color: #ff7d00;
}
.qc-tag-grade.minor {
  background: #e8f7ff;
  color: #165dff;
}
.qc-bind-empty {
  font-size: 11px;
  color: var(--color-text-4);
  padding: 4px 0;
}

.spec-field {
  margin-top: 6px;
}
.spec-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 3px;
}
.sync-spec-btn {
  font-size: 11px;
  padding: 0 4px;
  height: 22px;
}
.spec-hint {
  font-size: 10px;
  color: var(--color-text-4);
  margin-top: 3px;
}
.qc-plan-field { margin-top: 8px; }
.qc-guard-hint {
  font-size: 11.5px;
  line-height: 1.45;
  padding: 6px 10px;
  border-radius: 6px;
  margin-top: 8px;
}
.qc-guard-hint.info {
  background: #f2f3f5;
  color: #4e5969;
  border: 1px solid #e5e6eb;
}
.qc-guard-hint.warn {
  background: #fff7e8;
  color: #d46b08;
  border: 1px solid #ffd591;
}
.qc-guard-hint.success {
  background: #e8f7ed;
  color: #00b42a;
  border: 1px solid #aff0b5;
}
.pv-meta {
  display: flex; flex-wrap: wrap; gap: 10px 18px; padding: 10px 12px; margin-bottom: 10px;
  background: var(--color-fill-1, #f7f8fa); border-radius: 6px; font-size: 12px; color: var(--color-text-3, #86909c);
}
.pv-meta b { color: var(--color-text-1, #1d2129); margin-left: 4px; }
.pv-remark { font-size: 12px; color: var(--color-text-2, #4e5969); margin-bottom: 10px; line-height: 1.6; }

/* 工序投料树形选择器样式 */
.mat-tree-picker {
  width: 340px;
  max-height: 360px;
  overflow: auto;
  padding: 4px;
}
.mat-picker-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 2px 6px 8px;
  border-bottom: 1px solid var(--color-border-2, #e5e6eb);
  margin-bottom: 6px;
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-1, #1d2129);
}
.mat-tree-node {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
}
.mat-tree-node.is-assigned {
  opacity: 0.45;
  cursor: not-allowed;
}
.assigned-flag {
  font-size: 11px;
  color: #00b42a;
  background: #e8f7ed;
  padding: 0 5px;
  border-radius: 4px;
}
</style>
