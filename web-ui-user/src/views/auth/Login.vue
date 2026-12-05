<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { ElMessage } from 'element-plus';
import { User, Lock, Picture, RefreshRight, Loading, Check as ElIconCheck, Close as ElIconClose, UserFilled as ElIconUserFilled } from '@element-plus/icons-vue';
import { MessageSquare, X } from 'lucide-vue-next';
import type { FormInstance, FormRules } from 'element-plus';
import { useUserStore } from '@/stores/user';
import { useSiteConfigStore } from '@/stores/siteConfig';
import { getCaptcha, checkUsername, getSiteConfig } from '@/api/auth/auth';
import { getAuthorizeUrl } from '@/api/auth/oauth';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import EmailLoginForm from '@/components/modals/EmailLoginForm.vue';
import WeChatMpLogin from '@/components/modals/WeChatMpLogin.vue';
import type { LoginResponse } from '@/types';

const props = withDefaults(defineProps<{
  overlay?: boolean;
}>(), {
  overlay: false,
});

const emit = defineEmits<{ close: [] }>();

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();
const siteConfigStore = useSiteConfigStore();

const requestClose = () => emit('close');

// 浮层模式下锁定页面滚动，并临时隐藏站点水印，避免盖在磨砂层之上
let previousBodyOverflow = '';
let watermarkElement: HTMLElement | null = null;
let watermarkDisplay = '';

const handleOverlayKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Escape') emit('close');
};

function lockPageScroll() {
  previousBodyOverflow = document.body.style.overflow;
  document.body.style.overflow = 'hidden';
  window.addEventListener('keydown', handleOverlayKeydown);
  watermarkElement = document.getElementById('site-watermark');
  if (watermarkElement) {
    watermarkDisplay = watermarkElement.style.display;
    watermarkElement.style.display = 'none';
  }
}

onUnmounted(() => {
  if (!props.overlay) return;
  document.body.style.overflow = previousBodyOverflow;
  window.removeEventListener('keydown', handleOverlayKeydown);
  if (watermarkElement) {
    watermarkElement.style.display = watermarkDisplay;
  }
});

const authMode = ref<'login' | 'register'>('login');
const formRef = ref<FormInstance>();
const form = reactive({ 
  username: '', 
  nickname: '',
  password: '', 
  captcha: '',
  captchaKey: ''
});
const isLoading = ref(false);

// 验证码相关
const captchaImage = ref('');
const captchaLoading = ref(false);

// 系统配置
const captchaEnabled = ref(true);
const registerEnabled = ref(true);
const passwordMinLength = ref(6);

// 用户名可用性检查
const usernameChecking = ref(false);
const usernameAvailable = ref<boolean | null>(null);
let usernameCheckTimer: number | null = null;

// 第三方登录相关状态
const showEmailForm = ref(false);
const showWeChatMpLogin = ref(false);
const oauthLoading = ref<string | null>(null); // 当前正在加载的 provider

// 第三方登录处理
const handleOAuthLogin = async (provider: 'qq' | 'wechat') => {
  oauthLoading.value = provider;
  try {
    const response = await getAuthorizeUrl(provider);
    const data = extractApiData(response);
    window.location.href = data.authorizeUrl;
  } catch (err: unknown) {
    ElMessage.error(resolveErrorMessage(err, `${provider === 'qq' ? 'QQ' : '微信'}登录失败，请重试`));
  } finally {
    oauthLoading.value = null;
  }
};

const handleEmailLogin = () => {
  showEmailForm.value = true;
  showWeChatMpLogin.value = false;
};

const handleWeChatMpLogin = () => {
  showWeChatMpLogin.value = true;
  showEmailForm.value = false;
};

type AuthSuccessPayload = Partial<LoginResponse> & { token: string; userId?: number };

const completeLogin = () => {
  ElMessage.success('登录成功');
  if (props.overlay) {
    emit('close');
    return;
  }
  router.push(route.query.redirect as string || '/');
};

const finishLogin = async (data: AuthSuccessPayload) => {
  userStore.setAuthSession({
    token: data.token,
    id: data.id || data.userId,
    username: data.username,
    nickname: data.nickname,
    color: data.avatarColor || data.color,
    avatarUrl: data.avatarUrl,
    avatarColor: data.avatarColor || data.color,
    signature: data.signature,
    title: data.title,
    roles: data.roles || ['ROLE_USER'],
    permissions: data.permissions || [],
  });

  if (!data.username || !data.nickname || !(data.avatarColor || data.color)) {
    await userStore.fetchCurrentUser();
  }

  completeLogin();
};

// 邮箱登录成功处理
const handleEmailLoginSuccess = async (data: AuthSuccessPayload) => {
  await finishLogin(data);
};

// 微信公众号登录成功处理
const handleWeChatMpLoginSuccess = async (data: AuthSuccessPayload) => {
  await finishLogin(data);
};

// 返回主登录表单
const handleEmailBack = () => {
  showEmailForm.value = false;
};

const handleWeChatMpBack = () => {
  showWeChatMpLogin.value = false;
};

// 自定义用户名验证器
const validateUsername = (rule: any, value: any, callback: any) => {
  if (!value) {
    callback(new Error('请输入账号'));
    return;
  }
  
  if (value.length < 3 || value.length > 20) {
    callback(new Error('账号长度在 3 到 20 个字符'));
    return;
  }
  
  // 只在注册模式下检查用户名可用性
  if (authMode.value === 'register') {
    usernameChecking.value = true;
    checkUsername(value).then(response => {
      const available = extractApiData(response);
      usernameAvailable.value = available;
      
      if (!available) {
        callback(new Error('该用户名已被使用'));
      } else {
        callback();
      }
    }).catch(error => {
      console.error('检查用户名失败:', error);
      callback(); // 检查失败时不阻止提交
    }).finally(() => {
      usernameChecking.value = false;
    });
  } else {
    callback();
  }
};

const rules = reactive<FormRules>({
  username: [
    { required: true, validator: validateUsername, trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 10, message: '昵称长度在 2 到 10 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      validator: (_rule: any, value: any, callback: any) => {
        if (value && value.length < passwordMinLength.value) {
          callback(new Error(`密码至少${passwordMinLength.value}位`));
        } else {
          callback();
        }
      },
      trigger: 'blur'
    }
  ],
  captcha: [
    { required: true, message: '请输入验证码', trigger: 'blur',
      validator: (_rule: any, value: any, callback: any) => {
        if (!captchaEnabled.value) { callback(); return; }
        if (!value) { callback(new Error('请输入验证码')); return; }
        if (value.length !== 4) { callback(new Error('验证码长度为4位')); return; }
        callback();
      }
    }
  ]
});

// 监听用户名输入，实时检查（防抖）
watch(() => form.username, (newVal) => {
  if (authMode.value === 'register' && newVal && newVal.length >= 3) {
    if (usernameCheckTimer) {
      clearTimeout(usernameCheckTimer);
    }
    
    usernameCheckTimer = setTimeout(() => {
      formRef.value?.validateField('username');
    }, 500);
  } else {
    usernameAvailable.value = null;
  }
});

// 获取验证码
const loadCaptcha = async () => {
  captchaLoading.value = true;
  try {
    const response = await getCaptcha();
    const data = extractApiData(response);
    captchaImage.value = data.captchaImage;
    form.captchaKey = data.captchaKey;
  } catch (error) {
    console.error('获取验证码失败:', error);
    ElMessage.error('获取验证码失败，请重试');
  } finally {
    captchaLoading.value = false;
  }
};

// 刷新验证码
const refreshCaptcha = () => {
  form.captcha = '';
  loadCaptcha();
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    
    isLoading.value = true;
    try {
      if (authMode.value === 'login') {
        await userStore.login(form);
        completeLogin();
      } else {
        await userStore.register(form);
        ElMessage.success('注册成功，请登录');
        authMode.value = 'login';
        form.nickname = '';
        form.password = '';
        form.captcha = '';
        // 切换到登录模式后加载验证码
        await loadCaptcha();
      }
    } catch (err: unknown) {
      ElMessage.error(resolveErrorMessage(err, '操作失败，请重试'));
      console.error(err);
      // 失败后刷新验证码
      refreshCaptcha();
    } finally {
      isLoading.value = false;
    }
  });
};

// 昵称提示语列表
const nicknamePlaceholders = [
  '给自己起个昵称吧 ✨',
  '你想被怎么称呼呢 🌟',
  '起个好听的名字吧 💫',
  '展示你的个性 🎨',
  '让大家记住你 🌈'
];

const currentPlaceholder = ref(nicknamePlaceholders[0]);

// 切换到注册模式时随机选择提示语
const switchMode = () => {
  authMode.value = authMode.value === 'login' ? 'register' : 'login';
  formRef.value?.clearValidate();
  form.captcha = '';
  
  // 随机选择昵称提示语
  if (authMode.value === 'register') {
    currentPlaceholder.value = nicknamePlaceholders[Math.floor(Math.random() * nicknamePlaceholders.length)];
  }
  
  // 切换模式时都加载验证码
  if (captchaEnabled.value) {
    loadCaptcha();
  }
};

const handleSkip = () => {
  if (props.overlay) {
    emit('close');
    return;
  }
  router.push('/');
};

// 组件挂载时加载验证码和系统配置
onMounted(async () => {
  if (props.overlay) {
    lockPageScroll();
  }

  // 加载系统配置
  try {
    const res = await getSiteConfig();
    const data = extractApiData(res);
    captchaEnabled.value = data?.security?.captchaEnabled !== 'false';
    registerEnabled.value = data?.security?.registerEnabled !== 'false';
    if (data?.security?.passwordMinLength) {
      passwordMinLength.value = parseInt(data.security.passwordMinLength) || 6;
    }
  } catch { /* 配置加载失败使用默认值 */ }

  // 验证码开启时才加载
  if (captchaEnabled.value) {
    loadCaptcha();
  }
});
</script>

<template>
  <div
    :class="overlay
      ? 'auth-overlay-root fixed inset-0 overflow-y-auto'
      : 'min-h-screen flex items-center justify-center p-4 transition-colors'"
    :role="overlay ? 'dialog' : undefined"
    :aria-modal="overlay ? 'true' : undefined"
    aria-label="登录"
  >
    <div v-if="overlay" class="auth-overlay-backdrop" aria-hidden="true"></div>
    <button
      v-if="overlay"
      type="button"
      class="auth-overlay-close"
      aria-label="关闭登录"
      @click="requestClose"
    >
      <X class="w-5 h-5" />
    </button>
    <div :class="overlay ? 'auth-overlay-stage' : 'w-full'" @click.self="overlay && requestClose()">
      <div class="w-full max-w-md mx-auto">
      <!-- Logo -->
      <div class="text-center mb-8">
        <div class="inline-flex items-center gap-3 mb-4">
          <div class="theme-brand-gradient p-3 rounded-2xl">
            <MessageSquare class="w-8 h-8" />
          </div>
          <h1 class="text-3xl font-extrabold text-gray-900 dark:text-white">
            🌸 {{ siteConfigStore.siteName }}
          </h1>
        </div>
        <p class="text-gray-600 dark:text-slate-400">{{ siteConfigStore.siteDescription }}</p>
      </div>

      <!-- 登录/注册卡片 -->
      <el-card shadow="always" class="auth-card card-entrance">
        <!-- 邮箱登录表单 -->
        <template v-if="showEmailForm">
          <EmailLoginForm
            @login-success="handleEmailLoginSuccess"
            @back="handleEmailBack"
          />
        </template>

        <!-- 微信公众号扫码登录 -->
        <template v-else-if="showWeChatMpLogin">
          <WeChatMpLogin
            @login-success="handleWeChatMpLoginSuccess"
            @back="handleWeChatMpBack"
          />
        </template>

        <!-- 默认登录/注册表单 -->
        <template v-else>
        <el-tabs v-model="authMode" @tab-click="switchMode" class="auth-tabs">
          <el-tab-pane label="账号登录" name="login" />
          <el-tab-pane v-if="registerEnabled" label="注册新账号" name="register" />
        </el-tabs>

        <div class="text-center mb-6 mt-4">
          <div class="w-16 h-16 theme-brand-surface rounded-full flex items-center justify-center mx-auto mb-3">
            <el-icon :size="32"><User /></el-icon>
          </div>
          <transition name="title-slide" mode="out-in">
            <h2 :key="authMode" class="text-xl font-bold text-gray-900 dark:text-white">
              {{ authMode === 'login' ? '欢迎回来' : '创建你的账号' }}
            </h2>
          </transition>
        </div>

        <transition name="form-slide" mode="out-in">
          <el-form 
            :key="authMode"
            ref="formRef"
            :model="form" 
            :rules="rules"
            @submit.prevent="handleSubmit"
            label-position="top"
          >
            <transition name="field-slide" mode="out-in">
              <el-form-item v-if="authMode === 'register'" key="nickname" prop="nickname" class="nickname-field">
                <el-input 
                  v-model="form.nickname" 
                  :placeholder="currentPlaceholder"
                  size="large"
                  clearable
                  maxlength="10"
                  show-word-limit
                >
                  <template #prefix>
                    <el-icon class="nickname-icon">
                      <el-icon-user-filled />
                    </el-icon>
                  </template>
                </el-input>
              </el-form-item>
            </transition>

          <el-form-item prop="username">
            <el-input 
              v-model="form.username" 
              placeholder="请输入账号"
              :prefix-icon="User"
              size="large"
              clearable
            >
              <template #suffix v-if="authMode === 'register' && form.username.length >= 3">
                <el-icon v-if="usernameChecking" class="is-loading">
                  <Loading />
                </el-icon>
                <el-icon v-else-if="usernameAvailable === true" style="color: #67c23a;">
                  <el-icon-check />
                </el-icon>
                <el-icon v-else-if="usernameAvailable === false" style="color: #f56c6c;">
                  <el-icon-close />
                </el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input 
              v-model="form.password" 
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              size="large"
              show-password
            />
          </el-form-item>

          <!-- 验证码 - 受系统配置控制 -->
          <el-form-item v-if="captchaEnabled" prop="captcha">
            <div class="captcha-container">
              <el-input 
                v-model="form.captcha" 
                placeholder="请输入验证码"
                :prefix-icon="Picture"
                size="large"
                maxlength="4"
                clearable
                class="captcha-input"
              />
              <div class="captcha-image-wrapper" @click="refreshCaptcha">
                <el-image 
                  v-if="captchaImage"
                  :src="captchaImage" 
                  fit="fill"
                  class="captcha-image"
                  :class="{ 'loading': captchaLoading }"
                >
                  <template #error>
                    <div class="captcha-error">
                      <el-icon><Picture /></el-icon>
                      <span>加载失败</span>
                    </div>
                  </template>
                </el-image>
                <div v-else class="captcha-loading">
                  <el-icon class="is-loading"><Loading /></el-icon>
                </div>
                <div class="captcha-overlay">
                  <el-icon><RefreshRight /></el-icon>
                  <span class="text-xs">点击刷新</span>
                </div>
              </div>
            </div>
          </el-form-item>

          <el-form-item>
            <transition name="button-scale" mode="out-in">
              <el-button 
                :key="authMode"
                type="primary" 
                native-type="submit"
                :loading="isLoading"
                size="large"
                style="width: 100%"
              >
                {{ isLoading ? '处理中...' : (authMode === 'login' ? '立即登录' : '立即注册') }}
              </el-button>
            </transition>
          </el-form-item>
        </el-form>
      </transition>

        <div class="text-center">
          <el-button type="text" @click="handleSkip" size="small">
            暂不登录，先看看
          </el-button>
        </div>

        <!-- 第三方登录区域 -->
        <div v-if="siteConfigStore.qqLoginEnabled || siteConfigStore.wechatLoginEnabled || siteConfigStore.emailLoginEnabled || siteConfigStore.wechatMpLoginEnabled" class="third-party-login">
          <div class="divider-line">
            <span class="divider-text">其他登录方式</span>
          </div>
          <div class="flex justify-center gap-6 mt-4">
            <!-- QQ -->
            <button
              v-if="siteConfigStore.qqLoginEnabled"
              class="oauth-btn oauth-btn-qq"
              :disabled="oauthLoading !== null"
              @click="handleOAuthLogin('qq')"
              title="QQ 登录"
            >
              <svg
                v-if="oauthLoading !== 'qq'"
                viewBox="0 0 16 16"
                class="oauth-icon oauth-icon-qq"
                fill="currentColor"
                aria-hidden="true"
              >
                <path d="M6.048 3.323c.022.277-.13.523-.338.55-.21.026-.397-.176-.419-.453s.13-.523.338-.55c.21-.026.397.176.42.453Zm2.265-.24c-.603-.146-.894.256-.936.333-.027.048-.008.117.037.15.045.035.092.025.119-.003.361-.39.751-.172.829-.129l.011.007c.053.024.147.028.193-.098.023-.063.017-.11-.006-.142-.016-.023-.089-.08-.247-.118" />
                <path d="M11.727 6.719c0-.022.01-.375.01-.557 0-3.07-1.45-6.156-5.015-6.156S1.708 3.092 1.708 6.162c0 .182.01.535.01.557l-.72 1.795a26 26 0 0 0-.534 1.508c-.68 2.187-.46 3.093-.292 3.113.36.044 1.401-1.647 1.401-1.647 0 .979.504 2.256 1.594 3.179-.408.126-.907.319-1.228.556-.29.213-.253.43-.201.518.228.386 3.92.246 4.985.126 1.065.12 4.756.26 4.984-.126.052-.088.088-.305-.2-.518-.322-.237-.822-.43-1.23-.557 1.09-.922 1.594-2.2 1.594-3.178 0 0 1.041 1.69 1.401 1.647.168-.02.388-.926-.292-3.113a26 26 0 0 0-.534-1.508l-.72-1.795ZM9.773 5.53a.1.1 0 0 1-.009.096c-.109.159-1.554.943-3.033.943h-.017c-1.48 0-2.925-.784-3.034-.943a.1.1 0 0 1-.018-.055q0-.022.01-.04c.13-.287 1.43-.606 3.042-.606h.017c1.611 0 2.912.319 3.042.605m-4.32-.989c-.483.022-.896-.529-.922-1.229s.344-1.286.828-1.308c.483-.022.896.529.922 1.23.027.7-.344 1.286-.827 1.307Zm2.538 0c-.484-.022-.854-.607-.828-1.308.027-.7.44-1.25.923-1.23.483.023.853.608.827 1.309-.026.7-.439 1.251-.922 1.23ZM2.928 8.99q.32.063.639.117v2.336s1.104.222 2.21.068V9.363q.49.027.937.023h.017c1.117.013 2.474-.136 3.786-.396.097.622.151 1.386.097 2.284-.146 2.45-1.6 3.99-3.846 4.012h-.091c-2.245-.023-3.7-1.562-3.846-4.011-.054-.9 0-1.663.097-2.285" />
              </svg>
              <el-icon v-else class="is-loading"><Loading /></el-icon>
            </button>
            <!-- 微信 -->
            <button
              v-if="siteConfigStore.wechatLoginEnabled"
              class="oauth-btn oauth-btn-wechat"
              :disabled="oauthLoading !== null"
              @click="handleOAuthLogin('wechat')"
              title="微信登录"
            >
              <svg v-if="oauthLoading !== 'wechat'" viewBox="0 0 24 24" class="w-6 h-6" fill="currentColor">
                <path d="M8.69 3C4.96 3 2 5.56 2 8.69c0 1.8.94 3.4 2.42 4.46l-.63 1.88 2.2-1.1c.85.28 1.76.44 2.7.44.3 0 .6-.02.89-.05A5.77 5.77 0 0 1 9.2 12c0-3.38 3.1-6.12 6.92-6.12.28 0 .56.02.83.05C15.87 4.2 12.53 3 8.69 3zm-2.5 3.5a.94.94 0 1 1 0 1.88.94.94 0 0 1 0-1.88zm5 0a.94.94 0 1 1 0 1.88.94.94 0 0 1 0-1.88zM16.12 7c-3.44 0-6.24 2.42-6.24 5.4 0 2.99 2.8 5.41 6.24 5.41.74 0 1.45-.12 2.1-.33l1.72.86-.49-1.47c1.22-.88 2-2.17 2-3.6 0-2.98-2.8-5.4-6.24-5.4h.91zm-2.5 3a.75.75 0 1 1 0 1.5.75.75 0 0 1 0-1.5zm4 0a.75.75 0 1 1 0 1.5.75.75 0 0 1 0-1.5z"/>
              </svg>
              <el-icon v-else class="is-loading"><Loading /></el-icon>
            </button>
            <!-- 邮箱 -->
            <button
              v-if="siteConfigStore.emailLoginEnabled"
              class="oauth-btn oauth-btn-email"
              @click="handleEmailLogin"
              title="邮箱登录"
            >
              <svg viewBox="0 0 24 24" class="w-6 h-6" fill="currentColor">
                <path d="M20 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4l-8 5-8-5V6l8 5 8-5v2z"/>
              </svg>
            </button>
            <!-- 微信公众号 -->
            <button
              v-if="siteConfigStore.wechatMpLoginEnabled"
              class="oauth-btn oauth-btn-wechat-mp"
              @click="handleWeChatMpLogin"
              title="微信公众号登录"
            >
              <svg viewBox="0 0 24 24" class="w-6 h-6" fill="none" stroke="currentColor" stroke-width="2">
                <rect x="3" y="3" width="18" height="18" rx="2"/>
                <line x1="3" y1="9" x2="21" y2="9"/>
                <line x1="9" y1="3" x2="9" y2="9"/>
              </svg>
            </button>
          </div>
        </div>
        </template>
      </el-card>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* ==================== 磨砂浮层 ==================== */
.auth-overlay-root {
  z-index: 1990;
}

.auth-overlay-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(241, 245, 249, 0.42);
  backdrop-filter: blur(26px) saturate(145%);
  -webkit-backdrop-filter: blur(26px) saturate(145%);
}

.dark .auth-overlay-backdrop {
  background: rgba(2, 6, 23, 0.55);
}

.auth-overlay-stage {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  min-height: 100dvh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2.5rem 1rem;
}

.auth-overlay-close {
  position: fixed;
  top: 1.25rem;
  right: 1.25rem;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2.75rem;
  height: 2.75rem;
  border-radius: 9999px;
  border: 1px solid rgba(255, 255, 255, 0.7);
  background: rgba(255, 255, 255, 0.55);
  color: #475569;
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  box-shadow: 0 10px 30px -12px rgba(15, 23, 42, 0.3);
  transition: transform 0.25s ease, background-color 0.25s ease, color 0.25s ease;
}

.auth-overlay-close:hover {
  transform: rotate(90deg);
  background: rgba(255, 255, 255, 0.85);
  color: #0f172a;
}

.dark .auth-overlay-close {
  border-color: rgba(148, 163, 184, 0.25);
  background: rgba(15, 23, 42, 0.55);
  color: #cbd5e1;
}

.dark .auth-overlay-close:hover {
  background: rgba(30, 41, 59, 0.85);
  color: #f8fafc;
}

/* ==================== 磨砂玻璃卡片 ==================== */
.auth-card {
  --el-card-bg-color: rgba(255, 255, 255, 0.58);
  --el-card-border-color: rgba(255, 255, 255, 0.68);
  border: 1px solid var(--el-card-border-color) !important;
  border-radius: 24px !important;
  backdrop-filter: blur(24px) saturate(165%);
  -webkit-backdrop-filter: blur(24px) saturate(165%);
  box-shadow:
    0 28px 70px -24px rgba(15, 23, 42, 0.35),
    0 10px 30px -18px rgba(15, 23, 42, 0.2),
    inset 0 1px 0 rgba(255, 255, 255, 0.7) !important;
}

.dark .auth-card {
  --el-card-bg-color: rgba(15, 23, 42, 0.55);
  --el-card-border-color: rgba(148, 163, 184, 0.22);
  box-shadow:
    0 28px 70px -24px rgba(0, 0, 0, 0.65),
    0 10px 30px -18px rgba(0, 0, 0, 0.5),
    inset 0 1px 0 rgba(255, 255, 255, 0.08) !important;
}

.auth-card :deep(.el-card__body) {
  padding: 32px;
}

.auth-tabs :deep(.el-tabs__header) {
  margin: 0 0 24px 0;
}

.auth-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

/* 标题切换动画 */
.title-slide-enter-active,
.title-slide-leave-active {
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.title-slide-enter-from {
  opacity: 0;
  transform: translateY(-20px);
}

.title-slide-leave-to {
  opacity: 0;
  transform: translateY(20px);
}

/* 表单整体切换动画 */
.form-slide-enter-active {
  transition: all 0.5s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.form-slide-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.form-slide-enter-from {
  opacity: 0;
  transform: translateX(30px) scale(0.95);
}

.form-slide-leave-to {
  opacity: 0;
  transform: translateX(-30px) scale(0.95);
}

/* 昵称字段滑入动画 */
.field-slide-enter-active {
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.field-slide-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.field-slide-enter-from {
  opacity: 0;
  transform: translateY(-20px);
  max-height: 0;
}

.field-slide-leave-to {
  opacity: 0;
  transform: translateY(-20px);
  max-height: 0;
}

/* 昵称字段特殊样式 */
.nickname-field {
  position: relative;
}

.nickname-field :deep(.el-input__wrapper) {
  background: linear-gradient(135deg, #fff1f2 0%, #fdf2f8 100%);
  border: 2px solid transparent;
  transition: all 0.3s ease;
}

.dark .nickname-field :deep(.el-input__wrapper) {
  background: linear-gradient(135deg, rgba(244, 63, 94, 0.1) 0%, rgba(236, 72, 153, 0.1) 100%);
}

.nickname-field :deep(.el-input__wrapper:hover) {
  border-color: #fda4af;
  box-shadow: 0 0 0 4px rgba(244, 63, 94, 0.1);
}

.nickname-field :deep(.el-input__wrapper.is-focus) {
  border-color: #f43f5e;
  box-shadow: 0 0 0 4px rgba(244, 63, 94, 0.15);
  background: linear-gradient(135deg, #fff1f2 0%, #fdf2f8 100%);
}

.dark .nickname-field :deep(.el-input__wrapper.is-focus) {
  background: linear-gradient(135deg, rgba(244, 63, 94, 0.15) 0%, rgba(236, 72, 153, 0.15) 100%);
}

.nickname-icon {
  color: #fb7185;
  font-size: 18px;
}

.nickname-field :deep(.el-input__count) {
  background: transparent;
  color: #fb7185;
  font-size: 12px;
}

.dark .nickname-field :deep(.el-input__count) {
  color: #fda4af;
}

/* 按钮缩放动画 */
.button-scale-enter-active,
.button-scale-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.button-scale-enter-from {
  opacity: 0;
  transform: scale(0.9);
}

.button-scale-leave-to {
  opacity: 0;
  transform: scale(1.1);
}

/* 卡片入场动画 */
@keyframes card-entrance {
  from {
    opacity: 0;
    transform: translateY(30px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.card-entrance {
  animation: card-entrance 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
}

/* 标签页切换时的微妙效果 */
.auth-tabs :deep(.el-tabs__item) {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.auth-tabs :deep(.el-tabs__item:hover) {
  transform: translateY(-2px);
}

.auth-tabs :deep(.el-tabs__item.is-active) {
  transform: scale(1.05);
}

/* 验证码容器 */
.captcha-container {
  display: flex;
  gap: 12px;
  align-items: center;
}

.captcha-input {
  flex: 1;
}

.captcha-image-wrapper {
  position: relative;
  width: 120px;
  height: 40px;
  cursor: pointer;
  border-radius: 4px;
  overflow: hidden;
  border: 1px solid #dcdfe6;
  transition: all 0.3s;
}

.captcha-image-wrapper:hover {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

.captcha-image {
  width: 100%;
  height: 100%;
  display: block;
}

.captcha-image.loading {
  opacity: 0.6;
}

.captcha-loading {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #909399;
}

.captcha-error {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #909399;
  font-size: 12px;
  gap: 4px;
}

.captcha-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s;
  gap: 2px;
}

.captcha-image-wrapper:hover .captcha-overlay {
  opacity: 1;
}

.captcha-overlay .el-icon {
  font-size: 20px;
}

/* 第三方登录区域 */
.third-party-login {
  margin-top: 20px;
  padding-top: 8px;
}

.divider-line {
  display: flex;
  align-items: center;
  gap: 12px;
}

.divider-line::before,
.divider-line::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e5e7eb;
}

.dark .divider-line::before,
.dark .divider-line::after {
  background: #374151;
}

.divider-text {
  font-size: 13px;
  color: #9ca3af;
  white-space: nowrap;
}

.oauth-btn {
  width: 44px;
  height: 44px;
  padding: 0;
  border-radius: 50%;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: white;
  transition: all 0.25s ease;
}

.oauth-icon {
  width: 24px;
  height: 24px;
  flex-shrink: 0;
}

.oauth-icon-qq {
  width: 28px;
  height: 28px;
}

.oauth-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.oauth-btn:active {
  transform: translateY(0);
}

.oauth-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

.oauth-btn-qq {
  background: #12b7f5;
}

.oauth-btn-wechat {
  background: #07c160;
}

.oauth-btn-email {
  background: #f59e0b;
}

.oauth-btn-wechat-mp {
  background: #1aad19;
}
</style>
