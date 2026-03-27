<script setup lang="ts">
import { TrendingUp, Eye, Heart, BookOpen } from 'lucide-vue-next';
import type { ArticleBriefVO } from '@/api/content/article';

interface Props {
  posts: ArticleBriefVO[];
}

interface Emits {
  (e: 'view', postId: number): void;
}

defineProps<Props>();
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
      <div class="p-1.5 theme-brand-surface rounded-lg">
        <TrendingUp class="w-4 h-4 theme-brand-text" />
      </div>
      <h3 class="text-base font-bold text-gray-900 dark:text-white">精选推荐</h3>
    </div>

    <div v-if="posts.length > 0" class="space-y-1.5">
      <div
        v-for="(post, index) in posts"
        :key="post.id"
        @click="emit('view', post.id)"
        class="group flex items-center gap-3 p-2.5 -mx-1 rounded-xl hover:bg-gray-50 dark:hover:bg-slate-700/40 transition-colors cursor-pointer"
      >
        <span :class="[
          'flex-shrink-0 w-5 text-sm font-bold leading-6',
          index === 0 ? 'text-orange-500' :
          index === 1 ? 'text-orange-400' :
          index === 2 ? 'text-orange-300' :
          'text-gray-300 dark:text-slate-600'
        ]">
          {{ index + 1 }}
        </span>

        <div class="flex-1 min-w-0 order-2">
          <h4 class="text-sm text-gray-700 dark:text-slate-300 group-hover:text-gray-900 dark:group-hover:text-white transition-colors line-clamp-2 leading-snug mb-1.5">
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

        <div class="order-3 flex-shrink-0 w-[72px] h-[54px] rounded-lg overflow-hidden bg-gradient-to-br from-slate-100 to-slate-200 dark:from-slate-700 dark:to-slate-800">
          <img
            v-if="post.cover"
            :src="post.cover"
            :alt="post.title"
            class="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
            loading="lazy"
          />
          <div v-else class="w-full h-full flex items-center justify-center text-slate-400 dark:text-slate-500">
            <BookOpen class="w-4 h-4" />
          </div>
        </div>
      </div>
    </div>

    <div v-else class="text-center py-10">
      <TrendingUp class="w-10 h-10 text-gray-200 dark:text-slate-600 mx-auto mb-3" />
      <p class="text-sm text-gray-400 dark:text-slate-500">暂无精选文章</p>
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


