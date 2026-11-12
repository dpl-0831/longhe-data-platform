/**
 * 用户状态仓库（Pinia）
 *
 * 职责：
 * 1. 维护 token 与 userInfo（登录态），token 初始值从 localStorage 读取，实现登录态持久化；
 * 2. 提供 login 方法（模拟登录接口）：校验三角色演示账号，写入角色 role 与管辖范围 scope；
 * 3. 提供 logout / resetAuth 方法清除登录态；
 * 4. 提供 role 计算属性，供路由守卫、菜单过滤与 v-perm 指令统一读取。
 *
 * 三类角色账号（RBAC 演示）：
 *   admin     / admin123   → 超级管理员（全部园区）
 *   zy        / manager123 → 园区主管（管辖：示范一号园区）
 *   zhangsan  / farmer123  → 普通农户（所在：示范一号园区 · 一号温室大棚）
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { ROLE_HOME, ROLE_LABEL } from '@/utils/permission'

/** 模拟后端账号表：用户名 → 凭证与角色信息 */
const MOCK_ACCOUNTS = {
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
  }
}

export const useUserStore = defineStore('user', () => {
  // ========== state ==========
  /** 登录令牌：初始值从 localStorage 读取，刷新页面后登录态不丢失 */
  const token = ref(localStorage.getItem('token') || '')

  /** 当前用户信息（含 role 角色标识） */
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  // ========== getters ==========
  /** 是否已登录：以 token 是否存在为准 */
  const isLoggedIn = () => !!token.value

  /** 当前角色（无角色信息时返回空串，守卫会强制重新登录） */
  const role = computed(() => userInfo.value?.role || '')

  /** 角色中文名 */
  const roleName = computed(() => ROLE_LABEL[role.value] || '未知角色')

  /** 该角色登录后的专属首页 */
  const homePath = computed(() => ROLE_HOME[role.value] || '/login')

  // ========== actions ==========
  /**
   * 登录（模拟调用登录接口）
   * 1. 校验用户名与密码（不存在的账号或密码错误均抛出异常）；
   * 2. 成功后写入 token 与含角色的 userInfo，并持久化到 localStorage。
   * @param {string} username 用户名
   * @param {string} password 密码
   * @returns {Promise<object>} 用户信息
   */
  function login(username, password) {
    return new Promise((resolve, reject) => {
      setTimeout(() => {
        const account = MOCK_ACCOUNTS[username]
        if (!account) {
          reject(new Error('账号不存在，请使用演示账号登录'))
          return
        }
        if (account.password !== password) {
          reject(new Error('密码错误，请重新输入'))
          return
        }

        token.value = 'mock-token-' + Date.now()
        userInfo.value = {
          username,
          nickname: account.nickname,
          avatar: '',
          role: account.role,
          parks: account.parks,
          plots: account.plots
        }

        // 持久化到 localStorage
        localStorage.setItem('token', token.value)
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))

        resolve(userInfo.value)
      }, 600)
    })
  }

  /**
   * 仅清除登录态（不刷新页面）
   * 供 401 响应拦截器与守卫（角色缺失/失效场景）复用
   */
  function resetAuth() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  /** 退出登录：清除 token 并刷新页面 */
  function logout() {
    resetAuth()
    window.location.reload()
  }

  return { token, userInfo, role, roleName, homePath, isLoggedIn, login, resetAuth, logout }
})
