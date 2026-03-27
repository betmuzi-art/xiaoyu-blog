/**
 * 防抖 Composable
 * 使用 VueUse 的 useDebounceFn 实现
 * 
 * @example
 * ```ts
 * import { useDebounceFn } from '@vueuse/core'
 * 
 * const debouncedSearch = useDebounceFn((keyword: string) => {
 *   performSearch(keyword)
 * }, 300)
 * ```
 */

import { ref, watch, onUnmounted } from 'vue';

/**
 * @deprecated 推荐使用 @vueuse/core 的 useDebounceFn
 */
export function useDebounce<T>(value: T, delay: number = 500) {
  const debouncedValue = ref(value) as any;
  let timeout: ReturnType<typeof setTimeout> | undefined;

  watch(
    () => value,
    (newValue) => {
      if (timeout) {
        clearTimeout(timeout);
      }
      timeout = setTimeout(() => {
        debouncedValue.value = newValue;
      }, delay);
    },
    { immediate: false }
  );

  // 组件卸载时清理定时器
  onUnmounted(() => {
    if (timeout) {
      clearTimeout(timeout);
    }
  });

  return debouncedValue;
}
