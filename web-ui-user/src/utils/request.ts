import axios, { type AxiosResponse, type InternalAxiosRequestConfig, type AxiosError, type AxiosRequestConfig } from 'axios';
import type { Result } from '@/types';
import { useToast } from '@/composables/useToast';
import NProgress from 'nprogress';
import 'nprogress/nprogress.css';
import { getAuthToken } from './auth-storage';
import { RequestCache } from './request-cache';
import { getErrorMessage } from './error-handler';

// 全局 toast 实例（用于替代 ElMessage，显示在右上角更醒目）
const toast = useToast();

/**
 * 企业级 Axios 封装
 * 
 * 特性：
 * 1. 支持泛型请求，提供完整的类型提示
 * 2. 统一处理 401 Token 过期（自动刷新Token）
 * 3. 统一错误处理和消息提示
 * 4. 避免循环依赖（延迟加载 router 和 store）
 * 5. 全局 Loading 进度条（NProgress）
 * 6. 请求取消支持（AbortController）
 * 7. 网络状态管理集成
 * 8. 请求级缓存支持（GET 请求）
 * 9. GET 请求自动重试机制
 */

// ==================== 自定义请求配置类型 ====================

/** 扩展 Axios 请求配置，支持缓存和重试 */
declare module 'axios' {
  interface AxiosRequestConfig {
    /** 是否启用请求级缓存（仅 GET 请求有效） */
    cache?: boolean;
    /** 缓存过期时间（毫秒），默认 60000 */
    cacheTTL?: number;
    /** 失败重试次数（仅 GET 请求有效），最大 2 */
    retry?: number;
    /** 重试间隔（毫秒），默认 1000 */
    retryDelay?: number;
    /** 内部使用：当前剩余重试次数 */
    _retryCount?: number;
    /** 是否显示全局错误提示，默认 true */
    showErrorToast?: boolean;
    /** 是否显示登录/权限相关提示，默认非 GET 请求显示 */
    showAuthToast?: boolean;
  }
}

// 请求缓存单例（默认 TTL 60s，支持 per-request TTL 覆盖）
const getRequestCache = new RequestCache({ ttl: 60000 });

// 配置 NProgress
NProgress.configure({ 
  showSpinner: false, // 不显示旋转图标
  minimum: 0.1,       // 最小百分比
  easing: 'ease',     // 动画方式
  speed: 500          // 递增进度条的速度
});

const service = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
    timeout: 10000,
    headers: {
        'Content-Type': 'application/json;charset=UTF-8'
    }
});

const shouldShowErrorToast = (config?: AxiosRequestConfig): boolean => {
    return config?.showErrorToast !== false;
};

const isAuthRelatedError = (status?: number, errorCode?: string): boolean => {
    return status === 401 || status === 403 || errorCode === 'SYS_004' || errorCode === 'SYS_005';
};

const shouldShowAuthToast = (config?: AxiosRequestConfig): boolean => {
    if (typeof config?.showAuthToast === 'boolean') {
        return config.showAuthToast;
    }

    const method = config?.method?.toUpperCase();
    return method ? method !== 'GET' : true;
};

// Token刷新状态管理
let isRefreshing = false;
let failedQueue: Array<{
    resolve: (value?: any) => void;
    reject: (reason?: any) => void;
    config: InternalAxiosRequestConfig;
}> = [];

// ==================== 请求拦截器 ====================
service.interceptors.request.use(
    async (config: InternalAxiosRequestConfig) => {
        // 启动进度条
        NProgress.start();
        
        // 增加活跃请求计数
        try {
            const { useNetworkStore } = await import('@/stores/network');
            const networkStore = useNetworkStore();
            networkStore.incrementRequests();
        } catch (error) {
            // 忽略 store 导入错误
        }
        
        // 统一从认证存储层读取 token，避免在业务代码中直接散落访问浏览器存储。
        const token = getAuthToken();
        
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        
        // 添加 CSRF Token（如果启用）
        const csrfToken = getCookie('XSRF-TOKEN');
        if (csrfToken) {
            config.headers['X-XSRF-TOKEN'] = csrfToken;
        }
        
        // 添加请求开始时间（用于计算延迟）
        (config as any).startTime = Date.now();
        
        return config;
    },
    (error) => {
        // 完成进度条
        NProgress.done();
        
        console.error('请求错误:', error);
        return Promise.reject(error);
    }
);

/**
 * 从 Cookie 中获取值
 */
function getCookie(name: string): string | null {
    const value = `; ${document.cookie}`;
    const parts = value.split(`; ${name}=`);
    if (parts.length === 2) {
        return parts.pop()?.split(';').shift() || null;
    }
    return null;
}

/**
 * 处理失败队列
 */
const processQueue = (error: any = null) => {
    failedQueue.forEach(promise => {
        if (error) {
            promise.reject(error);
        } else {
            service.request(promise.config).then(promise.resolve).catch(promise.reject);
        }
    });
    failedQueue = [];
};

/**
 * 刷新Token
 */
const refreshAccessToken = async (): Promise<string> => {
    try {
        const currentToken = getAuthToken();
        if (!currentToken) {
            throw new Error('当前未找到登录凭证');
        }

        const response = await axios.post(
            `${import.meta.env.VITE_API_BASE_URL || '/api'}/auth/refresh`,
            {},
            {
                headers: {
                    'Authorization': `Bearer ${currentToken}`
                }
            }
        );
        
        const result = response.data;
        if (result.code === 200 && result.data?.token) {
            const newToken = result.data.token;
            
            // 更新store中的token
            const { useUserStore } = await import('@/stores/user');
            const userStore = useUserStore();
            userStore.setToken(newToken);
            
            return newToken;
        }
        
        throw new Error('刷新Token失败');
    } catch (error) {
        throw error;
    }
};

// ==================== 响应拦截器 ====================
service.interceptors.response.use(
    async (response: AxiosResponse<Result>): Promise<any> => {
        // 完成进度条
        NProgress.done();
        
        // 减少活跃请求计数并计算延迟
        try {
            const { useNetworkStore } = await import('@/stores/network');
            const networkStore = useNetworkStore();
            networkStore.decrementRequests();
            
            // 计算请求延迟
            const startTime = (response.config as any).startTime;
            if (startTime) {
                const latency = Date.now() - startTime;
                networkStore.setLatency(latency);
            }
        } catch (error) {
            // 忽略 store 导入错误
        }
        
        const res = response.data;
        
        // 检查是否是标准的 API 响应格式
        if (res && typeof res === 'object' && 'code' in res) {
            // 业务成功（code === 200）
            if (res.code === 200) {
                return res; // 返回完整的 Result<T> 结构
            }
            
            // 业务失败，按请求类型决定是否显示错误消息
            const errorCode = res.errorCode;
            const errorMsg = getErrorMessage(errorCode) || res.msg || res.message || '操作失败';
            const { useUserStore } = await import('@/stores/user');
            const userStore = useUserStore();
            const silentGuestAuthError = isAuthRelatedError(res.code, errorCode) && !userStore.isLoggedIn && !shouldShowAuthToast(response.config);

            if (shouldShowErrorToast(response.config) && !silentGuestAuthError) {
                toast.error(errorMsg);
            }

            return Promise.reject(Object.assign(new Error(errorMsg), {
                response: {
                    status: typeof res.code === 'number' ? res.code : undefined,
                    data: res
                },
                config: response.config
            }));
        }
        
        // 非标准响应，直接返回数据（兼容某些特殊接口）
        return res;
    },
    async (error: AxiosError) => {
        // 完成进度条
        NProgress.done();
        
        // 减少活跃请求计数
        try {
            const { useNetworkStore } = await import('@/stores/network');
            const networkStore = useNetworkStore();
            networkStore.decrementRequests();
        } catch (err) {
            // 忽略 store 导入错误
        }
        
        // 处理请求取消
        if (axios.isCancel(error)) {
            return Promise.reject(error);
        }
        
        // ==================== GET 请求自动重试（仅网络错误） ====================
        const retryConfig = error.config;
        if (retryConfig && retryConfig.method?.toUpperCase() === 'GET' && !error.response) {
            // 仅对网络错误（无响应）进行重试，HTTP 错误响应（401/403/500等）不重试
            // 初始化剩余重试次数（首次进入时从 retry 配置读取，默认 2，上限 2）
            if (retryConfig._retryCount === undefined) {
                retryConfig._retryCount = Math.min(retryConfig.retry ?? 2, 2);
            }
            
            if (retryConfig._retryCount > 0) {
                retryConfig._retryCount--;
                const delay = retryConfig.retryDelay || 1000;
                await new Promise(resolve => setTimeout(resolve, delay));
                return service.request(retryConfig);
            }
        }
        
        // 动态导入，避免循环依赖
        const { useUserStore } = await import('@/stores/user');
        const userStore = useUserStore();
        
        const status = error.response?.status;
        const responseData = error.response?.data as any;
        const originalRequest = error.config;
        
        // ==================== 处理游客 401 未登录 ====================
        if (status === 401 && !userStore.isLoggedIn) {
            if (shouldShowErrorToast(originalRequest) && shouldShowAuthToast(originalRequest)) {
                const authMsg = getErrorMessage(responseData?.errorCode) || responseData?.msg || responseData?.message || '请先登录后再操作';
                toast.error(authMsg);
            }

            return Promise.reject(error);
        }

        // ==================== 处理 401 Token 过期 ====================
        if (status === 401 && userStore.isLoggedIn) {
            // 避免刷新Token接口本身返回401时无限循环
            if (originalRequest?.url?.includes('/auth/refresh')) {
                userStore.logout();

                if (shouldShowErrorToast(originalRequest)) {
                    toast.error('登录已过期，请重新登录');
                }
                
                setTimeout(async () => {
                    const router = (await import('@/router')).default;
                    router.push('/login');
                }, 1000);
                
                return Promise.reject(error);
            }
            
            // 如果正在刷新Token，将请求加入队列
            if (isRefreshing) {
                return new Promise((resolve, reject) => {
                    failedQueue.push({ resolve, reject, config: originalRequest! });
                });
            }
            
            // 开始刷新Token
            isRefreshing = true;

            try {
                const newToken = await refreshAccessToken();
                
                // 更新原始请求的Token
                originalRequest!.headers.Authorization = `Bearer ${newToken}`;
                
                // 处理队列中的请求
                processQueue();
                
                // 重试原始请求
                return service.request(originalRequest!);
            } catch (refreshError) {
                // 刷新失败，清空队列并登出
                processQueue(refreshError);
                userStore.logout();
                
                if (shouldShowErrorToast(originalRequest)) {
                    toast.error('登录已过期，请重新登录');
                }
                
                setTimeout(async () => {
                    const router = (await import('@/router')).default;
                    router.push('/login');
                }, 1000);
                
                return Promise.reject(refreshError);
            } finally {
                isRefreshing = false;
            }
        } 
        // ==================== 处理 403 权限不足 ====================
        else if (status === 403) {
            // 只有在用户已登录的情况下才提示权限不足
            // 游客的 403 错误静默处理，让调用方决定是否弹出登录框
            if (userStore.isLoggedIn && shouldShowErrorToast(originalRequest)) {
                const msg403 = responseData?.msg || responseData?.message || '权限不足，无法执行此操作';
                toast.warning(msg403);
            }
        } 
        // ==================== 处理网络错误 ====================
        else if (!error.response) {
            // 网络错误（无响应）
            if (shouldShowErrorToast(originalRequest)) {
                toast.error('网络连接失败，请检查网络');
            }
        }
        // ==================== 处理其他错误 ====================
        else {
            const errorMsg = getErrorMessage(responseData?.errorCode) || responseData?.msg || responseData?.message || '网络错误，请稍后重试';
            if (shouldShowErrorToast(originalRequest)) {
                toast.error(errorMsg);
            }
        }
        
        // 始终抛出错误，让调用方可以捕获
        return Promise.reject(error);
    }
);

// ==================== 导出泛型请求方法 ====================

/**
 * 生成缓存键
 */
function buildCacheKey(url: string, params?: any): string {
    const paramStr = params ? JSON.stringify(params) : '';
    return `${url}:${paramStr}`;
}

/**
 * 通用请求方法（支持泛型）
 * @template T 返回数据类型
 * @param config Axios 请求配置
 * @returns Promise<Result<T>>
 */
export function request<T = any>(config: any): Promise<Result<T>> {
    return service.request(config);
}

/**
 * GET 请求（支持请求级缓存）
 * @template T 返回数据类型
 */
export function get<T = any>(url: string, config?: any): Promise<Result<T>> {
    if (config?.cache) {
        const cacheKey = buildCacheKey(url, config.params);
        const ttl = config.cacheTTL || undefined; // undefined 则使用 RequestCache 默认 TTL
        return getRequestCache.get(cacheKey, () => service.get(url, config), ttl);
    }
    return service.get(url, config);
}

/**
 * POST 请求
 * @template T 返回数据类型
 */
export function post<T = any>(url: string, data?: any, config?: any): Promise<Result<T>> {
    return service.post(url, data, config);
}

/**
 * PUT 请求
 * @template T 返回数据类型
 */
export function put<T = any>(url: string, data?: any, config?: any): Promise<Result<T>> {
    return service.put(url, data, config);
}

/**
 * DELETE 请求
 * @template T 返回数据类型
 */
export function del<T = any>(url: string, config?: any): Promise<Result<T>> {
    return service.delete(url, config);
}

/**
 * PATCH 请求
 * @template T 返回数据类型
 */
export function patch<T = any>(url: string, data?: any, config?: any): Promise<Result<T>> {
    return service.patch(url, data, config);
}

// 默认导出（向后兼容）
export default {
    request,
    get,
    post,
    put,
    delete: del,
    patch
};

/** 清除 GET 请求缓存 */
export function clearRequestCache(key?: string): void {
    getRequestCache.clear(key);
}
