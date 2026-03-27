import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi } from '@/api/auth'
import { useSiteConfigStore } from '@/stores/siteConfig'

export interface AdminUser {
  id: number
  username: string
  nickname: string
  color: string
  avatarUrl?: string
  signature?: string
  roles: string[]
  permissions: string[]
}

export const useUserStore = defineStore('admin-user', () => {
  const token = ref(localStorage.getItem('admin_token') || '')
  const userInfo = ref<AdminUser | null>(
    JSON.parse(localStorage.getItem('admin_user') || 'null')
  )

  const isLoggedIn = computed(() => !!token.value)
  const roles = computed(() => userInfo.value?.roles || [])
  const permissions = computed(() => userInfo.value?.permissions || [])
  const isAdmin = computed(() => roles.value.includes('ROLE_ADMIN'))

  function hasPermission(required?: string | string[]): boolean {
    if (!required) return true
    if (isAdmin.value) return true

    const requiredList = Array.isArray(required) ? required : [required]
    if (permissions.value.includes('*:*:*')) return true
    return requiredList.some(code => permissions.value.includes(code))
  }

  async function login(form: { username: string; password: string; captcha?: string; captchaKey?: string }) {
    const res = await loginApi(form)
    const data = res.data

    // 检查是否有管理员角色
    if (!data.roles?.includes('ROLE_ADMIN')) {
      throw new Error('权限不足，仅管理员可登录后台')
    }

    token.value = data.token
    userInfo.value = {
      id: data.id,
      username: data.username,
      nickname: data.nickname,
      color: data.color,
      avatarUrl: data.avatarUrl,
      signature: data.signature,
      roles: data.roles || [],
      permissions: data.permissions || []
    }

    localStorage.setItem('admin_token', data.token)
    localStorage.setItem('admin_user', JSON.stringify(userInfo.value))

    // 登录页首次进入时站点配置会跳过加载，这里在拿到 token 后补拉一次品牌配置。
    const siteConfigStore = useSiteConfigStore()
    await siteConfigStore.loadConfig(true)
  }

  async function logout() {
    try {
      await logoutApi()
    } catch { /* 忽略登出接口错误 */ }
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('admin_token')
    localStorage.removeItem('admin_user')
  }

  function patchUserInfo(patch: Partial<AdminUser>) {
    if (!userInfo.value) return
    userInfo.value = { ...userInfo.value, ...patch }
    localStorage.setItem('admin_user', JSON.stringify(userInfo.value))
  }

  return { token, userInfo, isLoggedIn, roles, permissions, isAdmin, hasPermission, login, logout, patchUserInfo }
})
