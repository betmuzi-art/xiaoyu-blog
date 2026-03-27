<script setup lang="ts">
import { ref, onMounted, watch } from 'vue';
import { Search, Plus, TrendingUp } from 'lucide-vue-next';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/stores/user';
import { usePermission } from '@/composables/usePermission';
import { useMessages } from '@/composables/useMessages';
import { useDebounce } from '@/composables/useDebounce';
import { getCategories, type Category } from '@/api/content/category';
import { getMessageDetail } from '@/api/social/message';
import { extractApiData, getErrorStatus } from '@/utils/api-helper';
import { getRecommendedIcon } from '@/utils/category-icons';
import { MESSAGES, UI_CONFIG } from '@/constants';
import type { MessageVO } from '@/types';

import AuthModal from '@/components/modals/AuthModal.vue';
import PostModal from '@/components/modals/PostModal.vue';
import MessageDetailModal from '@/components/modals/MessageDetailModal.vue';
import HotRankingSidebar from '@/components/business/HotRankingSidebar.vue';
import LatestCommentsSidebar from '@/components/business/LatestCommentsSidebar.vue';
import PaginationControl from '@/components/common/PaginationControl.vue';
import MessageGrid from '@/views/message/components/MessageGrid.vue';
import SvgIcon from '@/components/common/SvgIcon.vue';

const userStore = useUserStore();
const { hasPermission } = usePermission();
const {
  messages,
  isLoading,
  fetchMessages,
  like,
  remove,
  changePage,
  refreshMessage,
  currentPage,
  pageSize,
  total,
  deletingMessageId,
} = useMessages();

const searchTerm = ref('');
const filter = ref('全部');
const categories = ref<Category[]>([]);

const showAuthModal = ref(false);
const showPostModal = ref(false);
const activeMessage = ref<MessageVO | null>(null);
const showDrawer = ref(false);

const debouncedSearch = useDebounce(searchTerm, 500);

const loadCategories = async () => {
  try {
    const response = await getCategories();
    categories.value = extractApiData(response);
  } catch (error) {
    console.error(MESSAGES.LOAD_CATEGORY_FAILED, error);
  }
};

const loadMessages = () => {
  fetchMessages({
    view: 'home',
    category: filter.value,
    keyword: debouncedSearch.value,
    page: currentPage.value,
    pageSize: pageSize.value,
  });
};

const handleLike = async (id: number) => {
  if (!userStore.isLoggedIn) {
    showAuthModal.value = true;
    return;
  }

  await like(id, {
    onSuccess: async () => {
      if (activeMessage.value?.id === id) {
        activeMessage.value = await refreshMessage(id);
      }
    },
  });
};

const handleDelete = async (id: number) => {
  await remove(id, {
    onSuccess: () => {
      if (activeMessage.value?.id === id) {
        activeMessage.value = null;
      }
    },
  });
};

const handlePostSuccess = () => {
  showPostModal.value = false;
  fetchMessages();
};

const handleAuthSuccess = () => {
  ElMessage.success(MESSAGES.WELCOME_BACK(userStore.userInfo?.nickname || ''));
  loadMessages();
};

const handleRefreshMessage = async (messageId: number) => {
  try {
    activeMessage.value = await refreshMessage(messageId);
  } catch (error) {
    console.error(MESSAGES.REFRESH_MESSAGE_FAILED, error);
  }
};

const handleCommentAdded = async (messageId: number) => {
  try {
    const updatedMessage = await refreshMessage(messageId);
    if (activeMessage.value?.id === messageId) {
      activeMessage.value = updatedMessage;
    }
  } catch (error) {
    console.error(MESSAGES.UPDATE_COMMENT_COUNT_FAILED, error);
  }
};

const handleMessageClick = async (messageId: number) => {
  try {
    const messageFromList = messages.value.find((msg) => msg.id === messageId);
    if (messageFromList) {
      activeMessage.value = messageFromList;
    }

    const response = await getMessageDetail(messageId);
    activeMessage.value = extractApiData(response);
  } catch (error: unknown) {
    const status = getErrorStatus(error);
    if ((status === 401 || status === 403) && !userStore.isLoggedIn) {
      ElMessage.info(MESSAGES.AUTH_REQUIRED_FOR_DETAIL);
      showAuthModal.value = true;
      activeMessage.value = null;
      return;
    }

    ElMessage.error(MESSAGES.LOAD_FAILED);
    activeMessage.value = null;
  }
};

watch([filter, debouncedSearch], () => {
  currentPage.value = 1;
  loadMessages();
});

onMounted(() => {
  loadCategories();
  loadMessages();
});
</script>

<template>
  <div class="message-board-page min-h-screen">
    <div class="page-shell">
      <header class="page-header animate-slide-down">
        <div class="page-intro">
          <h2 class="page-title">{{ UI_CONFIG.EXPLORE_TITLE }}</h2>
          <p class="page-subtitle">{{ UI_CONFIG.EXPLORE_SUBTITLE }}</p>
        </div>

        <div class="page-actions">
          <label class="page-search" for="message-search">
            <Search :size="18" class="page-search-icon" />
            <input
              id="message-search"
              v-model="searchTerm"
              type="text"
              class="page-search-input"
              placeholder="搜索留言或话题..."
              @keyup.enter="loadMessages"
            />
          </label>

          <el-tooltip
            :content="!hasPermission('message:create') ? '您的角色暂无发布留言权限' : ''"
            :disabled="hasPermission('message:create')"
            placement="bottom"
          >
            <span class="publish-button-wrap">
              <button
                type="button"
                class="publish-btn"
                :disabled="!hasPermission('message:create')"
                @click="userStore.isLoggedIn ? showPostModal = true : showAuthModal = true"
              >
                <Plus :size="18" />
                <span>{{ UI_CONFIG.POST_BUTTON_TEXT }}</span>
              </button>
            </span>
          </el-tooltip>
        </div>
      </header>

      <div class="category-section animate-slide-down" style="animation-delay: 0.1s">
        <div class="category-tabs">
          <button
            :class="['category-tab', { active: filter === '全部' }]"
            @click="filter = '全部'"
          >
            <SvgIcon icon-name="Collection" :size="16" class="category-icon" />
            <span class="category-text">全部</span>
          </button>

          <button
            v-for="cat in categories"
            :key="cat.id"
            :class="['category-tab', { active: filter === cat.name }]"
            @click="filter = cat.name"
          >
            <SvgIcon
              :icon-name="cat.icon || getRecommendedIcon(cat.name)"
              :size="16"
              class="category-icon"
            />
            <span class="category-text">{{ cat.name }}</span>
          </button>
        </div>
      </div>

      <div class="content-layout">
        <main class="main-content">
          <div class="mobile-hot-entry md:hidden animate-slide-down" style="animation-delay: 0.15s">
            <button type="button" class="mobile-hot-button" @click="showDrawer = true">
              <TrendingUp class="w-5 h-5" />
              <span>查看热榜与动态</span>
            </button>
          </div>

          <MessageGrid
            :items="messages"
            :loading="isLoading"
            :deleting-message-id="deletingMessageId"
            :columns="3"
            @click="handleMessageClick"
            @like="handleLike"
            @delete="handleDelete"
          >
            <template #empty>
              <div class="empty-panel">
                <el-empty :description="UI_CONFIG.EMPTY_MESSAGE" :image-size="180">
                  <el-tooltip
                    :content="!hasPermission('message:create') ? '您的角色暂无发布留言权限' : ''"
                    :disabled="hasPermission('message:create')"
                    placement="top"
                  >
                    <span class="publish-button-wrap">
                      <button
                        type="button"
                        class="publish-btn"
                        :disabled="!hasPermission('message:create')"
                        @click="userStore.isLoggedIn ? showPostModal = true : showAuthModal = true"
                      >
                        <Plus :size="18" />
                        <span>{{ UI_CONFIG.POST_BUTTON_TEXT }}</span>
                      </button>
                    </span>
                  </el-tooltip>
                </el-empty>
              </div>
            </template>
          </MessageGrid>

          <div v-if="!isLoading && messages.length > 0" class="pagination-wrap">
            <PaginationControl
              :page="currentPage"
              :size="pageSize"
              :total="total"
              @change="changePage"
            />
          </div>
        </main>

        <aside class="sidebar-right">
          <HotRankingSidebar @message-click="handleMessageClick" />
          <LatestCommentsSidebar @message-click="handleMessageClick" />
        </aside>
      </div>
    </div>

    <AuthModal v-if="showAuthModal" @close="showAuthModal = false" @success="handleAuthSuccess" />

    <PostModal v-if="showPostModal" @close="showPostModal = false" @success="handlePostSuccess" />

    <MessageDetailModal
      v-if="activeMessage"
      :message="activeMessage"
      @close="activeMessage = null"
      @like="handleLike(activeMessage.id)"
      @refresh="handleRefreshMessage"
      @commentAdded="handleCommentAdded"
    />

    <el-drawer
      v-model="showDrawer"
      direction="rtl"
      size="85%"
      title="热门内容"
      class="mobile-sidebar-drawer"
    >
      <div class="flex flex-col gap-5 p-2">
        <HotRankingSidebar @message-click="(id) => { handleMessageClick(id); showDrawer = false; }" />
        <LatestCommentsSidebar @message-click="(id) => { handleMessageClick(id); showDrawer = false; }" />
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.message-board-page {
  position: relative;
  background: transparent;
  overflow: hidden;
}

.dark .message-board-page {
  background: transparent;
}

.page-shell {
  position: relative;
  z-index: 1;
  max-width: 1320px;
  margin: 0 auto;
  padding: 40px 16px 56px;
}

.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 28px;
}

.page-title {
  margin: 0;
  font-size: clamp(2.25rem, 3vw, 3.25rem);
  line-height: 1.05;
  font-weight: 800;
  letter-spacing: -0.04em;
  color: #0f172a;
}

.dark .page-title {
  color: #f8fafc;
}

.page-subtitle {
  margin: 10px 0 0;
  font-size: 15px;
  color: #64748b;
}

.dark .page-subtitle {
  color: #94a3b8;
}

.page-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 16px;
  flex-wrap: wrap;
}

.page-search {
  display: flex;
  align-items: center;
  gap: 10px;
  width: min(100%, 360px);
  min-width: 260px;
  padding: 0 18px;
  border-radius: 999px;
  border: 1px solid rgba(203, 213, 225, 0.9);
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 10px 30px rgba(148, 163, 184, 0.18), inset 0 1px 0 rgba(255, 255, 255, 0.8);
  transition: border-color 0.25s ease, box-shadow 0.25s ease, transform 0.25s ease;
}

.page-search:focus-within {
  border-color: var(--theme-color-border);
  box-shadow: 0 12px 32px rgba(var(--theme-color-rgb), 0.16);
  transform: translateY(-1px);
}

.dark .page-search {
  background: rgba(15, 23, 42, 0.82);
  border-color: rgba(71, 85, 105, 0.8);
  box-shadow: 0 10px 30px rgba(2, 6, 23, 0.35);
}

.page-search-icon {
  flex-shrink: 0;
  color: #94a3b8;
}

.page-search-input {
  width: 100%;
  height: 40px;
  border: none;
  outline: none;
  background: transparent;
  color: #0f172a;
  font-size: 14px;
}

.page-search-input::placeholder {
  color: #94a3b8;
}

.dark .page-search-input {
  color: #f8fafc;
}

.publish-button-wrap {
  display: inline-flex;
}

.publish-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: none;
  border-radius: 999px;
  padding: 0 22px;
  height: 42px;
  font-size: 14px;
  font-weight: 700;
  color: #ffffff;
  background: linear-gradient(135deg, var(--theme-color-gradient-start) 0%, var(--theme-color-gradient-end) 100%);
  box-shadow: 0 12px 30px rgba(var(--theme-color-rgb), 0.26);
  transition: transform 0.25s ease, box-shadow 0.25s ease, opacity 0.25s ease;
}

.publish-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 16px 36px rgba(var(--theme-color-rgb), 0.32);
}

.publish-btn:active:not(:disabled) {
  transform: translateY(0);
}

.publish-btn:disabled {
  cursor: not-allowed;
  opacity: 0.55;
  box-shadow: none;
}

.category-section {
  margin-bottom: 28px;
}

.category-tabs {
  display: flex;
  align-items: center;
  gap: 12px;
  overflow-x: auto;
  padding: 2px 0 8px;
  background: transparent;
  box-shadow: none;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.category-tabs::-webkit-scrollbar {
  display: none;
}

.category-tab {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  padding: 12px 20px;
  border-radius: 999px;
  border: 1px solid rgba(226, 232, 240, 0.95);
  background: transparent;
  box-shadow: none;
  color: #475569;
  font-size: 14px;
  font-weight: 600;
  transition: transform 0.25s ease, box-shadow 0.25s ease, color 0.25s ease, background 0.25s ease;
}

.category-tab:hover {
  transform: translateY(-1px);
  color: color-mix(in srgb, var(--theme-color) 78%, #0f172a);
  border-color: var(--theme-color-border);
  background: rgba(var(--theme-color-rgb), 0.06);
  box-shadow: none;
}

.category-tab.active {
  color: #ffffff;
  border-color: transparent;
  background: linear-gradient(135deg, var(--theme-color-gradient-start) 0%, var(--theme-color-gradient-end) 100%);
  box-shadow: 0 12px 24px -18px rgba(var(--theme-color-rgb), 0.4);
}

.dark .category-tab {
  border-color: rgba(71, 85, 105, 0.8);
  background: transparent;
  color: #cbd5e1;
  box-shadow: none;
}

.dark .category-tab:hover {
  color: color-mix(in srgb, var(--theme-color) 82%, white);
  border-color: var(--theme-color-border);
  background: rgba(var(--theme-color-rgb), 0.14);
  box-shadow: none;
}

.dark .category-tab.active {
  color: #ffffff;
  background: linear-gradient(135deg, var(--theme-color-gradient-start) 0%, var(--theme-color-gradient-end) 100%);
  box-shadow: 0 12px 24px -18px rgba(var(--theme-color-rgb), 0.46);
}

.category-icon {
  display: flex;
  align-items: center;
  justify-content: center;
}

.category-text {
  white-space: nowrap;
}

.content-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 32px;
  align-items: start;
}

.main-content {
  min-width: 0;
}

.sidebar-right {
  display: flex;
  flex-direction: column;
  gap: 24px;
  position: sticky;
  top: 24px;
}

.mobile-hot-entry {
  margin-bottom: 18px;
}

.mobile-hot-button {
  width: 100%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.96);
  padding: 14px 18px;
  color: #1e293b;
  font-size: 14px;
  font-weight: 700;
  box-shadow: 0 10px 28px rgba(148, 163, 184, 0.14);
}

.dark .mobile-hot-button {
  border-color: rgba(71, 85, 105, 0.8);
  background: rgba(15, 23, 42, 0.82);
  color: #f8fafc;
}

.empty-panel {
  border-radius: 28px;
  border: 1px solid rgba(226, 232, 240, 0.85);
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 20px 45px rgba(148, 163, 184, 0.16);
}

.dark .empty-panel {
  border-color: rgba(71, 85, 105, 0.8);
  background: rgba(15, 23, 42, 0.8);
  box-shadow: 0 20px 45px rgba(2, 6, 23, 0.35);
}

.pagination-wrap {
  margin-top: 28px;
}

@keyframes slide-down {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-slide-down {
  opacity: 0;
  animation: slide-down 0.4s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}

:deep(.delete-confirm-dialog) {
  border-radius: 12px;
  overflow: hidden;
}

:deep(.delete-confirm-dialog .el-message-box__header) {
  background: linear-gradient(135deg, #fef3f2 0%, #fee2e2 100%);
  border-bottom: 1px solid #fca5a5;
}

:deep(.delete-confirm-dialog .el-message-box__title) {
  color: #dc2626;
  font-weight: 600;
}

:deep(.delete-confirm-dialog .el-button--primary) {
  background: #dc2626;
  border-color: #dc2626;
  transition: all 0.3s ease;
}

:deep(.delete-confirm-dialog .el-button--primary:hover) {
  background: #b91c1c;
  border-color: #b91c1c;
  transform: translateY(-1px);
}

:deep(.delete-success-message) {
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(34, 197, 94, 0.15);
}

:deep(.mobile-sidebar-drawer) {
  background: #f8fafc;
}

.dark :deep(.mobile-sidebar-drawer) {
  background: #0f172a;
}

:deep(.mobile-sidebar-drawer .el-drawer__header) {
  margin-bottom: 16px;
  padding: 20px;
  border-bottom: 1px solid #e5e7eb;
  font-weight: 700;
  font-size: 18px;
  color: #1f2937;
}

.dark :deep(.mobile-sidebar-drawer .el-drawer__header) {
  border-bottom-color: rgba(71, 85, 105, 0.5);
  color: #f1f5f9;
}

:deep(.mobile-sidebar-drawer .el-drawer__body) {
  padding: 0 16px 16px;
  overflow-y: auto;
}

:deep(.mobile-sidebar-drawer .el-drawer__body)::-webkit-scrollbar {
  width: 6px;
}

:deep(.mobile-sidebar-drawer .el-drawer__body)::-webkit-scrollbar-track {
  background: transparent;
}

:deep(.mobile-sidebar-drawer .el-drawer__body)::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 3px;
}

.dark :deep(.mobile-sidebar-drawer .el-drawer__body)::-webkit-scrollbar-thumb {
  background: #475569;
}

:deep(.mobile-sidebar-drawer .el-drawer__body)::-webkit-scrollbar-thumb:hover {
  background: #94a3b8;
}

:deep(.empty-panel .el-empty) {
  padding: 44px 20px;
}

@media (max-width: 1199px) {
  .content-layout {
    grid-template-columns: 1fr;
  }

  .sidebar-right {
    display: none;
  }
}

@media (max-width: 767px) {
  .page-shell {
    padding: 28px 14px 44px;
  }

  .page-header {
    align-items: stretch;
    margin-bottom: 22px;
  }

  .page-actions {
    justify-content: flex-start;
  }

  .page-search {
    min-width: 0;
    width: 100%;
  }

  .publish-btn {
    padding: 0 18px;
  }

  .category-tabs {
    gap: 10px;
  }

  .category-tab {
    padding: 10px 16px;
  }
}
</style>
