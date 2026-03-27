import { get } from '@/utils/request';

/**
 * 文章分类接口
 */
export interface ArticleCategory {
  id: number;
  name: string;
  slug: string;
  description?: string;
  icon?: string;
  color: string;
  parentId?: number;
  sortOrder: number;
  articleCount: number;
  isEnabled: boolean;
  createTime: string;
  children?: ArticleCategory[];
}

/**
 * 获取分类树（包含子分类）
 */
export function getArticleCategoryTree() {
  return get<ArticleCategory[]>('/article-category/tree');
}

/**
 * 获取所有启用的分类（扁平列表）
 */
export function getArticleCategories() {
  return get<ArticleCategory[]>('/article-category/list');
}

/**
 * 根据slug获取分类详情
 */
export function getArticleCategoryBySlug(slug: string) {
  return get<ArticleCategory>(`/article-category/slug/${slug}`);
}

/**
 * 获取热门分类
 */
export function getHotArticleCategories(limit: number = 10) {
  return get<ArticleCategory[]>('/article-category/hot', { limit });
}

/**
 * 根据ID获取分类详情
 */
export function getArticleCategoryById(id: number) {
  return get<ArticleCategory>(`/article-category/${id}`);
}
