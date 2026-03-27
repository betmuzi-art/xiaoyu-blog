import { get, del } from '@/utils/request'
import type { PageResult, CommentVO } from '@/types'

/** 获取评论列表 */
export function getCommentList(params: { page?: number; pageSize?: number }) {
  return get<PageResult<CommentVO>>('/article-comment', { params })
}

/** 删除评论 */
export function deleteComment(id: number) {
  return del(`/article-comment/${id}`)
}
