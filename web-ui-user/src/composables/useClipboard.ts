import { ref, computed } from 'vue';
import { ElMessage } from 'element-plus';
import { normalizeError } from '@/utils/api-helper';

/**
 * 剪贴板选项
 */
export interface UseClipboardOptions {
  /** 成功提示消息 */
  successMessage?: string;
  /** 错误提示消息 */
  errorMessage?: string;
  /** 是否显示提示消息，默认 true */
  showMessage?: boolean;
}

/**
 * 剪贴板 Composable
 * 提供复制文本到剪贴板的功能
 * 
 * @example
 * ```ts
 * const { copy, copied, isSupported } = useClipboard();
 * 
 * const handleCopy = async () => {
 *   await copy('要复制的文本');
 *   if (copied.value) {
 *     console.log('复制成功');
 *   }
 * };
 * ```
 */
export function useClipboard(options: UseClipboardOptions = {}) {
  const {
    successMessage = '复制成功',
    errorMessage = '复制失败',
    showMessage = true
  } = options;

  const copied = ref(false);
  const error = ref<Error | null>(null);

  /**
   * 检查是否支持剪贴板 API
   */
  const isSupported = computed(() => {
    return (
      typeof navigator !== 'undefined' &&
      'clipboard' in navigator &&
      'writeText' in navigator.clipboard
    );
  });

  /**
   * 复制文本到剪贴板
   */
  const copy = async (text: string): Promise<boolean> => {
    copied.value = false;
    error.value = null;

    try {
      if (isSupported.value) {
        // 使用现代 Clipboard API
        await navigator.clipboard.writeText(text);
      } else {
        // 降级方案：使用 execCommand
        const textarea = document.createElement('textarea');
        textarea.value = text;
        textarea.style.position = 'fixed';
        textarea.style.opacity = '0';
        document.body.appendChild(textarea);
        textarea.select();
        
        const success = document.execCommand('copy');
        document.body.removeChild(textarea);
        
        if (!success) {
          throw new Error('execCommand 复制失败');
        }
      }

      copied.value = true;

      if (showMessage) {
        ElMessage.success(successMessage);
      }

      // 2秒后重置状态
      setTimeout(() => {
        copied.value = false;
      }, 2000);

      return true;
    } catch (err: unknown) {
      error.value = normalizeError(err, errorMessage);
      console.error('复制失败:', err);

      if (showMessage) {
        ElMessage.error(errorMessage);
      }

      return false;
    }
  };

  return {
    /** 是否已复制 */
    copied,
    /** 错误信息 */
    error,
    /** 是否支持剪贴板 API */
    isSupported,
    /** 复制文本 */
    copy
  };
}

/**
 * 快捷复制函数
 * 
 * @example
 * ```ts
 * import { copyToClipboard } from '@/composables/useClipboard';
 * 
 * copyToClipboard('要复制的文本');
 * ```
 */
export async function copyToClipboard(
  text: string,
  options: UseClipboardOptions = {}
): Promise<boolean> {
  const { copy } = useClipboard(options);
  return await copy(text);
}
