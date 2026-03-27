<script setup lang="ts">
import { ref, watch, computed } from 'vue';
import { setupMdEditor } from '@/utils/md-editor-setup';
import VMdEditor from '@kangc/v-md-editor';

// 标记编辑器是否初始化完成
const editorReady = ref(false);

// 懒加载初始化 v-md-editor（等待完成后再渲染）
setupMdEditor().then(() => {
  editorReady.value = true;
});

interface Props {
  modelValue: string;
  html?: string;
  height?: string;
  placeholder?: string;
  disabled?: boolean;
}

interface Emits {
  (e: 'update:modelValue', value: string): void;
  (e: 'update:html', value: string): void;
  (e: 'change', value: string): void;
  (e: 'save', value: string): void;
  (e: 'upload-image', event: Event, insertImage: Function, files: File[]): void;
}

const props = withDefaults(defineProps<Props>(), {
  height: '500px',
  placeholder: '请输入文章内容，支持 Markdown 语法...',
  disabled: false
});

const emit = defineEmits<Emits>();

const content = ref(props.modelValue);

// 监听外部值变化
watch(() => props.modelValue, (newVal) => {
  if (newVal !== content.value) {
    content.value = newVal;
  }
});

// 监听内容变化
watch(content, (newVal) => {
  emit('update:modelValue', newVal);
  emit('change', newVal);
});

// 计算字数
const wordCount = computed(() => {
  return content.value.replace(/\s/g, '').length;
});

// 保存事件
const handleSave = (text: string, html: string) => {
  emit('save', text);
  emit('update:html', html);
};

// 内容变化事件（包含 HTML）
const handleChange = (text: string, html: string) => {
  emit('update:html', html);
};

// 上传图片处理
const handleUploadImage = (event: Event, insertImage: (obj: { url: string; desc?: string }) => void, files: File[]) => {
  // 如果父组件提供了上传处理，使用父组件的
  if (emit) {
    emit('upload-image', event, insertImage, files);
  }
  
  // 默认处理：使用本地预览
  const file = files[0];
  if (file) {
    const reader = new FileReader();
    reader.onload = (e) => {
      const url = e.target?.result as string;
      insertImage({
        url,
        desc: file.name,
      });
    };
    reader.readAsDataURL(file);
  }
};
</script>

<template>
  <div class="markdown-editor-wrapper">
    <!-- 等待编辑器初始化完成 -->
    <div v-if="!editorReady" class="flex items-center justify-center" :style="{ height }">
      <span class="text-sm text-gray-400 dark:text-slate-500">编辑器加载中...</span>
    </div>
    <v-md-editor
      v-else
      v-model="content"
      :height="height"
      :placeholder="placeholder"
      :disabled="disabled"
      left-toolbar="undo redo clear | h bold italic strikethrough quote | ul ol table hr | link image code | emoji todo-list"
      right-toolbar="preview toc sync-scroll fullscreen"
      @save="handleSave"
      @change="handleChange"
      @upload-image="handleUploadImage"
    />
    <div class="editor-footer">
      <span class="text-xs text-gray-500 dark:text-slate-400">
        字数统计: {{ wordCount }} 字
      </span>
    </div>
  </div>
</template>

<style scoped>
.markdown-editor-wrapper {
  width: 100%;
}

.editor-footer {
  display: flex;
  justify-content: flex-end;
  padding: 0.5rem 0;
  margin-top: 0.5rem;
}

/* 深色模式适配 */
:deep(.v-md-editor) {
  border-radius: 0.5rem;
  border: 1px solid rgb(209 213 219);
}

.dark :deep(.v-md-editor) {
  border-color: rgb(71 85 105);
  background-color: rgb(15 23 42);
}

.dark :deep(.v-md-editor__toolbar) {
  background-color: rgb(30 41 59);
  border-bottom-color: rgb(71 85 105);
}

.dark :deep(.v-md-editor__toolbar-item) {
  color: rgb(203 213 225);
}

.dark :deep(.v-md-editor__toolbar-item:hover) {
  background-color: rgb(51 65 85);
}

.dark :deep(.v-md-editor-preview) {
  background-color: rgb(15 23 42);
  color: rgb(226 232 240);
}

.dark :deep(.v-md-editor__left-area),
.dark :deep(.v-md-editor__right-area) {
  background-color: rgb(15 23 42);
}

.dark :deep(.v-md-textarea-editor) {
  color: rgb(226 232 240);
}

.dark :deep(.v-md-textarea-editor pre),
.dark :deep(.v-md-textarea-editor textarea) {
  color: rgb(226 232 240);
}

/* 滚动条样式 */
:deep(.v-md-editor__left-area-title),
:deep(.v-md-editor__right-area-title) {
  font-weight: 600;
}

.dark :deep(.v-md-editor__left-area-title),
.dark :deep(.v-md-editor__right-area-title) {
  color: rgb(203 213 225);
}

:deep(.v-md-editor__toolbar-divider) {
  margin: 0 8px;
}

/* 工具栏图标样式优化 */
:deep(.v-md-editor__toolbar-item--active) {
  background-color: rgb(238 242 255);
}

.dark :deep(.v-md-editor__toolbar-item--active) {
  background-color: rgb(67 56 202);
}

/* 编辑区域样式 */
:deep(.v-md-textarea-editor textarea) {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  line-height: 1.6;
}

/* 预览区域代码块样式 */
.dark :deep(.v-md-editor-preview pre) {
  background-color: rgb(30 41 59);
}

.dark :deep(.v-md-editor-preview code) {
  background-color: rgb(51 65 85);
  color: rgb(252 165 165);
}
</style>
