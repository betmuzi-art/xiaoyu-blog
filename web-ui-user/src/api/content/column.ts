import { get, post, put, del } from '@/utils/request';
import type { ArticleBriefVO } from './article';

/**
 * 专栏相关接口
 */

// 专栏VO
export interface PersonalColumnVO {
  id: number;
  name: string;
  description: string;
  cover?: string;
  authorId: number;
  authorName?: string;
  authorAvatar?: string;
  articleCount: number;
  subscriberCount: number;
  viewCount?: number;
  isPublic: boolean;
  isSubscribed?: boolean;
  createTime: string;
  updateTime?: string;
}

/**
 * 获取指定用户的专栏列表
 */
export function getUserColumns(userId: number) {
  return get<PersonalColumnVO[]>(`/column/user/${userId}`);
}

/**
 * 获取专栏详情
 */
export function getColumnDetail(columnId: number) {
  return get<PersonalColumnVO>(`/column/${columnId}`);
}

/**
 * 获取专栏下的文章列表
 */
export function getColumnArticles(columnId: number) {
  return get<ArticleBriefVO[]>(`/column/${columnId}/articles`);
}

/**
 * 创建专栏
 */
export function createColumn(data: {
  name: string;
  description: string;
  cover?: string;
  isPublic: boolean;
}) {
  const params = new URLSearchParams();
  params.append('name', data.name);
  params.append('description', data.description);
  if (data.cover) {
    params.append('cover', data.cover);
  }
  params.append('isPublic', data.isPublic ? '1' : '0');
  
  return post<number>('/column/create', params, {
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded'
    }
  });
}

/**
 * 添加文章到专栏
 */
export function addArticleToColumn(columnId: number, articleId: number) {
  return post<void>(`/column/${columnId}/article/${articleId}`);
}

/**
 * 从专栏移除文章
 */
export function removeArticleFromColumn(columnId: number, articleId: number) {
  return del<void>(`/column/${columnId}/article/${articleId}`);
}

/**
 * 更新专栏信息
 */
export function updateColumn(columnId: number, data: {
  name?: string;
  description?: string;
  cover?: string;
  isPublic?: boolean;
}) {
  const params = new URLSearchParams();
  if (data.name) params.append('name', data.name);
  if (data.description) params.append('description', data.description);
  if (data.cover) params.append('cover', data.cover);
  if (data.isPublic !== undefined) params.append('isPublic', data.isPublic ? '1' : '0');
  
  return put<void>(`/column/${columnId}`, params, {
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded'
    }
  });
}

/**
 * 删除专栏
 */
export function deleteColumn(columnId: number) {
  return del<void>(`/column/${columnId}`);
}

/**
 * 获取热门专栏列表
 */
export function getHotColumns(limit: number = 10) {
  return get<PersonalColumnVO[]>('/column/hot', { params: { limit } });
}

/**
 * 订阅专栏
 */
export function subscribeColumn(columnId: number) {
  return post<void>(`/column/${columnId}/subscribe`);
}

/**
 * 取消订阅专栏
 */
export function unsubscribeColumn(columnId: number) {
  return del<void>(`/column/${columnId}/subscribe`);
}

/**
 * 获取用户订阅的专栏列表
 */
export function getSubscribedColumns() {
  return get<PersonalColumnVO[]>('/column/subscribed');
}
