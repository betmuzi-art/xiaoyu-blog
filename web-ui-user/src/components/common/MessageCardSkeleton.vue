<template>
  <div
    class="relative flex flex-col h-72 p-5 rounded-xl border border-gray-200/60 dark:border-slate-700/50 shadow-md bg-white dark:bg-slate-800/80 dark:backdrop-blur-md overflow-hidden"
  >
    <!-- Shimmer overlay -->
    <div class="absolute inset-0 -translate-x-full animate-shimmer bg-gradient-to-r from-transparent via-white/20 dark:via-slate-700/20 to-transparent z-20 pointer-events-none"></div>

    <!-- 顶部：分类标签骨架 -->
    <div class="flex justify-between items-start mb-4" style="flex-shrink: 0">
      <div class="flex items-center gap-2">
        <div class="w-20 h-7 bg-gray-200 dark:bg-slate-700 rounded-lg"></div>
      </div>
    </div>

    <!-- 内容区域骨架 -->
    <div class="flex-1 min-h-0 space-y-2.5 mb-4">
      <div class="w-full h-4 bg-gray-200 dark:bg-slate-700 rounded"></div>
      <div class="w-5/6 h-4 bg-gray-200 dark:bg-slate-700 rounded"></div>
      <div class="w-4/6 h-4 bg-gray-200 dark:bg-slate-700 rounded"></div>
      <div class="w-3/6 h-4 bg-gray-200 dark:bg-slate-700 rounded"></div>
    </div>

    <!-- 底部：作者信息和互动数据骨架 -->
    <div class="pt-4 border-t border-gray-100 dark:border-slate-700/50 flex items-center justify-between" style="flex-shrink: 0">
      <div class="flex items-center gap-2.5">
        <div class="w-9 h-9 rounded-full bg-gray-200 dark:bg-slate-700"></div>
        <div class="space-y-1.5">
          <div class="w-20 h-3.5 bg-gray-200 dark:bg-slate-700 rounded"></div>
          <div class="w-16 h-2.5 bg-gray-200 dark:bg-slate-700 rounded"></div>
        </div>
      </div>
      <div class="flex items-center gap-2">
        <div class="w-14 h-7 bg-gray-200 dark:bg-slate-700 rounded-lg"></div>
        <div class="w-14 h-7 bg-gray-200 dark:bg-slate-700 rounded-lg"></div>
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
