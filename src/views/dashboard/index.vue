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
 * - onMounted 通过 @/utils/charts 的 echartsInit 按需初始化并 setOption；
 * - window resize 时以 150ms 防抖调用 chart.resize() 自适应；
 * - onUnmounted 移除监听、清除防抖定时器并 dispose 销毁实例。
 */
import { onMounted, onUnmounted, ref, markRaw } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { init as echartsInit, linearGradient } from '@/utils/charts'
import { CHART_COLORS } from '@/utils/theme'
import request from '@/utils/request'
import { DEVICE_TOTAL_COUNT } from '@/mock/deviceData'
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
    icon: markRaw(Sunny),
    iconClass: 'kpi-icon--green',
    trend: '2.1%',
    trendType: 'up', // 绿色上升
    valueClass: ''
  },
  {
    label: '土壤湿度',
    value: '65.0',
    unit: '%',
    icon: markRaw(Odometer),
    iconClass: 'kpi-icon--blue',
    trend: '3.4%',
    trendType: 'down', // 蓝色下降
    valueClass: ''
  },
  {
    label: '设备总数',
    value: String(DEVICE_TOTAL_COUNT),
    unit: '台',
    icon: markRaw(Monitor),
    iconClass: 'kpi-icon--green',
    trend: '',
    trendType: '',
    valueClass: ''
  },
  {
    label: '今日告警',
    value: '0', // 进入页面后由 GET /v1/dashboard/overview 回填真实条数
    unit: '条',
    icon: markRaw(Bell),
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

/** 设备运行状态（合计 = DEVICE_TOTAL_COUNT，与顶部指标一致） */
const deviceStatusData = [
  { name: '在线', value: 98, itemStyle: { color: '#10b981' } },
  { name: '离线', value: 24, itemStyle: { color: '#9ca3af' } },
  { name: '告警', value: 6, itemStyle: { color: '#ef4444' } }
]

/* ========== 3. 告警列表 ========== */
/** 底部「实时环境告警」：来自 GET /v1/dashboard/overview 的 latestAlerts（空数据时列表为空） */
const alertList = ref([])

/** 告警级别 → 圆点样式（接口返回 紧急 / 重要 / 一般） */
const LEVEL_DOT = { 紧急: 'danger', 重要: 'warning', 一般: 'info' }

/**
 * 拉取工作台总览：
 * 1. 「今日告警」卡片回填 kpi.todayAlertCount（按告警发生日期统计）；
 * 2. 底部告警列表回填 latestAlerts。
 * 温度 / 湿度等其余指标暂仍为本地演示值。
 */
const loadOverview = async () => {
  try {
    const res = await request.get('/dashboard/overview', { params: { limit: 4 } })
    const data = res.data
    const alertKpi = kpiList.value.find((item) => item.label === '今日告警')
    if (alertKpi) alertKpi.value = String(data.kpi.todayAlertCount)
    alertList.value = data.latestAlerts.map((a) => ({
      id: a.id,
      title: a.title,
      desc: a.content,
      time: a.time,
      level: LEVEL_DOT[a.level] || 'info',
      handled: a.status !== '未处理'
    }))
  } catch {
    // 请求失败保持空列表，错误提示由请求拦截器统一给出
  }
}

const router = useRouter()

/** 「查看全部」跳转告警列表页（对应路由 /alerts/list） */
const goAlertList = () => router.push('/alerts/list')

/* ========== 4. ECharts 初始化与销毁 ========== */
const trendChartRef = ref(null)
const donutChartRef = ref(null)

let trendChart = null
let donutChart = null

/** 初始化两个图表并写入配置 */
const initCharts = () => {
  if (!trendChartRef.value || !donutChartRef.value) return

  trendChart = echartsInit(trendChartRef.value)
  donutChart = echartsInit(donutChartRef.value)

  /* ---- 左：温湿度双折线图 ---- */
  trendChart.setOption({
    tooltip: {
      trigger: 'axis',
      axisPointer: { lineStyle: { color: CHART_COLORS.divider } },
      backgroundColor: 'rgba(255, 255, 255, 0.96)',
      borderColor: CHART_COLORS.divider,
      textStyle: { color: CHART_COLORS.textPrimary, fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(0,0,0,0.06); border-radius: 8px;'
    },
    legend: {
      top: 0,
      right: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: CHART_COLORS.textSecondary, fontSize: 12 }
    },
    // ECharts 6 已废弃 grid.containLabel，改用 outerBoundsMode: 'same'（等价：网格收缩以容纳轴标签）
    grid: { left: 8, right: 8, top: 44, bottom: 8, outerBoundsMode: 'same', outerBoundsContain: 'axisLabel' },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: hours,
      axisLine: { lineStyle: { color: CHART_COLORS.divider } }, // 坐标轴极浅
      axisTick: { show: false },
      axisLabel: { color: CHART_COLORS.textLight, fontSize: 11, interval: 3 }
    },
    yAxis: [
      {
        type: 'value',
        name: '温度',
        nameTextStyle: { color: CHART_COLORS.textLight, fontSize: 11 },
        splitLine: { show: false }, // 隐藏网格线
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: CHART_COLORS.textLight, fontSize: 11, formatter: '{value}°' }
      },
      {
        type: 'value',
        name: '湿度',
        nameTextStyle: { color: CHART_COLORS.textLight, fontSize: 11 },
        splitLine: { show: false },
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: CHART_COLORS.textLight, fontSize: 11, formatter: '{value}%' }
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
        lineStyle: { width: 2.5, color: CHART_COLORS.primary },
        itemStyle: { color: CHART_COLORS.primary },
        // 面积渐变：顶部浅绿 → 底部透明
        areaStyle: {
          color: linearGradient([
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
          color: linearGradient([
            { offset: 0, color: 'rgba(59, 130, 246, 0.16)' },
            { offset: 1, color: 'rgba(59, 130, 246, 0)' }
          ])
        }
      }
    ]
  })

  /* ---- 右：设备状态环形图 ---- */
  donutChart.setOption({
    color: [CHART_COLORS.primary, CHART_COLORS.textLight, '#ef4444'],
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(255, 255, 255, 0.96)',
      borderColor: CHART_COLORS.divider,
      textStyle: { color: CHART_COLORS.textPrimary, fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(0,0,0,0.06); border-radius: 8px;',
      formatter: '{b}：{c} 台（{d}%）'
    },
    // 环形图中心显示设备总数（与顶部指标同一常量）
    title: {
      text: String(DEVICE_TOTAL_COUNT),
      subtext: '设备总数',
      left: 'center',
      top: '40%',
      textStyle: { fontSize: 26, fontWeight: 600, color: CHART_COLORS.textPrimary },
      subtextStyle: { fontSize: 12, color: CHART_COLORS.textLight }
    },
    legend: {
      bottom: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 20,
      textStyle: { color: CHART_COLORS.textSecondary, fontSize: 12 }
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

/** resize 防抖定时器句柄（onUnmounted 中必须清除） */
let resizeTimer = null

/** 窗口尺寸变化：150ms 防抖后两个图表自适应，避免拖拽窗口时高频重绘 */
const handleResize = () => {
  if (resizeTimer) clearTimeout(resizeTimer)
  resizeTimer = setTimeout(() => {
    resizeTimer = null
    trendChart?.resize()
    donutChart?.resize()
  }, 150)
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
 * 每小时执行一次的数据刷新：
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

/* ========== 网络异常检测 ========== */
/** 断网弹窗：进入工作台时已断网立即提示，停留期间断网（offline 事件）同样触发 */
const showOfflineAlert = () => {
  ElMessageBox.alert('网络连接异常，数据可能无法实时更新，请检查网络后重试。', '网络异常', {
    confirmButtonText: '我知道了',
    type: 'warning'
  })
}
/** offline/online 事件句柄：断网弹窗、恢复网络静默（不打扰用户） */
const handleOffline = () => showOfflineAlert()

onMounted(() => {
  loadOverview()
  initCharts()
  window.addEventListener('resize', handleResize)

  // 进入工作台时检测网络状态：已断网立即弹窗提示
  if (!navigator.onLine) {
    showOfflineAlert()
  }
  // 停留期间实时监听断网事件
  window.addEventListener('offline', handleOffline)

  // 每小时推送一次模拟数据
  refreshTimer = setInterval(handleRealtimeTick, 3600000)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  // 移除断网监听，防止卸载后仍触发弹窗
  window.removeEventListener('offline', handleOffline)

  // 清除 resize 防抖定时器
  if (resizeTimer) {
    clearTimeout(resizeTimer)
    resizeTimer = null
  }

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
        <el-button link class="more-btn" @click="goAlertList">查看全部</el-button>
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
