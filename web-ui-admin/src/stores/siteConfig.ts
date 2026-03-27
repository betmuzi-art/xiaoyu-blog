import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import { getSysConfig } from '@/api/settings'
import { getPublicSiteConfig } from '@/api/auth'

/**
 * 管理端站点配置 Store
 * 从后端 /api/admin/sys-config/site 获取站点配置
 */
export const useSiteConfigStore = defineStore('admin-siteConfig', () => {
  const site = ref<Record<string, string>>({})
  const loaded = ref(false)
  let loadingPromise: Promise<void> | null = null

  const siteName = computed(() => site.value.siteName || 'BoardPro')
  const siteDescription = computed(() => site.value.siteDescription || '')
  const siteLogo = computed(() => (site.value.siteLogo || '').trim())

  function updateDocumentTitle() {
    if (typeof document === 'undefined' || typeof window === 'undefined') {
      return
    }
    const path = window.location.pathname
    if (path.endsWith('/login')) {
      document.title = `登录 - ${siteName.value} 后台`
    }
  }

  /** 加载站点配置 */
  async function loadConfig(force = false) {
    if (loaded.value && !force) {
      return
    }
    if (loadingPromise) {
      return loadingPromise
    }

    loadingPromise = (async () => {
      const token = localStorage.getItem('admin_token')
      try {
        if (token) {
          const res = await getSysConfig('site')
          const data = (res as any)?.data || res
          if (data && typeof data === 'object') {
            site.value = data
          }
        } else {
          const res = await getPublicSiteConfig()
          const data = (res as any)?.data || res
          if (data?.site && typeof data.site === 'object') {
            site.value = data.site
          }
        }
        loaded.value = true
        updateDocumentTitle()
      } catch (e) {
        console.warn('[SiteConfig] 加载站点配置失败，使用默认值', e)
        loaded.value = true
      } finally {
        loadingPromise = null
      }
    })()

    return loadingPromise
  }

  return { site, loaded, siteName, siteDescription, siteLogo, loadConfig }
})
