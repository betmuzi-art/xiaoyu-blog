<!--
  通知面板组件
  展示如何使用新的通知 Store
-->
<template>
  <div class="notification-panel">
    <!-- 通知图标和未读数量 -->
    <div class="notification-trigger" @click="togglePanel">
      <el-badge :value="unreadCount" :hidden="!hasUnread">
        <el-icon :size="24">
          <Bell />
        </el-icon>
      </el-badge>
    </div>
    
    <!-- 通知列表面板 -->
    <div v-if="showPanel" class="notification-list">
      <div class="notification-header">
        <h3>通知</h3>
        <div class="actions">
          <el-button 
            v-if="hasUnread" 
            text 
            size="small" 
            @click="handleMarkAllRead"
          >
            全部已读
          </el-button>
          <el-button 
            text 
            size="small" 
            @click="handleClearAll"
          >
            清空
          </el-button>
        </div>
      </div>
      
      <div class="notification-content">
        <!-- 未读通知 -->
        <div v-if="unreadNotifications.length > 0" class="notification-section">
          <div class="section-title">未读</div>
          <div 
            v-for="notification in unreadNotifications" 
            :key="notification.id"
            class="notification-item unread"
            @click="handleNotificationClick(notification)"
          >
            <div class="notification-icon">
              <el-icon v-if="notification.type === 'LIKE'" color="#f56c6c">
                <Star />
              </el-icon>
              <el-icon v-else-if="notification.type === 'COMMENT'" color="#409eff">
                <ChatDotRound />
              </el-icon>
            </div>
            <div class="notification-body">
              <div class="notification-message">{{ notification.message }}</div>
              <div class="notification-time">{{ formatTime(notification.createTime) }}</div>
            </div>
            <el-button 
              text 
              size="small" 
              @click.stop="handleMarkRead(notification.id)"
            >
              标记已读
            </el-button>
          </div>
        </div>
        
        <!-- 已读通知 -->
        <div v-if="readNotifications.length > 0" class="notification-section">
          <div class="section-title">已读</div>
          <div 
            v-for="notification in readNotifications" 
            :key="notification.id"
            class="notification-item read"
            @click="handleNotificationClick(notification)"
          >
            <div class="notification-icon">
              <el-icon v-if="notification.type === 'LIKE'" color="#909399">
                <Star />
              </el-icon>
              <el-icon v-else-if="notification.type === 'COMMENT'" color="#909399">
                <ChatDotRound />
              </el-icon>
            </div>
            <div class="notification-body">
              <div class="notification-message">{{ notification.message }}</div>
              <div class="notification-time">{{ formatTime(notification.createTime) }}</div>
            </div>
          </div>
        </div>
        
        <!-- 空状态 -->
        <div v-if="notifications.length === 0" class="empty-state">
          <el-icon :size="48" color="#909399">
            <Bell />
          </el-icon>
          <p>暂无通知</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useNotificationStore } from '@/stores/notification'
import { Bell, Star, ChatDotRound } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { NotificationData } from '@/types/socket'

const router = useRouter()
const notificationStore = useNotificationStore()

// 解构 Store
const { 
  notifications, 
  unreadCount, 
  unreadNotifications, 
  readNotifications,
  hasUnread,
  markAsRead, 
  markAllAsRead, 
  clearNotifications 
} = notificationStore

// 是否显示面板
const showPanel = ref(false)

/**
 * 切换面板显示
 */
const togglePanel = () => {
  showPanel.value = !showPanel.value
}

/**
 * 处理通知点击
 */
const handleNotificationClick = (notification: NotificationData) => {
  // 标记为已读
  if (!notification.isRead) {
    markAsRead(notification.id)
  }
  
  // 跳转到留言详情
  if (notification.messageId) {
    router.push(`/message/${notification.messageId}`)
    showPanel.value = false
  }
}

/**
 * 标记单个通知为已读
 */
const handleMarkRead = (notificationId: number) => {
  markAsRead(notificationId)
}

/**
 * 标记所有通知为已读
 */
const handleMarkAllRead = () => {
  markAllAsRead()
  ElMessage.success('所有通知已标记为已读')
}

/**
 * 清空所有通知
 */
const handleClearAll = () => {
  clearNotifications()
  ElMessage.success('通知已清空')
}

/**
 * 格式化时间
 */
const formatTime = (timeStr: string) => {
  const time = new Date(timeStr)
  const now = new Date()
  const diff = now.getTime() - time.getTime()
  
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour
  
  if (diff < minute) {
    return '刚刚'
  } else if (diff < hour) {
    return `${Math.floor(diff / minute)} 分钟前`
  } else if (diff < day) {
    return `${Math.floor(diff / hour)} 小时前`
  } else if (diff < 7 * day) {
    return `${Math.floor(diff / day)} 天前`
  } else {
    return time.toLocaleDateString()
  }
}
</script>

<style scoped>
.notification-panel {
  position: relative;
}

.notification-trigger {
  cursor: pointer;
  padding: 8px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.notification-trigger:hover {
  background-color: rgba(0, 0, 0, 0.05);
}

.notification-list {
  position: absolute;
  top: 100%;
  right: 0;
  width: 400px;
  max-height: 600px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.15);
  margin-top: 8px;
  z-index: 1000;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #eee;
}

.notification-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.notification-header .actions {
  display: flex;
  gap: 8px;
}

.notification-content {
  flex: 1;
  overflow-y: auto;
  max-height: 500px;
}

.notification-section {
  padding: 8px 0;
}

.section-title {
  padding: 8px 16px;
  font-size: 12px;
  color: #909399;
  font-weight: 600;
}

.notification-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background-color 0.3s;
}

.notification-item:hover {
  background-color: #f5f7fa;
}

.notification-item.unread {
  background-color: #ecf5ff;
}

.notification-icon {
  flex-shrink: 0;
}

.notification-body {
  flex: 1;
  min-width: 0;
}

.notification-message {
  font-size: 14px;
  color: #303133;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notification-time {
  font-size: 12px;
  color: #909399;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 16px;
  color: #909399;
}

.empty-state p {
  margin-top: 16px;
  font-size: 14px;
}
</style>
