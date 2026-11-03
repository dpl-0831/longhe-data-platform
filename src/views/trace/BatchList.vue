<!--
 页面：采收批次列表
 路由：/trace/batches
 模块：质量溯源（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="批次号">
          <el-input v-model="query.keyword" placeholder="批次号" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="地块">
          <el-select v-model="query.parcel" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="p in parcels" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="检测状态">
          <el-select v-model="query.lab" placeholder="全部" clearable style="width: 130px">
            <el-option label="已检测" value="已检测" />
            <el-option label="未检测" value="未检测" />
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
          <span>采收批次</span>
          <el-button type="primary" @click="router.push('/trace/batches/edit')">+ 登记批次</el-button>
        </div>
      </template>
      <el-table :data="filteredList" border stripe>
        <el-table-column prop="batchNo" label="批次号" width="160" />
        <el-table-column prop="parcel" label="地块" />
        <el-table-column prop="crop" label="作物" width="90" />
        <el-table-column prop="date" label="采收日期" width="110" />
        <el-table-column prop="yield" label="产量(kg)" width="100" />
        <el-table-column prop="grade" label="等级" width="80">
          <template #default="{ row }">
            <el-tag :type="row.grade === '特级' ? 'danger' : row.grade === '一级' ? 'warning' : 'info'" size="small">{{ row.grade }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="检测报告" width="100">
          <template #default="{ row }">
            <el-tag :type="row.lab === '已检测' ? 'success' : 'info'" size="small">{{ row.lab }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push('/trace/qrcode')">生成溯源码</el-button>
            <el-button link type="primary" @click="router.push('/trace/config')">配置</el-button>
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
const parcels = ['一号温室大棚', '二号温室大棚', '草莓育苗棚', '果园地块1号']

const query = reactive({ keyword: '', parcel: '', lab: '' })

const list = ref([
  { id: 1, batchNo: 'PC-20260505-001', parcel: '草莓育苗棚', crop: '草莓', date: '2026-05-05', yield: 620, grade: '特级', lab: '已检测' },
  { id: 2, batchNo: 'PC-20260520-002', parcel: '一号温室大棚', crop: '番茄', date: '2026-05-20', yield: 1500, grade: '一级', lab: '已检测' },
  { id: 3, batchNo: 'PC-20260601-003', parcel: '二号温室大棚', crop: '黄瓜', date: '2026-06-01', yield: 980, grade: '一级', lab: '未检测' },
  { id: 4, batchNo: 'PC-20260515-004', parcel: '果园地块1号', crop: '柑橘', date: '2026-05-15', yield: 2400, grade: '二级', lab: '未检测' }
])

const filteredList = computed(() => list.value.filter(item =>
  (!query.keyword || item.batchNo.includes(query.keyword)) &&
  (!query.parcel || item.parcel === query.parcel) &&
  (!query.lab || item.lab === query.lab)
))

const handleSearch = () => {}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>