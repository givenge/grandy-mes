<template>
  <main class="login-container">
    <section class="login-aside" aria-label="Grandy">
      <div class="login-brand">
        <span class="brand-symbol" aria-hidden="true">G</span>
        <strong>Grandy</strong>
      </div>
    </section>

    <section class="login-main">
      <div class="login-card">
        <h1 class="title">登录管理后台</h1>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          class="login-form"
          label-position="top"
          @keyup.enter="handleLogin"
        >
          <el-form-item label="用户名" prop="userName">
            <el-input
              v-model="loginForm.userName"
              size="large"
              autocomplete="username"
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              size="large"
              autocomplete="current-password"
              show-password
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              :loading="loading"
              class="login-button"
              @click="handleLogin"
            >
              登录
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </el-form-item>
        </el-form>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { login } from '@/api/user'
import { useUserStore } from '@/store/modules/user'
import type { UserLoginInput } from '@/types/user'

const router = useRouter()
const userStore = useUserStore()

const loginFormRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive<UserLoginInput>({
  userName: '',
  password: ''
})

const loginRules: FormRules = {
  userName: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  if (!loginFormRef.value) return
  
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await login(loginForm)
        // 注意：后端在响应头或cookie中返回token，这里需要从响应中提取
        // 由于后端使用Sa-Token，token可能在响应头中
        // 这里简化处理，假设登录成功后token已经在cookie中
        userStore.setToken('logged_in') // 临时标记，实际应从响应中获取
        await userStore.fetchUserInfo()
        ElMessage.success('登录成功')
        await router.push('/')
      } catch (error) {
        console.error('登录失败：', error)
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.login-container {
  display: grid;
  grid-template-columns: minmax(340px, 0.9fr) minmax(420px, 1.1fr);
  min-height: 100dvh;
  background: var(--color-background-surface);
}

.login-aside {
  position: relative;
  display: flex;
  align-items: flex-start;
  min-height: 100dvh;
  overflow: hidden;
  padding: clamp(30px, 5vw, 70px);
  border-right: 1px solid var(--color-border);
  background:
    radial-gradient(ellipse at 15% 100%, rgb(8 104 215 / 8%), transparent 52%),
    #edf2f6;
}

.login-aside::after {
  position: absolute;
  right: -120px;
  bottom: 16%;
  width: 340px;
  height: 340px;
  border: 1px solid rgb(8 104 215 / 12%);
  border-radius: 50%;
  box-shadow: 0 0 0 34px rgb(8 104 215 / 2%), 0 0 0 68px rgb(8 104 215 / 2%);
  content: "";
  pointer-events: none;
}

.login-brand {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--color-text-primary);
  font-size: 17px;
  font-weight: 680;
  letter-spacing: -0.035em;
}

.brand-symbol {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  border-radius: 12px;
  background: var(--color-accent-muted);
  color: var(--color-accent);
  font-size: 21px;
  font-weight: 750;
  letter-spacing: -0.06em;
}

.login-main {
  display: grid;
  min-height: 100dvh;
  place-items: center;
  padding: 42px;
  background: var(--color-background-surface);
}

.login-card {
  width: min(100%, 410px);
  padding: 0;
}

.title {
  margin: 0;
  color: var(--color-text-primary);
  font-size: 30px;
  font-weight: 680;
  letter-spacing: -0.045em;
  line-height: 1.2;
}

.login-form {
  margin-top: 29px;
}

:deep(.el-form-item) {
  margin-bottom: 21px;
}

:deep(.el-form-item__label) {
  padding-bottom: 7px;
  color: var(--color-text-primary);
  font-size: 13px;
  font-weight: 580;
}

.login-button {
  width: 100%;
  height: 46px;
  margin-top: 4px;
  font-size: 15px;
  font-weight: 620;
}

.login-button :deep(.el-icon) {
  margin-left: 6px;
}

@media (max-width: 760px) {
  .login-container {
    grid-template-columns: minmax(0, 0.82fr) minmax(360px, 1fr);
  }

  .login-aside {
    padding: 24px 30px;
    min-height: auto;
  }

  .login-main {
    padding: 30px;
  }
}

@media (max-width: 640px) {
  .login-container {
    grid-template-columns: 1fr;
  }

  .login-aside {
    min-height: auto;
    padding: 20px 24px;
    border-right: 0;
    border-bottom: 1px solid var(--color-border);
  }

  .login-main {
    min-height: calc(100dvh - 81px);
    padding: 28px 24px 42px;
  }
}
</style>
