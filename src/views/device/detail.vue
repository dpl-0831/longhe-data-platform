<script setup>
/**
 * 设备详情与远程控制（src/views/device/detail.vue）
 *
 * 数据来源：通过路由 query 传入设备 ID（/device/detail?id=DEV-1001）
 *
 * 页面结构：
 * 1. 顶部返回按钮 + 设备名称大标题；
 * 2. 左侧（1/3）设备信息 + 远程控制（二次确认 + 1 秒模拟指令下发）；
 * 3. 右侧（2/3）最新上报数据 + 24 小时温湿度双折线图。
 */
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'

/* ========== 1. Mock 设备数据（按设备 ID 查询） ========== */
const mockDevices = {
  'DEV-1001': {
    id: 'DEV-1001',
    name: '1 号大棚温湿度传感器',
    mac: '00:1A:2B:3C:4D:01',
    type: '环境传感器',
    greenhouse: '1 号大棚',
    accessTime: '2025-03-12 09:18:00',
    status: 'online'
  },
  'DEV-1002': {
    id: 'DEV-1002',
    name: '智能水肥一体机',
    mac: '00:1A:2B:3C:4D:02',
    type: '灌溉设备',
    greenhouse: '2 号大棚',
    accessTime: '2025-04-02 14:32:00',
    status: 'online'
  }
}

const route = useRoute()
const router = useRouter()

/** 设备 ID：优先取路由 query，缺省时用演示设备 */
const deviceId = computed(() => route.query.id || 'DEV-1001')
/** 当前设备信息（找不到时回落到默认演示设备） */
const device = computed(() => mockDevices[deviceId.value] || mockDevices['DEV-1001'])

/** 返回设备列表 */
const handleBack = () => {
  router.push('/device')
}

/* ========== 2. 远程控制（二次确认 + 模拟指令下发） ========== */
/** 设备电源状态：默认开启 */
const isPowerOn = ref(true)

/**
 * el-switch 的 before-change 钩子
 * 返回 Promise<boolean>：先二次确认，再模拟 1 秒指令下发，成功才允许切换
 * 等待期间 el-switch 会自动显示 Loading
 */
const beforePowerChange = () => {
  const targetOn = !isPowerOn.value
  const action = targetOn ? '开启' : '关闭'

  return ElMessageBox.confirm(
    `确定要${action}该设备吗？此操作会影响现场环境`,
    '操作确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  )
    .then(
      () =>
        new Promise((resolve) => {
          // 模拟 1 秒指令下发
          setTimeout(() => {
            ElMessage.success(`设备已${action}`)
            resolve(true) // 返回 true 后才切换开关状态
          }, 1000)
        })
    )
    .catch(() => false) // 取消操作，保持原状态
}

/* ========== 3. ECharts 历史趋势 ========== */
const chartRef = ref(null)
let chart = null

/** 24 小时时间轴 */
const hours = Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)
/** 温度数据（℃） */
const temperatureData = [
  21.0, 20.5, 20.0, 19.6, 19.4, 20.2, 22.5, 24.8, 26.2, 27.4, 28.0, 27.6,
  27.1, 26.4, 25.6, 24.8, 23.9, 23.0, 22.2, 21.6, 21.2, 20.8, 20.4, 20.1
]
/** 湿度数据（%） */
const humidityData = [
  72, 74, 76, 78, 80, 78, 74, 70, 67, 65, 64, 63, 64, 66, 68, 70, 72, 74,
  75, 76, 77, 78, 79, 80
]

const initChart = () => {
  if (!chartRef.value) return
  chart = echarts.init(chartRef.value)

  chart.setOption({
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
    grid: { left: 8, right: 8, top: 40, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: hours,
      axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisTick: { show: false },
      axisLabel: { color: '#9ca3af', fontSize: 11, interval: 3 }
    },
    yAxis: [
      {
        type: 'value',
        name: '温度',
        nameTextStyle: { color: '#9ca3af', fontSize: 11 },
        splitLine: { show: false },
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
        data: temperatureData,
        lineStyle: { width: 2.5, color: '#10b981' },
        itemStyle: { color: '#10b981' },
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
}

/** 自适应 */
const handleResize = () => {
  chart?.resize()
}

onMounted(() => {
  initChart()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
  chart = null
})
</script>

<template>
  <div class="detail-page">
    <!-- ==================== 顶部：返回 + 标题 ==================== -->
    <header class="page-head">
      <el-page-header title="返回设备列表" @back="handleBack" />
      <h1 class="page-title">设备详情：{{ device.name }}</h1>
    </header>

    <!-- ==================== 主体：左右分栏 ==================== -->
    <div class="content-row">
      <!-- 左侧：设备信息 + 远程控制 -->
      <section class="panel panel--left">
        <h2 class="panel-title">设备信息</h2>

        <ul class="info-list">
          <li class="info-item">
            <span class="info-label">MAC 地址</span>
            <span class="info-value">{{ device.mac }}</span>
          </li>
          <li class="info-item">
            <span class="info-label">设备类型</span>
            <span class="info-value">{{ device.type }}</span>
          </li>
          <li class="info-item">
            <span class="info-label">所属地块</span>
            <span class="info-value">{{ device.greenhouse }}</span>
          </li>
          <li class="info-item">
            <span class="info-label">接入时间</span>
            <span class="info-value">{{ device.accessTime }}</span>
          </li>
          <li class="info-item">
            <span class="info-label">当前状态</span>
            <el-tag class="online-tag" effect="plain">在线</el-tag>
          </li>
        </ul>

        <!-- 远程控制高亮区 -->
        <div class="control-block">
          <div class="control-head">
            <h3 class="control-title">远程控制</h3>
            <span class="control-subtitle">指令将实时下发至现场设备</span>
          </div>

          <div class="control-body">
            <div class="control-state">
              <p class="state-label">设备电源</p>
              <p class="state-desc" :class="{ 'is-on': isPowerOn }">
                {{ isPowerOn ? '运行中' : '已关闭' }}
              </p>
            </div>

            <!-- before-change：二次确认 + 1s 模拟下发，期间自动 Loading -->
            <el-switch
              v-model="isPowerOn"
              size="large"
              inline-prompt
              active-text="开"
              inactive-text="关"
              active-color="#10b981"
              inactive-color="#cbd5e1"
              :before-change="beforePowerChange"
            />
          </div>

          <p class="control-tip">提示：开启 / 关闭前需二次确认，指令下发约 1 秒。</p>
        </div>
      </section>

      <!-- 右侧：最新数据 + 历史趋势 -->
      <section class="panel panel--right">
        <div class="panel-head">
          <h2 class="panel-title">最新上报数据</h2>
          <span class="update-time">更新于 10:30:15</span>
        </div>

        <!-- 3 个大号数字卡片 -->
        <div class="metric-row">
          <div class="metric-card">
            <p class="metric-label">温度</p>
            <p class="metric-value">26<span class="metric-unit">℃</span></p>
          </div>
          <div class="metric-card">
            <p class="metric-label">湿度</p>
            <p class="metric-value">65<span class="metric-unit">%</span></p>
          </div>
          <div class="metric-card">
            <p class="metric-label">上报时间</p>
            <p class="metric-value metric-value--time">10:30:15</p>
          </div>
        </div>

        <div class="chart-head">
          <h2 class="panel-title">历史趋势（最近 24 小时）</h2>
        </div>
        <div ref="chartRef" class="chart-container"></div>
      </section>
    </div>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.detail-page {
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 顶部标题 ========== */
.page-head {
  margin-bottom: 20px;

  :deep(.el-page-header__title) {
    font-size: 13px;
    color: #6b7280;
  }

  :deep(.el-page-header__icon) {
    color: #6b7280;
  }

  .page-title {
    margin-top: 14px;
    font-size: 24px;
    font-weight: 700;
    color: #111827;
  }
}

/* ========== 左右分栏 ========== */
.content-row {
  display: flex;
  gap: 20px;
  align-items: stretch;
}

.panel {
  padding: 24px;
  background-color: #ffffff;
  border: none;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);

  &--left {
    flex: 0 0 33.333%;
    min-width: 320px;
  }

  &--right {
    flex: 1;
    min-width: 0;
  }
}

.panel-title {
  font-size: 16px;
  font-weight: 600;
  color: #111827;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

/* ========== 设备信息列表 ========== */
.info-list {
  margin: 16px 0 24px;
}

.info-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 13px 0;
  border-bottom: 1px solid #f1f5f9;

  &:last-child {
    border-bottom: none;
  }

  .info-label {
    font-size: 13px;
    color: #9ca3af;
  }

  .info-value {
    font-size: 13px;
    font-weight: 500;
    color: #111827;
    text-align: right;
    word-break: break-all;
  }

  .online-tag {
    padding: 0 10px;
    border: none;
    border-radius: 6px;
    background-color: #e8f5e9;
    color: #2e7d32;
    font-size: 12px;
  }
}

/* ========== 远程控制（高亮区） ========== */
.control-block {
  padding: 20px;
  border-radius: 12px;
  background-color: #f0fdf4;
}

.control-head {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 18px;

  .control-title {
    font-size: 15px;
    font-weight: 600;
    color: #111827;
  }

  .control-subtitle {
    font-size: 12px;
    color: #9ca3af;
  }
}

.control-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border-radius: 10px;
  background-color: #ffffff;

  .state-label {
    margin-bottom: 4px;
    font-size: 12px;
    color: #9ca3af;
  }

  .state-desc {
    font-size: 15px;
    font-weight: 600;
    color: #9ca3af;

    &.is-on {
      color: #2e7d32;
    }
  }
}

.control-tip {
  margin-top: 14px;
  font-size: 12px;
  line-height: 1.6;
  color: #9ca3af;
}

/* ========== 右侧最新数据 ========== */
.update-time {
  font-size: 12px;
  color: #9ca3af;
}

.metric-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin: 18px 0 26px;
}

.metric-card {
  padding: 18px 20px;
  border-radius: 12px;
  background-color: #f8fafc;

  .metric-label {
    margin-bottom: 10px;
    font-size: 12px;
    color: #9ca3af;
  }

  .metric-value {
    font-size: 32px;
    font-weight: 700;
    line-height: 1.1;
    color: #111827;

    &--time {
      font-size: 22px;
      color: #10b981;
    }
  }

  .metric-unit {
    margin-left: 4px;
    font-size: 14px;
    font-weight: 400;
    color: #9ca3af;
  }
}

/* ========== 图表 ========== */
.chart-head {
  margin-bottom: 8px;
}

.chart-container {
  width: 100%;
  height: 300px;
}

/* ========== 响应式 ========== */
@media (max-width: 1100px) {
  .content-row {
    flex-direction: column;
  }

  .panel--left {
    flex: none;
    width: 100%;
  }

  .metric-row {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .metric-row {
    grid-template-columns: 1fr;
  }
}
</style>
