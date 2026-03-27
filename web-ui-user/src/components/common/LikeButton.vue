<script setup lang="ts">
import { ref, computed } from 'vue';
import { Heart } from 'lucide-vue-next';

const props = defineProps<{
  isLiked: boolean;
  count: number;
  size?: 'small' | 'medium' | 'large';
}>();

const emit = defineEmits(['click']);

const isAnimating = ref(false);
const particles = ref<Array<{ id: number; x: number; y: number; delay: number }>>([]);

const sizeClasses = computed(() => {
  switch (props.size) {
    case 'small':
      return {
        button: 'px-2 py-1',
        icon: 'w-3.5 h-3.5',
        text: 'text-xs'
      };
    case 'large':
      return {
        button: 'px-4 py-2',
        icon: 'w-6 h-6',
        text: 'text-base'
      };
    default: // medium
      return {
        button: 'px-3 py-1.5',
        icon: 'w-4 h-4',
        text: 'text-sm'
      };
  }
});

const handleClick = (event: MouseEvent) => {
  event.stopPropagation();
  
  // 触发动画
  isAnimating.value = true;
  
  // 如果是点赞（不是取消点赞），创建粒子效果
  if (!props.isLiked) {
    createParticles();
  }
  
  // 发射点击事件
  emit('click');
  
  // 重置动画状态
  setTimeout(() => {
    isAnimating.value = false;
  }, 600);
};

const createParticles = () => {
  const newParticles = [];
  const particleCount = 8;
  
  for (let i = 0; i < particleCount; i++) {
    const angle = (Math.PI * 2 * i) / particleCount;
    const distance = 30 + Math.random() * 20;
    
    newParticles.push({
      id: Date.now() + i,
      x: Math.cos(angle) * distance,
      y: Math.sin(angle) * distance,
      delay: i * 30
    });
  }
  
  particles.value = newParticles;
  
  // 清除粒子
  setTimeout(() => {
    particles.value = [];
  }, 1000);
};
</script>

<template>
  <button
    @click="handleClick"
    :class="[
      'like-button relative flex items-center gap-1.5 rounded-full transition-all duration-300',
      sizeClasses.button,
      isLiked 
        ? 'text-red-500 bg-red-50 hover:bg-red-100 shadow-sm' 
        : 'text-gray-400 hover:bg-gray-100 hover:text-gray-600',
      isAnimating && 'scale-110'
    ]"
  >
    <!-- 粒子效果 -->
    <div 
      v-for="particle in particles" 
      :key="particle.id"
      class="particle"
      :style="{
        '--x': `${particle.x}px`,
        '--y': `${particle.y}px`,
        animationDelay: `${particle.delay}ms`
      }"
    />
    
    <!-- 点赞波纹效果 -->
    <div 
      v-if="isAnimating && !isLiked" 
      class="ripple"
    />
    
    <!-- 心形图标 -->
    <Heart 
      :class="[
        sizeClasses.icon,
        'transition-all duration-300',
        isLiked ? 'fill-current' : '',
        isAnimating && !isLiked ? 'animate-heart-beat' : '',
        isAnimating && isLiked ? 'animate-heart-break' : ''
      ]" 
    />
    
    <!-- 点赞数 -->
    <span 
      :class="[
        sizeClasses.text,
        'font-bold transition-all duration-300',
        isAnimating && 'scale-125'
      ]"
    >
      {{ count }}
    </span>
    
    <!-- 点赞时的 +1 动画 -->
    <span 
      v-if="isAnimating && !isLiked"
      class="plus-one"
    >
      +1
    </span>
  </button>
</template>

<style scoped>
.like-button {
  position: relative;
  overflow: visible;
}

/* 粒子效果 */
.particle {
  position: absolute;
  width: 4px;
  height: 4px;
  background: linear-gradient(135deg, #ef4444, #f97316);
  border-radius: 50%;
  pointer-events: none;
  animation: particle-burst 0.6s ease-out forwards;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

@keyframes particle-burst {
  0% {
    opacity: 1;
    transform: translate(-50%, -50%) scale(1);
  }
  100% {
    opacity: 0;
    transform: translate(
      calc(-50% + var(--x)), 
      calc(-50% + var(--y))
    ) scale(0);
  }
}

/* 波纹效果 */
.ripple {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  background: rgba(239, 68, 68, 0.3);
  transform: translate(-50%, -50%);
  animation: ripple-effect 0.6s ease-out;
  pointer-events: none;
}

@keyframes ripple-effect {
  0% {
    transform: translate(-50%, -50%) scale(1);
    opacity: 1;
  }
  100% {
    transform: translate(-50%, -50%) scale(2.5);
    opacity: 0;
  }
}

/* 心跳动画（点赞时） */
@keyframes heart-beat {
  0%, 100% {
    transform: scale(1);
  }
  15% {
    transform: scale(1.3);
  }
  30% {
    transform: scale(1.1);
  }
  45% {
    transform: scale(1.25);
  }
  60% {
    transform: scale(1.15);
  }
}

.animate-heart-beat {
  animation: heart-beat 0.6s ease-in-out;
}

/* 心碎动画（取消点赞时） */
@keyframes heart-break {
  0% {
    transform: scale(1);
    opacity: 1;
  }
  50% {
    transform: scale(0.8) rotate(-10deg);
    opacity: 0.5;
  }
  100% {
    transform: scale(1) rotate(0deg);
    opacity: 1;
  }
}

.animate-heart-break {
  animation: heart-break 0.4s ease-in-out;
}

/* +1 动画 */
.plus-one {
  position: absolute;
  top: -20px;
  right: -10px;
  font-size: 12px;
  font-weight: bold;
  color: #ef4444;
  animation: plus-one-float 0.8s ease-out forwards;
  pointer-events: none;
}

@keyframes plus-one-float {
  0% {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
  100% {
    opacity: 0;
    transform: translateY(-30px) scale(1.5);
  }
}

/* 悬停效果增强 */
.like-button:hover {
  transform: translateY(-2px);
}

.like-button:active {
  transform: translateY(0) scale(0.95);
}

/* 已点赞状态的脉冲效果 */
.like-button.text-red-500 {
  animation: subtle-pulse 2s ease-in-out infinite;
}

@keyframes subtle-pulse {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(239, 68, 68, 0.4);
  }
  50% {
    box-shadow: 0 0 0 4px rgba(239, 68, 68, 0);
  }
}
</style>
