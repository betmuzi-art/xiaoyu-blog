<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { getCategoryList, createCategory, updateCategory, deleteCategory } from '@/api/category'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { CategoryVO } from '@/types'

const loading = ref(false)
const categoryList = ref<CategoryVO[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('新建分类')
const formRef = ref<FormInstance>()
const isEdit = ref(false)

const form = reactive({
  id: 0,
  name: '',
  slug: '',
  icon: '',
  color: '',
  description: '',
  sortOrder: 0,
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
}

const presetColors = [
  { bg: '#fce7f3', text: '#ec4899' },
  { bg: '#dbeafe', text: '#3b82f6' },
  { bg: '#dcfce7', text: '#22c55e' },
  { bg: '#fef3c7', text: '#d97706' },
  { bg: '#f3e8ff', text: '#9333ea' },
  { bg: '#e0f2fe', text: '#0284c7' },
  { bg: '#fce4ec', text: '#e91e63' },
  { bg: '#e8f5e9', text: '#4caf50' },
]

const fallbackColor = { bg: 'var(--surface-2)', text: 'var(--text-muted)' }

function getColorPair(index: number) {
  return presetColors[index % presetColors.length] ?? fallbackColor
}

async function loadCategories() {
  loading.value = true
  try {
    const res = await getCategoryList()
    categoryList.value = Array.isArray(res.data) ? res.data : []
  } catch {
    // 由请求拦截器统一提示
  } finally {
    loading.value = false
  }
}

function openCreate() {
  isEdit.value = false
  dialogTitle.value = '新建分类'
  Object.assign(form, { id: 0, name: '', slug: '', icon: '', color: '', description: '', sortOrder: 0 })
  dialogVisible.value = true
}

function openEdit(row: CategoryVO) {
  isEdit.value = true
  dialogTitle.value = '编辑分类'
  Object.assign(form, {
    id: row.id,
    name: row.name,
    slug: row.slug || '',
    icon: row.icon || '',
    color: row.color || '',
    description: row.description || '',
    sortOrder: row.sortOrder || 0,
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  const data = {
    name: form.name,
    slug: form.slug,
    icon: form.icon,
    color: form.color,
    description: form.description,
    sortOrder: form.sortOrder,
  }

  try {
    if (isEdit.value) {
      await updateCategory(form.id, data)
      ElMessage.success('分类已更新')
    } else {
      await createCategory(data)
      ElMessage.success('分类创建成功')
    }
    dialogVisible.value = false
    await loadCategories()
  } catch {
    // 由请求拦截器统一提示
  }
}

async function handleDelete(row: CategoryVO) {
  try {
    await ElMessageBox.confirm(`确定要删除分类「${row.name}」吗？`, '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteCategory(row.id)
    ElMessage.success('分类已删除')
    await loadCategories()
  } catch {
    // 用户取消
  }
}

onMounted(loadCategories)
</script>

<template>
  <div class="category-manage">
    <div class="page-header">
      <div class="header-left">
        <div>
          <h3 class="page-title">分类管理</h3>
          <p class="page-desc">管理文章分类，保持内容结构清晰。</p>
        </div>
      </div>
      <button class="add-btn" @click="openCreate">
        <span>+</span> 新建分类
      </button>
    </div>

    <div class="category-grid" v-loading="loading">
      <div
        v-for="(cat, index) in categoryList"
        :key="cat.id"
        class="category-card"
        :style="{ borderColor: getColorPair(index).bg }"
      >
        <div class="card-top">
          <div class="card-icon" :style="{ background: getColorPair(index).bg, color: getColorPair(index).text }">
            {{ cat.icon || '#' }}
          </div>
          <div class="card-actions">
            <button class="mini-btn" @click="openEdit(cat)" title="编辑">编辑</button>
            <button class="mini-btn" @click="handleDelete(cat)" title="删除">删除</button>
          </div>
        </div>
        <div class="card-name">{{ cat.name }}</div>
        <div class="card-desc">{{ cat.description || '暂无描述' }}</div>
        <div class="card-footer">
          <span class="article-count" :style="{ background: getColorPair(index).bg, color: getColorPair(index).text }">
            {{ cat.articleCount || 0 }} 篇文章
          </span>
          <span v-if="cat.slug" class="slug-text">/{{ cat.slug }}</span>
        </div>
      </div>

      <div v-if="!loading && categoryList.length === 0" class="empty-state">
        <p>还没有任何分类</p>
        <p class="empty-hint">点击“新建分类”开始添加</p>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="480px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="70px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="别名" prop="slug">
          <el-input v-model="form.slug" placeholder="URL 别名，如 tech" />
        </el-form-item>
        <el-form-item label="图标" prop="icon">
          <el-input v-model="form.icon" placeholder="可填写 emoji 或图标名称" />
        </el-form-item>
        <el-form-item label="颜色" prop="color">
          <el-input v-model="form.color" placeholder="颜色值，如 #ec4899" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="分类描述" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '确认创建' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin-top: 2px;
  font-size: 13px;
  color: var(--text-muted);
}

.add-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 24px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  border: 1px solid transparent;
  border-radius: 16px;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s, filter 0.2s;
  box-shadow: var(--shadow-soft);
}

.add-btn:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-soft);
  filter: brightness(1.03);
}

.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
  min-height: 200px;
}

.category-card {
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 20px;
  padding: 24px;
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s, background-color 0.2s;
  cursor: default;
}

.category-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-soft);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 14px;
}

.card-icon {
  width: 48px;
  height: 48px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
}

.card-actions {
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.3s;
}

.category-card:hover .card-actions {
  opacity: 1;
}

.mini-btn {
  min-width: 48px;
  height: 32px;
  border: 1px solid var(--border-color);
  border-radius: 10px;
  background: var(--surface-2);
  color: var(--text-muted);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.mini-btn:hover {
  background: var(--hover-bg);
  color: var(--brand-600);
  border-color: var(--brand-200);
  transform: scale(1.05);
}

.card-name {
  margin-bottom: 6px;
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

.card-desc {
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--text-muted);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.article-count {
  padding: 4px 12px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 600;
}

.slug-text {
  font-size: 12px;
  color: var(--text-muted);
  opacity: 0.72;
  font-family: monospace;
}

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px 20px;
  color: var(--text-muted);
}

.empty-state p {
  margin: 4px 0;
  font-size: 15px;
}

.empty-hint {
  font-size: 13px;
  color: var(--text-muted);
  opacity: 0.72;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .add-btn {
    width: 100%;
    justify-content: center;
  }
}
</style>


