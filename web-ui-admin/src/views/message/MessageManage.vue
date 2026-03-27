<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getMessageList, getMessageDetail, deleteMessage, deleteMessageComment } from '@/api/message'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { MessageVO } from '@/types'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()
const loading = ref(false)
const messageList = ref<MessageVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeDefault)
const keyword = ref('')

// 详情弹窗
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailMessage = ref<MessageVO | null>(null)

async function loadMessages() {
  loading.value = true
  try {
    const res = await getMessageList({ page: page.value, pageSize: pageSize.value, keyword: keyword.value })
    messageList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

function handleSearch() { page.value = 1; loadMessages() }
function handlePageChange(val: number) { page.value = val; loadMessages() }

async function handleViewDetail(msg: MessageVO) {
  detailVisible.value = true
  detailLoading.value = true
  detailMessage.value = null
  try {
    const res = await getMessageDetail(msg.id)
    detailMessage.value = res.data
  } catch {
    ElMessage.error('加载详情失败')
  } finally {
    detailLoading.value = false
  }
}

async function handleDeleteComment(commentId: number) {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '删除评论', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteMessageComment(commentId)
    ElMessage.success('评论已删除~')
    // 刷新详情
    if (detailMessage.value) {
      const res = await getMessageDetail(detailMessage.value.id)
      detailMessage.value = res.data
    }
  } catch { /* 取消 */ }
}

async function handleDelete(msg: MessageVO) {
  try {
    await ElMessageBox.confirm('确定要让这条留言消失吗？🥺', '温馨提示', {
      confirmButtonText: '确定删除',
      cancelButtonText: '再想想',
      type: 'warning'
    })
    await deleteMessage(msg.id)
    ElMessage.success('已轻轻移除~')
    loadMessages()
  } catch { /* 取消 */ }
}

function formatDate(dateStr: string) {
  if (!dateStr) return '-'
  return dateStr.substring(0, 10)
}

function formatTime(dateStr?: string) {
  if (!dateStr) return '-'
  return dateStr.replace('T', ' ').substring(0, 16)
}

onMounted(loadMessages)
</script>

<template>
  <div class="message-manage">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <div class="search-inner">
        <span class="search-emoji">🔍</span>
        <input v-model="keyword" placeholder="搜索留言内容..." @keyup.enter="handleSearch" />
        <button class="search-btn" @click="handleSearch">搜索</button>
      </div>
    </div>

    <!-- 留言表格卡片 -->
    <div class="table-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">💌</span>
          留言花园
        </div>
        <span class="total-badge">共 {{ total }} 条留言</span>
      </div>

      <el-table
        :data="messageList"
        v-loading="loading"
        style="width:100%"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }"
      >
        <el-table-column label="ID" width="72" align="center">
          <template #default="{ row }">
            <span class="id-badge">#{{ row.id }}</span>
          </template>
        </el-table-column>

        <el-table-column label="留言者" min-width="180">
          <template #default="{ row }">
            <div class="author-cell">
              <div class="author-avatar" :style="{ backgroundColor: row.authorColor || '#fda4af' }">
                {{ row.author?.charAt(0) || '💬' }}
              </div>
              <div class="author-info">
                <div class="author-name">{{ row.author || '匿名小可爱' }}</div>
                <div class="author-date">📅 {{ formatDate(row.timestamp) }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="留言内容" min-width="280">
          <template #default="{ row }">
            <div class="content-text" @click="handleViewDetail(row)">{{ row.content }}</div>
          </template>
        </el-table-column>

        <el-table-column label="分类" width="130" align="center">
          <template #default="{ row }">
            <span class="category-tag">🏷️ {{ row.category || '未分类' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="互动" width="140">
          <template #default="{ row }">
            <div class="data-row">
              <span class="data-item"><span class="data-icon">👍</span>{{ row.likes || 0 }}</span>
              <span class="data-item"><span class="data-icon">👁</span>{{ row.views || 0 }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <button class="action-btn detail" @click="handleViewDetail(row)" title="查看详情">📋</button>
            <button class="action-btn danger" @click="handleDelete(row)" title="删除留言">🗑️</button>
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

    <!-- 留言详情弹窗 -->
    <el-dialog
      v-model="detailVisible"
      title="留言详情"
      width="640px"
      :close-on-click-modal="true"
      top="8vh"
    >
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detailMessage">
          <!-- 留言卡片 -->
          <div class="msg-card">
            <div class="msg-header">
              <div class="msg-author">
                <div class="msg-avatar" :style="{ backgroundColor: detailMessage.authorColor || '#a78bfa' }">
                  {{ detailMessage.author?.charAt(0) || '?' }}
                </div>
                <div>
                  <div class="msg-author-name">{{ detailMessage.author || '匿名' }}</div>
                  <div class="msg-time">{{ formatTime(detailMessage.timestamp) }}</div>
                </div>
              </div>
              <span class="msg-category">🏷️ {{ detailMessage.category || '未分类' }}</span>
            </div>
            <div class="msg-content">{{ detailMessage.content }}</div>
            <div class="msg-stats">
              <span>👍 {{ detailMessage.likes || 0 }} 点赞</span>
              <span>👁 {{ detailMessage.views || 0 }} 浏览</span>
              <span>💬 {{ detailMessage.comments?.length || 0 }} 评论</span>
            </div>
            <!-- 点赞人列表 -->
            <div class="msg-liked-by" v-if="detailMessage.likedBy?.length">
              <span class="liked-label">点赞的人：</span>
              <span class="liked-names">{{ detailMessage.likedBy.join('、') }}</span>
            </div>
          </div>

          <!-- 评论区 -->
          <div class="detail-comments">
            <div class="comments-header">
              <span>💬 评论区</span>
              <span class="comments-count">共 {{ detailMessage.comments?.length || 0 }} 条</span>
            </div>
            <div v-if="!detailMessage.comments?.length" class="comments-empty">
              暂无评论，安静得像一片雪地 ❄️
            </div>
            <div v-else class="comments-list">
              <div v-for="comment in detailMessage.comments" :key="comment.id" class="comment-item">
                <div class="comment-main">
                  <div class="comment-avatar" :style="{ backgroundColor: comment.authorColor || 'var(--text-muted)' }">
                    {{ comment.author?.charAt(0) || '?' }}
                  </div>
                  <div class="comment-body">
                    <div class="comment-top">
                      <span class="comment-author">{{ comment.author }}</span>
                      <span class="comment-time">{{ formatTime(comment.timestamp) }}</span>
                    </div>
                    <!-- 引用回复 -->
                    <div class="comment-quote" v-if="comment.quote">
                      <span class="quote-author">回复 {{ comment.quote.author }}：</span>
                      {{ comment.quote.content }}
                    </div>
                    <div class="comment-text">{{ comment.content }}</div>
                    <div class="comment-actions">
                      <button class="comment-del-btn" @click="handleDeleteComment(comment.id)">🗑️ 删除</button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.author-cell { display: flex; align-items: center; gap: 12px; }
.author-avatar {
  width: 40px; height: 40px; border-radius: 14px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  color: white; font-weight: 700; font-size: 15px;
  box-shadow: var(--shadow-soft); transition: transform 0.3s;
}
:deep(.el-table) tr:hover .author-avatar { transform: scale(1.08) rotate(3deg); }
.author-info { min-width: 0; }
.author-name { font-weight: 600; color: var(--text-primary); font-size: 14px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.author-date { font-size: 12px; color: var(--text-muted); margin-top: 2px; }

.content-text {
  font-size: 14px; color: var(--text-regular); line-height: 1.6; cursor: pointer;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  transition: color 0.2s;
}
.content-text:hover { color: var(--brand-600); }

.category-tag {
  display: inline-block; background: var(--surface-2); color: var(--text-muted);
  border: 1px solid var(--border-color);
  padding: 3px 12px; border-radius: 10px; font-size: 12px; font-weight: 600;
}
.data-row { display: flex; gap: 14px; }
.data-item { display: flex; align-items: center; gap: 3px; font-size: 13px; color: var(--text-muted); font-weight: 500; }
.data-icon { font-size: 12px; }

/* ===== 详情弹窗 ===== */
:deep(.el-dialog__body) { padding: 0 24px 24px; max-height: 78vh; overflow-y: auto; }

.detail-body { min-height: 150px; }

/* 留言卡片 */
.msg-card {
  background: var(--surface-2); border-radius: 16px; padding: 20px; margin-top: 8px; margin-bottom: 20px;
  border: 1px solid var(--border-color);
}
.msg-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 14px; gap: 12px; }
.msg-author { display: flex; align-items: center; gap: 10px; }
.msg-avatar {
  width: 40px; height: 40px; border-radius: 12px; display: flex; align-items: center; justify-content: center;
  color: white; font-weight: 700; font-size: 16px;
}
.msg-author-name { font-weight: 700; color: var(--text-primary); font-size: 15px; }
.msg-time { font-size: 12px; color: var(--text-muted); margin-top: 2px; }
.msg-category {
  font-size: 12px; color: var(--text-muted); background: var(--surface-1); padding: 4px 10px; border-radius: 8px;
  border: 1px solid var(--border-color);
}
.msg-content { font-size: 15px; color: var(--text-regular); line-height: 1.8; word-break: break-word; margin-bottom: 14px; }
.msg-stats { display: flex; gap: 16px; font-size: 13px; color: var(--text-muted); font-weight: 600; }
.msg-liked-by { margin-top: 10px; font-size: 12px; color: var(--text-muted); }
.liked-label { font-weight: 600; }
.liked-names { color: var(--text-regular); }

/* 评论区 */
.detail-comments { border-top: 1px solid var(--border-color); padding-top: 18px; }
.comments-header {
  display: flex; align-items: center; justify-content: space-between;
  font-size: 15px; font-weight: 700; color: var(--text-primary); margin-bottom: 14px;
}
.comments-count { font-size: 12px; font-weight: 500; color: var(--text-muted); }
.comments-empty { text-align: center; padding: 28px 0; color: var(--text-muted); opacity: 0.72; font-size: 14px; }
.comments-list { display: flex; flex-direction: column; gap: 2px; }

.comment-item { padding: 10px 0; }
.comment-item + .comment-item { border-top: 1px solid var(--border-color); }
.comment-main { display: flex; gap: 10px; }
.comment-avatar {
  width: 32px; height: 32px; border-radius: 10px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  color: white; font-weight: 700; font-size: 13px;
}
.comment-body { flex: 1; min-width: 0; }
.comment-top { display: flex; align-items: center; gap: 10px; margin-bottom: 3px; }
.comment-author { font-size: 13px; font-weight: 700; color: var(--text-primary); }
.comment-time { font-size: 11px; color: var(--text-muted); }
.comment-quote {
  background: var(--surface-3); padding: 6px 10px; border-radius: 8px; font-size: 12px;
  color: var(--text-muted); margin-bottom: 4px; border-left: 3px solid var(--border-color);
}
.quote-author { font-weight: 600; color: var(--text-regular); }
.comment-text { font-size: 14px; color: var(--text-regular); line-height: 1.6; word-break: break-word; }
.comment-actions { margin-top: 4px; display: flex; align-items: center; gap: 12px; }
.comment-del-btn {
  border: none; background: none; color: var(--danger-500); font-size: 12px; cursor: pointer;
  padding: 2px 6px; border-radius: 6px; transition: background-color 0.2s, opacity 0.2s; opacity: 0.72;
}
.comment-del-btn:hover { opacity: 1; background: rgba(220, 38, 38, 0.08); }
</style>


