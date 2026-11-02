<template>
  <div class="login-page">
    <!-- 背景装饰元素 -->
    <div class="background-decor">
      <div class="decor-circle circle-1"></div>
      <div class="decor-circle circle-2"></div>
      <div class="decor-circle circle-3"></div>
      <div class="decor-gradient gradient-1"></div>
      <div class="decor-gradient gradient-2"></div>
    </div>

    <!-- 顶部导航栏（与首页一致） -->
    <div class="header-container">
      <div class="header-content">
        <div class="logo-section">
          <span class="iconify text-blue-600 text-2xl" data-icon="carbon:ai"></span>
          <h3 class="logo-text">CogMirror AI</h3>
        </div>
        
        <div class="nav-section">
          <el-menu mode="horizontal" router class="nav-menu">
            <el-menu-item index="/start">首页</el-menu-item>
            <el-menu-item index="/assessment">智能测评</el-menu-item>
            <el-menu-item index="/career">职业匹配</el-menu-item>
            <el-menu-item index="/learning">学习规划</el-menu-item>
            <el-menu-item index="/about">关于我们</el-menu-item>
          </el-menu>
        </div>
        
        <div class="user-section">
          <div class="auth-buttons">
            <el-button type="primary" @click="gotoLogin" class="login-btn">登录</el-button>
            <el-button type="success" @click="gotoRegister" class="register-btn">免费注册</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 登录卡片区域 -->
    <div class="login-container">
      <div class="login-content">
        <!-- 左侧介绍区域 -->
        <div class="login-info">
          <div class="info-content">
            <div class="info-header">
              <h1 class="info-title">欢迎回到 CogMirror</h1>
              <p class="info-subtitle">继续您的职业规划之旅</p>
            </div>
            
            <div class="info-features">
              <div class="feature-item">
                <span class="feature-icon">
                  <span class="iconify" data-icon="carbon:ai-status"></span>
                </span>
                <div class="feature-text">
                  <h4>智能AI测评</h4>
                  <p>深度分析您的职业兴趣和能力</p>
                </div>
              </div>
              
              <div class="feature-item">
                <span class="feature-icon">
                  <span class="iconify" data-icon="carbon:roadmap"></span>
                </span>
                <div class="feature-text">
                  <h4>个性化路径规划</h4>
                  <p>为您量身定制职业发展路线</p>
                </div>
              </div>
              
              <div class="feature-item">
                <span class="feature-icon">
                  <span class="iconify" data-icon="carbon:data-structured"></span>
                </span>
                <div class="feature-text">
                  <h4>实时学习跟踪</h4>
                  <p>监控您的成长进度和技能提升</p>
                </div>
              </div>
            </div>
            
            <div class="info-stats">
              <div class="stat-item">
                <span class="stat-number">10,000+</span>
                <span class="stat-label">用户信任我们</span>
              </div>
              <div class="stat-item">
                <span class="stat-number">98%</span>
                <span class="stat-label">用户满意度</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧登录表单 -->
        <div class="login-form-container">
          <el-card class="login-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <div class="header-logo">
                  <span class="iconify text-blue-600 text-3xl" data-icon="carbon:ai"></span>
                  <h3 class="header-title">登录 CogMirror</h3>
                </div>
                <p class="header-subtitle">请输入您的账号信息继续</p>
              </div>
            </template>

            <div class="form-content">
              <div class="form-group">
                <div class="input-label">
                  <el-icon><User /></el-icon>
                  <label>用户名</label>
                </div>
                <el-input 
                  v-model="username" 
                  placeholder="请输入用户名"
                  size="large"
                  class="custom-input"
                />
              </div>
            
              <div class="form-group">
                <div class="input-label">
                  <el-icon><Lock /></el-icon>
                  <label>密码</label>
                </div>
                <el-input 
                  v-model="password" 
                  type="password"
                  placeholder="请输入密码"
                  size="large"
                  class="custom-input"
                  show-password
                />
              </div>

              <div class="form-options">
                <el-checkbox v-model="rememberMe">记住我</el-checkbox>
                <a href="#" class="forgot-password" @click.prevent="handleForgotPassword">忘记密码？</a>
              </div>

              <el-button 
                type="primary" 
                size="large" 
                @click="login"
                class="login-button"
                :loading="loading"
              >
                {{ loading ? '登录中...' : '登录' }}
              </el-button>

              <div class="social-login">
                <div class="divider">
                  <span class="divider-text">或使用其他方式登录</span>
                </div>
                
                <div class="social-buttons">
                  <el-button class="social-btn wechat-btn">
                    <span class="iconify" data-icon="carbon:logo-wechat"></span>
                    微信登录
                  </el-button>
                  <el-button class="social-btn github-btn">
                    <span class="iconify" data-icon="carbon:logo-github"></span>
                    GitHub登录
                  </el-button>
                </div>
              </div>

              <div class="register-link">
                还没有账号？
                <a href="#" @click.prevent="gotoRegister" class="register-text">立即注册</a>
              </div>
            </div>
          </el-card>
          
          <!-- 底部协议 -->
          <div class="agreement">
            登录即表示您同意我们的
            <a href="#" @click.prevent="gotoTerms">服务条款</a>
            和
            <a href="#" @click.prevent="gotoPrivacy">隐私政策</a>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部信息 -->
    <footer class="login-footer">
      <div class="container">
        <p>© {{ currentYear }} CogMirror AI 版权所有</p>
        <div class="footer-links">
          <a href="#" @click.prevent="gotoHelp">帮助中心</a>
          <a href="#" @click.prevent="gotoContact">联系我们</a>
          <a href="#" @click.prevent="gotoAbout">关于我们</a>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'

const router = useRouter()

// 表单数据
const username = ref('')
const password = ref('')
const avatar = ref('')
const rememberMe = ref(false)
const loading = ref(false)
const role = ref('user')

// 当前年份
const currentYear = computed(() => new Date().getFullYear())

// 登录函数（保持原有逻辑）
// 登录函数（修复后 - 使用POST方法并正确处理中文字符编码）
function login() {
  if (!username.value.trim() || !password.value.trim()) {
    ElMessage.warning('请输入用户名和密码')
    return
  }

  loading.value = true

  // 使用POST方法发送JSON数据，axios会自动处理字符编码
  axios({
    method: 'post',
    url: 'http://127.0.0.1:8080/logincommit1',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8'
    },
    data: {
      username: username.value,
      password: password.value
    }
  }).then(res => {
    loading.value = false

    // 请求成功
    if (res.data.code == 0) {
      const userData = res.data.data
      console.log('登录返回的完整数据:', userData)
      console.log('user_id字段:', userData.user_id)
      role.value = userData.role

      // 关键：拼接后端地址 + 头像相对路径
      const baseUrl = 'http://127.0.0.1:8080' // 后端服务器地址
      const fullAvatarUrl = userData.avatar ? baseUrl + userData.avatar : 'https://picsum.photos/id/1005/40/40'

      localStorage.setItem('username', userData.username)
      localStorage.setItem('avatar', fullAvatarUrl)
      localStorage.setItem('role', userData.role)
      // 与 setupAxios 拦截器一致：受保护接口依赖 Authorization: Bearer <token>
      const jwt = userData.token || userData.accessToken
      if (jwt) {
        localStorage.setItem('token', jwt)
      } else {
        console.warn('登录响应未包含 token，后续接口可能 401')
      }

      // 每次登录都清理当前用户的任务缓存（确保数据是最新的，不残留旧的错误缓存）
      localStorage.removeItem(`ai_learning_tasks_v2_${userData.username}`)
      localStorage.removeItem(`ai_learning_tasks_done_v2_${userData.username}`)
      localStorage.removeItem(`current_learning_task_${userData.username}`)

      // 切换用户时清理旧用户缓存
      const prevUsername = localStorage.getItem('_prev_username')
      if (prevUsername && prevUsername !== userData.username) {
        localStorage.removeItem(`ai_learning_tasks_v2_${prevUsername}`)
        localStorage.removeItem(`ai_learning_tasks_done_v2_${prevUsername}`)
        localStorage.removeItem(`current_learning_task_${prevUsername}`)
        localStorage.removeItem(`favorites_${prevUsername}`)
        localStorage.removeItem(`assessment_dim_scores_${prevUsername}`)
        localStorage.removeItem(`new_user_guide_${prevUsername}`)
      }
      localStorage.setItem('_prev_username', userData.username)

      // 兼容处理：user_id 可能为 0（如果没返回）或其他情况
      const userId = userData.user_id || userData.id || null
      if (userId) {
        localStorage.setItem('userId', userId) // 存储用户ID
        console.log('登录成功，用户ID:', userId)
      } else {
        console.error('警告：后端未返回用户ID，userData:', userData)
      }

      if (role.value == '用户' || role.value == '普通用户' || !role.value || role.value == 'null') {
        router.push('/userhome')
      } else {
        router.push('/body')
      }
      ElMessage.success('登录成功！')
    } else {
      ElMessage.error(res.data.msg || '用户名或密码错误')
    }
  }).catch(err => {
    loading.value = false;
    ElMessage.error('服务器错误，请稍后重试');
    console.error('登录失败：', err);
  })
}
// 导航方法
const gotoLogin = () => {
  router.push('/login')
}

const gotoRegister = () => {
  router.push('/register')
}

const gotoHome = () => {
  router.push('/home')
}

const gotoHelp = () => {
  router.push('/help')
}

const gotoContact = () => {
  router.push('/contact')
}

const gotoAbout = () => {
  router.push('/about')
}

const gotoTerms = () => {
  router.push('/terms')
}

const gotoPrivacy = () => {
  router.push('/privacy')
}

const handleForgotPassword = () => {
  ElMessage.info('请联系管理员重置密码')
}
</script>

<style scoped>
/* 所有的CSS代码保持不变，以下是完整的CSS */
.login-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  position: relative;
  overflow-x: hidden;
}

/* 背景装饰 */
.background-decor {
  position: absolute;
  width: 100%;
  height: 100%;
  z-index: 0;
  overflow: hidden;
}

.decor-circle {
  position: absolute;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
}

.circle-1 {
  width: 300px;
  height: 300px;
  top: 10%;
  left: -150px;
}

.circle-2 {
  width: 200px;
  height: 200px;
  bottom: 20%;
  right: -100px;
}

.circle-3 {
  width: 150px;
  height: 150px;
  top: 40%;
  right: 10%;
}

.decor-gradient {
  position: absolute;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.03) 0%, rgba(38, 208, 206, 0.03) 100%);
}

.gradient-1 {
  width: 400px;
  height: 400px;
  bottom: -200px;
  left: -200px;
}

.gradient-2 {
  width: 350px;
  height: 350px;
  top: -150px;
  right: -150px;
}

/* 头部导航 */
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

.user-section {
  flex-shrink: 0;
  min-width: 180px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.auth-buttons {
  display: flex;
  gap: 10px;
  align-items: center;
}

.login-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  color: white;
}

.register-btn {
  background: linear-gradient(135deg, #26d0ce 0%, #1a2980 100%);
  border: none;
  color: white;
}

/* 登录容器 */
.login-container {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  position: relative;
  z-index: 1;
}

.login-content {
  max-width: 1200px;
  width: 100%;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 60px;
  align-items: center;
}

/* 左侧介绍区域 */
.login-info {
  padding-right: 40px;
}

.info-content {
  display: flex;
  flex-direction: column;
  gap: 40px;
}

.info-header {
  margin-bottom: 20px;
}

.info-title {
  font-size: 36px;
  font-weight: bold;
  margin-bottom: 12px;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.info-subtitle {
  font-size: 18px;
  color: #666;
  line-height: 1.6;
}

.info-features {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.feature-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 16px;
  background: rgba(255, 255, 255, 0.8);
  border-radius: 12px;
  border: 1px solid rgba(64, 158, 255, 0.1);
  transition: transform 0.3s, box-shadow 0.3s;
}

.feature-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
}

.feature-icon {
  font-size: 24px;
  color: #409eff;
  flex-shrink: 0;
}

.feature-text h4 {
  margin: 0 0 6px 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.feature-text p {
  margin: 0;
  font-size: 14px;
  color: #666;
  line-height: 1.5;
}

.info-stats {
  display: flex;
  gap: 40px;
}

.stat-item {
  display: flex;
  flex-direction: column;
}

.stat-number {
  font-size: 28px;
  font-weight: bold;
  color: #1a2980;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

/* 右侧登录表单 */
.login-form-container {
  position: relative;
}

.login-card {
  background: white;
  border: none;
  border-radius: 20px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

:deep(.el-card__header) {
  border-bottom: none;
  padding: 40px 40px 20px;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
}

.card-header {
  text-align: center;
}

.header-logo {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.header-title {
  margin: 0;
  font-size: 24px;
  font-weight: bold;
  color: #1a2980;
}

.header-subtitle {
  margin: 0;
  color: #666;
  font-size: 14px;
}

.form-content {
  padding: 0 40px 40px;
}

.form-group {
  margin-bottom: 24px;
}

.input-label {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.input-label label {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.input-label .el-icon {
  color: #409eff;
  font-size: 16px;
}

.custom-input {
  width: 100%;
}

:deep(.el-input__wrapper) {
  border-radius: 10px;
  border: 1px solid #e4e7ed;
  padding: 0 15px;
  height: 48px;
}

:deep(.el-input__wrapper:hover) {
  border-color: #409eff;
}

:deep(.el-input__wrapper.is-focus) {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.forgot-password {
  color: #409eff;
  text-decoration: none;
  font-size: 14px;
}

.forgot-password:hover {
  text-decoration: underline;
}

.login-button {
  width: 100%;
  height: 48px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 10px;
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 24px;
  transition: all 0.3s;
}

.login-button:hover {
  transform: translateY(-1px);
  box-shadow: 0 8px 20px rgba(26, 41, 128, 0.2);
}

/* 社交登录 */
.social-login {
  margin-bottom: 24px;
}

.divider {
  display: flex;
  align-items: center;
  margin: 24px 0;
}

.divider-text {
  flex: 1;
  text-align: center;
  font-size: 14px;
  color: #999;
  padding: 0 16px;
}

.divider:before,
.divider:after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e4e7ed;
}

.social-buttons {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.social-btn {
  height: 44px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.wechat-btn {
  background: #07c160;
  border-color: #07c160;
  color: white;
}

.wechat-btn:hover {
  background: #06ad56;
  border-color: #06ad56;
}

.github-btn {
  background: #24292e;
  border-color: #24292e;
  color: white;
}

.github-btn:hover {
  background: #1b1f23;
  border-color: #1b1f23;
}

/* 注册链接 */
.register-link {
  text-align: center;
  font-size: 14px;
  color: #666;
}

.register-text {
  color: #409eff;
  font-weight: 500;
  text-decoration: none;
  margin-left: 4px;
}

.register-text:hover {
  text-decoration: underline;
}

/* 协议 */
.agreement {
  margin-top: 20px;
  text-align: center;
  font-size: 12px;
  color: #999;
}

.agreement a {
  color: #409eff;
  text-decoration: none;
}

.agreement a:hover {
  text-decoration: underline;
}

/* 底部 */
.login-footer {
  background: #1a2980;
  color: white;
  padding: 24px 20px;
  text-align: center;
}

.login-footer .container {
  max-width: 1200px;
  margin: 0 auto;
}

.login-footer p {
  margin: 0 0 12px 0;
  opacity: 0.8;
}

.footer-links {
  display: flex;
  justify-content: center;
  gap: 24px;
}

.footer-links a {
  color: rgba(255, 255, 255, 0.8);
  text-decoration: none;
  font-size: 14px;
}

.footer-links a:hover {
  color: white;
  text-decoration: underline;
}

/* 响应式设计 */
@media (max-width: 992px) {
  .login-content {
    grid-template-columns: 1fr;
    gap: 40px;
  }
  
  .login-info {
    padding-right: 0;
    text-align: center;
  }
  
  .info-stats {
    justify-content: center;
  }
}

@media (max-width: 768px) {
  .header-content {
    flex-wrap: wrap;
    height: auto;
    padding: 10px 15px;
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
  
  .login-container {
    padding: 40px 15px;
  }
  
  .info-title {
    font-size: 28px;
  }
  
  :deep(.el-card__header) {
    padding: 30px 20px 15px;
  }
  
  .form-content {
    padding: 0 20px 30px;
  }
  
  .social-buttons {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .info-stats {
    flex-direction: column;
    gap: 20px;
  }
  
  .footer-links {
    flex-direction: column;
    gap: 12px;
  }
}
</style>