<template>
  <div class="register-page">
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
            <el-menu-item index="/home">首页</el-menu-item>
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

    <!-- 注册容器区域 -->
    <div class="register-container">
      <div class="register-content">
        <!-- 左侧介绍区域 -->
        <div class="register-info">
          <div class="info-content">
            <div class="info-header">
              <h1 class="info-title">加入 CogMirror</h1>
              <p class="info-subtitle">开启您的职业规划之旅</p>
            </div>
            
            <div class="info-features">
              <div class="feature-item">
                <span class="feature-icon">
                  <span class="iconify" data-icon="carbon:ai-status"></span>
                </span>
                <div class="feature-text">
                  <h4>智能AI测评</h4>
                  <p>获得专业的职业能力评估报告</p>
                </div>
              </div>
              
              <div class="feature-item">
                <span class="feature-icon">
                  <span class="iconify" data-icon="carbon:roadmap"></span>
                </span>
                <div class="feature-text">
                  <h4>个性化发展路径</h4>
                  <p>为您量身定制职业发展计划</p>
                </div>
              </div>
              
              <div class="feature-item">
                <span class="feature-icon">
                  <span class="iconify" data-icon="carbon:data-structured"></span>
                </span>
                <div class="feature-text">
                  <h4>海量学习资源</h4>
                  <p>获取匹配您技能提升的学习内容</p>
                </div>
              </div>
            </div>
            
            <div class="info-stats">
              <div class="stat-item">
                <span class="stat-number">10,000+</span>
                <span class="stat-label">用户已加入</span>
              </div>
              <div class="stat-item">
                <span class="stat-number">98%</span>
                <span class="stat-label">用户满意度</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧注册表单 -->
        <div class="register-form-container">
          <el-card class="register-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <div class="header-logo">
                  <span class="iconify text-blue-600 text-3xl" data-icon="carbon:ai"></span>
                  <h3 class="header-title">注册新账号</h3>
                </div>
                <p class="header-subtitle">创建您的CogMirror账户</p>
              </div>
            </template>

            <div class="form-content">
              <!-- 用户名 -->
              <div class="form-group">
                <div class="input-label">
                  <el-icon><User /></el-icon>
                  <label>用户名</label>
                  <span class="required">*</span>
                </div>
                <el-input 
                  v-model="form.username" 
                  placeholder="请输入用户名（4-20位字符）"
                  size="large"
                  class="custom-input"
                  :maxlength="20"
                />
                <div class="input-hint">用于登录和显示的名称</div>
              </div>

              <!-- 密码 -->
              <div class="form-group">
                <div class="input-label">
                  <el-icon><Lock /></el-icon>
                  <label>密码</label>
                  <span class="required">*</span>
                </div>
                <el-input 
                  v-model="form.password" 
                  type="password"
                  placeholder="请输入密码（至少6位）"
                  size="large"
                  class="custom-input"
                  show-password
                  :maxlength="32"
                />
                <div class="input-hint">建议使用字母、数字和符号的组合</div>
              </div>

              <!-- 邮箱 -->
              <div class="form-group">
                <div class="input-label">
                  <el-icon><Message /></el-icon>
                  <label>邮箱地址</label>
                </div>
                <el-input 
                  v-model="form.email" 
                  placeholder="请输入邮箱（选填）"
                  size="large"
                  class="custom-input"
                />
                <div class="input-hint">用于找回密码和接收通知</div>
              </div>

              <!-- 年龄 -->
              <div class="form-group">
                <div class="input-label">
                  <el-icon><UserFilled /></el-icon>
                  <label>年龄</label>
                </div>
                <el-input 
                  v-model.number="form.age" 
                  type="number"
                  placeholder="请输入年龄（选填）"
                  size="large"
                  class="custom-input"
                  :min="1"
                  :max="120"
                />
                <div class="input-hint">帮助我们为您提供更精准的职业建议</div>
              </div>

              <!-- 协议同意 -->
              <div class="agreement-section">
                <el-checkbox v-model="agreeTerms">
                  我已阅读并同意
                  <a href="#" @click.prevent="gotoTerms" class="agreement-link">《服务条款》</a>
                  和
                  <a href="#" @click.prevent="gotoPrivacy" class="agreement-link">《隐私政策》</a>
                </el-checkbox>
              </div>

              <!-- 注册按钮 -->
              <el-button 
                type="primary" 
                size="large" 
                @click="updateperson"
                class="register-button"
                :loading="loading"
              >
                {{ loading ? '注册中...' : '立即注册' }}
              </el-button>

              <!-- 快速登录 -->
              <div class="social-login">
                <div class="divider">
                  <span class="divider-text">或使用其他方式注册</span>
                </div>
                
                <div class="social-buttons">
                  <el-button class="social-btn wechat-btn">
                    <span class="iconify" data-icon="carbon:logo-wechat"></span>
                    微信注册
                  </el-button>
                  <el-button class="social-btn github-btn">
                    <span class="iconify" data-icon="carbon:logo-github"></span>
                    GitHub注册
                  </el-button>
                </div>
              </div>

              <!-- 登录链接 -->
              <div class="login-link">
                已有账号？
                <a href="#" @click.prevent="gotoLogin" class="login-text">立即登录</a>
              </div>
            </div>
          </el-card>
          
          <!-- 安全提示 -->
          <div class="security-tips">
            <div class="tip-item">
              <el-icon><Warning /></el-icon>
              <span>我们承诺保护您的隐私，绝不会泄露您的个人信息</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部信息 -->
    <footer class="register-footer">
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
import { ref, reactive, computed } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { 
  User, 
  Lock, 
  Message, 
  UserFilled,
  Warning 
} from '@element-plus/icons-vue'

const router = useRouter()

// 表单数据
const form = reactive({
  username: '',
  password: '',
  email: '',
  age: '',
  avatar: 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'
})

// 其他状态
const agreeTerms = ref(false)
const loading = ref(false)

// 当前年份
const currentYear = computed(() => new Date().getFullYear())

// 注册函数（保持原有逻辑）
function updateperson() {
  if (loading.value) return
  // 验证表单
  if (!form.username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  
  if (!form.password.trim()) {
    ElMessage.warning('请输入密码')
    return
  }
  
  if (form.username.length < 4) {
    ElMessage.warning('用户名至少需要4个字符')
    return
  }
  
  if (form.password.length < 6) {
    ElMessage.warning('密码至少需要6个字符')
    return
  }
  
  if (form.email && !validateEmail(form.email)) {
    ElMessage.warning('请输入有效的邮箱地址')
    return
  }
  
  if (form.age && (form.age < 1 || form.age > 120)) {
    ElMessage.warning('请输入有效的年龄（1-120）')
    return
  }
  
  if (!agreeTerms.value) {
    ElMessage.warning('请同意服务条款和隐私政策')
    // return  // 已放开限制，不强制要求勾选
  }
  
  loading.value = true
  
  // 准备发送的数据
  const params = {
    username: form.username.trim(),
    password: form.password.trim(),
    email: form.email ? form.email.trim() : null,
    age: form.age || 0
  }
  
  console.log('注册参数:', params)  // 调试用
  
  axios({
    method: 'post',
    url: 'http://127.0.0.1:8080/register',
    params: params,
    headers: { 'Cache-Control': 'no-cache' }
  }).then(res => {
    loading.value = false
    
    // 注册成功跳转登录
    if (res.data.code == 0) {
      ElMessage.success('注册成功！')
      setTimeout(() => {
        router.push('/login')
      }, 1500)
    } else {
      ElMessage.error(res.data.msg || '注册失败')
    }
    
  }).catch(err => {
    loading.value = false
    ElMessage.error('服务器错误，请稍后重试')
    console.error(err)
  })
}

// 邮箱验证函数
function validateEmail(email) {
  const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  return re.test(email)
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

// 头像上传处理（保持原有逻辑）
const handlesuccess = (response, file, filelist) => {
  console.log(response)
  form.avatar = response.fileName
}
</script>

<style scoped>
/* 使用与登录页面相同的样式，只调整注册特有的部分 */
.register-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  position: relative;
  overflow-x: hidden;
}

/* 复用登录页面的背景装饰 */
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

/* 头部导航 - 复用登录页面样式 */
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

/* 注册容器 */
.register-container {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  position: relative;
  z-index: 1;
}

.register-content {
  max-width: 1200px;
  width: 100%;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 60px;
  align-items: center;
}

/* 左侧介绍区域 */
.register-info {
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

/* 右侧注册表单 */
.register-form-container {
  position: relative;
}

.register-card {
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

/* 表单内容 */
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

.input-label .required {
  color: #f56c6c;
  font-size: 14px;
  margin-left: 2px;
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

.input-hint {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
  margin-left: 4px;
}

/* 协议部分 */
.agreement-section {
  margin: 24px 0;
}

.agreement-link {
  color: #409eff;
  text-decoration: none;
}

.agreement-link:hover {
  text-decoration: underline;
}

/* 注册按钮 */
.register-button {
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

.register-button:hover {
  transform: translateY(-1px);
  box-shadow: 0 8px 20px rgba(26, 41, 128, 0.2);
}

.register-button:disabled {
  background: #c0c4cc;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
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

/* 登录链接 */
.login-link {
  text-align: center;
  font-size: 14px;
  color: #666;
  margin-top: 16px;
}

.login-text {
  color: #409eff;
  font-weight: 500;
  text-decoration: none;
  margin-left: 4px;
}

.login-text:hover {
  text-decoration: underline;
}

/* 安全提示 */
.security-tips {
  margin-top: 20px;
  padding: 16px;
  background: #f0f9ff;
  border-radius: 8px;
  border: 1px solid #e8f4ff;
}

.tip-item {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #666;
  font-size: 12px;
}

.tip-item .el-icon {
  color: #409eff;
  font-size: 14px;
}

/* 底部 */
.register-footer {
  background: #1a2980;
  color: white;
  padding: 24px 20px;
  text-align: center;
}

.register-footer .container {
  max-width: 1200px;
  margin: 0 auto;
}

.register-footer p {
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
  .register-content {
    grid-template-columns: 1fr;
    gap: 40px;
  }
  
  .register-info {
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
  
  .register-container {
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