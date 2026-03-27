<template>
  <div class="icon-system-example">
    <el-card class="example-card">
      <template #header>
        <h2>图标系统使用示例</h2>
        <p class="subtitle">参考若依框架的图标实现方式</p>
      </template>

      <!-- 1. SvgIcon 基础使用 -->
      <section class="example-section">
        <h3>1. SvgIcon 组件基础使用</h3>
        <div class="demo-box">
          <div class="demo-item">
            <SvgIcon icon-name="House" :size="24" />
            <span>默认大小</span>
          </div>
          <div class="demo-item">
            <SvgIcon icon-name="Coffee" :size="32" color="#409EFF" />
            <span>自定义大小和颜色</span>
          </div>
          <div class="demo-item">
            <SvgIcon icon-name="Star" :size="28" color="#F56C6C" />
            <span>星标图标</span>
          </div>
          <div class="demo-item">
            <SvgIcon icon-name="Bell" :size="24" color="#E6A23C" />
            <span>通知图标</span>
          </div>
        </div>
        <el-divider />
        <pre class="code-block">{{ code1 }}</pre>
      </section>

      <!-- 2. 图标选择器 -->
      <section class="example-section">
        <h3>2. IconSelector 图标选择器</h3>
        <div class="demo-box">
          <div class="demo-item">
            <IconSelector v-model="selectedIcon" />
            <span>当前选择: {{ selectedIcon || '未选择' }}</span>
          </div>
          <div v-if="selectedIcon" class="demo-item">
            <SvgIcon :icon-name="selectedIcon" :size="48" color="#67C23A" />
            <span>预览效果</span>
          </div>
        </div>
        <el-divider />
        <pre class="code-block">{{ code2 }}</pre>
      </section>

      <!-- 3. 在按钮中使用 -->
      <section class="example-section">
        <h3>3. 在 Element Plus 按钮中使用</h3>
        <div class="demo-box">
          <el-button type="primary">
            <SvgIcon icon-name="Plus" :size="16" style="margin-right: 4px" />
            新增
          </el-button>
          <el-button type="success">
            <SvgIcon icon-name="Edit" :size="16" style="margin-right: 4px" />
            编辑
          </el-button>
          <el-button type="danger">
            <SvgIcon icon-name="Delete" :size="16" style="margin-right: 4px" />
            删除
          </el-button>
          <el-button type="warning">
            <SvgIcon icon-name="Download" :size="16" style="margin-right: 4px" />
            下载
          </el-button>
        </div>
        <el-divider />
        <pre class="code-block">{{ code3 }}</pre>
      </section>

      <!-- 4. 分类标签中使用 -->
      <section class="example-section">
        <h3>4. 在分类标签中使用</h3>
        <div class="demo-box">
          <div
            v-for="cat in categories"
            :key="cat.id"
            class="category-demo"
          >
            <SvgIcon :icon-name="cat.icon" :size="20" />
            <span>{{ cat.name }}</span>
          </div>
        </div>
        <el-divider />
        <pre class="code-block">{{ code4 }}</pre>
      </section>

      <!-- 5. 图标网格展示 -->
      <section class="example-section">
        <h3>5. 常用图标展示</h3>
        <div class="icon-showcase">
          <div
            v-for="icon in showcaseIcons"
            :key="icon.value"
            class="showcase-item"
            :title="icon.label"
          >
            <SvgIcon :icon-name="icon.value" :size="24" />
            <span class="showcase-label">{{ icon.label }}</span>
          </div>
        </div>
      </section>

      <!-- 6. 动态图标 -->
      <section class="example-section">
        <h3>6. 动态图标切换</h3>
        <div class="demo-box">
          <el-select v-model="dynamicIcon" placeholder="选择图标">
            <el-option
              v-for="icon in showcaseIcons.slice(0, 10)"
              :key="icon.value"
              :label="icon.label"
              :value="icon.value"
            >
              <div style="display: flex; align-items: center; gap: 8px">
                <SvgIcon :icon-name="icon.value" :size="16" />
                <span>{{ icon.label }}</span>
              </div>
            </el-option>
          </el-select>
          <div v-if="dynamicIcon" class="dynamic-preview">
            <SvgIcon :icon-name="dynamicIcon" :size="64" color="#409EFF" />
          </div>
        </div>
        <el-divider />
        <pre class="code-block">{{ code5 }}</pre>
      </section>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import SvgIcon from '@/components/common/SvgIcon.vue';
import IconSelector from '@/components/common/IconSelector.vue';
import { availableIcons } from '@/utils/category-icons';

const selectedIcon = ref('House');
const dynamicIcon = ref('Coffee');

const categories = [
  { id: 1, name: '工作', icon: 'Briefcase' },
  { id: 2, name: '公告', icon: 'Bell' },
  { id: 3, name: '灵感', icon: 'MagicStick' },
  { id: 4, name: '闲聊', icon: 'ChatDotRound' },
  { id: 5, name: '学习', icon: 'Reading' },
  { id: 6, name: '生活', icon: 'Coffee' },
];

const showcaseIcons = availableIcons.slice(0, 24);

const code1 = `<SvgIcon icon-name="House" :size="24" />
<SvgIcon icon-name="Coffee" :size="32" color="#409EFF" />
<SvgIcon icon-name="Star" :size="28" color="#F56C6C" />`;

const code2 = `<IconSelector v-model="selectedIcon" />
<SvgIcon :icon-name="selectedIcon" :size="48" />`;

const code3 = `<el-button type="primary">
  <SvgIcon icon-name="Plus" :size="16" style="margin-right: 4px" />
  新增
</el-button>`;

const code4 = `<div class="category-tag">
  <SvgIcon :icon-name="category.icon" :size="20" />
  <span>{{ category.name }}</span>
</div>`;

const code5 = `<el-select v-model="dynamicIcon">
  <el-option :value="icon.value">
    <SvgIcon :icon-name="icon.value" :size="16" />
    {{ icon.label }}
  </el-option>
</el-select>`;
</script>

<style scoped>
.icon-system-example {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.example-card {
  margin-bottom: 20px;
}

.subtitle {
  margin-top: 8px;
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.example-section {
  margin-bottom: 32px;
}

.example-section h3 {
  margin-bottom: 16px;
  color: var(--el-text-color-primary);
  font-size: 16px;
  font-weight: 600;
}

.demo-box {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
  padding: 20px;
  background-color: var(--el-fill-color-light);
  border-radius: 8px;
  margin-bottom: 16px;
}

.demo-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.demo-item span {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.category-demo {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background-color: var(--el-color-primary-light-9);
  border-radius: 6px;
  color: var(--el-color-primary);
  font-weight: 500;
}

.icon-showcase {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(100px, 1fr));
  gap: 16px;
  padding: 20px;
  background-color: var(--el-fill-color-light);
  border-radius: 8px;
}

.showcase-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px;
  background-color: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
}

.showcase-item:hover {
  border-color: var(--el-color-primary);
  transform: translateY(-2px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.showcase-label {
  font-size: 11px;
  color: var(--el-text-color-secondary);
  text-align: center;
}

.dynamic-preview {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background-color: var(--el-fill-color-lighter);
  border-radius: 8px;
}

.code-block {
  padding: 16px;
  background-color: #282c34;
  color: #abb2bf;
  border-radius: 6px;
  font-size: 13px;
  line-height: 1.6;
  overflow-x: auto;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
}
</style>
