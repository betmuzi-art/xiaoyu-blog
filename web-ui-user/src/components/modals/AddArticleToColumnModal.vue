<script setup lang="ts">
import { ref, watch, computed } from 'vue';
import { X, Search, Plus, Check, BookOpen, Loader2 } from 'lucide-vue-next';
import { getUserArticles, type ArticleBriefVO } from '@/api/content/article';
import { addArticleToColumn } from '@/api/content/column';
import { useUserStore } from '@/stores/user';
import { useToast } from '@/composables/useToast';
import { extractApiData, isApiSuccess } from '@/utils/api-helper';

interface Props {
  modelValue?: boolean;
  columnId: number;
  /** 已在专栏中的文章ID列表，用于标记已添加状态 */
  existingArticleIds?: number[];
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void;
  (e: 'close'): void;
  (e: 'success'): void;
}

const props = withDefaults(defineProps<Props>(), {
  existingArticleIds: () => []
});
const emit = defineEmits<Emits>();
const userStore = useUserStore();
const toast = useToast();

const articles = ref<ArticleBriefVO[]>([]);
const loading = ref(false);
const searchKeyword = ref('');
const addingId = ref<number | null>(null);

// 已添加到专栏的文章ID集合（包含初始已有的 + 本次新添加的）
const addedIds = ref<Set<number>>(new Set());

// 搜索过滤
const filteredArticles = computed(() => {
  if (!searchKeyword.value.trim()) return articles.value;
  const kw = searchKeyword.value.trim().toLowerCase();
  return articles.value.filter(a => a.title.toLowerCase().includes(kw) || a.summary?.toLowerCase().includes(kw));
});

// 加载用户文章
const loadArticles = async () => {
  if (!userStore.userInfo?.id) return;
  loading.value = true;
  try {
    const res = await getUserArticles(userStore.userInfo.id, { page: 1, size: 200 });
    if (isApiSuccess(res)) {
      const data = extractApiData(res);
      articles.value = (data as any)?.records || data || [];
    }
  } catch (error) {
    console.error('加载文章列表失败:', error);
  } finally {
    loading.value = false;
  }
};

// 监听弹窗打开
watch(() => props.modelValue, (val) => {
  if (val) {
    addedIds.value = new Set(props.existingArticleIds);
    searchKeyword.value = '';
    loadArticles();
  }
});

const isAdded = (articleId: number) => addedIds.value.has(articleId);

const handleAdd = async (articleId: number) => {
  if (addingId.value || isAdded(articleId)) return;
  addingId.value = articleId;
  try {
    await addArticleToColumn(props.columnId, articleId);
    addedIds.value.add(articleId);
    toast.success('已添加到专栏');
  } catch (error: unknown) {
    // request.ts 已统一处理
  } finally {
    addingId.value = null;
  }
};

const handleClose = () => {
  emit('close');
  emit('update:modelValue', false);
  // 如果有新添加的文章，通知父组件刷新
  if (addedIds.value.size > props.existingArticleIds.length) {
    emit('success');
  }
};
</script>

<template>
  <transition name="modal-fade">
    <div v-if="modelValue" class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
      <div class="bg-white dark:bg-slate-800 rounded-2xl shadow-2xl w-full max-w-2xl max-h-[80vh] overflow-hidden flex flex-col">
        <!-- 头部 -->
        <div class="flex items-center justify-between px-6 py-4 border-b border-gray-200 dark:border-slate-700">
          <h2 class="text-xl font-bold text-gray-900 dark:text-white">添加文章到专栏</h2>
          <button @click="handleClose" class="w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 dark:hover:bg-slate-700 text-gray-500 dark:text-slate-400 transition-colors">
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- 搜索框 -->
        <div class="px-6 py-3 border-b border-gray-100 dark:border-slate-700">
          <div class="relative">
            <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400 dark:text-slate-500" />
            <input v-model="searchKeyword" type="text" placeholder="搜索你的文章..."
              class="w-full pl-10 pr-4 py-2 bg-gray-50 dark:bg-slate-700/50 border border-gray-200 dark:border-slate-600 rounded-xl text-sm text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-rose-500/20 focus:border-rose-300 dark:focus:border-rose-500 transition-all" />
          </div>
        </div>

        <!-- 文章列表 -->
        <div class="flex-1 overflow-y-auto">
          <div v-if="loading" class="flex items-center justify-center py-16">
            <Loader2 class="w-8 h-8 text-rose-400 animate-spin" />
          </div>
          <div v-else-if="filteredArticles.length > 0" class="divide-y divide-gray-100 dark:divide-slate-700/50">
            <div v-for="article in filteredArticles" :key="article.id"
              class="flex items-center gap-3 px-6 py-3 hover:bg-rose-50/50 dark:hover:bg-rose-900/10 transition-colors">
              <!-- 封面缩略图 -->
              <div class="w-16 h-12 rounded-lg overflow-hidden bg-gray-100 dark:bg-slate-700 flex-shrink-0">
                <img v-if="article.cover" :src="article.cover" class="w-full h-full object-cover" />
                <div v-else class="w-full h-full flex items-center justify-center">
                  <BookOpen class="w-5 h-5 text-gray-300 dark:text-slate-600" />
                </div>
              </div>
              <!-- 文章信息 -->
              <div class="flex-1 min-w-0">
                <h4 class="text-sm font-medium text-gray-900 dark:text-white truncate">{{ article.title }}</h4>
                <p class="text-xs text-gray-400 dark:text-slate-500 truncate mt-0.5">{{ article.summary }}</p>
              </div>
              <!-- 添加按钮 -->
              <button @click="handleAdd(article.id)" :disabled="isAdded(article.id) || addingId === article.id"
                :class="[
                  'flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-medium transition-all flex-shrink-0',
                  isAdded(article.id)
                    ? 'bg-green-50 dark:bg-green-900/20 text-green-600 dark:text-green-400 cursor-default'
                    : 'bg-rose-50 dark:bg-rose-900/20 text-rose-600 dark:text-rose-400 hover:bg-rose-100 dark:hover:bg-rose-900/40',
                  addingId === article.id ? 'opacity-60 cursor-wait' : ''
                ]">
                <Loader2 v-if="addingId === article.id" class="w-3 h-3 animate-spin" />
                <Check v-else-if="isAdded(article.id)" class="w-3 h-3" />
                <Plus v-else class="w-3 h-3" />
                {{ isAdded(article.id) ? '已添加' : '添加' }}
              </button>
            </div>
          </div>
          <div v-else class="text-center py-16 text-gray-400 dark:text-slate-500">
            <BookOpen class="w-10 h-10 mx-auto mb-3 opacity-30" />
            <p class="text-sm">{{ searchKeyword ? '没有找到匹配的文章' : '你还没有发布过文章' }}</p>
          </div>
        </div>

        <!-- 底部 -->
        <div class="flex items-center justify-between px-6 py-3 border-t border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-900/50">
          <p class="text-xs text-gray-500 dark:text-slate-400">
            已添加 {{ addedIds.size }} 篇文章
          </p>
          <button @click="handleClose"
            class="px-5 py-2 bg-gradient-to-r from-rose-500 to-pink-500 hover:from-rose-600 hover:to-pink-600 text-white text-sm font-medium rounded-lg transition-all">
            完成
          </button>
        </div>
      </div>
    </div>
  </transition>
</template>

<style scoped>
.modal-fade-enter-active, .modal-fade-leave-active { transition: opacity 0.3s ease; }
.modal-fade-enter-from, .modal-fade-leave-to { opacity: 0; }
</style>