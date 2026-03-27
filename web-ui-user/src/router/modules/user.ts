import type { RouteRecordRaw } from 'vue-router'

const userRoutes: RouteRecordRaw[] = [
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/user/Profile.vue'),
    meta: {
      title: '个人中心',
      requiresAuth: true
    }
  },
  {
    path: '/user/:id',
    name: 'UserProfile',
    component: () => import('@/views/user/UserProfile.vue'),
    meta: {
      title: '用户主页',
      requiresAuth: false
    }
  },
  {
    path: '/user/:id/blog',
    name: 'UserBlog',
    component: () => import('@/views/user/UserProfile.vue'),
    meta: {
      title: '用户博客',
      requiresAuth: false
    }
  },
  {
    path: '/my-posts',
    name: 'MyPosts',
    component: () => import('@/views/user/MyPosts.vue'),
    meta: {
      title: '我的帖子',
      requiresAuth: true
    }
  },
  {
    path: '/my-likes',
    name: 'MyLikes',
    component: () => import('@/views/user/MyLikes.vue'),
    meta: {
      title: '我的点赞',
      requiresAuth: true
    }
  }
]

export default userRoutes
