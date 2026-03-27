<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { 
  BookOpen, Calendar, Eye, Heart, MessageCircle, Bookmark, 
  Users, ArrowLeft, Edit, Trash2, Plus, Settings, Check, Bell
} from 'lucide-vue-next';
import { getColumnDetail, getColumnArticles, deleteColumn, removeArticleFromColumn, subscribeColumn, unsubscribeColumn, type PersonalColumnVO } from '@/api/content/column';
import type { ArticleBriefVO } from '@/api/content/article';
import { useUserStore } from '@/stores/user';
import { useToast } from '@/composables/useToast';
import { useConfirm } from '@/composables/useConfirm';
import CategoryTag from '@/views/content/components/CategoryTag.vue';
import EditColumnModal from '@/components/modals/EditColumnModal.vue';
import AddArticleToColumnModal from '@/components/modals/AddArticleToColumnModal.vue';
import { getArticleCategories, type ArticleCategory } from '@/api/content/article-category';
import { resolveErrorMessage } from '@/utils/api-helper';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const { success: showSuccess, error: showError, info: showInfo } = useToast();
const { confirm } = useConfirm();

// 专栏ID
const columnId = computed(() => Number(route.params.id));

// 专栏信息
const columnInfo = ref<PersonalColumnVO | null>(null);

// 文章列表
const articles = ref<ArticleBriefVO[]>([]);

// 文章分类数据
const articleCategories = ref<ArticleCategory[]>([]);

// 加载状态
const loading = ref(true);

// 是否是专栏作者
const isAuthor = computed(() => {
  return userStore.isLoggedIn && columnInfo.value && userStore.userInfo?.id === columnInfo.value.authorId;
});

// 格式化数字
const formatNumber = (num: number) => {
  if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'k';
  }
  return num.toString();
};

// 格式化日期
const formatDate = (dateStr: string) => {
  const date = new Date(dateStr);
  const now = new Date();
  const diff = now.getTime() - date.getTime();
  const days = Math.floor(diff / (1000 * 60 * 60 * 24));
  
  if (days === 0) {
    return '今天';
  } else if (days === 1) {
    return '昨天';
  } else if (days < 7) {
    return `${days}天前`;
  } else if (days < 30) {
    return `${Math.floor(days / 7)}周前`;
  } else if (days < 365) {
    return `${Math.floor(days / 30)}个月前`;
  } else {
    return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
  }
};

// 根据分类ID获取分类对象
const getCategoryById = (id?: number): ArticleCategory | undefined => {
  if (!id) return undefined;
  return articleCategories.value.find(cat => cat.id === id);
};

// 加载专栏详情
const loadColumnDetail = async () => {
  try {
    const res = await getColumnDetail(columnId.value);
    columnInfo.value = res.data;
  } catch (error: unknown) {
    showError(resolveErrorMessage(error, '加载专栏详情失败'));
    router.push('/blog');
  }
};

// 加载文章列表
const loadArticles = async () => {
  try {
    const res = await getColumnArticles(columnId.value);
    articles.value = res.data;
  } catch (error: unknown) {
    showError(resolveErrorMessage(error, '加载文章列表失败'));
  }
};

// 加载文章分类
const loadArticleCategories = async () => {
  try {
    const res = await getArticleCategories();
    articleCategories.value = res.data;
  } catch (error: unknown) {
    console.error('加载文章分类失败:', error);
  }
};

// 查看文章
const viewArticle = (articleId: number) => {
  router.push(`/blog/article/${articleId}`);
};

// 返回上一页
const goBack = () => {
  router.back();
};

// 弹窗状态
const showEditModal = ref(false);
const showAddArticleModal = ref(false);

// 已在专栏中的文章ID列表
const existingArticleIds = computed(() => articles.value.map(a => a.id));

// 编辑专栏
const editColumn = () => {
  showEditModal.value = true;
};

// 编辑成功回调
const handleEditSuccess = () => {
  loadColumnDetail();
};

// 删除专栏
const handleDeleteColumn = async () => {
  const confirmed = await confirm({
    title: '删除专栏',
    message: '确定要删除这个专栏吗？删除后无法恢复，专栏下的文章关联也会被清除。',
    type: 'warning',
    confirmButtonText: '确认删除',
    cancelButtonText: '取消'
  });
  if (!confirmed) return;

  try {
    await deleteColumn(columnId.value);
    showSuccess('专栏已删除');
    router.push('/profile');
  } catch (error: unknown) {
    // request.ts 已统一处理
  }
};

// 添加文章到专栏
const addArticle = () => {
  showAddArticleModal.value = true;
};

// 添加文章成功回调
const handleAddArticleSuccess = () => {
  loadArticles();
  loadColumnDetail(); // 刷新文章数
};

// 从专栏移除文章
const handleRemoveArticle = async (articleId: number, articleTitle: string) => {
  const confirmed = await confirm({
    title: '移除文章',
    message: `确定要将「${articleTitle}」从专栏中移除吗？`,
    type: 'warning',
    confirmButtonText: '移除',
    cancelButtonText: '取消'
  });
  if (!confirmed) return;

  try {
    await removeArticleFromColumn(columnId.value, articleId);
    articles.value = articles.value.filter(a => a.id !== articleId);
    if (columnInfo.value) {
      columnInfo.value.articleCount = Math.max(0, columnInfo.value.articleCount - 1);
    }
    showSuccess('已从专栏移除');
  } catch (error: unknown) {
    // request.ts 已统一处理
  }
};

// 订阅/取消订阅
const subscribing = ref(false);
const handleSubscribe = async () => {
  if (!userStore.isLoggedIn) {
    showInfo('请先登录');
    return;
  }
  if (subscribing.value || !columnInfo.value) return;

  subscribing.value = true;
  try {
    if (columnInfo.value.isSubscribed) {
      const confirmed = await confirm({
        title: '取消订阅',
        message: `确定要取消订阅「${columnInfo.value.name}」吗？`,
        type: 'warning',
        confirmButtonText: '取消订阅',
        cancelButtonText: '再想想'
      });
      if (!confirmed) {
        subscribing.value = false;
        return;
      }
      await unsubscribeColumn(columnInfo.value.id);
      columnInfo.value.isSubscribed = false;
      columnInfo.value.subscriberCount = Math.max(0, columnInfo.value.subscriberCount - 1);
      showSuccess('已取消订阅');
    } else {
      await subscribeColumn(columnInfo.value.id);
      columnInfo.value.isSubscribed = true;
      columnInfo.value.subscriberCount++;
      showSuccess('订阅成功');
    }
  } catch (error: unknown) {
    // request.ts 已统一处理错误提示
  } finally {
    subscribing.value = false;
  }
};

// 初始化
onMounted(async () => {
  loading.value = true;
  await Promise.all([
    loadColumnDetail(),
    loadArticles(),
    loadArticleCategories()
  ]);
  loading.value = false;
});
</script>

<template>
  <div class="min-h-screen pb-12">
    <!-- 加载状态 -->
    <div v-if="loading" class="flex items-center justify-center min-h-screen">
      <div class="animate-spin rounded-full h-12 w-12 border-b-2 border-indigo-600"></div>
    </div>

    <!-- 专栏内容 -->
    <div v-else-if="columnInfo">
      <!-- 顶部背景横幅 -->
      <div class="relative h-80 overflow-hidden">
        <div 
          v-if="columnInfo.cover"
          class="absolute inset-0"
        >
          <img 
            :src="columnInfo.cover" 
            :alt="columnInfo.name"
            class="w-full h-full object-cover"
          />
          <div class="absolute inset-0 bg-gradient-to-b from-black/40 via-black/50 to-black/70"></div>
        </div>
        <div 
          v-else
          class="absolute inset-0 bg-gradient-to-br from-indigo-500 via-purple-500 to-pink-500"
        >
          <div class="absolute inset-0 bg-black/30"></div>
        </div>

        <!-- 返回按钮 -->
        <div class="absolute top-6 left-6">
          <button
            @click="goBack"
            class="flex items-center gap-2 px-4 py-2 bg-white/10 hover:bg-white/20 backdrop-blur-md text-white rounded-lg transition-all"
          >
            <ArrowLeft class="w-5 h-5" />
            <span>返回</span>
          </button>
        </div>

        <!-- 专栏信息 -->
        <div class="absolute bottom-0 left-0 right-0 p-8">
          <div class="max-w-7xl mx-auto">
            <h1 class="text-4xl md:text-5xl font-bold text-white mb-4 drop-shadow-lg">
              {{ columnInfo.name }}
            </h1>
            <p class="text-lg text-white/90 mb-6 max-w-3xl drop-shadow">
              {{ columnInfo.description }}
            </p>
            
            <!-- 作者和统计信息 -->
            <div class="flex flex-wrap items-center gap-6 text-white/90">
              <!-- 作者 -->
              <div class="flex items-center gap-3">
                <div 
                  v-if="columnInfo.authorAvatar"
                  class="w-12 h-12 rounded-full overflow-hidden ring-2 ring-white/30"
                >
                  <img :src="columnInfo.authorAvatar" :alt="columnInfo.authorName" class="w-full h-full object-cover" />
                </div>
                <div 
                  v-else
                  class="w-12 h-12 rounded-full bg-white/20 flex items-center justify-center text-white text-lg font-bold ring-2 ring-white/30"
                >
                  {{ columnInfo.authorName?.charAt(0) }}
                </div>
                <div>
                  <p class="font-semibold">{{ columnInfo.authorName }}</p>
                  <p class="text-sm text-white/70">专栏作者</p>
                </div>
              </div>

              <!-- 统计 -->
              <div class="flex items-center gap-6 text-sm">
                <div class="flex items-center gap-2">
                  <BookOpen class="w-5 h-5" />
                  <span>{{ columnInfo.articleCount }} 篇文章</span>
                </div>
                <div class="flex items-center gap-2">
                  <Users class="w-5 h-5" />
                  <span>{{ formatNumber(columnInfo.subscriberCount) }} 订阅</span>
                </div>
                <div class="flex items-center gap-2">
                  <Calendar class="w-5 h-5" />
                  <span>创建于 {{ formatDate(columnInfo.createTime) }}</span>
                </div>
              </div>

              <!-- 订阅按钮（非作者可见） -->
              <div v-if="!isAuthor" class="mt-4">
                <button
                  @click="handleSubscribe"
                  :disabled="subscribing"
                  :class="[
                    'flex items-center gap-2 px-5 py-2.5 rounded-xl font-semibold text-sm transition-all shadow-lg',
                    columnInfo.isSubscribed
                      ? 'bg-white/20 hover:bg-white/30 backdrop-blur-md text-white border border-white/30'
                      : 'bg-gradient-to-r from-rose-400 to-pink-500 hover:from-rose-500 hover:to-pink-600 text-white',
                    subscribing ? 'opacity-60 cursor-wait' : ''
                  ]"
                >
                  <Check v-if="columnInfo.isSubscribed" class="w-4 h-4" />
                  <Bell v-else class="w-4 h-4" />
                  {{ columnInfo.isSubscribed ? '已订阅' : '订阅专栏' }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 mt-8">
        <!-- 操作栏 -->
        <div class="flex items-center justify-between mb-6">
          <h2 class="text-2xl font-bold text-gray-900 dark:text-white">
            文章列表
            <span class="text-lg text-gray-500 dark:text-slate-400 ml-2">({{ articles.length }})</span>
          </h2>
          
          <!-- 作者操作按钮 -->
          <div v-if="isAuthor" class="flex gap-2">
            <button
              @click="addArticle"
              class="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg transition-all"
            >
              <Plus class="w-4 h-4" />
              添加文章
            </button>
            <button
              @click="editColumn"
              class="flex items-center gap-2 px-4 py-2 bg-gray-100 dark:bg-slate-700 hover:bg-gray-200 dark:hover:bg-slate-600 text-gray-700 dark:text-slate-300 rounded-lg transition-all"
            >
              <Edit class="w-4 h-4" />
              编辑
            </button>
            <button
              @click="handleDeleteColumn"
              class="flex items-center gap-2 px-4 py-2 bg-red-100 dark:bg-red-900/30 hover:bg-red-200 dark:hover:bg-red-900/50 text-red-600 dark:text-red-400 rounded-lg transition-all"
            >
              <Trash2 class="w-4 h-4" />
              删除
            </button>
          </div>
        </div>

        <!-- 文章列表 -->
        <div v-if="articles.length > 0" class="space-y-4">
          <div
            v-for="(article, index) in articles"
            :key="article.id"
            @click="viewArticle(article.id)"
            class="group bg-white dark:bg-slate-800 rounded-xl shadow-md hover:shadow-xl transition-all duration-300 overflow-hidden cursor-pointer border border-gray-100 dark:border-slate-700 hover:scale-[1.01]"
          >
            <div class="flex flex-col md:flex-row">
              <!-- 序号 -->
              <div class="hidden md:flex items-center justify-center w-16 bg-gradient-to-br from-indigo-50 to-purple-50 dark:from-indigo-900/20 dark:to-purple-900/20">
                <span class="text-2xl font-bold text-indigo-600 dark:text-indigo-400">
                  {{ index + 1 }}
                </span>
              </div>

              <!-- 封面 -->
              <div 
                v-if="article.cover"
                class="relative w-full md:w-64 h-48 md:h-auto overflow-hidden bg-gradient-to-br from-gray-100 to-gray-200 dark:from-slate-700 dark:to-slate-800"
              >
                <img 
                  :src="article.cover" 
                  :alt="article.title"
                  class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-110"
                />
              </div>

              <!-- 内容 -->
              <div class="flex-1 p-6">
                <!-- 分类和日期 -->
                <div class="flex items-center justify-between mb-3">
                  <div class="flex items-center gap-2">
                    <CategoryTag
                      v-if="getCategoryById(article.categoryId)"
                      :category="getCategoryById(article.categoryId)!"
                      size="small"
                      :show-icon="false"
                    />
                    <span v-else-if="article.categoryName" class="px-2 py-1 bg-indigo-100 dark:bg-indigo-900/40 text-indigo-700 dark:text-indigo-300 text-xs font-semibold rounded">
                      {{ article.categoryName }}
                    </span>
                  </div>
                  <div class="flex items-center gap-1 text-xs text-gray-400 dark:text-slate-500">
                    <Calendar class="w-3 h-3" />
                    {{ formatDate(article.createTime) }}
                  </div>
                </div>

                <!-- 标题 -->
                <h3 class="text-xl font-bold text-gray-900 dark:text-white mb-2 group-hover:text-indigo-600 dark:group-hover:text-indigo-400 transition-colors line-clamp-2">
                  {{ article.title }}
                </h3>

                <!-- 摘要 -->
                <p class="text-sm text-gray-600 dark:text-slate-400 mb-4 line-clamp-2">
                  {{ article.summary }}
                </p>

                <!-- 标签 -->
                <div v-if="article.tags && article.tags.length > 0" class="flex flex-wrap gap-2 mb-4">
                  <span
                    v-for="tag in article.tags"
                    :key="tag.id"
                    class="px-2 py-1 bg-gray-100 dark:bg-slate-700 text-gray-600 dark:text-slate-400 text-xs rounded"
                  >
                    #{{ tag.name }}
                  </span>
                </div>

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
                    <MessageCircle class="w-3.5 h-3.5" />
                    {{ article.comments }}
                  </div>
                  <!-- 作者可移除文章 -->
                  <button v-if="isAuthor" @click.stop="handleRemoveArticle(article.id, article.title)"
                    class="ml-auto flex items-center gap-1 text-red-400 hover:text-red-600 dark:hover:text-red-300 transition-colors opacity-0 group-hover:opacity-100">
                    <Trash2 class="w-3.5 h-3.5" />
                    移除
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-else class="text-center py-16">
          <div class="inline-flex items-center justify-center w-20 h-20 bg-gray-100 dark:bg-slate-800 rounded-full mb-4">
            <BookOpen class="w-10 h-10 text-gray-400 dark:text-slate-500" />
          </div>
          <h3 class="text-xl font-bold text-gray-900 dark:text-white mb-2">
            暂无文章
          </h3>
          <p class="text-gray-500 dark:text-slate-400 mb-4">
            {{ isAuthor ? '快去添加你的第一篇文章吧！' : '这个专栏还没有文章' }}
          </p>
          <button
            v-if="isAuthor"
            @click="addArticle"
            class="inline-flex items-center gap-2 px-6 py-3 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg transition-all"
          >
            <Plus class="w-5 h-5" />
            添加文章
          </button>
        </div>
      </div>
    </div>

    <!-- 编辑专栏弹窗 -->
    <EditColumnModal v-model="showEditModal" :column="columnInfo" @close="showEditModal = false" @success="handleEditSuccess" />

    <!-- 添加文章弹窗 -->
    <AddArticleToColumnModal v-model="showAddArticleModal" :column-id="columnId" :existing-article-ids="existingArticleIds"
      @close="showAddArticleModal = false" @success="handleAddArticleSuccess" />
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
