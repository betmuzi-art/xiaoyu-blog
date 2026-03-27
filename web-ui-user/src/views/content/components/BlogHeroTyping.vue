<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';

interface Props {
  text?: string;
  enabled?: boolean;
  tag?: string;
  variant?: 'default' | 'title';
  startDelay?: number;
  loopDelay?: number;
  minTypingSpeed?: number;
  maxTypingSpeed?: number;
  punctuationPause?: number;
}

const props = withDefaults(defineProps<Props>(), {
  text: '',
  enabled: true,
  tag: 'div',
  variant: 'default',
  startDelay: 480,
  loopDelay: 2400,
  minTypingSpeed: 90,
  maxTypingSpeed: 210,
  punctuationPause: 260
});

const displayText = ref('');
const isActive = ref(false);

let typeTimer: ReturnType<typeof setTimeout> | null = null;
let loopTimer: ReturnType<typeof setTimeout> | null = null;
let currentIndex = 0;

const normalizedText = computed(() => (props.text || '').replace(/\r\n/g, '\n').trim());
const shouldAnimate = computed(() => props.enabled && normalizedText.value.length > 0);

function clearTimers() {
  if (typeTimer) {
    clearTimeout(typeTimer);
    typeTimer = null;
  }
  if (loopTimer) {
    clearTimeout(loopTimer);
    loopTimer = null;
  }
}

function randomTypingDelay(char: string) {
  const min = Math.max(30, props.minTypingSpeed);
  const max = Math.max(min, props.maxTypingSpeed);
  const baseDelay = Math.floor(Math.random() * (max - min + 1)) + min;
  const punctuationSet = new Set(['，', '。', '！', '？', '；', '：', ',', '.', '!', '?', ';', ':']);
  return punctuationSet.has(char) ? baseDelay + props.punctuationPause : baseDelay;
}

function finishStatic() {
  clearTimers();
  displayText.value = normalizedText.value;
  isActive.value = false;
}

function typeNextCharacter() {
  const targetText = normalizedText.value;
  if (!shouldAnimate.value) {
    finishStatic();
    return;
  }

  if (currentIndex >= targetText.length) {
    isActive.value = false;
    loopTimer = setTimeout(() => {
      startTyping();
    }, props.loopDelay);
    return;
  }

  const nextChar = targetText.charAt(currentIndex);
  displayText.value += nextChar;
  currentIndex += 1;
  typeTimer = setTimeout(typeNextCharacter, randomTypingDelay(nextChar));
}

function startTyping() {
  clearTimers();

  if (!shouldAnimate.value) {
    finishStatic();
    return;
  }

  displayText.value = '';
  currentIndex = 0;
  isActive.value = true;
  typeTimer = setTimeout(typeNextCharacter, props.startDelay);
}

watch(
  () => [normalizedText.value, props.enabled],
  () => {
    startTyping();
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  clearTimers();
});
</script>

<template>
  <component
    :is="tag"
    v-if="normalizedText"
    :class="['blog-hero-typing', `blog-hero-typing--${variant}`]"
    :aria-label="normalizedText"
  >
    <span class="blog-hero-typing__text">{{ displayText }}</span>
    <span class="blog-hero-typing__cursor" :class="{ 'is-active': isActive }">|</span>
  </component>
</template>

<style scoped>
.blog-hero-typing {
  display: inline-flex;
  align-items: center;
  max-width: min(100%, 36rem);
  min-height: 58px;
  margin: 0 0 18px;
  padding: 14px 20px;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(16, 24, 40, 0.28);
  box-shadow: 0 18px 44px -28px rgba(15, 23, 42, 0.42);
  backdrop-filter: blur(10px);
  color: #fff;
}

.blog-hero-typing__text {
  white-space: pre-wrap;
  word-break: break-word;
  font-size: clamp(1rem, 1.3vw, 1.25rem);
  font-weight: 700;
  line-height: 1.8;
  letter-spacing: 0.12em;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.18);
}

.blog-hero-typing--title {
  display: flex;
  align-items: flex-end;
  max-width: 13ch;
  min-height: auto;
  margin: 0;
  padding: 0;
  border: none;
  background: transparent;
  box-shadow: none;
  backdrop-filter: none;
  color: #fff;
  font-size: clamp(2rem, 3vw, 3.4rem);
  font-weight: 800;
  line-height: 1.12;
  letter-spacing: -0.02em;
}

.blog-hero-typing--title .blog-hero-typing__text {
  white-space: normal;
  word-break: break-word;
  font-size: 1em;
  font-weight: inherit;
  line-height: inherit;
  letter-spacing: inherit;
  text-shadow: none;
}

.blog-hero-typing__cursor {
  margin-left: 4px;
  font-size: clamp(1.05rem, 1.4vw, 1.3rem);
  font-weight: 300;
  opacity: 1;
  animation: blog-hero-typing-blink 1s step-end infinite;
}

.blog-hero-typing__cursor.is-active {
  opacity: 0.92;
}

.blog-hero-typing--title .blog-hero-typing__cursor {
  margin-left: 0.08em;
  font-size: 0.92em;
  line-height: 1;
}

@keyframes blog-hero-typing-blink {
  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0;
  }
}

@media (max-width: 768px) {
  .blog-hero-typing {
    width: 100%;
    min-height: 52px;
    margin-bottom: 16px;
    padding: 12px 16px;
    border-radius: 18px;
  }

  .blog-hero-typing__text {
    letter-spacing: 0.08em;
    line-height: 1.7;
  }

  .blog-hero-typing--title {
    width: auto;
    max-width: none;
    min-height: auto;
    margin: 0;
    padding: 0;
    font-size: 1.9rem;
    line-height: 1.16;
    letter-spacing: -0.02em;
  }

  .blog-hero-typing--title .blog-hero-typing__text {
    font-size: 1em;
    line-height: inherit;
    letter-spacing: inherit;
  }

  .blog-hero-typing--title .blog-hero-typing__cursor {
    font-size: 0.92em;
  }
}

@media (prefers-reduced-motion: reduce) {
  .blog-hero-typing__cursor {
    animation: none;
  }
}
</style>

