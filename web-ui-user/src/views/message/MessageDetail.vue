<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessageBox, ElInput } from 'element-plus';
import { ArrowLeft, Edit, Delete } from '@element-plus/icons-vue';
import { Heart, MessageCircle, Send, Reply, X, History } from 'lucide-vue-next';
import { updateMessage } from '@/api/social/message';
import { getMessageById, likeMessage as likeMessageApi, deleteMessage as deleteMessageApi } from '@/api/social/message';
import { createComment } from '@/api/social/comment';
import { sendFriendRequest } from '@/api/social/friend';
import { extractApiData } from '@/utils/api-helper';
import { useUserStore } from '@/stores/user';
import { useAuthOverlayStore } from '@/stores/authOverlay';
import { usePermission } from '@/composables/usePermission';
import { useToast } from '@/composables/useToast';
import type { MessageVO, CommentVO } from '@/types';
import LikeButton from '@/components/common/LikeButton.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const authOverlayStore = useAuthOverlayStore();
const { hasPermission } = usePermission();
const toast = useToast();

const message = ref<MessageVO | null>(null);
const isLoading = ref(true);
const commentContent = ref('');
const isSubmitting = ref(false);
const replyingTo = ref<CommentVO | null>(null);
const showSuccessAnimation = ref(false);

// 确保评论按时间降序排列（最新的在最上面）
const sortedComments = computed(() => {
  if (!message.value?.comments) return [];
  
  return [...message.value.comments].sort((a, b) => {
    // 将时间字符串转换为Date对象进行比较
    // 格式: "yyyy-MM-dd HH:mm:ss"
    const dateA = new Date(a.timestamp.replace(' ', 'T'));
    const dateB = new Date(b.timestamp.replace(' ', 'T'));
    return dateB.getTime() - dateA.getTime(); // 降序：最新的在前面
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

// 开始回复某条评论
const startReply = (comment: CommentVO) => {
  replyingTo.value = comment;
  commentContent.value = `@${comment.author} `;
};

// 取消回复
const cancelReply = () => {
  replyingTo.value = null;
  commentContent.value = '';
};

const loadMessage = async () => {
  isLoading.value = true;
  try {
    const id = Number(route.params.id);
    const response = await getMessageById(id);
    message.value = extractApiData(response);
  } catch (error) {
    toast.error('加载失败');
    router.push('/');
  } finally {
    isLoading.value = false;
  }
};

const handleLike = async () => {
  if (!userStore.isLoggedIn) {
    toast.warning('请先登录');
    authOverlayStore.open();
    return;
  }
  
  if (!message.value) return;
  
  try {
    await likeMessageApi(message.value.id);
    message.value.likedByCurrentUser = !message.value.likedByCurrentUser;
    message.value.likes += message.value.likedByCurrentUser ? 1 : -1;
    toast.success('操作成功');
  } catch (error) {
    toast.error('操作失败');
  }
};

const handleDelete = async () => {
  if (!message.value) return;
  
  try {
    await ElMessageBox.confirm('确定删除这条留言吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    });
    
    await deleteMessageApi(message.value.id);
    toast.success('删除成功');
    router.push('/my-posts');
  } catch (e: unknown) {
    if (e !== 'cancel') {
      toast.error('删除失败');
    }
  }
};

const isMyMessage = computed(() => {
  return message.value?.author === userStore.userInfo?.nickname;
});

// 编辑留言
const handleEdit = async () => {
  if (!message.value) return;
  
  try {
    const result = await ElMessageBox.prompt('编辑留言内容', '编辑留言', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputValue: message.value.content,
      inputPlaceholder: '请输入留言内容',
      inputValidator: (val: string) => {
        if (!val || !val.trim()) return '内容不能为空';
        if (val.length > 1000) return '内容不能超过1000字';
        return true;
      },
    });
    
    const newContent = (result as any).value as string;
    if (newContent && newContent.trim() !== message.value.content) {
      await updateMessage(message.value.id, { content: newContent.trim() });
      toast.success('编辑成功');
      loadMessage();
    }
  } catch (e: unknown) {
    if (e !== 'cancel') {
      toast.error('编辑失败');
    }
  }
};

const handleSubmitComment = async () => {
  if (!userStore.isLoggedIn) {
    toast.warning('请先登录');
    authOverlayStore.open();
    return;
  }
  
  if (!hasPermission('message:comment')) {
    toast.warning('您的角色暂无「评论留言」权限，请联系管理员开通');
    return;
  }
  
  if (!commentContent.value.trim()) {
    toast.warning('请输入评论内容');
    return;
  }
  
  if (commentContent.value.length > 500) {
    toast.warning('评论内容不能超过500字');
    return;
  }
  
  if (!message.value) return;
  
  isSubmitting.value = true;
  try {
    const response = await createComment({
      messageId: message.value.id,
      content: commentContent.value.trim(),
      quoteCommentId: replyingTo.value?.id
    });
    
    // 处理响应数据，获取新创建的评论
    const newComment = extractApiData(response);
    
    // 显示成功动画
    showSuccessAnimation.value = true;
    setTimeout(() => {
      showSuccessAnimation.value = false;
    }, 1000);
    
    toast.success('评论成功');
    
    // 延迟更新，让用户看到提交成功的反馈
    setTimeout(async () => {
      // 只重新获取评论列表，不刷新整个页面
      try {
        const id = Number(route.params.id);
        const response = await getMessageById(id);
        const updatedMessage = extractApiData(response);
        
        // 只更新评论相关的数据
        if (message.value && updatedMessage) {
          message.value.comments = updatedMessage.comments;
        }
      } catch (error) {
        console.error('更新评论列表失败:', error);
      }
      
      // 清空输入框和回复状态
      commentContent.value = '';
      replyingTo.value = null;
    }, 300);
  } catch (e) {
    toast.error('评论失败，请重试');
  } finally {
    isSubmitting.value = false;
  }
};

// 处理点击用户头像/昵称 - 跳转到用户主页
const handleUserClick = (targetUserId: number) => {
  if (targetUserId) {
    router.push(`/user/${targetUserId}`);
  }
};

onMounted(loadMessage);
</script>

<template>
  <div class="min-h-screen animate-fade-in">
    <div class="max-w-4xl mx-auto p-4 md:p-8">
      <!-- 返回按钮 -->
      <el-button 
        :icon="ArrowLeft" 
        @click="router.back()"
        class="mb-6 animate-slide-up"
      >
        返回
      </el-button>

      <!-- 加载状态 -->
      <el-skeleton v-if="isLoading" :rows="10" animated />

      <!-- 留言详情 -->
      <div v-else-if="message" class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-2xl shadow-lg p-8 animate-slide-up" style="animation-delay: 0.1s">
        <div :class="['p-6 rounded-2xl border-2 mb-6', message.color]">
          <div class="flex items-center justify-between mb-4">
            <el-tag size="large">{{ message.category }}</el-tag>
            <div class="flex gap-2">
              <el-button circle @click="router.push(`/version-history/message/${message.id}`)">
                <History class="w-4 h-4" />
              </el-button>
              <template v-if="isMyMessage">
                <el-button :icon="Edit" circle @click="handleEdit" />
                <el-button :icon="Delete" type="danger" circle @click="handleDelete" />
              </template>
            </div>
          </div>
          
          <p class="text-gray-800 dark:text-slate-200 text-xl leading-relaxed mb-6 whitespace-pre-wrap">
            {{ message.content }}
          </p>
          
          <div class="flex items-center justify-between pt-4 border-t border-gray-200">
            <div class="flex items-center gap-3 cursor-pointer group" @click="handleUserClick(message.userId)">
              <div class="transition-transform duration-200 group-hover:scale-110">
                <UserAvatar
                  :user="{
                    avatarUrl: message.authorAvatarUrl,
                    nickname: message.author,
                    color: message.authorColor
                  }"
                  :size="50"
                />
              </div>
              <div>
                <p class="text-base font-bold text-gray-900 theme-brand-text-hover transition-colors duration-200">
                  {{ message.author }}
                </p>
                <p class="text-sm text-gray-500">{{ message.timestamp }}</p>
              </div>
            </div>
            
            <LikeButton
              :is-liked="message.likedByCurrentUser"
              :count="message.likes"
              size="large"
              @click="handleLike"
            />
          </div>
        </div>

        <el-divider />

        <!-- 评论区 -->
        <div class="animate-slide-up" style="animation-delay: 0.2s">
          <h3 class="text-lg font-bold text-gray-700 mb-4 flex items-center gap-2">
            <MessageCircle class="w-5 h-5" />
            评论 ({{ sortedComments.length }})
          </h3>
          
          <!-- 评论输入框 -->
          <div v-if="userStore.isLoggedIn && hasPermission('message:comment')" class="mb-6">
            <!-- 回复状态提示 -->
            <transition name="slide-down" appear>
              <div v-if="replyingTo" class="mb-2 p-2 theme-inline-note rounded-lg flex items-center justify-between">
                <div class="flex items-center gap-2 text-sm theme-inline-note-text">
                  <Reply class="w-4 h-4" />
                  <span>回复 @{{ replyingTo.author }}</span>
                </div>
                <el-button 
                  @click="cancelReply" 
                  :icon="X" 
                  size="small" 
                  text 
                  type="info"
                />
              </div>
            </transition>
            
            <div class="relative">
              <el-input
                v-model="commentContent"
                type="textarea"
                :rows="3"
                :placeholder="replyingTo ? `回复 @${replyingTo.author}...` : '写下你的评论...'"
                maxlength="500"
                show-word-limit
                :disabled="isSubmitting"
                :class="{ 'submitting-glow': isSubmitting }"
              />
              
              <!-- 成功动画覆盖层 -->
              <transition name="success-flash">
                <div v-if="showSuccessAnimation" class="absolute inset-0 bg-green-100 border-2 border-green-300 rounded-lg flex items-center justify-center">
                  <div class="flex items-center gap-2 text-green-700 font-medium">
                    <div class="w-5 h-5 border-2 border-green-600 border-t-transparent rounded-full animate-spin"></div>
                    <span>评论发布成功！</span>
                  </div>
                </div>
              </transition>
            </div>
            
            <div class="flex justify-end mt-2">
              <el-button 
                type="primary" 
                :icon="Send"
                :loading="isSubmitting"
                @click="handleSubmitComment"
                :class="{ 'pulse-button': isSubmitting }"
              >
                {{ replyingTo ? '回复' : '发表评论' }}
              </el-button>
            </div>
          </div>
          
          <div v-else-if="userStore.isLoggedIn && !hasPermission('message:comment')" class="mb-6 p-4 bg-amber-50 dark:bg-amber-900/20 rounded-xl text-center border border-amber-200 dark:border-amber-800/40">
            <p class="text-sm text-amber-600 dark:text-amber-400">您的角色暂无评论留言权限</p>
          </div>
          
          <div v-else class="mb-6 p-4 bg-gray-50 dark:bg-slate-700/60 dark:backdrop-blur-sm rounded-xl text-center">
            <p class="text-sm text-gray-500 dark:text-slate-400">登录后即可发表评论</p>
            <el-button type="primary" @click="authOverlayStore.open()" class="mt-2">
              立即登录
            </el-button>
          </div>
          
          <div v-if="sortedComments.length" class="space-y-4">
            <transition-group name="comment-list" appear>
              <div 
                v-for="(comment, index) in sortedComments" 
                :key="comment.id" 
                class="bg-gray-50 dark:bg-slate-700/60 dark:backdrop-blur-sm p-4 rounded-xl hover:bg-gray-100 dark:hover:bg-slate-700/80 transition-all duration-300 comment-item"
                :style="{ transitionDelay: `${index * 50}ms` }"
              >
              <div class="flex items-start gap-3">
                <div class="cursor-pointer group transition-transform duration-200 hover:scale-110" @click="handleUserClick(comment.userId)">
                  <UserAvatar
                    :user="{
                      avatarUrl: comment.authorAvatarUrl,
                      nickname: comment.author,
                      color: comment.authorColor
                    }"
                    :size="40"
                  />
                </div>
                <div class="flex-1 min-w-0">
                  <div class="flex items-center gap-2 mb-2">
                    <span 
                      class="text-sm font-bold text-gray-900 dark:text-white cursor-pointer theme-brand-text-hover transition-colors duration-200"
                      @click="handleUserClick(comment.userId)"
                    >
                      {{ comment.author }}
                    </span>
                    <span class="text-xs text-gray-400">{{ formatDisplayTime(comment.timestamp) }}</span>
                  </div>
                  
                  <!-- 引用回复显示 -->
                  <div v-if="comment.quote" class="mb-2 p-2 bg-gray-100 border-l-4 rounded" :style="{ borderColor: 'var(--theme-color)' }">
                    <div class="text-xs text-gray-500 mb-1">回复 @{{ comment.quote.author }}:</div>
                    <div class="text-xs text-gray-600 line-clamp-2">{{ comment.quote.content }}</div>
                  </div>
                  
                  <p class="text-sm text-gray-700">{{ comment.content }}</p>
                </div>
                
                <!-- 回复按钮 - 放在最右侧 -->
                <div class="flex-shrink-0">
                  <el-button 
                    @click="startReply(comment)"
                    :icon="Reply"
                    size="small"
                    text
                    type="primary"
                    v-if="userStore.isLoggedIn"
                  >
                    回复
                  </el-button>
                </div>
              </div>
              </div>
            </transition-group>
          </div>
          
          <el-empty 
            v-else 
            description="还没有评论，来抢沙发吧~"
            :image-size="120"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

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

/* 成功闪烁动画 */
.success-flash-enter-active {
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.success-flash-leave-active {
  transition: all 0.6s cubic-bezier(0.4, 0, 0.2, 1);
}

.success-flash-enter-from {
  opacity: 0;
  transform: scale(0.95);
}

.success-flash-leave-to {
  opacity: 0;
  transform: scale(1.05);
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

/* 评论列表动画 */
.comment-list-enter-active {
  transition: all 0.5s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.comment-list-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: absolute;
  width: 100%;
}

.comment-list-enter-from {
  opacity: 0;
  transform: translateY(20px) scale(0.95);
}

.comment-list-leave-to {
  opacity: 0;
  transform: translateX(-20px) scale(0.95);
}

.comment-list-move {
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

/* 评论项悬停效果 */
.comment-item {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.comment-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

@keyframes fade-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes slide-up {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-in {
  animation: fade-in 0.3s ease-out;
}

.animate-slide-up {
  opacity: 0;
  animation: slide-up 0.4s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}

/* 暗色模式下的留言内容卡片颜色覆盖 */
.dark .bg-yellow-100 {
  background-color: rgba(251, 191, 36, 0.15) !important;
  border-color: rgba(251, 191, 36, 0.3) !important;
}

.dark .bg-blue-100 {
  background-color: rgba(59, 130, 246, 0.15) !important;
  border-color: rgba(59, 130, 246, 0.3) !important;
}

.dark .bg-green-100 {
  background-color: rgba(34, 197, 94, 0.15) !important;
  border-color: rgba(34, 197, 94, 0.3) !important;
}

.dark .bg-purple-100 {
  background-color: rgba(168, 85, 247, 0.15) !important;
  border-color: rgba(168, 85, 247, 0.3) !important;
}

.dark .bg-pink-100 {
  background-color: rgba(236, 72, 153, 0.15) !important;
  border-color: rgba(236, 72, 153, 0.3) !important;
}

.dark .bg-indigo-100 {
  background-color: rgba(99, 102, 241, 0.15) !important;
  border-color: rgba(99, 102, 241, 0.3) !important;
}

.dark .bg-red-100 {
  background-color: rgba(239, 68, 68, 0.15) !important;
  border-color: rgba(239, 68, 68, 0.3) !important;
}

.dark .bg-orange-100 {
  background-color: rgba(249, 115, 22, 0.15) !important;
  border-color: rgba(249, 115, 22, 0.3) !important;
}

.dark .bg-teal-100 {
  background-color: rgba(20, 184, 166, 0.15) !important;
  border-color: rgba(20, 184, 166, 0.3) !important;
}

.dark .bg-cyan-100 {
  background-color: rgba(6, 182, 212, 0.15) !important;
  border-color: rgba(6, 182, 212, 0.3) !important;
}
</style>
