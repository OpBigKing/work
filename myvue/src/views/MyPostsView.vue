<template>
  <div class="my-posts-page">
    <el-card class="header-card">
      <h2>我的帖子</h2>
      <p class="subtitle">管理您发布的所有帖子</p>
    </el-card>

    <el-card class="posts-card">
      <div class="post-list" v-loading="loading">
        <div
          v-for="post in myPosts"
          :key="post.id"
          class="post-item"
        >
          <div class="post-info" @click="$router.push(`/post/${post.id}`)">
            <h3 class="post-title">{{ post.title }}</h3>
            <div class="post-meta">
              <span class="category">{{ post.category }}</span>
              <span class="time">{{ formatTime(post.createdAt || post.createTime) }}</span>
            </div>
          </div>
          <div class="post-stats">
            <span><el-icon><View /></el-icon> {{ post.viewCount || post.views || 0 }}</span>
            <span><el-icon><ChatDotRound /></el-icon> {{ post.commentCount || post.comments || 0 }}</span>
            <span><el-icon><Star /></el-icon> {{ post.likeCount || post.likes || 0 }}</span>
          </div>
          <div class="post-actions">
            <el-button size="small" @click="handleEdit(post)">
              <el-icon><Edit /></el-icon> 编辑
            </el-button>
            <el-button size="small" type="danger" @click="handleDelete(post)">
              <el-icon><Delete /></el-icon> 删除
            </el-button>
          </div>
        </div>

        <el-empty v-if="!loading && myPosts.length === 0" description="还没有发布过帖子" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserPosts, deletePost } from '@/api/post'

const router = useRouter()
const forumStore = useForumStore()

const myPosts = ref([])
const loading = ref(true)

// 加载我的帖子
async function loadMyPosts() {
  loading.value = true
  try {
    const userId = forumStore.currentUser?.id
    const res = await getUserPosts(userId)
    myPosts.value = Array.isArray(res) ? res : (res.records || res.content || [])
  } catch (error) {
    myPosts.value = []
  } finally {
    loading.value = false
  }
}

// 编辑帖子
function handleEdit(post) {
  router.push(`/edit/${post.id}`)
}

// 删除帖子
async function handleDelete(post) {
  try {
    await ElMessageBox.confirm('确定要删除这篇帖子吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await deletePost(post.id)
    ElMessage.success('删除成功')
    myPosts.value = myPosts.value.filter(p => p.id !== post.id)
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 时间格式化
function formatTime(time) {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleDateString('zh-CN')
}

onMounted(() => {
  loadMyPosts()
})
</script>

<style scoped>
.my-posts-page {
  max-width: 900px;
  margin: 0 auto;
}

.header-card {
  margin-bottom: 16px;
  border-radius: 12px;
}

.header-card h2 {
  margin: 0;
  font-size: 20px;
}

.subtitle {
  color: #999;
  font-size: 13px;
  margin-top: 4px;
}

.posts-card {
  border-radius: 12px;
}

.post-list {
  min-height: 200px;
}

.post-item {
  display: flex;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #f5f5f5;
  gap: 16px;
}

.post-item:last-child {
  border-bottom: none;
}

.post-info {
  flex: 1;
  cursor: pointer;
  min-width: 0;
}

.post-info:hover .post-title {
  color: #1a7a3a;
}

.post-title {
  margin: 0 0 8px;
  font-size: 15px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.2s;
}

.post-meta {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #999;
}

.category {
  background: #f0f2f5;
  padding: 2px 8px;
  border-radius: 4px;
}

.post-stats {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #999;
}

.post-stats span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.post-actions {
  display: flex;
  gap: 8px;
}
</style>
