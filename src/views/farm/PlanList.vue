<!--
 页面：农事计划列表
 路由：/farm/plans
 模块：生产农事（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="计划类型">
          <el-select v-model="query.type" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="地块">
          <el-select v-model="query.parcel" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="p in parcels" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option label="待执行" value="待执行" />
            <el-option label="进行中" value="进行中" />
            <el-option label="已完成" value="已完成" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <div>
            <span>农事计划</span>
            <el-radio-group v-model="view" size="small" style="margin-left: 16px">
              <el-radio-button label="list">列表视图</el-radio-button>
              <el-radio-button label="calendar">日历视图</el-radio-button>
            </el-radio-group>
          </div>
          <el-button type="primary" @click="router.push('/farm/plans/edit')">+ 创建计划</el-button>
        </div>
      </template>

      <el-table v-if="view === 'list'" :data="filteredList" border stripe>
        <el-table-column prop="name" label="计划名称" min-width="140" />
        <el-table-column prop="type" label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="typeColor(row.type)">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="parcel" label="地块" />
        <el-table-column prop="crop" label="作物" width="100" />
        <el-table-column prop="time" label="计划时间" width="170" />
        <el-table-column prop="owner" label="负责人" width="90" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push('/farm/tasks')">派单</el-button>
            <el-button link type="primary" @click="router.push({ path: '/farm/plans/edit', query: { id: row.id } })">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-calendar v-else>
        <template #date-cell="{ data }">
          <div class="cal-cell">
            <div>{{ data.day.split('-')[2] }}</div>
            <div v-for="p in planOfDay(data.day)" :key="p.id" class="cal-tag">{{ p.name }}</div>
          </div>
        </template>
      </el-calendar>

      <el-pagination class="pager" layout="total, prev, pager, next" :total="filteredList.length" :page-size="10" background />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const view = ref('list')
const types = ['播种', '施肥', '打药', '除草', '采收']
const parcels = ['一号温室大棚', '二号温室大棚', '大田地块3号', '草莓育苗棚']

const query = reactive({ type: '', parcel: '', status: '' })

const list = ref([
  { id: 1, name: '番茄苗期施肥', type: '施肥', parcel: '一号温室大棚', crop: '番茄', time: '2026-04-10', owner: '刘念', status: '已完成' },
  { id: 2, name: '黄瓜定植', type: '播种', parcel: '二号温室大棚', crop: '黄瓜', time: '2026-03-15', owner: '戴佩利', status: '已完成' },
  { id: 3, name: '水稻插秧', type: '播种', parcel: '大田地块3号', crop: '水稻', time: '2026-06-01', owner: '刘念', status: '待执行' },
  { id: 4, name: '番茄病虫害防治', type: '打药', parcel: '一号温室大棚', crop: '番茄', time: '2026-05-20', owner: '戴佩利', status: '进行中' },
  { id: 5, name: '草莓采收', type: '采收', parcel: '草莓育苗棚', crop: '草莓', time: '2026-05-05', owner: '刘念', status: '待执行' },
  { id: 6, name: '大田除草', type: '除草', parcel: '大田地块3号', crop: '水稻', time: '2026-06-20', owner: '戴佩利', status: '待执行' }
])

const filteredList = computed(() => list.value.filter(item =>
  (!query.type || item.type === query.type) &&
  (!query.parcel || item.parcel === query.parcel) &&
  (!query.status || item.status === query.status)
))

const typeColor = t => ({ 播种: 'success', 施肥: 'warning', 打药: 'danger', 除草: 'info', 采收: 'primary' }[t] || 'info')
const statusType = s => ({ 待执行: 'info', 进行中: 'warning', 已完成: 'success' }[s] || 'info')

const planOfDay = day => list.value.filter(p => p.time === day)

const handleSearch = () => {}
const handleReset = () => { query.type = ''; query.parcel = ''; query.status = '' }
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.cal-cell { min-height: 60px; }
.cal-tag { background: #ecf5ff; color: #409eff; font-size: 11px; border-radius: 3px; padding: 1px 4px; margin-top: 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
</style>