/**
 * 设备维修工单数据单一来源（src/mock/repairData.js）
 *
 * 使用方：
 * - src/views/device/RepairOrders.vue  维修工单页（派单 / 接单 / 完工 / 验收）
 * - src/views/alert/index.vue          告警处理结果为「需现场维修」时自动建单
 * - src/views/alerts/AlertDetail.vue   告警详情转维修工单
 *
 * 状态机：待派单 → 待接单 → 维修中 → 待验收 → 已完成
 * （验收不通过退回「维修中」；同一设备同时只允许一张未完成工单）
 */
import { mockDevices } from './deviceData'

/** 工单状态字典：页签、标签统一引用 */
export const REPAIR_STATUS = ['待派单', '待接单', '维修中', '待验收', '已完成']
/** 状态 → el-tag type 映射 */
export const REPAIR_STATUS_TAG = {
  待派单: 'danger',
  待接单: 'warning',
  维修中: 'warning',
  待验收: 'info',
  已完成: 'success'
}

/** 工单紧急程度 */
export const REPAIR_LEVELS = ['一般', '紧急']

/** 当前时间文案 */
const now = () => new Date().toLocaleString()

/** 从「设备名（DEV-1001）」中提取设备编号 */
export const pickDeviceId = (deviceText) =>
  (String(deviceText || '').match(/DEV-\d+/) || [])[0] || ''

/** 去掉设备名后的括号编号，仅留名称 */
export const pickDeviceName = (deviceText) =>
  String(deviceText || '').replace(/（[^）]*）|\([^)]*\)/g, '').trim()

/**
 * 维修工单列表（共享数组：页面增改直接写回，各入口同步可见）
 * 字段：id / code 工单号 / deviceId / deviceName / parcel 所属地块 /
 *       alertCode 来源告警 / faultDesc 故障描述 / level 紧急程度 / status 状态 /
 *       reporter 报修人 / assignee 维修人 / 各环节时间 / 维修与验收信息 / steps 流转时间线
 */
export const mockRepairs = [
  {
    id: 1,
    code: 'RO-20261117-001',
    deviceId: 'DEV-1004',
    deviceName: '大棚放风机',
    parcel: '二号温室大棚',
    alertCode: 'AL-20261116-002',
    faultDesc: '电机电流过载停转，棚内温度持续上升',
    level: '紧急',
    status: '待派单',
    reporter: '王技术员',
    assignee: '',
    createdAt: '2026-11-16 15:45',
    steps: [{ text: '由告警 AL-20261116-002 自动生成维修工单，等待派单', time: '2026-11-16 15:45', done: true }]
  },
  {
    id: 2,
    code: 'RO-20261117-002',
    deviceId: 'DEV-1005',
    deviceName: '气象站',
    parcel: '大田地块6号',
    alertCode: 'AL-20261117-002',
    faultDesc: '离线超 32 分钟，环境数据停止上报',
    level: '紧急',
    status: '维修中',
    reporter: '当前用户',
    assignee: '农户·张大山',
    assignedAt: '2026-11-17 13:10',
    acceptedAt: '2026-11-17 13:30',
    createdAt: '2026-11-17 12:15',
    steps: [
      { text: '由告警 AL-20261117-002 自动生成维修工单', time: '2026-11-17 12:15', done: true },
      { text: '管理员派单给 农户·张大山', time: '2026-11-17 13:10', done: true },
      { text: '农户·张大山已接单，前往现场排查', time: '2026-11-17 13:30', done: true }
    ]
  },
  {
    id: 3,
    code: 'RO-20261116-003',
    deviceId: 'DEV-1006',
    deviceName: '视频监控球机',
    parcel: '二号温室大棚',
    alertCode: 'AL-20261113-001',
    faultDesc: '心跳丢失，监控画面中断',
    level: '紧急',
    status: '待验收',
    reporter: '王技术员',
    assignee: '园区主管·王管理',
    assignedAt: '2026-11-16 08:20',
    acceptedAt: '2026-11-16 08:40',
    faultReason: '网线接口氧化，接触不良',
    repairDesc: '更换网线水晶头并重做防水处理，上电后画面恢复',
    parts: '水晶头 ×1',
    hours: 1.5,
    finishedAt: '2026-11-17 10:20',
    createdAt: '2026-11-16 08:05',
    steps: [
      { text: '由告警 AL-20261113-001 自动生成维修工单', time: '2026-11-16 08:05', done: true },
      { text: '管理员派单给 园区主管·王管理', time: '2026-11-16 08:20', done: true },
      { text: '园区主管·王管理已接单', time: '2026-11-16 08:40', done: true },
      { text: '园区主管·王管理提交完工：更换网线水晶头，画面恢复', time: '2026-11-17 10:20', done: true }
    ]
  },
  {
    id: 4,
    code: 'RO-20261110-001',
    deviceId: 'DEV-1002',
    deviceName: '智能水肥一体机',
    parcel: '二号温室大棚',
    alertCode: 'AL-20261105-001',
    faultDesc: 'EC 值异常，肥料配比可能超标',
    level: '一般',
    status: '已完成',
    reporter: '当前用户',
    assignee: '农户·张大山',
    assignedAt: '2026-11-10 09:00',
    acceptedAt: '2026-11-10 09:15',
    faultReason: 'EC 探头结垢导致读数漂移',
    repairDesc: '清洗校准 EC 探头，重新标定配肥参数',
    parts: '校准液 ×1',
    hours: 2,
    finishedAt: '2026-11-10 11:00',
    verifyBy: '当前用户',
    verifyAt: '2026-11-10 11:30',
    result: '已修复',
    createdAt: '2026-11-10 08:40',
    steps: [
      { text: '由告警 AL-20261105-001 自动生成维修工单', time: '2026-11-10 08:40', done: true },
      { text: '管理员派单给 农户·张大山', time: '2026-11-10 09:00', done: true },
      { text: '农户·张大山已接单', time: '2026-11-10 09:15', done: true },
      { text: '农户·张大山提交完工：清洗校准 EC 探头', time: '2026-11-10 11:00', done: true },
      { text: '验收通过：设备恢复正常，工单闭环', time: '2026-11-10 11:30', done: true }
    ]
  }
]

/** 下一个自增 id */
export const nextRepairId = () =>
  mockRepairs.reduce((max, r) => Math.max(max, r.id), 0) + 1

/** 生成工单号：RO-YYYYMMDD-序号（当日自增） */
export const nextRepairCode = () => {
  const d = new Date()
  const day = `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}`
  const seq = mockRepairs.filter((r) => r.code.includes(day)).length + 1
  return `RO-${day}-${String(seq).padStart(3, '0')}`
}

/** 查询设备的未完成工单（防重复派单） */
export const findOpenRepair = (deviceId) =>
  mockRepairs.find((r) => r.deviceId === deviceId && r.status !== '已完成') || null

/** 追加流转节点 */
export const pushRepairStep = (repair, text, time = '') => {
  repair.steps.push({ text, time: time || now(), done: true })
}

/** 同步设备状态（维修中置故障、完工置在线），设备列表统计随之刷新 */
export const syncDeviceStatus = (deviceId, status) => {
  const device = mockDevices.find((d) => d.id === deviceId)
  if (device) device.status = status
}

/**
 * 创建维修工单（告警转维修、手工报修共用）
 * @param {object} payload deviceId / deviceName / parcel / alertCode / faultDesc / level / reporter
 * @returns {{ok: boolean, repair?: object, reason?: string}} 同一设备已有未完成工单时返回 ok=false
 */
export const createRepair = ({
  deviceId,
  deviceName = '',
  parcel = '—',
  alertCode = '',
  faultDesc = '',
  level = '一般',
  reporter = '当前用户'
}) => {
  if (!deviceId) return { ok: false, reason: '缺少设备编号，无法生成维修工单' }

  const existed = findOpenRepair(deviceId)
  if (existed) return { ok: false, repair: existed, reason: `该设备已有未完成工单 ${existed.code}` }

  const repair = {
    id: nextRepairId(),
    code: nextRepairCode(),
    deviceId,
    deviceName: deviceName || deviceId,
    parcel,
    alertCode,
    faultDesc: faultDesc || '设备异常，待现场排查',
    level,
    status: '待派单',
    reporter,
    assignee: '',
    createdAt: now(),
    steps: [
      {
        text: alertCode
          ? `由告警 ${alertCode} 自动生成维修工单，等待派单`
          : `${reporter} 提交设备报修，等待派单`,
        time: now(),
        done: true
      }
    ]
  }

  mockRepairs.unshift(repair)
  syncDeviceStatus(deviceId, 'fault')
  return { ok: true, repair }
}
