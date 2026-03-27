<script setup lang="ts">
type StatusTone = 'brand' | 'danger' | 'neutral'

withDefaults(defineProps<{
  code?: string
  title: string
  description?: string
  tone?: StatusTone
  fullscreen?: boolean
}>(), {
  code: '',
  description: '',
  tone: 'brand',
  fullscreen: false
})
</script>

<template>
  <div :class="['status-page', { 'status-page--fullscreen': fullscreen }]">
    <div class="status-page__ornament status-page__ornament--left"></div>
    <div class="status-page__ornament status-page__ornament--right"></div>

    <section :class="['status-page__card', `status-page__card--${tone}`]">
      <div :class="['status-page__icon', `status-page__icon--${tone}`]">
        <slot name="icon" />
      </div>

      <p v-if="code" :class="['status-page__code', `status-page__code--${tone}`]">
        {{ code }}
      </p>

      <h1 class="status-page__title">{{ title }}</h1>
      <p v-if="description" class="status-page__description">{{ description }}</p>

      <div v-if="$slots.default" class="status-page__body">
        <slot />
      </div>

      <div v-if="$slots.actions" class="status-page__actions">
        <slot name="actions" />
      </div>
    </section>
  </div>
</template>

<style scoped>
.status-page {
  position: relative;
  min-height: calc(100vh - 9rem);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem 1rem;
  overflow: hidden;
}

.status-page--fullscreen {
  min-height: 100vh;
}

.status-page__ornament {
  position: absolute;
  width: 18rem;
  height: 18rem;
  border-radius: 9999px;
  filter: blur(48px);
  opacity: 0.18;
  pointer-events: none;
}

.status-page__ornament--left {
  top: 8%;
  left: -6rem;
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.4), rgba(var(--theme-color-rgb), 0.15));
}

.status-page__ornament--right {
  right: -5rem;
  bottom: 10%;
  background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.16), rgba(148, 163, 184, 0.18));
}

.status-page__card {
  position: relative;
  z-index: 1;
  width: min(100%, 42rem);
  padding: 2.25rem 2rem;
  border-radius: 1.75rem;
  border: 1px solid rgba(var(--theme-color-rgb), 0.12);
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.08);
  backdrop-filter: blur(18px);
  text-align: center;
}

.dark .status-page__card {
  border-color: rgba(71, 85, 105, 0.5);
  background: rgba(30, 41, 59, 0.78);
  box-shadow: 0 28px 60px rgba(2, 6, 23, 0.42);
}

.status-page__icon {
  width: 4.5rem;
  height: 4.5rem;
  margin: 0 auto 1rem;
  border-radius: 1.5rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.status-page__icon--brand {
  background: rgba(var(--theme-color-rgb), 0.12);
  color: var(--theme-color);
  box-shadow: 0 16px 36px rgba(var(--theme-color-rgb), 0.18);
}

.dark .status-page__icon--brand {
  background: rgba(var(--theme-color-rgb), 0.22);
}

.status-page__icon--danger {
  background: rgba(239, 68, 68, 0.12);
  color: #ef4444;
  box-shadow: 0 16px 36px rgba(239, 68, 68, 0.16);
}

.dark .status-page__icon--danger {
  background: rgba(239, 68, 68, 0.22);
  color: #fca5a5;
}

.status-page__icon--neutral {
  background: rgba(148, 163, 184, 0.16);
  color: #475569;
}

.dark .status-page__icon--neutral {
  background: rgba(71, 85, 105, 0.6);
  color: #cbd5e1;
}

.status-page__code {
  margin: 0;
  font-size: 3rem;
  font-weight: 800;
  line-height: 1;
}

.status-page__code--brand {
  color: var(--theme-color);
}

.status-page__code--danger {
  color: #ef4444;
}

.dark .status-page__code--danger {
  color: #fca5a5;
}

.status-page__code--neutral {
  color: #334155;
}

.dark .status-page__code--neutral {
  color: #e2e8f0;
}

.status-page__title {
  margin: 0.85rem 0 0;
  font-size: 1.75rem;
  line-height: 1.25;
  font-weight: 800;
  color: #0f172a;
}

.dark .status-page__title {
  color: #f8fafc;
}

.status-page__description {
  max-width: 30rem;
  margin: 0.85rem auto 0;
  font-size: 0.98rem;
  line-height: 1.7;
  color: #64748b;
}

.dark .status-page__description {
  color: #94a3b8;
}

.status-page__body {
  margin-top: 1.5rem;
}

.status-page__actions {
  margin-top: 1.75rem;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.75rem;
}

@media (max-width: 640px) {
  .status-page {
    padding: 1.25rem;
  }

  .status-page__card {
    padding: 1.75rem 1.25rem;
    border-radius: 1.5rem;
  }

  .status-page__title {
    font-size: 1.5rem;
  }

  .status-page__code {
    font-size: 2.5rem;
  }
}
</style>
