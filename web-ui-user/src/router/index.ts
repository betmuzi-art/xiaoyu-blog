import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useNetworkStore } from '@/stores/network'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { getAuthToken, getAuthUserInfo } from '@/utils/auth-storage'
import type { UserInfo } from '@/types'

// 导入路由模块
import authRoutes from './modules/auth'
import contentRoutes from './modules/content'
import userRoutes from './modules/user'
import chatRoutes from './modules/chat'
import barrageRoutes from './modules/barrage'
import messageRoutes from './modules/message'
import momentRoutes from './modules/moment'
import galleryRoutes from './modules/gallery'
import versionHistoryRoutes from './modules/version-history'

/**
 * 扩展路由元信息类型
 */
declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    requiresAuth?: boolean
    hideForAuth?: boolean
    transition?: string
    roles?: string[] // 允许访问的角色列表
    immersiveShell?: boolean
  }
}

// 基础路由配置
const baseRoutes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/content/Blog.vue'),
    meta: {
      title: '首页 - BoardPro',
      requiresAuth: false,
      transition: 'fade'
    }
  },
  {
    path: '/square',
    name: 'Square',
    component: () => import('@/views/home/Home.vue'),
    meta: {
      title: '全部广场 - BoardPro',
      requiresAuth: false,
      transition: 'fade'
    }
  },
  {
    path: '/about',
    name: 'About',
    component: () => import('@/views/home/About.vue'),
    meta: {
      title: '关于 - BoardPro',
      requiresAuth: false,
      transition: 'fade'
    }
  },
  {
    path: '/friends',
    name: 'FriendLinks',
    component: () => import('@/views/home/FriendLinks.vue'),
    meta: {
      title: '友情链接 - BoardPro',
      requiresAuth: false,
      transition: 'fade'
    }
  },
  {
    path: '/test/category-filter',
    name: 'TestCategoryFilter',
    component: () => import('@/views/TestCategoryFilter.vue'),
    meta: {
      title: '分类筛选测试 - BoardPro',
      requiresAuth: false,
      transition: 'fade'
    }
  }
]

// 错误页面路由
const errorRoutes: RouteRecordRaw[] = [
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: {
      title: '权限不足 - BoardPro',
      transition: 'fade'
    }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/NotFound.vue'),
    meta: {
      title: '页面未找到 - BoardPro',
      transition: 'fade'
    }
  }
]

// 合并所有路由
const routes: RouteRecordRaw[] = [
  ...baseRoutes,
  ...authRoutes,
  ...contentRoutes,
  ...userRoutes,
  ...chatRoutes,
  ...barrageRoutes,
  ...messageRoutes,
  ...momentRoutes,
  ...galleryRoutes,
  ...versionHistoryRoutes,
  ...errorRoutes
]

// 创建路由实例
const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior(to, from, savedPosition) {
    // 路由切换时滚动到顶部
    if (savedPosition) {
      return savedPosition
    } else {
      return { top: 0 }
    }
  }
})

// ==================== 全局前置守卫（支持 RBAC + 请求取消） ====================
router.beforeEach(async (to, from, next) => {
  // 取消上一个路由的所有未完成请求
  if (from.name) {
    try {
      const networkStore = useNetworkStore()
      networkStore.cancelAllRequests()
    } catch (error) {
      // 忽略 store 未初始化错误
    }
  }
  
  // 设置页面标题（使用站点配置中的名称）
  let siteName = 'BoardPro'
  let siteConfigStore
  try {
    siteConfigStore = useSiteConfigStore()
    if (!siteConfigStore.loaded) {
      await siteConfigStore.loadConfig()
    }
    if (siteConfigStore.siteName) {
      siteName = siteConfigStore.siteName
    }
  } catch { /* 忽略 */ }
  
  const metaTitle = to.meta.title as string | undefined
  if (metaTitle) {
    // 替换路由 meta 中的 BoardPro 为动态站点名
    document.title = metaTitle.replace('BoardPro', siteName)
  } else {
    document.title = siteName
  }

  const userStore = useUserStore()

  // 确保 Store 与认证会话存储同步，并兼容迁移历史 localStorage 登录态。
  const storedToken = getAuthToken()
  const storedUserInfo = getAuthUserInfo<UserInfo>()

  if (storedToken && !userStore.token) {
    userStore.token = storedToken
    userStore.userInfo = storedUserInfo
  }

  if (siteConfigStore) {
    const routeName = String(to.name || '')
    const messageRoutes = new Set(['Square', 'MessageDetail', 'MyPosts', 'MyLikes'])
    const chatRoutes = new Set(['Chat'])

    if (messageRoutes.has(routeName) && !siteConfigStore.messageEnabled) {
      next({ name: 'Home' })
      return
    }

    if (chatRoutes.has(routeName) && !siteConfigStore.chatEnabled) {
      next({ name: 'Home' })
      return
    }
  }

  // 1. 检查是否需要登录
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    // 需要登录但未登录，跳转到登录页
    next({
      name: 'Login',
      query: { redirect: to.fullPath } // 保存目标路由，登录后跳转
    })
    return
  }

  // 2. 已登录用户访问登录页，跳转到首页
  if (to.meta.hideForAuth && userStore.isLoggedIn) {
    next({ name: 'Home' })
    return
  }

  // 3. 检查角色权限（RBAC）
  if (to.meta.roles && to.meta.roles.length > 0) {
    // 路由要求特定角色
    if (!userStore.isLoggedIn) {
      // 未登录，跳转到登录页
      next({
        name: 'Login',
        query: { redirect: to.fullPath }
      })
      return
    }

    // 已登录，检查是否拥有所需角色
    const hasRequiredRole = userStore.hasAnyRole(to.meta.roles)

    if (!hasRequiredRole) {
      // 没有所需角色，跳转到 403 页面
      console.warn(`用户 ${userStore.userInfo?.username} 尝试访问需要角色 ${to.meta.roles.join(', ')} 的页面，但用户角色为 ${userStore.roles.join(', ')}`)
      next({
        name: 'Forbidden',
        query: { from: to.fullPath } // 保存来源路由
      })
      return
    }
  }

  // 4. 所有检查通过，允许访问
  next()
})

// 全局后置钩子
router.afterEach(() => {
  // 可以在这里添加页面访问统计等逻辑
})

export default router

