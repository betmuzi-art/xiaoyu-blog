<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { getCaptcha } from '@/api/auth'
import { ElMessage } from '@/utils/element-plus'
import { ArrowRight, Key, Lock, Refresh, User } from '@element-plus/icons-vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import type { FormInstance, FormRules } from 'element-plus'

type FocusField = 'username' | 'password' | 'captcha' | null
type MascotMood = 'idle' | 'curious' | 'shy' | 'thinking' | 'error' | 'success'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const siteConfigStore = useSiteConfigStore()
const formRef = ref<FormInstance>()
const cardRef = ref<HTMLElement>()
const mascotRef = ref<HTMLElement>()
const loading = ref(false)
const captchaImg = ref('')
const captchaLoading = ref(false)
const focusedField = ref<FocusField>(null)
const feedbackMood = ref<'error' | 'success' | null>(null)

const currentYear = new Date().getFullYear()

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

const brandFeatures = [
  { title: '内容管理', description: '文章 · 专栏 · 审核' },
  { title: '社区运营', description: '评论 · 说说 · 弹幕' },
  { title: '数据洞察', description: '看板 · 趋势 · 排行' },
  { title: '权限安全', description: '角色 · 审计 · 日志' },
]

const siteShortName = computed(() => {
  const siteName = siteConfigStore.siteName?.trim()
  if (!siteName) return '管理'
  return siteName.length > 2 ? siteName.slice(0, 2) : siteName
})

const loginTitle = computed(() => siteConfigStore.siteName || '管理后台')

const brandDescription = computed(() => {
  const description = siteConfigStore.siteDescription?.trim()
  return description || '博客内容 · 社区互动 · 相册系统 · 即时通讯'
})

const mascotMood = computed<MascotMood>(() => {
  if (feedbackMood.value) return feedbackMood.value
  if (loading.value) return 'thinking'
  if (focusedField.value === 'password') return 'shy'
  if (focusedField.value) return 'curious'
  return 'idle'
})

const mascotLine = computed(() => {
  if (feedbackMood.value === 'error') return '哎呀，好像不太对'
  if (feedbackMood.value === 'success') return '欢迎回来！'
  if (loading.value) return '正在核对身份…'
  if (focusedField.value === 'password') return '我不看我不看'
  if (focusedField.value === 'username') return '慢慢来，不着急'
  if (focusedField.value === 'captcha') return '这串字符有点难认…'
  return '今天也要好好运营哦'
})

function resolveErrorMessage(err: unknown, fallback: string): string {
  if (err instanceof Error && err.message) return err.message
  if (typeof err === 'string' && err.trim()) return err
  return fallback
}

async function loadCaptcha() {
  if (captchaLoading.value) return
  captchaLoading.value = true
  try {
    const res = await getCaptcha()
    captchaImg.value = res.data.captchaImage
    form.captchaKey = res.data.captchaKey
  } catch {
    // 验证码失败不阻断页面，点击可重试
  } finally {
    captchaLoading.value = false
  }
}

function refreshCaptcha() {
  form.captcha = ''
  loadCaptcha()
}

let feedbackTimer: number | undefined
let shakeAnimation: Animation | undefined

function triggerError(message: string) {
  ElMessage.error(message)
  feedbackMood.value = 'error'

  const card = cardRef.value
  if (card) {
    shakeAnimation?.cancel()
    shakeAnimation = card.animate(
      [
        { transform: 'translateX(0)' },
        { transform: 'translateX(-6px)' },
        { transform: 'translateX(6px)' },
        { transform: 'translateX(-4px)' },
        { transform: 'translateX(4px)' },
        { transform: 'translateX(0)' },
      ],
      { duration: 460, easing: 'ease-in-out' },
    )
  }

  window.clearTimeout(feedbackTimer)
  feedbackTimer = window.setTimeout(() => {
    if (feedbackMood.value === 'error') feedbackMood.value = null
  }, 2600)

  refreshCaptcha()
}

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login(form)
    feedbackMood.value = 'success'
    ElMessage.success('欢迎回来')
    await new Promise((resolve) => setTimeout(resolve, 420))
    const redirect = (route.query.redirect as string) || '/dashboard'
    router.push(redirect)
  } catch (err: unknown) {
    triggerError(resolveErrorMessage(err, '登录失败，请重试'))
  } finally {
    loading.value = false
  }
}

let eyeFrame = 0
let pointerX = 0
let pointerY = 0

function handlePointerMove(event: MouseEvent) {
  pointerX = event.clientX
  pointerY = event.clientY
  if (eyeFrame) return
  eyeFrame = window.requestAnimationFrame(() => {
    eyeFrame = 0
    const mascot = mascotRef.value
    if (!mascot) return
    const rect = mascot.getBoundingClientRect()
    if (!rect.width) return
    const centerX = rect.left + rect.width / 2
    const centerY = rect.top + rect.height * 0.45
    const offsetX = Math.max(-3.6, Math.min(3.6, (pointerX - centerX) / 55))
    const offsetY = Math.max(-2.6, Math.min(2.6, (pointerY - centerY) / 70))
    mascot.style.setProperty('--pupil-x', `${offsetX}px`)
    mascot.style.setProperty('--pupil-y', `${offsetY}px`)
  })
}

onMounted(() => {
  loadCaptcha()
  siteConfigStore.loadConfig()
  window.addEventListener('mousemove', handlePointerMove, { passive: true })
})

onBeforeUnmount(() => {
  window.removeEventListener('mousemove', handlePointerMove)
  window.clearTimeout(feedbackTimer)
  shakeAnimation?.cancel()
  if (eyeFrame) window.cancelAnimationFrame(eyeFrame)
})
</script>

<template>
  <div class="login-page">
    <div class="scene" aria-hidden="true">
      <span class="blob blob-a"></span>
      <span class="blob blob-b"></span>
      <span class="blob blob-c"></span>
      <span class="scene-grid"></span>
      <span class="scene-rings"></span>
      <span class="scene-noise"></span>
    </div>

    <header class="topbar">
      <div class="brand">
        <div class="brand-mark" :class="{ 'has-image': !!siteConfigStore.siteLogo }">
          <img
            v-if="siteConfigStore.siteLogo"
            :src="siteConfigStore.siteLogo"
            :alt="siteConfigStore.siteName"
          />
          <span v-else>{{ siteShortName }}</span>
        </div>
        <div class="brand-text">
          <strong>{{ loginTitle }}</strong>
          <span>ADMIN CONSOLE</span>
        </div>
      </div>
      <ThemeToggle compact />
    </header>

    <main class="content">
      <section class="hero">
        <p class="hero-eyebrow"><span class="status-dot"></span>管理控制台 · 安全登录</p>
        <h1>安心创作<br /><em>从容运营</em></h1>
        <p class="hero-desc">{{ brandDescription }}</p>

        <ol class="feature-list">
          <li v-for="(feature, index) in brandFeatures" :key="feature.title" :style="{ '--i': index }">
            <span class="feature-index">{{ String(index + 1).padStart(2, '0') }}</span>
            <strong>{{ feature.title }}</strong>
            <span class="feature-desc">{{ feature.description }}</span>
          </li>
        </ol>
      </section>

      <section class="stage">
        <div ref="mascotRef" class="mascot" aria-hidden="true">
          <div class="mascot-bubble">
            <Transition name="bubble" mode="out-in">
              <span :key="mascotLine">{{ mascotLine }}</span>
            </Transition>
          </div>

          <svg class="mascot-svg" :class="`mood-${mascotMood}`" viewBox="0 0 120 124">
            <defs>
              <linearGradient id="mascotBody" x1="26" y1="16" x2="96" y2="112" gradientUnits="userSpaceOnUse">
                <stop offset="0" stop-color="#7dd3fc" />
                <stop offset="0.45" stop-color="#3b82f6" />
                <stop offset="1" stop-color="#1e3a8a" />
              </linearGradient>
              <linearGradient id="mascotTuft" x1="54" y1="2" x2="70" y2="24" gradientUnits="userSpaceOnUse">
                <stop offset="0" stop-color="#e0f2fe" />
                <stop offset="1" stop-color="#38bdf8" />
              </linearGradient>
              <radialGradient id="mascotSheen" cx="0.3" cy="0.24" r="0.6">
                <stop offset="0" stop-color="#ffffff" stop-opacity="0.35" />
                <stop offset="1" stop-color="#ffffff" stop-opacity="0" />
              </radialGradient>
            </defs>

            <circle class="mascot-halo" cx="60" cy="62" r="54" />
            <ellipse class="mascot-shadow" cx="60" cy="117" rx="30" ry="5" />

            <g class="mascot-body">
              <path class="mascot-tuft" d="M57 20C52 10 55 3 65 3c5 6 3 12-4 17z" fill="url(#mascotTuft)" />
              <path class="mascot-tuft-line" d="M60 17c1-4 3-7 5-10" />
              <path
                class="mascot-body-shape"
                d="M60 17c17 0 29 13 35 31 6 20 4 39-11 50-9 7-20 9-24 9s-15-2-24-9C16 87 14 68 20 48c6-18 19-31 40-31z"
                fill="url(#mascotBody)"
                stroke="rgba(255,255,255,.35)"
                stroke-width="1.5"
              />
              <ellipse cx="43" cy="40" rx="18" ry="12" fill="url(#mascotSheen)" />

              <g class="eyes-open">
                <g class="pupils">
                  <g>
                    <ellipse cx="45" cy="58" rx="11.5" ry="13" fill="#ffffff" />
                    <circle cx="45" cy="60" r="5.6" fill="#0b1b3a" />
                    <circle cx="47" cy="57.5" r="1.9" fill="#ffffff" />
                  </g>
                  <g>
                    <ellipse cx="75" cy="58" rx="11.5" ry="13" fill="#ffffff" />
                    <circle cx="75" cy="60" r="5.6" fill="#0b1b3a" />
                    <circle cx="77" cy="57.5" r="1.9" fill="#ffffff" />
                  </g>
                </g>
              </g>

              <g class="eyes-closed">
                <path d="M34.5 58q10.5-9 21 0" />
                <path d="M64.5 58q10.5-9 21 0" />
              </g>

              <g class="brows">
                <path d="M34 44q9-5 19-1" />
                <path d="M67 43q10-4 19 1" />
              </g>

              <ellipse class="mascot-blush" cx="28" cy="72" rx="7" ry="4" />
              <ellipse class="mascot-blush" cx="92" cy="72" rx="7" ry="4" />

              <path class="mouth-smile" d="M54 79q6 6 12 0" />
              <path class="mouth-frown" d="M55 83q5-6 10 0" />
              <ellipse class="mouth-open" cx="60" cy="82" rx="5" ry="3.5" />

              <ellipse class="mascot-hand hand-left" cx="17" cy="94" rx="7.5" ry="5.5" transform="rotate(-22 17 94)" />
              <ellipse class="mascot-hand hand-right" cx="103" cy="94" rx="7.5" ry="5.5" transform="rotate(22 103 94)" />
            </g>
          </svg>
        </div>

        <div ref="cardRef" class="login-card">
          <header class="card-head">
            <span class="card-badge">ADMIN LOGIN</span>
            <h2>欢迎回来</h2>
            <p>登录后继续管理站点内容与社区秩序</p>
          </header>

          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            size="large"
            class="login-form"
            @keyup.enter="handleLogin"
          >
            <el-form-item prop="username">
              <el-input
                v-model="form.username"
                placeholder="请输入用户名"
                autocomplete="username"
                aria-label="用户名"
                @focus="focusedField = 'username'"
                @blur="focusedField = null"
              >
                <template #prefix>
                  <el-icon class="field-icon"><User /></el-icon>
                </template>
              </el-input>
            </el-form-item>

            <el-form-item prop="password">
              <el-input
                v-model="form.password"
                type="password"
                placeholder="请输入密码"
                show-password
                autocomplete="current-password"
                aria-label="密码"
                @focus="focusedField = 'password'"
                @blur="focusedField = null"
              >
                <template #prefix>
                  <el-icon class="field-icon"><Lock /></el-icon>
                </template>
              </el-input>
            </el-form-item>

            <el-form-item prop="captcha">
              <div class="captcha-row">
                <el-input
                  v-model="form.captcha"
                  placeholder="验证码"
                  autocomplete="off"
                  aria-label="验证码"
                  @focus="focusedField = 'captcha'"
                  @blur="focusedField = null"
                >
                  <template #prefix>
                    <el-icon class="field-icon"><Key /></el-icon>
                  </template>
                </el-input>
                <button
                  type="button"
                  class="captcha-box"
                  :class="{ 'is-loading': captchaLoading }"
                  :title="captchaImg ? '点击换一张' : '点击获取验证码'"
                  aria-label="刷新验证码"
                  @click="refreshCaptcha"
                >
                  <img v-if="captchaImg" :src="captchaImg" alt="验证码" />
                  <span v-else class="captcha-empty">点击获取</span>
                  <span class="captcha-overlay">
                    <el-icon><Refresh /></el-icon>
                    <span>{{ captchaLoading ? '加载中' : '换一张' }}</span>
                  </span>
                </button>
              </div>
            </el-form-item>

            <el-form-item class="submit-item">
              <button
                type="button"
                class="login-btn"
                :class="{ 'is-loading': loading }"
                :disabled="loading"
                @click="handleLogin"
              >
                <span v-if="loading" class="btn-spinner" aria-hidden="true"></span>
                <span>{{ loading ? '正在验证身份' : '进入管理后台' }}</span>
                <el-icon v-if="!loading" class="btn-arrow"><ArrowRight /></el-icon>
              </button>
            </el-form-item>
          </el-form>
        </div>
      </section>
    </main>

    <footer class="page-footer">© {{ currentYear }} {{ loginTitle }}</footer>
  </div>
</template>

<style scoped>
.login-page {
  --page-text: #0b1b3a;
  --page-muted: #5c6c88;
  --scene-line: rgba(30, 64, 175, 0.12);
  --card-bg: rgba(255, 255, 255, 0.72);
  --card-border: rgba(255, 255, 255, 0.9);
  --card-shadow:
    0 46px 100px -42px rgba(23, 58, 138, 0.4),
    0 8px 24px -16px rgba(23, 58, 138, 0.16);
  --field-bg: rgba(255, 255, 255, 0.86);
  --field-solid: #fdfeff;
  --field-border: rgba(148, 163, 184, 0.34);
  --bubble-bg: #ffffff;
  --bubble-text: #24344d;
  --accent-1: #2563eb;
  --accent-2: #0ea5e9;
  --accent-3: #6d28d9;
  --btn-gradient: linear-gradient(120deg, #1d4ed8 0%, #2563eb 36%, #4f46e5 74%, #7c3aed 100%);
  --btn-shadow: 0 18px 34px -18px rgba(37, 99, 235, 0.72);

  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  padding: clamp(20px, 3.2vw, 40px) clamp(20px, 4vw, 56px) 20px;
  overflow-x: hidden;
  color: var(--page-text);
  background:
    radial-gradient(120% 80% at 8% 0%, rgba(96, 165, 250, 0.2), transparent 55%),
    radial-gradient(100% 70% at 100% 100%, rgba(129, 140, 248, 0.16), transparent 60%),
    linear-gradient(180deg, #f8fafe 0%, #eef4fd 100%);
}

html[data-theme='dark'] .login-page {
  --page-text: #eef4ff;
  --page-muted: #93a4c3;
  --scene-line: rgba(148, 163, 184, 0.16);
  --card-bg: rgba(15, 23, 42, 0.6);
  --card-border: rgba(148, 163, 184, 0.22);
  --card-shadow:
    0 50px 120px -40px rgba(0, 0, 0, 0.8),
    0 10px 30px -18px rgba(0, 0, 0, 0.65);
  --field-bg: rgba(15, 23, 42, 0.55);
  --field-solid: #111a2c;
  --field-border: rgba(148, 163, 184, 0.26);
  --bubble-bg: rgba(30, 41, 59, 0.95);
  --bubble-text: #e2e8f0;
  --accent-1: #60a5fa;
  --accent-2: #22d3ee;
  --accent-3: #a78bfa;
  --btn-gradient: linear-gradient(120deg, #2563eb 0%, #3b82f6 40%, #6366f1 100%);
  --btn-shadow: 0 18px 36px -16px rgba(59, 130, 246, 0.55);

  background:
    radial-gradient(110% 80% at 12% 0%, rgba(37, 99, 235, 0.24), transparent 55%),
    radial-gradient(100% 70% at 100% 100%, rgba(99, 102, 241, 0.18), transparent 60%),
    linear-gradient(180deg, #070d1c 0%, #0a1122 100%);
}

/* ---------- 场景背景 ---------- */
.scene {
  position: fixed;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  will-change: transform;
}

.blob-a {
  width: clamp(360px, 42vw, 600px);
  aspect-ratio: 1;
  top: -18%;
  left: -8%;
  background: radial-gradient(circle, rgba(59, 130, 246, 0.34), transparent 65%);
  animation: drift-a 26s ease-in-out infinite alternate;
}

.blob-b {
  width: clamp(300px, 36vw, 520px);
  aspect-ratio: 1;
  right: -8%;
  bottom: -20%;
  background: radial-gradient(circle, rgba(14, 165, 233, 0.28), transparent 65%);
  animation: drift-b 32s ease-in-out infinite alternate;
}

.blob-c {
  width: clamp(260px, 28vw, 440px);
  aspect-ratio: 1;
  left: 42%;
  top: -22%;
  background: radial-gradient(circle, rgba(129, 140, 248, 0.24), transparent 65%);
  animation: drift-c 29s ease-in-out infinite alternate;
}

.scene-grid {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(var(--scene-line) 1px, transparent 1px);
  background-size: 30px 30px;
  opacity: 0.7;
  mask-image: radial-gradient(ellipse at 50% 42%, #000 8%, transparent 72%);
}

.scene-rings {
  position: absolute;
  top: 50%;
  right: -160px;
  width: 680px;
  height: 680px;
  border-radius: 50%;
  border: 1px solid var(--scene-line);
  transform: translateY(-50%);
}

.scene-rings::before {
  content: '';
  position: absolute;
  inset: 96px;
  border-radius: 50%;
  border: 1px dashed var(--scene-line);
}

.scene-rings::after {
  content: '';
  position: absolute;
  top: 50%;
  left: -4px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--accent-2);
  box-shadow: 0 0 18px 5px rgba(14, 165, 233, 0.45);
  animation: pulse-dot 3s ease-out infinite;
}

.scene-noise {
  position: absolute;
  inset: 0;
  opacity: 0.035;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.8' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}

/* ---------- 顶栏 ---------- */
.topbar {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  animation: fade-in 0.6s ease both;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.brand-mark {
  width: 42px;
  height: 42px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  overflow: hidden;
  border-radius: 13px;
  font-size: 17px;
  font-weight: 800;
  color: var(--accent-1);
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid var(--card-border);
  box-shadow: 0 10px 22px -14px rgba(23, 58, 138, 0.4);
}

html[data-theme='dark'] .brand-mark {
  background: rgba(15, 23, 42, 0.6);
  border-color: var(--card-border);
}

.brand-mark.has-image {
  background: #fff;
  padding: 0;
}

.brand-mark img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.brand-text strong {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.01em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.brand-text span {
  font-size: 9px;
  letter-spacing: 0.22em;
  color: var(--page-muted);
}

/* ---------- 主内容 ---------- */
.content {
  position: relative;
  z-index: 1;
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: clamp(40px, 6vw, 100px);
  width: min(1120px, 100%);
  margin: 0 auto;
  padding: 36px 0;
}

.hero {
  flex: 1;
  max-width: 470px;
  animation: rise-in 0.8s 0.1s cubic-bezier(0.22, 1, 0.36, 1) both;
}

.hero-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 20px;
  padding: 7px 14px;
  border-radius: 999px;
  border: 1px solid var(--scene-line);
  background: rgba(255, 255, 255, 0.45);
  font-size: 12px;
  letter-spacing: 0.08em;
  color: var(--page-muted);
}

html[data-theme='dark'] .hero-eyebrow {
  background: rgba(15, 23, 42, 0.4);
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #34d399;
  animation: pulse-dot 2.4s ease-out infinite;
}

.hero h1 {
  margin: 0;
  font-size: clamp(38px, 4.4vw, 58px);
  line-height: 1.12;
  font-weight: 800;
  letter-spacing: -0.03em;
  color: var(--page-text);
}

.hero h1 em {
  font-style: normal;
  background: linear-gradient(105deg, var(--accent-1) 0%, var(--accent-2) 52%, var(--accent-3) 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero-desc {
  margin: 20px 0 0;
  max-width: 380px;
  font-size: 14.5px;
  line-height: 1.8;
  color: var(--page-muted);
}

.feature-list {
  list-style: none;
  margin: clamp(28px, 4vh, 44px) 0 0;
  padding: 0;
  border-top: 1px dashed var(--scene-line);
}

.feature-list li {
  display: flex;
  align-items: baseline;
  gap: 14px;
  padding: 13px 4px;
  border-bottom: 1px dashed var(--scene-line);
  transition: transform 0.25s ease;
  animation: rise-in 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
  animation-delay: calc(0.3s + var(--i) * 0.08s);
}

.feature-list li:hover {
  transform: translateX(4px);
}

.feature-index {
  width: 22px;
  font-size: 11px;
  letter-spacing: 0.08em;
  font-variant-numeric: tabular-nums;
  color: var(--page-muted);
}

.feature-list strong {
  font-size: 14px;
  font-weight: 600;
  color: var(--page-text);
  transition: color 0.2s ease;
}

.feature-list li:hover strong {
  color: var(--accent-1);
}

.feature-desc {
  margin-left: auto;
  font-size: 12.5px;
  color: var(--page-muted);
  white-space: nowrap;
}

/* ---------- 登录舞台 ---------- */
.stage {
  position: relative;
  flex-shrink: 0;
  width: min(430px, 100%);
  padding-top: 88px;
}

.mascot {
  position: absolute;
  top: 0;
  left: 50%;
  width: 112px;
  pointer-events: none;
  z-index: 2;
  animation: mascot-pop 0.8s 0.2s cubic-bezier(0.34, 1.56, 0.64, 1) both;
}

.mascot-bubble {
  position: absolute;
  left: 50%;
  bottom: calc(100% + 2px);
  transform: translateX(-50%);
  padding: 8px 14px;
  border-radius: 12px;
  border: 1px solid var(--scene-line);
  background: var(--bubble-bg);
  color: var(--bubble-text);
  font-size: 12.5px;
  line-height: 1.4;
  white-space: nowrap;
  box-shadow: 0 14px 30px -16px rgba(15, 23, 42, 0.45);
}

.mascot-bubble::after {
  content: '';
  position: absolute;
  top: 100%;
  left: 50%;
  width: 8px;
  height: 8px;
  background: var(--bubble-bg);
  border-right: 1px solid var(--scene-line);
  border-bottom: 1px solid var(--scene-line);
  transform: translate(-50%, -5px) rotate(45deg);
}

.mascot-bubble span {
  display: inline-block;
}

.bubble-enter-active,
.bubble-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.bubble-enter-from {
  opacity: 0;
  transform: translateY(4px);
}

.bubble-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

.mascot-svg {
  width: 100%;
  height: auto;
  display: block;
  overflow: visible;
  filter: drop-shadow(0 20px 26px rgba(23, 58, 138, 0.28));
  animation: mascot-float 4.6s ease-in-out infinite;
}

/* 小墨灵状态 */
.mascot-halo {
  fill: none;
  stroke: rgba(147, 197, 253, 0.7);
  stroke-width: 1.5;
  stroke-dasharray: 5 9;
  opacity: 0;
  transform-box: fill-box;
  transform-origin: center;
  transition: opacity 0.25s ease;
}

.mood-thinking .mascot-halo {
  opacity: 0.9;
  animation: halo-spin 7s linear infinite;
}

.mascot-shadow {
  fill: rgba(15, 23, 42, 0.22);
}

.mascot-body {
  transform-box: fill-box;
  transform-origin: 50% 62%;
  transition: transform 0.5s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.mood-shy .mascot-body {
  transform: rotate(-15deg) translate(-5px, 4px);
}

.mascot-tuft {
  transform-box: fill-box;
  transform-origin: 50% 100%;
  animation: tuft-wave 3.6s ease-in-out infinite;
}

.mascot-tuft-line {
  fill: none;
  stroke: rgba(255, 255, 255, 0.7);
  stroke-width: 1.2;
  stroke-linecap: round;
}

.eyes-open {
  transform-box: fill-box;
  transform-origin: center;
  animation: blink 5.4s infinite;
  transition: opacity 0.18s ease;
}

.eyes-closed {
  opacity: 0;
  transition: opacity 0.18s ease;
}

.eyes-closed path {
  fill: none;
  stroke: #0b1b3a;
  stroke-width: 3.4;
  stroke-linecap: round;
}

.mood-shy .eyes-open,
.mood-success .eyes-open {
  opacity: 0;
  animation: none;
}

.mood-shy .eyes-closed,
.mood-success .eyes-closed {
  opacity: 1;
}

.pupils {
  transform: translate(var(--pupil-x, 0px), var(--pupil-y, 0px));
  transition: transform 0.2s ease-out;
}

.brows {
  opacity: 0;
  transition: opacity 0.2s ease;
}

.brows path {
  fill: none;
  stroke: #0b1b3a;
  stroke-width: 2.6;
  stroke-linecap: round;
}

.mood-error .brows {
  opacity: 0.85;
}

.mascot-blush {
  fill: #fb7185;
  opacity: 0.5;
  transition: opacity 0.3s ease;
}

.mood-shy .mascot-blush {
  opacity: 0.85;
}

.mouth-smile,
.mouth-frown {
  fill: none;
  stroke: #0b1b3a;
  stroke-width: 3;
  stroke-linecap: round;
  transition: opacity 0.2s ease;
}

.mouth-frown {
  opacity: 0;
}

.mouth-open {
  fill: #0b1b3a;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.mood-error .mouth-smile {
  opacity: 0;
}

.mood-error .mouth-frown {
  opacity: 1;
}

.mood-success .mouth-smile {
  opacity: 0;
}

.mood-success .mouth-open {
  opacity: 1;
}

.mascot-hand {
  fill: #60a5fa;
  stroke: rgba(255, 255, 255, 0.45);
  stroke-width: 1.2;
}

/* ---------- 登录卡片 ---------- */
.login-card {
  position: relative;
  z-index: 1;
  padding: 40px 36px 28px;
  border-radius: 28px;
  border: 1px solid var(--card-border);
  background: var(--card-bg);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.55),
    var(--card-shadow);
  backdrop-filter: blur(26px) saturate(140%);
  animation: rise-in 0.8s 0.15s cubic-bezier(0.22, 1, 0.36, 1) both;
}

html[data-theme='dark'] .login-card {
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.06),
    var(--card-shadow);
}

.card-head {
  text-align: center;
  margin-bottom: 26px;
}

.card-badge {
  display: inline-flex;
  align-items: center;
  padding: 5px 12px;
  border-radius: 999px;
  border: 1px solid rgba(37, 99, 235, 0.16);
  background: rgba(37, 99, 235, 0.08);
  color: var(--accent-1);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.2em;
}

html[data-theme='dark'] .card-badge {
  border-color: rgba(96, 165, 250, 0.22);
  background: rgba(96, 165, 250, 0.12);
}

.card-head h2 {
  margin: 14px 0 0;
  font-size: 29px;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--page-text);
}

.card-head p {
  margin: 8px 0 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--page-muted);
}

/* ---------- 表单 ---------- */
.login-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.login-form :deep(.submit-item) {
  margin: 20px 0 0;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 48px;
  padding: 0 14px;
  border-radius: 14px !important;
  background: var(--field-bg) !important;
  box-shadow:
    0 0 0 1px var(--field-border) inset,
    0 1px 2px rgba(15, 23, 42, 0.03) !important;
  transition: box-shadow 0.25s ease, transform 0.25s ease, background-color 0.25s ease;
}

.login-form :deep(.el-input__wrapper:hover) {
  box-shadow:
    0 0 0 1px var(--brand-200) inset,
    0 6px 18px -14px rgba(37, 99, 235, 0.35) !important;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 1.5px var(--brand-500) inset,
    0 0 0 4px rgba(37, 99, 235, 0.1),
    0 12px 24px -18px rgba(37, 99, 235, 0.45) !important;
  transform: translateY(-1px);
}

.login-form :deep(.el-input__inner) {
  font-size: 14px;
  color: var(--page-text);
}

/* 浏览器账号密码自动填充时，用内阴影盖掉默认的蓝灰底色 */
.login-form :deep(.el-input__inner:-webkit-autofill),
.login-form :deep(.el-input__inner:-webkit-autofill:hover),
.login-form :deep(.el-input__inner:-webkit-autofill:focus),
.login-form :deep(.el-input__inner:-webkit-autofill:active) {
  -webkit-text-fill-color: var(--page-text) !important;
  caret-color: var(--page-text);
  box-shadow: 0 0 0 1000px var(--field-solid) inset !important;
  transition: background-color 600000s ease-in-out 0s;
}

.login-form :deep(.el-input__prefix-inner) {
  color: var(--page-muted);
  transition: color 0.25s ease;
}

.login-form :deep(.el-input__wrapper.is-focus .el-input__prefix-inner) {
  color: var(--accent-1);
}

.field-icon {
  font-size: 16px;
}

.captcha-row {
  display: flex;
  width: 100%;
  gap: 10px;
}

.captcha-row .el-input {
  flex: 1;
  min-width: 0;
}

.captcha-box {
  position: relative;
  flex-shrink: 0;
  width: 126px;
  height: 48px;
  padding: 0;
  border-radius: 14px;
  border: 1px solid var(--field-border);
  background: var(--field-bg);
  overflow: hidden;
  cursor: pointer;
  transition: border-color 0.25s ease, box-shadow 0.25s ease;
}

.captcha-box:hover {
  border-color: var(--brand-200);
  box-shadow: 0 0 0 4px rgba(37, 99, 235, 0.1);
}

.captcha-box:focus-visible {
  outline: 2px solid var(--brand-500);
  outline-offset: 3px;
}

.captcha-box img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: fill;
  transition: filter 0.25s ease, transform 0.25s ease;
}

.captcha-box.is-loading img {
  filter: blur(2px) brightness(0.8);
  transform: scale(1.06);
}

.captcha-empty {
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
  font-size: 12px;
  color: var(--page-muted);
}

.captcha-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-size: 12px;
  color: #fff;
  background: rgba(15, 23, 42, 0.46);
  opacity: 0;
  transition: opacity 0.25s ease;
}

.captcha-box:hover .captcha-overlay,
.captcha-box.is-loading .captcha-overlay {
  opacity: 1;
}

.captcha-overlay .el-icon {
  font-size: 15px;
}

.captcha-box.is-loading .captcha-overlay .el-icon {
  animation: spin 0.8s linear infinite;
}

/* ---------- 登录按钮 ---------- */
.login-btn {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  height: 50px;
  border: none;
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  color: #fff;
  font-family: inherit;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.02em;
  background: var(--btn-gradient);
  box-shadow: var(--btn-shadow);
  transition: transform 0.22s ease, box-shadow 0.25s ease, filter 0.25s ease;
}

.login-btn::after {
  content: '';
  position: absolute;
  top: 0;
  left: -130%;
  width: 55%;
  height: 100%;
  pointer-events: none;
  background: linear-gradient(100deg, transparent, rgba(255, 255, 255, 0.42), transparent);
  transform: skewX(-18deg);
}

.login-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  filter: brightness(1.04);
  box-shadow: 0 24px 42px -18px rgba(37, 99, 235, 0.72);
}

.login-btn:hover:not(:disabled)::after {
  animation: shine 0.9s ease;
}

.login-btn:active:not(:disabled) {
  transform: translateY(0) scale(0.99);
}

.login-btn:focus-visible {
  outline: 2px solid var(--brand-500);
  outline-offset: 3px;
}

.login-btn:disabled {
  cursor: wait;
  opacity: 0.86;
}

.btn-arrow {
  font-size: 15px;
  transition: transform 0.25s ease;
}

.login-btn:hover .btn-arrow {
  transform: translateX(3px);
}

.btn-spinner {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 2px solid rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
  animation: spin 0.7s linear infinite;
}

.page-footer {
  position: relative;
  z-index: 1;
  text-align: center;
  font-size: 11.5px;
  letter-spacing: 0.03em;
  color: var(--page-muted);
  animation: fade-in 0.8s 0.6s ease both;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1024px) {
  .content {
    flex-direction: column;
    gap: 8px;
    padding: 24px 0 12px;
  }

  .hero {
    flex: none;
    max-width: 440px;
    text-align: center;
  }

  .hero h1 {
    font-size: clamp(30px, 6.4vw, 42px);
  }

  .hero-desc {
    margin-left: auto;
    margin-right: auto;
  }

  .feature-list {
    display: none;
  }

  .stage {
    margin-top: 56px;
  }
}

@media (max-width: 560px) {
  .login-page {
    padding: 18px 16px 22px;
  }

  .brand-mark {
    width: 38px;
    height: 38px;
    border-radius: 12px;
    font-size: 15px;
  }

  .hero-eyebrow {
    margin-bottom: 14px;
  }

  .hero-desc {
    font-size: 13.5px;
  }

  .stage {
    padding-top: 76px;
  }

  .mascot {
    width: 94px;
  }

  .mascot-bubble {
    padding: 7px 12px;
    font-size: 12px;
  }

  .login-card {
    padding: 34px 22px 24px;
    border-radius: 24px;
  }

  .card-head h2 {
    font-size: 26px;
  }

  .captcha-box {
    width: 116px;
  }
}

@media (max-height: 780px) and (min-width: 1025px) {
  .content {
    padding: 20px 0;
  }

  .hero h1 {
    font-size: clamp(36px, 4vw, 50px);
  }

  .feature-list li {
    padding: 10px 4px;
  }
}

/* ---------- 动画 ---------- */
@keyframes fade-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes rise-in {
  from {
    opacity: 0;
    transform: translateY(18px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes mascot-pop {
  from {
    opacity: 0;
    transform: translate(-50%, 16px) scale(0.85);
  }
  to {
    opacity: 1;
    transform: translate(-50%, 0) scale(1);
  }
}

@keyframes mascot-float {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-5px);
  }
}

@keyframes tuft-wave {
  0%,
  100% {
    transform: rotate(-4deg);
  }
  50% {
    transform: rotate(6deg);
  }
}

@keyframes blink {
  0%,
  91%,
  100% {
    transform: scaleY(1);
  }
  93% {
    transform: scaleY(0.12);
  }
  95% {
    transform: scaleY(1);
  }
  97% {
    transform: scaleY(0.12);
  }
  99% {
    transform: scaleY(1);
  }
}

@keyframes halo-spin {
  to {
    transform: rotate(360deg);
  }
}

@keyframes drift-a {
  from {
    transform: translate3d(0, 0, 0) scale(1);
  }
  to {
    transform: translate3d(46px, 34px, 0) scale(1.08);
  }
}

@keyframes drift-b {
  from {
    transform: translate3d(0, 0, 0) scale(1.05);
  }
  to {
    transform: translate3d(-40px, -28px, 0) scale(1);
  }
}

@keyframes drift-c {
  from {
    transform: translate3d(0, 0, 0);
  }
  to {
    transform: translate3d(-30px, 42px, 0);
  }
}

@keyframes pulse-dot {
  0% {
    box-shadow: 0 0 0 0 rgba(52, 211, 153, 0.45);
  }
  70% {
    box-shadow: 0 0 0 6px rgba(52, 211, 153, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(52, 211, 153, 0);
  }
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@keyframes shine {
  from {
    left: -130%;
  }
  to {
    left: 150%;
  }
}

@media (prefers-reduced-motion: reduce) {
  .topbar,
  .hero,
  .feature-list li,
  .mascot,
  .login-card,
  .page-footer {
    animation: none;
  }

  .blob,
  .scene-rings::after,
  .status-dot,
  .mascot-svg,
  .mascot-tuft,
  .eyes-open,
  .mascot-halo {
    animation: none;
  }

  .mascot-body,
  .pupils,
  .login-btn,
  .login-btn::after,
  .login-form :deep(.el-input__wrapper) {
    transition: none;
  }
}
</style>
