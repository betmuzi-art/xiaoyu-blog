<script setup lang="ts">
import { ref, computed } from 'vue';
import { useRouter } from 'vue-router';
import { MessageCircle } from 'lucide-vue-next';
import { createComment } from '@/api/social/comment';
import { extractApiData } from '@/utils/api-helper';
import { useUserStore } from '@/stores/user';
import { usePermission } from '@/composables/usePermission';
import { useToast } from '@/composables/useToast';
import { useSiteConfigStore } from '@/stores/siteConfig';
import type { MessageVO, CommentVO } from '@/types';
import LikeButton from '@/components/common/LikeButton.vue';
import CommentInput from '@/components/business/CommentInput.vue';
import CommentList from '@/components/business/CommentList.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import SvgIcon from '@/components/common/SvgIcon.vue';
import { getAvatarUrl } from '@/utils/file-helper';
import { getRecommendedIcon } from '@/utils/category-icons';

const props = defineProps<{
  message: MessageVO;
}>();

const emit = defineEmits(['close', 'like', 'refresh', 'commentAdded']);

const router = useRouter();
const userStore = useUserStore();
const siteConfigStore = useSiteConfigStore();
const { hasPermission } = usePermission();
const toast = useToast();
const isSubmitting = ref(false);
const replyingTo = ref<CommentVO | null>(null);
const showSuccessAnimation = ref(false);
const commentInputRef = ref<InstanceType<typeof CommentInput>>();

// 跳转到用户主页
const goToUserProfile = (userId: number) => {
  if (userId) {
    emit('close'); // 关闭弹窗
    router.push(`/user/${userId}`);
  }
};

// 检测是否正在加载详情
const isLoadingDetails = computed(() => {
  return !props.message.comments;
});

// 获取评论列表
const comments = computed(() => {
  return props.message.comments || [];
});

// 构建留言作者的 user 对象
const messageAuthor = computed(() => ({
  avatarUrl: props.message.authorAvatarUrl,
  nickname: props.message.author,
  color: props.message.authorColor
}));

// 获取分类图标名称
const categoryIconName = computed(() => {
  if (props.message.categoryIcon) {
    return props.message.categoryIcon;
  }
  return getRecommendedIcon(props.message.category);
});

// 开始回复某条评论
const handleReply = (comment: CommentVO) => {
  replyingTo.value = comment;
};

// 取消回复
const handleCancelReply = () => {
  replyingTo.value = null;
};

// 提交评论
const handleSubmitComment = async (content: string) => {
  if (!userStore.isLoggedIn) {
    toast.warning('请先登录');
    return;
  }

  if (!siteConfigStore.messageEnabled) {
    toast.warning('留言功能当前已关闭');
    return;
  }
  
  if (!hasPermission('message:comment')) {
    toast.warning('您的角色暂无「评论留言」权限，请联系管理员开通');
    return;
  }
  
  if (content.length > siteConfigStore.maxCommentLength) {
    toast.warning(`评论内容不能超过${siteConfigStore.maxCommentLength}字`);
    return;
  }
  
  isSubmitting.value = true;
  try {
    const response = await createComment({
      messageId: props.message.id,
      content: content,
      quoteCommentId: replyingTo.value?.id
    });
    
    extractApiData(response);
    
    // 显示成功动画
    showSuccessAnimation.value = true;
    setTimeout(() => {
      showSuccessAnimation.value = false;
    }, 1000);
    
    toast.success(siteConfigStore.commentAudit ? '评论已提交，等待审核' : '评论成功');
    
    // 清空输入框和回复状态
    commentInputRef.value?.clear();
    replyingTo.value = null;
    
    // 延迟刷新
    setTimeout(() => {
      emit('refresh', props.message.id);
      emit('commentAdded', props.message.id);
    }, 300);
  } catch (e) {
    toast.error('评论失败，请重试');
  } finally {
    isSubmitting.value = false;
  }
};
</script>

<template>
  <el-dialog 
    :model-value="true"
    @close="$emit('close')"
    title="留言详情"
    width="700px"
    :append-to-body="true"
    :destroy-on-close="false"
    :close-on-click-modal="true"
    :close-on-press-escape="true"
  >
    <div :class="['p-6 rounded-2xl border-2', message.color]">
      <div class="flex items-center gap-2 mb-4">
        <el-tag :type="message.category === '工作' ? 'danger' : message.category === '公告' ? 'warning' : 'primary'">
          <SvgIcon 
            :icon-name="categoryIconName" 
            :size="14" 
            style="vertical-align: middle; margin-right: 4px;"
          />
          {{ message.category }}
        </el-tag>
      </div>
      
      <p class="text-gray-800 dark:text-slate-200 text-lg leading-relaxed mb-4 whitespace-pre-wrap">
        {{ message.content }}
      </p>
      
      <div class="flex items-center justify-between pt-4 border-t border-gray-200 dark:border-slate-700/50">
        <div 
          @click="goToUserProfile(message.userId)"
          class="flex items-center gap-3 cursor-pointer hover:opacity-80 transition-opacity"
        >
          <UserAvatar :user="messageAuthor" :size="40" />
          <div>
            <p class="text-sm font-bold text-gray-900 dark:text-white hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
              {{ message.author }}
            </p>
            <p class="text-xs text-gray-500 dark:text-slate-400">{{ message.timestamp }}</p>
          </div>
        </div>
        
        <LikeButton
          :is-liked="message.likedByCurrentUser"
          :count="message.likes"
          size="large"
          @click="$emit('like')"
        />
      </div>
    </div>

    <el-divider />

    <div>
      <h4 class="text-sm font-bold text-gray-700 dark:text-slate-300 mb-4 flex items-center gap-2">
        <MessageCircle class="w-4 h-4" />
        评论 ({{ isLoadingDetails ? '...' : comments.length }})
      </h4>
      
      <!-- 评论加载状态 -->
      <div v-if="isLoadingDetails" class="flex items-center justify-center py-8">
        <div class="flex flex-col items-center gap-3">
          <div class="w-8 h-8 border-3 border-blue-500 border-t-transparent rounded-full animate-spin"></div>
          <span class="text-sm text-gray-500 dark:text-slate-400">加载评论中...</span>
        </div>
      </div>
      
      <!-- 评论输入框 -->
      <div v-else-if="!siteConfigStore.messageEnabled" class="mb-4 p-4 bg-gray-50 dark:bg-slate-700/60 dark:backdrop-blur-sm rounded-xl text-center">
        <p class="text-sm text-gray-500 dark:text-slate-400">留言功能暂未开放，暂时无法评论</p>
      </div>

      <div v-else-if="userStore.isLoggedIn && hasPermission('message:comment')" class="mb-4">
        <div class="relative">
          <CommentInput
            ref="commentInputRef"
            :loading="isSubmitting"
            :replying-to="replyingTo"
            @submit="handleSubmitComment"
            @cancel-reply="handleCancelReply"
          />
          
          <!-- 成功动画覆盖层 -->
          <transition name="success-flash">
            <div v-if="showSuccessAnimation" class="absolute inset-0 bg-green-100 dark:bg-green-900/30 border-2 border-green-300 dark:border-green-700 rounded-lg flex items-center justify-center pointer-events-none">
              <div class="flex items-center gap-2 text-green-700 dark:text-green-300 font-medium">
                <div class="w-5 h-5 border-2 border-green-600 border-t-transparent rounded-full animate-spin"></div>
                <span>{{ siteConfigStore.commentAudit ? '评论已提交，等待审核' : '评论发布成功！' }}</span>
              </div>
            </div>
          </transition>
        </div>
      </div>
      
      <div v-else-if="userStore.isLoggedIn && !hasPermission('message:comment')" class="mb-4 p-4 bg-amber-50 dark:bg-amber-900/20 rounded-xl text-center border border-amber-200 dark:border-amber-800/40">
        <p class="text-sm text-amber-600 dark:text-amber-400">您的角色暂无评论留言权限</p>
      </div>
      
      <div v-else-if="!isLoadingDetails" class="mb-4 p-4 bg-gray-50 dark:bg-slate-700/60 dark:backdrop-blur-sm rounded-xl text-center">
        <p class="text-sm text-gray-500 dark:text-slate-400">登录后即可发表评论</p>
      </div>
      
      <!-- 评论列表 -->
      <CommentList
        v-if="!isLoadingDetails && comments.length"
        :comments="comments"
        :show-reply-button="userStore.isLoggedIn"
        @reply="handleReply"
      />
      
      <el-empty 
        v-else-if="!isLoadingDetails"
        description="还没有评论，来抢沙发吧~"
        :image-size="100"
      />
    </div>
  </el-dialog>
</template>

<style scoped>
/* 暗色模式下的留言卡片颜色覆盖 */
.dark .bg-yellow-100 {
  background-color: rgba(254, 243, 199, 0.15) !important;
  border-color: rgba(251, 191, 36, 0.3) !important;
}

.dark .bg-blue-100 {
  background-color: rgba(219, 234, 254, 0.15) !important;
  border-color: rgba(96, 165, 250, 0.3) !important;
}

.dark .bg-green-100 {
  background-color: rgba(220, 252, 231, 0.15) !important;
  border-color: rgba(74, 222, 128, 0.3) !important;
}

.dark .bg-purple-100 {
  background-color: rgba(243, 232, 255, 0.15) !important;
  border-color: rgba(192, 132, 252, 0.3) !important;
}

.dark .bg-red-100 {
  background-color: rgba(254, 226, 226, 0.15) !important;
  border-color: rgba(248, 113, 113, 0.3) !important;
}

.dark .bg-pink-100 {
  background-color: rgba(252, 231, 243, 0.15) !important;
  border-color: rgba(244, 114, 182, 0.3) !important;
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
</style>
