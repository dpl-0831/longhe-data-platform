<!--
 页面：数据导出中心
 路由：/iot/export
 模块：物联网监测（成员B）—— 异步导出任务队列 + 下载中心
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="任务状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="s in statuses" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>异步导出任务队列</span>
          <el-button type="primary" @click="exportVisible = true">+ 新建导出任务</el-button>
        </div>
      </template>
      <el-table :data="filteredList" border stripe>
        <el-table-column prop="name" label="任务名称" min-width="160" />
        <el-table-column prop="type" label="数据类型" width="130" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="160">
          <template #default="{ row }">
            <el-progress :percentage="row.progress" :status="row.status === '失败' ? 'exception' : undefined" />
          </template>
        </el-table-column>
        <el-table-column prop="time" label="创建时间" width="160" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === '已完成'" link type="primary" @click="download(row)">下载</el-button>
            <el-button v-else-if="row.status === '失败'" link type="primary" @click="retry(row)">重试</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" layout="total, prev, pager, next" :total="filteredList.length" :page-size="10" background />
    </el-card>

    <el-dialog v-model="exportVisible" title="新建导出任务" width="520px">
      <el-form :model="exportForm" label-width="90px">
        <el-form-item label="任务名称">
          <el-input v-model="exportForm.name" />
        </el-form-item>
        <el-form-item label="数据类型">
          <el-select v-model="exportForm.type" style="width: 100%">
            <el-option label="设备历史数据" value="设备历史数据" />
            <el-option label="环境监测数据" value="环境监测数据" />
            <el-option label="农事台账" value="农事台账" />
            <el-option label="库存流水" value="库存流水" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker v-model="exportForm.range" type="daterange" value-format="YYYY-MM-DD"
            start-placeholder="开始" end-placeholder="结束" style="width: 100%" />
        </el-form-item>
        <el-form-item label="格式">
          <el-radio-group v-model="exportForm.format">
            <el-radio label="Excel">Excel(.xlsx)</el-radio>
            <el-radio label="CSV">CSV</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="exportVisible = false">取消</el-button>
        <el-button type="primary" @click="createTask">提交任务</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { mockDevices, DEVICE_STATUS } from '@/mock/deviceData'
import { mockTasks, TASK_STATUS_TEXT } from '@/mock/taskData'
import { mockInventoryRecords } from '@/mock/inventoryData'

const statuses = ['排队中', '导出中', '已完成', '失败']
const query = reactive({ status: '' })

const list = ref([
  { id: 1, name: '一号大棚5月环境数据', type: '环境监测数据', status: '已完成', progress: 100, time: '2026-06-01 10:00' },
  { id: 2, name: '全园区设备历史数据', type: '设备历史数据', status: '导出中', progress: 62, time: '2026-06-01 09:30' },
  { id: 3, name: '5月农事台账汇总', type: '农事台账', status: '排队中', progress: 0, time: '2026-06-01 09:00' },
  { id: 4, name: '4月库存出入库流水', type: '库存流水', status: '失败', progress: 30, time: '2026-05-31 16:00' }
])

const filteredList = computed(() => list.value.filter(i => !query.status || i.status === query.status))

const statusType = s => ({ 排队中: 'info', 导出中: 'warning', 已完成: 'success', 失败: 'danger' }[s] || 'info')

const exportVisible = ref(false)
const exportForm = reactive({ name: '', type: '设备历史数据', range: [], format: 'CSV' })

/** 各数据类型对应的行数据构造器（全部取自项目内 Mock 单一数据源） */
const DATASET_BUILDERS = {
  设备历史数据: () => ({
    headers: ['设备编号', '设备名称', 'MAC地址', '设备类型', '所属地块', '当前状态', '接入时间'],
    rows: mockDevices.map((d) => [
      d.id, d.name, d.mac, d.type, d.greenhouse,
      DEVICE_STATUS[d.status]?.text || d.status, d.accessTime
    ])
  }),
  环境监测数据: () => ({
    headers: ['设备编号', '设备名称', '所属地块', '温度(℃)', '湿度(%)', '上报时间'],
    rows: mockDevices.map((d) => [
      d.id, d.name, d.greenhouse, d.latest.temperature, d.latest.humidity, d.latest.time
    ])
  }),
  农事台账: () => ({
    headers: ['工单编号', '农事名称', '地块', '负责人', '状态', '计划日期', '完成日期'],
    rows: mockTasks.map((t) => [
      t.code, t.name, t.parcel, t.worker,
      TASK_STATUS_TEXT[t.status] || t.status, t.time, t.actualTime || '-'
    ])
  }),
  库存流水: () => ({
    headers: ['时间', '类型', '农资名称', '数量', '对方单位/领用人', '经办人'],
    rows: mockInventoryRecords.map((r) => [r.time, r.type, r.material, r.qty, r.party, r.operator])
  })
}

/** 行数据转 CSV（BOM 头保证 Excel 打开中文不乱码，字段统一双引号包裹并转义） */
const toCsv = (headers, rows) => {
  const escapeCell = (cell) => `"${String(cell ?? '').replace(/"/g, '""')}"`
  return '\uFEFF' + [headers, ...rows].map((row) => row.map(escapeCell).join(',')).join('\n')
}

/** 下载：按任务数据类型生成 CSV 文件并触发浏览器真实下载 */
const download = (row) => {
  const builder = DATASET_BUILDERS[row.type]
  if (!builder) {
    ElMessage.warning('该数据类型暂不支持下载')
    return
  }
  const { headers, rows } = builder()
  const blob = new Blob([toCsv(headers, rows)], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `${row.name}.csv`
  link.click()
  URL.revokeObjectURL(link.href)
  ElMessage.success(`已下载：${row.name}.csv`)
}

const retry = row => { row.status = '导出中'; row.progress = 0; ElMessage.success('已重新提交任务') }

const createTask = () => {
  if (!exportForm.name) {
    ElMessage.warning('请填写任务名称')
    return
  }
  list.value.unshift({
    id: Date.now(), name: exportForm.name, type: exportForm.type,
    status: '排队中', progress: 0, time: new Date().toLocaleString()
  })
  ElMessage.success('导出任务已提交到队列')
  exportVisible.value = false
}

const handleSearch = () => {}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>