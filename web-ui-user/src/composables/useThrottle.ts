/**
 * 节流 Composable
 * 使用 VueUse 的 useThrottleFn 实现
 * 
 * @example
 * ```ts
 * import { useThrottleFn } from '@vueuse/core'
 * 
 * const throttledScroll = useThrottleFn(() => {
 *   handleScroll()
 * }, 200)
 * ```
 */

import { ref, customRef } from 'vue';

/**
 * 节流选项
 */
export interface UseThrottleOptions {
  /** 延迟时间（毫秒），默认 300 */
  delay?: number;
  /** 是否在首次调用时立即执行，默认 true */
  leading?: boolean;
  /** 是否在最后一次调用后执行，默认 false */
  trailing?: boolean;
}

/**
 * 节流函数
 * @deprecated 推荐使用 @vueuse/core 的 useThrottleFn
 */
export function useThrottle<T extends (...args: any[]) => any>(
  fn: T,
  options: UseThrottleOptions = {}
): {
  throttledFn: T;
  cancel: () => void;
} {
  const { delay = 300, leading = true, trailing = false } = options;

  let lastCallTime = 0;
  let timer: ReturnType<typeof setTimeout> | null = null;
  let lastArgs: any[] | null = null;

  const throttledFn = ((...args: any[]) => {
    const now = Date.now();
    const timeSinceLastCall = now - lastCallTime;

    lastArgs = args;

    // 首次调用或超过延迟时间
    if (leading && (lastCallTime === 0 || timeSinceLastCall >= delay)) {
      lastCallTime = now;
      fn(...args);
      return;
    }

    // 设置定时器，在延迟后执行
    if (trailing && !timer) {
      timer = setTimeout(() => {
        lastCallTime = Date.now();
        timer = null;
        if (lastArgs) {
          fn(...lastArgs);
          lastArgs = null;
        }
      }, delay - timeSinceLastCall);
    }
  }) as T;

  const cancel = () => {
    if (timer) {
      clearTimeout(timer);
      timer = null;
    }
    lastCallTime = 0;
    lastArgs = null;
  };

  return {
    throttledFn,
    cancel
  };
}

/**
 * 节流 Ref
 * 创建一个节流的响应式引用
 * @deprecated 推荐使用 @vueuse/core 的 useThrottledRef
 */
export function useThrottledRef<T>(value: T, delay = 300) {
  let timeout: ReturnType<typeof setTimeout> | null = null;
  let lastUpdateTime = 0;

  return customRef<T>((track, trigger) => {
    return {
      get() {
        track();
        return value;
      },
      set(newValue: T) {
        const now = Date.now();
        const timeSinceLastUpdate = now - lastUpdateTime;

        if (timeout) {
          clearTimeout(timeout);
        }

        // 如果距离上次更新超过延迟时间，立即更新
        if (timeSinceLastUpdate >= delay) {
          value = newValue;
          lastUpdateTime = now;
          trigger();
        } else {
          // 否则延迟更新
          timeout = setTimeout(() => {
            value = newValue;
            lastUpdateTime = Date.now();
            trigger();
            timeout = null;
          }, delay - timeSinceLastUpdate);
        }
      }
    };
  });
}
