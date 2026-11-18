/**
 * 农事计划数据单一来源（PlanList / PlanEdit 共用，防止编辑与列表数据分叉）
 */

export const mockPlans = [
  { id: 1, name: '番茄苗期施肥', type: '施肥', parcel: '一号温室大棚', crop: '番茄', time: '2026-04-10', owner: '刘念', status: '已完成', material: '复合肥', frequency: '单次', remark: '' },
  { id: 2, name: '黄瓜定植', type: '播种', parcel: '二号温室大棚', crop: '黄瓜', time: '2026-03-15', owner: '戴佩利', status: '已完成', material: '', frequency: '单次', remark: '' },
  { id: 3, name: '水稻插秧', type: '播种', parcel: '大田地块3号', crop: '水稻', time: '2026-06-01', owner: '刘念', status: '待执行', material: '', frequency: '单次', remark: '' },
  { id: 4, name: '番茄病虫害防治', type: '打药', parcel: '一号温室大棚', crop: '番茄', time: '2026-05-20', owner: '戴佩利', status: '进行中', material: '吡虫啉', frequency: '每周', remark: '注意安全间隔期' },
  { id: 5, name: '草莓采收', type: '采收', parcel: '草莓育苗棚', crop: '草莓', time: '2026-05-05', owner: '刘念', status: '待执行', material: '', frequency: '单次', remark: '' },
  { id: 6, name: '大田除草', type: '除草', parcel: '大田地块3号', crop: '水稻', time: '2026-06-20', owner: '戴佩利', status: '待执行', material: '', frequency: '单次', remark: '' }
]

/** 按 id 查找计划，未命中返回 null（编辑回填与保存写回前必须校验） */
export const getPlanById = (id) =>
  mockPlans.find((p) => String(p.id) === String(id)) || null

/** 下一个自增 id */
export const nextPlanId = () =>
  mockPlans.reduce((max, p) => Math.max(max, p.id), 0) + 1
