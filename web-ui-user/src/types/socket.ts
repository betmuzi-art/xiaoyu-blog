/**
 * WebSocket 相关类型定义
 */

/**
 * 通用 WebSocket 消息格式
 */
export interface SocketMessage {
  type: string
  payload: any
}

/**
 * 消息回调函数类型
 */
export type MessageCallback = (payload: any) => void

/**
 * WebSocket 配置选项
 */
export interface SocketConfig {
  /** WebSocket 服务器地址 */
  url?: string
  /** 心跳间隔（毫秒），默认 30000 */
  heartbeatInterval?: number
  /** 重连间隔（毫秒），默认 3000 */
  reconnectInterval?: number
  /** 最大重连次数，默认 Infinity */
  maxReconnectAttempts?: number
  /** 是否启用调试日志，默认 false */
  debug?: boolean
}

/**
 * 通知数据类型
 */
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

/**
 * 私聊消息类型
 */
export interface ChatMessage {
  fromUserId: number
  toUserId: number
  content: string
  timestamp: number
}

/**
 * 群聊消息类型
 */
export interface GroupMessage {
  groupId: number
  fromUserId: number
  content: string
  timestamp: number
}

/**
 * 好友请求类型
 */
export interface FriendRequest {
  fromUserId: number
  fromUsername: string
  message: string
}

/**
 * 连接事件 Payload
 */
export interface ConnectedPayload {
  // 连接成功时的数据
}

/**
 * 断开连接事件 Payload
 */
export interface DisconnectedPayload {
  code: number
  reason: string
}

/**
 * 重连事件 Payload
 */
export interface ReconnectingPayload {
  attempt: number
  maxAttempts: number
}

/**
 * 认证错误事件 Payload
 */
export interface AuthErrorPayload {
  code: number
  reason: string
}

/**
 * 最大重连次数事件 Payload
 */
export interface MaxReconnectAttemptsReachedPayload {
  attempts: number
}

/**
 * 消息类型枚举
 */
export enum MessageType {
  HEARTBEAT = 'HEARTBEAT',
  NOTIFICATION = 'NOTIFICATION',
  CHAT_MSG = 'CHAT_MSG',
  GROUP_MSG = 'GROUP_MSG',
  FRIEND_REQ = 'FRIEND_REQ'
}

/**
 * 内部事件类型枚举
 */
export enum InternalEventType {
  CONNECTED = '_connected',
  DISCONNECTED = '_disconnected',
  RECONNECTING = '_reconnecting',
  AUTH_ERROR = '_authError',
  ERROR = '_error',
  MAX_RECONNECT_ATTEMPTS_REACHED = '_maxReconnectAttemptsReached'
}

/**
 * 连接状态枚举
 */
export enum ConnectionStatus {
  CONNECTED = 'connected',
  CONNECTING = 'connecting',
  DISCONNECTED = 'disconnected',
  RECONNECTING = 'reconnecting'
}
