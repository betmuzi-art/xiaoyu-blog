<script setup lang="ts">
/**
 * AI 写作助手面板
 *
 * 入口由父组件提供，本组件负责：动作选择 -> 调用 /ai/content/assist -> 预览 -> 用户确认后应用。
 * 严禁静默覆盖用户内容：所有写入都必须经过「应用」按钮确认。
 */
import { ref, computed } from 'vue';
import {
  Check,
  Info,
  Loader2,
  PenLine,
  RotateCcw,
  Scissors,
  Expand,
  Send,
  Sparkles,
  WandSparkles,
  X,
} from 'lucide-vue-next';
import { assistWriting } from '@/api/ai';
import type { AiAssistAction, AiAssistResponse } from '@/api/ai';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import { useToast } from '@/composables/useToast';

interface Props {
  title?: string;
  content?: string;
}

const props = defineProps<Props>();

interface ApplyPayload {
  target: 'content' | 'title';
  text: string;
  /** 是否追加到正文末尾（仅 target=content 且动作为续写时使用） */
  append?: boolean;
}

interface Emits {
  (e: 'apply', payload: ApplyPayload): void;
  (e: 'close'): void;
}

const emit = defineEmits<Emits>();
const toast = useToast();

interface ActionItem {
  key: AiAssistAction;
  label: string;
  desc: string;
  icon: unknown;
  /** 该动作处理的是标题还是正文 */
  target: 'content' | 'title';
  /** 结果是否为追加而非替换 */
  append?: boolean;
}

const actions: ActionItem[] = [
  { key: 'polish', label: '润色', desc: '优化表达与语句流畅度', icon: WandSparkles, target: 'content' },
  { key: 'continue', label: '续写', desc: '基于正文继续往下写', icon: PenLine, target: 'content', append: true },
  { key: 'rewrite_title', label: '改标题', desc: '根据正文重写一个标题', icon: Sparkles, target: 'title' },
  { key: 'shorten', label: '缩写', desc: '精简内容，保留要点', icon: Scissors, target: 'content' },
  { key: 'expand', label: '扩写', desc: '补充细节，丰富篇幅', icon: Expand, target: 'content' },
];

const activeAction = ref<AiAssistAction>('polish');
const instruction = ref('');
const loading = ref(false);
/** 当前动作的原始请求上下文，用于「重新生成」 */
const lastRequest = ref<{ action: AiAssistAction; instruction?: string } | null>(null);
const result = ref<AiAssistResponse | null>(null);

const hasContent = computed(() => !!props.content?.trim());
const hasTitle = computed(() => !!props.title?.trim());

const currentAction = computed(() => actions.find(a => a.key === activeAction.value));

/** 当前动作是否可执行 */
const canRun = computed(() => {
  if (loading.value) return false;
  if (activeAction.value === 'continue') return hasContent.value;
  if (activeAction.value === 'rewrite_title') return hasContent.value || hasTitle.value;
  return hasContent.value;
});

/** 结果应用后的落位提示 */
const applyHint = computed(() => {
  if (!result.value) return '';
  if (currentAction.value?.target === 'title') return '应用后将替换当前文章标题';
  return currentAction.value?.append ? '应用后将追加到正文末尾' : '应用后将替换当前正文内容';
});

async function runAction(action: AiAssistAction) {
  activeAction.value = action;

  const item = actions.find(a => a.key === action);
  if (!item) return;

  if (!canRun.value) {
    toast.warning(item.target === 'title' ? '请先填写正文或标题' : '请先填写文章正文');
    return;
  }

  loading.value = true;
  result.value = null;
  try {
    const res = await assistWriting({
      action,
      title: props.title?.trim() || undefined,
      content: props.content?.trim() || undefined,
      instruction: instruction.value.trim() || undefined,
    });
    const data = extractApiData(res);
    if (!data?.result?.trim()) {
      toast.warning('AI 未返回内容，请调整输入后重试');
      return;
    }
    result.value = data;
    lastRequest.value = { action, instruction: instruction.value.trim() || undefined };
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, 'AI 处理失败，请稍后重试'));
  } finally {
    loading.value = false;
  }
}

/** 重新生成当前结果 */
function regenerated() {
  if (!lastRequest.value) return;
  runAction(lastRequest.value.action);
}

/** 应用结果到正文或标题 */
function applyResult(target: 'content' | 'title') {
  if (!result.value) return;
  const text = result.value.result.trim();
  if (!text) return;

  emit('apply', {
    target,
    text,
    append: target === 'content' ? !!currentAction.value?.append : false,
  });
  result.value = null;
}

function reset() {
  result.value = null;
  instruction.value = '';
  lastRequest.value = null;
}
</script>

<template>
  <div class="ai-assist-panel">
    <!-- 头部 -->
    <div class="ai-assist-header">
      <div class="ai-assist-title">
        <WandSparkles class="w-4 h-4" />
        <span>AI 写作助手</span>
      </div>
      <button type="button" class="ai-assist-close" title="关闭" @click="emit('close')">
        <X class="w-4 h-4" />
      </button>
    </div>

    <!-- 动作列表 -->
    <div class="ai-assist-actions">
      <button
        v-for="item in actions"
        :key="item.key"
        type="button"
        class="ai-assist-action"
        :class="{ 'ai-assist-action--active': activeAction === item.key }"
        :title="item.desc"
        :disabled="loading"
        @click="runAction(item.key)"
      >
        <component :is="item.icon" class="w-4 h-4" />
        <span class="ai-assist-action__label">{{ item.label }}</span>
        <span class="ai-assist-action__dest">{{ item.target === 'title' ? '标题' : '正文' }}</span>
      </button>
    </div>

    <!-- 补充要求 -->
    <div class="ai-assist-instruction">
      <input
        v-model="instruction"
        type="text"
        maxlength="200"
        placeholder="可选：补充要求，例如「更口语化一些」「面向初学者」"
        class="ai-assist-input"
        :disabled="loading"
        @keyup.enter="runAction(activeAction)"
      />
    </div>

    <!-- 加载中 -->
    <div v-if="loading" class="ai-assist-loading">
      <Loader2 class="w-4 h-4 animate-spin" />
      <span>AI 处理中，请稍候...</span>
    </div>

    <!-- 结果预览 -->
    <div v-else-if="result" class="ai-assist-result">
      <div class="ai-assist-result__head">
        <span class="ai-assist-result__label">
          <Check class="w-4 h-4" />
          {{ currentAction?.label }}结果预览
        </span>
        <span v-if="result.elapsedMs != null" class="ai-assist-result__meta">
          {{ result.model || 'AI' }} · {{ result.elapsedMs }} ms
        </span>
      </div>

      <div class="ai-assist-result__body">{{ result.result }}</div>

      <p class="ai-assist-result__hint">
        <Info class="w-3.5 h-3.5" />
        {{ applyHint }}，确认后才会写入，不会自动覆盖。
      </p>

      <div class="ai-assist-result__actions">
        <button type="button" class="ai-assist-btn ai-assist-btn--ghost" @click="reset">
          <RotateCcw class="w-4 h-4" />
          放弃
        </button>
        <button type="button" class="ai-assist-btn ai-assist-btn--ghost" :disabled="loading" @click="regenerated">
          <Send class="w-4 h-4" />
          重新生成
        </button>
        <button
          v-if="currentAction?.target === 'title'"
          type="button"
          class="ai-assist-btn ai-assist-btn--primary"
          @click="applyResult('title')"
        >
          应用到标题
        </button>
        <button
          v-else
          type="button"
          class="ai-assist-btn ai-assist-btn--primary"
          @click="applyResult('content')"
        >
          {{ currentAction?.append ? '追加到正文' : '应用到正文' }}
        </button>
      </div>
    </div>

    <!-- 空状态提示 -->
    <p v-else class="ai-assist-tip">
      选择上方动作后由 AI 生成结果，先预览再决定是否应用。
    </p>
  </div>
</template>

<style scoped>
.ai-assist-panel {
  border: 1px solid rgb(226 232 240);
  border-radius: 0.75rem;
  background: rgb(248 250 252);
  padding: 0.75rem;
}

.dark .ai-assist-panel {
  border-color: rgb(51 65 85);
  background: rgb(15 23 42 / 0.6);
}

.ai-assist-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0.625rem;
}

.ai-assist-title {
  display: inline-flex;
  align-items: center;
  gap: 0.375rem;
  font-size: 0.8125rem;
  font-weight: 600;
  color: rgb(79 70 229);
}

.dark .ai-assist-title {
  color: rgb(165 180 252);
}

.ai-assist-close {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.5rem;
  height: 1.5rem;
  border-radius: 0.375rem;
  color: rgb(107 114 128);
  transition: background-color 0.15s ease, color 0.15s ease;
}

.ai-assist-close:hover {
  background: rgb(226 232 240);
  color: rgb(31 41 55);
}

.dark .ai-assist-close:hover {
  background: rgb(51 65 85);
  color: rgb(226 232 240);
}

.ai-assist-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.375rem;
}

.ai-assist-action {
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.375rem 0.625rem;
  border-radius: 0.5rem;
  border: 1px solid rgb(226 232 240);
  background: #fff;
  font-size: 0.75rem;
  font-weight: 500;
  color: rgb(71 85 105);
  transition: all 0.15s ease;
}

.ai-assist-action:hover:not(:disabled) {
  border-color: rgb(165 180 252);
  color: rgb(79 70 229);
  background: rgb(238 242 255);
}

.ai-assist-action--active {
  border-color: rgb(129 140 248);
  background: rgb(238 242 255);
  color: rgb(79 70 229);
}

.ai-assist-action:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.dark .ai-assist-action {
  border-color: rgb(51 65 85);
  background: rgb(30 41 59);
  color: rgb(203 213 225);
}

.dark .ai-assist-action--active {
  border-color: rgb(99 102 241);
  background: rgb(49 46 129 / 0.4);
  color: rgb(165 180 252);
}

.ai-assist-action__label {
  font-weight: 600;
}

.ai-assist-action__dest {
  font-size: 0.625rem;
  opacity: 0.7;
}

.ai-assist-instruction {
  margin-top: 0.5rem;
}

.ai-assist-input {
  width: 100%;
  padding: 0.5rem 0.625rem;
  border-radius: 0.5rem;
  border: 1px solid rgb(226 232 240);
  background: #fff;
  font-size: 0.75rem;
  color: rgb(17 24 39);
  outline: none;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.ai-assist-input:focus {
  border-color: rgb(129 140 248);
  box-shadow: 0 0 0 2px rgb(199 210 254 / 0.6);
}

.dark .ai-assist-input {
  border-color: rgb(51 65 85);
  background: rgb(15 23 42);
  color: rgb(241 245 249);
}

.ai-assist-loading {
  display: flex;
  align-items: center;
  gap: 0.375rem;
  margin-top: 0.625rem;
  font-size: 0.75rem;
  color: rgb(79 70 229);
}

.dark .ai-assist-loading {
  color: rgb(165 180 252);
}

.ai-assist-result {
  margin-top: 0.625rem;
  border-radius: 0.5rem;
  border: 1px solid rgb(199 210 254);
  background: #fff;
  padding: 0.625rem;
}

.dark .ai-assist-result {
  border-color: rgb(67 56 202);
  background: rgb(15 23 42);
}

.ai-assist-result__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  margin-bottom: 0.375rem;
}

.ai-assist-result__label {
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  font-size: 0.75rem;
  font-weight: 600;
  color: rgb(22 163 74);
}

.ai-assist-result__meta {
  font-size: 0.6875rem;
  color: rgb(148 163 184);
}

.ai-assist-result__body {
  max-height: 13rem;
  overflow-y: auto;
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 0.8125rem;
  line-height: 1.65;
  color: rgb(31 41 55);
  padding: 0.5rem;
  border-radius: 0.375rem;
  background: rgb(248 250 252);
}

.dark .ai-assist-result__body {
  color: rgb(226 232 240);
  background: rgb(30 41 59);
}

.ai-assist-result__hint {
  display: flex;
  align-items: center;
  gap: 0.25rem;
  margin-top: 0.375rem;
  font-size: 0.6875rem;
  color: rgb(100 116 139);
}

.dark .ai-assist-result__hint {
  color: rgb(148 163 184);
}

.ai-assist-result__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 0.375rem;
  margin-top: 0.5rem;
}

.ai-assist-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.375rem 0.75rem;
  border-radius: 0.5rem;
  font-size: 0.75rem;
  font-weight: 600;
  transition: all 0.15s ease;
}

.ai-assist-btn--ghost {
  border: 1px solid rgb(226 232 240);
  background: #fff;
  color: rgb(71 85 105);
}

.ai-assist-btn--ghost:hover {
  background: rgb(248 250 252);
  color: rgb(31 41 55);
}

.dark .ai-assist-btn--ghost {
  border-color: rgb(51 65 85);
  background: rgb(30 41 59);
  color: rgb(203 213 225);
}

.ai-assist-btn--primary {
  border: 1px solid transparent;
  background: linear-gradient(135deg, rgb(99 102 241), rgb(139 92 246));
  color: #fff;
  box-shadow: 0 6px 16px -8px rgb(79 70 229 / 0.7);
}

.ai-assist-btn--primary:hover {
  filter: brightness(1.05);
}

.ai-assist-tip {
  margin-top: 0.5rem;
  font-size: 0.6875rem;
  color: rgb(148 163 184);
}
</style>
