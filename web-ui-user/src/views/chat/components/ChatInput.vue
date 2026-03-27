<script setup lang="ts">
import { ref } from 'vue';
import { Send } from 'lucide-vue-next';
import { usePermission } from '@/composables/usePermission';

interface Emits {
  (e: 'send', content: string): void;
}

const emit = defineEmits<Emits>();
const { hasPermission } = usePermission();

const messageInput = ref('');
const canSend = () => hasPermission('chat:send');

const handleSend = () => {
  if (!canSend()) return;
  const content = messageInput.value.trim();
  if (!content) return;
  
  emit('send', content);
  messageInput.value = '';
};

const handleKeyPress = (event: KeyboardEvent) => {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault();
    handleSend();
  }
};
</script>

<template>
  <div class="p-3 md:p-4 border-t border-gray-200 dark:border-slate-700/50 bg-white/50 dark:bg-slate-800/30 backdrop-blur-sm safe-area-bottom">
    <!-- 无权限提示 -->
    <div v-if="!canSend()" class="px-4 py-3 bg-amber-50 dark:bg-amber-900/20 border border-amber-200 dark:border-amber-800/40 rounded-xl text-center">
      <p class="text-sm text-amber-600 dark:text-amber-400">您的角色暂无发送消息权限</p>
    </div>
    <div v-else class="flex gap-2 md:gap-3 items-end">
      <textarea
        v-model="messageInput"
        @keypress="handleKeyPress"
        placeholder="输入消息..."
        rows="1"
        class="flex-1 px-3 md:px-4 py-2.5 md:py-3 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl text-sm text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 dark:focus:ring-indigo-400 focus:border-transparent resize-none transition-all"
        style="max-height: 120px; min-height: 44px;"
      ></textarea>
      
      <button
        @click="handleSend"
        :disabled="!messageInput.trim()"
        :class="[
          'px-4 md:px-6 py-2.5 md:py-3 rounded-xl font-medium text-sm transition-all flex items-center gap-1.5 md:gap-2 flex-shrink-0',
          messageInput.trim()
            ? 'bg-gradient-to-r from-indigo-500 to-purple-500 text-white hover:shadow-lg hover:scale-105 active:scale-95'
            : 'bg-gray-200 dark:bg-slate-700 text-gray-400 dark:text-slate-500 cursor-not-allowed'
        ]"
      >
        <Send class="w-4 h-4" />
        <span class="hidden sm:inline">发送</span>
      </button>
    </div>
  </div>
</template>

<style scoped>
.safe-area-bottom {
  padding-bottom: max(0.75rem, env(safe-area-inset-bottom));
}
</style>
