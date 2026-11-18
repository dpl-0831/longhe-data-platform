/**
 * 地块数据单一来源（ParcelList / ParcelEdit 共用，防止编辑与列表数据分叉）
 *
 * - periodStart / periodEnd：periodEnd 为空字符串表示"长期"；
 * - 两页必须引用同一份数组，编辑保存后列表才能同步看到。
 */

export const mockParcels = [
  { id: 1, code: 'DK-001', name: '一号温室大棚', location: '园区A区·东侧', area: 12.5, soil: '壤土', crop: '番茄', periodStart: '2026-03-01', periodEnd: '2026-07-31', status: '种植中', owner: '刘念', remark: '' },
  { id: 2, code: 'DK-002', name: '二号温室大棚', location: '园区A区·西侧', area: 15, soil: '沙壤土', crop: '黄瓜', periodStart: '2026-03-15', periodEnd: '2026-08-15', status: '种植中', owner: '戴佩利', remark: '' },
  { id: 3, code: 'DK-003', name: '大田地块3号', location: '园区B区·南侧', area: 86, soil: '黏土', crop: '水稻', periodStart: '2026-04-01', periodEnd: '2026-10-30', status: '种植中', owner: '刘念', remark: '' },
  { id: 4, code: 'DK-004', name: '果园地块1号', location: '园区C区·山坡', area: 45, soil: '红壤', crop: '柑橘', periodStart: '2025-03-01', periodEnd: '', status: '种植中', owner: '戴佩利', remark: '长期地块' },
  { id: 5, code: 'DK-005', name: '草莓育苗棚', location: '园区A区·北侧', area: 8, soil: '基质', crop: '草莓', periodStart: '2026-02-20', periodEnd: '2026-06-30', status: '休耕', owner: '刘念', remark: '' },
  { id: 6, code: 'DK-006', name: '大田地块6号', location: '园区B区·北侧', area: 120, soil: '黏土', crop: '小麦', periodStart: '2025-10-15', periodEnd: '2026-06-15', status: '种植中', owner: '戴佩利', remark: '' },
  { id: 7, code: 'DK-007', name: '二号露天菜地', location: '园区A区·东侧', area: 6, soil: '壤土', crop: '白菜', periodStart: '2026-09-01', periodEnd: '2026-12-31', status: '种植中', owner: '刘念', remark: '农户张山名下地块' }
]

/** 按 id 查找地块，未命中返回 null（编辑回填与保存写回前必须校验） */
export const getParcelById = (id) =>
  mockParcels.find((p) => String(p.id) === String(id)) || null

/** 下一个自增 id */
export const nextParcelId = () =>
  mockParcels.reduce((max, p) => Math.max(max, p.id), 0) + 1

/** 按现有编号生成下一个地块编号（DK-001 → DK-002 …），避免魔法值写死 DK-007 */
export const nextParcelCode = () => {
  const max = mockParcels.reduce(
    (m, p) => Math.max(m, Number(String(p.code).replace(/\D/g, '')) || 0),
    0
  )
  return `DK-${String(max + 1).padStart(3, '0')}`
}
