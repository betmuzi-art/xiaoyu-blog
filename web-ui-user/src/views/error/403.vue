<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, House, ShieldAlert, ShieldCheck } from 'lucide-vue-next'
import { useUserStore } from '@/stores/user'
import StatusPage from '@/components/common/StatusPage.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const roleMap: Record<string, string> = {
  ROLE_USER: '普通用户',
  ROLE_ADMIN: '管理员',
  ROLE_MODERATOR: '版主',
  ROLE_GUEST: '游客'
}

const formattedRoles = computed(() => userStore.roles.map((role) => roleMap[role] || role.replace('ROLE_', '')))
const fromPath = computed(() => typeof route.query.from === 'string' ? route.query.from : '')

const goBack = () => {
  if (window.history.length > 1) {
    router.back()
    return
  }

  if (fromPath.value) {
    router.push(fromPath.value)
    return
  }

  router.push('/')
}

const goHome = () => {
  router.push('/')
}
</script>

<template>
  <StatusPage
    code="403"
    title="权限不足"
    description="抱歉，你没有权限访问这个页面。你可以返回上一页，或者回到首页继续浏览。"
    tone="danger"
  >
    <template #icon>
      <ShieldAlert class="w-8 h-8" />
    </template>

    <div v-if="userStore.isLoggedIn" class="status-note">
      <div class="status-note__title">
        <ShieldCheck class="w-4 h-4" />
        <span>当前账号信息</span>
      </div>
      <p class="status-note__line">{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</p>
      <p class="status-note__hint">角色：{{ formattedRoles.join('、') || '普通用户' }}</p>
      <p v-if="fromPath" class="status-note__path">目标页面：{{ fromPath }}</p>
    </div>

    <template #actions>
      <el-button @click="goBack">
        <ArrowLeft class="w-4 h-4 mr-1" />
        返回上一页
      </el-button>
      <el-button type="primary" @click="goHome">
        <House class="w-4 h-4 mr-1" />
        返回首页
      </el-button>
    </template>
  </StatusPage>
</template>

<style scoped>
.status-note {
  max-width: 28rem;
  margin: 0 auto;
  padding: 1rem 1.1rem;
  border-radius: 1rem;
  background: rgba(248, 250, 252, 0.9);
  border: 1px solid rgba(248, 113, 113, 0.2);
  text-align: left;
}

.dark .status-note {
  background: rgba(15, 23, 42, 0.42);
  border-color: rgba(248, 113, 113, 0.25);
}

.status-note__title {
  display: inline-flex;
  align-items: center;
  gap: 0.45rem;
  margin-bottom: 0.65rem;
  color: #ef4444;
  font-size: 0.875rem;
  font-weight: 700;
}

.dark .status-note__title {
  color: #fca5a5;
}

.status-note__line {
  margin: 0;
  color: #0f172a;
  font-size: 1rem;
  font-weight: 700;
}

.dark .status-note__line {
  color: #f8fafc;
}

.status-note__hint,
.status-note__path {
  margin: 0.45rem 0 0;
  color: #64748b;
  font-size: 0.875rem;
  line-height: 1.6;
}

.dark .status-note__hint,
.dark .status-note__path {
  color: #94a3b8;
}
</style>
