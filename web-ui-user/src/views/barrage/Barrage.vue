<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { MessageSquare } from 'lucide-vue-next'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { useUserStore } from '@/stores/user'
import { useAuthOverlayStore } from '@/stores/authOverlay'
import { createBarrage, getBarrages } from '@/api/social/barrage'
import type { BarrageVO } from '@/types'
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper'

interface RuntimeBarrageItem {
  runtimeId: number
  barrage: BarrageVO
  top: number
  duration: number
  themeIndex: number
  driftY: number
  opacity: number
  scale: number
  tilt: number
}

const MAX_CONTENT_LENGTH = 80
const INITIAL_FETCH_LIMIT = 40
const POLLING_FETCH_LIMIT = 12
const bubbleThemes = [
  'barrage-bubble--rose',
  'barrage-bubble--violet',
  'barrage-bubble--amber',
  'barrage-bubble--ocean'
]

const userStore = useUserStore()
const authOverlayStore = useAuthOverlayStore()

const stageRef = ref<HTMLElement | null>(null)
const inputValue = ref('')
const isLoading = ref(false)
const isSubmitting = ref(false)
const latestBarrages = ref<BarrageVO[]>([])
const pendingQueue = ref<BarrageVO[]>([])
const flyingBarrages = ref<RuntimeBarrageItem[]>([])

let schedulerTimer: number | null = null
let pollingTimer: number | null = null
let runtimeIdSeed = 0

const seenBarrageIds = new Set<number>()

const canCreateBarrage = computed(() => userStore.isLoggedIn)
const emptyStageText = computed(() => (
  canCreateBarrage.value
    ? '页面舞台已就绪，发一条就能看到它飞过去。'
    : '页面舞台已就绪，登录后可发送弹幕。'
))

const canSubmit = computed(() => {
  const normalized = normalizeContent(inputValue.value)
  return normalized.length > 0 && normalized.length <= MAX_CONTENT_LENGTH && !isSubmitting.value
})

function normalizeContent(content: string) {
  return content.replace(/\s+/g, ' ').trim()
}

function getBarrageStyle(item: RuntimeBarrageItem) {
  return {
    top: `${item.top}px`,
    animationDuration: `${item.duration}s`,
    '--barrage-drift-y': `${item.driftY}px`,
    '--barrage-opacity': `${item.opacity}`,
    '--barrage-scale': `${item.scale}`,
    '--barrage-tilt': `${item.tilt}deg`
  }
}

function getRandomTop() {
  const stageHeight = stageRef.value?.clientHeight || 420
  const verticalPadding = window.innerWidth < 768 ? 18 : 22
  const bubbleHeight = window.innerWidth < 768 ? 42 : 48
  const minTop = verticalPadding
  const maxTop = Math.max(minTop, stageHeight - verticalPadding - bubbleHeight)

  return Math.round(minTop + Math.random() * (maxTop - minTop))
}

function enqueueBarrages(items: BarrageVO[]) {
  const nextItems = items.filter(item => !seenBarrageIds.has(item.id))
  if (!nextItems.length) {
    return
  }

  nextItems.forEach(item => seenBarrageIds.add(item.id))
  pendingQueue.value.push(...nextItems)
}

function launchNextBarrage() {
  if (!pendingQueue.value.length) {
    return
  }

  const barrage = pendingQueue.value.shift()
  if (!barrage) {
    return
  }

  runtimeIdSeed += 1

  const top = getRandomTop()
  const duration = window.innerWidth < 768
    ? 7.8 + Math.min(3.2, barrage.content.length / 24) + Math.random() * 2.2
    : 9.4 + Math.min(3.8, barrage.content.length / 20) + Math.random() * 2.8
  const driftY = Math.round((Math.random() - 0.5) * (window.innerWidth < 768 ? 54 : 86))
  const opacity = Number((0.62 + Math.random() * 0.2).toFixed(2))
  const scale = Number((0.94 + Math.random() * 0.14).toFixed(2))
  const tilt = Number(((Math.random() - 0.5) * 12).toFixed(2))

  flyingBarrages.value.push({
    runtimeId: runtimeIdSeed,
    barrage,
    top,
    duration,
    themeIndex: runtimeIdSeed % bubbleThemes.length,
    driftY,
    opacity,
    scale,
    tilt
  })
}

function removeFlyingBarrage(runtimeId: number) {
  flyingBarrages.value = flyingBarrages.value.filter(item => item.runtimeId !== runtimeId)
}

async function fetchBarrages(limit: number, silent = false) {
  try {
    if (!silent) {
      isLoading.value = true
    }

    const response = await getBarrages({ limit })
    const data = extractApiData(response) || []
    latestBarrages.value = data
    enqueueBarrages([...data].reverse())
    return true
  } catch (error) {
    if (!silent) {
      ElMessage.error(resolveErrorMessage(error, '弹幕加载失败'))
    }
    return false
  } finally {
    if (!silent) {
      isLoading.value = false
    }
  }
}

async function refreshBarrages(showToast = true) {
  const success = await fetchBarrages(INITIAL_FETCH_LIMIT)
  if (success && showToast) {
    ElMessage.success('弹幕已刷新')
  }
}

async function handleSubmit() {
  const normalizedContent = normalizeContent(inputValue.value)

  if (!normalizedContent) {
    ElMessage.warning('先写点内容再发送吧')
    return
  }

  if (normalizedContent.length > MAX_CONTENT_LENGTH) {
    ElMessage.warning(`弹幕内容不能超过 ${MAX_CONTENT_LENGTH} 个字符`)
    return
  }

  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录后再发送弹幕')
    authOverlayStore.open()
    return
  }

  try {
    isSubmitting.value = true
    const response = await createBarrage({ content: normalizedContent })
    const created = extractApiData(response)

    inputValue.value = ''
    latestBarrages.value = [created, ...latestBarrages.value.filter(item => item.id !== created.id)].slice(0, INITIAL_FETCH_LIMIT)
    enqueueBarrages([created])
    ElMessage.success('弹幕已发送')
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error, '弹幕发送失败'))
  } finally {
    isSubmitting.value = false
  }
}

function startLoop() {
  stopLoop()
  schedulerTimer = window.setInterval(launchNextBarrage, 320)
  pollingTimer = window.setInterval(() => {
    void fetchBarrages(POLLING_FETCH_LIMIT, true)
  }, 9000)
}

function stopLoop() {
  if (schedulerTimer !== null) {
    window.clearInterval(schedulerTimer)
    schedulerTimer = null
  }

  if (pollingTimer !== null) {
    window.clearInterval(pollingTimer)
    pollingTimer = null
  }
}

async function initializePage() {
  await nextTick()
  await fetchBarrages(INITIAL_FETCH_LIMIT)
  startLoop()
}

onMounted(() => {
  void initializePage()
})

onBeforeUnmount(() => {
  stopLoop()
})
</script>

<template>
  <section class="barrage-page">
    <div ref="stageRef" class="barrage-page-stage">
      <div class="barrage-page-stage__background"></div>

      <div v-if="!flyingBarrages.length && !isLoading" class="barrage-page-stage__empty">
        <MessageSquare class="h-5 w-5" />
        <span>{{ emptyStageText }}</span>
      </div>

      <div
        v-for="item in flyingBarrages"
        :key="item.runtimeId"
        class="barrage-bubble"
        :class="bubbleThemes[item.themeIndex]"
        :style="getBarrageStyle(item)"
        @animationend="removeFlyingBarrage(item.runtimeId)"
      >
        <UserAvatar
          :nickname="item.barrage.author"
          :avatar-url="item.barrage.authorAvatarUrl"
          :color="item.barrage.authorColor"
          :size="28"
        />
        <strong>{{ item.barrage.author }}</strong>
        <span>{{ item.barrage.content }}</span>
      </div>
    </div>

    <div class="barrage-workspace">
      <div v-if="canCreateBarrage" class="barrage-composer-card">
        <div class="barrage-composer-card__title">弹幕</div>

        <form class="barrage-composer" @submit.prevent="handleSubmit">
          <input
            v-model="inputValue"
            type="text"
            maxlength="80"
            class="barrage-composer__input"
            :placeholder="userStore.isLoggedIn ? '留下点什么啦~' : '登录后即可发送弹幕…'"
          >
          <button type="submit" class="barrage-composer__submit" :disabled="!canSubmit">
            <span>{{ isSubmitting ? '发射中' : '发射' }}</span>
          </button>
        </form>
      </div>
    </div>
  </section>
</template>

<style scoped>
.barrage-page {
  position: relative;
  isolation: isolate;
  display: flex;
  flex-direction: column;
  gap: 18px;
  width: 100%;
  max-width: none;
  height: calc(100vh - var(--site-header-height));
  height: calc(100dvh - var(--site-header-height));
  margin: 0;
  padding: 24px clamp(12px, 1.8vw, 24px) 24px;
  box-sizing: border-box;
  overflow: hidden;
}

.barrage-panel {
  border: 1px solid rgba(var(--theme-color-rgb), 0.1);
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 18px 50px rgba(15, 23, 42, 0.06);
  backdrop-filter: blur(14px);
}

.dark .barrage-panel {
  background: rgba(15, 23, 42, 0.72);
  border-color: rgba(71, 85, 105, 0.45);
  box-shadow: 0 18px 50px rgba(2, 6, 23, 0.22);
}

.barrage-page-stage {
  position: absolute;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  pointer-events: none;
}

.barrage-page-stage__background {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at 14% 18%, rgba(255, 255, 255, 0.34), transparent 18%),
    radial-gradient(circle at 78% 24%, rgba(255, 186, 8, 0.2), transparent 20%),
    radial-gradient(circle at 48% 72%, rgba(59, 130, 246, 0.18), transparent 24%),
    linear-gradient(135deg, rgba(30, 27, 75, 0.9) 0%, rgba(49, 46, 129, 0.82) 34%, rgba(15, 23, 42, 0.94) 100%);
}

.barrage-page-stage__background::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.08), rgba(15, 23, 42, 0.3));
}

.barrage-page-stage__empty {
  position: absolute;
  left: 28px;
  bottom: 28px;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.32);
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
  backdrop-filter: blur(8px);
}

.barrage-workspace {
  position: relative;
  z-index: 2;
}

.barrage-workspace {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 1;
  min-height: 0;
}

.barrage-composer-card__title {
  color: rgba(255, 255, 255, 0.96);
  font-size: 28px;
  font-weight: 900;
  letter-spacing: 2px;
  text-shadow: 0 8px 24px rgba(15, 23, 42, 0.24);
}

.barrage-refresh-btn,
.barrage-composer__submit {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: none;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease, opacity 0.2s ease;
}

.barrage-composer__submit:hover:not(:disabled) {
  transform: translateY(-1px);
}

.barrage-composer__submit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.barrage-composer-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
  width: min(640px, calc(100vw - 48px));
  pointer-events: auto;
}

.barrage-composer {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 14px;
  width: 100%;
}

.barrage-composer__input {
  min-width: 0;
  height: 54px;
  padding: 0 22px;
  border: 1.5px solid rgba(255, 255, 255, 0.92);
  outline: none;
  border-radius: 999px;
  background: transparent;
  color: #fff;
  font-size: 17px;
  line-height: 1;
  box-shadow: 0 12px 36px rgba(15, 23, 42, 0.12);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
}

.barrage-composer__input:focus {
  border-color: #fff;
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 14px 42px rgba(15, 23, 42, 0.18);
}

.barrage-composer__input::placeholder {
  color: rgba(255, 255, 255, 0.72);
}

.barrage-composer__submit {
  height: 54px;
  padding: 0 24px;
  border: 1.5px solid rgba(255, 255, 255, 0.92);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.04);
  color: #fff;
  font-weight: 800;
  letter-spacing: 1px;
  box-shadow: 0 12px 36px rgba(15, 23, 42, 0.12);
}

.barrage-composer__submit:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.12);
  box-shadow: 0 14px 42px rgba(15, 23, 42, 0.18);
}

.barrage-bubble {
  position: absolute;
  left: 100%;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  max-width: min(70vw, 520px);
  padding: 8px 14px 8px 8px;
  border-radius: 999px;
  color: #fff;
  white-space: nowrap;
  border: 1px solid rgba(255, 255, 255, 0.12);
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.16);
  backdrop-filter: blur(12px);
  opacity: var(--barrage-opacity);
  pointer-events: none;
  animation: barrage-fly linear forwards;
}

.barrage-bubble strong {
  font-size: 13px;
  font-weight: 800;
}

.barrage-bubble span:last-child {
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 13px;
}

.barrage-bubble--rose {
  background: rgba(244, 63, 94, 0.26);
}

.barrage-bubble--violet {
  background: rgba(139, 92, 246, 0.26);
}

.barrage-bubble--amber {
  background: rgba(245, 158, 11, 0.24);
}

.barrage-bubble--ocean {
  background: rgba(59, 130, 246, 0.24);
}

.spinning {
  animation: rotating 0.9s linear infinite;
}

@keyframes barrage-fly {
  from {
    transform: translate3d(0, 0, 0) rotate(var(--barrage-tilt)) scale(var(--barrage-scale));
  }

  to {
    transform: translate3d(calc(-100vw - 100% - 200px), var(--barrage-drift-y), 0) rotate(var(--barrage-tilt)) scale(var(--barrage-scale));
  }
}

@keyframes rotating {
  from {
    transform: rotate(0deg);
  }

  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 1024px) {
  .barrage-workspace {
    align-items: center;
  }
}

@media (max-width: 768px) {
  .barrage-page {
    gap: 18px;
    padding: 18px 12px 18px;
  }

  .barrage-composer-card {
    width: min(100%, 420px);
    gap: 10px;
  }

  .barrage-composer-card__title {
    font-size: 22px;
  }

  .barrage-composer {
    gap: 10px;
  }

  .barrage-composer__input,
  .barrage-composer__submit {
    height: 48px;
  }

  .barrage-composer__input {
    padding: 0 18px;
    font-size: 16px;
  }

  .barrage-composer__submit {
    padding: 0 18px;
  }

  .barrage-page-stage__empty {
    left: 16px;
    right: 16px;
    bottom: 16px;
    justify-content: center;
    text-align: center;
  }

  .barrage-main {
    min-height: 0;
  }

  .barrage-bubble {
    max-width: 88vw;
  }
}

</style>



