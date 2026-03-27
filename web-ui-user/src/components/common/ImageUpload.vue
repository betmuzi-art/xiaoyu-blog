<template>
  <div class="image-upload">
    <input 
      ref="fileInputRef" 
      type="file" 
      accept="image/*" 
      @change="handleFileChange"
      style="display: none"
    />
    
    <div 
      class="upload-area"
      :class="{ 'is-uploading': isUploading, 'has-error': !!errorMessage }"
      @click="triggerFileInput"
    >
      <!-- 已上传的图片 -->
      <div v-if="imageUrl && !isUploading" class="image-preview">
        <img :src="imageUrl" :alt="alt" />
        <div class="image-overlay">
          <div class="overlay-actions">
            <button 
              v-if="showDelete" 
              type="button"
              class="action-btn delete-btn" 
              @click.stop="handleDelete"
            >
              <Trash2 :size="20" />
            </button>
            <button 
              type="button"
              class="action-btn change-btn"
            >
              <Upload :size="20" />
              <span>更换</span>
            </button>
          </div>
        </div>
      </div>
      
      <!-- 上传中 -->
      <div v-else-if="isUploading" class="uploading-state">
        <div class="spinner"></div>
        <p>上传中...</p>
      </div>
      
      <!-- 未上传 -->
      <div v-else class="empty-state">
        <ImagePlus :size="48" />
        <p class="upload-text">{{ placeholder }}</p>
        <p class="upload-hint">{{ hint }}</p>
      </div>
      
      <!-- 错误提示 -->
      <div v-if="errorMessage" class="error-message">
        {{ errorMessage }}
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue';
import { Trash2, Upload, ImagePlus } from 'lucide-vue-next';
import { usePermission } from '@/composables/usePermission';
import { useToast } from '@/composables/useToast';
import { validateImageFile } from '@/api/system/file';

interface Props {
  modelValue?: string;
  maxSize?: number; // 最大文件大小（字节）
  placeholder?: string;
  hint?: string;
  alt?: string;
  showDelete?: boolean;
  skipPermissionCheck?: boolean; // 跳过权限检查（如头像上传等场景）
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  maxSize: 2 * 1024 * 1024, // 默认2MB
  placeholder: '点击上传图片',
  hint: '支持 JPG、PNG、GIF、WebP 格式',
  alt: '上传的图片',
  showDelete: true,
  skipPermissionCheck: false
});

const emit = defineEmits<{
  'update:modelValue': [value: string];
  'upload': [file: File];
  'delete': [];
}>();

const { hasPermission } = usePermission();
const toast = useToast();

const fileInputRef = ref<HTMLInputElement>();
const imageUrl = ref(props.modelValue);
const isUploading = ref(false);
const errorMessage = ref('');

// 监听外部值变化
watch(() => props.modelValue, (newValue) => {
  imageUrl.value = newValue;
});

/**
 * 触发文件选择
 */
const triggerFileInput = () => {
  if (isUploading.value) return;
  if (!props.skipPermissionCheck && !hasPermission('file:upload')) {
    toast.warning('您的角色暂无文件上传权限');
    return;
  }
  fileInputRef.value?.click();
};

/**
 * 处理文件选择
 */
const handleFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement;
  const file = target.files?.[0];
  
  if (!file) return;
  
  // 清空错误信息
  errorMessage.value = '';
  
  // 验证文件
  const error = validateImageFile(file, props.maxSize);
  if (error) {
    errorMessage.value = error;
    toast.error(error);
    return;
  }
  
  // 触发上传事件
  emit('upload', file);
  
  // 清空input，允许重复选择同一文件
  target.value = '';
};

/**
 * 处理删除
 */
const handleDelete = () => {
  imageUrl.value = '';
  emit('update:modelValue', '');
  emit('delete');
};

/**
 * 设置上传状态
 */
const setUploading = (uploading: boolean) => {
  isUploading.value = uploading;
};

/**
 * 设置图片URL
 */
const setImageUrl = (url: string) => {
  imageUrl.value = url;
  emit('update:modelValue', url);
};

/**
 * 设置错误信息
 */
const setError = (message: string) => {
  errorMessage.value = message;
};

// 暴露方法给父组件
defineExpose({
  setUploading,
  setImageUrl,
  setError
});
</script>

<style scoped>
.image-upload {
  width: 100%;
}

.upload-area {
  position: relative;
  width: 100%;
  min-height: 200px;
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  overflow: hidden;
}

.upload-area:hover {
  border-color: #409eff;
}

.upload-area.is-uploading {
  cursor: not-allowed;
  opacity: 0.6;
}

.upload-area.has-error {
  border-color: #f56c6c;
}

/* 图片预览 */
.image-preview {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 200px;
}

.image-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.image-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
}

.image-preview:hover .image-overlay {
  opacity: 1;
}

.overlay-actions {
  display: flex;
  gap: 12px;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.action-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.2);
}

.delete-btn {
  color: #f56c6c;
}

.change-btn {
  color: #409eff;
}

/* 上传中状态 */
.uploading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  color: #909399;
}

.spinner {
  width: 40px;
  height: 40px;
  border: 4px solid #f0f0f0;
  border-top-color: #409eff;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 12px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* 空状态 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  color: #909399;
}

.upload-text {
  margin: 12px 0 4px;
  font-size: 16px;
  font-weight: 500;
  color: #606266;
}

.upload-hint {
  margin: 0;
  font-size: 12px;
  color: #909399;
}

/* 错误提示 */
.error-message {
  position: absolute;
  bottom: 8px;
  left: 50%;
  transform: translateX(-50%);
  padding: 6px 12px;
  background: #f56c6c;
  color: white;
  font-size: 12px;
  border-radius: 4px;
  white-space: nowrap;
}

/* 暗黑模式 */
.dark .upload-area {
  border-color: #4c4d4f;
  background: #1a1a1a;
}

.dark .upload-area:hover {
  border-color: #409eff;
}

.dark .upload-text {
  color: #a8abb2;
}

.dark .upload-hint {
  color: #6c6e72;
}
</style>
