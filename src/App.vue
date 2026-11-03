<script setup>
/**
 * 根组件
 * 只负责挂载 <router-view>：登录页与主布局由路由决定渲染谁。
 */
</script>

<template>
  <router-view />
</template>

<style>
/* 全局基础样式：远端分支带来的重置规则，新页面依赖它 */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html,
body,
#app {
  height: 100%;
}

body {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  background: #f0f2f5;
}

.page {
  padding: 16px;
}
</style>
