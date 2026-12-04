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
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { init as echartsInit, linearGradient } from '@/utils/charts'
import {
  DEVICE_STATUS,
  DEFAULT_DEVICE_ID,
  DEVICE_ID_PATTERN,
  getDeviceById
} from '@/mock/deviceData'
import { CHART_COLORS } from '@/utils/theme'
import { pushCommand } from '@/mock/iotData'
import { useUserStore } from '@/store/user'

/* ========== 1. 设备数据（共享 Mock 模块，与列表页同一数据源） ========== */

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

/** 设备 ID：无参数时展示演示设备；带参数时严格校验 DEV 编号格式，非法链接视为无效 */
const deviceId = computed(() => {
  const raw = route.query.id
  if (!raw) return DEFAULT_DEVICE_ID
  return DEVICE_ID_PATTERN.test(String(raw)) ? String(raw) : ''
})
/** 当前设备信息：查不到返回 null，页面展示“设备不存在”空态（不再静默回落到其他设备） */
const device = computed(() => (deviceId.value ? getDeviceById(deviceId.value) : null))
/** 状态标签信息：status 非法值时按离线兜底 */
const statusInfo = computed(
  () => DEVICE_STATUS[device.value?.status] || DEVICE_STATUS.offline
)
/** 最新上报数据：Mock 占位，接口接入后由实时数据替换 */
const latestReport = computed(
  () => device.value?.latest || { temperature: '-', humidity: '-', time: '--:--:--' }
)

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
const beforePowerChange = async () => {
  const targetOn = !isPowerOn.value
  const action = targetOn ? '开启' : '关闭'

  try {
    await ElMessageBox.confirm(
      `确定要${action}该设备吗？此操作会影响现场环境`,
      '操作确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch {
    return false // 用户取消，保持原状态
  }

  // 模拟 1 秒指令下发，期间 el-switch 自动 Loading
  await new Promise((resolve) => setTimeout(resolve, 1000))

  // 下发成功后写入控制指令记录（「控制记录」页实时可见，对应 iot_command 表）
  pushCommand({
    deviceId: device.value.id,
    deviceName: device.value.name,
    action,
    source: '手动',
    operator: userStore.userInfo?.nickname || '当前用户',
    result: '成功',
    remark: '设备详情页远程控制'
  })

  ElMessage.success(`设备已${action}`)
  return true // 返回 true 后才切换开关状态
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
  chart = echartsInit(chartRef.value)

  chart.setOption({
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
    grid: { left: 8, right: 8, top: 40, bottom: 8, outerBoundsMode: 'same', outerBoundsContain: 'axisLabel' },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: hours,
      axisLine: { lineStyle: { color: CHART_COLORS.divider } },
      axisTick: { show: false },
      axisLabel: { color: CHART_COLORS.textLight, fontSize: 11, interval: 3 }
    },
    yAxis: [
      {
        type: 'value',
        name: '温度',
        nameTextStyle: { color: CHART_COLORS.textLight, fontSize: 11 },
        splitLine: { show: false },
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
        data: temperatureData,
        lineStyle: { width: 2.5, color: CHART_COLORS.primary },
        itemStyle: { color: CHART_COLORS.primary },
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
}

/** 自适应（150ms 防抖，拖动窗口期间避免频繁重排） */
let resizeTimer = null
const handleResize = () => {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(() => chart?.resize(), 150)
}

onMounted(() => {
  initChart()
  window.addEventListener('resize', handleResize)
})

// 同路由仅 query 变化时组件不重挂载：设备从“不存在”变为存在时补建图表，变为无效时销毁
watch(
  device,
  (val) => {
    if (val && !chart) initChart()
    if (!val && chart) {
      chart.dispose()
      chart = null
    }
  },
  { flush: 'post' }
)

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  clearTimeout(resizeTimer)
  chart?.dispose()
  chart = null
})
</script>

<template>
  <div class="detail-page">
    <!-- ==================== 顶部：返回 + 标题 ==================== -->
    <header class="page-head">
      <el-page-header title="返回设备列表" @back="handleBack" />
      <h1 class="page-title">
        设备详情：{{ device ? device.name : '设备不存在' }}
      </h1>
    </header>

    <!-- ==================== 主体：左右分栏（设备不存在时展示空态） ==================== -->
    <div v-if="device" class="content-row">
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
            <el-tag
              class="online-tag"
              :class="statusInfo.tagClass"
              effect="plain"
            >
              {{ statusInfo.text }}
            </el-tag>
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
          <span class="update-time">更新于 {{ latestReport.time }}</span>
        </div>

        <!-- 3 个大号数字卡片（数据来自共享 Mock 的 latest 字段） -->
        <div class="metric-row">
          <div class="metric-card">
            <p class="metric-label">温度</p>
            <p class="metric-value">
              {{ latestReport.temperature }}<span class="metric-unit">℃</span>
            </p>
          </div>
          <div class="metric-card">
            <p class="metric-label">湿度</p>
            <p class="metric-value">
              {{ latestReport.humidity }}<span class="metric-unit">%</span>
            </p>
          </div>
          <div class="metric-card">
            <p class="metric-label">上报时间</p>
            <p class="metric-value metric-value--time">{{ latestReport.time }}</p>
          </div>
        </div>

        <div class="chart-head">
          <h2 class="panel-title">历史趋势（最近 24 小时）</h2>
        </div>
        <div ref="chartRef" class="chart-container"></div>
      </section>
    </div>

    <el-empty
      v-else
      class="device-empty"
      description="设备不存在或链接无效，请返回设备列表重新进入"
    />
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
    color: var(--text-secondary);
  }

  :deep(.el-page-header__icon) {
    color: var(--text-secondary);
  }

  .page-title {
    margin-top: 14px;
    font-size: 24px;
    font-weight: 700;
    color: var(--text-primary);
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
  color: var(--text-primary);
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
  border-bottom: 1px solid var(--border-light);

  &:last-child {
    border-bottom: none;
  }

  .info-label {
    font-size: 13px;
    color: var(--text-placeholder);
  }

  .info-value {
    font-size: 13px;
    font-weight: 500;
    color: var(--text-primary);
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

    /* 离线 / 故障状态变体（与共享状态字典的 tagClass 对应） */
    &.is-offline {
      background-color: var(--bg-hover);
      color: var(--text-secondary);
    }

    &.is-fault {
      background-color: #fef2f2;
      color: #dc2626;
    }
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
    color: var(--text-primary);
  }

  .control-subtitle {
    font-size: 12px;
    color: var(--text-placeholder);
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
    color: var(--text-placeholder);
  }

  .state-desc {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-placeholder);

    &.is-on {
      color: #2e7d32;
    }
  }
}

.control-tip {
  margin-top: 14px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-placeholder);
}

/* ========== 右侧最新数据 ========== */
.update-time {
  font-size: 12px;
  color: var(--text-placeholder);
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
    color: var(--text-placeholder);
  }

  .metric-value {
    font-size: 32px;
    font-weight: 700;
    line-height: 1.1;
    color: var(--text-primary);

    &--time {
      font-size: 22px;
      color: var(--success);
    }
  }

  .metric-unit {
    margin-left: 4px;
    font-size: 14px;
    font-weight: 400;
    color: var(--text-placeholder);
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
