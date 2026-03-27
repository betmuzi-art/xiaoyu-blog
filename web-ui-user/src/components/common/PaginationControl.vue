<script setup lang="ts">
import { computed } from 'vue';

// Props 定义
interface Props {
  page: number;
  size: number;
  total: number;
}

const props = defineProps<Props>();

// Emits 定义
const emit = defineEmits<{
  change: [page: number];
}>();

// 计算总页数
const totalPages = computed(() => Math.ceil(props.total / props.size));

// 处理页码变化
const handlePageChange = (newPage: number) => {
  emit('change', newPage);
};

// 移动端加载更多
const handleLoadMore = () => {
  if (props.page * props.size < props.total) {
    emit('change', props.page + 1);
    // 滚动到顶部
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }
};

// 计算剩余条数
const remainingItems = computed(() => {
  return Math.min(props.size, props.total - props.page * props.size);
});

// 是否还有更多数据
const hasMore = computed(() => props.page * props.size < props.total);
</script>

<template>
  <div>
    <!-- PC 端分页 -->
    <div class="hidden md:flex justify-center">
      <el-pagination
        :current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next, jumper"
        @current-change="handlePageChange"
        background
        class="pagination-custom"
      />
    </div>

    <!-- 移动端加载更多按钮 -->
    <div class="md:hidden flex flex-col items-center gap-3">
      <div class="text-sm text-gray-500 dark:text-slate-400">
        第 {{ page }} 页 / 共 {{ totalPages }} 页 · 共 {{ total }} 条
      </div>
      <el-button
        v-if="hasMore"
        type="primary"
        size="large"
        @click="handleLoadMore"
        class="w-full py-4 rounded-xl shadow-sm"
      >
        加载更多 ({{ remainingItems }} 条)
      </el-button>
      <div v-else class="text-sm text-gray-400 dark:text-slate-500 py-2">
        已加载全部内容
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 分页样式 */
.pagination-custom {
  margin-top: 40px;
  padding: 20px 0;
}

:deep(.el-pagination) {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

/* 按钮基础样式 */
:deep(.el-pagination .btn-prev),
:deep(.el-pagination .btn-next),
:deep(.el-pagination .el-pager li) {
  min-width: 36px;
  height: 36px;
  line-height: 36px;
  background: white;
  border-radius: 10px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  border: 2px solid #e2e8f0;
  font-weight: 600;
  font-size: 14px;
  color: #64748b;
  margin: 0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.dark :deep(.el-pagination .btn-prev),
.dark :deep(.el-pagination .btn-next),
.dark :deep(.el-pagination .el-pager li) {
  background: rgba(30, 41, 59, 0.8);
  backdrop-filter: blur(12px);
  border-color: rgba(71, 85, 105, 0.6);
  color: #94a3b8;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.3);
}

/* 悬停效果 */
:deep(.el-pagination .btn-prev:not(.is-disabled):hover),
:deep(.el-pagination .btn-next:not(.is-disabled):hover),
:deep(.el-pagination .el-pager li:not(.is-active):hover) {
  transform: translateY(-3px) scale(1.05);
  box-shadow: 0 6px 16px rgba(244, 63, 94, 0.2);
  border-color: #f43f5e;
  color: #f43f5e;
  background: #fff1f2;
}

.dark :deep(.el-pagination .btn-prev:not(.is-disabled):hover),
.dark :deep(.el-pagination .btn-next:not(.is-disabled):hover),
.dark :deep(.el-pagination .el-pager li:not(.is-active):hover) {
  background: rgba(244, 63, 94, 0.15);
  border-color: #fb7185;
  color: #fda4af;
  box-shadow: 0 6px 16px rgba(251, 113, 133, 0.3);
}

/* 激活状态 */
:deep(.el-pagination .el-pager li.is-active) {
  background: linear-gradient(135deg, #f43f5e 0%, #ec4899 100%);
  color: white;
  border-color: transparent;
  box-shadow: 0 4px 12px rgba(244, 63, 94, 0.4), 0 0 0 4px rgba(244, 63, 94, 0.1);
  transform: scale(1.1);
  font-weight: 700;
}

.dark :deep(.el-pagination .el-pager li.is-active) {
  background: linear-gradient(135deg, #fb7185 0%, #f472b6 100%);
  box-shadow: 0 4px 12px rgba(251, 113, 133, 0.5), 0 0 0 4px rgba(251, 113, 133, 0.15);
}

/* 禁用状态 */
:deep(.el-pagination .btn-prev.is-disabled),
:deep(.el-pagination .btn-next.is-disabled) {
  opacity: 0.4;
  cursor: not-allowed;
  background: #f8fafc;
  border-color: #e2e8f0;
}

.dark :deep(.el-pagination .btn-prev.is-disabled),
.dark :deep(.el-pagination .btn-next.is-disabled) {
  background: rgba(30, 41, 59, 0.4);
  border-color: rgba(71, 85, 105, 0.3);
}

/* 跳转输入框 */
:deep(.el-pagination__jump) {
  margin-left: 12px;
  color: #64748b;
  font-weight: 500;
}

.dark :deep(.el-pagination__jump) {
  color: #94a3b8;
}

:deep(.el-pagination__editor) {
  background: white;
  border: 2px solid #e2e8f0;
  border-radius: 8px;
  transition: all 0.3s ease;
  font-weight: 600;
  color: #334155;
}

.dark :deep(.el-pagination__editor) {
  background: rgba(30, 41, 59, 0.8);
  border-color: rgba(71, 85, 105, 0.6);
  color: #e2e8f0;
}

:deep(.el-pagination__editor:focus) {
  border-color: #f43f5e;
  box-shadow: 0 0 0 3px rgba(244, 63, 94, 0.1);
}

.dark :deep(.el-pagination__editor:focus) {
  border-color: #fb7185;
  box-shadow: 0 0 0 3px rgba(251, 113, 133, 0.15);
}

:deep(.el-pagination__editor.el-input__inner) {
  height: 36px;
  line-height: 36px;
}

/* 总数显示 */
:deep(.el-pagination__total) {
  color: #64748b;
  font-weight: 600;
  font-size: 14px;
  margin-right: 12px;
  padding: 8px 16px;
  background: #f8fafc;
  border-radius: 8px;
  border: 2px solid #e2e8f0;
}

.dark :deep(.el-pagination__total) {
  color: #94a3b8;
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(71, 85, 105, 0.5);
}

/* 省略号 */
:deep(.el-pagination .el-pager .more) {
  color: #94a3b8;
  font-weight: 700;
}

.dark :deep(.el-pagination .el-pager .more) {
  color: #64748b;
}

/* 响应式调整 */
@media (max-width: 640px) {
  .pagination-custom {
    margin-top: 24px;
    padding: 16px 0;
  }
  
  :deep(.el-pagination .btn-prev),
  :deep(.el-pagination .btn-next),
  :deep(.el-pagination .el-pager li) {
    min-width: 32px;
    height: 32px;
    line-height: 32px;
    font-size: 13px;
  }
  
  :deep(.el-pagination__total) {
    font-size: 12px;
    padding: 6px 12px;
  }
  
  :deep(.el-pagination__jump) {
    font-size: 12px;
  }
}
</style>
