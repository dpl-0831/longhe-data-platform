<!--
 页面：消费者扫码溯源 H5
 路由：/h5/trace （独立免登录，移动端适配，防篡改快照）
 模块：消费者端（成员B）—— 纯 HTML/CSS 轻量实现，不依赖 Element Plus
-->
<template>
  <!-- 按 route.query.code 查找快照；未命中展示空态（修复任意码展示同一数据的缺陷） -->
  <div v-if="data" class="h5-wrap">
    <div class="h5-card">
      <!-- 顶部产品信息 -->
      <div class="header">
        <div class="product-name">{{ data.product }}</div>
        <div class="badge">一物一码 · 溯源</div>
      </div>

      <div class="trusted">
        <span class="dot"></span> 本溯源码已通过区块链存证（防篡改）
      </div>

      <!-- 产地信息 -->
      <section class="section">
        <div class="section-title">产地信息</div>
        <div class="kv"><span>地块</span><b>{{ data.parcel }}</b></div>
        <div class="kv"><span>园区</span><b>{{ data.park }}</b></div>
        <div class="kv"><span>批次号</span><b>{{ data.batchNo }}</b></div>
        <div class="kv"><span>采收日期</span><b>{{ data.date }}</b></div>
        <div class="kv"><span>等级</span><b>{{ data.grade }}</b></div>
      </section>

      <!-- 生长过程时间轴 -->
      <section class="section">
        <div class="section-title">生长全过程</div>
        <ul class="timeline">
          <li v-for="(s, i) in data.records" :key="i">
            <div class="t-time">{{ s.time }}</div>
            <div class="t-text">{{ s.text }}</div>
          </li>
        </ul>
      </section>

      <!-- 环境快照 -->
      <section class="section">
        <div class="section-title">生长环境快照</div>
        <div class="env-grid">
          <div class="env" v-for="e in data.env" :key="e.label">
            <div class="env-v">{{ e.value }}</div>
            <div class="env-l">{{ e.label }}</div>
          </div>
        </div>
      </section>

      <!-- 检测报告 -->
      <section class="section">
        <div class="section-title">农残检测报告</div>
        <div class="report">
          <div class="kv"><span>检测项目</span><b>{{ data.lab.item }}</b></div>
          <div class="kv"><span>检测结果</span><b class="ok">{{ data.lab.result }}</b></div>
          <div class="kv"><span>检测值</span><b>{{ data.lab.value }}</b></div>
        </div>
      </section>

      <div class="footer">
        <span>智慧农业综合管理平台 · 消费者溯源</span>
      </div>
    </div>
  </div>

  <!-- 无效溯源码空态 -->
  <div v-else class="h5-wrap">
    <div class="h5-card">
      <div class="header">
        <div class="product-name">溯源码无效</div>
        <div class="badge">一物一码 · 溯源</div>
      </div>
      <div class="section empty-tip">
        未找到该溯源码对应的批次数据，请核对二维码后重试。
      </div>
      <div class="footer">
        <span>智慧农业综合管理平台 · 消费者溯源</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { traceSnapshots } from '@/mock/batchData'

const route = useRoute()

// 按扫码携带的 code 读取对应批次快照；无效/缺失 code 返回 null 走空态
const data = computed(() => {
  const code = route.query.code
  return traceSnapshots[Array.isArray(code) ? code[0] : code] || null
})
</script>

<style scoped>
.h5-wrap { min-height: 100vh; background: #f0f4f0; display: flex; justify-content: center; padding: 12px 0; }
.h5-card { width: 100%; max-width: 480px; background: #fff; border-radius: 16px; overflow: hidden; box-shadow: 0 2px 16px rgba(0,0,0,.06); }
.header { background: linear-gradient(135deg, #2f8f5b, #55b57e); color: #fff; padding: 26px 20px; }
.product-name { font-size: 24px; font-weight: 700; }
.badge { display: inline-block; margin-top: 8px; background: rgba(255,255,255,.2); border-radius: 20px; padding: 3px 12px; font-size: 12px; }
.trusted { display: flex; align-items: center; gap: 6px; padding: 10px 20px; background: #eef8f1; color: #2f8f5b; font-size: 13px; }
.trusted .dot { width: 8px; height: 8px; border-radius: 50%; background: #2f8f5b; }
.section { padding: 16px 20px; border-bottom: 1px solid #f0f0f0; }
.section-title { font-size: 15px; font-weight: 600; color: #333; margin-bottom: 12px; }
.kv { display: flex; justify-content: space-between; padding: 6px 0; font-size: 14px; color: #666; }
.kv b { color: #333; font-weight: 600; }
.kv .ok { color: #2f8f5b; }
.timeline { list-style: none; padding: 0; margin: 0; }
.timeline li { position: relative; padding-left: 16px; padding-bottom: 14px; border-left: 2px solid #d9e8dd; margin-left: 4px; }
.timeline li::before { content: ''; position: absolute; left: -6px; top: 2px; width: 10px; height: 10px; border-radius: 50%; background: #55b57e; }
.t-time { font-size: 12px; color: #999; }
.t-text { font-size: 14px; color: #444; margin-top: 2px; }
.env-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; }
.env { text-align: center; background: #f7faf8; border-radius: 8px; padding: 10px 0; }
.env-v { font-size: 16px; font-weight: 700; color: #2f8f5b; }
.env-l { font-size: 12px; color: #999; margin-top: 2px; }
.report { background: #f7faf8; border-radius: 8px; padding: 4px 12px; }
.footer { text-align: center; color: #bbb; font-size: 12px; padding: 16px; }
.empty-tip { text-align: center; color: #999; font-size: 14px; padding: 32px 20px; }
</style>