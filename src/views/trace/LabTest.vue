<!--
 页面：农残检测管理
 路由：/trace/lab
 模块：质量溯源（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="批次号">
          <el-input v-model="query.keyword" placeholder="批次号" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="检测结果">
          <el-select v-model="query.result" placeholder="全部" clearable style="width: 130px">
            <el-option label="合格" value="合格" />
            <el-option label="不合格" value="不合格" />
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
          <span>农残检测记录</span>
          <el-button type="primary" v-perm="'lab:create'" @click="openRecord">+ 录入检测结果</el-button>
        </div>
      </template>
      <el-table :data="pagedList" border stripe>
        <el-table-column prop="batchNo" label="批次号" width="160" />
        <el-table-column prop="item" label="检测项目" min-width="140" />
        <el-table-column label="检测结果" width="90">
          <template #default="{ row }">
            <el-tag :type="row.result === '合格' ? 'success' : 'danger'">{{ row.result }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="value" label="检测值" width="110" />
        <el-table-column prop="standard" label="限量标准" width="110" />
        <el-table-column prop="tester" label="检测人" width="90" />
        <el-table-column prop="date" label="检测日期" width="110" />
        <el-table-column label="报告" width="150">
          <template #default="{ row }">
            <el-button v-if="row.reportName" link type="primary">{{ row.reportName }}</el-button>
            <span v-else class="muted">未上传</span>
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

    <el-dialog v-model="recordVisible" title="录入检测结果" width="520px">
      <el-form ref="recordFormRef" :model="recordForm" :rules="recordRules" label-width="90px">
        <el-form-item label="批次号" prop="batchNo">
          <el-select v-model="recordForm.batchNo" style="width: 100%">
            <el-option v-for="b in batches" :key="b" :label="b" :value="b" />
          </el-select>
        </el-form-item>
        <el-form-item label="检测项目" prop="item"><el-input v-model="recordForm.item" /></el-form-item>
        <el-form-item label="检测值" prop="value"><el-input v-model="recordForm.value" placeholder="如 0.02 mg/kg" /></el-form-item>
        <el-form-item label="限量标准" prop="standard"><el-input v-model="recordForm.standard" /></el-form-item>
        <el-form-item label="检测结果" prop="result">
          <el-radio-group v-model="recordForm.result">
            <el-radio label="合格">合格</el-radio>
            <el-radio label="不合格">不合格</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="报告上传" required>
          <el-upload
            v-model:file-list="reportFiles"
            action="#"
            :auto-upload="false"
            :limit="1"
            accept="application/pdf"
            :on-exceed="handleReportExceed"
            drag
          >
            <div>点击或拖拽上传检测报告 PDF（必传）</div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="recordVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRecord">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { batchNoList, mockBatches } from '@/mock/batchData'

// 批次号下拉：由批次单源派生，勿在页内硬编码
const batches = batchNoList
const query = reactive({ keyword: '', result: '' })

const list = ref([
  { id: 1, batchNo: 'PC-20260505-001', item: '有机磷类农药残留', result: '合格', value: '0.02 mg/kg', standard: '≤0.5 mg/kg', tester: '质监科', date: '2026-05-06' },
  { id: 2, batchNo: 'PC-20260520-002', item: '菊酯类农药残留', result: '合格', value: '0.01 mg/kg', standard: '≤0.3 mg/kg', tester: '质监科', date: '2026-05-21' },
  { id: 3, batchNo: 'PC-20260505-001', item: '重金属铅', result: '不合格', value: '0.22 mg/kg', standard: '≤0.1 mg/kg', tester: '质监科', date: '2026-05-06' },
  { id: 4, batchNo: 'PC-20260601-003', item: '有机磷类农药残留', result: '合格', value: '0.05 mg/kg', standard: '≤0.5 mg/kg', tester: '质监科', date: '2026-06-02' }
])

const filteredList = computed(() => list.value.filter(item =>
  (!query.keyword || item.batchNo.includes(query.keyword)) &&
  (!query.result || item.result === query.result)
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

const recordVisible = ref(false)
/** 检测报告（PDF）文件列表：auto-upload=false，随记录一起保存文件名 */
const reportFiles = ref([])
const openRecord = () => {
  reportFiles.value = []
  recordVisible.value = true
}
const handleReportExceed = () => ElMessage.warning('检测报告仅支持上传 1 个 PDF')
const recordFormRef = ref()
const recordForm = reactive({ batchNo: '', item: '有机磷类农药残留', value: '', standard: '≤0.5 mg/kg', result: '合格' })

// 必填项校验：批次号 / 检测项目 / 检测值 / 限量标准
const recordRules = {
  batchNo: [{ required: true, message: '请选择批次', trigger: 'change' }],
  item: [{ required: true, message: '请输入检测项目', trigger: 'blur' }],
  value: [{ required: true, message: '请输入检测值', trigger: 'blur' }],
  standard: [{ required: true, message: '请输入限量标准', trigger: 'blur' }]
}

const saveRecord = () => {
  recordFormRef.value.validate(valid => {
    if (!valid) return
    // 检测报告 PDF 为必传项（与需求“检测报告归档”一致）
    if (!reportFiles.value.length) {
      ElMessage.warning('请上传农残检测报告 PDF')
      return
    }
    // 校验批次存在后，除记录列表外同步写回批次单源（lab 状态 + labRecord 明细）
    const idx = mockBatches.findIndex(b => b.batchNo === recordForm.batchNo)
    if (idx === -1) {
      ElMessage.error('批次不存在，保存失败')
      return
    }
    const record = {
      id: Date.now(),
      date: new Date().toISOString().slice(0, 10),
      tester: '质监科',
      reportName: reportFiles.value[0]?.name || '',
      ...recordForm
    }
    list.value.unshift(record)
    const batch = mockBatches[idx]
    batch.lab = '已检测'
    batch.labRecord = {
      item: recordForm.item,
      result: recordForm.result,
      value: recordForm.value,
      standard: recordForm.standard,
      tester: record.tester,
      date: record.date,
      reportName: record.reportName
    }
    ElMessage.success('检测结果已录入')
    recordVisible.value = false
  })
}
</script>

<style scoped>
.search-card { margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.muted { color: #9ca3af; }
</style>