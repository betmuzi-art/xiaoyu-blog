import { del, get, put } from '@/utils/request'
import type { AdminMomentVO, PageResult } from '@/types'

export function getMomentPage(params: { page?: number; pageSize?: number; keyword?: string; status?: number }) {
  return get<PageResult<AdminMomentVO>>('/admin/moments', { params })
}

export function updateMomentStatus(id: number, status: number) {
  return put(`/admin/moments/${id}/status?status=${status}`)
}

export function deleteMoment(id: number) {
  return del(`/admin/moments/${id}`)
}
