<script setup lang="ts">
/**
 * 聊天记录展示组件
 * 统一的聊天气泡样式，类似微信/QQ的聊天界面
 */
import { computed, watch, nextTick, ref } from 'vue'

const props = defineProps<{
  messages: any[]
  loading?: boolean
  total?: number
  page?: number
  pageSize?: number
}>()

const emit = defineEmits<{
  pageChange: [page: number]
}>()

const chatStreamRef = ref<HTMLElement>()

/** 按时间正序排列（旧消息在上，新消息在下） */
const sortedMessages = computed(() => [...props.messages].reverse())

/** 判断两条消息之间是否需要显示时间分隔 */
function shouldShowTime(index: number): boolean {
  if (index === 0) return true
  const cur = sortedMessages.value[index]?.createTime
  const prev = sortedMessages.value[index - 1]?.createTime
  if (!cur || !prev) return false
  // 间隔超过5分钟显示时间
  const diff = Math.abs(new Date(cur).getTime() - new Date(prev).getTime())
  return diff > 5 * 60 * 1000
}

/** 格式化时间为聊天界面风格 */
function formatChatTime(dateStr?: string) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const time = `${pad(d.getHours())}:${pad(d.getMinutes())}`

  // 今天只显示时间
  if (d.toDateString() === now.toDateString()) return time
  // 昨天
  const yesterday = new Date(now)
  yesterday.setDate(yesterday.getDate() - 1)
  if (d.toDateString() === yesterday.toDateString()) return `昨天 ${time}`
  // 今年显示 MM/DD HH:mm
  if (d.getFullYear() === now.getFullYear()) {
    return `${pad(d.getMonth() + 1)}/${pad(d.getDate())} ${time}`
  }
  // 其他显示完整日期
  return `${d.getFullYear()}/${pad(d.getMonth() + 1)}/${pad(d.getDate())} ${time}`
}

const showPagination = computed(() => (props.total || 0) > (props.pageSize || 30))

/** 消息加载后自动滚动到底部 */
watch(() => props.messages, () => {
  nextTick(() => {
    const el = chatStreamRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
})
</script>

<template>
  <div class="chat-view" v-loading="loading">
    <div v-if="messages.length === 0 && !loading" class="chat-empty">
      暂无聊天记录 💤
    </div>
    <div v-else ref="chatStreamRef" class="chat-stream">
      <template v-for="(msg, idx) in sortedMessages" :key="msg.id">
        <!-- 时间分隔 -->
        <div v-if="shouldShowTime(idx)" class="time-divider">
          <span>{{ formatChatTime(msg.createTime) }}</span>
        </div>
        <!-- 消息行 -->
        <div class="msg-row">
          <div class="msg-avatar" :style="{ backgroundColor: msg.senderAvatarColor || '#5b7cfa' }">
            {{ msg.senderNickname?.charAt(0) || '?' }}
          </div>
          <div class="msg-body">
            <div class="msg-name">{{ msg.senderNickname }}</div>
            <div class="msg-bubble">
              <template v-if="msg.contentType === 'IMAGE'">
                <img :src="msg.content" class="msg-img" alt="图片" />
              </template>
              <template v-else-if="msg.contentType === 'FILE'">
                <span class="msg-file">📎 {{ msg.content }}</span>
              </template>
              <template v-else>{{ msg.content }}</template>
            </div>
          </div>
        </div>
      </template>
    </div>
    <div v-if="showPagination" class="chat-pager">
      <el-pagination
        :current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        small
        @current-change="(v: number) => emit('pageChange', v)"
      />
    </div>
  </div>
</template>

<style scoped>
.chat-view { min-height: 200px; }
.chat-empty { text-align: center; padding: 60px 0; color: var(--text-muted); font-size: 15px; }

.chat-stream {
  display: flex; flex-direction: column; gap: 16px;
  max-height: 520px; overflow-y: auto; padding: 12px 8px;
  background: var(--surface-2); border-radius: 16px;
}
.chat-stream::-webkit-scrollbar { width: 4px; }
.chat-stream::-webkit-scrollbar-thumb { background: var(--border-strong); border-radius: 4px; }

.time-divider {
  display: flex; justify-content: center; padding: 4px 0;
}
.time-divider span {
  font-size: 11px; color: var(--text-muted); background: var(--surface-3);
  padding: 3px 10px; border-radius: 10px; letter-spacing: 0.3px;
}

.msg-row {
  display: flex; align-items: flex-start; gap: 10px; padding: 0 8px;
}
.msg-avatar {
  width: 36px; height: 36px; border-radius: 50%; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-weight: 700; font-size: 14px;
  box-shadow: var(--shadow-soft);
}
.msg-body { max-width: calc(100% - 56px); }
.msg-name {
  font-size: 12px; color: var(--text-muted); margin-bottom: 4px; padding-left: 2px;
}
.msg-bubble {
  display: inline-block; background: var(--surface-1); padding: 10px 14px;
  border: 1px solid var(--border-color);
  border-radius: 4px 18px 18px 18px; font-size: 14px; color: var(--text-regular);
  line-height: 1.6; word-break: break-word; max-width: 100%;
  box-shadow: var(--shadow-soft);
}
.msg-img {
  max-width: 220px; max-height: 160px; border-radius: 12px;
  display: block; cursor: pointer;
}
.msg-file { color: var(--brand-500); font-weight: 500; }

.chat-pager {
  display: flex; justify-content: flex-end; padding: 12px 0 0;
}
</style>