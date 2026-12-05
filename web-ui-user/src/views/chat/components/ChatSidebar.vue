<script setup lang="ts">
import { ref, computed } from 'vue';
import { Search, MessageCircle, Users, UserPlus, Plus, Sparkles } from 'lucide-vue-next';
import ChatList from './ChatList.vue';
import { usePermission } from '@/composables/usePermission';
import type { Friend } from '@/api/chat/chat';
import type { Group } from '@/api/chat/group';
import type { AiCompanionProfile } from '@/api/ai';

interface Props {
  friends: Friend[];
  groups: Group[];
  selectedChat: Friend | Group | null;
  pendingRequestCount: number;
  loading?: boolean;
  showSidebar?: boolean;
  /** AI 助手资料，enabled=false 或未加载时不显示 */
  aiProfile?: AiCompanionProfile | null;
  /** 当前是否处于 AI 会话 */
  aiActive?: boolean;
}

interface Emits {
  (e: 'select-chat', chat: Friend | Group): void;
  (e: 'select-ai'): void;
  (e: 'show-friend-requests'): void;
  (e: 'show-create-group'): void;
  (e: 'show-group-detail', group: Group): void;
  (e: 'close-sidebar'): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();
const { hasPermission } = usePermission();

const activeTab = ref<'friends' | 'groups'>('friends');
const searchKeyword = ref('');

/** AI 助手项是否展示 */
const showAiEntry = computed(() => !!props.aiProfile?.enabled);

/** 搜索时按关键词过滤 AI 助手项 */
const aiMatchesKeyword = computed(() => {
  if (!searchKeyword.value) return true;
  const keyword = searchKeyword.value.toLowerCase();
  const name = props.aiProfile?.name?.toLowerCase() || '';
  return name.includes(keyword);
});

const filteredFriends = computed(() => {
  if (!searchKeyword.value) return props.friends;
  const keyword = searchKeyword.value.toLowerCase();
  return props.friends.filter(friend => 
    friend.nickname.toLowerCase().includes(keyword) ||
    (friend.signature && friend.signature.toLowerCase().includes(keyword))
  );
});

const filteredGroups = computed(() => {
  if (!searchKeyword.value) return props.groups;
  const keyword = searchKeyword.value.toLowerCase();
  return props.groups.filter(group => 
    group.name.toLowerCase().includes(keyword)
  );
});

const handleSelectChat = (chat: Friend | Group) => {
  emit('select-chat', chat);
};

const handleSelectAi = () => {
  emit('select-ai');
};

const handleShowGroupDetail = (group: Group) => {
  emit('show-group-detail', group);
};
</script>

<template>
  <div 
    :class="[
      'w-80 border-r border-gray-200 dark:border-slate-700/50 flex flex-col bg-gray-50/50 dark:bg-slate-900/30 transition-transform duration-300 ease-in-out',
      'fixed md:relative inset-y-0 left-0 z-50 md:z-auto',
      showSidebar ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
    ]"
  >
    <!-- 搜索框 -->
    <div class="p-4 border-b border-gray-200 dark:border-slate-700/50">
      <div class="relative">
        <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400 dark:text-slate-500" />
        <input
          v-model="searchKeyword"
          type="text"
          placeholder="搜索好友或群聊..."
          class="w-full pl-10 pr-4 py-2.5 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl text-sm text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 dark:focus:ring-indigo-400 focus:border-transparent transition-all"
        />
      </div>
    </div>

    <!-- Tab 切换 -->
    <div class="p-4 flex gap-2">
      <button
        @click="activeTab = 'friends'"
        :class="[
          'flex-1 flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl font-medium text-sm transition-all',
          activeTab === 'friends'
            ? 'bg-gradient-to-r from-indigo-500 to-purple-500 text-white shadow-lg shadow-indigo-200 dark:shadow-indigo-900/50'
            : 'bg-white dark:bg-slate-800 text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-700'
        ]"
      >
        <MessageCircle class="w-4 h-4" />
        <span>好友</span>
      </button>
      <button
        @click="activeTab = 'groups'"
        :class="[
          'flex-1 flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl font-medium text-sm transition-all',
          activeTab === 'groups'
            ? 'bg-gradient-to-r from-indigo-500 to-purple-500 text-white shadow-lg shadow-indigo-200 dark:shadow-indigo-900/50'
            : 'bg-white dark:bg-slate-800 text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-700'
        ]"
      >
        <Users class="w-4 h-4" />
        <span>群聊</span>
      </button>
      
      <!-- 好友申请按钮 -->
      <div v-if="activeTab === 'friends'" class="relative">
        <button
          @click="emit('show-friend-requests')"
          class="p-2.5 rounded-xl bg-white dark:bg-slate-800 text-gray-600 dark:text-slate-400 hover:bg-gradient-to-r hover:from-green-500 hover:to-emerald-500 hover:text-white transition-all shadow-sm hover:shadow-md group"
          title="好友申请"
        >
          <UserPlus class="w-4 h-4" />
        </button>
        <div
          v-if="pendingRequestCount > 0"
          class="absolute -top-1 -right-1 min-w-[18px] h-[18px] bg-red-500 text-white text-[10px] font-bold rounded-full flex items-center justify-center px-1 shadow-lg animate-pulse"
        >
          {{ pendingRequestCount > 99 ? '99+' : pendingRequestCount }}
        </div>
      </div>
      
      <!-- 创建群组按钮 -->
      <el-tooltip
        v-if="activeTab === 'groups'"
        :content="!hasPermission('group:create') ? '您的角色暂无创建群组权限' : '创建群组'"
        placement="bottom"
      >
        <button
          @click="hasPermission('group:create') && emit('show-create-group')"
          :disabled="!hasPermission('group:create')"
          :class="[
            'p-2.5 rounded-xl transition-all shadow-sm',
            hasPermission('group:create')
              ? 'bg-white dark:bg-slate-800 text-gray-600 dark:text-slate-400 hover:bg-gradient-to-r hover:from-indigo-500 hover:to-purple-500 hover:text-white hover:shadow-md'
              : 'bg-gray-100 dark:bg-slate-700 text-gray-300 dark:text-slate-500 cursor-not-allowed'
          ]"
        >
          <Plus class="w-4 h-4" />
        </button>
      </el-tooltip>
    </div>

    <!-- 列表区域 -->
    <div class="flex-1 overflow-y-auto scrollbar-hide">
      <!-- AI 助手会话项（置顶，仅在开启时显示） -->
      <div v-if="showAiEntry && aiMatchesKeyword" class="px-2 pt-2">
        <button
          type="button"
          @click="handleSelectAi"
          :class="[
            'w-full flex items-center gap-3 p-3 rounded-xl transition-all text-left',
            aiActive
              ? 'bg-gradient-to-r from-indigo-50 to-purple-50 dark:from-indigo-900/30 dark:to-purple-900/30 shadow-md'
              : 'hover:bg-white dark:hover:bg-slate-800'
          ]"
        >
          <div class="w-12 h-12 rounded-xl bg-gradient-to-br from-indigo-500 to-purple-500 flex items-center justify-center text-white shadow-lg flex-shrink-0 overflow-hidden">
            <img
              v-if="aiProfile?.avatarUrl"
              :src="aiProfile.avatarUrl"
              :alt="aiProfile.name"
              class="w-full h-full object-cover"
            />
            <Sparkles v-else class="w-6 h-6" />
          </div>
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-1.5 mb-1">
              <h3 class="font-bold text-gray-900 dark:text-white text-sm truncate">
                {{ aiProfile?.name || 'AI 助手' }}
              </h3>
              <span class="px-1.5 py-0.5 text-[10px] font-bold rounded bg-indigo-100 dark:bg-indigo-900/50 text-indigo-600 dark:text-indigo-300 flex-shrink-0">
                AI
              </span>
            </div>
            <p class="text-xs text-gray-500 dark:text-slate-400 truncate">
              {{ aiProfile?.description || '站内 AI 助手' }}
            </p>
          </div>
        </button>
      </div>

      <ChatList
        :items="activeTab === 'friends' ? filteredFriends : filteredGroups"
        :type="activeTab"
        :selected-chat="selectedChat"
        :loading="loading"
        :search-keyword="searchKeyword"
        @select="handleSelectChat"
        @show-group-detail="handleShowGroupDetail"
        @create-group="emit('show-create-group')"
      />
    </div>
  </div>
</template>

<style scoped>
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.scrollbar-hide::-webkit-scrollbar {
  display: none;
}

@media (max-width: 768px) {
  .w-80 {
    width: 85vw;
    max-width: 320px;
  }
}
</style>
