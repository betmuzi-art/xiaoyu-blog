<script setup lang="ts">
import { ref, reactive, watch, computed } from 'vue';
import { ElMessage } from 'element-plus';
import { User, Upload, Delete } from '@element-plus/icons-vue';
import { updateUserInfo, uploadAvatar, deleteAvatar } from '@/api/user/user';
import type { UpdateUserData } from '@/api/user/user';
import { useUserStore } from '@/stores/user';
import type { UploadProps } from 'element-plus';
import { extractApiData, isApiSuccess } from '@/utils/api-helper';
import type { ApiResponse } from '@/types';
import { getAvatarUrl } from '@/utils/file-helper';
import { compressImageToFile } from '@/utils/image-compressor';

const props = defineProps<{
  visible: boolean;
}>();

const emit = defineEmits<{
  'update:visible': [value: boolean];
  'success': [];
}>();

const userStore = useUserStore();
const formRef = ref();
const loading = ref(false);
const uploadingAvatar = ref(false);

const formData = reactive({
  nickname: '',
  color: '',
  avatarUrl: '',
  signature: ''
});

// 可选的头像颜色
const avatarColors = [
  { label: '蓝色', value: 'bg-blue-500', color: '#3b82f6' },
  { label: '绿色', value: 'bg-green-500', color: '#22c55e' },
  { label: '紫色', value: 'bg-purple-500', color: '#a855f7' },
  { label: '靛蓝', value: 'bg-indigo-500', color: '#f43f5e' },
  { label: '粉色', value: 'bg-pink-500', color: '#ec4899' },
  { label: '黄色', value: 'bg-yellow-500', color: '#eab308' },
  { label: '红色', value: 'bg-red-500', color: '#ef4444' },
  { label: '青色', value: 'bg-cyan-500', color: '#06b6d4' },
  { label: '橙色', value: 'bg-orange-500', color: '#f97316' },
  { label: '玫瑰', value: 'bg-rose-500', color: '#f43f5e' }
];

const rules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度在 2 到 20 个字符', trigger: 'blur' }
  ],
  color: [
    { required: true, message: '请选择头像颜色', trigger: 'change' }
  ]
};

// 计算头像URL
const avatarImageUrl = computed(() => {
  return getAvatarUrl(formData.avatarUrl);
});

// 监听对话框打开，初始化表单数据
watch(() => props.visible, (newVal) => {
  if (newVal && userStore.userInfo) {
    formData.nickname = userStore.userInfo.nickname;
    formData.color = userStore.userInfo.color;
    formData.avatarUrl = userStore.userInfo.avatarUrl || '';
    formData.signature = userStore.userInfo.signature || '';
  }
});

const handleClose = () => {
  emit('update:visible', false);
  formRef.value?.clearValidate();
};

// 处理文件上传前的验证
const beforeAvatarUpload: UploadProps['beforeUpload'] = (rawFile) => {
  if (!rawFile.type.startsWith('image/')) {
    ElMessage.error('只能上传图片文件！');
    return false;
  }
  if (rawFile.size / 1024 / 1024 > 2) {
    ElMessage.error('图片大小不能超过 2MB！');
    return false;
  }
  return true;
};

// 处理文件选择
const handleAvatarChange = async (file: any) => {
  try {
    uploadingAvatar.value = true;
    
    // 压缩图片
    ElMessage.info('正在压缩图片...');
    const compressedFile = await compressImageToFile(file.raw, {
      maxWidth: 400,      // 头像最大宽度400px
      maxHeight: 400,     // 头像最大高度400px
      quality: 0.85,      // 压缩质量85%
      maxSizeMB: 0.2      // 最大200KB
    });

    const response = await uploadAvatar(compressedFile);
    
    if (isApiSuccess(response)) {
      const data = extractApiData(response);
      formData.avatarUrl = data.url;
      
      // 立即更新本地用户信息
      if (userStore.userInfo) {
        userStore.updateUserInfo({ avatarUrl: data.url });
      }
      
      ElMessage.success('头像上传成功');
    } else {
      const apiResponse = response as ApiResponse<any>;
      ElMessage.error(apiResponse.msg || '上传失败');
    }
  } catch (error) {
    console.error('上传头像失败:', error);
    ElMessage.error('上传失败');
  } finally {
    uploadingAvatar.value = false;
  }
};

// 删除头像
const handleDeleteAvatar = async () => {
  try {
    const response = await deleteAvatar();
    if (isApiSuccess(response)) {
      formData.avatarUrl = '';
      
      // 立即更新本地用户信息
      if (userStore.userInfo) {
        userStore.updateUserInfo({ avatarUrl: undefined });
      }
      
      ElMessage.success('头像已删除');
    } else {
      const apiResponse = response as ApiResponse<any>;
      ElMessage.error(apiResponse.msg || '删除失败');
    }
  } catch (error) {
    console.error('删除头像失败:', error);
    ElMessage.error('删除失败');
  }
};

const handleSubmit = async () => {
  try {
    await formRef.value?.validate();
    
    loading.value = true;
    const response = await updateUserInfo({
      nickname: formData.nickname,
      avatarColor: formData.color,
      signature: formData.signature
    });

    if (isApiSuccess(response)) {
      const data = extractApiData(response);
      ElMessage.success('资料更新成功');
      
      // 更新本地用户信息
      if (userStore.userInfo) {
        userStore.updateUserInfo({
          nickname: data.nickname,
          color: data.color,
          avatarColor: data.color,
          avatarUrl: data.avatarUrl || formData.avatarUrl,
          signature: data.signature || formData.signature
        });
      }
      
      emit('success');
      handleClose();
    } else {
      const apiResponse = response as ApiResponse<any>;
      ElMessage.error(apiResponse.msg || '更新资料失败');
    }
  } catch (error: unknown) {
    if (error !== false) {
      console.error('更新资料失败:', error);
      ElMessage.error('更新资料失败');
    }
  } finally {
    loading.value = false;
  }
};
</script>

<template>
  <el-dialog
    :model-value="visible"
    title="编辑资料"
    width="500px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="90px"
      @submit.prevent="handleSubmit"
    >
      <!-- 头像上传 -->
      <el-form-item label="头像">
        <div class="flex items-center gap-4">
          <div class="relative">
            <el-avatar 
              v-if="formData.avatarUrl" 
              :size="80" 
              :src="avatarImageUrl"
              class="border-2 border-gray-200"
            />
            <el-avatar 
              v-else
              :size="80" 
              :class="formData.color"
            >
              <span class="text-2xl font-bold text-white">
                {{ formData.nickname ? formData.nickname.charAt(0) : 'A' }}
              </span>
            </el-avatar>
            
            <!-- 删除按钮 -->
            <el-button
              v-if="formData.avatarUrl"
              :icon="Delete"
              circle
              size="small"
              type="danger"
              class="absolute -top-2 -right-2"
              @click="handleDeleteAvatar"
            />
          </div>
          
          <div class="flex flex-col gap-2">
            <el-upload
              :show-file-list="false"
              :before-upload="beforeAvatarUpload"
              :on-change="handleAvatarChange"
              :auto-upload="false"
              accept="image/*"
            >
              <el-button :icon="Upload" :loading="uploadingAvatar">
                {{ formData.avatarUrl ? '更换头像' : '上传头像' }}
              </el-button>
            </el-upload>
            <span class="text-xs text-gray-500">支持 JPG、PNG 格式，自动压缩至200KB以内</span>
          </div>
        </div>
      </el-form-item>

      <el-form-item label="昵称" prop="nickname">
        <el-input
          v-model="formData.nickname"
          :prefix-icon="User"
          placeholder="请输入昵称"
          clearable
          maxlength="20"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="个性签名">
        <el-input
          v-model="formData.signature"
          type="textarea"
          :rows="2"
          placeholder="写一句话介绍自己..."
          maxlength="50"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="头像颜色" prop="color">
        <div class="w-full">
          <p class="text-xs text-gray-500 dark:text-slate-400 mb-2">当没有上传头像时，将显示彩色字母头像</p>
          <div class="grid grid-cols-5 gap-3">
            <div
              v-for="colorOption in avatarColors"
              :key="colorOption.value"
              class="flex flex-col items-center gap-2 cursor-pointer"
              @click="formData.color = colorOption.value"
            >
              <div
                class="w-12 h-12 rounded-full flex items-center justify-center text-white font-bold text-lg transition-all hover:scale-110"
                :class="[
                  colorOption.value,
                  formData.color === colorOption.value ? 'ring-4 ring-offset-2 ring-blue-400 dark:ring-blue-500 dark:ring-offset-slate-800' : ''
                ]"
              >
                {{ formData.nickname ? formData.nickname.charAt(0) : 'A' }}
              </div>
              <span class="text-xs text-gray-600 dark:text-slate-400">{{ colorOption.label }}</span>
            </div>
          </div>
        </div>
      </el-form-item>

      <el-form-item label="预览">
        <div class="flex items-center gap-4 p-4 bg-gray-50 dark:bg-slate-700/60 dark:backdrop-blur-sm rounded-lg w-full">
          <el-avatar 
            v-if="formData.avatarUrl"
            :size="60" 
            :src="avatarImageUrl"
          />
          <el-avatar 
            v-else
            :size="60" 
            :class="formData.color"
          >
            <span class="text-2xl font-bold text-white">
              {{ formData.nickname ? formData.nickname.charAt(0) : 'A' }}
            </span>
          </el-avatar>
          <div>
            <div class="text-lg font-bold text-gray-900 dark:text-white">{{ formData.nickname || '昵称' }}</div>
            <div class="text-sm text-gray-500 dark:text-slate-400">@{{ userStore.userInfo?.username }}</div>
            <div v-if="formData.signature" class="text-xs text-gray-400 dark:text-slate-500 mt-1">{{ formData.signature }}</div>
          </div>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">
        保存修改
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.grid {
  display: grid;
}

.grid-cols-5 {
  grid-template-columns: repeat(5, minmax(0, 1fr));
}

.gap-3 {
  gap: 0.75rem;
}
</style>
