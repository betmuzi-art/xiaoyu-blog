<template>
  <div class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl sm:rounded-2xl shadow-sm overflow-hidden border border-gray-100/80 dark:border-slate-700/40 relative">
    <!-- 微光效果 -->
    <div class="absolute inset-0 -translate-x-full animate-shimmer bg-gradient-to-r from-transparent via-white/20 dark:via-slate-700/20 to-transparent z-20 pointer-events-none"></div>

    <div class="flex">
      <!-- 封面骨架 -->
      <div class="w-[8.75rem] aspect-[7/8] sm:w-52 md:w-60 sm:aspect-auto sm:h-auto sm:min-h-[10rem] bg-gradient-to-br from-gray-100 to-gray-200 dark:from-slate-700 dark:to-slate-600 flex-shrink-0"></div>

      <div class="flex-1 p-3.5 sm:p-5 flex flex-col justify-between min-w-0">
        <!-- 顶部 -->
        <div>
          <div class="flex items-center gap-1.5 sm:gap-2 mb-2 sm:mb-2.5">
            <div class="w-12 sm:w-14 h-4.5 sm:h-5 bg-gray-100 dark:bg-slate-700 rounded-full"></div>
            <div class="w-14 sm:w-16 h-3 bg-gray-100 dark:bg-slate-700 rounded"></div>
          </div>
          <!-- 标题骨架 -->
          <div class="space-y-1.5 sm:space-y-2 mb-2.5 sm:mb-3">
            <div class="w-full h-4.5 sm:h-5 bg-gray-100 dark:bg-slate-700 rounded"></div>
            <div class="w-3/4 sm:w-3/5 h-4.5 sm:h-5 bg-gray-100 dark:bg-slate-700 rounded"></div>
          </div>
          <!-- 摘要骨架 -->
          <div class="space-y-1.5 mb-2.5 sm:mb-3">
            <div class="w-full h-3 sm:h-3.5 bg-gray-50 dark:bg-slate-700/60 rounded"></div>
            <div class="w-4/5 h-3 sm:h-3.5 bg-gray-50 dark:bg-slate-700/60 rounded"></div>
          </div>
        </div>

        <!-- 底部 -->
        <div class="flex flex-wrap items-center justify-between gap-2 pt-2.5 sm:pt-3 border-t border-gray-50 dark:border-slate-700/40">
          <div class="flex items-center gap-2">
            <div class="w-6.5 h-6.5 sm:w-7 sm:h-7 rounded-full bg-gray-100 dark:bg-slate-700"></div>
            <div class="w-14 sm:w-16 h-3 sm:h-3.5 bg-gray-100 dark:bg-slate-700 rounded"></div>
          </div>
          <div class="flex items-center gap-2.5 sm:gap-3">
            <div class="w-8 sm:w-10 h-3 bg-gray-100 dark:bg-slate-700 rounded"></div>
            <div class="w-8 sm:w-10 h-3 bg-gray-100 dark:bg-slate-700 rounded"></div>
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
  animation: shimmer 2s infinite;
}
</style>
