// ybb-app/src/config/index.js

const getBaseUrl = () => {
  // 1. 浏览器 / H5 环境自适应当前域名与端口，走同源反向代理 /api
  if (typeof window !== 'undefined' && window.location && window.location.origin) {
    return `${window.location.origin}/api`
  }
  // 2. 原生 App / 小程序真机环境默认回退地址
  return 'http://192.168.114.100:18090/api'
}

export const config = {
  // 后端 API 网关基地址
  baseUrl: getBaseUrl(),
  // 超时时间 (毫秒)
  timeout: 10000,
  // 默认应用标识与真实企业租户编号 (江西牛马制衣厂)
  appTitle: '衣帮帮MES · 工位智能终端',
  defaultTenantId: '1001',
  defaultTenantName: '浙江衣帮帮一号智造工厂'
}
