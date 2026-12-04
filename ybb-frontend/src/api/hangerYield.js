import { request, getToken } from './http'

/**
 * 吊挂产量明细分页查询
 */
export function fetchHangerYieldPage(params) {
  return request('/tenant/equipment/hanger/yield/page', { params })
}

/**
 * 吊挂生产大盘指标汇总
 */
export function fetchHangerSummary(params) {
  return request('/tenant/equipment/hanger/yield/summary', { params })
}

/**
 * 吊挂人员产量排行榜 (DAY / WEEK / MONTH)
 */
export function fetchHangerRankings(params) {
  return request('/tenant/equipment/hanger/yield/rankings', { params })
}

/**
 * 导出吊挂产量流水报表为 CSV
 */
export async function exportHangerYieldCsv(params = {}) {
  const qs = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      qs.append(k, v)
    }
  })
  const queryStr = qs.toString() ? `?${qs.toString()}` : ''
  const resp = await fetch(`/api/tenant/equipment/hanger/yield/export${queryStr}`, {
    method: 'GET',
    headers: {
      Authorization: `Bearer ${getToken()}`
    }
  })
  if (!resp.ok) {
    throw new Error(`导出失败 (HTTP ${resp.status})`)
  }
  const blob = await resp.blob()
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `吊挂产量报表_${new Date().toISOString().slice(0, 10)}.csv`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}
