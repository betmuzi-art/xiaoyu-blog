<script setup lang="ts">
import { ref, onMounted } from 'vue'
import {
  getGroupList, getGroupDetail, updateGroup, dismissGroup,
  getGroupMembers, removeGroupMember, getGroupChatHistory
} from '@/api/chat'
import ChatHistoryView from '@/components/ChatHistoryView.vue'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()
const loading = ref(false)
const groupList = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeDefault)
const keyword = ref('')

// 详情弹窗（增强版：含标签页）
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailGroup = ref<any>(null)
const detailTab = ref('info')
const detailGroupId = ref(0)

// 成员数据
const memberLoading = ref(false)
const memberList = ref<any[]>([])

// 聊天记录数据
const chatLoading = ref(false)
const chatList = ref<any[]>([])
const chatTotal = ref(0)
const chatPage = ref(1)
const chatPageSize = ref(dictStore.pageSizeChat)

// 编辑弹窗
const editVisible = ref(false)
const editForm = ref({ id: 0, name: '', description: '', maxMembers: 200 })

async function loadGroups() {
  loading.value = true
  try {
    const res = await getGroupList({ page: page.value, pageSize: pageSize.value, keyword: keyword.value })
    groupList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

function handleSearch() { page.value = 1; loadGroups() }
function handlePageChange(val: number) { page.value = val; loadGroups() }

// ==================== 详情弹窗 ====================
async function handleViewDetail(row: any) {
  detailVisible.value = true
  detailTab.value = 'info'
  detailGroupId.value = row.id
  detailGroup.value = null
  memberList.value = []
  chatList.value = []
  chatPage.value = 1
  await loadDetailInfo(row.id)
}

async function loadDetailInfo(groupId: number) {
  detailLoading.value = true
  try {
    const res = await getGroupDetail(groupId)
    detailGroup.value = res.data
  } catch { ElMessage.error('加载详情失败') }
  finally { detailLoading.value = false }
}

async function loadDetailMembers() {
  if (memberList.value.length > 0) return // 已加载过
  memberLoading.value = true
  try {
    const res = await getGroupMembers(detailGroupId.value)
    memberList.value = res.data || []
  } catch { ElMessage.error('加载成员失败') }
  finally { memberLoading.value = false }
}

async function loadDetailChat() {
  chatLoading.value = true
  try {
    const res = await getGroupChatHistory(detailGroupId.value, { page: chatPage.value, pageSize: chatPageSize.value })
    chatList.value = res.data?.records || []
    chatTotal.value = res.data?.total || 0
  } catch { ElMessage.error('加载聊天记录失败') }
  finally { chatLoading.value = false }
}

function handleDetailTabChange(tab: string) {
  detailTab.value = tab
  if (tab === 'members') loadDetailMembers()
  else if (tab === 'chat') { chatPage.value = 1; loadDetailChat() }
}

function handleChatPageChange(val: number) {
  chatPage.value = val
  loadDetailChat()
}

async function handleRemoveMember(groupId: number, userId: number, nickname: string) {
  try {
    await ElMessageBox.confirm(`确定要将「${nickname}」移出群组吗？`, '移除成员', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await removeGroupMember(groupId, userId)
    ElMessage.success('已移除')
    memberList.value = memberList.value.filter(m => m.userId !== userId)
  } catch { /* 取消 */ }
}

// ==================== 编辑 ====================
function handleEdit(row: any) {
  editForm.value = { id: row.id, name: row.name, description: row.description || '', maxMembers: row.maxMembers || 200 }
  editVisible.value = true
}

async function handleEditSubmit() {
  try {
    await updateGroup(editForm.value.id, {
      name: editForm.value.name,
      description: editForm.value.description,
      maxMembers: editForm.value.maxMembers
    })
    ElMessage.success('更新成功')
    editVisible.value = false
    loadGroups()
  } catch { /* 拦截器处理 */ }
}

async function handleDismiss(row: any) {
  try {
    await ElMessageBox.confirm(`确定要解散群组「${row.name}」吗？此操作不可恢复。`, '解散群组', {
      confirmButtonText: '确定解散', cancelButtonText: '取消', type: 'warning'
    })
    await dismissGroup(row.id)
    ElMessage.success('群组已解散')
    loadGroups()
  } catch { /* 取消 */ }
}

function formatTime(dateStr?: string) {
  if (!dateStr) return '-'
  return dateStr.replace('T', ' ').substring(0, 16)
}

function roleLabel(role: string) {
  const map: Record<string, string> = { OWNER: '👑 群主', ADMIN: '🛡️ 管理员', MEMBER: '👤 成员' }
  return map[role] || role
}

onMounted(loadGroups)
</script>

<template>
  <div class="chat-manage">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <div class="search-inner">
        <span class="search-emoji">🔍</span>
        <input v-model="keyword" placeholder="搜索群组名称..." @keyup.enter="handleSearch" />
        <button class="search-btn" @click="handleSearch">搜索</button>
      </div>
    </div>

    <!-- 群组表格 -->
    <div class="table-card">
      <div class="card-header">
        <div class="card-title"><span class="title-icon">👥</span>群组管理</div>
        <span class="total-badge">共 {{ total }} 个群组</span>
      </div>

      <el-table :data="groupList" v-loading="loading" style="width:100%"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
        <el-table-column label="ID" width="72" align="center">
          <template #default="{ row }"><span class="id-badge">#{{ row.id }}</span></template>
        </el-table-column>
        <el-table-column label="群组名称" min-width="200">
          <template #default="{ row }">
            <div class="group-cell">
              <div class="group-avatar">{{ row.name?.charAt(0) || '群' }}</div>
              <div class="group-info">
                <div class="group-name">{{ row.name }}</div>
                <div class="group-desc">{{ row.description || '暂无描述' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="群主" min-width="120">
          <template #default="{ row }"><span class="owner-tag">👑 {{ row.ownerNickname }}</span></template>
        </el-table-column>
        <el-table-column label="成员数" width="100" align="center">
          <template #default="{ row }">
            <span class="member-count">👤 {{ row.memberCount }}<span v-if="row.maxMembers">/{{ row.maxMembers }}</span></span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="160" align="center">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="{ row }">
            <button class="action-btn detail" @click="handleViewDetail(row)" title="详情">📋</button>
            <button class="action-btn edit" @click="handleEdit(row)" title="编辑">✏️</button>
            <button class="action-btn danger" @click="handleDismiss(row)" title="解散">🗑️</button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total"
          layout="total, prev, pager, next" @current-change="handlePageChange" />
      </div>
    </div>

    <!-- ==================== 增强版详情弹窗 ==================== -->
    <el-dialog v-model="detailVisible" :title="detailGroup ? `${detailGroup.name} - 群组详情` : '群组详情'"
      width="780px" top="5vh" :close-on-click-modal="true">
      <!-- 标签页切换 -->
      <div class="detail-tabs">
        <button class="dtab" :class="{ active: detailTab === 'info' }" @click="handleDetailTabChange('info')">📋 基本信息</button>
        <button class="dtab" :class="{ active: detailTab === 'members' }" @click="handleDetailTabChange('members')">👥 成员列表</button>
        <button class="dtab" :class="{ active: detailTab === 'chat' }" @click="handleDetailTabChange('chat')">💬 聊天记录</button>
      </div>

      <!-- 基本信息 -->
      <div v-if="detailTab === 'info'" v-loading="detailLoading" class="detail-body">
        <template v-if="detailGroup">
          <div class="detail-card">
            <div class="detail-row"><span class="detail-label">群组ID</span><span>#{{ detailGroup.id }}</span></div>
            <div class="detail-row"><span class="detail-label">群组名称</span><span>{{ detailGroup.name }}</span></div>
            <div class="detail-row"><span class="detail-label">群主</span><span>👑 {{ detailGroup.ownerNickname }}</span></div>
            <div class="detail-row"><span class="detail-label">描述</span><span>{{ detailGroup.description || '暂无' }}</span></div>
            <div class="detail-row"><span class="detail-label">成员数</span><span>{{ detailGroup.memberCount }} / {{ detailGroup.maxMembers }}</span></div>
            <div class="detail-row"><span class="detail-label">创建时间</span><span>{{ formatTime(detailGroup.createTime) }}</span></div>
            <div class="detail-row"><span class="detail-label">更新时间</span><span>{{ formatTime(detailGroup.updateTime) }}</span></div>
          </div>
        </template>
      </div>

      <!-- 成员列表 -->
      <div v-if="detailTab === 'members'" v-loading="memberLoading" class="detail-body">
        <el-table :data="memberList" style="width:100%"
          :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
          <el-table-column label="用户" min-width="180">
            <template #default="{ row }">
              <div class="author-cell">
                <div class="author-avatar" :style="{ backgroundColor: row.avatarColor || '#fda4af' }">
                  {{ row.userNickname?.charAt(0) || '?' }}
                </div>
                <div class="author-info">
                  <div class="author-name">{{ row.userNickname }}</div>
                  <div class="author-date">@{{ row.username }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="120" align="center">
            <template #default="{ row }"><span class="role-tag" :class="row.role?.toLowerCase()">{{ roleLabel(row.role) }}</span></template>
          </el-table-column>
          <el-table-column label="加入时间" width="160" align="center">
            <template #default="{ row }">{{ formatTime(row.joinTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="center">
            <template #default="{ row }">
              <button v-if="row.role !== 'OWNER'" class="action-btn danger"
                @click="handleRemoveMember(row.groupId, row.userId, row.userNickname)" title="移除">🗑️</button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 聊天记录 -->
      <div v-if="detailTab === 'chat'" class="detail-body">
        <ChatHistoryView
          :messages="chatList" :loading="chatLoading"
          :total="chatTotal" :page="chatPage" :page-size="chatPageSize"
          @page-change="handleChatPageChange"
        />
      </div>
    </el-dialog>

    <!-- 编辑群组弹窗 -->
    <el-dialog v-model="editVisible" title="编辑群组" width="480px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="群组名称">
          <el-input v-model="editForm.name" placeholder="请输入群组名称" />
        </el-form-item>
        <el-form-item label="群组描述">
          <el-input v-model="editForm.description" type="textarea" :rows="3" placeholder="请输入群组描述" />
        </el-form-item>
        <el-form-item label="人数上限">
          <el-input-number v-model="editForm.maxMembers" :min="2" :max="1000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="dialog-btn cancel" @click="editVisible = false">取消</button>
        <button class="dialog-btn confirm" @click="handleEditSubmit">保存</button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.group-cell { display: flex; align-items: center; gap: 12px; }
.group-avatar {
  width: 40px; height: 40px; border-radius: 14px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: white; font-weight: 700; font-size: 15px;
  box-shadow: var(--shadow-soft);
}
.group-info { min-width: 0; }
.group-name { font-weight: 600; color: var(--text-primary); font-size: 14px; }
.group-desc { font-size: 12px; color: var(--text-muted); margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 200px; }

.owner-tag { font-size: 13px; color: var(--warning-500); font-weight: 600; }
.member-count { font-size: 13px; color: var(--brand-600); font-weight: 600; }

:deep(.el-dialog__body) { padding: 0 24px 24px; }

/* ===== 详情弹窗标签页 ===== */
.detail-tabs {
  display: flex; gap: 6px; padding: 16px 0 12px; border-bottom: 1px solid var(--border-color); margin-bottom: 16px; flex-wrap: wrap;
}
.dtab {
  padding: 8px 20px; border: 1px solid var(--border-color); background: var(--surface-1); border-radius: 12px;
  font-size: 13px; font-weight: 600; color: var(--text-muted); cursor: pointer; transition: all 0.2s;
}
.dtab:hover { border-color: var(--brand-200); color: var(--brand-600); background: var(--hover-bg); }
.dtab.active {
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600)); color: white;
  border-color: transparent; box-shadow: var(--shadow-soft);
}

.detail-body { min-height: 200px; }
.detail-card { background: var(--surface-2); border-radius: 16px; padding: 20px; border: 1px solid var(--border-color); }
.detail-row { display: flex; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid var(--border-color); font-size: 14px; color: var(--text-regular); gap: 16px; }
.detail-row:last-child { border-bottom: none; }
.detail-label { font-weight: 600; color: var(--text-muted); }

/* 成员列表 */
.author-cell { display: flex; align-items: center; gap: 12px; }
.author-avatar {
  width: 36px; height: 36px; border-radius: 12px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  color: white; font-weight: 700; font-size: 14px;
}
.author-info { min-width: 0; }
.author-name { font-weight: 600; color: var(--text-primary); font-size: 13px; }
.author-date { font-size: 12px; color: var(--text-muted); }
.role-tag { font-size: 12px; font-weight: 600; padding: 2px 8px; border-radius: 8px; }
.role-tag.owner { color: var(--warning-500); background: rgba(217, 119, 6, 0.14); }
.role-tag.admin { color: var(--brand-600); background: rgba(37, 99, 235, 0.12); }
.role-tag.member { color: var(--text-muted); background: var(--surface-2); }
</style>

