<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue';
import { Tag } from 'lucide-vue-next';

interface TagItem {
  tag: string;
  count: number;
}

interface Props {
  tags: TagItem[];
  selectedTag?: string;
  radius?: number;
}

const props = withDefaults(defineProps<Props>(), {
  radius: 150
});

const emit = defineEmits<{
  (e: 'select', tag: string): void;
}>();

interface TagPosition {
  tag: string;
  count: number;
  x: number;
  y: number;
  z: number;
  scale: number;
  opacity: number;
}

const containerRef = ref<HTMLElement | null>(null);
const tagPositions = ref<TagPosition[]>([]);
const isHovering = ref(false);
const mouseX = ref(0);
const mouseY = ref(0);
let animationId: number | null = null;
let angleX = 0;
let angleY = 0;
let speedX = 0.003;
let speedY = 0.002;

// 初始化标签位置（球面分布）
const initTagPositions = () => {
  const tags = props.tags;
  const radius = props.radius;
  const positions: TagPosition[] = [];
  
  // 使用黄金螺旋算法均匀分布在球面上
  const goldenAngle = Math.PI * (3 - Math.sqrt(5));
  
  tags.forEach((item, i) => {
    const y = 1 - (i / (tags.length - 1)) * 2;
    const radiusAtY = Math.sqrt(1 - y * y);
    const theta = goldenAngle * i;
    
    const x = Math.cos(theta) * radiusAtY;
    const z = Math.sin(theta) * radiusAtY;
    
    positions.push({
      tag: item.tag,
      count: item.count,
      x: x * radius,
      y: y * radius,
      z: z * radius,
      scale: 1,
      opacity: 1
    });
  });
  
  tagPositions.value = positions;
};

// 旋转标签
const rotateTag = (pos: TagPosition, angleX: number, angleY: number) => {
  // 绕 Y 轴旋转
  const cosY = Math.cos(angleY);
  const sinY = Math.sin(angleY);
  const x1 = pos.x * cosY - pos.z * sinY;
  const z1 = pos.z * cosY + pos.x * sinY;
  
  // 绕 X 轴旋转
  const cosX = Math.cos(angleX);
  const sinX = Math.sin(angleX);
  const y1 = pos.y * cosX - z1 * sinX;
  const z2 = z1 * cosX + pos.y * sinX;
  
  return { x: x1, y: y1, z: z2 };
};

// 计算标签样式
const getTagStyle = (pos: TagPosition) => {
  const rotated = rotateTag(pos, angleX, angleY);
  
  // 透视投影
  const perspective = 800;
  const scale = perspective / (perspective + rotated.z);
  const opacity = (rotated.z + props.radius) / (2 * props.radius);
  
  return {
    transform: `translate(-50%, -50%) translate(${rotated.x}px, ${rotated.y}px) scale(${scale})`,
    opacity: Math.max(0.4, Math.min(1, opacity)),
    zIndex: Math.round(rotated.z)
  };
};

// 动画循环（直接操作 DOM style，绕过 Vue 响应式系统，避免每帧触发 diff）
const animate = () => {
  if (isHovering.value) {
    const rect = containerRef.value?.getBoundingClientRect();
    if (rect) {
      const centerX = rect.left + rect.width / 2;
      const centerY = rect.top + rect.height / 2;
      const deltaX = (mouseX.value - centerX) / rect.width;
      const deltaY = (mouseY.value - centerY) / rect.height;
      
      angleY += deltaX * 0.015;
      angleX += deltaY * 0.015;
    }
  } else {
    angleY += speedY;
    angleX += speedX;
  }
  
  // 直接操作 DOM style，不触发 Vue 响应式更新
  const container = containerRef.value;
  if (container) {
    const buttons = container.querySelectorAll('.tag-item') as NodeListOf<HTMLElement>;
    tagPositions.value.forEach((pos, i) => {
      const rotated = rotateTag(pos, angleX, angleY);
      const perspective = 800;
      const scale = perspective / (perspective + rotated.z);
      const opacity = Math.max(0.4, Math.min(1, (rotated.z + props.radius) / (2 * props.radius)));
      
      if (buttons[i]) {
        buttons[i].style.transform = `translate(-50%, -50%) translate(${rotated.x}px, ${rotated.y}px) scale(${scale})`;
        buttons[i].style.opacity = String(opacity);
        buttons[i].style.zIndex = String(Math.round(rotated.z));
      }
    });
  }
  
  animationId = requestAnimationFrame(animate);
};

// 鼠标移动处理
const handleMouseMove = (e: MouseEvent) => {
  mouseX.value = e.clientX;
  mouseY.value = e.clientY;
};

// 鼠标进入
const handleMouseEnter = () => {
  isHovering.value = true;
};

// 鼠标离开
const handleMouseLeave = () => {
  isHovering.value = false;
};

// 点击标签
const handleTagClick = (tag: string) => {
  emit('select', tag);
};

// 判断是否为选中的标签
const isSelected = (tag: string) => {
  return props.selectedTag === tag;
};

// 获取标签大小（根据count）
const getTagSize = (count: number) => {
  const maxCount = Math.max(...props.tags.map(t => t.count));
  const minSize = 0.8;
  const maxSize = 1.3;
  return minSize + (count / maxCount) * (maxSize - minSize);
};

onMounted(() => {
  initTagPositions();
  animate();
  
  if (containerRef.value) {
    containerRef.value.addEventListener('mousemove', handleMouseMove);
    containerRef.value.addEventListener('mouseenter', handleMouseEnter);
    containerRef.value.addEventListener('mouseleave', handleMouseLeave);
  }
});

onUnmounted(() => {
  if (animationId !== null) {
    cancelAnimationFrame(animationId);
  }
  
  if (containerRef.value) {
    containerRef.value.removeEventListener('mousemove', handleMouseMove);
    containerRef.value.removeEventListener('mouseenter', handleMouseEnter);
    containerRef.value.removeEventListener('mouseleave', handleMouseLeave);
  }
});
</script>

<template>
  <div 
    ref="containerRef"
    class="tag-sphere-container"
    :style="{ height: `${radius * 2 + 80}px` }"
  >
    <div class="tag-sphere" :style="{ width: '100%', height: '100%' }">
      <button
        v-for="(pos, index) in tagPositions"
        :key="`${pos.tag}-${index}`"
        @click="handleTagClick(pos.tag)"
        :style="{
          ...getTagStyle(pos),
          fontSize: `${getTagSize(pos.count) * 0.875}rem`
        }"
        :class="[
          'tag-item',
          isSelected(pos.tag) ? 'tag-selected' : 'tag-normal'
        ]"
      >
        <Tag class="w-3 h-3" />
        <span>{{ pos.tag }}</span>
        <span class="tag-count">{{ pos.count }}</span>
      </button>
    </div>
  </div>
</template>

<style scoped>
.tag-sphere-container {
  position: relative;
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  user-select: none;
  cursor: grab;
  overflow: hidden;
}

.tag-sphere-container:active {
  cursor: grabbing;
}

.tag-sphere {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.tag-item {
  position: absolute;
  top: 50%;
  left: 50%;
  display: inline-flex;
  align-items: center;
  gap: 0.375rem;
  padding: 0.5rem 0.75rem;
  border-radius: 0.5rem;
  font-weight: 500;
  transition: background 0.2s ease, color 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;
  white-space: nowrap;
  cursor: pointer;
  border: 1px solid;
  will-change: transform, opacity;
  pointer-events: auto;
}

.tag-normal {
  background: rgba(243, 244, 246, 0.9);
  color: #374151;
  border-color: #e5e7eb;
}

.dark .tag-normal {
  background: rgba(51, 65, 85, 0.8);
  color: #cbd5e1;
  border-color: rgba(71, 85, 105, 0.5);
}

.tag-normal:hover {
  background: rgba(255, 241, 242, 0.95);
  color: #f43f5e;
  border-color: #fecdd3;
  box-shadow: 0 4px 12px rgba(244, 63, 94, 0.2);
}

.dark .tag-normal:hover {
  background: rgba(79, 70, 229, 0.3);
  color: #a5b4fc;
  border-color: rgba(99, 102, 241, 0.5);
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.3);
}

.tag-selected {
  background: linear-gradient(135deg, #f43f5e 0%, #ec4899 100%);
  color: white;
  border-color: transparent;
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.4);
}

.dark .tag-selected {
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.5);
}

.tag-count {
  padding: 0.125rem 0.375rem;
  border-radius: 0.25rem;
  font-size: 0.75rem;
  font-weight: 700;
}

.tag-normal .tag-count {
  background: rgba(229, 231, 235, 0.8);
  color: #6b7280;
}

.dark .tag-normal .tag-count {
  background: rgba(71, 85, 105, 0.8);
  color: #94a3b8;
}

.tag-selected .tag-count {
  background: rgba(255, 255, 255, 0.2);
  color: white;
}
</style>
