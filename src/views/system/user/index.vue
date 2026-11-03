<script setup>
/**
 * 用户管理（src/views/system/user/index.vue）
 *
 * 页面结构：
 * 1. 顶部工具栏：用户名/姓名搜索 + 状态下拉 + 黑色「新增用户」；
 * 2. 用户表格：用户名 / 姓名 / 手机号 / 所属角色 / 状态开关 / 操作；
 * 3. 新增 / 编辑弹窗：用户名（仅新增可填）、密码、姓名、手机号、角色多选。
 */
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'

/* ========== 1. 字典配置 ========== */
/** 可分配的角色选项（角色多选框使用） */
const roleOptions = ['超级管理员', '园区主管', '技术员', '普通农户']

/* ========== 2. Mock 用户数据 ========== */
const userList = ref([
  {
    id: 1,
    username: 'admin',
    name: '系统管理员',
    phone: '138 0013 8000',
    roles: ['超级管理员'],
    enabled: true,
    password: '123456'
  },
  {
    id: 2,
    username: 'zhangwei',
    name: '张伟',
    phone: '139 8888 1024',
    roles: ['园区主管'],
    enabled: true,
    password: '123456'
  },
  {
    id: 3,
    username: 'lina',
    name: '李娜',
    phone: '137 6666 5520',
    roles: ['技术员', '普通农户'],
    enabled: true,
    password: '123456'
  },
  {
    id: 4,
    username: 'wangqiang',
    name: '王强',
    phone: '135 2222 3344',
    roles: ['普通农户'],
    enabled: false,
    password: '123456'
  },
  {
    id: 5,
    username: 'chenming',
    name: '陈明',
    phone: '136 9999 8877',
    roles: ['技术员'],
    enabled: true,
    password: '123456'
  },
  {
    id: 6,
    username: 'liuya',
    name: '刘洋',
    phone: '133 5555 6677',
    roles: ['普通农户'],
    enabled: true,
    password: '123456'
  }
])

/* ========== 3. 搜索与筛选 ========== */
const query = reactive({
  keyword: '',
  status: ''
})

/** 过滤后的用户列表 */
const filteredUsers = computed(() => {
  const keyword = query.keyword.trim().toLowerCase()

  return userList.value.filter((user) => {
    const matchKeyword =
      !keyword ||
      user.username.toLowerCase().includes(keyword) ||
      user.name.toLowerCase().includes(keyword)

    const matchStatus =
      !query.status ||
      (query.status === 'enabled' && user.enabled) ||
      (query.status === 'disabled' && !user.enabled)

    return matchKeyword && matchStatus
  })
})

/** 切换启用状态（本地模拟） */
const handleToggleStatus = (row, val) => {
  row.enabled = val
  ElMessage.success(`「${row.name}」已${val ? '启用' : '禁用'}`)
}

/* ========== 4. 新增 / 编辑弹窗 ========== */
const dialogVisible = ref(false)
/** 弹窗模式：add 新增 / edit 编辑 */
const dialogMode = ref('add')
/** 当前编辑的用户 id */
const editingId = ref(0)

const formRef = ref(null)

const form = reactive({
  username: '',
  password: '',
  name: '',
  phone: '',
  roles: []
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  roles: [{ required: true, type: 'array', min: 1, message: '请至少分配一个角色', trigger: 'change' }]
}

/** 弹窗标题 */
const dialogTitle = computed(() => (dialogMode.value === 'add' ? '新增用户' : '编辑用户'))

/** 打开弹窗 */
const openDialog = (mode, row) => {
  dialogMode.value = mode
  dialogVisible.value = true
  formRef.value?.clearValidate()

  if (row) {
    editingId.value = row.id
    Object.assign(form, {
      username: row.username,
      password: row.password,
      name: row.name,
      phone: row.phone,
      roles: [...row.roles]
    })
  } else {
    editingId.value = 0
    Object.assign(form, {
      username: '',
      password: '',
      name: '',
      phone: '',
      roles: []
    })
  }
}

/** 保存：新增插入，编辑更新 */
const handleSave = () => {
  formRef.value?.validate((valid) => {
    if (!valid) return

    if (dialogMode.value === 'add') {
      if (userList.value.some((u) => u.username === form.username)) {
        ElMessage.error('用户名已存在')
        return
      }
      userList.value.unshift({
        id: Date.now(),
        enabled: true,
        ...form,
        roles: [...form.roles]
      })
      ElMessage.success('新增成功')
    } else {
      const target = userList.value.find((u) => u.id === editingId.value)
      if (target) Object.assign(target, { ...form, roles: [...form.roles] })
      ElMessage.success('保存成功')
    }

    dialogVisible.value = false
  })
}

/** 重置密码（模拟） */
const handleResetPassword = (row) => {
  row.password = '123456'
  ElMessage.success(`「${row.name}」密码已重置为 123456`)
}

/** 删除用户 */
const handleDelete = (row) => {
  userList.value = userList.value.filter((u) => u.id !== row.id)
  ElMessage.success('删除成功')
}
</script>

<template>
  <div class="user-page">
    <!-- ==================== 顶部工具栏 ==================== -->
    <div class="top-bar">
      <div class="toolbar-left">
        <!-- 搜索框 -->
        <el-input
          v-model="query.keyword"
          class="toolbar-search"
          placeholder="搜索用户名 / 姓名"
          :prefix-icon="Search"
          clearable
        />

        <!-- 状态筛选 -->
        <el-select v-model="query.status" class="toolbar-select" placeholder="全部状态" clearable>
          <el-option label="启用" value="enabled" />
          <el-option label="禁用" value="disabled" />
        </el-select>
      </div>

      <!-- 新增用户 -->
      <el-button class="add-btn" :icon="Plus" @click="openDialog('add')">
        新增用户
      </el-button>
    </div>

    <!-- ==================== 用户表格卡片 ==================== -->
    <el-card class="table-card">
      <el-table :data="filteredUsers" stripe class="user-table">
        <el-table-column prop="username" label="用户名" min-width="130" />
        <el-table-column prop="name" label="姓名" min-width="110" />
        <el-table-column prop="phone" label="手机号" min-width="150" />

        <!-- 所属角色：浅绿色标签 -->
        <el-table-column label="所属角色" min-width="200">
          <template #default="{ row }">
            <el-tag
              v-for="role in row.roles"
              :key="role"
              class="role-tag"
              effect="plain"
            >
              {{ role }}
            </el-tag>
          </template>
        </el-table-column>

        <!-- 状态：开关控制 -->
        <el-table-column label="状态" min-width="110">
          <template #default="{ row }">
            <el-switch
              v-model="row.enabled"
              active-text="启用"
              inactive-text="禁用"
              inline-prompt
              active-color="#10b981"
              inactive-color="#cbd5e1"
              @change="handleToggleStatus(row, $event)"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" min-width="230" fixed="right">
          <template #default="{ row }">
            <el-button link class="action-btn" @click="openDialog('edit', row)">
              编辑
            </el-button>
            <el-button link class="action-btn" @click="handleResetPassword(row)">
              重置密码
            </el-button>
            <el-button link class="action-btn action-btn--danger" @click="handleDelete(row)">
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
      class="user-dialog"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form">
        <el-form-item label="用户名" prop="username">
          <!-- 仅新增可填 -->
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            :disabled="dialogMode === 'edit'"
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>

        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入姓名" />
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>

        <!-- 角色分配：多选框 -->
        <el-form-item label="角色分配" prop="roles">
          <el-checkbox-group v-model="form.roles" class="role-check-group">
            <el-checkbox v-for="role in roleOptions" :key="role" :value="role" class="role-check">
              {{ role }}
            </el-checkbox>
          </el-checkbox-group>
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
/* ========== 页面容器 ========== */
.user-page {
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 顶部工具栏 ========== */
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

/* 浅灰底、无边框控件 */
.toolbar-search {
  width: 260px;

  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #ffffff;
    border-radius: 20px;
    box-shadow: 0 4px 14px rgba(0, 0, 0, 0.04);
  }
}

.toolbar-select {
  width: 150px;

  :deep(.el-select__wrapper) {
    padding: 4px 14px;
    background-color: #ffffff;
    border-radius: 20px;
    box-shadow: 0 4px 14px rgba(0, 0, 0, 0.04);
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

  padding: 10px 24px;
  border-radius: 22px;
  font-weight: 500;
}

/* ========== 表格卡片 ========== */
.table-card {
  background-color: #ffffff;
  border: none;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);

  :deep(.el-card__body) {
    padding: 24px;
  }
}

/* 表格：无边框，仅横向分割线 */
.user-table {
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

/* 角色标签：浅绿底 + 深绿字 */
.role-tag {
  margin-right: 6px;
  padding: 0 10px;
  border: none;
  border-radius: 6px;
  background-color: #e8f5e9;
  color: #2e7d32;
  font-size: 12px;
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
.user-dialog {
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

  .role-check-group {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px 16px;
    width: 100%;
  }

  .role-check {
    margin-right: 0;
    padding: 8px 10px;
    border-radius: 8px;

    &:hover {
      background-color: #f8fafc;
    }

    :deep(.el-checkbox__inner) {
      border-color: #d1d5db;
    }

    :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
      background-color: #10b981;
      border-color: #10b981;
    }

    :deep(.el-checkbox__input.is-checked + .el-checkbox__label) {
      color: #111827;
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
