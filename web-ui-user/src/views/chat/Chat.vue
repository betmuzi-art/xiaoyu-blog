<script setup lang="ts">
import { ref, nextTick, onMounted } from 'vue';
import { Menu, MessageSquare } from 'lucide-vue-next';
import ChatSidebar from '@/views/chat/components/ChatSidebar.vue';
import ChatHeader from '@/views/chat/components/ChatHeader.vue';
import ChatMessages from '@/views/chat/components/ChatMessages.vue';
import ChatInput from '@/views/chat/components/ChatInput.vue';
import AiCompanionChat from '@/views/chat/components/AiCompanionChat.vue';
import FriendRequestModal from '@/components/modals/FriendRequestModal.vue';
import CreateGroupModal from '@/components/modals/CreateGroupModal.vue';
import GroupDetailModal from '@/components/modals/GroupDetailModal.vue';
import UserProfileModal from '@/components/modals/UserProfileModal.vue';
import SendFriendRequestModal from '@/components/modals/SendFriendRequestModal.vue';
import { useChatLogic } from '@/composables/useChatLogic';
import { useUserStore } from '@/stores/user';
import { usePermission } from '@/composables/usePermission';
import { sendFriendRequest } from '@/api/social/friend';
import { recallMessage as recallMessageApi } from '@/api/chat/chat';
import { getCompanionProfile } from '@/api/ai';
import type { AiCompanionProfile } from '@/api/ai';
import { useToast } from '@/composables/useToast';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import type { Group } from '@/api/chat/group';
import type { Friend } from '@/api/chat/chat';
import type { UserInfo } from '@/types';

const userStore = useUserStore();
const toast = useToast();
const { hasPermission } = usePermission();

const {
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
} = useChatLogic();

const showFriendRequests = ref(false);
const showCreateGroup = ref(false);
const showGroupDetail = ref(false);
const showUserProfile = ref(false);
const showSendFriendRequest = ref(false);
const selectedGroupId = ref<number | null>(null);
const selectedUserId = ref<number | null>(null);
const friendRequestTarget = ref<UserInfo | null>(null);
const chatMessagesRef = ref<InstanceType<typeof ChatMessages> | null>(null);

// ==================== AI 聊天伴侣 ====================

const aiProfile = ref<AiCompanionProfile | null>(null);
// 是否进入 AI 会话视图
const aiActive = ref(false);

/** 加载 AI 助手资料，enabled=false 时不展示入口 */
const loadAiProfile = async () => {
  try {
    const res = await getCompanionProfile();
    aiProfile.value = extractApiData(res);
  } catch (error) {
    console.warn('[Chat] 加载 AI 助手资料失败:', error);
    aiProfile.value = null;
  }
};

/** 切换到 AI 会话 */
const selectAiChat = () => {
  aiActive.value = true;
  selectedChat.value = null;
  showSidebar.value = false;
};

/** 从 AI 会话返回未选中状态 */
const backFromAi = () => {
  aiActive.value = false;
  showSidebar.value = false;
};

/** 选择好友/群聊时退出 AI 会话 */
const handleSelectChat = (chat: Friend | Group) => {
  aiActive.value = false;
  selectChat(chat);
};

onMounted(() => {
  loadAiProfile();
});

const closeSidebar = () => {
  showSidebar.value = false;
};

const backToList = () => {
  selectedChat.value = null;
  showSidebar.value = false;
};

const handleSendMessage = (content: string) => {
  sendMessage(content);
  nextTick(() => {
    chatMessagesRef.value?.scrollToBottom();
  });
};

const handleRetryMessage = (message: any) => {
  if (!message.tempId) {
    console.error('[Chat] 消息缺少 tempId，无法重试');
    return;
  }

  retryMessage(message.tempId);
};

const handleRecallMessage = async (message: any) => {
  if (!message.id || message.id === 0) {
    toast.error('消息尚未发送成功，无法撤回');
    return;
  }
  
  try {
    await recallMessageApi(message.id);
    toast.success('消息已撤回');
    
    // API 成功后立即更新本地 UI，不等 WebSocket 推送
    if (selectedChat.value && isFriend(selectedChat.value)) {
      // 私聊
      const friendId = selectedChat.value.friendId;
      const messages = chatStore.messagesMap.get(friendId);
      if (messages) {
        const msgIndex = messages.findIndex((m: any) => m.id === message.id);
        if (msgIndex !== -1) {
          const updatedMessages = [...messages];
          updatedMessages[msgIndex] = {
            ...updatedMessages[msgIndex]!,
            isRecalled: true,
            content: ''
          } as typeof updatedMessages[number];
          chatStore.messagesMap.set(friendId, updatedMessages);
          chatStore.messagesMap = new Map(chatStore.messagesMap);
        }
      }
    } else if (selectedChat.value && !isFriend(selectedChat.value)) {
      // 群聊
      const groupId = (selectedChat.value as any).id;
      const messages = groupMessagesMap.value.get(groupId);
      if (messages) {
        const msgIndex = messages.findIndex((m: any) => m.id === message.id);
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
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '撤回失败，消息可能已超过2分钟'));
  }
};

const handleCreateGroupSuccess = async (groupId: number) => {
  await loadGroups();
};

const handleShowGroupDetail = (group: Group) => {
  selectedGroupId.value = group.id;
  showGroupDetail.value = true;
};

// 从 ChatHeader 触发的群详情
const handleHeaderShowGroupDetail = (group: Group) => {
  selectedGroupId.value = group.id;
  showGroupDetail.value = true;
};

// 从 ChatHeader 触发的用户简介
const handleShowProfile = (friendId: number) => {
  selectedUserId.value = friendId;
  showUserProfile.value = true;
};

// 从 UserProfileModal 触发发消息（已经是好友，跳转到对应聊天）
const handleProfileSendMessage = (userId: number) => {
  const friend = chatStore.friendList.find(f => f.friendId === userId);
  if (friend) {
    selectChat(friend);
  }
};

// 从 UserProfileModal 触发添加好友
const handleProfileAddFriend = (user: UserInfo) => {
  if (!hasPermission('friend:add')) {
    toast.warning('您的角色暂无添加好友权限');
    return;
  }
  friendRequestTarget.value = user;
  showUserProfile.value = false;
  showSendFriendRequest.value = true;
};

// 发送好友请求
const handleSendFriendRequest = async (message: string) => {
  if (!friendRequestTarget.value?.id) return;
  if (!hasPermission('friend:add')) {
    toast.warning('您的角色暂无添加好友权限');
    return;
  }
  try {
    await sendFriendRequest(friendRequestTarget.value.id, message);
    toast.success('好友请求已发送');
    showSendFriendRequest.value = false;
    friendRequestTarget.value = null;
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '发送失败'));
  }
};

const handleRefreshGroups = async () => {
  await loadGroups();
};
</script>

<template>
  <div class="min-h-screen md:py-6 md:px-4 transition-colors">
    <div class="max-w-7xl mx-auto h-screen md:h-auto">
      <div class="bg-white/80 dark:bg-slate-800/60 backdrop-blur-xl md:rounded-3xl shadow-2xl overflow-hidden border-0 md:border border-gray-200/50 dark:border-slate-700/50 h-full md:h-[calc(100vh-8rem)]">
        <div class="flex h-full relative">
          <!-- 移动端遮罩层 -->
          <div 
            v-if="showSidebar"
            @click="closeSidebar"
            class="fixed inset-0 bg-black/50 z-40 md:hidden backdrop-blur-sm transition-opacity"
          ></div>

          <!-- 左侧栏 -->
          <ChatSidebar
            :friends="[...chatStore.friendList]"
            :groups="groups"
            :selected-chat="selectedChat"
            :pending-request-count="pendingRequestCount"
            :loading="chatStore.loading"
            :show-sidebar="showSidebar"
            :ai-profile="aiProfile"
            :ai-active="aiActive"
            @select-chat="handleSelectChat"
            @select-ai="selectAiChat"
            @show-friend-requests="showFriendRequests = true"
            @show-create-group="showCreateGroup = true"
            @show-group-detail="handleShowGroupDetail"
            @close-sidebar="closeSidebar"
          />

          <!-- 右侧主区域 -->
          <div class="flex-1 flex items-center justify-center bg-gradient-to-br from-gray-50/50 to-white/50 dark:from-slate-900/20 dark:to-slate-800/20">
            <!-- AI 助手会话 -->
            <div v-if="aiActive && aiProfile" class="w-full h-full">
              <AiCompanionChat :profile="aiProfile" @back="backFromAi" />
            </div>

            <!-- 未选中状态 -->
            <div v-else-if="!selectedChat" class="text-center px-4">
              <button
                @click="showSidebar = true"
                class="md:hidden fixed top-20 left-4 z-30 p-3 bg-white dark:bg-slate-800 rounded-xl shadow-lg text-gray-600 dark:text-slate-400 theme-brand-icon-hover transition-all"
              >
                <Menu class="w-6 h-6" />
              </button>
              <div class="relative inline-block mb-6">
                <MessageSquare class="w-24 h-24 theme-brand-muted animate-float" />
                <div class="absolute inset-0 theme-brand-pulse rounded-full blur-2xl animate-pulse"></div>
              </div>
              <h3 class="text-xl font-bold text-gray-400 dark:text-slate-500 mb-2">
                选择好友开始聊天
              </h3>
              <p class="text-sm text-gray-400 dark:text-slate-600">
                从左侧列表中选择一个好友或群聊
              </p>
            </div>

            <!-- 聊天窗口 -->
            <div v-else class="w-full h-full flex flex-col">
              <ChatHeader :chat="selectedChat" @back="backToList" @show-profile="handleShowProfile" @show-group-detail="handleHeaderShowGroupDetail" />
              
              <ChatMessages
                ref="chatMessagesRef"
                :messages="displayMessages"
                :is-group-chat="!isFriend(selectedChat)"
                :current-user-id="userStore.userInfo?.id"
                :is-dev="isDev"
                @retry-message="handleRetryMessage"
                @recall-message="handleRecallMessage"
              />
              
              <ChatInput @send="handleSendMessage" />
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 弹窗 -->
    <FriendRequestModal
      v-model="showFriendRequests"
      @refresh="handleRefreshFriends"
    />
    
    <CreateGroupModal
      :show="showCreateGroup"
      @close="showCreateGroup = false"
      @success="handleCreateGroupSuccess"
    />
    
    <GroupDetailModal
      v-if="selectedGroupId"
      :show="showGroupDetail"
      :group-id="selectedGroupId"
      @close="showGroupDetail = false"
      @refresh="handleRefreshGroups"
    />

    <!-- 用户简介弹窗 -->
    <UserProfileModal
      v-if="selectedUserId"
      :show="showUserProfile"
      :user-id="selectedUserId"
      @close="showUserProfile = false"
      @send-message="handleProfileSendMessage"
      @add-friend="handleProfileAddFriend"
    />

    <!-- 发送好友请求弹窗 -->
    <SendFriendRequestModal
      v-if="friendRequestTarget"
      :show="showSendFriendRequest"
      :to-user="friendRequestTarget"
      @close="showSendFriendRequest = false; friendRequestTarget = null"
      @send="handleSendFriendRequest"
    />
  </div>
</template>

<style scoped>
@keyframes float {
  0%, 100% {
    transform: translateY(0px);
  }
  50% {
    transform: translateY(-20px);
  }
}

.animate-float {
  animation: float 3s ease-in-out infinite;
}
</style>
