<template>
  <router-link
    v-if="category"
    :to="`/blog?category=${category.slug}`"
    :class="['category-tag', size, category.color]"
  >
    <SvgIcon
      v-if="showIcon && iconName"
      :icon-name="iconName"
      :size="iconSize"
      class="icon"
    />
    <span class="name">{{ category.name }}</span>
    <span v-if="showCount" class="count">{{ category.articleCount }}</span>
  </router-link>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { ArticleCategory } from '@/api/content/article-category';
import SvgIcon from '@/components/common/SvgIcon.vue';
import { getRecommendedIcon } from '@/utils/category-icons';

const props = defineProps<{
  category: ArticleCategory;
  size?: 'small' | 'medium' | 'large';
  showIcon?: boolean;
  showCount?: boolean;
}>();

// 获取图标名称
const iconName = computed(() => {
  if (typeof props.category.icon === 'string') {
    return props.category.icon;
  }
  return getRecommendedIcon(props.category.name);
});

// 根据尺寸计算图标大小
const iconSize = computed(() => {
  switch (props.size) {
    case 'small':
      return 12;
    case 'large':
      return 18;
    default:
      return 14;
  }
});
</script>

<style scoped>
.category-tag {
  display: inline-flex;
  align-items: center;
  gap: 0.375rem;
  padding: 0.375rem 0.75rem;
  border-radius: 0.375rem;
  font-weight: 500;
  text-decoration: none;
  transition: all 0.2s;
  cursor: pointer;
}

.category-tag:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.category-tag.small {
  font-size: 0.75rem;
  padding: 0.25rem 0.5rem;
}

.category-tag.medium {
  font-size: 0.875rem;
  padding: 0.375rem 0.75rem;
}

.category-tag.large {
  font-size: 1rem;
  padding: 0.5rem 1rem;
}

.icon {
  width: 14px;
  height: 14px;
}

.name {
  color: #374151;
}

.count {
  font-size: 0.75rem;
  color: #6b7280;
  opacity: 0.8;
}

/* 颜色样式 */
.bg-indigo-100 { background-color: #e0e7ff; }
.bg-green-100 { background-color: #dcfce7; }
.bg-orange-100 { background-color: #ffedd5; }
.bg-pink-100 { background-color: #fce7f3; }
.bg-purple-100 { background-color: #f3e8ff; }
.bg-yellow-100 { background-color: #fef3c7; }
.bg-blue-100 { background-color: #dbeafe; }
.bg-red-100 { background-color: #fee2e2; }
</style>
