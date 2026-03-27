<script setup lang="ts">
import { ref, onMounted } from 'vue'
import {
  getFriendshipList, deleteFriendship,
  getFriendRequestList, deleteFriendRequest,
  getPrivateChatHistory
} from '@/api/chat'
import ChatHistoryView from '@/components/ChatHistoryView.vue'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()
// ==================== 好友关系 ====================
const activeTab = ref('friendships')
const loading = ref(false)
const friendList = ref<any[]>([])
const friendTotal = ref(0)
const friendPage = ref(1)
const friendPageSize = ref(dictStore.pageSizeDefault)
const friendKeyword = ref('')

async function loadFriendships() {
  loading.value = true
  try {
    const res = await getFriendshipList({
      page: friendPage.value, pageSize: friendPageSize.value, keyword: friendKeyword.value
    })
    friendList.value = res.data?.records || []
    friendTotal.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

function handleFriendSearch() { friendPage.value = 1; loadFriendships() }
function handleFriendPageChange(val: number) { friendPage.value = val; loadFriendships() }

async function handleDeleteFriendship(row: any) {
  try {
    await ElMessageBox.confirm(
      `确定要解除「${row.userNickname}」和「${row.friendNickname}」的好友关系吗？`, '解除好友',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    await deleteFriendship(row.userId, row.friendId)
    ElMessage.success('已解除好友关系')
    loadFriendships()
  } catch { /* 取消 */ }
}

// ==================== 私聊记录弹窗 ====================
const chatVisible = ref(false)
const chatLoading = ref(false)
const chatList = ref<any[]>([])
const chatTotal = ref(0)
const chatPage = ref(1)
const chatPageSize = ref(dictStore.pageSizeChat)
const chatUserId = ref(0)
const chatFriendId = ref(0)
const chatTitle = ref('')

async function handleViewChat(row: any) {
  chatVisible.value = true
  chatUserId.value = row.userId
  chatFriendId.value = row.friendId
  chatTitle.value = `${row.userNickname} ⇄ ${row.friendNickname} 的聊天记录`
  chatPage.value = 1
  await loadChatHistory()
}

async function loadChatHistory() {
  chatLoading.value = true
  try {
    const res = await getPrivateChatHistory({
      userId: chatUserId.value, friendId: chatFriendId.value,
      page: chatPage.value, pageSize: chatPageSize.value
    })
    chatList.value = res.data?.records || []
    chatTotal.value = res.data?.total || 0
  } catch { ElMessage.error('加载聊天记录失败') }
  finally { chatLoading.value = false }
}

function handleChatPageChange(val: number) {
  chatPage.value = val
  loadChatHistory()
}

// ==================== 好友申请 ====================
const reqLoading = ref(false)
const requestList = ref<any[]>([])
const reqTotal = ref(0)
const reqPage = ref(1)
const reqPageSize = ref(dictStore.pageSizeDefault)
const reqStatus = ref<number | ''>('')

async function loadRequests() {
  reqLoading.value = true
  try {
    const params: any = { page: reqPage.value, pageSize: reqPageSize.value }
    if (reqStatus.value !== '') params.status = reqStatus.value
    const res = await getFriendRequestList(params)
    requestList.value = res.data?.records || []
    reqTotal.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { reqLoading.value = false }
}

function handleReqSearch() { reqPage.value = 1; loadRequests() }
function handleReqPageChange(val: number) { reqPage.value = val; loadRequests() }

async function handleDeleteRequest(row: any) {
  try {
    await ElMessageBox.confirm('确定要删除这条好友申请吗？', '删除申请', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await deleteFriendRequest(row.id)
    ElMessage.success('已删除')
    loadRequests()
  } catch { /* 取消 */ }
}

function formatTime(dateStr?: string) {
  if (!dateStr) return '-'
  return dateStr.replace('T', ' ').substring(0, 16)
}

function statusLabel(status: number) {
  const map: Record<number, string> = { 0: '⏳ 待处理', 1: '✅ 已同意', 2: '❌ 已拒绝' }
  return map[status] ?? status
}

function statusClass(status: number) {
  return ['pending', 'accepted', 'rejected'][status] || ''
}

function handleTabChange(tab: string) {
  activeTab.value = tab
  if (tab === 'friendships') loadFriendships()
  else loadRequests()
}

onMounted(loadFriendships)
</script>

<template>
  <div class="chat-manage">
    <!-- 标签切换 -->
    <div class="tab-bar">
      <button class="tab-btn" :class="{ active: activeTab === 'friendships' }"
        @click="handleTabChange('friendships')">🤝 好友关系</button>
      <button class="tab-btn" :class="{ active: activeTab === 'requests' }"
        @click="handleTabChange('requests')">📩 好友申请</button>
    </div>

    <!-- 好友关系列表 -->
    <template v-if="activeTab === 'friendships'">
      <div class="search-bar">
        <div class="search-inner">
          <span class="search-emoji">🔍</span>
          <input v-model="friendKeyword" placeholder="搜索用户昵称..." @keyup.enter="handleFriendSearch" />
          <button class="search-btn" @click="handleFriendSearch">搜索</button>
        </div>
      </div>

      <div class="table-card">
        <div class="card-header">
          <div class="card-title"><span class="title-icon">🤝</span>好友关系</div>
          <span class="total-badge">共 {{ friendTotal }} 条记录</span>
        </div>

        <el-table :data="friendList" v-loading="loading" style="width:100%"
          :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
          <el-table-column label="ID" width="72" align="center">
            <template #default="{ row }"><span class="id-badge">#{{ row.id }}</span></template>
          </el-table-column>
          <el-table-column label="用户" min-width="140">
            <template #default="{ row }"><span class="user-link">👤 {{ row.userNickname }}</span></template>
          </el-table-column>
          <el-table-column label="" width="60" align="center">
            <template #default><span class="arrow-icon">⇄</span></template>
          </el-table-column>
          <el-table-column label="好友" min-width="140">
            <template #default="{ row }"><span class="user-link">👤 {{ row.friendNickname }}</span></template>
          </el-table-column>
          <el-table-column label="备注" min-width="100">
            <template #default="{ row }">{{ row.remark || '-' }}</template>
          </el-table-column>
          <el-table-column label="建立时间" width="160" align="center">
            <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center" fixed="right">
            <template #default="{ row }">
              <button class="action-btn detail" @click="handleViewChat(row)" title="查看聊天记录">💬</button>
              <button class="action-btn danger" @click="handleDeleteFriendship(row)" title="解除好友">🗑️</button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap">
          <el-pagination v-model:current-page="friendPage" :page-size="friendPageSize" :total="friendTotal"
            layout="total, prev, pager, next" @current-change="handleFriendPageChange" />
        </div>
      </div>
    </template>

    <!-- 好友申请列表 -->
    <template v-if="activeTab === 'requests'">
      <div class="search-bar">
        <div class="filter-row">
          <el-select v-model="reqStatus" placeholder="申请状态" clearable style="width: 150px" @change="handleReqSearch">
            <el-option label="待处理" :value="0" />
            <el-option label="已同意" :value="1" />
            <el-option label="已拒绝" :value="2" />
          </el-select>
        </div>
      </div>

      <div class="table-card">
        <div class="card-header">
          <div class="card-title"><span class="title-icon">📩</span>好友申请</div>
          <span class="total-badge">共 {{ reqTotal }} 条记录</span>
        </div>

        <el-table :data="requestList" v-loading="reqLoading" style="width:100%"
          :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
          <el-table-column label="ID" width="72" align="center">
            <template #default="{ row }"><span class="id-badge">#{{ row.id }}</span></template>
          </el-table-column>
          <el-table-column label="申请人" min-width="140">
            <template #default="{ row }"><span class="user-link">👤 {{ row.fromUserNickname }}</span></template>
          </el-table-column>
          <el-table-column label="" width="60" align="center">
            <template #default><span class="arrow-icon">→</span></template>
          </el-table-column>
          <el-table-column label="接收人" min-width="140">
            <template #default="{ row }"><span class="user-link">👤 {{ row.toUserNickname }}</span></template>
          </el-table-column>
          <el-table-column label="留言" min-width="160">
            <template #default="{ row }">{{ row.message || '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="110" align="center">
            <template #default="{ row }">
              <span class="status-tag" :class="statusClass(row.status)">{{ statusLabel(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="申请时间" width="160" align="center">
            <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="center" fixed="right">
            <template #default="{ row }">
              <button class="action-btn danger" @click="handleDeleteRequest(row)" title="删除">🗑️</button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap">
          <el-pagination v-model:current-page="reqPage" :page-size="reqPageSize" :total="reqTotal"
            layout="total, prev, pager, next" @current-change="handleReqPageChange" />
        </div>
      </div>
    </template>

    <!-- ==================== 私聊记录弹窗 ==================== -->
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
.tab-bar { display: flex; gap: 8px; margin-bottom: 20px; flex-wrap: wrap; }
.tab-btn {
  padding: 10px 24px;
  border: 1px solid var(--border-color);
  background: var(--surface-1);
  border-radius: 16px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-muted);
  cursor: pointer;
  transition: all 0.2s;
}
.tab-btn:hover {
  border-color: var(--brand-200);
  color: var(--brand-600);
  background: var(--hover-bg);
}
.tab-btn.active {
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: white;
  border-color: transparent;
  box-shadow: var(--shadow-soft);
}

.filter-row { display: flex; align-items: center; gap: 12px; }

:deep(.el-select .el-input__wrapper) { border-radius: 14px; }

.user-link { font-weight: 600; color: var(--text-regular); font-size: 13px; }
.arrow-icon { font-size: 18px; color: var(--text-muted); opacity: 0.72; }

.status-tag {
  display: inline-block; font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 8px;
}
.status-tag.pending { color: var(--warning-500); background: rgba(217, 119, 6, 0.14); }
.status-tag.accepted { color: var(--success-500); background: rgba(15, 118, 110, 0.12); }
.status-tag.rejected { color: var(--danger-500); background: rgba(220, 38, 38, 0.12); }

:deep(.el-dialog__body) { padding: 16px 24px 24px; }
</style>

