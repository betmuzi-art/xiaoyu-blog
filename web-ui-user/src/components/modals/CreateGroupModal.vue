<template>
  <BaseModal
    :show="show"
    title=""
    @close="handleClose"
  >
    <div class="p-6">
      <!-- 头部 -->
      <div class="text-center mb-6">
        <div class="w-20 h-20 bg-gradient-to-br from-indigo-500 to-purple-500 rounded-2xl flex items-center justify-center mx-auto mb-4 text-white text-3xl font-bold shadow-lg">
          {{ formData.name.charAt(0).toUpperCase() || '?' }}
        </div>
        <h2 class="text-2xl font-bold text-gray-900 dark:text-white mb-2">创建群组</h2>
        <p class="text-sm text-gray-500 dark:text-slate-400">创建一个新的群组，邀请好友一起交流</p>
      </div>

      <!-- 表单 -->
      <el-form
        ref="formRef"
        :model="formData"
        :rules="rules"
        @submit.prevent="handleSubmit"
        label-position="top"
        size="large"
      >
        <el-form-item label="群组名称" prop="name">
          <el-input
            v-model="formData.name"
            placeholder="给你的群组起个响亮的名字"
            maxlength="50"
            show-word-limit
            clearable
            @input="updatePreview"
          >
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="群组描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            placeholder="介绍一下这个群组的用途和特色..."
            :rows="4"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>

        <!-- 提示信息 -->
        <el-alert
          type="info"
          :closable="false"
          class="mb-6"
        >
          <template #title>
            <div class="text-sm">
              <p class="font-medium mb-2">温馨提示</p>
              <ul class="space-y-1 text-xs text-gray-600 dark:text-slate-400">
                <li>• 创建后你将成为群主，拥有最高管理权限</li>
                <li>• 可以随时邀请好友加入群组</li>
                <li>• 群组名称和描述可以在创建后修改</li>
              </ul>
            </div>
          </template>
        </el-alert>

        <!-- 按钮 -->
        <el-form-item>
          <div class="flex gap-3 w-full">
            <el-button
              @click="handleClose"
              :disabled="loading"
              size="large"
              class="flex-1"
            >
              取消
            </el-button>
            <el-button
              type="primary"
              native-type="submit"
              :loading="loading"
              :disabled="!formData.name.trim()"
              size="large"
              class="flex-1"
            >
              {{ loading ? '创建中...' : '创建群组' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </BaseModal>
</template>

<script setup lang="ts">
import { ref, watch, reactive } from 'vue';
import { User } from '@element-plus/icons-vue';
import type { FormInstance, FormRules } from 'element-plus';
import BaseModal from './BaseModal.vue';
import { createGroup } from '@/api/chat/group';
import { useToast } from '@/composables/useToast';
import { usePermission } from '@/composables/usePermission';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

const props = defineProps<{
  show: boolean;
}>();

const emit = defineEmits<{
  close: [];
  success: [groupId: number];
}>();

const toast = useToast();
const { hasPermission } = usePermission();
const formRef = ref<FormInstance>();

const formData = reactive({
  name: '',
  description: ''
});

const loading = ref(false);

const rules = reactive<FormRules>({
  name: [
    { required: true, message: '请输入群组名称', trigger: 'blur' },
    { min: 2, max: 50, message: '群组名称长度在 2 到 50 个字符', trigger: 'blur' }
  ],
  description: [
    { max: 200, message: '群组描述最多 200 个字符', trigger: 'blur' }
  ]
});

// 更新预览（用于触发头像预览更新）
const updatePreview = () => {
  // 触发响应式更新
};

// 重置表单
const resetForm = () => {
  formData.name = '';
  formData.description = '';
  formRef.value?.clearValidate();
};

// 关闭模态框
const handleClose = () => {
  if (!loading.value) {
    emit('close');
  }
};

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return;

  if (!hasPermission('group:create')) {
    toast.warning('您的角色暂无创建群组权限');
    return;
  }

  await formRef.value.validate(async (valid) => {
    if (!valid) return;

    loading.value = true;

    try {
      const response = await createGroup({
        name: formData.name.trim(),
        description: formData.description.trim() || undefined
      });
      
      const groupId = extractApiData(response);

      toast.success('群组创建成功');
      emit('success', groupId);
      emit('close');
      resetForm();
    } catch (error: unknown) {
      toast.error(resolveErrorMessage(error, '创建群组失败'));
    } finally {
      loading.value = false;
    }
  });
};

// 监听模态框显示状态
watch(() => props.show, (newVal) => {
  if (!newVal) {
    resetForm();
  }
});
</script>

<style scoped>
:deep(.el-form-item__label) {
  font-weight: 600;
  color: #374151;
}

.dark :deep(.el-form-item__label) {
  color: #e5e7eb;
}

:deep(.el-input__wrapper) {
  box-shadow: 0 0 0 1px #e5e7eb inset;
}

:deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #f43f5e inset;
}

:deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px #f43f5e inset, 0 0 0 4px rgba(244, 63, 94, 0.1);
}

:deep(.el-textarea__inner) {
  box-shadow: 0 0 0 1px #e5e7eb inset;
}

:deep(.el-textarea__inner:hover) {
  box-shadow: 0 0 0 1px #f43f5e inset;
}

:deep(.el-textarea__inner:focus) {
  box-shadow: 0 0 0 1px #f43f5e inset, 0 0 0 4px rgba(244, 63, 94, 0.1);
}
</style>
