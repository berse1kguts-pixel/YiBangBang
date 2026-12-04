import { request } from './http'

// -------------------- 缝制扫码报工与扎单流转 --------------------

// 扫码解析：扎信息 + 商品工艺路线工序
export function sewScan(bundleNo) {
  return request('/tenant/sew/scan', { params: { bundleNo } })
}

// 提交工序报工
export function sewReport(data) {
  return request('/tenant/sew/report', { method: 'POST', body: data })
}

// 流转台账（动作级流水）
export function fetchSewFlows(params) {
  return request('/tenant/sew/flows', { params })
}

// 流转台账按扎聚合（一扎一条）
export function fetchSewFlowSummary(params) {
  return request('/tenant/sew/flow-summary', { params })
}

// 单扎追溯
export function fetchSewTrace(bundleNo) {
  return request('/tenant/sew/trace', { params: { bundleNo } })
}

// 在制看板
export function fetchSewBoard(params) {
  return request('/tenant/sew/board', { params })
}

// 已发扎列表（按班组，工作台用）
export function fetchSewIssued(params) {
  return request('/tenant/sew/issued', { params })
}

// 待发扎列表
export function fetchSewIssuable(params) {
  return request('/tenant/sew/issuable', { params })
}

// 批量发扎
export function sewIssue(data) {
  return request('/tenant/sew/issue', { method: 'POST', body: data })
}
