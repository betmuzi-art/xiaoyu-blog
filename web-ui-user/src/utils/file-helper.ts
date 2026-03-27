/**
 * 文件相关工具函数
 */

/**
 * 获取完整的文件访问URL
 * @param relativePath 相对路径，例如 /uploads/avatars/xxx.jpg
 * @returns 完整的URL
 */
export function getFileUrl(relativePath?: string): string {
  if (!relativePath) return '';
  
  // 如果已经是完整URL，直接返回
  if (relativePath.startsWith('http://') || relativePath.startsWith('https://')) {
    return relativePath;
  }
  
  // 获取上传文件的基础URL
  const uploadBaseUrl = import.meta.env.VITE_UPLOAD_BASE_URL || '';
  
  // 确保路径以 / 开头
  const path = relativePath.startsWith('/') ? relativePath : `/${relativePath}`;
  
  return `${uploadBaseUrl}${path}`;
}

/**
 * 获取头像URL
 * @param avatarUrl 头像相对路径
 * @returns 完整的头像URL
 */
export function getAvatarUrl(avatarUrl?: string): string {
  return getFileUrl(avatarUrl);
}
