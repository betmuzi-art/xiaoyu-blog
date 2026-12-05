<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted, nextTick, reactive } from 'vue'
import type { Component } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { Bell } from '@element-plus/icons-vue'
import {
  BookMarked,
  ChevronRight,
  ClipboardCheck,
  CloudUpload,
  ContactRound,
  FileSearch,
  FileText,
  FolderTree,
  Globe,
  Images,
  LayoutDashboard,
  Link2,
  MessageCircle,
  MessageSquare,
  MessageSquareText,
  MessageSquareWarning,
  MessagesSquare,
  Newspaper,
  Palette,
  PanelLeftClose,
  PanelLeftOpen,
  ScrollText,
  Search,
  Send,
  Settings,
  Shield,
  ShieldCheck,
  Sparkles,
  Trophy,
  Users,
  UsersRound,
  Wallet,
} from 'lucide-vue-next'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { UploadProps, UploadRequestOptions } from 'element-plus'
import { changeMyPassword, updateMyProfile, uploadAdminAvatar } from '@/api/profile'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const siteConfigStore = useSiteConfigStore()

const SIDEBAR_COLLAPSE_KEY = 'admin_sidebar_collapsed_v2'
const SIDEBAR_EXPANDED_KEY = 'admin_sidebar_expanded_v2'

const isCollapse = ref(localStorage.getItem(SIDEBAR_COLLAPSE_KEY) === '1')
const activeMenu = computed(() => route.path)
const menuKeyword = ref('')
const sidebarRef = ref<HTMLElement>()

interface MenuItem {
  path?: string
  title: string
  icon: Component
  children?: MenuItem[]
}

const rawMenuItems: MenuItem[] = [
  { path: '/dashboard', title: '首页', icon: LayoutDashboard },
  { path: '/users', title: '用户管理', icon: Users },
  { path: '/permissions', title: '权限管理', icon: ShieldCheck },
  {
    title: '内容管理',
    icon: Newspaper,
    children: [
      { path: '/articles', title: '文章管理', icon: FileText },
      { path: '/categories', title: '分类管理', icon: FolderTree },
      { path: '/albums', title: '相册管理', icon: Images },
      { path: '/messages', title: '留言管理', icon: MessageSquare },
      { path: '/moments', title: '说说管理', icon: MessageCircle },
      { path: '/barrages', title: '弹幕管理', icon: Send },
    ],
  },
  {
    title: '即时通讯',
    icon: MessagesSquare,
    children: [
      { path: '/chat/groups', title: '群组管理', icon: UsersRound },
      { path: '/chat/messages', title: '消息管理', icon: MessageSquareText },
      { path: '/chat/friendships', title: '好友管理', icon: ContactRound },
    ],
  },
  {
    title: '审核管理',
    icon: ClipboardCheck,
    children: [
      { path: '/audit/comments', title: '评论审核', icon: MessageSquareWarning },
      { path: '/audit/content', title: '内容审核', icon: FileSearch },
    ],
  },
  { path: '/wallet', title: '钱包管理', icon: Wallet },
  {
    title: '系统设置',
    icon: Settings,
    children: [
      { path: '/settings/site', title: '站点设置', icon: Globe },
      { path: '/settings/security', title: '安全设置', icon: Shield },
      { path: '/settings/frontend', title: '前端配置', icon: Palette },
      { path: '/settings/oauth', title: '第三方登录', icon: Link2 },
      { path: '/settings/ai', title: 'AI 配置', icon: Sparkles },
      { path: '/settings/storage', title: '存储配置', icon: CloudUpload },
      { path: '/settings/login-logs', title: '登录日志', icon: ScrollText },
      { path: '/settings/levels', title: '等级体系', icon: Trophy },
      { path: '/settings/dict', title: '字典管理', icon: BookMarked },
    ],
  },
]

const siteShortName = computed(() => {
  const siteName = siteConfigStore.siteName?.trim()
  if (!siteName) return '管理'
  return siteName.length > 2 ? siteName.slice(0, 2) : siteName
})

function hasMenuPermission(required?: string | string[]): boolean {
  return userStore.hasPermission(required)
}

function canAccessPath(path?: string): boolean {
  if (!path) return true
  const resolved = router.resolve(path)
  const required = resolved.meta.permission as string | string[] | undefined
  return hasMenuPermission(required)
}

const menuItems = computed<MenuItem[]>(() =>
  rawMenuItems
    .map((item) => {
      if (!item.children) return item
      const children = item.children.filter((child) => canAccessPath(child.path))
      return { ...item, children }
    })
    .filter((item) => {
      if (item.path) return canAccessPath(item.path)
      return !!item.children?.length
    }),
)

const visibleMenuItems = computed<MenuItem[]>(() => {
  const keyword = menuKeyword.value.trim().toLowerCase()
  if (!keyword) return menuItems.value

  return menuItems.value
    .map((item) => {
      const parentMatch = item.title.toLowerCase().includes(keyword)
      if (!item.children) return parentMatch ? item : null

      if (parentMatch) return item

      const matchedChildren = item.children.filter((child) => child.title.toLowerCase().includes(keyword))
      if (!matchedChildren.length) return null
      return { ...item, children: matchedChildren }
    })
    .filter((item): item is MenuItem => !!item)
})

const expandedMenus = ref<string[]>([])

function loadExpandedMenus() {
  try {
    const cached = JSON.parse(localStorage.getItem(SIDEBAR_EXPANDED_KEY) || '[]') as string[]
    const validTitles = new Set(menuItems.value.filter((item) => item.children?.length).map((item) => item.title))
    expandedMenus.value = cached.filter((title) => validTitles.has(title))
  } catch {
    expandedMenus.value = []
  }
}

function persistExpandedMenus() {
  localStorage.setItem(SIDEBAR_EXPANDED_KEY, JSON.stringify(expandedMenus.value))
}

function isMenuExpanded(title: string): boolean {
  return expandedMenus.value.includes(title)
}

function toggleSubMenu(title: string) {
  if (isMenuExpanded(title)) {
    expandedMenus.value = expandedMenus.value.filter((name) => name !== title)
  } else {
    expandedMenus.value = [...expandedMenus.value, title]
  }
}

function ensureActiveParentExpanded(path: string) {
  for (const item of menuItems.value) {
    if (item.children?.some((child) => child.path === path) && !isMenuExpanded(item.title)) {
      expandedMenus.value = [...expandedMenus.value, item.title]
      break
    }
  }
}

function isMenuActive(item: MenuItem): boolean {
  if (item.path) return activeMenu.value === item.path
  return item.children?.some((child) => activeMenu.value === child.path) || false
}

interface FlyoutState {
  title: string
  items: MenuItem[]
  top: number
}

const flyout = ref<FlyoutState | null>(null)
let hideFlyoutTimer: ReturnType<typeof setTimeout> | null = null

function clearFlyoutTimer() {
  if (!hideFlyoutTimer) return
  clearTimeout(hideFlyoutTimer)
  hideFlyoutTimer = null
}

function closeFlyoutNow() {
  clearFlyoutTimer()
  flyout.value = null
}

function scheduleHideFlyout() {
  clearFlyoutTimer()
  hideFlyoutTimer = setTimeout(() => {
    flyout.value = null
  }, 120)
}

function showCollapsedFlyout(item: MenuItem, event: MouseEvent) {
  if (!isCollapse.value || !item.children?.length) return
  clearFlyoutTimer()

  const target = event.currentTarget as HTMLElement | null
  if (!target || !sidebarRef.value) return

  const sidebarRect = sidebarRef.value.getBoundingClientRect()
  const targetRect = target.getBoundingClientRect()
  const estimatedHeight = 56 + item.children.length * 44
  const maxTop = Math.max(8, sidebarRef.value.clientHeight - estimatedHeight - 8)
  const top = Math.min(Math.max(targetRect.top - sidebarRect.top, 8), maxTop)

  flyout.value = {
    title: item.title,
    items: item.children,
    top,
  }
}

function handleParentClick(item: MenuItem, event: MouseEvent) {
  if (isCollapse.value) {
    showCollapsedFlyout(item, event)
    return
  }
  toggleSubMenu(item.title)
}

function handleParentMouseEnter(item: MenuItem, event: MouseEvent) {
  if (!isCollapse.value) return
  showCollapsedFlyout(item, event)
}

function handleParentMouseLeave() {
  if (!isCollapse.value) return
  scheduleHideFlyout()
}

function handleFlyoutMouseEnter() {
  clearFlyoutTimer()
}

function handleFlyoutMouseLeave() {
  scheduleHideFlyout()
}

watch(menuItems, () => {
  const validTitles = new Set(menuItems.value.filter((item) => item.children?.length).map((item) => item.title))
  const nextTitles = expandedMenus.value.filter((title) => validTitles.has(title))
  if (nextTitles.length !== expandedMenus.value.length) {
    expandedMenus.value = nextTitles
  }
  ensureActiveParentExpanded(route.path)
})

watch(expandedMenus, persistExpandedMenus, { deep: true })

watch(isCollapse, (collapsed) => {
  localStorage.setItem(SIDEBAR_COLLAPSE_KEY, collapsed ? '1' : '0')
  if (!collapsed) closeFlyoutNow()
  if (collapsed) menuKeyword.value = ''
})

const profileDialogVisible = ref(false)
const profileSaving = ref(false)
const passwordSaving = ref(false)
const avatarUploading = ref(false)

const avatarColorOptions = ['#fda4af', '#fb7185', '#f97316', '#f59e0b', '#22c55e', '#06b6d4', '#3b82f6', '#8b5cf6']

const profileForm = reactive({
  username: '',
  nickname: '',
  color: '#fda4af',
  avatarUrl: '',
  signature: '',
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

function openProfileDialog() {
  const info = userStore.userInfo
  if (!info) return

  profileForm.username = info.username || ''
  profileForm.nickname = info.nickname || ''
  profileForm.color = info.color || '#fda4af'
  profileForm.avatarUrl = info.avatarUrl || ''
  profileForm.signature = info.signature || ''

  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''

  profileDialogVisible.value = true
}

async function handleSaveProfile() {
  const nickname = profileForm.nickname.trim()
  const signature = profileForm.signature.trim()

  if (!nickname) {
    ElMessage.warning('昵称不能为空')
    return
  }
  if (nickname.length > 20) {
    ElMessage.warning('昵称长度不能超过 20 个字符')
    return
  }
  if (signature.length > 100) {
    ElMessage.warning('个性签名长度不能超过 100 个字符')
    return
  }

  profileSaving.value = true
  try {
    const res = await updateMyProfile({
      nickname,
      avatarColor: profileForm.color,
      avatarUrl: profileForm.avatarUrl || undefined,
      signature: signature || undefined,
    })
    const data = res.data
    userStore.patchUserInfo({
      nickname: data.nickname,
      color: data.color,
      avatarUrl: data.avatarUrl,
      signature: data.signature,
    })
    ElMessage.success('个人信息已更新')
  } catch {
    // 请求拦截器统一提示
  } finally {
    profileSaving.value = false
  }
}

const beforeAvatarUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/webp', 'image/svg+xml']
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.warning('仅支持 JPG/PNG/GIF/WebP/SVG 格式')
    return false
  }
  if (rawFile.size > 2 * 1024 * 1024) {
    ElMessage.warning('头像图片不能超过 2MB')
    return false
  }
  return true
}

async function handleAvatarUpload(options: UploadRequestOptions) {
  avatarUploading.value = true
  try {
    const res = await uploadAdminAvatar(options.file as File)
    const url = res?.data?.url || res?.url
    if (!url) {
      ElMessage.error('上传失败，未返回图片地址')
      return
    }
    profileForm.avatarUrl = url
    ElMessage.success('头像上传成功')
  } catch {
    // 请求拦截器统一提示
  } finally {
    avatarUploading.value = false
  }
}

function clearAvatar() {
  profileForm.avatarUrl = ''
}

async function handleChangePassword() {
  if (!passwordForm.oldPassword.trim()) {
    ElMessage.warning('请输入当前密码')
    return
  }
  if (!passwordForm.newPassword.trim()) {
    ElMessage.warning('请输入新密码')
    return
  }
  if (passwordForm.newPassword.length < 6) {
    ElMessage.warning('新密码长度不能少于 6 位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }

  passwordSaving.value = true
  try {
    await changeMyPassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    ElMessage.success('密码修改成功')
  } catch {
    // 请求拦截器统一提示
  } finally {
    passwordSaving.value = false
  }
}

// ==================== 面包屑 ====================
const breadcrumbs = computed(() => {
  const crumbs: { title: string; path?: string }[] = [{ title: '首页', path: '/dashboard' }]
  for (const item of menuItems.value) {
    if (item.path && item.path === route.path) {
      if (route.path !== '/dashboard') {
        crumbs.push({ title: item.title })
      }
      return crumbs
    }
    if (item.children) {
      const child = item.children.find((c) => c.path === route.path)
      if (child) {
        crumbs.push({ title: item.title })
        crumbs.push({ title: child.title })
        return crumbs
      }
    }
  }
  return crumbs
})

// ==================== 标签页 ====================
interface TabItem {
  path: string
  title: string
  closable: boolean
}

const tabs = ref<TabItem[]>([{ path: '/dashboard', title: '首页', closable: false }])

function findPageTitle(path: string): string {
  for (const item of menuItems.value) {
    if (item.path === path) return item.title
    if (item.children) {
      const child = item.children.find((c) => c.path === path)
      if (child) return child.title
    }
  }
  return '未命名页面'
}

watch(
  () => route.path,
  (newPath) => {
    closeFlyoutNow()

    if (newPath.startsWith('/redirect')) return

    if (!tabs.value.some((t) => t.path === newPath)) {
      tabs.value.push({
        path: newPath,
        title: findPageTitle(newPath),
        closable: newPath !== '/dashboard',
      })
    }

    ensureActiveParentExpanded(newPath)
  },
  { immediate: true },
)

function closeTab(path: string) {
  const idx = tabs.value.findIndex((t) => t.path === path)
  if (idx === -1) return
  tabs.value.splice(idx, 1)

  if (route.path === path) {
    const target = tabs.value[Math.min(idx, tabs.value.length - 1)]
    if (target) {
      router.push(target.path)
    }
  }
}

// ==================== 标签右键菜单 ====================
const contextMenu = ref({
  visible: false,
  x: 0,
  y: 0,
  tabPath: '',
})

function openContextMenu(e: MouseEvent, tab: TabItem) {
  e.preventDefault()
  contextMenu.value = {
    visible: true,
    x: e.clientX,
    y: e.clientY,
    tabPath: tab.path,
  }

  nextTick(() => {
    const menu = document.querySelector('.context-menu') as HTMLElement | null
    if (!menu) return

    const rect = menu.getBoundingClientRect()
    if (rect.right > window.innerWidth) {
      contextMenu.value.x = window.innerWidth - rect.width - 8
    }
    if (rect.bottom > window.innerHeight) {
      contextMenu.value.y = window.innerHeight - rect.height - 8
    }
  })
}

function closeContextMenu() {
  contextMenu.value.visible = false
}

function handleRefresh() {
  closeContextMenu()
  const path = contextMenu.value.tabPath
  if (route.path !== path) {
    router.push(path)
  }
  router.replace({ path: '/redirect' + path })
}

function handleCloseCurrent() {
  closeContextMenu()
  const path = contextMenu.value.tabPath
  if (path === '/dashboard') return
  closeTab(path)
}

function handleCloseLeft() {
  closeContextMenu()
  const idx = tabs.value.findIndex((t) => t.path === contextMenu.value.tabPath)
  if (idx <= 0) return

  const removed = tabs.value.filter((t, i) => i < idx && t.closable)
  removed.forEach((tab) => {
    const i = tabs.value.findIndex((t) => t.path === tab.path)
    if (i !== -1) tabs.value.splice(i, 1)
  })

  if (!tabs.value.some((t) => t.path === route.path)) {
    router.push(contextMenu.value.tabPath)
  }
}

function handleCloseRight() {
  closeContextMenu()
  const idx = tabs.value.findIndex((t) => t.path === contextMenu.value.tabPath)
  if (idx === -1) return

  const removed = tabs.value.filter((t, i) => i > idx && t.closable)
  removed.forEach((tab) => {
    const i = tabs.value.findIndex((t) => t.path === tab.path)
    if (i !== -1) tabs.value.splice(i, 1)
  })

  if (!tabs.value.some((t) => t.path === route.path)) {
    router.push(contextMenu.value.tabPath)
  }
}

function handleCloseOther() {
  closeContextMenu()
  tabs.value = tabs.value.filter((t) => !t.closable || t.path === contextMenu.value.tabPath)
  if (!tabs.value.some((t) => t.path === route.path)) {
    router.push(contextMenu.value.tabPath)
  }
}

function handleCloseAll() {
  closeContextMenu()
  tabs.value = tabs.value.filter((t) => !t.closable)
  if (!tabs.value.some((t) => t.path === route.path)) {
    router.push('/dashboard')
  }
}

function onClickOutside() {
  closeContextMenu()
}

function toggleSidebar() {
  isCollapse.value = !isCollapse.value
}

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '退出确认', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await userStore.logout()
    router.push('/login')
  } catch {
    // 用户取消退出
  }
}

onMounted(() => {
  loadExpandedMenus()
  ensureActiveParentExpanded(route.path)
  document.addEventListener('click', onClickOutside)
})

onUnmounted(() => {
  clearFlyoutTimer()
  document.removeEventListener('click', onClickOutside)
})
</script>

<template>
  <div class="admin-layout">
    <aside ref="sidebarRef" class="sidebar" :class="{ collapsed: isCollapse }">
      <div class="logo-area">
        <div class="logo-icon" :class="{ 'logo-icon--image': !!siteConfigStore.siteLogo }">
          <img
            v-if="siteConfigStore.siteLogo"
            :src="siteConfigStore.siteLogo"
            :alt="siteConfigStore.siteName"
            class="logo-image"
          />
          <span v-else>{{ siteShortName }}</span>
        </div>
        <transition name="fade-text">
          <div v-show="!isCollapse" class="logo-text">
            <h1>{{ siteConfigStore.siteName || '系统后台' }}</h1>
            <p>后台管理</p>
          </div>
        </transition>
      </div>

      <div v-show="!isCollapse" class="menu-tools">
        <label class="search-shell" for="menu-search-input">
          <span class="search-leading">
            <Search :size="15" :stroke-width="1.8" />
          </span>
          <input
            id="menu-search-input"
            v-model.trim="menuKeyword"
            class="menu-search"
            placeholder="搜索菜单"
            type="text"
          />
          <button
            v-if="menuKeyword"
            type="button"
            class="search-clear"
            aria-label="清空搜索"
            @click="menuKeyword = ''"
          >
            ×
          </button>
        </label>
      </div>

      <nav class="nav-menu">
        <template v-for="item in visibleMenuItems" :key="item.path || item.title">
          <el-tooltip :content="item.title" placement="right" :disabled="!isCollapse">
            <router-link
              v-if="!item.children"
              :to="item.path!"
              class="nav-item"
              :class="{ active: activeMenu === item.path }"
              @click="closeFlyoutNow"
            >
              <span class="nav-icon">
                <component :is="item.icon" :size="18" :stroke-width="1.8" />
              </span>
              <span v-show="!isCollapse" class="nav-label">{{ item.title }}</span>
            </router-link>
          </el-tooltip>

          <div
            v-if="item.children"
            class="nav-group"
            @mouseenter="(event) => handleParentMouseEnter(item, event)"
            @mouseleave="handleParentMouseLeave"
          >
            <el-tooltip :content="item.title" placement="right" :disabled="!isCollapse">
              <div
                class="nav-item nav-parent"
                :class="{ 'parent-active': isMenuActive(item) }"
                @click="(event) => handleParentClick(item, event)"
              >
                <span class="nav-icon">
                  <component :is="item.icon" :size="18" :stroke-width="1.8" />
                </span>
                <span v-show="!isCollapse" class="nav-label">{{ item.title }}</span>
                <ChevronRight
                  v-show="!isCollapse"
                  class="nav-arrow"
                  :class="{ expanded: isMenuExpanded(item.title) }"
                  :size="15"
                  :stroke-width="2"
                />
              </div>
            </el-tooltip>

            <transition name="submenu">
              <div v-show="isMenuExpanded(item.title) && !isCollapse" class="nav-children">
                <router-link
                  v-for="child in item.children"
                  :key="child.path"
                  :to="child.path!"
                  class="nav-item nav-child"
                  :class="{ active: activeMenu === child.path }"
                >
                  <span class="nav-icon">
                    <component :is="child.icon" :size="16" :stroke-width="1.8" />
                  </span>
                  <span class="nav-label">{{ child.title }}</span>
                </router-link>
              </div>
            </transition>
          </div>
        </template>

        <div v-if="visibleMenuItems.length === 0" class="empty-menu">
          <span>未匹配到菜单</span>
        </div>
      </nav>

      <transition name="submenu-flyout">
        <div
          v-if="isCollapse && flyout"
          class="collapsed-flyout"
          :style="{ top: flyout.top + 'px' }"
          @mouseenter="handleFlyoutMouseEnter"
          @mouseleave="handleFlyoutMouseLeave"
        >
          <div class="flyout-title">{{ flyout.title }}</div>
          <router-link
            v-for="child in flyout.items"
            :key="child.path"
            :to="child.path!"
            class="flyout-item"
            :class="{ active: activeMenu === child.path }"
            @click="closeFlyoutNow"
          >
            <span class="flyout-icon">
              <component :is="child.icon" :size="15" :stroke-width="1.8" />
            </span>
            <span>{{ child.title }}</span>
          </router-link>
        </div>
      </transition>
    </aside>

    <div class="main-wrapper" :class="{ expanded: isCollapse }">
      <header class="top-header">
        <div class="header-left">
          <button class="collapse-btn" @click="toggleSidebar" :aria-label="isCollapse ? '展开侧边栏' : '收起侧边栏'">
            <component :is="isCollapse ? PanelLeftOpen : PanelLeftClose" :size="18" :stroke-width="1.8" />
          </button>
          <nav class="breadcrumb" aria-label="面包屑导航">
            <template v-for="(crumb, idx) in breadcrumbs" :key="idx">
              <router-link v-if="crumb.path && idx < breadcrumbs.length - 1" :to="crumb.path" class="breadcrumb-link">
                {{ crumb.title }}
              </router-link>
              <span v-else class="breadcrumb-current">{{ crumb.title }}</span>
              <span v-if="idx < breadcrumbs.length - 1" class="breadcrumb-sep">/</span>
            </template>
          </nav>
        </div>

        <div class="header-right">
          <ThemeToggle />
          <button class="notify-btn">
            <el-icon><Bell /></el-icon>
            <span class="notify-dot"></span>
          </button>
          <el-dropdown trigger="click">
            <div class="user-area">
              <div class="user-text">
                <div class="user-name">{{ userStore.userInfo?.nickname || '管理员' }}</div>
                <div class="user-role">超级管理员</div>
              </div>
              <div class="user-avatar" :style="{ backgroundColor: userStore.userInfo?.color || '#fda4af' }">
                <img v-if="userStore.userInfo?.avatarUrl" :src="userStore.userInfo.avatarUrl" alt="" class="user-avatar-img" />
                <span v-else>{{ userStore.userInfo?.nickname?.charAt(0) || 'A' }}</span>
              </div>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="openProfileDialog">个人信息</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <div class="tabs-bar">
        <div
          v-for="tab in tabs"
          :key="tab.path"
          class="tab-item"
          :class="{ active: route.path === tab.path }"
          @click="router.push(tab.path)"
          @contextmenu="openContextMenu($event, tab)"
        >
          <span v-if="route.path === tab.path" class="tab-dot"></span>
          <span class="tab-title">{{ tab.title }}</span>
          <span v-if="tab.closable" class="tab-close" @click.stop="closeTab(tab.path)">×</span>
        </div>
      </div>

      <Teleport to="body">
        <transition name="ctx-menu">
          <div
            v-if="contextMenu.visible"
            class="context-menu"
            :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }"
            @click.stop
          >
            <div class="ctx-item" @click="handleRefresh">
              <span class="ctx-icon">↻</span>刷新当前页面
            </div>
            <div class="ctx-divider"></div>
            <div
              class="ctx-item"
              :class="{ disabled: contextMenu.tabPath === '/dashboard' }"
              @click="handleCloseCurrent"
            >
              <span class="ctx-icon">×</span>关闭当前标签
            </div>
            <div class="ctx-divider"></div>
            <div class="ctx-item" @click="handleCloseLeft">
              <span class="ctx-icon">←</span>关闭左侧标签
            </div>
            <div class="ctx-item" @click="handleCloseRight">
              <span class="ctx-icon">→</span>关闭右侧标签
            </div>
            <div class="ctx-divider"></div>
            <div class="ctx-item" @click="handleCloseOther">
              <span class="ctx-icon">◇</span>关闭其他标签
            </div>
            <div class="ctx-item" @click="handleCloseAll">
              <span class="ctx-icon">□</span>关闭全部标签
            </div>
          </div>
        </transition>
      </Teleport>

      <main class="main-content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>      <el-dialog
        v-model="profileDialogVisible"
        title="个人信息"
        width="560px"
        class="profile-dialog"
        destroy-on-close
      >
        <div class="profile-dialog-body">
          <section class="profile-section">
            <h4>基础资料</h4>
            <div class="profile-field">
              <label>账号</label>
              <el-input :model-value="profileForm.username" disabled />
            </div>
            <div class="profile-field">
              <label>头像</label>
              <div class="avatar-editor">
                <div class="avatar-preview" :style="{ backgroundColor: profileForm.color || '#fda4af' }">
                  <img v-if="profileForm.avatarUrl" :src="profileForm.avatarUrl" alt="" class="avatar-preview-img" />
                  <span v-else>{{ profileForm.nickname?.charAt(0) || 'A' }}</span>
                </div>
                <div class="avatar-actions">
                  <el-upload
                    :show-file-list="false"
                    :before-upload="beforeAvatarUpload"
                    :http-request="handleAvatarUpload"
                    accept="image/*"
                  >
                    <el-button size="small" :loading="avatarUploading">上传头像</el-button>
                  </el-upload>
                  <el-button size="small" text :disabled="!profileForm.avatarUrl" @click="clearAvatar">移除头像</el-button>
                  <p class="avatar-tip">建议 1:1 比例，支持 JPG/PNG/GIF/WebP/SVG，大小不超过 2MB</p>
                </div>
              </div>
            </div>
            <div class="profile-field">
              <label>昵称</label>
              <el-input v-model="profileForm.nickname" maxlength="20" show-word-limit placeholder="请输入昵称" />
            </div>
            <div class="profile-field">
              <label>头像主题色</label>
              <div class="color-palette">
                <button
                  v-for="color in avatarColorOptions"
                  :key="color"
                  type="button"
                  class="color-item"
                  :class="{ active: profileForm.color === color }"
                  :style="{ backgroundColor: color }"
                  @click="profileForm.color = color"
                >
                  <span v-if="profileForm.color === color">✓</span>
                </button>
              </div>
            </div>
            <div class="profile-field">
              <label>个性签名</label>
              <el-input
                v-model="profileForm.signature"
                type="textarea"
                :rows="2"
                maxlength="100"
                show-word-limit
                placeholder="介绍一下自己（可选）"
              />
            </div>
            <div class="profile-actions">
              <el-button type="primary" :loading="profileSaving" @click="handleSaveProfile">保存资料</el-button>
            </div>
          </section>

          <section class="profile-section">
            <h4>修改密码</h4>
            <div class="profile-field">
              <label>当前密码</label>
              <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
            </div>
            <div class="profile-field">
              <label>新密码</label>
              <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="至少 6 位字符" />
            </div>
            <div class="profile-field">
              <label>确认新密码</label>
              <el-input
                v-model="passwordForm.confirmPassword"
                type="password"
                show-password
                placeholder="请再次输入新密码"
              />
            </div>
            <div class="profile-actions">
              <el-button type="warning" :loading="passwordSaving" @click="handleChangePassword">修改密码</el-button>
            </div>
          </section>
        </div>
      </el-dialog>
    </div>
  </div>
</template>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
  background: var(--page-bg);
}

.sidebar {
  width: 272px;
  position: fixed;
  height: 100vh;
  background: var(--surface-1);
  border-right: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  padding: 20px 16px;
  z-index: 100;
  transition: width 0.25s ease, padding 0.25s ease;
}

.sidebar.collapsed {
  width: 88px;
  padding: 20px 10px;
}

.logo-area {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 8px;
  margin-bottom: 16px;
}

.logo-icon {
  width: 42px;
  height: 42px;
  background: var(--brand-50);
  color: var(--brand-600);
  border: 1px solid var(--brand-200);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.08em;
  flex-shrink: 0;
}

.logo-icon--image {
  overflow: hidden;
  padding: 0;
  background: var(--surface-1);
}

.logo-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.logo-text h1 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  white-space: nowrap;
}

.logo-text p {
  margin-top: 2px;
  font-size: 11px;
  color: var(--text-muted);
  letter-spacing: 0.08em;
  font-weight: 600;
}

.menu-tools {
  padding: 0 8px 12px;
}

.search-shell {
  height: 40px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 10px;
  border: 1px solid var(--border-color);
  border-radius: 10px;
  background: var(--surface-1);
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.search-shell:focus-within {
  border-color: var(--brand-200);
  box-shadow: var(--focus-ring);
}

.search-leading {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  color: var(--text-muted);
  flex-shrink: 0;
}

.menu-search {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  color: var(--text-primary);
  font-size: 13px;
  line-height: 1;
}

.menu-search::placeholder {
  color: var(--text-muted);
}

.search-clear {
  width: 18px;
  height: 18px;
  border: none;
  border-radius: 999px;
  background: var(--surface-3);
  color: var(--text-muted);
  font-size: 12px;
  line-height: 18px;
  text-align: center;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
  flex-shrink: 0;
}

.search-clear:hover {
  background: var(--border-strong);
  color: var(--text-primary);
  transform: scale(1.06);
}

.nav-menu {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  overflow-y: auto;
  padding: 2px 4px 8px;
}

.nav-menu::-webkit-scrollbar {
  width: 4px;
}

.nav-menu::-webkit-scrollbar-thumb {
  background: var(--border-strong);
  border-radius: 999px;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  min-height: 42px;
  padding: 9px 12px;
  border-radius: 11px;
  text-decoration: none;
  color: var(--text-muted);
  font-weight: 500;
  font-size: 13.5px;
  transition: background-color 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

.sidebar.collapsed .nav-item {
  justify-content: center;
  padding: 9px 8px;
}

.nav-item:hover {
  background: var(--surface-2);
  color: var(--text-primary);
}

.nav-item.active {
  background: linear-gradient(90deg, var(--brand-50) 0%, transparent 130%);
  color: var(--brand-600);
  box-shadow: inset 0 0 0 1px var(--brand-200);
  font-weight: 600;
}

.nav-item.active:not(.nav-child)::before {
  content: '';
  position: absolute;
  left: -4px;
  top: 50%;
  width: 3px;
  height: 18px;
  border-radius: 999px;
  background: var(--brand-500);
  box-shadow: 0 0 10px rgba(37, 99, 235, 0.45);
  transform: translateY(-50%);
}

.sidebar.collapsed .nav-item.active::before {
  display: none;
}

.nav-icon {
  width: 22px;
  height: 22px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--text-muted);
  opacity: 0.9;
  transition: color 0.2s ease, opacity 0.2s ease, transform 0.2s ease;
}

.nav-item:hover .nav-icon {
  color: var(--brand-500);
  opacity: 1;
  transform: translateX(1px);
}

.nav-item.active .nav-icon,
.nav-parent.parent-active .nav-icon {
  color: var(--brand-600);
  opacity: 1;
}

.nav-label {
  white-space: nowrap;
}

.nav-parent {
  cursor: pointer;
  user-select: none;
}

.nav-parent.parent-active {
  color: var(--text-primary);
}

.nav-arrow {
  margin-left: auto;
  flex-shrink: 0;
  color: var(--text-muted);
  transition: transform 0.2s ease, color 0.2s ease;
}

.nav-parent:hover .nav-arrow {
  color: var(--text-primary);
}

.nav-arrow.expanded {
  color: var(--brand-600);
  transform: rotate(90deg);
}

.nav-children {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-top: 2px;
  padding-left: 20px;
  overflow: hidden;
}

.nav-child {
  min-height: 36px;
  font-size: 12.5px;
  border-radius: 9px;
  padding: 7px 10px !important;
  gap: 9px;
}

.nav-child .nav-icon {
  width: 18px;
  height: 18px;
  opacity: 0.7;
}

.nav-child:hover .nav-icon {
  opacity: 1;
}

.nav-child.active {
  background: var(--brand-50) !important;
  color: var(--brand-600) !important;
  box-shadow: none !important;
}

.nav-child.active .nav-icon {
  opacity: 1;
}

.empty-menu {
  text-align: center;
  color: var(--text-muted);
  font-size: 12px;
  padding: 20px 0;
}

.collapsed-flyout {
  position: absolute;
  left: calc(100% + 8px);
  width: 190px;
  border-radius: 12px;
  border: 1px solid var(--border-color);
  background: var(--surface-1);
  box-shadow: var(--shadow-medium);
  padding: 8px;
  z-index: 120;
}

.flyout-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--text-muted);
  padding: 6px 10px 8px;
}

.flyout-item {
  display: flex;
  align-items: center;
  gap: 9px;
  text-decoration: none;
  color: var(--text-regular);
  font-size: 13px;
  border-radius: 10px;
  padding: 8px 10px;
  transition: all 0.18s ease;
}

.flyout-item:hover {
  background: var(--surface-2);
}

.flyout-item.active {
  background: var(--brand-50);
  color: var(--brand-600);
  font-weight: 600;
}

.flyout-icon {
  width: 20px;
  height: 20px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--text-muted);
  transition: color 0.18s ease;
}

.flyout-item:hover .flyout-icon {
  color: var(--brand-500);
}

.flyout-item.active .flyout-icon {
  color: var(--brand-600);
}

.main-wrapper {
  flex: 1;
  margin-left: 272px;
  transition: margin-left 0.25s ease;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.main-wrapper.expanded {
  margin-left: 88px;
}

.top-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 28px;
  background: var(--surface-1);
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.collapse-btn {
  width: 36px;
  height: 36px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  border: none;
  border-radius: 8px;
  background: transparent;
  cursor: pointer;
  color: var(--text-muted);
  transition: all 0.2s ease;
}

.collapse-btn:hover {
  background: var(--surface-2);
  color: var(--text-primary);
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.breadcrumb-link {
  color: var(--brand-500);
  text-decoration: none;
  font-weight: 500;
}

.breadcrumb-link:hover {
  color: var(--brand-600);
}

.breadcrumb-current {
  color: var(--text-primary);
  font-weight: 600;
}

.breadcrumb-sep {
  color: var(--border-strong);
}

.tabs-bar {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 28px;
  background: var(--surface-2);
  border-bottom: 1px solid var(--border-color);
  overflow-x: auto;
  flex-shrink: 0;
}

.tabs-bar::-webkit-scrollbar {
  height: 0;
}

.tab-item {
  display: flex;
  align-items: center;
  gap: 6px;
  border: 1px solid var(--border-color);
  border-radius: 6px;
  background: var(--surface-1);
  color: var(--text-muted);
  cursor: pointer;
  user-select: none;
  padding: 6px 12px;
  font-size: 13px;
  white-space: nowrap;
  transition: all 0.2s ease;
}

.tab-item:hover {
  border-color: var(--brand-200);
  color: var(--brand-500);
}

.tab-item.active {
  background: var(--brand-500);
  border-color: var(--brand-500);
  color: #fff;
  font-weight: 500;
}

.tab-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #fff;
}

.tab-close {
  font-size: 15px;
  line-height: 1;
  margin-left: 2px;
  opacity: 0.7;
  transition: opacity 0.2s ease;
}

.tab-close:hover {
  opacity: 1;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.notify-btn {
  position: relative;
  width: 44px;
  height: 44px;
  border: none;
  border-radius: 12px;
  background: var(--surface-1);
  cursor: pointer;
  font-size: 18px;
  color: var(--text-muted);
  box-shadow: var(--shadow-soft);
  transition: background-color 0.2s ease, color 0.2s ease;
}

.notify-btn:hover {
  background: var(--surface-2);
  color: var(--brand-600);
}

.header-right :deep(.theme-toggle) {
  height: 44px;
}

.notify-dot {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 8px;
  height: 8px;
  border: 2px solid var(--surface-1);
  border-radius: 50%;
  background: var(--danger-500);
}

.user-area {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px 4px 4px 10px;
  border-radius: 14px;
  transition: background 0.2s ease;
}

.user-area:hover {
  background: var(--hover-bg);
}

.user-text {
  text-align: right;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.user-role {
  font-size: 11px;
  color: var(--text-muted);
}

.user-avatar {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  overflow: hidden;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  border: 2px solid var(--surface-1);
  box-shadow: var(--shadow-soft);
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.main-content {
  flex: 1;
  padding: 20px 28px 28px;
  overflow-y: auto;
}

:deep(.profile-dialog .el-dialog) {
  border-radius: 18px;
}

:deep(.profile-dialog .el-dialog__header) {
  padding: 18px 20px 0;
}

:deep(.profile-dialog .el-dialog__body) {
  padding: 14px 20px 20px;
}

.profile-dialog-body {
  display: grid;
  grid-template-columns: 1fr;
  gap: 16px;
}

.profile-section {
  border: 1px solid var(--border-color);
  border-radius: 14px;
  padding: 14px;
  background: var(--surface-2);
}

.profile-section h4 {
  margin: 0 0 12px;
  font-size: 14px;
  color: var(--text-primary);
}

.profile-field {
  margin-bottom: 10px;
}

.profile-field:last-of-type {
  margin-bottom: 0;
}

.profile-field label {
  display: block;
  margin-bottom: 6px;
  color: var(--text-muted);
  font-size: 12px;
  font-weight: 600;
}

.avatar-editor {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.avatar-preview {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
}

.avatar-preview-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-actions {
  flex: 1;
  min-width: 0;
}

.avatar-tip {
  margin: 6px 0 0;
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.4;
}

.color-palette {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 8px;
}

.color-item {
  width: 100%;
  aspect-ratio: 1;
  border: 2px solid transparent;
  border-radius: 10px;
  cursor: pointer;
  color: #fff;
  font-weight: 700;
  font-size: 12px;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.color-item:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-soft);
}

.color-item.active {
  border-color: var(--text-primary);
}

.profile-actions {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

.submenu-enter-active,
.submenu-leave-active {
  transition: all 0.22s ease;
  max-height: 260px;
}

.submenu-enter-from,
.submenu-leave-to {
  opacity: 0;
  max-height: 0;
}

.submenu-flyout-enter-active,
.submenu-flyout-leave-active {
  transition: all 0.14s ease;
}

.submenu-flyout-enter-from,
.submenu-flyout-leave-to {
  opacity: 0;
  transform: translateX(-6px);
}

.fade-text-enter-active,
.fade-text-leave-active {
  transition: opacity 0.2s ease;
}

.fade-text-enter-from,
.fade-text-leave-to {
  opacity: 0;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.16s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 900px) {
  .sidebar {
    width: 88px;
    padding: 20px 10px;
  }

  .main-wrapper {
    margin-left: 88px;
  }

  .main-wrapper.expanded {
    margin-left: 88px;
  }

  .logo-text,
  .menu-tools,
  .nav-label,
  .nav-arrow,
  .user-text,
  .breadcrumb {
    display: none !important;
  }

  .top-header {
    padding: 12px 16px;
  }

  .tabs-bar,
  .main-content {
    padding-left: 16px;
    padding-right: 16px;
  }

  .avatar-editor {
    flex-direction: column;
    align-items: flex-start;
  }

  .color-palette {
    grid-template-columns: repeat(6, 1fr);
  }
}
</style>

<style>
.context-menu {
  position: fixed;
  z-index: 9999;
  min-width: 186px;
  padding: 6px 0;
  border-radius: 12px;
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  box-shadow: var(--shadow-medium);
}

.ctx-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  cursor: pointer;
  color: var(--text-muted);
  font-size: 13px;
  font-weight: 500;
  transition: all 0.15s ease;
}

.ctx-item:hover {
  background: var(--brand-50);
  color: var(--brand-500);
}

.ctx-item.disabled {
  color: var(--border-strong);
  cursor: not-allowed;
  pointer-events: none;
}

.ctx-icon {
  width: 16px;
  text-align: center;
  flex-shrink: 0;
}

.ctx-divider {
  height: 1px;
  background: var(--border-color);
  margin: 4px 0;
}

.ctx-menu-enter-active {
  transition: all 0.15s ease-out;
}

.ctx-menu-leave-active {
  transition: all 0.1s ease-in;
}

.ctx-menu-enter-from {
  opacity: 0;
  transform: scale(0.94);
}

.ctx-menu-leave-to {
  opacity: 0;
  transform: scale(0.98);
}
</style>
