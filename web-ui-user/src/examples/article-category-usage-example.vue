<template>
  <div class="example-container">
    <h1>文章分类使用示例</h1>
    
    <!-- 示例1: 分类选择器（用于发布文章） -->
    <section class="example-section">
      <h2>1. 分类选择器（发布文章时使用）</h2>
      <ArticleCategorySelector
        v-model="selectedCategoryId"
        @change="onCategoryChange"
      />
      <p class="selected-info">
        已选择分类ID: {{ selectedCategoryId || '未选择' }}
      </p>
    </section>
    
    <!-- 示例2: 分类过滤器（侧边栏） -->
    <section class="example-section">
      <h2>2. 分类过滤器（侧边栏）</h2>
      <div class="sidebar-demo">
        <ArticleCategoryFilter
          v-model="selectedCategorySlug"
          @change="onFilterChange"
        />
      </div>
      <p class="selected-info">
        已选择分类: {{ selectedCategorySlug || '全部' }}
      </p>
    </section>
    
    <!-- 示例3: 分类标签 -->
    <section class="example-section">
      <h2>3. 分类标签</h2>
      <div class="tags-demo">
        <h3>小尺寸</h3>
        <div class="tags-row">
          <CategoryTag
            v-for="cat in sampleCategories"
            :key="cat.id"
            :category="cat"
            size="small"
            :show-icon="true"
          />
        </div>
        
        <h3>中等尺寸（带数量）</h3>
        <div class="tags-row">
          <CategoryTag
            v-for="cat in sampleCategories"
            :key="cat.id"
            :category="cat"
            size="medium"
            :show-icon="true"
            :show-count="true"
          />
        </div>
        
        <h3>大尺寸</h3>
        <div class="tags-row">
          <CategoryTag
            v-for="cat in sampleCategories"
            :key="cat.id"
            :category="cat"
            size="large"
            :show-icon="true"
            :show-count="true"
          />
        </div>
      </div>
    </section>
    
    <!-- 示例4: API调用 -->
    <section class="example-section">
      <h2>4. API调用示例</h2>
      <div class="api-demo">
        <button @click="loadCategoryTree">获取分类树</button>
        <button @click="loadCategories">获取分类列表</button>
        <button @click="loadHotCategories">获取热门分类</button>
        <pre v-if="apiResult">{{ JSON.stringify(apiResult, null, 2) }}</pre>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import ArticleCategorySelector from '@/views/content/components/ArticleCategorySelector.vue';
import ArticleCategoryFilter from '@/views/content/components/ArticleCategoryFilter.vue';
import CategoryTag from '@/views/content/components/CategoryTag.vue';
import {
  getArticleCategoryTree,
  getArticleCategories,
  getHotArticleCategories,
  type ArticleCategory
} from '@/api/content/article-category';

// 选中的分类
const selectedCategoryId = ref<number>();
const selectedCategorySlug = ref<string>();

// 示例数据
const sampleCategories = ref<ArticleCategory[]>([
  {
    id: 1,
    name: '前端开发',
    slug: 'frontend',
    icon: 'Code',
    color: 'bg-indigo-100',
    articleCount: 45,
    sortOrder: 1,
    isEnabled: true,
    createTime: '2024-01-01'
  },
  {
    id: 2,
    name: '后端开发',
    slug: 'backend',
    icon: 'Server',
    color: 'bg-green-100',
    articleCount: 38,
    sortOrder: 2,
    isEnabled: true,
    createTime: '2024-01-01'
  },
  {
    id: 3,
    name: '数据库',
    slug: 'database',
    icon: 'Database',
    color: 'bg-orange-100',
    articleCount: 22,
    sortOrder: 3,
    isEnabled: true,
    createTime: '2024-01-01'
  }
]);

const apiResult = ref<any>(null);

// 事件处理
const onCategoryChange = (category: ArticleCategory) => {
  console.log('选择的分类:', category);
};

const onFilterChange = (category: ArticleCategory | null) => {
  console.log('过滤分类:', category);
};

// API调用示例
const loadCategoryTree = async () => {
  try {
    const res = await getArticleCategoryTree();
    apiResult.value = res.data;
  } catch (error) {
    console.error('加载失败:', error);
  }
};

const loadCategories = async () => {
  try {
    const res = await getArticleCategories();
    apiResult.value = res.data;
  } catch (error) {
    console.error('加载失败:', error);
  }
};

const loadHotCategories = async () => {
  try {
    const res = await getHotArticleCategories(5);
    apiResult.value = res.data;
  } catch (error) {
    console.error('加载失败:', error);
  }
};
</script>

<style scoped>
.example-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem;
}

h1 {
  font-size: 2rem;
  font-weight: 700;
  margin-bottom: 2rem;
  color: #1f2937;
}

.example-section {
  margin-bottom: 3rem;
  padding: 2rem;
  background: white;
  border-radius: 0.75rem;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.example-section h2 {
  font-size: 1.5rem;
  font-weight: 600;
  margin-bottom: 1.5rem;
  color: #374151;
}

.example-section h3 {
  font-size: 1.125rem;
  font-weight: 500;
  margin: 1rem 0 0.5rem;
  color: #4b5563;
}

.selected-info {
  margin-top: 1rem;
  padding: 0.75rem;
  background: #f3f4f6;
  border-radius: 0.5rem;
  color: #374151;
  font-family: monospace;
}

.sidebar-demo {
  max-width: 300px;
}

.tags-demo {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.tags-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.api-demo {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.api-demo button {
  padding: 0.75rem 1.5rem;
  background: #3b82f6;
  color: white;
  border: none;
  border-radius: 0.5rem;
  cursor: pointer;
  font-weight: 500;
  transition: background 0.2s;
}

.api-demo button:hover {
  background: #2563eb;
}

.api-demo pre {
  padding: 1rem;
  background: #1f2937;
  color: #f3f4f6;
  border-radius: 0.5rem;
  overflow-x: auto;
  font-size: 0.875rem;
  line-height: 1.5;
}
</style>
