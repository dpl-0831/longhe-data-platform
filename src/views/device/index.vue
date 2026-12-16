<script setup>
/**
 * 设备管理页（src/views/device/index.vue）
 *
 * 页面结构：
 * 1. 顶部 4 个统计卡片（设备总数 / 在线 / 离线 / 故障），数据由列表接口返回的 stats 提供；
 * 2. 主体表格卡片：搜索（名称/MAC）+ 状态筛选 + 新增设备按钮；
 * 3. 新增 / 编辑 / 查看详情弹窗；
 * 4. 删除二次确认。
 *
 * 说明：列表、新增、编辑、删除均走后端真实接口（/v1/iot/devices），
 * 本地仅保留设备类型、所属大棚等静态字典选项。
 */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import { DEVICE_STATUS, DEVICE_TYPE_OPTIONS } from '@/mock/deviceData'

const router = useRouter()

/* ========== 1. 字典配置 ========== */
/** 设备状态字典（来自共享 Mock 模块，与详情页保持一致） */
const statusMap = DEVICE_STATUS

/** 状态标签取值：status 非法值时按离线兜底，避免模板解引用报错 */
const getStatus = (row) => statusMap[row.status] || statusMap.offline

/** 弹窗下拉选项 */
const typeOptions = DEVICE_TYPE_OPTIONS

/* ========== 2. 列表数据（真实接口） ========== */
/** 列表数据：来自 GET /v1/iot/devices */
const tableData = ref([])
/** 接口返回的状态统计（全表口径，非当前页） */
const serverStats = ref({ total: 0, online: 0, offline: 0, fault: 0 })
/** 加载中标记 */
const loading = ref(false)

/** 拉取设备列表：keyword / status 走接口参数，由服务端过滤 */
const loadData = async () => {
  loading.value = true
  try {
    const res = await request.get('/iot/devices', {
      params: {
        page: 1,
        size: 100,
        status: query.status || undefined,
        keyword: query.keyword.trim() || undefined
      }
    })
    tableData.value = res.data.records
    serverStats.value = {
      total: res.data.total,
      online: res.data.stats.online,
      offline: res.data.stats.offline,
      fault: res.data.stats.fault
    }
  } finally {
    loading.value = false
  }
}

/** 页面加载后拉取一次 */
onMounted(() => {
  loadData()
  loadParcels()
})

/** 所属大棚下拉：来自真实地块接口（后端按地块名匹配，不能用本地字典） */
const parcelOptions = ref([])
/** 模板绑定名（与弹窗表单字段 greenhouse 对应） */
const greenhouseOptions = parcelOptions
const loadParcels = async () => {
  const res = await request.get('/farm/parcels', {
    params: { page: 1, size: 100 }
  })
  parcelOptions.value = res.data.records.map((item) => item.name)
}

/* ========== 3. 统计卡片（接口统计） ========== */
const stats = computed(() => serverStats.value)

/* ========== 4. 筛选 ========== */
/** 工具栏查询条件 */
const query = reactive({
  keyword: '',
  status: ''
})

/** 表格展示数据：keyword / status 已由接口过滤，这里直接展示 */
const filteredData = computed(() => tableData.value)

/** 查询条件变化时重新请求接口 */
watch(
  () => [query.keyword, query.status],
  () => loadData()
)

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
  name: [
    { required: true, message: '请输入设备名称', trigger: 'blur' },
    { max: 15, message: '设备名称不能超过15字符', trigger: ['change', 'blur'] }
  ],
  mac: [
    { required: true, message: '请输入 MAC 地址', trigger: 'blur' },
    // MAC 格式校验：6 组十六进制，冒号或连字符分隔，如 AA:BB:CC:DD:EE:FF / AA-BB-CC-DD-EE-FF
    {
      pattern: /^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$/,
      message: 'MAC 地址格式不正确，应为 XX:XX:XX:XX:XX:XX（十六进制，冒号或连字符分隔）',
      trigger: ['change', 'blur']
    }
  ],
  type: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
  greenhouse: [{ required: true, message: '请选择所属地块', trigger: 'change' }]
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

/** MAC 归一化：后端只接受冒号分隔格式，提交前把连字符转冒号并统一大写 */
const normalizeMac = (mac) => mac.replace(/-/g, ':').toUpperCase()

/** 新增：POST /v1/iot/devices，成功后重新拉取列表（编号由后端生成） */
const handleAdd = async () => {
  await request.post('/iot/devices', {
    name: form.name,
    mac: normalizeMac(form.mac),
    type: form.type,
    greenhouse: form.greenhouse
  })
  ElMessage.success('新增成功')
  await loadData()
}

/** 编辑：PUT /v1/iot/devices/{id}，成功后重新拉取列表 */
const handleEdit = async () => {
  await request.put(`/iot/devices/${editingId.value}`, {
    name: form.name,
    mac: normalizeMac(form.mac),
    type: form.type,
    greenhouse: form.greenhouse
  })
  ElMessage.success('保存成功')
  await loadData()
}

/** 保存：校验通过后按弹窗模式分发到新增 / 编辑，成功才关闭弹窗 */
const handleSave = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return // 校验不通过，错误提示由表单展示
  }
  try {
    if (dialogMode.value === 'add') {
      await handleAdd()
    } else {
      await handleEdit()
    }
    dialogVisible.value = false
  } catch {
    // 业务错误（MAC 重复、格式不符等）已由 request 拦截器统一提示
  }
}

/** 删除：二次确认后调用 DELETE 接口，成功后重新拉取列表 */
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除设备「${row.name}」吗？`, '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return // 用户取消
  }
  try {
    await request.delete(`/iot/devices/${row.id}`)
    ElMessage.success('删除成功')
    await loadData()
  } catch {
    // 有未完成维修工单等业务拦截（40907）已由拦截器提示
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
            <el-option
              v-for="(opt, key) in statusMap"
              :key="key"
              :label="opt.text"
              :value="key"
            />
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
              :class="getStatus(row).className"
              effect="plain"
            >
              {{ getStatus(row).text }}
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
    color: var(--text-placeholder);
  }

  .stat-value {
    font-size: 28px;
    font-weight: 600;
    line-height: 1.2;
    color: var(--text-primary); /* 设备总数：黑字 */
  }

  /* 在线：绿字 / 离线：灰字 / 故障：红字 */
  .stat-value--online {
    color: #2e7d32;
  }

  .stat-value--offline {
    color: var(--text-placeholder);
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
    background-color: var(--bg-page);
    border-radius: 20px;
    box-shadow: none;
  }
}

/* 浅灰底、无边框下拉框 */
.toolbar-select {
  width: 150px;

  :deep(.el-select__wrapper) {
    padding: 4px 14px;
    background-color: var(--bg-page);
    border-radius: 20px;
    box-shadow: none;
  }
}

/* 黑底白字胶囊按钮 */
.add-btn {
  --el-button-text-color: #ffffff;
  --el-button-bg-color: var(--text-primary);
  --el-button-border-color: var(--text-primary);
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
    color: var(--text-secondary);
    font-weight: 500;
    border-bottom: 1px solid var(--border-light);
  }

  :deep(td.el-table__cell) {
    padding: 14px 8px;
    color: var(--text-primary);
    border-bottom: 1px solid var(--border-light);
  }

  :deep(.el-table__row--striped td.el-table__cell) {
    background-color: #fafafa;
  }

  /* 操作列文字按钮：主题绿 */
  .action-btn {
    padding: 0;
    color: var(--success);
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
    background-color: var(--bg-hover);
    color: var(--text-regular);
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
      color: var(--text-regular);
      font-size: 13px;
    }
  }

  .cancel-btn {
    border: none;
    border-radius: 8px;
    background-color: var(--bg-page);
    color: var(--text-regular);
  }
}
</style>
