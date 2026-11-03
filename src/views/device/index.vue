<script setup>
/**
 * 设备管理页（src/views/device/index.vue）
 *
 * 页面结构：
 * 1. 顶部 4 个统计卡片（设备总数 / 在线 / 离线 / 故障），数据由 Mock 列表动态计算；
 * 2. 主体表格卡片：搜索（名称/MAC）+ 状态筛选 + 新增设备按钮；
 * 3. 新增 / 编辑 / 查看详情弹窗；
 * 4. 删除二次确认。
 *
 * 说明：当前使用本地 Mock 数据，后续接入接口时替换 tableData 来源即可。
 */
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'

const router = useRouter()

/* ========== 1. 字典配置 ========== */
/** 设备状态字典：文案 + 标签样式类 */
const statusMap = {
  online: { text: '在线', className: 'status-tag--online' },
  offline: { text: '离线', className: 'status-tag--offline' },
  fault: { text: '故障', className: 'status-tag--fault' }
}

/** 弹窗下拉选项 */
const typeOptions = ['环境传感器', '灌溉设备', '安防设备', '执行设备']
const greenhouseOptions = ['1 号大棚', '2 号大棚', '3 号大棚', '试验田']

/* ========== 2. Mock 数据 ========== */
const tableData = ref([
  {
    id: 'DEV-1001',
    name: '土壤温湿度传感器',
    mac: '00:1A:2B:3C:4D:01',
    type: '环境传感器',
    greenhouse: '1 号大棚',
    status: 'online'
  },
  {
    id: 'DEV-1002',
    name: '智能水肥一体机',
    mac: '00:1A:2B:3C:4D:02',
    type: '灌溉设备',
    greenhouse: '2 号大棚',
    status: 'online'
  },
  {
    id: 'DEV-1003',
    name: '虫情测报灯',
    mac: '00:1A:2B:3C:4D:03',
    type: '环境传感器',
    greenhouse: '3 号大棚',
    status: 'online'
  },
  {
    id: 'DEV-1004',
    name: '大棚放风机',
    mac: '00:1A:2B:3C:4D:04',
    type: '执行设备',
    greenhouse: '3 号大棚',
    status: 'fault'
  },
  {
    id: 'DEV-1005',
    name: '气象站',
    mac: '00:1A:2B:3C:4D:05',
    type: '环境传感器',
    greenhouse: '试验田',
    status: 'offline'
  },
  {
    id: 'DEV-1006',
    name: '视频监控球机',
    mac: '00:1A:2B:3C:4D:06',
    type: '安防设备',
    greenhouse: '2 号大棚',
    status: 'offline'
  },
  {
    id: 'DEV-1007',
    name: '水肥流量计',
    mac: '00:1A:2B:3C:4D:07',
    type: '灌溉设备',
    greenhouse: '1 号大棚',
    status: 'online'
  },
  {
    id: 'DEV-1008',
    name: '土壤 pH 检测仪',
    mac: '00:1A:2B:3C:4D:08',
    type: '环境传感器',
    greenhouse: '试验田',
    status: 'offline'
  }
])

/* ========== 3. 统计卡片（动态计算） ========== */
const stats = computed(() => {
  const count = (status) =>
    tableData.value.filter((item) => item.status === status).length

  return {
    total: tableData.value.length,
    online: count('online'),
    offline: count('offline'),
    fault: count('fault')
  }
})

/* ========== 4. 筛选 ========== */
/** 工具栏查询条件 */
const query = reactive({
  keyword: '',
  status: ''
})

/** 表格展示数据：按名称 / MAC 搜索 + 状态筛选 */
const filteredData = computed(() => {
  const keyword = query.keyword.trim().toLowerCase()

  return tableData.value.filter((item) => {
    const matchKeyword =
      !keyword ||
      item.name.toLowerCase().includes(keyword) ||
      item.mac.toLowerCase().includes(keyword)
    const matchStatus = !query.status || item.status === query.status
    return matchKeyword && matchStatus
  })
})

/* ========== 5. 新增 / 编辑弹窗 ========== */
const dialogVisible = ref(false)
/** 弹窗模式：add 新增 / edit 编辑 */
const dialogMode = ref('add')
/** 当前编辑的设备 id */
const editingId = ref('')

const formRef = ref(null)

/** 弹窗表单数据 */
const form = reactive({
  name: '',
  mac: '',
  type: '',
  greenhouse: ''
})

/** 表单校验规则 */
const rules = {
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  mac: [{ required: true, message: '请输入 MAC 地址', trigger: 'blur' }]
}

/** 弹窗标题 */
const dialogTitle = computed(() =>
  dialogMode.value === 'add' ? '新增设备' : '编辑设备'
)

/** 查看详情：跳转到设备详情页，通过 query 携带设备 ID */
const goDetail = (row) => {
  router.push({ path: '/device/detail', query: { id: row.id } })
}

/** 打开弹窗：mode 为 add / edit，row 为当前行数据 */
const openDialog = (mode, row) => {
  dialogMode.value = mode
  dialogVisible.value = true
  formRef.value?.clearValidate()

  if (row) {
    editingId.value = row.id
    Object.assign(form, {
      name: row.name,
      mac: row.mac,
      type: row.type,
      greenhouse: row.greenhouse
    })
  } else {
    editingId.value = ''
    Object.assign(form, { name: '', mac: '', type: '', greenhouse: '' })
  }
}

/** 保存：新增时插入列表，编辑时更新对应行（均为本地模拟） */
const handleSave = () => {
  formRef.value?.validate((valid) => {
    if (!valid) return

    if (dialogMode.value === 'add') {
      tableData.value.unshift({
        id: `DEV-${Date.now().toString().slice(-6)}`,
        status: 'offline', // 新建设备默认离线，等待接入
        ...form
      })
      ElMessage.success('新增成功')
    } else {
      const target = tableData.value.find((item) => item.id === editingId.value)
      if (target) Object.assign(target, form)
      ElMessage.success('保存成功')
    }

    dialogVisible.value = false
  })
}

/** 删除：二次确认后从列表移除 */
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除设备「${row.name}」吗？`, '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    tableData.value = tableData.value.filter((item) => item.id !== row.id)
    ElMessage.success('删除成功')
  } catch {
    // 用户取消
  }
}
</script>

<template>
  <div class="device-page">
    <!-- ==================== 顶部统计卡片 ==================== -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <p class="stat-label">设备总数</p>
          <p class="stat-value">{{ stats.total }}</p>
        </div>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <p class="stat-label">在线设备</p>
          <p class="stat-value stat-value--online">{{ stats.online }}</p>
        </div>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <p class="stat-label">离线设备</p>
          <p class="stat-value stat-value--offline">{{ stats.offline }}</p>
        </div>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <p class="stat-label">故障设备</p>
          <p class="stat-value stat-value--fault">{{ stats.fault }}</p>
        </div>
      </el-col>
    </el-row>

    <!-- ==================== 主体表格卡片 ==================== -->
    <el-card class="table-card">
      <!-- 工具栏 -->
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input
            v-model="query.keyword"
            class="toolbar-search"
            placeholder="搜索设备名称 / MAC 地址"
            :prefix-icon="Search"
            clearable
          />

          <el-select
            v-model="query.status"
            class="toolbar-select"
            placeholder="全部状态"
            clearable
          >
            <el-option label="在线" value="online" />
            <el-option label="离线" value="offline" />
          </el-select>
        </div>

        <el-button class="add-btn" :icon="Plus" @click="openDialog('add')">
          新增设备
        </el-button>
      </div>

      <!-- 设备表格 -->
      <el-table :data="filteredData" stripe class="device-table">
        <el-table-column prop="name" label="设备名称" min-width="160" />
        <el-table-column prop="mac" label="MAC 地址" min-width="170" />
        <el-table-column prop="type" label="设备类型" min-width="120" />
        <el-table-column prop="greenhouse" label="所属大棚" min-width="120" />

        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag
              class="status-tag"
              :class="statusMap[row.status].className"
              effect="plain"
            >
              {{ statusMap[row.status].text }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="200" fixed="right">
          <template #default="{ row }">
            <el-button link class="action-btn" @click="goDetail(row)">
              查看详情
            </el-button>
            <el-button link class="action-btn" @click="openDialog('edit', row)">
              编辑
            </el-button>
            <el-button link class="action-btn" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ==================== 新增 / 编辑弹窗 ==================== -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="480px"
      class="device-dialog"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        class="dialog-form"
      >
        <el-form-item label="设备名称" prop="name">
          <el-input
            v-model="form.name"
            placeholder="请输入设备名称"
          />
        </el-form-item>

        <el-form-item label="MAC 地址" prop="mac">
          <el-input
            v-model="form.mac"
            placeholder="请输入 MAC 地址，如 00:1A:2B:3C:4D:5E"
          />
        </el-form-item>

        <el-form-item label="设备类型" prop="type">
          <el-select
            v-model="form.type"
            placeholder="请选择设备类型"
          >
            <el-option
              v-for="item in typeOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="所属大棚" prop="greenhouse">
          <el-select
            v-model="form.greenhouse"
            placeholder="请选择所属大棚"
          >
            <el-option
              v-for="item in greenhouseOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button class="cancel-btn" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 统计卡片 ========== */
.stat-row {
  margin-bottom: 4px;

  .el-col {
    margin-bottom: 16px;
  }
}

.stat-card {
  padding: 22px 24px;
  background-color: #ffffff;
  border: none;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);

  .stat-label {
    margin-bottom: 10px;
    font-size: 13px;
    color: #9ca3af;
  }

  .stat-value {
    font-size: 28px;
    font-weight: 600;
    line-height: 1.2;
    color: #111827; /* 设备总数：黑字 */
  }

  /* 在线：绿字 / 离线：灰字 / 故障：红字 */
  .stat-value--online {
    color: #2e7d32;
  }

  .stat-value--offline {
    color: #9ca3af;
  }

  .stat-value--fault {
    color: #ef4444;
  }
}

/* ========== 表格卡片 ========== */
.table-card {
  :deep(.el-card__body) {
    padding: 24px;
  }
}

/* ========== 工具栏 ========== */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;

  .toolbar-left {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
  }
}

/* 浅灰底、无边框搜索框 */
.toolbar-search {
  width: 280px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

/* 浅灰底、无边框下拉框 */
.toolbar-select {
  width: 150px;

  :deep(.el-select__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

/* 黑底白字胶囊按钮 */
.add-btn {
  --el-button-text-color: #ffffff;
  --el-button-bg-color: #111827;
  --el-button-border-color: #111827;
  --el-button-hover-text-color: #ffffff;
  --el-button-hover-bg-color: #000000;
  --el-button-hover-border-color: #000000;
  --el-button-active-text-color: #ffffff;
  --el-button-active-bg-color: #000000;
  --el-button-active-border-color: #000000;

  padding: 10px 24px;
  border-radius: 22px;
  font-weight: 500;
}

/* ========== 表格：无边框，仅极淡横向分割线 ========== */
.device-table {
  /* .device-table 就是 el-table 的根元素，变量直接定义在这里 */
  --el-table-border-color: transparent; /* 去掉所有纵向 / 外边框 */
  --el-table-header-bg-color: #f8fafc;  /* 表头极浅灰 */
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

  :deep(.el-table__row--striped td.el-table__cell) {
    background-color: #fafafa;
  }

  /* 操作列文字按钮：主题绿 */
  .action-btn {
    padding: 0;
    color: #10b981;
    font-size: 13px;

    & + .action-btn {
      margin-left: 14px;
    }

    &:hover {
      color: #059669;
    }
  }
}

/* ========== 状态标签 ========== */
.status-tag {
  padding: 0 10px;
  border: none;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;

  /* 在线：浅绿底 + 深绿字 */
  &.status-tag--online {
    background-color: #e8f5e9;
    color: #2e7d32;
  }

  /* 离线：浅灰底 + 深灰字 */
  &.status-tag--offline {
    background-color: #f3f4f6;
    color: #4b5563;
  }

  /* 故障：浅红底 + 深红字 */
  &.status-tag--fault {
    background-color: #fee2e2;
    color: #b91c1c;
  }
}

/* ========== 弹窗 ========== */
.device-dialog {
  border-radius: 20px;

  :deep(.el-dialog__header) {
    padding-bottom: 8px;
    font-weight: 600;
  }

  :deep(.el-dialog__body) {
    padding-top: 4px;
  }

  /* 输入框与登录页保持一致：浅灰底、无边框、8px 圆角 */
  .dialog-form {
    :deep(.el-input__wrapper),
    :deep(.el-select__wrapper) {
      padding: 6px 14px;
      background-color: #f8fafc;
      border: none;
      border-radius: 8px;
      box-shadow: none;
    }

    :deep(.el-input__inner) {
      color: #1f2937;
    }

    :deep(.el-form-item__label) {
      color: #4b5563;
      font-size: 13px;
    }
  }

  .cancel-btn {
    border: none;
    border-radius: 8px;
    background-color: #f5f5f6;
    color: #4b5563;
  }
}
</style>
