<template>
  <el-header class="main-header">
    <div class="header-left">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>{{ currentPageName }}</el-breadcrumb-item>
      </el-breadcrumb>
    </div>
    <div class="header-right">
      <el-tooltip content="消息（演示）" placement="bottom">
        <el-badge :is-dot="true" class="header-action" type="primary">
          <el-icon><Bell /></el-icon>
        </el-badge>
      </el-tooltip>
      <el-tooltip content="全屏" placement="bottom">
        <div class="header-action" @click="toggleFullscreen">
          <el-icon><FullScreen /></el-icon>
        </div>
      </el-tooltip>
      <el-dropdown @command="handleCommand">
        <span class="user-dropdown">
          <el-avatar :size="32" :src="userAvatar" />
          <span class="user-name">{{ displayName }}</span>
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">
              <el-icon><User /></el-icon>
              个人中心
            </el-dropdown-item>
            <el-dropdown-item command="settings">
              <el-icon><Setting /></el-icon>
              设置
            </el-dropdown-item>
            <el-divider />
            <el-dropdown-item command="logout" divided>
              <el-icon><SwitchButton /></el-icon>
              退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </el-header>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Bell, FullScreen, ArrowDown, SwitchButton, User, Setting } from '@element-plus/icons-vue'


// // 方式1：直接import
// import defaultAvatar from '@/assets/images/avater.jpg'
// const userAvatar = ref(defaultAvatar)

const router = useRouter()
const route = useRoute()
const userAvatar = ref(
  localStorage.getItem('avatar') ||
    'http://YOUR-DB-HOST:30089/i/2025/12/10/693916d28d62c.jpg'
)
const displayName = computed(() => localStorage.getItem('username') || '管理员')

const currentPageName = computed(() => {
  const p = route.path
  const exact = {
    '/dashboard': '系统仪表盘',
    '/operations': '运营看板',
    '/users/accounts': '前端用户账号',
    '/users/portrait': '用户画像',
    '/users/user-detail': '用户详细信息',
    '/users/learn-plan': '用户学习计划',
    '/careers/user-assessment': '用户测评管理',
    '/careers/user-career': '职业匹配管理',
    '/resource/career': '职业管理',
    '/resource/skill': '技能管理',
    '/resource/career-skill': '职业技能管理',
    '/resource/learn': '学习资源管理',
    '/resource/skill-learn': '技能资源管理',
    '/interviews': '模拟面试管理'
  }
  if (exact[p]) return exact[p]
  if (p.startsWith('/users')) return '用户管理'
  if (p.startsWith('/careers')) return '职业测评管理'
  if (p.startsWith('/resource')) return '资源管理'
  return '控制台'
})

const toggleFullscreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
  } else {
    document.exitFullscreen()
  }
}

const handleCommand = (command) => {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'settings':
      router.push('/settings')
      break
    case 'logout':
      localStorage.removeItem('token')
      localStorage.removeItem('username')
      localStorage.removeItem('role')
      localStorage.removeItem('userId')
      localStorage.removeItem('avatar')
      router.push('/start')
      break
  }
}
</script>

<style scoped>
.main-header {
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  height: 60px;
  z-index: 1000;
}

.header-left {
  display: flex;
  align-items: center;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-action {
  padding: 8px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s ease;
  color: #666;
}

.header-action:hover {
  background: #f5f7fa;
  color: #1890ff;
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.user-dropdown:hover {
  background: #f5f7fa;
}

.user-name {
  font-size: 14px;
  color: #333;
}
</style>