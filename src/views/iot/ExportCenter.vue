<!--
 页面：数据导出中心
 路由：/iot/export
 模块：物联网监测（成员B）—— 异步导出任务队列 + 下载中心

 导出说明：
 - 任务完成后点击“下载”，前端根据数据类型实时生成文件并触发浏览器下载；
 - 文件保存位置为浏览器默认下载目录（通常是 C:\Users\<用户名>\Downloads），
   若浏览器开启了“下载前询问保存位置”，则弹窗中选择的目录为准；
 - CSV 带 UTF-8 BOM，Excel 采用 Excel 可直接打开的 .xls（HTML 表格）格式。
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

      <el-alert
        class="tip"
        type="info"
        :closable="false"
        show-icon
        title="导出文件会保存到浏览器默认下载目录（通常为 C:\Users\<用户名>\Downloads）；若浏览器开启了“下载前询问保存位置”，请在弹出的窗口中选择目录。"
      />

      <el-table :data="pagedList" border stripe>
        <el-table-column prop="name" label="任务名称" min-width="160" />
        <el-table-column prop="type" label="数据类型" width="130" />
        <el-table-column label="格式" width="90">
          <template #default="{ row }">{{ row.format === 'Excel' ? 'Excel(.xls)' : 'CSV' }}</template>
        </el-table-column>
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
            <span v-else class="op-hint">处理中…</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="currentPage"
        class="pager"
        layout="total, prev, pager, next"
        :total="filteredList.length"
        :page-size="pageSize"
        background
      />
    </el-card>

    <el-dialog v-model="exportVisible" title="新建导出任务" width="520px">
      <el-form :model="exportForm" label-width="90px">
        <el-form-item label="任务名称">
          <el-input v-model="exportForm.name" placeholder="如：6 月环境监测数据" />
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
            <el-radio value="Excel">Excel(.xls)</el-radio>
            <el-radio value="CSV">CSV</el-radio>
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
import { ref, reactive, computed, watch, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { mockDevices, DEVICE_STATUS } from '@/mock/deviceData'
import { mockTasks, TASK_STATUS_TEXT } from '@/mock/taskData'
import { mockInventoryRecords } from '@/mock/inventoryData'

const statuses = ['排队中', '导出中', '已完成', '失败']
const query = reactive({ status: '' })

/* ========== 1. 任务队列 ========== */
const list = ref([
  { id: 1, name: '一号大棚5月环境数据', type: '环境监测数据', format: 'Excel', range: ['2026-05-01', '2026-05-31'], status: '已完成', progress: 100, time: '2026-06-01 10:00' },
  { id: 2, name: '全园区设备历史数据', type: '设备历史数据', format: 'CSV', range: [], status: '导出中', progress: 62, time: '2026-06-01 09:30' },
  { id: 3, name: '5月农事台账汇总', type: '农事台账', format: 'Excel', range: ['2026-05-01', '2026-05-31'], status: '排队中', progress: 0, time: '2026-06-01 09:00' },
  { id: 4, name: '4月库存出入库流水', type: '库存流水', format: 'CSV', range: ['2026-04-01', '2026-04-30'], status: '失败', progress: 30, time: '2026-05-31 16:00' }
])

const filteredList = computed(() => list.value.filter(i => !query.status || i.status === query.status))

const statusType = s => ({ 排队中: 'info', 导出中: 'warning', 已完成: 'success', 失败: 'danger' }[s] || 'info')

/* ========== 2. 任务进度模拟（排队 → 导出中 → 已完成） ========== */
let timer = null

const tick = () => {
  list.value.forEach((task) => {
    if (task.status === '排队中') {
      task.status = '导出中'
      task.progress = Math.max(task.progress, 5)
    } else if (task.status === '导出中') {
      // 每次推进 4~14%，模拟异步导出耗时
      task.progress = Math.min(100, task.progress + 4 + Math.floor(Math.random() * 11))
      if (task.progress >= 100) {
        task.progress = 100
        task.status = '已完成'
      }
    }
  })
}

onMounted(() => {
  timer = setInterval(tick, 500)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

/* ========== 3. 分页 ========== */
const currentPage = ref(1)
const pageSize = ref(10)
const pagedList = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})
watch(filteredList, () => {
  currentPage.value = 1
})

/* ========== 4. 新建任务 ========== */
const exportVisible = ref(false)
const exportForm = reactive({ name: '', type: '设备历史数据', range: [], format: 'Excel' })

const createTask = () => {
  if (!exportForm.name.trim()) {
    ElMessage.warning('请填写任务名称')
    return
  }
  list.value.unshift({
    id: Date.now(),
    name: exportForm.name.trim(),
    type: exportForm.type,
    format: exportForm.format,
    range: [...(exportForm.range || [])],
    status: '排队中',
    progress: 0,
    time: formatDateTime(new Date())
  })
  ElMessage.success('导出任务已提交到队列，完成后可点击下载')
  exportForm.name = ''
  exportVisible.value = false
}

const retry = (row) => {
  row.status = '排队中'
  row.progress = 0
  row.time = formatDateTime(new Date())
  ElMessage.success('已重新提交导出任务')
}

/* ========== 5. 真实导出（CSV / Excel） ========== */
const pad = (n) => String(n).padStart(2, '0')

const formatDateTime = (d) =>
  `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`

const toDate = (str) => {
  const [y, m, d] = String(str).slice(0, 10).split('-').map(Number)
  return new Date(y, (m || 1) - 1, d || 1)
}

const fmtDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`

/** 生成 [start, end] 之间的日期数组，最多 92 天，避免一次性导出过多数据 */
const eachDate = (start, end) => {
  const dates = []
  const cursor = toDate(start)
  const last = toDate(end)
  while (cursor <= last && dates.length < 92) {
    dates.push(fmtDate(cursor))
    cursor.setDate(cursor.getDate() + 1)
  }
  return dates
}

/** 默认时间范围：最近 7 天（含今天） */
const defaultRange = () => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 6)
  return [fmtDate(start), fmtDate(end)]
}

const inRange = (dateStr, range) => {
  if (!range || range.length !== 2) return true
  const d = String(dateStr).slice(0, 10)
  return d >= range[0].slice(0, 10) && d <= range[1].slice(0, 10)
}

/** 按数据类型组装表头与数据行 */
const buildDataset = (type, range) => {
  const hasRange = Array.isArray(range) && range.length === 2

  if (type === '设备历史数据') {
    return {
      header: ['设备编号', '设备名称', '设备类型', '所属地块', '设备状态', '接入时间', '最新温度(℃)', '最新湿度(%)', '上报时间'],
      rows: mockDevices.map((d) => [
        d.id,
        d.name,
        d.type,
        d.greenhouse,
        DEVICE_STATUS[d.status]?.text || d.status,
        d.accessTime,
        d.latest.temperature,
        d.latest.humidity,
        d.latest.time
      ])
    }
  }

  if (type === '环境监测数据') {
    const [start, end] = hasRange ? range : defaultRange()
    const dates = eachDate(start, end)
    const header = ['日期', '时间', '设备编号', '设备名称', '所属地块', '温度(℃)', '湿度(%)']
    const rows = []
    dates.forEach((date, dayIndex) => {
      mockDevices.forEach((device, deviceIndex) => {
        ;['08:00', '12:00', '16:00'].forEach((time, slot) => {
          // 用设备序号 + 日期序号 + 时段做确定性波动，保证同一任务每次导出内容一致
          const temperature = 20 + ((deviceIndex * 3 + dayIndex + slot * 2) % 10)
          const humidity = 55 + ((deviceIndex * 7 + dayIndex * 2 + slot * 3) % 25)
          rows.push([date, time, device.id, device.name, device.greenhouse, temperature, humidity])
        })
      })
    })
    return { header, rows }
  }

  if (type === '农事台账') {
    const rows = mockTasks
      .filter((t) => inRange(t.time, range))
      .map((t) => [
        t.code,
        t.name,
        t.parcel,
        t.park,
        t.worker,
        t.time,
        t.actualTime || '—',
        TASK_STATUS_TEXT[t.status] || t.status,
        t.clockin || '—',
        t.remark || '—'
      ])
    return {
      header: ['工单编号', '农事名称', '地块', '园区', '负责人', '计划日期', '完成日期', '状态', '打卡记录', '备注'],
      rows
    }
  }

  // 库存流水
  const rows = mockInventoryRecords
    .filter((r) => inRange(r.time, range))
    .map((r) => [r.time, r.type, r.material, r.qty, r.party, r.operator])
  return {
    header: ['时间', '类型', '农资名称', '数量', '往来单位/领用人', '操作人'],
    rows
  }
}

const escapeHtml = (value) =>
  String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')

const safeFileName = (name) => String(name).replace(/[\\/:*?"<>|]/g, '_')

/** 触发浏览器下载：文件落到浏览器默认下载目录 */
const saveBlob = (blob, fileName) => {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  // 延迟释放，避免部分浏览器在下载启动前就被回收
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

const download = (row) => {
  try {
    const { header, rows } = buildDataset(row.type, row.range)
    if (!rows.length) {
      ElMessage.warning('所选时间范围内没有可导出的数据，请调整时间范围')
      return
    }

    const baseName = safeFileName(`${row.name}_${fmtDate(new Date())}`)
    if (row.format === 'Excel') {
      // 生成 Excel 可直接打开的 .xls（HTML 表格），无需额外依赖
      const table = [
        '<html><head><meta charset="utf-8" /></head><body><table border="1">',
        `<tr>${header.map((h) => `<th>${escapeHtml(h)}</th>`).join('')}</tr>`,
        ...rows.map(
          (r) => `<tr>${r.map((c) => `<td>${escapeHtml(c)}</td>`).join('')}</tr>`
        ),
        '</table></body></html>'
      ].join('')
      const blob = new Blob(['\uFEFF' + table], { type: 'application/vnd.ms-excel;charset=utf-8' })
      saveBlob(blob, `${baseName}.xls`)
    } else {
      const csv =
        '\uFEFF' +
        [header, ...rows]
          .map((r) => r.map((c) => `"${String(c).replace(/"/g, '""')}"`).join(','))
          .join('\n')
      const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
      saveBlob(blob, `${baseName}.csv`)
    }

    ElMessage.success(`已导出 ${rows.length} 条数据，文件已保存到浏览器默认下载目录`)
  } catch (err) {
    ElMessage.error('导出失败：' + (err?.message || '未知错误'))
  }
}

const handleSearch = () => {
  ElMessage.success(`共匹配到 ${filteredList.value.length} 个导出任务`)
}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.tip { margin-bottom: 16px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.op-hint { color: #9ca3af; font-size: 12px; }
</style>
