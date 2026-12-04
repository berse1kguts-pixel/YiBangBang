import { request } from './http'

export function platformLogin(data) {
  return request('/auth/platform/login', { method: 'POST', body: data })
}

export function tenantLogin(data) {
  return request('/auth/tenant/login', { method: 'POST', body: data })
}

export function getPlatformProfile() {
  return request('/admin/profile')
}

export function getTenantProfile() {
  return request('/tenant/profile')
}

export function updateTenantAvatar(avatar) {
  return request('/tenant/profile/avatar', { method: 'PUT', body: { avatar } })
}
