<template>
  <div id="app">
    <el-container class="app-container">
      <!-- 顶部导航 -->
      <el-header class="app-header">
        <div class="header-content">
          <div class="logo" @click="$router.push('/')">
            <el-icon :size="28" color="#fff"><School /></el-icon>
            <span class="logo-text">校园论坛UBar</span>
          </div>

          <div class="search-box">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索帖子..."
              :prefix-icon="Search"
              clearable
              @keyup.enter="handleSearch"
              size="default"
              class="search-input"
            />
          </div>

          <div class="header-actions">
            <!-- ========== 已登录 ========== -->
            <template v-if="forumStore.isLoggedIn">
              <el-button type="primary" @click="$router.push('/publish')">
                <el-icon><Edit /></el-icon> 发布帖子
              </el-button>

              <!-- 消息按钮 -->
              <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
                <el-button class="message-btn" @click="handleClickMessages">
                  <el-icon><Message /></el-icon>
                </el-button>
              </el-badge>

              <!-- 聊天按钮 -->
              <el-badge :value="chatUnreadCount" :hidden="chatUnreadCount === 0" :max="99">
                <el-button class="message-btn" @click="$router.push('/chat-list')">
                  <el-icon><ChatDotRound /></el-icon>
                </el-button>
              </el-badge>

              <el-dropdown trigger="click">
                <span class="user-info">
                  <el-avatar :size="34" :src="forumStore.currentUser?.avatar">
                    <el-icon><UserFilled /></el-icon>
                  </el-avatar>
                  <span class="username">
                    {{ forumStore.currentUser?.username || forumStore.currentUser?.name || '用户' }}
                  </span>
                  <el-icon color="#fff"><ArrowDown /></el-icon>
                </span>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item @click="$router.push('/profile')">
                      <el-icon><User /></el-icon> 个人主页
                    </el-dropdown-item>
                    <el-dropdown-item @click="$router.push('/my-posts')">
                      <el-icon><Document /></el-icon> 我的帖子
                    </el-dropdown-item>
                    <el-dropdown-item divided @click="handleLogout">
                      <el-icon><SwitchButton /></el-icon> 退出登录
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>

            <!-- ========== 未登录 ========== -->
            <template v-else>
              <el-button @click="$router.push('/login')">登录</el-button>
              <el-button type="primary" @click="$router.push('/register')">注册</el-button>
            </template>
          </div>
        </div>
      </el-header>

      <!-- 主体 -->
      <el-main class="app-main">
        <router-view />
      </el-main>

      <!-- 底部 -->
      <el-footer class="app-footer">
        <p>© 2026 校园论坛 | 计算机学院项目实践</p>
      </el-footer>
    </el-container>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Message, ChatDotRound, School, Edit, UserFilled, ArrowDown, User, Document, SwitchButton } from '@element-plus/icons-vue'
import { getUnreadCount, markAllRead } from '@/api/notification'
import { getTotalUnread } from '@/api/chat'

const router = useRouter()
const route = useRoute()
const forumStore = useForumStore()
const searchKeyword = ref('')
const unreadCount = ref(0)
const chatUnreadCount = ref(0)

async function loadUnreadCount() {
  if (forumStore.isLoggedIn) {
    try {
      const res = await getUnreadCount()
      unreadCount.value = res || 0
    } catch (e) {
      unreadCount.value = 0
    }
    
    try {
      const chatRes = await getTotalUnread()
      chatUnreadCount.value = chatRes || 0
    } catch (e) {
      chatUnreadCount.value = 0
    }
  }
}

onMounted(() => {
  if (route.query.keyword) {
    searchKeyword.value = route.query.keyword
  }
  loadUnreadCount()
})

watch(() => route.path, () => {
  loadUnreadCount()
})

async function handleClickMessages() {
  await markAllRead()
  unreadCount.value = 0
  router.push('/messages')
}

function handleSearch() {
  if (searchKeyword.value.trim()) {
    router.push({ path: '/', query: { keyword: searchKeyword.value.trim() } })
  } else {
    router.push('/')
  }
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    forumStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  }).catch(() => {})
}
</script>

<style scoped>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  background-color: #f0f2f5;
}

.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.app-header {
  background: linear-gradient(135deg, #1a7a3a 0%, #2d8f4e 100%);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  padding: 0 24px;
  height: 60px;
  position: sticky;
  top: 0;
  z-index: 1000;
}

.header-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 100%;
  max-width: 1200px;
  margin: 0 auto;
  gap: 20px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  flex-shrink: 0;
}

.logo-text {
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 1px;
  white-space: nowrap;
}

.search-box {
  flex: 1;
  max-width: 400px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}

/* 消息按钮透明融合 */
.message-btn {
  --el-button-bg-color: transparent !important;
  --el-button-hover-bg-color: rgba(255, 255, 255, 0.1) !important;
  padding: 0 6px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #fff;
}

.username {
  font-size: 14px;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.app-main {
  flex: 1;
  max-width: 1200px;
  width: 100%;
  margin: 24px auto;
  padding: 0 24px;
}

.app-footer {
  background: #fff;
  border-top: 1px solid #e8e8e8;
  padding: 16px;
  text-align: center;
  color: #999;
  font-size: 13px;
}
</style>