/**
 * 用户状态仓库（Pinia）
 *
 * 职责：
 * 1. 维护登录态（会话载荷含 token、用户信息与过期时间），持久化到 localStorage；
 * 2. 提供 login 方法（模拟登录接口）：校验三角色演示账号，写入角色 role 与管辖范围 scope；
 * 3. 提供 logout / resetAuth 方法清除登录态；
 * 4. 提供 validateSession 供路由守卫做签名/过期/角色白名单三重校验，
 *    防止通过控制台伪造 localStorage 直接绕过身份验证（安全审计修复项 #1/#2）；
 * 5. 提供 verifyPassword 供修改密码时校验原密码（安全审计修复项 #7）。
 *
 * 安全设计说明：
 * - 会话载荷整体签名（防篡改）+ 8 小时过期（防永不过期）+ 角色白名单（防伪造越权角色）；
 * - 签名仅能防“直接改数”式本地篡改，属前端体验层加固；
 *   真正不可绕过的校验仍以后端签发/校验的令牌为准（后续接入真实接口时替换本模块）。
 *
 * 三类角色账号（RBAC 演示，仅开发环境注入，生产构建会被整体剔除，避免明文口令进构建产物）：
 *   admin     / admin123   → 超级管理员（全部园区）
 *   zy        / manager123 → 园区主管（管辖：示范一号园区）
 *   zhangsan  / farmer123  → 普通农户（所在：示范一号园区 · 一号温室大棚）
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { ROLE_HOME, ROLE_LABEL } from '@/utils/permission'

/** 模拟后端账号表：仅开发环境保留，生产构建中为常量空对象（安全审计修复项 #3） */
const MOCK_ACCOUNTS = import.meta.env.DEV
  ? {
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
  : {}

/** 会话有效期：8 小时，到期必须重新登录 */
const SESSION_TTL = 8 * 60 * 60 * 1000

/** 本地会话签名盐（提高本地直接改数的门槛，非服务端级密钥） */
const SIGN_SALT = 'agrismart::session::v1'

/** 角色白名单：载荷中的 role 必须是已知角色枚举，否则视为伪造会话 */
const VALID_ROLES = new Set(Object.keys(ROLE_LABEL))

/** localStorage 键名（登录态整体存 session，签名单独存 session_sig） */
const SESSION_KEY = 'session'
const SESSION_SIG_KEY = 'session_sig'
/** 旧版明文存储键名，加载时一并清理，避免旧格式残留被利用 */
const LEGACY_KEYS = ['token', 'userInfo']

/** FNV-1a 哈希：对会话载荷生成防篡改指纹 */
function fnv1a(str) {
  let hash = 0x811c9dc5
  for (let i = 0; i < str.length; i++) {
    hash ^= str.charCodeAt(i)
    hash = Math.imul(hash, 0x01000193) >>> 0
  }
  return hash.toString(16)
}

/** 生成会话签名：载荷序列化 + 盐 → 哈希 */
function signSession(payload) {
  return fnv1a(JSON.stringify(payload) + '|' + SIGN_SALT)
}

/**
 * 从 localStorage 读取并校验会话，三重校验任一不通过均返回 null：
 * 1. 签名一致（防篡改）；2. 未过期（防永不过期）；3. 角色在白名单内（防伪造越权角色）
 */
function loadSession() {
  try {
    const raw = localStorage.getItem(SESSION_KEY)
    const sig = localStorage.getItem(SESSION_SIG_KEY)
    if (!raw || !sig) return null
    const payload = JSON.parse(raw)
    if (!payload?.token || !payload?.role || !VALID_ROLES.has(payload.role)) return null
    if (!payload.exp || Date.now() >= payload.exp) return null
    if (signSession(payload) !== sig) return null
    return payload
  } catch {
    // 载荷被写坏 / 非 JSON → 一律视为无效会话
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  // ========== state ==========
  /** 启动时校验持久化会话，签名/过期/角色任一无效则登录态为空 */
  const initialSession = loadSession()

  /** 登录令牌：仅来自通过三重校验的会话载荷 */
  const token = ref(initialSession?.token || '')

  /** 当前用户信息（含 role 角色标识），与令牌同源自同一载荷 */
  const userInfo = ref(
    initialSession
      ? {
          username: initialSession.username,
          nickname: initialSession.nickname,
          avatar: initialSession.avatar,
          phone: initialSession.phone || '',
          email: initialSession.email || '',
          intro: initialSession.intro || '',
          role: initialSession.role,
          parks: initialSession.parks,
          plots: initialSession.plots
        }
      : null
  )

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
   * 2. 成功后生成带签名与过期时间的会话载荷，持久化到 localStorage。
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

        const profile = {
          username,
          nickname: account.nickname,
          avatar: '',
          role: account.role,
          parks: account.parks,
          plots: account.plots
        }
        // 会话载荷：令牌 + 用户信息 + 过期时间，整体参与签名
        const payload = {
          token: 'sess-' + Date.now() + '-' + Math.random().toString(36).slice(2, 10),
          ...profile,
          exp: Date.now() + SESSION_TTL
        }

        // 持久化到 localStorage（签名与载荷分开存放）
        localStorage.setItem(SESSION_KEY, JSON.stringify(payload))
        localStorage.setItem(SESSION_SIG_KEY, signSession(payload))

        token.value = payload.token
        userInfo.value = profile

        resolve(userInfo.value)
      }, 600)
    })
  }

  /**
   * 更新当前用户资料（个人中心「保存资料 / 更换头像」写回）
   * 1. 合并资料字段到内存 userInfo（顶栏昵称、头像读取本仓库，保存后自动同步）；
   * 2. 同步重写 localStorage 会话载荷并重新签名（沿用 login 的持久化写法），
   *    保证刷新页面后资料不丢失，且签名校验仍能通过。
   * @param {object} patch 资料字段（nickname / avatar / phone / email / intro 等）
   */
  function updateProfile(patch) {
    if (!userInfo.value || !patch) return
    userInfo.value = { ...userInfo.value, ...patch }

    // 持久化同步：载荷变化后必须重新签名，否则刷新时签名校验不通过会被判为篡改
    const raw = localStorage.getItem(SESSION_KEY)
    if (!raw) return
    try {
      const payload = { ...JSON.parse(raw), ...patch }
      localStorage.setItem(SESSION_KEY, JSON.stringify(payload))
      localStorage.setItem(SESSION_SIG_KEY, signSession(payload))
    } catch {
      // 载荷损坏时不动持久化，内存态仍生效（守卫校验失败会兜底重建会话）
    }
  }

  /**
   * 会话有效性校验（路由守卫每次导航调用）
   * 重新读取并校验签名/过期/角色白名单：
   * - 校验通过且令牌变化（例如重新登录）→ 同步内存态；
   * - 校验失败（被篡改/已过期/旧格式残留）→ 清除登录态并返回 false。
   * @returns {boolean} 会话是否有效
   */
  function validateSession() {
    const payload = loadSession()
    if (!payload) {
      resetAuth()
      return false
    }
    if (token.value !== payload.token) {
      token.value = payload.token
      userInfo.value = {
        username: payload.username,
        nickname: payload.nickname,
        avatar: payload.avatar,
        phone: payload.phone || '',
        email: payload.email || '',
        intro: payload.intro || '',
        role: payload.role,
        parks: payload.parks,
        plots: payload.plots
      }
    }
    return true
  }

  /**
   * 校验原密码（修改密码前置校验）
   * 生产环境演示账号表为空时，一律校验不通过（宁可拒绝也不放行）。
   * @param {string} username 当前登录用户名
   * @param {string} password 输入的原密码
   * @returns {boolean} 原密码是否正确
   */
  function verifyPassword(username, password) {
    const account = MOCK_ACCOUNTS[username]
    return !!account && account.password === password
  }

  /**
   * 仅清除登录态（不刷新页面）
   * 供 401 响应拦截器与守卫（会话失效场景）复用
   */
  function resetAuth() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem(SESSION_KEY)
    localStorage.removeItem(SESSION_SIG_KEY)
    // 一并清理旧版明文存储，避免残留键被利用
    LEGACY_KEYS.forEach((key) => localStorage.removeItem(key))
  }

  /** 退出登录：清除 token 并刷新页面 */
  function logout() {
    resetAuth()
    window.location.reload()
  }

  return {
    token,
    userInfo,
    role,
    roleName,
    homePath,
    isLoggedIn,
    login,
    updateProfile,
    validateSession,
    verifyPassword,
    resetAuth,
    logout
  }
})
