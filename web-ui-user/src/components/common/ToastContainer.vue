<script setup lang="ts">
import Toast, { type ToastProps } from './Toast.vue';
import { useToast } from '@/composables/useToast';

const { toasts, remove } = useToast();
</script>

<template>
  <div class="fixed top-4 right-4 z-[100] flex flex-col gap-2 pointer-events-none">
    <div v-for="toast in toasts" :key="toast.id" class="pointer-events-auto">
      <Toast 
        :message="toast.message"
        :type="toast.type"
        :duration="toast.duration"
        @close="remove(toast.id)"
      />
    </div>
  </div>
</template>
