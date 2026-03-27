<!--
  图片懒加载组件（增强版）
  使用 Intersection Observer API 实现懒加载
  支持宽高占位，防止 CLS（Cumulative Layout Shift）
  
  使用示例：
  <LazyImage
    :src="imageUrl"
    :width="800"
    :height="600"
    alt="描述"
  />
  
  或使用宽高比：
  <LazyImage
    :src="imageUrl"
    aspect-ratio="16/9"
    alt="描述"
  />
-->

<script setup lang="ts">
import { ref, computed } from 'vue';
import { useIntersectionObserver } from '@vueuse/core';

interface Props {
  /** 图片地址 */
  src: string;
  /** 占位图地址 */
  placeholder?: string;
  /** 图片描述 */
  alt?: string;
  /** 图片类名 */
  class?: string;
  /** 图片宽度（px），用于防止 CLS */
  width?: number | string;
  /** 图片高度（px），用于防止 CLS */
  height?: number | string;
  /** 宽高比（如 "16/9" 或 "1/1"），优先级低于 width/height */
  aspectRatio?: string;
  /** 是否显示骨架屏动画 */
  skeleton?: boolean;
  /** 图片对象适配方式 */
  objectFit?: 'contain' | 'cover' | 'fill' | 'none' | 'scale-down';
}

const props = withDefaults(defineProps<Props>(), {
  placeholder: 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Crect fill="%23f0f0f0" width="100" height="100"/%3E%3C/svg%3E',
  alt: '',
  class: '',
  skeleton: true,
  objectFit: 'cover'
});

// 计算容器样式，防止 CLS
const containerStyle = computed(() => {
  const style: Record<string, string> = {};
  
  if (props.width) {
    style.width = typeof props.width === 'number' ? `${props.width}px` : props.width;
  }
  
  if (props.height) {
    style.height = typeof props.height === 'number' ? `${props.height}px` : props.height;
  } else if (props.aspectRatio) {
    // 使用 aspect-ratio CSS 属性
    style.aspectRatio = props.aspectRatio;
  }
  
  return style;
});

const imageRef = ref<HTMLImageElement>();
const containerRef = ref<HTMLDivElement>();
const isVisible = ref(false);
const isLoaded = ref(false);
const hasError = ref(false);

// 使用 Intersection Observer 监听图片是否进入视口
useIntersectionObserver(
  containerRef,
  (entries) => {
    const entry = entries[0];
    if (entry && entry.isIntersecting && !isVisible.value) {
      isVisible.value = true;
    }
  },
  {
    threshold: 0.1, // 图片 10% 进入视口时触发
    rootMargin: '50px' // 提前 50px 开始加载
  }
);

const handleLoad = () => {
  isLoaded.value = true;
};

const handleError = () => {
  hasError.value = true;
  console.error('[LazyImage] 图片加载失败:', props.src);
};
</script>

<template>
  <div 
    ref="containerRef"
    class="lazy-image-container"
    :style="containerStyle"
  >
    <!-- 骨架屏占位 -->
    <div 
      v-if="skeleton && !isLoaded && !hasError"
      class="lazy-image-skeleton"
      :class="{ 'skeleton-animate': isVisible }"
    />
    
    <!-- 实际图片 -->
    <img
      ref="imageRef"
      :src="isVisible ? src : placeholder"
      :alt="alt"
      :class="[
        'lazy-image',
        props.class,
        {
          'lazy-image-loading': isVisible && !isLoaded && !hasError,
          'lazy-image-loaded': isLoaded,
          'lazy-image-error': hasError
        }
      ]"
      :style="{ objectFit }"
      @load="handleLoad"
      @error="handleError"
    />
    
    <!-- 错误提示 -->
    <div v-if="hasError" class="lazy-image-error-text">
      <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <rect x="3" y="3" width="18" height="18" rx="2" ry="2"/>
        <circle cx="8.5" cy="8.5" r="1.5"/>
        <polyline points="21 15 16 10 5 21"/>
      </svg>
      <span>加载失败</span>
    </div>
  </div>
</template>

<style scoped>
.lazy-image-container {
  position: relative;
  display: inline-block;
  overflow: hidden;
  background-color: #f5f5f5;
}

.lazy-image {
  width: 100%;
  height: 100%;
  display: block;
  transition: opacity 0.3s ease-in-out;
}

.lazy-image-skeleton {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
}

.skeleton-animate {
  animation: skeleton-loading 1.5s ease-in-out infinite;
}

@keyframes skeleton-loading {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}

.lazy-image-loading {
  opacity: 0;
}

.lazy-image-loaded {
  opacity: 1;
}

.lazy-image-error {
  opacity: 0;
}

.lazy-image-error-text {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: #999;
  font-size: 14px;
}

.lazy-image-error-text svg {
  opacity: 0.5;
}
</style>
