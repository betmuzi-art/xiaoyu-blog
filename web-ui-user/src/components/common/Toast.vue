<script setup lang="ts">
import { ref, watch } from 'vue';
import { CheckCircle, XCircle, AlertCircle, Info } from 'lucide-vue-next';

export interface ToastProps {
  message: string;
  type?: 'success' | 'error' | 'warning' | 'info';
  duration?: number;
}

const props = withDefaults(defineProps<ToastProps>(), {
  type: 'info',
  duration: 3000,
});

const emit = defineEmits(['close']);
const visible = ref(true);

const icons = {
  success: CheckCircle,
  error: XCircle,
  warning: AlertCircle,
  info: Info,
};

const colors = {
  success: 'bg-green-50 text-green-800 border-green-200',
  error: 'bg-red-50 text-red-800 border-red-200',
  warning: 'bg-yellow-50 text-yellow-800 border-yellow-200',
  info: 'bg-blue-50 text-blue-800 border-blue-200',
};

watch(visible, (val) => {
  if (!val) {
    setTimeout(() => emit('close'), 300);
  }
});

if (props.duration > 0) {
  setTimeout(() => {
    visible.value = false;
  }, props.duration);
}
</script>

<template>
  <Transition name="toast">
    <div 
      v-if="visible"
      :class="['flex items-center gap-3 px-4 py-3 rounded-xl border shadow-lg', colors[type]]"
    >
      <component :is="icons[type]" class="w-5 h-5 flex-shrink-0" />
      <p class="text-sm font-medium">{{ message }}</p>
      <button @click="visible = false" class="ml-auto text-current opacity-60 hover:opacity-100">
        <XCircle class="w-4 h-4" />
      </button>
    </div>
  </Transition>
</template>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: all 0.3s ease;
}

.toast-enter-from {
  opacity: 0;
  transform: translateY(-20px);
}

.toast-leave-to {
  opacity: 0;
  transform: translateX(100px);
}
</style>
