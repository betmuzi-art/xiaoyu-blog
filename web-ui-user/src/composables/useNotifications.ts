/**
 * 通知管理 Composable
 * 
 * 基于新的 SocketService 实现通知功能
 * 替代旧版 useWebSocket 中的通知逻辑
 */

import { ref, computed } from 'vue'
import { useSocketService } from './useSocketService'
import { useToast } from './useToast'
import { useNotificationSound } from './useNotificationSound'

export interface NotificationData {
  id: number
  type: 'LIKE' | 'COMMENT'
  fromUserNickname: string
  messageId: number
  messageContent: string
  commentContent?: string
  isRead: boolean
  createTime: string
  message: string
}

// 全局状态，确保所有组件共享同一份通知数据
const notifications = ref<NotificationData[]>([])
const unreadCount = ref(0)

let isInitialized = false

export function useNotifications() {
  const { isConnected, connect, on } = useSocketService()
  const { info: showToastInfo } = useToast()
  const { playNotificationByType } = useNotificationSound()
  
  /**
   * 初始化通知系统
   */
  const initNotifications = (token: string) => {
    if (isInitialized) {
      return
    }

    // 连接 WebSocket
    connect(token)
    
    // 监听通知消息（只注册一次）
    on('NOTIFICATION', handleNotification)
    
    // 监听认证错误
    on('_authError', handleAuthError)
    
    isInitialized = true
  }
  
  /**
   * 处理收到的通知
   */
  const handleNotification = (payload: NotificationData) => {

    // 添加到通知列表
    notifications.value.unshift(payload)
    
    // 更新未读数量
    if (!payload.isRead) {
      unreadCount.value++
    }
    
    // 显示弹窗提醒
    showToastInfo(payload.message, 4000)
    
    // 播放通知音效
    playNotificationByType(payload.type)
  }
  
  /**
   * 处理认证错误
   */
  const handleAuthError = () => {
    console.error('[Notifications] 认证失败，Token 可能已过期')
    // 这里可以触发登出逻辑或显示错误提示
  }
  
  /**
   * 标记通知为已读
   */
  const markAsRead = (notificationId: number) => {
    const notification = notifications.value.find(n => n.id === notificationId)
    if (notification) {
      if (!notification.isRead) {
        notification.isRead = true
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
    }
  }
  
  /**
   * 标记所有通知为已读
   */
  const markAllAsRead = () => {
    notifications.value.forEach(n => {
      n.isRead = true
    })
    unreadCount.value = 0
  }
  
  /**
   * 清空通知列表
   */
  const clearNotifications = () => {
    notifications.value = []
    unreadCount.value = 0
  }
  
  /**
   * 移除指定通知
   */
  const removeNotification = (notificationId: number) => {
    const index = notifications.value.findIndex(n => n.id === notificationId)
    if (index > -1) {
      const notification = notifications.value[index]
      if (notification && !notification.isRead) {
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
      notifications.value.splice(index, 1)
    }
  }
  
  /**
   * 获取未读通知
   */
  const unreadNotifications = computed(() => {
    return notifications.value.filter(n => !n.isRead)
  })
  
  /**
   * 获取已读通知
   */
  const readNotifications = computed(() => {
    return notifications.value.filter(n => n.isRead)
  })
  
  return {
    // 状态
    notifications,
    unreadCount,
    unreadNotifications,
    readNotifications,
    isConnected,
    
    // 方法
    initNotifications,
    markAsRead,
    markAllAsRead,
    clearNotifications,
    removeNotification
  }
}
