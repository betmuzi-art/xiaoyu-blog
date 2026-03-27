import { get, del } from '@/utils/request'
import type { PageResult, MessageVO } from '@/types'

/** 获取留言列表（分页） */
export function getMessageList(params: { page?: number; pageSize?: number; keyword?: string }) {
  return get<PageResult<MessageVO>>('/messages', { params })
}

/** 获取留言详情（含评论列表） */
export function getMessageDetail(id: number) {
  return get<MessageVO>(`/messages/${id}`)
}

/** 删除留言 */
export function deleteMessage(id: number) {
  return del(`/messages/${id}`)
}

/** 管理员删除留言评论 */
export function deleteMessageComment(id: number) {
  return del(`/admin/comments/${id}`)
}
