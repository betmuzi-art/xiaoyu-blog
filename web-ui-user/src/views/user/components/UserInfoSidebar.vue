<script setup lang="ts">
import { Edit, Key, LogOut, ArrowLeft, UserPlus } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import type { UserInfo } from '@/types';
import type { UserStats } from '@/api/user/user';

interface Props {
  user: UserInfo;
  stats: UserStats;
  formatNumber: (num: number) => string;
  showBackButton?: boolean;
  showEditButtons?: boolean;
  showFriendButton?: boolean;
  isFriend?: boolean;
  friendRequestSent?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  showBackButton: false,
  showEditButtons: false,
  showFriendButton: false,
  isFriend: false,
  friendRequestSent: false
});

const emit = defineEmits<{
  back: [];
  editProfile: [];
  changePassword: [];
  logout: [];
  addFriend: [];
}>();
</script>

<template>
  <div class="sticky top-24 space-y-6 max-h-[calc(100vh-8rem)] overflow-y-auto scrollbar-hide">
    <!-- 返回按钮 -->
    <button
      v-if="showBackButton"
      @click="emit('back')"
      class="w-full px-4 py-2.5 bg-white dark:bg-slate-800 text-gray-700 dark:text-slate-200 rounded-xl font-medium hover:bg-gray-50 dark:hover:bg-slate-700 transition-all duration-200 flex items-center justify-center gap-2 shadow-lg"
    >
      <ArrowLeft class="w-4 h-4" />
      返回
    </button>

    <!-- 用户信息卡 -->
    <div class="bg-white dark:bg-slate-800 rounded-3xl shadow-lg p-6 border border-gray-100 dark:border-slate-700">
      <!-- 头像 -->
      <div class="flex justify-center mb-4">
        <div class="avatar-ring w-24 h-24 rounded-full bg-gradient-to-br from-white to-gray-100 dark:from-slate-700 dark:to-slate-800 p-1 shadow-xl">
          <div class="w-full h-full border-4 border-white dark:border-slate-900 rounded-full overflow-hidden">
            <UserAvatar :user="user" :size="88" />
          </div>
        </div>
      </div>

      <!-- 用户信息 -->
      <div class="text-center mb-6">
        <h3 class="text-xl font-bold text-gray-900 dark:text-white mb-1">
          {{ user.nickname }}
        </h3>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          @{{ user.username }}
        </p>
      </div>

      <!-- 统计数据 -->
      <div class="grid grid-cols-3 gap-4 mb-6 pb-6 border-b border-gray-100 dark:border-slate-700">
        <div class="text-center">
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.messageCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400">留言</div>
        </div>
        <div class="text-center">
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.likeCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400">获赞</div>
        </div>
        <div class="text-center">
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.commentCount }}</div>
          <div class="text-xs text-gray-500 dark:text-slate-400">评论</div>
        </div>
      </div>

      <!-- 博客统计数据 -->
      <div class="grid grid-cols-2 gap-4 mb-6 pb-6 border-b border-gray-100 dark:border-slate-700">
        <div class="text-center p-3 bg-gradient-to-br from-green-50 to-emerald-50 dark:from-green-900/20 dark:to-emerald-900/20 rounded-xl border border-green-100 dark:border-green-800/30">
          <div class="text-xl font-bold text-green-600 dark:text-green-400">{{ stats.articleCount }}</div>
          <div class="text-xs text-gray-600 dark:text-slate-400">文章</div>
        </div>
        <div class="text-center p-3 bg-gradient-to-br from-purple-50 to-pink-50 dark:from-purple-900/20 dark:to-pink-900/20 rounded-xl border border-purple-100 dark:border-purple-800/30">
          <div class="text-xl font-bold text-purple-600 dark:text-purple-400">{{ stats.columnCount }}</div>
          <div class="text-xs text-gray-600 dark:text-slate-400">专栏</div>
        </div>
      </div>

      <!-- 社交统计数据 -->
      <div class="grid grid-cols-2 gap-4 mb-6 pb-6 border-b border-gray-100 dark:border-slate-700">
        <div class="text-center p-3 bg-gradient-to-br from-orange-50 to-red-50 dark:from-orange-900/20 dark:to-red-900/20 rounded-xl border border-orange-100 dark:border-orange-800/30">
          <div class="text-xl font-bold text-orange-600 dark:text-orange-400">{{ formatNumber(stats.followerCount) }}</div>
          <div class="text-xs text-gray-600 dark:text-slate-400">粉丝</div>
        </div>
        <div class="text-center p-3 bg-gradient-to-br from-cyan-50 to-blue-50 dark:from-cyan-900/20 dark:to-blue-900/20 rounded-xl border border-cyan-100 dark:border-cyan-800/30">
          <div class="text-xl font-bold text-cyan-600 dark:text-cyan-400">{{ formatNumber(stats.followingCount) }}</div>
          <div class="text-xs text-gray-600 dark:text-slate-400">关注</div>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div v-if="showEditButtons" class="space-y-2">
        <button
          @click="emit('editProfile')"
          class="w-full px-4 py-2.5 bg-indigo-50 dark:bg-indigo-900/20 text-indigo-600 dark:text-indigo-400 rounded-xl font-medium hover:bg-indigo-100 dark:hover:bg-indigo-900/30 transition-all duration-200 flex items-center justify-center gap-2"
        >
          <Edit class="w-4 h-4" />
          编辑资料
        </button>
        <button
          @click="emit('changePassword')"
          class="w-full px-4 py-2.5 bg-gray-50 dark:bg-slate-700 text-gray-700 dark:text-slate-200 rounded-xl font-medium hover:bg-gray-100 dark:hover:bg-slate-600 transition-all duration-200 flex items-center justify-center gap-2"
        >
          <Key class="w-4 h-4" />
          修改密码
        </button>
        <button
          @click="emit('logout')"
          class="w-full px-4 py-2.5 bg-red-50 dark:bg-red-900/20 text-red-600 dark:text-red-400 rounded-xl font-medium hover:bg-red-100 dark:hover:bg-red-900/30 transition-all duration-200 flex items-center justify-center gap-2"
        >
          <LogOut class="w-4 h-4" />
          退出登录
        </button>
      </div>

      <!-- 好友按钮 -->
      <div v-if="showFriendButton" class="space-y-2">
        <button
          v-if="isFriend"
          disabled
          class="w-full px-4 py-2.5 bg-gray-300 dark:bg-slate-600 text-gray-600 dark:text-slate-300 rounded-xl font-medium flex items-center justify-center gap-2 cursor-not-allowed"
        >
          <UserPlus class="w-4 h-4" />
          已是好友
        </button>
        <button
          v-else-if="friendRequestSent"
          disabled
          class="w-full px-4 py-2.5 bg-gray-300 dark:bg-slate-600 text-gray-600 dark:text-slate-300 rounded-xl font-medium flex items-center justify-center gap-2 cursor-not-allowed"
        >
          <UserPlus class="w-4 h-4" />
          请求已发送
        </button>
        <button
          v-else
          @click="emit('addFriend')"
          class="w-full px-4 py-2.5 bg-gradient-to-r from-indigo-500 to-purple-500 text-white rounded-xl font-medium hover:from-indigo-600 hover:to-purple-600 transition-all duration-200 flex items-center justify-center gap-2"
        >
          <UserPlus class="w-4 h-4" />
          添加好友
        </button>
      </div>
    </div>

    <!-- 额外内容插槽 -->
    <slot name="extra" />
  </div>
</template>

<style scoped>
.avatar-ring {
  animation: avatar-glow 3s ease-in-out infinite;
}

@keyframes avatar-glow {
  0%, 100% {
    box-shadow: 0 0 20px rgba(99, 102, 241, 0.3), 0 0 40px rgba(139, 92, 246, 0.2);
  }
  50% {
    box-shadow: 0 0 30px rgba(99, 102, 241, 0.5), 0 0 60px rgba(139, 92, 246, 0.3);
  }
}

.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
</style>
