<script setup>
/**
 * 系统参数配置（src/views/system/config/index.vue）
 * 路由：/system/config
 *
 * 对应数据库表 sys_config：以键值对形式维护平台运行参数。
 * 页面结构：参数搜索 + 参数表格（参数键 / 参数值 / 说明 / 更新时间）+ 编辑弹窗。
 * 仅超级管理员可见（系统管理菜单）。
 */
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'

/* ========== 1. 系统参数（sys_config） ========== */
const configs = ref([
  { key: 'system.site.name', value: '智慧农业综合管理平台', desc: '系统名称，展示于登录页与导航栏', updatedAt: '2026-05-20 09:00' },
  { key: 'trace.scan.url', value: 'https://agri.example.com/h5/trace', desc: '溯源码扫码跳转地址（H5 溯源页）', updatedAt: '2026-05-21 14:12' },
  { key: 'device.offline.minutes', value: '10', desc: '设备离线判定时长（分钟）', updatedAt: '2026-05-22 10:35' },
  { key: 'alert.retry.times', value: '3', desc: '告警通知失败后的重试次数', updatedAt: '2026-05-25 16:08' },
  { key: 'iot.upload.interval', value: '30', desc: '设备数据上报间隔（秒）', updatedAt: '2026-05-28 08:40' },
  { key: 'system.session.timeout', value: '120', desc: '登录会话超时时间（分钟）', updatedAt: '2026-06-01 09:26' }
])

/* ========== 2. 搜索 ========== */
const keyword = ref('')

const filteredConfigs = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return configs.value
  return configs.value.filter(
    (item) => item.key.toLowerCase().includes(kw) || item.desc.toLowerCase().includes(kw)
  )
})

/* ========== 3. 编辑弹窗 ========== */
const dialogVisible = ref(false)
const formRef = ref(null)
const currentKey = ref('')

const form = reactive({
  value: ''
})

const rules = {
  value: [{ required: true, message: '请输入参数值', trigger: 'blur' }]
}

const openDialog = (row) => {
  currentKey.value = row.key
  form.value = row.value
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

const handleSave = () => {
  formRef.value?.validate((valid) => {
    if (!valid) return
    const target = configs.value.find((item) => item.key === currentKey.value)
    if (!target) {
      ElMessage.error('参数不存在，保存失败')
      return
    }
    target.value = form.value
    target.updatedAt = new Date().toLocaleString()
    dialogVisible.value = false
    ElMessage.success('参数已保存')
  })
}
</script>

<template>
  <div class="config-page">
    <el-card class="table-card">
      <div class="toolbar">
        <div>
          <h2 class="card-title">系统参数</h2>
          <p class="card-sub">参数修改后对平台运行立即生效，请谨慎操作</p>
        </div>
        <el-input
          v-model="keyword"
          class="toolbar-search"
          placeholder="搜索参数键 / 说明"
          :prefix-icon="Search"
          clearable
        />
      </div>

      <el-table :data="filteredConfigs" stripe class="config-table">
        <el-table-column prop="key" label="参数键" min-width="220">
          <template #default="{ row }">
            <code class="config-key">{{ row.key }}</code>
          </template>
        </el-table-column>
        <el-table-column prop="value" label="参数值" min-width="240" show-overflow-tooltip />
        <el-table-column prop="desc" label="参数说明" min-width="260" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link class="action-btn" @click="openDialog(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!filteredConfigs.length" description="暂无符合条件的系统参数" :image-size="80" />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      title="编辑系统参数"
      width="460px"
      class="config-dialog"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form">
        <el-form-item label="参数键">
          <el-input :model-value="currentKey" disabled />
        </el-form-item>
        <el-form-item label="参数值" prop="value">
          <el-input v-model="form.value" placeholder="请输入参数值" />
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
.config-page {
  padding: 24px;
  background-color: #f5f5f7;
}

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

.toolbar-search {
  width: 260px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

.config-table {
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
  }
}

.config-key {
  padding: 2px 8px;
  border-radius: 6px;
  background-color: #f3f4f6;
  color: #4b5563;
  font-size: 12px;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
}

.config-dialog {
  border-radius: 20px;

  :deep(.el-dialog__header) {
    padding-bottom: 8px;
    font-weight: 600;
  }

  .dialog-form {
    :deep(.el-input__wrapper) {
      padding: 6px 14px;
      background-color: #f8fafc;
      border: none;
      border-radius: 8px;
      box-shadow: none;
    }

    :deep(.el-input__wrapper.is-disabled) {
      background-color: #f3f4f6;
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
