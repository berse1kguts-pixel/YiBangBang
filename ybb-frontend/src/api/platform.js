import { request } from './http'

export function fetchTenants(params) {
  return request('/admin/tenants', { params })
}

export function createTenant(data) {
  return request('/admin/tenants', { method: 'POST', body: data })
}

export function updateTenant(id, data) {
  return request(`/admin/tenants/${id}`, { method: 'PUT', body: data })
}

export function updateTenantStatus(id, status) {
  return request(`/admin/tenants/${id}/status`, { method: 'PUT', body: { status } })
}

export function deleteTenant(id) {
  return request(`/admin/tenants/${id}`, { method: 'DELETE' })
}

export function fetchTenantMenuIds(id) {
  return request(`/admin/tenants/${id}/menu-ids`)
}

export function assignTenantMenus(id, menuIds) {
  return request(`/admin/tenants/${id}/menus`, { method: 'PUT', body: { menuIds } })
}

export function fetchMenuTree() {
  return request('/admin/menus/tree')
}

export function createMenu(data) {
  return request('/admin/menus', { method: 'POST', body: data })
}

export function updateMenu(id, data) {
  return request(`/admin/menus/${id}`, { method: 'PUT', body: data })
}

export function deleteMenu(id) {
  return request(`/admin/menus/${id}`, { method: 'DELETE' })
}

export function fetchTenantKingdeeConfig(id) {
  return request(`/admin/tenants/${id}/kingdee-config`)
}

export function saveTenantKingdeeConfig(id, data) {
  return request(`/admin/tenants/${id}/kingdee-config`, { method: 'PUT', body: data })
}

export function testTenantKingdeeConfig(id, data) {
  return request(`/admin/tenants/${id}/kingdee-config/test`, { method: 'POST', body: data })
}

export function syncTenantKingdeeAuth(id) {
  return request(`/admin/tenants/${id}/kingdee-config/sync-auth`, { method: 'POST', body: {} })
}

// ==================== 租户 WebCAD 图纸预览授权配置 ====================

export function fetchTenantCadConfig(id) {
  return request(`/admin/tenants/${id}/cad-config`)
}

export function saveTenantCadConfig(id, data) {
  return request(`/admin/tenants/${id}/cad-config`, { method: 'PUT', body: data })
}

export function testTenantCadConfig(id, data) {
  return request(`/admin/tenants/${id}/cad-config/test`, { method: 'POST', body: data })
}

export function resetTenantAdminPassword(id, password) {
  return request(`/admin/tenants/${id}/admin-password`, { method: 'PUT', body: { password } })
}

export function fetchSlogans(params) {
  return request('/admin/slogans', { params })
}

export function createSlogan(data) {
  return request('/admin/slogans', { method: 'POST', body: data })
}

export function updateSlogan(id, data) {
  return request(`/admin/slogans/${id}`, { method: 'PUT', body: data })
}

export function deleteSlogan(id) {
  return request(`/admin/slogans/${id}`, { method: 'DELETE' })
}

export function fetchPlatformUsers(params) {
  return request('/admin/users', { params })
}

export function createPlatformUser(data) {
  return request('/admin/users', { method: 'POST', body: data })
}

export function updatePlatformUser(id, data) {
  return request(`/admin/users/${id}`, { method: 'PUT', body: data })
}

export function resetPlatformUserPassword(id, password) {
  return request(`/admin/users/${id}/password`, { method: 'PUT', body: { password } })
}

export function updatePlatformUserStatus(id, status) {
  return request(`/admin/users/${id}/status`, { method: 'PUT', body: { status } })
}

export function deletePlatformUser(id) {
  return request(`/admin/users/${id}`, { method: 'DELETE' })
}
