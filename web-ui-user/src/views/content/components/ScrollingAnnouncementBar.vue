<script setup lang="ts">
import { computed } from 'vue';
import { Megaphone } from 'lucide-vue-next';

interface Announcement {
  id: number | string;
  title?: string;
  content: string;
  date?: string;
}

interface Props {
  announcements: Announcement[];
  duration?: number;
}

const props = withDefaults(defineProps<Props>(), {
  duration: 24
});

const normalizedAnnouncements = computed(() => {
  return props.announcements
    .map((announcement) => ({
      ...announcement,
      content: announcement.content.replace(/\s+/g, ' ').trim()
    }))
    .filter((announcement) => announcement.content.length > 0);
});

const loopGroups = computed(() => [
  normalizedAnnouncements.value,
  normalizedAnnouncements.value
]);
</script>

<template>
  <div
    v-if="normalizedAnnouncements.length > 0"
    class="group relative overflow-hidden rounded-2xl border border-amber-200/70 dark:border-amber-800/40 bg-white/90 dark:bg-slate-800/65 shadow-sm"
  >
    <div class="absolute inset-y-0 left-0 w-16 bg-gradient-to-r from-white via-white/90 to-transparent dark:from-slate-800 dark:via-slate-800/90 dark:to-transparent pointer-events-none z-10"></div>
    <div class="absolute inset-y-0 right-0 w-16 bg-gradient-to-l from-white via-white/90 to-transparent dark:from-slate-800 dark:via-slate-800/90 dark:to-transparent pointer-events-none z-10"></div>

    <div class="relative flex items-center gap-4 px-4 py-3.5 lg:px-5">
      <div class="flex items-center gap-2 px-3 py-1.5 rounded-full bg-amber-50 dark:bg-amber-900/25 border border-amber-100 dark:border-amber-800/40 flex-shrink-0">
        <Megaphone class="w-4 h-4 text-amber-600 dark:text-amber-400" />
        <span class="text-sm font-semibold text-amber-700 dark:text-amber-300">滚动公告</span>
      </div>

      <div class="min-w-0 flex-1 overflow-hidden">
        <div
          class="announcement-track"
          :style="{ '--announcement-duration': `${duration}s` }"
        >
          <div
            v-for="(group, groupIndex) in loopGroups"
            :key="groupIndex"
            class="announcement-group"
          >
            <div
              v-for="announcement in group"
              :key="`${announcement.id}-${groupIndex}`"
              class="announcement-item"
            >
              <span class="inline-flex items-center justify-center w-1.5 h-1.5 rounded-full bg-amber-500 dark:bg-amber-400 flex-shrink-0"></span>
              <span class="text-sm text-gray-700 dark:text-slate-200 font-medium sm:text-[15px]">
                {{ announcement.content }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.announcement-track {
  display: flex;
  align-items: center;
  width: max-content;
  min-width: 100%;
  animation: marquee var(--announcement-duration, 24s) linear infinite;
  will-change: transform;
}

.group:hover .announcement-track {
  animation-play-state: paused;
}

.announcement-item {
  display: inline-flex;
  align-items: center;
  gap: 0.75rem;
  padding-right: 2.5rem;
  white-space: nowrap;
  flex-shrink: 0;
}

.announcement-group {
  display: inline-flex;
  align-items: center;
  min-width: 100%;
  flex-shrink: 0;
}

@keyframes marquee {
  from {
    transform: translateX(0);
  }

  to {
    transform: translateX(-50%);
  }
}

@media (prefers-reduced-motion: reduce) {
  .announcement-track {
    animation: none;
  }
}
</style>
