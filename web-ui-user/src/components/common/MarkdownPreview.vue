<script setup lang="ts">
import { computed, ref } from 'vue';
import VMdEditor from '@kangc/v-md-editor';
import { setupMdEditor } from '@/utils/md-editor-setup';

// 标记编辑器是否初始化完成
const editorReady = ref(false);

// 懒加载初始化 v-md-editor（等待完成后再渲染）
setupMdEditor().then(() => {
  editorReady.value = true;
});

interface Props {
  content: string;
  showToc?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  showToc: false
});

const previewContent = computed(() => props.content || '');
</script>

<template>
  <div class="markdown-preview-wrapper">
    <!-- 等待编辑器初始化完成 -->
    <div v-if="!editorReady" class="py-4 text-center">
      <span class="text-sm text-gray-400 dark:text-slate-500">内容加载中...</span>
    </div>
    <!-- 使用 v-md-editor 的预览模式 -->
    <v-md-editor
      v-else
      :model-value="previewContent"
      mode="preview"
      :default-show-toc="showToc"
    />
  </div>
</template>

<style scoped>
.markdown-preview-wrapper {
  width: 100%;
}

/* 深色模式适配 */
:deep(.v-md-editor-preview) {
  background-color: transparent;
  padding: 0;
}

.dark :deep(.v-md-editor-preview) {
  color: rgb(226 232 240);
}

/* 标题样式 */
:deep(.v-md-editor-preview h1),
:deep(.v-md-editor-preview h2),
:deep(.v-md-editor-preview h3),
:deep(.v-md-editor-preview h4),
:deep(.v-md-editor-preview h5),
:deep(.v-md-editor-preview h6) {
  margin-top: 1.5em;
  margin-bottom: 0.5em;
  font-weight: 600;
}

.dark :deep(.v-md-editor-preview h1),
.dark :deep(.v-md-editor-preview h2),
.dark :deep(.v-md-editor-preview h3),
.dark :deep(.v-md-editor-preview h4),
.dark :deep(.v-md-editor-preview h5),
.dark :deep(.v-md-editor-preview h6) {
  color: rgb(241 245 249);
}

/* 代码块样式 */
:deep(.v-md-editor-preview pre) {
  border-radius: 0.5rem;
  margin: 1em 0;
}

.dark :deep(.v-md-editor-preview pre) {
  background-color: rgb(30 41 59);
}

/* 行内代码样式 */
:deep(.v-md-editor-preview code) {
  padding: 0.2em 0.4em;
  border-radius: 0.25rem;
  background-color: rgb(243 244 246);
  color: rgb(239 68 68);
}

.dark :deep(.v-md-editor-preview code) {
  background-color: rgb(51 65 85);
  color: rgb(252 165 165);
}

/* 引用样式 */
:deep(.v-md-editor-preview blockquote) {
  border-left: 4px solid rgb(99 102 241);
  padding-left: 1em;
  margin: 1em 0;
  color: rgb(107 114 128);
}

.dark :deep(.v-md-editor-preview blockquote) {
  border-left-color: rgb(129 140 248);
  color: rgb(156 163 175);
}

/* 表格样式 */
:deep(.v-md-editor-preview table) {
  border-collapse: collapse;
  width: 100%;
  margin: 1em 0;
}

:deep(.v-md-editor-preview table th),
:deep(.v-md-editor-preview table td) {
  border: 1px solid rgb(229 231 235);
  padding: 0.5em 1em;
}

.dark :deep(.v-md-editor-preview table th),
.dark :deep(.v-md-editor-preview table td) {
  border-color: rgb(71 85 105);
}

:deep(.v-md-editor-preview table th) {
  background-color: rgb(249 250 251);
  font-weight: 600;
}

.dark :deep(.v-md-editor-preview table th) {
  background-color: rgb(30 41 59);
}

/* 链接样式 */
:deep(.v-md-editor-preview a) {
  color: rgb(99 102 241);
  text-decoration: none;
}

:deep(.v-md-editor-preview a:hover) {
  text-decoration: underline;
}

.dark :deep(.v-md-editor-preview a) {
  color: rgb(129 140 248);
}

/* 图片样式 */
:deep(.v-md-editor-preview img) {
  max-width: 100%;
  border-radius: 0.5rem;
  margin: 1em 0;
}

/* 列表样式 */
:deep(.v-md-editor-preview ul),
:deep(.v-md-editor-preview ol) {
  padding-left: 2em;
  margin: 1em 0;
}

/* 分割线样式 */
:deep(.v-md-editor-preview hr) {
  border: none;
  border-top: 2px solid rgb(229 231 235);
  margin: 2em 0;
}

.dark :deep(.v-md-editor-preview hr) {
  border-top-color: rgb(71 85 105);
}

/* Todo List 样式 */
:deep(.v-md-editor-preview .v-md-todo-list) {
  list-style: none;
  padding-left: 0;
}

:deep(.v-md-editor-preview .v-md-todo-list input[type="checkbox"]) {
  margin-right: 0.5em;
}
</style>
