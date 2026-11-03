<!--
 页面：告警消息列表
 路由：/alerts/list
 模块：告警中心（成员B）—— 未读红点、级别筛选
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="告警级别">
          <el-select v-model="query.level" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option label="未处理" value="未处理" />
            <el-option label="处理中" value="处理中" />
            <el-option label="已归档" value="已归档" />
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
      <el-table :data="filteredList" border stripe @row-click="goDetail">
        <el-table-column label="" width="50">
          <template #default="{ row }">
            <el-badge v-if="!row.read" is-dot class="read-dot" />
          </template>
        </el-table-column>
        <el-table-column prop="code" label="告警编号" width="140" />
        <el-table-column label="级别" width="90">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="告警类型" width="120" />
        <el-table-column prop="content" label="告警内容" min-width="220" show-overflow-tooltip />
        <el-table-column prop="time" label="时间" width="160" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" layout="total, prev, pager, next" :total="filteredList.length" :page-size="10" background />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const levels = ['一般', '严重', '紧急']
const query = reactive({ level: '', status: '' })

const list = ref([
  { id: 1, code: 'AL-20260601-001', level: '严重', type: '环境超限', content: '一号大棚空气温度达 38℃，超过阈值 35℃', time: '2026-06-01 14:20', status: '未处理', read: false },
  { id: 2, code: 'AL-20260601-002', level: '紧急', type: '设备离线', content: '三号大棚滴灌控制器离线超 3 分钟', time: '2026-06-01 13:05', status: '处理中', read: false },
  { id: 3, code: 'AL-20260531-001', level: '一般', type: '库存不足', content: '多菌灵库存 6 袋，低于安全阈值 15 袋', time: '2026-05-31 09:00', status: '已归档', read: true },
  { id: 4, code: 'AL-20260530-003', level: '严重', type: '环境超限', content: '大田地块3号土壤湿度低至 15%', time: '2026-05-30 16:40', status: '未处理', read: false }
])

const unreadCount = computed(() => list.value.filter(i => !i.read).length)

const filteredList = computed(() => list.value.filter(item =>
  (!query.level || item.level === query.level) &&
  (!query.status || item.status === query.status)
))

const levelType = l => ({ 一般: 'info', 严重: 'warning', 紧急: 'danger' }[l] || 'info')
const statusType = s => ({ 未处理: 'danger', 处理中: 'warning', 已归档: 'success' }[s] || 'info')

const goDetail = row => {
  row.read = true
  router.push({ path: '/alerts/detail', query: { id: row.id } })
}
const markAllRead = () => list.value.forEach(i => (i.read = true))
const handleSearch = () => {}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.read-dot { margin-right: 4px; }
.el-table { cursor: pointer; }
</style>