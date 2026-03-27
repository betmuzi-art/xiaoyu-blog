import { ref, computed } from 'vue';
import { defineStore } from 'pinia';

/**
 * 网络状态枚举
 */
export enum NetworkStatus {
  ONLINE = 'online',           // 在线
  OFFLINE = 'offline',         // 离线
  SLOW = 'slow',               // 慢速网络
  RECONNECTING = 'reconnecting' // 重连中
}

/**
 * WebSocket 连接状态
 */
export enum SocketStatus {
  CONNECTED = 'connected',       // 已连接
  CONNECTING = 'connecting',     // 连接中
  DISCONNECTED = 'disconnected', // 已断开
  RECONNECTING = 'reconnecting', // 重连中
  ERROR = 'error'                // 错误
}

/**
 * 网络状态管理 Store
 * 
 * 功能：
 * - 全局网络状态管理
 * - HTTP 请求进度跟踪
 * - WebSocket 连接状态管理
 * - 网络质量监测
 */
export const useNetworkStore = defineStore('network', () => {
  // ==================== State ====================
  
  /**
   * 网络状态
   */
  const networkStatus = ref<NetworkStatus>(NetworkStatus.ONLINE);
  
  /**
   * WebSocket 连接状态
   */
  const socketStatus = ref<SocketStatus>(SocketStatus.DISCONNECTED);
  
  /**
   * 当前活跃的 HTTP 请求数量
   */
  const activeRequests = ref(0);
  
  /**
   * WebSocket 重连次数
   */
  const reconnectAttempts = ref(0);
  
  /**
   * WebSocket 最大重连次数
   */
  const maxReconnectAttempts = ref(Infinity);
  
  /**
   * 网络延迟（毫秒）
   */
  const latency = ref(0);
  
  /**
   * 延迟历史记录（用于计算平均延迟）
   */
  const latencyHistory = ref<number[]>([]);
  
  /**
   * 是否显示网络状态提示
   */
  const showNetworkToast = ref(false);
  
  /**
   * 网络状态提示消息
   */
  const networkMessage = ref('');
  
  /**
   * 请求取消控制器 Map（用于路由切换时取消请求）
   */
  const requestControllers = ref<Map<string, AbortController>>(new Map());
  
  // ==================== Getters ====================
  
  /**
   * 是否在线
   */
  const isOnline = computed(() => networkStatus.value === NetworkStatus.ONLINE);
  
  /**
   * 是否有活跃请求
   */
  const hasActiveRequests = computed(() => activeRequests.value > 0);
  
  /**
   * WebSocket 是否已连接
   */
  const isSocketConnected = computed(() => socketStatus.value === SocketStatus.CONNECTED);
  
  /**
   * WebSocket 是否正在重连
   */
  const isSocketReconnecting = computed(() => socketStatus.value === SocketStatus.RECONNECTING);
  
  /**
   * 网络质量评级
   */
  const networkQuality = computed(() => {
    if (networkStatus.value === NetworkStatus.OFFLINE) return 'offline';
    if (latency.value === 0) return 'unknown';
    if (latency.value < 100) return 'excellent';
    if (latency.value < 300) return 'good';
    if (latency.value < 1000) return 'fair';
    return 'poor';
  });
  
  // ==================== Actions ====================
  
  /**
   * 设置网络状态
   */
  const setNetworkStatus = (status: NetworkStatus) => {
    const previousStatus = networkStatus.value;
    networkStatus.value = status;
    
    // 只在状态真正改变时才显示提示
    if (previousStatus === status) {
      return;
    }
    
    // 根据状态显示提示
    if (status === NetworkStatus.OFFLINE) {
      showToast('网络已断开，请检查网络连接', 'error');
    } else if (status === NetworkStatus.ONLINE && previousStatus !== NetworkStatus.ONLINE) {
      // 只在从离线或慢速恢复到在线时才提示
      if (previousStatus === NetworkStatus.OFFLINE || previousStatus === NetworkStatus.SLOW) {
        showToast('网络已恢复', 'success');
      }
    } else if (status === NetworkStatus.SLOW) {
      showToast('网络较慢，请耐心等待', 'warning');
    }
  };
  
  /**
   * 设置 WebSocket 状态
   */
  const setSocketStatus = (status: SocketStatus, message?: string) => {
    socketStatus.value = status;
    
    // 根据状态显示提示
    if (status === SocketStatus.CONNECTED) {
      showToast('实时连接已建立', 'success', 2000);
      reconnectAttempts.value = 0;
    } else if (status === SocketStatus.RECONNECTING) {
      const attemptText = maxReconnectAttempts.value === Infinity 
        ? `第 ${reconnectAttempts.value} 次`
        : `第 ${reconnectAttempts.value}/${maxReconnectAttempts.value} 次`;
      showToast(`网络不稳，正在重连... (${attemptText})`, 'warning', 0);
    } else if (status === SocketStatus.DISCONNECTED) {
      showToast('实时连接已断开', 'info', 2000);
    } else if (status === SocketStatus.ERROR) {
      showToast(message || '连接出错', 'error');
    }
  };
  
  /**
   * 增加活跃请求计数
   */
  const incrementRequests = () => {
    activeRequests.value++;
  };
  
  /**
   * 减少活跃请求计数
   */
  const decrementRequests = () => {
    if (activeRequests.value > 0) {
      activeRequests.value--;
    }
  };
  
  /**
   * 设置 WebSocket 重连信息
   */
  const setReconnectInfo = (attempts: number, maxAttempts: number = Infinity) => {
    reconnectAttempts.value = attempts;
    maxReconnectAttempts.value = maxAttempts;
  };
  
  const MAX_LATENCY_HISTORY = 10; // 保留最近10次请求的延迟
  
  /**
   * 设置网络延迟
   */
  const setLatency = (ms: number) => {
    latency.value = ms;
    
    // 添加到历史记录
    latencyHistory.value.push(ms);
    if (latencyHistory.value.length > MAX_LATENCY_HISTORY) {
      latencyHistory.value.shift();
    }
    
    // 计算平均延迟（至少需要3次请求才开始判断）
    if (latencyHistory.value.length >= 3) {
      const avgLatency = latencyHistory.value.reduce((sum, val) => sum + val, 0) / latencyHistory.value.length;
      
      // 根据平均延迟判断网络质量（提高阈值到3000ms，避免误判）
      if (avgLatency > 3000 && networkStatus.value === NetworkStatus.ONLINE) {
        setNetworkStatus(NetworkStatus.SLOW);
      } else if (avgLatency <= 2000 && networkStatus.value === NetworkStatus.SLOW) {
        setNetworkStatus(NetworkStatus.ONLINE);
      }
    }
  };
  
  /**
   * 显示网络状态提示
   */
  const showToast = (message: string, type: 'success' | 'error' | 'warning' | 'info' = 'info', duration: number = 3000) => {
    networkMessage.value = message;
    showNetworkToast.value = true;
    
    // 自动隐藏（duration = 0 表示不自动隐藏）
    if (duration > 0) {
      setTimeout(() => {
        hideToast();
      }, duration);
    }
  };
  
  /**
   * 隐藏网络状态提示
   */
  const hideToast = () => {
    showNetworkToast.value = false;
  };
  
  /**
   * 创建请求取消控制器
   */
  const createRequestController = (key: string): AbortController => {
    // 如果已存在，先取消旧的
    const existingController = requestControllers.value.get(key);
    if (existingController) {
      existingController.abort();
    }
    
    // 创建新的控制器
    const controller = new AbortController();
    requestControllers.value.set(key, controller);
    
    return controller;
  };
  
  /**
   * 取消指定的请求
   */
  const cancelRequest = (key: string) => {
    const controller = requestControllers.value.get(key);
    if (controller) {
      controller.abort();
      requestControllers.value.delete(key);
    }
  };
  
  /**
   * 取消所有请求
   */
  const cancelAllRequests = () => {
    requestControllers.value.forEach(controller => {
      controller.abort();
    });
    requestControllers.value.clear();
  };
  
  /**
   * 移除请求控制器
   */
  const removeRequestController = (key: string) => {
    requestControllers.value.delete(key);
  };
  
  /**
   * 重置状态
   */
  const reset = () => {
    networkStatus.value = NetworkStatus.ONLINE;
    socketStatus.value = SocketStatus.DISCONNECTED;
    activeRequests.value = 0;
    reconnectAttempts.value = 0;
    latency.value = 0;
    latencyHistory.value = [];
    showNetworkToast.value = false;
    networkMessage.value = '';
    cancelAllRequests();
  };
  
  // ==================== 浏览器网络状态监听 ====================
  
  /**
   * 初始化网络状态监听
   */
  const initNetworkListener = () => {
    // 监听在线/离线事件
    window.addEventListener('online', () => {
      setNetworkStatus(NetworkStatus.ONLINE);
    });
    
    window.addEventListener('offline', () => {
      setNetworkStatus(NetworkStatus.OFFLINE);
    });
    
    // 初始化网络状态
    if (!navigator.onLine) {
      setNetworkStatus(NetworkStatus.OFFLINE);
    }
  };
  
  // 自动初始化
  if (typeof window !== 'undefined') {
    initNetworkListener();
  }
  
  return {
    // State
    networkStatus,
    socketStatus,
    activeRequests,
    reconnectAttempts,
    maxReconnectAttempts,
    latency,
    showNetworkToast,
    networkMessage,
    
    // Getters
    isOnline,
    hasActiveRequests,
    isSocketConnected,
    isSocketReconnecting,
    networkQuality,
    
    // Actions
    setNetworkStatus,
    setSocketStatus,
    incrementRequests,
    decrementRequests,
    setReconnectInfo,
    setLatency,
    showToast,
    hideToast,
    createRequestController,
    cancelRequest,
    cancelAllRequests,
    removeRequestController,
    reset
  };
});
