/**
 * 用户模块共享 Mock 数据（src/mock/userData.js）
 *
 * 说明：
 * 1. 用户管理页（system/user）与角色管理页（system/role）共用同一份用户数据，
 *    保证单一数据源；角色列表的「成员数量」直接按本数组 roles 字段统计，
 *    口径与用户管理页完全一致；
 * 2. 手机号统一为 11 位纯数字格式，匹配手机号校验规则 ^1[3-9]\d{9}$；
 * 3. 注意：页面侧删除用户请用 splice 修改本数组（不要 filter 重新赋值），
 *    保持数组引用稳定，角色页成员数量才能实时联动；
 * 4. 接入真实接口后，用接口返回替换本模块导出内容即可，页面侧无需改动。
 */

/**
 * 用户列表
 * 字段：id 用户 id / username 用户名 / name 姓名 / phone 手机号 /
 *       roles 所属角色（中文名数组，与角色管理页角色名一致） /
 *       enabled 状态（true 启用 / false 禁用） /
 *       password 密码（重置密码、编辑回填用） / createdAt 创建时间
 */
export const mockUsers = [
  {
    id: 1,
    username: 'admin',
    name: '系统管理员',
    phone: '13800138000',
    roles: ['超级管理员'],
    enabled: true,
    password: '123456',
    createdAt: '2025-01-06 10:20:35'
  },
  {
    id: 2,
    username: 'zhangwei',
    name: '张伟',
    phone: '13988881024',
    roles: ['园区主管'],
    enabled: true,
    password: '123456',
    createdAt: '2025-02-14 14:08:12'
  },
  {
    id: 3,
    username: 'lina',
    name: '李娜',
    phone: '13766665520',
    roles: ['技术员', '普通农户'],
    enabled: true,
    password: '123456',
    createdAt: '2025-03-02 09:45:27'
  },
  {
    id: 4,
    username: 'wangqiang',
    name: '王强',
    phone: '13522223344',
    roles: ['普通农户'],
    enabled: false,
    password: '123456',
    createdAt: '2025-04-18 16:32:50'
  },
  {
    id: 5,
    username: 'chenming',
    name: '陈明',
    phone: '13699998877',
    roles: ['技术员'],
    enabled: true,
    password: '123456',
    createdAt: '2025-06-09 11:15:08'
  },
  {
    id: 6,
    username: 'liuya',
    name: '刘洋',
    phone: '13355556677',
    roles: ['普通农户'],
    enabled: true,
    password: '123456',
    createdAt: '2025-08-21 15:27:44'
  }
]
