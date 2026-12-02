/**
 * 路由配置 —— 智慧农业综合管理平台
 *
 * 结构说明：
 * - /login        登录页（独立页面，不套主框架布局）
 * - /h5/trace     消费者扫码溯源页（独立免登录）
 * - /             主框架布局（Layout），其子路由渲染在布局的 <router-view> 中
 *
 * 子路由统一规范（全部页面一致）：
 * 1. 路径命名：小写 + 层级用 / 分隔，如 system/user、analysis/trend；
 * 2. name 命名：层级 PascalCase 拼接，如 SystemUser、AnalysisTrend；
 * 3. 组件引入：统一箭头函数懒加载 () => import('...')；
 * 4. meta 配置：只声明 title，用于浏览器标签页标题；
 * 5. 权限控制：统一由全局守卫按 token 校验，子路由不单独声明 requiresAuth。
 *
 * 子路由顺序与顶部菜单顺序保持一致：
 *   dashboard → device → device/detail → analysis/trend → monitor → gis → alert
 *   → farm/* → inventory/* → trace/* → alerts/* → gis/layers → iot/export
 *   → system/user → system/role → system/log → system/dict → profile
 *
 * 路由守卫：除 /login 与 /h5/trace 外的所有页面都需要登录（token 存在）才能访问。
 */
import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { canAccess } from '@/utils/permission'

const routes = [
  {
    path: '/login',
    name: 'Login',
    // 路由懒加载：只有访问到该页面时才加载对应组件
    component: () => import('@/views/login/index.vue'),
    meta: {
      title: '登录' // meta.title 用于设置浏览器标签页标题
    }
  },
  {
    // 消费者扫码溯源：独立页面，免登录（H5 端）
    path: '/h5/trace',
    name: 'TraceH5',
    component: () => import('@/views/h5/TraceH5.vue'),
    meta: {
      title: '产品溯源'
    }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'), // 主框架布局
    // 根路径按角色重定向：超管进全局工作台，其余进各自角色首页（避免守卫误报越权）
    redirect: () => {
      try {
        const userStore = useUserStore()
        if (userStore.role) return userStore.homePath
      } catch {
        // Pinia 尚未就绪时兜底进登录后默认页
      }
      return '/dashboard'
    },
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: {
          title: '工作台'
        }
      },
      /* ---------- 角色专属首页（与 /dashboard 完全差异化） ---------- */
      {
        path: 'home/manager',
        name: 'ManagerHome',
        component: () => import('@/views/home/ManagerHome.vue'),
        meta: {
          title: '园区主管首页'
        }
      },
      {
        path: 'home/farmer',
        name: 'FarmerHome',
        component: () => import('@/views/home/FarmerHome.vue'),
        meta: {
          title: '农户首页'
        }
      },
      {
        path: 'device',
        name: 'Device',
        component: () => import('@/views/device/index.vue'),
        meta: {
          title: '设备管理'
        }
      },
      {
        path: 'device/detail',
        name: 'DeviceDetail',
        component: () => import('@/views/device/detail.vue'),
        meta: {
          title: '设备详情'
        }
      },
      {
        path: 'device/groups',
        name: 'DeviceGroups',
        component: () => import('@/views/device/DeviceGroups.vue'),
        meta: {
          title: '设备分组'
        }
      },
      {
        path: 'device/commands',
        name: 'DeviceCommands',
        component: () => import('@/views/device/CommandRecords.vue'),
        meta: {
          title: '控制记录'
        }
      },
      {
        path: 'device/repairs',
        name: 'DeviceRepairs',
        component: () => import('@/views/device/RepairOrders.vue'),
        meta: {
          title: '维修工单'
        }
      },
      {
        path: 'analysis/trend',
        name: 'AnalysisTrend',
        component: () => import('@/views/analysis/trend.vue'),
        meta: {
          title: '环境分析'
        }
      },
      {
        path: 'monitor',
        name: 'Monitor',
        component: () => import('@/views/monitor/index.vue'),
        meta: {
          title: '视频监控'
        }
      },
      {
        path: 'gis',
        name: 'Gis',
        component: () => import('@/views/gis/index.vue'),
        meta: {
          title: 'GIS地图'
        }
      },
      {
        path: 'alert',
        name: 'Alert',
        component: () => import('@/views/alert/index.vue'),
        meta: {
          title: '告警中心'
        }
      },

      /* ---------- 生产农事（远端分支合入） ---------- */
      {
        path: 'farm/parcels',
        name: 'ParcelList',
        component: () => import('@/views/farm/ParcelList.vue'),
        meta: {
          title: '地块大棚列表'
        }
      },
      {
        path: 'farm/parcels/edit',
        name: 'ParcelEdit',
        component: () => import('@/views/farm/ParcelEdit.vue'),
        meta: {
          title: '地块编辑'
        }
      },
      {
        path: 'farm/plans',
        name: 'PlanList',
        component: () => import('@/views/farm/PlanList.vue'),
        meta: {
          title: '农事计划'
        }
      },
      {
        path: 'farm/plans/edit',
        name: 'PlanEdit',
        component: () => import('@/views/farm/PlanEdit.vue'),
        meta: {
          title: '创建农事计划'
        }
      },
      {
        path: 'farm/tasks',
        name: 'TaskDispatch',
        component: () => import('@/views/farm/TaskDispatch.vue'),
        meta: {
          title: '工单派发'
        }
      },
      {
        path: 'farm/ledger',
        name: 'FarmLedger',
        component: () => import('@/views/farm/FarmLedger.vue'),
        meta: {
          title: '农事台账'
        }
      },
      {
        path: 'farm/staff',
        name: 'StaffManage',
        component: () => import('@/views/farm/StaffManage.vue'),
        meta: {
          title: '人员管理'
        }
      },

      /* ---------- 农资管理（远端分支合入） ---------- */
      {
        path: 'inventory/list',
        name: 'InventoryList',
        component: () => import('@/views/inventory/InventoryList.vue'),
        meta: {
          title: '农资库存'
        }
      },
      {
        path: 'inventory/record',
        name: 'InventoryRecord',
        component: () => import('@/views/inventory/InventoryRecord.vue'),
        meta: {
          title: '出入库登记'
        }
      },
      {
        path: 'inventory/pesticide',
        name: 'PesticideLedger',
        component: () => import('@/views/inventory/PesticideLedger.vue'),
        meta: {
          title: '农药台账'
        }
      },

      /* ---------- 质量溯源（远端分支合入） ---------- */
      {
        path: 'trace/batches',
        name: 'BatchList',
        component: () => import('@/views/trace/BatchList.vue'),
        meta: {
          title: '采收批次'
        }
      },
      {
        path: 'trace/batches/edit',
        name: 'BatchEdit',
        component: () => import('@/views/trace/BatchEdit.vue'),
        meta: {
          title: '批次登记'
        }
      },
      {
        path: 'trace/qrcode',
        name: 'QrcodeGenerate',
        component: () => import('@/views/trace/QrcodeGenerate.vue'),
        meta: {
          title: '溯源码生成'
        }
      },
      {
        path: 'trace/config',
        name: 'TraceConfig',
        component: () => import('@/views/trace/TraceConfig.vue'),
        meta: {
          title: '溯源信息配置'
        }
      },
      {
        path: 'trace/lab',
        name: 'LabTest',
        component: () => import('@/views/trace/LabTest.vue'),
        meta: {
          title: '农残检测'
        }
      },

      /* ---------- 告警扩展（远端分支合入） ---------- */
      {
        path: 'alerts/rules',
        name: 'AlertRules',
        component: () => import('@/views/alerts/AlertRules.vue'),
        meta: {
          title: '告警规则'
        }
      },
      {
        path: 'alerts/list',
        name: 'AlertList',
        component: () => import('@/views/alerts/AlertList.vue'),
        meta: {
          title: '告警列表'
        }
      },
      {
        path: 'alerts/detail',
        name: 'AlertDetail',
        component: () => import('@/views/alerts/AlertDetail.vue'),
        meta: {
          title: '告警处理'
        }
      },

      /* ---------- GIS 图层与数据导出（远端分支合入） ---------- */
      {
        path: 'gis/layers',
        name: 'LayerManage',
        component: () => import('@/views/gis/LayerManage.vue'),
        meta: {
          title: '图层配置'
        }
      },
      {
        path: 'iot/export',
        name: 'ExportCenter',
        component: () => import('@/views/iot/ExportCenter.vue'),
        meta: {
          title: '数据导出中心'
        }
      },

      /* ---------- 系统管理 ---------- */
      {
        path: 'system/user',
        name: 'SystemUser',
        component: () => import('@/views/system/user/index.vue'),
        meta: {
          title: '用户管理'
        }
      },
      {
        path: 'system/role',
        name: 'SystemRole',
        component: () => import('@/views/system/role/index.vue'),
        meta: {
          title: '角色管理'
        }
      },
      {
        path: 'system/log',
        name: 'SystemLog',
        component: () => import('@/views/system/log/index.vue'),
        meta: {
          title: '操作日志'
        }
      },
      {
        path: 'system/dict',
        name: 'SystemDict',
        component: () => import('@/views/system/dict/index.vue'),
        meta: {
          title: '字典管理'
        }
      },
      {
        path: 'system/config',
        name: 'SystemConfig',
        component: () => import('@/views/system/config/index.vue'),
        meta: {
          title: '系统参数'
        }
      },
      {
        path: 'system/thirdparty',
        name: 'SystemThirdParty',
        component: () => import('@/views/system/thirdparty/index.vue'),
        meta: {
          title: '第三方配置'
        }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: {
          title: '个人中心'
        }
      }
    ]
  },
  // 404 兜底：匹配不到任何路由 → 回根路径，由角色重定向落到对应首页
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  // HTML5 History 模式（URL 中没有 #）
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

/**
 * 全局前置守卫（双重校验之第一重：路由层）
 * 判断逻辑：
 * 1. 白名单页面（/login、/h5/trace）直接放行；
 * 2. 没有 token 且不在白名单 → 强制跳转登录页（并记录来源地址）；
 * 3. 登录态存在但角色信息缺失 → 清除登录态并重新登录；
 * 4. 已有 token 却访问 /login → 按角色返回其专属首页，避免重复登录；
 * 5. 【越权拦截】按 canAccess(角色, 路径) 校验，
 *    直接输入 URL 访问非授权页面（如农户访问 /system/user）→ 弹回角色首页。
 */
const WHITE_LIST = ['/login', '/h5/trace']

router.beforeEach((to) => {
  const userStore = useUserStore()

  // 设置浏览器标签页标题
  document.title = to.meta.title
    ? `${to.meta.title} - 智慧农业综合管理平台`
    : '智慧农业综合管理平台'

  // 白名单页面免登录
  if (WHITE_LIST.includes(to.path)) {
    // 已登录访问登录页 → 按角色回各自专属首页
    if (userStore.token && userStore.role && to.path === '/login') {
      return { path: userStore.homePath }
    }
    return true
  }

  // 会话三重校验（签名/过期/角色白名单）：被篡改、已过期或伪造的本地存储一律视为未登录
  // 未登录访问受保护页面 → 拦截并跳转登录页
  if (!userStore.validateSession() || !userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  // 登录态存在但角色信息缺失（旧数据/被篡改）→ 清除并重新登录
  if (!userStore.role) {
    userStore.resetAuth()
    ElMessage.warning('登录信息已失效，请重新登录')
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  // 【越权校验】角色路由矩阵：访问非当前角色授权的页面 → 弹回角色专属首页
  if (!canAccess(userStore.role, to.path)) {
    ElMessage.warning(`当前角色「${userStore.roleName}」无权访问该页面，已返回角色首页`)
    return { path: userStore.homePath }
  }

  return true
})

export default router
