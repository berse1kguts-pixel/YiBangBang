import { request } from './http'

/**
 * 查询本地商品类别列表（金蝶 material_group 同步结果）
 */
export function fetchProductCategories(params) {
  return request('/kingdee/product/category/list', { params })
}

/**
 * 分页查询本地商品档案
 */
export function fetchLocalProductPage(params) {
  return request('/kingdee/product/local/page', { params })
}

/**
 * 查询本地商品详情（基础信息 + 辅助属性 + 图片附件）
 */
export function fetchLocalProductDetail(params) {
  return request('/kingdee/product/local/detail', { params })
}

/**
 * 一键同步金蝶商品档案到本地 MES
 * @param {{mode?: 'FULL'|'INCREMENTAL', tenantId?: string}} data
 */
export function syncKingdeeProducts(data) {
  return request('/kingdee/product/sync', { method: 'POST', body: data })
}

/**
 * 查询商品同步状态
 */
export function fetchProductSyncStatus(params) {
  return request('/kingdee/product/sync-status', { params })
}
