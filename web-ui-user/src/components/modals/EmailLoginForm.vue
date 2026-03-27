<script setup lang="ts">
import { ref, reactive, onUnmounted } from 'vue';
import { ElMessage } from 'element-plus';
import { Message, Lock } from '@element-plus/icons-vue';
import type { FormInstance, FormRules } from 'element-plus';
import { sendEmailCode, emailLogin } from '@/api/auth/oauth';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

const emit = defineEmits<{
  (e: 'login-success', data: { token: string }): void;
  (e: 'back'): void;
}>();

const formRef = ref<FormInstance>();
const form = reactive({
  email: '',
  code: '',
});
const isLoading = ref(false);
const sendingCode = ref(false);
const countdown = ref(0);
let countdownTimer: ReturnType<typeof setInterval> | null = null;

// 邮箱格式校验
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const rules = reactive<FormRules>({
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    {
      validator: (_rule: any, value: string, callback: any) => {
        if (value && !emailPattern.test(value)) {
          callback(new Error('请输入正确的邮箱格式'));
        } else {
          callback();
        }
      },
      trigger: 'blur',
    },
  ],
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为6位数字', trigger: 'blur' },
  ],
});

// 开始倒计时
const startCountdown = () => {
  countdown.value = 60;
  countdownTimer = setInterval(() => {
    countdown.value--;
    if (countdown.value <= 0) {
      clearInterval(countdownTimer!);
      countdownTimer = null;
    }
  }, 1000);
};

// 发送验证码
const handleSendCode = async () => {
  // 先校验邮箱字段
  try {
    await formRef.value?.validateField('email');
  } catch {
    return;
  }

  sendingCode.value = true;
  try {
    await sendEmailCode(form.email);
    ElMessage.success('验证码已发送，请查收邮箱');
    startCountdown();
  } catch (err: unknown) {
    ElMessage.error(resolveErrorMessage(err, '发送验证码失败，请重试'));
  } finally {
    sendingCode.value = false;
  }
};

// 提交登录
const handleSubmit = async () => {
  if (!formRef.value) return;

  await formRef.value.validate(async (valid) => {
    if (!valid) return;

    isLoading.value = true;
    try {
      const response = await emailLogin(form.email, form.code);
      const data = extractApiData(response);
      emit('login-success', data);
    } catch (err: unknown) {
      ElMessage.error(resolveErrorMessage(err, '登录失败，请重试'));
    } finally {
      isLoading.value = false;
    }
  });
};

// 清理定时器
onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer);
    countdownTimer = null;
  }
});
</script>

<template>
  <div class="email-login-form">
    <div class="text-center mb-6">
      <div class="w-16 h-16 bg-amber-100 dark:bg-amber-900/30 rounded-full flex items-center justify-center mx-auto mb-3 text-amber-500 dark:text-amber-400">
        <el-icon :size="32"><Message /></el-icon>
      </div>
      <h2 class="text-xl font-bold text-gray-900 dark:text-white">邮箱登录</h2>
      <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">输入邮箱获取验证码即可登录</p>
    </div>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      @submit.prevent="handleSubmit"
      label-position="top"
    >
      <el-form-item prop="email">
        <el-input
          v-model="form.email"
          placeholder="请输入邮箱地址"
          :prefix-icon="Message"
          size="large"
          clearable
        />
      </el-form-item>

      <el-form-item prop="code">
        <div class="code-container">
          <el-input
            v-model="form.code"
            placeholder="请输入6位验证码"
            :prefix-icon="Lock"
            size="large"
            maxlength="6"
            clearable
            class="code-input"
          />
          <el-button
            size="large"
            :disabled="countdown > 0 || sendingCode"
            :loading="sendingCode"
            @click="handleSendCode"
            class="send-code-btn"
          >
            {{ countdown > 0 ? `${countdown}秒后重试` : '发送验证码' }}
          </el-button>
        </div>
      </el-form-item>

      <el-form-item>
        <el-button
          type="primary"
          native-type="submit"
          :loading="isLoading"
          size="large"
          style="width: 100%"
        >
          {{ isLoading ? '登录中...' : '登录' }}
        </el-button>
      </el-form-item>

      <div class="text-center">
        <el-button type="text" size="small" @click="emit('back')">
          ← 返回其他登录方式
        </el-button>
      </div>
    </el-form>
  </div>
</template>

<style scoped>
.code-container {
  display: flex;
  gap: 12px;
  width: 100%;
}

.code-input {
  flex: 1;
}

.send-code-btn {
  flex-shrink: 0;
  min-width: 120px;
}
</style>
