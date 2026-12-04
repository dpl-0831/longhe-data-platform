<script setup>
/**
 * 环境趋势分析（src/views/analysis/trend.vue）
 *
 * 页面结构：
 * 1. 顶部：全局筛选卡片（地块 / 日期范围 / 快捷时间 / 查询）；
 * 2. 中间：四项环境指标（温度 / 湿度 / 光照 / CO₂）各自独立的折线图，2×2 网格排列；
 * 3. 底部：极值统计（左）+ 周期对比柱状图（右），各占 50%。
 *
 * 逻辑与视图分离：
 * - generateTrendData()  根据时间范围生成 Mock 数据
 * - computeStats()       根据数据计算极值统计
 * - buildMetricOption()  构建单个指标的折线图配置
 * - buildCompareOption() 构建柱状图配置
 * - refreshData()        查询/切换快捷时间时刷新数据并重绘
 */
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { init as echartsInit, linearGradient } from '@/utils/charts'
import { logger } from '@/utils/logger'
import { CHART_COLORS } from '@/utils/theme'

/* ========== 1. 字典配置 ========== */
/** 地块下拉选项 */
const plotOptions = ['1 号大棚', '2 号大棚', '3 号大棚', '试验田']

/** 快捷时间按钮 */
const quickRanges = [
  { label: '今天', days: 1 },
  { label: '近 7 天', days: 7 },
  { label: '近 30 天', days: 30 }
]

/** 指标图例与配色 */
const metricColors = {
  '温度': CHART_COLORS.primary, // 绿
  '湿度': '#3b82f6', // 蓝
  '光照': '#f59e0b', // 橙
  'CO₂': '#8b5cf6' // 紫
}

/** 四项指标拆分展示配置：key 对应 trendData 中的字段名 */
const metricConfigs = [
  { key: 'temperature', name: '温度', unit: '℃', max: 50 },
  { key: 'humidity', name: '湿度', unit: '%', max: 100 },
  { key: 'light', name: '光照', unit: 'lux', max: 2000 },
  { key: 'co2', name: 'CO₂', unit: 'ppm', max: 1200 }
]

/** 十六进制色 → rgba，用于面积渐变 */
const withAlpha = (hex, alpha) => {
  const v = hex.replace('#', '')
  const r = parseInt(v.slice(0, 2), 16)
  const g = parseInt(v.slice(2, 4), 16)
  const b = parseInt(v.slice(4, 6), 16)
  return `rgba(${r}, ${g}, ${b}, ${alpha})`
}

/** 模拟请求延迟（ms）与单周期采样点数（集中配置，替代散落的魔法值） */
const SIMULATE_DELAY_MS = 600
/** 最长查询跨度（天）：超过即视为超出本月范围，阻止查询并提示 */
const MAX_QUERY_DAYS = 30
const POINT_COUNT = 24

/** 地块基线偏移：由地块名派生、结果确定，使不同地块数据可区分（Mock 演示用） */
const plotOffset = (plot) => {
  const seed = [...String(plot)].reduce((sum, ch) => sum + ch.charCodeAt(0), 0)
  return { temp: (seed % 7) - 3, humidity: (seed % 9) - 4 }
}

/* ========== 2. 工具函数：日期格式化 ========== */
/** YYYY-MM-DD */
const formatDate = (date) => {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

/** 根据跨度生成 X 轴标签（点数取 POINT_COUNT）；range=[start,end] 时锚定用户选择的区间而非今天 */
const buildTimeAxis = (days, range) => {
  if (days === 1) {
    // 今天：按小时
    return Array.from(
      { length: POINT_COUNT },
      (_, i) => `${String(i).padStart(2, '0')}:00`
    )
  }

  // 多天：按日期（取跨度内等距的采样点）；锚点 = 区间终点（未传区间时兜底为今天）
  let anchor = new Date()
  if (range && range[0] && range[1]) {
    anchor = new Date(range[1])
  }
  return Array.from({ length: POINT_COUNT }, (_, i) => {
    const offset = Math.round((days - 1) * (i / (POINT_COUNT - 1)))
    const date = new Date(anchor)
    date.setDate(anchor.getDate() - offset)
    return `${formatDate(date).slice(5)}`
  })
}

/* ========== 3. 数据模拟 ========== */
/** 生成随机数（min ~ max） */
const randomBetween = (min, max) => Math.round((Math.random() * (max - min) + min) * 10) / 10

/** 基础随机量，用于同一周期内多次刷新的轻微波动 */
const jitter = () => (Math.random() - 0.5) * 6

/**
 * 根据时间范围与地块生成一个周期的 Mock 数据
 * 温度/湿度走正弦昼夜规律并叠加地块基线偏移，光照/CO₂ 带随机波动
 */
function generateTrendData(days, plot, range) {
  const timeAxis = buildTimeAxis(days, range)
  const offset = plotOffset(plot)

  const temperature = []
  const humidity = []
  const light = []
  const co2 = []

  for (let i = 0; i < POINT_COUNT; i++) {
    // 昼夜正弦曲线：温度 15~35，湿度 40~85（叠加地块偏移）
    const phase = (i / (POINT_COUNT - 1)) * Math.PI
    temperature.push(
      Math.round((25 + offset.temp + Math.sin(phase) * 10 + jitter() * 0.4) * 10) / 10
    )
    humidity.push(
      Math.round((62 + offset.humidity - Math.sin(phase) * 22 + jitter() * 0.6) * 10) / 10
    )
    // 光照：白天高、夜间低，范围 0~1800
    light.push(Math.round(Math.max(0, Math.sin(phase) * 1750 + jitter() * 30)))
    // CO₂：范围 200~1200
    co2.push(Math.round(600 + Math.cos(phase) * 300 + jitter() * 40))
  }

  return { timeAxis, temperature, humidity, light, co2 }
}

/**
 * 根据数据计算极值统计
 * 返回最高温度、最低湿度、平均光照、平均 CO₂ 及周期对比所需的当前/上一周期均值
 * @param {object} data 当前周期数据
 * @param {object} [prev] 上一周期数据（缺省时按当前周期兜底）
 */
function computeStats(data, prev) {
  // 边界防御：数据为空时返回占位值，避免空数组产出 Infinity / NaN
  if (!data || !data.temperature || data.temperature.length === 0) {
    return {
      maxTemperature: { value: '-', time: '--' },
      minHumidity: { value: '-', time: '--' },
      avgLight: '-',
      avgCo2: '-',
      avgTemperature: '-',
      avgHumidity: '-',
      prevAvgTemperature: '-',
      prevAvgHumidity: '-'
    }
  }

  const findMaxTime = (arr) => {
    const max = Math.max(...arr)
    return { value: max, time: data.timeAxis[arr.indexOf(max)] }
  }
  const findMinTime = (arr) => {
    const min = Math.min(...arr)
    return { value: min, time: data.timeAxis[arr.indexOf(min)] }
  }
  const average = (arr) =>
    arr.length
      ? Math.round((arr.reduce((sum, v) => sum + v, 0) / arr.length) * 10) / 10
      : 0

  const hasPrev = prev && prev.temperature && prev.temperature.length > 0

  return {
    maxTemperature: findMaxTime(data.temperature),
    minHumidity: findMinTime(data.humidity),
    avgLight: average(data.light),
    avgCo2: average(data.co2),
    // 周期对比：当前 / 上一周期均值全部由真实序列计算，不再使用写死的偏移量
    avgTemperature: average(data.temperature),
    avgHumidity: average(data.humidity),
    prevAvgTemperature: hasPrev ? average(prev.temperature) : average(data.temperature),
    prevAvgHumidity: hasPrev ? average(prev.humidity) : average(data.humidity)
  }
}

/* ========== 4. 筛选条件 ========== */
/** 当前筛选状态 */
const filter = reactive({
  plot: '1 号大棚',
  dateRange: null, // ['YYYY-MM-DD', 'YYYY-MM-DD']
  quick: 7 // 默认近 7 天
})

/** 数据加载中 */
const loading = ref(false)

/** 查询延迟定时器（组件卸载时清理，避免回调作用于已销毁页面） */
let searchTimer = null

/** 趋势数据（初始为近 7 天）：current 当前周期 / prev 上一周期 */
const trendData = ref({
  current: generateTrendData(7, '1 号大棚'),
  prev: generateTrendData(7, '1 号大棚')
})
/** 统计结果（含周期对比均值） */
const stats = computed(() =>
  computeStats(trendData.value.current, trendData.value.prev)
)

/** 应用快捷时间按钮：同步日期范围 */
const applyQuickRange = (days) => {
  filter.quick = days
  syncDateRange(days)
}

/** 根据天数反算日期范围 */
const syncDateRange = (days) => {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - (days - 1))
  filter.dateRange = [formatDate(start), formatDate(end)]
}

/** 由筛选条件解析采样天数：自定义日期范围优先，其次快捷周期（修复日期筛选不生效缺陷） */
const resolveDays = () => {
  const [start, end] = filter.dateRange || []
  if (start && end) {
    const days = Math.round((new Date(end) - new Date(start)) / 86400000) + 1
    return Math.min(Math.max(days, 1), 30)
  }
  return filter.quick
}

/** 按当前筛选条件（地块 + 时间范围）重新生成当前与上一周期数据 */
const refreshData = () => {
  const days = resolveDays()
  const plot = filter.plot
  const range = filter.dateRange

  // 上一周期 = 当前区间起点往前推一个完整周期（修复此前 prev 同样锚定今天导致的对比区间重叠）
  let prevRange = null
  if (range && range[0] && range[1]) {
    const prevEnd = new Date(range[0])
    prevEnd.setDate(prevEnd.getDate() - 1)
    const prevStart = new Date(prevEnd)
    prevStart.setDate(prevEnd.getDate() - (days - 1))
    prevRange = [formatDate(prevStart), formatDate(prevEnd)]
  }

  trendData.value = {
    current: generateTrendData(days, plot, range),
    prev: generateTrendData(days, plot, prevRange)
  }
}

/** 查询：模拟请求延迟后按筛选条件刷新数据（含埋点与失败兜底） */
const handleSearch = () => {
  // 最长只能查询本月（30 天）跨度：选区 >= 31 天时提示并阻止本次查询
  const [start, end] = filter.dateRange || []
  if (start && end) {
    const span = Math.round((new Date(end) - new Date(start)) / 86400000) + 1
    if (span > MAX_QUERY_DAYS) {
      ElMessage.warning(
        `时间范围过长（${span} 天）：最多只能查询本月（${MAX_QUERY_DAYS} 天）内的环境数据，请缩小时间范围`
      )
      logger.warn('trend.query.rejected', { start, end, span })
      return
    }
  }

  loading.value = true
  const startedAt = Date.now()
  logger.info('trend.query.start', { plot: filter.plot, days: resolveDays() })

  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    try {
      refreshData()
      renderMetricCharts()
      renderCompareChart()
      logger.info('trend.query.done', {
        plot: filter.plot,
        days: resolveDays(),
        points: trendData.value.current.temperature.length,
        durationMs: Date.now() - startedAt
      })
      ElMessage.success('数据已刷新')
    } catch (error) {
      logger.error('trend.query.failed', { message: error?.message })
      ElMessage.error('数据刷新失败，请稍后重试')
    } finally {
      loading.value = false
    }
  }, SIMULATE_DELAY_MS)
}

/* ========== 5. ECharts：四项指标折线图（各自独立） ========== */
/** 图表 DOM 与实例：以指标 key 为键，避免四个实例互相覆盖 */
const chartEls = {}
const metricCharts = {}

/** 模板函数式 ref：收集每个指标卡的容器 */
const setChartEl = (key, el) => {
  if (el) chartEls[key] = el
}

/** 构建单个指标的折线图配置（单一 Y 轴、单一图例，便于单独查看） */
function buildMetricOption(metric, data) {
  const color = metricColors[metric.name]

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { lineStyle: { color: CHART_COLORS.divider } },
      backgroundColor: 'rgba(255, 255, 255, 0.96)',
      borderColor: CHART_COLORS.divider,
      textStyle: { color: CHART_COLORS.textPrimary, fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(0,0,0,0.06); border-radius: 8px;',
      valueFormatter: (value) => `${value} ${metric.unit}`
    },
    legend: {
      top: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 26,
      textStyle: { color: CHART_COLORS.textSecondary, fontSize: 12 }
    },
    // ECharts 6 已废弃 grid.containLabel，改用 outerBoundsMode: 'same'（等价：网格收缩以容纳轴标签）
    grid: { left: 8, right: 8, top: 48, bottom: 8, outerBoundsMode: 'same', outerBoundsContain: 'axisLabel' },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: data.timeAxis,
      axisLine: { lineStyle: { color: CHART_COLORS.divider } },
      axisTick: { show: false },
      axisLabel: { color: CHART_COLORS.textLight, fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      max: metric.max,
      name: metric.unit,
      nameTextStyle: { color: CHART_COLORS.textLight, fontSize: 11 },
      splitLine: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: CHART_COLORS.textLight, fontSize: 11 }
    },
    series: [
      {
        name: metric.name,
        type: 'line',
        smooth: true,
        symbol: 'none',
        data: data[metric.key],
        lineStyle: { width: 2.5, color },
        itemStyle: { color },
        areaStyle: {
          color: linearGradient([
            { offset: 0, color: withAlpha(color, 0.18) },
            { offset: 1, color: withAlpha(color, 0.01) }
          ])
        }
      }
    ]
  }
}

/** 重绘四张指标图 */
const renderMetricCharts = () => {
  const data = trendData.value.current
  metricConfigs.forEach((metric) => {
    metricCharts[metric.key]?.setOption(buildMetricOption(metric, data))
  })
}

/* ========== 6. ECharts：周期对比柱状图 ========== */
const compareChartRef = ref(null)
let compareChart = null

/** 构建柱状图配置（当前周期 vs 上一周期） */
function buildCompareOption(stat) {
  const categories = ['平均温度', '平均湿度']

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(255, 255, 255, 0.96)',
      borderColor: CHART_COLORS.divider,
      textStyle: { color: CHART_COLORS.textPrimary, fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(0,0,0,0.06); border-radius: 8px;'
    },
    legend: {
      top: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 20,
      textStyle: { color: CHART_COLORS.textSecondary, fontSize: 12 }
    },
    // ECharts 6 已废弃 grid.containLabel，改用 outerBoundsMode: 'same'（等价：网格收缩以容纳轴标签）
    grid: { left: 8, right: 8, top: 40, bottom: 8, outerBoundsMode: 'same', outerBoundsContain: 'axisLabel' },
    xAxis: {
      type: 'category',
      data: categories,
      axisLine: { lineStyle: { color: CHART_COLORS.divider } },
      axisTick: { show: false },
      axisLabel: { color: CHART_COLORS.textLight, fontSize: 12 }
    },
    yAxis: {
      type: 'value',
      max: 100,
      splitLine: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: CHART_COLORS.textLight, fontSize: 11 }
    },
    series: [
      {
        name: '当前周期',
        type: 'bar',
        barWidth: 18,
        itemStyle: { color: CHART_COLORS.primary, borderRadius: [6, 6, 0, 0] }, // 浅绿
        data: [stat.avgTemperature, stat.avgHumidity]
      },
      {
        name: '上一周期',
        type: 'bar',
        barWidth: 18,
        itemStyle: { color: CHART_COLORS.axis, borderRadius: [6, 6, 0, 0] }, // 浅灰
        data: [stat.prevAvgTemperature, stat.prevAvgHumidity]
      }
    ]
  }
}

/** 重绘柱状图 */
const renderCompareChart = () => {
  compareChart?.setOption(buildCompareOption(stats.value))
}

/* ========== 7. 生命周期：初始化 / 销毁 / 自适应 ========== */
let resizeTimer = null

/** 自适应（150ms 防抖，拖动窗口期间避免频繁重排） */
const handleResize = () => {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(() => {
    Object.values(metricCharts).forEach((chart) => chart?.resize())
    compareChart?.resize()
  }, 150)
}

onMounted(() => {
  // 默认日期范围：近 7 天
  syncDateRange(7)

  try {
    // 容器判空 + 失败可观测：初始化异常记入日志，等待上报端点接入
    metricConfigs.forEach((metric) => {
      const el = chartEls[metric.key]
      metricCharts[metric.key] = el ? echartsInit(el) : null
    })
    compareChart = compareChartRef.value ? echartsInit(compareChartRef.value) : null
    const ready = metricConfigs.every((metric) => metricCharts[metric.key]) && compareChart
    if (!ready) throw new Error('图表容器未就绪')

    renderMetricCharts()
    renderCompareChart()
    logger.info('trend.chart.init', { ok: true })
  } catch (error) {
    logger.error('trend.chart.init.failed', { message: error?.message })
  }

  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  clearTimeout(resizeTimer)
  clearTimeout(searchTimer)
  Object.values(metricCharts).forEach((chart) => chart?.dispose())
  Object.keys(metricCharts).forEach((key) => delete metricCharts[key])
  compareChart?.dispose()
  compareChart = null
})
</script>

<template>
  <div class="trend-page">
    <!-- ==================== 1. 顶部全局筛选区 ==================== -->
    <el-card class="filter-card">
      <div class="filter-row">
        <!-- 地块选择 -->
        <div class="filter-item">
          <span class="filter-label">地块</span>
          <el-select v-model="filter.plot" class="filter-select" placeholder="请选择地块">
            <el-option v-for="item in plotOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </div>

        <!-- 日期范围 -->
        <div class="filter-item">
          <span class="filter-label">时间范围</span>
          <el-date-picker
            v-model="filter.dateRange"
            class="filter-date"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            clearable
          />
        </div>

        <!-- 快捷时间按钮 -->
        <div class="filter-item">
          <span class="filter-label">快捷</span>
          <el-radio-group v-model="filter.quick" class="quick-group">
            <el-radio-button
              v-for="item in quickRanges"
              :key="item.days"
              :value="item.days"
              @click="applyQuickRange(item.days)"
            >
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
        </div>

        <!-- 查询按钮 -->
        <el-button
          class="search-btn"
          :icon="Search"
          :loading="loading"
          @click="handleSearch"
        >
          查询
        </el-button>
      </div>
    </el-card>

    <!-- ==================== 2. 四项指标趋势（各自独立成表） ==================== -->
    <div class="metric-head">
      <h3 class="card-title">多指标环境趋势对比</h3>
      <span class="card-subtitle">当前地块：{{ filter.plot }}</span>
    </div>

    <div class="metric-grid">
      <el-card v-for="metric in metricConfigs" :key="metric.key" class="metric-card">
        <div class="card-head">
          <h3 class="card-title">{{ metric.name }}</h3>
          <span class="card-subtitle">单位：{{ metric.unit }}</span>
        </div>
        <div :ref="(el) => setChartEl(metric.key, el)" class="metric-chart"></div>
      </el-card>
    </div>

    <!-- ==================== 3. 底部统计与对比 ==================== -->
    <div class="bottom-row">
      <!-- 左：极值统计 -->
      <el-card class="stats-card">
        <div class="card-head">
          <h3 class="card-title">极值统计</h3>
        </div>

        <ul class="stats-list">
          <li class="stats-item">
            <div class="stats-info">
              <span class="stats-label">最高温度</span>
              <span class="stats-time">{{ stats.maxTemperature.time }}</span>
            </div>
            <span class="stats-value">
              {{ stats.maxTemperature.value }}<i class="stats-unit">℃</i>
            </span>
          </li>

          <li class="stats-item">
            <div class="stats-info">
              <span class="stats-label">最低湿度</span>
              <span class="stats-time">{{ stats.minHumidity.time }}</span>
            </div>
            <span class="stats-value">
              {{ stats.minHumidity.value }}<i class="stats-unit">%</i>
            </span>
          </li>

          <li class="stats-item">
            <div class="stats-info">
              <span class="stats-label">平均光照</span>
              <span class="stats-time">全周期均值</span>
            </div>
            <span class="stats-value">
              {{ stats.avgLight }}<i class="stats-unit">lux</i>
            </span>
          </li>

          <li class="stats-item">
            <div class="stats-info">
              <span class="stats-label">平均 CO₂</span>
              <span class="stats-time">全周期均值</span>
            </div>
            <span class="stats-value">
              {{ stats.avgCo2 }}<i class="stats-unit">ppm</i>
            </span>
          </li>
        </ul>
      </el-card>

      <!-- 右：数据对比 -->
      <el-card class="compare-card">
        <div class="card-head">
          <h3 class="card-title">数据对比</h3>
          <span class="card-subtitle">当前周期 vs 上一周期</span>
        </div>
        <div ref="compareChartRef" class="compare-chart"></div>
      </el-card>
    </div>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.trend-page {
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 通用卡片 ========== */
.filter-card,
.metric-card,
.stats-card,
.compare-card {
  background-color: #ffffff;
  border: none;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);

  :deep(.el-card__body) {
    padding: 22px 24px;
  }
}

.metric-head,
.bottom-row {
  margin-top: 20px;
}

.metric-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.card-subtitle {
  font-size: 12px;
  color: var(--text-placeholder);
}

/* ========== 1. 顶部筛选区 ========== */
.filter-row {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-label {
  font-size: 13px;
  color: var(--text-secondary);
  white-space: nowrap;
}

/* 浅灰底、无边框控件 */
.filter-select {
  width: 160px;

  :deep(.el-select__wrapper) {
    padding: 4px 14px;
    background-color: var(--bg-page);
    border-radius: 8px;
    box-shadow: none;
  }
}

.filter-date {
  width: 260px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: var(--bg-page);
    border-radius: 8px;
    box-shadow: none;
  }
}

/* 快捷时间按钮组 */
.quick-group {
  :deep(.el-radio-button__inner) {
    padding: 8px 18px;
    background-color: var(--bg-page);
    border: none;
    border-radius: 8px;
    color: var(--text-regular);
    box-shadow: none;
  }

  :deep(.el-radio-button.is-active .el-radio-button__inner) {
    background-color: #ecfdf5;
    color: var(--success);
    font-weight: 600;
    box-shadow: none;
  }
}

/* 查询按钮：黑底白字胶囊 */
.search-btn {
  --el-button-text-color: #ffffff;
  --el-button-bg-color: var(--text-primary);
  --el-button-border-color: var(--text-primary);
  --el-button-hover-text-color: #ffffff;
  --el-button-hover-bg-color: #000000;
  --el-button-hover-border-color: #000000;

  height: 40px;
  padding: 0 28px;
  border-radius: 20px;
  font-weight: 500;
}

/* ========== 2. 四项指标图表 ========== */
.metric-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  margin-top: 12px;
}

.metric-chart {
  width: 100%;
  height: 260px;
}

/* ========== 3. 底部两栏 ========== */
.bottom-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

/* 极值统计列表 */
.stats-list {
  margin-top: 4px;
}

.stats-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 15px 0;
  border-bottom: 1px solid var(--border-light);

  &:last-child {
    border-bottom: none;
  }
}

.stats-info {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.stats-label {
  font-size: 13px;
  color: var(--text-regular);
}

.stats-time {
  font-size: 11px;
  color: var(--text-placeholder);
}

/* 数字加粗 */
.stats-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.stats-unit {
  margin-left: 4px;
  font-size: 12px;
  font-style: normal;
  font-weight: 400;
  color: var(--text-placeholder);
}

/* 对比柱状图 */
.compare-chart {
  width: 100%;
  height: 240px;
}

/* ========== 响应式 ========== */
@media (max-width: 1100px) {
  .metric-grid {
    grid-template-columns: 1fr;
  }

  .bottom-row {
    grid-template-columns: 1fr;
  }
}
</style>
