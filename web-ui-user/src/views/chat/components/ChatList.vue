<script setup lang="ts">
import { MessageCircle, Users, Info } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import type { Friend } from '@/api/chat/chat';
import type { Group } from '@/api/chat/group';

interface Props {
  items: Friend[] | Group[];
  type: 'friends' | 'groups';
  selectedChat: Friend | Group | null;
  loading?: boolean;
  searchKeyword?: string;
}

interface Emits {
  (e: 'select', item: Friend | Group): void;
  (e: 'show-group-detail', group: Group): void;
  (e: 'create-group'): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const isFriend = (item: any): item is Friend => {
  return 'friendId' in item;
};

const isSelected = (item: Friend | Group) => {
  if (!props.selectedChat) return false;
  if (isFriend(item) && 'friendId' in props.selectedChat) {
    return item.friendId === props.selectedChat.friendId;
  }
  if (!isFriend(item) && !('friendId' in props.selectedChat)) {
    return item.id === props.selectedChat.id;
  }
  return false;
};
</script>

<template>
  <div class="p-2 space-y-1">
    <!-- 好友列表 -->
    <template v-if="type === 'friends'">
      <div
        v-for="friend in items as Friend[]"
        :key="friend.friendId"
        @click="emit('select', friend)"
        :class="[
          'flex items-center gap-3 p-3 rounded-xl cursor-pointer transition-all group',
          isSelected(friend)
            ? 'bg-gradient-to-r from-indigo-50 to-purple-50 dark:from-indigo-900/30 dark:to-purple-900/30 shadow-md'
            : 'hover:bg-white dark:hover:bg-slate-800'
        ]"
      >
        <div class="relative">
          <UserAvatar 
            :user="{ 
              nickname: friend.nickname, 
              avatarUrl: friend.avatarUrl, 
              color: friend.avatarColor 
            }" 
            :size="48" 
          />
          <div
            v-if="friend.isOnline"
            class="absolute bottom-0 right-0 w-3.5 h-3.5 bg-green-500 rounded-full border-2 border-white dark:border-slate-800 animate-pulse"
          ></div>
          <div
            v-if="friend.unreadCount && friend.unreadCount > 0"
            class="absolute -top-1 -right-1 min-w-[20px] h-5 px-1.5 bg-red-500 text-white text-xs font-bold rounded-full flex items-center justify-center shadow-lg animate-pulse"
          >
            {{ friend.unreadCount > 99 ? '99+' : friend.unreadCount }}
          </div>
        </div>
        <div class="flex-1 min-w-0">
          <div class="flex items-center justify-between mb-1">
            <h3 class="font-bold text-gray-900 dark:text-white text-sm truncate">
              {{ friend.nickname }}
            </h3>
          </div>
          <p class="text-xs text-gray-500 dark:text-slate-400 truncate">
            {{ friend.signature || '这个人很懒，什么都没写' }}
          </p>
        </div>
      </div>
      
      <div v-if="items.length === 0" class="text-center py-12">
        <MessageCircle class="w-12 h-12 text-gray-300 dark:text-slate-600 mx-auto mb-3" />
        <p class="text-sm text-gray-400 dark:text-slate-500">
          {{ loading ? '加载中...' : '没有找到好友' }}
        </p>
      </div>
    </template>

    <!-- 群聊列表 -->
    <template v-else>
      <div
        v-for="group in items as Group[]"
        :key="group.id"
        @click="emit('select', group)"
        @contextmenu.prevent="emit('show-group-detail', group)"
        :class="[
          'flex items-center gap-3 p-3 rounded-xl cursor-pointer transition-all group relative',
          isSelected(group)
            ? 'bg-gradient-to-r from-indigo-50 to-purple-50 dark:from-indigo-900/30 dark:to-purple-900/30 shadow-md'
            : 'hover:bg-white dark:hover:bg-slate-800'
        ]"
      >
        <div class="w-12 h-12 bg-gradient-to-br from-indigo-400 to-purple-400 rounded-xl flex items-center justify-center text-white font-bold shadow-lg">
          <Users class="w-6 h-6" />
        </div>
        <div class="flex-1 min-w-0">
          <div class="flex items-center justify-between mb-1">
            <h3 class="font-bold text-gray-900 dark:text-white text-sm truncate">
              {{ group.name }}
            </h3>
          </div>
          <p class="text-xs text-gray-500 dark:text-slate-400">
            {{ group.memberCount }} 名成员
          </p>
        </div>
        <button
          @click.stop="emit('show-group-detail', group)"
          class="opacity-0 group-hover:opacity-100 p-1.5 text-gray-400 hover:text-indigo-500 hover:bg-indigo-50 dark:hover:bg-indigo-900/20 rounded-lg transition-all"
          title="群组详情"
        >
          <Info class="w-4 h-4" />
        </button>
      </div>
      
      <div v-if="items.length === 0" class="text-center py-12">
        <Users class="w-12 h-12 text-gray-300 dark:text-slate-600 mx-auto mb-3" />
        <p class="text-sm text-gray-400 dark:text-slate-500">
          {{ searchKeyword ? '没有找到群聊' : '暂无群聊' }}
        </p>
        <button
          v-if="!searchKeyword"
          @click="emit('create-group')"
          class="mt-3 px-4 py-2 bg-indigo-500 text-white text-sm rounded-lg hover:bg-indigo-600 transition-colors"
        >
          创建群组
        </button>
      </div>
    </template>
  </div>
</template>
