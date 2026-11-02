<template>
  <div class="ai-interview-process-page">
    <!-- 顶部导航 -->
    <header class="interview-header">
      <div class="header-content">
        <div class="header-left">
          <el-button @click="handleExit" :icon="Close" circle class="exit-btn" />
          <div class="header-title">
            <h1>AI 模拟面试</h1>
            <div class="interview-meta">
              <el-tag type="primary">{{ interviewType }}</el-tag>
              <span class="position">{{ targetPosition }}</span>
            </div>
          </div>
        </div>
        <div class="header-right">
          <div class="timer-section">
            <el-icon><Timer /></el-icon>
            <span class="timer-text">{{ formattedTime }}</span>
          </div>
          <div class="question-counter">
            <el-tag type="success">问题: {{ questionCount }}/6</el-tag>
          </div>
        </div>
      </div>
    </header>

    <!-- 对话区域 -->
    <main class="chat-main" v-if="!showResult">
      <div class="chat-container">
        <div class="chat-messages" ref="messagesContainer">
          <!-- 欢迎消息 -->
          <div class="message system-message">
            <div class="message-content">
              <el-icon class="system-icon"><InfoFilled /></el-icon>
              <span>{{ welcomeMessage }}</span>
            </div>
          </div>

          <!-- AI消息 -->
          <div v-for="(msg, index) in chatMessages" :key="index"
               :class="['message', msg.role === 'user' ? 'user-message' : msg.role === 'feedback' ? 'feedback-message' : 'ai-message']">
            <div v-if="msg.role === 'assistant'" class="message-avatar">
              <el-avatar :size="40" class="ai-avatar">
                <el-icon><User /></el-icon>
              </el-avatar>
            </div>
            <!-- 反馈气泡 -->
            <div v-if="msg.role === 'feedback'" class="feedback-bubble">
              <el-icon class="feedback-icon"><Comment /></el-icon>
              <div class="feedback-body">
                <span class="feedback-label">AI实时反馈</span>
                <pre class="feedback-text">{{ msg.content }}</pre>
              </div>
            </div>
            <!-- 普通消息 -->
            <div v-else class="message-content">
              <div class="message-text">{{ msg.content }}</div>
            </div>
            <div v-if="msg.role === 'user'" class="message-avatar">
              <el-avatar :size="40" class="user-avatar">{{ userName.charAt(0) }}</el-avatar>
            </div>
          </div>

          <!-- AI正在输入 -->
          <div v-if="isAiTyping" class="message ai-message">
            <div class="message-avatar">
              <el-avatar :size="40" class="ai-avatar">
                <el-icon><User /></el-icon>
              </el-avatar>
            </div>
            <div class="message-content typing">
              <div class="typing-indicator">
                <span></span>
                <span></span>
                <span></span>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区域 -->
        <div class="chat-input-area">
          <el-input
            v-model="userInput"
            type="textarea"
            :rows="4"
            placeholder="输入您的回答，展示您的专业能力..."
            @keydown.ctrl.enter="sendMessage"
            :disabled="isAiTyping || interviewCompleted"
            maxlength="1000"
            show-word-limit
            class="chat-input"
          />
          <div class="input-actions">
            <div class="input-hints">
              <span class="hint-item"><el-icon><TopRight /></el-icon> Ctrl + Enter 发送</span>
              <span class="hint-item"><el-icon><ChatLineSquare /></el-icon> 保持专业礼貌</span>
            </div>
            <el-button
              type="primary"
              size="large"
              @click="sendMessage"
              :loading="isAiTyping"
              :disabled="!userInput.trim() || interviewCompleted"
              class="send-btn"
            >
              <el-icon><Promotion /></el-icon>
              发送回答
            </el-button>
          </div>
        </div>
      </div>
    </main>

    <!-- 结果页面 -->
    <main class="result-main" v-else>
      <div class="result-container">
        <div class="result-header">
          <el-icon class="result-icon" color="#67c23a"><CircleCheck /></el-icon>
          <h1 class="result-title">面试完成！</h1>
          <p class="result-subtitle">感谢您的参与，AI正在生成您的面试评估报告...</p>
        </div>

        <div class="result-stats">
          <div class="stat-item">
            <el-icon><Clock /></el-icon>
            <span class="stat-label">用时</span>
            <span class="stat-value">{{ formattedDuration }}</span>
          </div>
          <div class="stat-item">
            <el-icon><ChatDotRound /></el-icon>
            <span class="stat-label">回答问题</span>
            <span class="stat-value">{{ questionCount }} 个</span>
          </div>
        </div>

        <div class="result-actions">
          <el-button
            @click="generateReport"
            type="primary"
            size="large"
            class="report-btn"
            :loading="generatingReport"
          >
            <el-icon><Document /></el-icon>
            查看评估报告
          </el-button>
          <el-button @click="goToHistory" size="large">
            <el-icon><FolderOpened /></el-icon>
            查看历史记录
          </el-button>
          <el-button @click="goHome" size="large">
            <el-icon><House /></el-icon>
            返回首页
          </el-button>
        </div>
      </div>
    </main>

    <!-- 退出确认对话框 -->
    <el-dialog
      v-model="exitDialogVisible"
      title="确认退出"
      width="400px"
      :close-on-click-modal="false"
    >
      <div class="exit-dialog-content">
        <el-icon class="warning-icon"><WarningFilled /></el-icon>
        <p>确定要退出当前AI面试吗？</p>
        <p class="exit-warning">退出后当前对话记录将不会保存</p>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="exitDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="forceExit">确定退出</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Close, Timer, User, Comment, InfoFilled, TopRight, ChatLineSquare,
  Promotion, CircleCheck, Clock, ChatDotRound, Document, FolderOpened,
  House, WarningFilled
} from '@element-plus/icons-vue'
import { saveInterviewReportSnapshot, appendInterviewHistory } from '../utils/aiInterviewStorage.js'

const router = useRouter()
const route = useRoute()

// 基础数据
const sessionId = ref(route.query.sessionId || '')
const interviewType = ref(route.query.interviewType || '技术')
const targetPosition = ref(route.query.targetPosition || '职位')
const personality = ref(route.query.personality || '专业导师')
const welcomeMessage = ref(route.query.welcomeMessage || '欢迎参加AI面试！')
const userName = ref('候选人')

// 对话数据
const chatMessages = ref([])
const userInput = ref('')
const isAiTyping = ref(false)
const questionCount = ref(0)
const interviewCompleted = ref(false)
const showResult = ref(false)
const generatingReport = ref(false)
const exitDialogVisible = ref(false)

// 计时器
const timer = ref(0)
let timerInterval = null

// 引用
const messagesContainer = ref(null)

const formattedTime = computed(() => {
  const mins = Math.floor(timer.value / 60)
  const secs = timer.value % 60
  return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
})

const formattedDuration = computed(() => {
  const mins = Math.floor(timer.value / 60)
  const secs = timer.value % 60
  return `${mins}分${secs}秒`
})

// 生命周期
onMounted(() => {
  const storedName = localStorage.getItem('userName')
  if (storedName) {
    userName.value = storedName
  }

  // 添加AI的第一条消息
  if (route.query.firstMessage) {
    chatMessages.value.push({
      role: 'assistant',
      content: route.query.firstMessage
    })
  }

  startTimer()
  scrollToBottom()
})

onBeforeUnmount(() => {
  if (timerInterval) {
    clearInterval(timerInterval)
  }
})

// 方法
const startTimer = () => {
  timerInterval = setInterval(() => {
    timer.value++
  }, 1000)
}

const stopTimer = () => {
  if (timerInterval) {
    clearInterval(timerInterval)
    timerInterval = null
  }
}

const scrollToBottom = async () => {
  await nextTick()
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

const sendMessage = async () => {
  if (!userInput.value.trim() || isAiTyping.value) return

  const message = userInput.value.trim()
  userInput.value = ''

  // 添加用户消息
  chatMessages.value.push({ role: 'user', content: message })
  await nextTick()
  scrollToBottom()

  isAiTyping.value = true

  try {
    const response = await fetch('http://localhost:3000/api/interview/submit-answer', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        sessionId: sessionId.value,
        userAnswer: message
      })
    })

    const result = await response.json()

    if (result.code === 0) {
      // 先插入 AI 实时反馈（挂在用户消息后，独立气泡展示）
      if (result.data.feedback) {
        chatMessages.value.push({
          role: 'feedback',
          content: result.data.feedback
        })
      }
      // 再插入 AI 下一题
      chatMessages.value.push({
        role: 'assistant',
        content: result.data.nextMessage
      })
      questionCount.value = result.data.questionCount

      if (result.data.isCompleted) {
        interviewCompleted.value = true
        setTimeout(() => {
          showResult.value = true
          stopTimer()
          ElMessage.success('面试完成！')
        }, 2000)
      }
    } else {
      ElMessage.error(result.msg || '发送失败')
    }
  } catch (error) {
    console.error('发送消息失败:', error)
    ElMessage.error('网络错误，请稍后重试')
  } finally {
    isAiTyping.value = false
    await nextTick()
    scrollToBottom()
  }
}

// 创建默认报告（当AI报告解析失败时使用）
const createDefaultReport = () => {
  return {
    totalScore: 75,
    communicationScore: 75,
    technicalScore: 75,
    logicScore: 75,
    strengths: [
      '完成了完整的面试流程',
      '展现了良好的沟通态度',
      '对面试问题有基本的理解'
    ],
    weaknesses: [
      '某些技术领域还需要深入学习',
      '可以更详细地阐述项目经验',
      '建议加强实际问题的解决能力'
    ],
    overallFeedback: '您已顺利完成本次AI模拟面试。整体表现良好，展现了基本的职业素养和沟通能力。建议在技术深度和项目经验方面继续提升，多参与实际项目的开发和实践。',
    suggestions: [
      '持续学习相关技术，保持对行业动态的关注',
      '在面试前充分准备，深入理解职位要求',
      '多参与实际项目，积累丰富的实战经验'
    ]
  }
}

const generateReport = async () => {
  generatingReport.value = true

  try {
    console.log('[AI面试] 开始生成报告')
    console.log('[AI面试] sessionId:', sessionId.value)
    console.log('[AI面试] userId:', localStorage.getItem('userId'))

    ElMessage.info('AI正在分析您的面试表现...')

    const response = await fetch('http://localhost:3000/api/interview/generate-report', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        sessionId: sessionId.value,
        userId: localStorage.getItem('userId')
      })
    })

    console.log('[AI面试] 报告生成响应状态:', response.status)

    const result = await response.json()

    console.log('[AI面试] 报告生成响应:', result)
    console.log('[AI面试] 报告数据类型:', typeof result.data?.report)

    if (result.code === 0) {
      ElMessage.success('报告生成成功！')

      let reportData = result.data.report
      if (typeof reportData === 'string') {
        console.log('[AI面试] 原始报告字符串:', reportData)

        const jsonMatch = reportData.match(/\{[\s\S]*\}/)
        if (jsonMatch) {
          console.log('[AI面试] 提取的JSON:', jsonMatch[0])
          try {
            reportData = JSON.parse(jsonMatch[0])
          } catch (e) {
            console.error('[AI面试] JSON解析失败:', e)
            reportData = createDefaultReport()
          }
        } else {
          console.warn('[AI面试] 没有找到JSON格式，使用默认报告')
          reportData = createDefaultReport()
        }
      } else if (reportData && typeof reportData === 'object') {
        // Node 服务已返回结构化报告
      } else {
        reportData = createDefaultReport()
      }

      console.log('[AI面试] 最终报告数据:', reportData)

      const qCount = result.data.questionCount ?? reportData.questionCount ?? 6
      const dur = result.data.duration ?? reportData.duration ?? 10

      sessionStorage.setItem('interviewReport', JSON.stringify(reportData))
      sessionStorage.setItem('interviewSessionId', sessionId.value)
      sessionStorage.setItem('interviewQuestionCount', String(qCount))
      sessionStorage.setItem('interviewDuration', String(dur))

      saveInterviewReportSnapshot(sessionId.value, reportData, {
        questionCount: qCount,
        duration: dur
      })
      appendInterviewHistory({
        sessionId: sessionId.value,
        interviewType: reportData.interviewType || interviewType.value,
        targetPosition: reportData.targetPosition || targetPosition.value,
        personality: reportData.personality || personality.value,
        totalScore: reportData.totalScore,
        duration: dur,
        questionCount: qCount,
        createdAt: Date.now()
      })

      router.push({
        path: '/userAIInterviewReport',
        query: {
          sessionId: sessionId.value,
          fromSession: 'true'
        }
      })
    } else {
      throw new Error(result.msg || '生成报告失败')
    }
  } catch (error) {
    console.error('[AI面试] 生成报告失败:', error)
    console.error('[AI面试] 错误详情:', error.message)
    ElMessage.error('生成报告失败: ' + error.message)
  } finally {
    generatingReport.value = false
  }
}

const handleExit = () => {
  exitDialogVisible.value = true
}

const forceExit = () => {
  stopTimer()
  exitDialogVisible.value = false
  router.push('/userMockInterview')
}

const goToHistory = () => {
  router.push('/userInterviewHistory')
}

const goHome = () => {
  router.push('/userHome')
}
</script>

<style scoped>
.ai-interview-process-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  display: flex;
  flex-direction: column;
}

/* 顶部导航 */
.interview-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 1000;
}

.header-content {
  max-width: 1200px;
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

.exit-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid #dcdfe6;
  transition: all 0.3s;
}

.exit-btn:hover {
  color: #f56c6c;
  border-color: #f56c6c;
  background: rgba(245, 108, 108, 0.05);
}

.header-title h1 {
  margin: 0;
  font-size: 22px;
  font-weight: bold;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.interview-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 4px;
}

.interview-meta .position {
  font-size: 14px;
  color: #666;
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.timer-section {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: rgba(26, 41, 128, 0.05);
  border-radius: 20px;
  color: #1a2980;
  font-weight: 500;
}

.timer-text {
  font-size: 16px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

/* 对话区域 */
.chat-main {
  flex: 1;
  max-width: 1000px;
  margin: 0 auto;
  width: 100%;
  padding: 20px;
  display: flex;
  flex-direction: column;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 20px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  height: calc(100vh - 150px);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

.message {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.ai-message {
  flex-direction: row;
}

.user-message {
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.ai-avatar {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
}

.user-avatar {
  background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
}

.message-content {
  max-width: 70%;
  padding: 16px 20px;
  border-radius: 16px;
  line-height: 1.6;
}

.ai-message .message-content {
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
  border: 1px solid rgba(26, 41, 128, 0.1);
  border-top-left-radius: 4px;
}

.user-message .message-content {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  border-top-right-radius: 4px;
}

.message-text {
  font-size: 15px;
  color: #333;
}

.user-message .message-text {
  color: white;
}

.message-feedback {
  margin-top: 12px;
  padding: 12px;
  background: rgba(103, 194, 58, 0.1);
  border-radius: 8px;
  font-size: 13px;
  color: #67c23a;
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

/* 独立反馈气泡 */
.feedback-message {
  display: flex;
  justify-content: center;
  margin-bottom: 16px;
}

.feedback-bubble {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  background: linear-gradient(135deg, rgba(38,208,206,0.08) 0%, rgba(103,194,58,0.08) 100%);
  border: 1px solid rgba(38, 208, 206, 0.3);
  border-radius: 12px;
  padding: 14px 18px;
  max-width: 85%;
  width: 100%;
}

.feedback-icon {
  color: #26d0ce;
  font-size: 18px;
  margin-top: 2px;
  flex-shrink: 0;
}

.feedback-body {
  flex: 1;
}

.feedback-label {
  display: block;
  font-size: 12px;
  font-weight: 700;
  color: #26a69a;
  margin-bottom: 6px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.feedback-text {
  font-size: 13px;
  color: #444;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
  margin: 0;
  font-family: inherit;
}

.feedback-content {
  flex: 1;
}

.feedback-label {
  font-weight: 600;
}

.system-message {
  display: flex;
  justify-content: center;
  margin-bottom: 24px;
}

.system-message .message-content {
  background: rgba(26, 41, 128, 0.05);
  padding: 12px 20px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #1a2980;
  font-size: 14px;
}

.system-icon {
  color: #26d0ce;
  font-size: 16px;
}

.typing-indicator {
  display: flex;
  gap: 6px;
  padding: 8px 0;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  background: #1a2980;
  border-radius: 50%;
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.4;
  }
  30% {
    transform: translateY(-10px);
    opacity: 1;
  }
}

.chat-input-area {
  border-top: 1px solid #e4e7ed;
  padding: 20px;
  background: white;
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
}

.input-hints {
  display: flex;
  gap: 16px;
}

.hint-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #999;
}

.send-btn {
  height: 44px;
  padding: 0 24px;
  border-radius: 12px;
  font-weight: 500;
}

/* 结果页面 */
.result-main {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
}

.result-container {
  text-align: center;
  max-width: 600px;
  width: 100%;
}

.result-header {
  margin-bottom: 40px;
}

.result-icon {
  font-size: 80px;
  margin-bottom: 24px;
}

.result-title {
  font-size: 32px;
  font-weight: bold;
  color: #333;
  margin: 0 0 12px 0;
}

.result-subtitle {
  font-size: 16px;
  color: #666;
  margin: 0;
}

.result-stats {
  display: flex;
  justify-content: center;
  gap: 40px;
  margin-bottom: 40px;
  padding: 24px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.stat-item .el-icon {
  font-size: 32px;
  color: #26d0ce;
}

.stat-label {
  font-size: 14px;
  color: #999;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #1a2980;
}

.result-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.result-actions .el-button {
  height: 48px;
  border-radius: 12px;
  font-size: 16px;
}

.report-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  color: white;
}

/* 对话框 */
.exit-dialog-content {
  text-align: center;
  padding: 20px 0;
}

.warning-icon {
  font-size: 48px;
  color: #e6a23c;
  margin-bottom: 16px;
}

.exit-dialog-content p {
  margin: 8px 0;
  font-size: 16px;
  color: #333;
}

.exit-warning {
  color: #f56c6c !important;
  font-size: 14px !important;
}

.dialog-footer {
  display: flex;
  justify-content: center;
  gap: 12px;
}

:deep(.el-textarea__inner) {
  border-radius: 12px;
  border: 2px solid #e4e7ed;
  font-size: 15px;
  line-height: 1.6;
}

:deep(.el-textarea__inner:focus) {
  border-color: #1a2980;
  box-shadow: 0 0 0 2px rgba(26, 41, 128, 0.1);
}
</style>
