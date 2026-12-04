/**
 * 基于角色的访问控制（RBAC）核心模块
 *
 * 四类角色与权责边界（与需求说明书、体系结构设计、接口设计报告一致）：
 * 1. super_admin（超级管理员）：全系统所有功能完整访问与操作权限（路由矩阵为 null 表示全放行）；
 * 2. park_manager（园区主管）：仅开放管辖园区内的业务管理功能，
 *    禁止访问 /dashboard（跨园区全局总览）与 /system/*（全局系统配置）；
 * 3. farmer（普通农户）：仅可进入农户首页与执行类农事页面，
 *    完全屏蔽系统管理、设备、GIS、农资、溯源、导出等管理类入口；
 * 4. regulator（监管人员）：只读角色，仅可查阅农药使用台账、采收批次与农残检测报告，
 *    不可新增、修改、删除，也不可导出明细（对应接口报告中的只读权限）。
 *
 * 本模块为纯函数、零依赖（不引用 Vue / Pinia），
 * 便于被路由守卫、布局菜单、v-perm 指令以及单元测试直接复用。
 */

/** 角色枚举 */
export const ROLES = {
  SUPER_ADMIN: 'super_admin',
  PARK_MANAGER: 'park_manager',
  FARMER: 'farmer',
  REGULATOR: 'regulator'
}

/** 角色中文名（用于徽标、提示文案） */
export const ROLE_LABEL = {
  super_admin: '超级管理员',
  park_manager: '园区主管',
  farmer: '普通农户',
  regulator: '监管人员'
}

/** 各角色登录后的专属首页（互不相同） */
export const ROLE_HOME = {
  super_admin: '/dashboard', // 全局工作台（跨园区总览）
  park_manager: '/home/manager', // 园区主管首页（仅本园区）
  farmer: '/home/farmer', // 农户首页（我的地块与工单）
  regulator: '/inventory/pesticide' // 监管人员首页（农药使用台账只读查阅）
}

/**
 * 路由访问矩阵（精确路径，防前缀误放行）
 * null = 全部放行（仅超级管理员使用）
 * 白名单路由（/login、/h5/trace）与个人中心 /profile 不受矩阵约束，统一在 canAccess 内放行
 */
const ROUTE_MATRIX = {
  super_admin: null,

  park_manager: [
    '/home/manager',
    // 业务：设备 / 设备分组与策略 / 控制记录 / 维修工单 / 分析 / 监控 / GIS（仅园区地图，无图层配置）
    '/device', '/device/detail', '/device/groups', '/device/commands',
    '/device/repairs', '/analysis/trend', '/monitor', '/gis',
    // 告警：总览 / 列表 / 处理（无告警规则配置）
    '/alert', '/alerts/list', '/alerts/detail',
    // 生产农事（管辖园区内）
    '/farm/parcels', '/farm/parcels/edit',
    '/farm/plans', '/farm/plans/edit',
    '/farm/tasks', '/farm/ledger', '/farm/staff',
    // 农资 / 溯源 / 导出（业务范围）
    '/inventory/list', '/inventory/record', '/inventory/pesticide',
    '/trace/batches', '/trace/batches/edit', '/trace/qrcode',
    '/trace/config', '/trace/lab',
    '/iot/export'
  ],

  farmer: [
    '/home/farmer',
    // 执行层农事：只读业务页 + 工单执行 + 台账（无编辑/计划创建/人员管理）
    '/farm/parcels', '/farm/plans', '/farm/tasks', '/farm/ledger',
    // 仅查看自己地块的告警列表（无总览/规则/处置）
    '/alerts/list', '/alerts/detail',
    // 维修工单：被派单的农户可接单与完工反馈（无派单/验收）
    '/device/repairs'
  ],

  /* 监管人员：只读查阅农药台账、采收批次与农残检测报告，无任何写操作入口 */
  regulator: [
    '/inventory/pesticide',
    '/trace/batches',
    '/trace/lab'
  ]
}

/** 所有角色通用的个人中心（不涉及业务权限） */
const COMMON_ROUTES = ['/profile']

/**
 * 判断角色是否可访问某路径（路由守卫第二重校验）
 * @param {string} role 角色
 * @param {string} path 目标路径（不含 query）
 * @returns {boolean}
 */
export function canAccess(role, path) {
  if (!role || !ROLE_LABEL[role]) return false
  if (COMMON_ROUTES.includes(path)) return true
  const matrix = ROUTE_MATRIX[role]
  if (matrix === null) return true // 超级管理员全放行
  return matrix.includes(path)
}

/**
 * 按钮/操作级权限（同一页面内差异化操作入口）
 * null = 全部允许（超级管理员）
 */
const ACTION_MATRIX = {
  super_admin: null,
  park_manager: [
    'task:dispatch', 'task:redispatch', // 工单派发 / 改派
    'staff:create', 'staff:edit', // 人员新增 / 编辑
    'alert:handle', // 告警处置
    'device:control', // 设备远程控制
    'pesticide:recycle', // 农药台账：标记空瓶回收
    'batch:create', 'batch:edit', 'batch:delete', // 采收批次登记 / 编辑 / 删除
    'lab:create' // 农残检测结果录入
  ],
  farmer: [
    'task:clockin' // 仅工单执行打卡
  ],
  regulator: [] // 监管人员：只读，不具备任何写操作
}

/**
 * 判断角色是否具备某操作权限（v-perm 指令）
 * @param {string} role 角色
 * @param {string} action 操作标识
 * @returns {boolean}
 */
export function can(role, action) {
  if (!role || !ROLE_LABEL[role]) return false
  const matrix = ACTION_MATRIX[role]
  if (matrix === null) return true
  return matrix.includes(action)
}

/* ========== 角色菜单（与路由矩阵一一对应，保证菜单可见即可达） ========== */

/** 业务公共菜单块（主管与超管共享，农户不含） */
const DEV_MENUS = [
  { path: '/device', title: '设备管理' },
  { path: '/device/groups', title: '设备分组' },
  { path: '/device/commands', title: '控制记录' },
  { path: '/device/repairs', title: '维修工单' },
  { path: '/analysis/trend', title: '环境分析' },
  { path: '/monitor', title: '视频监控' }
]

const MENUS = {
  /* 超级管理员：全量菜单（含全局总览、图层配置、告警规则、系统管理） */
  super_admin: [
    { path: '/dashboard', title: '工作台' },
    ...DEV_MENUS,
    {
      path: '/gis',
      title: 'GIS地图',
      children: [
        { path: '/gis', title: '园区地图' },
        { path: '/gis/layers', title: '图层配置' }
      ]
    },
    {
      path: '/alert',
      title: '告警中心',
      children: [
        { path: '/alert', title: '告警总览' },
        { path: '/alerts/rules', title: '告警规则' },
        { path: '/alerts/list', title: '告警列表' },
        { path: '/alerts/detail', title: '告警处理' }
      ]
    },
    {
      path: '/farm',
      title: '生产农事',
      children: [
        { path: '/farm/parcels', title: '地块大棚' },
        { path: '/farm/plans', title: '农事计划' },
        { path: '/farm/tasks', title: '工单派发' },
        { path: '/farm/ledger', title: '农事台账' },
        { path: '/farm/staff', title: '人员管理' }
      ]
    },
    {
      path: '/inventory',
      title: '农资管理',
      children: [
        { path: '/inventory/list', title: '农资库存' },
        { path: '/inventory/record', title: '出入库登记' },
        { path: '/inventory/pesticide', title: '农药台账' }
      ]
    },
    {
      path: '/trace',
      title: '质量溯源',
      children: [
        { path: '/trace/batches', title: '采收批次' },
        { path: '/trace/qrcode', title: '溯源码生成' },
        { path: '/trace/config', title: '溯源配置' },
        { path: '/trace/lab', title: '农残检测' }
      ]
    },
    { path: '/iot/export', title: '数据导出' },
    {
      path: '/system',
      title: '系统管理',
      children: [
        { path: '/system/user', title: '用户管理' },
        { path: '/system/role', title: '角色管理' },
        { path: '/system/log', title: '操作日志' },
        { path: '/system/dict', title: '字典管理' },
        { path: '/system/config', title: '系统参数' },
        { path: '/system/thirdparty', title: '第三方配置' }
      ]
    }
  ],

  /* 园区主管：无跨园区工作台、无图层配置、无告警规则、无系统管理 */
  park_manager: [
    { path: '/home/manager', title: '主管首页' },
    ...DEV_MENUS,
    {
      path: '/gis',
      title: 'GIS地图',
      children: [{ path: '/gis', title: '园区地图' }]
    },
    {
      path: '/alert',
      title: '告警中心',
      children: [
        { path: '/alert', title: '告警总览' },
        { path: '/alerts/list', title: '告警列表' },
        { path: '/alerts/detail', title: '告警处理' }
      ]
    },
    {
      path: '/farm',
      title: '生产农事',
      children: [
        { path: '/farm/parcels', title: '地块大棚' },
        { path: '/farm/plans', title: '农事计划' },
        { path: '/farm/tasks', title: '工单派发' },
        { path: '/farm/ledger', title: '农事台账' },
        { path: '/farm/staff', title: '人员管理' }
      ]
    },
    {
      path: '/inventory',
      title: '农资管理',
      children: [
        { path: '/inventory/list', title: '农资库存' },
        { path: '/inventory/record', title: '出入库登记' },
        { path: '/inventory/pesticide', title: '农药台账' }
      ]
    },
    {
      path: '/trace',
      title: '质量溯源',
      children: [
        { path: '/trace/batches', title: '采收批次' },
        { path: '/trace/qrcode', title: '溯源码生成' },
        { path: '/trace/config', title: '溯源配置' },
        { path: '/trace/lab', title: '农残检测' }
      ]
    },
    { path: '/iot/export', title: '数据导出' }
  ],

  /* 普通农户：仅首页 + 执行层农事 + 我的告警，完全无系统管理入口 */
  farmer: [
    { path: '/home/farmer', title: '农户首页' },
    { path: '/farm/parcels', title: '我的地块' },
    { path: '/farm/plans', title: '农事计划' },
    { path: '/farm/tasks', title: '工单执行' },
    { path: '/farm/ledger', title: '农事台账' },
    { path: '/alerts/list', title: '我的告警' },
    { path: '/device/repairs', title: '维修工单' }
  ],

  /* 监管人员：仅三个只读页面，无写操作、无导出入口 */
  regulator: [
    { path: '/inventory/pesticide', title: '农药台账' },
    { path: '/trace/batches', title: '采收批次' },
    { path: '/trace/lab', title: '农残检测' }
  ]
}

/**
 * 获取角色对应的导航菜单
 * @param {string} role 角色
 * @returns {Array} 菜单数组（含 children 的为二级菜单）
 */
export function getMenus(role) {
  return MENUS[role] || []
}

/**
 * 数据范围（同一模块不同角色仅见管辖范围数据）
 * @param {string} role 角色
 * @returns {string[]|null} null=不限（全部园区）；数组=限定的园区列表
 */
export function getScopeParks(role) {
  if (role === ROLES.SUPER_ADMIN) return null
  if (role === ROLES.PARK_MANAGER) return ['示范一号园区']
  if (role === ROLES.REGULATOR) return ['示范一号园区'] // 监管人员：只读本园区台账
  return ['示范一号园区'] // 农户：仅所在园区（再按地块/负责人二次过滤）
}
