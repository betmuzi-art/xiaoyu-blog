import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue';
import { useRoute } from 'vue-router';
import { useChatStore, type OptimisticChatMessage, MessageStatus } from '@/stores/chat';
import { useUserStore } from '@/stores/user';
import { getPendingRequestCount } from '@/api/social/friend';
import { getGroupList, getGroupMessages } from '@/api/chat/group';
import type { Group } from '@/api/chat/group';
import { extractApiData } from '@/utils/api-helper';
import type { Friend, ChatMessage } from '@/api/chat/chat';
import SocketService from '@/utils/socket-service';

export function useChatLogic() {
  const chatStore = useChatStore();
  const userStore = useUserStore();
  const route = useRoute();

  const isDev = import.meta.env.DEV;
  const selectedChat = ref<Friend | Group | null>(null);
  const groups = ref<Group[]>([]);
  const groupMessagesMap = ref<Map<number, any[]>>(new Map());
  const pendingRequestCount = ref(0);
  const showSidebar = ref(false);

  const isFriend = (chat: any): chat is Friend => {
    return 'friendId' in chat;
  };

  const displayMessages = computed(() => {
    if (!selectedChat.value) return [];
    
    if (isFriend(selectedChat.value)) {
      return chatStore.currentMessages;
    } else {
      const group = selectedChat.value as Group;
      return groupMessagesMap.value.get(group.id) || [];
    }
  });

  const isMyMessage = (senderId: number) => {
    return senderId === userStore.userInfo?.id;
  };

  const selectChat = async (chat: Friend | Group) => {
    selectedChat.value = chat;
    
    if (isFriend(chat)) {
      await chatStore.setActiveChat(chat.friendId);
    } else {
      const group = chat as Group;
      await loadGroupHistory(group.id);
    }
    
    showSidebar.value = false;
  };

  const sendMessage = (content: string) => {
    if (!content || !selectedChat.value) return;
    
    if (isFriend(selectedChat.value)) {
      // 私聊消息：使用 chatStore 的乐观 UI
      chatStore.sendMessage(content);
    } else {
      // 群聊消息：实现乐观 UI
      const group = selectedChat.value as Group;
      const currentUser = userStore.userInfo;
      
      if (!currentUser) {
        console.error('[useChatLogic] 当前用户信息不存在');
        return;
      }
      
      // 生成临时ID
      const tempId = `temp_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
      
      // 立即创建乐观消息
      const optimisticMessage: OptimisticChatMessage = {
        id: 0, // 临时ID，后端返回后会更新
        tempId,
        senderId: currentUser.id || 0,
        receiverId: group.id,
        sessionType: 'GROUP',
        content: content.trim(),
        contentType: 'TEXT',
        isRead: false,
        createTime: new Date().toISOString(),
        senderNickname: currentUser.nickname,
        senderAvatarUrl: currentUser.avatarUrl || '',
        senderAvatarColor: currentUser.color || currentUser.avatarColor || '',
        status: MessageStatus.SENDING, // 标记为发送中
        retryCount: 0
      };
      
      // 立即添加到本地消息列表（乐观 UI）
      let messages = groupMessagesMap.value.get(group.id) || [];
      messages = [...messages, optimisticMessage];
      groupMessagesMap.value = new Map(groupMessagesMap.value).set(group.id, messages);

      // 构建消息负载
      const payload = {
        groupId: group.id,
        content: content.trim(),
        contentType: 'TEXT',
        tempId // 携带临时ID
      };
      
      // 通过 WebSocket 发送消息
      const success = SocketService.send('GROUP_MSG', payload);
      
      if (!success) {
        console.error('[useChatLogic] 群聊消息发送失败：WebSocket 未连接');
        // 标记消息为失败状态
        optimisticMessage.status = MessageStatus.FAILED;
        groupMessagesMap.value = new Map(groupMessagesMap.value).set(group.id, messages);
        return;
      }
      
      // 设置超时检测（5秒后如果还是 sending 状态，标记为失败）
      setTimeout(() => {
        const currentMessages = groupMessagesMap.value.get(group.id);
        if (currentMessages) {
          const msg = currentMessages.find(m => m.tempId === tempId);
          if (msg && msg.status === MessageStatus.SENDING) {
            console.warn('[useChatLogic] 群聊消息发送超时，标记为失败:', tempId);
            msg.status = MessageStatus.FAILED;
            groupMessagesMap.value = new Map(groupMessagesMap.value).set(group.id, currentMessages);
          }
        }
      }, 5000);
    }
  };

  const loadGroups = async () => {
    try {
      const response = await getGroupList();
      groups.value = extractApiData(response);
    } catch (error) {
      console.error('加载群组列表失败:', error);
    }
  };

  const loadGroupHistory = async (groupId: number) => {
    try {
      const response = await getGroupMessages(groupId, 1, 50);
      const messages = extractApiData(response);
      const sortedMessages = messages.reverse();
      groupMessagesMap.value.set(groupId, sortedMessages);
      
      nextTick(() => {
        sortedMessages.forEach(message => {
          if (!isMyMessage(message.senderId) && message.isRead === false) {
            markGroupMessageRead(message.id, groupId);
          }
        });
      });
    } catch (error) {
      console.error('加载群聊历史消息失败:', error);
    }
  };

  const markGroupMessageRead = (messageId: number, groupId: number) => {
    SocketService.send('READ_RECEIPT', {
      targetId: groupId,
      sessionType: 'GROUP',
      messageId: messageId
    });
  };

  const loadPendingRequestCount = async () => {
    try {
      const response = await getPendingRequestCount();
      pendingRequestCount.value = extractApiData(response);
    } catch (error) {
      console.error('加载未处理的好友申请数量失败:', error);
    }
  };

  const handleGroupMessage = (message: ChatMessage) => {
    const groupId = message.receiverId;
    let messages = groupMessagesMap.value.get(groupId) || [];
    
    // 如果消息包含 tempId，说明是我们发送的消息的回执
    if (message.tempId) {
      // 查找本地的乐观消息
      const optimisticMsgIndex = messages.findIndex(m => m.tempId === message.tempId);
      
      if (optimisticMsgIndex !== -1) {
        // 更新乐观消息为真实消息
        const updatedMessages = [...messages];
        updatedMessages[optimisticMsgIndex] = {
          ...updatedMessages[optimisticMsgIndex],
          ...message,
          // 如果回执中 createTime 为空，保留乐观消息的 createTime
          createTime: message.createTime || updatedMessages[optimisticMsgIndex].createTime,
          id: message.id,
          status: MessageStatus.SUCCESS // 标记为成功
        };
        groupMessagesMap.value = new Map(groupMessagesMap.value).set(groupId, updatedMessages);

        // 如果是当前聊天窗口且不是我发送的，标记为已读
        if (selectedChat.value && !isFriend(selectedChat.value) && selectedChat.value.id === groupId) {
          if (!isMyMessage(message.senderId) && message.id) {
            markGroupMessageRead(message.id, groupId);
          }
        }
        return;
      } else {
        console.warn('[useChatLogic] 未找到对应的群聊乐观消息:', message.tempId);
      }
    }
    
    // 普通消息（其他人发送的）
    const existingIndex = messages.findIndex(m => message.id && m.id === message.id);
    
    if (existingIndex !== -1) {
      // 消息已存在，更新
      const updatedMessages = [...messages];
      updatedMessages[existingIndex] = {
        ...updatedMessages[existingIndex],
        ...message
      };
      groupMessagesMap.value = new Map(groupMessagesMap.value).set(groupId, updatedMessages);
    } else {
      // 新消息，添加
      const updatedMessages = [...messages, { ...message, status: MessageStatus.SUCCESS }];
      groupMessagesMap.value = new Map(groupMessagesMap.value).set(groupId, updatedMessages);
    }
    
    // 如果是当前聊天窗口且不是我发送的，标记为已读
    if (selectedChat.value && !isFriend(selectedChat.value) && selectedChat.value.id === groupId) {
      if (!isMyMessage(message.senderId) && message.id) {
        markGroupMessageRead(message.id, groupId);
      }
    }
  };

  const handleGroupReadReceipt = (payload: any) => {
    const { messageId, groupId, readCount, totalCount } = payload;
    const messages = groupMessagesMap.value.get(groupId);
    
    if (messages) {
      const messageIndex = messages.findIndex(m => m.id === messageId);
      if (messageIndex !== -1) {
        const updatedMessages = [...messages];
        updatedMessages[messageIndex] = {
          ...updatedMessages[messageIndex],
          readCount,
          totalCount
        };
        groupMessagesMap.value = new Map(groupMessagesMap.value).set(groupId, updatedMessages);
      }
    }
  };

  const handleGroupMessageIdUpdate = (payload: any) => {
    const { messageId, groupId, tempId } = payload;
    const messages = groupMessagesMap.value.get(groupId);
    
    if (messages) {
      const messageIndex = messages.findIndex(m => m.tempId === tempId || m.id === null);
      if (messageIndex !== -1) {
        const updatedMessages = [...messages];
        updatedMessages[messageIndex] = {
          ...updatedMessages[messageIndex],
          id: messageId
        };
        groupMessagesMap.value = new Map(groupMessagesMap.value).set(groupId, updatedMessages);
        
        if (selectedChat.value && !isFriend(selectedChat.value) && selectedChat.value.id === groupId) {
          if (!isMyMessage(updatedMessages[messageIndex].senderId)) {
            markGroupMessageRead(messageId, groupId);
          }
        }
      }
    }
  };

  /**
   * 处理消息撤回通知（WebSocket 回调）
   */
  const handleMessageRecall = (payload: { messageId: number; senderId: number; receiverId: number; sessionType: string; senderNickname: string }) => {
    const { messageId, senderId, receiverId, sessionType } = payload;
    
    if (sessionType === 'PRIVATE') {
      // 私聊：消息存储在 chatStore.messagesMap 中
      const currentUserId = userStore.userInfo?.id;
      const friendId = senderId === currentUserId ? receiverId : senderId;
      
      const messages = chatStore.messagesMap.get(friendId);
      if (messages) {
        const msgIndex = messages.findIndex(m => m.id === messageId);
        if (msgIndex !== -1) {
          // 创建新数组并替换整个 Map，触发 Vue 响应式更新
          const updatedMessages = [...messages];
          updatedMessages[msgIndex] = {
            ...updatedMessages[msgIndex]!,
            isRecalled: true,
            content: ''
          } as typeof updatedMessages[number];
          chatStore.messagesMap.set(friendId, updatedMessages);
          // 触发 Map 引用变化
          chatStore.messagesMap = new Map(chatStore.messagesMap);
        }
      }
    } else if (sessionType === 'GROUP') {
      // 群聊：消息存储在 groupMessagesMap 中
      const groupId = receiverId;
      const messages = groupMessagesMap.value.get(groupId);
      if (messages) {
        const msgIndex = messages.findIndex(m => m.id === messageId);
        if (msgIndex !== -1) {
          const updatedMessages = [...messages];
          updatedMessages[msgIndex] = {
            ...updatedMessages[msgIndex],
            isRecalled: true,
            content: ''
          };
          groupMessagesMap.value = new Map(groupMessagesMap.value).set(groupId, updatedMessages);
        }
      }
    }
  };

  const handleRefreshFriends = async () => {
    await chatStore.loadFriends();
    await loadPendingRequestCount();
  };

  /**
   * 重试发送失败的消息
   */
  const retryMessage = (tempId: string) => {
    if (!selectedChat.value) {
      console.error('[useChatLogic] 没有选中的聊天对象');
      return false;
    }
    
    if (isFriend(selectedChat.value)) {
      // 私聊消息：使用 chatStore 的重试功能
      return chatStore.retryMessage(tempId);
    } else {
      // 群聊消息：实现重试逻辑
      const group = selectedChat.value as Group;
      const messages = groupMessagesMap.value.get(group.id);
      
      if (!messages) {
        console.error('[useChatLogic] 未找到群聊消息列表');
        return false;
      }
      
      const message = messages.find(m => m.tempId === tempId);
      if (!message) {
        console.error('[useChatLogic] 未找到要重试的群聊消息:', tempId);
        return false;
      }
      
      if (message.status !== MessageStatus.FAILED) {
        console.warn('[useChatLogic] 消息状态不是失败，无需重试:', message.status);
        return false;
      }
      
      // 检查重试次数
      const retryCount = (message.retryCount || 0) + 1;
      if (retryCount > 3) {
        console.error('[useChatLogic] 群聊消息重试次数已达上限:', tempId);
        return false;
      }
      
      // 更新消息状态为发送中
      message.status = MessageStatus.SENDING;
      message.retryCount = retryCount;
      groupMessagesMap.value = new Map(groupMessagesMap.value).set(group.id, messages);

      // 构建消息负载
      const payload = {
        groupId: group.id,
        content: message.content,
        contentType: message.contentType,
        tempId: message.tempId
      };
      
      // 通过 WebSocket 重新发送
      const success = SocketService.send('GROUP_MSG', payload);
      
      if (!success) {
        console.error('[useChatLogic] 群聊消息重试失败：WebSocket 未连接');
        message.status = MessageStatus.FAILED;
        groupMessagesMap.value = new Map(groupMessagesMap.value).set(group.id, messages);
        return false;
      }
      
      // 设置超时检测
      setTimeout(() => {
        const currentMessages = groupMessagesMap.value.get(group.id);
        if (currentMessages) {
          const msg = currentMessages.find(m => m.tempId === tempId);
          if (msg && msg.status === MessageStatus.SENDING) {
            console.warn('[useChatLogic] 群聊消息重试超时，标记为失败:', tempId);
            msg.status = MessageStatus.FAILED;
            groupMessagesMap.value = new Map(groupMessagesMap.value).set(group.id, currentMessages);
          }
        }
      }, 5000);
      
      return true;
    }
  };

  onMounted(async () => {
    await Promise.all([
      chatStore.loadFriends(),
      loadGroups(),
      loadPendingRequestCount()
    ]);
    
    SocketService.on('GROUP_MSG', handleGroupMessage);
    SocketService.on('GROUP_READ_RECEIPT', handleGroupReadReceipt);
    SocketService.on('GROUP_MSG_ID_UPDATE', handleGroupMessageIdUpdate);
    SocketService.on('MSG_RECALL', handleMessageRecall);
    
    const friendIdParam = route.query.friendId;
    if (friendIdParam) {
      const friendId = Number(friendIdParam);
      const friend = chatStore.friendList.find(f => f.friendId === friendId);
      if (friend) {
        await selectChat(friend);
      }
    }
  });

  onUnmounted(() => {
    SocketService.off('GROUP_MSG', handleGroupMessage);
    SocketService.off('GROUP_READ_RECEIPT', handleGroupReadReceipt);
    SocketService.off('GROUP_MSG_ID_UPDATE', handleGroupMessageIdUpdate);
    SocketService.off('MSG_RECALL', handleMessageRecall);
  });

  watch(() => route.query.friendId, async (friendIdParam) => {
    if (friendIdParam) {
      const friendId = Number(friendIdParam);
      const friend = chatStore.friendList.find(f => f.friendId === friendId);
      if (friend) {
        await selectChat(friend);
      }
    }
  });

  return {
    isDev,
    selectedChat,
    groups,
    groupMessagesMap,
    displayMessages,
    pendingRequestCount,
    showSidebar,
    chatStore,
    isFriend,
    isMyMessage,
    selectChat,
    sendMessage,
    loadGroups,
    handleRefreshFriends,
    retryMessage
  };
}
