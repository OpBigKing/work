import { createRouter, createWebHistory } from 'vue-router'
import { useForumStore } from '@/store'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/HomeView.vue'),
    meta: { title: '校园论坛 - 首页' }
  },
  {
    path: '/post/:id',
    name: 'PostDetail',
    component: () => import('@/views/PostView.vue'),
    meta: { title: '帖子详情' }
  },
  {
    path: '/publish',
    name: 'Publish',
    component: () => import('@/views/PublishView.vue'),
    meta: { title: '发布帖子', requiresAuth: true }
  },
  {
    path: '/edit/:id',
    name: 'EditPost',
    component: () => import('@/views/PublishView.vue'),
    meta: { title: '编辑帖子', requiresAuth: true }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/ProfileView.vue'),
    meta: { title: '个人主页', requiresAuth: true }
  },
  {
    path: '/my-posts',
    name: 'MyPosts',
    component: () => import('@/views/MyPostsView.vue'),
    meta: { title: '我的帖子', requiresAuth: true }
  },
  {
    path: '/user-profile',
    name: 'UserProfile',
    component: () => import('@/views/UserProfileView.vue'),
    meta: { title: '用户主页' }
  },
  {
    path: '/messages',
    name: 'MyMessages',
    component: () => import('@/views/MyMessagesView.vue'),
    meta: { title: '我的消息', requiresAuth: true }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: () => import('@/views/ChatView.vue'),
    meta: { title: '私信', requiresAuth: true }
  },
  {
    path: '/chat-list',
    name: 'ChatList',
    component: () => import('@/views/ChatListView.vue'),
    meta: { title: '私信列表', requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

// ========== 路由守卫 - 修复版 ==========
router.beforeEach((to, from, next) => {
  document.title = to.meta.title || '校园论坛'

  // 检查是否需要登录
  if (to.meta.requiresAuth) {
    // 从 localStorage 直接读取 token（避免 store 未初始化的问题）
    const token = localStorage.getItem('token')
    
    console.log('🛡️ 路由守卫检查:', {
      path: to.path,
      requiresAuth: to.meta.requiresAuth,
      token: token,
      hasToken: !!token
    })

    if (!token || token === 'undefined' || token === 'null') {
      // 没有 token，跳转到登录页
      console.log('❌ 未登录，跳转到登录页')
      next({ 
        name: 'Login', 
        query: { redirect: to.fullPath }
      })
      return
    }
  }

  next()
})

export default router