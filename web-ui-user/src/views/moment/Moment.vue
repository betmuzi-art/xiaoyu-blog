<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Clock3, PencilLine, SendHorizontal, Trash2 } from 'lucide-vue-next';
import UserAvatar from '@/components/common/UserAvatar.vue';
import { useUserStore } from '@/stores/user';
import { useAuthOverlayStore } from '@/stores/authOverlay';
import { createMoment, deleteMoment, getMomentList } from '@/api/social/moment';
import { usePermission } from '@/composables/usePermission';
import type { MomentVO } from '@/types';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';

const PAGE_SIZE = 10;
const MAX_CONTENT_LENGTH = 300;
const INITIAL_REVEAL_DELAY_MS = 110;
const APPEND_REVEAL_DELAY_MS = 70;

const userStore = useUserStore();
const authOverlayStore = useAuthOverlayStore();
const { hasPermission } = usePermission();

const momentList = ref<MomentVO[]>([]);
const page = ref(1);
const totalPages = ref(0);
const isLoading = ref(false);
const isLoadingMore = ref(false);
const isSubmitting = ref(false);
const inputValue = ref('');
const revealedMomentIds = ref<number[]>([]);
let revealTaskId = 0;

const remainingCount = computed(() => MAX_CONTENT_LENGTH - inputValue.value.length);
const hasMore = computed(() => page.value < totalPages.value);
const visibleMomentIdSet = computed(() => new Set(revealedMomentIds.value));
const visibleMoments = computed(() => momentList.value.filter(item => visibleMomentIdSet.value.has(item.id)));
const showLoadMore = computed(() => hasMore.value && visibleMoments.value.length > 0);
const canCreateMoment = computed(() => userStore.isLoggedIn && hasPermission('moment:create'));
const emptyText = computed(() => (
  canCreateMoment.value ? '时间轴还是空的，来写下第一条记录吧。' : '这条时间轴里暂时还没有内容。'
));

const canSubmit = computed(() => {
  const content = normalizeContent(inputValue.value);
  return content.length > 0 && content.length <= MAX_CONTENT_LENGTH && !isSubmitting.value;
});

function normalizeContent(content: string) {
  return content.replace(/\r\n/g, '\n').trim();
}

function wait(ms: number) {
  return new Promise(resolve => window.setTimeout(resolve, ms));
}

function parseTimestamp(value?: string) {
  if (!value) {
    return null;
  }

  const normalized = value.includes('T') ? value : value.replace(' ', 'T');
  const date = new Date(normalized);
  return Number.isNaN(date.getTime()) ? null : date;
}

function pad2(value: number) {
  return String(value).padStart(2, '0');
}

function formatTime(value?: string) {
  const date = parseTimestamp(value);
  if (!date) return '刚刚';
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())} ${pad2(date.getHours())}:${pad2(date.getMinutes())}`;
}

function formatTimelineDay(value?: string) {
  const date = parseTimestamp(value);
  if (!date) return '--';
  return pad2(date.getDate());
}

function formatTimelineMonth(value?: string) {
  const date = parseTimestamp(value);
  if (!date) return '未知';
  return `${date.getMonth() + 1}月`;
}

function canDelete(item: MomentVO) {
  return !!userStore.userInfo?.id && (userStore.userInfo.id === item.userId || userStore.isAdmin);
}

async function revealMoments(items: MomentVO[], append = false) {
  const currentTaskId = ++revealTaskId;

  if (!append) {
    revealedMomentIds.value = [];
  }

  if (!items.length) {
    return;
  }

  for (let index = 0; index < items.length; index += 1) {
    const delay = append
      ? (index === 0 ? 40 : APPEND_REVEAL_DELAY_MS)
      : (index === 0 ? 70 : INITIAL_REVEAL_DELAY_MS);

    await wait(delay);

    if (currentTaskId !== revealTaskId) {
      return;
    }

    const current = items[index]!;
    if (!revealedMomentIds.value.includes(current.id)) {
      revealedMomentIds.value = [...revealedMomentIds.value, current.id];
    }
  }
}

async function fetchMoments(nextPage = 1, append = false) {
  let records: MomentVO[] = [];
  let loadFailed = false;

  if (append) {
    isLoadingMore.value = true;
  } else {
    isLoading.value = true;
  }

  try {
    const response = await getMomentList({ page: nextPage, pageSize: PAGE_SIZE });
    const data = extractApiData(response);
    records = data?.records || [];

    momentList.value = append ? [...momentList.value, ...records] : records;
    page.value = data?.current || nextPage;
    totalPages.value = data?.pages || 0;
  } catch (error) {
    loadFailed = true;
    ElMessage.error(resolveErrorMessage(error, '说说加载失败'));
  }

  if (!append) {
    isLoading.value = false;
  }

  if (!loadFailed) {
    await revealMoments(records, append);
  }

  if (append) {
    isLoadingMore.value = false;
  }
}

async function loadMore() {
  if (!hasMore.value || isLoadingMore.value) {
    return;
  }
  await fetchMoments(page.value + 1, true);
}

async function handleSubmit() {
  const content = normalizeContent(inputValue.value);

  if (!content) {
    ElMessage.warning('先写点内容再发布吧');
    return;
  }

  if (content.length > MAX_CONTENT_LENGTH) {
    ElMessage.warning(`说说内容不能超过 ${MAX_CONTENT_LENGTH} 个字符`);
    return;
  }

  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录后再发布说说');
    authOverlayStore.open();
    return;
  }

  try {
    isSubmitting.value = true;
    const response = await createMoment({ content });
    const created = extractApiData(response);
    inputValue.value = '';
    momentList.value = [created, ...momentList.value];
    revealedMomentIds.value = [created.id, ...revealedMomentIds.value.filter(id => id !== created.id)];
    ElMessage.success('说说已发布');
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error, '说说发布失败'));
  } finally {
    isSubmitting.value = false;
  }
}

async function handleDelete(item: MomentVO) {
  try {
    await ElMessageBox.confirm('确定删除这条说说吗？', '删除说说', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    });
    await deleteMoment(item.id);
    momentList.value = momentList.value.filter(current => current.id !== item.id);
    revealedMomentIds.value = revealedMomentIds.value.filter(id => id !== item.id);
    ElMessage.success('说说已删除');
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveErrorMessage(error, '删除失败'));
    }
  }
}

onMounted(() => {
  void fetchMoments();
});

onBeforeUnmount(() => {
  revealTaskId += 1;
});
</script>

<template>
  <section class="moment-page">
    <div class="moment-timeline moment-surface">
      <div class="moment-timeline__line"></div>

      <div v-if="canCreateMoment" class="moment-node moment-node--composer">
        <div class="moment-node__date moment-node__date--entry">
          <PencilLine class="h-4 w-4" />
        </div>

        <div class="moment-card moment-card--composer">
          <div class="moment-composer__title">记录这一刻</div>
          <textarea
            v-model="inputValue"
            class="moment-composer__textarea"
            maxlength="300"
            placeholder="写点今天想留住的话…"
          />
          <div class="moment-composer__footer">
            <span class="moment-composer__hint">公开发布到时间轴 · 还可输入 {{ remainingCount }} 字</span>
            <button class="moment-composer__submit" :disabled="!canSubmit" @click="handleSubmit">
              <SendHorizontal class="h-4 w-4" />
              <span>{{ isSubmitting ? '发布中' : '发布说说' }}</span>
            </button>
          </div>
        </div>
      </div>

      <div v-if="isLoading" class="moment-node moment-node--loading">
        <div class="moment-node__date moment-node__date--loading">
          <span class="moment-loading__orb"></span>
        </div>

        <div class="moment-card moment-card--loading">
          <div class="moment-loading__title">时间轴正在展开</div>
          <p>说说会按顺序一条一条出现。</p>
        </div>
      </div>

      <template v-else>
        <div v-if="!momentList.length" class="moment-node moment-node--state">
          <div class="moment-node__date moment-node__date--state">空</div>
          <div class="moment-card moment-card--state">{{ emptyText }}</div>
        </div>

        <TransitionGroup v-else tag="div" class="moment-feed" name="moment-reveal">
          <article v-for="item in visibleMoments" :key="item.id" class="moment-node moment-node--item">
            <div class="moment-node__date">
              <div class="moment-node__day">{{ formatTimelineDay(item.timestamp) }}</div>
              <div class="moment-node__month">{{ formatTimelineMonth(item.timestamp) }}</div>
            </div>

            <div class="moment-card moment-item">
              <div class="moment-item__header">
                <div class="moment-item__author">
                  <UserAvatar
                    :nickname="item.author"
                    :avatar-url="item.authorAvatarUrl"
                    :color="item.authorColor"
                    :size="44"
                  />
                  <div class="moment-item__meta">
                    <div class="moment-item__name">{{ item.author }}</div>
                    <div class="moment-item__time">
                      <Clock3 class="h-3.5 w-3.5" />
                      <span>{{ formatTime(item.timestamp) }}</span>
                    </div>
                  </div>
                </div>

                <button v-if="canDelete(item)" class="moment-item__delete" @click="handleDelete(item)">
                  <Trash2 class="h-4 w-4" />
                  <span>删除</span>
                </button>
              </div>

              <div class="moment-item__content">{{ item.content }}</div>
            </div>
          </article>
        </TransitionGroup>

        <div v-if="showLoadMore" class="moment-loadmore">
          <button class="moment-loadmore__btn" :disabled="isLoadingMore" @click="loadMore">
            {{ isLoadingMore ? '加载中…' : '加载更多' }}
          </button>
        </div>
      </template>
    </div>
  </section>
</template>

<style scoped>
.moment-page {
  width: min(920px, calc(100vw - 24px));
  margin: 0 auto;
  padding: 24px 0 40px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.moment-surface,
.moment-card {
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(148, 163, 184, 0.14);
  border-radius: 26px;
  box-shadow: 0 18px 44px rgba(15, 23, 42, 0.06);
  backdrop-filter: blur(14px);
}

.dark .moment-surface,
.dark .moment-card {
  background: rgba(15, 23, 42, 0.82);
  border-color: rgba(71, 85, 105, 0.4);
  box-shadow: 0 18px 48px rgba(2, 6, 23, 0.24);
}

.moment-timeline {
  position: relative;
  padding: 10px 0 18px;
}

.moment-timeline__line {
  position: absolute;
  top: 24px;
  bottom: 24px;
  left: 100px;
  width: 2px;
  background: linear-gradient(180deg, rgba(var(--theme-color-rgb), 0.28), rgba(148, 163, 184, 0.14));
}

.moment-node {
  position: relative;
  display: grid;
  grid-template-columns: 88px minmax(0, 1fr);
  gap: 18px;
  padding: 14px 22px;
}

.moment-node__date {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 56px;
  min-height: 56px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.96);
  border: 1px solid rgba(203, 213, 225, 0.92);
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.08);
  color: #0f172a;
  text-align: center;
  margin-left: 0;
}

.dark .moment-node__date {
  background: rgba(30, 41, 59, 0.92);
  border-color: rgba(71, 85, 105, 0.55);
  color: #f8fafc;
}

.moment-node__date--entry,
.moment-node__date--label,
.moment-node__date--state {
  color: var(--theme-color);
  font-size: 14px;
  font-weight: 900;
}

.moment-node__day {
  font-size: 18px;
  font-weight: 900;
  line-height: 1.1;
}

.moment-node__month {
  margin-top: 4px;
  color: rgba(71, 85, 105, 0.8);
  font-size: 12px;
  font-weight: 700;
}

.dark .moment-node__month {
  color: rgba(203, 213, 225, 0.74);
}

.moment-card {
  padding: 18px 20px;
}

.moment-card--composer {
  padding: 16px 18px;
}

.moment-feed {
  display: contents;
}

.moment-node--loading {
  align-items: center;
}

.moment-node__date--loading {
  border-color: rgba(var(--theme-color-rgb), 0.18);
  background: rgba(var(--theme-color-rgb), 0.08);
}

.dark .moment-node__date--loading {
  border-color: rgba(var(--theme-color-rgb), 0.3);
  background: rgba(var(--theme-color-rgb), 0.14);
}

.moment-loading__orb {
  width: 12px;
  height: 12px;
  border-radius: 999px;
  background: linear-gradient(135deg, var(--theme-color-gradient-start), var(--theme-color-gradient-end));
  box-shadow: 0 0 0 0 rgba(var(--theme-color-rgb), 0.3);
  animation: momentPulse 1.35s ease-out infinite;
}

.moment-card--loading {
  background: rgba(var(--theme-color-rgb), 0.05);
  border-color: rgba(var(--theme-color-rgb), 0.12);
}

.dark .moment-card--loading {
  background: rgba(var(--theme-color-rgb), 0.1);
  border-color: rgba(var(--theme-color-rgb), 0.2);
}

.moment-loading__title {
  color: #0f172a;
  font-size: 15px;
  font-weight: 900;
}

.dark .moment-loading__title {
  color: #f8fafc;
}

.moment-card--loading p {
  margin: 6px 0 0;
  color: rgba(71, 85, 105, 0.9);
  font-size: 13px;
  line-height: 1.7;
}

.dark .moment-card--loading p {
  color: rgba(203, 213, 225, 0.8);
}

.moment-node--item {
  transform-origin: center top;
}

.moment-reveal-enter-active {
  transition: opacity 0.56s cubic-bezier(0.22, 1, 0.36, 1), transform 0.56s cubic-bezier(0.22, 1, 0.36, 1), filter 0.56s ease;
}

.moment-reveal-enter-from {
  opacity: 0;
  transform: translate3d(0, 24px, 0) scale(0.97);
  filter: blur(10px);
}

.moment-reveal-enter-to {
  opacity: 1;
  transform: translate3d(0, 0, 0) scale(1);
  filter: blur(0);
}

.moment-reveal-move {
  transition: transform 0.42s cubic-bezier(0.22, 1, 0.36, 1);
}

@keyframes momentPulse {
  0% {
    transform: scale(0.92);
    box-shadow: 0 0 0 0 rgba(var(--theme-color-rgb), 0.28);
  }

  70% {
    transform: scale(1);
    box-shadow: 0 0 0 16px rgba(var(--theme-color-rgb), 0);
  }

  100% {
    transform: scale(0.92);
    box-shadow: 0 0 0 0 rgba(var(--theme-color-rgb), 0);
  }
}
.moment-composer__title,
.moment-item__name {
  color: #0f172a;
  font-size: 15px;
  font-weight: 900;
}

.dark .moment-composer__title,
.dark .moment-item__name {
  color: #f8fafc;
}

.moment-composer__textarea {
  width: 100%;
  min-height: 112px;
  margin-top: 12px;
  padding: 0;
  border: none;
  outline: none;
  resize: vertical;
  background: transparent;
  color: #1e293b;
  font-size: 15px;
  line-height: 1.9;
  box-sizing: border-box;
}

.dark .moment-composer__textarea {
  color: rgba(241, 245, 249, 0.94);
}

.moment-composer__textarea::placeholder {
  color: #94a3b8;
}

.moment-composer__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 12px;
}

.moment-composer__hint,
.moment-item__time,
.moment-card--state {
  color: rgba(100, 116, 139, 0.92);
  font-size: 12px;
  line-height: 1.7;
}

.dark .moment-composer__hint,
.dark .moment-item__time,
.dark .moment-card--state {
  color: rgba(203, 213, 225, 0.82);
}

.moment-composer__submit,
.moment-item__delete,
.moment-loadmore__btn {
  border: none;
  cursor: pointer;
  transition: transform 0.2s ease, opacity 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
}

.moment-composer__submit:hover:not(:disabled),
.moment-item__delete:hover,
.moment-loadmore__btn:hover:not(:disabled) {
  transform: translateY(-1px);
}

.moment-composer__submit {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 18px;
  border-radius: 999px;
  background: linear-gradient(135deg, var(--theme-color-gradient-start), var(--theme-color-gradient-end));
  color: #fff;
  font-weight: 800;
  white-space: nowrap;
  box-shadow: 0 14px 32px rgba(var(--theme-color-rgb), 0.22);
}

.moment-composer__submit:disabled,
.moment-loadmore__btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.moment-item__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.moment-item__author {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.moment-item__meta {
  min-width: 0;
}

.moment-item__time {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 6px;
}

.moment-item__content {
  margin-top: 12px;
  color: #1e293b;
  font-size: 15px;
  line-height: 1.95;
  white-space: pre-wrap;
  word-break: break-word;
}

.dark .moment-item__content {
  color: rgba(241, 245, 249, 0.94);
}

.moment-item__delete {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0;
  background: transparent;
  color: #dc2626;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

.moment-loadmore {
  display: flex;
  justify-content: center;
  padding: 8px 22px 0 128px;
}

.moment-loadmore__btn {
  height: 40px;
  padding: 0 18px;
  border-radius: 999px;
  background: rgba(var(--theme-color-rgb), 0.1);
  color: var(--theme-color);
  font-weight: 700;
}

@media (max-width: 768px) {
  .moment-page {
    width: calc(100vw - 20px);
    padding-top: 18px;
  }

  .moment-surface,
  .moment-card {
    border-radius: 22px;
  }

  .moment-node {
    padding-left: 16px;
    padding-right: 16px;
  }

  .moment-composer__footer,
  .moment-item__header {
    flex-direction: column;
    align-items: flex-start;
  }

  .moment-timeline__line {
    left: 43px;
  }

  .moment-node {
    grid-template-columns: 54px minmax(0, 1fr);
    gap: 12px;
  }

  .moment-node__date {
    width: 40px;
    min-height: 40px;
    border-radius: 14px;
  }

  .moment-node__day {
    font-size: 14px;
  }

  .moment-node__month {
    margin-top: 2px;
    font-size: 10px;
  }

  .moment-composer__submit,
  .moment-loadmore__btn {
    width: 100%;
    justify-content: center;
  }

  .moment-item__delete {
    align-self: flex-end;
  }

  .moment-loadmore {
    padding-left: 16px;
    padding-right: 16px;
  }
}
</style>