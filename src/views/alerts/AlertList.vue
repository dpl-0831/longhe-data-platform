<!--
 页面：告警消息列表
 路由：/alerts/list
 模块：告警中心（成员B）—— 未读红点、级别/状态筛选、认领/归档快捷操作
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="告警级别">
          <el-select v-model="query.level" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="l in ALERT_LEVELS" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="s in ALERT_STATUS" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="markAllRead">全部标为已读</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>告警消息</span>
          <el-badge :value="unreadCount" :hidden="unreadCount === 0">
            <el-button size="small" text>未读</el-button>
          </el-badge>
        </div>
      </template>
      <el-table :data="pagedList" border stripe @row-click="goDetail">
        <el-table-column label="" width="50">
          <template #default="{ row }">
            <el-badge v-if="!row.read" is-dot class="read-dot" />
          </template>
        </el-table-column>
        <el-table-column prop="code" label="告警编号" width="150" />
        <el-table-column label="级别" width="90">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="告警类型" width="110" />
        <el-table-column prop="content" label="告警内容" min-width="220" show-overflow-tooltip />
        <el-table-column prop="time" label="时间" width="150" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === '未处理'"
              v-perm="'alert:handle'"
              link
              type="primary"
              @click.stop="claim(row)"
            >认领</el-button>
            <el-button
              v-if="row.status === '已派单' && isMine(row)"
              link
              type="warning"
              @click.stop="openFeedback(row)"
            >反馈</el-button>
            <el-button
              v-else-if="row.status === '已派单'"
              v-perm="'alert:handle'"
              link
              type="warning"
              @click.stop="goDetail(row)"
            >查看</el-button>
            <el-button
              v-if="row.status === '处理中'"
              v-perm="'alert:handle'"
              link
              type="success"
              @click.stop="archive(row)"
            >归档</el-button>
            <span v-if="row.status === '已归档'" class="closed-tip">已闭环</span>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pager"
        layout="total, prev, pager, next"
        :total="filteredList.length"
        :page-size="PAGE_SIZE"
        v-model:current-page="currentPage"
        background
      />
    </el-card>

    <!-- 处理反馈弹窗：被派单人（含农户）登录后在此反馈处理结果 -->
    <el-dialog v-model="feedbackVisible" title="提交处理反馈" width="520px" destroy-on-close>
      <div class="feedback-info">
        <div class="info-row">
          <span class="info-label">告警内容</span>
          <span class="info-value">{{ currentRow?.content }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">派单要求</span>
          <span class="info-value">{{ currentRow?.assignNote || '按现场实际情况处理' }}</span>
        </div>
      </div>

      <el-form label-position="top">
        <el-form-item label="处理意见" required>
          <el-input
            v-model="feedbackForm.opinion"
            type="textarea"
            :rows="3"
            placeholder="请描述现场处理措施与结果"
          />
        </el-form-item>
        <el-form-item label="处理结果">
          <el-select v-model="feedbackForm.result" style="width: 100%">
            <el-option v-for="item in ALERT_RESULTS" :key="item" :label="item" :value="item" />
          </el-select>
          <div v-if="feedbackForm.result === '需现场维修'" class="repair-tip">
            提交后将自动生成设备维修工单，进入维修派单流程
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="feedbackVisible = false">取消</el-button>
        <el-button type="primary" @click="submitFeedback">提交反馈</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  mockAlerts,
  ALERT_LEVELS,
  ALERT_STATUS,
  ALERT_RESULTS,
  ALERT_LEVEL_TAG,
  ALERT_STATUS_TAG,
  settleStep
} from '@/mock/alertData'
import { createRepair, pickDeviceId, pickDeviceName } from '@/mock/repairData'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const query = reactive({ level: '', status: '' })

/** 当前登录人昵称（农户登录后只看派给自己的告警） */
const myNickname = computed(() => userStore.userInfo?.nickname || '')
const isFarmer = computed(() => userStore.role === 'farmer')

/** 是否派给当前登录人 */
const isMine = (row) =>
  row.assignedTo === myNickname.value ||
  (!!row.assignedUsername && row.assignedUsername === userStore.userInfo?.username)

// 与告警详情页/告警中心同源：认领、归档直接写回共享数组，各页同步可见
const list = ref(mockAlerts)

const PAGE_SIZE = 10
const currentPage = ref(1)

const unreadCount = computed(() => list.value.filter(i => !i.read).length)

const filteredList = computed(() => list.value.filter(item =>
  (!query.level || item.level === query.level) &&
  (!query.status || item.status === query.status) &&
  // 农户（被派单人）只看派给自己的告警，管理员看全部
  (!isFarmer.value || isMine(item))
))

// 分页展示：computed + slice，避免整表渲染
const pagedList = computed(() =>
  filteredList.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

// 筛选条件变化时回到第一页，避免停留在超出范围的空页
watch(() => [query.level, query.status], () => { currentPage.value = 1 })

const levelType = l => ALERT_LEVEL_TAG[l] || 'info'
const statusType = s => ALERT_STATUS_TAG[s] || 'info'

const goDetail = row => {
  row.read = true
  router.push({ path: '/alerts/detail', query: { id: row.id } })
}

const markAllRead = () => list.value.forEach(i => (i.read = true))
const handleSearch = () => {}

/** 认领：findIndex 写回共享数组，未命中报错 */
const claim = row => {
  const idx = list.value.findIndex(i => i.id === row.id)
  if (idx === -1) {
    ElMessage.error('告警不存在，认领失败')
    return
  }
  Object.assign(list.value[idx], { status: '处理中', claimBy: myNickname.value || '当前用户', read: true })
  settleStep(list.value[idx], '已认领告警，等待填写处理意见')
  ElMessage.success('已认领告警')
}

/** 归档：findIndex 写回共享数组，未命中报错 */
const archive = row => {
  const idx = list.value.findIndex(i => i.id === row.id)
  if (idx === -1) {
    ElMessage.error('告警不存在，归档失败')
    return
  }
  Object.assign(list.value[idx], { status: '已归档', read: true })
  settleStep(list.value[idx], '归档闭环')
  ElMessage.success('告警已归档闭环')
}

/* ========== 处理反馈（被派单人登录后填写，农户同样适用） ========== */
const feedbackVisible = ref(false)
const currentRow = ref(null)
const feedbackForm = reactive({ opinion: '', result: '已解决' })

/** 打开反馈弹窗 */
const openFeedback = (row) => {
  currentRow.value = row
  feedbackForm.opinion = ''
  feedbackForm.result = '已解决'
  row.read = true
  feedbackVisible.value = true
}

/** 提交反馈：归档闭环；需现场维修时联动生成维修工单 */
const submitFeedback = () => {
  if (!feedbackForm.opinion.trim()) {
    ElMessage.warning('请填写处理意见')
    return
  }
  const idx = list.value.findIndex(i => i.id === currentRow.value.id)
  if (idx === -1) {
    ElMessage.error('告警不存在，反馈失败')
    return
  }
  const target = list.value[idx]
  Object.assign(target, {
    status: '已归档',
    claimBy: myNickname.value || target.assignedTo || '当前用户',
    opinion: feedbackForm.opinion,
    result: feedbackForm.result,
    read: true
  })
  settleStep(target, `${target.claimBy} 已反馈处理结果`)
  target.steps.push({
    text: `处理反馈归档（${feedbackForm.result}）`,
    time: new Date().toLocaleString(),
    done: true
  })

  if (feedbackForm.result === '需现场维修') {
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
      ElMessage.success(`反馈已提交，并生成维修工单 ${res.repair.code}`)
    } else {
      ElMessage.warning(`反馈已提交；维修工单未新建：${res.reason}`)
    }
  } else {
    ElMessage.success('反馈已提交，告警归档闭环')
  }
  feedbackVisible.value = false
}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.read-dot { margin-right: 4px; }
.closed-tip { color: #909399; font-size: 12px; }
.el-table { cursor: pointer; }

/* ========== 反馈弹窗 ========== */
.feedback-info {
  padding: 4px 16px;
  margin-bottom: 16px;
  border-radius: 10px;
  background-color: #f8fafc;
}

.info-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 0;
  border-bottom: 1px solid #f1f5f9;

  &:last-child {
    border-bottom: none;
  }
}

.info-label {
  flex-shrink: 0;
  color: #9ca3af;
  font-size: 12px;
}

.info-value {
  color: #111827;
  font-size: 13px;
  text-align: right;
}

.repair-tip {
  margin-top: 6px;
  font-size: 12px;
  color: #d97706;
}
</style>
