import { request } from './http'

export function fetchTenantInfo() {
  return request('/tenant/info')
}

export function updateTenantInfo(data) {
  return request('/tenant/info', { method: 'PUT', body: data })
}

export function fetchMyMenus() {
  return request('/tenant/menus/my')
}

export function fetchTenantMenuTree() {
  return request('/tenant/menus/tree')
}

export function fetchUsers(params) {
  return request('/tenant/users', { params })
}

export function createUser(data) {
  return request('/tenant/users', { method: 'POST', body: data })
}

export function updateUser(id, data) {
  return request(`/tenant/users/${id}`, { method: 'PUT', body: data })
}

export function resetUserPassword(id, password) {
  return request(`/tenant/users/${id}/password`, { method: 'PUT', body: { password } })
}

export function updateUserStatus(id, status) {
  return request(`/tenant/users/${id}/status`, { method: 'PUT', body: { status } })
}

export function deleteUser(id) {
  return request(`/tenant/users/${id}`, { method: 'DELETE' })
}

export function fetchRoles(params) {
  return request('/tenant/roles', { params })
}

export function fetchAllRoles() {
  return request('/tenant/roles/all')
}

export function createRole(data) {
  return request('/tenant/roles', { method: 'POST', body: data })
}

export function updateRole(id, data) {
  return request(`/tenant/roles/${id}`, { method: 'PUT', body: data })
}

export function deleteRole(id) {
  return request(`/tenant/roles/${id}`, { method: 'DELETE' })
}

export function fetchRoleMenuIds(id) {
  return request(`/tenant/roles/${id}/menu-ids`)
}

export function assignRoleMenus(id, menuIds) {
  return request(`/tenant/roles/${id}/menus`, { method: 'PUT', body: { menuIds } })
}

export function fetchDeptTree() {
  return request('/tenant/depts/tree')
}

export function createDept(data) {
  return request('/tenant/depts', { method: 'POST', body: data })
}

export function updateDept(id, data) {
  return request(`/tenant/depts/${id}`, { method: 'PUT', body: data })
}

export function deleteDept(id) {
  return request(`/tenant/depts/${id}`, { method: 'DELETE' })
}
