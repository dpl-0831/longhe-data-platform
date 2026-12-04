<!--
 页面：采收批次列表
 路由：/trace/batches
 模块：质量溯源（成员B）
-->
<template>
  <div class="page">
    <!-- ==================== 溯源统计卡片 ==================== -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">批次总数</p>
          <p class="stat-value">{{ stats.total }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">已发布溯源码</p>
          <p class="stat-value stat-value--success">{{ stats.published }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">检测合格率</p>
          <p class="stat-value stat-value--success">{{ stats.passRate }}%</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">累计扫码量</p>
          <p class="stat-value">{{ stats.scanCount }}</p>
        </div>
      </el-col>
    </el-row>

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
          <el-button type="primary" v-perm="'batch:create'" @click="router.push('/trace/batches/edit')">+ 登记批次</el-button>
        </div>
      </template>
      <el-table :data="pagedList" border stripe>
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
        <!-- 监管人员为只读角色：整列写操作入口隐藏 -->
        <el-table-column v-if="canEdit" label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push({ path: '/trace/qrcode', query: { batchNo: row.batchNo } })">生成溯源码</el-button>
            <el-button link type="primary" @click="router.push({ path: '/trace/batches/edit', query: { batchNo: row.batchNo } })">编辑</el-button>
            <el-button link type="primary" @click="router.push({ path: '/trace/config', query: { batchNo: row.batchNo } })">配置</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pager"
        layout="total, prev, pager, next"
        :total="filteredList.length"
        :page-size="pageSize"
        :current-page="page"
        @current-change="handlePageChange"
        background
      />
    </el-card>
  </div>
</template>

<script setup>
import { reactive, computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { mockBatches, syncBatchNoList } from '@/mock/batchData'
import { useUserStore } from '@/store/user'
import { can } from '@/utils/permission'

const router = useRouter()
const userStore = useUserStore()
/** 是否具备批次写权限（监管人员为只读，操作列整体隐藏） */
const canEdit = computed(() => can(userStore.role, 'batch:edit'))
const parcels = ['一号温室大棚', '二号温室大棚', '草莓育苗棚', '果园地块1号']

const query = reactive({ keyword: '', parcel: '', lab: '' })

// 批次数据单源：与 LabTest / TraceConfig / QrcodeGenerate / TraceH5 共用
const list = ref(mockBatches)

/** 溯源统计：批次总数 / 已发布溯源码 / 检测合格率 / 累计扫码量（由批次单源实时计算） */
const stats = computed(() => {
  const detected = list.value.filter((b) => b.lab === '已检测')
  const qualified = detected.filter((b) => b.labRecord?.result === '合格').length
  return {
    total: list.value.length,
    published: list.value.filter((b) => b.published).length,
    passRate: detected.length ? Math.round((qualified / detected.length) * 100) : 0,
    scanCount: list.value.reduce((sum, b) => sum + (b.scanCount || 0), 0)
  }
})

const filteredList = computed(() => list.value.filter(item =>
  (!query.keyword || item.batchNo.includes(query.keyword)) &&
  (!query.parcel || item.parcel === query.parcel) &&
  (!query.lab || item.lab === query.lab)
))

// 真分页：computed + slice，避免分页控件只做摆设
const page = ref(1)
const pageSize = 10
const pagedList = computed(() =>
  filteredList.value.slice((page.value - 1) * pageSize, page.value * pageSize)
)

const handlePageChange = val => {
  page.value = val
}

const handleSearch = () => {
  page.value = 1
}

/** 删除：二次确认后从批次单源移除（splice 保持共享引用，各页同步可见） */
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除批次「${row.batchNo}」吗？删除后该批次检测与溯源数据不再可见`, '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return // 用户取消
  }
  const idx = mockBatches.findIndex(b => b.id === row.id)
  if (idx === -1) {
    ElMessage.error('批次不存在，删除失败')
    return
  }
  mockBatches.splice(idx, 1)
  syncBatchNoList() // 下拉选项与主数据保持同步，避免其他页出现幽灵批次
  // 当前页删空后回退一页
  const maxPage = Math.max(1, Math.ceil(filteredList.value.length / pageSize))
  if (page.value > maxPage) page.value = maxPage
  ElMessage.success('删除成功')
}
</script>

<style scoped>
.stat-row { margin-bottom: 16px; }
.stat-card {
  padding: 18px 20px;
  margin-bottom: 12px;
  background-color: #ffffff;
  border-radius: 14px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}
.stat-label { margin-bottom: 10px; font-size: 13px; color: #9ca3af; }
.stat-value { font-size: 28px; font-weight: 700; line-height: 1.1; color: #111827; }
.stat-value--success { color: #10b981; }
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>