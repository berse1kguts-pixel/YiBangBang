import { request } from './http'

/**
 * 获取当前租户 AI 视觉质检模型配置
 */
export function fetchQcAiConfig() {
  return request('/tenant/qc/ai-config/current')
}

/**
 * 更新当前租户 AI 视觉质检模型配置
 */
export function updateQcAiConfig(data) {
  return request('/tenant/qc/ai-config/current', { method: 'PUT', body: data })
}

/**
 * 测试当前模型连通性与识别能力
 */
export function testQcAiConnection(data) {
  return request('/tenant/qc/ai-config/test', { method: 'POST', body: data })
}
