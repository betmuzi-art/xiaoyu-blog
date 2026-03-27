<template>
  <div 
    :class="['level-badge', size, levelInfo?.currentLevelColor]"
    :title="`${levelInfo?.currentLevelName} - ${levelInfo?.currentPoints}积分`"
  >
    <span class="level-icon">{{ levelInfo?.currentLevelIcon }}</span>
    <span v-if="showName" class="level-name">{{ levelInfo?.currentLevelName }}</span>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { getUserLevelInfo, type UserLevelVO } from '@/api/user/user-level';
import { extractApiData } from '@/utils/api-helper';

const props = defineProps<{
  size?: 'small' | 'medium' | 'large';
  showName?: boolean;
}>();

const levelInfo = ref<UserLevelVO | null>(null);

const loadLevelInfo = async () => {
  try {
    const res = await getUserLevelInfo();
    levelInfo.value = extractApiData(res);
  } catch (error) {
    console.error('加载等级信息失败:', error);
  }
};

onMounted(() => {
  loadLevelInfo();
});
</script>

<style scoped>
.level-badge {
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.25rem 0.5rem;
  border-radius: 0.5rem;
  background: linear-gradient(135deg, var(--tw-gradient-stops));
  color: white;
  font-weight: 600;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  transition: all 0.2s;
}

.level-badge:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.15);
}

.level-badge.small {
  font-size: 0.75rem;
  padding: 0.125rem 0.375rem;
}

.level-badge.medium {
  font-size: 0.875rem;
}

.level-badge.large {
  font-size: 1rem;
  padding: 0.375rem 0.75rem;
}

.level-icon {
  font-size: 1.2em;
}

.level-name {
  white-space: nowrap;
}
</style>
