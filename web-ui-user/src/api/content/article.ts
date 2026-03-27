import { get, post, put, del } from '@/utils/request';
import type { PageResult } from '@/types';

/**
 * 文章相关接口
 */

// 文章详情VO
export interface ArticleDetailVO {
  id: number;
  title: string;
  summary: string;
  contentMd?: string;
  contentHtml: string;
  cover?: string;
  authorId: number;
  authorName: string;
  authorAvatar?: string;
  authorLevel: number;
  categoryId?: number;
  categoryName?: string;
  tags: TagVO[];
  views: number;
  likes: number;
  collections: number;
  comments: number;
  isTop: boolean;
  isOfficial: boolean;
  isFeatured: boolean;
  createTime: string;
  updateTime: string;
  hasLiked: boolean;
  hasCollected: boolean;
  hasFollowedAuthor: boolean;
}

// 文章简要VO
export interface ArticleBriefVO {
  id: number;
  title: string;
  summary: string;
  cover?: string;
  authorId: number;
  authorName: string;
  authorAvatar?: string;
  authorColor: string;
  categoryId?: number;
  categoryName?: string;
  categoryColor?: string;
  categorySlug?: string;
  tags: TagVO[];
  views: number;
  likes: number;
  comments: number;
  collections: number;
  readTime: number;
  status?: number; // 审核状态: 0-待审核, 1-已发布, 2-下架
  isTop: boolean;
  isOfficial: boolean;
  isFeatured: boolean;
  createTime: string;
  updateTime: string;
}

// 标签VO
export interface TagVO {
  id: number;
  name: string;
}

// 发布文章DTO
export interface ArticlePublishDto {
  id?: number;
  title: string;
  summary?: string;
  contentMd: string;
  contentHtml: string;
  cover?: string;
  categoryId?: number;
  tagIds?: number[];
  status: number; // 0-草稿, 1-发布
}

/**
 * 发布/更新文章
 */
export function publishArticle(data: ArticlePublishDto) {
  return post<number>('/article/publish', data);
}

/**
 * 获取文章详情
 */
export function getArticleDetail(id: number) {
  return get<ArticleDetailVO>(`/article/${id}`);
}

/**
 * 分页查询文章列表
 */
export function getArticleList(params: {
  page?: number;
  size?: number;
  categoryId?: number;
  keyword?: string;
  tagName?: string;
  sortBy?: 'latest' | 'hot' | 'views';
}) {
  return get<PageResult<ArticleBriefVO>>('/article/list', { params });
}

/**
 * 获取精选文章
 */
export function getFeaturedArticles(limit: number = 5) {
  return get<ArticleBriefVO[]>('/article/featured', { params: { limit } });
}

/**
 * 点赞文章
 */
export function likeArticle(id: number) {
  return post<void>(`/article/${id}/like`);
}

/**
 * 取消点赞
 */
export function unlikeArticle(id: number) {
  return del<void>(`/article/${id}/like`);
}

/**
 * 收藏文章
 */
export function collectArticle(id: number) {
  return post<void>(`/article/${id}/collect`);
}

/**
 * 取消收藏
 */
export function uncollectArticle(id: number) {
  return del<void>(`/article/${id}/collect`);
}

/**
 * 删除文章
 */
export function deleteArticle(id: number) {
  return del<void>(`/article/${id}`);
}

/**
 * 作者设置文章置顶
 */
export function setArticleTop(id: number, value: boolean) {
  return put<void>(`/article/${id}/top`, null, { params: { value } });
}

/**
 * 作者设置文章推荐
 */
export function setArticleFeatured(id: number, value: boolean) {
  return put<void>(`/article/${id}/featured`, null, { params: { value } });
}

/**
 * 获取指定用户的文章列表
 */
export function getUserArticles(userId: number, params?: {
  page?: number;
  size?: number;
}) {
  return get<PageResult<ArticleBriefVO>>(`/article/user/${userId}`, { params });
}
