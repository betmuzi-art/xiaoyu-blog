import { get, post, del } from '@/utils/request';

/**
 * 第三方登录相关 API
 */

/**
 * 获取第三方授权 URL
 * @param provider 提供商类型 (qq / wechat)
 * @param bind 是否绑定到当前登录账号
 */
export function getAuthorizeUrl(provider: string, bind = false) {
  return get<{ authorizeUrl: string }>(`/auth/oauth/${provider}/authorize`, {
    params: bind ? { bind: true } : undefined,
  });
}

/**
 * 使用 OAuth 一次性临时码换取真实 Token
 * @param code 临时码
 */
export function exchangeOAuthToken(code: string) {
  return post<{ token: string }>('/auth/oauth/exchange', undefined, {
    params: { code },
  });
}

/**
 * 发送邮箱验证码
 * @param email 邮箱地址
 */
export function sendEmailCode(email: string) {
  return post<void>('/auth/email/sendCode', { email });
}

/**
 * 邮箱验证码登录
 * @param email 邮箱地址
 * @param code 验证码
 */
export function emailLogin(email: string, code: string) {
  return post<{ token: string }>('/auth/email/login', { email, code });
}

/**
 * 绑定邮箱登录方式到当前账号
 * @param email 邮箱地址
 * @param code 验证码
 */
export function bindEmail(email: string, code: string) {
  return post<void>('/auth/email/bind', { email, code });
}

/**
 * 获取微信公众号登录二维码
 */
export function getQrCode() {
  return get<{ qrcodeUrl: string; sceneId: string }>('/auth/wechat-mp/qrcode');
}

/**
 * 轮询微信公众号扫码状态
 * @param sceneId 场景值ID
 */
export function pollScanStatus(sceneId: string) {
  return get<{ status: string; code?: string }>('/auth/wechat-mp/poll', {
    params: { sceneId },
  });
}

/**
 * 使用微信公众号扫码登录的一次性临时码换取真实 Token
 * @param code 临时码
 */
export function exchangeWeChatMpToken(code: string) {
  return post<{ token: string }>('/auth/wechat-mp/exchange', undefined, {
    params: { code },
  });
}

/**
 * 获取当前用户的第三方账号绑定列表
 */
export function getBindList() {
  return get<Array<{
    providerType: string;
    providerNickname: string;
    providerAvatarUrl: string;
    bound: boolean;
    bindTime: string;
  }>>('/auth/oauth/bindList');
}

/**
 * 解绑第三方账号
 * @param provider 提供商类型
 */
export function unbind(provider: string) {
  return del<void>(`/auth/oauth/unbind/${provider}`);
}
