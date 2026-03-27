<script setup lang="ts">
import { computed } from 'vue';
import { BookOpen, Tag, Eye, ArrowRight } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import type { UserInfo } from '@/types';

interface Props {
  user?: UserInfo | null;
  articleCount?: number;
  categoryCount?: number;
  viewCount?: number;
  loading?: boolean;
}

interface Emits {
  (e: 'goToFriends'): void;
  (e: 'goToBlogSpace'): void;
}

const props = withDefaults(defineProps<Props>(), {
  articleCount: 0,
  categoryCount: 0,
  viewCount: 0,
  loading: false
});

const emit = defineEmits<Emits>();

const formatNumber = (num: number) => {
  if (num >= 10000) return (num / 10000).toFixed(1) + 'w';
  if (num >= 1000) return (num / 1000).toFixed(1) + 'k';
  return num.toString();
};

const formattedViewCount = computed(() => formatNumber(props.viewCount));
const displayName = computed(() => props.user?.nickname || '游客');
</script>

<template>
  <div class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl shadow-sm border border-gray-100/80 dark:border-slate-700/40 overflow-hidden">
    <!-- 加载状态 -->
    <div v-if="loading" class="p-5 space-y-4">
      <div class="flex items-center gap-3">
        <div class="w-12 h-12 rounded-full bg-gray-100 dark:bg-slate-700 animate-pulse"></div>
        <div class="flex-1 space-y-2">
          <div class="h-4 bg-gray-100 dark:bg-slate-700 rounded w-24 animate-pulse"></div>
          <div class="h-3 bg-gray-100 dark:bg-slate-700 rounded w-16 animate-pulse"></div>
        </div>
      </div>
      <div class="grid grid-cols-3 gap-3">
        <div class="h-14 bg-gray-50 dark:bg-slate-700/50 rounded-lg animate-pulse"></div>
        <div class="h-14 bg-gray-50 dark:bg-slate-700/50 rounded-lg animate-pulse"></div>
        <div class="h-14 bg-gray-50 dark:bg-slate-700/50 rounded-lg animate-pulse"></div>
      </div>
    </div>

    <!-- 实际内容 -->
    <template v-else>
      <div class="p-5">
        <!-- 用户信息 -->
        <div class="flex items-center gap-3 mb-4">
          <UserAvatar
            v-if="user"
            :user="user"
            :size="48"
            class="shadow-sm ring-2 ring-gray-100 dark:ring-slate-700 flex-shrink-0"
          />
          <div
            v-else
            class="w-12 h-12 rounded-full bg-gradient-to-br from-indigo-500 to-purple-500 flex items-center justify-center text-white text-lg font-bold shadow-sm flex-shrink-0"
          >
            {{ displayName.charAt(0) }}
          </div>
          <div class="flex-1 min-w-0">
            <h3 
              class="text-base font-bold text-gray-900 dark:text-white truncate cursor-pointer hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors"
              @click="emit('goToBlogSpace')"
            >
              {{ displayName }}
            </h3>
            <button
              @click="emit('goToBlogSpace')"
              class="text-xs text-gray-400 dark:text-slate-500 hover:text-indigo-500 dark:hover:text-indigo-400 transition-colors flex items-center gap-0.5"
            >
              查看我的博客
              <ArrowRight class="w-3 h-3" />
            </button>
          </div>
        </div>

        <!-- 统计信息 -->
        <div class="grid grid-cols-3 gap-2">
          <div class="text-center py-2.5 bg-gray-50 dark:bg-slate-700/30 rounded-lg">
            <p class="text-lg font-bold text-gray-900 dark:text-white leading-none mb-1">{{ articleCount }}</p>
            <p class="text-xs text-gray-400 dark:text-slate-500">文章</p>
          </div>
          <div class="text-center py-2.5 bg-gray-50 dark:bg-slate-700/30 rounded-lg">
            <p class="text-lg font-bold text-gray-900 dark:text-white leading-none mb-1">{{ categoryCount }}</p>
            <p class="text-xs text-gray-400 dark:text-slate-500">分类</p>
          </div>
          <div class="text-center py-2.5 bg-gray-50 dark:bg-slate-700/30 rounded-lg">
            <p class="text-lg font-bold text-gray-900 dark:text-white leading-none mb-1">{{ formattedViewCount }}</p>
            <p class="text-xs text-gray-400 dark:text-slate-500">访问</p>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>