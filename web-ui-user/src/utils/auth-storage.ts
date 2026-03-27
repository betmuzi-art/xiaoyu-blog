const AUTH_TOKEN_KEY = 'token'
const AUTH_USER_INFO_KEY = 'userInfo'
const AUTH_STORAGE_KEYS = [AUTH_TOKEN_KEY, AUTH_USER_INFO_KEY] as const

let legacyAuthMigrated = false

type AuthStorageType = 'local' | 'session'

function getStorage(type: AuthStorageType): Storage | null {
  if (typeof window === 'undefined') {
    return null
  }

  try {
    return type === 'local' ? window.localStorage : window.sessionStorage
  } catch (error) {
    console.warn(`[AuthStorage] 无法访问 ${type}Storage:`, error)
    return null
  }
}

/**
 * 将历史遗留在 localStorage 的登录态迁移到 sessionStorage。
 *
 * 这样即使未来再次出现 XSS，攻击者能利用的持久化令牌窗口也会更短。
 */
export function migrateLegacyAuthStorage(): void {
  if (legacyAuthMigrated) {
    return
  }
  legacyAuthMigrated = true

  const session = getStorage('session')
  const local = getStorage('local')
  if (!session || !local) {
    return
  }

  AUTH_STORAGE_KEYS.forEach((key) => {
    try {
      const sessionValue = session.getItem(key)
      const legacyValue = local.getItem(key)

      if (!sessionValue && legacyValue !== null) {
        session.setItem(key, legacyValue)
      }

      if (legacyValue !== null) {
        local.removeItem(key)
      }
    } catch (error) {
      console.warn(`[AuthStorage] 迁移 ${key} 失败:`, error)
    }
  })
}

function readAuthValue(key: typeof AUTH_STORAGE_KEYS[number]): string | null {
  migrateLegacyAuthStorage()
  return getStorage('session')?.getItem(key) ?? null
}

function writeAuthValue(key: typeof AUTH_STORAGE_KEYS[number], value: string): void {
  migrateLegacyAuthStorage()
  try {
    getStorage('session')?.setItem(key, value)
    getStorage('local')?.removeItem(key)
  } catch (error) {
    console.warn(`[AuthStorage] 写入 ${key} 失败:`, error)
  }
}

function removeAuthValue(key: typeof AUTH_STORAGE_KEYS[number]): void {
  try {
    getStorage('session')?.removeItem(key)
    getStorage('local')?.removeItem(key)
  } catch (error) {
    console.warn(`[AuthStorage] 移除 ${key} 失败:`, error)
  }
}

export function getAuthToken(): string | null {
  return readAuthValue(AUTH_TOKEN_KEY)
}

export function setAuthToken(token: string): void {
  if (!token) {
    removeAuthToken()
    return
  }

  writeAuthValue(AUTH_TOKEN_KEY, token)
}

export function removeAuthToken(): void {
  removeAuthValue(AUTH_TOKEN_KEY)
}

export function getAuthUserInfo<T>(): T | null {
  const raw = readAuthValue(AUTH_USER_INFO_KEY)
  if (!raw || raw === 'null') {
    return null
  }

  try {
    return JSON.parse(raw) as T
  } catch (error) {
    console.error('[AuthStorage] 解析 userInfo 失败:', error)
    removeAuthUserInfo()
    return null
  }
}

export function setAuthUserInfo(value: unknown): void {
  if (!value) {
    removeAuthUserInfo()
    return
  }

  writeAuthValue(AUTH_USER_INFO_KEY, JSON.stringify(value))
}

export function removeAuthUserInfo(): void {
  removeAuthValue(AUTH_USER_INFO_KEY)
}

export function clearAuthStorage(): void {
  AUTH_STORAGE_KEYS.forEach(removeAuthValue)
}
