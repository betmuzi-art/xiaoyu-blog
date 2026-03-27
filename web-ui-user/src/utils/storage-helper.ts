/**
 * 本地存储工具类
 * 提供类型安全的 localStorage 和 sessionStorage 操作
 */

/**
 * 存储类型
 */
type StorageType = 'local' | 'session';

/**
 * 存储选项
 */
interface StorageOptions {
  /** 过期时间（毫秒） */
  expires?: number;
  /** 存储类型，默认 'local' */
  type?: StorageType;
}

/**
 * 存储数据结构
 */
interface StorageData<T> {
  value: T;
  expires?: number;
}

class StorageHelper {
  /**
   * 获取存储对象
   */
  private getStorage(type: StorageType): Storage {
    return type === 'local' ? localStorage : sessionStorage;
  }

  /**
   * 设置存储项
   */
  set<T>(key: string, value: T, options: StorageOptions = {}): void {
    const { expires, type = 'local' } = options;
    const storage = this.getStorage(type);

    const data: StorageData<T> = {
      value,
      expires: expires ? Date.now() + expires : undefined
    };

    try {
      storage.setItem(key, JSON.stringify(data));
    } catch (error) {
      console.error('存储失败:', error);
    }
  }

  /**
   * 获取存储项
   */
  get<T>(key: string, type: StorageType = 'local'): T | null {
    const storage = this.getStorage(type);

    try {
      const item = storage.getItem(key);
      if (!item) {
        return null;
      }

      const data: StorageData<T> = JSON.parse(item);

      // 检查是否过期
      if (data.expires && Date.now() > data.expires) {
        this.remove(key, type);
        return null;
      }

      return data.value;
    } catch (error) {
      console.error('读取存储失败:', error);
      return null;
    }
  }

  /**
   * 移除存储项
   */
  remove(key: string, type: StorageType = 'local'): void {
    const storage = this.getStorage(type);
    storage.removeItem(key);
  }

  /**
   * 清空存储
   */
  clear(type: StorageType = 'local'): void {
    const storage = this.getStorage(type);
    storage.clear();
  }

  /**
   * 检查存储项是否存在
   */
  has(key: string, type: StorageType = 'local'): boolean {
    return this.get(key, type) !== null;
  }

  /**
   * 获取所有键
   */
  keys(type: StorageType = 'local'): string[] {
    const storage = this.getStorage(type);
    return Object.keys(storage);
  }

  /**
   * 获取存储大小（字节）
   */
  size(type: StorageType = 'local'): number {
    const storage = this.getStorage(type);
    let size = 0;

    for (let i = 0; i < storage.length; i++) {
      const key = storage.key(i);
      if (key) {
        const value = storage.getItem(key);
        if (value) {
          size += key.length + value.length;
        }
      }
    }

    return size;
  }
}

// 导出单例
export const storage = new StorageHelper();

/**
 * 常用存储键
 */
export const STORAGE_KEYS = {
  TOKEN: 'token',
  USER_INFO: 'userInfo',
  THEME: 'theme',
  LANGUAGE: 'language',
  SETTINGS: 'settings'
} as const;

/**
 * 使用示例：
 * 
 * // 设置存储
 * storage.set('user', { name: 'John', age: 30 });
 * 
 * // 设置带过期时间的存储（1小时）
 * storage.set('token', 'abc123', { expires: 3600000 });
 * 
 * // 获取存储
 * const user = storage.get<User>('user');
 * 
 * // 使用 sessionStorage
 * storage.set('temp', 'data', { type: 'session' });
 * 
 * // 移除存储
 * storage.remove('user');
 * 
 * // 清空所有存储
 * storage.clear();
 */
