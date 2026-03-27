<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { MessageCircle, X } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import { useChatStore } from '@/stores/chat';
import { useUserStore } from '@/stores/user';
import SocketService from '@/utils/socket-service';
import type { ChatMessage } from '@/api/chat/chat';

const router = useRouter();
const route = useRoute();
const chatStore = useChatStore();
const userStore = useUserStore();
const socketService = SocketService;

// 通知列表
const toasts = ref<Array<{
  id: string;
  message: ChatMessage;
  senderInfo: {
    nickname: string;
    avatarUrl?: string;
    color?: string;
  };
}>>([]);

// 自动关闭定时器
const timers = new Map<string, number>();

// 检查是否在聊天页面
const isInChatPage = () => {
  return route.path === '/chat';
};

// 检查是否正在与该用户聊天
const isChattingWith = (senderId: number) => {
  return isInChatPage() && chatStore.activeChatId === senderId;
};

// 接收消息处理
const handleChatMessage = (payload: ChatMessage) => {
  // 如果是自己发送的消息，不显示通知
  if (payload.senderId === userStore.userInfo?.id) {
    return;
  }

  // 如果正在与该用户聊天，不显示通知
  if (isChattingWith(payload.senderId)) {
    return;
  }

  // 查找发送者信息
  const sender = chatStore.friendList.find(f => f.friendId === payload.senderId);
  
  if (!sender) {
    console.warn('[ChatMessageToast] 未找到发送者信息:', payload.senderId);
    return;
  }

  // 创建通知
  const toastId = `${Date.now()}-${payload.senderId}`;
  const toast = {
    id: toastId,
    message: payload,
    senderInfo: {
      nickname: sender.nickname,
      avatarUrl: sender.avatarUrl,
      color: sender.avatarColor
    }
  };

  // 添加到通知列表
  toasts.value.push(toast);

  // 播放提示音（可选）
  playNotificationSound();

  // 设置自动关闭定时器（5秒后自动关闭）
  const timer = window.setTimeout(() => {
    removeToast(toastId);
  }, 5000);
  
  timers.set(toastId, timer);
};

// 移除通知
const removeToast = (toastId: string) => {
  const index = toasts.value.findIndex(t => t.id === toastId);
  if (index > -1) {
    toasts.value.splice(index, 1);
  }
  
  // 清除定时器
  const timer = timers.get(toastId);
  if (timer) {
    clearTimeout(timer);
    timers.delete(toastId);
  }
};

// 点击通知,跳转到聊天页面
const handleToastClick = async (toast: typeof toasts.value[0]) => {
  // 移除通知
  removeToast(toast.id);
  
  // 跳转到聊天页面（使用 query 参数传递 friendId）
  await router.push({
    path: '/chat',
    query: {
      friendId: toast.message.senderId.toString()
    }
  });
};

// 播放提示音
const playNotificationSound = () => {
  try {
    const audio = new Audio('/comment.mp3'); // 复用评论提示音
    audio.volume = 0.5;
    audio.play().catch(err => {
      console.warn('[ChatMessageToast] 播放提示音失败:', err);
    });
  } catch (error) {
    console.warn('[ChatMessageToast] 播放提示音失败:', error);
  }
};

// 格式化消息内容（截断过长的消息）
const formatContent = (content: string, maxLength: number = 50) => {
  if (content.length <= maxLength) {
    return content;
  }
  return content.substring(0, maxLength) + '...';
};

// 初始化
onMounted(() => {
  // 监听聊天消息
  socketService.on('CHAT_MSG', handleChatMessage);
});

// 清理
onUnmounted(() => {
  // 移除监听器
  socketService.off('CHAT_MSG', handleChatMessage);
  
  // 清除所有定时器
  timers.forEach(timer => clearTimeout(timer));
  timers.clear();
});
</script>

<template>
  <!-- 通知容器 - 固定在右上角 -->
  <div class="fixed top-20 right-4 z-[9999] space-y-2 pointer-events-none">
    <TransitionGroup name="toast">
      <div
        v-for="toast in toasts"
        :key="toast.id"
        class="chat-message-toast bg-white dark:bg-slate-800 rounded-xl shadow-2xl border border-gray-200 dark:border-slate-700 overflow-hidden pointer-events-auto cursor-pointer hover:scale-105 transition-transform duration-200"
        @click="handleToastClick(toast)"
      >
        <!-- 顶部进度条 -->
        <div class="h-1 bg-gradient-to-r from-blue-500 to-purple-500 animate-progress"></div>
        
        <div class="p-4 flex items-start gap-3">
          <!-- 头像 -->
          <div class="flex-shrink-0">
            <UserAvatar
              :user="{
                avatarUrl: toast.senderInfo.avatarUrl,
                nickname: toast.senderInfo.nickname,
                color: toast.senderInfo.color
              }"
              :size="40"
            />
          </div>
          
          <!-- 内容 -->
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2 mb-1">
              <MessageCircle :size="14" class="text-blue-500 flex-shrink-0" />
              <span class="text-sm font-bold text-gray-900 dark:text-white truncate">
                {{ toast.senderInfo.nickname }}
              </span>
            </div>
            <p class="text-sm text-gray-700 dark:text-slate-300 line-clamp-2">
              {{ formatContent(toast.message.content) }}
            </p>
          </div>
          
          <!-- 关闭按钮 -->
          <button
            @click.stop="removeToast(toast.id)"
            class="flex-shrink-0 text-gray-400 hover:text-gray-600 dark:hover:text-slate-200 transition-colors"
          >
            <X :size="16" />
          </button>
        </div>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
/* Toast 动画 */
.toast-enter-active {
  animation: toast-slide-in 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.toast-leave-active {
  animation: toast-slide-out 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

@keyframes toast-slide-in {
  0% {
    opacity: 0;
    transform: translateX(100%) scale(0.8);
  }
  60% {
    transform: translateX(-10px) scale(1.05);
  }
  100% {
    opacity: 1;
    transform: translateX(0) scale(1);
  }
}

@keyframes toast-slide-out {
  0% {
    opacity: 1;
    transform: translateX(0) scale(1);
  }
  100% {
    opacity: 0;
    transform: translateX(100%) scale(0.8);
  }
}

/* 进度条动画 */
@keyframes progress {
  0% {
    width: 100%;
  }
  100% {
    width: 0%;
  }
}

.animate-progress {
  animation: progress 5s linear;
}

/* Toast 样式 */
.chat-message-toast {
  width: 320px;
  max-width: calc(100vw - 2rem);
}

/* 文本截断 */
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 移动端适配 */
@media (max-width: 640px) {
  .chat-message-toast {
    width: calc(100vw - 2rem);
  }
}

/* 暗色模式优化 */
.dark .chat-message-toast {
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.5);
}
</style>
