<script setup lang="ts">
interface Props {
  size?: 'small' | 'medium' | 'large';
  text?: string;
}

const props = withDefaults(defineProps<Props>(), {
  size: 'medium',
  text: ''
});

const sizeClasses = {
  small: 'w-6 h-6',
  medium: 'w-10 h-10',
  large: 'w-16 h-16'
};
</script>

<template>
  <div class="flex flex-col items-center justify-center gap-3">
    <div class="relative">
      <!-- 外圈 -->
      <div 
        :class="[
          sizeClasses[size],
          'rounded-full border-4 border-gray-200 dark:border-slate-700'
        ]"
      ></div>
      <!-- 旋转圈 -->
      <div 
        :class="[
          sizeClasses[size],
          'absolute top-0 left-0 rounded-full border-4 border-transparent border-t-indigo-600 dark:border-t-indigo-400 animate-spin'
        ]"
      ></div>
    </div>
    <p v-if="text" class="text-sm text-gray-500 dark:text-slate-400 animate-pulse">
      {{ text }}
    </p>
  </div>
</template>

<style scoped>
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.animate-spin {
  animation: spin 1s linear infinite;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

.animate-pulse {
  animation: pulse 2s cubic-bezier(0.4, 0, 0.6, 1) infinite;
}
</style>
