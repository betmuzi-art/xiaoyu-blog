<script setup lang="ts">
import { Calendar, Eye, Heart, MessageCircle, Bookmark, Tag, BookOpen } from 'lucide-vue-next';
import CategoryTag from './CategoryTag.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import type { ArticleCategory } from '@/api/content/article-category';
import type { ArticleBriefVO } from '@/api/content/article';

interface Props {
  post: ArticleBriefVO;
  category?: ArticleCategory;
}

interface Emits {
  (e: 'click', postId: number): void;
  (e: 'author-click', authorId: number): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const formatDate = (dateStr: string) => {
  const date = new Date(dateStr);
  const now = new Date();
  const diff = now.getTime() - date.getTime();
  const minutes = Math.floor(diff / 60000);
  const hours = Math.floor(diff / 3600000);
  const days = Math.floor(diff / 86400000);

  if (minutes < 1) return '刚刚';
  if (minutes < 60) return `${minutes} 分钟前`;
  if (hours < 24) return `${hours} 小时前`;
  if (days < 7) return `${days} 天前`;
  return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' });
};

const formatNumber = (num: number) => {
  if (num >= 10000) return (num / 10000).toFixed(1) + 'w';
  if (num >= 1000) return (num / 1000).toFixed(1) + 'k';
  return num.toString();
};

const handleAuthorClick = (e: Event) => {
  e.stopPropagation();
  emit('author-click', props.post.authorId);
};
</script>

<template>
  <article
    @click="emit('click', post.id)"
    class="article-card group bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl sm:rounded-2xl shadow-sm hover:shadow-lg transition-all duration-300 overflow-hidden cursor-pointer border border-gray-100/80 dark:border-slate-700/40 hover:border-indigo-200 dark:hover:border-indigo-800/40"
  >
    <div class="flex">
      <!-- 封面图片 -->
      <div class="relative w-[8.75rem] aspect-[7/8] sm:w-52 md:w-60 sm:aspect-auto sm:h-auto flex-shrink-0 overflow-hidden bg-gradient-to-br from-gray-50 to-gray-100 dark:from-slate-700/50 dark:to-slate-800/50">
        <img
          v-if="post.cover"
          :src="post.cover"
          :alt="post.title"
          loading="lazy"
          class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
          @error="(e) => (e.target as HTMLImageElement).style.display = 'none'"
        />
        <div v-else class="w-full h-full flex items-center justify-center min-h-full">
          <BookOpen class="w-8 h-8 sm:w-10 sm:h-10 text-gray-200 dark:text-slate-600" />
        </div>
        <!-- 角标 -->
        <div v-if="post.status === 0" class="absolute top-2.5 left-2.5 sm:top-3 sm:left-3 flex items-center gap-1 px-2 py-0.5 sm:px-2.5 sm:py-1 bg-amber-500/90 text-white text-[11px] sm:text-xs font-semibold rounded-full shadow backdrop-blur-sm">
          ⏳ 待审核
        </div>
        <div v-if="post.isTop" class="absolute top-2.5 right-2.5 sm:top-3 sm:right-3 flex items-center gap-1 px-2 py-0.5 bg-orange-500/90 text-white text-[11px] sm:text-xs font-semibold rounded-full shadow backdrop-blur-sm">
          📌 置顶
        </div>
      </div>

      <!-- 内容区域 -->
      <div class="flex-1 min-w-0 p-3.5 sm:p-5 flex flex-col justify-between">
        <!-- 顶部：分类 + 时间 -->
        <div>
          <div class="flex flex-wrap items-center gap-1.5 sm:gap-2 mb-2 sm:mb-2.5">
            <CategoryTag
              v-if="category"
              :category="category"
              size="small"
              :show-icon="false"
            />
            <span v-else class="inline-flex items-center px-2 py-0.5 sm:px-2.5 bg-indigo-50 dark:bg-indigo-900/30 text-indigo-600 dark:text-indigo-300 text-[11px] sm:text-xs font-medium rounded-full">
              {{ post.categoryName }}
            </span>
            <span class="text-[11px] sm:text-xs text-gray-400 dark:text-slate-500">
              {{ formatDate(post.createTime) }}
            </span>
          </div>

          <!-- 标题 -->
          <h3 class="text-[0.95rem] sm:text-base md:text-lg font-bold text-gray-900 dark:text-white mb-1.5 sm:mb-2 group-hover:text-indigo-600 dark:group-hover:text-indigo-400 transition-colors line-clamp-2 leading-snug">
            {{ post.title }}
          </h3>

          <!-- 摘要（如果有的话） -->
          <p v-if="post.summary" class="text-[0.8125rem] sm:text-sm text-gray-500 dark:text-slate-400 line-clamp-2 mb-2.5 sm:mb-3 leading-relaxed">
            {{ post.summary }}
          </p>
        </div>

        <!-- 底部：作者 + 统计 -->
        <div class="flex flex-wrap items-center justify-between gap-2 mt-auto pt-2.5 sm:pt-3 border-t border-gray-50 dark:border-slate-700/40">
          <!-- 作者信息 -->
          <div class="flex items-center gap-2" @click="handleAuthorClick">
            <UserAvatar
              :avatar-url="post.authorAvatar"
              :nickname="post.authorName"
              :size="26"
              :color="post.authorColor"
              class="cursor-pointer hover:ring-2 hover:ring-indigo-300 dark:hover:ring-indigo-600 transition-all"
            />
            <span class="text-[13px] sm:text-sm text-gray-600 dark:text-slate-300 hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors cursor-pointer font-medium truncate max-w-[7rem] sm:max-w-none">
              {{ post.authorName }}
            </span>
          </div>

          <!-- 统计信息 -->
          <div class="flex items-center gap-2.5 sm:gap-3 text-[11px] sm:text-xs text-gray-400 dark:text-slate-500">
            <div class="flex items-center gap-1" :title="`${post.views} 次浏览`">
              <Eye class="w-3 h-3 sm:w-3.5 sm:h-3.5" />
              <span>{{ formatNumber(post.views) }}</span>
            </div>
            <div class="flex items-center gap-1" :title="`${post.likes} 次点赞`">
              <Heart class="w-3 h-3 sm:w-3.5 sm:h-3.5" />
              <span>{{ formatNumber(post.likes) }}</span>
            </div>
            <div class="flex items-center gap-1 hidden sm:flex" :title="`${post.comments} 条评论`">
              <MessageCircle class="w-3.5 h-3.5" />
              <span>{{ post.comments }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </article>
</template>

<style scoped>
.article-card {
  will-change: transform, box-shadow;
}

.article-card:hover {
  transform: translateY(-2px);
}

.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
