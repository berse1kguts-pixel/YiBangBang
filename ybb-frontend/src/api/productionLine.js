import { request } from './http'

export function fetchProductionLines(params) {
  return request('/tenant/production-lines', { params })
}

export function fetchProductionLineOptions() {
  return request('/tenant/production-lines/options')
}

export function createProductionLine(data) {
  return request('/tenant/production-lines', { method: 'POST', body: data })
}

export function updateProductionLine(id, data) {
  return request(`/tenant/production-lines/${id}`, { method: 'PUT', body: data })
}

export function deleteProductionLine(id) {
  return request(`/tenant/production-lines/${id}`, { method: 'DELETE' })
}
