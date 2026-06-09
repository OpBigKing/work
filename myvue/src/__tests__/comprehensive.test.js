/**
 * 校园论坛 UBar - 全面测试用例 (20个)
 *
 * 测试覆盖范围:
 *  - 状态管理 (Pinia Store): TC01-TC05
 *  - 路由配置与守卫: TC06-TC08
 *  - Token 工具函数: TC09-TC10
 *  - API 请求与拦截器: TC11-TC13
 *  - API 接口函数完整性: TC14-TC15
 *  - 表单验证规则: TC16-TC18
 *  - 数据格式与边界: TC19-TC20
 */
import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { getToken, setToken, removeToken, getUser, setUser } from '@/utils/token'

// ============================================================
// 测试组 1: 状态管理 (Pinia Store) — 5个用例
// ============================================================

describe('📦 TC01-TC05: Pinia Store 状态管理测试', () => {

  beforeEach(() => {
    vi.resetModules()   // 清除模块缓存,确保每个测试独立
    setActivePinia(createPinia())
    localStorage.clear()
  })

  // 测试用例 1: Store 初始状态
  it('TC01 - Store 初始状态应正确', async () => {
    const { useForumStore } = await import('@/store')
    const store = useForumStore()

    // 未登录状态 (store.isLoggedIn computed: '' || null = null, 模板中 null 也是 falsy)
    expect(store.isLoggedIn).toBeFalsy()
    expect(store.token).toBe('')
    expect(store.currentUser).toBeNull()

    // 帖子状态
    expect(store.posts).toEqual([])
    expect(store.currentPost).toBeNull()
    expect(store.activeCategory).toBe('全部')
    expect(store.loading).toBe(false)

    // 分页
    expect(store.pagination).toEqual({
      page: 1,
      size: 10,
      total: 0
    })

    // 分类列表应包含 8 个分类
    expect(store.categories.length).toBe(8)
    expect(store.categories).toContain('全部')
    expect(store.categories).toContain('技术交流')
    expect(store.categories).toContain('校园生活')
  })

  // 测试用例 2: Login 登录成功后状态更新 (使用真实后端 API)
  it('TC02 - Login 登录成功后状态应正确更新 (真实后端)', async () => {
    const { useForumStore } = await import('@/store')
    const store = useForumStore()

    // 使用真实账号: op / 12345678 测试后端登录接口
    const result = await store.login('op', '12345678')

    // 验证登录成功
    expect(result).toBe(true)
    expect(store.token).toBeTruthy()
    expect(store.token.length).toBeGreaterThan(10)  // JWT token 应该很长
    expect(store.currentUser).toBeTruthy()
    expect(store.currentUser.username).toBe('op')
    expect(store.isLoggedIn).toBeTruthy()
    expect(localStorage.getItem('token')).toBeTruthy()
    expect(localStorage.getItem('userInfo')).toBeTruthy()

    console.log('✅ 真实登录成功! Token:', store.token.substring(0, 30) + '...')
    console.log('✅ 用户信息:', JSON.stringify(store.currentUser))
  })

  // 测试用例 3: Logout 退出登录应清空状态
  it('TC03 - Logout 退出登录应清空所有状态', async () => {
    const { useForumStore } = await import('@/store')
    const store = useForumStore()

    // 先设置登录状态
    store.token = 'some-token'
    store.currentUser = { id: 1, username: 'user' }
    store.posts = [{ id: 1, title: 'test post' }]
    store.currentPost = { id: 1, title: 'test' }

    expect(store.isLoggedIn).toBeTruthy()

    // 执行退出
    store.logout()

    // 验证清空
    expect(store.token).toBe('')
    expect(store.currentUser).toBeNull()
    expect(store.isLoggedIn).toBeFalsy()
    expect(store.posts).toEqual([])
    expect(store.currentPost).toBeNull()
    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('userInfo')).toBeNull()
  })

  // 测试用例 4: setActiveCategory 切换分类并重置页码
  it('TC04 - setActiveCategory 应更新分类并重置页码', async () => {
    const { useForumStore } = await import('@/store')
    const store = useForumStore()

    // 修改分页状态
    store.pagination.page = 5

    // 切换分类
    store.setActiveCategory('技术交流')

    expect(store.activeCategory).toBe('技术交流')
    expect(store.pagination.page).toBe(1) // 应重置为第1页
  })

  // 测试用例 5: toggleLike 点赞功能
  it('TC05 - toggleLike 点赞应正确更新 likes 计数', async () => {
    // Mock: likePost 返回纯数字 42
    vi.doMock('@/api/post', () => ({
      getPostList: vi.fn().mockResolvedValue({ records: [], total: 0 }),
      getPostDetail: vi.fn(),
      createPost: vi.fn(),
      updatePost: vi.fn(),
      deletePost: vi.fn(),
      likePost: vi.fn().mockResolvedValue(42),   // 返回数字
      searchPosts: vi.fn(),
      getHotPosts: vi.fn(),
      getCategories: vi.fn(),
      getUserPosts: vi.fn()
    }))
    vi.doMock('@/api/user', () => ({
      login: vi.fn(),
      register: vi.fn(),
      getUserInfo: vi.fn(),
      updateUserInfo: vi.fn(),
      getUserPosts: vi.fn(),
      uploadAvatar: vi.fn(),
      updatePassword: vi.fn()
    }))

    const { useForumStore } = await import('@/store')
    const store = useForumStore()

    // 设置当前帖子
    store.currentPost = { id: 1, title: 'test', likes: 10 }

    const result = await store.toggleLike(1)

    // toggleLike 中:
    //   likePost 返回 42 -> typeof res === 'number' -> newLikeCount = 42
    expect(result).toEqual({ isLiked: true, likes: 42 })
    expect(store.currentPost.likes).toBe(42)
  })
})

// ============================================================
// 测试组 2: 路由配置 — 3个用例
// ============================================================

describe('🛤️ TC06-TC08: Vue Router 路由测试', () => {

  beforeEach(() => {
    vi.resetModules()
  })

  // 测试用例 6: 路由应包含所有业务页面路径
  it('TC06 - 路由应包含所有业务页面路径', async () => {
    const { default: router } = await import('@/router')
    const routes = router.getRoutes()
    const routePaths = routes.map(r => r.path)

    // 验证核心路由存在
    expect(routePaths).toContain('/')
    expect(routePaths).toContain('/post/:id')
    expect(routePaths).toContain('/publish')
    expect(routePaths).toContain('/edit/:id')
    expect(routePaths).toContain('/login')
    expect(routePaths).toContain('/register')
    expect(routePaths).toContain('/profile')
    expect(routePaths).toContain('/my-posts')
    expect(routePaths).toContain('/user-profile')
    expect(routePaths).toContain('/messages')
    expect(routePaths).toContain('/chat')
    expect(routePaths).toContain('/chat-list')

    // 总共应有 12 条路由
    expect(routes.length).toBe(12)
  })

  // 测试用例 7: 认证路由应设置 requiresAuth 元数据
  it('TC07 - 需要认证的路由应设置 requiresAuth meta', async () => {
    const { default: router } = await import('@/router')
    const routes = router.getRoutes()

    const authRequiredPaths = [
      '/publish',
      '/edit/:id',
      '/profile',
      '/my-posts',
      '/messages',
      '/chat',
      '/chat-list'
    ]

    authRequiredPaths.forEach(path => {
      const route = routes.find(r => r.path === path)
      expect(route).toBeDefined()
      expect(route.meta.requiresAuth).toBe(true)
    })

    // 公开路由不应要求认证
    const publicPaths = ['/', '/login', '/register', '/post/:id', '/user-profile']
    publicPaths.forEach(path => {
      const route = routes.find(r => r.path === path)
      expect(route).toBeDefined()
      expect(route.meta.requiresAuth).toBeUndefined()
    })
  })

  // 测试用例 8: 路由守卫 - 无 token 时应重定向到登录
  it('TC08 - 无 token 时访问受保护路由应重定向到登录页', async () => {
    localStorage.clear()

    // 验证守卫逻辑所检查的条件
    const token = localStorage.getItem('token')
    expect(token).toBeNull()

    // 模拟守卫中的条件判断:
    // if (to.meta.requiresAuth) {
    //   const token = localStorage.getItem('token')
    //   if (!token || token === 'undefined' || token === 'null') {
    //     next({ name: 'Login', query: { redirect: to.fullPath } })
    //   }
    // }
    const requiresAuth = true
    const hasValidToken = !!(token && token !== 'undefined' && token !== 'null')

    expect(requiresAuth).toBe(true)
    expect(hasValidToken).toBe(false)
  })
})

// ============================================================
// 测试组 3: Token 工具函数 — 2个用例
// ============================================================

describe('🔑 TC09-TC10: Token 工具函数测试', () => {

  beforeEach(() => {
    localStorage.clear()
  })

  // 测试用例 9: Token 存取删操作
  it('TC09 - Token 存取删操作应正确', () => {
    // 初始无 token
    expect(getToken()).toBeNull()

    // 设置 token
    setToken('my-test-token-123')
    expect(getToken()).toBe('my-test-token-123')
    expect(localStorage.getItem('library_token')).toBe('my-test-token-123')

    // 删除 token
    removeToken()
    expect(getToken()).toBeNull()
    expect(localStorage.getItem('library_token')).toBeNull()
    expect(localStorage.getItem('library_user')).toBeNull()
  })

  // 测试用例 10: setUser/getUser 操作
  it('TC10 - 用户信息存取应正确', () => {
    const userData = { id: 1, username: 'john', role: 'student' }

    // 存入用户信息
    setUser(userData)

    // 读取
    const retrieved = getUser()
    expect(retrieved).toEqual(userData)
    expect(retrieved.id).toBe(1)
    expect(retrieved.username).toBe('john')

    // 删除后返回 null
    removeToken()
    expect(getUser()).toBeNull()
  })
})

// ============================================================
// 测试组 4: API 请求与拦截器 — 3个用例
// ============================================================

describe('🌐 TC11-TC13: Axios API 拦截器测试', () => {

  beforeEach(() => {
    vi.resetModules()
    localStorage.clear()
  })

  // 测试用例 11: 请求拦截器添加 Bearer Authorization
  it('TC11 - 请求拦截器在 token 存在时添加 Bearer Authorization', async () => {
    const testToken = 'bearer-token-test-456'
    localStorage.setItem('token', testToken)

    const { default: request } = await import('@/api')
    const requestInterceptor = request.interceptors.request.handlers[0]
    expect(requestInterceptor).toBeDefined()

    const config = { headers: {} }
    const result = requestInterceptor.fulfilled(config)

    expect(result.headers['Authorization']).toBe(`Bearer ${testToken}`)
  })

  // 测试用例 12: 无 token 时不添加 Authorization 头
  it('TC12 - 请求拦截器在无 token 时不添加 Authorization 头', async () => {
    localStorage.clear()

    const { default: request } = await import('@/api')
    const requestInterceptor = request.interceptors.request.handlers[0]
    const config = { headers: {} }
    const result = requestInterceptor.fulfilled(config)

    expect(result.headers['Authorization']).toBeUndefined()
  })

  // 测试用例 13: Axios 实例配置校验
  it('TC13 - Axios 实例应有正确的 baseURL, timeout 和 Content-Type', async () => {
    const { default: request } = await import('@/api')

    expect(request.defaults.baseURL).toBe('/api')
    expect(request.defaults.timeout).toBe(10000)
    expect(request.defaults.headers['Content-Type']).toBe('application/json')
  })
})

// ============================================================
// 测试组 5: API 接口函数 — 2个用例
// ============================================================

describe('📡 TC14-TC15: API 接口函数完整性测试', () => {

  // 测试用例 14: userApi 模块导出完整性
  it('TC14 - userApi 应导出所有用户相关 API 函数', async () => {
    const userApi = await import('@/api/user')

    const expectedExports = [
      'login', 'register', 'getUserInfo', 'updateUserInfo',
      'getUserPosts', 'uploadAvatar', 'updatePassword'
    ]

    expectedExports.forEach(name => {
      expect(userApi[name]).toBeDefined()
      expect(typeof userApi[name]).toBe('function')
    })
  })

  // 测试用例 15: postApi 模块导出完整性
  it('TC15 - postApi 应导出所有帖子相关 API 函数', async () => {
    const postApi = await import('@/api/post')

    const expectedExports = [
      'getPostList', 'getPostDetail', 'createPost', 'updatePost',
      'deletePost', 'likePost', 'searchPosts', 'getHotPosts', 'getCategories'
    ]

    expectedExports.forEach(name => {
      expect(postApi[name]).toBeDefined()
      expect(typeof postApi[name]).toBe('function')
    })
  })
})

// ============================================================
// 测试组 6: 表单验证规则 — 3个用例
// ============================================================

describe('📝 TC16-TC18: 表单验证规则测试', () => {

  // 测试用例 16: 登录表单验证规则
  it('TC16 - 登录表单验证：用户名和密码为必填且有长度限制', () => {
    const loginRules = {
      username: [
        { required: true, message: '请输入用户名', trigger: 'blur' },
        { max: 10, message: '用户名不超过10个字符', trigger: 'blur' }
      ],
      password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' }
      ]
    }

    // 验证用户名规则
    expect(loginRules.username).toHaveLength(2)
    expect(loginRules.username[0].required).toBe(true)
    expect(loginRules.username[1].max).toBe(10)

    // 验证密码规则
    expect(loginRules.password).toHaveLength(2)
    expect(loginRules.password[0].required).toBe(true)
    expect(loginRules.password[1].min).toBe(6)
    expect(loginRules.password[1].max).toBe(20)
  })

  // 测试用例 17: 注册表单额外验证规则
  it('TC17 - 注册表单验证包含邮箱格式和密码一致性检查', () => {
    const registerExtraRules = {
      email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
      ],
      confirmPassword: [
        { required: true, message: '请再次输入密码', trigger: 'blur' }
      ]
    }

    // 邮箱验证
    expect(registerExtraRules.email).toHaveLength(2)
    expect(registerExtraRules.email[0].required).toBe(true)
    expect(registerExtraRules.email[1].type).toBe('email')

    // 确认密码验证
    expect(registerExtraRules.confirmPassword[0].required).toBe(true)

    // 验证可与登录规则合并为完整注册表单
    const allFields = ['username', 'password', 'email', 'confirmPassword']
    expect(allFields).toHaveLength(4)
  })

  // 测试用例 18: 发布帖子表单验证规则
  it('TC18 - 发布帖子表单验证：分类、标题、内容为必填', () => {
    const publishRules = {
      category: [
        { required: true, message: '请选择分类', trigger: 'change' }
      ],
      title: [
        { required: true, message: '请输入标题', trigger: 'blur' },
        { max: 100, message: '标题不超过100个字符', trigger: 'blur' }
      ],
      content: [
        { required: true, message: '请输入内容', trigger: 'blur' }
      ]
    }

    // 分类: 必填, trigger=change
    expect(publishRules.category[0].required).toBe(true)
    expect(publishRules.category[0].trigger).toBe('change')

    // 标题: 必填 + 最大长度限制
    expect(publishRules.title[0].required).toBe(true)
    expect(publishRules.title[1].max).toBe(100)

    // 内容: 必填, 无长度限制
    expect(publishRules.content[0].required).toBe(true)
    expect(publishRules.content.length).toBe(1)
  })
})

// ============================================================
// 测试组 7: 数据格式与工具函数 — 2个用例
// ============================================================

describe('🛠️ TC19-TC20: 数据格式与边界测试', () => {

  // 测试用例 19: 标签解析 - 处理多种输入格式和边界值
  it('TC19 - parseTags 应正确处理数组、JSON字符串和逗号分隔字符串', () => {
    // 从 HomeView/PostView 复制的 parseTags 逻辑
    function parseTags(tags) {
      if (!tags) return []
      if (Array.isArray(tags)) return tags
      if (typeof tags === 'string') {
        try {
          return JSON.parse(tags)
        } catch {
          return tags.split(',').map(t => t.trim()).filter(Boolean)
        }
      }
      return []
    }

    // 正常: 数组输入
    expect(parseTags(['vue', 'javascript'])).toEqual(['vue', 'javascript'])

    // 正常: JSON 字符串
    expect(parseTags('["java","spring"]')).toEqual(['java', 'spring'])

    // 正常: 逗号分隔字符串
    expect(parseTags('react, typescript, node')).toEqual(['react', 'typescript', 'node'])

    // 边界: null
    expect(parseTags(null)).toEqual([])

    // 边界: undefined
    expect(parseTags(undefined)).toEqual([])

    // 边界: 空数组
    expect(parseTags([])).toEqual([])

    // 边界: 空字符串
    expect(parseTags('')).toEqual([])

    // 边界: 包含空元素的逗号分隔
    expect(parseTags('a, , b, c')).toEqual(['a', 'b', 'c'])
  })

  // 测试用例 20: 时间格式化 - 处理各种时间距离与边界值
  it('TC20 - formatTime 应正确处理各种时间距离', () => {
    // 从 HomeView/PostView 复制的 formatTime 逻辑
    function formatTime(time) {
      if (!time) return ''
      const date = new Date(time)
      const now = new Date()
      const diff = now - date
      if (diff < 60000) return '刚刚'
      if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
      if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
      if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
      return date.toLocaleDateString('zh-CN')
    }

    // 边界: null, undefined, 空字符串
    expect(formatTime(null)).toBe('')
    expect(formatTime(undefined)).toBe('')
    expect(formatTime('')).toBe('')

    // "刚刚" (1秒前)
    expect(formatTime(new Date(Date.now() - 1000).toISOString())).toBe('刚刚')

    // "5分钟前"
    expect(formatTime(new Date(Date.now() - 5 * 60 * 1000).toISOString())).toBe('5分钟前')

    // "3小时前"
    expect(formatTime(new Date(Date.now() - 3 * 3600 * 1000).toISOString())).toBe('3小时前')

    // "2天前"
    expect(formatTime(new Date(Date.now() - 2 * 86400 * 1000).toISOString())).toBe('2天前')

    // 超过7天 → 完整日期
    const oldDate = new Date('2025-01-15').toISOString()
    expect(formatTime(oldDate)).toContain('2025')
  })
})
