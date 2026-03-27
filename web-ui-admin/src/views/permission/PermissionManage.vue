<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import {
  changeRoleStatus,
  createRole,
  deleteRole,
  getPermissions,
  getRolePermissions,
  getRoles,
  setRolePermissions,
  updateRole,
  type PermissionVO,
  type RoleVO,
} from '@/api/permission'

const BUILT_IN_ROLE_CODES = ['ROLE_USER', 'ROLE_ADMIN'] as const

const roles = ref<RoleVO[]>([])
const selectedRoleId = ref<number | null>(null)
const permissionGroups = ref<Record<string, PermissionVO[]>>({})
const checkedPermissionIds = ref<number[]>([])
const loading = ref(false)
const saving = ref(false)

const showRoleDialog = ref(false)
const isEditRole = ref(false)
const roleForm = ref({ id: 0, code: '', name: '', description: '', dataScope: 1 })

const selectedRole = computed(() => roles.value.find((role) => role.id === selectedRoleId.value))
const isAdminRole = computed(() => selectedRole.value?.code === 'ROLE_ADMIN')
const permissionGroupEntries = computed(() => Object.entries(permissionGroups.value))
const totalPermissionCount = computed(() => permissionGroupEntries.value.reduce((sum, [, perms]) => sum + perms.length, 0))
const selectedPermissionCount = computed(() => checkedPermissionIds.value.length)
const activeRoleCount = computed(() => roles.value.filter((role) => role.status !== 0).length)

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof Error && error.message) return error.message
  if (typeof error === 'string' && error.trim()) return error
  return fallback
}

function isActionCancelled(error: unknown): boolean {
  return error === 'cancel' || error === 'close'
}

function isBuiltInRole(role: RoleVO): boolean {
  return BUILT_IN_ROLE_CODES.includes(role.code as typeof BUILT_IN_ROLE_CODES[number])
}

function getRoleDescription(role: RoleVO): string {
  if (role.description?.trim()) return role.description.trim()
  return isBuiltInRole(role)
    ? '系统内置角色，建议保持稳定的职责边界。'
    : '用于承载一组可复用的后台操作权限。'
}

function getDataScopeLabel(dataScope?: number): string {
  return dataScope === 2 ? '仅本人数据' : '全部数据'
}

function getCheckedGroupCount(group: PermissionVO[]): number {
  return group.filter((permission) => checkedPermissionIds.value.includes(permission.id)).length
}

onMounted(async () => {
  await loadData()
})

async function loadData() {
  loading.value = true
  try {
    const [rolesRes, permsRes] = await Promise.all([getRoles(), getPermissions()])
    roles.value = (rolesRes as any).data ?? rolesRes
    permissionGroups.value = (permsRes as any).data ?? permsRes
    if (roles.value.length > 0 && !selectedRoleId.value) {
      await selectRole(roles.value[0]!.id)
    }
  } catch (error: unknown) {
    ElMessage.error(`加载数据失败：${resolveErrorMessage(error, '未知错误')}`)
  } finally {
    loading.value = false
  }
}

async function selectRole(roleId: number) {
  selectedRoleId.value = roleId
  try {
    const res = await getRolePermissions(roleId)
    checkedPermissionIds.value = (res as any).data ?? res
  } catch {
    ElMessage.error('加载角色权限失败')
  }
}

async function savePermissions() {
  if (!selectedRoleId.value) return
  if (isAdminRole.value) {
    ElMessage.warning('管理员角色权限为固定配置，不允许修改')
    return
  }

  saving.value = true
  try {
    await setRolePermissions(selectedRoleId.value, checkedPermissionIds.value)
    ElMessage.success('权限保存成功')
  } catch (error: unknown) {
    ElMessage.error(`保存失败：${resolveErrorMessage(error, '未知错误')}`)
  } finally {
    saving.value = false
  }
}

function toggleGroup(group: PermissionVO[], checked: boolean) {
  if (isAdminRole.value) return

  const ids = group.map((permission) => permission.id)
  if (checked) {
    checkedPermissionIds.value = [...new Set([...checkedPermissionIds.value, ...ids])]
    return
  }

  checkedPermissionIds.value = checkedPermissionIds.value.filter((id) => !ids.includes(id))
}

function isGroupAllChecked(group: PermissionVO[]) {
  return group.length > 0 && group.every((permission) => checkedPermissionIds.value.includes(permission.id))
}

function isGroupIndeterminate(group: PermissionVO[]) {
  const checked = getCheckedGroupCount(group)
  return checked > 0 && checked < group.length
}

function toggleAll(checked: boolean) {
  if (isAdminRole.value) return

  if (checked) {
    checkedPermissionIds.value = permissionGroupEntries.value.flatMap(([, group]) => group.map((permission) => permission.id))
    return
  }

  checkedPermissionIds.value = []
}

const isAllChecked = computed(() => totalPermissionCount.value > 0 && selectedPermissionCount.value === totalPermissionCount.value)

const isAllIndeterminate = computed(() => selectedPermissionCount.value > 0 && selectedPermissionCount.value < totalPermissionCount.value)

function openAddRole() {
  isEditRole.value = false
  roleForm.value = { id: 0, code: '', name: '', description: '', dataScope: 1 }
  showRoleDialog.value = true
}

function openEditRole(role: RoleVO) {
  isEditRole.value = true
  roleForm.value = {
    id: role.id,
    code: role.code,
    name: role.name,
    description: role.description || '',
    dataScope: role.dataScope ?? 1,
  }
  showRoleDialog.value = true
}

async function handleSaveRole() {
  if (!roleForm.value.code.trim() || !roleForm.value.name.trim()) {
    ElMessage.warning('请填写角色代码和名称')
    return
  }

  try {
    if (isEditRole.value) {
      await updateRole(roleForm.value.id, roleForm.value)
      ElMessage.success('角色更新成功')
    } else {
      await createRole(roleForm.value)
      ElMessage.success('角色创建成功')
    }
    showRoleDialog.value = false
    await loadData()
  } catch (error: unknown) {
    ElMessage.error(`${isEditRole.value ? '更新' : '创建'}失败：${resolveErrorMessage(error, '未知错误')}`)
  }
}

async function handleDeleteRole(role: RoleVO) {
  if (isBuiltInRole(role)) {
    ElMessage.warning('内置角色不允许删除')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定删除角色「${role.name}」吗？该角色下的用户将失去对应权限。`,
      '确认删除',
      { type: 'warning' },
    )
    await deleteRole(role.id)
    ElMessage.success('删除成功')

    if (selectedRoleId.value === role.id) {
      selectedRoleId.value = null
      checkedPermissionIds.value = []
    }

    await loadData()
  } catch (error: unknown) {
    if (!isActionCancelled(error)) {
      ElMessage.error(`删除失败：${resolveErrorMessage(error, '未知错误')}`)
    }
  }
}

async function handleStatusChange(role: RoleVO) {
  const newStatus = role.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '启用' : '停用'

  try {
    await ElMessageBox.confirm(`确定${action}角色「${role.name}」吗？`, '确认操作', { type: 'warning' })
    await changeRoleStatus(role.id, newStatus)
    role.status = newStatus
    ElMessage.success(`${action}成功`)
  } catch (error: unknown) {
    if (!isActionCancelled(error)) {
      ElMessage.error(`${action}失败：${resolveErrorMessage(error, '未知错误')}`)
    }
  }
}
</script>

<template>
  <div class="permission-manage" v-loading="loading">
    <header class="page-header">
      <div class="page-header-main">
        <p class="page-eyebrow">访问控制</p>
        <h2>权限管理</h2>
        <p class="subtitle">管理角色与权限边界，控制不同后台用户的操作范围，保持访问控制清晰可追踪。</p>
      </div>

      <div class="header-stats">
        <article class="stat-card">
          <span class="stat-label">角色总数</span>
          <strong class="stat-value">{{ roles.length }}</strong>
          <span class="stat-note">含系统内置与业务角色</span>
        </article>
        <article class="stat-card">
          <span class="stat-label">启用角色</span>
          <strong class="stat-value">{{ activeRoleCount }}</strong>
          <span class="stat-note">停用角色不会参与后台授权</span>
        </article>
        <article class="stat-card">
          <span class="stat-label">权限项</span>
          <strong class="stat-value">{{ totalPermissionCount }}</strong>
          <span class="stat-note">共 {{ permissionGroupEntries.length }} 个权限分组</span>
        </article>
      </div>
    </header>

    <div class="content-wrapper">
      <section class="role-panel section-card">
        <div class="panel-header">
          <div>
            <div class="panel-title-row">
              <span class="panel-title">角色列表</span>
              <span class="panel-badge">{{ roles.length }} 个角色</span>
            </div>
            <p class="panel-tip">选择一个角色后，可查看或调整该角色拥有的后台权限。</p>
          </div>
          <el-button type="primary" @click="openAddRole">新增角色</el-button>
        </div>

        <div class="role-list">
          <div
            v-for="role in roles"
            :key="role.id"
            class="role-item"
            :class="{ active: selectedRoleId === role.id, disabled: role.status === 0 }"
            @click="selectRole(role.id)"
          >
            <div class="role-item-main">
              <div class="role-title-line">
                <div class="role-title-group">
                  <span class="role-name">{{ role.name }}</span>
                  <span v-if="isBuiltInRole(role)" class="role-chip">内置</span>
                  <span v-if="role.status === 0" class="role-chip role-chip-danger">停用</span>
                </div>
              </div>

              <div class="role-meta">
                <span class="role-code">{{ role.code }}</span>
                <span class="role-scope">{{ getDataScopeLabel(role.dataScope) }}</span>
              </div>

              <p class="role-desc">{{ getRoleDescription(role) }}</p>

              <div v-if="!isBuiltInRole(role)" class="role-actions">
                <el-button type="primary" size="small" link @click.stop="openEditRole(role)">编辑</el-button>
                <el-button
                  :type="role.status === 1 ? 'warning' : 'success'"
                  size="small"
                  link
                  @click.stop="handleStatusChange(role)"
                >
                  {{ role.status === 1 ? '停用' : '启用' }}
                </el-button>
                <el-button type="danger" size="small" link @click.stop="handleDeleteRole(role)">删除</el-button>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section class="permission-panel section-card">
        <template v-if="selectedRole">
          <div class="panel-header panel-header-wide">
            <div class="panel-header-main">
              <div class="panel-title-row">
                <span class="panel-title">权限配置</span>
                <span class="panel-badge">{{ selectedRole.name }}</span>
                <span class="panel-badge">{{ selectedRole.code }}</span>
              </div>

              <p class="panel-tip">
                {{ isAdminRole ? '管理员角色使用系统固定权限，当前仅支持查看。' : '按分组勾选后保存，权限变更将应用到当前角色。' }}
              </p>

              <div class="selection-meta">
                <span class="summary-pill">已选 {{ selectedPermissionCount }}/{{ totalPermissionCount }} 项</span>
                <span class="summary-pill">{{ permissionGroupEntries.length }} 个权限分组</span>
                <el-checkbox
                  class="check-all"
                  :model-value="isAllChecked"
                  :indeterminate="isAllIndeterminate"
                  :disabled="isAdminRole"
                  @change="(value: boolean) => toggleAll(value)"
                >
                  全选
                </el-checkbox>
              </div>
            </div>

            <el-button type="primary" :loading="saving" :disabled="isAdminRole || saving" @click="savePermissions">
              {{ isAdminRole ? '系统角色只读' : '保存权限' }}
            </el-button>
          </div>

          <div class="permission-groups">
            <article v-for="[groupName, perms] in permissionGroupEntries" :key="groupName" class="perm-group">
              <div class="group-header">
                <div class="group-title">
                  <el-checkbox
                    :model-value="isGroupAllChecked(perms)"
                    :indeterminate="isGroupIndeterminate(perms)"
                    :disabled="isAdminRole"
                    @change="(value: boolean) => toggleGroup(perms, value)"
                  >
                    {{ groupName }}
                  </el-checkbox>
                  <span class="group-tip">已选 {{ getCheckedGroupCount(perms) }} 项</span>
                </div>
                <span class="group-count">{{ getCheckedGroupCount(perms) }}/{{ perms.length }}</span>
              </div>

              <div class="group-items">
                <el-checkbox-group v-model="checkedPermissionIds" class="perm-grid">
                  <el-checkbox
                    v-for="perm in perms"
                    :key="perm.id"
                    class="perm-check"
                    :value="perm.id"
                    :disabled="isAdminRole"
                  >
                    <div class="perm-item">
                      <span class="perm-name">{{ perm.name }}</span>
                      <span class="perm-code">{{ perm.code }}</span>
                      <span v-if="perm.description" class="perm-desc">{{ perm.description }}</span>
                    </div>
                  </el-checkbox>
                </el-checkbox-group>
              </div>
            </article>
          </div>
        </template>

        <div v-else class="empty-tip">
          <el-empty description="请先从左侧选择一个角色" />
        </div>
      </section>
    </div>

    <el-dialog v-model="showRoleDialog" :title="isEditRole ? '编辑角色' : '新增角色'" width="480px">
      <el-form label-width="90px">
        <el-form-item label="角色代码">
          <el-input v-model="roleForm.code" :disabled="isEditRole" placeholder="如 ROLE_VIP" />
        </el-form-item>
        <el-form-item label="角色名称">
          <el-input v-model="roleForm.name" placeholder="如 VIP 用户" />
        </el-form-item>
        <el-form-item label="数据范围">
          <el-select v-model="roleForm.dataScope" style="width: 100%">
            <el-option :value="1" label="全部数据" />
            <el-option :value="2" label="仅本人数据" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="roleForm.description" type="textarea" placeholder="可选，建议说明该角色的职责范围" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showRoleDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSaveRole">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.permission-manage {
  padding: 24px;
  color: var(--text-regular);
}

.page-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 20px;
}

.page-header-main {
  max-width: 720px;
}

.page-eyebrow {
  margin-bottom: 10px;
  color: var(--text-muted);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.page-header h2 {
  margin: 0;
  color: var(--text-primary);
  font-size: 28px;
  font-weight: 700;
}

.subtitle {
  margin-top: 10px;
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.7;
}

.header-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  min-width: 420px;
}

.stat-card {
  padding: 16px 18px;
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 18px;
  box-shadow: var(--shadow-soft);
}

.stat-label {
  display: block;
  color: var(--text-muted);
  font-size: 12px;
}

.stat-value {
  display: block;
  margin-top: 8px;
  color: var(--text-primary);
  font-size: 26px;
  line-height: 1.1;
}

.stat-note {
  display: block;
  margin-top: 8px;
  color: var(--text-muted);
  font-size: 12px;
  line-height: 1.5;
}

.content-wrapper {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.section-card {
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  border-radius: 24px;
  overflow: hidden;
  box-shadow: var(--shadow-soft);
}

.role-panel,
.permission-panel {
  min-height: 640px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  padding: 22px;
  border-bottom: 1px solid var(--border-color);
}

.panel-header-wide {
  align-items: center;
}

.panel-header-main {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.panel-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.panel-title {
  color: var(--text-primary);
  font-size: 16px;
  font-weight: 700;
}

.panel-badge,
.summary-pill {
  display: inline-flex;
  align-items: center;
  height: 28px;
  padding: 0 10px;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--text-muted);
  font-size: 12px;
}

.panel-tip {
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.6;
}

.role-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 14px;
}

.role-item {
  padding: 16px;
  border: 1px solid var(--border-color);
  border-radius: 18px;
  background: var(--surface-1);
  cursor: pointer;
  transition: transform 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
}

.role-item:hover {
  transform: translateY(-1px);
  border-color: var(--border-strong);
  box-shadow: var(--shadow-soft);
}

.role-item.active {
  background: var(--hover-bg);
  border-color: var(--brand-200);
  box-shadow: var(--focus-ring);
}

.role-item.disabled {
  opacity: 0.72;
}

.role-item-main {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.role-title-line {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.role-title-group,
.role-meta,
.selection-meta,
.group-title,
.role-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.role-name {
  color: var(--text-primary);
  font-size: 15px;
  font-weight: 700;
}

.role-chip,
.role-code,
.role-scope {
  display: inline-flex;
  align-items: center;
  min-height: 26px;
  padding: 0 9px;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--text-muted);
  font-size: 12px;
}

.role-chip-danger {
  background: rgba(220, 38, 38, 0.1);
  color: var(--danger-500);
}

.role-code {
  font-family: 'SF Mono', 'Cascadia Code', monospace;
}

.role-desc {
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.6;
}

.permission-groups {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 18px;
}

.perm-group {
  border: 1px solid var(--border-color);
  border-radius: 20px;
  overflow: hidden;
  background: var(--surface-1);
}

.group-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  padding: 16px 18px;
  border-bottom: 1px solid var(--border-color);
  background: var(--surface-2);
}

.group-tip,
.group-count {
  color: var(--text-muted);
  font-size: 12px;
}

.group-count {
  font-weight: 600;
}

.group-items {
  padding: 18px;
}

:deep(.perm-grid.el-checkbox-group) {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 14px;
  width: 100%;
  align-items: stretch;
}

:deep(.perm-check.el-checkbox) {
  display: flex;
  align-items: stretch;
  width: 100%;
  min-width: 0;
  height: auto !important;
  min-height: 106px;
  margin-right: 0;
  margin-bottom: 0;
  white-space: normal;
}

:deep(.perm-check .el-checkbox__input) {
  flex: 0 0 auto;
  align-self: flex-start;
  margin-top: 16px;
}

:deep(.perm-check .el-checkbox__label) {
  display: flex;
  flex: 1;
  min-width: 0;
  width: auto;
  padding-left: 12px;
  white-space: normal;
}

.perm-item {
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  gap: 6px;
  width: 100%;
  height: 100%;
  min-height: 106px;
  padding: 14px 16px;
  border: 1px solid var(--border-color);
  border-radius: 16px;
  background: var(--surface-1);
  transition: border-color 0.2s ease, background-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

:deep(.perm-check:hover .perm-item) {
  border-color: var(--border-strong);
  background: var(--surface-2);
  transform: translateY(-1px);
}

:deep(.perm-check.is-checked .perm-item) {
  border-color: var(--brand-200);
  background: var(--hover-bg);
}

.perm-name {
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 600;
}

.perm-code {
  color: var(--brand-500);
  font-size: 12px;
  font-family: 'SF Mono', 'Cascadia Code', monospace;
}

.perm-desc {
  color: var(--text-muted);
  font-size: 12px;
  line-height: 1.6;
}

.empty-tip {
  min-height: 520px;
  display: flex;
  align-items: center;
  justify-content: center;
}

:deep(.el-empty__description p),
:deep(.el-checkbox__label) {
  color: var(--text-regular);
}

@media (max-width: 1280px) {
  .page-header {
    flex-direction: column;
  }

  .header-stats {
    width: 100%;
    min-width: 0;
  }
}

@media (max-width: 1120px) {
  .content-wrapper {
    grid-template-columns: 1fr;
  }

  :deep(.perm-grid.el-checkbox-group) {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .permission-manage {
    padding: 16px;
  }

  .header-stats {
    grid-template-columns: 1fr;
  }

  .panel-header,
  .panel-header-wide,
  .group-header {
    flex-direction: column;
    align-items: stretch;
  }

  .panel-header :deep(.el-button),
  .panel-header-wide :deep(.el-button) {
    width: 100%;
  }

  .group-count {
    align-self: flex-start;
  }
}
</style>
