<template>
  <div class="messages-page">
    <el-card class="messages-card">
      <template #header>
        <div class="card-header">
          <span>我的消息</span>
          <el-button v-if="notifications.length > 0" type="primary" link @click="handleMarkAllRead">
            全部标为已读
          </el-button>
        </div>
      </template>

      <div v-if="loading" class="loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        加载中...
      </div>

      <el-empty v-else-if="notifications.length === 0" description="暂无消息" />

      <div v-else class="notification-list">
        <div
          v-for="notification in notifications"
          :key="notification.id"
          class="notification-item"
          :class="{ unread: !notification.isRead }"
          @click="handleClick(notification)"
        >
          <el-avatar :size="44" :src="notification.fromUser?.avatar">
            <el-icon><UserFilled /></el-icon>
          </el-avatar>
          <div class="notification-content">
            <div class="notification-header">
              <span class="username">{{ notification.fromUser?.username || '用户' }}</span>
              <el-tag v-if="notification.type === 'comment'" type="success" size="small">评论</el-tag>
              <el-tag v-else-if="notification.type === 'like'" type="warning" size="small">点赞</el-tag>
              <el-tag v-else-if="notification.type === 'friend_apply'" type="primary" size="small">好友申请</el-tag>
              <el-tag v-else-if="notification.type === 'friend_agree'" type="success" size="small">同意好友</el-tag>
              <el-tag v-else-if="notification.type === 'chat'" type="info" size="small">私信</el-tag>
            </div>
            <p class="notification-text">{{ notification.content }}</p>
            <span class="notification-time">{{ formatTime(notification.createTime) }}</span>
          </div>
          <div v-if="!notification.isRead" class="unread-dot"></div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UserFilled, Loading } from '@element-plus/icons-vue'
import { getNotifications, markAllRead } from '@/api/notification'
import { handleFriend, getFriendStatus } from '@/api/friend'

const router = useRouter()

const notifications = ref([])
const loading = ref(true)

function formatTime(time) {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  
  return time.substring(0, 10)
}

async function loadNotifications() {
  loading.value = true
  try {
    const res = await getNotifications()
    notifications.value = res || []
  } catch (error) {
    ElMessage.error('加载消息失败')
  } finally {
    loading.value = false
  }
}

async function handleMarkAllRead() {
  try {
    await markAllRead()
    notifications.value.forEach(n => n.isRead = 1)
    ElMessage.success('已全部标为已读')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function handleClick(notification) {
  if (notification.type === 'friend_apply') {
    try {
      const statusRes = await getFriendStatus(notification.fromUser?.id)
      const status = statusRes || 0
      
      if (status === 1) {
        ElMessage.info('你们已经是好友了')
        return
      }
      
      const action = await ElMessageBox.confirm(
        '是否同意 ' + (notification.fromUser?.username || '用户') + ' 的好友申请？',
        '好友申请',
        {
          confirmButtonText: '同意',
          cancelButtonText: '拒绝',
          type: 'info'
        }
      ).then(() => 1).catch(() => 0)
      
      if (action === 0) return
      
      await handleFriend(notification.fromUser?.id, action)
      ElMessage.success('已同意好友申请')
      loadNotifications()
    } catch (error) {
      if (error !== 'cancel') {
        ElMessage.error('操作失败')
      }
    }
  } else if (notification.type === 'friend_agree') {
    router.push({ path: '/user-profile', query: { id: notification.fromUser?.id } })
  } else if (notification.type === 'chat') {
    router.push({
      path: '/chat',
      query: {
        friendId: notification.fromUser?.id,
        friendName: notification.fromUser?.username,
        friendAvatar: notification.fromUser?.avatar
      }
    })
  } else if (notification.targetId) {
    router.push({ path: `/post/${notification.targetId}` })
  }
}

onMounted(() => {
  loadNotifications()
})
</script>

<style scoped>
.messages-page {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.messages-card {
  border-radius: 12px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.loading {
  text-align: center;
  padding: 40px;
  color: #999;
}

.notification-list {
  display: flex;
  flex-direction: column;
}

.notification-item {
  display: flex;
  align-items: flex-start;
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background-color 0.2s;
  position: relative;
}

.notification-item:hover {
  background-color: #f9f9f9;
}

.notification-item.unread {
  background-color: #f0f7ff;
}

.notification-item.unread:hover {
  background-color: #e6f0ff;
}

.notification-content {
  flex: 1;
  margin-left: 12px;
}

.notification-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.username {
  font-weight: 600;
  color: #333;
}

.notification-text {
  color: #666;
  font-size: 14px;
  margin: 4px 0;
  line-height: 1.4;
}

.notification-time {
  font-size: 12px;
  color: #999;
}

.unread-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background-color: #f56c6c;
  position: absolute;
  right: 16px;
  top: 50%;
  transform: translateY(-50%);
}
</style>
