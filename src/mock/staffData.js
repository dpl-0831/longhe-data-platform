/**
 * 员工档案数据单一来源（StaffManage 页面使用）
 *
 * - post 岗位枚举：农户 / 工人 / 技术员（工单派发的指派人下拉取农户/工人）；
 * - phone 必须为完整 11 位手机号（表单按 ^1[3-9]\d{9}$ 校验，勿存脱敏格式）；
 * - hours 为本月累计工时(h)，页面统计卡片与工时排行实时计算；
 * - 页面必须引用本数组（ref(mockStaff)），新增/编辑/删除写回后统计同步刷新。
 */

export const mockStaff = [
  { id: 1, no: 'YG-001', name: '张农户', post: '农户', park: '示范一号园区', phone: '13812340001', hours: 52, status: '在职' },
  { id: 2, no: 'YG-002', name: '李农户', post: '农户', park: '示范一号园区', phone: '13912340002', hours: 48, status: '在职' },
  { id: 3, no: 'YG-003', name: '王工人', post: '工人', park: '示范一号园区', phone: '13712340003', hours: 45, status: '在职' },
  { id: 4, no: 'YG-004', name: '赵工人', post: '工人', park: '二号示范园', phone: '13612340004', hours: 40, status: '在职' },
  { id: 5, no: 'YG-005', name: '孙技术员', post: '技术员', park: '二号示范园', phone: '13512340005', hours: 38, status: '在职' },
  { id: 6, no: 'YG-006', name: '周农户', post: '农户', park: '示范一号园区', phone: '13412340006', hours: 0, status: '离职' },
  { id: 7, no: 'YG-007', name: '吴大棚', post: '工人', park: '示范一号园区', phone: '13312340007', hours: 56, status: '在职' },
  { id: 8, no: 'YG-008', name: '郑水田', post: '农户', park: '二号示范园', phone: '13212340008', hours: 44, status: '在职' },
  { id: 9, no: 'YG-009', name: '冯技术员', post: '技术员', park: '示范一号园区', phone: '13112340009', hours: 36, status: '在职' },
  { id: 10, no: 'YG-010', name: '陈果园', post: '工人', park: '二号示范园', phone: '13012340010', hours: 42, status: '在职' },
  { id: 11, no: 'YG-011', name: '褚育苗', post: '农户', park: '示范一号园区', phone: '18912340011', hours: 33, status: '在职' },
  { id: 12, no: 'YG-012', name: '卫灌溉', post: '工人', park: '二号示范园', phone: '15812340012', hours: 29, status: '在职' }
]

/** 下一个自增 id */
export const nextStaffId = () =>
  mockStaff.reduce((max, s) => Math.max(max, s.id), 0) + 1

/** 按现有工号生成下一个工号（YG-001 → YG-002 …），避免写死魔法值 */
export const nextStaffNo = () => {
  const max = mockStaff.reduce(
    (m, s) => Math.max(m, Number(String(s.no).replace(/\D/g, '')) || 0),
    0
  )
  return `YG-${String(max + 1).padStart(3, '0')}`
}
