import { get } from '@/utils/request';

export interface Category {
  id: number;
  name: string;
  icon?: string;
  color: string;
  sortOrder: number;
  isEnabled: boolean;
}

/**
 * 获取所有启用的分类
 */
export function getCategories() {
  return get<Category[]>('/category/list');
}
