/**
 * ECharts 按需注册封装（src/utils/charts.js）
 *
 * 说明：
 * 1. 仅注册项目实际用到的图表类型与组件，替代全量 import echarts，压缩构建产物体积；
 * 2. init 与 echarts.init 用法一致，注册后的实例 API 与全量引入完全相同；
 * 3. linearGradient 返回线性渐变配置对象，替代 echarts.graphic.LinearGradient 写法。
 */
import { use, init } from 'echarts/core'
import { LineChart, BarChart, PieChart } from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
  LegendComponent,
  TitleComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([
  LineChart,
  BarChart,
  PieChart,
  GridComponent,
  TooltipComponent,
  LegendComponent,
  TitleComponent,
  CanvasRenderer
])

/**
 * 竖向线性渐变配置（areaStyle 渐变填充等场景）
 * @param {Array<{ offset: number, color: string }>} stops 渐变色标
 * @returns {object} 可直接赋给颜色字段的渐变配置对象
 */
export const linearGradient = (stops) => ({
  type: 'linear',
  x: 0,
  y: 0,
  x2: 0,
  y2: 1,
  colorStops: stops
})

export { init }
