<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { getUserList, deleteUser, createUser, updateUser, getRoleList, adjustUserExperience, adjustUserLevel } from '@/api/user'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { UserVO } from '@/types'
import { getUserLevels, type UserLevelVO as LevelOptionVO } from '@/api/user-level'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()
const loading = ref(false)
const userList = ref<UserVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(dictStore.pageSizeDefault)
const keyword = ref('')

// 角色列表
const roleOptions = ref<{ id: number; code: string; name: string }[]>([])
const levelOptions = ref<LevelOptionVO[]>([])

// 弹窗相关
const dialogVisible = ref(false)
const isEdit = ref(false)
const formLoading = ref(false)
const form = ref({
  id: 0,
  username: '',
  nickname: '',
  password: '',
  roleCode: 'ROLE_USER',
})

const experienceDialogVisible = ref(false)
const experienceLoading = ref(false)
const experienceForm = ref({
  userId: 0,
  username: '',
  nickname: '',
  currentLevel: 1,
  currentExperience: 0,
  type: 'ADD' as 'ADD' | 'DEDUCT',
  amount: 50,
  remark: '',
})

const levelDialogVisible = ref(false)
const levelLoading = ref(false)
const levelForm = ref({
  userId: 0,
  username: '',
  nickname: '',
  currentLevel: 1,
  currentExperience: 0,
  targetLevel: 1,
  levelRequirementSummary: '',
  missingUpgradeConditions: [] as string[],
})

import { resolveColor } from '@/utils/color'

const dialogTitle = computed(() => isEdit.value ? '编辑居民' : '添加居民')

async function loadUsers() {
  loading.value = true
  try {
    const res = await getUserList({ page: page.value, pageSize: pageSize.value, keyword: keyword.value })
    userList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

async function loadRoles() {
  try {
    const res = await getRoleList()
    roleOptions.value = res.data || []
  } catch { /* ignore */ }
}

async function loadLevels() {
  try {
    const res = await getUserLevels()
    levelOptions.value = (res.data || [])
      .filter(item => item.isActive)
      .sort((a, b) => a.level - b.level)
  } catch { /* ignore */ }
}

function handleSearch() { page.value = 1; loadUsers() }
function handlePageChange(val: number) { page.value = val; loadUsers() }

// 打开添加弹窗
function handleAdd() {
  isEdit.value = false
  form.value = { id: 0, username: '', nickname: '', password: '', roleCode: 'ROLE_USER' }
  dialogVisible.value = true
}

// 打开编辑弹窗
function handleEdit(user: UserVO) {
  isEdit.value = true
  const currentRole = user.roles?.find(r => r.startsWith('ROLE_')) || 'ROLE_USER'
  form.value = {
    id: user.id,
    username: user.username,
    nickname: user.nickname,
    password: '',
    roleCode: currentRole,
  }
  dialogVisible.value = true
}

function openExperienceDialog(user: UserVO) {
  experienceForm.value = {
    userId: user.id,
    username: user.username,
    nickname: user.nickname,
    currentLevel: user.level || 1,
    currentExperience: user.experience || 0,
    type: 'ADD',
    amount: 50,
    remark: '',
  }
  experienceDialogVisible.value = true
}

function openLevelDialog(user: UserVO) {
  levelForm.value = {
    userId: user.id,
    username: user.username,
    nickname: user.nickname,
    currentLevel: user.level || 1,
    currentExperience: user.experience || 0,
    targetLevel: user.level || 1,
    levelRequirementSummary: user.levelRequirementSummary || '',
    missingUpgradeConditions: user.missingUpgradeConditions || [],
  }
  levelDialogVisible.value = true
}

// 提交表单
async function handleSubmit() {
  if (!isEdit.value && !form.value.username.trim()) {
    return ElMessage.warning('请输入用户名')
  }
  if (!isEdit.value && !form.value.password) {
    return ElMessage.warning('请输入密码')
  }

  formLoading.value = true
  try {
    if (isEdit.value) {
      await updateUser(form.value.id, {
        nickname: form.value.nickname || undefined,
        password: form.value.password || undefined,
        roleCode: form.value.roleCode,
      })
      ElMessage.success('更新成功~')
    } else {
      await createUser({
        username: form.value.username,
        nickname: form.value.nickname || form.value.username,
        password: form.value.password,
        roleCode: form.value.roleCode,
      })
      ElMessage.success('添加成功~')
    }
    dialogVisible.value = false
    loadUsers()
  } catch { /* 拦截器处理 */ }
  finally { formLoading.value = false }
}

async function handleDelete(user: UserVO) {
  try {
    await ElMessageBox.confirm(`确定要让「${user.nickname}」离开这个世界吗？😢`, '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '再想想',
      type: 'warning'
    })
    await deleteUser(user.id)
    ElMessage.success('操作成功~')
    loadUsers()
  } catch { /* 取消 */ }
}

async function handleExperienceSubmit() {
  const amount = Number(experienceForm.value.amount)
  if (!Number.isFinite(amount) || amount <= 0) {
    return ElMessage.warning('请输入大于 0 的经验值')
  }
  if (experienceForm.value.type === 'DEDUCT' && amount > experienceForm.value.currentExperience) {
    return ElMessage.warning('扣除经验不能超过当前经验值')
  }

  const actionText = experienceForm.value.type === 'DEDUCT' ? '扣除' : '增加'
  try {
    await ElMessageBox.confirm(
      `确定要为「${experienceForm.value.nickname}」${actionText} ${amount} EXP 吗？`,
      '确认调整',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }

  experienceLoading.value = true
  try {
    const res = await adjustUserExperience(experienceForm.value.userId, {
      type: experienceForm.value.type,
      amount,
      remark: experienceForm.value.remark.trim() || undefined,
    })

    const data = res.data
    const resultActionText = data.type === 'DEDUCT' ? '扣除' : '增加'
    const levelText = data.upgraded
      ? `，已升级到 Lv.${data.newLevel}`
      : data.downgraded
        ? `，等级回落到 Lv.${data.newLevel}`
        : ''
    ElMessage.success(`已为「${data.nickname}」${resultActionText} ${data.changeAmount} EXP${levelText}`)
    experienceDialogVisible.value = false
    await loadUsers()
  } catch { /* 拦截器处理 */ }
  finally { experienceLoading.value = false }
}

async function handleLevelSubmit() {
  if (!levelForm.value.targetLevel || levelForm.value.targetLevel < 1) {
    return ElMessage.warning('请选择有效的目标等级')
  }
  if (levelForm.value.targetLevel === levelForm.value.currentLevel) {
    return ElMessage.warning('目标等级与当前等级相同')
  }

  const targetOption = levelOptions.value.find(item => item.level === levelForm.value.targetLevel)
  const targetText = targetOption ? `Lv.${targetOption.level} ${targetOption.name}` : `Lv.${levelForm.value.targetLevel}`
  try {
    await ElMessageBox.confirm(
      `确定要将「${levelForm.value.nickname}」直接调整为 ${targetText} 吗？此操作不会修改经验和成长数据。`,
      '确认调等级',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }

  levelLoading.value = true
  try {
    const res = await adjustUserLevel(levelForm.value.userId, {
      targetLevel: levelForm.value.targetLevel,
      remark: `管理员直接调整等级为 ${targetText}`,
    })
    const data = res.data
    ElMessage.success(`已将「${data.nickname}」从 Lv.${data.oldLevel} 调整为 Lv.${data.newLevel}`)
    levelDialogVisible.value = false
    await loadUsers()
  } catch { /* 拦截器处理 */ }
  finally { levelLoading.value = false }
}

function getRoleStyle(roles?: string[]) {
  for (const code of roles || []) {
    const d = dictStore.roleDisplayMap[code]
    if (d) return d
  }
  return { bg: 'var(--surface-2)', color: 'var(--text-muted)', label: '用户' }
}

function getLevelColor(level: number) {
  const colors = ['#94a3b8', '#22c55e', '#3b82f6', '#a855f7', '#f59e0b', '#f43f5e']
  return colors[Math.min(level - 1, 5)] || colors[0]
}

function getLevelEmoji(level: number) {
  const emojis = ['🌱', '🌿', '🌳', '🌟', '💎', '👑']
  return emojis[Math.min(level - 1, 5)] || '🌱'
}

function getRoleName(code: string) {
  const d = dictStore.roleDisplayMap[code]
  return d ? d.label : code
}

function getLevelOptionName(level: number) {
  const option = levelOptions.value.find(item => item.level === level)
  return option ? `Lv.${option.level} ${option.name}` : `Lv.${level}`
}

function getNextLevelMinPoints(user: UserVO) {
  const nextLevel = levelOptions.value.find(item => item.level === user.nextLevel)
  return nextLevel?.minPoints
}

function getLevelProgressPercent(user: UserVO) {
  if (user.maxLevel) return 100

  const currentLevel = levelOptions.value.find(item => item.level === user.level)
  const nextLevel = levelOptions.value.find(item => item.level === user.nextLevel)
  const currentMinPoints = currentLevel?.minPoints ?? 0
  const nextMinPoints = nextLevel?.minPoints
  const currentExperience = user.experience || 0

  if (!nextMinPoints || nextMinPoints <= currentMinPoints) {
    return Math.min(100, Math.max(0, currentExperience))
  }

  const gained = currentExperience - currentMinPoints
  const total = nextMinPoints - currentMinPoints
  return Math.min(100, Math.max(0, Math.round((gained / total) * 100)))
}

onMounted(() => { loadUsers(); loadRoles(); loadLevels() })
</script>

<template>
  <div class="user-manage">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <div class="search-inner">
        <span class="search-emoji">🔍</span>
        <input
          v-model="keyword"
          placeholder="搜索居民..."
          @keyup.enter="handleSearch"
        />
        <button class="search-btn" @click="handleSearch">搜索</button>
      </div>
      <button class="add-btn" @click="handleAdd">➕ 添加居民</button>
    </div>

    <!-- 用户表格卡片 -->
    <div class="table-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">👥</span>
          居民名册
        </div>
        <span class="total-badge">共 {{ total }} 位居民</span>
      </div>

      <el-table
        :data="userList"
        v-loading="loading"
        style="width:100%"
        :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }"
        :row-style="{ transition: 'background 0.2s' }"
      >
        <!-- ID -->
        <el-table-column label="ID" width="72" align="center">
          <template #default="{ row }">
            <span class="id-badge">#{{ row.id }}</span>
          </template>
        </el-table-column>

        <!-- 居民信息 -->
        <el-table-column label="居民信息" min-width="240">
          <template #default="{ row }">
            <div class="user-cell">
              <div class="user-avatar-sm" :style="{ backgroundColor: resolveColor(row.avatarColor) }">
                <img v-if="row.avatarUrl" :src="row.avatarUrl" alt="" class="avatar-img" />
                <span v-else>{{ row.nickname?.charAt(0) || '?' }}</span>
              </div>
              <div class="user-info">
                <div class="user-name-text">{{ row.nickname }}</div>
                <div class="user-sub-text">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <!-- 等级 + 经验 -->
        <el-table-column label="等级" width="260">
          <template #default="{ row }">
            <div class="level-cell">
              <span class="level-tag" :style="{ color: getLevelColor(row.level || 1) }">
                {{ getLevelEmoji(row.level || 1) }} Lv.{{ row.level || 1 }}
              </span>
              <div class="exp-bar">
                <div
                  class="exp-fill"
                  :style="{
                    width: getLevelProgressPercent(row) + '%',
                    backgroundColor: getLevelColor(row.level || 1)
                  }"
                ></div>
              </div>
              <span class="exp-text">
                {{ row.maxLevel ? `${row.experience || 0} EXP` : `${row.experience || 0} / ${getNextLevelMinPoints(row) || '-'} EXP` }}
              </span>
              <span
                class="level-hint"
                :class="row.maxLevel ? 'max' : row.canUpgrade ? 'ready' : 'pending'"
                :title="row.levelRequirementSummary || ''"
              >
                {{ row.maxLevel ? '已满级' : row.canUpgrade ? `已满足 Lv.${row.nextLevel} 条件` : (row.levelRequirementSummary || '待检查升级条件') }}
              </span>
              <div v-if="!row.maxLevel && row.missingUpgradeConditions?.length" class="missing-chip-wrap">
                <span v-for="item in row.missingUpgradeConditions.slice(0, 2)" :key="item" class="missing-chip">
                  {{ item }}
                </span>
              </div>
            </div>
          </template>
        </el-table-column>

        <!-- 角色 -->
        <el-table-column label="角色" width="130" align="center">
          <template #default="{ row }">
            <span
              class="role-tag"
              :style="{ background: getRoleStyle(row.roles).bg, color: getRoleStyle(row.roles).color }"
            >
              {{ getRoleStyle(row.roles).label }}
            </span>
          </template>
        </el-table-column>

        <!-- 注册时间 -->
        <el-table-column label="注册时间" width="140">
          <template #default="{ row }">
            <span class="date-text">📅 {{ row.createTime?.substring(0, 10) || '-' }}</span>
          </template>
        </el-table-column>

        <!-- 操作 -->
        <el-table-column label="操作" width="190" align="center" fixed="right">
          <template #default="{ row }">
            <button class="action-btn reward" @click="openExperienceDialog(row)" title="调整经验">✨</button>
            <button class="action-btn level" @click="openLevelDialog(row)" title="直接调等级">🏆</button>
            <button class="action-btn edit" @click="handleEdit(row)" title="编辑居民">✏️</button>
            <button class="action-btn danger" @click="handleDelete(row)" title="移除居民">🗑️</button>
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

    <!-- 添加/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="460px"
      :close-on-click-modal="false"
      class="user-dialog"
    >
      <div class="form-body">
        <div class="form-item">
          <label>用户名</label>
          <input
            v-model="form.username"
            :disabled="isEdit"
            placeholder="请输入用户名"
            class="form-input"
          />
        </div>
        <div class="form-item">
          <label>昵称</label>
          <input
            v-model="form.nickname"
            placeholder="请输入昵称"
            class="form-input"
          />
        </div>
        <div class="form-item">
          <label>{{ isEdit ? '新密码（留空不修改）' : '密码' }}</label>
          <input
            v-model="form.password"
            type="password"
            :placeholder="isEdit ? '留空则不修改密码' : '请输入密码'"
            class="form-input"
          />
        </div>
        <div class="form-item">
          <label>角色</label>
          <div class="role-select">
            <button
              v-for="role in roleOptions"
              :key="role.code"
              class="role-option"
              :class="{ active: form.roleCode === role.code }"
              @click="form.roleCode = role.code"
            >
              {{ getRoleName(role.code) }}
            </button>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="dialog-btn cancel" @click="dialogVisible = false">取消</button>
        <button class="dialog-btn confirm" :disabled="formLoading" @click="handleSubmit">
          {{ formLoading ? '提交中...' : '确定' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="experienceDialogVisible"
      title="调整经验"
      width="460px"
      :close-on-click-modal="false"
      class="user-dialog"
    >
      <div class="form-body">
        <div class="experience-user-card">
          <div class="user-avatar-sm experience-avatar" :style="{ backgroundColor: getLevelColor(experienceForm.currentLevel) }">
            <span>{{ experienceForm.nickname?.charAt(0) || '?' }}</span>
          </div>
          <div class="experience-user-meta">
            <strong>{{ experienceForm.nickname }}</strong>
            <span>@{{ experienceForm.username }}</span>
            <span>当前 Lv.{{ experienceForm.currentLevel }} · {{ experienceForm.currentExperience }} EXP</span>
          </div>
        </div>

        <div class="form-item">
          <label>操作类型</label>
          <div class="type-select">
            <button :class="['type-option', { active: experienceForm.type === 'ADD' }]" @click="experienceForm.type = 'ADD'">
              ➕ 增加
            </button>
            <button :class="['type-option', 'deduct', { active: experienceForm.type === 'DEDUCT' }]" @click="experienceForm.type = 'DEDUCT'">
              ➖ 扣除
            </button>
          </div>
        </div>

        <div class="form-item">
          <label>{{ experienceForm.type === 'DEDUCT' ? '扣除经验值' : '增加经验值' }}</label>
          <el-input-number
            v-model="experienceForm.amount"
            :min="1"
            :max="1000000"
            :step="10"
            controls-position="right"
            style="width: 100%"
          />
        </div>

        <div class="form-item">
          <label>备注（可选）</label>
          <textarea
            v-model="experienceForm.remark"
            maxlength="200"
            rows="3"
            placeholder="例如：活动奖励、人工补偿、节日赠礼"
            class="form-input form-textarea"
          ></textarea>
        </div>
      </div>
      <template #footer>
        <button class="dialog-btn cancel" @click="experienceDialogVisible = false">取消</button>
        <button class="dialog-btn confirm" :disabled="experienceLoading" @click="handleExperienceSubmit">
          {{ experienceLoading ? '提交中...' : experienceForm.type === 'DEDUCT' ? '确认扣除' : '确认增加' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="levelDialogVisible"
      title="直接调整等级"
      width="480px"
      :close-on-click-modal="false"
      class="user-dialog"
    >
      <div class="form-body">
        <div class="experience-user-card">
          <div class="user-avatar-sm experience-avatar" :style="{ backgroundColor: getLevelColor(levelForm.currentLevel) }">
            <span>{{ levelForm.nickname?.charAt(0) || '?' }}</span>
          </div>
          <div class="experience-user-meta">
            <strong>{{ levelForm.nickname }}</strong>
            <span>@{{ levelForm.username }}</span>
            <span>当前 Lv.{{ levelForm.currentLevel }} · {{ levelForm.currentExperience }} EXP</span>
          </div>
        </div>

        <div class="form-item">
          <label>自动升级提示</label>
          <div class="level-tip-card">
            <span class="level-tip-text">
              {{ levelForm.levelRequirementSummary || '当前暂无额外提示' }}
            </span>
            <div v-if="levelForm.missingUpgradeConditions.length" class="missing-chip-wrap">
              <span v-for="item in levelForm.missingUpgradeConditions" :key="item" class="missing-chip">
                {{ item }}
              </span>
            </div>
          </div>
        </div>

        <div class="form-item">
          <label>目标等级</label>
          <el-select v-model="levelForm.targetLevel" style="width: 100%" placeholder="请选择目标等级">
            <el-option
              v-for="item in levelOptions"
              :key="item.id"
              :label="`Lv.${item.level} ${item.name}`"
              :value="item.level"
            />
          </el-select>
        </div>

        <div class="form-help">
          直接调等级只会修改用户等级，不会自动补齐经验、签到、文章、评论等成长条件。
        </div>
      </div>
      <template #footer>
        <button class="dialog-btn cancel" @click="levelDialogVisible = false">取消</button>
        <button class="dialog-btn confirm" :disabled="levelLoading" @click="handleLevelSubmit">
          {{ levelLoading ? '提交中...' : `调整到 ${getLevelOptionName(levelForm.targetLevel)}` }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.add-btn {
  padding: 10px 24px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  border: none;
  border-radius: 16px;
  color: #fff;
  font-weight: 600;
  font-size: 14px;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
  white-space: nowrap;
}
.add-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-soft);
}

.user-cell { display: flex; align-items: center; gap: 12px; }
.user-avatar-sm {
  width: 40px; height: 40px; border-radius: 14px;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-weight: 700; font-size: 15px;
  box-shadow: var(--shadow-soft);
  flex-shrink: 0; transition: transform 0.3s; overflow: hidden;
}
.avatar-img { width: 100%; height: 100%; object-fit: cover; }
:deep(.el-table) tr:hover .user-avatar-sm { transform: scale(1.08) rotate(3deg); }
.user-info { min-width: 0; }
.user-name-text { font-weight: 600; color: var(--text-regular); font-size: 14px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.user-sub-text { font-size: 12px; color: var(--text-muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.level-cell { display: flex; flex-direction: column; gap: 4px; }
.level-tag { font-size: 13px; font-weight: 700; }
.exp-bar { width: 100%; height: 4px; background: var(--surface-2); border-radius: 4px; overflow: hidden; }
.exp-fill { height: 100%; border-radius: 4px; transition: width 0.6s ease; }
.exp-text { font-size: 11px; color: var(--text-muted); }
.level-hint { font-size: 11px; line-height: 1.4; }
.level-hint.pending { color: var(--warning-500); }
.level-hint.ready { color: var(--success-500); font-weight: 600; }
.level-hint.max { color: var(--text-muted); }
.missing-chip-wrap { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 2px; }
.missing-chip {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(245, 158, 11, 0.12);
  color: var(--warning-500);
  font-size: 11px;
  line-height: 1.2;
}

.role-tag {
  display: inline-block; padding: 4px 12px; border-radius: 20px;
  font-size: 12px; font-weight: 700; white-space: nowrap;
}

.date-text { font-size: 13px; color: var(--text-muted); }

.form-body { display: flex; flex-direction: column; gap: 18px; padding: 8px 0; }
.form-item label {
  display: block; font-size: 13px; font-weight: 600; color: var(--text-regular); margin-bottom: 6px;
}
.form-input {
  width: 100%; padding: 10px 14px; border: 1px solid var(--border-color); border-radius: 12px;
  font-size: 14px; color: var(--text-regular); outline: none; transition: all 0.2s;
  box-sizing: border-box; background: var(--surface-2);
}
.form-input:focus { border-color: var(--brand-200); box-shadow: var(--focus-ring); background: var(--surface-1); }
.form-input:disabled { background: var(--surface-2); color: var(--text-muted); cursor: not-allowed; }

.role-select { display: flex; gap: 8px; flex-wrap: wrap; }
.role-option {
  padding: 6px 16px; border: 1px solid var(--border-color); border-radius: 20px;
  background: var(--surface-1); font-size: 13px; font-weight: 600; color: var(--text-muted);
  cursor: pointer; transition: all 0.2s;
}
.role-option:hover { border-color: var(--brand-200); color: var(--brand-600); background: var(--hover-bg); }
.role-option.active { border-color: var(--brand-500); background: var(--brand-50); color: var(--brand-600); }

.action-btn.reward:hover {
  background: rgba(245, 158, 11, 0.12);
  transform: translateY(-1px);
}

.action-btn.level:hover {
  background: rgba(59, 130, 246, 0.12);
  transform: translateY(-1px);
}

.type-select {
  display: flex;
  gap: 8px;
}

.type-option {
  padding: 8px 20px;
  border: 1px solid var(--border-color);
  border-radius: 14px;
  background: var(--surface-1);
  font-size: 13px;
  font-weight: 600;
  color: var(--text-muted);
  cursor: pointer;
  transition: background-color 0.2s, border-color 0.2s, color 0.2s;
}

.type-option:hover {
  border-color: rgba(15, 118, 110, 0.24);
  color: var(--success-500);
  background: rgba(15, 118, 110, 0.08);
}

.type-option.active {
  border-color: rgba(15, 118, 110, 0.28);
  background: rgba(15, 118, 110, 0.12);
  color: var(--success-500);
}

.type-option.deduct:hover {
  border-color: rgba(220, 38, 38, 0.24);
  color: var(--danger-500);
  background: rgba(220, 38, 38, 0.08);
}

.type-option.deduct.active {
  border-color: rgba(220, 38, 38, 0.28);
  background: rgba(220, 38, 38, 0.12);
  color: var(--danger-500);
}

.form-textarea {
  resize: vertical;
  min-height: 84px;
  font-family: inherit;
}

.form-help {
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-muted);
  padding: 10px 12px;
  border-radius: 12px;
  background: var(--surface-2);
}

.experience-user-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--surface-2), var(--surface-1));
  border: 1px solid var(--border-color);
}

.experience-avatar {
  width: 48px;
  height: 48px;
  font-size: 18px;
}

.experience-user-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.experience-user-meta strong {
  font-size: 15px;
  color: var(--text-regular);
}

.experience-user-meta span {
  font-size: 12px;
  color: var(--text-muted);
}

.level-tip-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 14px;
  background: linear-gradient(135deg, var(--surface-2), var(--surface-1));
  border: 1px solid var(--border-color);
}

.level-tip-text {
  font-size: 13px;
  color: var(--text-regular);
  line-height: 1.6;
}
</style>
