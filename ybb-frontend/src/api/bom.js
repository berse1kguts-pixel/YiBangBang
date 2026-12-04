import { request } from './http'

/**
 * 1. 查询金蝶云 BOM 列表 (实时只读)
 */
export function fetchKingdeeBomList(params) {
  return request('/kingdee/bom/list', { params })
}

/**
 * 2. 查询金蝶云 BOM 完整用料明细
 */
export function fetchKingdeeBomDetail(params) {
  return request('/kingdee/bom/detail', { params })
}

/**
 * 3. 按成衣产品反查金蝶关联 BOM
 */
export function queryKingdeeBomByProduct(params) {
  return request('/kingdee/bom/by-product', { params })
}

/**
 * 4. 同步单个金蝶 BOM 到本地 MES 库 (幂等)
 */
export function syncKingdeeBomToMes(data) {
  return request('/kingdee/bom/sync', { method: 'POST', body: data })
}

/**
 * 5. 批量同步金蝶已审核 BOM 到本地 MES（mode: FULL / INCREMENTAL）
 */
export function syncBatchKingdeeBomToMes(data) {
  return request('/kingdee/bom/sync-batch', { method: 'POST', body: data })
}

/**
 * 6. 分页查询本地 MES 已入库 BOM 清单
 */
export function fetchLocalBomPage(params) {
  return request('/kingdee/bom/local/page', { params })
}

/**
 * 6.1 查询本地 MES BOM 树形结构 (成衣 -> 半成品 -> 裁片)
 */
export function fetchLocalBomTree(params) {
  return request('/kingdee/bom/local/tree', { params })
}

/**
 * 6.2 查询多级递归物料展开树 (成衣 -> 半成品 -> 裁片 -> 外购面料/辅料)
 */
export function fetchMultiLevelBomTree(params) {
  return request('/kingdee/bom/local/multi-level', { params })
}

/**
 * 6.3 获取款号/BOM下多级打平的候选投料物料清单 (供工艺路线工作室工序投料选择)
 */
export function fetchCandidateBomMaterials(params) {
  return request('/kingdee/bom/candidate-materials', { params })
}

/**
 * 7. 查询本地 MES BOM 详情及用料明细分录
 */
export function fetchLocalBomDetail(params) {
  return request('/kingdee/bom/local/detail', { params })
}

/**
 * 8. 删除本地 MES 的 BOM 记录
 */
export function deleteLocalBom(id) {
  return request(`/kingdee/bom/local/${id}`, { method: 'DELETE' })
}

/**
 * 9. 查询成衣可选的工艺路线列表
 */
export function fetchCandidateRoutings(params) {
  return request('/kingdee/bom/routing/list', { params })
}

/**
 * 10. 查询工艺路线及工序步骤明细
 */
export function fetchRoutingDetail(params) {
  return request('/kingdee/bom/routing/detail', { params })
}

/**
 * 11. 绑定已有工艺路线
 */
export function bindBomRouting(data) {
  return request('/kingdee/bom/routing/bind', { method: 'POST', body: data })
}

/**
 * 12. 解除“待核验”状态，确认原工艺路线继续有效
 */
export function confirmRoutingReviewed(data) {
  return request('/kingdee/bom/routing/confirm-reviewed', { method: 'POST', body: data })
}

/**
 * 13. 快速创建服装标准工序路线并绑定当前 BOM (从工序字典动态生成)
 */
export function createStandardRoutingAndBind(data) {
  return request('/kingdee/bom/routing/create-standard', { method: 'POST', body: data })
}

/**
 * 14. 查询工艺大类列表 (裁剪/缝制/包装)
 */
export function fetchProcessCategories() {
  return request('/kingdee/bom/process/categories')
}

/**
 * 15. 保存工艺大类
 */
export function saveProcessCategory(data) {
  return request('/kingdee/bom/process/category/save', { method: 'POST', body: data })
}

/**
 * 16. 删除工艺大类
 */
export function deleteProcessCategory(id) {
  return request(`/kingdee/bom/process/category/${id}`, { method: 'DELETE' })
}

/**
 * 17. 查询工序字典列表 (可按大类筛选)
 */
export function fetchProcessList(params) {
  return request('/kingdee/bom/process/list', { params })
}

/**
 * 18. 保存工序字典配置 (新增/编辑)
 */
export function saveProcess(data) {
  return request('/kingdee/bom/process/save', { method: 'POST', body: data })
}

/**
 * 19. 删除/停用工序
 */
export function deleteProcess(id) {
  return request(`/kingdee/bom/process/${id}`, { method: 'DELETE' })
}

/**
 * 20. 幂等初始化预置工序字典
 */
export function initDefaultProcess() {
  return request('/kingdee/bom/process/init-default', { method: 'POST' })
}

/**
 * 21. 整表保存工艺路线工序明细 (调序/增删/工价微调)
 */
export function saveRoutingSteps(data) {
  return request('/kingdee/bom/routing/steps/save', { method: 'POST', body: data })
}

/**
 * 22. 通过 CAS 发号服务获取单租户唯一业务编码
 */
export function fetchNextCode(bizType, prefix, length = 3) {
  return request('/tenant/system/code/next', { params: { bizType, prefix, length } })
}
