<!--
 页面：农资出入库登记
 路由：/inventory/record
 模块：农资管理（成员B）—— 出库强制校验库存余量
-->
<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :span="10">
        <el-card shadow="never">
          <template #header><span>出入库登记</span></template>
          <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
            <el-form-item label="类型" prop="type">
              <el-radio-group v-model="form.type">
                <el-radio-button label="入库">入库</el-radio-button>
                <el-radio-button label="出库">出库</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="物资" prop="material">
              <el-select v-model="form.material" style="width: 100%" @change="onMaterialChange">
                <el-option v-for="m in materials" :key="m.name" :label="m.name" :value="m.name" />
              </el-select>
            </el-form-item>

            <!-- 库存联动提示 -->
            <el-alert v-if="currentStock !== null" :type="currentStock <= 0 ? 'error' : 'info'" :closable="false" class="stock-tip">
              <template #title>
                当前库存余量：<b>{{ currentStock }}</b> {{ currentUnit }}
                <span v-if="currentStock <= currentThreshold" class="low-tip">（低于安全阈值 {{ currentThreshold }}）</span>
              </template>
            </el-alert>

            <div class="grid">
              <el-form-item label="数量" prop="qty">
                <el-input-number v-model="form.qty" :min="1" style="width: 100%" />
              </el-form-item>
              <el-form-item :label="form.type === '入库' ? '供应商' : '领用人'" prop="party">
                <el-input v-model="form.party" />
              </el-form-item>
            </div>
            <el-form-item label="经办人" prop="operator">
              <el-input v-model="form.operator" />
            </el-form-item>
            <el-form-item label="时间">
              <el-date-picker v-model="form.time" type="datetime" value-format="YYYY-MM-DD HH:mm" style="width: 100%" />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="2" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleSubmit">确认登记</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="14">
        <el-card shadow="never">
          <template #header><span>出入库流水</span></template>
          <el-table :data="records" border stripe size="small">
            <el-table-column prop="time" label="时间" width="140" />
            <el-table-column label="类型" width="70">
              <template #default="{ row }">
                <el-tag :type="row.type === '入库' ? 'success' : 'warning'" size="small">{{ row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="material" label="物资" min-width="110" />
            <el-table-column prop="qty" label="数量" width="70" />
            <el-table-column prop="party" label="往来方" width="90" />
            <el-table-column prop="operator" label="经办人" width="80" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'

const formRef = ref()

// 库存数据（与库存列表页同源）
const materials = ref([
  { name: '番茄种子', stock: 120, unit: '袋', threshold: 30 },
  { name: '复合肥', stock: 45, unit: '袋', threshold: 50 },
  { name: '尿素', stock: 80, unit: '袋', threshold: 20 },
  { name: '吡虫啉', stock: 12, unit: '瓶', threshold: 10 },
  { name: '多菌灵', stock: 6, unit: '袋', threshold: 15 },
  { name: '黑色地膜', stock: 30, unit: '卷', threshold: 8 }
])

const form = reactive({ type: '入库', material: '', qty: 1, party: '', operator: '', time: '', remark: '' })

const current = computed(() => materials.value.find(m => m.name === form.material))
const currentStock = computed(() => (current.value ? current.value.stock : null))
const currentUnit = computed(() => (current.value ? current.value.unit : ''))
const currentThreshold = computed(() => (current.value ? current.value.threshold : 0))

const records = ref([
  { time: '2026-05-20 09:00', type: '出库', material: '吡虫啉', qty: 5, party: '王工人', operator: '刘念' },
  { time: '2026-05-15 14:30', type: '入库', material: '复合肥', qty: 30, party: '农资商贸公司', operator: '戴佩利' },
  { time: '2026-05-10 10:00', type: '出库', material: '尿素', qty: 10, party: '张农户', operator: '刘念' }
])

const rules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  material: [{ required: true, message: '请选择物资', trigger: 'change' }],
  qty: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  party: [{ required: true, message: '请输入往来方', trigger: 'blur' }],
  operator: [{ required: true, message: '请输入经办人', trigger: 'blur' }]
}

const onMaterialChange = () => {}

const handleSubmit = () => {
  formRef.value.validate(valid => {
    if (!valid) return
    // 出库库存校验联动
    if (form.type === '出库' && currentStock.value < form.qty) {
      ElMessage.error(`库存不足！当前「${form.material}」仅剩 ${currentStock.value} ${currentUnit.value}`)
      return
    }
    // 模拟扣减/增加
    current.value.stock += form.type === '入库' ? form.qty : -form.qty
    records.value.unshift({
      time: form.time || new Date().toLocaleString(),
      type: form.type, material: form.material, qty: form.qty,
      party: form.party, operator: form.operator
    })
    ElMessage.success('登记成功')
    resetForm()
  })
}

const resetForm = () => {
  form.material = ''
  form.qty = 1
  form.party = ''
  form.operator = ''
  form.time = ''
  form.remark = ''
}
</script>

<style scoped>
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.stock-tip { margin-bottom: 16px; }
.low-tip { color: #f56c6c; }
</style>