<script setup>
/**
 * 设备分组与联动策略（src/views/device/DeviceGroups.vue）
 * 路由：/device/groups
 *
 * 页面结构：
 * 1. 顶部统计卡片：分组总数 / 已配置策略 / 启用策略 / 接入设备数；
 * 2. 分组表格：分组信息 + 关联设备 + 联动策略，支持新增 / 编辑 / 删除分组；
 * 3. 策略配置弹窗：为分组配置指标阈值与自动执行动作。
 *
 * 数据来源：src/mock/iotData.js（对应数据库 iot_device_group、iot_strategy）。
 */
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { mockDevices, GREENHOUSE_OPTIONS } from '@/mock/deviceData'
import {
  mockDeviceGroups,
  mockStrategies,
  getGroupDeviceNames,
  STRATEGY_METRICS,
  STRATEGY_ACTIONS
} from '@/mock/iotData'

/* ========== 1. 分组与策略数据（模块级单例，写回后各页同步） ========== */
const groups = ref(mockDeviceGroups)
const strategies = ref(mockStrategies)

/** 按分组取联动策略（未配置返回 null） */
const strategyOf = (group) => strategies.value.find((s) => s.id === group.strategyId) || null

/** 顶部统计 */
const stats = computed(() => ({
  groups: groups.value.length,
  configured: groups.value.filter((g) => strategyOf(g)).length,
  enabled: strategies.value.filter((s) => s.enabled).length,
  devices: groups.value.reduce((sum, g) => sum + g.deviceIds.length, 0)
}))

/* ========== 2. 新增 / 编辑分组 ========== */
const groupVisible = ref(false)
const groupMode = ref('add')
const editingGroupId = ref('')
const groupFormRef = ref(null)

const groupForm = reactive({
  name: '',
  greenhouse: '',
  deviceIds: [],
  desc: ''
})

const groupRules = {
  name: [{ required: true, message: '请输入分组名称', trigger: 'blur' }],
  greenhouse: [{ required: true, message: '请选择所属地块', trigger: 'change' }],
  deviceIds: [
    { type: 'array', required: true, message: '请至少选择一台设备', trigger: 'change' }
  ]
}

const groupTitle = computed(() =>
  groupMode.value === 'add' ? '新增设备分组' : '编辑设备分组'
)

const openGroupDialog = (mode, row) => {
  groupMode.value = mode
  groupVisible.value = true
  groupFormRef.value?.clearValidate()

  if (row) {
    editingGroupId.value = row.id
    Object.assign(groupForm, {
      name: row.name,
      greenhouse: row.greenhouse,
      deviceIds: [...row.deviceIds],
      desc: row.desc
    })
  } else {
    editingGroupId.value = ''
    Object.assign(groupForm, { name: '', greenhouse: '', deviceIds: [], desc: '' })
  }
}

const saveGroup = () => {
  groupFormRef.value?.validate((valid) => {
    if (!valid) return

    if (groupMode.value === 'add') {
      groups.value.push({
        id: `GRP-${String(groups.value.length + 1).padStart(2, '0')}`,
        name: groupForm.name,
        park: '示范一号园区',
        greenhouse: groupForm.greenhouse,
        deviceIds: [...groupForm.deviceIds],
        strategyId: '', // 新分组需单独配置策略
        desc: groupForm.desc
      })
      ElMessage.success('设备分组已创建')
    } else {
      const target = groups.value.find((g) => g.id === editingGroupId.value)
      if (!target) {
        ElMessage.error('分组不存在，保存失败')
        return
      }
      Object.assign(target, {
        name: groupForm.name,
        greenhouse: groupForm.greenhouse,
        deviceIds: [...groupForm.deviceIds],
        desc: groupForm.desc
      })
      ElMessage.success('分组信息已保存')
    }

    groupVisible.value = false
  })
}

/** 删除分组：同步移除其联动策略，避免残留孤儿策略 */
const deleteGroup = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定删除分组「${row.name}」吗？其联动策略将一并删除`,
      '删除确认',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  const idx = groups.value.findIndex((g) => g.id === row.id)
  if (idx === -1) {
    ElMessage.error('分组不存在，删除失败')
    return
  }
  groups.value.splice(idx, 1)
  const sIdx = strategies.value.findIndex((s) => s.id === row.strategyId)
  if (sIdx > -1) strategies.value.splice(sIdx, 1)
  ElMessage.success('删除成功')
}

/* ========== 3. 联动策略配置 ========== */
const strategyVisible = ref(false)
const strategyFormRef = ref(null)
const currentGroup = ref(null)
const editingStrategyId = ref('')

const strategyForm = reactive({
  name: '',
  metric: '空气温度',
  op: '>=',
  threshold: 30,
  action: '开启放风机',
  enabled: true
})

const strategyRules = {
  name: [{ required: true, message: '请输入策略名称', trigger: 'blur' }],
  metric: [{ required: true, message: '请选择监测指标', trigger: 'change' }],
  threshold: [{ required: true, message: '请输入触发阈值', trigger: 'change' }],
  action: [{ required: true, message: '请选择执行动作', trigger: 'change' }]
}

const openStrategyDialog = (group) => {
  currentGroup.value = group
  const strategy = strategyOf(group)
  editingStrategyId.value = strategy?.id || ''
  Object.assign(strategyForm, {
    name: strategy?.name || '',
    metric: strategy?.metric || '空气温度',
    op: strategy?.op || '>=',
    threshold: strategy?.threshold ?? 30,
    action: strategy?.action || '开启放风机',
    enabled: strategy?.enabled ?? true
  })
  strategyVisible.value = true
  strategyFormRef.value?.clearValidate()
}

const saveStrategy = () => {
  strategyFormRef.value?.validate((valid) => {
    if (!valid) return
    if (!currentGroup.value) return

    const now = new Date().toLocaleString()
    if (editingStrategyId.value) {
      const target = strategies.value.find((s) => s.id === editingStrategyId.value)
      if (!target) {
        ElMessage.error('策略不存在，保存失败')
        return
      }
      Object.assign(target, { ...strategyForm, updatedAt: now, updatedBy: '当前用户' })
      ElMessage.success('联动策略已保存')
    } else {
      const newId = `STR-${String(strategies.value.length + 1).padStart(2, '0')}`
      strategies.value.push({
        id: newId,
        groupId: currentGroup.value.id,
        ...strategyForm,
        updatedAt: now,
        updatedBy: '当前用户'
      })
      currentGroup.value.strategyId = newId
      ElMessage.success('联动策略已创建并启用')
    }

    strategyVisible.value = false
  })
}

/** 快捷启停策略（仅切换开关，不进入弹窗） */
const toggleStrategy = (group, enabled) => {
  const strategy = strategyOf(group)
  if (!strategy) {
    ElMessage.warning('该分组尚未配置联动策略')
    return
  }
  strategy.enabled = enabled
  strategy.updatedAt = new Date().toLocaleString()
  ElMessage.success(`策略「${strategy.name}」已${enabled ? '启用' : '停用'}`)
}
</script>

<template>
  <div class="groups-page">
    <!-- ==================== 顶部统计卡片 ==================== -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">设备分组</p>
          <p class="stat-value">{{ stats.groups }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">已配置策略</p>
          <p class="stat-value stat-value--online">{{ stats.configured }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">启用中策略</p>
          <p class="stat-value stat-value--fault">{{ stats.enabled }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card">
          <p class="stat-label">接入设备</p>
          <p class="stat-value">{{ stats.devices }}</p>
        </div>
      </el-col>
    </el-row>

    <!-- ==================== 分组表格 ==================== -->
    <el-card class="table-card">
      <div class="toolbar">
        <div>
          <h2 class="card-title">设备分组与联动策略</h2>
          <p class="card-sub">同一分组内的设备共享采集阈值与自动控制动作</p>
        </div>
        <el-button class="add-btn" :icon="Plus" @click="openGroupDialog('add')">
          新增分组
        </el-button>
      </div>

      <el-table :data="groups" stripe class="group-table">
        <el-table-column prop="name" label="分组名称" min-width="180" />
        <el-table-column prop="greenhouse" label="所属地块" min-width="110" />

        <el-table-column label="关联设备" min-width="240">
          <template #default="{ row }">
            <div class="device-tags">
              <el-tag
                v-for="name in getGroupDeviceNames(row.deviceIds)"
                :key="name"
                size="small"
                effect="plain"
                class="device-tag"
              >
                {{ name }}
              </el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="联动策略" min-width="220">
          <template #default="{ row }">
            <template v-if="strategyOf(row)">
              <div class="strategy-main">
                <span class="strategy-name">{{ strategyOf(row).name }}</span>
                <el-tag
                  size="small"
                  :type="strategyOf(row).enabled ? 'success' : 'info'"
                >
                  {{ strategyOf(row).enabled ? '启用' : '停用' }}
                </el-tag>
              </div>
              <p class="strategy-desc">
                {{ strategyOf(row).metric }} {{ strategyOf(row).op }}
                {{ strategyOf(row).threshold }} → {{ strategyOf(row).action }}
              </p>
            </template>
            <el-tag v-else size="small" type="warning" effect="plain">未配置</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="策略开关" width="110" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="!!strategyOf(row)?.enabled"
              :disabled="!strategyOf(row)"
              active-color="#10b981"
              inactive-color="#cbd5e1"
              @change="toggleStrategy(row, $event)"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link class="action-btn" @click="openStrategyDialog(row)">
              配置策略
            </el-button>
            <el-button link class="action-btn" @click="openGroupDialog('edit', row)">
              编辑
            </el-button>
            <el-button link class="action-btn action-btn--danger" @click="deleteGroup(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ==================== 新增 / 编辑分组弹窗 ==================== -->
    <el-dialog
      v-model="groupVisible"
      :title="groupTitle"
      width="520px"
      class="group-dialog"
      destroy-on-close
    >
      <el-form
        ref="groupFormRef"
        :model="groupForm"
        :rules="groupRules"
        label-position="top"
        class="dialog-form"
      >
        <el-form-item label="分组名称" prop="name">
          <el-input v-model="groupForm.name" placeholder="如：1 号大棚环境监测组" />
        </el-form-item>

        <el-form-item label="所属地块" prop="greenhouse">
          <el-select v-model="groupForm.greenhouse" placeholder="请选择地块">
            <el-option v-for="g in GREENHOUSE_OPTIONS" :key="g" :label="g" :value="g" />
          </el-select>
        </el-form-item>

        <el-form-item label="关联设备" prop="deviceIds">
          <el-select
            v-model="groupForm.deviceIds"
            multiple
            collapse-tags
            placeholder="请选择设备"
          >
            <el-option
              v-for="d in mockDevices"
              :key="d.id"
              :label="`${d.name}（${d.id}）`"
              :value="d.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="分组说明">
          <el-input
            v-model="groupForm.desc"
            type="textarea"
            :rows="3"
            placeholder="如：土壤温湿度与水肥流量统一采集"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button class="cancel-btn" @click="groupVisible = false">取消</el-button>
        <el-button type="primary" @click="saveGroup">保存</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 联动策略配置弹窗 ==================== -->
    <el-dialog
      v-model="strategyVisible"
      :title="`联动策略配置${currentGroup ? '：' + currentGroup.name : ''}`"
      width="520px"
      class="group-dialog"
      destroy-on-close
    >
      <el-form
        ref="strategyFormRef"
        :model="strategyForm"
        :rules="strategyRules"
        label-position="top"
        class="dialog-form"
      >
        <el-form-item label="策略名称" prop="name">
          <el-input v-model="strategyForm.name" placeholder="如：高温自动放风" />
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="监测指标" prop="metric">
            <el-select v-model="strategyForm.metric">
              <el-option v-for="m in STRATEGY_METRICS" :key="m" :label="m" :value="m" />
            </el-select>
          </el-form-item>

          <el-form-item label="比较条件" prop="op">
            <el-select v-model="strategyForm.op">
              <el-option label="大于等于" value=">=" />
              <el-option label="小于等于" value="<=" />
            </el-select>
          </el-form-item>
        </div>

        <div class="form-grid">
          <el-form-item label="触发阈值" prop="threshold">
            <el-input-number
              v-model="strategyForm.threshold"
              :min="0"
              :max="9999"
              :controls="false"
              class="full-input"
            />
          </el-form-item>

          <el-form-item label="执行动作" prop="action">
            <el-select v-model="strategyForm.action">
              <el-option v-for="a in STRATEGY_ACTIONS" :key="a" :label="a" :value="a" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="策略状态">
          <el-switch
            v-model="strategyForm.enabled"
            active-text="启用"
            inactive-text="停用"
            inline-prompt
            active-color="#10b981"
            inactive-color="#cbd5e1"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button class="cancel-btn" @click="strategyVisible = false">取消</el-button>
        <el-button type="primary" @click="saveStrategy">保存策略</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.groups-page {
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 统计卡片 ========== */
.stat-row {
  margin-bottom: 20px;
}

.stat-card {
  padding: 20px 22px;
  margin-bottom: 12px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);

  .stat-label {
    margin-bottom: 10px;
    font-size: 13px;
    color: #9ca3af;
  }

  .stat-value {
    font-size: 30px;
    font-weight: 700;
    line-height: 1.1;
    color: #111827;

    &--online {
      color: #10b981;
    }

    &--fault {
      color: #f59e0b;
    }
  }
}

/* ========== 表格卡片 ========== */
.table-card {
  :deep(.el-card__body) {
    padding: 24px;
  }
}

.toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;

  .card-title {
    font-size: 16px;
    font-weight: 600;
    color: #111827;
  }

  .card-sub {
    margin-top: 6px;
    font-size: 12px;
    color: #9ca3af;
  }
}

.add-btn {
  --el-button-text-color: #ffffff;
  --el-button-bg-color: #111827;
  --el-button-border-color: #111827;
  --el-button-hover-text-color: #ffffff;
  --el-button-hover-bg-color: #000000;
  --el-button-hover-border-color: #000000;

  padding: 9px 22px;
  border-radius: 22px;
  font-weight: 500;
}

/* ========== 表格 ========== */
.group-table {
  --el-table-border-color: transparent;
  --el-table-header-bg-color: #f8fafc;
  --el-table-row-hover-bg-color: #f8fafc;
  font-size: 14px;

  :deep(th.el-table__cell) {
    padding: 12px 8px;
    background-color: #f8fafc;
    color: #6b7280;
    font-weight: 500;
    border-bottom: 1px solid #f1f5f9;
  }

  :deep(td.el-table__cell) {
    padding: 14px 8px;
    color: #111827;
    border-bottom: 1px solid #f1f5f9;
  }

  .action-btn {
    padding: 0;
    color: #10b981;
    font-size: 13px;

    &:hover {
      color: #059669;
    }

    &--danger {
      color: #ef4444;

      &:hover {
        color: #dc2626;
      }
    }
  }
}

.device-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.device-tag {
  border: none;
  background-color: #ecfdf5;
  color: #059669;
}

.strategy-main {
  display: flex;
  align-items: center;
  gap: 8px;
}

.strategy-name {
  font-weight: 500;
  color: #111827;
}

.strategy-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #9ca3af;
}

/* ========== 弹窗 ========== */
.group-dialog {
  border-radius: 20px;

  :deep(.el-dialog__header) {
    padding-bottom: 8px;
    font-weight: 600;
  }

  .dialog-form {
    :deep(.el-input__wrapper),
    :deep(.el-select__wrapper),
    :deep(.el-input-number .el-input__wrapper) {
      padding: 6px 14px;
      background-color: #f8fafc;
      border: none;
      border-radius: 8px;
      box-shadow: none;
    }

    :deep(.el-textarea__inner) {
      padding: 10px 14px;
      background-color: #f8fafc;
      border: none;
      border-radius: 8px;
      box-shadow: none;
      font-family: inherit;
    }

    :deep(.el-form-item__label) {
      color: #4b5563;
      font-size: 13px;
    }
  }

  .form-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px;
  }

  .full-input {
    width: 100%;
  }

  .cancel-btn {
    border: none;
    border-radius: 8px;
    background-color: #f5f5f6;
    color: #4b5563;
  }
}
</style>
