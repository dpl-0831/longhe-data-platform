<script setup>
/**
 * 工作台 / 数据看板（src/views/dashboard/index.vue）
 *
 * 页面结构：
 * 1. 顶部 4 个指标卡片；
 * 2. 中间双图表：左「环境温湿度趋势」双折线，右「设备运行状态」环形图；
 * 3. 底部「实时环境告警」列表。
 *
 * ECharts 生命周期：
 * - onMounted 初始化图表并 setOption；
 * - window resize 时调用 chart.resize() 自适应；
 * - onUnmounted 移除监听并 dispose 销毁实例。
 */
import { onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import {
  Sunny,
  Odometer,
  Monitor,
  Bell,
  CaretTop,
  CaretBottom
} from '@element-plus/icons-vue'

/* ========== 1. 顶部指标数据 ========== */
/**
 * 使用 ref 包裹，便于实时模拟时驱动视图更新。
 * value 保持字符串，直接渲染时不会带上单位小数。
 */
const kpiList = ref([
  {
    label: '今日均温',
    value: '26.5',
    unit: '℃',
    icon: Sunny,
    iconClass: 'kpi-icon--green',
    trend: '2.1%',
    trendType: 'up', // 绿色上升
    valueClass: ''
  },
  {
    label: '土壤湿度',
    value: '65.0',
    unit: '%',
    icon: Odometer,
    iconClass: 'kpi-icon--blue',
    trend: '3.4%',
    trendType: 'down', // 蓝色下降
    valueClass: ''
  },
  {
    label: '在线设备数',
    value: '128',
    unit: '台',
    icon: Monitor,
    iconClass: 'kpi-icon--green',
    trend: '',
    trendType: '',
    valueClass: ''
  },
  {
    label: '今日告警',
    value: '3',
    unit: '条',
    icon: Bell,
    iconClass: 'kpi-icon--red',
    trend: '',
    trendType: '',
    valueClass: 'kpi-value--danger' // 红色数字
  }
])

/* ========== 2. 图表数据 ========== */
/** 24 小时时间轴 */
const hours = Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)
/** 温度（℃） */
const temperatureData = [
  18.4, 17.9, 17.3, 17.0, 16.8, 17.2, 18.5, 20.4, 22.8, 24.6, 25.9, 26.5,
  27.2, 27.6, 27.1, 26.2, 25.0, 23.8, 22.6, 21.4, 20.5, 19.8, 19.2, 18.7
]
/** 湿度（%） */
const humidityData = [
  78, 80, 82, 84, 85, 83, 79, 75, 71, 68, 66, 65, 64, 63, 65, 67, 69, 72,
  74, 76, 77, 78, 79, 80
]

/** 设备运行状态（合计 128，与顶部指标一致） */
const deviceStatusData = [
  { name: '在线', value: 98, itemStyle: { color: '#10b981' } },
  { name: '离线', value: 24, itemStyle: { color: '#9ca3af' } },
  { name: '告警', value: 6, itemStyle: { color: '#ef4444' } }
]

/* ========== 3. 告警列表 ========== */
const alertList = [
  {
    id: 1,
    title: '1 号大棚温度过高',
    desc: '当前 38.6℃，超出阈值 3.6℃',
    time: '12:24',
    level: 'danger',
    handled: false
  },
  {
    id: 2,
    title: '2 号大棚土壤过干',
    desc: '当前湿度 31%，低于阈值 12%',
    time: '11:05',
    level: 'warning',
    handled: false
  },
  {
    id: 3,
    title: '试验田灌溉设备离线',
    desc: '设备已离线 25 分钟，请检查供电',
    time: '09:48',
    level: 'danger',
    handled: false
  },
  {
    id: 4,
    title: '3 号大棚 CO₂ 浓度偏低',
    desc: '系统已自动开启通风设备',
    time: '08:30',
    level: 'warning',
    handled: true
  }
]

/* ========== 4. ECharts 初始化与销毁 ========== */
const trendChartRef = ref(null)
const donutChartRef = ref(null)

let trendChart = null
let donutChart = null

/** 初始化两个图表并写入配置 */
const initCharts = () => {
  if (!trendChartRef.value || !donutChartRef.value) return

  trendChart = echarts.init(trendChartRef.value)
  donutChart = echarts.init(donutChartRef.value)

  /* ---- 左：温湿度双折线图 ---- */
  trendChart.setOption({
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
      right: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: '#6b7280', fontSize: 12 }
    },
    grid: { left: 8, right: 8, top: 44, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: hours,
      axisLine: { lineStyle: { color: '#e5e7eb' } }, // 坐标轴极浅
      axisTick: { show: false },
      axisLabel: { color: '#9ca3af', fontSize: 11, interval: 3 }
    },
    yAxis: [
      {
        type: 'value',
        name: '温度',
        nameTextStyle: { color: '#9ca3af', fontSize: 11 },
        splitLine: { show: false }, // 隐藏网格线
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#9ca3af', fontSize: 11, formatter: '{value}°' }
      },
      {
        type: 'value',
        name: '湿度',
        nameTextStyle: { color: '#9ca3af', fontSize: 11 },
        splitLine: { show: false },
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#9ca3af', fontSize: 11, formatter: '{value}%' }
      }
    ],
    series: [
      {
        name: '温度',
        type: 'line',
        smooth: true,
        symbol: 'none',
        yAxisIndex: 0,
        data: temperatureData,
        lineStyle: { width: 2.5, color: '#10b981' },
        itemStyle: { color: '#10b981' },
        // 面积渐变：顶部浅绿 → 底部透明
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(16, 185, 129, 0.18)' },
            { offset: 1, color: 'rgba(16, 185, 129, 0)' }
          ])
        }
      },
      {
        name: '湿度',
        type: 'line',
        smooth: true,
        symbol: 'none',
        yAxisIndex: 1,
        data: humidityData,
        lineStyle: { width: 2.5, color: '#3b82f6' },
        itemStyle: { color: '#3b82f6' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(59, 130, 246, 0.16)' },
            { offset: 1, color: 'rgba(59, 130, 246, 0)' }
          ])
        }
      }
    ]
  })

  /* ---- 右：设备状态环形图 ---- */
  donutChart.setOption({
    color: ['#10b981', '#9ca3af', '#ef4444'],
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(255, 255, 255, 0.96)',
      borderColor: '#e5e7eb',
      textStyle: { color: '#111827', fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(0,0,0,0.06); border-radius: 8px;',
      formatter: '{b}：{c} 台（{d}%）'
    },
    // 环形图中心显示总设备数
    title: {
      text: '128',
      subtext: '设备总数',
      left: 'center',
      top: '40%',
      textStyle: { fontSize: 26, fontWeight: 600, color: '#111827' },
      subtextStyle: { fontSize: 12, color: '#9ca3af' }
    },
    legend: {
      bottom: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 20,
      textStyle: { color: '#6b7280', fontSize: 12 }
    },
    series: [
      {
        name: '设备状态',
        type: 'pie',
        radius: ['56%', '76%'],
        center: ['50%', '48%'],
        avoidLabelOverlap: false,
        label: { show: false },
        itemStyle: { borderColor: '#ffffff', borderWidth: 2, borderRadius: 6 },
        emphasis: {
          scale: true,
          scaleSize: 4,
          itemStyle: { shadowBlur: 12, shadowColor: 'rgba(16, 185, 129, 0.15)' }
        },
        data: deviceStatusData
      }
    ]
  })
}

/** 窗口尺寸变化：两个图表自适应 */
const handleResize = () => {
  trendChart?.resize()
  donutChart?.resize()
}

/* ========== 5. 实时数据模拟 ========== */

/** 定时器句柄，onUnmounted 中必须清除，否则组件销毁后仍在执行 */
let refreshTimer = null

/**
 * 生成 ±amplitude 范围内的随机偏移量。
 * Math.random() * 2 - 1 的结果落在 [-1, 1)，乘以振幅即为浮动幅度。
 */
const randomDelta = (amplitude) => (Math.random() * 2 - 1) * amplitude

/**
 * 让数值在 min ~ max 区间内小幅浮动，并按 digits 保留小数。
 * 加上下限是为了避免长时间随机游走后数值飘离合理范围。
 *
 * @param {number} current 当前值
 * @param {number} amplitude 单次浮动振幅（如 0.5）
 * @param {number} digits 保留小数位
 * @param {number} min 允许下限
 * @param {number} max 允许上限
 */
const drift = (current, amplitude, digits, min, max) => {
  const next = current + randomDelta(amplitude)
  return Number(Math.min(max, Math.max(min, next)).toFixed(digits))
}

/** 时间轴标签右移：把 "14:00" 推进为 "15:00" */
const nextHour = (label) => {
  const hour = Number(label.slice(0, 2))
  return `${String((hour + 1) % 24).padStart(2, '0')}:00`
}

/** 按 label 查找顶部指标项 */
const findKpi = (label) => kpiList.value.find((item) => item.label === label)

/**
 * 每 3 秒执行一次的数据刷新：
 * 1. 顶部温度 / 湿度上下浮动 0.5；
 * 2. 折线图数据删除首元素并追加最新值，实现向右滑动；
 * 3. 时间轴同步右移，保持横轴与数据对应；
 * 4. setOption 只更新变化部分，保留 tooltip / legend 等原有配置。
 */
const handleRealtimeTick = () => {
  // ---- 1. 顶部核心数值浮动 ----
  const tempKpi = findKpi('今日均温')
  if (tempKpi) {
    tempKpi.value = drift(Number(tempKpi.value), 0.5, 1, 15, 40).toFixed(1)
  }

  const humidKpi = findKpi('土壤湿度')
  if (humidKpi) {
    humidKpi.value = drift(Number(humidKpi.value), 0.5, 1, 40, 90).toFixed(1)
  }

  // ---- 2 & 3. 图表数据右移一格 ----
  temperatureData.shift()
  temperatureData.push(drift(temperatureData.at(-1), 0.5, 1, 15, 40))

  humidityData.shift()
  humidityData.push(drift(humidityData.at(-1), 0.5, 1, 40, 90))

  hours.shift()
  hours.push(nextHour(hours.at(-1)))

  // ---- 4. 仅刷新数据 ----
  trendChart?.setOption({
    xAxis: { data: hours },
    series: [
      { name: '温度', data: [...temperatureData] },
      { name: '湿度', data: [...humidityData] }
    ]
  })
}

onMounted(() => {
  initCharts()
  window.addEventListener('resize', handleResize)

  // 每 3 秒推送一次模拟数据
  refreshTimer = setInterval(handleRealtimeTick, 3000)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)

  // 清除定时器，防止内存泄漏与组件销毁后继续执行
  clearInterval(refreshTimer)
  refreshTimer = null

  trendChart?.dispose()
  donutChart?.dispose()
  trendChart = null
  donutChart = null
})
</script>

<template>
  <div class="dashboard-page">
    <!-- ==================== 1. 顶部指标卡片 ==================== -->
    <div class="kpi-row">
      <div v-for="item in kpiList" :key="item.label" class="kpi-card">
        <div class="kpi-head">
          <span class="kpi-label">{{ item.label }}</span>
          <span class="kpi-icon" :class="item.iconClass">
            <el-icon :size="18"><component :is="item.icon" /></el-icon>
          </span>
        </div>

        <div class="kpi-value" :class="item.valueClass">
          {{ item.value }}<span class="kpi-unit">{{ item.unit }}</span>

          <!-- 趋势小箭头：上升绿 / 下降蓝 -->
          <span
            v-if="item.trend"
            class="kpi-trend"
            :class="item.trendType === 'up' ? 'kpi-trend--up' : 'kpi-trend--down'"
          >
            <el-icon :size="12">
              <CaretTop v-if="item.trendType === 'up'" />
              <CaretBottom v-else />
            </el-icon>
            {{ item.trend }}
          </span>
        </div>
      </div>
    </div>

    <!-- ==================== 2. 中间图表区 ==================== -->
    <div class="charts-row">
      <!-- 左：温湿度趋势 -->
      <div class="chart-card">
        <div class="card-head">
          <h3 class="card-title">环境温湿度趋势（24 小时）</h3>
        </div>
        <div ref="trendChartRef" class="chart-container chart-container--line"></div>
      </div>

      <!-- 右：设备运行状态 -->
      <div class="chart-card">
        <div class="card-head">
          <h3 class="card-title">设备运行状态</h3>
        </div>
        <div ref="donutChartRef" class="chart-container chart-container--donut"></div>
      </div>
    </div>

    <!-- ==================== 3. 实时环境告警 ==================== -->
    <div class="alert-card">
      <div class="card-head">
        <h3 class="card-title">实时环境告警</h3>
        <el-button link class="more-btn">查看全部</el-button>
      </div>

      <ul class="alert-list">
        <li v-for="alert in alertList" :key="alert.id" class="alert-item">
          <!-- 左侧状态圆点：红 / 黄 -->
          <span class="alert-dot" :class="`alert-dot--${alert.level}`"></span>

          <div class="alert-main">
            <p class="alert-title">{{ alert.title }}</p>
            <p class="alert-desc">{{ alert.desc }}</p>
          </div>

          <div class="alert-meta">
            <span class="alert-time">{{ alert.time }}</span>
            <span
              class="alert-status"
              :class="alert.handled ? 'is-handled' : 'is-pending'"
            >
              {{ alert.handled ? '已处理' : '未处理' }}
            </span>
          </div>
        </li>
      </ul>
    </div>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.dashboard-page {
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 通用卡片 ========== */
.kpi-card,
.chart-card,
.alert-card {
  background-color: #ffffff;
  border: none;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

/* ========== 1. 指标卡片 ========== */
.kpi-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
  margin-bottom: 20px;
}

.kpi-card {
  padding: 22px 24px;

  .kpi-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 14px;
  }

  .kpi-label {
    font-size: 13px;
    color: #9ca3af;
  }

  /* 右上角浅色图标 */
  .kpi-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    border-radius: 12px;
  }

  .kpi-icon--green {
    background-color: #ecfdf5;
    color: #10b981;
  }

  .kpi-icon--blue {
    background-color: #eff6ff;
    color: #3b82f6;
  }

  .kpi-icon--red {
    background-color: #fef2f2;
    color: #ef4444;
  }

  .kpi-value {
    display: flex;
    align-items: baseline;
    font-size: 32px;
    font-weight: 700;
    line-height: 1.1;
    color: #111827;

    &.kpi-value--danger {
      color: #ef4444; /* 今日告警：红色数字 */
    }
  }

  .kpi-unit {
    margin-left: 4px;
    font-size: 14px;
    font-weight: 400;
    color: #9ca3af;
  }

  /* 趋势箭头 */
  .kpi-trend {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    margin-left: 10px;
    font-size: 12px;
    font-weight: 500;
  }

  .kpi-trend--up {
    color: #10b981;
  }

  .kpi-trend--down {
    color: #3b82f6;
  }
}

/* ========== 2. 图表区 ========== */
.charts-row {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 20px;
  margin-bottom: 20px;
}

.chart-card {
  padding: 22px 24px 16px;

  .card-head {
    margin-bottom: 8px;
  }

  .chart-container--line,
  .chart-container--donut {
    width: 100%;
    height: 300px;
  }
}

/* ========== 卡片头部通用 ========== */
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;

  .card-title {
    font-size: 16px;
    font-weight: 600;
    color: #111827;
  }

  .more-btn {
    padding: 0;
    font-size: 13px;
    color: #9ca3af;

    &:hover {
      color: #10b981;
    }
  }
}

/* ========== 3. 告警列表 ========== */
.alert-card {
  padding: 22px 24px 8px;
}

.alert-list {
  margin-top: 6px;
}

.alert-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid #f1f5f9;

  &:last-child {
    border-bottom: none;
  }
}

/* 左侧状态圆点 */
.alert-dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;

  &.alert-dot--danger {
    background-color: #ef4444;
    box-shadow: 0 0 0 4px rgba(239, 68, 68, 0.1);
  }

  &.alert-dot--warning {
    background-color: #f59e0b;
    box-shadow: 0 0 0 4px rgba(245, 158, 11, 0.1);
  }
}

.alert-main {
  flex: 1;
  min-width: 0;

  .alert-title {
    margin-bottom: 4px;
    font-size: 14px;
    font-weight: 500;
    color: #111827;
  }

  .alert-desc {
    font-size: 12px;
    color: #9ca3af;
  }
}

.alert-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-shrink: 0;

  .alert-time {
    font-size: 12px;
    color: #9ca3af;
  }

  .alert-status {
    min-width: 56px;
    padding: 3px 10px;
    border-radius: 6px;
    font-size: 12px;
    text-align: center;
  }

  .is-pending {
    background-color: #fef2f2;
    color: #b91c1c;
  }

  .is-handled {
    background-color: #f3f4f6;
    color: #6b7280;
  }
}

/* ========== 响应式 ========== */
@media (max-width: 1200px) {
  .kpi-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .charts-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .kpi-row {
    grid-template-columns: 1fr;
  }
}
</style>
