/**
 * Axios 全局请求封装
 *
 * 能力：
 * 1. 统一 baseURL 与超时时间；
 * 2. 请求拦截：自动携带 Authorization: Bearer <token>；
 * 3. 响应拦截：统一 ElMessage 错误提示，401 时清除登录态并跳转登录页。
 *
 * 使用方式：
 *   import request from '@/utils/request'
 *   request.get('/devices') / request.post('/login', data)
 */
import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/store/user'

const service = axios.create({
  // 本地开发默认直连后端；公网部署时由构建注入 VITE_API_BASE（如 https://xxx/api/v1）
  baseURL: import.meta.env.VITE_API_BASE || 'http://localhost:8080/api/v1',
  timeout: 10000
})

/* ========== 请求拦截器 ========== */
service.interceptors.request.use(
  (config) => {
    // 注意：store 必须在拦截器内部获取，保证 Pinia 已完成安装
    const userStore = useUserStore()

    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
      // 安全审计修复项 #4：角色由服务端会话解析，不再由客户端通过 X-Role 头上报，
      // 避免本地篡改角色后被后端当作授权依据（RBAC 仅以令牌内的服务端身份为准）
    }
    return config
  },
  (error) => Promise.reject(error)
)

/* ========== 响应拦截器 ========== */
service.interceptors.response.use(
  // 成功响应：直接返回后端数据本体（response.data）
  (response) => response.data,
  (error) => {
    const status = error.response?.status

    // 401：登录态失效 → 清除 token 并跳转登录页
    if (status === 401) {
      // 登录接口的 401 表示「账号或密码错误」：不清理会话、不跳转、不在此提示，
      // 交由登录页 catch 展示后端业务 message（避免误提示为登录态失效）
      if (error.config?.url?.includes('/auth/login')) {
        return Promise.reject(error)
      }
      const userStore = useUserStore()
      userStore.resetAuth()
      ElMessage.error('登录状态已失效，请重新登录')
      router.replace({
        path: '/login',
        query: { redirect: router.currentRoute.value.fullPath }
      })
    } else if (status === 403) {
      // 403：角色越权 → 保留登录态，弹回当前角色专属首页
      const userStore = useUserStore()
      const message = error.response?.data?.message || '当前角色无权执行该操作'
      ElMessage.error(message)
      router.replace(userStore.homePath)
    } else {
      // 其他错误：优先取后端 message，其次取 axios 错误信息
      const message =
        error.response?.data?.message || error.message || '网络异常，请稍后重试'
      ElMessage.error(message)
    }

    return Promise.reject(error)
  }
)

export default service
