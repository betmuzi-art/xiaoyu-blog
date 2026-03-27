<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import SakuraEffect from '@/components/common/SakuraEffect.vue'
import SnowEffect from '@/components/common/SnowEffect.vue'
import RainEffect from '@/components/common/RainEffect.vue'
import LeafEffect from '@/components/common/LeafEffect.vue'
import SmogEffect from '@/components/common/SmogEffect.vue'
import FireflyEffect from '@/components/common/FireflyEffect.vue'
import WarpEffect from '@/components/common/WarpEffect.vue'
import { useSiteConfigStore } from '@/stores/siteConfig'

const siteConfigStore = useSiteConfigStore()
const customHostRef = ref<HTMLDivElement | null>(null)

let customCleanup: (() => void) | null = null

const effectReady = computed(() => siteConfigStore.loaded)
const effectEnabled = computed(() => siteConfigStore.globalEffectEnabled)
const effectType = computed(() => {
  if (!effectReady.value) {
    return 'none'
  }
  if (!effectEnabled.value) {
    return 'none'
  }
  return siteConfigStore.globalEffectType
})

const wrapperStyle = computed(() => ({
  zIndex: String(siteConfigStore.globalEffectZIndex)
}))

function destroyCustomEffect() {
  if (customCleanup) {
    try {
      customCleanup()
    } catch (error) {
      console.warn('[GlobalVisualEffect] 清理自定义特效失败', error)
    }
    customCleanup = null
  }

  const host = customHostRef.value
  const root = host?.shadowRoot
  if (root) {
    root.innerHTML = ''
  }
}

async function mountCustomEffect() {
  if (effectType.value !== 'custom') {
    destroyCustomEffect()
    return
  }

  await nextTick()
  const host = customHostRef.value
  if (!host) {
    return
  }

  destroyCustomEffect()

  const shadowRoot = host.shadowRoot || host.attachShadow({ mode: 'open' })
  const stage = document.createElement('div')
  stage.className = 'global-visual-effect__custom-stage'
  stage.innerHTML = siteConfigStore.globalEffectCustomHtml

  const baseStyle = document.createElement('style')
  baseStyle.textContent = `
    :host {
      position: absolute;
      inset: 0;
      display: block;
      pointer-events: none;
    }
    .global-visual-effect__custom-stage {
      position: absolute;
      inset: 0;
      pointer-events: none;
      overflow: hidden;
    }
  `

  shadowRoot.innerHTML = ''
  shadowRoot.appendChild(baseStyle)

  if (siteConfigStore.globalEffectCustomCss.trim()) {
    const customStyle = document.createElement('style')
    customStyle.textContent = siteConfigStore.globalEffectCustomCss
    shadowRoot.appendChild(customStyle)
  }

  shadowRoot.appendChild(stage)

  const customJs = siteConfigStore.globalEffectCustomJs.trim()
  if (!customJs) {
    return
  }

  try {
    const runner = new Function('host', 'root', 'window', 'document', customJs)
    const result = runner(stage, shadowRoot, window, document)
    if (typeof result === 'function') {
      customCleanup = result
    }
  } catch (error) {
    console.warn('[GlobalVisualEffect] 自定义特效执行失败', error)
  }
}

watch(
  () => [
    effectType.value,
    siteConfigStore.globalEffectCustomHtml,
    siteConfigStore.globalEffectCustomCss,
    siteConfigStore.globalEffectCustomJs
  ],
  () => {
    void mountCustomEffect()
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  destroyCustomEffect()
})
</script>

<template>
  <div v-if="effectType !== 'none'" class="global-visual-effect" :style="wrapperStyle" aria-hidden="true">
    <SakuraEffect
      v-if="effectType === 'sakura'"
      :count="siteConfigStore.globalEffectSakuraCount"
      :speed="siteConfigStore.globalEffectSakuraSpeed"
      :wind="siteConfigStore.globalEffectSakuraWind"
      :opacity="siteConfigStore.globalEffectOpacity"
    />
    <SnowEffect
      v-else-if="effectType === 'snow'"
      :count="siteConfigStore.globalEffectSnowCount"
      :speed="siteConfigStore.globalEffectSnowSpeed"
      :wind="siteConfigStore.globalEffectSnowWind"
      :opacity="siteConfigStore.globalEffectOpacity"
    />
    <RainEffect
      v-else-if="effectType === 'rain'"
      :count="siteConfigStore.globalEffectRainCount"
      :speed="siteConfigStore.globalEffectRainSpeed"
      :wind="siteConfigStore.globalEffectRainWind"
      :opacity="siteConfigStore.globalEffectOpacity"
    />
    <LeafEffect
      v-else-if="effectType === 'leaf'"
      :count="siteConfigStore.globalEffectLeafCount"
      :speed="siteConfigStore.globalEffectLeafSpeed"
      :wind="siteConfigStore.globalEffectLeafWind"
      :opacity="siteConfigStore.globalEffectOpacity"
    />
    <SmogEffect
      v-else-if="effectType === 'smog'"
      :count="siteConfigStore.globalEffectSmogCount"
      :speed="siteConfigStore.globalEffectSmogSpeed"
      :wind="siteConfigStore.globalEffectSmogWind"
      :opacity="siteConfigStore.globalEffectOpacity"
    />
    <FireflyEffect
      v-else-if="effectType === 'firefly'"
      :count="siteConfigStore.globalEffectFireflyCount"
      :speed="siteConfigStore.globalEffectFireflySpeed"
      :wind="siteConfigStore.globalEffectFireflyWind"
      :opacity="siteConfigStore.globalEffectOpacity"
    />
    <WarpEffect
      v-else-if="effectType === 'warp'"
      :count="siteConfigStore.globalEffectWarpCount"
      :speed="siteConfigStore.globalEffectWarpSpeed"
      :wind="siteConfigStore.globalEffectWarpWind"
      :opacity="siteConfigStore.globalEffectOpacity"
    />
    <div v-else-if="effectType === 'custom'" ref="customHostRef" class="global-visual-effect__host"></div>
  </div>
</template>

<style scoped>
.global-visual-effect {
  position: fixed;
  inset: 0;
  pointer-events: none;
  overflow: hidden;
}

.global-visual-effect__host {
  position: absolute;
  inset: 0;
}
</style>
