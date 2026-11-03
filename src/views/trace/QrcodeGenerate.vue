<!--
 页面：溯源码生成中心
 路由：/trace/qrcode
 模块：质量溯源（成员B）
-->
<template>
  <div class="page">
    <el-card shadow="never" class="gen-bar">
      <el-form :inline="true">
        <el-form-item label="选择批次">
          <el-select v-model="batchNo" style="width: 220px">
            <el-option v-for="b in batches" :key="b" :label="b" :value="b" />
          </el-select>
        </el-form-item>
        <el-form-item label="生成数量">
          <el-input-number v-model="count" :min="1" :max="200" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="generate">批量生成溯源码</el-button>
          <el-button @click="downloadAll">打包下载</el-button>
          <el-button @click="printAll">打印</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <span>溯源码（一物一码）</span>
      </template>
      <el-empty v-if="!codes.length" description="请选择批次并生成溯源码" />
      <div v-else class="qr-list">
        <div v-for="c in codes" :key="c" class="qr-item">
          <div class="qr-grid">
            <template v-for="(row, ri) in qrMatrix(c)" :key="ri">
              <span v-for="(cell, ci) in row" :key="ci" class="qr-cell" :class="{ on: cell }"></span>
            </template>
          </div>
          <div class="qr-code">{{ c }}</div>
          <el-button size="small" link type="primary" @click="downloadOne(c)">下载</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'

const batches = ['PC-20260505-001', 'PC-20260520-002', 'PC-20260601-003', 'PC-20260515-004']
const batchNo = ref('')
const count = ref(10)
const codes = ref([])

const generate = () => {
  if (!batchNo.value) {
    ElMessage.warning('请先选择批次')
    return
  }
  codes.value = Array.from({ length: count.value }, (_, i) => {
    const seq = String(i + 1).padStart(4, '0')
    return `${batchNo.value}-${seq}`
  })
  ElMessage.success(`已生成 ${count.value} 个溯源码`)
}

// 根据溯源码生成一个 7x7 伪二维码图案（展示用占位）
const qrMatrix = code => {
  const m = []
  for (let y = 0; y < 7; y++) {
    const row = []
    for (let x = 0; x < 7; x++) {
      const finder = (x < 2 && y < 2) || (x > 4 && y < 2) || (x < 2 && y > 4)
      const val = finder || ((code.charCodeAt(y % code.length) + x * 13 + y * 7) % 3) < 1
      row.push(val ? 1 : 0)
    }
    m.push(row)
  }
  return m
}

const downloadAll = () => ElMessage.info('已打包下载全部溯源码（ZIP）')
const printAll = () => ElMessage.info('已发送到打印队列')
const downloadOne = c => ElMessage.info('下载溯源码：' + c)
</script>

<style scoped>
.gen-bar { margin-bottom: 16px; }
.qr-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 16px; }
.qr-item { border: 1px solid #ebeef5; border-radius: 8px; padding: 16px; text-align: center; background: #fff; }
.qr-grid { display: grid; grid-template-columns: repeat(7, 9px); gap: 1px; justify-content: center; margin-bottom: 8px; }
.qr-cell { width: 9px; height: 9px; background: #fff; }
.qr-cell.on { background: #303133; }
.qr-code { font-size: 12px; color: #606266; margin-bottom: 4px; word-break: break-all; }
</style>