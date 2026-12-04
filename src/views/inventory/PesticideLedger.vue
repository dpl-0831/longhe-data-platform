<!--
 页面：农药专属台账
 路由：/inventory/pesticide
 模块：农资管理（成员B）—— 满足国家监管：安全间隔期、使用地块、空瓶回收
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="农药名称">
          <el-input v-model="query.keyword" placeholder="名称/登记证号" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="地块">
          <el-select v-model="query.parcel" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="p in parcels" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="query.onlyUnrecycled">仅看未回收空瓶</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>农药使用台账（合规监管）</span>
          <el-tag type="danger">禁止超范围使用</el-tag>
        </div>
      </template>
      <el-table :data="filteredList" border stripe>
        <el-table-column prop="name" label="农药名称" width="110" />
        <el-table-column prop="regNo" label="登记证号" width="140" />
        <el-table-column prop="parcel" label="使用地块" />
        <el-table-column prop="crop" label="作物" width="90" />
        <el-table-column prop="time" label="使用时间" width="110" />
        <el-table-column prop="dose" label="剂量" width="100" />
        <el-table-column label="安全间隔期" width="100">
          <template #default="{ row }">
            <el-tag type="warning" size="small">{{ row.interval }}天</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="空瓶回收" width="90">
          <template #default="{ row }">
            <el-tag :type="row.recycled ? 'success' : 'danger'" size="small">
              {{ row.recycled ? '已回收' : '未回收' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operator" label="操作人" width="90" />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.recycled" link type="primary" v-perm="'pesticide:recycle'" @click="markRecycled(row)">标记回收</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" layout="total, prev, pager, next" :total="filteredList.length" :page-size="10" background />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'

const parcels = ['一号温室大棚', '二号温室大棚', '大田地块3号']
const query = reactive({ keyword: '', parcel: '', onlyUnrecycled: false })

const list = ref([
  { id: 1, name: '吡虫啉', regNo: 'PD20181023', parcel: '一号温室大棚', crop: '番茄', time: '2026-05-20', dose: '20ml/亩', interval: 7, recycled: false, operator: '王工人' },
  { id: 2, name: '多菌灵', regNo: 'PD20150586', parcel: '二号温室大棚', crop: '黄瓜', time: '2026-04-18', dose: '50g/亩', interval: 10, recycled: true, operator: '赵工人' },
  { id: 3, name: '阿维菌素', regNo: 'PD20060112', parcel: '一号温室大棚', crop: '番茄', time: '2026-05-10', dose: '30ml/亩', interval: 14, recycled: false, operator: '王工人' },
  { id: 4, name: '草甘膦', regNo: 'PD20090034', parcel: '大田地块3号', crop: '水稻', time: '2026-04-02', dose: '200ml/亩', interval: 15, recycled: true, operator: '李农户' }
])

const filteredList = computed(() => list.value.filter(item => {
  const kw = query.keyword.trim()
  const matchKw = !kw || item.name.includes(kw) || item.regNo.includes(kw)
  const matchParcel = !query.parcel || item.parcel === query.parcel
  const matchRecycle = !query.onlyUnrecycled || !item.recycled
  return matchKw && matchParcel && matchRecycle
}))

const markRecycled = row => {
  row.recycled = true
  ElMessage.success('已标记空瓶回收')
}

const handleSearch = () => {}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>