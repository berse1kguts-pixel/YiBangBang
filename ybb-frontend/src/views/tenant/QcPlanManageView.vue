<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="list-title">质检方案</h3>
          <span class="list-count">{{ totalCount }} 项</span>

          <div class="search-composite">
            <a-select
              v-model="searchStage"
              class="composite-select"
              placeholder="检验阶段"
              allow-clear
              :bordered="false"
              style="width: 130px; flex: 0 0 130px;"
              @change="handleFilterChange"
            >
              <a-option v-for="opt in stageSelectOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</a-option>
            </a-select>
            <div class="composite-divider"></div>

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

            <icon-search class="search-ico" />
            <input
              v-model="searchKeyword"
              class="composite-input"
              placeholder="搜索方案编码、方案名称..."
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
          <button type="button" class="btn-action-blend btn-create" @click="openCreateDrawer">
            <icon-plus class="action-ico" />
            <span>新建方案</span>
          </button>
        </div>
      </div>
    </template>

    <div class="qc-plan-page">
      <div class="table-wrap">
        <a-table
          :data="planList"
          :loading="loading"
          :pagination="false"
          row-key="id"
          size="small"
          :bordered="false"
          :scroll="{ x: 1480, y: '100%' }"
          class="data-table"
        >
          <template #columns>
            <a-table-column title="方案编码" data-index="planCode" :width="150">
              <template #cell="{ record }">
                <span class="code-mono">{{ record.planCode }}</span>
              </template>
            </a-table-column>

            <a-table-column title="方案名称" data-index="planName" :min-width="260">
              <template #cell="{ record }">
                <span class="font-medium text-main">{{ record.planName }}</span>
                <div v-if="record.remark" class="cell-sub" :title="record.remark">{{ record.remark }}</div>
              </template>
            </a-table-column>

            <a-table-column title="检验阶段" :width="110" align="center">
              <template #cell="{ record }">
                <span class="stage-dot-cell">
                  <span class="stage-dot" :style="{ backgroundColor: stageDotColor(record.inspectStage) }"></span>
                  <span class="stage-label">{{ stageLabel(record.inspectStage) }}</span>
                </span>
              </template>
            </a-table-column>

            <a-table-column title="检验类型" :width="110" align="center">
              <template #cell="{ record }">
                <span class="plain-cell-text">{{ inspectTypeLabel(record.inspectType) }}</span>
              </template>
            </a-table-column>

            <a-table-column title="抽检方式" :width="140" align="center">
              <template #cell="{ record }">
                <span class="mono">{{ sampleLabel(record) }}</span>
              </template>
            </a-table-column>

            <a-table-column title="质检项" :width="90" align="center">
              <template #cell="{ record }">
                <span class="cat-count">{{ itemCountOf(record.id) }}</span>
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

            <a-table-column title="修改时间" data-index="updatedTime" :width="150" align="center">
              <template #cell="{ record }">
                <span class="mono text-muted">{{ formatTime(record.updatedTime) }}</span>
              </template>
            </a-table-column>

            <a-table-column title="操作" :width="180" align="center" fixed="right">
              <template #cell="{ record }">
                <div class="table-actions">
                  <a-button type="text" size="small" class="table-act-btn" @click="openViewDrawer(record)">
                    <template #icon><icon-eye /></template>明细
                  </a-button>
                  <a-button type="text" size="small" class="table-act-btn" @click="openEditDrawer(record)">
                    <template #icon><icon-edit /></template>编辑
                  </a-button>
                  <a-popconfirm
                    content="确认删除该质检方案吗？已被质检台账引用的方案请谨慎操作！"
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

    <!-- 方案编辑 / 明细弹窗 -->
    <a-modal
      v-model:visible="drawerVisible"
      :title="drawerTitle"
      :width="1180"
      :footer="false"
      unmount-on-close
      class="qc-plan-modal"
      :body-style="{ padding: 0 }"
      :mask-closable="false"
    >
      <div class="modal-shell">
        <!-- 方案概览：弹窗第一视觉落点 -->
        <div class="plan-hero">
          <div class="hero-main">
            <div class="hero-title-row">
              <span class="hero-title">{{ formData.planName || '未命名质检方案' }}</span>
              <span class="soft-pill" :class="formData.status === 1 ? 'sp-green' : 'sp-gray'">
                {{ formData.status === 1 ? '正常启用' : '已停用' }}
              </span>
            </div>
            <div class="mono hero-code">{{ formData.planCode }}</div>
          </div>
          <div class="hero-metrics">
            <div class="hero-metric">
              <span class="hm-label">质检项</span>
              <span class="hm-value">{{ formData.items.length }}<small> 项</small></span>
            </div>
            <div class="hero-metric">
              <span class="hm-label">检验阶段</span>
              <span class="hm-value hm-text">{{ stageLabel(formData.inspectStage) }}</span>
            </div>
            <div class="hero-metric">
              <span class="hm-label">检验时机</span>
              <span class="hm-value hm-text">{{ inspectTypeLabel(formData.inspectType) }}</span>
            </div>
            <div class="hero-metric">
              <span class="hm-label">抽样强度</span>
              <span class="hm-value hm-text">{{ sampleLabel(formData) }}</span>
            </div>
          </div>
        </div>

        <div class="drawer-body drawer-body-split">
        <!-- 1. 只读查看明细：左侧方案信息侧栏 + 右侧明细主区 -->
        <template v-if="drawerMode === 'view'">
          <aside class="detail-side">
            <div class="side-section-label">方案信息</div>

            <div class="side-block side-block-first">
              <div class="side-kv"><span class="side-k">方案编码</span><span class="mono side-v">{{ formData.planCode }}</span></div>
              <div class="side-kv"><span class="side-k">方案类型</span><span class="side-v">{{ planTypeLabel(formData.planType) }}</span></div>
              <div class="side-kv"><span class="side-k">适用对象</span><span class="side-v">{{ formData.targetName || '全部工序' }}</span></div>
            </div>

            <div class="side-block">
              <div class="side-block-title">适用范围与说明</div>
              <div class="side-remark">{{ formData.remark || '未填写特殊注意事项，全厂同工段工序按统一标准执行。' }}</div>
            </div>
          </aside>

          <section class="detail-main">
            <div class="detail-main-head">
              <span class="head-bar-title">质检项目标准明细</span>
              <span class="items-count-pill">{{ formData.items.length }} 项</span>
              <span class="sec-subtitle">所属工段工序挂载本方案时将以此检验标准为准</span>
            </div>
            <div class="detail-main-body">
              <a-table
                :data="formData.items"
                :pagination="false"
                row-key="qcItemId"
                size="small"
                :bordered="false"
                :scroll="{ x: 860, y: 320 }"
              >
                <template #columns>
                  <a-table-column title="顺序" :width="45" align="center">
                    <template #cell="{ rowIndex }">
                      <span class="mono">{{ rowIndex + 1 }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="所属工段" :width="85" align="center">
                    <template #cell="{ record }">
                      <span class="soft-pill dt-tag">{{ categoryName(getRecordCategory(record)) }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="项目编码" data-index="itemCode" :width="125">
                    <template #cell="{ record }"><span class="mono code-pill" style="white-space: nowrap;">{{ record.itemCode }}</span></template>
                  </a-table-column>
                  <a-table-column title="质检项目" data-index="itemName" :min-width="150">
                    <template #cell="{ record }">
                      <span class="bold">{{ record.itemName }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="缺陷等级" :width="78" align="center">
                    <template #cell="{ record }">
                      <span class="soft-pill dt-tag" :class="dtGradeClass(record.grade)">{{ gradeName(record.grade) }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="检验方式" :width="78" align="center">
                    <template #cell="{ record }">{{ methodName(record.inspectMethod) }}</template>
                  </a-table-column>
                  <a-table-column title="判定标准 / 公差要求" data-index="standardDesc" :min-width="200">
                    <template #cell="{ record }">
                      <span :title="record.standardDesc">{{ record.standardDesc || '符合工艺规范' }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="允许不良(Ac)" :width="95" align="center">
                    <template #cell="{ record }">
                      <span class="soft-pill dt-tag" :class="record.allowDefectQty === 0 ? 'dt-zero' : 'dt-allow'">
                        {{ record.allowDefectQty === 0 ? '0 (零容忍)' : `允许 ${record.allowDefectQty} 件` }}
                      </span>
                    </template>
                  </a-table-column>
                </template>
              </a-table>
              <div v-if="!formData.items.length" class="items-empty">该方案尚未配置质检项。</div>
            </div>
          </section>
        </template>

        <!-- 2. 编辑 / 新建模式：左侧基本配置表单 + 右侧质检项明细主区 -->
        <template v-else>
          <aside class="detail-side">
            <div class="side-block-title">基本配置</div>
            <a-form :model="formData" layout="vertical" class="side-form">
              <a-form-item label="方案编码" tooltip="系统按发号服务颁发，新建时可刷新重置">
                <a-input v-model="formData.planCode" class="mono" size="small" :disabled="drawerMode !== 'create'" placeholder="自动生成">
                  <template v-if="drawerMode === 'create'" #suffix>
                    <a-button size="mini" type="text" @click="refreshPlanCode">
                      <template #icon><icon-refresh /></template>
                    </a-button>
                  </template>
                </a-input>
              </a-form-item>
              <a-form-item label="方案名称" required tooltip="如「圆领T恤缝制工段综合质检方案」">
                <a-input v-model="formData.planName" size="small" placeholder="如 缝制工段综合质检方案" />
              </a-form-item>
              <a-form-item label="适用工段" required tooltip="指定单工段，工艺路线同工段工序可直接引用">
                <a-select v-model="formData.inspectStage" size="small" placeholder="选择工段">
                  <a-option v-for="opt in stageSelectOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</a-option>
                </a-select>
              </a-form-item>
              <a-form-item label="检验时机" required tooltip="首件检验 / 过程巡检 / 末件复核 / 进料检验">
                <a-select v-model="formData.inspectType" size="small">
                  <a-option v-for="opt in inspectTypeLegacyOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</a-option>
                </a-select>
              </a-form-item>
              <a-form-item label="抽检强度与标准">
                <a-input-group style="width: 100%;">
                  <a-select v-model="formData.sampleType" size="small" style="width: 48%;">
                    <a-option value="FULL">{{ enumLabel('sampleType', 'FULL') }}</a-option>
                    <a-option value="PERCENT">{{ enumLabel('sampleType', 'PERCENT') }}</a-option>
                    <a-option value="FIXED_QTY">{{ enumLabel('sampleType', 'FIXED_QTY') }}</a-option>
                    <a-option value="AQL">{{ enumLabel('sampleType', 'AQL') }}</a-option>
                  </a-select>
                  <a-input-number
                    v-if="formData.sampleType === 'PERCENT'"
                    v-model="formData.sampleRate"
                    :min="0" :max="100" :precision="1"
                    size="small"
                    style="width: 52%;"
                  >
                    <template #suffix>%</template>
                  </a-input-number>
                  <a-input-number
                    v-else-if="formData.sampleType === 'FIXED_QTY'"
                    v-model="formData.fixedSampleQty"
                    :min="1"
                    size="small"
                    style="width: 52%;"
                  >
                    <template #suffix>件</template>
                  </a-input-number>
                  <a-select
                    v-else-if="formData.sampleType === 'AQL'"
                    v-model="formData.aqlStandard"
                    size="small"
                    style="width: 52%;"
                  >
                    <a-option value="AQL_1_5">AQL 1.5</a-option>
                    <a-option value="AQL_2_5">AQL 2.5</a-option>
                    <a-option value="AQL_4_0">AQL 4.0</a-option>
                  </a-select>
                  <a-input v-else size="small" value="100% 检验" disabled style="width: 52%;" />
                </a-input-group>
              </a-form-item>
              <a-form-item label="方案状态">
                <a-switch
                  v-model="formData.status"
                  :checked-value="1"
                  :unchecked-value="0"
                  checked-color="#00b42a"
                  size="small"
                >
                  <template #checked>已启用</template>
                  <template #unchecked>已停用</template>
                </a-switch>
              </a-form-item>
              <a-form-item label="方案说明 / 适用范围">
                <a-input
                  v-model="formData.remark"
                  size="small"
                  placeholder="选填：如特殊面料要求、机台公差注意事项等"
                />
              </a-form-item>
            </a-form>
          </aside>

          <section class="detail-main">

            <div class="detail-main-head">
              <div class="head-left">
                <span class="card-title">质检项明细配置</span>
                <span class="items-count-pill">{{ formData.items.length }} 项</span>
                <span class="items-subtip">支持直接在表格内微调判定标准与允许不良数</span>
              </div>
              <div class="head-actions">
                <a-dropdown @select="handleBatchAllow">
                  <a-button size="mini" type="outline">
                    <template #icon><icon-settings /></template>一键容忍度
                  </a-button>
                  <template #content>
                    <a-doption :value="0">0 容忍（一票否决）</a-doption>
                    <a-doption :value="1">允许 1 件不良</a-doption>
                    <a-doption :value="2">允许 2 件不良</a-doption>
                    <a-doption :value="3">允许 3 件不良</a-doption>
                  </template>
                </a-dropdown>
                <a-button size="mini" type="primary" @click="openDictModal">
                  <template #icon><icon-plus /></template>从质检库选择项目
                </a-button>
              </div>
            </div>

            <div class="detail-main-body">
              <a-table
                :data="formData.items"
                :pagination="false"
                row-key="qcItemId"
                size="small"
                :bordered="false"
                :scroll="{ x: 910, y: 320 }"
                class="modern-qc-table"
              >
                <template #columns>
                  <a-table-column title="#" :width="45" align="center">
                    <template #cell="{ rowIndex }">
                      <span class="mono row-idx">{{ rowIndex + 1 }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="所属工段" :width="75" align="center">
                    <template #cell="{ record }">
                      <span class="soft-pill dt-tag">{{ categoryName(getRecordCategory(record)) }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="项目编码" data-index="itemCode" :width="120">
                    <template #cell="{ record }"><span class="mono code-pill">{{ record.itemCode }}</span></template>
                  </a-table-column>
                  <a-table-column title="质检项目" data-index="itemName" :width="140">
                    <template #cell="{ record }">
                      <span class="item-name-text">{{ record.itemName }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="缺陷等级" :width="75" align="center">
                    <template #cell="{ record }">
                      <span class="soft-pill dt-tag" :class="dtGradeClass(record.grade)">{{ gradeName(record.grade) }}</span>
                    </template>
                  </a-table-column>
                  <a-table-column title="检验方式" :width="70" align="center">
                    <template #cell="{ record }">{{ methodName(record.inspectMethod) }}</template>
                  </a-table-column>
                  <a-table-column title="判定标准 / 公差要求" data-index="standardDesc" :min-width="210">
                    <template #cell="{ record }">
                      <a-input
                        v-model="record.standardDesc"
                        size="mini"
                        class="table-cell-input"
                        placeholder="点击输入公差要求"
                      />
                    </template>
                  </a-table-column>
                  <a-table-column title="允许不良(Ac)" :width="95" align="center">
                    <template #cell="{ record }">
                      <a-input-number
                        v-model="record.allowDefectQty"
                        :min="0"
                        size="mini"
                        class="table-ac-input"
                      />
                    </template>
                  </a-table-column>
                  <a-table-column title="操作" :width="60" align="center">
                    <template #cell="{ rowIndex }">
                      <a-button type="text" status="danger" size="mini" class="btn-cell-del" @click="formData.items.splice(rowIndex, 1)">
                        <template #icon><icon-delete /></template>
                      </a-button>
                    </template>
                  </a-table-column>
                </template>
              </a-table>
              <div v-if="!formData.items.length" class="items-empty">尚未添加检验项目，点击右上角「从质检库选择项目」添加。</div>
            </div>
          </section>
        </template>
        </div>
      </div>

      <!-- 弹窗底部操作栏：查看模式提供关闭与直通编辑，编辑模式提供取消与保存 -->
      <div class="drawer-foot">
        <template v-if="drawerMode === 'view'">
          <div class="foot-tip">当前为只读查看模式 · 共包含 {{ formData.items.length }} 项检验标准</div>
          <div class="foot-actions">
            <a-button @click="drawerVisible = false">关闭</a-button>
            <a-button type="primary" @click="drawerMode = 'edit'">
              <template #icon><icon-edit /></template>编辑此方案
            </a-button>
          </div>
        </template>
        <template v-else>
          <div class="foot-tip">编辑模式 · 保存后工艺路线将同步应用最新配置</div>
          <div class="foot-actions">
            <a-button @click="drawerVisible = false">取消</a-button>
            <a-button type="primary" :loading="submitLoading" @click="handleSubmit">保存方案</a-button>
          </div>
        </template>
      </div>
    </a-modal>

    <!-- 企业级三栏穿梭选择检验项目弹窗（高仿用户设计标准） -->
    <a-modal
      v-model:visible="dictModalVisible"
      title="选择检验项目"
      :width="1060"
      :footer="false"
      unmount-on-close
      class="picker-modal-dialog"
    >
      <div class="picker-container">
        <!-- 左栏：项目类型 / 工段树 -->
        <div class="picker-left">
          <div class="picker-column-title">项目类型</div>
          <div class="picker-type-list">
            <div
              v-for="t in PICKER_TYPES"
              :key="t.key"
              class="picker-type-item"
              :class="{ active: pickerActiveType === t.key }"
              @click="pickerActiveType = t.key; pickerPage = 1"
            >
              <span class="picker-type-name">{{ t.label }}</span>
              <span class="picker-type-count">{{ countOfPickerType(t.key) }}</span>
            </div>
          </div>
        </div>

        <!-- 中栏：待选质检项目表格 -->
        <div class="picker-mid">
          <div class="picker-search-bar">
            <a-input
              v-model="pickerSearchKeyword"
              placeholder="项目编码 / 名称"
              allow-clear
              size="small"
              class="picker-input"
              @keyup.enter="pickerPage = 1"
            >
              <template #prefix><icon-search /></template>
            </a-input>
            <a-button type="primary" size="small" @click="pickerPage = 1">查询</a-button>
            <a-button size="small" @click="handlePickerReset">重置</a-button>
          </div>

          <div class="picker-table-wrap">
            <a-table
              :data="paginatedPickerCandidates"
              :loading="dictLoading"
              :pagination="false"
              row-key="id"
              size="small"
              :bordered="false"
              :scroll="{ y: 350, x: 560 }"
              :row-selection="{
                type: 'checkbox',
                selectedKeys: pickerSelectedIds,
                showCheckedAll: true
              }"
              @select="onPickerRowSelect"
              @select-all="onPickerSelectAll"
            >
              <template #columns>
                <a-table-column title="项目编码" data-index="itemCode" :width="130">
                  <template #cell="{ record }"><span class="mono">{{ record.itemCode }}</span></template>
                </a-table-column>
                <a-table-column title="项目名称" data-index="itemName" :min-width="140">
                  <template #cell="{ record }"><span class="font-medium text-main">{{ record.itemName }}</span></template>
                </a-table-column>
                <a-table-column title="类型" :width="85" align="center">
                  <template #cell="{ record }">
                    <span class="soft-pill" :class="catPillClass(record.category)">{{ categoryName(record.category) }}</span>
                  </template>
                </a-table-column>
                <a-table-column title="标准值 / 值域" data-index="standardDesc" :min-width="150">
                  <template #cell="{ record }">
                    <span class="cell-ellipsis" :title="record.standardDesc">{{ record.standardDesc || '符合工艺规范' }}</span>
                  </template>
                </a-table-column>
                <a-table-column title="检测手法" :width="95" align="center">
                  <template #cell="{ record }">
                    <span>{{ methodName(record.inspectMethod) }}</span>
                  </template>
                </a-table-column>
              </template>
            </a-table>
          </div>

          <div class="picker-pagination-bar">
            <span class="picker-page-total">共 {{ filteredPickerCandidates.length }} 条</span>
            <a-pagination
              :total="filteredPickerCandidates.length"
              :current="pickerPage"
              :page-size="pickerPageSize"
              size="mini"
              show-page-size
              :page-size-options="[10, 20, 50]"
              @change="(p) => pickerPage = p"
              @page-size-change="(s) => { pickerPageSize = s; pickerPage = 1 }"
            />
          </div>
        </div>

        <!-- 右栏：已选检验项目列表 -->
        <div class="picker-right">
          <div class="picker-right-head">
            <span class="picker-right-title">已选检验项目</span>
            <span class="picker-selected-badge">{{ pickerSelectedItems.length }}</span>
          </div>
          <div class="picker-right-search">
            <a-input
              v-model="pickerSelectedSearch"
              placeholder="按编码 / 名称搜索"
              size="mini"
              allow-clear
            >
              <template #prefix><icon-search /></template>
            </a-input>
          </div>
          <div class="picker-selected-list">
            <div
              v-for="item in filteredSelectedItems"
              :key="item.id"
              class="picker-selected-card"
            >
              <div class="selected-card-top">
                <span class="selected-card-name" :title="item.itemName">{{ item.itemName }}</span>
                <button type="button" class="btn-card-remove" @click="removeSelectedItem(item.id)">移除</button>
              </div>
              <div class="selected-card-sub mono">{{ item.itemCode }}</div>
              <div class="selected-card-desc" :title="item.standardDesc">{{ item.standardDesc || '外观OK / 默认符合规范' }}</div>
            </div>
            <div v-if="!filteredSelectedItems.length" class="selected-empty-hint">
              {{ pickerSelectedItems.length ? '无匹配已选项' : '暂未勾选任何检验项目' }}
            </div>
          </div>
        </div>
      </div>

      <!-- 底部操作按钮栏 -->
      <div class="picker-footer">
        <a-button @click="dictModalVisible = false">取消</a-button>
        <a-button
          type="primary"
          :disabled="!pickerSelectedItems.length"
          @click="confirmPickerSelection"
        >
          确定 ({{ pickerSelectedItems.length }})
        </a-button>
      </div>
    </a-modal>

    <template #footer>
      <a-pagination
        :total="totalCount"
        :current="pagination.pageNo"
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
import { ref, reactive, computed, onMounted } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  IconPlus,
  IconRefresh,
  IconSearch,
  IconEye,
  IconEdit,
  IconDelete,
  IconSettings
} from '@arco-design/web-vue/es/icon'
import {
  fetchQcPlans,
  fetchQcPlanDetail,
  createQcPlan,
  updateQcPlan,
  toggleQcPlanStatus,
  deleteQcPlan,
  fetchQcItems,
  fetchNextCode
} from '@/api/qc'
import { fetchProcessCategories } from '@/api/bom'
import {
  stageLabel as enumStageLabel, enumLabel, enumOptions,
  sampleLabel as enumSampleLabel, normalizeMethod
} from '@/utils/enums'

const planList = ref([])
const loading = ref(false)
const totalCount = ref(0)
const itemCountMap = reactive({})

const pagination = reactive({ pageNo: 1, pageSize: 15 })

const searchPlanType = ref(undefined)
const searchStage = ref(undefined)
const searchStatus = ref(undefined)
const searchKeyword = ref('')

const drawerVisible = ref(false)
const drawerMode = ref('create')
const editingId = ref(null)
const submitLoading = ref(false)
const formData = reactive({
  planCode: '',
  planName: '',
  planType: 'PROCESS',
  targetId: null,
  targetName: '',
  inspectStage: 'SEW',
  inspectType: 'PATROL',
  sampleType: 'PERCENT',
  sampleRate: 10,
  fixedSampleQty: 5,
  aqlStandard: 'AQL_2_5',
  status: 1,
  remark: '',
  items: []
})

const dictModalVisible = ref(false)
const dictCandidates = ref([])
const dictSelectedKeys = ref([])
const dictLoading = ref(false)
const dictShowAll = ref(false) // 忽略检验阶段过滤，查看质检库全部质检项

// 检验阶段 = 工艺工段编码（CUT/SEW/PACK/IRON/SAFETY），与工艺路线完全一致
// 工段 → 允许的质检项工段(qc_item.category)。GENERAL(通用)项任何工段都可见。
// 注意：qc_item 用的是 CUTTING/SEWING/PACKING/IRONING/SAFETY 这套编码，需映射
const STAGE_TO_CATEGORIES = {
  CUT: ['CUTTING'],                     // 裁剪
  SEW: ['SEWING'],                      // 缝制
  PACK: ['PACKING'],                    // 包装
  IRON: ['IRONING'],                    // 整烫
  SAFETY: ['SAFETY']                    // 特检
}
function stageName(code) {
  return stageLabel(code) === '-' ? '全部' : stageLabel(code)
}
// 按当前检验阶段过滤质检项候选
const filteredDictCandidates = computed(() => {
  if (dictShowAll.value || !formData.inspectStage) return dictCandidates.value
  const cats = STAGE_TO_CATEGORIES[formData.inspectStage]
  if (!cats) return dictCandidates.value
  return dictCandidates.value.filter(i => cats.includes(i.category) || i.category === 'GENERAL')
})

const drawerTitle = computed(() => {
  if (drawerMode.value === 'view') return '质检方案明细'
  return drawerMode.value === 'create' ? '新建质检方案' : '编辑质检方案'
})

function planTypeLabel(type) {
  return enumLabel('planType', type, '品类通用')
}

// 工艺工段字典：检验阶段的唯一来源（裁剪/缝制/包装/整烫/特检）
const workSections = ref([])
async function loadWorkSections() {
  try {
    const res = await fetchProcessCategories()
    const rows = Array.isArray(res) ? res : (res?.data || res?.records || [])
    workSections.value = (rows || []).filter(c => Number(c.status ?? 1) === 1)
  } catch (_) {
    workSections.value = []
  }
}

function stageLabel(stage) {
  return enumStageLabel(stage, workSections.value)
}

// 下拉选项：固定枚举口径 + 租户自定义工段字典（后者覆盖同名 code 的文案），保留原始 code 不改动存储值
const stageSelectOptions = computed(() => {
  const base = enumOptions('stage')
  const dynamic = workSections.value || []
  return base.map(opt => {
    const hit = dynamic.find(c => c.categoryCode === opt.value)
    return hit?.categoryName ? { ...opt, label: hit.categoryName } : opt
  })
})
// 检验类型下拉保留历史 code（FIRST_ARTICLE），文案取自统一枚举，避免与存量数据不匹配
const inspectTypeLegacyOptions = computed(() => [
  { value: 'FIRST_ARTICLE', label: enumLabel('inspectType', 'FIRST') },
  { value: 'PATROL', label: enumLabel('inspectType', 'PATROL') },
  { value: 'FINAL', label: enumLabel('inspectType', 'FINAL') },
  { value: 'INCOMING', label: enumLabel('inspectType', 'INCOMING') }
])

function stagePillClass(stage) {
  const map = { CUT: 'sp-cut', SEW: 'sp-sew', PACK: 'sp-pack', IRON: 'sp-iron', SAFETY: 'sp-safety' }
  return map[stage] || 'sp-gray'
}

// 检验类型（时机）：口径统一来自 enums.js
function inspectTypeLabel(type) {
  return enumLabel('inspectType', type, '未指定')
}
function typePillClass(type) {
  const map = {
    FIRST_ARTICLE: 'sp-type-first', PATROL: 'sp-type-patrol', FINAL: 'sp-type-final', INCOMING: 'sp-type-incoming'
  }
  return map[type] || 'sp-gray'
}

function sampleLabel(record) {
  return enumSampleLabel(record)
}

function gradeName(grade) {
  return enumLabel('grade', grade)
}

function gradeClassOf(grade) {
  if (grade === 'CRITICAL') return 'grade-critical'
  if (grade === 'MAJOR') return 'grade-major'
  if (grade === 'MINOR') return 'grade-minor'
  return ''
}

function stageDotColor(stage) {
  if (!stage) return '#64748b'
  const c = String(stage).toUpperCase()
  if (c.includes('CUT')) return '#ca8a04'
  if (c.includes('SEW')) return '#16a34a'
  if (c.includes('IRON')) return '#9333ea'
  if (c.includes('PACK')) return '#2563eb'
  if (c.includes('SAFE')) return '#dc2626'
  return '#64748b'
}

// 明细表内弱化配色：仅缺陷等级保留克制的语义色
function dtGradeClass(grade) {
  if (grade === 'CRITICAL') return 'dt-critical'
  if (grade === 'MAJOR') return 'dt-major'
  return 'dt-minor'
}

function methodName(method) {
  return enumLabel('method', method)
}

function categoryName(code) {
  return enumLabel('stage', code)
}

function getRecordCategory(record) {
  if (record.category) return record.category
  const hit = dictCandidates.value.find(d => Number(d.id) === Number(record.qcItemId) || d.itemCode === record.itemCode)
  if (hit?.category) return hit.category
  const code = String(record.itemCode || '')
  if (code.startsWith('CUT')) return 'CUTTING'
  if (code.startsWith('SEW')) return 'SEWING'
  if (code.startsWith('IRON')) return 'IRONING'
  if (code.startsWith('PACK')) return 'PACKING'
  if (code.startsWith('SAFE')) return 'SAFETY'
  return '-'
}

async function loadAllDictItems() {
  try {
    const res = await fetchQcItems({ page: 1, size: 500 })
    dictCandidates.value = res?.records || res?.list || (Array.isArray(res) ? res : [])
  } catch (_) {}
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').substring(0, 16)
}

function itemCountOf(id) {
  return itemCountMap[id] || 0
}

async function fetchList() {
  loading.value = true
  try {
    const params = {
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
      keyword: searchKeyword.value?.trim() || undefined,
      planType: searchPlanType.value || undefined,
      inspectStage: searchStage.value || undefined,
      status: searchStatus.value !== undefined ? searchStatus.value : undefined
    }
    const res = await fetchQcPlans(params)
    planList.value = res?.records || []
    totalCount.value = res?.total || 0
    await loadItemCounts()
  } catch (err) {
    Message.error('加载质检方案失败: ' + (err.message || '网络异常'))
  } finally {
    loading.value = false
  }
}

async function loadItemCounts() {
  await Promise.all(planList.value.map(async (plan) => {
    try {
      const detail = await fetchQcPlanDetail(plan.id)
      itemCountMap[plan.id] = detail?.items?.length || 0
    } catch (_) {
      itemCountMap[plan.id] = 0
    }
  }))
}

function handleFilterChange() {
  pagination.pageNo = 1
  fetchList()
}

function handleSearch() {
  pagination.pageNo = 1
  fetchList()
}

function handleReset() {
  searchStage.value = undefined
  searchStatus.value = undefined
  searchKeyword.value = ''
  pagination.pageNo = 1
  fetchList()
}

function onPageChange(page) {
  pagination.pageNo = page
  fetchList()
}

function onPageSizeChange(size) {
  pagination.pageSize = size
  pagination.pageNo = 1
  fetchList()
}

async function handleToggleStatus(record, val) {
  const status = val ? 1 : 0
  try {
    await toggleQcPlanStatus(record.id, status)
    record.status = status
    Message.success(status === 1 ? '已启用该质检方案' : '已停用该质检方案')
  } catch (err) {
    Message.error('状态修改失败: ' + (err.message || '网络异常'))
  }
}

async function handleDelete(id) {
  try {
    await deleteQcPlan(id)
    Message.success('质检方案删除成功')
    fetchList()
  } catch (err) {
    Message.error('删除失败: ' + (err.message || '网络异常'))
  }
}

function resetForm() {
  Object.assign(formData, {
    planCode: '',
    planName: '',
    planType: 'CATEGORY',
    targetId: null,
    targetName: '',
    inspectStage: 'SEW',
    sampleType: 'PERCENT',
    sampleRate: 10,
    fixedSampleQty: 5,
    aqlStandard: 'AQL_2_5',
    status: 1,
    remark: '',
    items: []
  })
}

async function refreshPlanCode() {
  try {
    const res = await fetchNextCode('QC_PLAN', 'QCPLAN', 3)
    formData.planCode = res?.data || res || ''
  } catch (_) {
    formData.planCode = `QCPLAN_${Date.now().toString().slice(-6)}`
  }
}

async function openCreateDrawer() {
  resetForm()
  drawerMode.value = 'create'
  editingId.value = null
  drawerVisible.value = true
  await refreshPlanCode()
}

function assignDetail(detail) {
  Object.assign(formData, {
    planCode: detail.planCode || '',
    planName: detail.planName || '',
    planType: detail.planType || 'CATEGORY',
    targetId: detail.targetId || null,
    targetName: detail.targetName || '',
    inspectStage: detail.inspectStage || 'SEW',
    inspectType: detail.inspectType || 'PATROL',
    sampleType: detail.sampleType || 'PERCENT',
    sampleRate: detail.sampleRate ?? 10,
    fixedSampleQty: detail.fixedSampleQty ?? 5,
    aqlStandard: detail.aqlStandard || 'AQL_2_5',
    status: detail.status ?? 1,
    remark: detail.remark || '',
    items: (detail.items || []).map((item, idx) => ({
      qcItemId: item.qcItemId,
      itemCode: item.itemCode,
      itemName: item.itemName,
      category: item.category,
      grade: item.grade || 'MAJOR',
      inspectMethod: item.inspectMethod || 'VISUAL',
      standardDesc: item.standardDesc || '',
      allowDefectQty: item.allowDefectQty ?? 0,
      sortOrder: idx + 1
    }))
  })
}

async function openEditDrawer(record) {
  drawerMode.value = 'edit'
  editingId.value = record.id
  try {
    const detail = await fetchQcPlanDetail(record.id)
    assignDetail(detail || record)
    drawerVisible.value = true
  } catch (err) {
    Message.error('加载方案详情失败: ' + (err.message || '网络异常'))
  }
}

async function openViewDrawer(record) {
  drawerMode.value = 'view'
  editingId.value = record.id
  try {
    const detail = await fetchQcPlanDetail(record.id)
    assignDetail(detail || record)
    drawerVisible.value = true
  } catch (err) {
    Message.error('加载方案详情失败: ' + (err.message || '网络异常'))
  }
}

// ================= 三栏穿梭选择质检项逻辑 =================
const PICKER_TYPES = [
  { key: 'ALL', label: '全部类型' },
  { key: 'CUTTING', label: '裁剪工段' },
  { key: 'SEWING', label: '缝制工段' },
  { key: 'IRONING', label: '整烫工段' },
  { key: 'PACKING', label: '包装工段' },
  { key: 'SAFETY', label: '安全特检' },
  { key: 'GENERAL', label: '通用规范' }
]
const pickerActiveType = ref('ALL')
const pickerSearchKeyword = ref('')
const pickerPage = ref(1)
const pickerPageSize = ref(10)
const pickerSelectedIds = ref([])
const pickerSelectedItems = ref([])
const pickerSelectedSearch = ref('')

function countOfPickerType(key) {
  if (!dictCandidates.value.length) return 0
  if (key === 'ALL') return dictCandidates.value.length
  return dictCandidates.value.filter(i => i.category === key).length
}

function handlePickerReset() {
  pickerSearchKeyword.value = ''
  pickerPage.value = 1
}

const filteredPickerCandidates = computed(() => {
  let list = dictCandidates.value || []
  if (pickerActiveType.value !== 'ALL') {
    list = list.filter(i => i.category === pickerActiveType.value)
  }
  const kw = pickerSearchKeyword.value.trim().toLowerCase()
  if (kw) {
    list = list.filter(i => 
      (i.itemCode && i.itemCode.toLowerCase().includes(kw)) ||
      (i.itemName && i.itemName.toLowerCase().includes(kw))
    )
  }
  return list
})

const paginatedPickerCandidates = computed(() => {
  const start = (pickerPage.value - 1) * pickerPageSize.value
  return filteredPickerCandidates.value.slice(start, start + pickerPageSize.value)
})

const filteredSelectedItems = computed(() => {
  const kw = pickerSelectedSearch.value.trim().toLowerCase()
  if (!kw) return pickerSelectedItems.value
  return pickerSelectedItems.value.filter(i => 
    (i.itemCode && i.itemCode.toLowerCase().includes(kw)) ||
    (i.itemName && i.itemName.toLowerCase().includes(kw))
  )
})

function onPickerRowSelect(rowKeys, rowKey, record) {
  pickerSelectedIds.value = (rowKeys || []).map(Number)
  if (record) {
    const isChecked = pickerSelectedIds.value.includes(Number(record.id))
    if (isChecked && !pickerSelectedItems.value.some(i => Number(i.id) === Number(record.id))) {
      pickerSelectedItems.value.push(record)
    } else if (!isChecked) {
      pickerSelectedItems.value = pickerSelectedItems.value.filter(i => Number(i.id) !== Number(record.id))
    }
  }
}

function onPickerSelectAll(checked) {
  const pageItems = paginatedPickerCandidates.value
  const pageIds = pageItems.map(i => Number(i.id))
  if (checked) {
    pageItems.forEach(item => {
      if (!pickerSelectedItems.value.some(i => Number(i.id) === Number(item.id))) {
        pickerSelectedItems.value.push(item)
      }
    })
    pickerSelectedIds.value = Array.from(new Set([...pickerSelectedIds.value, ...pageIds]))
  } else {
    pickerSelectedItems.value = pickerSelectedItems.value.filter(i => !pageIds.includes(Number(i.id)))
    pickerSelectedIds.value = pickerSelectedIds.value.filter(id => !pageIds.includes(Number(id)))
  }
}

function removeSelectedItem(id) {
  pickerSelectedItems.value = pickerSelectedItems.value.filter(i => Number(i.id) !== Number(id))
  pickerSelectedIds.value = pickerSelectedIds.value.filter(k => Number(k) !== Number(id))
}

function catPillClass(cat) {
  const map = {
    CUTTING: 'cat-cut',
    SEWING: 'cat-sew',
    IRONING: 'cat-iron',
    PACKING: 'cat-pack',
    SAFETY: 'cat-safety',
    GENERAL: 'cat-general'
  }
  return map[cat] || 'cat-general'
}

async function openDictModal() {
  dictModalVisible.value = true
  pickerActiveType.value = 'ALL'
  pickerSearchKeyword.value = ''
  pickerSelectedSearch.value = ''
  pickerPage.value = 1
  dictLoading.value = true
  try {
    const res = await fetchQcItems({ page: 1, size: 300, status: 1 })
    dictCandidates.value = res?.records || res?.list || (Array.isArray(res) ? res : [])
    // 初始化已选项
    const existingIds = new Set(formData.items.map(i => Number(i.qcItemId)).filter(Boolean))
    pickerSelectedIds.value = Array.from(existingIds)
    pickerSelectedItems.value = dictCandidates.value.filter(i => existingIds.has(Number(i.id)))
  } catch (err) {
    Message.error('加载质检项库失败: ' + (err.message || '网络异常'))
  } finally {
    dictLoading.value = false
  }
}

function toPlanItem(qcItem, index) {
  return {
    qcItemId: qcItem.id,
    itemCode: qcItem.itemCode,
    itemName: qcItem.itemName,
    category: qcItem.category,
    grade: qcItem.defectGrade || 'MAJOR',
    inspectMethod: normalizeMethod(qcItem.checkMethod) || 'VISUAL',
    standardDesc: qcItem.standardDesc || '',
    allowDefectQty: qcItem.defectGrade === 'CRITICAL' ? 0 : 1,
    sortOrder: index + 1
  }
}

function confirmPickerSelection() {
  const existingMap = new Map(formData.items.map(i => [Number(i.qcItemId), i]))
  const nextItems = []
  pickerSelectedItems.value.forEach((item, idx) => {
    if (existingMap.has(Number(item.id))) {
      nextItems.push({
        ...existingMap.get(Number(item.id)),
        sortOrder: idx + 1
      })
    } else {
      nextItems.push(toPlanItem(item, idx))
    }
  })
  formData.items = nextItems
  dictModalVisible.value = false
  Message.success(`已保存 ${nextItems.length} 项质检项目配置`)
}

function handleBatchAllow(value) {
  formData.items.forEach(item => { item.allowDefectQty = value })
  Message.success(`已将全部质检项的允许不良数设为 ${value}`)
}

async function handleSubmit() {
  if (!formData.planName?.trim()) {
    Message.warning('请输入方案名称')
    return
  }
  if (!formData.items.length) {
    Message.warning('请至少配置一项质检项')
    return
  }
  submitLoading.value = true
  try {
    const payload = {
      planCode: formData.planCode || undefined,
      planName: formData.planName.trim(),
      planType: formData.planType,
      targetName: formData.targetName || undefined,
      inspectStage: formData.inspectStage,
      inspectType: formData.inspectType,
      sampleType: formData.sampleType,
      sampleRate: formData.sampleRate,
      fixedSampleQty: formData.fixedSampleQty,
      aqlStandard: formData.aqlStandard,
      status: formData.status,
      remark: formData.remark,
      items: formData.items.map((item, idx) => ({
        qcItemId: item.qcItemId,
        itemCode: item.itemCode,
        itemName: item.itemName,
        grade: item.grade,
        inspectMethod: item.inspectMethod,
        standardDesc: item.standardDesc,
        allowDefectQty: item.allowDefectQty ?? 0,
        sortOrder: idx + 1
      }))
    }
    if (drawerMode.value === 'create') {
      await createQcPlan(payload)
      Message.success('质检方案创建成功')
    } else {
      await updateQcPlan(editingId.value, payload)
      Message.success('质检方案更新成功')
    }
    drawerVisible.value = false
    fetchList()
  } catch (err) {
    Message.error('保存失败: ' + (err.message || '网络异常'))
  } finally {
    submitLoading.value = false
  }
}

onMounted(() => {
  loadWorkSections()
  loadAllDictItems()
  fetchList()
})
</script>

<style scoped>
/* 顶部标准工具栏（与质检项库 100% 一致） */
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
.toolbar-left { display: flex; align-items: center; gap: 10px; flex: 1; min-width: 0; }
.toolbar-right { display: flex; align-items: center; gap: 8px; margin-left: auto; flex: none; }
.list-title { margin: 0; font-size: 15px; font-weight: 600; color: var(--color-text-1, #1d2129); white-space: nowrap; }
.list-count { font-size: 12px; color: var(--color-text-3, #86909c); white-space: nowrap; }
.search-composite {
  display: inline-flex; align-items: center; height: 32px; width: 610px;
  background: var(--color-bg-2, #ffffff); border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px; box-sizing: border-box; padding: 0 8px 0 0;
  transition: all 0.2s ease; flex: none;
}
.search-composite:hover { border-color: var(--color-border-3, #c9cdd4); }
.search-composite:focus-within {
  border-color: rgb(var(--primary-6)); box-shadow: 0 0 0 2px rgba(var(--primary-6), 0.12);
}
.search-composite :deep(.composite-select) { flex-shrink: 0; }
.search-composite :deep(.composite-select .arco-select-view) {
  background: transparent !important; border: none !important; box-shadow: none !important;
  padding: 0 2px 0 10px !important; font-size: 13px !important;
  height: 30px !important; line-height: 30px !important;
}
.search-composite :deep(.composite-select .arco-select-view-value) {
  font-size: 13px !important; color: var(--color-text-2, #4e5969) !important;
  font-weight: 400 !important; overflow: visible !important; white-space: nowrap !important; text-overflow: clip !important;
}
.search-composite :deep(.composite-select .arco-select-view-suffix) {
  color: var(--color-text-4, #86909c) !important; font-size: 12px !important; padding-right: 4px !important;
}
.btn-action-blend {
  display: inline-flex; align-items: center; gap: 5px; height: 32px; padding: 0 12px;
  font-size: 13px; color: var(--color-text-2, #4e5969); background: var(--color-fill-2, #f2f3f5);
  border: 1px solid var(--color-border-2, #e5e6eb); border-radius: 8px; cursor: pointer;
  transition: all 0.15s ease; white-space: nowrap; font-weight: 500;
}
.btn-action-blend:hover {
  background: var(--color-fill-3, #e5e6eb); color: var(--color-text-1, #1d2129);
  border-color: var(--color-border-3, #c9cdd4);
}
.btn-action-blend.btn-create {
  color: rgb(var(--primary-6)); background: rgba(var(--primary-6), 0.08);
  border: 1px solid rgba(var(--primary-6), 0.24); font-weight: 600;
}
.btn-action-blend.btn-create:hover {
  background: rgba(var(--primary-6), 0.16); border-color: rgba(var(--primary-6), 0.45);
  color: rgb(var(--primary-7)); transform: translateY(-1px); box-shadow: 0 2px 6px rgba(var(--primary-6), 0.15);
}
.btn-action-blend .action-ico { font-size: 14px; }
.composite-divider { width: 1px; height: 16px; background: var(--color-border-2, #e5e6eb); flex: 0 0 1px; margin: 0 4px; }
.search-composite .search-ico {
  color: var(--color-text-4, #86909c); font-size: 14px; flex: 0 0 14px;
  margin: 0 6px 0 8px; pointer-events: none;
}
.search-composite .composite-input {
  flex: 1 1 auto; min-width: 0; height: 100%; border: none !important; outline: none !important;
  background: transparent !important; font-size: 13px; color: var(--color-text-1, #1d2129);
  padding: 0; box-sizing: border-box;
}
.search-composite .composite-input::placeholder { color: var(--color-text-4, #86909c); }
.search-composite .search-clear {
  width: 16px; height: 16px; line-height: 14px; text-align: center; color: var(--color-text-3, #86909c);
  background: var(--color-fill-2, #f2f3f5); border: none; border-radius: 50%; cursor: pointer;
  padding: 0; margin-left: 6px; flex: 0 0 16px;
}

/* 主表格容器 */
.qc-plan-page {
  height: 100%; min-height: 0; overflow: hidden; background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb); border-radius: 10px; padding: 16px; box-sizing: border-box;
  display: flex; flex-direction: column;
}
.table-wrap { flex: 1; min-height: 0; overflow: hidden; display: flex; flex-direction: column; }
.table-wrap :deep(.arco-table) { height: 100%; display: flex; flex-direction: column; }
.table-wrap :deep(.arco-table-container) {
  flex: 1; min-height: 0; display: flex; flex-direction: column;
  border: 1px solid var(--color-border-2, #e5e6eb) !important; border-radius: 8px;
  background: var(--color-bg-2, #ffffff); box-sizing: border-box;
}
.table-wrap :deep(.arco-table-content) { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.table-wrap :deep(.arco-table-body) { flex: 1; min-height: 0; overflow-y: auto !important; }
.table-wrap :deep(.arco-table-th) {
  background-color: var(--bg-subtle) !important; color: var(--text-muted); font-weight: 600;
}
.table-wrap :deep(.arco-table-th.arco-table-col-fixed-right) { background-color: var(--bg-subtle) !important; }
.table-wrap :deep(.arco-table-td.arco-table-col-fixed-right) {
  background-color: var(--color-bg-2, #ffffff) !important;
  box-shadow: -6px 0 10px -8px rgba(15, 23, 42, 0.25);
}
.table-actions { display: inline-flex; align-items: center; justify-content: center; gap: 4px; white-space: nowrap; }
.table-actions .table-act-btn { padding: 0 4px !important; font-size: 12px; height: 24px !important; line-height: 24px !important; }
.mono { font-family: monospace; }
.code-mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  color: #374151;
}
.plain-cell-text {
  font-size: 12.5px;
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
.code-pill {
  display: inline-block; padding: 1px 6px; border-radius: 4px;
  background: var(--color-fill-2, #f2f3f5); color: var(--color-text-2, #4e5969); font-size: 12px;
}
.text-muted { color: var(--color-text-3, #86909c); }
.text-main { color: var(--color-text-1, #1d2129); }
.font-medium { font-weight: 600; }
.cell-sub {
  font-size: 11px; color: var(--color-text-4, #86909c); margin-top: 2px;
  max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.method-tag { font-size: 12px; color: var(--color-text-2, #4e5969); }
.cat-count {
  font-size: 12px; padding: 1px 6px; border-radius: 10px;
  background: var(--color-fill-3, #e5e6eb); color: var(--color-text-2, #4e5969); font-family: monospace;
}
/* 统一 soft-pill 标签体系：11px 圆角药丸、无边框、浅色同族底 */
.soft-pill {
  display: inline-block; font-size: 11px; line-height: 16px; padding: 1px 8px;
  border-radius: 999px; font-weight: 500; white-space: nowrap;
}
.sp-blue { background: #e8f3ff; color: #165dff; }
.sp-green { background: #e8ffea; color: #00b42a; }
.sp-red { background: #ffece8; color: #f53f3f; }
.sp-gray { background: #f2f3f5; color: #4e5969; }
.sp-cut { background: #fff7e8; color: #d46b08; }
.sp-sew { background: #e6f7ff; color: #096dd9; }
.sp-pack { background: #f6ffed; color: #389e0d; }
.sp-iron { background: #f9f0ff; color: #531dab; }
.sp-safety { background: #fff0f6; color: #c41d7f; }
.sp-type-first { background: #fff7e8; color: #d46b08; }
.sp-type-patrol { background: #e8f3ff; color: #165dff; }
.sp-type-final { background: #f9f0ff; color: #531dab; }
.sp-type-incoming { background: #e6f7ff; color: #096dd9; }
.grade-critical { background: #ffece8; color: #f53f3f; }
.grade-major { background: #fff7e8; color: #d46b08; }
.grade-minor { background: #e8f3ff; color: #165dff; }

/* 弹窗内部 */
.drawer-body {
  display: flex; flex-direction: column; gap: 12px;
  padding: 16px 20px 4px; max-height: calc(100vh - 180px); overflow-y: auto;
}
.plan-sec {
  background: var(--color-bg-2, #ffffff); border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px; overflow: hidden;
}
.plan-sec-head {
  padding: 9px 12px; font-size: 13px; font-weight: 600; color: var(--color-text-1, #1d2129);
  background: var(--color-bg-2, #ffffff); border-bottom: 1px solid var(--color-border-2, #e5e6eb);
  border-left: 3px solid #165dff;
}
.plan-sec-head-flex { display: flex; align-items: center; justify-content: space-between; }
.plan-sec-body { padding: 12px; }
/* 表单语义分块：适用范围 / 检验定义 / 抽检规则 */
.form-subhead {
  display: flex; align-items: baseline; gap: 8px;
  font-size: 12px; font-weight: 600; color: var(--color-text-2, #4e5969);
  margin: 2px 0 10px; padding-left: 8px;
  border-left: 3px solid rgb(var(--primary-6)); line-height: 1.4;
}
.form-subhead:not(:first-child) { margin-top: 6px; }
.form-subhead span { font-size: 11px; font-weight: 400; color: var(--color-text-4, #86909c); }
.field-hint { font-size: 11px; color: var(--color-text-4, #86909c); line-height: 1.4; margin-top: 3px; }
/* 适用类型：平铺标签框（选填属性，一眼看全所有选项） */
.tag-picker { display: flex; flex-wrap: wrap; gap: 8px; }
.tag-opt {
  flex: 1 1 0; min-width: 150px; text-align: left; cursor: pointer;
  padding: 7px 12px; border-radius: 8px; background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb); transition: all .16s ease;
  display: flex; flex-direction: column; gap: 2px;
}
.tag-opt:hover { border-color: rgba(var(--primary-6), .45); background: rgba(var(--primary-6), .03); }
.tag-opt.active {
  border-color: rgb(var(--primary-6)); background: rgba(var(--primary-6), .07);
  box-shadow: 0 0 0 2px rgba(var(--primary-6), .1);
}
.tag-opt.disabled { cursor: not-allowed; opacity: .7; }
.tag-opt-title { font-size: 13px; font-weight: 600; color: var(--color-text-1, #1d2129); }
.tag-opt.active .tag-opt-title { color: rgb(var(--primary-6)); }
.tag-opt-desc { font-size: 11px; color: var(--color-text-4, #86909c); }
.sec-actions { display: inline-flex; align-items: center; gap: 8px; }
.items-empty { padding: 18px; text-align: center; font-size: 12px; color: var(--color-text-4, #86909c); }
.drawer-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px 16px;
  border-top: 1px solid var(--color-border-2, #e5e6eb);
  background: var(--color-bg-2, #ffffff);
}
.foot-tip {
  font-size: 12px;
  color: var(--color-text-3, #86909c);
}
.foot-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}
.view-hero-card {
  background: var(--color-bg-2, #ffffff);
  border: 1px solid #e5e8ef;
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 14px;
}
.view-hero-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.view-hero-title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.view-hero-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-text-1, #1d2129);
}
.view-hero-code {
  font-size: 13px;
  color: var(--color-text-3, #86909c);
  background: rgba(0, 0, 0, 0.04);
  padding: 2px 8px;
  border-radius: 4px;
}
.view-hero-metrics {
  display: flex;
  align-items: center;
  gap: 24px;
  background: #ffffff;
  border: 1px solid #e5e8ef;
  border-radius: 6px;
  padding: 10px 14px;
  margin-bottom: 10px;
}
.metric-item {
  display: flex;
  align-items: center;
  gap: 8px;
}
.metric-label {
  font-size: 12px;
  color: var(--color-text-3, #86909c);
  font-weight: 500;
}
.metric-value {
  display: flex;
  align-items: center;
}
.view-hero-remark {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 12px;
  color: var(--color-text-2, #4e5969);
  background: var(--color-fill-1, #f7f8fa);
  padding: 8px 12px;
  border-radius: 4px;
  line-height: 1.5;
}
.remark-title {
  color: var(--color-text-3, #86909c);
  flex-shrink: 0;
}
.remark-content {
  color: var(--color-text-1, #1d2129);
}
.plan-sec-head-flex {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.sec-subtitle {
  font-size: 12px;
  font-weight: normal;
  color: var(--color-text-3, #86909c);
}
.code-pill {
  font-size: 12px;
  color: var(--color-text-2, #4e5969);
  background: var(--color-fill-2, #f2f3f5);
  padding: 2px 6px;
  border-radius: 4px;
  display: inline-block;
  white-space: nowrap;
}

/* ================= 现代化紧凑编辑卡片样式 ================= */
.edit-param-panel {
  background: #ffffff;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  padding: 10px 14px 6px;
  margin-bottom: 12px;
}
.param-panel-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  border-left: 3px solid #165dff;
  padding-left: 8px;
}
.panel-tag {
  font-size: 12.5px;
  font-weight: 700;
  color: #1d2129;
}
.panel-tip {
  font-size: 11.5px;
  color: #86909c;
}
.param-form :deep(.arco-form-item) {
  margin-bottom: 8px;
}
.param-form :deep(.arco-form-item-label-col) {
  padding-bottom: 2px;
}
.param-form :deep(.arco-form-item-label) {
  font-size: 12px;
  color: #4e5969;
  font-weight: 500;
}

.edit-items-card {
  background: #ffffff;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  overflow: hidden;
}
.items-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: #ffffff;
  border-bottom: 1px solid #e5e6eb;
}
.head-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.card-title {
  font-size: 13px;
  font-weight: 600;
  color: #1d2129;
  border-left: 3px solid #165dff;
  padding-left: 8px;
}
.items-count-pill {
  font-size: 11px;
  font-weight: 600;
  color: #165dff;
  background: #e8f3ff;
  padding: 1px 7px;
  border-radius: 10px;
}
.items-subtip {
  font-size: 11.5px;
  color: #86909c;
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.items-table-wrap {
  padding: 0;
}
.modern-qc-table :deep(.arco-table-th) {
  background: #f7f9fa !important;
  font-size: 12px !important;
  font-weight: 600 !important;
  color: #4e5969 !important;
  padding: 6px 8px !important;
}
.modern-qc-table :deep(.arco-table-td) {
  padding: 5px 8px !important;
  font-size: 12px !important;
}
.row-idx {
  color: #86909c;
  font-size: 11px;
}
.item-name-text {
  font-weight: 600;
  color: #1d2129;
}
.table-cell-input :deep(.arco-input) {
  font-size: 12px;
}
.table-cell-input {
  border-color: transparent !important;
  background: rgba(0,0,0,0.02) !important;
  transition: all 0.15s ease;
}
.table-cell-input:hover,
.table-cell-input:focus-within {
  border-color: #165dff !important;
  background: #ffffff !important;
  box-shadow: 0 0 0 2px rgba(22,93,255,0.1);
}
.table-ac-input {
  width: 72px;
}
.btn-cell-del {
  padding: 0 4px;
}
.dict-modal-tip { font-size: 12px; color: var(--color-text-3, #86909c); margin-bottom: 8px; }

/* ================= 三栏穿梭选择器样式 (像素级复刻规范) ================= */
.picker-container {
  display: flex;
  height: 520px;
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  overflow: hidden;
  background: var(--color-bg-2, #ffffff);
}
.picker-left {
  width: 140px;
  flex: 0 0 140px;
  background: var(--color-fill-1, #f7f8fa);
  border-right: 1px solid var(--color-border-2, #e5e6eb);
  padding: 12px 0;
  display: flex;
  flex-direction: column;
}
.picker-column-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-1, #1d2129);
  padding: 0 16px 10px;
}
.picker-type-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.picker-type-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 16px;
  font-size: 13px;
  color: var(--color-text-2, #4e5969);
  cursor: pointer;
  transition: all 0.15s ease;
}
.picker-type-item:hover {
  background: var(--color-fill-2, #f2f3f5);
  color: var(--color-text-1, #1d2129);
}
.picker-type-item.active {
  background: #e8f3ff;
  color: #165dff;
  font-weight: 600;
  border-right: 3px solid #165dff;
}
.picker-type-count {
  font-size: 11px;
  font-family: monospace;
  background: rgba(0, 0, 0, 0.05);
  padding: 1px 6px;
  border-radius: 10px;
}
.picker-type-item.active .picker-type-count {
  background: rgba(22, 93, 255, 0.12);
  color: #165dff;
}
.picker-mid {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 12px 14px;
  border-right: 1px solid var(--color-border-2, #e5e6eb);
}
.picker-search-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.picker-input {
  flex: 1;
}
.picker-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.picker-pagination-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
  padding-top: 6px;
}
.picker-page-total {
  font-size: 12px;
  color: var(--color-text-3, #86909c);
}
.picker-right {
  width: 260px;
  flex: 0 0 260px;
  background: var(--color-fill-1, #f7f8fa);
  display: flex;
  flex-direction: column;
  padding: 12px 14px;
}
.picker-right-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.picker-right-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-1, #1d2129);
}
.picker-selected-badge {
  background: #165dff;
  color: #ffffff;
  font-size: 11px;
  font-weight: 700;
  padding: 1px 8px;
  border-radius: 12px;
}
.picker-right-search {
  margin-bottom: 8px;
}
.picker-selected-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.picker-selected-card {
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 6px;
  padding: 8px 10px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.02);
  transition: all 0.15s ease;
}
.picker-selected-card:hover {
  border-color: var(--color-border-3, #c9cdd4);
}
.selected-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.selected-card-name {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--color-text-1, #1d2129);
  max-width: 170px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.btn-card-remove {
  background: transparent;
  border: none;
  color: #f53f3f;
  font-size: 12px;
  cursor: pointer;
  padding: 0 4px;
}
.btn-card-remove:hover {
  text-decoration: underline;
}
.selected-card-sub {
  font-size: 11px;
  color: var(--color-text-3, #86909c);
  margin-top: 2px;
}
.selected-card-desc {
  font-size: 11px;
  color: var(--color-text-2, #4e5969);
  background: var(--color-fill-2, #f2f3f5);
  padding: 3px 6px;
  border-radius: 4px;
  margin-top: 4px;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.selected-empty-hint {
  text-align: center;
  padding: 40px 10px;
  color: var(--color-text-4, #86909c);
  font-size: 12px;
}
.picker-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 14px;
}
.cat-cut { background: #fff7e8; color: #d46b08; }
.cat-sew { background: #e6f7ff; color: #096dd9; }
.cat-iron { background: #f9f0ff; color: #531dab; }
.cat-pack { background: #f6ffed; color: #389e0d; }
.cat-safety { background: #fff0f6; color: #c41d7f; }
.cat-general { background: #f2f3f5; color: #4e5969; }
.cell-ellipsis {
  display: block;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 明细表内标签：统一弱饱和，避免多色堆叠显得杂乱 */
.dt-tag { background: var(--color-fill-2, #f2f3f5); color: var(--color-text-2, #4e5969); }
.dt-tag.dt-critical { background: #fff2f0; color: #c93a37; }
.dt-tag.dt-major { background: #fff7e8; color: #b26a00; }
.dt-tag.dt-minor { background: #f2f3f5; color: #4e5969; }
.dt-tag.dt-zero { background: #fff2f0; color: #c93a37; }
.dt-tag.dt-allow { background: #e8f3ff; color: #1d6fd6; }

/* ===== 明细/编辑弹窗：顶部概览 + 左右分栏 ===== */
.modal-shell { display: flex; flex-direction: column; }

.plan-hero {
  display: flex;
  align-items: stretch;
  gap: 18px;
  padding: 16px 20px 14px;
  background: linear-gradient(100deg, rgba(var(--primary-6), 0.075) 0%, rgba(var(--primary-6), 0.015) 62%, var(--color-bg-2, #fff) 100%);
  border-bottom: 1px solid var(--color-border-2, #e5e6eb);
}
.hero-main { min-width: 0; flex: 1 1 42%; display: flex; flex-direction: column; justify-content: center; gap: 7px; }
.hero-title-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.hero-title {
  font-size: 19px; font-weight: 700; line-height: 1.35;
  color: var(--color-text-1, #1d2129); letter-spacing: 0.2px;
}
.hero-code { font-size: 12px; color: var(--color-text-3, #86909c); }
.hero-metrics {
  flex: 1 1 58%; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr));
  background: var(--color-bg-2, #fff); border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px; overflow: hidden;
}
.hero-metric {
  display: flex; flex-direction: column; justify-content: center; gap: 4px;
  padding: 10px 12px; border-right: 1px solid var(--color-border-2, #e5e6eb); min-width: 0;
}
.hero-metric:last-child { border-right: none; }
.hm-label { font-size: 11px; color: var(--color-text-3, #86909c); white-space: nowrap; }
.hm-value {
  font-size: 18px; font-weight: 700; line-height: 1.2; color: rgb(var(--primary-6));
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.hm-value small { font-size: 11px; font-weight: 500; }
.hm-value.hm-text { font-size: 14px; color: var(--color-text-1, #1d2129); }

.side-section-label {
  font-size: 12px; font-weight: 700; letter-spacing: 0.5px;
  color: var(--color-text-2, #4e5969); border-left: 3px solid rgb(var(--primary-6));
  padding-left: 8px; margin-bottom: 14px;
}

.drawer-body-split {
  flex-direction: row;
  gap: 0;
  padding: 0;
  height: calc(100vh - 320px);
  min-height: 420px;
  max-height: 600px;
}
.detail-side {
  width: 248px;
  flex: 0 0 248px;
  border-right: 1px solid var(--color-border-2, #e5e6eb);
  padding: 18px 16px;
  overflow-y: auto;
  background: var(--color-fill-1, #f7f8fa);
}
.side-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}
.side-plan-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-text-1, #1d2129);
  line-height: 1.4;
}
.side-plan-code {
  display: inline-block;
  margin-top: 6px;
  font-size: 12px;
  color: var(--color-text-3, #86909c);
  background: var(--color-fill-2, #f2f3f5);
  padding: 2px 8px;
  border-radius: 4px;
}
.side-block {
  margin-top: 18px;
}
.side-block-first { margin-top: 0; }
.side-v { font-size: 12px; color: var(--color-text-1, #1d2129); font-weight: 500; }
.side-block-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-3, #86909c);
  border-left: 3px solid #165dff;
  padding-left: 8px;
  margin-bottom: 10px;
}
.side-kv {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 6px 0;
}
.side-k {
  font-size: 12px;
  color: var(--color-text-3, #86909c);
  flex: none;
}
.side-remark {
  font-size: 12px;
  color: var(--color-text-2, #4e5969);
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 6px;
  padding: 8px 10px;
  line-height: 1.6;
}
.side-form :deep(.arco-form-item) {
  margin-bottom: 14px;
}
.side-form :deep(.arco-form-item-label) {
  font-size: 12px;
  color: #4e5969;
  font-weight: 500;
}
.detail-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.detail-main-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--color-border-2, #e5e6eb);
  flex: none;
}
.detail-main-head .head-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.detail-main-head .head-actions {
  margin-left: auto;
}
.head-bar-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1, #1d2129);
  border-left: 3px solid #165dff;
  padding-left: 8px;
}
.drawer-body-split :deep(.arco-table-th) {
  white-space: nowrap;
}
.detail-main-body {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 12px 16px 16px;
}
</style>
