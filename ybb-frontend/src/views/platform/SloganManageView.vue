<template>
  <PageLayout>
    <!-- 顶部统一标准工具栏（对齐全系统风格） -->
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="list-title">工位提示语</h3>
          <span class="list-count">{{ totalCount }} 条</span>

          <div class="search-composite">
            <a-select
              v-model="searchScene"
              class="composite-select"
              placeholder="使用场景"
              allow-clear
              :bordered="false"
              style="width: 150px; flex: 0 0 150px;"
            >
              <a-option value="WORKER_EXIT">工人退出小结</a-option>
              <a-option value="QC_EXIT">质检退出小结</a-option>
            </a-select>
            <div class="composite-divider"></div>
            <a-select
              v-model="searchStatus"
              class="composite-select"
              placeholder="启用状态"
              allow-clear
              :bordered="false"
              style="width: 116px; flex: 0 0 116px;"
            >
              <a-option :value="1">已启用</a-option>
              <a-option :value="0">已停用</a-option>
            </a-select>
          </div>
        </div>

        <div class="toolbar-right">
          <button type="button" class="btn-action-blend btn-create" @click="openAddModal">
            <icon-plus class="action-ico" />
            <span>新增提示语</span>
          </button>
          <button type="button" class="btn-action-blend" @click="fetchList">
            <icon-refresh class="action-ico" />
            <span>刷新</span>
          </button>
        </div>
      </div>
    </template>

    <div class="slogan-page">
      <a-table
        :data="filteredRows"
        :pagination="false"
        :bordered="false"
        row-key="id"
        size="small"
        class="data-table"
      >
        <template #columns>
          <a-table-column title="排序" data-index="sortNo" :width="70" align="center" />
          <a-table-column title="场景" :width="150" align="center">
            <template #cell="{ record }">
              <a-tag :color="record.scene === 'QC_EXIT' ? 'arcoblue' : 'green'">
                {{ record.scene === 'QC_EXIT' ? '质检退出小结' : '工人退出小结' }}
              </a-tag>
            </template>
          </a-table-column>
          <a-table-column title="提示语内容" data-index="content" :min-width="360">
            <template #cell="{ record }">
              <span class="slogan-content">{{ record.content }}</span>
            </template>
          </a-table-column>
          <a-table-column title="启用" :width="80" align="center">
            <template #cell="{ record }">
              <a-switch
                :model-value="record.status === 1"
                size="small"
                @change="(v) => toggleStatus(record, v)"
              />
            </template>
          </a-table-column>
          <a-table-column title="操作" :width="150" align="center" fixed="right">
            <template #cell="{ record }">
              <a-button type="text" size="mini" status="warning" @click="openEditModal(record)">编辑</a-button>
              <a-button type="text" size="mini" status="danger" @click="handleDelete(record)">删除</a-button>
            </template>
          </a-table-column>
        </template>
      </a-table>

      <div class="slogan-tip">
        提示语为<b>全局配置，所有租户共用</b>。工位端「交接班/退出」的小结弹窗会从<b>已启用</b>提示语中<b>随机抽取</b>展示，多备几条轮换，避免工友看腻。
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <a-modal
      v-model:visible="modalVisible"
      :title="editingId ? '编辑提示语' : '新增提示语'"
      :ok-text="editingId ? '保存修改' : '新增'"
      :cancel-text="'取消'"
      :width="480"
      @ok="handleSave"
      @cancel="modalVisible = false"
    >
      <a-form :model="formData" layout="vertical">
        <a-form-item label="使用场景" required>
          <a-select v-model="formData.scene" placeholder="选择提示语出现的场景">
            <a-option value="WORKER_EXIT">工人退出小结（车缝/裁床/后道）</a-option>
            <a-option value="QC_EXIT">质检退出小结</a-option>
          </a-select>
        </a-form-item>
        <a-form-item label="提示语内容" required>
          <a-textarea
            v-model="formData.content"
            :max-length="100"
            show-word-limit
            :auto-size="{ minRows: 3, maxRows: 5 }"
            placeholder="例如：今天辛苦啦，感谢你用双手赋予每一件衣服温度与品质！"
          />
        </a-form-item>
        <a-form-item label="排序（小的排前面）">
          <a-input-number v-model="formData.sortNo" :min="0" :max="999" style="width: 140px;" />
        </a-form-item>
        <a-form-item label="启用状态">
          <a-switch v-model="formData.statusBool" />
          <span class="status-hint">{{ formData.statusBool ? '启用（工位端随机展示）' : '停用（不再展示）' }}</span>
        </a-form-item>
      </a-form>
    </a-modal>
  </PageLayout>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Message, Modal } from '@arco-design/web-vue'
import { IconPlus, IconRefresh } from '@arco-design/web-vue/es/icon'
import PageLayout from '@/components/PageLayout.vue'
import { fetchSlogans, createSlogan, updateSlogan, deleteSlogan } from '@/api/platform'

const rows = ref([])
const searchScene = ref('')
const searchStatus = ref()
const modalVisible = ref(false)
const editingId = ref(null)
const formData = ref({
  scene: 'WORKER_EXIT',
  content: '',
  sortNo: 0,
  statusBool: true
})

const filteredRows = computed(() => {
  return rows.value.filter(r => {
    if (searchScene.value && r.scene !== searchScene.value) return false
    if (searchStatus.value !== undefined && searchStatus.value !== '' && r.status !== searchStatus.value) return false
    return true
  })
})

const totalCount = computed(() => filteredRows.value.length)

async function fetchList() {
  try {
    const res = await fetchSlogans({ page: 1, size: 200 })
    rows.value = res?.records || []
  } catch (e) {
    Message.error('加载提示语失败')
  }
}

function openAddModal() {
  editingId.value = null
  formData.value = { scene: 'WORKER_EXIT', content: '', sortNo: 0, statusBool: true }
  modalVisible.value = true
}

function openEditModal(record) {
  editingId.value = record.id
  formData.value = {
    scene: record.scene,
    content: record.content,
    sortNo: record.sortNo ?? 0,
    statusBool: record.status === 1
  }
  modalVisible.value = true
}

async function handleSave() {
  const f = formData.value
  if (!f.scene || !f.content?.trim()) {
    Message.warning('请选择场景并填写提示语内容')
    return
  }
  const payload = {
    scene: f.scene,
    content: f.content.trim(),
    sortNo: f.sortNo ?? 0,
    status: f.statusBool ? 1 : 0
  }
  try {
    if (editingId.value) {
      await updateSlogan(editingId.value, payload)
      Message.success('提示语已更新')
    } else {
      await createSlogan(payload)
      Message.success('提示语已新增')
    }
    modalVisible.value = false
    fetchList()
  } catch (e) {
    Message.error(e?.message || '保存失败')
  }
}

async function toggleStatus(record, val) {
  try {
    await updateSlogan(record.id, {
      scene: record.scene,
      content: record.content,
      sortNo: record.sortNo ?? 0,
      status: val ? 1 : 0
    })
    Message.success(val ? '已启用' : '已停用')
    fetchList()
  } catch (e) {
    Message.error('状态更新失败')
  }
}

function handleDelete(record) {
  Modal.confirm({
    title: '删除提示语',
    content: `确定删除「${record.content}」吗？删除后工位端不再展示。`,
    okText: '删除',
    cancelText: '取消',
    async onOk() {
      await deleteSlogan(record.id)
      Message.success('已删除')
      fetchList()
    }
  })
}

onMounted(fetchList)
</script>

<style scoped>
/* 顶部标准工具栏（系统级一致性样式，与质检项库等页面统一） */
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
  color: var(--color-text-1, #1d2129);
  white-space: nowrap;
}

.list-count {
  font-size: 12px;
  color: var(--color-text-3, #86909c);
  white-space: nowrap;
}

/* 一体化融合筛选栏 */
.search-composite {
  display: inline-flex;
  align-items: center;
  height: 32px;
  width: auto;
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

.search-composite :deep(.composite-select) {
  flex-shrink: 0;
}

.search-composite :deep(.composite-select .arco-select-view) {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  padding: 0 2px 0 10px !important;
  font-size: 13px !important;
  height: 30px !important;
  line-height: 30px !important;
}

.search-composite :deep(.composite-select .arco-select-view-value) {
  font-size: 13px !important;
  color: var(--color-text-2, #4e5969) !important;
  font-weight: 400 !important;
  overflow: visible !important;
  white-space: nowrap !important;
  text-overflow: clip !important;
}

.search-composite :deep(.composite-select .arco-select-view-suffix) {
  color: var(--color-text-4, #86909c) !important;
  font-size: 12px !important;
  padding-right: 4px !important;
}

.composite-divider {
  width: 1px;
  height: 16px;
  background: var(--color-border-2, #e5e6eb);
  flex: 0 0 1px;
  margin: 0 4px;
}

/* 融入背景的轻质感操作按钮 */
.btn-action-blend {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--color-text-2, #4e5969);
  background: var(--color-fill-2, #f2f3f5);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.15s ease;
  white-space: nowrap;
  font-weight: 500;
}

.btn-action-blend:hover {
  background: var(--color-fill-3, #e5e6eb);
  color: var(--color-text-1, #1d2129);
  border-color: var(--color-border-3, #c9cdd4);
}

.btn-action-blend.btn-create {
  color: rgb(var(--primary-6));
  background: rgba(var(--primary-6), 0.08);
  border: 1px solid rgba(var(--primary-6), 0.24);
  font-weight: 600;
}

.btn-action-blend.btn-create:hover {
  background: rgba(var(--primary-6), 0.16);
  border-color: rgba(var(--primary-6), 0.45);
  color: rgb(var(--primary-7));
  transform: translateY(-1px);
  box-shadow: 0 2px 6px rgba(var(--primary-6), 0.15);
}

.btn-action-blend .action-ico {
  font-size: 14px;
}

.slogan-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.slogan-content {
  color: var(--color-text-1, #1d2129);
  line-height: 1.6;
}

.status-hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--color-text-3, #86909c);
}

.slogan-tip {
  font-size: 12px;
  color: var(--color-text-3, #86909c);
  background: var(--color-fill-1, #f7f8fa);
  border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px;
  padding: 10px 14px;
}
</style>
