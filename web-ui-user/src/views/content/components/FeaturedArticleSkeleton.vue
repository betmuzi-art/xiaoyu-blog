<template>
  <div class="relative h-96 bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-2xl shadow-sm overflow-hidden border border-gray-100 dark:border-slate-700/50">
    <!-- 微光扫过效果 -->
    <div class="absolute inset-0 -translate-x-full animate-shimmer bg-gradient-to-r from-transparent via-white/40 dark:via-white/10 to-transparent z-10"></div>
    
    <!-- 背景骨架 - 白天用浅色，暗色用深色 -->
    <div class="absolute inset-0 bg-gradient-to-br from-gray-100 to-gray-200 dark:from-slate-700 dark:to-slate-600"></div>
    
    <!-- 内容骨架 - 白天用浅色半透明遮罩 -->
    <div class="absolute inset-0 bg-gradient-to-t from-white/90 via-white/40 to-transparent dark:from-black/80 dark:via-black/40 dark:to-transparent">
      <div class="absolute bottom-0 left-0 right-0 p-8">
        <!-- 分类标签骨架 -->
        <div class="w-20 h-6 bg-gray-200 dark:bg-white/20 rounded-lg mb-4 animate-pulse"></div>
        
        <!-- 标题骨架 -->
        <div class="space-y-3 mb-4">
          <div class="w-3/4 h-6 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
          <div class="w-1/2 h-6 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
        </div>
        
        <!-- 摘要骨架 -->
        <div class="space-y-2 mb-6">
          <div class="w-full h-4 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
          <div class="w-5/6 h-4 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
        </div>
        
        <!-- 底部信息骨架 -->
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 rounded-full bg-gray-200 dark:bg-white/20 animate-pulse"></div>
            <div class="space-y-2">
              <div class="w-24 h-3 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
              <div class="w-20 h-3 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
            </div>
          </div>
          <div class="flex gap-4">
            <div class="w-16 h-4 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
            <div class="w-16 h-4 bg-gray-200 dark:bg-white/20 rounded animate-pulse"></div>
          </div>
        </div>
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
  animation: shimmer 2.5s infinite;
}
</style>
