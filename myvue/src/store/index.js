import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as userApi from '@/api/user'
import * as postApi from '@/api/post'

export const useForumStore = defineStore('forum', () => {
  // ============ 安全读取 localStorage ============
  function getStoredUserInfo() {
    try {
      const stored = localStorage.getItem('userInfo')
      if (stored && stored !== 'undefined' && stored !== 'null') {
        return JSON.parse(stored)
      }
    } catch (e) {
      localStorage.removeItem('userInfo')
    }
    return null
  }

  function getStoredToken() {
    const stored = localStorage.getItem('token')
    if (stored && stored !== 'undefined' && stored !== 'null') {
      return stored
    }
    return ''
  }

  // ============ 用户状态 ============
  const currentUser = ref(getStoredUserInfo())
  const token = ref(getStoredToken())

  // 登录状态 - 只要 token 和用户信息都存在就算登录
  const isLoggedIn = computed(() => {
  const hasToken = token.value && token.value.length > 0
  const hasUser = currentUser.value && currentUser.value !== null
  return hasToken || hasUser  // token 或用户信息有一个就行
})

  // ============ 帖子状态 ============
  const posts = ref([])
  const currentPost = ref(null)
  const activeCategory = ref('全部')
  const loading = ref(false)
  const pagination = ref({
    page: 1,
    size: 10,
    total: 0
  })

  const categories = ref([
    '全部', '通知公告', '经验分享', '组队招募', '二手交易', '校园生活', '技术交流', '吐槽灌水'
  ])

  // ============ 登录 ============
  async function login(username, password) {
  try {
    const res = await userApi.login({ username, password })
    console.log('🔍 后端返回的原始数据:', res)
    console.log('🔍 数据类型:', typeof res)
    console.log('🔍 是否是对象:', typeof res === 'object')
    if (res && typeof res === 'object') {
      console.log('🔍 对象的 keys:', Object.keys(res))
    }

    // ========== 根据后端实际返回格式处理 ==========
    let userToken = ''
    let userInfo = null
    
    if (typeof res === 'string') {
      // 情况1：后端直接返回 token 字符串
      // 解析 JWT payload 获取用户 ID
      let payload = {}
      try {
        const parts = res.split('.')
        if (parts.length === 3) {
          payload = JSON.parse(atob(parts[1]))
        }
      } catch (e) {}
      
      userToken = res
      userInfo = {
        id: payload.sub || payload.userId || 0,
        username: username,
        name: username,
        avatar: ''
      }
    } else if (res && typeof res === 'object') {
      // 情况2：后端返回对象
      let data = res
      if (res.data) data = res.data
      
      userToken = data.token || data.accessToken || data.access_token || ''
      userInfo = data.user || data.userInfo || data.user_info || data.account || null
      
      // 如果 userInfo 是对象，提取 id
      if (userInfo && typeof userInfo === 'object') {
        userInfo = {
          id: userInfo.id || userInfo.userId || userInfo.user_id || 0,
          username: userInfo.username || username,
          name: userInfo.name || userInfo.username || username,
          avatar: userInfo.avatar || ''
        }
      } else if (!userInfo) {
        userInfo = {
          id: data.userId || data.id || 0,
          username: data.username || username,
          name: data.name || data.username || username,
          avatar: data.avatar || ''
        }
      }
    }

    console.log('📝 提取结果:', { userToken, userInfo })

    // ========== 保存到 store 和 localStorage ==========
    token.value = userToken
    currentUser.value = userInfo

    localStorage.setItem('token', userToken)
    localStorage.setItem('userInfo', JSON.stringify(userInfo))

    console.log('📦 存储后 isLoggedIn:', isLoggedIn.value)
    console.log('📦 token.value:', token.value)
    console.log('📦 currentUser.value:', currentUser.value)

    return true
  } catch (error) {
    console.error('❌ 登录失败:', error)
    return false
  }
}

  // ============ 注册 ============
  async function register(userData) {
    try {
      await userApi.register(userData)
      return true
    } catch (error) {
      return false
    }
  }

  // ============ 退出登录 ============
  function logout() {
    token.value = ''
    currentUser.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    posts.value = []
    currentPost.value = null
  }

  // ============ 获取用户信息 ============
  async function fetchUserInfo() {
    try {
      const res = await userApi.getUserInfo()
      const userInfo = res.data || res
      currentUser.value = userInfo
      localStorage.setItem('userInfo', JSON.stringify(userInfo))
    } catch (error) {
      logout()
    }
  }

  // ============ 帖子相关 ============
  async function fetchPosts(params = {}) {
  loading.value = true
  try {
    const queryParams = {
      page: pagination.value.page,
      size: pagination.value.size,
      ...params
    }
    if (activeCategory.value !== '全部') {
      queryParams.category = activeCategory.value
    }

    const res = await postApi.getPostList(queryParams)
    const data = res.data || res
    
    // ✅ 关键：直接替换，不是追加
    posts.value = data.records || data.content || data || []
    pagination.value.total = data.total || data.totalElements || 0
    
    console.log('📋 帖子列表已加载:', posts.value.length, '条')
  } catch (error) {
    console.error('获取帖子列表失败:', error)
    posts.value = []
  } finally {
    loading.value = false
  }
}

  async function fetchPostDetail(id) {
    try {
      const res = await postApi.getPostDetail(id)
      currentPost.value = res.data || res
      return currentPost.value
    } catch (error) {
      currentPost.value = null
      return null
    }
  }

  // ========== 发布帖子 ==========
async function createPost(data) {
  try {
    const res = await postApi.createPost(data)
    console.log('🔍 createPost 原始返回:', res)
    
    // 解析帖子对象
    let post = res
    if (res && res.data) post = res.data
    
    console.log('✅ 解析后的帖子:', post)
    
    // 添加到列表
    if (post && post.id) {
      posts.value.unshift(post)
    }
    
    return post
  } catch (error) {
    console.error('发布失败:', error)
    return null
  }
}

  async function toggleLike(postId) {
    try {
      const res = await postApi.likePost(postId)
      let newLikeCount = 0
      if (res && res.data !== undefined && res.data !== null) {
        newLikeCount = res.data
      } else if (res && typeof res === 'number') {
        newLikeCount = res
      } else if (res && res.data === null) {
        const postRes = await postApi.getPostDetail(postId)
        newLikeCount = postRes?.likeCount || postRes?.likes || 0
      }
      if (currentPost.value && currentPost.value.id === postId) {
        currentPost.value.likes = newLikeCount
      }
      return { isLiked: true, likes: newLikeCount }
    } catch (error) {
      console.error('点赞失败:', error)
      return null
    }
  }

  async function fetchHotPosts(limit = 5) {
    try {
      const res = await postApi.getHotPosts(limit)
      return res.data || res || []
    } catch (error) {
      return []
    }
  }

  function setActiveCategory(category) {
    activeCategory.value = category
    pagination.value.page = 1
    fetchPosts()
  }

  return {
    currentUser,
    token,
    isLoggedIn,
    login,
    register,
    logout,
    fetchUserInfo,
    posts,
    currentPost,
    activeCategory,
    loading,
    pagination,
    categories,
    fetchPosts,
    fetchPostDetail,
    createPost,
    toggleLike,
    fetchHotPosts,
    setActiveCategory
  }
})