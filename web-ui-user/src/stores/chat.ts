import { ref, computed, readonly } from 'vue';
import { defineStore } from 'pinia';
import { getFriendList, getChatHistory, markMessagesAsRead, getUnreadCount, type Friend, type ChatMessage } from '@/api/chat/chat';
import { extractApiData } from '@/utils/api-helper';
import SocketService from '@/utils/socket-service';
import { useUserStore } from './user';
import { requestCache } from '@/utils/request-cache';
import { ErrorHandler } from '@/utils/error-handler';

/**
 * 消息发送状态枚举
 */
export enum MessageStatus {
  SENDING = 'sending',   // 发送中（乐观 UI）
  SUCCESS = 'success',   // 发送成功
  FAILED = 'failed'      // 发送失败
}

/**
 * 扩展的聊天消息类型（支持乐观 UI）
 */
export interface OptimisticChatMessage extends ChatMessage {
  status?: MessageStatus;      // 消息状态
  tempId?: string;             // 临时ID（用于乐观 UI）
  retryCount?: number;         // 重试次数
}

export const useChatStore = defineStore('chat', () => {
  // ==================== State ====================
  
  /**
   * 用户 Store（用于获取当前用户信息）
   */
  const userStore = useUserStore();
  
  /**
   * 好友列表
   */
  const friendList = ref<Friend[]>([]);
  
  /**
   * 当前选中的聊天对象ID
   */
  const activeChatId = ref<number | null>(null);
  
  /**
   * 聊天消息 Map（key: friendId, value: 消息列表）
   * 使用 OptimisticChatMessage 支持乐观 UI
   */
  const messagesMap = ref<Map<number, OptimisticChatMessage[]>>(new Map());
  
  /**
   * 未读消息计数 Map（key: friendId, value: 未读数）
   */
  const unreadCountMap = ref<Map<number, number>>(new Map());
  
  /**
   * 加载状态
   */
  const loading = ref(false);
  
  /**
   * 错误信息
   */
  const error = ref<string | null>(null);
  
  /**
   * WebSocket 实例
   */
  const socketService = SocketService;
  
  /**
   * 是否已初始化 WebSocket 监听
   */
  let isSocketListenerInitialized = false;
  
  // ==================== Getters ====================
  
  /**
   * 当前选中的好友
   */
  const activeChat = computed(() => {
    if (!activeChatId.value) return null;
    return friendList.value.find(f => f.friendId === activeChatId.value) || null;
  });
  
  /**
   * 当前聊天窗口的消息列表
   */
  const currentMessages = computed(() => {
    if (!activeChatId.value) return [];
    return messagesMap.value.get(activeChatId.value) || [];
  });
  
  /**
   * 总未读消息数
   */
  const totalUnreadCount = computed(() => {
    let total = 0;
    unreadCountMap.value.forEach(count => {
      total += count;
    });
    return total;
  });
  
  // ==================== Actions ====================
  
  /**
   * 初始化 WebSocket 监听器
   */
  const initSocketListener = () => {
    if (isSocketListenerInitialized) {
      return;
    }
    
    // 验证 Token 是否有效
    const token = userStore.token;
    if (!token) {
      console.error('[ChatStore] Token 为空，无法初始化 WebSocket');
      return;
    }
    
    // 监听聊天消息
    socketService.on('CHAT_MSG', receiveMessage);
    
    // 监听已读回执
    socketService.on('READ_RECEIPT', handleReadReceipt);
    
    // 监听认证错误
    // 注意：WebSocket 认证失败不一定意味着 token 真的无效（可能是时序问题），
    // 由 notificationStore 的 handleAuthError 统一验证并决定是否登出。
    // 这里不再直接 reset()，避免在 token 仍然有效时误清聊天数据。
    socketService.on('_authError', () => {
      console.warn('[ChatStore] WebSocket 认证失败，等待 notificationStore 验证 token 有效性');
    });
    
    isSocketListenerInitialized = true;
  };
  
  /**
   * 加载好友列表（带缓存和错误处理）
   */
  const loadFriends = async () => {
    // 防止重复请求
    if (loading.value) {
      return;
    }
    
    try {
      loading.value = true;
      error.value = null;
      
      // 使用请求缓存
      const data = await requestCache.get('friendList', async () => {
        const response = await getFriendList();
        return extractApiData(response);
      });
      
      friendList.value = data;
      
      // 加载每个好友的未读消息数量
      await loadUnreadCounts();
      
      // 初始化 WebSocket 监听器
      initSocketListener();
    } catch (err) {
      error.value = err instanceof Error ? err.message : '加载好友列表失败';
      console.error('[ChatStore] 加载好友列表失败:', err);
      ErrorHandler.showError(err);
      throw err;
    } finally {
      loading.value = false;
    }
  };
  
  /**
   * 加载所有好友的未读消息数量
   */
  const loadUnreadCounts = async () => {
    try {
      // 并发请求所有好友的未读数量
      const promises = friendList.value.map(async (friend) => {
        try {
          const response = await getUnreadCount(friend.friendId);
          const count = extractApiData(response);
          
          // 更新好友的未读数量
          friend.unreadCount = count;
          
          // 同步到 unreadCountMap
          if (count > 0) {
            unreadCountMap.value.set(friend.friendId, count);
          }
          
          return count;
        } catch (error) {
          console.error(`获取好友 ${friend.friendId} 未读数量失败:`, error);
          return 0;
        }
      });
      
      await Promise.all(promises);
    } catch (error) {
      console.error('[ChatStore] 加载未读消息数量失败:', error);
    }
  };
  
  /**
   * 设置当前聊天对象并加载历史记录
   * @param friendId 好友ID
   */
  const setActiveChat = async (friendId: number) => {
    activeChatId.value = friendId;
    
    // 清空该好友的未读计数
    unreadCountMap.value.set(friendId, 0);
    
    // 同时清空好友对象的未读数量
    const friend = friendList.value.find(f => f.friendId === friendId);
    if (friend) {
      friend.unreadCount = 0;
    }
    
    // 发送已读回执（通过 WebSocket 实时通知对方）
    socketService.send('READ_RECEIPT', {
      targetId: friendId,
      sessionType: 'PRIVATE'
    });
    
    // 标记消息为已读（后端持久化）
    try {
      await markMessagesAsRead(friendId, 'PRIVATE');

      // 更新本地消息的已读状态
      const messages = messagesMap.value.get(friendId);
      if (messages) {
        messages.forEach(msg => {
          if (!msg.isRead && msg.senderId === friendId) {
            msg.isRead = true;
          }
        });
      }
    } catch (error) {
      console.error('[ChatStore] 标记消息已读失败:', error);
    }
    
    // 如果已经加载过消息，不重复加载
    if (messagesMap.value.has(friendId)) {
      return;
    }
    
    // 加载历史消息
    await loadChatHistory(friendId);
  };
  
  /**
   * 加载聊天历史记录（带缓存和错误处理）
   * @param friendId 好友ID
   * @param page 页码
   * @param pageSize 每页大小
   */
  const loadChatHistory = async (
    friendId: number,
    page: number = 1,
    pageSize: number = 50
  ) => {
    try {
      loading.value = true;
      error.value = null;
      
      // 使用请求缓存
      const cacheKey = `chatHistory_${friendId}_${page}_${pageSize}`;
      const data = await requestCache.get(cacheKey, async () => {
        const response = await getChatHistory(friendId, page, pageSize);
        return extractApiData(response);
      });
      
      // 消息按时间倒序返回，需要反转为正序
      const messages = data.reverse();
      
      // 存储到 Map 中
      messagesMap.value.set(friendId, messages);
    } catch (err) {
      error.value = err instanceof Error ? err.message : '加载聊天历史失败';
      console.error('[ChatStore] 加载聊天历史失败:', err);
      ErrorHandler.showError(err);
      throw err;
    } finally {
      loading.value = false;
    }
  };
  
  /**
   * 发送消息（乐观 UI 实现）
   * @param content 消息内容
   * @param contentType 消息类型（默认 TEXT）
   * @returns 临时消息ID（用于后续状态更新）
   */
  const sendMessage = (content: string, contentType: string = 'TEXT'): string | null => {
    if (!activeChatId.value) {
      console.error('[ChatStore] 没有选中的聊天对象');
      return null;
    }
    
    if (!content.trim()) {
      console.error('[ChatStore] 消息内容不能为空');
      return null;
    }
    
    // 获取当前用户信息
    const currentUser = userStore.userInfo;
    if (!currentUser) {
      console.error('[ChatStore] 当前用户信息不存在');
      return null;
    }
    
    // 生成临时ID（用于乐观 UI）
    const tempId = `temp_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
    
    // 立即创建乐观消息并添加到本地列表
    const optimisticMessage: OptimisticChatMessage = {
      id: 0, // 临时ID，后端返回后会更新
      tempId,
      senderId: currentUser.id || 0, // 使用当前用户ID
      receiverId: activeChatId.value,
      sessionType: 'PRIVATE', // 私聊
      content: content.trim(),
      contentType: contentType as 'TEXT' | 'IMAGE' | 'FILE', // 类型断言
      isRead: false,
      createTime: new Date().toISOString(),
      senderNickname: currentUser.nickname,
      senderAvatarUrl: currentUser.avatarUrl || '',
      senderAvatarColor: currentUser.color || currentUser.avatarColor || '',
      status: MessageStatus.SENDING, // 标记为发送中
      retryCount: 0
    };
    
    // 获取或创建该好友的消息列表
    let messages = messagesMap.value.get(activeChatId.value);
    if (!messages) {
      messages = [];
      messagesMap.value.set(activeChatId.value, messages);
    }
    
    // 立即添加到本地消息列表（乐观 UI）
    messages.push(optimisticMessage);

    // 构建消息负载
    const payload = {
      receiverId: activeChatId.value,
      content: content.trim(),
      contentType,
      tempId // 携带临时ID，用于后端回调时匹配
    };
    
    // 通过 WebSocket 发送消息
    const success = socketService.send('CHAT_MSG', payload);
    
    if (!success) {
      console.error('[ChatStore] 消息发送失败：WebSocket 未连接');
      // 标记消息为失败状态
      optimisticMessage.status = MessageStatus.FAILED;
      return tempId;
    }

    // 设置超时检测（5秒后如果还是 SENDING 状态，标记为失败）
    setTimeout(() => {
      const currentMessages = messagesMap.value.get(activeChatId.value!);
      if (currentMessages) {
        const msg = currentMessages.find(m => m.tempId === tempId);
        if (msg && msg.status === MessageStatus.SENDING) {
          console.warn('[ChatStore] 消息发送超时，标记为失败:', tempId);
          msg.status = MessageStatus.FAILED;
        }
      }
    }, 5000);
    
    return tempId;
  };
  
  /**
   * 接收消息（WebSocket 回调）
   * 支持乐观 UI：如果消息包含 tempId，则更新本地乐观消息的状态
   * @param payload 消息负载
   */
  const receiveMessage = (payload: ChatMessage & { tempId?: string }) => {
    // 判断消息是发送给我的还是我发送的
    const friendId = payload.senderId === activeChatId.value 
      ? payload.senderId 
      : payload.receiverId;
    
    // 获取或创建该好友的消息列表
    let messages = messagesMap.value.get(friendId);
    if (!messages) {
      messages = [];
      messagesMap.value.set(friendId, messages);
    }
    
    // 如果消息包含 tempId，说明是我们发送的消息的回执
    if (payload.tempId) {
      // 查找本地的乐观消息
      const optimisticMsgIndex = messages.findIndex(m => m.tempId === payload.tempId);
      
      if (optimisticMsgIndex !== -1) {
        // 更新乐观消息为真实消息
        const optimisticMsg = messages[optimisticMsgIndex];
        
        const updatedMessages = [...messages];
        updatedMessages[optimisticMsgIndex] = {
          ...payload,
          // 如果回执中 createTime 为空，保留乐观消息的 createTime
          createTime: payload.createTime || optimisticMsg!.createTime,
          tempId: payload.tempId,
          status: MessageStatus.SUCCESS, // 标记为成功
          retryCount: optimisticMsg?.retryCount || 0 // 安全访问
        };
        // 用新数组替换，触发 Vue 响应式更新
        messagesMap.value = new Map(messagesMap.value).set(friendId, updatedMessages);
        return;
      } else {
        console.warn('[ChatStore] 未找到对应的乐观消息:', payload.tempId);
      }
    }
    
    // 普通消息（对方发送的）
    const newMessage: OptimisticChatMessage = {
      ...payload,
      status: MessageStatus.SUCCESS
    };
    
    // 用新数组替换，触发 Vue 响应式更新
    const updatedMessages = [...messages, newMessage];
    messagesMap.value = new Map(messagesMap.value).set(friendId, updatedMessages);
    
    // 如果是当前聊天窗口，立即标记为已读并发送已读回执
    if (friendId === activeChatId.value && payload.senderId === friendId) {
      // 立即更新本地状态为已读
      newMessage.isRead = true;
      
      // 发送已读回执（WebSocket 实时通知对方）
      socketService.send('READ_RECEIPT', {
        targetId: friendId,
        sessionType: 'PRIVATE'
      });
      
      // 后端持久化（异步，不阻塞）
      markMessagesAsRead(friendId, 'PRIVATE').catch(error => {
        console.error('[ChatStore] 标记消息已读失败:', error);
      });
    } else if (friendId !== activeChatId.value) {
      // 如果不是当前聊天窗口，增加未读计数
      const currentUnread = unreadCountMap.value.get(friendId) || 0;
      unreadCountMap.value.set(friendId, currentUnread + 1);
      
      // 同时更新好友对象的未读数量
      const friend = friendList.value.find(f => f.friendId === friendId);
      if (friend) {
        friend.unreadCount = (friend.unreadCount || 0) + 1;
      }
    }
  };
  
  /**
   * 处理已读回执（WebSocket 回调）
   * @param payload 已读回执负载
   */
  const handleReadReceipt = (payload: { fromUserId: number; sessionType: string }) => {
    const { fromUserId } = payload;
    
    // 更新该好友的所有消息为已读状态
    const messages = messagesMap.value.get(fromUserId);
    if (messages) {
      let updatedCount = 0;
      messages.forEach(msg => {
        // 只更新我发送给对方的未读消息
        if (!msg.isRead && msg.receiverId === fromUserId) {
          msg.isRead = true;
          updatedCount++;
        }
      });
    }
  };
  
  /**
   * 添加新消息到当前聊天（已废弃，使用 receiveMessage）
   * @deprecated 使用 receiveMessage 代替
   */
  const addMessage = (message: ChatMessage) => {
    receiveMessage(message);
  };
  
  /**
   * 重试发送失败的消息
   * @param tempId 临时消息ID
   */
  const retryMessage = (tempId: string) => {
    if (!activeChatId.value) {
      console.error('[ChatStore] 没有选中的聊天对象');
      return false;
    }
    
    const messages = messagesMap.value.get(activeChatId.value);
    if (!messages) {
      console.error('[ChatStore] 未找到消息列表');
      return false;
    }
    
    const message = messages.find(m => m.tempId === tempId);
    if (!message) {
      console.error('[ChatStore] 未找到要重试的消息:', tempId);
      return false;
    }
    
    if (message.status !== MessageStatus.FAILED) {
      console.warn('[ChatStore] 消息状态不是失败，无需重试:', message.status);
      return false;
    }
    
    // 检查重试次数
    const retryCount = (message.retryCount || 0) + 1;
    if (retryCount > 3) {
      console.error('[ChatStore] 消息重试次数已达上限:', tempId);
      return false;
    }
    
    // 更新消息状态为发送中
    message.status = MessageStatus.SENDING;
    message.retryCount = retryCount;

    // 构建消息负载
    const payload = {
      receiverId: message.receiverId,
      content: message.content,
      contentType: message.contentType,
      tempId: message.tempId
    };
    
    // 通过 WebSocket 重新发送
    const success = socketService.send('CHAT_MSG', payload);
    
    if (!success) {
      console.error('[ChatStore] 消息重试失败：WebSocket 未连接');
      message.status = MessageStatus.FAILED;
      return false;
    }
    
    // 设置超时检测
    setTimeout(() => {
      const currentMessages = messagesMap.value.get(activeChatId.value!);
      if (currentMessages) {
        const msg = currentMessages.find(m => m.tempId === tempId);
        if (msg && msg.status === MessageStatus.SENDING) {
          console.warn('[ChatStore] 消息重试超时，标记为失败:', tempId);
          msg.status = MessageStatus.FAILED;
        }
      }
    }, 5000);
    
    return true;
  };
  
  /**
   * 清空聊天记录
   */
  const clearMessages = () => {
    messagesMap.value.clear();
    activeChatId.value = null;
    unreadCountMap.value.clear();
  };
  
  /**
   * 重置 Store
   */
  const reset = () => {
    friendList.value = [];
    activeChatId.value = null;
    messagesMap.value.clear();
    unreadCountMap.value.clear();
    loading.value = false;
    
    // 移除 WebSocket 监听器
    if (isSocketListenerInitialized) {
      socketService.off('CHAT_MSG', receiveMessage);
      socketService.off('READ_RECEIPT', handleReadReceipt);
      isSocketListenerInitialized = false;
    }
  };
  
  return {
    // State (只读，防止外部直接修改)
    friendList: readonly(friendList),
    activeChatId,
    messagesMap,
    unreadCountMap,
    loading: readonly(loading),
    error: readonly(error),
    
    // Getters
    activeChat,
    currentMessages,
    totalUnreadCount,
    
    // Actions
    loadFriends,
    setActiveChat,
    loadChatHistory,
    sendMessage,
    receiveMessage,
    handleReadReceipt,
    addMessage,
    retryMessage,
    clearMessages,
    reset
  };
});
