import { ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { getMessageList, getMessageDetail, likeMessage as likeMessageApi, deleteMessage as deleteMessageApi } from '@/api/social/message';
import { extractApiData } from '@/utils/api-helper';
import { MESSAGES, ANIMATION_DELAYS } from '@/constants';
import type { MessageVO, PageResult } from '@/types';

/**
 * 用户留言数据管理
 */
export function useUserMessages(userId?: number) {
  const messages = ref<MessageVO[]>([]);
  const isLoading = ref(false);
  const currentPage = ref(1);
  const pageSize = ref(12);
  const total = ref(0);
  const deletingMessageId = ref<number | null>(null);
  const activeMessage = ref<MessageVO | null>(null);

  // 获取留言列表
  const fetchMessages = async (viewType?: 'myPosts' | 'myLikes') => {
    isLoading.value = true;
    try {
      const params: any = {
        page: currentPage.value,
        pageSize: pageSize.value
      };

      if (viewType) {
        params.viewType = viewType;
      } else if (userId) {
        params.userId = userId;
      }
      
      const response = await getMessageList(params);
      const data = extractApiData(response) as PageResult<MessageVO>;
      messages.value = data.records || [];
      total.value = data.total || 0;
      currentPage.value = data.current || 1;
    } catch (error) {
      console.error('获取留言列表失败:', error);
      ElMessage.error(MESSAGES.LOAD_FAILED);
      messages.value = [];
    } finally {
      isLoading.value = false;
    }
  };

  // 点赞处理
  const handleLike = async (id: number, isLikesView = false) => {
    try {
      const msg = messages.value.find(m => m.id === id);
      const wasLiked = msg?.likedByCurrentUser;
      
      await likeMessageApi(id);
      
      if (isLikesView && wasLiked) {
        // 在"我的点赞"页面取消点赞时，从列表中移除
        if (msg) {
          msg.likedByCurrentUser = false;
          msg.likes -= 1;
        }
        
        setTimeout(() => {
          messages.value = messages.value.filter(m => m.id !== id);
          total.value = Math.max(0, total.value - 1);
          
          if (activeMessage.value?.id === id) {
            activeMessage.value = null;
          }
        }, 350);
        
        ElMessage.success('已取消点赞');
      } else {
        // 乐观更新
        if (msg) {
          msg.likedByCurrentUser = !msg.likedByCurrentUser;
          msg.likes += msg.likedByCurrentUser ? 1 : -1;
        }
        
        // 同步更新详情弹窗
        if (activeMessage.value?.id === id) {
          const response = await getMessageDetail(id);
          activeMessage.value = extractApiData(response);
        }
        
        ElMessage.success(msg?.likedByCurrentUser ? '点赞成功' : '已取消点赞');
      }
    } catch (error) {
      console.error('点赞操作失败:', error);
      ElMessage.error(MESSAGES.OPERATION_FAILED);
    }
  };

  // 删除处理
  const handleDelete = async (id: number, onSuccess?: () => void) => {
    try {
      await ElMessageBox.confirm(
        MESSAGES.DELETE_CONFIRM_MESSAGE,
        MESSAGES.DELETE_CONFIRM_TITLE,
        {
          confirmButtonText: MESSAGES.DELETE_CONFIRM_BUTTON,
          cancelButtonText: MESSAGES.DELETE_CANCEL_BUTTON,
          type: 'warning'
        }
      );
      
      deletingMessageId.value = id;
      
      setTimeout(async () => {
        try {
          await deleteMessageApi(id);
          messages.value = messages.value.filter(m => m.id !== id);
          total.value = Math.max(0, total.value - 1);
          deletingMessageId.value = null;
          
          if (activeMessage.value?.id === id) {
            activeMessage.value = null;
          }
          
          onSuccess?.();
          ElMessage.success(MESSAGES.DELETE_SUCCESS);
        } catch (error) {
          deletingMessageId.value = null;
          ElMessage.error(MESSAGES.DELETE_FAILED);
        }
      }, ANIMATION_DELAYS.DELETE_OVERLAY);
    } catch (e: unknown) {
      if (e !== 'cancel') {
        ElMessage.error(MESSAGES.DELETE_FAILED);
      }
    }
  };

  // 点击留言卡片
  const handleMessageClick = async (messageId: number) => {
    try {
      const messageFromList = messages.value.find(msg => msg.id === messageId);
      if (messageFromList) {
        activeMessage.value = messageFromList;
      }
      
      const response = await getMessageDetail(messageId);
      activeMessage.value = extractApiData(response);
    } catch (error) {
      console.error('获取留言详情失败:', error);
      ElMessage.error(MESSAGES.LOAD_FAILED);
      activeMessage.value = null;
    }
  };

  // 刷新留言详情
  const handleRefreshMessage = async (messageId: number) => {
    try {
      const response = await getMessageDetail(messageId);
      const updatedMessage = extractApiData(response);
      activeMessage.value = updatedMessage;
      
      const index = messages.value.findIndex(msg => msg.id === messageId);
      if (index !== -1) {
        messages.value[index] = updatedMessage;
      }
    } catch (error) {
      console.error('刷新留言失败:', error);
    }
  };

  // 评论添加后处理
  const handleCommentAdded = async (messageId: number) => {
    await handleRefreshMessage(messageId);
  };

  // 分页切换
  const changePage = (page: number) => {
    currentPage.value = page;
  };

  return {
    messages,
    isLoading,
    currentPage,
    pageSize,
    total,
    deletingMessageId,
    activeMessage,
    fetchMessages,
    handleLike,
    handleDelete,
    handleMessageClick,
    handleRefreshMessage,
    handleCommentAdded,
    changePage
  };
}
