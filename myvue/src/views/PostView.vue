<template>
  <div class="post-detail-page">
    <!-- 加载状态 -->
    <el-skeleton :rows="8" animated v-if="loading" />

    <!-- 帖子不存在 -->
    <el-result
      v-else-if="!post && !loading"
      icon="warning"
      title="帖子不存在"
      sub-title="该帖子已被删除或链接无效"
    >
      <template #extra>
        <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
      </template>
    </el-result>

    <!-- 帖子内容 -->
    <template v-else>
      <el-breadcrumb separator="/" class="breadcrumb">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>{{ post.category }}</el-breadcrumb-item>
        <el-breadcrumb-item>帖子详情</el-breadcrumb-item>
      </el-breadcrumb>

      <!-- 帖子主体卡片 -->
      <div class="post-detail-card">
        <!-- 标题 -->
        <div class="post-header">
          <span v-if="post.pinned || post.isPinned" class="pin-badge">
            <el-icon><Top /></el-icon> 置顶
          </span>
          <h1 class="post-title">{{ post.title }}</h1>
        </div>

        <!-- 标签 -->
        <div class="post-tags" v-if="parsedTags.length > 0">
          <el-tag v-for="tag in parsedTags" :key="tag" size="small" type="info">{{ tag }}</el-tag>
        </div>

        <!-- 作者信息 -->
        <div class="author-info" @click="goToUserProfile(post.author?.id || post.userId)">
          <el-avatar :size="44" :src="post.author?.avatar" class="clickable-avatar">
            <el-icon><UserFilled /></el-icon>
          </el-avatar>
          <div class="author-detail">
            <span class="author-name clickable">{{ post.userName || post.author?.username || post.author?.name }}</span>
            <el-tag v-if="post.author?.level" size="small" type="success" class="author-level">Lv.{{ post.author?.level }}</el-tag>
            <span class="post-time">
              发布于 {{ formatTime(post.createdAt || post.createTime) }}
              <span v-if="post.updatedAt && post.updatedAt !== post.createdAt">
                · 更新于 {{ formatTime(post.updatedAt) }}
              </span>
            </span>
          </div>
        </div>

        <!-- 内容 -->
        <div class="post-content" v-html="renderedContent"></div>

        <!-- 图片 -->
        <div v-if="post.imagesList && post.imagesList.length > 0" class="post-images">
          <img
            v-for="(img, index) in post.imagesList"
            :key="index"
            :src="img"
            class="post-image"
            @click="previewImage(img)"
          />
        </div>

        <!-- 操作按钮 -->
        <div class="post-actions">
          <el-button
            :type="post.isLiked || post.liked ? 'warning' : 'default'"
            @click="handleLike"
            :loading="liking"
            round
          >
            <el-icon><StarFilled v-if="post.isLiked || post.liked" /><Star v-else /></el-icon>
            {{ (post.isLiked || post.liked) ? '已点赞' : '点赞' }} {{ post.likes || post.likeCount || 0 }}
          </el-button>
          <el-button round @click="scrollToComment">
            <el-icon><ChatDotRound /></el-icon> 评论 {{ comments.length }}
          </el-button>
          <el-button round @click="handleShare">
            <el-icon><Share /></el-icon> 分享
          </el-button>
          <el-button
            v-if="isAuthor"
            round
            type="primary"
            @click="$router.push(`/edit/${post.id}`)"
          >
            <el-icon><Edit /></el-icon> 编辑
          </el-button>
          <el-button
            v-if="isAuthor"
            round
            type="success"
            :loading="aiReplying"
            :disabled="post.aiReplied"
            @click="handleAIReply"
          >
            <el-icon><MagicStick /></el-icon> {{ post.aiReplied ? '已使用AI回复' : '没人回复？让AI来！' }}
          </el-button>
        </div>
      </div>

      <!-- 评论区 -->
      <div class="comment-section" ref="commentSectionRef">
        <h3 class="section-title">
          <el-icon><ChatLineSquare /></el-icon> 评论 ({{ comments.length }})
        </h3>

        <!-- 发表评论 -->
        <div class="comment-input-wrapper" v-if="forumStore.isLoggedIn">
          <el-input
            v-model="commentText"
            type="textarea"
            :rows="3"
            placeholder="写下你的评论..."
            maxlength="500"
            show-word-limit
          />
          <div class="comment-tools">
            <el-upload
              class="comment-image-upload"
              :show-file-list="false"
              :auto-upload="true"
              :before-upload="beforeCommentImageUpload"
              :http-request="handleCommentImageUpload"
            >
              <el-button type="primary" link>
                <el-icon><Picture /></el-icon> 添加图片
              </el-button>
            </el-upload>
            <el-button
              type="primary"
              @click="submitComment"
              :disabled="(!commentText.trim() && !commentImage) || submitting"
              :loading="submitting"
            >
              发表评论
            </el-button>
          </div>
          <div v-if="commentImage" class="comment-image-preview">
            <img :src="commentImage" />
            <div class="comment-image-remove" @click="commentImage = ''">
              <el-icon><Close /></el-icon>
            </div>
          </div>
        </div>
        <div class="comment-login-hint" v-else>
          <p>登录后才能发表评论</p>
          <el-button type="primary" @click="$router.push('/login')">立即登录</el-button>
        </div>

        <!-- 评论列表 -->
        <div class="comment-list" v-if="comments.length > 0">
          <div v-for="comment in comments" :key="comment.id" class="comment-item">
            <el-avatar :size="36" :src="comment.author?.avatar" class="clickable-avatar" @click="goToUserProfile(comment.author?.id || comment.userId)">
              <el-icon><UserFilled /></el-icon>
            </el-avatar>
            <div class="comment-body">
              <div class="comment-header">
                <span class="comment-author clickable" @click="goToUserProfile(comment.author?.id || comment.userId)">{{ comment.userName || comment.author?.username || comment.author?.name }}</span>
                <el-tag v-if="comment.author?.level" size="small" type="success" class="comment-level">Lv.{{ comment.author?.level }}</el-tag>
                <span class="comment-time">{{ formatTime(comment.createdAt || comment.createTime) }}</span>
              </div>
              <p class="comment-content">{{ comment.content }}</p>
              <img v-if="comment.image" :src="comment.image" class="comment-image" @click="previewImage(comment.image)" />
              <div class="comment-actions">
                <span 
                  @click="handleLikeComment(comment)" 
                  :class="{ 'liked': comment.isLiked, 'liking': likingComment === comment.id }"
                >
                  <el-icon><StarFilled v-if="comment.isLiked" /><Star v-else /></el-icon> 
                  {{ comment.likes || comment.likeCount || 0 }}
                </span>
                <span @click="handleReply(comment)">回复</span>
              </div>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无评论，快来抢沙发吧" />
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage } from 'element-plus'
import { Picture, Close, Star, StarFilled, MagicStick } from '@element-plus/icons-vue'
import { getPostDetail as fetchPostDetailApi } from '@/api/post'
import { getCommentList, createComment, likeComment } from '@/api/comment'
import { aiReply } from '@/api/ai'
import { uploadImage } from '@/api/upload'


const route = useRoute()
const router = useRouter()
const forumStore = useForumStore()

const post = ref(null)
const comments = ref([])
const commentText = ref('')
const commentImage = ref('')
const loading = ref(true)
const liking = ref(false)
const aiReplying = ref(false)
const likingComment = ref(null)
const submitting = ref(false)
const commentSectionRef = ref(null)

// 计算属性
const parsedTags = computed(() => {
  if (!post.value?.tags) return []
  const tags = post.value.tags
  if (Array.isArray(tags)) return tags
  if (typeof tags === 'string') {
    try { return JSON.parse(tags) } catch { return tags.split(',').map(t => t.trim()).filter(Boolean) }
  }
  return []
})

const renderedContent = computed(() => {
  if (!post.value?.content) return ''
  // 简单渲染：将换行转为 <br>
  return post.value.content.replace(/\n/g, '<br>')
})

const isAuthor = computed(() => {
  if (!forumStore.isLoggedIn || !post.value) return false
  const userId = forumStore.currentUser?.id
  const authorId = post.value.userId || post.value.author?.id || post.value.author?.userId
  return Number(userId) === Number(authorId)
})

// 工具函数
function formatTime(time) {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`
  return date.toLocaleDateString('zh-CN')
}

function previewImage(url) {
  window.open(url, '_blank')
}

// 加载帖子详情
async function loadPostDetail() {
  loading.value = true
  const postId = Number(route.params.id)
  
  try {
    // 每次都从后端加载最新数据
    const res = await fetchPostDetailApi(postId)
    let foundPost = res.data || res
    
    if (foundPost) {
      post.value = foundPost
      console.log('🌐 从后端加载')
    } else {
      post.value = null
    }
  } catch (error) {
    // 加载失败，设置为 null
    post.value = null
  } finally {
    loading.value = false
  }
}

// 加载评论
async function loadComments() {
  try {
    const res = await getCommentList(route.params.id)
    comments.value = Array.isArray(res) ? res : (res.records || res.content || [])
  } catch (error) {
    comments.value = []
  }
}

// AI回复帖子
async function handleAIReply() {
  if (aiReplying.value) return
  if (post.value.aiReplied) {
    ElMessage.warning('每个帖子只能使用一次AI回复')
    return
  }
  aiReplying.value = true
  try {
    await aiReply(post.value.id)
    post.value.aiReplied = 1
    ElMessage.success('AI已回复')
    await loadComments()
  } catch (error) {
    ElMessage.error('AI回复失败')
  } finally {
    aiReplying.value = false
  }
}

// 点赞帖子
async function handleLike() {
  if (!forumStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  if (liking.value) return
  liking.value = true
  try {
    const isCurrentlyLiked = post.value.isLiked || post.value.liked
    if (isCurrentlyLiked) {
      // 取消点赞 - 本地更新
      post.value.isLiked = false
      post.value.likes = Math.max(0, (post.value.likes || post.value.likeCount || 0) - 1)
      ElMessage.success('取消点赞')
    } else {
      // 点赞 - 调用API
      const result = await forumStore.toggleLike(post.value.id)
      if (result) {
        post.value.isLiked = true
        post.value.likes = result.likes
      }
    }
  } finally {
    liking.value = false
  }
}

// 发表评论
async function submitComment() {
  if (!commentText.value.trim() && !commentImage.value) return

  if (!forumStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  
  submitting.value = true
  try {
    await createComment(post.value.id, { 
      content: commentText.value.trim(),
      image: commentImage.value,
      userId: forumStore.currentUser?.id,
      userName: forumStore.currentUser?.username || forumStore.currentUser?.name
    })
    console.log('当前用户信息:', forumStore.currentUser?.userId)
    commentText.value = ''
    commentImage.value = ''
    ElMessage.success('评论发表成功')
    await loadComments()
  } catch (error) {
    // 错误已在拦截器中处理
  } finally {
    submitting.value = false
  }
}

// 评论图片上传
function beforeCommentImageUpload(file) {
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

async function handleCommentImageUpload(options) {
  const { file } = options
  const formData = new FormData()
  formData.append('file', file)
  try {
    const res = await uploadImage(formData)
    commentImage.value = res
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error('图片上传失败')
  }
}

// 点赞评论
async function handleLikeComment(comment) {
  if (!forumStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  if (likingComment.value === comment.id) return
  
  likingComment.value = comment.id
  try {
    if (comment.isLiked) {
      // 取消点赞
      comment.likes = Math.max(0, (comment.likes || comment.likeCount || 0) - 1)
      comment.isLiked = false
      ElMessage.success('取消点赞')
    } else {
      // 点赞
      await likeComment(comment.id)
      comment.likes = (comment.likes || comment.likeCount || 0) + 1
      comment.isLiked = true
      ElMessage.success('点赞成功')
    }
  } catch (error) {
    // 错误处理
  } finally {
    likingComment.value = null
  }
}

// 回复评论
function handleReply(comment) {
  const username = comment.userName || comment.author?.username || comment.author?.name || '用户'
  commentText.value = `@${username} `
  scrollToComment()
}

// 滚动到评论区
function scrollToComment() {
  nextTick(() => {
    commentSectionRef.value?.scrollIntoView({ behavior: 'smooth' })
  })
}

// 分享
function handleShare() {
  const url = window.location.href
  navigator.clipboard.writeText(url).then(() => {
    ElMessage.success('链接已复制到剪贴板')
  }).catch(() => {
    ElMessage.info('分享链接：' + url)
  })
}

// 跳转到用户主页
function goToUserProfile(userId) {
  if (userId) {
    router.push({ path: '/user-profile', query: { id: userId } })
  }
}

// 初始化
onMounted(async () => {
  await loadPostDetail()
  if (post.value) {
    await loadComments()
  }
})
</script>

<style lang="scss" scoped>
.post-detail-page {
  max-width: 800px;
  margin: 0 auto;

  .breadcrumb {
    margin-bottom: 16px;
  }

  .post-detail-card {
    background: #fff;
    border-radius: 12px;
    padding: 28px 32px;
    box-shadow: 0 1px 3px rgba(0,0,0,0.05);
    margin-bottom: 20px;

    .post-header {
      display: flex;
      align-items: center;
      gap: 10px;
      margin-bottom: 12px;

      .pin-badge {
        background: #e6f7ff;
        color: #1890ff;
        padding: 4px 12px;
        border-radius: 4px;
        font-size: 12px;
        display: inline-flex;
        align-items: center;
        gap: 4px;
        flex-shrink: 0;
      }

      .post-title {
        font-size: 24px;
        font-weight: 700;
        color: #1a1a1a;
      }
    }

    .post-tags {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
      margin-bottom: 16px;
    }

    .author-info {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 16px 0;
      border-bottom: 1px solid #f0f0f0;
      margin-bottom: 20px;

      .author-detail {
        display: flex;
        flex-direction: column;

        .author-name {
          font-weight: 600;
          font-size: 14px;
        }
        .author-level {
          margin-left: 6px;
        }
        .post-time {
          font-size: 12px;
          color: #999;
        }
      }
    }

    .clickable {
      cursor: pointer;
      &:hover {
        color: #1a7a3a;
      }
    }

    .clickable-avatar {
      cursor: pointer;
      &:hover {
        opacity: 0.8;
      }
    }

    .post-content {
      font-size: 15px;
      line-height: 1.8;
      color: #333;
      margin: 20px 0;
      word-break: break-word;
    }

    .post-actions {
      display: flex;
      gap: 10px;
      padding-top: 20px;
      border-top: 1px solid #f0f0f0;
      flex-wrap: wrap;
    }

    .post-images {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      margin-top: 16px;
    }

    .post-image {
      max-width: 300px;
      max-height: 300px;
      border-radius: 8px;
      cursor: pointer;
      object-fit: contain;
    }
  }

  .comment-section {
    background: #fff;
    border-radius: 12px;
    padding: 24px 32px;
    box-shadow: 0 1px 3px rgba(0,0,0,0.05);

    .section-title {
      font-size: 17px;
      font-weight: 600;
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 20px;
    }

    .comment-input-wrapper {
      margin-bottom: 24px;
    }

    .comment-tools {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: 10px;
    }

    .comment-image-upload {
      display: inline-block;
    }

    .comment-image-preview {
      position: relative;
      display: inline-block;
      margin-top: 10px;
    }

    .comment-image-preview img {
      width: 100px;
      height: 100px;
      object-fit: cover;
      border-radius: 8px;
    }

    .comment-image-remove {
      position: absolute;
      top: -6px;
      right: -6px;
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

    .comment-login-hint {
      text-align: center;
      padding: 24px;
      background: #fafafa;
      border-radius: 8px;
      margin-bottom: 24px;
      p { color: #999; margin-bottom: 12px; }
    }

    .comment-list {
      .comment-item {
        display: flex;
        gap: 12px;
        padding: 16px 0;
        border-bottom: 1px solid #f5f5f5;

        &:last-child { border-bottom: none; }

        .comment-body {
          flex: 1;
          .comment-header {
            display: flex;
            align-items: center;
            gap: 10px;
            margin-bottom: 6px;
            .comment-author { 
              font-weight: 600; 
              font-size: 13px; 
              &.clickable {
                cursor: pointer;
                &:hover {
                  color: #1a7a3a;
                }
              }
            }
            .comment-time { font-size: 12px; color: #999; }
            .comment-level { margin-left: 6px; }
          }
          .comment-content {
            font-size: 14px;
            color: #333;
            line-height: 1.6;
          }
          .comment-image {
            max-width: 200px;
            max-height: 200px;
            border-radius: 8px;
            margin-top: 8px;
            cursor: pointer;
          }
          .comment-actions {
            display: flex;
            gap: 16px;
            margin-top: 8px;
            font-size: 12px;
            color: #999;
            span {
              cursor: pointer;
              display: flex;
              align-items: center;
              gap: 4px;
              &:hover { color: #1a7a3a; }
              &.liked {
                color: #e6a23c;
              }
              &.liking {
                opacity: 0.6;
              }
            }
          }
        }
      }
    }
  }
}
</style>