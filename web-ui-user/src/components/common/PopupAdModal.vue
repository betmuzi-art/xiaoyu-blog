<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ExternalLink, Megaphone, Clock3, X } from 'lucide-vue-next'
import BaseModal from '@/components/modals/BaseModal.vue'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { getFileUrl } from '@/utils/file-helper'

const props = withDefaults(defineProps<{
  active?: boolean
}>(), {
  active: true
})

const DISMISS_SIGNATURE_KEY = 'site-popup-ad-signature'
const DISMISS_UNTIL_KEY = 'site-popup-ad-dismiss-until'

const router = useRouter()
const siteConfigStore = useSiteConfigStore()

const visible = ref(false)
let openTimer: ReturnType<typeof setTimeout> | null = null

const dismissHours = computed(() => {
  const hours = siteConfigStore.popupAdDismissHours
  return Math.min(Math.max(hours, 1), 24 * 30)
})

const hasContent = computed(() => {
  return Boolean(
    siteConfigStore.popupAdTitle
    || siteConfigStore.popupAdContent
    || siteConfigStore.popupAdImage
  )
})

const adImageUrl = computed(() => getFileUrl(siteConfigStore.popupAdImage))

const adFingerprint = computed(() => [
  siteConfigStore.popupAdTitle,
  siteConfigStore.popupAdContent,
  siteConfigStore.popupAdImage,
  siteConfigStore.popupAdLink,
  siteConfigStore.popupAdLinkText,
  siteConfigStore.popupAdBadgeText,
  siteConfigStore.popupAdConfirmText,
  siteConfigStore.popupAdCancelText,
  dismissHours.value
].join('||'))

const canShow = computed(() => {
  return props.active
    && siteConfigStore.loaded
    && siteConfigStore.popupAdEnabled
    && hasContent.value
  })

function clearOpenTimer() {
  if (openTimer) {
    clearTimeout(openTimer)
    openTimer = null
  }
}

function isDismissed() {
  if (typeof window === 'undefined') return false

  const savedFingerprint = localStorage.getItem(DISMISS_SIGNATURE_KEY)
  const dismissedUntil = Number(localStorage.getItem(DISMISS_UNTIL_KEY) || '0')

  if (!savedFingerprint || savedFingerprint !== adFingerprint.value) {
    return false
  }

  return dismissedUntil > Date.now()
}

function persistDismissState() {
  if (typeof window === 'undefined') return

  localStorage.setItem(DISMISS_SIGNATURE_KEY, adFingerprint.value)
  localStorage.setItem(DISMISS_UNTIL_KEY, String(Date.now() + dismissHours.value * 60 * 60 * 1000))
}

function scheduleOpen() {
  clearOpenTimer()

  if (!canShow.value || isDismissed()) {
    visible.value = false
    return
  }

  openTimer = setTimeout(() => {
    visible.value = true
  }, 800)
}

function handleClose() {
  visible.value = false
  persistDismissState()
}

function handleAction() {
  const link = siteConfigStore.popupAdLink.trim()
  handleClose()

  if (!link) {
    return
  }

  if (link.startsWith('/')) {
    router.push(link)
    return
  }

  window.open(link, '_blank', 'noopener,noreferrer')
}

watch(
  [() => props.active, () => siteConfigStore.loaded, canShow, adFingerprint],
  () => scheduleOpen(),
  { immediate: true }
)

onBeforeUnmount(() => {
  clearOpenTimer()
})
</script>

<template>
  <BaseModal
    :show="visible"
    max-width="max-w-3xl"
    :show-close="false"
    @close="handleClose"
  >
    <div class="popup-ad relative overflow-hidden">
      <div class="absolute inset-0 popup-ad__bg" aria-hidden="true"></div>

      <button
        @click="handleClose"
        class="absolute right-4 top-4 z-10 inline-flex items-center justify-center w-10 h-10 rounded-full bg-white/85 dark:bg-slate-900/72 text-gray-500 dark:text-slate-300 hover:text-gray-900 dark:hover:text-white border border-white/60 dark:border-slate-700/60 backdrop-blur-md transition-all"
        title="关闭广告"
      >
        <X class="w-4 h-4" />
      </button>

      <div class="relative z-[1] grid gap-0 lg:grid-cols-[1.05fr_0.95fr]">
        <div class="p-6 lg:p-8">
          <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/72 dark:bg-slate-900/50 text-[13px] text-rose-600 dark:text-rose-300 border border-white/70 dark:border-slate-700/50 backdrop-blur-md">
            <Megaphone class="w-4 h-4" />
            {{ siteConfigStore.popupAdBadgeText }}
          </div>

          <h3 class="mt-4 text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white leading-tight">
            {{ siteConfigStore.popupAdTitle || '精彩内容推荐' }}
          </h3>

          <p v-if="siteConfigStore.popupAdContent" class="mt-4 text-sm lg:text-base leading-7 text-gray-600 dark:text-slate-300 whitespace-pre-line">
            {{ siteConfigStore.popupAdContent }}
          </p>

          <div class="mt-5 flex flex-wrap items-center gap-3 text-xs text-gray-500 dark:text-slate-400">
            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/68 dark:bg-slate-900/48 border border-white/70 dark:border-slate-700/50">
              <Clock3 class="w-3.5 h-3.5" />
              关闭后 {{ dismissHours }} 小时内不再提示
            </span>
            <span v-if="siteConfigStore.popupAdLink" class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/68 dark:bg-slate-900/48 border border-white/70 dark:border-slate-700/50">
              <ExternalLink class="w-3.5 h-3.5" />
              支持跳转链接
            </span>
          </div>

          <div class="mt-6 flex flex-wrap gap-3">
            <button
              @click="handleAction"
              class="inline-flex items-center gap-2 px-5 py-3 rounded-2xl bg-gradient-to-r from-rose-500 via-pink-500 to-violet-500 text-white text-sm font-semibold shadow-[0_18px_40px_-24px_rgba(236,72,153,0.6)] hover:scale-[1.02] transition-transform"
            >
              {{ siteConfigStore.popupAdLink ? siteConfigStore.popupAdLinkText : siteConfigStore.popupAdConfirmText }}
              <ExternalLink v-if="siteConfigStore.popupAdLink" class="w-4 h-4" />
            </button>

            <button
              @click="handleClose"
              class="inline-flex items-center gap-2 px-5 py-3 rounded-2xl bg-white/82 dark:bg-slate-900/58 text-gray-700 dark:text-slate-200 text-sm font-medium border border-white/80 dark:border-slate-700/60 backdrop-blur-md hover:border-rose-200 dark:hover:border-rose-700/60 transition-colors"
            >
              {{ siteConfigStore.popupAdCancelText }}
            </button>
          </div>
        </div>

        <div class="relative min-h-[220px] lg:min-h-full border-t lg:border-t-0 lg:border-l border-white/60 dark:border-slate-700/50 bg-white/30 dark:bg-slate-950/18">
          <template v-if="adImageUrl">
            <img
              :src="adImageUrl"
              :alt="siteConfigStore.popupAdTitle || '广告图片'"
              class="h-full w-full object-cover"
            />
          </template>
          <template v-else>
            <div class="popup-ad__placeholder h-full min-h-[220px] lg:min-h-[100%] flex items-center justify-center p-8">
              <div class="w-full max-w-sm rounded-[28px] border border-white/70 dark:border-slate-700/60 bg-white/82 dark:bg-slate-900/62 backdrop-blur-xl shadow-[0_30px_70px_-42px_rgba(15,23,42,0.4)] p-6">
                <div class="w-14 h-14 rounded-2xl bg-gradient-to-br from-rose-500 via-pink-500 to-violet-500 text-white flex items-center justify-center shadow-[0_16px_32px_-18px_rgba(236,72,153,0.65)]">
                  <Megaphone class="w-7 h-7" />
                </div>
                <div class="mt-5 text-lg font-bold text-gray-900 dark:text-white">
                  {{ siteConfigStore.popupAdTitle || '限时推荐' }}
                </div>
                <div class="popup-ad__preview-text mt-2 text-sm leading-6 text-gray-600 dark:text-slate-300">
                  {{ siteConfigStore.popupAdContent || '后台可以配置广告文案、跳转链接和图片。' }}
                </div>
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.popup-ad__bg {
  background:
    radial-gradient(circle at top left, rgba(var(--theme-color-rgb), 0.2), transparent 30%),
    radial-gradient(circle at bottom right, rgba(168, 85, 247, 0.16), transparent 28%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(255, 247, 251, 0.9));
}

:global(.dark) .popup-ad__bg {
  background:
    radial-gradient(circle at top left, rgba(var(--theme-color-rgb), 0.2), transparent 32%),
    radial-gradient(circle at bottom right, rgba(99, 102, 241, 0.14), transparent 28%),
    linear-gradient(135deg, rgba(15, 23, 42, 0.97), rgba(15, 23, 42, 0.92));
}

.popup-ad__placeholder {
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.28), rgba(255, 255, 255, 0.08));
}

.popup-ad__preview-text {
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

:global(.dark) .popup-ad__placeholder {
  background:
    linear-gradient(135deg, rgba(15, 23, 42, 0.18), rgba(15, 23, 42, 0.06));
}
</style>
