import { request } from './http'

// -------------------- 金蝶生产任务单 --------------------
export function fetchProductionTasks(params) {
  return request('/tenant/production-tasks', { params })
}

export function fetchProductionTaskDetail(id) {
  return request(`/tenant/production-tasks/${id}`)
}

export function fetchProductionTaskKingdeeDetail(id) {
  return request(`/tenant/production-tasks/${id}/kingdee-detail`)
}

export function fetchTaskSaleOrder(id) {
  return request(`/tenant/production-tasks/${id}/sale-order`)
}

export function acceptProductionTask(id) {
  return request(`/tenant/production-tasks/${id}/accept`, { method: 'POST' })
}

export function rejectProductionTask(id, reason) {
  return request(`/tenant/production-tasks/${id}/reject`, { method: 'POST', body: { reason } })
}

export function syncProductionTasks(mode) {
  return request('/tenant/production-tasks/sync', { method: 'POST', body: { mode } })
}

export function fetchProductionTaskSyncStatus() {
  return request('/tenant/production-tasks/sync-status')
}

export function closeProductionTask(id, reason) {
  return request(`/tenant/production-tasks/${id}/close`, { method: 'POST', body: { reason } })
}

// -------------------- 排产单 --------------------
export function fetchSchedules(params) {
  return request('/tenant/schedules', { params })
}

export function fetchScheduleDetail(id) {
  return request(`/tenant/schedules/${id}`)
}

export function fetchScheduleSectionProgress(id) {
  return request(`/tenant/schedules/${id}/section-progress`)
}

export function createSchedule(data) {
  return request('/tenant/schedules', { method: 'POST', body: data })
}

export function updateSchedule(id, data) {
  return request(`/tenant/schedules/${id}`, { method: 'PUT', body: data })
}

export function auditSchedule(id) {
  return request(`/tenant/schedules/${id}/audit`, { method: 'POST' })
}

export function unauditSchedule(id) {
  return request(`/tenant/schedules/${id}/unaudit`, { method: 'POST' })
}

export function startSchedule(id) {
  return request(`/tenant/schedules/${id}/start`, { method: 'POST' })
}

export function pauseSchedule(id) {
  return request(`/tenant/schedules/${id}/pause`, { method: 'POST' })
}

export function resumeSchedule(id) {
  return request(`/tenant/schedules/${id}/resume`, { method: 'POST' })
}

export function finishSchedule(id) {
  return request(`/tenant/schedules/${id}/finish`, { method: 'POST' })
}

export function fetchScheduleRemarks(id) {
  return request(`/tenant/schedules/${id}/remarks`)
}

export function addScheduleRemark(id, content) {
  return request(`/tenant/schedules/${id}/remarks`, { method: 'POST', body: { content } })
}

export function closeSchedule(id, reason) {
  return request(`/tenant/schedules/${id}/close`, { method: 'POST', body: { reason } })
}

export function deleteSchedule(id) {
  return request(`/tenant/schedules/${id}`, { method: 'DELETE' })
}
