import { request } from './http'

export function fetchWorkerWageReport(params) {
  return request('/tenant/reports/worker-wage', { params })
}

export function fetchYieldTrendReport(params) {
  return request('/tenant/reports/yield-trend', { params })
}

export function fetchScheduleCompletionReport(params) {
  return request('/tenant/reports/schedule-completion', { params })
}

export function fetchKingdeeOverview(params) {
  return request('/tenant/reports/kingdee/overview', { params })
}

export function fetchKingdeeSales(params) {
  return request('/tenant/reports/kingdee/sales', { params })
}

export function fetchKingdeeProduction(params) {
  return request('/tenant/reports/kingdee/production', { params })
}

export function fetchKingdeeInventory(params) {
  return request('/tenant/reports/kingdee/inventory', { params })
}

export function fetchKingdeeAr(params) {
  return request('/tenant/reports/kingdee/ar', { params })
}
