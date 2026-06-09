import request from './index'

export function aiReply(postId) {
  return request({
    url: `/ai/reply/${postId}`,
    method: 'post'
  })
}
