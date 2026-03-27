<script setup lang="ts">
import { MessageSquare } from 'lucide-vue-next';

defineProps<{
  title?: string;
  description?: string;
  actionText?: string;
}>();

defineEmits(['action']);
</script>

<template>
  <div class="flex flex-col items-center justify-center py-20 bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-3xl border border-dashed border-gray-200 dark:border-slate-700/50 mt-4">
    <div class="bg-gray-50 dark:bg-slate-700/60 p-6 rounded-full mb-4">
      <MessageSquare class="w-10 h-10 text-gray-300 dark:text-slate-500" />
    </div>
    <p class="text-gray-500 dark:text-slate-400 font-medium mb-1">{{ title || '还没有相关留言' }}</p>
    <p class="text-gray-400 dark:text-slate-500 text-sm">{{ description || '来发第一条吧！' }}</p>
    <button 
      v-if="actionText"
      @click="$emit('action')" 
      class="mt-4 px-6 py-2 bg-indigo-600 dark:bg-indigo-500 text-white rounded-lg font-bold hover:bg-indigo-700 dark:hover:bg-indigo-600 transition-colors"
    >
      {{ actionText }}
    </button>
  </div>
</template>
