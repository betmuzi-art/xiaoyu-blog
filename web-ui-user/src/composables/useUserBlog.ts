import { ref, type Ref, isRef, unref } from 'vue';
import { getUserArticles, type ArticleBriefVO } from '@/api/content/article';
import { getUserColumns, type PersonalColumnVO } from '@/api/content/column';
import { getArticleCategories, type ArticleCategory } from '@/api/content/article-category';
import { extractApiData, isApiSuccess } from '@/utils/api-helper';
import type { PageResult } from '@/types';

// 博客文章接口
export interface BlogArticle {
  id: number;
  title: string;
  excerpt: string;
  coverImage?: string;
  category: string;
  tags: string[];
  publishDate: string;
  views: number;
  likes: number;
  comments: number;
  collections: number;
}

// 用户专栏接口
export interface UserColumn {
  id: number;
  name: string;
  description: string;
  coverImage?: string;
  articleCount: number;
  subscriberCount: number;
}

/**
 * 用户博客数据管理
 * @param userIdOrRef 用户ID，支持传入响应式 Ref 或普通数字
 */
export function useUserBlog(userIdOrRef: number | Ref<number>) {
  const blogArticles = ref<BlogArticle[]>([]);
  const blogColumns = ref<UserColumn[]>([]);
  const articleCategories = ref<ArticleCategory[]>([]);
  const isLoadingArticles = ref(false);
  const isLoadingColumns = ref(false);

  // 统一获取当前 userId 值
  const resolveUserId = () => unref(userIdOrRef);

  // 加载文章分类
  const loadArticleCategories = async () => {
    try {
      const res = await getArticleCategories();
      articleCategories.value = res.data;
    } catch (error) {
      console.error('加载文章分类失败:', error);
    }
  };

  // 加载用户的博客文章
  const loadUserArticles = async () => {
    const uid = resolveUserId();
    if (!uid) return;
    
    try {
      isLoadingArticles.value = true;
      const response = await getUserArticles(uid, {
        page: 1,
        size: 100
      });
      
      if (isApiSuccess(response)) {
        const data = extractApiData(response) as PageResult<ArticleBriefVO>;
        blogArticles.value = data.records.map(article => ({
          id: article.id,
          title: article.title,
          excerpt: article.summary,
          coverImage: article.cover,
          category: article.categoryName || '未分类',
          tags: article.tags.map(t => t.name),
          publishDate: article.createTime,
          views: article.views,
          likes: article.likes,
          comments: article.comments,
          collections: article.collections
        }));
      }
    } catch (error) {
      console.error('加载用户文章失败:', error);
    } finally {
      isLoadingArticles.value = false;
    }
  };

  // 加载用户的专栏
  const loadUserColumns = async () => {
    const uid = resolveUserId();
    if (!uid) return;
    
    try {
      isLoadingColumns.value = true;
      const response = await getUserColumns(uid);
      
      if (isApiSuccess(response)) {
        const data = extractApiData(response) as PersonalColumnVO[];
        blogColumns.value = data.map(column => ({
          id: column.id,
          name: column.name,
          description: column.description,
          coverImage: column.cover,
          articleCount: column.articleCount,
          subscriberCount: column.subscriberCount
        }));
      }
    } catch (error) {
      console.error('加载用户专栏失败:', error);
    } finally {
      isLoadingColumns.value = false;
    }
  };

  // 根据分类名称获取分类对象
  const getCategoryByName = (name: string): ArticleCategory | undefined => {
    return articleCategories.value.find(cat => cat.name === name);
  };

  // 格式化日期
  const formatDate = (dateStr: string) => {
    const date = new Date(dateStr);
    return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
  };

  // 格式化数字
  const formatNumber = (num: number) => {
    if (num >= 1000) {
      return (num / 1000).toFixed(1) + 'k';
    }
    return num.toString();
  };

  return {
    blogArticles,
    blogColumns,
    articleCategories,
    isLoadingArticles,
    isLoadingColumns,
    loadArticleCategories,
    loadUserArticles,
    loadUserColumns,
    getCategoryByName,
    formatDate,
    formatNumber
  };
}
