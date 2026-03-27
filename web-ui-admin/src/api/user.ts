import { get, post, put, del } from '@/utils/request'
import type { PageResult, UserVO } from '@/types'

export type UserExperienceAdjustType = 'ADD' | 'DEDUCT'

export interface UserLevelAdjustPayload {
  targetLevel: number
  remark?: string
}

export interface UserLevelAdjustResult {
  userId: number
  username: string
  nickname: string
  oldLevel: number
  newLevel: number
  oldLevelName?: string
  newLevelName?: string
  currentExperience: number
}

export interface UserExperienceAdjustPayload {
  type: UserExperienceAdjustType
  amount: number
  remark?: string
}

export interface UserExperienceAdjustResult {
  userId: number
  username: string
  nickname: string
  type: UserExperienceAdjustType
  changeAmount: number
  oldExperience: number
  newExperience: number
  oldLevel: number
  newLevel: number
  upgraded: boolean
  downgraded: boolean
}

/** 获取用户列表（分页）- 管理员接口 */
export function getUserList(params: { page?: number; pageSize?: number; keyword?: string }) {
  return get<PageResult<UserVO>>('/admin/users', { params })
}

/** 添加用户 - 管理员接口 */
export function createUser(data: { username: string; nickname: string; password: string; roleCode: string }) {
  return post('/admin/users', data)
}

/** 更新用户 - 管理员接口 */
export function updateUser(id: number, data: { nickname?: string; password?: string; roleCode?: string }) {
  return put(`/admin/users/${id}`, data)
}

/** 调整指定用户经验 */
export function adjustUserExperience(id: number, data: UserExperienceAdjustPayload) {
  return post<UserExperienceAdjustResult>(`/admin/users/${id}/experience`, data)
}

/** 直接调整指定用户等级 */
export function adjustUserLevel(id: number, data: UserLevelAdjustPayload) {
  return post<UserLevelAdjustResult>(`/admin/users/${id}/level`, data)
}

/** 删除用户 - 管理员接口 */
export function deleteUser(id: number) {
  return del(`/admin/users/${id}`)
}

/** 获取角色列表 */
export function getRoleList() {
  return get<{ id: number; code: string; name: string }[]>('/admin/roles')
}
