<template>
  <PageLayout>
    <template #toolbar>
      <a-tabs v-model:active-key="activeTab" type="line" class="page-tabs" @change="handleTabChange">
        <a-tab-pane key="tasks" title="生产任务" />
        <a-tab-pane key="schedules" title="排产单" />
      </a-tabs>
    </template>

    <div class="page-content">
      <!-- ==================== 生产任务（金蝶） ==================== -->
      <div v-show="activeTab === 'tasks'" class="tab-panel">
        <div class="filter-bar">
          <a-input
            v-model="taskQuery.keyword"
            placeholder="搜索任务单号"
            allow-clear
            style="width: 160px"
            @press-enter="searchTasks"
          >
            <template #prefix><icon-search /></template>
          </a-input>
          <a-select v-model="taskQuery.acceptStatus" placeholder="全部接受状态" allow-clear style="width: 105px">
            <a-option value="PENDING">待接受</a-option>
            <a-option value="ACCEPTED">已接受</a-option>
            <a-option value="REJECTED">已拒绝</a-option>
            <a-option value="CLOSED">已关闭</a-option>
          </a-select>
          <a-select v-model="taskQuery.billStatus" placeholder="全部单据状态" allow-clear style="width: 105px">
            <a-option value="C">已审核</a-option>
            <a-option value="Z">未审核</a-option>
            <a-option value="A">新增</a-option>
          </a-select>
          <a-button type="primary" @click="searchTasks">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-button @click="resetTaskFilter">
            <template #icon><icon-refresh /></template>重置
          </a-button>
          <div class="filter-right">
            <a-tooltip :content="`上次同步：${formatTime(syncStatus.lastSyncTime)}`" position="bottom">
              <span class="sync-tip">
                待接受 <b class="pending-count">{{ syncStatus.pendingCount || 0 }}</b> 条
              </span>
            </a-tooltip>
            <a-button type="primary" :loading="syncing" @click="handleSync('INCREMENTAL')">
              <template #icon><icon-sync /></template>同步任务
            </a-button>
          </div>
        </div>

        <div ref="taskTableWrap" class="table-wrap">
          <a-table
            :data="tasks"
            :loading="taskLoading"
            :pagination="false"
            row-key="id"
            :scroll="{ x: 2400, y: taskTableHeight }"
            :style="{ '--table-body-height': taskTableHeight + 'px' }"
          >
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (taskQuery.page - 1) * taskQuery.size + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="单据日期" :width="120">
                <template #cell="{ record }">
                  <span class="cell-date">{{ formatDate(record.billDate) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="任务单号" :width="185">
                <template #cell="{ record }">
                  <span class="mono bold">{{ record.billNo }}</span>
                </template>
              </a-table-column>
              <a-table-column title="商品编码" :width="150" ellipsis>
                <template #cell="{ record }">
                  <a-tooltip
                    :content="record.productCodes"
                    position="top"
                    :disabled="!record.productCodes || record.productCodes === '-'"
                  >
                    <span class="mono">{{ record.productCodes || '-' }}</span>
                  </a-tooltip>
                </template>
              </a-table-column>
              <a-table-column title="商品名称" :width="270" ellipsis>
                <template #cell="{ record }">
                  <a-tooltip :content="record.productSummary" position="top" :disabled="!record.productSummary">
                    <span class="product-text">{{ record.productSummary || '-' }}</span>
                  </a-tooltip>
                </template>
              </a-table-column>
              <a-table-column title="关联销售订单" :width="150" ellipsis>
                <template #cell="{ record }">
                  <a-tooltip v-if="record.saleOrderNo" :content="record.saleOrderNo" position="top">
                    <a-link class="sale-order-link" @click="openSaleOrder(record)">
                      {{ record.saleOrderNo }}
                    </a-link>
                  </a-tooltip>
                  <span v-else class="text-muted">-</span>
                </template>
              </a-table-column>
              <a-table-column title="任务数量" :width="110" align="right">
                <template #cell="{ record }">
                  <span class="mono bold">{{ formatQty(record.totalQty) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="已排数量" :width="110" align="right">
                <template #cell="{ record }">
                  <span :class="Number(record.scheduledQty) > 0 ? 'mono' : 'text-muted'">
                    {{ formatQty(record.scheduledQty) }}
                  </span>
                </template>
              </a-table-column>

              <a-table-column title="计划开工日期" :width="120">
                <template #cell="{ record }">
                  <span class="cell-date">{{ formatDate(record.planStartDate) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="计划完工日期" :width="120">
                <template #cell="{ record }">
                  <span class="cell-date">{{ formatDate(record.planEndDate) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="生产车间" :width="130" ellipsis>
                <template #cell="{ record }">
                  <span>{{ record.deptName || '-' }}</span>
                </template>
              </a-table-column>
              <a-table-column title="领料状态" :width="105" align="center">
                <template #cell="{ record }">
                  <a-tag :color="pickStatusMeta(record.pickStatus).color" size="small">
                    {{ pickStatusMeta(record.pickStatus).label }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="入库状态" :width="105" align="center">
                <template #cell="{ record }">
                  <a-tag :color="realIoStatusMeta(record.realIoStatus).color" size="small">
                    {{ realIoStatusMeta(record.realIoStatus).label }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="金蝶状态" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag :color="billStatusMeta(record).color" size="small">{{ billStatusMeta(record).label }}</a-tag>
                </template>
              </a-table-column>
              <a-table-column title="排产状态" :width="110" align="center">
                <template #cell="{ record }">
                  <a-tag :color="scheduleProgressMeta(record.scheduleProgress).color" size="small">
                    {{ scheduleProgressMeta(record.scheduleProgress).label }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="接受状态" :width="105" align="center">
                <template #cell="{ record }">
                  <a-tag :color="acceptStatusMeta(record.acceptStatus).color" size="small">
                    {{ acceptStatusMeta(record.acceptStatus).label }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="285" fixed="right">
                <template #cell="{ record }">
                  <div class="op-cell">
                    <a-button type="text" size="small" @click="openTaskDetail(record)">查看任务</a-button>
                    <template v-if="record.acceptStatus === 'ACCEPTED'">
                      <a-button
                        v-if="record.scheduleId"
                        type="text"
                        size="small"
                        @click="openScheduleDetailById(record.scheduleId)"
                      >
                        查看排产
                      </a-button>
                      <a-button
                        v-if="record.scheduleProgress !== 'ALL'"
                        type="text"
                        size="small"
                        @click="openScheduleCreate(record)"
                      >
                        {{ Number(record.scheduledQty) > 0 ? '继续排产' : '排产' }}
                      </a-button>
                      <a-dropdown
                        v-if="canCloseTask(record)"
                        trigger="click"
                        @select="(key) => handleTaskMore(record, key)"
                      >
                        <a-button type="text" size="small">
                          更多<icon-down class="dropdown-arrow" />
                        </a-button>
                        <template #content>
                          <a-doption value="closeTask">
                            <span class="op-item"><icon-stop />关闭任务</span>
                          </a-doption>
                        </template>
                      </a-dropdown>
                    </template>
                    <template v-else>
                      <a-popconfirm
                        v-if="record.acceptStatus !== 'CLOSED'"
                        content="确认接受该生产任务单？接受后可进行排产"
                        @ok="handleAccept(record)"
                      >
                        <a-button type="text" size="small">
                          {{ record.acceptStatus === 'REJECTED' ? '重新接受' : '接受' }}
                        </a-button>
                      </a-popconfirm>
                      <a-button
                        v-else-if="canReAccept(record)"
                        type="text"
                        size="small"
                        @click="handleAccept(record)"
                      >
                        重新接受
                      </a-button>
                      <a-button
                        v-if="record.acceptStatus !== 'CLOSED'"
                        type="text"
                        size="small"
                        status="danger"
                        @click="openReject(record)"
                      >
                        拒绝
                      </a-button>
                    </template>
                  </div>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>

      <!-- ==================== 排产单 ==================== -->
      <div v-show="activeTab === 'schedules'" class="tab-panel">
        <div class="filter-bar">
          <a-input
            v-model="scheduleQuery.keyword"
            placeholder="搜索排产单号 / 任务单号"
            allow-clear
            style="width: 240px"
            @press-enter="searchSchedules"
          >
            <template #prefix><icon-search /></template>
          </a-input>
          <a-select v-model="scheduleQuery.status" placeholder="全部状态" allow-clear style="width: 140px">
            <a-option value="DRAFT">草稿</a-option>
            <a-option value="AUDITED">已审核</a-option>
            <a-option value="IN_PROD">生产中</a-option>
            <a-option value="PAUSED">已暂停</a-option>
            <a-option value="FINISHED">已完工</a-option>
            <a-option value="CLOSED">已关闭</a-option>
          </a-select>
          <a-button type="primary" @click="searchSchedules">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-button @click="resetScheduleFilter">
            <template #icon><icon-refresh /></template>重置
          </a-button>
        </div>

        <div ref="scheduleTableWrap" class="table-wrap">
          <a-table
            :data="schedules"
            :loading="scheduleLoading"
            :pagination="false"
            row-key="id"
            :scroll="{ x: 2565, y: scheduleTableHeight }"
            :style="{ '--table-body-height': scheduleTableHeight + 'px' }"
          >
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (scheduleQuery.page - 1) * scheduleQuery.size + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="单据日期" :width="120">
                <template #cell="{ record }">
                  <span class="cell-date">{{ formatDate(record.createdTime) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="排产单号" :width="180">
                <template #cell="{ record }">
                  <span class="mono bold">{{ record.scheduleNo }}</span>
                </template>
              </a-table-column>
              <a-table-column title="关联任务单" :width="160">
                <template #cell="{ record }">
                  <span class="mono">{{ record.taskBillNo }}</span>
                </template>
              </a-table-column>
              <a-table-column title="商品" :width="250" ellipsis>
                <template #cell="{ record }">
                  <a-tooltip :content="record.productSummary" position="top" :disabled="!record.productSummary">
                    <span class="product-text">{{ record.productSummary || '-' }}</span>
                  </a-tooltip>
                </template>
              </a-table-column>
              <a-table-column title="排产 / 任务数量" :width="150" align="right">
                <template #cell="{ record }">
                  <span class="cell-num">{{ formatQty(record.totalPlanQty) }}</span>
                  <span class="cell-sep"> / {{ formatQty(record.taskTotalQty) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="成品进度" :width="180">
                <template #cell="{ record }">
                  <a-link @click="openSectionProgress(record.id)">
                    <div class="finish-progress-cell">
                      <div class="finish-progress-track">
                        <div class="finish-progress-bar" :style="{ width: finishPercent(record) + '%', background: finishPercent(record) >= 100 ? 'rgb(var(--success-6))' : undefined }"></div>
                      </div>
                      <span class="finish-progress-text">
                        {{ finishPercent(record) }}% · 成品 {{ formatQty(record.finishedQty) }} / {{ formatQty(record.totalPlanQty) }} 件
                      </span>
                    </div>
                  </a-link>
                </template>
              </a-table-column>
              <a-table-column
                v-for="col in sectionColumns"
                :key="col.code"
                :title="col.title"
                :width="148"
              >
                <template #cell="{ record }">
                  <a-link @click="openSectionProgress(record.id, col.code)">
                    <div class="finish-progress-cell">
                      <div class="finish-progress-track">
                        <div
                          class="finish-progress-bar"
                          :style="{
                            width: sectionPercent(record, col.code) + '%',
                            background: sectionPercent(record, col.code) >= 100 ? 'rgb(var(--success-6))' : undefined
                          }"
                        ></div>
                      </div>
                      <span class="finish-progress-text">
                        {{ sectionPercent(record, col.code) }}% · {{ formatQty(sectionQty(record, col.code)) }} / {{ formatQty(record.totalPlanQty) }}
                      </span>
                    </div>
                  </a-link>
                </template>
              </a-table-column>
              <a-table-column title="委外进度" :width="180">
                <template #cell="{ record }">
                  <a-link>
                    <div class="finish-progress-cell">
                      <div class="finish-progress-track">
                        <div
                          class="finish-progress-bar"
                          :style="{
                            width: outsourcePercent(record) + '%',
                            background: outsourcePercent(record) >= 100 ? 'rgb(var(--success-6))' : undefined
                          }"
                        ></div>
                      </div>
                      <span class="finish-progress-text">
                        <template v-if="record.outsourceStatus === 'NOT_STARTED'">未开启</template>
                        <template v-else>{{ outsourcePercent(record) }}% · {{ formatQty(record.outsourceReturnQty) }} / {{ formatQty(record.outsourceDispatchQty) }}</template>
                      </span>
                    </div>
                  </a-link>
                </template>
              </a-table-column>
              <a-table-column title="计划工期" :width="185">
                <template #cell="{ record }">
                  <span class="cell-date">{{ formatDate(record.planStartDate) }} ~ {{ formatDate(record.planEndDate) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="交期" :width="115">
                <template #cell="{ record }">
                  <span class="cell-date strong">{{ formatDate(record.deliveryDate) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="状态" :width="100" align="center">
                <template #cell="{ record }">
                  <a-tag :color="scheduleStatusMeta(record.status).color" size="small">
                    {{ scheduleStatusMeta(record.status).label }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="创建人" :width="110" align="center">
                <template #cell="{ record }">
                  <span class="text-muted">{{ record.createdBy || '-' }}</span>
                </template>
              </a-table-column>
              <a-table-column title="备注" :width="110" align="center">
                <template #cell="{ record }">
                  <a-link @click="openScheduleRemark(record)">
                    {{ Number(record.remarkCount || 0) > 0 ? `${record.remarkCount} 条` : '添加' }}
                  </a-link>
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="235" fixed="right">
                <template #cell="{ record }">
                  <div class="op-cell">
                    <a-button type="text" size="small" @click="openScheduleDetailById(record.id)">查看</a-button>
                    <a-button
                      v-if="record.status === 'DRAFT'"
                      type="text"
                      size="small"
                      @click="openScheduleEdit(record)"
                    >
                      编辑
                    </a-button>
                    <a-button
                      v-if="['AUDITED', 'PAUSED'].includes(record.status)"
                      type="text"
                      size="small"
                      @click="handleStartSchedule(record)"
                    >
                      开工
                    </a-button>
                    <a-button
                      v-if="record.status === 'IN_PROD'"
                      type="text"
                      size="small"
                      @click="handlePauseSchedule(record)"
                    >
                      暂停
                    </a-button>
                    <a-button
                      v-if="record.status === 'IN_PROD'"
                      type="text"
                      size="small"
                      @click="handleFinishSchedule(record)"
                    >
                      完工
                    </a-button>
                    <a-dropdown
                      v-if="['DRAFT', 'AUDITED', 'IN_PROD', 'PAUSED'].includes(record.status)"
                      trigger="click"
                      @select="(key) => handleScheduleMore(record, key)"
                    >
                      <a-button type="text" size="small">
                        更多<icon-down class="dropdown-arrow" />
                      </a-button>
                      <template #content>
                        <a-doption v-if="record.status === 'DRAFT'" value="audit">
                          <span class="op-item"><icon-check />审核</span>
                        </a-doption>
                        <a-doption v-if="record.status === 'AUDITED'" value="unaudit">
                          <span class="op-item"><icon-undo />弃审</span>
                        </a-doption>
                        <a-doption v-if="record.status === 'DRAFT'" value="delete">
                          <span class="op-item"><icon-delete />删除</span>
                        </a-doption>
                        <a-doption v-if="record.status !== 'DRAFT'" value="close">
                          <span class="op-item"><icon-stop />关闭</span>
                        </a-doption>
                      </template>
                    </a-dropdown>
                  </div>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>
    </div>

    <template #footer>
      <a-pagination
        v-if="activeTab === 'tasks'"
        :total="taskTotal"
        :current="taskQuery.page"
        :page-size="taskQuery.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handleTaskPageChange"
        @page-size-change="handleTaskPageSizeChange"
      />
      <a-pagination
        v-else
        :total="scheduleTotal"
        :current="scheduleQuery.page"
        :page-size="scheduleQuery.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handleSchedulePageChange"
        @page-size-change="handleSchedulePageSizeChange"
      />
    </template>
  </PageLayout>

  <!-- 任务单详情 -->
  <a-drawer v-model:visible="taskDetailVisible" title="生产任务单详情" width="min(1280px, 94vw)" :footer="false" unmount-on-close>
    <div v-if="taskDetail" class="detail-body">
      <a-descriptions :column="3" bordered size="medium">
        <a-descriptions-item label="任务单号">{{ taskDetail.billNo }}</a-descriptions-item>
        <a-descriptions-item label="关联销售订单">
          <a-link v-if="taskDetail.saleOrderNo" @click="openSaleOrder(taskDetail)">
            {{ taskDetail.saleOrderNo }}
          </a-link>
          <span v-else class="text-muted">-</span>
        </a-descriptions-item>
        <a-descriptions-item label="单据日期">{{ formatDate(taskDetail.billDate) }}</a-descriptions-item>
        <a-descriptions-item label="接受状态">
          <a-tag :color="acceptStatusMeta(taskDetail.acceptStatus).color" size="small">
            {{ acceptStatusMeta(taskDetail.acceptStatus).label }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="生产车间">{{ taskDetail.deptName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="计划员">{{ taskDetail.plannerName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="金蝶状态">{{ billStatusMeta(taskDetail).label }}</a-descriptions-item>
        <a-descriptions-item label="计划工期">
          {{ formatDate(taskDetail.planStartDate) }} ~ {{ formatDate(taskDetail.planEndDate) }}
        </a-descriptions-item>
        <a-descriptions-item label="任务数量">{{ formatQty(taskDetail.totalQty) }}</a-descriptions-item>
        <a-descriptions-item label="已排数量">{{ formatQty(taskDetail.scheduledQty) }}</a-descriptions-item>
        <a-descriptions-item label="排产状态">
          <a-tag :color="scheduleProgressMeta(taskDetail.scheduleProgress).color" size="small">
            {{ scheduleProgressMeta(taskDetail.scheduleProgress).label }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="处理人">{{ taskDetail.acceptedBy || '-' }}</a-descriptions-item>
        <a-descriptions-item label="处理时间">{{ formatTime(taskDetail.acceptedTime) }}</a-descriptions-item>
        <a-descriptions-item label="同步时间">{{ formatTime(taskDetail.syncTime) }}</a-descriptions-item>
        <a-descriptions-item v-if="taskDetail.closedTime" label="关闭人">{{ taskDetail.closedBy || '-' }}</a-descriptions-item>
        <a-descriptions-item v-if="taskDetail.closedTime" label="关闭时间">{{ formatTime(taskDetail.closedTime) }}</a-descriptions-item>
        <a-descriptions-item v-if="taskDetail.closedTime" label="关闭原因">{{ taskDetail.closeReason || '-' }}</a-descriptions-item>
        <a-descriptions-item label="备注" :span="3">{{ taskDetail.remark || '-' }}</a-descriptions-item>
        <a-descriptions-item v-if="taskDetail.rejectReason" label="拒绝原因" :span="3">
          {{ taskDetail.rejectReason }}
        </a-descriptions-item>
      </a-descriptions>

      <div class="detail-split">
        <section class="detail-panel product-panel">
          <div class="panel-head">
            <div class="panel-title">
              商品明细
              <span class="panel-meta">共 {{ kingdeeDetail?.products?.length || 0 }} 项 · 点击行切换下方材料</span>
            </div>
            <div class="panel-extra">
              <a-tag v-if="kingdeeDetailLoading" color="arcoblue" size="small">金蝶明细加载中</a-tag>
              <span v-else-if="kingdeeDetail?.queryTime" class="panel-meta">
                查询时间 {{ formatTime(kingdeeDetail.queryTime) }}
              </span>
            </div>
          </div>
          <a-table
            :data="kingdeeDetail?.products || []"
            :pagination="false"
            row-key="entryId"
            size="small"
            :scroll="{ y: 210, x: 1890 }"
            :row-class="productRowClass"
            @row-click="selectTaskProduct"
            :loading="kingdeeDetailLoading"
          >
            <template #columns>
              <a-table-column title="商品编码" :width="120" ellipsis :tooltip="true">
                <template #cell="{ record }"><span class="mono">{{ record.productNumber || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="商品名称" :width="170" ellipsis :tooltip="true">
                <template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="规格型号" :width="120" ellipsis :tooltip="true">
                <template #cell="{ record }"><span>{{ record.model || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="颜色" :width="90" ellipsis :tooltip="true">
                <template #cell="{ record }"><span>{{ record.colorText || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="尺码" :width="80" ellipsis :tooltip="true">
                <template #cell="{ record }"><span>{{ record.sizeText || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="单位" :width="70" align="center">
                <template #cell="{ record }"><span>{{ record.unitName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="数量" :width="90" align="right">
                <template #cell="{ record }"><span class="mono">{{ formatQty(record.qty) }}</span></template>
              </a-table-column>
              <a-table-column title="仓库" :width="110" ellipsis :tooltip="true">
                <template #cell="{ record }"><span>{{ record.stockName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="可用库存" :width="100" align="right">
                <template #cell="{ record }"><span class="mono">{{ formatQty(record.invQty) }}</span></template>
              </a-table-column>
              <a-table-column title="客户" :width="120" ellipsis :tooltip="true">
                <template #cell="{ record }"><span>{{ record.customerName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="BOM编号" :width="120" ellipsis :tooltip="true">
                <template #cell="{ record }"><span class="mono">{{ record.bomNumber || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="计划开工日期" :width="120">
                <template #cell="{ record }"><span class="cell-date">{{ record.planCommitDate || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="计划完工日期" :width="120">
                <template #cell="{ record }"><span class="cell-date">{{ record.planFinishDate || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="已入库数量" :width="120" align="right">
                <template #cell="{ record }"><span class="mono">{{ formatQty(record.inQty) }}</span></template>
              </a-table-column>
              <a-table-column title="商品备注" :width="160" ellipsis :tooltip="true">
                <template #cell="{ record }"><span class="text-muted">{{ record.remark || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="已排数量" :width="90" align="right">
                <template #cell="{ record }"><span class="mono">{{ formatQty(record.scheduledQty) }}</span></template>
              </a-table-column>
              <a-table-column title="可排数量" :width="90" align="right">
                <template #cell="{ record }"><span class="mono">{{ formatQty(record.remainingQty) }}</span></template>
              </a-table-column>
            </template>
          </a-table>
        </section>

        <section class="detail-panel material-panel-box">
          <div class="panel-head">
            <div class="panel-title">
              材料明细
              <span v-if="activeTaskProduct" class="panel-meta">
                {{ activeTaskProduct.productNumber }} {{ activeTaskProduct.productName }} ·
                {{ activeTaskProduct.materials?.length || 0 }} 项 · 实时金蝶数据
              </span>
              <span v-else class="panel-meta">请先在上方选择商品</span>
            </div>
          </div>
          <a-tabs v-model:active-key="materialTab" type="card" class="material-tabs">
            <a-tab-pane key="detail" title="材料明细">
              <a-table
                :data="activeTaskProduct?.materials || []"
                :pagination="false"
                row-key="entryId"
                size="small"
                :scroll="{ y: 240, x: 1930 }"
              >
                <template #columns>
                  <a-table-column title="物料编码" :width="120" ellipsis :tooltip="true">
                    <template #cell="{ record }"><span class="mono">{{ record.materialNumber || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="物料名称" :width="160" ellipsis :tooltip="true">
                    <template #cell="{ record }"><span>{{ record.materialName || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="规格型号" :width="100" ellipsis :tooltip="true">
                    <template #cell="{ record }"><span>{{ record.model || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="BOM编号" :width="110" ellipsis :tooltip="true">
                    <template #cell="{ record }"><span class="mono">{{ record.bomNumber || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="仓库" :width="100" ellipsis :tooltip="true">
                    <template #cell="{ record }"><span>{{ record.stockName || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="来源" :width="90" ellipsis :tooltip="true">
                    <template #cell="{ record }"><span>{{ record.source || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="即时库存" :width="100" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.instantQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="可用库存" :width="100" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.validQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="单位" :width="70" align="center">
                    <template #cell="{ record }"><span>{{ record.unitName || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="用量(分子)" :width="100" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.numerator) }}</span></template>
                  </a-table-column>
                  <a-table-column title="产量(分母)" :width="100" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.denominator) }}</span></template>
                  </a-table-column>
                  <a-table-column title="损耗率" :width="85" align="center">
                    <template #cell="{ record }"><span>{{ record.lossRate ?? '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="标准用量" :width="90" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.stdQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="损耗数量" :width="90" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.lossQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="计划投料" :width="100" align="right">
                    <template #cell="{ record }"><span class="mono bold">{{ formatQty(record.planQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="应领数量" :width="90" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.mustQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="发料方式" :width="90" align="center">
                    <template #cell="{ record }"><span>{{ record.issuePattern || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="已领数量" :width="90" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.realOutQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="执行领料数" :width="115" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.outQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="物料备注" :width="160" ellipsis :tooltip="true">
                    <template #cell="{ record }"><span class="text-muted">{{ record.remark || '-' }}</span></template>
                  </a-table-column>
                </template>
              </a-table>
            </a-tab-pane>
            <a-tab-pane key="summary" title="材料汇总">
              <a-table
                :data="materialSummaryRows"
                :pagination="false"
                row-key="key"
                size="small"
                :scroll="{ y: 240, x: 1230 }"
              >
                <template #columns>
                  <a-table-column title="物料编码" :width="160">
                    <template #cell="{ record }">
                      <div class="cell-stack">
                        <span class="cell-main mono">{{ record.materialNumber || '-' }}</span>
                        <span class="cell-sub">{{ record.materialName || '-' }}</span>
                      </div>
                    </template>
                  </a-table-column>
                  <a-table-column title="规格型号" :width="100" ellipsis>
                    <template #cell="{ record }"><span>{{ record.model || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="BOM编号" :width="110">
                    <template #cell="{ record }"><span class="mono">{{ record.bomNumber || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="仓库/来源" :width="130">
                    <template #cell="{ record }">
                      <div class="cell-stack">
                        <span class="cell-main">{{ record.stockName || '-' }}</span>
                        <span class="cell-sub">{{ record.source || '-' }}</span>
                      </div>
                    </template>
                  </a-table-column>
                  <a-table-column title="单位" :width="60" align="center">
                    <template #cell="{ record }"><span>{{ record.unitName || '-' }}</span></template>
                  </a-table-column>
                  <a-table-column title="计划投料" :width="100" align="right">
                    <template #cell="{ record }"><span class="mono bold">{{ formatQty(record.planQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="应领数量" :width="90" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.mustQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="已领数量" :width="90" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.realOutQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="已执行领料" :width="110" align="right">
                    <template #cell="{ record }"><span class="mono">{{ formatQty(record.outQty) }}</span></template>
                  </a-table-column>
                  <a-table-column title="损耗" :width="120">
                    <template #cell="{ record }">
                      <div class="cell-stack">
                        <span class="cell-main">{{ record.lossRate ?? '-' }}%</span>
                        <span class="cell-sub mono">损耗 {{ formatQty(record.lossQty) }}</span>
                      </div>
                    </template>
                  </a-table-column>
                  <a-table-column title="库存" :width="130">
                    <template #cell="{ record }">
                      <div class="cell-stack">
                        <span class="cell-main mono">即时 {{ formatQty(record.instantQty) }}</span>
                        <span class="cell-sub mono">可用 {{ formatQty(record.validQty) }}</span>
                      </div>
                    </template>
                  </a-table-column>
                  <a-table-column title="备注" :width="130" ellipsis>
                    <template #cell="{ record }"><span class="text-muted">{{ record.remark || '-' }}</span></template>
                  </a-table-column>
                </template>
              </a-table>
            </a-tab-pane>
          </a-tabs>
        </section>
      </div>
    </div>
  </a-drawer>

  <!-- 金蝶销售订单明细 -->
  <a-drawer
    v-model:visible="saleOrderVisible"
    title="金蝶销售订单明细"
    width="min(1100px, 94vw)"
    :footer="false"
    unmount-on-close
  >
    <div v-if="saleOrderLoading" class="loading-placeholder">正在加载金蝶销售订单…</div>
    <div v-else-if="saleOrder" class="detail-body">
      <a-descriptions :column="3" bordered size="medium">
        <a-descriptions-item label="销售订单号">{{ saleOrder.billNo || '-' }}</a-descriptions-item>
        <a-descriptions-item label="订单日期">{{ formatDate(saleOrder.billDate) }}</a-descriptions-item>
        <a-descriptions-item label="客户">{{ saleOrder.customerName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="单据状态">{{ saleOrder.billStatus || '-' }}</a-descriptions-item>
        <a-descriptions-item label="关闭状态">{{ saleOrder.billCloseState || '-' }}</a-descriptions-item>
        <a-descriptions-item label="订单金额">{{ formatQty(saleOrder.totalAmount) }}</a-descriptions-item>
        <a-descriptions-item label="部门">{{ saleOrder.deptName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="业务员">{{ saleOrder.empName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="备注" :span="3">{{ saleOrder.remark || '-' }}</a-descriptions-item>
      </a-descriptions>
      <div class="detail-section-title">订单商品明细（{{ saleOrder.items?.length || 0 }}）</div>
      <a-table
        :data="saleOrder.items || []"
        :pagination="false"
        size="small"
        :scroll="{ x: 1330 }"
      >
        <template #columns>
          <a-table-column title="商品编码" :width="130">
            <template #cell="{ record }"><span class="mono">{{ record.materialNumber || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="商品名称" :width="200" ellipsis>
            <template #cell="{ record }"><span>{{ record.materialName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="规格型号" :width="110" ellipsis>
            <template #cell="{ record }"><span>{{ record.materialModel || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="颜色" :width="90" align="center">
            <template #cell="{ record }"><span>{{ record.colorText || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="80" align="center">
            <template #cell="{ record }"><span>{{ record.sizeText || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="数量" :width="100" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.qty) }}</span></template>
          </a-table-column>
          <a-table-column title="单位" :width="70" align="center">
            <template #cell="{ record }"><span>{{ record.unitName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="单价" :width="100" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.price) }}</span></template>
          </a-table-column>
          <a-table-column title="金额" :width="110" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.amount) }}</span></template>
          </a-table-column>
          <a-table-column title="仓库" :width="100" ellipsis>
            <template #cell="{ record }"><span>{{ record.stockName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="预计交货" :width="110" align="center">
            <template #cell="{ record }"><span>{{ formatDate(record.deliveryDate) }}</span></template>
          </a-table-column>
          <a-table-column title="备注" ellipsis>
            <template #cell="{ record }"><span>{{ record.remark || '-' }}</span></template>
          </a-table-column>
        </template>
      </a-table>
    </div>
    <a-empty v-else description="暂无销售订单数据" />
  </a-drawer>

  <!-- 工段完工进度 -->
  <a-drawer
    v-model:visible="sectionProgressVisible"
    :title="sectionDrawerTitle"
    width="min(1180px, 96vw)"
    :footer="false"
    unmount-on-close
  >
    <div v-if="sectionProgressLoading" class="loading-placeholder">正在加载工段进度…</div>
    <div v-else-if="sectionProgress" class="detail-body">
      <div class="section-tip">
        应报数量取排产单的排产数量（非扎包件数）；工段完成件数 = 该工段各工序已报数量取最小值；工序进度 = 已报 / 应报。裁剪裁床按裁剪单 / 床次报工，与扎单报工分开统计。
      </div>
      <div v-if="!sectionProgress.products?.length" class="empty-product">该排产单没有明细行</div>
      <div
        v-for="product in sectionProgress.products"
        :key="product.scheduleItemId"
        class="section-product"
      >
        <div class="section-product-head">
          <div class="section-product-title">
            <span class="bold">{{ product.productNumber }}</span>
            <span class="text-muted"> · {{ product.productName || '-' }}</span>
            <span class="text-muted section-sub">扎包 {{ formatQty(product.bundleQty) }} 件 / 排产 {{ formatQty(product.scheduleQty) }} 件</span>
          </div>
          <a-tag :color="product.sectionTotal > 0 && product.sectionDone === product.sectionTotal ? 'green' : 'blue'">
            工段 {{ product.sectionDone }}/{{ product.sectionTotal }}
          </a-tag>
        </div>
        <div class="product-finish">
          <div class="finish-progress-track">
            <div class="finish-progress-bar" :style="{ width: clampPercent(product.finishedPercent) + '%' }"></div>
          </div>
          <span class="product-finish-text">
            {{ clampPercent(product.finishedPercent) }}% · {{ formatQty(product.finishedQty) }} / {{ formatQty(product.scheduleQty) }} 件
          </span>
        </div>
        <div class="section-grid">
          <div
            v-for="section in product.sections"
            :key="section.sectionCode"
            class="section-card"
            :class="{ 'section-card-focused': isFocusSection(section) }"
            :data-section-code="section.sectionCode"
          >
            <div class="section-card-head" @click="toggleSection(product.scheduleItemId, section.sectionCode)">
              <IconDown v-if="isSectionExpanded(product.scheduleItemId, section.sectionCode)" class="section-arrow" />
              <IconRight v-else class="section-arrow" />
              <span class="section-name">{{ section.sectionName }}</span>
              <a-tag v-if="section.done" color="green">已完成</a-tag>
              <a-tag v-else>进行中</a-tag>
              <span class="section-count">工序 {{ section.stepDone }}/{{ section.stepTotal }}</span>
            </div>
            <div class="section-progress">
              <div class="finish-progress-track">
                <div class="finish-progress-bar" :style="{ width: clampPercent(section.progressPercent) + '%' }"></div>
              </div>
            </div>
            <div class="section-progress-text">
              {{ clampPercent(section.progressPercent) }}% · {{ formatQty(section.finishedQty) }} / {{ formatQty(section.sectionQty) }} 件
            </div>
            <div v-if="isSectionExpanded(product.scheduleItemId, section.sectionCode)" class="section-body">
              <div v-if="section.cutPlan" class="cut-plan-summary">
                裁剪计划 {{ formatQty(section.cutPlan.planQty) }} 件 / 已裁 {{ formatQty(section.cutPlan.cutQty) }} 件
                <a-tag v-if="section.cutPlan.done" color="green">计划完成</a-tag>
              </div>
              <table class="step-table">
                <thead>
                  <tr>
                    <th class="align-center">序号</th>
                    <th>工序</th>
                    <th>进度</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="(step, idx) in section.steps" :key="step.stepId || step.stepCode || idx">
                    <td class="align-center mono">{{ idx + 1 }}</td>
                    <td>
                      <a-tooltip v-if="step.note" :content="step.note" position="top">
                        <span>{{ step.stepName || step.stepCode || '-' }}</span>
                      </a-tooltip>
                      <span v-else>{{ step.stepName || step.stepCode || '-' }}</span>
                    </td>
                    <td class="step-progress-cell">
                      <div class="finish-progress-track step-track">
                        <div class="finish-progress-bar" :style="{ width: clampPercent(step.progressPercent) + '%' }"></div>
                      </div>
                      <span class="step-progress-text">{{ formatQty(step.reportedQty) }} / {{ formatQty(step.shouldQty) }}</span>
                    </td>
                  </tr>
                  <tr v-if="!section.steps?.length">
                    <td colspan="3" class="align-center text-muted">暂无工序</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </div>
    <a-empty v-else description="暂无工段进度数据" />
  </a-drawer>

  <!-- 排产单详情 -->
  <a-drawer v-model:visible="scheduleDetailVisible" title="排产单详情" width="1000px" :footer="false" unmount-on-close>
    <div v-if="scheduleDetail" class="detail-body">
      <a-descriptions :column="3" bordered size="medium">
        <a-descriptions-item label="排产单号"><span class="nowrap-value">{{ scheduleDetail.scheduleNo }}</span></a-descriptions-item>
        <a-descriptions-item label="关联任务单"><span class="nowrap-value">{{ scheduleDetail.taskBillNo }}</span></a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="scheduleStatusMeta(scheduleDetail.status).color" size="small">
            {{ scheduleStatusMeta(scheduleDetail.status).label }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="计划工期">
          {{ formatDate(scheduleDetail.planStartDate) }} ~ {{ formatDate(scheduleDetail.planEndDate) }}
        </a-descriptions-item>
        <a-descriptions-item label="约定交期">{{ formatDate(scheduleDetail.deliveryDate) }}</a-descriptions-item>
        <a-descriptions-item label="排产总数量">{{ formatQty(scheduleDetail.totalPlanQty) }}</a-descriptions-item>
        <a-descriptions-item label="成品完成 / 进度">
          <div class="detail-finish-progress">
            <div class="finish-progress-track" style="flex: 1">
              <div class="finish-progress-bar" :style="{ width: finishPercent(scheduleDetail) + '%', background: finishPercent(scheduleDetail) >= 100 ? 'rgb(var(--success-6))' : undefined }"></div>
            </div>
            <span>{{ finishPercent(scheduleDetail) }}% · {{ formatQty(scheduleDetail.finishedQty) }} 件</span>
          </div>
        </a-descriptions-item>
        <a-descriptions-item label="审核人">{{ scheduleDetail.auditedBy || '-' }}</a-descriptions-item>
        <a-descriptions-item label="审核时间"><span class="nowrap-value">{{ formatTime(scheduleDetail.auditedTime) }}</span></a-descriptions-item>
        <a-descriptions-item label="创建人">{{ scheduleDetail.createdBy || '-' }}</a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.startedTime" label="开工时间">
          <span class="nowrap-value">{{ formatTime(scheduleDetail.startedTime) }}</span>
        </a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.pausedTime" label="暂停人">
          {{ scheduleDetail.pausedBy || '-' }}
        </a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.pausedTime" label="暂停时间">
          <span class="nowrap-value">{{ formatTime(scheduleDetail.pausedTime) }}</span>
        </a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.resumedTime" label="恢复开工人">
          {{ scheduleDetail.resumedBy || '-' }}
        </a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.resumedTime" label="恢复开工时间">
          <span class="nowrap-value">{{ formatTime(scheduleDetail.resumedTime) }}</span>
        </a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.finishedTime" label="完工人">{{ scheduleDetail.finishedBy || '-' }}</a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.finishedTime" label="完工时间">
          <span class="nowrap-value">{{ formatTime(scheduleDetail.finishedTime) }}</span>
        </a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.closedTime" label="关闭人">{{ scheduleDetail.closedBy || '-' }}</a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.closedTime" label="关闭时间">
          <span class="nowrap-value">{{ formatTime(scheduleDetail.closedTime) }}</span>
        </a-descriptions-item>
        <a-descriptions-item v-if="scheduleDetail.closedTime" label="关闭原因">
          {{ scheduleDetail.closeReason || '-' }}
        </a-descriptions-item>
        <a-descriptions-item label="排产备注" :span="3">{{ scheduleDetail.remark || '-' }}</a-descriptions-item>
        <a-descriptions-item label="备注记录" :span="3">
          <a-link @click="openScheduleRemark(scheduleDetail)">
            查看 / 追加备注（{{ Number(scheduleDetail.remarkCount || 0) }} 条）
          </a-link>
        </a-descriptions-item>
      </a-descriptions>

      <div class="detail-section-title">排产明细</div>
      <a-table :data="scheduleDetail.items || []" :pagination="false" row-key="id" size="small" :scroll="{ x: 900 }">
        <template #columns>
          <a-table-column title="商品编码" :width="130">
            <template #cell="{ record }"><span class="mono">{{ record.productNumber }}</span></template>
          </a-table-column>
          <a-table-column title="商品名称" :width="200" ellipsis>
            <template #cell="{ record }"><span>{{ record.productName }}</span></template>
          </a-table-column>
          <a-table-column title="颜色" :width="90" align="center">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="80" align="center">
            <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="排产数量" :width="110" align="right">
            <template #cell="{ record }"><span class="mono bold">{{ formatQty(record.scheduleQty) }}</span></template>
          </a-table-column>
          <a-table-column title="成品数量" :width="110" align="right">
            <template #cell="{ record }"><span class="mono bold" style="color: rgb(var(--success-6))">{{ formatQty(record.finishedQty) }}</span></template>
          </a-table-column>
          <a-table-column title="锁定 BOM" :width="140">
            <template #cell="{ record }"><span class="mono">{{ record.bomNumber || '-' }}</span></template>
          </a-table-column>
        </template>
      </a-table>
    </div>
  </a-drawer>

  <!-- 排产单备注：查看历史 + 追加 -->
  <a-drawer
    v-model:visible="remarkDrawerVisible"
    title="排产单备注"
    width="560px"
    :footer="false"
    unmount-on-close
  >
    <div class="remark-drawer">
      <div class="remark-summary">
        <div>
          <span class="text-muted">排产单号</span>
          <span class="mono bold">{{ remarkTarget?.scheduleNo || '-' }}</span>
        </div>
        <a-tag size="small" color="arcoblue">共 {{ remarks.length }} 条</a-tag>
      </div>

      <div class="remark-compose">
        <a-textarea
          v-model="remarkContent"
          :max-length="500"
          show-word-limit
          :auto-size="{ minRows: 3, maxRows: 6 }"
          placeholder="填写本次备注内容，例如暂停原因、生产异常、交接事项等"
        />
        <div class="remark-compose-footer">
          <span class="text-muted">备注时间与操作人将自动记录</span>
          <a-button type="primary" size="small" :loading="remarkSaving" @click="submitScheduleRemark">
            添加备注
          </a-button>
        </div>
      </div>

      <div class="remark-section-title">备注记录</div>
      <a-spin :loading="remarkLoading" style="width: 100%">
        <a-timeline v-if="remarks.length" class="remark-timeline">
          <a-timeline-item
            v-for="remark in remarks"
            :key="remark.id"
            :label="formatTime(remark.remarkTime)"
            color="primary"
          >
            <div class="remark-card">
              <div class="remark-card-head">
                <span class="remark-author">{{ remark.remarkBy || '-' }}</span>
                <span class="remark-time">{{ formatTime(remark.remarkTime) }}</span>
              </div>
              <div class="remark-card-content">{{ remark.content }}</div>
            </div>
          </a-timeline-item>
        </a-timeline>
        <a-empty v-else description="暂无备注记录，可在上方添加第一条" />
      </a-spin>
    </div>
  </a-drawer>

  <!-- 拒绝任务 -->
  <a-modal
    v-model:visible="rejectVisible"
    title="拒绝生产任务单"
    width="460px"
    :on-before-ok="submitReject"
    :ok-loading="rejectSaving"
    :mask-closable="false"
    unmount-on-close
  >
    <a-form :model="{ reason: rejectReason }" layout="vertical">
      <a-form-item label="任务单号">
        <a-input :model-value="rejectTarget?.billNo" disabled />
      </a-form-item>
      <a-form-item label="拒绝原因" required>
        <a-textarea v-model="rejectReason" :max-length="200" show-word-limit placeholder="请填写拒绝原因" />
      </a-form-item>
    </a-form>
  </a-modal>

  <!-- 关闭生产任务单 -->
  <a-modal
    v-model:visible="closeTaskVisible"
    title="关闭生产任务单"
    width="460px"
    :on-before-ok="submitCloseTask"
    :ok-loading="closeTaskSaving"
    :mask-closable="false"
    unmount-on-close
  >
    <a-form :model="{ reason: closeTaskReason }" layout="vertical">
      <a-form-item label="任务单号">
        <a-input :model-value="closeTaskTarget?.billNo" disabled />
      </a-form-item>
      <a-form-item label="关闭原因" required>
        <a-textarea v-model="closeTaskReason" :max-length="200" show-word-limit placeholder="请填写关闭原因" />
      </a-form-item>
    </a-form>
  </a-modal>

  <!-- 关闭排产单 -->
  <a-modal
    v-model:visible="closeScheduleVisible"
    title="关闭排产单"
    width="460px"
    :on-before-ok="submitCloseSchedule"
    :ok-loading="closeScheduleSaving"
    :mask-closable="false"
    unmount-on-close
  >
    <a-form :model="{ reason: closeScheduleReason }" layout="vertical">
      <a-form-item label="排产单号">
        <a-input :model-value="closeScheduleTarget?.scheduleNo" disabled />
      </a-form-item>
      <a-form-item label="关闭原因" required>
        <a-textarea
          v-model="closeScheduleReason"
          :max-length="200"
          show-word-limit
          placeholder="关闭后排产单作废，占用的排产数量将释放"
        />
      </a-form-item>
    </a-form>
  </a-modal>

  <!-- 新建 / 编辑排产单 -->
  <a-modal
    v-model:visible="scheduleVisible"
    :title="scheduleForm.id ? '编辑排产单' : '新建排产单'"
    width="1000px"
    :on-before-ok="submitSchedule"
    :ok-loading="scheduleSaving"
    :mask-closable="false"
    unmount-on-close
  >
    <a-form :model="scheduleForm" layout="vertical">
      <div class="form-grid">
        <a-form-item label="排产单号">
          <a-input :model-value="scheduleForm.id ? scheduleForm.scheduleNo : '保存后自动生成'" disabled />
        </a-form-item>
        <a-form-item label="生产任务单">
          <a-input :model-value="scheduleForm.taskBillNo" disabled />
        </a-form-item>
        <a-form-item label="计划开工日期" required>
          <a-date-picker v-model="scheduleForm.planStartDate" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
        <a-form-item label="计划完工日期" required>
          <a-date-picker v-model="scheduleForm.planEndDate" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
        <a-form-item label="约定交期">
          <a-date-picker v-model="scheduleForm.deliveryDate" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
      </div>
      <a-form-item label="备注">
        <a-input v-model="scheduleForm.remark" :max-length="200" placeholder="选填" />
      </a-form-item>
    </a-form>

    <div class="detail-section-title">
      排产明细
      <span class="text-muted section-hint">已排数量为包含本单在内的任务行累计排产量</span>
    </div>
    <div class="schedule-table">
      <a-table :data="scheduleForm.items" :pagination="false" row-key="taskItemId" size="small" :scroll="{ x: 990, y: 260 }">
        <template #columns>
          <a-table-column title="商品编码" :width="130">
            <template #cell="{ record }"><span class="mono">{{ record.productNumber }}</span></template>
          </a-table-column>
          <a-table-column title="商品名称" :width="180" ellipsis>
            <template #cell="{ record }"><span>{{ record.productName }}</span></template>
          </a-table-column>
          <a-table-column title="颜色" :width="100" align="center">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="80" align="center">
            <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="任务数量" :width="100" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.planQty) }}</span></template>
          </a-table-column>
          <a-table-column title="已排数量" :width="100" align="right">
            <template #cell="{ record }"><span class="text-muted">{{ formatQty(record.scheduledQty) }}</span></template>
          </a-table-column>
          <a-table-column title="本次排产" :width="150" align="center">
            <template #cell="{ record }">
              <a-input-number
                v-model="record.scheduleQty"
                :min="0"
                :max="Number(record.maxQty || 0)"
                :precision="0"
                style="width: 120px"
              />
            </template>
          </a-table-column>
          <a-table-column title="备注" :width="150">
            <template #cell="{ record }">
              <a-input v-model="record.remark" :max-length="100" placeholder="选填" />
            </template>
          </a-table-column>
        </template>
      </a-table>
    </div>
    <div class="total-row">
      <span>本次排产合计：</span>
      <span class="total-value">{{ formatQty(scheduleTotalQty) }}</span>
      <span class="text-muted"> 件</span>
    </div>
  </a-modal>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Message, Modal } from '@arco-design/web-vue'
import {
  IconCheck,
  IconCheckCircle,
  IconDelete,
  IconDown,
  IconFile,
  IconPlayArrow,
  IconRight,
  IconRefresh,
  IconSearch,
  IconStop,
  IconSync,
  IconUndo
} from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  acceptProductionTask,
  addScheduleRemark,
  auditSchedule,
  closeProductionTask,
  closeSchedule,
  createSchedule,
  deleteSchedule,
  fetchProductionTaskDetail,
  fetchProductionTaskKingdeeDetail,
  fetchProductionTasks,
  fetchProductionTaskSyncStatus,
  fetchScheduleDetail,
  fetchScheduleRemarks,
  fetchScheduleSectionProgress,
  fetchSchedules,
  fetchTaskSaleOrder,
  finishSchedule,
  pauseSchedule,
  rejectProductionTask,
  resumeSchedule,
  startSchedule,
  syncProductionTasks,
  unauditSchedule,
  updateSchedule
} from '@/api/schedule'

const activeTab = ref('tasks')

// -------------------- 生产任务 --------------------
const tasks = ref([])
const taskLoading = ref(false)
const taskTotal = ref(0)
const taskQuery = reactive({
  page: 1,
  size: 10,
  keyword: '',
  acceptStatus: undefined,
  billStatus: undefined
})
const syncStatus = reactive({ pendingCount: 0, lastSyncTime: null })
const syncing = ref(false)

// -------------------- 排产单 --------------------
const schedules = ref([])
const scheduleLoading = ref(false)
const scheduleTotal = ref(0)
const scheduleQuery = reactive({
  page: 1,
  size: 10,
  keyword: '',
  status: undefined
})
const sectionColumns = [
  { code: 'CUT', title: '裁剪进度' },
  { code: 'SEW', title: '缝制进度' },
  { code: 'PACK', title: '包装进度' }
]

// -------------------- 表格高度 --------------------
const taskTableWrap = ref(null)
const scheduleTableWrap = ref(null)
const taskTableHeight = ref(400)
const scheduleTableHeight = ref(400)
let resizeObserver = null

function measureHeights() {
  if (taskTableWrap.value) {
    taskTableHeight.value = Math.max(120, taskTableWrap.value.clientHeight - 48)
  }
  if (scheduleTableWrap.value) {
    scheduleTableHeight.value = Math.max(120, scheduleTableWrap.value.clientHeight - 48)
  }
}

// -------------------- 状态展示 --------------------
function acceptStatusMeta(status) {
  return {
    PENDING: { label: '待接受', color: 'orange' },
    ACCEPTED: { label: '已接受', color: 'green' },
    REJECTED: { label: '已拒绝', color: 'gray' },
    CLOSED: { label: '已关闭', color: 'gray' }
  }[status] || { label: '-', color: 'gray' }
}

/** 已接受且没有未完成/已完工排产单时，才允许关闭任务 */
function canCloseTask(record) {
  return record.acceptStatus === 'ACCEPTED'
    && Number(record.activeScheduleCount || 0) === 0
    && Number(record.finishedScheduleCount || 0) === 0
    && record.billCloseState !== 'S'
    && record.kdDeleted !== 1
}

/** 没有任何排产记录（占用数量为 0、无已完工单）时，才允许重新接受 */
function canReAccept(record) {
  return Number(record.scheduledQty || 0) === 0 && Number(record.finishedScheduleCount || 0) === 0
}

function billStatusMeta(record) {
  if (record?.billCloseState === 'S') {
    return { label: '已完工', color: 'gray' }
  }
  return {
    C: { label: '已审核', color: 'green' },
    Z: { label: '未审核', color: 'orange' },
    A: { label: '新增', color: 'blue' }
  }[record?.billStatus] || { label: record?.billStatus || '-', color: 'gray' }
}

/** 金蝶领料状态：1-未领料 2-部分领料 3-完全领料 4-超额领料 */
function pickStatusMeta(status) {
  return {
    1: { label: '未领料', color: 'gray' },
    2: { label: '部分领料', color: 'orange' },
    3: { label: '完全领料', color: 'green' },
    4: { label: '超额领料', color: 'red' }
  }[status] || { label: '-', color: 'gray' }
}

/** 金蝶入库状态：A-未入库 Z-部分入库 C-完全入库 */
function realIoStatusMeta(status) {
  return {
    A: { label: '未入库', color: 'gray' },
    Z: { label: '部分入库', color: 'orange' },
    C: { label: '完全入库', color: 'green' }
  }[String(status || '').trim().toUpperCase()] || { label: '-', color: 'gray' }
}

function scheduleStatusMeta(status) {
  return {
    DRAFT: { label: '草稿', color: 'blue' },
    AUDITED: { label: '已审核', color: 'green' },
    IN_PROD: { label: '生产中', color: 'arcoblue' },
    PAUSED: { label: '已暂停', color: 'orange' },
    FINISHED: { label: '已完工', color: 'purple' },
    CLOSED: { label: '已关闭', color: 'gray' }
  }[status] || { label: status || '-', color: 'gray' }
}

function scheduleProgressMeta(status) {
  return {
    NONE: { label: '未排产', color: 'gray' },
    PARTIAL: { label: '部分排产', color: 'orange' },
    ALL: { label: '已排完', color: 'green' }
  }[status] || { label: '未排产', color: 'gray' }
}

function formatDate(value) {
  if (!value) return '-'
  return String(value).substring(0, 10)
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').substring(0, 19)
}

function formatSyncTime(value) {
  if (!value) return '未同步'
  const text = String(value).replace('T', ' ')
  return text.length >= 16 ? text.substring(5, 16) : text
}

function formatQty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

/** 成品进度百分比，限制在 0~100，保留1位 */
function finishPercent(record) {
  const p = Number(record?.progressPercent || 0)
  if (Number.isNaN(p)) return 0
  return Math.min(100, Math.max(0, p))
}

/** 委外进度百分比，限制在 0~100 */
function outsourcePercent(record) {
  return clampPercent(record?.outsourceProgressPercent)
}

/** 工段/工序进度百分比，限制在 0~100 */
function clampPercent(value) {
  const p = Number(value || 0)
  if (Number.isNaN(p)) return 0
  return Math.min(100, Math.max(0, p))
}

function sectionSummary(record, code) {
  return (record?.sectionProgresses || []).find((item) => item.sectionCode === code)
}

function sectionPercent(record, code) {
  return clampPercent(sectionSummary(record, code)?.progressPercent)
}

function sectionQty(record, code) {
  return sectionSummary(record, code)?.sectionQty ?? record?.totalPlanQty ?? 0
}

// -------------------- 任务列表 --------------------
async function loadTasks() {
  taskLoading.value = true
  try {
    const data = await fetchProductionTasks({
      page: taskQuery.page,
      size: taskQuery.size,
      keyword: taskQuery.keyword || undefined,
      acceptStatus: taskQuery.acceptStatus || undefined,
      billStatus: taskQuery.billStatus || undefined
    })
    tasks.value = data?.records || []
    taskTotal.value = data?.total || 0
  } catch (e) {
    Message.error('加载生产任务失败: ' + (e.message || '网络异常'))
  } finally {
    taskLoading.value = false
  }
}

async function loadSyncStatus() {
  try {
    const data = await fetchProductionTaskSyncStatus()
    syncStatus.pendingCount = data?.pendingCount || 0
    syncStatus.lastSyncTime = data?.lastSyncTime || null
  } catch (e) {
    // 同步状态不影响主流程
  }
}

function searchTasks() {
  taskQuery.page = 1
  loadTasks()
}

function resetTaskFilter() {
  taskQuery.keyword = ''
  taskQuery.acceptStatus = undefined
  taskQuery.billStatus = undefined
  taskQuery.page = 1
  loadTasks()
}

function handleTaskPageChange(page) {
  taskQuery.page = page
  loadTasks()
}

function handleTaskPageSizeChange(size) {
  taskQuery.size = size
  taskQuery.page = 1
  loadTasks()
}

async function handleSync(mode) {
  syncing.value = true
  try {
    const result = await syncProductionTasks(mode)
    Message.success(
      `同步完成：任务单 ${result?.taskCount || 0} 条，商品行 ${result?.itemCount || 0} 条，失败 ${result?.failCount || 0} 条`
    )
    await Promise.all([loadTasks(), loadSyncStatus()])
  } catch (e) {
    Message.error('同步金蝶任务失败: ' + (e.message || '网络异常'))
  } finally {
    syncing.value = false
  }
}

async function handleAccept(record) {
  try {
    await acceptProductionTask(record.id)
    Message.success('任务单已接受，可以开始排产')
    await Promise.all([loadTasks(), loadSyncStatus()])
  } catch (e) {
    Message.error('接受任务失败: ' + (e.message || '网络异常'))
  }
}

// -------------------- 任务详情 --------------------
const taskDetailVisible = ref(false)
const taskDetail = ref(null)
const kingdeeDetail = ref(null)
const kingdeeDetailLoading = ref(false)
const activeProductEntryId = ref(null)
const materialTab = ref('detail')

const activeTaskProduct = computed(() =>
  (kingdeeDetail.value?.products || []).find((product) => product.entryId === activeProductEntryId.value) || null
)

/** 材料汇总：编码+规格+仓库+来源相同的行合并，数量字段累加，库存取首行（同一物料实时库存不重复累加） */
const materialSummaryRows = computed(() => {
  const rows = new Map()
  for (const material of activeTaskProduct.value?.materials || []) {
    const key = [material.materialNumber, material.model, material.stockName, material.source, material.unitName].join('|')
    let row = rows.get(key)
    if (!row) {
      row = { ...material, key, planQty: 0, mustQty: 0, realOutQty: 0, outQty: 0, lossQty: 0, stdQty: 0 }
      rows.set(key, row)
    }
    for (const field of ['planQty', 'mustQty', 'realOutQty', 'outQty', 'lossQty', 'stdQty']) {
      row[field] = Number(row[field] || 0) + Number(material[field] || 0)
    }
  }
  return Array.from(rows.values())
})

function selectTaskProduct(record) {
  activeProductEntryId.value = record?.entryId || null
}

function productRowClass(record) {
  return record?.entryId === activeProductEntryId.value ? 'row-active' : ''
}

async function openTaskDetail(record) {
  try {
    const detail = await fetchProductionTaskDetail(record.id)
    taskDetail.value = detail
    taskDetailVisible.value = true
  } catch (e) {
    Message.error('加载任务详情失败: ' + (e.message || '网络异常'))
    return
  }
  // 商品/材料分录实时查金蝶，避免本地快照与金蝶不一致
  kingdeeDetail.value = null
  activeProductEntryId.value = null
  materialTab.value = 'detail'
  kingdeeDetailLoading.value = true
  try {
    const live = await fetchProductionTaskKingdeeDetail(record.id)
    kingdeeDetail.value = live
    activeProductEntryId.value = live.products?.[0]?.entryId || null
  } catch (e) {
    Message.error('加载金蝶任务明细失败: ' + (e.message || '网络异常'))
  } finally {
    kingdeeDetailLoading.value = false
  }
}

// -------------------- 金蝶销售订单 --------------------
const saleOrderVisible = ref(false)
const saleOrderLoading = ref(false)
const saleOrder = ref(null)

async function openSaleOrder(record) {
  if (!record?.id) {
    Message.warning('该任务单未关联销售订单')
    return
  }
  saleOrder.value = null
  saleOrderVisible.value = true
  saleOrderLoading.value = true
  try {
    saleOrder.value = await fetchTaskSaleOrder(record.id)
  } catch (e) {
    Message.error('加载销售订单失败: ' + (e.message || '网络异常'))
  } finally {
    saleOrderLoading.value = false
  }
}

// -------------------- 拒绝任务 --------------------
const rejectVisible = ref(false)
const rejectSaving = ref(false)
const rejectReason = ref('')
const rejectTarget = ref(null)

function openReject(record) {
  rejectTarget.value = record
  rejectReason.value = ''
  rejectVisible.value = true
}

async function submitReject() {
  if (!rejectReason.value.trim()) {
    Message.warning('请填写拒绝原因')
    return false
  }
  rejectSaving.value = true
  try {
    await rejectProductionTask(rejectTarget.value.id, rejectReason.value.trim())
    Message.success('任务单已拒绝')
    rejectVisible.value = false
    await Promise.all([loadTasks(), loadSyncStatus()])
    return true
  } catch (e) {
    Message.error('拒绝任务失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    rejectSaving.value = false
  }
}

// -------------------- 关闭任务 / 任务行更多操作 --------------------
const closeTaskVisible = ref(false)
const closeTaskSaving = ref(false)
const closeTaskReason = ref('')
const closeTaskTarget = ref(null)

function handleTaskMore(record, key) {
  if (key === 'viewSchedule') {
    if (record.scheduleId) {
      openScheduleDetailById(record.scheduleId)
    }
    return
  }
  if (key === 'closeTask') {
    closeTaskTarget.value = record
    closeTaskReason.value = ''
    closeTaskVisible.value = true
  }
}

async function submitCloseTask() {
  if (!closeTaskReason.value.trim()) {
    Message.warning('请填写关闭原因')
    return false
  }
  closeTaskSaving.value = true
  try {
    await closeProductionTask(closeTaskTarget.value.id, closeTaskReason.value.trim())
    Message.success('任务单已关闭')
    closeTaskVisible.value = false
    await Promise.all([loadTasks(), loadSyncStatus()])
    return true
  } catch (e) {
    Message.error('关闭任务失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    closeTaskSaving.value = false
  }
}

// -------------------- 排产列表 --------------------
async function loadSchedules() {
  scheduleLoading.value = true
  try {
    const data = await fetchSchedules({
      page: scheduleQuery.page,
      size: scheduleQuery.size,
      keyword: scheduleQuery.keyword || undefined,
      status: scheduleQuery.status || undefined
    })
    schedules.value = data?.records || []
    scheduleTotal.value = data?.total || 0
  } catch (e) {
    Message.error('加载排产单失败: ' + (e.message || '网络异常'))
  } finally {
    scheduleLoading.value = false
  }
}

function searchSchedules() {
  scheduleQuery.page = 1
  loadSchedules()
}

function resetScheduleFilter() {
  scheduleQuery.keyword = ''
  scheduleQuery.status = undefined
  scheduleQuery.page = 1
  loadSchedules()
}

function handleSchedulePageChange(page) {
  scheduleQuery.page = page
  loadSchedules()
}

function handleSchedulePageSizeChange(size) {
  scheduleQuery.size = size
  scheduleQuery.page = 1
  loadSchedules()
}

// -------------------- 工段完工进度 --------------------
const sectionProgressVisible = ref(false)
const sectionProgressLoading = ref(false)
const sectionProgress = ref(null)
const expandedSections = ref([])
const focusSectionCode = ref(null)
const sectionDrawerTitle = computed(() => {
  const name = { CUT: '裁剪', SEW: '缝制', PACK: '包装' }[focusSectionCode.value]
  return name ? `工段完工进度 · ${name}` : '工段完工进度'
})

function isFocusSection(section) {
  return !!focusSectionCode.value && section?.sectionCode === focusSectionCode.value
}

function sectionKey(itemId, sectionCode) {
  return `${itemId}_${sectionCode}`
}

function isSectionExpanded(itemId, sectionCode) {
  return expandedSections.value.includes(sectionKey(itemId, sectionCode))
}

function toggleSection(itemId, sectionCode) {
  const key = sectionKey(itemId, sectionCode)
  const index = expandedSections.value.indexOf(key)
  if (index >= 0) {
    expandedSections.value.splice(index, 1)
  } else {
    expandedSections.value.push(key)
  }
}

async function openSectionProgress(id, sectionCode) {
  focusSectionCode.value = sectionCode || null
  sectionProgress.value = null
  expandedSections.value = []
  sectionProgressVisible.value = true
  sectionProgressLoading.value = true
  try {
    sectionProgress.value = await fetchScheduleSectionProgress(id)
    if (focusSectionCode.value) {
      for (const product of sectionProgress.value?.products || []) {
        const target = (product.sections || []).find((s) => s.sectionCode === focusSectionCode.value)
        if (target) {
          expandedSections.value.push(sectionKey(product.scheduleItemId, target.sectionCode))
        }
      }
    }
    await nextTick()
    if (focusSectionCode.value) {
      const el = document.querySelector(`.section-card[data-section-code="${focusSectionCode.value}"]`)
      el?.scrollIntoView({ block: 'center', behavior: 'smooth' })
    }
  } catch (e) {
    Message.error('加载工段进度失败: ' + (e.message || '网络异常'))
  } finally {
    sectionProgressLoading.value = false
  }
}

// -------------------- 排产单详情 --------------------
const scheduleDetailVisible = ref(false)
const scheduleDetail = ref(null)

async function openScheduleDetailById(id) {
  try {
    scheduleDetail.value = await fetchScheduleDetail(id)
    scheduleDetailVisible.value = true
  } catch (e) {
    Message.error('加载排产单详情失败: ' + (e.message || '网络异常'))
  }
}

// -------------------- 新建 / 编辑排产 --------------------
const scheduleVisible = ref(false)
const scheduleSaving = ref(false)
const scheduleForm = reactive({
  id: null,
  scheduleNo: '',
  taskId: null,
  taskBillNo: '',
  planStartDate: '',
  planEndDate: '',
  deliveryDate: '',
  remark: '',
  items: []
})

const scheduleTotalQty = computed(() =>
  scheduleForm.items.reduce((sum, item) => sum + Number(item.scheduleQty || 0), 0)
)

async function openScheduleCreate(record) {
  try {
    const detail = await fetchProductionTaskDetail(record.id)
    const items = (detail.items || [])
      .filter((item) => Number(item.remainingQty || 0) > 0)
      .map((item) => ({
        taskItemId: item.id,
        productNumber: item.productNumber,
        productName: item.productName,
        colorName: item.colorText || '',
        sizeCode: item.sizeText || '',
        planQty: Number(item.planQty || 0),
        scheduledQty: Number(item.scheduledQty || 0),
        maxQty: Number(item.remainingQty || 0),
        scheduleQty: Number(item.remainingQty || 0),
        remark: ''
      }))
    if (!items.length) {
      Message.warning('该任务单已全部排产，没有可排数量')
      return
    }
    Object.assign(scheduleForm, {
      id: null,
      scheduleNo: '',
      taskId: detail.id,
      taskBillNo: detail.billNo,
      planStartDate: detail.planStartDate || '',
      planEndDate: detail.planEndDate || '',
      deliveryDate: detail.planEndDate || '',
      remark: '',
      items
    })
    scheduleVisible.value = true
  } catch (e) {
    Message.error('加载可排明细失败: ' + (e.message || '网络异常'))
  }
}

async function openScheduleEdit(record) {
  try {
    const detail = await fetchScheduleDetail(record.id)
    const items = (detail.items || []).map((item) => {
      const currentQty = Number(item.scheduleQty || 0)
      const taskRemaining = Number(item.taskRemainingQty || 0)
      return {
        taskItemId: item.taskItemId,
        productNumber: item.productNumber,
        productName: item.productName,
        colorName: item.colorName || '',
        sizeCode: item.sizeCode || '',
        planQty: Number(item.taskPlanQty || 0),
        scheduledQty: Number(item.taskScheduledQty || 0),
        maxQty: taskRemaining + currentQty,
        scheduleQty: currentQty,
        remark: item.remark || ''
      }
    })
    Object.assign(scheduleForm, {
      id: detail.id,
      scheduleNo: detail.scheduleNo,
      taskId: detail.taskId,
      taskBillNo: detail.taskBillNo,
      planStartDate: detail.planStartDate || '',
      planEndDate: detail.planEndDate || '',
      deliveryDate: detail.deliveryDate || '',
      remark: detail.remark || '',
      items
    })
    scheduleVisible.value = true
  } catch (e) {
    Message.error('加载排产单失败: ' + (e.message || '网络异常'))
  }
}

async function submitSchedule() {
  if (!scheduleForm.planStartDate || !scheduleForm.planEndDate) {
    Message.warning('请选择计划开工与完工日期')
    return false
  }
  if (scheduleForm.planEndDate < scheduleForm.planStartDate) {
    Message.warning('计划完工日期不能早于开工日期')
    return false
  }
  const items = scheduleForm.items.filter((item) => Number(item.scheduleQty || 0) > 0)
  if (!items.length) {
    Message.warning('请至少填写一行排产数量')
    return false
  }
  const invalid = items.find((item) => Number(item.scheduleQty) > Number(item.maxQty || 0))
  if (invalid) {
    Message.warning(`商品 [${invalid.productNumber}] 排产数量超过可排数量`)
    return false
  }

  const payload = {
    taskId: scheduleForm.taskId,
    planStartDate: scheduleForm.planStartDate,
    planEndDate: scheduleForm.planEndDate,
    deliveryDate: scheduleForm.deliveryDate || null,
    remark: scheduleForm.remark || null,
    items: items.map((item) => ({
      taskItemId: item.taskItemId,
      scheduleQty: Number(item.scheduleQty),
      colorName: item.colorName || null,
      sizeCode: item.sizeCode || null,
      remark: item.remark || null
    }))
  }

  scheduleSaving.value = true
  try {
    if (scheduleForm.id) {
      await updateSchedule(scheduleForm.id, payload)
      Message.success('排产单已更新')
    } else {
      const created = await createSchedule(payload)
      Message.success(`排产单 ${created?.scheduleNo || ''} 已创建，可在「排产单」页签审核`)
    }
    scheduleVisible.value = false
    await Promise.all([loadTasks(), loadSchedules(), loadSyncStatus()])
    return true
  } catch (e) {
    Message.error('保存排产单失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    scheduleSaving.value = false
  }
}

/**
 * 排产单弹窗确认动作：失败时保留弹窗并提示原因
 */
function confirmScheduleAction({ title, content, okText, okButtonProps, action, successText, reloadTasks }) {
  Modal.confirm({
    title,
    content,
    okText,
    okButtonProps,
    onOk: async () => {
      try {
        await action()
        Message.success(successText)
        await (reloadTasks ? Promise.all([loadTasks(), loadSchedules()]) : loadSchedules())
      } catch (e) {
        Message.error(e.message || '操作失败')
        return false
      }
    }
  })
}

function handleStartSchedule(record) {
  const resumed = record.status === 'PAUSED'
  confirmScheduleAction({
    title: resumed ? '排产单恢复开工' : '排产单开工',
    content: resumed
      ? `确认排产单 ${record.scheduleNo} 恢复生产？恢复后回到生产中状态。`
      : `确认排产单 ${record.scheduleNo} 开始生产？开工后进入生产执行。`,
    okText: resumed ? '确认恢复' : '确认开工',
    action: () => (resumed ? resumeSchedule(record.id) : startSchedule(record.id)),
    successText: resumed ? '排产单已恢复开工' : '排产单已开工'
  })
}

function handlePauseSchedule(record) {
  confirmScheduleAction({
    title: '排产单暂停',
    content: `确认暂停排产单 ${record.scheduleNo}？暂停后可随时恢复开工。`,
    okText: '确认暂停',
    action: () => pauseSchedule(record.id),
    successText: '排产单已暂停'
  })
}

function handleFinishSchedule(record) {
  const finished = Number(record.finishedQty || 0)
  const plan = Number(record.totalPlanQty || 0)
  const remain = Math.max(0, plan - finished)
  const notComplete = remain > 0
  confirmScheduleAction({
    title: notComplete ? '排产单尚未完工' : '排产单完工',
    content: notComplete
      ? `排产单 ${record.scheduleNo} 当前成品 ${formatQty(finished)} / ${formatQty(plan)} 件，还有 ${formatQty(remain)} 件未完成。确定仍要完工吗？`
      : `确认排产单 ${record.scheduleNo} 已完工？完工后不可再流转。`,
    okText: notComplete ? '仍要完工' : '确认完工',
    okButtonProps: notComplete ? { status: 'danger' } : undefined,
    action: () => finishSchedule(record.id),
    successText: '排产单已完工'
  })
}

function handleScheduleMore(record, key) {
  if (key === 'audit') {
    confirmScheduleAction({
      title: '审核排产单',
      content: `确认审核排产单 ${record.scheduleNo}？审核后进入待开工状态。`,
      okText: '确认审核',
      action: () => auditSchedule(record.id),
      successText: '排产单已审核'
    })
    return
  }
  if (key === 'unaudit') {
    confirmScheduleAction({
      title: '弃审排产单',
      content: `确认弃审排产单 ${record.scheduleNo}？弃审后退回草稿，可继续编辑或删除。`,
      okText: '确认弃审',
      action: () => unauditSchedule(record.id),
      successText: '排产单已弃审'
    })
    return
  }
  if (key === 'delete') {
    confirmScheduleAction({
      title: '删除排产单',
      content: `确认删除草稿排产单 ${record.scheduleNo}？删除后将释放占用的排产数量。`,
      okText: '删除',
      okButtonProps: { status: 'danger' },
      action: () => deleteSchedule(record.id),
      successText: '排产单已删除',
      reloadTasks: true
    })
    return
  }
  if (key === 'close') {
    closeScheduleTarget.value = record
    closeScheduleReason.value = ''
    closeScheduleVisible.value = true
  }
}

// -------------------- 关闭排产单 --------------------
const closeScheduleVisible = ref(false)
const closeScheduleSaving = ref(false)
const closeScheduleReason = ref('')
const closeScheduleTarget = ref(null)

async function submitCloseSchedule() {
  if (!closeScheduleReason.value.trim()) {
    Message.warning('请填写关闭原因')
    return false
  }
  closeScheduleSaving.value = true
  try {
    await closeSchedule(closeScheduleTarget.value.id, closeScheduleReason.value.trim())
    Message.success('排产单已关闭，占用的排产数量已释放')
    closeScheduleVisible.value = false
    await Promise.all([loadTasks(), loadSchedules()])
    return true
  } catch (e) {
    Message.error('关闭排产单失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    closeScheduleSaving.value = false
  }
}

// -------------------- 排产单备注 --------------------
const remarkDrawerVisible = ref(false)
const remarkLoading = ref(false)
const remarkSaving = ref(false)
const remarkTarget = ref(null)
const remarkContent = ref('')
const remarks = ref([])

async function openScheduleRemark(record) {
  remarkTarget.value = record
  remarkContent.value = ''
  remarks.value = []
  remarkDrawerVisible.value = true
  await loadScheduleRemarks()
}

async function loadScheduleRemarks() {
  if (!remarkTarget.value?.id) return
  remarkLoading.value = true
  try {
    remarks.value = (await fetchScheduleRemarks(remarkTarget.value.id)) || []
  } catch (e) {
    Message.error('加载备注失败: ' + (e.message || '网络异常'))
  } finally {
    remarkLoading.value = false
  }
}

async function submitScheduleRemark() {
  const content = remarkContent.value.trim()
  if (!content) {
    Message.warning('请填写备注内容')
    return
  }
  remarkSaving.value = true
  try {
    await addScheduleRemark(remarkTarget.value.id, content)
    remarkContent.value = ''
    Message.success('备注已添加')
    await loadScheduleRemarks()
    await loadSchedules()
    if (scheduleDetailVisible.value && scheduleDetail.value?.id === remarkTarget.value.id) {
      scheduleDetail.value = await fetchScheduleDetail(remarkTarget.value.id)
    }
  } catch (e) {
    Message.error('添加备注失败: ' + (e.message || '网络异常'))
  } finally {
    remarkSaving.value = false
  }
}

// -------------------- 页签与初始化 --------------------
function handleTabChange(key) {
  if (key === 'schedules') {
    loadSchedules()
  } else {
    loadTasks()
  }
  nextTick(measureHeights)
}

onMounted(() => {
  loadTasks()
  loadSyncStatus()
  nextTick(() => {
    measureHeights()
    if (window.ResizeObserver) {
      resizeObserver = new ResizeObserver(() => measureHeights())
      ;[taskTableWrap.value, scheduleTableWrap.value].forEach((el) => el && resizeObserver.observe(el))
    }
  })
})

onBeforeUnmount(() => {
  if (resizeObserver) {
    resizeObserver.disconnect()
  }
})
</script>

<style scoped>
.page-tabs {
  width: 100%;
}

.page-tabs :deep(.arco-tabs-header) {
  margin-bottom: 0;
  height: 34px;
}

/* 页签仅作为导航使用，隐藏空的内容容器，避免占用表格高度 */
.page-tabs :deep(.arco-tabs-content) {
  display: none;
}

.filter-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 保证内容区拿到确定高度，避免百分比高度在 flex 容器中被解析为 auto */
:global(.page-body:has(> .page-content)) {
  display: flex;
  flex-direction: column;
}

.page-content {
  flex: 1;
  min-height: 0;
  min-width: 0;
  display: flex;
}

.tab-panel {
  flex: 1;
  min-height: 0;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 14px 16px;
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

.sync-tip {
  font-size: 12px;
  color: var(--color-text-3);
  white-space: nowrap;
}

.pending-count {
  color: rgb(var(--orange-6));
}

.table-wrap {
  flex: 1;
  min-height: 160px;
  min-width: 0;
  overflow: hidden;
}

/* 表体高度与可视区域一致：行少时也占满高度，横向滚动条固定在表格底部（分页上方） */
.table-wrap :deep(.arco-table-body) {
  min-height: var(--table-body-height) !important;
}

/* 空数据时 Arco 会把横向滚动条渲染在表头下方，这里隐藏表头滚动条，
   统一使用表体底部的横向滚动条 */
.table-wrap :deep(.arco-table.arco-table-empty .arco-table-header) {
  overflow-x: hidden;
  scrollbar-width: none;
}

.table-wrap :deep(.arco-table.arco-table-empty .arco-table-header::-webkit-scrollbar) {
  display: none;
  height: 0;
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

.product-text {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sale-order-link {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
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

/* 排产单列表关键信息：提高对比度，避免浅灰看不清 */
.cell-num {
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-1);
}

.cell-sep {
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 13px;
  color: var(--color-text-2);
}

.finish-progress-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
}

.finish-progress-track {
  width: 100%;
  height: 6px;
  background: var(--color-fill-2);
  border-radius: 3px;
  overflow: hidden;
}

.finish-progress-bar {
  height: 100%;
  background: rgb(var(--primary-6));
  border-radius: 3px;
  transition: width 0.2s;
}

.finish-progress-text {
  font-size: 11px;
  color: var(--color-text-2);
  white-space: nowrap;
}

.detail-finish-progress {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 180px;
}

.detail-finish-progress > span {
  font-size: 13px;
  white-space: nowrap;
}

.cell-date {
  font-size: 13px;
  color: var(--color-text-2);
}

.nowrap-value {
  white-space: nowrap;
}

.cell-date.strong {
  font-weight: 600;
  color: var(--color-text-1);
}

.op-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  white-space: nowrap;
}

.op-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.dropdown-arrow {
  font-size: 12px;
  margin-left: 2px;
}

.detail-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
  padding-top: 4px;
}

/* 任务详情：上下两个固定高度面板，点击商品行切换材料明细 */
.detail-split {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-panel {
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  background: var(--color-bg-1);
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 38px;
  padding: 8px 12px;
  background: var(--color-fill-1);
  border-bottom: 1px solid var(--color-border-2);
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.panel-meta {
  font-size: 12px;
  font-weight: 400;
  color: var(--color-text-3);
}

.panel-extra {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 表格主体固定高度：scoped 样式需用 :deep 才能作用到 Arco 表格内部 */
.product-panel :deep(.arco-table-body),
.material-panel-box :deep(.arco-table-body) {
  overflow-y: auto;
  height: 210px !important;
  min-height: 210px !important;
}

.material-panel-box :deep(.arco-table-body) {
  height: 240px !important;
  min-height: 240px !important;
}

.detail-panel :deep(.arco-table-tr.row-active > td) {
  background: var(--color-primary-light-1) !important;
}

.cell-stack {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.cell-main {
  color: var(--color-text-1);
}

.cell-sub {
  font-size: 11px;
  color: var(--color-text-3);
}

.detail-panel :deep(.arco-tabs-content) {
  padding: 0;
}

.detail-panel :deep(.arco-tabs-content-item) {
  padding: 0;
}

.section-hint {
  font-weight: 400;
  font-size: 12px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 0 16px;
}

.schedule-table {
  max-height: 300px;
  overflow: hidden;
}

.total-row {
  display: flex;
  justify-content: flex-end;
  align-items: baseline;
  gap: 6px;
  padding-top: 10px;
  font-size: 13px;
  color: var(--color-text-2);
}

.total-value {
  font-size: 18px;
  font-weight: 700;
  color: rgb(var(--primary-6));
  font-family: monospace, SFMono-Regular, Consolas;
}

.stock-ok {
  color: rgb(var(--green-6));
  font-weight: 600;
}

.loading-placeholder {
  padding: 40px 0;
  text-align: center;
  color: var(--color-text-3);
  font-size: 13px;
}

.section-tip {
  margin-bottom: 16px;
  padding: 10px 12px;
  border-radius: 4px;
  background: var(--color-fill-2);
  color: var(--color-text-3);
  font-size: 12px;
  line-height: 1.6;
}

.empty-product {
  padding: 30px 0;
  text-align: center;
  color: var(--color-text-3);
}

.section-product {
  margin-bottom: 20px;
  padding: 14px 16px;
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
}

.section-product-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.section-product-title {
  font-size: 14px;
}

.section-sub {
  margin-left: 12px;
  font-size: 12px;
}

.section-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}

.section-card {
  border: 1px solid var(--color-border-2);
  border-radius: 5px;
  overflow: hidden;
}

.section-card-focused {
  border-color: rgb(var(--primary-6));
  box-shadow: 0 0 0 1px rgb(var(--primary-6));
}

.section-card-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  background: var(--color-fill-1);
  cursor: pointer;
  user-select: none;
}

.section-card-head:hover {
  background: var(--color-fill-2);
}

.section-arrow {
  font-size: 12px;
  color: var(--color-text-3);
}

.section-name {
  font-weight: 600;
  font-size: 13px;
}

.section-count {
  margin-left: auto;
  font-size: 12px;
  color: var(--color-text-3);
}

.product-finish {
  display: flex;
  align-items: center;
  gap: 10px;
}

.product-finish > :first-child {
  flex: 1;
}

.product-finish-text {
  min-width: 190px;
  text-align: right;
  font-size: 12px;
  color: var(--color-text-3);
}

.section-progress {
  padding: 0 10px 2px;
}

.section-progress-text {
  padding: 0 10px 8px;
  font-size: 12px;
  color: var(--color-text-3);
}

.step-progress-cell {
  width: 185px;
}

.step-track {
  display: inline-block;
  width: 78px;
  vertical-align: middle;
}

.step-progress-text {
  margin-left: 8px;
  font-size: 12px;
  color: var(--color-text-3);
  vertical-align: middle;
  white-space: nowrap;
}

.section-body {
  border-top: 1px solid var(--color-border-2);
  padding: 8px 10px 10px;
  height: 212px;
  overflow-y: auto;
}

.cut-plan-summary {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  padding: 6px 8px;
  border-radius: 3px;
  background: var(--color-fill-2);
  color: var(--color-text-2);
  font-size: 12px;
}

.step-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.step-table th,
.step-table td {
  padding: 5px 4px;
  border-bottom: 1px solid var(--color-border-1);
  white-space: nowrap;
}

.step-table th {
  color: var(--color-text-3);
  font-weight: 500;
  background: var(--color-fill-1);
}

/* -------------------- 排产单备注抽屉 -------------------- */
.remark-drawer {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 100%;
}

.remark-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 4px;
  background: var(--color-fill-1);
}

.remark-summary > div {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.remark-compose {
  padding: 12px;
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  background: var(--color-fill-1);
}

.remark-compose-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
  font-size: 12px;
}

.remark-section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.remark-timeline {
  padding-top: 4px;
}

.remark-card {
  padding: 10px 12px;
  border: 1px solid var(--color-border-2);
  border-radius: 5px;
  background: var(--color-bg-1);
}

.remark-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 6px;
}

.remark-author {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.remark-time {
  font-size: 11px;
  color: var(--color-text-4);
  font-family: monospace, SFMono-Regular, Consolas;
}

.remark-card-content {
  font-size: 13px;
  line-height: 1.7;
  color: var(--color-text-2);
  white-space: pre-wrap;
  word-break: break-word;
}

@media (max-width: 1280px) {
  .section-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
