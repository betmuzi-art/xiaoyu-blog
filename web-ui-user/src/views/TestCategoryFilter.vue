<template>
  <div class="p-8">
    <h1 class="text-2xl font-bold mb-4">分类筛选测试</h1>
    
    <div class="mb-4">
      <h2 class="text-lg font-semibold mb-2">分类列表</h2>
      <div class="flex gap-2">
        <button
          @click="selectedCategoryId = null; loadArticles()"
          :class="['px-4 py-2 rounded', !selectedCategoryId ? 'bg-blue-500 text-white' : 'bg-gray-200']"
        >
          全部
        </button>
        <button
          v-for="cat in categories"
          :key="cat.id"
          @click="selectedCategoryId = cat.id; loadArticles()"
          :class="['px-4 py-2 rounded', selectedCategoryId === cat.id ? 'bg-blue-500 text-white' : 'bg-gray-200']"
        >
          {{ cat.name }} ({{ cat.articleCount }})
        </button>
      </div>
    </div>
    
    <div class="mb-4">
      <h2 class="text-lg font-semibold mb-2">API 请求参数</h2>
      <pre class="bg-gray-100 p-4 rounded">{{ requestParams }}</pre>
    </div>
    
    <div class="mb-4">
      <h2 class="text-lg font-semibold mb-2">API 响应</h2>
      <pre class="bg-gray-100 p-4 rounded overflow-auto max-h-96">{{ apiResponse }}</pre>
    </div>
    
    <div>
      <h2 class="text-lg font-semibold mb-2">文章列表 ({{ articles.length }})</h2>
      <div class="space-y-2">
        <div
          v-for="article in articles"
          :key="article.id"
          class="border p-4 rounded"
        >
          <h3 class="font-semibold">{{ article.title }}</h3>
          <p class="text-sm text-gray-600">
            分类ID: {{ article.categoryId }} | 分类名: {{ article.categoryName }}
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { getArticleCategories, type ArticleCategory } from '@/api/content/article-category';
import { getArticleList, type ArticleBriefVO } from '@/api/content/article';
import { extractApiData } from '@/utils/api-helper';

const categories = ref<ArticleCategory[]>([]);
const articles = ref<ArticleBriefVO[]>([]);
const selectedCategoryId = ref<number | null>(null);
const requestParams = ref<any>({});
const apiResponse = ref<any>({});

const loadCategories = async () => {
  try {
    const res = await getArticleCategories();
    categories.value = extractApiData(res);
  } catch (error) {
    console.error('加载分类失败:', error);
  }
};

const loadArticles = async () => {
  try {
    const params: any = {
      page: 1,
      size: 20,
      sortBy: 'latest'
    };
    
    if (selectedCategoryId.value) {
      params.categoryId = selectedCategoryId.value;
    }
    
    requestParams.value = params;

    const res = await getArticleList(params);
    apiResponse.value = res;
    
    const data = extractApiData(res);
    articles.value = data.records;
  } catch (error) {
    console.error('加载文章失败:', error);
    apiResponse.value = { error: String(error) };
  }
};

// 初始化
loadCategories();
loadArticles();
</script>
