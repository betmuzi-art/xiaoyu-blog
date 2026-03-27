import { ElMessageBox } from 'element-plus';
import type { ElMessageBoxOptions } from 'element-plus';

/**
 * 确认对话框选项
 */
export interface UseConfirmOptions extends Partial<ElMessageBoxOptions> {
  /** 标题 */
  title?: string;
  /** 消息内容 */
  message?: string;
  /** 确认按钮文本 */
  confirmButtonText?: string;
  /** 取消按钮文本 */
  cancelButtonText?: string;
  /** 类型 */
  type?: 'success' | 'warning' | 'info' | 'error';
}

/**
 * 通用确认对话框 Composable
 * 
 * @example
 * ```ts
 * const { confirm } = useConfirm();
 * 
 * const handleDelete = async () => {
 *   const confirmed = await confirm({
 *     title: '确认删除',
 *     message: '确定要删除这条留言吗？',
 *     type: 'warning'
 *   });
 *   
 *   if (confirmed) {
 *     await deleteMessage(id);
 *   }
 * };
 * ```
 */
export function useConfirm() {
  /**
   * 显示确认对话框
   * @returns Promise<boolean> - true 表示确认，false 表示取消
   */
  const confirm = async (options: UseConfirmOptions = {}): Promise<boolean> => {
    const {
      title = '确认操作',
      message = '确定要执行此操作吗？',
      confirmButtonText = '确定',
      cancelButtonText = '取消',
      type = 'warning',
      ...restOptions
    } = options;

    try {
      await ElMessageBox.confirm(message, title, {
        confirmButtonText,
        cancelButtonText,
        type,
        ...restOptions
      });
      return true;
    } catch (error) {
      // 用户点击取消或关闭
      return false;
    }
  };

  /**
   * 显示删除确认对话框
   */
  const confirmDelete = async (itemName: string = '此项'): Promise<boolean> => {
    return confirm({
      title: '确认删除',
      message: `确定要删除${itemName}吗？此操作不可恢复。`,
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    });
  };

  /**
   * 显示警告确认对话框
   */
  const confirmWarning = async (message: string, title: string = '警告'): Promise<boolean> => {
    return confirm({
      title,
      message,
      type: 'warning'
    });
  };

  /**
   * 显示信息确认对话框
   */
  const confirmInfo = async (message: string, title: string = '提示'): Promise<boolean> => {
    return confirm({
      title,
      message,
      type: 'info'
    });
  };

  return {
    /** 通用确认对话框 */
    confirm,
    /** 删除确认对话框 */
    confirmDelete,
    /** 警告确认对话框 */
    confirmWarning,
    /** 信息确认对话框 */
    confirmInfo
  };
}
