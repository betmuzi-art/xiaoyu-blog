<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { Library, ArrowLeft, Search } from 'lucide-vue-next';
import { getHotColumns, type PersonalColumnVO } from '@/api/content/column';
import { extractApiData } from '@/utils/api-helper';
import ColumnCard from '@/views/content/components/ColumnCard.vue';
import ColumnCardSkeleton from '@/views/content/components/ColumnCardSkeleton.vue';
import { ANIMATION_DELAYS } from '@/constants';

const router = useRouter();

// 数据
const columns = ref<PersonalColumnVO[]>([]);
const loading = ref(true);
const searchKeyword = ref('');

// 搜索过滤后的专栏列表
const filteredColumns = computed(() => {
  if (!searchKeyword.value.trim()) return columns.value;
  const keyword = searchKeyword.value.trim().toLowerCase();
  return columns.value.filter(
    col =>
      col.name.toLowerCase().includes(keyword) ||
      col.description?.toLowerCase().includes(keyword) ||
      col.authorName?.toLowerCase().includes(keyword)
  );
});

// 加载全部热门专栏
const loadColumns = async () => {
  loading.value = true;
  try {
    const res = await getHotColumns(100);
    columns.value = extractApiData(res);
  } catch (error) {
    console.error('加载专栏列表失败:', error);
  } finally {
    loading.value = false;
  }
};

// 查看专栏详情
const viewColumn = (columnId: number) => {
  router.push(`/blog/column/${columnId}`);
};

// 订阅状态变更回调（ColumnCard 内部已处理 API 调用）
const handleSubscribeChange = (columnId: number, subscribed: boolean) => {
  // ColumnCard 已经更新了 column 对象的状态，这里无需额外操作
};

// 返回
const goBack = () => {
  router.back();
};

onMounted(() => {
  loadColumns();
});
</script>

<template>
  <div class="min-h-screen pb-12">
    <!-- 顶部横幅 -->
    <div class="bg-white dark:bg-slate-800/60 border-b border-gray-100 dark:border-slate-700/50">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <!-- 返回按钮 -->
        <button
          @click="goBack"
          class="flex items-center gap-2 px-3 py-1.5 mb-5 text-gray-500 dark:text-slate-400 hover:text-gray-700 dark:hover:text-slate-200 hover:bg-gray-100 dark:hover:bg-slate-700 rounded-lg transition-all text-sm"
        >
          <ArrowLeft class="w-4 h-4" />
          <span>返回</span>
        </button>

        <div class="flex items-center gap-3 mb-3">
          <div class="p-2 bg-purple-100 dark:bg-purple-900/30 rounded-xl">
            <Library class="w-6 h-6 text-purple-600 dark:text-purple-400" />
          </div>
          <h1 class="text-2xl font-bold text-gray-900 dark:text-white">全部专栏</h1>
        </div>
        <p class="text-gray-500 dark:text-slate-400 text-sm max-w-2xl">
          发现优质专栏，订阅感兴趣的内容，跟随作者一起学习成长
        </p>

        <!-- 搜索框 -->
        <div class="mt-5 max-w-md">
          <div class="relative">
            <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400 dark:text-slate-500" />
            <input
              v-model="searchKeyword"
              type="text"
              placeholder="搜索专栏名称、描述或作者..."
              class="w-full pl-10 pr-4 py-2 bg-gray-50 dark:bg-slate-700/50 border border-gray-200 dark:border-slate-600 rounded-xl text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-purple-500/20 focus:border-purple-300 dark:focus:border-purple-500 transition-all text-sm"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- 专栏列表 -->
    <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 mt-8">
      <!-- 统计信息 -->
      <div class="flex items-center justify-between mb-6">
        <p class="text-sm text-gray-500 dark:text-slate-400">
          共 <span class="font-semibold text-gray-900 dark:text-white">{{ filteredColumns.length }}</span> 个专栏
        </p>
      </div>

      <!-- 加载骨架 -->
      <div v-if="loading" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-5">
        <ColumnCardSkeleton v-for="i in 8" :key="i" />
      </div>

      <!-- 专栏网格 -->
      <div v-else-if="filteredColumns.length > 0" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-5">
        <ColumnCard
          v-for="(column, index) in filteredColumns"
          :key="column.id"
          :column="column"
          @click="viewColumn"
          @subscribe-change="handleSubscribeChange"
          class="animate-list-item"
          :style="{ animationDelay: `${index * ANIMATION_DELAYS.LIST_ITEM_STAGGER}ms` }"
        />
      </div>

      <!-- 空状态 -->
      <div v-else class="text-center py-20">
        <div class="inline-flex items-center justify-center w-20 h-20 bg-gray-100 dark:bg-slate-800 rounded-full mb-4">
          <Library class="w-10 h-10 text-gray-300 dark:text-slate-600" />
        </div>
        <h3 class="text-lg font-bold text-gray-900 dark:text-white mb-2">
          {{ searchKeyword ? '没有找到匹配的专栏' : '暂无专栏' }}
        </h3>
        <p class="text-gray-500 dark:text-slate-400 text-sm">
          {{ searchKeyword ? '试试其他关键词吧' : '还没有人创建专栏' }}
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
@keyframes list-item-in {
  from {
    opacity: 0;
    transform: translateY(16px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-list-item {
  opacity: 0;
  animation: list-item-in 0.4s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}
</style>
