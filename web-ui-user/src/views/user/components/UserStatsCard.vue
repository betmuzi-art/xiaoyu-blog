<script setup lang="ts">
import { Heart, MessageSquare, FileText, BookOpen, Library, Users as UsersIcon, TrendingUp } from 'lucide-vue-next';
import type { UserStats } from '@/api/user/user';
import { useSiteConfigStore } from '@/stores/siteConfig';

interface Props {
  stats: UserStats;
  formatNumber: (num: number) => string;
  onStatClick?: (type: string) => void;
  showClickable?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  showClickable: false
});

const emit = defineEmits<{
  statClick: [type: string];
}>();

const siteConfigStore = useSiteConfigStore();

const handleStatClick = (type: string) => {
  if (props.showClickable) {
    emit('statClick', type);
  }
};
</script>

<template>
  <div class="stats-card bg-white/80 dark:bg-slate-800/80 backdrop-blur-xl rounded-3xl shadow-2xl p-6 border border-white/20 dark:border-slate-700/50">
    <div :class="['grid gap-3', siteConfigStore.messageEnabled ? 'grid-cols-4' : 'grid-cols-3']">
      <!-- 发布数 -->
      <button 
        v-if="siteConfigStore.messageEnabled"
        @click="handleStatClick('posts')"
        :class="[
          'stat-item flex flex-col items-center gap-2 px-2 py-3 rounded-2xl transition-all duration-200',
          showClickable ? 'hover:bg-indigo-50 dark:hover:bg-indigo-900/20 active:scale-95 cursor-pointer' : 'cursor-default'
        ]"
      >
        <div class="w-10 h-10 bg-gradient-to-br from-indigo-500 to-purple-500 rounded-full flex items-center justify-center shadow-lg">
          <FileText class="w-5 h-5 text-white" />
        </div>
        <div class="text-center">
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.messageCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">留言</div>
        </div>
      </button>

      <!-- 点赞数 -->
      <button 
        @click="handleStatClick('likes')"
        :class="[
          'stat-item flex flex-col items-center gap-2 px-2 py-3 rounded-2xl transition-all duration-200',
          showClickable ? 'hover:bg-red-50 dark:hover:bg-red-900/20 active:scale-95 cursor-pointer' : 'cursor-default'
        ]"
      >
        <div class="w-10 h-10 bg-gradient-to-br from-red-500 to-pink-500 rounded-full flex items-center justify-center shadow-lg">
          <Heart class="w-5 h-5 text-white fill-current" />
        </div>
        <div class="text-center">
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.likeCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">获赞</div>
        </div>
      </button>

      <!-- 评论数 -->
      <div class="stat-item flex flex-col items-center gap-2 px-2 py-3">
        <div class="w-10 h-10 bg-gradient-to-br from-blue-500 to-cyan-500 rounded-full flex items-center justify-center shadow-lg">
          <MessageSquare class="w-5 h-5 text-white" />
        </div>
        <div class="text-center">
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.commentCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">评论</div>
        </div>
      </div>

      <!-- 文章数 -->
      <button 
        @click="handleStatClick('articles')"
        :class="[
          'stat-item flex flex-col items-center gap-2 px-2 py-3 rounded-2xl transition-all duration-200',
          showClickable ? 'hover:bg-green-50 dark:hover:bg-green-900/20 active:scale-95 cursor-pointer' : 'cursor-default'
        ]"
      >
        <div class="w-10 h-10 bg-gradient-to-br from-green-500 to-emerald-500 rounded-full flex items-center justify-center shadow-lg">
          <BookOpen class="w-5 h-5 text-white" />
        </div>
        <div class="text-center">
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.articleCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">文章</div>
        </div>
      </button>
    </div>

    <!-- 第二行统计 -->
    <div class="grid grid-cols-3 gap-3 mt-4 pt-4 border-t border-gray-200 dark:border-slate-700">
      <!-- 专栏数 -->
      <button 
        @click="handleStatClick('columns')"
        :class="[
          'stat-item flex flex-col items-center gap-2 px-2 py-3 rounded-2xl transition-all duration-200',
          showClickable ? 'hover:bg-purple-50 dark:hover:bg-purple-900/20 active:scale-95 cursor-pointer' : 'cursor-default'
        ]"
      >
        <div class="w-9 h-9 bg-gradient-to-br from-purple-500 to-pink-500 rounded-full flex items-center justify-center shadow-lg">
          <Library class="w-4 h-4 text-white" />
        </div>
        <div class="text-center">
          <div class="text-lg font-bold text-gray-900 dark:text-white">{{ stats.columnCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">专栏</div>
        </div>
      </button>

      <!-- 粉丝数 -->
      <div class="stat-item flex flex-col items-center gap-2 px-2 py-3">
        <div class="w-9 h-9 bg-gradient-to-br from-orange-500 to-red-500 rounded-full flex items-center justify-center shadow-lg">
          <UsersIcon class="w-4 h-4 text-white" />
        </div>
        <div class="text-center">
          <div class="text-lg font-bold text-gray-900 dark:text-white">{{ formatNumber(stats.followerCount) }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">粉丝</div>
        </div>
      </div>

      <!-- 关注数 -->
      <div class="stat-item flex flex-col items-center gap-2 px-2 py-3">
        <div class="w-9 h-9 bg-gradient-to-br from-cyan-500 to-blue-500 rounded-full flex items-center justify-center shadow-lg">
          <TrendingUp class="w-4 h-4 text-white" />
        </div>
        <div class="text-center">
          <div class="text-lg font-bold text-gray-900 dark:text-white">{{ formatNumber(stats.followingCount) }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">关注</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.stat-item {
  user-select: none;
}
</style>
