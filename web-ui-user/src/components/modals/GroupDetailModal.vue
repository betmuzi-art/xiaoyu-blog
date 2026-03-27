<template>
  <BaseModal
    :show="show"
    :title="group?.name || '群组详情'"
    size="large"
    @close="$emit('close')"
  >
    <div v-if="loading" class="flex items-center justify-center py-16">
      <el-icon class="is-loading" :size="40" color="#f43f5e">
        <Loading />
      </el-icon>
    </div>

    <div v-else-if="group" class="p-6 space-y-6">
      <!-- 群组信息卡片 -->
      <el-card shadow="never" class="group-info-card">
        <div class="flex items-start gap-4">
          <!-- 群组头像 -->
          <div class="w-16 h-16 rounded-xl bg-gradient-to-br from-indigo-500 to-purple-500 flex items-center justify-center text-white text-2xl font-bold flex-shrink-0">
            {{ group.name.charAt(0).toUpperCase() }}
          </div>
          
          <!-- 群组信息 -->
          <div class="flex-1 min-w-0">
            <div class="flex items-start justify-between gap-3 mb-2">
              <h3 class="text-xl font-bold text-gray-900 dark:text-white truncate">
                {{ group.name }}
              </h3>
              <div class="flex items-center gap-2 flex-shrink-0">
                <el-tag :type="roleTagType(group.myRole)" size="small">
                  {{ roleText(group.myRole) }}
                </el-tag>
                <el-button
                  v-if="canEdit"
                  type="primary"
                  size="small"
                  text
                  @click="startEditGroup"
                >
                  <el-icon class="mr-1"><Edit /></el-icon>
                  编辑
                </el-button>
              </div>
            </div>
            
            <p v-if="group.description" class="text-sm text-gray-600 dark:text-slate-400 mb-3 line-clamp-2">
              {{ group.description }}
            </p>
            <p v-else class="text-sm text-gray-400 dark:text-slate-500 mb-3 italic">
              暂无群组描述
            </p>
            
            <div class="flex items-center gap-4 text-xs text-gray-500 dark:text-slate-500">
              <span class="flex items-center gap-1">
                <el-icon><User /></el-icon>
                {{ group.memberCount }} 名成员
              </span>
              <span class="flex items-center gap-1">
                <el-icon><Calendar /></el-icon>
                {{ formatDate(group.createTime) }}
              </span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 编辑群组信息表单 -->
      <el-card v-if="isEditing" shadow="never" class="edit-card">
        <template #header>
          <div class="flex items-center justify-between">
            <span class="font-semibold text-gray-900 dark:text-white">编辑群组信息</span>
            <el-button size="small" text @click="isEditing = false">取消</el-button>
          </div>
        </template>
        <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-position="top">
          <el-form-item label="群组名称" prop="name">
            <el-input v-model="editForm.name" maxlength="50" show-word-limit placeholder="请输入群组名称" />
          </el-form-item>
          <el-form-item label="群组描述" prop="description">
            <el-input v-model="editForm.description" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="介绍一下这个群组..." />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="handleSaveGroup">保存修改</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 成员列表 -->
      <div>
        <div class="flex items-center justify-between mb-4">
          <h4 class="text-base font-semibold text-gray-900 dark:text-white">
            群成员 ({{ members.length }})
          </h4>
          <div class="flex items-center gap-2">
            <!-- 搜索成员 -->
            <el-input
              v-if="members.length > 5"
              v-model="memberSearch"
              size="small"
              placeholder="搜索成员"
              clearable
              style="width: 140px"
            />
            <el-button
              v-if="canInvite"
              type="primary"
              size="small"
              @click="showInviteModal = true"
            >
              <el-icon class="mr-1"><Plus /></el-icon>
              邀请成员
            </el-button>
          </div>
        </div>

        <!-- 群主信息突出显示 -->
        <div v-if="ownerMember" class="mb-3">
          <el-card shadow="hover" class="member-card owner-card">
            <div class="flex items-center gap-3">
              <UserAvatar
                :user="{
                  nickname: ownerMember.nickname,
                  avatarUrl: ownerMember.avatarUrl,
                  color: ownerMember.avatarColor
                }"
                :size="48"
              />
              <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2">
                  <p class="font-semibold text-gray-900 dark:text-white truncate">
                    {{ ownerMember.nickname }}
                  </p>
                  <el-tag type="warning" size="small" effect="dark">群主</el-tag>
                </div>
                <p v-if="ownerMember.groupNickname" class="text-xs text-gray-500 dark:text-slate-400 mt-0.5">
                  群昵称: {{ ownerMember.groupNickname }}
                </p>
                <p class="text-xs text-gray-400 dark:text-slate-500">
                  {{ formatDate(ownerMember.joinTime) }} 创建
                </p>
              </div>
            </div>
          </el-card>
        </div>

        <!-- 其他成员列表 -->
        <div class="space-y-2 max-h-[300px] overflow-y-auto pr-1 custom-scrollbar">
          <el-card
            v-for="member in filteredMembers"
            :key="member.userId"
            shadow="hover"
            class="member-card"
          >
            <div class="flex items-center gap-3">
              <UserAvatar
                :user="{
                  nickname: member.nickname,
                  avatarUrl: member.avatarUrl,
                  color: member.avatarColor
                }"
                :size="44"
              />
              <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2">
                  <p class="font-medium text-gray-900 dark:text-white truncate">
                    {{ member.nickname }}
                  </p>
                  <el-tag v-if="member.role === 'ADMIN'" type="primary" size="small">管理员</el-tag>
                </div>
                <p v-if="member.groupNickname" class="text-xs text-gray-500 dark:text-slate-400">
                  群昵称: {{ member.groupNickname }}
                </p>
                <p class="text-xs text-gray-400 dark:text-slate-500">
                  {{ formatDate(member.joinTime) }} 加入
                </p>
              </div>
              <el-button
                v-if="canRemoveMember(member)"
                type="danger"
                size="small"
                text
                circle
                @click="handleRemoveMember(member)"
                title="移除成员"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
          </el-card>

          <div v-if="filteredMembers.length === 0 && memberSearch" class="text-center py-4">
            <p class="text-sm text-gray-400 dark:text-slate-500">未找到匹配的成员</p>
          </div>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="pt-4 border-t border-gray-200 dark:border-slate-700">
        <el-button
          v-if="group.myRole === 'OWNER'"
          type="danger"
          size="large"
          @click="handleDismiss"
          class="w-full"
        >
          <el-icon class="mr-1"><Delete /></el-icon>
          解散群组
        </el-button>
        <el-button
          v-else
          type="info"
          size="large"
          @click="handleLeave"
          class="w-full"
        >
          <el-icon class="mr-1"><SwitchButton /></el-icon>
          退出群组
        </el-button>
      </div>
    </div>

    <!-- 邀请成员模态框 -->
    <InviteGroupMemberModal
      v-if="group"
      :show="showInviteModal"
      :group-id="group.id"
      @close="showInviteModal = false"
      @success="handleInviteSuccess"
    />
  </BaseModal>
</template>

<script setup lang="ts">
import { ref, watch, computed, reactive } from 'vue';
import { Loading, User, Calendar, Plus, Close, Delete, SwitchButton, Edit } from '@element-plus/icons-vue';
import type { FormInstance, FormRules } from 'element-plus';
import BaseModal from './BaseModal.vue';
import UserAvatar from '@/components/common/UserAvatar.vue';
import InviteGroupMemberModal from './InviteGroupMemberModal.vue';
import { getGroupDetail, getGroupMembers, removeGroupMember, leaveGroup, dismissGroup, updateGroup } from '@/api/chat/group';
import type { Group, GroupMember } from '@/api/chat/group';
import { useToast } from '@/composables/useToast';
import { useConfirm } from '@/composables/useConfirm';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

const props = defineProps<{
  show: boolean;
  groupId: number;
}>();

const emit = defineEmits<{
  close: [];
  refresh: [];
}>();

const toast = useToast();
const { confirm } = useConfirm();

const loading = ref(false);
const saving = ref(false);
const group = ref<Group | null>(null);
const members = ref<GroupMember[]>([]);
const showInviteModal = ref(false);
const isEditing = ref(false);
const memberSearch = ref('');
const editFormRef = ref<FormInstance>();

const editForm = reactive({ name: '', description: '' });
const editRules = reactive<FormRules>({
  name: [
    { required: true, message: '请输入群组名称', trigger: 'blur' },
    { min: 2, max: 50, message: '群组名称长度在 2 到 50 个字符', trigger: 'blur' }
  ],
  description: [
    { max: 200, message: '群组描述最多 200 个字符', trigger: 'blur' }
  ]
});

// 是否可以编辑群组信息
const canEdit = computed(() => {
  return group.value && ['OWNER', 'ADMIN'].includes(group.value.myRole);
});

// 是否可以邀请成员
const canInvite = computed(() => {
  return group.value && ['OWNER', 'ADMIN'].includes(group.value.myRole);
});

// 群主成员
const ownerMember = computed(() => {
  return members.value.find(m => m.role === 'OWNER');
});

// 过滤后的非群主成员
const filteredMembers = computed(() => {
  const nonOwner = members.value.filter(m => m.role !== 'OWNER');
  if (!memberSearch.value) return nonOwner;
  const keyword = memberSearch.value.toLowerCase();
  return nonOwner.filter(m =>
    m.nickname.toLowerCase().includes(keyword) ||
    (m.groupNickname && m.groupNickname.toLowerCase().includes(keyword))
  );
});

// 是否可以移除成员
const canRemoveMember = (member: GroupMember) => {
  if (!group.value) return false;
  if (member.role === 'OWNER') return false;
  if (group.value.myRole === 'OWNER') return true;
  if (group.value.myRole === 'ADMIN' && member.role === 'MEMBER') return true;
  return false;
};

// 角色标签类型
const roleTagType = (role: string) => {
  const types: Record<string, any> = { OWNER: 'warning', ADMIN: 'primary', MEMBER: 'info' };
  return types[role] || 'info';
};

// 角色文本
const roleText = (role: string) => {
  const texts: Record<string, string> = { OWNER: '群主', ADMIN: '管理员', MEMBER: '成员' };
  return texts[role] || '成员';
};

// 格式化日期
const formatDate = (dateStr: string) => {
  const date = new Date(dateStr);
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' });
};

// 开始编辑群组信息
const startEditGroup = () => {
  if (group.value) {
    editForm.name = group.value.name;
    editForm.description = group.value.description || '';
    isEditing.value = true;
  }
};

// 保存群组信息
const handleSaveGroup = async () => {
  if (!editFormRef.value || !group.value) return;
  await editFormRef.value.validate(async (valid) => {
    if (!valid) return;
    saving.value = true;
    try {
      await updateGroup(group.value!.id, {
        name: editForm.name.trim(),
        description: editForm.description.trim() || undefined
      });
      toast.success('群组信息已更新');
      isEditing.value = false;
      await loadGroupInfo();
      emit('refresh');
    } catch (error: unknown) {
      toast.error(resolveErrorMessage(error, '更新失败'));
    } finally {
      saving.value = false;
    }
  });
};

// 加载群组信息
const loadGroupInfo = async () => {
  if (!props.groupId) return;
  loading.value = true;
  try {
    const [groupResponse, membersResponse] = await Promise.all([
      getGroupDetail(props.groupId),
      getGroupMembers(props.groupId)
    ]);
    group.value = extractApiData(groupResponse);
    members.value = extractApiData(membersResponse);
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '加载群组信息失败'));
    emit('close');
  } finally {
    loading.value = false;
  }
};

// 移除成员
const handleRemoveMember = async (member: GroupMember) => {
  const confirmed = await confirm({
    message: `确定要移除成员 ${member.nickname} 吗？`,
    type: 'warning'
  });
  if (!confirmed || !group.value) return;
  try {
    await removeGroupMember(group.value.id, member.userId);
    toast.success('移除成功');
    await loadGroupInfo();
    emit('refresh');
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '移除失败'));
  }
};

// 退出群组
const handleLeave = async () => {
  const confirmed = await confirm({ message: '确定要退出该群组吗？', type: 'warning' });
  if (!confirmed || !group.value) return;
  try {
    await leaveGroup(group.value.id);
    toast.success('已退出群组');
    emit('close');
    emit('refresh');
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '退出失败'));
  }
};

// 解散群组
const handleDismiss = async () => {
  const confirmed = await confirm({
    title: '解散群组',
    message: '确定要解散该群组吗？此操作不可恢复！',
    type: 'warning'
  });
  if (!confirmed || !group.value) return;
  try {
    await dismissGroup(group.value.id);
    toast.success('群组已解散');
    emit('close');
    emit('refresh');
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '解散失败'));
  }
};

// 邀请成功
const handleInviteSuccess = () => {
  loadGroupInfo();
  emit('refresh');
};

// 监听显示状态
watch(() => props.show, (newVal) => {
  if (newVal) {
    isEditing.value = false;
    memberSearch.value = '';
    loadGroupInfo();
  }
});
</script>

<style scoped>
.group-info-card {
  background: linear-gradient(135deg, #f0f9ff 0%, #fef3ff 100%);
  border: none;
}

.dark .group-info-card {
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.1) 0%, rgba(168, 85, 247, 0.1) 100%);
}

.edit-card {
  border: 1px dashed #a78bfa;
}

.member-card {
  transition: all 0.3s ease;
}

.member-card:hover {
  transform: translateY(-2px);
}

.owner-card {
  border-left: 3px solid #f59e0b;
}

.custom-scrollbar::-webkit-scrollbar {
  width: 6px;
}

.custom-scrollbar::-webkit-scrollbar-track {
  background: transparent;
}

.custom-scrollbar::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 3px;
}

.dark .custom-scrollbar::-webkit-scrollbar-thumb {
  background: #475569;
}
</style>
