<template>
  <PageLayout>
    <template #toolbar>
      <div class="filter-bar">
        <a-input
          v-model="query.keyword"
          placeholder="搜索裁剪单号 / 排产单号"
          allow-clear
          style="width: 240px"
          @press-enter="search"
        >
          <template #prefix><icon-search /></template>
        </a-input>
        <a-select v-model="query.status" placeholder="全部状态" allow-clear style="width: 130px">
          <a-option value="DRAFT">草稿</a-option>
          <a-option value="CONFIRMED">已下达</a-option>
          <a-option value="CLOSED">已关闭</a-option>
        </a-select>
        <a-date-picker v-model="query.cutDate" value-format="YYYY-MM-DD" placeholder="裁剪日期" style="width: 140px" />
        <a-button type="primary" @click="search">
          <template #icon><icon-search /></template>查询
        </a-button>
        <a-button @click="resetFilter">
          <template #icon><icon-refresh /></template>重置
        </a-button>
      </div>
      <div class="toolbar-right">
        <a-button type="primary" @click="openCreate">
          <template #icon><icon-plus /></template>新建计划
        </a-button>
      </div>
    </template>

    <div class="page-content">
      <div class="tab-panel">
        <div ref="tableWrap" class="table-wrap">
          <a-table
            :data="plans"
            :loading="loading"
            :pagination="false"
            row-key="id"
            :scroll="{ x: 1770, y: tableHeight }"
            :style="{ '--table-body-height': tableHeight + 'px' }"
          >
            <template #columns>
              <a-table-column title="序号" :width="70" align="center">
                <template #cell="{ rowIndex }">{{ (query.page - 1) * query.size + rowIndex + 1 }}</template>
              </a-table-column>
              <a-table-column title="裁剪日期" :width="120" align="center">
                <template #cell="{ record }"><span class="mono">{{ formatDate(record.cutDate) }}</span></template>
              </a-table-column>
              <a-table-column title="裁剪单号" :width="170">
                <template #cell="{ record }"><span class="mono bold">{{ record.cutPlanNo }}</span></template>
              </a-table-column>
              <a-table-column title="排产单号" :width="170">
                <template #cell="{ record }"><span class="mono">{{ record.scheduleNo }}</span></template>
              </a-table-column>
              <a-table-column title="商品编码" :width="160" ellipsis>
                <template #cell="{ record }"><span class="mono">{{ record.productNumber || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="商品名称" :width="200" ellipsis>
                <template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="裁剪班组" :width="110" align="center">
                <template #cell="{ record }"><span>{{ record.teamName || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="计划裁剪数" :width="130" align="right">
                <template #cell="{ record }">
                  <span class="cell-num">{{ formatQty(record.planCutQty) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="已报工" :width="110" align="right">
                <template #cell="{ record }">
                  <span class="mono">{{ formatQty(record.actualCutQty) }}</span>
                </template>
              </a-table-column>
              <a-table-column title="床数" :width="70" align="center">
                <template #cell="{ record }"><span class="mono">{{ record.bedCount || 0 }}</span></template>
              </a-table-column>
              <a-table-column title="状态" :width="100" align="center">
                <template #cell="{ record }">
                  <a-tag :color="statusMeta(record.status).color" size="small">{{ statusMeta(record.status).label }}</a-tag>
                </template>
              </a-table-column>
              <a-table-column title="创建人" :width="110" align="center">
                <template #cell="{ record }"><span class="text-muted">{{ record.createdBy || '-' }}</span></template>
              </a-table-column>
              <a-table-column title="操作" :width="250" fixed="right">
                <template #cell="{ record }">
                  <div class="op-cell">
                    <a-button type="text" size="small" @click="openDetail(record)">查看</a-button>
                    <template v-if="record.status === 'DRAFT'">
                      <a-button type="text" size="small" @click="openEdit(record)">编辑</a-button>
                      <a-button type="text" size="small" @click="handleConfirm(record)">下达</a-button>
                      <a-dropdown trigger="click" @select="(key) => handleMore(record, key)">
                        <a-button type="text" size="small">更多<icon-down class="dropdown-arrow" /></a-button>
                        <template #content>
                          <a-doption value="close"><span class="op-item"><icon-stop />关闭</span></a-doption>
                          <a-doption value="delete"><span class="op-item"><icon-delete />删除</span></a-doption>
                        </template>
                      </a-dropdown>
                    </template>
                    <template v-else-if="record.status === 'CONFIRMED'">
                      <a-button type="text" size="small" @click="openTickets(record)">打印工票</a-button>
                      <a-button type="text" size="small" @click="openClose(record)">关闭</a-button>
                    </template>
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
        :total="total"
        :current="query.page"
        :page-size="query.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handlePageChange"
        @page-size-change="handlePageSizeChange"
      />
    </template>
  </PageLayout>

  <!-- ==================== 详情 ==================== -->
  <a-drawer v-model:visible="detailVisible" title="裁剪计划详情" width="min(1280px, 95vw)" :footer="false" unmount-on-close>
    <div v-if="detail" class="detail-body">
      <a-descriptions :column="3" bordered size="medium">
        <a-descriptions-item label="裁剪单号">{{ detail.cutPlanNo }}</a-descriptions-item>
        <a-descriptions-item label="排产单号">{{ detail.scheduleNo }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="statusMeta(detail.status).color" size="small">{{ statusMeta(detail.status).label }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="商品">{{ detail.productName }}</a-descriptions-item>
        <a-descriptions-item label="商品编码">{{ detail.productNumber }}</a-descriptions-item>
        <a-descriptions-item label="锁定 BOM">{{ detail.bomNumber || '-' }}</a-descriptions-item>
        <a-descriptions-item label="裁剪班组">{{ detail.teamName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="计划裁剪日期">{{ formatDate(detail.cutDate) }}</a-descriptions-item>
        <a-descriptions-item label="计划裁剪数">{{ formatQty(detail.planCutQty) }}</a-descriptions-item>
        <a-descriptions-item label="已报工数">{{ formatQty(detail.actualCutQty) }}</a-descriptions-item>
        <a-descriptions-item label="创建人">{{ detail.createdBy || '-' }}</a-descriptions-item>
        <a-descriptions-item label="创建时间">{{ formatTime(detail.createdTime) }}</a-descriptions-item>
        <a-descriptions-item label="备注">{{ detail.remark || '-' }}</a-descriptions-item>
        <a-descriptions-item v-if="detail.confirmedTime" label="下达">
          {{ detail.confirmedBy || '-' }} / {{ formatTime(detail.confirmedTime) }}
        </a-descriptions-item>
        <a-descriptions-item v-if="detail.closedTime" label="关闭">
          {{ detail.closedBy || '-' }} / {{ formatTime(detail.closedTime) }}
        </a-descriptions-item>
        <a-descriptions-item v-if="detail.closeReason" label="关闭原因" :span="2">
          {{ detail.closeReason }}
        </a-descriptions-item>
      </a-descriptions>

      <div class="detail-section-title">裁剪床次</div>
      <a-table :data="detail.beds || []" :pagination="false" row-key="id" size="small" :scroll="{ x: 700 }">
        <template #columns>
          <a-table-column title="床号" :width="90" align="center">
            <template #cell="{ record }"><span class="mono bold">{{ record.bedNo }}</span></template>
          </a-table-column>
          <a-table-column title="拉布层数" :width="90" align="center">
            <template #cell="{ record }"><span class="mono">{{ record.layerCount }}</span></template>
          </a-table-column>
          <a-table-column title="计划件数" :width="110" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.planQty) }}</span></template>
          </a-table-column>
          <a-table-column title="已报工" :width="110" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.actualQty) }}</span></template>
          </a-table-column>
        </template>
      </a-table>

      <div class="detail-section-title">尺码明细</div>
      <a-table :data="detail.sizes || []" :pagination="false" row-key="id" size="small" :scroll="{ x: 860 }">
        <template #columns>
          <a-table-column title="床号" :width="80" align="center">
            <template #cell="{ record }"><span class="mono">{{ detailBedNoMap[record.bedId] || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="颜色" :width="110" align="center">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="90" align="center">
            <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="排产数量" :width="110" align="right">
            <template #cell="{ record }"><span class="mono text-muted">{{ formatQty(record.scheduleQty) }}</span></template>
          </a-table-column>
          <a-table-column title="计划裁剪数" :width="110" align="right">
            <template #cell="{ record }"><span class="mono bold">{{ formatQty(record.planQty) }}</span></template>
          </a-table-column>
          <a-table-column title="已报工" :width="110" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.actualQty) }}</span></template>
          </a-table-column>
        </template>
      </a-table>

      <div class="detail-section-title">
        配料明细
        <span class="section-hint text-muted">按床次分别取锁定的 BOM；库存列显示金蝶即时库存</span>
      </div>
      <div v-if="!detailItemsByBed.length" class="empty-hint">暂无配料明细</div>
      <div v-for="group in detailItemsByBed" :key="group.bedIndex" class="detail-bed-group">
        <div class="detail-bed-title">第 {{ group.bedIndex }} 床</div>
        <a-table :data="group.items" :pagination="false" row-key="id" size="small" :scroll="{ x: 900 }">
          <template #columns>
            <a-table-column title="物料编码" :width="140">
              <template #cell="{ record }"><span class="mono">{{ record.materialNumber }}</span></template>
            </a-table-column>
            <a-table-column title="物料名称" :width="220" ellipsis>
              <template #cell="{ record }"><span>{{ record.materialName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="规格" :width="110" ellipsis>
              <template #cell="{ record }"><span class="text-muted">{{ record.model || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="单件用量" :width="110" align="right">
              <template #cell="{ record }"><span class="mono">{{ formatQty(record.unitDosage) }}</span></template>
            </a-table-column>
            <a-table-column title="库存" :width="110" align="right">
              <template #cell="{ record }">
                <span class="mono">{{ record.stockQty == null ? '-' : formatQty(record.stockQty) }}</span>
              </template>
            </a-table-column>
            <a-table-column title="单位" :width="80" align="center">
              <template #cell="{ record }"><span class="text-muted">{{ record.unitName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="状态" :width="120" align="center">
              <template #cell="{ record }">
                <a-tag v-if="record.stockStatus" :color="stockStatusMeta(record.stockStatus).color" size="small">
                  {{ stockStatusMeta(record.stockStatus).label }}
                </a-tag>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>
    </div>
  </a-drawer>

  <!-- ==================== 新建 / 编辑 ==================== -->
  <a-modal
    v-model:visible="formVisible"
    :title="form.id ? '编辑裁剪计划' : '新建裁剪计划'"
    width="min(1180px, 96vw)"
    :on-before-ok="submitForm"
    :ok-loading="formSaving"
    :mask-closable="false"
    unmount-on-close
  >
    <div class="plan-modal-body">
      <a-form :model="form" layout="vertical" class="plan-form">
        <div class="form-grid">
          <a-form-item label="排产单" required>
            <a-select
              v-model="form.scheduleId"
              placeholder="请选择已审核或生产中的排产单"
              not-found-text="暂无可裁剪的排产单（剩余数量已全部排入裁剪计划）"
              :disabled="!!form.id"
              allow-search
              @change="handleScheduleChange"
            >
              <a-option v-for="schedule in scheduleOptions" :key="schedule.id" :value="schedule.id">
                {{ schedule.scheduleNo }} · {{ schedule.productSummary || '-' }}
              </a-option>
            </a-select>
          </a-form-item>
          <a-form-item label="商品" required>
            <a-select
              v-model="form.productNumber"
              placeholder="请选择商品"
              :disabled="!!form.id"
              @change="handleProductChange"
            >
              <a-option v-for="product in productOptions" :key="product.value" :value="product.value">
                {{ product.label }}
              </a-option>
            </a-select>
          </a-form-item>
          <a-form-item label="裁剪班组" required>
            <a-select v-model="form.teamId" placeholder="请选择裁剪班组" allow-search>
              <a-option v-for="team in teamOptions" :key="team.id" :value="team.id">
                {{ team.teamName }}<template v-if="team.workshop"> · {{ team.workshop }}</template>
              </a-option>
            </a-select>
          </a-form-item>
          <a-form-item label="计划裁剪日期" required>
            <a-date-picker v-model="form.cutDate" value-format="YYYY-MM-DD" style="width: 100%" />
          </a-form-item>
          <a-form-item label="备注">
            <a-input v-model="form.remark" :max-length="200" placeholder="选填" />
          </a-form-item>
        </div>
      </a-form>

      <a-tabs v-model:active-key="formTab" class="plan-tabs">
        <a-tab-pane key="beds" title="裁剪床次">
          <div class="tab-pane-body">
            <div class="tab-toolbar">
              <span class="section-hint text-muted">一张计划可多床，床内可按颜色/尺码分配数量</span>
              <div class="tab-toolbar-right">
                <span class="total-inline">计划合计：<b>{{ formatQty(formTotal) }}</b></span>
                <a-button size="small" type="primary" @click="addBed">
                  <template #icon><icon-plus /></template>添加床次
                </a-button>
              </div>
            </div>

            <div class="bed-list">
              <div v-if="!form.beds.length" class="empty-hint">请先选择排产单与商品，再添加床次</div>

              <div v-for="(bed, bedIndex) in form.beds" :key="bedIndex" class="bed-card">
                <div class="bed-head">
                  <span class="bed-title">第 {{ bedIndex + 1 }} 床</span>
                  <span class="bed-total">本床合计：<b>{{ formatQty(bedTotal(bed)) }}</b></span>
                  <a-button type="text" status="danger" size="small" @click="removeBed(bedIndex)">删除</a-button>
                </div>
                <a-table :data="productItems" :pagination="false" row-key="id" size="small" :scroll="{ x: 1020 }">
                  <template #columns>
                    <a-table-column title="颜色" :width="110" align="center">
                      <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
                    </a-table-column>
                    <a-table-column title="尺码" :width="90" align="center">
                      <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
                    </a-table-column>
                    <a-table-column title="排产数量" :width="100" align="right">
                      <template #cell="{ record }"><span class="mono">{{ formatQty(record.scheduleQty) }}</span></template>
                    </a-table-column>
                    <a-table-column title="已排计划" :width="100" align="right">
                      <template #cell="{ record }">
                        <span class="mono text-muted">{{ formatQty(record.plannedQty) }}</span>
                      </template>
                    </a-table-column>
                    <a-table-column title="剩余可排" :width="100" align="right">
                      <template #cell="{ record }">
                        <span class="mono bold">{{ formatQty(record.remainingQty) }}</span>
                      </template>
                    </a-table-column>
                    <a-table-column title="裁剪数量" :width="160" align="center">
                      <template #cell="{ record }">
                        <a-input-number
                          :model-value="bedQty(bed, record.id)"
                          :min="0"
                          :precision="0"
                          style="width: 120px"
                          @update:model-value="(value) => setBedQty(bed, record.id, value)"
                        />
                      </template>
                    </a-table-column>
                  </template>
                </a-table>
              </div>
            </div>
          </div>
        </a-tab-pane>

        <a-tab-pane key="bom" title="配料分析">
          <div class="tab-pane-body">
            <div class="tab-toolbar">
              <span v-if="bomNumbers.length" class="section-hint text-muted">BOM {{ bomNumbers.join('、') }}</span>
              <a-tooltip :content="bomHint" position="top">
                <icon-question-circle class="hint-icon" />
              </a-tooltip>
              <div class="tab-toolbar-right">
                <span v-if="previewLoading" class="section-hint text-muted">正在分析…</span>
              </div>
            </div>

            <div class="preview-list">
              <div v-if="!previewBeds.length" class="empty-hint">请先按床次填写计划裁剪数量，再分析配料</div>
              <div v-for="group in previewBeds" :key="group.bedIndex" class="bed-card">
                <div class="bed-head">
                  <span class="bed-title">第 {{ group.bedIndex }} 床</span>
                  <span class="text-muted">{{ group.specs.join('、') || '-' }}</span>
                  <span class="bed-total">本床计划：<b>{{ formatQty(group.planQty) }}</b></span>
                </div>
                <a-table
                  :data="group.items"
                  :pagination="false"
                  :row-key="(record) => record.bedIndex + '|' + record.materialNumber + '|' + (record.unitName || '')"
                  size="small"
                  :scroll="{ x: 900 }"
                >
                  <template #columns>
                    <a-table-column title="物料编码" :width="140">
                      <template #cell="{ record }"><span class="mono">{{ record.materialNumber }}</span></template>
                    </a-table-column>
                    <a-table-column title="物料名称" :width="220" ellipsis>
                      <template #cell="{ record }"><span>{{ record.materialName || '-' }}</span></template>
                    </a-table-column>
                    <a-table-column title="规格" :width="110" ellipsis>
                      <template #cell="{ record }"><span class="text-muted">{{ record.model || '-' }}</span></template>
                    </a-table-column>
                    <a-table-column title="单件用量" :width="110" align="right">
                      <template #cell="{ record }"><span class="mono">{{ formatQty(record.unitDosage) }}</span></template>
                    </a-table-column>
                    <a-table-column title="库存" :width="110" align="right">
                      <template #cell="{ record }">
                        <span class="mono">{{ record.stockQty == null ? '-' : formatQty(record.stockQty) }}</span>
                      </template>
                    </a-table-column>
                    <a-table-column title="单位" :width="80" align="center">
                      <template #cell="{ record }"><span class="text-muted">{{ record.unitName || '-' }}</span></template>
                    </a-table-column>
                    <a-table-column title="状态" :width="120" align="center">
                      <template #cell="{ record }">
                        <a-tag v-if="record.stockStatus" :color="stockStatusMeta(record.stockStatus).color" size="small">
                          {{ stockStatusMeta(record.stockStatus).label }}
                        </a-tag>
                        <span v-else class="text-muted">-</span>
                      </template>
                    </a-table-column>
                  </template>
                </a-table>
              </div>
            </div>
          </div>
        </a-tab-pane>
      </a-tabs>
    </div>
  </a-modal>

  <!-- ==================== 床次工票打印 ==================== -->
  <a-modal
    v-model:visible="ticketVisible"
    title="床次工票打印"
    width="760px"
    :footer="false"
    unmount-on-close
  >
    <div class="ticket-panel">
      <div class="ticket-head">
        <div>
          <div class="ticket-title">{{ ticketPlan?.cutPlanNo || '-' }}</div>
          <div class="sub-text">
            {{ ticketPlan?.productName || '-' }} · {{ ticketPlan?.teamName || '未设置班组' }} ·
            {{ formatDate(ticketPlan?.cutDate) }}
          </div>
        </div>
        <a-button type="primary" size="small" :loading="printingAll" @click="printAllTickets">
          打印全部床票
        </a-button>
      </div>
      <a-table :data="ticketPlan?.beds || []" :pagination="false" row-key="id" size="small">
        <template #columns>
          <a-table-column title="床号" :width="80" align="center">
            <template #cell="{ record }"><span class="mono bold">{{ record.bedNo }}</span></template>
          </a-table-column>
          <a-table-column title="拉布层数" :width="90" align="center">
            <template #cell="{ record }"><span class="mono">{{ record.layerCount }}</span></template>
          </a-table-column>
          <a-table-column title="计划件数" :width="100" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.planQty) }}</span></template>
          </a-table-column>
          <a-table-column title="已报工" :width="90" align="right">
            <template #cell="{ record }"><span class="mono">{{ formatQty(record.actualQty) }}</span></template>
          </a-table-column>
          <a-table-column title="尺码行" :width="80" align="center">
            <template #cell="{ record }"><span class="text-muted">{{ ticketSizeCount(record) }}</span></template>
          </a-table-column>
          <a-table-column title="操作" :width="100" align="center">
            <template #cell="{ record }">
              <a-button type="text" size="small" @click="printOne(record)">打印</a-button>
            </template>
          </a-table-column>
        </template>
      </a-table>
      <div class="sub-text ticket-tip">工票为 A5 尺寸，二维码用于班组扫码报工，一床一码。</div>
    </div>
  </a-modal>

  <!-- ==================== 关闭 ==================== -->
  <a-modal
    v-model:visible="closeVisible"
    title="关闭裁剪计划"
    width="460px"
    :on-before-ok="submitClose"
    :ok-loading="closeSaving"
    :mask-closable="false"
    unmount-on-close
  >
    <a-form :model="{ reason: closeReason }" layout="vertical">
      <a-form-item label="裁剪单号">
        <a-input :model-value="closeTarget?.cutPlanNo" disabled />
      </a-form-item>
      <a-form-item label="关闭原因" required>
        <a-textarea v-model="closeReason" :max-length="200" show-word-limit placeholder="请填写关闭原因" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { Message, Modal } from '@arco-design/web-vue'
import {
  IconDelete,
  IconDown,
  IconPlus,
  IconQuestionCircle,
  IconRefresh,
  IconSearch,
  IconStop
} from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import { fetchTeams } from '@/api/team'
import { printBedTickets } from '@/utils/bedTicket'
import {
  closeCutPlan,
  confirmCutPlan,
  createCutPlan,
  deleteCutPlan,
  fetchCutPlanDetail,
  fetchCutPlans,
  fetchCutPlanScheduleOptions,
  previewCutPlanBom,
  updateCutPlan
} from '@/api/cutting'

// -------------------- 列表 --------------------
const plans = ref([])
const loading = ref(false)
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', status: undefined, cutDate: undefined })

const tableWrap = ref(null)
const tableHeight = ref(400)
let resizeObserver = null

function measureHeight() {
  if (tableWrap.value) {
    tableHeight.value = Math.max(120, tableWrap.value.clientHeight - 48)
  }
}

// -------------------- 表单 --------------------
const formVisible = ref(false)
const formSaving = ref(false)
const form = reactive({
  id: null,
  scheduleId: undefined,
  productNumber: undefined,
  teamId: undefined,
  cutDate: todayStr(),
  remark: '',
  bomNumber: '',
  beds: []
})

const scheduleOptions = ref([])
const teamOptions = ref([])
const scheduleItems = ref([])
const previewItems = ref([])
const previewLoading = ref(false)
const formTab = ref('beds')

const bomHint = computed(() =>
  bomNumbers.value.length
    ? '按床次分别取锁定的 BOM；库存列显示金蝶即时库存，每床独立对比本床需求'
    : '当前商品未匹配到按颜色/尺码锁定的 BOM'
)

const productOptions = computed(() => {
  const seen = new Map()
  scheduleItems.value.forEach((item) => {
    if (item.productNumber && !seen.has(item.productNumber)) {
      seen.set(item.productNumber, {
        value: item.productNumber,
        label: `${item.productNumber} ${item.productName || ''}`.trim()
      })
    }
  })
  return Array.from(seen.values())
})

const productItems = computed(() =>
  scheduleItems.value.filter((item) => item.productNumber === form.productNumber)
)

const bomNumbers = computed(() => {
  const fromItems = productItems.value.map((item) => item.bomNumber).filter(Boolean)
  return [...new Set(fromItems.length ? fromItems : (form.bomNumber ? [form.bomNumber] : []))]
})

const previewBeds = computed(() =>
  form.beds.map((bed, bedIndex) => {
    const specs = productItems.value
      .filter((item) => Number(bed.qty?.[item.id] || 0) > 0)
      .map((item) => `${item.colorName || '-'} / ${item.sizeCode || '-'}`)
    return {
      bedIndex: bedIndex + 1,
      planQty: bedTotal(bed),
      specs,
      items: previewItems.value.filter((item) => item.bedIndex === bedIndex + 1)
    }
  }).filter((group) => group.items.length)
)

const formTotal = computed(() =>
  form.beds.reduce((sum, bed) => sum + bedTotal(bed), 0)
)

function bedTotal(bed) {
  return Object.values(bed.qty || {}).reduce((sum, value) => sum + (Number(value) || 0), 0)
}

function bedQty(bed, itemId) {
  return Number(bed.qty?.[itemId] || 0)
}

function setBedQty(bed, itemId, value) {
  bed.qty[itemId] = Number(value) || 0
}

function createBed(source) {
  const qty = {}
  productItems.value.forEach((item) => {
    qty[item.id] = source ? Number(source.qty?.[item.id] || 0) : availableQtyForNewBed(item.id)
  })
  return {
    bedNo: String(form.beds.length + 1),
    layerCount: 1,
    qty
  }
}

function availableQtyForNewBed(itemId) {
  const item = scheduleItems.value.find((row) => row.id === itemId)
  const remain = Number(item?.remainingQty || 0)
  const allocated = form.beds.reduce((sum, bed) => sum + Number(bed.qty?.[itemId] || 0), 0)
  return Math.max(0, remain - allocated)
}

function addBed() {
  form.beds.push(createBed())
}

function removeBed(index) {
  form.beds.splice(index, 1)
}

// -------------------- 详情 --------------------
const detailVisible = ref(false)
const detail = ref(null)
const detailBedNoMap = computed(() => {
  const map = {}
  ;(detail.value?.beds || []).forEach((bed) => {
    map[bed.id] = bed.bedNo
  })
  return map
})

const detailItemsByBed = computed(() => {
  const groups = new Map()
  ;(detail.value?.items || []).forEach((item) => {
    const bedIndex = item.bedIndex || 1
    if (!groups.has(bedIndex)) {
      groups.set(bedIndex, [])
    }
    groups.get(bedIndex).push(item)
  })
  return [...groups.entries()]
    .sort((a, b) => a[0] - b[0])
    .map(([bedIndex, items]) => ({ bedIndex, items }))
})

// -------------------- 关闭 --------------------
const closeVisible = ref(false)
const closeSaving = ref(false)
const closeTarget = ref(null)
const closeReason = ref('')

// -------------------- 列表加载 --------------------
async function loadPlans() {
  loading.value = true
  try {
    const data = await fetchCutPlans({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      status: query.status || undefined,
      cutDate: query.cutDate || undefined
    })
    plans.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    Message.error('加载裁剪计划失败: ' + (e.message || '网络异常'))
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  loadPlans()
}

function resetFilter() {
  query.keyword = ''
  query.status = undefined
  query.cutDate = undefined
  query.page = 1
  loadPlans()
}

function handlePageChange(page) {
  query.page = page
  loadPlans()
}

function handlePageSizeChange(size) {
  query.size = size
  query.page = 1
  loadPlans()
}

// -------------------- 排产单选项 --------------------
async function loadScheduleOptions(excludePlanId) {
  try {
    scheduleOptions.value = (await fetchCutPlanScheduleOptions({ excludePlanId })) || []
  } catch (e) {
    Message.error('加载可裁剪排产单失败: ' + (e.message || '网络异常'))
  }
}

async function loadTeamOptions() {
  try {
    const data = await fetchTeams({ page: 1, size: 100, processCode: 'CUTTING', status: 'ENABLED' })
    teamOptions.value = data?.records || []
  } catch (e) {
    Message.error('加载裁剪班组失败: ' + (e.message || '网络异常'))
  }
}

function normalizeScheduleItems(items) {
  return (items || []).map((item) => ({
    id: item.id,
    productNumber: item.productNumber,
    productName: item.productName,
    colorName: item.colorName,
    sizeCode: item.sizeCode,
    scheduleQty: Number(item.scheduleQty || 0),
    plannedQty: Number(item.plannedQty || 0),
    remainingQty: Number(item.remainingQty || 0),
    cutQty: Number(item.cutQty || 0),
    bomNumber: item.bomNumber || ''
  }))
}

function handleScheduleChange() {
  form.productNumber = undefined
  form.beds = []
  previewItems.value = []
  form.bomNumber = ''
  const option = scheduleOptions.value.find((schedule) => schedule.id === form.scheduleId)
  scheduleItems.value = normalizeScheduleItems(option?.items)
  const first = productOptions.value[0]
  if (first) {
    form.productNumber = first.value
    handleProductChange()
  }
}

function handleProductChange() {
  form.beds = []
  form.beds.push(createBed())
  previewItems.value = []
  const matched = scheduleItems.value.find((row) => row.productNumber === form.productNumber)
  form.bomNumber = matched?.bomNumber || ''
}

// -------------------- 配料分析 --------------------
let previewSeq = 0
async function loadPreview() {
  if (!form.scheduleId || !form.productNumber) {
    Message.warning('请先选择排产单与商品')
    return
  }
  const sizes = []
  form.beds.forEach((bed, bedIndex) => {
    productItems.value.forEach((item) => {
      const qty = Number(bed.qty?.[item.id] || 0)
      if (qty > 0) {
        sizes.push({
          bedIndex: bedIndex + 1,
          scheduleItemId: item.id,
          colorName: item.colorName,
          sizeCode: item.sizeCode,
          qty
        })
      }
    })
  })
  if (!sizes.length) {
    Message.warning('请先填写床次计划裁剪数量')
    return
  }
  const seq = ++previewSeq
  previewLoading.value = true
  try {
    const items = await previewCutPlanBom({
      scheduleId: form.scheduleId,
      productNumber: form.productNumber,
      sizes
    })
    if (seq !== previewSeq) {
      return
    }
    previewItems.value = items
    if (!previewItems.value.length) {
      Message.info('未匹配到可用 BOM，配料为空')
    }
  } catch (e) {
    if (seq === previewSeq) {
      Message.error('配料展开失败: ' + (e.message || '网络异常'))
    }
  } finally {
    if (seq === previewSeq) {
      previewLoading.value = false
    }
  }
}

let previewTimer = null
watch(
  () => JSON.stringify(form.beds.map((bed) => bed.qty)),
  () => {
    if (!formVisible.value || !form.scheduleId || !form.productNumber || formTotal.value <= 0) {
      previewSeq++
      previewItems.value = []
      previewLoading.value = false
      return
    }
    if (previewTimer) clearTimeout(previewTimer)
    previewTimer = setTimeout(() => loadPreview(), 300)
  }
)

// -------------------- 新建 / 编辑 --------------------
function openCreate() {
  Object.assign(form, {
    id: null,
    scheduleId: undefined,
    productNumber: undefined,
    teamId: undefined,
    cutDate: todayStr(),
    remark: '',
    bomNumber: '',
    beds: []
  })
  scheduleItems.value = []
  previewItems.value = []
  formTab.value = 'beds'
  formVisible.value = true
  loadScheduleOptions()
  loadTeamOptions()
}

async function openEdit(record) {
  try {
    await loadScheduleOptions(record.id)
    await loadTeamOptions()
    const data = await fetchCutPlanDetail(record.id)
    let scheduleOption = scheduleOptions.value.find((schedule) => schedule.id === data.scheduleId)
    if (!scheduleOption) {
      scheduleOption = {
        id: data.scheduleId,
        scheduleNo: data.scheduleNo,
        productSummary: data.productName,
        items: []
      }
      scheduleOptions.value.unshift(scheduleOption)
    }

    const mergedItems = normalizeScheduleItems(scheduleOption.items)
    const knownIds = new Set(mergedItems.map((item) => item.id))
    const planQtyByItem = new Map()
    ;(data.sizes || []).forEach((size) => {
      if (!size.scheduleItemId) {
        return
      }
      planQtyByItem.set(
        size.scheduleItemId,
        (planQtyByItem.get(size.scheduleItemId) || 0) + Number(size.planQty || 0)
      )
    })
    ;(data.sizes || []).forEach((size) => {
      if (!size.scheduleItemId || knownIds.has(size.scheduleItemId)) {
        return
      }
      knownIds.add(size.scheduleItemId)
      const planQty = planQtyByItem.get(size.scheduleItemId) || 0
      const scheduleQty = Number(size.scheduleQty || 0)
      mergedItems.push({
        id: size.scheduleItemId,
        productNumber: size.productNumber,
        productName: size.productName,
        colorName: size.colorName,
        sizeCode: size.sizeCode,
        scheduleQty,
        plannedQty: Math.max(0, scheduleQty - planQty),
        remainingQty: planQty,
        cutQty: 0,
        bomNumber: ''
      })
    })
    scheduleItems.value = mergedItems

    form.id = data.id
    form.scheduleId = data.scheduleId
    form.productNumber = data.productNumber
    form.teamId = data.teamId
    form.cutDate = data.cutDate
    form.remark = data.remark || ''
    form.bomNumber = data.bomNumber || ''
    form.beds = (data.beds || []).map((bed) => {
      const qty = {}
      ;(data.sizes || [])
        .filter((size) => size.bedId === bed.id)
        .forEach((size) => {
          qty[size.scheduleItemId] = Number(size.planQty || 0)
        })
      return {
        bedNo: bed.bedNo,
        layerCount: bed.layerCount,
        qty
      }
    })
    previewItems.value = data.items || []
    formTab.value = 'beds'
    formVisible.value = true
  } catch (e) {
    Message.error('加载裁剪计划失败: ' + (e.message || '网络异常'))
  }
}

async function submitForm() {
  if (!form.scheduleId) {
    Message.warning('请选择排产单')
    return false
  }
  if (!form.productNumber) {
    Message.warning('请选择商品')
    return false
  }
  if (!form.teamId) {
    Message.warning('请选择裁剪班组')
    return false
  }
  if (!form.cutDate) {
    Message.warning('请选择计划裁剪日期')
    return false
  }
  if (!form.beds.length) {
    Message.warning('请至少添加一个裁剪床次')
    return false
  }
  const beds = []
  for (let index = 0; index < form.beds.length; index++) {
    const bed = form.beds[index]
    const sizes = productItems.value
      .filter((item) => Number(bed.qty?.[item.id] || 0) > 0)
      .map((item) => ({
        scheduleItemId: item.id,
        planQty: Number(bed.qty[item.id])
      }))
    if (!sizes.length) {
      Message.warning(`床次 ${index + 1} 未分配任何尺码数量`)
      return false
    }
    beds.push({
      bedNo: String(index + 1),
      layerCount: 1,
      sizes
    })
  }
  const payload = {
    scheduleId: form.scheduleId,
    productNumber: form.productNumber,
    teamId: form.teamId,
    cutDate: form.cutDate,
    remark: form.remark,
    beds
  }
  formSaving.value = true
  try {
    if (form.id) {
      await updateCutPlan(form.id, payload)
      Message.success('裁剪计划已更新')
    } else {
      await createCutPlan(payload)
      Message.success('裁剪计划已创建')
    }
    formVisible.value = false
    loadPlans()
    return true
  } catch (e) {
    Message.error('保存失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    formSaving.value = false
  }
}

// -------------------- 状态流转 --------------------
async function handleConfirm(record) {
  try {
    await confirmCutPlan(record.id)
    Message.success('裁剪计划已下达')
    loadPlans()
  } catch (e) {
    Message.error('下达失败: ' + (e.message || '网络异常'))
  }
}

function handleMore(record, key) {
  if (key === 'close') {
    openClose(record)
  } else if (key === 'delete') {
    Modal.warning({
      title: '删除裁剪计划',
      content: `确认删除裁剪计划 ${record.cutPlanNo}？删除后不可恢复。`,
      hideCancel: false,
      onOk: async () => {
        try {
          await deleteCutPlan(record.id)
          Message.success('裁剪计划已删除')
          loadPlans()
        } catch (e) {
          Message.error('删除失败: ' + (e.message || '网络异常'))
        }
      }
    })
  }
}

// -------------------- 详情 --------------------
async function openDetail(record) {
  try {
    detail.value = await fetchCutPlanDetail(record.id)
    detailVisible.value = true
  } catch (e) {
    Message.error('加载裁剪计划详情失败: ' + (e.message || '网络异常'))
  }
}

// -------------------- 关闭 --------------------
function openClose(record) {
  closeTarget.value = record
  closeReason.value = ''
  closeVisible.value = true
}

async function submitClose() {
  if (!String(closeReason.value || '').trim()) {
    Message.warning('请填写关闭原因')
    return false
  }
  closeSaving.value = true
  try {
    await closeCutPlan(closeTarget.value.id, closeReason.value)
    Message.success('裁剪计划已关闭')
    closeVisible.value = false
    loadPlans()
    return true
  } catch (e) {
    Message.error('关闭失败: ' + (e.message || '网络异常'))
    return false
  } finally {
    closeSaving.value = false
  }
}

// -------------------- 床次工票 --------------------
const ticketVisible = ref(false)
const ticketPlan = ref(null)
const printingAll = ref(false)

async function openTickets(record) {
  try {
    ticketPlan.value = await fetchCutPlanDetail(record.id)
    ticketVisible.value = true
  } catch (e) {
    Message.error('加载床次工票失败: ' + (e.message || '网络异常'))
  }
}

function ticketSizeCount(bed) {
  return (ticketPlan.value?.sizes || []).filter((size) => size.bedId === bed.id).length
}

function buildTicket(bed) {
  const plan = ticketPlan.value || {}
  return {
    qrToken: bed.qrToken,
    cutPlanNo: plan.cutPlanNo,
    scheduleNo: plan.scheduleNo,
    productNumber: plan.productNumber,
    productName: plan.productName,
    teamName: plan.teamName,
    cutDate: plan.cutDate,
    bedNo: bed.bedNo,
    layerCount: bed.layerCount,
    planQty: bed.planQty,
    actualQty: bed.actualQty,
    sizes: (plan.sizes || [])
      .filter((size) => size.bedId === bed.id)
      .map((size) => ({
        colorName: size.colorName,
        sizeCode: size.sizeCode,
        planQty: size.planQty,
        actualQty: size.actualQty,
        remainQty: Number(size.planQty || 0) - Number(size.actualQty || 0)
      }))
  }
}

async function printOne(bed) {
  try {
    await printBedTickets([buildTicket(bed)])
  } catch (e) {
    Message.error('打印失败: ' + (e.message || '未知错误'))
  }
}

async function printAllTickets() {
  const beds = ticketPlan.value?.beds || []
  if (!beds.length) {
    return
  }
  printingAll.value = true
  try {
    await printBedTickets(beds.map((bed) => buildTicket(bed)))
  } catch (e) {
    Message.error('打印失败: ' + (e.message || '未知错误'))
  } finally {
    printingAll.value = false
  }
}

// -------------------- 格式化 --------------------
function statusMeta(status) {
  return {
    DRAFT: { label: '草稿', color: 'blue' },
    CONFIRMED: { label: '已下达', color: 'cyan' },
    COMPLETED: { label: '已完成（历史）', color: 'purple' },
    CLOSED: { label: '已关闭', color: 'gray' }
  }[status] || { label: status || '-', color: 'gray' }
}

function stockStatusMeta(status) {
  return {
    FULL: { label: '全部到货', color: 'green' },
    PARTIAL: { label: '部分到货', color: 'orange' },
    NONE: { label: '无库存', color: 'red' },
    UNKNOWN: { label: '查询失败', color: 'gray' }
  }[status] || { label: '-', color: 'gray' }
}

function todayStr() {
  const date = new Date()
  const offset = date.getTimezoneOffset()
  return new Date(date.getTime() - offset * 60000).toISOString().slice(0, 10)
}

function formatDate(value) {
  if (!value) return '-'
  return String(value).substring(0, 10)
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').substring(0, 19)
}

function formatQty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 4 })
}

// -------------------- 生命周期 --------------------
onMounted(() => {
  loadPlans()
  nextTick(measureHeight)
  resizeObserver = new ResizeObserver(measureHeight)
  if (tableWrap.value) {
    resizeObserver.observe(tableWrap.value)
  }
})

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  if (previewTimer) clearTimeout(previewTimer)
})
</script>

<style scoped>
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

.table-wrap {
  flex: 1;
  min-height: 160px;
  min-width: 0;
  overflow: hidden;
}

.table-wrap :deep(.arco-table-body) {
  min-height: var(--table-body-height) !important;
}

.table-wrap :deep(.arco-table.arco-table-empty .arco-table-header) {
  overflow-x: hidden;
  scrollbar-width: none;
}

.table-wrap :deep(.arco-table.arco-table-empty .arco-table-header::-webkit-scrollbar) {
  display: none;
  height: 0;
}

.filter-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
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

.cell-sep {
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 13px;
  color: var(--color-text-2);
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

.section-hint {
  font-weight: 400;
  font-size: 12px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0 16px;
}

.total-inline {
  margin-left: auto;
  font-weight: 400;
  color: var(--color-text-2);
}

.total-inline b {
  color: rgb(var(--primary-6));
  font-family: monospace, SFMono-Regular, Consolas;
  font-size: 15px;
}

.plan-modal-body {
  height: clamp(460px, 64vh, 700px);
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
}

.plan-form {
  flex: none;
}

.plan-tabs {
  flex: 1 1 auto;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.plan-tabs :deep(.arco-tabs-nav) {
  flex: none;
}

.plan-tabs :deep(.arco-tabs-content) {
  flex: 1 1 auto;
  min-height: 0;
  overflow: hidden;
}

.plan-tabs :deep(.arco-tabs-content-list) {
  height: 100%;
}

.plan-tabs :deep(.arco-tabs-content-item.arco-tabs-content-item-active) {
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.plan-tabs :deep(.arco-tabs-pane) {
  height: 100%;
}

.tab-pane-body {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tab-toolbar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
}

.tab-toolbar-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.tab-toolbar-right .total-inline {
  margin-left: 0;
}

.preview-list {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding-right: 4px;
}

.hint-icon {
  font-size: 14px;
  color: var(--color-text-3);
  cursor: help;
}

.hint-icon:hover {
  color: rgb(var(--primary-6));
}

.bed-list {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding-right: 4px;
}

.bed-card {
  border: 1px solid var(--color-neutral-3);
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.bed-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.bed-title {
  font-weight: 600;
  font-size: 13px;
  color: var(--color-text-1);
}

.detail-bed-group {
  margin-bottom: 14px;
}

.detail-bed-title {
  font-weight: 600;
  font-size: 13px;
  color: var(--color-text-1);
  margin-bottom: 6px;
}

.bed-label {
  font-size: 12px;
  color: var(--color-text-3);
}

.bed-total {
  font-size: 12px;
  color: var(--color-text-3);
  margin-left: auto;
}

.bed-total b {
  color: var(--color-text-1);
  font-family: monospace, SFMono-Regular, Consolas;
}

.empty-hint {
  padding: 18px;
  text-align: center;
  font-size: 12px;
  color: var(--color-text-3);
  background: var(--color-fill-1);
  border-radius: 6px;
}

.ticket-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ticket-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.ticket-title {
  font-size: 15px;
  font-weight: 600;
  font-family: monospace, SFMono-Regular, Consolas;
}

.ticket-tip {
  padding-bottom: 4px;
}
</style>
