import { post, put } from '@/utils/request'
import service from '@/utils/request'

export interface UpdateProfilePayload {
  nickname?: string
  avatarColor?: string
  avatarUrl?: string
  signature?: string
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}

export interface ProfileResponse {
  username: string
  nickname: string
  color: string
  avatarUrl?: string
  signature?: string
}

/** 更新当前登录管理员资料 */
export function updateMyProfile(data: UpdateProfilePayload) {
  return put<ProfileResponse>('/users/profile', data)
}

/** 修改当前登录管理员密码 */
export function changeMyPassword(data: ChangePasswordPayload) {
  return post('/users/change-password', data)
}

/** 上传管理员头像图片（复用管理端上传通道） */
export function uploadAdminAvatar(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return service
    .post('/admin/upload-image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    .then((res) => res.data as { data?: { url?: string }; url?: string })
}
