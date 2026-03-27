<script setup lang="ts">
import { ref, computed } from 'vue';
import { useRouter } from 'vue-router';
import { Reply } from 'lucide-vue-next';
import type { CommentVO } from '@/types';
import UserAvatar from '@/components/common/UserAvatar.vue';

// Props 定义
interface Props {
  comments: CommentVO[];
  showReplyButton?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  showReplyButton: true
});

// Emits 定义
const emit = defineEmits<{
  reply: [comment: CommentVO];
}>();

const router = useRouter();

// 跳转到用户主页
const goToUserProfile = (userId: number) => {
  if (userId) {
    router.push(`/user/${userId}`);
  }
};

// 确保评论按时间降序排列（最新的在最上面）
const sortedComments = computed(() => {
  return [...props.comments].sort((a, b) => {
    const dateA = new Date(a.timestamp.replace(' ', 'T'));
    const dateB = new Date(b.timestamp.replace(' ', 'T'));
    return dateB.getTime() - dateA.getTime();
  });
});

// 格式化时间为相对时间
const formatDisplayTime = (timestamp: string) => {
  if (!timestamp) return '';
  
  const date = new Date(timestamp.replace(' ', 'T'));
  const now = new Date();
  const diff = now.getTime() - date.getTime();
  
  const minutes = Math.floor(diff / 60000);
  const hours = Math.floor(diff / 3600000);
  const days = Math.floor(diff / 86400000);
  
  if (minutes < 1) return '刚刚';
  if (minutes < 60) return `${minutes}分钟前`;
  if (hours < 24) return `${hours}小时前`;
  if (days < 7) return `${days}天前`;
  
  return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' });
};

// 处理回复点击
const handleReply = (comment: CommentVO) => {
  emit('reply', comment);
};
</script>

<template>
  <div class="space-y-3 max-h-96 overflow-y-auto">
    <transition-group name="comment-list">
      <div 
        v-for="comment in sortedComments" 
        :key="comment.id" 
        class="bg-gray-50 dark:bg-slate-700/60 dark:backdrop-blur-sm p-4 rounded-xl hover:bg-gray-100 dark:hover:bg-slate-700/80 transition-all duration-200 comment-item"
      >
        <div class="flex items-start gap-3">
          <!-- 头像 - 可点击跳转 -->
          <div 
            @click="goToUserProfile(comment.userId)"
            class="cursor-pointer hover:opacity-80 transition-opacity"
          >
            <UserAvatar
              :user="{
                avatarUrl: comment.authorAvatarUrl,
                nickname: comment.author,
                color: comment.authorColor
              }"
              :size="32"
            />
          </div>
          
          <!-- 评论内容 -->
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2 mb-1">
              <span 
                @click="goToUserProfile(comment.userId)"
                class="text-sm font-bold text-gray-900 dark:text-white cursor-pointer hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors"
              >
                {{ comment.author }}
              </span>
              <span v-if="comment.status === 0" class="px-1.5 py-0.5 bg-yellow-100 dark:bg-yellow-900/30 text-yellow-600 dark:text-yellow-400 text-xs font-semibold rounded-full">
                待审核
              </span>
              <span class="text-xs text-gray-400 dark:text-slate-500">{{ formatDisplayTime(comment.timestamp) }}</span>
            </div>
            
            <!-- 引用回复显示 -->
            <div v-if="comment.quote" class="mb-2 p-2 bg-gray-100 dark:bg-slate-800/60 border-l-4 border-blue-400 dark:border-blue-500 rounded">
              <div class="text-xs text-gray-500 dark:text-slate-400 mb-1">回复 @{{ comment.quote.author }}:</div>
              <div class="text-xs text-gray-600 dark:text-slate-300 line-clamp-2">{{ comment.quote.content }}</div>
            </div>
            
            <p class="text-sm text-gray-700 dark:text-slate-300">{{ comment.content }}</p>
          </div>
          
          <!-- 回复按钮 -->
          <div v-if="showReplyButton" class="flex-shrink-0">
            <el-button 
              @click="handleReply(comment)"
              :icon="Reply"
              size="small"
              text
              type="primary"
            >
              回复
            </el-button>
          </div>
        </div>
      </div>
    </transition-group>
  </div>
</template>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 评论列表动画 */
.comment-list-enter-active {
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.comment-list-leave-active {
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  position: absolute;
  width: 100%;
}

.comment-list-enter-from {
  opacity: 0;
  transform: translateY(10px) scale(0.98);
}

.comment-list-leave-to {
  opacity: 0;
  transform: translateX(-10px) scale(0.98);
}

.comment-list-move {
  transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

/* 评论项悬停效果 */
.comment-item {
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  will-change: transform;
}

.comment-item:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.dark .comment-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}
</style>
