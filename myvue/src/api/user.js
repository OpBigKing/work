import request from './index'

// 用户登录
export function login(data) {
  return request({
    url: '/auth/login',
    method: 'post',
    data  // { username, password }
  })
}

// 用户注册
export function register(data) {
  return request({
    url: '/auth/register',
    method: 'post',
    data  // { username, password, email, studentId }
  })
}

// 获取当前用户信息
export function getUserInfo() {
  return request({
    url: '/user/info',
    method: 'get'
  })
}

// 更新用户信息
export function updateUserInfo(data) {
  return request({
    url: '/user/info',
    method: 'put',
    data
  })
}

// 获取用户发布的帖子
export function getUserPosts(userId, params) {
  return request({
    url: `/user/${userId}/posts`,
    method: 'get',
    params
  })
}

// 上传头像
export function uploadAvatar(formData) {
  return request({
    url: '/upload/avatar',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: formData
  })
}

// 修改密码
export function updatePassword(data) {
  return request({
    url: '/user/password',
    method: 'put',
    data
  })
}