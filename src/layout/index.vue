<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">智慧农业平台</div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#001529"
        text-color="#a6adb4"
        active-text-color="#409eff"
      >
        <el-menu-item index="/dashboard">工作台</el-menu-item>

        <el-sub-menu index="farm">
          <template #title>生产农事</template>
          <el-menu-item index="/farm/parcels">地块大棚</el-menu-item>
          <el-menu-item index="/farm/plans">农事计划</el-menu-item>
          <el-menu-item index="/farm/tasks">工单派发</el-menu-item>
          <el-menu-item index="/farm/ledger">农事台账</el-menu-item>
          <el-menu-item index="/farm/staff">人员管理</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="inventory">
          <template #title>农资管理</template>
          <el-menu-item index="/inventory/list">农资库存</el-menu-item>
          <el-menu-item index="/inventory/record">出入库登记</el-menu-item>
          <el-menu-item index="/inventory/pesticide">农药台账</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="trace">
          <template #title>质量溯源</template>
          <el-menu-item index="/trace/batches">采收批次</el-menu-item>
          <el-menu-item index="/trace/qrcode">溯源码生成</el-menu-item>
          <el-menu-item index="/trace/config">溯源信息配置</el-menu-item>
          <el-menu-item index="/trace/lab">农残检测</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="alerts">
          <template #title>告警中心</template>
          <el-menu-item index="/alerts/rules">告警规则</el-menu-item>
          <el-menu-item index="/alerts/list">告警列表</el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/gis/layers">GIS 图层配置</el-menu-item>
        <el-menu-item index="/iot/export">数据导出中心</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <span class="title">{{ route.meta.title || '智慧农业综合管理平台' }}</span>
        <div class="header-right">
          <el-tag size="small">成员B · 前端</el-tag>
          <el-button link type="primary" @click="router.push('/login')">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #001529; }
.logo { height: 56px; line-height: 56px; text-align: center; color: #fff; font-size: 16px; font-weight: 700; }
.aside :deep(.el-menu) { border-right: none; }
.header { background: #fff; display: flex; align-items: center; justify-content: space-between; box-shadow: 0 1px 4px rgba(0,21,41,.08); }
.title { font-size: 16px; font-weight: 600; }
.header-right { display: flex; align-items: center; gap: 12px; }
.main { overflow: auto; }
</style>