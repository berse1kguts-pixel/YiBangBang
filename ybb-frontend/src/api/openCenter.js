import { request } from './http'

/**
 * 查询本厂全部开放授权应用列表与可用 Scope
 */
export function fetchOpenApps() {
  return request('/tenant/open-apps')
}

/**
 * 新建授权应用（API / MCP / HANGER）
 */
export function createOpenApp(data) {
  return request('/tenant/open-apps', { method: 'POST', body: data })
}

/**
 * 更新指定应用配置
 */
export function updateOpenApp(id, data) {
  return request(`/tenant/open-apps/${id}`, { method: 'PUT', body: data })
}

/**
 * 重置指定应用永久密钥
 */
export function resetOpenAppSecretById(id) {
  return request(`/tenant/open-apps/${id}/reset-secret`, { method: 'POST' })
}

/**
 * 为指定应用换取测试 Access Token
 */
export function issueOpenAppTestTokenById(id) {
  return request(`/tenant/open-apps/${id}/test-token`, { method: 'POST' })
}

/**
 * 删除指定授权应用
 */
export function deleteOpenApp(id) {
  return request(`/tenant/open-apps/${id}`, { method: 'DELETE' })
}

/**
 * 获取当前工厂开放应用凭证与可用 Scope 列表（兼容）
 */
export function fetchCurrentOpenApp() {
  return request('/tenant/open-apps/current')
}

/**
 * 更新开放应用名称、授权 Scope 或启停状态
 */
export function updateCurrentOpenApp(data) {
  return request('/tenant/open-apps/current', { method: 'PUT', body: data })
}

/**
 * 重置 Client Secret
 */
export function resetOpenAppSecret() {
  return request('/tenant/open-apps/current/reset-secret', { method: 'POST' })
}

/**
 * 在控制台直接测试换取一枚 OAuth 2.0 Access Token
 */
export function issueOpenAppTestToken() {
  return request('/tenant/open-apps/current/test-token', { method: 'POST' })
}

/**
 * 分页查询开放接口与 MCP 审计日志
 */
export function fetchOpenAuditLogs(params) {
  return request('/tenant/open-apps/audit-logs', { params })
}
