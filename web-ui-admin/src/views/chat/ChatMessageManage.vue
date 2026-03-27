<script setup lang="ts">
import { ref, onMounted } from 'vue'
import {
  getChatMessageList, deleteChatMessage, batchDeleteChatMessages,
  getGroupChatHistory, getPrivateChatHistory
} from '@/api/chat'
import ChatHistoryView from '@/components/ChatHistoryView.vue'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()
const loading = ref(false)
const messageList = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeMedium)
const keyword = ref('')
const sessionType = ref('')
const contentType = ref('')
const selectedIds = ref<number[]>([])

// 聊天记录预览弹窗
const chatVisible = ref(false)
const chatLoading = ref(false)
const chatList = ref<any[]>([])
const chatTotal = ref(0)
const chatPage = ref(1)
const chatPageSize = ref(dictStore.pageSizeChat)
const chatTitle = ref('')
const chatContext = ref<{ type: string; senderId: number; receiverId: number }>({ type: '', senderId: 0, receiverId: 0 })

async function loadMessages() {
  loading.value = true
  try {
    const params: any = { page: page.value, pageSize: pageSize.value }
    if (keyword.value) params.keyword = keyword.value
    if (sessionType.value) params.sessionType = sessionType.value
    if (contentType.value) params.contentType = contentType.value
    const res = await getChatMessageList(params)
    messageList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

function handleSearch() { page.value = 1; loadMessages() }
function handlePageChange(val: number) { page.value = val; loadMessages() }
function handleReset() {
  keyword.value = ''; sessionType.value = ''; contentType.value = ''
  handleSearch()
}

function handleSelectionChange(rows: any[]) {
  selectedIds.value = rows.map(r => r.id)
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm('确定要删除这条消息吗？', '删除消息', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await deleteChatMessage(row.id)
    ElMessage.success('已删除')
    loadMessages()
  } catch { /* 取消 */ }
}

async function handleBatchDelete() {
  if (!selectedIds.value.length) { ElMessage.warning('请先选择消息'); return }
  try {
    await ElMessageBox.confirm(`确定要删除选中的 ${selectedIds.value.length} 条消息吗？`, '批量删除', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await batchDeleteChatMessages(selectedIds.value)
    ElMessage.success('批量删除成功')
    loadMessages()
  } catch { /* 取消 */ }
}

// ==================== 查看会话聊天记录 ====================
async function handleViewChat(row: any) {
  chatVisible.value = true
  chatPage.value = 1
  chatContext.value = { type: row.sessionType, senderId: row.senderId, receiverId: row.receiverId }

  if (row.sessionType === 'GROUP') {
    chatTitle.value = `👥 ${row.receiverName} - 群聊记录`
  } else {
    chatTitle.value = `${row.senderNickname} ⇄ ${row.receiverName} - 私聊记录`
  }
  await loadChatHistory()
}

async function loadChatHistory() {
  chatLoading.value = true
  try {
    const ctx = chatContext.value
    let res
    if (ctx.type === 'GROUP') {
      res = await getGroupChatHistory(ctx.receiverId, { page: chatPage.value, pageSize: chatPageSize.value })
    } else {
      res = await getPrivateChatHistory({
        userId: ctx.senderId, friendId: ctx.receiverId,
        page: chatPage.value, pageSize: chatPageSize.value
      })
    }
    chatList.value = res.data?.records || []
    chatTotal.value = res.data?.total || 0
  } catch { ElMessage.error('加载聊天记录失败') }
  finally { chatLoading.value = false }
}

function handleChatPageChange(val: number) {
  chatPage.value = val
  loadChatHistory()
}

function formatTime(dateStr?: string) {
  if (!dateStr) return '-'
  return dateStr.replace('T', ' ').substring(0, 16)
}

function sessionLabel(type: string) {
  return type === 'PRIVATE' ? '🔒 私聊' : '👥 群聊'
}

onMounted(loadMessages)
</script>

<template>
  <div class="chat-manage">
    <!-- 筛选栏 -->
    <div class="filter-bar">
      <div class="filter-row">
        <div class="search-inner">
          <span class="search-emoji">🔍</span>
          <input v-model="keyword" placeholder="搜索消息内容..." @keyup.enter="handleSearch" />
        </div>
        <el-select v-model="sessionType" placeholder="会话类型" clearable style="width: 140px">
          <el-option label="私聊" value="PRIVATE" />
          <el-option label="群聊" value="GROUP" />
        </el-select>
        <el-select v-model="contentType" placeholder="消息类型" clearable style="width: 140px">
          <el-option label="文本" value="TEXT" />
          <el-option label="图片" value="IMAGE" />
          <el-option label="文件" value="FILE" />
        </el-select>
        <button class="search-btn" @click="handleSearch">搜索</button>
        <button class="reset-btn" @click="handleReset">重置</button>
      </div>
    </div>

    <!-- 消息表格 -->
    <div class="table-card">
      <div class="card-header">
        <div class="card-title"><span class="title-icon">💬</span>消息管理</div>
        <div class="card-actions">
          <button v-if="selectedIds.length" class="batch-del-btn" @click="handleBatchDelete">
            🗑️ 批量删除 ({{ selectedIds.length }})
          </button>
          <span class="total-badge">共 {{ total }} 条消息</span>
        </div>
      </div>

      <el-table :data="messageList" v-loading="loading" style="width:100%"
        @selection-change="handleSelectionChange"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
        <el-table-column type="selection" width="48" />
        <el-table-column label="ID" width="72" align="center">
          <template #default="{ row }"><span class="id-badge">#{{ row.id }}</span></template>
        </el-table-column>
        <el-table-column label="发送者" min-width="130">
          <template #default="{ row }"><span class="sender-name">{{ row.senderNickname }}</span></template>
        </el-table-column>
        <el-table-column label="接收方" min-width="130">
          <template #default="{ row }">
            <span class="receiver-name">{{ row.sessionType === 'GROUP' ? '👥' : '👤' }} {{ row.receiverName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="100" align="center">
          <template #default="{ row }"><span class="type-tag">{{ sessionLabel(row.sessionType) }}</span></template>
        </el-table-column>
        <el-table-column label="消息内容" min-width="220">
          <template #default="{ row }">
            <div class="msg-content" @click="handleViewChat(row)">
              {{ row.contentType === 'IMAGE' ? '🖼️ [图片]' : row.contentType === 'FILE' ? '📎 [文件]' : row.content }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="160" align="center">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <button class="action-btn detail" @click="handleViewChat(row)" title="查看聊天记录">💬</button>
            <button class="action-btn danger" @click="handleDelete(row)" title="删除">🗑️</button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total"
          layout="total, prev, pager, next" @current-change="handlePageChange" />
      </div>
    </div>

    <!-- 聊天记录预览弹窗 -->
    <el-dialog v-model="chatVisible" :title="chatTitle" width="700px" top="5vh" :close-on-click-modal="true">
      <ChatHistoryView
        :messages="chatList" :loading="chatLoading"
        :total="chatTotal" :page="chatPage" :page-size="chatPageSize"
        @page-change="handleChatPageChange"
      />
    </el-dialog>
  </div>
</template>

<style scoped>
.filter-bar { margin-bottom: 20px; }
.filter-row { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.search-inner { max-width: 320px; padding: 8px 16px; }
.reset-btn {
  padding: 8px 20px; background: var(--surface-2); border: 1px solid var(--border-color); border-radius: 14px;
  color: var(--text-muted); font-weight: 600; font-size: 13px; cursor: pointer; transition: all 0.2s;
}
.reset-btn:hover { background: var(--surface-3); color: var(--text-regular); }
:deep(.el-select .el-input__wrapper) { border-radius: 14px; }

.card-actions { display: flex; align-items: center; gap: 12px; }
.batch-del-btn {
  padding: 6px 16px; background: rgba(220, 38, 38, 0.08); border: 1px solid rgba(220, 38, 38, 0.2); border-radius: 12px;
  color: var(--danger-500); font-size: 13px; font-weight: 600; cursor: pointer; transition: all 0.2s;
}
.batch-del-btn:hover { background: rgba(220, 38, 38, 0.12); }

.sender-name { font-weight: 600; color: var(--text-regular); font-size: 13px; }
.receiver-name { font-size: 13px; color: var(--text-muted); }
.type-tag {
  display: inline-block; font-size: 12px; font-weight: 600; padding: 2px 8px; border-radius: 8px;
  color: var(--brand-600); background: var(--brand-50);
}
.msg-content {
  font-size: 14px; color: var(--text-regular); line-height: 1.5; cursor: pointer;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  transition: color 0.2s;
}
.msg-content:hover { color: var(--brand-600); }

:deep(.el-dialog__body) { padding: 16px 24px 24px; }
</style>
