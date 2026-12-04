import { clearCachedMessages } from '@/utils/messageCache'

const TOKEN_KEY = 'ybb_pc_token'
const PROFILE_KEY = 'ybb_pc_profile'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || localStorage.getItem('ybb_token') || ''
}

export function getProfile() {
  const raw = localStorage.getItem(PROFILE_KEY) || localStorage.getItem('ybb_profile')
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch (e) {
    return null
  }
}

export function saveAuth(data) {
  localStorage.setItem(TOKEN_KEY, data.token || '')
  localStorage.setItem(PROFILE_KEY, JSON.stringify(data))
  // 清理老旧同名键，彻底杜绝与移动端发生同源覆盖冲突
  localStorage.removeItem('ybb_token')
  localStorage.removeItem('ybb_profile')
}

export const BROADCAST_COLLAPSED_KEY = 'ybb_broadcast_collapsed'

export function resetBroadcastCollapsed() {
  try {
    localStorage.removeItem(BROADCAST_COLLAPSED_KEY)
  } catch (_) {
    /* 隐私模式下忽略 */
  }
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(PROFILE_KEY)
  localStorage.removeItem('ybb_token')
  localStorage.removeItem('ybb_profile')
  resetBroadcastCollapsed()
  clearCachedMessages()
}

function redirectToLogin() {
  clearAuth()
  const isPlatform = window.location.pathname.startsWith('/platform')
  const target = isPlatform ? '/login/platform' : '/login/tenant'
  if (window.location.pathname !== target) {
    window.location.href = target
  }
}

/**
 * 统一请求封装
 * @param {string} path 以 / 开头，自动拼接 /api
 * @param {{method?: string, body?: any, params?: object}} options
 */
export async function request(path, options = {}) {
  const { method = 'GET', body, params } = options
  let url = `/api${path}`
  if (params) {
    const search = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        search.append(key, value)
      }
    })
    const query = search.toString()
    if (query) url += `?${query}`
  }

  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(url, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body)
    })
  } catch (e) {
    throw new Error('网络异常，请检查服务是否启动')
  }

  let payload
  try {
    payload = await response.json()
  } catch (e) {
    throw new Error(`服务异常（${response.status}）`)
  }

  if (response.status === 401 || payload.code === 401) {
    redirectToLogin()
    throw new Error(payload.msg || '登录已失效')
  }
  if (payload.code !== 200) {
    throw new Error(payload.msg || '请求失败')
  }
  return payload.data
}

/**
 * 统一文件上传到对象存储（默认使用 SeaweedFS）
 * @param {File|Blob} file 待上传的文件
 * @param {string} [category='common'] 业务分类（如 logo, avatar, attachment）
 * @param {string} [provider] 存储 Provider（可选，默认使用后端 activeProvider 即 seaweed）
 * @returns {Promise<{fileUrl: string, filePath: string, originalFilename: string, fileSize: number, storageType: string}>}
 */
export async function uploadFile(file, category = 'common', provider) {
  const form = new FormData()
  form.append('file', file)
  const token = getToken()
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`

  let url = `/api/file/upload?category=${encodeURIComponent(category)}`
  if (provider) url += `&provider=${encodeURIComponent(provider)}`

  let response
  try {
    response = await fetch(url, {
      method: 'POST',
      headers,
      body: form
    })
  } catch (e) {
    throw new Error('网络异常，文件上传失败')
  }

  let payload
  try {
    payload = await response.json()
  } catch (e) {
    throw new Error(`服务异常（${response.status}）`)
  }

  if (response.status === 401 || payload.code === 401) {
    redirectToLogin()
    throw new Error(payload.msg || '登录已失效')
  }
  if (payload.code !== 200) {
    throw new Error(payload.msg || '上传失败')
  }
  return payload.data
}
