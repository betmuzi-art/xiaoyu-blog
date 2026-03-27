/**
 * WebSocket 客户端服务 (单例模式) - Phase 4 增强版
 * 
 * 功能：
 * - 单例模式，全局唯一实例
 * - 事件系统 (Pub/Sub)，支持多个监听器
 * - 自动心跳保活（增强版：心跳失败检测）
 * - 断线自动重连
 * - **重连后自动拉取断线期间的消息（Phase 4 新增）**
 * - 标准消息格式 {type, payload}
 * 
 * Phase 4 新增功能：
 * 1. 记录断线时间戳
 * 2. 重连成功后自动调用 fetchDiff API
 * 3. 防止消息丢失
 * 4. 心跳失败检测（3 次心跳无响应则主动断开重连）
 * 
 * 使用示例：
 * ```typescript
 * import SocketService from '@/utils/socket-service-enhanced'
 * 
 * // 连接
 * SocketService.connect(token)
 * 
 * // 监听消息
 * SocketService.on('CHAT_MSG', (payload) => {
 *   console.log('收到消息:', payload)
 * })
 * 
 * // 发送消息
 * SocketService.send('CHAT_MSG', { receiverId: 123, content: 'Hello!' })
 * 
 * // 断开连接
 * SocketService.disconnect()
 * ```
 */

import { get } from './request'
import { createAuthenticatedWebSocket } from './websocket-auth'

export interface SocketMessage {
  type: string
  payload: any
}

export type MessageCallback = (payload: any) => void

export interface SocketConfig {
  /** WebSocket 服务器地址 */
  url?: string
  /** 心跳间隔（毫秒），默认 30000 */
  heartbeatInterval?: number
  /** 心跳超时时间（毫秒），默认 10000 */
  heartbeatTimeout?: number
  /** 最大心跳失败次数，默认 3 */
  maxHeartbeatFailures?: number
  /** 重连间隔（毫秒），默认 3000 */
  reconnectInterval?: number
  /** 最大重连次数，默认 Infinity */
  maxReconnectAttempts?: number
  /** 是否启用调试日志，默认 false */
  debug?: boolean
  /** 是否启用重连补发，默认 true */
  enableFetchDiff?: boolean
}

/**
 * 断线期间的消息差异
 */
export interface MessageDiff {
  messages: any[]
  unreadCounts: Record<string, number>
  notifications: any[]
}

export class SocketService {
  private static instance: SocketService | null = null
  
  private ws: WebSocket | null = null
  private token: string | null = null
  private config: Required<SocketConfig>
  
  // 连接状态
  private _isConnected = false
  private _isConnecting = false
  
  // 事件监听器 Map: type -> callbacks[]
  private listeners: Map<string, MessageCallback[]> = new Map()
  
  // 心跳定时器
  private heartbeatTimer: number | null = null
  private heartbeatTimeoutTimer: number | null = null
  private heartbeatFailureCount = 0
  private lastHeartbeatTime = 0
  
  // 重连相关
  private reconnectTimer: number | null = null
  private reconnectAttempts = 0
  private shouldReconnect = true
  
  // Phase 4: 断线时间戳（用于重连后拉取消息）
  private disconnectTimestamp: number | null = null
  
  // Phase 4: 是否正在拉取断线期间的消息
  private isFetchingDiff = false

  /**
   * 私有构造函数，防止外部实例化
   */
  private constructor(config: SocketConfig = {}) {
    this.config = {
      url: config.url || this.getDefaultUrl(),
      heartbeatInterval: config.heartbeatInterval || 30000,
      heartbeatTimeout: config.heartbeatTimeout || 10000,
      maxHeartbeatFailures: config.maxHeartbeatFailures || 3,
      reconnectInterval: config.reconnectInterval || 3000,
      maxReconnectAttempts: config.maxReconnectAttempts || Infinity,
      debug: config.debug || false,
      enableFetchDiff: config.enableFetchDiff !== false // 默认启用
    }
  }
  
  /**
   * 获取单例实例
   */
  public static getInstance(config?: SocketConfig): SocketService {
    if (!SocketService.instance) {
      SocketService.instance = new SocketService(config)
    }
    return SocketService.instance
  }
  
  /**
   * 获取默认 WebSocket URL
   */
  private getDefaultUrl(): string {
    // 优先从环境变量读取
    if (typeof import.meta !== 'undefined' && import.meta.env?.VITE_WS_BASE_URL) {
      return import.meta.env.VITE_WS_BASE_URL
    }
    // 根据当前页面协议和主机动态生成
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    return `${protocol}//${window.location.host}`
  }
  
  /**
   * 调试日志
   */
  private log(...args: any[]): void {
    // 调试日志已禁用
  }
  
  /**
   * 错误日志
   */
  private error(...args: any[]): void {
    console.error('[SocketService]', ...args)
  }
  
  /**
   * 连接 WebSocket
   * @param token JWT Token
   */
  public connect(token: string): void {
    if (!token) {
      this.error('连接失败: token 为空')
      return
    }
    
    // 如果已经连接或正在连接，不重复连接
    if (this._isConnected) {
      this.log('已连接，跳过重复连接')
      return
    }
    
    if (this._isConnecting) {
      this.log('正在连接中，跳过重复连接')
      return
    }
    
    this.token = token
    this.shouldReconnect = true
    this.reconnectAttempts = 0
    
    this.doConnect()
  }
  
  /**
   * 执行连接
   */
  private doConnect(): void {
    if (!this.token) {
      this.error('连接失败: token 为空')
      return
    }
    
    try {
      // 清理旧连接
      this.cleanup()
      
      // 构建 WebSocket URL
      const wsUrl = `${this.config.url}/ws/connect`
      
      this.log('开始连接...', wsUrl)
      this._isConnecting = true
      
      // 创建 WebSocket 连接
      this.ws = createAuthenticatedWebSocket(wsUrl, this.token)
      
      // 绑定事件处理器
      this.ws.onopen = this.handleOpen.bind(this)
      this.ws.onmessage = this.handleMessage.bind(this)
      this.ws.onclose = this.handleClose.bind(this)
      this.ws.onerror = this.handleError.bind(this)
      
    } catch (error) {
      this.error('创建连接失败:', error)
      this._isConnecting = false
      this.scheduleReconnect()
    }
  }
  
  /**
   * 处理连接打开
   */
  private handleOpen(): void {
    this._isConnected = true
    this._isConnecting = false
    this.reconnectAttempts = 0
    this.heartbeatFailureCount = 0
    
    this.log('连接成功')
    
    // 启动心跳
    this.startHeartbeat()
    
    // Phase 4: 如果是重连，拉取断线期间的消息
    if (this.disconnectTimestamp && this.config.enableFetchDiff) {
      this.fetchDiffMessages()
    }
    
    // 触发连接成功事件
    this.emit('_connected', {})
  }
  
  /**
   * Phase 4: 拉取断线期间的消息
   * 
   * 为什么需要这个功能：
   * 1. WebSocket 断线期间，服务器发送的消息会丢失
   * 2. 重连后需要补发这些消息，保证数据完整性
   * 3. 使用 REST API 拉取，避免 WebSocket 推送压力
   * 
   * 拉取策略：
   * 1. 记录断线时间戳
   * 2. 重连成功后，调用 /api/chat/diff?since={timestamp}
   * 3. 服务器返回断线期间的所有消息
   * 4. 前端逐条触发消息事件，模拟实时推送
   */
  private async fetchDiffMessages(): Promise<void> {
    if (!this.disconnectTimestamp || this.isFetchingDiff) {
      return
    }
    
    try {
      this.isFetchingDiff = true
      const since = this.disconnectTimestamp
      
      this.log('开始拉取断线期间的消息, since:', new Date(since).toISOString())
      
      // 调用 REST API 拉取消息差异
      const response = await get<MessageDiff>('/chat/diff', {
        params: { since }
      })
      
      if (response.code === 200 && response.data) {
        const diff = response.data
        
        this.log('拉取到断线期间的消息:', {
          messages: diff.messages?.length || 0,
          notifications: diff.notifications?.length || 0
        })
        
        // 逐条触发消息事件
        if (diff.messages && diff.messages.length > 0) {
          diff.messages.forEach(message => {
            // 根据消息类型触发对应事件
            if (message.sessionType === 'PRIVATE') {
              this.emit('CHAT_MSG', message)
            } else if (message.sessionType === 'GROUP') {
              this.emit('GROUP_MSG', message)
            }
          })
        }
        
        // 触发通知事件
        if (diff.notifications && diff.notifications.length > 0) {
          diff.notifications.forEach(notification => {
            this.emit('NOTIFICATION', notification)
          })
        }
        
        // 更新未读数
        if (diff.unreadCounts) {
          this.emit('_unreadCountsUpdate', diff.unreadCounts)
        }
        
        // 触发补发完成事件
        this.emit('_diffFetched', diff)
        
        this.log('断线期间的消息已补发完成')
      }
      
      // 清空断线时间戳
      this.disconnectTimestamp = null
      
    } catch (error) {
      this.error('拉取断线期间的消息失败:', error)
      // 不抛出异常，避免影响正常使用
    } finally {
      this.isFetchingDiff = false
    }
  }
  
  /**
   * 处理接收消息
   */
  private handleMessage(event: MessageEvent): void {
    try {
      const message: SocketMessage = JSON.parse(event.data)
      
      this.log('收到消息:', message)
      
      // Phase 4: 处理心跳响应
      if (message.type === 'HEARTBEAT_ACK') {
        this.handleHeartbeatAck()
        return
      }
      
      // 触发对应类型的监听器
      if (message.type) {
        this.emit(message.type, message.payload)
      }
      
    } catch (error) {
      this.error('解析消息失败:', error, event.data)
    }
  }
  
  /**
   * Phase 4: 处理心跳响应
   * 
   * 为什么需要心跳响应：
   * 1. 检测连接是否真正可用（不只是 TCP 连接）
   * 2. 及时发现"僵尸连接"（连接存在但无法通信）
   * 3. 主动断开重连，避免消息丢失
   */
  private handleHeartbeatAck(): void {
    // 清除心跳超时定时器
    if (this.heartbeatTimeoutTimer !== null) {
      clearTimeout(this.heartbeatTimeoutTimer)
      this.heartbeatTimeoutTimer = null
    }
    
    // 重置失败计数
    this.heartbeatFailureCount = 0
    this.lastHeartbeatTime = Date.now()
    
    this.log('收到心跳响应')
  }
  
  /**
   * 处理连接关闭
   */
  private handleClose(event: CloseEvent): void {
    this._isConnected = false
    this._isConnecting = false
    
    this.log('连接关闭:', event.code, event.reason)
    
    // Phase 4: 记录断线时间戳
    if (!this.disconnectTimestamp) {
      this.disconnectTimestamp = Date.now()
      this.log('记录断线时间:', new Date(this.disconnectTimestamp).toISOString())
    }
    
    // 停止心跳
    this.stopHeartbeat()
    
    // 触发断开连接事件
    this.emit('_disconnected', { code: event.code, reason: event.reason })
    
    // 处理特定的关闭码
    if (event.code === 1003 || event.code === 1002) {
      // Token 无效或协议错误，不重连
      this.log('Token 无效或协议错误，不重连')
      this.shouldReconnect = false
      this.emit('_authError', { code: event.code, reason: event.reason })
      return
    }
    
    // 如果不是主动关闭且允许重连，尝试重连
    if (event.code !== 1000 && this.shouldReconnect) {
      this.scheduleReconnect()
    }
  }
  
  /**
   * 处理连接错误
   */
  private handleError(event: Event): void {
    this._isConnecting = false
    this.error('连接错误:', event)
    
    // 触发错误事件
    this.emit('_error', event)
  }
  
  /**
   * 发送消息
   * @param type 消息类型
   * @param payload 消息负载
   */
  public send(type: string, payload: any = {}): boolean {
    if (!this._isConnected || !this.ws || this.ws.readyState !== WebSocket.OPEN) {
      this.error('发送失败: WebSocket 未连接')
      return false
    }
    
    try {
      const message: SocketMessage = { type, payload }
      this.ws.send(JSON.stringify(message))
      this.log('发送消息:', message)
      return true
    } catch (error) {
      this.error('发送消息失败:', error)
      return false
    }
  }
  
  /**
   * 断开连接
   */
  public disconnect(): void {
    this.log('主动断开连接')
    
    this.shouldReconnect = false
    this.disconnectTimestamp = null // 主动断开不记录时间戳
    
    // 清理定时器
    this.stopHeartbeat()
    this.stopReconnect()
    
    // 关闭连接
    if (this.ws) {
      try {
        this.ws.close(1000, '主动断开')
      } catch (error) {
        this.error('关闭连接失败:', error)
      }
      this.ws = null
    }
    
    this._isConnected = false
    this._isConnecting = false
    this.token = null
  }
  
  /**
   * 注册事件监听器
   * @param type 消息类型
   * @param callback 回调函数
   */
  public on(type: string, callback: MessageCallback): void {
    if (!this.listeners.has(type)) {
      this.listeners.set(type, [])
    }
    
    const callbacks = this.listeners.get(type)!
    if (!callbacks.includes(callback)) {
      callbacks.push(callback)
      this.log(`注册监听器: ${type}, 当前数量: ${callbacks.length}`)
    }
  }
  
  /**
   * 移除事件监听器
   * @param type 消息类型
   * @param callback 回调函数（可选，不传则移除该类型的所有监听器）
   */
  public off(type: string, callback?: MessageCallback): void {
    if (!this.listeners.has(type)) {
      return
    }
    
    if (!callback) {
      // 移除该类型的所有监听器
      this.listeners.delete(type)
      this.log(`移除所有监听器: ${type}`)
    } else {
      // 移除特定的监听器
      const callbacks = this.listeners.get(type)!
      const index = callbacks.indexOf(callback)
      if (index > -1) {
        callbacks.splice(index, 1)
        this.log(`移除监听器: ${type}, 剩余数量: ${callbacks.length}`)
      }
      
      // 如果没有监听器了，删除该类型
      if (callbacks.length === 0) {
        this.listeners.delete(type)
      }
    }
  }
  
  /**
   * 触发事件
   * @param type 消息类型
   * @param payload 消息负载
   */
  private emit(type: string, payload: any): void {
    const callbacks = this.listeners.get(type)
    if (callbacks && callbacks.length > 0) {
      this.log(`触发事件: ${type}, 监听器数量: ${callbacks.length}`)
      callbacks.forEach(callback => {
        try {
          callback(payload)
        } catch (error) {
          this.error(`执行监听器失败 [${type}]:`, error)
        }
      })
    }
  }
  
  /**
   * Phase 4: 启动心跳（增强版）
   * 
   * 增强功能：
   * 1. 发送心跳后启动超时定时器
   * 2. 如果超时未收到响应，增加失败计数
   * 3. 连续失败 3 次，主动断开重连
   */
  private startHeartbeat(): void {
    this.stopHeartbeat()
    
    this.heartbeatTimer = window.setInterval(() => {
      // 发送心跳
      const success = this.send('HEARTBEAT', {})
      
      if (success) {
        // 启动超时定时器
        this.heartbeatTimeoutTimer = window.setTimeout(() => {
          this.handleHeartbeatTimeout()
        }, this.config.heartbeatTimeout)
      }
    }, this.config.heartbeatInterval)
    
    this.log('心跳已启动, 间隔:', this.config.heartbeatInterval, 'ms')
  }
  
  /**
   * Phase 4: 处理心跳超时
   */
  private handleHeartbeatTimeout(): void {
    this.heartbeatFailureCount++
    
    this.log(`心跳超时 (${this.heartbeatFailureCount}/${this.config.maxHeartbeatFailures})`)
    
    // 连续失败达到上限，主动断开重连
    if (this.heartbeatFailureCount >= this.config.maxHeartbeatFailures) {
      this.error('心跳连续失败，主动断开重连')
      
      // 触发心跳失败事件
      this.emit('_heartbeatFailed', { failureCount: this.heartbeatFailureCount })
      
      // 主动关闭连接，触发重连
      if (this.ws) {
        this.ws.close(1006, '心跳失败')
      }
    }
  }
  
  /**
   * 停止心跳
   */
  private stopHeartbeat(): void {
    if (this.heartbeatTimer !== null) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
    
    if (this.heartbeatTimeoutTimer !== null) {
      clearTimeout(this.heartbeatTimeoutTimer)
      this.heartbeatTimeoutTimer = null
    }
    
    this.heartbeatFailureCount = 0
    this.log('心跳已停止')
  }
  
  /**
   * 安排重连
   */
  private scheduleReconnect(): void {
    if (!this.shouldReconnect) {
      this.log('不允许重连')
      return
    }
    
    if (this.reconnectAttempts >= this.config.maxReconnectAttempts) {
      this.error('达到最大重连次数:', this.reconnectAttempts)
      this.emit('_maxReconnectAttemptsReached', { attempts: this.reconnectAttempts })
      return
    }
    
    // 清除旧的重连定时器
    this.stopReconnect()
    
    this.reconnectAttempts++
    this.log(`安排重连 (${this.reconnectAttempts}/${this.config.maxReconnectAttempts}), ${this.config.reconnectInterval}ms 后执行`)
    
    this.emit('_reconnecting', { 
      attempt: this.reconnectAttempts, 
      maxAttempts: this.config.maxReconnectAttempts 
    })
    
    this.reconnectTimer = window.setTimeout(() => {
      this.log('执行重连...')
      this.doConnect()
    }, this.config.reconnectInterval)
  }
  
  /**
   * 停止重连
   */
  private stopReconnect(): void {
    if (this.reconnectTimer !== null) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
  }
  
  /**
   * 清理资源
   */
  private cleanup(): void {
    this.stopHeartbeat()
    this.stopReconnect()
    
    if (this.ws) {
      // 移除事件监听器，避免触发 onclose
      this.ws.onopen = null
      this.ws.onmessage = null
      this.ws.onclose = null
      this.ws.onerror = null
      
      // 关闭连接
      if (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING) {
        try {
          this.ws.close()
        } catch (error) {
          // 忽略关闭错误
        }
      }
      
      this.ws = null
    }
  }
  
  /**
   * 获取连接状态
   */
  public get isConnected(): boolean {
    return this._isConnected
  }
  
  /**
   * 获取连接中状态
   */
  public get isConnecting(): boolean {
    return this._isConnecting
  }
  
  /**
   * 获取重连次数
   */
  public get reconnectCount(): number {
    return this.reconnectAttempts
  }
  
  /**
   * Phase 4: 获取断线时间戳
   */
  public get disconnectTime(): number | null {
    return this.disconnectTimestamp
  }
  
  /**
   * Phase 4: 获取上次心跳时间
   */
  public get lastHeartbeat(): number {
    return this.lastHeartbeatTime
  }
  
  /**
   * 更新配置
   */
  public updateConfig(config: Partial<SocketConfig>): void {
    this.config = {
      ...this.config,
      ...config
    }
    this.log('配置已更新:', this.config)
  }
  
  /**
   * 销毁实例（仅用于测试或特殊场景）
   */
  public static destroy(): void {
    if (SocketService.instance) {
      SocketService.instance.disconnect()
      SocketService.instance.listeners.clear()
      SocketService.instance = null
    }
  }
}

// 导出默认实例
export default SocketService.getInstance()
