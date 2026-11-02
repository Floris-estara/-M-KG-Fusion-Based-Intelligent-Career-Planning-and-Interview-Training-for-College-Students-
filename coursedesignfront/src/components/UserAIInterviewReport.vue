<template>
  <div class="ai-interview-report-page">
    <!-- 顶部导航 -->
    <header class="report-header">
      <div class="header-content">
        <el-button @click="goBack" :icon="ArrowLeft" circle class="back-btn" />
        <div class="header-title">
          <h1>{{ reportData.interviewType ? reportData.interviewType + '面试评估报告' : '模拟面试评估报告' }}</h1>
          <p>基于AI深度分析的专业面试反馈</p>
        </div>
      </div>
    </header>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <el-icon class="loading-icon" :size="60"><Loading /></el-icon>
      <p>AI正在分析您的面试表现...</p>
    </div>

    <!-- 报告内容 -->
    <main class="report-main" v-else-if="reportData">
      <!-- 报告头部 -->
      <section class="report-summary-section">
        <el-card class="summary-card">
          <div class="summary-content">
            <div class="overall-score">
              <div class="score-circle" :class="getScoreClass(reportData.totalScore)">
                <span class="score-value">{{ reportData.totalScore }}</span>
                <span class="score-label">总分</span>
              </div>
            </div>
            <div class="summary-info">
              <h2>{{ reportData.interviewType }}面试评估报告</h2>
              <p class="interview-detail">{{ reportData.targetPosition }} | {{ reportData.difficulty }}</p>
              <div class="meta-info">
                <span><el-icon><Clock /></el-icon> {{ reportData.duration }}分钟</span>
                <span><el-icon><ChatDotRound /></el-icon> {{ reportData.questionCount }}个问题</span>
                <span><el-icon><Calendar /></el-icon> {{ formatDate() }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </section>

      <!-- 评分详情 -->
      <section class="score-detail-section">
        <el-card class="detail-card">
          <template #header>
            <h3><el-icon><TrendCharts /></el-icon> 能力评分详情</h3>
          </template>

          <div class="score-bars">
            <div class="score-item">
              <div class="score-label">
                <span>沟通表达</span>
                <span class="score-value">{{ reportData.communicationScore }}分</span>
              </div>
              <el-progress
                :percentage="reportData.communicationScore"
                :color="getProgressColor(reportData.communicationScore)"
                :stroke-width="12"
              />
            </div>
            <div class="score-item">
              <div class="score-label">
                <span>技术能力</span>
                <span class="score-value">{{ reportData.technicalScore }}分</span>
              </div>
              <el-progress
                :percentage="reportData.technicalScore"
                :color="getProgressColor(reportData.technicalScore)"
                :stroke-width="12"
              />
            </div>
            <div class="score-item">
              <div class="score-label">
                <span>逻辑思维</span>
                <span class="score-value">{{ reportData.logicScore }}分</span>
              </div>
              <el-progress
                :percentage="reportData.logicScore"
                :color="getProgressColor(reportData.logicScore)"
                :stroke-width="12"
              />
            </div>
          </div>
        </el-card>
      </section>

      <!-- 优势与不足 -->
      <section class="analysis-section">
        <div class="analysis-grid">
          <!-- 优势 -->
          <el-card class="strength-card">
            <template #header>
              <h3><el-icon><Trophy /></el-icon> 您的优势</h3>
            </template>
            <ul class="analysis-list strength-list">
              <li v-for="(item, index) in reportData.strengths" :key="index">
                <el-icon><Check /></el-icon>
                {{ item }}
              </li>
            </ul>
          </el-card>

          <!-- 不足 -->
          <el-card class="weakness-card">
            <template #header>
              <h3><el-icon><Warning /></el-icon> 待提升</h3>
            </template>
            <ul class="analysis-list weakness-list">
              <li v-for="(item, index) in reportData.weaknesses" :key="index">
                <el-icon><ArrowRight /></el-icon>
                {{ item }}
              </li>
            </ul>
          </el-card>
        </div>
      </section>

      <!-- 总体评价 -->
      <section class="feedback-section">
        <el-card class="feedback-card">
          <template #header>
            <h3><el-icon><Document /></el-icon> AI 综合评价</h3>
          </template>
          <div class="feedback-content">
            {{ reportData.overallFeedback }}
          </div>
        </el-card>
      </section>

      <!-- 改进建议 -->
      <section class="suggestion-section">
        <el-card class="suggestion-card">
          <template #header>
            <h3><el-icon><Lightning /></el-icon> 发展建议</h3>
          </template>
          <ul class="suggestion-list">
            <li v-for="(item, index) in reportData.suggestions" :key="index">
              <div class="suggestion-number">{{ index + 1 }}</div>
              <div class="suggestion-content">{{ item }}</div>
            </li>
          </ul>
        </el-card>
      </section>

      <!-- 题目与参考答案 -->
      <section class="qa-section" v-if="reportData.qaList && reportData.qaList.length">
        <el-card class="qa-card">
          <template #header>
            <h3><el-icon><Collection /></el-icon> 题目与参考答案</h3>
          </template>
          <el-collapse>
            <el-collapse-item
              v-for="(item, index) in reportData.qaList"
              :key="index"
              :name="index"
            >
              <template #title>
                <span class="qa-question">{{ index + 1 }}. {{ item.question }}</span>
              </template>
              <div class="qa-body">
                <div v-if="item.userAnswer" class="qa-user">
                  <span class="qa-label">你的回答：</span>{{ item.userAnswer }}
                </div>
                <div v-if="item.correctAnswer" class="qa-ref">
                  <span class="qa-label">参考答案：</span>
                  <div class="qa-ref-text">{{ item.correctAnswer }}</div>
                </div>
              </div>
            </el-collapse-item>
          </el-collapse>
        </el-card>
      </section>

      <!-- 操作按钮 -->
      <section class="action-section">
        <el-button @click="printReport" :icon="Printer" size="large">
          打印报告
        </el-button>
        <el-button @click="newInterview" :icon="VideoPlay" type="primary" size="large">
          再次面试
        </el-button>
        <el-button @click="goHome" :icon="House" size="large">
          返回首页
        </el-button>
      </section>
    </main>

    <!-- 错误状态 -->
    <div v-else class="error-container">
      <el-icon class="error-icon" :size="80"><WarningFilled /></el-icon>
      <h2>报告加载失败</h2>
      <p>无法获取AI面试报告，请稍后重试</p>
      <el-button type="primary" @click="goBack">返回</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft, Clock, ChatDotRound, Calendar, TrendCharts, Trophy, Warning,
  Document, Lightning, Printer, VideoPlay, House, Check, ArrowRight,
  Loading, WarningFilled, Collection
} from '@element-plus/icons-vue'
import { loadReportBySessionId } from '../utils/aiInterviewStorage.js'

const router = useRouter()
const route = useRoute()

const loading = ref(true)
const reportData = ref(null)

onMounted(() => {
  console.log('[报告页面] 开始加载报告数据')
  console.log('[报告页面] route.query:', route.query)
  console.log('[报告页面] sessionStorage:', sessionStorage.getItem('interviewReport'))

  parseReportData()
})

const parseReportData = () => {
  try {
    const sid = route.query.sessionId

    if (route.query.fromHistory === 'true' && sid) {
      const loaded = loadReportBySessionId(sid)
      if (loaded) {
        reportData.value = loaded
        reportData.value.questionCount = Number(loaded.questionCount ?? sessionStorage.getItem('interviewQuestionCount') ?? 6)
        reportData.value.duration = Number(loaded.duration ?? sessionStorage.getItem('interviewDuration') ?? 10)
        console.log('[报告页面] 从历史快照读取:', reportData.value)
        return
      }
      const sameSession = sessionStorage.getItem('interviewSessionId') === sid
      if (sameSession && sessionStorage.getItem('interviewReport')) {
        console.log('[报告页面] 历史入口回退到 sessionStorage（同 session）')
      } else {
        ElMessage.warning('未找到该场面试的本地报告，请重新完成面试并生成报告')
        return
      }
    }

    if (route.query.fromSession === 'true' || sessionStorage.getItem('interviewReport')) {
      console.log('[报告页面] 从 sessionStorage 读取报告')

      const reportStr = sessionStorage.getItem('interviewReport')
      if (reportStr) {
        try {
          reportData.value = JSON.parse(reportStr)
          console.log('[报告页面] 报告数据解析成功:', reportData.value)
        } catch (e) {
          console.error('[报告页面] JSON解析失败:', e)
          const jsonMatch = reportStr.match(/\{[\s\S]*\}/)
          if (jsonMatch) {
            console.log('[报告页面] 提取JSON部分')
            reportData.value = JSON.parse(jsonMatch[0])
          } else {
            throw new Error('无法解析报告数据')
          }
        }

        reportData.value.questionCount = parseInt(sessionStorage.getItem('interviewQuestionCount') || 6)
        reportData.value.duration = parseInt(sessionStorage.getItem('interviewDuration') || 10)

        console.log('[报告页面] 最终报告数据:', reportData.value)
      }
    } else if (sid && (route.query.fromStorage === 'true' || !sessionStorage.getItem('interviewReport'))) {
      const loaded = loadReportBySessionId(sid)
      if (loaded) {
        reportData.value = loaded
        reportData.value.questionCount = Number(loaded.questionCount ?? 6)
        reportData.value.duration = Number(loaded.duration ?? 10)
        console.log('[报告页面] 按 sessionId 从本地快照读取:', reportData.value)
      }
    }
    // 兼容旧的 URL 参数方式
    else if (route.query.report) {
      console.log('[报告页面] 从 URL 参数读取报告')

      // 尝试解析JSON报告
      const reportStr = route.query.report
      if (typeof reportStr === 'string') {
        reportData.value = JSON.parse(reportStr)
      } else {
        reportData.value = reportStr
      }

      // 添加基本元数据
      reportData.value.interviewType = route.query.interviewType || '技术'
      reportData.value.targetPosition = route.query.targetPosition || '职位'
      reportData.value.difficulty = route.query.difficulty || '中级'
      reportData.value.questionCount = route.query.questionCount || 6
      reportData.value.duration = route.query.duration || 10
    }

    // 如果没有数据，显示错误
    if (!reportData.value) {
      console.error('[报告页面] 没有找到报告数据')
      ElMessage.error('没有找到报告数据')
    }
  } catch (error) {
    console.error('[报告页面] 解析报告数据失败:', error)
    ElMessage.error('报告数据格式错误: ' + error.message)
  } finally {
    loading.value = false
  }
}

const getScoreClass = (score) => {
  if (score >= 80) return 'excellent'
  if (score >= 60) return 'good'
  return 'fair'
}

const getProgressColor = (score) => {
  if (score >= 80) return '#67c23a'
  if (score >= 60) return '#409eff'
  return '#e6a23c'
}

const formatDate = () => {
  const date = new Date()
  return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`
}

const printReport = () => {
  window.print()
}

const newInterview = () => {
  router.push('/userMockInterview')
}

const goHome = () => {
  router.push('/userHome')
}

const goBack = () => {
  router.back()
}
</script>

<style scoped>
.ai-interview-report-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  padding-bottom: 60px;
}

/* 顶部导航 */
.report-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 1000;
}

.header-content {
  max-width: 1000px;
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

/* 主内容 */
.report-main {
  max-width: 1000px;
  margin: 0 auto;
  padding: 24px 20px;
}

.summary-card,
.detail-card,
.strength-card,
.weakness-card,
.feedback-card,
.suggestion-card {
  border-radius: 20px;
  margin-bottom: 24px;
}

.summary-card {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
}

.summary-content {
  display: flex;
  align-items: center;
  gap: 40px;
  padding: 20px 0;
}

.overall-score {
  flex-shrink: 0;
}

.score-circle {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.2);
  border: 4px solid white;
}

.score-circle.excellent {
  box-shadow: 0 0 30px rgba(103, 194, 58, 0.4);
}

.score-circle.good {
  box-shadow: 0 0 30px rgba(64, 158, 255, 0.4);
}

.score-circle.fair {
  box-shadow: 0 0 30px rgba(230, 162, 60, 0.4);
}

.score-value {
  font-size: 36px;
  font-weight: 700;
  line-height: 1;
}

.score-label {
  font-size: 14px;
  opacity: 0.9;
}

.summary-info h2 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 600;
}

.interview-detail {
  margin: 0 0 16px 0;
  font-size: 16px;
  opacity: 0.9;
}

.meta-info {
  display: flex;
  gap: 20px;
  font-size: 14px;
  opacity: 0.8;
}

.meta-info span {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 评分详情 */
.score-detail-section :deep(.el-card__header) {
  display: flex;
  align-items: center;
  gap: 8px;
}

.score-detail-section h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.score-bars {
  padding: 20px 0;
}

.score-item {
  margin-bottom: 24px;
}

.score-item:last-child {
  margin-bottom: 0;
}

.score-label {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 15px;
  font-weight: 500;
  color: #555;
}

.score-value {
  color: #1a2980;
  font-weight: 600;
}

/* 优势与不足 */
.analysis-section {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.analysis-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.strength-list li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  margin-bottom: 12px;
  background: rgba(103, 194, 58, 0.05);
  border-radius: 8px;
  color: #67c23a;
}

.weakness-list li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  margin-bottom: 12px;
  background: rgba(230, 162, 60, 0.05);
  border-radius: 8px;
  color: #e6a23c;
}

/* 反馈和建议 */
.feedback-content {
  font-size: 15px;
  line-height: 1.8;
  color: #555;
  padding: 20px 0;
}

.suggestion-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.suggestion-list li {
  display: flex;
  gap: 16px;
  padding: 16px;
  margin-bottom: 16px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.02) 0%, rgba(38, 208, 206, 0.02) 100%);
  border-radius: 12px;
  border-left: 4px solid #1a2980;
}

.suggestion-list li:last-child {
  margin-bottom: 0;
}

.suggestion-number {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  flex-shrink: 0;
}

.suggestion-content {
  flex: 1;
  font-size: 15px;
  line-height: 1.6;
  color: #555;
}

/* 题目与参考答案 */
.qa-card {
  border-radius: 20px;
  margin-bottom: 24px;
}

.qa-question {
  font-weight: 600;
  font-size: 15px;
  color: #333;
}

.qa-body {
  padding: 4px 0;
}

.qa-user {
  margin-bottom: 12px;
  font-size: 14px;
  color: #666;
  line-height: 1.7;
}

.qa-ref {
  background: rgba(38, 208, 206, 0.06);
  border-radius: 8px;
  padding: 12px;
}

.qa-label {
  font-weight: 600;
  color: #1a2980;
}

.qa-ref-text {
  margin-top: 6px;
  font-size: 14px;
  color: #444;
  line-height: 1.8;
  white-space: pre-wrap;
}

/* 操作按钮 */
.action-section {
  display: flex;
  justify-content: center;
  gap: 16px;
  padding: 32px 0;
}

.action-section .el-button {
  height: 48px;
  padding: 0 32px;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 500;
}

/* 加载和错误状态 */
.loading-container,
.error-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  text-align: center;
}

.loading-icon {
  color: #26d0ce;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.error-icon {
  color: #f56c6c;
  margin-bottom: 20px;
}

/* 卡片通用样式 */
:deep(.el-card) {
  border: none;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
}

:deep(.el-card__header) {
  border-bottom: 1px solid #f0f0f0;
  padding: 16px 20px;
  background: white;
}

:deep(.el-card__body) {
  padding: 20px;
}

@media print {
  .action-section,
  .back-btn,
  .report-header {
    display: none;
  }
}
</style>
