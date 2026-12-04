<template>
  <PageLayout>
    <template #toolbar>
      <a-tabs v-model:active-key="activeTab" type="line" class="page-tabs" @change="handleTabChange">
        <a-tab-pane key="dispatch" title="委外发出" />
        <a-tab-pane key="receive" title="委外回收" />
      </a-tabs>
    </template>

    <div class="page-content">
      <!-- ==================== 委外发出 ==================== -->
      <div v-show="activeTab === 'dispatch'" class="tab-panel">
        <div class="filter-bar">
          <a-input v-model="query.keyword" placeholder="委外单号" allow-clear style="width: 260px" @press-enter="search" />
          <a-select v-model="query.factoryId" placeholder="全部工厂" allow-clear allow-search style="width: 200px" :options="factoryOptions" />
          <a-button type="primary" @click="search">查询</a-button>
          <div class="filter-right">
            <a-button type="primary" @click="openCreate()">
              <template #icon><icon-plus /></template>新增委外
            </a-button>
          </div>
        </div>
        <div ref="orderWrap" class="table-wrap">
          <a-table :data="rows" :loading="loading" :pagination="false" row-key="id" :scroll="{ x: 2380, y: orderHeight }">
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (current - 1) * pageSize + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="委外单号" :width="170"><template #cell="{ record }"><span class="mono bold">{{ record.orderNo }}</span></template></a-table-column>
              <a-table-column title="委外工厂" :width="180" ellipsis><template #cell="{ record }">{{ record.factoryName }}</template></a-table-column>
              <a-table-column title="委外类型" :width="110" align="center"><template #cell="{ record }">{{ outsourceTypeLabel(record.outsourceType) }}</template></a-table-column>
              <a-table-column title="加工工序" :width="140" ellipsis><template #cell="{ record }">{{ record.processName || '-' }}</template></a-table-column>
              <a-table-column title="优先级" :width="90" align="center">
                <template #cell="{ record }">
                  <a-tag v-if="record.priority === 'URGENT'" color="red" size="small">加急</a-tag>
                  <span v-else class="text-muted">普通</span>
                </template>
              </a-table-column>
              <a-table-column title="扎数" :width="80" align="right"><template #cell="{ record }">{{ record.bundleCount ?? 0 }}</template></a-table-column>
              <a-table-column title="发出件数" :width="100" align="right"><template #cell="{ record }">{{ formatQty(record.totalQty) }}</template></a-table-column>
              <a-table-column title="已回收" :width="100" align="right"><template #cell="{ record }">{{ formatQty(record.returnedQty) }}</template></a-table-column>
              <a-table-column title="回收进度" :width="110" align="center">
                <template #cell="{ record }">
                  <span class="mono">{{ record.returnedBundleCount ?? 0 }}/{{ record.bundleCount ?? 0 }}</span>
                </template>
              </a-table-column>
              <a-table-column title="发出时间" :width="160"><template #cell="{ record }">{{ formatTime(record.sendTime) }}</template></a-table-column>
              <a-table-column title="预计回厂" :width="120"><template #cell="{ record }">{{ record.expectReturnTime || '-' }}</template></a-table-column>
              <a-table-column title="最近回收" :width="160"><template #cell="{ record }">{{ formatTime(record.lastReturnTime) }}</template></a-table-column>
              <a-table-column title="状态" :width="120" align="center">
                <template #cell="{ record }">
                  <a-tag :color="orderStatusInfo(record.status).color" size="small">{{ orderStatusInfo(record.status).label }}</a-tag>
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="220" fixed="right" align="center">
                <template #cell="{ record }">
                  <a-button type="text" size="small" @click="openDetail(record)">查看</a-button>
                  <template v-if="record.status === 'DRAFT'">
                    <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
                    <a-button type="text" size="small" @click="doSend(record)">发出</a-button>
                  </template>
                  <a-button v-if="canReceive(record)" type="text" size="small" @click="openReceive(record)">回收</a-button>
                  <a-button v-if="record.status === 'OUTSOURCING'" type="text" size="small" status="danger" @click="doCancel(record)">取消</a-button>
                  <a-button v-if="record.status === 'REWORK'" type="text" size="small" @click="doResend(record)">再发出</a-button>
                  <a-button v-if="record.status === 'REWORK'" type="text" size="small" status="danger" @click="doClose(record)">结束</a-button>
                  <a-button v-if="record.status === 'DRAFT' || record.status === 'CANCELLED'" type="text" size="small" status="danger" @click="doDelete(record)">删除</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>

      <!-- ==================== 委外回收 ==================== -->
      <div v-show="activeTab === 'receive'" class="tab-panel">
        <div class="filter-bar">
          <a-input v-model="returnQuery.keyword" placeholder="回收单号" allow-clear style="width: 260px" @press-enter="loadReturns" />
          <a-select v-model="returnQuery.factoryId" placeholder="全部工厂" allow-clear allow-search style="width: 200px" :options="factoryOptions" />
          <a-button type="primary" @click="loadReturns">查询</a-button>
          <div class="filter-right">
            <a-button type="primary" @click="openNewReturn">
              <template #icon><icon-plus /></template>新增回收
            </a-button>
          </div>
        </div>
        <div ref="returnWrap" class="table-wrap">
          <a-table :data="returnRows" :loading="returnLoading" :pagination="false" row-key="id" :scroll="{ x: 1500, y: returnHeight }">
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (returnCurrent - 1) * returnPageSize + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="回收单号" :width="170"><template #cell="{ record }"><span class="mono bold">{{ record.returnNo }}</span></template></a-table-column>
              <a-table-column title="委外单号" :width="170"><template #cell="{ record }"><span class="mono">{{ record.orderNo }}</span></template></a-table-column>
              <a-table-column title="委外工厂" :width="180" ellipsis><template #cell="{ record }">{{ record.factoryName }}</template></a-table-column>
              <a-table-column title="回收时间" :width="160"><template #cell="{ record }">{{ formatTime(record.returnTime) }}</template></a-table-column>
              <a-table-column title="回收人" :width="110"><template #cell="{ record }">{{ record.returnBy || '-' }}</template></a-table-column>
              <a-table-column title="回收件数" :width="100" align="right"><template #cell="{ record }">{{ formatQty(record.totalQty) }}</template></a-table-column>
              <a-table-column title="扎数" :width="80" align="right"><template #cell="{ record }">{{ record.itemCount ?? 0 }}</template></a-table-column>
              <a-table-column title="状态" :width="120" align="center">
                <template #cell="{ record }">
                  <a-tag :color="returnStatusInfo(record.status).color" size="small">{{ returnStatusInfo(record.status).label }}</a-tag>
                </template>
              </a-table-column>
              <a-table-column title="操作" :width="230" fixed="right" align="center">
                <template #cell="{ record }">
                  <a-button type="text" size="small" @click="openReturnDetail(record)">查看</a-button>
                  <a-button type="text" size="small" status="danger" @click="doDeleteReturn(record)">删除</a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </div>
      </div>

    </div>

    <template #footer>
      <a-pagination
        v-if="activeTab === 'dispatch'"
        :total="total" :current="current" :page-size="pageSize" :page-size-options="[10, 20, 50]"
        show-total show-jumper show-page-size
        @change="handlePageChange" @page-size-change="handlePageSizeChange"
      />
      <a-pagination
        v-else-if="activeTab === 'receive'"
        :total="returnTotal" :current="returnCurrent" :page-size="returnPageSize" :page-size-options="[10, 20, 50]"
        show-total show-jumper show-page-size
        @change="handleReturnPageChange" @page-size-change="handleReturnPageSizeChange"
      />
    </template>
  </PageLayout>

  <!-- ==================== 新增 / 编辑委外单 ==================== -->
  <a-modal
    v-model:visible="createVisible"
    :title="createEditingId ? '编辑委外单' : '新增委外发出'"
    :on-before-ok="submitCreate"
    :ok-loading="createSaving"
    :ok-text="createEditingId ? '保存' : '保存草稿'"
    :mask-closable="false"
    width="min(1180px, 96vw)"
    unmount-on-close
  >
    <a-form :model="createForm" layout="vertical">
      <div class="form-grid-3">
        <a-form-item label="委外工厂" required>
          <a-select v-model="createForm.factoryId" placeholder="请选择工厂" allow-search :options="factoryOptions" @change="onFactoryChange" />
          <div v-if="selectedFactoryCaps" class="field-hint">可承接：{{ selectedFactoryCaps }}</div>
        </a-form-item>
        <a-form-item label="委外类型" required>
          <a-select v-model="createForm.outsourceType" placeholder="请选择委外类型" :options="OUTSOURCE_TYPE_OPTIONS" />
        </a-form-item>
        <a-form-item label="加工工序/工艺">
          <a-input v-model="createForm.processName" placeholder="如：车缝、锁边、印花、洗水" :max-length="128" />
        </a-form-item>
        <a-form-item label="工厂联系人">
          <a-input v-model="createForm.contactPerson" placeholder="选工厂后自动带出" :max-length="64" />
        </a-form-item>
        <a-form-item label="联系电话">
          <a-input v-model="createForm.contactPhone" placeholder="选工厂后自动带出" :max-length="32" />
        </a-form-item>
        <a-form-item label="优先级">
          <a-radio-group v-model="createForm.priority" type="button">
            <a-radio value="NORMAL">普通</a-radio>
            <a-radio value="URGENT">加急</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item label="预计回厂日期">
          <a-date-picker v-model="createForm.expectReturnTime" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
        <a-form-item label="制单人">
          <a-input :model-value="currentUserName" disabled />
        </a-form-item>
        <a-form-item label="制单日期">
          <a-input :model-value="today" disabled />
        </a-form-item>
      </div>
      <a-form-item label="工艺要求/加工说明">
        <a-textarea
          v-model="createForm.processRequire"
          :max-length="500"
          :auto-size="{ minRows: 2, maxRows: 4 }"
          placeholder="面料、工艺、包装等特殊要求，会随委外单一起下发"
        />
      </a-form-item>
    </a-form>

    <div class="detail-section">
      <div class="detail-head">
        <span class="detail-title">扎包明细</span>
        <span class="detail-stat">已选 <b>{{ selectedBundles.length }}</b> 扎 · 合计 <b>{{ formatQty(selectedTotalQty) }}</b> 件</span>
        <a-button type="outline" size="small" @click="openPicker()">
          <template #icon><icon-plus /></template>选择扎包
        </a-button>
      </div>
      <a-table
        class="detail-table"
        :data="selectedBundles"
        :pagination="false"
        row-key="id"
        size="small"
        :bordered="{ cell: true }"
        :scroll="{ y: 200 }"
      >
        <template #columns>
          <a-table-column title="序号" :width="60" align="center">
            <template #cell="{ rowIndex }">{{ rowIndex + 1 }}</template>
          </a-table-column>
          <a-table-column title="扎号" :width="150"><template #cell="{ record }"><span class="mono">{{ record.bundleNo }}</span></template></a-table-column>
          <a-table-column title="商品" :width="220" ellipsis><template #cell="{ record }">{{ record.productName || '-' }} <span class="text-muted">[{{ record.productNumber }}]</span></template></a-table-column>
          <a-table-column title="颜色" :width="100" align="center"><template #cell="{ record }">{{ record.colorName || '-' }}</template></a-table-column>
          <a-table-column title="尺码" :width="80" align="center"><template #cell="{ record }">{{ record.sizeCode || '-' }}</template></a-table-column>
          <a-table-column title="件数" :width="90" align="right"><template #cell="{ record }">{{ formatQty(record.qty) }}</template></a-table-column>
          <a-table-column title="状态" :width="100" align="center"><template #cell="{ record }">{{ enumLabel('bundleStatus', record.status) }}</template></a-table-column>
          <a-table-column title="操作" :width="80" align="center">
            <template #cell="{ record }">
              <a-button type="text" size="small" status="danger" @click="removeSelected(record.id)">移除</a-button>
            </template>
          </a-table-column>
        </template>
        <template #empty>
          <div class="detail-empty">还没有选择扎包，点击右上角「选择扎包」</div>
        </template>
      </a-table>
    </div>
  </a-modal>

  <!-- ==================== 扎包选择 ==================== -->
  <a-modal
    v-model:visible="pickerVisible"
    title="选择扎包"
    :on-before-ok="confirmPicker"
    ok-text="确定"
    :mask-closable="false"
    width="min(1180px, 96vw)"
    unmount-on-close
  >
    <div class="picker-toolbar">
      <a-input v-model="pickerQuery" placeholder="搜索扎号 / 商品编码 / 商品名称" allow-clear style="width: 280px" @press-enter="pickerSearch" />
      <a-button type="primary" @click="pickerSearch">查询</a-button>
      <span class="picker-stat">已勾选 <b>{{ pickerSelectedIds.length }}</b> 扎</span>
    </div>
    <a-table
      class="picker-table"
      :data="pickerRows"
      :loading="pickerLoading"
      :pagination="false"
      row-key="id"
      size="small"
      :row-selection="pickerRowSelection"
      :scroll="{ y: 400 }"
      @select="onPickerSelect"
      @select-all="onPickerSelectAll"
    >
      <template #columns>
        <a-table-column title="扎号" :width="150"><template #cell="{ record }"><span class="mono">{{ record.bundleNo }}</span></template></a-table-column>
        <a-table-column title="商品" :width="220" ellipsis><template #cell="{ record }">{{ record.productName || '-' }} <span class="text-muted">[{{ record.productNumber }}]</span></template></a-table-column>
        <a-table-column title="颜色" :width="100" align="center"><template #cell="{ record }">{{ record.colorName || '-' }}</template></a-table-column>
        <a-table-column title="尺码" :width="80" align="center"><template #cell="{ record }">{{ record.sizeCode || '-' }}</template></a-table-column>
        <a-table-column title="件数" :width="90" align="right"><template #cell="{ record }">{{ formatQty(record.qty) }}</template></a-table-column>
        <a-table-column title="状态" :width="100" align="center"><template #cell="{ record }">{{ enumLabel('bundleStatus', record.status) }}</template></a-table-column>
      </template>
    </a-table>
    <div class="picker-pager">
      <a-pagination
        :total="pickerTotal" :current="pickerPage" :page-size="pickerPageSize"
        :page-size-options="[10, 20, 50]" show-total show-jumper show-page-size
        @change="onPickerPageChange" @page-size-change="onPickerPageSizeChange"
      />
    </div>
  </a-modal>

  <!-- ==================== 委外回收登记 ==================== -->
  <a-modal
    v-model:visible="receiveVisible"
    title="委外回收登记"
    :on-before-ok="submitReceive"
    :ok-loading="receiveSaving"
    ok-text="确认回收"
    :mask-closable="false"
    width="min(960px, 94vw)"
    unmount-on-close
  >
    <a-form layout="vertical" style="margin-bottom: 4px">
      <a-form-item label="委外单" required>
        <a-select
          v-model="receiveOrderId"
          placeholder="选择需要回收的委外单"
          allow-search
          :options="receiveOrderOptions"
          :disabled="receivePreset"
          @change="onReceiveOrderChange"
        />
      </a-form-item>
    </a-form>
    <div class="inspect-summary">
      <template v-if="receiveTarget">
        委外单号 <span class="mono bold">{{ receiveTarget.orderNo }}</span>
        · 工厂 {{ receiveTarget.factoryName }}
        · 已回收 {{ formatQty(receiveTarget.returnedQty) }} / 发出 {{ formatQty(receiveTarget.totalQty) }} 件
      </template>
      <span v-else class="text-muted">选择委外单后显示单号、工厂与回收进度</span>
    </div>
    <div class="picker-toolbar">
      <span class="detail-title">本次回收扎包</span>
      <span class="picker-stat">已勾选 <b>{{ receiveSelectedIds.length }}</b> 扎</span>
    </div>
    <a-table
      class="receive-table"
      :data="receiveItems"
      :pagination="false"
      row-key="id"
      size="small"
      :row-selection="receiveRowSelection"
      :scroll="{ y: 180 }"
      @select="onReceiveSelect"
      @select-all="onReceiveSelectAll"
    >
      <template #columns>
        <a-table-column title="扎号" :width="150"><template #cell="{ record }"><span class="mono">{{ record.bundleNo }}</span></template></a-table-column>
        <a-table-column title="商品" :width="220" ellipsis><template #cell="{ record }">{{ record.productName || '-' }} <span class="text-muted">[{{ record.productNumber }}]</span></template></a-table-column>
        <a-table-column title="颜色" :width="100" align="center"><template #cell="{ record }">{{ record.colorName || '-' }}</template></a-table-column>
        <a-table-column title="尺码" :width="80" align="center"><template #cell="{ record }">{{ record.sizeCode || '-' }}</template></a-table-column>
        <a-table-column title="发出件数" :width="100" align="right"><template #cell="{ record }">{{ formatQty(record.qty) }}</template></a-table-column>
      </template>
      <template #empty>
        <div class="detail-empty">{{ receiveTarget ? '该委外单没有待回收的扎' : '请先选择委外单' }}</div>
      </template>
    </a-table>
    <a-form :model="receiveForm" layout="vertical" style="margin-top: 12px">
      <a-form-item label="备注">
        <a-input v-model="receiveForm.remark" placeholder="选填" />
      </a-form-item>
    </a-form>
    <div class="form-tip">按整扎回收；本次只回部分扎时，委外单状态会变为「部分回收」。</div>
  </a-modal>

  <!-- ==================== 委外单详情抽屉 ==================== -->
  <a-drawer v-model:visible="detailVisible" title="委外单详情" :width="960" :footer="false" unmount-on-close>
    <a-spin :loading="detailLoading" style="width: 100%">
      <template v-if="detail">
        <a-descriptions :column="3" size="small" bordered>
          <a-descriptions-item label="委外单号"><span class="mono bold">{{ detail.order.orderNo }}</span></a-descriptions-item>
          <a-descriptions-item label="委外工厂">{{ detail.order.factoryName }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="orderStatusInfo(detail.order.status).color" size="small">{{ orderStatusInfo(detail.order.status).label }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="委外类型">{{ outsourceTypeLabel(detail.order.outsourceType) }}</a-descriptions-item>
          <a-descriptions-item label="加工工序">{{ detail.order.processName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="优先级">{{ detail.order.priority === 'URGENT' ? '加急' : '普通' }}</a-descriptions-item>
          <a-descriptions-item label="发出件数">{{ formatQty(detail.order.totalQty) }}</a-descriptions-item>
          <a-descriptions-item label="已回收">{{ formatQty(detail.order.returnedQty) }}</a-descriptions-item>
<!--          <a-descriptions-item label="已质检">{{ formatQty(detail.order.inspectedQty) }}</a-descriptions-item>-->
          <a-descriptions-item label="发出时间">{{ formatTime(detail.order.sendTime) }}</a-descriptions-item>
          <a-descriptions-item label="预计回厂">{{ detail.order.expectReturnTime || '-' }}</a-descriptions-item>
          <a-descriptions-item label="最近回收">{{ formatTime(detail.order.lastReturnTime) }}</a-descriptions-item>
          <a-descriptions-item label="联系人">{{ detail.order.contactPerson || '-' }}</a-descriptions-item>
          <a-descriptions-item label="联系电话">{{ detail.order.contactPhone || '-' }}</a-descriptions-item>
<!--          <a-descriptions-item label="质检结果">{{ qcLabel(detail.order.qcResult) }}</a-descriptions-item>-->
          <a-descriptions-item label="工艺要求" :span="3">{{ detail.order.processRequire || '-' }}</a-descriptions-item>
          <a-descriptions-item label="备注" :span="3">{{ detail.order.remark || '-' }}</a-descriptions-item>
        </a-descriptions>

        <div class="drawer-section-title">扎包明细（{{ detail.items?.length || 0 }} 扎）</div>
        <a-table :data="detail.items" :pagination="false" row-key="id" size="small" :bordered="{ cell: true }" :scroll="{ y: 260 }">
          <template #columns>
            <a-table-column title="扎号" :width="140"><template #cell="{ record }"><span class="mono">{{ record.bundleNo }}</span></template></a-table-column>
            <a-table-column title="商品" :width="200" ellipsis><template #cell="{ record }">{{ record.productName || '-' }} <span class="text-muted">[{{ record.productNumber }}]</span></template></a-table-column>
            <a-table-column title="颜色" :width="90" align="center"><template #cell="{ record }">{{ record.colorName || '-' }}</template></a-table-column>
            <a-table-column title="尺码" :width="70" align="center"><template #cell="{ record }">{{ record.sizeCode || '-' }}</template></a-table-column>
            <a-table-column title="件数" :width="90" align="right"><template #cell="{ record }">{{ formatQty(record.qty) }}</template></a-table-column>
            <a-table-column title="已回收" :width="90" align="right"><template #cell="{ record }">{{ formatQty(record.returnedQty) }}</template></a-table-column>
            <a-table-column title="状态" :width="100" align="center"><template #cell="{ record }">{{ itemStatusLabel(record.status) }}</template></a-table-column>
<!--            <a-table-column title="质检" :width="90" align="center"><template #cell="{ record }">{{ qcLabel(record.qcResult) }}</template></a-table-column>-->
          </template>
        </a-table>

        <div class="drawer-section-title">回收单（{{ detail.returns?.length || 0 }} 张）</div>
        <a-table :data="detail.returns" :pagination="false" row-key="id" size="small" :bordered="{ cell: true }" :scroll="{ y: 200 }">
          <template #columns>
            <a-table-column title="回收单号" :width="160"><template #cell="{ record }"><span class="mono">{{ record.returnNo }}</span></template></a-table-column>
            <a-table-column title="回收时间" :width="150"><template #cell="{ record }">{{ formatTime(record.returnTime) }}</template></a-table-column>
            <a-table-column title="回收人" :width="100"><template #cell="{ record }">{{ record.returnBy || '-' }}</template></a-table-column>
            <a-table-column title="回收件数" :width="90" align="right"><template #cell="{ record }">{{ formatQty(record.totalQty) }}</template></a-table-column>
            <a-table-column title="扎数" :width="70" align="right"><template #cell="{ record }">{{ record.itemCount ?? 0 }}</template></a-table-column>
            <a-table-column title="状态" :width="110" align="center">
              <template #cell="{ record }">
                <a-tag :color="returnStatusInfo(record.status).color" size="small">{{ returnStatusInfo(record.status).label }}</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="操作" :width="80" align="center">
              <template #cell="{ record }">
                <a-button type="text" size="small" @click="openReturnDetail(record)">查看</a-button>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </template>
    </a-spin>
  </a-drawer>

  <!-- ==================== 回收单详情抽屉 ==================== -->
  <a-drawer v-model:visible="returnDetailVisible" title="回收单详情" :width="900" :footer="false" unmount-on-close>
    <a-spin :loading="returnDetailLoading" style="width: 100%">
      <template v-if="returnDetail">
        <a-descriptions :column="3" size="small" bordered>
          <a-descriptions-item label="回收单号"><span class="mono bold">{{ returnDetail.returnNo }}</span></a-descriptions-item>
          <a-descriptions-item label="委外单号"><span class="mono">{{ returnDetail.orderNo }}</span></a-descriptions-item>
          <a-descriptions-item label="委外工厂">{{ returnDetail.factoryName }}</a-descriptions-item>
          <a-descriptions-item label="回收时间">{{ formatTime(returnDetail.returnTime) }}</a-descriptions-item>
          <a-descriptions-item label="回收人">{{ returnDetail.returnBy || '-' }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="returnStatusInfo(returnDetail.status).color" size="small">{{ returnStatusInfo(returnDetail.status).label }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="回收件数">{{ formatQty(returnDetail.totalQty) }}</a-descriptions-item>
          <a-descriptions-item label="备注">{{ returnDetail.remark || '-' }}</a-descriptions-item>
        </a-descriptions>
        <div class="drawer-section-title">回收明细（{{ returnDetail.items?.length || 0 }} 扎）</div>
        <a-table :data="returnDetail.items" :pagination="false" row-key="id" size="small" :bordered="{ cell: true }" :scroll="{ y: 320 }">
          <template #columns>
            <a-table-column title="扎号" :width="140"><template #cell="{ record }"><span class="mono">{{ record.bundleNo }}</span></template></a-table-column>
            <a-table-column title="商品" :width="200" ellipsis><template #cell="{ record }">{{ record.productName || '-' }}</template></a-table-column>
            <a-table-column title="颜色" :width="90" align="center"><template #cell="{ record }">{{ record.colorName || '-' }}</template></a-table-column>
            <a-table-column title="尺码" :width="70" align="center"><template #cell="{ record }">{{ record.sizeCode || '-' }}</template></a-table-column>
            <a-table-column title="回收件数" :width="90" align="right"><template #cell="{ record }">{{ formatQty(record.returnQty) }}</template></a-table-column>
          </template>
        </a-table>
      </template>
    </a-spin>
  </a-drawer>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import { IconPlus } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import {
  cancelOutsourceOrder,
  closeOutsourceOrder,
  createOutsourceOrder,
  createOutsourceReturn,
  deleteOutsourceOrder,
  deleteOutsourceReturn,
  fetchOutsourceBundles,
  fetchOutsourceOrderDetail,
  fetchOutsourceOrders,
  fetchOutsourceReturnDetail,
  fetchOutsourceReturns,
  resendOutsourceOrder,
  sendOutsourceOrder,
  updateOutsourceOrder
} from '@/api/outsource'
import { fetchFactoryOptions } from '@/api/factory'
import { authState } from '@/stores/auth'
import { enumLabel } from '@/utils/enums'

const route = useRoute()

const ORDER_STATUS_OPTIONS = [
  { value: 'DRAFT', label: '待发出', color: 'gray' },
  { value: 'OUTSOURCING', label: '委外中', color: 'orange' },
  { value: 'PARTIAL_RETURNED', label: '部分回收', color: 'gold' },
  { value: 'RETURNED', label: '全部回收', color: 'blue' },
  { value: 'INSPECTED', label: '已检合格', color: 'green' },
  { value: 'REWORK', label: '返工中', color: 'orangered' },
  { value: 'SCRAPPED', label: '已报废', color: 'red' },
  { value: 'CLOSED', label: '已结束', color: 'gray' },
  { value: 'CANCELLED', label: '已取消', color: 'gray' }
]
const RETURN_STATUS_OPTIONS = [
  { value: 'REGISTERED', label: '已回收', color: 'blue' },
  { value: 'INSPECTED', label: '已质检', color: 'green' }
]
const ITEM_STATUS_OPTIONS = [
  { value: 'DRAFT', label: '待发出', color: 'gray' },
  { value: 'SENT', label: '已发出', color: 'orange' },
  { value: 'RETURNED', label: '已回收', color: 'blue' },
  { value: 'INSPECTED', label: '已检合格', color: 'green' },
  { value: 'REWORK', label: '返工', color: 'orangered' },
  { value: 'SCRAPPED', label: '报废', color: 'red' },
  { value: 'CLOSED', label: '已结束', color: 'gray' },
  { value: 'CANCELLED', label: '已取消', color: 'gray' }
]
const OUTSOURCE_TYPE_OPTIONS = [
  { value: 'SEWING', label: '车缝' },
  { value: 'PRINTING', label: '印花' },
  { value: 'EMBROIDERY', label: '绣花' },
  { value: 'WASHING', label: '洗水' },
  { value: 'PLEATING', label: '压皱' },
  { value: 'BEADING', label: '钉珠' },
  { value: 'OTHER', label: '其他' }
]

const activeTab = ref('dispatch')

// 表格铺满可用高度
const orderWrap = ref(null)
const returnWrap = ref(null)
const orderHeight = ref(400)
const returnHeight = ref(400)
let resizeObserver = null

function measure(el, target) {
  if (el && el.clientHeight > 0) {
    target.value = Math.max(140, el.clientHeight - 2)
  }
}
function measureAll() {
  measure(orderWrap.value, orderHeight)
  measure(returnWrap.value, returnHeight)
}

// -------------------- 委外单列表 --------------------
const rows = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(10)
const query = reactive({ keyword: '', factoryId: undefined })
const loading = ref(false)
const factoryList = ref([])
const factoryOptions = ref([])

// -------------------- 回收单列表 --------------------
const returnRows = ref([])
const returnTotal = ref(0)
const returnCurrent = ref(1)
const returnPageSize = ref(10)
const returnQuery = reactive({ keyword: '', factoryId: undefined })
const returnLoading = ref(false)

const currentUserName = computed(() => authState.profile?.realName || authState.profile?.username || '-')
const today = formatDate(new Date())

// -------------------- 新增 / 编辑 --------------------
const createVisible = ref(false)
const createSaving = ref(false)
const createEditingId = ref(null)
const createForm = reactive({
  factoryId: undefined,
  outsourceType: 'SEWING',
  processName: '',
  processRequire: '',
  contactPerson: '',
  contactPhone: '',
  priority: 'NORMAL',
  expectReturnTime: ''
})
const selectedBundles = ref([])
const selectedTotalQty = computed(() => selectedBundles.value.reduce((s, b) => s + Number(b.qty || 0), 0))
const selectedFactoryCaps = computed(() => {
  const factory = factoryList.value.find((f) => f.id === createForm.factoryId)
  return factory?.processCapsName || ''
})

// -------------------- 扎包选择 --------------------
const pickerVisible = ref(false)
const pickerRows = ref([])
const pickerLoading = ref(false)
const pickerTotal = ref(0)
const pickerPage = ref(1)
const pickerPageSize = ref(10)
const pickerQuery = ref('')
const pickerSelectedIds = ref([])
const pickerSelectedMap = ref(new Map())

const pickerRowSelection = computed(() => ({
  type: 'checkbox',
  showCheckedAll: true,
  selectedRowKeys: pickerSelectedIds.value
}))

// -------------------- 回收登记 --------------------
const receiveVisible = ref(false)
const receiveSaving = ref(false)
const receiveTarget = ref(null)
const receiveItems = ref([])
const receiveSelectedIds = ref([])
const receiveOrderId = ref(undefined)
const receivePreset = ref(false)
const receiveOrderOptions = ref([])
const receiveForm = reactive({ remark: '' })
const receiveRowSelection = computed(() => ({
  type: 'checkbox',
  showCheckedAll: true,
  selectedRowKeys: receiveSelectedIds.value
}))

// -------------------- 详情 --------------------
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const returnDetailVisible = ref(false)
const returnDetailLoading = ref(false)
const returnDetail = ref(null)

onMounted(() => {
  loadOrders()
  loadFactories()
  const fromBundleNo = route.query.bundleNo
  if (fromBundleNo) {
    openCreate(fromBundleNo)
  }
  nextTick(() => {
    measureAll()
    if (typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver(() => measureAll())
      ;[orderWrap.value, returnWrap.value].forEach((el) => {
        if (el) resizeObserver.observe(el)
      })
    }
  })
})

onBeforeUnmount(() => {
  if (resizeObserver) resizeObserver.disconnect()
})

function handleTabChange(key) {
  nextTick(measureAll)
  if (key === 'receive') loadReturns()
}

async function loadFactories() {
  try {
    const data = await fetchFactoryOptions()
    factoryList.value = data || []
    factoryOptions.value = (data || []).map((f) => ({ value: f.id, label: f.factoryName }))
  } catch (e) {
    // ignore
  }
}

function onFactoryChange(id) {
  const factory = factoryList.value.find((f) => f.id === id)
  if (!factory) return
  createForm.contactPerson = factory.contactPerson || ''
  createForm.contactPhone = factory.contactPhone || ''
}

async function loadOrders() {
  loading.value = true
  try {
    const data = await fetchOutsourceOrders({
      page: current.value, size: pageSize.value,
      keyword: query.keyword, factoryId: query.factoryId
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    Message.error(e.message)
  } finally {
    loading.value = false
  }
}

function search() { current.value = 1; loadOrders() }
function handlePageChange(page) { current.value = page; loadOrders() }
function handlePageSizeChange(size) { pageSize.value = size; current.value = 1; loadOrders() }

async function loadReturns() {
  returnLoading.value = true
  try {
    const data = await fetchOutsourceReturns({
      page: returnCurrent.value, size: returnPageSize.value,
      keyword: returnQuery.keyword, factoryId: returnQuery.factoryId
    })
    returnRows.value = data.records || []
    returnTotal.value = data.total || 0
  } catch (e) {
    Message.error(e.message)
  } finally {
    returnLoading.value = false
  }
}
function handleReturnPageChange(page) { returnCurrent.value = page; loadReturns() }
function handleReturnPageSizeChange(size) { returnPageSize.value = size; returnCurrent.value = 1; loadReturns() }

function reloadAfterChange() {
  loadOrders()
  if (activeTab.value === 'receive') loadReturns()
}

// -------------------- 展示辅助 --------------------
function orderStatusInfo(value) {
  return ORDER_STATUS_OPTIONS.find((item) => item.value === value) || { label: value || '-', color: 'gray' }
}
function returnStatusInfo(value) {
  return RETURN_STATUS_OPTIONS.find((item) => item.value === value) || { label: value || '-', color: 'gray' }
}
function itemStatusLabel(value) {
  return ITEM_STATUS_OPTIONS.find((item) => item.value === value)?.label || value || '-'
}
function outsourceTypeLabel(value) {
  return OUTSOURCE_TYPE_OPTIONS.find((item) => item.value === value)?.label || value || '-'
}
function qcLabel(value) {
  if (!value) return '-'
  if (value === 'PASS') return '合格'
  if (value === 'REWORK') return '返工'
  if (value === 'SCRAP') return '报废'
  return enumLabel('inspectResult', value)
}
function formatQty(value) {
  const n = Number(value || 0)
  if (!Number.isFinite(n)) return '0'
  return String(Number(n.toFixed(4)))
}
function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '-'
}
function formatDate(date) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}
function canReceive(record) {
  return record.status === 'OUTSOURCING' || record.status === 'PARTIAL_RETURNED' || record.status === 'REWORK'
}

// -------------------- 新增 / 编辑 --------------------
function resetCreateForm() {
  createForm.factoryId = undefined
  createForm.outsourceType = 'SEWING'
  createForm.processName = ''
  createForm.processRequire = ''
  createForm.contactPerson = ''
  createForm.contactPhone = ''
  createForm.priority = 'NORMAL'
  createForm.expectReturnTime = ''
  selectedBundles.value = []
}

function openCreate(presetBundleNo = '') {
  createEditingId.value = null
  resetCreateForm()
  createVisible.value = true
  const keyword = typeof presetBundleNo === 'string' ? presetBundleNo : ''
  if (keyword) {
    openPicker(keyword)
  }
}

async function openEdit(record) {
  try {
    const data = await fetchOutsourceOrderDetail(record.id)
    const order = data.order || {}
    createEditingId.value = order.id
    createForm.factoryId = order.factoryId
    createForm.outsourceType = order.outsourceType || 'SEWING'
    createForm.processName = order.processName || ''
    createForm.processRequire = order.processRequire || ''
    createForm.contactPerson = order.contactPerson || ''
    createForm.contactPhone = order.contactPhone || ''
    createForm.priority = order.priority || 'NORMAL'
    createForm.expectReturnTime = order.expectReturnTime || ''
    selectedBundles.value = (data.items || []).map((it) => ({
      id: it.bundleId,
      bundleNo: it.bundleNo,
      productNumber: it.productNumber,
      productName: it.productName,
      colorName: it.colorName,
      sizeCode: it.sizeCode,
      qty: it.qty,
      status: it.prevStatus
    }))
    createVisible.value = true
  } catch (e) {
    Message.error(e.message)
  }
}

function removeSelected(id) {
  selectedBundles.value = selectedBundles.value.filter((item) => item.id !== id)
}

async function submitCreate() {
  if (!createForm.factoryId) {
    Message.warning('请选择委外工厂')
    return false
  }
  if (!createForm.outsourceType) {
    Message.warning('请选择委外类型')
    return false
  }
  if (!selectedBundles.value.length) {
    Message.warning('请选择扎包明细')
    return false
  }
  const payload = {
    factoryId: createForm.factoryId,
    outsourceType: createForm.outsourceType,
    processName: createForm.processName,
    processRequire: createForm.processRequire,
    contactPerson: createForm.contactPerson,
    contactPhone: createForm.contactPhone,
    priority: createForm.priority,
    bundleIds: selectedBundles.value.map((item) => item.id),
    expectReturnTime: createForm.expectReturnTime || undefined
  }
  createSaving.value = true
  try {
    if (createEditingId.value) {
      await updateOutsourceOrder(createEditingId.value, payload)
      Message.success('委外单已保存')
    } else {
      const result = await createOutsourceOrder(payload)
      const created = result?.created || 0
      const skipped = result?.skipped || []
      if (!created) {
        Message.error(skippedText(skipped) || '没有扎包成功保存')
        return false
      }
      Message.success(`已保存委外单 ${result.orderNo || ''}（${created} 扎）`)
      if (skipped.length) {
        Message.warning({ content: skippedText(skipped), duration: 6000 })
      }
    }
    createVisible.value = false
    reloadAfterChange()
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    createSaving.value = false
  }
}

function skippedText(skipped) {
  return (skipped || []).map((s) => `${s.bundleNo || s.bundleId}：${s.reason}`).join('；')
}

// -------------------- 扎包选择弹窗 --------------------
function openPicker(presetKeyword = '') {
  pickerSelectedMap.value = new Map(selectedBundles.value.map((item) => [item.id, item]))
  pickerSelectedIds.value = Array.from(pickerSelectedMap.value.keys())
  pickerQuery.value = presetKeyword
  pickerPage.value = 1
  pickerVisible.value = true
  loadPicker()
}

async function loadPicker() {
  pickerLoading.value = true
  try {
    const data = await fetchOutsourceBundles({
      page: pickerPage.value,
      size: pickerPageSize.value,
      keyword: pickerQuery.value,
      orderId: createEditingId.value || undefined
    })
    pickerRows.value = data.records || []
    pickerTotal.value = data.total || 0
  } catch (e) {
    Message.error(e.message)
  } finally {
    pickerLoading.value = false
  }
}

function pickerSearch() {
  pickerPage.value = 1
  loadPicker()
}
function onPickerPageChange(page) {
  pickerPage.value = page
  loadPicker()
}
function onPickerPageSizeChange(size) {
  pickerPageSize.value = size
  pickerPage.value = 1
  loadPicker()
}

function onPickerSelect(rowKeys, rowKey) {
  const row = pickerRows.value.find((item) => item.id === rowKey)
  const map = new Map(pickerSelectedMap.value)
  if (rowKeys.includes(rowKey)) {
    if (row) map.set(row.id, row)
  } else {
    map.delete(rowKey)
  }
  pickerSelectedMap.value = map
  pickerSelectedIds.value = Array.from(map.keys())
}

function onPickerSelectAll(checked) {
  const map = new Map(pickerSelectedMap.value)
  pickerRows.value.forEach((row) => {
    if (checked) map.set(row.id, row)
    else map.delete(row.id)
  })
  pickerSelectedMap.value = map
  pickerSelectedIds.value = Array.from(map.keys())
}

function confirmPicker() {
  selectedBundles.value = Array.from(pickerSelectedMap.value.values())
  pickerVisible.value = false
  return true
}

// -------------------- 发出 / 删除 / 取消 / 结束 --------------------
function doSend(record) {
  Modal.confirm({
    title: '发出委外单',
    content: `确认发出委外单 ${record.orderNo}？发出后不可编辑、不可删除，取消后才能删除。`,
    okText: '确认发出',
    cancelText: '返回',
    onOk: async () => {
      try {
        await sendOutsourceOrder(record.id)
        Message.success('委外单已发出')
        reloadAfterChange()
      } catch (e) {
        Message.error(e.message)
      }
    }
  })
}

function doDelete(record) {
  Modal.confirm({
    title: '删除委外单',
    content: `确认删除委外单 ${record.orderNo}？删除后不可恢复。`,
    okText: '确认删除',
    cancelText: '返回',
    onOk: async () => {
      try {
        await deleteOutsourceOrder(record.id)
        Message.success('委外单已删除')
        reloadAfterChange()
      } catch (e) {
        Message.error(e.message)
      }
    }
  })
}

function doDeleteReturn(record) {
  Modal.confirm({
    title: '删除回收单',
    content: `确认删除回收单 ${record.returnNo}？回收数据将回滚，扎包恢复可流转状态。`,
    okText: '确认删除',
    cancelText: '返回',
    onOk: async () => {
      try {
        await deleteOutsourceReturn(record.id)
        Message.success('回收单已删除')
        reloadAfterChange()
      } catch (e) {
        Message.error(e.message)
      }
    }
  })
}

function doCancel(record) {
  Modal.confirm({
    title: '取消委外单',
    content: `确认取消委外单 ${record.orderNo}？取消后扎包将恢复发出前状态。`,
    okText: '确认取消',
    cancelText: '返回',
    onOk: async () => {
      try {
        await cancelOutsourceOrder(record.id)
        Message.success('委外单已取消')
        reloadAfterChange()
      } catch (e) {
        Message.error(e.message)
      }
    }
  })
}

function doResend(record) {
  Modal.confirm({
    title: '返工再发出',
    content: `确认将委外单 ${record.orderNo} 的返工扎再发回工厂加工？`,
    okText: '确认再发出',
    cancelText: '返回',
    onOk: async () => {
      try {
        await resendOutsourceOrder(record.id)
        Message.success('返工扎已再发出')
        reloadAfterChange()
      } catch (e) {
        Message.error(e.message)
      }
    }
  })
}

function doClose(record) {
  Modal.confirm({
    title: '结束委外',
    content: `确认结束委外单 ${record.orderNo}？返工扎包将恢复发出前状态，转内部处理。`,
    okText: '确认结束',
    cancelText: '返回',
    onOk: async () => {
      try {
        await closeOutsourceOrder(record.id)
        Message.success('委外已结束')
        reloadAfterChange()
      } catch (e) {
        Message.error(e.message)
      }
    }
  })
}

// -------------------- 回收登记 --------------------
function resetReceiveState() {
  receiveTarget.value = null
  receiveItems.value = []
  receiveSelectedIds.value = []
  receiveOrderId.value = undefined
  receiveForm.remark = ''
}

async function openReceive(record) {
  try {
    const data = await fetchOutsourceOrderDetail(record.id)
    const items = (data.items || []).filter((it) => it.status === 'SENT')
    if (!items.length) {
      Message.warning('该委外单没有待回收的扎')
      return
    }
    resetReceiveState()
    receivePreset.value = true
    receiveOrderId.value = record.id
    receiveOrderOptions.value = [{ value: record.id, label: `${record.orderNo} / ${record.factoryName}` }]
    receiveTarget.value = data.order
    receiveItems.value = items
    receiveSelectedIds.value = items.map((it) => it.id)
    receiveVisible.value = true
  } catch (e) {
    Message.error(e.message)
  }
}

async function openNewReturn() {
  resetReceiveState()
  receivePreset.value = false
  receiveOrderOptions.value = []
  receiveVisible.value = true
  try {
    const data = await fetchOutsourceOrders({
      page: 1,
      size: 200,
      status: 'OUTSOURCING,PARTIAL_RETURNED,REWORK'
    })
    receiveOrderOptions.value = (data.records || []).map((o) => ({
      value: o.id,
      label: `${o.orderNo} / ${o.factoryName}`
    }))
  } catch (e) {
    Message.error(e.message)
  }
}

async function onReceiveOrderChange(orderId) {
  if (!orderId) return
  receiveTarget.value = null
  receiveItems.value = []
  receiveSelectedIds.value = []
  try {
    const data = await fetchOutsourceOrderDetail(orderId)
    const items = (data.items || []).filter((it) => it.status === 'SENT')
    receiveTarget.value = data.order
    if (!items.length) {
      Message.warning('该委外单没有待回收的扎')
      return
    }
    receiveItems.value = items
    receiveSelectedIds.value = items.map((it) => it.id)
  } catch (e) {
    Message.error(e.message)
  }
}

function onReceiveSelect(rowKeys, rowKey) {
  if (rowKeys.includes(rowKey)) {
    if (!receiveSelectedIds.value.includes(rowKey)) {
      receiveSelectedIds.value = [...receiveSelectedIds.value, rowKey]
    }
  } else {
    receiveSelectedIds.value = receiveSelectedIds.value.filter((id) => id !== rowKey)
  }
}

function onReceiveSelectAll(checked) {
  receiveSelectedIds.value = checked ? receiveItems.value.map((it) => it.id) : []
}

async function submitReceive() {
  if (!receiveTarget.value) {
    Message.warning('请选择需要回收的委外单')
    return false
  }
  if (!receiveSelectedIds.value.length) {
    Message.warning('请选择本次回收的扎')
    return false
  }
  receiveSaving.value = true
  try {
    const result = await createOutsourceReturn({
      orderId: receiveTarget.value.id,
      dispatchIds: receiveSelectedIds.value,
      remark: receiveForm.remark
    })
    Message.success(`回收单 ${result?.returnNo || ''} 已生成`)
    receiveVisible.value = false
    reloadAfterChange()
    return true
  } catch (e) {
    Message.error(e.message)
    return false
  } finally {
    receiveSaving.value = false
  }
}

// -------------------- 详情 --------------------
async function openDetail(record) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await fetchOutsourceOrderDetail(record.id)
  } catch (e) {
    Message.error(e.message)
  } finally {
    detailLoading.value = false
  }
}

async function openReturnDetail(record) {
  returnDetailVisible.value = true
  returnDetailLoading.value = true
  returnDetail.value = null
  try {
    returnDetail.value = await fetchOutsourceReturnDetail(record.id)
  } catch (e) {
    Message.error(e.message)
  } finally {
    returnDetailLoading.value = false
  }
}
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

.filter-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
}

.table-wrap {
  flex: 1;
  min-height: 160px;
  min-width: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* 表格铺满可用高度，横向滚动条贴在分页栏上方 */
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
.table-wrap :deep(.arco-table-content > .arco-scrollbar) { min-height: 0; }
.table-wrap :deep(.arco-table-content > .arco-scrollbar:last-child) { flex: 1; }
.table-wrap :deep(.arco-table-body) {
  height: 100% !important;
  min-height: 0 !important;
  max-height: none !important;
}

.mono { font-family: monospace, SFMono-Regular, Consolas; }
.bold { font-weight: 600; }
.text-muted { color: var(--color-text-4); }
.warn { color: rgb(var(--danger-6)); }

.form-grid-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 0 14px; }
.form-tip { color: var(--color-text-3); font-size: 12px; line-height: 1.6; }
.field-hint { margin-top: 4px; color: var(--color-text-3); font-size: 12px; line-height: 1.4; }
.inspect-summary {
  height: 38px; box-sizing: border-box;
  margin-bottom: 14px; padding: 10px 12px; border-radius: 6px;
  background: var(--color-fill-1); color: var(--color-text-2); font-size: 13px;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}

.detail-section {
  margin-top: 4px;
  border-top: 1px solid var(--color-border-2);
  padding-top: 14px;
}
.detail-head {
  display: flex; align-items: center; gap: 12px; margin-bottom: 10px;
}
.detail-title { font-weight: 600; }
.detail-stat { color: var(--color-text-3); font-size: 13px; }
.detail-stat b { color: rgb(var(--primary-6)); }
.detail-head .arco-btn { margin-left: auto; }
.detail-empty { padding: 24px 0; color: var(--color-text-3); text-align: center; }

.picker-toolbar { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.picker-stat { margin-left: auto; color: var(--color-text-3); font-size: 13px; }
.picker-stat b { color: rgb(var(--primary-6)); }
.picker-pager { display: flex; justify-content: flex-end; margin-top: 12px; }

/* 弹窗内表格高度固定，不随行数变化 */
.picker-table :deep(.arco-table-body) {
  height: 400px !important;
  min-height: 400px !important;
  max-height: 400px !important;
}
.detail-table :deep(.arco-table-body) {
  height: 200px !important;
  min-height: 200px !important;
  max-height: 200px !important;
}
.receive-table :deep(.arco-table-body) {
  height: 180px !important;
  min-height: 180px !important;
  max-height: 180px !important;
}

.drawer-section-title {
  margin: 18px 0 8px;
  font-weight: 600;
  color: var(--color-text-1);
}
</style>
