import { del, get, post, put } from '@/utils/request'

export interface AdminAlbumPhotoDTO {
  id?: number
  imageUrl: string
  title?: string
  category?: string
  location?: string
  sortOrder?: number
}

export interface AdminAlbumVO {
  id: number
  title: string
  subtitle?: string
  description?: string
  coverUrl?: string
  heroImageUrl?: string
  heroVideoUrl?: string
  isPublic: boolean
  passwordProtected: boolean
  hasPassword: boolean
  sortOrder: number
  photoCount: number
  createTime?: string
  updateTime?: string
  photos?: AdminAlbumPhotoDTO[]
}

export interface AdminAlbumSaveDTO {
  title: string
  subtitle?: string
  description?: string
  coverUrl?: string
  heroImageUrl?: string
  heroVideoUrl?: string
  isPublic: boolean
  passwordProtected: boolean
  password?: string
  sortOrder: number
  photos: AdminAlbumPhotoDTO[]
}

export function getAlbumList() {
  return get<AdminAlbumVO[]>('/admin/albums')
}

export function getAlbumDetail(id: number) {
  return get<AdminAlbumVO>(`/admin/albums/${id}`)
}

export function createAlbum(data: AdminAlbumSaveDTO) {
  return post('/admin/albums', data)
}

export function updateAlbum(id: number, data: AdminAlbumSaveDTO) {
  return put(`/admin/albums/${id}`, data)
}

export function deleteAlbum(id: number) {
  return del(`/admin/albums/${id}`)
}
