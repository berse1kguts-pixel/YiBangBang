// ybb-app/src/utils/request.js
import { config } from '../config/index.js'
import { appStorage } from './storage.js'

export function request(options = {}) {
  return new Promise((resolve, reject) => {
    const token = appStorage.get('token')
    const tenantId = appStorage.get('tenant_id', config.defaultTenantId)

    const headers = {
      'Content-Type': 'application/json;charset=UTF-8',
      'tenant-id': String(tenantId),
      ...options.header
    }
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    }

    const url = options.url.startsWith('http') 
      ? options.url 
      : `${config.baseUrl}${options.url.startsWith('/') ? options.url : '/' + options.url}`

    uni.request({
      url,
      method: options.method || 'GET',
      data: options.data,
      header: headers,
      timeout: options.timeout || config.timeout,
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          const resData = res.data
          // 适配 SpringBoot 统一返回 R 格式: code 200 或 0
          if (resData.code === 200 || resData.code === 0 || resData.success) {
            resolve(resData.data !== undefined ? resData.data : resData)
          } else {
            const errorMsg = resData.msg || resData.message || '操作失败'
            uni.showToast({ title: errorMsg, icon: 'none', duration: 2500 })
            reject(new Error(errorMsg))
          }
        } else if (res.statusCode === 401) {
          uni.showToast({ title: '登录已过期，请重新登录', icon: 'none' })
          appStorage.remove('token')
          setTimeout(() => {
            uni.reLaunch({ url: '/pages/login/index' })
          }, 1000)
          reject(new Error('未授权'))
        } else {
          uni.showToast({ title: `服务响应异常 (${res.statusCode})`, icon: 'none' })
          reject(new Error(`HTTP ${res.statusCode}`))
        }
      },
      fail: (err) => {
        uni.showToast({ title: '网络连接失败，请检查工位网络', icon: 'none' })
        reject(err)
      }
    })
  })
}

export default {
  get: (url, data, header) => request({ url, method: 'GET', data, header }),
  post: (url, data, header) => request({ url, method: 'POST', data, header }),
  put: (url, data, header) => request({ url, method: 'PUT', data, header }),
  delete: (url, data, header) => request({ url, method: 'DELETE', data, header })
}
