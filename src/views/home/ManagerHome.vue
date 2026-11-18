<!--
 页面：园区主管专属首页（与超管 /dashboard、农户首页完全差异化）
 路由：/home/manager
 权责：仅展示管辖园区（示范一号园区）范围内的数据与业务入口，
       不含跨园区总览、系统管理等全局配置入口。
-->
<template>
  <div class="page">
    <!-- 顶部：角色与园区身份条 -->
    <el-card shadow="never" class="identity-bar">
      <div class="identity">
        <div>
          <h2 class="welcome">{{ greeting }}，{{ nickname }}</h2>
          <p class="desc">您正在管理 <strong>{{ park }}</strong> 的生产业务，页面数据与入口均为本园区范围。</p>
        </div>
        <div class="badges">
          <el-tag type="success" effect="plain">园区主管</el-tag>
          <el-tag type="info" effect="plain">管辖：{{ park }}</el-tag>
        </div>
      </div>
    </el-card>

    <!-- 本园区核心指标 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="s in stats" :key="s.label">
        <el-card shadow="never">
          <div class="stat">
            <div class="stat-num">{{ s.value }}</div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <!-- 本园区告警（数据范围隔离：只含本园区） -->
      <el-col :span="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>本园区待处理告警</span>
              <el-button link type="primary" @click="$router.push('/alerts/list')">查看全部</el-button>
            </div>
          </template>
          <el-table :data="alerts" border stripe>
            <el-table-column prop="time" label="时间" width="130" />
            <el-table-column prop="target" label="对象" width="140" />
            <el-table-column prop="content" label="告警内容" />
            <el-table-column label="级别" width="80">
              <template #default="{ row }">
                <el-tooltip :content="levelMeta(row.level).text" placement="top">
                  <el-tag :type="levelMeta(row.level).tagColor" size="small">{{ levelMeta(row.level).name }}</el-tag>
                </el-tooltip>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" v-perm="'alert:handle'" @click="$router.push({ path: '/alerts/detail', query: { id: row.id } })">处置</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 本园区工单进度 + 业务快捷入口 -->
      <el-col :span="10">
        <el-card shadow="never" class="block-card">
          <template #header><span>本周工单进度</span></template>
          <div class="progress-item" v-for="t in tasks" :key="t.name">
            <span class="progress-name">{{ t.name }}</span>
            <el-progress :percentage="t.pct" :stroke-width="10" />
          </div>
        </el-card>

        <el-card shadow="never" class="block-card">
          <template #header><span>业务快捷入口</span></template>
          <div class="quick-grid">
            <el-button
              v-for="q in quickLinks"
              :key="q.path"
              class="quick-btn"
              @click="$router.push(q.path)"
            >
              {{ q.title }}
            </el-button>
          </div>
          <p class="tip">系统管理、告警规则、图层配置等全局设置仅超级管理员可见。</p>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const nickname = computed(() => userStore.userInfo?.nickname || '园区主管')
/** 管辖园区（来自登录角色信息，非本页写死） */
const park = computed(() => userStore.userInfo?.parks?.[0] || '示范一号园区')

const greeting = computed(() => {
  const h = new Date().getHours()
  return h < 12 ? '上午好' : h < 18 ? '下午好' : '晚上好'
})

/** 仅统计本园区数据（数据范围隔离演示） */
const stats = [
  { label: '设备在线（本园区）', value: '46 / 52' },
  { label: '待处理告警', value: 3 },
  { label: '在管地块', value: 8 },
  { label: '本周工单', value: 12 }
]

/** 本园区告警：全部归属示范一号园区（id 与 /alerts/detail 的 query.id 读取逻辑对应） */
const alerts = [
  { id: 1, time: '11-12 09:24', target: '一号温室大棚', content: '棚内温度 36.5℃ 超阈值', level: '紧急' },
  { id: 2, time: '11-12 08:10', target: '二号露天菜地', content: '土壤湿度低于 30%', level: '一般' },
  { id: 3, time: '11-11 17:42', target: '一号温室大棚', content: '病虫害识别置信度 92%', level: '紧急' }
]

/**
 * 告警等级映射（本页唯一口径，三级与告警模块保持一致）：
 * name 等级名 / tagColor el-tag 颜色 / text 处置提示文案
 */
const ALERT_LEVEL_MAP = {
  一般: { name: '一般', tagColor: 'info', text: '一般提示，可择期处理' },
  严重: { name: '严重', tagColor: 'warning', text: '请尽快安排处理' },
  紧急: { name: '紧急', tagColor: 'danger', text: '请立即处置' }
}

/** 读取等级映射（未知等级兜底为「一般」） */
const levelMeta = (level) => ALERT_LEVEL_MAP[level] || ALERT_LEVEL_MAP.一般

const tasks = [
  { name: '番茄施肥工单', pct: 100 },
  { name: '黄瓜定植工单', pct: 75 },
  { name: '水稻巡田工单', pct: 40 },
  { name: '草莓采收工单', pct: 20 }
]

/** 快捷入口仅指向本角色可访问的业务页面（与路由矩阵一致，不含系统管理） */
const quickLinks = [
  { path: '/device', title: '设备管理' },
  { path: '/farm/tasks', title: '工单派发' },
  { path: '/farm/staff', title: '人员管理' },
  { path: '/alert', title: '告警总览' },
  { path: '/gis', title: '园区地图' },
  { path: '/iot/export', title: '数据导出' }
]
</script>

<style scoped>
.identity-bar { margin-bottom: 16px; }
.identity { display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap; }
.welcome { margin: 0 0 6px; font-size: 20px; color: #111827; }
.desc { margin: 0; font-size: 13px; color: #6b7280; }
.desc strong { color: #10B981; }
.badges { display: flex; gap: 8px; }

.stat-row { margin-bottom: 16px; }
.stat { text-align: center; padding: 6px 0; }
.stat-num { font-size: 24px; font-weight: 700; color: #10B981; }
.stat-label { color: #909399; margin-top: 4px; font-size: 13px; }

.block-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.progress-item { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.progress-name { width: 100px; font-size: 13px; color: #374151; flex-shrink: 0; }
.el-progress { flex: 1; }

.quick-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.quick-btn { width: 100%; margin: 0 !important; }

.tip { margin: 12px 0 0; font-size: 12px; color: #9ca3af; }
</style>
