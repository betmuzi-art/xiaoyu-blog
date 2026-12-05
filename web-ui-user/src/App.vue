<script setup lang="ts">
import { onMounted, onUnmounted, watch, computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useNotificationStore } from '@/stores/notification'
import { ElConfigProvider } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import ToastContainer from '@/components/common/ToastContainer.vue'
import PopupAdModal from '@/components/common/PopupAdModal.vue'
import ChatMessageToast from '@/components/notification/ChatMessageToast.vue'
import NetworkStatusBar from '@/components/common/NetworkStatusBar.vue'
import GlobalVisualEffect from '@/components/common/GlobalVisualEffect.vue'
import AuthOverlay from '@/components/auth/AuthOverlay.vue'
import Layout from '@/components/layout/Layout.vue'
import { useSiteConfigStore } from '@/stores/siteConfig'

const locale = zhCn

const route = useRoute()
const userStore = useUserStore()
const notificationStore = useNotificationStore()
const siteConfigStore = useSiteConfigStore()
const stableBackdrop = computed(() => route.meta.stableBackdrop === true)
const syncingCurrentUser = ref(false)

// 不需要Layout的页面
const noLayoutPages = ['Login', 'OAuthCallback']
const needsLayout = computed(() => !noLayoutPages.includes(route.name as string))

async function syncCurrentUserProfile() {
  if (!userStore.isLoggedIn || !userStore.token || syncingCurrentUser.value) {
    return
  }

  syncingCurrentUser.value = true
  try {
    await userStore.fetchCurrentUser()
  } catch (error) {
    console.warn('[App] 同步当前用户资料失败:', error)
  } finally {
    syncingCurrentUser.value = false
  }
}

function handleWindowFocus() {
  syncCurrentUserProfile()
}

function handleVisibilityChange() {
  if (document.visibilityState === 'visible') {
    syncCurrentUserProfile()
  }
}

// 初始化 WebSocket 连接
onMounted(() => {
  window.addEventListener('focus', handleWindowFocus)
  document.addEventListener('visibilitychange', handleVisibilityChange)

  if (userStore.isLoggedIn && userStore.token) {
    // 初始化通知系统
    notificationStore.initNotifications(userStore.token)
    syncCurrentUserProfile()
  }
  
  // WebSocket 认证错误由 notificationStore.handleAuthError 统一处理（含 HTTP 验证）。
  // App.vue 不再重复监听 _authError，避免双重 HTTP 验证和竞态条件。
})

onUnmounted(() => {
  window.removeEventListener('focus', handleWindowFocus)
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})

// 监听登录状态变化
watch(() => userStore.isLoggedIn, (isLoggedIn) => {
  if (isLoggedIn && userStore.token) {
    // 登录后建立 WebSocket 连接
    notificationStore.initNotifications(userStore.token)
    syncCurrentUserProfile()
  } else {
    // 登出后断开 WebSocket 连接并重置状态
    notificationStore.disconnect()
    notificationStore.reset()
  }
})
</script>

<template>
  <el-config-provider :locale="locale">
    <div :class="['site-bg-shell', { 'site-bg-shell--stable': stableBackdrop }]">
      <div class="site-bg-shell__backdrop" aria-hidden="true">
        <div class="site-bg-shell__orb site-bg-shell__orb--primary"></div>
        <div class="site-bg-shell__orb site-bg-shell__orb--secondary"></div>
        <div class="site-bg-shell__orb site-bg-shell__orb--accent"></div>
        <div class="site-bg-shell__grid"></div>
        <div class="site-bg-shell__glow"></div>
      </div>

      <GlobalVisualEffect />

      <div class="site-bg-shell__content">
        <!-- 网络状态栏 -->
        <NetworkStatusBar />
        
        <Layout v-if="needsLayout">
          <router-view />
        </Layout>
        <router-view v-else />
        <AuthOverlay />
        <PopupAdModal :active="needsLayout" />
        <ToastContainer />
        <!-- 聊天消息通知 Toast -->
        <ChatMessageToast v-if="userStore.isLoggedIn && siteConfigStore.chatEnabled" />
      </div>
    </div>
  </el-config-provider>
</template>


