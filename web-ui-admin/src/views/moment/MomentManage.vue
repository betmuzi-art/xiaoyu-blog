<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { useDictStore } from '@/stores/dict'
import { deleteMoment, getMomentPage, updateMomentStatus } from '@/api/moment'
import type { AdminMomentVO } from '@/types'

const dictStore = useDictStore()
const loading = ref(false)
const momentList = ref<AdminMomentVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeDefault)
const keyword = ref('')
const status = ref<number | undefined>(undefined)

async function loadMoments() {
  loading.value = true
  try {
    const res = await getMomentPage({
      page: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: status.value
    })
    momentList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadMoments()
}

function handleReset() {
  keyword.value = ''
  status.value = undefined
  page.value = 1
  loadMoments()
}

function handlePageChange(value: number) {
  page.value = value
  loadMoments()
}

function formatTime(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').substring(0, 19)
}

function getStatusLabel(value?: number) {
  return value === 1 ? '显示中' : '已隐藏'
}

async function handleToggleStatus(row: AdminMomentVO) {
  const nextStatus = row.status === 1 ? 0 : 1
  const actionText = nextStatus === 1 ? '显示' : '隐藏'

  try {
    await ElMessageBox.confirm(`确定要${actionText}这条说说吗？`, `${actionText}说说`, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await updateMomentStatus(row.id, nextStatus)
    ElMessage.success(`说说已${actionText}`)
    await loadMoments()
  } catch {
  }
}

async function handleDelete(row: AdminMomentVO) {
  try {
    await ElMessageBox.confirm('确定要删除这条说说吗？删除后不可恢复。', '删除说说', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteMoment(row.id)
    ElMessage.success('说说已删除')
    if (momentList.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await loadMoments()
  } catch {
  }
}

onMounted(loadMoments)
</script>

<template>
  <div class="moment-manage">
    <div class="toolbar-card">
      <div class="toolbar-filters">
        <input
          v-model="keyword"
          class="search-input"
          placeholder="搜索说说内容"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="status" clearable placeholder="全部状态" class="status-select">
          <el-option :value="1" label="显示中" />
          <el-option :value="0" label="已隐藏" />
        </el-select>
        <button class="primary-btn" @click="handleSearch">搜索</button>
        <button class="ghost-btn" @click="handleReset">重置</button>
      </div>
      <div class="toolbar-summary">共 {{ total }} 条说说</div>
    </div>

    <div class="table-card">
      <el-table
        :data="momentList"
        v-loading="loading"
        style="width: 100%"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }"
      >
        <el-table-column label="ID" width="90" align="center">
          <template #default="{ row }">
            <span class="id-badge">#{{ row.id }}</span>
          </template>
        </el-table-column>

        <el-table-column label="发送者" min-width="190">
          <template #default="{ row }">
            <div class="author-cell">
              <div class="author-avatar" :style="{ backgroundColor: row.authorColor || '#8b5cf6' }">
                {{ row.authorName?.charAt(0) || '说' }}
              </div>
              <div class="author-info">
                <div class="author-name">{{ row.authorName || '未知用户' }}</div>
                <div class="author-sub">用户 ID：{{ row.userId || '-' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="说说内容" min-width="360">
          <template #default="{ row }">
            <div class="content-text" :title="row.content">{{ row.content }}</div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <span class="status-tag" :class="row.status === 1 ? 'visible' : 'hidden'">
              {{ getStatusLabel(row.status) }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="发布时间" width="180" align="center">
          <template #default="{ row }">
            <span class="time-text">{{ formatTime(row.createTime) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="180" align="center" fixed="right">
          <template #default="{ row }">
            <div class="action-group">
              <button
                class="action-btn"
                :class="row.status === 1 ? 'warning' : 'success'"
                @click="handleToggleStatus(row)"
              >
                {{ row.status === 1 ? '隐藏' : '显示' }}
              </button>
              <button class="action-btn danger" @click="handleDelete(row)">删除</button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.moment-manage {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toolbar-card,
.table-card {
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 18px;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.04);
}

.toolbar-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 18px 20px;
}

.toolbar-filters {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.search-input {
  width: min(280px, 72vw);
  height: 40px;
  padding: 0 14px;
  border-radius: 12px;
  border: 1px solid var(--border-color);
  background: var(--surface-2);
  color: var(--text-primary);
  outline: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.search-input:focus {
  border-color: var(--brand-500);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.12);
}

:deep(.status-select) {
  width: 140px;
}

:deep(.status-select .el-input__wrapper) {
  min-height: 40px;
  border-radius: 12px;
  box-shadow: none;
  background: var(--surface-2);
}

.toolbar-summary {
  color: var(--text-muted);
  font-size: 14px;
  font-weight: 600;
}

.primary-btn,
.ghost-btn,
.action-btn {
  border: none;
  cursor: pointer;
  transition: transform 0.2s ease, opacity 0.2s ease, background-color 0.2s ease;
}

.primary-btn:hover,
.ghost-btn:hover,
.action-btn:hover {
  transform: translateY(-1px);
}

.primary-btn,
.ghost-btn {
  height: 40px;
  padding: 0 16px;
  border-radius: 12px;
  font-weight: 600;
}

.primary-btn {
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: #fff;
}

.ghost-btn {
  background: var(--surface-2);
  color: var(--text-regular);
  border: 1px solid var(--border-color);
}

.table-card {
  padding: 10px 14px 16px;
}

.id-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 54px;
  height: 28px;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--text-regular);
  font-size: 12px;
  font-weight: 700;
}

.author-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.author-avatar {
  width: 40px;
  height: 40px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 15px;
  font-weight: 800;
  flex-shrink: 0;
}

.author-info {
  min-width: 0;
}

.author-name {
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 700;
}

.author-sub,
.time-text {
  color: var(--text-muted);
  font-size: 12px;
}

.content-text {
  color: var(--text-regular);
  line-height: 1.7;
  word-break: break-word;
  white-space: pre-wrap;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 74px;
  height: 30px;
  padding: 0 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.status-tag.visible {
  background: rgba(34, 197, 94, 0.12);
  color: #16a34a;
}

.status-tag.hidden {
  background: rgba(148, 163, 184, 0.16);
  color: #64748b;
}

.action-group {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.action-btn {
  min-width: 58px;
  height: 32px;
  padding: 0 12px;
  border-radius: 10px;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}

.action-btn.success {
  background: #10b981;
}

.action-btn.warning {
  background: #f59e0b;
}

.action-btn.danger {
  background: #ef4444;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

@media (max-width: 768px) {
  .toolbar-card {
    padding: 16px;
  }

  .table-card {
    padding: 8px 8px 16px;
  }

  .toolbar-filters {
    width: 100%;
  }

  .search-input,
  :deep(.status-select) {
    width: 100%;
  }

  .toolbar-summary {
    width: 100%;
  }
}
</style>
