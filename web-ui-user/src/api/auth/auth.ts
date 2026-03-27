import { get, post } from '@/utils/request';
import type { LoginForm, RegisterForm, LoginResponse, CaptchaResponse, UserInfo } from '@/types';

/**
 * 用户认证相关 API
 */

/**
 * 获取验证码
 */
export function getCaptcha() {
  return get<CaptchaResponse>('/auth/captcha');
}

/**
 * 检查用户名是否可用
 */
export function checkUsername(username: string) {
  return get<boolean>('/auth/check-username', { params: { username } });
}

/**
 * 用户登录
 */
export function login(data: LoginForm) {
  return post<LoginResponse>('/auth/login', data);
}

/**
 * 用户注册
 */
export function register(data: RegisterForm) {
  return post('/auth/register', data);
}

/**
 * 用户登出
 */
export function logout() {
  return post('/auth/logout');
}

/**
 * 获取当前用户信息
 */
export function getCurrentUser() {
  return get<UserInfo>('/auth/me');
}

/**
 * 刷新 token
 */
export function refreshToken() {
  return post('/auth/refresh');
}

/**
 * 获取公开的系统配置（站点信息 + 前端配置 + 安全开关）
 */
export function getSiteConfig() {
  return get<{
    site: Record<string, string>
    frontend: Record<string, string>
    security: Record<string, string>
  }>('/auth/site-config');
}
