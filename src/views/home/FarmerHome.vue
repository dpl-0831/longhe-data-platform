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
            <el-tag :type="p.status === '种植中' ? 'success' : 'warning'" size="small">{{ p.status }}</el-tag>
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
                <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status !== 'done'"
                  link
                  type="primary"
                  v-perm="'task:clockin'"
                  @click="openClockin(row)"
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

    <!-- 打卡弹窗：现场照片必填 + 农资消耗登记（与工单派发页共用） -->
    <ClockInDialog v-model="clockinVisible" :task="clockinTask" @confirmed="applyClockin" />
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { mockParcels } from '@/mock/parcelData'
import { mockTasks, TASK_STATUS_TEXT, TASK_STATUS_TYPE } from '@/mock/taskData'
import ClockInDialog from '@/components/ClockInDialog.vue'

const userStore = useUserStore()
const nickname = computed(() => userStore.userInfo?.nickname || '农户')

const greeting = computed(() => {
  const h = new Date().getHours()
  return h < 12 ? '上午好' : h < 18 ? '下午好' : '晚上好'
})

// 工单单源：与工单派发页共用 mock/taskData.js，打卡写回后两页状态一致
const taskList = ref(mockTasks)

// 地块档案单源：与地块列表/编辑页共用同一数组
const parcelList = ref(mockParcels)

/** 工单状态展示文案 / 标签颜色（枚举 → 中文） */
const statusText = s => TASK_STATUS_TEXT[s] || s
const statusType = s => TASK_STATUS_TYPE[s] || 'info'

/** 名下地块（数据范围隔离：仅本人），作物/状态取自地块档案单源 */
const scopePlots = userStore.userInfo?.plots || null
const plots = computed(() => {
  const names = scopePlots || []
  return names.map(name => {
    const parcel = parcelList.value.find(p => p.name === name)
    return {
      name,
      crop: parcel?.crop || '未建档',
      status: parcel?.status || '休耕'
    }
  })
})

/** 仅本人名下地块的工单（按计划时间倒序） */
const myTasks = computed(() =>
  taskList.value
    .filter(t => !scopePlots || scopePlots.includes(t.parcel))
    .slice()
    .sort((a, b) => b.time.localeCompare(a.time))
)

/** 指标实时计算：地块数 / 待执行 / 本月已完成（告警数据归告警模块，此处维持静态占位） */
const stats = computed(() => {
  const now = new Date()
  const ym = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
  return [
    { label: '我的地块', value: plots.value.length },
    { label: '待执行工单', value: myTasks.value.filter(t => t.status !== 'done').length },
    { label: '本月已完成', value: myTasks.value.filter(t => t.status === 'done' && String(t.actualTime || t.time).slice(0, 7) === ym).length },
    { label: '我的告警', value: 1 }
  ]
})

/** 农户可访问的功能入口（与路由矩阵一致） */
const quickLinks = [
  { path: '/farm/parcels', title: '我的地块' },
  { path: '/farm/plans', title: '农事计划' },
  { path: '/farm/tasks', title: '工单执行' },
  { path: '/farm/ledger', title: '农事台账' },
  { path: '/alerts/list', title: '我的告警' }
]

/** 打卡弹窗（现场照片必填 + 农资消耗登记） */
const clockinVisible = ref(false)
const clockinTask = ref(null)
const openClockin = (row) => {
  clockinTask.value = row
  clockinVisible.value = true
}

/** 打卡提交：写回共享任务数组，拍照与农资消耗同步落库 */
const applyClockin = (payload) => {
  const idx = taskList.value.findIndex((t) => t.id === payload.id)
  if (idx === -1) {
    ElMessage.error('工单不存在，打卡失败')
    return
  }
  Object.assign(taskList.value[idx], {
    status: 'done',
    actualTime: payload.actualTime,
    clockin: payload.clockin,
    clockinPhotos: payload.clockinPhotos,
    clockinMaterial: payload.clockinMaterial
  })
  ElMessage.success(`工单 ${taskList.value[idx].code} 打卡成功，待主管确认`)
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
