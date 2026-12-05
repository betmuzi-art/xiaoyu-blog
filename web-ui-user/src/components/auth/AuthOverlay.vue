<script setup lang="ts">
import Login from '@/views/auth/Login.vue'
import { useAuthOverlayStore } from '@/stores/authOverlay'

const authOverlay = useAuthOverlayStore()
</script>

<template>
  <Teleport to="body">
    <Transition name="auth-overlay">
      <Login
        v-if="authOverlay.visible"
        overlay
        @close="authOverlay.close()"
      />
    </Transition>
  </Teleport>
</template>

<style scoped>
.auth-overlay-enter-active,
.auth-overlay-leave-active {
  transition: opacity 0.28s ease;
}

.auth-overlay-enter-from,
.auth-overlay-leave-to {
  opacity: 0;
}
</style>
