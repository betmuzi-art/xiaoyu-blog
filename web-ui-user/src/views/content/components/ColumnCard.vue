<script setup lang="ts">
import { ref, computed } from 'vue';
import { BookOpen, Users, Check } from 'lucide-vue-next';
import type { PersonalColumnVO } from '@/api/content/column';
import { subscribeColumn, unsubscribeColumn } from '@/api/content/column';
import { useUserStore } from '@/stores/user';
import { useToast } from '@/composables/useToast';
import { useConfirm } from '@/composables/useConfirm';

interface Props {
  column: PersonalColumnVO;
}

const props = defineProps<Props>();

const emit = defineEmits<{
  click: [id: number];
  subscribeChange: [id: number, subscribed: boolean];
}>();

const userStore = useUserStore();
const toast = useToast();
const { confirm } = useConfirm();
const subscribing = ref(false);

const formatNumber = (num: number) => {
  if (num >= 1000) return (num / 1000).toFixed(1) + 'k';
  return num.toString();
};

const authorInitial = computed(() => {
  return props.column.authorName?.charAt(0).toUpperCase() || 'U';
});

const handleClick = () => {
  emit('click', props.column.id);
};

const handleSubscribe = async (e: Event) => {
  e.stopPropagation();
  if (!userStore.isLoggedIn) {
    toast.warning('请先登录');
    return;
  }
  if (subscribing.value) return;

  subscribing.value = true;
  try {
    if (props.column.isSubscribed) {
      const confirmed = await confirm({
        title: '取消订阅',
        message: `确定要取消订阅「${props.column.name}」吗？`,
        type: 'warning',
        confirmButtonText: '取消订阅',
        cancelButtonText: '再想想'
      });
      if (!confirmed) {
        subscribing.value = false;
        return;
      }
      await unsubscribeColumn(props.column.id);
      props.column.isSubscribed = false;
      props.column.subscriberCount = Math.max(0, props.column.subscriberCount - 1);
      toast.success('已取消订阅');
    } else {
      await subscribeColumn(props.column.id);
      props.column.isSubscribed = true;
      props.column.subscriberCount++;
      toast.success('订阅成功');
    }
    emit('subscribeChange', props.column.id, props.column.isSubscribed);
  } catch (error: unknown) {
    // request.ts 已统一处理错误提示，这里不再重复弹 toast
  } finally {
    subscribing.value = false;
  }
};
</script>

<template>
  <div
    @click="handleClick"
    class="group bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-2xl shadow-md hover:shadow-xl transition-all duration-300 overflow-hidden cursor-pointer border border-rose-100/50 dark:border-slate-700/50 hover:scale-[1.02]"
  >
    <!-- 封面图片 -->
    <div class="relative h-36 overflow-hidden bg-gradient-to-br from-rose-100 via-pink-100 to-rose-50 dark:from-rose-900/30 dark:via-pink-900/30 dark:to-rose-900/20">
      <img
        v-if="column.cover"
        :src="column.cover"
        :alt="column.name"
        class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-110"
      />
      <div class="absolute inset-0 bg-gradient-to-t from-black/60 via-black/20 to-transparent"></div>

      <!-- 订阅按钮 -->
      <button
        @click="handleSubscribe"
        :disabled="subscribing"
        :class="[
          'absolute top-3 right-3 px-3 py-1.5 rounded-xl font-semibold text-xs transition-all shadow-lg backdrop-blur-sm',
          column.isSubscribed
            ? 'bg-white/90 dark:bg-slate-800/90 text-rose-500 dark:text-rose-400 hover:bg-white dark:hover:bg-slate-700 border border-rose-200 dark:border-rose-800/50'
            : 'bg-gradient-to-r from-rose-400 to-pink-500 hover:from-rose-500 hover:to-pink-600 text-white',
          subscribing ? 'opacity-60 cursor-wait' : ''
        ]"
      >
        <span v-if="column.isSubscribed" class="flex items-center gap-1"><Check class="w-3 h-3" />已订阅</span>
        <span v-else>订阅</span>
      </button>

      <!-- 专栏标题 -->
      <div class="absolute bottom-3 left-3 right-3">
        <h3 class="text-base font-bold text-white line-clamp-2 drop-shadow-lg">
          {{ column.name }}
        </h3>
      </div>
    </div>

    <div class="p-4">
      <!-- 作者信息 -->
      <div class="flex items-center gap-2 mb-3">
        <div v-if="column.authorAvatar" class="w-8 h-8 rounded-full overflow-hidden flex-shrink-0">
          <img :src="column.authorAvatar" :alt="column.authorName" class="w-full h-full object-cover" />
        </div>
        <div v-else class="w-8 h-8 rounded-full bg-gradient-to-br from-rose-400 to-pink-500 flex items-center justify-center text-white font-bold text-sm flex-shrink-0">
          {{ authorInitial }}
        </div>
        <div class="flex-1 min-w-0">
          <p class="text-sm font-semibold text-gray-900 dark:text-white truncate">{{ column.authorName }}</p>
        </div>
      </div>

      <!-- 描述 -->
      <p class="text-xs text-gray-600 dark:text-slate-400 mb-3 line-clamp-2 min-h-[2rem]">
        {{ column.description }}
      </p>

      <!-- 统计信息 -->
      <div class="flex items-center gap-3 text-xs text-gray-500 dark:text-slate-400">
        <div class="flex items-center gap-1">
          <BookOpen class="w-3.5 h-3.5" />
          <span>{{ column.articleCount }}</span>
        </div>
        <div class="flex items-center gap-1">
          <Users class="w-3.5 h-3.5" />
          <span>{{ formatNumber(column.subscriberCount) }}</span>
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
</style>
