<script setup lang="ts">
import { ref, reactive } from 'vue';
import { ElMessage } from 'element-plus';
import { Lock } from '@element-plus/icons-vue';
import { changePassword } from '@/api/user/user';
import type { ChangePasswordData } from '@/api/user/user';

const props = defineProps<{
  visible: boolean;
}>();

const emit = defineEmits<{
  'update:visible': [value: boolean];
  'success': [];
}>();

const formRef = ref();
const loading = ref(false);

const formData = reactive<ChangePasswordData & { confirmPassword: string }>({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
});

const validateConfirmPassword = (rule: any, value: string, callback: any) => {
  if (value === '') {
    callback(new Error('请再次输入新密码'));
  } else if (value !== formData.newPassword) {
    callback(new Error('两次输入的密码不一致'));
  } else {
    callback();
  }
};

const rules = {
  oldPassword: [
    { required: true, message: '请输入旧密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ]
};

const handleClose = () => {
  emit('update:visible', false);
  resetForm();
};

const resetForm = () => {
  formData.oldPassword = '';
  formData.newPassword = '';
  formData.confirmPassword = '';
  formRef.value?.clearValidate();
};

const handleSubmit = async () => {
  try {
    await formRef.value?.validate();
    
    loading.value = true;
    const response = await changePassword({
      oldPassword: formData.oldPassword,
      newPassword: formData.newPassword
    });

    if (response.code === 200) {
      ElMessage.success('密码修改成功，请重新登录');
      emit('success');
      handleClose();
    } else {
      ElMessage.error(response.msg || '修改密码失败');
    }
  } catch (error: unknown) {
    if (error !== false) { // 表单验证失败时不显示错误
      console.error('修改密码失败:', error);
      ElMessage.error('修改密码失败');
    }
  } finally {
    loading.value = false;
  }
};
</script>

<template>
  <el-dialog
    :model-value="visible"
    title="修改密码"
    width="450px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="90px"
      @submit.prevent="handleSubmit"
    >
      <el-form-item label="旧密码" prop="oldPassword">
        <el-input
          v-model="formData.oldPassword"
          type="password"
          :prefix-icon="Lock"
          placeholder="请输入旧密码"
          show-password
          clearable
        />
      </el-form-item>

      <el-form-item label="新密码" prop="newPassword">
        <el-input
          v-model="formData.newPassword"
          type="password"
          :prefix-icon="Lock"
          placeholder="请输入新密码（至少6位）"
          show-password
          clearable
        />
      </el-form-item>

      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input
          v-model="formData.confirmPassword"
          type="password"
          :prefix-icon="Lock"
          placeholder="请再次输入新密码"
          show-password
          clearable
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">
        确认修改
      </el-button>
    </template>
  </el-dialog>
</template>
