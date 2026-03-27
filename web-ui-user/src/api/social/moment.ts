import { del, get, post } from '@/utils/request';
import type { MomentVO, PageResult, PageQuery } from '@/types';

export interface CreateMomentDTO {
  content: string;
}

export function getMomentList(params?: PageQuery) {
  return get<PageResult<MomentVO>>('/moments', { params });
}

export function createMoment(data: CreateMomentDTO) {
  return post<MomentVO>('/moments', data);
}

export function deleteMoment(id: number) {
  return del<void>(`/moments/${id}`);
}
