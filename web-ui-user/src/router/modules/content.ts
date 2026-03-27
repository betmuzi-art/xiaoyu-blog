import type { RouteRecordRaw } from 'vue-router'

const contentRoutes: RouteRecordRaw[] = [
  {
    path: '/blog',
    redirect: '/'
  },
  {
    path: '/blog/article/:id',
    name: 'ArticleDetail',
    component: () => import('@/views/content/ArticleDetail.vue'),
    meta: {
      title: '文章详情',
      requiresAuth: false
    }
  },
  {
    path: '/blog/columns',
    name: 'ColumnList',
    component: () => import('@/views/content/ColumnList.vue'),
    meta: {
      title: '全部专栏',
      requiresAuth: false
    }
  },
  {
    path: '/blog/column/:id',
    name: 'ColumnDetail',
    component: () => import('@/views/content/ColumnDetail.vue'),
    meta: {
      title: '专栏详情',
      requiresAuth: false
    }
  },
  // 兼容旧路由（重定向）
  {
    path: '/article/:id',
    redirect: to => `/blog/article/${to.params.id}`
  },
  {
    path: '/column/:id',
    redirect: to => `/blog/column/${to.params.id}`
  }
]

export default contentRoutes
