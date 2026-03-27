import axios from 'axios'
import type { InternalAxiosRequestConfig, AxiosError } from 'axios'
import type { Result } from '@/types'
import { ElMessage } from '@/utils/element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { RequestCache } from './request-cache'
import { getErrorMessage } from './error-handler'

// ==================== 自定义请求配置类型 ====================

/** 扩展 Axios 请求配置，支持缓存和重试 */
declare module 'axios' {
  interface AxiosRequestConfig {
    /** 是否启用请求级缓存（仅 GET 请求有效） */
    cache?: boolean
    /** 缓存过期时间（毫秒），默认 60000 */
    cacheTTL?: number
    /** 失败重试次数（仅 GET 请求有效），最大 2 */
    retry?: number
    /** 重试间隔（毫秒），默认 1000 */
    retryDelay?: number
    /** 内部使用：当前剩余重试次数 */
    _retryCount?: number
  }
}

// 请求缓存单例（默认 TTL 60s）
const getRequestCache = new RequestCache({ ttl: 60000 })

NProgress.configure({ showSpinner: false, minimum: 0.1 })

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json;charset=UTF-8' }
})

// 请求拦截器
service.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    NProgress.start()
    const token = localStorage.getItem('admin_token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    NProgress.done()
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    NProgress.done()
    const res = response.data as Result

    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 200 || res.code === 0) {
        return response
      }

      // 业务失败：优先使用 errorCode 映射的用户友好消息
      const errorMsg = getErrorMessage(res.errorCode) || res.msg || res.message || '请求失败'
      ElMessage.error(errorMsg)
      return Promise.reject(new Error(errorMsg))
    }

    return response
  },
  async (error: AxiosError) => {
    NProgress.done()

    // ==================== GET 请求自动重试（仅网络错误） ====================
    const retryConfig = error.config
    if (retryConfig && retryConfig.method?.toUpperCase() === 'GET' && !error.response) {
      if (retryConfig._retryCount === undefined) {
        retryConfig._retryCount = Math.min(retryConfig.retry ?? 2, 2)
      }

      if (retryConfig._retryCount > 0) {
        retryConfig._retryCount--
        const delay = retryConfig.retryDelay || 1000
        await new Promise(resolve => setTimeout(resolve, delay))
        return service.request(retryConfig)
      }
    }

    const status = error.response?.status
    const responseData = error.response?.data as any

    if (status === 401) {
      ElMessage.error('登录已过期，请重新登录')
      localStorage.removeItem('admin_token')
      localStorage.removeItem('admin_user')
      window.location.href = '/login'
    } else if (!error.response) {
      ElMessage.error('网络连接失败，请检查网络')
    } else {
      const errorMsg = getErrorMessage(responseData?.errorCode) || responseData?.msg || responseData?.message || '网络错误，请稍后重试'
      ElMessage.error(errorMsg)
    }
    return Promise.reject(error)
  }
)

// ==================== 导出泛型请求方法 ====================

/** 生成缓存键 */
function buildCacheKey(url: string, params?: any): string {
  const paramStr = params ? JSON.stringify(params) : ''
  return `${url}:${paramStr}`
}

/** GET 请求（支持请求级缓存） */
export function get<T = any>(url: string, config?: any): Promise<Result<T>> {
  if (config?.cache) {
    const cacheKey = buildCacheKey(url, config.params)
    const ttl = config.cacheTTL || undefined
    return getRequestCache.get(cacheKey, () => service.get(url, config).then(res => res.data), ttl)
  }
  return service.get(url, config).then(res => res.data)
}

/** POST 请求 */
export function post<T = any>(url: string, data?: any, config?: any): Promise<Result<T>> {
  return service.post(url, data, config).then(res => res.data)
}

/** PUT 请求 */
export function put<T = any>(url: string, data?: any): Promise<Result<T>> {
  return service.put(url, data).then(res => res.data)
}

/** DELETE 请求 */
export function del<T = any>(url: string, config?: any): Promise<Result<T>> {
  return service.delete(url, config).then(res => res.data)
}

/** 清除 GET 请求缓存 */
export function clearRequestCache(key?: string): void {
  getRequestCache.clear(key)
}

export default service
