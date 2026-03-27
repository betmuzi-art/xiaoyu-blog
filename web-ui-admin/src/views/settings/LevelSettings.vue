<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import {
  createUserLevel,
  deleteUserLevel,
  getUserLevels,
  initDefaultUserLevels,
  updateUserLevel,
  updateUserLevelStatus,
  type UserLevelPayload,
  type UserLevelVO,
} from '@/api/user-level'

interface LevelFormModel {
  level: number
  name: string
  icon: string
  color: string
  minPoints: number
  minCheckInDays: number
  minArticles: number
  minComments: number
  privileges: string
  rewards: string
  description: string
  sortOrder: number
  isActive: boolean
}

interface PrivilegeVisualModel {
  dailyPostLimit: number | null
  dailyCommentLimit: number | null
  canUploadImage: boolean
  canPinArticle: boolean
  canCreateColumn: boolean
  canRecommend: boolean
}

interface RewardVisualModel {
  points: number | null
  badge: string
  title: string
}

const loading = ref(false)
const saving = ref(false)
const initLoading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref<number | null>(null)
const levels = ref<UserLevelVO[]>([])
const formRef = ref<FormInstance>()

const levelForm = reactive<LevelFormModel>(createDefaultForm())
const privilegeForm = reactive<PrivilegeVisualModel>({
  dailyPostLimit: null,
  dailyCommentLimit: null,
  canUploadImage: false,
  canPinArticle: false,
  canCreateColumn: false,
  canRecommend: false,
})
const rewardForm = reactive<RewardVisualModel>({
  points: null,
  badge: '',
  title: '',
})
const privilegeExtra = ref<Record<string, unknown>>({})
const rewardExtra = ref<Record<string, unknown>>({})
const advancedJsonVisible = ref(false)

const stats = computed(() => {
  const total = levels.value.length
  const active = levels.value.filter((item) => item.isActive).length
  const inactive = total - active
  const maxLevel = total ? Math.max(...levels.value.map((item) => item.level)) : 0

  return { total, active, inactive, maxLevel }
})

const validateJsonText = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  if (!value || !value.trim()) {
    callback()
    return
  }

  try {
    JSON.parse(value)
    callback()
  } catch {
    callback(new Error('请输入合法 JSON'))
  }
}

const formRules: FormRules<LevelFormModel> = {
  level: [
    { required: true, message: '请输入等级值', trigger: 'blur' },
    { type: 'number', min: 1, message: '等级值必须大于等于 1', trigger: 'blur' },
  ],
  name: [
    { required: true, message: '请输入等级名称', trigger: 'blur' },
    { max: 50, message: '等级名称长度不能超过 50', trigger: 'blur' },
  ],
  minPoints: [{ type: 'number', min: 0, message: '不能小于 0', trigger: 'blur' }],
  minCheckInDays: [{ type: 'number', min: 0, message: '不能小于 0', trigger: 'blur' }],
  minArticles: [{ type: 'number', min: 0, message: '不能小于 0', trigger: 'blur' }],
  minComments: [{ type: 'number', min: 0, message: '不能小于 0', trigger: 'blur' }],
  sortOrder: [{ type: 'number', min: 0, message: '不能小于 0', trigger: 'blur' }],
  privileges: [{ validator: validateJsonText, trigger: 'blur' }],
  rewards: [{ validator: validateJsonText, trigger: 'blur' }],
}

function createDefaultForm(): LevelFormModel {
  return {
    level: 1,
    name: '',
    icon: '🏅',
    color: '#f59e0b',
    minPoints: 0,
    minCheckInDays: 0,
    minArticles: 0,
    minComments: 0,
    privileges: '',
    rewards: '',
    description: '',
    sortOrder: 0,
    isActive: true,
  }
}

function resetForm() {
  Object.assign(levelForm, createDefaultForm())
  formRef.value?.clearValidate()
  syncVisualFormFromJson()
}

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof Error && error.message) return error.message
  if (typeof error === 'string' && error.trim()) return error
  return fallback
}

function normalizeJsonText(text: string, fieldLabel: string): string | undefined {
  const trimmed = text.trim()
  if (!trimmed) return undefined
  try {
    // Store compact JSON to avoid backend formatting ambiguity.
    return JSON.stringify(JSON.parse(trimmed))
  } catch {
    throw new Error(`${fieldLabel}必须是合法 JSON`)
  }
}

function prettyJsonText(text?: string): string {
  if (!text || !text.trim()) return ''
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch {
    return text
  }
}

function parseJsonObject(text?: string): Record<string, unknown> {
  if (!text || !text.trim()) return {}
  try {
    const parsed = JSON.parse(text)
    if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
      return parsed as Record<string, unknown>
    }
  } catch {
    // Ignore parse errors here; validator and submit handler handle strict checks.
  }
  return {}
}

function toPositiveIntOrNull(value: unknown): number | null {
  if (value === null || value === undefined || value === '') return null
  const n = Number(value)
  if (!Number.isFinite(n) || n < 0) return null
  return Math.floor(n)
}

function syncVisualFormFromJson() {
  const privilegeRaw = parseJsonObject(levelForm.privileges)
  const rewardRaw = parseJsonObject(levelForm.rewards)

  privilegeExtra.value = Object.fromEntries(
    Object.entries(privilegeRaw).filter(([key]) => ![
      'dailyPostLimit',
      'dailyCommentLimit',
      'canUploadImage',
      'canPinArticle',
      'canCreateColumn',
      'canRecommend',
    ].includes(key)),
  )

  rewardExtra.value = Object.fromEntries(
    Object.entries(rewardRaw).filter(([key]) => !['points', 'badge', 'title'].includes(key)),
  )

  privilegeForm.dailyPostLimit = toPositiveIntOrNull(privilegeRaw.dailyPostLimit)
  privilegeForm.dailyCommentLimit = toPositiveIntOrNull(privilegeRaw.dailyCommentLimit)
  privilegeForm.canUploadImage = !!privilegeRaw.canUploadImage
  privilegeForm.canPinArticle = !!privilegeRaw.canPinArticle
  privilegeForm.canCreateColumn = !!privilegeRaw.canCreateColumn
  privilegeForm.canRecommend = !!privilegeRaw.canRecommend

  rewardForm.points = toPositiveIntOrNull(rewardRaw.points)
  rewardForm.badge = typeof rewardRaw.badge === 'string' ? rewardRaw.badge : ''
  rewardForm.title = typeof rewardRaw.title === 'string' ? rewardRaw.title : ''
}

function syncJsonFromVisualForm() {
  const privileges: Record<string, unknown> = { ...privilegeExtra.value }
  if (privilegeForm.dailyPostLimit !== null) {
    privileges.dailyPostLimit = privilegeForm.dailyPostLimit
  }
  if (privilegeForm.dailyCommentLimit !== null) {
    privileges.dailyCommentLimit = privilegeForm.dailyCommentLimit
  }
  if (privilegeForm.canUploadImage) {
    privileges.canUploadImage = true
  }
  if (privilegeForm.canPinArticle) {
    privileges.canPinArticle = true
  }
  if (privilegeForm.canCreateColumn) {
    privileges.canCreateColumn = true
  }
  if (privilegeForm.canRecommend) {
    privileges.canRecommend = true
  }
  levelForm.privileges = Object.keys(privileges).length ? JSON.stringify(privileges, null, 2) : ''

  const rewards: Record<string, unknown> = { ...rewardExtra.value }
  if (rewardForm.points !== null) {
    rewards.points = rewardForm.points
  }
  if (rewardForm.badge.trim()) {
    rewards.badge = rewardForm.badge.trim()
  }
  if (rewardForm.title.trim()) {
    rewards.title = rewardForm.title.trim()
  }
  levelForm.rewards = Object.keys(rewards).length ? JSON.stringify(rewards, null, 2) : ''
}

function applyJsonToVisualForm() {
  try {
    if (levelForm.privileges?.trim()) JSON.parse(levelForm.privileges)
    if (levelForm.rewards?.trim()) JSON.parse(levelForm.rewards)
  } catch {
    ElMessage.warning('JSON 格式不合法，请先修正后再应用')
    return
  }

  syncVisualFormFromJson()
  formRef.value?.clearValidate(['privileges', 'rewards'])
  ElMessage.success('已将 JSON 内容同步到可视化表单')
}

function buildPayload(): UserLevelPayload {
  return {
    level: Number(levelForm.level),
    name: levelForm.name.trim(),
    icon: levelForm.icon.trim() || undefined,
    color: levelForm.color.trim() || undefined,
    minPoints: Number(levelForm.minPoints) || 0,
    minCheckInDays: Number(levelForm.minCheckInDays) || 0,
    minArticles: Number(levelForm.minArticles) || 0,
    minComments: Number(levelForm.minComments) || 0,
    privileges: normalizeJsonText(levelForm.privileges, '特权配置'),
    rewards: normalizeJsonText(levelForm.rewards, '奖励配置'),
    description: levelForm.description.trim() || undefined,
    sortOrder: Number(levelForm.sortOrder) || 0,
    isActive: levelForm.isActive,
  }
}

function summarizeJsonText(value?: string): string {
  if (!value) return '-'

  try {
    const parsed = JSON.parse(value) as unknown
    if (Array.isArray(parsed)) {
      return `数组(${parsed.length})`
    }

    if (parsed && typeof parsed === 'object') {
      const entries = Object.entries(parsed as Record<string, unknown>)
      if (!entries.length) return '空对象'
      const preview = entries.slice(0, 2).map(([key, item]) => `${key}:${formatJsonValue(item)}`).join('，')
      return entries.length > 2 ? `${preview} ...` : preview
    }

    return String(parsed)
  } catch {
    return value.length > 36 ? `${value.slice(0, 36)}...` : value
  }
}

function formatJsonValue(value: unknown): string {
  if (typeof value === 'boolean') return value ? 'true' : 'false'
  if (value === null || value === undefined) return 'null'
  const text = String(value)
  return text.length > 8 ? `${text.slice(0, 8)}...` : text
}

async function loadLevels() {
  loading.value = true
  try {
    const res = await getUserLevels()
    levels.value = res.data || []
  } catch {
    // Interceptor shows the message.
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  isEdit.value = false
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row: UserLevelVO) {
  isEdit.value = true
  editingId.value = row.id

  Object.assign(levelForm, {
    level: row.level,
    name: row.name || '',
    icon: row.icon || '🏅',
    color: row.color || '#f59e0b',
    minPoints: row.minPoints ?? 0,
    minCheckInDays: row.minCheckInDays ?? 0,
    minArticles: row.minArticles ?? 0,
    minComments: row.minComments ?? 0,
    privileges: prettyJsonText(row.privileges),
    rewards: prettyJsonText(row.rewards),
    description: row.description || '',
    sortOrder: row.sortOrder ?? 0,
    isActive: !!row.isActive,
  })

  syncVisualFormFromJson()

  dialogVisible.value = true
}

function handleFormatJson(field: 'privileges' | 'rewards') {
  const value = levelForm[field]
  if (!value || !value.trim()) {
    return
  }

  try {
    levelForm[field] = JSON.stringify(JSON.parse(value), null, 2)
    syncVisualFormFromJson()
    ElMessage.success('JSON 已格式化')
  } catch {
    ElMessage.warning('JSON 格式不合法，无法格式化')
  }
}

async function handleSubmit() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch {
    return
  }

  let payload: UserLevelPayload
  try {
    payload = buildPayload()
  } catch (error: unknown) {
    ElMessage.warning(resolveErrorMessage(error, '提交数据校验失败'))
    return
  }

  saving.value = true
  try {
    if (isEdit.value && editingId.value !== null) {
      await updateUserLevel(editingId.value, payload)
      ElMessage.success('等级配置已更新')
    } else {
      await createUserLevel(payload)
      ElMessage.success('等级配置已创建')
    }

    dialogVisible.value = false
    await loadLevels()
  } catch {
    // Interceptor shows the message.
  } finally {
    saving.value = false
  }
}

async function handleInitDefaults() {
  try {
    await ElMessageBox.confirm(
      '将补齐默认等级体系（Lv1~Lv6）。已有同等级配置不会被覆盖，是否继续？',
      '初始化确认',
      {
        confirmButtonText: '开始补齐',
        cancelButtonText: '取消',
        type: 'info',
      }
    )
  } catch {
    return
  }

  initLoading.value = true
  try {
    const res = await initDefaultUserLevels()
    const inserted = res.data?.inserted ?? 0
    const skipped = res.data?.skipped ?? 0
    ElMessage.success(`初始化完成：新增 ${inserted} 项，跳过 ${skipped} 项`)
    await loadLevels()
  } catch {
    // Interceptor shows the message.
  } finally {
    initLoading.value = false
  }
}

async function handleDelete(row: UserLevelVO) {
  try {
    await ElMessageBox.confirm(`确定删除等级「${row.name} (Lv.${row.level})」吗？删除后不可恢复。`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }

  try {
    await deleteUserLevel(row.id)
    ElMessage.success('等级配置已删除')
    await loadLevels()
  } catch {
    // Interceptor shows the message.
  }
}

async function handleToggleStatus(row: UserLevelVO, active: boolean) {
  // Keep switch operation explicit to avoid accidental state drift.
  try {
    await updateUserLevelStatus(row.id, active)
    row.isActive = active
    ElMessage.success(active ? '已启用该等级' : '已停用该等级')
  } catch {
    row.isActive = !active
  }
}

watch(privilegeForm, () => {
  syncJsonFromVisualForm()
}, { deep: true })

watch(rewardForm, () => {
  syncJsonFromVisualForm()
}, { deep: true })

onMounted(loadLevels)
</script>

<template>
  <div class="level-settings" v-loading="loading">
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">🏅</span>
        <div>
          <h3>等级制度管理</h3>
          <p class="page-desc">配置等级门槛、奖励规则与启停状态，统一管理用户成长体系。</p>
        </div>
      </div>
      <div class="header-actions">
        <button class="init-btn" :disabled="initLoading" @click="handleInitDefaults">
          {{ initLoading ? '补齐中...' : '补齐默认等级' }}
        </button>
        <button class="add-btn" @click="openCreateDialog">+ 新增等级</button>
      </div>
    </div>

    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-icon total">📦</div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.total }}</div>
          <div class="stat-label">等级总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon active">✅</div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.active }}</div>
          <div class="stat-label">启用等级</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon inactive">⏸</div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.inactive }}</div>
          <div class="stat-label">停用等级</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon max">🚀</div>
        <div class="stat-info">
          <div class="stat-value">Lv.{{ stats.maxLevel }}</div>
          <div class="stat-label">最高等级</div>
        </div>
      </div>
    </div>

    <div class="table-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon level-title-icon">🏆</span>
          等级配置列表
        </div>
        <span class="total-badge">共 {{ levels.length }} 项</span>
      </div>

      <el-table
        :data="levels"
        style="width: 100%"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px' }"
      >
        <el-table-column label="等级信息" min-width="170">
          <template #default="{ row }">
            <div class="level-cell">
              <span class="level-icon" :style="{ backgroundColor: `${row.color || '#f59e0b'}24`, color: row.color || '#f59e0b' }">
                {{ row.icon || '🏅' }}
              </span>
              <div>
                <div class="level-name">{{ row.name }}</div>
                <div class="level-sub">Lv.{{ row.level }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="升级条件" min-width="260">
          <template #default="{ row }">
            <div class="threshold-grid">
              <span>积分 ≥ {{ row.minPoints }}</span>
              <span>签到 ≥ {{ row.minCheckInDays }} 天</span>
              <span>发文 ≥ {{ row.minArticles }}</span>
              <span>评论 ≥ {{ row.minComments }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="特权" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="json-preview">{{ summarizeJsonText(row.privileges) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="奖励" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="json-preview">{{ summarizeJsonText(row.rewards) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="排序" width="90" align="center">
          <template #default="{ row }">
            <span class="sort-badge">{{ row.sortOrder }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.isActive"
              inline-prompt
              active-text="开"
              inactive-text="关"
              @change="(val: boolean) => handleToggleStatus(row, val)"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" width="130" align="center" fixed="right">
          <template #default="{ row }">
            <button class="action-btn edit" title="编辑" @click="openEditDialog(row)">✏️</button>
            <button class="action-btn danger" title="删除" @click="handleDelete(row)">🗑️</button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑等级配置' : '新增等级配置'"
      width="760px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form
        ref="formRef"
        :model="levelForm"
        :rules="formRules"
        label-position="top"
        label-width="auto"
        class="level-form"
      >
        <section class="form-section">
          <div class="section-head">
            <h4>基础信息</h4>
            <p>用于展示当前等级的名称、图标与主题色。</p>
          </div>
          <div class="form-grid">
            <el-form-item label="等级值" prop="level">
              <el-input-number v-model="levelForm.level" :min="1" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="等级名称" prop="name">
              <el-input v-model="levelForm.name" maxlength="50" placeholder="例如：黄金会员" />
            </el-form-item>
          </div>

          <div class="form-grid">
            <el-form-item label="图标" prop="icon">
              <el-input v-model="levelForm.icon" maxlength="100" placeholder="例如：🏆 或图标 URL" />
            </el-form-item>
            <el-form-item label="主题色" prop="color">
              <div class="color-input-wrap">
                <el-input v-model="levelForm.color" maxlength="50" placeholder="#f59e0b" />
                <span class="color-preview" :style="{ background: levelForm.color || '#cbd5e1' }"></span>
              </div>
            </el-form-item>
          </div>
        </section>

        <section class="form-section">
          <div class="section-head">
            <h4>升级门槛</h4>
            <p>用户满足以下条件后可升级到该等级。</p>
          </div>
          <div class="form-grid form-grid-4">
            <el-form-item label="最低积分" prop="minPoints">
              <el-input-number v-model="levelForm.minPoints" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="签到天数" prop="minCheckInDays">
              <el-input-number v-model="levelForm.minCheckInDays" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="发文数" prop="minArticles">
              <el-input-number v-model="levelForm.minArticles" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="评论数" prop="minComments">
              <el-input-number v-model="levelForm.minComments" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </div>
        </section>

        <section class="form-section">
          <div class="section-head">
            <h4>特权配置</h4>
            <p>配置项会写入 <code>privileges</code>，并由后端按规则进行拦截。</p>
          </div>
          <el-form-item prop="privileges" class="compact-form-item">
            <div class="policy-block">
              <div class="policy-grid">
                <div class="policy-field">
                  <span class="policy-label">每日发文上限</span>
                  <el-input-number v-model="privilegeForm.dailyPostLimit" :min="0" controls-position="right" style="width: 100%" />
                </div>
                <div class="policy-field">
                  <span class="policy-label">每日评论上限</span>
                  <el-input-number v-model="privilegeForm.dailyCommentLimit" :min="0" controls-position="right" style="width: 100%" />
                </div>
              </div>
              <div class="policy-switches">
                <div class="switch-item">
                  <label class="switch-label"><el-switch v-model="privilegeForm.canUploadImage" />允许上传图片</label>
                  <span class="switch-status active">已生效：头像、文章封面、专栏封面</span>
                </div>
                <div class="switch-item">
                  <label class="switch-label"><el-switch v-model="privilegeForm.canPinArticle" />允许文章置顶</label>
                  <span class="switch-status active">已生效：文章详情页支持作者置顶入口</span>
                </div>
                <div class="switch-item">
                  <label class="switch-label"><el-switch v-model="privilegeForm.canCreateColumn" />允许创建专栏</label>
                  <span class="switch-status active">已生效：专栏创建接口会实时校验</span>
                </div>
                <div class="switch-item">
                  <label class="switch-label"><el-switch v-model="privilegeForm.canRecommend" />允许推荐内容</label>
                  <span class="switch-status active">已生效：文章详情页支持作者推荐入口</span>
                </div>
              </div>
              <div class="effect-hint">
                <span class="effect-tag active">已生效：发文限额、评论限额、上传图片、创建专栏、文章置顶、推荐内容</span>
              </div>
              <input v-model="levelForm.privileges" type="hidden" />
            </div>
          </el-form-item>
        </section>

        <section class="form-section">
          <div class="section-head">
            <h4>奖励配置</h4>
            <p>奖励字段写入 <code>rewards</code>，用于升级奖励与展示扩展。</p>
          </div>
          <el-form-item prop="rewards" class="compact-form-item">
            <div class="policy-block">
              <div class="policy-grid">
                <div class="policy-field">
                  <span class="policy-label">升级奖励积分</span>
                  <el-input-number v-model="rewardForm.points" :min="0" controls-position="right" style="width: 100%" />
                </div>
                <div class="policy-field">
                  <span class="policy-label">奖励徽章</span>
                  <el-input v-model="rewardForm.badge" placeholder="例如：活跃作者" />
                </div>
                <div class="policy-field policy-field-full">
                  <span class="policy-label">奖励称号</span>
                  <el-input v-model="rewardForm.title" placeholder="例如：社区贡献者" />
                </div>
              </div>
              <div class="effect-hint">
                <span class="effect-tag active"><code>points</code>、<code>title</code> 已在升级逻辑中生效</span>
                <span class="effect-tag pending"><code>badge</code> 当前为展示预留</span>
              </div>
              <input v-model="levelForm.rewards" type="hidden" />
            </div>
          </el-form-item>
        </section>

        <section class="form-section">
          <div class="section-head">
            <h4>高级 JSON</h4>
            <p>默认推荐可视化配置，只有扩展字段时再手动编辑 JSON。</p>
          </div>
          <el-form-item class="compact-form-item">
            <div class="json-block">
              <div class="json-tools">
                <span>你可以在可视化和 JSON 之间双向同步。</span>
                <div class="json-actions">
                  <el-button text type="primary" @click="advancedJsonVisible = !advancedJsonVisible">
                    {{ advancedJsonVisible ? '收起' : '展开' }}
                  </el-button>
                  <el-button text type="primary" @click="applyJsonToVisualForm">应用到可视化</el-button>
                </div>
              </div>
              <div v-if="advancedJsonVisible" class="advanced-json-grid">
                <div>
                  <div class="advanced-json-title">
                    <span>特权 JSON</span>
                    <el-button text type="primary" @click="handleFormatJson('privileges')">格式化</el-button>
                  </div>
                  <el-input
                    v-model="levelForm.privileges"
                    type="textarea"
                    :rows="5"
                    placeholder='{"dailyPostLimit":5,"canPinArticle":true}'
                  />
                </div>
                <div>
                  <div class="advanced-json-title">
                    <span>奖励 JSON</span>
                    <el-button text type="primary" @click="handleFormatJson('rewards')">格式化</el-button>
                  </div>
                  <el-input
                    v-model="levelForm.rewards"
                    type="textarea"
                    :rows="5"
                    placeholder='{"points":30,"badge":"活跃作者"}'
                  />
                </div>
              </div>
            </div>
          </el-form-item>
        </section>

        <section class="form-section">
          <div class="section-head">
            <h4>补充信息</h4>
            <p>可选配置，用于运营展示与后台排序。</p>
          </div>
          <div class="form-grid">
            <el-form-item label="等级描述" prop="description">
              <el-input v-model="levelForm.description" maxlength="500" type="textarea" :rows="2" show-word-limit />
            </el-form-item>
            <div class="form-grid-inner">
              <el-form-item label="排序值" prop="sortOrder">
                <el-input-number v-model="levelForm.sortOrder" :min="0" controls-position="right" style="width: 100%" />
              </el-form-item>
              <el-form-item label="启用状态" prop="isActive">
                <el-switch v-model="levelForm.isActive" inline-prompt active-text="启用" inactive-text="停用" />
              </el-form-item>
            </div>
          </div>
        </section>
      </el-form>

      <template #footer>
        <button class="dialog-btn cancel" @click="dialogVisible = false">取消</button>
        <button class="dialog-btn confirm" :disabled="saving" @click="handleSubmit">
          {{ saving ? '保存中...' : '保存' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.level-settings {
  display: flex;
  flex-direction: column;
  min-height: 100%;
  gap: 20px;
  padding-bottom: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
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
  background: rgba(217, 119, 6, 0.14);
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

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.init-btn {
  padding: 10px 18px;
  border: none;
  border-radius: 16px;
  background: var(--warning-500);
  color: white;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.init-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-soft);
}

.init-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

.add-btn {
  padding: 10px 24px;
  border: none;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: white;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.add-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-soft);
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border-radius: 20px;
  border: 1px solid var(--border-color);
  background: var(--surface-1);
}

.stat-icon {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.stat-icon.total { background: rgba(217, 119, 6, 0.14); }
.stat-icon.active { background: rgba(15, 118, 110, 0.12); }
.stat-icon.inactive { background: var(--surface-2); }
.stat-icon.max { background: var(--brand-50); }

.stat-value {
  font-size: 20px;
  font-weight: 800;
  color: var(--text-primary);
}

.stat-label {
  font-size: 12px;
  color: var(--text-muted);
}

.level-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.level-icon {
  width: 40px;
  height: 40px;
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.level-name {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-regular);
}

.level-sub {
  font-size: 12px;
  color: var(--text-muted);
}

.threshold-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 10px;
  font-size: 12px;
  color: var(--text-regular);
}

.json-preview {
  font-size: 12px;
  color: var(--text-muted);
}

.sort-badge {
  display: inline-flex;
  min-width: 30px;
  height: 24px;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--text-regular);
  font-size: 12px;
  font-weight: 700;
}

.level-form {
  padding-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.level-form :deep(.el-form-item) {
  margin-bottom: 0;
}

.level-form :deep(.el-form-item__label) {
  color: var(--text-regular);
  font-size: 13px;
  font-weight: 700;
  padding-bottom: 6px !important;
}

.form-section {
  padding: 14px;
  border-radius: 14px;
  border: 1px solid var(--border-color);
  background: var(--surface-2);
}

.section-head {
  margin-bottom: 12px;
}

.section-head h4 {
  margin: 0;
  font-size: 14px;
  color: var(--text-primary);
  font-weight: 700;
}

.section-head p {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--text-muted);
  line-height: 1.5;
}

.compact-form-item :deep(.el-form-item__content) {
  line-height: normal;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 14px;
}

.form-grid-4 {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.form-grid-inner {
  display: grid;
  grid-template-columns: 1fr;
}

.color-input-wrap {
  position: relative;
  width: 100%;
}

.color-preview {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  width: 22px;
  height: 22px;
  border-radius: 8px;
  border: 2px solid var(--border-color);
  pointer-events: none;
}

.json-block {
  width: 100%;
  padding: 10px 12px;
  border: 1px dashed var(--border-color);
  border-radius: 12px;
  background: var(--surface-1);
}

.policy-block {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid var(--border-color);
  border-radius: 14px;
  background: var(--surface-2);
}

.policy-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.policy-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.policy-field-full {
  grid-column: span 2;
}

.policy-label {
  font-size: 12px;
  color: var(--text-muted);
  font-weight: 600;
}

.policy-switches {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 14px;
  padding: 10px;
  border-radius: 12px;
  background: var(--surface-2);
  border: 1px solid var(--border-color);
}

.switch-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 8px 10px;
  border-radius: 10px;
  border: 1px solid var(--border-color);
  background: var(--surface-1);
}

.switch-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-regular);
}

.switch-status {
  font-size: 11px;
  line-height: 1.4;
}

.switch-status.active {
  color: var(--success-500);
}

.switch-status.pending {
  color: var(--warning-500);
}

.effect-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.effect-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
}

.effect-tag.active {
  color: var(--success-500);
  background: rgba(15, 118, 110, 0.12);
}

.effect-tag.pending {
  color: var(--warning-500);
  background: rgba(217, 119, 6, 0.14);
}

.json-tools {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--text-muted);
  gap: 10px;
}

.json-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.advanced-json-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-top: 8px;
}

.advanced-json-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
  font-size: 12px;
  color: var(--text-muted);
  font-weight: 600;
}

@media (max-width: 1100px) {
  .stats-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .form-grid-4 {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .policy-grid,
  .policy-switches,
  .advanced-json-grid {
    grid-template-columns: 1fr;
  }

  .policy-field-full {
    grid-column: auto;
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .header-actions {
    width: 100%;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .init-btn,
  .add-btn {
    width: 100%;
  }

  .stats-row,
  .form-grid,
  .form-grid-4 {
    grid-template-columns: 1fr;
  }

  .form-section {
    padding: 12px;
  }

  .json-tools {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
