<template>
  <div class="article-category-selector">
    <div v-if="loading" class="loading">
      <div class="spinner"></div>
      <span>加载中...</span>
    </div>
    
    <div v-else class="category-tags">
      <button
        v-for="category in categories"
        :key="category.id"
        :class="[
          'category-tag',
          { active: selectedId === category.id }
        ]"
        @click="selectCategory(category)"
        type="button"
      >
        <component v-if="category.icon" :is="category.icon" class="icon" />
        <span class="name">{{ category.name }}</span>
        <span class="count">{{ category.articleCount }}</span>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { getArticleCategoryTree, type ArticleCategory } from '@/api/content/article-category';

const props = defineProps<{
  modelValue?: number;
}>();

const emit = defineEmits<{
  (e: 'update:modelValue', value: number): void;
  (e: 'change', category: ArticleCategory): void;
}>();

const categories = ref<ArticleCategory[]>([]);
const loading = ref(false);
const selectedId = ref<number | undefined>(props.modelValue);

const loadCategories = async () => {
  loading.value = true;
  try {
    const res = await getArticleCategoryTree();
    categories.value = res.data;
  } catch (error) {
    console.error('加载分类失败:', error);
  } finally {
    loading.value = false;
  }
};

const selectCategory = (category: ArticleCategory) => {
  selectedId.value = category.id;
  emit('update:modelValue', category.id);
  emit('change', category);
};

onMounted(() => {
  loadCategories();
});
</script>

<style scoped>
.article-category-selector {
  width: 100%;
}

.loading {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  gap: 0.5rem;
  color: #666;
}

.spinner {
  width: 16px;
  height: 16px;
  border: 2px solid #e5e7eb;
  border-top-color: #3b82f6;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.category-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.category-tag {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.5rem 1rem;
  background: white;
  border: 2px solid #e5e7eb;
  border-radius: 0.5rem;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 0.875rem;
}

.category-tag:hover {
  border-color: #3b82f6;
  background: #eff6ff;
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.15);
}

.category-tag.active {
  border-color: #3b82f6;
  background: linear-gradient(135deg, #f43f5e 0%, #ec4899 100%);
  color: white;
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.3);
}

.category-tag .icon {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.category-tag .name {
  font-weight: 500;
  color: #1f2937;
}

.category-tag.active .name {
  color: white;
}

.category-tag .count {
  font-size: 0.75rem;
  color: #6b7280;
  font-weight: 600;
  padding: 0.125rem 0.375rem;
  background: #f3f4f6;
  border-radius: 0.25rem;
}

.category-tag.active .count {
  background: rgba(255, 255, 255, 0.2);
  color: white;
}
</style>
