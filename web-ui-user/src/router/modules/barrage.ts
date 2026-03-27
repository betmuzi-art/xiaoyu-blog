import type { RouteRecordRaw } from 'vue-router'

const barrageRoutes: RouteRecordRaw[] = [
  {
    path: '/barrage',
    name: 'Barrage',
    component: () => import('@/views/barrage/Barrage.vue'),
    meta: {
      title: '弹幕墙 - BoardPro',
      requiresAuth: false,
      transition: 'fade',
      stableBackdrop: true,
      immersiveShell: true
    }
  }
]

export default barrageRoutes
