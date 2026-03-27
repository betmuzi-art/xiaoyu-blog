import { get, post, put, del } from '@/utils/request'
import type { StorageConfigVO } from '@/types'

/** 获取所有存储配置 */
export function getStorageConfigs() {
  return get<StorageConfigVO[]>('/admin/storage-configs')
}

/** 获取当前启用的存储配置 */
export function getActiveStorageConfig() {
  return get<StorageConfigVO>('/admin/storage-configs/active')
}

/** 新增或更新存储配置 */
export function saveStorageConfig(data: Partial<StorageConfigVO>) {
  return post('/admin/storage-configs', data)
}

/** 启用指定存储配置 */
export function activateStorageConfig(id: number) {
  return put(`/admin/storage-configs/${id}/activate`)
}

/** 删除存储配置 */
export function deleteStorageConfig(id: number) {
  return del(`/admin/storage-configs/${id}`)
}

/** 测试存储配置连接 */
export function testStorageConnection(data: Partial<StorageConfigVO>) {
  return post<{ success: boolean; message: string }>('/admin/storage-configs/test', data)
}
