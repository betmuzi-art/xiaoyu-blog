<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue';
import { ElMessage } from 'element-plus';
import { User, Lock, Picture, RefreshRight, Loading } from '@element-plus/icons-vue';
import type { FormInstance, FormRules } from 'element-plus';
import { useUserStore } from '@/stores/user';
import { getCaptcha } from '@/api/auth/auth';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

const emit = defineEmits(['close', 'success']);
const userStore = useUserStore();

const authMode = ref<'login' | 'register'>('login');
const formRef = ref<FormInstance>();
const form = reactive({ 
  username: '', 
  nickname: '',
  password: '', 
  captcha: '',
  captchaKey: ''
});
const isLoading = ref(false);

// 验证码相关
const captchaImage = ref('');
const captchaLoading = ref(false);

const rules = reactive<FormRules>({
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 3, max: 20, message: '账号长度在 3 到 20 个字符', trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 10, message: '昵称长度在 2 到 10 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  captcha: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 4, message: '验证码长度为4位', trigger: 'blur' }
  ]
});

// 获取验证码
const loadCaptcha = async () => {
  captchaLoading.value = true;
  try {
    const response = await getCaptcha();
    const data = extractApiData(response);
    captchaImage.value = data.captchaImage;
    form.captchaKey = data.captchaKey;
  } catch (error) {
    console.error('获取验证码失败:', error);
    ElMessage.error('获取验证码失败，请重试');
  } finally {
    captchaLoading.value = false;
  }
};

// 刷新验证码
const refreshCaptcha = () => {
  form.captcha = '';
  loadCaptcha();
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    
    isLoading.value = true;
    try {
      if (authMode.value === 'login') {
        await userStore.login(form);
        emit('success');
        emit('close');
      } else {
        await userStore.register(form);
        ElMessage.success('注册成功，请登录');
        authMode.value = 'login';
        form.nickname = '';
        form.password = '';
        form.captcha = '';
        // 切换到登录模式后加载验证码
        await loadCaptcha();
      }
    } catch (err: unknown) {
      ElMessage.error(resolveErrorMessage(err, '操作失败，请重试'));
      console.error(err);
      // 失败后刷新验证码
      refreshCaptcha();
    } finally {
      isLoading.value = false;
    }
  });
};

const switchMode = () => {
  authMode.value = authMode.value === 'login' ? 'register' : 'login';
  formRef.value?.clearValidate();
  form.captcha = '';
  
  // 切换模式时都加载验证码
  loadCaptcha();
};

// 组件挂载时加载验证码
onMounted(() => {
  loadCaptcha();
});
</script>

<template>
  <el-dialog 
    :model-value="true"
    @close="$emit('close')"
    width="400px"
    :close-on-click-modal="false"
    class="auth-dialog"
  >
    <template #header>
      <el-tabs v-model="authMode" @tab-click="switchMode">
        <el-tab-pane label="账号登录" name="login" />
        <el-tab-pane label="注册新账号" name="register" />
      </el-tabs>
    </template>

    <div class="text-center mb-6">
      <div class="w-12 h-12 bg-indigo-100 rounded-full flex items-center justify-center mx-auto mb-3 text-indigo-600">
        <el-icon :size="24"><User /></el-icon>
      </div>
      <h2 class="text-lg font-bold text-gray-900">{{ authMode === 'login' ? '欢迎回来' : '创建你的账号' }}</h2>
    </div>

    <el-form 
      ref="formRef"
      :model="form" 
      :rules="rules"
      @submit.prevent="handleSubmit"
      label-position="top"
    >
      <el-form-item v-if="authMode === 'register'" prop="nickname">
        <el-input 
          v-model="form.nickname" 
          placeholder="给自己起个昵称"
          clearable
        />
      </el-form-item>

      <el-form-item prop="username">
        <el-input 
          v-model="form.username" 
          placeholder="请输入账号"
          :prefix-icon="User"
          clearable
        />
      </el-form-item>

      <el-form-item prop="password">
        <el-input 
          v-model="form.password" 
          type="password"
          placeholder="请输入密码"
          :prefix-icon="Lock"
          show-password
        />
      </el-form-item>

      <!-- 验证码 - 登录和注册都显示 -->
      <el-form-item prop="captcha">
        <div class="captcha-container">
          <el-input 
            v-model="form.captcha" 
            placeholder="请输入验证码"
            :prefix-icon="Picture"
            maxlength="4"
            clearable
            class="captcha-input"
          />
          <div class="captcha-image-wrapper" @click="refreshCaptcha">
            <el-image 
              v-if="captchaImage"
              :src="captchaImage" 
              fit="fill"
              class="captcha-image"
              :class="{ 'loading': captchaLoading }"
            >
              <template #error>
                <div class="captcha-error">
                  <el-icon><Picture /></el-icon>
                  <span>加载失败</span>
                </div>
              </template>
            </el-image>
            <div v-else class="captcha-loading">
              <el-icon class="is-loading"><Loading /></el-icon>
            </div>
            <div class="captcha-overlay">
              <el-icon><RefreshRight /></el-icon>
              <span class="text-xs">刷新</span>
            </div>
          </div>
        </div>
      </el-form-item>

      <el-form-item>
        <el-button 
          type="primary" 
          native-type="submit"
          :loading="isLoading"
          style="width: 100%"
          size="large"
        >
          {{ isLoading ? '处理中...' : (authMode === 'login' ? '立即登录' : '立即注册') }}
        </el-button>
      </el-form-item>
    </el-form>

    <div class="text-center">
      <el-button type="text" @click="$emit('close')" size="small">
        暂不登录，先看看
      </el-button>
    </div>
  </el-dialog>
</template>

<style scoped>
.auth-dialog :deep(.el-dialog__header) {
  padding: 0;
  margin: 0;
}

.auth-dialog :deep(.el-tabs__header) {
  margin: 0;
}

.auth-dialog :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

/* 验证码容器 */
.captcha-container {
  display: flex;
  gap: 8px;
  align-items: center;
}

.captcha-input {
  flex: 1;
}

.captcha-image-wrapper {
  position: relative;
  width: 100px;
  height: 36px;
  cursor: pointer;
  border-radius: 4px;
  overflow: hidden;
  border: 1px solid #dcdfe6;
  transition: all 0.3s;
  flex-shrink: 0;
}

.captcha-image-wrapper:hover {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

.captcha-image {
  width: 100%;
  height: 100%;
  display: block;
}

.captcha-image.loading {
  opacity: 0.6;
}

.captcha-loading {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #909399;
}

.captcha-error {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #909399;
  font-size: 10px;
  gap: 2px;
}

.captcha-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s;
  gap: 2px;
  font-size: 10px;
}

.captcha-image-wrapper:hover .captcha-overlay {
  opacity: 1;
}

.captcha-overlay .el-icon {
  font-size: 16px;
}
</style>
