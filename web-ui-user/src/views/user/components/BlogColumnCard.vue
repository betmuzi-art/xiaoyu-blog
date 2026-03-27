<script setup lang="ts">
import { BookOpen, UserPlus } from 'lucide-vue-next';
import type { UserColumn } from '@/composables/useUserBlog';

interface Props {
  column: UserColumn;
  formatNumber: (num: number) => string;
}

defineProps<Props>();

const emit = defineEmits<{
  click: [];
}>();
</script>

<template>
  <div
    @click="emit('click')"
    class="group bg-white dark:bg-slate-800 rounded-xl shadow-md hover:shadow-xl transition-all duration-300 overflow-hidden cursor-pointer border border-gray-100 dark:border-slate-700 hover:scale-[1.02]"
  >
    <!-- 封面 -->
    <div class="relative h-40 overflow-hidden bg-gradient-to-br from-indigo-100 via-purple-100 to-pink-100 dark:from-indigo-900/30 dark:via-purple-900/30 dark:to-pink-900/30">
      <img 
        v-if="column.coverImage"
        :src="column.coverImage" 
        :alt="column.name"
        class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-110"
      />
      <div class="absolute inset-0 bg-gradient-to-t from-black/60 via-black/20 to-transparent"></div>
      
      <!-- 专栏名称 -->
      <div class="absolute bottom-3 left-3 right-3">
        <h3 class="text-lg font-bold text-white line-clamp-2 drop-shadow-lg">
          {{ column.name }}
        </h3>
      </div>
    </div>
    
    <div class="p-5">
      <!-- 描述 -->
      <p class="text-sm text-gray-600 dark:text-slate-400 mb-4 line-clamp-2 min-h-[2.5rem]">
        {{ column.description }}
      </p>

      <!-- 统计信息 -->
      <div class="flex items-center gap-4 text-sm text-gray-500 dark:text-slate-400">
        <div class="flex items-center gap-1">
          <BookOpen class="w-4 h-4" />
          <span>{{ column.articleCount }} 篇</span>
        </div>
        <div class="flex items-center gap-1">
          <UserPlus class="w-4 h-4" />
          <span>{{ formatNumber(column.subscriberCount) }} 订阅</span>
        </div>
      </div>
    </div>
  </div>
</template>
