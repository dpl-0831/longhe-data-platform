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
          <el-form-item>
            <template v-if="detail.status === '未处理'">
              <el-button type="primary" @click="claim">认领告警</el-button>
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
import { ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { mockAlerts, getAlertById, ALERT_LEVEL_TAG, ALERT_STATUS_TAG, settleStep } from '@/mock/alertData'

const router = useRouter()
const route = useRoute()

// 与列表页/告警中心同源：认领、处理、归档直接写回共享数组
const detail = ref(null)
const opinion = ref('')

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
  Object.assign(mockAlerts[idx], { claimBy: '当前用户', status: '处理中', read: true })
  settleStep(mockAlerts[idx], '已认领告警，等待填写处理意见')
  ElMessage.success('已认领告警')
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
  Object.assign(mockAlerts[idx], { status: '已归档', read: true })
  settleStep(mockAlerts[idx], '已归档闭环')
  mockAlerts[idx].steps.push({ text: '告警处置完成，闭环归档', time: new Date().toLocaleString(), done: true })
  ElMessage.success('告警已归档闭环')
  router.push('/alerts/list')
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mb { margin-bottom: 16px; }
</style>
