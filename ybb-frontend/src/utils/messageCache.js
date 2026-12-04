/**
 * 顶部播报栏的站内消息前端缓存。
 * 缓存按「租户 + 账号」隔离，避免同一浏览器切换账号后串消息。
 */

const CACHE_KEY = 'ybb_broadcast_messages'
const SOUND_KEY = 'ybb_broadcast_sound_enabled'
const MAX_CACHE = 8

function ownerKey() {
  try {
    const raw = localStorage.getItem('ybb_pc_profile') || localStorage.getItem('ybb_profile') || '{}'
    const profile = JSON.parse(raw)
    return `${profile.tenantId || ''}_${profile.userId || profile.id || profile.username || 'default'}`
  } catch (_) {
    return 'default'
  }
}

function scopedKey(base) {
  return `${base}_${ownerKey()}`
}

export function readCachedMessages() {
  try {
    const raw = localStorage.getItem(scopedKey(CACHE_KEY))
    const list = raw ? JSON.parse(raw) : []
    return Array.isArray(list) ? list : []
  } catch (_) {
    return []
  }
}

export function writeCachedMessages(list) {
  const items = (Array.isArray(list) ? list : []).slice(0, MAX_CACHE)
  try {
    localStorage.setItem(scopedKey(CACHE_KEY), JSON.stringify(items))
  } catch (_) {
    /* 隐私模式下写入失败时仅保留本次会话的轮播数据 */
  }
}

/** 与当前缓存对比，返回本次真正新收到的通知 */
export function diffNewMessages(list) {
  const knownIds = new Set(readCachedMessages().map((m) => String(m.id)))
  return (Array.isArray(list) ? list : []).filter((m) => !knownIds.has(String(m.id)))
}

export function clearCachedMessages() {
  try {
    localStorage.removeItem(scopedKey(CACHE_KEY))
  } catch (_) {
    /* 忽略 */
  }
}

export function isSoundEnabled() {
  try {
    return localStorage.getItem(scopedKey(SOUND_KEY)) !== '0'
  } catch (_) {
    return true
  }
}

export function setSoundEnabled(enabled) {
  try {
    localStorage.setItem(scopedKey(SOUND_KEY), enabled ? '1' : '0')
  } catch (_) {
    /* 忽略 */
  }
}
