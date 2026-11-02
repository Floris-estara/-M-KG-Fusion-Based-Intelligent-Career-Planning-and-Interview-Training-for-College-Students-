<template>
  <div class="ai-assessment">
    <!-- Header -->
    <header class="header">
      <div class="header-left">
        <el-button icon="ArrowLeft" circle @click="goBack" class="back-btn" />
        <div class="brand">
          <img src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" class="logo" />
          <div class="brand-text">
            <h1>CogMirror</h1>
            <p>深度对话测评</p>
            </div>
          </div>
        </div>
      <div class="header-right" v-if="started">
        <div class="timer-display">⏱ {{ timer }}</div>
        <el-button size="small" @click="pauseTest" class="pause-btn">{{ paused ? '继续' : '暂停' }}</el-button>
          </div>
    </header>

    <div class="main">
      <!-- Welcome Screen -->
      <div v-if="!started" class="welcome-container">
        <div class="welcome-card">
          <div class="welcome-visual">
            <div class="robot-wrapper">
              <img src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" class="robot" />
              <div class="glow"></div>
        </div>
        </div>
          <div class="welcome-content">
            <h2>AI 深度对话测评</h2>
            <p class="subtitle">与 AI 职业顾问进行深度对话</p>
            <p class="description">通过智能问答系统，全面了解你的职业能力、思维方式和发展潜力。每个问题都经过精心设计，帮助你发现自己的优势和成长空间。</p>
            <div class="features">
              <div class="feature">
                <span class="icon">🎯</span>
                <span>精准评估</span>
      </div>
              <div class="feature">
                <span class="icon">💡</span>
                <span>深度洞察</span>
              </div>
              <div class="feature">
                <span class="icon">📈</span>
                <span>个性化建议</span>
            </div>
              </div>
            <el-button type="primary" size="large" @click="startTest" class="start-btn" :loading="initializing" :disabled="initializing">开始测评</el-button>
              </div>
            </div>
          </div>

      <!-- Chat Layout -->
      <div v-else class="chat-container">
        <div class="chat-main">
          <div class="messages" ref="msgBox">
            <div v-for="(msg, i) in messages" :key="i" :class="['message', msg.type]">
              <div v-if="msg.type === 'ai'" class="message-avatar">
                <img src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" />
              </div>
              <div class="message-content">
                <div class="bubble" v-html="msg.content"></div>
                </div>
              </div>
            <div v-if="thinking" class="message ai">
              <div class="message-avatar">
                <img src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png" />
                </div>
                <div class="message-content">
                <div class="bubble typing-bubble">
                  <span class="dot"></span><span class="dot"></span><span class="dot"></span>
              </div>
            </div>
          </div>
        </div>

          <div v-if="!completed" class="input-section">
          <div class="input-wrapper">
              <el-input
                v-model="input" 
                type="textarea"
                :rows="3"
                placeholder="请输入你的回答..." 
                @keydown.ctrl.enter="sendMsg"
                class="message-input"
              />
              <el-button type="primary" @click="sendMsg" :loading="thinking" class="send-btn">
                发送
                  </el-button>
              </div>
            <div v-if="currentQ >= 5" style="text-align:center;margin-top:12px">
              <el-button type="success" size="small" @click="forceComplete">已完成作答，生成报告</el-button>
            </div>
            </div>

          <div v-else class="completion-section">
            <div class="completion-card">
              <div class="completion-icon">✓</div>
              <h3>测评完成</h3>
              <div v-if="!reportGenerated">
                <p>⏳ 正在为你生成个性化报告，请耐心等待（约1-2分钟）...</p>
                <el-progress :percentage="reportProgress" :stroke-width="8" style="margin:12px 0" />
                <p style="font-size:12px;color:#999">报告生成后将自动跳转，你也可以先去别的页面，稍后回来查看</p>
                <el-button size="small" @click="() => router.push('/userhome')" style="margin-top:8px">先去首页等待</el-button>
              </div>
              <div v-else>
                <p style="font-size:16px;font-weight:600;color:#10b981">✅ 个人画像与职业匹配结果已生成！</p>
                <p style="font-size:13px;color:#666;margin-top:4px">请前往首页查看你的个人画像和职业匹配结果</p>
              </div>
              <div class="completion-btns">
                <el-button type="primary" size="large" @click="() => router.push('/userhome')" class="view-report-btn">
                  🏠 返回首页查看结果
                </el-button>
                <el-button type="success" @click="viewReport" class="view-report-btn" v-if="reportGenerated">📄 查看详细报告</el-button>
                <el-button @click="() => router.push('/usercareermatch')" class="view-report-btn" v-if="reportGenerated">💼 查看职业匹配</el-button>
          </div>
            </div>
        </div>
      </div>

        <!-- Side Panel -->
        <div class="side-panel">
          <div class="panel-section">
            <h3 class="panel-title">📊 测评进度</h3>
            <div class="progress-info">
              <div class="progress-item">
                <span class="label">测评ID</span>
                <span class="value">{{ sessionId || '-' }}</span>
            </div>
              <div class="progress-item">
                <span class="label">进度</span>
                <span class="value">{{ currentQ - 1 }}/8</span>
            </div>
              <div class="progress-bar">
                <div class="progress-fill" :style="{ width: ((currentQ - 1) / 8) * 100 + '%' }"></div>
            </div>
            </div>
            </div>

          <div class="panel-section">
            <h3 class="panel-title">💡 回答技巧</h3>
          <ul class="tips-list">
              <li><span class="tip-icon">✓</span> 具体详细：用具体例子说明</li>
              <li><span class="tip-icon">✓</span> 深度思考：说明思考过程</li>
              <li><span class="tip-icon">✓</span> 真实经历：分享实际经历</li>
              <li><span class="tip-icon">✓</span> 自我反思：展现学习能力</li>
          </ul>
            </div>
          </div>
      </div>
      </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const router = useRouter()
const route = useRoute()
const SB_URL = 'http://127.0.0.1:8080'

const apiOk = (res) => {
  const c = res?.data?.code
  return c === 0 || c === 200
}

const pickAssessmentId = (data) => {
  if (!data || typeof data !== 'object') return null
  const id = data.assessment_id ?? data.assessmentId
  if (id == null || id === '') return null
  return id
}

const storageKeyAssessment = () => {
  const uid = userId.value || localStorage.getItem('userId') || localStorage.getItem('user_id')
  return uid ? `ai_deep_assessment_${uid}` : null
}

const restoreAssessmentIdFromStorage = () => {
  const key = storageKeyAssessment()
  if (!key) return null
  try {
    const raw = sessionStorage.getItem(key)
    if (!raw) return null
    const o = JSON.parse(raw)
    const id = o?.assessmentId ?? o?.assessment_id
    if (id != null && id !== '') {
      assessmentId.value = id
      if (o.sessionId || o.session_id) {
        sessionId.value = o.sessionId || o.session_id
      }
      return id
    }
  } catch (e) {
    /* ignore */
  }
  return null
}

const started = ref(false)
const initializing = ref(false)
const completed = ref(false)
const thinking = ref(false)
const paused = ref(false)
const input = ref('')
const messages = ref([])
const msgBox = ref(null)
const sessionId = ref('')
const currentQ = ref(0)
const timer = ref('0:00')
const assessmentId = ref(null)
const userId = ref(localStorage.getItem('userId') || localStorage.getItem('user_id') || null)
const reportGenerated = ref(false)
const quickResult = ref(null)

// 页面加载时打印调试信息
onMounted(() => {
  const uid = localStorage.getItem('userId') || localStorage.getItem('user_id')
  const uname = localStorage.getItem('username')
  console.log('[UserAi] userId:', uid, 'username:', uname)
  const stored = localStorage.getItem('quickAssessmentResult')
  if (stored) {
    try { quickResult.value = JSON.parse(stored) } catch(e) {}
  }
  // 也可从路由参数读取
  if (route.query.careerType) {
    if (!quickResult.value) quickResult.value = {}
    quickResult.value.careerType = route.query.careerType
    quickResult.value.confidence = route.query.confidence
  }

  // 没有初测结果时，强制先做初测，保证后续深度测评可解释性与准确性
  if (!quickResult.value?.careerType) {
    ElMessage.info('为保证测评准确性，请先完成初测，再进入AI深度测评')
    router.replace('/quick-assessment')
  }
})

const goBack = () => router.push('/userhome')
const pauseTest = () => { paused.value = !paused.value }

const startTest = async () => {
  if (initializing.value || started.value) return
  const uid = userId.value
  if (!uid) {
    ElMessage.error('未检测到用户ID，请重新登录')
    return
  }

  initializing.value = true
  try {
    // quick_result 可能很长（含图谱画像），必须放 POST 表单体，避免查询串超长导致初始化静默失败
    const quickResultJson = quickResult.value ? JSON.stringify(quickResult.value) : null
    const params = new URLSearchParams()
    params.append('user_id', String(uid))
    if (quickResultJson) params.append('quick_result', quickResultJson)

    const sbRes = await axios.post(`${SB_URL}/aiassessment/init`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      timeout: 120000
    })

    if (!apiOk(sbRes)) {
      throw new Error(sbRes.data?.msg || '初始化失败')
    }

    const root = sbRes.data || {}
    // 标准结构为 { code, msg, data: { assessment_id, ... } }；旧版后端曾把 Map 展平到根上，此处兼容
    const data =
      root.data != null && typeof root.data === 'object' ? root.data : root
    const aid = pickAssessmentId(data)
    if (!aid) {
      console.error('[UserAi] init 成功但缺少 assessment_id，完整响应:', sbRes.data)
      throw new Error('服务端未返回测评会话编号，请检查后端日志或稍后重试')
    }

    assessmentId.value = aid
    sessionId.value = data.session_id || data.sessionId || ''
    currentQ.value = 1

    try {
      sessionStorage.setItem(`ai_deep_assessment_${uid}`, JSON.stringify({
        assessmentId: aid,
        sessionId: sessionId.value
      }))
    } catch (e) {
      /* ignore */
    }

    // 仅在拿到有效会话后再进入测评页，避免出现「能打字但 assessmentId 为空」
    started.value = true

    if (data.welcome_message) {
      messages.value.push({ type: 'ai', content: data.welcome_message })
    }
    const qr = quickResult.value
    if (qr && (qr.careerType || qr.description)) {
      const parts = []
      if (qr.careerType) parts.push(`<strong>初测倾向：</strong>${qr.careerType}`)
      if (qr.confidence != null && qr.confidence !== '') parts.push(`<strong>置信度：</strong>${qr.confidence}%`)
      if (qr.description) parts.push(`<strong>初测摘要：</strong>${String(qr.description).slice(0, 280)}${String(qr.description).length > 280 ? '…' : ''}`)
      if (qr.targetCareer) parts.push(`<strong>目标职业（画像）：</strong>${qr.targetCareer}`)
      messages.value.push({
        type: 'ai',
        content: `📋 <strong>你的初测与画像上下文</strong>（已带入本题对话）<br/>${parts.join('<br/>')}`
      })
    }
    if (data.first_question) {
      messages.value.push({ type: 'ai', content: data.first_question })
    }
    scroll()
    console.log('[链路] SB测评初始化成功，assessmentId:', assessmentId.value, '完整响应:', sbRes.data)
  } catch (e) {
    ElMessage.error(e?.message || '初始化失败，请确认后端 8080 与数据库可用')
    started.value = false
  } finally {
    initializing.value = false
  }
}

const sendMsg = async () => {
  const msg = input.value.trim()
  if (!msg || thinking.value) return
  thinking.value = true
  messages.value.push({ type: 'user', content: msg })
  input.value = ''
  scroll()
  try {
    let aid = assessmentId.value || restoreAssessmentIdFromStorage()
    if (!aid) {
      ElMessage.error('测评会话不存在，请点击「开始测评」重新初始化')
      return
    }

    const params = new URLSearchParams()
    params.append('assessment_id', String(aid))
    params.append('user_answer', msg)

    const sbRes = await axios.post(`${SB_URL}/aiassessment/submit`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      timeout: 120000
    })

    if (!apiOk(sbRes)) {
      ElMessage.error(sbRes.data?.msg || '提交失败')
      return
    }

    const subRoot = sbRes.data || {}
    const d =
      subRoot.data != null && typeof subRoot.data === 'object' ? subRoot.data : subRoot
    if (d.contradiction_flag && d.contradiction_note) {
      ElMessage.warning({
        message: `系统注意到前后表述可能需要对齐：${d.contradiction_note}`,
        duration: 6000
      })
    }
    if (!d.is_completed && d.next_question) {
      messages.value.push({ type: 'ai', content: d.next_question })
      currentQ.value++
    }
    if (d.is_completed && !completed.value) {
      completed.value = true
      try {
        const key = storageKeyAssessment()
        if (key) sessionStorage.removeItem(key)
      } catch (e) {
        /* ignore */
      }
      messages.value.push({ type: 'ai', content: '🎉 测评完成！正在为你生成个性化报告，请稍候（约30-60秒）...' })
      setTimeout(() => genReport(), 1500)
    }
    scroll()
  } catch (e) {
    ElMessage.error('提交失败，请检查网络或稍后重试')
  } finally {
    thinking.value = false
  }
}

const forceComplete = async () => {
  if (completed.value) return
  completed.value = true
  messages.value.push({ type: 'ai', content: '🎉 测评完成！正在为你生成个性化报告，请稍候（约30-60秒）...' })
  const aid = assessmentId.value || restoreAssessmentIdFromStorage()
  if (aid) {
    try {
      const params = new URLSearchParams()
      params.append('assessment_id', String(aid))
      params.append('user_answer', '完成测评')
      await axios.post(`${SB_URL}/aiassessment/submit`, params, {
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        timeout: 120000
      })
    } catch (e) {
      /* ignore */
    }
  }
  try {
    const key = storageKeyAssessment()
    if (key) sessionStorage.removeItem(key)
  } catch (e) {
    /* ignore */
  }
  setTimeout(() => genReport(), 1500)
}

const reportId = ref(null)
const reportProgress = ref(0)
let reportPollTimer = null

const pollReportReady = () => {
  reportProgress.value = 10
  let elapsed = 0
  reportPollTimer = setInterval(async () => {
    elapsed += 5
    // 进度条模拟：前60秒线性到90%，之后缓慢增加
    reportProgress.value = elapsed < 60 ? Math.min(90, 10 + elapsed * 1.3) : Math.min(98, 90 + (elapsed - 60) * 0.1)
    try {
      const username = localStorage.getItem('username')
      const res = await axios.get(`${SB_URL}/aiassessment/latestReport`, { params: { username }, timeout: 5000 })
      if (apiOk(res) && res.data?.data?.report_id) {
        clearInterval(reportPollTimer)
        reportProgress.value = 100
        reportId.value = res.data.data.report_id
        reportGenerated.value = true
        ElMessage.success('报告已生成！')
      }
    } catch(e) {}
    if (elapsed >= 180) {
      clearInterval(reportPollTimer)
      ElMessage.warning('报告生成超时，请稍后在个人中心查看')
    }
  }, 5000)
}

const genReport = async () => {
  try {
    console.log('[链路] genReport开始，assessmentId:', assessmentId.value)

    if (assessmentId.value) {
      try {
        const sbRes = await axios.post(
          `${SB_URL}/aiassessment/generatereport?assessment_id=${assessmentId.value}`,
          null,
          { timeout: 120000 }
        )
        if (apiOk(sbRes)) {
          reportId.value = sbRes.data?.data?.report_id || sbRes.data?.report_id || null
          console.log('[链路] SB报告生成成功，report_id:', reportId.value)
        } else {
          const msg = sbRes.data?.msg || sbRes.data?.message || '报告生成失败'
          console.warn('[链路] SB报告生成失败:', msg)
          ElMessage.error(typeof msg === 'string' ? msg : '报告生成失败')
        }
      } catch (e) {
        const msg = e.response?.data?.msg || e.message || '报告请求失败'
        console.warn('[链路] SB报告请求异常:', msg)
        ElMessage.error(typeof msg === 'string' ? msg : '报告请求失败')
      }
    }
    pollReportReady()
    scroll()
  } catch (e) {
    console.error('[链路] genReport异常:', e)
    pollReportReady()
  }
}

const viewReport = () => {
  if (reportId.value) {
    router.push({ path: '/assessment/report', query: { reportId: reportId.value } })
  } else {
    router.push('/userhome')
  }
}
const scroll = () => {
  nextTick(() => {
    if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight
  })
}
</script>

<style scoped lang="scss">
// Color Palette - 与项目整体风格统一
$primary: #5B86E5;
$primary-dark: #4A6FD1;
$accent: #36D1DC;
$accent-light: #5EDDE8;
$bg-light: #f5f9fc;
$bg-white: #ffffff;
$text-primary: #1a2332;
$text-secondary: #6b7280;
$border-color: #e5eef7;
$success: #10b981;

// Layout
.ai-assessment {
  min-height: 100vh;
  background: linear-gradient(135deg, #f0f7ff 0%, #f5f9fc 50%, #f0f4f8 100%);
  display: flex;
  flex-direction: column;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Helvetica Neue', sans-serif;
}

// Header
.header {
  background: $bg-white;
  padding: 16px 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.08);
  border-bottom: 1px solid $border-color;
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.back-btn {
  transition: all 0.3s ease;
  &:hover {
    background: $bg-light;
  }
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  object-fit: cover;
  box-shadow: 0 2px 8px rgba(91, 134, 229, 0.15);
}

.brand-text h1 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: $text-primary;
  letter-spacing: -0.5px;
}

.brand-text p {
  margin: 2px 0 0 0;
  font-size: 12px;
  color: $text-secondary;
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.timer-display {
  font-size: 14px;
  color: $text-secondary;
  font-weight: 500;
  min-width: 60px;
}

.pause-btn {
  transition: all 0.3s ease;
}

// Main Content
.main {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 24px;
}

// Welcome Screen
.welcome-container {
  width: 100%;
  max-width: 1000px;
}

.welcome-card {
  background: $bg-white;
  border-radius: 20px;
  padding: 60px;
  box-shadow: 0 20px 60px rgba(91, 134, 229, 0.1);
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 60px;
  align-items: center;
}

.welcome-visual {
  display: flex;
  justify-content: center;
  align-items: center;
}

.robot-wrapper {
  position: relative;
  width: 220px;
  height: 220px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.glow {
  position: absolute;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(91, 134, 229, 0.1) 0%, transparent 70%);
  animation: pulse-glow 3s ease-in-out infinite;
}

.robot {
  width: 200px;
  height: 200px;
  border-radius: 50%;
  object-fit: cover;
  position: relative;
  z-index: 1;
  animation: float-robot 3s ease-in-out infinite;
  box-shadow: 0 10px 40px rgba(91, 134, 229, 0.2);
}

.welcome-content h2 {
  margin: 0 0 12px 0;
  font-size: 36px;
  font-weight: 800;
  color: $text-primary;
  letter-spacing: -1px;
}

.subtitle {
  margin: 0 0 16px 0;
  font-size: 16px;
  color: $accent;
  font-weight: 600;
}

.description {
  margin: 0 0 28px 0;
  font-size: 15px;
  color: $text-secondary;
  line-height: 1.7;
}

.features {
  display: flex;
  gap: 16px;
  margin-bottom: 32px;
}

.feature {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: $text-secondary;
  font-weight: 500;
}

.icon {
  font-size: 20px;
}

.start-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 12px;
  background: linear-gradient(135deg, $primary 0%, $accent 100%);
  border: none;
  transition: all 0.3s ease;
  
  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 12px 32px rgba(91, 134, 229, 0.3);
  }
}

// Chat Layout
.chat-container {
  width: 100%;
  max-width: 1400px;
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 20px;
  height: calc(100vh - 180px);
}

.chat-main {
  background: $bg-white;
  border-radius: 16px;
  box-shadow: 0 10px 40px rgba(91, 134, 229, 0.08);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: 28px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  
  &::-webkit-scrollbar {
    width: 6px;
  }
  
  &::-webkit-scrollbar-track {
    background: transparent;
  }
  
  &::-webkit-scrollbar-thumb {
    background: $border-color;
    border-radius: 3px;
    
    &:hover {
      background: #cbd5e1;
    }
  }
}

.message {
  display: flex;
  gap: 12px;
  animation: slide-in 0.3s ease-out;

  &.user {
    justify-content: flex-end;
}
}

.message-avatar {
  flex-shrink: 0;

  img {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
    box-shadow: 0 2px 8px rgba(91, 134, 229, 0.15);
  }
}

.message-content {
  display: flex;
  flex-direction: column;
  max-width: 70%;
}

.bubble {
  padding: 12px 16px;
  border-radius: 14px;
  word-break: break-word;
  line-height: 1.6;
  font-size: 14px;
}

.message.ai .bubble {
  background: $bg-light;
  color: $text-primary;
  border: 1px solid $border-color;
}

.message.user .bubble {
  background: linear-gradient(135deg, $primary 0%, $accent 100%);
  color: $bg-white;
  box-shadow: 0 4px 12px rgba(91, 134, 229, 0.2);
}

.typing-bubble {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 12px 16px;
}

.dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: $text-secondary;
  animation: typing-animation 1.4s infinite;
  
  &:nth-child(2) {
    animation-delay: 0.2s;
  }
  
  &:nth-child(3) {
    animation-delay: 0.4s;
  }
}

// Input Section
.input-section {
  padding: 20px 28px;
  border-top: 1px solid $border-color;
  background: $bg-white;
}

.input-wrapper {
  display: flex;
  gap: 12px;
}

.message-input {
  flex: 1;
  
  :deep(.el-textarea__inner) {
    border-radius: 10px;
    border: 1px solid $border-color;
  font-size: 14px;
    resize: none;
    transition: all 0.3s ease;
    
    &:focus {
      border-color: $primary;
      box-shadow: 0 0 0 3px rgba(91, 134, 229, 0.1);
    }
  }
}

.send-btn {
  padding: 0 24px;
  height: auto;
  border-radius: 10px;
  font-weight: 600;
  transition: all 0.3s ease;
  
  &:hover {
  transform: translateY(-2px);
    box-shadow: 0 8px 20px rgba(91, 134, 229, 0.3);
  }
}

// Completion Section
.completion-section {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

.completion-card {
  text-align: center;
}

.completion-icon {
  font-size: 64px;
  margin-bottom: 16px;
  animation: scale-in 0.5s ease-out;
}

.completion-card h3 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 700;
  color: $text-primary;
}

.completion-card p {
  margin: 0 0 24px 0;
  font-size: 14px;
  color: $text-secondary;
}

.view-report-btn {
  border-radius: 10px;
  font-weight: 600;
  padding: 0 32px;
  height: 40px;
}

.completion-btns {
  display: flex;
  gap: 12px;
  justify-content: center;
  flex-wrap: wrap;
}

// Side Panel
.side-panel {
  background: $bg-white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 10px 40px rgba(91, 134, 229, 0.08);
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 24px;
  
  &::-webkit-scrollbar {
    width: 6px;
  }
  
  &::-webkit-scrollbar-track {
    background: transparent;
  }
  
  &::-webkit-scrollbar-thumb {
    background: $border-color;
    border-radius: 3px;
  }
}

.panel-section {
  padding-bottom: 20px;
  border-bottom: 1px solid $border-color;
  
  &:last-child {
    border-bottom: none;
    padding-bottom: 0;
  }
}

.panel-title {
  margin: 0 0 16px 0;
  font-size: 14px;
  font-weight: 700;
  color: $text-primary;
}

.progress-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.progress-item {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}

.progress-item .label {
  color: $text-secondary;
  font-weight: 500;
}

.progress-item .value {
  color: $text-primary;
  font-weight: 600;
}

.progress-bar {
  height: 6px;
  background: $bg-light;
  border-radius: 3px;
  overflow: hidden;
  margin-top: 8px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, $primary 0%, $accent 100%);
  border-radius: 3px;
  transition: width 0.3s ease;
}

.tips-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
    flex-direction: column;
  gap: 10px;
}

.tips-list li {
  font-size: 13px;
  color: $text-secondary;
  line-height: 1.6;
    display: flex;
  align-items: flex-start;
  gap: 8px;
}

.tip-icon {
  color: $success;
  font-weight: 700;
  flex-shrink: 0;
  margin-top: 1px;
}

// Animations
@keyframes float-robot {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-20px);
  }
}

@keyframes pulse-glow {
  0%, 100% {
    transform: scale(1);
    opacity: 0.5;
  }
  50% {
    transform: scale(1.1);
    opacity: 0.8;
  }
}

@keyframes slide-in {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes typing-animation {
  0%, 60%, 100% {
    opacity: 0.4;
  }
  30% {
    opacity: 1;
  }
}

@keyframes scale-in {
  from {
    opacity: 0;
    transform: scale(0.8);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

// Responsive
@media (max-width: 1024px) {
  .chat-container {
    grid-template-columns: 1fr;
  }
  
  .side-panel {
    display: none;
  }
  
  .welcome-card {
    grid-template-columns: 1fr;
    gap: 40px;
    padding: 40px;
  }
}

@media (max-width: 768px) {
  .header {
    padding: 12px 16px;
  }
  
  .welcome-card {
    padding: 32px 20px;
  }
  
  .welcome-content h2 {
    font-size: 28px;
  }
  
  .message-content {
    max-width: 85%;
  }
  
  .main {
    padding: 16px 12px;
  }
}
</style>
