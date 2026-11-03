import { createRouter, createWebHistory } from 'vue-router'
import Layout from '../layout/index.vue'

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue') },
  // 消费者扫码溯源（独立免登录）
  { path: '/h5/trace', name: 'TraceH5', component: () => import('../views/h5/TraceH5.vue') },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '工作台' } },
      // 生产农事
      { path: 'farm/parcels', name: 'ParcelList', component: () => import('../views/farm/ParcelList.vue'), meta: { title: '地块大棚列表' } },
      { path: 'farm/parcels/edit', name: 'ParcelEdit', component: () => import('../views/farm/ParcelEdit.vue'), meta: { title: '地块编辑' } },
      { path: 'farm/plans', name: 'PlanList', component: () => import('../views/farm/PlanList.vue'), meta: { title: '农事计划' } },
      { path: 'farm/plans/edit', name: 'PlanEdit', component: () => import('../views/farm/PlanEdit.vue'), meta: { title: '创建农事计划' } },
      { path: 'farm/tasks', name: 'TaskDispatch', component: () => import('../views/farm/TaskDispatch.vue'), meta: { title: '工单派发' } },
      { path: 'farm/ledger', name: 'FarmLedger', component: () => import('../views/farm/FarmLedger.vue'), meta: { title: '农事台账' } },
      { path: 'farm/staff', name: 'StaffManage', component: () => import('../views/farm/StaffManage.vue'), meta: { title: '人员管理' } },
      // 农资管理
      { path: 'inventory/list', name: 'InventoryList', component: () => import('../views/inventory/InventoryList.vue'), meta: { title: '农资库存' } },
      { path: 'inventory/record', name: 'InventoryRecord', component: () => import('../views/inventory/InventoryRecord.vue'), meta: { title: '出入库登记' } },
      { path: 'inventory/pesticide', name: 'PesticideLedger', component: () => import('../views/inventory/PesticideLedger.vue'), meta: { title: '农药台账' } },
      // 质量溯源
      { path: 'trace/batches', name: 'BatchList', component: () => import('../views/trace/BatchList.vue'), meta: { title: '采收批次' } },
      { path: 'trace/batches/edit', name: 'BatchEdit', component: () => import('../views/trace/BatchEdit.vue'), meta: { title: '批次登记' } },
      { path: 'trace/qrcode', name: 'QrcodeGenerate', component: () => import('../views/trace/QrcodeGenerate.vue'), meta: { title: '溯源码生成' } },
      { path: 'trace/config', name: 'TraceConfig', component: () => import('../views/trace/TraceConfig.vue'), meta: { title: '溯源信息配置' } },
      { path: 'trace/lab', name: 'LabTest', component: () => import('../views/trace/LabTest.vue'), meta: { title: '农残检测' } },
      // 告警中心
      { path: 'alerts/rules', name: 'AlertRules', component: () => import('../views/alerts/AlertRules.vue'), meta: { title: '告警规则' } },
      { path: 'alerts/list', name: 'AlertList', component: () => import('../views/alerts/AlertList.vue'), meta: { title: '告警列表' } },
      { path: 'alerts/detail', name: 'AlertDetail', component: () => import('../views/alerts/AlertDetail.vue'), meta: { title: '告警处理' } },
      // GIS
      { path: 'gis/layers', name: 'LayerManage', component: () => import('../views/gis/LayerManage.vue'), meta: { title: '图层配置' } },
      // 数据导出
      { path: 'iot/export', name: 'ExportCenter', component: () => import('../views/iot/ExportCenter.vue'), meta: { title: '数据导出中心' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router