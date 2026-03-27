<script setup lang="ts">
import { ArrowLeft, Users, Info } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import type { Friend } from '@/api/chat/chat';
import type { Group } from '@/api/chat/group';

interface Props {
  chat: Friend | Group;
}

interface Emits {
  (e: 'back'): void;
  (e: 'show-profile', friendId: number): void;
  (e: 'show-group-detail', group: Group): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const isFriend = (chat: any): chat is Friend => {
  return 'friendId' in chat;
};

const handleClickInfo = () => {
  if (isFriend(props.chat)) {
    emit('show-profile', props.chat.friendId);
  } else {
    emit('show-group-detail', props.chat as Group);
  }
};
</script>

<template>
  <div class="p-4 border-b border-gray-200 dark:border-slate-700/50 bg-white/50 dark:bg-slate-800/30 backdrop-blur-sm">
    <div class="flex items-center gap-3">
      <button
        @click="emit('back')"
        class="md:hidden p-2 -ml-2 text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-700 rounded-lg transition-colors"
      >
        <ArrowLeft class="w-5 h-5" />
      </button>

      <!-- 可点击的头像区域 -->
      <div class="flex items-center gap-3 cursor-pointer group flex-1 min-w-0" @click="handleClickInfo">
        <UserAvatar 
          v-if="isFriend(chat)"
          :user="{ 
            nickname: chat.nickname, 
            avatarUrl: chat.avatarUrl, 
            color: chat.avatarColor 
          }" 
          :size="40" 
        />
        <div v-else class="w-10 h-10 bg-gradient-to-br from-indigo-400 to-purple-400 rounded-xl flex items-center justify-center text-white shadow-lg flex-shrink-0">
          <Users class="w-5 h-5" />
        </div>
        <div class="min-w-0">
          <h3 class="font-bold text-gray-900 dark:text-white group-hover:text-indigo-600 dark:group-hover:text-indigo-400 transition-colors truncate">
            {{ isFriend(chat) ? chat.nickname : chat.name }}
          </h3>
          <p class="text-xs text-gray-500 dark:text-slate-400">
            <template v-if="isFriend(chat)">
              <span :class="chat.isOnline ? 'text-green-500' : ''">
                {{ chat.isOnline ? '在线' : '离线' }}
              </span>
              <span v-if="chat.signature" class="ml-2 truncate">· {{ chat.signature }}</span>
            </template>
            <template v-else>
              {{ (chat as Group).memberCount }} 名成员
            </template>
          </p>
        </div>
      </div>

      <!-- 详情按钮 -->
      <button
        @click="handleClickInfo"
        class="p-2 text-gray-400 dark:text-slate-500 hover:text-indigo-500 hover:bg-indigo-50 dark:hover:bg-indigo-900/20 rounded-lg transition-all flex-shrink-0"
        :title="isFriend(chat) ? '查看资料' : '群组详情'"
      >
        <Info class="w-5 h-5" />
      </button>
    </div>
  </div>
</template>
