<script setup>
/**
 * 主框架布局（Layout）—— 顶部悬浮灵动岛 + 沉浸式大圆角卡片
 *
 * 结构：
 * ┌──────────────────────────────────────────────┐
 * │        [ 悬浮胶囊导航栏 fixed top:24px ]        │
 * │                                              │
 * │   ┌────────────────────────────────────┐     │
 * │   │  内容区（max-width 1400px 居中）      │     │
 * │   │  <router-view> 子页面               │     │
 * │   └────────────────────────────────────┘     │
 * └──────────────────────────────────────────────┘
 *
 * 说明：已彻底移除左侧 <el-aside> 菜单，导航改为顶栏水平菜单。
 */
import { computed, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  Monitor,       // Logo 图标
  Search,        // 搜索框图标
  SwitchButton,  // 退出按钮图标
  UserFilled     // 默认头像图标
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

/* ========== 1. 顶部菜单 ========== */
/**
 * 菜单数据（暂时写死，后续可改为根据后端权限动态生成）
 * path 即路由路径，与 el-menu 的 index 一一对应
 */
const menus = [
  { path: '/dashboard', title: '工作台' },
  { path: '/device', title: '设备管理' },
  { path: '/analysis/trend', title: '环境分析' },
  { path: '/monitor', title: '视频监控' },
  {
    // GIS：园区地图 + 远端分支带来的图层配置
    path: '/gis',
    title: 'GIS地图',
    children: [
      { path: '/gis', title: '园区地图' },
      { path: '/gis/layers', title: '图层配置' }
    ]
  },
  {
    // 告警中心：总览 + 远端分支带来的规则 / 列表 / 处理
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
    // 生产农事（远端分支合入）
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
    // 农资管理（远端分支合入）
    path: '/inventory',
    title: '农资管理',
    children: [
      { path: '/inventory/list', title: '农资库存' },
      { path: '/inventory/record', title: '出入库登记' },
      { path: '/inventory/pesticide', title: '农药台账' }
    ]
  },
  {
    // 质量溯源（远端分支合入）
    path: '/trace',
    title: '质量溯源',
    children: [
      { path: '/trace/batches', title: '采收批次' },
      { path: '/trace/qrcode', title: '溯源码生成' },
      { path: '/trace/config', title: '溯源配置' },
      { path: '/trace/lab', title: '农残检测' }
    ]
  },
  {
    // 数据导出（远端分支合入）
    path: '/iot/export',
    title: '数据导出'
  },
  {
    // 一级分组：index 同样使用路径，与 el-menu-item 的约定保持一致
    path: '/system',
    title: '系统管理',
    children: [
      { path: '/system/user', title: '用户管理' },
      { path: '/system/role', title: '角色管理' },
      { path: '/system/log', title: '操作日志' },
      { path: '/system/dict', title: '字典管理' }
    ]
  }
]

/** 当前激活的菜单：直接取当前路由路径 */
const activeMenu = computed(() => route.path)

/** 菜单点击跳转 */
const handleMenuSelect = (path) => {
  router.push(path)
}

/* ========== 2. 顶栏搜索 ========== */
/** 顶栏搜索关键词（演示用，后续可接入全局搜索） */
const keyword = ref('')

/* ========== 3. 用户信息与退出登录 ========== */
/** 用户昵称：优先取仓库中的昵称，兜底显示用户名 */
const nickname = computed(
  () => userStore.userInfo?.nickname || userStore.userInfo?.username || '未登录'
)

/** 退出登录：二次确认后清空登录态并回到登录页 */
const handleLogout = async () => {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    userStore.logout() // 清除登录态并刷新页面，刷新后路由守卫会跳回登录页
  } catch {
    // 用户取消，什么都不做
  }
}

/* ========== 4. 导航横向滚动：鼠标拖拽 + 松手惯性 ========== */
/** 中间可滚动菜单容器的模板引用 */
const navRef = ref(null)

/** 是否正处于鼠标拖拽滚动中 */
let isDragging = false
/** 指针按下时的坐标与容器当时的滚动位置，两者相减即本次拖拽位移 */
let dragOriginX = 0
let dragOriginScroll = 0
/** 本次按下是否发生过有效拖拽（位移超阈值），用于抑制拖拽结束后的误点击 */
let hasDragged = false
/** 惯性动画帧 id，以及最近一次速度采样（px/ms） */
let inertiaFrame = 0
let lastPointerX = 0
let lastPointerTime = 0
let velocity = 0

/** 指针按下：只响应鼠标左键；触摸端交给浏览器原生惯性滚动，无需干预 */
const handleNavPointerDown = (event) => {
  if (event.pointerType !== 'mouse' || event.button !== 0) return

  isDragging = true
  hasDragged = false
  dragOriginX = event.clientX
  dragOriginScroll = navRef.value.scrollLeft
  lastPointerX = event.clientX
  lastPointerTime = performance.now()
  velocity = 0
  cancelAnimationFrame(inertiaFrame)

  // 监听挂在 window 上：指针移出导航区域仍可继续拖拽，并能在任意位置松手收尾
  window.addEventListener('pointermove', handleDragMove)
  window.addEventListener('pointerup', handleDragEnd)
  window.addEventListener('pointercancel', handleDragEnd)
}

/** 指针移动：按位移同步滚动位置，并采样瞬时速度供惯性使用 */
const handleDragMove = (event) => {
  if (!isDragging) return

  const deltaX = event.clientX - dragOriginX
  // 超过 4px 视为拖拽（而非普通点击），随后的 click 会被抑制
  if (Math.abs(deltaX) > 4) hasDragged = true
  navRef.value.scrollLeft = dragOriginScroll - deltaX

  const now = performance.now()
  const elapsed = now - lastPointerTime
  if (elapsed > 0) velocity = (event.clientX - lastPointerX) / elapsed
  lastPointerX = event.clientX
  lastPointerTime = now
}

/** 指针抬起：按最后速度做指数衰减滚动，形成松手后的惯性滑动效果 */
const handleDragEnd = () => {
  if (!isDragging) return
  isDragging = false
  window.removeEventListener('pointermove', handleDragMove)
  window.removeEventListener('pointerup', handleDragEnd)
  window.removeEventListener('pointercancel', handleDragEnd)

  // 按下后停顿较久才松手，视为「按住不动」，不触发惯性
  const idleTime = performance.now() - lastPointerTime
  let speed = idleTime > 100 ? 0 : velocity
  if (Math.abs(speed) < 0.05) return // 速度过小不启动惯性，避免松手后莫名滑动

  let last = performance.now()
  const step = (now) => {
    const elapsed = now - last
    last = now
    // 向手指运动的反方向补偿滚动：向右拖（速度为正）时减小 scrollLeft
    navRef.value.scrollLeft -= speed * elapsed
    // 按实际经过时间折算衰减，保证 60Hz / 144Hz 屏幕手感一致
    speed *= Math.pow(0.94, elapsed / 16.7)
    if (Math.abs(speed) > 0.02) {
      inertiaFrame = requestAnimationFrame(step)
    }
  }
  inertiaFrame = requestAnimationFrame(step)
}

/** 捕获阶段拦截拖拽结束后的 click，避免拖拽误触发菜单跳转 */
const handleNavClickCapture = (event) => {
  if (!hasDragged) return
  event.stopPropagation()
  event.preventDefault()
  hasDragged = false
}

onUnmounted(() => {
  // 组件卸载时清理全局监听与动画帧，防止内存泄漏
  isDragging = false
  window.removeEventListener('pointermove', handleDragMove)
  window.removeEventListener('pointerup', handleDragEnd)
  window.removeEventListener('pointercancel', handleDragEnd)
  cancelAnimationFrame(inertiaFrame)
})
</script>

<template>
  <div class="layout-container">
    <!-- ==================== 顶部：悬浮胶囊导航栏 ==================== -->
    <header class="floating-header">
      <!-- 左侧：方框 Logo + 系统名称 -->
      <div class="brand">
        <span class="brand-logo">
          <el-icon :size="20"><Monitor /></el-icon>
        </span>
        <span class="brand-name">智慧农业平台</span>
      </div>

      <!-- 中间：水平菜单导航（可横向滚动：鼠标拖拽 / 手指滑动 + 惯性） -->
      <nav
        ref="navRef"
        class="nav-menu"
        @pointerdown="handleNavPointerDown"
        @click.capture="handleNavClickCapture"
      >
        <el-menu
          mode="horizontal"
          :default-active="activeMenu"
          :ellipsis="false"
          @select="handleMenuSelect"
        >
          <template v-for="menu in menus" :key="menu.path">
            <!-- 带子菜单的一级项（如系统管理）：index 用路径，子项 index 即路由路径 -->
            <el-sub-menu v-if="menu.children" :index="menu.path">
              <template #title>{{ menu.title }}</template>
              <el-menu-item
                v-for="sub in menu.children"
                :key="sub.path"
                :index="sub.path"
              >
                {{ sub.title }}
              </el-menu-item>
            </el-sub-menu>

            <!-- 普通一级菜单 -->
            <el-menu-item v-else :index="menu.path">
              {{ menu.title }}
            </el-menu-item>
          </template>
        </el-menu>
      </nav>

      <!-- 右侧：搜索框 + 头像 + 退出按钮 -->
      <div class="header-actions">
        <el-input
          v-model="keyword"
          class="header-search"
          placeholder="搜索设备 / 任务"
          :prefix-icon="Search"
        />

        <!-- 头像：点击进入个人中心 -->
        <el-avatar
          :size="34"
          class="user-avatar"
          title="个人中心"
          @click="router.push('/profile')"
        >
          <el-icon v-if="!userStore.userInfo?.avatar" :size="18">
            <UserFilled />
          </el-icon>
        </el-avatar>

        <el-button class="logout-btn" :icon="SwitchButton" @click="handleLogout">
          <span class="logout-text">退出</span>
        </el-button>
      </div>
    </header>

    <!-- ==================== 内容区 ==================== -->
    <main class="main-content">
      <div class="page-container">
        <!-- 子路由出口：工作台、设备管理等页面 -->
        <router-view />

        <!-- 页脚：极简一行版权信息 -->
        <p class="page-footer">
          Copyright © 2026 智慧农业综合管理平台 · All Rights Reserved
        </p>
      </div>
    </main>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 整体容器：页面整体滚动，顶栏固定悬浮 ========== */
.layout-container {
  width: 100%;
  height: 100%;
  background-color: #f5f5f6; /* 极浅高级灰大背景 */
  overflow-y: auto;
}

/* ========== 顶部悬浮胶囊导航栏 ========== */
.floating-header {
  position: fixed;
  top: 24px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 999;

  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;

  width: min(1400px, calc(100% - 48px)); /* 与内容区最大宽度对齐 */
  height: 64px;
  padding: 0 12px 0 16px;

  background-color: #ffffff;
  border-radius: 50px; /* 超大胶囊圆角 */
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.08); /* 柔和悬浮阴影 */

  /* 左侧 Logo */
  .brand {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;

    .brand-logo {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 40px;
      height: 40px;
      border-radius: 12px;
      background-color: #ecfdf5;
      color: #10b981;
    }

    .brand-name {
      font-size: 16px;
      font-weight: 600;
      color: #111827;
      white-space: nowrap;
    }
  }

  /* 中间菜单容器：占满品牌区与操作区之间的剩余空间。
     已移除原有的绝对定位（固定位置）限制，改为可横向滚动的容器：
     PC 端鼠标按住拖拽、移动端手指滑动、触控板横扫均可滚动，
     空间不足时全部菜单项可通过滑动完整查看，不会被截断或隐藏。 */
  .nav-menu {
    flex: 1;
    min-width: 0; /* 允许收缩：空间不足时触发横向滚动，而不是把两侧品牌/操作区挤开 */

    display: flex;
    align-items: center;
    white-space: nowrap; /* 菜单文字不换行，保持单行胶囊形态 */

    overflow-x: auto;
    overflow-y: hidden;
    /* 隐藏横向滚动条，保持胶囊导航的极简视觉（拖拽 / 滑动 / 触控板横扫不受影响） */
    scrollbar-width: none;
    -ms-overflow-style: none;

    cursor: grab;
    user-select: none; /* 拖拽滚动时不要选中菜单文字 */

    &::-webkit-scrollbar {
      display: none;
    }

    /* 菜单整体：放得下时水平居中；放不下时靠左起始，可向右滑动查看剩余项 */
    .el-menu--horizontal {
      flex: none;
      margin: 0 auto;
    }

    /* 菜单项/下拉标题恢复可点击光标（容器整体是抓手光标，提示可拖拽） */
    .el-menu-item,
    .el-sub-menu__title {
      cursor: pointer;
    }
  }

  /* 右侧操作区 */
  .header-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;

    /* 浅灰底、无边框搜索框 */
    .header-search {
      width: 210px;

      :deep(.el-input__wrapper) {
        padding: 4px 14px;
        background-color: #f5f5f6;
        border-radius: 20px;
        box-shadow: none;
      }

      :deep(.el-input__inner) {
        color: #111827;
      }
    }

    /* 头像：浅绿底 + 绿色图标 */
    .user-avatar {
      background-color: #ecfdf5;
      color: #10b981;
      cursor: pointer;
      transition: box-shadow 0.2s;

      &:hover {
        box-shadow: 0 0 0 2px #a7f3d0;
      }
    }

    /* 退出按钮：无边框文字按钮，悬浮时浅灰底 */
    .logout-btn {
      padding: 8px 14px;
      border: none;
      border-radius: 20px;
      background-color: transparent;
      color: #4b5563;

      &:hover,
      &:focus {
        background-color: #f5f5f6;
        color: #111827;
      }
    }
  }
}

/* ========== 内容区：顶部留白防遮挡 + 居中最大宽度 ========== */
.main-content {
  padding: 120px 24px 32px; /* 顶栏 24 + 64 高度，留足 120px */
}

.page-container {
  width: 100%;
  max-width: 1400px;
  margin: 0 auto;
}

/* ========== 页脚 ========== */
.page-footer {
  margin-top: 24px;
  font-size: 12px;
  color: #9ca3af;
  text-align: center;
}

/* ========== 响应式：窄屏时收缩两侧内容，保证菜单始终居中且不重叠 ========== */
/* 中等宽度：搜索框让位给菜单 */
@media (max-width: 1280px) {
  .floating-header .header-actions .header-search {
    display: none;
  }
}

/* 窄屏：压缩菜单项内边距 + 退出按钮只留图标 */
@media (max-width: 1080px) {
  .floating-header {
    .nav-menu .el-menu--horizontal .el-menu-item {
      margin: 0 2px;
      padding: 0 10px;
      font-size: 13px;
    }

    .header-actions {
      gap: 6px;
    }

    .logout-btn .logout-text {
      display: none;
    }

    .logout-btn {
      padding: 8px 10px;
    }
  }
}

/* 更窄：只保留核心菜单项，避免溢出 */
@media (max-width: 860px) {
  .floating-header .brand .brand-name {
    display: none;
  }
}
</style>
