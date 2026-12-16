<script setup>
/**
 * 设备维修工单页（src/views/device/RepairOrders.vue）
 *
 * 页面结构：
 * 1. 顶部：状态页签（全部 / 待派单 / 待接单 / 维修中 / 待验收 / 已完成）+ 设备报修按钮；
 * 2. 主体：工单表格（设备/工单号搜索、紧急程度筛选）；
 * 3. 操作弹窗：派单 / 完工提交 / 验收 / 详情；
 * 4. 设备报修弹窗（手工建单）。
 *
 * 说明：列表与派单 / 接单 / 完工 / 验收均走后端真实接口（/v1/iot/repairs），
 * 农户端按「维修人 = 当前登录人」过滤出派给自己的工单；「设备报修」暂无后端
 * 接口，仍为本地建单（local 标记），其流转也只在本地生效，刷新后不保留。
 *
 * 状态机：待派单 →（派单）待接单 →（接单）维修中 →（完工提交）待验收 →（验收通过）已完成
 *         验收退回则回到「维修中」。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'
import {
  REPAIR_STATUS,
  REPAIR_STATUS_TAG,
  REPAIR_LEVELS,
  pushRepairStep,
  syncDeviceStatus,
  createRepair
} from '@/mock/repairData'
import { mockDevices } from '@/mock/deviceData'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
/** 当前登录人昵称（登录接口返回的 nickname 即 sys_user.name，与工单维修人同源） */
const myNickname = computed(() => userStore.userInfo?.nickname || '')
/** 管理员：可派单、验收；农户：只能处理派给自己的工单 */
const isManager = computed(() => ['super_admin', 'park_manager'].includes(userStore.role))
const isMine = (row) => row.assignee === myNickname.value
/** 接单 / 完工：后端仅允许被派单人操作；本地报修单沿用原管理员可代操作逻辑 */
const canHandle = (row) => (row.local ? isManager.value || isMine(row) : isMine(row))

/* ========== 1. 列表与筛选 ========== */
/** 接口状态编码 → 页面中文状态 */
const API_STATUS_TEXT = {
  pending: '待派单',
  assigned: '待接单',
  repairing: '维修中',
  completed: '待验收',
  verified: '已完成'
}

/** 列表数据：来自 GET /v1/iot/repairs */
const repairList = ref([])
/** 加载中标记 */
const loading = ref(false)

/** 拉取工单列表（取全量后在前端做页签 / 关键字 / 级别过滤） */
const loadRepairs = async () => {
  loading.value = true
  try {
    const res = await request.get('/iot/repairs', {
      params: { page: 1, size: 100 }
    })
    repairList.value = res.data.records.map((item) => ({
      ...item,
      level: item.priority,
      status: API_STATUS_TEXT[item.status] || item.status,
      createdAt: item.reportTime,
      local: false
    }))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadRepairs()
})

const activeTab = ref('all')
const tabs = computed(() => [
  { label: '全部工单', value: 'all', count: repairList.value.length },
  ...REPAIR_STATUS.map((s) => ({
    label: s,
    value: s,
    count: repairList.value.filter((item) => item.status === s).length
  }))
])

const query = reactive({
  keyword: '',
  level: ''
})

const filteredData = computed(() => {
  const keyword = query.keyword.trim().toLowerCase()
  return repairList.value.filter((item) => {
    const matchTab = activeTab.value === 'all' || item.status === activeTab.value
    const matchKeyword =
      !keyword ||
      item.code.toLowerCase().includes(keyword) ||
      item.deviceName.toLowerCase().includes(keyword) ||
      item.deviceId.toLowerCase().includes(keyword)
    const matchLevel = !query.level || item.level === query.level
    // 农户只看派给自己的工单
    const matchRole = isManager.value || isMine(item)
    return matchTab && matchKeyword && matchLevel && matchRole
  })
})

/** 时间文案 */
const nowText = () => new Date().toLocaleString()

/* ========== 2. 通用弹窗状态 ========== */
const dialogVisible = ref(false)
/** 弹窗类型：assign 派单 / finish 完工提交 / verify 验收 / detail 详情 */
const dialogMode = ref('assign')
const current = ref(null)

const openDialog = (mode, row) => {
  dialogMode.value = mode
  current.value = row
  dialogVisible.value = true
  if (mode === 'assign') {
    assignForm.assignee = row.assignee || ''
    // 打开派单弹窗时拉取可派单的启用账号
    loadStaff()
  }
  if (mode === 'finish') {
    finishForm.faultReason = ''
    finishForm.repairDesc = ''
    finishForm.parts = ''
    finishForm.hours = 1
    finishPhotos.value = []
  }
  if (mode === 'verify') {
    verifyForm.result = '通过'
    verifyForm.opinion = ''
  }
}

/** 详情弹窗展示的环节时间（未发生的显示 —） */
const detailRows = computed(() => {
  const r = current.value
  if (!r) return []
  return [
    { label: '工单号', value: r.code },
    { label: '设备', value: `${r.deviceName}（${r.deviceId}）` },
    { label: '所属地块', value: r.parcel || '—' },
    { label: '来源告警', value: r.alertCode || '—' },
    { label: '故障描述', value: r.faultDesc },
    { label: '报修人', value: r.reporter },
    { label: '维修人', value: r.assignee || '—' },
    { label: '派单时间', value: r.assignedAt || '—' },
    { label: '接单时间', value: r.acceptedAt || '—' },
    { label: '故障原因', value: r.faultReason || '—' },
    { label: '处理过程', value: r.repairDesc || '—' },
    { label: '更换配件', value: r.parts || '—' },
    { label: '维修耗时', value: r.hours ? `${r.hours} 小时` : '—' },
    { label: '完工时间', value: r.finishedAt || '—' },
    { label: '验收人', value: r.verifyBy || '—' },
    { label: '验收时间', value: r.verifyAt || '—' }
  ]
})

/* ========== 3. 派单 ========== */
/** 维修人下拉：来自系统用户接口（GET /v1/system/users），仅启用账号可被派单 */
const staffOptions = ref([])
const loadStaff = async () => {
  try {
    const res = await request.get('/system/users', {
      params: { page: 1, size: 100 }
    })
    staffOptions.value = res.data.records.filter((u) => u.enabled)
  } catch {
    // 无权限或接口异常时保持现有选项，错误提示由请求拦截器统一给出
  }
}
const assignForm = reactive({ assignee: '' })

const handleAssign = async () => {
  if (!assignForm.assignee) {
    ElMessage.warning('请选择维修人员')
    return
  }
  const row = current.value
  // 本地报修单（无后端接口）：维持本地流转
  if (row.local) {
    Object.assign(row, {
      assignee: assignForm.assignee,
      status: '待接单',
      assignedAt: nowText()
    })
    pushRepairStep(row, `管理员派单给 ${assignForm.assignee}`)
    dialogVisible.value = false
    ElMessage.success(`已派单给 ${assignForm.assignee}，等待接单`)
    return
  }
  await request.post(`/iot/repairs/${row.id}/assign`, {
    assignee: assignForm.assignee
  })
  dialogVisible.value = false
  ElMessage.success(`已派单给 ${assignForm.assignee}，等待接单`)
  await loadRepairs()
}

/* ========== 4. 接单 ========== */
const handleAccept = async (row) => {
  // 本地报修单：维持本地流转
  if (row.local) {
    row.status = '维修中'
    row.acceptedAt = nowText()
    syncDeviceStatus(row.deviceId, 'fault')
    pushRepairStep(row, `${row.assignee} 已接单，前往现场排查`)
    ElMessage.success('已接单，设备状态置为故障待修')
    return
  }
  await request.post(`/iot/repairs/${row.id}/accept`)
  ElMessage.success('已接单，前往现场排查')
  await loadRepairs()
}

/* ========== 5. 完工提交 ========== */
const finishForm = reactive({ faultReason: '', repairDesc: '', parts: '', hours: 1 })
/** 维修现场照片（至少 1 张，最多 3 张） */
const finishPhotos = ref([])
const handleFinishPhotoChange = (file) => {
  if (!file.url && file.raw) file.url = URL.createObjectURL(file.raw)
}
const handleFinishPhotoExceed = () => ElMessage.warning('最多上传 3 张现场照片')

const handleFinish = async () => {
  if (!finishForm.faultReason.trim()) {
    ElMessage.warning('请填写故障原因')
    return
  }
  if (!finishForm.repairDesc.trim()) {
    ElMessage.warning('请填写处理过程')
    return
  }
  if (!finishPhotos.value.length) {
    ElMessage.warning('请至少上传 1 张维修现场照片')
    return
  }
  const row = current.value
  // 本地报修单：维持本地流转
  if (row.local) {
    Object.assign(row, {
      faultReason: finishForm.faultReason,
      repairDesc: finishForm.repairDesc,
      parts: finishForm.parts,
      hours: finishForm.hours,
      photos: finishPhotos.value.map((p) => p.url).filter(Boolean),
      status: '待验收',
      finishedAt: nowText()
    })
    pushRepairStep(row, `${row.assignee} 提交完工：${finishForm.repairDesc}`)
    dialogVisible.value = false
    ElMessage.success('已提交完工，等待管理员验收')
    return
  }
  await request.post(`/iot/repairs/${row.id}/complete`, {
    photos: finishPhotos.value.map((p) => p.url).filter(Boolean),
    faultReason: finishForm.faultReason.trim(),
    repairDesc: finishForm.repairDesc.trim(),
    parts: finishForm.parts.trim(),
    hours: finishForm.hours
  })
  dialogVisible.value = false
  ElMessage.success('已提交完工，等待管理员验收')
  await loadRepairs()
}

/* ========== 6. 验收 ========== */
const verifyForm = reactive({ result: '通过', opinion: '' })

const handleVerify = async () => {
  const row = current.value
  if (verifyForm.result !== '通过' && !verifyForm.opinion.trim()) {
    ElMessage.warning('退回返工时请填写验收意见')
    return
  }
  // 本地报修单：维持本地流转
  if (row.local) {
    if (verifyForm.result === '通过') {
      Object.assign(row, {
        status: '已完成',
        verifyBy: '当前用户',
        verifyAt: nowText(),
        result: '已修复'
      })
      syncDeviceStatus(row.deviceId, 'online')
      pushRepairStep(row, '验收通过：设备恢复正常，工单闭环')
      ElMessage.success('验收通过，设备状态已恢复在线')
    } else {
      row.status = '维修中'
      row.verifyOpinion = verifyForm.opinion
      pushRepairStep(row, `验收退回：${verifyForm.opinion}`)
      ElMessage.warning('已退回维修人返工')
    }
    dialogVisible.value = false
    return
  }
  const passed = verifyForm.result === '通过'
  await request.post(`/iot/repairs/${row.id}/verify`, {
    result: passed ? 'pass' : 'reject',
    remark: verifyForm.opinion.trim()
  })
  dialogVisible.value = false
  ElMessage.success(passed ? '验收通过，工单闭环' : '已退回维修人返工')
  await loadRepairs()
}

/* ========== 7. 设备报修（手工建单） ========== */
const reportVisible = ref(false)
const reportForm = reactive({ deviceId: '', faultDesc: '', level: '一般' })

const openReport = () => {
  reportForm.deviceId = ''
  reportForm.faultDesc = ''
  reportForm.level = '一般'
  reportVisible.value = true
}

const handleReport = () => {
  if (!reportForm.deviceId) {
    ElMessage.warning('请选择报修设备')
    return
  }
  if (!reportForm.faultDesc.trim()) {
    ElMessage.warning('请填写故障描述')
    return
  }
  const device = mockDevices.find((d) => d.id === reportForm.deviceId)
  const res = createRepair({
    deviceId: reportForm.deviceId,
    deviceName: device?.name || '',
    parcel: device?.greenhouse || '—',
    faultDesc: reportForm.faultDesc,
    level: reportForm.level,
    reporter: '当前用户'
  })
  if (!res.ok) {
    ElMessage.warning(res.reason)
    return
  }
  reportVisible.value = false
  activeTab.value = '待派单'
  // 本地建单（后端暂无创建报修接口）：挂到当前列表顶部展示，刷新后不保留
  repairList.value.unshift(Object.assign(res.repair, { local: true }))
  ElMessage.success(`已生成维修工单 ${res.repair.code}，请派单`)
}
</script>

<template>
  <div class="repair-page">
    <!-- ==================== 1. 顶部状态与操作区 ==================== -->
    <div class="top-bar">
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

      <el-button class="report-btn" @click="openReport">设备报修</el-button>
    </div>

    <!-- ==================== 2. 工单表格 ==================== -->
    <el-card class="list-card">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          class="toolbar-search"
          placeholder="搜索工单号 / 设备名称 / 设备编号"
          clearable
        />
        <el-select v-model="query.level" class="toolbar-select" placeholder="全部紧急程度" clearable>
          <el-option v-for="l in REPAIR_LEVELS" :key="l" :label="l" :value="l" />
        </el-select>
      </div>

      <el-table v-loading="loading" :data="filteredData" stripe class="repair-table">
        <el-table-column prop="code" label="工单号" min-width="160" />
        <el-table-column label="设备" min-width="170">
          <template #default="{ row }">
            <div class="device-cell">
              <span class="device-name">{{ row.deviceName }}</span>
              <span class="device-id">{{ row.deviceId }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="parcel" label="所属地块" min-width="130" />
        <el-table-column prop="faultDesc" label="故障描述" min-width="220" show-overflow-tooltip />
        <el-table-column label="紧急程度" min-width="100">
          <template #default="{ row }">
            <el-tag :type="row.level === '紧急' ? 'danger' : 'info'" effect="plain" size="small">
              {{ row.level }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="维修人" min-width="100">
          <template #default="{ row }">{{ row.assignee || '—' }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="170" />
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="REPAIR_STATUS_TAG[row.status]" effect="light" size="small">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="170" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === '待派单' && isManager"
              link
              class="action-btn"
              @click="openDialog('assign', row)"
            >
              派单
            </el-button>
            <el-button
              v-else-if="row.status === '待接单' && canHandle(row)"
              link
              class="action-btn"
              @click="handleAccept(row)"
            >
              接单
            </el-button>
            <el-button
              v-else-if="row.status === '维修中' && canHandle(row)"
              link
              class="action-btn"
              @click="openDialog('finish', row)"
            >
              完工提交
            </el-button>
            <el-button
              v-else-if="row.status === '待验收' && isManager"
              link
              class="action-btn"
              @click="openDialog('verify', row)"
            >
              验收
            </el-button>
            <el-button link class="action-btn" @click="openDialog('detail', row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!filteredData.length" description="暂无维修工单" />
    </el-card>

    <!-- ==================== 3. 派单 / 完工 / 验收 / 详情弹窗 ==================== -->
    <el-dialog
      v-model="dialogVisible"
      :title="{
        assign: '派发维修工单',
        finish: '提交完工',
        verify: '验收工单',
        detail: '工单详情'
      }[dialogMode]"
      width="560px"
      class="repair-dialog"
      destroy-on-close
    >
      <!-- 派单 -->
      <el-form v-if="dialogMode === 'assign'" label-position="top" class="dialog-form">
        <div class="readonly-box">
          <div class="readonly-row">
            <span class="readonly-label">设备</span>
            <span class="readonly-value">{{ current?.deviceName }}（{{ current?.deviceId }}）</span>
          </div>
          <div class="readonly-row">
            <span class="readonly-label">故障描述</span>
            <span class="readonly-value">{{ current?.faultDesc }}</span>
          </div>
        </div>
        <el-form-item label="维修人员" required>
          <el-select v-model="assignForm.assignee" placeholder="请选择维修人员" filterable>
            <el-option
              v-for="s in staffOptions"
              :key="s.username"
              :label="`${s.name}（${s.username}）`"
              :value="s.name"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <!-- 完工提交 -->
      <el-form v-else-if="dialogMode === 'finish'" label-position="top" class="dialog-form">
        <el-form-item label="故障原因" required>
          <el-input v-model="finishForm.faultReason" placeholder="如：电机轴承磨损导致过载" />
        </el-form-item>
        <el-form-item label="处理过程" required>
          <el-input
            v-model="finishForm.repairDesc"
            type="textarea"
            :rows="3"
            placeholder="如：更换轴承并加注润滑油，通电试运行 30 分钟正常"
          />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="更换配件">
            <el-input v-model="finishForm.parts" placeholder="如：轴承 ×1（无则留空）" />
          </el-form-item>
          <el-form-item label="维修耗时（小时）">
            <el-input-number v-model="finishForm.hours" :min="0.5" :step="0.5" :controls="false" />
          </el-form-item>
        </div>
        <el-form-item label="现场照片（至少 1 张，最多 3 张）" required>
          <el-upload
            v-model:file-list="finishPhotos"
            action="#"
            list-type="picture-card"
            :auto-upload="false"
            :limit="3"
            accept="image/*"
            :on-change="handleFinishPhotoChange"
            :on-exceed="handleFinishPhotoExceed"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
      </el-form>

      <!-- 验收 -->
      <el-form v-else-if="dialogMode === 'verify'" label-position="top" class="dialog-form">
        <div class="readonly-box">
          <div class="readonly-row">
            <span class="readonly-label">设备</span>
            <span class="readonly-value">{{ current?.deviceName }}（{{ current?.deviceId }}）</span>
          </div>
          <div class="readonly-row">
            <span class="readonly-label">故障描述</span>
            <span class="readonly-value">{{ current?.faultDesc }}</span>
          </div>
          <div class="readonly-row">
            <span class="readonly-label">维修人</span>
            <span class="readonly-value">{{ current?.assignee || '—' }}</span>
          </div>
        </div>
        <el-form-item label="验收结论">
          <el-radio-group v-model="verifyForm.result">
            <el-radio value="通过">通过（设备恢复在线）</el-radio>
            <el-radio value="退回">退回返工</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="verifyForm.result === '退回' ? '退回原因（必填）' : '验收意见'">
          <el-input v-model="verifyForm.opinion" type="textarea" :rows="3" placeholder="请填写验收意见" />
        </el-form-item>
      </el-form>

      <!-- 详情 -->
      <div v-else class="detail-wrap">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item v-for="item in detailRows" :key="item.label" :label="item.label">
            {{ item.value }}
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="current?.photos?.length" class="detail-photos">
          <div class="timeline-title">现场照片</div>
          <div class="photo-list">
            <el-image
              v-for="(src, i) in current.photos"
              :key="i"
              :src="src"
              :preview-src-list="current.photos"
              :initial-index="i"
              fit="cover"
              class="photo-item"
            />
          </div>
        </div>

        <template v-if="current?.steps?.length">
          <div class="timeline-title">处理流转</div>
          <el-timeline>
            <el-timeline-item
              v-for="(step, i) in current.steps"
              :key="i"
              type="success"
              :timestamp="step.time"
            >
              {{ step.text }}
            </el-timeline-item>
          </el-timeline>
        </template>
      </div>

      <template #footer>
        <el-button class="cancel-btn" @click="dialogVisible = false">
          {{ dialogMode === 'detail' ? '关闭' : '取消' }}
        </el-button>
        <el-button v-if="dialogMode === 'assign'" type="primary" @click="handleAssign">确认派单</el-button>
        <el-button v-if="dialogMode === 'finish'" type="primary" @click="handleFinish">提交完工</el-button>
        <el-button v-if="dialogMode === 'verify'" type="primary" @click="handleVerify">提交验收</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 4. 设备报修弹窗 ==================== -->
    <el-dialog v-model="reportVisible" title="设备报修" width="520px" class="repair-dialog" destroy-on-close>
      <el-form label-position="top" class="dialog-form">
        <el-form-item label="报修设备" required>
          <el-select v-model="reportForm.deviceId" placeholder="请选择设备" filterable>
            <el-option
              v-for="d in mockDevices"
              :key="d.id"
              :label="`${d.name}（${d.id}｜${d.greenhouse}）`"
              :value="d.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述" required>
          <el-input
            v-model="reportForm.faultDesc"
            type="textarea"
            :rows="3"
            placeholder="请描述故障现象，如：设备离线、读数异常、异响等"
          />
        </el-form-item>
        <el-form-item label="紧急程度">
          <el-select v-model="reportForm.level">
            <el-option v-for="l in REPAIR_LEVELS" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button class="cancel-btn" @click="reportVisible = false">取消</el-button>
        <el-button type="primary" @click="handleReport">提交报修</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.repair-page {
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
  flex-wrap: wrap;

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

.report-btn {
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

/* ========== 列表卡片 ========== */
.list-card {
  :deep(.el-card__body) {
    padding: 24px;
  }
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.toolbar-search {
  width: 300px;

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

/* ========== 表格 ========== */
.repair-table {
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

.device-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.device-name {
  font-weight: 500;
}

.device-id {
  font-size: 12px;
  color: #9ca3af;
}

/* ========== 弹窗 ========== */
.repair-dialog {
  border-radius: 20px;

  :deep(.el-dialog__header) {
    padding-bottom: 8px;
    font-weight: 600;
  }

  .readonly-box {
    padding: 8px 18px;
    margin-bottom: 18px;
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

  .cancel-btn {
    border: none;
    border-radius: 8px;
    background-color: #f5f5f6;
    color: #4b5563;
  }

  .detail-wrap {
    max-height: 60vh;
    overflow-y: auto;
  }

  .timeline-title {
    margin: 18px 0 12px;
    font-size: 14px;
    font-weight: 600;
    color: #111827;
  }
}

.photo-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.photo-item {
  width: 96px;
  height: 96px;
  border-radius: 8px;
}
</style>
