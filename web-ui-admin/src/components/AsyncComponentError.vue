<template>
  <div class="async-error">
    <div class="error-icon">!</div>
    <p>组件加载失败，请刷新页面重试</p>
  </div>
</template>

<style scoped>
.async-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 0;
  gap: 12px;
}
.error-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: rgba(220, 38, 38, 0.12);
  color: var(--danger-500);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: bold;
}
.async-error p {
  font-size: 14px;
  color: var(--danger-500);
}
</style>