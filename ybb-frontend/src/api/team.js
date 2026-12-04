import { request } from './http'

export function fetchTeams(params) {
  return request('/tenant/production-teams', { params })
}

export function fetchTeamDetail(id) {
  return request(`/tenant/production-teams/${id}`)
}

export function fetchTeamEmployees(params) {
  return request('/tenant/production-teams/employees', { params })
}

export function createTeam(data) {
  return request('/tenant/production-teams', { method: 'POST', body: data })
}

export function updateTeam(id, data) {
  return request(`/tenant/production-teams/${id}`, { method: 'PUT', body: data })
}

export function deleteTeam(id) {
  return request(`/tenant/production-teams/${id}`, { method: 'DELETE' })
}
