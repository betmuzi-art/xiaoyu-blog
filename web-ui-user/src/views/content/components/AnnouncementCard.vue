<script setup lang="ts">
import { Megaphone } from 'lucide-vue-next';

interface Announcement {
  id: number;
  title: string;
  content: string;
  date: string;
}

interface Props {
  announcements: Announcement[];
}

const props = defineProps<Props>();
</script>

<template>
  <div class="bg-amber-50/80 dark:bg-amber-900/10 rounded-xl border border-amber-200/60 dark:border-amber-800/30 p-4">
    <div class="flex items-start gap-3">
      <div class="p-1.5 bg-amber-100 dark:bg-amber-900/30 rounded-lg flex-shrink-0 mt-0.5">
        <Megaphone class="w-4 h-4 text-amber-600 dark:text-amber-400" />
      </div>
      <div class="flex-1 min-w-0">
        <div
          v-for="announcement in announcements"
          :key="announcement.id"
        >
          <p class="text-sm text-amber-900 dark:text-amber-200 leading-relaxed">
            {{ announcement.content }}
          </p>
        </div>
      </div>
    </div>
  </div>
</template>
