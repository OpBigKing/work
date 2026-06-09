import request from './index'

// 获取帖子评论列表
export function getCommentList(postId, params) {
  return request({
    url: `/posts/${postId}/comments`,
    method: 'get',
    params  // { page, size }
  })
}

// 发表评论
export function createComment(postId, data) {
  return request({
    url: `/posts/${postId}/comments`,
    method: 'post',
    data  // { content, parentId }  parentId 可选，用于回复评论
  })
}

// 删除评论
export function deleteComment(commentId) {
  return request({
    url: `/comments/${commentId}`,
    method: 'delete'
  })
}

// 点赞评论
export function likeComment(commentId) {
  return request({
    url: `/comments/${commentId}/like`,
    method: 'post'
  })
}

// 获取用户评论列表
export function getUserComments(userId, params) {
  return request({
    url: `/user/${userId}/comments`,
    method: 'get',
    params
  })
}