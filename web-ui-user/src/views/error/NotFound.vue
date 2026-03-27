<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, House, SearchX } from 'lucide-vue-next'
import StatusPage from '@/components/common/StatusPage.vue'

const router = useRouter()
const route = useRoute()

const goBack = () => {
  if (window.history.length > 1) {
    router.back()
    return
  }

  router.push('/')
}
</script>

<template>
  <StatusPage
    code="404"
    title="页面未找到"
    description="你访问的页面不存在，可能已经被移动、删除，或者链接地址写错了。"
  >
    <template #icon>
      <SearchX class="w-8 h-8" />
    </template>

    <p class="status-path">当前地址：{{ route.fullPath }}</p>

    <template #actions>
      <el-button @click="goBack">
        <ArrowLeft class="w-4 h-4 mr-1" />
        返回上一页
      </el-button>
      <el-button type="primary" @click="router.push('/')">
        <House class="w-4 h-4 mr-1" />
        返回首页
      </el-button>
    </template>
  </StatusPage>
</template>

<style scoped>
.status-path {
  margin: 0;
  color: #64748b;
  font-size: 0.875rem;
  word-break: break-all;
}

.dark .status-path {
  color: #94a3b8;
}
</style>
