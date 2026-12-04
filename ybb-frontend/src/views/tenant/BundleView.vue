<template>
  <PageLayout>
    <template #toolbar>
      <a-tabs v-model:active-key="activeTab" type="line" class="page-tabs">
        <a-tab-pane key="pending" title="待分包" />
        <a-tab-pane key="ledger" title="分包台账" />
        <a-tab-pane key="issue" title="发扎管理" />
        <a-tab-pane key="flow" title="流转台账" />
        <a-tab-pane key="board" title="在制看板" />
        <a-tab-pane key="trace" title="扎单追溯" />
      </a-tabs>
      <div class="toolbar-right">
        <a-button @click="refreshAll">
          <template #icon><icon-refresh /></template>刷新
        </a-button>
      </div>
    </template>

    <div class="page-content">
      <!-- ==================== 待分包床次 ==================== -->
      <div v-show="activeTab === 'pending'" class="tab-panel">
        <div class="filter-bar">
          <a-input
            v-model="pendingQuery.keyword"
            placeholder="搜索裁剪单号 / 床号"
            allow-clear
            style="width: 220px"
            @press-enter="searchPending"
          >
            <template #prefix><icon-search /></template>
          </a-input>
          <a-button type="primary" @click="searchPending">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-checkbox v-model="pendingQuery.includeFinished" @change="searchPending">
            显示已分包床次
          </a-checkbox>
          <a-tooltip content="默认仅显示已下达裁剪计划中「已报工且仍有未分包裁片」的床次" position="top">
            <icon-question-circle class="hint-icon" />
          </a-tooltip>
        </div>

        <div ref="pendingWrap" class="table-wrap">
          <a-table
            :data="pendingRows"
            :loading="pendingLoading"
            :pagination="false"
            row-key="bedId"
            :scroll="{ x: 1560, y: pendingHeight }"
          >
            <template #columns>
              <a-table-column title="序号" :width="64" align="center" fixed="left">
                <template #cell="{ rowIndex }">
                  <span class="mono text-muted">{{ seqNo(pendingQuery.page, pendingQuery.size, rowIndex) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="裁剪单号" :width="180">
                <template #cell="{ record }">
                  <div class="stack-cell">
                    <span class="mono bold">{{ record.cutPlanNo }}</span>
                    <span class="sub-text">{{ formatDate(record.cutDate) }}</span>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="排产单号" :width="160">
                <template #cell="{ record }"><span class="mono">{{ record.scheduleNo || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="商品" :width="240" ellipsis>
                <template #cell="{ record }">
                  <div class="stack-cell">
                    <span>{{ record.productName || '-' }}</span>
                    <span class="sub-text mono">{{ record.productNumber }}</span>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="裁剪班组" :width="105" align="center">
                <template #cell="{ record }"><span>{{ record.teamName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="床次" :width="110" align="center">
                <template #cell="{ record }">
                  <div class="stack-cell">
                    <span class="mono">第 {{ record.bedNo }} 床</span>
                    <span class="sub-text">{{ record.layerCount || 0 }} 层</span>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="计划裁剪" :width="110" align="right">
                <template #cell="{ record }"><span class="cell-num">{{ formatQty(record.planQty) }}</span></template>
              </a-table-column>
              <a-table-column title="已报工" :width="105" align="right">
                <template #cell="{ record }"><span class="mono">{{ formatQty(record.reportedQty) }}</span></template>
              </a-table-column>
              <a-table-column title="已分包" :width="105" align="right">
                <template #cell="{ record }"><span class="mono">{{ formatQty(record.bundledQty) }}</span></template>
              </a-table-column>
              <a-table-column title="待分包" :width="105" align="right">
                <template #cell="{ record }">
                  <span class="cell-num accent">{{ formatQty(record.remainingQty) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="分包进度" :width="150">
                <template #cell="{ record }">
                  <div class="progress-cell">
                    <a-progress
                      :percent="bundlePercent(record)"
                      :show-text="false"
                      size="small"
                      :color="bundlePercent(record) >= 100 ? 'green' : undefined"
                    />
                    <span class="progress-text">{{ bundlePercent(record) }}%</span>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="已生成扎数" :width="105" align="center">
                <template #cell="{ record }"><span class="mono">{{ record.bundleCount || 0 }}</span></template>
              </a-table-column>
              <a-table-column title="操作" :width="100" fixed="right" align="center">
                <template #cell="{ record }">
                  <a-button type="text" size="small" @click="openSplit(record)">去分包</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>

      <!-- ==================== 分包台账 ==================== -->
      <div v-show="activeTab === 'ledger'" class="tab-panel">
        <div class="filter-bar">
          <a-input
            v-model="batchQuery.keyword"
            placeholder="搜索批次号 / 裁剪单号"
            allow-clear
            style="width: 220px"
            @press-enter="searchBatches"
          >
            <template #prefix><icon-search /></template>
          </a-input>
          <a-select v-model="batchQuery.status" placeholder="全部状态" allow-clear style="width: 120px">
            <a-option value="NORMAL">正常</a-option>
            <a-option value="VOID">已作废</a-option>
          </a-select>
          <a-range-picker
            v-model="batchQuery.dateRange"
            value-format="YYYY-MM-DD"
            style="width: 240px"
            @change="searchBatches"
          />
          <a-button type="primary" @click="searchBatches">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-tooltip content="一次分包一条记录，扎号明细在「明细」中查看" position="top">
            <icon-question-circle class="hint-icon" />
          </a-tooltip>
        </div>

        <div ref="ledgerWrap" class="table-wrap">
          <a-table
            :data="batchRows"
            :loading="batchLoading"
            :pagination="false"
            row-key="id"
            :scroll="{ x: 1420, y: ledgerHeight }"
          >
            <template #columns>
              <a-table-column title="序号" :width="64" align="center" fixed="left">
                <template #cell="{ rowIndex }">
                  <span class="mono text-muted">{{ seqNo(batchQuery.page, batchQuery.size, rowIndex) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="分包批次" :width="195">
                <template #cell="{ record }">
                  <div class="stack-cell">
                    <span class="mono bold">{{ record.batchNo }}</span>
                    <span class="sub-text">{{ formatTime(record.createdTime) }}</span>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="来源" :width="190">
                <template #cell="{ record }">
                  <div class="stack-cell">
                    <span class="mono">{{ record.cutPlanNo }}</span>
                    <span class="sub-text">床次 {{ record.bedNo }}<template v-if="record.scheduleNo"> · {{ record.scheduleNo }}</template></span>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="商品" :width="230" ellipsis>
                <template #cell="{ record }">
                  <div class="stack-cell">
                    <span>{{ record.productName || '-' }}</span>
                    <span class="sub-text mono">{{ record.productNumber }}</span>
                  </div>
                </template>
              </a-table-column>
              <a-table-column title="扎数" :width="90" align="right">
                <template #cell="{ record }"><span class="cell-num">{{ record.bundleCount || 0 }}</span></template>
              </a-table-column>
              <a-table-column title="总件数" :width="100" align="right">
                <template #cell="{ record }"><span class="cell-num">{{ formatQty(record.totalQty) }}</span></template>
              </a-table-column>
              <a-table-column title="状态" :width="90" align="center">
                <template #cell="{ record }">
                  <a-tag :color="statusMeta(record.status).color" size="small">
                    {{ statusMeta(record.status).label }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="备注" :width="190" ellipsis>
                <template #cell="{ record }"><span class="text-muted">{{ record.remark || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="创建人" :width="100" align="center">
                <template #cell="{ record }"><span class="text-muted">{{ record.createdBy || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="操作" :width="180" fixed="right" align="center">
                <template #cell="{ record }">
                  <div class="op-cell">
                    <a-button
                      type="text"
                      size="small"
                      :loading="printingId === record.id"
                      @click="printBatch(record)"
                    >打印标签</a-button>
                    <a-button type="text" size="small" @click="openDetails(record)">明细</a-button>
                    <a-button
                      v-if="record.status !== 'VOID'"
                      type="text"
                      size="small"
                      status="danger"
                      @click="openVoid(record)"
                    >作废</a-button>
                  </div>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>

      <!-- ==================== 发扎管理 ==================== -->
      <div v-show="activeTab === 'issue'" class="tab-panel">
        <div class="filter-bar">
          <a-input v-model="issueQuery.productNumber" placeholder="商品编码" allow-clear style="width: 200px" @press-enter="searchIssuable" />
          <a-button type="primary" @click="searchIssuable"><template #icon><icon-search /></template>查询</a-button>
          <div class="issue-actions">
            <span class="issue-selected">已选 <b>{{ selectedIssueIds.length }}</b> 扎</span>
            <a-select v-model="issueTeamId" placeholder="选择接收班组" allow-search style="width: 200px" :options="teamOptions" />
            <a-button type="primary" :loading="issueSaving" :disabled="!selectedIssueIds.length || !issueTeamId" @click="doIssue">确认发扎</a-button>
          </div>
        </div>
        <div ref="issueWrap" class="table-wrap">
          <a-table
            :data="issuableRows"
            :loading="issueLoading"
            :pagination="false"
            row-key="bundleId"
            :scroll="{ y: issueHeight }"
          >
            <template #columns>
              <a-table-column :width="46" align="center">
                <template #title>
                  <a-checkbox
                    :model-value="allCurrentPageSelected"
                    @change="toggleSelectCurrentPage"
                  />
                </template>
                <template #cell="{ record }">
                  <a-checkbox
                    :model-value="selectedIssueIds.includes(record.bundleId)"
                    @change="(checked) => toggleOne(record.bundleId, checked)"
                  />
                </template>
              </a-table-column>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (issuePagination.current - 1) * issuePagination.pageSize + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="扎号" :width="160"><template #cell="{ record }"><span class="mono bold">{{ record.bundleNo }}</span></template></a-table-column>
              <a-table-column title="商品" :width="200"><template #cell="{ record }"><span>{{ record.productName || '-' }} <em class="sub-text">{{ record.productNumber }}</em></span></template></a-table-column>
              <a-table-column title="颜色 / 尺码" :width="140"><template #cell="{ record }"><span>{{ record.colorName || '-' }} / {{ record.sizeCode || '-' }}</span></template></a-table-column>
              <a-table-column title="件数" :width="90" align="right"><template #cell="{ record }"><span class="cell-num">{{ formatQty(record.qty) }}</span></template></a-table-column>
              <a-table-column title="裁剪单 / 床次" :width="200"><template #cell="{ record }"><span class="mono">{{ record.cutPlanNo }} · {{ record.bedNo }}</span></template></a-table-column>
              <a-table-column title="状态" :width="100" align="center"><template #cell><a-tag size="small" color="orange">待发扎</a-tag></template></a-table-column>
            </template>

            <template #empty>
              <a-empty description="暂无待发扎的扎包" />
            </template>
          </a-table>
        </div>
      </div>

      <!-- ==================== 流转台账 ==================== -->
      <div v-show="activeTab === 'flow'" class="tab-panel">
        <div class="filter-bar">
          <a-radio-group v-model="flowView" type="button" size="small" @change="handleFlowViewChange">
            <a-radio value="summary">按扎汇总</a-radio>
            <a-radio value="detail">动作流水</a-radio>
          </a-radio-group>
          <a-input v-model="flowQuery.keyword" placeholder="扎号 / 工序 / 操作人" allow-clear style="width: 220px" @press-enter="loadFlows" />
          <a-input v-model="flowQuery.stepCode" placeholder="工序编码" allow-clear style="width: 150px" />
          <a-range-picker v-model="flowQuery.dateRange" value-format="YYYY-MM-DD" style="width: 240px" />
          <a-button type="primary" @click="loadFlows"><template #icon><icon-search /></template>查询</a-button>
        </div>
        <div ref="flowWrap" class="table-wrap">
          <a-table
            v-if="flowView === 'summary'"
            :data="flowRows" :loading="flowLoading" :pagination="false" row-key="bundleNo" :scroll="{ y: flowHeight }"
          >
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (flowPagination.current - 1) * flowPagination.pageSize + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="扎号" :width="160">
                <template #cell="{ record }"><a-link @click="openTraceFor(record.bundleNo)"><span class="mono">{{ record.bundleNo }}</span></a-link></template>
              </a-table-column>
              <a-table-column title="商品" :width="160" ellipsis><template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template></a-table-column>
              <a-table-column title="颜色/尺码" :width="120"><template #cell="{ record }"><span>{{ record.colorName || '-' }} / {{ record.sizeCode || '-' }}</span></template></a-table-column>
              <a-table-column title="最新动作" :width="100" align="center"><template #cell="{ record }"><a-tag size="small" :color="flowActionColor(record.lastAction)">{{ record.lastActionLabel }}</a-tag></template></a-table-column>
              <a-table-column title="最新工序" :width="170"><template #cell="{ record }"><span>{{ record.lastStepName || '-' }}</span></template></a-table-column>
              <a-table-column title="流水数" :width="90" align="right"><template #cell="{ record }"><span class="mono">{{ record.flowCount }}</span></template></a-table-column>
              <a-table-column title="操作人" :width="110" align="center"><template #cell="{ record }"><span>{{ record.lastOperatorName || '-' }}</span></template></a-table-column>
              <a-table-column title="最新时间" :width="160"><template #cell="{ record }"><span class="sub-text">{{ formatTime(record.lastOccurredTime) }}</span></template></a-table-column>
              <a-table-column title="操作" :width="90" align="center" fixed="right">
                <template #cell="{ record }"><a-button type="text" size="small" @click="openTraceFor(record.bundleNo)">明细</a-button></template>
              </a-table-column>
            </template>
          </a-table>
          <a-table
            v-else
            :data="flowRows" :loading="flowLoading" :pagination="false" row-key="id" :scroll="{ y: flowHeight }"
          >
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (flowPagination.current - 1) * flowPagination.pageSize + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="扎号" :width="160">
                <template #cell="{ record }"><a-link @click="openTraceFor(record.bundleNo)"><span class="mono">{{ record.bundleNo }}</span></a-link></template>
              </a-table-column>
              <a-table-column title="动作" :width="100" align="center"><template #cell="{ record }"><a-tag size="small" :color="flowActionColor(record.action)">{{ record.actionLabel }}</a-tag></template></a-table-column>
              <a-table-column title="工序" :width="180"><template #cell="{ record }"><span>{{ record.stepName || '-' }}</span></template></a-table-column>
              <a-table-column title="班组" :width="130"><template #cell="{ record }"><span>{{ record.teamName || '-' }}</span></template></a-table-column>
              <a-table-column title="件数" :width="90" align="right"><template #cell="{ record }"><span class="mono">{{ formatQty(record.qty) }}</span></template></a-table-column>
              <a-table-column title="操作人" :width="110" align="center"><template #cell="{ record }"><span>{{ record.operatorName || '-' }}</span></template></a-table-column>
              <a-table-column title="时间" :width="160"><template #cell="{ record }"><span class="sub-text">{{ formatTime(record.occurredTime) }}</span></template></a-table-column>
            </template>
          </a-table>
        </div>
      </div>

      <!-- ==================== 在制看板 ==================== -->
      <div v-show="activeTab === 'board'" class="tab-panel">
        <div class="filter-bar">
          <a-input v-model="boardQuery.productNumber" placeholder="商品编码" allow-clear style="width: 180px" @press-enter="searchBoard" />
          <a-input v-model="boardQuery.stepCode" placeholder="当前工序编码" allow-clear style="width: 180px" @press-enter="searchBoard" />
          <a-button type="primary" @click="searchBoard"><template #icon><icon-search /></template>查询</a-button>
          <a-tooltip content="显示待发扎 / 已发扎 / 在制 / 外协中的扎包及其当前工序" position="top">
            <icon-question-circle class="hint-icon" />
          </a-tooltip>
        </div>
        <div ref="boardWrap" class="table-wrap">
          <a-table :data="boardRows" :loading="boardLoading" :pagination="false" row-key="bundleId" :scroll="{ y: boardHeight }">
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (boardPagination.current - 1) * boardPagination.pageSize + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="扎号" :width="160"><template #cell="{ record }"><span class="mono bold">{{ record.bundleNo }}</span></template></a-table-column>
              <a-table-column title="商品" :width="180"><template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template></a-table-column>
              <a-table-column title="颜色/尺码" :width="130"><template #cell="{ record }"><span>{{ record.colorName }} / {{ record.sizeCode }}</span></template></a-table-column>
              <a-table-column title="件数" :width="80" align="right"><template #cell="{ record }"><span class="mono">{{ formatQty(record.qty) }}</span></template></a-table-column>
              <a-table-column title="当前工序" :width="180"><template #cell="{ record }"><span>{{ record.currentStepName || '-' }}</span></template></a-table-column>
              <a-table-column title="班组" :width="120"><template #cell="{ record }"><span>{{ record.teamName || '-' }}</span></template></a-table-column>
              <a-table-column title="状态" :width="110" align="center"><template #cell="{ record }"><a-tag size="small" :color="bundleStatusColor(record.status)">{{ bundleStatusLabel(record.status) }}</a-tag></template></a-table-column>
              <a-table-column title="操作" :width="100" align="center" fixed="right">
                <template #cell="{ record }">
                  <a-button type="text" size="small" @click="openTraceFor(record.bundleNo)">追溯</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>

      <!-- ==================== 扎单追溯 ==================== -->
      <div v-show="activeTab === 'trace'" class="tab-panel">
        <div class="filter-bar">
          <a-input v-model="traceNo" placeholder="输入或扫描扎号" allow-clear style="width: 280px" @press-enter="doTrace" />
          <a-button type="primary" @click="doTrace"><template #icon><icon-search /></template>查询</a-button>
        </div>
        <div class="trace-panel">
          <a-timeline v-if="traceRows.length">
            <a-timeline-item v-for="(row, idx) in traceRows" :key="row.id">
              <div class="trace-item">
                <span class="trace-seq">{{ idx + 1 }}</span>
                <span class="trace-action">{{ row.actionLabel }}</span>
                <span class="trace-step">{{ row.stepName || '-' }}</span>
                <span class="trace-meta">{{ formatQty(row.qty) }} 件 · {{ row.operatorName || '-' }} · {{ formatTime(row.occurredTime) }}</span>
              </div>
            </a-timeline-item>
          </a-timeline>
          <a-empty v-else description="输入扎号查询流转轨迹" />
        </div>
      </div>
    </div>

    <template #footer>
      <a-pagination
        v-if="activeTab === 'pending'"
        :total="pendingTotal"
        :current="pendingQuery.page"
        :page-size="pendingQuery.size"
        :page-size-options="[10, 20, 50, 100]"
        show-total
        show-page-size
        show-jumper
        @change="handlePendingPageChange"
        @page-size-change="handlePendingPageSizeChange"
      />
      <a-pagination
        v-else-if="activeTab === 'ledger'"
        :total="batchTotal"
        :current="batchQuery.page"
        :page-size="batchQuery.size"
        :page-size-options="[10, 20, 50, 100]"
        show-total
        show-page-size
        show-jumper
        @change="handleBatchPageChange"
        @page-size-change="handleBatchPageSizeChange"
      />
      <a-pagination
        v-else-if="activeTab === 'flow'"
        :total="flowPagination.total"
        :current="flowPagination.current"
        :page-size="flowPagination.pageSize"
        :page-size-options="[10, 20, 50]"
        show-total
        show-page-size
        show-jumper
        @change="handleFlowPageChange"
        @page-size-change="handleFlowPageSizeChange"
      />
      <a-pagination
        v-else-if="activeTab === 'issue'"
        :total="issuePagination.total"
        :current="issuePagination.current"
        :page-size="issuePagination.pageSize"
        :page-size-options="[10, 20, 50, 100]"
        show-total
        show-page-size
        show-jumper
        @change="handleIssuePageChange"
        @page-size-change="handleIssuePageSizeChange"
      />
      <a-pagination
        v-else-if="activeTab === 'board'"
        :total="boardPagination.total"
        :current="boardPagination.current"
        :page-size="boardPagination.pageSize"
        :page-size-options="[10, 20, 50, 100]"
        show-total
        show-page-size
        show-jumper
        @change="handleBoardPageChange"
        @page-size-change="handleBoardPageSizeChange"
      />
    </template>
  </PageLayout>

  <!-- ==================== 分包弹窗 ==================== -->
  <a-modal
    v-model:visible="splitVisible"
    title="裁片分包"
    width="min(1160px, 96vw)"
    :footer="false"
    :mask-closable="false"
    unmount-on-close
  >
    <div v-if="splitTarget" class="split-body">
      <div class="bed-info">
        <div class="bed-info-main">
          <span class="bed-info-title mono">{{ splitTarget.cutPlanNo }}</span>
          <a-tag size="small" color="arcoblue">床次 {{ splitTarget.bedNo }}</a-tag>
          <span class="bed-info-product">{{ splitTarget.productName || '-' }} · {{ splitTarget.productNumber }}</span>
        </div>
        <div class="bed-info-stats">
          <span>计划 <b>{{ formatQty(splitTarget.planQty) }}</b></span>
          <span>已报工 <b>{{ formatQty(splitTarget.reportedQty) }}</b></span>
          <span>已分包 <b>{{ formatQty(splitTarget.bundledQty) }}</b></span>
          <span>待分包 <b class="accent">{{ formatQty(splitTarget.remainingQty) }}</b></span>
        </div>
      </div>

      <div class="split-toolbar">
        <span class="split-label">每扎件数</span>
        <a-input-number v-model="defaultPerBundle" :min="1" :precision="0" style="width: 110px" />
        <a-button size="small" @click="applyDefaultPerBundle">应用到全部</a-button>
        <a-button size="small" @click="clearSplit">清空</a-button>
        <span class="split-total">
          合计 <b>{{ formatQty(splitTotalQty) }}</b> 件 / <b>{{ splitTotalBundles }}</b> 扎
        </span>
      </div>

      <a-textarea
        v-model="splitRemark"
        placeholder="备注（可选）"
        :max-length="200"
        show-word-limit
        :auto-size="{ minRows: 2, maxRows: 3 }"
      />

      <div class="section-hint">成套分包：一扎 = 颜色 + 尺码 + N 件整套裁片，按 (颜色,尺码) 已报工件数封顶。</div>

      <a-table
        :data="splitRows"
        :loading="splitLoading"
        :pagination="false"
        row-key="key"
        size="small"
        :scroll="{ x: 720 }"
      >
        <template #columns>
          <a-table-column title="颜色" :width="110" align="center">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="75" align="center">
            <template #cell="{ record }"><span class="mono">{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="已报工" :width="90" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.reportedQty) }}</span></template>
          </a-table-column>
          <a-table-column title="已分包" :width="95" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.bundledQty) }}</span></template>
          </a-table-column>
          <a-table-column title="待分包" :width="95" align="right">
            <template #cell="{ record }"><span class="cell-num accent">{{ formatQty(rowRemaining(record)) }}</span></template>
          </a-table-column>
          <a-table-column title="每扎件数 N" :width="120" align="center">
            <template #cell="{ record }">
              <a-input-number
                v-model="record.perBundle"
                :min="1"
                :max="Math.max(1, Number(rowRemaining(record)) || 1)"
                :precision="0"
                size="small"
                style="width: 96px"
              />
            </template>
          </a-table-column>
          <a-table-column title="本次分包" :width="95" align="right">
            <template #cell="{ record }"><span class="cell-num">{{ formatQty(rowSplitQty(record)) }}</span></template>
          </a-table-column>
          <a-table-column title="预计扎数" :width="85" align="center">
            <template #cell="{ record }"><span class="mono">{{ rowSplitCount(record) }}</span></template>
          </a-table-column>
        </template>
      </a-table>

      <div class="preview-head">
        <span>分包预览</span>
        <span class="section-hint">共 {{ splitTotalBundles }} 扎 / {{ formatQty(splitTotalQty) }} 件，生成后可立即打印</span>
      </div>

      <a-table
        :data="previewBundles"
        :pagination="false"
        row-key="key"
        size="small"
        :scroll="{ x: 420, y: 170 }"
      >
        <template #columns>
          <a-table-column title="序号" :width="64" align="center">
            <template #cell="{ record }"><span class="mono">{{ record.seq }}</span></template>
          </a-table-column>
          <a-table-column title="颜色" :width="110" align="center">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="80" align="center">
            <template #cell="{ record }"><span class="mono">{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="件数 N" :width="90" align="right">
            <template #cell="{ record }"><span class="cell-num">{{ formatQty(record.qty) }}</span></template>
          </a-table-column>
        </template>
      </a-table>

      <div class="split-footer">
        <a-button @click="splitVisible = false">取消</a-button>
        <a-button type="primary" :loading="submitting" @click="submitSplit(false)">确认生成</a-button>
        <a-button type="primary" status="success" :loading="submitting" @click="submitSplit(true)">
          生成并打印标签
        </a-button>
      </div>
    </div>
  </a-modal>

  <!-- ==================== 扎包明细 ==================== -->
  <a-modal
    v-model:visible="detailVisible"
    :title="`扎包明细 · ${detailTarget?.batchNo || ''}`"
    width="min(920px, 94vw)"
    :footer="false"
    unmount-on-close
  >
    <div class="detail-body">
      <div v-if="detailTarget" class="bed-info">
        <div class="bed-info-main">
          <span class="bed-info-title mono">{{ detailTarget.batchNo }}</span>
          <a-tag size="small" :color="statusMeta(detailTarget.status).color">
            {{ statusMeta(detailTarget.status).label }}
          </a-tag>
          <span class="bed-info-product">
            {{ detailTarget.cutPlanNo }} · 床次 {{ detailTarget.bedNo }} · {{ detailTarget.productName || '-' }}
          </span>
        </div>
        <div class="bed-info-stats">
          <span>扎数 <b>{{ detailTarget.bundleCount || 0 }}</b></span>
          <span>总件数 <b>{{ formatQty(detailTarget.totalQty) }}</b></span>
          <span>创建人 <b>{{ detailTarget.createdBy || '-' }}</b></span>
          <span>创建时间 <b>{{ formatTime(detailTarget.createdTime) }}</b></span>
        </div>
      </div>

      <a-table
        :data="detailRows"
        :loading="detailLoading"
        :pagination="false"
        row-key="id"
        size="small"
        :scroll="{ x: 620, y: 320 }"
      >
        <template #columns>
          <a-table-column title="序号" :width="64" align="center">
            <template #cell="{ rowIndex }"><span class="mono text-muted">{{ rowIndex + 1 }}</span></template>
          </a-table-column>
          <a-table-column title="扎号" :width="190">
            <template #cell="{ record }"><span class="mono bold">{{ record.bundleNo }}</span></template>
          </a-table-column>
          <a-table-column title="颜色" :width="130" align="center">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="80" align="center">
            <template #cell="{ record }"><span class="mono">{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="件数 N" :width="90" align="right">
            <template #cell="{ record }"><span class="cell-num">{{ formatQty(record.qty) }}</span></template>
          </a-table-column>
          <a-table-column title="状态" :width="90" align="center">
            <template #cell="{ record }">
              <a-tag :color="statusMeta(record.status).color" size="small">
                {{ statusMeta(record.status).label }}
              </a-tag>
            </template>
          </a-table-column>
        </template>
      </a-table>

      <div class="split-footer">
        <a-button @click="detailVisible = false">关闭</a-button>
        <a-button
          type="primary"
          :loading="detailPrinting"
          :disabled="!detailRows.length"
          @click="printDetails()"
        >打印本批标签</a-button>
      </div>
    </div>
  </a-modal>

  <!-- ==================== 作废 ==================== -->
  <a-modal
    v-model:visible="voidVisible"
    title="作废分包批次"
    :on-before-ok="submitVoid"
    :ok-loading="voidSaving"
    :mask-closable="false"
    width="460px"
    unmount-on-close
  >
    <div class="void-body">
      <div class="void-tip">
        批次 <b class="mono">{{ voidTarget?.batchNo }}</b>，共
        <b>{{ voidTarget?.bundleCount || 0 }}</b> 扎 / <b>{{ formatQty(voidTarget?.totalQty) }}</b> 件。
        作废后批次下所有扎包一并作废且不可恢复，该床次待分包数量会相应增加。
      </div>
      <a-textarea
        v-model="voidReason"
        placeholder="作废原因（可选）"
        :max-length="200"
        show-word-limit
        :auto-size="{ minRows: 3, maxRows: 4 }"
      />
    </div>
  </a-modal>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { Message } from '@arco-design/web-vue'
import { IconQuestionCircle, IconRefresh, IconSearch } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import { printBundleLabels } from '@/utils/bundleLabel'
import {
  createBundles,
  fetchBatchDetails,
  fetchBatches,
  fetchBedBundleSummary,
  fetchPendingBeds,
  voidBatch
} from '@/api/bundle'
import {
  fetchSewFlows,
  fetchSewFlowSummary,
  fetchSewBoard,
  fetchSewTrace,
  fetchSewIssuable,
  sewIssue
} from '@/api/sew'
import { fetchTeams } from '@/api/team'
import { enumLabel, enumTone } from '@/utils/enums'

const activeTab = ref('pending')

const LABEL_PRINT_KEY = 'ybb:bundle-label-print'

// -------------------- 发扎管理 --------------------
const issueQuery = reactive({ productNumber: '' })
const issueLoading = ref(false)
const issueSaving = ref(false)
const issuableRows = ref([])
const selectedIssueIds = ref([])
const issueTeamId = ref(null)
const teamOptions = ref([])
const issuePagination = reactive({ current: 1, pageSize: 10, total: 0 })

// -------------------- 流转台账 --------------------
const flowView = ref('summary') // summary-按扎聚合 | detail-动作流水
const flowQuery = reactive({ keyword: '', stepCode: '', dateRange: [] })
const flowLoading = ref(false)
const flowRows = ref([])
const flowPagination = reactive({ current: 1, pageSize: 10, total: 0 })

// -------------------- 在制看板 --------------------
const boardQuery = reactive({ productNumber: '', stepCode: '' })
const boardLoading = ref(false)
const boardRows = ref([])
const boardPagination = reactive({ current: 1, pageSize: 10, total: 0 })

// -------------------- 扎单追溯 --------------------
const traceNo = ref('')
const traceRows = ref([])

// -------------------- 待分包床次 --------------------
const pendingRows = ref([])
const pendingLoading = ref(false)
const pendingTotal = ref(0)
const pendingQuery = reactive({ page: 1, size: 10, keyword: '', includeFinished: false })
const pendingWrap = ref(null)
const pendingHeight = ref(400)

async function loadPending() {
  pendingLoading.value = true
  try {
    const data = await fetchPendingBeds({
      page: pendingQuery.page,
      size: pendingQuery.size,
      keyword: pendingQuery.keyword || undefined,
      includeFinished: pendingQuery.includeFinished || undefined
    })
    pendingRows.value = data?.records || []
    pendingTotal.value = data?.total || 0
  } catch (e) {
    Message.error(e.message)
  } finally {
    pendingLoading.value = false
  }
}

function searchPending() {
  pendingQuery.page = 1
  loadPending()
}

function resetPendingFilter() {
  pendingQuery.keyword = ''
  pendingQuery.includeFinished = false
  pendingQuery.page = 1
  loadPending()
}

function handlePendingPageChange(page) {
  pendingQuery.page = page
  loadPending()
}

function handlePendingPageSizeChange(size) {
  pendingQuery.size = size
  pendingQuery.page = 1
  loadPending()
}

// -------------------- 分包台账（批次） --------------------
const batchRows = ref([])
const batchLoading = ref(false)
const batchTotal = ref(0)
const batchQuery = reactive({
  page: 1,
  size: 10,
  keyword: '',
  status: undefined,
  dateRange: []
})
const ledgerWrap = ref(null)
const ledgerHeight = ref(400)
const issueWrap = ref(null)
const issueHeight = ref(400)
const flowWrap = ref(null)
const flowHeight = ref(400)
const boardWrap = ref(null)
const boardHeight = ref(400)

async function loadBatches() {
  batchLoading.value = true
  try {
    const [startDate, endDate] = batchQuery.dateRange || []
    const data = await fetchBatches({
      page: batchQuery.page,
      size: batchQuery.size,
      keyword: batchQuery.keyword || undefined,
      status: batchQuery.status || undefined,
      startDate: startDate || undefined,
      endDate: endDate || undefined
    })
    batchRows.value = data?.records || []
    batchTotal.value = data?.total || 0
  } catch (e) {
    Message.error(e.message)
  } finally {
    batchLoading.value = false
  }
}

function searchBatches() {
  batchQuery.page = 1
  loadBatches()
}

function resetBatchFilter() {
  batchQuery.keyword = ''
  batchQuery.status = undefined
  batchQuery.dateRange = []
  batchQuery.page = 1
  loadBatches()
}

function handleBatchPageChange(page) {
  batchQuery.page = page
  loadBatches()
}

function handleBatchPageSizeChange(size) {
  batchQuery.size = size
  batchQuery.page = 1
  loadBatches()
}

// -------------------- 分包弹窗（成套分包） --------------------
const splitVisible = ref(false)
const splitLoading = ref(false)
const splitTarget = ref(null)
const splitRows = ref([])
const splitRemark = ref('')
const defaultPerBundle = ref(20)
const submitting = ref(false)
let splitRowSeq = 0

function nextRowKey() {
  splitRowSeq += 1
  return `size-${splitRowSeq}`
}

async function openSplit(record) {
  splitTarget.value = record
  splitRows.value = []
  splitRemark.value = ''
  splitVisible.value = true
  splitLoading.value = true
  try {
    const rows = await fetchBedBundleSummary({ cutPlanId: record.cutPlanId, bedId: record.bedId })
    splitRows.value = (rows || [])
      .filter((row) => Number(row.reportedQty) > 0)
      .map((row) => ({
        ...row,
        key: nextRowKey(),
        perBundle: defaultPerBundle.value
      }))
  } catch (e) {
    Message.error(e.message)
    splitVisible.value = false
  } finally {
    splitLoading.value = false
  }
}

function round2(value) {
  return Math.round((Number(value) || 0) * 100) / 100
}

function rowRemaining(row) {
  const reported = round2(row.reportedQty)
  const bundled = round2(row.bundledQty)
  return Math.max(0, round2(reported - bundled))
}

function splitQtyList(row) {
  const remaining = rowRemaining(row)
  const per = Math.floor(Number(row.perBundle) || 0)
  if (remaining <= 0 || per <= 0) return []
  const count = Math.ceil(remaining / per)
  const list = []
  let left = remaining
  for (let i = 0; i < count; i += 1) {
    const qty = i === count - 1 ? round2(left) : Math.min(per, round2(left))
    if (qty > 0) list.push(qty)
    left = round2(left - qty)
  }
  return list
}

function rowSplitQty(row) {
  return splitQtyList(row).reduce((sum, qty) => sum + qty, 0)
}

function rowSplitCount(row) {
  return splitQtyList(row).length
}

function applyDefaultPerBundle() {
  splitRows.value.forEach((row) => {
    row.perBundle = defaultPerBundle.value
  })
}

function clearSplit() {
  splitRows.value.forEach((row) => {
    row.perBundle = 0
  })
}

const previewBundles = computed(() => {
  const list = []
  let seq = 0
  splitRows.value.forEach((row) => {
    splitQtyList(row).forEach((qty) => {
      seq += 1
      list.push({
        key: `${row.key}-${seq}`,
        seq,
        cutPlanSizeId: row.cutPlanSizeId,
        colorName: row.colorName,
        sizeCode: row.sizeCode,
        qty
      })
    })
  })
  return list
})

const splitTotalQty = computed(() =>
  round2(previewBundles.value.reduce((sum, item) => sum + Number(item.qty || 0), 0))
)

const splitTotalBundles = computed(() => previewBundles.value.length)

async function submitSplit(print) {
  if (!previewBundles.value.length) {
    Message.warning('请先设置每扎件数，生成分包预览')
    return
  }
  const overRow = splitRows.value.find((row) => rowSplitQty(row) > rowRemaining(row))
  if (overRow) {
    Message.warning(
      `颜色 ${overRow.colorName || '-'} 尺码 ${overRow.sizeCode || '-'} 本次分包超过待分包数量`
    )
    return
  }
  submitting.value = true
  try {
    const created = await createBundles({
      cutPlanId: splitTarget.value.cutPlanId,
      bedId: splitTarget.value.bedId,
      remark: splitRemark.value || undefined,
      bundles: previewBundles.value.map((item) => ({
        cutPlanSizeId: item.cutPlanSizeId,
        qty: item.qty
      }))
    })
    Message.success(`已生成 ${created?.bundleCount || 0} 扎，共 ${formatQty(created?.totalQty)} 件`)
    splitVisible.value = false
    await Promise.all([loadPending(), loadBatches()])
    if (print && created?.details?.length) {
      try {
        await printBundleLabels(created.details)
      } catch (e) {
        Message.error(e.message)
      }
    }
  } catch (e) {
    Message.error(e.message)
  } finally {
    submitting.value = false
  }
}

// -------------------- 明细 / 打印 --------------------
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailPrinting = ref(false)
const detailTarget = ref(null)
const detailRows = ref([])
const printingId = ref(null)

async function openDetails(record) {
  detailTarget.value = record
  detailRows.value = []
  detailVisible.value = true
  detailLoading.value = true
  try {
    detailRows.value = (await fetchBatchDetails(record.id)) || []
  } catch (e) {
    Message.error(e.message)
  } finally {
    detailLoading.value = false
  }
}

async function printDetails() {
  const valid = detailRows.value.filter((item) => item.status !== 'VOID')
  if (!valid.length) {
    Message.warning('该批次没有可打印的扎包')
    return
  }
  detailPrinting.value = true
  try {
    await printBundleLabels(valid)
  } catch (e) {
    Message.error(e.message)
  } finally {
    detailPrinting.value = false
  }
}

async function printBatch(record) {
  printingId.value = record.id
  // 先在点击同步阶段开窗，避免异步取数后弹窗被浏览器拦截
  const win = window.open('', '_blank')
  if (!win) {
    printingId.value = null
    Message.error('新标签页被浏览器拦截，请允许弹出窗口后重试')
    return
  }
  try {
    const rows = (await fetchBatchDetails(record.id)) || []
    const valid = rows.filter((item) => item.status !== 'VOID')
    if (!valid.length) {
      win.close()
      Message.warning('该批次没有可打印的扎包')
      return
    }
    localStorage.setItem(LABEL_PRINT_KEY, JSON.stringify({
      batchNo: record.batchNo,
      bundles: valid
    }))
    win.location.href = `${window.location.origin}/print/bundle-labels`
  } catch (e) {
    win.close()
    Message.error(e.message)
  } finally {
    printingId.value = null
  }
}

// -------------------- 作废 --------------------
const voidVisible = ref(false)
const voidSaving = ref(false)
const voidTarget = ref(null)
const voidReason = ref('')

function openVoid(record) {
  voidTarget.value = record
  voidReason.value = ''
  voidVisible.value = true
}

async function submitVoid() {
  if (!voidTarget.value) return false
  voidSaving.value = true
  try {
    await voidBatch(voidTarget.value.id, voidReason.value || undefined)
    Message.success('分包批次已作废')
    voidVisible.value = false
    await Promise.all([loadPending(), loadBatches()])
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    voidSaving.value = false
  }
}

// -------------------- 发扎管理 --------------------
async function loadTeams() {
  if (teamOptions.value.length) return
  try {
    const data = await fetchTeams({ page: 1, size: 100 })
    const list = data?.records || data || []
    teamOptions.value = list.map((t) => ({ label: t.teamName, value: t.id }))
  } catch (e) {
    // 班组加载失败不阻塞
  }
}

async function loadIssuable() {
  issueLoading.value = true
  try {
    const data = await fetchSewIssuable({
      page: issuePagination.current,
      size: issuePagination.pageSize,
      productNumber: issueQuery.productNumber || undefined
    })
    issuableRows.value = data?.records || []
    issuePagination.total = data?.total || 0
    selectedIssueIds.value = []
  } catch (e) {
    Message.error('加载待发扎列表失败: ' + (e.message || '网络异常'))
  } finally {
    issueLoading.value = false
  }
}

function searchIssuable() {
  issuePagination.current = 1
  loadIssuable()
}

function handleIssuePageChange(page) {
  issuePagination.current = page
  loadIssuable()
}
function handleIssuePageSizeChange(size) {
  issuePagination.pageSize = size
  issuePagination.current = 1
  loadIssuable()
}

function toggleOne(bundleId, checked) {
  const ids = new Set(selectedIssueIds.value)
  if (checked) ids.add(bundleId)
  else ids.delete(bundleId)
  selectedIssueIds.value = Array.from(ids)
}

const allCurrentPageSelected = computed(() =>
  issuableRows.value.length > 0 && issuableRows.value.every((r) => selectedIssueIds.value.includes(r.bundleId))
)

function toggleSelectCurrentPage(checked) {
  const ids = new Set(selectedIssueIds.value)
  issuableRows.value.forEach((r) => {
    if (checked) ids.add(r.bundleId)
    else ids.delete(r.bundleId)
  })
  selectedIssueIds.value = Array.from(ids)
}

async function doIssue() {
  if (!selectedIssueIds.value.length) {
    Message.warning('请选择要发扎的扎包')
    return
  }
  if (!issueTeamId.value) {
    Message.warning('请选择接收班组')
    return
  }
  const team = teamOptions.value.find((t) => t.value === issueTeamId.value)
  issueSaving.value = true
  try {
    const result = await sewIssue({
      bundleIds: selectedIssueIds.value,
      teamId: issueTeamId.value,
      teamName: team?.label || ''
    })
    Message.success(`发扎成功 ${result?.issuedCount || 0} 扎${result?.skippedCount ? `，跳过 ${result.skippedCount} 扎` : ''}`)
    await loadIssuable()
  } catch (e) {
    Message.error('发扎失败: ' + (e.message || '网络异常'))
  } finally {
    issueSaving.value = false
  }
}

// -------------------- 流转台账 / 在制看板 / 追溯 --------------------
async function loadFlows() {
  flowLoading.value = true
  try {
    const [startDate, endDate] = flowQuery.dateRange || []
    const params = {
      page: flowPagination.current,
      size: flowPagination.pageSize,
      keyword: flowQuery.keyword || undefined,
      stepCode: flowQuery.stepCode || undefined,
      startDate: startDate || undefined,
      endDate: endDate || undefined
    }
    const data = flowView.value === 'summary'
      ? await fetchSewFlowSummary(params)
      : await fetchSewFlows(params)
    flowRows.value = data?.records || []
    flowPagination.total = data?.total || 0
  } catch (e) {
    Message.error('加载流转台账失败: ' + (e.message || '网络异常'))
  } finally {
    flowLoading.value = false
  }
}

function handleFlowViewChange() {
  flowPagination.current = 1
  loadFlows()
}

function handleFlowPageChange(page) {
  flowPagination.current = page
  loadFlows()
}
function handleFlowPageSizeChange(size) {
  flowPagination.pageSize = size
  flowPagination.current = 1
  loadFlows()
}

async function loadBoard() {
  boardLoading.value = true
  try {
    const data = await fetchSewBoard({
      page: boardPagination.current,
      size: boardPagination.pageSize,
      productNumber: boardQuery.productNumber || undefined,
      stepCode: boardQuery.stepCode || undefined
    })
    boardRows.value = data?.records || []
    boardPagination.total = data?.total || 0
  } catch (e) {
    Message.error('加载在制看板失败: ' + (e.message || '网络异常'))
  } finally {
    boardLoading.value = false
  }
}

function searchBoard() {
  boardPagination.current = 1
  loadBoard()
}

function handleBoardPageChange(page) {
  boardPagination.current = page
  loadBoard()
}
function handleBoardPageSizeChange(size) {
  boardPagination.pageSize = size
  boardPagination.current = 1
  loadBoard()
}

async function doTrace() {
  const no = String(traceNo.value || '').trim()
  if (!no) {
    Message.warning('请输入扎号')
    return
  }
  try {
    traceRows.value = await fetchSewTrace(no) || []
    if (!traceRows.value.length) Message.info('该扎号暂无流转记录')
  } catch (e) {
    Message.error('追溯失败: ' + (e.message || '网络异常'))
  }
}

function openTraceFor(bundleNo) {
  activeTab.value = 'trace'
  traceNo.value = bundleNo
  nextTick(() => doTrace())
}

function bundleStatusLabel(status) {
  return enumLabel('bundleStatus', status)
}

function bundleStatusColor(status) {
  return enumTone('bundleStatus', status)
}

function flowActionColor(action) {
  return {
    ISSUE: 'orange', REPORT: 'arcoblue', QC: 'green', VOID: 'red',
    OUTSOURCE_SEND: 'purple', OUTSOURCE_RETURN: 'blue', OUTSOURCE_INSPECT: 'cyan',
    OUTSOURCE_RESEND: 'magenta', OUTSOURCE_CANCEL: 'gray', OUTSOURCE_CLOSE: 'gray'
  }[action] || 'gray'
}

// -------------------- 展示辅助 --------------------
function seqNo(page, size, rowIndex) {
  return (Number(page) - 1) * Number(size) + Number(rowIndex) + 1
}

function statusMeta(status) {
  if (status === 'VOID') return { label: '已作废', color: 'gray' }
  return { label: '正常', color: 'green' }
}

function bundlePercent(record) {
  const reported = Number(record.reportedQty) || 0
  const bundled = Number(record.bundledQty) || 0
  if (reported <= 0) return 0
  return Math.min(100, Math.round((bundled / reported) * 100))
}

function formatQty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatDate(value) {
  if (!value) return '-'
  return String(value).slice(0, 10)
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

// -------------------- 刷新 / 尺寸 --------------------
function refreshAll() {
  loadPending()
  loadBatches()
  loadCurrentTab()
}

function loadCurrentTab() {
  const tab = activeTab.value
  if (tab === 'issue') { loadTeams(); loadIssuable() }
  else if (tab === 'flow') loadFlows()
  else if (tab === 'board') loadBoard()
}

let resizeObserver = null

function measure(el, target) {
  if (el && el.clientHeight > 0) {
    target.value = Math.max(140, el.clientHeight - 2)
  }
}

function measureAll() {
  measure(pendingWrap.value, pendingHeight)
  measure(ledgerWrap.value, ledgerHeight)
  measure(issueWrap.value, issueHeight)
  measure(flowWrap.value, flowHeight)
  measure(boardWrap.value, boardHeight)
}

onMounted(() => {
  loadPending()
  loadBatches()
  nextTick(() => {
    measureAll()
    resizeObserver = new ResizeObserver(() => measureAll())
    ;[pendingWrap.value, ledgerWrap.value, issueWrap.value, flowWrap.value, boardWrap.value].forEach((el) => {
      if (el) resizeObserver.observe(el)
    })
  })
})

watch(activeTab, () => {
  nextTick(measureAll)
  loadCurrentTab()
})

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
})
</script>

<style scoped>
.page-tabs {
  flex: 1;
  min-width: 0;
}

.page-tabs :deep(.arco-tabs-header) {
  margin-bottom: 0;
  height: 34px;
}

/* 页签仅作为导航使用，隐藏空的内容容器，避免占用表格高度 */
.page-tabs :deep(.arco-tabs-content) {
  display: none;
}

:global(.page-body:has(> .page-content)) {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.page-content {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 12px 16px;
}

.tab-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.filter-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
}

.filter-hint {
  font-size: 12px;
  color: var(--color-text-3);
  margin-left: 4px;
}

.hint-icon {
  font-size: 15px;
  color: var(--color-text-3);
  cursor: help;
  margin-left: 4px;
}

.table-wrap {
  flex: 1;
  min-height: 160px;
  min-width: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* 表格铺满可用高度，让横向滚动条贴在分页栏上方 */
.table-wrap :deep(.arco-table),
.table-wrap :deep(.arco-table-container),
.table-wrap :deep(.arco-table-container > .arco-scrollbar) {
  height: 100%;
}

.table-wrap :deep(.arco-table-content) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.table-wrap :deep(.arco-table-content > .arco-scrollbar) {
  min-height: 0;
}

.table-wrap :deep(.arco-table-content > .arco-scrollbar:last-child) {
  flex: 1;
}

.table-wrap :deep(.arco-table-body) {
  height: 100% !important;
  min-height: 0 !important;
  max-height: none !important;
}

.stack-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.45;
}

.sub-text {
  font-size: 11px;
  color: var(--color-text-4);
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

.cell-num {
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-1);
}

.accent {
  color: rgb(var(--primary-6));
}

.progress-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.progress-cell :deep(.arco-progress) {
  flex: 1;
}

.progress-text {
  flex: none;
  width: 34px;
  text-align: right;
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 11px;
  color: var(--color-text-3);
}

.op-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  white-space: nowrap;
}

/* 分包弹窗 */
.split-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: calc(100vh - 220px);
  overflow-y: auto;
  padding-right: 6px;
  scrollbar-gutter: stable;
}

/* 子元素不参与压缩，空间不足时由弹窗滚动，避免备注/表格被压扁 */
.split-body > * {
  flex: none;
}

.split-body::-webkit-scrollbar {
  width: 8px;
}

.split-body::-webkit-scrollbar-thumb {
  background: var(--color-fill-4);
  border-radius: 4px;
}

.split-body::-webkit-scrollbar-track {
  background: transparent;
}

.detail-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.bed-info {
  border: 1px solid var(--color-neutral-3);
  border-radius: 8px;
  padding: 10px 14px;
  background: var(--color-fill-1);
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.bed-info-main {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.bed-info-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-text-1);
}

.bed-info-product {
  font-size: 12px;
  color: var(--color-text-2);
}

.bed-info-stats {
  display: flex;
  gap: 22px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--color-text-3);
}

.bed-info-stats b {
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 14px;
  color: var(--color-text-1);
}

.bed-info-stats b.accent {
  color: rgb(var(--primary-6));
}

.split-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.split-label {
  font-size: 12px;
  color: var(--color-text-3);
}

.split-total {
  margin-left: auto;
  font-size: 12px;
  color: var(--color-text-3);
}

.split-total b {
  color: rgb(var(--primary-6));
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 15px;
}

.preview-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
  padding-top: 4px;
}

.section-hint {
  font-weight: 400;
  font-size: 12px;
  color: var(--color-text-3);
}

.split-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 4px;
}

.void-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.void-tip {
  font-size: 13px;
  line-height: 1.7;
  color: var(--color-text-2);
}

.void-tip b {
  color: var(--color-text-1);
}

.issue-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}

.issue-selected {
  font-size: 13px;
  color: var(--color-text-2);
}

.issue-selected b {
  color: rgb(var(--primary-6));
  font-size: 15px;
}

.trace-seq {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 20px;
  height: 20px;
  padding: 0 5px;
  border-radius: 10px;
  background: rgb(var(--primary-1));
  color: rgb(var(--primary-6));
  font-size: 11px;
  font-weight: 700;
}

.trace-panel {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 8px;
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
}

.sub-text {
  font-style: normal;
  font-weight: 400;
}
</style>
