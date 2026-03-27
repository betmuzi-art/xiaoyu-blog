<script setup lang="ts">
import { MessageSquare } from 'lucide-vue-next';
import { useRouter } from 'vue-router';
import { useSiteConfigStore } from '@/stores/siteConfig';

const router = useRouter();
const siteConfigStore = useSiteConfigStore();
</script>

<template>
  <div class="min-h-screen animate-fade-in">
    <div class="max-w-4xl mx-auto p-4 md:p-8">
      <el-button @click="router.back()" class="mb-6 animate-slide-up">返回</el-button>

      <el-card shadow="hover" class="animate-slide-up" style="animation-delay: 0.1s">
        <div class="text-center mb-8">
          <div class="inline-flex items-center gap-3 mb-4">
            <div class="bg-gradient-to-br from-rose-400 to-pink-500 text-white p-4 rounded-2xl shadow-lg">
              <MessageSquare class="w-12 h-12" />
            </div>
            <h1 class="text-4xl font-extrabold text-gray-900 dark:text-white">
              🌸 {{ siteConfigStore.siteName }}
            </h1>
          </div>
          <p class="text-xl text-gray-600 dark:text-slate-400">{{ siteConfigStore.siteDescription }}</p>
        </div>

        <el-divider />

        <div class="space-y-6">
          <div class="animate-slide-up" style="animation-delay: 0.2s">
            <h2 class="text-2xl font-bold text-gray-900 dark:text-white mb-3">关于我们</h2>
            <p class="text-gray-600 dark:text-slate-400 leading-relaxed">
              {{ siteConfigStore.siteName }} 是一个现代化的留言板系统，旨在为用户提供一个简洁、优雅的平台来分享想法、记录灵感。
              我们相信每个人都有独特的见解和创意，值得被记录和分享。
            </p>
          </div>

          <div class="animate-slide-up" style="animation-delay: 0.3s">
            <h2 class="text-2xl font-bold text-gray-900 dark:text-white mb-3">核心功能</h2>
            <el-space direction="vertical" :size="12">
              <div class="flex items-start gap-3">
                <el-tag type="success">✓</el-tag>
                <span class="text-gray-600 dark:text-slate-400">发布和管理留言</span>
              </div>
              <div class="flex items-start gap-3">
                <el-tag type="success">✓</el-tag>
                <span class="text-gray-600 dark:text-slate-400">点赞和评论互动</span>
              </div>
              <div class="flex items-start gap-3">
                <el-tag type="success">✓</el-tag>
                <span class="text-gray-600 dark:text-slate-400">分类和搜索功能</span>
              </div>
              <div class="flex items-start gap-3">
                <el-tag type="success">✓</el-tag>
                <span class="text-gray-600 dark:text-slate-400">个性化颜色主题</span>
              </div>
              <div class="flex items-start gap-3">
                <el-tag type="success">✓</el-tag>
                <span class="text-gray-600 dark:text-slate-400">响应式设计，完美适配移动端</span>
              </div>
            </el-space>
          </div>

          <div class="animate-slide-up" style="animation-delay: 0.4s">
            <h2 class="text-2xl font-bold text-gray-900 dark:text-white mb-3">技术栈</h2>
            <el-space wrap>
              <el-tag>Vue 3</el-tag>
              <el-tag>TypeScript</el-tag>
              <el-tag>Element Plus</el-tag>
              <el-tag>Tailwind CSS</el-tag>
              <el-tag>Pinia</el-tag>
              <el-tag>Vue Router</el-tag>
              <el-tag>Axios</el-tag>
              <el-tag>Vite</el-tag>
            </el-space>
          </div>

          <div class="animate-slide-up" style="animation-delay: 0.5s">
            <h2 class="text-2xl font-bold text-gray-900 dark:text-white mb-3">版本信息</h2>
            <p class="text-gray-600 dark:text-slate-400">当前版本: v1.0.0</p>
            <p class="text-gray-600 dark:text-slate-400">更新时间: 2026-01-26</p>
          </div>

          <div class="animate-slide-up" style="animation-delay: 0.6s">
            <h2 class="text-2xl font-bold text-gray-900 dark:text-white mb-3">联系方式</h2>
            <p v-if="siteConfigStore.contactEmail" class="text-gray-600 dark:text-slate-400 mb-4">
              📧 邮箱：<a :href="'mailto:' + siteConfigStore.contactEmail" class="text-indigo-500 hover:text-indigo-600 transition-colors">{{ siteConfigStore.contactEmail }}</a>
            </p>
            <div class="flex justify-center">
              <img 
                src="/contact-info.png" 
                alt="联系方式" 
                class="max-w-full h-auto rounded-lg shadow-md hover:shadow-xl transition-shadow duration-300"
                style="max-width: 500px;"
              />
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
@keyframes fade-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes slide-up {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-in {
  animation: fade-in 0.3s ease-out;
}

.animate-slide-up {
  opacity: 0;
  animation: slide-up 0.4s cubic-bezier(0.4, 0, 0.2, 1) forwards;
}
</style>
