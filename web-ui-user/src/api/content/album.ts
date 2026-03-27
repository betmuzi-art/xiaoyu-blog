import { get, post } from '@/utils/request'

export interface AlbumSummaryVO {
  id: number
  title: string
  subtitle?: string
  description?: string
  coverUrl?: string
  heroImageUrl?: string
  heroVideoUrl?: string
  photoCount: number
  passwordProtected: boolean
  createTime?: string
}

export interface AlbumPhotoVO {
  id: number
  imageUrl: string
  title?: string
  category?: string
  location?: string
  sortOrder?: number
}

export interface AlbumDetailVO {
  id: number
  title: string
  subtitle?: string
  description?: string
  coverUrl?: string
  heroImageUrl?: string
  heroVideoUrl?: string
  photoCount: number
  passwordProtected: boolean
  createTime?: string
  photos: AlbumPhotoVO[]
}

export function getAlbumList() {
  return get<AlbumSummaryVO[]>('/albums')
}

export function getAlbumDetail(id: number) {
  return get<AlbumDetailVO>(`/albums/${id}`)
}

export function accessAlbum(id: number, password: string) {
  return post<AlbumDetailVO>(`/albums/${id}/access`, { password })
}
