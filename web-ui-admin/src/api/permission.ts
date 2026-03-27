import { get, put, post, del } from '@/utils/request'

/** 权限项 */
export interface PermissionVO {
  id: number
  code: string
  name: string
  groupName: string
  permType?: number
  parentId?: number
  status?: number
  description?: string
  sortOrder: number
}

/** 角色项 */
export interface RoleVO {
  id: number
  code: string
  name: string
  description?: string
  status?: number
  sortOrder?: number
  dataScope?: number
}

/** 获取所有权限（按分组） */
export function getPermissions() {
  return get<Record<string, PermissionVO[]>>('/admin/permissions')
}

/** 获取角色列表 */
export function getRoles() {
  return get<RoleVO[]>('/admin/roles')
}

/** 获取角色的权限ID列表 */
export function getRolePermissions(roleId: number) {
  return get<number[]>(`/admin/roles/${roleId}/permissions`)
}

/** 设置角色权限 */
export function setRolePermissions(roleId: number, permissionIds: number[]) {
  return put(`/admin/roles/${roleId}/permissions`, { permissionIds })
}

/** 新增角色 */
export function createRole(data: { code: string; name: string; description?: string }) {
  return post('/admin/roles', data)
}

/** 更新角色 */
export function updateRole(roleId: number, data: Partial<RoleVO>) {
  return put(`/admin/roles/${roleId}`, data)
}

/** 删除角色 */
export function deleteRole(roleId: number) {
  return del(`/admin/roles/${roleId}`)
}

/** 修改角色状态 */
export function changeRoleStatus(roleId: number, status: number) {
  return put(`/admin/roles/${roleId}/status`, { status })
}
