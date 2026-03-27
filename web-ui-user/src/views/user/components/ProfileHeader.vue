<script setup lang="ts">
import { Sparkles, ArrowLeft } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import type { UserInfo } from '@/types';

interface Props {
  user: UserInfo;
  showBackButton?: boolean;
  gradientColors?: string;
}

const props = withDefaults(defineProps<Props>(), {
  showBackButton: false,
  gradientColors: 'from-indigo-500 via-purple-500 to-pink-500 dark:from-indigo-600 dark:via-purple-600 dark:to-pink-600'
});

const emit = defineEmits<{
  back: [];
}>();
</script>

<template>
  <div class="profile-header relative">
    <!-- 渐变背景 -->
    <div :class="['cover-area absolute inset-0 bg-gradient-to-br', gradientColors]">
      <!-- 装饰性圆形 -->
      <div class="absolute top-10 right-10 w-32 h-32 bg-white/20 rounded-full blur-3xl animate-float"></div>
      <div class="absolute bottom-10 left-10 w-40 h-40 bg-white/10 rounded-full blur-3xl animate-float-delayed"></div>
    </div>

    <!-- 返回按钮 -->
    <div v-if="showBackButton" class="relative z-10 px-4 pt-4">
      <button
        @click="emit('back')"
        class="w-10 h-10 bg-white/20 backdrop-blur-md rounded-full flex items-center justify-center text-white hover:bg-white/30 transition-all"
      >
        <ArrowLeft class="w-5 h-5" />
      </button>
    </div>

    <!-- 内容容器 -->
    <div :class="['relative px-4 pb-20', showBackButton ? 'pt-4' : 'pt-8']">
      <!-- 用户信息区 - 居中布局 -->
      <div class="flex flex-col items-center">
        <!-- 头像 -->
        <div :class="['avatar-wrapper relative z-10 mb-4', showBackButton ? 'mt-6' : 'mt-10']">
          <div class="avatar-ring w-24 h-24 rounded-full bg-gradient-to-br from-white to-gray-100 dark:from-slate-700 dark:to-slate-800 p-1 shadow-2xl">
            <div class="w-full h-full border-4 border-white dark:border-slate-900 rounded-full overflow-hidden">
              <UserAvatar :user="user" :size="88" />
            </div>
          </div>
          <!-- 装饰性徽章 -->
          <div v-if="!showBackButton" class="absolute -bottom-1 -right-1 w-8 h-8 bg-gradient-to-br from-yellow-400 to-orange-500 rounded-full flex items-center justify-center shadow-lg border-2 border-white dark:border-slate-900">
            <Sparkles class="w-4 h-4 text-white" />
          </div>
        </div>

        <!-- 用户信息 -->
        <h3 class="text-2xl font-bold text-white mb-1 drop-shadow-md">
          {{ user.nickname }}
        </h3>
        <p class="text-white/90 text-sm mb-3 drop-shadow-md">
          @{{ user.username }}
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-header {
  position: relative;
  overflow: hidden;
}

.cover-area {
  height: 200px;
}

/* 头像环动画 */
.avatar-ring {
  animation: avatar-glow 3s ease-in-out infinite;
}

@keyframes avatar-glow {
  0%, 100% {
    box-shadow: 0 0 20px rgba(99, 102, 241, 0.3), 0 0 40px rgba(139, 92, 246, 0.2);
  }
  50% {
    box-shadow: 0 0 30px rgba(99, 102, 241, 0.5), 0 0 60px rgba(139, 92, 246, 0.3);
  }
}

/* 浮动动画 */
@keyframes float {
  0%, 100% {
    transform: translateY(0) scale(1);
  }
  50% {
    transform: translateY(-20px) scale(1.1);
  }
}

@keyframes float-delayed {
  0%, 100% {
    transform: translateY(0) scale(1);
  }
  50% {
    transform: translateY(20px) scale(0.9);
  }
}

.animate-float {
  animation: float 6s ease-in-out infinite;
}

.animate-float-delayed {
  animation: float-delayed 8s ease-in-out infinite;
}
</style>
