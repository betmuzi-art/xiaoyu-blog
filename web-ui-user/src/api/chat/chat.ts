import { get, put, post } from '@/utils/request';
import type { Result } from '@/types';

/**
 * 好友信息接口
 */
export interface Friend {
  friendId: number;
  nickname: string;
  avatarUrl?: string;
  avatarColor: string;
  remark?: string;
  isOnline: boolean;
  signature?: string;
  createTime: string;
  unreadCount?: number; // 未读消息数量
}

/**
 * 聊天消息接口
 */
export interface ChatMessage {
  id: number | null;       // 消息ID，可能为null（入库前）
  senderId: number;
  senderNickname: string;
  senderAvatarUrl?: string;
  senderAvatarColor: string;
  receiverId: number;
  sessionType: 'PRIVATE' | 'GROUP';
  contentType: 'TEXT' | 'IMAGE' | 'FILE';
  content: string;
  isRead: boolean;
  isRecalled?: boolean;    // 是否已撤回
  createTime: string;
  tempId?: string;         // 临时ID，用于前端乐观UI
  // 群聊已读状态字段
  readCount?: number;      // 已读人数
  totalCount?: number;     // 总人数（不包括发送者）
  hasRead?: boolean;       // 当前用户是否已读
}

/**
 * 群聊消息已读状态详情
 */
export interface GroupMessageReadStatus {
  messageId: number;
  readCount: number;
  totalCount: number;
  readUserIds: number[];
  readUsers?: ReadUserInfo[];
}

/**
 * 已读用户信息
 */
export interface ReadUserInfo {
  userId: number;
  nickname: string;
  avatarUrl?: string;
  avatarColor: string;
  readTime: string;
}

/**
 * 获取好友列表
 * @returns 好友列表
 */
export function getFriendList(): Promise<Result<Friend[]>> {
  return get<Friend[]>('/chat/friends');
}

/**
 * 获取聊天历史记录
 * @param friendId 好友ID
 * @param page 页码（默认1）
 * @param pageSize 每页大小（默认50）
 * @returns 消息列表
 */
export function getChatHistory(
  friendId: number,
  page: number = 1,
  pageSize: number = 50
): Promise<Result<ChatMessage[]>> {
  return get<ChatMessage[]>('/chat/history', {
    params: {
      targetId: friendId,
      sessionType: 'PRIVATE',
      page,
      size: pageSize
    }
  });
}

/**
 * 获取群聊历史记录
 * @param groupId 群ID
 * @param page 页码（默认1）
 * @param pageSize 每页大小（默认50）
 * @returns 消息列表
 */
export function getGroupChatHistory(
  groupId: number,
  page: number = 1,
  pageSize: number = 50
): Promise<Result<ChatMessage[]>> {
  return get<ChatMessage[]>('/chat/history', {
    params: {
      targetId: groupId,
      sessionType: 'GROUP',
      page,
      size: pageSize
    }
  });
}

/**
 * 标记消息为已读
 * @param targetId 目标ID（好友ID或群ID）
 * @param sessionType 会话类型（PRIVATE或GROUP）
 * @returns 操作结果
 */
export function markMessagesAsRead(
  targetId: number,
  sessionType: 'PRIVATE' | 'GROUP'
): Promise<Result<string>> {
  return put<string>('/chat/read', null, {
    params: {
      targetId,
      sessionType
    }
  });
}

/**
 * 获取未读消息数量
 * @param friendId 好友ID
 * @returns 未读消息数量
 */
export function getUnreadCount(friendId: number): Promise<Result<number>> {
  return get<number>('/chat/unread-count', {
    params: {
      friendId
    }
  });
}

/**
 * 标记群聊消息为已读
 * @param messageId 消息ID
 * @param groupId 群组ID
 * @returns 操作结果
 */
export function markGroupMessageAsRead(
  messageId: number,
  groupId: number
): Promise<Result<string>> {
  return post<string>('/chat/group/read', null, {
    params: {
      messageId,
      groupId
    }
  });
}

/**
 * 批量标记群聊消息为已读
 * @param messageIds 消息ID列表
 * @param groupId 群组ID
 * @returns 成功标记的数量
 */
export function markGroupMessagesAsRead(
  messageIds: number[],
  groupId: number
): Promise<Result<number>> {
  return post<number>('/chat/group/read-batch', messageIds, {
    params: {
      groupId
    }
  });
}

/**
 * 获取群聊消息的已读状态
 * @param messageId 消息ID
 * @param includeUserDetails 是否包含用户详细信息
 * @returns 已读状态信息
 */
export function getGroupMessageReadStatus(
  messageId: number,
  includeUserDetails: boolean = false
): Promise<Result<GroupMessageReadStatus>> {
  return get<GroupMessageReadStatus>('/chat/group/read-status', {
    params: {
      messageId,
      includeUserDetails
    }
  });
}

/**
 * 获取群组未读消息数量
 * @param groupId 群组ID
 * @returns 未读消息数量
 */
export function getGroupUnreadCount(groupId: number): Promise<Result<number>> {
  return get<number>('/chat/group/unread-count', {
    params: {
      groupId
    }
  });
}

/**
 * 撤回消息
 * @param messageId 消息ID
 * @returns 撤回结果
 */
export function recallMessage(messageId: number): Promise<Result<ChatMessage>> {
  return post<ChatMessage>('/chat/recall', null, {
    params: {
      messageId
    }
  });
}
