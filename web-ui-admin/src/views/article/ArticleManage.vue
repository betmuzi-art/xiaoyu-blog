<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getArticleList, getArticleDetail, getArticleComments, deleteArticle, deleteArticleComment, toggleArticleTop, toggleArticleFeatured } from '@/api/article'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { ArticleVO, ArticleCommentVO } from '@/types'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()
const loading = ref(false)
const articleList = ref<ArticleVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeDefault)
const keyword = ref('')

// 详情弹窗
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailArticle = ref<ArticleVO | null>(null)
const commentList = ref<ArticleCommentVO[]>([])

async function loadArticles() {
  loading.value = true
  try {
    const res = await getArticleList({ page: page.value, size: pageSize.value, keyword: keyword.value })
    articleList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

function handleSearch() { page.value = 1; loadArticles() }
function handlePageChange(val: number) { page.value = val; loadArticles() }

async function handleViewDetail(article: ArticleVO) {
  detailVisible.value = true
  detailLoading.value = true
  detailArticle.value = null
  commentList.value = []

  try {
    const [detailRes, commentsRes] = await Promise.all([
      getArticleDetail(article.id),
      getArticleComments(article.id),
    ])
    detailArticle.value = detailRes.data
    commentList.value = commentsRes.data || []
  } catch {
    ElMessage.error('加载详情失败')
  } finally {
    detailLoading.value = false
  }
}

async function handleDelete(article: ArticleVO) {
  try {
    await ElMessageBox.confirm(`确定要删除「${article.title}」吗？`, '警告 ⚠️', {
      confirmButtonText: '确定删除',
      cancelButtonText: '再想想',
      type: 'warning'
    })
    await deleteArticle(article.id)
    ElMessage.success('删除成功~')
    loadArticles()
  } catch { /* 取消 */ }
}

async function handleToggleTop(article: ArticleVO) {
  try {
    await toggleArticleTop(article.id)
    article.isTop = !article.isTop
    ElMessage.success(article.isTop ? '已置顶' : '已取消置顶')
  } catch {
    ElMessage.error('操作失败')
  }
}

async function handleToggleFeatured(article: ArticleVO) {
  try {
    await toggleArticleFeatured(article.id)
    article.isFeatured = !article.isFeatured
    ElMessage.success(article.isFeatured ? '已设为精选' : '已取消精选')
  } catch {
    ElMessage.error('操作失败')
  }
}

function getStatusStyle(status?: number) {
  if (status === 1) return { bg: 'rgba(15, 118, 110, 0.12)', color: 'var(--success-500)', label: '已发布' }
  if (status === 2) return { bg: 'rgba(217, 119, 6, 0.14)', color: 'var(--warning-500)', label: '已下架' }
  return { bg: 'var(--surface-2)', color: 'var(--text-muted)', label: '草稿' }
}

function formatTime(t?: string) {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 16)
}

// 递归统计评论总数（含回复）
function countComments(list: ArticleCommentVO[]): number {
  let count = 0
  for (const c of list) {
    count++
    if (c.replies?.length) count += countComments(c.replies)
  }
  return count
}

// 删除评论
async function handleDeleteComment(comment: ArticleCommentVO) {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '删除评论', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteArticleComment(comment.id)
    ElMessage.success('评论已删除~')
    // 刷新评论列表
    if (detailArticle.value) {
      const res = await getArticleComments(detailArticle.value.id)
      commentList.value = res.data || []
    }
  } catch { /* 取消 */ }
}

onMounted(loadArticles)
</script>

<template>
  <div class="article-manage">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <div class="search-inner">
        <span class="search-emoji">🔍</span>
        <input v-model="keyword" placeholder="搜索文章标题..." @keyup.enter="handleSearch" />
        <button class="search-btn" @click="handleSearch">搜索</button>
      </div>
    </div>

    <!-- 文章表格 -->
    <div class="table-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">📄</span>
          内容花园
        </div>
        <span class="total-badge">共 {{ total }} 篇文章</span>
      </div>

      <el-table
        :data="articleList"
        v-loading="loading"
        style="width:100%"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }"
      >
        <el-table-column label="ID" width="72" align="center">
          <template #default="{ row }">
            <span class="id-badge">#{{ row.id }}</span>
          </template>
        </el-table-column>

        <el-table-column label="文章信息" min-width="280">
          <template #default="{ row }">
            <div class="article-cell">
              <div class="article-cover" v-if="row.cover">
                <img :src="row.cover" alt="" />
              </div>
              <div class="article-cover placeholder" v-else>📄</div>
              <div class="article-info">
                <div class="article-title" @click="handleViewDetail(row)">{{ row.title }}</div>
                <div class="article-meta">
                  <span>✍️ {{ row.authorName || '佚名' }}</span>
                  <span>📅 {{ row.createTime?.substring(0, 10) || '-' }}</span>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="分类" width="130" align="center">
          <template #default="{ row }">
            <span class="category-tag">{{ row.categoryName || '未分类' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="数据" width="200">
          <template #default="{ row }">
            <div class="data-row">
              <span class="data-item"><span class="data-icon">👁</span>{{ row.views || 0 }}</span>
              <span class="data-item"><span class="data-icon">👍</span>{{ row.likes || 0 }}</span>
              <span class="data-item"><span class="data-icon">💬</span>{{ row.comments || 0 }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="220" align="center">
          <template #default="{ row }">
            <div class="status-group">
              <span
                class="status-tag"
                :style="{ background: getStatusStyle(row.status).bg, color: getStatusStyle(row.status).color }"
              >
                {{ getStatusStyle(row.status).label }}
              </span>
              <span v-if="row.isTop" class="flag-tag top">📌 置顶</span>
              <span v-if="row.isFeatured" class="flag-tag featured">⭐ 精选</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="180" align="center" fixed="right">
          <template #default="{ row }">
            <button class="action-btn" :class="row.isTop ? 'active' : 'normal'" @click="handleToggleTop(row)" :title="row.isTop ? '取消置顶' : '置顶'">📌</button>
            <button class="action-btn" :class="row.isFeatured ? 'active' : 'normal'" @click="handleToggleFeatured(row)" :title="row.isFeatured ? '取消精选' : '精选'">⭐</button>
            <button class="action-btn detail" @click="handleViewDetail(row)" title="查看详情">📋</button>
            <button class="action-btn danger" @click="handleDelete(row)" title="删除文章">🗑️</button>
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

    <!-- 文章详情弹窗 -->
    <el-dialog
      v-model="detailVisible"
      title="文章详情"
      width="780px"
      :close-on-click-modal="true"
      class="detail-dialog"
      top="5vh"
    >
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detailArticle">
          <!-- 文章头部 -->
          <div class="detail-header">
            <h2 class="detail-title">{{ detailArticle.title }}</h2>
            <div class="detail-meta-row">
              <div class="detail-author">
                <div class="author-avatar" :style="{ backgroundColor: detailArticle.authorColor || '#a78bfa' }">
                  {{ detailArticle.authorName?.charAt(0) || '?' }}
                </div>
                <span>{{ detailArticle.authorName || '佚名' }}</span>
              </div>
              <span class="detail-time">📅 {{ formatTime(detailArticle.createTime) }}</span>
              <span
                class="status-tag"
                :style="{ background: getStatusStyle(detailArticle.status).bg, color: getStatusStyle(detailArticle.status).color }"
              >
                {{ getStatusStyle(detailArticle.status).label }}
              </span>
            </div>
            <!-- 标签 -->
            <div class="detail-tags" v-if="detailArticle.tags?.length">
              <span class="tag-item" v-for="tag in detailArticle.tags" :key="tag.id">{{ tag.name }}</span>
            </div>
          </div>

          <!-- 统计数据 -->
          <div class="detail-stats">
            <div class="stat-chip">👁 浏览 {{ detailArticle.views || 0 }}</div>
            <div class="stat-chip">👍 点赞 {{ detailArticle.likes || 0 }}</div>
            <div class="stat-chip">⭐ 收藏 {{ detailArticle.collections || 0 }}</div>
            <div class="stat-chip">💬 评论 {{ detailArticle.comments || 0 }}</div>
          </div>

          <!-- 摘要 -->
          <div class="detail-summary" v-if="detailArticle.summary">
            <span class="summary-label">📝 摘要</span>
            <p>{{ detailArticle.summary }}</p>
          </div>

          <!-- 文章正文 -->
          <div class="detail-content" v-if="detailArticle.contentHtml">
            <div class="content-label">📖 正文内容</div>
            <div class="content-html" v-html="detailArticle.contentHtml"></div>
          </div>

          <!-- 评论区 -->
          <div class="detail-comments">
            <div class="comments-header">
              <span>💬 评论区</span>
              <span class="comments-count">共 {{ countComments(commentList) }} 条评论</span>
            </div>
            <div v-if="commentList.length === 0" class="comments-empty">
              暂无评论，安静得像一片雪地 ❄️
            </div>
            <div v-else class="comments-list">
              <div v-for="comment in commentList" :key="comment.id" class="comment-item">
                <div class="comment-main">
                  <div class="comment-avatar" :style="{ backgroundColor: comment.avatarColor || 'var(--text-muted)' }">
                    {{ comment.nickname?.charAt(0) || '?' }}
                  </div>
                  <div class="comment-body">
                    <div class="comment-top">
                      <span class="comment-author">{{ comment.nickname || comment.username }}</span>
                      <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
                    </div>
                    <div class="comment-text" :class="{ deleted: comment.isDeleted }">
                      {{ comment.isDeleted ? '该评论已被删除' : comment.content }}
                    </div>
                    <div class="comment-actions" v-if="!comment.isDeleted">
                      <span>👍 {{ comment.likes || 0 }}</span>
                      <button class="comment-del-btn" @click="handleDeleteComment(comment)">🗑️ 删除</button>
                    </div>
                  </div>
                </div>
                <!-- 子回复 -->
                <div v-if="comment.replies?.length" class="comment-replies">
                  <div v-for="reply in comment.replies" :key="reply.id" class="comment-item reply">
                    <div class="comment-main">
                      <div class="comment-avatar small" :style="{ backgroundColor: reply.avatarColor || 'var(--text-muted)' }">
                        {{ reply.nickname?.charAt(0) || '?' }}
                      </div>
                      <div class="comment-body">
                        <div class="comment-top">
                          <span class="comment-author">{{ reply.nickname || reply.username }}</span>
                          <span class="comment-time">{{ formatTime(reply.createTime) }}</span>
                        </div>
                        <div class="comment-text" :class="{ deleted: reply.isDeleted }">
                          {{ reply.isDeleted ? '该评论已被删除' : reply.content }}
                        </div>
                        <div class="comment-actions" v-if="!reply.isDeleted">
                          <span>👍 {{ reply.likes || 0 }}</span>
                          <button class="comment-del-btn" @click="handleDeleteComment(reply)">🗑️ 删除</button>
                        </div>
                      </div>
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
/* 文章信息 */
.article-cell { display: flex; align-items: center; gap: 12px; }
.article-cover {
  width: 56px; height: 40px; border-radius: 10px; overflow: hidden; flex-shrink: 0; background: var(--surface-2);
}
.article-cover img { width: 100%; height: 100%; object-fit: cover; }
.article-cover.placeholder { display: flex; align-items: center; justify-content: center; font-size: 20px; }
.article-info { min-width: 0; }
.article-title {
  font-weight: 600; color: var(--text-primary); font-size: 14px;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  cursor: pointer; transition: color 0.2s;
}
.article-title:hover { color: var(--brand-600); }
.article-meta { display: flex; gap: 12px; font-size: 12px; color: var(--text-muted); margin-top: 3px; }
.category-tag {
  display: inline-block; background: var(--surface-2); color: var(--text-muted);
  border: 1px solid var(--border-color);
  padding: 3px 12px; border-radius: 10px; font-size: 12px; font-weight: 600;
}
.data-row { display: flex; gap: 14px; }
.data-item { display: flex; align-items: center; gap: 3px; font-size: 13px; color: var(--text-muted); font-weight: 500; }
.data-icon { font-size: 12px; }
.status-tag { display: inline-block; padding: 3px 12px; border-radius: 10px; font-size: 12px; font-weight: 700; }

.action-btn.normal { opacity: 0.42; }
.action-btn.normal:hover { opacity: 0.88; background: var(--hover-bg); transform: scale(1.1); }
.action-btn.active { opacity: 1; }
.action-btn.active:hover { background: rgba(217, 119, 6, 0.14); transform: scale(1.1); }

.status-group { display: flex; align-items: center; gap: 6px; justify-content: center; flex-wrap: nowrap; }
.flag-tag {
  display: inline-block; padding: 1px 8px; border-radius: 8px;
  font-size: 11px; font-weight: 600; white-space: nowrap;
}
.flag-tag.top { background: rgba(217, 119, 6, 0.14); color: var(--warning-500); }
.flag-tag.featured { background: rgba(37, 99, 235, 0.12); color: var(--brand-600); }

/* ===== 详情弹窗 ===== */
:deep(.el-dialog__body) { padding: 0 24px 24px; max-height: 78vh; overflow-y: auto; }

.detail-body { min-height: 200px; }

.detail-header { margin-bottom: 16px; padding-top: 8px; }
.detail-title { font-size: 22px; font-weight: 800; color: var(--text-primary); margin: 0 0 12px; line-height: 1.4; }
.detail-meta-row { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; }
.detail-author { display: flex; align-items: center; gap: 8px; font-size: 14px; color: var(--text-regular); font-weight: 600; }
.author-avatar {
  width: 32px; height: 32px; border-radius: 10px; display: flex; align-items: center; justify-content: center;
  color: white; font-weight: 700; font-size: 14px;
}
.detail-time { font-size: 13px; color: var(--text-muted); }
.detail-tags { display: flex; gap: 6px; margin-top: 10px; flex-wrap: wrap; }
.tag-item {
  padding: 2px 10px; background: rgba(37, 99, 235, 0.1); color: var(--brand-600); border-radius: 8px;
  font-size: 12px; font-weight: 600;
}

/* 统计 */
.detail-stats {
  display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap;
  padding: 14px 16px; background: var(--surface-2); border-radius: 14px;
}
.stat-chip { font-size: 13px; color: var(--text-muted); font-weight: 600; }

/* 摘要 */
.detail-summary {
  margin-bottom: 20px; padding: 14px 16px; background: rgba(217, 119, 6, 0.08); border-radius: 14px;
  border-left: 4px solid var(--warning-500);
}
.summary-label { font-size: 13px; font-weight: 700; color: var(--warning-500); }
.detail-summary p { margin: 6px 0 0; font-size: 14px; color: var(--text-regular); line-height: 1.6; }

/* 正文 */
.detail-content { margin-bottom: 24px; }
.content-label { font-size: 14px; font-weight: 700; color: var(--text-primary); margin-bottom: 10px; }
.content-html {
  font-size: 15px; line-height: 1.8; color: var(--text-regular);
  padding: 16px; background: var(--surface-2); border-radius: 14px; border: 1px solid var(--border-color);
  overflow-x: auto; word-break: break-word;
}
.content-html :deep(img) { max-width: 100%; border-radius: 8px; margin: 8px 0; }
.content-html :deep(pre) { background: #0f172a; color: #e2e8f0; padding: 14px; border-radius: 10px; overflow-x: auto; }
.content-html :deep(code) { font-family: 'SF Mono', 'Cascadia Code', monospace; font-size: 13px; }
.content-html :deep(blockquote) { border-left: 3px solid var(--border-color); padding-left: 14px; color: var(--text-muted); margin: 12px 0; }
.content-html :deep(h1), .content-html :deep(h2), .content-html :deep(h3) { margin-top: 20px; margin-bottom: 8px; }
.content-html :deep(p) { margin: 8px 0; }
.content-html :deep(ul), .content-html :deep(ol) { padding-left: 20px; }

/* 评论区 */
.detail-comments { border-top: 1px solid var(--border-color); padding-top: 20px; }
.comments-header {
  display: flex; align-items: center; justify-content: space-between;
  font-size: 15px; font-weight: 700; color: var(--text-primary); margin-bottom: 16px;
}
.comments-count { font-size: 12px; font-weight: 500; color: var(--text-muted); }
.comments-empty {
  text-align: center; padding: 32px 0; color: var(--text-muted); opacity: 0.72; font-size: 14px;
}
.comments-list { display: flex; flex-direction: column; gap: 4px; }

.comment-item { padding: 12px 0; }
.comment-item + .comment-item { border-top: 1px solid var(--border-color); }
.comment-main { display: flex; gap: 10px; }
.comment-avatar {
  width: 36px; height: 36px; border-radius: 12px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  color: white; font-weight: 700; font-size: 14px;
}
.comment-avatar.small { width: 28px; height: 28px; border-radius: 8px; font-size: 12px; }
.comment-body { flex: 1; min-width: 0; }
.comment-top { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.comment-author { font-size: 13px; font-weight: 700; color: var(--text-primary); }
.comment-time { font-size: 11px; color: var(--text-muted); }
.comment-text { font-size: 14px; color: var(--text-regular); line-height: 1.6; word-break: break-word; }
.comment-text.deleted { color: var(--text-muted); font-style: italic; }
.comment-actions { margin-top: 4px; font-size: 12px; color: var(--text-muted); display: flex; align-items: center; gap: 12px; }
.comment-del-btn {
  border: none; background: none; color: var(--danger-500); font-size: 12px; cursor: pointer;
  padding: 2px 6px; border-radius: 6px; transition: all 0.2s; opacity: 0.72;
}
.comment-del-btn:hover { opacity: 1; background: rgba(220, 38, 38, 0.08); }

.comment-replies {
  margin-left: 46px; padding-left: 14px; border-left: 2px solid var(--border-color);
}
.comment-item.reply { padding: 8px 0; }
</style>


