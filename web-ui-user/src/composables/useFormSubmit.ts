import { ref, type Ref } from 'vue';
import { ElMessage } from 'element-plus';
import type { FormInstance } from 'element-plus';
import { resolveErrorMessage } from '@/utils/api-helper';

/**
 * 表单提交选项
 */
export interface UseFormSubmitOptions {
  /** 成功回调 */
  onSuccess?: () => void;
  /** 错误回调 */
  onError?: (error: any) => void;
  /** 成功提示消息 */
  successMessage?: string;
  /** 错误提示消息 */
  errorMessage?: string;
  /** 是否在成功后重置表单 */
  resetOnSuccess?: boolean;
}

/**
 * 通用表单提交 Composable
 * 
 * @example
 * ```ts
 * const { submitting, submit } = useFormSubmit(
 *   formRef,
 *   async (data) => {
 *     await createMessage(data);
 *   },
 *   {
 *     successMessage: '发布成功',
 *     onSuccess: () => {
 *       emit('close');
 *     }
 *   }
 * );
 * 
 * // 在模板中使用
 * <el-button @click="submit(formData)" :loading="submitting">提交</el-button>
 * ```
 */
export function useFormSubmit<T = any>(
  formRef: Ref<FormInstance | undefined>,
  submitFn: (data: T) => Promise<any>,
  options: UseFormSubmitOptions = {}
) {
  const {
    onSuccess,
    onError,
    successMessage,
    errorMessage = '操作失败，请重试',
    resetOnSuccess = false
  } = options;

  const submitting = ref(false);

  /**
   * 提交表单
   */
  const submit = async (formData: T): Promise<boolean> => {
    if (!formRef.value) {
      console.warn('表单引用不存在');
      return false;
    }

    try {
      // 验证表单
      const valid = await formRef.value.validate();
      if (!valid) {
        return false;
      }

      submitting.value = true;

      // 执行提交函数
      await submitFn(formData);

      // 显示成功消息
      if (successMessage) {
        ElMessage.success(successMessage);
      }

      // 重置表单
      if (resetOnSuccess) {
        formRef.value.resetFields();
      }

      // 成功回调
      onSuccess?.();

      return true;
    } catch (error: unknown) {
      console.error('表单提交失败:', error);

      // 显示错误消息
      const message = resolveErrorMessage(error, errorMessage);
      ElMessage.error(message);

      // 错误回调
      onError?.(error);

      return false;
    } finally {
      submitting.value = false;
    }
  };

  /**
   * 提交表单（不验证）
   * 用于某些特殊场景
   */
  const submitWithoutValidation = async (formData: T): Promise<boolean> => {
    try {
      submitting.value = true;
      await submitFn(formData);

      if (successMessage) {
        ElMessage.success(successMessage);
      }

      onSuccess?.();
      return true;
    } catch (error: unknown) {
      console.error('表单提交失败:', error);
      const message = resolveErrorMessage(error, errorMessage);
      ElMessage.error(message);
      onError?.(error);
      return false;
    } finally {
      submitting.value = false;
    }
  };

  return {
    /** 提交状态 */
    submitting,
    /** 提交表单 */
    submit,
    /** 提交表单（不验证） */
    submitWithoutValidation
  };
}
