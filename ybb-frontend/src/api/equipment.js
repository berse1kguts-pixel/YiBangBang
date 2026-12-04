import { request } from './http'

export function fetchEquipments(params) {
  return request('/tenant/equipments', { params })
}

export function fetchEquipmentOptions() {
  return request('/tenant/equipments/options')
}

export function createEquipment(data) {
  return request('/tenant/equipments', { method: 'POST', body: data })
}

export function updateEquipment(id, data) {
  return request(`/tenant/equipments/${id}`, { method: 'PUT', body: data })
}

export function deleteEquipment(id) {
  return request(`/tenant/equipments/${id}`, { method: 'DELETE' })
}

export function fetchInspections(params) {
  return request('/tenant/equipment-inspections', { params })
}

export function createInspection(data) {
  return request('/tenant/equipment-inspections', { method: 'POST', body: data })
}

export function handleInspection(id, data) {
  return request(`/tenant/equipment-inspections/${id}/handle`, { method: 'PUT', body: data })
}

export function deleteInspection(id) {
  return request(`/tenant/equipment-inspections/${id}`, { method: 'DELETE' })
}
