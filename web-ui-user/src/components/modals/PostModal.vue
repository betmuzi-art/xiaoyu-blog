<script setup lang="ts">
import { reactive, ref, onMounted, computed } from 'vue';
import type { FormInstance, FormRules } from 'element-plus';
import { COLOR_OPTIONS } from '@/constants';
import { getCategories, type Category } from '@/api/content/category';
import { createMessage } from '@/api/social/message';
import { extractApiData, getErrorStatus } from '@/utils/api-helper';
import { getRecommendedIcon } from '@/utils/category-icons';
import { useSiteConfigStore } from '@/stores/siteConfig';
import { usePermission } from '@/composables/usePermission';
import { useToast } from '@/composables/useToast';
import SvgIcon from '@/components/common/SvgIcon.vue';

const emit = defineEmits(['close', 'success']);

const siteConfigStore = useSiteConfigStore();
const { hasPermission } = usePermission();
const toast = useToast();
const formRef = ref<FormInstance>();
const categories = ref<Category[]>([]);
const form = reactive({
  content: '',
  categoryId: 0,
  color: 'bg-yellow-100',
});

const isSubmitting = ref(false);

// 从系统配置读取留言最大字数
const messageMaxLength = computed(() => siteConfigStore.maxMessageLength);

const rules = reactive<FormRules>({
  content: [
    { required: true, message: '请输入留言内容', trigger: 'blur' },
    { max: messageMaxLength.value, message: `内容不能超过${messageMaxLength.value}字`, trigger: 'blur' }
  ]
});

// 加载分类列表
const loadCategories = async () => {
  try {
    const response = await getCategories();
    categories.value = extractApiData(response);
    if (categories.value && categories.value.length > 0 && categories.value[0]) {
      form.categoryId = categories.value[0].id;
    }
  } catch (e) {
    console.error('加载分类失败:', e);
  }
};

const handleSubmit = async () => {
  if (!formRef.value) return;

  if (!siteConfigStore.messageEnabled) {
    toast.warning('留言功能当前已关闭');
    emit('close');
    return;
  }

  // 前置权限检查
  if (!hasPermission('message:create')) {
    toast.warning('您的角色暂无「发布留言」权限，请联系管理员开通');
    return;
  }

  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) return;

  isSubmitting.value = true;
  try {
    await createMessage({ ...form });
    toast.success('发布成功');
    emit('success');
  } catch (e: unknown) {
    // 403 权限错误已由 request.ts 拦截器显示了具体提示，不再重复
    const status = getErrorStatus(e);
    if (status === 403) {
      emit('close');
    } else if (status !== undefined) {
      // 其他 HTTP 错误，request.ts 已处理，不重复提示
    } else {
      toast.error('发布失败，请重试');
    }
  } finally {
    isSubmitting.value = false;
  }
};

onMounted(loadCategories);
</script>

<template>
  <el-dialog
    :model-value="true"
    @close="$emit('close')"
    title="发布新留言"
    width="600px"
    :close-on-click-modal="false"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
    >
      <el-form-item label="留言内容" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          placeholder="分享你的想法..."
          :rows="6"
          :maxlength="messageMaxLength"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="选择分类">
        <el-radio-group v-model="form.categoryId">
          <el-radio-button
            v-for="cat in categories"
            :key="cat.id"
            :label="cat.id"
          >
            <SvgIcon
              :icon-name="cat.icon || getRecommendedIcon(cat.name)"
              :size="14"
              style="vertical-align: middle; margin-right: 4px;"
            />
            {{ cat.name }}
          </el-radio-button>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="选择颜色">
        <div class="flex gap-3">
          <el-tooltip
            v-for="opt in COLOR_OPTIONS"
            :key="opt.value"
            :content="opt.name"
            placement="top"
          >
            <button
              type="button"
              @click="form.color = opt.value"
              :class="[
                'w-10 h-10 rounded-full border-2 transition-all hover:scale-110',
                form.color === opt.value ? 'border-gray-900 ring-2 ring-gray-200' : 'border-transparent',
                opt.value
              ]"
            ></button>
          </el-tooltip>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="$emit('close')">取消</el-button>
      <el-button
        type="primary"
        @click="handleSubmit"
        :disabled="!siteConfigStore.messageEnabled"
        :loading="isSubmitting"
      >
        {{ isSubmitting ? '发布中...' : '发布' }}
      </el-button>
    </template>
  </el-dialog>
</template>
