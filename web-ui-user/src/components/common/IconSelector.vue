<template>
  <div class="icon-selector">
    <el-popover
      :visible="visible"
      placement="bottom-start"
      :width="480"
      trigger="click"
      @update:visible="handleVisibleChange"
    >
      <template #reference>
        <div class="icon-selector-trigger" @click="visible = !visible">
          <SvgIcon
            v-if="modelValue"
            :icon-name="modelValue"
            :size="24"
            class="selected-icon"
          />
          <el-icon v-else :size="24" class="placeholder-icon">
            <component :is="getIconComponent('Picture')" />
          </el-icon>
          <span class="trigger-text">{{ modelValue || '选择图标' }}</span>
          <el-icon class="arrow-icon">
            <component :is="getIconComponent('ArrowDown')" />
          </el-icon>
        </div>
      </template>

      <div class="icon-selector-panel">
        <!-- 搜索框 -->
        <div class="search-box">
          <el-input
            v-model="searchText"
            placeholder="搜索图标..."
            clearable
            :prefix-icon="getIconComponent('Search')"
          />
        </div>

        <!-- 分类标签 -->
        <div class="category-tabs">
          <el-tag
            v-for="cat in categories"
            :key="cat"
            :type="selectedCategory === cat ? 'primary' : 'info'"
            :effect="selectedCategory === cat ? 'dark' : 'plain'"
            class="category-tab"
            @click="selectedCategory = cat"
          >
            {{ cat }}
          </el-tag>
        </div>

        <!-- 图标网格 -->
        <div class="icon-grid">
          <div
            v-for="icon in filteredIcons"
            :key="icon.value"
            :class="['icon-item', { active: modelValue === icon.value }]"
            :title="icon.label"
            @click="selectIcon(icon.value)"
          >
            <SvgIcon :icon-name="icon.value" :size="24" />
            <span class="icon-label">{{ icon.label }}</span>
          </div>
        </div>

        <!-- 空状态 -->
        <el-empty
          v-if="filteredIcons.length === 0"
          description="未找到匹配的图标"
          :image-size="80"
        />
      </div>
    </el-popover>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { availableIcons, iconsByCategory, getIconComponent } from '@/utils/category-icons';
import SvgIcon from './SvgIcon.vue';

interface Props {
  modelValue?: string;
}

interface Emits {
  (e: 'update:modelValue', value: string): void;
  (e: 'change', value: string): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const visible = ref(false);
const searchText = ref('');
const selectedCategory = ref('全部');

// 分类列表
const categories = computed(() => {
  return ['全部', ...Object.keys(iconsByCategory)];
});

// 过滤后的图标列表
const filteredIcons = computed(() => {
  let icons = availableIcons;

  // 按分类过滤
  if (selectedCategory.value !== '全部') {
    icons = iconsByCategory[selectedCategory.value] || [];
  }

  // 按搜索文本过滤
  if (searchText.value) {
    const search = searchText.value.toLowerCase();
    icons = icons.filter(
      (icon) =>
        icon.label.toLowerCase().includes(search) ||
        icon.value.toLowerCase().includes(search)
    );
  }

  return icons;
});

// 选择图标
const selectIcon = (iconValue: string) => {
  emit('update:modelValue', iconValue);
  emit('change', iconValue);
  visible.value = false;
};

// 处理弹窗显示状态变化
const handleVisibleChange = (val: boolean) => {
  visible.value = val;
  if (!val) {
    searchText.value = '';
    selectedCategory.value = '全部';
  }
};
</script>

<style scoped>
.icon-selector {
  display: inline-block;
}

.icon-selector-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
  background-color: var(--el-bg-color);
}

.icon-selector-trigger:hover {
  border-color: var(--el-color-primary);
  background-color: var(--el-fill-color-light);
}

.selected-icon,
.placeholder-icon {
  color: var(--el-color-primary);
}

.trigger-text {
  flex: 1;
  font-size: 14px;
  color: var(--el-text-color-regular);
}

.arrow-icon {
  color: var(--el-text-color-placeholder);
  transition: transform 0.3s;
}

.icon-selector-panel {
  max-height: 480px;
  display: flex;
  flex-direction: column;
}

.search-box {
  margin-bottom: 12px;
}

.category-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.category-tab {
  cursor: pointer;
  user-select: none;
}

.icon-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 8px;
  max-height: 320px;
  overflow-y: auto;
  padding: 4px;
}

.icon-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 12px 8px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
  background-color: var(--el-bg-color);
}

.icon-item:hover {
  border-color: var(--el-color-primary);
  background-color: var(--el-fill-color-light);
  transform: translateY(-2px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.icon-item.active {
  border-color: var(--el-color-primary);
  background-color: var(--el-color-primary-light-9);
}

.icon-label {
  font-size: 11px;
  color: var(--el-text-color-secondary);
  text-align: center;
  line-height: 1.2;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 滚动条样式 */
.icon-grid::-webkit-scrollbar {
  width: 6px;
}

.icon-grid::-webkit-scrollbar-thumb {
  background-color: var(--el-border-color);
  border-radius: 3px;
}

.icon-grid::-webkit-scrollbar-thumb:hover {
  background-color: var(--el-border-color-dark);
}
</style>
