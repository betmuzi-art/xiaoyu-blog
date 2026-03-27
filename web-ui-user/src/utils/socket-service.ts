/**
 * WebSocket 客户端服务 (单例模式)
 * 
 * 功能：
 * - 单例模式，全局唯一实例
 * - 事件系统 (Pub/Sub)，支持多个监听器
 * - 自动心跳保活
 * - 断线自动重连
 * - 标准消息格式 {type, payload}
 * - Token 有效性验证
 */

import { isTokenValid } from './token-helper'
import { createAuthenticatedWebSocket } from './websocket-auth'

export interface SocketMessage {
  type: string
  payload: any
}

export type MessageCallback = (payload: any) => void

export interface SocketConfig {
  url?: string
  heartbeatInterval?: number
  heartbeatTimeout?: number
  reconnectInterval?: number
  maxReconnectAttempts?: number
  maxRetry?: number
  debug?: boolean
}

interface QueuedMessage {
  type: string
  payload: any
  retryCount: number
  timestamp: number
}

export class SocketService {
  private static instance: SocketService | null = null
  
  private ws: WebSocket | null = null
  private token: string | null = null
  private config: Required<SocketConfig>
  
  private _isConnected = false
  private _isConnecting = false
  
  private listeners: Map<string, MessageCallback[]> = new Map()
  
  private heartbeatTimer: number | null = null
  private heartbeatTimeoutTimer: number | null = null
  private missedHeartbeats = 0
  private readonly MAX_MISSED_HEARTBEATS = 3
  
  private reconnectTimer: number | null = null
  private reconnectAttempts = 0
  private shouldReconnect = true
  
  private hasEverConnected = false
  
  private messageQueue: QueuedMessage[] = []
  
  private constructor(config: SocketConfig = {}) {
    this.config = {
      url: config.url || this.getDefaultUrl(),
      heartbeatInterval: config.heartbeatInterval || 30000,
      heartbeatTimeout: config.heartbeatTimeout || 5000,
      reconnectInterval: config.reconnectInterval || 3000,
      maxReconnectAttempts: config.maxReconnectAttempts || Infinity,
      maxRetry: config.maxRetry || 3,
      debug: config.debug || false
    }
  }
  
  public static getInstance(config?: SocketConfig): SocketService {
    if (!SocketService.instance) {
      SocketService.instance = new SocketService(config)
    }
    return SocketService.instance
  }
  
  private getDefaultUrl(): string {
    if (typeof import.meta !== 'undefined' && import.meta.env?.VITE_WS_BASE_URL) {
      return import.meta.env.VITE_WS_BASE_URL
    }
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    return `${protocol}//${window.location.host}`
  }
  
  public connect(token: string): void {
    if (!token) return
    
    if (!isTokenValid(token)) {
      this.emit('_authError', { reason: 'Token invalid or expired' })
      return
    }
    
    if (this._isConnected || this._isConnecting) return
    
    this.token = token
    this.shouldReconnect = true
    this.reconnectAttempts = 0
    this.hasEverConnected = false
    
    this.doConnect()
  }
  
  private doConnect(): void {
    if (!this.token) return
    
    if (!isTokenValid(this.token)) {
      this.shouldReconnect = false
      this.emit('_authError', { reason: 'Token invalid or expired' })
      return
    }
    
    try {
      this.cleanup()
      const wsUrl = `${this.config.url}/ws/connect`
      
      this._isConnecting = true
      this.ws = createAuthenticatedWebSocket(wsUrl, this.token)
      
      this.ws.onopen = this.handleOpen.bind(this)
      this.ws.onmessage = this.handleMessage.bind(this)
      this.ws.onclose = this.handleClose.bind(this)
      this.ws.onerror = this.handleError.bind(this)
      
    } catch (_error) {
      this._isConnecting = false
      this.scheduleReconnect()
    }
  }
  
  private async handleOpen(): Promise<void> {
    this._isConnected = true
    this._isConnecting = false
    this.reconnectAttempts = 0
    this.missedHeartbeats = 0
    this.hasEverConnected = true
    
    try {
      const { useNetworkStore } = await import('@/stores/network')
      const { SocketStatus } = await import('@/stores/network')
      const networkStore = useNetworkStore()
      networkStore.setSocketStatus(SocketStatus.CONNECTED)
    } catch (_error) {
      // 忽略 store 导入错误
    }
    
    this.startHeartbeat()
    this.processMessageQueue()
    this.emit('_connected', {})
  }
  
  private handleMessage(event: MessageEvent): void {
    try {
      const message: SocketMessage = JSON.parse(event.data)
      
      if (message.type === 'HEARTBEAT') {
        this.handleHeartbeatResponse()
        return
      }
      
      if (message.type) {
        this.emit(message.type, message.payload)
      }
    } catch (_error) {
      // 解析消息失败
    }
  }
  
  private async handleClose(event: CloseEvent): Promise<void> {
    this._isConnected = false
    this._isConnecting = false
    
    try {
      const { useNetworkStore } = await import('@/stores/network')
      const { SocketStatus } = await import('@/stores/network')
      const networkStore = useNetworkStore()
      networkStore.setSocketStatus(SocketStatus.DISCONNECTED)
    } catch (_error) {
      // 忽略 store 导入错误
    }
    
    this.stopHeartbeat()
    this.emit('_disconnected', { code: event.code, reason: event.reason })
    
    if (event.code === 1003 || event.code === 1002) {
      this.shouldReconnect = false
      this.emit('_authError', { code: event.code, reason: event.reason })
      return
    }
    
    if (event.code === 1006 && !this.hasEverConnected && this.reconnectAttempts >= 2) {
      this.shouldReconnect = false
      this.emit('_authError', { code: event.code, reason: 'Handshake rejected' })
      return
    }
    
    if (event.code !== 1000 && this.shouldReconnect) {
      this.scheduleReconnect()
    }
  }
  
  private handleError(_event: Event): void {
    this._isConnecting = false
    this.emit('_error', _event)
  }
  
  public send(type: string, payload: any = {}): boolean {
    const message: QueuedMessage = {
      type,
      payload,
      retryCount: 0,
      timestamp: Date.now()
    }
    
    if (!this._isConnected) {
      this.messageQueue.push(message)
      return false
    }
    
    return this.sendMessage(message)
  }
  
  private sendMessage(message: QueuedMessage): boolean {
    try {
      if (!this.ws || this.ws.readyState !== WebSocket.OPEN) {
        throw new Error('WebSocket 未连接')
      }
      
      const data: SocketMessage = {
        type: message.type,
        payload: message.payload
      }
      
      this.ws.send(JSON.stringify(data))
      return true
      
    } catch (_error) {
      if (message.retryCount < this.config.maxRetry) {
        message.retryCount++
        this.messageQueue.push(message)
      } else {
        this.emit('_messageFailed', message)
      }
      
      return false
    }
  }
  
  private processMessageQueue(): void {
    if (this.messageQueue.length === 0) return
    
    const queue = [...this.messageQueue]
    this.messageQueue = []
    
    for (const message of queue) {
      if (!this.sendMessage(message)) {
        this.messageQueue.push(message)
      }
    }
  }
  
  public disconnect(): void {
    this.shouldReconnect = false
    this.stopHeartbeat()
    this.stopReconnect()
    
    if (this.ws) {
      try {
        this.ws.close(1000, '主动断开')
      } catch (_error) {
        // 忽略关闭错误
      }
      this.ws = null
    }
    
    this._isConnected = false
    this._isConnecting = false
    this.hasEverConnected = false
    this.token = null
  }
  
  public on(type: string, callback: MessageCallback): void {
    if (!this.listeners.has(type)) {
      this.listeners.set(type, [])
    }
    
    const callbacks = this.listeners.get(type)!
    if (!callbacks.includes(callback)) {
      callbacks.push(callback)
    }
  }
  
  public off(type: string, callback?: MessageCallback): void {
    if (!this.listeners.has(type)) return
    
    if (!callback) {
      this.listeners.delete(type)
    } else {
      const callbacks = this.listeners.get(type)!
      const index = callbacks.indexOf(callback)
      if (index > -1) {
        callbacks.splice(index, 1)
      }
      if (callbacks.length === 0) {
        this.listeners.delete(type)
      }
    }
  }
  
  private emit(type: string, payload: any): void {
    const callbacks = this.listeners.get(type)
    if (callbacks && callbacks.length > 0) {
      callbacks.forEach(callback => {
        try {
          callback(payload)
        } catch (_error) {
          // 忽略监听器执行错误
        }
      })
    }
  }
  
  private startHeartbeat(): void {
    this.stopHeartbeat()
    
    this.heartbeatTimer = window.setInterval(() => {
      if (this.missedHeartbeats >= this.MAX_MISSED_HEARTBEATS) {
        this.disconnect()
        this.scheduleReconnect()
        return
      }
      
      this.send('HEARTBEAT', {})
      this.missedHeartbeats++
      
      this.heartbeatTimeoutTimer = window.setTimeout(() => {
        this.missedHeartbeats++
      }, this.config.heartbeatTimeout)
      
    }, this.config.heartbeatInterval)
  }
  
  private stopHeartbeat(): void {
    if (this.heartbeatTimer !== null) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
    
    if (this.heartbeatTimeoutTimer !== null) {
      clearTimeout(this.heartbeatTimeoutTimer)
      this.heartbeatTimeoutTimer = null
    }
    
    this.missedHeartbeats = 0
  }
  
  private handleHeartbeatResponse(): void {
    this.missedHeartbeats = 0
    if (this.heartbeatTimeoutTimer !== null) {
      clearTimeout(this.heartbeatTimeoutTimer)
      this.heartbeatTimeoutTimer = null
    }
  }
  
  private async scheduleReconnect(): Promise<void> {
    if (!this.shouldReconnect) return
    
    if (this.reconnectAttempts >= this.config.maxReconnectAttempts) {
      this.emit('_maxReconnectAttemptsReached', { attempts: this.reconnectAttempts })
      return
    }
    
    this.stopReconnect()
    this.reconnectAttempts++
    
    try {
      const { useNetworkStore } = await import('@/stores/network')
      const { SocketStatus } = await import('@/stores/network')
      const networkStore = useNetworkStore()
      networkStore.setSocketStatus(SocketStatus.RECONNECTING)
      networkStore.setReconnectInfo(this.reconnectAttempts, this.config.maxReconnectAttempts)
    } catch (_error) {
      // 忽略 store 导入错误
    }
    
    this.emit('_reconnecting', { 
      attempt: this.reconnectAttempts, 
      maxAttempts: this.config.maxReconnectAttempts 
    })
    
    this.reconnectTimer = window.setTimeout(() => {
      this.doConnect()
    }, this.config.reconnectInterval)
  }
  
  private stopReconnect(): void {
    if (this.reconnectTimer !== null) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
  }
  
  private cleanup(): void {
    this.stopHeartbeat()
    this.stopReconnect()
    
    if (this.ws) {
      this.ws.onopen = null
      this.ws.onmessage = null
      this.ws.onclose = null
      this.ws.onerror = null
      
      if (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING) {
        try {
          this.ws.close()
        } catch (_error) {
          // 忽略关闭错误
        }
      }
      
      this.ws = null
    }
  }
  
  public get isConnected(): boolean {
    return this._isConnected
  }
  
  public get isConnecting(): boolean {
    return this._isConnecting
  }
  
  public get reconnectCount(): number {
    return this.reconnectAttempts
  }
  
  public updateConfig(config: Partial<SocketConfig>): void {
    this.config = {
      ...this.config,
      ...config
    }
  }
  
  public static destroy(): void {
    if (SocketService.instance) {
      SocketService.instance.disconnect()
      SocketService.instance.listeners.clear()
      SocketService.instance = null
    }
  }
}

export default SocketService.getInstance()
