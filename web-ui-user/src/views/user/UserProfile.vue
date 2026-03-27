<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { UserPlus } from 'lucide-vue-next';
import { sendFriendRequest, checkIsFriend } from '@/api/social/friend';
import { useUserStore } from '@/stores/user';
import { useSiteConfigStore } from '@/stores/siteConfig';
import { usePermission } from '@/composables/usePermission';
import { useToast } from '@/composables/useToast';
import MessageDetailModal from '@/components/modals/MessageDetailModal.vue';
import PaginationControl from '@/components/common/PaginationControl.vue';
import MessageGrid from '@/views/message/components/MessageGrid.vue';
import SendFriendRequestModal from '@/components/modals/SendFriendRequestModal.vue';
import ProfileHeader from '@/views/user/components/ProfileHeader.vue';
import UserStatsCard from '@/views/user/components/UserStatsCard.vue';
import UserInfoSidebar from '@/views/user/components/UserInfoSidebar.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import BlogArticleCard from '@/views/user/components/BlogArticleCard.vue';
import BlogColumnCard from '@/views/user/components/BlogColumnCard.vue';
import { useUserProfile } from '@/composables/useUserProfile';
import { useUserBlog } from '@/composables/useUserBlog';
import { useUserMessages } from '@/composables/useUserMessages';
import { extractApiData, getErrorStatus, isApiSuccess, resolveErrorMessage } from '@/utils/api-helper';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const siteConfigStore = useSiteConfigStore();
const { hasPermission } = usePermission();
const toast = useToast();

const userId = computed(() => Number(route.params.id));

// 使用组合式函数
const { userInfo, userStats, fetchUserInfo, fetchUserStats, formatNumber } = useUserProfile(userId.value);
const { 
  blogArticles, 
  blogColumns,
  loadArticleCategories, 
  loadUserArticles, 
  loadUserColumns,
  getCategoryByName,
  formatDate,
  formatNumber: formatBlogNumber
} = useUserBlog(userId.value);

const {
  messages,
  isLoading,
  currentPage,
  pageSize,
  total,
  activeMessage,
  fetchMessages,
  handleLike,
  handleMessageClick,
  handleRefreshMessage,
  handleCommentAdded,
  changePage
} = useUserMessages(userId.value);

// 标签页状态：根据路由路径自动切换到 blog tab
const activeTab = ref<'messages' | 'blog'>(route.path.endsWith('/blog') || !siteConfigStore.messageEnabled ? 'blog' : 'messages');
const blogTab = ref<'articles' | 'columns'>('articles');

// 好友相关状态
const isFriend = ref(false);
const friendRequestSent = ref(false);
const showFriendRequestModal = ref(false);

// 检查是否是当前用户自己的主页
const isOwnProfile = computed(() => {
  return userStore.isLoggedIn && userStore.userInfo?.id === userId.value;
});

// 检查是否为好友
const checkFriendStatus = async () => {
  if (!userStore.isLoggedIn || isOwnProfile.value) {
    return;
  }
  
  try {
    const response = await checkIsFriend(userId.value);
    if (isApiSuccess(response)) {
      isFriend.value = extractApiData(response);
    }
  } catch (error: unknown) {
    const status = getErrorStatus(error);
    if (status === 401 || status === 403) {
    }
  }
};

// 打开好友请求弹窗
const openFriendRequestModal = () => {
  if (!userStore.isLoggedIn) {
    toast.warning('请先登录');
    return;
  }
  
  if (!hasPermission('friend:add')) {
    toast.warning('您的角色暂无添加好友权限');
    return;
  }
  
  if (isFriend.value) {
    toast.info('你们已经是好友了');
    return;
  }
  
  if (friendRequestSent.value) {
    toast.info('好友请求已发送，请等待对方回应');
    return;
  }
  
  showFriendRequestModal.value = true;
};

// 发送好友请求
const handleSendFriendRequest = async (message: string) => {
  try {
    const response = await sendFriendRequest(userId.value, message);
    if (isApiSuccess(response)) {
      toast.success('好友请求已发送');
      friendRequestSent.value = true;
      showFriendRequestModal.value = false;
    }
  } catch (error: unknown) {
    console.error('发送好友请求失败:', error);
    toast.error(resolveErrorMessage(error, '发送失败，请稍后重试'));
  }
};

// 切换标签页
const switchTab = (tab: 'messages' | 'blog') => {
  if (tab === 'messages' && !siteConfigStore.messageEnabled) {
    activeTab.value = 'blog';
    return;
  }
  activeTab.value = tab;
};

// 点赞处理（需要登录检查）
const handleLikeWithCheck = async (id: number) => {
  if (!userStore.isLoggedIn) {
    toast.warning('请先登录');
    return;
  }
  await handleLike(id);
};

// 分页切换
const handlePageChange = (page: number) => {
  changePage(page);
  fetchMessages();
  window.scrollTo({ top: 0, behavior: 'smooth' });
};

// 查看文章
const viewArticle = (articleId: number) => {
  router.push(`/blog/article/${articleId}`);
};

// 查看专栏
const viewColumn = (columnId: number) => {
  router.push(`/blog/column/${columnId}`);
};

// 返回上一页
const goBack = () => {
  router.back();
};

// 监听路由参数变化
watch(() => route.params.id, (newId) => {
  if (newId) {
    currentPage.value = 1;
    isFriend.value = false;
    friendRequestSent.value = false;
    activeTab.value = route.path.endsWith('/blog') || !siteConfigStore.messageEnabled ? 'blog' : 'messages';
    fetchUserInfo(Number(newId));
    fetchUserStats(Number(newId));
    if (siteConfigStore.messageEnabled) {
      fetchMessages();
    }
    checkFriendStatus();
    loadUserArticles();
    loadUserColumns();
  }
});

watch(() => siteConfigStore.messageEnabled, (enabled) => {
  if (!enabled && activeTab.value === 'messages') {
    activeTab.value = 'blog';
  }
});

onMounted(() => {
  // 如果是自己的主页，跳转到 /profile
  if (isOwnProfile.value) {
    router.replace('/profile');
    return;
  }
  
  fetchUserInfo();
  fetchUserStats();
  if (siteConfigStore.messageEnabled) {
    fetchMessages();
  }
  checkFriendStatus();
  loadArticleCategories();
  loadUserArticles();
  loadUserColumns();
});
</script>

<template>
  <div class="user-profile-container min-h-screen">
    <!-- ==================== 手机端布局 ==================== -->
    <div class="md:hidden">
      <!-- 沉浸式头部背景 -->
      <ProfileHeader
        v-if="userInfo"
        :user="userInfo"
        :show-back-button="true"
        gradient-colors="from-blue-500 via-indigo-500 to-purple-500 dark:from-blue-600 dark:via-indigo-600 dark:to-purple-600"
        @back="goBack"
      />

      <!-- 主内容区 -->
      <div class="main-content relative -mt-16 px-4">
        <!-- 数据看板 -->
        <div class="animate-slide-up">
          <UserStatsCard
            :stats="userStats"
            :format-number="formatNumber"
          />
        </div>

        <!-- 操作按钮 -->
        <div v-if="userStore.isLoggedIn" class="mb-6 mt-6 animate-slide-up" style="animation-delay: 0.1s">
          <button
            v-if="isFriend"
            disabled
            class="w-full px-4 py-3 bg-gray-300 dark:bg-slate-600 text-gray-600 dark:text-slate-300 rounded-2xl font-medium flex items-center justify-center gap-2 shadow-lg cursor-not-allowed"
          >
            <UserPlus class="w-5 h-5" />
            已是好友
          </button>
          <button
            v-else-if="friendRequestSent"
            disabled
            class="w-full px-4 py-3 bg-gray-300 dark:bg-slate-600 text-gray-600 dark:text-slate-300 rounded-2xl font-medium flex items-center justify-center gap-2 shadow-lg cursor-not-allowed"
          >
            <UserPlus class="w-5 h-5" />
            请求已发送
          </button>
          <el-tooltip
            v-else
            :content="!hasPermission('friend:add') ? '您的角色暂无添加好友权限' : ''"
            :disabled="hasPermission('friend:add')"
            placement="top"
          >
            <button
              @click="openFriendRequestModal"
              :disabled="!hasPermission('friend:add')"
              :class="[
                'w-full px-4 py-3 rounded-2xl font-medium flex items-center justify-center gap-2 shadow-lg transition-all duration-200',
                hasPermission('friend:add')
                  ? 'bg-gradient-to-r from-indigo-500 to-purple-500 text-white hover:from-indigo-600 hover:to-purple-600 active:scale-95'
                  : 'bg-gray-300 dark:bg-slate-600 text-gray-500 dark:text-slate-400 cursor-not-allowed'
              ]"
            >
              <UserPlus class="w-5 h-5" />
              添加好友
            </button>
          </el-tooltip>
        </div>

        <!-- 标签页切换 -->
        <div class="mb-6 animate-slide-up" style="animation-delay: 0.2s">
          <div class="tabs-container bg-white/70 dark:bg-slate-800/70 backdrop-blur-md rounded-2xl shadow-lg border border-white/20 dark:border-slate-700/50 p-2">
            <div class="flex gap-2 relative">
              <button
                v-if="siteConfigStore.messageEnabled"
                @click="switchTab('messages')"
                :class="[
                  'flex-1 px-4 py-3 rounded-xl font-bold text-sm transition-all duration-300 relative z-10',
                  activeTab === 'messages' 
                    ? 'text-white' 
                    : 'text-gray-600 dark:text-slate-400 hover:text-gray-900 dark:hover:text-white'
                ]"
              >
                TA的留言
              </button>

              <button
                @click="switchTab('blog')"
                :class="[
                  'flex-1 px-4 py-3 rounded-xl font-bold text-sm transition-all duration-300 relative z-10',
                  activeTab === 'blog' 
                    ? 'text-white' 
                    : 'text-gray-600 dark:text-slate-400 hover:text-gray-900 dark:hover:text-white'
                ]"
              >
                TA的博客
              </button>

              <div 
                v-if="siteConfigStore.messageEnabled"
                :class="[
                  'absolute top-2 bottom-2 rounded-xl bg-gradient-to-r from-indigo-500 to-purple-500 shadow-lg transition-all duration-300 ease-out',
                  activeTab === 'messages' ? 'left-2' : 'left-1/2 ml-1'
                ]"
                :style="{ width: 'calc(50% - 8px)' }"
              ></div>
            </div>
          </div>
        </div>

        <!-- 留言列表 -->
        <MessageGrid
          v-if="siteConfigStore.messageEnabled && activeTab === 'messages'"
          :items="messages"
          :loading="isLoading"
          :loading-count="4"
          :columns="3"
          @click="handleMessageClick"
          @like="handleLikeWithCheck"
          class="mb-6"
        >
          <template #empty>
            <el-empty 
              description="还没有发布过留言"
              :image-size="150"
              class="my-8"
            />
          </template>
        </MessageGrid>

        <!-- 博客内容 -->
        <div v-if="activeTab === 'blog'" class="mb-6">
          <!-- 博客子标签 -->
          <div class="flex gap-2 mb-4">
            <button
              @click="blogTab = 'articles'"
              :class="[
                'flex-1 px-4 py-2 rounded-xl font-semibold text-sm transition-all',
                blogTab === 'articles'
                  ? 'bg-indigo-500 text-white shadow-lg'
                  : 'bg-white dark:bg-slate-800 text-gray-600 dark:text-slate-400'
              ]"
            >
              文章
            </button>
            <button
              @click="blogTab = 'columns'"
              :class="[
                'flex-1 px-4 py-2 rounded-xl font-semibold text-sm transition-all',
                blogTab === 'columns'
                  ? 'bg-indigo-500 text-white shadow-lg'
                  : 'bg-white dark:bg-slate-800 text-gray-600 dark:text-slate-400'
              ]"
            >
              专栏
            </button>
          </div>

          <!-- 文章列表 -->
          <div v-if="blogTab === 'articles'" class="space-y-4">
            <div
              v-for="article in blogArticles"
              :key="article.id"
              class="bg-white dark:bg-slate-800 rounded-2xl shadow-lg overflow-hidden cursor-pointer hover:shadow-xl transition-all"
              @click="viewArticle(article.id)"
            >
              <div v-if="article.coverImage" class="relative h-40 overflow-hidden">
                <img :src="article.coverImage" :alt="article.title" class="w-full h-full object-cover" />
              </div>
              
              <div class="p-4">
                <div class="flex items-center justify-between mb-2">
                  <span class="px-2 py-1 bg-indigo-100 dark:bg-indigo-900/40 text-indigo-700 dark:text-indigo-300 text-xs font-semibold rounded">
                    {{ article.category }}
                  </span>
                  <span class="text-xs text-gray-400 dark:text-slate-500">
                    {{ formatDate(article.publishDate).split(' ')[0] }}
                  </span>
                </div>
                <h3 class="text-base font-bold text-gray-900 dark:text-white mb-2 line-clamp-2">
                  {{ article.title }}
                </h3>
                <p class="text-sm text-gray-600 dark:text-slate-400 mb-3 line-clamp-2">
                  {{ article.excerpt }}
                </p>
                <div class="flex items-center gap-3 text-xs text-gray-500 dark:text-slate-400">
                  <span>{{ formatBlogNumber(article.views) }} 阅读</span>
                  <span>{{ formatBlogNumber(article.likes) }} 点赞</span>
                  <span>{{ article.comments }} 评论</span>
                </div>
              </div>
            </div>

            <el-empty 
              v-if="blogArticles.length === 0"
              description="还没有发布过文章"
              :image-size="150"
              class="my-8"
            />
          </div>

          <!-- 专栏列表 -->
          <div v-if="blogTab === 'columns'" class="space-y-4">
            <BlogColumnCard
              v-for="column in blogColumns"
              :key="column.id"
              :column="column"
              :format-number="formatBlogNumber"
              @click="viewColumn(column.id)"
            />

            <el-empty 
              v-if="blogColumns.length === 0"
              description="还没有创建过专栏"
              :image-size="150"
              class="my-8"
            />
          </div>
        </div>

        <!-- 分页 -->
        <div v-if="siteConfigStore.messageEnabled && activeTab === 'messages' && !isLoading && messages.length > 0" class="mb-6">
          <PaginationControl
            :page="currentPage"
            :size="pageSize"
            :total="total"
            @change="handlePageChange"
          />
        </div>

        <div class="h-8"></div>
      </div>
    </div>

    <!-- ==================== PC端论坛式布局 ==================== -->
    <div class="hidden lg:flex max-w-[1200px] mx-auto px-4 py-6 gap-5">
      <!-- 左侧用户栏 -->
      <aside class="w-[280px] flex-shrink-0 space-y-4">
        <!-- 返回按钮 -->
        <button @click="goBack"
          class="w-full forum-panel px-4 py-2.5 text-sm font-medium text-gray-700 dark:text-slate-200 hover:bg-rose-50 dark:hover:bg-rose-900/10 transition-colors flex items-center justify-center gap-2">
          ← 返回
        </button>

        <!-- 用户信息卡 -->
        <div class="forum-panel">
          <div class="forum-panel-header">用户信息</div>
          <div class="p-5 text-center">
            <div class="mx-auto w-20 h-20 rounded-2xl overflow-hidden border-2 border-rose-200 dark:border-rose-700/50 shadow-md mb-3">
              <UserAvatar v-if="userInfo" :user="userInfo" :size="80" />
            </div>
            <h3 class="text-lg font-bold text-gray-900 dark:text-white">{{ userInfo?.nickname }}</h3>
            <p class="text-xs text-gray-500 dark:text-slate-400 mb-2">@{{ userInfo?.username }}</p>
            <p v-if="userInfo?.signature" class="text-xs text-gray-400 dark:text-slate-500 italic mb-3 px-2">「{{ userInfo.signature }}」</p>
            <p v-else class="text-xs text-gray-300 dark:text-slate-600 italic mb-3">这个人很懒什么都没写</p>
          </div>
        </div>

        <!-- 统计面板 -->
        <div class="forum-panel">
          <div class="forum-panel-header">数据统计</div>
          <div class="divide-y divide-gray-100 dark:divide-slate-700/50">
            <div v-if="siteConfigStore.messageEnabled" class="forum-stat-row cursor-default">
              <span class="flex-1 text-left">留言数</span>
              <span class="font-bold text-rose-600 dark:text-rose-400">{{ userStats.messageCount }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <span class="flex-1 text-left">文章数</span>
              <span class="font-bold text-green-600 dark:text-green-400">{{ userStats.articleCount }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <span class="flex-1 text-left">专栏数</span>
              <span class="font-bold text-purple-600 dark:text-purple-400">{{ userStats.columnCount }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <span class="flex-1 text-left">获赞数</span>
              <span class="font-bold text-rose-600 dark:text-rose-400">{{ userStats.likeCount }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <span class="flex-1 text-left">评论数</span>
              <span class="font-bold text-blue-600 dark:text-blue-400">{{ userStats.commentCount }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <span class="flex-1 text-left">粉丝</span>
              <span class="font-bold text-orange-600 dark:text-orange-400">{{ formatNumber(userStats.followerCount) }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <span class="flex-1 text-left">关注</span>
              <span class="font-bold text-cyan-600 dark:text-cyan-400">{{ formatNumber(userStats.followingCount) }}</span>
            </div>
          </div>
        </div>

        <!-- 好友操作 -->
        <div v-if="userStore.isLoggedIn" class="forum-panel">
          <div class="forum-panel-header">互动</div>
          <div class="p-3">
            <button v-if="isFriend" disabled
              class="w-full forum-action-btn text-gray-400 dark:text-slate-500 cursor-not-allowed">
              ☑ 已是好友
            </button>
            <button v-else-if="friendRequestSent" disabled
              class="w-full forum-action-btn text-gray-400 dark:text-slate-500 cursor-not-allowed">
              ⏳ 请求已发送
            </button>
            <button v-else @click="openFriendRequestModal"
              class="w-full forum-action-btn text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-900/10">
              ➕ 添加好友
            </button>
          </div>
        </div>
      </aside>

      <!-- 右侧内容区 -->
      <main class="flex-1 min-w-0 space-y-4">
        <!-- 标签页导航 -->
        <div class="forum-panel">
          <div class="forum-tabs">
            <button v-if="siteConfigStore.messageEnabled" @click="switchTab('messages')"
              :class="['forum-tab', activeTab === 'messages' ? 'forum-tab-active' : '']">
              TA的留言
            </button>
            <button @click="switchTab('blog')"
              :class="['forum-tab', activeTab === 'blog' ? 'forum-tab-active' : '']">
              TA的博客
            </button>
          </div>
        </div>

        <!-- ===== 留言内容 ===== -->
        <div v-if="siteConfigStore.messageEnabled && activeTab === 'messages'" class="forum-panel">
          <div class="forum-panel-header">留言列表</div>
          <div class="p-4">
            <MessageGrid
              :items="messages"
              :loading="isLoading"
              :loading-count="6"
              :columns="3"
              @click="handleMessageClick"
              @like="handleLikeWithCheck"
              class="mb-4"
            >
              <template #empty>
                <div class="text-center py-12 text-gray-400 dark:text-slate-500">
                  <p>还没有发布过留言</p>
                </div>
              </template>
            </MessageGrid>
            <PaginationControl
              v-if="!isLoading && messages.length > 0"
              :page="currentPage"
              :size="pageSize"
              :total="total"
              @change="handlePageChange"
            />
          </div>
        </div>

        <!-- ===== 博客内容 ===== -->
        <div v-if="activeTab === 'blog'" class="forum-panel">
          <div class="forum-panel-header flex items-center gap-3">
            <button @click="blogTab = 'articles'" :class="['forum-sub-tab', blogTab === 'articles' ? 'forum-sub-tab-active' : '']">
              文章 <span class="forum-badge">{{ blogArticles.length }}</span>
            </button>
            <button @click="blogTab = 'columns'" :class="['forum-sub-tab', blogTab === 'columns' ? 'forum-sub-tab-active' : '']">
              专栏 <span class="forum-badge">{{ blogColumns.length }}</span>
            </button>
          </div>

          <!-- 文章列表 - 论坛帖子风格 -->
          <div v-if="blogTab === 'articles'">
            <div class="forum-list-header">
              <span class="flex-1">标题</span>
              <span class="w-16 text-center">分类</span>
              <span class="w-14 text-center">阅读</span>
              <span class="w-14 text-center">点赞</span>
              <span class="w-14 text-center">评论</span>
              <span class="w-24 text-center">发布时间</span>
            </div>
            <div v-for="article in blogArticles" :key="article.id" @click="viewArticle(article.id)" class="forum-list-row group">
              <div class="flex-1 min-w-0 flex items-center gap-2">
                <img v-if="article.coverImage" :src="article.coverImage" class="w-8 h-8 rounded object-cover flex-shrink-0" />
                <div class="min-w-0">
                  <h4 class="text-sm font-medium text-gray-800 dark:text-slate-200 truncate group-hover:text-rose-600 dark:group-hover:text-rose-400 transition-colors">{{ article.title }}</h4>
                  <p class="text-xs text-gray-400 dark:text-slate-500 truncate">{{ article.excerpt }}</p>
                </div>
              </div>
              <span class="w-16 text-center"><span class="forum-tag">{{ article.category }}</span></span>
              <span class="w-14 text-center text-xs text-gray-500 dark:text-slate-400">{{ formatBlogNumber(article.views) }}</span>
              <span class="w-14 text-center text-xs text-gray-500 dark:text-slate-400">{{ formatBlogNumber(article.likes) }}</span>
              <span class="w-14 text-center text-xs text-gray-500 dark:text-slate-400">{{ article.comments }}</span>
              <span class="w-24 text-center text-xs text-gray-400 dark:text-slate-500">{{ formatDate(article.publishDate).split(' ')[0] }}</span>
            </div>
            <div v-if="blogArticles.length === 0" class="text-center py-12 text-gray-400 dark:text-slate-500">
              <p>还没有发布过文章</p>
            </div>
          </div>

          <!-- 专栏列表 -->
          <div v-if="blogTab === 'columns'" class="p-4">
            <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
              <BlogColumnCard v-for="column in blogColumns" :key="column.id" :column="column" :format-number="formatBlogNumber" @click="viewColumn(column.id)" />
            </div>
            <div v-if="blogColumns.length === 0" class="text-center py-12 text-gray-400 dark:text-slate-500">
              <p>还没有创建过专栏</p>
            </div>
          </div>
        </div>
      </main>
    </div>

    <!-- ===== 中等屏幕（md 到 lg）单列布局 ===== -->
    <div class="hidden md:block lg:hidden max-w-3xl mx-auto px-4 py-6 space-y-4">
      <!-- 返回按钮 -->
      <button @click="goBack"
        class="forum-panel w-full px-4 py-2.5 text-sm font-medium text-gray-700 dark:text-slate-200 hover:bg-rose-50 dark:hover:bg-rose-900/10 transition-colors flex items-center justify-center gap-2">
        ← 返回
      </button>

      <!-- 用户信息面板 -->
      <div class="forum-panel">
        <div class="forum-panel-header">用户信息</div>
        <div class="p-4 flex items-center gap-4">
          <div class="w-16 h-16 rounded-2xl overflow-hidden border-2 border-rose-200 dark:border-rose-800/50 flex-shrink-0">
            <UserAvatar v-if="userInfo" :user="userInfo" :size="64" />
          </div>
          <div class="flex-1 min-w-0">
            <h3 class="text-lg font-bold text-gray-900 dark:text-white truncate">{{ userInfo?.nickname }}</h3>
            <p class="text-xs text-gray-500 dark:text-slate-400">@{{ userInfo?.username }}</p>
            <p v-if="userInfo?.signature" class="text-xs text-gray-400 dark:text-slate-500 italic mt-0.5 truncate">「{{ userInfo.signature }}」</p>
          </div>
          <div class="flex items-center gap-4 flex-shrink-0">
            <div v-if="siteConfigStore.messageEnabled" class="text-center">
              <div class="text-base font-bold text-rose-600 dark:text-rose-400">{{ userStats.messageCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">留言</div>
            </div>
            <div class="text-center">
              <div class="text-base font-bold text-green-600 dark:text-green-400">{{ userStats.articleCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">文章</div>
            </div>
            <div class="text-center">
              <div class="text-base font-bold text-rose-600 dark:text-rose-400">{{ userStats.likeCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">获赞</div>
            </div>
          </div>
          <!-- 好友按钮 -->
          <div v-if="userStore.isLoggedIn" class="flex-shrink-0">
            <button v-if="isFriend" disabled class="forum-btn-sm text-gray-400 dark:text-slate-500 border-gray-200 dark:border-slate-600 cursor-not-allowed">已是好友</button>
            <button v-else-if="friendRequestSent" disabled class="forum-btn-sm text-gray-400 dark:text-slate-500 border-gray-200 dark:border-slate-600 cursor-not-allowed">已发送</button>
            <button v-else @click="openFriendRequestModal" class="forum-btn-sm text-rose-600 dark:text-rose-400 border-rose-200 dark:border-rose-800/50 hover:bg-rose-50 dark:hover:bg-rose-900/20">添加好友</button>
          </div>
        </div>
      </div>

      <!-- 标签导航 -->
      <div class="forum-panel">
        <div class="forum-tabs">
          <button v-if="siteConfigStore.messageEnabled" @click="switchTab('messages')" :class="['forum-tab', activeTab === 'messages' ? 'forum-tab-active' : '']">TA的留言</button>
          <button @click="switchTab('blog')" :class="['forum-tab', activeTab === 'blog' ? 'forum-tab-active' : '']">TA的博客</button>
        </div>
      </div>

      <!-- 留言 -->
      <div v-if="siteConfigStore.messageEnabled && activeTab === 'messages'" class="forum-panel">
        <div class="forum-panel-header">留言列表</div>
        <div class="p-4">
          <MessageGrid :items="messages" :loading="isLoading" :loading-count="6" :columns="3"
            @click="handleMessageClick" @like="handleLikeWithCheck" class="mb-4">
            <template #empty>
              <div class="text-center py-10 text-gray-400 dark:text-slate-500 text-sm">还没有发布过留言</div>
            </template>
          </MessageGrid>
          <PaginationControl v-if="!isLoading && messages.length > 0" :page="currentPage" :size="pageSize" :total="total" @change="handlePageChange" />
        </div>
      </div>

      <!-- 博客 -->
      <div v-if="activeTab === 'blog'" class="forum-panel">
        <div class="forum-panel-header flex items-center gap-3">
          <button @click="blogTab = 'articles'" :class="['forum-sub-tab', blogTab === 'articles' ? 'forum-sub-tab-active' : '']">
            文章 <span class="forum-badge">{{ blogArticles.length }}</span>
          </button>
          <button @click="blogTab = 'columns'" :class="['forum-sub-tab', blogTab === 'columns' ? 'forum-sub-tab-active' : '']">
            专栏 <span class="forum-badge">{{ blogColumns.length }}</span>
          </button>
        </div>
        <div class="p-4">
          <div v-if="blogTab === 'articles'">
            <div v-for="article in blogArticles" :key="article.id" @click="viewArticle(article.id)" class="forum-post-row">
              <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2 mb-1">
                  <span class="forum-tag">{{ article.category }}</span>
                  <h4 class="text-sm font-semibold text-gray-900 dark:text-white truncate">{{ article.title }}</h4>
                </div>
                <p class="text-xs text-gray-500 dark:text-slate-400 line-clamp-1">{{ article.excerpt }}</p>
              </div>
              <div class="flex items-center gap-3 text-xs text-gray-400 dark:text-slate-500 flex-shrink-0 ml-3">
                <span>{{ formatBlogNumber(article.views) }} 阅读</span>
                <span>{{ formatBlogNumber(article.likes) }} 点赞</span>
                <span>{{ formatDate(article.publishDate).split(' ')[0] }}</span>
              </div>
            </div>
            <div v-if="blogArticles.length === 0" class="text-center py-10 text-gray-400 dark:text-slate-500 text-sm">还没有发布过文章</div>
          </div>
          <div v-if="blogTab === 'columns'" class="grid grid-cols-2 gap-4">
            <BlogColumnCard v-for="column in blogColumns" :key="column.id" :column="column" :format-number="formatBlogNumber" @click="viewColumn(column.id)" />
            <div v-if="blogColumns.length === 0" class="col-span-full text-center py-10 text-gray-400 dark:text-slate-500 text-sm">还没有创建过专栏</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 弹窗 -->
    <MessageDetailModal 
      v-if="activeMessage" 
      :message="activeMessage"
      @close="activeMessage = null"
      @like="handleLikeWithCheck(activeMessage.id)"
      @refresh="handleRefreshMessage"
      @commentAdded="handleCommentAdded"
    />

    <SendFriendRequestModal
      :show="showFriendRequestModal"
      :to-user="userInfo"
      @close="showFriendRequestModal = false"
      @send="handleSendFriendRequest"
    />
  </div>
</template>

<style scoped>
@keyframes slide-up {
  from { opacity: 0; transform: translateY(30px); }
  to { opacity: 1; transform: translateY(0); }
}
.animate-slide-up {
  opacity: 0;
  animation: slide-up 0.6s cubic-bezier(0.34, 1.56, 0.64, 1) forwards;
}
.tabs-container { position: relative; }
</style>
