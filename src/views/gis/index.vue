<script setup>
/**
 * GIS 园区地图（src/views/gis/index.vue）
 *
 * 页面结构：
 * 1. 左侧 320px 控制面板：搜索 / 图层管理 / 设备列表；
 * 2. 右侧地图区：CartoDB 浅色底图 + 自定义 DivIcon 打点 + 大棚多边形 + Popup。
 *
 * Leaflet 注意事项：
 * - 地图必须在 onMounted 中初始化，onUnmounted 中 map.remove() 释放，防止内存泄漏；
 * - 默认 Marker 图标在 Vite 下会因资源路径问题报错，因此全部使用 L.divIcon 自定义图标。
 */
import { computed, onMounted, onUnmounted, ref } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { Search } from '@element-plus/icons-vue'

/* ========== 1. 基础配置 ========== */
/** 园区基准坐标（杭州） */
const CENTER = [30.2741, 120.1551]

/** 图层控制（默认全开） */
const activeLayers = ref(['greenhouse', 'sensor', 'camera'])

/** 搜索关键词 */
const searchKeyword = ref('')

/* ========== 2. Mock 数据 ========== */
/** 三个大棚：多边形顶点坐标 + 中心点 */
const greenhouses = [
  {
    id: 'gh1',
    name: '1 号大棚',
    center: [30.2765, 120.1525],
    points: [
      [30.2778, 120.1512],
      [30.2778, 120.1538],
      [30.2756, 120.1538],
      [30.2756, 120.1512]
    ]
  },
  {
    id: 'gh2',
    name: '2 号大棚',
    center: [30.2730, 120.1582],
    points: [
      [30.2744, 120.1568],
      [30.2744, 120.1596],
      [30.2718, 120.1596],
      [30.2718, 120.1568]
    ]
  },
  {
    id: 'gh3',
    name: '3 号大棚',
    center: [30.2712, 120.1512],
    points: [
      [30.2724, 120.1500],
      [30.2724, 120.1524],
      [30.2700, 120.1524],
      [30.2700, 120.1500]
    ]
  }
]

/** 设备列表（传感器 + 摄像头混合），type 决定图标颜色 */
const deviceList = ref([
  { id: 'd1', name: '土壤温湿度传感器', type: 'sensor', pos: [30.2770, 120.1522], online: true, temp: 26.5 },
  { id: 'd2', name: '空气温湿度传感器', type: 'sensor', pos: [30.2762, 120.1533], online: true, temp: 27.1 },
  { id: 'd3', name: '光照传感器', type: 'sensor', pos: [30.2738, 120.1574], online: true, temp: 25.8 },
  { id: 'd4', name: 'CO₂ 传感器', type: 'sensor', pos: [30.2724, 120.1590], online: false, temp: 24.2 },
  { id: 'd5', name: '土壤 pH 检测仪', type: 'sensor', pos: [30.2718, 120.1508], online: true, temp: 26.0 },
  { id: 'd6', name: '东侧摄像头', type: 'camera', pos: [30.2772, 120.1536], online: true, temp: 26.9 },
  { id: 'd7', name: '西侧摄像头', type: 'camera', pos: [30.2758, 120.1516], online: true, temp: 26.2 },
  { id: 'd8', name: '育苗区摄像头', type: 'camera', pos: [30.2734, 120.1592], online: false, temp: 23.5 },
  { id: 'd9', name: '试验田摄像头', type: 'camera', pos: [30.2708, 120.1518], online: true, temp: 25.4 }
])

/** 当前搜索过滤后的设备列表 */
const filteredDevices = computed(() => {
  const keyword = searchKeyword.value.trim()
  if (!keyword) return deviceList.value
  return deviceList.value.filter((d) => d.name.includes(keyword))
})

/* ========== 3. 自定义图标（DivIcon，规避 Vite 下默认图标路径问题） ========== */
/** 传感器：绿色呼吸灯圆点 */
const sensorIcon = () =>
  L.divIcon({
    className: 'marker-wrap',
    iconSize: [16, 16],
    iconAnchor: [8, 8],
    html: '<span class="pulse-dot pulse-dot--green"></span>'
  })

/** 摄像头：蓝色圆点 */
const cameraIcon = () =>
  L.divIcon({
    className: 'marker-wrap',
    iconSize: [16, 16],
    iconAnchor: [8, 8],
    html: '<span class="pulse-dot pulse-dot--blue"></span>'
  })

/** 大棚中心：较大的绿色定位点 */
const hubIcon = (name) =>
  L.divIcon({
    className: 'marker-wrap',
    iconSize: [22, 22],
    iconAnchor: [11, 11],
    html: `<span class="hub-dot" title="${name}"></span>`
  })

/** 极简 Popup 内容：设备名 + 大号温度 + 在线状态 */
const buildPopupHtml = (device) => `
  <div class="mini-popup">
    <p class="mp-name">${device.name}</p>
    <p class="mp-temp">${device.temp}<span class="mp-unit">℃</span></p>
    <p class="mp-status">
      <span class="mp-dot ${device.online ? 'is-online' : 'is-offline'}"></span>
      ${device.online ? '在线' : '离线'}
    </p>
  </div>
`

/* ========== 4. 图层控制 ========== */
/** 图层集合：供开关切换时增删 */
let layerGroups = {
  greenhouse: null, // 大棚多边形 + 中心点
  sensor: null, // 传感器
  camera: null // 摄像头
}
let map = null

/** 按类型创建图层组 */
const createLayerGroup = (type) => {
  const group = L.layerGroup()

  if (type === 'greenhouse') {
    greenhouses.forEach((gh) => {
      L.polygon(gh.points, {
        color: '#10b981',
        weight: 2,
        opacity: 0.75,
        fillColor: '#10b981',
        fillOpacity: 0.1,
        dashArray: '6 4'
      })
        .bindPopup(`<div class="mini-popup"><p class="mp-name">${gh.name}</p></div>`)
        .addTo(group)

      L.marker(gh.center, { icon: hubIcon(gh.name) })
        .bindPopup(`<div class="mini-popup"><p class="mp-name">${gh.name}</p></div>`)
        .addTo(group)
    })
  } else {
    deviceList.value
      .filter((d) => d.type === type)
      .forEach((device) => {
        L.marker(device.pos, {
          icon: type === 'sensor' ? sensorIcon() : cameraIcon()
        })
          .bindPopup(buildPopupHtml(device))
          .addTo(group)
      })
  }

  return group
}

/** 根据 activeLayers 同步地图图层 */
const syncLayers = () => {
  if (!map) return

  Object.keys(layerGroups).forEach((key) => {
    const group = layerGroups[key]
    if (!group) return

    const shouldShow = activeLayers.value.includes(key)
    const isShown = map.hasLayer(group)

    if (shouldShow && !isShown) group.addTo(map)
    if (!shouldShow && isShown) map.removeLayer(group)
  })
}

/** 切换图层 */
const handleLayerChange = () => {
  syncLayers()
}

/* ========== 5. 设备列表交互：flyTo 定位 ========== */
const focusDevice = (device) => {
  if (!map) return

  // 先确保该设备所在图层已开启
  if (!activeLayers.value.includes(device.type)) {
    activeLayers.value.push(device.type)
    syncLayers()
  }

  // 平滑飞到设备位置并放大
  map.flyTo(device.pos, 18, { duration: 0.9 })

  // 打开对应 Popup
  const group = layerGroups[device.type]
  group.eachLayer((layer) => {
    const latlng = layer.getLatLng?.()
    if (
      latlng &&
      Math.abs(latlng.lat - device.pos[0]) < 1e-9 &&
      Math.abs(latlng.lng - device.pos[1]) < 1e-9
    ) {
      setTimeout(() => layer.openPopup(), 950)
    }
  })
}

/* ========== 6. 生命周期 ========== */
onMounted(() => {
  // 初始化地图（必须在挂载后，容器已有尺寸）
  map = L.map('map', {
    center: CENTER,
    zoom: 15,
    zoomControl: false, // 关闭默认位置，稍后放到右上角
    attributionControl: true
  })

  // CartoDB 浅色底图 + 右下角版权
  L.tileLayer('https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png', {
    subdomains: 'abcd',
    maxZoom: 19,
    attribution:
      '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> &copy; <a href="https://carto.com/attributions">CARTO</a>'
  }).addTo(map)

  // 缩放控件放右上角
  L.control.zoom({ position: 'topright' }).addTo(map)

  // 初始化三组图层并按默认勾选状态挂载
  layerGroups = {
    greenhouse: createLayerGroup('greenhouse'),
    sensor: createLayerGroup('sensor'),
    camera: createLayerGroup('camera')
  }
  syncLayers()

  // 地图容器尺寸自适应
  setTimeout(() => map.invalidateSize(), 200)
})

onUnmounted(() => {
  // 销毁地图，防止内存泄漏
  if (map) {
    map.remove()
    map = null
    layerGroups = { greenhouse: null, sensor: null, camera: null }
  }
})
</script>

<template>
  <div class="gis-page">
    <!-- ==================== 左侧：控制面板 ==================== -->
    <aside class="control-panel">
      <!-- 搜索区 -->
      <el-input
        v-model="searchKeyword"
        class="panel-search"
        placeholder="搜索大棚 / 设备名称"
        :prefix-icon="Search"
        clearable
      />

      <!-- 图层管理 -->
      <div class="panel-section">
        <h3 class="section-title">图层管理</h3>

        <el-checkbox-group v-model="activeLayers" @change="handleLayerChange">
          <el-checkbox value="greenhouse" class="layer-check">
            <span class="layer-dot layer-dot--green"></span>
            大棚区域
          </el-checkbox>
          <el-checkbox value="sensor" class="layer-check">
            <span class="layer-dot layer-dot--green"></span>
            传感器
          </el-checkbox>
          <el-checkbox value="camera" class="layer-check">
            <span class="layer-dot layer-dot--blue"></span>
            摄像头
          </el-checkbox>
        </el-checkbox-group>
      </div>

      <!-- 设备列表 -->
      <div class="panel-section panel-section--list">
        <h3 class="section-title">
          设备列表
          <span class="section-count">{{ filteredDevices.length }}</span>
        </h3>

        <ul class="device-list">
          <li
            v-for="device in filteredDevices"
            :key="device.id"
            class="device-item"
            @click="focusDevice(device)"
          >
            <span
              class="device-dot"
              :class="device.online ? 'is-online' : 'is-offline'"
            ></span>

            <div class="device-info">
              <p class="device-name">{{ device.name }}</p>
              <p class="device-meta">
                {{ device.type === 'sensor' ? '传感器' : '摄像头' }}
                · {{ device.temp }}℃
              </p>
            </div>

            <span class="device-status" :class="device.online ? 'is-online' : 'is-offline'">
              {{ device.online ? '在线' : '离线' }}
            </span>
          </li>
        </ul>
      </div>
    </aside>

    <!-- ==================== 右侧：地图展示区 ==================== -->
    <section class="map-panel">
      <div id="map" class="map-container"></div>
    </section>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器：左右分栏 ========== */
.gis-page {
  display: flex;
  gap: 20px;
  padding: 24px;
  background-color: #f5f5f7;
}

/* ========== 左侧控制面板（320px） ========== */
.control-panel {
  flex: 0 0 320px;
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 20px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

/* 浅灰底、无边框搜索框 */
.panel-search {
  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

.panel-section {
  display: flex;
  flex-direction: column;
  gap: 12px;

  &--list {
    flex: 1;
    min-height: 0;
  }
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #111827;
}

.section-count {
  padding: 1px 8px;
  border-radius: 10px;
  background-color: #f5f5f6;
  font-size: 11px;
  font-weight: 400;
  color: #9ca3af;
}

/* 图层复选框 */
.layer-check {
  display: flex;
  margin-right: 0;
  padding: 8px 10px;
  border-radius: 8px;

  &:hover {
    background-color: #f8fafc;
  }

  :deep(.el-checkbox__label) {
    display: flex;
    align-items: center;
    gap: 8px;
    color: #4b5563;
    font-size: 13px;
  }

  :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
    background-color: #10b981;
    border-color: #10b981;
  }

  :deep(.el-checkbox__input.is-checked + .el-checkbox__label) {
    color: #111827;
  }
}

.layer-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;

  &--green {
    background-color: #10b981;
  }

  &--blue {
    background-color: #3b82f6;
  }
}

/* ========== 设备列表 ========== */
.device-list {
  flex: 1;
  overflow-y: auto;
  max-height: 380px;
}

.device-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 12px;
  margin-bottom: 6px;
  border-radius: 10px;
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover {
    background-color: #f0fdf4;
  }
}

.device-dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;

  &.is-online {
    background-color: #10b981;
    box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.15);
  }

  &.is-offline {
    background-color: #d1d5db;
  }
}

.device-info {
  flex: 1;
  min-width: 0;
}

.device-name {
  font-size: 13px;
  font-weight: 500;
  color: #111827;
}

.device-meta {
  margin-top: 3px;
  font-size: 11px;
  color: #9ca3af;
}

.device-status {
  flex-shrink: 0;
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 11px;

  &.is-online {
    background-color: #e8f5e9;
    color: #2e7d32;
  }

  &.is-offline {
    background-color: #f3f4f6;
    color: #6b7280;
  }
}

/* ========== 右侧地图区 ========== */
.map-panel {
  flex: 1;
  min-width: 0;
  padding: 8px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

/* 地图容器必须有明确高度 */
.map-container {
  width: 100%;
  height: calc(100vh - 150px);
  border-radius: 12px;
  background-color: #eef2f1;
  z-index: 1;
}

/* ========== 响应式 ========== */
@media (max-width: 960px) {
  .gis-page {
    flex-direction: column;
  }

  .control-panel {
    flex: none;
    width: 100%;
  }

  .map-container {
    height: 480px;
  }
}
</style>

<style lang="scss">
/* ========== 全局样式：Leaflet 元素无法 scoped（类名在运行时注入） ========== */

/* 自定义图标容器：去掉默认白底 */
.marker-wrap {
  background: transparent;
  border: none;
}

/* 呼吸灯圆点 */
.pulse-dot {
  position: relative;
  display: block;
  width: 12px;
  height: 12px;
  border-radius: 50%;

  &::after {
    content: '';
    position: absolute;
    inset: -5px;
    border-radius: 50%;
    animation: pulse-ring 1.8s ease-out infinite;
  }

  &--green {
    background-color: #10b981;
    border: 2px solid #ffffff;
    box-shadow: 0 2px 6px rgba(16, 185, 129, 0.4);

    &::after {
      background-color: rgba(16, 185, 129, 0.28);
    }
  }

  &--blue {
    background-color: #3b82f6;
    border: 2px solid #ffffff;
    box-shadow: 0 2px 6px rgba(59, 130, 246, 0.4);

    &::after {
      background-color: rgba(59, 130, 246, 0.28);
    }
  }
}

@keyframes pulse-ring {
  0% {
    transform: scale(0.7);
    opacity: 0.8;
  }

  70% {
    transform: scale(1.5);
    opacity: 0;
  }

  100% {
    transform: scale(1.5);
    opacity: 0;
  }
}

/* 大棚中心定位点 */
.hub-dot {
  display: block;
  width: 18px;
  height: 18px;
  border: 3px solid #ffffff;
  border-radius: 50%;
  background-color: #10b981;
  box-shadow: 0 3px 10px rgba(16, 185, 129, 0.45);
}

/* ========== 极简 Popup ========== */
.mini-popup {
  min-width: 130px;
  padding: 4px 2px;

  .mp-name {
    margin-bottom: 6px;
    font-size: 13px;
    font-weight: 600;
    color: #111827;
  }

  .mp-temp {
    margin-bottom: 6px;
    font-size: 26px;
    font-weight: 700;
    line-height: 1.1;
    color: #10b981; /* 大号绿色温度 */
  }

  .mp-unit {
    margin-left: 2px;
    font-size: 12px;
    font-weight: 400;
    color: #9ca3af;
  }

  .mp-status {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: #6b7280;
  }

  .mp-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;

    &.is-online {
      background-color: #10b981;
    }

    &.is-offline {
      background-color: #d1d5db;
    }
  }
}

/* Leaflet Popup 极简化 */
.leaflet-popup-content-wrapper {
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  background: #ffffff;
}

.leaflet-popup-content {
  margin: 14px 16px;
  font-family: inherit;
}

.leaflet-popup-tip {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
}

/* 缩放控件：去默认样式，改圆角白底 */
.leaflet-control-zoom {
  border: none !important;
  border-radius: 10px !important;
  overflow: hidden;
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.08) !important;
}

.leaflet-control-zoom a {
  width: 32px !important;
  height: 32px !important;
  line-height: 32px !important;
  border: none !important;
  background-color: #ffffff !important;
  color: #4b5563 !important;

  &:hover {
    background-color: #f0fdf4 !important;
    color: #10b981 !important;
  }
}

/* 底图版权信息 */
.leaflet-control-attribution {
  background: rgba(255, 255, 255, 0.75) !important;
  border-radius: 6px 0 0 0;
  color: #9ca3af !important;
  font-size: 10px !important;

  a {
    color: #6b7280 !important;
  }
}
</style>
