<script setup>
/**
 * 远程控制指令记录（src/views/device/CommandRecords.vue）
 * 路由：/device/commands
 *
 * 页面结构：
 * 1. 顶部统计卡片：指令总数 / 下发成功 / 执行异常；
 * 2. 指令记录表格：设备、动作、来源、操作人、时间、结果、备注；
 * 3. 筛选：设备名称搜索 + 执行结果。
 *
 * 数据来源：src/mock/iotData.js 的 mockCommands。
 * 设备详情页远程控制成功后通过 pushCommand 写入，本页实时可见。
 */
import { computed, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { mockCommands, COMMAND_RESULTS } from '@/mock/iotData'

/* ========== 1. 指令记录（模块级单例） ========== */
const commands = ref(mockCommands)

/** 顶部统计 */
const stats = computed(() => ({
  total: commands.value.length,
  success: commands.value.filter((c) => c.result === '成功').length,
  abnormal: commands.value.filter((c) => c.result !== '成功').length
}))

/* ========== 2. 筛选 ========== */
const query = reactive({
  keyword: '',
  result: ''
})

const filteredList = computed(() => {
  const keyword = query.keyword.trim().toLowerCase()
  return commands.value.filter((item) => {
    const matchKeyword =
      !keyword ||
      item.deviceName.toLowerCase().includes(keyword) ||
      item.deviceId.toLowerCase().includes(keyword) ||
      item.code.toLowerCase().includes(keyword)
    const matchResult = !query.result || item.result === query.result
    return matchKeyword && matchResult
  })
})

/** 执行结果标签样式 */
const resultType = (result) =>
  ({ 成功: 'success', 失败: 'danger', 超时: 'warning' })[result] || 'info'
</script>

<template>
  <div class="commands-page">
    <!-- ==================== 顶部统计卡片 ==================== -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="24" :sm="8">
        <div class="stat-card">
          <p class="stat-label">指令总数</p>
          <p class="stat-value">{{ stats.total }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="8">
        <div class="stat-card">
          <p class="stat-label">下发成功</p>
          <p class="stat-value stat-value--online">{{ stats.success }}</p>
        </div>
      </el-col>
      <el-col :xs="12" :sm="8">
        <div class="stat-card">
          <p class="stat-label">执行异常</p>
          <p class="stat-value stat-value--fault">{{ stats.abnormal }}</p>
        </div>
      </el-col>
    </el-row>

    <!-- ==================== 指令记录表格 ==================== -->
    <el-card class="table-card">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          class="toolbar-search"
          placeholder="搜索指令编号 / 设备名称 / 设备编号"
          :prefix-icon="Search"
          clearable
        />

        <el-select
          v-model="query.result"
          class="toolbar-select"
          placeholder="全部结果"
          clearable
        >
          <el-option v-for="r in COMMAND_RESULTS" :key="r" :label="r" :value="r" />
        </el-select>
      </div>

      <el-table :data="filteredList" stripe class="command-table">
        <el-table-column prop="code" label="指令编号" min-width="180" />
        <el-table-column prop="deviceName" label="设备名称" min-width="160" />
        <el-table-column prop="action" label="指令动作" width="100" />

        <el-table-column label="下发来源" width="110">
          <template #default="{ row }">
            <el-tag
              size="small"
              effect="plain"
              :type="row.source === '联动策略' ? 'warning' : 'info'"
            >
              {{ row.source }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="operator" label="操作人" width="110" />
        <el-table-column prop="time" label="下发时间" min-width="170" />

        <el-table-column label="执行结果" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="resultType(row.result)">{{ row.result }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
      </el-table>

      <el-empty v-if="!filteredList.length" description="暂无符合条件的指令记录" :image-size="80" />
    </el-card>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器 ========== */
.commands-page {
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
      color: #ef4444;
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
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.toolbar-search {
  width: 320px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

.toolbar-select {
  width: 150px;

  :deep(.el-select__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

/* ========== 表格 ========== */
.command-table {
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
}
</style>
