<script setup lang="ts">
import { computed, defineAsyncComponent, onMounted, ref } from 'vue'
import { get } from '@/utils/request'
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
  description: string
  to: string
  tag: string
}

const DashboardCharts = defineAsyncComponent({
  loader: () => import('./DashboardCharts.vue'),
  loadingComponent: AsyncComponentLoading,
  errorComponent: AsyncComponentError,
  delay: 200,
  timeout: 10000,
})

const quickActions: QuickAction[] = [
  {
    title: '用户管理',
    description: '查看账号状态、权限和异常账号。',
    to: '/users',
    tag: '账号',
  },
  {
    title: '内容审核',
    description: '处理新增文章和待审核内容。',
    to: '/articles',
    tag: '审核',
  },
  {
    title: '留言巡检',
    description: '集中处理留言、评论和用户反馈。',
    to: '/messages',
    tag: '互动',
  },
  {
    title: '分类治理',
    description: '整理分类结构，保持内容归档清晰。',
    to: '/categories',
    tag: '结构',
  },
]

const loading = ref(true)
const lastUpdatedAt = ref('--:--')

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

const peakInfo = computed(() => {
  const trend = trendData.value
  if (!trend || !trend.dates?.length) {
    return { date: '--', count: 0 }
  }

  let bestDate = '--'
  let bestCount = -1

  trend.dates.forEach((date, idx) => {
    const count = toNumber(trend.users[idx]) + toNumber(trend.articles[idx]) + toNumber(trend.messages[idx])
    if (count > bestCount) {
      bestDate = date
      bestCount = count
    }
  })

  return {
    date: bestDate,
    count: Math.max(bestCount, 0),
  }
})

const topCategory = computed(() => {
  const distribution = categoryData.value || []
  const total = distribution.reduce((sum, item) => sum + toNumber(item.value), 0)
  const sorted = [...distribution].sort((a, b) => toNumber(b.value) - toNumber(a.value))
  const top = sorted[0]

  if (!top || total <= 0) {
    return {
      name: '暂无分类数据',
      share: 0,
    }
  }

  return {
    name: top.name,
    share: Math.round((toNumber(top.value) / total) * 100),
  }
})

const interactionRatio = computed(() => {
  if (overview.value.articleCount <= 0) return '--'
  return (overview.value.messageCount / overview.value.articleCount).toFixed(1)
})

const vitalityScore = computed(() => {
  const activityBase = trendTotals.value.users * 2 + trendTotals.value.articles * 3 + trendTotals.value.messages
  const activityScore = clamp(Math.round(activityBase), 8, 55)

  const resourceValues = [systemInfo.value.cpuUsage, systemInfo.value.memoryUsage, systemInfo.value.diskUsage]
    .filter((value) => value >= 0)

  const infraScore = resourceValues.length
    ? clamp(Math.round(100 - (sumNumbers(resourceValues) / resourceValues.length)), 20, 95)
    : 60

  return clamp(Math.round(activityScore * 0.55 + infraScore * 0.45), 18, 99)
})

const vitalityState = computed(() => {
  if (vitalityScore.value >= 82) return '运行良好'
  if (vitalityScore.value >= 65) return '状态稳定'
  if (vitalityScore.value >= 45) return '需要关注'
  return '风险偏高'
})

const metricCards = computed(() => [
  {
    title: '用户总数',
    value: overview.value.userCount.toLocaleString('zh-CN'),
    unit: '人',
    accent: 'teal',
    note: `7天新增 ${trendTotals.value.users} 人`,
    context: '当前规模',
  },
  {
    title: '文章总数',
    value: overview.value.articleCount.toLocaleString('zh-CN'),
    unit: '篇',
    accent: 'amber',
    note: `7天新增 ${trendTotals.value.articles} 篇`,
    context: '内容规模',
  },
  {
    title: '留言总数',
    value: overview.value.messageCount.toLocaleString('zh-CN'),
    unit: '条',
    accent: 'blue',
    note: `每篇互动 ${interactionRatio.value === '--' ? '--' : interactionRatio.value + ' 条'}`,
    context: '互动情况',
  },
  {
    title: '运行评分',
    value: String(vitalityScore.value),
    unit: '分',
    accent: 'slate',
    note: `${vitalityState.value} · 峰值 ${peakInfo.value.date}`,
    context: '系统状态',
  },
])

const insightItems = computed(() => [
  {
    label: '近7天活跃峰值',
    value: `${peakInfo.value.date} · ${peakInfo.value.count}`,
    description: '单日新增总量（用户、文章、留言）',
  },
  {
    label: '头部分类占比',
    value: `${topCategory.value.name} · ${topCategory.value.share}%`,
    description: '用于观察内容是否过度集中',
  },
  {
    label: '互动效率',
    value: interactionRatio.value === '--' ? '--' : `${interactionRatio.value} : 1`,
    description: '留言数 / 文章数，用于衡量互动情况',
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
  if (value < 55) return '健康'
  if (value < 75) return '可控'
  return '偏高'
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

    lastUpdatedAt.value = new Date().toLocaleTimeString('zh-CN', {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    })
  } catch {
    trendData.value = null
    categoryData.value = null
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadDashboard()
})
</script>

<template>
  <div class="dashboard">
    <section class="hero-panel">
      <div class="hero-main">
        <p class="hero-kicker">后台总览</p>
        <h2>站点运行概况</h2>
        <p class="hero-description">
          集中查看用户、内容、互动和系统负载，方便快速处理当日重点事项。
        </p>
        <p class="hero-time">最后同步：{{ lastUpdatedAt }}</p>
      </div>
      <div class="hero-score" :class="{ hot: vitalityScore >= 80 }">
        <div class="hero-score-label">当前运行评分</div>
        <div class="hero-score-value">{{ vitalityScore }}<span>分</span></div>
        <div class="hero-score-state">{{ vitalityState }}</div>
      </div>
    </section>

    <section class="metrics-grid">
      <article
        v-for="card in metricCards"
        :key="card.title"
        class="metric-card"
        :class="`accent-${card.accent}`"
        v-loading="loading"
      >
        <p class="metric-context">{{ card.context }}</p>
        <div class="metric-head">
          <span class="metric-title">{{ card.title }}</span>
        </div>
        <div class="metric-main">
          <span class="metric-value">{{ card.value }}</span>
          <span class="metric-unit">{{ card.unit }}</span>
        </div>
        <p class="metric-note">{{ card.note }}</p>
      </article>
    </section>

    <section class="panel-grid">
      <article class="panel-card action-card">
        <div class="panel-head">
          <h3>常用入口</h3>
          <span class="panel-head-tip">优先处理高频事项</span>
        </div>
        <div class="action-grid">
          <router-link
            v-for="item in quickActions"
            :key="item.title"
            :to="item.to"
            class="action-item"
          >
            <div class="action-copy">
              <span class="action-tag">{{ item.tag }}</span>
              <strong>{{ item.title }}</strong>
              <p>{{ item.description }}</p>
            </div>
            <span class="action-arrow">进入</span>
          </router-link>
        </div>

        <div class="insight-grid">
          <div
            v-for="insight in insightItems"
            :key="insight.label"
            class="insight-item"
          >
            <p class="insight-label">{{ insight.label }}</p>
            <p class="insight-value">{{ insight.value }}</p>
            <p class="insight-description">{{ insight.description }}</p>
          </div>
        </div>
      </article>

      <article class="panel-card health-card">
        <div class="panel-head">
          <h3>系统资源</h3>
          <span class="panel-head-tip">实时查看服务负载</span>
        </div>

        <div class="resource-list">
          <div
            v-for="item in resourceItems"
            :key="item.key"
            class="resource-item"
          >
            <div class="resource-top">
              <div class="resource-title">
                <span class="resource-name">{{ item.title }}</span>
                <span class="resource-status">{{ item.status }}</span>
              </div>
              <span class="resource-percent">{{ item.value >= 0 ? item.value + '%' : '--' }}</span>
            </div>
            <div class="resource-track">
              <div
                class="resource-fill"
                :class="item.tone"
                :style="{ width: item.percent + '%' }"
              ></div>
            </div>
            <p class="resource-detail">{{ item.detail }}</p>
          </div>
        </div>
      </article>
    </section>

    <DashboardCharts
      v-if="!loading"
      :trend="trendData"
      :category-distribution="categoryData"
    />
  </div>
</template>

<style scoped>
.dashboard {
  --panel-bg: var(--surface-1);
  --panel-border: var(--border-color);
  --dashboard-text-strong: var(--text-primary);
  --dashboard-text-regular: var(--text-regular);
  --dashboard-text-muted: var(--text-muted);
  --bg-soft: var(--surface-2);
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.dashboard::before {
  display: none;
}

.dashboard > * {
  position: relative;
  z-index: 1;
}

.hero-panel {
  position: relative;
  border-radius: 16px;
  padding: 28px 30px;
  display: flex;
  justify-content: space-between;
  gap: 20px;
  border: 1px solid var(--panel-border);
  background: var(--panel-bg);
  box-shadow: var(--shadow-soft);
}

.hero-panel::after {
  display: none;
}

.hero-main {
  max-width: 620px;
}

.hero-kicker {
  margin: 0;
  color: var(--brand-500);
  font-size: 12px;
  letter-spacing: 0.12em;
  font-weight: 600;
}

.hero-main h2 {
  margin: 10px 0 10px;
  font-size: 30px;
  line-height: 1.15;
  color: var(--dashboard-text-strong);
  font-weight: 700;
}

.hero-description {
  margin: 0;
  color: var(--dashboard-text-regular);
  line-height: 1.6;
  font-size: 14px;
}

.hero-time {
  margin-top: 14px;
  font-size: 12px;
  color: var(--dashboard-text-muted);
}

.hero-score {
  align-self: flex-start;
  min-width: 170px;
  padding: 16px 18px;
  border-radius: 14px;
  background: var(--surface-2);
  border: 1px solid var(--border-color);
}

.hero-score.hot {
  border-color: var(--brand-200);
  background: var(--brand-50);
}

.hero-score-label {
  font-size: 12px;
  color: var(--dashboard-text-muted);
}

.hero-score-value {
  margin-top: 6px;
  color: var(--dashboard-text-strong);
  font-size: 40px;
  line-height: 1;
  font-weight: 800;
}

.hero-score-value span {
  margin-left: 2px;
  font-size: 14px;
  font-weight: 500;
}

.hero-score-state {
  margin-top: 8px;
  font-size: 12px;
  color: var(--brand-500);
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.metric-card {
  position: relative;
  border: 1px solid var(--panel-border);
  background: var(--surface-1);
  border-radius: 14px;
  padding: 18px 18px 16px;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.metric-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  border-radius: 14px 14px 0 0;
  background: var(--dashboard-text-muted);
}

.metric-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-soft);
}

.metric-context {
  margin: 0;
  font-size: 12px;
  color: var(--dashboard-text-muted);
  letter-spacing: 0.03em;
}

.metric-head {
  margin-top: 8px;
}

.metric-title {
  font-size: 15px;
  color: var(--dashboard-text-strong);
  font-weight: 600;
}

.metric-main {
  margin-top: 12px;
  display: flex;
  align-items: baseline;
  gap: 5px;
}

.metric-value {
  font-size: 36px;
  line-height: 1;
  font-weight: 700;
  color: var(--dashboard-text-strong);
}

.metric-unit {
  font-size: 13px;
  color: var(--dashboard-text-muted);
}

.metric-note {
  margin-top: 10px;
  font-size: 12px;
  color: var(--dashboard-text-regular);
}

.accent-teal::before {
  background: #0f766e;
}

.accent-amber::before {
  background: #d97706;
}

.accent-blue::before {
  background: var(--brand-500);
}

.accent-slate::before {
  background: var(--dashboard-text-regular);
}

.panel-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 18px;
}

.panel-card {
  border: 1px solid var(--panel-border);
  border-radius: 16px;
  background: var(--panel-bg);
  padding: 22px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 14px;
}

.panel-head h3 {
  margin: 0;
  font-size: 20px;
  color: var(--dashboard-text-strong);
}

.panel-head-tip {
  font-size: 12px;
  color: var(--dashboard-text-muted);
}

.action-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.action-item {
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 14px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  text-decoration: none;
  background: var(--surface-1);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.action-item:hover {
  border-color: var(--brand-200);
  box-shadow: var(--shadow-soft);
  transform: translateY(-1px);
}

.action-copy {
  min-width: 0;
}

.action-tag {
  display: inline-flex;
  align-items: center;
  height: 22px;
  border-radius: 999px;
  padding: 0 10px;
  background: var(--brand-50);
  color: var(--brand-600);
  font-size: 11px;
  font-weight: 600;
}

.action-copy strong {
  display: block;
  margin-top: 8px;
  color: var(--dashboard-text-strong);
  font-size: 15px;
}

.action-copy p {
  margin: 6px 0 0;
  color: var(--dashboard-text-muted);
  font-size: 12px;
  line-height: 1.5;
}

.action-arrow {
  align-self: center;
  color: var(--dashboard-text-muted);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.06em;
}

.insight-grid {
  margin-top: 14px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.insight-item {
  border-radius: 10px;
  border: 1px solid var(--border-color);
  background: var(--surface-1);
  padding: 12px;
}

.insight-label {
  margin: 0;
  font-size: 12px;
  color: var(--dashboard-text-muted);
}

.insight-value {
  margin: 8px 0 0;
  color: var(--dashboard-text-strong);
  font-size: 16px;
  font-weight: 700;
}

.insight-description {
  margin: 6px 0 0;
  font-size: 11px;
  color: var(--dashboard-text-muted);
  line-height: 1.45;
}

.resource-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.resource-item {
  border-radius: 12px;
  border: 1px solid var(--border-color);
  background: var(--bg-soft);
  padding: 12px 12px 10px;
}

.resource-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.resource-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.resource-name {
  font-size: 14px;
  color: var(--dashboard-text-strong);
  font-weight: 600;
}

.resource-status {
  font-size: 11px;
  color: var(--dashboard-text-muted);
}

.resource-percent {
  font-size: 13px;
  color: var(--dashboard-text-strong);
  font-weight: 600;
}

.resource-track {
  height: 7px;
  border-radius: 999px;
  background: var(--surface-3);
  overflow: hidden;
}

.resource-fill {
  height: 100%;
  border-radius: inherit;
  transition: width 0.8s ease;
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
  background: var(--dashboard-text-muted);
}

.resource-detail {
  margin: 8px 0 0;
  font-size: 12px;
  color: var(--dashboard-text-muted);
}

@keyframes enter-rise {
  from {
    opacity: 0;
    transform: translateY(8px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 1280px) {
  .metrics-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .panel-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 820px) {
  .hero-panel {
    padding: 22px;
    flex-direction: column;
  }

  .hero-main h2 {
    font-size: 26px;
  }

  .hero-score {
    width: 100%;
  }

  .action-grid {
    grid-template-columns: 1fr;
  }

  .insight-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .metrics-grid {
    grid-template-columns: 1fr;
  }

  .panel-card {
    padding: 18px;
  }

  .metric-value {
    font-size: 32px;
  }
}
</style>


