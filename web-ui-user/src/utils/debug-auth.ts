/**
 * 认证调试工具
 * 用于排查 Token 和认证相关问题
 */

import { useUserStore } from '@/stores/user';

/**
 * 检查当前认证状态
 */
export function checkAuthStatus() {
  const userStore = useUserStore();
  
  console.group('🔍 认证状态检查');
  console.log('是否已登录:', userStore.isLoggedIn);
  console.log('Token:', userStore.token ? `${userStore.token.substring(0, 20)}...` : '无');
  console.log('用户信息:', userStore.userInfo);
  console.log('API 地址:', import.meta.env.VITE_API_BASE_URL);
  console.log('当前环境:', import.meta.env.MODE);
  
  // 检查 Token 是否过期
  if (userStore.token) {
    try {
      const payload = parseJwt(userStore.token);
      console.log('Token 载荷:', payload);
      
      if (payload.exp) {
        const expDate = new Date(payload.exp * 1000);
        const now = new Date();
        const isExpired = expDate < now;
        
        console.log('Token 过期时间:', expDate.toLocaleString());
        console.log('当前时间:', now.toLocaleString());
        console.log('Token 是否过期:', isExpired);
        
        if (isExpired) {
          console.warn('⚠️ Token 已过期，请重新登录');
        }
      }
    } catch (error) {
      console.error('解析 Token 失败:', error);
    }
  }
  
  console.groupEnd();
}

/**
 * 解析 JWT Token
 */
function parseJwt(token: string) {
  try {
    const base64Url = token.split('.')[1];
    if (!base64Url) {
      throw new Error('Invalid JWT token format');
    }
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const jsonPayload = decodeURIComponent(
      atob(base64)
        .split('')
        .map(c => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    );
    return JSON.parse(jsonPayload);
  } catch (error) {
    throw new Error('Invalid JWT token');
  }
}

/**
 * 清除认证信息并重新登录
 */
export function resetAuth() {
  const userStore = useUserStore();
  console.log('🔄 清除认证信息...');
  userStore.logout();
  console.log('✅ 认证信息已清除，请重新登录');
}

// 在开发环境下暴露到全局
if (import.meta.env.DEV) {
  (window as any).checkAuth = checkAuthStatus;
  (window as any).resetAuth = resetAuth;
  console.log('💡 调试工具已加载，可在控制台使用:');
  console.log('  - checkAuth() : 检查认证状态');
  console.log('  - resetAuth() : 清除认证信息');
}
