import { ref } from 'vue';
import type { ToastProps } from '@/types';

interface ToastItem extends ToastProps {
  id: number;
}

const toasts = ref<ToastItem[]>([]);
let nextId = 0;

export function useToast() {
  const show = (props: ToastProps) => {
    const id = nextId++;
    toasts.value.push({ ...props, id });
    
    // 自动移除
    if (props.duration !== 0) {
      setTimeout(() => {
        remove(id);
      }, props.duration || 3000);
    }
  };

  const remove = (id: number) => {
    const index = toasts.value.findIndex(t => t.id === id);
    if (index > -1) {
      toasts.value.splice(index, 1);
    }
  };

  const success = (message: string, duration?: number) => {
    show({ message, type: 'success', duration });
  };

  const error = (message: string, duration?: number) => {
    show({ message, type: 'error', duration });
  };

  const warning = (message: string, duration?: number) => {
    show({ message, type: 'warning', duration });
  };

  const info = (message: string, duration?: number) => {
    show({ message, type: 'info', duration });
  };

  return {
    toasts,
    show,
    remove,
    success,
    error,
    warning,
    info,
  };
}
