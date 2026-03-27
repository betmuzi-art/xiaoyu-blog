<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleAlert, LoaderCircle, LogIn } from 'lucide-vue-next'
import { exchangeOAuthToken } from '@/api/auth/oauth'
import { useUserStore } from '@/stores/user'
import StatusPage from '@/components/common/StatusPage.vue'
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const errorMsg = ref('')

onMounted(async () => {
  const code = route.query.code as string | undefined
  const error = route.query.error as string | undefined
  const hasSensitiveQuery = Boolean(code || error || route.query.token)

  if (hasSensitiveQuery) {
    window.history.replaceState(window.history.state, '', route.path)
  }

  if (error) {
    errorMsg.value = error || '第三方登录失败'
    ElMessage.error(errorMsg.value)
    setTimeout(() => router.replace('/login'), 2000)
    return
  }

  if (code) {
    try {
      const response = await exchangeOAuthToken(code)
      const data = extractApiData(response)
      userStore.setToken(data.token)

      try {
        await userStore.fetchCurrentUser()
      } catch (fetchError) {
        console.error('获取用户信息失败:', fetchError)
      }

      ElMessage.success('登录成功')
      router.replace('/')
    } catch (exchangeError) {
      errorMsg.value = resolveErrorMessage(exchangeError, '第三方登录失败')
      ElMessage.error(errorMsg.value)
      setTimeout(() => router.replace('/login'), 2000)
    }
    return
  }

  if (route.query.token) {
    errorMsg.value = '登录链接已过期，请重新发起第三方登录'
  } else {
    errorMsg.value = '登录参数缺失'
  }
  ElMessage.error(errorMsg.value)
  setTimeout(() => router.replace('/login'), 2000)
})
</script>

<template>
  <StatusPage
    :title="errorMsg ? '第三方登录失败' : '正在完成登录'"
    :description="errorMsg || '正在校验登录信息并同步账号数据，请稍候…'"
    :tone="errorMsg ? 'danger' : 'brand'"
    fullscreen
  >
    <template #icon>
      <LoaderCircle v-if="!errorMsg" class="w-8 h-8 animate-spin" />
      <CircleAlert v-else class="w-8 h-8" />
    </template>

    <template v-if="errorMsg" #actions>
      <el-button type="primary" @click="router.replace('/login')">
        <LogIn class="w-4 h-4 mr-1" />
        返回登录
      </el-button>
    </template>
  </StatusPage>
</template>
