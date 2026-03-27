<template>
  <div class="relative">
    <!-- 通知铃铛按钮 -->
    <button
      ref="buttonRef"
      @click.stop="toggleDropdown"
      class="relative p-2 text-gray-600 dark:text-slate-400 hover:text-gray-800 dark:hover:text-slate-200 hover:bg-gray-100 dark:hover:bg-slate-700/60 rounded-full transition-colors z-50"
      :class="{ 'text-blue-600 dark:text-blue-400': hasUnread }"
    >
      <Bell :size="20" />
      <!-- 未读数量徽章 -->
      <span
        v-if="unreadCount > 0"
        class="absolute -top-1 -right-1 bg-red-500 text-white text-xs rounded-full min-w-[18px] h-[18px] flex items-center justify-center px-1"
      >
        {{ unreadCount > 99 ? '99+' : unreadCount }}
      </span>
    </button>
  </div>

  <!-- 通知下拉框 - 使用 Teleport 移到 body -->
  <Teleport to="body">
    <transition name="dropdown">
      <div
        v-if="showDropdown"
        ref="dropdownRef"
        class="notification-dropdown fixed bg-white dark:bg-slate-800/90 dark:backdrop-blur-md rounded-lg shadow-lg border border-gray-200 dark:border-slate-700/50 z-50"
        :style="dropdownStyle"
        @click.stop
      >
      <!-- 头部 -->
      <div class="px-4 py-3 border-b border-gray-200 dark:border-slate-700/50 flex items-center justify-between">
        <h3 class="font-semibold text-gray-800 dark:text-white">通知</h3>
        <div class="flex items-center gap-2">
          <button
            v-if="notifications.length > 0 && unreadCount > 0"
            @click="markAllNotificationsAsRead"
            class="text-sm text-blue-600 dark:text-blue-400 hover:text-blue-800 dark:hover:text-blue-300"
          >
            全部已读
          </button>
          <button
            v-if="notifications.length > 0"
            @click="loadNotifications"
            class="text-sm text-gray-600 dark:text-slate-400 hover:text-gray-800 dark:hover:text-slate-200"
          >
            刷新
          </button>
        </div>
      </div>

      <!-- 通知列表 -->
      <div class="max-h-96 overflow-y-auto">
        <div v-if="loading" class="p-4 text-center text-gray-500 dark:text-slate-400">
          加载中...
        </div>
        
        <div v-else-if="notifications.length === 0" class="p-4 text-center text-gray-500 dark:text-slate-400">
          暂无通知
        </div>
        
        <div v-else>
          <div
            v-for="notification in notifications"
            :key="notification.id"
            class="px-4 py-3 border-b border-gray-100 dark:border-slate-700/50 hover:bg-gray-50 dark:hover:bg-slate-700/60 cursor-pointer transition-colors"
            :class="{ 'bg-blue-50 dark:bg-blue-900/20': !notification.isRead }"
            @click="handleNotificationClick(notification)"
          >
            <div class="flex items-start space-x-3">
              <!-- 通知图标 -->
              <div class="flex-shrink-0 mt-1">
                <Heart v-if="notification.type === 'LIKE'" :size="16" class="text-red-500" />
                <MessageCircle v-else :size="16" class="text-blue-500" />
              </div>
              
              <!-- 通知内容 -->
              <div class="flex-1 min-w-0">
                <p class="text-sm text-gray-800 dark:text-slate-200 font-medium">
                  {{ notification.message }}
                </p>
                <p class="text-xs text-gray-500 dark:text-slate-400 mt-1 truncate">
                  {{ notification.messageContent }}
                </p>
                <p class="text-xs text-gray-400 dark:text-slate-500 mt-1">
                  {{ formatTime(notification.createTime) }}
                </p>
              </div>
              
              <!-- 未读标识 -->
              <div v-if="!notification.isRead" class="flex-shrink-0">
                <div class="w-2 h-2 bg-blue-500 rounded-full"></div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部 -->
      <div v-if="notifications.length > 0" class="px-4 py-3 border-t border-gray-200 dark:border-slate-700/50 text-center">
        <button
          @click="viewAllNotifications"
          class="text-sm text-gray-600 dark:text-slate-400 hover:text-gray-800 dark:hover:text-slate-200"
        >
          查看所有通知
        </button>
      </div>
      </div>
    </transition>
  </Teleport>

  <!-- 点击外部关闭下拉框 - 使用 Teleport 移到 body -->
  <Teleport to="body">
    <transition name="backdrop-fade">
      <div
        v-if="showDropdown"
        class="fixed inset-0 z-40"
        @click="showDropdown = false"
      ></div>
    </transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { Bell, Heart, MessageCircle } from 'lucide-vue-next'
import { useRouter } from 'vue-router'
import { getNotifications, markAsRead, markAllAsRead, type NotificationVO } from '@/api/system/notification'
import { extractApiData } from '@/utils/api-helper'
import { useWebSocket } from '@/composables/useWebSocket'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const { notifications: wsNotifications, unreadCount: wsUnreadCount } = useWebSocket()

const showDropdown = ref(false)
const loading = ref(false)
const notifications = ref<NotificationVO[]>([])
const unreadCount = ref(0)
const dropdownRef = ref<HTMLElement | null>(null)
const buttonRef = ref<HTMLElement | null>(null)
const dropdownStyle = ref({})

const hasUnread = computed(() => unreadCount.value > 0)

// 监听WebSocket通知更新
watch(wsNotifications, (newNotifications) => {
  // 合并WebSocket通知到本地通知列表
  const existingIds = new Set(notifications.value.map(n => n.id))
  const newItems = newNotifications.filter(n => !existingIds.has(n.id))
  
  if (newItems.length > 0) {
    notifications.value = [...newItems, ...notifications.value]
    // 重新计算未读数量
    unreadCount.value = notifications.value.filter(n => !n.isRead).length
  }
}, { deep: true })

watch(wsUnreadCount, (count) => {
  // 同步 WebSocket 的未读数量
  unreadCount.value = count
})

const toggleDropdown = () => {
  showDropdown.value = !showDropdown.value
  if (showDropdown.value && notifications.value.length === 0) {
    loadNotifications()
  }
  
  // 计算下拉框位置
  if (showDropdown.value) {
    nextTick(() => {
      updateDropdownPosition()
    })
  }
}

const updateDropdownPosition = () => {
  const isMobile = window.innerWidth <= 640
  
  if (isMobile) {
    // 移动端：固定在顶部，全宽
    dropdownStyle.value = {
      top: '60px',
      left: '8px',
      right: '8px',
      width: 'auto',
      maxHeight: 'calc(100vh - 200px)'
    }
  } else {
    // 桌面端：相对于按钮定位
    if (buttonRef.value) {
      const rect = buttonRef.value.getBoundingClientRect()
      dropdownStyle.value = {
        top: `${rect.bottom + 8}px`,
        right: `${window.innerWidth - rect.right}px`,
        width: '320px'
      }
    }
  }
}

const loadNotifications = async () => {
  if (!userStore.token) return
  
  loading.value = true
  try {
    const response = await getNotifications(1, 20)
    const data = extractApiData(response)
    
    // 确保data是数组
    if (Array.isArray(data)) {
      notifications.value = data
    } else {
      notifications.value = []
    }
    
    // 计算未读数量
    unreadCount.value = notifications.value.filter(n => !n.isRead).length
  } catch (error) {
    console.error('加载通知失败:', error)
    notifications.value = [] // 确保是数组
  } finally {
    loading.value = false
  }
}

const handleNotificationClick = async (notification: NotificationVO) => {
  // 标记为已读
  if (!notification.isRead) {
    try {
      const response = await markAsRead(notification.id)
      extractApiData(response) // 确保API调用成功
      notification.isRead = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch (error) {
      console.error('标记通知已读失败:', error)
    }
  }
  
  // 关闭下拉框
  showDropdown.value = false
  
  // 跳转到留言详情页面
  router.push(`/message/${notification.messageId}`)
}

const viewAllNotifications = () => {
  showDropdown.value = false
  // 这里可以跳转到通知页面，暂时不实现
}

const markAllNotificationsAsRead = async () => {
  if (!userStore.token) return
  
  try {
    const response = await markAllAsRead()
    extractApiData(response) // 确保API调用成功
    
    // 更新本地状态
    notifications.value.forEach(notification => {
      notification.isRead = true
    })
    unreadCount.value = 0
    
    // 同步更新WebSocket的未读数量
    wsUnreadCount.value = 0
  } catch (error) {
    console.error('标记全部已读失败:', error)
  }
}

const formatTime = (timeStr: string) => {
  const time = new Date(timeStr)
  const now = new Date()
  const diff = now.getTime() - time.getTime()
  
  const minutes = Math.floor(diff / (1000 * 60))
  const hours = Math.floor(diff / (1000 * 60 * 60))
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`
  
  return time.toLocaleDateString()
}

onMounted(() => {
  if (userStore.token) {
    loadNotifications()
  }
})
</script>


<style scoped>
/* 下拉框弹出动画 */
.dropdown-enter-active {
  animation: dropdown-appear 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.dropdown-leave-active {
  animation: dropdown-disappear 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

@keyframes dropdown-appear {
  0% {
    opacity: 0;
    transform: translateY(-20px) scale(0.9);
  }
  60% {
    transform: translateY(5px) scale(1.02);
  }
  100% {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes dropdown-disappear {
  0% {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
  100% {
    opacity: 0;
    transform: translateY(-10px) scale(0.95);
  }
}

/* 遮罩层淡入淡出 */
.backdrop-fade-enter-active,
.backdrop-fade-leave-active {
  transition: opacity 0.2s ease;
}

.backdrop-fade-enter-from,
.backdrop-fade-leave-to {
  opacity: 0;
}

/* 通知下拉框样式 */
.notification-dropdown {
  max-height: 80vh;
  overflow: hidden;
}

.notification-dropdown .max-h-96 {
  max-height: 24rem;
}

@media (max-width: 640px) {
  .notification-dropdown .max-h-96 {
    max-height: calc(100vh - 200px);
  }
}
</style>
