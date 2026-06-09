<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <el-icon :size="48" color="#1a7a3a"><School /></el-icon>
        <h2>{{ isRegister ? '注册账号' : '欢迎回来' }}</h2>
        <p>{{ isRegister ? '加入校园论坛' : '登录校园论坛' }}</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="handleSubmit"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            :prefix-icon="User"
            size="large"
          />
        </el-form-item>

        <el-form-item v-if="isRegister" label="邮箱" prop="email">
          <el-input
            v-model="form.email"
            placeholder="请输入邮箱"
            :prefix-icon="Message"
            size="large"
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            :prefix-icon="Lock"
            size="large"
            show-password
          />
        </el-form-item>

        <el-form-item v-if="isRegister" label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            :prefix-icon="Lock"
            size="large"
            show-password
          />
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            native-type="submit"
            :loading="loading"
            size="large"
            style="width: 100%;"
          >
            {{ isRegister ? '注册' : '登录' }}
          </el-button>
        </el-form-item>
      </el-form>

      <div class="login-footer">
        <span>{{ isRegister ? '已有账号？' : '还没有账号？' }}</span>
        <el-button type="primary" link @click="toggleMode">
          {{ isRegister ? '立即登录' : '立即注册' }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useForumStore } from '@/store'
import { ElMessage } from 'element-plus'
import { User, Lock, Message } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const forumStore = useForumStore()

const formRef = ref(null)
const loading = ref(false)

const isRegister = computed(() => route.name === 'Register')

const form = reactive({
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})

const rules = computed(() => {
  const baseRules = {
    username: [
      { required: true, message: '请输入用户名', trigger: 'blur' },
      { max: 10, message: '用户名不超过10个字符', trigger: 'blur' }
    ],
    password: [
      { required: true, message: '请输入密码', trigger: 'blur' },
      { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' }
    ]
  }

  if (isRegister.value) {
    return {
      ...baseRules,
      email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
      ],
      confirmPassword: [
        { required: true, message: '请再次输入密码', trigger: 'blur' },
        {
          validator: (rule, value, callback) => {
            if (value !== form.password) {
              callback(new Error('两次输入的密码不一致'))
            } else {
              callback()
            }
          },
          trigger: 'blur'
        }
      ]
    }
  }
  return baseRules
})

function toggleMode() {
  form.username = ''
  form.email = ''
  form.password = ''
  form.confirmPassword = ''
  router.push({ name: isRegister.value ? 'Login' : 'Register' })
}

async function handleSubmit() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true

  try {
    if (isRegister.value) {
      const success = await forumStore.register({
        username: form.username,
        email: form.email,
        password: form.password
      })
      if (success) {
        ElMessage.success('注册成功，请登录')
        toggleMode()
      }
    } else {
      // ========== 登录 ==========
      const success = await forumStore.login(form.username, form.password)
      
      if (success) {
  console.log('✅ 登录成功，store.isLoggedIn =', forumStore.isLoggedIn)
  
  ElMessage.success('登录成功')
  
  // 获取跳转目标
  const redirect = route.query.redirect || '/'
  console.log('🔄 跳转到:', redirect)
  
  // 跳转
  router.push(redirect)
}
    }
  } catch (error) {
    console.error('❌ 操作失败:', error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: calc(100vh - 200px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
}

.login-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 16px;
  padding: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.login-header h2 {
  margin-top: 12px;
  font-size: 24px;
  color: #1a1a1a;
}

.login-header p {
  margin-top: 6px;
  color: #999;
  font-size: 14px;
}

.login-footer {
  text-align: center;
  margin-top: 8px;
  font-size: 14px;
  color: #666;
}
</style>