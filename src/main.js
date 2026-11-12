/**
 * 应用入口
 *
 * 职责：
 * 1. 创建 Vue 应用实例；
 * 2. 注册 Pinia（状态管理）；
 * 3. 注册 Vue Router（路由）；
 * 4. 全量注册 Element Plus 及其图标（后台管理系统按需优化收益不大，全量更省心）；
 * 5. 引入全局主题样式（农业绿）与 Element Plus 样式。
 */
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn' // Element Plus 中文语言包

import App from './App.vue'
import router from './router'
import { useUserStore } from '@/store/user'
import { can } from '@/utils/permission'
import './styles/index.scss' // 全局主题：注意要在 Element Plus 样式之后引入，保证覆盖生效

const app = createApp(App)

/* 统一注册所有图标组件：模板中可直接用 <el-icon><Fold /></el-icon> 等写法 */
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

/**
 * 操作级权限指令：v-perm="'task:dispatch'"
 * 元素挂载/更新时按当前角色的操作矩阵校验，无权限则直接移除 DOM，
 * 实现同一页面内不同角色的按钮/入口差异化（RBAC 第三层：按钮级）。
 */
app.directive('perm', {
  mounted(el, binding) {
    syncPerm(el, binding)
  },
  updated(el, binding) {
    syncPerm(el, binding)
  }
})

function syncPerm(el, binding) {
  const userStore = useUserStore()
  if (!can(userStore.role, binding.value)) {
    el.parentNode?.removeChild(el)
  }
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn }) // 启用中文语言包

app.mount('#app')
