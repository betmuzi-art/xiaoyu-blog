<script setup lang="ts">
import { useThemeStore } from '@/stores/theme'
import { useSiteConfigStore } from '@/stores/siteConfig'
import { Moon, Sunny } from '@element-plus/icons-vue'

const themeStore = useThemeStore()
const siteConfigStore = useSiteConfigStore()
</script>

<template>
  <!-- 暗黑模式开关受系统配置控制 -->
  <el-tooltip 
    v-if="siteConfigStore.enableDarkMode"
    :content="themeStore.theme === 'light' ? '切换到暗色模式' : '切换到亮色模式'" 
    placement="bottom"
  >
    <button
      @click="themeStore.toggleTheme"
      class="theme-toggle-btn"
      aria-label="切换主题"
    >
      <transition name="theme-icon" mode="out-in">
        <el-icon :size="20" :key="themeStore.theme">
          <Moon v-if="themeStore.theme === 'light'" />
          <Sunny v-else />
        </el-icon>
      </transition>
    </button>
  </el-tooltip>
</template>

<style scoped>
.theme-toggle-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  border: none;
  background: transparent;
  cursor: pointer;
  transition: all 0.3s ease;
  color: #64748b;
}

.theme-toggle-btn:hover {
  background: rgba(var(--theme-color-rgb), 0.12);
  color: var(--theme-color);
  transform: scale(1.05);
}

.theme-toggle-btn:active {
  transform: scale(0.95);
}

/* 暗色模式样式 */
.dark .theme-toggle-btn {
  color: #94a3b8;
}

.dark .theme-toggle-btn:hover {
  background: rgba(var(--theme-color-rgb), 0.22);
  color: var(--theme-color);
}

/* 图标切换动画 */
.theme-icon-enter-active,
.theme-icon-leave-active {
  transition: all 0.3s ease;
}

.theme-icon-enter-from {
  opacity: 0;
  transform: rotate(-180deg) scale(0.5);
}

.theme-icon-leave-to {
  opacity: 0;
  transform: rotate(180deg) scale(0.5);
}
</style>
