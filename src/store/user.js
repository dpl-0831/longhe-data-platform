/**
 * 用户状态仓库（Pinia）
 *
 * 职责：
 * 1. 维护 token 与 userInfo（登录态），token 初始值从 localStorage 读取，实现登录态持久化；
 * 2. 提供 login 方法（模拟登录接口，成功后同时写入 state 与 localStorage）；
 * 3. 提供 logout 方法（清除 token 并刷新页面）；
 * 4. 提供 resetAuth 方法（仅清除登录态、不刷新页面），供 Axios 401 拦截器复用。
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  // ========== state ==========
  /** 登录令牌：初始值从 localStorage 读取，刷新页面后登录态不丢失 */
  const token = ref(localStorage.getItem('token') || '')

  /** 当前用户信息 */
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  // ========== getters ==========
  /** 是否已登录：以 token 是否存在为准 */
  const isLoggedIn = () => !!token.value

  // ========== actions ==========
  /**
   * 登录（模拟调用登录接口）
   * 成功后将 token 写入 state 与 localStorage，模拟接口耗时 1 秒
   * @param {string} username 用户名
   * @returns {Promise}
   */
  function login(username) {
    return new Promise((resolve) => {
      setTimeout(() => {
        token.value = 'mock-token-' + Date.now()
        userInfo.value = {
          username,
          nickname: '农场管理员',
          avatar: ''
        }

        // 持久化到 localStorage
        localStorage.setItem('token', token.value)
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))

        resolve()
      }, 1000)
    })
  }

  /**
   * 仅清除登录态（不刷新页面）
   * 供 401 响应拦截器复用，避免拦截器里触发整页刷新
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

  return { token, userInfo, isLoggedIn, login, resetAuth, logout }
})
