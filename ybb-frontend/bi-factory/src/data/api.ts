/**
 * BI 应用访问 MES 后端（与宿主页同源，token 在 localStorage）。
 */
const TOKEN_KEYS = ['ybb_pc_token', 'ybb_token']

function getToken(): string {
  for (const key of TOKEN_KEYS) {
    try {
      const t = localStorage.getItem(key)
      if (t) return t
    } catch {
      /* ignore */
    }
  }
  return ''
}

export interface ApiEnvelope<T = unknown> {
  code: number
  msg?: string
  data: T
}

export async function fetchApi<T = unknown>(path: string, params?: Record<string, string | number | undefined>): Promise<T> {
  let url = path.startsWith('/api') ? path : `/api${path}`
  if (params) {
    const search = new URLSearchParams()
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') search.append(k, String(v))
    })
    const qs = search.toString()
    if (qs) url += `?${qs}`
  }
  const token = getToken()
  const res = await fetch(url, {
    headers: token ? { Authorization: `Bearer ${token}` } : undefined
  })
  if (res.status === 401) {
    throw new Error('登录已失效')
  }
  const body = (await res.json()) as ApiEnvelope<T>
  if (body.code !== 200) {
    throw new Error(body.msg || '接口请求失败')
  }
  return body.data
}
