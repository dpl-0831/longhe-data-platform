/**
 * 农资库存数据单一来源（InventoryList / InventoryRecord 共用）
 *
 * 出入库登记扣减/增加的必须是同一份数组，
 * 否则库存列表页看不到登记页的库存变化（数据分叉缺陷）。
 */

export const mockMaterials = [
  { name: '番茄种子', category: '种子', spec: '100g/袋', unit: '袋', stock: 120, threshold: 30 },
  { name: '复合肥', category: '化肥', spec: '25kg/袋', unit: '袋', stock: 45, threshold: 50 },
  { name: '尿素', category: '化肥', spec: '50kg/袋', unit: '袋', stock: 80, threshold: 20 },
  { name: '吡虫啉', category: '农药', spec: '500ml/瓶', unit: '瓶', stock: 12, threshold: 10 },
  { name: '多菌灵', category: '农药', spec: '1kg/袋', unit: '袋', stock: 6, threshold: 15 },
  { name: '黑色地膜', category: '地膜', spec: '1.2m×500m', unit: '卷', stock: 30, threshold: 8 }
]

/** 出入库流水（单源：登记页离开再返回不丢记录） */
export const mockInventoryRecords = [
  { time: '2026-05-20 09:00', type: '出库', material: '吡虫啉', qty: 5, party: '王工人', operator: '刘念' },
  { time: '2026-05-15 14:30', type: '入库', material: '复合肥', qty: 30, party: '农资商贸公司', operator: '戴佩利' },
  { time: '2026-05-10 10:00', type: '出库', material: '尿素', qty: 10, party: '张农户', operator: '刘念' }
]
