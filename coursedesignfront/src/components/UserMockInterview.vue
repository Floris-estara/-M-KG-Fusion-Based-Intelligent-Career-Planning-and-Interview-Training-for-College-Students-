<template>
  <div class="mock-interview-page">
    <!-- 顶部导航栏 -->
    <header class="interview-header">
      <div class="header-content">
        <div class="header-left">
          <el-button @click="goBack" :icon="ArrowLeft" circle class="back-btn" />
          <div class="header-title">
            <h1>模拟面试</h1>
            <p>体验真实面试场景，提升面试技巧</p>
          </div>
        </div>
        <div class="header-right">
          <el-button @click="viewMyInterviews" :icon="Document" class="interview-history-btn">
            我的面试记录
          </el-button>
        </div>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="interview-main">
      <!-- 面试模式选择 -->
      <section class="mode-selection-section">
        <el-card class="mode-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h2 class="card-title">
                <el-icon><Switch /></el-icon>
                选择面试模式
              </h2>
            </div>
          </template>

          <div class="mode-options">
            <div
              class="mode-option"
              :class="{ selected: interviewMode === 'traditional' }"
              @click="selectInterviewMode('traditional')"
            >
              <div class="mode-icon traditional-icon">
                <el-icon :size="40"><Document /></el-icon>
              </div>
              <div class="mode-content">
                <h3>传统面试模式</h3>
                <p>基于预设题库的标准化面试，适合系统化练习和快速评估</p>
                <ul class="mode-features">
                  <li><el-icon><Check /></el-icon> 预设精选题目</li>
                  <li><el-icon><Check /></el-icon> 快速答题模式</li>
                  <li><el-icon><Check /></el-icon> 标准化评分</li>
                </ul>
              </div>
            </div>

            <div class="mode-divider">
              <span>或者选择</span>
            </div>

            <div
              class="mode-option ai-option"
              :class="{ selected: interviewMode === 'ai' }"
              @click="selectInterviewMode('ai')"
            >
              <div class="mode-badge">
                <el-icon><MagicStick /></el-icon>
                AI 智能
              </div>
              <div class="mode-icon ai-icon">
                <el-icon :size="40"><ChatDotRound /></el-icon>
              </div>
              <div class="mode-content">
                <h3>AI 对话模式</h3>
                <p>与AI面试官实时对话，获得个性化反馈和动态调整</p>
                <ul class="mode-features">
                  <li><el-icon><Check /></el-icon> 智能对话交互</li>
                  <li><el-icon><Check /></el-icon> 实时反馈建议</li>
                  <li><el-icon><Check /></el-icon> 动态调整难度</li>
                </ul>
              </div>
            </div>
          </div>
        </el-card>
      </section>
      <!-- 面试类型选择 -->
      <section class="interview-types-section">
        <el-card class="types-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h2 class="card-title">
                <el-icon><Files /></el-icon>
                选择面试类型
              </h2>
            </div>
          </template>

          <div class="types-grid">
            <div
              v-for="type in interviewTypes"
              :key="type.id"
              class="type-card"
              :class="{ selected: selectedType === type.id }"
              @click="selectType(type.id)"
            >
              <div class="type-icon" :style="{ background: type.color }">
                <el-icon :size="32">
                  <component :is="type.icon" />
                </el-icon>
              </div>
              <h3>{{ type.name }}</h3>
              <p>{{ type.description }}</p>
              <div class="type-info">
                <el-tag size="small" :type="type.difficulty === '简单' ? 'success' : type.difficulty === '中等' ? 'warning' : 'danger'">
                  {{ type.difficulty }}
                </el-tag>
                <span class="duration">{{ type.duration }}分钟</span>
              </div>
            </div>
          </div>
        </el-card>
      </section>

      <!-- 面试配置 -->
      <section class="interview-config-section">
        <el-card class="config-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h2 class="card-title">
                <el-icon><Setting /></el-icon>
                面试配置
              </h2>
            </div>
          </template>

          <el-form :model="interviewForm" label-width="120px" class="config-form">
            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="目标职位">
                  <el-input
                    v-model="interviewForm.targetPosition"
                    placeholder="如：产品经理、前端开发"
                    prefix-icon="Briefcase"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="难度级别">
                  <el-select v-model="interviewForm.difficulty" placeholder="选择难度">
                    <el-option label="初级" value="初级" />
                    <el-option label="中级" value="中级" />
                    <el-option label="高级" value="高级" />
                    <el-option label="专家级" value="专家级" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="公司类型">
                  <el-select v-model="interviewForm.companyType" placeholder="选择公司类型">
                    <el-option label="互联网大厂" value="互联网大厂" />
                    <el-option label="创业公司" value="创业公司" />
                    <el-option label="传统企业" value="传统企业" />
                    <el-option label="外企" value="外企" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="面试语言">
                  <el-select v-model="interviewForm.language" placeholder="选择语言">
                    <el-option label="中文" value="中文" />
                    <el-option label="英文" value="英文" />
                    <el-option label="中英混合" value="中英混合" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <template v-if="interviewMode === 'ai'">
              <el-row :gutter="24">
                <el-col :span="24">
                  <el-form-item label="面试官人格">
                    <div class="personality-buttons">
                      <el-button
                        :type="interviewForm.personality === '知心学姐' ? 'primary' : 'default'"
                        class="personality-btn"
                        @click="interviewForm.personality = '知心学姐'"
                      >
                        <el-icon><Sunny /></el-icon>
                        知心学姐
                      </el-button>
                      <el-button
                        :type="interviewForm.personality === '专业导师' ? 'primary' : 'default'"
                        class="personality-btn"
                        @click="interviewForm.personality = '专业导师'"
                      >
                        <el-icon><Reading /></el-icon>
                        专业导师
                      </el-button>
                      <el-button
                        :type="interviewForm.personality === '犀利HR' ? 'primary' : 'default'"
                        class="personality-btn"
                        @click="interviewForm.personality = '犀利HR'"
                      >
                        <el-icon><Aim /></el-icon>
                        犀利HR
                      </el-button>
                    </div>
                    <p class="personality-hint">创新点：选择面试官风格，影响提问语气、实时反馈与最终评估报告模板。</p>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="24">
                <el-col :span="24">
                  <el-form-item label="提问依据">
                    <el-switch
                      v-model="interviewForm.useResumeContext"
                      active-text="结合档案与简历提问"
                      inactive-text="通用岗位能力（不读取简历）"
                      inline-prompt
                      style="--el-switch-on-color: #1a2980"
                    />
                    <p class="personality-hint">开启后由 Node 服务拉取你在「个人能力画像」中的简历/档案摘要，首问及追问会优先贴合你的经历。</p>
                  </el-form-item>
                </el-col>
              </el-row>
            </template>
          </el-form>
        </el-card>
      </section>

      <!-- 开始面试 -->
      <section class="start-interview-section">
        <div class="start-interview-container">
          <div class="start-info">
            <h3>准备好开始了吗？</h3>
            <p>面试将包含 {{ questionCount }} 道题目，预计用时 {{ estimatedDuration }} 分钟</p>
          </div>
          <el-button
            type="primary"
            size="large"
            @click="startInterview"
            :disabled="!selectedType"
            class="start-btn"
            :loading="starting"
          >
            <el-icon><VideoPlay /></el-icon>
            开始面试
          </el-button>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  Document,
  Files,
  Setting,
  Briefcase,
  VideoPlay,
  Monitor,
  ChatDotRound,
  TrendCharts,
  EditPen,
  Tools,
  Switch,
  Check,
  MagicStick,
  User,
  Sunny,
  Reading,
  Aim
} from '@element-plus/icons-vue'

const router = useRouter()

// 面试模式：traditional(传统) / ai(AI对话)
const interviewMode = ref('traditional')

// 面试类型数据
const interviewTypes = ref([
  {
    id: 'technical',
    name: '技术面试',
    description: '考察编程能力、算法数据结构、系统设计等技术能力',
    icon: Monitor,
    color: 'linear-gradient(135deg, #1a2980 0%, #2a4a8f 100%)',
    difficulty: '中等',
    duration: 45
  },
  {
    id: 'hr',
    name: 'HR面试',
    description: '考察沟通表达、团队合作、职业规划等软实力',
    icon: ChatDotRound,
    color: 'linear-gradient(135deg, #26d0ce 0%, #3a8b8a 100%)',
    difficulty: '简单',
    duration: 30
  },
  {
    id: 'product',
    name: '产品面试',
    description: '考察产品思维、商业分析、项目管理等产品能力',
    icon: TrendCharts,
    color: 'linear-gradient(135deg, #4a6fa5 0%, #6a8caf 100%)',
    difficulty: '中等',
    duration: 40
  },
  {
    id: 'operation',
    name: '运营面试',
    description: '考察数据分析、用户运营、内容运营等运营能力',
    icon: EditPen,
    color: 'linear-gradient(135deg, #1e88e5 0%, #42a5f5 100%)',
    difficulty: '中等',
    duration: 35
  },
  {
    id: 'design',
    name: '设计面试',
    description: '考察UI设计、UX设计、交互逻辑等设计能力',
    icon: Tools,
    color: 'linear-gradient(135deg, #ff7043 0%, #ff9a3c 100%)',
    difficulty: '困难',
    duration: 50
  }
])

// 表单数据
const selectedType = ref('')
const starting = ref(false)

const interviewForm = ref({
  targetPosition: '',
  difficulty: '中级',
  companyType: '互联网大厂',
  language: '中文',
  personality: '专业导师',
  /** 是否结合个人能力画像/简历（对应后端 useResumeContext） */
  useResumeContext: true
})

// 计算属性
const questionCount = computed(() => {
  const typeInfo = interviewTypes.value.find(type => type.id === selectedType.value)
  return typeInfo ? Math.floor(typeInfo.duration / 5) : 8
})

const estimatedDuration = computed(() => {
  const typeInfo = interviewTypes.value.find(type => type.id === selectedType.value)
  return typeInfo ? typeInfo.duration : 30
})

// 方法
const goBack = () => {
  router.push('/userHome')
}

const viewMyInterviews = () => {
  router.push('/userInterviewHistory')
}

const selectInterviewMode = (mode) => {
  interviewMode.value = mode
}

const selectType = (typeId) => {
  selectedType.value = typeId
}

const startInterview = async () => {
  if (!selectedType.value) {
    ElMessage.warning('请先选择面试类型')
    return
  }

  if (!interviewForm.value.targetPosition) {
    ElMessage.warning('请填写目标职位')
    return
  }

  // 获取用户ID - 如果未登录则跳转到登录页
  const userId = localStorage.getItem('userId')
  if (!userId) {
    ElMessage.warning('请先登录')
    starting.value = false
    setTimeout(() => {
      router.push('/login')
    }, 1000)
    return
  }

  starting.value = true

  try {
    if (interviewMode.value === 'ai') {
      // AI面试模式
      await startAIInterview(userId)
    } else {
      // 传统面试模式
      await startTraditionalInterview(userId)
    }
  } catch (error) {
    console.error('创建面试失败:', error)

    let errorMessage = '创建面试失败，请稍后重试'

    if (error.message.includes('网络错误') || error.message.includes('Failed to fetch')) {
      errorMessage = '网络连接失败，请检查网络后重试'
    } else if (error.message) {
      errorMessage = error.message
    }

    ElMessage.error(errorMessage)
  } finally {
    starting.value = false
  }
}

// 传统面试模式
const startTraditionalInterview = async (userId) => {
  const response = await fetch(
    `http://localhost:8080/interview/createWithQuestions?userId=${userId}&interviewType=${selectedType.value}`,
    {
      method: 'GET',
      headers: {
        'Authorization': localStorage.getItem('token') || ''
      }
    }
  )

  if (!response.ok) {
    throw new Error(`HTTP error! status: ${response.status}`)
  }

  const result = await response.json()

  if (result.code === 0 || result.code === 200) {
    let interview = result.data

    if (typeof result.data === 'number') {
      interview = { id: result.data }
    }

    if (!interview || !interview.id) {
      throw new Error('面试数据无效：缺少面试ID')
    }

    ElMessage.success('面试创建成功！正在跳转...')

    setTimeout(() => {
      router.push({
        path: '/userInterviewProcess',
        query: {
          interviewId: interview.id,
          type: selectedType.value,
          targetPosition: interviewForm.value.targetPosition,
          difficulty: interviewForm.value.difficulty,
          mode: 'traditional'
        }
      })
    }, 1000)
  } else {
    throw new Error(result.msg || `创建面试失败：服务器返回错误码 ${result.code}`)
  }
}

// AI面试模式
const startAIInterview = async (userId) => {
  ElMessage.info('AI面试官正在准备，请稍候...')

  const typeMapping = {
    'technical': '技术',
    'hr': 'HR',
    'product': '产品',
    'operation': '运营',
    'design': '设计'
  }

  const response = await fetch('http://localhost:3000/api/interview/init', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      interviewType: typeMapping[selectedType.value] || '综合',
      targetPosition: interviewForm.value.targetPosition,
      difficulty: interviewForm.value.difficulty,
      companyType: interviewForm.value.companyType,
      personality: interviewForm.value.personality || '专业导师',
      userId: Number(userId) || 0,
      useResumeContext: interviewForm.value.useResumeContext !== false
    })
  })

  const result = await response.json().catch(() => ({ code: -1, msg: '响应解析失败' }))
  if (!response.ok) {
    throw new Error(result.msg || `AI服务异常: ${response.status}`)
  }

  if (result.code === 0) {
    ElMessage.success('AI面试已准备就绪！正在跳转...')

    setTimeout(() => {
      router.push({
        path: '/userAIInterviewProcess',
        query: {
          sessionId: result.data.sessionId,
          interviewType: result.data.interviewType,
          targetPosition: result.data.targetPosition,
          welcomeMessage: result.data.welcomeMessage,
          firstMessage: result.data.firstMessage,
          personality: interviewForm.value.personality || '专业导师'
        }
      })
    }, 1000)
  } else {
    throw new Error(result.msg || 'AI面试初始化失败')
  }
}

// 初始化
onMounted(() => {
  console.log('UserMockInterview mounted')
})
</script>

<style scoped>
/* 使用与UserAi一致的用户端配色方案 */
.mock-interview-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  display: flex;
  flex-direction: column;
}

/* 顶部导航栏 */
.interview-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 1000;
  width: 100%;
}

.header-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 20px;
  height: 70px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.back-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid #dcdfe6;
  color: #606266;
  background: white;
  transition: all 0.3s;
}

.back-btn:hover {
  color: #1a2980;
  border-color: #1a2980;
  background: rgba(26, 41, 128, 0.05);
}

.back-btn .el-icon {
  font-size: 18px;
}

.header-title h1 {
  margin: 0;
  font-size: 24px;
  font-weight: bold;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.header-title p {
  margin: 4px 0 0 0;
  font-size: 14px;
  color: #666;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.interview-history-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 20px;
  padding: 8px 20px;
  font-weight: 500;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(26, 41, 128, 0.2);
  color: white;
}

.interview-history-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.3);
  color: white;
}

/* 主要内容区域 */
.interview-main {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  padding: 24px 20px 100px;
  box-sizing: border-box;
}

/* 面试模式选择 */
.mode-selection-section {
  margin-bottom: 24px;
}

.mode-options {
  display: flex;
  align-items: center;
  gap: 24px;
}

.mode-option {
  flex: 1;
  display: flex;
  align-items: flex-start;
  gap: 20px;
  padding: 24px;
  border-radius: 16px;
  border: 2px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
  background: white;
}

.mode-option:hover {
  border-color: #1a2980;
  box-shadow: 0 4px 20px rgba(26, 41, 128, 0.1);
  transform: translateY(-2px);
}

.mode-option.selected {
  border-color: #1a2980;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
}

.mode-option.ai-option.selected {
  border-color: #26d0ce;
  background: linear-gradient(135deg, rgba(38, 208, 206, 0.05) 0%, rgba(26, 41, 128, 0.05) 100%);
}

.mode-badge {
  position: absolute;
  top: -10px;
  right: 20px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 4px;
  box-shadow: 0 2px 8px rgba(26, 41, 128, 0.3);
}

.mode-icon {
  width: 64px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  flex-shrink: 0;
}

.traditional-icon {
  background: linear-gradient(135deg, rgba(64, 158, 255, 0.1) 0%, rgba(64, 158, 255, 0.05) 100%);
  color: #409eff;
}

.ai-icon {
  background: linear-gradient(135deg, rgba(38, 208, 206, 0.1) 0%, rgba(26, 41, 128, 0.05) 100%);
  color: #26d0ce;
}

.mode-content h3 {
  margin: 0 0 8px 0;
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.mode-content p {
  margin: 0 0 16px 0;
  font-size: 14px;
  color: #666;
  line-height: 1.6;
}

.mode-features {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.mode-features li {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #555;
  background: rgba(26, 41, 128, 0.05);
  padding: 4px 10px;
  border-radius: 8px;
}

.mode-features .el-icon {
  color: #67c23a;
  font-size: 14px;
}

.mode-divider {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 0 16px;
  flex-shrink: 0;
}

.mode-divider span {
  font-size: 14px;
  color: #999;
  font-weight: 500;
  writing-mode: vertical-rl;
  text-orientation: mixed;
}

/* 卡片样式 */
:deep(.el-card) {
  border-radius: 20px !important;
  border: none !important;
  overflow: hidden;
  margin-bottom: 24px;
  transition: all 0.3s;
}

:deep(.el-card:hover) {
  transform: translateY(-4px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.12) !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid #f0f0f0 !important;
  padding: 20px 24px !important;
  background: white !important;
}

.card-header {
  display: flex;
  align-items: center;
  width: 100%;
}

.card-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

:deep(.el-card__body) {
  padding: 24px !important;
}

/* 面试类型网格 - 用户端风格 */
.types-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 20px;
}

.type-card {
  background: white;
  border-radius: 20px;
  padding: 28px 24px;
  text-align: center;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  border: 2px solid transparent;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  position: relative;
  overflow: hidden;
}

.type-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg,
    #1a2980 0%,
    #26d0ce 33%,
    #ff9a3c 66%,
    #ff6b6b 100%
  );
  opacity: 0;
  transition: opacity 0.3s;
}

.type-card:hover::before {
  opacity: 1;
}

.type-card:hover {
  transform: translateY(-8px) scale(1.02);
  box-shadow: 0 20px 60px rgba(26, 41, 128, 0.15);
}

.type-card.selected {
  border-color: #1a2980;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
}

.type-card.selected::before {
  opacity: 1;
}

.type-icon {
  width: 80px;
  height: 80px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 24px;
  color: white;
  font-size: 32px;
  transition: all 0.3s;
  position: relative;
}

.type-card:hover .type-icon {
  transform: scale(1.1) rotate(5deg);
}

.type-card h3 {
  margin: 0 0 12px 0;
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.type-card p {
  margin: 0 0 20px 0;
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  min-height: 44px;
}

.type-info {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  margin-top: auto;
}

.type-info .el-tag {
  border-radius: 20px;
  font-weight: 500;
  border: none;
}

.duration {
  font-size: 13px;
  color: #666;
  font-weight: 500;
  background: rgba(26, 41, 128, 0.05);
  padding: 4px 12px;
  border-radius: 20px;
}

.personality-buttons {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.personality-btn {
  flex: 1;
  min-width: 120px;
}

.personality-hint {
  margin: 8px 0 0 0;
  font-size: 12px;
  color: #999;
}

/* 配置表单 - 用户端风格 */
.config-form {
  margin-top: 24px;
}

:deep(.el-form-item) {
  margin-bottom: 24px;
}

:deep(.el-form-item__label) {
  font-weight: 600;
  color: #333;
  font-size: 14px;
}

:deep(.el-input__wrapper) {
  border-radius: 12px;
  border: 2px solid #e4e7ed;
  transition: all 0.3s;
  box-shadow: none;
}

:deep(.el-input__wrapper:hover) {
  border-color: #c0c4cc;
}

:deep(.el-input__wrapper.is-focus) {
  border-color: #1a2980;
  box-shadow: 0 0 0 2px rgba(26, 41, 128, 0.1);
}

:deep(.el-select .el-input__wrapper) {
  border-radius: 12px;
}

:deep(.el-select .el-input__wrapper:hover) {
  border-color: #c0c4cc;
}

:deep(.el-select .el-input__wrapper.is-focus) {
  border-color: #1a2980;
  box-shadow: 0 0 0 2px rgba(26, 41, 128, 0.1);
}

:deep(.el-input__inner) {
  color: #333;
  font-size: 14px;
}

:deep(.el-input__inner::placeholder) {
  color: #c0c4cc;
}

/* 开始面试区域 - 用户端风格 */
.start-interview-section {
  margin-top: 40px;
}

.start-interview-container {
  background: white;
  border-radius: 24px;
  padding: 40px 32px;
  text-align: center;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  position: relative;
  overflow: hidden;
}

.start-interview-container::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 6px;
  background: linear-gradient(90deg,
    #1a2980 0%,
    #26d0ce 33%,
    #ff9a3c 66%,
    #ff6b6b 100%
  );
}

.start-info h3 {
  margin: 0 0 12px 0;
  font-size: 22px;
  font-weight: 700;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.start-info p {
  margin: 0 0 32px 0;
  font-size: 16px;
  color: #666;
  line-height: 1.6;
}

.start-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 25px;
  padding: 18px 48px;
  font-size: 18px;
  font-weight: 600;
  transition: all 0.3s;
  box-shadow: 0 4px 15px rgba(26, 41, 128, 0.2);
  position: relative;
  overflow: hidden;
}

.start-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.2), transparent);
  transition: left 0.6s;
}

.start-btn:hover:not(:disabled)::before {
  left: 100%;
}

.start-btn:hover:not(:disabled) {
  transform: translateY(-4px);
  box-shadow: 0 8px 25px rgba(26, 41, 128, 0.3);
}

.start-btn:disabled {
  background: #c0c4cc;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .header-content {
    padding: 0 16px;
    height: auto;
    flex-direction: column;
    gap: 16px;
    padding: 16px;
  }

  .header-left {
    width: 100%;
    justify-content: space-between;
    gap: 12px;
  }

  .header-right {
    width: 100%;
    justify-content: flex-end;
  }

  .interview-main {
    padding: 16px;
    padding-bottom: 80px;
  }

  .types-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .type-card {
    padding: 24px 20px;
  }

  .type-icon {
    width: 70px;
    height: 70px;
    font-size: 28px;
  }

  .start-interview-container {
    padding: 32px 24px;
  }

  .start-info h3 {
    font-size: 20px;
  }

  .start-info p {
    font-size: 14px;
  }

  .start-btn {
    padding: 16px 32px;
    font-size: 16px;
  }

  .config-form {
    margin-top: 20px;
  }

  :deep(.el-form-item) {
    margin-bottom: 20px;
  }
}

@media (max-width: 480px) {
  .type-card {
    padding: 20px 16px;
  }

  .type-icon {
    width: 60px;
    height: 60px;
    font-size: 24px;
  }

  .header-title h1 {
    font-size: 20px;
  }

  .start-interview-container {
    padding: 24px 16px;
  }
}
</style>