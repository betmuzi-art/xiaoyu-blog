<template>
  <Teleport to="body">
    <transition name="context-menu">
      <div
        v-if="visible"
        ref="menuRef"
        class="context-menu"
        :style="{ top: `${position.y}px`, left: `${position.x}px` }"
        @click.stop
      >
        <div class="context-menu-header">
          <span class="context-menu-title">{{ title }}</span>
        </div>
        
        <div class="context-menu-items">
          <template v-for="(item, index) in menuItems" :key="index">
            <div
              v-if="!item.hidden"
              :class="[
                'context-menu-item',
                { 'disabled': item.disabled, 'danger': item.danger }
              ]"
              @click="handleItemClick(item)"
            >
              <component v-if="item.icon" :is="item.icon" :size="16" class="item-icon" />
              <span class="item-label">{{ item.label }}</span>
              <span v-if="item.shortcut" class="item-shortcut">{{ item.shortcut }}</span>
            </div>
            <div v-if="item.divider" class="context-menu-divider"></div>
          </template>
        </div>
      </div>
    </transition>
    
    <!-- 遮罩层 -->
    <transition name="backdrop-fade">
      <div
        v-if="visible"
        class="context-menu-backdrop"
        @click="close"
        @contextmenu.prevent="close"
      ></div>
    </transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, watch } from 'vue'
import type { Component } from 'vue'

export interface ContextMenuItem {
  label?: string
  icon?: Component
  action?: () => void
  disabled?: boolean
  hidden?: boolean
  danger?: boolean
  divider?: boolean
  shortcut?: string
}

interface Props {
  visible: boolean
  position: { x: number; y: number }
  items: ContextMenuItem[]
  title?: string
}

const props = withDefaults(defineProps<Props>(), {
  title: '菜单'
})

const emit = defineEmits<{
  'update:visible': [value: boolean]
  'close': []
}>()

const menuRef = ref<HTMLElement | null>(null)

const menuItems = computed(() => props.items)

const handleItemClick = (item: ContextMenuItem) => {
  if (item.disabled) return
  
  if (item.action) {
    item.action()
  }
  
  close()
}

const close = () => {
  emit('update:visible', false)
  emit('close')
}

// 调整菜单位置，防止超出屏幕
watch(() => props.visible, async (newVal) => {
  if (newVal) {
    await nextTick()
    
    if (menuRef.value) {
      const menu = menuRef.value
      const rect = menu.getBoundingClientRect()
      const viewportWidth = window.innerWidth
      const viewportHeight = window.innerHeight
      
      let { x, y } = props.position
      
      // 防止右侧超出
      if (x + rect.width > viewportWidth) {
        x = viewportWidth - rect.width - 10
      }
      
      // 防止底部超出
      if (y + rect.height > viewportHeight) {
        y = viewportHeight - rect.height - 10
      }
      
      // 防止左侧超出
      if (x < 10) {
        x = 10
      }
      
      // 防止顶部超出
      if (y < 10) {
        y = 10
      }
      
      menu.style.left = `${x}px`
      menu.style.top = `${y}px`
    }
  }
})
</script>

<style scoped>
.context-menu {
  position: fixed;
  z-index: 9999;
  min-width: 200px;
  background: white;
  border-radius: 12px;
  box-shadow: 
    0 10px 40px rgba(0, 0, 0, 0.15),
    0 0 0 1px rgba(0, 0, 0, 0.05);
  overflow: hidden;
  user-select: none;
}

.dark .context-menu {
  background: rgba(30, 41, 59, 0.95);
  backdrop-filter: blur(20px);
  box-shadow: 
    0 10px 40px rgba(0, 0, 0, 0.5),
    0 0 0 1px rgba(71, 85, 105, 0.5);
}

.context-menu-header {
  padding: 12px 16px;
  border-bottom: 1px solid #e5e7eb;
  background: linear-gradient(135deg, #f9fafb 0%, #f3f4f6 100%);
}

.dark .context-menu-header {
  border-bottom: 1px solid rgba(71, 85, 105, 0.5);
  background: linear-gradient(135deg, rgba(51, 65, 85, 0.5) 0%, rgba(30, 41, 59, 0.5) 100%);
}

.context-menu-title {
  font-size: 13px;
  font-weight: 600;
  color: #6b7280;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.dark .context-menu-title {
  color: #94a3b8;
}

.context-menu-items {
  padding: 6px;
}

.context-menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s ease;
  color: #374151;
  font-size: 14px;
}

.dark .context-menu-item {
  color: #e2e8f0;
}

.context-menu-item:hover:not(.disabled) {
  background: linear-gradient(135deg, #f3f4f6 0%, #e5e7eb 100%);
  transform: translateX(4px);
}

.dark .context-menu-item:hover:not(.disabled) {
  background: linear-gradient(135deg, rgba(71, 85, 105, 0.5) 0%, rgba(51, 65, 85, 0.5) 100%);
}

.context-menu-item.danger {
  color: #dc2626;
}

.dark .context-menu-item.danger {
  color: #f87171;
}

.context-menu-item.danger:hover:not(.disabled) {
  background: linear-gradient(135deg, #fee2e2 0%, #fecaca 100%);
}

.dark .context-menu-item.danger:hover:not(.disabled) {
  background: linear-gradient(135deg, rgba(220, 38, 38, 0.2) 0%, rgba(239, 68, 68, 0.2) 100%);
}

.context-menu-item.disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.item-icon {
  flex-shrink: 0;
  color: currentColor;
}

.item-label {
  flex: 1;
}

.item-shortcut {
  font-size: 12px;
  color: #9ca3af;
  font-family: monospace;
}

.dark .item-shortcut {
  color: #64748b;
}

.context-menu-divider {
  height: 1px;
  background: #e5e7eb;
  margin: 6px 0;
}

.dark .context-menu-divider {
  background: rgba(71, 85, 105, 0.5);
}

.context-menu-backdrop {
  position: fixed;
  inset: 0;
  z-index: 9998;
  background: transparent;
}

/* 动画 */
.context-menu-enter-active {
  animation: context-menu-appear 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.context-menu-leave-active {
  animation: context-menu-disappear 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

@keyframes context-menu-appear {
  0% {
    opacity: 0;
    transform: scale(0.9) translateY(-10px);
  }
  100% {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

@keyframes context-menu-disappear {
  0% {
    opacity: 1;
    transform: scale(1);
  }
  100% {
    opacity: 0;
    transform: scale(0.95);
  }
}

.backdrop-fade-enter-active,
.backdrop-fade-leave-active {
  transition: opacity 0.2s ease;
}

.backdrop-fade-enter-from,
.backdrop-fade-leave-to {
  opacity: 0;
}
</style>
