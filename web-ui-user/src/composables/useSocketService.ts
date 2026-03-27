/**
 * WebSocket 服务 Composable
 * 
 * 这是对 SocketService 的 Vue 3 封装，提供响应式状态和便捷的使用方式
 * 
 * 使用示例：
 * ```typescript
 * const { 
 *   isConnected, 
 *   connect, 
 *   disconnect, 
 *   send, 
 *   on, 
 *   off 
 * } = useSocketService()
 * 
 * // 连接
 * connect(token)
 * 
 * // 监听消息
 * on('NOTIFICATION', (payload) => {
 *   console.log('收到通知:', payload)
 * })
 * ```
 */

import { ref, onUnmounted, computed } from 'vue'
import { SocketService, type MessageCallback } from '@/utils/socket-service'

export function useSocketService() {
  const socket = SocketService.getInstance()
  
  // 响应式状态
  const isConnected = ref(socket.isConnected)
  const isConnecting = ref(socket.isConnecting)
  const reconnectCount = ref(socket.reconnectCount)
  
  // 存储已注册的监听器，用于自动清理
  const registeredListeners = new Map<string, MessageCallback[]>()
  
  /**
   * 更新连接状态
   */
  const updateConnectionState = () => {
    isConnected.value = socket.isConnected
    isConnecting.value = socket.isConnecting
    reconnectCount.value = socket.reconnectCount
  }
  
  // 监听内部事件以更新状态
  const handleConnected = () => {
    updateConnectionState()
  }
  
  const handleDisconnected = () => {
    updateConnectionState()
  }
  
  const handleReconnecting = () => {
    updateConnectionState()
  }
  
  // 注册内部事件监听器
  socket.on('_connected', handleConnected)
  socket.on('_disconnected', handleDisconnected)
  socket.on('_reconnecting', handleReconnecting)
  
  /**
   * 连接 WebSocket
   */
  const connect = (token: string) => {
    socket.connect(token)
    updateConnectionState()
  }
  
  /**
   * 断开连接
   */
  const disconnect = () => {
    socket.disconnect()
    updateConnectionState()
  }
  
  /**
   * 发送消息
   */
  const send = (type: string, payload: any = {}) => {
    return socket.send(type, payload)
  }
  
  /**
   * 注册事件监听器
   */
  const on = (type: string, callback: MessageCallback) => {
    socket.on(type, callback)
    
    // 记录监听器，用于自动清理
    if (!registeredListeners.has(type)) {
      registeredListeners.set(type, [])
    }
    registeredListeners.get(type)!.push(callback)
  }
  
  /**
   * 移除事件监听器
   */
  const off = (type: string, callback?: MessageCallback) => {
    socket.off(type, callback)
    
    // 从记录中移除
    if (callback) {
      const callbacks = registeredListeners.get(type)
      if (callbacks) {
        const index = callbacks.indexOf(callback)
        if (index > -1) {
          callbacks.splice(index, 1)
        }
        if (callbacks.length === 0) {
          registeredListeners.delete(type)
        }
      }
    } else {
      registeredListeners.delete(type)
    }
  }
  
  /**
   * 连接状态文本
   */
  const connectionStatus = computed(() => {
    if (isConnected.value) return '已连接'
    if (isConnecting.value) return '连接中...'
    if (reconnectCount.value > 0) return `重连中 (${reconnectCount.value})`
    return '未连接'
  })
  
  /**
   * 组件卸载时自动清理监听器
   */
  onUnmounted(() => {
    // 移除所有已注册的监听器
    registeredListeners.forEach((callbacks, type) => {
      callbacks.forEach(callback => {
        socket.off(type, callback)
      })
    })
    registeredListeners.clear()
    
    // 移除内部事件监听器
    socket.off('_connected', handleConnected)
    socket.off('_disconnected', handleDisconnected)
    socket.off('_reconnecting', handleReconnecting)
  })
  
  return {
    // 状态
    isConnected,
    isConnecting,
    reconnectCount,
    connectionStatus,
    
    // 方法
    connect,
    disconnect,
    send,
    on,
    off
  }
}
