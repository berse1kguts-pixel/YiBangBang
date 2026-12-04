import { request } from './http'

/**
 * 分页查询同步任务
 */
export function fetchSyncTasks(params) {
  return request('/tenant/sync-tasks', { params })
}

/**
 * 修改同步任务配置
 */
export function updateSyncTask(id, data) {
  return request(`/tenant/sync-tasks/${id}`, { method: 'PUT', body: data })
}

/**
 * 立即执行同步任务（异步，mode: FULL / INCREMENTAL）
 */
export function runSyncTask(id, mode) {
  return request(`/tenant/sync-tasks/${id}/run`, { method: 'POST', body: { mode } })
}

/**
 * 分页查询执行记录
 */
export function fetchSyncLogs(params) {
  return request('/tenant/sync-tasks/logs', { params })
}
