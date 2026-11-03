<!--
 页面：农资库存列表
 路由：/inventory/list
 模块：农资管理（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="物资名称" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="类别">
          <el-select v-model="query.category" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="query.onlyLow">仅看低库存</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>农资库存</span>
          <el-button type="primary" @click="router.push('/inventory/record')">+ 出入库登记</el-button>
        </div>
      </template>
      <el-table :data="filteredList" border stripe :row-class-name="rowClass">
        <el-table-column prop="name" label="物资名称" min-width="140" />
        <el-table-column prop="category" label="类别" width="90" />
        <el-table-column prop="spec" label="规格" width="110" />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column prop="stock" label="库存余量" width="100" />
        <el-table-column prop="threshold" label="安全阈值" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.stock <= row.threshold ? 'danger' : 'success'">
              {{ row.stock <= row.threshold ? '低库存预警' : '充足' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default>
            <el-button link type="primary" @click="router.push('/inventory/record')">出入库</el-button>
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
const categories = ['种子', '化肥', '农药', '地膜']

const query = reactive({ keyword: '', category: '', onlyLow: false })

const list = ref([
  { name: '番茄种子', category: '种子', spec: '100g/袋', unit: '袋', stock: 120, threshold: 30 },
  { name: '复合肥', category: '化肥', spec: '25kg/袋', unit: '袋', stock: 45, threshold: 50 },
  { name: '尿素', category: '化肥', spec: '50kg/袋', unit: '袋', stock: 80, threshold: 20 },
  { name: '吡虫啉', category: '农药', spec: '500ml/瓶', unit: '瓶', stock: 12, threshold: 10 },
  { name: '多菌灵', category: '农药', spec: '1kg/袋', unit: '袋', stock: 6, threshold: 15 },
  { name: '黑色地膜', category: '地膜', spec: '1.2m×500m', unit: '卷', stock: 30, threshold: 8 }
])

const filteredList = computed(() => list.value.filter(item => {
  const kw = query.keyword.trim()
  const matchKw = !kw || item.name.includes(kw)
  const matchCat = !query.category || item.category === query.category
  const matchLow = !query.onlyLow || item.stock <= item.threshold
  return matchKw && matchCat && matchLow
}))

const rowClass = ({ row }) => (row.stock <= row.threshold ? 'low-row' : '')

const handleSearch = () => {}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
:deep(.low-row) { background: #fef0f0 !important; }
</style>