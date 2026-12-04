/**
 * 告警模块数据单一来源（src/mock/alertData.js）
 *
 * 使用方：
 * - src/views/alerts/AlertList.vue   告警列表（认领/归档写回 mockAlerts）
 * - src/views/alerts/AlertDetail.vue 告警处理详情（按 query.id 查询）
 * - src/views/alerts/AlertRules.vue  告警规则配置（增删改写回 mockAlertRules）
 * - src/views/alert/index.vue        告警中心总览（处理/导出/快速配置规则）
 *
 * 说明：
 * 1. 列表页、详情页、总览页必须引用同一份 mockAlerts 数组，
 *    任何一处认领/处理/归档后其余页面同步可见（消除数据分叉）；
 * 2. 等级/状态/指标字典统一从这里取，页面不再各自维护映射；
 * 3. 接入真实接口后，用接口返回替换本模块导出内容即可，页面侧无需改动。
 */

/** 告警等级字典：筛选下拉、列表/详情标签统一引用 */
export const ALERT_LEVELS = ['一般', '严重', '紧急']
/** 告警等级 → el-tag type 映射 */
export const ALERT_LEVEL_TAG = { 一般: 'info', 严重: 'warning', 紧急: 'danger' }

/** 告警状态字典：筛选下拉、页签、标签统一引用（已派单 = 派给具体人员待处理反馈） */
export const ALERT_STATUS = ['未处理', '已派单', '处理中', '已归档']
/** 告警状态 → el-tag type 映射 */
export const ALERT_STATUS_TAG = {
  未处理: 'danger',
  已派单: 'primary',
  处理中: 'warning',
  已归档: 'success'
}

/** 处理结果选项（告警中心处理弹窗） */
export const ALERT_RESULTS = ['已解决', '误报', '需现场维修']

/** 规则指标字典：label 下拉文案 / value 存储值 / unit 展示单位 */
export const RULE_METRICS = [
  { label: '空气温度', value: '空气温度', unit: '℃' },
  { label: '空气湿度', value: '空气湿度', unit: '%' },
  { label: '土壤湿度', value: '土壤湿度', unit: '%' },
  { label: 'CO₂浓度', value: 'CO₂浓度', unit: 'ppm' },
  { label: '设备离线', value: '设备离线', unit: 'min' },
  { label: '库存余量', value: '库存余量', unit: '袋' }
]

/**
 * 推进告警处理时间线：末节点为待办（done=false）则改写为完成，否则追加新节点
 * （列表快捷认领/归档、详情页、告警中心处理弹窗共用，保证时间线连贯）
 */
export const settleStep = (alert, text, time = '') => {
  const ts = time || new Date().toLocaleString()
  const steps = alert.steps || (alert.steps = [])
  const last = steps[steps.length - 1]
  if (last && !last.done) {
    last.text = text
    last.time = ts
    last.done = true
  } else {
    steps.push({ text, time: ts, done: true })
  }
}

/** 按状态生成处理流转时间线（详情页展示基线，运行时由 settleStep 推进） */
const buildSteps = ({ time, rule, status, claimBy = '', opinion = '', result = '', claimTime = '', assignedTo = '' }) => {
  const steps = [
    { text: '系统触发告警', time, done: true },
    { text: rule ? `监测数据越限，规则「${rule}」命中` : '监测数据越限，达到告警阈值', time, done: true }
  ]
  if (status === '未处理') {
    steps.push({ text: '等待管理员处理', time: '', done: false })
    return steps
  }
  if (status === '已派单') {
    steps.push(
      { text: `管理员派单给 ${assignedTo || '处理人'}`, time: claimTime || time, done: true },
      { text: `等待 ${assignedTo || '处理人'} 处理反馈`, time: '', done: false }
    )
    return steps
  }
  steps.push({ text: `${claimBy || '管理员'}认领告警`, time: claimTime || time, done: true })
  if (status === '已归档') {
    steps.push(
      { text: `填写处理意见：${opinion || '无'}`, time: claimTime || time, done: true },
      { text: `归档闭环（${result || '已解决'}）`, time: claimTime || time, done: true }
    )
  } else {
    steps.push({ text: '等待填写处理意见', time: '', done: false })
  }
  return steps
}

/** 组装单条告警：补齐默认字段并按状态生成时间线 */
const makeAlert = (item) => {
  const status = item.status || '未处理'
  return {
    claimBy: '',
    opinion: '',
    result: '',
    abnormalValue: '',
    rule: '',
    read: true,
    ...item,
    status,
    steps: buildSteps({ ...item, status })
  }
}

/**
 * 告警列表（AlertList / AlertDetail / alert/index.vue 共用）
 * 字段：id / code 告警编号 / level 等级 / type 类型 / title 标题 / content 描述 /
 *       device 关联设备 / parcel 关联地块 / time 发生时间 / status 处理状态 /
 *       read 已读标记 / claimBy 认领人 / opinion 处理意见 / result 处理结果 /
 *       abnormalValue 异常数值 / rule 命中规则 / steps 处理流转时间线
 */
export const mockAlerts = [
  makeAlert({ id: 1, code: 'AL-20261117-001', level: '严重', type: '环境超限', title: '一号棚高温超限', content: '一号温室大棚空气温度达 36℃，超过阈值 35℃，请及时开启风机降温。', device: '土壤温湿度传感器（DEV-1001）', parcel: '一号温室大棚', time: '2026-11-17 13:42', status: '未处理', read: false, abnormalValue: '空气温度 36℃（阈值 35℃）', rule: '高温自动报警' }),
  makeAlert({ id: 2, code: 'AL-20261117-002', level: '紧急', type: '设备离线', title: '六号田气象站离线', content: '大田地块6号气象站离线超 32 分钟，环境数据停止上报，请检查网关与供电。', device: '气象站（DEV-1005）', parcel: '大田地块6号', time: '2026-11-17 12:10', status: '未处理', read: false, abnormalValue: '离线 32 分钟（阈值 3 分钟）', rule: '设备离线监测' }),
  makeAlert({ id: 3, code: 'AL-20261117-003', level: '一般', type: '库存不足', title: '多菌灵低于安全库存', content: '多菌灵库存 6 袋，低于安全阈值 15 袋，请及时补货。', device: '农资库存系统', parcel: '园区农资库', time: '2026-11-17 09:00', status: '未处理', read: false, abnormalValue: '多菌灵 6 袋（阈值 15 袋）', rule: '库存安全阈值' }),
  makeAlert({ id: 4, code: 'AL-20261116-002', level: '紧急', type: '设备故障', title: '二号棚放风机电机过载', content: '二号温室大棚放风机电机电流过载停转，棚内温度持续上升，请现场检修。', device: '大棚放风机（DEV-1004）', parcel: '二号温室大棚', time: '2026-11-16 15:08', status: '处理中', claimBy: '王技术员', claimTime: '2026-11-16 15:40', read: true, abnormalValue: '电机电流 8.6A（额定 6A）' }),
  makeAlert({ id: 5, code: 'AL-20261116-001', level: '一般', type: '环境超限', title: '一号棚温度偏高', content: '一号温室大棚空气温度达 36.4℃，超过阈值 35℃，已远程开启风机。', device: '土壤温湿度传感器（DEV-1001）', parcel: '一号温室大棚', time: '2026-11-16 14:05', status: '已归档', claimBy: '当前用户', claimTime: '2026-11-16 14:20', opinion: '已远程开启风机降温，并加密当日通风频次，温度回落至 32℃。', result: '已解决', read: true, abnormalValue: '空气温度 36.4℃（阈值 35℃）', rule: '高温自动报警' }),
  makeAlert({ id: 6, code: 'AL-20261115-002', level: '严重', type: '土壤干旱', title: '三号田土壤过干', content: '大田地块3号土壤湿度低至 15%，低于阈值 20%，建议启动水肥一体机补灌。', device: '智能水肥一体机（DEV-1002）', parcel: '大田地块3号', time: '2026-11-15 16:40', status: '处理中', claimBy: '当前用户', claimTime: '2026-11-15 17:02', read: true, abnormalValue: '土壤湿度 15%（阈值 20%）', rule: '土壤干旱提醒' }),
  makeAlert({ id: 7, code: 'AL-20261115-001', level: '紧急', type: 'CO₂超标', title: '二号棚 CO₂ 浓度超标', content: '二号温室大棚 CO₂ 浓度达 1680ppm，超过阈值 1500ppm，请检查通风与气肥补充。', device: '气体传感器（GS-02）', parcel: '二号温室大棚', time: '2026-11-15 08:30', status: '已归档', claimBy: '王技术员', claimTime: '2026-11-15 08:55', opinion: '已开启顶通风窗通风 40 分钟，浓度回落至 820ppm，恢复正常。', result: '已解决', read: true, abnormalValue: 'CO₂ 1680ppm（阈值 1500ppm）', rule: 'CO₂超标告警' }),
  makeAlert({ id: 8, code: 'AL-20261114-002', level: '严重', type: '设备离线', title: '六号田气象站离线', content: '大田地块6号气象站离线 58 分钟，土壤墒情数据中断，请排查网络。', device: '气象站（DEV-1005）', parcel: '大田地块6号', time: '2026-11-14 20:15', status: '已归档', claimBy: '当前用户', claimTime: '2026-11-14 20:31', opinion: '重新配网并更换备用网关，设备恢复在线，数据恢复上报。', result: '已解决', read: true, abnormalValue: '离线 58 分钟（阈值 3 分钟）', rule: '设备离线监测' }),
  makeAlert({ id: 9, code: 'AL-20261114-001', level: '一般', type: '环境超限', title: '果园夜间低温', content: '果园地块1号夜间空气温度降至 8.2℃，低于阈值 10℃，柑橘存在冻害风险。', device: '果园小型气象站（AWS-01）', parcel: '果园地块1号', time: '2026-11-14 05:30', status: '未处理', read: false, abnormalValue: '空气温度 8.2℃（阈值 10℃）', rule: '夜间低温预警' }),
  makeAlert({ id: 10, code: 'AL-20261113-002', level: '一般', type: '库存不足', title: '复合肥低于安全库存', content: '复合肥库存 45 袋，低于安全阈值 50 袋，请及时补货。', device: '农资库存系统', parcel: '园区农资库', time: '2026-11-13 09:00', status: '已归档', claimBy: '当前用户', claimTime: '2026-11-13 09:20', opinion: '已向农资商贸公司下达补货单 30 袋，到货后入库。', result: '已解决', read: true, abnormalValue: '复合肥 45 袋（阈值 50 袋）', rule: '库存安全阈值' }),
  makeAlert({ id: 11, code: 'AL-20261113-001', level: '紧急', type: '设备离线', title: '二号棚监控球机离线', content: '二号温室大棚视频监控球机心跳丢失 90 秒，画面中断，请现场检修。', device: '视频监控球机（DEV-1006）', parcel: '二号温室大棚', time: '2026-11-13 07:45', status: '处理中', claimBy: '王技术员', claimTime: '2026-11-13 08:10', read: true, abnormalValue: '心跳超时 90 秒', rule: '设备离线监测' }),
  makeAlert({ id: 12, code: 'AL-20261112-001', level: '一般', type: '环境超限', title: '育苗棚湿度过低', content: '草莓育苗棚空气湿度降至 22%，低于阈值 30%，影响草莓花芽分化。', device: '温湿度传感器（TH-05）', parcel: '草莓育苗棚', time: '2026-11-12 10:25', status: '已归档', claimBy: '当前用户', claimTime: '2026-11-12 10:40', opinion: '已开启微喷补湿 30 分钟，湿度回升至 45%。', result: '已解决', read: true, abnormalValue: '空气湿度 22%（阈值 30%）', rule: '高温自动报警' }),
  makeAlert({ id: 13, code: 'AL-20261111-001', level: '严重', type: '虫情预警', title: '育苗棚虫情指数升高', content: '草莓育苗棚虫情测报灯诱虫量较昨日上升 120%，建议巡棚并排查白粉虱。', device: '虫情测报灯（DEV-1003）', parcel: '草莓育苗棚', time: '2026-11-11 21:00', status: '处理中', claimBy: '当前用户', claimTime: '2026-11-11 21:35', read: true, abnormalValue: '诱虫量 220 头（基线 100 头）' }),
  makeAlert({ id: 14, code: 'AL-20261110-002', level: '一般', type: '环境超限', title: '三号田连续高温', content: '大田地块3号连续 3 日最高气温超 32℃，水稻处于灌浆期，请关注水分管理。', device: '田间气象站（AWS-02）', parcel: '大田地块3号', time: '2026-11-10 14:10', status: '未处理', read: false, abnormalValue: '连续高温 3 天（阈值 2 天）', rule: '连续高温预警' }),
  makeAlert({ id: 15, code: 'AL-20261110-001', level: '一般', type: '设备故障', title: '一号棚流量计读数异常', content: '一号温室大棚水肥流量计读数持续为 0，与水泵启动记录不符，疑似传感器故障。', device: '水肥流量计（DEV-1007）', parcel: '一号温室大棚', time: '2026-11-10 09:12', status: '处理中', claimBy: '王技术员', claimTime: '2026-11-10 09:45', read: true, abnormalValue: '流量读数 0 m³/h（预计 2.5）' }),
  makeAlert({ id: 16, code: 'AL-20261109-001', level: '严重', type: '土壤干旱', title: '六号田土壤过干', content: '大田地块6号土壤湿度低至 17%，低于阈值 20%，冬小麦需及时补灌。', device: '土壤墒情传感器（SOIL-06）', parcel: '大田地块6号', time: '2026-11-09 15:30', status: '已归档', claimBy: '当前用户', claimTime: '2026-11-09 15:50', opinion: '已安排喷灌设备补灌 2 小时，土壤湿度回升至 28%。', result: '已解决', read: true, abnormalValue: '土壤湿度 17%（阈值 20%）', rule: '土壤干旱提醒' }),
  makeAlert({ id: 17, code: 'AL-20261108-002', level: '一般', type: '环境超限', title: '一号棚夜间低温', content: '一号温室大棚夜间空气温度降至 9.6℃，低于阈值 10℃，番茄注意保温。', device: '土壤温湿度传感器（DEV-1001）', parcel: '一号温室大棚', time: '2026-11-08 23:40', status: '未处理', read: false, abnormalValue: '空气温度 9.6℃（阈值 10℃）', rule: '夜间低温预警' }),
  makeAlert({ id: 18, code: 'AL-20261108-001', level: '一般', type: '光照不足', title: '育苗棚光照不足', content: '草莓育苗棚光照强度 3200lux，低于阈值 5000lux，建议清理棚膜或补光。', device: '光照传感器（LX-01）', parcel: '草莓育苗棚', time: '2026-11-08 12:20', status: '已归档', claimBy: '当前用户', claimTime: '2026-11-08 13:00', opinion: '现场清理棚膜灰尘并开启补光灯 2 小时，光照回升至 8500lux。', result: '已解决', read: true, abnormalValue: '光照 3200lux（阈值 5000lux）' }),
  makeAlert({ id: 19, code: 'AL-20261107-001', level: '一般', type: '设备离线', title: '六号田监控球机离线', content: '大田地块6号视频监控球机离线超 5 分钟，安防画面缺失，请检查供电。', device: '视频监控球机（CAM-12）', parcel: '大田地块6号', time: '2026-11-07 18:05', status: '处理中', claimBy: '王技术员', claimTime: '2026-11-07 18:30', read: true, abnormalValue: '离线 5 分钟（阈值 3 分钟）', rule: '设备离线监测' }),
  makeAlert({ id: 20, code: 'AL-20261106-001', level: '严重', type: 'CO₂超标', title: '一号棚 CO₂ 浓度超标', content: '一号温室大棚 CO₂ 浓度达 1560ppm，超过阈值 1500ppm，请加强通风。', device: '气体传感器（GS-01）', parcel: '一号温室大棚', time: '2026-11-06 11:15', status: '已归档', claimBy: '王技术员', claimTime: '2026-11-06 11:40', opinion: '开启侧通风窗 30 分钟，浓度回落至 900ppm。', result: '已解决', read: true, abnormalValue: 'CO₂ 1560ppm（阈值 1500ppm）', rule: 'CO₂超标告警' }),
  makeAlert({ id: 21, code: 'AL-20261105-001', level: '一般', type: '设备故障', title: '二号棚水肥一体机报警', content: '二号温室大棚智能水肥一体机报 EC 值异常，肥料配比可能超标，请核对施肥方案。', device: '智能水肥一体机（DEV-1002）', parcel: '二号温室大棚', time: '2026-11-05 10:08', status: '处理中', claimBy: '当前用户', claimTime: '2026-11-05 10:35', read: true, abnormalValue: 'EC 值 3.8 mS/cm（阈值 3.0）' }),
  makeAlert({ id: 22, code: 'AL-20261104-001', level: '紧急', type: '环境超限', title: '育苗棚夜间低温', content: '草莓育苗棚夜间温度骤降至 6.8℃，低于阈值 10℃，草莓幼苗存在冻害风险。', device: '温湿度传感器（TH-05）', parcel: '草莓育苗棚', time: '2026-11-04 03:20', status: '已归档', claimBy: '当前用户', claimTime: '2026-11-04 03:50', opinion: '连夜加开二道保温幕并启动热风机，棚温回升至 12℃ 以上。', result: '已解决', read: true, abnormalValue: '空气温度 6.8℃（阈值 10℃）', rule: '夜间低温预警' })
]

/**
 * 按 id 查询告警
 * @param {string|number} id 告警 id
 * @returns {object|null} 找到返回告警对象，否则返回 null（详情页渲染空态）
 */
export const getAlertById = (id) =>
  mockAlerts.find((item) => String(item.id) === String(id)) || null

/**
 * 告警规则（AlertRules / alert/index.vue 快速配置共用）
 * 字段：id / name 规则名称 / level 告警级别 / logic 条件关系（且/或）/
 *       enabled 启用开关 / conditions 触发条件数组（metric/op/value/unit）
 */
export const mockAlertRules = [
  { id: 1, name: '高温自动报警', level: '严重', logic: '且', enabled: true,
    conditions: [{ metric: '空气温度', op: '>=', value: 35, unit: '℃' }, { metric: '空气湿度', op: '<=', value: 30, unit: '%' }] },
  { id: 2, name: '土壤干旱提醒', level: '一般', logic: '或', enabled: true,
    conditions: [{ metric: '土壤湿度', op: '<=', value: 20, unit: '%' }] },
  { id: 3, name: 'CO₂超标告警', level: '紧急', logic: '且', enabled: false,
    conditions: [{ metric: 'CO₂浓度', op: '>=', value: 1500, unit: 'ppm' }] },
  { id: 4, name: '设备离线监测', level: '紧急', logic: '且', enabled: true,
    conditions: [{ metric: '设备离线', op: '>=', value: 3, unit: 'min' }] },
  { id: 5, name: '夜间低温预警', level: '一般', logic: '或', enabled: true,
    conditions: [{ metric: '空气温度', op: '<=', value: 10, unit: '℃' }] },
  { id: 6, name: '连续高温预警', level: '一般', logic: '或', enabled: false,
    conditions: [{ metric: '空气温度', op: '>=', value: 32, unit: '℃' }] },
  { id: 7, name: '库存安全阈值', level: '一般', logic: '且', enabled: true,
    conditions: [{ metric: '库存余量', op: '<=', value: 15, unit: '袋' }] }
]

/** 下一个自增规则 id（新增规则使用，避免与既有 id 冲突） */
export const nextAlertRuleId = () =>
  mockAlertRules.reduce((max, r) => Math.max(max, r.id), 0) + 1
