<template>
  <div class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl shadow-md border border-gray-100 dark:border-slate-700/50 p-5 overflow-hidden relative">
    <!-- Shimmer overlay -->
    <div class="absolute inset-0 -translate-x-full animate-shimmer bg-gradient-to-r from-transparent via-white/20 dark:via-slate-700/20 to-transparent"></div>
    
    <!-- 图标骨架 -->
    <div class="w-12 h-12 bg-gradient-to-br from-gray-200 to-gray-300 dark:from-slate-700 dark:to-slate-600 rounded-xl mb-4"></div>
    
    <!-- 标题骨架 -->
    <div class="space-y-2 mb-3">
      <div class="w-3/4 h-4 bg-gray-200 dark:bg-slate-700 rounded"></div>
      <div class="w-full h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
      <div class="w-5/6 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
    </div>
    
    <!-- 统计信息骨架 -->
    <div class="flex items-center gap-4 mb-4">
      <div class="w-16 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
      <div class="w-16 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
    </div>
    
    <!-- 按钮骨架 -->
    <div class="w-full h-8 bg-gray-200 dark:bg-slate-700 rounded-lg"></div>
  </div>
</template>

<style scoped>
@keyframes shimmer {
  100% {
    transform: translateX(100%);
  }
}

.animate-shimmer {
  animation: shimmer 2s infinite;
}
</style>
