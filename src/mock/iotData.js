/**
 * 物联网设备分组 / 联动策略 / 控制指令数据单一来源
 * （对应数据库扩展表 iot_device_group、iot_strategy、iot_command）
 *
 * 使用方：
 * - src/views/device/DeviceGroups.vue    设备分组与联动策略配置
 * - src/views/device/CommandRecords.vue  远程控制指令下发记录
 * - src/views/device/detail.vue          远程控制成功后追加指令记录
 *
 * 说明：三份数组为模块级单例，页面间写回后同步可见；接入真实接口后整体替换即可。
 */

// 设备单源（分组表格需要把设备编号翻译成设备名称）
import { getDeviceById } from '@/mock/deviceData'

/** 设备分组列表：deviceIds 关联 deviceData 中的设备编号 */
export const mockDeviceGroups = [
  {
    id: 'GRP-01',
    name: '1 号大棚环境监测组',
    park: '示范一号园区',
    greenhouse: '1 号大棚',
    deviceIds: ['DEV-1001', 'DEV-1007'],
    strategyId: 'STR-01',
    desc: '土壤温湿度与水肥流量统一采集'
  },
  {
    id: 'GRP-02',
    name: '2 号大棚水肥控制组',
    park: '示范一号园区',
    greenhouse: '2 号大棚',
    deviceIds: ['DEV-1002', 'DEV-1006'],
    strategyId: 'STR-02',
    desc: '水肥一体机与监控球机联动'
  },
  {
    id: 'GRP-03',
    name: '3 号大棚执行设备组',
    park: '示范一号园区',
    greenhouse: '3 号大棚',
    deviceIds: ['DEV-1003', 'DEV-1004'],
    strategyId: 'STR-03',
    desc: '虫情测报与放风机联动控制'
  }
]

/** 联动策略：分组内设备采集值越限时自动执行动作 */
export const mockStrategies = [
  {
    id: 'STR-01',
    name: '高温自动放风',
    groupId: 'GRP-01',
    metric: '空气温度',
    op: '>=',
    threshold: 32,
    action: '开启放风机',
    enabled: true,
    updatedAt: '2026-05-28 10:12',
    updatedBy: '张主管'
  },
  {
    id: 'STR-02',
    name: '低湿自动灌溉',
    groupId: 'GRP-02',
    metric: '土壤湿度',
    op: '<=',
    threshold: 45,
    action: '启动水肥一体机',
    enabled: true,
    updatedAt: '2026-05-30 15:40',
    updatedBy: '张主管'
  },
  {
    id: 'STR-03',
    name: '夜间自动补光',
    groupId: 'GRP-03',
    metric: '光照强度',
    op: '<=',
    threshold: 12,
    action: '开启补光灯',
    enabled: false,
    updatedAt: '2026-06-01 08:05',
    updatedBy: '李管理'
  }
]

/** 策略指标与执行动作字典（配置弹窗下拉，避免页面硬编码） */
export const STRATEGY_METRICS = ['空气温度', '空气湿度', '土壤湿度', 'CO₂浓度', '光照强度']
export const STRATEGY_ACTIONS = [
  '开启放风机',
  '关闭放风机',
  '启动水肥一体机',
  '开启补光灯',
  '开启灌溉阀门',
  '推送告警通知'
]

/** 指令执行结果字典 */
export const COMMAND_RESULTS = ['成功', '失败', '超时']

/** 远程控制指令下发记录 */
export const mockCommands = [
  {
    id: 'CMD-001',
    code: 'CMD-20260601-001',
    deviceId: 'DEV-1004',
    deviceName: '大棚放风机',
    action: '开启',
    source: '联动策略',
    operator: '系统自动',
    time: '2026-06-01 10:20:15',
    result: '成功',
    remark: '高温越限，策略「高温自动放风」触发'
  },
  {
    id: 'CMD-002',
    code: 'CMD-20260601-002',
    deviceId: 'DEV-1002',
    deviceName: '智能水肥一体机',
    action: '启动',
    source: '手动',
    operator: '张主管',
    time: '2026-06-01 09:46:02',
    result: '成功',
    remark: '土壤湿度偏低，人工补灌'
  },
  {
    id: 'CMD-003',
    code: 'CMD-20260531-003',
    deviceId: 'DEV-1004',
    deviceName: '大棚放风机',
    action: '关闭',
    source: '手动',
    operator: '李管理',
    time: '2026-05-31 18:05:33',
    result: '超时',
    remark: '设备响应超时，已转维修工单'
  },
  {
    id: 'CMD-004',
    code: 'CMD-20260531-004',
    deviceId: 'DEV-1006',
    deviceName: '视频监控球机',
    action: '重启',
    source: '手动',
    operator: '张主管',
    time: '2026-05-31 14:22:10',
    result: '成功',
    remark: '画面卡顿，远程重启恢复'
  }
]

/** 生成指令编号：CMD-yyyyMMdd-序号 */
export const nextCommandCode = () => {
  const d = new Date()
  const day = `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}`
  const seq = String(mockCommands.length + 1).padStart(3, '0')
  return `CMD-${day}-${seq}`
}

/**
 * 追加一条控制指令记录（设备详情页远程控制成功后调用）
 * @param {object} payload 指令信息（deviceId/deviceName/action/source/operator/result/remark）
 * @returns {object} 新增的指令记录
 */
export const pushCommand = (payload) => {
  const record = {
    id: `CMD-${Date.now()}`,
    code: nextCommandCode(),
    source: '手动',
    operator: '当前用户',
    result: '成功',
    time: new Date().toLocaleString(),
    remark: '',
    ...payload
  }
  mockCommands.unshift(record)
  return record
}

/** 分组下已接入设备名称（表格展示用） */
export const getGroupDeviceNames = (deviceIds = []) =>
  deviceIds.map((id) => {
    const device = getDeviceById(id)
    return device ? device.name : id
  })
