/**
 * 视频监控模块共享 Mock 数据（src/mock/cameraData.js）
 *
 * 使用方：
 * - src/views/monitor/index.vue 视频监控中心（目录树 + 分屏画面）
 *
 * 说明：
 * 1. 摄像头分组树从页面抽离为单源，结构与字段名保持不变：
 *    分组 id / name，摄像头子节点 id / name / online（true 在线 / false 离线）；
 * 2. 页面侧搜索过滤为 computed 派生（map/filter 生成新数组），不原地修改本数组；
 * 3. 接入真实接口后，用接口返回替换本模块导出内容即可，页面侧无需改动。
 */

/** 摄像头分组树：每个分组下挂具体摄像头，摄像头带 id / 名称 / 在线状态 */
export const cameraGroups = [
  {
    id: 'g1',
    name: '1 号大棚',
    children: [
      { id: 'c1', name: '东侧摄像头', online: true },
      { id: 'c2', name: '西侧摄像头', online: true },
      { id: 'c3', name: '入口摄像头', online: true }
    ]
  },
  {
    id: 'g2',
    name: '2 号大棚',
    children: [
      { id: 'c4', name: '东侧摄像头', online: true },
      { id: 'c5', name: '西侧摄像头', online: false },
      { id: 'c6', name: '育苗区摄像头', online: true }
    ]
  },
  {
    id: 'g3',
    name: '3 号大棚',
    children: [
      { id: 'c7', name: '东侧摄像头', online: false },
      { id: 'c8', name: '西侧摄像头', online: true },
      { id: 'c9', name: '试验田摄像头', online: true }
    ]
  }
]
