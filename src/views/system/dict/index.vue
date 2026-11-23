<script setup>
/**
 * 数据字典（src/views/system/dict/index.vue）
 *
 * 页面结构：
 * 1. 左侧：字典分类列表（点击切换，右侧联动）；
 * 2. 右侧：当前分类下的字典项列表（键值对），支持搜索与新增 / 编辑 / 删除。
 */
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'

/* ========== 1. Mock 字典分类数据 ========== */
/**
 * 字典引用映射：每个字典分类（code 键）正被哪些业务模块消费。
 * 业务模块按「字典标签 / 分类语义」取值消费（如种植计划的作物名、
 * 告警中心的等级与处理结果选项），删除分类下任意字典项都会造成
 * 下游模块取值缺失，故按分类维度统一拦截。
 */
const DICT_REF_MAP = {
  sys_crop: ['种植计划（planData）', '地块管理（parcelData）', '溯源批次（batchData）'],
  sys_device_model: ['设备管理（deviceData）', 'GIS 设备图层（gis）'],
  sys_area: ['地块管理（parcelData）', '农事任务（taskData）', '告警中心（alertData）'],
  sys_alert_level: ['告警中心（alertData）', '告警规则（AlertRules）', '园区工作台（ManagerHome）'],
  sys_handle_result: ['告警中心处理弹窗（alertData）', '告警列表归档（AlertList）']
}

const categoryList = ref([
  {
    id: 'crop',
    name: '作物类型',
    code: 'sys_crop',
    items: [
      { id: 1, label: '水稻', value: 'rice', sort: 1, enabled: true },
      { id: 2, label: '玉米', value: 'corn', sort: 2, enabled: true },
      { id: 3, label: '番茄', value: 'tomato', sort: 3, enabled: true },
      { id: 4, label: '黄瓜', value: 'cucumber', sort: 4, enabled: true },
      { id: 5, label: '草莓', value: 'strawberry', sort: 5, enabled: false }
    ]
  },
  {
    id: 'device',
    name: '设备型号',
    code: 'sys_device_model',
    items: [
      { id: 11, label: '温湿度传感器 A1', value: 'TH-A1', sort: 1, enabled: true },
      { id: 12, label: '土壤湿度传感器 S3', value: 'SM-S3', sort: 2, enabled: true },
      { id: 13, label: '光照传感器 L2', value: 'LS-L2', sort: 3, enabled: true },
      { id: 14, label: '高清摄像头 C5', value: 'CAM-C5', sort: 4, enabled: true }
    ]
  },
  {
    id: 'area',
    name: '大棚区域',
    code: 'sys_area',
    items: [
      { id: 21, label: '1号大棚', value: 'greenhouse_01', sort: 1, enabled: true },
      { id: 22, label: '2号大棚', value: 'greenhouse_02', sort: 2, enabled: true },
      { id: 23, label: '3号大棚', value: 'greenhouse_03', sort: 3, enabled: true }
    ]
  },
  {
    id: 'level',
    name: '告警级别',
    code: 'sys_alert_level',
    items: [
      { id: 31, label: '一般', value: 'normal', sort: 1, enabled: true },
      { id: 32, label: '严重', value: 'serious', sort: 2, enabled: true },
      { id: 33, label: '紧急', value: 'urgent', sort: 3, enabled: true }
    ]
  },
  {
    id: 'result',
    name: '处理结果',
    code: 'sys_handle_result',
    items: [
      { id: 41, label: '已解决', value: 'resolved', sort: 1, enabled: true },
      { id: 42, label: '误报', value: 'false_alarm', sort: 2, enabled: true },
      { id: 43, label: '需现场维修', value: 'need_repair', sort: 3, enabled: true }
    ]
  }
])

/** 新增分类（演示环境占位） */
const handleAddCategory = () => {
  ElMessage.info('演示环境暂不支持新增分类')
}

/* ========== 2. 分类选中与联动 ========== */
/** 当前选中的分类 id */
const activeCategoryId = ref(categoryList.value[0].id)

/** 当前分类 */
const activeCategory = computed(
  () => categoryList.value.find((c) => c.id === activeCategoryId.value) || categoryList.value[0]
)

/** 右侧字典项搜索关键字 */
const keyword = ref('')

/** 当前分类下过滤后的字典项 */
const filteredItems = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  const items = activeCategory.value?.items || []

  if (!kw) return items

  return items.filter(
    (item) =>
      item.label.toLowerCase().includes(kw) || item.value.toLowerCase().includes(kw)
  )
})

/** 切换分类时清空搜索 */
const handleSelectCategory = (id) => {
  activeCategoryId.value = id
  keyword.value = ''
}

/* ========== 3. 新增 / 编辑弹窗 ========== */
const dialogVisible = ref(false)
/** 弹窗模式：add 新增 / edit 编辑 */
const dialogMode = ref('add')
/** 当前编辑的字典项 id */
const editingId = ref(0)
const formRef = ref(null)

const form = reactive({
  label: '',
  value: '',
  sort: 1,
  enabled: true
})

const rules = {
  label: [{ required: true, message: '请输入字典标签', trigger: 'blur' }],
  value: [{ required: true, message: '请输入字典键值', trigger: 'blur' }],
  sort: [{ required: true, message: '请输入排序号', trigger: 'blur' }]
}

/** 弹窗标题 */
const dialogTitle = computed(() => (dialogMode.value === 'add' ? '新增字典项' : '编辑字典项'))

/** 打开弹窗 */
const openDialog = (mode, row) => {
  dialogMode.value = mode
  dialogVisible.value = true
  formRef.value?.clearValidate()

  if (row) {
    editingId.value = row.id
    Object.assign(form, {
      label: row.label,
      value: row.value,
      sort: row.sort,
      enabled: row.enabled
    })
  } else {
    editingId.value = 0
    Object.assign(form, {
      label: '',
      value: '',
      sort: (activeCategory.value?.items.length || 0) + 1,
      enabled: true
    })
  }
}

/** 保存：新增插入当前分类，编辑更新 */
const handleSave = () => {
  formRef.value?.validate((valid) => {
    if (!valid) return

    const items = activeCategory.value.items

    if (dialogMode.value === 'add') {
      if (items.some((i) => i.value === form.value)) {
        ElMessage.error('该键值已存在')
        return
      }
      items.push({ id: Date.now(), ...form })
      ElMessage.success('新增成功')
    } else {
      // 编辑：先校验目标存在与键值唯一，未命中不得提示成功（杜绝假成功）
      const idx = items.findIndex((i) => i.id === editingId.value)
      if (idx === -1) {
        ElMessage.error('字典项不存在，保存失败')
        return
      }
      if (items.some((i, k) => k !== idx && i.value === form.value)) {
        ElMessage.error('该键值已存在')
        return
      }
      Object.assign(items[idx], form)
      ElMessage.success('保存成功')
    }

    dialogVisible.value = false
  })
}

/** 删除字典项（引用检查 + 二次确认） */
const handleDelete = (row) => {
  // 引用检查：当前分类正被其他业务模块消费时，禁止删除其下任意字典项
  const refModules = DICT_REF_MAP[activeCategory.value.code]
  if (refModules && refModules.length) {
    ElMessage.warning(`该字典项正被 ${refModules.join('、')} 引用，无法删除`)
    return
  }

  ElMessageBox.confirm(`确定要删除字典项「${row.label}」吗？`, '删除确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      const items = activeCategory.value.items
      activeCategory.value.items = items.filter((i) => i.id !== row.id)
      ElMessage.success('删除成功')
    })
    .catch(() => {})
}

/** 切换启用状态 */
const handleToggle = (row, val) => {
  ElMessage.success(`「${row.label}」已${val ? '启用' : '停用'}`)
}
</script>

<template>
  <div class="dict-page">
    <!-- ==================== 左侧：字典分类列表 ==================== -->
    <div class="category-panel">
      <div class="panel-header">
        <h3 class="panel-title">字典分类</h3>
        <el-button link class="panel-add" :icon="Plus" @click="handleAddCategory">
          新增
        </el-button>
      </div>

      <ul class="category-list">
        <li
          v-for="cat in categoryList"
          :key="cat.id"
          class="category-item"
          :class="{ 'is-active': activeCategoryId === cat.id }"
          @click="handleSelectCategory(cat.id)"
        >
          <div class="category-main">
            <span class="category-name">{{ cat.name }}</span>
            <span class="category-count">{{ cat.items.length }}</span>
          </div>
          <span class="category-code">{{ cat.code }}</span>
        </li>
      </ul>
    </div>

    <!-- ==================== 右侧：字典项列表 ==================== -->
    <div class="item-panel">
      <!-- 面板头部：分类名 + 搜索 + 新增 -->
      <div class="panel-header item-header">
        <div class="header-left">
          <h3 class="panel-title">{{ activeCategory.name }}</h3>
          <span class="header-code">编码：{{ activeCategory.code }}</span>
        </div>

        <div class="header-right">
          <el-input
            v-model="keyword"
            class="item-search"
            placeholder="搜索标签 / 键值"
            :prefix-icon="Search"
            clearable
          />
          <el-button class="add-btn" :icon="Plus" @click="openDialog('add')">
            新增字典项
          </el-button>
        </div>
      </div>

      <!-- 字典项表格 -->
      <el-table :data="filteredItems" stripe class="dict-table">
        <el-table-column prop="label" label="字典标签" min-width="160" />

        <el-table-column prop="value" label="字典键值" min-width="180">
          <template #default="{ row }">
            <code class="dict-value">{{ row.value }}</code>
          </template>
        </el-table-column>

        <el-table-column prop="sort" label="排序" min-width="80" align="center" />

        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-switch
              v-model="row.enabled"
              active-text="启用"
              inactive-text="停用"
              inline-prompt
              active-color="#10b981"
              inactive-color="#cbd5e1"
              @change="handleToggle(row, $event)"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="140" fixed="right">
          <template #default="{ row }">
            <el-button link class="action-btn" @click="openDialog('edit', row)">
              编辑
            </el-button>
            <el-button link class="action-btn action-btn--danger" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!filteredItems.length"
        description="暂无符合条件的字典项"
        :image-size="80"
      />
    </div>

    <!-- ==================== 新增 / 编辑弹窗 ==================== -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="460px"
      class="dict-dialog"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form">
        <el-form-item label="字典标签" prop="label">
          <el-input v-model="form.label" placeholder="如：水稻" />
        </el-form-item>

        <el-form-item label="字典键值" prop="value">
          <el-input v-model="form.value" placeholder="如：rice" />
        </el-form-item>

        <el-form-item label="排序号" prop="sort">
          <el-input-number v-model="form.sort" :min="1" :max="999" class="sort-input" />
        </el-form-item>

        <el-form-item label="状态">
          <el-switch
            v-model="form.enabled"
            active-text="启用"
            inactive-text="停用"
            inline-prompt
            active-color="#10b981"
            inactive-color="#cbd5e1"
          />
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
/* ========== 页面容器：左右分栏 ========== */
.dict-page {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 左侧分类面板 ========== */
.category-panel {
  flex-shrink: 0;
  width: 280px;
  padding: 20px 16px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

/* ========== 右侧字典项面板 ========== */
.item-panel {
  flex: 1;
  min-width: 0;
  padding: 20px 24px 24px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.panel-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #111827;
}

.panel-add {
  color: #10b981;
  font-size: 13px;
}

.item-header {
  .header-left {
    display: flex;
    align-items: baseline;
    gap: 10px;
    min-width: 0;
  }

  .header-code {
    font-size: 12px;
    color: #9ca3af;
    white-space: nowrap;
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 12px;
  }
}

/* ========== 分类列表 ========== */
.category-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.category-item {
  padding: 12px 14px;
  margin-bottom: 6px;
  border-radius: 10px;
  border-left: 3px solid transparent; /* 预留高亮边框位，避免选中时文字位移 */
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover {
    background-color: #f8fafc;
  }

  /* 选中：浅绿背景 + 左侧绿色高亮条 */
  &.is-active {
    background-color: #ecfdf5;
    border-left-color: #10b981;

    .category-name {
      color: #10b981;
      font-weight: 600;
    }
  }
}

.category-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.category-name {
  font-size: 14px;
  color: #4b5563;
}

.category-count {
  min-width: 22px;
  padding: 0 6px;
  border-radius: 10px;
  background-color: #f3f4f6;
  color: #9ca3af;
  font-size: 12px;
  text-align: center;

  .is-active & {
    background-color: #d1fae5;
    color: #10b981;
  }
}

.category-code {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: #d1d5db;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
}

/* ========== 右侧搜索与按钮 ========== */
.item-search {
  width: 200px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f8fafc;
    border-radius: 20px;
    box-shadow: none;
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

/* ========== 表格：无边框，仅横向分割线 ========== */
.dict-table {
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

  :deep(.el-table__row--striped td.el-table__cell) {
    background-color: #fafafa;
  }
}

/* 字典键值：等宽字体 + 浅灰底 */
.dict-value {
  padding: 2px 8px;
  border-radius: 6px;
  background-color: #f3f4f6;
  color: #4b5563;
  font-size: 12px;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
}

/* 操作按钮 */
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

/* ========== 弹窗 ========== */
.dict-dialog {
  border-radius: 20px;

  :deep(.el-dialog__header) {
    padding-bottom: 8px;
    font-weight: 600;
  }

  /* 输入框：浅灰底、无边框、8px 圆角 */
  .dialog-form {
    :deep(.el-input__wrapper) {
      padding: 6px 14px;
      background-color: #f8fafc;
      border: none;
      border-radius: 8px;
      box-shadow: none;
    }

    :deep(.el-form-item__label) {
      color: #4b5563;
      font-size: 13px;
    }
  }

  .sort-input {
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
