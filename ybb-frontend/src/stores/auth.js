import { reactive } from 'vue'
import { getProfile, getToken, saveAuth, clearAuth, resetBroadcastCollapsed } from '@/api/http'

const initialProfile = getProfile()

export const authState = reactive({
  token: getToken(),
  profile: initialProfile
})

export function setAuth(data) {
  saveAuth(data)
  resetBroadcastCollapsed()
  authState.token = data.token
  authState.profile = data
}

export function updateProfile(data) {
  const merged = { ...(authState.profile || {}), ...data }
  const token = authState.token || getToken()
  saveAuth({ ...merged, token })
  authState.profile = merged
}

export function logout() {
  clearAuth()
  sessionStorage.removeItem('ybb:tabs:platform')
  sessionStorage.removeItem('ybb:tabs:tenant')
  authState.token = ''
  authState.profile = null
}

export function findFirstMenuPath(menus) {
  if (!Array.isArray(menus)) return ''
  for (const menu of menus) {
    if (menu.menuType === 'MENU' && menu.routePath) {
      return menu.routePath
    }
    const child = findFirstMenuPath(menu.children)
    if (child) return child
  }
  return ''
}

/**
 * 可见计件工价（金额）的角色码白名单。
 * 角色码来自 sys_role.role_code，登录 / 拉取 profile 时由后端下发到 profile.roleCodes。
 * 新增可看金额的岗位，只要在这里补充角色码即可，其它页面无需改动。
 */
export const PRICE_VISIBLE_ROLE_CODES = [
  'TECH',
  'IE',
  'PMC',
  'MANAGER',
  'FINANCE',
  'ADMIN'
]

/**
 * 当前登录用户是否可见计件工价 / 金额。
 * 规则：平台端与租户超管始终可见；其余按角色码白名单；没有任何角色码时按最小权限隐藏，
 * 避免一线员工、设计师等岗位看到工价。
 */
export function canViewPiecePrice(profile) {
  const p = profile || authState.profile
  if (!p) return false
  if (p.userType === 'PLATFORM' || p.admin) return true
  const raw = p.roleCodes || p.roles
  const list = Array.isArray(raw) ? raw : (raw ? [raw] : [])
  if (!list.length) return false
  return list.some(code => PRICE_VISIBLE_ROLE_CODES.includes(String(code).toUpperCase()))
}
