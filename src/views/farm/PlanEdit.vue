<!--
 页面：创建/编辑农事计划
 路由：/farm/plans/edit （query.id 回显）
 模块：生产农事（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ isEdit ? '编辑农事计划' : '创建农事计划' }}</span>
          <el-button @click="router.back()">返回</el-button>
        </div>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px" style="max-width: 760px">
        <el-form-item label="计划名称" prop="name">
          <el-input v-model="form.name" placeholder="如：番茄苗期施肥" />
        </el-form-item>
        <div class="grid">
          <el-form-item label="计划类型" prop="type">
            <el-select v-model="form.type" style="width: 100%">
              <el-option v-for="t in types" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="关联地块" prop="parcel">
            <el-select v-model="form.parcel" style="width: 100%">
              <el-option v-for="p in parcels" :key="p" :label="p" :value="p" />
            </el-select>
          </el-form-item>
        </div>
        <div class="grid">
          <el-form-item label="关联作物" prop="crop">
            <el-select v-model="form.crop" style="width: 100%">
              <el-option v-for="c in crops" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="关联农资">
            <el-select v-model="form.material" style="width: 100%" placeholder="选择农资">
              <el-option label="复合肥(25kg)" value="复合肥" />
              <el-option label="尿素(50kg)" value="尿素" />
              <el-option label="吡虫啉(500ml)" value="吡虫啉" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="计划时间">
          <el-date-picker v-model="form.time" type="date" value-format="YYYY-MM-DD" placeholder="计划执行日期" style="width: 100%" />
        </el-form-item>
        <div class="grid">
          <el-form-item label="负责人" prop="owner">
            <el-input v-model="form.owner" />
          </el-form-item>
          <el-form-item label="作业周期">
            <el-select v-model="form.frequency" style="width: 100%">
              <el-option label="单次" value="单次" />
              <el-option label="每日" value="每日" />
              <el-option label="每周" value="每周" />
              <el-option label="每两周" value="每两周" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="作业要求">
          <el-input v-model="form.remark" type="textarea" :rows="4" placeholder="作业标准、用量、注意事项等" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSave">保存</el-button>
          <el-button @click="router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { mockPlans, getPlanById, nextPlanId } from '@/mock/planData'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const isEdit = computed(() => !!route.query.id)

const types = ['播种', '施肥', '打药', '除草', '采收']
const parcels = ['一号温室大棚', '二号温室大棚', '大田地块3号', '草莓育苗棚']
const crops = ['番茄', '黄瓜', '草莓', '水稻', '小麦', '柑橘']

// 编辑模式：按路由 id 从共享数据源回填（修复编辑无回填缺陷）
const editingPlan = isEdit.value ? getPlanById(route.query.id) : null

const form = reactive(
  editingPlan
    ? {
        name: editingPlan.name,
        type: editingPlan.type,
        parcel: editingPlan.parcel,
        crop: editingPlan.crop,
        material: editingPlan.material,
        time: editingPlan.time,
        owner: editingPlan.owner,
        frequency: editingPlan.frequency,
        remark: editingPlan.remark
      }
    : {
        name: '', type: '', parcel: '', crop: '', material: '', time: '', owner: '', frequency: '单次', remark: ''
      }
)

const rules = {
  name: [{ required: true, message: '请输入计划名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择计划类型', trigger: 'change' }],
  parcel: [{ required: true, message: '请选择地块', trigger: 'change' }],
  crop: [{ required: true, message: '请选择作物', trigger: 'change' }],
  owner: [{ required: true, message: '请输入负责人', trigger: 'blur' }]
}

const handleSave = () => {
  // 编辑模式：目标计划必须存在，否则报错（杜绝假成功）
  if (isEdit.value && !editingPlan) {
    ElMessage.error('计划不存在，保存失败')
    return
  }
  formRef.value.validate(valid => {
    if (!valid) return

    const payload = { ...form }

    if (isEdit.value) {
      const idx = mockPlans.findIndex(p => p.id === editingPlan.id)
      if (idx === -1) {
        ElMessage.error('计划不存在，保存失败')
        return
      }
      Object.assign(mockPlans[idx], payload)
      ElMessage.success('保存成功')
    } else {
      mockPlans.push({ id: nextPlanId(), status: '待执行', ...payload })
      ElMessage.success('创建成功')
    }
    router.push('/farm/plans')
  })
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 20px; }
</style>