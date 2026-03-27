<script setup lang="ts">
import { ref, watch } from 'vue';
import { ElMessage } from 'element-plus';
import { UserPlus, Check, X, Clock, CheckCircle, XCircle } from 'lucide-vue-next';
import BaseModal from './BaseModal.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import { getReceivedRequests, acceptFriendRequest, rejectFriendRequest } from '@/api/social/friend';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import { DateHelper } from '@/utils/date-helper';
import { 
  FRIEND_REQUEST_STATUS, 
  getFriendRequestStatusText, 
  getFriendRequestStatusColor 
} from '@/constants/friend';
import type { FriendRequestVO } from '@/types';
import { useAsyncData } from '@/composables/useAsyncData';

const props = defineProps<{
  modelValue: boolean;
}>();

const emit = defineEmits(['update:modelValue', 'refresh']);

const processingIds = ref<Set<number>>(new Set());

// 使用 useAsyncData 加载数据
const { loading, data: requests, refresh: loadRequests } = useAsyncData<FriendRequestVO[]>(
  () => getReceivedRequests(),
  {
    immediate: false,
    errorMessage: '加载好友请求失败'
  }
);

// 格式化时间 - 使用 DateHelper
const formatTime = (timeStr: string) => {
  return DateHelper.formatRelativeTime(timeStr);
};

// 获取状态文本 - 使用常量
const getStatusText = (status: number) => {
  return getFriendRequestStatusText(status);
};

// 获取状态颜色 - 使用常量
const getStatusColor = (status: number) => {
  return getFriendRequestStatusColor(status);
};

// 接受好友请求
const handleAccept = async (requestId: number) => {
  processingIds.value.add(requestId);
  try {
    await acceptFriendRequest(requestId);
    ElMessage.success('已接受好友请求');
    
    // 更新本地状态
    const request = requests.value?.find(r => r.id === requestId);
    if (request) {
      request.status = FRIEND_REQUEST_STATUS.ACCEPTED;
    }
    
    // 通知父组件刷新好友列表
    emit('refresh');
  } catch (error: unknown) {
    const errorMsg = resolveErrorMessage(error, '操作失败');
    ElMessage.error(errorMsg);
  } finally {
    processingIds.value.delete(requestId);
  }
};

// 拒绝好友请求
const handleReject = async (requestId: number) => {
  processingIds.value.add(requestId);
  try {
    await rejectFriendRequest(requestId);
    ElMessage.success('已拒绝好友请求');
    
    // 更新本地状态
    const request = requests.value?.find(r => r.id === requestId);
    if (request) {
      request.status = FRIEND_REQUEST_STATUS.REJECTED;
    }
  } catch (error: unknown) {
    const errorMsg = resolveErrorMessage(error, '操作失败');
    ElMessage.error(errorMsg);
  } finally {
    processingIds.value.delete(requestId);
  }
};

// 关闭弹窗
const handleClose = () => {
  emit('update:modelValue', false);
};

// 监听弹窗打开，加载数据
watch(() => props.modelValue, (newVal) => {
  if (newVal) {
    loadRequests();
  }
});
</script>

<template>
  <BaseModal
    :show="modelValue"
    title="好友申请"
    max-width="max-w-2xl"
    @close="handleClose"
  >
    <div class="p-6">
      <!-- 加载状态 -->
      <div v-if="loading" class="flex items-center justify-center py-12">
        <div class="flex flex-col items-center gap-3">
          <div class="w-12 h-12 border-4 border-blue-200 border-t-blue-500 rounded-full animate-spin"></div>
          <p class="text-sm text-gray-500 dark:text-slate-400">加载中...</p>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-else-if="!requests || requests.length === 0" class="flex flex-col items-center justify-center py-12">
        <div class="w-24 h-24 bg-gradient-to-br from-blue-100 to-purple-100 dark:from-blue-900/20 dark:to-purple-900/20 rounded-full flex items-center justify-center mb-4">
          <UserPlus class="w-12 h-12 text-blue-500 dark:text-blue-400" />
        </div>
        <h3 class="text-lg font-semibold text-gray-900 dark:text-white mb-2">暂无好友申请</h3>
        <p class="text-sm text-gray-500 dark:text-slate-400">当有人向你发送好友请求时，会显示在这里</p>
      </div>

      <!-- 请求列表 -->
      <div v-else class="space-y-3 max-h-[500px] overflow-y-auto pr-2">
        <transition-group name="list" appear>
          <div
            v-for="(request, index) in requests"
            :key="request.id"
            class="bg-gray-50 dark:bg-slate-700/40 rounded-xl p-4 hover:bg-gray-100 dark:hover:bg-slate-700/60 transition-all duration-300"
            :style="{ transitionDelay: `${index * 50}ms` }"
          >
            <div class="flex items-start gap-4">
              <!-- 头像 -->
              <div class="flex-shrink-0 ring-2 ring-white dark:ring-slate-600 rounded-full">
                <UserAvatar
                  :user="{
                    avatarUrl: request.fromUserAvatarUrl,
                    nickname: request.fromUserNickname || '?',
                    color: request.fromUserAvatarColor || 'bg-gradient-to-br from-blue-400 to-purple-500'
                  }"
                  :size="56"
                />
              </div>

              <!-- 内容 -->
              <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2 mb-1">
                  <h4 class="text-base font-semibold text-gray-900 dark:text-white">
                    {{ request.fromUserNickname }}
                  </h4>
                  <span :class="['text-xs px-2 py-0.5 rounded-full', getStatusColor(request.status)]">
                    {{ getStatusText(request.status) }}
                  </span>
                </div>
                
                <p class="text-sm text-gray-600 dark:text-slate-300 mb-2 line-clamp-2">
                  {{ request.message || '我想加你为好友' }}
                </p>
                
                <div class="flex items-center gap-2 text-xs text-gray-400 dark:text-slate-500">
                  <Clock class="w-3 h-3" />
                  <span>{{ formatTime(request.createTime) }}</span>
                </div>
              </div>

              <!-- 操作按钮 -->
              <div class="flex-shrink-0 flex gap-2">
                <template v-if="request.status === FRIEND_REQUEST_STATUS.PENDING">
                  <button
                    @click="handleAccept(request.id)"
                    :disabled="processingIds.has(request.id)"
                    class="px-4 py-2 bg-gradient-to-r from-green-500 to-emerald-500 hover:from-green-600 hover:to-emerald-600 text-white rounded-lg font-medium transition-all duration-200 flex items-center gap-1.5 disabled:opacity-50 disabled:cursor-not-allowed shadow-sm hover:shadow-md"
                  >
                    <Check class="w-4 h-4" />
                    <span>接受</span>
                  </button>
                  <button
                    @click="handleReject(request.id)"
                    :disabled="processingIds.has(request.id)"
                    class="px-4 py-2 bg-gray-200 dark:bg-slate-600 hover:bg-gray-300 dark:hover:bg-slate-500 text-gray-700 dark:text-slate-200 rounded-lg font-medium transition-all duration-200 flex items-center gap-1.5 disabled:opacity-50 disabled:cursor-not-allowed"
                  >
                    <X class="w-4 h-4" />
                    <span>拒绝</span>
                  </button>
                </template>
                <template v-else-if="request.status === FRIEND_REQUEST_STATUS.ACCEPTED">
                  <div class="flex items-center gap-1.5 text-green-600 dark:text-green-400 px-3 py-2">
                    <CheckCircle class="w-4 h-4" />
                    <span class="text-sm font-medium">已添加</span>
                  </div>
                </template>
                <template v-else-if="request.status === FRIEND_REQUEST_STATUS.REJECTED">
                  <div class="flex items-center gap-1.5 text-gray-500 dark:text-slate-400 px-3 py-2">
                    <XCircle class="w-4 h-4" />
                    <span class="text-sm font-medium">已拒绝</span>
                  </div>
                </template>
              </div>
            </div>
          </div>
        </transition-group>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
/* 列表动画 */
.list-enter-active {
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.list-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.list-enter-from {
  opacity: 0;
  transform: translateY(20px) scale(0.95);
}

.list-leave-to {
  opacity: 0;
  transform: translateX(-20px) scale(0.95);
}

.list-move {
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

/* 文本截断 */
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 滚动条样式 */
.overflow-y-auto::-webkit-scrollbar {
  width: 6px;
}

.overflow-y-auto::-webkit-scrollbar-track {
  background: transparent;
}

.overflow-y-auto::-webkit-scrollbar-thumb {
  background: rgba(156, 163, 175, 0.3);
  border-radius: 3px;
}

.overflow-y-auto::-webkit-scrollbar-thumb:hover {
  background: rgba(156, 163, 175, 0.5);
}

.dark .overflow-y-auto::-webkit-scrollbar-thumb {
  background: rgba(148, 163, 184, 0.3);
}

.dark .overflow-y-auto::-webkit-scrollbar-thumb:hover {
  background: rgba(148, 163, 184, 0.5);
}
</style>
