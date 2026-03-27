<script setup lang="ts">
import { computed } from 'vue';
import type { MessageVO } from '@/types';
import MessageCard from '@/views/message/components/MessageCard.vue';
import MessageCardSkeleton from '@/components/common/MessageCardSkeleton.vue';
import { ANIMATION_DELAYS } from '@/constants';

// Props 定义
interface Props {
  items: MessageVO[];
  loading?: boolean;
  loadingCount?: number;
  deletingMessageId?: number | null;
  columns?: 2 | 3 | 4; // 控制列数，支持 2 / 3 / 4
}

const props = withDefaults(defineProps<Props>(), {
  loading: false,
  loadingCount: 8,
  deletingMessageId: null,
  columns: 4
});

// Emits 定义
const emit = defineEmits<{
  click: [id: number];
  like: [id: number];
  delete: [id: number];
}>();

// 是否显示空状态
const isEmpty = computed(() => !props.loading && props.items.length === 0);

// 根据 columns prop 动态生成网格类
const gridClass = computed(() => {
  if (props.columns === 2) {
    return 'grid-cols-2-max';
  }
  if (props.columns === 3) {
    return 'grid-cols-3-max';
  }
  return 'grid-cols-4-max';
});

// 事件处理
const handleClick = (id: number) => emit('click', id);
const handleLike = (id: number) => emit('like', id);
const handleDelete = (id: number) => emit('delete', id);
</script>

<template>
  <transition name="fade" mode="out-in">
    <!-- 加载状态 -->
    <div v-if="loading" key="loading" :class="gridClass">
      <MessageCardSkeleton v-for="i in loadingCount" :key="i" />
    </div>

    <!-- 空状态 -->
    <div v-else-if="isEmpty" key="empty">
      <slot name="empty">
        <el-empty description="暂无数据" :image-size="200" />
      </slot>
    </div>

    <!-- 留言列表 -->
    <div v-else key="messages" :class="gridClass">
      <transition-group name="list" appear>
        <div
          v-for="(msg, index) in items"
          :key="`msg-${msg.id}`"
          :class="[
            'message-wrapper relative',
            { 'deleting': deletingMessageId === msg.id }
          ]"
          :style="{ transitionDelay: `${index * ANIMATION_DELAYS.LIST_ITEM_STAGGER}ms` }"
        >
          <!-- 删除覆盖层 -->
          <div 
            v-if="deletingMessageId === msg.id" 
            class="absolute inset-0 bg-red-50 dark:bg-red-900/30 bg-opacity-95 rounded-xl flex items-center justify-center z-50 delete-overlay-enter backdrop-blur-sm"
          >
            <div class="flex flex-col items-center gap-3 text-red-600 dark:text-red-400">
              <div class="w-10 h-10 border-3 border-red-500 border-t-transparent rounded-full animate-spin"></div>
              <span class="text-sm font-semibold">正在删除...</span>
            </div>
          </div>
          
          <MessageCard
            :msg="msg"
            @click="handleClick(msg.id)"
            @like="handleLike(msg.id)"
            @delete="handleDelete(msg.id)"
          />
        </div>
      </transition-group>
    </div>
  </transition>
</template>

<style scoped>
/* 内容切换动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease, transform 0.3s ease;
}

.fade-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

.fade-leave-to {
  opacity: 0;
  transform: translateY(-20px);
}

/* 留言卡片包装器 */
.message-wrapper {
  position: relative;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.message-wrapper.deleting {
  transform: scale(0.95);
  opacity: 0.7;
  pointer-events: none;
}

/* 删除覆盖层样式 */
.delete-overlay-enter {
  animation: delete-overlay-appear 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

@keyframes delete-overlay-appear {
  from {
    opacity: 0;
    transform: scale(0.9);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

/* 列表项动画 */
.list-enter-active {
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.list-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: absolute;
}

.list-enter-from {
  opacity: 0;
  transform: translateY(30px) scale(0.95);
}

.list-leave-to {
  opacity: 0;
  transform: scale(0.95);
}

.list-move {
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
</style>

<style>
/* 两列布局样式 - 非 scoped，全局生效 */
.grid-cols-2-max {
  display: grid !important;
  gap: 1.5rem !important;
  grid-template-columns: repeat(1, minmax(0, 1fr)) !important;
}

@media (min-width: 768px) {
  .grid-cols-2-max {
    grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
  }
}

@media (min-width: 1280px) {
  .grid-cols-2-max {
    grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
  }
}

/* 三列布局样式 - 非 scoped，全局生效 */
.grid-cols-3-max {
  display: grid !important;
  gap: 1.25rem !important;
  grid-template-columns: repeat(1, minmax(0, 1fr)) !important;
}

@media (min-width: 768px) {
  .grid-cols-3-max {
    grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
  }
}

@media (min-width: 1024px) {
  .grid-cols-3-max {
    grid-template-columns: repeat(3, minmax(0, 1fr)) !important;
  }
}

/* 确保超大屏幕也是3列 */
@media (min-width: 1280px) {
  .grid-cols-3-max {
    grid-template-columns: repeat(3, minmax(0, 1fr)) !important;
  }
}

/* 四列布局样式 - 非 scoped，全局生效 */
.grid-cols-4-max {
  display: grid !important;
  gap: 1.5rem !important;
  grid-template-columns: repeat(1, minmax(0, 1fr)) !important;
}

@media (min-width: 768px) {
  .grid-cols-4-max {
    grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
  }
}

@media (min-width: 1024px) {
  .grid-cols-4-max {
    grid-template-columns: repeat(3, minmax(0, 1fr)) !important;
  }
}

@media (min-width: 1280px) {
  .grid-cols-4-max {
    grid-template-columns: repeat(4, minmax(0, 1fr)) !important;
  }
}
</style>
