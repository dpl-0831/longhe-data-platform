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
import { computed, ref } from 'vue'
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

      <!-- 中间：水平菜单导航 -->
      <nav class="nav-menu">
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

  /* 中间菜单容器：绝对定位到灵动岛水平与垂直中点，不受两侧宽度差异影响 */
  .nav-menu {
    position: absolute;
    left: 50%;
    top: 50%;
    transform: translate(-50%, -50%);

    display: flex;
    align-items: center;
    justify-content: center;
    white-space: nowrap;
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
