<template>
  <div class="interview-process-page">
    <!-- 顶部进度条和导航 -->
    <header class="interview-header">
      <div class="header-content">
        <div class="header-left">
          <el-button @click="handleExit" :icon="Close" circle class="exit-btn" />
          <div class="header-title">
            <h1>面试进行中</h1>
            <div class="progress-info">
              <span class="progress-text">{{ currentIndex + 1 }} / {{ questions.length }}</span>
              <el-progress
                :percentage="progressPercentage"
                :show-text="false"
                :stroke-width="8"
                class="progress-bar"
              />
            </div>
          </div>
        </div>
        <div class="header-right">
          <div class="timer-section">
            <el-icon><Timer /></el-icon>
            <span class="timer-text">{{ formattedTime }}</span>
          </div>
        </div>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="interview-main" v-if="!showResult">
      <!-- 问题区域 -->
      <section class="question-section">
        <el-card class="question-card" shadow="hover">
          <template #header>
            <div class="question-header">
              <h2 class="question-title">
                <el-icon><QuestionFilled /></el-icon>
                问题 {{ currentIndex + 1 }}
              </h2>
              <el-tag :type="getQuestionTypeTag(currentQuestion?.type)" size="large">
                {{ currentQuestion?.type || '技术问题' }}
              </el-tag>
            </div>
          </template>

          <div class="question-content">
            <div class="question-text">
              {{ currentQuestion?.question || '加载中...' }}
            </div>

            <!-- AI提示（可选） -->
            <div v-if="currentQuestion?.hint" class="question-hint">
              <el-alert
                :title="'💡 提示：' + currentQuestion.hint"
                type="info"
                :closable="false"
                show-icon
                class="hint-alert"
              />
            </div>
          </div>
        </el-card>
      </section>

      <!-- 答案区域 -->
      <section class="answer-section">
        <el-card class="answer-card" shadow="hover">
          <template #header>
            <div class="answer-header">
              <h3 class="answer-title">
                <el-icon><EditPen /></el-icon>
                请输入您的回答
              </h3>
              <div class="word-count">
                {{ answerText.length }} / 1000 字
              </div>
            </div>
          </template>

          <div class="answer-content">
            <el-input
              v-model="answerText"
              type="textarea"
              :rows="12"
              placeholder="请详细回答以上问题，展示您的专业能力和思维逻辑..."
              maxlength="1000"
              show-word-limit
              resize="none"
              class="answer-textarea"
              @keydown.ctrl.enter="submitAnswer"
            />

            <div class="answer-tips">
              <el-alert
                title="提示：按 Ctrl + Enter 快速提交答案"
                type="info"
                :closable="false"
                show-icon
                class="tips-alert"
              />
            </div>
          </div>
        </el-card>
      </section>

      <!-- 操作按钮 -->
      <section class="action-section">
        <div class="action-container">
          <el-button
            v-if="currentIndex > 0"
            @click="previousQuestion"
            size="large"
            class="prev-btn"
          >
            <el-icon><ArrowLeft /></el-icon>
            上一题
          </el-button>

          <div class="action-center">
            <el-button
              @click="skipQuestion"
              size="large"
              class="skip-btn"
            >
              跳过本题
            </el-button>
            <el-button
              @click="saveProgress"
              size="large"
              type="warning"
              class="save-btn"
            >
              <el-icon><DocumentAdd /></el-icon>
              保存进度
            </el-button>
          </div>

          <el-button
            @click="submitAnswer"
            type="primary"
            size="large"
            class="submit-btn"
            :loading="submitting"
          >
            {{ currentIndex === questions.length - 1 ? '完成面试' : '下一题' }}
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>
      </section>
    </main>

    <!-- 结果页面 -->
    <main class="result-main" v-else>
      <div class="result-container">
        <div class="result-header">
          <el-icon class="result-icon"><CircleCheck /></el-icon>
          <h1 class="result-title">面试完成！</h1>
          <p class="result-subtitle">感谢您的参与，系统正在生成您的面试评估报告...</p>
        </div>

        <div class="result-actions">
          <el-button
            @click="viewReport"
            type="primary"
            size="large"
            class="view-report-btn"
            :loading="generatingReport"
          >
            <el-icon><Document /></el-icon>
            查看评估报告
          </el-button>
          <el-button
            @click="goToHistory"
            size="large"
            class="history-btn"
          >
            <el-icon><Clock /></el-icon>
            查看历史记录
          </el-button>
          <el-button
            @click="goHome"
            size="large"
            class="home-btn"
          >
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
        <p>确定要退出当前面试吗？</p>
        <p class="exit-warning">退出后当前进度将会丢失，建议先保存进度。</p>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="exitDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="saveAndExit">保存并退出</el-button>
          <el-button type="danger" @click="forceExit">直接退出</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Close, Timer, QuestionFilled, EditPen, ArrowLeft, ArrowRight,
  DocumentAdd, CircleCheck, Document, Clock, House,
  WarningFilled
} from '@element-plus/icons-vue'
import { saveInterviewReportSnapshot, appendInterviewHistory } from '../utils/aiInterviewStorage.js'

const router = useRouter()
const route = useRoute()

// 基础数据
const interviewId = ref(route.query.interviewId)
const interviewType = ref(route.query.type)
const questions = ref([])
const currentIndex = ref(0)
const answers = ref([])
const answerText = ref('')
const submitting = ref(false)
const showResult = ref(false)
const generatingReport = ref(false)
const exitDialogVisible = ref(false)

// 计时器
const timer = ref(0)
let timerInterval = null

// 计算属性
const currentQuestion = computed(() => {
  return questions.value[currentIndex.value] || {}
})

const progressPercentage = computed(() => {
  return questions.value.length > 0
    ? Math.round(((currentIndex.value + 1) / questions.value.length) * 100)
    : 0
})

const formattedTime = computed(() => {
  const minutes = Math.floor(timer.value / 60)
  const seconds = timer.value % 60
  return `${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}`
})

// 生命周期
onMounted(() => {
  console.log('面试ID:', interviewId.value)
  console.log('面试类型:', interviewType.value)

  if (!interviewId.value) {
    ElMessage.error('缺少面试ID参数')
    router.push('/userMockInterview')
    return
  }

  loadQuestions()
  startTimer()
})

onBeforeUnmount(() => {
  if (timerInterval) {
    clearInterval(timerInterval)
  }
})

// 方法
const loadQuestions = async () => {
  try {
    const response = await fetch(
      `http://localhost:8080/interview/selectQuestionsByInterviewId?interviewId=${interviewId.value}`,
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
    console.log('面试题目完整响应:', result)
    console.log('题目响应码:', result.code)
    console.log('题目响应数据:', result.data)

    // 支持Spring Boot的0和HTTP的200响应码
    if (result.code === 0 || result.code === 200) {
      // 严格验证数据格式
      let questionsData = result.data

      // 处理可能的数据格式问题
      if (!questionsData) {
        questionsData = []
      } else if (typeof questionsData !== 'object' || Array.isArray(questionsData)) {
        // 如果data不是对象或者不是期望的格式，尝试转换为数组
        questionsData = Array.isArray(questionsData) ? questionsData : []
      }

      // 尝试从不同可能的结构中提取问题
      if (questionsData.questions && Array.isArray(questionsData.questions)) {
        questions.value = questionsData.questions
      } else if (questionsData.data && Array.isArray(questionsData.data)) {
        questions.value = questionsData.data
      } else if (Array.isArray(questionsData)) {
        questions.value = questionsData
      } else {
        // 如果还是不行，创建空数组并显示提示
        questions.value = []
        console.warn('无法解析问题数据格式:', questionsData)
        ElMessage.warning('题目数据格式异常，将使用默认题目')
      }

      // 初始化答案数组
      answers.value = new Array(questions.value.length).fill('')

      // 恢复之前的答案（如果有）
      if (currentIndex.value < questions.value.length && questions.value.length > 0) {
        answerText.value = answers.value[currentIndex.value] || ''
      }

      if (questions.value.length > 0) {
        ElMessage.success(`成功加载 ${questions.value.length} 道面试题目！`)
      } else {
        throw new Error('没有可用的面试题目')
      }
    } else {
      // 更智能的错误处理 - 如果msg是"success"但code不是成功码，可能是后端逻辑问题
      const errorMsg = result.msg && result.msg !== 'success'
        ? result.msg
        : `加载面试题目失败，服务器返回错误码: ${result.code}`

      console.error('题目加载失败详情:', {
        code: result.code,
        msg: result.msg,
        data: result.data
      })

      throw new Error(errorMsg)
    }
  } catch (error) {
    console.error('加载面试题目失败:', error)

    let errorMessage = '加载面试题目失败，请稍后重试'

    if (error.message.includes('网络错误') || error.message.includes('Failed to fetch')) {
      errorMessage = '网络连接失败，请检查网络后重试'
    } else if (error.message.includes('没有可用的面试题目')) {
      errorMessage = '暂时没有可用的面试题目，请稍后再试'
    } else if (error.message) {
      errorMessage = error.message
    }

    ElMessage.error(errorMessage)

    // 延迟跳转，让用户看到错误信息
    setTimeout(() => {
      router.push('/userMockInterview')
    }, 2000)
  }
}

const startTimer = () => {
  timerInterval = setInterval(() => {
    timer.value++
  }, 1000)
}

const getQuestionTypeTag = (type) => {
  const typeMap = {
    '技术': 'primary',
    'HR': 'success',
    '产品': 'warning',
    '运营': 'info'
  }
  return typeMap[type] || 'primary'
}

const submitAnswer = async () => {
  if (!answerText.value.trim()) {
    ElMessage.warning('请输入答案后再提交')
    return
  }

  submitting.value = true

  try {
    // 保存当前答案
    answers.value[currentIndex.value] = answerText.value

    console.log('[传统面试] 提交答案')
    console.log('[传统面试] interviewId:', interviewId.value)
    console.log('[传统面试] questionIndex:', currentIndex.value)
    console.log('[传统面试] currentQuestion:', currentQuestion.value)
    console.log('[传统面试] questionId:', currentQuestion.value?.id)

    // 提交答案到后端 - 使用 URL 查询参数
    const params = new URLSearchParams({
      interviewId: interviewId.value,
      questionId: currentQuestion.value?.id || currentIndex.value,
      answer: answerText.value,
      score: '0'  // 后端会自动评分
    })

    const response = await fetch(
      `http://localhost:8080/interview/submitAnswer?${params.toString()}`,
      {
        method: 'POST',
        headers: {
          'Authorization': localStorage.getItem('token') || ''
        }
      }
    )

    const result = await response.json()

    console.log('[传统面试] 提交响应:', result)

    if (result.code === 200 || result.code === 0) {
      ElMessage.success('答案提交成功！')

      // 判断是否是最后一题
      if (currentIndex.value < questions.value.length - 1) {
        // 下一题
        currentIndex.value++
        answerText.value = answers.value[currentIndex.value] || ''
      } else {
        // 完成面试 - 直接显示结果页面
        showResult.value = true
        clearInterval(timerInterval)
        ElMessage.success('面试已完成！')
      }
    } else {
      ElMessage.error(result.msg || '提交答案失败')
    }
  } catch (error) {
    console.error('[传统面试] 提交答案失败:', error)
    ElMessage.error('网络错误，请稍后重试')
  } finally {
    submitting.value = false
  }
}

const previousQuestion = () => {
  if (currentIndex.value > 0) {
    // 保存当前答案
    answers.value[currentIndex.value] = answerText.value

    // 切换到上一题
    currentIndex.value--
    answerText.value = answers.value[currentIndex.value] || ''
  }
}

const skipQuestion = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要跳过本题吗？',
      '跳过确认',
      {
        confirmButtonText: '确定跳过',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    // 保存空答案
    answers.value[currentIndex.value] = '[已跳过]'

    if (currentIndex.value < questions.value.length - 1) {
      currentIndex.value++
      answerText.value = answers.value[currentIndex.value] || ''
    } else {
      // 跳过最后一题，完成面试
      showResult.value = true
      clearInterval(timerInterval)
      ElMessage.success('面试已完成！')
    }
  } catch (error) {
    // 用户取消
  }
}

const saveProgress = async () => {
  try {
    // 保存当前答案
    answers.value[currentIndex.value] = answerText.value

    const response = await fetch(
      `http://localhost:8080/interview/saveProgress`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': localStorage.getItem('token') || ''
        },
        body: JSON.stringify({
          interviewId: interviewId.value,
          answers: answers.value
        })
      }
    )

    const result = await response.json()

    if (result.code === 200) {
      ElMessage.success('进度保存成功！')
    } else {
      ElMessage.error(result.msg || '保存进度失败')
    }
  } catch (error) {
    console.error('保存进度失败:', error)
    ElMessage.error('网络错误，请稍后重试')
  }
}

const viewReport = async () => {
  generatingReport.value = true

  try {
    console.log('[传统面试] 开始生成报告')
    console.log('[传统面试] interviewId:', interviewId.value)
    console.log('[传统面试] answers:', answers.value)
    console.log('[传统面试] questions:', questions.value)

    ElMessage.info('AI正在分析您的面试表现，请稍候...')

    // 调用AI评估接口
    let aiEvaluation = null
    try {
      const aiResponse = await fetch('http://localhost:3000/api/ai/interview-evaluation', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          interviewId: interviewId.value,
          answers: answers.value,
          questions: questions.value,
          targetPosition: route.query.targetPosition || '职位',
          difficulty: route.query.difficulty || '中级',
          userId: localStorage.getItem('userId') || 1
        })
      })

      if (aiResponse.ok) {
        const aiResult = await aiResponse.json()
        console.log('[传统面试] AI评估结果:', aiResult)

        if (aiResult.success && aiResult.evaluation) {
          aiEvaluation = aiResult.evaluation

          // 保存AI评估结果到后端
          const saveResponse = await fetch('http://localhost:8080/interview/saveAIReport', {
            method: 'POST',
            headers: {
              'Content-Type': 'application/json',
              'Authorization': localStorage.getItem('token') || ''
            },
            body: JSON.stringify({
              interviewId: interviewId.value,
              aiReport: aiEvaluation
            })
          })

          if (saveResponse.ok) {
            console.log('[传统面试] AI评估报告已保存')
          }
        }
      }
    } catch (aiError) {
      console.warn('[传统面试] AI评估失败，使用基础报告:', aiError)
      ElMessage.warning('AI评估服务暂时不可用，将生成基础评估报告')
    }

    // 生成基础报告
    const basicReport = generateBasicReport(aiEvaluation)

    // 添加传统面试特有的标记
    basicReport.interviewType = interviewType.value || '技术'
    basicReport.targetPosition = route.query.targetPosition || '职位'
    basicReport.difficulty = route.query.difficulty || '中级'
    basicReport.questionCount = questions.value.length
    basicReport.duration = Math.floor(timer.value / 60) || 10
    const uidRaw = localStorage.getItem('userId')
    if (uidRaw) {
      const n = Number(uidRaw)
      basicReport.userId = Number.isFinite(n) ? n : uidRaw
    }

    // 附带题目、用户答案与参考答案，供报告页展示
    basicReport.qaList = questions.value.map((q, i) => ({
      question: q.question || '',
      userAnswer: answers.value[i] || '',
      correctAnswer: q.correctAnswer || ''
    }))

    const sid = String(interviewId.value || '')
    saveInterviewReportSnapshot(sid, basicReport, {
      questionCount: basicReport.questionCount,
      duration: basicReport.duration,
      userId: uidRaw
    })
    appendInterviewHistory({
      sessionId: sid,
      interviewType: basicReport.interviewType,
      targetPosition: basicReport.targetPosition,
      personality: '传统题库',
      totalScore: basicReport.totalScore,
      duration: basicReport.duration,
      questionCount: basicReport.questionCount,
      createdAt: Date.now()
    })

    // 保存报告数据到 sessionStorage
    sessionStorage.setItem('interviewReport', JSON.stringify(basicReport))
    sessionStorage.setItem('interviewSessionId', sid)
    sessionStorage.setItem('interviewQuestionCount', String(questions.value.length))
    sessionStorage.setItem('interviewDuration', String(basicReport.duration))

    ElMessage.success('报告生成成功！')

    // 复用AI面试报告页面
    router.push({
      path: '/userAIInterviewReport',
      query: {
        sessionId: interviewId.value,
        fromSession: 'true'
      }
    })
  } catch (error) {
    console.error('[传统面试] 报告生成失败:', error)
    ElMessage.error('报告生成失败: ' + error.message)
  } finally {
    generatingReport.value = false
  }
}

// 生成基础报告（当AI评估失败或没有AI评估时）
const generateBasicReport = (aiEvaluation = null) => {
  // 计算基本的完成度
  const completedCount = answers.value.filter(a => a && a !== '[已跳过]').length
  const completionRate = Math.round((completedCount / questions.value.length) * 100)

  // 如果有AI评估，使用AI的分数；否则计算基础分数
  let totalScore = 70  // 默认分数
  if (aiEvaluation && aiEvaluation.totalScore) {
    totalScore = aiEvaluation.totalScore
  } else {
    // 根据完成度和答案长度计算基础分数
    const avgAnswerLength = answers.value.reduce((sum, a) => sum + (a?.length || 0), 0) / completedCount
    totalScore = Math.min(95, 60 + Math.round(completionRate * 0.3 + avgAnswerLength * 0.1))
  }

  return {
    totalScore: totalScore,
    communicationScore: aiEvaluation?.communicationScore || Math.min(95, 60 + completionRate),
    technicalScore: aiEvaluation?.technicalScore || Math.min(95, 60 + completionRate),
    logicScore: aiEvaluation?.logicScore || Math.min(95, 60 + completionRate),
    strengths: aiEvaluation?.strengths || [
      `完成了 ${completedCount} 道面试题目`,
      '展现了良好的参与态度',
      '对问题有基本的理解和回答'
    ],
    weaknesses: aiEvaluation?.weaknesses || [
      completedCount < questions.value.length ? '部分题目未完成' : '可以更详细地阐述答案',
      '建议在回答时提供更多具体的案例',
      '可以加强深度分析和逻辑思维'
    ],
    overallFeedback: aiEvaluation?.overallFeedback ||
      `感谢您参与本次${interviewType.value || '职位'}面试。您完成了 ${completedCount} 道题目，完成率为 ${completionRate}%。` +
      `整体表现${completionRate >= 80 ? '优秀' : completionRate >= 60 ? '良好' : '合格'}。` +
      `建议在未来的准备中，注重细节描述和实际案例的积累，持续提升专业能力和表达技巧。`,
    suggestions: aiEvaluation?.suggestions || [
      '针对面试岗位要求，系统复习相关专业知识',
      '多进行模拟面试，提升答题技巧和应变能力',
      '积累项目经验，准备详细的案例说明',
      '保持积极的学习态度和职业素养'
    ]
  }
}

const goToHistory = () => {
  router.push('/userInterviewHistory')
}

const goHome = () => {
  router.push('/userhome')
}

const handleExit = () => {
  exitDialogVisible.value = true
}

const saveAndExit = async () => {
  await saveProgress()
  exitDialogVisible.value = false
  router.push('/userMockInterview')
}

const forceExit = () => {
  clearInterval(timerInterval)
  exitDialogVisible.value = false
  router.push('/userMockInterview')
}
</script>

<style scoped>
/* 使用与UserAi一致的用户端配色方案 */
.interview-process-page {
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
  flex: 1;
}

.exit-btn {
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

.exit-btn:hover {
  color: #f56c6c;
  border-color: #f56c6c;
  background: rgba(245, 108, 108, 0.05);
}

.header-title {
  flex: 1;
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

.progress-info {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 8px;
}

.progress-text {
  font-size: 14px;
  color: #666;
  font-weight: 500;
  min-width: 60px;
}

.progress-bar {
  flex: 1;
  max-width: 200px;
}

:deep(.el-progress-bar__outer) {
  background-color: #e4e7ed;
  border-radius: 4px;
}

:deep(.el-progress-bar__inner) {
  background: linear-gradient(90deg, #1a2980 0%, #26d0ce 100%);
  border-radius: 4px;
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

.timer-section .el-icon {
  font-size: 16px;
  color: #1a2980;
}

.timer-text {
  font-size: 16px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

/* 主要内容区域 */
.interview-main {
  flex: 1;
  max-width: 1200px;
  margin: 0 auto;
  width: 100%;
  padding: 24px 20px 100px;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 卡片样式 */
:deep(.el-card) {
  border-radius: 20px !important;
  border: none !important;
  overflow: hidden;
  transition: all 0.3s;
}

:deep(.el-card:hover) {
  transform: translateY(-2px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.08) !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid #f0f0f0 !important;
  padding: 20px 24px !important;
  background: white !important;
}

.question-header, .answer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.question-title, .answer-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

.word-count {
  font-size: 14px;
  color: #666;
  background: rgba(26, 41, 128, 0.05);
  padding: 4px 12px;
  border-radius: 12px;
}

:deep(.el-card__body) {
  padding: 24px !important;
}

/* 问题区域 */
.question-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.question-text {
  font-size: 18px;
  color: #333;
  line-height: 1.8;
  font-weight: 500;
  padding: 20px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.03) 0%, rgba(38, 208, 206, 0.03) 100%);
  border-radius: 12px;
  border-left: 4px solid #1a2980;
}

.question-hint {
  margin-top: 16px;
}

.hint-alert {
  border-radius: 12px;
}

:deep(.hint-alert .el-alert__icon) {
  font-size: 16px;
}

/* 答案区域 */
.answer-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.answer-textarea {
  width: 100%;
}

:deep(.answer-textarea .el-textarea__inner) {
  font-size: 16px;
  line-height: 1.6;
  border-radius: 12px;
  border: 2px solid #e4e7ed;
  padding: 16px;
  resize: none;
  transition: all 0.3s;
}

:deep(.answer-textarea .el-textarea__inner:hover) {
  border-color: #c0c4cc;
}

:deep(.answer-textarea .el-textarea__inner:focus) {
  border-color: #1a2980;
  box-shadow: 0 0 0 2px rgba(26, 41, 128, 0.1);
}

.answer-tips {
  margin-top: 8px;
}

.tips-alert {
  border-radius: 12px;
}

:deep(.tips-alert .el-alert__icon) {
  font-size: 16px;
}

/* 操作按钮区域 */
.action-section {
  margin-top: 20px;
}

.action-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  background: white;
  border-radius: 20px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

.action-center {
  display: flex;
  gap: 12px;
}

.prev-btn, .skip-btn, .save-btn, .submit-btn {
  border-radius: 12px;
  padding: 12px 24px;
  font-weight: 500;
  transition: all 0.3s;
}

.prev-btn {
  border-color: #dcdfe6;
  color: #606266;
}

.prev-btn:hover {
  border-color: #1a2980;
  color: #1a2980;
  background: rgba(26, 41, 128, 0.05);
}

.skip-btn {
  border-color: #e6a23c;
  color: #e6a23c;
}

.skip-btn:hover {
  border-color: #e6a23c;
  background: rgba(230, 162, 60, 0.05);
}

.save-btn {
  background: linear-gradient(135deg, #e6a23c 0%, #d97706 100%);
  border: none;
  color: white;
}

.save-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(230, 162, 60, 0.3);
}

.submit-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  color: white;
  min-width: 140px;
}

.submit-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.3);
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
  color: #67c23a;
  margin-bottom: 24px;
}

.result-title {
  font-size: 32px;
  font-weight: bold;
  color: #333;
  margin: 0 0 12px 0;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.result-subtitle {
  font-size: 16px;
  color: #666;
  margin: 0;
  line-height: 1.6;
}

.result-actions {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.view-report-btn, .history-btn, .home-btn {
  width: 100%;
  height: 48px;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 500;
  transition: all 0.3s;
}

.view-report-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  color: white;
}

.view-report-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.3);
}

.history-btn {
  border-color: #409eff;
  color: #409eff;
}

.history-btn:hover {
  border-color: #409eff;
  background: rgba(64, 158, 255, 0.05);
}

.home-btn {
  border-color: #909399;
  color: #909399;
}

.home-btn:hover {
  border-color: #909399;
  background: rgba(144, 147, 153, 0.05);
}

/* 退出对话框 */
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
    order: 2;
  }

  .header-right {
    width: 100%;
    order: 1;
    justify-content: center;
  }

  .interview-main {
    padding: 16px;
    padding-bottom: 80px;
  }

  .action-container {
    flex-direction: column;
    gap: 12px;
  }

  .action-center {
    order: -1;
    width: 100%;
  }

  .prev-btn, .submit-btn {
    width: 100%;
  }

  .question-text {
    font-size: 16px;
    padding: 16px;
  }

  .result-title {
    font-size: 28px;
  }
}

@media (max-width: 480px) {
  .progress-info {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .progress-bar {
    max-width: 100%;
  }

  .action-center {
    flex-direction: column;
  }

  .timer-section {
    padding: 6px 12px;
  }

  .timer-text {
    font-size: 14px;
  }
}
</style>