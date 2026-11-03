<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :span="6" v-for="s in stats" :key="s.label">
        <el-card shadow="never">
          <div class="stat">
            <div class="stat-num" :style="{ color: s.color }">{{ s.value }}</div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="mt">
      <template #header><span>成员B 负责模块快捷入口</span></template>
      <div class="grid">
        <div v-for="m in modules" :key="m.name" class="module-card" @click="router.push(m.path)">
          <div class="m-name">{{ m.name }}</div>
          <div class="m-desc">{{ m.desc }}</div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="mt">
      <template #header><span>最新告警滚动</span></template>
      <el-table :data="alerts" size="small">
        <el-table-column prop="time" label="时间" width="160" />
        <el-table-column prop="level" label="级别" width="80" />
        <el-table-column prop="content" label="内容" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

const stats = [
  { label: '地块总数', value: 68, color: '#409eff' },
  { label: '种植总面积(亩)', value: 1520, color: '#67c23a' },
  { label: '农资库存种类', value: 126, color: '#e6a23c' },
  { label: '未处理告警', value: 7, color: '#f56c6c' }
]

const modules = [
  { name: '生产农事', desc: '地块/计划/工单/台账/人员', path: '/farm/parcels' },
  { name: '农资管理', desc: '库存/出入库/农药台账', path: '/inventory/list' },
  { name: '质量溯源', desc: '批次/溯源码/检测', path: '/trace/batches' },
  { name: '告警中心', desc: '规则/消息/处置闭环', path: '/alerts/list' },
  { name: 'GIS图层', desc: '图层叠加控制', path: '/gis/layers' },
  { name: '数据导出', desc: '异步导出任务队列', path: '/iot/export' }
]

const alerts = [
  { time: '2026-06-01 14:20', level: '严重', content: '一号大棚空气温度达 38℃' },
  { time: '2026-06-01 13:05', level: '紧急', content: '三号大棚滴灌控制器离线' },
  { time: '2026-05-31 09:00', level: '一般', content: '多菌灵库存低于安全阈值' }
]
</script>

<style scoped>
.stat { text-align: center; padding: 8px 0; }
.stat-num { font-size: 28px; font-weight: 700; }
.stat-label { color: #909399; margin-top: 6px; font-size: 13px; }
.mt { margin-top: 16px; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 16px; }
.module-card { border: 1px solid #ebeef5; border-radius: 8px; padding: 16px; cursor: pointer; transition: all .2s; }
.module-card:hover { border-color: #409eff; box-shadow: 0 2px 8px rgba(0,0,0,.08); }
.m-name { font-weight: 700; color: #303133; }
.m-desc { font-size: 12px; color: #909399; margin-top: 6px; }
</style>