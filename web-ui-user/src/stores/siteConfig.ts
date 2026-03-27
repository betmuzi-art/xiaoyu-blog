import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import { getSiteConfig } from '@/api/auth/auth'
import { extractApiData } from '@/utils/api-helper'
import { applyThemeColorVariables } from '@/utils/theme-helper'

/**
 * 站点配置 Store
 * 从后端 /api/auth/site-config 获取公开配置，全局共享
 */
export const useSiteConfigStore = defineStore('siteConfig', () => {
  const site = ref<Record<string, string>>({})
  const frontend = ref<Record<string, string>>({})
  const security = ref<Record<string, string>>({})
  const oauth = ref<Record<string, string>>({})
  const loaded = ref(false)
  let loadingPromise: Promise<void> | null = null

  function resolveInt(value: string | undefined, fallback: number, min?: number, max?: number) {
    const parsed = Number.parseInt(value || '', 10)
    if (!Number.isFinite(parsed)) {
      return fallback
    }
    if (typeof min === 'number' && parsed < min) {
      return min
    }
    if (typeof max === 'number' && parsed > max) {
      return max
    }
    return parsed
  }

  function resolveFloat(value: string | undefined, fallback: number, min?: number, max?: number) {
    const parsed = Number.parseFloat(value || '')
    if (!Number.isFinite(parsed)) {
      return fallback
    }
    if (typeof min === 'number' && parsed < min) {
      return min
    }
    if (typeof max === 'number' && parsed > max) {
      return max
    }
    return parsed
  }

  // 站点名称，默认 BoardPro
  const siteName = computed(() => site.value.siteName || 'BoardPro')
  const siteDescription = computed(() => site.value.siteDescription || '分享你的灵感，记录美好瞬间 ✨')
  const siteLogo = computed(() => site.value.siteLogo || '')
  const siteKeywords = computed(() => site.value.siteKeywords || '')
  const icp = computed(() => site.value.icp || '')
  const announcement = computed(() => site.value.announcement || '')
  const contactEmail = computed(() => site.value.contactEmail || '')
  const friendLinks = computed(() => site.value.friendLinks || '')
  const friendLinkGuideKicker = computed(() => site.value.friendLinkGuideKicker || '')
  const friendLinkGuideTitle = computed(() => site.value.friendLinkGuideTitle || '')
  const friendLinkGuideSteps = computed(() => site.value.friendLinkGuideSteps || '')
  const friendLinkRulesKicker = computed(() => site.value.friendLinkRulesKicker || '')
  const friendLinkRulesTitle = computed(() => site.value.friendLinkRulesTitle || '')
  const friendLinkRules = computed(() => site.value.friendLinkRules || '')
  const copyright = computed(() => site.value.copyright || '')
  const blogHeroTypingEnabled = computed(() => site.value.blogHeroTypingEnabled !== 'false')
  const blogHeroTypingText = computed(() => site.value.blogHeroTypingText || `在 ${siteName.value} 发现灵感、沉淀观点、继续创作`)
  const blogHeroBackgroundMode = computed(() => {
    const mode = site.value.blogHeroBackgroundMode || 'theme'
    return ['theme', 'image', 'video', 'custom'].includes(mode) ? mode : 'theme'
  })
  const blogHeroBackgroundImage = computed(() => site.value.blogHeroBackgroundImage || '')
  const blogHeroBackgroundVideo = computed(() => site.value.blogHeroBackgroundVideo || '')
  const blogHeroBackgroundOverlay = computed(() => resolveFloat(site.value.blogHeroBackgroundOverlay, 0.32, 0, 0.85))
  const blogHeroBackgroundCss = computed(() => site.value.blogHeroBackgroundCss || '')
  const globalEffectEnabled = computed(() => site.value.globalEffectEnabled !== 'false')
  const globalEffectType = computed(() => site.value.globalEffectType || 'sakura')
  const globalEffectOpacity = computed(() => resolveFloat(site.value.globalEffectOpacity, 0.88, 0.05, 1))
  const globalEffectZIndex = computed(() => resolveInt(site.value.globalEffectZIndex, 9, 1, 99))
  const globalEffectSakuraCount = computed(() => resolveInt(site.value.globalEffectSakuraCount, 120, 20, 300))
  const globalEffectSakuraSpeed = computed(() => resolveFloat(site.value.globalEffectSakuraSpeed, 1, 0.2, 4))
  const globalEffectSakuraWind = computed(() => resolveFloat(site.value.globalEffectSakuraWind, 1, 0, 4))
  const globalEffectSnowCount = computed(() => resolveInt(site.value.globalEffectSnowCount, 250, 40, 400))
  const globalEffectSnowSpeed = computed(() => resolveFloat(site.value.globalEffectSnowSpeed, 1, 0.2, 4))
  const globalEffectSnowWind = computed(() => resolveFloat(site.value.globalEffectSnowWind, 1, 0, 4))
  const globalEffectRainCount = computed(() => resolveInt(site.value.globalEffectRainCount, 600, 120, 900))
  const globalEffectRainSpeed = computed(() => resolveFloat(site.value.globalEffectRainSpeed, 1, 0.2, 4))
  const globalEffectRainWind = computed(() => resolveFloat(site.value.globalEffectRainWind, 1, 0, 4))
  const globalEffectLeafCount = computed(() => resolveInt(site.value.globalEffectLeafCount, 80, 20, 200))
  const globalEffectLeafSpeed = computed(() => resolveFloat(site.value.globalEffectLeafSpeed, 1, 0.2, 4))
  const globalEffectLeafWind = computed(() => resolveFloat(site.value.globalEffectLeafWind, 1, 0, 4))
  const globalEffectSmogCount = computed(() => resolveInt(site.value.globalEffectSmogCount, 40, 10, 120))
  const globalEffectSmogSpeed = computed(() => resolveFloat(site.value.globalEffectSmogSpeed, 1, 0.2, 4))
  const globalEffectSmogWind = computed(() => resolveFloat(site.value.globalEffectSmogWind, 1, 0, 4))
  const globalEffectFireflyCount = computed(() => resolveInt(site.value.globalEffectFireflyCount, 180, 40, 320))
  const globalEffectFireflySpeed = computed(() => resolveFloat(site.value.globalEffectFireflySpeed, 1, 0.2, 4))
  const globalEffectFireflyWind = computed(() => resolveFloat(site.value.globalEffectFireflyWind, 1, 0, 4))
  const globalEffectWarpCount = computed(() => resolveInt(site.value.globalEffectWarpCount, 800, 120, 1600))
  const globalEffectWarpSpeed = computed(() => resolveFloat(site.value.globalEffectWarpSpeed, 1, 0.2, 4))
  const globalEffectWarpWind = computed(() => resolveFloat(site.value.globalEffectWarpWind, 1, 0, 4))
  const globalEffectCustomHtml = computed(() => site.value.globalEffectCustomHtml || '')
  const globalEffectCustomCss = computed(() => site.value.globalEffectCustomCss || '')
  const globalEffectCustomJs = computed(() => site.value.globalEffectCustomJs || '')

  // 前端配置项
  const themeColor = computed(() => frontend.value.themeColor || '#f43f5e')
  const enableDarkMode = computed(() => frontend.value.enableDarkMode !== 'false')
  const defaultAvatar = computed(() => frontend.value.defaultAvatar || '')
  const messageEnabled = computed(() => frontend.value.messageEnabled !== 'false')
  const chatEnabled = computed(() => frontend.value.chatEnabled !== 'false')
  const commentAudit = computed(() => frontend.value.commentAudit === 'true')
  const articleAudit = computed(() => frontend.value.articleAudit === 'true')
  const maxCommentLength = computed(() => parseInt(frontend.value.maxCommentLength || '500') || 500)
  const maxMessageLength = computed(() => parseInt(frontend.value.maxMessageLength || '1000') || 1000)
  const showOnlineCount = computed(() => frontend.value.showOnlineCount !== 'false')
  const watermarkEnabled = computed(() => frontend.value.watermarkEnabled === 'true')
  const watermarkText = computed(() => frontend.value.watermarkText || '')
  const popupAdEnabled = computed(() => frontend.value.popupAdEnabled === 'true')
  const popupAdTitle = computed(() => frontend.value.popupAdTitle || '')
  const popupAdContent = computed(() => frontend.value.popupAdContent || '')
  const popupAdImage = computed(() => frontend.value.popupAdImage || '')
  const popupAdLink = computed(() => frontend.value.popupAdLink || '')
  const popupAdLinkText = computed(() => frontend.value.popupAdLinkText || '立即查看')
  const popupAdBadgeText = computed(() => frontend.value.popupAdBadgeText || '弹窗广告')
  const popupAdConfirmText = computed(() => frontend.value.popupAdConfirmText || '我知道了')
  const popupAdCancelText = computed(() => frontend.value.popupAdCancelText || '稍后再说')
  const popupAdDismissHours = computed(() => parseInt(frontend.value.popupAdDismissHours || '24') || 24)
  const galleryBannerKicker = computed(() => frontend.value.galleryBannerKicker || '时光相册')
  const galleryBannerTitle = computed(() => frontend.value.galleryBannerTitle || '每一张照片都是一次美好的记忆')
  const galleryBannerDescription = computed(() => frontend.value.galleryBannerDescription || '把旅行、城市、自然与生活片段整理成相册集，支持公开浏览，也支持加密访问。')
  const galleryBannerImage = computed(() => frontend.value.galleryBannerImage || '')
  const galleryBannerVideo = computed(() => frontend.value.galleryBannerVideo || '')

  // OAuth 第三方登录启用状态
  const qqLoginEnabled = computed(() => oauth.value.qqEnabled === 'true')
  const wechatLoginEnabled = computed(() => oauth.value.wechatEnabled === 'true')
  const wechatMpLoginEnabled = computed(() => oauth.value.wechatMpEnabled === 'true')
  const emailLoginEnabled = computed(() => oauth.value.emailEnabled !== 'false')

  /** 加载站点配置 */
  async function loadConfig() {
    if (loaded.value) {
      return
    }
    if (loadingPromise) {
      return loadingPromise
    }

    loadingPromise = (async () => {
    try {
      const res = await getSiteConfig()
      const data = extractApiData(res)
      site.value = data?.site || {}
      frontend.value = data?.frontend || {}
      security.value = data?.security || {}
      oauth.value = (data as any)?.oauth || {}
      loaded.value = true

      // 更新页面标题
      document.title = siteName.value

      // 应用主题色 CSS 变量
      if (themeColor.value) {
        applyThemeColorVariables(themeColor.value)
      }

      // 更新 SEO meta 标签
      if (siteKeywords.value) {
        let metaKeywords = document.querySelector('meta[name="keywords"]') as HTMLMetaElement
        if (!metaKeywords) {
          metaKeywords = document.createElement('meta')
          metaKeywords.name = 'keywords'
          document.head.appendChild(metaKeywords)
        }
        metaKeywords.content = siteKeywords.value
      }
      if (siteDescription.value) {
        let metaDesc = document.querySelector('meta[name="description"]') as HTMLMetaElement
        if (!metaDesc) {
          metaDesc = document.createElement('meta')
          metaDesc.name = 'description'
          document.head.appendChild(metaDesc)
        }
        metaDesc.content = siteDescription.value
      }
    } catch (e) {
      console.warn('[SiteConfig] 加载站点配置失败，使用默认值', e)
      loaded.value = true
    } finally {
      loadingPromise = null
    }
    })()

    return loadingPromise
  }

  return { site, frontend, security, oauth, loaded, siteName, siteDescription, siteLogo, siteKeywords, icp, announcement, contactEmail, friendLinks, friendLinkGuideKicker, friendLinkGuideTitle, friendLinkGuideSteps, friendLinkRulesKicker, friendLinkRulesTitle, friendLinkRules, copyright, blogHeroTypingEnabled, blogHeroTypingText, blogHeroBackgroundMode, blogHeroBackgroundImage, blogHeroBackgroundVideo, blogHeroBackgroundOverlay, blogHeroBackgroundCss, globalEffectEnabled, globalEffectType, globalEffectOpacity, globalEffectZIndex, globalEffectSakuraCount, globalEffectSakuraSpeed, globalEffectSakuraWind, globalEffectSnowCount, globalEffectSnowSpeed, globalEffectSnowWind, globalEffectRainCount, globalEffectRainSpeed, globalEffectRainWind, globalEffectLeafCount, globalEffectLeafSpeed, globalEffectLeafWind, globalEffectSmogCount, globalEffectSmogSpeed, globalEffectSmogWind, globalEffectFireflyCount, globalEffectFireflySpeed, globalEffectFireflyWind, globalEffectWarpCount, globalEffectWarpSpeed, globalEffectWarpWind, globalEffectCustomHtml, globalEffectCustomCss, globalEffectCustomJs, themeColor, enableDarkMode, defaultAvatar, messageEnabled, chatEnabled, commentAudit, articleAudit, maxCommentLength, maxMessageLength, showOnlineCount, watermarkEnabled, watermarkText, popupAdEnabled, popupAdTitle, popupAdContent, popupAdImage, popupAdLink, popupAdLinkText, popupAdBadgeText, popupAdConfirmText, popupAdCancelText, popupAdDismissHours, galleryBannerKicker, galleryBannerTitle, galleryBannerDescription, galleryBannerImage, galleryBannerVideo, qqLoginEnabled, wechatLoginEnabled, wechatMpLoginEnabled, emailLoginEnabled, loadConfig }
})

