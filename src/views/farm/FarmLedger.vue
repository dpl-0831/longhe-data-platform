<!--
 页面：农事台账全览
 路由：/farm/ledger
 模块：生产农事（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="地块">
          <el-select v-model="query.parcel" placeholder="全部地块" clearable style="width: 160px">
            <el-option v-for="p in parcels" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间段">
          <el-date-picker v-model="query.range" type="daterange" value-format="YYYY-MM-DD"
            start-placeholder="开始" end-placeholder="结束" style="width: 240px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>农事历史台账（不可篡改 · 全周期记录）</span>
          <el-tag type="success" effect="dark">区块链存证</el-tag>
        </div>
      </template>

      <el-timeline>
        <el-timeline-item
          v-for="item in filteredList"
          :key="item.id"
          :timestamp="item.time"
          :type="item.typeColor"
          placement="top"
        >
          <el-card shadow="never" class="ledger-item">
            <div class="ledger-head">
              <el-tag size="small" :type="item.typeColor">{{ item.type }}</el-tag>
              <span class="parcel">{{ item.parcel }}</span>
              <span class="code muted">流水号 {{ item.code }}</span>
            </div>
            <div class="ledger-body">{{ item.content }}</div>
            <div class="ledger-foot">
              <span>操作人：{{ item.operator }}</span>
              <span v-if="item.photo" class="photo">现场照片已存证</span>
              <span class="hash muted">存证哈希 {{ item.hash }}</span>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'

const query = reactive({ parcel: '', range: [] })

const list = ref([
  { id: 1, time: '2026-06-01 08:30', type: '农事作业', typeColor: 'primary', parcel: '大田地块3号', code: 'LS-20260601-001', content: '执行水稻插秧作业，完成面积 12 亩，用苗 3600 株。', operator: '李农户', photo: true, hash: '0x9f3a...e21b' },
  { id: 2, time: '2026-05-20 09:00', type: '农药使用', typeColor: 'danger', parcel: '一号温室大棚', code: 'LS-20260520-002', content: '使用吡虫啉防治番茄蚜虫，剂量 20ml/亩，安全间隔期 7 天。', operator: '王工人', photo: true, hash: '0x7b1c...aa02' },
  { id: 3, time: '2026-05-10 15:00', type: '施肥', typeColor: 'warning', parcel: '一号温室大棚', code: 'LS-20260510-003', content: '追施复合肥 15kg，配合滴灌进行。', operator: '张农户', photo: false, hash: '0x44e8...7d19' },
  { id: 4, time: '2026-04-12 10:20', type: '农事作业', typeColor: 'primary', parcel: '二号温室大棚', code: 'LS-20260412-004', content: '黄瓜吊蔓整枝作业完成。', operator: '赵工人', photo: true, hash: '0xc2d4...0f77' }
])

/** 地块筛选项由台账数据去重派生，保持单一来源 */
const parcels = [...new Set(list.value.map(item => item.parcel))]

/** 筛选真实生效：地块 + 日期区间（time 前 10 位为 YYYY-MM-DD），空条件返回全部 */
const filteredList = computed(() => list.value.filter(item => {
  if (query.parcel && item.parcel !== query.parcel) return false
  if (Array.isArray(query.range) && query.range.length === 2) {
    const day = item.time.slice(0, 10)
    if (query.range[0] && day < query.range[0]) return false
    if (query.range[1] && day > query.range[1]) return false
  }
  return true
}))

const handleSearch = () => {}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.ledger-item { border-left: 2px solid #10B981; }
.ledger-head { display: flex; align-items: center; gap: 10px; margin-bottom: 6px; }
.ledger-head .parcel { font-weight: 600; }
.ledger-body { color: #303133; margin-bottom: 8px; }
.ledger-foot { display: flex; gap: 20px; font-size: 12px; color: #606266; }
.ledger-foot .photo { color: #e6a23c; }
.muted { color: #c0c4cc; }
</style>