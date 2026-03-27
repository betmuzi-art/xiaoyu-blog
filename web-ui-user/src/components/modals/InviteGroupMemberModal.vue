<template>
  <BaseModal
    :show="show"
    title="邀请好友加入群组"
    @close="$emit('close')"
  >
    <div class="space-y-4">
      <!-- 搜索框 -->
      <div class="relative">
        <input
          v-model="searchKeyword"
          type="text"
          placeholder="搜索好友..."
          class="w-full pl-10 pr-4 py-2.5 bg-white dark:bg-slate-800 border border-gray-300 dark:border-slate-600 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 dark:focus:ring-indigo-400 focus:border-transparent transition-all"
        />
        <svg class="absolute left-3 top-3 w-5 h-5 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
        </svg>
      </div>

      <!-- 好友列表 -->
      <div v-if="loading" class="flex items-center justify-center py-8">
        <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-500"></div>
      </div>

      <div v-else-if="filteredFriends.length > 0" class="space-y-2 max-h-96 overflow-y-auto">
        <div
          v-for="friend in filteredFriends"
          :key="friend.friendId"
          @click="toggleSelect(friend.friendId)"
          class="flex items-center gap-3 p-3 bg-white dark:bg-slate-800 rounded-lg hover:bg-gray-50 dark:hover:bg-slate-700 transition-colors cursor-pointer"
          :class="{ 'ring-2 ring-indigo-500': selectedIds.includes(friend.friendId) }"
        >
          <input
            type="checkbox"
            :checked="selectedIds.includes(friend.friendId)"
            class="w-4 h-4 text-indigo-600 rounded focus:ring-indigo-500"
            @click.stop
          />
          <UserAvatar
            :user="{
              nickname: friend.nickname,
              avatarUrl: friend.avatarUrl,
              color: friend.avatarColor
            }"
            :size="40"
          />
          <div class="flex-1 min-w-0">
            <p class="font-medium text-gray-900 dark:text-white truncate">
              {{ friend.nickname }}
            </p>
          </div>
        </div>
      </div>

      <div v-else class="text-center py-8">
        <p class="text-sm text-gray-400 dark:text-slate-500">
          {{ searchKeyword ? '没有找到匹配的好友' : '暂无可邀请的好友' }}
        </p>
      </div>

      <!-- 已选择提示 -->
      <div v-if="selectedIds.length > 0" class="bg-indigo-50 dark:bg-indigo-900/20 rounded-lg p-3">
        <p class="text-sm text-indigo-700 dark:text-indigo-400">
          已选择 {{ selectedIds.length }} 位好友
        </p>
      </div>

      <!-- 按钮 -->
      <div class="flex gap-3 pt-4">
        <button
          type="button"
          @click="$emit('close')"
          class="flex-1 px-4 py-2.5 bg-gray-100 dark:bg-slate-700 text-gray-700 dark:text-slate-300 rounded-lg hover:bg-gray-200 dark:hover:bg-slate-600 transition-colors font-medium"
        >
          取消
        </button>
        <button
          type="button"
          @click="handleInvite"
          :disabled="submitting || selectedIds.length === 0"
          class="flex-1 px-4 py-2.5 bg-gradient-to-r from-indigo-500 to-purple-500 text-white rounded-lg hover:from-indigo-600 hover:to-purple-600 transition-all font-medium disabled:opacity-50 disabled:cursor-not-allowed"
        >
          {{ submitting ? '邀请中...' : `邀请 (${selectedIds.length})` }}
        </button>
      </div>
    </div>
  </BaseModal>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue';
import BaseModal from './BaseModal.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import { getFriendList } from '@/api/social/friend';
import { inviteGroupMembers } from '@/api/chat/group';
import type { Friend } from '@/api/chat/chat';
import { useToast } from '@/composables/useToast';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

const props = defineProps<{
  show: boolean;
  groupId: number;
}>();

const emit = defineEmits<{
  close: [];
  success: [];
}>();

const toast = useToast();

const loading = ref(false);
const submitting = ref(false);
const friends = ref<Friend[]>([]);
const selectedIds = ref<number[]>([]);
const searchKeyword = ref('');

// 过滤后的好友列表
const filteredFriends = computed(() => {
  if (!searchKeyword.value) return friends.value;
  
  const keyword = searchKeyword.value.toLowerCase();
  return friends.value.filter(friend =>
    friend.nickname.toLowerCase().includes(keyword)
  );
});

// 加载好友列表
const loadFriends = async () => {
  loading.value = true;

  try {
    const response = await getFriendList();
    friends.value = extractApiData(response);
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '加载好友列表失败'));
  } finally {
    loading.value = false;
  }
};

// 切换选择
const toggleSelect = (friendId: number) => {
  const index = selectedIds.value.indexOf(friendId);
  if (index > -1) {
    selectedIds.value.splice(index, 1);
  } else {
    selectedIds.value.push(friendId);
  }
};

// 邀请成员
const handleInvite = async () => {
  if (submitting.value || selectedIds.value.length === 0) return;

  submitting.value = true;

  try {
    await inviteGroupMembers(props.groupId, {
      userIds: selectedIds.value
    });

    toast.success('邀请成功');
    emit('success');
    emit('close');
    
    // 重置选择
    selectedIds.value = [];
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '邀请失败'));
  } finally {
    submitting.value = false;
  }
};

// 监听显示状态
watch(() => props.show, (newVal) => {
  if (newVal) {
    loadFriends();
    selectedIds.value = [];
    searchKeyword.value = '';
  }
});
</script>
