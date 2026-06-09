import request from './index'

export function getNotifications() {
  return request({
    url: '/notifications',
    method: 'get'
  })
}

export function getUnreadCount() {
  return request({
    url: '/notifications/unread-count',
    method: 'get'
  })
}

export function markAllRead() {
  return request({
    url: '/notifications/read-all',
    method: 'put'
  })
}
