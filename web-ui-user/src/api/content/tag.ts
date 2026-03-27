import { get, post } from '@/utils/request';

/**
 * 标签相关接口
 */

// 标签VO
export interface TagVO {
  id: number;
  name: string;
  articleCount: number;
}

/**
 * 获取所有标签
 */
export function getAllTags() {
  return get<TagVO[]>('/tag/list');
}

/**
 * 获取热门标签
 */
export function getHotTags(limit: number = 20) {
  return get<TagVO[]>('/tag/hot', { params: { limit } });
}

/**
 * 创建标签（如果不存在）
 */
export function createTag(name: string) {
  return post<TagVO>('/tag/create', { name });
}

/**
 * 根据名称批量创建或获取标签
 */
export function getOrCreateTags(names: string[]) {
  return post<TagVO[]>('/tag/batch', { names });
}
