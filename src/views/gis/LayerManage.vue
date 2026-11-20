<!--
 页面：图层配置管理
 路由：/gis/layers
 模块：GIS 地理信息（成员B）—— 图层开关叠加控制
-->
<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :span="16">
        <el-card shadow="never" class="map-card">
          <template #header>
            <div class="card-header">
              <span>园区 GIS 底图</span>
              <el-tag type="info">预览</el-tag>
            </div>
          </template>
          <div class="map-canvas">
            <div class="map-dot" style="left:20%;top:35%"><span>地块·大田</span></div>
            <div class="map-dot" style="left:45%;top:55%"><span>地块·温室</span></div>
            <div class="map-dot" style="left:70%;top:30%"><span>地块·果园</span></div>
            <div class="device-dot on" style="left:48%;top:40%"></div>
            <div class="device-dot off" style="left:22%;top:60%"></div>
            <div class="device-dot on" style="left:72%;top:52%"></div>
            <span class="map-tip">叠加图层实时渲染预览（占位）</span>
          </div>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="never">
          <template #header><span>图层管理</span></template>
          <div v-for="layer in layers" :key="layer.name" class="layer-item">
            <div class="layer-head">
              <el-switch v-model="layer.visible" size="small" />
              <span class="layer-name">{{ layer.name }}</span>
              <el-tag size="small" :type="layer.category === '实时数据' ? 'success' : 'info'">{{ layer.category }}</el-tag>
            </div>
            <div class="layer-slider">
              <span>透明度</span>
              <el-slider v-model="layer.opacity" :disabled="!layer.visible" size="small" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const DEFAULT_LAYERS = [
  { name: '地块图层', category: '底图', visible: true, opacity: 100 },
  { name: '设备图层', category: '实时数据', visible: true, opacity: 80 },
  { name: '气象图层', category: '实时数据', visible: false, opacity: 60 },
  { name: '遥感影像图层', category: '底图', visible: true, opacity: 90 }
]

/** D-03 修复：图层配置持久化到 localStorage，刷新页面后保留开关与透明度 */
const STORAGE_KEY = 'agri_layer_config'

function loadLayers() {
  try {
    const raw = JSON.parse(localStorage.getItem(STORAGE_KEY))
    if (Array.isArray(raw) && raw.length === DEFAULT_LAYERS.length) {
      return DEFAULT_LAYERS.map((d, i) => ({
        ...d,
        visible: typeof raw[i].visible === 'boolean' ? raw[i].visible : d.visible,
        opacity: Number.isFinite(raw[i].opacity) ? raw[i].opacity : d.opacity
      }))
    }
  } catch { /* 存储损坏时回退默认配置 */ }
  return DEFAULT_LAYERS.map(d => ({ ...d }))
}

const layers = ref(loadLayers())

// 任意开关/透明度变化即写入本地存储
watch(layers, val => {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(val.map(l => ({ name: l.name, visible: l.visible, opacity: l.opacity }))))
}, { deep: true })
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.map-card { margin-bottom: 16px; }
.map-canvas { position: relative; height: 420px; background: linear-gradient(#eaf4ec, #d6ead9); border-radius: 8px; overflow: hidden; }
.map-dot { position: absolute; padding: 4px 8px; background: #10B981; color: #fff; font-size: 12px; border-radius: 12px; transform: translate(-50%, -50%); }
.device-dot { position: absolute; width: 10px; height: 10px; border-radius: 50%; transform: translate(-50%, -50%); }
.device-dot.on { background: #67c23a; box-shadow: 0 0 6px #67c23a; }
.device-dot.off { background: #f56c6c; }
.map-tip { position: absolute; right: 10px; bottom: 10px; font-size: 12px; color: #909399; }
.layer-item { padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.layer-head { display: flex; align-items: center; gap: 10px; }
.layer-name { font-weight: 600; flex: 1; }
.layer-slider { display: flex; align-items: center; gap: 8px; margin-top: 6px; font-size: 12px; color: #909399; }
.layer-slider .el-slider { flex: 1; }
</style>