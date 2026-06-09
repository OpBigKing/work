<template>
  <div class="profile-page">
    <div class="profile-card">
      <!-- 头像区域 -->
      <div class="avatar-section">
        <el-avatar :size="120" :src="userInfo.avatar">
          <el-icon :size="60"><UserFilled /></el-icon>
        </el-avatar>
        <h2 class="username">{{ userInfo.username }}</h2>
        <p class="user-level" v-if="userInfo.level">等级 Lv.{{ userInfo.level }}</p>
        <div class="action-buttons">
          <el-button v-if="isOwner" type="primary" size="small" @click="$router.push('/profile')">
            编辑我的资料
          </el-button>
          <template v-else>
            <el-button v-if="friendStatus === 0" type="primary" size="small" @click="handleApplyFriend" :loading="applying">
              添加好友
            </el-button>
            <el-button v-else-if="friendStatus === 1" type="success" size="small" disabled>
              已为好友
            </el-button>
            <el-button v-else-if="friendStatus === 2" type="info" size="small" disabled>
              已拒绝
            </el-button>
            <el-button v-if="friendStatus === 1" type="primary" size="small" @click="$router.push({ path: '/chat', query: { friendId: userInfo.id, friendName: userInfo.username, friendAvatar: userInfo.avatar } })">
              发私信
            </el-button>
          </template>
        </div>
      </div>

      <!-- 用户信息 -->
      <div class="info-section">
        <el-form label-width="80px" :model="userInfo" class="info-form">
          <el-form-item label="用户名">
            <el-input v-model="userInfo.username" disabled />
          </el-form-item>
          <el-form-item label="年级">
            <el-input v-model="userInfo.grade" disabled v-if="!userInfo.grade" />
            <el-tag v-else type="success">{{ userInfo.grade }}</el-tag>
          </el-form-item>
          <el-form-item label="性别">
            <el-input v-model="userInfo.gender" disabled v-if="!userInfo.gender" />
            <el-tag v-else :type="userInfo.gender === '男' ? 'primary' : 'danger'">{{ userInfo.gender }}</el-tag>
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="userInfo.email" disabled />
          </el-form-item>
          <el-form-item label="个人简介">
            <el-input
              v-model="userInfo.bio"
              type="textarea"
              :rows="3"
              disabled
            />
          </el-form-item>
        </el-form>
      </div>

      <!-- 统计数据 -->
      <div class="stats-section">
        <div class="stat-item">
          <span class="stat-value">{{ stats.postCount }}</span>
          <span class="stat-label">帖子</span>
        </div>
        <div class="stat-item">
          <span class="stat-value">{{ stats.commentCount }}</span>
          <span class="stat-label">评论</span>
        </div>
        <div class="stat-item">
          <span class="stat-value">{{ stats.likeCount }}</span>
          <span class="stat-label">获赞</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage } from 'element-plus'
import { getUserPosts } from '@/api/post'
import { getUserComments } from '@/api/comment'
import { getFriendStatus, applyFriend } from '@/api/friend'
import request from '@/api'

const route = useRoute()
const forumStore = useForumStore()

const userInfo = ref({
  id: null,
  username: '',
  grade: '',
  gender: '',
  email: '',
  bio: '',
  avatar: '',
  level: 1
})

const stats = reactive({
  postCount: 0,
  commentCount: 0,
  likeCount: 0
})

const friendStatus = ref(-1)
const applying = ref(false)

const isOwner = computed(() => {
  return forumStore.currentUser?.id === userInfo.value.id
})

async function loadUserInfo() {
  const userId = route.query.id
  if (!userId) {
    ElMessage.error('用户不存在')
    return
  }

  try {
    const res = await request({
      url: `/user/${userId}`,
      method: 'get'
    })
    if (res) {
      userInfo.value = { ...userInfo.value, ...res }
    }
  } catch (error) {
    ElMessage.error('加载用户信息失败')
  }
}

async function loadStats() {
  const userId = route.query.id
  if (!userId) return

  try {
    const postsRes = await getUserPosts(userId)
    const posts = Array.isArray(postsRes) ? postsRes : (postsRes.records || postsRes.content || [])
    stats.postCount = posts.length
    stats.likeCount = posts.reduce((sum, p) => sum + (p.likeCount || p.likes || 0), 0)

    try {
      const commentsRes = await getUserComments(userId)
      const comments = Array.isArray(commentsRes) ? commentsRes : (commentsRes.records || commentsRes.content || [])
      stats.commentCount = comments.length
    } catch (e) {
      stats.commentCount = 0
    }
  } catch (error) {
    console.error('加载统计失败:', error)
  }
}

async function loadFriendStatus() {
  if (!isOwner.value && userInfo.value.id) {
    try {
      const res = await getFriendStatus(userInfo.value.id)
      friendStatus.value = res || 0
    } catch (e) {
      friendStatus.value = 0
    }
  }
}

async function handleApplyFriend() {
  applying.value = true
  try {
    await applyFriend(userInfo.value.id)
    ElMessage.success('好友申请已发送')
    friendStatus.value = 0
  } catch (error) {
    ElMessage.error(error.message || '申请失败')
  } finally {
    applying.value = false
  }
}

onMounted(async () => {
  await loadUserInfo()
  loadStats()
  await loadFriendStatus()
})
</script>

<style scoped>
.profile-page {
  max-width: 800px;
  margin: 0 auto;
}

.profile-card {
  background: #fff;
  border-radius: 12px;
  padding: 32px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.avatar-section {
  text-align: center;
  padding-bottom: 24px;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 24px;
}

.avatar-section :deep(.el-avatar) {
  border: 3px solid #f0f0f0;
}

.username {
  margin-top: 16px;
  font-size: 22px;
  font-weight: 600;
}

.user-level {
  color: #1a7a3a;
  font-size: 14px;
  margin-top: 4px;
}

.action-buttons {
  margin-top: 12px;
  display: flex;
  gap: 8px;
  justify-content: center;
}

.info-section {
  margin-bottom: 24px;
}

.info-form {
  max-width: 400px;
}

.stats-section {
  display: flex;
  justify-content: space-around;
  padding-top: 24px;
  border-top: 1px solid #f0f0f0;
}

.stat-item {
  text-align: center;
}

.stat-value {
  display: block;
  font-size: 24px;
  font-weight: 600;
  color: #1a7a3a;
}

.stat-label {
  font-size: 13px;
  color: #999;
}
</style>
