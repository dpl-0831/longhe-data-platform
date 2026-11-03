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
import { useUserStore } from '@/store/user'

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
    redirect: '/dashboard', // 访问根路径时重定向到工作台
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: {
          title: '工作台'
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
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: {
          title: '个人中心'
        }
      }
    ]
  },
  // 404 兜底：匹配不到任何路由时跳转到工作台
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  // HTML5 History 模式（URL 中没有 #）
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

/**
 * 全局前置守卫
 * 判断逻辑：
 * 1. 白名单页面（/login、/h5/trace）直接放行；
 * 2. 没有 token 且不在白名单 → 强制跳转登录页（并记录来源地址）；
 * 3. 已有 token 却访问 /login → 直接进入工作台，避免重复登录。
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
    // 已登录访问登录页 → 直接放行到工作台
    if (userStore.token && to.path === '/login') {
      return { path: '/dashboard' }
    }
    return true
  }

  // 未登录访问受保护页面 → 拦截并跳转登录页
  if (!userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  // 其余情况放行
  return true
})

export default router
