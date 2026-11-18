/**
 * 设备模块共享 Mock 数据（src/mock/deviceData.js）
 *
 * 说明：
 * 1. 列表页与详情页共用同一份设备数据，保证单一数据源，消除两页数据不一致问题；
 * 2. DEVICE_STATUS 为设备状态字典，状态筛选、列表标签、详情标签统一引用；
 * 3. 接入真实接口后，用接口返回替换本模块导出内容即可，页面侧无需改动。
 */

/** 设备状态字典：text 页面文案 / className 列表标签样式类 / tagClass 详情标签修饰类 */
export const DEVICE_STATUS = {
  online: { text: '在线', className: 'status-tag--online', tagClass: '' },
  offline: { text: '离线', className: 'status-tag--offline', tagClass: 'is-offline' },
  fault: { text: '故障', className: 'status-tag--fault', tagClass: 'is-fault' }
}

/** 默认演示设备 id（详情页无参数时展示） */
export const DEFAULT_DEVICE_ID = 'DEV-1001'

/** 设备 id 合法格式：用于详情页链接校验，不匹配视为无效链接 */
export const DEVICE_ID_PATTERN = /^DEV-\d+$/

/** 设备类型选项（新增 / 编辑弹窗下拉） */
export const DEVICE_TYPE_OPTIONS = ['环境传感器', '灌溉设备', '安防设备', '执行设备']

/** 所属地块选项（新增 / 编辑弹窗下拉） */
export const GREENHOUSE_OPTIONS = ['1 号大棚', '2 号大棚', '3 号大棚', '试验田']

/**
 * 设备列表（含详情页所需的接入时间与最新上报数据）
 * 字段：id 设备编号 / name 名称 / mac MAC 地址 / type 类型 /
 *       greenhouse 所属地块 / status 状态 / accessTime 接入时间 / latest 最新上报
 */
export const mockDevices = [
  {
    id: 'DEV-1001',
    name: '土壤温湿度传感器',
    mac: '00:1A:2B:3C:4D:01',
    type: '环境传感器',
    greenhouse: '1 号大棚',
    status: 'online',
    accessTime: '2025-03-12 09:18:00',
    latest: { temperature: 26, humidity: 65, time: '10:30:15' }
  },
  {
    id: 'DEV-1002',
    name: '智能水肥一体机',
    mac: '00:1A:2B:3C:4D:02',
    type: '灌溉设备',
    greenhouse: '2 号大棚',
    status: 'online',
    accessTime: '2025-04-02 14:32:00',
    latest: { temperature: 24, humidity: 61, time: '10:29:48' }
  },
  {
    id: 'DEV-1003',
    name: '虫情测报灯',
    mac: '00:1A:2B:3C:4D:03',
    type: '环境传感器',
    greenhouse: '3 号大棚',
    status: 'online',
    accessTime: '2025-04-18 10:05:00',
    latest: { temperature: 25, humidity: 58, time: '10:31:02' }
  },
  {
    id: 'DEV-1004',
    name: '大棚放风机',
    mac: '00:1A:2B:3C:4D:04',
    type: '执行设备',
    greenhouse: '3 号大棚',
    status: 'fault',
    accessTime: '2025-02-27 08:47:00',
    latest: { temperature: 28, humidity: 54, time: '09:58:33' }
  },
  {
    id: 'DEV-1005',
    name: '气象站',
    mac: '00:1A:2B:3C:4D:05',
    type: '环境传感器',
    greenhouse: '试验田',
    status: 'offline',
    accessTime: '2025-01-15 16:20:00',
    latest: { temperature: 23, humidity: 70, time: '08:12:07' }
  },
  {
    id: 'DEV-1006',
    name: '视频监控球机',
    mac: '00:1A:2B:3C:4D:06',
    type: '安防设备',
    greenhouse: '2 号大棚',
    status: 'offline',
    accessTime: '2025-03-30 11:41:00',
    latest: { temperature: 27, humidity: 59, time: '07:45:21' }
  },
  {
    id: 'DEV-1007',
    name: '水肥流量计',
    mac: '00:1A:2B:3C:4D:07',
    type: '灌溉设备',
    greenhouse: '1 号大棚',
    status: 'online',
    accessTime: '2025-05-06 13:09:00',
    latest: { temperature: 25, humidity: 63, time: '10:30:55' }
  },
  {
    id: 'DEV-1008',
    name: '土壤 pH 检测仪',
    mac: '00:1A:2B:3C:4D:08',
    type: '环境传感器',
    greenhouse: '试验田',
    status: 'offline',
    accessTime: '2025-05-21 09:55:00',
    latest: { temperature: 22, humidity: 68, time: '09:03:44' }
  }
]

/**
 * 按 id 查询设备
 * @param {string} id 设备 id
 * @returns {object|null} 找到返回设备对象，否则返回 null（由页面展示“设备不存在”空态）
 */
export const getDeviceById = (id) => mockDevices.find((item) => item.id === id) || null

/** 设备总数（工作台顶部指标卡与状态环形图中心数字引用，保证口径单一来源） */
export const DEVICE_TOTAL_COUNT = 128
