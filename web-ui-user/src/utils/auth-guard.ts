/**
 * 认证守卫
 *
 * 功能：
 * - 检查用户登录状态
 * - 验证 Token 有效性
 * - 自动清理过期的 Token
 * - 提供路由守卫功能
 */

import { isTokenValid } from './token-helper'
import { getAuthToken } from './auth-storage'
import { clearAppStorage } from './storage'
import { useUserStore } from '@/stores/user'
import { useNotificationStore } from '@/stores/notification'
import { useChatStore } from '@/stores/chat'
import type { Router } from 'vue-router'

/**
 * 检查并清理过期的 Token
 * @returns true 表示 Token 有效，false 表示 Token 无效或已过期
 */
export function checkAndCleanExpiredToken(): boolean {
  const token = getAuthToken()
  
  if (!token) return false

  if (!isTokenValid(token)) {
    clearAppStorage()

    try {
      const userStore = useUserStore()
      userStore.logout()
    } catch (_error) {
      // 清理用户状态失败
    }

    return false
  }

  return true
}

/**
 * 安装路由守卫
 */
export function setupAuthGuard(router: Router): void {
  router.beforeEach((to, _from, next) => {
    const whiteList = ['/login', '/register', '/about', '/404', '/403']
    
    if (whiteList.includes(to.path)) {
      next()
      return
    }
    
    const isValid = checkAndCleanExpiredToken()
    
    if (!isValid) {
      next({
        path: '/login',
        query: { redirect: to.fullPath }
      })
      return
    }
    
    next()
  })
}

/**
 * 初始化认证状态
 * 在应用启动时调用，检查并清理过期的 Token
 */
export function initAuthState(): void {
  const isValid = checkAndCleanExpiredToken()
  
  if (!isValid) return
  
  try {
    const token = getAuthToken()
    if (token) {
      const notificationStore = useNotificationStore()
      notificationStore.initNotifications(token)
    }
  } catch (_error) {
    // 初始化通知系统失败
  }
}

/**
 * 登出并清理所有状态
 */
export async function logout(): Promise<void> {
  try {
    const userStore = useUserStore()
    const notificationStore = useNotificationStore()
    const chatStore = useChatStore()
    
    notificationStore.disconnect()
    notificationStore.reset()
    chatStore.reset()
    await userStore.logout()
  } catch (_error) {
    // 清理状态失败
  }

  clearAppStorage()
  window.location.href = '/login'
}

/**
 * 处理认证错误（Token 过期等）
 */
export async function handleAuthError(message: string = '登录已过期，请重新登录'): Promise<void> {
  alert(message)
  await logout()
}
