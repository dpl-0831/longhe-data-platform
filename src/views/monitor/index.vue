<script setup>
/**
 * 视频监控中心（src/views/monitor/index.vue）
 *
 * 页面结构：
 * 1. 左侧 260px：摄像头目录（搜索框 + el-tree 分组树，节点带在线状态点）；
 * 2. 右侧自适应：工具栏（标题 + 分屏切换 + 全屏）+ 动态视频网格 + 云台控制条。
 *
 * 说明：视频使用公开测试地址，仅作占位演示；真实场景替换为流媒体地址即可。
 */
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, FullScreen } from '@element-plus/icons-vue'
import { logger } from '@/utils/logger'

/** 日期格式化（抓图文件名用，YYYY-MM-DD） */
const formatDate = (date) => {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

/* ========== 1. Mock 摄像头数据 ========== */
/** 分组：每个分组下挂具体摄像头，摄像头带 id / 名称 / 状态 */
const cameraGroups = [
  {
    id: 'g1',
    name: '1 号大棚',
    children: [
      { id: 'c1', name: '东侧摄像头', online: true },
      { id: 'c2', name: '西侧摄像头', online: true },
      { id: 'c3', name: '入口摄像头', online: true }
    ]
  },
  {
    id: 'g2',
    name: '2 号大棚',
    children: [
      { id: 'c4', name: '东侧摄像头', online: true },
      { id: 'c5', name: '西侧摄像头', online: false },
      { id: 'c6', name: '育苗区摄像头', online: true }
    ]
  },
  {
    id: 'g3',
    name: '3 号大棚',
    children: [
      { id: 'c7', name: '东侧摄像头', online: false },
      { id: 'c8', name: '西侧摄像头', online: true },
      { id: 'c9', name: '试验田摄像头', online: true }
    ]
  }
]

/** 把分组树拍平成 9 个摄像头的数组（grid 渲染用） */
const cameraList = computed(() =>
  cameraGroups.flatMap((group) =>
    group.children.map((camera) => ({
      ...camera,
      groupName: group.name,
      label: `${group.name} - ${camera.name}`
    }))
  )
)

/** 占位测试视频地址 */
const VIDEO_SRC = 'https://www.w3schools.com/html/mov_bbb.mp4'

/* ========== 2. 左侧目录 ========== */
/** 搜索关键词 */
const searchKeyword = ref('')
/** 树默认展开全部分组 */
const defaultExpandedKeys = cameraGroups.map((group) => group.id)

/** 当前选中的摄像头（默认选中第一个在线摄像头） */
const currentCameraId = ref(cameraList.value[0].id)

/** 过滤树节点：按名称匹配分组或摄像头 */
const filteredTree = computed(() => {
  const keyword = searchKeyword.value.trim()
  if (!keyword) return cameraGroups

  return cameraGroups
    .map((group) => ({
      ...group,
      children: group.children.filter((c) => c.name.includes(keyword))
    }))
    .filter((group) => group.children.length > 0 || group.name.includes(keyword))
})

/** 当前摄像头（用于右侧标题） */
const currentCamera = computed(
  () => cameraList.value.find((camera) => camera.id === currentCameraId.value) || cameraList.value[0]
)

/** 是否为摄像头节点（叶子节点），用于控制状态点显示 */
const isLeafCamera = (data) => !data.children?.length

/** 点击树节点：仅在线摄像头（叶子节点）可切换画面 */
const handleNodeClick = (data, node) => {
  if (node.childNodes.length) return // 分组节点忽略
  if (data.online === false) {
    // 离线摄像头拦截：状态点显示离线却照播画面会造成误导
    ElMessage.warning('该摄像头已离线，暂无法查看画面')
    return
  }
  currentCameraId.value = data.id
}

/* ========== 3. 分屏切换 ========== */
/** 分屏模式：1 / 4 / 9 */
const screenMode = ref(4)
/** 分屏选项 */
const screenOptions = [
  { mode: 1, label: '1 分屏' },
  { mode: 4, label: '4 分屏' },
  { mode: 9, label: '9 分屏' }
]

/** 网格列数：开方取整，1→1 列，4→2 列，9→3 列 */
const gridColumns = computed(() => Math.sqrt(screenMode.value))

/** 当前分屏下要渲染的摄像头（从当前选中项顺延；摄像头数少于分屏数时多余格留空，不重复取模） */
const visibleCameras = computed(() => {
  const list = cameraList.value
  const startIndex = list.findIndex((c) => c.id === currentCameraId.value)
  const offset = startIndex < 0 ? 0 : startIndex

  return Array.from({ length: screenMode.value }, (_, i) =>
    i < list.length ? list[(offset + i) % list.length] : null
  )
})

/** 切换分屏 */
const switchScreen = (mode) => {
  screenMode.value = mode
}

/* ========== 4. 全屏与云台控制 ========== */
const videoGridRef = ref(null)

/** 全屏切换 */
const toggleFullscreen = async () => {
  if (!document.fullscreenElement) {
    await videoGridRef.value?.requestFullscreen?.()
  } else {
    await document.exitFullscreen?.()
  }
}

/** 云台方向按钮（模拟） */
const directions = [
  { key: 'up', label: '↑' },
  { key: 'down', label: '↓' },
  { key: 'left', label: '←' },
  { key: 'right', label: '→' }
]

const handleDirection = (label) => {
  ElMessage.info(`云台控制：${label}`)
}

/** 抓图：截取当前画面为 PNG 并触发下载；视频未就绪或源受跨域保护时如实报错（不假成功） */
const handleCapture = () => {
  // 1 分屏下首个 video 即当前选中画面
  const video = videoGridRef.value?.querySelector('.video-el')
  if (!video || video.readyState < 2 || !video.videoWidth) {
    ElMessage.error('抓图失败：视频画面尚未就绪，请稍后重试')
    return
  }

  try {
    const canvas = document.createElement('canvas')
    canvas.width = video.videoWidth
    canvas.height = video.videoHeight
    canvas.getContext('2d').drawImage(video, 0, 0)

    const filename = `${currentCamera.value.label}-抓图-${formatDate(new Date())}.png`
    const link = document.createElement('a')
    link.download = filename
    link.href = canvas.toDataURL('image/png')
    link.click()
    ElMessage.success(`抓图成功，已下载：${filename}`)
  } catch (error) {
    // 跨域视频源无 CORS 头时 canvas 被污染，toDataURL 抛 SecurityError
    logger.error('monitor.capture.failed', { message: error?.message })
    ElMessage.error('抓图失败：当前演示视频源受跨域保护，无法截取画面')
  }
}
</script>

<template>
  <div class="monitor-page">
    <!-- ==================== 左侧：摄像头目录 ==================== -->
    <aside class="camera-panel">
      <!-- 搜索框 -->
      <el-input
        v-model="searchKeyword"
        class="camera-search"
        placeholder="搜索摄像头"
        :prefix-icon="Search"
        clearable
      />

      <!-- 摄像头分组树 -->
      <el-tree
        class="camera-tree"
        :data="filteredTree"
        node-key="id"
        :default-expanded-keys="defaultExpandedKeys"
        :props="{ label: 'name', children: 'children' }"
        :expand-on-click-node="false"
        highlight-current
        @node-click="handleNodeClick"
      >
        <!-- 自定义节点：摄像头带在线状态点（绿=在线 / 灰=离线） -->
        <template #default="{ data }">
          <span class="tree-node">
            <span
              v-if="isLeafCamera(data)"
              class="status-dot"
              :style="{ backgroundColor: data.online ? '#10b981' : '#9ca3af' }"
            ></span>
            <span class="node-label">{{ data.name }}</span>
          </span>
        </template>
      </el-tree>
    </aside>

    <!-- ==================== 右侧：监控画面区 ==================== -->
    <section class="video-panel">
      <!-- 顶部工具栏 -->
      <div class="panel-toolbar">
        <h2 class="panel-title">{{ currentCamera.label }}</h2>

        <div class="toolbar-actions">
          <!-- 分屏切换按钮组 -->
          <div class="screen-switch">
            <button
              v-for="item in screenOptions"
              :key="item.mode"
              class="screen-btn"
              :class="{ 'is-active': screenMode === item.mode }"
              @click="switchScreen(item.mode)"
            >
              {{ item.label }}
            </button>
          </div>

          <!-- 全屏按钮 -->
          <el-button class="fullscreen-btn" :icon="FullScreen" @click="toggleFullscreen">
            全屏
          </el-button>
        </div>
      </div>

      <!-- 视频网格区 -->
      <div
        ref="videoGridRef"
        class="video-grid"
        :style="{ gridTemplateColumns: `repeat(${gridColumns}, minmax(0, 1fr))` }"
      >
        <div
          v-for="(camera, index) in visibleCameras"
          :key="`${screenMode}-${camera ? camera.id : `empty-${index}`}`"
          class="video-cell"
        >
          <template v-if="camera">
            <!-- 占位视频：muted 保证自动播放，loop 循环 -->
            <video
              class="video-el"
              :src="VIDEO_SRC"
              autoplay
              muted
              loop
              playsinline
            ></video>

            <!-- 左上角：摄像头名称标签 -->
            <span class="cell-tag cell-tag--name">{{ camera.name }}</span>

            <!-- 右上角：REC 录制中 -->
            <span class="cell-tag cell-tag--rec">
              <span class="rec-dot"></span>
              REC
            </span>

            <!-- 离线状态遮罩 -->
            <div v-if="!camera.online" class="cell-offline">
              <span class="offline-text">设备离线</span>
            </div>

            <!-- 1 分屏时：底部悬浮云台控制条 -->
            <div v-if="screenMode === 1" class="ptz-bar">
              <div class="ptz-directions">
                <button
                  v-for="dir in directions"
                  :key="dir.key"
                  class="ptz-btn"
                  @click="handleDirection(dir.label)"
                >
                  {{ dir.label }}
                </button>
              </div>
              <button class="ptz-capture" @click="handleCapture">抓图</button>
            </div>
          </template>

          <!-- 摄像头数少于分屏数：空闲通道占位 -->
          <div v-else class="cell-empty">
            <span>空闲通道</span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style lang="scss" scoped>
/* ========== 页面容器：左右分栏 ========== */
.monitor-page {
  display: flex;
  gap: 20px;
  padding: 24px;
  min-height: calc(100vh - 184px); /* 顶栏 64px + 上下 padding */
  background-color: #f5f5f7;
}

/* ========== 左侧：摄像头目录（固定 260px） ========== */
.camera-panel {
  flex: 0 0 260px;
  display: flex;
  flex-direction: column;
  padding: 16px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

.camera-search {
  margin-bottom: 12px;

  /* 浅灰底、无边框 */
  :deep(.el-input__wrapper) {
    padding: 4px 14px;
    background-color: #f5f5f6;
    border-radius: 20px;
    box-shadow: none;
  }
}

/* 树节点：在线状态点 + 名称 */
.camera-tree {
  flex: 1;
  overflow: auto;
  background-color: transparent;

  :deep(.el-tree-node__content) {
    height: 40px;
    margin-bottom: 2px;
    border-radius: 8px;
  }

  :deep(.el-tree-node__label) {
    width: 100%;
  }

  :deep(.el-tree-node.is-current > .el-tree-node__content) {
    background-color: #ecfdf5;
  }

  :deep(.el-tree-node__label:hover) {
    background-color: #f8fafc;
  }
}

:deep(.tree-node) {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #4b5563;
}

:deep(.el-tree-node.is-current > .el-tree-node__content .tree-node .node-label) {
  color: #10b981;
  font-weight: 600;
}

/* 状态小圆点：绿=在线 / 灰=离线 */
:deep(.status-dot) {
  flex-shrink: 0;
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

/* ========== 右侧：监控画面区 ========== */
.video-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding: 20px;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
}

/* 顶部工具栏 */
.panel-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.panel-title {
  font-size: 17px;
  font-weight: 600;
  color: #111827;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 分屏切换按钮组 */
.screen-switch {
  display: flex;
  gap: 6px;
  padding: 4px;
  border-radius: 22px;
  background-color: #f5f5f6;
}

.screen-btn {
  height: 32px;
  padding: 0 16px;
  border: none;
  border-radius: 18px;
  background-color: transparent;
  color: #6b7280;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;

  &:hover {
    color: #111827;
  }

  &.is-active {
    background-color: #ffffff;
    color: #111827;
    font-weight: 600;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  }
}

/* 全屏按钮 */
.fullscreen-btn {
  height: 40px;
  padding: 0 18px;
  border: 1px solid #e5e7eb;
  border-radius: 20px;
  background-color: #ffffff;
  color: #4b5563;

  &:hover {
    border-color: #10b981;
    color: #10b981;
  }
}

/* ========== 视频网格（CSS Grid） ========== */
.video-grid {
  display: grid;
  gap: 14px;
  flex: 1;
}

/* 视频格子：深黑背景、8px 圆角、溢出隐藏 */
.video-cell {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  border-radius: 8px;
  background-color: #1a1a1a;
}

.video-el {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 左上角 / 右上角半透明标签 */
.cell-tag {
  position: absolute;
  top: 8px;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  border-radius: 4px;
  background-color: rgba(0, 0, 0, 0.55);
  color: #ffffff;
  font-size: 11px;
  line-height: 1.4;
  backdrop-filter: blur(2px);
}

.cell-tag--name {
  left: 8px;
}

.cell-tag--rec {
  right: 8px;
}

/* REC 红点闪烁 */
.rec-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background-color: #ef4444;
  animation: rec-blink 1.2s ease-in-out infinite;
}

@keyframes rec-blink {
  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0.25;
  }
}

/* 离线遮罩 */
.cell-offline {
  position: absolute;
  inset: 0;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: rgba(0, 0, 0, 0.45);

  .offline-text {
    padding: 6px 14px;
    border-radius: 14px;
    background-color: rgba(255, 255, 255, 0.12);
    color: #e5e7eb;
    font-size: 12px;
  }
}

/* 空闲通道占位（摄像头数少于分屏数时显示） */
.cell-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed var(--el-border-color, #dcdfe6);
  background-color: rgba(0, 0, 0, 0.2);

  span {
    color: #9ca3af;
    font-size: 13px;
    letter-spacing: 2px;
  }
}

/* ========== 云台控制条（仅 1 分屏） ========== */
.ptz-bar {
  position: absolute;
  bottom: 12px;
  left: 50%;
  z-index: 3;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 8px 14px;
  border-radius: 24px;
  background-color: rgba(0, 0, 0, 0.55);
  transform: translateX(-50%);
  backdrop-filter: blur(4px);
}

.ptz-directions {
  display: grid;
  grid-template-columns: repeat(2, 28px);
  gap: 4px;
}

.ptz-btn {
  width: 28px;
  height: 24px;
  border: none;
  border-radius: 6px;
  background-color: rgba(255, 255, 255, 0.14);
  color: #ffffff;
  font-size: 13px;
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover {
    background-color: rgba(16, 185, 129, 0.75);
  }
}

.ptz-capture {
  padding: 6px 16px;
  border: none;
  border-radius: 14px;
  background-color: #10b981;
  color: #ffffff;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    background-color: #059669;
  }
}

/* ========== 响应式 ========== */
@media (max-width: 960px) {
  .monitor-page {
    flex-direction: column;
  }

  .camera-panel {
    flex: none;
    width: 100%;
  }
}
</style>
