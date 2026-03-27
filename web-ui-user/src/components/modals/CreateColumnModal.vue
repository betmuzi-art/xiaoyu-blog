<script setup lang="ts">
import { ref } from 'vue';
import { X, Image as ImageIcon, Loader2 } from 'lucide-vue-next';
import ImageUpload from '@/components/common/ImageUpload.vue';
import { usePermission } from '@/composables/usePermission';
import { useToast } from '@/composables/useToast';
import { uploadFile } from '@/api/system/file';
import { createColumn } from '@/api/content/column';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

interface Props {
  modelValue?: boolean;
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void;
  (e: 'close'): void;
  (e: 'success', columnId: number): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();
const { hasPermission } = usePermission();
const toast = useToast();

// 表单数据
const formData = ref({
  name: '',
  description: '',
  cover: '',
  isPublic: true
});

// 提交中
const submitting = ref(false);

// 显示封面上传器
const showCoverUpload = ref(false);

// 封面上传器引用
const coverUploadRef = ref<any>(null);

// ==================== 方法 ====================

// 上传封面
const handleUploadCover = () => {
  showCoverUpload.value = true;
};

// 处理封面上传
const handleCoverUpload = async (file: File) => {
  try {
    // 设置上传状态
    coverUploadRef.value?.setUploading(true);
    
    // 创建 FormData
    const formDataObj = new FormData();
    formDataObj.append('file', file);
    formDataObj.append('type', 'column');
    
    // 调用上传接口
    const res = await uploadFile(formDataObj);
    const url = extractApiData(res);
    
    // 设置图片 URL
    coverUploadRef.value?.setImageUrl(url);
    formData.value.cover = url;
    
    toast.success('封面上传成功');
    
    // 延迟关闭弹窗
    setTimeout(() => {
      showCoverUpload.value = false;
    }, 500);
    
  } catch (error: unknown) {
    console.error('封面上传失败:', error);
    coverUploadRef.value?.setError(resolveErrorMessage(error, '上传失败'));
    toast.error(resolveErrorMessage(error, '封面上传失败'));
  } finally {
    coverUploadRef.value?.setUploading(false);
  }
};

// 移除封面
const handleRemoveCover = () => {
  formData.value.cover = '';
};

// 关闭弹窗
const handleClose = () => {
  emit('close');
  emit('update:modelValue', false);
};

// 重置表单
const resetForm = () => {
  formData.value = {
    name: '',
    description: '',
    cover: '',
    isPublic: true
  };
};

// 提交表单
const handleSubmit = async () => {
  // 权限预检查
  if (!hasPermission('column:create')) {
    toast.warning('您的角色暂无创建专栏权限');
    return;
  }
  
  // 验证必填项
  if (!formData.value.name.trim()) {
    toast.warning('请输入专栏名称');
    return;
  }
  if (!formData.value.description.trim()) {
    toast.warning('请输入专栏简介');
    return;
  }
  
  submitting.value = true;
  
  try {
    const response = await createColumn({
      name: formData.value.name.trim(),
      description: formData.value.description.trim(),
      cover: formData.value.cover || undefined,
      isPublic: formData.value.isPublic
    });
    const columnId = extractApiData(response);

    toast.success('创建专栏成功');

    resetForm();
    handleClose();
    emit('success', columnId);
    
  } catch (error: unknown) {
    console.error('创建专栏失败:', error);
    toast.error(resolveErrorMessage(error, '创建失败，请重试'));
  } finally {
    submitting.value = false;
  }
};
</script>

<template>
  <transition name="modal-fade">
    <div v-if="modelValue" class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
      <div class="bg-white dark:bg-slate-800 rounded-2xl shadow-2xl w-full max-w-2xl max-h-[90vh] overflow-hidden flex flex-col">
        <!-- 头部 -->
        <div class="flex items-center justify-between px-6 py-4 border-b border-gray-200 dark:border-slate-700">
          <h2 class="text-xl font-bold text-gray-900 dark:text-white">新增专栏</h2>
          <button
            @click="handleClose"
            class="w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 dark:hover:bg-slate-700 text-gray-500 dark:text-slate-400 transition-colors"
          >
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- 表单内容 -->
        <div class="flex-1 overflow-y-auto p-6">
          <div class="space-y-5">
            <!-- 专栏名称 -->
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                <span class="text-red-500">*</span> 专栏名称
              </label>
              <input
                v-model="formData.name"
                type="text"
                placeholder="请输入专栏名称"
                maxlength="50"
                class="w-full px-4 py-2.5 bg-white dark:bg-slate-900 border border-gray-300 dark:border-slate-600 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-purple-500 dark:focus:ring-purple-400 transition-all"
              />
              <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">{{ formData.name.length }}/50</p>
            </div>

            <!-- 专栏简介 -->
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                <span class="text-red-500">*</span> 专栏简介
              </label>
              <textarea
                v-model="formData.description"
                placeholder="请输入专栏简介，介绍专栏的主题和内容方向"
                rows="4"
                maxlength="200"
                class="w-full px-4 py-2.5 bg-white dark:bg-slate-900 border border-gray-300 dark:border-slate-600 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-purple-500 dark:focus:ring-purple-400 transition-all resize-none"
              ></textarea>
              <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">{{ formData.description.length }}/200</p>
            </div>

            <!-- 专栏封面 -->
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                专栏封面
              </label>
              
              <!-- 已有封面预览 -->
              <div v-if="formData.cover" class="relative inline-block mb-2">
                <img 
                  :src="formData.cover" 
                  alt="封面预览" 
                  class="w-full max-w-md h-48 object-cover rounded-lg border-2 border-gray-200 dark:border-slate-600"
                />
                <button
                  @click="handleRemoveCover"
                  class="absolute top-2 right-2 w-8 h-8 flex items-center justify-center bg-red-500 hover:bg-red-600 text-white rounded-full shadow-lg transition-colors"
                >
                  <X class="w-4 h-4" />
                </button>
              </div>
              
              <!-- 上传按钮 -->
              <button
                v-if="!formData.cover"
                @click="handleUploadCover"
                type="button"
                class="flex items-center gap-2 px-4 py-2 bg-purple-50 dark:bg-purple-900/30 text-purple-600 dark:text-purple-400 rounded-lg hover:bg-purple-100 dark:hover:bg-purple-900/50 transition-colors"
              >
                <ImageIcon class="w-4 h-4" />
                选择封面
              </button>
              
              <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">建议尺寸：800x400，支持 JPG、PNG 格式，最大 5MB</p>
              
              <!-- 封面上传器弹窗 -->
              <transition name="modal-fade">
                <div
                  v-if="showCoverUpload"
                  class="fixed inset-0 z-[60] flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm"
                  @click.self="showCoverUpload = false"
                >
                  <div class="bg-white dark:bg-slate-800 rounded-2xl shadow-2xl p-6 max-w-md w-full">
                    <div class="flex items-center justify-between mb-4">
                      <h3 class="text-lg font-bold text-gray-900 dark:text-white">上传封面</h3>
                      <button
                        @click="showCoverUpload = false"
                        class="w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 dark:hover:bg-slate-700 text-gray-500 dark:text-slate-400 transition-colors"
                      >
                        <X class="w-5 h-5" />
                      </button>
                    </div>
                    
                    <ImageUpload
                      ref="coverUploadRef"
                      upload-type="column"
                      :max-size="5 * 1024 * 1024"
                      accept="image/jpeg,image/png,image/jpg"
                      @upload="handleCoverUpload"
                    />
                  </div>
                </div>
              </transition>
            </div>

            <!-- 是否公开 -->
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                可见性
              </label>
              <div class="flex gap-4">
                <label class="flex items-center gap-2 cursor-pointer">
                  <input
                    v-model="formData.isPublic"
                    type="radio"
                    :value="true"
                    class="w-4 h-4 text-purple-600 focus:ring-purple-500"
                  />
                  <span class="text-sm text-gray-700 dark:text-slate-300">公开</span>
                </label>
                <label class="flex items-center gap-2 cursor-pointer">
                  <input
                    v-model="formData.isPublic"
                    type="radio"
                    :value="false"
                    class="w-4 h-4 text-purple-600 focus:ring-purple-500"
                  />
                  <span class="text-sm text-gray-700 dark:text-slate-300">私密</span>
                </label>
              </div>
              <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">
                公开专栏所有人可见，私密专栏仅自己可见
              </p>
            </div>
          </div>
        </div>

        <!-- 底部按钮 -->
        <div class="flex items-center justify-end gap-3 px-6 py-4 border-t border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-900/50">
          <button
            @click="handleClose"
            :disabled="submitting"
            class="px-6 py-2.5 bg-white dark:bg-slate-700 border border-gray-300 dark:border-slate-600 text-gray-700 dark:text-slate-300 rounded-lg hover:bg-gray-50 dark:hover:bg-slate-600 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          >
            取消
          </button>
          <button
            @click="handleSubmit"
            :disabled="submitting"
            class="flex items-center gap-2 px-6 py-2.5 bg-gradient-to-r from-purple-600 to-pink-600 hover:from-purple-700 hover:to-pink-700 disabled:from-gray-400 disabled:to-gray-500 text-white font-medium rounded-lg shadow-lg hover:shadow-xl transition-all disabled:cursor-not-allowed"
          >
            <Loader2 v-if="submitting" class="w-4 h-4 animate-spin" />
            <span>{{ submitting ? '创建中...' : '创建专栏' }}</span>
          </button>
        </div>
      </div>
    </div>
  </transition>
</template>

<style scoped>
.modal-fade-enter-active,
.modal-fade-leave-active {
  transition: opacity 0.3s ease;
}

.modal-fade-enter-from,
.modal-fade-leave-to {
  opacity: 0;
}

.modal-fade-enter-active .bg-white,
.modal-fade-leave-active .bg-white {
  transition: transform 0.3s ease;
}

.modal-fade-enter-from .bg-white {
  transform: scale(0.95);
}

.modal-fade-leave-to .bg-white {
  transform: scale(0.95);
}
</style>
