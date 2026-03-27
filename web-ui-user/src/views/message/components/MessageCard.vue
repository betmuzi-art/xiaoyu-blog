<script setup lang="ts">
import { computed, type CSSProperties } from 'vue';
import { useRouter } from 'vue-router';
import { Heart, MessageSquare, Clock, Trash2 } from 'lucide-vue-next';
import { useUserStore } from '@/stores/user';
import { getRecommendedIcon } from '@/utils/category-icons';
import UserAvatar from '@/components/common/UserAvatar.vue';
import SvgIcon from '@/components/common/SvgIcon.vue';

const props = defineProps<{
  msg: any
}>();

defineEmits(['click', 'like', 'delete']);

const userStore = useUserStore();
const router = useRouter();

const goToUserProfile = (event: Event) => {
  event.stopPropagation();
  if (props.msg.userId) {
    router.push(`/user/${props.msg.userId}`);
  }
};

const isMe = computed(() => userStore.userInfo?.nickname === props.msg.author);
const isAdmin = computed(() => userStore.userInfo?.username === 'admin');
const isLiked = computed(() => props.msg.likedByCurrentUser);

const cardToneStyle = computed<CSSProperties>(() => {
  const toneMap = {
    default: {
      accent: '#818cf8',
      glowStrong: 'rgba(99, 102, 241, 0.24)',
      glowSoft: 'rgba(129, 140, 248, 0.12)',
    },
    'bg-yellow-100': {
      accent: '#facc15',
      glowStrong: 'rgba(250, 204, 21, 0.28)',
      glowSoft: 'rgba(253, 224, 71, 0.14)',
    },
    'bg-blue-100': {
      accent: '#60a5fa',
      glowStrong: 'rgba(96, 165, 250, 0.28)',
      glowSoft: 'rgba(147, 197, 253, 0.14)',
    },
    'bg-green-100': {
      accent: '#4ade80',
      glowStrong: 'rgba(74, 222, 128, 0.26)',
      glowSoft: 'rgba(134, 239, 172, 0.14)',
    },
    'bg-purple-100': {
      accent: '#c084fc',
      glowStrong: 'rgba(192, 132, 252, 0.28)',
      glowSoft: 'rgba(216, 180, 254, 0.14)',
    },
    'bg-red-100': {
      accent: '#f87171',
      glowStrong: 'rgba(248, 113, 113, 0.28)',
      glowSoft: 'rgba(252, 165, 165, 0.14)',
    },
  } as const;

  const tone = toneMap[props.msg.color as keyof typeof toneMap] ?? toneMap.default;

  return {
    '--card-accent': tone.accent,
    '--card-glow-strong': tone.glowStrong,
    '--card-glow-soft': tone.glowSoft,
  } as CSSProperties;
});

const commentCount = computed(() => {
  if (Array.isArray(props.msg.comments)) {
    return props.msg.comments.length;
  }
  return Number(props.msg.comments || 0) || 0;
});

const categoryIconName = computed(() => {
  if (props.msg.categoryIcon) {
    return props.msg.categoryIcon;
  }
  return getRecommendedIcon(props.msg.category);
});

const categoryBadgeClass = computed(() => {
  const category = String(props.msg.category || '');

  if (category.includes('工作')) {
    return 'work';
  }
  if (category.includes('公告') || category.includes('通知')) {
    return 'notice';
  }
  if (category.includes('灵感') || category.includes('想法')) {
    return 'idea';
  }
  if (category.includes('闲聊') || category.includes('聊天')) {
    return 'chat';
  }

  return 'default';
});

const formatTime = (dateString: string) => {
  if (!dateString) return '';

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

const formattedTime = computed(() => formatTime(props.msg.timestamp));
</script>

<template>
  <div
    class="message-card group animate-card-in"
    :style="cardToneStyle"
    @click="$emit('click')"
  >
    <div class="card-header">
      <div class="card-meta">
        <span :class="['category-badge', categoryBadgeClass]">
          <SvgIcon
            :icon-name="categoryIconName"
            :size="13"
            class="flex-shrink-0"
          />
          <span>{{ msg.category }}</span>
        </span>
      </div>

      <div class="card-actions">
        <span v-if="msg.status === 0" class="status-badge">待审核</span>
        <span v-if="isLiked" class="liked-badge" title="已赞">
          <Heart class="w-4 h-4 fill-current" />
        </span>
        <button
          v-if="isMe || isAdmin"
          type="button"
          class="delete-btn"
          title="删除留言"
          @click.stop="$emit('delete')"
        >
          <Trash2 class="w-4 h-4" />
        </button>
      </div>
    </div>

    <div class="card-body">
      <div class="message-text-wrap">
        <p class="message-content">
          {{ msg.content }}
        </p>
      </div>
    </div>

    <div class="card-footer">
      <div class="author-block" @click="goToUserProfile">
        <UserAvatar
          :user="{
            avatarUrl: msg.authorAvatarUrl,
            nickname: msg.author,
            color: msg.authorColor,
          }"
          :size="40"
          class="author-avatar"
        />

        <div class="author-meta">
          <span class="author-name">
            {{ msg.author }}
            <span v-if="isMe" class="me-badge">ME</span>
          </span>
          <span class="author-time">
            <Clock class="w-3.5 h-3.5" />
            <span>{{ formattedTime }}</span>
          </span>
        </div>
      </div>

      <div class="stats-block">
        <div class="stat-item">
          <MessageSquare class="w-4 h-4" />
          <span>{{ commentCount }}</span>
        </div>

        <button
          type="button"
          :class="['stat-item', 'like-item', { liked: isLiked }]"
          @click.stop="$emit('like')"
        >
          <Heart :class="['w-4 h-4', { 'fill-current': isLiked }]" />
          <span>{{ msg.likes }}</span>
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
@keyframes card-in {
  from {
    opacity: 0;
    transform: translateY(18px) scale(0.96);
  }

  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.animate-card-in {
  animation: card-in 0.36s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}

.message-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 252px;
  padding: 22px;
  border-radius: 28px;
  border: 1px solid rgba(226, 232, 240, 0.88);
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 18px 40px rgba(148, 163, 184, 0.12);
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.28s ease, box-shadow 0.28s ease, border-color 0.28s ease;
}

.message-card::before {
  content: '';
  position: absolute;
  top: -76px;
  right: -54px;
  width: 190px;
  height: 190px;
  border-radius: 999px;
  background: radial-gradient(circle, var(--card-glow-strong, rgba(99, 102, 241, 0.24)) 0%, var(--card-glow-soft, rgba(129, 140, 248, 0.12)) 42%, rgba(255, 255, 255, 0) 74%);
  pointer-events: none;
}

.message-card:hover {
  transform: translateY(-4px);
  border-color: rgba(165, 180, 252, 0.8);
  box-shadow: 0 24px 50px rgba(148, 163, 184, 0.18);
}

.dark .message-card {
  border-color: rgba(71, 85, 105, 0.72);
  background: rgba(15, 23, 42, 0.86);
  box-shadow: 0 18px 40px rgba(2, 6, 23, 0.28);
}

.dark .message-card:hover {
  border-color: rgba(129, 140, 248, 0.7);
}

.card-meta {
  display: inline-flex;
  align-items: center;
  gap: 0;
  min-width: 0;
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 20px;
}

.card-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  flex-wrap: wrap;
}

.category-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  line-height: 1;
}

.category-badge.work {
  background: #eef4ff;
  color: #2563eb;
}

.category-badge.notice {
  background: #fff4e6;
  color: #ea580c;
}

.category-badge.idea {
  background: #f5edff;
  color: #9333ea;
}

.category-badge.chat {
  background: #eafbf1;
  color: #16a34a;
}

.category-badge.default {
  background: #f1f5f9;
  color: #475569;
}

.dark .category-badge.work {
  background: rgba(37, 99, 235, 0.18);
  color: #bfdbfe;
}

.dark .category-badge.notice {
  background: rgba(234, 88, 12, 0.18);
  color: #fdba74;
}

.dark .category-badge.idea {
  background: rgba(147, 51, 234, 0.18);
  color: #e9d5ff;
}

.dark .category-badge.chat {
  background: rgba(22, 163, 74, 0.18);
  color: #bbf7d0;
}

.dark .category-badge.default {
  background: rgba(71, 85, 105, 0.55);
  color: #cbd5e1;
}

.liked-badge,
.delete-btn {
  width: 34px;
  height: 34px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.liked-badge {
  color: #ec4899;
  background: #fdf2f8;
}

.delete-btn {
  border: none;
  color: #94a3b8;
  background: #f8fafc;
  transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
}

.delete-btn:hover {
  color: #ef4444;
  background: #fef2f2;
  transform: translateY(-1px);
}

.dark .liked-badge {
  background: rgba(236, 72, 153, 0.15);
  color: #f9a8d4;
}

.dark .delete-btn {
  background: rgba(30, 41, 59, 0.8);
  color: #94a3b8;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  height: 34px;
  padding: 0 12px;
  border-radius: 999px;
  background: #fff7ed;
  color: #d97706;
  font-size: 12px;
  font-weight: 700;
}

.dark .status-badge {
  background: rgba(217, 119, 6, 0.18);
  color: #fcd34d;
}

.card-body {
  flex: 1;
  margin-bottom: 22px;
  display: flex;
  align-items: stretch;
}

.message-text-wrap {
  position: relative;
  width: 100%;
  padding: 2px 0 0;
}

.message-text-wrap::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 30px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0) 0%, rgba(255, 255, 255, 0.92) 100%);
  pointer-events: none;
}

.dark .message-text-wrap::after {
  background: linear-gradient(180deg, rgba(15, 23, 42, 0) 0%, rgba(15, 23, 42, 0.9) 100%);
}

.message-content {
  display: -webkit-box;
  -webkit-line-clamp: 5;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin: 0;
  color: #334155;
  font-size: 15px;
  line-height: 1.82;
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.group:hover .message-content {
  color: #1e293b;
}

.dark .message-content {
  color: #cbd5e1;
}

.dark .group:hover .message-content {
  color: #f8fafc;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding-top: 18px;
  border-top: 1px solid rgba(241, 245, 249, 0.95);
}

.dark .card-footer {
  border-top-color: rgba(51, 65, 85, 0.9);
}

.author-block {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  transition: opacity 0.2s ease;
}

.author-block:hover {
  opacity: 0.92;
}

.author-avatar {
  flex-shrink: 0;
}

.author-meta {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.author-name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  color: #0f172a;
  font-size: 14px;
  font-weight: 800;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dark .author-name {
  color: #f8fafc;
}

.author-block:hover .author-name {
  color: #4f46e5;
}

.dark .author-block:hover .author-name {
  color: #a5b4fc;
}

.me-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 18px;
  padding: 0 6px;
  border-radius: 999px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 10px;
  font-weight: 800;
}

.dark .me-badge {
  background: rgba(79, 70, 229, 0.2);
  color: #c7d2fe;
}

.author-time {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #94a3b8;
  font-size: 12px;
}

.stats-block {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.stat-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 34px;
  padding: 0 12px;
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: 999px;
  background: rgba(248, 250, 252, 0.95);
  color: #64748b;
  font-size: 13px;
  font-weight: 600;
  transition: color 0.2s ease, transform 0.2s ease, border-color 0.2s ease, background 0.2s ease;
}

.like-item {
  cursor: pointer;
}

.stat-item:hover {
  transform: translateY(-1px);
  border-color: rgba(165, 180, 252, 0.7);
  color: #475569;
}

.like-item:hover {
  color: #ec4899;
  background: #fdf2f8;
  border-color: rgba(244, 114, 182, 0.35);
}

.like-item.liked {
  color: #ec4899;
  background: #fdf2f8;
  border-color: rgba(244, 114, 182, 0.35);
}

.dark .stat-item {
  border-color: rgba(71, 85, 105, 0.8);
  background: rgba(30, 41, 59, 0.82);
  color: #94a3b8;
}

.dark .stat-item:hover {
  border-color: rgba(129, 140, 248, 0.55);
  color: #cbd5e1;
}

.dark .like-item:hover,
.dark .like-item.liked {
  background: rgba(236, 72, 153, 0.14);
  border-color: rgba(244, 114, 182, 0.28);
  color: #f9a8d4;
}

@media (max-width: 767px) {
  .message-card {
    min-height: 228px;
    padding: 18px;
    border-radius: 24px;
  }

  .card-footer {
    flex-direction: column;
    align-items: stretch;
  }

  .stats-block {
    justify-content: flex-end;
    gap: 10px;
  }

  .message-content {
    -webkit-line-clamp: 4;
  }
}
</style>
