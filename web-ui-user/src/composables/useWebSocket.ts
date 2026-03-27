import { ref } from 'vue'
import { useUserStore } from '@/stores/user'
import { useToast } from './useToast'
import { useNotificationSound } from './useNotificationSound'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { createAuthenticatedWebSocket } from '@/utils/websocket-auth'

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

// 全局状态，确保所有组件共享同一个 WebSocket 连接和通知数据
const ws = ref<WebSocket | null>(null)
const isConnected = ref(false)
const notifications = ref<NotificationData[]>([])
const unreadCount = ref(0)
let heartbeatInterval: number | null = null

export function useWebSocket() {
  const userStore = useUserStore()
  const { info: showToastInfo } = useToast()
  const { playNotificationByType } = useNotificationSound()

  const connect = () => {
    if (!userStore.token) {
      return
    }

    // 如果已经有连接且状态正常，不重复连接
    if (ws.value?.readyState === WebSocket.OPEN) {
      return
    }

    // 如果正在连接中，也不重复连接
    if (ws.value?.readyState === WebSocket.CONNECTING) {
      return
    }

    try {
      // 清理旧连接
      if (ws.value) {
        ws.value.close()
        ws.value = null
      }

      // 根据环境变量动态配置 WebSocket 地址
      const wsBaseUrl = import.meta.env.VITE_WS_BASE_URL || 'ws://localhost:8080'
      const wsUrl = `${wsBaseUrl}/ws/connect`

      ws.value = createAuthenticatedWebSocket(wsUrl, userStore.token)

      ws.value.onopen = () => {
        isConnected.value = true

        // 清除旧的心跳包定时器
        if (heartbeatInterval) {
          clearInterval(heartbeatInterval)
          heartbeatInterval = null
        }

        // 启动新的心跳包定时器
        heartbeatInterval = setInterval(sendHeartbeat, 30000)
      }

      ws.value.onmessage = (event) => {
        try {
          const notification: NotificationData = JSON.parse(event.data)

          // 添加到通知列表
          notifications.value.unshift(notification)
          unreadCount.value++

          // 显示弹窗提醒
          showToastInfo(notification.message, 4000)

          // 播放通知音效
          playNotificationByType(notification.type)
        } catch (error) {
          console.error('WebSocket: 解析消息失败', error)
        }
      }

      ws.value.onclose = (event) => {
        isConnected.value = false

        // 清除心跳包
        if (heartbeatInterval) {
          clearInterval(heartbeatInterval)
          heartbeatInterval = null
        }
        
        // 处理特定的关闭码
        if (event.code === 1003) {
          // Token 无效或已过期
          ElMessage.error({
            message: '登录已过期，请重新登录',
            duration: 3000,
            showClose: true
          })
          
          // 清除用户信息
          userStore.logout()
          
          // 跳转到登录页
          setTimeout(() => {
            router.push('/login')
          }, 1000)
        } else if (event.code !== 1000 && userStore.token) {
          // 如果不是主动关闭且有 token，尝试重连
          setTimeout(() => {
            connect()
          }, 3000)
        }
      }

      ws.value.onerror = (error) => {
        isConnected.value = false
        console.error('WebSocket: 连接错误', error)
        
        // 显示错误提示（但不要太频繁）
        if (userStore.token) {
          ElMessage.warning({
            message: 'WebSocket 连接失败，将自动重试',
            duration: 2000,
            showClose: true
          })
        }
      }
    } catch (error) {
      console.error('WebSocket: 创建连接失败', error)
    }
  }

  const disconnect = () => {
    // 清除心跳包定时器
    if (heartbeatInterval) {
      clearInterval(heartbeatInterval)
      heartbeatInterval = null
    }

    // 关闭连接
    if (ws.value) {
      ws.value.close(1000, '主动断开连接')
      ws.value = null
      isConnected.value = false
    }
  }

  const sendHeartbeat = () => {
    if (ws.value?.readyState === WebSocket.OPEN) {
      ws.value.send(JSON.stringify({ type: 'heartbeat' }))
    }
  }

  return {
    connect,
    disconnect,
    isConnected,
    notifications,
    unreadCount
  }
}
