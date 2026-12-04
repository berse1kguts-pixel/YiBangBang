import { request } from './http'

// 班组计划与分配
export function fetchTeamPlanCalendar(params) {
  return request('/tenant/team-plans/calendar', { params })
}

export function fetchTeamPlanDayAssignments(params) {
  return request('/tenant/team-plans/day-assignments', { params })
}

export function fetchTeamPlanTeamView(params) {
  return request('/tenant/team-plans/team-view', { params })
}

export function deleteTeamPlanRow(params) {
  return request('/tenant/team-plans/team-view', { method: 'DELETE', params })
}

// 跨生产单搜索可分配明细行
export function fetchAssignableItems(params) {
  return request('/tenant/team-plans/assignable-items', { params })
}

export function fetchTeamPlanBatches(params) {
  return request('/tenant/team-plans/batches', { params })
}

export function fetchTeamPlanBatch(id) {
  return request(`/tenant/team-plans/batches/${id}`)
}

export function createTeamPlanBatch(data) {
  return request('/tenant/team-plans/batches', { method: 'POST', body: data })
}

export function deleteTeamPlanBatch(id) {
  return request(`/tenant/team-plans/batches/${id}`, { method: 'DELETE' })
}

export function deleteTeamPlanAssignment(id) {
  return request(`/tenant/team-plans/assignments/${id}`, { method: 'DELETE' })
}
