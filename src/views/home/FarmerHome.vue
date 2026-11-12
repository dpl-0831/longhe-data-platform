<!--
 页面：普通农户专属首页（与超管工作台、主管首页完全差异化）
 路由：/home/farmer
 权责：仅展示本人名下地块与工单，无系统管理、无跨业务管理入口；
       操作按钮按 v-perm 指令控制（农户仅可执行工单打卡）。
-->
<template>
  <div class="page">
    <!-- 顶部：身份条 -->
    <el-card shadow="never" class="identity-bar">
      <div class="identity">
        <div>
          <h2 class="welcome">{{ greeting }}，{{ nickname }}</h2>
          <p class="desc">以下是您名下地块与今天的农事安排，打卡提交后由园区主管确认。</p>
        </div>
        <div class="badges">
          <el-tag type="warning" effect="plain">普通农户</el-tag>
          <el-tag type="info" effect="plain">仅本人数据</el-tag>
        </div>
      </div>
    </el-card>

    <!-- 我的指标 -->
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
      <!-- 我的地块 -->
      <el-col :span="10">
        <el-card shadow="never" class="block-card">
          <template #header>
            <div class="card-header">
              <span>我的地块</span>
              <el-button link type="primary" @click="$router.push('/farm/parcels')">全部地块</el-button>
            </div>
          </template>
          <div class="plot-item" v-for="p in plots" :key="p.name">
            <div class="plot-info">
              <span class="plot-name">{{ p.name }}</span>
              <span class="plot-crop">{{ p.crop }}</span>
            </div>
            <el-tag :type="p.status === '长势良好' ? 'success' : 'warning'" size="small">{{ p.status }}</el-tag>
          </div>
        </el-card>

        <el-card shadow="never" class="block-card">
          <template #header><span>快捷操作</span></template>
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
          <p class="tip">系统管理、人员与库存等管理功能对农户角色不可见。</p>
        </el-card>
      </el-col>

      <!-- 今天的工单 -->
      <el-col :span="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>我的今日工单</span>
              <el-button link type="primary" @click="$router.push('/farm/tasks')">工单执行</el-button>
            </div>
          </template>
          <el-table :data="myTasks" border stripe>
            <el-table-column prop="code" label="工单号" width="150" />
            <el-table-column prop="name" label="农事内容" width="150" />
            <el-table-column prop="parcel" label="地块" />
            <el-table-column prop="time" label="计划时间" width="110" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.status === '已完成' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status !== '已完成'"
                  link
                  type="primary"
                  v-perm="'task:clockin'"
                  @click="handleClockin(row)"
                >
                  打卡
                </el-button>
                <span v-else class="done-text">已打卡</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const nickname = computed(() => userStore.userInfo?.nickname || '农户')

const greeting = computed(() => {
  const h = new Date().getHours()
  return h < 12 ? '上午好' : h < 18 ? '下午好' : '晚上好'
})

const stats = [
  { label: '我的地块', value: 2 },
  { label: '待执行工单', value: 2 },
  { label: '本月已完成', value: 16 },
  { label: '我的告警', value: 1 }
]

/** 名下地块（数据范围隔离：仅本人） */
const plots = ref([
  { name: '一号温室大棚', crop: '番茄', status: '长势良好' },
  { name: '二号露天菜地', crop: '白菜', status: '需浇水' }
])

/** 仅本人的工单 */
const myTasks = ref([
  { code: 'GD-2026111201', name: '番茄施肥', parcel: '一号温室大棚', time: '11-12 上午', status: '进行中' },
  { code: 'GD-2026111202', name: '白菜浇水', parcel: '二号露天菜地', time: '11-12 下午', status: '待接单' },
  { code: 'GD-2026111103', name: '棚内巡检', parcel: '一号温室大棚', time: '11-11 上午', status: '已完成' }
])

/** 农户可访问的功能入口（与路由矩阵一致） */
const quickLinks = [
  { path: '/farm/parcels', title: '我的地块' },
  { path: '/farm/plans', title: '农事计划' },
  { path: '/farm/tasks', title: '工单执行' },
  { path: '/farm/ledger', title: '农事台账' },
  { path: '/alerts/list', title: '我的告警' }
]

/** 工单打卡（农户唯一业务操作权限 task:clockin） */
const handleClockin = (row) => {
  row.status = '已完成'
  ElMessage.success(`工单 ${row.code} 打卡成功，待主管确认`)
}
</script>

<style scoped>
.identity-bar { margin-bottom: 16px; }
.identity { display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap; }
.welcome { margin: 0 0 6px; font-size: 20px; color: #111827; }
.desc { margin: 0; font-size: 13px; color: #6b7280; }
.badges { display: flex; gap: 8px; }

.stat-row { margin-bottom: 16px; }
.stat { text-align: center; padding: 6px 0; }
.stat-num { font-size: 24px; font-weight: 700; color: #10B981; }
.stat-label { color: #909399; margin-top: 4px; font-size: 13px; }

.block-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }

.plot-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 4px;
  border-bottom: 1px solid #f0f0f0;
}
.plot-item:last-child { border-bottom: none; }
.plot-info { display: flex; align-items: center; gap: 10px; }
.plot-name { font-size: 14px; color: #111827; font-weight: 600; }
.plot-crop { font-size: 12px; color: #9ca3af; }

.quick-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.quick-btn { width: 100%; margin: 0 !important; }

.tip { margin: 12px 0 0; font-size: 12px; color: #9ca3af; }
.done-text { font-size: 13px; color: #9ca3af; }
</style>
