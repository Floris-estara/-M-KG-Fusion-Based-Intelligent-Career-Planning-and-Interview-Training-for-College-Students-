<template>
  <router-view>
  	
  </router-view>
</template>

<script setup>
// 只保留一套脚本：导入需要的组件（LeftVue、TopVue）
// import LeftVue from './components/Left.vue';
// import TopVue from './components/Top.vue';
import Body from './components/Body.vue';
</script>

<style scoped>
/* 只保留一套样式：负责最外层容器的基础布局 */
.layout-container {
  height: 100vh; /* 整个布局占满窗口高度，是左侧+右侧高度的基础 */
  background: #f5f7fa;
  display: flex; /* 关键：让el-container默认横向排列（左侧+右侧） */
}

.main-container {
  display: flex;
  flex-direction: column; /* 右侧内部纵向排列（顶部导航+中间内容） */
  height: 100%; /* 右侧容器继承父容器（layout-container）的100vh高度 */
}

/* 可选：清除el-main默认的margin/padding，避免布局错位（Element Plus默认样式可能有） */
.el-main {
  margin: 0;
  padding: 0;
}
</style>