/**
 * 采收批次数据单一来源
 * （BatchList / LabTest / TraceConfig / QrcodeGenerate / TraceH5 共用）
 *
 * - mockBatches：批次主数据；
 * - batchNoList：批次号下拉选项（由主数据派生，新增/删除批次后调用 syncBatchNoList 同步各页）；
 * - traceSnapshots：消费者扫码 H5 的防篡改快照（按批次号索引）。
 */

export const mockBatches = [
  {
    id: 1, batchNo: 'PC-20260505-001', parcel: '草莓育苗棚', crop: '草莓', date: '2026-05-05', yield: 620, grade: '特级', lab: '已检测',
    // labRecord：最近一次农残检测结果（LabTest 录入时写回），未检测为 null
    labRecord: { item: '有机磷类农药残留', result: '合格', value: '0.02 mg/kg', standard: '≤0.5 mg/kg', tester: '质监科', date: '2026-05-06' },
    // published：是否已生成并发布溯源码；scanCount：消费者累计扫码量（统计卡片口径）
    published: true,
    scanCount: 862
  },
  {
    id: 2, batchNo: 'PC-20260520-002', parcel: '一号温室大棚', crop: '番茄', date: '2026-05-20', yield: 1500, grade: '一级', lab: '已检测',
    labRecord: { item: '菊酯类农药残留', result: '合格', value: '0.01 mg/kg', standard: '≤0.3 mg/kg', tester: '质监科', date: '2026-05-21' },
    published: true,
    scanCount: 425
  },
  { id: 3, batchNo: 'PC-20260601-003', parcel: '二号温室大棚', crop: '黄瓜', date: '2026-06-01', yield: 980, grade: '一级', lab: '未检测', labRecord: null, published: false, scanCount: 0 },
  { id: 4, batchNo: 'PC-20260515-004', parcel: '果园地块1号', crop: '柑橘', date: '2026-05-15', yield: 2400, grade: '二级', lab: '未检测', labRecord: null, published: false, scanCount: 0 }
]

/** 批次号下拉选项（派生，勿在页面内再硬编码） */
export const batchNoList = mockBatches.map((b) => b.batchNo)

/**
 * 重建批次号下拉选项（原地更新，保持各页已导入的数组引用有效）
 * 批次登记（BatchEdit 新增）或批次删除（BatchList）后必须调用，否则其他页下拉不同步
 */
export const syncBatchNoList = () => {
  batchNoList.splice(0, batchNoList.length, ...mockBatches.map((b) => b.batchNo))
}

/** 按批次号查找批次，未命中返回 null */
export const getBatchByCode = (code) =>
  mockBatches.find((b) => b.batchNo === String(code || '')) || null

/** 消费者溯源快照：按批次号索引（TraceH5 按 route.query.code 读取） */
export const traceSnapshots = {
  'PC-20260505-001': {
    product: '草莓',
    parcel: '草莓育苗棚',
    park: '园区A区',
    batchNo: 'PC-20260505-001',
    date: '2026-05-05',
    grade: '特级',
    records: [
      { time: '2026-02-20', text: '种苗定植，基质育苗' },
      { time: '2026-03-15', text: '滴灌施肥，追施水溶肥' },
      { time: '2026-04-10', text: '花期管理，环境控温控湿' },
      { time: '2026-05-05', text: '人工采收，分级装箱' }
    ],
    env: [
      { label: '温度', value: '22℃' },
      { label: '湿度', value: '68%' },
      { label: '光照', value: '18klx' },
      { label: 'CO₂', value: '420ppm' }
    ],
    lab: { item: '有机磷类农药残留', result: '合格', value: '0.02 mg/kg' }
  },
  'PC-20260520-002': {
    product: '番茄',
    parcel: '一号温室大棚',
    park: '园区A区',
    batchNo: 'PC-20260520-002',
    date: '2026-05-20',
    grade: '一级',
    records: [
      { time: '2026-03-01', text: '育苗定植，缓苗期管理' },
      { time: '2026-03-25', text: '追施水溶肥，滴灌补水' },
      { time: '2026-04-18', text: '整枝打杈，病虫害绿色防控' },
      { time: '2026-05-20', text: '成熟采收，分级装箱' }
    ],
    env: [
      { label: '温度', value: '26℃' },
      { label: '湿度', value: '62%' },
      { label: '光照', value: '21klx' },
      { label: 'CO₂', value: '460ppm' }
    ],
    lab: { item: '菊酯类农药残留', result: '合格', value: '0.01 mg/kg' }
  },
  'PC-20260601-003': {
    product: '黄瓜',
    parcel: '二号温室大棚',
    park: '园区A区',
    batchNo: 'PC-20260601-003',
    date: '2026-06-01',
    grade: '一级',
    records: [
      { time: '2026-03-15', text: '直播育苗，出苗期保温' },
      { time: '2026-04-05', text: '定植移栽，根外追肥' },
      { time: '2026-05-10', text: '搭架绑蔓，温湿度调控' },
      { time: '2026-06-01', text: '清晨采收，冷链装运' }
    ],
    env: [
      { label: '温度', value: '24℃' },
      { label: '湿度', value: '71%' },
      { label: '光照', value: '19klx' },
      { label: 'CO₂', value: '430ppm' }
    ],
    lab: { item: '有机磷类农药残留', result: '待检测', value: '-' }
  },
  'PC-20260515-004': {
    product: '柑橘',
    parcel: '果园地块1号',
    park: '园区C区',
    batchNo: 'PC-20260515-004',
    date: '2026-05-15',
    grade: '二级',
    records: [
      { time: '2025-03-01', text: '春梢萌发，疏花疏果' },
      { time: '2025-08-20', text: '膨果期追肥，防旱排涝' },
      { time: '2026-03-10', text: '春季管护，病虫监测' },
      { time: '2026-05-15', text: '分批采收，商品化处理' }
    ],
    env: [
      { label: '温度', value: '25℃' },
      { label: '湿度', value: '65%' },
      { label: '光照', value: '23klx' },
      { label: 'CO₂', value: '410ppm' }
    ],
    lab: { item: '有机磷类农药残留', result: '待检测', value: '-' }
  }
}
