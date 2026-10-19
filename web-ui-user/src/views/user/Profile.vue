<script setup lang="ts">
import { ref, onMounted, watch, computed } from 'vue';
import { useRouter } from 'vue-router';
import {
  Edit, Key, LogOut, Heart, FileText, BookOpen, Library, Plus, Link,
  Settings, Eye, MessageSquare, Bookmark, Calendar, ChevronRight, Award, Clock, Users, Search
} from 'lucide-vue-next';
import { useUserStore } from '@/stores/user';
import { useSiteConfigStore } from '@/stores/siteConfig';
import { usePermission } from '@/composables/usePermission';
import { useToast } from '@/composables/useToast';
import { useConfirm } from '@/composables/useConfirm';
import ChangePasswordModal from '@/components/modals/ChangePasswordModal.vue';
import EditProfileModal from '@/components/modals/EditProfileModal.vue';
import AccountBinding from '@/components/modals/AccountBinding.vue';
import MessageDetailModal from '@/components/modals/MessageDetailModal.vue';
import PublishArticleModal from '@/components/modals/PublishArticleModal.vue';
import CreateColumnModal from '@/components/modals/CreateColumnModal.vue';
import PaginationControl from '@/components/common/PaginationControl.vue';
import MessageGrid from '@/views/message/components/MessageGrid.vue';
import BlogArticleCard from '@/views/user/components/BlogArticleCard.vue';
import BlogColumnCard from '@/views/user/components/BlogColumnCard.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import { useUserProfile } from '@/composables/useUserProfile';
import { useUserBlog } from '@/composables/useUserBlog';
import { useUserMessages } from '@/composables/useUserMessages';
import { getSubscribedColumns, unsubscribeColumn, type PersonalColumnVO } from '@/api/content/column';
import { extractApiData, isApiSuccess } from '@/utils/api-helper';

const router = useRouter();
const userStore = useUserStore();
const siteConfigStore = useSiteConfigStore();
const { hasPermission } = usePermission();
const toast = useToast();
const { confirm } = useConfirm();

const { userStats, fetchUserStats, formatNumber } = useUserProfile();
const userId = computed(() => userStore.userInfo?.id || 0);
const {
  blogArticles, blogColumns, articleCategories,
  loadArticleCategories, loadUserArticles, loadUserColumns,
  getCategoryByName, formatDate, formatNumber: formatBlogNumber
} = useUserBlog(userId);

const {
  messages, isLoading, currentPage, pageSize, total,
  deletingMessageId, activeMessage,
  fetchMessages, handleLike, handleDelete, handleMessageClick,
  handleRefreshMessage, handleCommentAdded, changePage
} = useUserMessages();

// 弹窗状态
const showEditDialog = ref(false);
const showPasswordDialog = ref(false);
const showPublishArticleModal = ref(false);
const showCreateColumnModal = ref(false);

// 标签页
const activeTab = ref<'messages' | 'blog' | 'binding' | 'settings'>('messages');
const messagesTab = ref<'posts' | 'likes'>('posts');
const blogTab = ref<'articles' | 'columns' | 'subscribed'>('articles');
const isBindingTab = computed(() => activeTab.value === 'binding');
const isSettingsTab = computed(() => activeTab.value === 'settings');

// 订阅的专栏
const subscribedColumns = ref<PersonalColumnVO[]>([]);
const loadingSubscribed = ref(false);
const subscribedSearch = ref('');

const filteredSubscribedColumns = computed(() => {
  if (!subscribedSearch.value.trim()) return subscribedColumns.value;
  const kw = subscribedSearch.value.trim().toLowerCase();
  return subscribedColumns.value.filter(
    col => col.name.toLowerCase().includes(kw) || col.authorName?.toLowerCase().includes(kw) || col.description?.toLowerCase().includes(kw)
  );
});

const loadSubscribedColumns = async () => {
  loadingSubscribed.value = true;
  try {
    const res = await getSubscribedColumns();
    if (isApiSuccess(res)) {
      subscribedColumns.value = extractApiData(res) as PersonalColumnVO[];
    }
  } catch (error) {
    console.error('加载订阅专栏失败:', error);
  } finally {
    loadingSubscribed.value = false;
  }
};

const handleUnsubscribe = async (columnId: number) => {
  const col = subscribedColumns.value.find(c => c.id === columnId);
  const confirmed = await confirm({
    title: '取消订阅',
    message: `确定要取消订阅「${col?.name || '该专栏'}」吗？`,
    type: 'warning',
    confirmButtonText: '取消订阅',
    cancelButtonText: '再想想'
  });
  if (!confirmed) return;

  try {
    await unsubscribeColumn(columnId);
    subscribedColumns.value = subscribedColumns.value.filter(c => c.id !== columnId);
    toast.success('已取消订阅');
  } catch (error: unknown) {
    // request.ts 已统一处理错误提示
  }
};

const tabs = computed(() => [
  ...(siteConfigStore.messageEnabled ? [{ key: 'messages', label: '我的留言', icon: FileText }] : []),
  { key: 'blog', label: '我的博客', icon: BookOpen },
  { key: 'binding', label: '账号绑定', icon: Link },
  { key: 'settings', label: '账号设置', icon: Settings },
]);
const activeTabMeta = computed(() => tabs.value.find(tab => tab.key === activeTab.value));

const handleLogout = () => {
  userStore.logout();
  toast.success('已退出登录');
  router.push('/login');
};

const handlePasswordChangeSuccess = () => {
  setTimeout(() => { userStore.logout(); router.push('/login'); }, 1500);
};

const handleProfileUpdateSuccess = () => { fetchUserStats(); };

const switchTab = (tab: 'messages' | 'blog' | 'binding' | 'settings') => {
  if (tab === 'messages' && !siteConfigStore.messageEnabled) {
    activeTab.value = 'blog';
    return;
  }
  activeTab.value = tab;
  if (tab === 'messages') { currentPage.value = 1; loadMessages(); }
  if (tab === 'blog' && blogTab.value === 'subscribed') { loadSubscribedColumns(); }
};

const handleStatClick = (type: string) => {
  if ((type === 'posts' || type === 'likes') && !siteConfigStore.messageEnabled) {
    return;
  }
  if (type === 'posts') { switchTab('messages'); messagesTab.value = 'posts'; }
  else if (type === 'likes') { switchTab('messages'); messagesTab.value = 'likes'; }
  else if (type === 'articles') { switchTab('blog'); blogTab.value = 'articles'; }
  else if (type === 'columns') { switchTab('blog'); blogTab.value = 'columns'; }
};

const loadMessages = () => {
  if (!siteConfigStore.messageEnabled) {
    return;
  }
  fetchMessages(messagesTab.value === 'posts' ? 'myPosts' : 'myLikes');
};

const handleLikeWithView = (id: number) => { handleLike(id, messagesTab.value === 'likes'); };
const handleDeleteWithCallback = (id: number) => { handleDelete(id, () => { fetchUserStats(); }); };

const handlePageChange = (page: number) => {
  changePage(page); loadMessages();
  window.scrollTo({ top: 0, behavior: 'smooth' });
};

const viewArticle = (articleId: number) => { router.push(`/blog/article/${articleId}`); };

const publishNewArticle = () => {
  if (!hasPermission('article:publish')) { toast.warning('你没有发布文章的权限'); return; }
  showPublishArticleModal.value = true;
};

const handleArticlePublishSuccess = () => { loadUserArticles(); fetchUserStats(); };

const viewColumn = (columnId: number) => { router.push(`/blog/column/${columnId}`); };

const createNewColumn = () => {
  if (!hasPermission('column:create')) { toast.warning('你的角色暂无创建专栏权限'); return; }
  showCreateColumnModal.value = true;
};

const handleColumnCreateSuccess = () => { loadUserColumns(); fetchUserStats(); };

watch(messagesTab, () => { currentPage.value = 1; loadMessages(); });
watch(blogTab, (val) => { if (val === 'subscribed') loadSubscribedColumns(); });
watch(() => siteConfigStore.messageEnabled, (enabled) => {
  if (!enabled && activeTab.value === 'messages') {
    activeTab.value = 'blog';
  }
});

onMounted(async () => {
  if (userStore.isLoggedIn && (!userStore.userInfo || !userStore.userInfo.id)) {
    try {
      await userStore.fetchCurrentUser();
    } catch (e) { console.error('获取用户信息失败:', e); }
  }
  fetchUserStats(); loadMessages(); loadArticleCategories(); loadUserArticles(); loadUserColumns(); loadSubscribedColumns();
});
</script>

<template>
  <div class="profile-page min-h-screen">

    <!-- ==================== 手机端布局 ==================== -->
    <div class="lg:hidden">
      <!-- 手机端用户卡片 -->
      <div class="forum-panel mx-3 mt-3 mb-3">
        <div class="forum-panel-header">个人信息</div>
        <div class="p-4">
          <div class="flex items-center gap-3 mb-3">
            <div class="w-14 h-14 rounded-2xl overflow-hidden border-2 border-rose-200 dark:border-rose-800/50 flex-shrink-0 shadow-sm">
              <UserAvatar v-if="userStore.userInfo" :user="userStore.userInfo" :size="56" />
            </div>
            <div class="flex-1 min-w-0">
              <h3 class="text-base font-bold text-gray-900 dark:text-white truncate">{{ userStore.userInfo?.nickname }}</h3>
              <p class="text-xs text-gray-500 dark:text-slate-400">@{{ userStore.userInfo?.username }}</p>
            </div>
            <button @click="showEditDialog = true" class="forum-btn-sm text-rose-600 dark:text-rose-400 border-rose-200 dark:border-rose-800/50 hover:bg-rose-50 dark:hover:bg-rose-900/20">
              <Edit class="w-3.5 h-3.5" />
            </button>
          </div>
          <p v-if="userStore.userInfo?.signature" class="text-xs text-gray-500 dark:text-slate-400 italic mb-3 px-1">「{{ userStore.userInfo.signature }}」</p>
          <!-- 统计 -->
          <div :class="['grid gap-1 text-center', siteConfigStore.messageEnabled ? 'grid-cols-4' : 'grid-cols-2']">
            <button v-if="siteConfigStore.messageEnabled" @click="handleStatClick('posts')" class="forum-stat-cell">
              <div class="text-sm font-bold text-rose-600 dark:text-rose-400">{{ userStats.messageCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">留言</div>
            </button>
            <button @click="handleStatClick('articles')" class="forum-stat-cell">
              <div class="text-sm font-bold text-green-600 dark:text-green-400">{{ userStats.articleCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">文章</div>
            </button>
            <button v-if="siteConfigStore.messageEnabled" @click="handleStatClick('likes')" class="forum-stat-cell">
              <div class="text-sm font-bold text-rose-600 dark:text-rose-400">{{ userStats.likeCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">点赞</div>
            </button>
            <div class="forum-stat-cell">
              <div class="text-sm font-bold text-amber-600 dark:text-amber-400">{{ userStats.commentCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">评论</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 手机端标签导航 -->
      <div class="sticky top-[calc(var(--site-header-height,4rem)+8px)] z-20 px-3 pb-2 rounded-2xl bg-white/60 dark:bg-slate-900/55 backdrop-blur-xl border border-white/70 dark:border-slate-700/35 shadow-[0_18px_50px_-36px_rgba(15,23,42,0.42)]">
        <div class="forum-tabs overflow-x-auto scrollbar-hide">
          <button
            v-for="tab in tabs" :key="tab.key"
            @click="switchTab(tab.key as any)"
            :class="['forum-tab whitespace-nowrap', activeTab === tab.key ? 'forum-tab-active' : '']"
          >
            <component :is="tab.icon" class="w-3.5 h-3.5" />
            {{ tab.label }}
          </button>
        </div>
      </div>

      <!-- 手机端内容区域 -->
      <div class="px-3 pb-6">
        <Transition name="tab-slide" mode="out-in">
        <!-- 留言 -->
        <div v-if="activeTab === 'messages' && siteConfigStore.messageEnabled" key="messages">
          <div class="forum-panel">
            <div class="forum-panel-header flex items-center justify-between">
              <span>{{ messagesTab === 'posts' ? '我的发布' : '我的点赞' }}</span>
              <div class="flex gap-1">
                <button @click="messagesTab = 'posts'" :class="['forum-btn-xs', messagesTab === 'posts' ? 'forum-btn-xs-active' : '']">发布</button>
                <button @click="messagesTab = 'likes'" :class="['forum-btn-xs', messagesTab === 'likes' ? 'forum-btn-xs-active' : '']">点赞</button>
              </div>
            </div>
            <div class="p-3">
              <MessageGrid :items="messages" :loading="isLoading" :loading-count="4" :deleting-message-id="deletingMessageId" :columns="3"
                @click="handleMessageClick" @like="handleLikeWithView" @delete="handleDeleteWithCallback">
                <template #empty>
                  <div class="text-center py-8 text-gray-400 dark:text-slate-500 text-sm">
                    {{ messagesTab === 'posts' ? '还没有发布过留言' : '还没有点赞过留言' }}
                  </div>
                </template>
              </MessageGrid>
              <PaginationControl v-if="!isLoading && messages.length > 0" :page="currentPage" :size="pageSize" :total="total" @change="handlePageChange" class="mt-4" />
            </div>
          </div>
        </div>

        <!-- 博客 -->
        <div v-else-if="activeTab === 'blog'" key="blog">
          <div class="forum-panel">
            <div class="forum-panel-header flex items-center justify-between">
              <div class="flex items-center gap-2">
                <span>{{ blogTab === 'articles' ? '我的文章' : blogTab === 'columns' ? '我的专栏' : '我的订阅' }}</span>
                <div class="flex gap-1 ml-2">
                  <button @click="blogTab = 'articles'" :class="['forum-btn-xs', blogTab === 'articles' ? 'forum-btn-xs-active' : '']">文章</button>
                  <button @click="blogTab = 'columns'" :class="['forum-btn-xs', blogTab === 'columns' ? 'forum-btn-xs-active' : '']">专栏</button>
                  <button @click="blogTab = 'subscribed'" :class="['forum-btn-xs', blogTab === 'subscribed' ? 'forum-btn-xs-active' : '']">订阅</button>
                </div>
              </div>
              <button v-if="blogTab === 'articles' && hasPermission('article:publish')" @click="publishNewArticle"
                class="forum-btn-sm text-rose-600 dark:text-rose-400 border-rose-200 dark:border-rose-800/50 hover:bg-rose-50 dark:hover:bg-rose-900/20">
                <Plus class="w-3 h-3" /> 发布
              </button>
              <button v-if="blogTab === 'columns' && hasPermission('column:create')" @click="createNewColumn"
                class="forum-btn-sm text-purple-600 dark:text-purple-400 border-purple-200 dark:border-purple-800 hover:bg-purple-50 dark:hover:bg-purple-900/30">
                <Plus class="w-3 h-3" /> 创建
              </button>
            </div>
            <div class="p-3">
              <!-- 文章列表 -->
              <div v-if="blogTab === 'articles'">
                <div v-for="article in blogArticles" :key="article.id" @click="viewArticle(article.id)"
                  class="forum-post-row">
                  <div class="flex-1 min-w-0">
                    <div class="flex items-center gap-2 mb-1">
                      <span class="forum-tag">{{ article.category }}</span>
                      <h4 class="text-sm font-semibold text-gray-900 dark:text-white truncate">{{ article.title }}</h4>
                    </div>
                    <p class="text-xs text-gray-500 dark:text-slate-400 line-clamp-1">{{ article.excerpt }}</p>
                  </div>
                  <div class="flex items-center gap-3 text-[11px] text-gray-400 dark:text-slate-500 flex-shrink-0 ml-3">
                    <span class="flex items-center gap-0.5"><Eye class="w-3 h-3" />{{ formatBlogNumber(article.views) }}</span>
                    <span class="flex items-center gap-0.5"><Heart class="w-3 h-3" />{{ formatBlogNumber(article.likes) }}</span>
                  </div>
                </div>
                <div v-if="blogArticles.length === 0" class="text-center py-8 text-gray-400 dark:text-slate-500 text-sm">还没有发布过文章</div>
              </div>
              <!-- 专栏列表 -->
              <div v-if="blogTab === 'columns'" class="space-y-3">
                <BlogColumnCard v-for="column in blogColumns" :key="column.id" :column="column" :format-number="formatBlogNumber" @click="viewColumn(column.id)" />
                <div v-if="blogColumns.length === 0" class="text-center py-8 text-gray-400 dark:text-slate-500 text-sm">还没有创建过专栏</div>
              </div>
              <!-- 订阅的专栏 -->
              <div v-if="blogTab === 'subscribed'">
                <div v-if="loadingSubscribed" class="text-center py-8 text-gray-400 dark:text-slate-500 text-sm">加载中...</div>
                <div v-else-if="subscribedColumns.length > 0">
                  <!-- 搜索 -->
                  <div v-if="subscribedColumns.length > 3" class="mb-3">
                    <div class="relative">
                      <Search class="absolute left-2.5 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-gray-400 dark:text-slate-500" />
                      <input v-model="subscribedSearch" type="text" placeholder="搜索订阅的专栏..."
                        class="w-full pl-8 pr-3 py-1.5 text-xs bg-gray-50 dark:bg-slate-700/50 border border-gray-200 dark:border-slate-600 rounded-xl text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-rose-500/20 focus:border-rose-300 dark:focus:border-rose-500 transition-all" />
                    </div>
                  </div>
                  <div class="space-y-2">
                    <div v-for="col in filteredSubscribedColumns" :key="col.id" @click="router.push(`/blog/column/${col.id}`)"
                      class="flex items-start gap-3 p-3 rounded-xl border border-rose-100/50 dark:border-slate-700/50 hover:bg-rose-50/60 dark:hover:bg-rose-900/10 cursor-pointer transition-colors">
                      <div class="w-14 h-14 rounded-xl overflow-hidden bg-rose-100 dark:bg-rose-900/30 flex-shrink-0">
                        <img v-if="col.cover" :src="col.cover" class="w-full h-full object-cover" />
                        <div v-else class="w-full h-full flex items-center justify-center"><Library class="w-6 h-6 text-rose-400" /></div>
                      </div>
                      <div class="flex-1 min-w-0">
                        <h4 class="text-sm font-semibold text-gray-900 dark:text-white truncate">{{ col.name }}</h4>
                        <p v-if="col.description" class="text-[11px] text-gray-400 dark:text-slate-500 line-clamp-1 mt-0.5">{{ col.description }}</p>
                        <div class="flex items-center gap-3 mt-1 text-[11px] text-gray-400 dark:text-slate-500">
                          <span>{{ col.authorName }}</span>
                          <span class="flex items-center gap-0.5"><BookOpen class="w-3 h-3" />{{ col.articleCount }}</span>
                          <span class="flex items-center gap-0.5"><Users class="w-3 h-3" />{{ col.subscriberCount }}</span>
                        </div>
                      </div>
                      <button @click.stop="handleUnsubscribe(col.id)"
                        class="forum-btn-xs text-rose-500 dark:text-rose-400 hover:bg-rose-100 dark:hover:bg-rose-900/20 flex-shrink-0 mt-1">取消订阅</button>
                    </div>
                  </div>
                  <div v-if="filteredSubscribedColumns.length === 0 && subscribedSearch" class="text-center py-6 text-gray-400 dark:text-slate-500 text-xs">没有找到匹配的专栏</div>
                </div>
                <div v-else class="text-center py-8 text-gray-400 dark:text-slate-500 text-sm">
                  <Bookmark class="w-8 h-8 mx-auto mb-2 opacity-30" />
                  <p>还没有订阅任何专栏</p>
                  <button @click="router.push('/blog/columns')" class="mt-2 forum-btn-primary text-[11px]">去发现专栏</button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 账号绑定 -->
        <div v-else-if="isBindingTab" key="binding" class="forum-panel">
          <div class="forum-panel-header">第三方账号绑定</div>
          <div class="p-4"><AccountBinding /></div>
        </div>

        <!-- 账号设置 -->
        <div v-else-if="isSettingsTab" key="settings" class="forum-panel">
          <div class="forum-panel-header">账号设置</div>
          <div class="divide-y divide-gray-100 dark:divide-slate-700">
            <button @click="showEditDialog = true" class="forum-setting-row">
              <Edit class="w-4 h-4 text-rose-500" /><span>编辑资料</span><ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600 ml-auto" />
            </button>
            <button @click="showPasswordDialog = true" class="forum-setting-row">
              <Key class="w-4 h-4 text-amber-500" /><span>修改密码</span><ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600 ml-auto" />
            </button>
            <button @click="handleLogout" class="forum-setting-row text-red-500 dark:text-red-400">
              <LogOut class="w-4 h-4" /><span>退出登录</span><ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600 ml-auto" />
            </button>
          </div>
        </div>
        </Transition>
      </div>
    </div>

    <!-- ==================== PC端工作台布局 ==================== -->
    <div class="hidden lg:grid profile-desktop-shell">

      <!-- 左侧用户栏 -->
      <aside class="profile-sidebar space-y-4">
        <!-- 用户信息卡 -->
        <div class="forum-panel">
          <div class="forum-panel-header">个人信息</div>
          <div class="p-5 text-center">
            <!-- 头像 -->
            <div class="mx-auto w-20 h-20 rounded-2xl overflow-hidden border-2 border-rose-200 dark:border-rose-700/50 shadow-md mb-3">
              <UserAvatar v-if="userStore.userInfo" :user="userStore.userInfo" :size="80" />
            </div>
            <h3 class="text-lg font-bold text-gray-900 dark:text-white">{{ userStore.userInfo?.nickname }}</h3>
            <p class="text-xs text-gray-500 dark:text-slate-400 mb-2">@{{ userStore.userInfo?.username }}</p>
            <p v-if="userStore.userInfo?.signature" class="text-xs text-gray-400 dark:text-slate-500 italic mb-3 px-2">「{{ userStore.userInfo.signature }}」</p>
            <p v-else class="text-xs text-gray-300 dark:text-slate-600 italic mb-3">这个人很懒什么都没写</p>

            <button @click="showEditDialog = true"
              class="w-full py-1.5 text-xs font-medium text-rose-600 dark:text-rose-400 border border-rose-200 dark:border-rose-800/50 rounded-xl hover:bg-rose-50 dark:hover:bg-rose-900/20 transition-colors">
              编辑资料
            </button>
          </div>
        </div>

        <!-- 统计面板 -->
        <div class="forum-panel">
          <div class="forum-panel-header">数据统计</div>
          <div class="divide-y divide-gray-100 dark:divide-slate-700/50">
            <button v-if="siteConfigStore.messageEnabled" @click="handleStatClick('posts')" class="forum-stat-row">
              <FileText class="w-4 h-4 text-rose-500" />
              <span class="flex-1 text-left">留言数</span>
              <span class="font-bold text-rose-600 dark:text-rose-400">{{ userStats.messageCount }}</span>
            </button>
            <button @click="handleStatClick('articles')" class="forum-stat-row">
              <BookOpen class="w-4 h-4 text-green-500" />
              <span class="flex-1 text-left">文章数</span>
              <span class="font-bold text-green-600 dark:text-green-400">{{ userStats.articleCount }}</span>
            </button>
            <button @click="handleStatClick('columns')" class="forum-stat-row">
              <Library class="w-4 h-4 text-purple-500" />
              <span class="flex-1 text-left">专栏数</span>
              <span class="font-bold text-purple-600 dark:text-purple-400">{{ userStats.columnCount }}</span>
            </button>
            <button v-if="siteConfigStore.messageEnabled" @click="handleStatClick('likes')" class="forum-stat-row">
              <Heart class="w-4 h-4 text-rose-500" />
              <span class="flex-1 text-left">获赞数</span>
              <span class="font-bold text-rose-600 dark:text-rose-400">{{ userStats.likeCount }}</span>
            </button>
            <div class="forum-stat-row cursor-default">
              <MessageSquare class="w-4 h-4 text-blue-500" />
              <span class="flex-1 text-left">评论数</span>
              <span class="font-bold text-blue-600 dark:text-blue-400">{{ userStats.commentCount }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <Users class="w-4 h-4 text-orange-500" />
              <span class="flex-1 text-left">粉丝</span>
              <span class="font-bold text-orange-600 dark:text-orange-400">{{ formatNumber(userStats.followerCount) }}</span>
            </div>
            <div class="forum-stat-row cursor-default">
              <Award class="w-4 h-4 text-cyan-500" />
              <span class="flex-1 text-left">关注</span>
              <span class="font-bold text-cyan-600 dark:text-cyan-400">{{ formatNumber(userStats.followingCount) }}</span>
            </div>
          </div>
        </div>

        <!-- 快捷操作 -->
        <div class="forum-panel">
          <div class="forum-panel-header">快捷操作</div>
          <div class="p-3 space-y-1.5">
            <button @click="showPasswordDialog = true" class="forum-action-btn">
              <Key class="w-4 h-4 text-amber-500" /> 修改密码
            </button>
            <button @click="handleLogout" class="forum-action-btn text-red-500 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-900/10">
              <LogOut class="w-4 h-4" /> 退出登录
            </button>
          </div>
        </div>
      </aside>

      <!-- 右侧内容区 -->
      <main class="profile-main min-w-0 space-y-4">
        <section class="profile-workspace-hero">
          <div class="min-w-0">
            <p class="profile-workspace-kicker">个人中心</p>
            <h1>{{ activeTabMeta?.label || '个人中心' }}</h1>
            <div class="profile-workspace-meta">
              <span>{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</span>
              <span v-if="activeTab === 'messages' && siteConfigStore.messageEnabled">{{ messagesTab === 'posts' ? '我的发布' : '我的点赞' }}</span>
              <span v-if="activeTab === 'blog'">{{ blogTab === 'articles' ? '文章' : blogTab === 'columns' ? '专栏' : '订阅' }}</span>
            </div>
          </div>
          <div class="profile-workspace-actions">
            <button
              v-if="activeTab === 'blog' && blogTab === 'articles'"
              @click="publishNewArticle"
              :disabled="!hasPermission('article:publish')"
              class="profile-hero-action"
            >
              <Plus class="w-4 h-4" />
              <span>发布文章</span>
            </button>
            <button
              v-if="activeTab === 'blog' && blogTab === 'columns'"
              @click="createNewColumn"
              :disabled="!hasPermission('column:create')"
              class="profile-hero-action"
            >
              <Plus class="w-4 h-4" />
              <span>创建专栏</span>
            </button>
          </div>
        </section>

        <!-- 标签页导航 -->
        <div class="forum-panel">
          <div class="forum-tabs">
            <button v-for="tab in tabs" :key="tab.key" @click="switchTab(tab.key as any)"
              :class="['forum-tab', activeTab === tab.key ? 'forum-tab-active' : '']">
              <component :is="tab.icon" class="w-4 h-4" />
              {{ tab.label }}
            </button>
          </div>
        </div>

        <Transition name="tab-slide" mode="out-in">
        <!-- ===== 留言内容 ===== -->
        <div v-if="activeTab === 'messages' && siteConfigStore.messageEnabled" key="messages" class="forum-panel">
          <div class="forum-panel-header flex items-center justify-between">
            <div class="flex items-center gap-3">
              <button @click="messagesTab = 'posts'"
                :class="['forum-sub-tab', messagesTab === 'posts' ? 'forum-sub-tab-active' : '']">
                <FileText class="w-4 h-4" /> 我的发布
                <span class="forum-badge">{{ userStats.messageCount }}</span>
              </button>
              <button @click="messagesTab = 'likes'"
                :class="['forum-sub-tab', messagesTab === 'likes' ? 'forum-sub-tab-active' : '']">
                <Heart class="w-4 h-4" /> 我的点赞
              </button>
            </div>
          </div>
          <div class="p-4">
            <MessageGrid :items="messages" :loading="isLoading" :loading-count="6" :deleting-message-id="deletingMessageId" :columns="3"
              @click="handleMessageClick" @like="handleLikeWithView" @delete="handleDeleteWithCallback" class="mb-4">
              <template #empty>
                <div class="text-center py-12 text-gray-400 dark:text-slate-500">
                  <FileText class="w-10 h-10 mx-auto mb-3 opacity-30" />
                  <p>{{ messagesTab === 'posts' ? '还没有发布过留言' : '还没有点赞过留言' }}</p>
                </div>
              </template>
            </MessageGrid>
            <PaginationControl v-if="!isLoading && messages.length > 0" :page="currentPage" :size="pageSize" :total="total" @change="handlePageChange" />
          </div>
        </div>

        <!-- ===== 博客内容 ===== -->
        <div v-else-if="activeTab === 'blog'" key="blog" class="forum-panel">
          <div class="forum-panel-header flex items-center justify-between">
            <div class="flex items-center gap-3">
              <button @click="blogTab = 'articles'" :class="['forum-sub-tab', blogTab === 'articles' ? 'forum-sub-tab-active' : '']">
                <BookOpen class="w-4 h-4" /> 文章 <span class="forum-badge">{{ blogArticles.length }}</span>
              </button>
              <button @click="blogTab = 'columns'" :class="['forum-sub-tab', blogTab === 'columns' ? 'forum-sub-tab-active' : '']">
                <Library class="w-4 h-4" /> 专栏 <span class="forum-badge">{{ blogColumns.length }}</span>
              </button>
              <button @click="blogTab = 'subscribed'" :class="['forum-sub-tab', blogTab === 'subscribed' ? 'forum-sub-tab-active' : '']">
                <Bookmark class="w-4 h-4" /> 订阅 <span class="forum-badge">{{ subscribedColumns.length }}</span>
              </button>
            </div>
            <div>
              <el-tooltip v-if="blogTab === 'articles'" :content="!hasPermission('article:publish') ? '你的角色暂无发布文章权限' : ''" :disabled="hasPermission('article:publish')" placement="left">
                <button @click="publishNewArticle" :disabled="!hasPermission('article:publish')"
                  :class="['forum-btn-primary', !hasPermission('article:publish') ? 'opacity-50 cursor-not-allowed' : '']">
                  <Plus class="w-3.5 h-3.5" /> 发布文章
                </button>
              </el-tooltip>
              <el-tooltip v-if="blogTab === 'columns'" :content="!hasPermission('column:create') ? '你的角色暂无创建专栏权限' : ''" :disabled="hasPermission('column:create')" placement="left">
                <button @click="createNewColumn" :disabled="!hasPermission('column:create')"
                  :class="['forum-btn-primary', !hasPermission('column:create') ? 'opacity-50 cursor-not-allowed' : '']">
                  <Plus class="w-3.5 h-3.5" /> 创建专栏
                </button>
              </el-tooltip>
            </div>
          </div>

          <!-- 文章列表 - 论坛帖子风格 -->
          <div v-if="blogTab === 'articles'">
            <!-- 表头 -->
            <div class="forum-list-header">
              <span class="flex-1">标题</span>
              <span class="w-16 text-center">分类</span>
              <span class="w-14 text-center">阅读</span>
              <span class="w-14 text-center">点赞</span>
              <span class="w-14 text-center">评论</span>
              <span class="w-24 text-center">发布时间</span>
            </div>
            <!-- 文章列表 -->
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
              <BookOpen class="w-10 h-10 mx-auto mb-3 opacity-30" />
              <p>还没有发布过文章</p>
            </div>
          </div>

          <!-- 专栏列表 -->
          <div v-if="blogTab === 'columns'" class="p-4">
            <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
              <BlogColumnCard v-for="column in blogColumns" :key="column.id" :column="column" :format-number="formatBlogNumber" @click="viewColumn(column.id)" />
            </div>
            <div v-if="blogColumns.length === 0" class="text-center py-12 text-gray-400 dark:text-slate-500">
              <Library class="w-10 h-10 mx-auto mb-3 opacity-30" />
              <p>还没有创建过专栏</p>
            </div>
          </div>

          <!-- 订阅的专栏 -->
          <div v-if="blogTab === 'subscribed'" class="p-4">
            <div v-if="loadingSubscribed" class="text-center py-12 text-gray-400 dark:text-slate-500">加载中...</div>
            <div v-else-if="subscribedColumns.length > 0">
              <!-- 搜索 -->
              <div v-if="subscribedColumns.length > 3" class="mb-4">
                <div class="relative max-w-xs">
                  <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400 dark:text-slate-500" />
                  <input v-model="subscribedSearch" type="text" placeholder="搜索订阅的专栏..."
                    class="w-full pl-9 pr-4 py-2 text-sm bg-gray-50 dark:bg-slate-700/50 border border-gray-200 dark:border-slate-600 rounded-xl text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-rose-500/20 focus:border-rose-300 dark:focus:border-rose-500 transition-all" />
                </div>
              </div>
              <div class="forum-list-header">
                <span class="flex-1">专栏</span>
                <span class="w-16 text-center">文章</span>
                <span class="w-20 text-center">订阅数</span>
                <span class="w-20 text-center">作者</span>
                <span class="w-20 text-center">操作</span>
              </div>
              <div v-for="col in filteredSubscribedColumns" :key="col.id" @click="router.push(`/blog/column/${col.id}`)" class="forum-list-row group">
                <div class="flex-1 min-w-0 flex items-center gap-3">
                  <div class="w-12 h-12 rounded-xl overflow-hidden bg-rose-100 dark:bg-rose-900/30 flex-shrink-0">
                    <img v-if="col.cover" :src="col.cover" class="w-full h-full object-cover" />
                    <div v-else class="w-full h-full flex items-center justify-center"><Library class="w-5 h-5 text-rose-400" /></div>
                  </div>
                  <div class="min-w-0">
                    <h4 class="text-sm font-medium text-gray-800 dark:text-slate-200 truncate group-hover:text-rose-600 dark:group-hover:text-rose-400 transition-colors">{{ col.name }}</h4>
                    <p class="text-xs text-gray-400 dark:text-slate-500 truncate max-w-[300px]">{{ col.description || '暂无简介' }}</p>
                  </div>
                </div>
                <span class="w-16 text-center text-xs text-gray-500 dark:text-slate-400">{{ col.articleCount }}</span>
                <span class="w-20 text-center text-xs text-gray-500 dark:text-slate-400">{{ col.subscriberCount }}</span>
                <span class="w-20 text-center text-xs text-gray-500 dark:text-slate-400">{{ col.authorName }}</span>
                <span class="w-20 text-center">
                  <button @click.stop="handleUnsubscribe(col.id)"
                    class="text-xs text-rose-500 dark:text-rose-400 hover:text-rose-700 dark:hover:text-rose-300 font-medium transition-colors">取消订阅</button>
                </span>
              </div>
              <div v-if="filteredSubscribedColumns.length === 0 && subscribedSearch" class="text-center py-8 text-gray-400 dark:text-slate-500 text-sm">没有找到匹配的专栏</div>
            </div>
            <div v-else class="text-center py-12 text-gray-400 dark:text-slate-500">
              <Bookmark class="w-10 h-10 mx-auto mb-3 opacity-30" />
              <p>还没有订阅任何专栏</p>
              <button @click="router.push('/blog/columns')" class="mt-3 forum-btn-primary">
                去发现专栏
              </button>
            </div>
          </div>
        </div>

        <!-- ===== 账号绑定 ===== -->
        <div v-else-if="isBindingTab" key="binding" class="forum-panel">
          <div class="forum-panel-header">第三方账号绑定</div>
          <div class="p-5"><AccountBinding /></div>
        </div>

        <!-- ===== 账号设置 ===== -->
        <div v-else-if="isSettingsTab" key="settings" class="forum-panel">
          <div class="forum-panel-header">账号设置</div>
          <div class="divide-y divide-gray-100 dark:divide-slate-700/50">
            <button @click="showEditDialog = true" class="forum-setting-row">
              <Edit class="w-4 h-4 text-rose-500" />
              <div class="flex-1 text-left">
                <div class="text-sm font-medium text-gray-800 dark:text-slate-200">编辑资料</div>
                <div class="text-xs text-gray-400 dark:text-slate-500">修改昵称、头像、个性签名</div>
              </div>
              <ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600" />
            </button>
            <button @click="showPasswordDialog = true" class="forum-setting-row">
              <Key class="w-4 h-4 text-amber-500" />
              <div class="flex-1 text-left">
                <div class="text-sm font-medium text-gray-800 dark:text-slate-200">修改密码</div>
                <div class="text-xs text-gray-400 dark:text-slate-500">更新你的登录密码</div>
              </div>
              <ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600" />
            </button>
            <button @click="handleLogout" class="forum-setting-row">
              <LogOut class="w-4 h-4 text-red-500" />
              <div class="flex-1 text-left">
                <div class="text-sm font-medium text-red-600 dark:text-red-400">退出登录</div>
                <div class="text-xs text-gray-400 dark:text-slate-500">退出当前账号</div>
              </div>
              <ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600" />
            </button>
          </div>
        </div>
        </Transition>
      </main>
    </div>

    <!-- ===== 中等屏幕（md ~ lg）单列布局 ===== -->
    <div class="hidden md:block lg:hidden max-w-3xl mx-auto px-4 py-6 space-y-4">
      <!-- 用户信息面板 -->
      <div class="forum-panel">
        <div class="forum-panel-header">个人信息</div>
        <div class="p-4 flex items-center gap-4">
          <div class="w-16 h-16 rounded-2xl overflow-hidden border-2 border-rose-200 dark:border-rose-800/50 flex-shrink-0">
            <UserAvatar v-if="userStore.userInfo" :user="userStore.userInfo" :size="64" />
          </div>
          <div class="flex-1 min-w-0">
            <h3 class="text-lg font-bold text-gray-900 dark:text-white truncate">{{ userStore.userInfo?.nickname }}</h3>
            <p class="text-xs text-gray-500 dark:text-slate-400">@{{ userStore.userInfo?.username }}</p>
            <p v-if="userStore.userInfo?.signature" class="text-xs text-gray-400 dark:text-slate-500 italic mt-0.5 truncate">「{{ userStore.userInfo.signature }}」</p>
          </div>
          <div class="flex items-center gap-4 flex-shrink-0">
            <button v-if="siteConfigStore.messageEnabled" @click="handleStatClick('posts')" class="text-center">
              <div class="text-base font-bold text-rose-600 dark:text-rose-400">{{ userStats.messageCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">留言</div>
            </button>
            <button @click="handleStatClick('articles')" class="text-center">
              <div class="text-base font-bold text-green-600 dark:text-green-400">{{ userStats.articleCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">文章</div>
            </button>
            <button v-if="siteConfigStore.messageEnabled" @click="handleStatClick('likes')" class="text-center">
              <div class="text-base font-bold text-rose-600 dark:text-rose-400">{{ userStats.likeCount }}</div>
              <div class="text-[10px] text-gray-500 dark:text-slate-400">点赞</div>
            </button>
          </div>
          <button @click="showEditDialog = true"
            class="forum-btn-sm text-rose-600 dark:text-rose-400 border-rose-200 dark:border-rose-800/50 hover:bg-rose-50 dark:hover:bg-rose-900/20 flex-shrink-0">
            <Edit class="w-3.5 h-3.5" /> 编辑
          </button>
        </div>
      </div>

      <!-- 标签导航 -->
      <div class="forum-panel">
        <div class="forum-tabs">
          <button v-for="tab in tabs" :key="tab.key" @click="switchTab(tab.key as any)"
            :class="['forum-tab', activeTab === tab.key ? 'forum-tab-active' : '']">
            <component :is="tab.icon" class="w-4 h-4" />
            {{ tab.label }}
          </button>
        </div>
      </div>

      <!-- 内容区域（复用手机端逻辑） -->
      <Transition name="tab-slide" mode="out-in">
      <!-- 留言 -->
      <div v-if="activeTab === 'messages' && siteConfigStore.messageEnabled" key="messages" class="forum-panel">
        <div class="forum-panel-header flex items-center gap-3">
          <button @click="messagesTab = 'posts'" :class="['forum-sub-tab', messagesTab === 'posts' ? 'forum-sub-tab-active' : '']">
            <FileText class="w-4 h-4" /> 我的发布 <span class="forum-badge">{{ userStats.messageCount }}</span>
          </button>
          <button @click="messagesTab = 'likes'" :class="['forum-sub-tab', messagesTab === 'likes' ? 'forum-sub-tab-active' : '']">
            <Heart class="w-4 h-4" /> 我的点赞
          </button>
        </div>
        <div class="p-4">
          <MessageGrid :items="messages" :loading="isLoading" :loading-count="6" :deleting-message-id="deletingMessageId" :columns="3"
            @click="handleMessageClick" @like="handleLikeWithView" @delete="handleDeleteWithCallback" class="mb-4">
            <template #empty>
              <div class="text-center py-10 text-gray-400 dark:text-slate-500 text-sm">{{ messagesTab === 'posts' ? '还没有发布过留言' : '还没有点赞过留言' }}</div>
            </template>
          </MessageGrid>
          <PaginationControl v-if="!isLoading && messages.length > 0" :page="currentPage" :size="pageSize" :total="total" @change="handlePageChange" />
        </div>
      </div>

      <!-- 博客 -->
      <div v-else-if="activeTab === 'blog'" key="blog" class="forum-panel">
        <div class="forum-panel-header flex items-center justify-between">
          <div class="flex items-center gap-3">
            <button @click="blogTab = 'articles'" :class="['forum-sub-tab', blogTab === 'articles' ? 'forum-sub-tab-active' : '']">
              <BookOpen class="w-4 h-4" /> 文章 <span class="forum-badge">{{ blogArticles.length }}</span>
            </button>
            <button @click="blogTab = 'columns'" :class="['forum-sub-tab', blogTab === 'columns' ? 'forum-sub-tab-active' : '']">
              <Library class="w-4 h-4" /> 专栏 <span class="forum-badge">{{ blogColumns.length }}</span>
            </button>
            <button @click="blogTab = 'subscribed'" :class="['forum-sub-tab', blogTab === 'subscribed' ? 'forum-sub-tab-active' : '']">
              <Bookmark class="w-4 h-4" /> 订阅 <span class="forum-badge">{{ subscribedColumns.length }}</span>
            </button>
          </div>
          <button v-if="blogTab === 'articles' && hasPermission('article:publish')" @click="publishNewArticle" class="forum-btn-primary">
            <Plus class="w-3.5 h-3.5" /> 发布文章
          </button>
          <button v-if="blogTab === 'columns' && hasPermission('column:create')" @click="createNewColumn" class="forum-btn-primary">
            <Plus class="w-3.5 h-3.5" /> 创建专栏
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
                <span class="flex items-center gap-0.5"><Eye class="w-3 h-3" />{{ formatBlogNumber(article.views) }}</span>
                <span class="flex items-center gap-0.5"><Heart class="w-3 h-3" />{{ formatBlogNumber(article.likes) }}</span>
                <span>{{ formatDate(article.publishDate).split(' ')[0] }}</span>
              </div>
            </div>
            <div v-if="blogArticles.length === 0" class="text-center py-10 text-gray-400 dark:text-slate-500 text-sm">还没有发布过文章</div>
          </div>
          <div v-if="blogTab === 'columns'" class="grid grid-cols-2 gap-4">
            <BlogColumnCard v-for="column in blogColumns" :key="column.id" :column="column" :format-number="formatBlogNumber" @click="viewColumn(column.id)" />
            <div v-if="blogColumns.length === 0" class="col-span-full text-center py-10 text-gray-400 dark:text-slate-500 text-sm">还没有创建过专栏</div>
          </div>
          <!-- 订阅的专栏 -->
          <div v-if="blogTab === 'subscribed'">
            <div v-if="loadingSubscribed" class="text-center py-10 text-gray-400 dark:text-slate-500 text-sm">加载中...</div>
            <div v-else-if="subscribedColumns.length > 0">
              <!-- 搜索 -->
              <div v-if="subscribedColumns.length > 3" class="mb-3">
                <div class="relative max-w-xs">
                  <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-gray-400 dark:text-slate-500" />
                  <input v-model="subscribedSearch" type="text" placeholder="搜索订阅的专栏..."
                    class="w-full pl-9 pr-3 py-1.5 text-xs bg-gray-50 dark:bg-slate-700/50 border border-gray-200 dark:border-slate-600 rounded-xl text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-rose-500/20 focus:border-rose-300 dark:focus:border-rose-500 transition-all" />
                </div>
              </div>
              <div class="space-y-2">
                <div v-for="col in filteredSubscribedColumns" :key="col.id" @click="router.push(`/blog/column/${col.id}`)"
                  class="flex items-start gap-3 p-3 rounded-xl border border-rose-100/50 dark:border-slate-700/50 hover:bg-rose-50/60 dark:hover:bg-rose-900/10 cursor-pointer transition-colors">
                  <div class="w-14 h-14 rounded-xl overflow-hidden bg-rose-100 dark:bg-rose-900/30 flex-shrink-0">
                    <img v-if="col.cover" :src="col.cover" class="w-full h-full object-cover" />
                    <div v-else class="w-full h-full flex items-center justify-center"><Library class="w-6 h-6 text-rose-400" /></div>
                  </div>
                  <div class="flex-1 min-w-0">
                    <h4 class="text-sm font-semibold text-gray-900 dark:text-white truncate">{{ col.name }}</h4>
                    <p v-if="col.description" class="text-[11px] text-gray-400 dark:text-slate-500 line-clamp-1 mt-0.5">{{ col.description }}</p>
                    <div class="flex items-center gap-3 mt-1 text-[11px] text-gray-400 dark:text-slate-500">
                      <span>{{ col.authorName }}</span>
                      <span class="flex items-center gap-0.5"><BookOpen class="w-3 h-3" />{{ col.articleCount }}</span>
                      <span class="flex items-center gap-0.5"><Users class="w-3 h-3" />{{ col.subscriberCount }}</span>
                    </div>
                  </div>
                  <button @click.stop="handleUnsubscribe(col.id)"
                    class="text-xs text-rose-500 dark:text-rose-400 hover:text-rose-700 dark:hover:text-rose-300 font-medium transition-colors flex-shrink-0 mt-1">取消订阅</button>
                </div>
              </div>
              <div v-if="filteredSubscribedColumns.length === 0 && subscribedSearch" class="text-center py-6 text-gray-400 dark:text-slate-500 text-xs">没有找到匹配的专栏</div>
            </div>
            <div v-else class="text-center py-10 text-gray-400 dark:text-slate-500 text-sm">
              <Bookmark class="w-8 h-8 mx-auto mb-2 opacity-30" />
              <p>还没有订阅任何专栏</p>
              <button @click="router.push('/blog/columns')" class="mt-2 forum-btn-primary text-xs">去发现专栏</button>
            </div>
          </div>
        </div>
      </div>

      <!-- 账号绑定 -->
      <div v-else-if="isBindingTab" key="binding" class="forum-panel">
        <div class="forum-panel-header">第三方账号绑定</div>
        <div class="p-5"><AccountBinding /></div>
      </div>

      <!-- 账号设置 -->
      <div v-else-if="isSettingsTab" key="settings" class="forum-panel">
        <div class="forum-panel-header">账号设置</div>
        <div class="divide-y divide-gray-100 dark:divide-slate-700/50">
          <button @click="showEditDialog = true" class="forum-setting-row">
            <Edit class="w-4 h-4 text-rose-500" />
            <div class="flex-1 text-left"><div class="text-sm font-medium text-gray-800 dark:text-slate-200">编辑资料</div></div>
            <ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600" />
          </button>
          <button @click="showPasswordDialog = true" class="forum-setting-row">
            <Key class="w-4 h-4 text-amber-500" />
            <div class="flex-1 text-left"><div class="text-sm font-medium text-gray-800 dark:text-slate-200">修改密码</div></div>
            <ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600" />
          </button>
          <button @click="handleLogout" class="forum-setting-row">
            <LogOut class="w-4 h-4 text-red-500" />
            <div class="flex-1 text-left"><div class="text-sm font-medium text-red-600 dark:text-red-400">退出登录</div></div>
            <ChevronRight class="w-4 h-4 text-gray-300 dark:text-slate-600" />
          </button>
        </div>
      </div>
      </Transition>
    </div>

    <!-- 弹窗 -->
    <EditProfileModal v-model:visible="showEditDialog" @success="handleProfileUpdateSuccess" />
    <ChangePasswordModal v-model:visible="showPasswordDialog" @success="handlePasswordChangeSuccess" />
    <MessageDetailModal v-if="activeMessage" :message="activeMessage" @close="activeMessage = null"
      @like="handleLikeWithView(activeMessage.id)" @refresh="handleRefreshMessage" @commentAdded="handleCommentAdded" />
    <PublishArticleModal v-model="showPublishArticleModal" @close="showPublishArticleModal = false" @success="handleArticlePublishSuccess" />
    <CreateColumnModal v-model="showCreateColumnModal" @close="showCreateColumnModal = false" @success="handleColumnCreateSuccess" />
  </div>
</template>

<style scoped>
.profile-page {
  background:
    radial-gradient(circle at 12% 0%, rgba(244, 63, 94, 0.08), transparent 30%),
    radial-gradient(circle at 88% 8%, rgba(59, 130, 246, 0.08), transparent 28%),
    linear-gradient(180deg, rgba(248, 250, 252, 0.82), rgba(248, 250, 252, 0.98));
}

.dark .profile-page {
  background:
    radial-gradient(circle at 12% 0%, rgba(244, 63, 94, 0.12), transparent 32%),
    radial-gradient(circle at 88% 6%, rgba(59, 130, 246, 0.1), transparent 30%),
    linear-gradient(180deg, rgba(2, 6, 23, 0.72), rgba(15, 23, 42, 0.96));
}

.profile-desktop-shell {
  width: min(1280px, calc(100vw - 48px));
  margin: 0 auto;
  grid-template-columns: minmax(260px, 300px) minmax(0, 1fr);
  gap: 24px;
  padding: 28px 0 40px;
}

.profile-sidebar {
  position: sticky;
  top: calc(var(--site-header-height, 4rem) + 24px);
  align-self: start;
}

.profile-main {
  min-height: calc(100vh - var(--site-header-height, 4rem) - 56px);
}

.profile-workspace-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  min-height: 112px;
  padding: 22px 24px;
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.78);
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.92), rgba(255, 255, 255, 0.72)),
    linear-gradient(135deg, rgba(244, 63, 94, 0.08), rgba(59, 130, 246, 0.08));
  box-shadow: 0 20px 60px -42px rgba(15, 23, 42, 0.45);
  backdrop-filter: blur(18px);
}

.dark .profile-workspace-hero {
  border-color: rgba(51, 65, 85, 0.72);
  background:
    linear-gradient(135deg, rgba(30, 41, 59, 0.92), rgba(15, 23, 42, 0.78)),
    linear-gradient(135deg, rgba(244, 63, 94, 0.1), rgba(59, 130, 246, 0.1));
}

.profile-workspace-kicker {
  margin: 0 0 6px;
  color: #e11d48;
  font-size: 12px;
  font-weight: 700;
}

.dark .profile-workspace-kicker {
  color: #fb7185;
}

.profile-workspace-hero h1 {
  margin: 0;
  color: #0f172a;
  font-size: 26px;
  font-weight: 800;
  line-height: 1.2;
}

.dark .profile-workspace-hero h1 {
  color: #f8fafc;
}

.profile-workspace-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
  color: #64748b;
  font-size: 13px;
}

.profile-workspace-meta span {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(226, 232, 240, 0.82);
}

.dark .profile-workspace-meta {
  color: #cbd5e1;
}

.dark .profile-workspace-meta span {
  background: rgba(15, 23, 42, 0.55);
  border-color: rgba(51, 65, 85, 0.78);
}

.profile-workspace-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.profile-hero-action {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 16px;
  border-radius: 8px;
  color: #fff;
  background: linear-gradient(135deg, #e11d48, #f97316);
  font-size: 13px;
  font-weight: 700;
  box-shadow: 0 14px 34px -22px rgba(225, 29, 72, 0.7);
  transition: transform 0.2s ease, box-shadow 0.2s ease, opacity 0.2s ease;
}

.profile-hero-action:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 18px 38px -22px rgba(225, 29, 72, 0.85);
}

.profile-hero-action:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.scrollbar-hide::-webkit-scrollbar {
  display: none;
}

.tab-slide-enter-active {
  transition: all 0.3s ease-out;
}

.tab-slide-leave-active {
  transition: all 0.2s ease-in;
}

.tab-slide-enter-from {
  opacity: 0;
  transform: translateY(12px);
}

.tab-slide-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

:deep(.forum-panel) {
  border-radius: 8px;
  border: 1px solid rgba(226, 232, 240, 0.76);
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 18px 54px -42px rgba(15, 23, 42, 0.42);
  backdrop-filter: blur(16px);
}

.dark :deep(.forum-panel) {
  border-color: rgba(51, 65, 85, 0.72);
  background: rgba(15, 23, 42, 0.74);
  box-shadow: 0 18px 54px -42px rgba(0, 0, 0, 0.65);
}

:deep(.forum-panel-header) {
  min-height: 44px;
  padding: 0 16px;
  border-bottom: 1px solid rgba(226, 232, 240, 0.72);
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
}

.dark :deep(.forum-panel-header) {
  border-bottom-color: rgba(51, 65, 85, 0.72);
  color: #f8fafc;
}

:deep(.forum-tabs) {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px;
}

:deep(.forum-tab) {
  min-height: 38px;
  border-radius: 8px;
}

:deep(.forum-sub-tab) {
  border-radius: 8px;
}

@media (max-width: 1023px) {
  .profile-page {
    background:
      radial-gradient(circle at 16% 0%, rgba(244, 63, 94, 0.08), transparent 34%),
      linear-gradient(180deg, rgba(248, 250, 252, 0.92), rgba(248, 250, 252, 1));
  }
}
</style>
