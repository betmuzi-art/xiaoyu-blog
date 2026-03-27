<template>
  <component
    v-if="isComponent"
    :is="iconComponent"
    :class="['svg-icon', customClass]"
    :style="iconStyle"
  />
  <el-icon
    v-else-if="iconName"
    :class="['svg-icon', customClass]"
    :style="iconStyle"
  >
    <component :is="iconComponent" />
  </el-icon>
  <span v-else :class="['svg-icon', customClass]" :style="iconStyle">
    {{ iconName }}
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { getIconComponent } from '@/utils/category-icons';

interface Props {
  /** 图标名称（字符串，如 'House', 'Coffee'） */
  iconName?: string;
  /** 图标大小（px） */
  size?: number | string;
  /** 图标颜色 */
  color?: string;
  /** 自定义类名 */
  customClass?: string;
  /** 是否作为独立组件渲染（不包裹 el-icon） */
  isComponent?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  iconName: '',
  size: 16,
  color: '',
  customClass: '',
  isComponent: false,
});

// 获取图标组件
const iconComponent = computed(() => {
  return getIconComponent(props.iconName);
});

// 图标样式
const iconStyle = computed(() => {
  const style: Record<string, string> = {};
  
  if (props.size) {
    const sizeValue = typeof props.size === 'number' ? `${props.size}px` : props.size;
    style.width = sizeValue;
    style.height = sizeValue;
    style.fontSize = sizeValue;
  }
  
  if (props.color) {
    style.color = props.color;
  }
  
  return style;
});
</script>

<style scoped>
.svg-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  vertical-align: middle;
  fill: currentColor;
  overflow: hidden;
}
</style>
