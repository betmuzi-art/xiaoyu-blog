/**
 * 通知管理 Store
 * 
 * 基于新的 SocketService 实现通知功能
 * 替代旧版 useWebSocket 中的通知逻辑
 */

import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import { SocketService } from '@/utils/socket-service'
import { getAuthToken } from '@/utils/auth-storage'
import { useToast } from '@/composables/useToast'
import { useNotificationSound } from '@/composables/useNotificationSound'
import { clearAppStorage } from '@/utils/storage'
import type { NotificationData } from '@/types/socket'

export const useNotificationStore = defineStore('notification', () => {
  const socket = SocketService.getInstance()
  const { info: showToastInfo } = useToast()
  const { playNotificationByType } = useNotificationSound()
  
  // ==================== State ====================
  
  const notifications = ref<NotificationData[]>([])
  const unreadCount = ref(0)
  const isInitialized = ref(false)
  
  // ==================== Getters ====================
  
  const unreadNotifications = computed(() => {
    return notifications.value.filter(n => !n.isRead)
  })
  
  const readNotifications = computed(() => {
    return notifications.value.filter(n => n.isRead)
  })
  
  const hasUnread = computed(() => {
    return unreadCount.value > 0
  })
  
  // ==================== Actions ====================
  
  const initNotifications = (token: string) => {
    if (isInitialized.value) return
    if (!token || token.trim() === '') return
    
    socket.connect(token)
    
    socket.on('NOTIFICATION', handleNotification)
    socket.on('_connected', handleConnected)
    socket.on('_disconnected', handleDisconnected)
    socket.on('_authError', handleAuthError)
    
    isInitialized.value = true
  }
  
  const handleNotification = (payload: NotificationData) => {
    notifications.value.unshift(payload)
    
    if (!payload.isRead) {
      unreadCount.value++
    }
    
    showToastInfo(payload.message, 4000)
    playNotificationByType(payload.type)
    sendAcknowledge(payload.id)
  }
  
  const handleConnected = () => {
    // 连接成功
  }
  
  const handleDisconnected = (_data: { code: number; reason: string }) => {
    // 连接断开
  }
  
  /**
   * 处理认证错误
   * 
   * WebSocket 认证失败不一定意味着 token 真的无效（可能是网络抖动或时序问题）。
   * 先通过 HTTP 接口验证 token，只有 HTTP 也返回 401 时才执行登出。
   */
  const handleAuthError = async () => {
    try {
      const { default: axios } = await import('axios')
      const token = getAuthToken()
      if (token) {
        const response = await axios.get(
          `${import.meta.env.VITE_API_BASE_URL || '/api'}/auth/me`,
          { headers: { 'Authorization': `Bearer ${token}` } }
        )
        if (response.data?.code === 200) {
          isInitialized.value = false
          setTimeout(() => {
            const currentToken = getAuthToken()
            if (currentToken) {
              initNotifications(currentToken)
            }
          }, 3000)
          return
        }
      }
    } catch (_error: any) {
      // HTTP 也失败了（401），token 确实无效
    }
    
    reset()
    showToastInfo('登录已过期，请重新登录', 5000)

    setTimeout(() => {
      clearAppStorage()
      window.location.href = '/login'
    }, 2000)
  }
  
  const sendAcknowledge = (notificationId: number) => {
    socket.send('NOTIFICATION', {
      action: 'ACK',
      notificationId
    })
  }
  
  const markAsRead = (notificationId: number) => {
    const notification = notifications.value.find(n => n.id === notificationId)
    if (!notification || notification.isRead) return
    
    notification.isRead = true
    unreadCount.value = Math.max(0, unreadCount.value - 1)
    
    socket.send('NOTIFICATION', {
      action: 'MARK_READ',
      notificationId
    })
  }
  
  const markAllAsRead = () => {
    notifications.value.forEach(n => {
      n.isRead = true
    })
    unreadCount.value = 0
    
    socket.send('NOTIFICATION', {
      action: 'MARK_ALL_READ'
    })
  }
  
  const clearNotifications = () => {
    notifications.value = []
    unreadCount.value = 0
  }
  
  const removeNotification = (notificationId: number) => {
    const index = notifications.value.findIndex(n => n.id === notificationId)
    if (index === -1) return
    
    const notification = notifications.value[index]
    if (notification && !notification.isRead) {
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    }
    
    notifications.value.splice(index, 1)
  }
  
  const addNotifications = (notificationList: NotificationData[]) => {
    notifications.value.push(...notificationList)
    unreadCount.value = notifications.value.filter(n => !n.isRead).length
  }
  
  const setNotifications = (notificationList: NotificationData[]) => {
    notifications.value = notificationList
    unreadCount.value = notifications.value.filter(n => !n.isRead).length
  }
  
  const disconnect = () => {
    socket.disconnect()
    isInitialized.value = false
  }
  
  const reset = () => {
    notifications.value = []
    unreadCount.value = 0
    isInitialized.value = false
  }
  
  return {
    notifications,
    unreadCount,
    isInitialized,
    unreadNotifications,
    readNotifications,
    hasUnread,
    initNotifications,
    markAsRead,
    markAllAsRead,
    clearNotifications,
    removeNotification,
    addNotifications,
    setNotifications,
    disconnect,
    reset
  }
})
