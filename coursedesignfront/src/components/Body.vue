<template>
  <el-container class="layout-container">
    <!-- 左侧边栏（上左）：直接使用LeftVue组件 -->
    <LeftVue />
    
    <!-- 主内容区容器（包含顶部导航+中间主内容）：加flex:1确保撑满剩余宽度 -->
    <el-container class="main-container" style="flex: 1;">
      <!-- 顶部导航（上）：固定高度60px，和原设计一致 -->
      <TopVue style="height: 60px;" />
      
      <!-- 中间主内容：加flex:1+背景，适配剩余高度，避免内容贴边 -->
      <el-main style="flex: 1; padding: 24px; margin: 0; background: #f5f7fa; overflow: auto;">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
// 只保留一套脚本：导入需要的组件（LeftVue、TopVue）
import LeftVue from './Left.vue';
import TopVue from './Top.vue';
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