<script setup lang="ts">
import { ref, computed } from 'vue';
import { Send, Reply, X } from 'lucide-vue-next';
import { useSiteConfigStore } from '@/stores/siteConfig';
import type { CommentVO } from '@/types';

// Props 定义
interface Props {
  loading?: boolean;
  replyingTo?: CommentVO | null;
  maxLength?: number;
}

const props = withDefaults(defineProps<Props>(), {
  loading: false,
  replyingTo: null,
  maxLength: 0 // 0 表示使用系统配置
});

const siteConfigStore = useSiteConfigStore();

// 实际使用的最大字数：优先使用 props 传入值，否则使用系统配置
const actualMaxLength = computed(() => props.maxLength > 0 ? props.maxLength : siteConfigStore.maxCommentLength);

// Emits 定义
const emit = defineEmits<{
  submit: [content: string];
  cancelReply: [];
}>();

// 评论内容
const commentContent = ref('');

// 计算占位符文本
const placeholder = computed(() => {
  return props.replyingTo 
    ? `回复 @${props.replyingTo.author}...` 
    : '写下你的评论...';
});

// 提交评论
const handleSubmit = () => {
  const content = commentContent.value.trim();
  if (content) {
    emit('submit', content);
    commentContent.value = '';
  }
};

// 取消回复
const handleCancelReply = () => {
  emit('cancelReply');
  commentContent.value = '';
};

// 暴露清空方法供父组件调用
defineExpose({
  clear: () => {
    commentContent.value = '';
  }
});
</script>

<template>
  <div>
    <!-- 回复状态提示 -->
    <transition name="slide-down" appear>
      <div v-if="replyingTo" class="mb-2 p-2 bg-blue-50 dark:bg-blue-900/30 border border-blue-200 dark:border-blue-800 rounded-lg flex items-center justify-between">
        <div class="flex items-center gap-2 text-sm text-blue-700 dark:text-blue-300">
          <Reply class="w-4 h-4" />
          <span>回复 @{{ replyingTo.author }}</span>
        </div>
        <el-button 
          @click="handleCancelReply" 
          :icon="X" 
          size="small" 
          text 
          type="info"
        />
      </div>
    </transition>
    
    <!-- 输入框 -->
    <div class="relative">
      <el-input
        v-model="commentContent"
        type="textarea"
        :rows="3"
        :placeholder="placeholder"
        :maxlength="actualMaxLength"
        show-word-limit
        :disabled="loading"
        :class="{ 'submitting-glow': loading }"
        @keydown.ctrl.enter="handleSubmit"
        @keydown.meta.enter="handleSubmit"
      />
    </div>
    
    <!-- 提交按钮 -->
    <div class="flex justify-end mt-2">
      <el-button 
        type="primary" 
        :icon="Send"
        :loading="loading"
        @click="handleSubmit"
        :disabled="!commentContent.trim()"
        :class="{ 'pulse-button': loading }"
      >
        {{ replyingTo ? '回复' : '发表评论' }}
      </el-button>
    </div>
  </div>
</template>

<style scoped>
/* 回复状态滑入动画 */
.slide-down-enter-active,
.slide-down-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.slide-down-enter-from {
  opacity: 0;
  transform: translateY(-10px);
}

.slide-down-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

/* 提交时的发光效果 */
.submitting-glow {
  animation: glow-pulse 2s ease-in-out infinite;
}

@keyframes glow-pulse {
  0%, 100% {
    box-shadow: 0 0 5px rgba(59, 130, 246, 0.3);
  }
  50% {
    box-shadow: 0 0 20px rgba(59, 130, 246, 0.6), 0 0 30px rgba(59, 130, 246, 0.4);
  }
}

/* 按钮脉冲效果 */
.pulse-button {
  animation: button-pulse 1.5s ease-in-out infinite;
}

@keyframes button-pulse {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.02);
  }
}
</style>
