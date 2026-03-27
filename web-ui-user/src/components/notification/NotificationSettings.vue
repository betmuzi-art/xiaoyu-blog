<template>
  <div class="relative">
    <!-- 设置按钮 -->
    <button
      ref="triggerButton"
      @click.stop="toggleSettings"
      class="p-2 text-gray-600 dark:text-slate-400 hover:text-gray-800 dark:hover:text-slate-200 hover:bg-gray-100 dark:hover:bg-slate-700/60 rounded-full transition-colors"
      title="通知设置"
    >
      <Settings :size="18" />
    </button>
  </div>

  <!-- 使用 Teleport 将面板和遮罩移到 body -->
  <Teleport to="body">
    <!-- 遮罩层 -->
    <transition name="backdrop-fade">
      <div
        v-if="showSettings"
        class="fixed inset-0 z-[9998]"
        @click="showSettings = false"
      ></div>
    </transition>

    <!-- 设置面板 -->
    <transition name="settings-popup">
      <div
        v-if="showSettings"
        ref="settingsPanel"
        class="settings-panel fixed bg-white dark:bg-slate-800/95 dark:backdrop-blur-md rounded-lg shadow-xl border border-gray-200 dark:border-slate-700/50 z-[9999] p-4 w-64"
        :style="panelStyle"
        @click.stop
      >
        <h3 class="font-semibold text-gray-800 dark:text-white mb-3">通知设置</h3>
        
        <!-- 音频开关 -->
        <div class="flex items-center justify-between mb-3">
          <label class="text-sm text-gray-700 dark:text-slate-300">音频提醒</label>
          <button
            @click.stop="toggleSound"
            :class="[
              'relative inline-flex h-6 w-11 items-center rounded-full transition-colors',
              isEnabled ? 'bg-blue-600 dark:bg-blue-500' : 'bg-gray-200 dark:bg-slate-700'
            ]"
          >
            <span
              :class="[
                'inline-block h-4 w-4 transform rounded-full bg-white transition-transform',
                isEnabled ? 'translate-x-6' : 'translate-x-1'
              ]"
            />
          </button>
        </div>
        
        <!-- 音量调节 -->
        <div v-if="isEnabled" class="mb-3">
          <label class="text-sm text-gray-700 dark:text-slate-300 block mb-2">音量</label>
          <div class="flex items-center gap-2">
            <VolumeX :size="16" class="text-gray-400 dark:text-slate-500" />
            <input
              type="range"
              min="0"
              max="1"
              step="0.1"
              :value="volume"
              @input="handleVolumeChange"
              @click.stop
              class="flex-1 h-2 bg-gray-200 dark:bg-slate-700 rounded-lg appearance-none cursor-pointer"
            />
            <Volume2 :size="16" class="text-gray-400 dark:text-slate-500" />
          </div>
          <div class="text-xs text-gray-500 dark:text-slate-400 mt-1 text-center">
            {{ Math.round(volume * 100) }}%
          </div>
        </div>
      </div>
    </transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, nextTick } from 'vue'
import { Settings, VolumeX, Volume2 } from 'lucide-vue-next'
import { useNotificationSound } from '@/composables/useNotificationSound'

const showSettings = ref(false)
const triggerButton = ref<HTMLElement | null>(null)
const settingsPanel = ref<HTMLElement | null>(null)
const { isEnabled, volume, toggleSound, setVolume } = useNotificationSound()

// 计算面板位置
const panelStyle = computed(() => {
  if (!triggerButton.value) return {}
  
  const rect = triggerButton.value.getBoundingClientRect()
  const panelWidth = 256 // w-64 = 16rem = 256px
  const gap = 8
  
  // 默认显示在按钮下方，右对齐
  let left = rect.right - panelWidth
  let top = rect.bottom + gap
  
  // 如果左侧超出屏幕，调整到左对齐
  if (left < gap) {
    left = rect.left
  }
  
  // 如果右侧超出屏幕，调整到屏幕右边缘
  if (left + panelWidth > window.innerWidth - gap) {
    left = window.innerWidth - panelWidth - gap
  }
  
  // 如果底部空间不够，显示在按钮上方
  const panelHeight = 200 // 估计的面板高度
  if (top + panelHeight > window.innerHeight - gap) {
    top = rect.top - panelHeight - gap
  }
  
  return {
    left: `${Math.max(gap, left)}px`,
    top: `${Math.max(gap, top)}px`
  }
})

const toggleSettings = () => {
  showSettings.value = !showSettings.value
  if (showSettings.value) {
    nextTick(() => {
      // 面板打开后可以做一些额外的处理
    })
  }
}

const handleVolumeChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  setVolume(parseFloat(target.value))
}
</script>

<style scoped>
/* 设置面板弹出动画 */
.settings-popup-enter-active {
  animation: settings-appear 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.settings-popup-leave-active {
  animation: settings-disappear 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

@keyframes settings-appear {
  0% {
    opacity: 0;
    transform: scale(0.9) translateY(-10px);
  }
  100% {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

@keyframes settings-disappear {
  0% {
    opacity: 1;
    transform: scale(1);
  }
  100% {
    opacity: 0;
    transform: scale(0.95);
  }
}

/* 遮罩层淡入淡出 */
.backdrop-fade-enter-active,
.backdrop-fade-leave-active {
  transition: opacity 0.2s ease;
}

.backdrop-fade-enter-from,
.backdrop-fade-leave-to {
  opacity: 0;
}

/* 自定义滑块样式 */
input[type="range"]::-webkit-slider-thumb {
  appearance: none;
  height: 16px;
  width: 16px;
  border-radius: 50%;
  background: #3b82f6;
  cursor: pointer;
  border: 2px solid #ffffff;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

input[type="range"]::-moz-range-thumb {
  height: 16px;
  width: 16px;
  border-radius: 50%;
  background: #3b82f6;
  cursor: pointer;
  border: 2px solid #ffffff;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}
</style>