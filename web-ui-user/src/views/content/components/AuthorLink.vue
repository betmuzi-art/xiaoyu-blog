<script setup lang="ts">
import { useRouter } from 'vue-router';

interface Props {
  authorId: number;
  authorName: string;
  authorColor: string;
  authorAvatar?: string;
  size?: 'sm' | 'md' | 'lg';
  showName?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  size: 'md',
  showName: true
});

const router = useRouter();

const sizeClasses = {
  sm: 'w-6 h-6 text-xs',
  md: 'w-8 h-8 text-sm',
  lg: 'w-10 h-10 text-base'
};

const goToAuthorSpace = (e: Event) => {
  e.stopPropagation();
  router.push(`/blog/space/${props.authorId}`);
};
</script>

<template>
  <div 
    @click="goToAuthorSpace"
    class="inline-flex items-center gap-2 cursor-pointer group"
  >
    <!-- 头像 -->
    <div 
      v-if="authorAvatar"
      :class="`${sizeClasses[size]} rounded-full overflow-hidden flex-shrink-0 ring-2 ring-transparent group-hover:ring-indigo-500 transition-all`"
    >
      <img :src="authorAvatar" :alt="authorName" class="w-full h-full object-cover" />
    </div>
    <div 
      v-else
      :class="`${sizeClasses[size]} ${authorColor} rounded-full flex items-center justify-center text-white font-bold flex-shrink-0 ring-2 ring-transparent group-hover:ring-indigo-500 transition-all`"
    >
      {{ authorName.charAt(0) }}
    </div>
    
    <!-- 名称 -->
    <span 
      v-if="showName"
      class="text-sm font-semibold text-gray-900 dark:text-white group-hover:text-indigo-600 dark:group-hover:text-indigo-400 transition-colors"
    >
      {{ authorName }}
    </span>
  </div>
</template>
