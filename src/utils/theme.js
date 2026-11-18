/**
 * 主题配色常量（src/utils/theme.js）
 *
 * 说明：
 * 1. 对应 src/styles/index.scss 头部「迭代5：配色收敛设计令牌」的 11 个色值；
 * 2. ECharts 等 JS 场景无法读取 CSS 自定义属性，故以常量对象形式复用同一套色值，
 *    保证脚本内颜色与页面令牌严格一致；
 * 3. 仅收录令牌内的颜色，一次性装饰色（如浅绿标签、渐变中间色）仍由各页面就近维护。
 */

/** 图表与脚本场景配色（与 :root 设计令牌一一对应） */
export const CHART_COLORS = {
  textPrimary: '#111827', // 主文字
  text: '#4b5563', // 次文字
  textSecondary: '#6b7280', // 辅助文字
  textLight: '#9ca3af', // 弱文字 / 占位符
  brand: '#16a34a', // 官方主色
  primary: '#10b981', // 成功 / 主题绿
  bgPage: '#f5f5f6', // 页面底色
  bgHover: '#f3f4f6', // 悬停底色
  grid: '#f1f5f9', // 极淡分割线（网格线）
  divider: '#e5e7eb', // 常规分割线
  axis: '#d1d5db' // 常规边框（坐标轴）
}
