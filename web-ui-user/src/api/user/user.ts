import { get, post, put, del } from '@/utils/request';
import type { UserInfo } from '@/types';

/**
 * 用户相关 API
 */

export interface UpdateUserData {
  nickname?: string;
  avatarColor?: string;
  signature?: string;
}

export interface ChangePasswordData {
  oldPassword: string;
  newPassword: string;
}

export interface UserStats {
  messageCount: number;
  likeCount: number;
  commentCount: number;
  articleCount: number;
  columnCount: number;
  followerCount: number;
  followingCount: number;
}

/**
 * 获取用户信息（公开信息）
 */
export function getUserInfo(userId: number) {
  return get<UserInfo>(`/users/${userId}`);
}

/**
 * 获取指定用户的统计信息
 */
export function getUserStatsByUserId(userId: number) {
  return get<UserStats>(`/users/${userId}/stats`);
}

/**
 * 更新用户信息
 */
export function updateUserInfo(data: UpdateUserData) {
  return put<UserInfo>('/users/profile', data);
}

/**
 * 修改密码
 */
export function changePassword(data: ChangePasswordData) {
  return post('/users/change-password', data);
}

/**
 * 获取用户统计信息
 */
export function getUserStats() {
  return get<UserStats>('/auth/stats');
}

/**
 * 上传头像
 */
export function uploadAvatar(file: File) {
  const formData = new FormData();
  formData.append('file', file);
  return post<{ url: string; filename: string }>('/files/avatar', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  });
}

/**
 * 删除头像
 */
export function deleteAvatar() {
  return del('/files/avatar');
}
