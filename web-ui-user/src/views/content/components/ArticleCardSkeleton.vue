<template>
  <div class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl shadow-md overflow-hidden border border-gray-100 dark:border-slate-700/50 relative">
    <!-- Shimmer overlay -->
    <div class="absolute inset-0 -translate-x-full animate-shimmer bg-gradient-to-r from-transparent via-white/20 dark:via-slate-700/20 to-transparent"></div>
    
    <!-- 封面图片骨架 -->
    <div class="h-40 bg-gradient-to-br from-gray-200 to-gray-300 dark:from-slate-700 dark:to-slate-600"></div>
    
    <div class="p-4">
      <!-- 作者信息骨架 -->
      <div class="flex items-center gap-2 mb-3">
        <div class="w-8 h-8 rounded-full bg-gray-200 dark:bg-slate-700"></div>
        <div class="flex-1 space-y-1.5">
          <div class="w-24 h-3.5 bg-gray-200 dark:bg-slate-700 rounded"></div>
          <div class="w-20 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
        </div>
        <div class="w-16 h-5 bg-gray-200 dark:bg-slate-700 rounded"></div>
      </div>

      <!-- 标题骨架 -->
      <div class="space-y-2 mb-3">
        <div class="w-full h-4 bg-gray-200 dark:bg-slate-700 rounded"></div>
        <div class="w-4/5 h-4 bg-gray-200 dark:bg-slate-700 rounded"></div>
      </div>

      <!-- 统计信息骨架 -->
      <div class="flex items-center gap-3 mb-3 pb-3 border-b border-gray-100 dark:border-slate-700">
        <div class="w-12 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
        <div class="w-12 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
        <div class="w-12 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
        <div class="w-12 h-3 bg-gray-200 dark:bg-slate-700 rounded"></div>
      </div>

      <!-- 标签骨架 -->
      <div class="flex gap-1.5">
        <div class="w-16 h-5 bg-gray-200 dark:bg-slate-700 rounded"></div>
        <div class="w-20 h-5 bg-gray-200 dark:bg-slate-700 rounded"></div>
      </div>
    </div>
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
