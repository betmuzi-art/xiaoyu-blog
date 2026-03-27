<template>
  <div class="article-category-filter">
    <h3 class="filter-title">文章分类</h3>
    
    <div v-if="loading" class="loading">
      <div class="skeleton" v-for="i in 6" :key="i"></div>
    </div>
    
    <div v-else class="category-list">
      <!-- 全部分类 -->
      <div
        :class="['category-item', { active: !selectedSlug }]"
        @click="selectCategory(null)"
      >
        <div class="category-info">
          <span class="category-name">全部</span>
        </div>
        <span class="article-count">{{ totalCount }}</span>
      </div>
      
      <!-- 分类列表 -->
      <div
        v-for="category in categories"
        :key="category.id"
        :class="['category-item', { active: selectedSlug === category.slug }]"
        @click="selectCategory(category)"
      >
        <div class="category-info">
          <div class="category-icon" :class="category.color">
            <SvgIcon
              v-if="getIconName(category)"
              :icon-name="getIconName(category)"
              :size="16"
              class="icon"
            />
          </div>
          <span class="category-name">{{ category.name }}</span>
        </div>
        <span class="article-count">{{ category.articleCount }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { getArticleCategories, type ArticleCategory } from '@/api/content/article-category';
import SvgIcon from '@/components/common/SvgIcon.vue';
import { getRecommendedIcon } from '@/utils/category-icons';

const props = defineProps<{
  modelValue?: string;
}>();

const emit = defineEmits<{
  (e: 'update:modelValue', value: string | null): void;
  (e: 'change', category: ArticleCategory | null): void;
}>();

const categories = ref<ArticleCategory[]>([]);
const loading = ref(false);
const selectedSlug = ref<string | undefined>(props.modelValue);

const totalCount = computed(() => {
  return categories.value.reduce((sum, cat) => sum + cat.articleCount, 0);
});

// 获取图标名称
const getIconName = (category: ArticleCategory): string => {
  if (typeof category.icon === 'string') {
    return category.icon;
  }
  return getRecommendedIcon(category.name);
};

const loadCategories = async () => {
  loading.value = true;
  try {
    const res = await getArticleCategories();
    categories.value = res.data;
  } catch (error) {
    console.error('加载分类失败:', error);
  } finally {
    loading.value = false;
  }
};

const selectCategory = (category: ArticleCategory | null) => {
  selectedSlug.value = category?.slug;
  emit('update:modelValue', category?.slug || null);
  emit('change', category);
};

onMounted(() => {
  loadCategories();
});
</script>

<style scoped>
.article-category-filter {
  background: white;
  border-radius: 0.75rem;
  padding: 1.5rem;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.filter-title {
  font-size: 1.125rem;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 1rem;
}

.loading {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.skeleton {
  height: 40px;
  background: linear-gradient(90deg, #f3f4f6 25%, #e5e7eb 50%, #f3f4f6 75%);
  background-size: 200% 100%;
  animation: loading 1.5s infinite;
  border-radius: 0.5rem;
}

@keyframes loading {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.category-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.75rem;
  border-radius: 0.5rem;
  cursor: pointer;
  transition: all 0.2s;
}

.category-item:hover {
  background: #f9fafb;
}

.category-item.active {
  background: #eff6ff;
  color: #1e40af;
}

.category-info {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  flex: 1;
}

.category-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 0.375rem;
  flex-shrink: 0;
}

.category-icon .icon {
  width: 16px;
  height: 16px;
}

.category-name {
  font-weight: 500;
  color: #374151;
}

.category-item.active .category-name {
  color: #1e40af;
}

.article-count {
  font-size: 0.875rem;
  color: #9ca3af;
  font-weight: 500;
}

.category-item.active .article-count {
  color: #3b82f6;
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
