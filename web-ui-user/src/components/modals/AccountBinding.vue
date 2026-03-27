<script setup lang="ts">
import { reactive, ref, onMounted, onUnmounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { Link, Unlink } from 'lucide-vue-next';
import { bindEmail, getAuthorizeUrl, getBindList, sendEmailCode, unbind } from '@/api/auth/oauth';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

interface BindItem {
  providerType: string;
  providerNickname: string;
  providerAvatarUrl: string;
  bound: boolean;
  bindTime: string;
}

const providerConfig: Record<string, { label: string; color: string; bgColor: string; darkBgColor: string; icon: string }> = {
  qq: {
    label: 'QQ',
    color: 'text-blue-500',
    bgColor: 'bg-blue-50',
    darkBgColor: 'dark:bg-blue-900/20',
    icon: '🐧',
  },
  wechat: {
    label: '微信',
    color: 'text-green-500',
    bgColor: 'bg-green-50',
    darkBgColor: 'dark:bg-green-900/20',
    icon: '💬',
  },
  email: {
    label: '邮箱',
    color: 'text-amber-500',
    bgColor: 'bg-amber-50',
    darkBgColor: 'dark:bg-amber-900/20',
    icon: '📧',
  },
  wechat_mp: {
    label: '微信公众号',
    color: 'text-green-600',
    bgColor: 'bg-emerald-50',
    darkBgColor: 'dark:bg-emerald-900/20',
    icon: '📱',
  },
};

const bindList = ref<BindItem[]>([]);
const loading = ref(false);
const unbinding = ref<string | null>(null);
const emailDialogVisible = ref(false);
const emailBinding = ref(false);
const emailSendingCode = ref(false);
const emailCountdown = ref(0);
const emailFormRef = ref<FormInstance>();
const emailForm = reactive({
  email: '',
  code: '',
});
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
let emailCountdownTimer: ReturnType<typeof setInterval> | null = null;

const emailRules = reactive<FormRules>({
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    {
      validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
        if (value && !emailPattern.test(value)) {
          callback(new Error('请输入正确的邮箱格式'));
          return;
        }
        callback();
      },
      trigger: 'blur',
    },
  ],
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为6位数字', trigger: 'blur' },
  ],
});

const fetchBindList = async () => {
  loading.value = true;
  try {
    const response = await getBindList();
    bindList.value = extractApiData(response);
  } catch (err: unknown) {
    ElMessage.error(resolveErrorMessage(err, '获取绑定信息失败'));
  } finally {
    loading.value = false;
  }
};

const getConfig = (providerType: string) => {
  const normalizedType = providerType.toLowerCase();
  return providerConfig[normalizedType] || {
    label: providerType,
    color: 'text-gray-500',
    bgColor: 'bg-gray-50',
    darkBgColor: 'dark:bg-gray-900/20',
    icon: '🔗',
  };
};

const formatBindTime = (time: string) => {
  if (!time) return '';
  const date = new Date(time);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
};

const stopEmailCountdown = () => {
  if (emailCountdownTimer) {
    clearInterval(emailCountdownTimer);
    emailCountdownTimer = null;
  }
};

const startEmailCountdown = () => {
  stopEmailCountdown();
  emailCountdown.value = 60;
  emailCountdownTimer = setInterval(() => {
    emailCountdown.value--;
    if (emailCountdown.value <= 0) {
      emailCountdown.value = 0;
      stopEmailCountdown();
    }
  }, 1000);
};

const resetEmailDialog = () => {
  emailForm.email = '';
  emailForm.code = '';
  emailBinding.value = false;
  emailSendingCode.value = false;
  emailCountdown.value = 0;
  emailFormRef.value?.clearValidate();
  stopEmailCountdown();
};

const closeEmailDialog = () => {
  emailDialogVisible.value = false;
  resetEmailDialog();
};

const handleSendEmailCode = async () => {
  try {
    await emailFormRef.value?.validateField('email');
  } catch {
    return;
  }

  emailSendingCode.value = true;
  try {
    await sendEmailCode(emailForm.email);
    ElMessage.success('验证码已发送，请查收邮箱');
    startEmailCountdown();
  } catch (err: unknown) {
    ElMessage.error(resolveErrorMessage(err, '发送验证码失败'));
  } finally {
    emailSendingCode.value = false;
  }
};

const handleConfirmEmailBind = async () => {
  if (!emailFormRef.value) {
    return;
  }

  await emailFormRef.value.validate(async (valid) => {
    if (!valid) {
      return;
    }

    emailBinding.value = true;
    try {
      await bindEmail(emailForm.email, emailForm.code);
      ElMessage.success('邮箱绑定成功');
      closeEmailDialog();
      await fetchBindList();
    } catch (err: unknown) {
      ElMessage.error(resolveErrorMessage(err, '邮箱绑定失败'));
    } finally {
      emailBinding.value = false;
    }
  });
};

const handleBind = async (providerType: string) => {
  try {
    const provider = providerType.toLowerCase();
    if (provider === 'email') {
      emailDialogVisible.value = true;
      return;
    }

    const response = await getAuthorizeUrl(provider, true);
    const data = extractApiData(response);
    window.location.href = data.authorizeUrl;
  } catch (err: unknown) {
    const msg = resolveErrorMessage(err, '获取授权链接失败');
    if (msg.includes('已关联') || msg.includes('已绑定')) {
      ElMessage.error('该第三方账号已被其他用户绑定');
    } else {
      ElMessage.error(msg);
    }
  }
};

const handleUnbind = async (item: BindItem) => {
  const config = getConfig(item.providerType);
  try {
    await ElMessageBox.confirm(
      `确定要解绑${config.label}账号「${item.providerNickname || config.label}」吗？解绑后将无法使用该账号登录。`,
      '确认解绑',
      {
        confirmButtonText: '确定解绑',
        cancelButtonText: '取消',
        type: 'warning',
      }
    );
  } catch {
    return;
  }

  unbinding.value = item.providerType;
  try {
    const provider = item.providerType.toLowerCase();
    await unbind(provider);
    ElMessage.success(`已成功解绑${config.label}账号`);
    await fetchBindList();
  } catch (err: unknown) {
    const msg = resolveErrorMessage(err, '解绑失败');
    if (msg.includes('唯一') || msg.includes('最后') || msg.includes('至少')) {
      ElMessage.warning('这是您唯一的登录方式，请先设置密码或绑定其他账号后再解绑');
    } else {
      ElMessage.error(msg);
    }
  } finally {
    unbinding.value = null;
  }
};

onMounted(() => {
  fetchBindList();
});

onUnmounted(() => {
  stopEmailCountdown();
});
</script>

<template>
  <div class="account-binding">
    <div class="flex items-center gap-2 mb-4">
      <Link class="w-5 h-5 text-indigo-500" />
      <h3 class="text-lg font-bold text-gray-900 dark:text-white">第三方账号绑定</h3>
    </div>

    <div v-if="loading" class="space-y-3">
      <div v-for="i in 4" :key="i" class="animate-pulse flex items-center gap-4 p-4 bg-gray-50 dark:bg-slate-700/50 rounded-xl">
        <div class="w-10 h-10 bg-gray-200 dark:bg-slate-600 rounded-full"></div>
        <div class="flex-1">
          <div class="h-4 bg-gray-200 dark:bg-slate-600 rounded w-24 mb-2"></div>
          <div class="h-3 bg-gray-200 dark:bg-slate-600 rounded w-16"></div>
        </div>
        <div class="h-8 bg-gray-200 dark:bg-slate-600 rounded w-16"></div>
      </div>
    </div>

    <div v-else class="space-y-3">
      <div
        v-for="item in bindList"
        :key="item.providerType"
        class="flex items-center gap-4 p-4 rounded-xl border transition-all duration-200"
        :class="item.bound
          ? 'bg-white dark:bg-slate-800 border-gray-200 dark:border-slate-700'
          : 'bg-gray-50 dark:bg-slate-800/50 border-dashed border-gray-300 dark:border-slate-600'"
      >
        <div
          class="w-10 h-10 rounded-full flex items-center justify-center text-xl flex-shrink-0"
          :class="[getConfig(item.providerType).bgColor, getConfig(item.providerType).darkBgColor]"
        >
          {{ getConfig(item.providerType).icon }}
        </div>

        <div class="flex-1 min-w-0">
          <div class="flex items-center gap-2">
            <span class="font-semibold text-gray-900 dark:text-white text-sm">
              {{ getConfig(item.providerType).label }}
            </span>
            <span
              v-if="item.bound"
              class="px-1.5 py-0.5 text-xs rounded-full bg-green-100 dark:bg-green-900/30 text-green-600 dark:text-green-400"
            >
              已绑定
            </span>
            <span
              v-else
              class="px-1.5 py-0.5 text-xs rounded-full bg-gray-100 dark:bg-slate-700 text-gray-500 dark:text-slate-400"
            >
              未绑定
            </span>
          </div>
          <p v-if="item.bound && item.providerNickname" class="text-xs text-gray-500 dark:text-slate-400 mt-0.5 truncate">
            {{ item.providerNickname }}
            <span v-if="item.bindTime" class="ml-2">· {{ formatBindTime(item.bindTime) }} 绑定</span>
          </p>
        </div>

        <el-button
          v-if="item.bound"
          size="small"
          type="danger"
          plain
          :loading="unbinding === item.providerType"
          @click="handleUnbind(item)"
        >
          <template #icon><Unlink class="w-3.5 h-3.5" /></template>
          解绑
        </el-button>
        <el-button
          v-else
          size="small"
          type="primary"
          plain
          @click="handleBind(item.providerType)"
        >
          <template #icon><Link class="w-3.5 h-3.5" /></template>
          绑定
        </el-button>
      </div>

      <div v-if="bindList.length === 0 && !loading" class="text-center py-8 text-gray-400 dark:text-slate-500">
        暂无绑定信息
      </div>
    </div>

    <el-dialog
      v-model="emailDialogVisible"
      title="绑定邮箱"
      width="420px"
      destroy-on-close
      @closed="resetEmailDialog"
    >
      <el-form
        ref="emailFormRef"
        :model="emailForm"
        :rules="emailRules"
        label-position="top"
        @submit.prevent="handleConfirmEmailBind"
      >
        <el-form-item label="邮箱地址" prop="email">
          <el-input
            v-model="emailForm.email"
            placeholder="请输入要绑定的邮箱地址"
            clearable
          />
        </el-form-item>

        <el-form-item label="验证码" prop="code">
          <div class="code-container">
            <el-input
              v-model="emailForm.code"
              placeholder="请输入6位验证码"
              maxlength="6"
              clearable
              class="code-input"
            />
            <el-button
              :disabled="emailCountdown > 0 || emailSendingCode"
              :loading="emailSendingCode"
              @click="handleSendEmailCode"
            >
              {{ emailCountdown > 0 ? `${emailCountdown}秒后重试` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="closeEmailDialog">取消</el-button>
          <el-button type="primary" :loading="emailBinding" @click="handleConfirmEmailBind">
            {{ emailBinding ? '绑定中...' : '确认绑定' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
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
</style>
