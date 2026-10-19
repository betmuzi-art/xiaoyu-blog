<script setup lang="ts">
import { ref, computed, onMounted, watch, defineAsyncComponent } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useUserStore } from '@/stores/user';
import { usePermission } from '@/composables/usePermission';
import { 
  Calendar, Eye, Heart, MessageCircle, Bookmark, Share2, 
  ArrowLeft, Tag, Clock, ChevronRight, ThumbsUp, History, Edit, Pin, Star
} from 'lucide-vue-next';
import { useToast } from '@/composables/useToast';
import { useConfirm } from '@/composables/useConfirm';
import AsyncComponentLoading from '@/components/common/AsyncComponentLoading.vue';
import AsyncComponentError from '@/components/common/AsyncComponentError.vue';

const MarkdownPreview = defineAsyncComponent({
  loader: () => import('@/components/common/MarkdownPreview.vue'),
  loadingComponent: AsyncComponentLoading,
  errorComponent: AsyncComponentError,
  delay: 200,
  timeout: 10000
});
import UserAvatar from '@/components/common/UserAvatar.vue';
import CategoryTag from '@/views/content/components/CategoryTag.vue';
import ArticleCard from '@/views/content/components/ArticleCard.vue';
import ReadingProgress from '@/views/content/components/ReadingProgress.vue';
import ArticleToc from '@/views/content/components/ArticleToc.vue';
import PublishArticleModal from '@/components/modals/PublishArticleModal.vue';
import { 
  getArticleDetail, 
  likeArticle, 
  unlikeArticle, 
  collectArticle, 
  uncollectArticle,
  setArticleTop,
  setArticleFeatured,
  getArticleList,
  type ArticleDetailVO,
  type ArticleBriefVO
} from '@/api/content/article';
import { 
  getArticleComments, 
  publishComment, 
  likeComment, 
  unlikeComment,
  deleteComment,
  type ArticleCommentVO,
  type CommentPublishDto
} from '@/api/content/article-comment';
import { getArticleCategories, type ArticleCategory } from '@/api/content/article-category';
import { extractApiData, getErrorStatus } from '@/utils/api-helper';
import { useSiteConfigStore } from '@/stores/siteConfig';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const { hasPermission } = usePermission();
const siteConfigStore = useSiteConfigStore();
const toast = useToast();
const { confirm } = useConfirm();

// ==================== 数据状态 ====================
const article = ref<ArticleDetailVO | null>(null);
const loading = ref(false);
const comments = ref<ArticleCommentVO[]>([]);
const commentsLoading = ref(false);
const relatedArticles = ref<ArticleBriefVO[]>([]);
const categories = ref<ArticleCategory[]>([]);

// 评论相关
const commentContent = ref('');
const replyingTo = ref<number | null>(null);
const replyingToUser = ref<string>('');
const submittingComment = ref(false);
const togglingTop = ref(false);
const togglingFeatured = ref(false);
const likeSubmitting = ref(false);

// ==================== 计算属性 ====================
const articleId = computed(() => Number(route.params.id));

const currentCategory = computed(() => {
  if (!article.value?.categoryId) return undefined;
  return categories.value.find(cat => cat.id === article.value!.categoryId);
});

const formatNumber = (num: number) => {
  const n = Math.max(0, num);
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k';
  return n.toString();
};

const formatDate = (dateStr: string) => {
  return new Date(dateStr).toLocaleDateString('zh-CN', { 
    year: 'numeric', month: 'long', day: 'numeric',
    hour: '2-digit', minute: '2-digit'
  });
};

const readTime = computed(() => {
  if (!article.value?.contentHtml) return 0;
  const wordCount = article.value.contentHtml.replace(/<[^>]*>/g, '').length;
  return Math.ceil(wordCount / 400);
});

// ==================== 方法 ====================
const loadArticle = async () => {
  loading.value = true;
  try {
    const res = await getArticleDetail(articleId.value);
    article.value = extractApiData(res);
    if (article.value.categoryId) loadRelatedArticles(article.value.categoryId);
  } catch (error) {
    console.error('加载文章失败:', error);
    toast.error('加载文章失败');
  } finally {
    loading.value = false;
  }
};

const loadComments = async () => {
  commentsLoading.value = true;
  try {
    const res = await getArticleComments(articleId.value);
    comments.value = extractApiData(res);
  } catch (error) {
    console.error('加载评论失败:', error);
  } finally {
    commentsLoading.value = false;
  }
};

const loadCategories = async () => {
  try {
    const res = await getArticleCategories();
    categories.value = extractApiData(res);
  } catch (error) {
    console.error('加载分类失败:', error);
  }
};

const loadRelatedArticles = async (categoryId: number) => {
  try {
    const res = await getArticleList({ page: 1, size: 4, categoryId, sortBy: 'hot' });
    const data = extractApiData(res);
    relatedArticles.value = data.records.filter(a => a.id !== articleId.value);
  } catch (error) {
    console.error('加载相关文章失败:', error);
  }
};

const handleLike = async () => {
  if (!userStore.isLoggedIn) { toast.warning('请先登录'); return; }
  if (!article.value || likeSubmitting.value) return;
  likeSubmitting.value = true;
  try {
    if (article.value.hasLiked) {
      await unlikeArticle(articleId.value);
      article.value.hasLiked = false;
      article.value.likes = Math.max(0, article.value.likes - 1);
      toast.success('取消点赞');
    } else {
      await likeArticle(articleId.value);
      article.value.hasLiked = true;
      article.value.likes++;
      toast.success('点赞成功');
    }
  } catch (error: unknown) {
    console.error('点赞操作失败:', error);
    // 状态不一致时重新加载文章数据
    if (getErrorStatus(error) === 400) {
      loadArticle();
    } else {
      toast.error('操作失败');
    }
  } finally {
    likeSubmitting.value = false;
  }
};

const handleCollect = async () => {
  if (!userStore.isLoggedIn) { toast.warning('请先登录'); return; }
  if (!article.value) return;
  try {
    if (article.value.hasCollected) {
      await uncollectArticle(articleId.value);
      article.value.hasCollected = false;
      article.value.collections = Math.max(0, article.value.collections - 1);
      toast.success('取消收藏');
    } else {
      await collectArticle(articleId.value);
      article.value.hasCollected = true;
      article.value.collections++;
      toast.success('收藏成功');
    }
  } catch (error: unknown) {
    console.error('收藏操作失败:', error);
    if (getErrorStatus(error) === 400) {
      loadArticle();
    } else {
      toast.error('操作失败');
    }
  }
};

const handleShare = () => {
  navigator.clipboard.writeText(window.location.href).then(() => {
    toast.success('链接已复制到剪贴板');
  }).catch(() => {
    toast.error('复制失败');
  });
};

const handleSubmitComment = async () => {
  if (!userStore.isLoggedIn) { toast.warning('请先登录'); return; }
  if (!hasPermission('article:comment')) { toast.warning('您的角色暂无「评论文章」权限，请联系管理员开通'); return; }
  if (!commentContent.value.trim()) { toast.warning('请输入评论内容'); return; }
  submittingComment.value = true;
  try {
    const data: CommentPublishDto = {
      articleId: articleId.value,
      content: commentContent.value.trim(),
      parentId: replyingTo.value || undefined
    };
    await publishComment(data);
    toast.success(siteConfigStore.commentAudit ? '评论已提交，等待审核' : '评论成功');
    commentContent.value = '';
    replyingTo.value = null;
    replyingToUser.value = '';
    loadComments();
    if (article.value && !siteConfigStore.commentAudit) article.value.comments++;
  } catch (error) {
    console.error('发布评论失败:', error);
    toast.error('发布评论失败');
  } finally {
    submittingComment.value = false;
  }
};

const handleReply = (comment: ArticleCommentVO) => {
  if (!userStore.isLoggedIn) { toast.warning('请先登录'); return; }
  replyingTo.value = comment.id;
  replyingToUser.value = comment.nickname || comment.username;
  const commentInput = document.querySelector('.comment-input');
  commentInput?.scrollIntoView({ behavior: 'smooth', block: 'center' });
};

const cancelReply = () => {
  replyingTo.value = null;
  replyingToUser.value = '';
};

const handleLikeComment = async (comment: ArticleCommentVO) => {
  if (!userStore.isLoggedIn) { toast.warning('请先登录'); return; }
  try {
    if (comment.hasLiked) {
      await unlikeComment(comment.id);
      comment.hasLiked = false;
      comment.likes--;
    } else {
      await likeComment(comment.id);
      comment.hasLiked = true;
      comment.likes++;
    }
  } catch (error) {
    console.error('点赞评论失败:', error);
    toast.error('操作失败');
  }
};

const handleDeleteComment = async (commentId: number) => {
  if (!userStore.isLoggedIn) { toast.warning('请先登录'); return; }
  const confirmed = await confirm({
    title: '删除评论',
    message: '确定要删除这条评论吗？',
    type: 'warning',
    confirmButtonText: '确认删除',
    cancelButtonText: '取消'
  });
  if (!confirmed) return;
  try {
    await deleteComment(commentId);
    toast.success('删除成功');
    loadComments();
    if (article.value) article.value.comments = Math.max(0, article.value.comments - 1);
  } catch (error) {
    console.error('删除评论失败:', error);
    toast.error('删除失败');
  }
};

const goBack = () => router.push('/blog');
const scrollToComments = () => {
  const el = document.querySelector('.comment-section');
  el?.scrollIntoView({ behavior: 'smooth', block: 'start' });
};
const viewAuthor = (authorId?: number) => {
  const id = authorId || article.value?.authorId;
  if (id) router.push(`/user/${id}/blog`);
};
const viewRelatedArticle = (id: number) => router.push(`/blog/article/${id}`);

// ==================== 编辑文章 ====================
const showEditModal = ref(false);
const isMyArticle = computed(() => {
  return article.value && userStore.userInfo?.id === article.value.authorId;
});
const handleEdit = () => {
  showEditModal.value = true;
};
const handleEditSuccess = () => {
  showEditModal.value = false;
  loadArticle();
};

const handleToggleTop = async () => {
  if (!article.value || !isMyArticle.value || togglingTop.value) return;
  const nextValue = !article.value.isTop;
  togglingTop.value = true;
  try {
    await setArticleTop(articleId.value, nextValue);
    article.value.isTop = nextValue;
    toast.success(nextValue ? '已置顶文章' : '已取消置顶');
  } catch (error) {
    console.error('设置置顶失败:', error);
    toast.error('置顶操作失败');
  } finally {
    togglingTop.value = false;
  }
};

const handleToggleFeatured = async () => {
  if (!article.value || !isMyArticle.value || togglingFeatured.value) return;
  const nextValue = !article.value.isFeatured;
  togglingFeatured.value = true;
  try {
    await setArticleFeatured(articleId.value, nextValue);
    article.value.isFeatured = nextValue;
    toast.success(nextValue ? '已设为推荐' : '已取消推荐');
  } catch (error) {
    console.error('设置推荐失败:', error);
    toast.error('推荐操作失败');
  } finally {
    togglingFeatured.value = false;
  }
};

// ==================== 生命周期 ====================
onMounted(() => {
  loadCategories();
  loadArticle();
  loadComments();
});

watch(() => route.params.id, (newId, oldId) => {
  if (newId && newId !== oldId) {
    window.scrollTo({ top: 0, behavior: 'smooth' });
    commentContent.value = '';
    replyingTo.value = null;
    replyingToUser.value = '';
    loadArticle();
    loadComments();
  }
});
</script>

<template>
  <div class="min-h-screen">
    <!-- 阅读进度条 -->
    <ReadingProgress />

    <!-- 加载中 -->
    <div v-if="loading" class="flex items-center justify-center min-h-[60vh]">
      <div class="flex flex-col items-center gap-4">
        <div class="relative">
          <div class="w-12 h-12 rounded-full border-[3px] border-indigo-100 dark:border-indigo-900/40"></div>
          <div class="absolute inset-0 w-12 h-12 rounded-full border-[3px] border-transparent border-t-indigo-600 animate-spin"></div>
        </div>
        <span class="text-sm text-gray-400 dark:text-slate-500">正在加载文章...</span>
      </div>
    </div>

    <!-- 文章内容 -->
    <div v-else-if="article" class="article-page">
      <!-- 封面区域 -->
      <div v-if="article.cover" class="relative w-full h-72 sm:h-80 md:h-96 overflow-hidden">
        <img :src="article.cover" :alt="article.title" class="w-full h-full object-cover" />
        <div class="absolute inset-0 bg-gradient-to-t from-black/70 via-black/30 to-transparent"></div>
        <!-- 返回按钮（封面上） -->
        <button @click="goBack" class="absolute top-6 left-6 inline-flex items-center gap-1.5 px-3.5 py-2 text-sm text-white/80 hover:text-white bg-black/20 hover:bg-black/40 rounded-xl backdrop-blur-sm border border-white/10 transition-all z-10">
          <ArrowLeft class="w-4 h-4" /><span>返回博客</span>
        </button>
        <!-- 封面上的标题 -->
        <div class="absolute bottom-0 left-0 right-0 px-4 sm:px-6 pb-8">
          <div class="max-w-4xl mx-auto">
            <div class="flex flex-wrap items-center gap-2 mb-3">
              <CategoryTag v-if="currentCategory" :category="currentCategory" size="medium" />
              <span v-if="article.isTop" class="px-2.5 py-0.5 bg-red-500/90 text-white text-xs font-semibold rounded-full backdrop-blur-sm">置顶</span>
              <span v-if="article.isFeatured" class="px-2.5 py-0.5 bg-amber-500/90 text-white text-xs font-semibold rounded-full backdrop-blur-sm">推荐</span>
              <span v-if="article.isOfficial" class="px-2.5 py-0.5 bg-blue-500/90 text-white text-xs font-semibold rounded-full backdrop-blur-sm">官方</span>
            </div>
            <h1 class="text-3xl md:text-4xl font-extrabold text-white leading-tight drop-shadow-lg">{{ article.title }}</h1>
          </div>
        </div>
      </div>

      <!-- 无封面时的返回按钮 -->
      <div v-else class="bg-white dark:bg-slate-800 border-b border-gray-100 dark:border-slate-700/50">
        <div class="max-w-4xl mx-auto px-4 sm:px-6 py-4">
          <button @click="goBack" class="inline-flex items-center gap-1.5 px-3.5 py-2 text-sm text-gray-500 dark:text-slate-400 hover:text-indigo-600 dark:hover:text-indigo-400 hover:bg-indigo-50 dark:hover:bg-indigo-900/20 rounded-xl transition-all">
            <ArrowLeft class="w-4 h-4" /><span>返回博客</span>
          </button>
        </div>
      </div>

      <!-- 三栏布局容器 -->
      <div class="article-layout">
        <!-- 左栏：互动按钮 -->
        <div class="article-left-col">
          <div class="side-actions-sticky">
            <div class="side-actions-inner">
              <button @click="handleLike" class="side-action-btn" :class="{ active: article.hasLiked }" :disabled="likeSubmitting" title="点赞">
                <Heart :class="['w-5 h-5', article.hasLiked && 'fill-current']" />
                <span class="side-action-count">{{ formatNumber(article.likes) }}</span>
              </button>
              <button @click="handleCollect" class="side-action-btn" :class="{ 'active-amber': article.hasCollected }" title="收藏">
                <Bookmark :class="['w-5 h-5', article.hasCollected && 'fill-current']" />
                <span class="side-action-count">{{ formatNumber(article.collections) }}</span>
              </button>
              <button @click="scrollToComments" class="side-action-btn" title="评论">
                <MessageCircle class="w-5 h-5" />
                <span class="side-action-count">{{ formatNumber(article.comments) }}</span>
              </button>
              <div class="side-action-divider"></div>
              <button @click="handleShare" class="side-action-btn" title="分享">
                <Share2 class="w-5 h-5" />
              </button>
            </div>
          </div>
        </div>

        <!-- 中栏：文章主体 -->
        <div class="article-main-col">
        <article class="bg-white dark:bg-slate-800/80 rounded-2xl shadow-sm border border-gray-100 dark:border-slate-700/50 overflow-hidden">
          <div class="px-6 sm:px-10 pt-8 pb-10">
            <!-- 无封面时显示标题 -->
            <template v-if="!article.cover">
              <div class="flex flex-wrap items-center gap-2 mb-4">
                <CategoryTag v-if="currentCategory" :category="currentCategory" size="medium" />
                <span v-if="article.isTop" class="px-2.5 py-0.5 bg-red-50 dark:bg-red-900/20 text-red-600 dark:text-red-400 text-xs font-semibold rounded-full">置顶</span>
                <span v-if="article.isFeatured" class="px-2.5 py-0.5 bg-amber-50 dark:bg-amber-900/20 text-amber-600 dark:text-amber-400 text-xs font-semibold rounded-full">推荐</span>
                <span v-if="article.isOfficial" class="px-2.5 py-0.5 bg-blue-50 dark:bg-blue-900/20 text-blue-600 dark:text-blue-400 text-xs font-semibold rounded-full">官方</span>
              </div>
              <h1 class="text-3xl md:text-4xl font-extrabold text-gray-900 dark:text-white leading-tight mb-5">{{ article.title }}</h1>
            </template>

            <!-- 摘要 -->
            <p v-if="article.summary" class="text-base text-gray-500 dark:text-slate-400 mb-6 leading-relaxed pl-4 border-l-[3px] border-indigo-300 dark:border-indigo-600 italic">
              {{ article.summary }}
            </p>

            <!-- 作者信息 + 元数据 -->
            <div class="flex flex-wrap items-center gap-x-5 gap-y-3 pb-6 mb-8 border-b border-gray-100 dark:border-slate-700/50">
              <!-- 作者 -->
              <div class="flex items-center gap-2.5 cursor-pointer group" @click="viewAuthor()">
                <div class="relative">
                  <UserAvatar :nickname="article.authorName" :avatar-url="article.authorAvatar" :size="40" class="ring-2 ring-gray-100 dark:ring-slate-700" />
                  <div class="absolute -bottom-0.5 -right-0.5 w-4.5 h-4.5 bg-gradient-to-br from-indigo-500 to-purple-500 rounded-full flex items-center justify-center text-white text-[10px] font-bold ring-1 ring-white dark:ring-slate-800">
                    {{ article.authorLevel }}
                  </div>
                </div>
                <div>
                  <span class="text-sm font-semibold text-gray-900 dark:text-white group-hover:text-indigo-600 dark:group-hover:text-indigo-400 transition-colors">{{ article.authorName }}</span>
                </div>
              </div>
              <span class="hidden sm:block w-px h-4 bg-gray-200 dark:bg-slate-700"></span>
              <div class="flex flex-wrap items-center gap-x-4 gap-y-2 text-xs text-gray-400 dark:text-slate-500">
                <span class="flex items-center gap-1"><Calendar class="w-3.5 h-3.5" />{{ formatDate(article.createTime) }}</span>
                <span class="flex items-center gap-1"><Clock class="w-3.5 h-3.5" />{{ readTime }} 分钟阅读</span>
                <span class="flex items-center gap-1"><Eye class="w-3.5 h-3.5" />{{ formatNumber(article.views) }} 浏览</span>
                <button
                  @click="router.push(`/version-history/article/${articleId}`)"
                  class="flex items-center gap-1 text-gray-400 dark:text-slate-500 hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors"
                >
                  <History class="w-3.5 h-3.5" />编辑历史
                </button>
                <button
                  v-if="isMyArticle"
                  @click="handleToggleTop"
                  :disabled="togglingTop"
                  class="flex items-center gap-1 text-gray-400 dark:text-slate-500 hover:text-red-500 dark:hover:text-red-400 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  <Pin class="w-3.5 h-3.5" />{{ article.isTop ? '取消置顶' : '置顶' }}
                </button>
                <button
                  v-if="isMyArticle"
                  @click="handleToggleFeatured"
                  :disabled="togglingFeatured"
                  class="flex items-center gap-1 text-gray-400 dark:text-slate-500 hover:text-amber-500 dark:hover:text-amber-400 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  <Star class="w-3.5 h-3.5" />{{ article.isFeatured ? '取消推荐' : '推荐' }}
                </button>
                <button
                  v-if="isMyArticle"
                  @click="handleEdit"
                  class="flex items-center gap-1 text-gray-400 dark:text-slate-500 hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors"
                >
                  <Edit class="w-3.5 h-3.5" />编辑
                </button>
              </div>
            </div>

            <!-- 文章正文 -->
            <div class="prose prose-lg dark:prose-invert max-w-none">
              <MarkdownPreview :content="article.contentHtml" />
            </div>

            <!-- 标签 -->
            <div v-if="article.tags && article.tags.length > 0" class="flex flex-wrap gap-2 mt-10 pt-6 border-t border-gray-100 dark:border-slate-700/50">
              <span
                v-for="tag in article.tags"
                :key="tag.id"
                class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-gray-50 dark:bg-slate-700/50 text-gray-600 dark:text-slate-400 text-xs font-medium rounded-lg border border-gray-100 dark:border-slate-600/50 hover:border-indigo-200 dark:hover:border-indigo-700/40 hover:text-indigo-600 dark:hover:text-indigo-400 hover:bg-indigo-50 dark:hover:bg-indigo-900/20 transition-colors cursor-pointer"
              >
                <Tag class="w-3 h-3" />{{ tag.name }}
              </span>
            </div>
          </div>

          <!-- 互动栏 - 底部（大屏隐藏，左侧浮动栏替代） -->
          <div class="article-bottom-actions px-6 sm:px-10 py-5 bg-gray-50/80 dark:bg-slate-800/50 border-t border-gray-100 dark:border-slate-700/50">
            <div class="flex flex-wrap items-center gap-3">
              <button @click="handleLike" :disabled="likeSubmitting" :class="[
                'inline-flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-medium transition-all disabled:opacity-60 disabled:cursor-not-allowed',
                article.hasLiked
                  ? 'bg-red-500 text-white shadow-md shadow-red-500/20'
                  : 'bg-white dark:bg-slate-700 text-gray-600 dark:text-slate-300 border border-gray-200 dark:border-slate-600 hover:border-red-200 dark:hover:border-red-800/40 hover:text-red-500'
              ]">
                <Heart :class="['w-4 h-4', article.hasLiked && 'fill-current']" />
                <span>{{ formatNumber(article.likes) }}</span>
              </button>

              <button @click="handleCollect" :class="[
                'inline-flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-medium transition-all',
                article.hasCollected
                  ? 'bg-amber-500 text-white shadow-md shadow-amber-500/20'
                  : 'bg-white dark:bg-slate-700 text-gray-600 dark:text-slate-300 border border-gray-200 dark:border-slate-600 hover:border-amber-200 dark:hover:border-amber-800/40 hover:text-amber-500'
              ]">
                <Bookmark :class="['w-4 h-4', article.hasCollected && 'fill-current']" />
                <span>{{ formatNumber(article.collections) }}</span>
              </button>

              <button @click="handleShare" class="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-medium bg-white dark:bg-slate-700 text-gray-600 dark:text-slate-300 border border-gray-200 dark:border-slate-600 hover:border-blue-200 dark:hover:border-blue-800/40 hover:text-blue-500 transition-all">
                <Share2 class="w-4 h-4" /><span>分享</span>
              </button>

              <span class="ml-auto inline-flex items-center gap-1.5 text-xs text-gray-400 dark:text-slate-500">
                <MessageCircle class="w-3.5 h-3.5" />{{ article.comments }} 条评论
              </span>
            </div>
          </div>
        </article>

        <!-- 评论区 -->
        <div class="comment-section mt-6 bg-white dark:bg-slate-800/80 rounded-2xl shadow-sm border border-gray-100 dark:border-slate-700/50 overflow-hidden">
          <div class="px-6 sm:px-10 py-8">
            <div class="flex items-center gap-2.5 mb-6">
              <div class="w-1 h-5 bg-gradient-to-b from-indigo-500 to-purple-500 rounded-full"></div>
              <h2 class="text-lg font-bold text-gray-900 dark:text-white">评论</h2>
              <span class="px-2 py-0.5 bg-indigo-50 dark:bg-indigo-900/30 text-indigo-600 dark:text-indigo-300 text-xs font-bold rounded-full">{{ article.comments }}</span>
            </div>

            <!-- 评论输入框 -->
            <div v-if="!userStore.isLoggedIn" class="comment-input mb-8 p-4 bg-gray-50 dark:bg-slate-700/60 rounded-xl text-center">
              <p class="text-sm text-gray-500 dark:text-slate-400">登录后即可发表评论</p>
            </div>
            <div v-else-if="!hasPermission('article:comment')" class="comment-input mb-8 p-4 bg-amber-50 dark:bg-amber-900/20 rounded-xl text-center border border-amber-200 dark:border-amber-800/40">
              <p class="text-sm text-amber-600 dark:text-amber-400">您的角色暂无评论文章权限</p>
            </div>
            <div v-else class="comment-input mb-8">
              <div v-if="replyingTo" class="flex items-center justify-between bg-indigo-50 dark:bg-indigo-900/20 px-4 py-2.5 rounded-t-xl border-l-[3px] border-indigo-500">
                <span class="text-sm text-gray-600 dark:text-slate-300">
                  回复 <span class="font-semibold text-indigo-600 dark:text-indigo-400">@{{ replyingToUser }}</span>
                </span>
                <button @click="cancelReply" class="text-xs text-gray-400 hover:text-red-500 transition-colors">取消</button>
              </div>
              <textarea
                v-model="commentContent"
                :placeholder="replyingTo ? '写下你的回复...' : '写下你的评论...'"
                rows="3"
                class="w-full px-4 py-3 border border-gray-200 dark:border-slate-600 rounded-xl dark:bg-slate-700/50 dark:text-white focus:ring-2 focus:ring-indigo-500/30 focus:border-indigo-400 resize-none transition-all text-sm placeholder-gray-400 dark:placeholder-slate-500"
                :class="{ 'rounded-t-none border-t-0': replyingTo }"
              ></textarea>
              <div class="flex justify-between items-center mt-3">
                <span class="text-xs text-gray-400 dark:text-slate-500">支持 Markdown 语法</span>
                <button
                  @click="handleSubmitComment"
                  :disabled="!commentContent.trim() || submittingComment"
                  class="px-5 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 dark:disabled:bg-slate-600 text-white text-sm font-medium rounded-xl transition-colors disabled:cursor-not-allowed shadow-sm"
                >
                  {{ submittingComment ? '发布中...' : '发布评论' }}
                </button>
              </div>
            </div>

            <!-- 评论列表 -->
            <div v-if="commentsLoading" class="text-center py-10">
              <div class="inline-block w-8 h-8 border-[3px] border-indigo-100 dark:border-indigo-900/40 border-t-indigo-600 rounded-full animate-spin"></div>
              <p class="mt-3 text-sm text-gray-400 dark:text-slate-500">加载评论中...</p>
            </div>

            <div v-else-if="comments.length === 0" class="text-center py-12">
              <MessageCircle class="w-10 h-10 text-gray-200 dark:text-slate-700 mx-auto mb-3" />
              <p class="text-sm text-gray-400 dark:text-slate-500">暂无评论，快来发表第一条评论吧</p>
            </div>

            <div v-else class="space-y-0 divide-y divide-gray-100 dark:divide-slate-700/50">
              <div v-for="comment in comments" :key="comment.id" class="py-5 first:pt-0">
                <div class="flex gap-3">
                  <div class="flex-shrink-0">
                    <UserAvatar :nickname="comment.username" :avatar-url="comment.avatarUrl" :size="40" class="ring-1 ring-gray-100 dark:ring-slate-700" />
                  </div>
                  <div class="flex-1 min-w-0">
                    <div class="flex items-center gap-2 mb-1.5">
                      <span class="text-sm font-semibold text-gray-900 dark:text-white">{{ comment.nickname || comment.username }}</span>
                      <span class="px-1.5 py-0.5 bg-indigo-50 dark:bg-indigo-900/30 text-indigo-500 dark:text-indigo-400 text-[10px] font-semibold rounded">Lv.{{ comment.userLevel }}</span>
                      <span v-if="comment.status === 0" class="px-1.5 py-0.5 bg-yellow-50 dark:bg-yellow-900/20 text-yellow-600 dark:text-yellow-400 text-[10px] font-semibold rounded">待审核</span>
                      <span class="text-xs text-gray-400 dark:text-slate-500 ml-auto">{{ formatDate(comment.createTime) }}</span>
                    </div>
                    <p class="text-sm text-gray-700 dark:text-slate-300 leading-relaxed mb-2.5">{{ comment.content }}</p>
                    <div class="flex items-center gap-4 text-xs">
                      <button @click="handleLikeComment(comment)" :class="['flex items-center gap-1 transition-colors', comment.hasLiked ? 'text-indigo-600 dark:text-indigo-400 font-medium' : 'text-gray-400 dark:text-slate-500 hover:text-indigo-500']">
                        <ThumbsUp :class="['w-3.5 h-3.5', comment.hasLiked && 'fill-current']" />
                        {{ comment.likes > 0 ? comment.likes : '点赞' }}
                      </button>
                      <button @click="handleReply(comment)" class="text-gray-400 dark:text-slate-500 hover:text-indigo-500 transition-colors">回复</button>
                      <button v-if="userStore.userInfo?.id === comment.userId" @click="handleDeleteComment(comment.id)" class="text-gray-400 dark:text-slate-500 hover:text-red-500 transition-colors">删除</button>
                    </div>

                    <!-- 子回复 -->
                    <div v-if="comment.replies && comment.replies.length > 0" class="mt-4 space-y-4 pl-4 border-l-2 border-gray-100 dark:border-slate-700/50">
                      <div v-for="reply in comment.replies" :key="reply.id" class="flex gap-2.5">
                        <div class="flex-shrink-0">
                          <UserAvatar :nickname="reply.username" :avatar-url="reply.avatarUrl" :size="32" class="ring-1 ring-gray-100 dark:ring-slate-700" />
                        </div>
                        <div class="flex-1 min-w-0">
                          <div class="flex items-center gap-2 mb-1">
                            <span class="text-xs font-semibold text-gray-900 dark:text-white">{{ reply.nickname || reply.username }}</span>
                            <span class="px-1.5 py-0.5 bg-gray-100 dark:bg-slate-700 text-gray-500 dark:text-slate-400 text-[10px] rounded">Lv.{{ reply.userLevel }}</span>
                            <span v-if="reply.status === 0" class="px-1.5 py-0.5 bg-yellow-50 dark:bg-yellow-900/20 text-yellow-600 dark:text-yellow-400 text-[10px] rounded">待审核</span>
                            <span class="text-[11px] text-gray-400 dark:text-slate-500 ml-auto">{{ formatDate(reply.createTime) }}</span>
                          </div>
                          <p class="text-xs text-gray-600 dark:text-slate-400 leading-relaxed mb-2">
                            <span v-if="reply.replyToNickname" class="text-indigo-500 dark:text-indigo-400 font-medium mr-1">回复 @{{ reply.replyToNickname }}</span>
                            {{ reply.content }}
                          </p>
                          <div class="flex items-center gap-3 text-[11px]">
                            <button @click="handleLikeComment(reply)" :class="['flex items-center gap-1 transition-colors', reply.hasLiked ? 'text-indigo-600 dark:text-indigo-400' : 'text-gray-400 dark:text-slate-500 hover:text-indigo-500']">
                              <ThumbsUp :class="['w-3 h-3', reply.hasLiked && 'fill-current']" />
                              {{ reply.likes > 0 ? reply.likes : '点赞' }}
                            </button>
                            <button @click="handleReply(reply)" class="text-gray-400 dark:text-slate-500 hover:text-indigo-500 transition-colors">回复</button>
                            <button v-if="userStore.userInfo?.id === reply.userId" @click="handleDeleteComment(reply.id)" class="text-gray-400 dark:text-slate-500 hover:text-red-500 transition-colors">删除</button>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 相关文章推荐 -->
        <div v-if="relatedArticles.length > 0" class="mt-8 mb-4">
          <div class="flex items-center gap-2.5 mb-5">
            <div class="w-1 h-5 bg-gradient-to-b from-indigo-500 to-purple-500 rounded-full"></div>
            <h2 class="text-lg font-bold text-gray-900 dark:text-white">相关推荐</h2>
            <ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600" />
          </div>
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <ArticleCard
              v-for="relatedArticle in relatedArticles"
              :key="relatedArticle.id"
              :post="relatedArticle"
              :category="categories.find(cat => cat.id === relatedArticle.categoryId)"
              @click="viewRelatedArticle"
              @author-click="viewAuthor"
            />
          </div>
        </div>
        </div><!-- /article-main-col -->

        <!-- 右栏：目录 + 作者卡片 -->
        <div class="article-right-col">
          <div class="side-right-sticky">
            <!-- 作者卡片 -->
            <div class="side-author-card">
              <div class="side-author-header" @click="viewAuthor()">
                <UserAvatar :nickname="article.authorName" :avatar-url="article.authorAvatar" :size="48" class="ring-2 ring-gray-100 dark:ring-slate-700" />
                <div class="side-author-info">
                  <span class="side-author-name">{{ article.authorName }}</span>
                  <span class="side-author-level">Lv.{{ article.authorLevel }}</span>
                </div>
              </div>
              <button @click="viewAuthor()" class="side-author-btn">
                查看主页
              </button>
            </div>

            <!-- 目录 -->
            <ArticleToc :content="article.contentHtml" :inline="true" />
          </div>
        </div>
      </div><!-- /article-layout -->
    </div>
  </div>

  <!-- 编辑文章弹窗 -->
  <PublishArticleModal
    v-model="showEditModal"
    :article-id="articleId"
    :article-data="article ? {
      title: article.title,
      cover: article.cover,
      summary: article.summary,
      categoryId: article.categoryId,
      tags: article.tags,
      contentMd: article.contentMd,
      contentHtml: article.contentHtml
    } : undefined"
    @close="showEditModal = false"
    @success="handleEditSuccess"
  />
</template>

<style scoped>
/* 文章正文排版 */
.prose {
  color: inherit;
  line-height: 1.85;
  font-size: 1rem;
}

.prose :deep(h1),
.prose :deep(h2),
.prose :deep(h3),
.prose :deep(h4),
.prose :deep(h5),
.prose :deep(h6) {
  color: inherit;
  font-weight: 700;
  margin-top: 2em;
  margin-bottom: 0.75em;
  line-height: 1.35;
  scroll-margin-top: 100px;
}

.prose :deep(h1) { font-size: 2em; }
.prose :deep(h2) {
  font-size: 1.6em;
  padding-bottom: 0.4em;
  border-bottom: 1px solid #e5e7eb;
}
.dark .prose :deep(h2) { border-bottom-color: #334155; }
.prose :deep(h3) { font-size: 1.3em; }

.prose :deep(p) {
  margin-bottom: 1.25em;
  line-height: 1.85;
}

.prose :deep(strong) {
  font-weight: 700;
  color: #1e293b;
}
.dark .prose :deep(strong) { color: #f1f5f9; }

.prose :deep(code) {
  background: #f1f5f9;
  padding: 0.2em 0.45em;
  border-radius: 0.3rem;
  font-size: 0.875em;
  font-weight: 500;
  color: #e11d48;
  border: 1px solid #e2e8f0;
}
.dark .prose :deep(code) {
  background: #1e293b;
  color: #fca5a5;
  border-color: #334155;
}

.prose :deep(pre) {
  background: #0f172a;
  color: #e2e8f0;
  padding: 1.25rem 1.5rem;
  border-radius: 0.75rem;
  overflow-x: auto;
  margin: 1.75em 0;
  border: 1px solid #1e293b;
  font-size: 0.875em;
  line-height: 1.7;
}
.prose :deep(pre code) {
  background: transparent;
  padding: 0;
  border: none;
  color: inherit;
  font-weight: normal;
}

.prose :deep(a) {
  color: #6366f1;
  text-decoration: none;
  font-weight: 500;
  border-bottom: 1px solid transparent;
  transition: border-color 0.2s;
}
.prose :deep(a:hover) {
  border-bottom-color: #6366f1;
}
.dark .prose :deep(a) { color: #818cf8; }
.dark .prose :deep(a:hover) { border-bottom-color: #818cf8; }

.prose :deep(img) {
  border-radius: 0.75rem;
  margin: 1.75em auto;
  max-width: 100%;
}

.prose :deep(blockquote) {
  border-left: 3px solid #6366f1;
  padding: 0.75rem 1.25rem;
  margin: 1.75em 0;
  color: #64748b;
  background: #f8fafc;
  border-radius: 0 0.5rem 0.5rem 0;
}
.dark .prose :deep(blockquote) {
  border-left-color: #818cf8;
  color: #94a3b8;
  background: #0f172a;
}

.prose :deep(ul),
.prose :deep(ol) {
  margin: 1.25em 0;
  padding-left: 1.75em;
}
.prose :deep(li) {
  margin: 0.4em 0;
  line-height: 1.85;
}
.prose :deep(li::marker) {
  color: #6366f1;
}
.dark .prose :deep(li::marker) {
  color: #818cf8;
}

.prose :deep(table) {
  width: 100%;
  margin: 1.75em 0;
  border-collapse: collapse;
  border-radius: 0.5rem;
  overflow: hidden;
  font-size: 0.9em;
}
.prose :deep(th) {
  padding: 0.75rem 1rem;
  text-align: left;
  font-weight: 600;
  background: #f8fafc;
  border-bottom: 2px solid #e2e8f0;
}
.dark .prose :deep(th) {
  background: #1e293b;
  border-bottom-color: #334155;
}
.prose :deep(td) {
  padding: 0.75rem 1rem;
  border-bottom: 1px solid #f1f5f9;
}
.dark .prose :deep(td) {
  border-bottom-color: #1e293b;
}

.prose :deep(hr) {
  border: none;
  height: 1px;
  background: #e5e7eb;
  margin: 2.5em 0;
}
.dark .prose :deep(hr) {
  background: #334155;
}

/* 代码块滚动条 */
.prose :deep(pre)::-webkit-scrollbar { height: 6px; }
.prose :deep(pre)::-webkit-scrollbar-track { background: #1e293b; }
.prose :deep(pre)::-webkit-scrollbar-thumb { background: #475569; border-radius: 3px; }

/* 页面入场动画 */
.article-page {
  animation: fadeUp 0.4s ease-out;
}
@keyframes fadeUp {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}

/* ==================== 三栏布局 ==================== */
.article-layout {
  display: flex;
  justify-content: center;
  gap: 1.5rem;
  max-width: 1280px;
  margin: 0 auto;
  padding: 2rem 1rem;
}

/* 左栏：互动按钮 */
.article-left-col {
  width: 64px;
  flex-shrink: 0;
  display: none;
}

@media (min-width: 1200px) {
  .article-left-col {
    display: block;
  }
}

.side-actions-sticky {
  position: sticky;
  top: 100px;
}

.side-actions-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  border-radius: 1.25rem;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
  border: 1px solid rgba(229, 231, 235, 0.6);
}

.dark .side-actions-inner {
  background: rgba(30, 41, 59, 0.95);
  border-color: rgba(51, 65, 85, 0.6);
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.25);
}

.side-action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  width: 48px;
  height: 48px;
  border-radius: 0.875rem;
  border: none;
  background: transparent;
  color: #9ca3af;
  cursor: pointer;
  transition: all 0.2s;
}

.side-action-btn:hover {
  background: #f3f4f6;
  color: #6366f1;
}

.dark .side-action-btn:hover {
  background: #334155;
  color: #818cf8;
}

.side-action-btn.active {
  color: #ef4444;
  background: #fef2f2;
}

.dark .side-action-btn.active {
  color: #f87171;
  background: rgba(239, 68, 68, 0.15);
}

.side-action-btn.active-amber {
  color: #f59e0b;
  background: #fffbeb;
}

.dark .side-action-btn.active-amber {
  color: #fbbf24;
  background: rgba(245, 158, 11, 0.15);
}

.side-action-count {
  font-size: 10px;
  font-weight: 600;
  line-height: 1;
}

.side-action-divider {
  width: 24px;
  height: 1px;
  background: #e5e7eb;
  margin: 4px 0;
}

.dark .side-action-divider {
  background: #475569;
}

/* 中栏：文章主体 */
.article-main-col {
  flex: 1;
  min-width: 0;
  max-width: 56rem;
}

/* 右栏：作者卡片 + 目录 */
.article-right-col {
  width: 280px;
  flex-shrink: 0;
  display: none;
}

@media (min-width: 1200px) {
  .article-right-col {
    display: block;
  }
}

.side-right-sticky {
  position: sticky;
  top: 100px;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

/* 作者卡片 */
.side-author-card {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-radius: 1rem;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
  border: 1px solid rgba(229, 231, 235, 0.5);
  padding: 1.25rem;
}

.dark .side-author-card {
  background: rgba(30, 41, 59, 0.95);
  border-color: rgba(51, 65, 85, 0.5);
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.25);
}

.side-author-header {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  cursor: pointer;
  margin-bottom: 1rem;
}

.side-author-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.side-author-name {
  font-size: 0.9375rem;
  font-weight: 700;
  color: #1e293b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.2s;
}

.side-author-header:hover .side-author-name {
  color: #6366f1;
}

.dark .side-author-name {
  color: #f1f5f9;
}

.dark .side-author-header:hover .side-author-name {
  color: #818cf8;
}

.side-author-level {
  font-size: 0.6875rem;
  font-weight: 600;
  color: #6366f1;
  background: #eef2ff;
  padding: 1px 8px;
  border-radius: 6px;
  width: fit-content;
}

.dark .side-author-level {
  color: #818cf8;
  background: rgba(99, 102, 241, 0.15);
}

.side-author-btn {
  width: 100%;
  padding: 0.5rem;
  border: 1px solid #e5e7eb;
  border-radius: 0.75rem;
  background: transparent;
  color: #6b7280;
  font-size: 0.8125rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.side-author-btn:hover {
  border-color: #6366f1;
  color: #6366f1;
  background: #eef2ff;
}

.dark .side-author-btn {
  border-color: #475569;
  color: #94a3b8;
}

.dark .side-author-btn:hover {
  border-color: #818cf8;
  color: #818cf8;
  background: rgba(99, 102, 241, 0.1);
}

/* 大屏隐藏底部互动栏（左侧栏替代） */
@media (min-width: 1200px) {
  .article-bottom-actions {
    display: none;
  }
}
</style>
