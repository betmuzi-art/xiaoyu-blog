<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { Plus } from '@element-plus/icons-vue';
import { useMessages } from '@/composables/useMessages';
import { usePermission } from '@/composables/usePermission';
import { getMessageDetail } from '@/api/social/message';
import { extractApiData } from '@/utils/api-helper';
import { MESSAGES, ANIMATION_DELAYS } from '@/constants';
import type { MessageVO } from '@/types';
import PostModal from '@/components/modals/PostModal.vue';
import MessageDetailModal from '@/components/modals/MessageDetailModal.vue';
import PaginationControl from '@/components/common/PaginationControl.vue';
import MessageGrid from '@/views/message/components/MessageGrid.vue';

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
  deletingMessageId 
} = useMessages();

const showPostModal = ref(false);
const { hasPermission } = usePermission();
const activeMessage = ref<MessageVO | null>(null);

const loadMessages = () => {
  fetchMessages({ 
    view: 'myPosts',
    page: currentPage.value,
    pageSize: pageSize.value,
  });
};

const handleLike = async (id: number) => {
  await like(id, {
    onSuccess: async () => {
      if (activeMessage.value?.id === id) {
        activeMessage.value = await refreshMessage(id);
      }
    }
  });
};

const handleDelete = async (id: number) => {
  await remove(id, {
    onSuccess: () => {
      if (activeMessage.value?.id === id) {
        activeMessage.value = null;
      }
    }
  });
};

const handlePostSuccess = () => {
  showPostModal.value = false;
  fetchMessages();
};

const handleMessageClick = async (messageId: number) => {
  try {
    // 先从列表中找到对应的留言，立即显示弹窗
    const messageFromList = messages.value.find(msg => msg.id === messageId);
    if (messageFromList) {
      activeMessage.value = messageFromList;
    }
    
    // 后台异步加载完整详情（包括评论等）
    const response = await getMessageDetail(messageId);
    activeMessage.value = extractApiData(response);
  } catch (e) {
    console.error(MESSAGES.LOAD_FAILED, e);
    ElMessage.error(MESSAGES.LOAD_FAILED);
    activeMessage.value = null;
  }
};

const handleRefreshMessage = async (messageId: number) => {
  try {
    activeMessage.value = await refreshMessage(messageId);
  } catch (e) {
    console.error(MESSAGES.REFRESH_MESSAGE_FAILED, e);
  }
};

const handleCommentAdded = async (messageId: number) => {
  try {
    const updatedMessage = await refreshMessage(messageId);
    if (activeMessage.value?.id === messageId) {
      activeMessage.value = updatedMessage;
    }
  } catch (e) {
    console.error(MESSAGES.UPDATE_COMMENT_COUNT_FAILED, e);
  }
};

onMounted(loadMessages);
</script>

<template>
  <div class="min-h-screen">
    <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <!-- 页面头部 -->
      <header class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-6 pb-6 border-b border-gray-200 dark:border-slate-700">
        <div>
          <h2 class="text-3xl font-bold text-gray-900 dark:text-white mb-2">我的发布</h2>
          <p class="text-gray-600 dark:text-slate-400 text-sm">管理你发布的所有留言</p>
        </div>
        <el-tooltip
          :content="!hasPermission('message:create') ? '您的角色暂无发布留言权限' : ''"
          :disabled="hasPermission('message:create')"
          placement="bottom"
        >
          <el-button 
            type="primary" 
            :icon="Plus" 
            :disabled="!hasPermission('message:create')"
            @click="showPostModal = true"
            size="large"
            class="shadow-lg hover:shadow-xl transition-shadow"
          >
            发布新留言
          </el-button>
        </el-tooltip>
      </header>

      <!-- 留言列表 -->
      <div class="my-posts-grid">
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
            <div class="flex flex-col items-center justify-center py-16">
              <el-empty 
                description="还没有发布过留言"
                :image-size="200"
              >
                <el-tooltip
                  :content="!hasPermission('message:create') ? '您的角色暂无发布留言权限' : ''"
                  :disabled="hasPermission('message:create')"
                  placement="top"
                >
                  <el-button 
                    type="primary" 
                    :icon="Plus" 
                    :disabled="!hasPermission('message:create')"
                    @click="showPostModal = true"
                    size="large"
                  >
                    发布第一条留言
                  </el-button>
                </el-tooltip>
              </el-empty>
            </div>
          </template>
        </MessageGrid>
      </div>

      <!-- 分页组件 -->
      <div v-if="!isLoading && messages.length > 0" class="flex justify-center mt-8 pb-8">
        <PaginationControl
          :page="currentPage"
          :size="pageSize"
          :total="total"
          @change="changePage"
        />
      </div>
    </div>

    <PostModal v-if="showPostModal" @close="showPostModal = false" @success="handlePostSuccess" />
    
    <MessageDetailModal 
      v-if="activeMessage" 
      :message="activeMessage"
      @close="activeMessage = null"
      @like="handleLike(activeMessage.id)"
      @refresh="handleRefreshMessage"
      @commentAdded="handleCommentAdded"
    />
  </div>
</template>


<style scoped>
/* 页面样式已在 MessageGrid 组件中定义 */
</style>
