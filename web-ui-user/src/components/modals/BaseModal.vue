<script setup lang="ts">
import { X } from 'lucide-vue-next';
import { onMounted, onUnmounted, watch } from 'vue';

const props = defineProps<{
  show?: boolean;
  title?: string;
  maxWidth?: string;
  showClose?: boolean;
  size?: 'small' | 'medium' | 'large';
}>();

const emit = defineEmits(['close']);

// ESC 键关闭
const handleEscape = (e: KeyboardEvent) => {
  if (e.key === 'Escape') emit('close');
};

// 监听 show 变化，控制 body overflow
watch(() => props.show, (newVal) => {
  if (newVal) {
    document.body.style.overflow = 'hidden';
    document.addEventListener('keydown', handleEscape);
  } else {
    document.body.style.overflow = '';
    document.removeEventListener('keydown', handleEscape);
  }
}, { immediate: true });

onMounted(() => {
  if (props.show) {
    document.addEventListener('keydown', handleEscape);
    document.body.style.overflow = 'hidden';
  }
});

onUnmounted(() => {
  document.removeEventListener('keydown', handleEscape);
  document.body.style.overflow = '';
});

// 根据 size 计算 maxWidth
const computedMaxWidth = () => {
  if (props.maxWidth) return props.maxWidth;
  
  switch (props.size) {
    case 'small':
      return 'max-w-md';
    case 'large':
      return 'max-w-4xl';
    case 'medium':
    default:
      return 'max-w-lg';
  }
};
</script>

<template>
  <Transition name="modal">
    <div 
      v-if="show"
      class="fixed inset-0 bg-black/40 dark:bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4"
      @click.self="$emit('close')"
    >
      <div 
        :class="['bg-white dark:bg-slate-800/90 dark:backdrop-blur-md rounded-2xl shadow-2xl w-full overflow-hidden', computedMaxWidth()]"
      >
        <div v-if="title || showClose !== false" class="flex items-center justify-between p-6 border-b border-gray-100 dark:border-slate-700/50">
          <h3 class="text-xl font-bold text-gray-900 dark:text-white">{{ title }}</h3>
          <button 
            v-if="showClose !== false"
            @click="$emit('close')" 
            class="text-gray-400 dark:text-slate-400 hover:text-gray-600 dark:hover:text-slate-200 p-1 rounded-full hover:bg-gray-100 dark:hover:bg-slate-700/60 transition-colors"
          >
            <X class="w-5 h-5" />
          </button>
        </div>
        
        <slot />
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.modal-enter-active,
.modal-leave-active {
  transition: opacity 0.2s ease;
}

.modal-enter-active > div,
.modal-leave-active > div {
  transition: transform 0.2s ease, opacity 0.2s ease;
}

.modal-enter-from,
.modal-leave-to {
  opacity: 0;
}

.modal-enter-from > div,
.modal-leave-to > div {
  transform: scale(0.95);
  opacity: 0;
}

.modal-enter-to > div,
.modal-leave-from > div {
  transform: scale(1);
  opacity: 1;
}
</style>
