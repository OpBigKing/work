import request from './index'

export function uploadImage(formData) {
  return request({
    url: '/upload/image',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: formData
  })
}
