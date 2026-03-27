<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import {
  deleteFriendLinkApplication,
  getFriendLinkApplications,
  getSysConfig,
  saveSysConfig,
  updateFriendLinkApplicationStatus,
  uploadImage,
  uploadVideo,
  type FriendLinkApplicationVO
} from '@/api/settings'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { Loading, Plus } from '@element-plus/icons-vue'
import type { UploadProps, UploadRequestOptions } from 'element-plus'

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const heroUploading = ref(false)
const heroVideoUploading = ref(false)
const siteConfigStore = useSiteConfigStore()
const friendLinksPlaceholder = `[
  {
    "name": "示例站点",
    "url": "https://example.com",
    "description": "一句话介绍这个站点的内容与风格",
    "avatar": "https://example.com/logo.png",
    "category": "技术博客",
    "tags": ["前端", "随笔"],
    "badge": "精选推荐",
    "featured": true
  }
]`
const showFriendLinksJson = ref(false)
const friendLinksLoadError = ref('')
const friendLinkAvatarUploadingId = ref<number | null>(null)
const friendLinkApplicationLoading = ref(false)
const friendLinkApplicationKeyword = ref('')
const friendLinkApplicationStatus = ref<number | ''>('')
const friendLinkApplicationPage = ref(1)
const friendLinkApplicationPageSize = ref(10)
const friendLinkApplicationTotal = ref(0)
const friendLinkApplicationItems = ref<FriendLinkApplicationVO[]>([])
const friendLinkApplicationProcessingId = ref<number | null>(null)
let friendLinkSeed = 0

interface FriendLinkEditorItem {
  id: number
  expanded: boolean
  name: string
  url: string
  description: string
  avatar: string
  category: string
  tagsText: string
  badge: string
  featured: boolean
}

const form = ref({
  siteName: 'BoardPro',
  siteDescription: '',
  siteLogo: '',
  siteKeywords: '',
  icp: '',
  announcement: '',
  contactEmail: '',
  friendLinks: '',
  friendLinkGuideKicker: '',
  friendLinkGuideTitle: '',
  friendLinkGuideSteps: '',
  friendLinkRulesKicker: '',
  friendLinkRulesTitle: '',
  friendLinkRules: '',
  copyright: '',
  blogHeroTypingEnabled: 'true',
  blogHeroTypingText: '',
  blogHeroBackgroundMode: 'theme',
  blogHeroBackgroundImage: '',
  blogHeroBackgroundVideo: '',
  blogHeroBackgroundOverlay: '0.32',
  blogHeroBackgroundCss: '',
  globalEffectEnabled: 'true',
  globalEffectType: 'sakura',
  globalEffectOpacity: '0.88',
  globalEffectZIndex: '9',
  globalEffectSakuraCount: '120',
  globalEffectSakuraSpeed: '1',
  globalEffectSakuraWind: '1',
  globalEffectSnowCount: '250',
  globalEffectSnowSpeed: '1',
  globalEffectSnowWind: '1',
  globalEffectRainCount: '600',
  globalEffectRainSpeed: '1',
  globalEffectRainWind: '1',
  globalEffectLeafCount: '80',
  globalEffectLeafSpeed: '1',
  globalEffectLeafWind: '1',
  globalEffectSmogCount: '40',
  globalEffectSmogSpeed: '1',
  globalEffectSmogWind: '1',
  globalEffectFireflyCount: '180',
  globalEffectFireflySpeed: '1',
  globalEffectFireflyWind: '1',
  globalEffectWarpCount: '800',
  globalEffectWarpSpeed: '1',
  globalEffectWarpWind: '1',
  globalEffectCustomHtml: '',
  globalEffectCustomCss: '',
  globalEffectCustomJs: ''
})

const friendLinksPreview = computed(() => {
  return JSON.stringify(buildFriendLinksPayload(), null, 2)
})

const friendLinkItems = ref<FriendLinkEditorItem[]>([])

function nextFriendLinkId() {
  friendLinkSeed += 1
  return friendLinkSeed
}

function createFriendLinkEditorItem(overrides: Partial<FriendLinkEditorItem> = {}): FriendLinkEditorItem {
  return {
    expanded: false,
    name: '',
    url: '',
    description: '',
    avatar: '',
    category: '',
    tagsText: '',
    badge: '',
    featured: false,
    ...overrides,
    id: nextFriendLinkId()
  }
}

function normalizeString(value: unknown): string {
  return typeof value === 'string' ? value.trim() : ''
}

function normalizeTagsText(value: unknown): string {
  if (Array.isArray(value)) {
    return value
      .filter((item): item is string => typeof item === 'string')
      .map((item) => item.trim())
      .filter(Boolean)
      .join(', ')
  }

  if (typeof value === 'string') {
    return value
      .split(/[,\s，]+/)
      .map((item) => item.trim())
      .filter(Boolean)
      .join(', ')
  }

  return ''
}

function normalizeUrl(value: string): string {
  const trimmed = value.trim()
  if (!trimmed) {
    return ''
  }

  return /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`
}

function parseTagsText(tagsText: string): string[] {
  return tagsText
    .split(/[,\s，]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

function parseFriendLinks(raw: string): FriendLinkEditorItem[] {
  if (!raw.trim()) {
    return []
  }

  const parsed = JSON.parse(raw)
  if (!Array.isArray(parsed)) {
    throw new Error('友链配置必须是数组')
  }

  return parsed
    .filter((item): item is Record<string, unknown> => Boolean(item) && typeof item === 'object')
    .map((item) =>
      createFriendLinkEditorItem({
        expanded: false,
        name: normalizeString(item.name),
        url: normalizeString(item.url),
        description: normalizeString(item.description),
        avatar: normalizeString(item.avatar),
        category: normalizeString(item.category),
        tagsText: normalizeTagsText(item.tags),
        badge: normalizeString(item.badge),
        featured: item.featured === true
      })
    )
}

function hasFriendLinkContent(item: FriendLinkEditorItem): boolean {
  return [
    item.name,
    item.url,
    item.description,
    item.avatar,
    item.category,
    item.tagsText,
    item.badge
  ].some((value) => value.trim().length > 0) || item.featured
}

function buildFriendLinksPayload() {
  return friendLinkItems.value
    .filter((item) => hasFriendLinkContent(item))
    .map((item) => {
      const tags = parseTagsText(item.tagsText)
      const payload: Record<string, unknown> = {
        name: item.name.trim(),
        url: normalizeUrl(item.url),
      }

      if (item.description.trim()) payload.description = item.description.trim()
      if (item.avatar.trim()) payload.avatar = item.avatar.trim()
      if (item.category.trim()) payload.category = item.category.trim()
      if (tags.length > 0) payload.tags = tags
      if (item.badge.trim()) payload.badge = item.badge.trim()
      if (item.featured) payload.featured = true

      return payload
    })
}

function syncFriendLinksEditor(raw: string) {
  friendLinksLoadError.value = ''
  if (!raw.trim()) {
    friendLinkItems.value = []
    return
  }

  try {
    friendLinkItems.value = parseFriendLinks(raw)
  } catch (error) {
    friendLinkItems.value = []
    friendLinksLoadError.value = resolveErrorMessage(error, '友链 JSON 解析失败')
    showFriendLinksJson.value = true
  }
}

function handleAddFriendLink() {
  friendLinkItems.value.push(createFriendLinkEditorItem({ expanded: true }))
}

function handleUseFriendLinksExample() {
  friendLinkItems.value = [
    createFriendLinkEditorItem({
      expanded: true,
      name: '示例站点',
      url: 'https://example.com',
      description: '一句话介绍这个站点的内容与风格',
      avatar: 'https://example.com/logo.png',
      category: '技术博客',
      tagsText: '前端, 随笔',
      badge: '精选推荐',
      featured: true
    })
  ]
  friendLinksLoadError.value = ''
}

function handleRemoveFriendLink(index: number) {
  friendLinkItems.value.splice(index, 1)
}

function handleDuplicateFriendLink(item: FriendLinkEditorItem) {
  friendLinkItems.value.push(
    createFriendLinkEditorItem({
      expanded: true,
      name: item.name ? `${item.name} 副本` : '',
      url: item.url,
      description: item.description,
      avatar: item.avatar,
      category: item.category,
      tagsText: item.tagsText,
      badge: item.badge,
      featured: false
    })
  )
}

function toggleFriendLinkExpanded(itemId: number) {
  const target = friendLinkItems.value.find((item) => item.id === itemId)
  if (target) {
    target.expanded = !target.expanded
  }
}

function handleMoveFriendLink(index: number, offset: -1 | 1) {
  const targetIndex = index + offset
  if (targetIndex < 0 || targetIndex >= friendLinkItems.value.length) {
    return
  }

  const items = [...friendLinkItems.value]
  const removed = items.splice(index, 1)
  if (removed.length === 0) {
    return
  }
  const current = removed[0]
  if (!current) {
    return
  }
  items.splice(targetIndex, 0, current)
  friendLinkItems.value = items
}

function clearFriendLinkAvatar(itemId: number) {
  const target = friendLinkItems.value.find((item) => item.id === itemId)
  if (target) {
    target.avatar = ''
  }
}

async function handleFriendLinkAvatarUpload(options: UploadRequestOptions, itemId: number) {
  friendLinkAvatarUploadingId.value = itemId
  try {
    const res = await uploadImage(options.file)
    const url = res?.data?.url || res?.url
    if (url) {
      const target = friendLinkItems.value.find((item) => item.id === itemId)
      if (target) {
        target.avatar = url
      }
      ElMessage.success('友链 Logo 上传成功')
    } else {
      ElMessage.error('上传失败，未获取到 URL')
    }
  } catch (e: unknown) {
    ElMessage.error(resolveErrorMessage(e, '上传失败'))
  } finally {
    friendLinkAvatarUploadingId.value = null
  }
}

async function handleCopyFriendLinksJson() {
  const content = friendLinksLoadError.value ? form.value.friendLinks : friendLinksPreview.value
  try {
    await navigator.clipboard.writeText(content)
    ElMessage.success('JSON 已复制')
  } catch {
    ElMessage.error('复制失败，请手动复制')
  }
}

function handleReparseFriendLinks() {
  try {
    friendLinkItems.value = parseFriendLinks(form.value.friendLinks)
    friendLinksLoadError.value = ''
    ElMessage.success('JSON 已成功转换为可视化表单')
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error, '友链 JSON 仍然无法解析'))
  }
}

function resolveFriendLinkApplicationStatusLabel(status: number) {
  if (status === 1) return '已通过'
  if (status === 2) return '已拒绝'
  return '待处理'
}

function resolveFriendLinkApplicationStatusType(status: number) {
  if (status === 1) return 'success'
  if (status === 2) return 'danger'
  return 'warning'
}

function formatDateTime(value?: string | null) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}

async function loadFriendLinkApplications() {
  friendLinkApplicationLoading.value = true
  try {
    const res = await getFriendLinkApplications({
      page: friendLinkApplicationPage.value,
      pageSize: friendLinkApplicationPageSize.value,
      keyword: friendLinkApplicationKeyword.value.trim() || undefined,
      status: friendLinkApplicationStatus.value === '' ? null : Number(friendLinkApplicationStatus.value)
    })
    friendLinkApplicationItems.value = res.data?.records || []
    friendLinkApplicationTotal.value = res.data?.total || 0
  } catch {
    // 由请求拦截器统一提示
  } finally {
    friendLinkApplicationLoading.value = false
  }
}

function handleFriendLinkApplicationSearch() {
  friendLinkApplicationPage.value = 1
  loadFriendLinkApplications()
}

function handleFriendLinkApplicationPageChange(page: number) {
  friendLinkApplicationPage.value = page
  loadFriendLinkApplications()
}

async function handleUpdateFriendLinkApplicationStatus(item: FriendLinkApplicationVO, status: number) {
  if (friendLinkApplicationProcessingId.value === item.id || item.status === status) {
    return
  }

  friendLinkApplicationProcessingId.value = item.id
  try {
    await updateFriendLinkApplicationStatus(item.id, status)
    ElMessage.success(`申请状态已更新为「${resolveFriendLinkApplicationStatusLabel(status)}」`)
    await loadFriendLinkApplications()
  } catch {
    // 由请求拦截器统一提示
  } finally {
    friendLinkApplicationProcessingId.value = null
  }
}

async function handleDeleteFriendLinkApplication(item: FriendLinkApplicationVO) {
  try {
    await ElMessageBox.confirm(`确定要删除「${item.siteName}」的友链申请吗？`, '删除申请', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    friendLinkApplicationProcessingId.value = item.id
    await deleteFriendLinkApplication(item.id)
    if (friendLinkApplicationItems.value.length === 1 && friendLinkApplicationPage.value > 1) {
      friendLinkApplicationPage.value -= 1
    }
    ElMessage.success('友链申请已删除')
    await loadFriendLinkApplications()
  } catch {
    // 取消或请求失败时不额外提示
  } finally {
    friendLinkApplicationProcessingId.value = null
  }
}

function handleImportFriendLinkApplication(item: FriendLinkApplicationVO) {
  const normalizedSiteUrl = normalizeUrl(item.siteUrl)
  const existing = friendLinkItems.value.find((friendLink) => normalizeUrl(friendLink.url) === normalizedSiteUrl)
  if (existing) {
    existing.expanded = true
    ElMessage.info('这个站点已经在公开友链配置里了')
    return
  }

  friendLinkItems.value.unshift(
    createFriendLinkEditorItem({
      expanded: true,
      name: item.siteName,
      url: item.siteUrl,
      description: item.siteDescription,
      avatar: item.siteLogo || '',
      category: '友情链接',
      tagsText: item.tags || '',
      badge: item.status === 1 ? '已通过申请' : '',
      featured: false
    })
  )
  ElMessage.success('已导入到公开友链配置，记得再点击右上角保存设置')
}

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof Error && error.message) return error.message
  if (typeof error === 'string' && error.trim()) return error
  return fallback
}

async function loadConfig() {
  loading.value = true
  try {
    const res = await getSysConfig('site')
    const data = res.data || {}
    form.value = {
      siteName: data.siteName || 'BoardPro',
      siteDescription: data.siteDescription || '',
      siteLogo: data.siteLogo || '',
      siteKeywords: data.siteKeywords || '',
      icp: data.icp || '',
      announcement: data.announcement || '',
      contactEmail: data.contactEmail || '',
      friendLinks: data.friendLinks || '',
      friendLinkGuideKicker: data.friendLinkGuideKicker || '',
      friendLinkGuideTitle: data.friendLinkGuideTitle || '',
      friendLinkGuideSteps: data.friendLinkGuideSteps || '',
      friendLinkRulesKicker: data.friendLinkRulesKicker || '',
      friendLinkRulesTitle: data.friendLinkRulesTitle || '',
      friendLinkRules: data.friendLinkRules || '',
      copyright: data.copyright || '',
      blogHeroTypingEnabled: data.blogHeroTypingEnabled || 'true',
      blogHeroTypingText: data.blogHeroTypingText || '',
      blogHeroBackgroundMode: data.blogHeroBackgroundMode || 'theme',
      blogHeroBackgroundImage: data.blogHeroBackgroundImage || '',
      blogHeroBackgroundVideo: data.blogHeroBackgroundVideo || '',
      blogHeroBackgroundOverlay: data.blogHeroBackgroundOverlay || '0.32',
      blogHeroBackgroundCss: data.blogHeroBackgroundCss || '',
      globalEffectEnabled: data.globalEffectEnabled || 'true',
      globalEffectType: data.globalEffectType || 'sakura',
      globalEffectOpacity: data.globalEffectOpacity || '0.88',
      globalEffectZIndex: data.globalEffectZIndex || '9',
      globalEffectSakuraCount: data.globalEffectSakuraCount || '120',
      globalEffectSakuraSpeed: data.globalEffectSakuraSpeed || '1',
      globalEffectSakuraWind: data.globalEffectSakuraWind || '1',
      globalEffectSnowCount: data.globalEffectSnowCount || '250',
      globalEffectSnowSpeed: data.globalEffectSnowSpeed || '1',
      globalEffectSnowWind: data.globalEffectSnowWind || '1',
      globalEffectRainCount: data.globalEffectRainCount || '600',
      globalEffectRainSpeed: data.globalEffectRainSpeed || '1',
      globalEffectRainWind: data.globalEffectRainWind || '1',
      globalEffectLeafCount: data.globalEffectLeafCount || '80',
      globalEffectLeafSpeed: data.globalEffectLeafSpeed || '1',
      globalEffectLeafWind: data.globalEffectLeafWind || '1',
      globalEffectSmogCount: data.globalEffectSmogCount || '40',
      globalEffectSmogSpeed: data.globalEffectSmogSpeed || '1',
      globalEffectSmogWind: data.globalEffectSmogWind || '1',
      globalEffectFireflyCount: data.globalEffectFireflyCount || '180',
      globalEffectFireflySpeed: data.globalEffectFireflySpeed || '1',
      globalEffectFireflyWind: data.globalEffectFireflyWind || '1',
      globalEffectWarpCount: data.globalEffectWarpCount || '800',
      globalEffectWarpSpeed: data.globalEffectWarpSpeed || '1',
      globalEffectWarpWind: data.globalEffectWarpWind || '1',
      globalEffectCustomHtml: data.globalEffectCustomHtml || '',
      globalEffectCustomCss: data.globalEffectCustomCss || '',
      globalEffectCustomJs: data.globalEffectCustomJs || ''
    }
    syncFriendLinksEditor(form.value.friendLinks)
  } catch {
    // 由请求拦截器统一提示
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  saving.value = true
  if (friendLinksLoadError.value) {
    ElMessage.error('请先修复友链 JSON，再进行保存')
    saving.value = false
    return
  }

  const friendLinksPayload = buildFriendLinksPayload()
  const missingRequired = friendLinksPayload.find((item) => !(item.name && item.url))
  if (missingRequired) {
    ElMessage.error('友链名称和访问地址不能为空')
    saving.value = false
    return
  }

  try {
    form.value.friendLinks = friendLinksPayload.length > 0
      ? JSON.stringify(friendLinksPayload, null, 2)
      : ''

    await saveSysConfig('site', form.value as unknown as Record<string, string>)
    ElMessage.success('保存成功')
    await siteConfigStore.loadConfig(true)
  } catch {
    // 由请求拦截器统一提示
  } finally {
    saving.value = false
  }
}

const beforeImageUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/svg+xml', 'image/webp']
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('仅支持 JPG/PNG/GIF/SVG/WebP 格式')
    return false
  }
  if (rawFile.size > 2 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 2MB')
    return false
  }
  return true
}

const beforeVideoUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const allowedTypes = ['video/mp4', 'video/webm', 'video/ogg', 'video/quicktime', 'video/x-m4v']
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('仅支持 MP4/WebM/Ogg/MOV 格式')
    return false
  }
  if (rawFile.size > 80 * 1024 * 1024) {
    ElMessage.error('视频大小不能超过 80MB')
    return false
  }
  return true
}

async function handleLogoUpload(options: UploadRequestOptions) {
  uploading.value = true
  try {
    const res = await uploadImage(options.file)
    const url = res?.data?.url || res?.url
    if (url) {
      form.value.siteLogo = url
      ElMessage.success('Logo 上传成功')
    } else {
      ElMessage.error('上传失败，未获取到 URL')
    }
  } catch (e: unknown) {
    ElMessage.error(resolveErrorMessage(e, '上传失败'))
  } finally {
    uploading.value = false
  }
}

async function handleBlogHeroBackgroundUpload(options: UploadRequestOptions) {
  heroUploading.value = true
  try {
    const res = await uploadImage(options.file)
    const url = res?.data?.url || res?.url
    if (url) {
      form.value.blogHeroBackgroundImage = url
      ElMessage.success('博客导览背景上传成功')
    } else {
      ElMessage.error('上传失败，未获取到 URL')
    }
  } catch (e: unknown) {
    ElMessage.error(resolveErrorMessage(e, '上传失败'))
  } finally {
    heroUploading.value = false
  }
}

async function handleBlogHeroBackgroundVideoUpload(options: UploadRequestOptions) {
  heroVideoUploading.value = true
  try {
    const res = await uploadVideo(options.file as File)
    const url = res?.data?.url || res?.url
    if (url) {
      form.value.blogHeroBackgroundVideo = url
      ElMessage.success('博客导览背景视频上传成功')
    } else {
      ElMessage.error('上传失败，未获取到 URL')
    }
  } catch (e: unknown) {
    ElMessage.error(resolveErrorMessage(e, '上传失败'))
  } finally {
    heroVideoUploading.value = false
  }
}

function clearLogo() {
  form.value.siteLogo = ''
}

function clearBlogHeroBackground() {
  form.value.blogHeroBackgroundImage = ''
}

function clearBlogHeroBackgroundVideo() {
  form.value.blogHeroBackgroundVideo = ''
}
onMounted(() => {
  loadConfig()
  loadFriendLinkApplications()
})
</script>

<template>
  <div class="settings-page" v-loading="loading">
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">🌐</span>
        <div>
          <h3>站点设置</h3>
          <p class="page-desc">配置站点基础信息、博客导览文案、SEO 参数和公告内容。</p>
        </div>
      </div>
      <button class="save-btn" :disabled="saving" @click="handleSave">
        {{ saving ? '保存中...' : '保存设置' }}
      </button>
    </div>

    <div class="page-body">
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">🧭</span>
            基本信息
          </div>
        </div>
        <div class="card-body">
          <div class="form-row">
            <div class="form-group">
              <label>站点名称</label>
              <el-input v-model="form.siteName" placeholder="如 BoardPro" />
            </div>
            <div class="form-group">
              <label>联系邮箱</label>
              <el-input v-model="form.contactEmail" placeholder="如 admin@example.com" />
            </div>
          </div>
          <div class="form-group">
            <label>站点描述</label>
            <el-input v-model="form.siteDescription" type="textarea" :rows="2" placeholder="一句话描述你的站点" />
          </div>
          <div class="form-group">
            <label>站点 Logo</label>
            <div class="logo-upload-area">
              <div v-if="form.siteLogo" class="logo-preview">
                <img :src="form.siteLogo" alt="站点 Logo" />
                <div class="logo-actions">
                  <button class="remove-logo-btn" @click="clearLogo">🗑️ 移除</button>
                </div>
              </div>
              <el-upload
                v-else
                class="logo-uploader"
                :show-file-list="false"
                :before-upload="beforeImageUpload"
                :http-request="handleLogoUpload"
                accept="image/*"
              >
                <div class="upload-trigger" :class="{ uploading }">
                  <el-icon v-if="uploading" class="is-loading" :size="28"><Loading /></el-icon>
                  <template v-else>
                    <el-icon :size="28"><Plus /></el-icon>
                    <span>点击上传 Logo</span>
                  </template>
                </div>
              </el-upload>
              <div class="logo-tip">支持 JPG/PNG/GIF/SVG/WebP，大小不超过 2MB</div>
            </div>
          </div>
        </div>
      </div>

      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">⌨️</span>
            博客导览
          </div>
        </div>
        <div class="card-body">
          <div class="form-row form-row--align-start">
            <div class="form-group form-group--compact">
              <label>启用打字机特效</label>
              <el-switch
                v-model="form.blogHeroTypingEnabled"
                active-value="true"
                inactive-value="false"
                inline-prompt
                active-text="开"
                inactive-text="关"
              />
              <p class="field-tip">关闭后，博客导览主标题将恢复为普通静态文字。</p>
            </div>
            <div class="form-group">
              <label>主标题打字机文案</label>
              <el-input
                v-model="form.blogHeroTypingText"
                type="textarea"
                :rows="3"
                placeholder="例如：在 BoardPro 发现灵感、沉淀观点、继续创作"
              />
              <p class="field-tip">留空时，前台默认使用博客导览当前主标题文案。</p>
            </div>
          </div>

          <div class="form-row form-row--align-start">
            <div class="form-group form-group--compact">
              <label>背景模式</label>
              <el-select v-model="form.blogHeroBackgroundMode" placeholder="请选择背景模式">
                <el-option label="跟随主题渐变（默认）" value="theme" />
                <el-option label="主题叠加背景图" value="image" />
                <el-option label="主题叠加背景视频" value="video" />
                <el-option label="自定义背景 CSS" value="custom" />
              </el-select>
              <p class="field-tip">默认保留当前博客导览的主题渐变风格，只有切换模式后才会覆盖。</p>
            </div>
            <div v-if="form.blogHeroBackgroundMode === 'custom'" class="form-group">
              <label>自定义背景 CSS</label>
              <el-input
                v-model="form.blogHeroBackgroundCss"
                type="textarea"
                :rows="4"
                placeholder="例如：linear-gradient(135deg, color-mix(in srgb, var(--theme-color) 82%, white), color-mix(in srgb, var(--theme-color-gradient-end) 78%, black))"
              />
              <p class="field-tip">这里填写完整的 CSS background 值，支持渐变、图片以及 var(--theme-color) 这类主题变量。</p>
            </div>
          </div>

          <template v-if="form.blogHeroBackgroundMode === 'image'">
            <div class="form-row form-row--align-start">
              <div class="form-group">
                <label>背景图地址</label>
                <el-input v-model="form.blogHeroBackgroundImage" placeholder="可直接粘贴图片 URL，或使用下方上传" />
                <p class="field-tip">建议使用 1600 × 900 以上的横向图片，叠加主题色后层次会更稳定。</p>
              </div>
              <div class="form-group form-group--compact">
                <label>主题叠加透明度</label>
                <el-input v-model="form.blogHeroBackgroundOverlay" placeholder="0 - 0.85，默认 0.32" />
                <p class="field-tip">数值越高，主题色越明显；推荐使用 0.18 - 0.42。</p>
              </div>
            </div>

            <div class="form-group">
              <label>背景图上传</label>
              <div class="logo-upload-area">
                <div v-if="form.blogHeroBackgroundImage" class="logo-preview logo-preview--hero">
                  <img :src="form.blogHeroBackgroundImage" alt="博客导览背景图" />
                  <div class="logo-actions">
                    <button class="remove-logo-btn" @click="clearBlogHeroBackground">🗑️ 移除</button>
                  </div>
                </div>
                <el-upload
                  v-else
                  class="logo-uploader logo-uploader--wide"
                  :show-file-list="false"
                  :before-upload="beforeImageUpload"
                  :http-request="handleBlogHeroBackgroundUpload"
                  accept="image/*"
                >
                  <div class="upload-trigger upload-trigger--wide" :class="{ uploading: heroUploading }">
                    <el-icon v-if="heroUploading" class="is-loading" :size="28"><Loading /></el-icon>
                    <template v-else>
                      <el-icon :size="28"><Plus /></el-icon>
                      <span>点击上传背景图</span>
                    </template>
                  </div>
                </el-upload>
                <div class="logo-tip">支持 JPG/PNG/GIF/SVG/WebP，大小不超过 2MB</div>
              </div>
            </div>
          </template>

          <template v-if="form.blogHeroBackgroundMode === 'video'">
            <div class="form-row form-row--align-start">
              <div class="form-group">
                <label>背景视频地址</label>
                <el-input v-model="form.blogHeroBackgroundVideo" placeholder="可直接粘贴视频 URL，或使用下方上传" />
                <p class="field-tip">建议优先使用 MP4 或 WebM，时长控制在 6 - 20 秒，方便首屏更快加载。</p>
              </div>
              <div class="form-group form-group--compact">
                <label>主题叠加透明度</label>
                <el-input v-model="form.blogHeroBackgroundOverlay" placeholder="0 - 0.85，默认 0.32" />
                <p class="field-tip">视频背景建议使用 0.24 - 0.5，避免首屏文字在高亮画面中发虚。</p>
              </div>
            </div>

            <div class="form-group">
              <label>背景视频上传</label>
              <div class="logo-upload-area">
                <div v-if="form.blogHeroBackgroundVideo" class="logo-preview logo-preview--hero">
                  <video
                    :src="form.blogHeroBackgroundVideo"
                    controls
                    muted
                    playsinline
                    preload="metadata"
                  ></video>
                  <div class="logo-actions">
                    <button class="remove-logo-btn" @click="clearBlogHeroBackgroundVideo">🗑️ 移除</button>
                  </div>
                </div>
                <el-upload
                  v-else
                  class="logo-uploader logo-uploader--wide"
                  :show-file-list="false"
                  :before-upload="beforeVideoUpload"
                  :http-request="handleBlogHeroBackgroundVideoUpload"
                  accept="video/mp4,video/webm,video/ogg,video/quicktime,video/x-m4v"
                >
                  <div class="upload-trigger upload-trigger--wide" :class="{ uploading: heroVideoUploading }">
                    <el-icon v-if="heroVideoUploading" class="is-loading" :size="28"><Loading /></el-icon>
                    <template v-else>
                      <el-icon :size="28"><Plus /></el-icon>
                      <span>点击上传背景视频</span>
                    </template>
                  </div>
                </el-upload>
                <div class="logo-tip">支持 MP4/WebM/Ogg/MOV，大小不超过 80MB</div>
              </div>
            </div>
          </template>
        </div>
      </div>

      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">🌸</span>
            全局页面特效
          </div>
        </div>
        <div class="card-body">
          <div class="form-row form-row--align-start">
            <div class="form-group form-group--compact">
              <label>启用全局特效</label>
              <el-switch
                v-model="form.globalEffectEnabled"
                active-value="true"
                inactive-value="false"
                inline-prompt
                active-text="开"
                inactive-text="关"
              />
              <p class="field-tip">开启后，前台所有页面都会叠加统一的动态装饰层，默认使用樱花飘落。</p>
            </div>
            <div class="form-group">
              <label>特效类型</label>
              <el-select v-model="form.globalEffectType" placeholder="请选择全局特效类型">
                <el-option label="樱花飘落（默认）" value="sakura" />
                <el-option label="雪花飘落" value="snow" />
                <el-option label="雷雨飘落" value="rain" />
                <el-option label="落叶飘落" value="leaf" />
                <el-option label="都市雾霾" value="smog" />
                <el-option label="仲夏之夜" value="firefly" />
                <el-option label="星际穿梭" value="warp" />
                <el-option label="自定义特效" value="custom" />
                <el-option label="关闭特效" value="none" />
              </el-select>
              <p class="field-tip">默认内置樱花飘落，也可以切换成你自己的 HTML + CSS + JS 特效。</p>
            </div>
          </div>

          <template v-if="form.globalEffectType === 'sakura' && form.globalEffectEnabled === 'true'">
            <div class="form-row">
              <div class="form-group">
                <label>花瓣数量</label>
                <el-input v-model="form.globalEffectSakuraCount" placeholder="默认 120，建议 60 - 180" />
              </div>
              <div class="form-group">
                <label>透明度</label>
                <el-input v-model="form.globalEffectOpacity" placeholder="0.05 - 1，默认 0.88" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>飘落速度系数</label>
                <el-input v-model="form.globalEffectSakuraSpeed" placeholder="0.2 - 4，默认 1" />
              </div>
              <div class="form-group">
                <label>风力系数</label>
                <el-input v-model="form.globalEffectSakuraWind" placeholder="0 - 4，默认 1" />
              </div>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
              <p class="field-tip">该层不拦截点击事件，主要用于控制特效相对于页面内容的覆盖层级。</p>
            </div>
          </template>

          <template v-if="form.globalEffectType === 'snow' && form.globalEffectEnabled === 'true'">
            <div class="form-row">
              <div class="form-group">
                <label>雪花数量</label>
                <el-input v-model="form.globalEffectSnowCount" placeholder="默认 250，建议 120 - 320" />
              </div>
              <div class="form-group">
                <label>透明度</label>
                <el-input v-model="form.globalEffectOpacity" placeholder="0.05 - 1，默认 0.88" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>飘落速度系数</label>
                <el-input v-model="form.globalEffectSnowSpeed" placeholder="0.2 - 4，默认 1" />
              </div>
              <div class="form-group">
                <label>风力系数</label>
                <el-input v-model="form.globalEffectSnowWind" placeholder="0 - 4，默认 1" />
              </div>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
              <p class="field-tip">雪花会采用柔和发光的夜空风格，适合深色或冬日主题页面。</p>
            </div>
          </template>

          <template v-if="form.globalEffectType === 'rain' && form.globalEffectEnabled === 'true'">
            <div class="form-row">
              <div class="form-group">
                <label>雨滴数量</label>
                <el-input v-model="form.globalEffectRainCount" placeholder="默认 600，建议 300 - 800" />
              </div>
              <div class="form-group">
                <label>透明度</label>
                <el-input v-model="form.globalEffectOpacity" placeholder="0.05 - 1，默认 0.88" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>下落速度系数</label>
                <el-input v-model="form.globalEffectRainSpeed" placeholder="0.2 - 4，默认 1" />
              </div>
              <div class="form-group">
                <label>风力系数</label>
                <el-input v-model="form.globalEffectRainWind" placeholder="0 - 4，默认 1" />
              </div>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
              <p class="field-tip">雷雨特效包含随机闪电和倾斜雨丝，更适合暗色、电影感页面氛围。</p>
            </div>
          </template>

          <template v-if="form.globalEffectType === 'leaf' && form.globalEffectEnabled === 'true'">
            <div class="form-row">
              <div class="form-group">
                <label>落叶数量</label>
                <el-input v-model="form.globalEffectLeafCount" placeholder="默认 80，建议 40 - 120" />
              </div>
              <div class="form-group">
                <label>透明度</label>
                <el-input v-model="form.globalEffectOpacity" placeholder="0.05 - 1，默认 0.88" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>飘落速度系数</label>
                <el-input v-model="form.globalEffectLeafSpeed" placeholder="0.2 - 4，默认 1" />
              </div>
              <div class="form-group">
                <label>风力系数</label>
                <el-input v-model="form.globalEffectLeafWind" placeholder="0 - 4，默认 1" />
              </div>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
              <p class="field-tip">落叶会带有翻转、摇摆和秋季综合色，更适合暖色、秋日氛围页面。</p>
            </div>
          </template>

          <template v-if="form.globalEffectType === 'smog' && form.globalEffectEnabled === 'true'">
            <div class="form-row">
              <div class="form-group">
                <label>雾团密度</label>
                <el-input v-model="form.globalEffectSmogCount" placeholder="默认 40，建议 20 - 60" />
              </div>
              <div class="form-group">
                <label>透明度</label>
                <el-input v-model="form.globalEffectOpacity" placeholder="0.05 - 1，默认 0.88" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>流动速度系数</label>
                <el-input v-model="form.globalEffectSmogSpeed" placeholder="0.2 - 4，默认 1" />
              </div>
              <div class="form-group">
                <label>风力系数</label>
                <el-input v-model="form.globalEffectSmogWind" placeholder="0 - 4，默认 1" />
              </div>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
              <p class="field-tip">都市雾霾会叠加大面积灰黄色雾团和细颗粒漂浮，整体氛围更压抑、朦胧。</p>
            </div>
          </template>

          <template v-if="form.globalEffectType === 'firefly' && form.globalEffectEnabled === 'true'">
            <div class="form-row">
              <div class="form-group">
                <label>萤火虫数量</label>
                <el-input v-model="form.globalEffectFireflyCount" placeholder="默认 180，建议 80 - 240" />
              </div>
              <div class="form-group">
                <label>透明度</label>
                <el-input v-model="form.globalEffectOpacity" placeholder="0.05 - 1，默认 0.88" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>游动速度系数</label>
                <el-input v-model="form.globalEffectFireflySpeed" placeholder="0.2 - 4，默认 1" />
              </div>
              <div class="form-group">
                <label>惊扰强度</label>
                <el-input v-model="form.globalEffectFireflyWind" placeholder="0 - 4，默认 1" />
              </div>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
              <p class="field-tip">仲夏之夜会在页面上浮现流萤光点，并在鼠标靠近时产生受惊散开的互动效果。</p>
            </div>
          </template>

          <template v-if="form.globalEffectType === 'warp' && form.globalEffectEnabled === 'true'">
            <div class="form-row">
              <div class="form-group">
                <label>星星数量</label>
                <el-input v-model="form.globalEffectWarpCount" placeholder="默认 800，建议 400 - 1200" />
              </div>
              <div class="form-group">
                <label>透明度</label>
                <el-input v-model="form.globalEffectOpacity" placeholder="0.05 - 1，默认 0.88" />
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label>巡航速度系数</label>
                <el-input v-model="form.globalEffectWarpSpeed" placeholder="0.2 - 4，默认 1" />
              </div>
              <div class="form-group">
                <label>转向灵敏度</label>
                <el-input v-model="form.globalEffectWarpWind" placeholder="0 - 4，默认 1" />
              </div>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
              <p class="field-tip">星际穿梭支持按住鼠标或长按屏幕进入曲率加速，并根据鼠标位置微调飞行视角。</p>
            </div>
          </template>

          <template v-if="form.globalEffectType === 'custom' && form.globalEffectEnabled === 'true'">
            <div class="form-group">
              <label>自定义 HTML</label>
              <el-input
                v-model="form.globalEffectCustomHtml"
                type="textarea"
                :rows="6"
                placeholder="例如：&lt;canvas id='my-effect'&gt;&lt;/canvas&gt;"
              />
            </div>
            <div class="form-group">
              <label>自定义 CSS</label>
              <el-input
                v-model="form.globalEffectCustomCss"
                type="textarea"
                :rows="8"
                placeholder="写页面特效所需样式，容器默认已铺满全屏。"
              />
            </div>
            <div class="form-group">
              <label>自定义 JS</label>
              <el-input
                v-model="form.globalEffectCustomJs"
                type="textarea"
                :rows="10"
                placeholder="可直接使用 host、root、window、document；如果需要清理，请 return 一个销毁函数。"
              />
              <p class="field-tip">这段代码会在前台全局执行，仅建议管理员维护。示例：const canvas = host.querySelector('canvas'); return () =&gt; canvas?.remove();</p>
            </div>
            <div class="form-group form-group--compact">
              <label>图层层级</label>
              <el-input v-model="form.globalEffectZIndex" placeholder="默认 9，值越大越靠上" />
            </div>
          </template>
        </div>
      </div>

      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">📈</span>
            SEO 设置
          </div>
        </div>
        <div class="card-body">
          <div class="form-group">
            <label>SEO 关键词</label>
            <el-input v-model="form.siteKeywords" placeholder="多个关键词请用英文逗号分隔" />
          </div>
        </div>
      </div>

      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">🧾</span>
            其他设置
          </div>
        </div>
        <div class="card-body">
          <div class="form-row">
            <div class="form-group">
              <label>ICP 备案号</label>
              <el-input v-model="form.icp" placeholder="如 京ICP备XXXXXXX号" />
            </div>
            <div class="form-group">
              <label>版权信息</label>
              <el-input v-model="form.copyright" placeholder="如 © 2026 BoardPro" />
            </div>
          </div>
          <div class="form-group">
            <label>站点公告</label>
            <el-input
              v-model="form.announcement"
              type="textarea"
              :rows="3"
              placeholder="首页公告内容，留空则不显示"
            />
          </div>
        </div>
      </div>

      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">🤝</span>
            友链设置
          </div>
        </div>
        <div class="card-body">
          <div class="friend-links-toolbar">
            <div>
              <div class="friend-links-toolbar__title">可视化配置</div>
              <p class="friend-links-toolbar__desc">
                逐条填写站点信息即可，保存时会自动转换成前台需要的 JSON。
              </p>
            </div>
            <div class="friend-links-toolbar__actions">
              <button type="button" class="secondary-btn" @click="handleAddFriendLink">新增友链</button>
              <button
                v-if="friendLinkItems.length === 0"
                type="button"
                class="secondary-btn"
                @click="handleUseFriendLinksExample"
              >
                插入示例
              </button>
              <button type="button" class="secondary-btn" @click="showFriendLinksJson = !showFriendLinksJson">
                {{ showFriendLinksJson ? '收起 JSON' : '查看 JSON' }}
              </button>
            </div>
          </div>

          <div v-if="friendLinksLoadError" class="friend-links-alert">
            <div>
              <strong>当前友链配置无法自动解析</strong>
              <p>检测到历史 JSON 格式有问题，先在下方原始 JSON 区修正，再点“重新解析 JSON”。</p>
            </div>
            <button type="button" class="secondary-btn" @click="handleReparseFriendLinks">重新解析 JSON</button>
          </div>

          <div v-if="friendLinkItems.length > 0" class="friend-links-editor-list">
            <div
              v-for="(item, index) in friendLinkItems"
              :key="item.id"
              :class="['friend-link-editor', { 'friend-link-editor--collapsed': !item.expanded }]"
            >
              <div class="friend-link-editor__header" @click="toggleFriendLinkExpanded(item.id)">
                <div class="friend-link-editor__title">
                  <span class="friend-link-editor__index">{{ index + 1 }}</span>
                  <div>
                    <strong>{{ item.name || '未命名站点' }}</strong>
                    <p>{{ item.url || '请填写访问地址' }}</p>
                  </div>
                </div>
                <div class="friend-link-editor__actions">
                  <button
                    type="button"
                    class="secondary-btn secondary-btn--small"
                    @click.stop="toggleFriendLinkExpanded(item.id)"
                  >
                    {{ item.expanded ? '收起' : '展开' }}
                  </button>
                  <button type="button" class="secondary-btn secondary-btn--small" @click.stop="handleMoveFriendLink(index, -1)" :disabled="index === 0">
                    上移
                  </button>
                  <button
                    type="button"
                    class="secondary-btn secondary-btn--small"
                    @click.stop="handleMoveFriendLink(index, 1)"
                    :disabled="index === friendLinkItems.length - 1"
                  >
                    下移
                  </button>
                  <button type="button" class="secondary-btn secondary-btn--small" @click.stop="handleDuplicateFriendLink(item)">
                    复制
                  </button>
                  <button type="button" class="danger-btn danger-btn--small" @click.stop="handleRemoveFriendLink(index)">
                    删除
                  </button>
                </div>
              </div>

              <div v-if="item.expanded" class="friend-link-editor__body">
                <div class="form-row">
                  <div class="form-group">
                    <label>站点名称</label>
                    <el-input v-model="item.name" placeholder="例如：小羽博客" />
                  </div>
                  <div class="form-group">
                    <label>访问地址</label>
                    <el-input v-model="item.url" placeholder="例如：https://example.com" />
                  </div>
                </div>

                <div class="form-row form-row--align-start">
                  <div class="form-group">
                    <label>Logo</label>
                    <div class="friend-link-logo-panel">
                      <div v-if="item.avatar" class="friend-link-logo-preview">
                        <img :src="item.avatar" alt="友链 Logo" />
                      </div>
                      <div v-else class="friend-link-logo-preview friend-link-logo-preview--empty">
                        暂无 Logo
                      </div>
                      <div class="friend-link-logo-actions">
                        <el-upload
                          class="friend-link-logo-upload"
                          :show-file-list="false"
                          :before-upload="beforeImageUpload"
                          :http-request="(options: UploadRequestOptions) => handleFriendLinkAvatarUpload(options, item.id)"
                          accept="image/*"
                        >
                          <button type="button" class="secondary-btn secondary-btn--small">
                            {{ friendLinkAvatarUploadingId === item.id ? '上传中...' : '上传 Logo' }}
                          </button>
                        </el-upload>
                        <button
                          v-if="item.avatar"
                          type="button"
                          class="secondary-btn secondary-btn--small"
                          @click="clearFriendLinkAvatar(item.id)"
                        >
                          移除
                        </button>
                      </div>
                    </div>
                    <el-input v-model="item.avatar" placeholder="可直接粘贴 Logo 图片地址" />
                  </div>
                  <div class="form-group">
                    <label>站点简介</label>
                    <el-input
                      v-model="item.description"
                      type="textarea"
                      :rows="4"
                      placeholder="一句话介绍站点定位、内容风格或更新方向"
                    />
                  </div>
                </div>

                <div class="form-row">
                  <div class="form-group">
                    <label>分类</label>
                    <el-input v-model="item.category" placeholder="例如：技术博客、设计灵感、生活随笔" />
                  </div>
                  <div class="form-group">
                    <label>标签</label>
                    <el-input v-model="item.tagsText" placeholder="多个标签用逗号分隔，例如：前端, Vue, 随笔" />
                  </div>
                </div>

                <div class="form-row form-row--align-start">
                  <div class="form-group">
                    <label>徽标文案</label>
                    <el-input v-model="item.badge" placeholder="例如：精选推荐、长期互访" />
                  </div>
                  <div class="form-group form-group--compact">
                    <label>优先展示</label>
                    <el-switch v-model="item.featured" inline-prompt active-text="是" inactive-text="否" />
                    <p class="field-tip">开启后，前台会把这个站点排在前面。</p>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div v-else class="friend-links-empty-state">
            <div class="friend-links-empty-state__icon">🤝</div>
            <h4>还没有配置友链</h4>
            <p>点击“新增友链”开始填写，或者先插入一个示例模板再改成你自己的数据。</p>
          </div>

          <div v-if="showFriendLinksJson || friendLinksLoadError" class="form-group friend-links-json-panel">
            <div class="friend-links-json-panel__header">
              <label>{{ friendLinksLoadError ? '原始 JSON 修复区' : 'JSON 预览' }}</label>
              <div class="friend-links-json-panel__actions">
                <button type="button" class="secondary-btn secondary-btn--small" @click="handleCopyFriendLinksJson">
                  复制 JSON
                </button>
                <button
                  v-if="friendLinksLoadError"
                  type="button"
                  class="secondary-btn secondary-btn--small"
                  @click="handleReparseFriendLinks"
                >
                  重新解析
                </button>
              </div>
            </div>

            <el-input
              v-if="friendLinksLoadError"
              v-model="form.friendLinks"
              type="textarea"
              :rows="12"
              :placeholder="friendLinksPlaceholder"
            />
            <el-input
              v-else
              :model-value="friendLinksPreview"
              type="textarea"
              :rows="12"
              readonly
            />

            <p class="field-tip">
              前台友链页会读取 `friendLinks` 字段。平时直接用上面的可视化表单即可，只有排查问题时才需要看这块。
            </p>
          </div>

          <div class="friend-link-application-section">
            <div class="friend-link-application-header">
              <div class="friend-link-application-title">
                <span class="title-icon">📝</span>
                友链申请
              </div>
              <div class="friend-link-application-toolbar">
                <el-input
                  v-model="friendLinkApplicationKeyword"
                  clearable
                  placeholder="搜索站点名称、地址、联系人或邮箱"
                  @keyup.enter="handleFriendLinkApplicationSearch"
                  style="width: 200px;"
                />
                <el-select v-model="friendLinkApplicationStatus" placeholder="全部状态" style="width: 120px;">
                  <el-option label="全部状态" :value="''" />
                  <el-option label="待处理" :value="0" />
                  <el-option label="已通过" :value="1" />
                  <el-option label="已拒绝" :value="2" />
                </el-select>
                <button type="button" class="secondary-btn" @click="handleFriendLinkApplicationSearch">搜索</button>
                <button type="button" class="secondary-btn" @click="loadFriendLinkApplications">刷新</button>
              </div>
            </div>

            <div class="friend-link-application-table" v-loading="friendLinkApplicationLoading">
              <el-table
                :data="friendLinkApplicationItems"
                style="width: 100%"
                :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }"
              >
                <el-table-column label="站点信息" min-width="300">
                  <template #default="{ row }">
                    <div class="friend-link-application-site">
                      <div v-if="row.siteLogo" class="friend-link-application-site__logo">
                        <img :src="row.siteLogo" alt="站点 Logo" />
                      </div>
                      <div class="friend-link-application-site__body">
                        <strong>{{ row.siteName }}</strong>
                        <a :href="row.siteUrl" target="_blank" rel="noreferrer">{{ row.siteUrl }}</a>
                        <div v-if="row.tags" class="friend-link-application-site__tags">{{ row.tags }}</div>
                      </div>
                    </div>
                  </template>
                </el-table-column>

                <el-table-column label="联系信息" min-width="220">
                  <template #default="{ row }">
                    <div class="friend-link-application-contact">
                      <strong>{{ row.contactName || row.submitterName || '未填写称呼' }}</strong>
                      <p>{{ row.contactEmail }}</p>
                      <span v-if="row.rssUrl">RSS：{{ row.rssUrl }}</span>
                    </div>
                  </template>
                </el-table-column>

                <el-table-column label="站点简介" min-width="280">
                  <template #default="{ row }">
                    <div class="friend-link-application-content">
                      <p>{{ row.siteDescription }}</p>
                      <span v-if="row.remark">补充：{{ row.remark }}</span>
                    </div>
                  </template>
                </el-table-column>

                <el-table-column label="状态" width="150" align="center">
                  <template #default="{ row }">
                    <div class="friend-link-application-status">
                      <el-tag :type="resolveFriendLinkApplicationStatusType(row.status)">
                        {{ resolveFriendLinkApplicationStatusLabel(row.status) }}
                      </el-tag>
                      <el-tag v-if="row.imported" type="success" size="small" style="margin-top: 4px;">
                        已导入友链
                      </el-tag>
                      <p v-if="row.reviewerName || row.reviewedTime">
                        {{ row.reviewerName || '管理员' }} · {{ formatDateTime(row.reviewedTime) }}
                      </p>
                    </div>
                  </template>
                </el-table-column>

                <el-table-column label="申请时间" width="150" align="center">
                  <template #default="{ row }">
                    {{ formatDateTime(row.createTime) }}
                  </template>
                </el-table-column>

                <el-table-column label="操作" width="270" fixed="right">
                  <template #default="{ row }">
                    <div class="friend-link-application-actions">
                      <button
                        type="button"
                        class="secondary-btn secondary-btn--small"
                        :disabled="friendLinkApplicationProcessingId === row.id || row.imported"
                        @click="handleImportFriendLinkApplication(row)"
                      >
                        {{ row.imported ? '已导入' : '导入友链' }}
                      </button>
                      <button
                        type="button"
                        class="secondary-btn secondary-btn--small"
                        :disabled="friendLinkApplicationProcessingId === row.id || row.status === 1 || row.status === 2"
                        @click="handleUpdateFriendLinkApplicationStatus(row, 1)"
                      >
                        通过
                      </button>
                      <button
                        type="button"
                        class="secondary-btn secondary-btn--small"
                        :disabled="friendLinkApplicationProcessingId === row.id || row.status === 1 || row.status === 2"
                        @click="handleUpdateFriendLinkApplicationStatus(row, 2)"
                      >
                        拒绝
                      </button>
                      <button
                        type="button"
                        class="danger-btn danger-btn--small"
                        :disabled="friendLinkApplicationProcessingId === row.id"
                        @click="handleDeleteFriendLinkApplication(row)"
                      >
                        删除
                      </button>
                    </div>
                  </template>
                </el-table-column>
              </el-table>

              <div v-if="friendLinkApplicationItems.length === 0" class="friend-link-application-empty">
                <div class="friend-link-application-empty__icon">📭</div>
                <h4>还没有收到友链申请</h4>
                <p>前台用户提交后，这里会自动出现申请记录，也可以直接导入到公开友链配置中。</p>
              </div>

              <div class="pagination-wrap">
                <el-pagination
                  v-model:current-page="friendLinkApplicationPage"
                  :page-size="friendLinkApplicationPageSize"
                  :total="friendLinkApplicationTotal"
                  layout="total, prev, pager, next"
                  @current-change="handleFriendLinkApplicationPageChange"
                />
              </div>
            </div>
          </div>
        </div>
      </div>


    </div>

  </div>
</template>

<style scoped>
.settings-page {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  padding-bottom: 20px;
}

.page-body {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.header-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: var(--brand-50);
  border: 1px solid var(--brand-200);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0;
  position: relative;
}

.header-icon::before {
  content: '';
  width: 16px;
  height: 16px;
  border-radius: 6px;
  border: 2px solid var(--brand-600);
}

.page-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin-top: 2px;
  font-size: 13px;
  color: var(--text-muted);
}

.save-btn {
  padding: 10px 24px;
  border: 1px solid transparent;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s, filter 0.2s;
  white-space: nowrap;
  box-shadow: var(--shadow-soft);
}

.save-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-soft);
  filter: brightness(1.03);
}

.save-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  transform: none;
}

.form-card {
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 24px;
  overflow: hidden;
}

.card-header {
  padding: 24px 28px;
  border-bottom: 1px solid var(--border-color);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

.title-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 0;
  background: #eef2f6 !important;
  position: relative;
}

.title-icon::before {
  content: '';
  width: 12px;
  height: 2px;
  border-radius: 999px;
  background: var(--text-muted);
}

.card-body {
  padding: 24px 28px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-row--align-start {
  align-items: flex-start;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 16px;
}

.form-group--compact {
  max-width: 220px;
}

.form-group label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-muted);
}

.field-tip {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-muted);
}

.logo-upload-area {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.logo-preview {
  display: flex;
  align-items: center;
  gap: 16px;
}

.logo-preview img {
  width: 120px;
  height: 120px;
  border: 1px solid var(--border-color);
  border-radius: 16px;
  background: var(--surface-2);
  object-fit: contain;
  padding: 8px;
}

.logo-preview--hero {
  align-items: flex-start;
}

.logo-preview--hero img {
  width: min(360px, 100%);
  height: 148px;
  padding: 0;
  object-fit: cover;
}

.logo-preview--hero video {
  width: min(360px, 100%);
  height: 148px;
  border: 1px solid var(--border-color);
  border-radius: 16px;
  background: #000;
  object-fit: cover;
}
.logo-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.remove-logo-btn {
  padding: 6px 14px;
  border: 1px solid rgba(220, 38, 38, 0.18);
  border-radius: 10px;
  background: rgba(220, 38, 38, 0.08);
  color: var(--danger-500);
  font-size: 13px;
  cursor: pointer;
  transition: background-color 0.2s, border-color 0.2s, color 0.2s;
}

.remove-logo-btn:hover {
  background: rgba(220, 38, 38, 0.12);
}

.logo-uploader {
  width: 120px;
}

.logo-uploader--wide {
  width: min(360px, 100%);
}
.upload-trigger {
  width: 120px;
  height: 120px;
  border: 2px dashed var(--border-color);
  border-radius: 16px;
  background: var(--surface-2);
  color: var(--text-muted);
  font-size: 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  cursor: pointer;
  transition: background-color 0.3s, border-color 0.3s, color 0.3s;
}

.upload-trigger--wide {
  width: min(360px, 100%);
  height: 148px;
}
.upload-trigger:hover {
  border-color: var(--brand-200);
  color: var(--brand-600);
  background: var(--hover-bg);
}

.upload-trigger.uploading {
  border-color: var(--brand-200);
  color: var(--brand-600);
  cursor: wait;
}

.logo-tip {
  font-size: 12px;
  color: var(--text-muted);
}

.secondary-btn,
.danger-btn {
  padding: 8px 14px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 0.2s, border-color 0.2s, color 0.2s, transform 0.2s;
}

.secondary-btn {
  border: 1px solid var(--border-color);
  background: var(--surface-2);
  color: var(--text-primary);
}

.secondary-btn:hover:not(:disabled),
.danger-btn:hover:not(:disabled) {
  transform: translateY(-1px);
}

.secondary-btn:hover:not(:disabled) {
  border-color: var(--brand-200);
  color: var(--brand-600);
  background: var(--hover-bg);
}

.danger-btn {
  border: 1px solid rgba(220, 38, 38, 0.18);
  background: rgba(220, 38, 38, 0.08);
  color: var(--danger-500);
}

.danger-btn:hover:not(:disabled) {
  background: rgba(220, 38, 38, 0.12);
}

.secondary-btn:disabled,
.danger-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
  transform: none;
}

.secondary-btn--small,
.danger-btn--small {
  padding: 6px 10px;
  font-size: 12px;
}

.friend-links-toolbar,
.friend-links-alert,
.friend-link-editor,
.friend-links-empty-state,
.friend-links-json-panel {
  border: 1px solid var(--border-color);
  border-radius: 18px;
  background: var(--surface-2);
}

.friend-links-toolbar,
.friend-links-alert {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 18px;
}

.friend-links-toolbar__title {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.friend-links-toolbar__desc {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-muted);
}

.friend-links-toolbar__actions,
.friend-link-editor__actions,
.friend-links-json-panel__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.friend-links-alert {
  margin-top: 16px;
  border-color: rgba(245, 158, 11, 0.24);
  background: rgba(245, 158, 11, 0.08);
}

.friend-links-alert strong {
  display: block;
  color: var(--text-primary);
  font-size: 14px;
}

.friend-links-alert p {
  margin: 6px 0 0;
  color: var(--text-muted);
  font-size: 12px;
  line-height: 1.6;
}

.friend-links-editor-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-top: 16px;
}

.friend-link-editor {
  padding: 18px;
}

.friend-link-editor__header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  cursor: pointer;
}

.friend-link-editor__title {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.friend-link-editor__index {
  width: 28px;
  height: 28px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--brand-50);
  color: var(--brand-600);
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

.friend-link-editor__title strong {
  display: block;
  color: var(--text-primary);
  font-size: 15px;
  font-weight: 700;
}

.friend-link-editor__title p {
  margin: 4px 0 0;
  color: var(--text-muted);
  font-size: 12px;
}

.friend-link-editor__body {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--border-color);
}

.friend-link-editor--collapsed {
  padding-top: 16px;
  padding-bottom: 16px;
}

.friend-link-logo-panel {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 8px;
}

.friend-link-logo-preview {
  width: 68px;
  height: 68px;
  border-radius: 16px;
  border: 1px solid var(--border-color);
  background: var(--surface-1);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  color: var(--text-muted);
  font-size: 12px;
  text-align: center;
}

.friend-link-logo-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.friend-link-logo-preview--empty {
  padding: 8px;
}

.friend-link-logo-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.friend-link-logo-upload :deep(.el-upload) {
  display: inline-flex;
}

.friend-links-empty-state {
  margin-top: 16px;
  padding: 28px 20px;
  text-align: center;
}

.friend-links-empty-state__icon {
  font-size: 28px;
  line-height: 1;
}

.friend-links-empty-state h4 {
  margin: 10px 0 0;
  color: var(--text-primary);
  font-size: 16px;
  font-weight: 700;
}

.friend-links-empty-state p {
  margin: 8px auto 0;
  max-width: 480px;
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.7;
}

.friend-links-json-panel {
  margin-top: 16px;
  padding: 16px 18px;
}

.friend-links-json-panel__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.friend-links-json-panel__header label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-muted);
}

.friend-link-application-section {
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid var(--border-color);
}

.friend-link-application-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  flex-wrap: wrap;
  gap: 12px;
}

.friend-link-application-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.friend-link-application-toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.friend-link-application-table {
  margin-top: 0;
}

.friend-link-application-site {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.friend-link-application-site__logo {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  border: 1px solid var(--border-color);
  overflow: hidden;
  background: var(--surface-1);
  flex-shrink: 0;
}

.friend-link-application-site__logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.friend-link-application-site__body {
  min-width: 0;
}

.friend-link-application-site__body strong,
.friend-link-application-contact strong {
  display: block;
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 700;
}

.friend-link-application-site__body a {
  display: inline-block;
  margin-top: 6px;
  color: var(--brand-600);
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
}

.friend-link-application-site__tags {
  margin-top: 8px;
  color: var(--text-muted);
  font-size: 12px;
  line-height: 1.6;
}

.friend-link-application-contact p,
.friend-link-application-contact span,
.friend-link-application-content p,
.friend-link-application-content span,
.friend-link-application-status p {
  margin: 6px 0 0;
  color: var(--text-muted);
  font-size: 12px;
  line-height: 1.6;
}

.friend-link-application-content p {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.friend-link-application-content span {
  display: block;
}

.friend-link-application-status {
  display: grid;
  gap: 8px;
  justify-items: center;
}

.friend-link-application-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.friend-link-application-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 28px 20px;
  text-align: center;
  color: var(--text-muted);
}

.friend-link-application-empty__icon {
  font-size: 28px;
  line-height: 1;
}

.friend-link-application-empty h4 {
  margin: 0;
  color: var(--text-primary);
  font-size: 16px;
  font-weight: 700;
}

.friend-link-application-empty p {
  margin: 0;
  max-width: 520px;
  font-size: 13px;
  line-height: 1.7;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .save-btn {
    width: 100%;
  }

  .form-row {
    grid-template-columns: 1fr;
  }

  .form-group--compact {
    max-width: none;
  }

  .friend-links-toolbar,
  .friend-links-alert,
  .friend-link-editor__header,
  .friend-links-json-panel__header {
    flex-direction: column;
    align-items: flex-start;
  }

  .friend-link-logo-panel {
    flex-direction: column;
    align-items: flex-start;
  }

  .friend-link-application-header {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .friend-link-application-toolbar {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }

  .friend-link-application-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .pagination-wrap {
    justify-content: flex-start;
  }

}
</style>
