import { request } from './http'

export function fetchFactories(params) {
  return request('/tenant/factories', { params })
}

export function fetchFactoryOptions() {
  return request('/tenant/factories/options')
}

export function createFactory(data) {
  return request('/tenant/factories', { method: 'POST', body: data })
}

export function updateFactory(id, data) {
  return request(`/tenant/factories/${id}`, { method: 'PUT', body: data })
}

export function toggleFactoryStatus(id, status) {
  return request(`/tenant/factories/${id}/status`, { method: 'PUT', params: { status } })
}

export function deleteFactory(id) {
  return request(`/tenant/factories/${id}`, { method: 'DELETE' })
}
