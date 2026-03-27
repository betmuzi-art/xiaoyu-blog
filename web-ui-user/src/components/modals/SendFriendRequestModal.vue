<script setup lang="ts">
import { ref } from 'vue';
import { UserPlus } from 'lucide-vue-next';
import BaseModal from './BaseModal.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import { usePermission } from '@/composables/usePermission';
import type { UserInfo } from '@/types';

const props = defineProps<{
  toUser: UserInfo | null;
  show?: boolean;
}>();

const emit = defineEmits(['close', 'send']);
const { hasPermission } = usePermission();

const message = ref('你好，我想加你为好友');
const isSending = ref(false);

// 发送请求
const handleSend = () => {
  if (!message.value.trim()) {
    return;
  }
  
  if (!hasPermission('friend:add')) {
    return;
  }
  
  isSending.value = true;
  emit('send', message.value.trim());
  
  // 重置状态会在父组件关闭弹窗后自动完成
  setTimeout(() => {
    isSending.value = false;
  }, 1000);
};

// 关闭弹窗
const handleClose = () => {
  if (!isSending.value) {
    emit('close');
  }
};
</script>

<template>
  <BaseModal
    :show="show !== false"
    title="添加好友"
    max-width="max-w-md"
    @close="handleClose"
  >
    <div class="p-6">
      <!-- 用户信息 -->
      <div v-if="toUser" class="flex items-center gap-4 mb-6 p-4 bg-gray-50 dark:bg-slate-700/40 rounded-xl">
        <UserAvatar
          :user="toUser"
          :size="56"
        />
        <div>
          <h3 class="text-lg font-semibold text-gray-900 dark:text-white">
            {{ toUser.nickname }}
          </h3>
          <p class="text-sm text-gray-500 dark:text-slate-400">
            @{{ toUser.username }}
          </p>
        </div>
      </div>

      <!-- 验证消息输入 -->
      <div class="mb-6">
        <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
          验证消息
        </label>
        <textarea
          v-model="message"
          :disabled="isSending"
          rows="4"
          maxlength="100"
          placeholder="请输入验证消息..."
          class="w-full px-4 py-3 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-600 rounded-xl text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-blue-500 dark:focus:ring-blue-400 focus:border-transparent resize-none transition-all disabled:opacity-50 disabled:cursor-not-allowed"
        ></textarea>
        <div class="flex justify-end mt-1">
          <span class="text-xs text-gray-400 dark:text-slate-500">
            {{ message.length }}/100
          </span>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="flex gap-3">
        <button
          @click="handleClose"
          :disabled="isSending"
          class="flex-1 px-4 py-2.5 bg-gray-200 dark:bg-slate-600 hover:bg-gray-300 dark:hover:bg-slate-500 text-gray-700 dark:text-slate-200 rounded-xl font-medium transition-all duration-200 disabled:opacity-50 disabled:cursor-not-allowed"
        >
          取消
        </button>
        <button
          @click="handleSend"
          :disabled="isSending || !message.trim()"
          class="flex-1 px-4 py-2.5 bg-gradient-to-r from-indigo-500 to-purple-500 hover:from-indigo-600 hover:to-purple-600 text-white rounded-xl font-medium transition-all duration-200 flex items-center justify-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed shadow-sm hover:shadow-md"
        >
          <UserPlus v-if="!isSending" class="w-4 h-4" />
          <div v-else class="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin"></div>
          <span>{{ isSending ? '发送中...' : '发送请求' }}</span>
        </button>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
/* 动画 */
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.animate-spin {
  animation: spin 1s linear infinite;
}
</style>
