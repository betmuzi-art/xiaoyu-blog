<script setup lang="ts">
import { ref, watch } from 'vue';
import { Search, PenSquare, X } from 'lucide-vue-next';
import { usePermission } from '@/composables/usePermission';

interface Props {
  searchQuery: string;
}

interface Emits {
  (e: 'update:searchQuery', value: string): void;
  (e: 'search', keyword: string): void;
  (e: 'clear'): void;
  (e: 'publish'): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const { hasPermission, isLoggedIn } = usePermission();

const inputRef = ref<HTMLInputElement | null>(null);
let debounceTimer: ReturnType<typeof setTimeout> | undefined;

// 输入处理（带防抖自动搜索）
const handleInput = (e: Event) => {
  const value = (e.target as HTMLInputElement).value;
  emit('update:searchQuery', value);

  if (debounceTimer) clearTimeout(debounceTimer);
  debounceTimer = setTimeout(() => {
    emit('search', value);
  }, 400);
};

// 回车立即搜索
const handleKeydown = (e: KeyboardEvent) => {
  if (e.key === 'Enter') {
    if (debounceTimer) clearTimeout(debounceTimer);
    emit('search', props.searchQuery);
  }
};

// 清除搜索
const handleClear = () => {
  emit('update:searchQuery', '');
  emit('clear');
  inputRef.value?.focus();
};
</script>

<template>
  <div class="space-y-3">
    <!-- 搜索框 -->
    <div class="relative group">
      <Search class="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400 dark:text-slate-500 pointer-events-none transition-colors group-focus-within:text-indigo-500 dark:group-focus-within:text-indigo-400" />
      <input
        ref="inputRef"
        :value="searchQuery"
        @input="handleInput"
        @keydown="handleKeydown"
        type="text"
        placeholder="搜索文章标题、摘要..."
        class="w-full pl-10 pr-9 py-2.5 bg-white dark:bg-slate-800/60 border border-gray-200 dark:border-slate-700/50 rounded-xl text-sm text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-300 dark:focus:border-indigo-600 transition-all shadow-sm"
      />
      <!-- 清除按钮 -->
      <button
        v-if="searchQuery"
        @click="handleClear"
        class="absolute right-3 top-1/2 -translate-y-1/2 p-0.5 text-gray-400 dark:text-slate-500 hover:text-gray-600 dark:hover:text-slate-300 transition-colors rounded-full hover:bg-gray-100 dark:hover:bg-slate-700"
      >
        <X class="w-3.5 h-3.5" />
      </button>
    </div>
    
    <!-- 发布按钮（需要 article:publish 权限） -->
    <el-tooltip
      :content="!hasPermission('article:publish') ? '您的角色暂无发布文章权限' : ''"
      :disabled="hasPermission('article:publish')"
      placement="bottom"
    >
      <button
        v-if="isLoggedIn"
        @click="hasPermission('article:publish') && emit('publish')"
        :class="[
          'w-full flex items-center justify-center gap-2 px-4 py-2.5 font-medium text-sm rounded-xl shadow-sm transition-all',
          hasPermission('article:publish')
            ? 'bg-gray-900 dark:bg-white hover:bg-gray-800 dark:hover:bg-gray-100 text-white dark:text-gray-900 hover:shadow-md cursor-pointer'
            : 'bg-gray-300 dark:bg-slate-600 text-gray-500 dark:text-slate-400 cursor-not-allowed'
        ]"
      >
        <PenSquare class="w-4 h-4" />
        <span>写文章</span>
      </button>
    </el-tooltip>
  </div>
</template>