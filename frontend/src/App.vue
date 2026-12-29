<template>
  <router-view />
</template>

<script setup>
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html,
body,
#app {
  height: 100%;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
}

/* 统一主题色：食堂暖橙色系 */
:root {
  --el-color-primary: #e6a23c;
  --el-color-primary-light-3: #ecb55e;
  --el-color-primary-light-5: #f0c584;
  --el-color-primary-light-7: #f5d6a9;
  --el-color-primary-light-8: #f8e1c2;
  --el-color-primary-light-9: #fbeed8;
  --el-color-primary-dark-2: #b8822f;
}

/* 全局卡片圆角与阴影，统一视觉 */
.el-card {
  border-radius: 10px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04) !important;
}

/* 页面通用内容容器 */
.page-container {
  padding: 4px;
}

/* 滚动条美化 */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}
::-webkit-scrollbar-thumb {
  background: #d9d9d9;
  border-radius: 4px;
}
::-webkit-scrollbar-thumb:hover {
  background: #bfbfbf;
}
::-webkit-scrollbar-track {
  background: transparent;
}
</style>
