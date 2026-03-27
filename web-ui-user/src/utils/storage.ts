import { clearAuthStorage } from './auth-storage'

/**
 * 本地存储工具
 * 提供安全的 localStorage 操作，避免影响其他应用数据
 */

/**
 * 应用使用的 localStorage key 列表
 * 只清理这些 key，避免影响其他应用或浏览器扩展
 */
const APP_STORAGE_KEYS = [
  'theme',
  'language',
  'siteConfig',
  'lastVisit',
  'readArticles',
  'draftArticle',
  'draftMessage',
  'notificationSettings',
  'chatSettings'
] as const

/**
 * 清除应用相关的 localStorage 数据
 * 只清除应用使用的 key，不影响其他应用数据
 */
export function clearAppStorage(): void {
  clearAuthStorage()

  APP_STORAGE_KEYS.forEach(key => {
    try {
      localStorage.removeItem(key)
    } catch (error) {
      console.warn(`清除 localStorage key "${key}" 失败:`, error)
    }
  })
}

/**
 * 清除所有应用数据（包括 sessionStorage）
 * 用于完全重置应用状态
 */
export function clearAllAppData(): void {
  // 清除应用使用的 localStorage 与认证会话数据
  clearAppStorage()
}

/**
 * 获取应用存储的值
 */
export function getAppStorage<T = string>(key: string): T | null {
  try {
    const value = localStorage.getItem(key)
    if (value === null) return null

    // 尝试解析 JSON
    try {
      return JSON.parse(value) as T
    } catch {
      return value as T
    }
  } catch (error) {
    console.warn(`读取 localStorage key "${key}" 失败:`, error)
    return null
  }
}

/**
 * 设置应用存储的值
 */
export function setAppStorage(key: string, value: any): void {
  try {
    const stringValue = typeof value === 'string' ? value : JSON.stringify(value)
    localStorage.setItem(key, stringValue)
  } catch (error) {
    console.warn(`设置 localStorage key "${key}" 失败:`, error)
  }
}

/**
 * 移除应用存储的值
 */
export function removeAppStorage(key: string): void {
  try {
    localStorage.removeItem(key)
  } catch (error) {
    console.warn(`移除 localStorage key "${key}" 失败:`, error)
  }
}
