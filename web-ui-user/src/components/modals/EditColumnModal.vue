<script setup lang="ts">
import { ref, watch } from 'vue';
import { X, Image as ImageIcon, Loader2 } from 'lucide-vue-next';
import ImageUpload from '@/components/common/ImageUpload.vue';
import { useToast } from '@/composables/useToast';
import { uploadFile } from '@/api/system/file';
import { updateColumn, type PersonalColumnVO } from '@/api/content/column';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

interface Props {
  modelValue?: boolean;
  column?: PersonalColumnVO | null;
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void;
  (e: 'close'): void;
  (e: 'success'): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();
const toast = useToast();

const formData = ref({
  name: '',
  description: '',
  cover: '',
  isPublic: true
});

const submitting = ref(false);
const showCoverUpload = ref(false);
const coverUploadRef = ref<any>(null);

// 监听弹窗打开，填充表单数据
watch(() => props.modelValue, (val) => {
  if (val && props.column) {
    formData.value = {
      name: props.column.name || '',
      description: props.column.description || '',
      cover: props.column.cover || '',
      isPublic: props.column.isPublic !== false
    };
  }
});

const handleCoverUpload = async (file: File) => {
  try {
    coverUploadRef.value?.setUploading(true);
    const formDataObj = new FormData();
    formDataObj.append('file', file);
    formDataObj.append('type', 'column');
    const res = await uploadFile(formDataObj);
    const url = extractApiData(res);
    coverUploadRef.value?.setImageUrl(url);
    formData.value.cover = url;
    toast.success('封面上传成功');
    setTimeout(() => { showCoverUpload.value = false; }, 500);
  } catch (error: unknown) {
    coverUploadRef.value?.setError(resolveErrorMessage(error, '上传失败'));
    toast.error(resolveErrorMessage(error, '封面上传失败'));
  } finally {
    coverUploadRef.value?.setUploading(false);
  }
};

const handleRemoveCover = () => { formData.value.cover = ''; };

const handleClose = () => {
  emit('close');
  emit('update:modelValue', false);
};

const handleSubmit = async () => {
  if (!formData.value.name.trim()) { toast.warning('请输入专栏名称'); return; }
  if (!formData.value.description.trim()) { toast.warning('请输入专栏简介'); return; }
  if (!props.column) return;

  submitting.value = true;
  try {
    await updateColumn(props.column.id, {
      name: formData.value.name,
      description: formData.value.description,
      cover: formData.value.cover || undefined,
      isPublic: formData.value.isPublic
    });
    toast.success('专栏更新成功');
    handleClose();
    emit('success');
  } catch (error: unknown) {
    // request.ts 已统一处理错误提示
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
          <h2 class="text-xl font-bold text-gray-900 dark:text-white">编辑专栏</h2>
          <button @click="handleClose" class="w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 dark:hover:bg-slate-700 text-gray-500 dark:text-slate-400 transition-colors">
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- 表单 -->
        <div class="flex-1 overflow-y-auto p-6 space-y-5">
          <!-- 专栏名称 -->
          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2"><span class="text-red-500">*</span> 专栏名称</label>
            <input v-model="formData.name" type="text" placeholder="请输入专栏名称" maxlength="50"
              class="w-full px-4 py-2.5 bg-white dark:bg-slate-900 border border-gray-300 dark:border-slate-600 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-rose-500/40 transition-all" />
            <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">{{ formData.name.length }}/50</p>
          </div>

          <!-- 专栏简介 -->
          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2"><span class="text-red-500">*</span> 专栏简介</label>
            <textarea v-model="formData.description" placeholder="请输入专栏简介" rows="4" maxlength="200"
              class="w-full px-4 py-2.5 bg-white dark:bg-slate-900 border border-gray-300 dark:border-slate-600 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-rose-500/40 transition-all resize-none"></textarea>
            <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">{{ formData.description.length }}/200</p>
          </div>

          <!-- 封面 -->
          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">专栏封面</label>
            <div v-if="formData.cover" class="relative inline-block mb-2">
              <img :src="formData.cover" alt="封面预览" class="w-full max-w-md h-48 object-cover rounded-lg border-2 border-gray-200 dark:border-slate-600" />
              <button @click="handleRemoveCover" class="absolute top-2 right-2 w-8 h-8 flex items-center justify-center bg-red-500 hover:bg-red-600 text-white rounded-full shadow-lg transition-colors">
                <X class="w-4 h-4" />
              </button>
            </div>
            <button v-if="!formData.cover" @click="showCoverUpload = true" type="button"
              class="flex items-center gap-2 px-4 py-2 bg-rose-50 dark:bg-rose-900/30 text-rose-600 dark:text-rose-400 rounded-lg hover:bg-rose-100 dark:hover:bg-rose-900/50 transition-colors">
              <ImageIcon class="w-4 h-4" /> 选择封面
            </button>
            <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">建议尺寸：800x400，支持 JPG、PNG 格式</p>

            <!-- 封面上传弹窗 -->
            <transition name="modal-fade">
              <div v-if="showCoverUpload" class="fixed inset-0 z-[60] flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm" @click.self="showCoverUpload = false">
                <div class="bg-white dark:bg-slate-800 rounded-2xl shadow-2xl p-6 max-w-md w-full">
                  <div class="flex items-center justify-between mb-4">
                    <h3 class="text-lg font-bold text-gray-900 dark:text-white">上传封面</h3>
                    <button @click="showCoverUpload = false" class="w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 dark:hover:bg-slate-700 text-gray-500 dark:text-slate-400 transition-colors">
                      <X class="w-5 h-5" />
                    </button>
                  </div>
                  <ImageUpload ref="coverUploadRef" upload-type="column" :max-size="5 * 1024 * 1024" accept="image/jpeg,image/png,image/jpg" @upload="handleCoverUpload" />
                </div>
              </div>
            </transition>
          </div>

          <!-- 可见性 -->
          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">可见性</label>
            <div class="flex gap-4">
              <label class="flex items-center gap-2 cursor-pointer">
                <input v-model="formData.isPublic" type="radio" :value="true" class="w-4 h-4 text-rose-600 focus:ring-rose-500" />
                <span class="text-sm text-gray-700 dark:text-slate-300">公开</span>
              </label>
              <label class="flex items-center gap-2 cursor-pointer">
                <input v-model="formData.isPublic" type="radio" :value="false" class="w-4 h-4 text-rose-600 focus:ring-rose-500" />
                <span class="text-sm text-gray-700 dark:text-slate-300">私密</span>
              </label>
            </div>
          </div>
        </div>

        <!-- 底部按钮 -->
        <div class="flex items-center justify-end gap-3 px-6 py-4 border-t border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-900/50">
          <button @click="handleClose" :disabled="submitting"
            class="px-6 py-2.5 bg-white dark:bg-slate-700 border border-gray-300 dark:border-slate-600 text-gray-700 dark:text-slate-300 rounded-lg hover:bg-gray-50 dark:hover:bg-slate-600 transition-colors disabled:opacity-50">
            取消
          </button>
          <button @click="handleSubmit" :disabled="submitting"
            class="flex items-center gap-2 px-6 py-2.5 bg-gradient-to-r from-rose-500 to-pink-500 hover:from-rose-600 hover:to-pink-600 disabled:from-gray-400 disabled:to-gray-500 text-white font-medium rounded-lg shadow-lg transition-all disabled:cursor-not-allowed">
            <Loader2 v-if="submitting" class="w-4 h-4 animate-spin" />
            <span>{{ submitting ? '保存中...' : '保存修改' }}</span>
          </button>
        </div>
      </div>
    </div>
  </transition>
</template>

<style scoped>
.modal-fade-enter-active, .modal-fade-leave-active { transition: opacity 0.3s ease; }
.modal-fade-enter-from, .modal-fade-leave-to { opacity: 0; }
</style>
