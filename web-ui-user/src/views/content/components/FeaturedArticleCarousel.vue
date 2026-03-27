<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue';
import { Calendar, Clock, Tag, ChevronLeft, ChevronRight } from 'lucide-vue-next';
import CategoryTag from './CategoryTag.vue';
import AuthorLink from './AuthorLink.vue';
import type { ArticleCategory } from '@/api/content/article-category';
import type { ArticleBriefVO } from '@/api/content/article';

interface Props {
  posts: ArticleBriefVO[];
  categories: ArticleCategory[];
}

interface Emits {
  (e: 'view', postId: number): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const currentIndex = ref(0);
let carouselInterval: number | null = null;

const getCategoryById = (id: number): ArticleCategory | undefined => {
  return props.categories.find(cat => cat.id === id);
};

const formatDate = (dateStr: string) => {
  const date = new Date(dateStr);
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
};

const startCarousel = () => {
  carouselInterval = window.setInterval(() => {
    if (props.posts.length > 0) {
      currentIndex.value = (currentIndex.value + 1) % props.posts.length;
    }
  }, 5000);
};

const goTo = (index: number) => {
  currentIndex.value = index;
  if (carouselInterval !== null) {
    clearInterval(carouselInterval);
    startCarousel();
  }
};

const prev = () => {
  currentIndex.value = currentIndex.value === 0 
    ? props.posts.length - 1 
    : currentIndex.value - 1;
  if (carouselInterval !== null) {
    clearInterval(carouselInterval);
    startCarousel();
  }
};

const next = () => {
  currentIndex.value = (currentIndex.value + 1) % props.posts.length;
  if (carouselInterval !== null) {
    clearInterval(carouselInterval);
    startCarousel();
  }
};

onMounted(() => {
  startCarousel();
});

onUnmounted(() => {
  if (carouselInterval !== null) {
    clearInterval(carouselInterval);
  }
});
</script>

<template>
  <div v-if="posts.length > 0" class="relative group">
    <!-- 文章容器 -->
    <div class="overflow-hidden rounded-2xl">
      <div 
        class="flex transition-transform duration-500 ease-in-out"
        :style="{ transform: `translateX(-${currentIndex * 100}%)` }"
      >
        <div
          v-for="post in posts"
          :key="post.id"
          class="w-full flex-shrink-0"
        >
          <div
            @click="emit('view', post.id)"
            class="featured-card relative bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-2xl shadow-lg hover:shadow-2xl transition-all duration-300 overflow-hidden cursor-pointer border border-gray-100 dark:border-slate-700/50"
          >
            <!-- 渐变背景 -->
            <div class="absolute inset-0 bg-gradient-to-br from-indigo-500/10 to-purple-500/10 dark:from-indigo-500/20 dark:to-purple-500/20 opacity-0 hover:opacity-100 transition-opacity pointer-events-none"></div>
            
            <!-- 左右分栏布局 -->
            <div class="relative flex flex-col md:flex-row">
              <!-- 左侧内容 -->
              <div class="flex-1 p-6 md:p-8">
                <!-- 分类标签和精选标记 -->
                <div class="flex items-center gap-2 mb-4">
                  <CategoryTag
                    v-if="post.categoryId && getCategoryById(post.categoryId)"
                    :category="getCategoryById(post.categoryId)!"
                    size="medium"
                    :show-icon="true"
                  />
                  <span v-else-if="post.categoryName" class="px-3 py-1 bg-indigo-100 dark:bg-indigo-900/40 text-indigo-700 dark:text-indigo-300 text-sm font-semibold rounded-lg">
                    {{ post.categoryName }}
                  </span>
                  <span class="px-2 py-1 bg-orange-500 text-white text-xs font-bold rounded-lg">
                    精选
                  </span>
                </div>

                <!-- 标题 -->
                <h3 class="text-2xl font-bold text-gray-900 dark:text-white mb-3 hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors line-clamp-2">
                  {{ post.title }}
                </h3>

                <!-- 摘要 -->
                <p class="text-gray-600 dark:text-slate-400 mb-4 line-clamp-3">
                  {{ post.summary }}
                </p>

                <!-- 标签 -->
                <div class="flex flex-wrap gap-2 mb-6">
                  <span
                    v-for="tag in post.tags"
                    :key="tag.id"
                    class="inline-flex items-center gap-1 px-2 py-1 bg-gray-100 dark:bg-slate-700/60 text-gray-600 dark:text-slate-300 text-xs rounded-lg"
                  >
                    <Tag class="w-3 h-3" />
                    {{ tag.name }}
                  </span>
                </div>

                <!-- 底部信息 -->
                <div class="flex items-center justify-between pt-4 border-t border-gray-100 dark:border-slate-700">
                  <AuthorLink
                    :author-id="post.authorId"
                    :author-name="post.authorName"
                    :author-color="post.authorColor"
                    :author-avatar="post.authorAvatar"
                    size="md"
                    :show-name="true"
                  />
                  
                  <div class="flex items-center gap-3">
                    <div class="flex items-center gap-2 text-xs text-gray-500 dark:text-slate-400">
                      <Calendar class="w-3 h-3" />
                      {{ formatDate(post.createTime) }}
                    </div>
                    <div class="flex items-center gap-1 text-gray-500 dark:text-slate-400">
                      <Clock class="w-4 h-4" />
                      <span class="text-sm">{{ post.readTime }} 分钟</span>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 右侧图片 -->
              <div class="relative w-full md:w-80 h-64 md:h-auto flex-shrink-0 overflow-hidden bg-gradient-to-br from-indigo-100 to-purple-100 dark:from-indigo-900/30 dark:to-purple-900/30">
                <img 
                  v-if="post.cover"
                  :src="post.cover" 
                  :alt="post.title"
                  class="w-full h-full object-cover transition-transform duration-500 hover:scale-110"
                />
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 左右切换按钮 -->
    <button
      v-if="posts.length > 1"
      @click="prev"
      class="absolute left-4 top-1/2 -translate-y-1/2 w-10 h-10 bg-white/90 dark:bg-slate-800/90 backdrop-blur-sm rounded-full shadow-lg flex items-center justify-center text-gray-700 dark:text-slate-300 hover:bg-white dark:hover:bg-slate-700 transition-all opacity-0 group-hover:opacity-100 hover:scale-110"
    >
      <ChevronLeft class="w-5 h-5" />
    </button>
    <button
      v-if="posts.length > 1"
      @click="next"
      class="absolute right-4 top-1/2 -translate-y-1/2 w-10 h-10 bg-white/90 dark:bg-slate-800/90 backdrop-blur-sm rounded-full shadow-lg flex items-center justify-center text-gray-700 dark:text-slate-300 hover:bg-white dark:hover:bg-slate-700 transition-all opacity-0 group-hover:opacity-100 hover:scale-110"
    >
      <ChevronRight class="w-5 h-5" />
    </button>

    <!-- 指示器 -->
    <div v-if="posts.length > 1" class="flex justify-center gap-2 mt-4">
      <button
        v-for="(post, index) in posts"
        :key="`indicator-${post.id}`"
        @click="goTo(index)"
        :class="[
          'h-2 rounded-full transition-all',
          currentIndex === index 
            ? 'w-8 bg-indigo-600 dark:bg-indigo-400' 
            : 'w-2 bg-gray-300 dark:bg-slate-600 hover:bg-gray-400 dark:hover:bg-slate-500'
        ]"
      />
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

.line-clamp-3 {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.featured-card:hover {
  transform: translateY(-4px);
}
</style>
