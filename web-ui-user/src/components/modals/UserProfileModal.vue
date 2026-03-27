<script setup lang="ts">
import { ref, watch, computed } from 'vue';
import { MessageCircle, UserPlus, Calendar, FileText, Heart, MessageSquare, BookOpen } from 'lucide-vue-next';
import BaseModal from './BaseModal.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import { getUserInfo, getUserStatsByUserId, type UserStats } from '@/api/user/user';
import { checkIsFriend } from '@/api/social/friend';
import { useSiteConfigStore } from '@/stores/siteConfig';
import { extractApiData } from '@/utils/api-helper';
import { DateHelper } from '@/utils/date-helper';
import type { UserInfo } from '@/types';

const props = defineProps<{
  show: boolean;
  userId: number;
}>();

const emit = defineEmits<{
  close: [];
  'send-message': [userId: number];
  'add-friend': [user: UserInfo];
}>();

const siteConfigStore = useSiteConfigStore();
const loading = ref(false);
const userInfo = ref<UserInfo | null>(null);
const userStats = ref<UserStats | null>(null);
const isFriend = ref(false);

// 加载用户信息
const loadUserProfile = async () => {
  if (!props.userId) return;
  loading.value = true;

  try {
    const [infoRes, statsRes, friendRes] = await Promise.all([
      getUserInfo(props.userId),
      getUserStatsByUserId(props.userId),
      checkIsFriend(props.userId).catch(() => ({ code: 200, data: false }))
    ]);

    userInfo.value = extractApiData(infoRes);
    userStats.value = extractApiData(statsRes);
    isFriend.value = !!extractApiData(friendRes);
  } catch (error) {
    console.error('加载用户信息失败:', error);
  } finally {
    loading.value = false;
  }
};

// 统计项配置
const statItems = computed(() => {
  if (!userStats.value) return [];
  return [
    ...(siteConfigStore.messageEnabled ? [{ icon: FileText, label: '留言', value: userStats.value.messageCount }] : []),
    { icon: BookOpen, label: '文章', value: userStats.value.articleCount },
    { icon: Heart, label: '获赞', value: userStats.value.likeCount },
    { icon: MessageSquare, label: '评论', value: userStats.value.commentCount },
  ];
});

const handleSendMessage = () => {
  emit('send-message', props.userId);
  emit('close');
};

const handleAddFriend = () => {
  if (userInfo.value) {
    emit('add-friend', userInfo.value);
  }
};

watch(() => props.show, (val) => {
  if (val) loadUserProfile();
});
</script>

<template>
  <BaseModal
    :show="show"
    title=""
    max-width="max-w-md"
    @close="$emit('close')"
  >
    <!-- 加载状态 -->
    <div v-if="loading" class="flex items-center justify-center py-16">
      <div class="w-10 h-10 border-4 border-indigo-200 border-t-indigo-500 rounded-full animate-spin"></div>
    </div>

    <div v-else-if="userInfo" class="pb-6">
      <!-- 顶部背景 + 头像 -->
      <div class="relative">
        <div class="h-28 bg-gradient-to-r from-indigo-500 via-purple-500 to-pink-500 rounded-t-2xl"></div>
        <div class="absolute -bottom-10 left-1/2 -translate-x-1/2">
          <div class="ring-4 ring-white dark:ring-slate-800 rounded-full">
            <UserAvatar
              :user="userInfo"
              :size="80"
            />
          </div>
        </div>
      </div>

      <!-- 用户信息 -->
      <div class="pt-14 px-6 text-center">
        <h3 class="text-xl font-bold text-gray-900 dark:text-white mb-1">
          {{ userInfo.nickname }}
        </h3>
        <p class="text-sm text-gray-500 dark:text-slate-400 mb-1">
          @{{ userInfo.username }}
        </p>
        <p v-if="userInfo.signature" class="text-sm text-gray-400 dark:text-slate-500 mb-4 italic">
          {{ userInfo.signature }}
        </p>
        <p v-else class="text-sm text-gray-300 dark:text-slate-600 mb-4 italic">
          这个人很懒，什么都没写
        </p>

        <!-- 统计数据 -->
        <div v-if="userStats" :class="['grid gap-3 mb-6', statItems.length >= 4 ? 'grid-cols-4' : 'grid-cols-3']">
          <div
            v-for="item in statItems"
            :key="item.label"
            class="flex flex-col items-center p-2 rounded-xl bg-gray-50 dark:bg-slate-700/40"
          >
            <component :is="item.icon" class="w-4 h-4 text-indigo-500 dark:text-indigo-400 mb-1" />
            <span class="text-lg font-bold text-gray-900 dark:text-white">{{ item.value }}</span>
            <span class="text-xs text-gray-500 dark:text-slate-400">{{ item.label }}</span>
          </div>
        </div>

        <!-- 操作按钮 -->
        <div class="flex gap-3">
          <button
            v-if="siteConfigStore.chatEnabled && isFriend"
            @click="handleSendMessage"
            class="flex-1 flex items-center justify-center gap-2 px-4 py-2.5 bg-gradient-to-r from-indigo-500 to-purple-500 hover:from-indigo-600 hover:to-purple-600 text-white rounded-xl font-medium transition-all shadow-sm hover:shadow-md"
          >
            <MessageCircle class="w-4 h-4" />
            <span>发消息</span>
          </button>
          <button
            v-else
            @click="handleAddFriend"
            class="flex-1 flex items-center justify-center gap-2 px-4 py-2.5 bg-gradient-to-r from-green-500 to-emerald-500 hover:from-green-600 hover:to-emerald-600 text-white rounded-xl font-medium transition-all shadow-sm hover:shadow-md"
          >
            <UserPlus class="w-4 h-4" />
            <span>添加好友</span>
          </button>
        </div>
      </div>
    </div>
  </BaseModal>
</template>
