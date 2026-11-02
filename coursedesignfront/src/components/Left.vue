<template>
  <el-aside width="240px" class="sidebar">
    <!-- 侧边栏顶部logo -->
    <div class="sidebar-header">
      <div class="logo">
        <el-icon class="logo-icon"><User /></el-icon>
        <span class="logo-text">职业路径规划系统</span>
      </div>
    </div>
    
    <!-- 侧边栏菜单（修复语法错误，开启router模式） -->
    <el-menu
      default-active="/dashboard"
      class="sidebar-menu"
      router
      background-color="#001529"
      text-color="#bfcbd9"
      active-text-color="#38bdf8"
      unique-opened
    >
      <!-- 系统仪表盘 -->
      <el-menu-item index="/dashboard">
        <el-icon><DataBoard /></el-icon>
        <span>系统仪表盘</span>
      </el-menu-item>
      <el-menu-item index="/operations">
        <el-icon><Odometer /></el-icon>
        <span>运营看板</span>
      </el-menu-item>

      <!-- 用户管理 -->
      <el-sub-menu index="/users">
        <template #title>
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </template>
        <el-menu-item index="/users/accounts">
          <span>前端用户账号</span>
        </el-menu-item>
        <el-menu-item index="/users/portrait">
          <span>用户画像</span>
        </el-menu-item>
        <el-menu-item index="/users/user-detail">
          <span>用户详细信息</span>
        </el-menu-item>
        <el-menu-item index="/users/learn-plan">
          <span>用户学习计划</span>
        </el-menu-item>
      </el-sub-menu>

      <!-- 职业测评管理 -->
      <el-sub-menu index="/careers">
        <template #title>
          <el-icon><Briefcase /></el-icon>
          <span>职业测评管理</span>
        </template>
        <el-menu-item index="/careers/user-assessment">
          <span>用户测评管理</span>
        </el-menu-item>
        <el-menu-item index="/careers/user-career">
          <span>职业匹配管理</span>
        </el-menu-item>
      </el-sub-menu>

      <!-- 资源管理 -->
      <el-sub-menu index="/resource">
        <template #title>
          <el-icon><Setting /></el-icon>
          <span>资源管理</span>
        </template>
        <el-menu-item index="/resource/career">
          <el-icon><Briefcase /></el-icon>
          <span>职业管理</span>
        </el-menu-item>
        <el-menu-item index="/resource/skill">
          <el-icon><Star /></el-icon>
          <span>技能管理</span>
        </el-menu-item>
        <el-menu-item index="/resource/career-skill">
          <el-icon><Connection /></el-icon>
          <span>职业技能管理</span>
        </el-menu-item>
		<el-menu-item index="/resource/learn">
		  <el-icon><Reading /></el-icon>
		  <span>学习资源管理</span>
		</el-menu-item>
        <el-menu-item index="/resource/skill-learn">
          <el-icon><Files /></el-icon>
          <span>技能资源管理</span>
        </el-menu-item>
      </el-sub-menu>

      <!-- 模拟面试管理 -->
      <el-menu-item index="/interviews">
        <el-icon><Message /></el-icon>
        <span>模拟面试管理</span>
      </el-menu-item>
    </el-menu>
    
    <!-- 侧边栏底部用户信息 -->
    <div class="sidebar-footer">
      <div class="user-info">
        <el-avatar :size="32" :src="userAvatar" />
        <div class="user-details">
          <span class="username">{{ adminDisplayName }}</span>
          <span class="user-role">{{ adminRoleLabel }}</span>
        </div>
      </div>
    </div>
  </el-aside>
</template>

<script setup>
import { ref, computed } from 'vue'
// 导入图标（确保Element Plus图标已安装：npm install @element-plus/icons-vue）
import { User, Briefcase, Setting, Message, Star, Connection, Reading, Files, DataBoard, Odometer } from '@element-plus/icons-vue'

const userAvatar = ref('http://YOUR-DB-HOST:30089/i/2025/12/10/693916d28d62c.jpg')
const adminDisplayName = computed(() => localStorage.getItem('username') || '管理员')
const adminRoleLabel = computed(() => localStorage.getItem('role') || '系统管理员')
</script>

<style scoped>
/* 所有样式完全保留，仅清理可能的语法错误 */
.layout-container {
  height: 100vh;
  background: #f5f7fa;
}
.sidebar {
  background: linear-gradient(180deg, #0f172a 0%, #1e293b 48%, #0f172a 100%);
  display: flex;
  flex-direction: column;
  box-shadow: 4px 0 24px rgba(15, 23, 42, 0.18);
  border-right: 1px solid rgba(148, 163, 184, 0.12);
}

.sidebar-header {
  padding: 20px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #fff;
}

.logo-icon {
  font-size: 24px;
  color: #1890ff;
}

.logo-text {
  font-size: 18px;
  font-weight: 600;
  background: linear-gradient(135deg, #1890ff 0%, #36cfc9 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.sidebar-menu {
  flex: 1;
  border: none;
  background: transparent !important;
}

.sidebar-menu .el-menu-item {
  height: 48px;
  line-height: 48px;
  margin: 4px 8px;
  border-radius: 6px;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.sidebar-menu .el-menu-item:hover {
  background: rgba(24, 144, 255, 0.1) !important;
  color: #1890ff !important;
}

.sidebar-menu .el-menu-item.is-active {
  background: linear-gradient(135deg, #0ea5e9 0%, #6366f1 100%) !important;
  color: #fff !important;
  box-shadow: 0 4px 16px rgba(14, 165, 233, 0.35);
}

.sidebar-menu .el-icon {
  font-size: 18px;
  margin-right: 8px;
}

.sidebar-footer {
  padding: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #bfcbd9;
}

.user-details {
  display: flex;
  flex-direction: column;
}

.username {
  font-size: 14px;
  font-weight: 500;
}

.user-role {
  font-size: 12px;
  color: #8c98a4;
}

.sidebar-menu .el-menu-item::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  height: 100%;
  width: 3px;
  background: #1890ff;
  transform: scaleY(0);
  transition: transform 0.3s ease;
}

.sidebar-menu .el-menu-item.is-active::before {
  transform: scaleY(1);
}

@media (max-width: 480px) {
  .sidebar {
    width: 64px !important;
  }

  .logo-text, .user-details {
    display: none;
  }

  /* 只在超小屏幕隐藏部分菜单文字，但保留重要的 */
  .sidebar-menu .el-sub-menu span:not(.el-sub-menu__title span) {
    display: none;
  }

  .logo {
    justify-content: center;
  }

  .user-info {
    justify-content: center;
  }
}
</style>