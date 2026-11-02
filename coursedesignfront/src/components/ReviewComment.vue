<template>
  <div class="review-page">
    <!-- 顶部导航栏 -->
    <header class="review-header">
      <div class="header-content">
        <div class="left-section">
          <el-button 
            icon="ArrowLeft" 
            circle 
            class="back-btn"
            @click="goBack"
          >
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <div class="logo-section">
            <el-icon size="24" color="#1a2980">
              <Refresh />
            </el-icon>
            <div>
              <h1 class="logo-text">CogMirror</h1>
              <p class="logo-subtitle">月度轻量复评</p>
            </div>
          </div>
        </div>

        <div class="right-info">
          <div class="time-info">
            <span class="time-label">预计耗时：</span>
            <span class="time-value">{{ timeRemaining }}</span>
          </div>
          <el-tooltip content="帮助说明" placement="bottom">
            <el-button 
              circle 
              @click="showHelp"
              class="help-btn"
            >
              <el-icon><QuestionFilled /></el-icon>
            </el-button>
          </el-tooltip>
        </div>
      </div>

      <!-- 进度条 -->
      <div class="progress-container">
        <div class="progress-header">
          <span class="progress-label">复评进度</span>
          <span class="progress-percent">{{ progressPercent }}</span>
        </div>
        <el-progress 
          :percentage="progress" 
          :stroke-width="8"
          :show-text="false"
          color="linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)"
        />
        <p class="current-question">当前问题：{{ currentQuestionIndex + 1 }}/{{ totalQuestions }}</p>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="review-main">
      <div class="chat-section">
        <!-- 聊天区域 -->
        <div class="chat-container" ref="chatContainer">
          <!-- AI消息 -->
          <div class="message-row ai-message" v-for="(msg, index) in chatMessages" :key="index">
            <div class="message-avatar">
              <el-avatar :size="40" src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" />
            </div>
            <div class="message-bubble">
              <div class="message-header">
                <span class="message-sender">AI职业顾问</span>
                <span class="message-time">刚刚</span>
              </div>
              <div class="message-content">
                <p v-html="msg.content"></p>
              </div>
            </div>
          </div>

          <!-- 当前问题 -->
          <div class="message-row ai-message" v-if="currentQuestion && !reviewCompleted">
            <div class="message-avatar">
              <el-avatar :size="40" src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" />
            </div>
            <div class="message-bubble">
              <div class="message-header">
                <span class="message-sender">AI职业顾问</span>
                <span class="message-time">刚刚</span>
              </div>
              <div class="message-content">
                <p class="question-text">{{ currentQuestion.question }}</p>
              </div>
            </div>
          </div>

          <!-- 选项区域 -->
          <div class="options-container" v-if="currentQuestion && !reviewCompleted">
            <!-- 调试信息 -->
            <!-- <div style="background: #f0f0f0; padding: 10px; margin-bottom: 10px; font-size: 12px;">
              调试: currentQuestion={{ !!currentQuestion }}, options={{ currentQuestion.options?.length }}, isLoading={{ isLoading }}
            </div> -->
            <div
              v-for="(option, index) in currentQuestion.options"
              :key="index"
              class="option-card"
              :class="{ active: selectedOption === getOptionValue(option) }"
              @click="selectOption(getOptionValue(option))"
            >
              <div class="option-content">
                <div class="option-radio">
                  <el-icon v-if="selectedOption === getOptionValue(option)" color="#1a2980">
                    <Check />
                  </el-icon>
                </div>
                <span class="option-text">{{ option }}</span>
              </div>
            </div>
          </div>

          <!-- 补充输入框 -->
          <div class="supplement-container" v-if="currentQuestion && !reviewCompleted">
            <el-input
              v-model="supplementText"
              type="textarea"
              :rows="2"
              placeholder="有补充说明可以在这里填写（可选）..."
              class="supplement-input"
              @keydown.enter="handleEnterSubmit"
            />
          </div>

          <!-- 完成状态 - 显示AI分析报告 -->
          <div class="completion-message" v-if="reviewCompleted && aiAnalysis">
            <div class="message-row ai-message">
              <div class="message-avatar">
                <el-avatar :size="40" src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" />
              </div>
              <div class="message-bubble">
                <div class="message-header">
                  <span class="message-sender">AI职业顾问</span>
                  <span class="message-time">刚刚</span>
                </div>
                <div class="message-content">
                  <p class="completion-title">🎉 复评完成！</p>
                  <div class="analysis-content">
                    <div v-html="formatAnalysis(aiAnalysis)"></div>
                  </div>
                  <div class="action-buttons">
                    <el-button type="primary" @click="goToUserHomeAfterReview">返回首页（已同步任务调参）</el-button>
                    <el-button type="success" plain @click="goToTaskWorkbenchAfterReview">学习计划与任务</el-button>
                    <el-button @click="restartReview">重新开始</el-button>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 加载状态 -->
          <div class="loading-message" v-if="isLoading">
            <div class="message-row ai-message">
              <div class="message-avatar">
                <el-avatar :size="40" src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" />
              </div>
              <div class="message-bubble">
                <div class="message-header">
                  <span class="message-sender">AI职业顾问</span>
                  <span class="message-time">正在思考...</span>
                </div>
                <div class="message-content">
                  <div class="loading-spinner">
                    <el-icon class="spinner-icon"><Loading /></el-icon>
                    <span>{{ loadingText }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 底部操作区域 -->
        <div class="action-container" v-if="!reviewCompleted && !isLoading">
          <div class="action-buttons">
            <el-button 
              circle 
              class="prev-btn"
              @click="prevQuestion"
              :disabled="currentQuestionIndex === 0"
            >
              <el-icon><ArrowLeft /></el-icon>
            </el-button>
            <div class="action-spacer"></div>
            <el-button 
              type="primary" 
              circle 
              class="next-btn"
              @click="nextQuestion"
              :loading="submittingAnswer"
            >
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
          <p class="action-tip">
            提示：选择一个最符合你现状的选项，补充说明可选 | 按回车键快速提交
          </p>
        </div>
      </div>

      <!-- 侧边信息栏 -->
      <div class="sidebar-section">
        <!-- 复评维度 -->
        <el-card class="dimension-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h3 class="card-title">
                <el-icon><List /></el-icon>
                复评维度
              </h3>
            </div>
          </template>
          
          <div class="dimension-list">
            <div 
              v-for="(dimension, index) in dimensions" 
              :key="index"
              class="dimension-item"
            >
              <div class="dimension-header">
                <span class="dimension-name">{{ dimension.name }}</span>
                <span :class="['dimension-status', dimension.status]">
                  {{ getStatusText(dimension.status) }}
                </span>
              </div>
              <el-progress 
                :percentage="dimension.progress" 
                :stroke-width="6"
                :show-text="false"
                color="linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)"
              />
            </div>
          </div>
        </el-card>

        <!-- 会话信息 -->
        <el-card class="session-card" shadow="hover" v-if="sessionInfo">
          <template #header>
            <div class="card-header">
              <h3 class="card-title">
                <el-icon><InfoFilled /></el-icon>
                会话信息
              </h3>
            </div>
          </template>
          
          <div class="session-info">
            <div class="info-item">
              <span class="info-label">会话编号：</span>
              <span class="info-value">{{ sessionInfo.sessionCode }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">开始时间：</span>
              <span class="info-value">{{ formatTime(sessionInfo.startTime) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">进度：</span>
              <span class="info-value">{{ answeredCount }}/{{ totalQuestions }} 题</span>
            </div>
            <div class="info-item">
              <span class="info-label">用户：</span>
              <span class="info-value">{{ userName }}</span>
            </div>
          </div>
        </el-card>

        <!-- 复评小贴士 -->
        <el-card class="tips-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h3 class="card-title">
                <el-icon><Star /></el-icon>
                复评小贴士
              </h3>
            </div>
          </template>
          
          <ul class="tips-list">
            <li class="tip-item">
              <el-icon><Check /></el-icon>
              <span>所有问题由AI动态生成，更贴合现状</span>
            </li>
            <li class="tip-item">
              <el-icon><Check /></el-icon>
              <span>选择最真实选项，AI分析更精准</span>
            </li>
            <li class="tip-item">
              <el-icon><Check /></el-icon>
              <span>完成后生成个性化分析报告</span>
            </li>
            <li class="tip-item">
              <el-icon><Check /></el-icon>
              <span>可随时退出，进度自动保存</span>
            </li>
          </ul>
        </el-card>
      </div>
    </main>

    <!-- 移动端底部导航 -->
    <nav class="mobile-nav" v-if="!reviewCompleted && isMobile">
      <div class="nav-item" @click="scrollToTop">
        <el-icon><ChatDotRound /></el-icon>
        <span>复评</span>
      </div>
      <div class="nav-item" @click="showProgress">
        <el-icon><TrendCharts /></el-icon>
        <span>进度</span>
      </div>
      <div class="nav-item" @click="showTips">
        <el-icon><Star /></el-icon>
        <span>贴士</span>
      </div>
    </nav>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, computed, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'
import {
  ArrowLeft,
  Refresh,
  QuestionFilled,
  ArrowRight,
  Check,
  Loading,
  List,
  InfoFilled,
  Star,
  ChatDotRound,
  TrendCharts
} from '@element-plus/icons-vue'

const router = useRouter()
const chatContainer = ref(null)
const isMobile = ref(window.innerWidth <= 1024)

// ============ 状态管理 ============
// 用户信息（实际项目中应从登录状态获取）
const userId = ref(localStorage.getItem('userId') || 'user_' + Date.now())
const userName = ref(localStorage.getItem('username') || localStorage.getItem('userName') || '用户')

// 会话和问题状态
const sessionInfo = ref(null) // { sessionId, sessionCode, startTime, welcomeMessage }
const questions = ref([]) // 从API获取的动态问题
const dimensions = ref([
  { name: '职业兴趣倾向', progress: 100, status: 'active' },
  { name: '技能掌握进度', progress: 0, status: 'pending' },
  { name: '目标清晰度', progress: 0, status: 'pending' },
  { name: '学习满意度', progress: 0, status: 'pending' },
  { name: '后续重点方向', progress: 0, status: 'pending' }
])

const currentQuestionIndex = ref(0)
const selectedOption = ref(null)
const supplementText = ref('')
const userAnswers = ref([])
const supplementTexts = ref([])
const reviewCompleted = ref(false)
const aiAnalysis = ref('')
const isLoading = ref(false)
const submittingAnswer = ref(false)
const loadingText = ref('AI正在生成个性化问题...')

const chatMessages = ref([])
const totalQuestions = ref(5)
const answeredCount = ref(0)

// ============ 计算属性 ============
const currentQuestion = computed(() => questions.value[currentQuestionIndex.value])
const progress = computed(() => {
  if (totalQuestions.value === 0) return 0
  return Math.round((answeredCount.value / totalQuestions.value) * 100)
})
const progressPercent = computed(() => `${progress.value}%`)
const timeRemaining = computed(() => {
  const remaining = totalQuestions.value - answeredCount.value
  const minutes = Math.max(1, Math.ceil(remaining * 0.5))
  return `${minutes}分钟`
})

// ============ 响应式处理 ============
const handleResize = () => {
  isMobile.value = window.innerWidth <= 1024
}

// ============ API调用方法 ============

// 1. 初始化复评会话
const initReviewSession = async () => {
  isLoading.value = true
  loadingText.value = '正在初始化复评会话...'

  try {
    const response = await axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/api/review/init',
      data: {
        userId: userId.value,
        userName: userName.value
      },
      headers: {
        'Content-Type': 'application/json'
      }
    })

    console.log('初始化响应:', response.data)

    if (response.data.code === 0) {
      const data = response.data.data
      console.log('[复评] 初始化成功，数据:', data)
      sessionInfo.value = {
        sessionId: data.id || data.sessionId,  // 兼容 id 和 sessionId 字段
        sessionCode: data.sessionCode,
        startTime: new Date(),
        welcomeMessage: data.welcomeMessage
      }

      // 显示欢迎消息
      chatMessages.value.push({
        type: 'ai',
        content: data.welcomeMessage || '👋 欢迎开始月度轻量复评！我是你的AI职业顾问，接下来我会问你几个简单问题，了解你近期的状态变化。'
      })

      // 获取第一个问题
      loadingText.value = 'AI正在生成第一个问题...'
      try {
        await getNextQuestion('职业兴趣倾向')
        ElMessage.success('复评会话已创建')
      } catch (err) {
        console.error('[复评] 获取问题失败，切换到降级模式:', err)
        ElMessage.warning('AI问题生成失败，使用本地问题库')
        useFallbackQuestions()
        return
      }
    } else {
      ElMessage.error('初始化失败：' + response.data.msg)
      // 降级方案
      useFallbackQuestions()
      return
    }
  } catch (error) {
    console.error('初始化错误:', error)
    ElMessage.error('网络连接异常，使用本地问题库')
    useFallbackQuestions()
    return
  } finally {
    isLoading.value = false
  }
}

// 2. 获取下一个问题
const getNextQuestion = async (dimension) => {
  console.log('[getNextQuestion] 开始获取问题，维度:', dimension)
  console.log('[getNextQuestion] sessionId:', sessionInfo.value?.sessionId)

  if (!sessionInfo.value?.sessionId) {
    console.error('[getNextQuestion] 会话未初始化')
    ElMessage.error('会话未初始化')
    return
  }

  isLoading.value = true
  loadingText.value = 'AI正在生成个性化问题...'

  try {
    const requestData = {
      sessionId: sessionInfo.value.sessionId,
      userId: userId.value,
      dimension: dimension
    }

    console.log('[getNextQuestion] 发送请求:', requestData)

    const response = await axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/api/review/next-question',
      data: requestData,
      headers: {
        'Content-Type': 'application/json'
      }
    })

    console.log('[getNextQuestion] 响应状态:', response.status)
    console.log('[getNextQuestion] 响应数据:', response.data)

    if (response.data.code === 0) {
      const questionData = response.data.data
      console.log('[getNextQuestion] 问题数据:', questionData)

      if (!questionData || !questionData.question) {
        console.error('[getNextQuestion] 问题数据为空:', questionData)
        throw new Error('AI返回的问题数据为空')
      }

      // 添加到问题列表
      questions.value.push({
        id: questionData.questionId || `question_${Date.now()}`,
        question: questionData.question,
        options: questionData.options || [
          "A. 选项一",
          "B. 选项二",
          "C. 选项三",
          "D. 选项四"
        ],
        dimension: questionData.dimension || dimension,
        questionNumber: questionData.questionNumber || questions.value.length + 1
      })

      // 更新当前索引
      currentQuestionIndex.value = questions.value.length - 1

      console.log('[getNextQuestion] 当前问题列表:', questions.value)
      console.log('[getNextQuestion] 当前问题索引:', currentQuestionIndex.value)
      console.log('[getNextQuestion] 当前问题:', questions.value[currentQuestionIndex.value])

      // 更新维度状态
      updateDimensionStatus(questionData.dimension || dimension)

      scrollToBottom()
    } else {
      console.error('[getNextQuestion] 后端返回错误:', response.data.msg)
      ElMessage.error('获取问题失败：' + response.data.msg)
      addFallbackQuestion(dimension)
    }
  } catch (error) {
    console.error('[getNextQuestion] 请求失败:', error)
    console.error('[getNextQuestion] 错误详情:', error.response?.data || error.message)
    ElMessage.error('获取问题失败，使用默认问题')
    addFallbackQuestion(dimension)
  } finally {
    isLoading.value = false
    console.log('[getNextQuestion] 结束，isLoading:', isLoading.value)
  }
}

// 3. 提交答案
const submitAnswer = async () => {
  if (!selectedOption.value) {
    ElMessage.warning('请先选择一个选项')
    return
  }

  if (!sessionInfo.value?.sessionId || !currentQuestion.value?.id) {
    ElMessage.error('数据不完整，无法提交')
    return
  }

  submittingAnswer.value = true

  // 检查是否是本地降级模式
  const isLocalMode = sessionInfo.value.sessionId.startsWith('fallback_session_')

  if (isLocalMode) {
    // 本地模式：直接保存到本地
    console.log('使用本地模式提交答案')
    userAnswers.value[currentQuestionIndex.value] = selectedOption.value
    supplementTexts.value[currentQuestionIndex.value] = supplementText.value
    answeredCount.value += 1

    // 延迟一点显示效果
    await new Promise(resolve => setTimeout(resolve, 300))

    // 检查是否完成所有问题
    if (answeredCount.value >= totalQuestions.value) {
      showDefaultReport()
    } else {
      // 显示下一个问题
      const nextDimension = getNextDimension()
      resetSelection()
      currentQuestionIndex.value += 1
      updateDimensionStatus(nextDimension)
      scrollToBottom()
    }

    ElMessage.success('答案已保存')
    submittingAnswer.value = false
    return
  }

  // 正常模式：调用后端 API
  try {
    const requestData = {
      sessionId: sessionInfo.value.sessionId,
      questionId: currentQuestion.value.id,
      userId: userId.value,
      selectedOption: selectedOption.value,
      customAnswer: supplementText.value || ''
    }

    console.log('提交答案请求:', requestData)

    const response = await axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/api/review/submit-answer',
      data: requestData,
      headers: {
        'Content-Type': 'application/json'
      }
    })

    console.log('提交答案响应:', response.data)

    if (response.data.code === 0) {
      const data = response.data.data

      // 保存答案到本地
      userAnswers.value[currentQuestionIndex.value] = selectedOption.value
      supplementTexts.value[currentQuestionIndex.value] = supplementText.value

      // 更新进度
      answeredCount.value = data.answeredCount || (answeredCount.value + 1)

      // 检查是否完成所有问题
      if (answeredCount.value >= totalQuestions.value) {
        // 完成复评
        await completeReview()
      } else {
        // 获取下一个问题
        const nextDimension = getNextDimension()
        resetSelection()
        await getNextQuestion(nextDimension)
      }

      ElMessage.success('答案已保存')
    } else {
      ElMessage.error('提交失败：' + response.data.msg)
    }
  } catch (error) {
    console.error('提交答案错误:', error)
    ElMessage.error('提交失败，答案已本地保存')

    // 本地保存并继续
    userAnswers.value[currentQuestionIndex.value] = selectedOption.value
    supplementTexts.value[currentQuestionIndex.value] = supplementText.value
    answeredCount.value += 1

    if (answeredCount.value >= totalQuestions.value) {
      await completeReview()
    } else {
      const nextDimension = getNextDimension()
      resetSelection()
      await getNextQuestion(nextDimension)
    }
  } finally {
    submittingAnswer.value = false
  }
}

// 4. 完成复评并获取AI分析报告
const completeReview = async () => {
  if (!sessionInfo.value?.sessionId) return
  
  isLoading.value = true
  loadingText.value = 'AI正在分析你的答案，生成个性化报告...'
  
  try {
    const requestData = {
      sessionId: sessionInfo.value.sessionId
    }
    
    console.log('完成复评请求:', requestData)
    
    const response = await axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/api/review/complete',
      data: requestData,
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'application/json;charset=utf-8'  // 添加字符集
      },
      responseType: 'json'  // 明确指定响应类型
    })
    
    console.log('完成复评响应:', response.data)
    
    if (response.data.code === 0) {
      const data = response.data.data
      aiAnalysis.value = data.analysis || '基于你的复评答案，AI已生成个性化分析报告。'
      reviewCompleted.value = true
      
      // 完成所有维度
      dimensions.value.forEach(dim => {
        dim.status = 'completed'
        dim.progress = 100
      })
      
      // ⭐⭐⭐ 不要在这里推送消息到chatMessages ⭐⭐⭐
      // 让模板中的completion-message部分自动显示
      
      ElMessage.success('🎉 复评完成！AI分析报告已生成')
      
      // 自动保存报告到本地
      saveReportToLocal()
      await autoTuneLearningPlanByReview()
    } else {
      ElMessage.error('生成报告失败：' + response.data.msg)
      // 显示默认报告
      showDefaultReport()
    }
  } catch (error) {
    console.error('完成复评错误:', error)
    ElMessage.error('网络异常，显示本地报告')
    showDefaultReport()
  } finally {
    isLoading.value = false
  }
}

// ============ 业务逻辑方法 ============

const getOptionValue = (option) => {
  if (!option) return ''
  return option.charAt(0) // 获取A/B/C/D
}

const selectOption = (value) => {
  selectedOption.value = value
}

const nextQuestion = () => {
  submitAnswer()
}

const prevQuestion = () => {
  if (currentQuestionIndex.value === 0) return
  
  currentQuestionIndex.value--
  selectedOption.value = userAnswers.value[currentQuestionIndex.value] || null
  supplementText.value = supplementTexts.value[currentQuestionIndex.value] || ''
  
  // 更新维度状态
  updateDimensionStatusBackward()
  
  scrollToBottom()
}

const resetSelection = () => {
  selectedOption.value = null
  supplementText.value = ''
}

const updateDimensionStatus = (dimension) => {
  const index = dimensions.value.findIndex(d => d.name === dimension)
  if (index !== -1) {
    // 完成前一个维度
    if (index > 0) {
      dimensions.value[index - 1].status = 'completed'
      dimensions.value[index - 1].progress = 100
    }
    // 激活当前维度
    dimensions.value[index].status = 'active'
    dimensions.value[index].progress = 100
  }
}

const updateDimensionStatusBackward = () => {
  const currentDim = questions.value[currentQuestionIndex.value]?.dimension
  if (!currentDim) return
  
  const index = dimensions.value.findIndex(d => d.name === currentDim)
  if (index !== -1) {
    // 重置后续维度
    for (let i = index + 1; i < dimensions.value.length; i++) {
      dimensions.value[i].status = 'pending'
      dimensions.value[i].progress = 0
    }
    // 激活当前维度
    dimensions.value[index].status = 'active'
    dimensions.value[index].progress = 100
  }
}

const getNextDimension = () => {
  const currentDim = questions.value[currentQuestionIndex.value]?.dimension
  if (!currentDim) return '职业兴趣倾向'
  
  const index = dimensions.value.findIndex(d => d.name === currentDim)
  return index < dimensions.value.length - 1 ? dimensions.value[index + 1].name : '后续重点方向'
}

const handleEnterSubmit = (e) => {
  if (e.ctrlKey || e.shiftKey) return
  e.preventDefault()
  if (!isLoading.value && !submittingAnswer.value && !reviewCompleted.value) {
    nextQuestion()
  }
}

const goBack = () => {
  if (userAnswers.value.length > 0) {
    ElMessageBox.confirm(
      '确定要退出复评吗？已完成的题目会自动保存，下次可继续',
      '退出确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    ).then(() => {
      router.back()
    }).catch(() => {
      // 取消操作
    })
  } else {
    router.back()
  }
}

const showHelp = () => {
  ElMessageBox.alert(
    `🎯 月度轻量复评帮助\n\n` +
    `1. 所有问题由AI动态生成，贴合你的现状\n` +
    `2. 共5个问题，覆盖5个核心维度\n` +
    `3. 选择最符合的选项，补充说明可选\n` +
    `4. 完成后AI生成个性化分析报告\n` +
    `5. 报告结果用于更新学习路径\n` +
    `6. 可随时退出，进度自动保存\n\n` +
    `⏱ 预计耗时：3-5分钟`,
    '复评帮助',
    {
      confirmButtonText: '开始复评',
      customClass: 'help-dialog'
    }
  )
}

const getStatusText = (status) => {
  switch (status) {
    case 'active': return '进行中'
    case 'completed': return '已完成'
    case 'pending': return '未开始'
    default: return ''
  }
}

const formatTime = (date) => {
  if (!date) return ''
  if (typeof date === 'string') date = new Date(date)
  return date.toLocaleTimeString('zh-CN', { 
    hour: '2-digit', 
    minute: '2-digit',
    hour12: false
  })
}

const formatAnalysis = (analysis) => {
  if (!analysis) return ''
  // 将换行符转换为HTML换行
  return analysis.replace(/\n/g, '<br>')
    .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.*?)\*/g, '<em>$1</em>')
}

const scrollToBottom = () => {
  nextTick(() => {
    if (chatContainer.value) {
      chatContainer.value.scrollTop = chatContainer.value.scrollHeight
    }
  })
}

const scrollToTop = () => {
  if (chatContainer.value) {
    chatContainer.value.scrollTop = 0
  }
}

/** 复评结束：回用户首页（/dashboard 为管理员后台，普通用户应回 /userhome） */
const goToUserHomeAfterReview = () => {
  router.push('/userhome')
  ElMessage.success('已回到首页，学习任务已根据复评尝试同步，可在下方任务列表查看')
}

/** 跳转任务与报告工作台（与首页「职业生涯报告」入口一致） */
const goToTaskWorkbenchAfterReview = () => {
  router.push('/task#career-report-workbench')
}

const restartReview = () => {
  ElMessageBox.confirm(
    '确定要重新开始复评吗？当前进度将丢失',
    '重新开始确认',
    {
      confirmButtonText: '重新开始',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    // 重置所有状态
    sessionInfo.value = null
    questions.value = []
    userAnswers.value = []
    supplementTexts.value = []
    chatMessages.value = []
    reviewCompleted.value = false
    aiAnalysis.value = ''
    currentQuestionIndex.value = 0
    answeredCount.value = 0
    selectedOption.value = null
    supplementText.value = ''
    
    // 重置维度
    dimensions.value.forEach((dim, index) => {
      dim.status = index === 0 ? 'active' : 'pending'
      dim.progress = index === 0 ? 100 : 0
    })
    
    // 重新开始
    initReviewSession()
  })
}

const showProgress = () => {
  ElMessage.info(`当前进度：${progressPercent.value} (${answeredCount.value}/${totalQuestions.value}题)`)
}

const showTips = () => {
  ElMessage.info('请查看右侧"复评小贴士"')
}

// ============ 降级方案 ============

const useFallbackQuestions = () => {
  console.log('[降级模式] 开始使用本地问题库')

  // 创建虚拟会话信息，用于本地模式
  sessionInfo.value = {
    sessionId: 'fallback_session_' + Date.now(),
    sessionCode: 'FB' + Math.floor(Math.random() * 1000000),
    startTime: new Date(),
    welcomeMessage: '👋 欢迎开始月度轻量复评！使用本地问题库模式。'
  }

  questions.value = [
    {
      id: 'fallback_1',
      question: "这一个月，你对目标职业的兴趣有变化吗？",
      options: [
        "A. 兴趣大幅提升，更坚定了这个方向",
        "B. 兴趣基本不变，按计划推进中",
        "C. 兴趣略有下降，遇到了一些困惑",
        "D. 兴趣大幅下降，正在考虑其他方向"
      ],
      dimension: "职业兴趣倾向",
      questionNumber: 1
    },
    {
      id: 'fallback_2',
      question: "与上月相比，你在核心技能学习上的进展如何？",
      options: [
        "A. 进展显著，掌握了关键技能",
        "B. 稳步推进，完成预期目标",
        "C. 进展缓慢，未达预期",
        "D. 几乎没有进展，遇到较大阻碍"
      ],
      dimension: "技能掌握进度",
      questionNumber: 2
    },
    {
      id: 'fallback_3',
      question: "你对当前的职业发展目标清晰度如何？",
      options: [
        "A. 非常清晰，有明确的阶段目标",
        "B. 比较清晰，大致知道方向",
        "C. 不太清晰，需要进一步探索",
        "D. 很模糊，正在重新思考"
      ],
      dimension: "目标清晰度",
      questionNumber: 3
    },
    {
      id: 'fallback_4',
      question: "你对当前的学习路径和资源满意度如何？",
      options: [
        "A. 非常满意，完全符合需求",
        "B. 比较满意，基本符合需求",
        "C. 不太满意，部分需要调整",
        "D. 很不满意，需要大幅调整"
      ],
      dimension: "学习满意度",
      questionNumber: 4
    },
    {
      id: 'fallback_5',
      question: "接下来一个月，你最想提升的方向是？",
      options: [
        "A. 专业硬技能（如工具使用、专业知识）",
        "B. 通用软技能（如沟通、协作、思维）",
        "C. 行业认知（如行业动态、岗位需求）",
        "D. 职业规划（如目标细化、路径优化）"
      ],
      dimension: "后续重点方向",
      questionNumber: 5
    }
  ]

  // 设置当前问题索引为第一个问题
  currentQuestionIndex.value = 0

  // 更新第一个维度状态
  updateDimensionStatus('职业兴趣倾向')

  chatMessages.value.push({
    type: 'ai',
    content: '👋 欢迎开始月度轻量复评！使用本地问题库模式。'
  })

  isLoading.value = false

  console.log('[降级模式] 问题设置完成:', {
    sessionInfo: sessionInfo.value,
    questions: questions.value.length,
    currentIndex: currentQuestionIndex.value,
    currentQuestion: questions.value[currentQuestionIndex.value],
    options: questions.value[currentQuestionIndex.value]?.options
  })
}

const addFallbackQuestion = (dimension) => {
  const fallbackQuestions = {
    '职业兴趣倾向': {
      id: 'fb_' + Date.now(),
      question: "近期你对当前职业方向的兴趣和热情如何变化？",
      options: [
        "A. 兴趣大增，更确定方向",
        "B. 保持稳定，按计划进行",
        "C. 有所下降，有些困惑",
        "D. 兴趣转移，考虑调整"
      ],
      dimension: dimension,
      questionNumber: questions.value.length + 1
    },
    '技能掌握进度': {
      id: 'fb_' + Date.now(),
      question: "过去一个月在专业技能学习上的进展？",
      options: [
        "A. 进步明显，掌握新技能",
        "B. 稳步前进，完成目标",
        "C. 进展缓慢，遇到困难",
        "D. 几乎没有进展"
      ],
      dimension: dimension,
      questionNumber: questions.value.length + 1
    },
    '目标清晰度': {
      id: 'fb_' + Date.now(),
      question: "你对当前的职业发展目标清晰度如何？",
      options: [
        "A. 非常清晰，有明确的阶段目标",
        "B. 比较清晰，大致知道方向",
        "C. 不太清晰，需要进一步探索",
        "D. 很模糊，正在重新思考"
      ],
      dimension: dimension,
      questionNumber: questions.value.length + 1
    },
    '学习满意度': {
      id: 'fb_' + Date.now(),
      question: "你对当前的学习路径和资源满意度如何？",
      options: [
        "A. 非常满意，完全符合需求",
        "B. 比较满意，基本符合需求",
        "C. 不太满意，部分需要调整",
        "D. 很不满意，需要大幅调整"
      ],
      dimension: dimension,
      questionNumber: questions.value.length + 1
    },
    '后续重点方向': {
      id: 'fb_' + Date.now(),
      question: "接下来一个月，你最想提升的方向是？",
      options: [
        "A. 专业硬技能（如工具使用、专业知识）",
        "B. 通用软技能（如沟通、协作、思维）",
        "C. 行业认知（如行业动态、岗位需求）",
        "D. 职业规划（如目标细化、路径优化）"
      ],
      dimension: dimension,
      questionNumber: questions.value.length + 1
    }
  }
  
  const question = fallbackQuestions[dimension] || fallbackQuestions['职业兴趣倾向']
  questions.value.push(question)
  currentQuestionIndex.value = questions.value.length - 1
  updateDimensionStatus(dimension)
}

const showDefaultReport = () => {
  aiAnalysis.value = `📊 基于你的复评答案，AI分析如下：

🧭 **整体进展评估**
你在这个月的职业发展上保持了稳定前进的态势。在多个维度都显示出积极的成长意向。

💡 **主要发现**
1. 职业兴趣保持稳定，方向明确
2. 技能学习有持续投入
3. 对未来规划有清晰思考

🎯 **改进建议**
1. 继续保持当前学习节奏
2. 增加实践项目经验
3. 定期进行职业复盘

🛣 **学习路径建议**
建议按照当前计划持续推进，重点关注实践应用。`

  reviewCompleted.value = true
  
  chatMessages.value.push({
    type: 'ai',
    content: aiAnalysis.value
  })
  
  // 完成所有维度
  dimensions.value.forEach(dim => {
    dim.status = 'completed'
    dim.progress = 100
  })

  // 与正常完成路径一致：落盘 lastReview + 回写学习计划（失败降级也要能驱动首页信号与任务）
  saveReportToLocal()
  void autoTuneLearningPlanByReview()
}

const saveReportToLocal = () => {
  const report = {
    sessionId: sessionInfo.value?.sessionId,
    sessionCode: sessionInfo.value?.sessionCode,
    userId: userId.value,
    userName: userName.value,
    completedAt: new Date().toISOString(),
    analysis: aiAnalysis.value,
    questions: questions.value,
    answers: userAnswers.value,
    supplements: supplementTexts.value
  }
  
  // 保存到localStorage
  const reports = JSON.parse(localStorage.getItem('reviewReports') || '[]')
  reports.push(report)
  localStorage.setItem('reviewReports', JSON.stringify(reports))
  localStorage.setItem('lastReview', JSON.stringify(report))
  
  console.log('报告已保存到本地:', report)
}

const deriveWeakDimensionsFromAnswers = () => {
  const weak = new Set()
  for (let i = 0; i < questions.value.length; i++) {
    const answer = String(userAnswers.value[i] || '').trim().toUpperCase()
    const dim = questions.value[i]?.dimension
    if (!dim) continue
    // 简化规则：C/D选项视为该维度存在短板
    if (answer === 'C' || answer === 'D') {
      weak.add(dim)
    }
  }
  return Array.from(weak)
}

const autoTuneLearningPlanByReview = async () => {
  const uid = Number(userId.value || localStorage.getItem('userId') || 0)
  if (!uid) return
  const weakDimensions = deriveWeakDimensionsFromAnswers()
  try {
    await axios.post('http://127.0.0.1:8080/api/learning/auto-tune-plan', {
      userId: uid,
      source: 'review',
      weakDimensions
    })
  } catch (e) {
    console.warn('复评调参回写失败:', e?.response?.data || e.message)
  }
}

// ============ 生命周期 ============

onMounted(() => {
  // 页面加载时初始化复评
  initReviewSession()
  
  // 监听窗口大小变化
  window.addEventListener('resize', handleResize)
  
  scrollToBottom()
})

onUnmounted(() => {
  // 移除事件监听
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
/* 页面整体样式 */
.review-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  display: flex;
  flex-direction: column;
}

/* 顶部导航栏 */
.review-header {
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

.left-section {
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

.logo-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo-text {
  margin: 0;
  font-size: 18px;
  font-weight: bold;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.logo-subtitle {
  margin: 2px 0 0 0;
  font-size: 12px;
  color: #666;
}

.right-info {
  display: flex;
  align-items: center;
  gap: 16px;
}

.time-info {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
}

.time-label {
  color: #666;
}

.time-value {
  color: #1a2980;
  font-weight: 500;
}

.help-btn {
  width: 40px;
  height: 40px;
  color: #606266;
  border-color: #e4e7ed;
}

.help-btn:hover {
  color: #1a2980;
  border-color: #1a2980;
}

/* 进度条区域 */
.progress-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 20px 16px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.progress-label {
  font-size: 12px;
  color: #666;
}

.progress-percent {
  font-size: 12px;
  font-weight: 500;
  color: #1a2980;
}

:deep(.progress-container .el-progress-bar__outer) {
  background-color: #e4e7ed;
}

.current-question {
  margin: 8px 0 0 0;
  font-size: 12px;
  color: #666;
}

/* 主要内容区域 */
.review-main {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  padding: 24px 20px 100px;
  box-sizing: border-box;
  display: flex;
  gap: 24px;
}

.chat-section {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.sidebar-section {
  width: 300px;
  flex-shrink: 0;
}

@media (max-width: 1024px) {
  .sidebar-section {
    display: none;
  }
}

/* 聊天容器 */
.chat-container {
  flex: 1;
  overflow-y: auto;
  padding-right: 12px;
  margin-bottom: 24px;
  display: flex;
  flex-direction: column;
  gap: 24px;
  max-height: calc(100vh - 200px);
}

/* 消息样式 */
.message-row {
  display: flex;
  gap: 12px;
  animation: fadeIn 0.3s ease-in-out;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message-row.ai-message {
  flex-direction: row;
}

.message-avatar {
  flex-shrink: 0;
}

.message-bubble {
  background: white;
  border-radius: 16px;
  border-top-left-radius: 4px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  max-width: 85%;
  border: 1px solid #f0f0f0;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.message-sender {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

.message-time {
  font-size: 12px;
  color: #999;
}

.message-content {
  color: #333;
  line-height: 1.6;
}

.question-text {
  font-weight: 500;
  margin: 0;
  color: #333;
  font-size: 15px;
}

.completion-title {
  color: #67c23a;
  font-weight: 600;
  margin-bottom: 16px;
  font-size: 18px;
}

.analysis-content {
  background: #f8f9fa;
  padding: 16px;
  border-radius: 8px;
  margin: 16px 0;
  line-height: 1.7;
  font-size: 14px;
}

.analysis-content strong {
  color: #1a2980;
}

.analysis-content em {
  color: #666;
  font-style: italic;
}

.loading-spinner {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #666;
}

.spinner-icon {
  font-size: 20px;
  color: #1a2980;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 选项容器 */
.options-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
  animation: fadeIn 0.3s ease-in-out 0.1s both;
}

.option-card {
  background: white;
  border: 1px solid #e4e7ed;
  border-radius: 12px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.3s;
}

.option-card:hover {
  border-color: #1a2980;
  background: rgba(26, 41, 128, 0.02);
  transform: translateX(4px);
}

.option-card.active {
  border-color: #1a2980;
  background: rgba(26, 41, 128, 0.08);
}

.option-content {
  display: flex;
  align-items: center;
  gap: 12px;
}

.option-radio {
  width: 20px;
  height: 20px;
  border: 2px solid #dcdfe6;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all 0.3s;
}

.option-card.active .option-radio {
  border-color: #1a2980;
  background: #1a2980;
}

.option-card.active .option-radio .el-icon {
  color: white;
}

.option-text {
  color: #333;
  font-size: 14px;
  line-height: 1.5;
  flex: 1;
}

/* 补充输入框 */
.supplement-container {
  animation: fadeIn 0.3s ease-in-out 0.2s both;
}

.supplement-input {
  border-radius: 12px;
  border-color: #e4e7ed;
}

.supplement-input:deep(.el-textarea__inner) {
  border-radius: 12px;
  border-color: #e4e7ed;
  resize: none;
  font-size: 14px;
  color: #333;
  padding: 12px;
}

.supplement-input:deep(.el-textarea__inner:focus) {
  border-color: #1a2980;
  box-shadow: 0 0 0 2px rgba(26, 41, 128, 0.1);
}

/* 操作容器 */
.action-container {
  background: white;
  border-radius: 20px;
  padding: 20px;
  box-shadow: 0 -2px 20px rgba(0, 0, 0, 0.08);
  margin-top: auto;
}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 16px;
}

.prev-btn,
.next-btn {
  width: 48px;
  height: 48px;
  font-size: 18px;
}

.prev-btn {
  color: #606266;
  border-color: #e4e7ed;
  background: white;
}

.prev-btn:hover:not(:disabled) {
  color: #1a2980;
  border-color: #1a2980;
}

.prev-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.next-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
}

.next-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(26, 41, 128, 0.2);
}

.action-spacer {
  flex: 1;
}

.action-tip {
  margin: 12px 0 0 0;
  font-size: 12px;
  color: #666;
  text-align: center;
}

.completion-message .action-buttons {
  justify-content: flex-start;
  margin-top: 20px;
}

.completion-message .action-buttons .el-button {
  min-width: 120px;
}

/* 侧边栏卡片 */
:deep(.el-card) {
  border-radius: 20px !important;
  border: none !important;
  margin-bottom: 20px;
}

:deep(.el-card__header) {
  border-bottom: 1px solid #f0f0f0 !important;
  padding: 20px 24px !important;
  background: white !important;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 维度卡片 */
.dimension-card :deep(.el-card__body) {
  padding: 20px !important;
}

.dimension-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.dimension-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dimension-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.dimension-name {
  font-size: 14px;
  color: #333;
}

.dimension-status {
  font-size: 12px;
  font-weight: 500;
}

.dimension-status.active {
  color: #1a2980;
}

.dimension-status.completed {
  color: #67c23a;
}

.dimension-status.pending {
  color: #999;
}

/* 会话信息卡片 */
.session-card :deep(.el-card__body) {
  padding: 20px !important;
}

.session-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
}

.info-label {
  color: #666;
}

.info-value {
  color: #333;
  font-weight: 500;
}

/* 小贴士卡片 */
.tips-card :deep(.el-card__body) {
  padding: 20px !important;
}

.tips-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.tip-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  font-size: 14px;
  color: #333;
  line-height: 1.5;
}

.tip-item .el-icon {
  color: #1a2980;
  flex-shrink: 0;
  margin-top: 2px;
}

/* 移动端导航 */
.mobile-nav {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: white;
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.1);
  padding: 12px 20px;
  display: flex;
  justify-content: space-around;
  z-index: 1000;
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  color: #666;
  cursor: pointer;
  transition: color 0.3s;
  flex: 1;
}

.nav-item:hover {
  color: #1a2980;
}

.nav-item .el-icon {
  font-size: 20px;
}

.nav-item span {
  font-size: 12px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .header-content {
    flex-direction: column;
    height: auto;
    padding: 16px 20px;
    gap: 16px;
  }
  
  .left-section {
    width: 100%;
    justify-content: space-between;
  }
  
  .right-info {
    width: 100%;
    justify-content: space-between;
  }
  
  .chat-container {
    padding-right: 0;
    max-height: calc(100vh - 300px);
  }
  
  .message-bubble {
    max-width: 90%;
  }
  
  .completion-message .action-buttons {
    flex-direction: column;
    gap: 12px;
  }
  
  .completion-message .action-buttons .el-button {
    width: 100%;
  }
}
</style>

<style>
/* 帮助对话框样式 */
.help-dialog {
  max-width: 400px;
}

.help-dialog .el-message-box__content {
  white-space: pre-line;
  line-height: 1.8;
  font-size: 14px;
}

/* 全局加载样式 */
.el-loading-mask {
  z-index: 2000 !important;
}
</style>