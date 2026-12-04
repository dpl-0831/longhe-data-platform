<script setup>
/**
 * 第三方服务配置（src/views/system/thirdparty/index.vue）
 * 路由：/system/thirdparty
 *
 * 对应数据库表 third_party_config：维护地图、公众号、短信、对象存储等外部服务接入信息。
 * 页面结构：第三方服务表格（接入类型 / AppKey / 状态 / 更新时间）+ 编辑弹窗 + 连接测试。
 * 仅超级管理员可见（系统管理菜单）。
 */
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'

/* ========== 1. 第三方服务配置（third_party_config） ========== */
const configs = ref([
  {
    id: 1,
    name: '高德地图',
    type: '地图服务',
    appKey: 'a1b2c3d4e5f6a7b8',
    appSecret: 'amap-secret-2026',
    endpoint: 'https://restapi.amap.com',
    enabled: true,
    updatedAt: '2026-05-18 10:20'
  },
  {
    id: 2,
    name: '微信公众号',
    type: '消息推送',
    appKey: 'wx8f3c21d9e04b5a7c',
    appSecret: 'wechat-secret-2026',
    endpoint: 'https://api.weixin.qq.com',
    enabled: true,
    updatedAt: '2026-05-24 15:42'
  },
  {
    id: 3,
    name: '阿里云短信',
    type: '短信服务',
    appKey: 'LTAI5tQ9xK2mN8pR',
    appSecret: 'sms-secret-2026',
    endpoint: 'https://dysmsapi.aliyuncs.com',
    enabled: false,
    updatedAt: '2026-05-29 09:05'
  },
  {
    id: 4,
    name: '对象存储 OSS',
    type: '文件存储',
    appKey: 'oss-access-key-2026',
    appSecret: 'oss-secret-2026',
    endpoint: 'https://oss-cn-hangzhou.aliyuncs.com',
    enabled: true,
    updatedAt: '2026-06-01 11:30'
  }
])

/** 密钥脱敏展示：仅保留前后各 4 位 */
const maskSecret = (secret) => {
  if (!secret) return '-'
  if (secret.length <= 8) return '********'
  return `${secret.slice(0, 4)}********${secret.slice(-4)}`
}

/* ========== 2. 编辑弹窗 ========== */
const dialogVisible = ref(false)
const formRef = ref(null)
const editingId = ref(0)

const form = reactive({
  name: '',
  appKey: '',
  appSecret: '',
  endpoint: '',
  enabled: true
})

const rules = {
  appKey: [{ required: true, message: '请输入 AppKey', trigger: 'blur' }],
  appSecret: [{ required: true, message: '请输入 AppSecret', trigger: 'blur' }],
  endpoint: [{ required: true, message: '请输入服务地址', trigger: 'blur' }]
}

const openDialog = (row) => {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    appKey: row.appKey,
    appSecret: row.appSecret,
    endpoint: row.endpoint,
    enabled: row.enabled
  })
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

const handleSave = () => {
  formRef.value?.validate((valid) => {
    if (!valid) return
    const target = configs.value.find((item) => item.id === editingId.value)
    if (!target) {
      ElMessage.error('配置不存在，保存失败')
      return
    }
    Object.assign(target, {
      appKey: form.appKey,
      appSecret: form.appSecret,
      endpoint: form.endpoint,
      enabled: form.enabled,
      updatedAt: new Date().toLocaleString()
    })
    dialogVisible.value = false
    ElMessage.success('第三方服务配置已保存')
  })
}

/* ========== 3. 连接测试 ========== */
/** 正在测试的配置 id 集合（控制按钮 Loading） */
const testing = reactive({})

const testConnection = (row) => {
  testing[row.id] = true
  setTimeout(() => {
    testing[row.id] = false
    if (row.enabled) {
      ElMessage.success(`「${row.name}」连接正常（${row.endpoint}）`)
    } else {
      ElMessage.warning(`「${row.name}」当前已停用，请启用后再测试`)
    }
  }, 800)
}

/** 启用状态切换 */
const toggleEnabled = (row, enabled) => {
  row.enabled = enabled
  row.updatedAt = new Date().toLocaleString()
  ElMessage.success(`「${row.name}」已${enabled ? '启用' : '停用'}`)
}
</script>

<template>
  <div class="thirdparty-page">
    <el-card class="table-card">
      <div class="toolbar">
        <div>
          <h2 class="card-title">第三方服务配置</h2>
          <p class="card-sub">外部服务密钥仅用于平台内部调用，修改后立即生效</p>
        </div>
      </div>

      <el-table :data="configs" stripe class="thirdparty-table">
        <el-table-column prop="name" label="平台名称" min-width="150" />
        <el-table-column prop="type" label="接入类型" width="120" />

        <el-table-column label="AppKey" min-width="200">
          <template #default="{ row }">
            <code class="secret-text">{{ row.appKey }}</code>
          </template>
        </el-table-column>

        <el-table-column label="AppSecret" min-width="200">
          <template #default="{ row }">
            <code class="secret-text">{{ maskSecret(row.appSecret) }}</code>
          </template>
        </el-table-column>

        <el-table-column prop="endpoint" label="服务地址" min-width="240" show-overflow-tooltip />

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch
              :model-value="row.enabled"
              active-color="#10b981"
              inactive-color="#cbd5e1"
              @change="toggleEnabled(row, $event)"
            />
          </template>
        </el-table-column>

        <el-table-column prop="updatedAt" label="更新时间" width="180" />

        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link class="action-btn" @click="openDialog(row)">编辑</el-button>
            <el-button
              link
              class="action-btn"
              :loading="testing[row.id]"
              @click="testConnection(row)"
            >
              测试连接
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="`编辑配置：${form.name}`"
      width="500px"
      class="thirdparty-dialog"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form">
        <el-form-item label="AppKey" prop="appKey">
          <el-input v-model="form.appKey" placeholder="请输入 AppKey" />
        </el-form-item>

        <el-form-item label="AppSecret" prop="appSecret">
          <el-input v-model="form.appSecret" type="password" show-password placeholder="请输入 AppSecret" />
        </el-form-item>

        <el-form-item label="服务地址" prop="endpoint">
          <el-input v-model="form.endpoint" placeholder="如：https://restapi.amap.com" />
        </el-form-item>

        <el-form-item label="启用状态">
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
.thirdparty-page {
  padding: 24px;
  background-color: #f5f5f7;
}

.table-card {
  :deep(.el-card__body) {
    padding: 24px;
  }
}

.toolbar {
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

.thirdparty-table {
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

.secret-text {
  padding: 2px 8px;
  border-radius: 6px;
  background-color: #f3f4f6;
  color: #4b5563;
  font-size: 12px;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
}

.thirdparty-dialog {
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
