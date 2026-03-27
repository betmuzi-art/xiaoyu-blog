import type { RouteRecordRaw } from 'vue-router'

const messageRoutes: RouteRecordRaw[] = [
  {
    path: '/message/:id',
    name: 'MessageDetail',
    component: () => import('@/views/message/MessageDetail.vue'),
    meta: {
      title: '消息详情',
      requiresAuth: true
    }
  }
]

export default messageRoutes
