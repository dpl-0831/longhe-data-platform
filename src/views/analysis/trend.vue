<script setup>
/**
 * 环境趋势分析（src/views/analysis/trend.vue）
 *
 * 页面结构：
 * 1. 顶部：全局筛选卡片（地块 / 日期范围 / 快捷时间 / 查询）；
 * 2. 中间：多指标环境趋势对比（多 Y 轴折线图，高度 400px）；
 * 3. 底部：极值统计（左）+ 周期对比柱状图（右），各占 50%。
 *
 * 逻辑与视图分离：
 * - generateTrendData()  根据时间范围生成 Mock 数据
 * - computeStats()       根据数据计算极值统计
 * - buildTrendOption()   构建折线图配置
 * - buildCompareOption() 构建柱状图配置
 * - refreshData()        查询/切换快捷时间时刷新数据并重绘
 */
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import * as echarts from 'echarts'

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
const metricLegend = ['温度', '湿度', '光照', 'CO₂']
const metricColors = {
  '温度': '#10b981', // 绿
  '湿度': '#3b82f6', // 蓝
  '光照': '#f59e0b', // 橙
  'CO₂': '#8b5cf6' // 紫
}

/* ========== 2. 工具函数：日期格式化 ========== */
/** YYYY-MM-DD */
const formatDate = (date) => {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

/** 根据跨度生成 X 轴标签（点数固定 24 个） */
const buildTimeAxis = (days) => {
  if (days === 1) {
    // 今天：按小时
    return Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)
  }

  // 多天：按日期（取跨度内等距的 24 个点）
  const today = new Date()
  return Array.from({ length: 24 }, (_, i) => {
    const offset = Math.round((days - 1) * (i / 23))
    const date = new Date(today)
    date.setDate(today.getDate() - offset)
    return `${formatDate(date).slice(5)}`
  })
}

/* ========== 3. 数据模拟 ========== */
/** 生成随机数（min ~ max） */
const randomBetween = (min, max) => Math.round((Math.random() * (max - min) + min) * 10) / 10

/** 基础随机量，用于同一周期内多次刷新的轻微波动 */
const jitter = () => (Math.random() - 0.5) * 6

/**
 * 根据时间范围生成 24 个时间点的 Mock 数据
 * 温度/湿度走正弦昼夜规律，光照/CO₂ 带随机波动
 */
function generateTrendData(days) {
  const timeAxis = buildTimeAxis(days)

  const temperature = []
  const humidity = []
  const light = []
  const co2 = []

  for (let i = 0; i < 24; i++) {
    // 昼夜正弦曲线：温度 15~35，湿度 40~85
    const phase = (i / 23) * Math.PI
    temperature.push(
      Math.round((25 + Math.sin(phase) * 10 + jitter() * 0.4) * 10) / 10
    )
    humidity.push(
      Math.round((62 - Math.sin(phase) * 22 + jitter() * 0.6) * 10) / 10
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
 * 返回最高温度、最低湿度、平均光照、平均 CO₂ 及其对应时间
 */
function computeStats(data) {
  const findMaxTime = (arr) => {
    const max = Math.max(...arr)
    return { value: max, index: arr.indexOf(max), time: data.timeAxis[arr.indexOf(max)] }
  }
  const findMinTime = (arr) => {
    const min = Math.min(...arr)
    return { value: min, index: arr.indexOf(min), time: data.timeAxis[arr.indexOf(min)] }
  }
  const average = (arr) => Math.round((arr.reduce((sum, v) => sum + v, 0) / arr.length) * 10) / 10

  const highTemp = findMaxTime(data.temperature)
  const lowHumidity = findMinTime(data.humidity)
  const avgLight = average(data.light)
  const avgCo2 = average(data.co2)

  return {
    maxTemperature: { value: highTemp.value, time: highTemp.time },
    minHumidity: { value: lowHumidity.value, time: lowHumidity.time },
    avgLight,
    avgCo2,
    // 周期对比用：当前周期与上一周期的平均温度
    avgTemperature: average(data.temperature),
    prevAvgTemperature: Math.round((average(data.temperature) - 2.6 + jitter() * 0.3) * 10) / 10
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

/** 趋势数据（初始为近 7 天） */
const trendData = ref(generateTrendData(7))
/** 统计结果 */
const stats = computed(() => computeStats(trendData.value))

/** 应用快捷时间按钮：同步日期范围并刷新 */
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

/** 查询：模拟请求延迟后刷新数据 */
const handleSearch = () => {
  loading.value = true
  setTimeout(() => {
    trendData.value = generateTrendData(filter.quick)
    renderTrendChart()
    renderCompareChart()
    loading.value = false
    ElMessage.success('数据已刷新')
  }, 600)
}

/* ========== 5. ECharts：趋势折线图 ========== */
const trendChartRef = ref(null)
let trendChart = null

/** 构建折线图配置 */
function buildTrendOption(data) {
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { lineStyle: { color: '#e5e7eb' } },
      backgroundColor: 'rgba(255, 255, 255, 0.96)',
      borderColor: '#e5e7eb',
      textStyle: { color: '#111827', fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(0,0,0,0.06); border-radius: 8px;'
    },
    legend: {
      top: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 26,
      textStyle: { color: '#6b7280', fontSize: 12 }
    },
    grid: { left: 8, right: 8, top: 48, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: data.timeAxis,
      axisLine: { lineStyle: { color: '#e5e7eb' } }, // 坐标轴极浅
      axisTick: { show: false },
      axisLabel: { color: '#9ca3af', fontSize: 11 }
    },
    yAxis: [
      {
        // 左轴：温度 / 湿度（0-100）
        type: 'value',
        max: 100,
        name: '温度 / 湿度',
        nameTextStyle: { color: '#9ca3af', fontSize: 11 },
        splitLine: { show: false }, // 隐藏网格线
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#9ca3af', fontSize: 11 }
      },
      {
        // 右轴：光照 / CO₂（0-2000）
        type: 'value',
        max: 2000,
        name: '光照 / CO₂',
        nameTextStyle: { color: '#9ca3af', fontSize: 11 },
        splitLine: { show: false },
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#9ca3af', fontSize: 11 }
      }
    ],
    series: [
      {
        name: '温度',
        type: 'line',
        smooth: true, // 平滑曲线
        symbol: 'none',
        data: data.temperature,
        lineStyle: { width: 2.5, color: metricColors.温度 },
        itemStyle: { color: metricColors.温度 }
      },
      {
        name: '湿度',
        type: 'line',
        smooth: true,
        symbol: 'none',
        data: data.humidity,
        lineStyle: { width: 2.5, color: metricColors.湿度 },
        itemStyle: { color: metricColors.湿度 }
      },
      {
        name: '光照',
        type: 'line',
        smooth: true,
        symbol: 'none',
        yAxisIndex: 1,
        data: data.light,
        lineStyle: { width: 2.5, color: metricColors.光照 },
        itemStyle: { color: metricColors.光照 }
      },
      {
        name: 'CO₂',
        type: 'line',
        smooth: true,
        symbol: 'none',
        yAxisIndex: 1,
        data: data.co2,
        lineStyle: { width: 2.5, color: metricColors['CO₂'] },
        itemStyle: { color: metricColors['CO₂'] }
      }
    ]
  }
}

/** 重绘趋势图 */
const renderTrendChart = () => {
  trendChart?.setOption(buildTrendOption(trendData.value))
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
      borderColor: '#e5e7eb',
      textStyle: { color: '#111827', fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(0,0,0,0.06); border-radius: 8px;'
    },
    legend: {
      top: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 20,
      textStyle: { color: '#6b7280', fontSize: 12 }
    },
    grid: { left: 8, right: 8, top: 40, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: categories,
      axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisTick: { show: false },
      axisLabel: { color: '#9ca3af', fontSize: 12 }
    },
    yAxis: {
      type: 'value',
      max: 100,
      splitLine: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#9ca3af', fontSize: 11 }
    },
    series: [
      {
        name: '当前周期',
        type: 'bar',
        barWidth: 18,
        itemStyle: { color: '#10b981', borderRadius: [6, 6, 0, 0] }, // 浅绿
        data: [stat.avgTemperature, Math.round(trendData.value.humidity.reduce((s, v) => s + v, 0) / 24)]
      },
      {
        name: '上一周期',
        type: 'bar',
        barWidth: 18,
        itemStyle: { color: '#d1d5db', borderRadius: [6, 6, 0, 0] }, // 浅灰
        data: [
          stat.prevAvgTemperature,
          Math.round(
            (trendData.value.humidity.reduce((s, v) => s + v, 0) / 24) + 4
          )
        ]
      }
    ]
  }
}

/** 重绘柱状图 */
const renderCompareChart = () => {
  compareChart?.setOption(buildCompareOption(stats.value))
}

/* ========== 7. 生命周期：初始化 / 销毁 / 自适应 ========== */
const handleResize = () => {
  trendChart?.resize()
  compareChart?.resize()
}

onMounted(() => {
  // 默认日期范围：近 7 天
  syncDateRange(7)

  trendChart = echarts.init(trendChartRef.value)
  compareChart = echarts.init(compareChartRef.value)

  renderTrendChart()
  renderCompareChart()

  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  compareChart?.dispose()
  trendChart = null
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

    <!-- ==================== 2. 核心趋势图表 ==================== -->
    <el-card class="chart-card">
      <div class="card-head">
        <h3 class="card-title">多指标环境趋势对比</h3>
        <span class="card-subtitle">当前地块：{{ filter.plot }}</span>
      </div>
      <div ref="trendChartRef" class="trend-chart"></div>
    </el-card>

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
.chart-card,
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

.chart-card,
.bottom-row {
  margin-top: 20px;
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
  color: #111827;
}

.card-subtitle {
  font-size: 12px;
  color: #9ca3af;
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
  color: #6b7280;
  white-space: nowrap;
}

/* 浅灰底、无边框控件 */
.filter-select {
  width: 160px;

  :deep(.el-select__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 8px;
    box-shadow: none;
  }
}

.filter-date {
  width: 260px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 8px;
    box-shadow: none;
  }
}

/* 快捷时间按钮组 */
.quick-group {
  :deep(.el-radio-button__inner) {
    padding: 8px 18px;
    background-color: #f5f5f6;
    border: none;
    border-radius: 8px;
    color: #4b5563;
    box-shadow: none;
  }

  :deep(.el-radio-button.is-active .el-radio-button__inner) {
    background-color: #ecfdf5;
    color: #10b981;
    font-weight: 600;
    box-shadow: none;
  }
}

/* 查询按钮：黑底白字胶囊 */
.search-btn {
  --el-button-text-color: #ffffff;
  --el-button-bg-color: #111827;
  --el-button-border-color: #111827;
  --el-button-hover-text-color: #ffffff;
  --el-button-hover-bg-color: #000000;
  --el-button-hover-border-color: #000000;

  height: 40px;
  padding: 0 28px;
  border-radius: 20px;
  font-weight: 500;
}

/* ========== 2. 趋势图表 ========== */
.trend-chart {
  width: 100%;
  height: 400px; /* 图表高度 400px */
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
  border-bottom: 1px solid #f1f5f9;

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
  color: #4b5563;
}

.stats-time {
  font-size: 11px;
  color: #9ca3af;
}

/* 数字加粗 */
.stats-value {
  font-size: 22px;
  font-weight: 700;
  color: #111827;
}

.stats-unit {
  margin-left: 4px;
  font-size: 12px;
  font-style: normal;
  font-weight: 400;
  color: #9ca3af;
}

/* 对比柱状图 */
.compare-chart {
  width: 100%;
  height: 240px;
}

/* ========== 响应式 ========== */
@media (max-width: 1100px) {
  .bottom-row {
    grid-template-columns: 1fr;
  }
}
</style>
