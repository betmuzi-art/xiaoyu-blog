import { ref, type Ref } from 'vue';
import { ElMessage } from 'element-plus';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

/**
 * 异步数据加载选项
 */
export interface UseAsyncDataOptions<T> {
  /** 是否立即执行（默认 true） */
  immediate?: boolean;
  /** 成功回调 */
  onSuccess?: (data: T) => void;
  /** 错误回调 */
  onError?: (error: any) => void;
  /** 错误提示消息 */
  errorMessage?: string;
  /** 是否自动提取 API 数据（默认 true） */
  extractData?: boolean;
}

/**
 * 通用异步数据加载 Composable
 * 
 * @example
 * ```ts
 * const { loading, data, error, execute, refresh } = useAsyncData(
 *   () => getFriendList(),
 *   {
 *     errorMessage: '加载好友列表失败'
 *   }
 * );
 * ```
 */
export function useAsyncData<T>(
  fetchFn: () => Promise<any>,
  options: UseAsyncDataOptions<T> = {}
) {
  const {
    immediate = true,
    onSuccess,
    onError,
    errorMessage = '加载失败，请重试',
    extractData = true
  } = options;

  const loading = ref(false);
  const data = ref<T | null>(null) as Ref<T | null>;
  const error = ref<any>(null);

  /**
   * 执行数据加载
   */
  const execute = async () => {
    loading.value = true;
    error.value = null;

    try {
      const response = await fetchFn();
      
      // 自动提取 API 数据
      data.value = extractData ? extractApiData(response) : response;
      
      // 成功回调
      onSuccess?.(data.value as T);
      
      return data.value;
    } catch (err: unknown) {
      error.value = err;
      console.error('数据加载失败:', err);
      
      // 显示错误消息
      const message = resolveErrorMessage(err, errorMessage);
      ElMessage.error(message);
      
      // 错误回调
      onError?.(err);
      
      throw err;
    } finally {
      loading.value = false;
    }
  };

  // 立即执行
  if (immediate) {
    execute();
  }

  return {
    /** 加载状态 */
    loading,
    /** 数据 */
    data,
    /** 错误信息 */
    error,
    /** 执行加载 */
    execute,
    /** 刷新数据（execute 的别名） */
    refresh: execute
  };
}
