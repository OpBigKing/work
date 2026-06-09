<template>
  <div class="publish-page">
    <div class="publish-card">
      <h2 class="page-title">
        <el-icon><Edit /></el-icon>
        {{ isEdit ? '编辑帖子' : '发布新帖子' }}
      </h2>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="handlePublish"
      >
        <!-- 分类选择 -->
        <el-form-item label="选择分类" prop="category">
          <el-select 
            v-model="form.category" 
            placeholder="请选择帖子分类" 
            style="width: 100%;" 
            size="large"
          >
            <el-option
              v-for="cat in categoryOptions"
              :key="cat"
              :label="cat"
              :value="cat"
            />
          </el-select>
        </el-form-item>

        <!-- 标题 -->
        <el-form-item label="帖子标题" prop="title">
          <el-input
            v-model="form.title"
            placeholder="请输入标题（5-100字）"
            maxlength="100"
            show-word-limit
            size="large"
          />
        </el-form-item>

        <!-- 内容 -->
        <el-form-item label="帖子内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="12"
            placeholder="请输入帖子内容..."
            maxlength="10000"
            show-word-limit
          />
        </el-form-item>

        <!-- 图片上传 -->
        <el-form-item label="图片">
          <div class="image-upload">
            <div v-for="(img, index) in form.images" :key="index" class="image-preview">
              <img :src="img" />
              <div class="image-remove" @click="removeImage(index)">
                <el-icon><Close /></el-icon>
              </div>
            </div>
            <el-upload
              v-if="form.images.length < 9"
              class="image-uploader"
              :show-file-list="false"
              :auto-upload="true"
              :before-upload="beforeImageUpload"
              :http-request="handleImageUpload"
            >
              <el-icon class="upload-icon"><Plus /></el-icon>
            </el-upload>
          </div>
          <div class="upload-tip">最多上传9张图片</div>
        </el-form-item>

        <!-- 标签 -->
        <el-form-item label="标签">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="选择或输入标签（回车添加）"
            style="width: 100%;"
            size="large"
          >
            <el-option
              v-for="tag in commonTags"
              :key="tag"
              :label="tag"
              :value="tag"
            />
          </el-select>
        </el-form-item>

        <!-- 提交按钮 -->
        <el-form-item>
          <div class="form-actions">
            <el-button @click="$router.back()" size="large">取消</el-button>
            <el-button
              type="primary"
              native-type="submit"
              :loading="publishing"
              size="large"
            >
              <el-icon><Upload /></el-icon>
              {{ isEdit ? '保存修改' : '发布帖子' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage } from 'element-plus'
import { Plus, Close } from '@element-plus/icons-vue'
import { createPost, getPostDetail, updatePost } from '@/api/post'
import { uploadImage } from '@/api/upload'

const route = useRoute()
const router = useRouter()
const forumStore = useForumStore()

const formRef = ref(null)
const publishing = ref(false)

// 是否是编辑模式
const isEdit = computed(() => !!route.params.id)

// 分类选项（排除"全部"）
const categoryOptions = computed(() => 
  forumStore.categories.filter(c => c !== '全部')
)

// 常用标签
const commonTags = [
  '学习', '考试', '考研', '选课', '图书馆',
  '社团', '活动', '美食', '二手', '求助',
  '经验', '技术', '组队', '竞赛', '通知',
  '实习', '招聘', '讲座', '体育', '生活'
]

// 表单数据
const form = reactive({
  category: '',
  title: '',
  content: '',
  tags: [],
  images: []
})

// 验证规则
const rules = {
  category: [
    { required: true, message: '请选择分类', trigger: 'change' }
  ],
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { max: 100, message: '标题不超过100个字符', trigger: 'blur' }
  ],
  content: [
    { required: true, message: '请输入内容', trigger: 'blur' }
  ]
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
    form.images.push(res)
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error('图片上传失败')
  }
}

function removeImage(index) {
  form.images.splice(index, 1)
}

// ========== 编辑模式：加载帖子数据 ==========
onMounted(async () => {
  // 验证登录状态
  const token = localStorage.getItem('token')
  if (!token || token === 'undefined' || token === 'null') {
    ElMessage.warning('请先登录')
    router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }

  if (isEdit.value) {
    try {
      const res = await getPostDetail(route.params.id)
      const post = res.data || res
      
      if (post) {
        form.category = post.category || ''
        form.title = post.title || ''
        form.content = post.content || ''
        
        // 处理标签
        if (post.tags) {
          form.tags = Array.isArray(post.tags) 
            ? post.tags 
            : (typeof post.tags === 'string' ? JSON.parse(post.tags) : [])
        }

        // 验证是否是作者本人
        const currentUserId = forumStore.currentUser?.id
        const authorId = post.author?.id || post.userId
        if (currentUserId && authorId && currentUserId !== authorId) {
          ElMessage.error('只能编辑自己的帖子')
          router.push('/')
        }
      }
    } catch (error) {
      ElMessage.error('加载帖子失败')
      router.push('/')
    }
  }
})

// ========== 发布/更新帖子 ==========
async function handlePublish() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch {
    return
  }

  if (!forumStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push({ name: 'Login', query: { redirect: '/publish' } })
    return
  }

  publishing.value = true

  try {
    const data = {
      category: form.category,
      title: form.title,
      content: form.content,
      tags: form.tags,
      images: form.images,
      userId: forumStore.currentUser?.id,
      userName: forumStore.currentUser?.username || forumStore.currentUser?.name
    }
    console.log('当前用户信息:', forumStore.currentUser?.username)

    if (isEdit.value) {
      await updatePost(route.params.id, data)
      ElMessage.success('帖子已更新')
      router.push(`/post/${route.params.id}`)
    } else {
      // ========== 发布新帖子 ==========
      const result = await forumStore.createPost(data)
      console.log('📤 发布结果:', result)
      
      if (result && result.id) {
        ElMessage.success('发布成功')
        router.push('/')
      } else {
        ElMessage.success('发布成功')
        router.push('/')
      }
    }
  } catch (error) {
    console.error('操作失败:', error)
  } finally {
    publishing.value = false
  }
}
</script>

<style scoped>
.publish-page {
  max-width: 800px;
  margin: 0 auto;
}

.publish-card {
  background: #fff;
  border-radius: 12px;
  padding: 32px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 28px;
  color: #1a1a1a;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  width: 100%;
  padding-top: 10px;
}

:deep(.el-form-item__label) {
  font-weight: 600;
  color: #333;
}

.image-upload {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.image-preview {
  position: relative;
  width: 100px;
  height: 100px;
  border-radius: 8px;
  overflow: hidden;
}

.image-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.image-remove {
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

.image-uploader {
  width: 100px;
  height: 100px;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.image-uploader:hover {
  border-color: #1a7a3a;
}

.upload-icon {
  font-size: 24px;
  color: #999;
}

.upload-tip {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}
</style>