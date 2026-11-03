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
          <span>农事工单</span>
          <el-button type="primary" @click="dispatchVisible = true">+ 派发工单</el-button>
        </div>
      </template>
      <el-table :data="filteredList" border stripe>
        <el-table-column prop="code" label="工单编号" width="130" />
        <el-table-column prop="name" label="任务名称" min-width="140" />
        <el-table-column prop="parcel" label="地块" />
        <el-table-column prop="worker" label="指派农户" width="90" />
        <el-table-column prop="time" label="计划时间" width="110" />
        <el-table-column label="接单状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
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
            <el-button link type="primary" @click="reDispatch(row)">改派</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" layout="total, prev, pager, next" :total="filteredList.length" :page-size="10" background />
    </el-card>

    <!-- 派发弹窗 -->
    <el-dialog v-model="dispatchVisible" title="派发农事工单" width="560px">
      <el-form :model="dispatchForm" label-width="100px">
        <el-form-item label="关联计划">
          <el-select v-model="dispatchForm.plan" style="width: 100%">
            <el-option v-for="p in plans" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="指派农户">
          <el-select v-model="dispatchForm.worker" style="width: 100%">
            <el-option v-for="w in workers" :key="w" :label="w" :value="w" />
          </el-select>
        </el-form-item>
        <el-form-item label="执行时间">
          <el-date-picker v-model="dispatchForm.time" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="dispatchForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dispatchVisible = false">取消</el-button>
        <el-button type="primary" @click="handleDispatch">确认派发</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'

const query = reactive({ keyword: '', status: '' })
const statuses = ['待接单', '已接单', '进行中', '已完成']
const plans = ['番茄苗期施肥', '黄瓜定植', '水稻插秧', '番茄病虫害防治', '草莓采收']
const workers = ['张农户', '李农户', '王工人', '赵工人']

const list = ref([
  { id: 1, code: 'GD-2026041001', name: '番茄苗期施肥', parcel: '一号温室大棚', worker: '张农户', time: '2026-04-10', status: '已完成', clockin: '04-10 08:20 打卡' },
  { id: 2, code: 'GD-2026060102', name: '水稻插秧', parcel: '大田地块3号', worker: '李农户', time: '2026-06-01', status: '待接单', clockin: '' },
  { id: 3, code: 'GD-2026052003', name: '番茄病虫害防治', parcel: '一号温室大棚', worker: '王工人', time: '2026-05-20', status: '进行中', clockin: '05-20 09:00 打卡' },
  { id: 4, code: 'GD-2026050504', name: '草莓采收', parcel: '草莓育苗棚', worker: '赵工人', time: '2026-05-05', status: '已接单', clockin: '' },
  { id: 5, code: 'GD-2026062005', name: '大田除草', parcel: '大田地块3号', worker: '李农户', time: '2026-06-20', status: '待接单', clockin: '' }
])

const filteredList = computed(() => list.value.filter(item =>
  (!query.keyword || item.code.includes(query.keyword) || item.name.includes(query.keyword)) &&
  (!query.status || item.status === query.status)
))

const statusType = s => ({ 待接单: 'info', 已接单: 'warning', 进行中: 'primary', 已完成: 'success' }[s] || 'info')

const dispatchVisible = ref(false)
const dispatchForm = reactive({ plan: '', worker: '', time: '', remark: '' })

const viewRecord = row => ElMessage.info(`查看工单 ${row.code} 的打卡记录与现场照片`)

const reDispatch = row => {
  dispatchForm.plan = row.name
  dispatchForm.worker = row.worker
  dispatchVisible.value = true
}

const handleDispatch = () => {
  if (!dispatchForm.plan || !dispatchForm.worker) {
    ElMessage.warning('请选择计划与农户')
    return
  }
  ElMessage.success('工单派发成功')
  dispatchVisible.value = false
}

const handleSearch = () => {}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.muted { color: #c0c4cc; }
</style>