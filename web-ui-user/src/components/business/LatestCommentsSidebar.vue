<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { MessageSquare, Clock } from 'lucide-vue-next';
import { getMessages } from '@/api/social/message';
import { extractApiData } from '@/utils/api-helper';
import UserAvatar from '@/components/common/UserAvatar.vue';

interface LatestComment {
  id: number;
  messageId: number;
  content: string;
  author: string;
  userId: number;
  authorColor: string;
  authorAvatarUrl?: string;
  time: string;
  createdAt: string;
  messageTitle: string;
}

const router = useRouter();
const latestComments = ref<LatestComment[]>([]);
const isLoading = ref(true);

const emit = defineEmits<{
  (e: 'messageClick', id: number): void;
}>();

const goToUserProfile = (userId: number, event: Event) => {
  event.stopPropagation();
  if (userId) {
    router.push(`/user/${userId}`);
  }
};

const formatTime = (dateString: string) => {
  const date = new Date(dateString);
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

const loadLatestComments = async () => {
  try {
    isLoading.value = true;
    const response = await getMessages({ view: 'home', pageSize: 100 });
    const data = extractApiData(response);

    let messagesArray: any[] = [];
    if (data && typeof data === 'object' && 'records' in data) {
      messagesArray = data.records || [];
    } else if (Array.isArray(data)) {
      messagesArray = data;
    }

    const allComments: LatestComment[] = [];
    messagesArray.forEach((msg: any) => {
      if (Array.isArray(msg.comments) && msg.comments.length > 0) {
        msg.comments.forEach((comment: any) => {
          allComments.push({
            id: comment.id,
            messageId: msg.id,
            content: comment.content,
            author: comment.author,
            userId: comment.userId,
            authorColor: comment.authorColor || '#4f46e5',
            authorAvatarUrl: comment.authorAvatarUrl,
            time: formatTime(comment.timestamp),
            createdAt: comment.timestamp,
            messageTitle: `${msg.content.substring(0, 22)}...`,
          });
        });
      }
    });

    latestComments.value = allComments
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
      .slice(0, 5);
  } catch (error) {
    console.error('加载最新评论失败:', error);
  } finally {
    isLoading.value = false;
  }
};

const handleCommentClick = (messageId: number) => {
  emit('messageClick', messageId);
};

const truncateText = (text: string, maxLength: number = 42) => {
  if (text.length <= maxLength) return text;
  return `${text.substring(0, maxLength)}...`;
};

onMounted(() => {
  loadLatestComments();
});
</script>

<template>
  <div class="latest-comments-sidebar">
    <div class="sidebar-header">
      <div class="header-main">
        <MessageSquare :size="20" class="header-icon" />
        <h3 class="sidebar-title">最新动态</h3>
      </div>
      <span class="pulse-dot"></span>
    </div>

    <div v-if="isLoading" class="loading-state">
      <div v-for="i in 4" :key="i" class="skeleton-item">
        <div class="skeleton-avatar"></div>
        <div class="skeleton-content">
          <div class="skeleton-text"></div>
          <div class="skeleton-meta"></div>
        </div>
      </div>
    </div>

    <div v-else-if="latestComments.length === 0" class="empty-state">
      <MessageSquare :size="42" class="empty-icon" />
      <p class="empty-text">还没有动态</p>
      <p class="empty-hint">快去留下第一条评论吧。</p>
    </div>

    <div v-else class="comments-list">
      <div
        v-for="comment in latestComments"
        :key="comment.id"
        class="comment-item"
        @click="handleCommentClick(comment.messageId)"
      >
        <div class="comment-avatar-wrap" @click="goToUserProfile(comment.userId, $event)">
          <UserAvatar
            :user="{
              avatarUrl: comment.authorAvatarUrl,
              nickname: comment.author,
              color: comment.authorColor,
            }"
            :size="36"
          />
        </div>

        <div class="comment-content">
          <div class="comment-header">
            <span class="comment-author" @click="goToUserProfile(comment.userId, $event)">
              {{ comment.author }}
            </span>
            <span class="comment-time">
              <Clock :size="12" />
              {{ comment.time }}
            </span>
          </div>

          <div class="comment-bubble">
            {{ truncateText(comment.content) }}
          </div>

          <div class="comment-footer">
            <span class="comment-target">评论了：{{ comment.messageTitle }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.latest-comments-sidebar {
  border-radius: 28px;
  border: 1px solid rgba(226, 232, 240, 0.88);
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 20px 45px rgba(148, 163, 184, 0.14);
  padding: 24px;
}

.dark .latest-comments-sidebar {
  border-color: rgba(71, 85, 105, 0.72);
  background: rgba(15, 23, 42, 0.88);
  box-shadow: 0 20px 45px rgba(2, 6, 23, 0.35);
}

.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 22px;
}

.header-main {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.header-icon {
  color: #4f46e5;
}

.sidebar-title {
  margin: 0;
  color: #1e293b;
  font-size: 18px;
  font-weight: 800;
}

.dark .sidebar-title {
  color: #f8fafc;
}

.pulse-dot {
  width: 9px;
  height: 9px;
  border-radius: 999px;
  background: #22c55e;
  box-shadow: 0 0 0 6px rgba(34, 197, 94, 0.12);
}

.loading-state {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.skeleton-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.skeleton-avatar,
.skeleton-text,
.skeleton-meta {
  background: linear-gradient(90deg, #e2e8f0 25%, #f8fafc 50%, #e2e8f0 75%);
  background-size: 200% 100%;
  animation: skeleton-loading 1.4s ease-in-out infinite;
}

.dark .skeleton-avatar,
.dark .skeleton-text,
.dark .skeleton-meta {
  background: linear-gradient(90deg, #334155 25%, #475569 50%, #334155 75%);
  background-size: 200% 100%;
}

.skeleton-avatar {
  width: 36px;
  height: 36px;
  border-radius: 999px;
  flex-shrink: 0;
}

.skeleton-content {
  flex: 1;
}

.skeleton-text {
  height: 15px;
  border-radius: 999px;
  margin-bottom: 10px;
}

.skeleton-meta {
  width: 58%;
  height: 11px;
  border-radius: 999px;
}

@keyframes skeleton-loading {
  0% {
    background-position: 200% 0;
  }

  100% {
    background-position: -200% 0;
  }
}

.empty-state {
  text-align: center;
  padding: 18px 0 8px;
}

.empty-icon {
  color: #cbd5e1;
  margin-bottom: 12px;
}

.empty-text {
  margin: 0 0 6px;
  color: #64748b;
  font-size: 15px;
  font-weight: 700;
}

.empty-hint {
  margin: 0;
  color: #94a3b8;
  font-size: 13px;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.comment-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  cursor: pointer;
}

.comment-avatar-wrap {
  flex-shrink: 0;
}

.comment-content {
  min-width: 0;
  flex: 1;
}

.comment-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.comment-author {
  color: #0f172a;
  font-size: 14px;
  font-weight: 800;
  transition: color 0.2s ease;
}

.comment-author:hover {
  color: #4f46e5;
}

.dark .comment-author {
  color: #f8fafc;
}

.comment-time {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  color: #94a3b8;
  font-size: 12px;
}

.comment-bubble {
  padding: 12px 14px;
  border-radius: 16px 16px 16px 6px;
  background: #f8fafc;
  border: 1px solid rgba(241, 245, 249, 0.95);
  color: #475569;
  font-size: 13px;
  line-height: 1.7;
}

.dark .comment-bubble {
  background: rgba(30, 41, 59, 0.82);
  border-color: rgba(51, 65, 85, 0.9);
  color: #cbd5e1;
}

.comment-footer {
  margin-top: 8px;
}

.comment-target {
  color: #94a3b8;
  font-size: 12px;
}
</style>
