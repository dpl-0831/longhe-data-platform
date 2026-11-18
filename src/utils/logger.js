/**
 * 轻量级前端日志 / 埋点工具（src/utils/logger.js）
 *
 * 生产可观测性基线：
 * 1. 分级日志 debug / info / warn / error，事件名统一为「模块.动作」格式
 *    （如 trend.query.done、trend.chart.init.failed），payload 为结构化数据；
 * 2. 本地环形缓冲保留最近 200 条，供前端排障接口随时读取；
 * 3. 配置 window.__LOG_ENDPOINT__（日志上报地址）后自动 sendBeacon 上报，
 *    可对接监控告警平台；未配置时仅保留本地缓冲；
 * 4. 开发环境额外输出 console，生产环境静默、只上报，不向控制台泄露信息。
 */

/** 本地缓冲上限 */
const BUFFER_SIZE = 200
/** 本地日志环形缓冲 */
const buffer = []
const isDev = import.meta.env.DEV

/** 上报到监控端点（失败静默，绝不影响业务流程） */
const report = (level, event, payload) => {
  const endpoint = window.__LOG_ENDPOINT__
  if (!endpoint) return
  try {
    const body = JSON.stringify({
      level,
      event,
      payload,
      ts: Date.now(),
      url: location.href
    })
    if (navigator.sendBeacon) navigator.sendBeacon(endpoint, body)
  } catch {
    // 上报失败静默处理
  }
}

/** 写入一条日志：入缓冲 + 开发态打印 + 有端点则上报 */
const write = (level, event, payload) => {
  const record = { level, event, payload, ts: new Date().toISOString() }
  buffer.push(record)
  if (buffer.length > BUFFER_SIZE) buffer.shift()

  if (isDev) {
    try {
      console[level](`[${event}]`, payload ?? '')
    } catch {
      // console 不可用时忽略
    }
  }
  report(level, event, payload)
}

export const logger = {
  debug: (event, payload) => write('debug', event, payload),
  info: (event, payload) => write('info', event, payload),
  warn: (event, payload) => write('warn', event, payload),
  error: (event, payload) => write('error', event, payload),
  /** 读取本地日志缓冲（浅拷贝），供排障 / 上报接口调用 */
  getBuffer: () => [...buffer]
}
