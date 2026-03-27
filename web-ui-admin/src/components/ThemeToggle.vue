<script setup lang="ts">
import { computed } from 'vue'
import { Monitor, Moon, Sunny } from '@element-plus/icons-vue'
import { useThemeStore, type AdminThemeMode } from '@/stores/theme'

interface Props {
  compact?: boolean
}

withDefaults(defineProps<Props>(), {
  compact: false,
})

const themeStore = useThemeStore()

const themeItems: Array<{
  mode: AdminThemeMode
  label: string
  description: string
  icon: typeof Sunny
}> = [
  { mode: 'light', label: '浅色', description: '明亮界面', icon: Sunny },
  { mode: 'dark', label: '深色', description: '降低夜间刺眼感', icon: Moon },
  { mode: 'system', label: '跟随系统', description: '自动匹配系统设置', icon: Monitor },
]

const defaultThemeItem = themeItems[2]!

const activeTheme = computed(() => themeItems.find((item) => item.mode === themeStore.themeMode) ?? defaultThemeItem)
const activeIcon = computed(() => activeTheme.value.icon)
const activeLabel = computed(() => activeTheme.value.label)

function handleCommand(command: string | number | object) {
  themeStore.setThemeMode(command as AdminThemeMode)
}
</script>

<template>
  <el-dropdown trigger="click" @command="handleCommand">
    <button type="button" class="theme-toggle" :class="{ compact }" :title="`主题：${activeLabel}`" aria-label="主题切换">
      <el-icon class="theme-toggle-icon"><component :is="activeIcon" /></el-icon>
      <span v-if="!compact" class="theme-toggle-label">{{ activeLabel }}</span>
    </button>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item v-for="item in themeItems" :key="item.mode" :command="item.mode">
          <div class="theme-option" :class="{ active: themeStore.themeMode === item.mode }">
            <el-icon class="theme-option-icon"><component :is="item.icon" /></el-icon>
            <div class="theme-option-copy">
              <div class="theme-option-title">{{ item.label }}</div>
              <div class="theme-option-desc">{{ item.description }}</div>
            </div>
            <span v-if="themeStore.themeMode === item.mode" class="theme-option-mark">当前</span>
          </div>
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<style scoped>
.theme-toggle {
  height: 40px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 0 14px;
  border: 1px solid var(--border-color);
  border-radius: 10px;
  background: var(--surface-1);
  color: var(--text-primary);
  box-shadow: var(--shadow-soft);
  cursor: pointer;
  transition: border-color 0.2s ease, background-color 0.2s ease, color 0.2s ease;
}

.theme-toggle:hover {
  border-color: var(--brand-200);
  color: var(--brand-600);
}

.theme-toggle.compact {
  padding: 0 12px;
}

.theme-toggle-icon {
  font-size: 16px;
}

.theme-toggle-label {
  font-size: 13px;
  font-weight: 600;
}

.theme-option {
  min-width: 188px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.theme-option.active {
  color: var(--brand-600);
}

.theme-option-icon {
  font-size: 16px;
  color: inherit;
  flex-shrink: 0;
}

.theme-option-copy {
  min-width: 0;
  flex: 1;
}

.theme-option-title {
  font-size: 13px;
  font-weight: 600;
  line-height: 1.4;
}

.theme-option-desc {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-muted);
  line-height: 1.4;
}

.theme-option-mark {
  font-size: 12px;
  color: var(--brand-600);
}
</style>
