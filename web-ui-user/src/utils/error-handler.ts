/**
 * 统一错误处理工具
 */

import { useToast } from '@/composables/useToast';
import router from '@/router';

// ==================== ErrorCode 到用户友好消息映射 ====================

/**
 * 后端 ErrorCode 到中文用户友好消息的映射表
 * 格式：模块_序号 -> 用户友好提示
 */
const ERROR_CODE_MESSAGES: Record<string, string> = {
  // 系统级错误
  SYS_001: '系统繁忙，请稍后重试',
  SYS_002: '输入信息有误，请检查后重新提交',
  SYS_003: '请求方式不正确',
  SYS_004: '请先登录后再操作',
  SYS_005: '您没有权限执行此操作',
  SYS_006: '操作过于频繁，请稍后再试',

  // 用户模块错误
  USER_001: '用户不存在',
  USER_002: '密码错误，请重新输入',
  USER_003: '该用户名已被注册',

  // 文章模块错误
  ARTICLE_001: '文章不存在或已被移除',
  ARTICLE_002: '该文章已被删除',

  // 评论模块错误
  COMMENT_001: '评论不存在或已被删除',

  // 留言模块错误
  MSG_001: '留言不存在或已被删除',
};

/**
 * 根据 errorCode 获取用户友好的中文提示消息
 * @param errorCode 后端返回的错误码（如 USER_001）
 * @returns 用户友好的中文提示消息，未匹配时返回 undefined
 */
export function getErrorMessage(errorCode: string | undefined | null): string | undefined {
  if (!errorCode) return undefined;
  return ERROR_CODE_MESSAGES[errorCode];
}

export class ErrorHandler {
  /**
   * 处理 API 错误
   * @param error 错误对象
   * @returns 错误消息
   */
  static handleApiError(error: any): string {
    if (error.response) {
      // 服务器返回错误
      const { status, data } = error.response;

      // 优先使用 errorCode 映射的用户友好消息
      const codeMappedMsg = getErrorMessage(data?.errorCode);
      if (codeMappedMsg) {
        return codeMappedMsg;
      }

      switch (status) {
        case 400:
          return data.msg || data.message || '请求参数错误';
        case 401:
          // 未授权，跳转登录
          router.push('/login');
          return '请先登录';
        case 403:
          return '无权限访问';
        case 404:
          return '请求的资源不存在';
        case 429:
          return '请求过于频繁，请稍后重试';
        case 500:
          return '服务器错误，请稍后重试';
        case 502:
        case 503:
        case 504:
          return '服务暂时不可用，请稍后重试';
        default:
          return data.msg || data.message || '请求失败';
      }
    } else if (error.request) {
      // 请求已发送但未收到响应
      return '网络连接失败，请检查网络';
    } else {
      // 其他错误
      return error.message || '未知错误';
    }
  }

  /**
   * 显示错误提示
   * @param error 错误对象
   */
  static showError(error: any): void {
    const message = this.handleApiError(error);
    const toast = useToast();
    toast.error(message);
  }

  /**
   * 上报错误到监控平台
   * @param error 错误对象
   * @param context 上下文信息
   */
  static reportError(error: any, context?: Record<string, any>): void {
    // TODO: 集成错误监控平台（如 Sentry）
    console.error('[ErrorHandler] 错误上报:', {
      error,
      context,
      timestamp: new Date().toISOString(),
      userAgent: navigator.userAgent,
      url: window.location.href
    });
  }
}

/**
 * 全局错误处理器（用于 app.config.errorHandler）
 */
export function globalErrorHandler(err: any, instance: any, info: string): void {
  console.error('[全局错误]', err);
  console.error('[错误信息]', info);
  console.error('[组件实例]', instance);

  // 上报错误
  ErrorHandler.reportError(err, {
    component: instance?.$options?.name || 'Unknown',
    info
  });

  // 如果是已被 request.ts 拦截器处理过的 HTTP 错误（如 401/403），不再重复提示
  const status = err?.response?.status;
  if (status === 401 || status === 403) {
    return;
  }

  // 显示友好的错误提示
  const toast = useToast();
  toast.error('应用出现错误，请刷新页面重试');
}

/**
 * 未处理的 Promise 错误处理器
 */
export function unhandledRejectionHandler(event: PromiseRejectionEvent): void {
  console.error('[未处理的 Promise 错误]', event.reason);

  // 上报错误
  ErrorHandler.reportError(event.reason, {
    type: 'unhandledRejection'
  });

  // 阻止默认行为（避免在控制台显示）
  event.preventDefault();
}
