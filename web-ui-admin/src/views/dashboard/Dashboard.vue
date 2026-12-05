<script setup lang="ts">
import { computed, defineAsyncComponent, onMounted, ref } from 'vue'
import type { Component } from 'vue'
import {
  ArrowUpRight,
  ChevronRight,
  ClipboardCheck,
  FolderTree,
  MessageSquare,
  Users,
} from 'lucide-vue-next'
import { get } from '@/utils/request'
import { getSysConfig } from '@/api/settings'
import { getActiveStorageConfig } from '@/api/storage'
import type { StorageConfigVO } from '@/types'
import AsyncComponentLoading from '@/components/AsyncComponentLoading.vue'
import AsyncComponentError from '@/components/AsyncComponentError.vue'

interface TrendData {
  dates: string[]
  users: number[]
  articles: number[]
  messages: number[]
}

interface CategoryItem {
  name: string
  value: number
}

interface SystemInfo {
  cpuUsage: number
  memoryUsage: number
  diskUsage: number
  usedMemoryMB: number
  maxMemoryMB: number
  usedDiskGB: number
  totalDiskGB: number
}

interface QuickAction {
  title: string
  to: string
  icon: Component
}

const DashboardCharts = defineAsyncComponent({
  loader: () => import('./DashboardCharts.vue'),
  loadingComponent: AsyncComponentLoading,
  errorComponent: AsyncComponentError,
  delay: 200,
  timeout: 10000,
})

const quickActions: QuickAction[] = [
  { title: '用户管理', to: '/users', icon: Users },
  { title: '内容审核', to: '/articles', icon: ClipboardCheck },
  { title: '留言巡检', to: '/messages', icon: MessageSquare },
  { title: '分类治理', to: '/categories', icon: FolderTree },
]

const loading = ref(true)

const overview = ref({
  userCount: 0,
  articleCount: 0,
  messageCount: 0,
})

const systemInfo = ref<SystemInfo>({
  cpuUsage: -1,
  memoryUsage: -1,
  diskUsage: -1,
  usedMemoryMB: 0,
  maxMemoryMB: 0,
  usedDiskGB: 0,
  totalDiskGB: 0,
})

const trendData = ref<TrendData | null>(null)
const categoryData = ref<CategoryItem[] | null>(null)

function toNumber(value: unknown): number {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : 0
}

function sumNumbers(values: unknown[]): number {
  return values.reduce<number>((sum, item) => sum + toNumber(item), 0)
}

function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value))
}

const trendTotals = computed(() => {
  const trend = trendData.value
  return {
    users: trend ? sumNumbers(trend.users) : 0,
    articles: trend ? sumNumbers(trend.articles) : 0,
    messages: trend ? sumNumbers(trend.messages) : 0,
  }
})

const sevenDayTotal = computed(
  () => trendTotals.value.users + trendTotals.value.articles + trendTotals.value.messages,
)

const dailyNewAverage = computed(() => (sevenDayTotal.value / 7).toFixed(1))

const interactionRatio = computed(() => {
  if (overview.value.articleCount <= 0) return '--'
  return (overview.value.messageCount / overview.value.articleCount).toFixed(1)
})

const metricItems = computed(() => [
  {
    label: '用户总数',
    value: overview.value.userCount.toLocaleString('zh-CN'),
    unit: '人',
    note: `近 7 天新增 ${trendTotals.value.users} 人`,
  },
  {
    label: '文章总数',
    value: overview.value.articleCount.toLocaleString('zh-CN'),
    unit: '篇',
    note: `近 7 天新增 ${trendTotals.value.articles} 篇`,
  },
  {
    label: '留言总数',
    value: overview.value.messageCount.toLocaleString('zh-CN'),
    unit: '条',
    note: `平均每篇 ${interactionRatio.value} 条`,
  },
  {
    label: '近 7 天新增',
    value: sevenDayTotal.value.toLocaleString('zh-CN'),
    unit: '条',
    note: `日均 ${dailyNewAverage.value} 条`,
  },
])

function usageTone(value: number): 'safe' | 'warn' | 'risk' | 'unknown' {
  if (value < 0) return 'unknown'
  if (value < 55) return 'safe'
  if (value < 75) return 'warn'
  return 'risk'
}

function usageText(value: number): string {
  if (value < 0) return '数据采集中'
  if (value < 55) return '正常'
  if (value < 75) return '偏高'
  return '过高'
}

const resourceItems = computed(() => [
  {
    key: 'cpu',
    title: 'CPU',
    value: systemInfo.value.cpuUsage,
    detail: '实时机器负载',
  },
  {
    key: 'memory',
    title: '内存',
    value: systemInfo.value.memoryUsage,
    detail: systemInfo.value.maxMemoryMB > 0
      ? `${systemInfo.value.usedMemoryMB}MB / ${systemInfo.value.maxMemoryMB}MB`
      : 'JVM 使用情况',
  },
  {
    key: 'disk',
    title: '磁盘',
    value: systemInfo.value.diskUsage,
    detail: systemInfo.value.totalDiskGB > 0
      ? `${systemInfo.value.usedDiskGB}GB / ${systemInfo.value.totalDiskGB}GB`
      : '存储空间使用情况',
  },
].map((item) => ({
  ...item,
  tone: usageTone(item.value),
  status: usageText(item.value),
  percent: clamp(item.value < 0 ? 0 : item.value, 0, 100),
})))

interface SettingsPreviewState {
  site: Record<string, string> | null
  security: Record<string, string> | null
  frontend: Record<string, string> | null
  oauth: Record<string, string> | null
  storage: StorageConfigVO | null | undefined
}

const storageLabels: Record<string, string> = {
  local: '本地存储',
  'aliyun-oss': '阿里云 OSS',
  'tencent-cos': '腾讯云 COS',
  qiniu: '七牛云',
  minio: 'MinIO',
}

const settingsPreview = ref<SettingsPreviewState>({
  site: null,
  security: null,
  frontend: null,
  oauth: null,
  storage: undefined,
})

const settingsRows = computed(() => {
  const { site, security, frontend, oauth, storage } = settingsPreview.value

  const auditItems = frontend
    ? [
      { label: '文章审核', on: frontend.articleAudit === 'true' },
      { label: '留言审核', on: frontend.messageAudit === 'true' },
      { label: '评论审核', on: frontend.commentAudit === 'true' },
    ]
    : []
  const auditOnCount = auditItems.filter((item) => item.on).length

  const providers = oauth
    ? [
      oauth.qqEnabled === 'true' ? 'QQ' : '',
      oauth.wechatEnabled === 'true' ? '微信' : '',
      oauth.wechatMpEnabled === 'true' ? '公众号' : '',
      oauth.emailEnabled !== 'false' ? '邮箱' : '',
    ].filter(Boolean)
    : []

  const storageLabel = storage === undefined
    ? '—'
    : storage === null
      ? '未配置'
      : storageLabels[storage.storageType] || storage.storageType

  return [
    {
      label: '站点信息',
      value: site ? site.siteName || '未设置' : '—',
      title: site
        ? [site.siteDescription, site.icp ? `备案号 ${site.icp}` : ''].filter(Boolean).join(' · ') || '前往站点设置'
        : '前往站点设置',
      to: '/settings/site',
    },
    {
      label: '注册与验证',
      value: security
        ? `注册${security.registerEnabled !== 'false' ? '开启' : '关闭'} · 验证码${security.captchaEnabled !== 'false' ? '开启' : '关闭'}`
        : '—',
      title: security
        ? `密码至少 ${security.passwordMinLength || '6'} 位 · 连续失败 ${security.maxLoginAttempts || '5'} 次锁定 ${security.lockTime || '30'} 分钟`
        : '前往安全设置',
      to: '/settings/security',
    },
    {
      label: '内容审核',
      value: frontend ? (auditOnCount > 0 ? `${auditOnCount}/3 项开启` : '全部关闭') : '—',
      title: auditItems.length
        ? auditItems.map((item) => `${item.label}${item.on ? '开启' : '关闭'}`).join(' · ')
        : '前往前端配置',
      to: '/settings/frontend',
    },
    {
      label: '第三方登录',
      value: oauth ? (providers.length ? providers.join('、') : '未启用') : '—',
      title: providers.length ? providers.join('、') : '未启用第三方登录',
      to: '/settings/oauth',
    },
    {
      label: '文件存储',
      value: storageLabel,
      title: storage?.remark || '前往存储配置',
      to: '/settings/storage',
    },
  ]
})

async function loadSettingsPreview() {
  const [site, security, frontend, oauth, storage] = await Promise.allSettled([
    getSysConfig('site'),
    getSysConfig('security'),
    getSysConfig('frontend'),
    getSysConfig('oauth'),
    getActiveStorageConfig(),
  ])

  settingsPreview.value = {
    site: site.status === 'fulfilled' ? site.value.data || {} : null,
    security: security.status === 'fulfilled' ? security.value.data || {} : null,
    frontend: frontend.status === 'fulfilled' ? frontend.value.data || {} : null,
    oauth: oauth.status === 'fulfilled' ? oauth.value.data || {} : null,
    storage: storage.status === 'fulfilled' ? storage.value.data ?? null : undefined,
  }
}

async function loadDashboard() {
  loading.value = true
  try {
    const res = await get('/admin/stats')
    const data = res?.data || {}

    overview.value.userCount = toNumber(data.userCount)
    overview.value.articleCount = toNumber(data.articleCount)
    overview.value.messageCount = toNumber(data.messageCount)

    const trend = data.trend || {}
    trendData.value = {
      dates: Array.isArray(trend.dates) ? trend.dates : [],
      users: Array.isArray(trend.users) ? trend.users.map(toNumber) : [],
      articles: Array.isArray(trend.articles) ? trend.articles.map(toNumber) : [],
      messages: Array.isArray(trend.messages) ? trend.messages.map(toNumber) : [],
    }

    const distribution = Array.isArray(data.categoryDistribution) ? data.categoryDistribution : []
    categoryData.value = distribution.map((item: CategoryItem) => ({
      name: item.name,
      value: toNumber(item.value),
    }))

    if (data.systemInfo) {
      systemInfo.value = {
        ...systemInfo.value,
        ...data.systemInfo,
      }
    }
  } catch {
    trendData.value = null
    categoryData.value = null
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadDashboard()
  loadSettingsPreview()
})
</script>

<template>
  <div class="dashboard">
    <section class="kpi-strip" v-loading="loading">
      <div v-for="metric in metricItems" :key="metric.label" class="kpi-item">
        <p class="kpi-label">{{ metric.label }}</p>
        <p class="kpi-value">{{ metric.value }}<span>{{ metric.unit }}</span></p>
        <p class="kpi-note">{{ metric.note }}</p>
      </div>
    </section>

    <DashboardCharts
      v-if="!loading"
      :trend="trendData"
      :category-distribution="categoryData"
    />

    <section class="bottom-grid">
      <article class="panel">
        <div class="panel-head">
          <h2>快捷操作</h2>
        </div>
        <div class="action-list">
          <router-link
            v-for="item in quickActions"
            :key="item.title"
            :to="item.to"
            class="action-link"
          >
            <span class="action-icon">
              <component :is="item.icon" :size="16" :stroke-width="1.8" />
            </span>
            <span class="action-title">{{ item.title }}</span>
            <ArrowUpRight class="action-arrow" :size="15" :stroke-width="1.8" />
          </router-link>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <h2>设置预览</h2>
          <router-link to="/settings/site" class="panel-link">全部设置</router-link>
        </div>
        <div class="settings-list">
          <router-link
            v-for="row in settingsRows"
            :key="row.label"
            :to="row.to"
            class="settings-row"
            :title="row.title"
          >
            <span class="settings-label">{{ row.label }}</span>
            <span class="settings-value">{{ row.value }}</span>
            <ChevronRight class="settings-chevron" :size="14" :stroke-width="1.8" />
          </router-link>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <h2>系统资源</h2>
          <span class="panel-meta">实时</span>
        </div>
        <div class="resource-list">
          <div v-for="item in resourceItems" :key="item.key" class="resource-row">
            <div class="resource-top">
              <span class="resource-name">{{ item.title }}</span>
              <span class="resource-track">
                <span class="resource-fill" :class="item.tone" :style="{ width: item.percent + '%' }"></span>
              </span>
              <span class="resource-percent">{{ item.value >= 0 ? item.value + '%' : '--' }}</span>
            </div>
            <div class="resource-meta">
              <span class="resource-status" :class="item.tone">{{ item.status }}</span>
              <span>{{ item.detail }}</span>
            </div>
          </div>
        </div>
      </article>
    </section>
  </div>
</template>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.kpi-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  border: 1px solid var(--border-color);
  border-radius: 8px;
  background: var(--surface-1);
  overflow: hidden;
}

.kpi-item {
  padding: 18px 20px;
}

.kpi-item + .kpi-item {
  border-left: 1px solid var(--border-color);
}

.kpi-label {
  margin: 0;
  font-size: 12px;
  color: var(--text-muted);
}

.kpi-value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin: 10px 0 0;
  font-size: 30px;
  line-height: 1;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}

.kpi-value span {
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0;
  color: var(--text-muted);
}

.kpi-note {
  margin: 10px 0 0;
  font-size: 11.5px;
  color: var(--text-muted);
}

.bottom-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.panel {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  background: var(--surface-1);
  padding: 16px 20px 10px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
}

.panel-head h2 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.panel-meta {
  font-size: 11px;
  color: var(--text-muted);
}

.action-list {
  display: flex;
  flex-direction: column;
}

.action-link {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 42px;
  padding: 0 2px;
  border-top: 1px solid var(--border-color);
  color: var(--text-regular);
  font-size: 13px;
  text-decoration: none;
  transition: color 0.15s ease;
}

.action-link:hover {
  color: var(--brand-600);
}

.action-icon {
  display: inline-flex;
  color: var(--text-muted);
  transition: color 0.15s ease;
}

.action-link:hover .action-icon {
  color: var(--brand-600);
}

.action-title {
  font-weight: 500;
}

.action-arrow {
  margin-left: auto;
  color: var(--text-muted);
  transition: color 0.15s ease, transform 0.15s ease;
}

.action-link:hover .action-arrow {
  color: var(--brand-600);
  transform: translate(2px, -2px);
}

.panel-link {
  font-size: 11.5px;
  color: var(--text-muted);
  text-decoration: none;
  transition: color 0.15s ease;
}

.panel-link:hover {
  color: var(--brand-600);
}

.settings-list {
  display: flex;
  flex-direction: column;
}

.settings-row {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 42px;
  border-top: 1px solid var(--border-color);
  color: var(--text-regular);
  font-size: 13px;
  text-decoration: none;
}

.settings-label {
  flex-shrink: 0;
  color: var(--text-muted);
}

.settings-value {
  min-width: 0;
  margin-left: auto;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: right;
  color: var(--text-primary);
  font-weight: 500;
}

.settings-chevron {
  flex-shrink: 0;
  color: var(--text-muted);
  transition: color 0.15s ease, transform 0.15s ease;
}

.settings-row:hover .settings-value {
  color: var(--brand-600);
}

.settings-row:hover .settings-chevron {
  color: var(--brand-600);
  transform: translateX(2px);
}

.resource-list {
  display: flex;
  flex-direction: column;
}

.resource-row {
  padding: 12px 0;
  border-top: 1px solid var(--border-color);
}

.resource-top {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr) 44px;
  align-items: center;
  gap: 12px;
}

.resource-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
}

.resource-track {
  height: 4px;
  background: var(--surface-3);
  overflow: hidden;
}

.resource-fill {
  display: block;
  height: 100%;
  transition: width 0.5s ease;
}

.resource-fill.safe {
  background: var(--success-500);
}

.resource-fill.warn {
  background: var(--warning-500);
}

.resource-fill.risk {
  background: var(--danger-500);
}

.resource-fill.unknown {
  background: var(--border-strong);
}

.resource-percent {
  text-align: right;
  font-size: 12.5px;
  font-variant-numeric: tabular-nums;
  color: var(--text-regular);
}

.resource-meta {
  display: flex;
  gap: 8px;
  margin-top: 6px;
  padding-left: 56px;
  font-size: 11.5px;
  color: var(--text-muted);
}

.resource-status.safe {
  color: var(--success-500);
}

.resource-status.warn {
  color: var(--warning-500);
}

.resource-status.risk {
  color: var(--danger-500);
}

.resource-status.unknown {
  color: var(--text-muted);
}

@media (max-width: 1280px) {
  .kpi-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .kpi-item:nth-child(3) {
    border-left: none;
  }

  .kpi-item:nth-child(n + 3) {
    border-top: 1px solid var(--border-color);
  }

  .bottom-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .kpi-strip {
    grid-template-columns: 1fr;
  }

  .kpi-item + .kpi-item {
    border-left: none;
    border-top: 1px solid var(--border-color);
  }

  .kpi-value {
    font-size: 26px;
  }

  .panel {
    padding: 14px 16px 8px;
  }
}
</style>
