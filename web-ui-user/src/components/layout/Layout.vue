<script setup lang="ts">
import { computed, ref, watch, watchEffect, onUnmounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { 
  MessageSquare, LogIn, LogOut, LayoutGrid, UserCircle, Info,
  Home, RefreshCw, Copy, Share2, Moon, Sun, MessageCircle, BookOpen, Wallet, PencilLine, Image as ImageIcon, Link2
} from 'lucide-vue-next';
import { useUserStore } from '@/stores/user';
import { useChatStore } from '@/stores/chat';
import { useThemeStore } from '@/stores/theme';
import { useSiteConfigStore } from '@/stores/siteConfig';
import { useAuthOverlayStore } from '@/stores/authOverlay';
import { useContextMenu } from '@/composables/useContextMenu';
import NotificationBell from '../notification/NotificationBell.vue';
import NotificationSettings from '../notification/NotificationSettings.vue';
import ThemeToggle from '@/components/common/ThemeToggle.vue';
import ContextMenu from '@/components/common/ContextMenu.vue';
import WalletModal from '../modals/WalletModal.vue';
import AiAskPanel from '@/components/ai/AiAskPanel.vue';
import type { ContextMenuItem } from '@/components/common/ContextMenu.vue';
import { getAvatarUrl } from '@/utils/file-helper';
import { applyThemeColorVariables } from '@/utils/theme-helper';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();
const chatStore = useChatStore();
const themeStore = useThemeStore();
const siteConfigStore = useSiteConfigStore();
const authOverlayStore = useAuthOverlayStore();
const contextMenu = useContextMenu();

// 动态应用主题色 CSS 变量
watchEffect(() => {
  if (siteConfigStore.themeColor) {
    applyThemeColorVariables(siteConfigStore.themeColor)
  }
})

// 水印渲染
watchEffect(() => {
  if (!siteConfigStore.watermarkEnabled) {
    // 移除水印
    const existing = document.getElementById('site-watermark')
    if (existing) existing.remove()
    return
  }
  const text = siteConfigStore.watermarkText || siteConfigStore.siteName
  if (!text) return

  // 创建 canvas 生成水印图案
  const canvas = document.createElement('canvas')
  canvas.width = 300
  canvas.height = 200
  const ctx = canvas.getContext('2d')
  if (!ctx) return
  ctx.clearRect(0, 0, 300, 200)
  ctx.font = '14px sans-serif'
  ctx.fillStyle = 'rgba(0,0,0,0.06)'
  ctx.rotate(-20 * Math.PI / 180)
  ctx.fillText(text, 20, 120)

  let el = document.getElementById('site-watermark')
  if (!el) {
    el = document.createElement('div')
    el.id = 'site-watermark'
    el.style.cssText = 'position:fixed;top:0;left:0;width:100%;height:100%;pointer-events:none;z-index:9999;'
    document.body.appendChild(el)
  }
  el.style.backgroundImage = `url(${canvas.toDataURL()})`
  el.style.backgroundRepeat = 'repeat'
})

onUnmounted(() => {
  const el = document.getElementById('site-watermark')
  if (el) el.remove()
})

const currentPath = computed(() => route.path);
const immersiveShell = computed(() => route.meta.immersiveShell === true)
const isHeroHeader = computed(() => route.path === '/')

// 头像加载失败标记
const avatarLoadError = ref(false);

// 钱包模态框
const walletModalVisible = ref(false);

const menuItems = computed(() => [
  { path: '/', icon: BookOpen, label: '博客', show: true },
  { path: '/square', icon: LayoutGrid, label: '留言', show: siteConfigStore.messageEnabled },
  { path: '/gallery', icon: ImageIcon, label: '相册', show: true },
  { path: '/moments', icon: PencilLine, label: '说说', show: true },
  { path: '/barrage', icon: MessageSquare, label: '弹幕', show: true },
  { path: '/profile', icon: UserCircle, label: '个人中心', show: userStore.isLoggedIn },
  { path: '/friends', icon: Link2, label: '友链', show: true },
  { path: '/about', icon: Info, label: '关于', show: true },
]);

// 判断菜单项是否激活
const isMenuActive = (path: string) => {
  return currentPath.value === path;
};

const handleLogout = () => {
  userStore.logout();
  router.push('/login');
};

// 头像加载失败处理
const handleAvatarError = () => {
  avatarLoadError.value = true;
  // 清除localStorage中的错误头像URL
  if (userStore.userInfo) {
    userStore.updateUserInfo({ avatarUrl: undefined });
  }
};

// 获取完整的头像URL
const fullAvatarUrl = computed(() => {
  return getAvatarUrl(userStore.userInfo?.avatarUrl);
});

watch(fullAvatarUrl, () => {
  avatarLoadError.value = false;
});

// 右键菜单处理
const handleContextMenu = (event: MouseEvent) => {
  const items: ContextMenuItem[] = [
    {
      label: '返回首页',
      icon: Home,
      action: () => router.push('/'),
      disabled: route.path === '/'
    },
    {
      label: '刷新页面',
      icon: RefreshCw,
      action: () => window.location.reload(),
      shortcut: 'Ctrl+R'
    },
    { divider: true },
    {
      label: '复制当前链接',
      icon: Copy,
      action: () => {
        navigator.clipboard.writeText(window.location.href)
      }
    },
    {
      label: '分享页面',
      icon: Share2,
      action: () => {
        if (navigator.share) {
          navigator.share({
            title: document.title,
            url: window.location.href
          })
        }
      },
      hidden: !navigator.share
    },
    { divider: true },
    {
      label: themeStore.theme === 'dark' ? '切换到亮色模式' : '切换到暗色模式',
      icon: themeStore.theme === 'dark' ? Sun : Moon,
      action: () => themeStore.toggleTheme(),
      hidden: !siteConfigStore.enableDarkMode
    },
    { divider: true },
    {
      label: '个人中心',
      icon: UserCircle,
      action: () => router.push('/profile'),
      hidden: !userStore.isLoggedIn
    },
    {
      label: '登录',
      icon: LogIn,
      action: () => router.push('/login'),
      hidden: userStore.isLoggedIn
    },
    {
      label: '退出登录',
      icon: LogOut,
      action: handleLogout,
      danger: true,
      hidden: !userStore.isLoggedIn
    }
  ]

  contextMenu.show(event, items, '快捷菜单')
}
</script>

<template>
  <div :class="['site-shell min-h-screen transition-colors', { 'site-shell--immersive': immersiveShell }]" @contextmenu="handleContextMenu">
    
    <!-- 右键菜单 -->
    <ContextMenu
      v-model:visible="contextMenu.visible.value"
      :position="contextMenu.position.value"
      :items="contextMenu.items.value"
      :title="contextMenu.title.value"
    />
    
    <!-- 钱包模态框 -->
    <WalletModal v-model:visible="walletModalVisible" />

    <!-- 站内 AI 问答悬浮入口（仅登录用户可见） -->
    <AiAskPanel v-if="userStore.isLoggedIn" />
    
    <!-- 顶部导航栏 - 治愈系 -->
    <header :class="[
      'site-shell-header transition-colors',
      immersiveShell
        ? 'site-shell-header--immersive'
        : isHeroHeader
          ? 'site-shell-header--hero'
          : 'site-shell-header--default bg-white/78 dark:bg-slate-900/52 shadow-sm backdrop-blur-md'
    ]">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="flex items-center justify-between h-16">
          <!-- Logo - 治愈系 -->
          <div @click="router.push('/')" class="flex items-center gap-3 cursor-pointer group">
            <template v-if="siteConfigStore.siteLogo">
              <img :src="siteConfigStore.siteLogo" :alt="siteConfigStore.siteName" class="w-9 h-9 rounded-2xl shadow-lg group-hover:rotate-6 transition-transform object-cover" />
            </template>
            <template v-else>
              <div class="site-brand-fallback theme-brand-gradient p-2 rounded-2xl group-hover:rotate-6 transition-transform">
                <MessageSquare class="w-5 h-5" />
              </div>
            </template>
            <h1 class="site-brand-title text-lg font-extrabold text-gray-900 dark:text-white tracking-tight transition-colors duration-300">
              🌸 {{ siteConfigStore.siteName }}
            </h1>
          </div>

          <!-- 导航菜单 -->
          <nav class="hidden md:flex items-center gap-1 relative">
            <button
              v-for="item in menuItems.filter(i => i.show)"
              :key="item.path"
              @click="router.push(item.path)"
              :class="[
                'nav-item',
                isMenuActive(item.path) ? 'active' : ''
              ]"
            >
              <component :is="item.icon" class="w-4 h-4" />
              <span>{{ item.label }}</span>
            </button>
          </nav>

          <!-- 用户信息 -->
          <div class="flex items-center gap-2">
            <!-- 主题切换按钮 -->
            <div class="site-header-theme">
              <ThemeToggle />
            </div>
            
            <!-- 通知铃铛和设置 -->
            <div v-if="userStore.isLoggedIn" class="site-header-notify flex items-center gap-1">
              <NotificationBell />
              <NotificationSettings />
              
              <!-- 钱包按钮 -->
              <button
                @click="walletModalVisible = true"
                class="site-header-icon-btn p-2 rounded-full transition-all hover:scale-110 text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-700/60"
                title="我的钱包"
              >
                <Wallet class="w-5 h-5" />
              </button>
              
              <!-- 聊天入口按钮 -->
              <div v-if="siteConfigStore.chatEnabled" class="relative">
                <button
                  @click="router.push('/chat')"
                  :class="[
                    'site-header-icon-btn p-2 rounded-full transition-all hover:scale-110',
                    currentPath === '/chat'
                      ? 'theme-brand-surface'
                      : 'text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-700/60'
                  ]"
                  title="即时通讯"
                >
                  <MessageCircle class="w-5 h-5" />
                </button>
                <!-- 未读消息总数角标 -->
                <div
                  v-if="chatStore.totalUnreadCount > 0"
                  class="absolute -top-1 -right-1 min-w-[18px] h-[18px] bg-red-500 text-white text-[10px] font-bold rounded-full flex items-center justify-center px-1 shadow-lg animate-pulse"
                >
                  {{ chatStore.totalUnreadCount > 99 ? '99+' : chatStore.totalUnreadCount }}
                </div>
              </div>
            </div>
            
            <div v-if="userStore.isLoggedIn" class="flex items-center gap-3">
              <div 
                @click="router.push('/profile')"
                class="site-user-card group"
              >
                <!-- 优先显示图片头像，加载失败时显示字母头像 -->
                <img 
                  v-if="userStore.userInfo?.avatarUrl && !avatarLoadError"
                  :src="fullAvatarUrl"
                  :alt="userStore.userInfo.nickname"
                  @error="handleAvatarError"
                  class="site-user-card__avatar"
                />
                <div 
                  v-else
                  :class="`site-user-card__avatar site-user-card__avatar--fallback ${userStore.userInfo?.color}`"
                >
                  {{ userStore.userInfo?.nickname?.charAt(0) }}
                </div>
                <div class="hidden sm:block min-w-0">
                  <p class="site-user-card__name theme-brand-text-hover">{{ userStore.userInfo?.nickname }}</p>
                </div>
              </div>
              <button @click="handleLogout" class="site-header-icon-btn text-gray-400 dark:text-slate-400 hover:text-red-500 dark:hover:text-red-400 p-2 rounded-full hover:bg-gray-50 dark:hover:bg-slate-700/60 dark:hover:backdrop-blur-sm transition-colors">
                <LogOut class="w-4 h-4" />
              </button>
            </div>
            <button v-else @click="authOverlayStore.open()" class="site-login-btn flex items-center gap-2 theme-brand-surface dark:backdrop-blur-sm px-4 py-2 rounded-2xl font-bold transition-colors">
              <LogIn class="w-4 h-4" /> 登录
            </button>
          </div>
        </div>

        <!-- 移动端菜单已移至底部 TabBar -->
      </div>
    </header>

    <!-- 主内容区 -->
    <main :class="['site-shell-main', immersiveShell ? 'site-shell-main--immersive' : isHeroHeader ? 'site-shell-main--hero pb-20 md:pb-16' : 'pb-20 md:pb-16']">
      <slot />
    </main>

    <!-- 页脚备案信息 - 桌面端 -->
    <footer v-if="!immersiveShell" class="site-shell-footer hidden md:block bg-white/72 dark:bg-slate-900/50 backdrop-blur-md py-4 transition-colors">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="text-center text-sm text-gray-600 dark:text-slate-400 space-y-1">
          <div v-if="siteConfigStore.copyright">{{ siteConfigStore.copyright }}</div>
          <a 
            v-if="siteConfigStore.icp"
            href="https://beian.miit.gov.cn/" 
            target="_blank" 
            rel="noopener noreferrer"
            class="theme-brand-text-hover transition-colors"
          >
            {{ siteConfigStore.icp }}
          </a>
        </div>
      </div>
    </footer>
    <!-- 移动端底部 TabBar -->
    <nav v-if="!immersiveShell" class="fixed bottom-0 w-full bg-white/82 dark:bg-slate-900/78 backdrop-blur-xl border-t border-gray-200/80 dark:border-slate-700/50 z-50 md:hidden shadow-lg">
      <!-- 导航按钮 -->
      <div class="flex justify-around items-center h-16">
        <button
          v-for="item in menuItems.filter(i => i.show)"
          :key="item.path"
          @click="router.push(item.path)"
          :class="[
            'tab-bar-item',
            currentPath === item.path ? 'active' : ''
          ]"
        >
          <component :is="item.icon" class="w-5 h-5" />
          <span class="text-[10px] mt-1">{{ item.label }}</span>
        </button>
      </div>
      <!-- 备案信息 -->
      <div v-if="siteConfigStore.icp" class="text-center text-[10px] text-gray-500 dark:text-slate-500 pb-1">
        <a 
          href="https://beian.miit.gov.cn/" 
          target="_blank" 
          rel="noopener noreferrer"
          class="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors"
        >
          {{ siteConfigStore.icp }}
        </a>
      </div>
    </nav>
  </div>
</template>

<style scoped>
.site-shell {
  --site-header-height: 4rem;
}

.site-shell-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 40;
  border-bottom: 1px solid rgba(var(--theme-color-rgb), 0.12);
}

.site-shell--immersive {
  position: relative;
}

.site-shell-header--immersive {
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  box-shadow: none;
  border-bottom-color: transparent;
}

.site-shell-header--hero {
  background: transparent;
  backdrop-filter: none;
  box-shadow: none;
  border-bottom-color: transparent;
  overflow: hidden;
}

.site-shell-header--hero::before {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  height: 0;
  background: transparent;
  pointer-events: none;
}

.site-shell-main {
  padding-top: var(--site-header-height);
}

.site-shell-main--immersive {
  padding-bottom: 0;
}

.site-shell-main--hero {
  padding-top: 0;
}
.dark .site-shell-header {
  border-bottom-color: rgba(71, 85, 105, 0.5);
}

.dark .site-shell-header--immersive {
  background: rgba(2, 6, 23, 0.18);
  border-bottom-color: rgba(148, 163, 184, 0.08);
}

.dark .site-shell-header--hero {
  background: transparent;
  border-bottom-color: rgba(148, 163, 184, 0.1);
  box-shadow: none;
}

.dark .site-shell-header--hero::before {
  background: transparent;
}

.site-shell-footer {
  border-top: 1px solid rgba(var(--theme-color-rgb), 0.1);
}

.dark .site-shell-footer {
  border-top-color: rgba(71, 85, 105, 0.5);
}

.site-user-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 12px 6px 6px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.88) 0%, rgba(255, 255, 255, 0.72) 100%);
  border: 1px solid rgba(255, 255, 255, 0.7);
  box-shadow: 0 12px 28px -20px rgba(15, 23, 42, 0.38);
  backdrop-filter: blur(14px);
  transition: transform 0.2s ease, background-color 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
  cursor: pointer;
}

.site-user-card:hover {
  transform: translateY(-1px);
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.94) 0%, rgba(255, 255, 255, 0.82) 100%);
  border-color: rgba(255, 255, 255, 0.88);
  box-shadow: 0 16px 36px -22px rgba(15, 23, 42, 0.45);
}

.site-user-card__avatar {
  width: 32px;
  height: 32px;
  border-radius: 9999px;
  object-fit: cover;
  box-shadow: 0 8px 18px -12px rgba(15, 23, 42, 0.45);
  border: 2px solid rgba(255, 255, 255, 0.72);
  transition: transform 0.2s ease;
  flex-shrink: 0;
}

.group:hover .site-user-card__avatar {
  transform: scale(1.06);
}

.site-user-card__avatar--fallback {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 700;
  font-size: 0.875rem;
}

.site-user-card__name {
  max-width: 96px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 0.9rem;
  font-weight: 700;
  color: rgb(15 23 42);
}

.dark .site-user-card {
  background: linear-gradient(135deg, rgba(15, 23, 42, 0.78) 0%, rgba(30, 41, 59, 0.66) 100%);
  border-color: rgba(148, 163, 184, 0.18);
  box-shadow: 0 14px 30px -24px rgba(2, 6, 23, 0.9);
}

.dark .site-user-card:hover {
  background: linear-gradient(135deg, rgba(15, 23, 42, 0.88) 0%, rgba(30, 41, 59, 0.76) 100%);
  border-color: rgba(148, 163, 184, 0.24);
}

.dark .site-user-card__avatar {
  border-color: rgba(148, 163, 184, 0.28);
}

.dark .site-user-card__name {
  color: rgb(248 250 252);
}
.nav-item {
  @apply flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-gray-600 dark:text-slate-300 transition-all hover:bg-gray-50 dark:hover:bg-slate-700/60 dark:hover:backdrop-blur-sm hover:text-gray-900 dark:hover:text-white;
  position: relative;
  z-index: 1;
}

.site-shell-header--hero .site-brand-title,
.site-shell-header--blog-overlay .site-brand-title {
  color: #fff;
  text-shadow: 0 8px 24px rgba(15, 23, 42, 0.35);
}

.site-shell-header--hero .site-brand-fallback,
.site-shell-header--blog-overlay .site-brand-fallback {
  box-shadow: 0 14px 36px rgba(244, 63, 94, 0.28);
}

.site-shell-header--hero .nav-item,
.site-shell-header--blog-overlay .nav-item {
  color: rgba(255, 255, 255, 0.94);
  text-shadow: 0 4px 16px rgba(15, 23, 42, 0.3);
}

.site-shell-header--hero .nav-item:hover,
.site-shell-header--blog-overlay .nav-item:hover {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
}

.nav-item.active {
  color: var(--theme-color);
}

.site-shell-header--hero .nav-item.active,
.site-shell-header--blog-overlay .nav-item.active {
  color: #fff;
}

/* 活动指示器 - 背景 */
.nav-item.active::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.12) 0%, rgba(var(--theme-color-rgb), 0.06) 100%);
  border-radius: 0.5rem;
  z-index: -1;
  animation: nav-glow 2s ease-in-out infinite;
}

.dark .nav-item.active::before {
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.22) 0%, rgba(var(--theme-color-rgb), 0.1) 100%);
}

.site-shell-header--hero .nav-item.active::before,
.site-shell-header--blog-overlay .nav-item.active::before {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.16) 0%, rgba(255, 255, 255, 0.08) 100%);
  animation: none;
}

/* 活动指示器 - 底部线条 */
.nav-item.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 60%;
  height: 3px;
  background: linear-gradient(90deg, transparent, var(--theme-color), transparent);
  border-radius: 2px;
  animation: nav-slide-in 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.dark .nav-item.active::after {
  background: linear-gradient(90deg, transparent, var(--theme-color-gradient-start), transparent);
}

.site-shell-header--hero .nav-item.active::after,
.site-shell-header--blog-overlay .nav-item.active::after {
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.96), transparent);
}

.site-shell-header--hero .site-header-icon-btn,
.site-shell-header--hero .site-login-btn,
.site-shell-header--hero .site-profile-name,
.site-shell-header--blog-overlay .site-header-icon-btn,
.site-shell-header--blog-overlay .site-login-btn,
.site-shell-header--blog-overlay .site-profile-name {
  color: #fff;
  text-shadow: 0 4px 16px rgba(15, 23, 42, 0.24);
}

.site-shell-header--hero .site-header-icon-btn:hover,
.site-shell-header--blog-overlay .site-header-icon-btn:hover {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
}

.site-shell-header--hero .site-user-card,
.site-shell-header--blog-overlay .site-user-card {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.16);
  box-shadow: 0 10px 24px -18px rgba(2, 6, 23, 0.5);
}

.site-shell-header--hero .site-user-card:hover,
.site-shell-header--blog-overlay .site-user-card:hover {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.24);
}

.site-shell-header--hero .site-user-card__avatar,
.site-shell-header--blog-overlay .site-user-card__avatar {
  border-color: rgba(255, 255, 255, 0.28);
  box-shadow: 0 8px 18px -12px rgba(2, 6, 23, 0.55);
}

.site-shell-header--hero .site-user-card__name,
.site-shell-header--blog-overlay .site-user-card__name {
  color: #fff;
  text-shadow: 0 4px 16px rgba(15, 23, 42, 0.24);
}

.site-shell-header--hero .site-login-btn,
.site-shell-header--blog-overlay .site-login-btn {
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.14);
}

.site-shell-header--hero .site-login-btn:hover,
.site-shell-header--blog-overlay .site-login-btn:hover {
  background: rgba(255, 255, 255, 0.18);
}

.site-shell-header--hero .site-header-theme :deep(.theme-toggle-btn),
.site-shell-header--hero .site-header-notify :deep(button),
.site-shell-header--blog-overlay .site-header-theme :deep(.theme-toggle-btn),
.site-shell-header--blog-overlay .site-header-notify :deep(button) {
  color: rgba(255, 255, 255, 0.94);
}

.site-shell-header--hero .site-header-theme :deep(.theme-toggle-btn:hover),
.site-shell-header--hero .site-header-notify :deep(button:hover),
.site-shell-header--blog-overlay .site-header-theme :deep(.theme-toggle-btn:hover),
.site-shell-header--blog-overlay .site-header-notify :deep(button:hover) {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
}

/* 悬停效果增强 */
.nav-item:hover {
  transform: translateY(-2px);
}

.nav-item.active:hover {
  transform: translateY(-2px) scale(1.02);
}

/* 图标动画 */
.nav-item.active .w-4 {
  animation: icon-bounce 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
}

/* 动画定义 */
@keyframes nav-glow {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.8;
  }
}

@keyframes nav-slide-in {
  from {
    width: 0;
    opacity: 0;
  }
  to {
    width: 60%;
    opacity: 1;
  }
}

@keyframes icon-bounce {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.2);
  }
}

.mobile-nav-item {
  @apply flex flex-col items-center gap-1 px-3 py-2 rounded-lg text-gray-600 dark:text-slate-300 transition-all hover:bg-gray-50 dark:hover:bg-slate-700/60 dark:hover:backdrop-blur-sm hover:text-gray-900 dark:hover:text-white min-w-0 flex-shrink-0;
  position: relative;
}

.mobile-nav-item.active {
  color: var(--theme-color);
}

/* 移动端活动指示器 */
.mobile-nav-item.active::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.12) 0%, rgba(var(--theme-color-rgb), 0.06) 100%);
  border-radius: 0.5rem;
  z-index: -1;
}

.dark .mobile-nav-item.active::before {
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.22) 0%, rgba(var(--theme-color-rgb), 0.1) 100%);
}

.mobile-nav-item.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 50%;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--theme-color), transparent);
  border-radius: 2px;
  animation: nav-slide-in 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.dark .mobile-nav-item.active::after {
  background: linear-gradient(90deg, transparent, var(--theme-color-gradient-start), transparent);
}

.mobile-nav-item.active .w-4 {
  animation: icon-bounce 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
}

/* 底部 TabBar 样式 */
.tab-bar-item {
  @apply flex flex-col items-center justify-center gap-0.5 px-2 py-1 text-gray-500 dark:text-slate-400 transition-all flex-1 min-w-0;
  position: relative;
}

.tab-bar-item.active {
  color: var(--theme-color);
}

/* TabBar 活动指示器 - 顶部线条 */
.tab-bar-item.active::before {
  content: '';
  position: absolute;
  top: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 60%;
  height: 3px;
  background: linear-gradient(90deg, transparent, var(--theme-color), transparent);
  border-radius: 0 0 2px 2px;
  animation: tab-slide-in 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.dark .tab-bar-item.active::before {
  background: linear-gradient(90deg, transparent, var(--theme-color-gradient-start), transparent);
}

/* TabBar 图标动画 */
.tab-bar-item.active .w-5 {
  animation: icon-bounce 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
}

/* TabBar 悬停效果 */
.tab-bar-item:active {
  transform: scale(0.95);
}

@keyframes tab-slide-in {
  from {
    width: 0;
    opacity: 0;
  }
  to {
    width: 60%;
    opacity: 1;
  }
}
</style>






