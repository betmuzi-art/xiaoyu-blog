<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { accessAlbum, getAlbumDetail, getAlbumList, type AlbumDetailVO, type AlbumSummaryVO } from '@/api/content/album'
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { ArrowLeft, Camera, ChevronLeft, ChevronRight, Image as ImageIcon, Layers, Lock, MapPin, Maximize2, X } from 'lucide-vue-next'

const ALBUM_LIST_CACHE_KEY = 'xiaoyu-gallery-album-list'
const DETAIL_LOADING_DELAY_MS = 180
const DETAIL_LOADING_MIN_VISIBLE_MS = 220

const siteConfigStore = useSiteConfigStore()

const albumListLoading = ref(false)
const albumListLoaded = ref(false)
const detailLoading = ref(false)
const detailLoadingVisible = ref(false)
const unlocking = ref(false)
const albumList = ref<AlbumSummaryVO[]>([])
const activeAlbumSummary = ref<AlbumSummaryVO | null>(null)
const activeAlbum = ref<AlbumDetailVO | null>(null)
const selectedIndex = ref<number | null>(null)
const passwordDialogVisible = ref(false)
const passwordInput = ref('')
const passwordError = ref('')
const photoLoadedMap = ref<Record<number, boolean>>({})

let detailLoadingTimer: number | null = null
let detailLoadingVisibleAt = 0
let detailRequestToken = 0

const currentPhoto = computed(() => {
  if (selectedIndex.value === null || !activeAlbum.value) {
    return null
  }
  return activeAlbum.value.photos[selectedIndex.value] ?? null
})

const listHeroFallbackSource = computed<AlbumSummaryVO | null>(() => {
  return albumList.value[0] ?? null
})

const heroTitle = computed(() => {
  return activeAlbum.value?.title || siteConfigStore.galleryBannerTitle
})

const heroDescription = computed(() => {
  if (activeAlbum.value) {
    return activeAlbum.value.description || activeAlbum.value.subtitle || '翻阅每一张照片，重温当时的光影与情绪。'
  }
  return siteConfigStore.galleryBannerDescription
})

const heroKicker = computed(() => {
  return activeAlbum.value ? '时光相册' : siteConfigStore.galleryBannerKicker
})

const heroImageUrl = computed(() => {
  if (activeAlbum.value) {
    return activeAlbum.value.heroImageUrl || activeAlbum.value.coverUrl || null
  }
  return siteConfigStore.galleryBannerImage || listHeroFallbackSource.value?.heroImageUrl || listHeroFallbackSource.value?.coverUrl || null
})

const heroVideoUrl = computed(() => {
  if (activeAlbum.value) {
    return activeAlbum.value.heroVideoUrl || null
  }
  return siteConfigStore.galleryBannerVideo || null
})

function resetPasswordState() {
  passwordInput.value = ''
  passwordError.value = ''
}

function restoreAlbumListCache() {
  try {
    const cached = window.sessionStorage.getItem(ALBUM_LIST_CACHE_KEY)
    if (!cached) {
      return false
    }
    const parsed = JSON.parse(cached)
    if (!Array.isArray(parsed)) {
      window.sessionStorage.removeItem(ALBUM_LIST_CACHE_KEY)
      return false
    }
    albumList.value = parsed as AlbumSummaryVO[]
    albumListLoaded.value = true
    return true
  } catch {
    window.sessionStorage.removeItem(ALBUM_LIST_CACHE_KEY)
    return false
  }
}

function persistAlbumListCache(list: AlbumSummaryVO[]) {
  try {
    window.sessionStorage.setItem(ALBUM_LIST_CACHE_KEY, JSON.stringify(list))
  } catch {
  }
}

function resetPhotoLoadState() {
  photoLoadedMap.value = {}
}

function markPhotoLoaded(photoId: number) {
  photoLoadedMap.value[photoId] = true
}

function isPhotoLoaded(photoId: number) {
  return !!photoLoadedMap.value[photoId]
}

function clearDetailLoadingTimer() {
  if (detailLoadingTimer !== null) {
    window.clearTimeout(detailLoadingTimer)
    detailLoadingTimer = null
  }
}

function wait(ms: number) {
  return new Promise((resolve) => window.setTimeout(resolve, ms))
}

function startDetailLoading() {
  detailLoading.value = true
  detailLoadingVisible.value = false
  detailLoadingVisibleAt = 0
  clearDetailLoadingTimer()
  detailLoadingTimer = window.setTimeout(() => {
    if (!detailLoading.value) {
      return
    }
    detailLoadingVisible.value = true
    detailLoadingVisibleAt = Date.now()
  }, DETAIL_LOADING_DELAY_MS)
}

async function finishDetailLoading() {
  clearDetailLoadingTimer()
  if (detailLoadingVisible.value && detailLoadingVisibleAt > 0) {
    const elapsed = Date.now() - detailLoadingVisibleAt
    const remaining = DETAIL_LOADING_MIN_VISIBLE_MS - elapsed
    if (remaining > 0) {
      await wait(remaining)
    }
  }
  detailLoading.value = false
  detailLoadingVisible.value = false
  detailLoadingVisibleAt = 0
}

function startAlbumListLoading(hasCachedAlbumList: boolean) {
  albumListLoading.value = true
  if (!hasCachedAlbumList) {
    albumListLoaded.value = false
  }
}

function finishAlbumListLoading() {
  albumListLoading.value = false
  albumListLoaded.value = true
}

async function loadAlbums() {
  const hasCachedAlbumList = restoreAlbumListCache()
  startAlbumListLoading(hasCachedAlbumList)
  try {
    const response = await getAlbumList()
    const data = extractApiData(response)
    albumList.value = data
    persistAlbumListCache(data)
  } finally {
    finishAlbumListLoading()
  }
}

async function openAlbum(summary: AlbumSummaryVO) {
  activeAlbumSummary.value = summary
  if (summary.passwordProtected) {
    resetPasswordState()
    passwordDialogVisible.value = true
    return
  }
  await fetchAlbumDetail(summary.id)
}

async function fetchAlbumDetail(albumId: number) {
  const requestToken = ++detailRequestToken
  startDetailLoading()
  resetPhotoLoadState()
  try {
    const response = await getAlbumDetail(albumId)
    if (requestToken !== detailRequestToken) {
      return
    }
    activeAlbum.value = extractApiData(response)
  } catch (error) {
    if (requestToken === detailRequestToken) {
      activeAlbumSummary.value = null
    }
    throw error
  } finally {
    if (requestToken === detailRequestToken) {
      await finishDetailLoading()
    }
  }
}

async function handleUnlockAlbum() {
  if (!activeAlbumSummary.value) {
    return
  }
  if (!passwordInput.value.trim()) {
    passwordError.value = '请输入访问密码'
    return
  }
  unlocking.value = true
  passwordError.value = ''
  try {
    const response = await accessAlbum(activeAlbumSummary.value.id, passwordInput.value.trim())
    resetPhotoLoadState()
    activeAlbum.value = extractApiData(response)
    passwordDialogVisible.value = false
    resetPasswordState()
  } catch (error) {
    passwordError.value = resolveErrorMessage(error, '密码校验失败，请重试')
  } finally {
    unlocking.value = false
  }
}

function handleBack() {
  detailRequestToken += 1
  clearDetailLoadingTimer()
  detailLoading.value = false
  detailLoadingVisible.value = false
  detailLoadingVisibleAt = 0
  activeAlbumSummary.value = null
  activeAlbum.value = null
  selectedIndex.value = null
  passwordDialogVisible.value = false
  resetPhotoLoadState()
  resetPasswordState()
}

function openLightbox(index: number) {
  selectedIndex.value = index
}

function closeLightbox() {
  selectedIndex.value = null
}

function showPrev() {
  if (!activeAlbum.value || selectedIndex.value === null) {
    return
  }
  const total = activeAlbum.value.photos.length
  selectedIndex.value = selectedIndex.value === 0 ? total - 1 : selectedIndex.value - 1
}

function showNext() {
  if (!activeAlbum.value || selectedIndex.value === null) {
    return
  }
  const total = activeAlbum.value.photos.length
  selectedIndex.value = selectedIndex.value === total - 1 ? 0 : selectedIndex.value + 1
}

function handleKeydown(event: KeyboardEvent) {
  if (selectedIndex.value === null) {
    return
  }
  if (event.key === 'Escape') closeLightbox()
  if (event.key === 'ArrowLeft') showPrev()
  if (event.key === 'ArrowRight') showNext()
}

watch(selectedIndex, (value) => {
  document.body.style.overflow = value === null ? '' : 'hidden'
})

watch(passwordDialogVisible, (visible) => {
  if (!visible && activeAlbum.value == null && activeAlbumSummary.value?.passwordProtected) {
    resetPasswordState()
  }
})

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
  loadAlbums()
})

onBeforeUnmount(() => {
  detailRequestToken += 1
  clearDetailLoadingTimer()
  window.removeEventListener('keydown', handleKeydown)
  document.body.style.overflow = ''
})
</script>

<template>
  <div class="gallery-page min-h-screen">
    <div class="gallery-bg"></div>
    <div class="gallery-noise"></div>

    <div class="gallery-shell">
      <header class="gallery-hero" :class="{ 'gallery-hero-load': !activeAlbum }">
        <div v-if="heroVideoUrl || heroImageUrl" class="hero-media">
          <video
            v-if="heroVideoUrl"
            :key="heroVideoUrl"
            class="hero-media-video"
            :src="heroVideoUrl"
            :poster="heroImageUrl || undefined"
            autoplay
            muted
            loop
            playsinline
            preload="metadata"
            disablepictureinpicture
            disableremoteplayback
            controlslist="nodownload noplaybackrate nofullscreen"
            x-webkit-airplay="deny"
          ></video>
          <img v-else :src="heroImageUrl || ''" :alt="heroTitle" class="hero-media-image" />
        </div>
        <div class="hero-scrim"></div>

        <div class="hero-content">
          <div class="hero-copy">
            <p class="hero-kicker">{{ heroKicker }}</p>
            <h1 :class="{ 'hero-title-compact': !activeAlbum }">{{ heroTitle }}</h1>
            <p class="hero-desc">{{ heroDescription }}</p>
          </div>

          <div class="hero-stats">
            <div class="stat-chip">
              <Layers :size="16" />
              <span>{{ activeAlbum ? 1 : albumList.length }} 个相册集</span>
            </div>
            <div class="stat-chip">
              <Camera :size="16" />
              <span>{{ activeAlbum ? activeAlbum.photoCount : albumList.reduce((sum, item) => sum + item.photoCount, 0) }} 张照片</span>
            </div>
          </div>
        </div>
      </header>

      <section v-if="!activeAlbum && !detailLoadingVisible" class="album-list-view">
        <div v-if="!albumListLoaded" class="album-loading-stage" aria-busy="true"></div>

        <div v-else-if="albumList.length === 0" class="empty-panel">
          <ImageIcon class="empty-icon" />
          <h3>还没有相册集</h3>
          <p>先去后台创建你的第一组相册吧。</p>
        </div>

        <div v-else class="album-grid album-grid-reveal">
          <article
            v-for="(album, index) in albumList"
            :key="album.id"
            class="album-card album-card-reveal"
            :style="{ '--album-load-delay': `${150 + index * 100}ms` }"
            @click="openAlbum(album)"
          >
            <img v-if="album.coverUrl" :src="album.coverUrl" :alt="album.title" class="album-cover" />
            <div v-else class="album-cover album-cover-fallback">
              <ImageIcon :size="38" />
            </div>

            <div class="album-overlay"></div>
            <div class="album-body">
              <div class="album-meta-row">
                <span class="album-subtitle">{{ album.subtitle || 'Photo Collection' }}</span>
                <span v-if="album.passwordProtected" class="lock-badge">
                  <Lock :size="12" />
                  密码
                </span>
              </div>
              <h2>{{ album.title }}</h2>
              <p>{{ album.description || '暂无描述，点击进入浏览完整相册。' }}</p>
              <div class="album-footer">
                <span class="count-chip">
                  <Camera :size="14" />
                  {{ album.photoCount }} 张照片
                </span>
                <span class="enter-text">进入相册</span>
              </div>
            </div>
          </article>
        </div>
      </section>

      <section v-else class="album-detail-view">
        <button class="back-btn" @click="handleBack">
          <ArrowLeft :size="16" />
          返回相册列表
        </button>

        <div v-if="detailLoadingVisible" class="masonry-grid photo-skeleton-grid" aria-busy="true">
          <div v-for="i in 6" :key="i" class="masonry-item">
            <article class="photo-card photo-card-skeleton" :style="{ '--photo-skeleton-delay': `${(i - 1) * 0.08}s` }">
              <div class="photo-skeleton-surface"></div>
              <div class="photo-skeleton-glow"></div>
            </article>
          </div>
        </div>

        <template v-else-if="activeAlbum">
          <div v-if="activeAlbum.photos.length === 0" class="empty-panel compact">
            <h3>这个相册还没有照片</h3>
            <p>去后台继续补充封面和图片吧。</p>
          </div>

          <div v-else class="masonry-grid photo-grid-reveal">
            <div v-for="(photo, index) in activeAlbum.photos" :key="photo.id" class="masonry-item">
              <article
                class="photo-card photo-card-reveal"
                :class="{ 'photo-card-loaded': isPhotoLoaded(photo.id) }"
                :style="{ '--photo-reveal-delay': `${Math.min(index * 90, 540)}ms` }"
                @click="openLightbox(index)"
              >
                <div class="photo-loading-mask">
                  <div class="photo-loading-shimmer"></div>
                </div>
                <img
                  :src="photo.imageUrl"
                  :alt="photo.title || activeAlbum.title"
                  class="photo-image"
                  :class="{ 'photo-image-loaded': isPhotoLoaded(photo.id) }"
                  loading="lazy"
                  decoding="async"
                  @load="markPhotoLoaded(photo.id)"
                  @error="markPhotoLoaded(photo.id)"
                />
                <div class="photo-overlay">
                  <div>
                    <span v-if="photo.category" class="photo-category">{{ photo.category }}</span>
                    <h3>{{ photo.title || activeAlbum.title }}</h3>
                    <p v-if="photo.location">
                      <MapPin :size="14" />
                      {{ photo.location }}
                    </p>
                  </div>
                  <div class="photo-zoom-icon">
                    <Maximize2 :size="18" />
                  </div>
                </div>
              </article>
            </div>
          </div>
        </template>
      </section>
    </div>

    <el-dialog
      v-model="passwordDialogVisible"
      title="输入相册访问密码"
      width="420px"
      :close-on-click-modal="false"
      @closed="resetPasswordState"
    >
      <div class="password-dialog-body">
        <p class="password-tip">
          相册「{{ activeAlbumSummary?.title }}」已开启密码保护，请输入访问密码后继续查看。
        </p>
        <el-input
          v-model="passwordInput"
          type="password"
          show-password
          placeholder="请输入访问密码"
          @keyup.enter="handleUnlockAlbum"
        />
        <p v-if="passwordError" class="password-error">{{ passwordError }}</p>
      </div>
      <template #footer>
        <el-button @click="passwordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="unlocking" @click="handleUnlockAlbum">进入相册</el-button>
      </template>
    </el-dialog>

    <div v-if="selectedIndex !== null && currentPhoto" class="lightbox" @click="closeLightbox">
      <div class="lightbox-mask"></div>
      <div class="lightbox-topbar">
        <span>{{ selectedIndex + 1 }} / {{ activeAlbum?.photos.length }}</span>
        <button class="icon-btn" @click.stop="closeLightbox">
          <X :size="22" />
        </button>
      </div>

      <button class="nav-btn nav-btn-left" @click.stop="showPrev">
        <ChevronLeft :size="28" />
      </button>
      <button class="nav-btn nav-btn-right" @click.stop="showNext">
        <ChevronRight :size="28" />
      </button>

      <div class="lightbox-content" @click.stop>
        <img :src="currentPhoto.imageUrl" :alt="currentPhoto.title || activeAlbum?.title" class="lightbox-image" />
        <div class="lightbox-caption">
          <h3>{{ currentPhoto.title || activeAlbum?.title }}</h3>
          <p>
            <span v-if="currentPhoto.category">{{ currentPhoto.category }}</span>
            <span v-if="currentPhoto.category && currentPhoto.location" class="caption-dot"></span>
            <span v-if="currentPhoto.location" class="location-inline">
              <MapPin :size="14" />
              {{ currentPhoto.location }}
            </span>
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gallery-page {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  isolation: isolate;
  background: transparent;
}

.gallery-page::before,
.gallery-page::after,
.gallery-bg::before,
.gallery-bg::after,
.gallery-noise::before {
  content: '';
  position: fixed;
  inset: 0;
  pointer-events: none;
}

.gallery-page::before {
  z-index: 0;
  opacity: 0.9;
  background:
    radial-gradient(circle at 10% 12%, rgba(var(--theme-color-rgb), 0.12) 0%, transparent 24%),
    radial-gradient(circle at 88% 10%, rgba(59, 130, 246, 0.08) 0%, transparent 22%),
    radial-gradient(circle at 72% 78%, rgba(244, 114, 182, 0.06) 0%, transparent 18%);
}

.gallery-page::after {
  z-index: 0;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.32), transparent 132px),
    radial-gradient(circle at 50% 0, rgba(255, 255, 255, 0.52), transparent 30%),
    radial-gradient(circle at 50% 112%, rgba(248, 250, 252, 0), rgba(255, 255, 255, 0.42) 58%, rgba(255, 255, 255, 0.72) 100%);
}

.gallery-bg,
.gallery-noise {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}

.gallery-bg {
  opacity: 1;
  background: transparent;
}

.gallery-bg::before {
  inset: -6%;
  opacity: 0.78;
  background:
    radial-gradient(circle at 88% 6%, rgba(var(--theme-color-rgb), 0.12) 0%, transparent 22%),
    radial-gradient(circle at 8% 34%, rgba(45, 212, 191, 0.08) 0%, transparent 18%),
    radial-gradient(circle at 84% 72%, rgba(244, 114, 182, 0.08) 0%, transparent 18%);
  filter: blur(84px);
  animation: auroraDrift 18s ease-in-out infinite alternate;
}

.gallery-bg::after {
  inset: 0;
  opacity: 0.22;
  background-image:
    linear-gradient(rgba(148, 163, 184, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.08) 1px, transparent 1px);
  background-size: 36px 36px;
  -webkit-mask-image: linear-gradient(180deg, rgba(255, 255, 255, 0.88), rgba(255, 255, 255, 0.42), transparent 92%);
  mask-image: linear-gradient(180deg, rgba(255, 255, 255, 0.88), rgba(255, 255, 255, 0.42), transparent 92%);
}

.gallery-noise {
  opacity: 0.04;
  mix-blend-mode: soft-light;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.68' numOctaves='3'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}

.gallery-noise::before {
  z-index: 0;
  opacity: 0.48;
  background:
    radial-gradient(circle at 50% 0, rgba(255, 255, 255, 0.34), transparent 28%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.14), transparent 140px),
    radial-gradient(circle at 50% 68%, rgba(59, 130, 246, 0.04), transparent 22%);
}

.dark .gallery-page::before {
  opacity: 0.92;
  background:
    radial-gradient(circle at 10% 12%, rgba(var(--theme-color-rgb), 0.18) 0%, transparent 26%),
    radial-gradient(circle at 88% 10%, rgba(56, 189, 248, 0.12) 0%, transparent 24%),
    radial-gradient(circle at 72% 78%, rgba(244, 114, 182, 0.08) 0%, transparent 18%);
}

.dark .gallery-page::after {
  background:
    linear-gradient(180deg, rgba(15, 23, 42, 0.12), transparent 132px),
    radial-gradient(circle at 50% 0, rgba(30, 41, 59, 0.36), transparent 30%),
    radial-gradient(circle at 50% 112%, rgba(2, 6, 23, 0), rgba(2, 6, 23, 0.38) 58%, rgba(2, 6, 23, 0.72) 100%);
}

.dark .gallery-bg::before {
  opacity: 0.7;
  background:
    radial-gradient(circle at 88% 6%, rgba(var(--theme-color-rgb), 0.16) 0%, transparent 22%),
    radial-gradient(circle at 8% 34%, rgba(45, 212, 191, 0.12) 0%, transparent 18%),
    radial-gradient(circle at 84% 72%, rgba(244, 114, 182, 0.1) 0%, transparent 18%);
}

.dark .gallery-bg::after {
  opacity: 0.16;
  background-image:
    linear-gradient(rgba(100, 116, 139, 0.18) 1px, transparent 1px),
    linear-gradient(90deg, rgba(100, 116, 139, 0.18) 1px, transparent 1px);
}

.dark .gallery-noise::before {
  opacity: 0.62;
  background:
    radial-gradient(circle at 50% 0, rgba(30, 41, 59, 0.42), transparent 28%),
    linear-gradient(180deg, rgba(2, 6, 23, 0.16), transparent 140px),
    radial-gradient(circle at 50% 68%, rgba(59, 130, 246, 0.05), transparent 22%);
}

.dark .album-detail-view .back-btn {
  border-color: rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.08);
  color: rgba(248, 250, 252, 0.86);
  box-shadow: none;
}

.dark .album-detail-view .back-btn:hover {
  color: rgba(248, 250, 252, 0.94);
}

.dark .detail-head {
  border-color: rgba(255, 255, 255, 0.08);
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.08), rgba(255, 255, 255, 0.03)),
    linear-gradient(135deg, rgba(7, 10, 25, 0.84), rgba(12, 18, 36, 0.68));
  box-shadow: 0 20px 48px rgba(0, 0, 0, 0.24);
}

.dark .detail-subtitle {
  color: rgba(226, 232, 240, 0.62);
}

.dark .detail-head h2 {
  color: #fff;
}

.dark .album-detail-view .detail-info-chip {
  border-color: rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.06);
  color: rgba(248, 250, 252, 0.9);
  box-shadow: none;
}

.gallery-shell {
  position: relative;
  z-index: 1;
  max-width: 1280px;
  margin: 0 auto;
  padding: 28px 24px 80px;
}

.gallery-hero {
  position: relative;
  overflow: hidden;
  min-height: 164px;
  margin-bottom: 32px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 32px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.08), rgba(255, 255, 255, 0.03)),
    linear-gradient(135deg, rgba(7, 10, 25, 0.86), rgba(12, 18, 36, 0.72));
  box-shadow: 0 20px 48px rgba(0, 0, 0, 0.24);
  backdrop-filter: blur(18px);
}

.hero-media,
.hero-scrim {
  position: absolute;
  inset: 0;
}

.hero-media-video,
.hero-media-image {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.hero-scrim {
  background:
    linear-gradient(90deg, rgba(7, 10, 25, 0.76) 0%, rgba(7, 10, 25, 0.54) 38%, rgba(7, 10, 25, 0.22) 100%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.04), rgba(2, 6, 23, 0.18));
}

.hero-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  min-height: 164px;
  padding: 18px 28px 16px;
}

.hero-copy {
  max-width: 620px;
}

.hero-kicker {
  margin: 0 0 8px;
  color: rgba(255, 255, 255, 0.78);
  font-size: 12px;
  letter-spacing: 0.18em;
  font-weight: 700;
}

.hero-copy h1 {
  margin: 0;
  color: #fff;
  font-size: clamp(1.9rem, 4vw, 2.9rem);
  line-height: 1.08;
  font-weight: 800;
  text-shadow: 0 10px 24px rgba(2, 6, 23, 0.26);
}

.hero-copy h1.hero-title-compact {
  font-size: clamp(1.65rem, 3.5vw, 2.45rem);
  line-height: 1.06;
}

.hero-desc {
  max-width: 720px;
  margin: 8px 0 0;
  color: rgba(241, 245, 249, 0.88);
  line-height: 1.55;
  text-shadow: 0 6px 18px rgba(2, 6, 23, 0.2);
}

.hero-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: flex-end;
  align-self: flex-end;
}

.stat-chip,
.detail-info-chip,
.count-chip,
.lock-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.06);
  color: rgba(248, 250, 252, 0.9);
  font-size: 13px;
  font-weight: 600;
  padding: 10px 14px;
}

.album-list-view {
  display: grid;
  gap: 18px;
}

.album-loading-stage {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 120px;
}

.album-loading-stage::before {
  content: '';
  width: min(96px, 24vw);
  height: 3px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(var(--theme-color-rgb), 0.08), rgba(var(--theme-color-rgb), 0.78), rgba(var(--theme-color-rgb), 0.08));
  box-shadow: 0 10px 24px rgba(var(--theme-color-rgb), 0.16);
  animation: albumLoadingBar 1.05s ease-in-out infinite;
}

.gallery-hero-load .hero-copy,
.gallery-hero-load .hero-stats {
  opacity: 0;
  animation: slideUpFade 0.7s cubic-bezier(0.16, 1, 0.3, 1) forwards;
}

.gallery-hero-load .hero-copy {
  animation-delay: 0ms;
}

.gallery-hero-load .hero-stats {
  animation-delay: 120ms;
}

.album-grid-reveal .album-card-reveal {
  opacity: 0;
  will-change: transform, opacity;
  animation: slideUpFade 0.7s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  animation-delay: var(--album-load-delay, 150ms);
}

.album-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.album-card {
  position: relative;
  overflow: hidden;
  min-height: 420px;
  border-radius: 28px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(15, 23, 42, 0.78);
  cursor: pointer;
  transition: transform 0.35s ease, box-shadow 0.35s ease, border-color 0.35s ease;
  box-shadow: 0 18px 40px rgba(0, 0, 0, 0.2);
}

.album-card:hover {
  transform: translateY(-6px);
  border-color: rgba(var(--theme-color-rgb), 0.36);
  box-shadow: 0 24px 50px rgba(0, 0, 0, 0.28);
}


.album-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.6s ease;
}

.album-card:hover .album-cover {
  transform: scale(1.06);
}

.album-cover-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.18), rgba(59, 130, 246, 0.14));
  color: rgba(255, 255, 255, 0.7);
}

.album-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0.08), rgba(0, 0, 0, 0.78));
}

.album-body {
  position: absolute;
  inset: auto 0 0;
  padding: 24px;
  color: #fff;
}

.album-meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.album-subtitle {
  font-size: 12px;
  color: rgba(226, 232, 240, 0.72);
  letter-spacing: 0.22em;
  text-transform: uppercase;
}

.album-body h2 {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 800;
}

.album-body p {
  min-height: 46px;
  margin: 0;
  color: rgba(226, 232, 240, 0.78);
  line-height: 1.6;
}

.album-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-top: 16px;
}

.enter-text {
  color: color-mix(in srgb, var(--theme-color) 82%, white);
  font-size: 13px;
  font-weight: 700;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 24px;
  border: none;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  color: rgba(248, 250, 252, 0.86);
  padding: 10px 18px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.25s ease, transform 0.25s ease;
}

.back-btn:hover {
  transform: translateY(-1px);
  background: rgba(var(--theme-color-rgb), 0.16);
}

.album-detail-view .back-btn {
  border: 1px solid rgba(148, 163, 184, 0.22);
  background: rgba(255, 255, 255, 0.58);
  color: rgba(15, 23, 42, 0.8);
  box-shadow: 0 12px 28px rgba(148, 163, 184, 0.14);
  backdrop-filter: blur(14px);
}

.album-detail-view .back-btn:hover {
  color: rgba(15, 23, 42, 0.92);
}

.detail-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 26px;
  padding: 24px 28px;
  border: 1px solid rgba(148, 163, 184, 0.18);
  border-radius: 28px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.82), rgba(248, 250, 252, 0.6));
  box-shadow: 0 18px 40px rgba(148, 163, 184, 0.16);
  backdrop-filter: blur(18px);
}

.detail-subtitle {
  margin: 0 0 6px;
  color: rgba(71, 85, 105, 0.72);
  letter-spacing: 0.24em;
  text-transform: uppercase;
  font-size: 12px;
}

.detail-head h2 {
  margin: 0;
  color: rgba(15, 23, 42, 0.92);
  font-size: clamp(2rem, 3.4vw, 3.2rem);
  font-weight: 800;
}

.album-detail-view .detail-info-chip {
  border-color: rgba(148, 163, 184, 0.2);
  background: rgba(255, 255, 255, 0.64);
  color: rgba(30, 41, 59, 0.84);
  box-shadow: 0 12px 24px rgba(148, 163, 184, 0.12);
}

.masonry-grid {
  column-count: 1;
  column-gap: 20px;
}

@media (min-width: 720px) {
  .masonry-grid {
    column-count: 2;
  }
}

@media (min-width: 1100px) {
  .masonry-grid {
    column-count: 3;
  }
}

.masonry-item {
  break-inside: avoid;
  margin-bottom: 20px;
}

.photo-skeleton-grid .masonry-item:nth-child(3n + 1) .photo-card-skeleton {
  min-height: 260px;
}

.photo-skeleton-grid .masonry-item:nth-child(3n + 2) .photo-card-skeleton {
  min-height: 340px;
}

.photo-skeleton-grid .masonry-item:nth-child(3n) .photo-card-skeleton {
  min-height: 300px;
}

.photo-card {
  position: relative;
  overflow: hidden;
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(15, 23, 42, 0.86);
  box-shadow: 0 18px 36px rgba(0, 0, 0, 0.18);
  cursor: pointer;
  transition: transform 0.45s ease, box-shadow 0.45s ease, border-color 0.45s ease;
}

.photo-card-reveal,
.photo-card-skeleton {
  min-height: 260px;
}

.photo-card-reveal {
  opacity: 0;
  animation: detailPhotoReveal 0.72s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  animation-delay: var(--photo-reveal-delay, 0ms);
}

.photo-card-loaded {
  min-height: 0;
}

.photo-card-skeleton {
  cursor: default;
  pointer-events: none;
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.88), rgba(15, 23, 42, 0.72));
  animation: photoSkeletonFloat 1.8s ease-in-out infinite;
  animation-delay: var(--photo-skeleton-delay, 0s);
}

.photo-skeleton-surface,
.photo-skeleton-glow,
.photo-loading-mask,
.photo-loading-shimmer {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.photo-skeleton-surface {
  background:
    radial-gradient(circle at 18% 18%, rgba(255, 255, 255, 0.07), transparent 28%),
    linear-gradient(135deg, rgba(148, 163, 184, 0.18), rgba(71, 85, 105, 0.12) 50%, rgba(15, 23, 42, 0.06));
}

.photo-skeleton-glow,
.photo-loading-shimmer {
  background: linear-gradient(90deg, transparent 0%, rgba(255, 255, 255, 0.18) 50%, transparent 100%);
  transform: translateX(-100%);
  animation: photoSkeletonSweep 1.6s ease-in-out infinite;
}

.photo-loading-mask {
  z-index: 1;
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.22), rgba(15, 23, 42, 0.08));
  opacity: 1;
  transition: opacity 0.45s ease;
}

.photo-card-loaded .photo-loading-mask {
  opacity: 0;
}

.photo-card-loaded .photo-loading-shimmer {
  animation: none;
}

.photo-image {
  display: block;
  width: 100%;
  height: auto;
  opacity: 0;
  filter: blur(16px);
  transform: scale(1.04);
  transition: opacity 0.55s ease, filter 0.7s ease, transform 0.75s ease;
}

.photo-image-loaded {
  opacity: 1;
  filter: blur(0);
  transform: scale(1);
}

.photo-card:hover {
  transform: translateY(-4px);
  border-color: rgba(var(--theme-color-rgb), 0.24);
  box-shadow: 0 22px 44px rgba(0, 0, 0, 0.24);
}

.photo-card:hover .photo-image-loaded {
  transform: scale(1.04);
}

.photo-overlay {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  padding: 20px;
  opacity: 0;
  transform: translateY(12px);
  background: linear-gradient(180deg, rgba(0, 0, 0, 0.05), rgba(0, 0, 0, 0.78));
  transition: opacity 0.35s ease, transform 0.35s ease;
}

.photo-card-loaded:hover .photo-overlay {
  opacity: 1;
  transform: translateY(0);
}

.photo-category {
  display: inline-flex;
  margin-bottom: 10px;
  padding: 6px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}

.photo-overlay h3 {
  margin: 0 0 8px;
  color: #fff;
  font-size: 22px;
  font-weight: 700;
}

.photo-overlay p {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  color: rgba(226, 232, 240, 0.82);
}

.photo-zoom-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.36);
  color: #fff;
}

.empty-panel {
  padding: 52px 20px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 28px;
  background: rgba(8, 12, 24, 0.76);
  text-align: center;
  color: rgba(226, 232, 240, 0.76);
}

.empty-panel.compact {
  padding: 40px 20px;
}

.empty-panel h3 {
  margin: 0 0 8px;
  color: #fff;
  font-size: 24px;
}

.empty-panel p {
  margin: 0;
}

.empty-icon {
  width: 44px;
  height: 44px;
  margin-bottom: 12px;
  color: rgba(var(--theme-color-rgb), 0.8);
}

.password-dialog-body {
  display: grid;
  gap: 14px;
}

.password-tip,
.password-error {
  margin: 0;
  line-height: 1.65;
}

.password-error {
  color: #ef4444;
  font-size: 13px;
}

.lightbox {
  position: fixed;
  inset: 0;
  z-index: 80;
  display: flex;
  align-items: center;
  justify-content: center;
}

.lightbox-mask {
  position: absolute;
  inset: 0;
  background: rgba(2, 6, 23, 0.88);
  backdrop-filter: blur(16px);
}

.lightbox-topbar {
  position: absolute;
  top: 24px;
  left: 24px;
  right: 24px;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: rgba(248, 250, 252, 0.82);
}

.icon-btn,
.nav-btn {
  border: none;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
  cursor: pointer;
  transition: transform 0.25s ease, background 0.25s ease;
}

.icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
}

.icon-btn:hover,
.nav-btn:hover {
  transform: translateY(-1px);
  background: rgba(var(--theme-color-rgb), 0.24);
}

.nav-btn {
  position: absolute;
  top: 50%;
  z-index: 2;
  width: 52px;
  height: 52px;
  transform: translateY(-50%);
}

.nav-btn-left {
  left: 24px;
}

.nav-btn-right {
  right: 24px;
}

.lightbox-content {
  position: relative;
  z-index: 1;
  width: min(1100px, calc(100vw - 120px));
  max-height: calc(100vh - 100px);
  text-align: center;
}

.lightbox-image {
  max-width: 100%;
  max-height: calc(100vh - 180px);
  border-radius: 16px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.5);
  object-fit: contain;
}

.lightbox-caption {
  margin-top: 18px;
  color: rgba(226, 232, 240, 0.82);
}

.lightbox-caption h3 {
  margin: 0 0 8px;
  color: #fff;
  font-size: 28px;
  font-weight: 700;
}

.lightbox-caption p {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin: 0;
}

.caption-dot {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.28);
}

.location-inline {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

@keyframes slideUpFade {
  0% {
    opacity: 0;
    transform: translateY(40px);
  }
  100% {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes albumLoadingBar {
  0% {
    opacity: 0.32;
    transform: translateY(8px) scaleX(0.72);
  }
  50% {
    opacity: 1;
    transform: translateY(0) scaleX(1);
  }
  100% {
    opacity: 0.32;
    transform: translateY(8px) scaleX(0.72);
  }
}

@keyframes detailPhotoReveal {
  0% {
    opacity: 0;
    transform: translateY(28px);
  }
  100% {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes photoSkeletonFloat {
  0%,
  100% {
    opacity: 0.82;
    transform: translateY(0);
  }
  50% {
    opacity: 1;
    transform: translateY(-4px);
  }
}

@keyframes photoSkeletonSweep {
  0% {
    transform: translateX(-100%);
  }
  100% {
    transform: translateX(100%);
  }
}

@keyframes auroraDrift {
  0% {
    transform: translate3d(-2%, -1%, 0) scale(1);
  }
  100% {
    transform: translate3d(2%, 2%, 0) scale(1.06);
  }
}

@media (prefers-reduced-motion: reduce) {
  .gallery-bg::before,
  .gallery-hero-load .hero-copy,
  .gallery-hero-load .hero-stats,
  .album-grid-reveal .album-card-reveal,
  .album-loading-stage::before,
  .photo-card-reveal,
  .photo-card-skeleton,
  .photo-skeleton-glow,
  .photo-loading-shimmer {
    animation: none;
  }

  .gallery-hero-load .hero-copy,
  .gallery-hero-load .hero-stats,
  .album-grid-reveal .album-card-reveal,
  .photo-card-reveal {
    opacity: 1;
    transform: none;
  }
}

@media (max-width: 960px) {
  .gallery-bg::after {
    background-size: 30px 30px;
    opacity: 0.18;
  }

  .gallery-shell {
    padding-top: 24px;
  }

  .hero-content,
  .detail-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .hero-stats {
    justify-content: flex-start;
  }
}

@media (max-width: 640px) {
  .gallery-page::before {
    opacity: 0.78;
  }

  .gallery-bg {
    opacity: 1;
  }

  .gallery-bg::after {
    inset: 0;
    background-size: 24px 24px;
    opacity: 0.12;
  }

  .gallery-shell {
    padding: 20px 16px 56px;
  }

  .gallery-hero {
    min-height: 188px;
    border-radius: 24px;
  }

  .hero-content {
    min-height: 188px;
    padding: 22px 22px 24px;
  }

  .hero-copy h1 {
    font-size: clamp(1.6rem, 6.8vw, 2.15rem);
  }

  .hero-copy h1.hero-title-compact {
  font-size: clamp(1.65rem, 3.5vw, 2.45rem);
  line-height: 1.06;
}

.hero-desc {
    font-size: 13px;
  }

  .album-grid {
    gap: 18px;
  }

  .album-card {
    min-height: 360px;
  }

  .nav-btn {
    width: 44px;
    height: 44px;
  }

  .nav-btn-left {
    left: 12px;
  }

  .nav-btn-right {
    right: 12px;
  }

  .lightbox-content {
    width: calc(100vw - 48px);
  }

  .lightbox-caption h3 {
    font-size: 22px;
  }
}
</style>






