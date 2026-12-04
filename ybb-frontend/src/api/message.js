import { request } from './http'

// 获取个人业务消息列表
export function fetchUserMessages(params) {
  return request('/tenant/messages', { params })
}

// 获取未读消息数
export function fetchUnreadCount() {
  return request('/tenant/messages/unread-count')
}

// 标记消息为已读
export function markMessagesAsRead(ids) {
  return request('/tenant/messages/read', {
    method: 'POST',
    body: ids
  })
}

// 全部标记为已读
export function markAllMessagesAsRead() {
  return request('/tenant/messages/read-all', {
    method: 'POST'
  })
}
