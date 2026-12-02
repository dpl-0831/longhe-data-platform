<script setup>
/**
 * 角色与权限管理（src/views/system/role/index.vue）
 *
 * 页面结构（左右分栏）：
 * 1. 左侧 40%：角色列表（名称 / 描述 / 操作），点击行切换右侧权限；
 * 2. 右侧 60%：权限树（el-tree + show-checkbox）+ 保存按钮。
 *
 * 说明：当前角色的权限节点以半选/全选状态回显，保存时模拟接口请求。
 */
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete, Check } from '@element-plus/icons-vue'
import { mockUsers } from '@/mock/userData'

/* ========== 1. 权限树数据（系统菜单权限） ========== */
const menuTree = [
  {
    id: 'dashboard',
    label: '工作台',
    children: [{ id: 'dashboard:overview', label: '数据看板' }]
  },
  {
    id: 'device',
    label: '设备管理',
    children: [
      { id: 'device:list', label: '设备列表' },
      { id: 'device:detail', label: '设备详情' },
      { id: 'device:control', label: '远程控制' }
    ]
  },
  {
    id: 'farm',
    label: '农事管理',
    children: [
      { id: 'farm:plan', label: '农事计划' },
      { id: 'farm:record', label: '农事记录' },
      { id: 'farm:task', label: '任务派发' }
    ]
  },
  {
    id: 'analysis',
    label: '数据分析',
    children: [
      { id: 'analysis:trend', label: '环境趋势' },
      { id: 'analysis:report', label: '统计报表' }
    ]
  },
  {
    id: 'alert',
    label: '告警中心',
    children: [
      { id: 'alert:list', label: '告警列表' },
      { id: 'alert:rule', label: '告警规则' }
    ]
  },
  {
    id: 'monitor',
    label: '视频监控',
    children: [{ id: 'monitor:live', label: '实时监控' }]
  },
  {
    id: 'inventory',
    label: '农资管理',
    children: [{ id: 'inventory:pesticide', label: '农药台账' }]
  },
  {
    id: 'trace',
    label: '质量溯源',
    children: [
      { id: 'trace:batch', label: '采收批次' },
      { id: 'trace:lab', label: '农残检测' }
    ]
  },
  {
    id: 'system',
    label: '系统管理',
    children: [
      { id: 'system:user', label: '用户管理' },
      { id: 'system:role', label: '角色管理' },
      { id: 'system:log', label: '操作日志' }
    ]
  }
]

/* ========== 2. Mock 角色数据 ========== */
/** 成员数量不在此硬编码：统一由下方 getRoleUserCount 按共享用户数据实时统计 */
const roleList = ref([
  {
    id: 'r1',
    name: '超级管理员',
    description: '拥有系统全部权限，不可删除',
    fixed: true,
    perms: [
      'dashboard', 'dashboard:overview',
      'device', 'device:list', 'device:detail', 'device:control',
      'farm', 'farm:plan', 'farm:record', 'farm:task',
      'analysis', 'analysis:trend', 'analysis:report',
      'alert', 'alert:list', 'alert:rule',
      'monitor', 'monitor:live',
      'inventory', 'inventory:pesticide',
      'trace', 'trace:batch', 'trace:lab',
      'system', 'system:user', 'system:role', 'system:log'
    ]
  },
  {
    id: 'r2',
    name: '园区主管',
    description: '负责园区整体运营与数据分析',
    fixed: false,
    perms: [
      'dashboard', 'dashboard:overview',
      'device', 'device:list', 'device:detail',
      'farm', 'farm:plan', 'farm:record', 'farm:task',
      'analysis', 'analysis:trend', 'analysis:report',
      'alert', 'alert:list', 'alert:rule',
      'monitor', 'monitor:live',
      'inventory', 'inventory:pesticide',
      'trace', 'trace:batch', 'trace:lab'
    ]
  },
  {
    id: 'r3',
    name: '技术员',
    description: '负责设备维护与故障处理',
    fixed: false,
    perms: [
      'device', 'device:list', 'device:detail', 'device:control',
      'analysis', 'analysis:trend',
      'alert', 'alert:list',
      'monitor', 'monitor:live'
    ]
  },
  {
    id: 'r4',
    name: '普通农户',
    description: '查看农事任务与基础数据',
    fixed: false,
    perms: ['dashboard', 'dashboard:overview', 'farm', 'farm:task', 'farm:record']
  },
  {
    id: 'r5',
    name: '监管人员',
    description: '只读查阅农药台账、采收批次与农残检测报告，不可修改与导出',
    fixed: false,
    perms: ['inventory', 'inventory:pesticide', 'trace', 'trace:batch', 'trace:lab']
  }
])

/* ========== 2.1 角色成员数（单源统计，口径与用户管理页一致） ========== */
/** 与用户管理页共享的用户数据（src/mock/userData.js），ref 包装后对 splice/push 变更保持响应式 */
const userRef = ref(mockUsers)

/** 统计某角色的用户数：直接按共享用户数据的 roles 字段过滤统计 */
const getRoleUserCount = (roleName) =>
  userRef.value.filter((user) => user.roles.includes(roleName)).length

/* ========== 3. 角色选中与权限回显 ========== */
/** 当前选中的角色 id */
const currentRoleId = ref('r1')

/** 权限树引用与已选节点 */
const treeRef = ref(null)
const checkedKeys = ref([])

/** 已勾选权限节点数（响应式统计：勾选/回显时通过 syncCheckedCount 同步） */
const checkedCount = ref(0)

/** 同步已勾选数量（el-tree 勾选事件与程序化回显统一走这里） */
const syncCheckedCount = () => {
  checkedCount.value = treeRef.value?.getCheckedKeys()?.length || 0
}

/** 当前角色 */
const currentRole = computed(
  () => roleList.value.find((role) => role.id === currentRoleId.value) || roleList.value[0]
)

/**
 * 回显权限：
 * 只回显叶子节点，父节点由 el-tree 自动计算半选/全选
 */
const applyRolePerms = async (role) => {
  const leafIds = new Set()
  const collect = (nodes) => {
    nodes.forEach((node) => {
      if (node.children?.length) collect(node.children)
      else leafIds.add(node.id)
    })
  }
  collect(menuTree)

  checkedKeys.value = role.perms.filter((id) => leafIds.has(id))

  await nextTick()
  treeRef.value?.setCheckedKeys(checkedKeys.value)
  syncCheckedCount()
}

// 切换角色时重新回显权限
watch(currentRoleId, () => applyRolePerms(currentRole.value), { immediate: true })

/* ========== 4. 权限保存 ========== */
const saving = ref(false)

/** 保存权限配置：模拟接口请求 */
const handleSavePerms = () => {
  const checked = treeRef.value?.getCheckedKeys() || []
  const halfChecked = treeRef.value?.getHalfCheckedKeys() || []
  const allPerms = [...checked, ...halfChecked]

  if (!allPerms.length) {
    ElMessage.warning('请至少勾选一个权限节点')
    return
  }

  saving.value = true
  setTimeout(() => {
    const target = roleList.value.find((role) => role.id === currentRoleId.value)
    if (target) target.perms = allPerms

    saving.value = false
    ElMessage.success(`「${currentRole.value.name}」权限配置已保存`)
  }, 800)
}

/* ========== 5. 角色增删改（本地模拟） ========== */
const dialogVisible = ref(false)
const dialogMode = ref('add')
const editingRoleId = ref('')

const formRef = ref(null)
const roleForm = ref({ name: '', description: '' })

const roleRules = {
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
}

const openRoleDialog = (mode, role) => {
  dialogMode.value = mode
  dialogVisible.value = true
  formRef.value?.clearValidate()

  if (role) {
    editingRoleId.value = role.id
    roleForm.value = { name: role.name, description: role.description }
  } else {
    editingRoleId.value = ''
    roleForm.value = { name: '', description: '' }
  }
}

/** 保存角色：新增/编辑（含角色名唯一性查重与防双击） */
const roleSaving = ref(false)
const handleSaveRole = () => {
  if (roleSaving.value) return
  formRef.value?.validate((valid) => {
    if (!valid) return

    // 角色名唯一性：新增全量比对，编辑时排除自身
    const dup = roleList.value.some(
      (r) => r.name === roleForm.value.name && r.id !== editingRoleId.value
    )
    if (dup) {
      ElMessage.error('角色名称已存在')
      return
    }

    roleSaving.value = true
    try {
      if (dialogMode.value === 'add') {
        roleList.value.push({
          id: `r${Date.now()}`,
          name: roleForm.value.name,
          description: roleForm.value.description,
          fixed: false,
          perms: []
        })
        ElMessage.success('角色创建成功')
      } else {
        const idx = roleList.value.findIndex((role) => role.id === editingRoleId.value)
        if (idx === -1) {
          ElMessage.error('角色不存在，保存失败')
          return
        }
        Object.assign(roleList.value[idx], roleForm.value)
        ElMessage.success('角色已更新')
      }

      dialogVisible.value = false
    } finally {
      roleSaving.value = false
    }
  })
}

const handleDeleteRole = (role) => {
  if (role.fixed) {
    ElMessage.warning('该角色不可删除')
    return
  }
  ElMessageBox.confirm(`确定删除角色「${role.name}」吗？删除后不可恢复。`, '删除确认', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      roleList.value = roleList.value.filter((r) => r.id !== role.id)
      if (currentRoleId.value === role.id) {
        currentRoleId.value = roleList.value[0]?.id || ''
      }
      ElMessage.success('角色已删除')
    })
    .catch(() => {})
}
</script>

<template>
  <div class="role-page">
    <!-- ==================== 左侧：角色列表（40%） ==================== -->
    <section class="role-panel">
      <div class="panel-head">
        <h3 class="panel-title">角色列表</h3>
        <el-button class="add-role-btn" :icon="Plus" @click="openRoleDialog('add')">
          新增角色
        </el-button>
      </div>

      <ul class="role-list">
        <li
          v-for="role in roleList"
          :key="role.id"
          class="role-item"
          :class="{ 'is-active': currentRoleId === role.id }"
          @click="currentRoleId = role.id"
        >
          <div class="role-main">
            <div class="role-title-row">
              <span class="role-name">{{ role.name }}</span>
              <span class="role-count">{{ getRoleUserCount(role.name) }} 人</span>
            </div>
            <p class="role-desc">{{ role.description }}</p>
          </div>

          <div class="role-actions" @click.stop>
            <el-button link class="role-action-btn" @click="openRoleDialog('edit', role)">
              <el-icon :size="14"><Edit /></el-icon>
            </el-button>
            <el-button link class="role-action-btn role-action-btn--danger" @click="handleDeleteRole(role)">
              <el-icon :size="14"><Delete /></el-icon>
            </el-button>
          </div>
        </li>
      </ul>
    </section>

    <!-- ==================== 右侧：权限分配（60%） ==================== -->
    <section class="perm-panel">
      <div class="panel-head">
        <div>
          <h3 class="panel-title">权限分配</h3>
          <p class="panel-subtitle">当前角色：{{ currentRole?.name }}</p>
        </div>
        <span class="perm-count">
          已选 {{ checkedCount }} 项
        </span>
      </div>

      <!-- 权限树 -->
      <div class="tree-box">
        <el-tree
          ref="treeRef"
          class="perm-tree"
          :data="menuTree"
          node-key="id"
          show-checkbox
          default-expand-all
          :props="{ label: 'label', children: 'children' }"
          :expand-on-click-node="false"
          @check="syncCheckedCount"
        />
      </div>

      <!-- 保存按钮 -->
      <div class="perm-footer">
        <el-button class="reset-btn" @click="applyRolePerms(currentRole)">重置</el-button>
        <el-button
          class="save-btn"
          type="primary"
          :icon="Check"
          :loading="saving"
          @click="handleSavePerms"
        >
          保存权限配置
        </el-button>
      </div>
    </section>

    <!-- ==================== 新增 / 编辑角色弹窗 ==================== -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'add' ? '新增角色' : '编辑角色'"
      width="440px"
      class="role-dialog"
      destroy-on-close
    >
      <el-form ref="formRef" :model="roleForm" :rules="roleRules" label-position="top" class="dialog-form">
        <el-form-item label="角色名称" prop="name">
          <el-input v-model="roleForm.name" placeholder="请输入角色名称" />
        </el-form-item>

        <el-form-item label="角色描述" prop="description">
          <el-input
            v-model="roleForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入角色描述"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button class="cancel-btn" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="roleSaving" @click="handleSaveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器：左右分栏 ========== */
.role-page {
  display: flex;
  gap: 20px;
  padding: 24px;
  background-color: #f5f5f7;
}

/* 通用白卡 */
.role-panel,
.perm-panel {
  padding: 22px;
  background-color: #ffffff;
  border: none;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

/* ========== 左侧角色列表（40%） ========== */
.role-panel {
  flex: 0 0 40%;
  display: flex;
  flex-direction: column;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.panel-title {
  font-size: 16px;
  font-weight: 600;
  color: #111827;
}

.panel-subtitle {
  margin-top: 5px;
  font-size: 12px;
  color: #9ca3af;
}

/* 黑色小胶囊按钮 */
.add-role-btn {
  --el-button-text-color: #ffffff;
  --el-button-bg-color: #111827;
  --el-button-border-color: #111827;
  --el-button-hover-text-color: #ffffff;
  --el-button-hover-bg-color: #000000;
  --el-button-hover-border-color: #000000;

  padding: 8px 18px;
  border-radius: 18px;
  font-size: 13px;
}

.role-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.role-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s;

  &:hover {
    background-color: #f8fafc;
  }

  /* 选中态：浅绿底 + 左侧绿边 */
  &.is-active {
    background-color: #ecfdf5;
    border-left: 3px solid #10b981;

    .role-name {
      color: #10b981;
      font-weight: 600;
    }
  }
}

.role-main {
  flex: 1;
  min-width: 0;
}

.role-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.role-name {
  font-size: 14px;
  font-weight: 500;
  color: #111827;
}

.role-count {
  flex-shrink: 0;
  padding: 1px 8px;
  border-radius: 10px;
  background-color: #f3f4f6;
  font-size: 11px;
  color: #9ca3af;
}

.role-desc {
  margin-top: 5px;
  font-size: 12px;
  color: #9ca3af;
}

.role-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.role-action-btn {
  padding: 4px;
  border-radius: 6px;
  color: #9ca3af;

  &:hover {
    background-color: #ffffff;
    color: #10b981;
  }

  &--danger:hover {
    color: #ef4444;
  }
}

/* ========== 右侧权限分配（60%） ========== */
.perm-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.perm-count {
  padding: 4px 12px;
  border-radius: 14px;
  background-color: #ecfdf5;
  font-size: 12px;
  color: #10b981;
}

.tree-box {
  flex: 1;
  overflow: auto;
  max-height: calc(100vh - 320px);
  padding: 16px;
  border-radius: 12px;
  background-color: #fafbfb;
}

/* 权限树样式 */
.perm-tree {
  background-color: transparent;

  :deep(.el-tree-node__content) {
    height: 36px;
    border-radius: 8px;
  }

  :deep(.el-tree-node__content:hover) {
    background-color: #f0fdf4;
  }

  :deep(.el-tree__empty-text) {
    color: #9ca3af;
  }

  :deep(.el-checkbox__inner) {
    border-color: #d1d5db;
  }

  :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
    background-color: #10b981;
    border-color: #10b981;
  }

  :deep(.el-checkbox__input.is-indeterminate .el-checkbox__inner) {
    background-color: #ecfdf5;
    border-color: #10b981;
  }
}

/* 底部操作区 */
.perm-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 18px;
  margin-top: 18px;
  border-top: 1px solid #f1f5f9;
}

.reset-btn {
  border: none;
  border-radius: 20px;
  background-color: #f5f5f6;
  color: #4b5563;

  &:hover {
    background-color: #eef1f2;
  }
}

/* 绿色主按钮 */
.save-btn {
  --el-button-bg-color: #10b981;
  --el-button-border-color: #10b981;
  --el-button-text-color: #ffffff;
  --el-button-hover-bg-color: #059669;
  --el-button-hover-border-color: #059669;
  --el-button-hover-text-color: #ffffff;
  --el-button-active-bg-color: #047857;
  --el-button-active-border-color: #047857;

  padding: 10px 24px;
  border-radius: 20px;
  font-weight: 500;
}

/* ========== 弹窗 ========== */
.role-dialog {
  border-radius: 20px;

  :deep(.el-dialog__header) {
    padding-bottom: 8px;
    font-weight: 600;
  }

  .dialog-form {
    :deep(.el-input__wrapper),
    :deep(.el-textarea__inner) {
      padding: 6px 14px;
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

  .cancel-btn {
    border: none;
    border-radius: 8px;
    background-color: #f5f5f6;
    color: #4b5563;
  }
}

/* ========== 响应式 ========== */
@media (max-width: 960px) {
  .role-page {
    flex-direction: column;
  }

  .role-panel {
    flex: none;
    width: 100%;
  }
}
</style>
