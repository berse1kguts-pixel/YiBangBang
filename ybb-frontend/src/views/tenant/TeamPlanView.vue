<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar">
        <div class="filter-bar">
          <a-input
            v-model="query.scheduleNo"
            placeholder="生产单号"
            allow-clear
            style="width: 160px"
            @press-enter="loadTeamView"
          />
          <a-input
            v-model="query.product"
            placeholder="商品"
            allow-clear
            style="width: 160px"
            @press-enter="loadTeamView"
          />
          <a-range-picker
            v-model="filterDateRange"
            value-format="YYYY-MM-DD"
            allow-clear
            style="width: 240px"
          />
          <a-button type="primary" @click="loadTeamView">
            <template #icon><icon-search /></template>查询
          </a-button>
          <a-button @click="resetFilter">
            <template #icon><icon-refresh /></template>重置
          </a-button>
        </div>
        <div class="toolbar-right">
          <a-button type="primary" @click="openCreate">
            <template #icon><icon-plus /></template>新建分配
          </a-button>
        </div>
      </div>
    </template>

    <div class="main-layout">
      <div class="team-panel">
        <div class="panel-title">班组列表</div>
        <div class="team-list">
          <div
            v-for="team in teamOptions"
            :key="team.id"
            class="team-item"
            :class="{ active: activeTeamId === team.id }"
            @click="selectTeam(team)"
          >
            <div class="team-row">
              <span class="bold">{{ team.teamName }}</span>
              <span class="sub-text">{{ team.memberCount || 0 }} 人</span>
            </div>
            <div class="sub-text">{{ team.teamCode }} · {{ team.workshop || '-' }}</div>
          </div>
          <div v-if="!teamOptions.length" class="empty">暂无班组</div>
        </div>
      </div>

      <div class="plan-panel">
        <div class="panel-title">班组计划 · {{ activeTeamName }}</div>
        <a-table
          :data="teamViewRows"
          :loading="teamViewLoading"
          :pagination="false"
          row-key="scheduleId"
          size="small"
          :expandable="{ width: 36 }"
          v-model:expanded-keys="expandedKeys"
          :scroll="{ x: 1260 }"
        >
          <template #columns>
            <a-table-column title="班组" :width="120">
              <template #cell="{ record }"><span>{{ record.teamName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="生产单号" :width="150">
              <template #cell="{ record }"><span class="mono">{{ record.scheduleNo || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="商品" :width="200" ellipsis>
              <template #cell="{ record }">
                <div class="stack-cell">
                  <span>{{ record.productName || '-' }}</span>
                  <span class="sub-text mono">{{ record.productNumber || '-' }}</span>
                </div>
              </template>
            </a-table-column>
            <a-table-column title="颜色尺码" :width="110" align="center">
              <template #cell="{ record }"><span class="text-muted">{{ record.items?.length || 0 }} 行</span></template>
            </a-table-column>
            <a-table-column title="计划数" :width="100" align="right">
              <template #cell="{ record }"><span>{{ record.planQty }}</span></template>
            </a-table-column>
            <a-table-column title="交期" :width="115" align="center">
              <template #cell="{ record }"><span>{{ record.deliveryDate || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="已分配" :width="100" align="right">
              <template #cell="{ record }"><span class="bold">{{ record.totalQty }}</span></template>
            </a-table-column>
            <a-table-column title="日历" :width="380">
              <template #cell="{ record }">
                <div class="mini-calendar">
                  <div
                    v-for="d in filterDates"
                    :key="d"
                    class="mini-day"
                    :class="{ overdue: isDateOverdue(record, d) && num(record.dailyQty?.[d]) > 0 }"
                    :title="isDateOverdue(record, d) ? `${d} 已超过交期 ${record.deliveryDate}` : d"
                  >
                    <span class="mini-date">{{ d.slice(5) }}</span>
                    <span class="mini-qty" :class="{ filled: num(record.dailyQty?.[d]) > 0 }">
                      {{ num(record.dailyQty?.[d]) > 0 ? record.dailyQty[d] : '-' }}
                    </span>
                  </div>
                </div>
              </template>
            </a-table-column>
            <a-table-column title="操作" :width="150" align="center">
              <template #cell="{ record }">
                <div class="op-cell">
                  <a-button type="text" size="small" @click="openCalendar(record)">查看</a-button>
                  <a-popconfirm content="确定删除该班组该生产单的全部分配？" @ok="removeWhole(record)">
                    <a-button type="text" size="small" status="danger">删除</a-button>
                  </a-popconfirm>
                </div>
              </template>
            </a-table-column>
          </template>
          <template #expand-row="{ record }">
            <div class="expand-panel">
              <div class="expand-title">颜色尺码明细（{{ record.items?.length || 0 }}）</div>
              <table class="expand-table">
                <thead>
                  <tr>
                    <th>颜色</th>
                    <th>尺码</th>
                    <th class="align-right">计划数</th>
                    <th class="align-right">已分配</th>
                    <th>交期</th>
                    <th v-for="d in filterDates" :key="d" :class="{ overdue: isDateOverdue(record, d) }">
                      {{ d.slice(5) }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="item in record.items || []" :key="item.scheduleItemId">
                    <td>{{ item.colorName || '-' }}</td>
                    <td>{{ item.sizeCode || '-' }}</td>
                    <td class="align-right">{{ item.planQty }}</td>
                    <td class="align-right bold">{{ item.totalQty }}</td>
                    <td>{{ item.deliveryDate || '-' }}</td>
                    <td
                      v-for="d in filterDates"
                      :key="d"
                      class="align-right"
                      :class="{ overdue: item.deliveryDate && d > item.deliveryDate }"
                    >
                      {{ item.dailyQty?.[d] || '-' }}
                    </td>
                  </tr>
                  <tr class="sum-row">
                    <td colspan="4" class="align-right bold">合计</td>
                    <td>-</td>
                    <td v-for="d in filterDates" :key="d" class="align-right bold">
                      {{ record.dailyQty?.[d] || '-' }}
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
        </a-table>
      </div>
    </div>

    <template #footer>
      <a-pagination
        :total="teamViewTotal"
        :current="teamViewPage.current"
        :page-size="teamViewPage.size"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="handlePageChange"
        @page-size-change="handlePageSizeChange"
      />
    </template>
  </PageLayout>

  <a-drawer
    v-model:visible="calendarDrawerVisible"
    :title="`日历明细 · ${calendarRow?.teamName || ''} ${calendarRow?.colorName || ''}/${calendarRow?.sizeCode || ''}`"
    :width="820"
    unmount-on-close
  >
    <a-table :data="calendarRow?.assignments || []" :pagination="false" row-key="id" size="small">
      <template #columns>
        <a-table-column title="日期" :width="120">
          <template #cell="{ record }"><span>{{ record.workDate }}</span></template>
        </a-table-column>
        <a-table-column title="排产单号" :width="160">
          <template #cell="{ record }"><span class="mono">{{ record.scheduleNo || '-' }}</span></template>
        </a-table-column>
        <a-table-column title="商品" :width="180" ellipsis>
          <template #cell="{ record }"><span>{{ record.productName || '-' }}</span></template>
        </a-table-column>
        <a-table-column title="批次号" :width="180">
          <template #cell="{ record }"><span class="mono sub-text">{{ record.batchNo || '-' }}</span></template>
        </a-table-column>
        <a-table-column title="分配数量" :width="110" align="right">
          <template #cell="{ record }"><span class="bold">{{ record.assignedQty }}</span></template>
        </a-table-column>
        <a-table-column title="分配人" :width="100">
          <template #cell="{ record }"><span class="sub-text">{{ record.assignedBy || '-' }}</span></template>
        </a-table-column>
        <a-table-column title="操作" :width="80" align="center">
          <template #cell="{ record }">
            <a-button type="text" size="small" status="danger" @click="removeAssignment(record)">删除</a-button>
          </template>
        </a-table-column>
      </template>
    </a-table>
  </a-drawer>

  <a-modal
    v-model:visible="createVisible"
    title="新建班组计划分配"
    :on-before-ok="submitCreate"
    :ok-loading="saving"
    :mask-closable="false"
    :width="1280"
    unmount-on-close
  >
    <div class="create-body">
      <div class="form-grid two">
        <a-form-item label="班组" required>
          <a-select v-model="form.teamId" placeholder="请选择班组" style="width: 100%">
            <a-option v-for="t in teamOptions" :key="t.id" :value="t.id">
              {{ t.teamName }}（{{ t.teamCode }}）
            </a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="开始日期" required>
          <a-date-picker
            v-model="form.startDate"
            value-format="YYYY-MM-DD"
            :disabled-date="disabledPast"
            style="width: 100%"
            placeholder="选择开始日期"
          />
        </a-form-item>
      </div>

      <div class="section-title">
        <span>已选生产单明细（{{ selectedItems.length }}）</span>
        <a-button type="outline" size="small" @click="openPicker">
          <template #icon><icon-plus /></template>选择生产单明细
        </a-button>
        <a-button size="small" :disabled="!selectedItems.length" @click="clearItems">清空</a-button>
      </div>
      <div class="fixed-table selected-table">
        <a-table
          :data="selectedItems"
          :pagination="false"
          row-key="scheduleItemId"
          size="small"
          :scroll="{ x: 1050, y: 150 }"
        >
          <template #columns>
            <a-table-column title="排产单号" :width="150">
              <template #cell="{ record }"><span class="mono">{{ record.scheduleNo }}</span></template>
            </a-table-column>
            <a-table-column title="商品" :width="180" ellipsis>
              <template #cell="{ record }"><span>{{ record.productName || record.productNumber }}</span></template>
            </a-table-column>
            <a-table-column title="颜色" :width="90">
              <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="尺码" :width="70" align="center">
              <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="可分配" :width="90" align="right">
              <template #cell="{ record }"><span>{{ record.availableQty }}</span></template>
            </a-table-column>
            <a-table-column title="交期" :width="110" align="center">
              <template #cell="{ record }"><span>{{ record.deliveryDate || '-' }}</span></template>
            </a-table-column>
            <a-table-column title="合计" :width="90" align="right">
              <template #cell="{ record }"><span class="bold">{{ rowTotal(record) }}</span></template>
            </a-table-column>
            <a-table-column title="操作" :width="70" align="center">
              <template #cell="{ record }">
                <a-button type="text" size="small" status="danger" @click="removeSelected(record)">移除</a-button>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>

      <div class="section-title matrix-title">
        <span>逐日分配数量</span>
        <a-input-number
          v-model="fillQty"
          :min="0"
          :precision="2"
          size="small"
          style="width: 130px"
          placeholder="每日数量"
        />
        <a-button
          type="primary"
          size="small"
          :disabled="!selectedItems.length || fillQty === null"
          @click="applyFillQty"
        >
          确定分配
        </a-button>
        <a-tooltip position="top">
          <icon-question-circle class="hint-icon" />
          <template #content>
            <div>输入每天件数后点「确定分配」，按所需天数向后扩展并自动分配；</div>
            <div>累计达到可分配数量后剩余天数为 0；超过交期的日期会标红；也可单独修改某一天。</div>
          </template>
        </a-tooltip>
      </div>
      <div class="fixed-table matrix-table">
        <a-table
          :data="selectedItems"
          :pagination="false"
          row-key="scheduleItemId"
          size="small"
          :scroll="{ x: matrixScrollX, y: 190 }"
        >
          <template #columns>
            <a-table-column title="生产单 / 颜色尺码" :width="200" fixed="left">
              <template #cell="{ record }">
                <div class="stack-cell">
                  <span class="mono">{{ record.scheduleNo }}</span>
                  <span class="sub-text">{{ record.colorName || '-' }} / {{ record.sizeCode || '-' }}</span>
                </div>
              </template>
            </a-table-column>
            <a-table-column title="合计" :width="90" align="right">
              <template #cell="{ record }"><span class="bold">{{ rowTotal(record) }}</span></template>
            </a-table-column>
            <a-table-column v-for="d in matrixDates" :key="d" :width="100" align="center">
              <template #title>
                <span :class="{ 'overdue-title': isAnyOverdue(d) }">{{ d.slice(5) }}</span>
              </template>
              <template #cell="{ record }">
                <a-input-number
                  v-model="dayMatrix[record.scheduleItemId][d]"
                  :class="{ 'overdue-cell': isOverdue(record, d) }"
                  :error="isOverdue(record, d)"
                  :title="isOverdue(record, d) ? `交期 ${record.deliveryDate}，该日期已超期` : ''"
                  :min="0"
                  :precision="2"
                  size="small"
                  style="width: 84px"
                  placeholder="-"
                />
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>

      <a-form-item label="备注" class="remark-item">
        <a-input v-model="form.remark" placeholder="选填" />
      </a-form-item>
    </div>
  </a-modal>

  <a-modal
    v-model:visible="pickerVisible"
    title="选择生产单明细"
    :on-before-ok="confirmPicker"
    :mask-closable="false"
    :width="960"
    unmount-on-close
  >
    <div class="picker-bar">
      <a-input
        v-model="pickerKeyword"
        placeholder="搜索排产单号 / 商品 / 颜色 / 尺码"
        allow-clear
        style="width: 300px"
        @press-enter="loadPickerItems"
      >
        <template #prefix><icon-search /></template>
      </a-input>
      <a-button type="primary" @click="loadPickerItems">
        <template #icon><icon-search /></template>查询
      </a-button>
      <span class="hint">可跨多个生产单多选，已选 {{ pickerSelectedIds.length }} 行</span>
    </div>
    <div class="fixed-table picker-table">
      <a-table
        :data="pickerItems"
        :pagination="false"
        row-key="scheduleItemId"
        size="small"
        :scroll="{ x: 840, y: 300 }"
      >
        <template #columns>
          <a-table-column title="" :width="44" align="center">
            <template #cell="{ record }">
              <a-checkbox
                :model-value="pickerSelectedIds.includes(record.scheduleItemId)"
                @change="(checked) => togglePicker(record, checked)"
              />
            </template>
          </a-table-column>
          <a-table-column title="排产单号" :width="150">
            <template #cell="{ record }"><span class="mono">{{ record.scheduleNo }}</span></template>
          </a-table-column>
          <a-table-column title="商品" :width="180" ellipsis>
            <template #cell="{ record }"><span>{{ record.productName || record.productNumber }}</span></template>
          </a-table-column>
          <a-table-column title="颜色" :width="90">
            <template #cell="{ record }"><span>{{ record.colorName || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="尺码" :width="70" align="center">
            <template #cell="{ record }"><span>{{ record.sizeCode || '-' }}</span></template>
          </a-table-column>
          <a-table-column title="计划数量" :width="100" align="right">
            <template #cell="{ record }"><span>{{ record.scheduleQty }}</span></template>
          </a-table-column>
          <a-table-column title="可分配" :width="100" align="right">
            <template #cell="{ record }"><span class="bold">{{ record.availableQty }}</span></template>
          </a-table-column>
          <a-table-column title="交期" :width="115" align="center">
            <template #cell="{ record }"><span>{{ record.deliveryDate || '-' }}</span></template>
          </a-table-column>
        </template>
      </a-table>
    </div>
  </a-modal>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  createTeamPlanBatch,
  deleteTeamPlanAssignment,
  deleteTeamPlanRow,
  fetchAssignableItems,
  fetchTeamPlanTeamView
} from '@/api/teamPlan'
import { fetchTeams } from '@/api/team'

const filterDateRange = ref([])
const query = reactive({ scheduleNo: '', product: '' })
const teamOptions = ref([])
const activeTeamId = ref(null)
const teamViewRows = ref([])
const teamViewTotal = ref(0)
const teamViewPage = reactive({ current: 1, size: 10 })
const teamViewLoading = ref(false)
const expandedKeys = ref([])

const calendarDrawerVisible = ref(false)
const calendarRow = ref(null)

const createVisible = ref(false)
const saving = ref(false)
const form = reactive({ teamId: undefined, startDate: todayStr(0), endDate: todayStr(6), remark: '' })

const pickerVisible = ref(false)
const pickerKeyword = ref('')
const pickerItems = ref([])
const pickerSelectedIds = ref([])
const selectedItems = ref([])
const dailyQty = reactive({})
const dayMatrix = reactive({})
const fillQty = ref(null)

const filterDates = computed(() => {
  const dates = new Set()
  teamViewRows.value.forEach((row) => {
    Object.entries(row.dailyQty || {}).forEach(([date, qty]) => {
      if (num(qty) > 0) dates.add(date)
    })
  })
  const sorted = Array.from(dates).sort()
  if (!sorted.length) return []
  return rangeDates([sorted[0], sorted[sorted.length - 1]]).slice(0, 45)
})
const matrixDates = computed(() => rangeDates([form.startDate, form.endDate]))
const matrixScrollX = computed(() => 200 + 90 + matrixDates.value.length * 100)

const activeTeamName = computed(() => {
  const team = teamOptions.value.find((t) => t.id === activeTeamId.value)
  return team?.teamName || '全部班组'
})

function num(value) {
  return Number(value || 0)
}

function isDateOverdue(record, date) {
  return (record.items || []).some((item) => item.deliveryDate && date > item.deliveryDate)
}

function todayStr(offset = 0) {
  const d = new Date()
  d.setDate(d.getDate() + offset)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function shiftDate(dateStr, offset) {
  const d = new Date(`${dateStr || todayStr()}T00:00:00`)
  d.setDate(d.getDate() + offset)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function rangeDates(range) {
  if (!range || range.length !== 2 || !range[0] || !range[1]) return []
  const result = []
  const start = new Date(`${range[0]}T00:00:00`)
  const end = new Date(`${range[1]}T00:00:00`)
  for (let d = start; d <= end; d.setDate(d.getDate() + 1)) {
    result.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`)
  }
  return result
}

function disabledPast(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return date < today
}

async function loadTeams() {
  try {
    const res = await fetchTeams({ page: 1, size: 200, status: 'ENABLED' })
    teamOptions.value = res.records || []
    if (!activeTeamId.value && teamOptions.value.length) {
      activeTeamId.value = teamOptions.value[0].id
    }
  } catch (e) {
    Message.error(e?.message || '加载班组失败')
  }
}

async function loadTeamView() {
  teamViewLoading.value = true
  try {
    const params = { page: teamViewPage.current, size: teamViewPage.size }
    if (activeTeamId.value) params.teamId = activeTeamId.value
    if (query.scheduleNo) params.scheduleNo = query.scheduleNo
    if (query.product) params.product = query.product
    if (filterDateRange.value?.length === 2) {
      params.startDate = filterDateRange.value[0]
      params.endDate = filterDateRange.value[1]
    }
    const res = await fetchTeamPlanTeamView(params)
    teamViewRows.value = res.records || []
    teamViewTotal.value = res.total || 0
  } catch (e) {
    Message.error(e?.message || '加载班组计划失败')
  } finally {
    teamViewLoading.value = false
  }
}

function selectTeam(team) {
  activeTeamId.value = team.id
  teamViewPage.current = 1
  loadTeamView()
}

function resetFilter() {
  filterDateRange.value = [todayStr(0), todayStr(13)]
  query.scheduleNo = ''
  query.product = ''
  teamViewPage.current = 1
  loadTeamView()
}

function handlePageChange(current) {
  teamViewPage.current = current
  loadTeamView()
}

function handlePageSizeChange(size) {
  teamViewPage.size = size
  teamViewPage.current = 1
  loadTeamView()
}

async function openCalendar(row) {
  calendarRow.value = row
  calendarDrawerVisible.value = true
}

async function removeAssignment(row) {
  try {
    await deleteTeamPlanAssignment(row.id)
    Message.success('已删除')
    await loadTeamView()
    const refreshed = teamViewRows.value.find(
      (r) => r.teamId === calendarRow.value?.teamId && r.scheduleId === calendarRow.value?.scheduleId
    )
    if (refreshed) {
      calendarRow.value = refreshed
    } else {
      calendarDrawerVisible.value = false
    }
  } catch (e) {
    Message.error(e?.message || '删除失败')
  }
}

async function removeWhole(row) {
  try {
    await deleteTeamPlanRow({ teamId: row.teamId, scheduleId: row.scheduleId })
    Message.success('已删除该行全部分配')
    if (calendarDrawerVisible.value && calendarRow.value?.teamId === row.teamId
        && calendarRow.value?.scheduleId === row.scheduleId) {
      calendarDrawerVisible.value = false
    }
    await loadTeamView()
  } catch (e) {
    Message.error(e?.message || '删除失败')
  }
}

function openCreate() {
  form.teamId = activeTeamId.value || undefined
  form.startDate = todayStr(0)
  form.endDate = todayStr(6)
  form.remark = ''
  fillQty.value = null
  selectedItems.value = []
  Object.keys(dailyQty).forEach((key) => delete dailyQty[key])
  Object.keys(dayMatrix).forEach((key) => delete dayMatrix[key])
  pickerItems.value = []
  pickerSelectedIds.value = []
  pickerKeyword.value = ''
  createVisible.value = true
}

function clearItems() {
  selectedItems.value = []
  Object.keys(dailyQty).forEach((key) => delete dailyQty[key])
  Object.keys(dayMatrix).forEach((key) => delete dayMatrix[key])
}

function removeSelected(item) {
  selectedItems.value = selectedItems.value.filter((i) => i.scheduleItemId !== item.scheduleItemId)
  delete dailyQty[item.scheduleItemId]
  delete dayMatrix[item.scheduleItemId]
}

async function openPicker() {
  pickerSelectedIds.value = selectedItems.value.map((i) => i.scheduleItemId)
  pickerKeyword.value = ''
  pickerVisible.value = true
  await loadPickerItems()
}

async function loadPickerItems() {
  try {
    const params = {}
    if (pickerKeyword.value) params.keyword = pickerKeyword.value
    if (form.teamId) params.teamId = form.teamId
    pickerItems.value = await fetchAssignableItems(params)
  } catch (e) {
    Message.error(e?.message || '加载生产单明细失败')
  }
}

function togglePicker(item, checked) {
  if (checked) {
    if (!pickerSelectedIds.value.includes(item.scheduleItemId)) pickerSelectedIds.value.push(item.scheduleItemId)
  } else {
    pickerSelectedIds.value = pickerSelectedIds.value.filter((id) => id !== item.scheduleItemId)
  }
}

function confirmPicker() {
  const map = new Map(pickerItems.value.map((i) => [i.scheduleItemId, i]))
  selectedItems.value = pickerSelectedIds.value.map((id) => map.get(id)).filter(Boolean)
  const validIds = new Set(selectedItems.value.map((i) => i.scheduleItemId))
  Object.keys(dayMatrix).forEach((id) => {
    if (!validIds.has(Number(id))) delete dayMatrix[id]
  })
  Object.keys(dailyQty).forEach((id) => {
    if (!validIds.has(Number(id))) delete dailyQty[id]
  })
  selectedItems.value.forEach((item) => {
    const id = item.scheduleItemId
    if (!dayMatrix[id]) dayMatrix[id] = {}
    matrixDates.value.forEach((d) => {
      if (dayMatrix[id][d] === undefined) dayMatrix[id][d] = 0
    })
    Object.keys(dayMatrix[id]).forEach((d) => {
      if (!matrixDates.value.includes(d)) delete dayMatrix[id][d]
    })
    if (dailyQty[id] === undefined) dailyQty[id] = 0
  })
  return true
}

watch(() => form.teamId, () => {
  selectedItems.value = []
  Object.keys(dailyQty).forEach((key) => delete dailyQty[key])
  Object.keys(dayMatrix).forEach((key) => delete dayMatrix[key])
  if (pickerVisible.value) loadPickerItems()
})

/** 逐日铺满：累计到可分配余量即止，剩余天数置 0 */
function fillRow(id, perDay) {
  const item = selectedItems.value.find((i) => i.scheduleItemId === id)
  let remaining = num(item?.availableQty)
  if (!dayMatrix[id]) dayMatrix[id] = {}
  matrixDates.value.forEach((d) => {
    if (remaining <= 0) {
      dayMatrix[id][d] = 0
      return
    }
    const qty = Math.min(num(perDay), remaining)
    dayMatrix[id][d] = Math.round(qty * 100) / 100
    remaining = Math.round((remaining - qty) * 100) / 100
  })
  dailyQty[id] = num(perDay)
}

function isOverdue(row, date) {
  return !!row.deliveryDate && date > row.deliveryDate
}

function isAnyOverdue(date) {
  return selectedItems.value.some((row) => isOverdue(row, date))
}

function applyFillQty() {
  if (fillQty.value === null || fillQty.value === undefined) return
  const perDay = num(fillQty.value)
  if (perDay <= 0) {
    Message.warning('每日数量必须大于 0')
    return
  }
  if (!form.startDate) {
    Message.warning('请先选择开始日期')
    return
  }
  if (!selectedItems.value.length) {
    Message.warning('请先选择生产单明细')
    return
  }
  const maxAvailable = Math.max(...selectedItems.value.map((item) => num(item.availableQty)))
  const neededDays = Math.max(1, Math.ceil(maxAvailable / perDay))
  const totalDays = Math.max(matrixDates.value.length, neededDays)
  form.endDate = shiftDate(form.startDate, totalDays - 1)
  selectedItems.value.forEach((item) => fillRow(item.scheduleItemId, perDay))
}

function rowTotal(row) {
  const values = dayMatrix[row.scheduleItemId] || {}
  return matrixDates.value.reduce((sum, d) => sum + num(values[d]), 0).toFixed(2)
}

async function submitCreate() {
  if (!form.teamId) {
    Message.warning('请选择班组')
    return false
  }
  if (!form.startDate) {
    Message.warning('请选择开始日期')
    return false
  }
  const dates = matrixDates.value
  if (!dates.length) {
    Message.warning('请选择开始日期')
    return false
  }
  if (!selectedItems.value.length) {
    Message.warning('请至少选择一个生产单明细')
    return false
  }
  const lines = []
  for (const item of selectedItems.value) {
    const qtyByDate = {}
    dates.forEach((d) => {
      const qty = num(dayMatrix[item.scheduleItemId]?.[d])
      if (qty > 0) qtyByDate[d] = qty
    })
    const total = Object.values(qtyByDate).reduce((a, b) => a + b, 0)
    if (total <= 0) continue
    if (total > num(item.availableQty)) {
      Message.warning(`「${item.colorName || '-'}/${item.sizeCode || '-'}」分配数量不能超过可分配余量`)
      return false
    }
    lines.push({ scheduleItemId: item.scheduleItemId, qtyByDate })
  }
  if (!lines.length) {
    Message.warning('请至少填写一天的分配数量')
    return false
  }
  const uniform = lines.every((line) => {
    const values = Object.values(line.qtyByDate)
    return values.every((v) => v === values[0])
  })
  saving.value = true
  try {
    await createTeamPlanBatch({
      teamId: form.teamId,
      startDate: dates[0],
      endDate: dates[dates.length - 1],
      assignMode: uniform ? 'AUTO' : 'MANUAL',
      remark: form.remark || undefined,
      lines
    })
    Message.success('分配成功')
    createVisible.value = false
    activeTeamId.value = form.teamId
    teamViewPage.current = 1
    await loadTeamView()
    return true
  } catch (e) {
    Message.error(e?.message || '分配失败')
    return false
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  filterDateRange.value = [todayStr(0), todayStr(13)]
  await loadTeams()
  await loadTeamView()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-width: 0;
}

.filter-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
}

.toolbar-right {
  position: absolute;
  top: 14px;
  right: 16px;
  display: flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}

.main-layout {
  display: flex;
  flex: 1;
  min-height: 0;
  min-width: 0;
  gap: 12px;
}

.team-panel {
  flex: 0 0 220px;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  overflow: hidden;
}

.panel-title {
  flex: none;
  padding: 10px 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
  background: var(--color-fill-1);
  border-bottom: 1px solid var(--color-border-2);
}

.team-list {
  flex: 1;
  overflow-y: auto;
}

.team-item {
  padding: 10px 12px;
  border-bottom: 1px solid var(--color-border-3);
  cursor: pointer;
  transition: background 0.15s;
}

.team-item:hover {
  background: var(--color-fill-1);
}

.team-item.active {
  background: var(--color-primary-light-1);
  border-left: 3px solid rgb(var(--primary-6));
  padding-left: 9px;
}

.team-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 3px;
}

.plan-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--color-border-2);
  border-radius: 8px;
  overflow: hidden;
}

.empty {
  padding: 20px 12px;
  text-align: center;
  color: var(--color-text-4);
  font-size: 12px;
}

.expand-panel {
  padding: 10px 12px;
  background: var(--color-fill-1);
}

.expand-title {
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-2);
}

.expand-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.expand-table th,
.expand-table td {
  padding: 6px 8px;
  border: 1px solid var(--color-border-2);
  text-align: center;
}

.expand-table th {
  background: var(--color-fill-2);
  color: var(--color-text-2);
  font-weight: 600;
}

.align-right {
  text-align: right;
}

.align-left {
  text-align: left;
}

.expand-table th.overdue {
  color: #f53f3f;
}

.expand-table td.overdue {
  background: #ffece8;
  color: #f53f3f;
}

.expand-table .sum-row {
  background: var(--color-fill-2);
}

.mini-calendar {
  display: flex;
  gap: 3px;
  overflow-x: auto;
  padding-bottom: 2px;
}

.mini-day {
  flex: 0 0 42px;
  display: flex;
  flex-direction: column;
  align-items: center;
  border: 1px solid var(--color-border-3);
  border-radius: 4px;
  padding: 2px 0;
}

.mini-date {
  font-size: 10px;
  color: var(--color-text-4);
}

.mini-qty {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-text-4);
}

.mini-qty.filled {
  color: rgb(var(--primary-6));
}

.mini-day.overdue {
  background: #ffece8;
  border-color: #f53f3f;
}

.mini-day.overdue .mini-date,
.mini-day.overdue .mini-qty {
  color: #f53f3f;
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

.op-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  white-space: nowrap;
}

.create-body {
  max-height: 72vh;
  overflow-y: auto;
  padding-right: 4px;
}

.form-grid.two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 8px 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}

.matrix-title {
  margin-top: 16px;
}

.hint {
  font-size: 12px;
  font-weight: 400;
  color: var(--color-text-3);
}

.hint-icon {
  font-size: 15px;
  color: var(--color-text-3);
  cursor: help;
}

.overdue-title {
  color: #f53f3f;
  font-weight: 600;
}

.overdue-cell :deep(.arco-input) {
  background: #ffece8 !important;
  color: #f53f3f !important;
  border-color: #f53f3f !important;
}

.fixed-table {
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  overflow: hidden;
}

.selected-table {
  height: 190px;
}

.matrix-table {
  height: 230px;
}

.picker-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.picker-table {
  height: 340px;
}

.remark-item {
  margin-top: 14px;
}

:deep(.arco-form-item) {
  margin-bottom: 12px;
}
</style>
