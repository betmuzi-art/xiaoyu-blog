import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { useDictStore } from '@/stores/dict'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Login.vue'),
    meta: { title: '登录', requiresAuth: false }
  },
  {
    // 重新加载页面用的中转路由
    path: '/redirect/:path(.*)',
    component: () => import('@/layout/AdminLayout.vue'),
    children: [
      {
        path: '',
        component: () => import('@/views/redirect/RedirectPage.vue'),
      }
    ]
  },
  {
    path: '/',
    component: () => import('@/layout/AdminLayout.vue'),
    meta: { requiresAuth: true },
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/Dashboard.vue'),
        meta: { title: '首页', icon: 'Odometer' }
      },
      {
        path: 'users',
        name: 'UserManage',
        component: () => import('@/views/user/UserManage.vue'),
        meta: { title: '用户管理', icon: 'User' }
      },
      {
        path: 'permissions',
        name: 'PermissionManage',
        component: () => import('@/views/permission/PermissionManage.vue'),
        meta: { title: '权限管理', icon: 'Lock' }
      },
      {
        path: 'articles',
        name: 'ArticleManage',
        component: () => import('@/views/article/ArticleManage.vue'),
        meta: { title: '文章管理', icon: 'Document', parent: '内容管理', permission: 'article:publish' }
      },
      {
        path: 'messages',
        name: 'MessageManage',
        component: () => import('@/views/message/MessageManage.vue'),
        meta: { title: '留言管理', icon: 'ChatDotRound', parent: '内容管理', permission: 'message:create' }
      },
      {
        path: 'moments',
        name: 'MomentManage',
        component: () => import('@/views/moment/MomentManage.vue'),
        meta: { title: '说说管理', icon: 'ChatLineSquare', parent: '内容管理', permission: 'message:create' }
      },
      {
        path: 'barrages',
        name: 'BarrageManage',
        component: () => import('@/views/barrage/BarrageManage.vue'),
        meta: { title: '弹幕管理', icon: 'Promotion', parent: '内容管理', permission: 'message:create' }
      },
      {
        path: 'categories',
        name: 'CategoryManage',
        component: () => import('@/views/category/CategoryManage.vue'),
        meta: { title: '分类管理', icon: 'Menu', parent: '内容管理' }
      },
      {
        path: 'albums',
        name: 'AlbumManage',
        component: () => import('@/views/album/AlbumManage.vue'),
        meta: { title: '相册管理', icon: 'Picture', parent: '内容管理' }
      },
      {
        path: 'audit/comments',
        name: 'CommentAudit',
        component: () => import('@/views/comment/CommentAudit.vue'),
        meta: { title: '评论审核', icon: 'ChatLineSquare', parent: '审核管理', permission: ['article:comment', 'message:comment'] }
      },
      {
        path: 'audit/content',
        name: 'ContentAudit',
        component: () => import('@/views/audit/ContentAudit.vue'),
        meta: { title: '内容审核', icon: 'Document', parent: '审核管理', permission: ['article:publish', 'message:create'] }
      },
      {
        path: 'settings/storage',
        name: 'StorageManage',
        component: () => import('@/views/storage/StorageManage.vue'),
        meta: { title: '存储配置', icon: 'FolderOpened' }
      },
      {
        path: 'settings/site',
        name: 'SiteSettings',
        component: () => import('@/views/settings/SiteSettings.vue'),
        meta: { title: '站点设置', icon: 'Monitor' }
      },
      {
        path: 'settings/security',
        name: 'SecuritySettings',
        component: () => import('@/views/settings/SecuritySettings.vue'),
        meta: { title: '安全设置', icon: 'Lock' }
      },
      {
        path: 'settings/frontend',
        name: 'FrontendSettings',
        component: () => import('@/views/settings/FrontendSettings.vue'),
        meta: { title: '前端配置', icon: 'Brush' }
      },
      {
        path: 'settings/levels',
        name: 'LevelSettings',
        component: () => import('@/views/settings/LevelSettings.vue'),
        meta: { title: '等级体系', icon: 'Trophy' }
      },
      {
        path: 'settings/oauth',
        name: 'OAuthSettings',
        component: () => import('@/views/settings/OAuthSettings.vue'),
        meta: { title: '第三方登录', icon: 'Link' }
      },
      {
        path: 'settings/ai',
        name: 'AiSettings',
        component: () => import('@/views/settings/AiSettings.vue'),
        meta: { title: 'AI 配置', icon: 'MagicStick' }
      },
      {
        path: 'settings/login-logs',
        name: 'LoginLogs',
        component: () => import('@/views/settings/LoginLogs.vue'),
        meta: { title: '登录日志', icon: 'Tickets' }
      },
      {
        path: 'settings/dict',
        name: 'DictManage',
        component: () => import('@/views/dict/DictManage.vue'),
        meta: { title: '字典管理', icon: 'Collection' }
      },
      {
        path: 'wallet',
        name: 'WalletManage',
        component: () => import('@/views/wallet/WalletManage.vue'),
        meta: { title: '钱包管理', icon: 'Wallet' }
      },
      {
        path: 'chat/groups',
        name: 'ChatGroupManage',
        component: () => import('@/views/chat/ChatGroupManage.vue'),
        meta: { title: '群组管理', icon: 'ChatDotRound', parent: '即时通讯' }
      },
      {
        path: 'chat/messages',
        name: 'ChatMessageManage',
        component: () => import('@/views/chat/ChatMessageManage.vue'),
        meta: { title: '消息管理', icon: 'Comment', parent: '即时通讯' }
      },
      {
        path: 'chat/friendships',
        name: 'ChatFriendManage',
        component: () => import('@/views/chat/ChatFriendManage.vue'),
        meta: { title: '好友管理', icon: 'Connection', parent: '即时通讯' }
      },
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

function hasRoutePermission(user: { roles?: string[]; permissions?: string[] } | null, required?: string | string[]): boolean {
  if (!required) return true
  if (!user) return false
  if (user.roles?.includes('ROLE_ADMIN')) return true

  const permissions = user.permissions || []
  if (permissions.includes('*:*:*')) return true

  const requiredList = Array.isArray(required) ? required : [required]
  return requiredList.some(code => permissions.includes(code))
}

// 路由守卫
router.beforeEach((to, _from, next) => {
  let siteName = 'BoardPro'
  try {
    const store = useSiteConfigStore()
    if (store.siteName) siteName = store.siteName
  } catch { /* pinia 未初始化时忽略 */ }

  const metaTitle = to.meta.title as string | undefined
  document.title = metaTitle ? `${metaTitle} - ${siteName} 后台` : `${siteName} 后台管理`

  const token = localStorage.getItem('admin_token')
  const userStr = localStorage.getItem('admin_user')

  if (to.meta.requiresAuth !== false) {
    if (!token || !userStr) {
      return next({ path: '/login', query: { redirect: to.fullPath } })
    }

    let user: { roles?: string[]; permissions?: string[] } | null = null
    try {
      const parsed = JSON.parse(userStr) as { roles?: string[]; permissions?: string[] } | null
      if (!parsed?.roles?.includes('ROLE_ADMIN')) {
        localStorage.removeItem('admin_token')
        localStorage.removeItem('admin_user')
        return next('/login')
      }
      user = parsed
    } catch {
      return next('/login')
    }

    const requiredPermission = to.meta.permission as string | string[] | undefined
    if (!hasRoutePermission(user, requiredPermission)) {
      return next('/dashboard')
    }

    const dictStore = useDictStore()
    if (!dictStore.loaded) {
      dictStore.load()
    }
  } else if (to.path === '/login' && token) {
    return next('/dashboard')
  }

  next()
})

export default router


