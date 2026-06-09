<template>
  <div class="profile-page">
    <div class="profile-card">
      <!-- 头像区域 -->
      <div class="avatar-section">
        <el-upload
          class="avatar-uploader"
          :action="uploadUrl"
          :headers="uploadHeaders"
          :show-file-list="false"
          :on-success="handleAvatarSuccess"
          :on-error="handleAvatarError"
          :before-upload="beforeAvatarUpload"
        >
          <el-avatar :size="120" :src="userInfo.avatar">
            <el-icon :size="60"><UserFilled /></el-icon>
          </el-avatar>
          <div class="avatar-hover">
            <el-icon><Camera /></el-icon>
            <span>更换头像</span>
          </div>
        </el-upload>
        <h2 class="username">{{ userInfo.username }}</h2>
        <p class="user-level" v-if="userInfo.level">等级 Lv.{{ userInfo.level }}</p>
      </div>

      <!-- 用户信息 -->
      <div class="info-section">
        <el-form label-width="80px" :model="userInfo" class="info-form">
          <el-form-item label="用户名">
            <el-input v-model="userInfo.username" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="年级">
            <el-select v-model="userInfo.grade" placeholder="请选择年级">
              <el-option label="大一" value="大一" />
              <el-option label="大二" value="大二" />
              <el-option label="大三" value="大三" />
              <el-option label="大四" value="大四" />
              <el-option label="研一" value="研一" />
              <el-option label="研二" value="研二" />
              <el-option label="研三" value="研三" />
              <el-option label="博士" value="博士" />
              <el-option label="博士后" value="博士后" />
            </el-select>
          </el-form-item>
          <el-form-item label="性别">
            <el-radio-group v-model="userInfo.gender">
              <el-radio label="男">男</el-radio>
              <el-radio label="女">女</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="userInfo.email" placeholder="请输入邮箱" />
          </el-form-item>
          <el-form-item label="个人简介">
            <el-input
              v-model="userInfo.bio"
              type="textarea"
              :rows="3"
              placeholder="介绍一下自己吧~"
              maxlength="200"
              show-word-limit
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSave" :loading="saving">
              保存修改
            </el-button>
            <el-button @click="showPasswordDialog = true">修改密码</el-button>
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

    <!-- 修改密码对话框 -->
    <el-dialog v-model="showPasswordDialog" title="修改密码" width="400px">
      <el-form :model="passwordForm" label-width="80px">
        <el-form-item label="原密码">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPasswordDialog = false">取消</el-button>
        <el-button type="primary" @click="handleChangePassword" :loading="changingPassword">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage } from 'element-plus'
import { getUserInfo, updateUserInfo, updatePassword } from '@/api/user'
import { getUserPosts } from '@/api/post'
import { getUserComments } from '@/api/comment'

const router = useRouter()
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

const saving = ref(false)
const showPasswordDialog = ref(false)
const changingPassword = ref(false)
const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const uploadUrl = '/api/upload/avatar'
const uploadHeaders = {
  Authorization: `Bearer ${localStorage.getItem('token')}`
}

// 加载用户信息
async function loadUserInfo() {
  try {
    const res = await getUserInfo()
    const data = res.data || res
    if (data) {
      userInfo.value = { ...userInfo.value, ...data }
      // 从 store 获取当前用户信息
      if (forumStore.currentUser) {
        userInfo.value.id = forumStore.currentUser.id
      }
    }
  } catch (error) {
    // 使用本地存储的信息
    if (forumStore.currentUser) {
      userInfo.value = { ...userInfo.value, ...forumStore.currentUser }
    }
  }
}

// 加载用户统计数据
async function loadStats() {
  try {
    // 获取帖子数量
    const postsRes = await getUserPosts(userInfo.value.id || forumStore.currentUser?.id)
    const posts = Array.isArray(postsRes) ? postsRes : (postsRes.records || postsRes.content || [])
    stats.postCount = posts.length

    // 统计获赞数
    stats.likeCount = posts.reduce((sum, p) => sum + (p.likeCount || p.likes || 0), 0)

    // 获取评论数量
    try {
      const commentsRes = await getUserComments(userInfo.value.id || forumStore.currentUser?.id)
      const comments = Array.isArray(commentsRes) ? commentsRes : (commentsRes.records || commentsRes.content || [])
      stats.commentCount = comments.length
    } catch (e) {
      stats.commentCount = 0
    }
  } catch (error) {
    console.error('加载统计失败:', error)
  }
}

// 保存用户信息
async function handleSave() {
  if (!userInfo.value.username || userInfo.value.username.trim().length < 2) {
    ElMessage.error('用户名至少需要2个字符')
    return
  }
  
  saving.value = true
  try {
    await updateUserInfo({
      username: userInfo.value.username,
      grade: userInfo.value.grade,
      gender: userInfo.value.gender,
      email: userInfo.value.email,
      bio: userInfo.value.bio
    })
    // 更新本地存储
    forumStore.currentUser = { ...forumStore.currentUser, ...userInfo.value }
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    ElMessage.success('保存成功')
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// 修改密码
async function handleChangePassword() {
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword || !passwordForm.value.confirmPassword) {
    ElMessage.error('请填写完整信息')
    return
  }
  
  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    ElMessage.error('两次输入的密码不一致')
    return
  }
  
  if (passwordForm.value.newPassword.length < 6 || passwordForm.value.newPassword.length > 20) {
    ElMessage.error('新密码长度需在6-20个字符之间')
    return
  }
  
  changingPassword.value = true
  try {
    await updatePassword({
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword
    })
    ElMessage.success('密码修改成功')
    showPasswordDialog.value = false
    passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
  } catch (error) {
    ElMessage.error(error.message || '密码修改失败')
  } finally {
    changingPassword.value = false
  }
}

// 头像上传成功
function handleAvatarSuccess(res) {
  userInfo.value.avatar = res.url || res.data?.url
  forumStore.currentUser.avatar = userInfo.value.avatar
  localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  ElMessage.success('头像更新成功')
  window.location.reload()
}

// 头像上传失败
function handleAvatarError() {
  ElMessage.error('头像上传失败')
}

// 上传前检查
function beforeAvatarUpload(file) {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过 2MB')
    return false
  }
  return true
}

onMounted(async () => {
  await loadUserInfo()
  loadStats()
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

.avatar-uploader {
  position: relative;
  display: inline-block;
  cursor: pointer;
}

.avatar-uploader :deep(.el-avatar) {
  border: 3px solid #f0f0f0;
}

.avatar-hover {
  position: absolute;
  top: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #fff;
  opacity: 0;
  transition: opacity 0.3s;
}

.avatar-uploader:hover .avatar-hover {
  opacity: 1;
}

.avatar-hover .el-icon {
  font-size: 28px;
}

.avatar-hover span {
  font-size: 12px;
  margin-top: 4px;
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
