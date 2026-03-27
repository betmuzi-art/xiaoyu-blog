<script setup lang="ts">
import { AlertCircle, RefreshCw } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import GroupMessageReadStatus from '@/components/common/GroupMessageReadStatus.vue';
import type { OptimisticChatMessage } from '@/stores/chat';

interface Props {
  message: OptimisticChatMessage;
  isMyMessage: boolean;
  isGroupChat: boolean;
  isDev?: boolean;
}

interface Emits {
  (e: 'retry', message: OptimisticChatMessage): void;
  (e: 'contextmenu', event: MouseEvent, message: OptimisticChatMessage): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

/**
 * 实时判断消息是否可以撤回（在右键时调用，避免 computed 缓存导致状态不更新）
 */
const checkCanRecall = (): boolean => {
  if (!props.isMyMessage) return false;
  if (props.message.isRecalled) return false;
  // 允许 status 为 undefined（历史消息没有 status）或 'success'
  if (props.message.status === 'sending' || props.message.status === 'failed') return false;
  
  const sendTime = new Date(props.message.createTime).getTime();
  const now = Date.now();
  return (now - sendTime) < 2 * 60 * 1000; // 2分钟
};

const handleContextMenu = (event: MouseEvent) => {
  // 每次右键时实时判断是否可撤回
  if (checkCanRecall()) {
    event.preventDefault();
    event.stopPropagation(); // 阻止冒泡，避免触发 Layout 的全局右键菜单
    emit('contextmenu', event, props.message);
  }
};
</script>

<template>
  <div
    :class="[
      'flex gap-2 md:gap-3 items-end',
      isMyMessage ? 'flex-row-reverse' : 'flex-row'
    ]"
  >
    <!-- 头像 -->
    <UserAvatar
      :user="{
        nickname: message.senderNickname,
        avatarUrl: message.senderAvatarUrl,
        color: message.senderAvatarColor
      }"
      :size="32"
      class="flex-shrink-0 md:w-9 md:h-9"
    />
    
    <!-- 消息内容容器 -->
    <div :class="['flex flex-col gap-1', isMyMessage ? 'items-end' : 'items-start']">
      <!-- 已撤回的消息 -->
      <div v-if="message.isRecalled" class="px-3 md:px-4 py-2 md:py-2.5 text-sm text-gray-400 dark:text-slate-500 italic">
        {{ isMyMessage ? '你撤回了一条消息' : `${message.senderNickname} 撤回了一条消息` }}
      </div>
      
      <!-- 正常消息气泡 -->
      <template v-else>
        <div 
          :class="[
            'px-3 md:px-4 py-2 md:py-2.5 rounded-2xl break-words shadow-sm transition-all hover:shadow-md max-w-[75vw] md:max-w-[500px]',
            isMyMessage
              ? 'bg-gradient-to-br from-indigo-500 to-indigo-600 text-white rounded-tr-sm'
              : 'bg-gray-100 dark:bg-slate-700 text-gray-900 dark:text-white rounded-tl-sm'
          ]"
          @contextmenu="handleContextMenu"
        >
          <p class="text-sm leading-relaxed whitespace-pre-wrap">{{ message.content }}</p>
        </div>
        
        <!-- 消息状态与操作 -->
        <div class="flex items-center gap-2 px-1">
          <!-- 消息状态指示器（乐观 UI）- 私聊和群聊通用 -->
          <template v-if="isMyMessage">
            <!-- 发送中 -->
            <div 
              v-if="message.status === 'sending'"
              class="flex items-center gap-1.5 text-xs text-gray-400 dark:text-slate-500"
              title="发送中..."
            >
              <div class="w-3 h-3 border-2 border-gray-300 dark:border-slate-600 border-t-indigo-500 rounded-full animate-spin"></div>
              <span>发送中</span>
            </div>
            
            <!-- 发送失败 -->
            <div 
              v-else-if="message.status === 'failed'"
              class="flex items-center gap-1.5 text-xs text-red-500 cursor-pointer hover:text-red-600 transition-colors"
              @click="emit('retry', message)"
              title="点击重试"
            >
              <AlertCircle class="w-3 h-3" />
              <span>发送失败</span>
              <RefreshCw class="w-3 h-3" />
            </div>
            
            <!-- 发送成功 -->
            <template v-else>
              <!-- 私聊：显示已读/未读 -->
              <div 
                v-if="!isGroupChat"
                :class="[
                  'w-2 h-2 rounded-full transition-all duration-300',
                  message.isRead 
                    ? 'bg-green-500 shadow-sm shadow-green-500/50' 
                    : 'bg-gray-400 dark:bg-slate-600'
                ]"
                :title="message.isRead ? '已读' : '未读'"
              ></div>
              
              <!-- 群聊：显示已读人数 -->
              <GroupMessageReadStatus
                v-else-if="message.readCount != null && message.totalCount != null"
                :key="`msg-${message.id}-rc-${message.readCount}-tc-${message.totalCount}-${Date.now()}`"
                :message-id="message.id"
                :read-count="message.readCount"
                :total-count="message.totalCount"
                :is-mine="isMyMessage"
              />
            </template>
          </template>
          
          <!-- 调试信息（开发环境） -->
          <div v-if="isDev && isGroupChat" class="text-xs text-gray-400">
            {{ message.readCount }}/{{ message.totalCount }}
          </div>
        </div>
      </template>
    </div>
  </div>
</template>
