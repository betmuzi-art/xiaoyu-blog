import { get, post, del } from '@/utils/request';

/**
 * 文章评论相关接口
 */

// 评论VO
export interface ArticleCommentVO {
  id: number;
  articleId: number;
  userId: number;
  username: string;
  nickname: string;
  avatarUrl?: string;
  avatarColor: string;
  userLevel: number;
  parentId?: number;
  content: string;
  likes: number;
  isDeleted: boolean;
  status?: number; // 审核状态：0=待审核, 1=已通过, 2=已拒绝
  createTime: string;
  updateTime: string;
  hasLiked: boolean;
  replyToNickname?: string;
  replies?: ArticleCommentVO[];
}

// 发布评论DTO
export interface CommentPublishDto {
  articleId: number;
  content: string;
  parentId?: number;
}

/**
 * 发布评论
 */
export function publishComment(data: CommentPublishDto) {
  return post<number>('/article-comment', data);
}

/**
 * 获取文章评论列表
 */
export function getArticleComments(articleId: number) {
  return get<ArticleCommentVO[]>(`/article-comment/article/${articleId}`);
}

/**
 * 删除评论
 */
export function deleteComment(id: number) {
  return del<void>(`/article-comment/${id}`);
}

/**
 * 点赞评论
 */
export function likeComment(id: number) {
  return post<void>(`/article-comment/${id}/like`);
}

/**
 * 取消点赞评论
 */
export function unlikeComment(id: number) {
  return del<void>(`/article-comment/${id}/like`);
}
