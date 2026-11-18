/**
 * 业务序号统一生成工具（src/utils/genSerial.js）
 *
 * 说明：
 * 1. 设备 id（DEV-xxxxxx）与溯源批次号（PC-YYYYMMDD-xxx）共用同一生成逻辑，
 *    避免各模块各自拼接、随机规则不一致；
 * 2. 序号由时间戳尾数 + 随机尾数组成，同毫秒内重复概率极低；
 * 3. 仅用于本地 Mock 编号，正式业务编号以后端分配为准。
 */

/**
 * 生成业务序号
 * @param {string} prefix 业务前缀，如 'DEV-' / 'PC-'
 * @param {object} [options] 配置项
 * @param {boolean} [options.withDate=false] 是否插入 YYYYMMDD 日期段
 * @param {number} [options.len=6] 数字序号位数
 * @returns {string} 完整业务序号
 */
export const genSerial = (prefix, { withDate = false, len = 6 } = {}) => {
  const now = Date.now()
  // 三位随机尾数（100 ~ 999），保证批次号等短序号与原格式兼容
  const random = String(Math.floor(Math.random() * 900) + 100)
  const digits = `${now}${random}`.slice(-len)
  const datePart = withDate
    ? `${new Date(now).toISOString().slice(0, 10).replace(/-/g, '')}-`
    : ''
  return `${prefix}${datePart}${digits}`
}
