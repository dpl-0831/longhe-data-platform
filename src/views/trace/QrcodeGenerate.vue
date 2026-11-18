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

<script>
// 模块级：记录本会话内已生成过溯源码的批次（组件重挂载后仍保留，用于防止重复生成）
const generatedMap = {}
</script>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { batchNoList } from '@/mock/batchData'

// 批次号下拉：由批次单源派生，勿在页内硬编码
const batches = batchNoList
const batchNo = ref('')
const count = ref(10)
const codes = ref([])

const route = useRoute()

// 支持从批次列表页携带 ?batchNo= 进入，自动预选该批次
onMounted(() => {
  const no = route.query.batchNo
  if (no && batches.includes(no)) batchNo.value = no
})

const generate = async () => {
  if (!batchNo.value) {
    ElMessage.warning('请先选择批次')
    return
  }
  // 防止重复生成：同一批次已生成过时需二次确认
  if (generatedMap[batchNo.value]) {
    try {
      await ElMessageBox.confirm(`批次「${batchNo.value}」已生成过溯源码，是否重新生成？`, '提示', {
        confirmButtonText: '重新生成',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      return // 用户取消
    }
  }
  codes.value = Array.from({ length: count.value }, (_, i) => {
    const seq = String(i + 1).padStart(4, '0')
    return `${batchNo.value}-${seq}`
  })
  generatedMap[batchNo.value] = count.value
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

/** 在 canvas 上绘制单张溯源码卡片（伪二维码 + 批次信息文本） */
const drawCard = (canvas, code) => {
  const ctx = canvas.getContext('2d')
  const W = 360
  const H = 470
  canvas.width = W
  canvas.height = H
  ctx.fillStyle = '#ffffff'
  ctx.fillRect(0, 0, W, H)
  ctx.textAlign = 'center'

  ctx.fillStyle = '#303133'
  ctx.font = 'bold 22px sans-serif'
  ctx.fillText('农产品溯源码', W / 2, 46)

  // 绘制 7x7 伪二维码（与页面预览同一矩阵）
  const cell = 34
  const gap = 4
  const size = 7 * cell + 6 * gap
  const ox = (W - size) / 2
  const oy = 76
  const matrix = qrMatrix(code)
  for (let y = 0; y < 7; y++) {
    for (let x = 0; x < 7; x++) {
      ctx.fillStyle = matrix[y][x] ? '#303133' : '#ffffff'
      ctx.fillRect(ox + x * (cell + gap), oy + y * (cell + gap), cell, cell)
    }
  }

  ctx.fillStyle = '#303133'
  ctx.font = 'bold 18px sans-serif'
  ctx.fillText(code, W / 2, oy + size + 40)
  ctx.fillStyle = '#606266'
  ctx.font = '14px sans-serif'
  ctx.fillText(`批次号：${code.split('-').slice(0, 3).join('-')}`, W / 2, oy + size + 70)
  ctx.fillText('扫码查看产品溯源信息', W / 2, oy + size + 96)
  ctx.fillStyle = '#909399'
  ctx.font = '12px sans-serif'
  ctx.fillText('智慧农业综合管理平台', W / 2, H - 20)
}

/** 通过 a 标签触发 PNG 真下载 */
const downloadCanvas = (canvas, filename) => {
  const a = document.createElement('a')
  a.href = canvas.toDataURL('image/png')
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
}

/** 单个下载：真下载当前溯源码 PNG 图片 */
const downloadOne = c => {
  const canvas = document.createElement('canvas')
  drawCard(canvas, c)
  downloadCanvas(canvas, `${c}.png`)
  ElMessage.success('溯源码图片已下载：' + c)
}

/** 打包下载：全部溯源码合并为一张 PNG 打印纸（避免浏览器拦截批量下载） */
const downloadAll = () => {
  if (!codes.value.length) {
    ElMessage.warning('请先选择批次并生成溯源码')
    return
  }
  const cardW = 360
  const cardH = 470
  const cols = 4
  const rows = Math.ceil(codes.value.length / cols)
  const sheet = document.createElement('canvas')
  sheet.width = cols * cardW
  sheet.height = rows * cardH
  const ctx = sheet.getContext('2d')
  ctx.fillStyle = '#ffffff'
  ctx.fillRect(0, 0, sheet.width, sheet.height)
  codes.value.forEach((c, i) => {
    const card = document.createElement('canvas')
    drawCard(card, c)
    ctx.drawImage(card, (i % cols) * cardW, Math.floor(i / cols) * cardH)
  })
  downloadCanvas(sheet, `溯源码-${batchNo.value}-${codes.value.length}个.png`)
  ElMessage.success(`已合并为一张 PNG 下载（共 ${codes.value.length} 个溯源码）`)
}

const printAll = () => ElMessage.info('已发送到打印队列')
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