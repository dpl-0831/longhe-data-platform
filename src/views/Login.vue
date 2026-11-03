<template>
  <div class="login-wrap">
    <el-card class="login-card" shadow="always">
      <div class="login-title">智慧农业综合管理平台</div>
      <div class="login-sub">第5组 · 前端演示</div>
      <el-form :model="form" label-position="top" @keyup.enter="handleLogin">
        <el-form-item label="账号">
          <el-input v-model="form.username" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="图形验证码">
          <div class="code-row">
            <el-input v-model="form.code" placeholder="验证码" />
            <div class="code-box" @click="genCode">{{ code }}</div>
          </div>
        </el-form-item>
        <el-checkbox v-model="form.remember">记住账号</el-checkbox>
        <el-button type="primary" class="login-btn" @click="handleLogin" :loading="loading">登 录</el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
const form = reactive({ username: 'admin', password: '123456', code: '', remember: true })
const loading = ref(false)
const code = ref('')

const genCode = () => {
  code.value = String(Math.floor(Math.random() * 9000) + 1000)
}
genCode()

const handleLogin = () => {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  if (form.code !== code.value) {
    ElMessage.error('验证码错误')
    genCode()
    return
  }
  loading.value = true
  setTimeout(() => {
    loading.value = false
    ElMessage.success('登录成功')
    router.push('/dashboard')
  }, 400)
}
</script>

<style scoped>
.login-wrap { height: 100vh; display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #1f3c88, #2f8f5b); }
.login-card { width: 400px; padding: 8px 12px; }
.login-title { text-align: center; font-size: 20px; font-weight: 700; }
.login-sub { text-align: center; color: #909399; font-size: 13px; margin: 6px 0 20px; }
.code-row { display: flex; gap: 10px; width: 100%; }
.code-box { width: 110px; height: 32px; line-height: 32px; text-align: center; background: #f0f2f5;
  border: 1px solid #dcdfe6; border-radius: 4px; letter-spacing: 3px; font-weight: 700; cursor: pointer; }
.login-btn { width: 100%; margin-top: 12px; }
</style>