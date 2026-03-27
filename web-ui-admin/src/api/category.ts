import { get, post, put, del } from '@/utils/request'
import type { CategoryVO } from '@/types'

/** 获取所有文章分类 - 管理员接口 */
export function getCategoryList() {
  return get<CategoryVO[]>('/admin/categories')
}

/** 创建分类 */
export function createCategory(data: Partial<CategoryVO>) {
  return post('/admin/categories', data)
}

/** 更新分类 */
export function updateCategory(id: number, data: Partial<CategoryVO>) {
  return put(`/admin/categories/${id}`, data)
}

/** 删除分类 */
export function deleteCategory(id: number) {
  return del(`/admin/categories/${id}`)
}
