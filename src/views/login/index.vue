<script setup>
/**
 * 登录页 —— 左右分栏极简现代风格
 *
 * 结构：
 * - 左侧 60%：品牌展示区（线框风农业 SVG 插画 + 主副标题）
 * - 右侧 40%：登录表单卡片（纯白、24px 圆角、柔和阴影）
 *
 * 交互：
 * 1. 使用 Element Plus 表单规则做非空校验；
 * 2. 点击登录后模拟登录延迟，校验四类角色演示账号并写入角色登录态；
 * 3. 成功后按角色跳转各自专属首页（超管→工作台 / 主管→主管首页 / 农户→农户首页 / 监管人员→农药台账）；
 * 4. 「记住用户名」仅将用户名持久化到 localStorage，任何情况下不存储密码；
 *    登录请求进行中（loading）直接忽略重复提交，防止双击 / 回车连击。
 */
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

/** 表单实例：用于触发校验 */
const formRef = ref(null)
/** 登录按钮 Loading 状态 */
const loading = ref(false)
/** 登录失败原因（页面内持久提示，避免 toast 消失后无反馈） */
const loginError = ref('')

/** 表单数据 */
const form = reactive({
  username: '',
  password: '',
  remember: false
})

/** 「记住用户名」localStorage 键名：仅存用户名，任何情况下不存密码 */
const REMEMBER_KEY = 'rememberedUsername'

// 回填已记住的用户名，勾选态同步恢复
onMounted(() => {
  const remembered = localStorage.getItem(REMEMBER_KEY)
  if (remembered) {
    form.username = remembered
    form.remember = true
  }
})

/** 校验规则：非空 + 用户名/密码长度实时校验（与个人中心重置密码同一口径） */
const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { max: 15, message: '用户名长度不能超过15字符', trigger: ['change', 'blur'] },
    { pattern: /^[^\s]+$/, message: '用户名不能包含空格', trigger: ['change', 'blur'] }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度必须超过6位', trigger: ['change', 'blur'] }
  ]
}

/**
 * 四类角色演示账号（RBAC 权限测试用）：
 * 点击卡片自动填充账号密码，登录后分别进入各自的专属首页与菜单体系。
 * 安全审计修复项 #5：仅开发环境保留，生产构建中为空数组、面板不渲染，
 * 避免明文口令随构建产物对外暴露。
 */
const demoAccounts = import.meta.env.DEV
  ? [
      { role: '超级管理员', username: 'admin', password: 'admin123', scope: '全部园区 · 全量权限' },
      { role: '园区主管', username: 'zy', password: 'manager123', scope: '示范一号园区 · 无系统管理' },
      { role: '普通农户', username: 'zhangsan', password: 'farmer123', scope: '仅本人地块 · 执行层' },
      { role: '监管人员', username: 'jianguan', password: 'regulator123', scope: '本园区台账 · 只读' }
    ]
  : []

/** 填充演示账号（不自动登录，仍需点击登录按钮） */
const fillAccount = (acc) => {
  form.username = acc.username
  form.password = acc.password
}

/**
 * 登录处理
 * 1. 校验表单；
 * 2. 调用用户仓库的 login（校验账号密码并写入角色）；
 * 3. 成功后按角色跳转对应专属首页（超管→工作台，主管→主管首页，农户→农户首页）。
 */
const handleLogin = async () => {
  // loading 期间直接忽略重复提交，防止双击 / 回车连击触发多次登录
  if (loading.value) return

  if (!formRef.value) return

  // 每次提交先清空上一次的错误提示
  loginError.value = ''

  // validate 校验失败会 reject，这里统一转为布尔值
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    loginError.value = '请检查用户名与密码（用户名不能超过15位，密码长度必须超过6位）'
    return
  }

  loading.value = true
  try {
    await userStore.login(form.username, form.password)

    // 「记住用户名」：勾选时仅保存用户名，取消勾选则清除旧记录（绝不保存密码）
    if (form.remember) {
      localStorage.setItem(REMEMBER_KEY, form.username)
    } else {
      localStorage.removeItem(REMEMBER_KEY)
    }

    ElMessage.success('登录成功，欢迎回来')
    // 按角色落地到差异化首页
    router.push(userStore.homePath)
  } catch (error) {
    // toast + 页面内提示双通道，保证失败原因一定可见
    loginError.value = error.message || '登录失败，请稍后重试'
    ElMessage.error(loginError.value)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <!-- ==================== 左侧：品牌展示区 ==================== -->
    <section class="brand-side">
      <!-- 线框风农业插画：大棚 + 绿叶 + 数据节点 -->
      <svg
        class="brand-illustration"
        viewBox="0 0 420 260"
        xmlns="http://www.w3.org/2000/svg"
      >
        <!-- 微弱的绿色光晕 -->
        <circle cx="210" cy="140" r="130" fill="#10B981" opacity="0.05" />
        <circle cx="210" cy="140" r="92" fill="#34D399" opacity="0.06" />

        <!-- 地面基准线 -->
        <line x1="70" y1="212" x2="350" y2="212" stroke="#D1D5DB" stroke-width="1.5" />

        <!-- 大棚主体轮廓 -->
        <path d="M100 212V132a110 110 0 0 1 220 0v80" stroke="#10B981" stroke-width="2" />
        <!-- 拱顶骨架 -->
        <path d="M210 22v110" stroke="#34D399" stroke-width="1.2" stroke-dasharray="4 6" />
        <path d="M145 50l32 82M275 50l-32 82" stroke="#34D399" stroke-width="1.2" opacity="0.6" />
        <!-- 玻璃分格 -->
        <path d="M100 132h220" stroke="#E5E7EB" stroke-width="1.2" />
        <path d="M166 110v102M254 110v102" stroke="#E5E7EB" stroke-width="1.2" />

        <!-- 棚门 -->
        <rect x="192" y="168" width="36" height="44" rx="3" stroke="#10B981" stroke-width="1.5" />

        <!-- 棚内绿叶 -->
        <path d="M210 212V154" stroke="#10B981" stroke-width="2" />
        <path
          d="M210 188c-15-2-24-12-24-25 15 2 24 12 24 25Z"
          fill="#DCFCE7"
          stroke="#34D399"
          stroke-width="1.2"
        />
        <path
          d="M210 176c15-2 24-12 24-25-15 2-24 12-24 25Z"
          fill="#DCFCE7"
          stroke="#34D399"
          stroke-width="1.2"
        />

        <!-- 右侧数据节点：体现"数据驱动" -->
        <path
          d="M318 92l26-20 28 12 32-26"
          stroke="#CBD5E1"
          stroke-width="1.5"
          stroke-dasharray="5 5"
        />
        <circle cx="318" cy="92" r="4" fill="#10B981" />
        <circle cx="344" cy="72" r="4" fill="#34D399" />
        <circle cx="372" cy="84" r="4" fill="#10B981" />
        <circle cx="404" cy="58" r="4" fill="#A7F3D0" />

        <!-- 左侧环境点缀 -->
        <circle cx="86" cy="104" r="3" fill="#A7F3D0" />
        <circle cx="70" cy="140" r="2.5" fill="#D1D5DB" />
        <path d="M92 170c8-6 18-6 26 0" stroke="#A7F3D0" stroke-width="1.5" />
      </svg>

      <!-- 主副标题 -->
      <h1 class="brand-title">智慧农业综合管理平台</h1>
      <p class="brand-subtitle">数据驱动农业 · 精准管理高效生产</p>
    </section>

    <!-- ==================== 右侧：登录表单卡片 ==================== -->
    <section class="form-side">
      <div class="login-card">
        <!-- 顶部圆形图标 -->
        <div class="card-icon">
          <el-icon :size="24"><User /></el-icon>
        </div>

        <h2 class="card-title">欢迎回来</h2>
        <p class="card-subtitle">请登录您的系统账号</p>

        <!-- 登录表单 -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          class="login-form"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入用户名"
              :prefix-icon="User"
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <!-- 记住用户名 / 忘记密码 -->
          <div class="options-row">
            <el-checkbox v-model="form.remember">记住用户名</el-checkbox>
            <el-button link class="forget-link" @click="ElMessage.info('请联系系统管理员重置密码')">忘记密码？</el-button>
          </div>

          <!-- 登录失败提示：页面内持久展示，不依赖 toast 消失时机 -->
          <el-alert
            v-if="loginError"
            class="login-error"
            :title="loginError"
            type="error"
            :closable="false"
            show-icon
          />

          <el-button
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form>

        <!-- 四类角色演示账号：点击卡片自动填充，用于验证各角色的差异化首页与菜单（仅开发环境展示） -->
        <div v-if="demoAccounts.length" class="demo-accounts">
          <p class="demo-title">角色演示账号 · 点击填充</p>
          <div
            v-for="acc in demoAccounts"
            :key="acc.username"
            class="demo-item"
            @click="fillAccount(acc)"
          >
            <span class="demo-role">{{ acc.role }}</span>
            <span class="demo-scope">{{ acc.scope }}</span>
            <span class="demo-cred">{{ acc.username }} / {{ acc.password }}</span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 整体：全屏两栏 ========== */
.login-page {
  display: flex;
  width: 100%;
  height: 100vh;
  overflow: hidden; /* 禁止滚动条 */
  background-color: #f5f5f7;
}

/* ========== 左侧品牌区（60%） ========== */
.brand-side {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 60%;
  padding: 40px;
  text-align: center;
  /* 微弱农业绿光晕 */
  background: radial-gradient(
      circle at 50% 42%,
      rgba(16, 185, 129, 0.08) 0%,
      rgba(52, 211, 153, 0.04) 35%,
      rgba(245, 245, 247, 0) 65%
    ),
    #f5f5f7;

  .brand-illustration {
    width: 420px;
    max-width: 80%;
    margin-bottom: 36px;
  }

  .brand-title {
    margin-bottom: 12px;
    font-size: 32px;
    font-weight: 700;
    color: #1f2937;
    letter-spacing: 1px;
  }

  .brand-subtitle {
    font-size: 14px;
    color: #9ca3af;
    letter-spacing: 2px;
  }
}

/* ========== 右侧表单区（40%） ========== */
.form-side {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40%;
  padding: 24px;
}

/* ========== 登录卡片 ========== */
.login-card {
  width: 400px;
  padding: 40px;
  background-color: #ffffff;
  border: none;
  border-radius: 24px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.05);

  /* 顶部圆形图标 */
  .card-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    height: 56px;
    margin: 0 auto 20px;
    border-radius: 50%;
    background-color: #ecfdf5;
    color: #10b981;
  }

  .card-title {
    margin-bottom: 8px;
    font-size: 22px;
    font-weight: 600;
    color: #1f2937;
    text-align: center;
  }

  .card-subtitle {
    margin-bottom: 28px;
    font-size: 13px;
    color: #9ca3af;
    text-align: center;
  }
}

/* ========== 表单：无边框、浅灰底、48px 高度 ========== */
.login-form {
  :deep(.el-form-item) {
    margin-bottom: 18px;
  }

  :deep(.el-input__wrapper) {
    height: 48px;
    padding: 0 14px;
    background-color: #f8fafc;
    border: none;
    border-radius: 8px;
    box-shadow: none; /* 去掉 Element Plus 默认描边 */

    &.is-focus {
      box-shadow: 0 0 0 1px #34d399 inset; /* 聚焦时只有一圈极细绿线 */
    }
  }

  :deep(.el-input__inner) {
    height: 48px;
    color: #1f2937;
    font-size: 14px;

    &::placeholder {
      color: #9ca3af;
    }
  }

  /* 记住用户名 / 忘记密码 */
  .login-error {
    margin-bottom: 12px;
  }

  .options-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 4px 0 26px;

    :deep(.el-checkbox__label) {
      font-size: 13px;
      color: #4b5563;
    }

    .forget-link {
      padding: 0;
      font-size: 13px;
      color: #9ca3af;

      &:hover {
        color: #10b981;
      }
    }
  }

  /* 登录按钮：浅绿到深绿渐变 */
  .login-btn {
    width: 100%;
    height: 48px;
    border: none;
    border-radius: 8px;
    background: linear-gradient(135deg, #34d399, #10b981);
    color: #ffffff;
    font-size: 15px;
    font-weight: 700;
    letter-spacing: 2px;
    transition: opacity 0.2s, transform 0.2s;

    &:hover,
    &:focus {
      background: linear-gradient(135deg, #34d399, #10b981);
      color: #ffffff;
      opacity: 0.92;
    }

    &:active {
      transform: translateY(1px);
    }
  }
}

/* ========== 四类角色演示账号区 ========== */
.demo-accounts {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed #e5e7eb;

  .demo-title {
    margin: 0 0 10px;
    font-size: 12px;
    color: #9ca3af;
    text-align: center;
    letter-spacing: 1px;
  }

  .demo-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 7px 10px;
    margin-bottom: 6px;
    border: 1px solid #f0f0f2;
    border-radius: 8px;
    background: #fafafa;
    cursor: pointer;
    transition: border-color 0.2s, background-color 0.2s;

    &:hover {
      border-color: #a7f3d0;
      background: #f0fdf4;
    }

    .demo-role {
      flex-shrink: 0;
      font-size: 12px;
      font-weight: 600;
      color: #10b981;
    }

    .demo-scope {
      flex: 1;
      min-width: 0;
      font-size: 12px;
      color: #6b7280;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .demo-cred {
      flex-shrink: 0;
      font-size: 12px;
      color: #9ca3af;
      font-family: Consolas, monospace;
    }
  }
}
</style>
