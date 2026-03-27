import type { RouteRecordRaw } from 'vue-router'

const momentRoutes: RouteRecordRaw[] = [
  {
    path: '/moments',
    name: 'Moments',
    component: () => import('@/views/moment/Moment.vue'),
    meta: {
      title: '说说 - BoardPro',
      requiresAuth: false,
      transition: 'fade'
    }
  }
]

export default momentRoutes
