<!--
 页面：农事工单派发
 路由：/farm/tasks
 模块：生产农事（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="工单编号">
          <el-input v-model="query.keyword" placeholder="工单编号/任务名" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="接单状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="(label, val) in TASK_STATUS_TEXT" :key="val" :label="label" :value="val" />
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
          <span>
            农事工单
            <span class="scope-hint">{{ scopeText }}</span>
          </span>
          <el-button type="primary" v-perm="'task:dispatch'" @click="openDispatch">+ 派发工单</el-button>
        </div>
      </template>
      <el-table :data="pagedList" border stripe>
        <el-table-column prop="code" label="工单编号" width="150" />
        <el-table-column prop="name" label="任务名称" min-width="140" />
        <el-table-column prop="parcel" label="地块" />
        <el-table-column prop="park" label="所属园区" width="130" />
        <el-table-column prop="worker" label="指派农户" width="90" />
        <el-table-column prop="time" label="计划时间" width="110" />
        <el-table-column label="接单状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="clockin" label="打卡记录" width="120">
          <template #default="{ row }">
            <span v-if="row.clockin">{{ row.clockin }}</span>
            <span v-else class="muted">未打卡</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewRecord(row)">查看记录</el-button>
            <!-- 改派：仅超管/主管具备 task:redispatch 权限，农户不可见 -->
            <el-button link type="primary" v-perm="'task:redispatch'" @click="reDispatch(row)">改派</el-button>
            <!-- 打卡：执行类操作（超管/农户具备 task:clockin，主管无此操作） -->
            <el-button
              v-if="row.status !== 'done'"
              link
              type="success"
              v-perm="'task:clockin'"
              @click="openClockin(row)"
            >打卡</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pager"
        layout="total, prev, pager, next"
        :total="filteredList.length"
        :page-size="pageSize"
        v-model:current-page="page"
        background
      />
    </el-card>

    <!-- 派发弹窗（新派发 / 改派复用） -->
    <el-dialog v-model="dispatchVisible" :title="editingTask ? '改派农事工单' : '派发农事工单'" width="560px" top="8vh">
      <div style="max-height: 62vh; overflow-y: auto; padding-right: 8px">
      <el-form ref="dispatchFormRef" :model="dispatchForm" :rules="dispatchRules" label-width="100px">
        <el-form-item label="关联计划" prop="plan">
          <el-select v-model="dispatchForm.plan" placeholder="请选择关联计划" style="width: 100%">
            <el-option v-for="p in planOptions" :key="p.id" :label="p.name" :value="p.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="指派农户" prop="worker">
          <el-select v-model="dispatchForm.worker" placeholder="请选择指派对象" style="width: 100%">
            <el-option v-for="w in workers" :key="w" :label="w" :value="w" />
          </el-select>
        </el-form-item>
        <el-form-item label="执行时间" prop="time">
          <el-date-picker v-model="dispatchForm.time" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="dispatchForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      </div>
      <template #footer>
        <el-button @click="dispatchVisible = false">取消</el-button>
        <el-button type="primary" @click="handleDispatch">确认派发</el-button>
      </template>
    </el-dialog>

    <!-- 打卡弹窗：现场照片必填 + 农资消耗登记 -->
    <ClockInDialog v-model="clockinVisible" :task="clockinTask" @confirmed="applyClockin" />

    <!-- 打卡记录：展示时间、农资消耗与现场照片 -->
    <el-dialog v-model="recordVisible" title="打卡记录" width="560px">
      <template v-if="recordTask">
        <el-descriptions :column="2" border size="small" class="record-info">
          <el-descriptions-item label="工单号">{{ recordTask.code }}</el-descriptions-item>
          <el-descriptions-item label="农事项目">{{ recordTask.name }}</el-descriptions-item>
          <el-descriptions-item label="地块">{{ recordTask.parcel }}</el-descriptions-item>
          <el-descriptions-item label="执行人">{{ recordTask.worker }}</el-descriptions-item>
          <el-descriptions-item label="打卡时间">{{ recordTask.clockin || '未打卡' }}</el-descriptions-item>
          <el-descriptions-item label="农资消耗">{{ recordTask.clockinMaterial || '无' }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="recordTask.clockinPhotos?.length" class="record-photos">
          <el-image
            v-for="(src, i) in recordTask.clockinPhotos"
            :key="i"
            :src="src"
            :preview-src-list="recordTask.clockinPhotos"
            :initial-index="i"
            fit="cover"
            class="record-photo"
          />
        </div>
        <el-empty v-else description="该工单暂无现场照片" :image-size="60" />
      </template>
      <template #footer>
        <el-button @click="recordVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { getScopeParks } from '@/utils/permission'
import { genSerial } from '@/utils/genSerial'
import { mockPlans } from '@/mock/planData'
import { mockTasks, nextTaskId, TASK_STATUS_TEXT, TASK_STATUS_TYPE } from '@/mock/taskData'
import { mockStaff } from '@/mock/staffData'
import ClockInDialog from '@/components/ClockInDialog.vue'

const query = reactive({ keyword: '', status: '' })

/* ========== 数据范围隔离（同一模块按角色仅展示管辖数据） ========== */
const userStore = useUserStore()
/** 管辖园区：null=全部园区（超管）；数组=限定园区（主管/农户） */
const scopeParks = getScopeParks(userStore.role)
/** 农户另按本人名下地块二次过滤；主管/农户无此限制 */
const scopePlots = userStore.userInfo?.plots || null

/** 页头数据范围提示（便于验收各角色的数据隔离效果） */
const scopeText = computed(() => {
  if (!scopeParks) return '数据范围：全部园区'
  if (scopePlots) return `数据范围：本人名下地块（${scopePlots.join('、')}）`
  return `数据范围：${scopeParks.join('、')}`
})

// 工单单源：与 mock/taskData.js 共用同一数组，派发/改派/打卡写回后农户首页同步可见
const list = ref(mockTasks)

// 员工档案单源：指派对象取在职的农户/工人
const staffList = ref(mockStaff)
const workers = computed(() =>
  staffList.value.filter(s => s.status === '在职' && s.post !== '技术员').map(s => s.name)
)

// 关联计划选项：农事计划单源
const planOptions = mockPlans

const filteredList = computed(() => list.value.filter(item => {
  // 1. 园区范围：主管/农户仅见管辖园区工单，超管见全部
  if (scopeParks && !scopeParks.includes(item.park)) return false
  // 2. 农户仅见本人名下地块的工单
  if (scopePlots && !scopePlots.includes(item.parcel)) return false
  // 3. 关键字与状态筛选
  return (!query.keyword || item.code.includes(query.keyword) || item.name.includes(query.keyword)) &&
    (!query.status || item.status === query.status)
}))

/* ========== 分页：computed + slice 真实分页 ========== */
const page = ref(1)
const pageSize = 10
const pagedList = computed(() =>
  filteredList.value.slice((page.value - 1) * pageSize, page.value * pageSize)
)

const statusText = s => TASK_STATUS_TEXT[s] || s
const statusType = s => TASK_STATUS_TYPE[s] || 'info'

/* ========== 派发 / 改派弹窗 ========== */
const dispatchVisible = ref(false)
const dispatchFormRef = ref()
const editingTask = ref(null) // null=新派发模式，否则为改派目标工单
const dispatchForm = reactive({ plan: '', worker: '', time: '', remark: '' })

const dispatchRules = {
  plan: [{ required: true, message: '请选择关联计划', trigger: 'change' }],
  worker: [{ required: true, message: '请选择指派农户', trigger: 'change' }],
  time: [{ required: true, message: '请选择执行时间', trigger: 'change' }]
}

const openDispatch = () => {
  editingTask.value = null
  Object.assign(dispatchForm, { plan: '', worker: '', time: '', remark: '' })
  dispatchVisible.value = true
}

const reDispatch = row => {
  editingTask.value = row
  Object.assign(dispatchForm, { plan: row.name, worker: row.worker, time: row.time, remark: row.remark || '' })
  dispatchVisible.value = true
}

/** 派发/改派：写回共享任务数组，未命中目标时报错不误报成功 */
const handleDispatch = () => {
  dispatchFormRef.value?.validate(valid => {
    if (!valid) return
    if (editingTask.value) {
      const idx = list.value.findIndex(t => t.id === editingTask.value.id)
      if (idx === -1) {
        ElMessage.error('工单不存在，保存失败')
        return
      }
      Object.assign(list.value[idx], {
        name: dispatchForm.plan,
        worker: dispatchForm.worker,
        time: dispatchForm.time,
        remark: dispatchForm.remark
      })
      ElMessage.success('工单改派成功')
    } else {
      // 新派发：地块/园区由关联计划与既有工单推导
      const parcel = mockPlans.find(p => p.name === dispatchForm.plan)?.parcel || ''
      const park = list.value.find(t => t.parcel === parcel)?.park || '示范一号园区'
      list.value.push({
        id: nextTaskId(),
        code: genSerial('GD-', { withDate: true, len: 4 }),
        name: dispatchForm.plan,
        parcel,
        park,
        worker: dispatchForm.worker,
        time: dispatchForm.time,
        actualTime: '',
        status: 'pending',
        clockin: '',
        remark: dispatchForm.remark
      })
      ElMessage.success('工单派发成功')
    }
    dispatchVisible.value = false
  })
}

/** 打卡记录弹窗：展示时间、农资消耗与现场照片 */
const recordVisible = ref(false)
const recordTask = ref(null)
const viewRecord = (row) => {
  recordTask.value = row
  recordVisible.value = true
}

/** 打卡弹窗（现场照片必填 + 农资消耗登记） */
const clockinVisible = ref(false)
const clockinTask = ref(null)
const openClockin = (row) => {
  clockinTask.value = row
  clockinVisible.value = true
}

/** 打卡提交：写回共享工单数组，农户首页同步可见 */
const applyClockin = (payload) => {
  const idx = list.value.findIndex((t) => t.id === payload.id)
  if (idx === -1) {
    ElMessage.error('工单不存在，打卡失败')
    return
  }
  Object.assign(list.value[idx], {
    status: 'done',
    actualTime: payload.actualTime,
    clockin: payload.clockin,
    clockinPhotos: payload.clockinPhotos,
    clockinMaterial: payload.clockinMaterial
  })
  ElMessage.success(`工单 ${list.value[idx].code} 打卡成功，待主管确认`)
}

const handleSearch = () => { page.value = 1 }
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.scope-hint { margin-left: 10px; font-size: 12px; color: #9ca3af; font-weight: 400; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.record-info { margin-bottom: 16px; }
.record-photos { display: flex; flex-wrap: wrap; gap: 8px; }
.record-photo { width: 96px; height: 96px; border-radius: 8px; }
.muted { color: #c0c4cc; }
</style>
