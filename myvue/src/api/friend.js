import request from './index'

export function applyFriend(friendId) {
  return request({
    url: `/friend/apply/${friendId}`,
    method: 'post'
  })
}

export function handleFriend(fromUserId, action) {
  return request({
    url: '/friend/handle',
    method: 'post',
    data: { fromUserId, action }
  })
}

export function getFriends() {
  return request({
    url: '/friend/list',
    method: 'get'
  })
}

export function getFriendStatus(friendId) {
  return request({
    url: `/friend/status/${friendId}`,
    method: 'get'
  })
}
