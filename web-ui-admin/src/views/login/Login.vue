<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { getCaptcha } from '@/api/auth'
import { ElMessage } from '@/utils/element-plus'
import { Key, Lock, User } from '@element-plus/icons-vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import type { FormInstance, FormRules } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const siteConfigStore = useSiteConfigStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const captchaImg = ref('')

const form = reactive({
  username: '',
  password: '',
  captcha: '',
  captchaKey: '',
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captcha: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
}

const siteShortName = computed(() => {
  const siteName = siteConfigStore.siteName?.trim()
  if (!siteName) return '管理'
  return siteName.length > 2 ? siteName.slice(0, 2) : siteName
})

const loginTitle = computed(() => siteConfigStore.siteName || '管理后台')

const loginSubtitle = computed(() => {
  const description = siteConfigStore.siteDescription?.trim()
  return description ? `${description} · 管理员登录入口` : '请输入账号信息后登录系统'
})

function resolveErrorMessage(err: unknown, fallback: string): string {
  if (err instanceof Error && err.message) return err.message
  if (typeof err === 'string' && err.trim()) return err
  return fallback
}

async function loadCaptcha() {
  try {
    const res = await getCaptcha()
    captchaImg.value = res.data.captchaImage
    form.captchaKey = res.data.captchaKey
  } catch {
    // 验证码失败不阻断页面，点击可重试
  }
}

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('欢迎回来')
    const redirect = (route.query.redirect as string) || '/dashboard'
    router.push(redirect)
  } catch (err: unknown) {
    ElMessage.error(resolveErrorMessage(err, '登录失败，请重试'))
    await loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadCaptcha()
  siteConfigStore.loadConfig()
})
</script>

<template>
  <div class="login-page">
    <div class="login-toolbar">
      <ThemeToggle compact />
    </div>

    <div class="login-card">
      <div class="login-header">
        <div class="login-logo" :class="{ 'login-logo--image': !!siteConfigStore.siteLogo }">
          <img
            v-if="siteConfigStore.siteLogo"
            :src="siteConfigStore.siteLogo"
            :alt="siteConfigStore.siteName"
            class="login-logo-image"
          />
          <span v-else>{{ siteShortName }}</span>
        </div>
        <h2>{{ loginTitle }}</h2>
        <p>{{ loginSubtitle }}</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名">
            <template #prefix>
              <el-icon class="prefix-icon"><User /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password>
            <template #prefix>
              <el-icon class="prefix-icon"><Lock /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="captcha">
          <div class="captcha-row">
            <el-input v-model="form.captcha" placeholder="验证码">
              <template #prefix>
                <el-icon class="prefix-icon"><Key /></el-icon>
              </template>
            </el-input>
            <img
              v-if="captchaImg"
              :src="captchaImg"
              alt="验证码"
              class="captcha-img"
              @click="loadCaptcha"
              title="点击刷新"
            />
            <div v-else class="captcha-placeholder" @click="loadCaptcha">点击获取</div>
          </div>
        </el-form-item>

        <el-form-item>
          <button
            type="button"
            class="login-btn"
            :class="{ loading }"
            :disabled="loading"
            @click="handleLogin"
          >
            {{ loading ? '正在登录...' : '进入管理后台' }}
          </button>
        </el-form-item>
      </el-form>

      <p class="login-footer">仅限管理员登录，与前台账号体系共享用户基础信息</p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(circle at top, rgba(37, 99, 235, 0.08), transparent 32%),
    linear-gradient(180deg, var(--surface-2) 0%, var(--page-bg) 100%);
  position: relative;
  overflow: hidden;
  padding: 20px;
}

.login-page::before {
  content: '';
  position: absolute;
  inset: 24px;
  border: 1px solid var(--border-color);
  border-radius: 24px;
  pointer-events: none;
}

.login-toolbar {
  position: absolute;
  top: 20px;
  right: 20px;
  z-index: 2;
}

.login-card {
  width: 420px;
  max-width: 100%;
  padding: 40px 36px 32px;
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 18px;
  box-shadow: var(--shadow-medium);
  position: relative;
  z-index: 1;
}

.login-header {
  text-align: center;
  margin-bottom: 36px;
}

.login-logo {
  width: 56px;
  height: 56px;
  margin: 0 auto 14px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: var(--brand-600);
  background: var(--brand-50);
  border: 1px solid var(--brand-200);
}

.login-logo--image {
  overflow: hidden;
  padding: 0;
  background: var(--surface-1);
}

.login-logo-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.login-header h2 {
  margin: 0;
  font-size: 26px;
  font-weight: 700;
  color: var(--text-primary);
}

.login-header p {
  margin-top: 8px;
  color: var(--text-muted);
  font-size: 14px;
}

.prefix-icon {
  color: var(--text-muted);
}

.captcha-row {
  width: 100%;
  display: flex;
  gap: 12px;
}

.captcha-row .el-input {
  flex: 1;
}

.captcha-img {
  width: 120px;
  height: 40px;
  border-radius: 10px;
  border: 1px solid var(--border-color);
  object-fit: cover;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.captcha-img:hover {
  border-color: var(--brand-200);
  box-shadow: var(--focus-ring);
}

.captcha-placeholder {
  width: 120px;
  height: 40px;
  border-radius: 10px;
  border: 1px solid var(--border-color);
  background: var(--surface-2);
  color: var(--text-muted);
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.login-btn {
  width: 100%;
  padding: 14px;
  border: none;
  border-radius: 10px;
  background: var(--brand-500);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
  transition: background-color 0.2s, transform 0.2s, box-shadow 0.2s;
}

.login-btn:hover {
  background: var(--brand-600);
  transform: translateY(-1px);
  box-shadow: var(--shadow-soft);
}

.login-btn:active {
  transform: translateY(0);
}

.login-btn.loading {
  opacity: 0.7;
  cursor: not-allowed;
}

.login-footer {
  margin-top: 20px;
  text-align: center;
  font-size: 12px;
  color: var(--text-muted);
}

@media (max-width: 576px) {
  .login-card {
    padding: 32px 20px 24px;
    border-radius: 16px;
  }

  .captcha-row {
    flex-direction: column;
  }

  .captcha-img,
  .captcha-placeholder {
    width: 100%;
  }
}
</style>
