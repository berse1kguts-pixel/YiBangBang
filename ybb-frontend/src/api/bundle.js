import { request } from './http'

// -------------------- 裁片分包（扎包） --------------------
export function fetchBundleOverview() {
  return request('/tenant/cut-bundles/overview')
}

export function fetchPendingBeds(params) {
  return request('/tenant/cut-bundles/pending-beds', { params })
}

// 分包批次台账（主表）
export function fetchBatches(params) {
  return request('/tenant/cut-bundles/batches', { params })
}

export function fetchBatchDetails(id) {
  return request(`/tenant/cut-bundles/batches/${id}/details`)
}

export function fetchBedBundleSummary(params) {
  return request('/tenant/cut-bundles/bed-summary', { params })
}

// 生成分包批次，返回批次及扎包明细
export function createBundles(data) {
  return request('/tenant/cut-bundles', { method: 'POST', body: data })
}

export function voidBatch(id, reason) {
  return request(`/tenant/cut-bundles/batches/${id}/void`, { method: 'POST', body: { reason } })
}
