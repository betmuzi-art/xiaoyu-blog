<script setup lang="ts">
import { ref, computed } from 'vue';
import { Check, CheckCheck, Eye } from 'lucide-vue-next';
import { getGroupMessageReadStatus } from '@/api/chat/chat';
import type { GroupMessageReadStatus as ReadStatus } from '@/api/chat/chat';
import { extractApiData } from '@/utils/api-helper';
import UserAvatar from './UserAvatar.vue';

interface Props {
  messageId: number | null;  // 允许 null
  readCount: number | null;  // 允许 null
  totalCount: number | null;  // 允许 null
  isMine: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  messageId: null,
  readCount: 0,
  totalCount: 0,
  isMine: false
});

// 是否显示详情弹窗
const showDetail = ref(false);

// 已读详情数据
const readDetail = ref<ReadStatus | null>(null);

// 加载状态
const loading = ref(false);

// 已读率（基于弹窗数据）
const detailReadRate = computed(() => {
  if (!readDetail.value) return 0;
  if (readDetail.value.totalCount === 0) return 100;
  if (readDetail.value.totalCount === undefined || readDetail.value.totalCount === null) return 0;
  return Math.round((readDetail.value.readCount / readDetail.value.totalCount) * 100);
});

// 已读率（基于props）
const readRate = computed(() => {
  // 如果总人数为0（只有发送者自己），返回100%
  if (props.totalCount === 0) return 100;
  if (props.totalCount === undefined || props.totalCount === null) return 0;
  if (props.readCount === undefined || props.readCount === null) return 0;
  return Math.round((props.readCount / props.totalCount) * 100);
});

// 已读状态文本
const statusText = computed(() => {
  // 如果总人数为0（群里只有发送者自己），不显示已读状态
  if (props.totalCount === 0) {
    return '无其他成员';
  }
  // 如果没人已读
  if (props.readCount === 0) {
    return '未读';
  }
  // 如果全部已读
  if (props.readCount === props.totalCount) {
    return '全部已读';
  }
  // 部分已读
  return `${props.readCount}/${props.totalCount}`;
});

// 已读状态颜色
const statusColor = computed(() => {
  if (props.totalCount === 0) return 'text-gray-400';
  if (props.readCount === 0) return 'text-gray-400';
  if (props.readCount === props.totalCount) return 'text-green-500';
  return 'text-blue-500';
});

// 加载已读详情
const loadReadDetail = async () => {
  if (loading.value) return;
  
  // 检查 messageId 是否有效
  if (!props.messageId || props.messageId === null || props.messageId === undefined) {
    console.warn('[GroupMessageReadStatus] messageId 无效，无法加载已读详情:', props.messageId);
    return;
  }

  loading.value = true;
  try {
    const response = await getGroupMessageReadStatus(props.messageId, true);
    readDetail.value = extractApiData(response);

    showDetail.value = true;
  } catch (error) {
    console.error('[GroupMessageReadStatus] 加载已读详情失败:', error);
  } finally {
    loading.value = false;
  }
};

// 格式化时间
const formatTime = (timeStr: string) => {
  const date = new Date(timeStr);
  const now = new Date();
  
  // 今天
  if (date.toDateString() === now.toDateString()) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
  }
  
  // 昨天
  const yesterday = new Date(now);
  yesterday.setDate(yesterday.getDate() - 1);
  if (date.toDateString() === yesterday.toDateString()) {
    return `昨天 ${date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })}`;
  }
  
  // 其他
  return date.toLocaleDateString('zh-CN', { 
    month: '2-digit', 
    day: '2-digit', 
    hour: '2-digit', 
    minute: '2-digit' 
  });
};
</script>

<template>
  <div class="inline-flex items-center gap-1">
    <!-- 已读状态指示器 -->
    <button
      v-if="isMine"
      @click="loadReadDetail"
      :disabled="!messageId || loading"
      :class="[
        'flex items-center gap-1 text-xs transition-all',
        statusColor,
        loading ? 'opacity-50 cursor-wait' : '',
        !messageId ? 'opacity-50 cursor-not-allowed' : 'hover:scale-110 cursor-pointer'
      ]"
      :title="!messageId ? '消息正在发送中...' : `点击查看详情 - ${statusText}`"
    >
      <!-- 图标 -->
      <CheckCheck 
        v-if="readCount === totalCount" 
        class="w-3.5 h-3.5" 
      />
      <Check 
        v-else-if="readCount != null && readCount > 0" 
        class="w-3.5 h-3.5" 
      />
      <Eye 
        v-else 
        class="w-3.5 h-3.5 opacity-50" 
      />
      
      <!-- 文本 -->
      <span class="font-medium">{{ statusText }}</span>
    </button>

    <!-- 已读详情弹窗 -->
    <Teleport to="body">
      <Transition
        enter-active-class="transition-all duration-200 ease-out"
        enter-from-class="opacity-0 scale-95"
        enter-to-class="opacity-100 scale-100"
        leave-active-class="transition-all duration-150 ease-in"
        leave-from-class="opacity-100 scale-100"
        leave-to-class="opacity-0 scale-95"
      >
        <div
          v-if="showDetail && readDetail"
          class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm"
          @click.self="showDetail = false"
        >
          <div class="bg-white dark:bg-slate-800 rounded-2xl shadow-2xl max-w-md w-full max-h-[80vh] overflow-hidden">
            <!-- 头部 -->
            <div class="px-6 py-4 border-b border-gray-200 dark:border-slate-700">
              <div class="flex items-center justify-between">
                <h3 class="text-lg font-bold text-gray-900 dark:text-white">
                  已读详情
                </h3>
                <button
                  @click="showDetail = false"
                  class="p-2 text-gray-400 hover:text-gray-600 dark:hover:text-gray-300 hover:bg-gray-100 dark:hover:bg-slate-700 rounded-lg transition-colors"
                >
                  <svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12" />
                  </svg>
                </button>
              </div>
              
              <!-- 统计信息 -->
              <div class="mt-4 flex items-center gap-4">
                <div class="flex-1">
                  <div class="text-2xl font-bold text-indigo-600 dark:text-indigo-400">
                    {{ readDetail.readCount || 0 }}/{{ readDetail.totalCount || 0 }}
                  </div>
                  <div class="text-xs text-gray-500 dark:text-slate-400 mt-1">
                    已读率 {{ detailReadRate }}%
                  </div>
                </div>
                
                <!-- 进度条 -->
                <div class="flex-1">
                  <div class="h-2 bg-gray-200 dark:bg-slate-700 rounded-full overflow-hidden">
                    <div
                      class="h-full bg-gradient-to-r from-indigo-500 to-purple-500 transition-all duration-500"
                      :style="{ width: `${detailReadRate}%` }"
                    ></div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 已读用户列表 -->
            <div class="overflow-y-auto max-h-[calc(80vh-180px)] p-4">
              <div v-if="readDetail.readUsers && readDetail.readUsers.length > 0" class="space-y-2">
                <div
                  v-for="user in readDetail.readUsers"
                  :key="user.userId"
                  class="flex items-center gap-3 p-3 rounded-xl hover:bg-gray-50 dark:hover:bg-slate-700/50 transition-colors"
                >
                  <UserAvatar
                    :user="{
                      nickname: user.nickname,
                      avatarUrl: user.avatarUrl,
                      color: user.avatarColor
                    }"
                    :size="40"
                  />
                  <div class="flex-1 min-w-0">
                    <div class="font-medium text-gray-900 dark:text-white truncate">
                      {{ user.nickname }}
                    </div>
                    <div class="text-xs text-gray-500 dark:text-slate-400">
                      {{ formatTime(user.readTime) }}
                    </div>
                  </div>
                  <CheckCheck class="w-5 h-5 text-green-500 flex-shrink-0" />
                </div>
              </div>
              
              <!-- 空状态 -->
              <div v-else class="text-center py-12">
                <Eye class="w-12 h-12 text-gray-300 dark:text-slate-600 mx-auto mb-3" />
                <p class="text-sm text-gray-400 dark:text-slate-500">
                  暂无人已读
                </p>
              </div>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>
