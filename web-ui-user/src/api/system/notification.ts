import { get, post, put } from '@/utils/request';
import type { Result } from '@/types';

export interface NotificationVO {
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
 * 获取通知列表
 */
export const getNotifications = (page = 1, size = 20) => {
  return get<NotificationVO[]>('/notifications', {
    params: { page, size }
  });
};

/**
 * 获取未读通知数量
 */
export const getUnreadCount = () => {
  return get<number>('/notifications/unread-count');
};

/**
 * 标记通知为已读
 */
export const markAsRead = (id: number) => {
  return put(`/notifications/${id}/read`);
};

/**
 * 标记所有通知为已读
 */
export const markAllAsRead = () => {
  return put('/notifications/read-all');
};