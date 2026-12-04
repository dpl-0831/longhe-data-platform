<!--
 页面：告警处理详情
 路由：/alerts/detail （query.id，如 /alerts/detail?id=1）
 模块：告警中心（成员B）—— 认领、处理意见、归档闭环
-->
<template>
  <div class="page">
    <!-- id 缺失/未命中时渲染空态兜底（如首页「处置」入口未带 id） -->
    <el-card v-if="!detail" shadow="never">
      <el-empty description="告警不存在或已被删除">
        <el-button type="primary" @click="router.push('/alerts/list')">返回告警列表</el-button>
      </el-empty>
    </el-card>

    <template v-else>
      <el-card shadow="never" class="mb">
        <template #header>
          <div class="card-header">
            <span>告警详情</span>
            <el-button @click="router.push('/alerts/list')">返回列表</el-button>
          </div>
        </template>

        <el-descriptions :column="2" border>
          <el-descriptions-item label="告警编号">{{ detail.code }}</el-descriptions-item>
          <el-descriptions-item label="告警级别">
            <el-tag :type="levelType(detail.level)" size="small">{{ detail.level }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="告警类型">{{ detail.type }}</el-descriptions-item>
          <el-descriptions-item label="发生时间">{{ detail.time }}</el-descriptions-item>
          <el-descriptions-item label="关联设备">{{ detail.device }}</el-descriptions-item>
          <el-descriptions-item label="关联地块">{{ detail.parcel }}</el-descriptions-item>
          <el-descriptions-item label="告警内容" :span="2">{{ detail.content }}</el-descriptions-item>
          <el-descriptions-item label="异常数值" :span="2">{{ detail.abnormalValue || '—' }}</el-descriptions-item>
          <el-descriptions-item label="处理状态" :span="2">
            <el-tag :type="statusType(detail.status)" size="small">{{ detail.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.assignedTo" label="派单处理人" :span="2">
            {{ detail.assignedTo }}（{{ detail.assignedAt }}）
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="never" class="mb">
        <template #header><span>处理流转</span></template>
        <el-timeline>
          <el-timeline-item v-for="(s, i) in detail.steps" :key="i" :type="s.done ? 'success' : 'info'" :timestamp="s.time">
            {{ s.text }}
          </el-timeline-item>
        </el-timeline>
      </el-card>

      <el-card shadow="never">
        <template #header><span>处理操作</span></template>
        <el-alert
          v-if="detail.claimBy"
          type="success"
          :closable="false"
          class="mb"
          :title="`该告警已由 ${detail.claimBy} 认领`"
        />
        <el-form label-width="90px">
          <el-form-item label="处理意见">
            <el-input v-model="opinion" type="textarea" :rows="4" placeholder="填写处理措施、原因分析等" />
          </el-form-item>
          <el-form-item v-if="detail.status !== '已归档'" label="处理结果">
            <el-select v-model="result" placeholder="请选择处理结果" style="width: 100%">
              <el-option v-for="item in ALERT_RESULTS" :key="item" :label="item" :value="item" />
            </el-select>
            <div v-if="result === '需现场维修'" class="repair-tip">
              归档后将自动生成设备维修工单，可在「维修工单」页派单与验收
            </div>
          </el-form-item>
          <el-form-item v-if="detail.status === '未处理' && isManager" label="派单处理人">
            <el-select v-model="assignee" placeholder="选择处理人后可派单" style="width: 100%">
              <el-option
                v-for="s in staffOptions"
                :key="s.username"
                :label="s.label"
                :value="s.nickname"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <template v-if="detail.status === '未处理' && isManager">
              <el-button type="primary" @click="claim">认领告警</el-button>
              <el-button @click="dispatch">派单处理</el-button>
            </template>
            <el-tag v-else-if="detail.status === '未处理'" type="info">等待管理员派单处理</el-tag>
            <template v-else-if="detail.status === '已派单'">
              <el-alert
                type="info"
                :closable="false"
                :title="`已派单给 ${detail.assignedTo}，等待其处理反馈`"
                style="margin-bottom: 12px"
              />
              <el-button type="primary" @click="saveOpinion">填写处理意见</el-button>
              <el-button type="success" @click="archive">提交处理反馈</el-button>
            </template>
            <template v-else-if="detail.status === '处理中'">
              <el-button type="primary" @click="saveOpinion">提交处理意见</el-button>
              <el-button type="success" @click="archive">归档闭环</el-button>
            </template>
            <el-tag v-else type="success">告警已归档闭环</el-tag>
          </el-form-item>
        </el-form>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { mockAlerts, getAlertById, ALERT_LEVEL_TAG, ALERT_STATUS_TAG, ALERT_RESULTS, settleStep } from '@/mock/alertData'
import { createRepair, pickDeviceId, pickDeviceName } from '@/mock/repairData'
import { getLoginUsers } from '@/mock/accountData'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

/** 可派单的处理人：登录账号（农户也可登录反馈） */
const staffOptions = getLoginUsers()
/** 只有管理员能派单/认领，农户只做处理反馈 */
const isManager = computed(() => ['super_admin', 'park_manager'].includes(userStore.role))

// 与列表页/告警中心同源：认领、处理、归档直接写回共享数组
const detail = ref(null)
const opinion = ref('')
const result = ref('已解决')
const assignee = ref('')

/** 按 route.query.id 从共享数组取数，未命中保持 null（渲染空态） */
const loadDetail = () => {
  // 菜单“告警处理”直接进入本页时不带 id，先引导到列表选择，避免出现空白详情页
  if (!route.query.id) {
    ElMessage.info('请先在告警列表中选择要处理的告警')
    router.replace('/alerts/list')
    return
  }
  detail.value = getAlertById(route.query.id)
  opinion.value = detail.value ? detail.value.opinion : ''
  result.value = (detail.value && detail.value.result) || '已解决'
  assignee.value = (detail.value && detail.value.assignedTo) || ''
}

// 组件复用（列表连续点击不同告警）时随 query.id 重新取数
watch(() => route.query.id, loadDetail, { immediate: true })

const levelType = l => ALERT_LEVEL_TAG[l] || 'info'
const statusType = s => ALERT_STATUS_TAG[s] || 'info'

/** 认领：findIndex 写回共享数组，未命中报错 */
const claim = () => {
  const idx = mockAlerts.findIndex(item => item.id === detail.value.id)
  if (idx === -1) {
    ElMessage.error('告警不存在，认领失败')
    return
  }
  Object.assign(mockAlerts[idx], {
    claimBy: userStore.userInfo?.nickname || '当前用户',
    status: '处理中',
    read: true
  })
  settleStep(mockAlerts[idx], '已认领告警，等待填写处理意见')
  ElMessage.success('已认领告警')
}

/** 派单：把告警派给具体人员处理，等待其反馈 */
const dispatch = () => {
  if (!assignee.value) {
    ElMessage.warning('请选择处理人')
    return
  }
  const idx = mockAlerts.findIndex(item => item.id === detail.value.id)
  if (idx === -1) {
    ElMessage.error('告警不存在，派单失败')
    return
  }
  Object.assign(mockAlerts[idx], {
    status: '已派单',
    assignedTo: assignee.value,
    assignedUsername: staffOptions.find(s => s.nickname === assignee.value)?.username || '',
    claimBy: assignee.value,
    assignedAt: new Date().toLocaleString(),
    read: true
  })
  settleStep(mockAlerts[idx], `管理员派单给 ${assignee.value}`)
  mockAlerts[idx].steps.push({ text: `等待 ${assignee.value} 处理反馈`, time: '', done: false })
  ElMessage.success(`已派单给 ${assignee.value}`)
}

/** 提交处理意见：写回共享数组 */
const saveOpinion = () => {
  if (!opinion.value.trim()) {
    ElMessage.warning('请填写处理意见')
    return
  }
  const idx = mockAlerts.findIndex(item => item.id === detail.value.id)
  if (idx === -1) {
    ElMessage.error('告警不存在，保存失败')
    return
  }
  mockAlerts[idx].opinion = opinion.value
  settleStep(mockAlerts[idx], '已填写处理意见：' + opinion.value)
  ElMessage.success('处理意见已提交')
}

/** 归档闭环：写回共享数组后返回列表 */
const archive = () => {
  const idx = mockAlerts.findIndex(item => item.id === detail.value.id)
  if (idx === -1) {
    ElMessage.error('告警不存在，归档失败')
    return
  }
  Object.assign(mockAlerts[idx], {
    status: '已归档',
    read: true,
    opinion: opinion.value,
    result: result.value
  })
  settleStep(mockAlerts[idx], '已归档闭环')
  mockAlerts[idx].steps.push({ text: '告警处置完成，闭环归档', time: new Date().toLocaleString(), done: true })

  // 需现场维修：归档同时生成维修工单（同一设备未完成工单自动去重）
  if (result.value === '需现场维修') {
    const res = createRepair({
      deviceId: pickDeviceId(mockAlerts[idx].device),
      deviceName: pickDeviceName(mockAlerts[idx].device),
      parcel: mockAlerts[idx].parcel,
      alertCode: mockAlerts[idx].code,
      faultDesc: mockAlerts[idx].content,
      level: mockAlerts[idx].level === '紧急' ? '紧急' : '一般',
      reporter: mockAlerts[idx].claimBy || '当前用户'
    })
    if (res.ok) {
      mockAlerts[idx].steps.push({
        text: `已生成维修工单 ${res.repair.code}，等待派单`,
        time: new Date().toLocaleString(),
        done: true
      })
      ElMessage.success(`告警已归档，并生成维修工单 ${res.repair.code}`)
    } else {
      ElMessage.warning(`告警已归档；维修工单未新建：${res.reason}`)
    }
  } else {
    ElMessage.success('告警已归档闭环')
  }
  router.push('/alerts/list')
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mb { margin-bottom: 16px; }
.repair-tip { margin-top: 6px; font-size: 12px; color: #d97706; }
</style>
