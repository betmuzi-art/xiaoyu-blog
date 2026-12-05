<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { useThemeStore } from '@/stores/theme'

echarts.use([
  LineChart,
  PieChart,
  GridComponent,
  LegendComponent,
  TooltipComponent,
  CanvasRenderer,
])

interface TrendData {
  dates?: string[]
  users?: number[]
  articles?: number[]
  messages?: number[]
}

interface CategoryItem {
  name: string
  value: number
}

interface Props {
  trend: TrendData | null
  categoryDistribution: CategoryItem[] | null
}

interface TrendSeriesToken {
  line: string
}

interface ChartTokens {
  axis: string
  grid: string
  tooltipBg: string
  tooltipBorder: string
  tooltipText: string
  emptyText: string
  emphasisText: string
  pieBorder: string
  emptyPie: string
  trendSeries: [TrendSeriesToken, TrendSeriesToken, TrendSeriesToken]
  pieColors: readonly string[]
}

const props = defineProps<Props>()
const themeStore = useThemeStore()

const trendChartRef = ref<HTMLElement>()
const categoryChartRef = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null
let categoryChart: echarts.ECharts | null = null

const fallbackTrendSeries: [TrendSeriesToken, TrendSeriesToken, TrendSeriesToken] = [
  { line: '#0f766e' },
  { line: '#ea580c' },
  { line: '#2563eb' },
]

const fallbackPieColors = ['#0f766e', '#0ea5e9', '#f59e0b', '#16a34a', '#f97316', '#1d4ed8', '#14b8a6', '#dc2626'] as const

const chartTokens = computed<ChartTokens>(() => {
  void themeStore.resolvedTheme

  if (typeof window === 'undefined') {
    return {
      axis: '#7c8ea1',
      grid: '#e5edf5',
      tooltipBg: 'rgba(255,255,255,0.98)',
      tooltipBorder: '#d9e4ec',
      tooltipText: '#203247',
      emptyText: '#94a3b8',
      emphasisText: '#0f1f2f',
      pieBorder: '#ffffff',
      emptyPie: '#cbd5e1',
      trendSeries: fallbackTrendSeries,
      pieColors: fallbackPieColors,
    }
  }

  const styles = getComputedStyle(document.documentElement)
  return {
    axis: styles.getPropertyValue('--chart-axis').trim() || '#7c8ea1',
    grid: styles.getPropertyValue('--chart-grid').trim() || '#e5edf5',
    tooltipBg: styles.getPropertyValue('--chart-tooltip-bg').trim() || 'rgba(255,255,255,0.98)',
    tooltipBorder: styles.getPropertyValue('--chart-tooltip-border').trim() || '#d9e4ec',
    tooltipText: styles.getPropertyValue('--chart-tooltip-text').trim() || '#203247',
    emptyText: styles.getPropertyValue('--text-muted').trim() || '#94a3b8',
    emphasisText: styles.getPropertyValue('--text-primary').trim() || '#0f1f2f',
    pieBorder: styles.getPropertyValue('--surface-1').trim() || '#ffffff',
    emptyPie: styles.getPropertyValue('--border-strong').trim() || '#cbd5e1',
    trendSeries: [
      {
        line: styles.getPropertyValue('--chart-series-user').trim() || fallbackTrendSeries[0].line,
      },
      {
        line: styles.getPropertyValue('--chart-series-article').trim() || fallbackTrendSeries[1].line,
      },
      {
        line: styles.getPropertyValue('--chart-series-message').trim() || fallbackTrendSeries[2].line,
      },
    ] as [TrendSeriesToken, TrendSeriesToken, TrendSeriesToken],
    pieColors: Array.from({ length: 8 }, (_, index) => (
      styles.getPropertyValue(`--chart-pie-${index + 1}`).trim() || fallbackPieColors[index] || fallbackPieColors[0]
    )),
  }
})

function toNumber(value: unknown): number {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : 0
}

function safeArray(value: unknown): number[] {
  return Array.isArray(value) ? value.map(toNumber) : []
}

function sumArray(values: number[]): number {
  return values.reduce((sum, item) => sum + toNumber(item), 0)
}

const trendSummary = computed(() => {
  const trend = props.trend || {}
  const users = safeArray(trend.users)
  const articles = safeArray(trend.articles)
  const messages = safeArray(trend.messages)
  const dates = Array.isArray(trend.dates) ? trend.dates : []

  let peakDate = '--'
  let peakCount = 0

  dates.forEach((date, idx) => {
    const total = toNumber(users[idx]) + toNumber(articles[idx]) + toNumber(messages[idx])
    if (total > peakCount) {
      peakDate = date
      peakCount = total
    }
  })

  return {
    users: sumArray(users),
    articles: sumArray(articles),
    messages: sumArray(messages),
    peakDate,
    peakCount,
  }
})

const trendMetricStyles = computed(() => {
  const [userSeries, articleSeries, messageSeries] = chartTokens.value.trendSeries
  return [
    { color: userSeries.line },
    { color: articleSeries.line },
    { color: messageSeries.line },
  ]
})

const categorySummary = computed(() => {
  const distribution = Array.isArray(props.categoryDistribution) ? props.categoryDistribution : []
  const total = distribution.reduce((sum, item) => sum + toNumber(item.value), 0)
  const sorted = [...distribution].sort((a, b) => toNumber(b.value) - toNumber(a.value))
  const top = sorted[0]

  if (!top || total <= 0) {
    return {
      total: 0,
      count: distribution.length,
      topName: '暂无分类',
      topShare: 0,
    }
  }

  return {
    total,
    count: distribution.length,
    topName: top.name,
    topShare: Math.round((toNumber(top.value) / total) * 100),
  }
})

function initTrendChart() {
  if (!trendChartRef.value) return

  trendChart ??= echarts.init(trendChartRef.value)

  const trend = props.trend || {}
  const dates = Array.isArray(trend.dates) ? trend.dates : []
  const users = safeArray(trend.users)
  const articles = safeArray(trend.articles)
  const messages = safeArray(trend.messages)
  const hasData = dates.length > 0
  const tokens = chartTokens.value
  const [userSeries, articleSeries, messageSeries] = tokens.trendSeries

  trendChart.setOption({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'line' },
      borderWidth: 1,
      borderColor: tokens.tooltipBorder,
      backgroundColor: tokens.tooltipBg,
      textStyle: { color: tokens.tooltipText, fontSize: 12 },
    },
    legend: {
      show: false,
    },
    grid: { top: 24, right: 12, bottom: 30, left: 42 },
    xAxis: {
      type: 'category',
      data: hasData ? dates : [],
      axisLabel: { color: tokens.axis, fontSize: 11 },
      axisLine: { lineStyle: { color: tokens.grid } },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: tokens.axis, fontSize: 11 },
      splitLine: { lineStyle: { color: tokens.grid, type: 'dashed' } },
    },
    series: hasData
      ? [
        {
          name: '新增用户',
          type: 'line',
          smooth: false,
          showSymbol: false,
          symbol: 'circle',
          symbolSize: 5,
          lineStyle: { width: 2, color: userSeries.line },
          itemStyle: { color: userSeries.line },
          data: users,
        },
        {
          name: '新增文章',
          type: 'line',
          smooth: false,
          showSymbol: false,
          symbol: 'circle',
          symbolSize: 5,
          lineStyle: { width: 2, color: articleSeries.line },
          itemStyle: { color: articleSeries.line },
          data: articles,
        },
        {
          name: '新增留言',
          type: 'line',
          smooth: false,
          showSymbol: false,
          symbol: 'circle',
          symbolSize: 5,
          lineStyle: { width: 2, color: messageSeries.line },
          itemStyle: { color: messageSeries.line },
          data: messages,
        },
      ]
      : [],
    graphic: hasData
      ? []
      : [
        {
          type: 'text',
          left: 'center',
          top: 'middle',
          style: {
            text: '暂无趋势数据',
            fill: tokens.emptyText,
            fontSize: 14,
            fontWeight: 500,
          },
        },
      ],
  }, true)
}

function initCategoryChart() {
  if (!categoryChartRef.value) return

  categoryChart ??= echarts.init(categoryChartRef.value)

  const tokens = chartTokens.value
  const distribution = Array.isArray(props.categoryDistribution) ? props.categoryDistribution : []
  const pieData = distribution
    .filter((item) => toNumber(item.value) > 0)
    .map((item, idx) => ({
      value: toNumber(item.value),
      name: item.name,
      itemStyle: { color: tokens.pieColors[idx % tokens.pieColors.length] },
    }))

  const hasData = pieData.length > 0

  categoryChart.setOption({
    tooltip: {
      trigger: 'item',
      borderWidth: 1,
      borderColor: tokens.tooltipBorder,
      backgroundColor: tokens.tooltipBg,
      textStyle: { color: tokens.tooltipText, fontSize: 12 },
      formatter: '{b}: {c} 篇 ({d}%)',
    },
    legend: {
      orient: 'vertical',
      right: 0,
      top: 'middle',
      itemWidth: 10,
      itemHeight: 10,
      itemGap: 12,
      textStyle: { color: tokens.axis, fontSize: 12 },
    },
    series: [
      {
        type: 'pie',
        radius: ['46%', '72%'],
        center: ['34%', '50%'],
        avoidLabelOverlap: false,
        label: { show: false },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 700,
            color: tokens.emphasisText,
            formatter: '{b}\n{d}%',
          },
        },
        itemStyle: {
          borderColor: tokens.pieBorder,
          borderWidth: 2,
          borderRadius: 2,
        },
        data: hasData
          ? pieData
          : [
            {
              value: 1,
              name: '暂无数据',
              itemStyle: { color: tokens.emptyPie },
            },
          ],
      },
    ],
  }, true)
}

function handleResize() {
  trendChart?.resize()
  categoryChart?.resize()
}

watch(
  () => [props.trend, props.categoryDistribution, themeStore.resolvedTheme],
  async () => {
    await nextTick()
    initTrendChart()
    initCategoryChart()
  },
  { immediate: false },
)

onMounted(async () => {
  await nextTick()
  initTrendChart()
  initCategoryChart()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  categoryChart?.dispose()
})
</script>

<template>
  <div class="charts-grid">
    <article class="chart-card trend-card">
      <div class="chart-head">
        <h3>近 7 天数据变化</h3>
        <div class="head-metrics">
          <span class="metric-pill" :style="trendMetricStyles[0]">用户 +{{ trendSummary.users }}</span>
          <span class="metric-pill" :style="trendMetricStyles[1]">文章 +{{ trendSummary.articles }}</span>
          <span class="metric-pill" :style="trendMetricStyles[2]">留言 +{{ trendSummary.messages }}</span>
        </div>
      </div>
      <p class="chart-note">峰值日期：{{ trendSummary.peakDate }}（总量 {{ trendSummary.peakCount }}）</p>
      <div ref="trendChartRef" class="chart-container"></div>
    </article>

    <article class="chart-card category-card">
      <div class="chart-head">
        <h3>分类占比</h3>
      </div>
      <p class="chart-note">占比最高分类：{{ categorySummary.topName }}（{{ categorySummary.topShare }}%）</p>
      <div ref="categoryChartRef" class="chart-container"></div>
      <div class="category-footnote">
        共 {{ categorySummary.total }} 篇内容，覆盖 {{ categorySummary.count }} 个分类。
      </div>
    </article>
  </div>
</template>

<style scoped>
.charts-grid {
  display: grid;
  grid-template-columns: 1.55fr 1fr;
  gap: 16px;
}

.chart-card {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  background: var(--surface-1);
  padding: 16px 20px 12px;
}

.chart-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.chart-head h3 {
  margin: 0;
  font-size: 14px;
  color: var(--text-primary);
  font-weight: 600;
}

.head-metrics {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 14px;
}

.metric-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 500;
  color: var(--text-muted);
}

.metric-pill::before {
  content: '';
  width: 6px;
  height: 6px;
  background: currentColor;
}

.chart-note {
  margin: 6px 0 0;
  color: var(--text-muted);
  font-size: 11.5px;
  font-variant-numeric: tabular-nums;
}

.chart-container {
  width: 100%;
  height: 300px;
  margin-top: 4px;
}

.category-footnote {
  margin-top: 8px;
  padding-top: 10px;
  border-top: 1px solid var(--border-color);
  color: var(--text-muted);
  font-size: 11.5px;
}

@media (max-width: 1280px) {
  .charts-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .chart-card {
    padding: 14px 16px 10px;
  }

  .chart-head {
    flex-direction: column;
  }

  .head-metrics {
    justify-content: flex-start;
  }
}
</style>










