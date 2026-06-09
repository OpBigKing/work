import request from './index'

// 获取帖子列表
export function getPostList(params) {
  return request({
    url: '/posts',
    method: 'get',
    params  // { page, size, category, keyword, sort }
  })
}

// 获取帖子详情
export function getPostDetail(id) {
  return request({
    url: `/posts/${id}`,
    method: 'get'
  })
}

// 发布帖子
export function createPost(data) {
  return request({
    url: '/posts',
    method: 'post',
    data  // { title, content, category, tags }
  })
}

// 更新帖子
export function updatePost(id, data) {
  return request({
    url: `/posts/${id}`,
    method: 'put',
    data
  })
}

// 删除帖子
export function deletePost(id) {
  return request({
    url: `/posts/${id}`,
    method: 'delete'
  })
}

// 点赞/取消点赞帖子
export function likePost(id) {
  return request({
    url: `/posts/${id}/like`,
    method: 'post'
  })
}

// 搜索帖子
export function searchPosts(keyword) {
  return request({
    url: '/posts/search',
    method: 'get',
    params: { keyword }
  })
}

// 获取热门帖子
export function getHotPosts(limit = 5) {
  return request({
    url: '/posts/hot',
    method: 'get',
    params: { limit }
  })
}

// 获取帖子分类列表
export function getCategories() {
  return request({
    url: '/categories',
    method: 'get'
  })
}

// 获取用户帖子列表
export function getUserPosts(userId, params) {
  return request({
    url: `/user/${userId}/posts`,
    method: 'get',
    params
  })
}