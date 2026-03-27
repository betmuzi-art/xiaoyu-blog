import { get, post, del } from '@/utils/request'
import type { PageResult, PendingCommentVO, PendingContentVO } from '@/types'
import service from '@/utils/request'

// ==================== 登录日志 ====================

export interface LoginLogVO {
  id: number
  username: string
  ip: string
  userAgent?: string
  success: boolean
  failReason?: string
  loginTime: string
}

export interface FriendLinkApplicationVO {
  id: number
  userId?: number | null
  submitterName?: string | null
  submitterAvatarUrl?: string | null
  submitterColor?: string | null
  reviewerName?: string | null
  siteName: string
  siteUrl: string
  siteLogo?: string | null
  siteDescription: string
  contactName?: string | null
  contactEmail: string
  rssUrl?: string | null
  tags?: string | null
  remark?: string | null
  status: number
  imported?: boolean
  reviewedTime?: string | null
  createTime: string
}

/** 获取登录日志列表 */
export function getLoginLogs(params: {
  page?: number
  pageSize?: number
  keyword?: string
  success?: boolean | null
}) {
  return get<PageResult<LoginLogVO>>('/admin/login-logs', { params })
}

/** 清空登录日志 */
export function clearLoginLogs() {
  return del('/admin/login-logs')
}

// ==================== 系统配置 ====================

/** 获取指定分组配置 */
export function getSysConfig(group: string) {
  return get<Record<string, string>>(`/admin/sys-config/${group}`)
}

/** 保存指定分组配置 */
export function saveSysConfig(group: string, data: Record<string, string>) {
  return post(`/admin/sys-config/${group}`, data)
}

export function getFriendLinkApplications(params: {
  page?: number
  pageSize?: number
  keyword?: string
  status?: number | null
}) {
  return get<PageResult<FriendLinkApplicationVO>>('/admin/friend-links/applications', { params })
}

export function updateFriendLinkApplicationStatus(id: number, status: number) {
  return service.put(`/admin/friend-links/applications/${id}/status`, null, { params: { status } }).then(res => res.data)
}

export function deleteFriendLinkApplication(id: number) {
  return del(`/admin/friend-links/applications/${id}`)
}

// ==================== 评论审核 ====================

/** 获取待审核评论列表 */
export function getPendingComments(params: { type?: string; page?: number; pageSize?: number }) {
  return get<PageResult<PendingCommentVO>>('/admin/pending-comments', { params })
}

/** 审核评论（通过/拒绝） */
export function auditComment(type: string, id: number, status: number) {
  return service.put(`/admin/comments/${type}/${id}/audit`, null, { params: { status } }).then(res => res.data)
}

/** 批量审核评论 */
export function batchAuditComments(type: string, ids: number[], status: number) {
  return service.put(`/admin/comments/${type}/batch-audit`, { ids, status }).then(res => res.data)
}

// ==================== 内容审核（文章 + 留言） ====================

/** 获取待审核内容列表 */
export function getPendingContent(params: { type?: string; page?: number; pageSize?: number }) {
  return get<PageResult<PendingContentVO>>('/admin/pending-content', { params })
}

/** 审核内容（通过/拒绝） */
export function auditContent(type: string, id: number, status: number) {
  return service.put(`/admin/content/${type}/${id}/audit`, null, { params: { status } }).then(res => res.data)
}

/** 批量审核内容 */
export function batchAuditContent(type: string, ids: number[], status: number) {
  return service.put(`/admin/content/${type}/batch-audit`, { ids, status }).then(res => res.data)
}

// ==================== 文件上传 ====================

/** 管理端上传图片（用于站点 Logo 等） */
export function uploadImage(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return service.post('/admin/upload-image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then(res => res.data)
}

/** 管理端上传视频（用于相册横幅等） */
export function uploadVideo(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return service.post('/admin/upload-video', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then(res => res.data)
}
