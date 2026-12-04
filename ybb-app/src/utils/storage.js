/**
 * 移动端专用存储工具类
 * 增加前缀 'ybb_app_'，彻底避免与 PC 管理端同源部署或同域名下的 LocalStorage 发生键名覆盖冲突
 */
const PREFIX = 'ybb_app_'

export const appStorage = {
  get(key, defaultValue = '') {
    try {
      const val = uni.getStorageSync(PREFIX + key)
      if (val !== undefined && val !== null && val !== '') {
        return val
      }
      // 向下兼容无前缀的历史旧值
      const legacyVal = uni.getStorageSync('ybb_' + key)
      return (legacyVal !== undefined && legacyVal !== null && legacyVal !== '') ? legacyVal : defaultValue
    } catch (e) {
      return defaultValue
    }
  },

  set(key, value) {
    try {
      uni.setStorageSync(PREFIX + key, value)
    } catch (e) {
      console.error('appStorage.set error:', e)
    }
  },

  remove(key) {
    try {
      uni.removeStorageSync(PREFIX + key)
      uni.removeStorageSync('ybb_' + key)
    } catch (e) {
      console.error('appStorage.remove error:', e)
    }
  },

  clear() {
    const keys = [
      'token', 'user_id', 'username', 'real_name', 'user_profile', 'tenant_id', 'tenant_name',
      'role_codes', 'is_admin', 'mobile_view', 'active_role', 'saved_accounts'
    ]
    keys.forEach(k => {
      this.remove(k)
    })
  }
}

export default appStorage
