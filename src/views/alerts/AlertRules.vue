<!--
 页面：告警规则配置
 路由：/alerts/rules
 模块：告警中心（成员B）—— 多条件组合阈值（且/或逻辑）
-->
<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>告警规则</span>
          <el-button type="primary" @click="openAdd">+ 新增规则</el-button>
        </div>
      </template>
      <el-table :data="rules" border stripe>
        <el-table-column prop="name" label="规则名称" min-width="150" />
        <el-table-column label="触发条件" min-width="240">
          <template #default="{ row }">
            <span v-for="(c, i) in row.conditions" :key="i">
              <span v-if="i > 0" class="logic">{{ row.logic }}</span>
              {{ c.metric }} {{ c.op }} {{ c.value }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="告警级别" width="100">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-switch v-model="row.enabled" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑规则' : '新增规则'" width="640px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="规则名称">
          <el-input v-model="form.name" placeholder="如：高温自动报警" />
        </el-form-item>
        <el-form-item label="告警级别">
          <el-radio-group v-model="form.level">
            <el-radio-button label="一般">一般</el-radio-button>
            <el-radio-button label="严重">严重</el-radio-button>
            <el-radio-button label="紧急">紧急</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <!-- 多条件组合 -->
        <el-form-item label="触发条件">
          <div class="cond-editor">
            <el-radio-group v-model="form.logic" size="small" style="margin-bottom: 8px">
              <el-radio-button label="且">条件关系：且（并）</el-radio-button>
              <el-radio-button label="或">条件关系：或（或）</el-radio-button>
            </el-radio-group>
            <div v-for="(c, i) in form.conditions" :key="i" class="cond-row">
              <el-select v-model="c.metric" style="width: 160px">
                <el-option v-for="m in metrics" :key="m" :label="m" :value="m" />
              </el-select>
              <el-select v-model="c.op" style="width: 90px">
                <el-option label=">=" value=">=" />
                <el-option label="<=" value="<=" />
                <el-option label="==" value="==" />
              </el-select>
              <el-input-number v-model="c.value" :step="1" style="width: 130px" />
              {{ c.unit }}
              <el-button link type="danger" @click="removeCond(i)">删除</el-button>
            </div>
            <el-button size="small" @click="addCond">+ 添加条件</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'

const metrics = [
  { label: '空气温度', value: '空气温度', unit: '℃' },
  { label: '空气湿度', value: '空气湿度', unit: '%' },
  { label: '土壤湿度', value: '土壤湿度', unit: '%' },
  { label: 'CO₂浓度', value: 'CO₂浓度', unit: 'ppm' },
  { label: '设备离线', value: '设备离线', unit: 'min' }
]

const rules = ref([
  { id: 1, name: '高温自动报警', level: '严重', logic: '且', enabled: true,
    conditions: [{ metric: '空气温度', op: '>=', value: 35, unit: '℃' }, { metric: '空气湿度', op: '<=', value: 30, unit: '%' }] },
  { id: 2, name: '土壤干旱提醒', level: '一般', logic: '或', enabled: true,
    conditions: [{ metric: '土壤湿度', op: '<=', value: 20, unit: '%' }] },
  { id: 3, name: 'CO₂超标告警', level: '紧急', logic: '且', enabled: false,
    conditions: [{ metric: 'CO₂浓度', op: '>=', value: 1500, unit: 'ppm' }] }
])

const dialogVisible = ref(false)
const editingId = ref(null)
const form = reactive({ name: '', level: '一般', logic: '且', conditions: [] })

const levelType = l => ({ 一般: 'info', 严重: 'warning', 紧急: 'danger' }[l] || 'info')

const openAdd = () => {
  editingId.value = null
  Object.assign(form, { name: '', level: '一般', logic: '且', conditions: [{ metric: '空气温度', op: '>=', value: 35, unit: '℃' }] })
  dialogVisible.value = true
}

const openEdit = row => {
  editingId.value = row.id
  Object.assign(form, { name: row.name, level: row.level, logic: row.logic, conditions: row.conditions.map(c => ({ ...c })) })
  dialogVisible.value = true
}

const addCond = () => form.conditions.push({ metric: '空气温度', op: '>=', value: 30, unit: '℃' })
const removeCond = i => form.conditions.splice(i, 1)

const save = () => {
  if (!form.name || !form.conditions.length) {
    ElMessage.warning('请填写规则名称与至少一个条件')
    return
  }
  const payload = { name: form.name, level: form.level, logic: form.logic, conditions: [...form.conditions], enabled: true }
  if (editingId.value) {
    const idx = rules.value.findIndex(r => r.id === editingId.value)
    rules.value[idx] = { ...rules.value[idx], ...payload }
  } else {
    rules.value.push({ id: Date.now(), ...payload })
  }
  ElMessage.success('规则已保存')
  dialogVisible.value = false
}

const remove = row => {
  rules.value = rules.value.filter(r => r.id !== row.id)
  ElMessage.success('已删除')
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.logic { color: #f56c6c; font-weight: 700; margin: 0 4px; }
.cond-editor { width: 100%; padding: 12px; background: #fafafa; border-radius: 6px; }
.cond-row { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
</style>