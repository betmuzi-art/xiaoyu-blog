<script setup lang="ts">
import { Eye, Heart, MessageSquare, Bookmark, Calendar } from 'lucide-vue-next';
import CategoryTag from '@/views/content/components/CategoryTag.vue';
import type { ArticleCategory } from '@/api/content/article-category';
import type { BlogArticle } from '@/composables/useUserBlog';

interface Props {
  article: BlogArticle;
  category?: ArticleCategory;
  formatNumber: (num: number) => string;
  formatDate: (date: string) => string;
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
    <div class="relative h-48 overflow-hidden bg-gradient-to-br from-gray-100 to-gray-200 dark:from-slate-700 dark:to-slate-800">
      <img 
        v-if="article.coverImage"
        :src="article.coverImage" 
        :alt="article.title"
        class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-110"
      />
    </div>
    
    <div class="p-5">
      <!-- 分类和日期 -->
      <div class="flex items-center justify-between mb-3">
        <CategoryTag
          v-if="category"
          :category="category"
          size="small"
          :show-icon="false"
        />
        <span v-else class="px-2 py-1 bg-indigo-100 dark:bg-indigo-900/40 text-indigo-700 dark:text-indigo-300 text-xs font-semibold rounded">
          {{ article.category }}
        </span>
        <div class="flex items-center gap-1 text-xs text-gray-400 dark:text-slate-500">
          <Calendar class="w-3 h-3" />
          {{ formatDate(article.publishDate).split(' ')[0] }}
        </div>
      </div>

      <!-- 标题 -->
      <h3 class="text-lg font-bold text-gray-900 dark:text-white mb-2 group-hover:text-indigo-600 dark:group-hover:text-indigo-400 transition-colors line-clamp-2 min-h-[3.5rem]">
        {{ article.title }}
      </h3>

      <!-- 摘要 -->
      <p class="text-sm text-gray-600 dark:text-slate-400 mb-3 line-clamp-2">
        {{ article.excerpt }}
      </p>

      <!-- 统计信息 -->
      <div class="flex items-center gap-4 text-xs text-gray-500 dark:text-slate-400 pt-3 border-t border-gray-100 dark:border-slate-700">
        <div class="flex items-center gap-1">
          <Eye class="w-3.5 h-3.5" />
          {{ formatNumber(article.views) }}
        </div>
        <div class="flex items-center gap-1">
          <Heart class="w-3.5 h-3.5" />
          {{ formatNumber(article.likes) }}
        </div>
        <div class="flex items-center gap-1">
          <Bookmark class="w-3.5 h-3.5" />
          {{ formatNumber(article.collections) }}
        </div>
        <div class="flex items-center gap-1">
          <MessageSquare class="w-3.5 h-3.5" />
          {{ article.comments }}
        </div>
      </div>
    </div>
  </div>
</template>
