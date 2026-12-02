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
          <el-button type="primary" :loading="generating" @click="generate">批量生成溯源码</el-button>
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
          <img v-if="qrImages[c]" class="qr-img" :src="qrImages[c]" :alt="`溯源码 ${c}`" />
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
import QRCode from 'qrcode'
import { batchNoList, getBatchByCode } from '@/mock/batchData'

// 批次号下拉：由批次单源派生，勿在页内硬编码
const batches = batchNoList
const batchNo = ref('')
const count = ref(10)
const codes = ref([])
/** 溯源码 → 真实二维码 DataURL（qrcode 库生成，可被手机相机/微信识别） */
const qrImages = ref({})
/** 批量生成期间按钮 Loading（200 个二维码逐张生成耗时较短，但避免重复点击） */
const generating = ref(false)

const route = useRoute()

// 支持从批次列表页携带 ?batchNo= 进入，自动预选该批次
onMounted(() => {
  const no = route.query.batchNo
  if (no && batches.includes(no)) batchNo.value = no
})

/**
 * 二维码承载内容：H5 溯源页地址（携带批次号与流水号）
 * 消费者扫码后直接打开溯源详情，而不是只看到一串文本
 */
const buildContent = (code) => {
  const seq = code.split('-').pop()
  return `${window.location.origin}/h5/trace?code=${encodeURIComponent(batchNo.value)}&sn=${seq}`
}

/** 生成真实二维码 DataURL（用于页面预览） */
const createQrImage = async (code) => {
  return QRCode.toDataURL(buildContent(code), {
    width: 260,
    margin: 1,
    errorCorrectionLevel: 'M',
    color: { dark: '#303133', light: '#ffffff' }
  })
}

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

  generating.value = true
  try {
    const nextCodes = Array.from({ length: count.value }, (_, i) => {
      const seq = String(i + 1).padStart(4, '0')
      return `${batchNo.value}-${seq}`
    })
    // 逐张生成真实二维码（qrcode 库为异步 API）
    const images = {}
    for (const code of nextCodes) {
      images[code] = await createQrImage(code)
    }
    codes.value = nextCodes
    qrImages.value = images
    generatedMap[batchNo.value] = count.value

    // 标记该批次已发布溯源码（批次列表页「已发布溯源码」统计实时更新）
    const batch = getBatchByCode(batchNo.value)
    if (batch) batch.published = true

    ElMessage.success(`已生成 ${count.value} 个溯源码`)
  } catch {
    ElMessage.error('溯源码生成失败，请重试')
  } finally {
    generating.value = false
  }
}

/** 在 canvas 上绘制单张溯源码卡片（真实二维码 + 批次信息文本） */
const drawCard = async (canvas, code) => {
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

  // 绘制真实二维码：先画到临时 canvas，再等比贴入卡片
  const qrSize = 240
  const temp = document.createElement('canvas')
  await QRCode.toCanvas(temp, buildContent(code), {
    width: qrSize,
    margin: 1,
    errorCorrectionLevel: 'M',
    color: { dark: '#303133', light: '#ffffff' }
  })
  const ox = (W - qrSize) / 2
  const oy = 76
  ctx.drawImage(temp, ox, oy, qrSize, qrSize)

  ctx.fillStyle = '#303133'
  ctx.font = 'bold 18px sans-serif'
  ctx.fillText(code, W / 2, oy + qrSize + 40)
  ctx.fillStyle = '#606266'
  ctx.font = '14px sans-serif'
  ctx.fillText(`批次号：${code.split('-').slice(0, 3).join('-')}`, W / 2, oy + qrSize + 70)
  ctx.fillText('扫码查看产品溯源信息', W / 2, oy + qrSize + 96)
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
const downloadOne = async (c) => {
  const canvas = document.createElement('canvas')
  await drawCard(canvas, c)
  downloadCanvas(canvas, `${c}.png`)
  ElMessage.success('溯源码图片已下载：' + c)
}

/** 打包下载：全部溯源码合并为一张 PNG 打印纸（避免浏览器拦截批量下载） */
const downloadAll = async () => {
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
  for (let i = 0; i < codes.value.length; i++) {
    const card = document.createElement('canvas')
    await drawCard(card, codes.value[i])
    ctx.drawImage(card, (i % cols) * cardW, Math.floor(i / cols) * cardH)
  }
  downloadCanvas(sheet, `溯源码-${batchNo.value}-${codes.value.length}个.png`)
  ElMessage.success(`已合并为一张 PNG 下载（共 ${codes.value.length} 个溯源码）`)
}

const printAll = () => ElMessage.info('已发送到打印队列')
</script>

<style scoped>
.gen-bar { margin-bottom: 16px; }
.qr-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 16px; }
.qr-item { border: 1px solid #ebeef5; border-radius: 8px; padding: 16px; text-align: center; background: #fff; }
.qr-img { width: 108px; height: 108px; display: block; margin: 0 auto 8px; image-rendering: pixelated; }
.qr-code { font-size: 12px; color: #606266; margin-bottom: 4px; word-break: break-all; }
</style>