<script setup>
/**
 * 个人中心（src/views/profile/index.vue）
 *
 * 页面结构：
 * 1. 左侧：头像卡片（头像 + 姓名 + 角色 + 基本信息摘要）；
 * 2. 右侧：el-tabs 切换「基本资料」与「重置密码」两个表单。
 */
import { onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UserFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

/* ========== 1. 用户基础信息 ========== */
/** Tabs 当前激活项：base 基本资料 / password 重置密码 */
const activeTab = ref('base')

/** 基础信息优先取 user store（登录态载荷），store 缺省时回退为演示默认值 */
const storeInfo = userStore.userInfo

const profile = reactive({
  name: storeInfo?.nickname || '系统管理员',
  username: storeInfo?.username || 'admin',
  phone: storeInfo?.phone || '13800138000',
  email: storeInfo?.email || 'admin@agrismart.cn',
  role: userStore.roleName || '超级管理员',
  dept: '智慧农业事业部',
  intro: storeInfo?.intro || '负责园区设备接入、告警处理与系统运维。',
  avatar: storeInfo?.avatar || ''
})

/** 最近登录时间（只读展示） */
const lastLogin = '2026-11-02 09:12:45'

/* ========== 2. 基本资料表单 ========== */
const baseFormRef = ref(null)
const baseForm = reactive({
  name: profile.name,
  phone: profile.phone,
  email: profile.email,
  dept: profile.dept,
  intro: profile.intro
})

const baseRules = {
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { pattern: /^[^\s]+$/, message: '姓名不能包含空格', trigger: ['change', 'blur'] }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: ['change', 'blur'] },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确（11 位，1 开头）', trigger: ['change', 'blur'] }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: ['change', 'blur'] },
    { pattern: /^[\w.%+-]+@[\w-]+(\.[\w-]+)+$/, message: '邮箱格式不正确（如 admin@agrismart.cn）', trigger: ['change', 'blur'] }
  ]
}

/** 保存基本资料（模拟接口请求） */
const handleSaveBase = () => {
  baseFormRef.value?.validate((valid) => {
    if (!valid) return

    Object.assign(profile, baseForm)
    // 写回 user store：姓名映射为昵称（顶栏展示字段），手机号 / 邮箱 / 简介
    // 同步写入仓库并持久化，顶栏昵称与刷新后的资料自动保持一致
    userStore.updateProfile({
      nickname: baseForm.name,
      phone: baseForm.phone,
      email: baseForm.email,
      intro: baseForm.intro
    })
    ElMessage.success('基本资料已保存')
  })
}

/* ========== 3. 重置密码表单 ========== */
const pwdFormRef = ref(null)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

/** 自定义校验：确认密码必须与新密码一致 */
const validateConfirm = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    // 密码长度实时校验：change 随输入即时校验、blur 失焦兜底、提交时 validate() 统一再校验
    { min: 6, message: '密码长度必须超过6位', trigger: ['change', 'blur'] }
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: ['change', 'blur'] }]
}

/** 提交中状态：防止双击重复提交 */
const pwdSaving = ref(false)

/** 模拟请求与跳转登录的定时器（组件卸载时必须清理） */
let pwdTimer = null
let logoutTimer = null

/** 重置密码（模拟接口请求） */
const handleChangePwd = () => {
  pwdFormRef.value?.validate((valid) => {
    if (!valid) return

    // 安全审计修复项 #7：提交前必须校验原密码，不匹配直接拒绝（真实接入后由服务端再次强校验）
    if (!userStore.verifyPassword(userStore.userInfo?.username, pwdForm.oldPassword)) {
      ElMessage.error('原密码错误，修改失败')
      return
    }

    pwdSaving.value = true
    pwdTimer = setTimeout(() => {
      pwdSaving.value = false
      pwdFormRef.value?.resetFields()
      ElMessage.success('密码修改成功，请重新登录')
      // 稍作停留让用户看到提示，随后真登出：清除会话并刷新页面，路由守卫会引导至登录页
      logoutTimer = setTimeout(() => userStore.logout(), 800)
    }, 600)
  })
}

/* ========== 4. 头像上传（本地预览模拟） ========== */
const avatarInputRef = ref(null)

/** 头像文件大小上限：5MB */
const AVATAR_MAX_SIZE = 5 * 1024 * 1024

/** 触发本地文件选择 */
const triggerUpload = () => {
  avatarInputRef.value?.click()
}

/** 读取文件并预览 */
const handleAvatarChange = (event) => {
  const file = event.target.files?.[0]
  if (!file) return

  // 类型兜底校验（accept 仅过滤文件选择器，拖拽等途径仍需校验）
  if (!file.type.startsWith('image/')) {
    ElMessage.error('仅支持上传图片文件')
    event.target.value = ''
    return
  }

  // 大小校验：超过 5MB 拒绝并清空选中，便于重新选择同一文件
  if (file.size > AVATAR_MAX_SIZE) {
    ElMessage.error('头像文件不能超过 5MB，请重新选择')
    event.target.value = ''
    return
  }

  const reader = new FileReader()
  reader.onload = () => {
    profile.avatar = reader.result
    // 头像同步写回 user store 并持久化，顶栏头像随之更新
    userStore.updateProfile({ avatar: reader.result })
    ElMessage.success('头像已更新')
  }
  reader.readAsDataURL(file)
}

/** 头像加载失败兜底：清空自定义头像，回退为默认图标 */
const handleAvatarError = () => {
  profile.avatar = ''
}

/** 组件卸载时清理密码提交相关定时器，避免卸载后仍触发登出跳转 */
onUnmounted(() => {
  clearTimeout(pwdTimer)
  clearTimeout(logoutTimer)
  pwdTimer = null
  logoutTimer = null
})
</script>

<template>
  <div class="profile-page">
    <!-- ==================== 左侧：头像卡片 ==================== -->
    <div class="avatar-card">
      <div class="avatar-wrap">
        <!-- 有自定义头像则显示图片，否则显示默认图标 -->
        <img
          v-if="profile.avatar"
          class="avatar-img"
          :src="profile.avatar"
          alt="头像"
          @error="handleAvatarError"
        />
        <el-icon v-else class="avatar-icon" :size="40"><UserFilled /></el-icon>
      </div>

      <input
        ref="avatarInputRef"
        type="file"
        accept="image/*"
        class="hidden-input"
        @change="handleAvatarChange"
      />

      <h3 class="avatar-name">{{ profile.name }}</h3>
      <p class="avatar-role">{{ profile.role }}</p>

      <!-- 头像上传按钮 -->
      <el-button class="upload-btn" @click="triggerUpload">更换头像</el-button>

      <!-- 信息摘要 -->
      <ul class="summary-list">
        <li class="summary-item">
          <span class="summary-label">用户名</span>
          <span class="summary-value">{{ profile.username }}</span>
        </li>
        <li class="summary-item">
          <span class="summary-label">所属部门</span>
          <span class="summary-value">{{ profile.dept }}</span>
        </li>
        <li class="summary-item">
          <span class="summary-label">最近登录</span>
          <span class="summary-value">{{ lastLogin }}</span>
        </li>
      </ul>
    </div>

    <!-- ==================== 右侧：表单卡片（Tabs 切换） ==================== -->
    <div class="form-card">
      <el-tabs v-model="activeTab" class="profile-tabs">
        <!-- ---------- Tab 1：基本资料 ---------- -->
        <el-tab-pane label="基本资料" name="base">
          <el-form
            ref="baseFormRef"
            :model="baseForm"
            :rules="baseRules"
            label-width="80px"
            class="profile-form"
          >
            <el-form-item label="姓名" prop="name">
              <el-input v-model="baseForm.name" placeholder="请输入姓名" />
            </el-form-item>

            <el-form-item label="用户名">
              <!-- 用户名不可修改 -->
              <el-input v-model="profile.username" disabled />
            </el-form-item>

            <el-form-item label="手机号" prop="phone">
              <el-input v-model="baseForm.phone" placeholder="请输入手机号" />
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
              <el-input v-model="baseForm.email" placeholder="请输入邮箱" />
            </el-form-item>

            <el-form-item label="所属部门">
              <el-input v-model="baseForm.dept" placeholder="请输入所属部门" />
            </el-form-item>

            <el-form-item label="个人简介">
              <el-input
                v-model="baseForm.intro"
                type="textarea"
                :rows="4"
                placeholder="请输入个人简介"
              />
            </el-form-item>

            <el-form-item>
              <el-button class="primary-btn" @click="handleSaveBase">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- ---------- Tab 2：重置密码 ---------- -->
        <el-tab-pane label="重置密码" name="password">
          <el-form
            ref="pwdFormRef"
            :model="pwdForm"
            :rules="pwdRules"
            label-width="80px"
            class="profile-form"
          >
            <el-form-item label="原密码" prop="oldPassword">
              <el-input
                v-model="pwdForm.oldPassword"
                type="password"
                placeholder="请输入原密码"
                show-password
              />
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="pwdForm.newPassword"
                type="password"
                placeholder="请输入新密码（不少于 6 位）"
                show-password
              />
            </el-form-item>

            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="pwdForm.confirmPassword"
                type="password"
                placeholder="请再次输入新密码"
                show-password
              />
            </el-form-item>

            <el-form-item>
              <el-button class="primary-btn" :loading="pwdSaving" @click="handleChangePwd">
                确认修改
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器：左右分栏 ========== */
.profile-page {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 左侧头像卡片 ========== */
.avatar-card {
  flex-shrink: 0;
  width: 300px;
  padding: 32px 24px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
  text-align: center;
}

.avatar-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96px;
  height: 96px;
  margin: 0 auto 16px;
  overflow: hidden;
  border-radius: 50%;
  background-color: #ecfdf5;
  color: #10b981;
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hidden-input {
  display: none;
}

.avatar-name {
  margin: 0 0 6px;
  font-size: 18px;
  font-weight: 600;
  color: #111827;
}

.avatar-role {
  margin: 0 0 18px;
  font-size: 13px;
  color: #9ca3af;
}

.upload-btn {
  width: 100%;
  margin-bottom: 24px;
  border: none;
  border-radius: 8px;
  background-color: #f5f5f6;
  color: #4b5563;

  &:hover {
    background-color: #ecfdf5;
    color: #10b981;
  }
}

/* 信息摘要 */
.summary-list {
  margin: 0;
  padding: 20px 0 0;
  list-style: none;
  border-top: 1px solid #f1f5f9;
  text-align: left;
}

.summary-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 0;
  font-size: 13px;
}

.summary-label {
  color: #9ca3af;
  white-space: nowrap;
}

.summary-value {
  color: #111827;
  text-align: right;
}

/* ========== 右侧表单卡片 ========== */
.form-card {
  flex: 1;
  min-width: 0;
  padding: 24px 32px 32px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

/* Tabs：选中项用主题绿 */
.profile-tabs {
  :deep(.el-tabs__header) {
    margin-bottom: 24px;
  }

  :deep(.el-tabs__item) {
    color: #6b7280;
    font-size: 14px;

    &.is-active {
      color: #10b981;
      font-weight: 600;
    }
  }

  :deep(.el-tabs__active-bar) {
    background-color: #10b981;
  }
}

/* 表单：浅灰底、无边框输入框 */
.profile-form {
  max-width: 560px;

  :deep(.el-input__wrapper),
  :deep(.el-textarea__inner) {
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

  :deep(.el-input.is-disabled .el-input__wrapper) {
    background-color: #f3f4f6;
    color: #9ca3af;
  }
}

/* 主按钮：主题绿 */
.primary-btn {
  --el-button-bg-color: #10b981;
  --el-button-border-color: #10b981;
  --el-button-text-color: #ffffff;
  --el-button-hover-bg-color: #0d9467;
  --el-button-hover-border-color: #0d9467;
  --el-button-hover-text-color: #ffffff;

  padding: 10px 28px;
  border-radius: 8px;
  font-weight: 600;
}
</style>
