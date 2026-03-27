<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getLoginLogs, clearLoginLogs } from '@/api/settings'
import type { LoginLogVO } from '@/api/settings'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()
const loading = ref(false)
const list = ref<LoginLogVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeMedium)
const keyword = ref('')
const successFilter = ref<boolean | null>(null)

async function loadData() {
  loading.value = true
  try {
    const res = await getLoginLogs({
      page: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      success: successFilter.value,
    })
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

function handleSearch() { page.value = 1; loadData() }
function handlePageChange(val: number) { page.value = val; loadData() }

async function handleClear() {
  try {
    await ElMessageBox.confirm('确定要清空所有登录日志吗？此操作不可恢复。', '清空日志 ⚠️', {
      confirmButtonText: '确定清空',
      cancelButtonText: '再想想',
      type: 'warning',
    })
    await clearLoginLogs()
    ElMessage.success('已清空~')
    loadData()
  } catch { /* 取消 */ }
}

function parseBrowser(ua?: string): string {
  if (!ua) return '-'
  if (ua.includes('Chrome') && !ua.includes('Edg')) return '🌐 Chrome'
  if (ua.includes('Edg')) return '🔵 Edge'
  if (ua.includes('Firefox')) return '🦊 Firefox'
  if (ua.includes('Safari') && !ua.includes('Chrome')) return '🧭 Safari'
  return '🌍 其他'
}

onMounted(loadData)
</script>

<template>
  <div class="login-logs">
    <!-- 页面头部 - 固定不滚动 -->
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">📋</span>
        <div>
          <h3>登录日志</h3>
          <p class="page-desc">记录所有用户的登录行为，包括成功和失败的尝试</p>
        </div>
      </div>
      <button class="danger-btn" @click="handleClear">🗑️ 清空日志</button>
    </div>

    <!-- 可滚动内容区 -->
    <div class="page-body">

    <!-- 搜索栏 -->
    <div class="search-bar">
      <div class="search-inner">
        <span class="search-emoji">🔍</span>
        <input
          v-model="keyword"
          placeholder="搜索用户名 / IP..."
          @keyup.enter="handleSearch"
        />
        <button class="search-btn" @click="handleSearch">搜索</button>
      </div>
      <el-select v-model="successFilter" placeholder="登录状态" clearable style="width: 140px" @change="handleSearch">
        <el-option label="✅ 成功" :value="true" />
        <el-option label="❌ 失败" :value="false" />
      </el-select>
    </div>

    <!-- 表格卡片 -->
    <div class="table-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">📝</span>
          登录记录
        </div>
        <span class="total-badge">共 {{ total }} 条记录</span>
      </div>

      <el-table
        :data="list"
        v-loading="loading"
        style="width:100%"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }"
      >
        <el-table-column label="用户名" width="140">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="user-emoji">👤</span>
              <span class="user-name-text">{{ row.username }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="IP 地址" width="160">
          <template #default="{ row }">
            <span class="ip-text">🌐 {{ row.ip }}</span>
          </template>
        </el-table-column>

        <el-table-column label="浏览器" width="130">
          <template #default="{ row }">
            <span class="browser-text">{{ parseBrowser(row.userAgent) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <span class="status-tag" :class="row.success ? 'success' : 'fail'">
              {{ row.success ? '✅ 成功' : '❌ 失败' }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="失败原因" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="reason-text">{{ row.failReason || '-' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="登录时间" width="180">
          <template #default="{ row }">
            <span class="date-text">📅 {{ row.loginTime }}</span>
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

    </div><!-- /page-body -->
  </div>
</template>

<style scoped>
.login-logs { display: flex; flex-direction: column; min-height: 100%; }

.page-header {
  display: flex; align-items: center; justify-content: space-between;
  flex-shrink: 0; padding-bottom: 20px;
}

.page-body {
  display: flex; flex-direction: column; gap: 20px;
  padding-bottom: 20px;
}
.header-left { display: flex; align-items: center; gap: 14px; }
.header-icon {
  width: 48px; height: 48px; border-radius: 16px; background: var(--brand-50);
  display: flex; align-items: center; justify-content: center; font-size: 22px;
  box-shadow: var(--shadow-soft);
}
.page-header h3 { font-size: 18px; font-weight: 700; color: var(--text-primary); margin: 0; }
.page-desc { font-size: 13px; color: var(--text-muted); margin-top: 2px; }

.danger-btn {
  padding: 10px 20px; background: rgba(220, 38, 38, 0.1);
  color: var(--danger-500); border: 1px solid rgba(220, 38, 38, 0.18); border-radius: 16px; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: all 0.2s; white-space: nowrap;
}
.danger-btn:hover { background: rgba(220, 38, 38, 0.14); transform: translateY(-1px); }

.user-cell { display: flex; align-items: center; gap: 8px; }
.user-emoji { font-size: 16px; }
.user-name-text { font-weight: 600; color: var(--text-primary); font-size: 14px; }
.ip-text { font-size: 13px; color: var(--text-muted); font-family: 'SF Mono', 'Cascadia Code', monospace; }
.browser-text { font-size: 13px; color: var(--text-muted); }
.reason-text { font-size: 13px; color: var(--text-muted); }
.date-text { font-size: 13px; color: var(--text-muted); }

.status-tag {
  display: inline-block; padding: 4px 12px; border-radius: 20px;
  font-size: 12px; font-weight: 700; white-space: nowrap;
}
.status-tag.success { background: rgba(15, 118, 110, 0.12); color: var(--success-500); }
.status-tag.fail { background: rgba(220, 38, 38, 0.12); color: var(--danger-500); }
</style>

