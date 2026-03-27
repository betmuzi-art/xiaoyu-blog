<script setup lang="ts">
import { ref, watch, nextTick } from 'vue';
import { MessageCircle, Undo2 } from 'lucide-vue-next';
import { useThrottleFn } from '@vueuse/core';
import MessageBubble from './MessageBubble.vue';
import ContextMenu from '@/components/common/ContextMenu.vue';
import { useContextMenu } from '@/composables/useContextMenu';
import type { OptimisticChatMessage } from '@/stores/chat';

interface Props {
  messages: OptimisticChatMessage[];
  isGroupChat: boolean;
  currentUserId?: number;
  isDev?: boolean;
}

interface Emits {
  (e: 'retry-message', message: OptimisticChatMessage): void;
  (e: 'recall-message', message: OptimisticChatMessage): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const messagesContainer = ref<HTMLElement | null>(null);
const contextMenu = useContextMenu();

const isMyMessage = (senderId: number) => {
  return senderId === props.currentUserId;
};

const handleMessageContextMenu = (event: MouseEvent, message: OptimisticChatMessage) => {
  contextMenu.show(event, [
    {
      label: '撤回',
      icon: Undo2,
      action: () => {
        emit('recall-message', message);
      }
    }
  ], '消息操作');
};

const scrollToBottom = (smooth = true) => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTo({
      top: messagesContainer.value.scrollHeight,
      behavior: smooth ? 'smooth' : 'auto'
    });
  }
};

const throttledScrollToBottom = useThrottleFn(() => {
  scrollToBottom(true);
}, 200);

const formatTimestamp = (dateString: string) => {
  const date = new Date(dateString);
  const now = new Date();
  
  if (date.toDateString() === now.toDateString()) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
  }
  
  const yesterday = new Date(now);
  yesterday.setDate(yesterday.getDate() - 1);
  if (date.toDateString() === yesterday.toDateString()) {
    return `昨天 ${date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })}`;
  }
  
  if (date.getFullYear() === now.getFullYear()) {
    return date.toLocaleDateString('zh-CN', { 
      month: '2-digit', 
      day: '2-digit', 
      hour: '2-digit', 
      minute: '2-digit' 
    });
  }
  
  return date.toLocaleDateString('zh-CN', { 
    year: 'numeric',
    month: '2-digit', 
    day: '2-digit', 
    hour: '2-digit', 
    minute: '2-digit' 
  });
};

const shouldShowTimestamp = (currentIndex: number) => {
  if (currentIndex === 0) return true;
  
  const currentMsg = props.messages[currentIndex];
  const prevMsg = props.messages[currentIndex - 1];
  
  if (!currentMsg || !prevMsg) return true;
  
  const currentTime = new Date(currentMsg.createTime).getTime();
  const prevTime = new Date(prevMsg.createTime).getTime();
  
  return (currentTime - prevTime) > 300000; // 5分钟
};

watch(() => props.messages.length, (newLength, oldLength) => {
  nextTick(() => {
    if (newLength > oldLength) {
      throttledScrollToBottom();
    }
  });
});

defineExpose({
  scrollToBottom
});
</script>

<template>
  <div ref="messagesContainer" class="flex-1 p-4 md:p-6 overflow-y-auto scrollbar-hide">
    <div v-if="messages.length > 0" class="space-y-3">
      <template v-for="(message, index) in messages" :key="message.id">
        <!-- 时间戳分隔 -->
        <div v-if="shouldShowTimestamp(index)" class="flex justify-center my-4">
          <span class="px-3 py-1 bg-gray-200/80 dark:bg-slate-700/80 text-gray-600 dark:text-slate-400 text-xs rounded-full backdrop-blur-sm">
            {{ formatTimestamp(message.createTime) }}
          </span>
        </div>

        <!-- 消息气泡 -->
        <MessageBubble
          :message="message"
          :is-my-message="isMyMessage(message.senderId)"
          :is-group-chat="isGroupChat"
          :is-dev="isDev"
          @retry="emit('retry-message', message)"
          @contextmenu="handleMessageContextMenu"
        />
      </template>
    </div>
    
    <!-- 空状态 -->
    <div v-else class="h-full flex items-center justify-center">
      <div class="text-center text-gray-400 dark:text-slate-500">
        <MessageCircle class="w-16 h-16 mx-auto mb-3 opacity-50" />
        <p class="text-sm">暂无聊天记录</p>
        <p class="text-xs mt-1">发送一条消息开始聊天吧</p>
      </div>
    </div>
    
    <!-- 右键菜单 -->
    <ContextMenu
      v-model:visible="contextMenu.visible.value"
      :position="contextMenu.position.value"
      :items="contextMenu.items.value"
      :title="contextMenu.title.value"
      @close="contextMenu.hide()"
    />
  </div>
</template>

<style scoped>
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
</style>
