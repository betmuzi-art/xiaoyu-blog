<script setup lang="ts">
import { ref, onMounted } from 'vue';

interface Props {
  delay?: number;
}

const props = withDefaults(defineProps<Props>(), {
  delay: 0
});

const isVisible = ref(false);

onMounted(() => {
  setTimeout(() => {
    isVisible.value = true;
  }, props.delay);
});
</script>

<template>
  <transition
    name="fade-slide"
    appear
  >
    <div v-if="isVisible">
      <slot />
    </div>
  </transition>
</template>

<style scoped>
.fade-slide-enter-active {
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

.fade-slide-enter-to {
  opacity: 1;
  transform: translateY(0);
}
</style>
