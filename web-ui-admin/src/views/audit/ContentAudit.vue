<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getPendingContent, auditContent, batchAuditContent } from '@/api/settings'
import { checkAiAudit } from '@/api/ai'
import type { AiAuditResponse, AiAuditScene } from '@/api/ai'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { useDictStore } from '@/stores/dict'
import type { PendingContentVO } from '@/types'

const dictStore = useDictStore()
const loading = ref(false)
const contentType = ref<'article' | 'message'>('article')
const list = ref<PendingContentVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeMedium)
const selectedIds = ref<number[]>([])

// AI 预审中（按行 ID 记录，避免整表 loading）
const aiAuditingIds = ref<number[]>([])

const levelLabels: Record<string, string> = {
  none: '无风险',
  low: '低风险',
  medium: '中风险',
  high: '高风险',
}

const suggestionLabels: Record<string, string> = {
  pass: '建议通过',
  review: '建议人工复核',
  reject: '建议拒绝',
}

async function loadData() {
  loading.value = true
  try {
    const res = await getPendingContent({ type: contentType.value, page: page.value, pageSize: pageSize.value })
    list.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

function switchType(type: 'article' | 'message') {
  contentType.value = type
  page.value = 1
  selectedIds.value = []
  loadData()
}

async function handleAudit(id: number, status: number) {
  const label = status === 1 ? '通过' : '拒绝'
  try {
    await auditContent(contentType.value, id, status)
    ElMessage.success(`已${label}`)
    loadData()
  } catch { ElMessage.error('操作失败') }
}

async function handleBatchAudit(status: number) {
  if (!selectedIds.value.length) { ElMessage.warning('请先选择内容'); return }
  const label = status === 1 ? '通过' : '拒绝'
  try {
    await ElMessageBox.confirm(`确定要批量${label} ${selectedIds.value.length} 条内容吗？`, '批量审核', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await batchAuditContent(contentType.value, selectedIds.value, status)
    ElMessage.success(`已批量${label} ${selectedIds.value.length} 条内容`)
    selectedIds.value = []
    loadData()
  } catch { /* 取消 */ }
}

function handleSelectionChange(rows: PendingContentVO[]) {
  selectedIds.value = rows.map(r => r.id)
}

function handlePageChange(val: number) { page.value = val; loadData() }

function formatTime(t?: string) {
  if (!t) return '-'
  return String(t).replace('T', ' ').substring(0, 16)
}

/** 截取摘要文本 */
function truncate(text: string, len = 80) {
  if (!text) return '-'
  return text.length > len ? text.substring(0, len) + '...' : text
}

/** AI 预审：只读提示，不影响通过/拒绝逻辑 */
async function handleAiAudit(row: PendingContentVO) {
  // 文章场景优先用正文，列表未返回正文时退化为标题 + 摘要
  const text = (row.content || [row.title, row.summary].filter(Boolean).join('\n')).trim()
  if (!text) {
    ElMessage.warning('内容为空，无法预审')
    return
  }
  aiAuditingIds.value = [...aiAuditingIds.value, row.id]
  try {
    const scene: AiAuditScene = contentType.value === 'article' ? 'article' : 'message'
    const res = await checkAiAudit({ content: text, scene })
    showAiAuditResult(res.data, `${contentType.value === 'article' ? '文章' : '留言'} #${row.id}`)
  } catch { /* 拦截器处理 */ }
  finally { aiAuditingIds.value = aiAuditingIds.value.filter(id => id !== row.id) }
}

/** 以只读弹窗展示预审建议 */
function showAiAuditResult(data: AiAuditResponse | undefined, title: string) {
  if (!data) {
    ElMessage.warning('预审未返回结果')
    return
  }
  const riskyText = data.risky ? '命中风险' : '未发现明显风险'
  const levelText = levelLabels[data.level] || data.level || '-'
  const suggestionText = data.suggestion ? (suggestionLabels[data.suggestion] || data.suggestion) : '-'
  const categories = data.categories?.length ? data.categories.join('、') : '无'

  const lines = [
    `<p><strong>判定：</strong>${riskyText}（${levelText}）</p>`,
    `<p><strong>建议：</strong>${suggestionText}</p>`,
    `<p><strong>风险类别：</strong>${escapeHtml(categories)}</p>`,
    data.reason ? `<p><strong>命中原因：</strong>${escapeHtml(data.reason)}</p>` : '',
    data.elapsedMs != null ? `<p class="ai-audit-meta">模型 ${escapeHtml(data.model || '-')} · 耗时 ${data.elapsedMs} ms</p>` : '',
    `<p class="ai-audit-meta">以上结果仅供参考，审核结论仍以人工判断为准</p>`,
  ].filter(Boolean)

  ElMessageBox.alert(lines.join(''), `AI 预审 · ${title}`, {
    dangerouslyUseHTMLString: true,
    confirmButtonText: '知道了',
    customClass: 'ai-audit-result',
  }).catch(() => { /* 关闭弹窗 */ })
}

/** 转义用户内容，避免 HTML 注入 */
function escapeHtml(text: string) {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

onMounted(loadData)
</script>

<template>
  <div class="audit-page">
    <div class="page-header">
      <div>
        <h3>📋 内容审核</h3>
        <p class="page-desc">审核用户发布的文章和留言，通过后才会公开显示</p>
      </div>
      <div class="header-actions">
        <el-button type="success" :disabled="!selectedIds.length" @click="handleBatchAudit(1)">
          ✅ 批量通过 ({{ selectedIds.length }})
        </el-button>
        <el-button type="danger" :disabled="!selectedIds.length" @click="handleBatchAudit(2)">
          ❌ 批量拒绝 ({{ selectedIds.length }})
        </el-button>
      </div>
    </div>

    <!-- 类型切换 -->
    <div class="type-tabs">
      <button :class="['type-tab', { active: contentType === 'article' }]" @click="switchType('article')">
        📄 待审核文章
      </button>
      <button :class="['type-tab', { active: contentType === 'message' }]" @click="switchType('message')">
        💬 待审核留言
      </button>
    </div>

    <!-- 内容列表 -->
    <div class="table-card">
      <el-table :data="list" v-loading="loading" style="width:100%" @selection-change="handleSelectionChange"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px' }">
        <el-table-column type="selection" width="50" />
        <el-table-column label="ID" prop="id" width="72" align="center">
          <template #default="{ row }"><span class="id-badge">#{{ row.id }}</span></template>
        </el-table-column>

        <!-- 文章模式列 -->
        <template v-if="contentType === 'article'">
          <el-table-column label="文章标题" min-width="240">
            <template #default="{ row }">
              <p class="content-title">{{ row.title }}</p>
              <p class="content-summary">{{ truncate(row.summary) }}</p>
            </template>
          </el-table-column>
        </template>

        <!-- 留言模式列 -->
        <template v-else>
          <el-table-column label="留言内容" min-width="300">
            <template #default="{ row }">
              <p class="content-text">{{ row.content }}</p>
            </template>
          </el-table-column>
        </template>

        <el-table-column label="发布者" width="120" align="center">
          <template #default="{ row }">
            <span class="author-name">{{ row.authorName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="160" align="center">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="290" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="success" size="small" @click="handleAudit(row.id, 1)">✅ 通过</el-button>
            <el-button type="danger" size="small" @click="handleAudit(row.id, 2)">❌ 拒绝</el-button>
            <el-button
              type="primary"
              size="small"
              plain
              :loading="aiAuditingIds.includes(row.id)"
              @click="handleAiAudit(row)"
            >
              AI 预审
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total"
          layout="total, prev, pager, next" @current-change="handlePageChange" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.audit-page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; margin-bottom: 20px; }
.page-header h3 { font-size: 16px; font-weight: 600; color: var(--text-primary); margin: 0; }
.page-desc { font-size: 13px; color: var(--text-muted); margin-top: 4px; }
.header-actions { display: flex; gap: 8px; flex-wrap: wrap; }

.type-tabs { display: flex; gap: 8px; margin-bottom: 16px; flex-wrap: wrap; }
.type-tab {
  padding: 8px 20px; border: 1px solid var(--border-color); border-radius: 12px;
  background: var(--surface-1); font-size: 14px; font-weight: 500; color: var(--text-muted);
  cursor: pointer; transition: all 0.2s;
}
.type-tab:hover { border-color: var(--brand-200); color: var(--brand-600); background: var(--hover-bg); }
.type-tab.active { background: var(--brand-500); color: #fff; border-color: var(--brand-500); }

.table-card { background: var(--surface-1); border-radius: 16px; border: 1px solid var(--border-color); overflow: hidden; }
.id-badge { font-size: 12px; font-weight: 700; color: var(--text-muted); background: var(--surface-2); padding: 2px 8px; border-radius: 8px; font-family: monospace; }
.content-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin: 0 0 4px; }
.content-summary { font-size: 13px; color: var(--text-muted); margin: 0; line-height: 1.5; }
.content-text { font-size: 14px; color: var(--text-regular); line-height: 1.6; word-break: break-word; margin: 0; }
.author-name { font-size: 13px; color: var(--text-regular); font-weight: 500; }
.pagination-wrap { padding: 16px 24px; display: flex; justify-content: flex-end; border-top: 1px solid var(--border-color); }

:deep(.el-table) { --el-table-border-color: transparent; --el-table-row-hover-bg-color: var(--hover-bg); }
:deep(.el-table td.el-table__cell) { border-bottom: 1px solid var(--surface-2); padding: 14px 0; }

@media (max-width: 768px) {
  .page-header { flex-direction: column; }
}
</style>

<style>
/* AI 预审结果弹窗（ElMessageBox 挂在 body 上，需非 scoped 样式） */
.ai-audit-result .el-message-box__message p {
  margin: 0 0 8px;
  font-size: 13px;
  color: var(--text-regular);
  line-height: 1.6;
}

.ai-audit-result .el-message-box__message p:last-child {
  margin-bottom: 0;
}

.ai-audit-result .el-message-box__message p.ai-audit-meta {
  font-size: 12px;
  color: var(--text-muted);
}
</style>
