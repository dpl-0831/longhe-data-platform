<!--
 页面：园区人员管理
 路由：/farm/staff
 模块：生产农事（成员B）
-->
<template>
  <div class="page">
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="s in stats" :key="s.label">
        <el-card shadow="never">
          <div class="stat">
            <div class="stat-num">{{ s.value }}</div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>
                农户/工人档案
                <span class="scope-hint">{{ scopeText }}</span>
              </span>
              <el-button type="primary" v-perm="'staff:create'" @click="openAdd">+ 新增人员</el-button>
            </div>
          </template>
          <el-table :data="scopedList" border stripe>
            <el-table-column prop="no" label="工号" width="100" />
            <el-table-column prop="name" label="姓名" width="90" />
            <el-table-column prop="post" label="岗位" width="100" />
            <el-table-column prop="park" label="所属园区" width="130" />
            <el-table-column prop="phone" label="联系电话" width="130" />
            <el-table-column prop="hours" label="本月工时(h)" width="110" />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.status === '在职' ? 'success' : 'info'">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" v-perm="'staff:edit'" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" v-perm="'staff:delete'" @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="never">
          <template #header><span>工时统计排行</span></template>
          <div class="rank-item" v-for="(r, i) in rank" :key="r.name">
            <span class="rank-no" :class="{ top: i < 3 }">{{ i + 1 }}</span>
            <span class="rank-name">{{ r.name }}</span>
            <el-progress :percentage="r.pct" :stroke-width="10" />
            <span class="rank-hours">{{ r.hours }}h</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="staffVisible" :title="editingId ? '编辑人员' : '新增人员'" width="480px">
      <el-form ref="staffFormRef" :model="staffForm" :rules="staffRules" label-width="80px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="staffForm.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="岗位" prop="post">
          <el-select v-model="staffForm.post" placeholder="请选择岗位" style="width: 100%">
            <el-option label="农户" value="农户" />
            <el-option label="工人" value="工人" />
            <el-option label="技术员" value="技术员" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属园区" prop="park">
          <el-select v-model="staffForm.park" placeholder="请选择所属园区" style="width: 100%">
            <el-option v-for="p in parks" :key="p" :label="p" :value="p" />
          </el-select>
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="staffForm.phone" placeholder="请输入 11 位手机号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="staffVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { getScopeParks } from '@/utils/permission'
import { mockStaff, nextStaffId, nextStaffNo } from '@/mock/staffData'

/* ========== 数据范围隔离：主管仅见管辖园区人员，超管见全部 ========== */
const userStore = useUserStore()
const scopeParks = getScopeParks(userStore.role) // null=全部园区

const scopeText = computed(() =>
  scopeParks ? `数据范围：${scopeParks.join('、')}` : '数据范围：全部园区'
)

// 员工档案单源：与 mock/staffData.js 共用同一数组，增删改写回后统计实时刷新
const staffList = ref(mockStaff)

/** 所属园区选项（由现有档案去重派生，保持单一来源） */
const parks = [...new Set(mockStaff.map(s => s.park))]

/** 按角色管辖范围过滤后的人员（数据隔离） */
const scopedList = computed(() =>
  scopeParks ? staffList.value.filter(s => scopeParks.includes(s.park)) : staffList.value
)

/** 统计与排行均基于管辖范围数据计算 */
const stats = computed(() => {
  const onDuty = scopedList.value.filter(s => s.status === '在职')
  const total = onDuty.reduce((sum, s) => sum + s.hours, 0)
  return [
    { label: '在职人员', value: onDuty.length },
    { label: '本月总工时', value: `${total}h` },
    { label: '平均工时', value: onDuty.length ? `${(total / onDuty.length).toFixed(1)}h` : '0h' },
    { label: '覆盖园区', value: new Set(scopedList.value.map(s => s.park)).size }
  ]
})

const rank = computed(() => {
  const max = Math.max(...scopedList.value.map(s => s.hours), 1)
  return [...scopedList.value]
    .filter(s => s.status === '在职')
    .sort((a, b) => b.hours - a.hours)
    .slice(0, 5)
    .map(s => ({ name: s.name, hours: s.hours, pct: Math.round((s.hours / max) * 100) }))
})

/* ========== 新增 / 编辑弹窗 ========== */
const staffVisible = ref(false)
const staffFormRef = ref()
const editingId = ref(null) // null=新增模式，否则为编辑目标 id
const staffForm = reactive({ name: '', post: '', park: '', phone: '' })

const staffRules = {
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { pattern: /^[^\s]+$/, message: '姓名不能包含空格', trigger: ['change', 'blur'] }
  ],
  post: [{ required: true, message: '请选择岗位', trigger: 'change' }],
  park: [{ required: true, message: '请选择所属园区', trigger: 'change' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确（11 位，1 开头）', trigger: 'blur' }
  ]
}

const openAdd = () => {
  editingId.value = null
  Object.assign(staffForm, { name: '', post: '', park: '', phone: '' })
  staffVisible.value = true
}

const openEdit = row => {
  editingId.value = row.id
  Object.assign(staffForm, { name: row.name, post: row.post, park: row.park, phone: row.phone })
  staffVisible.value = true
}

/** 保存：必填校验 → 姓名查重（D-01）→ 按模式写回共享数组，未命中目标时报错不误报成功 */
const handleSave = () => {
  staffFormRef.value?.validate(valid => {
    if (!valid) return
    // 姓名查重：排除自身（编辑场景），防止重复录入同一人
    const dup = staffList.value.find(s => s.name === staffForm.name && s.id !== editingId.value)
    if (dup) {
      ElMessage.error(`人员已存在：${dup.name}（${dup.no}），请勿重复录入`)
      return
    }
    if (editingId.value) {
      const idx = staffList.value.findIndex(s => s.id === editingId.value)
      if (idx === -1) {
        ElMessage.error('人员不存在，保存失败')
        return
      }
      Object.assign(staffList.value[idx], { ...staffForm })
      ElMessage.success('保存成功')
    } else {
      staffList.value.push({
        id: nextStaffId(),
        no: nextStaffNo(),
        ...staffForm,
        hours: 0,
        status: '在职'
      })
      ElMessage.success('新增成功')
    }
    staffVisible.value = false
  })
}

/** 删除：二次确认后从共享数组移除，未命中目标时报错 */
const handleDelete = async row => {
  try {
    await ElMessageBox.confirm(`确定删除人员「${row.name}」吗？`, '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const idx = staffList.value.findIndex(s => s.id === row.id)
    if (idx === -1) {
      ElMessage.error('人员不存在，删除失败')
      return
    }
    staffList.value.splice(idx, 1)
    ElMessage.success('删除成功')
  } catch {
    // 用户取消
  }
}
</script>

<style scoped>
.stat-row { margin-bottom: 16px; }
.stat { text-align: center; padding: 6px 0; }
.stat-num { font-size: 24px; font-weight: 700; color: #10B981; }
.stat-label { color: #909399; margin-top: 4px; font-size: 13px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.scope-hint { margin-left: 10px; font-size: 12px; color: #9ca3af; font-weight: 400; }
.rank-item { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.rank-no { width: 20px; height: 20px; line-height: 20px; text-align: center; background: #f4f4f5; border-radius: 50%; font-size: 12px; }
.rank-no.top { background: #f56c6c; color: #fff; }
.rank-name { width: 64px; font-size: 13px; }
.el-progress { flex: 1; }
.rank-hours { width: 40px; font-size: 12px; color: #606266; }
</style>
