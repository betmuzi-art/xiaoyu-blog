/**
 * 请求缓存工具
 * 提供请求去重和缓存功能，避免重复请求
 */

export interface CacheOptions {
  /** 缓存过期时间（毫秒），默认 5000ms */
  ttl?: number;
  /** 是否启用调试日志 */
  debug?: boolean;
}

interface CacheEntry<T> {
  data: T;
  timestamp: number;
}

export class RequestCache {
  private cache = new Map<string, CacheEntry<any>>();
  private pendingRequests = new Map<string, Promise<any>>();
  private readonly ttl: number;
  private readonly debug: boolean;

  constructor(options: CacheOptions = {}) {
    this.ttl = options.ttl || 5000;
    this.debug = options.debug || false;
  }

  /**
   * 获取数据（带缓存和去重）
   * @param key 缓存键
   * @param fetcher 数据获取函数
   * @param ttlOverride 可选的单次缓存过期时间（毫秒），覆盖实例默认 TTL
   * @returns 数据
   */
  async get<T>(key: string, fetcher: () => Promise<T>, ttlOverride?: number): Promise<T> {
    const effectiveTtl = ttlOverride ?? this.ttl;

    // 1. 检查缓存
    const cached = this.cache.get(key);
    if (cached && Date.now() - cached.timestamp < effectiveTtl) {
      this.log(`缓存命中: ${key}`);
      return cached.data;
    }

    // 2. 检查是否有正在进行的请求（去重）
    const pending = this.pendingRequests.get(key);
    if (pending) {
      this.log(`请求去重: ${key}`);
      return pending;
    }

    // 3. 发起新请求
    this.log(`发起新请求: ${key}`);
    const promise = fetcher()
      .then((data) => {
        // 缓存数据
        this.cache.set(key, { data, timestamp: Date.now() });
        // 移除待处理请求
        this.pendingRequests.delete(key);
        return data;
      })
      .catch((err) => {
        // 请求失败，移除待处理请求
        this.pendingRequests.delete(key);
        throw err;
      });

    this.pendingRequests.set(key, promise);
    return promise;
  }

  /**
   * 清除缓存
   * @param key 缓存键（可选，不传则清除所有）
   */
  clear(key?: string): void {
    if (key) {
      this.cache.delete(key);
      this.log(`清除缓存: ${key}`);
    } else {
      this.cache.clear();
      this.log('清除所有缓存');
    }
  }

  /**
   * 清除过期缓存
   */
  clearExpired(): void {
    const now = Date.now();
    let count = 0;

    for (const [key, entry] of this.cache.entries()) {
      if (now - entry.timestamp >= this.ttl) {
        this.cache.delete(key);
        count++;
      }
    }

    if (count > 0) {
      this.log(`清除 ${count} 个过期缓存`);
    }
  }

  /**
   * 获取缓存大小
   */
  get size(): number {
    return this.cache.size;
  }

  /**
   * 调试日志
   */
  private log(...args: any[]): void {
    // 调试日志已禁用
  }
}

// 导出默认实例
export const requestCache = new RequestCache({ debug: false });
