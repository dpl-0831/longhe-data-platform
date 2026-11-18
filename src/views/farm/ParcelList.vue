<!--
 页面：地块大棚列表
 路由：/farm/parcels
 模块：生产农事（成员B）
-->
<template>
  <div class="page">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :span="8">
        <el-card shadow="never">
          <div class="stat">
            <div class="stat-num">{{ stats.total }}</div>
            <div class="stat-label">地块总数（块）</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div class="stat">
            <div class="stat-num">{{ stats.area }}</div>
            <div class="stat-label">总面积（亩）</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div class="stat">
            <div class="stat-num">{{ stats.planting }}</div>
            <div class="stat-label">在种地块（块）</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="地块编号/名称" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="作物类型">
          <el-select v-model="query.crop" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="c in crops" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 列表 -->
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>地块档案</span>
          <el-button type="primary" @click="router.push('/farm/parcels/edit')">+ 新增地块</el-button>
        </div>
      </template>
      <el-table :data="filteredList" border stripe>
        <el-table-column prop="code" label="地块编号" width="120" />
        <el-table-column prop="name" label="地块名称" width="140" />
        <el-table-column prop="location" label="位置" show-overflow-tooltip />
        <el-table-column prop="area" label="面积(亩)" width="90" />
        <el-table-column prop="soil" label="土壤类型" width="110" />
        <el-table-column prop="crop" label="当前作物" width="110" />
        <el-table-column label="种植周期" width="150">
          <template #default="{ row }">
            {{ row.periodStart }} ~ {{ row.periodEnd || '长期' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '种植中' ? 'success' : 'info'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push({ path: '/farm/parcels/edit', query: { id: row.id } })">编辑</el-button>
            <el-button link type="primary" @click="router.push('/gis')">GIS</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pager"
        layout="total, prev, pager, next"
        :total="filteredList.length"
        :page-size="10"
        background
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { mockParcels } from '@/mock/parcelData'

const router = useRouter()
const crops = ['水稻', '小麦', '番茄', '黄瓜', '草莓', '玉米']

const query = reactive({ keyword: '', crop: '' })

// 与 ParcelEdit 共用同一份数组，编辑保存后返回列表即可看到最新数据
const list = ref(mockParcels)

// 统计卡片实时计算：地块数 / 总面积 / 在种地块数，随地块档案增删改同步刷新
const stats = computed(() => {
  const total = list.value.length
  const area = list.value.reduce((sum, p) => sum + (Number(p.area) || 0), 0)
  const planting = list.value.filter(p => p.status === '种植中').length
  return { total, area: Math.round(area * 10) / 10, planting }
})

const filteredList = computed(() => {
  return list.value.filter(item => {
    const kw = query.keyword.trim()
    const matchKw = !kw || item.name.includes(kw) || item.code.includes(kw)
    const matchCrop = !query.crop || item.crop === query.crop
    return matchKw && matchCrop
  })
})

const handleReset = () => {
  query.keyword = ''
  query.crop = ''
}
</script>

<style scoped>
.stat-row { margin-bottom: 16px; }
.stat { text-align: center; padding: 8px 0; }
.stat-num { font-size: 28px; font-weight: 700; color: #10B981; }
.stat-label { color: #909399; margin-top: 6px; font-size: 13px; }
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
