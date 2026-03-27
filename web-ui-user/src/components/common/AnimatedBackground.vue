<template>
  <div class="cute-background">
    <!-- 静态背景层 -->
    <div class="background-layer"></div>
    
    <!-- 装饰元素层 -->
    <div class="decoration-layer">
      <!-- 云朵 -->
      <div 
        v-for="cloud in clouds" 
        :key="cloud.id"
        class="cloud"
        :style="{
          left: cloud.x + '%',
          top: cloud.y + '%',
          animationDuration: cloud.duration + 's',
          animationDelay: cloud.delay + 's',
          transform: `scale(${cloud.scale})`
        }"
      >
        ☁️
      </div>
      
      <!-- 星星 -->
      <div 
        v-for="star in stars" 
        :key="star.id"
        class="star"
        :style="{
          left: star.x + '%',
          top: star.y + '%',
          animationDuration: star.duration + 's',
          animationDelay: star.delay + 's',
          fontSize: star.size + 'px'
        }"
      >
        ⭐
      </div>
      
      <!-- 飘动的花瓣/叶子 -->
      <div 
        v-for="petal in petals" 
        :key="petal.id"
        class="petal"
        :style="{
          left: petal.x + '%',
          animationDuration: petal.duration + 's',
          animationDelay: petal.delay + 's'
        }"
      >
        {{ petal.emoji }}
      </div>
    </div>
    
    <!-- 可交互元素层 -->
    <div class="interactive-layer">
      <!-- 可点击的气球 -->
      <div 
        v-for="balloon in balloons" 
        :key="balloon.id"
        class="balloon"
        :class="{ 'balloon-popped': balloon.popped }"
        :style="{
          left: balloon.x + 'px',
          top: balloon.y + 'px',
          animationDuration: balloon.duration + 's'
        }"
        @click="popBalloon(balloon)"
      >
        <span class="balloon-emoji">{{ balloon.emoji }}</span>
        <div class="balloon-string"></div>
      </div>
      
      <!-- 可点击的小动物 -->
      <div 
        v-for="animal in animals" 
        :key="animal.id"
        class="animal"
        :class="{ 'animal-happy': animal.happy }"
        :style="{
          left: animal.x + '%',
          bottom: animal.y + '%'
        }"
        @click="petAnimal(animal)"
        @mouseenter="animal.hover = true"
        @mouseleave="animal.hover = false"
      >
        <span class="animal-emoji">{{ animal.emoji }}</span>
        <div v-if="animal.happy" class="love-burst">
          <span v-for="i in 5" :key="i" class="love-particle">💕</span>
        </div>
      </div>
    </div>
    
    <!-- 鼠标跟随元素 -->
    <div 
      class="mouse-follower"
      :style="{
        left: mouseX + 'px',
        top: mouseY + 'px'
      }"
    >
      ✨
    </div>
    
    <!-- 点击特效容器 -->
    <div class="click-effects">
      <div 
        v-for="effect in clickEffects" 
        :key="effect.id"
        class="click-effect"
        :style="{
          left: effect.x + 'px',
          top: effect.y + 'px'
        }"
      >
        {{ effect.emoji }}
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'

// ==================== 类型定义 ====================
interface Cloud {
  id: number
  x: number
  y: number
  scale: number
  duration: number
  delay: number
}

interface Star {
  id: number
  x: number
  y: number
  size: number
  duration: number
  delay: number
}

interface Petal {
  id: number
  x: number
  emoji: string
  duration: number
  delay: number
}

interface Balloon {
  id: number
  x: number
  y: number
  emoji: string
  duration: number
  popped: boolean
}

interface Animal {
  id: number
  x: number
  y: number
  emoji: string
  happy: boolean
  hover: boolean
}

interface ClickEffect {
  id: number
  x: number
  y: number
  emoji: string
}

// ==================== 响应式数据 ====================
const clouds = ref<Cloud[]>([])
const stars = ref<Star[]>([])
const petals = ref<Petal[]>([])
const balloons = ref<Balloon[]>([])
const animals = ref<Animal[]>([])
const clickEffects = ref<ClickEffect[]>([])
const mouseX = ref(0)
const mouseY = ref(0)

let nextId = 0

// ==================== 初始化装饰元素 ====================
const initClouds = () => {
  clouds.value = Array.from({ length: 8 }, () => ({
    id: nextId++,
    x: Math.random() * 100,
    y: Math.random() * 60,
    scale: 0.5 + Math.random() * 0.8,
    duration: 20 + Math.random() * 30,
    delay: Math.random() * 10
  }))
}

const initStars = () => {
  stars.value = Array.from({ length: 15 }, () => ({
    id: nextId++,
    x: Math.random() * 100,
    y: Math.random() * 100,
    size: 16 + Math.random() * 16,
    duration: 2 + Math.random() * 3,
    delay: Math.random() * 5
  }))
}

const initPetals = () => {
  const petalEmojis = ['🌸', '🌺', '🍃', '🍂', '🌼', '🌻']
  petals.value = Array.from({ length: 12 }, () => ({
    id: nextId++,
    x: Math.random() * 100,
    emoji: petalEmojis[Math.floor(Math.random() * petalEmojis.length)]!,
    duration: 8 + Math.random() * 8,
    delay: Math.random() * 10
  }))
}

const initBalloons = () => {
  const balloonEmojis = ['🎈', '🎈', '🎈', '🎈', '🎈']
  const colors = ['#FF6B9D', '#C44569', '#FFC312', '#12CBC4', '#A3CB38']
  
  balloons.value = Array.from({ length: 5 }, (_, i) => ({
    id: nextId++,
    x: 100 + i * 200 + Math.random() * 100,
    y: window.innerHeight - 100,
    emoji: balloonEmojis[i]!,
    duration: 3 + Math.random() * 2,
    popped: false
  }))
}

const initAnimals = () => {
  const animalEmojis = ['🐱', '🐶', '🐰', '🐻', '🐼', '🦊']
  animals.value = Array.from({ length: 6 }, (_, i) => ({
    id: nextId++,
    x: 10 + i * 15,
    y: 5,
    emoji: animalEmojis[i]!,
    happy: false,
    hover: false
  }))
}

// ==================== 交互功能 ====================
const popBalloon = (balloon: Balloon) => {
  if (balloon.popped) return
  
  balloon.popped = true
  
  // 创建爆炸特效
  createClickEffect(balloon.x, balloon.y, '💥')
  
  // 2秒后重新生成气球
  setTimeout(() => {
    balloon.popped = false
    balloon.y = window.innerHeight - 100
  }, 2000)
}

const petAnimal = (animal: Animal) => {
  animal.happy = true
  
  // 1.5秒后恢复
  setTimeout(() => {
    animal.happy = false
  }, 1500)
}

const createClickEffect = (x: number, y: number, emoji: string) => {
  const effect: ClickEffect = {
    id: nextId++,
    x,
    y,
    emoji
  }
  
  clickEffects.value.push(effect)
  
  // 1秒后移除特效
  setTimeout(() => {
    const index = clickEffects.value.findIndex(e => e.id === effect.id)
    if (index > -1) {
      clickEffects.value.splice(index, 1)
    }
  }, 1000)
}

// ==================== 鼠标跟随（节流） ====================
let mouseMoveRafId: number | null = null
const handleMouseMove = (e: MouseEvent) => {
  if (mouseMoveRafId !== null) return
  mouseMoveRafId = requestAnimationFrame(() => {
    mouseX.value = e.clientX
    mouseY.value = e.clientY
    mouseMoveRafId = null
  })
}

// 点击背景产生特效
const handleClick = (e: MouseEvent) => {
  const emojis = ['✨', '💫', '⭐', '🌟', '💖', '💝', '🌈']
  const emoji = emojis[Math.floor(Math.random() * emojis.length)]!
  createClickEffect(e.clientX, e.clientY, emoji)
}

// ==================== 生命周期 ====================
onMounted(() => {
  initClouds()
  initStars()
  initPetals()
  initBalloons()
  initAnimals()
  
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('click', handleClick)
})

onUnmounted(() => {
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('click', handleClick)
  if (mouseMoveRafId !== null) {
    cancelAnimationFrame(mouseMoveRafId)
  }
})
</script>

<style scoped>
/* ==================== 主容器 ==================== */
.cute-background {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: -10;
  overflow: hidden;
}

/* 中心区域遮罩 - 让背景元素在内容区域淡化 */
.cute-background::after {
  content: '';
  position: absolute;
  top: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 90%;
  max-width: 1400px;
  height: 100%;
  background: radial-gradient(
    ellipse at center,
    rgba(255, 255, 255, 0.3) 0%,
    rgba(255, 255, 255, 0.1) 40%,
    transparent 70%
  );
  pointer-events: none;
  z-index: 1;
}

:global(.dark) .cute-background::after {
  background: radial-gradient(
    ellipse at center,
    rgba(0, 0, 0, 0.4) 0%,
    rgba(0, 0, 0, 0.2) 40%,
    transparent 70%
  );
}

/* ==================== 背景层 ==================== */
.background-layer {
  position: absolute;
  inset: 0;
  /* 不对渐变背景做过渡，避免主题切换时的性能问题 */
}

/* 亮色模式：可爱粉嫩渐变 */
:global(html:not(.dark)) .background-layer {
  background: linear-gradient(135deg, 
    #FFE5EC 0%,
    #FFF0F5 20%,
    #E0F2FE 40%,
    #FCE7F3 60%,
    #FEF3C7 80%,
    #FFE4E6 100%
  );
}

/* 暗色模式：温柔夜空渐变 */
:global(.dark) .background-layer {
  background: linear-gradient(135deg, 
    #2D3748 0%,
    #4C51BF 30%,
    #5B21B6 60%,
    #1F2937 100%
  );
}

/* ==================== 装饰层 ==================== */
.decoration-layer {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

/* 云朵 */
.cloud {
  position: absolute;
  font-size: 3rem;
  opacity: 0.25;
  animation: float-horizontal linear infinite;
  filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.1)) blur(0.5px);
  transition: opacity 0.3s ease;
}

.cloud:hover {
  opacity: 0.5;
}

@keyframes float-horizontal {
  0% {
    transform: translateX(-100px) translateY(0);
  }
  50% {
    transform: translateX(calc(100vw + 100px)) translateY(-20px);
  }
  100% {
    transform: translateX(calc(100vw + 100px)) translateY(0);
  }
}

/* 星星 */
.star {
  position: absolute;
  animation: twinkle ease-in-out infinite;
  filter: drop-shadow(0 0 8px rgba(255, 215, 0, 0.6)) blur(0.5px);
  opacity: 0.3;
}

@keyframes twinkle {
  0%, 100% {
    opacity: 0.1;
    transform: scale(1);
  }
  50% {
    opacity: 0.4;
    transform: scale(1.2);
  }
}

/* 飘动的花瓣 */
.petal {
  position: absolute;
  font-size: 1.5rem;
  animation: fall-and-sway linear infinite;
  opacity: 0.3;
  filter: blur(0.5px);
}

@keyframes fall-and-sway {
  0% {
    transform: translateY(-100px) translateX(0) rotate(0deg);
    opacity: 0;
  }
  10% {
    opacity: 0.3;
  }
  90% {
    opacity: 0.3;
  }
  100% {
    transform: translateY(calc(100vh + 100px)) translateX(100px) rotate(360deg);
    opacity: 0;
  }
}

/* ==================== 可交互层 ==================== */
.interactive-layer {
  position: absolute;
  inset: 0;
}

/* 气球 */
.balloon {
  position: absolute;
  cursor: pointer;
  animation: float-up ease-in-out infinite;
  transition: transform 0.2s ease, opacity 0.3s ease, filter 0.3s ease;
  opacity: 0.4;
  filter: blur(0.3px);
}

.balloon:hover {
  transform: scale(1.2);
  opacity: 0.9;
  filter: blur(0);
}

.balloon-emoji {
  font-size: 3rem;
  display: block;
  filter: drop-shadow(0 4px 8px rgba(0, 0, 0, 0.2));
}

.balloon-string {
  position: absolute;
  top: 100%;
  left: 50%;
  width: 2px;
  height: 60px;
  background: linear-gradient(to bottom, rgba(0, 0, 0, 0.3), transparent);
  transform: translateX(-50%);
}

.balloon-popped {
  animation: pop 0.3s ease-out forwards;
  pointer-events: none;
}

@keyframes float-up {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-30px);
  }
}

@keyframes pop {
  0% {
    transform: scale(1);
    opacity: 1;
  }
  50% {
    transform: scale(1.5);
    opacity: 0.5;
  }
  100% {
    transform: scale(0);
    opacity: 0;
  }
}

/* 小动物 */
.animal {
  position: absolute;
  font-size: 3rem;
  cursor: pointer;
  transition: transform 0.3s ease, opacity 0.3s ease, filter 0.3s ease;
  animation: bounce 2s ease-in-out infinite;
  opacity: 0.4;
  filter: blur(0.3px);
}

.animal:hover {
  transform: scale(1.3) rotate(10deg);
  opacity: 0.9;
  filter: blur(0);
}

.animal-emoji {
  display: block;
  filter: drop-shadow(0 4px 8px rgba(0, 0, 0, 0.2));
}

.animal-happy {
  animation: jump 0.5s ease-out;
}

@keyframes bounce {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-10px);
  }
}

@keyframes jump {
  0% {
    transform: translateY(0) scale(1);
  }
  50% {
    transform: translateY(-30px) scale(1.2);
  }
  100% {
    transform: translateY(0) scale(1);
  }
}

/* 爱心爆发效果 */
.love-burst {
  position: absolute;
  top: -20px;
  left: 50%;
  transform: translateX(-50%);
}

.love-particle {
  position: absolute;
  font-size: 1.5rem;
  animation: burst 1s ease-out forwards;
}

.love-particle:nth-child(1) {
  animation-delay: 0s;
  --angle: 0deg;
}
.love-particle:nth-child(2) {
  animation-delay: 0.1s;
  --angle: 72deg;
}
.love-particle:nth-child(3) {
  animation-delay: 0.2s;
  --angle: 144deg;
}
.love-particle:nth-child(4) {
  animation-delay: 0.3s;
  --angle: 216deg;
}
.love-particle:nth-child(5) {
  animation-delay: 0.4s;
  --angle: 288deg;
}

@keyframes burst {
  0% {
    transform: translate(0, 0) scale(0);
    opacity: 1;
  }
  100% {
    transform: translate(
      calc(cos(var(--angle, 0deg)) * 50px),
      calc(sin(var(--angle, 0deg)) * 50px)
    ) scale(1);
    opacity: 0;
  }
}

/* ==================== 鼠标跟随 ==================== */
.mouse-follower {
  position: fixed;
  font-size: 1.5rem;
  pointer-events: none;
  transform: translate(-50%, -50%);
  animation: sparkle 1s ease-in-out infinite;
  z-index: 9999;
  filter: drop-shadow(0 0 8px rgba(255, 215, 0, 0.8));
}

@keyframes sparkle {
  0%, 100% {
    transform: translate(-50%, -50%) scale(1) rotate(0deg);
    opacity: 0.8;
  }
  50% {
    transform: translate(-50%, -50%) scale(1.3) rotate(180deg);
    opacity: 1;
  }
}

/* ==================== 点击特效 ==================== */
.click-effects {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 9998;
}

.click-effect {
  position: absolute;
  font-size: 2rem;
  animation: click-burst 1s ease-out forwards;
  transform: translate(-50%, -50%);
}

@keyframes click-burst {
  0% {
    transform: translate(-50%, -50%) scale(0) rotate(0deg);
    opacity: 1;
  }
  50% {
    transform: translate(-50%, -50%) scale(1.5) rotate(180deg);
    opacity: 1;
  }
  100% {
    transform: translate(-50%, -50%) scale(2) rotate(360deg);
    opacity: 0;
  }
}

/* ==================== 响应式调整 ==================== */
@media (max-width: 768px) {
  .cloud {
    font-size: 2rem;
  }
  
  .balloon-emoji,
  .animal-emoji {
    font-size: 2rem;
  }
  
  .star {
    font-size: 1rem;
  }
  
  .petal {
    font-size: 1rem;
  }
}

/* ==================== 暗色模式调整 ==================== */
:global(.dark) .cloud,
:global(.dark) .star,
:global(.dark) .petal {
  opacity: 0.35;
}

:global(.dark) .balloon-emoji,
:global(.dark) .animal-emoji {
  filter: drop-shadow(0 0 12px rgba(255, 255, 255, 0.3));
}

:global(.dark) .balloon,
:global(.dark) .animal {
  opacity: 0.5;
}

:global(.dark) .balloon:hover,
:global(.dark) .animal:hover {
  opacity: 0.9;
}
</style>
