import { get, put, del } from '@/utils/request'
import type { PageResult, ChatGroupVO, ChatGroupMemberVO, ChatMessageVO, FriendshipVO } from '@/types'

/** 获取即时通讯统计概览 */
export function getChatStats() {
  return get<Record<string, number>>('/admin/chat/stats')
}

// ==================== 群组管理 ====================

/** 获取群组列表（分页） */
export function getGroupList(params: { page?: number; pageSize?: number; keyword?: string }) {
  return get<PageResult<ChatGroupVO>>('/admin/chat/groups', { params })
}

/** 获取群组详情 */
export function getGroupDetail(id: number) {
  return get<ChatGroupVO>(`/admin/chat/groups/${id}`)
}

/** 更新群组信息 */
export function updateGroup(id: number, data: { name?: string; description?: string; maxMembers?: number }) {
  return put(`/admin/chat/groups/${id}`, data)
}

/** 解散群组 */
export function dismissGroup(id: number) {
  return del(`/admin/chat/groups/${id}`)
}

/** 获取群成员列表 */
export function getGroupMembers(groupId: number) {
  return get<ChatGroupMemberVO[]>(`/admin/chat/groups/${groupId}/members`)
}

/** 移除群成员 */
export function removeGroupMember(groupId: number, userId: number) {
  return del(`/admin/chat/groups/${groupId}/members/${userId}`)
}

/** 获取群组聊天记录（分页） */
export function getGroupChatHistory(groupId: number, params: { page?: number; pageSize?: number }) {
  return get<PageResult<ChatMessageVO>>(`/admin/chat/groups/${groupId}/messages`, { params })
}

/** 获取两个用户之间的私聊记录（分页） */
export function getPrivateChatHistory(params: { userId: number; friendId: number; page?: number; pageSize?: number }) {
  return get<PageResult<ChatMessageVO>>('/admin/chat/private-messages', { params })
}

// ==================== 聊天消息管理 ====================

/** 获取聊天消息列表（分页） */
export function getChatMessageList(params: {
  page?: number; pageSize?: number;
  sessionType?: string; contentType?: string;
  keyword?: string; senderId?: number
}) {
  return get<PageResult<ChatMessageVO>>('/admin/chat/messages', { params })
}

/** 删除聊天消息 */
export function deleteChatMessage(id: number) {
  return del(`/admin/chat/messages/${id}`)
}

/** 批量删除聊天消息 */
export function batchDeleteChatMessages(ids: number[]) {
  return del('/admin/chat/messages/batch', { data: { ids } })
}

// ==================== 好友关系管理 ====================

/** 获取好友关系列表（分页） */
export function getFriendshipList(params: { page?: number; pageSize?: number; keyword?: string }) {
  return get<PageResult<FriendshipVO>>('/admin/chat/friendships', { params })
}

/** 删除好友关系 */
export function deleteFriendship(userId: number, friendId: number) {
  return del('/admin/chat/friendships', { params: { userId, friendId } })
}

/** 获取好友申请列表（分页） */
export function getFriendRequestList(params: { page?: number; pageSize?: number; status?: number }) {
  return get<PageResult<any>>('/admin/chat/friend-requests', { params })
}

/** 删除好友申请 */
export function deleteFriendRequest(id: number) {
  return del(`/admin/chat/friend-requests/${id}`)
}
