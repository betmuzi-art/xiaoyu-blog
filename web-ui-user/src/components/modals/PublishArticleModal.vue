<script setup lang="ts">
import { ref, computed, onMounted, defineAsyncComponent, watch } from 'vue';
import { X, Upload, Image as ImageIcon, Loader2, Sparkles, WandSparkles } from 'lucide-vue-next';
import { ElMessage } from 'element-plus';
import AsyncComponentLoading from '@/components/common/AsyncComponentLoading.vue';
import AsyncComponentError from '@/components/common/AsyncComponentError.vue';
import AiWriteAssistant from '@/components/ai/AiWriteAssistant.vue';
import { generateContent } from '@/api/ai';

const MarkdownEditor = defineAsyncComponent({
  loader: () => import('@/components/common/MarkdownEditor.vue'),
  loadingComponent: AsyncComponentLoading,
  errorComponent: AsyncComponentError,
  delay: 200,
  timeout: 10000
});
import ArticleCategorySelector from '@/views/content/components/ArticleCategorySelector.vue';
import ImageUpload from '@/components/common/ImageUpload.vue';
import { publishArticle, getArticleDetail, type ArticlePublishDto } from '@/api/content/article';
import { getOrCreateTags, getHotTags, type TagVO } from '@/api/content/tag';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import { uploadFile } from '@/api/system/file';

interface Props {
  modelValue?: boolean;
  articleId?: number; // 编辑时传入
  articleData?: {     // 编辑时直接传入文章数据，避免重复请求
    title: string;
    cover?: string;
    summary?: string;
    categoryId?: number;
    tags?: { id: number; name: string }[];
    contentMd?: string;
    contentHtml?: string;
  };
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void;
  (e: 'close'): void;
  (e: 'success', articleId: number): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

// 表单数据
const formData = ref({
  title: '',
  cover: '',
  summary: '',
  categoryId: undefined as number | undefined,
  tags: [] as string[],
  content: '',
  contentHtml: '',
  isDraft: false
});

// 新标签输入
const newTag = ref('');

// 显示标签选择器
const showTagSelector = ref(false);

// 提交中
const submitting = ref(false);

// 封面上传中
const uploadingCover = ref(false);

// 显示封面上传器
const showCoverUpload = ref(false);

// ==================== AI 能力 ====================

// AI 生成摘要/标签中
const generatingSummary = ref(false);

// 写作助手面板显隐
const showAiAssistant = ref(false);

// 是否有可用的正文内容
const hasArticleContent = computed(() => !!formData.value.content.trim());

// 热门标签
const hotTags = ref<TagVO[]>([]);

// 预设标签（从热门标签加载）
const presetTags = computed(() => {
  return hotTags.value.map(tag => tag.name);
});

// ==================== 方法 ====================

// 加载热门标签
const loadHotTags = async () => {
  try {
    const res = await getHotTags(30);
    hotTags.value = extractApiData(res);
  } catch (error) {
    console.error('加载热门标签失败:', error);
  }
};

// 添加标签
const handleAddTag = () => {
  if (newTag.value.trim() && !formData.value.tags.includes(newTag.value.trim())) {
    formData.value.tags.push(newTag.value.trim());
    newTag.value = '';
  }
};

// 选择预设标签
const selectPresetTag = (tag: string) => {
  if (!formData.value.tags.includes(tag)) {
    formData.value.tags.push(tag);
  }
};

// 移除标签
const removeTag = (index: number) => {
  formData.value.tags.splice(index, 1);
};

// 上传封面成功
const handleCoverUploadSuccess = (url: string) => {
  formData.value.cover = url;
  showCoverUpload.value = false;
  ElMessage.success('封面上传成功');
};

// 处理封面上传
const coverUploadRef = ref<any>(null);

const handleUploadCover = () => {
  showCoverUpload.value = true;
};

const handleCoverUpload = async (file: File) => {
  try {
    // 设置上传状态
    coverUploadRef.value?.setUploading(true);
    
    // 创建 FormData
    const formDataObj = new FormData();
    formDataObj.append('file', file);
    formDataObj.append('type', 'article');
    
    // 调用上传接口
    const res = await uploadFile(formDataObj);
    const url = extractApiData(res);
    
    // 设置图片 URL
    coverUploadRef.value?.setImageUrl(url);
    formData.value.cover = url;
    
    ElMessage.success('封面上传成功');
    
    // 延迟关闭弹窗，让用户看到上传成功的图片
    setTimeout(() => {
      showCoverUpload.value = false;
    }, 500);
    
  } catch (error: unknown) {
    console.error('封面上传失败:', error);
    coverUploadRef.value?.setError(resolveErrorMessage(error, '上传失败'));
    ElMessage.error(resolveErrorMessage(error, '封面上传失败'));
  } finally {
    coverUploadRef.value?.setUploading(false);
  }
};

// 移除封面
const handleRemoveCover = () => {
  formData.value.cover = '';
};

// Markdown 编辑器图片上传
const handleMarkdownImageUpload = async (event: Event, insertImage: Function, files: File[]) => {
  const file = files[0];
  if (!file) return;
  
  // 验证文件类型
  if (!file.type.startsWith('image/')) {
    ElMessage.error('只能上传图片文件');
    return;
  }
  
  // 验证文件大小（5MB）
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 5MB');
    return;
  }
  
  try {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('type', 'article');
    
    const res = await uploadFile(formData);
    const url = extractApiData(res);
    
    // 插入图片到编辑器
    insertImage({
      url,
      desc: file.name,
    });
    
    ElMessage.success('图片上传成功');
  } catch (error: unknown) {
    console.error('图片上传失败:', error);
    ElMessage.error(resolveErrorMessage(error, '图片上传失败'));
  }
};

// 关闭弹窗
const handleClose = () => {
  showAiAssistant.value = false;
  emit('close');
  emit('update:modelValue', false);
};

// ==================== AI 方法 ====================

/** AI 生成摘要与标签，回填到表单（标签去重，不覆盖用户已填标签） */
const handleAiGenerateSummary = async () => {
  const content = formData.value.content.trim();
  if (!content) {
    ElMessage.warning('请先填写文章内容，再生成摘要');
    return;
  }

  generatingSummary.value = true;
  try {
    const res = await generateContent({
      title: formData.value.title.trim() || undefined,
      content,
      wantTags: true,
      wantKeywords: true,
    });
    const data = extractApiData(res);

    let applied = 0;

    // 摘要回填
    if (data?.summary?.trim()) {
      formData.value.summary = data.summary.trim();
      applied += 1;
    }

    // 标签追加去重，保留用户已填标签
    if (data?.tags?.length) {
      let added = 0;
      data.tags.forEach((tag) => {
        const name = tag?.trim();
        if (name && !formData.value.tags.includes(name)) {
          formData.value.tags.push(name);
          added += 1;
        }
      });
      if (added > 0) applied += 1;
    }

    if (applied === 0) {
      ElMessage.warning('AI 未返回可用内容，请调整正文后重试');
      return;
    }

    ElMessage.success('已生成摘要与标签');
  } catch (error: unknown) {
    console.error('AI 生成摘要失败:', error);
    ElMessage.error(resolveErrorMessage(error, 'AI 生成失败，请稍后重试'));
  } finally {
    generatingSummary.value = false;
  }
};

/** 应用写作助手结果到正文或标题（用户确认后才写入） */
const handleApplyAiResult = (payload: { target: 'content' | 'title'; text: string; append?: boolean }) => {
  if (payload.target === 'title') {
    formData.value.title = payload.text;
    ElMessage.success('标题已更新');
    return;
  }

  if (payload.append) {
    const base = formData.value.content.replace(/\s+$/, '');
    formData.value.content = base ? `${base}\n\n${payload.text}` : payload.text;
    ElMessage.success('已追加到正文');
    return;
  }

  formData.value.content = payload.text;
  ElMessage.success('正文已更新');
};

// 重置表单
const resetForm = () => {
  showAiAssistant.value = false;
  formData.value = {
    title: '',
    cover: '',
    summary: '',
    categoryId: undefined,
    tags: [],
    content: '',
    contentHtml: '',
    isDraft: false
  };
};

// 提交表单
const handleSubmit = async (isDraft: boolean = false) => {
  // 验证必填项
  if (!formData.value.title.trim()) {
    ElMessage.warning('请输入文章标题');
    return;
  }
  if (!formData.value.content.trim()) {
    ElMessage.warning('请输入文章内容');
    return;
  }
  if (!isDraft && !formData.value.categoryId) {
    ElMessage.warning('请选择分类');
    return;
  }
  
  submitting.value = true;
  
  try {
    // 1. 处理标签：将标签名称转换为标签ID
    let tagIds: number[] = [];
    if (formData.value.tags.length > 0) {
      const tagsRes = await getOrCreateTags(formData.value.tags);
      const tags = extractApiData(tagsRes);
      tagIds = tags.map(tag => tag.id);
    }
    
    // 2. 构建发布数据
    const publishData: ArticlePublishDto = {
      id: props.articleId,
      title: formData.value.title,
      summary: formData.value.summary || undefined,
      contentMd: formData.value.content,
      contentHtml: formData.value.contentHtml,
      cover: formData.value.cover || undefined,
      categoryId: formData.value.categoryId || undefined,
      tagIds: tagIds.length > 0 ? tagIds : undefined,
      status: isDraft ? 0 : 1 // 0-草稿, 1-发布
    };
    
    // 3. 调用发布接口
    const res = await publishArticle(publishData);
    const articleId = extractApiData(res);
    
    ElMessage.success(isDraft ? '保存草稿成功' : '发布成功');
    
    // 4. 重置表单并关闭弹窗
    resetForm();
    handleClose();
    
    // 5. 触发成功事件
    emit('success', articleId);
    
  } catch (error: unknown) {
    console.error('发布文章失败:', error);
    ElMessage.error(resolveErrorMessage(error, '发布失败，请重试'));
  } finally {
    submitting.value = false;
  }
};

// 保存草稿
const handleSaveDraft = () => {
  handleSubmit(true);
};

// 发布文章
const handlePublish = () => {
  handleSubmit(false);
};

// ==================== 生命周期 ====================
onMounted(() => {
  loadHotTags();
});

// 填充编辑表单数据
const fillFormWithArticle = (article: any) => {
  formData.value.title = article.title || '';
  formData.value.cover = article.cover || '';
  formData.value.summary = article.summary || '';
  formData.value.categoryId = article.categoryId || undefined;
  formData.value.tags = article.tags?.map((t: any) => t.name) || [];
  formData.value.content = article.contentMd || '';
  formData.value.contentHtml = article.contentHtml || '';
};

// 监听弹窗打开，编辑模式时加载文章数据
const isEditMode = computed(() => !!props.articleId);
const loadingArticle = ref(false);

watch(() => props.modelValue, async (visible) => {
  if (visible && props.articleId) {
    // 优先使用直接传入的数据
    if (props.articleData) {
      fillFormWithArticle(props.articleData);
      return;
    }
    // 否则从 API 加载
    loadingArticle.value = true;
    try {
      const res = await getArticleDetail(props.articleId);
      const article = extractApiData(res);
      fillFormWithArticle(article);
    } catch (error) {
      console.error('加载文章数据失败:', error);
      ElMessage.error('加载文章数据失败');
    } finally {
      loadingArticle.value = false;
    }
  } else if (!visible) {
    resetForm();
  }
});
</script>

<template>
  <transition name="modal-fade">
    <div v-if="modelValue" class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
      <div class="bg-white dark:bg-slate-800 rounded-2xl shadow-2xl w-full max-w-4xl max-h-[90vh] overflow-hidden flex flex-col">
        <!-- 头部 -->
        <div class="flex items-center justify-between px-6 py-4 border-b border-gray-200 dark:border-slate-700">
          <h2 class="text-xl font-bold text-gray-900 dark:text-white">{{ isEditMode ? '编辑文章' : '新增文章' }}</h2>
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
            <!-- 文章标题 -->
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                <span class="text-red-500">*</span> 文章标题
              </label>
              <input
                v-model="formData.title"
                type="text"
                placeholder="请输入文章标题"
                class="w-full px-4 py-2.5 bg-white dark:bg-slate-900 border border-gray-300 dark:border-slate-600 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 dark:focus:ring-indigo-400 transition-all"
              />
            </div>

            <!-- 文章封面 -->
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                文章封面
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
                class="flex items-center gap-2 px-4 py-2 bg-indigo-50 dark:bg-indigo-900/30 text-indigo-600 dark:text-indigo-400 rounded-lg hover:bg-indigo-100 dark:hover:bg-indigo-900/50 transition-colors"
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
                      upload-type="article"
                      :max-size="5 * 1024 * 1024"
                      accept="image/jpeg,image/png,image/jpg"
                      @upload="handleCoverUpload"
                    />
                  </div>
                </div>
              </transition>
            </div>

            <!-- 文章简介 -->
            <div>
              <div class="flex items-center justify-between gap-3 mb-2">
                <label class="block text-sm font-medium text-gray-700 dark:text-slate-300">
                  文章简介
                </label>
                <button
                  type="button"
                  @click="handleAiGenerateSummary"
                  :disabled="generatingSummary || !hasArticleContent"
                  :title="!hasArticleContent ? '请先填写文章内容' : '根据正文生成摘要与标签'"
                  class="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg bg-indigo-50 dark:bg-indigo-900/30 text-indigo-600 dark:text-indigo-400 hover:bg-indigo-100 dark:hover:bg-indigo-900/50 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  <Loader2 v-if="generatingSummary" class="w-3.5 h-3.5 animate-spin" />
                  <Sparkles v-else class="w-3.5 h-3.5" />
                  <span>{{ generatingSummary ? '生成中...' : 'AI 生成摘要与标签' }}</span>
                </button>
              </div>
              <textarea
                v-model="formData.summary"
                placeholder="请输入文章简介（可选，留空将自动截取）"
                rows="3"
                class="w-full px-4 py-2.5 bg-white dark:bg-slate-900 border border-gray-300 dark:border-slate-600 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 dark:focus:ring-indigo-400 transition-all resize-none"
              ></textarea>
              <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">
                AI 会依据当前正文生成摘要，并把推荐标签追加到「标签」中（不会覆盖你已填写的标签）。
              </p>
            </div>

            <!-- 分类 -->
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                <span class="text-red-500">*</span> 分类
              </label>
              <ArticleCategorySelector v-model="formData.categoryId" />
            </div>

            <!-- 标签 -->
            <div>
              <div class="relative">
                <label class="block text-sm font-medium text-gray-700 dark:text-slate-300 mb-2">
                  标签
                </label>
                <button
                  @click="showTagSelector = !showTagSelector"
                  type="button"
                  class="w-full px-4 py-2.5 bg-cyan-50 dark:bg-cyan-900/30 border-2 border-cyan-300 dark:border-cyan-700 text-cyan-600 dark:text-cyan-400 rounded-lg hover:bg-cyan-100 dark:hover:bg-cyan-900/50 transition-colors text-left font-medium"
                >
                  添加标签 ({{ formData.tags.length }})
                </button>
                
                <!-- 已选标签显示 -->
                <div v-if="formData.tags.length > 0" class="flex flex-wrap gap-2 mt-2">
                  <span
                    v-for="(tag, index) in formData.tags"
                    :key="index"
                    class="inline-flex items-center gap-1 px-3 py-1 bg-indigo-100 dark:bg-indigo-900/40 text-indigo-700 dark:text-indigo-300 text-sm rounded-lg"
                  >
                    {{ tag }}
                    <button @click="removeTag(index)" class="hover:text-indigo-900 dark:hover:text-indigo-100">
                      <X class="w-3 h-3" />
                    </button>
                  </span>
                </div>
                
                <!-- 标签选择器弹窗 -->
                <transition name="selector-fade">
                  <div
                    v-if="showTagSelector"
                    class="absolute top-full left-0 right-0 mt-2 bg-white dark:bg-slate-800 rounded-xl shadow-2xl border border-gray-200 dark:border-slate-700 p-4 z-50"
                  >
                    <h4 class="text-sm font-semibold text-gray-900 dark:text-white mb-3">标签</h4>
                    
                    <!-- 自定义标签输入 -->
                    <div class="mb-3">
                      <input
                        v-model="newTag"
                        type="text"
                        placeholder="请输入标签名,enter添加自定义标签"
                        @keyup.enter="handleAddTag"
                        class="w-full px-3 py-2 bg-gray-50 dark:bg-slate-900 border border-gray-300 dark:border-slate-600 rounded-lg text-sm text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-cyan-500 transition-all"
                      />
                    </div>
                    
                    <!-- 添加标签标题 -->
                    <p class="text-xs font-medium text-gray-600 dark:text-slate-400 mb-2">添加标签</p>
                    
                    <!-- 预设标签列表 -->
                    <div class="flex flex-wrap gap-2 max-h-64 overflow-y-auto">
                      <button
                        v-for="tag in presetTags"
                        :key="tag"
                        @click="selectPresetTag(tag)"
                        type="button"
                        :class="[
                          'px-3 py-1.5 rounded-lg text-sm font-medium transition-all',
                          formData.tags.includes(tag)
                            ? 'bg-indigo-500 text-white'
                            : 'bg-blue-50 dark:bg-blue-900/30 text-blue-600 dark:text-blue-400 hover:bg-blue-100 dark:hover:bg-blue-900/50'
                        ]"
                      >
                        {{ tag }}
                      </button>
                    </div>
                  </div>
                </transition>
              </div>
            </div>

            <!-- 文章内容 - Markdown 编辑器 -->
            <div>
              <div class="flex items-center justify-between gap-3 mb-2">
                <label class="block text-sm font-medium text-gray-700 dark:text-slate-300">
                  <span class="text-red-500">*</span> 文章内容
                </label>
                <button
                  type="button"
                  @click="showAiAssistant = !showAiAssistant"
                  :title="hasArticleContent ? '打开 AI 写作助手' : '请先填写一些正文内容'"
                  :class="[
                    'inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg transition-colors',
                    showAiAssistant
                      ? 'bg-indigo-500 text-white hover:bg-indigo-600'
                      : 'bg-indigo-50 dark:bg-indigo-900/30 text-indigo-600 dark:text-indigo-400 hover:bg-indigo-100 dark:hover:bg-indigo-900/50'
                  ]"
                >
                  <WandSparkles class="w-3.5 h-3.5" />
                  <span>AI 写作助手</span>
                </button>
              </div>

              <!-- AI 写作助手面板 -->
              <div v-if="showAiAssistant" class="mb-3">
                <AiWriteAssistant
                  :title="formData.title"
                  :content="formData.content"
                  @apply="handleApplyAiResult"
                  @close="showAiAssistant = false"
                />
              </div>

              <MarkdownEditor
                v-model="formData.content"
                v-model:html="formData.contentHtml"
                height="500px"
                placeholder="请输入文章内容，支持 Markdown 语法..."
                @upload-image="handleMarkdownImageUpload"
              />
              <p class="text-xs text-gray-500 dark:text-slate-400 mt-2">
                支持 Markdown 格式，可实时预览。支持代码高亮、表格、图片等丰富内容。点击工具栏的图片按钮或直接粘贴图片即可上传。
              </p>
            </div>
          </div>
        </div>

        <!-- 底部按钮 -->
        <div class="flex items-center justify-between gap-3 px-6 py-4 border-t border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-900/50">
          <button
            @click="handleSaveDraft"
            :disabled="submitting"
            class="px-6 py-2.5 bg-white dark:bg-slate-700 border border-gray-300 dark:border-slate-600 text-gray-700 dark:text-slate-300 rounded-lg hover:bg-gray-50 dark:hover:bg-slate-600 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          >
            保存草稿
          </button>
          
          <div class="flex items-center gap-3">
            <button
              @click="handleClose"
              :disabled="submitting"
              class="px-6 py-2.5 bg-white dark:bg-slate-700 border border-gray-300 dark:border-slate-600 text-gray-700 dark:text-slate-300 rounded-lg hover:bg-gray-50 dark:hover:bg-slate-600 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            >
              取消
            </button>
            <button
              @click="handlePublish"
              :disabled="submitting"
              class="flex items-center gap-2 px-6 py-2.5 bg-gradient-to-r from-indigo-600 to-purple-600 hover:from-indigo-700 hover:to-purple-700 disabled:from-gray-400 disabled:to-gray-500 text-white font-medium rounded-lg shadow-lg hover:shadow-xl transition-all disabled:cursor-not-allowed"
            >
              <Loader2 v-if="submitting" class="w-4 h-4 animate-spin" />
              <span>{{ submitting ? '发布中...' : '发布文章' }}</span>
            </button>
          </div>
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

/* 选择器弹窗动画 */
.selector-fade-enter-active,
.selector-fade-leave-active {
  transition: all 0.2s ease;
}

.selector-fade-enter-from {
  opacity: 0;
  transform: translateY(-10px);
}

.selector-fade-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}
</style>
