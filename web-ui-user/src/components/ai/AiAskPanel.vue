<script setup lang="ts">
/**
 * 站内 AI 问答悬浮入口
 *
 * 右下角悬浮按钮 + 抽屉面板，输入问题调用 /ai/rag/ask，
 * 回答用 Markdown 渲染，并列出引用文章可跳转详情。
 */
import { ref, computed, nextTick, defineAsyncComponent } from 'vue';
import { useRouter } from 'vue-router';
import {
  ArrowUp,
  BookOpen,
  ExternalLink,
  Loader2,
  MessageSquareText,
  Sparkles,
  X,
} from 'lucide-vue-next';
import AsyncComponentLoading from '@/components/common/AsyncComponentLoading.vue';
import AsyncComponentError from '@/components/common/AsyncComponentError.vue';
import { askRag } from '@/api/ai';
import type { AiRagResponse } from '@/api/ai';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import { useToast } from '@/composables/useToast';

const MarkdownPreview = defineAsyncComponent({
  loader: () => import('@/components/common/MarkdownPreview.vue'),
  loadingComponent: AsyncComponentLoading,
  errorComponent: AsyncComponentError,
  delay: 200,
  timeout: 10000,
});

interface ConversationItem {
  question: string;
  answer?: AiRagResponse;
  error?: string;
}

const router = useRouter();
const toast = useToast();

const open = ref(false);
const question = ref('');
const loading = ref(false);
const list = ref<ConversationItem[]>([]);
const bodyRef = ref<HTMLElement | null>(null);

/** 推荐问题，仅在无对话时展示 */
const suggestions = ['站点支持哪些登录方式？', '如何发布一篇文章？', '怎么配置对象存储？'];

const canAsk = computed(() => !!question.value.trim() && !loading.value);

async function scrollToBottom() {
  await nextTick();
  const el = bodyRef.value;
  if (el) el.scrollTop = el.scrollHeight;
}

function togglePanel() {
  open.value = !open.value;
  if (open.value) {
    nextTick(scrollToBottom);
  }
}

function closePanel() {
  open.value = false;
}

async function submit(text?: string) {
  const q = (text ?? question.value).trim();
  if (!q || loading.value) return;

  question.value = '';
  const item: ConversationItem = { question: q };
  list.value.push(item);
  loading.value = true;
  scrollToBottom();

  try {
    const res = await askRag({ question: q });
    item.answer = extractApiData(res);
    if (!item.answer?.answer?.trim()) {
      item.error = 'AI 未返回回答，请换个问法重试';
    }
  } catch (error: unknown) {
    item.error = resolveErrorMessage(error, 'AI 问答失败，请稍后重试');
    toast.error(item.error);
  } finally {
    loading.value = false;
    scrollToBottom();
  }
}

function useSuggestion(text: string) {
  submit(text);
}

function goArticle(articleId: number) {
  closePanel();
  router.push(`/blog/article/${articleId}`);
}

/** 检索模式文案 */
function modeLabel(mode?: string) {
  if (mode === 'vector') return '语义检索';
  if (mode === 'keyword') return '关键词检索';
  return '';
}
</script>

<template>
  <!-- 悬浮入口 -->
  <button
    v-show="!open"
    type="button"
    class="ai-ask-fab"
    title="站内 AI 问答"
    @click="togglePanel"
  >
    <Sparkles class="w-5 h-5" />
    <span class="ai-ask-fab__label">问 AI</span>
  </button>

  <!-- 遮罩（移动端） -->
  <div v-if="open" class="ai-ask-backdrop" @click="closePanel"></div>

  <!-- 抽屉面板 -->
  <transition name="ai-ask-slide">
    <section v-if="open" class="ai-ask-panel" role="dialog" aria-label="站内 AI 问答">
      <!-- 头部 -->
      <header class="ai-ask-header">
        <div class="ai-ask-header__title">
          <Sparkles class="w-4 h-4" />
          <span>站内 AI 问答</span>
        </div>
        <button type="button" class="ai-ask-icon-btn" title="关闭" @click="closePanel">
          <X class="w-4 h-4" />
        </button>
      </header>

      <!-- 对话区 -->
      <div ref="bodyRef" class="ai-ask-body">
        <!-- 空状态 -->
        <div v-if="list.length === 0" class="ai-ask-empty">
          <MessageSquareText class="w-10 h-10" />
          <p class="ai-ask-empty__title">基于站内已发布文章回答你的问题</p>
          <p class="ai-ask-empty__desc">提问后会给出来自具体文章的引用来源</p>
          <div class="ai-ask-suggestions">
            <button
              v-for="item in suggestions"
              :key="item"
              type="button"
              class="ai-ask-suggestion"
              @click="useSuggestion(item)"
            >
              {{ item }}
            </button>
          </div>
        </div>

        <!-- 问答记录 -->
        <div v-for="(item, index) in list" :key="index" class="ai-ask-turn">
          <div class="ai-ask-question">{{ item.question }}</div>

          <!-- 回答中 -->
          <div v-if="!item.answer && !item.error" class="ai-ask-loading">
            <Loader2 class="w-4 h-4 animate-spin" />
            <span>正在检索站内文章并生成回答...</span>
          </div>

          <!-- 错误 -->
          <div v-else-if="item.error" class="ai-ask-error">{{ item.error }}</div>

          <!-- 回答 -->
          <div v-else-if="item.answer" class="ai-ask-answer">
            <div class="ai-ask-answer__meta">
              <span v-if="item.answer.model">{{ item.answer.model }}</span>
              <span v-if="modeLabel(item.answer.mode)">{{ modeLabel(item.answer.mode) }}</span>
              <span v-if="item.answer.elapsedMs != null">{{ item.answer.elapsedMs }} ms</span>
            </div>

            <div class="ai-ask-answer__content">
              <MarkdownPreview :content="item.answer.answer" />
            </div>

            <!-- 引用文章 -->
            <div v-if="item.answer.references?.length" class="ai-ask-refs">
              <p class="ai-ask-refs__title">
                <BookOpen class="w-3.5 h-3.5" />
                引用来源
              </p>
              <button
                v-for="ref in item.answer.references"
                :key="ref.articleId"
                type="button"
                class="ai-ask-ref"
                @click="goArticle(ref.articleId)"
              >
                <span class="ai-ask-ref__head">
                  <span class="ai-ask-ref__title-text">{{ ref.title }}</span>
                  <ExternalLink class="w-3 h-3 flex-shrink-0" />
                </span>
                <span v-if="ref.snippet" class="ai-ask-ref__snippet">{{ ref.snippet }}</span>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区 -->
      <footer class="ai-ask-footer">
        <textarea
          v-model="question"
          rows="2"
          maxlength="500"
          placeholder="输入你的问题，回车发送，Shift + 回车换行"
          class="ai-ask-input"
          :disabled="loading"
          @keydown.enter.exact.prevent="submit()"
        ></textarea>
        <button
          type="button"
          class="ai-ask-send"
          :disabled="!canAsk"
          title="发送"
          @click="submit()"
        >
          <Loader2 v-if="loading" class="w-4 h-4 animate-spin" />
          <ArrowUp v-else class="w-4 h-4" />
        </button>
      </footer>
    </section>
  </transition>
</template>

<style scoped>
.ai-ask-fab {
  position: fixed;
  right: 1.25rem;
  bottom: 5.5rem;
  z-index: 45;
  display: inline-flex;
  align-items: center;
  gap: 0.375rem;
  padding: 0.625rem 1rem;
  border-radius: 9999px;
  border: none;
  background: linear-gradient(135deg, rgb(99 102 241), rgb(139 92 246));
  color: #fff;
  font-size: 0.8125rem;
  font-weight: 600;
  box-shadow: 0 12px 28px -12px rgb(79 70 229 / 0.65);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  cursor: pointer;
}

.ai-ask-fab:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 34px -12px rgb(79 70 229 / 0.75);
}

.ai-ask-fab__label {
  white-space: nowrap;
}

.ai-ask-backdrop {
  position: fixed;
  inset: 0;
  z-index: 45;
  background: rgb(15 23 42 / 0.32);
  backdrop-filter: blur(2px);
}

.ai-ask-panel {
  position: fixed;
  right: 1.25rem;
  bottom: 1.25rem;
  z-index: 46;
  width: min(26rem, calc(100vw - 2.5rem));
  height: min(34rem, calc(100vh - 8rem));
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 1rem;
  border: 1px solid rgb(226 232 240);
  background: #fff;
  box-shadow: 0 24px 60px -24px rgb(15 23 42 / 0.45);
}

.dark .ai-ask-panel {
  border-color: rgb(51 65 85);
  background: rgb(15 23 42);
}

.ai-ask-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.75rem 1rem;
  border-bottom: 1px solid rgb(226 232 240);
  background: linear-gradient(135deg, rgb(238 242 255), rgb(245 243 255));
}

.dark .ai-ask-header {
  border-bottom-color: rgb(51 65 85);
  background: linear-gradient(135deg, rgb(30 41 59), rgb(49 46 129 / 0.35));
}

.ai-ask-header__title {
  display: inline-flex;
  align-items: center;
  gap: 0.375rem;
  font-size: 0.875rem;
  font-weight: 700;
  color: rgb(67 56 202);
}

.dark .ai-ask-header__title {
  color: rgb(165 180 252);
}

.ai-ask-icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.75rem;
  height: 1.75rem;
  border-radius: 0.5rem;
  color: rgb(100 116 139);
  transition: background-color 0.15s ease, color 0.15s ease;
}

.ai-ask-icon-btn:hover {
  background: rgb(226 232 240);
  color: rgb(30 41 59);
}

.dark .ai-ask-icon-btn:hover {
  background: rgb(51 65 85);
  color: rgb(226 232 240);
}

.ai-ask-body {
  flex: 1;
  overflow-y: auto;
  padding: 0.875rem 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.875rem;
}

.ai-ask-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 1.5rem 0.5rem;
  color: rgb(148 163 184);
}

.ai-ask-empty__title {
  margin-top: 0.625rem;
  font-size: 0.8125rem;
  font-weight: 600;
  color: rgb(71 85 105);
}

.dark .ai-ask-empty__title {
  color: rgb(203 213 225);
}

.ai-ask-empty__desc {
  margin-top: 0.25rem;
  font-size: 0.75rem;
}

.ai-ask-suggestions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.375rem;
  margin-top: 0.875rem;
}

.ai-ask-suggestion {
  padding: 0.3125rem 0.625rem;
  border-radius: 9999px;
  border: 1px solid rgb(226 232 240);
  background: rgb(248 250 252);
  font-size: 0.6875rem;
  color: rgb(71 85 105);
  transition: all 0.15s ease;
}

.ai-ask-suggestion:hover {
  border-color: rgb(165 180 252);
  color: rgb(79 70 229);
  background: rgb(238 242 255);
}

.dark .ai-ask-suggestion {
  border-color: rgb(51 65 85);
  background: rgb(30 41 59);
  color: rgb(203 213 225);
}

.ai-ask-turn {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.ai-ask-question {
  align-self: flex-end;
  max-width: 85%;
  padding: 0.5rem 0.75rem;
  border-radius: 0.75rem 0.75rem 0.25rem 0.75rem;
  background: linear-gradient(135deg, rgb(99 102 241), rgb(124 58 237));
  color: #fff;
  font-size: 0.8125rem;
  line-height: 1.6;
  word-break: break-word;
  white-space: pre-wrap;
}

.ai-ask-loading {
  display: inline-flex;
  align-items: center;
  gap: 0.375rem;
  padding: 0.5rem 0.75rem;
  border-radius: 0.75rem;
  background: rgb(248 250 252);
  border: 1px solid rgb(226 232 240);
  font-size: 0.75rem;
  color: rgb(100 116 139);
  align-self: flex-start;
}

.dark .ai-ask-loading {
  background: rgb(30 41 59);
  border-color: rgb(51 65 85);
  color: rgb(148 163 184);
}

.ai-ask-error {
  align-self: flex-start;
  padding: 0.5rem 0.75rem;
  border-radius: 0.75rem;
  background: rgb(254 242 242);
  border: 1px solid rgb(254 202 202);
  font-size: 0.75rem;
  color: rgb(185 28 28);
}

.dark .ai-ask-error {
  background: rgb(69 10 10 / 0.4);
  border-color: rgb(153 27 27);
  color: rgb(252 165 165);
}

.ai-ask-answer {
  align-self: stretch;
  border-radius: 0.75rem;
  border: 1px solid rgb(226 232 240);
  background: rgb(248 250 252);
  padding: 0.625rem 0.75rem;
}

.dark .ai-ask-answer {
  border-color: rgb(51 65 85);
  background: rgb(30 41 59 / 0.7);
}

.ai-ask-answer__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  font-size: 0.625rem;
  color: rgb(148 163 184);
  margin-bottom: 0.375rem;
}

.ai-ask-answer__content {
  font-size: 0.8125rem;
  line-height: 1.7;
  color: rgb(31 41 55);
  word-break: break-word;
}

.dark .ai-ask-answer__content {
  color: rgb(226 232 240);
}

.ai-ask-refs {
  margin-top: 0.625rem;
  padding-top: 0.5rem;
  border-top: 1px dashed rgb(226 232 240);
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
}

.dark .ai-ask-refs {
  border-top-color: rgb(51 65 85);
}

.ai-ask-refs__title {
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  font-size: 0.6875rem;
  font-weight: 600;
  color: rgb(100 116 139);
}

.dark .ai-ask-refs__title {
  color: rgb(148 163 184);
}

.ai-ask-ref {
  text-align: left;
  padding: 0.4375rem 0.5625rem;
  border-radius: 0.5rem;
  border: 1px solid rgb(226 232 240);
  background: #fff;
  transition: all 0.15s ease;
}

.ai-ask-ref:hover {
  border-color: rgb(165 180 252);
  background: rgb(238 242 255);
}

.dark .ai-ask-ref {
  border-color: rgb(51 65 85);
  background: rgb(15 23 42);
}

.dark .ai-ask-ref:hover {
  border-color: rgb(99 102 241);
  background: rgb(49 46 129 / 0.35);
}

.ai-ask-ref__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.375rem;
  color: rgb(67 56 202);
  font-size: 0.75rem;
  font-weight: 600;
}

.dark .ai-ask-ref__head {
  color: rgb(165 180 252);
}

.ai-ask-ref__title-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ai-ask-ref__snippet {
  display: block;
  margin-top: 0.1875rem;
  font-size: 0.6875rem;
  line-height: 1.5;
  color: rgb(100 116 139);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.dark .ai-ask-ref__snippet {
  color: rgb(148 163 184);
}

.ai-ask-footer {
  display: flex;
  align-items: flex-end;
  gap: 0.5rem;
  padding: 0.625rem 0.875rem;
  border-top: 1px solid rgb(226 232 240);
  background: rgb(248 250 252);
}

.dark .ai-ask-footer {
  border-top-color: rgb(51 65 85);
  background: rgb(15 23 42);
}

.ai-ask-input {
  flex: 1;
  resize: none;
  padding: 0.5rem 0.625rem;
  border-radius: 0.5rem;
  border: 1px solid rgb(226 232 240);
  background: #fff;
  font-size: 0.8125rem;
  line-height: 1.5;
  color: rgb(17 24 39);
  outline: none;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.ai-ask-input:focus {
  border-color: rgb(129 140 248);
  box-shadow: 0 0 0 2px rgb(199 210 254 / 0.65);
}

.dark .ai-ask-input {
  border-color: rgb(51 65 85);
  background: rgb(30 41 59);
  color: rgb(241 245 249);
}

.ai-ask-send {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2.25rem;
  height: 2.25rem;
  flex-shrink: 0;
  border-radius: 0.5rem;
  border: none;
  background: linear-gradient(135deg, rgb(99 102 241), rgb(139 92 246));
  color: #fff;
  transition: filter 0.15s ease, opacity 0.15s ease;
}

.ai-ask-send:hover:not(:disabled) {
  filter: brightness(1.06);
}

.ai-ask-send:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.ai-ask-slide-enter-active,
.ai-ask-slide-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.ai-ask-slide-enter-from,
.ai-ask-slide-leave-to {
  opacity: 0;
  transform: translateY(12px);
}

@media (max-width: 640px) {
  .ai-ask-fab {
    right: 0.875rem;
    bottom: 5rem;
    padding: 0.625rem;
  }

  .ai-ask-fab__label {
    display: none;
  }

  .ai-ask-panel {
    right: 0.5rem;
    left: 0.5rem;
    bottom: 0.5rem;
    width: auto;
    height: min(78vh, 36rem);
  }
}
</style>
