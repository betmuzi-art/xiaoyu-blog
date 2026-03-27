<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import {
  BadgeCheck,
  ExternalLink,
  Globe,
  Link2,
  Send,
  Sparkles,
} from 'lucide-vue-next'
import { submitFriendLinkApplication } from '@/api/system/friend-link'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { useToast } from '@/composables/useToast'

interface FriendLinkItem {
  name: string
  url: string
  description: string
  avatar: string
  category: string
  tags: string[]
  badge: string
  host: string
  featured: boolean
}

const siteConfigStore = useSiteConfigStore()
const toast = useToast()

const applicationForm = ref({
  siteName: '',
  siteUrl: '',
  siteLogo: '',
  siteDescription: '',
  contactEmail: '',
  tags: ''
})
const submittingApplication = ref(false)
const applicationDialogVisible = ref(false)
const pageReady = ref(false)
let pageReadyTimer: ReturnType<typeof setTimeout> | null = null

const friendLinks = computed<FriendLinkItem[]>(() => {
  const raw = siteConfigStore.friendLinks.trim()
  if (!raw) {
    return []
  }

  try {
    const parsed = JSON.parse(raw)
    if (!Array.isArray(parsed)) {
      return []
    }

    return parsed
      .map((item, index) => normalizeFriendLink(item, index))
      .filter((item): item is FriendLinkItem => item !== null)
      .sort((left, right) => Number(right.featured) - Number(left.featured) || left.name.localeCompare(right.name, 'zh-CN'))
  } catch (error) {
    console.warn('[FriendLinks] 解析站点配置 friendLinks 失败', error)
    return []
  }
})

const linkCategories = computed(() => {
  return [...new Set(friendLinks.value.map((item) => item.category))].filter(Boolean)
})

const skeletonCards = computed(() => {
  if (friendLinks.value.length > 0) {
    return Math.min(Math.max(friendLinks.value.length, 3), 6)
  }

  return 3
})

function normalizeFriendLink(source: unknown, index: number): FriendLinkItem | null {
  if (!source || typeof source !== 'object') {
    return null
  }

  const item = source as Record<string, unknown>
  const name = typeof item.name === 'string' ? item.name.trim() : ''
  const normalizedUrl = normalizeUrl(typeof item.url === 'string' ? item.url : '')

  if (!name || !normalizedUrl) {
    return null
  }

  const description = typeof item.description === 'string' && item.description.trim()
    ? item.description.trim()
    : '这个站点还没有填写简介。'
  const avatar = typeof item.avatar === 'string' ? item.avatar.trim() : ''
  const category = typeof item.category === 'string' && item.category.trim()
    ? item.category.trim()
    : '推荐站点'
  const badge = typeof item.badge === 'string' && item.badge.trim()
    ? item.badge.trim()
    : index < 3 ? '精选推荐' : '友情链接'
  const featured = item.featured === true

  let host = normalizedUrl
  try {
    host = new URL(normalizedUrl).hostname.replace(/^www\./i, '')
  } catch {
    host = normalizedUrl
  }

  const tags = normalizeTags(item.tags)

  return {
    name,
    url: normalizedUrl,
    description,
    avatar,
    category,
    tags,
    badge,
    host,
    featured
  }
}

function normalizeUrl(value: string): string {
  const trimmed = value.trim()
  if (!trimmed) {
    return ''
  }

  return /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`
}

function normalizeTags(value: unknown): string[] {
  if (Array.isArray(value)) {
    return value
      .filter((item): item is string => typeof item === 'string')
      .map((item) => item.trim())
      .filter(Boolean)
      .slice(0, 4)
  }

  if (typeof value === 'string') {
    return value
      .split(/[,\s，]+/)
      .map((item) => item.trim())
      .filter(Boolean)
      .slice(0, 4)
  }

  return []
}

function normalizeTagsInput(value: string): string {
  return value
    .split(/[,\s，]+/)
    .map((item) => item.trim())
    .filter(Boolean)
    .slice(0, 8)
    .join(', ')
}

function normalizeOptionalUrl(value: string): string {
  const trimmed = value.trim()
  return trimmed ? normalizeUrl(trimmed) : ''
}

function getInitials(name: string): string {
  return name
    .trim()
    .slice(0, 2)
    .toUpperCase()
}

function resetApplicationForm() {
  applicationForm.value = {
    siteName: '',
    siteUrl: '',
    siteLogo: '',
    siteDescription: '',
    contactEmail: '',
    tags: ''
  }
}

function openApplicationDialog() {
  applicationDialogVisible.value = true
}

onMounted(() => {
  pageReadyTimer = window.setTimeout(() => {
    pageReady.value = true
  }, 220)
})

onBeforeUnmount(() => {
  if (pageReadyTimer !== null) {
    clearTimeout(pageReadyTimer)
  }
})

async function handleSubmitApplication() {
  const payload = {
    siteName: applicationForm.value.siteName.trim(),
    siteUrl: applicationForm.value.siteUrl.trim(),
    siteLogo: applicationForm.value.siteLogo.trim(),
    siteDescription: applicationForm.value.siteDescription.trim(),
    contactEmail: applicationForm.value.contactEmail.trim(),
    tags: normalizeTagsInput(applicationForm.value.tags)
  }

  if (!payload.siteName || !payload.siteUrl || !payload.siteDescription || !payload.contactEmail) {
    toast.info('请先填写站点名称、站点地址、联系方式和站点简介')
    return
  }

  submittingApplication.value = true
  try {
    await submitFriendLinkApplication({
      siteName: payload.siteName,
      siteUrl: normalizeUrl(payload.siteUrl),
      siteLogo: normalizeOptionalUrl(payload.siteLogo),
      siteDescription: payload.siteDescription,
      contactEmail: payload.contactEmail,
      tags: payload.tags
    })
    resetApplicationForm()
    applicationDialogVisible.value = false
    toast.success('友链申请已提交，审核通过后会展示在公开友链中')
  } catch {
    // 请求拦截器已统一提示
  } finally {
    submittingApplication.value = false
  }
}
</script>

<template>
  <div class="friend-links-page min-h-screen">
    <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 md:py-10">
      <section class="friend-links-hero" :class="{ 'is-ready': pageReady }">
        <div class="friend-links-hero__grid">
          <div class="friend-links-hero__content">
            <div class="friend-links-hero__eyebrow">
              <Sparkles class="w-4 h-4" />
              友情链接
            </div>

            <p class="friend-links-hero__description">
              这里收录与 <strong>{{ siteConfigStore.siteName }}</strong> 一样认真写作、稳定更新的站点。
              如果你也希望互相推荐，直接提交友链申请就可以。
            </p>

            <div class="friend-links-hero__actions">
              <button type="button" class="friend-links-btn friend-links-btn--primary" @click="openApplicationDialog">
                <Send class="w-4 h-4" />
                填写申请表
              </button>
              <a href="#friend-links-list" class="friend-links-btn friend-links-btn--ghost">查看公开友链</a>
            </div>

          </div>
        </div>
      </section>

      <section id="friend-links-list" class="friend-links-section" :class="{ 'is-ready': pageReady }">
        <div class="friend-links-section__head">
          <div>
            <div class="friend-links-section__kicker">站点列表</div>
            <h2 class="friend-links-section__title">公开友链</h2>
          </div>

          <div class="friend-links-section__aside">
            <button type="button" class="friend-links-btn friend-links-btn--primary friend-links-list__apply-btn" @click="openApplicationDialog">
              <Send class="w-4 h-4" />
              申请友链
            </button>

            <div v-if="linkCategories.length > 0" class="friend-links-category-list">
              <span v-for="category in linkCategories" :key="category" class="friend-links-category-chip">
                {{ category }}
              </span>
            </div>
          </div>
        </div>

        <div v-if="!pageReady" class="friend-links-grid friend-links-grid--skeleton" aria-hidden="true">
          <article v-for="index in skeletonCards" :key="`skeleton-${index}`" class="friend-link-card friend-link-card--skeleton">
            <div class="friend-link-card__top">
              <div class="friend-link-card__avatar friend-link-card__avatar--skeleton"></div>

              <div class="friend-link-card__meta friend-link-card__meta--skeleton">
                <div class="friend-link-skeleton friend-link-skeleton--title"></div>
                <div class="friend-link-skeleton friend-link-skeleton--host"></div>
              </div>
            </div>

            <div class="friend-link-card__description friend-link-card__description--skeleton">
              <div class="friend-link-skeleton friend-link-skeleton--line"></div>
              <div class="friend-link-skeleton friend-link-skeleton--line friend-link-skeleton--line-wide"></div>
              <div class="friend-link-skeleton friend-link-skeleton--line friend-link-skeleton--line-short"></div>
            </div>

            <div class="friend-link-card__footer">
              <div class="friend-link-card__tags">
                <span class="friend-link-skeleton friend-link-skeleton--chip"></span>
                <span class="friend-link-skeleton friend-link-skeleton--chip friend-link-skeleton--chip-short"></span>
              </div>

              <span class="friend-link-skeleton friend-link-skeleton--button"></span>
            </div>
          </article>
        </div>

        <div v-else-if="friendLinks.length > 0" class="friend-links-grid">
          <article v-for="item in friendLinks" :key="`${item.name}-${item.url}`" class="friend-link-card">
            <div class="friend-link-card__top">
              <div class="friend-link-card__avatar">
                <img v-if="item.avatar" :src="item.avatar" :alt="item.name" />
                <span v-else>{{ getInitials(item.name) }}</span>
              </div>

              <div class="friend-link-card__meta">
                <div class="friend-link-card__name-row">
                  <h3>{{ item.name }}</h3>
                  <span class="friend-link-card__badge">
                    <BadgeCheck class="w-3.5 h-3.5" />
                    {{ item.badge }}
                  </span>
                </div>
                <div class="friend-link-card__host">
                  <Globe class="w-3.5 h-3.5" />
                  {{ item.host }}
                </div>
              </div>
            </div>

            <p class="friend-link-card__description">{{ item.description }}</p>

            <div class="friend-link-card__footer">
              <div class="friend-link-card__tags">
                <span class="friend-link-card__category">{{ item.category }}</span>
                <span v-for="tag in item.tags" :key="tag" class="friend-link-card__tag"># {{ tag }}</span>
              </div>

              <a :href="item.url" target="_blank" rel="noreferrer" class="friend-link-card__action">
                访问站点
                <ExternalLink class="w-4 h-4" />
              </a>
            </div>
          </article>
        </div>

        <div v-else class="friend-links-empty">
          <div class="friend-links-empty__icon">
            <Link2 class="w-7 h-7" />
          </div>
          <h3>还没有公开展示的友链</h3>
          <p>
            页面已经准备好，等你在后台填入 `friendLinks` JSON 后，这里就会自动展示站点卡片。
            现在已经支持直接在页面里提交友链申请，审核通过后再公开展示。
          </p>
          <div class="friend-links-empty__actions">
            <button type="button" class="friend-links-btn friend-links-btn--primary" @click="openApplicationDialog">
              <Send class="w-4 h-4" />
              立即申请友链
            </button>
          </div>
        </div>
      </section>

      <el-dialog
        v-model="applicationDialogVisible"
        class="friend-links-application-dialog"
        width="min(860px, calc(100vw - 24px))"
        align-center
        :append-to-body="true"
        :show-close="!submittingApplication"
        :close-on-click-modal="!submittingApplication"
        :close-on-press-escape="!submittingApplication"
      >
        <template #header>
          <div class="friend-links-dialog__header">
            <div class="friend-links-section__kicker">在线申请</div>
            <h2 class="friend-links-dialog__title">提交友链资料</h2>
            <p class="friend-links-dialog__description">
              表单会直接进入后台待审核列表，通过后再展示在公开友链中。
            </p>
          </div>
        </template>

        <div class="friend-links-apply__grid friend-links-apply__grid--dialog">
          <form class="friend-links-application-form friend-links-application-form--dialog" @submit.prevent="handleSubmitApplication">
            <div class="friend-links-form-grid">
              <label class="friend-links-form-field">
                <span>站点名称 *</span>
                <input v-model="applicationForm.siteName" maxlength="120" placeholder="例如：小羽博客" />
              </label>
              <label class="friend-links-form-field">
                <span>站点地址 *</span>
                <input v-model="applicationForm.siteUrl" type="url" maxlength="255" placeholder="例如：https://example.com" />
              </label>
              <label class="friend-links-form-field">
                <span>联系方式 *</span>
                <input v-model="applicationForm.contactEmail" type="text" maxlength="120" placeholder="例如：邮箱、QQ、微信，方便联系你" />
              </label>
              <label class="friend-links-form-field">
                <span>Logo 地址</span>
                <input v-model="applicationForm.siteLogo" type="url" maxlength="255" placeholder="建议填写可直接访问的图片链接" />
              </label>
              <label class="friend-links-form-field friend-links-form-field--full">
                <span>常用标签</span>
                <input v-model="applicationForm.tags" maxlength="255" placeholder="多个标签用逗号分隔，例如：前端, 博客, 随笔" />
              </label>
              <label class="friend-links-form-field friend-links-form-field--full">
                <span>站点简介 *</span>
                <textarea
                  v-model="applicationForm.siteDescription"
                  rows="5"
                  maxlength="500"
                  placeholder="简单介绍站点内容、更新方向、风格定位或你希望交换友链的原因"
                ></textarea>
              </label>
            </div>

            <div class="friend-links-application-form__footer">
              <p>提交真实、稳定、可访问的信息，会更容易通过审核。</p>
              <button type="submit" class="friend-links-btn friend-links-btn--primary" :disabled="submittingApplication">
                <Send class="w-4 h-4" />
                {{ submittingApplication ? '提交中...' : '提交友链申请' }}
              </button>
            </div>
          </form>
        </div>
      </el-dialog>

    </div>
  </div>
</template>

<style scoped>
.friend-links-page {
  --friend-surface: rgba(255, 255, 255, 0.82);
  --friend-surface-strong: rgba(255, 255, 255, 0.92);
  --friend-border: rgba(255, 255, 255, 0.72);
  --friend-shadow: 0 32px 90px -44px rgba(var(--theme-color-rgb), 0.38);
  background:
    radial-gradient(circle at top left, rgba(var(--theme-color-rgb), 0.18), transparent 32%),
    radial-gradient(circle at 84% 10%, rgba(251, 191, 36, 0.14), transparent 18%),
    linear-gradient(180deg, #f8fbff 0%, #f8fafc 46%, #f6f8fb 100%);
}

.dark .friend-links-page {
  --friend-surface: rgba(15, 23, 42, 0.76);
  --friend-surface-strong: rgba(15, 23, 42, 0.88);
  --friend-border: rgba(148, 163, 184, 0.18);
  --friend-shadow: 0 32px 90px -44px rgba(15, 23, 42, 0.72);
  background:
    radial-gradient(circle at top left, rgba(var(--theme-color-rgb), 0.22), transparent 34%),
    radial-gradient(circle at 84% 10%, rgba(250, 204, 21, 0.12), transparent 18%),
    linear-gradient(180deg, #07111f 0%, #0b1220 52%, #0f172a 100%);
}

.friend-links-hero,
.friend-links-section {
  position: relative;
  overflow: hidden;
  border: 1px solid var(--friend-border);
  background: var(--friend-surface);
  backdrop-filter: blur(22px);
  box-shadow: var(--friend-shadow);
  opacity: 0;
  transform: translateY(18px);
  transition: opacity 0.45s ease, transform 0.45s ease;
}

.friend-links-hero.is-ready,
.friend-links-section.is-ready {
  opacity: 1;
  transform: translateY(0);
}

.friend-links-hero {
  border-radius: 32px;
  padding: 28px;
}

.friend-links-hero::before,
.friend-links-section::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(circle at top, rgba(255, 255, 255, 0.3), transparent 40%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.14), transparent 55%);
}

.friend-links-hero__grid {
  position: relative;
  z-index: 1;
  display: block;
}

.friend-links-hero__eyebrow,
.friend-links-section__kicker,
.friend-links-category-chip,
.friend-link-card__badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.friend-links-hero__eyebrow {
  width: fit-content;
  min-height: 38px;
  padding: 0 14px;
  border-radius: 999px;
  background: rgba(var(--theme-color-rgb), 0.12);
  color: rgb(var(--theme-color-rgb));
  font-size: 13px;
  font-weight: 700;
}

.friend-links-hero__content {
  max-width: 60rem;
}

.friend-links-hero__description {
  margin: 24px 0 0;
  max-width: 52rem;
  color: #475569;
  font-size: 15px;
  line-height: 1.8;
}

.friend-links-hero__description strong {
  color: #0f172a;
}

.dark .friend-links-hero__description {
  color: #cbd5e1;
}

.dark .friend-links-hero__description strong {
  color: #f8fafc;
}

.friend-links-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 22px;
}

.friend-links-btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-height: 46px;
  padding: 0 18px;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 700;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.friend-links-btn:disabled {
  cursor: not-allowed;
  opacity: 0.7;
  transform: none;
}

.friend-links-btn:hover {
  transform: translateY(-1px);
}

.friend-links-btn--primary {
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.94), rgba(var(--theme-color-rgb), 0.74));
  color: #fff;
  box-shadow: 0 18px 40px -24px rgba(var(--theme-color-rgb), 0.7);
}

.friend-links-btn--ghost {
  border: 1px solid rgba(var(--theme-color-rgb), 0.2);
  background: rgba(255, 255, 255, 0.52);
  color: #0f172a;
}

.dark .friend-links-btn--ghost {
  background: rgba(15, 23, 42, 0.62);
  color: #e2e8f0;
}

.friend-links-section {
  margin-top: 24px;
  border-radius: 28px;
  padding: 24px;
}

.friend-links-section__head {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.friend-links-section__kicker {
  min-height: 30px;
  padding: 0 12px;
  border-radius: 999px;
  background: rgba(var(--theme-color-rgb), 0.1);
  color: rgb(var(--theme-color-rgb));
  font-size: 12px;
  font-weight: 700;
}

.friend-links-section__title {
  margin: 12px 0 0;
  font-size: 1.9rem;
  line-height: 1.15;
  font-weight: 800;
  color: #0f172a;
}

.dark .friend-links-section__title {
  color: #f8fafc;
}

.friend-links-section__aside {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
}

.friend-links-category-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.friend-links-category-chip {
  min-height: 34px;
  padding: 0 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.68);
  color: #475569;
  font-size: 12px;
  font-weight: 700;
  border: 1px solid rgba(255, 255, 255, 0.74);
}

.dark .friend-links-category-chip {
  background: rgba(15, 23, 42, 0.7);
  color: #cbd5e1;
  border-color: rgba(148, 163, 184, 0.16);
}

.friend-links-application-dialog {
  border: 1px solid var(--friend-border);
  border-radius: 30px;
  overflow: hidden;
  background: var(--friend-surface);
  box-shadow: var(--friend-shadow);
  backdrop-filter: blur(24px);
}

.friend-links-application-dialog :deep(.el-dialog__header) {
  padding: 0;
  margin: 0;
}

.friend-links-application-dialog :deep(.el-dialog__body) {
  padding: 20px 24px 24px;
}

.friend-links-application-dialog :deep(.el-dialog__headerbtn) {
  top: 18px;
  right: 18px;
}

.friend-links-application-dialog :deep(.el-dialog__headerbtn .el-dialog__close) {
  color: #64748b;
}

.dark .friend-links-application-dialog :deep(.el-dialog__headerbtn .el-dialog__close) {
  color: #cbd5e1;
}

.friend-links-dialog__header {
  padding: 24px 24px 0;
}

.friend-links-dialog__title {
  margin: 12px 0 0;
  color: #0f172a;
  font-size: 1.8rem;
  line-height: 1.15;
  font-weight: 800;
}

.dark .friend-links-dialog__title {
  color: #f8fafc;
}

.friend-links-dialog__description {
  margin: 12px 0 0;
  max-width: 42rem;
  color: #64748b;
  line-height: 1.8;
}

.dark .friend-links-dialog__description {
  color: #cbd5e1;
}

.friend-links-apply__grid {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: minmax(280px, 0.88fr) minmax(0, 1.12fr);
  gap: 20px;
}

.friend-links-apply__grid--dialog {
  grid-template-columns: minmax(0, 1fr);
  gap: 18px;
}

.friend-links-apply__aside,
.friend-links-application-form {
  display: grid;
  gap: 16px;
}

.friend-links-apply-card,
.friend-links-application-form {
  border-radius: 24px;
  border: 1px solid rgba(var(--theme-color-rgb), 0.1);
  background: rgba(255, 255, 255, 0.68);
}

.dark .friend-links-apply-card,
.dark .friend-links-application-form {
  background: rgba(15, 23, 42, 0.68);
}

.friend-links-apply-card {
  padding: 20px;
}

.friend-links-apply-card h3 {
  margin: 0;
  color: #0f172a;
  font-size: 1rem;
  font-weight: 800;
}

.dark .friend-links-apply-card h3 {
  color: #f8fafc;
}

.friend-links-apply-card p {
  margin: 10px 0 0;
  color: #64748b;
  line-height: 1.8;
}

.dark .friend-links-apply-card p {
  color: #cbd5e1;
}

.friend-links-apply-card__list {
  display: grid;
  gap: 10px;
  margin-top: 14px;
}

.friend-links-apply-card__item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.friend-links-apply-card__dot {
  width: 10px;
  height: 10px;
  flex-shrink: 0;
  border-radius: 999px;
  margin-top: 8px;
  background: rgb(var(--theme-color-rgb));
  box-shadow: 0 0 0 6px rgba(var(--theme-color-rgb), 0.12);
}

.friend-links-application-form {
  padding: 20px;
}

.friend-links-application-form--dialog {
  max-width: 100%;
}

.friend-links-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.friend-links-form-field {
  display: grid;
  gap: 10px;
}

.friend-links-form-field--full {
  grid-column: 1 / -1;
}

.friend-links-form-field span {
  color: #334155;
  font-size: 13px;
  font-weight: 700;
}

.dark .friend-links-form-field span {
  color: #e2e8f0;
}

.friend-links-form-field input,
.friend-links-form-field textarea {
  width: 100%;
  padding: 13px 14px;
  border-radius: 18px;
  border: 1px solid rgba(var(--theme-color-rgb), 0.12);
  background: rgba(255, 255, 255, 0.82);
  color: #0f172a;
  font-size: 14px;
  line-height: 1.7;
  outline: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}

.dark .friend-links-form-field input,
.dark .friend-links-form-field textarea {
  background: rgba(15, 23, 42, 0.78);
  color: #f8fafc;
}

.friend-links-form-field input::placeholder,
.friend-links-form-field textarea::placeholder {
  color: #94a3b8;
}

.friend-links-form-field input:focus,
.friend-links-form-field textarea:focus {
  border-color: rgba(var(--theme-color-rgb), 0.42);
  box-shadow: 0 0 0 4px rgba(var(--theme-color-rgb), 0.12);
  background: rgba(255, 255, 255, 0.92);
}

.dark .friend-links-form-field input:focus,
.dark .friend-links-form-field textarea:focus {
  background: rgba(15, 23, 42, 0.9);
}

.friend-links-form-field textarea {
  min-height: 112px;
  resize: vertical;
}

.friend-links-application-form__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid rgba(var(--theme-color-rgb), 0.1);
}

.friend-links-application-form__footer p {
  margin: 0;
  color: #64748b;
  line-height: 1.8;
}

.dark .friend-links-application-form__footer p {
  color: #94a3b8;
}

.friend-links-grid {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.friend-links-grid--skeleton {
  pointer-events: none;
}

.friend-link-card {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 20px;
  border-radius: 24px;
  border: 1px solid rgba(var(--theme-color-rgb), 0.1);
  background: rgba(255, 255, 255, 0.72);
  transition: transform 0.22s ease, border-color 0.22s ease, box-shadow 0.22s ease;
}

.friend-link-card:hover {
  transform: translateY(-4px);
  border-color: rgba(var(--theme-color-rgb), 0.28);
  box-shadow: 0 24px 50px -34px rgba(var(--theme-color-rgb), 0.58);
}

.dark .friend-link-card {
  background: rgba(15, 23, 42, 0.7);
}

.friend-link-card--skeleton {
  overflow: hidden;
}

.friend-link-card--skeleton::after {
  content: '';
  position: absolute;
  inset: 0;
  transform: translateX(-100%);
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.4), transparent);
  animation: friend-link-shimmer 1.6s ease-in-out infinite;
}

.dark .friend-link-card--skeleton::after {
  background: linear-gradient(90deg, transparent, rgba(148, 163, 184, 0.16), transparent);
}

.friend-link-card__top {
  display: flex;
  align-items: center;
  gap: 14px;
}

.friend-link-card__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  flex-shrink: 0;
  overflow: hidden;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.2), rgba(251, 191, 36, 0.18));
  color: rgb(var(--theme-color-rgb));
  font-weight: 800;
  letter-spacing: 0.04em;
}

.friend-link-card__avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.friend-link-card__avatar--skeleton {
  background: rgba(148, 163, 184, 0.18);
}

.dark .friend-link-card__avatar--skeleton {
  background: rgba(51, 65, 85, 0.9);
}

.friend-link-card__meta {
  min-width: 0;
}

.friend-link-card__meta--skeleton {
  display: grid;
  gap: 10px;
  flex: 1;
}

.friend-link-card__name-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.friend-link-card__name-row h3 {
  margin: 0;
  color: #0f172a;
  font-size: 1rem;
  font-weight: 800;
}

.dark .friend-link-card__name-row h3 {
  color: #f8fafc;
}

.friend-link-card__badge {
  min-height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(var(--theme-color-rgb), 0.1);
  color: rgb(var(--theme-color-rgb));
  font-size: 11px;
  font-weight: 700;
}

.friend-link-card__host {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  color: #64748b;
  font-size: 12px;
}

.dark .friend-link-card__host {
  color: #94a3b8;
}

.friend-link-card__description {
  margin: 0;
  color: #475569;
  font-size: 14px;
  line-height: 1.8;
  min-height: 76px;
}

.friend-link-card__description--skeleton {
  display: grid;
  gap: 10px;
  min-height: 76px;
}

.dark .friend-link-card__description {
  color: #cbd5e1;
}

.friend-link-card__footer {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
  margin-top: auto;
}

.friend-link-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.friend-link-card__category,
.friend-link-card__tag {
  min-height: 28px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
}

.friend-link-card__category {
  background: rgba(var(--theme-color-rgb), 0.12);
  color: rgb(var(--theme-color-rgb));
  font-weight: 700;
}

.friend-link-card__tag {
  background: rgba(148, 163, 184, 0.14);
  color: #475569;
}

.dark .friend-link-card__tag {
  color: #cbd5e1;
}

.friend-link-skeleton {
  display: block;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(226, 232, 240, 0.95) 25%, rgba(248, 250, 252, 1) 50%, rgba(226, 232, 240, 0.95) 75%);
  background-size: 200% 100%;
  animation: friend-link-skeleton-loading 1.4s ease-in-out infinite;
}

.dark .friend-link-skeleton {
  background: linear-gradient(90deg, rgba(51, 65, 85, 0.95) 25%, rgba(71, 85, 105, 0.95) 50%, rgba(51, 65, 85, 0.95) 75%);
  background-size: 200% 100%;
}

.friend-link-skeleton--title {
  width: 52%;
  height: 16px;
}

.friend-link-skeleton--host {
  width: 38%;
  height: 12px;
}

.friend-link-skeleton--line {
  width: 100%;
  height: 12px;
}

.friend-link-skeleton--line-wide {
  width: 88%;
}

.friend-link-skeleton--line-short {
  width: 62%;
}

.friend-link-skeleton--chip {
  width: 72px;
  height: 28px;
}

.friend-link-skeleton--chip-short {
  width: 56px;
}

.friend-link-skeleton--button {
  width: 96px;
  height: 16px;
}

.friend-link-card__action {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #0f172a;
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}

.dark .friend-link-card__action {
  color: #f8fafc;
}

.friend-links-empty {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  padding: 52px 24px;
  border-radius: 24px;
  border: 1px dashed rgba(var(--theme-color-rgb), 0.26);
  background: rgba(255, 255, 255, 0.42);
  text-align: center;
}

.dark .friend-links-empty {
  background: rgba(15, 23, 42, 0.5);
}

.friend-links-empty__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 62px;
  height: 62px;
  border-radius: 20px;
  background: rgba(var(--theme-color-rgb), 0.14);
  color: rgb(var(--theme-color-rgb));
}

.friend-links-empty h3 {
  margin: 0;
  color: #0f172a;
  font-size: 1.15rem;
  font-weight: 800;
}

.dark .friend-links-empty h3 {
  color: #f8fafc;
}

.friend-links-empty p {
  max-width: 42rem;
  margin: 0;
  color: #64748b;
  line-height: 1.9;
}

.dark .friend-links-empty p {
  color: #94a3b8;
}

.friend-links-empty__actions {
  display: flex;
  justify-content: center;
  margin-top: 4px;
}

@keyframes friend-link-skeleton-loading {
  0% {
    background-position: 200% 0;
  }

  100% {
    background-position: -200% 0;
  }
}

@keyframes friend-link-shimmer {
  100% {
    transform: translateX(100%);
  }
}

@media (max-width: 1200px) {
  .friend-links-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 1024px) {
  .friend-links-apply__grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .friend-links-hero,
  .friend-links-section {
    border-radius: 24px;
    padding: 18px;
  }

  .friend-links-grid {
    grid-template-columns: 1fr;
  }

  .friend-links-section__aside {
    width: 100%;
    justify-content: flex-start;
  }

  .friend-links-section__head,
  .friend-link-card__footer,
  .friend-links-application-form__footer {
    flex-direction: column;
    align-items: flex-start;
  }

  .friend-links-application-dialog {
    border-radius: 24px;
  }

  .friend-links-application-dialog :deep(.el-dialog__body) {
    padding: 18px;
  }

  .friend-links-dialog__header {
    padding: 18px 18px 0;
  }

  .friend-links-form-grid {
    grid-template-columns: 1fr;
  }

  .friend-link-card__description {
    min-height: 0;
  }
}
</style>
