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
              <el-button type="primary" v-perm="'staff:create'" @click="staffVisible = true">+ 新增人员</el-button>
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
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" v-perm="'staff:edit'" @click="staffVisible = true">编辑</el-button>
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

    <el-dialog v-model="staffVisible" title="人员档案" width="480px">
      <el-form :model="staffForm" label-width="80px">
        <el-form-item label="姓名"><el-input v-model="staffForm.name" /></el-form-item>
        <el-form-item label="岗位">
          <el-select v-model="staffForm.post" style="width: 100%">
            <el-option label="农户" value="农户" />
            <el-option label="工人" value="工人" />
            <el-option label="技术员" value="技术员" />
          </el-select>
        </el-form-item>
        <el-form-item label="电话"><el-input v-model="staffForm.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="staffVisible = false">取消</el-button>
        <el-button type="primary" @click="staffVisible = false">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useUserStore } from '@/store/user'
import { getScopeParks } from '@/utils/permission'

/* ========== 数据范围隔离：主管仅见管辖园区人员，超管见全部 ========== */
const userStore = useUserStore()
const scopeParks = getScopeParks(userStore.role) // null=全部园区

const scopeText = computed(() =>
  scopeParks ? `数据范围：${scopeParks.join('、')}` : '数据范围：全部园区'
)

const staffList = ref([
  { no: 'YG-001', name: '张农户', post: '农户', park: '示范一号园区', phone: '138****1234', hours: 52, status: '在职' },
  { no: 'YG-002', name: '李农户', post: '农户', park: '示范一号园区', phone: '139****5678', hours: 48, status: '在职' },
  { no: 'YG-003', name: '王工人', post: '工人', park: '示范一号园区', phone: '137****9012', hours: 45, status: '在职' },
  { no: 'YG-004', name: '赵工人', post: '工人', park: '二号示范园', phone: '136****3456', hours: 40, status: '在职' },
  { no: 'YG-005', name: '孙技术员', post: '技术员', park: '二号示范园', phone: '135****7890', hours: 38, status: '在职' },
  { no: 'YG-006', name: '周农户', post: '农户', park: '示范一号园区', phone: '134****1111', hours: 0, status: '离职' }
])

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
    { label: '覆盖园区', value: scopeParks ? scopeParks.length : 2 }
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

const staffVisible = ref(false)
const staffForm = reactive({ name: '', post: '', phone: '' })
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