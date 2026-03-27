<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue';
import { ElMessage } from 'element-plus';
import { Refresh, Loading } from '@element-plus/icons-vue';
import { exchangeWeChatMpToken, getQrCode, pollScanStatus } from '@/api/auth/oauth';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

const emit = defineEmits<{
  (e: 'login-success', data: { token: string }): void;
  (e: 'back'): void;
}>();

const qrCodeUrl = ref('');
const sceneId = ref('');
const status = ref<'loading' | 'waiting' | 'confirmed' | 'expired'>('loading');
let pollTimer: ReturnType<typeof setInterval> | null = null;

// 获取二维码
const fetchQrCode = async () => {
  status.value = 'loading';
  qrCodeUrl.value = '';
  sceneId.value = '';
  stopPolling();

  try {
    const response = await getQrCode();
    const data = extractApiData(response);
    qrCodeUrl.value = data.qrcodeUrl;
    sceneId.value = data.sceneId;
    status.value = 'waiting';
    startPolling();
  } catch (err: unknown) {
    ElMessage.error(resolveErrorMessage(err, '获取二维码失败，请重试'));
    status.value = 'expired';
  }
};

// 开始轮询
const startPolling = () => {
  stopPolling();
  pollTimer = setInterval(async () => {
    if (!sceneId.value) return;

    try {
      const response = await pollScanStatus(sceneId.value);
      const data = extractApiData(response);

      if (data.status === 'confirmed' && data.code) {
        stopPolling();
        const exchangeResponse = await exchangeWeChatMpToken(data.code);
        const exchangeData = extractApiData(exchangeResponse);
        status.value = 'confirmed';
        emit('login-success', { token: exchangeData.token });
      } else if (data.status === 'expired') {
        stopPolling();
        status.value = 'expired';
      }
      // 'waiting' 状态继续轮询
    } catch (err: unknown) {
      stopPolling();
      status.value = 'expired';
      ElMessage.error(resolveErrorMessage(err, '微信公众号登录失败，请刷新二维码后重试'));
    }
  }, 3000);
};

// 停止轮询
const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer);
    pollTimer = null;
  }
};

// 刷新二维码
const handleRefresh = () => {
  fetchQrCode();
};

onMounted(() => {
  fetchQrCode();
});

onUnmounted(() => {
  stopPolling();
});
</script>

<template>
  <div class="wechat-mp-login">
    <div class="text-center mb-6">
      <div class="w-16 h-16 bg-green-100 dark:bg-green-900/30 rounded-full flex items-center justify-center mx-auto mb-3 text-green-500 dark:text-green-400">
        <svg viewBox="0 0 24 24" class="w-8 h-8" fill="none" stroke="currentColor" stroke-width="2">
          <rect x="3" y="3" width="18" height="18" rx="2"/>
          <line x1="3" y1="9" x2="21" y2="9"/>
          <line x1="9" y1="3" x2="9" y2="9"/>
        </svg>
      </div>
      <h2 class="text-xl font-bold text-gray-900 dark:text-white">微信公众号登录</h2>
      <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">请使用微信扫描下方二维码</p>
    </div>

    <!-- 二维码区域 -->
    <div class="qrcode-wrapper">
      <!-- 加载中 -->
      <div v-if="status === 'loading'" class="qrcode-placeholder">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <span class="text-sm text-gray-400 mt-2">正在加载二维码...</span>
      </div>

      <!-- 二维码展示 -->
      <template v-else>
        <div class="qrcode-container" :class="{ 'qrcode-expired': status === 'expired' }">
          <img v-if="qrCodeUrl" :src="qrCodeUrl" alt="微信公众号登录二维码" class="qrcode-image" />

          <!-- 过期遮罩 -->
          <div v-if="status === 'expired'" class="qrcode-overlay">
            <p class="text-white text-sm mb-3">二维码已过期</p>
            <el-button type="primary" :icon="Refresh" round size="small" @click="handleRefresh">
              点击刷新
            </el-button>
          </div>
        </div>
      </template>
    </div>

    <!-- 状态提示 -->
    <div class="text-center mt-4">
      <p v-if="status === 'waiting'" class="text-sm text-gray-500 dark:text-slate-400">
        请使用微信扫描二维码
      </p>
      <p v-else-if="status === 'expired'" class="text-sm text-red-500">
        二维码已过期，请点击刷新
      </p>
    </div>

    <!-- 返回按钮 -->
    <div class="text-center mt-6">
      <el-button type="text" size="small" @click="emit('back')">
        ← 返回其他登录方式
      </el-button>
    </div>
  </div>
</template>

<style scoped>
.qrcode-wrapper {
  display: flex;
  justify-content: center;
  min-height: 200px;
  align-items: center;
}

.qrcode-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 200px;
  height: 200px;
  border: 1px dashed #d1d5db;
  border-radius: 8px;
  color: #9ca3af;
}

.qrcode-container {
  position: relative;
  width: 200px;
  height: 200px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e5e7eb;
}

.dark .qrcode-container {
  border-color: #374151;
}

.qrcode-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.qrcode-expired .qrcode-image {
  filter: blur(3px);
  opacity: 0.4;
}

.qrcode-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
</style>
