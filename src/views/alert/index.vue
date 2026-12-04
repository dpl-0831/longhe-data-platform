<script setup>
/**
 * 告警中心（src/views/alert/index.vue）
 *
 * 页面结构：
 * 1. 顶部：状态切换（全部 / 未处理 / 处理中 / 已归档）+ 配置规则、导出数据按钮；
 * 2. 主体：告警列表卡片（设备名搜索、日期范围、级别筛选 + 分页表格）；
 * 3. 处理告警弹窗（只读信息 + 处理意见 / 处理结果）；
 * 4. 配置告警规则弹窗。
 */
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Setting, Download } from '@element-plus/icons-vue'
import {
  mockAlerts,
  mockAlertRules,
  RULE_METRICS,
  ALERT_LEVELS,
  ALERT_STATUS,
  ALERT_RESULTS,
  nextAlertRuleId,
  settleStep
} from '@/mock/alertData'
import { createRepair, pickDeviceId, pickDeviceName } from '@/mock/repairData'
import { getLoginUsers } from '@/mock/accountData'

/* ========== 1. 字典配置 ========== */
/** 告警级别 → 标签样式类（数据单源为中文等级，样式类映射仅在此维护） */
const levelMap = {
  一般: { className: 'level-tag--normal' },
  严重: { className: 'level-tag--serious' },
  紧急: { className: 'level-tag--urgent' }
}

/** 设备下拉选项（处理规则弹窗使用） */
const deviceOptions = [
  '1 号大棚温湿度传感器',
  '2 号大棚水温湿度传感器',
  '3 号大棚气体传感器',
  '试验田灌溉控制器',
  '视频监控球机'
]

/** 处理结果选项（字典单源） */
const resultOptions = ALERT_RESULTS

/** 可派单的处理人：必须是能登录本系统的账号（农户也可登录反馈） */
const staffOptions = getLoginUsers()

/** 状态 → 列表状态样式类（已派单为蓝色，区别于未处理/处理中） */
const statusClass = (status) =>
  ({
    未处理: 'is-pending',
    已派单: 'is-assigned',
    处理中: 'is-processing',
    已归档: 'is-handled'
  })[status] || 'is-processing'

/* ========== 2. Mock 告警数据 ========== */
// 与告警列表/详情页共用同一份 mockAlerts：处理、归档写回共享数组，各页同步可见
const alarmList = ref(mockAlerts)

/** 顶部统计卡片：总告警 / 待处理 / 处理中（含已派单）/ 已归档 */
const stats = computed(() => {
  const result = { total: alarmList.value.length, pending: 0, processing: 0, archived: 0 }
  for (const item of alarmList.value) {
    if (item.status === '未处理') result.pending += 1
    else if (item.status === '已派单' || item.status === '处理中') result.processing += 1
    else if (item.status === '已归档') result.archived += 1
  }
  return result
})

/* ========== 3. 状态切换 + 筛选 ========== */
/** 当前状态页签：all / 未处理 / 处理中 / 已归档 */
const activeTab = ref('all')

/** 页签：全部 + 三种处理状态（字典单源） */
const tabs = computed(() => [
  { label: '全部告警', value: 'all', count: alarmList.value.length },
  ...ALERT_STATUS.map((s) => ({
    label: s,
    value: s,
    count: alarmList.value.filter((item) => item.status === s).length
  }))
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
    // 页签（按处理状态匹配）
    const matchTab = activeTab.value === 'all' || item.status === activeTab.value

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

/** 分页展示：computed + slice，避免整表渲染 */
const PAGE_SIZE = 10
const currentPage = ref(1)
const pagedAlarms = computed(() =>
  filteredAlarms.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

/* ========== 4. 处理告警弹窗 ========== */
const processVisible = ref(false)
/** 弹窗模式：process 处理 / view 查看详情 / feedback 处理反馈 */
const dialogMode = ref('process')
/** 当前操作的告警对象 */
const currentAlarm = ref(null)

/** 弹窗标题随模式变化 */
const dialogTitle = computed(() => {
  if (dialogMode.value === 'view') return '告警详情'
  if (dialogMode.value === 'feedback') return `处理反馈（${currentAlarm.value?.assignedTo || '处理人'}）`
  return '处理告警'
})

const processFormRef = ref(null)
const processForm = reactive({
  opinion: '',
  result: ''
})

const processRules = {
  opinion: [{ required: true, message: '请填写处理意见', trigger: 'blur' }],
  result: [{ required: true, message: '请选择处理结果', trigger: 'change' }]
}

/** 打开处理弹窗（mode=feedback 表示被派单人的处理反馈） */
const openProcess = (row, mode = 'process') => {
  dialogMode.value = mode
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

/* ========== 4.1 派单弹窗（把告警派给具体人员处理） ========== */
const dispatchVisible = ref(false)
const dispatchFormRef = ref(null)
const dispatchForm = reactive({
  assignee: '',
  note: ''
})

const dispatchRules = {
  assignee: [{ required: true, message: '请选择处理人', trigger: 'change' }]
}

/** 打开派单弹窗 */
const openDispatch = (row) => {
  currentAlarm.value = row
  dispatchForm.assignee = ''
  dispatchForm.note = ''
  dispatchVisible.value = true
  dispatchFormRef.value?.clearValidate()
}

/** 提交派单：状态置为「已派单」，等待处理人反馈 */
const handleDispatchSubmit = () => {
  dispatchFormRef.value?.validate((valid) => {
    if (!valid) return

    const idx = alarmList.value.findIndex((item) => item.id === currentAlarm.value.id)
    if (idx === -1) {
      ElMessage.error('告警不存在，派单失败')
      return
    }
    const target = alarmList.value[idx]
    const account = staffOptions.find((s) => s.nickname === dispatchForm.assignee)
    Object.assign(target, {
      status: '已派单',
      claimBy: dispatchForm.assignee,
      assignedTo: dispatchForm.assignee,
      assignedUsername: account?.username || '',
      assignedAt: new Date().toLocaleString(),
      read: true
    })
    target.steps.push({
      text: `管理员派单给 ${dispatchForm.assignee}${dispatchForm.note ? `（要求：${dispatchForm.note}）` : ''}`,
      time: new Date().toLocaleString(),
      done: true
    })
    target.steps.push({
      text: `等待 ${dispatchForm.assignee} 处理反馈`,
      time: '',
      done: false
    })
    dispatchVisible.value = false
    ElMessage.success(`已派单给 ${dispatchForm.assignee}`)
  })
}

/** 提交处理：findIndex 写回共享数组，即时反馈（无假延时） */
const handleProcessSubmit = () => {
  processFormRef.value?.validate((valid) => {
    if (!valid) return

    const idx = alarmList.value.findIndex((item) => item.id === currentAlarm.value.id)
    if (idx === -1) {
      ElMessage.error('告警不存在，处理失败')
      return
    }
    const target = alarmList.value[idx]
    Object.assign(target, {
      status: '已归档',
      claimBy: target.claimBy || '当前用户',
      opinion: processForm.opinion,
      result: processForm.result,
      read: true
    })
    settleStep(
      target,
      dialogMode.value === 'feedback'
        ? `${target.claimBy} 已反馈处理结果`
        : `${target.claimBy}已提交处理意见`
    )
    target.steps.push({
      text: `归档闭环（${processForm.result}）`,
      time: new Date().toLocaleString(),
      done: true
    })

    // 处理结果为「需现场维修」时自动生成维修工单（同设备未完成工单自动去重）
    if (processForm.result === '需现场维修') {
      const res = createRepair({
        deviceId: pickDeviceId(target.device),
        deviceName: pickDeviceName(target.device),
        parcel: target.parcel,
        alertCode: target.code,
        faultDesc: target.content,
        level: target.level === '紧急' ? '紧急' : '一般',
        reporter: target.claimBy
      })
      if (res.ok) {
        target.steps.push({
          text: `已生成维修工单 ${res.repair.code}，等待派单`,
          time: new Date().toLocaleString(),
          done: true
        })
        ElMessage.success(`告警已归档，并生成维修工单 ${res.repair.code}`)
      } else {
        target.steps.push({
          text: `未新建维修工单：${res.reason}`,
          time: new Date().toLocaleString(),
          done: true
        })
        ElMessage.warning(`告警已归档；维修工单未新建：${res.reason}`)
      }
    } else {
      ElMessage.success('告警已处理归档')
    }

    processVisible.value = false
  })
}

/* ========== 5. 配置告警规则弹窗 ========== */
const ruleVisible = ref(false)
const ruleFormRef = ref(null)

/** 环境指标选项（快速配置排除设备离线/库存余量类指标） */
const envMetrics = RULE_METRICS.filter((m) => !['设备离线', '库存余量'].includes(m.value))

const ruleForm = reactive({
  name: '',
  device: '',
  metric: '空气温度',
  operator: '>=',
  threshold: null,
  level: '严重'
})

const ruleRules = {
  name: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  device: [{ required: true, message: '请选择设备', trigger: 'change' }],
  threshold: [{ required: true, message: '请输入阈值', trigger: 'change' }],
  level: [{ required: true, message: '请选择告警级别', trigger: 'change' }]
}

/** 打开规则弹窗 */
const openRuleDialog = () => {
  ruleForm.name = ''
  ruleVisible.value = true
  ruleFormRef.value?.clearValidate()
}

/** 保存规则：push 写回 mockAlertRules（与告警规则页同源） */
const handleSaveRule = () => {
  ruleFormRef.value?.validate((valid) => {
    if (!valid) return
    const unit = (RULE_METRICS.find((m) => m.value === ruleForm.metric) || {}).unit || ''
    mockAlertRules.push({
      id: nextAlertRuleId(),
      name: ruleForm.name,
      level: ruleForm.level,
      logic: '且',
      enabled: true,
      conditions: [{ metric: ruleForm.metric, op: ruleForm.operator, value: ruleForm.threshold, unit }]
    })
    ruleVisible.value = false
    ElMessage.success('告警规则已保存，可在「告警规则」页查看')
  })
}

/* ========== 6. 导出数据（CSV） ========== */
const handleExport = () => {
  const rows = filteredAlarms.value.map((item) => [
    item.content,
    item.device,
    item.level,
    item.time,
    item.status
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

    <!-- ==================== 1.1 统计卡片 ==================== -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">告警总数</p>
          <p class="stat-value">{{ stats.total }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">待处理</p>
          <p class="stat-value stat-value--danger">{{ stats.pending }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">处理中</p>
          <p class="stat-value stat-value--warning">{{ stats.processing }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">已归档</p>
          <p class="stat-value stat-value--success">{{ stats.archived }}</p>
        </div>
      </el-col>
    </el-row>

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
          <el-option v-for="l in ALERT_LEVELS" :key="l" :label="l" :value="l" />
        </el-select>
      </div>

      <!-- 告警表格 -->
      <el-table :data="pagedAlarms" stripe class="alert-table">
        <el-table-column prop="content" label="告警内容" min-width="200" />
        <el-table-column prop="device" label="所属设备" min-width="180" />

        <el-table-column label="告警级别" min-width="110">
          <template #default="{ row }">
            <el-tag
              class="level-tag"
              :class="levelMap[row.level]?.className"
              effect="plain"
            >
              {{ row.level }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="time" label="发生时间" min-width="170" />

        <el-table-column label="处理状态" min-width="120">
          <template #default="{ row }">
            <span class="status-text" :class="statusClass(row.status)">
              <span class="status-dot"></span>
              {{ row.status }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === '未处理'"
              link
              class="action-btn"
              @click="openProcess(row)"
            >
              处理
            </el-button>
            <el-button
              v-if="row.status === '未处理'"
              link
              class="action-btn"
              @click="openDispatch(row)"
            >
              派单
            </el-button>
            <el-button
              v-else-if="row.status === '已派单'"
              link
              class="action-btn"
              @click="openProcess(row, 'feedback')"
            >
              处理反馈
            </el-button>
            <el-button
              v-else-if="row.status === '处理中'"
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

      <el-pagination
        class="pager"
        layout="total, prev, pager, next"
        :total="filteredAlarms.length"
        :page-size="PAGE_SIZE"
        v-model:current-page="currentPage"
        background
      />
    </el-card>

    <!-- ==================== 3. 处理告警 / 告警详情弹窗 ==================== -->
    <el-dialog
      v-model="processVisible"
      :title="dialogTitle"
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
        <div v-if="currentAlarm?.assignedTo" class="readonly-row">
          <span class="readonly-label">派单处理人</span>
          <span class="readonly-value">{{ currentAlarm.assignedTo }}（{{ currentAlarm.assignedAt }}）</span>
        </div>
      </div>

      <!-- 下半部分：管理员填写（派单人反馈同样复用该表单） -->
      <el-form
        v-if="dialogMode !== 'view'"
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
          v-if="dialogMode !== 'view'"
          type="primary"
          @click="handleProcessSubmit"
        >
          {{ dialogMode === 'feedback' ? '提交反馈' : '提交' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- ==================== 3.1 派单弹窗 ==================== -->
    <el-dialog
      v-model="dispatchVisible"
      title="派单处理"
      width="520px"
      class="alert-dialog"
      destroy-on-close
    >
      <div class="readonly-box">
        <div class="readonly-row">
          <span class="readonly-label">告警设备</span>
          <span class="readonly-value">{{ currentAlarm?.device }}</span>
        </div>
        <div class="readonly-row">
          <span class="readonly-label">告警内容</span>
          <span class="readonly-value">{{ currentAlarm?.content }}</span>
        </div>
      </div>

      <el-form
        ref="dispatchFormRef"
        :model="dispatchForm"
        :rules="dispatchRules"
        label-position="top"
        class="dialog-form"
      >
        <el-form-item label="处理人" prop="assignee">
          <el-select v-model="dispatchForm.assignee" placeholder="请选择处理人">
            <el-option
              v-for="s in staffOptions"
              :key="s.username"
              :label="s.label"
              :value="s.nickname"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="处理要求">
          <el-input
            v-model="dispatchForm.note"
            type="textarea"
            :rows="3"
            placeholder="如：到现场检查电机与供电，处理完成后回填结果"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button class="cancel-btn" @click="dispatchVisible = false">取消</el-button>
        <el-button type="primary" @click="handleDispatchSubmit">确认派单</el-button>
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
        <el-form-item label="规则名称" prop="name">
          <el-input v-model="ruleForm.name" placeholder="如：二号棚高温报警" />
        </el-form-item>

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
              <el-option
                v-for="m in envMetrics"
                :key="m.value"
                :label="m.label"
                :value="m.value"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="选择条件" prop="operator">
            <el-select v-model="ruleForm.operator">
              <el-option label="大于" value=">=" />
              <el-option label="小于" value="<=" />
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
              <el-option v-for="l in ALERT_LEVELS" :key="l" :label="l" :value="l" />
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

/* ========== 统计卡片 ========== */
.stat-row {
  margin-bottom: 20px;
}

.stat-card {
  padding: 20px 22px;
  margin-bottom: 12px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);

  .stat-label {
    margin-bottom: 10px;
    font-size: 13px;
    color: #9ca3af;
  }

  .stat-value {
    font-size: 30px;
    font-weight: 700;
    line-height: 1.1;
    color: #111827;

    &--danger {
      color: #ef4444;
    }

    &--warning {
      color: #f59e0b;
    }

    &--success {
      color: #10b981;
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

  &.is-assigned {
    color: #1d4ed8;

    .status-dot {
      background-color: #3b82f6;
    }
  }

  &.is-processing {
    color: #b45309;

    .status-dot {
      background-color: #f59e0b;
    }
  }

  &.is-handled {
    color: #2e7d32;

    .status-dot {
      background-color: #10b981;
    }
  }
}

/* ========== 分页器 ========== */
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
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
