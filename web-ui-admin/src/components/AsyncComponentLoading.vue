<template>
  <div class="async-loading">
    <div class="spinner"></div>
    <p>组件加载中...</p>
  </div>
</template>

<style scoped>
.async-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 0;
  gap: 12px;
}
.spinner {
  width: 40px;
  height: 40px;
  border: 4px solid var(--border-color);
  border-top-color: var(--brand-500);
  border-radius: 50%;
  animation: spin 1s linear infinite;
}
.async-loading p {
  font-size: 14px;
  color: var(--text-muted);
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>