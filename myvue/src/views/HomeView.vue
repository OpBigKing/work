<template>
  <div class="home-page">
    <div class="content-layout">
      <!-- 左侧主内容区 -->
      <div class="main-content">
        <!-- 分类导航 -->
        <el-card class="category-bar" shadow="never">
          <el-radio-group v-model="forumStore.activeCategory" size="default" @change="handleCategoryChange">
            <el-radio-button
              v-for="cat in forumStore.categories"
              :key="cat"
              :value="cat"
            >
              {{ cat }}
            </el-radio-button>
          </el-radio-group>
        </el-card>

        <!-- 排序选项 -->
        <div class="sort-bar">
          <el-radio-group v-model="sortType" size="small" @change="handleSortChange">
            <el-radio-button value="latest">最新</el-radio-button>
            <el-radio-button value="hot">最热</el-radio-button>
            <el-radio-button value="mostLiked">最多点赞</el-radio-button>
          </el-radio-group>
        </div>

        <!-- 帖子列表 -->
        <div class="post-list" v-loading="forumStore.loading">
          <div
            v-for="post in forumStore.posts"
            :key="post.id"
            class="post-card"
            @click="$router.push(`/post/${post.id}`)"
          >
            <div class="post-main">
              <div class="post-header">
                <span v-if="post.pinned || post.isPinned" class="pin-badge">
                  <el-icon><Top /></el-icon> 置顶
                </span>
                <span class="post-category">{{ post.category }}</span>
                <h3 class="post-title">{{ post.title }}</h3>
              </div>
              <p class="post-excerpt">{{ truncateText(post.content, 150) }}</p>
              <div class="post-tags" v-if="post.tags && post.tags.length">
                <el-tag v-for="tag in parseTags(post.tags)" :key="tag" size="small" type="info">
                  {{ tag }}
                </el-tag>
              </div>
              <div class="post-meta">
                <div class="meta-left">
                  <el-avatar :size="24" :src="post.author?.avatar">
                    <el-icon><UserFilled /></el-icon>
                  </el-avatar>
                  <span class="author-name">{{ post.userName || post.author?.username || post.author?.name }}</span>
                  <span class="post-time">{{ formatTime(post.createdAt || post.createTime) }}</span>
                </div>
                <div class="meta-right">
                  <span class="stat-item">
                    <el-icon><View /></el-icon> {{ post.views || post.viewCount || 0 }}
                  </span>
                  <span class="stat-item">
                    <el-icon><ChatDotRound /></el-icon> {{ post.comments || post.commentCount || 0 }}
                  </span>
                  <span class="stat-item like-btn" @click.stop="handleLike(post)">
                    <el-icon><Star /></el-icon> {{ post.likes || post.likeCount || 0 }}
                  </span>
                </div>
              </div>
            </div>
          </div>

          <!-- 空状态 -->
          <el-empty v-if="!forumStore.loading && forumStore.posts.length === 0" description="暂无帖子" />
        </div>

        <!-- 分页 -->
        <div class="pagination-wrapper" v-if="forumStore.pagination.total > 0">
          <el-pagination
            v-model:current-page="forumStore.pagination.page"
            v-model:page-size="forumStore.pagination.size"
            :total="forumStore.pagination.total"
            :page-sizes="[10, 20, 30, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
            background
          />
        </div>
      </div>

      <!-- 右侧边栏 -->
      <div class="sidebar">
        <!-- 用户卡片 -->
        <el-card class="sidebar-card" shadow="hover">
          <template v-if="forumStore.isLoggedIn">
            <div class="user-card">
              <el-avatar :size="60" :src="forumStore.currentUser?.avatar">
                <el-icon><UserFilled /></el-icon>
              </el-avatar>
              <h4>{{ forumStore.currentUser?.username || forumStore.currentUser?.name }}</h4>
              <p>欢迎回到校园论坛</p>
              <el-button type="primary" @click="$router.push('/publish')" style="width:100%;margin-top:12px;">
                <el-icon><Edit /></el-icon> 发布新帖
              </el-button>
            </div>
          </template>
          <template v-else>
            <div class="login-card">
              <el-icon :size="48" color="#999"><UserFilled /></el-icon>
              <p>登录后参与讨论</p>
              <el-button type="primary" @click="$router.push('/login')" style="width:100%;margin-top:12px;">
                立即登录
              </el-button>
            </div>
          </template>
        </el-card>

        <!-- 热门帖子 -->
        <el-card class="sidebar-card" shadow="hover">
          <template #header>
            <span class="card-title">
              <el-icon color="#f59e0b"><TrendCharts /></el-icon> 热门帖子
            </span>
          </template>
          <div class="hot-posts">
            <div
              v-for="(item, index) in hotPosts"
              :key="item.id"
              class="hot-post-item"
              @click="$router.push(`/post/${item.id}`)"
            >
              <span class="hot-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
              <span class="hot-title">{{ item.title }}</span>
              <span class="hot-views">{{ item.views || item.viewCount || 0 }} 浏览</span>
            </div>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage } from 'element-plus'
import { getHotPosts } from '@/api/post'

const route = useRoute()
const router = useRouter()
const forumStore = useForumStore()
const sortType = ref('latest')
const hotPosts = ref([])

// 工具函数
function truncateText(text, maxLength) {
  if (!text) return ''
  const plainText = text.replace(/<[^>]+>/g, '')
  return plainText.length > maxLength ? plainText.substring(0, maxLength) + '...' : plainText
}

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

// 加载帖子列表
// ========== 加载帖子列表 ==========
async function loadPosts() {
  const params = { sort: sortType.value }
  if (route.query.keyword) {
    params.keyword = route.query.keyword
  }
  await forumStore.fetchPosts(params)
}

// ========== 初始化 ==========
onMounted(() => {
  loadPosts()    // 只调用一次
  loadHotPosts()
})

// 加载热门帖子
async function loadHotPosts() {
  try {
    const res = await getHotPosts(5)
    hotPosts.value = Array.isArray(res) ? res : (res.records || res.content || [])
  } catch (error) {
    // 静默处理
  }
}

// 事件处理
function handleCategoryChange() {
  forumStore.pagination.page = 1
  loadPosts()
}

function handleSortChange() {
  forumStore.pagination.page = 1
  loadPosts()
}

function handlePageChange() {
  loadPosts()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function handleSizeChange() {
  forumStore.pagination.page = 1
  loadPosts()
}

async function handleLike(post) {
  if (!forumStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  await forumStore.toggleLike(post.id)
}

// 监听路由变化
watch(() => route.query.keyword, () => {
  forumStore.pagination.page = 1
  loadPosts()
})
</script>

<style scoped>
.home-page {
  width: 100%;
}

.content-layout {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 24px;
}

.main-content {
  min-width: 0;
}

.category-bar {
  margin-bottom: 12px;
  border-radius: 12px;
}

.sort-bar {
  margin-bottom: 16px;
}

.post-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 400px;
}

.post-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px 24px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.post-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.post-main {
  min-width: 0;
}

.post-header {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.pin-badge {
  background: #e6f7ff;
  color: #1890ff;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.post-category {
  background: #f0f2f5;
  color: #666;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  flex-shrink: 0;
}

.post-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a1a;
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.post-excerpt {
  color: #666;
  font-size: 14px;
  line-height: 1.6;
  margin-bottom: 10px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.post-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.post-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.meta-left {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #999;
}

.meta-right {
  display: flex;
  gap: 14px;
  font-size: 13px;
  color: #999;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.like-btn {
  cursor: pointer;
  transition: color 0.2s;
}

.like-btn:hover {
  color: #f59e0b;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 24px;
  padding: 16px;
}

.sidebar {
  position: sticky;
  top: 80px;
}

.sidebar-card {
  margin-bottom: 16px;
  border-radius: 12px;
}

.card-title {
  font-weight: 600;
  font-size: 15px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.user-card {
  text-align: center;
  padding: 16px 0;
}

.user-card h4 {
  margin-top: 12px;
  font-size: 16px;
}

.user-card p {
  color: #999;
  font-size: 13px;
  margin-top: 4px;
}

.login-card {
  text-align: center;
  padding: 16px 0;
}

.login-card p {
  color: #999;
  font-size: 13px;
  margin-top: 12px;
}

.hot-posts {
  display: flex;
  flex-direction: column;
}

.hot-post-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;
}

.hot-post-item:last-child {
  border-bottom: none;
}

.hot-post-item:hover .hot-title {
  color: #1a7a3a;
}

.hot-index {
  width: 22px;
  height: 22px;
  background: #f0f2f5;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #666;
  flex-shrink: 0;
}

.hot-index.top {
  background: #1a7a3a;
  color: #fff;
}

.hot-title {
  flex: 1;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hot-views {
  font-size: 11px;
  color: #bbb;
  flex-shrink: 0;
}

.campus-links {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.campus-link-item {
  padding: 8px 10px;
  text-align: center;
  background: #f5f7fa;
  border-radius: 8px;
  font-size: 13px;
  color: #666;
  text-decoration: none;
  transition: all 0.2s;
}

.campus-link-item:hover {
  background: #e6f7ff;
  color: #1a7a3a;
}

@media (max-width: 768px) {
  .content-layout {
    grid-template-columns: 1fr;
  }
  .sidebar {
    display: none;
  }
}
</style>