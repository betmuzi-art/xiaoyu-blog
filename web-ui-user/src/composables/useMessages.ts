import { ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { 
  getMessageList, 
  getMessageDetail,
  createMessage as createMessageApi, 
  deleteMessage as deleteMessageApi, 
  likeMessage as likeMessageApi 
} from '@/api/social/message';
import { extractApiData, getErrorStatus, resolveErrorMessage } from '@/utils/api-helper';
import { DEFAULT_PAGE_SIZE, DEFAULT_CURRENT_PAGE, MESSAGES, ANIMATION_DELAYS } from '@/constants';
import type { MessageVO, PageResult, ViewType } from '@/types';

/**
 * 留言管理 Composable
 * 
 * 职责：
 * 1. 管理留言列表状态（数据、加载、分页）
 * 2. 封装所有留言相关的业务逻辑（CRUD、点赞）
 * 3. 提供统一的错误处理和用户提示
 * 4. 让 View 层只需关注展示逻辑
 */
export function useMessages() {
  // ==================== 状态管理 ====================
  const messages = ref<MessageVO[]>([]);
  const isLoading = ref(false);
  const error = ref<string | null>(null);
  
  // 分页状态
  const currentPage = ref(DEFAULT_CURRENT_PAGE);
  const pageSize = ref(DEFAULT_PAGE_SIZE);
  const total = ref(0);
  const totalPages = ref(0);
  
  // 删除动画状态
  const deletingMessageId = ref<number | null>(null);
  
  // 查询参数缓存
  const lastParams = ref<{
    view?: ViewType;
    category?: string;
    keyword?: string;
  }>({});

  // ==================== 数据获取 ====================
  
  /**
   * 获取留言列表
   */
  const fetchMessages = async (params?: {
    view?: ViewType;
    category?: string;
    keyword?: string;
    page?: number;
    pageSize?: number;
  }) => {
    isLoading.value = true;
    error.value = null;
    
    // 更新查询参数
    if (params) {
      const { page, pageSize: size, ...otherParams } = params;
      lastParams.value = { ...otherParams };
      if (page !== undefined) currentPage.value = page;
      if (size !== undefined) pageSize.value = size;
    }
    
    try {
      const requestParams: any = {
        page: currentPage.value,
        pageSize: pageSize.value,
      };
      
      if (lastParams.value.category && lastParams.value.category !== '全部') {
        requestParams.category = lastParams.value.category;
      }
      if (lastParams.value.keyword) {
        requestParams.keyword = lastParams.value.keyword;
      }
      if (lastParams.value.view) {
        requestParams.viewType = lastParams.value.view;
      }
      
      const response = await getMessageList(requestParams);
      const data = extractApiData(response) as PageResult<MessageVO>;
      
      messages.value = data.records || [];
      total.value = data.total || 0;
      currentPage.value = data.current || DEFAULT_CURRENT_PAGE;
      pageSize.value = data.size || DEFAULT_PAGE_SIZE;
      totalPages.value = data.pages || 0;
      
      return messages.value;
    } catch (e: unknown) {
      error.value = resolveErrorMessage(e, MESSAGES.LOAD_FAILED);
      console.error('fetchMessages error:', e);
      messages.value = [];
      total.value = 0;
      throw e;
    } finally {
      isLoading.value = false;
    }
  };

  /**
   * 刷新单条留言（用于详情更新）
   */
  const refreshMessage = async (messageId: number) => {
    try {
      const response = await getMessageDetail(messageId);
      const updatedMessage = extractApiData(response) as MessageVO;
      
      // 更新列表中的留言
      const index = messages.value.findIndex(msg => msg.id === messageId);
      if (index !== -1) {
        messages.value[index] = updatedMessage;
      }
      
      return updatedMessage;
    } catch (e: unknown) {
      console.error(MESSAGES.REFRESH_MESSAGE_FAILED, e);
      throw e;
    }
  };

  // ==================== 点赞逻辑 ====================
  
  /**
   * 点赞/取消点赞（乐观更新 + 失败回滚）
   */
  const like = async (id: number, options?: { 
    showSuccessMessage?: boolean;
    onSuccess?: () => void;
  }) => {
    const msg = messages.value.find(m => m.id === id);
    if (!msg) return;

    // 保存原始状态用于回滚
    const originalState = { liked: msg.likedByCurrentUser, likes: msg.likes };

    // 乐观更新：立即更新 UI
    msg.likedByCurrentUser = !msg.likedByCurrentUser;
    msg.likes += msg.likedByCurrentUser ? 1 : -1;

    try {
      await likeMessageApi(id);
      
      if (options?.showSuccessMessage !== false) {
        ElMessage.success(MESSAGES.OPERATION_SUCCESS);
      }
      
      options?.onSuccess?.();
    } catch (e: unknown) {
      // 回滚到原始状态
      msg.likedByCurrentUser = originalState.liked;
      msg.likes = originalState.likes;

      error.value = resolveErrorMessage(e, MESSAGES.OPERATION_FAILED);
      ElMessage.error(MESSAGES.OPERATION_FAILED);
      throw e;
    }
  };

  /**
   * 专用于"我的点赞"页面的点赞处理（乐观更新 + 失败回滚）
   * 取消点赞时会从列表中移除
   */
  const likeInMyLikes = async (id: number) => {
    const msg = messages.value.find(m => m.id === id);
    if (!msg) return;

    // 保存原始状态用于回滚
    const originalState = { liked: msg.likedByCurrentUser, likes: msg.likes };
    const wasLiked = msg.likedByCurrentUser;

    // 乐观更新：立即更新 UI
    msg.likedByCurrentUser = !msg.likedByCurrentUser;
    msg.likes += msg.likedByCurrentUser ? 1 : -1;

    // 如果取消点赞，延迟移除以显示动画
    let removedMessages: MessageVO[] | null = null;
    let originalTotal: number | null = null;
    if (wasLiked) {
      removedMessages = [...messages.value];
      originalTotal = total.value;
      setTimeout(() => {
        messages.value = messages.value.filter(m => m.id !== id);
        total.value = Math.max(0, total.value - 1);
      }, 350);
    }

    try {
      await likeMessageApi(id);
      return wasLiked;
    } catch (e: unknown) {
      // 回滚到原始状态
      msg.likedByCurrentUser = originalState.liked;
      msg.likes = originalState.likes;

      // 如果取消点赞已经移除了列表项，恢复列表
      if (wasLiked && removedMessages) {
        messages.value = removedMessages.map(m => 
          m.id === id ? { ...m, likedByCurrentUser: originalState.liked, likes: originalState.likes } : m
        );
        if (originalTotal !== null) {
          total.value = originalTotal;
        }
      }

      error.value = resolveErrorMessage(e, MESSAGES.OPERATION_FAILED);
      ElMessage.error(MESSAGES.OPERATION_FAILED);
      throw e;
    }
  };

  // ==================== 删除逻辑 ====================
  
  /**
   * 删除留言（带确认对话框和动画）
   */
  const remove = async (id: number, options?: {
    onSuccess?: () => void;
  }) => {
    try {
      await ElMessageBox.confirm(
        MESSAGES.DELETE_CONFIRM_MESSAGE,
        MESSAGES.DELETE_CONFIRM_TITLE,
        {
          confirmButtonText: MESSAGES.DELETE_CONFIRM_BUTTON,
          cancelButtonText: MESSAGES.DELETE_CANCEL_BUTTON,
          type: 'warning',
          customClass: 'delete-confirm-dialog'
        }
      );
      
      // 触发删除动画
      deletingMessageId.value = id;
      
      // 延迟执行删除
      setTimeout(async () => {
        try {
          deletingMessageId.value = null;
          await deleteMessageApi(id);
          
          messages.value = messages.value.filter(m => m.id !== id);
          total.value = Math.max(0, total.value - 1);
          
          ElMessage({
            message: MESSAGES.DELETE_SUCCESS,
            type: 'success',
            customClass: 'delete-success-message',
            duration: 2000
          });
          
          options?.onSuccess?.();
        } catch (error: unknown) {
          deletingMessageId.value = null;
          // 403 权限错误已由 request.ts 拦截器显示了具体提示
          const status = getErrorStatus(error);
          if (status !== 403) {
            ElMessage.error(MESSAGES.DELETE_FAILED);
          }
        }
      }, ANIMATION_DELAYS.DELETE_OVERLAY);
      
    } catch (e: unknown) {
      if (e !== 'cancel') {
        ElMessage.error(MESSAGES.DELETE_FAILED);
      }
    }
  };

  // ==================== 创建逻辑 ====================
  
  /**
   * 创建留言
   * @returns true 表示发布成功，false 表示失败
   */
  const create = async (data: {
    content: string;
    categoryId: number;
    color: string;
  }): Promise<boolean> => {
    try {
      await createMessageApi(data);
      
      // 发布成功后刷新列表
      await fetchMessages();
      
      ElMessage.success(MESSAGES.POST_SUCCESS);
      return true;
    } catch (e: unknown) {
      error.value = resolveErrorMessage(e, MESSAGES.POST_FAILED);
      // 403 权限错误已由 request.ts 拦截器显示了具体提示，不再重复提示
      const status = getErrorStatus(e);
      if (status !== 403) {
        ElMessage.error(MESSAGES.POST_FAILED);
      }
      return false;
    }
  };

  // ==================== 分页逻辑 ====================
  
  /**
   * 切换页码
   */
  const changePage = (page: number) => {
    currentPage.value = page;
    fetchMessages();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return {
    // 状态
    messages,
    isLoading,
    error,
    currentPage,
    pageSize,
    total,
    totalPages,
    deletingMessageId,
    
    // 方法
    fetchMessages,
    refreshMessage,
    like,
    likeInMyLikes,
    remove,
    create,
    changePage,
  };
}
