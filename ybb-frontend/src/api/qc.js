import { request } from './http'

/**
 * 质检项标准字典 API
 */
export function fetchQcItems(params) {
  return request('/tenant/qc/items', { params })
}

export function fetchQcItemOptions(category) {
  return request('/tenant/qc/items/options', { params: { category } })
}

export function createQcItem(data) {
  return request('/tenant/qc/items', { method: 'POST', body: data })
}

export function updateQcItem(id, data) {
  return request(`/tenant/qc/items/${id}`, { method: 'PUT', body: data })
}

export function toggleQcItemStatus(id, status) {
  return request(`/tenant/qc/items/${id}/status`, { method: 'PUT', params: { status } })
}

export function deleteQcItem(id) {
  return request(`/tenant/qc/items/${id}`, { method: 'DELETE' })
}

export function resetQcItemPresets() {
  return request('/tenant/qc/items/reset-presets', { method: 'POST' })
}

/**
 * 通过 CAS 发号服务获取单租户唯一业务编码
 */
export function fetchNextCode(bizType, prefix, length = 3) {
  return request('/tenant/system/code/next', { params: { bizType, prefix, length } })
}

// ==========================================
// 质检方案 (QcPlan) API
// ==========================================
export function fetchQcPlans(params) {
  return request('/tenant/qc/plans', { params })
}

export function fetchQcPlanDetail(id) {
  return request(`/tenant/qc/plans/${id}`)
}

export function createQcPlan(data) {
  return request('/tenant/qc/plans', { method: 'POST', body: data })
}

export function updateQcPlan(id, data) {
  return request(`/tenant/qc/plans/${id}`, { method: 'PUT', body: data })
}

export function toggleQcPlanStatus(id, status) {
  return request(`/tenant/qc/plans/${id}/status`, { method: 'PUT', params: { status } })
}

export function deleteQcPlan(id) {
  return request(`/tenant/qc/plans/${id}`, { method: 'DELETE' })
}

export function matchQcPlan(params) {
  return request('/tenant/qc/plans/match', { params })
}

export function fetchQcPlanOptions(params) {
  return request('/tenant/qc/plans/options', { params })
}

// ==========================================
// 质检台账与检验记录 (QcRecord) API
// ==========================================
export function fetchQcRecords(params) {
  return request('/tenant/qc/records', { params })
}

export function fetchQcRecordSummary(params) {
  return request('/tenant/qc/records/summary', { params })
}

export function fetchQcRecordDetail(id) {
  return request(`/tenant/qc/records/${id}`)
}

export function submitQcRecord(data) {
  return request('/tenant/qc/records', { method: 'POST', body: data })
}

export function updateQcDisposition(id, data) {
  return request(`/tenant/qc/records/${id}/disposition`, { method: 'PUT', body: data })
}

/**
 * 扫码/按单号联想生产上下文（产品编码/名称、BOM编码/名称、床次、扎号等）
 * 若生产模块接口尚未完全就绪，则优雅回退 fail-open
 */
export function lookupProductionContext(code) {
  return request('/tenant/production-tasks/lookup', { params: { code } }).catch(() => null)
}

/**
 * 查询质检部门真实质检员列表
 */
export function fetchInspectors() {
  return request('/tenant/qc/records/inspectors')
}

/**
 * 按扎单条码或单号查询真实生产与BOM资产
 */
export function scanQcBundle(code) {
  return request('/tenant/qc/records/scan-bundle', { params: { code } })
}

export function retryAiInspect(id) {
  return request(`/tenant/qc/records/${id}/retry-ai`, { method: 'POST' })
}



