/**
 * 通知相关常量
 */

/**
 * 通知类型
 */
export const NOTIFICATION_TYPE = {
  LIKE: 'LIKE',
  COMMENT: 'COMMENT',
  FRIEND_REQUEST: 'FRIEND_REQUEST',
  FRIEND_ACCEPT: 'FRIEND_ACCEPT',
  SYSTEM: 'SYSTEM'
} as const;

/**
 * 通知类型文本
 */
export const NOTIFICATION_TYPE_TEXT = {
  [NOTIFICATION_TYPE.LIKE]: '点赞',
  [NOTIFICATION_TYPE.COMMENT]: '评论',
  [NOTIFICATION_TYPE.FRIEND_REQUEST]: '好友请求',
  [NOTIFICATION_TYPE.FRIEND_ACCEPT]: '好友接受',
  [NOTIFICATION_TYPE.SYSTEM]: '系统通知'
} as const;

/**
 * 通知类型图标
 */
export const NOTIFICATION_TYPE_ICON = {
  [NOTIFICATION_TYPE.LIKE]: '👍',
  [NOTIFICATION_TYPE.COMMENT]: '💬',
  [NOTIFICATION_TYPE.FRIEND_REQUEST]: '👥',
  [NOTIFICATION_TYPE.FRIEND_ACCEPT]: '✅',
  [NOTIFICATION_TYPE.SYSTEM]: '🔔'
} as const;

/**
 * 通知类型颜色
 */
export const NOTIFICATION_TYPE_COLOR = {
  [NOTIFICATION_TYPE.LIKE]: 'text-red-500',
  [NOTIFICATION_TYPE.COMMENT]: 'text-blue-500',
  [NOTIFICATION_TYPE.FRIEND_REQUEST]: 'text-green-500',
  [NOTIFICATION_TYPE.FRIEND_ACCEPT]: 'text-purple-500',
  [NOTIFICATION_TYPE.SYSTEM]: 'text-gray-500'
} as const;

/**
 * 获取通知类型文本
 */
export function getNotificationTypeText(type: string): string {
  return NOTIFICATION_TYPE_TEXT[type as keyof typeof NOTIFICATION_TYPE_TEXT] || '未知';
}

/**
 * 获取通知类型图标
 */
export function getNotificationTypeIcon(type: string): string {
  return NOTIFICATION_TYPE_ICON[type as keyof typeof NOTIFICATION_TYPE_ICON] || '🔔';
}

/**
 * 获取通知类型颜色
 */
export function getNotificationTypeColor(type: string): string {
  return NOTIFICATION_TYPE_COLOR[type as keyof typeof NOTIFICATION_TYPE_COLOR] || 'text-gray-500';
}
