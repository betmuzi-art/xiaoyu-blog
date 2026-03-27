import { del, get, post, put } from '@/utils/request'

export interface UserLevelVO {
  id: number
  level: number
  name: string
  icon?: string
  color?: string
  minPoints: number
  minCheckInDays: number
  minArticles: number
  minComments: number
  privileges?: string
  rewards?: string
  description?: string
  sortOrder: number
  isActive: boolean
  createTime?: string
  updateTime?: string
}

export interface UserLevelPayload {
  level: number
  name: string
  icon?: string
  color?: string
  minPoints: number
  minCheckInDays: number
  minArticles: number
  minComments: number
  privileges?: string
  rewards?: string
  description?: string
  sortOrder: number
  isActive: boolean
}

/** 获取管理端等级配置列表 */
export function getUserLevels() {
  return get<UserLevelVO[]>('/admin/user-levels')
}

/** 新增等级配置 */
export function createUserLevel(data: UserLevelPayload) {
  return post('/admin/user-levels', data)
}

/** 更新等级配置 */
export function updateUserLevel(id: number, data: UserLevelPayload) {
  return put(`/admin/user-levels/${id}`, data)
}

/** 切换等级启用状态 */
export function updateUserLevelStatus(id: number, active: boolean) {
  return put(`/admin/user-levels/${id}/status?active=${active}`)
}

/** 删除等级配置 */
export function deleteUserLevel(id: number) {
  return del(`/admin/user-levels/${id}`)
}

/** 一键补齐默认等级配置（仅补齐缺失等级） */
export function initDefaultUserLevels() {
  return post<{ inserted: number; skipped: number; total: number }>('/admin/user-levels/init-defaults')
}
