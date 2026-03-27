<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, GitCompareArrows } from 'lucide-vue-next'
import { extractApiData } from '@/utils/api-helper'
import { getVersionDiff, type VersionDiffVO, type DiffLine } from '@/api/content/version-history'

const route = useRoute()
const router = useRouter()

// 路由参数
const contentType = computed(() => route.params.contentType as string)
const contentId = computed(() => Number(route.params.contentId))
const fromVersion = computed(() => Number(route.query.from))
const toVersion = computed(() => Number(route.query.to))

// 数据
const diffData = ref<VersionDiffVO | null>(null)
const loading = ref(false)
const error = ref(false)

// diff 为空判断
const isDiffEmpty = computed(() => {
  if (!diffData.value) return false
  return diffData.value.diffLines.length === 0
})

// 加载 diff 数据
const loadDiff = async () => {
  loading.value = true
  error.value = false
  try {
    const res = await getVersionDiff(
      contentType.value,
      contentId.value,
      fromVersion.value,
      toVersion.value
    )
    diffData.value = extractApiData(res)
  } catch (e) {
    console.error('加载版本对比失败:', e)
    ElMessage.error('加载版本对比失败')
    error.value = true
  } finally {
    loading.value = false
  }
}

// 获取行的背景样式类
const getLineClass = (line: DiffLine): string => {
  switch (line.changeType) {
    case 'DELETE':
      return 'bg-red-50 dark:bg-red-900/20'
    case 'INSERT':
      return 'bg-green-50 dark:bg-green-900/20'
    default:
      return ''
  }
}

// 获取行号列的文字颜色
const getLineNumberClass = (line: DiffLine): string => {
  switch (line.changeType) {
    case 'DELETE':
      return 'text-red-400 dark:text-red-500'
    case 'INSERT':
      return 'text-green-400 dark:text-green-500'
    default:
      return 'text-gray-400 dark:text-slate-500'
  }
}

// 获取变更标记符号
const getChangeMarker = (line: DiffLine): string => {
  switch (line.changeType) {
    case 'DELETE':
      return '-'
    case 'INSERT':
      return '+'
    default:
      return ' '
  }
}

// 返回版本历史列表
const goBack = () => {
  router.push(`/version-history/${contentType.value}/${contentId.value}`)
}

onMounted(() => {
  loadDiff()
})
</script>

<template>
  <div class="min-h-screen pb-12">
    <!-- 顶部 -->
    <div class="bg-white dark:bg-slate-800/60 border-b border-gray-100 dark:border-slate-700/50">
      <div class="max-w-4xl mx-auto px-4 sm:px-6 py-6">
        <button
          @click="goBack"
          class="flex items-center gap-2 px-3 py-1.5 mb-4 text-gray-500 dark:text-slate-400 hover:text-gray-700 dark:hover:text-slate-200 hover:bg-gray-100 dark:hover:bg-slate-700 rounded-lg transition-all text-sm"
        >
          <ArrowLeft class="w-4 h-4" />
          <span>返回版本历史</span>
        </button>

        <div class="flex items-center gap-3 mb-2">
          <div class="p-2 bg-purple-100 dark:bg-purple-900/30 rounded-xl">
            <GitCompareArrows class="w-6 h-6 text-purple-600 dark:text-purple-400" />
          </div>
          <h1 class="text-2xl font-bold text-gray-900 dark:text-white">版本对比</h1>
        </div>
        <p class="text-gray-500 dark:text-slate-400 text-sm">
          {{ contentType === 'article' ? '文章' : '留言' }} #{{ contentId }}：版本 {{ fromVersion }} → 版本 {{ toVersion }}
        </p>
      </div>
    </div>

    <!-- 内容区域 -->
    <div class="max-w-4xl mx-auto px-4 sm:px-6 mt-6">
      <!-- 加载中 -->
      <div v-if="loading" class="space-y-2">
        <div v-for="i in 8" :key="i" class="animate-pulse flex gap-2">
          <div class="w-10 h-5 bg-gray-200 dark:bg-slate-700 rounded" />
          <div class="w-10 h-5 bg-gray-200 dark:bg-slate-700 rounded" />
          <div class="flex-1 h-5 bg-gray-200 dark:bg-slate-700 rounded" />
        </div>
      </div>

      <!-- 加载失败 -->
      <div v-else-if="error" class="text-center py-20">
        <div class="inline-flex items-center justify-center w-20 h-20 bg-red-50 dark:bg-red-900/20 rounded-full mb-4">
          <GitCompareArrows class="w-10 h-10 text-red-300 dark:text-red-600" />
        </div>
        <h3 class="text-lg font-bold text-gray-900 dark:text-white mb-2">加载失败</h3>
        <p class="text-gray-500 dark:text-slate-400 text-sm mb-4">版本对比数据加载失败，请重试</p>
        <button
          @click="loadDiff"
          class="px-4 py-2 text-sm font-medium bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
        >
          重试
        </button>
      </div>

      <!-- 内容相同 -->
      <div v-else-if="isDiffEmpty" class="text-center py-20">
        <div class="inline-flex items-center justify-center w-20 h-20 bg-green-50 dark:bg-green-900/20 rounded-full mb-4">
          <GitCompareArrows class="w-10 h-10 text-green-300 dark:text-green-600" />
        </div>
        <h3 class="text-lg font-bold text-gray-900 dark:text-white mb-2">两个版本内容相同</h3>
        <p class="text-gray-500 dark:text-slate-400 text-sm">版本 {{ fromVersion }} 和版本 {{ toVersion }} 之间没有差异</p>
      </div>

      <!-- Diff 内容 -->
      <div v-else-if="diffData" class="bg-white dark:bg-slate-800/60 rounded-xl border border-gray-100 dark:border-slate-700/50 overflow-hidden">
        <!-- Diff 表头 -->
        <div class="flex items-center gap-4 px-4 py-3 bg-gray-50 dark:bg-slate-800 border-b border-gray-100 dark:border-slate-700/50 text-xs text-gray-500 dark:text-slate-400 font-mono">
          <span class="w-10 text-center">v{{ diffData.fromVersion }}</span>
          <span class="w-10 text-center">v{{ diffData.toVersion }}</span>
          <span>内容</span>
        </div>

        <!-- Diff 行 -->
        <div class="divide-y divide-gray-50 dark:divide-slate-700/30 font-mono text-sm">
          <div
            v-for="(line, index) in diffData.diffLines"
            :key="index"
            :class="['flex items-stretch', getLineClass(line)]"
          >
            <!-- 旧版本行号 -->
            <div
              :class="['w-10 flex-shrink-0 text-right pr-2 py-1 select-none text-xs leading-5 border-r border-gray-100 dark:border-slate-700/30', getLineNumberClass(line)]"
            >
              {{ line.oldLineNumber ?? '' }}
            </div>
            <!-- 新版本行号 -->
            <div
              :class="['w-10 flex-shrink-0 text-right pr-2 py-1 select-none text-xs leading-5 border-r border-gray-100 dark:border-slate-700/30', getLineNumberClass(line)]"
            >
              {{ line.newLineNumber ?? '' }}
            </div>
            <!-- 变更标记 -->
            <div
              :class="['w-6 flex-shrink-0 text-center py-1 select-none text-xs leading-5 font-bold', getLineNumberClass(line)]"
            >
              {{ getChangeMarker(line) }}
            </div>
            <!-- 内容 -->
            <div class="flex-1 py-1 pr-4 whitespace-pre-wrap break-all text-gray-800 dark:text-slate-200 leading-5">{{ line.content }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
