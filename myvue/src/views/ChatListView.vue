<template>
  <div class="chat-list-page">
    <el-card class="chat-card">
      <template #header>
        <span class="card-title">我的好友</span>
      </template>

      <div v-if="loading" class="loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        加载中...
      </div>

      <el-empty v-else-if="conversations.length === 0" description="暂无好友，去添加一些好友吧~" />

      <div v-else class="conversation-list">
        <div
          v-for="conv in conversations"
          :key="conv.friendId"
          class="conversation-item"
          @click="goToChat(conv)"
        >
          <el-avatar :size="50" :src="conv.friendAvatar">
            <el-icon><UserFilled /></el-icon>
          </el-avatar>
          <div class="conversation-info">
            <div class="conversation-header">
              <span class="friend-name">{{ conv.friendUsername }}</span>
              <el-tag v-if="conv.friendLevel" size="small" type="success" class="friend-level">Lv.{{ conv.friendLevel }}</el-tag>
              <span class="last-time">{{ formatTime(conv.lastTime) }}</span>
            </div>
            <div class="last-message">
              {{ conv.lastMessage || '暂无消息，开始聊天吧~' }}
            </div>
          </div>
          <el-badge v-if="conv.unreadCount > 0" :value="conv.unreadCount" :max="99" />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UserFilled, Loading } from '@element-plus/icons-vue'
import { getConversationList } from '@/api/chat'

const router = useRouter()

const conversations = ref([])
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

async function loadConversations() {
  loading.value = true
  try {
    const res = await getConversationList()
    conversations.value = res || []
  } catch (error) {
    ElMessage.error('加载好友列表失败')
  } finally {
    loading.value = false
  }
}

function goToChat(conv) {
  router.push({
    path: '/chat',
    query: {
      friendId: conv.friendId,
      friendName: conv.friendUsername,
      friendAvatar: conv.friendAvatar,
      friendLevel: conv.friendLevel
    }
  })
}

onMounted(() => {
  loadConversations()
})
</script>

<style scoped>
.chat-list-page {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.chat-card {
  border-radius: 12px;
}

.card-title {
  font-size: 18px;
  font-weight: 600;
}

.loading {
  text-align: center;
  padding: 40px;
  color: #999;
}

.conversation-list {
  display: flex;
  flex-direction: column;
}

.conversation-item {
  display: flex;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background-color 0.2s;
}

.conversation-item:hover {
  background-color: #f9f9f9;
}

.conversation-info {
  flex: 1;
  margin-left: 12px;
  overflow: hidden;
}

.conversation-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.friend-name {
  font-weight: 600;
  font-size: 15px;
  color: #333;
}

.friend-level {
  margin-left: 6px;
}

.last-time {
  font-size: 12px;
  color: #999;
}

.last-message {
  font-size: 13px;
  color: #666;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
