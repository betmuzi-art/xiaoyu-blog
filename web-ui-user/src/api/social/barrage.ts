import { get, post } from '@/utils/request'
import type { BarrageVO } from '@/types'

export interface BarrageQuery {
  limit?: number
}

export interface CreateBarrageDTO {
  content: string
}

export function getBarrages(params?: BarrageQuery) {
  return get<BarrageVO[]>('/barrages', { params })
}

export function createBarrage(data: CreateBarrageDTO) {
  return post<BarrageVO>('/barrages', data)
}
