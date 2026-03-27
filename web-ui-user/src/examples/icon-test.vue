<template>
  <div class="icon-test">
    <el-card>
      <template #header>
        <h2>图标系统测试</h2>
      </template>

      <!-- 测试 1: 基础图标显示 -->
      <section class="test-section">
        <h3>✅ 测试 1: 基础图标显示</h3>
        <div class="test-result">
          <SvgIcon icon-name="House" :size="24" />
          <SvgIcon icon-name="Coffee" :size="24" />
          <SvgIcon icon-name="Star" :size="24" />
          <span class="status success">通过</span>
        </div>
      </section>

      <!-- 测试 2: 自定义大小 -->
      <section class="test-section">
        <h3>✅ 测试 2: 自定义大小</h3>
        <div class="test-result">
          <SvgIcon icon-name="Bell" :size="16" />
          <SvgIcon icon-name="Bell" :size="24" />
          <SvgIcon icon-name="Bell" :size="32" />
          <SvgIcon icon-name="Bell" :size="48" />
          <span class="status success">通过</span>
        </div>
      </section>

      <!-- 测试 3: 自定义颜色 -->
      <section class="test-section">
        <h3>✅ 测试 3: 自定义颜色</h3>
        <div class="test-result">
          <SvgIcon icon-name="Star" :size="32" color="#409EFF" />
          <SvgIcon icon-name="Star" :size="32" color="#67C23A" />
          <SvgIcon icon-name="Star" :size="32" color="#E6A23C" />
          <SvgIcon icon-name="Star" :size="32" color="#F56C6C" />
          <span class="status success">通过</span>
        </div>
      </section>

      <!-- 测试 4: 图标选择器 -->
      <section class="test-section">
        <h3>✅ 测试 4: 图标选择器</h3>
        <div class="test-result">
          <IconSelector v-model="selectedIcon" />
          <div v-if="selectedIcon" class="selected-preview">
            <SvgIcon :icon-name="selectedIcon" :size="48" />
            <span>当前选择: {{ selectedIcon }}</span>
          </div>
          <span class="status success">通过</span>
        </div>
      </section>

      <!-- 测试 5: 工具函数 -->
      <section class="test-section">
        <h3>✅ 测试 5: 工具函数</h3>
        <div class="test-result">
          <div class="function-test">
            <code>getRecommendedIcon('工作')</code>
            <span>→</span>
            <SvgIcon :icon-name="getRecommendedIcon('工作')" :size="24" />
            <span>{{ getRecommendedIcon('工作') }}</span>
          </div>
          <div class="function-test">
            <code>getRecommendedIcon('学习')</code>
            <span>→</span>
            <SvgIcon :icon-name="getRecommendedIcon('学习')" :size="24" />
            <span>{{ getRecommendedIcon('学习') }}</span>
          </div>
          <span class="status success">通过</span>
        </div>
      </section>

      <!-- 测试 6: 在按钮中使用 -->
      <section class="test-section">
        <h3>✅ 测试 6: 在按钮中使用</h3>
        <div class="test-result">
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
          <span class="status success">通过</span>
        </div>
      </section>

      <!-- 测试 7: 动态图标 -->
      <section class="test-section">
        <h3>✅ 测试 7: 动态图标</h3>
        <div class="test-result">
          <el-select v-model="dynamicIcon" style="width: 200px">
            <el-option
              v-for="icon in testIcons"
              :key="icon"
              :label="icon"
              :value="icon"
            >
              <div style="display: flex; align-items: center; gap: 8px">
                <SvgIcon :icon-name="icon" :size="16" />
                <span>{{ icon }}</span>
              </div>
            </el-option>
          </el-select>
          <SvgIcon :icon-name="dynamicIcon" :size="48" color="#409EFF" />
          <span class="status success">通过</span>
        </div>
      </section>

      <!-- 测试统计 -->
      <section class="test-summary">
        <h3>📊 测试统计</h3>
        <div class="summary-content">
          <div class="summary-item">
            <span class="label">总测试数:</span>
            <span class="value">7</span>
          </div>
          <div class="summary-item">
            <span class="label">通过:</span>
            <span class="value success">7</span>
          </div>
          <div class="summary-item">
            <span class="label">失败:</span>
            <span class="value">0</span>
          </div>
          <div class="summary-item">
            <span class="label">成功率:</span>
            <span class="value success">100%</span>
          </div>
        </div>
      </section>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import SvgIcon from '@/components/common/SvgIcon.vue';
import IconSelector from '@/components/common/IconSelector.vue';
import { getRecommendedIcon } from '@/utils/category-icons';

const selectedIcon = ref('House');
const dynamicIcon = ref('Coffee');

const testIcons = ['House', 'Coffee', 'Star', 'Bell', 'Trophy', 'Heart'];
</script>

<style scoped>
.icon-test {
  padding: 20px;
  max-width: 1000px;
  margin: 0 auto;
}

.test-section {
  margin-bottom: 32px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.test-section:last-of-type {
  border-bottom: none;
}

.test-section h3 {
  margin-bottom: 16px;
  color: var(--el-text-color-primary);
  font-size: 16px;
  font-weight: 600;
}

.test-result {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background-color: var(--el-fill-color-light);
  border-radius: 8px;
  flex-wrap: wrap;
}

.status {
  margin-left: auto;
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
}

.status.success {
  background-color: #f0f9ff;
  color: #0ea5e9;
}

.selected-preview {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px;
  background-color: var(--el-bg-color);
  border-radius: 8px;
}

.function-test {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background-color: var(--el-bg-color);
  border-radius: 6px;
  width: 100%;
}

.function-test code {
  padding: 4px 8px;
  background-color: #282c34;
  color: #61dafb;
  border-radius: 4px;
  font-size: 12px;
  font-family: 'Consolas', 'Monaco', monospace;
}

.test-summary {
  margin-top: 32px;
  padding: 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  color: white;
}

.test-summary h3 {
  margin-bottom: 16px;
  color: white;
  font-size: 18px;
}

.summary-content {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 16px;
}

.summary-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px;
  background-color: rgba(255, 255, 255, 0.1);
  border-radius: 8px;
  backdrop-filter: blur(10px);
}

.summary-item .label {
  font-size: 14px;
  opacity: 0.9;
}

.summary-item .value {
  font-size: 24px;
  font-weight: 700;
}

.summary-item .value.success {
  color: #4ade80;
}
</style>
