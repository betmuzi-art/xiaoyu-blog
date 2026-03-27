/**
 * 好友相关常量
 */

/**
 * 好友请求状态
 */
export const FRIEND_REQUEST_STATUS = {
  PENDING: 0,
  ACCEPTED: 1,
  REJECTED: 2
} as const;

/**
 * 好友请求状态文本
 */
export const FRIEND_REQUEST_STATUS_TEXT = {
  [FRIEND_REQUEST_STATUS.PENDING]: '待处理',
  [FRIEND_REQUEST_STATUS.ACCEPTED]: '已添加',
  [FRIEND_REQUEST_STATUS.REJECTED]: '已拒绝'
} as const;

/**
 * 好友请求状态颜色
 */
export const FRIEND_REQUEST_STATUS_COLOR = {
  [FRIEND_REQUEST_STATUS.PENDING]: 'text-yellow-600 bg-yellow-50 dark:bg-yellow-900/20',
  [FRIEND_REQUEST_STATUS.ACCEPTED]: 'text-green-600 bg-green-50 dark:bg-green-900/20',
  [FRIEND_REQUEST_STATUS.REJECTED]: 'text-gray-600 bg-gray-50 dark:bg-gray-700/20'
} as const;

/**
 * 好友状态
 */
export const FRIEND_STATUS = {
  NORMAL: 0,
  BLOCKED: 1
} as const;

/**
 * 获取好友请求状态文本
 */
export function getFriendRequestStatusText(status: number): string {
  return FRIEND_REQUEST_STATUS_TEXT[status as keyof typeof FRIEND_REQUEST_STATUS_TEXT] || '未知';
}

/**
 * 获取好友请求状态颜色
 */
export function getFriendRequestStatusColor(status: number): string {
  return FRIEND_REQUEST_STATUS_COLOR[status as keyof typeof FRIEND_REQUEST_STATUS_COLOR] || 'text-gray-600 bg-gray-50';
}
