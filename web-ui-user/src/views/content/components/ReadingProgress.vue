<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue';

// ==================== 数据状态 ====================
const progress = ref(0);

// ==================== 方法 ====================
const updateProgress = () => {
  const windowHeight = window.innerHeight;
  const documentHeight = document.documentElement.scrollHeight;
  const scrollTop = window.scrollY || document.documentElement.scrollTop;
  
  // 计算阅读进度百分比
  const scrollableHeight = documentHeight - windowHeight;
  const scrollPercentage = (scrollTop / scrollableHeight) * 100;
  
  progress.value = Math.min(Math.max(scrollPercentage, 0), 100);
};

// ==================== 生命周期 ====================
onMounted(() => {
  window.addEventListener('scroll', updateProgress);
  updateProgress(); // 初始化
});

onUnmounted(() => {
  window.removeEventListener('scroll', updateProgress);
});
</script>

<template>
  <div class="reading-progress-container">
    <!-- 进度条背景 -->
    <div class="progress-bg"></div>
    
    <!-- 进度条 -->
    <div 
      class="progress-bar"
      :style="{ width: `${progress}%` }"
    ></div>
  </div>
</template>

<style scoped>
.reading-progress-container {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  z-index: 9999;
  pointer-events: none;
}

.progress-bg {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 100%;
  background: rgba(229, 231, 235, 0.3);
}

.dark .progress-bg {
  background: rgba(51, 65, 85, 0.3);
}

.progress-bar {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  background: linear-gradient(90deg, #f43f5e 0%, #ec4899 50%, #f472b6 100%);
  transition: width 0.1s ease-out;
  box-shadow: 0 0 10px rgba(244, 63, 94, 0.5);
}

.dark .progress-bar {
  background: linear-gradient(90deg, #fb7185 0%, #f472b6 50%, #f9a8d4 100%);
  box-shadow: 0 0 10px rgba(251, 113, 133, 0.5);
}
</style>
