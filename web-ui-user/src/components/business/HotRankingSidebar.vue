<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { TrendingUp, Heart, MessageSquare } from 'lucide-vue-next';
import { getMessages } from '@/api/social/message';
import { extractApiData } from '@/utils/api-helper';

interface HotMessage {
  id: number;
  content: string;
  likes: number;
  comments: number;
  category: string;
}

const hotMessages = ref<HotMessage[]>([]);
const isLoading = ref(true);

const emit = defineEmits<{
  (e: 'messageClick', id: number): void;
}>();

const loadHotMessages = async () => {
  try {
    isLoading.value = true;
    const response = await getMessages({ view: 'home', pageSize: 10 });
    const data = extractApiData(response);

    let messagesArray: any[] = [];
    if (data && typeof data === 'object' && 'records' in data) {
      messagesArray = data.records || [];
    } else if (Array.isArray(data)) {
      messagesArray = data;
    }

    hotMessages.value = messagesArray
      .sort((a: any, b: any) => b.likes - a.likes)
      .slice(0, 6)
      .map((msg: any) => ({
        id: msg.id,
        content: msg.content,
        likes: msg.likes || 0,
        comments: Array.isArray(msg.comments) ? msg.comments.length : 0,
        category: msg.category || '未分类',
      }));
  } catch (error) {
    console.error('加载热榜失败:', error);
  } finally {
    isLoading.value = false;
  }
};

const handleMessageClick = (id: number) => {
  emit('messageClick', id);
};

const truncateText = (text: string, maxLength: number = 34) => {
  if (text.length <= maxLength) return text;
  return `${text.substring(0, maxLength)}...`;
};

onMounted(() => {
  loadHotMessages();
});
</script>

<template>
  <div class="hot-ranking-sidebar">
    <div class="sidebar-header">
      <div class="header-main">
        <TrendingUp :size="20" class="header-icon" />
        <h3 class="sidebar-title">今日热榜</h3>
      </div>
      <span class="fire-icon">🔥</span>
    </div>

    <div v-if="isLoading" class="loading-state">
      <div v-for="i in 4" :key="i" class="skeleton-item">
        <div class="skeleton-rank"></div>
        <div class="skeleton-content">
          <div class="skeleton-text"></div>
          <div class="skeleton-meta"></div>
        </div>
      </div>
    </div>

    <div v-else class="hot-list">
      <button
        v-for="(msg, index) in hotMessages"
        :key="msg.id"
        type="button"
        class="hot-item"
        @click="handleMessageClick(msg.id)"
      >
        <span class="rank-badge" :class="`rank-${index + 1}`">
          {{ index + 1 }}
        </span>

        <div class="hot-content">
          <p class="hot-text">{{ truncateText(msg.content) }}</p>
          <div class="hot-meta">
            <span class="category-badge">{{ msg.category }}</span>
            <span class="meta-item">
              <Heart :size="11" />
              {{ msg.likes }}
            </span>
            <span class="meta-item">
              <MessageSquare :size="11" />
              {{ msg.comments }}
            </span>
          </div>
        </div>
      </button>
    </div>
  </div>
</template>

<style scoped>
.hot-ranking-sidebar {
  border-radius: 28px;
  border: 1px solid rgba(226, 232, 240, 0.88);
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 20px 45px rgba(148, 163, 184, 0.14);
  padding: 24px;
}

.dark .hot-ranking-sidebar {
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
  color: #f43f5e;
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

.fire-icon {
  font-size: 18px;
  color: #fb923c;
}

.loading-state {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.skeleton-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.skeleton-rank,
.skeleton-text,
.skeleton-meta {
  background: linear-gradient(90deg, #e2e8f0 25%, #f8fafc 50%, #e2e8f0 75%);
  background-size: 200% 100%;
  animation: skeleton-loading 1.4s ease-in-out infinite;
}

.dark .skeleton-rank,
.dark .skeleton-text,
.dark .skeleton-meta {
  background: linear-gradient(90deg, #334155 25%, #475569 50%, #334155 75%);
  background-size: 200% 100%;
}

.skeleton-rank {
  width: 28px;
  height: 28px;
  border-radius: 10px;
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
  width: 65%;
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

.hot-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.hot-item {
  width: 100%;
  display: flex;
  align-items: flex-start;
  gap: 14px;
  border: none;
  background: transparent;
  padding: 0;
  text-align: left;
  cursor: pointer;
}

.rank-badge {
  width: 30px;
  height: 30px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 800;
  color: #64748b;
  background: #eef2ff;
}

.rank-badge.rank-1 {
  color: #ffffff;
  background: linear-gradient(135deg, #f43f5e 0%, #fb7185 100%);
}

.rank-badge.rank-2 {
  color: #ffffff;
  background: linear-gradient(135deg, #fb923c 0%, #fdba74 100%);
}

.rank-badge.rank-3 {
  color: #ffffff;
  background: linear-gradient(135deg, #fbbf24 0%, #fcd34d 100%);
}

.hot-content {
  min-width: 0;
  flex: 1;
}

.hot-text {
  margin: 0 0 8px;
  color: #334155;
  font-size: 15px;
  line-height: 1.55;
  font-weight: 600;
}

.hot-item:hover .hot-text {
  color: #4f46e5;
}

.dark .hot-text {
  color: #e2e8f0;
}

.hot-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.category-badge {
  display: inline-flex;
  align-items: center;
  height: 22px;
  padding: 0 8px;
  border-radius: 8px;
  background: #f8fafc;
  color: #64748b;
  font-size: 11px;
  font-weight: 600;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #94a3b8;
  font-size: 12px;
  font-weight: 600;
}

.dark .category-badge {
  background: rgba(51, 65, 85, 0.9);
  color: #cbd5e1;
}

.dark .meta-item {
  color: #94a3b8;
}
</style>
