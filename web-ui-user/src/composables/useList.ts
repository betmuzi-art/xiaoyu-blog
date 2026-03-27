import { ref, computed, type Ref } from 'vue';
import { ElMessage } from 'element-plus';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

/**
 * 列表加载选项
 */
export interface UseListOptions<T> {
  /** 是否立即加载（默认 true） */
  immediate?: boolean;
  /** 初始页码（默认 1） */
  initialPage?: number;
  /** 每页大小（默认 10） */
  pageSize?: number;
  /** 成功回调 */
  onSuccess?: (data: T[]) => void;
  /** 错误回调 */
  onError?: (error: any) => void;
  /** 错误提示消息 */
  errorMessage?: string;
  /** 是否自动提取 API 数据（默认 true） */
  extractData?: boolean;
}

/**
 * 通用列表加载 Composable
 * 支持分页、加载更多、刷新等功能
 * 
 * @example
 * ```ts
 * const { 
 *   loading, 
 *   list, 
 *   hasMore, 
 *   loadMore, 
 *   refresh 
 * } = useList(
 *   (page, size) => getMessageList({ page, size }),
 *   {
 *     pageSize: 20,
 *     errorMessage: '加载列表失败'
 *   }
 * );
 * ```
 */
export function useList<T>(
  fetchFn: (page: number, pageSize: number) => Promise<any>,
  options: UseListOptions<T> = {}
) {
  const {
    immediate = true,
    initialPage = 1,
    pageSize = 10,
    onSuccess,
    onError,
    errorMessage = '加载失败，请重试',
    extractData = true
  } = options;

  const loading = ref(false);
  const list = ref<T[]>([]) as Ref<T[]>;
  const currentPage = ref(initialPage);
  const total = ref(0);
  const error = ref<any>(null);

  /**
   * 是否还有更多数据
   */
  const hasMore = computed(() => {
    return list.value.length < total.value;
  });

  /**
   * 是否为空列表
   */
  const isEmpty = computed(() => {
    return !loading.value && list.value.length === 0;
  });

  /**
   * 加载数据
   */
  const load = async (page: number = currentPage.value, append: boolean = false) => {
    loading.value = true;
    error.value = null;

    try {
      const response = await fetchFn(page, pageSize);
      
      let data: any;
      if (extractData) {
        data = extractApiData(response);
      } else {
        data = response;
      }

      // 处理分页数据
      if (data && typeof data === 'object' && 'records' in data) {
        // PageResult 格式
        const records = data.records || [];
        total.value = data.total || 0;
        
        if (append) {
          list.value = [...list.value, ...records];
        } else {
          list.value = records;
        }
      } else if (Array.isArray(data)) {
        // 数组格式
        if (append) {
          list.value = [...list.value, ...data];
        } else {
          list.value = data;
        }
        
        // 如果返回的数据少于 pageSize，说明没有更多了
        if (data.length < pageSize) {
          total.value = list.value.length;
        } else {
          total.value = list.value.length + 1; // 假设还有更多
        }
      }

      currentPage.value = page;
      onSuccess?.(list.value);
      
      return list.value;
    } catch (err: unknown) {
      error.value = err;
      console.error('列表加载失败:', err);
      
      const message = resolveErrorMessage(err, errorMessage);
      ElMessage.error(message);
      
      onError?.(err);
      
      throw err;
    } finally {
      loading.value = false;
    }
  };

  /**
   * 加载更多
   */
  const loadMore = async () => {
    if (loading.value || !hasMore.value) {
      return;
    }
    
    await load(currentPage.value + 1, true);
  };

  /**
   * 刷新列表（重新加载第一页）
   */
  const refresh = async () => {
    currentPage.value = initialPage;
    await load(initialPage, false);
  };

  /**
   * 重置列表
   */
  const reset = () => {
    list.value = [];
    currentPage.value = initialPage;
    total.value = 0;
    error.value = null;
  };

  // 立即加载
  if (immediate) {
    load();
  }

  return {
    /** 加载状态 */
    loading,
    /** 列表数据 */
    list,
    /** 当前页码 */
    currentPage,
    /** 总数 */
    total,
    /** 错误信息 */
    error,
    /** 是否还有更多 */
    hasMore,
    /** 是否为空 */
    isEmpty,
    /** 加载数据 */
    load,
    /** 加载更多 */
    loadMore,
    /** 刷新列表 */
    refresh,
    /** 重置列表 */
    reset
  };
}
