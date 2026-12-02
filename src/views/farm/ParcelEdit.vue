<!--
 页面：地块新增/编辑
 路由：/farm/parcels/edit （query.id 回显）
 模块：生产农事（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ isEdit ? '编辑地块' : '新增地块' }}</span>
          <el-button @click="router.back()">返回</el-button>
        </div>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px" style="max-width: 760px">
        <el-form-item label="地块名称" prop="name">
          <el-input v-model="form.name" placeholder="如：一号温室大棚" />
        </el-form-item>
        <el-form-item label="地块编号">
          <el-input v-model="form.code" disabled />
        </el-form-item>
        <div class="grid">
          <el-form-item label="面积(亩)" prop="area">
            <el-input-number v-model="form.area" :min="0" :precision="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="土壤类型" prop="soil">
            <el-select v-model="form.soil" style="width: 100%">
              <el-option v-for="s in soils" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="位置" prop="location">
          <el-input v-model="form.location" placeholder="详细位置描述" />
        </el-form-item>
        <div class="grid">
          <el-form-item label="作物类型" prop="crop">
            <el-select v-model="form.crop" style="width: 100%">
              <el-option v-for="c in crops" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="负责人" prop="owner">
            <el-input v-model="form.owner" />
          </el-form-item>
        </div>
        <el-form-item label="种植周期">
          <el-date-picker
            v-model="form.period"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="土壤养分">
          <div class="nutrients">
            <span v-for="n in nutrients" :key="n.key" class="nutrient-tag">
              {{ n.label }}：{{ n.value }}
            </span>
          </div>
        </el-form-item>
        <el-form-item label="地块图片">
          <el-upload
            v-model:file-list="parcelPhotos"
            action="#"
            list-type="picture-card"
            :auto-upload="false"
            :limit="3"
            accept="image/*"
            :on-change="handlePhotoChange"
            :on-exceed="handlePhotoExceed"
          >
            <span>上传</span>
          </el-upload>
        </el-form-item>

        <!-- GIS 边界绘制占位 -->
        <el-form-item label="GIS边界">
          <div class="gis-box">
            <span>【GIS 边界绘制区域】对接地图服务，绘制地块多边形边界</span>
          </div>
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" />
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
import { mockParcels, getParcelById, nextParcelId, nextParcelCode } from '@/mock/parcelData'

const router = useRouter()
const route = useRoute()
const formRef = ref()

const isEdit = computed(() => !!route.query.id)

const soils = ['壤土', '沙壤土', '黏土', '红壤', '基质']
const crops = ['水稻', '小麦', '番茄', '黄瓜', '草莓', '玉米', '柑橘']

// 编辑模式：按路由 id 从共享数据源回填；未命中时置空并由下方提示拦截保存
const editingParcel = isEdit.value ? getParcelById(route.query.id) : null

const form = reactive(
  editingParcel
    ? {
        id: editingParcel.id,
        name: editingParcel.name,
        code: editingParcel.code,
        area: editingParcel.area,
        soil: editingParcel.soil,
        crop: editingParcel.crop,
        location: editingParcel.location,
        owner: editingParcel.owner,
        period: [editingParcel.periodStart, editingParcel.periodEnd || null],
        remark: editingParcel.remark
      }
    : {
        name: '', code: nextParcelCode(), area: 10, soil: '壤土', crop: '',
        location: '', owner: '', period: [], remark: ''
      }
)

/** 地块图片（最多 3 张，仅本地预览并随地块保存文件名） */
const parcelPhotos = ref(
  (editingParcel?.photos || []).map((name, i) => ({ uid: Date.now() + i, name, url: '' }))
)
const handlePhotoChange = (file) => {
  if (!file.url && file.raw) file.url = URL.createObjectURL(file.raw)
}
const handlePhotoExceed = () => ElMessage.warning('最多上传 3 张地块图片')

const nutrients = ref([
  { label: '氮(N)', value: '中等' },
  { label: '磷(P)', value: '较高' },
  { label: '钾(K)', value: '中等' },
  { label: 'pH值', value: '6.8' },
  { label: 'EC电导率', value: '0.9 mS/cm' }
])

const rules = {
  name: [{ required: true, message: '请输入地块名称', trigger: 'blur' }],
  area: [{ required: true, message: '请输入面积', trigger: 'blur' }],
  soil: [{ required: true, message: '请选择土壤类型', trigger: 'change' }],
  crop: [{ required: true, message: '请选择作物类型', trigger: 'change' }]
}

const handleSave = () => {
  // 编辑模式：目标地块必须存在，否则报错（杜绝假成功）
  if (isEdit.value && !editingParcel) {
    ElMessage.error('地块不存在，保存失败')
    return
  }
  formRef.value.validate(valid => {
    if (!valid) return

    const payload = {
      name: form.name,
      area: form.area,
      soil: form.soil,
      crop: form.crop,
      location: form.location,
      owner: form.owner,
      periodStart: form.period?.[0] || '',
      periodEnd: form.period?.[1] || '',
      remark: form.remark,
      photos: parcelPhotos.value.map((p) => p.name)
    }

    if (isEdit.value) {
      const idx = mockParcels.findIndex(p => p.id === editingParcel.id)
      if (idx === -1) {
        ElMessage.error('地块不存在，保存失败')
        return
      }
      Object.assign(mockParcels[idx], payload)
      ElMessage.success('编辑成功')
    } else {
      mockParcels.push({
        id: nextParcelId(),
        code: form.code,
        status: payload.periodStart ? '种植中' : '休耕',
        ...payload
      })
      ElMessage.success('新增成功')
    }
    router.push('/farm/parcels')
  })
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 20px; }
.nutrients { display: flex; flex-wrap: wrap; gap: 8px; }
.nutrient-tag { background: #f4f4f5; border: 1px solid #e4e7ed; border-radius: 4px; padding: 4px 10px; font-size: 12px; color: #606266; }
.gis-box { display: flex; align-items: center; gap: 8px; width: 100%; height: 120px; border: 1px dashed #dcdfe6; border-radius: 6px; background: #fafafa; color: #909399; justify-content: center; }
</style>