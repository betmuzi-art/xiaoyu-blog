<template>
  <div class="image-upload-example">
    <h2>图片上传示例</h2>
    
    <!-- 头像上传示例 -->
    <div class="example-section">
      <h3>1. 头像上传（2MB限制）</h3>
      <ImageUpload
        ref="avatarUploadRef"
        v-model="avatarUrl"
        :max-size="2 * 1024 * 1024"
        placeholder="点击上传头像"
        hint="支持 JPG、PNG、GIF、WebP，最大 2MB"
        @upload="handleAvatarUpload"
        @delete="handleAvatarDelete"
      />
      <p v-if="avatarUrl" class="result">当前头像URL: {{ avatarUrl }}</p>
    </div>
    
    <!-- 文章图片上传示例 -->
    <div class="example-section">
      <h3>2. 文章图片上传（5MB限制）</h3>
      <ImageUpload
        ref="articleImageUploadRef"
        v-model="articleImageUrl"
        :max-size="5 * 1024 * 1024"
        placeholder="点击上传文章图片"
        hint="支持 JPG、PNG、GIF、WebP，最大 5MB"
        :show-delete="false"
        @upload="handleArticleImageUpload"
      />
      <p v-if="articleImageUrl" class="result">当前图片URL: {{ articleImageUrl }}</p>
    </div>
    
    <!-- 使用说明 -->
    <div class="example-section">
      <h3>使用说明</h3>
      <pre><code>{{ usageCode }}</code></pre>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { ElMessage } from 'element-plus';
import ImageUpload from '@/components/common/ImageUpload.vue';
import { uploadAvatar, uploadArticleImage, deleteAvatar } from '@/api/system/file';
import { resolveErrorMessage } from '@/utils/api-helper';

const avatarUploadRef = ref<InstanceType<typeof ImageUpload>>();
const articleImageUploadRef = ref<InstanceType<typeof ImageUpload>>();

const avatarUrl = ref('');
const articleImageUrl = ref('');

/**
 * 处理头像上传
 */
const handleAvatarUpload = async (file: File) => {
  const uploadRef = avatarUploadRef.value;
  if (!uploadRef) return;
  
  try {
    uploadRef.setUploading(true);
    
    const formData = new FormData();
    formData.append('file', file);
    
    const response = await uploadAvatar(formData);
    
    uploadRef.setImageUrl(response.data.url);
    ElMessage.success('头像上传成功');
  } catch (error: unknown) {
    uploadRef.setError(resolveErrorMessage(error, '上传失败'));
    ElMessage.error('头像上传失败');
  } finally {
    uploadRef.setUploading(false);
  }
};

/**
 * 处理头像删除
 */
const handleAvatarDelete = async () => {
  try {
    await deleteAvatar();
    ElMessage.success('头像已删除');
  } catch (error) {
    ElMessage.error('删除失败');
  }
};

/**
 * 处理文章图片上传
 */
const handleArticleImageUpload = async (file: File) => {
  const uploadRef = articleImageUploadRef.value;
  if (!uploadRef) return;
  
  try {
    uploadRef.setUploading(true);
    
    const formData = new FormData();
    formData.append('file', file);
    
    const response = await uploadArticleImage(formData);
    
    uploadRef.setImageUrl(response.data.url);
    ElMessage.success('图片上传成功');
  } catch (error: unknown) {
    uploadRef.setError(resolveErrorMessage(error, '上传失败'));
    ElMessage.error('图片上传失败');
  } finally {
    uploadRef.setUploading(false);
  }
};

const usageCode = `<template>
  <ImageUpload
    ref="uploadRef"
    v-model="imageUrl"
    :max-size="2 * 1024 * 1024"
    placeholder="点击上传图片"
    hint="支持 JPG、PNG、GIF、WebP，最大 2MB"
    @upload="handleUpload"
    @delete="handleDelete"
  />
</template>

<script setup lang="ts">
import { ref } from 'vue';
import ImageUpload from '@/components/common/ImageUpload.vue';
import { uploadAvatar } from '@/api/system/file';

const uploadRef = ref<InstanceType<typeof ImageUpload>>();
const imageUrl = ref('');

const handleUpload = async (file: File) => {
  const ref = uploadRef.value;
  if (!ref) return;
  
  try {
    ref.setUploading(true);
    
    const formData = new FormData();
    formData.append('file', file);
    
    const response = await uploadAvatar(formData);
    ref.setImageUrl(response.data.url);
  } catch (error) {
    ref.setError('上传失败');
  } finally {
    ref.setUploading(false);
  }
};
<\/script>`;
</script>

<style scoped>
.image-upload-example {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

h2 {
  margin-bottom: 24px;
  color: #303133;
}

.example-section {
  margin-bottom: 32px;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
}

.example-section h3 {
  margin-bottom: 16px;
  color: #606266;
  font-size: 16px;
}

.result {
  margin-top: 12px;
  padding: 8px 12px;
  background: white;
  border-radius: 4px;
  font-size: 14px;
  color: #606266;
  word-break: break-all;
}

pre {
  margin: 0;
  padding: 16px;
  background: #282c34;
  border-radius: 4px;
  overflow-x: auto;
}

code {
  color: #abb2bf;
  font-family: 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
}

/* 暗黑模式 */
.dark .example-section {
  background: #1a1a1a;
}

.dark h2,
.dark h3 {
  color: #e5e7eb;
}

.dark .result {
  background: #2a2a2a;
  color: #a8abb2;
}
</style>
