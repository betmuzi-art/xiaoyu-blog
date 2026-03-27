import { del, get, put } from '@/utils/request'
import type { AdminBarrageVO, PageResult } from '@/types'

/** 获取弹幕分页列表 */
export function getBarragePage(params: { page?: number; pageSize?: number; keyword?: string; status?: number }) {
  return get<PageResult<AdminBarrageVO>>('/admin/barrages', { params })
}

/** 更新弹幕显示状态 */
export function updateBarrageStatus(id: number, status: number) {
  return put(`/admin/barrages/${id}/status?status=${status}`)
}

/** 删除弹幕 */
export function deleteBarrage(id: number) {
  return del(`/admin/barrages/${id}`)
}
