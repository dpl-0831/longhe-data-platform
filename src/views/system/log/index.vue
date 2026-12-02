<script setup>
/**
 * 操作日志（src/views/system/log/index.vue）
 *
 * 页面结构：
 * 1. 顶部搜索栏：操作人搜索 + 操作时间范围 + 查询 / 重置按钮；
 * 2. 日志表格：操作人 / IP 地址 / 操作内容 / 耗时 / 操作时间。
 */
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, RefreshLeft, Download } from '@element-plus/icons-vue'

/* ========== 0. 文案字典（单源） ========== */
/** 操作状态文案映射：表格展示与 CSV 导出统一引用，避免多处硬编码不一致 */
const LOG_STATUS_TEXT = { success: '成功', fail: '失败' }

/* ========== 1. Mock 日志数据 ========== */
const logList = ref([
  {
    id: 1,
    operator: '系统管理员',
    ip: '192.168.1.102',
    module: '系统管理',
    content: '新增用户「李娜」并分配角色「普通农户」',
    duration: 326,
    time: '2026-11-02 09:42:18',
    status: 'success'
  },
  {
    id: 2,
    operator: '张伟',
    ip: '192.168.1.88',
    module: '设备管理',
    content: '编辑设备「2号大棚土壤湿度传感器」的所属地块',
    duration: 187,
    time: '2026-11-02 09:31:05',
    status: 'success'
  },
  {
    id: 3,
    operator: '系统管理员',
    ip: '192.168.1.102',
    module: '角色权限',
    content: '保存角色「园区主管」的菜单权限配置',
    duration: 412,
    time: '2026-11-02 09:15:47',
    status: 'success'
  },
  {
    id: 4,
    operator: '王强',
    ip: '10.0.0.56',
    module: '登录认证',
    content: '登录失败：密码错误（第 3 次尝试）',
    duration: 95,
    time: '2026-11-02 08:58:22',
    status: 'fail'
  },
  {
    id: 5,
    operator: '李娜',
    ip: '10.0.0.31',
    module: '告警中心',
    content: '处理告警「1号大棚温度过高」，处理结果：已解决',
    duration: 268,
    time: '2026-11-02 08:46:10',
    status: 'success'
  },
  {
    id: 6,
    operator: '张伟',
    ip: '192.168.1.88',
    module: '设备管理',
    content: '删除设备「3号大棚光照传感器」',
    duration: 531,
    time: '2026-11-01 17:22:36',
    status: 'success'
  },
  {
    id: 7,
    operator: '系统管理员',
    ip: '192.168.1.102',
    module: '系统管理',
    content: '重置用户「王强」的登录密码',
    duration: 203,
    time: '2026-11-01 16:05:59',
    status: 'success'
  },
  {
    id: 8,
    operator: '陈明',
    ip: '10.0.0.44',
    module: '视频监控',
    content: '查看「1号大棚 - 东侧摄像头」实时画面',
    duration: 1542,
    time: '2026-11-01 15:47:12',
    status: 'success'
  },
  {
    id: 9,
    operator: '王强',
    ip: '10.0.0.56',
    module: '登录认证',
    content: '登录失败：账号已被禁用',
    duration: 68,
    time: '2026-11-01 14:33:48',
    status: 'fail'
  },
  {
    id: 10,
    operator: '李娜',
    ip: '10.0.0.31',
    module: '数据字典',
    content: '新增字典项「水稻」到分类「作物类型」',
    duration: 219,
    time: '2026-11-01 11:20:03',
    status: 'success'
  }
])

/* ========== 2. 搜索与筛选 ========== */
const query = reactive({
  operator: '',
  range: []
})

/** 过滤后的日志列表 */
const filteredLogs = computed(() => {
  const keyword = query.operator.trim().toLowerCase()
  const [start, end] = query.range || []

  return logList.value.filter((log) => {
    const matchKeyword =
      !keyword ||
      log.operator.toLowerCase().includes(keyword) ||
      log.ip.includes(keyword) ||
      log.content.toLowerCase().includes(keyword)

    // 按日期字符串比较（Mock 数据格式为 yyyy-MM-dd HH:mm:ss）
    const datePart = log.time.slice(0, 10)
    const matchStart = !start || datePart >= String(start).slice(0, 10)
    const matchEnd = !end || datePart <= String(end).slice(0, 10)

    return matchKeyword && matchStart && matchEnd
  })
})

/* ========== 3. 分页（computed + slice，本地模拟） ========== */
const currentPage = ref(1)
const pageSize = ref(10)

/** 当前页日志：必须基于过滤结果 slice，避免全量渲染 */
const pagedLogs = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredLogs.value.slice(start, start + pageSize.value)
})

/** 筛选条件变化后回到第一页，避免停留在超出范围的页码 */
watch(filteredLogs, () => {
  currentPage.value = 1
})

/** 查询（本地过滤已实时生效，这里仅给出反馈） */
const handleSearch = () => {
  ElMessage.success(`共匹配到 ${filteredLogs.value.length} 条日志`)
}

/** 重置筛选条件 */
const handleReset = () => {
  query.operator = ''
  query.range = []
  ElMessage.success('筛选条件已重置')
}

/** 导出当前筛选结果为 CSV */
const handleExport = () => {
  const header = ['操作人', 'IP 地址', '操作模块', '操作内容', '耗时(ms)', '操作时间', '状态']
  const rows = filteredLogs.value.map((log) => [
    log.operator,
    log.ip,
    log.module,
    log.content,
    log.duration,
    log.time,
    LOG_STATUS_TEXT[log.status] || log.status
  ])

  const csv =
    '\uFEFF' + // BOM，保证 Excel 正确识别中文
    [header, ...rows]
      .map((row) => row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(','))
      .join('\n')

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = '操作日志.csv'
  link.click()
  URL.revokeObjectURL(link.href)

  ElMessage.success('导出成功')
}
</script>

<template>
  <div class="log-page">
    <!-- ==================== 顶部搜索栏 ==================== -->
    <div class="search-bar">
      <div class="search-left">
        <!-- 按操作人 / IP / 内容搜索 -->
        <el-input
          v-model="query.operator"
          class="search-input"
          placeholder="搜索操作人 / IP / 内容"
          :prefix-icon="Search"
          clearable
        />

        <!-- 操作时间范围 -->
        <el-date-picker
          v-model="query.range"
          class="search-date"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          :clearable="true"
        />
      </div>

      <div class="search-right">
        <el-button class="query-btn" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button class="reset-btn" :icon="RefreshLeft" @click="handleReset">重置</el-button>
        <el-button class="export-btn" :icon="Download" @click="handleExport">导出</el-button>
      </div>
    </div>

    <!-- ==================== 日志表格卡片 ==================== -->
    <el-card class="table-card">
      <el-table :data="pagedLogs" stripe class="log-table">
        <el-table-column prop="operator" label="操作人" min-width="120" />

        <el-table-column prop="ip" label="IP 地址" min-width="130" />

        <el-table-column prop="module" label="操作模块" min-width="110">
          <template #default="{ row }">
            <span class="module-tag">{{ row.module }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="content" label="操作内容" min-width="300" show-overflow-tooltip />

        <el-table-column prop="duration" label="耗时" min-width="100" align="right">
          <template #default="{ row }">
            <span :class="['duration', { 'duration--slow': row.duration > 1000 }]">
              {{ row.duration }} ms
            </span>
          </template>
        </el-table-column>

        <el-table-column prop="time" label="操作时间" min-width="170" />

        <el-table-column label="状态" min-width="90">
          <template #default="{ row }">
            <span :class="['status-dot-wrap', `is-${row.status}`]">
              <span class="status-dot"></span>
              {{ LOG_STATUS_TEXT[row.status] || row.status }}
            </span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页：过滤结果 slice 后仅渲染当前页 -->
      <el-pagination
        v-if="filteredLogs.length"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        class="pager"
        layout="total, prev, pager, next"
        :total="filteredLogs.length"
        background
      />

      <!-- 空数据提示 -->
      <el-empty v-if="!filteredLogs.length" description="暂无符合条件的日志" :image-size="80" />
    </el-card>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.log-page {
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 顶部搜索栏 ========== */
.search-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.search-left,
.search-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

/* 浅灰底、无边框搜索框 */
.search-input {
  width: 260px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #ffffff;
    border-radius: 20px;
    box-shadow: 0 4px 14px rgba(0, 0, 0, 0.04);
  }
}

.search-date {
  :deep(.el-range-input) {
    background-color: transparent;
  }

  :deep(.el-range__wrapper) {
    padding: 4px 14px;
    background-color: #ffffff;
    border-radius: 20px;
    box-shadow: 0 4px 14px rgba(0, 0, 0, 0.04);
  }

  :deep(.el-range__separator) {
    color: #9ca3af;
  }
}

/* 查询：黑底白字胶囊 */
.query-btn {
  --el-button-text-color: #ffffff;
  --el-button-bg-color: #111827;
  --el-button-border-color: #111827;
  --el-button-hover-text-color: #ffffff;
  --el-button-hover-bg-color: #000000;
  --el-button-hover-border-color: #000000;

  padding: 10px 24px;
  border-radius: 22px;
  font-weight: 500;
}

.reset-btn,
.export-btn {
  padding: 10px 22px;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  background-color: #ffffff;
  color: #4b5563;

  &:hover {
    border-color: #10b981;
    color: #10b981;
  }
}

/* ========== 表格卡片 ========== */
.table-card {
  background-color: #ffffff;
  border: none;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);

  :deep(.el-card__body) {
    padding: 24px;
  }
}

/* 表格：无边框，仅横向分割线 */
.log-table {
  --el-table-border-color: transparent;
  --el-table-header-bg-color: #f8fafc;
  --el-table-row-hover-bg-color: #f8fafc;
  font-size: 14px;

  :deep(th.el-table__cell) {
    padding: 12px 8px;
    background-color: #f8fafc;
    color: #6b7280;
    font-weight: 500;
    border-bottom: 1px solid #f1f5f9;
  }

  :deep(td.el-table__cell) {
    padding: 14px 8px;
    color: #111827;
    border-bottom: 1px solid #f1f5f9;
  }

  :deep(.el-table__row--striped td.el-table__cell) {
    background-color: #fafafa;
  }
}

/* 操作模块标签 */
.module-tag {
  padding: 2px 8px;
  border-radius: 6px;
  background-color: #f3f4f6;
  color: #4b5563;
  font-size: 12px;
}

/* 耗时：超过 1s 标红提醒 */
.duration {
  color: #6b7280;
  font-variant-numeric: tabular-nums;

  &--slow {
    color: #ef4444;
  }
}

/* 分页器 */
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

/* 状态圆点 */
.status-dot-wrap {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;

  .status-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background-color: #10b981;
  }

  &.is-fail {
    color: #ef4444;

    .status-dot {
      background-color: #ef4444;
    }
  }

  &.is-success {
    color: #4b5563;
  }
}
</style>
