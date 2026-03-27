/**
 * Token 工具类
 * 
 * Sa-Token 版本：Token 为 uuid 格式，不再是 JWT。
 * 有效性由后端管理，前端只做基本的非空检查。
 * 过期检测依赖后端返回 401 状态码。
 */

/**
 * 验证 Token 是否有效（非空且格式合理）
 */
export function isTokenValid(token: string): boolean {
  if (!token || typeof token !== 'string' || token.trim() === '') {
    return false
  }
  return true
}

/**
 * 检查 Token 是否过期
 * Sa-Token 的 token 不含过期信息，前端无法判断，始终返回 false
 */
export function isTokenExpired(_token: string): boolean {
  return false
}

/**
 * 打印 Token 信息（用于调试，生产环境不输出）
 */
export function debugToken(_token: string): void {
  // 调试用，生产环境无输出
}
