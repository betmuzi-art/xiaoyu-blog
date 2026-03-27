import type { RouteRecordRaw } from 'vue-router'

const versionHistoryRoutes: RouteRecordRaw[] = [
  {
    path: '/version-history/:contentType/:contentId',
    name: 'VersionHistoryList',
    component: () => import('@/views/version-history/VersionHistoryList.vue'),
    meta: {
      title: '版本历史',
      requiresAuth: false
    }
  },
  {
    path: '/version-history/:contentType/:contentId/diff',
    name: 'VersionDiff',
    component: () => import('@/views/version-history/VersionDiff.vue'),
    meta: {
      title: '版本对比',
      requiresAuth: false
    }
  }
]

export default versionHistoryRoutes
