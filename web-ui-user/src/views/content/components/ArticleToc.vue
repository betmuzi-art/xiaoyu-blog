<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue';
import { List, ChevronRight } from 'lucide-vue-next';

// ==================== Props ====================
interface Props {
  content: string;
  inline?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  inline: false,
});

// ==================== 数据状态 ====================
interface TocItem {
  id: string;
  text: string;
  level: number;
}

const tocItems = ref<TocItem[]>([]);
const activeId = ref<string>('');
const isExpanded = ref(true);
const isVisible = ref(false);

// ==================== 计算属性 ====================
const hasToc = computed(() => tocItems.value.length > 0);

// ==================== 方法 ====================

// 从 HTML 内容中提取标题
const extractHeadings = () => {
  const tempDiv = document.createElement('div');
  tempDiv.innerHTML = props.content;
  
  const headings = tempDiv.querySelectorAll('h1, h2, h3, h4, h5, h6');
  const items: TocItem[] = [];
  
  headings.forEach((heading, index) => {
    const level = parseInt(heading.tagName.substring(1));
    const text = heading.textContent || '';
    
    // 生成唯一 ID
    let id = heading.id;
    if (!id) {
      id = `heading-${index}-${text.replace(/\s+/g, '-').toLowerCase()}`;
    }
    
    items.push({ id, text, level });
  });
  
  tocItems.value = items;
};

// 为实际 DOM 中的标题添加 ID
const addHeadingIds = () => {
  const articleContent = document.querySelector('.prose');
  if (!articleContent) return;
  
  const headings = articleContent.querySelectorAll('h1, h2, h3, h4, h5, h6');
  
  headings.forEach((heading, index) => {
    if (!heading.id) {
      const text = heading.textContent || '';
      heading.id = `heading-${index}-${text.replace(/\s+/g, '-').toLowerCase()}`;
    }
  });
};

// 滚动到指定标题
const scrollToHeading = (id: string) => {
  const element = document.getElementById(id);
  if (element) {
    const offset = 100; // 顶部偏移量
    const elementPosition = element.getBoundingClientRect().top;
    const offsetPosition = elementPosition + window.scrollY - offset;
    
    window.scrollTo({
      top: offsetPosition,
      behavior: 'smooth'
    });
  }
};

// 更新当前激活的标题
const updateActiveHeading = () => {
  const headings = tocItems.value.map(item => {
    const element = document.getElementById(item.id);
    if (element) {
      const rect = element.getBoundingClientRect();
      return {
        id: item.id,
        top: rect.top
      };
    }
    return null;
  }).filter(Boolean);
  
  // 找到最接近顶部的标题
  const current = headings.find(h => h && h.top >= 0 && h.top <= 200);
  
  if (current) {
    activeId.value = current.id;
  } else if (headings.length > 0) {
    // 如果没有在视口内的，找最后一个在上方的
    const aboveViewport = headings.filter(h => h && h.top < 0);
    if (aboveViewport.length > 0) {
      activeId.value = aboveViewport[aboveViewport.length - 1]!.id;
    }
  }
};

// 检查滚动位置，决定是否显示目录
const checkScrollPosition = () => {
  const scrollTop = window.scrollY || document.documentElement.scrollTop;
  isVisible.value = scrollTop > 400; // 滚动超过 400px 后显示
};

// 处理滚动事件
const handleScroll = () => {
  updateActiveHeading();
  checkScrollPosition();
};

// 切换展开/收起
const toggleExpand = () => {
  isExpanded.value = !isExpanded.value;
};

// ==================== 生命周期 ====================
onMounted(() => {
  extractHeadings();
  
  // 等待 DOM 更新后添加 ID
  setTimeout(() => {
    addHeadingIds();
    updateActiveHeading();
    checkScrollPosition();
  }, 100);
  
  window.addEventListener('scroll', handleScroll);
});

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll);
});

// 监听内容变化
watch(() => props.content, () => {
  extractHeadings();
  setTimeout(() => {
    addHeadingIds();
  }, 100);
});
</script>

<template>
  <transition :name="props.inline ? '' : 'fade-slide'">
    <div 
      v-if="hasToc && (props.inline || isVisible)"
      class="article-toc"
      :class="{ 'collapsed': !isExpanded, 'toc-inline': props.inline }"
    >
      <!-- 头部 -->
      <div class="toc-header" @click="toggleExpand">
        <div class="flex items-center gap-2">
          <List class="w-5 h-5 text-indigo-600 dark:text-indigo-400" />
          <h3 class="text-lg font-bold text-gray-900 dark:text-white">目录</h3>
        </div>
        <ChevronRight 
          class="w-5 h-5 text-gray-400 transition-transform duration-300"
          :class="{ 'rotate-90': isExpanded }"
        />
      </div>
      
      <!-- 目录列表 -->
      <transition name="expand">
        <div v-show="isExpanded" class="toc-content">
          <nav class="toc-nav">
            <a
              v-for="item in tocItems"
              :key="item.id"
              :href="`#${item.id}`"
              :class="[
                'toc-item',
                `level-${item.level}`,
                { 'active': activeId === item.id }
              ]"
              @click.prevent="scrollToHeading(item.id)"
            >
              <span class="toc-bullet"></span>
              <span class="toc-text">{{ item.text }}</span>
            </a>
          </nav>
        </div>
      </transition>
    </div>
  </transition>
</template>

<style scoped>
.article-toc {
  position: fixed;
  top: 120px;
  right: 2rem;
  width: 280px;
  max-height: calc(100vh - 160px);
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-radius: 1rem;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
  border: 1px solid rgba(229, 231, 235, 0.5);
  overflow: hidden;
  z-index: 40;
  transition: all 0.3s ease;
}

.dark .article-toc {
  background: rgba(30, 41, 59, 0.95);
  border-color: rgba(51, 65, 85, 0.5);
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
}

.article-toc.collapsed {
  width: auto;
}

.toc-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 1rem 1.25rem;
  cursor: pointer;
  border-bottom: 1px solid rgba(229, 231, 235, 0.5);
  transition: background-color 0.2s;
}

.dark .toc-header {
  border-bottom-color: rgba(51, 65, 85, 0.5);
}

.toc-header:hover {
  background: rgba(249, 250, 251, 0.5);
}

.dark .toc-header:hover {
  background: rgba(51, 65, 85, 0.3);
}

.toc-content {
  max-height: calc(100vh - 220px);
  overflow-y: auto;
  padding: 0.5rem 0;
}

/* 自定义滚动条 */
.toc-content::-webkit-scrollbar {
  width: 6px;
}

.toc-content::-webkit-scrollbar-track {
  background: transparent;
}

.toc-content::-webkit-scrollbar-thumb {
  background: rgba(156, 163, 175, 0.3);
  border-radius: 3px;
}

.toc-content::-webkit-scrollbar-thumb:hover {
  background: rgba(156, 163, 175, 0.5);
}

.toc-nav {
  display: flex;
  flex-direction: column;
}

.toc-item {
  display: flex;
  align-items: flex-start;
  gap: 0.5rem;
  padding: 0.5rem 1.25rem;
  color: #6b7280;
  font-size: 0.875rem;
  line-height: 1.5;
  text-decoration: none;
  transition: all 0.2s;
  position: relative;
}

.dark .toc-item {
  color: #94a3b8;
}

.toc-item:hover {
  color: #f43f5e;
  background: rgba(244, 63, 94, 0.05);
}

.dark .toc-item:hover {
  color: #fb7185;
  background: rgba(251, 113, 133, 0.1);
}

.toc-item.active {
  color: #f43f5e;
  font-weight: 600;
  background: linear-gradient(90deg, rgba(244, 63, 94, 0.1) 0%, transparent 100%);
}

.dark .toc-item.active {
  color: #fb7185;
  background: linear-gradient(90deg, rgba(251, 113, 133, 0.15) 0%, transparent 100%);
}

.toc-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: linear-gradient(180deg, #f43f5e 0%, #ec4899 100%);
  border-radius: 0 2px 2px 0;
}

.dark .toc-item.active::before {
  background: linear-gradient(180deg, #fb7185 0%, #f472b6 100%);
}

.toc-bullet {
  flex-shrink: 0;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  margin-top: 0.5rem;
  opacity: 0.5;
  transition: all 0.2s;
}

.toc-item:hover .toc-bullet,
.toc-item.active .toc-bullet {
  opacity: 1;
  transform: scale(1.3);
}

.toc-text {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

/* 不同级别的缩进 */
.toc-item.level-1 {
  padding-left: 1.25rem;
}

.toc-item.level-2 {
  padding-left: 1.75rem;
  font-size: 0.8125rem;
}

.toc-item.level-3 {
  padding-left: 2.25rem;
  font-size: 0.8125rem;
}

.toc-item.level-4 {
  padding-left: 2.75rem;
  font-size: 0.75rem;
}

.toc-item.level-5,
.toc-item.level-6 {
  padding-left: 3.25rem;
  font-size: 0.75rem;
}

/* 动画 */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateX(20px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(20px);
}

.expand-enter-active,
.expand-leave-active {
  transition: all 0.3s ease;
  overflow: hidden;
}

.expand-enter-from,
.expand-leave-to {
  max-height: 0;
  opacity: 0;
}

.expand-enter-to,
.expand-leave-from {
  max-height: 1000px;
  opacity: 1;
}

/* 响应式设计 */
@media (max-width: 1536px) {
  .article-toc:not(.toc-inline) {
    right: 1rem;
    width: 260px;
  }
}

@media (max-width: 1280px) {
  .article-toc:not(.toc-inline) {
    display: none;
  }
}

/* 内联模式：不使用 fixed 定位 */
.article-toc.toc-inline {
  position: static;
  width: 100%;
  max-height: none;
  border-radius: 1rem;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
}

.article-toc.toc-inline .toc-content {
  max-height: 60vh;
}
</style>
