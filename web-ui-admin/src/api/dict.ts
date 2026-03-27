import { get, post, put, del } from '@/utils/request'

/** 字典项类型 */
export interface SysDictVO {
  id: number
  parentId: number
  dictCode: string
  dictLabel: string
  dictValue?: string
  cssClass?: string
  sortOrder: number
  status: number
  remark?: string
  createTime?: string
  updateTime?: string
}

/** 聚合字典接口返回类型 */
export interface DictData {
  errorCodes: Record<string, string>
  txTypeLabels: Record<string, string>
  txSourceLabels: Record<string, string>
  storageTypes: Array<{ value: string; label: string; description?: string }>
  roleDisplay: Array<{ code: string; label: string; value: string; cssClass: string }>
  roles: Array<{ code: string; name: string; status: number }>
  appConfig: Record<string, string>
}

/** 获取所有字典数据（聚合接口） */
export function getAllDict() {
  return get<DictData>('/admin/dict/all', { cache: true, cacheTTL: 300000 })
}

/** 获取所有字典类型（管理页面用，含停用的） */
export function getDictTypes() {
  return get<SysDictVO[]>('/admin/dict/types')
}

/** 获取某个类型下的字典数据（管理页面用，含停用的） */
export function getDictItems(parentId: number) {
  return get<SysDictVO[]>(`/admin/dict/items/${parentId}`)
}

/** 新增字典 */
export function addDict(data: Partial<SysDictVO>) {
  return post<SysDictVO>('/admin/dict', data)
}

/** 更新字典 */
export function updateDict(id: number, data: Partial<SysDictVO>) {
  return put(`/admin/dict/${id}`, data)
}

/** 删除字典 */
export function deleteDict(id: number) {
  return del(`/admin/dict/${id}`)
}
