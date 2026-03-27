import { get, post, put, del } from '@/utils/request';

/**
 * 群组信息
 */
export interface Group {
  id: number;
  name: string;
  ownerId: number;
  avatarUrl?: string;
  description?: string;
  memberCount: number;
  myRole: 'OWNER' | 'ADMIN' | 'MEMBER';
  createTime: string;
}

/**
 * 群成员信息
 */
export interface GroupMember {
  userId: number;
  nickname: string;
  avatarUrl?: string;
  avatarColor?: string;
  role: 'OWNER' | 'ADMIN' | 'MEMBER';
  groupNickname?: string;
  joinTime: string;
}

/**
 * 创建群组参数
 */
export interface CreateGroupParams {
  name: string;
  description?: string;
  avatarUrl?: string;
}

/**
 * 邀请成员参数
 */
export interface InviteGroupMemberParams {
  userIds: number[];
}

/**
 * 更新群组参数
 */
export interface UpdateGroupParams {
  name?: string;
  description?: string;
}

/**
 * 获取我加入的群组列表
 */
export function getGroupList() {
  return get<Group[]>('/group/list');
}

/**
 * 创建群组
 */
export function createGroup(data: CreateGroupParams) {
  return post<number>('/group', data);
}

/**
 * 获取群组详情
 */
export function getGroupDetail(groupId: number) {
  return get<Group>(`/group/${groupId}`);
}

/**
 * 获取群成员列表
 */
export function getGroupMembers(groupId: number) {
  return get<GroupMember[]>(`/group/${groupId}/members`);
}

/**
 * 邀请成员加入群组
 */
export function inviteGroupMembers(groupId: number, data: InviteGroupMemberParams) {
  return post<string>(`/group/${groupId}/members`, data);
}

/**
 * 移除群成员
 */
export function removeGroupMember(groupId: number, memberId: number) {
  return del<string>(`/group/${groupId}/members/${memberId}`);
}

/**
 * 退出群组
 */
export function leaveGroup(groupId: number) {
  return post<string>(`/group/${groupId}/leave`);
}

/**
 * 解散群组
 */
export function dismissGroup(groupId: number) {
  return del<string>(`/group/${groupId}`);
}

/**
 * 更新群组信息
 */
export function updateGroup(groupId: number, data: UpdateGroupParams) {
  return put<string>(`/group/${groupId}`, data);
}

/**
 * 获取群聊历史消息
 */
export function getGroupMessages(groupId: number, page: number = 1, pageSize: number = 50) {
  return get<ChatMessageVO[]>(`/group/${groupId}/messages`, {
    params: { page, pageSize }
  });
}

/**
 * 群聊消息 VO
 */
export interface ChatMessageVO {
  id: number;
  senderId: number;
  senderNickname: string;
  senderAvatarUrl?: string;
  senderAvatarColor?: string;
  receiverId: number;
  sessionType: string;
  contentType: string;
  content: string;
  isRead: boolean;
  createTime: string;
}
