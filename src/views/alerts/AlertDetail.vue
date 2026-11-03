<!--
 页面：告警处理详情
 路由：/alerts/detail （query.id）
 模块：告警中心（成员B）—— 认领、处理意见、归档闭环
-->
<template>
  <div class="page">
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
        <el-descriptions-item label="处理状态" :span="2">
          <el-tag :type="statusType(detail.status)" size="small">{{ detail.status }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never" class="mb">
      <template #header><span>处理流转</span></template>
      <el-timeline>
        <el-timeline-item v-for="(s, i) in steps" :key="i" :type="s.done ? 'success' : 'info'" :timestamp="s.time">
          {{ s.text }}
        </el-timeline-item>
      </el-timeline>
    </el-card>

    <el-card shadow="never">
      <template #header><span>处理操作</span></template>
      <el-alert v-if="detail.claimBy" type="success" :closable="false" class="mb" title="该告警已由你认领" />
      <el-form label-width="90px">
        <el-form-item label="处理意见">
          <el-input v-model="opinion" type="textarea" :rows="4" placeholder="填写处理措施、原因分析等" />
        </el-form-item>
        <el-form-item>
          <template v-if="!detail.claimBy">
            <el-button type="primary" @click="claim">认领告警</el-button>
          </template>
          <template v-else>
            <el-button type="primary" @click="saveOpinion">提交处理意见</el-button>
            <el-button type="success" @click="archive">归档闭环</el-button>
          </template>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()

// 模拟详情数据
const detail = ref({
  id: Number(route.query.id) || 1,
  code: 'AL-20260601-001', level: '严重', type: '环境超限', time: '2026-06-01 14:20',
  device: '一号大棚温湿度传感器', parcel: '一号温室大棚',
  content: '一号大棚空气温度达 38℃，超过阈值 35℃，请及时开启风机降温。',
  status: '未处理', claimBy: ''
})

const steps = ref([
  { text: '系统触发告警', time: '2026-06-01 14:20', done: true },
  { text: '检测到环境数据超限，规则「高温自动报警」命中', time: '2026-06-01 14:20', done: true },
  { text: '等待管理员处理', time: '', done: false }
])

const opinion = ref('')

const levelType = l => ({ 一般: 'info', 严重: 'warning', 紧急: 'danger' }[l] || 'info')
const statusType = s => ({ 未处理: 'danger', 处理中: 'warning', 已归档: 'success' }[s] || 'info')

const claim = () => {
  detail.value.claimBy = '当前用户'
  detail.value.status = '处理中'
  steps.value.at(-1).text = '已认领，等待填写处理意见'
  ElMessage.success('已认领告警')
}

const saveOpinion = () => {
  if (!opinion.value.trim()) {
    ElMessage.warning('请填写处理意见')
    return
  }
  steps.value.at(-1).text = '已填写处理意见：' + opinion.value
  ElMessage.success('处理意见已提交')
}

const archive = () => {
  detail.value.status = '已归档'
  steps.value.at(-1).text = '已归档闭环'
  steps.value.push({ text: '告警处置完成，闭环归档', time: new Date().toLocaleString(), done: true })
  ElMessage.success('告警已归档闭环')
  router.push('/alerts/list')
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mb { margin-bottom: 16px; }
</style>