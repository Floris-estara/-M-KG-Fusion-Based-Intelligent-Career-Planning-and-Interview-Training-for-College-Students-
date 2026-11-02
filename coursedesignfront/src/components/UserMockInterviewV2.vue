<template>
  <div class="interview-v2-page">
    <!-- 顶部导航 -->
    <header class="interview-header">
      <div class="header-content">
        <el-button @click="goBack" :icon="ArrowLeft" circle class="back-btn" />
        <div class="header-title">
          <h1>模拟面试</h1>
          <p>选择您想要的面试模式</p>
        </div>
      </div>
    </header>

    <!-- 模式选择页面 -->
    <main class="mode-selection-main" v-if="!interviewStarted">
      <div class="mode-cards-container">
        <!-- 传统问题模式 -->
        <el-card class="mode-card traditional-card" @click="selectMode('traditional')" shadow="hover">
          <div class="card-icon">
            <el-icon :size="48"><Document /></el-icon>
          </div>
          <h2>传统问题模式</h2>
          <p class="card-description">
            基于预设的面试题目库进行答题，适合系统性的面试练习。题目涵盖技术、HR、产品等多个方向。
          </p>
          <ul class="card-features">
            <li><el-icon><Check /></el-icon> 预设精选题目</li>
            <li><el-icon><Check /></el-icon> 标准化评分</li>
            <li><el-icon><Check /></el-icon> 适合快速练习</li>
            <li><el-icon><Check /></el-icon> 可查看历史记录</li>
          </ul>
          <el-button type="primary" size="large" class="select-btn">
            选择此模式
          </el-button>
        </el-card>

        <!-- AI对话模式 -->
        <el-card class="mode-card ai-card" @click="selectMode('ai')" shadow="hover">
          <div class="ai-badge">
            <el-icon><MagicStick /></el-icon>
            AI 智能驱动
          </div>
          <div class="card-icon">
            <el-icon :size="48"><ChatDotRound /></el-icon>
          </div>
          <h2>AI 对话模式</h2>
          <p class="card-description">
            与AI面试官实时对话，获得个性化面试体验。AI会根据你的回答动态调整问题深度。
          </p>
          <ul class="card-features">
            <li><el-icon><Check /></el-icon> 智能对话交互</li>
            <li><el-icon><Check /></el-icon> 实时反馈建议</li>
            <li><el-icon><Check /></el-icon> 动态调整难度</li>
            <li><el-icon><Check /></el-icon> 生成详细报告</li>
          </ul>
          <el-button type="primary" size="large" class="select-btn ai-btn">
            选择此模式
          </el-button>
        </el-card>
      </div>
    </main>

    <!-- 传统面试配置 -->
    <main class="config-main" v-if="showTraditionalConfig">
      <el-card class="config-card">
        <template #header>
          <h2><el-icon><Setting /></el-icon> 传统面试配置</h2>
        </template>

        <el-form :model="traditionalForm" label-width="100px">
          <el-form-item label="面试类型">
            <el-select v-model="traditionalForm.type" placeholder="选择类型">
              <el-option label="技术面试" value="technical" />
              <el-option label="HR面试" value="hr" />
              <el-option label="产品面试" value="product" />
              <el-option label="运营面试" value="operation" />
              <el-option label="设计面试" value="design" />
            </el-select>
          </el-form-item>

          <el-form-item label="目标职位">
            <el-input v-model="traditionalForm.position" placeholder="如：前端开发工程师" />
          </el-form-item>

          <el-form-item label="难度级别">
            <el-select v-model="traditionalForm.difficulty">
              <el-option label="初级" value="初级" />
              <el-option label="中级" value="中级" />
              <el-option label="高级" value="高级" />
            </el-select>
          </el-form-item>
        </el-form>

        <div class="action-buttons">
          <el-button @click="interviewStarted = false">返回</el-button>
          <el-button type="primary" @click="startTraditionalInterview" :loading="starting">
            开始面试
          </el-button>
        </div>
      </el-card>
    </main>

    <!-- AI面试配置 -->
    <main class="config-main" v-if="showAIConfig">
      <el-card class="config-card ai-config-card">
        <template #header>
          <h2><el-icon><MagicStick /></el-icon> AI 智能面试配置</h2>
        </template>

        <el-form :model="aiForm" label-width="100px">
          <el-form-item label="面试类型">
            <el-select v-model="aiForm.interviewType">
              <el-option label="技术面试" value="技术" />
              <el-option label="HR面试" value="HR" />
              <el-option label="产品面试" value="产品" />
              <el-option label="综合面试" value="综合" />
            </el-select>
          </el-form-item>

          <el-form-item label="目标职位">
            <el-input v-model="aiForm.targetPosition" placeholder="如：高级前端工程师" />
          </el-form-item>

          <el-form-item label="难度级别">
            <el-select v-model="aiForm.difficulty">
              <el-option label="初级" value="初级" />
              <el-option label="中级" value="中级" />
              <el-option label="高级" value="高级" />
              <el-option label="专家级" value="专家级" />
            </el-select>
          </el-form-item>

          <el-form-item label="公司类型">
            <el-select v-model="aiForm.companyType">
              <el-option label="互联网大厂" value="互联网大厂" />
              <el-option label="创业公司" value="创业公司" />
              <el-option label="传统企业" value="传统企业" />
              <el-option label="外企" value="外企" />
            </el-select>
          </el-form-item>

          <el-form-item label="提问依据">
            <el-switch
              v-model="aiForm.useResumeContext"
              active-text="结合档案与简历提问"
              inactive-text="通用岗位能力（不读简历）"
              inline-prompt
              style="--el-switch-on-color: #1a2980"
            />
            <p class="personality-hint">关闭后按岗位通用能力提问；开启则结合你在画像中的简历摘要追问。</p>
          </el-form-item>

          <el-form-item label="面试官人格">
            <div class="personality-buttons">
              <el-button
                :type="aiForm.personality === '知心学姐' ? 'primary' : 'default'"
                class="personality-btn"
                @click="aiForm.personality = '知心学姐'"
              >
                <el-icon><Sunny /></el-icon>
                知心学姐
              </el-button>
              <el-button
                :type="aiForm.personality === '专业导师' ? 'primary' : 'default'"
                class="personality-btn"
                @click="aiForm.personality = '专业导师'"
              >
                <el-icon><Reading /></el-icon>
                专业导师
              </el-button>
              <el-button
                :type="aiForm.personality === '犀利HR' ? 'primary' : 'default'"
                class="personality-btn"
                @click="aiForm.personality = '犀利HR'"
              >
                <el-icon><Aim /></el-icon>
                犀利HR
              </el-button>
            </div>
            <p class="personality-hint">选择面试官风格，将影响提问语气与反馈方式</p>
          </el-form-item>
        </el-form>

        <div class="ai-tip">
          <el-alert
            title="💡 AI面试说明：AI面试官会根据您选择的配置进行个性化提问，并在每个回答后给予实时反馈和建议。"
            type="info"
            :closable="false"
            show-icon
          />
        </div>

        <div class="action-buttons">
          <el-button @click="interviewStarted = false">返回</el-button>
          <el-button type="primary" @click="startAIInterview" :loading="starting">
            <el-icon><VideoPlay /></el-icon>
            开始AI面试
          </el-button>
        </div>
      </el-card>
    </main>

    <!-- AI面试对话界面 -->
    <div class="ai-interview-interface" v-if="aiInterviewActive">
      <div class="chat-container">
        <div class="chat-header">
          <div class="interviewer-info">
            <el-avatar :size="50" class="ai-avatar">
              <el-icon><User /></el-icon>
            </el-avatar>
            <div>
              <h3>AI 面试官</h3>
              <p>{{ aiForm.interviewType }}面试 | {{ aiForm.targetPosition }}</p>
            </div>
          </div>
          <div class="chat-stats">
            <el-tag>问题: {{ questionCount }}/6</el-tag>
            <el-tag type="success">{{ formattedDuration }}</el-tag>
          </div>
        </div>

        <div class="chat-messages" ref="messagesContainer">
          <div v-for="(msg, index) in chatMessages" :key="index"
               :class="['message', msg.role === 'user' ? 'user-message' : 'ai-message']">
            <div v-if="msg.role === 'assistant'" class="message-avatar">
              <el-avatar :size="36">
                <el-icon><User /></el-icon>
              </el-avatar>
            </div>
            <div class="message-content">
              <div class="message-text">{{ msg.content }}</div>
              <div v-if="msg.feedback" class="message-feedback">
                <el-icon><Comment /></el-icon>
                {{ msg.feedback }}
              </div>
            </div>
            <div v-if="msg.role === 'user'" class="message-avatar">
              <el-avatar :size="36">{{ userName.charAt(0) }}</el-avatar>
            </div>
          </div>

          <div v-if="isAiTyping" class="message ai-message">
            <div class="message-avatar">
              <el-avatar :size="36">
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

        <div class="chat-input-area">
          <el-input
            v-model="userInput"
            type="textarea"
            :rows="3"
            placeholder="输入您的回答..."
            @keydown.ctrl.enter="sendMessage"
            :disabled="isAiTyping || interviewCompleted"
          />
          <div class="input-actions">
            <span class="input-hint">Ctrl + Enter 发送</span>
            <el-button
              type="primary"
              @click="sendMessage"
              :loading="isAiTyping"
              :disabled="!userInput.trim() || interviewCompleted"
            >
              发送
            </el-button>
          </div>
        </div>

        <!-- 面试完成操作 -->
        <div class="completion-actions" v-if="interviewCompleted">
          <el-button type="success" size="large" @click="generateAIReport" :loading="generatingReport">
            <el-icon><Document /></el-icon>
            查看评估报告
          </el-button>
          <el-button @click="resetInterview">重新开始</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, Document, Check, MagicStick, ChatDotRound, Setting,
  VideoPlay, User, Comment, Sunny, Reading, Aim
} from '@element-plus/icons-vue'

const router = useRouter()

// 状态管理
const interviewStarted = ref(false)
const showTraditionalConfig = ref(false)
const showAIConfig = ref(false)
const aiInterviewActive = ref(false)
const starting = ref(false)

// 表单数据
const traditionalForm = ref({
  type: 'technical',
  position: '',
  difficulty: '中级'
})

const aiForm = ref({
  interviewType: '技术',
  targetPosition: '',
  difficulty: '中级',
  companyType: '互联网大厂',
  personality: '专业导师',
  useResumeContext: true
})

// AI面试状态
const sessionId = ref('')
const chatMessages = ref([])
const userInput = ref('')
const isAiTyping = ref(false)
const questionCount = ref(0)
const interviewCompleted = ref(false)
const timer = ref(0)
let timerInterval = null
const userName = ref('候选人')
const messagesContainer = ref(null)
const generatingReport = ref(false)

const formattedDuration = computed(() => {
  const mins = Math.floor(timer.value / 60)
  const secs = timer.value % 60
  return `${mins}:${secs.toString().padStart(2, '0')}`
})

// 获取用户信息
onMounted(() => {
  const storedName = localStorage.getItem('userName')
  if (storedName) {
    userName.value = storedName
  }
})

// 方法
const goBack = () => {
  if (aiInterviewActive.value) {
    ElMessageBox.confirm('确定要退出当前AI面试吗？进度将不会保存。', '确认退出', {
      type: 'warning'
    }).then(() => {
      resetInterview()
      interviewStarted.value = false
    }).catch(() => {})
  } else {
    router.push('/userHome')
  }
}

const selectMode = (mode) => {
  interviewStarted.value = true
  if (mode === 'traditional') {
    showTraditionalConfig.value = true
  } else {
    showAIConfig.value = true
  }
}

const startTraditionalInterview = async () => {
  starting.value = true
  try {
    const userId = localStorage.getItem('userId')
    const token = localStorage.getItem('token') || ''
    if (!userId) {
      ElMessage.warning('请先登录')
      return
    }

    const response = await fetch(
      `http://localhost:8080/interview/createWithQuestions?userId=${userId}&interviewType=${traditionalForm.value.type}`,
      {
        method: 'GET',
        headers: {
          Authorization: token
        }
      }
    )

    const result = await response.json()
    if (result.code === 0 || result.code === 200) {
      ElMessage.success('面试创建成功！')
      router.push({
        path: '/userInterviewProcess',
        query: {
          interviewId: result.data.id,
          type: traditionalForm.value.type,
          targetPosition: traditionalForm.value.position,
          difficulty: traditionalForm.value.difficulty
        }
      })
    }
  } catch (error) {
    ElMessage.error('创建面试失败：' + error.message)
  } finally {
    starting.value = false
  }
}

const startAIInterview = async () => {
  starting.value = true
  try {
    ElMessage.info('AI面试官正在准备，请稍候...')

    const uid = localStorage.getItem('userId')
    const response = await fetch('http://localhost:3000/api/interview/init', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        interviewType: aiForm.value.interviewType,
        targetPosition: aiForm.value.targetPosition,
        difficulty: aiForm.value.difficulty,
        companyType: aiForm.value.companyType,
        personality: aiForm.value.personality || '专业导师',
        userId: Number(uid) || 0,
        useResumeContext: aiForm.value.useResumeContext !== false
      })
    })

    const result = await response.json().catch(() => ({ code: -1, msg: '响应解析失败' }))
    if (!response.ok) {
      throw new Error(result.msg || `AI服务异常: ${response.status}`)
    }
    if (result.code === 0) {
      sessionId.value = result.data.sessionId
      chatMessages.value = [
        { role: 'assistant', content: result.data.welcomeMessage },
        { role: 'assistant', content: result.data.firstMessage }
      ]
      aiInterviewActive.value = true
      questionCount.value = 0
      startTimer()

      await nextTick()
      scrollToBottom()

      ElMessage.success('AI面试已开始！')
    }
  } catch (error) {
    ElMessage.error('初始化AI面试失败：' + error.message)
  } finally {
    starting.value = false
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
      chatMessages.value.push({
        role: 'assistant',
        content: result.data.nextMessage,
        feedback: result.data.feedback || ''
      })
      questionCount.value = result.data.questionCount

      if (result.data.isCompleted) {
        interviewCompleted.value = true
        stopTimer()
        ElMessage.success('面试完成！')
      }
    }
  } catch (error) {
    ElMessage.error('发送失败：' + error.message)
  } finally {
    isAiTyping.value = false
    await nextTick()
    scrollToBottom()
  }
}

const generateAIReport = async () => {
  generatingReport.value = true
  try {
    const response = await fetch('http://localhost:3000/api/interview/generate-report', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        sessionId: sessionId.value,
        userId: localStorage.getItem('userId')
      })
    })

    const result = await response.json()
    if (result.code === 0) {
      await autoTuneLearningPlanByInterview(result.data?.report)
      // 跳转到报告页面，传递报告数据
      router.push({
        path: '/userAIInterviewReport',
        query: {
          isAIInterview: 'true',
          report: result.data.report,
          questionCount: result.data.questionCount,
          duration: result.data.duration
        }
      })
    }
  } catch (error) {
    ElMessage.error('生成报告失败：' + error.message)
  } finally {
    generatingReport.value = false
  }
}

const autoTuneLearningPlanByInterview = async (reportRaw) => {
  const uid = Number(localStorage.getItem('userId') || 0)
  if (!uid) return

  let report = reportRaw
  if (typeof reportRaw === 'string') {
    try {
      report = JSON.parse(reportRaw)
    } catch {
      report = {}
    }
  }

  const weakSet = new Set()
  const communication = Number(report?.communicationScore ?? 100)
  const logic = Number(report?.logicScore ?? 100)
  const technical = Number(report?.technicalScore ?? 100)
  if (communication < 70) weakSet.add('沟通表达')
  if (logic < 70) weakSet.add('逻辑思维')
  if (technical < 70) weakSet.add('技术能力')
  ;(Array.isArray(report?.weaknesses) ? report.weaknesses : []).forEach((w) => {
    const text = String(w || '')
    if (text.includes('抗压')) weakSet.add('抗压能力')
    if (text.includes('沟通') || text.includes('表达')) weakSet.add('沟通表达')
    if (text.includes('逻辑')) weakSet.add('逻辑思维')
  })

  try {
    await fetch('http://127.0.0.1:8080/api/learning/auto-tune-plan', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        userId: uid,
        source: 'interview',
        weakDimensions: Array.from(weakSet)
      })
    })
  } catch (e) {
    console.warn('模拟面试调参回写失败:', e?.message || e)
  }

  persistInterviewSuggestionsAsTasks(report)
}

const persistInterviewSuggestionsAsTasks = (report) => {
  try {
    const username = localStorage.getItem('username') || 'user'
    const key = `interview_recommended_tasks_${username}`
    const weaknesses = Array.isArray(report?.weaknesses) ? report.weaknesses : []
    const improvements = Array.isArray(report?.improvementSuggestions)
      ? report.improvementSuggestions
      : (Array.isArray(report?.suggestions) ? report.suggestions : [])
    const chunks = [...weaknesses, ...improvements]
      .map(x => String(x || '').trim())
      .filter(Boolean)

    const fallback = [
      '针对沟通表达进行 STAR 结构化回答训练',
      '针对技术深度进行岗位核心知识点查漏补缺',
      '针对逻辑思维进行问题拆解与追问演练'
    ]
    const sourceTexts = chunks.length ? chunks : fallback

    const tasks = sourceTexts.slice(0, 3).map((text, idx) => ({
      id: `interview_task_${Date.now()}_${idx}`,
      title: `面试改进任务 ${idx + 1}`,
      description: text,
      deadline: idx === 0 ? '今日截止' : idx === 1 ? '3天后截止' : '7天后截止',
      completed: false,
      source: 'interview_suggestion',
      resourceUrl: 'https://www.bilibili.com/',
      provider: 'interview-ai',
      resourceType: 'article',
      createdAt: Date.now()
    }))

    const old = JSON.parse(localStorage.getItem(key) || '[]')
    const merged = [...tasks, ...(Array.isArray(old) ? old : [])].slice(0, 12)
    localStorage.setItem(key, JSON.stringify(merged))
  } catch (e) {
    console.warn('保存面试建议任务失败:', e)
  }
}

const resetInterview = () => {
  sessionId.value = ''
  chatMessages.value = []
  userInput.value = ''
  isAiTyping.value = false
  questionCount.value = 0
  interviewCompleted.value = false
  aiInterviewActive.value = false
  showTraditionalConfig.value = false
  showAIConfig.value = false
  interviewStarted.value = false
  stopTimer()
  timer.value = 0
}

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
</script>

<style scoped>
.interview-v2-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
}

/* 顶部导航 */
.interview-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 20px;
  height: 70px;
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
  transition: all 0.3s;
}

.back-btn:hover {
  color: #1a2980;
  border-color: #1a2980;
}

.header-title h1 {
  margin: 0;
  font-size: 24px;
  font-weight: bold;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.header-title p {
  margin: 4px 0 0 0;
  font-size: 14px;
  color: #666;
}

/* 模式选择 */
.mode-selection-main {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 20px;
}

.mode-cards-container {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(400px, 1fr));
  gap: 30px;
}

.mode-card {
  border-radius: 24px;
  padding: 40px;
  cursor: pointer;
  transition: all 0.4s;
  border: 2px solid transparent;
  position: relative;
  overflow: hidden;
}

.mode-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 6px;
}

.traditional-card::before {
  background: linear-gradient(90deg, #409eff 0%, #66b1ff 100%);
}

.ai-card::before {
  background: linear-gradient(90deg, #1a2980 0%, #26d0ce 50%, #ff9a3c 100%);
}

.mode-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.15);
}

.ai-badge {
  position: absolute;
  top: 20px;
  right: 20px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
}

.card-icon {
  width: 80px;
  height: 80px;
  margin: 0 auto 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 20px;
}

.traditional-card .card-icon {
  background: linear-gradient(135deg, rgba(64, 158, 255, 0.1) 0%, rgba(64, 158, 255, 0.05) 100%);
  color: #409eff;
}

.ai-card .card-icon {
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.1) 0%, rgba(38, 208, 206, 0.05) 100%);
  color: #1a2980;
}

.mode-card h2 {
  font-size: 24px;
  font-weight: 700;
  color: #333;
  margin: 0 0 16px 0;
}

.card-description {
  color: #666;
  line-height: 1.8;
  margin-bottom: 24px;
}

.card-features {
  list-style: none;
  padding: 0;
  margin: 0 0 32px 0;
}

.card-features li {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #555;
  margin-bottom: 12px;
  font-size: 14px;
}

.card-features .el-icon {
  color: #67c23a;
}

.select-btn {
  width: 100%;
  height: 48px;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 600;
}

.ai-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  color: white;
}

/* 配置页面 */
.config-main {
  max-width: 800px;
  margin: 40px auto;
  padding: 0 20px;
}

.config-card {
  border-radius: 20px;
}

.ai-config-card {
  border: 2px solid transparent;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.02) 0%, rgba(38, 208, 206, 0.02) 100%);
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

.ai-tip {
  margin: 20px 0;
}

.action-buttons {
  display: flex;
  justify-content: flex-end;
  gap: 16px;
  margin-top: 24px;
}

/* AI对话界面 */
.ai-interview-interface {
  height: calc(100vh - 70px);
  display: flex;
  flex-direction: column;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  max-width: 1000px;
  margin: 0 auto;
  width: 100%;
  padding: 20px;
}

.chat-header {
  background: white;
  border-radius: 16px;
  padding: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  margin-bottom: 20px;
}

.interviewer-info {
  display: flex;
  align-items: center;
  gap: 16px;
}

.ai-avatar {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
}

.interviewer-info h3 {
  margin: 0 0 4px 0;
  font-size: 18px;
  color: #333;
}

.interviewer-info p {
  margin: 0;
  font-size: 14px;
  color: #666;
}

.chat-stats {
  display: flex;
  gap: 12px;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  margin-bottom: 20px;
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
}

.message-feedback {
  margin-top: 12px;
  padding: 12px;
  background: rgba(103, 194, 58, 0.1);
  border-radius: 8px;
  font-size: 13px;
  color: #67c23a;
  display: flex;
  align-items: center;
  gap: 8px;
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
  background: white;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
}

.input-hint {
  font-size: 12px;
  color: #999;
}

.completion-actions {
  background: white;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 20px;
}

:deep(.el-textarea__inner) {
  border-radius: 12px;
  border: 2px solid #e4e7ed;
  transition: all 0.3s;
}

:deep(.el-textarea__inner:focus) {
  border-color: #1a2980;
  box-shadow: 0 0 0 2px rgba(26, 41, 128, 0.1);
}

:deep(.el-card__body) {
  padding: 24px;
}

/* 响应式 */
@media (max-width: 768px) {
  .mode-cards-container {
    grid-template-columns: 1fr;
  }

  .mode-card {
    padding: 24px;
  }

  .message-content {
    max-width: 85%;
  }
}
</style>
