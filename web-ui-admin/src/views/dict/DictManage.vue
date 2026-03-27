<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import {
  getDictTypes,
  getDictItems,
  addDict,
  updateDict,
  deleteDict,
  type SysDictVO,
} from '@/api/dict'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { FormInstance, FormRules } from 'element-plus'

// 字典类型（左侧）
const typeLoading = ref(false)
const typeList = ref<SysDictVO[]>([])
const activeType = ref<SysDictVO | null>(null)

async function loadTypes() {
  typeLoading.value = true
  try {
    const res = await getDictTypes()
    typeList.value = Array.isArray(res.data) ? res.data : []
    if (typeList.value.length > 0 && !activeType.value) {
      activeType.value = typeList.value[0] ?? null
    }
  } catch {
    // 由请求拦截器统一提示
  } finally {
    typeLoading.value = false
  }
}

// 字典数据（右侧）
const dataLoading = ref(false)
const dataList = ref<SysDictVO[]>([])

async function loadData() {
  if (!activeType.value) {
    dataList.value = []
    return
  }

  dataLoading.value = true
  try {
    const res = await getDictItems(activeType.value.id)
    dataList.value = Array.isArray(res.data) ? res.data : []
  } catch {
    // 由请求拦截器统一提示
  } finally {
    dataLoading.value = false
  }
}

watch(activeType, () => loadData())

function selectType(t: SysDictVO) {
  activeType.value = t
}

// 新增/编辑弹窗
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formRef = ref<FormInstance>()
const isEdit = ref(false)
const editingType = ref(false) // true=编辑类型，false=编辑数据

const form = reactive({
  id: 0,
  parentId: 0,
  dictCode: '',
  dictLabel: '',
  dictValue: '',
  cssClass: '',
  sortOrder: 0,
  status: 1,
  remark: '',
})

const rules: FormRules = {
  dictCode: [{ required: true, message: '请输入编码', trigger: 'blur' }],
  dictLabel: [{ required: true, message: '请输入名称', trigger: 'blur' }],
}

function resetForm() {
  Object.assign(form, {
    id: 0,
    parentId: 0,
    dictCode: '',
    dictLabel: '',
    dictValue: '',
    cssClass: '',
    sortOrder: 0,
    status: 1,
    remark: '',
  })
}

function openAddType() {
  resetForm()
  editingType.value = true
  isEdit.value = false
  dialogTitle.value = '新增字典类型'
  form.parentId = 0
  dialogVisible.value = true
}

function openEditType(t: SysDictVO) {
  resetForm()
  editingType.value = true
  isEdit.value = true
  dialogTitle.value = '编辑字典类型'
  Object.assign(form, {
    id: t.id,
    parentId: 0,
    dictCode: t.dictCode,
    dictLabel: t.dictLabel,
    dictValue: t.dictValue || '',
    cssClass: t.cssClass || '',
    sortOrder: t.sortOrder || 0,
    status: t.status,
    remark: t.remark || '',
  })
  dialogVisible.value = true
}

async function handleDeleteType(t: SysDictVO) {
  try {
    await ElMessageBox.confirm(
      `删除「${t.dictLabel}」会同时删除其下所有字典数据，确认继续吗？`,
      '确认删除',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' },
    )
    await deleteDict(t.id)
    ElMessage.success('删除成功')
    if (activeType.value?.id === t.id) activeType.value = null
    await loadTypes()
    if (typeList.value.length > 0 && !activeType.value) {
      activeType.value = typeList.value[0] ?? null
    }
  } catch {
    // 用户取消
  }
}

function openAddData() {
  if (!activeType.value) {
    ElMessage.warning('请先选择字典类型')
    return
  }
  resetForm()
  editingType.value = false
  isEdit.value = false
  dialogTitle.value = '新增字典数据'
  form.parentId = activeType.value.id
  dialogVisible.value = true
}

function openEditData(row: SysDictVO) {
  resetForm()
  editingType.value = false
  isEdit.value = true
  dialogTitle.value = '编辑字典数据'
  Object.assign(form, {
    id: row.id,
    parentId: row.parentId,
    dictCode: row.dictCode,
    dictLabel: row.dictLabel,
    dictValue: row.dictValue || '',
    cssClass: row.cssClass || '',
    sortOrder: row.sortOrder || 0,
    status: row.status,
    remark: row.remark || '',
  })
  dialogVisible.value = true
}

async function handleDeleteData(row: SysDictVO) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.dictLabel}」吗？`, '确认删除', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteDict(row.id)
    ElMessage.success('删除成功')
    await loadData()
  } catch {
    // 用户取消
  }
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  const data: Partial<SysDictVO> = {
    parentId: form.parentId,
    dictCode: form.dictCode,
    dictLabel: form.dictLabel,
    dictValue: form.dictValue || undefined,
    cssClass: form.cssClass || undefined,
    sortOrder: form.sortOrder,
    status: form.status,
    remark: form.remark || undefined,
  }

  try {
    if (isEdit.value) {
      await updateDict(form.id, data)
      ElMessage.success('更新成功')
    } else {
      await addDict(data)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    if (editingType.value) {
      await loadTypes()
    }
    await loadData()
  } catch {
    // 由请求拦截器统一提示
  }
}

onMounted(loadTypes)
</script>

<template>
  <div class="dict-manage">
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">📘</span>
        <div>
          <h3 class="page-title">字典管理</h3>
          <p class="page-desc">管理系统字典类型和字典数据。</p>
        </div>
      </div>
    </div>

    <div class="dict-body">
      <div class="type-panel">
        <div class="panel-header">
          <span class="panel-title">🧩 字典类型</span>
          <button class="mini-add-btn" @click="openAddType" title="新增类型">＋</button>
        </div>
        <div class="type-list" v-loading="typeLoading">
          <div
            v-for="t in typeList"
            :key="t.id"
            class="type-item"
            :class="{ active: activeType?.id === t.id }"
            @click="selectType(t)"
          >
            <div class="type-info">
              <span class="type-label">{{ t.dictLabel }}</span>
              <span class="type-code">{{ t.dictCode }}</span>
            </div>
            <div class="type-actions">
              <span
                class="status-dot"
                :class="t.status === 1 ? 'enabled' : 'disabled'"
                :title="t.status === 1 ? '启用' : '停用'"
              ></span>
              <button class="icon-btn" @click.stop="openEditType(t)" title="编辑">✏️</button>
              <button class="icon-btn" @click.stop="handleDeleteType(t)" title="删除">🗑️</button>
            </div>
          </div>
          <div v-if="!typeLoading && typeList.length === 0" class="empty-tip">
            暂无字典类型
          </div>
        </div>
      </div>

      <div class="data-panel">
        <div class="panel-header">
          <span class="panel-title">
            📄 {{ activeType ? `${activeType.dictLabel} 的数据` : '请选择字典类型' }}
          </span>
          <button v-if="activeType" class="add-btn" @click="openAddData">
            ＋ 新增数据
          </button>
        </div>
        <div class="data-table-wrap" v-loading="dataLoading">
          <el-table v-if="activeType" :data="dataList" stripe style="width: 100%">
            <el-table-column prop="dictCode" label="编码" min-width="140" />
            <el-table-column prop="dictLabel" label="名称" min-width="160" />
            <el-table-column prop="dictValue" label="扩展值" min-width="160" show-overflow-tooltip />
            <el-table-column prop="cssClass" label="样式类" min-width="100" show-overflow-tooltip />
            <el-table-column prop="sortOrder" label="排序" width="70" align="center" />
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <span :class="['status-tag', row.status === 1 ? 'on' : 'off']">
                  {{ row.status === 1 ? '启用' : '停用' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <button class="icon-btn" @click="openEditData(row)" title="编辑">✏️</button>
                <button class="icon-btn" @click="handleDeleteData(row)" title="删除">🗑️</button>
              </template>
            </el-table-column>
          </el-table>
          <div v-if="activeType && !dataLoading && dataList.length === 0" class="empty-tip">
            该类型下暂无字典数据
          </div>
          <div v-if="!activeType" class="empty-tip empty-tip-large">
            👈 请先在左侧选择一个字典类型
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="编码" prop="dictCode">
          <el-input v-model="form.dictCode" placeholder="如 error_code 或 SYS_001" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="名称" prop="dictLabel">
          <el-input v-model="form.dictLabel" placeholder="显示名称" />
        </el-form-item>
        <el-form-item label="扩展值">
          <el-input v-model="form.dictValue" placeholder="可选，JSON 或字符串" />
        </el-form-item>
        <el-form-item label="样式类">
          <el-input v-model="form.cssClass" placeholder="可选，前端样式类名" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch
            v-model="form.status"
            :active-value="1"
            :inactive-value="0"
            active-text="启用"
            inactive-text="停用"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '确认新增' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.dict-manage {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.header-icon {
  font-size: 32px;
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

.dict-body {
  display: flex;
  gap: 20px;
  flex: 1;
  min-height: 0;
}

.type-panel {
  width: 300px;
  flex-shrink: 0;
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 20px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.panel-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.mini-add-btn {
  width: 32px;
  height: 32px;
  border: 1px dashed var(--border-color);
  border-radius: 10px;
  background: var(--surface-1);
  font-size: 18px;
  color: var(--text-muted);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.mini-add-btn:hover {
  border-color: var(--brand-200);
  color: var(--brand-600);
  background: var(--hover-bg);
}

.type-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.type-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 14px;
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 4px;
}

.type-item:hover {
  background: var(--surface-2);
}

.type-item.active {
  background: var(--hover-bg);
  box-shadow: inset 0 0 0 1px var(--brand-200);
}

.type-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  flex: 1;
}

.type-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.type-code {
  font-size: 12px;
  color: var(--text-muted);
  font-family: monospace;
}

.type-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.2s;
  flex-shrink: 0;
}

.type-item:hover .type-actions,
.type-item.active .type-actions {
  opacity: 1;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

.status-dot.enabled {
  background: var(--success-500);
}

.status-dot.disabled {
  background: var(--border-color);
}

.icon-btn {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.2s;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.icon-btn:hover {
  background: var(--hover-bg);
  transform: scale(1.1);
}

.data-panel {
  flex: 1;
  background: var(--surface-1);
  border-radius: 20px;
  border: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.data-table-wrap {
  flex: 1;
  overflow: auto;
  padding: 16px 20px;
}

.add-btn {
  padding: 6px 16px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  border: 1px solid transparent;
  border-radius: 12px;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: var(--shadow-soft);
}

.add-btn:hover {
  transform: translateY(-1px);
  filter: brightness(1.03);
}

.status-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
}

.status-tag.on {
  background: rgba(15, 118, 110, 0.12);
  color: var(--success-500);
}

.status-tag.off {
  background: var(--surface-2);
  color: var(--text-muted);
}

.empty-tip {
  text-align: center;
  padding: 40px 0;
  color: var(--text-muted);
  font-size: 14px;
}

.empty-tip-large {
  padding: 60px 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 992px) {
  .dict-body {
    flex-direction: column;
  }

  .type-panel {
    width: 100%;
    max-height: 280px;
  }
}
</style>

