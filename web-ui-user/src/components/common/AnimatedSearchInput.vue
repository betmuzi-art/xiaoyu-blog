<script setup lang="ts">
import { ref, computed, watch } from 'vue';
import { Search, X, Sparkles } from 'lucide-vue-next';

const props = defineProps<{
  modelValue: string;
  placeholder?: string;
  width?: string;
}>();

const emit = defineEmits(['update:modelValue', 'search', 'clear']);

const isFocused = ref(false);
const isTyping = ref(false);
const showSparkles = ref(false);
let typingTimer: number;

const localValue = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
});

const hasValue = computed(() => localValue.value.length > 0);

const handleFocus = () => {
  isFocused.value = true;
};

const handleBlur = () => {
  isFocused.value = false;
};

const handleInput = () => {
  isTyping.value = true;
  clearTimeout(typingTimer);
  
  typingTimer = setTimeout(() => {
    isTyping.value = false;
    if (hasValue.value) {
      emit('search', localValue.value);
      // 显示搜索成功的火花效果
      showSparkles.value = true;
      setTimeout(() => {
        showSparkles.value = false;
      }, 1000);
    }
  }, 500);
};

const handleClear = () => {
  localValue.value = '';
  emit('clear');
  isTyping.value = false;
};

// 监听值变化
watch(() => props.modelValue, (newVal) => {
  if (newVal) {
    handleInput();
  }
});
</script>

<template>
  <div 
    :class="[
      'animated-search-input',
      { 'focused': isFocused, 'has-value': hasValue, 'typing': isTyping }
    ]"
    :style="{ width: width || '300px' }"
  >
    <!-- 背景光晕效果 -->
    <div class="glow-effect" />
    
    <!-- 搜索图标 -->
    <div class="search-icon-wrapper">
      <Search 
        :class="['search-icon', { 'searching': isTyping }]" 
        :size="20" 
      />
      
      <!-- 搜索波纹效果 -->
      <div v-if="isTyping" class="search-ripple" />
    </div>
    
    <!-- 输入框 -->
    <input
      v-model="localValue"
      type="text"
      :placeholder="placeholder || '搜索灵感...'"
      class="search-input"
      @focus="handleFocus"
      @blur="handleBlur"
      @input="handleInput"
    />
    
    <!-- 火花效果 -->
    <transition name="sparkles">
      <Sparkles 
        v-if="showSparkles"
        class="sparkles-icon"
        :size="16"
      />
    </transition>
    
    <!-- 清除按钮 -->
    <transition name="clear-button">
      <button
        v-if="hasValue"
        class="clear-button"
        @click="handleClear"
        type="button"
      >
        <X :size="16" />
      </button>
    </transition>
    
    <!-- 输入进度条 -->
    <div v-if="isTyping" class="typing-indicator" />
  </div>
</template>

<style scoped>
.animated-search-input {
  position: relative;
  display: flex;
  align-items: center;
  background: white;
  border: 2px solid #e5e7eb;
  border-radius: 12px;
  padding: 0 16px;
  height: 44px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: hidden;
}

/* 暗色模式 */
.dark .animated-search-input {
  background: rgba(30, 41, 59, 0.6);
  backdrop-filter: blur(12px);
  border-color: rgba(71, 85, 105, 0.5);
}

/* 背景光晕效果 */
.glow-effect {
  position: absolute;
  inset: -2px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  opacity: 0;
  transition: opacity 0.3s ease;
  z-index: -1;
  filter: blur(8px);
}

.animated-search-input.focused .glow-effect {
  opacity: 0.3;
}

.dark .animated-search-input.focused .glow-effect {
  opacity: 0.4;
}

/* 聚焦状态 */
.animated-search-input.focused {
  border-color: #667eea;
  box-shadow: 0 0 0 4px rgba(102, 126, 234, 0.1);
  transform: translateY(-2px);
}

.dark .animated-search-input.focused {
  border-color: #fb7185;
  box-shadow: 0 0 0 4px rgba(251, 113, 133, 0.2);
}

/* 有内容时的状态 */
.animated-search-input.has-value {
  border-color: #f43f5e;
}

.dark .animated-search-input.has-value {
  border-color: #fb7185;
}

/* 搜索图标容器 */
.search-icon-wrapper {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 12px;
  flex-shrink: 0;
}

/* 搜索图标 */
.search-icon {
  color: #9ca3af;
  transition: all 0.3s ease;
}

.dark .search-icon {
  color: #94a3b8;
}

.animated-search-input.focused .search-icon {
  color: #667eea;
  transform: scale(1.1);
}

.dark .animated-search-input.focused .search-icon {
  color: #fb7185;
}

.search-icon.searching {
  animation: search-pulse 1s ease-in-out infinite;
}

@keyframes search-pulse {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.2);
  }
}

/* 搜索波纹效果 */
.search-ripple {
  position: absolute;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  border: 2px solid #667eea;
  animation: ripple-expand 1.5s ease-out infinite;
}

@keyframes ripple-expand {
  0% {
    transform: scale(1);
    opacity: 1;
  }
  100% {
    transform: scale(2.5);
    opacity: 0;
  }
}

/* 输入框 */
.search-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 15px;
  color: #1f2937;
  padding: 0;
}

.dark .search-input {
  color: #e2e8f0;
}

.search-input::placeholder {
  color: #9ca3af;
  transition: color 0.3s ease;
}

.dark .search-input::placeholder {
  color: #64748b;
}

.animated-search-input.focused .search-input::placeholder {
  color: #c7d2fe;
}

.dark .animated-search-input.focused .search-input::placeholder {
  color: #94a3b8;
}

/* 火花图标 */
.sparkles-icon {
  color: #fbbf24;
  margin-right: 8px;
  animation: sparkle-rotate 0.6s ease-in-out;
}

@keyframes sparkle-rotate {
  0% {
    transform: scale(0) rotate(0deg);
    opacity: 0;
  }
  50% {
    transform: scale(1.3) rotate(180deg);
    opacity: 1;
  }
  100% {
    transform: scale(1) rotate(360deg);
    opacity: 1;
  }
}

.sparkles-enter-active {
  transition: all 0.3s ease;
}

.sparkles-leave-active {
  transition: all 0.3s ease;
}

.sparkles-enter-from,
.sparkles-leave-to {
  opacity: 0;
  transform: scale(0);
}

/* 清除按钮 */
.clear-button {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: none;
  background: #f3f4f6;
  color: #6b7280;
  cursor: pointer;
  transition: all 0.2s ease;
  flex-shrink: 0;
}

.dark .clear-button {
  background: rgba(71, 85, 105, 0.6);
  color: #94a3b8;
}

.clear-button:hover {
  background: #e5e7eb;
  color: #374151;
  transform: scale(1.1);
}

.dark .clear-button:hover {
  background: rgba(71, 85, 105, 0.8);
  color: #e2e8f0;
}

.clear-button:active {
  transform: scale(0.95);
}

.clear-button-enter-active {
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.clear-button-leave-active {
  transition: all 0.2s ease;
}

.clear-button-enter-from {
  opacity: 0;
  transform: scale(0) rotate(-180deg);
}

.clear-button-leave-to {
  opacity: 0;
  transform: scale(0) rotate(180deg);
}

/* 输入进度条 */
.typing-indicator {
  position: absolute;
  bottom: 0;
  left: 0;
  height: 2px;
  background: linear-gradient(90deg, #667eea, #764ba2, #667eea);
  background-size: 200% 100%;
  animation: typing-progress 1.5s ease-in-out infinite;
  width: 100%;
}

@keyframes typing-progress {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}

/* 悬停效果 */
.animated-search-input:hover:not(.focused) {
  border-color: #d1d5db;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.dark .animated-search-input:hover:not(.focused) {
  border-color: rgba(100, 116, 139, 0.6);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
}

/* 输入时的抖动效果 */
.animated-search-input.typing {
  animation: subtle-shake 0.5s ease-in-out;
}

@keyframes subtle-shake {
  0%, 100% { transform: translateX(0); }
  25% { transform: translateX(-1px); }
  75% { transform: translateX(1px); }
}

/* 响应式 */
@media (max-width: 768px) {
  .animated-search-input {
    width: 100% !important;
  }
}
</style>
