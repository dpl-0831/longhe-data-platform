/**
 * 农事工单数据单一来源（TaskDispatch / FarmerHome 共用）
 *
 * - status 状态枚举：pending 待接单 / in_progress 进行中 / done 已完成；
 * - time 计划执行日期；actualTime 实际完成日期（未完成为空串）；
 * - clockin 打卡记录文案（未打卡为空串）；remark 派工备注；
 * - 两页必须引用同一份数组（ref(mockTasks)），派工/改派/打卡写回后各页同步可见。
 */

/** 工单状态字典：枚举值 → 页面展示文案 */
export const TASK_STATUS_TEXT = { pending: '待接单', in_progress: '进行中', done: '已完成' }

/** 工单状态字典：枚举值 → 标签颜色 */
export const TASK_STATUS_TYPE = { pending: 'info', in_progress: 'primary', done: 'success' }

export const mockTasks = [
  { id: 1, code: 'GD-2026041001', name: '番茄苗期施肥', parcel: '一号温室大棚', park: '示范一号园区', worker: '张农户', time: '2026-04-10', actualTime: '2026-04-10', status: 'done', clockin: '04-10 08:20 打卡', remark: '' },
  { id: 2, code: 'GD-2026060102', name: '水稻插秧', parcel: '大田地块3号', park: '二号示范园', worker: '李农户', time: '2026-06-01', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 3, code: 'GD-2026052003', name: '番茄病虫害防治', parcel: '一号温室大棚', park: '示范一号园区', worker: '王工人', time: '2026-05-20', actualTime: '', status: 'in_progress', clockin: '05-20 09:00 打卡', remark: '注意安全间隔期' },
  { id: 4, code: 'GD-2026050504', name: '草莓采收', parcel: '草莓育苗棚', park: '二号示范园', worker: '赵工人', time: '2026-05-05', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 5, code: 'GD-2026062005', name: '大田除草', parcel: '大田地块3号', park: '示范一号园区', worker: '李农户', time: '2026-06-20', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 6, code: 'GD-2026110806', name: '番茄施肥', parcel: '一号温室大棚', park: '示范一号园区', worker: '张农户', time: '2026-11-08', actualTime: '2026-11-08', status: 'done', clockin: '11-08 08:30 打卡', remark: '' },
  { id: 7, code: 'GD-2026110907', name: '白菜浇水', parcel: '二号露天菜地', park: '示范一号园区', worker: '李农户', time: '2026-11-09', actualTime: '2026-11-09', status: 'done', clockin: '11-09 16:10 打卡', remark: '' },
  { id: 8, code: 'GD-2026111208', name: '棚内巡检', parcel: '一号温室大棚', park: '示范一号园区', worker: '王工人', time: '2026-11-12', actualTime: '2026-11-12', status: 'done', clockin: '11-12 09:00 打卡', remark: '' },
  { id: 9, code: 'GD-2026111509', name: '番茄整枝打杈', parcel: '一号温室大棚', park: '示范一号园区', worker: '张农户', time: '2026-11-15', actualTime: '', status: 'in_progress', clockin: '11-15 08:40 打卡', remark: '' },
  { id: 10, code: 'GD-2026111610', name: '白菜追肥', parcel: '二号露天菜地', park: '示范一号园区', worker: '李农户', time: '2026-11-16', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 11, code: 'GD-2026111711', name: '番茄采摘', parcel: '一号温室大棚', park: '示范一号园区', worker: '赵工人', time: '2026-11-17', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 12, code: 'GD-2026111712', name: '黄瓜吊蔓', parcel: '二号温室大棚', park: '示范一号园区', worker: '吴大棚', time: '2026-11-17', actualTime: '', status: 'in_progress', clockin: '11-17 07:50 打卡', remark: '' },
  { id: 13, code: 'GD-2026111813', name: '水稻田间管理', parcel: '大田地块3号', park: '二号示范园', worker: '郑水田', time: '2026-11-18', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 14, code: 'GD-2026111814', name: '柑橘套袋', parcel: '果园地块1号', park: '二号示范园', worker: '陈果园', time: '2026-11-18', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 15, code: 'GD-2026111915', name: '草莓苗移栽', parcel: '草莓育苗棚', park: '二号示范园', worker: '褚育苗', time: '2026-11-19', actualTime: '', status: 'pending', clockin: '', remark: '' },
  { id: 16, code: 'GD-2026111916', name: '小麦冬灌', parcel: '大田地块6号', park: '二号示范园', worker: '卫灌溉', time: '2026-11-19', actualTime: '', status: 'in_progress', clockin: '11-19 06:30 打卡', remark: '' },
  { id: 17, code: 'GD-2026112017', name: '番茄灰霉病防治', parcel: '一号温室大棚', park: '示范一号园区', worker: '孙技术员', time: '2026-11-20', actualTime: '', status: 'pending', clockin: '', remark: '发现病叶及时拍照上报' }
]

/** 下一个自增 id */
export const nextTaskId = () =>
  mockTasks.reduce((max, t) => Math.max(max, t.id), 0) + 1
