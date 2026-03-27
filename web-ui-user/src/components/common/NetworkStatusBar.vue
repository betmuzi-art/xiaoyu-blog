<script setup lang="ts">
import { computed } from 'vue';
import { useNetworkStore, NetworkStatus, SocketStatus } from '@/stores/network';
import { WifiOff, Wifi, RefreshCw, AlertCircle, CheckCircle } from 'lucide-vue-next';

const networkStore = useNetworkStore();

/**
 * 状态栏样式
 */
const statusBarClass = computed(() => {
  const baseClass = 'fixed top-4 right-4 z-50 px-4 py-3 text-sm font-medium text-white transition-all duration-300 transform rounded-lg shadow-lg max-w-sm';
  
  // 离线状态
  if (networkStore.networkStatus === NetworkStatus.OFFLINE) {
    return `${baseClass} bg-red-500 translate-x-0 opacity-100`;
  }
  
  // WebSocket 重连中
  if (networkStore.isSocketReconnecting) {
    return `${baseClass} bg-yellow-500 translate-x-0 opacity-100`;
  }
  
  // 慢速网络
  if (networkStore.networkStatus === NetworkStatus.SLOW) {
    return `${baseClass} bg-orange-500 translate-x-0 opacity-100`;
  }
  
  // 自定义提示
  if (networkStore.showNetworkToast) {
    return `${baseClass} bg-blue-500 translate-x-0 opacity-100`;
  }
  
  // 隐藏状态栏
  return `${baseClass} translate-x-full opacity-0 pointer-events-none`;
});

/**
 * 状态图标
 */
const StatusIcon = computed(() => {
  if (networkStore.networkStatus === NetworkStatus.OFFLINE) {
    return WifiOff;
  }
  if (networkStore.isSocketReconnecting) {
    return RefreshCw;
  }
  if (networkStore.networkStatus === NetworkStatus.SLOW) {
    return AlertCircle;
  }
  return Wifi;
});

/**
 * 状态消息
 */
const statusMessage = computed(() => {
  // 自定义消息优先
  if (networkStore.showNetworkToast && networkStore.networkMessage) {
    return networkStore.networkMessage;
  }
  
  // 离线状态
  if (networkStore.networkStatus === NetworkStatus.OFFLINE) {
    return '网络已断开，请检查网络连接';
  }
  
  // WebSocket 重连中
  if (networkStore.isSocketReconnecting) {
    const attemptText = networkStore.maxReconnectAttempts === Infinity 
      ? `第 ${networkStore.reconnectAttempts} 次`
      : `第 ${networkStore.reconnectAttempts}/${networkStore.maxReconnectAttempts} 次`;
    return `网络不稳，正在重连... (${attemptText})`;
  }
  
  // 慢速网络
  if (networkStore.networkStatus === NetworkStatus.SLOW) {
    return `网络较慢 (延迟 ${networkStore.latency}ms)，请耐心等待`;
  }
  
  return '';
});

/**
 * 是否显示关闭按钮
 */
const showCloseButton = computed(() => {
  return networkStore.showNetworkToast;
});

/**
 * 关闭提示
 */
const handleClose = () => {
  networkStore.hideToast();
};
</script>

<template>
  <div :class="statusBarClass">
    <div class="flex items-start justify-between gap-3">
      <div class="flex items-start gap-2 flex-1">
        <!-- 状态图标 -->
        <component 
          :is="StatusIcon" 
          :class="[
            'w-5 h-5 flex-shrink-0 mt-0.5',
            networkStore.isSocketReconnecting ? 'animate-spin' : ''
          ]"
        />
        
        <div class="flex-1 min-w-0">
          <!-- 状态消息 -->
          <div class="font-medium">{{ statusMessage }}</div>
          
          <!-- 网络质量指示器 -->
          <div 
            v-if="networkStore.networkQuality !== 'unknown' && networkStore.networkStatus !== NetworkStatus.OFFLINE"
            class="flex items-center gap-1 mt-1"
          >
            <span class="text-xs opacity-80">信号强度:</span>
            <div class="flex items-center gap-0.5">
              <div 
                v-for="i in 4" 
                :key="i"
                :class="[
                  'w-1 h-3 rounded-full transition-all',
                  i === 1 && ['excellent', 'good', 'fair', 'poor'].includes(networkStore.networkQuality) ? 'bg-white' : 'bg-white/30',
                  i === 2 && ['excellent', 'good', 'fair'].includes(networkStore.networkQuality) ? 'bg-white' : 'bg-white/30',
                  i === 3 && ['excellent', 'good'].includes(networkStore.networkQuality) ? 'bg-white' : 'bg-white/30',
                  i === 4 && networkStore.networkQuality === 'excellent' ? 'bg-white' : 'bg-white/30'
                ]"
              />
            </div>
          </div>
        </div>
      </div>
      
      <!-- 关闭按钮 -->
      <button
        v-if="showCloseButton"
        @click="handleClose"
        class="text-white hover:text-white/80 transition-colors flex-shrink-0 p-1 hover:bg-white/10 rounded"
        aria-label="关闭"
      >
        <svg xmlns="http://www.w3.org/2000/svg" class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="18" y1="6" x2="6" y2="18"></line>
          <line x1="6" y1="6" x2="18" y2="18"></line>
        </svg>
      </button>
    </div>
  </div>
</template>

<style scoped>
/* NProgress 样式覆盖 */
:global(#nprogress .bar) {
  background: #f43f5e !important;
  height: 3px !important;
}

:global(#nprogress .peg) {
  box-shadow: 0 0 10px #f43f5e, 0 0 5px #f43f5e !important;
}
</style>
