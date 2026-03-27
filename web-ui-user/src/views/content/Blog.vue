<script setup lang="ts">
import { ref, computed, onMounted, type CSSProperties } from 'vue';
import { useRouter } from 'vue-router';
import { useUserStore } from '@/stores/user';
import { usePermission } from '@/composables/usePermission';
import { useSiteConfigStore } from '@/stores/siteConfig';
import { 
  BookOpen, Tag, Library, Hash, ChevronRight, ChevronDown, Search
} from 'lucide-vue-next';
import { ANIMATION_DELAYS } from '@/constants';
import TagSphere from '@/components/common/TagSphere.vue';
import PublishArticleModal from '@/components/modals/PublishArticleModal.vue';
import ColumnCard from '@/views/content/components/ColumnCard.vue';
import CheckInCard from '@/views/content/components/CheckInCard.vue';
import FeaturedSidebarArticles from '@/views/content/components/FeaturedSidebarArticles.vue';
import ArticleCard from '@/views/content/components/ArticleCard.vue';
import BlogSearchPublish from '@/views/content/components/BlogSearchPublish.vue';
import BlogUserCard from '@/views/content/components/BlogUserCard.vue';
import BlogHeroTyping from '@/views/content/components/BlogHeroTyping.vue';
import ScrollingAnnouncementBar from '@/views/content/components/ScrollingAnnouncementBar.vue';
import RecommendedArticles from '@/views/content/components/RecommendedArticles.vue';
import ArticleCardSkeleton from '@/components/common/ArticleCardSkeleton.vue';
import ColumnCardSkeleton from '@/views/content/components/ColumnCardSkeleton.vue';
import { getArticleCategories, type ArticleCategory } from '@/api/content/article-category';
import { getArticleList, getFeaturedArticles, type ArticleBriefVO } from '@/api/content/article';
import { getHotColumns, type PersonalColumnVO } from '@/api/content/column';
import { getHotTags, type TagVO } from '@/api/content/tag';
import { getUserStats, type UserStats } from '@/api/user/user';
import { extractApiData, getErrorStatus } from '@/utils/api-helper';
import { useToast } from '@/composables/useToast';
import type { ColumnVO } from '@/types';

const router = useRouter();
const userStore = useUserStore();
const { hasPermission } = usePermission();
const siteConfigStore = useSiteConfigStore();
const toast = useToast();

const shouldSilenceGuestLoadError = (error: unknown) => {
  const status = getErrorStatus(error);
  return !userStore.isLoggedIn && (status === 401 || status === 403);
};

// 文章分类数据
const articleCategories = ref<ArticleCategory[]>([]);

// 发布文章弹窗状态
const showPublishModal = ref(false);

// 加载状态
const pageReady = ref(false);  // 核心数据是否全部加载完成
const loading = ref(false);
const featuredLoading = ref(false);
const columnsLoading = ref(false);
const tagsLoading = ref(false);
const columnsCollapsed = ref(true);
const userStatsLoading = ref(false);

// 专栏数据
const columns = ref<PersonalColumnVO[]>([]);

// 标签数据
const tags = ref<TagVO[]>([]);

// 用户统计数据
const userStats = ref<UserStats>({
  messageCount: 0,
  likeCount: 0,
  commentCount: 0,
  articleCount: 0,
  columnCount: 0,
  followerCount: 0,
  followingCount: 0
});

// 文章列表数据
const blogPosts = ref<ArticleBriefVO[]>([]);

// 精选文章数据
const featuredArticles = ref<ArticleBriefVO[]>([]);

// 筛选
const selectedCategoryId = ref<number | null>(null);
const selectedTag = ref<string | null>(null);
const searchQuery = ref('');
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);
const latestArticlesRef = ref<HTMLElement | null>(null);

// 筛选后的文章
const filteredPosts = computed(() => {
  return blogPosts.value;
});

// 公告数据（从站点配置读取）
const announcements = computed(() => {
  const items = siteConfigStore.announcement
    .split(/\r?\n+/)
    .map((item) => item.trim())
    .filter(Boolean);

  if (items.length === 0) return [];

  return items.map((content, index) => ({
    id: index + 1,
    title: '📢 站点公告',
    content,
    date: new Date().toISOString().slice(0, 10)
  }));
});

// 推荐文章（从现有文章中选择浏览量最高的）
const recommendedPosts = computed(() => {
  return [...blogPosts.value]
    .sort((a, b) => b.views - a.views)
    .slice(0, 5);
});

const heroCategories = computed(() => {
  return [...articleCategories.value]
    .sort((a, b) => b.articleCount - a.articleCount)
    .slice(0, 5);
});

// 标签云（使用真实数据）
const tagCloud = computed(() => {
  return tags.value.map(tag => ({
    tag: tag.name,
    count: tag.articleCount
  }));
});

const heroTitle = computed(() => `${siteConfigStore.siteName} 博客`);

const heroSubtitle = computed(() => {
  return siteConfigStore.siteDescription || '记录灵感、分享见解、沉淀每一次成长';
});

const blogHeroVideoUrl = computed(() => siteConfigStore.blogHeroBackgroundVideo.trim());
const blogHeroHasVideoBackground = computed(() => {
  return siteConfigStore.blogHeroBackgroundMode === 'video' && Boolean(blogHeroVideoUrl.value);
});

const blogHeroStyle = computed<CSSProperties>(() => {
  const mode = siteConfigStore.blogHeroBackgroundMode;

  if (mode === 'image') {
    const image = siteConfigStore.blogHeroBackgroundImage.trim();
    if (!image) return {};

    const escapedImage = image.replace(/\\/g, '\\\\').replace(/"/g, '\\"');
    return {
      '--blog-hero-image': `url("${escapedImage}")`,
      '--blog-hero-overlay-opacity': String(siteConfigStore.blogHeroBackgroundOverlay),
    } as CSSProperties;
  }

  if (mode === 'video') {
    if (!blogHeroVideoUrl.value) return {};

    return {
      '--blog-hero-overlay-opacity': String(siteConfigStore.blogHeroBackgroundOverlay),
    } as CSSProperties;
  }

  if (mode === 'custom') {
    const customBackground = siteConfigStore.blogHeroBackgroundCss.trim();
    if (!customBackground) return {};

    return {
      '--blog-hero-custom-background': customBackground,
    } as CSSProperties;
  }

  return {};
});

const blogHeroClass = computed(() => ({
  'blog-hero--custom-image': siteConfigStore.blogHeroBackgroundMode === 'image' && Boolean(siteConfigStore.blogHeroBackgroundImage.trim()),
  'blog-hero--video': blogHeroHasVideoBackground.value,
  'blog-hero--custom-background': siteConfigStore.blogHeroBackgroundMode === 'custom' && Boolean(siteConfigStore.blogHeroBackgroundCss.trim())
}));
// 查看文章详情
const viewPost = (postId: number) => {
  router.push(`/blog/article/${postId}`);
};

// 查看作者主页
const viewAuthor = (authorId: number) => {
  router.push(`/user/${authorId}/blog`);
};

// 点击标签云中的标签
const selectTagFromCloud = (tag: string) => {
  // 再次点击同一标签则取消筛选
  if (selectedTag.value === tag) {
    selectedTag.value = null;
  } else {
    selectedTag.value = tag;
  }
  currentPage.value = 1;
  loadArticles();
  window.scrollTo({ top: 400, behavior: 'smooth' });
};

const scrollToContent = () => {
  if (latestArticlesRef.value) {
    const top = latestArticlesRef.value.getBoundingClientRect().top + window.scrollY - 88;
    window.scrollTo({ top: Math.max(top, 0), behavior: 'smooth' });
    return;
  }
  window.scrollTo({ top: 420, behavior: 'smooth' });
};

// 根据分类ID获取分类对象
const getCategoryById = (id: number | undefined): ArticleCategory | undefined => {
  if (!id) return undefined;
  return articleCategories.value.find(cat => cat.id === id);
};

// 加载文章分类
const loadArticleCategories = async () => {
  try {
    const res = await getArticleCategories();
    articleCategories.value = extractApiData(res);
  } catch (error) {
    console.error('加载文章分类失败:', error);
    if (!shouldSilenceGuestLoadError(error)) {
      toast.error('加载文章分类失败');
    }
  }
};

// 加载精选文章
const loadFeaturedArticles = async () => {
  featuredLoading.value = true;
  try {
    const res = await getFeaturedArticles(5);
    featuredArticles.value = extractApiData(res);
  } catch (error) {
    console.error('加载精选文章失败:', error);
  } finally {
    featuredLoading.value = false;
  }
};

// 加载文章列表
const loadArticles = async () => {
  loading.value = true;
  try {
    const params: any = {
      page: currentPage.value,
      size: pageSize.value,
      sortBy: 'latest'
    };
    
    if (selectedCategoryId.value) {
      params.categoryId = selectedCategoryId.value;
    }
    if (searchQuery.value) {
      params.keyword = searchQuery.value;
    }
    if (selectedTag.value) {
      params.tagName = selectedTag.value;
    }
    
    const res = await getArticleList(params);
    const data = extractApiData(res);
    
    blogPosts.value = data.records;
    total.value = Number(data.total);
  } catch (error) {
    console.error('加载文章列表失败:', error);
    if (!shouldSilenceGuestLoadError(error)) {
      toast.error('加载文章列表失败');
    }
  } finally {
    loading.value = false;
  }
};

// 分类过滤变化
const handleCategoryChange = (categoryId: number | null) => {
  selectedCategoryId.value = categoryId;
  selectedTag.value = null;  // 切换分类时清除标签筛选
  currentPage.value = 1;
  loadArticles();
  window.scrollTo({ top: 400, behavior: 'smooth' });
};

// 搜索处理
const handleSearch = (keyword: string) => {
  searchQuery.value = keyword;
  selectedTag.value = null;  // 搜索时清除标签筛选
  currentPage.value = 1;
  loadArticles();
  // 滚动到文章列表区域
  window.scrollTo({ top: 400, behavior: 'smooth' });
};

// 清除搜索
const handleSearchClear = () => {
  searchQuery.value = '';
  currentPage.value = 1;
  loadArticles();
};

const scrollToLatestArticles = () => {
  latestArticlesRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' });
};

// 发布文章
const handlePublish = () => {
  if (!hasPermission('article:publish')) {
    toast.warning('您没有发布文章的权限');
    return;
  }
  showPublishModal.value = true;
};

// 提交文章
const handleArticleSubmit = (data: any) => {
  showPublishModal.value = false;
};

// 查看专栏详情
const viewColumn = (columnId: number) => {
  router.push(`/blog/column/${columnId}`);
};

// 订阅/取消订阅专栏
// 订阅状态变更回调（ColumnCard 内部已处理 API 调用）
const handleSubscribeChange = (columnId: number, subscribed: boolean) => {
  // ColumnCard 已经更新了 column 对象的状态
};

// 处理签到
const handleCheckIn = () => {
  loadUserStats();
};

// 跳转到博客空间
const goToBlogSpace = () => {
  router.push(`/blog/space/${userStore.userInfo?.id || 1}`);
};

// 加载热门专栏
const loadHotColumns = async () => {
  columnsLoading.value = true;
  try {
    const res = await getHotColumns(4);
    columns.value = extractApiData(res);
  } catch (error) {
    console.error('加载热门专栏失败:', error);
  } finally {
    columnsLoading.value = false;
  }
};

// 加载热门标签
const loadHotTags = async () => {
  tagsLoading.value = true;
  try {
    const res = await getHotTags(30);
    tags.value = extractApiData(res);
  } catch (error) {
    console.error('加载热门标签失败:', error);
    if (!shouldSilenceGuestLoadError(error)) {
      toast.error('加载标签失败');
    }
  } finally {
    tagsLoading.value = false;
  }
};

// 加载用户统计数据
const loadUserStats = async () => {
  if (!userStore.isLoggedIn) return;
  
  userStatsLoading.value = true;
  try {
    const res = await getUserStats();
    userStats.value = extractApiData(res);
  } catch (error) {
    console.error('加载用户统计数据失败:', error);
  } finally {
    userStatsLoading.value = false;
  }
};

// 计算分类数量
const categoryCount = computed(() => articleCategories.value.length);

// 计算总访问量
const totalViews = computed(() => {
  return blogPosts.value.reduce((sum, post) => sum + post.views, 0);
});

const heroMetrics = computed(() => [
  { label: '文章', value: total.value || blogPosts.value.length, suffix: '篇' },
  { label: '分类', value: categoryCount.value, suffix: '类' },
  { label: '专栏', value: columns.value.length, suffix: '个' },
  { label: '阅读', value: totalViews.value, suffix: '次' }
]);

onMounted(async () => {
  // 核心数据统一加载，全部完成后一起渲染，避免模块参差不齐地蹦出来
  loading.value = true;
  featuredLoading.value = true;
  columnsLoading.value = true;

  await Promise.all([
    loadArticleCategories(),
    loadFeaturedArticles(),
    loadArticles(),
    loadHotColumns()
  ]);

  // 所有核心数据就绪，统一切换到内容态
  pageReady.value = true;

  // 次要数据后台静默加载，不影响页面渲染
  loadHotTags();
  loadUserStats();
});
</script>

<template>
  <div class="blog-page min-h-screen">
    <div class="blog-page__container max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-0 pb-6 lg:pb-8">
      
      <transition name="content-fade" mode="out-in">
      <!-- ========== 整体骨架屏：核心数据加载中 ========== -->
      <div v-if="!pageReady" key="page-skeleton" class="blog-page-skeleton">
        <section class="mb-6 blog-page-skeleton__hero">
          <div class="relative overflow-hidden rounded-3xl border border-white/70 dark:border-slate-700/40 bg-white/78 dark:bg-slate-800/55 backdrop-blur-xl shadow-[0_28px_80px_-48px_rgba(99,102,241,0.45)] p-6 lg:p-7">
            <div class="space-y-4">
              <div class="h-6 w-28 bg-gray-200 dark:bg-slate-700 rounded-lg animate-pulse"></div>
              <div class="h-10 w-2/3 bg-gray-100 dark:bg-slate-700/60 rounded-2xl animate-pulse"></div>
              <div class="h-4 w-5/6 bg-gray-100 dark:bg-slate-700/50 rounded-lg animate-pulse"></div>
              <div class="grid grid-cols-2 lg:grid-cols-4 gap-3 pt-2">
                <div v-for="i in 4" :key="i" class="h-24 rounded-2xl bg-gray-50 dark:bg-slate-700/40 animate-pulse"></div>
              </div>
            </div>
          </div>
        </section>

        <div class="flex gap-7">
          <div class="flex-1 min-w-0">
            <!-- 热门专栏骨架 -->
            <section class="mb-8">
              <div class="flex items-center justify-between mb-4">
                <div class="flex items-center gap-2.5">
                  <div class="p-1.5 theme-brand-surface rounded-lg">
                    <Library class="w-5 h-5 theme-brand-text" />
                  </div>
                  <h2 class="text-lg font-bold text-gray-900 dark:text-white">热门专栏</h2>
                </div>
              </div>
              <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                <ColumnCardSkeleton v-for="i in 4" :key="i" />
              </div>
            </section>

            <!-- 文章列表骨架 -->
            <section>
              <div class="flex items-center justify-between mb-4">
                <h2 class="text-lg font-bold text-gray-900 dark:text-white">最新文章</h2>
              </div>
              <div class="space-y-4">
                <ArticleCardSkeleton v-for="i in 5" :key="i" />
              </div>
            </section>
          </div>

          <!-- 右侧边栏骨架 -->
          <aside class="hidden lg:block w-80 flex-shrink-0">
            <div class="space-y-5">
              <div v-for="i in 3" :key="i" class="bg-white dark:bg-slate-800/60 rounded-xl border border-gray-100 dark:border-slate-700/50 p-5">
                <div class="h-4 w-24 bg-gray-200 dark:bg-slate-700 rounded mb-4 animate-pulse"></div>
                <div class="space-y-3">
                  <div class="h-3 bg-gray-100 dark:bg-slate-700/50 rounded animate-pulse"></div>
                  <div class="h-3 bg-gray-100 dark:bg-slate-700/50 rounded w-3/4 animate-pulse"></div>
                </div>
              </div>
            </div>
          </aside>
        </div>
      </div>

      <!-- ========== 实际内容：核心数据加载完成 ========== -->
      <div v-else key="page-content">
      <section class="blog-hero-section mb-8 animate-slide-down">
        <div class="blog-hero" :class="blogHeroClass" :style="blogHeroStyle">
          <video
            v-if="blogHeroHasVideoBackground"
            class="blog-hero__video"
            :src="blogHeroVideoUrl"
            autoplay
            muted
            loop
            playsinline
            preload="metadata"
            disablepictureinpicture
            disableremoteplayback
            controlslist="nodownload noplaybackrate nofullscreen"
            x-webkit-airplay="deny"
          ></video>
          <div class="blog-hero__backdrop"></div>
          <div class="blog-hero__backdrop blog-hero__backdrop--secondary"></div>

          <div class="blog-hero__grid">
            <div class="blog-hero__content">
              <div class="blog-hero__eyebrow">
                <BookOpen class="w-4 h-4" />
                博客导览
              </div>

              <BlogHeroTyping
                tag="h1"
                variant="title"
                :text="siteConfigStore.blogHeroTypingText"
                :enabled="siteConfigStore.blogHeroTypingEnabled"
              />
              <p class="blog-hero__description">
                {{ siteConfigStore.siteDescription }}
                <span>从精选推荐开始，也可以直接按分类、标签或关键词继续探索。</span>
              </p>

            </div>

            <div class="blog-hero__aside">
              <div class="blog-hero__stats">
                <div class="blog-hero__stats-head">
                  <div class="blog-hero__stats-title">数据概览</div>
                </div>
                <div class="blog-hero__stats-grid">
                  <div class="blog-hero__stat">
                    <div class="blog-hero__stat-label">当前文章</div>
                    <div class="blog-hero__stat-value">{{ total }}</div>
                  </div>
                  <div class="blog-hero__stat">
                    <div class="blog-hero__stat-label">精选推荐</div>
                    <div class="blog-hero__stat-value">{{ featuredArticles.length }}</div>
                  </div>
                  <div class="blog-hero__stat">
                    <div class="blog-hero__stat-label">分类覆盖</div>
                    <div class="blog-hero__stat-value">{{ categoryCount }}</div>
                  </div>
                  <div class="blog-hero__stat">
                    <div class="blog-hero__stat-label">热门专栏</div>
                    <div class="blog-hero__stat-value">{{ columns.length }}</div>
                  </div>
                </div>
              </div>

              <div class="blog-hero__categories">
                <div class="blog-hero__categories-head">
                  <div class="blog-hero__categories-title">
                    <Hash class="w-4 h-4" />
                    热门分类
                  </div>
                  <button
                    @click="handleCategoryChange(null)"
                    class="blog-hero__categories-link"
                  >
                    查看全部
                  </button>
                </div>

                <div class="blog-hero__categories-list">
                  <button
                    v-for="category in heroCategories"
                    :key="category.id"
                    @click="handleCategoryChange(category.id)"
                    :class="[
                      'blog-hero__category-chip',
                      selectedCategoryId === category.id
                        ? 'blog-hero__category-chip--active'
                        : 'blog-hero__category-chip--idle'
                    ]"
                  >
                    <span>{{ category.name }}</span>
                    <span
                      :class="[
                        'blog-hero__category-count',
                        selectedCategoryId === category.id
                          ? 'blog-hero__category-count--active'
                          : 'blog-hero__category-count--idle'
                      ]"
                    >
                      {{ category.articleCount }}
                    </span>
                  </button>
                  <span
                    v-if="heroCategories.length === 0"
                    class="blog-hero__category-empty"
                  >
                    分类数据加载后会展示在这里
                  </span>
                </div>
              </div>

            </div>
          </div>


          <svg
            class="blog-hero__waves"
            xmlns="http://www.w3.org/2000/svg"
            viewBox="0 24 150 28"
            preserveAspectRatio="none"
            shape-rendering="auto"
            aria-hidden="true"
          >
            <defs>
              <path id="blog-gentle-wave" d="M-160 44c30 0 58-18 88-18s58 18 88 18 58-18 88-18 58 18 88 18 v44h-352z" />
            </defs>
            <g class="blog-hero__parallax">
              <use href="#blog-gentle-wave" x="48" y="0" class="blog-hero__wave blog-hero__wave--1" />
              <use href="#blog-gentle-wave" x="48" y="3" class="blog-hero__wave blog-hero__wave--2" />
              <use href="#blog-gentle-wave" x="48" y="5" class="blog-hero__wave blog-hero__wave--3" />
              <use href="#blog-gentle-wave" x="48" y="7" class="blog-hero__wave blog-hero__wave--4" />
            </g>
          </svg>
        </div>
      </section>

      <div class="blog-content-shell blog-wave-lift">
        <div
          v-if="announcements.length > 0"
          class="blog-content-shell__top animate-slide-down"
          style="animation-delay: 0.03s"
        >
          <ScrollingAnnouncementBar :announcements="announcements" />
        </div>

        <div class="blog-main-layout">
          <div class="blog-main-column">
            <!-- 热门专栏（可折叠，默认简约模式） -->
            <section class="mb-8 animate-slide-down blog-content-section" style="animation-delay: 0.09s">
              <div class="flex items-center justify-between mb-4">
                <button
                  @click="columnsCollapsed = !columnsCollapsed"
                  class="flex items-center gap-2.5 group"
                >
                  <div class="p-1.5 theme-brand-surface rounded-lg">
                    <Library class="w-5 h-5 theme-brand-text" />
                  </div>
                  <h2 class="text-lg font-bold text-gray-900 dark:text-white">热门专栏</h2>
                  <ChevronDown
                    class="w-4 h-4 text-gray-400 dark:text-slate-500 transition-transform duration-300"
                    :class="{ 'rotate-180': !columnsCollapsed }"
                  />
                </button>
                <button 
                  @click="router.push('/blog/columns')"
                  class="group flex items-center gap-1.5 text-sm text-gray-500 dark:text-slate-400 theme-brand-text-hover transition-colors"
                >
                  <span>查看全部</span>
                  <ChevronRight class="w-4 h-4 transition-transform group-hover:translate-x-0.5" />
                </button>
              </div>

              <!-- 简约预览：折叠时显示 -->
              <div
                v-if="columnsCollapsed && columns.length > 0"
                @click="columnsCollapsed = false"
                class="flex items-center gap-3 px-4 py-3 bg-white dark:bg-slate-800/60 rounded-xl border border-gray-100 dark:border-slate-700/50 cursor-pointer hover:shadow-md transition-all group"
              >
                <div class="flex items-center -space-x-2">
                  <template v-for="(col, i) in columns.slice(0, 4)" :key="col.id">
                    <div
                      class="w-8 h-8 rounded-lg overflow-hidden border-2 border-white dark:border-slate-800 flex-shrink-0 bg-gradient-to-br from-rose-100 to-pink-100 dark:from-rose-900/30 dark:to-pink-900/30"
                      :style="{ zIndex: 4 - i }"
                    >
                      <img v-if="col.cover" :src="col.cover" :alt="col.name" class="w-full h-full object-cover" />
                    </div>
                  </template>
                </div>
                <div class="flex-1 min-w-0 flex items-center gap-2 overflow-hidden">
                  <span
                    v-for="(col, i) in columns.slice(0, 4)"
                    :key="col.id"
                    class="text-sm text-gray-600 dark:text-slate-400 truncate flex-shrink-0"
                  >
                    {{ col.name }}<span v-if="i < Math.min(columns.length, 4) - 1" class="text-gray-300 dark:text-slate-600 ml-2">·</span>
                  </span>
                </div>
                <span class="text-xs text-gray-400 dark:text-slate-500 flex-shrink-0 group-hover:text-indigo-500 transition-colors">展开</span>
              </div>

              <!-- 完整卡片：展开时显示 -->
              <transition
                enter-active-class="transition-all duration-300 ease-out"
                leave-active-class="transition-all duration-200 ease-in"
                enter-from-class="opacity-0 max-h-0 overflow-hidden"
                enter-to-class="opacity-100 max-h-[600px] overflow-hidden"
                leave-from-class="opacity-100 max-h-[600px] overflow-hidden"
                leave-to-class="opacity-0 max-h-0 overflow-hidden"
              >
                <div v-show="!columnsCollapsed">
                  <div v-if="columns.length > 0" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                    <ColumnCard
                      v-for="(column, index) in columns"
                      :key="column.id"
                      :column="column"
                      @click="viewColumn"
                      @subscribe-change="handleSubscribeChange"
                      class="animate-list-item"
                      :style="{ animationDelay: `${index * ANIMATION_DELAYS.LIST_ITEM_STAGGER}ms` }"
                    />
                  </div>
                  <div v-else class="text-center py-10 bg-white dark:bg-slate-800/60 rounded-xl border border-gray-100 dark:border-slate-700/50">
                    <Library class="w-10 h-10 text-gray-200 dark:text-slate-600 mx-auto mb-2" />
                    <p class="text-gray-400 dark:text-slate-500 text-sm">暂无热门专栏</p>
                  </div>
                </div>
              </transition>
            </section>

            <!-- 分类筛选 + 文章列表 -->
            <section ref="latestArticlesRef" class="animate-slide-down blog-content-section" style="animation-delay: 0.12s">
              <!-- 分类筛选栏 -->
              <div class="sticky top-0 z-10 -mx-4 mb-5 px-4 py-3 rounded-2xl bg-white/60 dark:bg-slate-900/55 backdrop-blur-xl border border-white/70 dark:border-slate-700/35 shadow-[0_18px_50px_-36px_rgba(15,23,42,0.42)]">
                <div class="flex items-center gap-3 overflow-x-auto scrollbar-hide pb-1">
                  <button
                    @click="handleCategoryChange(null)"
                    :class="[
                      'flex-shrink-0 px-4 py-1.5 rounded-full text-sm font-medium transition-all duration-200',
                      !selectedCategoryId
                        ? 'theme-brand-bg text-white shadow-sm'
                        : 'text-gray-500 dark:text-slate-400 hover:text-gray-900 dark:hover:text-white hover:bg-gray-100 dark:hover:bg-slate-800'
                    ]"
                  >
                    全部
                  </button>
                  
                  <button
                    v-for="category in articleCategories"
                    :key="category.id"
                    @click="handleCategoryChange(category.id)"
                    :class="[
                      'flex-shrink-0 px-4 py-1.5 rounded-full text-sm font-medium transition-all duration-200',
                      selectedCategoryId === category.id
                        ? 'theme-brand-bg text-white shadow-sm'
                        : 'text-gray-500 dark:text-slate-400 hover:text-gray-900 dark:hover:text-white hover:bg-gray-100 dark:hover:bg-slate-800'
                    ]"
                  >
                    {{ category.name }}
                    <span class="ml-1 opacity-70">{{ category.articleCount }}</span>
                  </button>
                </div>
              </div>

              <!-- 文章列表头部 -->
              <div class="flex items-center justify-between mb-5">
                <div class="flex items-center gap-3">
                  <div class="p-1.5 theme-brand-surface rounded-lg">
                    <BookOpen class="w-5 h-5 theme-brand-text" />
                  </div>
                  <div>
                    <h2 class="text-lg font-bold text-gray-900 dark:text-white">
                      {{ selectedCategoryId ? getCategoryById(selectedCategoryId)?.name || '分类文章' : selectedTag ? `标签：${selectedTag}` : '最新文章' }}
                    </h2>
                    <p class="text-sm text-gray-500 dark:text-slate-400 mt-0.5">
                      共 {{ total }} 篇文章
                    </p>
                  </div>
                </div>
              </div>

              <!-- 文章列表 -->
              <transition mode="out-in">
                <!-- 加载状态 -->
                <div v-if="loading" key="articles-loading" class="space-y-4">
                  <ArticleCardSkeleton v-for="i in 3" :key="i" />
                </div>

                <!-- 实际内容 -->
                <div v-else-if="filteredPosts.length > 0" key="articles-content" class="space-y-4">
                  <transition-group name="list" appear>
                    <div
                      v-for="(post, index) in filteredPosts"
                      :key="`article-${post.id}`"
                      :style="{ transitionDelay: `${index * ANIMATION_DELAYS.LIST_ITEM_STAGGER}ms` }"
                    >
                      <ArticleCard
                        :post="post"
                        :category="getCategoryById(post.categoryId)"
                        @click="viewPost"
                        @author-click="viewAuthor"
                      />
                    </div>
                  </transition-group>
                </div>

                <!-- 空状态 -->
                <div v-else key="articles-empty" class="text-center py-20">
                  <div class="inline-flex items-center justify-center w-16 h-16 bg-gray-100 dark:bg-slate-800 rounded-2xl mb-4">
                    <BookOpen class="w-8 h-8 text-gray-300 dark:text-slate-600" />
                  </div>
                  <h3 class="text-lg font-semibold text-gray-900 dark:text-white mb-1">未找到相关文章</h3>
                  <p class="text-sm text-gray-400 dark:text-slate-500">
                    {{ searchQuery ? `没有找到包含"${searchQuery}"的文章` : selectedTag ? `标签"${selectedTag}"下暂无文章` : '换个分类或关键词试试' }}
                  </p>
                  <button
                    v-if="searchQuery || selectedTag"
                    @click="searchQuery = ''; selectedTag = null; currentPage = 1; loadArticles()"
                    class="mt-4 px-4 py-2 text-sm text-indigo-600 dark:text-indigo-400 hover:bg-indigo-50 dark:hover:bg-indigo-900/20 rounded-lg transition-colors"
                  >
                    清除筛选条件
                  </button>
                </div>
              </transition>
              
              <!-- 分页 -->
              <div v-if="!loading && total > pageSize" class="flex justify-center mt-8 pb-4">
                <el-pagination
                  v-model:current-page="currentPage"
                  :page-size="pageSize"
                  :total="total"
                  layout="prev, pager, next"
                  @current-change="loadArticles"
                />
              </div>
            </section>
          </div>

          <!-- 左侧边栏 -->
          <aside class="blog-sidebar hidden lg:block animate-slide-down" style="animation-delay: 0.08s">
            <div class="blog-sidebar__inner">
              <!-- 个人信息卡片 -->
              <BlogUserCard
                :user="userStore.userInfo"
                :article-count="userStats.articleCount"
                :category-count="categoryCount"
                :view-count="totalViews"
                :loading="userStatsLoading"
                @go-to-blog-space="goToBlogSpace"
                @go-to-friends="() => {}"
              />

              <FeaturedSidebarArticles
                :posts="featuredArticles"
                @view="viewPost"
              />

              <!-- 搜索和发布 -->
              <BlogSearchPublish
                v-model:search-query="searchQuery"
                @search="handleSearch"
                @clear="handleSearchClear"
                @publish="handlePublish"
              />
              
              <!-- 签到卡片 -->
              <CheckInCard @check-in="handleCheckIn" />

              <!-- 推荐文章 -->
              <RecommendedArticles
                :posts="recommendedPosts"
                @view="viewPost"
              />

              <!-- 标签云 -->
              <div class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl shadow-sm border border-gray-100/80 dark:border-slate-700/40 p-5">
                <div class="flex items-center gap-2 mb-4">
                  <div class="p-1.5 bg-purple-100 dark:bg-purple-900/30 rounded-lg">
                    <Hash class="w-4 h-4 text-purple-600 dark:text-purple-400" />
                  </div>
                  <h3 class="text-base font-bold text-gray-900 dark:text-white">标签云</h3>
                </div>
                
                <div v-if="tagsLoading" class="flex items-center justify-center py-12">
                  <div class="animate-spin rounded-full h-7 w-7 border-2 border-purple-200 border-t-purple-600"></div>
                </div>
                
                <TagSphere 
                  v-else-if="tagCloud.length > 0"
                  :tags="tagCloud" 
                  :selected-tag="selectedTag || undefined"
                  :radius="110"
                  @select="selectTagFromCloud"
                />
                
                <div v-else class="text-center py-10">
                  <Hash class="w-8 h-8 text-gray-200 dark:text-slate-600 mx-auto mb-2" />
                  <p class="text-sm text-gray-400 dark:text-slate-500">暂无标签数据</p>
                </div>
              </div>
            </div>
          </aside>
        </div>
      </div>

      </div><!-- page-content -->
      </transition><!-- 整体骨架/内容切换 -->

    </div>
    
    <!-- 发布文章弹窗 -->
    <PublishArticleModal
      v-model="showPublishModal"
      @close="showPublishModal = false"
      @submit="handleArticleSubmit"
    />
  </div>
</template>

<style scoped>
/* 内容切换过渡动画（骨架屏 → 实际内容） */
.content-fade-enter-active,
.content-fade-leave-active {
  transition: opacity 0.3s ease, transform 0.3s ease;
}
.content-fade-enter-from {
  opacity: 0;
  transform: translateY(12px);
}
.content-fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

/* 列表项交错入场动画 */
.list-enter-active {
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
.list-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.list-enter-from {
  opacity: 0;
  transform: translateY(20px) scale(0.97);
}
.list-leave-to {
  opacity: 0;
  transform: scale(0.97);
}
.list-move {
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

/* 专栏卡片入场动画 */
.animate-list-item {
  opacity: 0;
  animation: list-item-in 0.4s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}
@keyframes list-item-in {
  from {
    opacity: 0;
    transform: translateY(16px) scale(0.97);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* 区块入场动画 */
@keyframes slide-down {
  from {
    opacity: 0;
    transform: translateY(-16px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-slide-down {
  opacity: 0;
  animation: slide-down 0.4s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}

.blog-hero-glass {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.14), rgba(255, 255, 255, 0.06));
  backdrop-filter: blur(18px);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08);
}

.blog-hero-panel {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.1), rgba(255, 255, 255, 0.03));
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.blog-hero-grid {
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.05) 1px, transparent 1px);
  background-size: 40px 40px;
  mask-image: linear-gradient(180deg, rgba(0, 0, 0, 0.7) 0%, rgba(0, 0, 0, 0.35) 56%, transparent 100%);
}

.blog-hero-orb {
  position: absolute;
  border-radius: 9999px;
  filter: blur(12px);
  opacity: 0.8;
  pointer-events: none;
  animation: blog-hero-float 12s ease-in-out infinite;
}

.blog-hero-orb-primary {
  top: 80px;
  right: 18%;
  width: 272px;
  height: 272px;
  background: rgba(244, 63, 94, 0.24);
}

.blog-hero-orb-secondary {
  left: 10%;
  bottom: 96px;
  width: 224px;
  height: 224px;
  background: rgba(59, 130, 246, 0.2);
  animation-delay: -4s;
}

.blog-hero-orb-accent {
  top: 34%;
  left: 48%;
  width: 176px;
  height: 176px;
  background: rgba(168, 85, 247, 0.18);
  animation-delay: -8s;
}

@keyframes blog-hero-float {
  0%,
  100% {
    transform: translate3d(0, 0, 0);
  }
  50% {
    transform: translate3d(0, -18px, 0) scale(1.04);
  }
}

@media (max-width: 1024px) {
  .blog-hero-orb-primary {
    right: -48px;
    width: 208px;
    height: 208px;
  }

  .blog-hero-orb-secondary {
    left: -32px;
    bottom: 72px;
    width: 176px;
    height: 176px;
  }

  .blog-hero-orb-accent {
    left: 56%;
    width: 144px;
    height: 144px;
  }
}

/* 隐藏分类筛选栏的横向滚动条 */
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}

.blog-page {
  --blog-content-base: #f8fafc;
  --blog-wave-base: var(--blog-content-base);
  overflow-x: hidden;
  --blog-wave-fill-1: rgba(255, 255, 255, 0.72);
  --blog-wave-fill-2: rgba(255, 255, 255, 0.5);
  --blog-wave-fill-3: rgba(255, 255, 255, 0.28);
  background:
    radial-gradient(circle at 14% 4%, rgba(var(--theme-color-rgb), 0.14), transparent 24%),
    radial-gradient(circle at 86% 12%, rgba(var(--theme-color-rgb), 0.08), transparent 20%),
    linear-gradient(180deg, rgba(248, 250, 252, 0.98) 0%, rgba(248, 250, 252, 0.9) 300px, var(--blog-content-base) 620px);
}

.dark .blog-page {
  --blog-content-base: #0b1220;
  --blog-wave-base: var(--blog-content-base);
  --blog-wave-fill-1: rgba(30, 41, 59, 0.78);
  --blog-wave-fill-2: rgba(30, 41, 59, 0.58);
  --blog-wave-fill-3: rgba(30, 41, 59, 0.38);
  background:
    radial-gradient(circle at 14% 4%, rgba(var(--theme-color-rgb), 0.22), transparent 26%),
    radial-gradient(circle at 86% 12%, rgba(var(--theme-color-rgb), 0.12), transparent 22%),
    linear-gradient(180deg, rgba(2, 6, 23, 0.96) 0%, rgba(8, 15, 30, 0.94) 340px, var(--blog-content-base) 620px);
}

.blog-page__container {
  position: relative;
  z-index: 1;
  padding-top: 0 !important;
}

.blog-content-shell {
  position: relative;
  z-index: 2;
}

.blog-page-skeleton__hero {
  padding-top: calc(var(--site-header-height, 4rem) + 18px);
}

.blog-content-shell__top {
  margin-bottom: 24px;
}

.blog-main-layout {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 28px;
  align-items: start;
}

.blog-main-column,
.blog-sidebar {
  min-width: 0;
}

.blog-sidebar {
  order: -1;
}

.blog-sidebar__inner {
  position: sticky;
  top: 16px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}


.blog-content-section {
  scroll-margin-top: 88px;
}

.blog-hero-section {
  position: relative;
  margin-left: calc(50% - 50vw);
  margin-right: calc(50% - 50vw);
  margin-top: 0;
}

.blog-hero {
  --blog-hero-image: none;
  --blog-hero-custom-background: none;
  --blog-hero-overlay-opacity: 0.32;
  position: relative;
  overflow: hidden;
  border-radius: 0;
  min-height: 520px;
  padding: calc(34px + var(--site-header-height, 4rem)) 0 96px;
  color: #fff;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.08), rgba(255, 255, 255, 0.02)),
    radial-gradient(circle at 18% 20%, rgba(255, 255, 255, 0.16), transparent 26%),
    linear-gradient(135deg,
      color-mix(in srgb, var(--theme-color-gradient-start) 90%, white) 0%,
      var(--theme-color) 52%,
      color-mix(in srgb, var(--theme-color-gradient-end) 84%, black) 100%);
  border: none;
  box-shadow: none;
}

.dark .blog-hero {
  background:
    linear-gradient(135deg, rgba(2, 6, 23, 0.52), rgba(15, 23, 42, 0.32)),
    radial-gradient(circle at 20% 18%, rgba(var(--theme-color-rgb), 0.22), transparent 28%),
    linear-gradient(135deg,
      color-mix(in srgb, var(--theme-color-gradient-start) 76%, black) 0%,
      color-mix(in srgb, var(--theme-color) 82%, black) 52%,
      color-mix(in srgb, var(--theme-color-gradient-end) 74%, black) 100%);
  border-color: transparent;
  box-shadow: none;
}

.blog-hero--custom-image {
  background:
    linear-gradient(135deg,
      rgba(var(--theme-color-rgb), var(--blog-hero-overlay-opacity, 0.32)) 0%,
      rgba(15, 23, 42, calc(var(--blog-hero-overlay-opacity, 0.32) + 0.08)) 100%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.08), rgba(255, 255, 255, 0.02)),
    var(--blog-hero-image),
    radial-gradient(circle at 18% 20%, rgba(255, 255, 255, 0.16), transparent 26%),
    linear-gradient(135deg,
      color-mix(in srgb, var(--theme-color-gradient-start) 88%, white) 0%,
      var(--theme-color) 52%,
      color-mix(in srgb, var(--theme-color-gradient-end) 80%, black) 100%);
  background-position: center, center, center, center, center;
  background-size: auto, auto, cover, auto, auto;
  background-repeat: no-repeat;
}

.dark .blog-hero--custom-image {
  background:
    linear-gradient(135deg,
      rgba(2, 6, 23, calc(var(--blog-hero-overlay-opacity, 0.32) + 0.22)) 0%,
      rgba(15, 23, 42, calc(var(--blog-hero-overlay-opacity, 0.32) + 0.3)) 100%),
    linear-gradient(180deg,
      rgba(var(--theme-color-rgb), calc(var(--blog-hero-overlay-opacity, 0.32) * 0.92)),
      rgba(2, 6, 23, 0.18)),
    var(--blog-hero-image),
    radial-gradient(circle at 20% 18%, rgba(var(--theme-color-rgb), 0.22), transparent 28%),
    linear-gradient(135deg,
      color-mix(in srgb, var(--theme-color-gradient-start) 74%, black) 0%,
      color-mix(in srgb, var(--theme-color) 80%, black) 52%,
      color-mix(in srgb, var(--theme-color-gradient-end) 72%, black) 100%);
  background-position: center, center, center, center, center;
  background-size: auto, auto, cover, auto, auto;
  background-repeat: no-repeat;
}

.blog-hero--custom-background {
  background: var(--blog-hero-custom-background);
}

.dark .blog-hero--custom-background {
  background: var(--blog-hero-custom-background);
}

.blog-hero--video {
  background:
    linear-gradient(135deg,
      rgba(var(--theme-color-rgb), calc(var(--blog-hero-overlay-opacity, 0.32) + 0.12)) 0%,
      rgba(15, 23, 42, calc(var(--blog-hero-overlay-opacity, 0.32) + 0.22)) 100%),
    linear-gradient(135deg,
      color-mix(in srgb, var(--theme-color-gradient-start) 88%, white) 0%,
      var(--theme-color) 52%,
      color-mix(in srgb, var(--theme-color-gradient-end) 80%, black) 100%);
}

.dark .blog-hero--video {
  background:
    linear-gradient(135deg,
      rgba(2, 6, 23, calc(var(--blog-hero-overlay-opacity, 0.32) + 0.26)) 0%,
      rgba(15, 23, 42, calc(var(--blog-hero-overlay-opacity, 0.32) + 0.34)) 100%),
    linear-gradient(135deg,
      color-mix(in srgb, var(--theme-color-gradient-start) 72%, black) 0%,
      color-mix(in srgb, var(--theme-color) 78%, black) 52%,
      color-mix(in srgb, var(--theme-color-gradient-end) 70%, black) 100%);
}

.blog-hero__video {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  pointer-events: none;
  z-index: 0;
  filter: saturate(1.12) brightness(0.9) contrast(1.04);
  transform: scale(1.02);
}

.blog-hero__backdrop {
  position: absolute;
  inset: 0;
  z-index: 1;
  background:
    radial-gradient(circle at 18% 22%, rgba(255, 255, 255, 0.24), transparent 24%),
    radial-gradient(circle at 82% 18%, rgba(255, 255, 255, 0.18), transparent 20%),
    radial-gradient(circle at 72% 78%, rgba(255, 255, 255, 0.16), transparent 26%);
  opacity: 0.9;
}

.blog-hero__backdrop--secondary {
  background:
    radial-gradient(circle at 50% -10%, rgba(255, 255, 255, 0.28), transparent 34%),
    linear-gradient(180deg, rgba(var(--theme-color-rgb), 0.18), transparent 58%);
}

.blog-hero--video .blog-hero__backdrop {
  opacity: 0.62;
  background:
    linear-gradient(135deg,
      rgba(var(--theme-color-rgb), calc(var(--blog-hero-overlay-opacity, 0.32) * 0.38)) 0%,
      rgba(15, 23, 42, calc(var(--blog-hero-overlay-opacity, 0.32) * 0.52)) 100%),
    radial-gradient(circle at 18% 22%, rgba(255, 255, 255, 0.1), transparent 24%),
    radial-gradient(circle at 82% 18%, rgba(255, 255, 255, 0.08), transparent 20%),
    radial-gradient(circle at 72% 78%, rgba(255, 255, 255, 0.06), transparent 26%);
}

.blog-hero--video .blog-hero__backdrop--secondary {
  opacity: 0.48;
  background:
    radial-gradient(circle at 50% -10%, rgba(255, 255, 255, 0.12), transparent 34%),
    linear-gradient(180deg, rgba(15, 23, 42, 0.01) 0%, rgba(15, 23, 42, 0.08) 58%, rgba(15, 23, 42, 0.24) 100%);
}

.blog-hero__grid {
  position: relative;
  z-index: 2;
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(320px, 0.85fr);
  gap: 28px;
  align-items: center;
  width: min(1280px, calc(100vw - 32px));
  margin: 0 auto;
  padding: 0 16px;
  box-sizing: border-box;
}

.blog-hero__content {
  max-width: 720px;
}

.blog-hero__eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 38px;
  padding: 0 14px;
  margin-bottom: 18px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(12px);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.blog-hero__title {
  margin: 0;
  max-width: 13ch;
  font-size: clamp(2rem, 3vw, 3.4rem);
  line-height: 1.12;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.blog-hero__description {
  margin: 18px 0 0;
  max-width: 42rem;
  color: rgba(255, 255, 255, 0.9);
  font-size: 15px;
  line-height: 1.9;
}

.blog-hero__description span {
  color: rgba(255, 255, 255, 0.72);
}


.blog-hero__aside {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.blog-hero__stats,
.blog-hero__categories {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.24), rgba(255, 255, 255, 0.16));
  border: 1px solid rgba(255, 255, 255, 0.24);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.18),
    0 18px 44px -30px rgba(15, 23, 42, 0.42);
  backdrop-filter: blur(16px);
}

.blog-hero--video .blog-hero__stats,
.blog-hero--video .blog-hero__categories {
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.2), rgba(15, 23, 42, 0.08));
  border-color: rgba(255, 255, 255, 0.12);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.08),
    0 18px 44px -30px rgba(15, 23, 42, 0.2);
  backdrop-filter: blur(6px) saturate(1.08);
}

.blog-hero--video .blog-hero__stats-grid {
  border-top-color: rgba(255, 255, 255, 0.08);
}

.blog-hero--video .blog-hero__stat:not(:last-child) {
  border-right-color: rgba(255, 255, 255, 0.08);
}

.blog-hero--video .blog-hero__category-chip--idle {
  background: rgba(255, 255, 255, 0.08);
  border-color: rgba(255, 255, 255, 0.1);
}

.blog-hero--video .blog-hero__category-count--idle {
  background: rgba(255, 255, 255, 0.1);
}

.blog-hero__stats {
  padding: 18px;
  border-radius: 24px;
}

.blog-hero__stats-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.blog-hero__stats-title {
  font-size: 14px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.92);
}

.blog-hero__stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
}

.blog-hero__stat {
  padding: 18px 14px 14px;
  background: transparent;
  border: none;
}

.blog-hero__stat:not(:last-child) {
  border-right: 1px solid rgba(255, 255, 255, 0.14);
}

.blog-hero__stat-label {
  color: rgba(255, 255, 255, 0.76);
  font-size: 12px;
  margin-bottom: 8px;
}

.blog-hero__stat-value {
  font-size: clamp(1.6rem, 2.4vw, 2rem);
  font-weight: 800;
  line-height: 1;
}

.blog-hero__categories {
  padding: 18px;
  border-radius: 24px;
}

.blog-hero__categories-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.blog-hero__categories-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 700;
}

.blog-hero__categories-link {
  color: rgba(255, 255, 255, 0.74);
  font-size: 12px;
  transition: color 0.2s ease, opacity 0.2s ease;
}

.blog-hero__categories-link:hover {
  color: #fff;
}

.blog-hero__categories-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.blog-hero__category-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 38px;
  padding: 0 12px;
  border-radius: 999px;
  border: 1px solid transparent;
  font-size: 13px;
  font-weight: 600;
  transition: transform 0.2s ease, border-color 0.2s ease, background-color 0.2s ease, color 0.2s ease;
}

.blog-hero__category-chip:hover {
  transform: translateY(-1px);
}

.blog-hero__category-chip--idle {
  background: rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.88);
  border-color: rgba(255, 255, 255, 0.14);
}

.blog-hero__category-chip--active {
  background: rgba(255, 255, 255, 0.96);
  color: color-mix(in srgb, var(--theme-color) 84%, black);
  border-color: rgba(255, 255, 255, 0.78);
  box-shadow: 0 14px 30px -24px rgba(var(--theme-color-rgb), 0.4);
}

.blog-hero__category-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 22px;
  padding: 0 7px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}

.blog-hero__category-count--idle {
  background: rgba(255, 255, 255, 0.14);
  color: rgba(255, 255, 255, 0.78);
}

.blog-hero__category-count--active {
  background: rgba(var(--theme-color-rgb), 0.12);
  color: color-mix(in srgb, var(--theme-color) 84%, black);
}

.blog-hero__category-empty {
  color: rgba(255, 255, 255, 0.7);
  font-size: 13px;
}

.blog-hero__waves {
  position: absolute;
  left: 0;
  bottom: -1px;
  width: 100%;
  height: 16vh;
  min-height: 90px;
  max-height: 160px;
  z-index: 1;
}

.blog-hero__parallax > use {
  animation: blog-wave-move 25s cubic-bezier(.55, .5, .45, .5) infinite;
}

.blog-hero__parallax > use:nth-child(1) {
  animation-delay: -2s;
  animation-duration: 7s;
}

.blog-hero__parallax > use:nth-child(2) {
  animation-delay: -3s;
  animation-duration: 10s;
}

.blog-hero__parallax > use:nth-child(3) {
  animation-delay: -4s;
  animation-duration: 13s;
}

.blog-hero__parallax > use:nth-child(4) {
  animation-delay: -5s;
  animation-duration: 20s;
}

.blog-hero__wave--1 {
  fill: var(--blog-wave-fill-1);
}

.blog-hero__wave--2 {
  fill: var(--blog-wave-fill-2);
}

.blog-hero__wave--3 {
  fill: var(--blog-wave-fill-3);
}

.blog-hero__wave--4 {
  fill: var(--blog-wave-base);
}

.blog-wave-lift {
  position: relative;
  z-index: 2;
  margin-top: -34px;
}

@keyframes blog-wave-move {
  0% {
    transform: translate3d(-90px, 0, 0);
  }

  100% {
    transform: translate3d(85px, 0, 0);
  }
}

@media (max-width: 1024px) {
  .blog-main-layout {
    grid-template-columns: 1fr;
    gap: 24px;
  }

  .blog-content-shell__top {
    margin-bottom: 20px;
  }

  .blog-sidebar__inner {
    position: static;
  }

  .blog-hero {
    min-height: auto;
    padding: calc(28px + var(--site-header-height, 4rem)) 0 84px;
  }

  .blog-hero__grid {
    grid-template-columns: 1fr;
  }

  .blog-hero__content,
  .blog-hero__title {
    max-width: none;
  }


}

@media (max-width: 768px) {
  .blog-page-skeleton__hero {
    padding-top: calc(var(--site-header-height, 4rem) + 10px);
  }

  .blog-hero {
    padding: calc(18px + var(--site-header-height, 4rem)) 0 74px;
  }

  .blog-hero__title {
    font-size: 1.9rem;
  }

  .blog-hero__description {
    font-size: 14px;
    line-height: 1.8;
  }


  .blog-hero__stats {
    padding: 16px;
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.28), rgba(255, 255, 255, 0.19));
    border-color: rgba(255, 255, 255, 0.28);
  }

  .blog-hero--video .blog-hero__stats {
    background: linear-gradient(180deg, rgba(15, 23, 42, 0.16), rgba(15, 23, 42, 0.05));
    border-color: rgba(255, 255, 255, 0.1);
    backdrop-filter: blur(4px) saturate(1.05);
  }

  .blog-hero__stats-grid {
    grid-template-columns: 1fr 1fr;
  }

  .blog-hero__categories {
    padding: 16px;
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.28), rgba(255, 255, 255, 0.19));
    border-color: rgba(255, 255, 255, 0.28);
  }

  .blog-hero--video .blog-hero__categories {
    background: linear-gradient(180deg, rgba(15, 23, 42, 0.16), rgba(15, 23, 42, 0.05));
    border-color: rgba(255, 255, 255, 0.1);
    backdrop-filter: blur(4px) saturate(1.05);
  }

  .blog-hero__grid {
    width: calc(100vw - 20px);
    padding: 0 10px;
  }

  .blog-hero__waves {
    height: 13vh;
    min-height: 72px;
  }

  .blog-wave-lift {
    margin-top: -20px;
  }
}
/* 全局滚动条 */
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}
::-webkit-scrollbar-track {
  background: transparent;
}
::-webkit-scrollbar-thumb {
  background: #d1d5db;
  border-radius: 3px;
}
.dark ::-webkit-scrollbar-thumb {
  background: #475569;
}
::-webkit-scrollbar-thumb:hover {
  background: #9ca3af;
}
.dark ::-webkit-scrollbar-thumb:hover {
  background: #64748b;
}

@media (prefers-reduced-motion: reduce) {
  .animate-slide-down,
  .animate-list-item {
    animation: none;
  }
}
</style>














