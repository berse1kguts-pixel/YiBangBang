import { request } from './http'

// -------------------- 委外单 --------------------
export function fetchOutsourceOrders(params) {
  return request('/tenant/outsource/orders', { params })
}

export function fetchOutsourceOrderDetail(id) {
  return request(`/tenant/outsource/orders/${id}`)
}

export function createOutsourceOrder(data) {
  return request('/tenant/outsource/orders', { method: 'POST', body: data })
}

export function updateOutsourceOrder(id, data) {
  return request(`/tenant/outsource/orders/${id}`, { method: 'PUT', body: data })
}

export function deleteOutsourceOrder(id) {
  return request(`/tenant/outsource/orders/${id}`, { method: 'DELETE' })
}

export function sendOutsourceOrder(id) {
  return request(`/tenant/outsource/orders/${id}/send`, { method: 'POST' })
}

export function cancelOutsourceOrder(id) {
  return request(`/tenant/outsource/orders/${id}/cancel`, { method: 'POST' })
}

export function resendOutsourceOrder(id) {
  return request(`/tenant/outsource/orders/${id}/resend`, { method: 'POST' })
}

export function closeOutsourceOrder(id) {
  return request(`/tenant/outsource/orders/${id}/close`, { method: 'POST' })
}

export function fetchOutsourceBundles(params) {
  return request('/tenant/outsource/bundles', { params })
}

// -------------------- 委外回收 --------------------
export function createOutsourceReturn(data) {
  return request('/tenant/outsource/returns', { method: 'POST', body: data })
}

export function fetchOutsourceReturns(params) {
  return request('/tenant/outsource/returns', { params })
}

export function fetchOutsourceReturnDetail(id) {
  return request(`/tenant/outsource/returns/${id}`)
}

export function deleteOutsourceReturn(id) {
  return request(`/tenant/outsource/returns/${id}`, { method: 'DELETE' })
}

// -------------------- 看板 --------------------
export function fetchOutsourceBoard() {
  return request('/tenant/outsource/board')
}
