import { get, post } from '@/utils/request'
import type { LoginResponse, CaptchaResponse } from '@/types'

/** 获取验证码 */
export function getCaptcha() {
  return get<CaptchaResponse>('/auth/captcha')
}

/** 用户登录 */
export function login(data: { username: string; password: string; captcha?: string; captchaKey?: string }) {
  return post<LoginResponse>('/auth/login', data)
}

/** 用户登出 */
export function logout() {
  return post('/auth/logout')
}

/** 获取当前用户信息 */
export function getCurrentUser() {
  return get('/auth/current')
}

/** 获取公开站点配置 */
export function getPublicSiteConfig() {
  return get<{
    site: Record<string, string>
    frontend: Record<string, string>
    security: Record<string, string>
  }>('/auth/site-config')
}
