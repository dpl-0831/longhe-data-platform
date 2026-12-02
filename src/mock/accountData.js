/**
 * 系统登录账号单一来源（src/mock/accountData.js）
 *
 * 用途：
 * 1. store/user.js 的登录校验（开发环境演示账号）；
 * 2. 告警派单、维修派单的「处理人」下拉——只能选择能登录本系统的账号，
 *    而不是员工档案 farm_staff（员工未开通账号无法自助反馈）。
 *
 * 字段：password 演示密码 / role 角色枚举 / nickname 展示名 / parks 管辖园区 / plots 名下地块
 */
import { ROLE_LABEL } from '@/utils/permission'

export const DEMO_ACCOUNTS = {
  admin: {
    password: 'admin123',
    role: 'super_admin',
    nickname: '超级管理员·陈总',
    parks: null, // null = 不限园区（全局）
    plots: null
  },
  zy: {
    password: 'manager123',
    role: 'park_manager',
    nickname: '园区主管·王管理',
    parks: ['示范一号园区'], // 仅管辖园区
    plots: null
  },
  zhangsan: {
    password: 'farmer123',
    role: 'farmer',
    nickname: '农户·张大山',
    parks: ['示范一号园区'],
    plots: ['一号温室大棚', '二号露天菜地'] // 名下地块
  },
  jianguan: {
    password: 'regulator123',
    role: 'regulator',
    nickname: '监管员·李监管',
    parks: ['示范一号园区'], // 只读本园区台账
    plots: null
  }
}

/** 可被派单/处理工单的角色：监管人员只读，不参与派单 */
const DISPATCHABLE_ROLES = ['super_admin', 'park_manager', 'farmer']

/**
 * 可派单的处理人列表（登录账号）
 * @returns {Array<{username: string, nickname: string, role: string, roleLabel: string, label: string}>}
 */
export const getLoginUsers = () =>
  Object.entries(DEMO_ACCOUNTS)
    .filter(([, account]) => DISPATCHABLE_ROLES.includes(account.role))
    .map(([username, account]) => ({
      username,
      nickname: account.nickname,
      role: account.role,
      roleLabel: ROLE_LABEL[account.role] || account.role,
      label: `${account.nickname}（${ROLE_LABEL[account.role] || account.role}）`
    }))
