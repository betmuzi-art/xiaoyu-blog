import { get, post, del } from '@/utils/request';
import type { Comment } from '@/types';

/**
 * 评论相关 API
 */

export interface CreateCommentData {
  messageId: number;
  content: string;
  quoteCommentId?: number;
}

/**
 * 获取留言的评论列表
 */
export function getComments(messageId: number) {
  return get<Comment[]>(`/messages/${messageId}/comments`);
}

/**
 * 创建评论
 */
export function createComment(data: CreateCommentData) {
  return post<Comment>('/comments', data);
}

/**
 * 删除评论
 */
export function deleteComment(commentId: number) {
  return del(`/comments/${commentId}`);
}
