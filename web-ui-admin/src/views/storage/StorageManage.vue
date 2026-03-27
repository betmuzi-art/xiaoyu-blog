<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import {
  getStorageConfigs,
  saveStorageConfig,
  activateStorageConfig,
  deleteStorageConfig,
  testStorageConnection,
} from '@/api/storage'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { StorageConfigVO } from '@/types'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()

const loading = ref(false)
const configList = ref<StorageConfigVO[]>([])
const dialogVisible = ref(false)
const isEdit = ref(false)
const formLoading = ref(false)
const testLoading = ref(false)

const emptyForm = (): Partial<StorageConfigVO> => ({
  storageType: 'local',
  isActive: false,
  endpoint: '',
  accessKey: '',
  secretKey: '',
  bucketName: '',
  customDomain: '',
  region: '',
  pathPrefix: '',
  localPath: 'uploads',
  localUrlPrefix: '/uploads',
  remark: '',
})

const form = ref<Partial<StorageConfigVO>>(emptyForm())
const dialogTitle = computed(() => (isEdit.value ? '编辑存储配置' : '新增存储配置'))
const isCloudStorage = computed(() => form.value.storageType !== 'local')
const sortedConfigs = computed(() =>
  [...configList.value].sort((a, b) => Number(Boolean(b.isActive)) - Number(Boolean(a.isActive))),
)

function getTypeLabel(type: string) {
  return dictStore.storageTypeOptions.find((o) => o.value === type)?.label || type
}

function getTypeDescription(type: string) {
  return dictStore.storageTypeOptions.find((o) => o.value === type)?.description || ''
}

async function loadConfigs() {
  loading.value = true
  try {
    const res = await getStorageConfigs()
    configList.value = res.data || []
  } catch {
    // 由请求拦截器统一提示
  } finally {
    loading.value = false
  }
}

function handleAdd() {
  isEdit.value = false
  form.value = emptyForm()
  dialogVisible.value = true
}

function handleEdit(config: StorageConfigVO) {
  isEdit.value = true
  form.value = { ...config }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!form.value.storageType) {
    ElMessage.warning('请选择存储类型')
    return
  }

  if (isCloudStorage.value) {
    if (!form.value.endpoint?.trim()) return ElMessage.warning('请输入 Endpoint')
    if (!form.value.accessKey?.trim()) return ElMessage.warning('请输入 Access Key')
    if (!form.value.secretKey?.trim()) return ElMessage.warning('请输入 Secret Key')
    if (!form.value.bucketName?.trim()) return ElMessage.warning('请输入 Bucket 名称')
  }

  formLoading.value = true
  try {
    await saveStorageConfig(form.value)
    ElMessage.success(isEdit.value ? '更新成功' : '添加成功')
    dialogVisible.value = false
    await loadConfigs()
  } catch {
    // 由请求拦截器统一提示
  } finally {
    formLoading.value = false
  }
}

async function handleActivate(config: StorageConfigVO) {
  try {
    await ElMessageBox.confirm(
      `确定切换到「${getTypeLabel(config.storageType)}」吗？切换后新上传文件将使用该存储方式。`,
      '切换存储方式',
      { confirmButtonText: '确定切换', cancelButtonText: '取消', type: 'warning' },
    )
    await activateStorageConfig(config.id)
    ElMessage.success('切换成功')
    await loadConfigs()
  } catch {
    // 用户取消
  }
}

async function handleDelete(config: StorageConfigVO) {
  if (config.isActive) {
    ElMessage.warning('不能删除当前启用的配置')
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除这条「${getTypeLabel(config.storageType)}」配置吗？`, '删除确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteStorageConfig(config.id)
    ElMessage.success('删除成功')
    await loadConfigs()
  } catch {
    // 用户取消
  }
}

async function handleTest() {
  testLoading.value = true
  try {
    const res = await testStorageConnection(form.value)
    if (res.data?.success) {
      ElMessage.success('连接测试成功')
    } else {
      ElMessage.error(res.data?.message || '连接测试失败')
    }
  } catch {
    ElMessage.error('连接测试失败')
  } finally {
    testLoading.value = false
  }
}

onMounted(async () => {
  // 先加载字典，确保类型标签和描述可用
  await dictStore.load()
  await loadConfigs()
})
</script>

<template>
  <div class="storage-manage">
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">🗄️</span>
        <div>
          <h3>存储配置</h3>
          <p class="page-desc">管理文件存储方式，支持本地存储和对象存储。</p>
        </div>
      </div>
      <button class="add-btn" @click="handleAdd">＋ 新增配置</button>
    </div>

    <div class="page-body">
      <div v-loading="loading" class="config-grid">
        <div
          v-for="config in sortedConfigs"
          :key="config.id"
          class="config-card"
          :class="{ active: config.isActive }"
        >
          <div v-if="config.isActive" class="active-badge">✓ 当前启用</div>
          <div class="config-card-header">
            <div class="type-icon">
              {{ config.storageType === 'local' ? '📦' : '☁️' }}
            </div>
            <div class="type-info">
              <div class="type-name">{{ getTypeLabel(config.storageType) }}</div>
              <div class="type-desc">{{ getTypeDescription(config.storageType) }}</div>
            </div>
          </div>

          <div class="config-card-body">
            <template v-if="config.storageType === 'local'">
              <div class="config-item">
                <span class="label">存储路径</span>
                <span class="value">{{ config.localPath || 'uploads' }}</span>
              </div>
              <div class="config-item">
                <span class="label">URL 前缀</span>
                <span class="value">{{ config.localUrlPrefix || '/uploads' }}</span>
              </div>
            </template>
            <template v-else>
              <div class="config-item">
                <span class="label">Endpoint</span>
                <span class="value">{{ config.endpoint || '-' }}</span>
              </div>
              <div class="config-item">
                <span class="label">Bucket</span>
                <span class="value">{{ config.bucketName || '-' }}</span>
              </div>
              <div v-if="config.region" class="config-item">
                <span class="label">区域</span>
                <span class="value">{{ config.region }}</span>
              </div>
              <div v-if="config.customDomain" class="config-item">
                <span class="label">自定义域名</span>
                <span class="value">{{ config.customDomain }}</span>
              </div>
            </template>
            <div v-if="config.remark" class="config-item">
              <span class="label">备注</span>
              <span class="value">{{ config.remark }}</span>
            </div>
          </div>

          <div class="config-card-actions">
            <button
              v-if="!config.isActive"
              class="card-action-btn activate"
              @click="handleActivate(config)"
            >
              🔁 启用
            </button>
            <button class="card-action-btn edit" @click="handleEdit(config)">✏️ 编辑</button>
            <button
              v-if="!config.isActive"
              class="card-action-btn delete"
              @click="handleDelete(config)"
            >
              🗑️ 删除
            </button>
          </div>
        </div>

        <div v-if="!loading && configList.length === 0" class="empty-state">
          <div class="empty-icon">🗄️</div>
          <p>还没有存储配置，点击上方按钮新增一条配置。</p>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px" destroy-on-close class="storage-dialog">
      <div class="form-wrapper">
        <div class="form-group">
          <label>存储类型</label>
          <el-select v-model="form.storageType" placeholder="请选择存储类型" style="width: 100%">
            <el-option
              v-for="opt in dictStore.storageTypeOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            >
              <span>{{ opt.label }}</span>
              <span style="color: var(--text-muted); font-size: 12px; margin-left: 8px;">{{ opt.description }}</span>
            </el-option>
          </el-select>
        </div>

        <template v-if="!isCloudStorage">
          <div class="form-group">
            <label>存储路径</label>
            <el-input v-model="form.localPath" placeholder="如 uploads" />
          </div>
          <div class="form-group">
            <label>URL 前缀</label>
            <el-input v-model="form.localUrlPrefix" placeholder="如 /uploads" />
          </div>
        </template>

        <template v-if="isCloudStorage">
          <div class="form-group">
            <label>Endpoint <span class="required">*</span></label>
            <el-input v-model="form.endpoint" placeholder="如 oss-cn-hangzhou.aliyuncs.com" />
          </div>
          <div class="form-group">
            <label>Access Key <span class="required">*</span></label>
            <el-input v-model="form.accessKey" placeholder="访问密钥 ID" />
          </div>
          <div class="form-group">
            <label>Secret Key <span class="required">*</span></label>
            <el-input v-model="form.secretKey" placeholder="访问密钥" type="password" show-password />
          </div>
          <div class="form-group">
            <label>Bucket 名称 <span class="required">*</span></label>
            <el-input v-model="form.bucketName" placeholder="存储桶名称" />
          </div>
          <div class="form-group">
            <label>区域</label>
            <el-input v-model="form.region" placeholder="如 oss-cn-hangzhou（可选）" />
          </div>
          <div class="form-group">
            <label>自定义域名</label>
            <el-input v-model="form.customDomain" placeholder="如 https://cdn.example.com（可选）" />
          </div>
          <div class="form-group">
            <label>路径前缀</label>
            <el-input v-model="form.pathPrefix" placeholder="如 uploads/（可选）" />
          </div>
        </template>

        <div class="form-group">
          <label>备注</label>
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="配置说明（可选）" />
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <button v-if="isCloudStorage" class="test-btn" :disabled="testLoading" @click="handleTest">
            {{ testLoading ? '测试中...' : '🔍 测试连接' }}
          </button>
          <button class="dialog-btn cancel" @click="dialogVisible = false">取消</button>
          <button class="dialog-btn confirm" :disabled="formLoading" @click="handleSubmit">
            {{ formLoading ? '提交中...' : (isEdit ? '保存修改' : '确认添加') }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.storage-manage {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  padding-bottom: 20px;
}

.page-body {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding-bottom: 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.header-icon {
  width: 48px;
  height: 48px;
  border-radius: 16px;
  background: var(--brand-50);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  box-shadow: var(--shadow-soft);
}

.page-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin-top: 2px;
  font-size: 13px;
  color: var(--text-muted);
}

.add-btn {
  padding: 10px 24px;
  border: 1px solid transparent;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s, filter 0.2s;
  white-space: nowrap;
  box-shadow: var(--shadow-soft);
}

.add-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-soft);
  filter: brightness(1.03);
}

.config-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}

.config-card {
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 24px;
  padding: 24px;
  position: relative;
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s, background-color 0.2s;
}

.config-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-soft);
}

.config-card.active {
  border-color: var(--success-500);
  background: linear-gradient(135deg, rgba(15, 118, 110, 0.08), var(--surface-1));
}

.active-badge {
  position: absolute;
  top: 12px;
  right: 16px;
  padding: 4px 12px;
  border-radius: 20px;
  background: rgba(15, 118, 110, 0.12);
  color: var(--success-500);
  font-size: 12px;
  font-weight: 700;
}

.config-card-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 18px;
}

.type-icon {
  width: 48px;
  height: 48px;
  border-radius: 16px;
  background: var(--surface-2);
  font-size: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.type-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.type-desc {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-muted);
}

.config-card-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 18px;
}

.config-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.config-item .label {
  min-width: 76px;
  flex-shrink: 0;
  color: var(--text-muted);
}

.config-item .value {
  color: var(--text-regular);
  word-break: break-all;
}

.config-card-actions {
  display: flex;
  gap: 8px;
  border-top: 1px solid var(--border-color);
  padding-top: 14px;
}

.card-action-btn {
  padding: 6px 14px;
  border: 1px solid var(--border-color);
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.card-action-btn.activate {
  background: rgba(37, 99, 235, 0.1);
  color: var(--brand-600);
  border-color: rgba(37, 99, 235, 0.18);
}

.card-action-btn.activate:hover {
  background: var(--hover-bg);
}

.card-action-btn.edit {
  background: var(--surface-2);
  color: var(--text-regular);
}

.card-action-btn.edit:hover {
  background: var(--surface-3);
}

.card-action-btn.delete {
  background: rgba(220, 38, 38, 0.08);
  color: var(--danger-500);
  border-color: rgba(220, 38, 38, 0.18);
}

.card-action-btn.delete:hover {
  background: rgba(220, 38, 38, 0.12);
}

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px 20px;
  color: var(--text-muted);
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.form-wrapper {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-group label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-regular);
}

.required {
  color: var(--danger-500);
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.test-btn {
  margin-right: auto;
  padding: 10px 20px;
  border: 1px solid var(--brand-200);
  border-radius: 14px;
  background: rgba(37, 99, 235, 0.08);
  color: var(--brand-600);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.test-btn:hover {
  background: var(--hover-bg);
}

.test-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.dialog-btn {
  padding: 10px 28px;
  border: none;
  border-radius: 14px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.dialog-btn.cancel {
  background: var(--surface-2);
  color: var(--text-muted);
}

.dialog-btn.cancel:hover {
  background: var(--surface-3);
}

.dialog-btn.confirm {
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: #fff;
}

.dialog-btn.confirm:hover {
  filter: brightness(1.03);
}

.dialog-btn.confirm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

:deep(.el-dialog) {
  border-radius: 20px !important;
}

:deep(.el-dialog__header) {
  padding: 20px 24px 0;
}

:deep(.el-dialog__title) {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

:deep(.el-dialog__body) {
  padding: 16px 24px;
}

:deep(.el-dialog__footer) {
  padding: 0 24px 20px;
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .add-btn {
    width: 100%;
  }

  .config-grid {
    grid-template-columns: 1fr;
  }
}
</style>


