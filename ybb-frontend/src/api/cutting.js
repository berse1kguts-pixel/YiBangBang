import { request } from './http'

// -------------------- 裁剪计划与配料 --------------------
export function fetchCutPlans(params) {
  return request('/tenant/cut-plans', { params })
}

// 未完成裁剪单（工作台裁剪任务用）
export function fetchCutPlansUnfinished(params) {
  return request('/tenant/cut-plans/unfinished', { params })
}

export function fetchCutPlanScheduleOptions(params) {
  return request('/tenant/cut-plans/schedule-options', { params })
}

export function fetchCutPlanDetail(id) {
  return request(`/tenant/cut-plans/${id}`)
}

export function createCutPlan(data) {
  return request('/tenant/cut-plans', { method: 'POST', body: data })
}

export function updateCutPlan(id, data) {
  return request(`/tenant/cut-plans/${id}`, { method: 'PUT', body: data })
}

export function confirmCutPlan(id) {
  return request(`/tenant/cut-plans/${id}/confirm`, { method: 'POST' })
}

export function closeCutPlan(id, reason) {
  return request(`/tenant/cut-plans/${id}/close`, { method: 'POST', body: { reason } })
}

export function deleteCutPlan(id) {
  return request(`/tenant/cut-plans/${id}`, { method: 'DELETE' })
}

export function previewCutPlanBom(data) {
  return request('/tenant/cut-plans/bom-preview', { method: 'POST', body: data })
}

// -------------------- 人员报工与裁剪报工 --------------------
export function fetchCutReports(params) {
  return request('/tenant/cut-reports', { params })
}

export function fetchCutReportSummary(params) {
  return request('/tenant/cut-reports/summary', { params })
}

export function fetchCutReportDetail(id) {
  return request(`/tenant/cut-reports/${id}`)
}

export function fetchCutBedTicket(params) {
  return request('/tenant/cut-reports/bed-ticket', { params })
}

export function submitCutReport(data) {
  return request('/tenant/cut-reports', { method: 'POST', body: data })
}
