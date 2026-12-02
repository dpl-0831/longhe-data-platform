<!--
 页面：批次登记/编辑（编辑模式由列表页携带 ?batchNo= 进入）
 路由：/trace/batches/edit
 模块：质量溯源（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ editingBatchNo ? '批次编辑' : '批次采收登记' }}</span>
          <el-button @click="router.back()">返回</el-button>
        </div>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px" style="max-width: 720px">
        <el-form-item label="批次号">
          <el-input v-model="form.batchNo" disabled>
            <template v-if="!editingBatchNo" #append>
              <el-button @click="genBatchNo">自动生成</el-button>
            </template>
          </el-input>
        </el-form-item>
        <div class="grid">
          <el-form-item label="地块" prop="parcel">
            <el-select v-model="form.parcel" style="width: 100%">
              <el-option v-for="p in parcels" :key="p" :label="p" :value="p" />
            </el-select>
          </el-form-item>
          <el-form-item label="作物" prop="crop">
            <el-select v-model="form.crop" style="width: 100%">
              <el-option v-for="c in crops" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
        </div>
        <div class="grid">
          <el-form-item label="采收日期" prop="date">
            <el-date-picker v-model="form.date" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <el-form-item label="产量(kg)" prop="yield">
            <el-input-number v-model="form.yield" :min="0" style="width: 100%" />
          </el-form-item>
        </div>
        <div class="grid">
          <el-form-item label="等级" prop="grade">
            <el-select v-model="form.grade" style="width: 100%">
              <el-option label="特级" value="特级" />
              <el-option label="一级" value="一级" />
              <el-option label="二级" value="二级" />
            </el-select>
          </el-form-item>
          <el-form-item label="采收人" prop="picker">
            <el-input v-model="form.picker" />
          </el-form-item>
        </div>
        <el-form-item label="检测报告上传">
          <el-upload
            v-model:file-list="reportFiles"
            action="#"
            :auto-upload="false"
            :limit="1"
            accept="application/pdf"
            :on-exceed="handleReportExceed"
            drag
          >
            <div>点击或拖拽上传农残检测报告 PDF</div>
          </el-upload>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSave">保存并生成批次号</el-button>
          <el-button @click="router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { genSerial } from '@/utils/genSerial'
import { mockBatches, getBatchByCode, syncBatchNoList } from '@/mock/batchData'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const parcels = ['一号温室大棚', '二号温室大棚', '草莓育苗棚', '果园地块1号']
const crops = ['番茄', '黄瓜', '草莓', '柑橘']

const form = reactive({
  batchNo: '', parcel: '', crop: '', date: '', yield: 100, grade: '一级', picker: '', remark: ''
})

/** 检测报告 PDF 文件列表（auto-upload=false，仅保存文件名） */
const reportFiles = ref([])
const handleReportExceed = () => ElMessage.warning('检测报告仅支持上传 1 个 PDF')

const rules = {
  parcel: [{ required: true, message: '请选择地块', trigger: 'change' }],
  crop: [{ required: true, message: '请选择作物', trigger: 'change' }],
  date: [{ required: true, message: '请选择采收日期', trigger: 'change' }],
  picker: [{ required: true, message: '请输入采收人', trigger: 'blur' }]
}

// 编辑模式：由列表页携带 ?batchNo= 进入，空值即新增登记模式
const editingBatchNo = ref('')

// 编辑模式回填：按批次号从批次单源取数，未命中则提示并保持新增模式
onMounted(() => {
  const no = route.query.batchNo
  if (!no) return
  const target = getBatchByCode(no)
  if (!target) {
    ElMessage.warning('未找到该批次，已切换为新增登记')
    return
  }
  editingBatchNo.value = target.batchNo
  if (target.reportName) reportFiles.value = [{ uid: Date.now(), name: target.reportName }]
  Object.assign(form, {
    batchNo: target.batchNo,
    parcel: target.parcel,
    crop: target.crop,
    date: target.date,
    yield: target.yield,
    grade: target.grade,
    picker: target.picker || '',
    remark: target.remark || ''
  })
})

const genBatchNo = () => {
  // 统一走序号工具：PC-YYYYMMDD-三位序号，与设备编号生成规则保持一致
  form.batchNo = genSerial('PC-', { withDate: true, len: 3 })
}

const handleSave = () => {
  formRef.value.validate(valid => {
    if (!valid) return
    if (!form.batchNo) genBatchNo()

    if (editingBatchNo.value) {
      // 编辑：写回批次单源，未命中目标时提示失败，不误报成功
      const idx = mockBatches.findIndex(b => b.batchNo === editingBatchNo.value)
      if (idx === -1) {
        ElMessage.error('批次不存在，保存失败')
        return
      }
      Object.assign(mockBatches[idx], {
        parcel: form.parcel,
        crop: form.crop,
        date: form.date,
        yield: form.yield,
        grade: form.grade,
        picker: form.picker,
        remark: form.remark,
        reportName: reportFiles.value[0]?.name || ''
      })
      ElMessage.success('批次已更新：' + editingBatchNo.value)
    } else {
      // 新增：落库到批次单源，供列表/检测/溯源码/配置各页共用（D-04：登记后列表联动刷新）
      if (mockBatches.some(b => b.batchNo === form.batchNo)) {
        ElMessage.error('批次号已存在，请重新生成后再保存')
        return
      }
      mockBatches.unshift({
        id: Date.now(),
        batchNo: form.batchNo,
        parcel: form.parcel,
        crop: form.crop,
        date: form.date,
        yield: form.yield,
        grade: form.grade,
        lab: '未检测',
        labRecord: null,
        picker: form.picker,
        remark: form.remark,
        reportName: reportFiles.value[0]?.name || ''
      })
      syncBatchNoList()
      ElMessage.success('批次登记成功：' + form.batchNo)
    }
    router.push('/trace/batches')
  })
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 20px; }
</style>