import request from './index'

export function getConversationList() {
  return request({
    url: '/message/list',
    method: 'get'
  })
}

export function getChatMessages(friendId) {
  return request({
    url: `/message/chat/${friendId}`,
    method: 'get'
  })
}

export function sendMessage(friendId, data) {
  return request({
    url: `/message/send/${friendId}`,
    method: 'post',
    data: typeof data === 'string' ? { content: data } : data
  })
}

export function getTotalUnread() {
  return request({
    url: '/message/unread-total',
    method: 'get'
  })
}
