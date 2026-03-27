/**
 * 聊天相关常量
 */

/**
 * 会话类型
 */
export const SESSION_TYPE = {
  PRIVATE: 'PRIVATE',
  GROUP: 'GROUP'
} as const;

/**
 * 消息内容类型
 */
export const CONTENT_TYPE = {
  TEXT: 'TEXT',
  IMAGE: 'IMAGE',
  FILE: 'FILE',
  AUDIO: 'AUDIO',
  VIDEO: 'VIDEO'
} as const;

/**
 * 消息状态
 */
export const MESSAGE_STATUS = {
  SENDING: 'SENDING',
  SENT: 'SENT',
  FAILED: 'FAILED',
  READ: 'READ'
} as const;

/**
 * 会话类型文本
 */
export const SESSION_TYPE_TEXT = {
  [SESSION_TYPE.PRIVATE]: '私聊',
  [SESSION_TYPE.GROUP]: '群聊'
} as const;

/**
 * 内容类型文本
 */
export const CONTENT_TYPE_TEXT = {
  [CONTENT_TYPE.TEXT]: '文本',
  [CONTENT_TYPE.IMAGE]: '图片',
  [CONTENT_TYPE.FILE]: '文件',
  [CONTENT_TYPE.AUDIO]: '语音',
  [CONTENT_TYPE.VIDEO]: '视频'
} as const;

/**
 * 获取会话类型文本
 */
export function getSessionTypeText(type: string): string {
  return SESSION_TYPE_TEXT[type as keyof typeof SESSION_TYPE_TEXT] || '未知';
}

/**
 * 获取内容类型文本
 */
export function getContentTypeText(type: string): string {
  return CONTENT_TYPE_TEXT[type as keyof typeof CONTENT_TYPE_TEXT] || '未知';
}
