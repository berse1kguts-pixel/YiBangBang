export function formatDateTime(value, includeSeconds = true) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    // 若原字符串含有 ISO 'T'，降级替换为标准空格
    return typeof value === 'string' ? value.replace('T', ' ') : value
  }
  const pad = (n) => String(n).padStart(2, '0')
  const base = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
  return includeSeconds ? `${base}:${pad(date.getSeconds())}` : base
}

/**
 * 统一版本号展示：后端/金蝶可能返回 "V1.0"、"v1.0" 或 "1.0"，
 * 统一输出小写 "v" + 去掉前缀的数字版本，避免出现 "vV1.0"。
 * @param {string|number} version
 * @param {string} fallback 空值兜底
 */
export function formatVersion(version, fallback = '') {
  if (version === undefined || version === null || version === '') return fallback
  const raw = String(version).trim()
  if (!raw) return fallback
  const body = raw.replace(/^[vV]\s*/, '')
  return body ? `v${body}` : `v${raw}`
}

export function toMenuTreeData(menus) {
  if (!Array.isArray(menus)) return []
  return menus.map((menu) => ({
    key: String(menu.id),
    title: `${menu.icon || ''} ${menu.menuName}`.trim(),
    children: menu.children && menu.children.length ? toMenuTreeData(menu.children) : undefined
  }))
}

export function flattenMenus(menus) {
  const result = []
  const walk = (nodes) => {
    if (!Array.isArray(nodes)) return
    nodes.forEach((node) => {
      result.push(node)
      walk(node.children)
    })
  }
  walk(menus)
  return result
}

/** 递归移除空的 children，避免表格把叶子节点当成可展开节点 */
export function stripEmptyChildren(nodes) {
  if (!Array.isArray(nodes)) return []
  return nodes.map((node) => {
    const children = stripEmptyChildren(node.children)
    const next = { ...node }
    if (children.length) {
      next.children = children
    } else {
      delete next.children
    }
    return next
  })
}

/**
 * 统一规范化媒体/图片 URL，自适应公网、内网及自定义域名访问环境
 * 若包含 /seaweed/ 或 /uploads/，自动转换为当前同源相对路径
 */
export function normalizeMediaUrl(url) {
  if (!url || typeof url !== 'string') return ''
  if (url.includes('/seaweed/')) {
    return url.substring(url.indexOf('/seaweed/'))
  }
  if (url.includes('/uploads/')) {
    return url.substring(url.indexOf('/uploads/'))
  }
  return url
}
