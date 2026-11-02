<template>
  <div class="home-page">
    <!-- 顶部导航栏 -->
    <div class="header-container">
      <div class="header-content">
        <div class="logo-section">
          <el-icon :size="26" color="#2563eb"><MagicStick /></el-icon>
          <h3 class="logo-text">CogMirror AI</h3>
        </div>
        
        <div class="nav-section">
          <el-menu mode="horizontal" router class="nav-menu">
            <el-menu-item index="/home">首页</el-menu-item>
            <el-menu-item index="/assessment">智能测评</el-menu-item>
            <el-menu-item index="/career">职业匹配</el-menu-item>
            <el-menu-item index="/learning">学习规划</el-menu-item>
            <el-menu-item index="/about">关于我们</el-menu-item>
          </el-menu>
        </div>
        
        <div class="user-section">
          <template v-if="username">
            <el-dropdown>
              <span class="user-dropdown">
                <el-avatar :size="32" :src="userAvatar" class="user-avatar" />
                <span class="user-name">{{ username }}</span>
                <el-icon class="dropdown-icon">
                  <arrow-down />
                </el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="gotoDashboard">个人中心</el-dropdown-item>
                  <el-dropdown-item @click="gotoProfile">修改资料</el-dropdown-item>
                  <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <div v-else class="auth-buttons">
            <el-button type="primary" @click="gotoLogin" class="login-btn">登录</el-button>
            <el-button type="success" @click="gotoRegister" class="register-btn">免费注册</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 主要内容区域 -->
    <main class="main-content">
      <!-- 英雄区域 -->
      <section class="hero-section">
        <div class="container">
          <div class="hero-content">
            <div class="hero-text">
              <h1 class="hero-title">AI驱动的职业规划新时代</h1>
              <p class="hero-subtitle">基于大模型的认知计算与个性化职业路径规划系统</p>
              <p class="hero-description">
                CogMirror 利用人工智能技术，为您提供从职业测评、能力画像、职业匹配到学习规划的一站式解决方案
              </p>
              <div class="hero-actions">
                <el-button type="primary" size="large" @click="startFreeAssessment" class="hero-btn">
                  开始免费测评
                </el-button>
                <el-button size="large" @click="watchDemo" class="hero-btn demo-btn">
                  观看演示视频
                </el-button>
              </div>
              <div class="hero-stats">
                <div class="stat-item">
                  <span class="stat-number">10,000+</span>
                  <span class="stat-label">用户已使用</span>
                </div>
                <div class="stat-item">
                  <span class="stat-number">98%</span>
                  <span class="stat-label">用户满意度</span>
                </div>
                <div class="stat-item">
                  <span class="stat-number">50+</span>
                  <span class="stat-label">职业方向覆盖</span>
                </div>
              </div>
            </div>
            <div class="hero-image">
              <img :src="logoImg" alt="CogMirror AI" />
            </div>
          </div>
        </div>
      </section>

      <!-- 功能介绍 -->
      <section class="features-section">
        <div class="container">
          <div class="section-header">
            <h2 class="section-title">核心功能</h2>
            <p class="section-subtitle">探索CogMirror如何改变您的职业发展路径</p>
          </div>
          <div class="features-grid">
            <div v-for="feature in features" :key="feature.id" class="feature-card">
              <div class="feature-icon">
                <el-icon :size="28"><component :is="feature.icon" /></el-icon>
              </div>
              <h3 class="feature-title">{{ feature.title }}</h3>
              <p class="feature-description">{{ feature.description }}</p>
              <el-button link @click="gotoFeature(feature.route)" class="feature-link">
                立即体验 →
              </el-button>
            </div>
          </div>
        </div>
      </section>

      <!-- 使用流程 -->
      <section class="workflow-section">
        <div class="container">
          <div class="section-header">
            <h2 class="section-title">使用流程</h2>
            <p class="section-subtitle">只需四步，开启您的职业规划之旅</p>
          </div>
          <div class="workflow-steps">
            <div v-for="step in workflowSteps" :key="step.id" class="step-item">
              <div class="step-number">{{ step.number }}</div>
              <div class="step-content">
                <h4 class="step-title">{{ step.title }}</h4>
                <p class="step-description">{{ step.description }}</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 用户反馈 -->
      <section class="testimonials-section">
        <div class="container">
          <div class="section-header">
            <h2 class="section-title">用户反馈</h2>
            <p class="section-subtitle">听听他们怎么说</p>
          </div>
          <div class="testimonials-grid">
            <div v-for="testimonial in testimonials" :key="testimonial.id" class="testimonial-card">
              <div class="testimonial-header">
                <el-avatar :size="48" :src="testimonial.avatar" />
                <div class="user-info">
                  <h4 class="user-name">{{ testimonial.name }}</h4>
                  <p class="user-role">{{ testimonial.role }}</p>
                </div>
              </div>
              <div class="testimonial-content">
                <p>"{{ testimonial.content }}"</p>
              </div>
              <div class="testimonial-rating">
                <el-rate v-model="testimonial.rating" disabled show-score text-color="#ff9900" />
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- CTA区域 -->
      <section class="cta-section">
        <div class="container">
          <div class="cta-content">
            <h2 class="cta-title">立即开启您的职业规划之旅</h2>
            <p class="cta-description">加入10,000+用户，体验AI赋能的职业发展新方式</p>
            <div class="cta-actions">
              <el-button type="primary" size="large" @click="gotoRegister" class="cta-btn">
                免费注册试用
              </el-button>
              <el-button size="large" @click="contactUs" class="cta-btn secondary-btn">
                联系我们
              </el-button>
            </div>
          </div>
        </div>
      </section>
    </main>

    <!-- 底部信息 -->
    <footer class="main-footer">
      <div class="container">
        <div class="footer-content">
          <div class="footer-logo">
            <el-icon :size="26" color="#60a5fa"><MagicStick /></el-icon>
            <h4 class="footer-title">CogMirror AI</h4>
            <p class="footer-description">AI赋能的职业规划系统</p>
          </div>
          <div class="footer-links">
            <div class="link-group">
              <h5>产品</h5>
              <ul>
                <li><a href="#" @click.prevent="gotoFeature('assessment')">智能测评</a></li>
                <li><a href="#" @click.prevent="gotoFeature('career')">职业匹配</a></li>
                <li><a href="#" @click.prevent="gotoFeature('learning')">学习规划</a></li>
                <li><a href="#" @click.prevent="gotoFeature('dashboard')">成长跟踪</a></li>
              </ul>
            </div>
            <div class="link-group">
              <h5>资源</h5>
              <ul>
                <li><a href="#" @click.prevent="gotoHelp">帮助中心</a></li>
                <li><a href="#" @click.prevent="gotoBlog">博客</a></li>
                <li><a href="#" @click.prevent="gotoAPI">API文档</a></li>
                <li><a href="#" @click.prevent="gotoDocumentation">使用文档</a></li>
              </ul>
            </div>
            <div class="link-group">
              <h5>公司</h5>
              <ul>
                <li><a href="#" @click.prevent="gotoAbout">关于我们</a></li>
                <li><a href="#" @click.prevent="contactUs">联系我们</a></li>
                <li><a href="#" @click.prevent="gotoJoin">加入我们</a></li>
                <li><a href="#" @click.prevent="gotoPrivacy">隐私政策</a></li>
              </ul>
            </div>
          </div>
        </div>
        <div class="footer-bottom">
          <p>© {{ currentYear }} CogMirror AI 版权所有</p>
          <div class="footer-social">
            <a href="#" class="social-link">微信</a>
            <a href="#" class="social-link">微博</a>
            <a href="#" class="social-link">LinkedIn</a>
            <a href="#" class="social-link">GitHub</a>
          </div>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowDown, MagicStick, Compass, Reading, TrendCharts } from '@element-plus/icons-vue'
import logoImg from '../assets/logo.png'
import defaultAvatar from '../assets/images/avater.jpg'

const router = useRouter()

// 用户信息
const username = ref(localStorage.getItem('username') || '')
const userAvatar = ref(defaultAvatar)

// 功能列表 - 4个功能，正好一排四个
const features = ref([
  {
    id: 1,
    icon: MagicStick,
    title: '智能测评',
    description: '通过AI对话深度分析您的兴趣、能力和价值观，生成全面的个人能力画像',
    route: '/assessment'
  },
  {
    id: 2,
    icon: Compass,
    title: '职业匹配',
    description: '基于知识图谱智能匹配适合的职业方向，展示技能差距和发展路径',
    route: '/career'
  },
  {
    id: 3,
    icon: Reading,
    title: '学习规划',
    description: '生成个性化的学习计划，推荐相关课程资源，跟踪学习进度',
    route: '/learning'
  },
  {
    id: 4,
    icon: TrendCharts,
    title: '成长跟踪',
    description: '定期评估成长进度，动态调整发展建议，实现持续进步',
    route: '/dashboard'
  }
])

// 使用流程步骤
const workflowSteps = ref([
  {
    id: 1,
    number: '01',
    title: 'AI对话测评',
    description: '通过自然对话完成能力、性格、兴趣的深度评估'
  },
  {
    id: 2,
    number: '02',
    title: '生成能力画像',
    description: 'AI生成详细的个人能力报告，包含多维度的分析解读'
  },
  {
    id: 3,
    number: '03',
    title: '智能职业匹配',
    description: '基于能力画像匹配适合的职业方向，分析技能差距'
  },
  {
    id: 4,
    number: '04',
    title: '个性化学习规划',
    description: '生成定制化的学习路径，推荐资源，跟踪学习进度'
  }
])

// 用户评价
const testimonials = ref([
  {
    id: 1,
    name: '张明',
    role: '计算机专业大四学生',
    avatar: defaultAvatar,
    content: 'CogMirror帮我找到了真正适合的职业方向，AI顾问的指导非常专业！',
    rating: 5
  },
  {
    id: 2,
    name: '李娜',
    role: '职场新人（工作1年）',
    avatar: defaultAvatar,
    content: '系统的职业路径规划让我明确了发展方向，学习资源推荐非常精准！',
    rating: 4.5
  },
  {
    id: 3,
    name: '王涛',
    role: '某科技公司HR总监',
    avatar: defaultAvatar,
    content: '我们为员工采购了企业版，员工的职业发展计划完成率大幅提升。',
    rating: 5
  }
])

// 计算当前年份
const currentYear = computed(() => new Date().getFullYear())

// 导航方法
const gotoLogin = () => {
  router.push('/login')
}

const gotoRegister = () => {
  router.push('/register')
}

const gotoDashboard = () => {
  router.push('/dashboard')
}

const gotoProfile = () => {
  router.push('/profile')
}

const gotoFeature = (route) => {
  router.push(route)
}

const gotoAbout = () => {
  router.push('/about')
}

const gotoHelp = () => {
  router.push('/help')
}

const gotoBlog = () => {
  router.push('/blog')
}

const gotoAPI = () => {
  router.push('/api-docs')
}

const gotoJoin = () => {
  router.push('/join')
}

const gotoDocumentation = () => {
  router.push('/docs')
}

const gotoPrivacy = () => {
  router.push('/privacy')
}

// 功能方法
const logout = () => {
  localStorage.removeItem('username')
  localStorage.removeItem('role')
  localStorage.removeItem('token')
  username.value = ''
  router.push('/login')
}

const startFreeAssessment = () => {
  if (username.value) {
    router.push('/assessment')
  } else {
    router.push('/login')
  }
}

const watchDemo = () => {
  // 打开演示视频
  window.open('https://example.com/demo', '_blank')
}

const contactUs = () => {
  router.push('/contact')
}

// 初始化
onMounted(() => {
  // 这里可以添加页面加载后的初始化逻辑
  console.log('首页加载完成')
})
</script>

<style scoped>
/* 基础重置 */
.home-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  width: 100%;
  box-sizing: border-box;
}

/* ========== 修复头部导航 ========== */
.header-container {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 1000;
  width: 100%;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

/* Logo区域 */
.logo-section {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.logo-text {
  margin: 0;
  font-size: 20px;
  font-weight: bold;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

/* 导航菜单区域 - 修复关键 */
.nav-section {
  flex: 1;
  min-width: 0;
  margin: 0 20px;
  overflow: hidden;
}

.nav-menu {
  border-bottom: none;
  height: 64px;
  display: flex;
  justify-content: center;
}

/* 修复Element Plus菜单样式 */
:deep(.el-menu--horizontal) {
  border-bottom: none !important;
}

:deep(.el-menu--horizontal > .el-menu-item) {
  height: 64px;
  line-height: 64px;
  padding: 0 16px !important;
  color: #666;
  font-weight: 500;
  border-bottom: 3px solid transparent;
  white-space: nowrap;
}

:deep(.el-menu--horizontal > .el-menu-item.is-active) {
  color: #409eff;
  border-bottom-color: #409eff;
  background: transparent !important;
}

:deep(.el-menu--horizontal > .el-menu-item:hover) {
  color: #409eff;
  background: transparent !important;
}

/* 用户区域 - 修复按钮显示 */
.user-section {
  flex-shrink: 0;
  min-width: 180px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

/* 登录/注册按钮 */
.auth-buttons {
  display: flex;
  gap: 10px;
  align-items: center;
}

.login-btn,
.register-btn {
  height: 36px;
  padding: 0 16px !important;
  font-size: 14px;
  font-weight: 500;
  border-radius: 6px;
  white-space: nowrap;
}

.login-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
}

.login-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
}

.register-btn {
  background: linear-gradient(135deg, #26d0ce 0%, #1a2980 100%);
  border: none;
}

.register-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
}

/* 用户信息 */
.user-dropdown {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.3s;
}

.user-dropdown:hover {
  background-color: #f5f7fa;
}

.user-avatar {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
}

.user-name {
  font-weight: 500;
  color: #333;
  white-space: nowrap;
}

.dropdown-icon {
  color: #999;
}

/* ========== 主要内容区域 ========== */
.main-content {
  flex: 1;
}

/* 英雄区域 */
.hero-section {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 80px 0;
}

.hero-content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 60px;
  align-items: center;
}

.hero-text {
  padding-right: 20px;
}

.hero-title {
  font-size: 48px;
  font-weight: bold;
  margin-bottom: 20px;
  line-height: 1.2;
}

.hero-subtitle {
  font-size: 20px;
  opacity: 0.9;
  margin-bottom: 24px;
}

.hero-description {
  font-size: 16px;
  opacity: 0.8;
  margin-bottom: 32px;
  line-height: 1.6;
}

.hero-actions {
  display: flex;
  gap: 16px;
  margin-bottom: 48px;
}

.hero-btn {
  padding: 16px 32px;
  font-size: 16px;
  font-weight: 500;
  border-radius: 8px;
}

.hero-btn.demo-btn {
  background: rgba(255, 255, 255, 0.1);
  border: 2px solid white;
  color: white;
}

.hero-btn.demo-btn:hover {
  background: white;
  color: #1a2980;
}

.hero-stats {
  display: flex;
  gap: 48px;
}

.stat-item {
  display: flex;
  flex-direction: column;
}

.stat-number {
  font-size: 32px;
  font-weight: bold;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  opacity: 0.8;
}

.hero-image img {
  width: 100%;
  max-width: 500px;
  border-radius: 12px;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.2);
  display: block;
}

/* 功能区域 */
.features-section,
.workflow-section,
.testimonials-section {
  padding: 80px 0;
}

.section-header {
  text-align: center;
  margin-bottom: 48px;
}

.section-title {
  font-size: 36px;
  font-weight: bold;
  color: #1a2980;
  margin-bottom: 16px;
}

.section-subtitle {
  font-size: 18px;
  color: #666;
  max-width: 600px;
  margin: 0 auto;
}

/* 功能卡片 - 修改为一排四个 */
.features-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr); /* 改为4列 */
  gap: 24px;
}

.feature-card {
  background: white;
  padding: 32px;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  transition: transform 0.3s, box-shadow 0.3s;
  text-align: center;
  display: flex;
  flex-direction: column;
  height: 100%;
}

.feature-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.12);
}

.feature-icon {
  font-size: 48px;
  margin-bottom: 20px;
  color: #409eff;
  flex-shrink: 0;
}

.feature-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #333;
  flex-shrink: 0;
}

.feature-description {
  color: #666;
  line-height: 1.6;
  margin-bottom: 20px;
  flex-grow: 1; /* 让描述部分占据剩余空间 */
}

.feature-link {
  color: #409eff;
  font-weight: 500;
  flex-shrink: 0;
}

/* 工作流程 */
.workflow-steps {
  display: grid;
  grid-template-columns: repeat(4, 1fr); /* 改为4列 */
  gap: 32px;
}

.step-item {
  display: flex;
  align-items: flex-start;
  gap: 20px;
}

.step-number {
  width: 60px;
  height: 60px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: bold;
  flex-shrink: 0;
}

.step-content {
  flex: 1;
}

.step-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 8px;
  color: #333;
}

.step-description {
  color: #666;
  line-height: 1.6;
}

/* 用户评价 */
.testimonials-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.testimonial-card {
  background: white;
  padding: 32px;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  height: 100%;
}

.testimonial-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  flex-shrink: 0;
}

.user-info {
  flex: 1;
}

.user-name {
  font-size: 16px;
  font-weight: 600;
  margin: 0;
  color: #333;
}

.user-role {
  font-size: 14px;
  color: #666;
  margin: 4px 0 0;
}

.testimonial-content {
  color: #666;
  line-height: 1.6;
  margin-bottom: 20px;
  font-style: italic;
  flex-grow: 1; /* 让内容占据剩余空间 */
}

.testimonial-rating {
  flex-shrink: 0;
}

/* CTA区域 */
.cta-section {
  padding: 80px 0;
}

.cta-content {
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  border-radius: 24px;
  padding: 60px;
  text-align: center;
}

.cta-title {
  font-size: 36px;
  font-weight: bold;
  margin-bottom: 16px;
  color: #1a2980;
}

.cta-description {
  font-size: 18px;
  color: #666;
  margin-bottom: 32px;
}

.cta-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
}

.cta-btn {
  padding: 16px 40px;
  font-size: 16px;
  font-weight: 500;
}

.cta-btn.secondary-btn {
  background: white;
  color: #409eff;
  border: 2px solid #409eff;
}

/* ========== 修复底部 ========== */
.main-footer {
  background: #1a2980;
  color: white;
  padding: 60px 0 24px;
  margin-top: auto;
  width: 100%;
}

.footer-content {
  display: grid;
  grid-template-columns: 1fr 2fr;
  gap: 60px;
  margin-bottom: 48px;
}

.footer-logo {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.footer-title {
  margin: 0;
  font-size: 24px;
  font-weight: bold;
  color: white;
}

.footer-description {
  opacity: 0.8;
  margin: 0;
  color: rgba(255, 255, 255, 0.9);
}

.footer-links {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 40px;
}

.link-group h5 {
  margin: 0 0 20px 0;
  font-size: 16px;
  font-weight: 600;
  color: white;
}

.link-group ul {
  list-style: none;
  padding: 0;
  margin: 0;
}

.link-group li {
  margin-bottom: 12px;
}

.link-group a {
  color: rgba(255, 255, 255, 0.8);
  text-decoration: none;
  transition: color 0.3s;
}

.link-group a:hover {
  color: white;
  text-decoration: underline;
}

.footer-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 24px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.footer-bottom p {
  margin: 0;
  opacity: 0.8;
  color: white;
}

.footer-social {
  display: flex;
  gap: 16px;
}

.social-link {
  color: white;
  opacity: 0.8;
  transition: opacity 0.3s;
  text-decoration: none;
  font-size: 20px;
}

.social-link:hover {
  opacity: 1;
}

/* ========== 响应式设计 ========== */
@media (max-width: 1200px) {
  .features-grid,
  .workflow-steps {
    grid-template-columns: repeat(2, 1fr); /* 中等屏幕显示2列 */
  }
  
  .testimonials-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 992px) {
  .hero-content {
    grid-template-columns: 1fr;
    text-align: center;
    gap: 40px;
  }
  
  .hero-stats {
    justify-content: center;
  }
  
  .footer-content {
    grid-template-columns: 1fr;
    gap: 40px;
  }
  
  .footer-links {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .header-content {
    padding: 0 15px;
    flex-wrap: wrap;
    height: auto;
    padding: 10px 0;
  }
  
  .logo-section {
    order: 1;
    flex: 0 0 auto;
  }
  
  .nav-section {
    order: 3;
    flex: 0 0 100%;
    margin: 10px 0 0;
    overflow-x: auto;
  }
  
  .user-section {
    order: 2;
    flex: 0 0 auto;
    min-width: auto;
  }
  
  .nav-menu {
    justify-content: flex-start;
    overflow-x: auto;
    white-space: nowrap;
  }
  
  .hero-title {
    font-size: 36px;
  }
  
  .hero-actions {
    flex-direction: column;
    align-items: center;
  }
  
  .hero-btn {
    width: 100%;
    max-width: 300px;
  }
  
  .features-grid,
  .workflow-steps,
  .testimonials-grid {
    grid-template-columns: 1fr; /* 小屏幕显示1列 */
  }
  
  .cta-content {
    padding: 40px 20px;
  }
  
  .cta-actions {
    flex-direction: column;
    align-items: center;
  }
  
  .cta-btn {
    width: 100%;
    max-width: 300px;
  }
  
  .footer-links {
    grid-template-columns: 1fr;
  }
  
  .footer-bottom {
    flex-direction: column;
    gap: 16px;
    text-align: center;
  }
}

@media (min-width: 769px) and (max-width: 1024px) {
  /* 平板设备保持2列布局 */
  .features-grid,
  .workflow-steps {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (min-width: 1025px) {
  /* 桌面设备保持4列布局 */
  .features-grid,
  .workflow-steps {
    grid-template-columns: repeat(4, 1fr);
  }
  
  .testimonials-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 480px) {
  .container {
    padding: 0 15px;
  }
  
  .hero-section,
  .features-section,
  .workflow-section,
  .testimonials-section,
  .cta-section {
    padding: 60px 0;
  }
  
  .hero-title {
    font-size: 28px;
  }
  
  .hero-subtitle {
    font-size: 16px;
  }
  
  .section-title {
    font-size: 28px;
  }
  
  .cta-title {
    font-size: 28px;
  }
  
  .auth-buttons {
    gap: 6px;
  }
  
  .login-btn,
  .register-btn {
    padding: 0 12px !important;
    font-size: 12px;
    height: 32px;
  }
  
  .feature-card,
  .testimonial-card {
    padding: 20px;
  }
}
</style>