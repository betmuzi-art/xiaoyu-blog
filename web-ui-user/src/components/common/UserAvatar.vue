<script setup lang="ts">
import { ref, computed, watch } from 'vue';
import { getAvatarUrl } from '@/utils/file-helper';
import { useSiteConfigStore } from '@/stores/siteConfig';

import type { User } from '@/types';

// 支持两种使用方式：
// 1. 传入 user 对象
// 2. 传入单独的 props（向后兼容）
interface Props {
  user?: User;
  avatarUrl?: string;
  nickname?: string;
  color?: string;
  size?: number;
}

const props = withDefaults(defineProps<Props>(), {
  size: 40
});

const siteConfigStore = useSiteConfigStore();
const imageLoadError = ref(false);
const imageLoaded = ref(false);
// 默认头像也加载失败时，回退到字母头像
const defaultAvatarError = ref(false);

// 计算实际使用的值（优先使用 user 对象）
const actualAvatarUrl = computed(() => props.user?.avatarUrl || props.avatarUrl);
const actualNickname = computed(() => props.user?.nickname || props.nickname || '?');
const actualColor = computed(() => {
  let color = '';
  
  if (props.user) {
    color = props.user.color || props.user.authorColor || '';
  } else {
    color = props.color || '';
  }
  
  // 如果颜色不是 Tailwind 类名（如 #ff0000），转换为背景色样式
  if (color && color.startsWith('#')) {
    return ''; // 返回空字符串，使用内联样式
  }
  
  // 如果颜色已经是 bg- 开头的类名，直接返回
  if (color && color.startsWith('bg-')) {
    return color;
  }
  
  // 如果颜色是纯色值（如 red, blue），添加 bg- 前缀
  if (color && !color.includes(' ')) {
    return `bg-${color}-500`;
  }
  
  // 默认颜色
  return 'bg-gray-500';
});

// 计算内联样式（用于十六进制颜色）
const inlineStyle = computed(() => {
  let color = '';
  
  if (props.user) {
    color = props.user.color || props.user.authorColor || '';
  } else {
    color = props.color || '';
  }
  
  if (color && color.startsWith('#')) {
    return { backgroundColor: color };
  }
  
  return {};
});

const handleImageError = () => {
  imageLoadError.value = true;
};

const handleImageLoad = () => {
  imageLoaded.value = true;
};

// 获取完整的头像URL
const fullAvatarUrl = computed(() => {
  return getAvatarUrl(actualAvatarUrl.value);
});

// 判断是否应该显示图片
const shouldShowImage = computed(() => {
  return actualAvatarUrl.value && !imageLoadError.value;
});

// 判断是否应该显示默认头像（用户头像加载失败时，且配置了默认头像）
const shouldShowDefaultAvatar = computed(() => {
  return !shouldShowImage.value && siteConfigStore.defaultAvatar && !defaultAvatarError.value;
});

// 监听avatarUrl变化，重置错误状态
watch(() => actualAvatarUrl.value, () => {
  imageLoadError.value = false;
  imageLoaded.value = false;
  defaultAvatarError.value = false;
});
</script>

<template>
  <div class="avatar-wrapper" :class="($attrs.class as any)" :style="{ width: `${size}px`, height: `${size}px` }">
    <!-- 图片头像 -->
    <img 
      v-if="shouldShowImage"
      :src="fullAvatarUrl"
      :alt="actualNickname"
      @error="handleImageError"
      @load="handleImageLoad"
      loading="lazy"
      class="avatar-image"
      :class="{ 'avatar-image-loaded': imageLoaded }"
    />
    
    <!-- 加载中的占位符（在图片加载时显示在图片下方） -->
    <div 
      v-if="shouldShowImage && !imageLoaded"
      :class="['avatar-placeholder', actualColor]"
      :style="inlineStyle"
    >
      <div class="loading-dot"></div>
    </div>
    
    <!-- 字母头像（备用，只在没有图片且没有默认头像时显示） -->
    <div 
      v-if="!shouldShowImage && !shouldShowDefaultAvatar"
      :class="['avatar-fallback', actualColor]"
      :style="{ fontSize: `${size / 2.5}px`, ...inlineStyle }"
    >
      {{ actualNickname.charAt(0) }}
    </div>
    
    <!-- 默认头像（用户头像加载失败时，使用系统配置的默认头像） -->
    <img 
      v-if="shouldShowDefaultAvatar"
      :src="siteConfigStore.defaultAvatar"
      :alt="actualNickname"
      @error="defaultAvatarError = true"
      loading="lazy"
      class="avatar-image avatar-image-loaded"
    />
  </div>
</template>

<style scoped>
.avatar-wrapper {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border-radius: 50%;
  flex-shrink: 0;
  background: transparent;
}

.avatar-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.avatar-image-loaded {
  opacity: 1;
}

.avatar-placeholder {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  animation: pulse 2s cubic-bezier(0.4, 0, 0.6, 1) infinite;
  pointer-events: none;
}

.loading-dot {
  width: 30%;
  height: 30%;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.3);
}

.avatar-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: bold;
  border-radius: 50%;
  line-height: 1;
  user-select: none;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}
</style>
