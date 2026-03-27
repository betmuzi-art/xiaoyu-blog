<script setup lang="ts">
import { Flame, Eye, Heart } from 'lucide-vue-next';

interface BlogPost {
  id: number;
  title: string;
  views: number;
  likes: number;
}

interface Props {
  posts: BlogPost[];
}

interface Emits {
  (e: 'view', postId: number): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const formatNumber = (num: number) => {
  if (num >= 10000) return (num / 10000).toFixed(1) + 'w';
  if (num >= 1000) return (num / 1000).toFixed(1) + 'k';
  return num.toString();
};
</script>

<template>
  <div class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl shadow-sm border border-gray-100/80 dark:border-slate-700/40 p-5">
    <div class="flex items-center gap-2 mb-4">
      <div class="p-1.5 bg-orange-100 dark:bg-orange-900/30 rounded-lg">
        <Flame class="w-4 h-4 text-orange-500 dark:text-orange-400" />
      </div>
      <h3 class="text-base font-bold text-gray-900 dark:text-white">热门文章</h3>
    </div>
    
    <div class="space-y-1">
      <div
        v-for="(post, index) in posts"
        :key="post.id"
        @click="emit('view', post.id)"
        class="group flex items-start gap-3 p-2.5 -mx-1 rounded-lg hover:bg-gray-50 dark:hover:bg-slate-700/40 transition-colors cursor-pointer"
      >
        <!-- 排名数字 -->
        <span :class="[
          'flex-shrink-0 w-5 text-sm font-bold leading-6',
          index === 0 ? 'text-orange-500' :
          index === 1 ? 'text-orange-400' :
          index === 2 ? 'text-orange-300' :
          'text-gray-300 dark:text-slate-600'
        ]">
          {{ index + 1 }}
        </span>
        
        <div class="flex-1 min-w-0">
          <h4 class="text-sm text-gray-700 dark:text-slate-300 group-hover:text-gray-900 dark:group-hover:text-white transition-colors line-clamp-2 leading-snug mb-1">
            {{ post.title }}
          </h4>
          <div class="flex items-center gap-2.5 text-xs text-gray-400 dark:text-slate-500">
            <span class="flex items-center gap-0.5">
              <Eye class="w-3 h-3" />
              {{ formatNumber(post.views) }}
            </span>
            <span class="flex items-center gap-0.5">
              <Heart class="w-3 h-3" />
              {{ formatNumber(post.likes) }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
