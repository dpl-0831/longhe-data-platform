<script setup>
/**
 * 告警中心（src/views/alert/index.vue）
 *
 * 页面结构：
 * 1. 顶部：状态切换（全部 / 未处理 / 已处理）+ 配置规则、导出数据按钮；
 * 2. 主体：告警列表卡片（设备名搜索、日期范围、级别筛选 + 表格）；
 * 3. 处理告警弹窗（只读信息 + 处理意见 / 处理结果）；
 * 4. 配置告警规则弹窗。
 */
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Setting, Download } from '@element-plus/icons-vue'

/* ========== 1. 字典配置 ========== */
/** 告警级别：文案 + 标签样式类 */
const levelMap = {
  urgent: { text: '紧急', className: 'level-tag--urgent' },
  serious: { text: '严重', className: 'level-tag--serious' },
  normal: { text: '一般', className: 'level-tag--normal' }
}

/** 设备下拉选项（处理规则弹窗使用） */
const deviceOptions = [
  '1 号大棚温湿度传感器',
  '2 号大棚水温湿度传感器',
  '3 号大棚气体传感器',
  '试验田灌溉控制器',
  '视频监控球机'
]

/** 处理结果选项 */
const resultOptions = ['已解决', '误报', '需现场维修']

/* ========== 2. Mock 告警数据 ========== */
const alarmList = ref([
  {
    id: 'ALM-20261102-01',
    content: '1 号大棚温度过高',
    device: '1 号大棚温湿度传感器',
    level: 'urgent',
    time: '2026-11-02 10:24:18',
    handled: false,
    abnormalValue: '温度 38.2℃（阈值 35℃）',
    opinion: '',
    result: ''
  },
  {
    id: 'ALM-20261102-02',
    content: '2 号大棚土壤过干',
    device: '2 号大棚水温湿度传感器',
    level: 'serious',
    time: '2026-11-02 09:46:05',
    handled: false,
    abnormalValue: '湿度 28%（阈值 40%）',
    opinion: '',
    result: ''
  },
  {
    id: 'ALM-20261102-03',
    content: '3 号大棚 CO₂ 浓度异常',
    device: '3 号大棚气体传感器',
    level: 'normal',
    time: '2026-11-02 09:12:33',
    handled: false,
    abnormalValue: 'CO₂ 320ppm（阈值 250ppm）',
    opinion: '',
    result: ''
  },
  {
    id: 'ALM-20261102-04',
    content: '试验田灌溉设备离线',
    device: '试验田灌溉控制器',
    level: 'urgent',
    time: '2026-11-02 08:58:47',
    handled: true,
    abnormalValue: '设备离线 32 分钟',
    opinion: '已重启网关，设备恢复连接',
    result: '已解决'
  },
  {
    id: 'ALM-20261101-01',
    content: '2 号大棚夜间湿度偏低',
    device: '2 号大棚水温湿度传感器',
    level: 'serious',
    time: '2026-11-01 23:10:12',
    handled: true,
    abnormalValue: '湿度 42%（阈值 50%）',
    opinion: '已调整加湿器启动阈值',
    result: '已解决'
  },
  {
    id: 'ALM-20261101-02',
    content: '1 号大棚光照不足',
    device: '1 号大棚温湿度传感器',
    level: 'normal',
    time: '2026-11-01 16:20:08',
    handled: true,
    abnormalValue: '光照 3200lux（阈值 5000lux）',
    opinion: '传感器被遮挡，现场已清理',
    result: '误报'
  },
  {
    id: 'ALM-20261101-03',
    content: '3 号大棚温度骤降',
    device: '3 号大棚气体传感器',
    level: 'serious',
    time: '2026-11-01 14:05:26',
    handled: false,
    abnormalValue: '温度 12.4℃（阈值 15℃）',
    opinion: '',
    result: ''
  },
  {
    id: 'ALM-20261101-04',
    content: '视频监控设备心跳丢失',
    device: '视频监控球机',
    level: 'normal',
    time: '2026-11-01 11:32:19',
    handled: true,
    abnormalValue: '心跳超时 90 秒',
    opinion: '安排运维人员现场检修',
    result: '需现场维修'
  }
])

/* ========== 3. 状态切换 + 筛选 ========== */
/** 当前状态页签：all / pending / handled */
const activeTab = ref('all')

const tabs = computed(() => [
  { label: '全部告警', value: 'all', count: alarmList.value.length },
  {
    label: '未处理',
    value: 'pending',
    count: alarmList.value.filter((item) => !item.handled).length
  },
  {
    label: '已处理',
    value: 'handled',
    count: alarmList.value.filter((item) => item.handled).length
  }
])

/** 工具栏查询条件 */
const query = reactive({
  keyword: '',
  dateRange: null, // ['YYYY-MM-DD', 'YYYY-MM-DD']
  level: ''
})

/** 表格展示数据：页签 + 设备名 + 日期范围 + 级别 */
const filteredAlarms = computed(() => {
  return alarmList.value.filter((item) => {
    // 页签
    const matchTab =
      activeTab.value === 'all' ||
      (activeTab.value === 'pending' && !item.handled) ||
      (activeTab.value === 'handled' && item.handled)

    // 设备名搜索
    const keyword = query.keyword.trim().toLowerCase()
    const matchKeyword = !keyword || item.device.toLowerCase().includes(keyword)

    // 日期范围（按日期部分比较）
    let matchDate = true
    if (query.dateRange && query.dateRange.length === 2) {
      const day = item.time.slice(0, 10)
      matchDate = day >= query.dateRange[0] && day <= query.dateRange[1]
    }

    // 级别
    const matchLevel = !query.level || item.level === query.level

    return matchTab && matchKeyword && matchDate && matchLevel
  })
})

/* ========== 4. 处理告警弹窗 ========== */
const processVisible = ref(false)
/** 弹窗模式：process 处理 / view 查看详情 */
const dialogMode = ref('process')
/** 当前操作的告警对象 */
const currentAlarm = ref(null)
/** 提交 Loading */
const submitting = ref(false)

const processFormRef = ref(null)
const processForm = reactive({
  opinion: '',
  result: ''
})

const processRules = {
  opinion: [{ required: true, message: '请填写处理意见', trigger: 'blur' }],
  result: [{ required: true, message: '请选择处理结果', trigger: 'change' }]
}

/** 打开处理弹窗 */
const openProcess = (row) => {
  dialogMode.value = 'process'
  currentAlarm.value = row
  processForm.opinion = ''
  // 默认选中最高频结果，减少漏选导致的校验失败
  processForm.result = '已解决'
  processVisible.value = true
  processFormRef.value?.clearValidate()
}

/** 打开详情弹窗（已处理记录） */
const openDetail = (row) => {
  dialogMode.value = 'view'
  currentAlarm.value = row
  processVisible.value = true
}

/** 提交处理：模拟 1 秒请求，成功后更新该条数据状态 */
const handleProcessSubmit = () => {
  processFormRef.value?.validate((valid) => {
    if (!valid) return

    submitting.value = true
    setTimeout(() => {
      const target = alarmList.value.find((item) => item.id === currentAlarm.value.id)
      if (target) {
        target.handled = true
        target.opinion = processForm.opinion
        target.result = processForm.result
      }
      submitting.value = false
      processVisible.value = false
      ElMessage.success('告警已处理')
    }, 1000)
  })
}

/* ========== 5. 配置告警规则弹窗 ========== */
const ruleVisible = ref(false)
const ruleFormRef = ref(null)

const ruleForm = reactive({
  device: '',
  metric: 'temperature',
  operator: 'gt',
  threshold: null,
  level: 'serious'
})

const ruleRules = {
  device: [{ required: true, message: '请选择设备', trigger: 'change' }],
  threshold: [{ required: true, message: '请输入阈值', trigger: 'change' }],
  level: [{ required: true, message: '请选择告警级别', trigger: 'change' }]
}

/** 打开规则弹窗 */
const openRuleDialog = () => {
  ruleVisible.value = true
  ruleFormRef.value?.clearValidate()
}

/** 保存规则（演示：仅提示成功） */
const handleSaveRule = () => {
  ruleFormRef.value?.validate((valid) => {
    if (!valid) return
    ruleVisible.value = false
    ElMessage.success('告警规则保存成功')
  })
}

/* ========== 6. 导出数据（CSV） ========== */
const handleExport = () => {
  const rows = filteredAlarms.value.map((item) => [
    item.content,
    item.device,
    levelMap[item.level].text,
    item.time,
    item.handled ? '已处理' : '未处理'
  ])

  const csv = '\uFEFF' + [
    '告警内容,所属设备,告警级别,发生时间,处理状态',
    ...rows.map((row) => row.map((cell) => `"${cell}"`).join(','))
  ].join('\n')

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = '告警数据.csv'
  link.click()
  URL.revokeObjectURL(link.href)

  ElMessage.success('导出成功')
}
</script>

<template>
  <div class="alert-page">
    <!-- ==================== 1. 顶部状态与操作区 ==================== -->
    <div class="top-bar">
      <!-- 左侧状态切换 -->
      <div class="status-tabs">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          class="tab-btn"
          :class="{ 'is-active': activeTab === tab.value }"
          @click="activeTab = tab.value"
        >
          {{ tab.label }}
          <span class="tab-count">{{ tab.count }}</span>
        </button>
      </div>

      <!-- 右侧操作按钮 -->
      <div class="top-actions">
        <el-button class="rule-btn" :icon="Setting" @click="openRuleDialog">
          配置告警规则
        </el-button>
        <el-button class="export-btn" :icon="Download" @click="handleExport">
          导出数据
        </el-button>
      </div>
    </div>

    <!-- ==================== 2. 告警列表卡片 ==================== -->
    <el-card class="list-card">
      <!-- 工具栏 -->
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          class="toolbar-search"
          placeholder="搜索所属设备"
          :prefix-icon="Search"
          clearable
        />

        <el-date-picker
          v-model="query.dateRange"
          class="toolbar-date"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          clearable
        />

        <el-select
          v-model="query.level"
          class="toolbar-select"
          placeholder="全部级别"
          clearable
        >
          <el-option label="一般" value="normal" />
          <el-option label="严重" value="serious" />
          <el-option label="紧急" value="urgent" />
        </el-select>
      </div>

      <!-- 告警表格 -->
      <el-table :data="filteredAlarms" stripe class="alert-table">
        <el-table-column prop="content" label="告警内容" min-width="200" />
        <el-table-column prop="device" label="所属设备" min-width="180" />

        <el-table-column label="告警级别" min-width="110">
          <template #default="{ row }">
            <el-tag
              class="level-tag"
              :class="levelMap[row.level].className"
              effect="plain"
            >
              {{ levelMap[row.level].text }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="time" label="发生时间" min-width="170" />

        <el-table-column label="处理状态" min-width="120">
          <template #default="{ row }">
            <span
              class="status-text"
              :class="row.handled ? 'is-handled' : 'is-pending'"
            >
              <span class="status-dot"></span>
              {{ row.handled ? '已处理' : '未处理' }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="!row.handled"
              link
              class="action-btn"
              @click="openProcess(row)"
            >
              处理
            </el-button>
            <el-button v-else link class="action-btn" @click="openDetail(row)">
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ==================== 3. 处理告警 / 告警详情弹窗 ==================== -->
    <el-dialog
      v-model="processVisible"
      :title="dialogMode === 'view' ? '告警详情' : '处理告警'"
      width="520px"
      class="alert-dialog"
      destroy-on-close
    >
      <!-- 上半部分：灰色只读信息 -->
      <div class="readonly-box">
        <div class="readonly-row">
          <span class="readonly-label">告警设备</span>
          <span class="readonly-value">{{ currentAlarm?.device }}</span>
        </div>
        <div class="readonly-row">
          <span class="readonly-label">告警时间</span>
          <span class="readonly-value">{{ currentAlarm?.time }}</span>
        </div>
        <div class="readonly-row">
          <span class="readonly-label">异常数值</span>
          <span class="readonly-value">{{ currentAlarm?.abnormalValue }}</span>
        </div>
      </div>

      <!-- 下半部分：管理员填写 -->
      <el-form
        v-if="dialogMode === 'process'"
        ref="processFormRef"
        :model="processForm"
        :rules="processRules"
        label-position="top"
        class="dialog-form"
      >
        <el-form-item label="处理意见" prop="opinion">
          <el-input
            v-model="processForm.opinion"
            type="textarea"
            :rows="4"
            placeholder="请填写处理意见，如：已远程开启通风设备"
          />
        </el-form-item>

        <el-form-item label="处理结果" prop="result">
          <el-select v-model="processForm.result" placeholder="请选择处理结果">
            <el-option
              v-for="item in resultOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <!-- 查看详情：展示已填写的处理记录 -->
      <div v-else class="readonly-box readonly-box--result">
        <div class="readonly-row">
          <span class="readonly-label">处理意见</span>
          <span class="readonly-value">{{ currentAlarm?.opinion }}</span>
        </div>
        <div class="readonly-row">
          <span class="readonly-label">处理结果</span>
          <span class="readonly-value">{{ currentAlarm?.result }}</span>
        </div>
      </div>

      <template #footer>
        <el-button class="cancel-btn" @click="processVisible = false">
          {{ dialogMode === 'view' ? '关闭' : '取消' }}
        </el-button>
        <el-button
          v-if="dialogMode === 'process'"
          type="primary"
          :loading="submitting"
          @click="handleProcessSubmit"
        >
          提交
        </el-button>
      </template>
    </el-dialog>

    <!-- ==================== 4. 配置告警规则弹窗 ==================== -->
    <el-dialog
      v-model="ruleVisible"
      title="配置告警规则"
      width="520px"
      class="alert-dialog"
      destroy-on-close
    >
      <el-form
        ref="ruleFormRef"
        :model="ruleForm"
        :rules="ruleRules"
        label-position="top"
        class="dialog-form"
      >
        <el-form-item label="选择设备" prop="device">
          <el-select v-model="ruleForm.device" placeholder="请选择设备">
            <el-option
              v-for="item in deviceOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="选择指标" prop="metric">
            <el-select v-model="ruleForm.metric">
              <el-option label="温度" value="temperature" />
              <el-option label="湿度" value="humidity" />
            </el-select>
          </el-form-item>

          <el-form-item label="选择条件" prop="operator">
            <el-select v-model="ruleForm.operator">
              <el-option label="大于" value="gt" />
              <el-option label="小于" value="lt" />
            </el-select>
          </el-form-item>
        </div>

        <div class="form-grid">
          <el-form-item label="输入阈值" prop="threshold">
            <el-input-number
              v-model="ruleForm.threshold"
              :min="0"
              :max="100"
              :controls="false"
              placeholder="如 35"
              class="threshold-input"
            />
          </el-form-item>

          <el-form-item label="告警级别" prop="level">
            <el-select v-model="ruleForm.level">
              <el-option label="一般" value="normal" />
              <el-option label="严重" value="serious" />
              <el-option label="紧急" value="urgent" />
            </el-select>
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button class="cancel-btn" @click="ruleVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveRule">保存规则</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.alert-page {
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 顶部状态与操作区 ========== */
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.status-tabs {
  display: flex;
  gap: 8px;

  .tab-btn {
    height: 38px;
    padding: 0 18px;
    border: none;
    border-radius: 19px;
    background-color: transparent;
    color: #6b7280;
    font-size: 13px;
    cursor: pointer;
    transition: all 0.2s;

    &:hover {
      color: #10b981;
    }

    &.is-active {
      background-color: #ffffff;
      color: #10b981;
      font-weight: 600;
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
    }
  }

  .tab-count {
    margin-left: 6px;
    color: #9ca3af;
    font-size: 12px;
    font-weight: 400;
  }
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 12px;

  /* 黑色胶囊按钮 */
  .rule-btn {
    --el-button-text-color: #ffffff;
    --el-button-bg-color: #111827;
    --el-button-border-color: #111827;
    --el-button-hover-text-color: #ffffff;
    --el-button-hover-bg-color: #000000;
    --el-button-hover-border-color: #000000;

    padding: 10px 22px;
    border-radius: 20px;
    font-weight: 500;
  }

  /* 白色描边按钮 */
  .export-btn {
    padding: 10px 22px;
    border: 1px solid #e5e7eb;
    border-radius: 20px;
    background-color: #ffffff;
    color: #4b5563;
    font-weight: 500;

    &:hover {
      border-color: #10b981;
      color: #10b981;
      background-color: #ffffff;
    }
  }
}

/* ========== 告警列表卡片 ========== */
.list-card {
  :deep(.el-card__body) {
    padding: 24px;
  }
}

/* ========== 工具栏 ========== */
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.toolbar-search {
  width: 260px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

.toolbar-date {
  width: 280px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

.toolbar-select {
  width: 150px;

  :deep(.el-select__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

/* ========== 表格：无边框，仅横向分割线 ========== */
.alert-table {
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

  .action-btn {
    padding: 0;
    color: #10b981;
    font-size: 13px;

    &:hover {
      color: #059669;
    }
  }
}

/* ========== 级别标签 ========== */
.level-tag {
  padding: 0 10px;
  border: none;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;

  &.level-tag--urgent {
    background-color: #fee2e2;
    color: #b91c1c;
  }

  &.level-tag--serious {
    background-color: #ffedd5;
    color: #c2410c;
  }

  &.level-tag--normal {
    background-color: #dbeafe;
    color: #1d4ed8;
  }
}

/* ========== 处理状态：圆点 + 文字 ========== */
.status-text {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;

  .status-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
  }

  &.is-pending {
    color: #b91c1c;

    .status-dot {
      background-color: #ef4444;
    }
  }

  &.is-handled {
    color: #2e7d32;

    .status-dot {
      background-color: #10b981;
    }
  }
}

/* ========== 弹窗 ========== */
.alert-dialog {
  border-radius: 20px;

  :deep(.el-dialog__header) {
    padding-bottom: 8px;
    font-weight: 600;
  }

  .readonly-box {
    padding: 8px 18px;
    margin-bottom: 20px;
    border-radius: 12px;
    background-color: #f8fafc;
  }

  .readonly-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 10px 0;
    border-bottom: 1px solid #f1f5f9;

    &:last-child {
      border-bottom: none;
    }
  }

  .readonly-label {
    flex-shrink: 0;
    font-size: 12px;
    color: #9ca3af;
  }

  .readonly-value {
    font-size: 13px;
    font-weight: 500;
    color: #111827;
    text-align: right;
  }

  /* 表单输入框：浅灰底、无边框 */
  .dialog-form {
    :deep(.el-input__wrapper),
    :deep(.el-select__wrapper),
    :deep(.el-input-number .el-input__wrapper) {
      padding: 6px 14px;
      background-color: #f8fafc;
      border: none;
      border-radius: 8px;
      box-shadow: none;
    }

    :deep(.el-textarea__inner) {
      padding: 10px 14px;
      background-color: #f8fafc;
      border: none;
      border-radius: 8px;
      box-shadow: none;
      font-family: inherit;
    }

    :deep(.el-form-item__label) {
      color: #4b5563;
      font-size: 13px;
    }
  }

  .form-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px;
  }

  .threshold-input {
    width: 100%;
  }

  .cancel-btn {
    border: none;
    border-radius: 8px;
    background-color: #f5f5f6;
    color: #4b5563;
  }
}
</style>
