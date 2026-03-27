<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, RotateCcw, GitCompareArrows, History } from 'lucide-vue-next'
import { useUserStore } from '@/stores/user'
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper'
import {
  getVersionHistoryList,
  rollbackVersion,
  type ContentVersionVO
} from '@/api/content/version-history'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 路由参数
const contentType = computed(() => route.params.contentType as string)
const contentId = computed(() => Number(route.params.contentId))

// 列表数据
const versions = ref<ContentVersionVO[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = 20
const loading = ref(false)

// 版本对比选择
const fromVersion = ref<number | null>(null)
const toVersion = ref<number | null>(null)

const canCompare = computed(
  () => fromVersion.value !== null && toVersion.value !== null && fromVersion.value !== toVersion.value
)

// 加载版本列表
const loadVersions = async () => {
  loading.value = true
  try {
    const res = await getVersionHistoryList(contentType.value, contentId.value, {
      page: currentPage.value,
      size: pageSize
    })
    const pageData = extractApiData(res)
    versions.value = pageData.records
    total.value = pageData.total
  } catch (e) {
    console.error('加载版本历史失败:', e)
    ElMessage.error('加载版本历史失败')
    versions.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 分页切换
const handlePageChange = (page: number) => {
  currentPage.value = page
  fromVersion.value = null
  toVersion.value = null
  loadVersions()
}

// 跳转对比页面
const goToDiff = () => {
  if (!canCompare.value) return
  const from = Math.min(fromVersion.value!, toVersion.value!)
  const to = Math.max(fromVersion.value!, toVersion.value!)
  router.push({
    path: `/version-history/${contentType.value}/${contentId.value}/diff`,
    query: { from: String(from), to: String(to) }
  })
}

// 回滚
const handleRollback = async (version: ContentVersionVO) => {
  try {
    const promptResult = await ElMessageBox.prompt(
      `确定要回滚到版本 ${version.versionNumber} 吗？`,
      '回滚确认',
      {
        confirmButtonText: '确认回滚',
        cancelButtonText: '取消',
        inputPlaceholder: '请输入回滚原因（可选）',
        inputType: 'textarea',
        beforeClose: async (action, instance, done) => {
          if (action === 'confirm') {
            instance.confirmButtonLoading = true
            instance.confirmButtonText = '回滚中...'
            try {
              await rollbackVersion(contentType.value, contentId.value, {
                targetVersion: version.versionNumber,
                editReason: instance.inputValue || undefined
              })
              done()
            } catch (err: unknown) {
              instance.confirmButtonLoading = false
              instance.confirmButtonText = '确认回滚'
              const msg = resolveErrorMessage(err, '回滚失败，请重试')
              ElMessage.error(msg)
            }
          } else {
            done()
          }
        }
      }
    )
    // 回滚成功
    ElMessage.success('回滚成功')
    currentPage.value = 1
    fromVersion.value = null
    toVersion.value = null
    await loadVersions()
  } catch {
    // 用户取消，不做处理
  }
}

// 格式化时间
const formatTime = (time: string) => {
  const date = new Date(time)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const min = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${min}`
}

// 返回
const goBack = () => {
  router.back()
}

onMounted(() => {
  loadVersions()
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
          <span>返回</span>
        </button>

        <div class="flex items-center gap-3 mb-2">
          <div class="p-2 bg-blue-100 dark:bg-blue-900/30 rounded-xl">
            <History class="w-6 h-6 text-blue-600 dark:text-blue-400" />
          </div>
          <h1 class="text-2xl font-bold text-gray-900 dark:text-white">版本历史</h1>
        </div>
        <p class="text-gray-500 dark:text-slate-400 text-sm">
          {{ contentType === 'article' ? '文章' : '留言' }} #{{ contentId }} 的编辑历史
        </p>

        <!-- 对比操作栏 -->
        <div class="mt-4 flex items-center gap-3">
          <button
            :disabled="!canCompare"
            @click="goToDiff"
            class="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium rounded-lg transition-all"
            :class="canCompare
              ? 'bg-blue-600 text-white hover:bg-blue-700'
              : 'bg-gray-100 dark:bg-slate-700 text-gray-400 dark:text-slate-500 cursor-not-allowed'"
          >
            <GitCompareArrows class="w-4 h-4" />
            对比选中版本
          </button>
          <span v-if="fromVersion || toVersion" class="text-xs text-gray-400 dark:text-slate-500">
            已选: {{ fromVersion ? `旧版本 v${fromVersion}` : '未选旧版本' }}
            / {{ toVersion ? `新版本 v${toVersion}` : '未选新版本' }}
          </span>
        </div>
      </div>
    </div>

    <!-- 列表内容 -->
    <div class="max-w-4xl mx-auto px-4 sm:px-6 mt-6">
      <!-- 加载中 -->
      <div v-if="loading" class="space-y-4">
        <div v-for="i in 5" :key="i" class="animate-pulse flex gap-4">
          <div class="w-10 h-10 bg-gray-200 dark:bg-slate-700 rounded-full" />
          <div class="flex-1 space-y-2">
            <div class="h-4 bg-gray-200 dark:bg-slate-700 rounded w-1/3" />
            <div class="h-3 bg-gray-200 dark:bg-slate-700 rounded w-2/3" />
          </div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-else-if="versions.length === 0" class="text-center py-20">
        <div class="inline-flex items-center justify-center w-20 h-20 bg-gray-100 dark:bg-slate-800 rounded-full mb-4">
          <History class="w-10 h-10 text-gray-300 dark:text-slate-600" />
        </div>
        <h3 class="text-lg font-bold text-gray-900 dark:text-white mb-2">暂无版本历史</h3>
        <p class="text-gray-500 dark:text-slate-400 text-sm">该内容还没有编辑记录</p>
      </div>

      <!-- 时间线列表 -->
      <div v-else class="relative">
        <!-- 时间线竖线 -->
        <div class="absolute left-5 top-0 bottom-0 w-0.5 bg-gray-200 dark:bg-slate-700" />

        <div
          v-for="version in versions"
          :key="version.id"
          class="relative pl-14 pb-8 last:pb-0"
        >
          <!-- 时间线圆点 -->
          <div
            class="absolute left-3.5 top-1 w-3.5 h-3.5 rounded-full border-2 border-white dark:border-slate-900"
            :class="version.isRollback
              ? 'bg-amber-400'
              : version.versionNumber === 1
                ? 'bg-green-500'
                : 'bg-blue-500'"
          />

          <!-- 版本卡片 -->
          <div class="bg-white dark:bg-slate-800/60 rounded-xl border border-gray-100 dark:border-slate-700/50 p-4 hover:shadow-sm transition-shadow">
            <div class="flex items-start justify-between gap-4">
              <!-- 左侧信息 -->
              <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2 flex-wrap">
                  <span class="text-sm font-semibold text-gray-900 dark:text-white">
                    v{{ version.versionNumber }}
                  </span>
                  <span v-if="version.isRollback" class="inline-flex items-center gap-1 px-2 py-0.5 text-xs font-medium bg-amber-50 dark:bg-amber-900/20 text-amber-700 dark:text-amber-400 rounded-full">
                    <RotateCcw class="w-3 h-3" />
                    回滚自 v{{ version.rollbackFromVersion }}
                  </span>
                  <span v-if="version.versionNumber === 1" class="px-2 py-0.5 text-xs font-medium bg-green-50 dark:bg-green-900/20 text-green-700 dark:text-green-400 rounded-full">
                    初始版本
                  </span>
                </div>

                <!-- 编辑者信息 -->
                <div class="flex items-center gap-2 mt-2">
                  <img
                    v-if="version.editorAvatar"
                    :src="version.editorAvatar"
                    :alt="version.editorNickname"
                    class="w-6 h-6 rounded-full object-cover"
                  />
                  <div
                    v-else
                    class="w-6 h-6 rounded-full bg-blue-100 dark:bg-blue-900/30 flex items-center justify-center text-xs font-medium text-blue-600 dark:text-blue-400"
                  >
                    {{ version.editorNickname?.charAt(0) || '?' }}
                  </div>
                  <span class="text-sm text-gray-600 dark:text-slate-300">{{ version.editorNickname }}</span>
                  <span class="text-xs text-gray-400 dark:text-slate-500">{{ formatTime(version.createTime) }}</span>
                </div>

                <!-- 编辑原因 -->
                <p v-if="version.editReason" class="mt-1.5 text-sm text-gray-500 dark:text-slate-400">
                  {{ version.editReason }}
                </p>
              </div>

              <!-- 右侧操作 -->
              <div class="flex items-center gap-3 flex-shrink-0">
                <!-- 对比选择 -->
                <div class="flex items-center gap-2 text-xs text-gray-400 dark:text-slate-500">
                  <label class="flex items-center gap-1 cursor-pointer">
                    <input
                      type="radio"
                      name="fromVersion"
                      :value="version.versionNumber"
                      v-model="fromVersion"
                      class="accent-blue-600"
                    />
                    旧
                  </label>
                  <label class="flex items-center gap-1 cursor-pointer">
                    <input
                      type="radio"
                      name="toVersion"
                      :value="version.versionNumber"
                      v-model="toVersion"
                      class="accent-blue-600"
                    />
                    新
                  </label>
                </div>

                <!-- 回滚按钮（最新版本不显示，回滚到当前版本无意义） -->
                <button
                  v-if="userStore.isLoggedIn && version.versionNumber !== versions[0]?.versionNumber"
                  @click="handleRollback(version)"
                  class="inline-flex items-center gap-1 px-3 py-1.5 text-xs font-medium text-gray-500 dark:text-slate-400 hover:text-amber-600 dark:hover:text-amber-400 hover:bg-amber-50 dark:hover:bg-amber-900/20 rounded-lg transition-all"
                >
                  <RotateCcw class="w-3.5 h-3.5" />
                  回滚
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div v-if="!loading && total > pageSize" class="flex justify-center mt-8">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>
