import request from '@/utils/request';
import type { ApiResponse } from '@/types';

/**
 * 文件上传API
 */

/**
 * 上传头像
 */
export const uploadAvatar = (formData: FormData): Promise<ApiResponse<{ url: string }>> => {
  return request.post('/api/files/avatar', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  });
};

/**
 * 删除头像
 */
export const deleteAvatar = (): Promise<ApiResponse<string>> => {
  return request.delete('/api/files/avatar');
};

/**
 * 上传文章图片
 */
export const uploadArticleImage = (formData: FormData): Promise<ApiResponse<{ url: string }>> => {
  return request.post('/api/files/article-image', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  });
};

/**
 * 通用文件上传
 * @param formData 包含 file 和 type 字段
 */
export const uploadFile = (formData: FormData): Promise<ApiResponse<string>> => {
  return request.post('/files/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  });
};

/**
 * 验证图片文件
 */
export const validateImageFile = (file: File, maxSize: number = 2 * 1024 * 1024): string | null => {
  // 验证文件类型
  const allowedTypes = ['image/jpeg', 'image/jpg', 'image/png', 'image/gif', 'image/webp'];
  if (!allowedTypes.includes(file.type)) {
    return '只支持上传图片文件（JPEG、PNG、GIF、WebP）';
  }
  
  // 验证文件大小
  if (file.size > maxSize) {
    const maxSizeMB = maxSize / (1024 * 1024);
    return `图片大小不能超过 ${maxSizeMB}MB`;
  }
  
  return null;
};
