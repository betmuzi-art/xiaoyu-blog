<script setup lang="ts">
/**
 * AI 聊天伴侣会话视图
 *
 * 消息本地维护，首次请求后拿到 conversationId 并在后续请求中回传。
 */
import { ref, nextTick, onMounted } from 'vue';
import { ArrowLeft, Loader2, Send, Sparkles } from 'lucide-vue-next';
import { chatWithCompanion } from '@/api/ai';
import type { AiCompanionProfile } from '@/api/ai';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import { useToast } from '@/composables/useToast';
import { useUserStore } from '@/stores/user';
import UserAvatar from '@/components/common/UserAvatar.vue';

interface Props {
  profile: AiCompanionProfile;
}

interface Emits {
  (e: 'back'): void;
}

interface CompanionMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  /** 发送失败标记 */
  failed?: boolean;
  createTime: string;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const toast = useToast();
const userStore = useUserStore();

const messages = ref<CompanionMessage[]>([]);
const input = ref('');
const sending = ref(false);
const conversationId = ref<string | undefined>(undefined);
const bodyRef = ref<HTMLElement | null>(null);

let seq = 0;

function makeId() {
  seq += 1;
  return `ai_${Date.now()}_${seq}`;
}

async function scrollToBottom() {
  await nextTick();
  const el = bodyRef.value;
  if (el) el.scrollTop = el.scrollHeight;
}

async function send(text?: string) {
  const content = (text ?? input.value).trim();
  if (!content || sending.value) return;

  input.value = '';
  messages.value.push({
    id: makeId(),
    role: 'user',
    content,
    createTime: new Date().toISOString(),
  });
  sending.value = true;
  scrollToBottom();

  try {
    const res = await chatWithCompanion({
      message: content,
      conversationId: conversationId.value,
    });
    const data = extractApiData(res);

    // 首次响应带回 conversationId，后续请求回传
    if (data?.conversationId) {
      conversationId.value = data.conversationId;
    }

    messages.value.push({
      id: makeId(),
      role: 'assistant',
      content: data?.reply?.trim() || '（未收到回复内容）',
      createTime: new Date().toISOString(),
    });
  } catch (error: unknown) {
    const msg = resolveErrorMessage(error, 'AI 回复失败，请稍后重试');
    toast.error(msg);
    messages.value.push({
      id: makeId(),
      role: 'assistant',
      content: msg,
      failed: true,
      createTime: new Date().toISOString(),
    });
  } finally {
    sending.value = false;
    scrollToBottom();
  }
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault();
    send();
  }
}

onMounted(() => {
  scrollToBottom();
});
</script>

<template>
  <div class="flex flex-col h-full">
    <!-- 头部 -->
    <div class="p-4 border-b border-gray-200 dark:border-slate-700/50 bg-white/50 dark:bg-slate-800/30 backdrop-blur-sm">
      <div class="flex items-center gap-3">
        <button
          @click="emit('back')"
          class="md:hidden p-2 -ml-2 text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-700 rounded-lg transition-colors"
          title="返回"
        >
          <ArrowLeft class="w-5 h-5" />
        </button>

        <div class="w-10 h-10 md:w-11 md:h-11 rounded-xl bg-gradient-to-br from-indigo-500 to-purple-500 flex items-center justify-center text-white shadow-lg flex-shrink-0">
          <img v-if="profile.avatarUrl" :src="profile.avatarUrl" :alt="profile.name" class="w-full h-full object-cover rounded-xl" />
          <Sparkles v-else class="w-5 h-5" />
        </div>

        <div class="min-w-0">
          <div class="flex items-center gap-2">
            <h3 class="font-bold text-gray-900 dark:text-white text-sm truncate">{{ profile.name }}</h3>
            <span class="px-1.5 py-0.5 text-[10px] font-bold rounded bg-indigo-50 dark:bg-indigo-900/40 text-indigo-600 dark:text-indigo-300">
              AI
            </span>
          </div>
          <p class="text-xs text-gray-500 dark:text-slate-400 truncate">
            {{ profile.description || '站内 AI 助手' }}
          </p>
        </div>
      </div>
    </div>

    <!-- 消息区 -->
    <div ref="bodyRef" class="flex-1 overflow-y-auto p-4 md:p-6 scrollbar-hide">
      <!-- 空状态 -->
      <div v-if="messages.length === 0" class="h-full flex items-center justify-center">
        <div class="text-center px-4">
          <div class="w-16 h-16 mx-auto mb-4 rounded-2xl bg-gradient-to-br from-indigo-500 to-purple-500 flex items-center justify-center text-white shadow-xl">
            <Sparkles class="w-8 h-8" />
          </div>
          <h4 class="text-base font-bold text-gray-700 dark:text-slate-200 mb-1">
            你好，我是{{ profile.name }}
          </h4>
          <p class="text-sm text-gray-400 dark:text-slate-500">
            {{ profile.description || '有什么想聊的，随时告诉我' }}
          </p>
        </div>
      </div>

      <!-- 消息列表 -->
      <div v-else class="space-y-4">
        <div
          v-for="message in messages"
          :key="message.id"
          :class="['flex gap-2 md:gap-3 items-end', message.role === 'user' ? 'flex-row-reverse' : 'flex-row']"
        >
          <!-- 头像 -->
          <UserAvatar
            v-if="message.role === 'user'"
            :nickname="userStore.userInfo?.nickname || '我'"
            :avatar-url="userStore.userInfo?.avatarUrl"
            :color="userStore.userInfo?.color"
            :size="32"
            class="flex-shrink-0 md:w-9 md:h-9"
          />
          <div
            v-else
            class="w-8 h-8 md:w-9 md:h-9 rounded-full bg-gradient-to-br from-indigo-500 to-purple-500 flex items-center justify-center text-white flex-shrink-0"
          >
            <Sparkles class="w-4 h-4" />
          </div>

          <!-- 气泡 -->
          <div
            :class="[
              'px-3 md:px-4 py-2 md:py-2.5 rounded-2xl break-words shadow-sm max-w-[75vw] md:max-w-[500px] text-sm leading-relaxed whitespace-pre-wrap',
              message.role === 'user'
                ? 'bg-gradient-to-br from-indigo-500 to-indigo-600 text-white rounded-tr-sm'
                : message.failed
                  ? 'bg-red-50 dark:bg-red-900/30 text-red-600 dark:text-red-300 rounded-tl-sm'
                  : 'bg-gray-100 dark:bg-slate-700 text-gray-900 dark:text-white rounded-tl-sm'
            ]"
          >
            {{ message.content }}
          </div>
        </div>

        <!-- 回复中 -->
        <div v-if="sending" class="flex gap-2 md:gap-3 items-center">
          <div class="w-8 h-8 md:w-9 md:h-9 rounded-full bg-gradient-to-br from-indigo-500 to-purple-500 flex items-center justify-center text-white flex-shrink-0">
            <Sparkles class="w-4 h-4" />
          </div>
          <div class="flex items-center gap-2 px-3 md:px-4 py-2.5 rounded-2xl rounded-tl-sm bg-gray-100 dark:bg-slate-700 text-gray-500 dark:text-slate-400 text-sm">
            <Loader2 class="w-3.5 h-3.5 animate-spin" />
            <span>正在思考...</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 输入区 -->
    <div class="p-3 md:p-4 border-t border-gray-200 dark:border-slate-700/50 bg-white/50 dark:bg-slate-800/30 backdrop-blur-sm">
      <div class="flex gap-2 md:gap-3 items-end">
        <textarea
          v-model="input"
          rows="1"
          :disabled="sending"
          placeholder="和 AI 助手聊聊，回车发送"
          class="flex-1 px-4 py-2.5 bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded-xl text-sm text-gray-900 dark:text-white placeholder-gray-400 dark:placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 resize-none transition-all"
          @keydown="onKeydown"
        ></textarea>
        <button
          type="button"
          :disabled="!input.trim() || sending"
          class="px-4 py-2.5 bg-gradient-to-r from-indigo-500 to-purple-500 hover:from-indigo-600 hover:to-purple-600 disabled:from-gray-300 disabled:to-gray-400 dark:disabled:from-slate-700 dark:disabled:to-slate-700 text-white rounded-xl font-medium text-sm shadow-lg transition-all disabled:cursor-not-allowed"
          title="发送"
          @click="send()"
        >
          <Loader2 v-if="sending" class="w-4 h-4 animate-spin" />
          <Send v-else class="w-4 h-4" />
        </button>
      </div>
      <p class="mt-2 text-[11px] text-gray-400 dark:text-slate-500">
        AI 回复由模型生成，请注意甄别内容准确性
      </p>
    </div>
  </div>
</template>

<style scoped>
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
</style>
