<!--
  虚拟滚动列表组件
  用于优化长列表性能，支持固定高度和动态高度两种模式

  使用示例（固定高度）：
  <VirtualList
    :items="messages"
    :item-height="80"
    :overscan="5"
  >
    <template #default="{ item, index }">
      <MessageItem :message="item" />
    </template>
  </VirtualList>

  使用示例（动态高度）：
  <VirtualList
    :items="messages"
    :estimated-item-height="80"
    :dynamic-height="true"
    :overscan="5"
  >
    <template #default="{ item, index }">
      <MessageItem :message="item" />
    </template>
  </VirtualList>
-->

<script setup lang="ts" generic="T">
import { useVirtualList } from '@vueuse/core';
import {
  computed,
  ref,
  watch,
  onMounted,
  onBeforeUnmount,
  type Ref
} from 'vue';

interface Props {
  /** 列表数据 */
  items: T[];
  /** 每项高度（像素），固定高度模式使用 */
  itemHeight?: number;
  /** 预估每项高度（像素），动态高度模式使用 */
  estimatedItemHeight?: number;
  /** 是否启用动态高度模式 */
  dynamicHeight?: boolean;
  /** 预渲染的条数（上下各缓冲的条目数） */
  overscan?: number;
  /** 容器高度（默认 100%） */
  height?: string;
}

const props = withDefaults(defineProps<Props>(), {
  itemHeight: 50,
  estimatedItemHeight: 50,
  dynamicHeight: false,
  overscan: 5,
  height: '100%'
});

// ─── 固定高度模式（使用 @vueuse/core） ───
const {
  list: fixedList,
  containerProps: fixedContainerProps,
  wrapperProps: fixedWrapperProps
} = useVirtualList(computed(() => props.items), {
  itemHeight: props.itemHeight,
  overscan: props.overscan
});

// ─── 动态高度模式（自定义实现） ───
const dynamicContainerRef = ref<HTMLElement | null>(null);
const scrollTop = ref(0);
const containerHeight = ref(0);

// 缓存每个项目的实际测量高度
const measuredHeights = ref<Map<number, number>>(new Map()) as Ref<Map<number, number>>;

// 当 items 变化时，清除已不存在索引的高度缓存
watch(
  () => props.items.length,
  (newLen) => {
    const heights = measuredHeights.value;
    for (const key of heights.keys()) {
      if (key >= newLen) {
        heights.delete(key);
      }
    }
  }
);

function getItemHeight(index: number): number {
  return measuredHeights.value.get(index) ?? props.estimatedItemHeight;
}

// 计算所有项目的累积偏移量
const itemOffsets = computed(() => {
  const offsets: number[] = [];
  let offset = 0;
  for (let i = 0; i < props.items.length; i++) {
    offsets.push(offset);
    offset += getItemHeight(i);
  }
  return offsets;
});

const totalHeight = computed(() => {
  const offsets = itemOffsets.value;
  const len = props.items.length;
  if (len === 0) return 0;
  return offsets[len - 1]! + getItemHeight(len - 1);
});

// 使用二分查找定位起始索引
function findStartIndex(scrollPos: number): number {
  const offsets = itemOffsets.value;
  let low = 0;
  let high = offsets.length - 1;
  while (low <= high) {
    const mid = (low + high) >>> 1;
    if (offsets[mid]! <= scrollPos) {
      low = mid + 1;
    } else {
      high = mid - 1;
    }
  }
  return Math.max(0, high);
}

// 可见范围（含 overscan 缓冲）
const dynamicVisibleRange = computed(() => {
  const start = findStartIndex(scrollTop.value);
  const overscanStart = Math.max(0, start - props.overscan);

  // 从 start 向下找到超出可视区域的结束索引
  let end = start;
  let accHeight = 0;
  while (end < props.items.length && accHeight < containerHeight.value) {
    accHeight += getItemHeight(end);
    end++;
  }
  const overscanEnd = Math.min(props.items.length - 1, end + props.overscan);

  return { start: overscanStart, end: overscanEnd };
});

const dynamicList = computed(() => {
  const { start, end } = dynamicVisibleRange.value;
  const result: { data: T; index: number }[] = [];
  for (let i = start; i <= end; i++) {
    result.push({ data: props.items[i]!, index: i });
  }
  return result;
});

const dynamicWrapperStyle = computed(() => ({
  position: 'relative' as const,
  width: '100%',
  height: `${totalHeight.value}px`
}));

function getItemStyle(index: number) {
  return {
    position: 'absolute' as const,
    top: `${itemOffsets.value[index] ?? 0}px`,
    left: 0,
    width: '100%'
  };
}

// ─── 滚动事件处理 ───
function onScroll() {
  if (dynamicContainerRef.value) {
    scrollTop.value = dynamicContainerRef.value.scrollTop;
  }
}

// ─── ResizeObserver 用于测量动态高度 ───
let resizeObserver: ResizeObserver | null = null;
const itemRefs = new Map<number, HTMLElement>();

function observeItem(index: number, el: HTMLElement | null) {
  if (!el) {
    const oldEl = itemRefs.get(index);
    if (oldEl && resizeObserver) {
      resizeObserver.unobserve(oldEl);
    }
    itemRefs.delete(index);
    return;
  }
  itemRefs.set(index, el);
  if (resizeObserver) {
    resizeObserver.observe(el);
  }
}

function handleResize(entries: ResizeObserverEntry[]) {
  let changed = false;
  for (const entry of entries) {
    const el = entry.target as HTMLElement;
    const index = Number(el.dataset.virtualIndex);
    if (Number.isNaN(index)) continue;

    const height = entry.contentRect.height;
    if (height > 0 && measuredHeights.value.get(index) !== height) {
      measuredHeights.value.set(index, height);
      changed = true;
    }
  }
  // 触发响应式更新（Map 本身不是深度响应式的）
  if (changed) {
    measuredHeights.value = new Map(measuredHeights.value);
  }
}

onMounted(() => {
  if (props.dynamicHeight) {
    resizeObserver = new ResizeObserver(handleResize);
    // 初始化容器高度
    if (dynamicContainerRef.value) {
      containerHeight.value = dynamicContainerRef.value.clientHeight;
    }
  }
});

onBeforeUnmount(() => {
  if (resizeObserver) {
    resizeObserver.disconnect();
    resizeObserver = null;
  }
  itemRefs.clear();
});

// 监听容器大小变化
watch(dynamicContainerRef, (el) => {
  if (el) {
    containerHeight.value = el.clientHeight;
  }
});
</script>

<template>
  <!-- 固定高度模式：使用 @vueuse/core 的 useVirtualList -->
  <template v-if="!dynamicHeight">
    <div
      v-bind="fixedContainerProps"
      class="virtual-list-container"
      :style="{ height: props.height }"
    >
      <div v-bind="fixedWrapperProps" class="virtual-list-wrapper">
        <div
          v-for="{ data: item, index } in fixedList"
          :key="index"
          class="virtual-list-item"
          :style="{ height: `${itemHeight}px` }"
        >
          <slot :item="item" :index="index" />
        </div>
      </div>
    </div>
  </template>

  <!-- 动态高度模式：自定义虚拟滚动实现 -->
  <template v-else>
    <div
      ref="dynamicContainerRef"
      class="virtual-list-container"
      :style="{ height: props.height }"
      @scroll="onScroll"
    >
      <div class="virtual-list-wrapper" :style="dynamicWrapperStyle">
        <div
          v-for="{ data: item, index } in dynamicList"
          :key="index"
          :ref="(el: any) => observeItem(index, el as HTMLElement)"
          :data-virtual-index="index"
          class="virtual-list-item"
          :style="getItemStyle(index)"
        >
          <slot :item="item" :index="index" />
        </div>
      </div>
    </div>
  </template>
</template>

<style scoped>
.virtual-list-container {
  overflow-y: auto;
  position: relative;
}

.virtual-list-wrapper {
  position: relative;
}

.virtual-list-item {
  overflow: hidden;
}
</style>
