import type { RouteRecordRaw } from 'vue-router'

const galleryRoutes: RouteRecordRaw[] = [
  {
    path: '/gallery',
    name: 'Gallery',
    component: () => import('@/views/gallery/Gallery.vue'),
    meta: {
      title: '相册集 - BoardPro',
      requiresAuth: false,
      transition: 'fade'
    }
  }
]

export default galleryRoutes
