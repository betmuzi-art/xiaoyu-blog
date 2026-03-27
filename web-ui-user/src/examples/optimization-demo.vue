<script setup lang="ts">
import { ref } from 'vue';
import LazyImage from '@/components/common/LazyImage.vue';

const images = ref([
  { id: 1, url: 'https://picsum.photos/800/600?random=1', title: '示例图片 1' },
  { id: 2, url: 'https://picsum.photos/800/600?random=2', title: '示例图片 2' },
  { id: 3, url: 'https://picsum.photos/800/600?random=3', title: '示例图片 3' }
]);
</script>

<template>
  <div class="p-8 space-y-8">
    <h1 class="text-3xl font-bold">前端优化示例</h1>
    
    <section>
      <h2 class="text-2xl font-semibold mb-4">1. LazyImage 组件（防止 CLS）</h2>
      <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div v-for="img in images" :key="img.id" class="space-y-2">
          <LazyImage
            :src="img.url"
            :width="400"
            :height="300"
            aspect-ratio="4/3"
            :alt="img.title"
            class="rounded-lg shadow-lg"
          />
          <p class="text-sm text-gray-600">{{ img.title }}</p>
        </div>
      </div>
    </section>
    
    <section>
      <h2 class="text-2xl font-semibold mb-4">2. 乐观 UI 更新</h2>
      <p class="text-gray-600">
        请前往聊天页面测试消息发送的乐观 UI 效果。
        在弱网环境下，消息会立即显示，无需等待服务器响应。
      </p>
    </section>
  </div>
</template>
