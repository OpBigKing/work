<template>
  <div class="chat-page">
    <div class="chat-container">
      <div class="chat-header">
        <el-avatar :size="40" :src="friendAvatar" class="clickable" @click="goToProfile">
          <el-icon><UserFilled /></el-icon>
        </el-avatar>
        <div class="header-info">
          <span class="friend-name">{{ friendName }}</span>
          <el-tag v-if="friendLevel" size="small" type="success" class="friend-level-tag">Lv.{{ friendLevel }}</el-tag>
          <span class="online-status">在线</span>
        </div>
      </div>

      <div class="messages-container" ref="messagesContainer">
        <div v-if="messages.length === 0" class="empty-chat">
          <el-icon :size="48"><ChatLineRound /></el-icon>
          <p>暂无消息，开始聊天吧~</p>
        </div>
        <div v-for="msg in messages" :key="msg.id" class="message-wrapper" :class="msg.isMe ? 'my-message' : 'their-message'">
          <!-- 对方消息：头像在左 -->
          <template v-if="!msg.isMe">
            <el-avatar :size="36" :src="friendAvatar" class="msg-avatar">
              <el-icon><UserFilled /></el-icon>
            </el-avatar>
            <div class="message-bubble their-bubble">
              <img v-if="msg.image" :src="msg.image" class="msg-image" @click="previewImage(msg.image)" />
              <span v-if="msg.content">{{ msg.content }}</span>
              <span class="message-time">{{ formatTime(msg.createTime) }}</span>
            </div>
          </template>
          <!-- 本人消息：头像在右 -->
          <template v-else>
            <div class="message-bubble my-bubble">
              <img v-if="msg.image" :src="msg.image" class="msg-image" @click="previewImage(msg.image)" />
              <span v-if="msg.content">{{ msg.content }}</span>
              <span class="message-time">{{ formatTime(msg.createTime) }}</span>
            </div>
            <el-avatar :size="36" :src="myAvatar" class="msg-avatar">
              <el-icon><UserFilled /></el-icon>
            </el-avatar>
          </template>
        </div>
      </div>

      <div class="input-area">
        <div class="chat-tools">
          <el-upload
            class="chat-image-upload"
            :show-file-list="false"
            :auto-upload="true"
            :before-upload="beforeImageUpload"
            :http-request="handleImageUpload"
          >
            <el-button type="primary" link>
              <el-icon><Picture /></el-icon>
            </el-button>
          </el-upload>
        </div>
        <el-input
          v-model="inputMessage"
          placeholder="输入消息..."
          @keyup.enter="sendChatMsg"
          class="chat-input"
        >
          <template #append>
            <el-button @click="sendChatMsg" :loading="sending" class="send-btn">
              发送
            </el-button>
          </template>
        </el-input>
        <div v-if="sendingImage" class="chat-image-preview">
          <img :src="sendingImage" />
          <div class="chat-image-remove" @click="sendingImage = ''">
            <el-icon><Close /></el-icon>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage } from 'element-plus'
import { UserFilled, ChatLineRound, Picture, Close } from '@element-plus/icons-vue'
import { getChatMessages, sendMessage as sendChatMessage } from '@/api/chat'
import { uploadImage } from '@/api/upload'

const route = useRoute()
const router = useRouter()
const forumStore = useForumStore()

const friendId = route.query.friendId
const friendName = route.query.friendName || '用户'
const friendAvatar = route.query.friendAvatar
const friendLevel = route.query.friendLevel
const myAvatar = forumStore.currentUser?.avatar

const messages = ref([])
const inputMessage = ref('')
const sendingImage = ref('')
const sending = ref(false)
const messagesContainer = ref(null)
let pollTimer = null

function formatTime(time) {
  if (!time) return ''
  const date = new Date(time)
  const hours = date.getHours().toString().padStart(2, '0')
  const minutes = date.getMinutes().toString().padStart(2, '0')
  return `${hours}:${minutes}`
}

async function loadMessages() {
  try {
    const res = await getChatMessages(friendId)
    messages.value = res || []
    scrollToBottom()
  } catch (error) {
    ElMessage.error('加载消息失败')
  }
}

async function sendChatMsg() {
  if (!inputMessage.value.trim() && !sendingImage.value) return
  
  sending.value = true
  try {
    await sendChatMessage(friendId, { 
      content: inputMessage.value.trim(),
      image: sendingImage.value
    })
    inputMessage.value = ''
    sendingImage.value = ''
    await loadMessages()
  } catch (error) {
    ElMessage.error('发送失败')
  } finally {
    sending.value = false
  }
}

function goToProfile() {
  router.push({ path: '/user-profile', query: { id: friendId } })
}

function beforeImageUpload(file) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB')
  }
  return isImage && isLt5M
}

async function handleImageUpload(options) {
  const { file } = options
  const formData = new FormData()
  formData.append('file', file)
  try {
    const res = await uploadImage(formData)
    sendingImage.value = res
    ElMessage.success('图片选择成功')
  } catch (e) {
    ElMessage.error('图片上传失败')
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

onMounted(() => {
  loadMessages()
  pollTimer = setInterval(() => {
    loadMessages()
  }, 3000)
})

onUnmounted(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
  }
})
</script>

<style scoped>
.chat-page {
  max-width: 900px;
  margin: 0 auto;
  padding: 20px;
  height: calc(100vh - 120px);
}

.chat-container {
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.chat-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
  background: linear-gradient(135deg, #1a7a3a 0%, #2d9f5a 100%);
  color: #fff;
}

.chat-header .clickable {
  cursor: pointer;
  transition: opacity 0.2s;
}

.chat-header .clickable:hover {
  opacity: 0.8;
}

.header-info {
  display: flex;
  flex-direction: column;
}

.friend-name {
  font-weight: 600;
  font-size: 16px;
}

.friend-level-tag {
  margin-left: 8px;
}

.online-status {
  font-size: 12px;
  opacity: 0.8;
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  background: #f8f9fa;
}

.empty-chat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #999;
  gap: 12px;
}

.message-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  max-width: 80%;
  margin-bottom: 16px;
}

.my-message {
  align-self: flex-end;
  flex-direction: row;
}

.their-message {
  align-self: flex-start;
  flex-direction: row;
}

.msg-avatar {
  flex-shrink: 0;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 18px;
  word-wrap: break-word;
  line-height: 1.5;
  font-size: 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.my-bubble {
  background: linear-gradient(135deg, #1a7a3a 0%, #2d9f5a 100%);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.their-bubble {
  background: #fff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
  border-bottom-left-radius: 4px;
}

.message-time {
  font-size: 11px;
  opacity: 0.7;
  text-align: right;
}

.msg-image {
  max-width: 150px;
  max-height: 150px;
  border-radius: 8px;
  margin-bottom: 4px;
  cursor: pointer;
}

.input-area {
  padding: 16px 20px;
  border-top: 1px solid #f0f0f0;
  background: #fff;
  position: relative;
}

.chat-tools {
  margin-bottom: 10px;
}

.chat-image-upload {
  display: inline-block;
}

.chat-image-preview {
  position: absolute;
  bottom: 70px;
  left: 20px;
  width: 100px;
  height: 100px;
  border-radius: 8px;
  overflow: hidden;
}

.chat-image-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.chat-image-remove {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 20px;
  height: 20px;
  background: rgba(0, 0, 0, 0.6);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #fff;
}

.chat-input :deep(.el-input__wrapper) {
  border-radius: 24px;
  padding-left: 16px;
  box-shadow: 0 0 0 1px #e0e0e0 inset;
}

.chat-input :deep(.el-input__wrapper:hover),
.chat-input :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px #1a7a3a inset;
}

.chat-input :deep(.el-input-group__append) {
  background: transparent;
  border: none;
  padding-right: 8px;
}

.send-btn {
  border-radius: 20px;
  background: #1a7a3a;
  border: none;
  color: #fff;
  padding: 8px 20px;
}

.send-btn:hover {
  background: #2d9f5a;
}
</style>
