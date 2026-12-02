<!--
  工单打卡弹窗（TaskDispatch / FarmerHome 共用）

  与需求说明书一致：打卡必须提交现场照片，并同步登记农资消耗。
  - 照片：至少 1 张、最多 3 张，auto-upload=false 仅本地预览；
  - 农资消耗：选填，无消耗可留空；
  - 接入后端后，把 photos 中的 raw 文件交给文件上传接口即可。
-->
<template>
  <el-dialog
    :model-value="modelValue"
    title="工单打卡"
    width="560px"
    @update:model-value="(v) => emit('update:modelValue', v)"
  >
    <el-descriptions v-if="task" :column="2" border size="small" class="task-info">
      <el-descriptions-item label="工单号">{{ task.code }}</el-descriptions-item>
      <el-descriptions-item label="农事项目">{{ task.name }}</el-descriptions-item>
      <el-descriptions-item label="地块">{{ task.parcel }}</el-descriptions-item>
      <el-descriptions-item label="执行人">{{ task.worker }}</el-descriptions-item>
    </el-descriptions>

    <el-form label-position="top" class="form">
      <el-form-item label="现场照片（至少 1 张，最多 3 张）" required>
        <el-upload
          v-model:file-list="photos"
          action="#"
          list-type="picture-card"
          :auto-upload="false"
          :limit="3"
          accept="image/*"
          :on-change="handleChange"
          :on-exceed="handleExceed"
        >
          <el-icon><Plus /></el-icon>
        </el-upload>
      </el-form-item>
      <el-form-item label="农资消耗登记（无则留空）">
        <el-input v-model="material" placeholder="如：复合肥 2kg、农药 20ml" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" @click="submit">确认打卡</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  task: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'confirmed'])

const photos = ref([])
const material = ref('')

// 每次打开重置表单，避免上一张工单的照片/农资残留
watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      photos.value = []
      material.value = ''
    }
  }
)

/** auto-upload=false 时组件不会生成预览地址，这里补一个本地 objectURL */
const handleChange = (file) => {
  if (!file.url && file.raw) file.url = URL.createObjectURL(file.raw)
}

const handleExceed = () => ElMessage.warning('最多上传 3 张现场照片')

const submit = () => {
  if (!props.task) return
  if (!photos.value.length) {
    ElMessage.warning('请至少上传 1 张现场照片后再打卡')
    return
  }
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  const md = `${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
  emit('confirmed', {
    id: props.task.id,
    actualTime: `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`,
    clockin: `${md} ${pad(now.getHours())}:${pad(now.getMinutes())} 打卡（${photos.value.length} 张照片）`,
    clockinPhotos: photos.value.map((p) => p.url).filter(Boolean),
    clockinMaterial: material.value.trim()
  })
  emit('update:modelValue', false)
}
</script>

<style scoped>
.task-info {
  margin-bottom: 16px;
}

.form :deep(.el-upload--picture-card),
.form :deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 88px;
  height: 88px;
}
</style>
