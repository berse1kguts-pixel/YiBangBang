import { request, uploadFile, getToken } from './http'

// ==================== 产品开发 / 项目立项 ====================

export function fetchDevProjects(params) {
  return request('/tenant/dev/project/page', { params })
}

export function fetchDevWaves() {
  return request('/tenant/dev/project/waves')
}

export function fetchDevProject(id) {
  return request(`/tenant/dev/project/${id}`)
}

export function createDevProject(data) {
  return request('/tenant/dev/project', { method: 'POST', body: data })
}

export function updateDevProject(id, data) {
  return request(`/tenant/dev/project/${id}`, { method: 'PUT', body: data })
}

export function deleteDevProject(id) {
  return request(`/tenant/dev/project/${id}`, { method: 'DELETE' })
}

// ==================== 制版设计与 WebCAD 图纸 ====================

export function fetchDevLayout(projectId) {
  return request(`/tenant/dev/layout/${projectId}`)
}

/** 版师工作台 / 审版抽屉一次性取详情（含放码尺寸、图纸相册、审版记录、核价） */
export function fetchDevLayoutDetail(projectId) {
  return request(`/tenant/dev/layout/detail/${projectId}`)
}

export function saveDevLayout(data) {
  return request('/tenant/dev/layout/save', { method: 'POST', body: data })
}

export function submitDevReview(projectId) {
  return request('/tenant/dev/layout/submit-review', { method: 'POST', params: { projectId } })
}

/** 上传 CAD 图纸（.dwg/.dxf）并转码 OCF 矢量预览 */
export async function uploadDevCad(file, projectId) {
  const form = new FormData()
  form.append('file', file)
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(`/api/tenant/dev/layout/upload-cad?projectId=${projectId}`, {
      method: 'POST',
      headers,
      body: form
    })
  } catch (e) {
    throw new Error('网络异常，CAD 图纸上传失败')
  }
  let payload
  try {
    payload = await response.json()
  } catch (e) {
    throw new Error(`服务异常（${response.status}）`)
  }
  if (payload.code !== 200) {
    throw new Error(payload.msg || 'CAD 图纸上传失败')
  }
  return payload.data
}

export function fetchCraftImages(projectId) {
  return request(`/tenant/dev/layout/craft-images/${projectId}`)
}

export function saveCraftImage(data) {
  return request('/tenant/dev/layout/craft-image', { method: 'POST', body: data })
}

export function deleteCraftImage(imageId) {
  return request(`/tenant/dev/layout/craft-image/${imageId}`, { method: 'DELETE' })
}

// ==================== 设计评审 / 审版 ====================

export function fetchPendingReviews(params) {
  return request('/tenant/dev/review/pending-page', { params })
}

export function fetchReviewDetail(projectId) {
  return request(`/tenant/dev/review/detail/${projectId}`)
}

export function submitReviewResult(data) {
  return request('/tenant/dev/review/submit', { method: 'POST', body: data })
}

export function fetchReviewRecords(projectId) {
  return request(`/tenant/dev/review/records/${projectId}`)
}

// ==================== 成本核价 ====================

export function fetchPricing(projectId) {
  return request(`/tenant/dev/pricing/${projectId}`)
}

export function savePricing(data) {
  return request('/tenant/dev/pricing/save', { method: 'POST', body: data })
}

// ==================== 通用图片上传（款式图 / 工艺图纸） ====================

export function uploadImage(file, category = 'product') {
  return uploadFile(file, category)
}
