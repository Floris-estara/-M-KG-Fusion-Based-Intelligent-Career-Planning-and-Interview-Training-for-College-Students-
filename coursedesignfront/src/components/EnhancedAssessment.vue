<template>
  <div class="enhanced-assessment">
    <!-- 保持原有顶部导航和进度条设计 -->
    <header class="assessment-header">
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
              <ChatDotRound />
            </el-icon>
            <div>
              <h1 class="logo-text">CogMirror</h1>
              <p class="logo-subtitle">智能化测评中心</p>
            </div>
          </div>
        </div>

        <div class="right-info">
          <div class="mode-indicator">
            <el-tag :type="getModeTagType(assessmentMode)">
              {{ getModeLabel(assessmentMode) }}
            </el-tag>
          </div>
          <el-button
            @click="togglePause"
            :type="isPaused ? 'success' : 'primary'"
            plain
            class="pause-btn"
          >
            <el-icon v-if="isPaused"><VideoPlay /></el-icon>
            <el-icon v-else><VideoPause /></el-icon>
            {{ isPaused ? '继续' : '暂停' }}
          </el-button>
        </div>
      </div>

      <!-- 增强的进度条 -->
      <div class="progress-container">
        <div class="progress-header">
          <span class="progress-label">测评进度</span>
          <span class="progress-percent">{{ progressPercent }}</span>
        </div>
        <el-progress
          :percentage="progress"
          :stroke-width="8"
          :show-text="false"
          color="linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)"
        />

        <!-- 维度进度展示 -->
        <div class="dimension-progress">
          <div
            v-for="dim in dimensionProgress"
            :key="dim.dimension"
            class="dimension-item"
          >
            <div class="dimension-label">{{ dim.label }}</div>
            <div class="dimension-bar">
              <el-progress
                :percentage="dim.progress"
                :stroke-width="4"
                :show-text="false"
                :color="dim.color"
              />
            </div>
          </div>
        </div>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="assessment-main">
      <!-- 聊天区域 -->
      <div class="chat-section">
        <div class="chat-container" ref="chatContainer">
          <!-- 历史消息 -->
          <div
            v-for="(msg, index) in chatMessages"
            :key="index"
            :class="['message-row', msg.type === 'ai' ? 'ai-message' : 'user-message']"
          >
            <div class="message-avatar" v-if="msg.type === 'ai'">
              <div class="ai-avatar">
                <img
                  src="http://YOUR-DB-HOST:30089/i/2025/12/14/693e507071e2b.png"
                  alt="AI头像"
                  class="ai-avatar-img"
                />
              </div>
            </div>

            <div class="message-bubble" :class="{ 'user-bubble': msg.type === 'user' }">
              <div class="message-header">
                <span class="message-sender">{{ msg.sender }}</span>
                <span class="message-time">{{ msg.time }}</span>
                <el-tag
                  v-if="msg.dimension"
                  size="small"
                  :type="getDimensionTagType(msg.dimension)"
                >
                  {{ getDimensionLabel(msg.dimension) }}
                </el-tag>
              </div>
              <div class="message-content">
                <!-- 文本消息 -->
                <p v-if="msg.contentType === 'text'" v-html="formatMessage(msg.content)"></p>

                <!-- 选择题 -->
                <div v-else-if="msg.contentType === 'choice'" class="choice-question">
                  <p>{{ msg.question }}</p>
                  <div class="choice-options">
                    <el-checkbox-group
                      v-model="msg.selectedOptions"
                      @change="handleChoiceChange(msg)"
                    >
                      <el-checkbox
                        v-for="option in msg.options"
                        :key="option"
                        :label="option"
                        class="choice-option"
                      >
                        {{ option }}
                      </el-checkbox>
                    </el-checkbox-group>
                  </div>
                  <el-button
                    type="primary"
                    @click="submitChoiceAnswer(msg)"
                    :disabled="!msg.selectedOptions || msg.selectedOptions.length === 0"
                    class="submit-btn"
                  >
                    提交答案
                  </el-button>
                </div>

                <!-- 量表题 -->
                <div v-else-if="msg.contentType === 'scale'" class="scale-question">
                  <p>{{ msg.question }}</p>
                  <div class="scale-container">
                    <el-radio-group v-model="msg.scaleValue" @change="handleScaleChange(msg)">
                      <el-radio
                        v-for="(label, index) in msg.scaleLabels"
                        :key="index"
                        :label="index + 1"
                        class="scale-option"
                      >
                        <div class="scale-label">
                          <span class="scale-value">{{ index + 1 }}</span>
                          <span class="scale-text">{{ label }}</span>
                        </div>
                      </el-radio>
                    </el-radio-group>
                  </div>
                  <el-button
                    type="primary"
                    @click="submitScaleAnswer(msg)"
                    :disabled="!msg.scaleValue"
                    class="submit-btn"
                  >
                    提交答案
                  </el-button>
                </div>
              </div>
            </div>

            <div class="message-avatar" v-if="msg.type === 'user'">
              <div class="user-avatar">
                <el-icon><User /></el-icon>
              </div>
            </div>
          </div>

          <!-- 正在输入指示器 -->
          <div v-if="isTyping" class="typing-indicator">
            <div class="typing-dots">
              <span></span>
              <span></span>
              <span></span>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="input-section">
        <!-- 文本输入 -->
        <div v-if="currentInputMode === 'text'" class="text-input-container">
          <el-input
            v-model="userInput"
            type="textarea"
            :rows="3"
            placeholder="请输入你的回答..."
            @keydown.ctrl.enter="sendMessage"
            class="text-input"
          />
          <div class="input-actions">
            <el-button
              type="primary"
              @click="sendMessage"
              :loading="isSending"
              class="send-btn"
            >
              发送
            </el-button>
          </div>
        </div>

        <!-- 语音输入 -->
        <div v-else-if="currentInputMode === 'voice'" class="voice-input-container">
          <el-button
            @click="toggleVoiceRecording"
            :type="isRecording ? 'danger' : 'primary'"
            :icon="isRecording ? Microphone : VideoPause"
            class="voice-btn"
            size="large"
          >
            {{ isRecording ? '停止录音' : '开始语音输入' }}
          </el-button>
          <div v-if="voiceTranscript" class="voice-transcript">
            <p>识别内容：{{ voiceTranscript }}</p>
          </div>
        </div>
      </div>

      <!-- 输入模式切换 -->
      <div class="input-mode-switcher">
        <el-radio-group v-model="currentInputMode" size="small">
          <el-radio-button label="text">
            <el-icon><EditPen /></el-icon>
            文字
          </el-radio-button>
          <el-radio-button label="voice">
            <el-icon><Microphone /></el-icon>
            语音
          </el-radio-button>
        </el-radio-group>
      </div>
    </main>
  </div>
</template>

<script>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  ChatDotRound,
  VideoPlay,
  VideoPause,
  User,
  EditPen,
  Microphone,
  QuestionFilled
} from '@element-plus/icons-vue'
import api from '../api/axios'

export default {
  name: 'EnhancedAssessment',
  components: {
    ArrowLeft,
    ChatDotRound,
    VideoPlay,
    VideoPause,
    User,
    EditPen,
    Microphone,
    QuestionFilled
  },
  setup() {
    const router = useRouter()

    // 响应式数据
    const assessmentId = ref(null)
    const assessmentMode = ref('MIXED') // MIXED, TEXT_ONLY, CHOICE_ONLY
    const isPaused = ref(false)
    const isTyping = ref(false)
    const isSending = ref(false)
    const isRecording = ref(false)
    const progress = ref(0)
    const progressPercent = ref('0%')
    const currentInputMode = ref('text')
    const userInput = ref('')
    const voiceTranscript = ref('')
    const chatContainer = ref(null)

    // 聊天消息
    const chatMessages = ref([])

    // 维度进度
    const dimensionProgress = reactive([
      { dimension: 'INTEREST', label: '兴趣探索', progress: 0, color: '#1a2980' },
      { dimension: 'SKILL', label: '技能评估', progress: 0, color: '#26d0ce' },
      { dimension: 'PERSONALITY', label: '性格分析', progress: 0, color: '#7b68ee' },
      { dimension: 'VALUES', label: '价值观', progress: 0, color: '#ff6b6b' }
    ])

    // 初始化测评
    const initAssessment = async () => {
      try {
        const userId = localStorage.getItem('userId')
        const response = await api.post('/enhancedaiassessment/initmultimodal', {
          user_id: userId,
          assessment_mode: assessmentMode.value
        })

        if (response.data.code === 200 || response.data.code === 0) {
          assessmentId.value = response.data.data.assessment_id

          // 添加欢迎消息
          addMessage({
            type: 'ai',
            sender: 'AI测评顾问',
            content: response.data.data.welcome_message,
            time: formatTime(new Date())
          })

          // 显示第一个问题
          const firstQuestion = response.data.data.first_question
          addQuestionToChat(firstQuestion)

          updateProgress()
        }
      } catch (error) {
        ElMessage.error('初始化测评失败')
        console.error(error)
      }
    }

    // 添加消息到聊天
    const addMessage = (message) => {
      chatMessages.value.push(message)
      scrollToBottom()
    }

    // 添加问题到聊天
    const addQuestionToChat = (question) => {
      const message = {
        type: 'ai',
        sender: 'AI测评顾问',
        dimension: question.dimension,
        time: formatTime(new Date())
      }

      if (question.type === 'CHOICE') {
        message.contentType = 'choice'
        message.question = question.text
        message.options = question.options
        message.selectedOptions = []
        message.allow_multiple = question.allow_multiple || false
      } else if (question.type === 'SCALE') {
        message.contentType = 'scale'
        message.question = question.text
        message.scaleLabels = question.scale_labels
        message.scaleValue = null
      } else {
        message.contentType = 'text'
        message.content = question.text
      }

      addMessage(message)
    }

    // 发送文本消息
    const sendMessage = async () => {
      if (!userInput.value.trim()) return

      const userMessage = {
        type: 'user',
        sender: '我',
        content: userInput.value,
        time: formatTime(new Date())
      }

      addMessage(userMessage)

      const messageContent = userInput.value
      userInput.value = ''
      isSending.value = true
      isTyping.value = true

      try {
        const response = await api.post('/enhancedaiassessment/submitmultimodal', {
          assessment_id: assessmentId.value,
          user_answer: messageContent,
          answer_mode: 'TEXT'
        })

        if (response.data.code === 200 || response.data.code === 0) {
          // 处理下一个问题或测评完成
          if (response.data.data.is_completed) {
            handleAssessmentComplete()
          } else {
            const nextQuestion = response.data.data.next_question
            if (nextQuestion) {
              addQuestionToChat(nextQuestion)
            }

            // 检查是否有追问
            if (response.data.data.follow_up_question) {
              setTimeout(() => {
                addQuestionToChat({
                  type: 'TEXT_DIALOGUE',
                  dimension: nextQuestion.dimension,
                  text: response.data.data.follow_up_question
                })
              }, 1000)
            }
          }

          updateProgress()
        }
      } catch (error) {
        ElMessage.error('发送失败')
        console.error(error)
      } finally {
        isSending.value = false
        isTyping.value = false
      }
    }

    // 提交选择题答案
    const submitChoiceAnswer = async (questionMsg) => {
      if (!questionMsg.selectedOptions || questionMsg.selectedOptions.length === 0) {
        ElMessage.warning('请选择至少一个选项')
        return
      }

      try {
        const response = await api.post('/aiassessment/submitchoice', {
          assessment_id: assessmentId.value,
          question_sequence: questionMsg.sequence,
          selected_options: questionMsg.selectedOptions
        })

        if (response.data.code === 200 || response.data.code === 0) {
          // 添加用户回答到聊天
          addMessage({
            type: 'user',
            sender: '我',
            content: `我选择了：${questionMsg.selectedOptions.join('、')}`,
            time: formatTime(new Date())
          })

          // 处理下一个问题
          if (response.data.data.is_completed) {
            handleAssessmentComplete()
          } else {
            const nextQuestion = response.data.data.next_question
            if (nextQuestion) {
              setTimeout(() => {
                addQuestionToChat(nextQuestion)
              }, 1000)
            }
          }

          updateProgress()
        }
      } catch (error) {
        ElMessage.error('提交答案失败')
        console.error(error)
      }
    }

    // 提交量表答案
    const submitScaleAnswer = async (questionMsg) => {
      if (!questionMsg.scaleValue) {
        ElMessage.warning('请选择一个评分')
        return
      }

      try {
        const response = await api.post('/aiassessment/submitscale', {
          assessment_id: assessmentId.value,
          question_sequence: questionMsg.sequence,
          score: questionMsg.scaleValue
        })

        if (response.data.code === 200 || response.data.code === 0) {
          // 添加用户回答到聊天
          const label = questionMsg.scaleLabels[questionMsg.scaleValue - 1]
          addMessage({
            type: 'user',
            sender: '我',
            content: `我的评分：${questionMsg.scaleValue} - ${label}`,
            time: formatTime(new Date())
          })

          // 处理下一个问题
          if (response.data.data.is_completed) {
            handleAssessmentComplete()
          } else {
            const nextQuestion = response.data.data.next_question
            if (nextQuestion) {
              setTimeout(() => {
                addQuestionToChat(nextQuestion)
              }, 1000)
            }
          }

          updateProgress()
        }
      } catch (error) {
        ElMessage.error('提交答案失败')
        console.error(error)
      }
    }

    // 处理测评完成
    const handleAssessmentComplete = async () => {
      addMessage({
        type: 'ai',
        sender: 'AI测评顾问',
        content: '🎉 恭喜你完成了所有测评问题！正在为你生成个性化报告...',
        time: formatTime(new Date())
      })

      try {
        const response = await api.post('/enhancedaiassessment/generateenhancedreport', {
          assessment_id: assessmentId.value
        })

        if (response.data.code === 200 || response.data.code === 0) {
          // 跳转到报告页面
          router.push({
            path: '/assessment/report',
            query: {
              reportId: response.data.data.report_id
            }
          })
        }
      } catch (error) {
        ElMessage.error('生成报告失败')
        console.error(error)
      }
    }

    // 更新进度
    const updateProgress = () => {
      // 计算总进度
      const totalQuestions = chatMessages.value.filter(m => m.type === 'ai').length
      const answeredQuestions = chatMessages.value.filter(m => m.type === 'user').length

      progress.value = Math.round((answeredQuestions / totalQuestions) * 100)
      progressPercent.value = `${progress.value}%`

      // 更新维度进度
      updateDimensionProgress()
    }

    // 更新维度进度
    const updateDimensionProgress = () => {
      const answeredQuestions = chatMessages.value.filter(m => m.type === 'user')

      dimensionProgress.forEach(dim => {
        const dimQuestions = answeredQuestions.filter(m => m.dimension === dim.dimension)
        dim.progress = dimQuestions.length > 0 ? 100 : 0
      })
    }

    // 滚动到底部
    const scrollToBottom = () => {
      nextTick(() => {
        if (chatContainer.value) {
          chatContainer.value.scrollTop = chatContainer.value.scrollHeight
        }
      })
    }

    // 格式化时间
    const formatTime = (date) => {
      return date.toLocaleTimeString('zh-CN', {
        hour: '2-digit',
        minute: '2-digit'
      })
    }

    // 格式化消息
    const formatMessage = (content) => {
      return content.replace(/\n/g, '<br>')
    }

    // 获取模式标签
    const getModeLabel = (mode) => {
      const labels = {
        'MIXED': '混合模式',
        'TEXT_ONLY': '纯文本',
        'CHOICE_ONLY': '纯选择题'
      }
      return labels[mode] || mode
    }

    // 获取模式标签类型
    const getModeTagType = (mode) => {
      const types = {
        'MIXED': 'primary',
        'TEXT_ONLY': 'success',
        'CHOICE_ONLY': 'warning'
      }
      return types[mode] || 'info'
    }

    // 获取维度标签
    const getDimensionLabel = (dimension) => {
      const labels = {
        'INTEREST': '兴趣',
        'SKILL': '技能',
        'PERSONALITY': '性格',
        'VALUES': '价值观'
      }
      return labels[dimension] || dimension
    }

    // 获取维度标签类型
    const getDimensionTagType = (dimension) => {
      const types = {
        'INTEREST': 'primary',
        'SKILL': 'success',
        'PERSONALITY': 'warning',
        'VALUES': 'danger'
      }
      return types[dimension] || 'info'
    }

    // 返回
    const goBack = () => {
      router.back()
    }

    // 暂停/继续
    const togglePause = () => {
      isPaused.value = !isPaused.value
      // 实现暂停逻辑
    }

    // 切换语音录制
    const toggleVoiceRecording = () => {
      isRecording.value = !isRecording.value
      // 实现语音录制逻辑
    }

    // 处理选择变化
    const handleChoiceChange = (questionMsg) => {
      // 处理选择题选项变化
    }

    // 处理量表变化
    const handleScaleChange = (questionMsg) => {
      // 处理量表评分变化
    }

    onMounted(() => {
      initAssessment()
    })

    return {
      assessmentId,
      assessmentMode,
      isPaused,
      isTyping,
      isSending,
      isRecording,
      progress,
      progressPercent,
      currentInputMode,
      userInput,
      voiceTranscript,
      chatMessages,
      dimensionProgress,
      chatContainer,
      sendMessage,
      submitChoiceAnswer,
      submitScaleAnswer,
      goBack,
      togglePause,
      toggleVoiceRecording,
      handleChoiceChange,
      handleScaleChange,
      formatMessage,
      getModeLabel,
      getModeTagType,
      getDimensionLabel,
      getDimensionTagType
    }
  }
}
</script>

<style scoped>
/* 保持原有样式，添加新的多模态样式 */
.enhanced-assessment {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.assessment-header {
  background: white;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  padding: 1rem;
  position: relative;
  z-index: 10;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
}

.left-section {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.logo-section {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.logo-text {
  margin: 0;
  font-size: 1.5rem;
  font-weight: bold;
  color: #1a2980;
}

.logo-subtitle {
  margin: 0;
  font-size: 0.875rem;
  color: #666;
}

.right-info {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.mode-indicator {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.progress-container {
  max-width: 600px;
  margin: 0 auto;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
}

.progress-label {
  font-size: 0.875rem;
  color: #666;
}

.progress-percent {
  font-weight: bold;
  color: #1a2980;
}

.dimension-progress {
  margin-top: 1rem;
}

.dimension-item {
  margin-bottom: 0.5rem;
}

.dimension-label {
  font-size: 0.75rem;
  color: #666;
  margin-bottom: 0.25rem;
}

.dimension-bar {
  max-width: 200px;
}

.assessment-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.chat-section {
  flex: 1;
  overflow-y: auto;
  padding: 1rem;
}

.chat-container {
  max-width: 800px;
  margin: 0 auto;
  min-height: 100%;
}

.message-row {
  display: flex;
  margin-bottom: 1rem;
  align-items: flex-start;
  gap: 0.5rem;
}

.ai-message {
  justify-content: flex-start;
}

.user-message {
  justify-content: flex-end;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.ai-avatar {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
}

.ai-avatar-img {
  width: 32px;
  height: 32px;
  border-radius: 50%;
}

.user-avatar {
  background: #e0e0e0;
  color: #666;
}

.message-bubble {
  max-width: 60%;
  padding: 1rem;
  border-radius: 1rem;
  background: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  position: relative;
}

.user-bubble {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 0.5rem;
  font-size: 0.875rem;
}

.message-sender {
  font-weight: bold;
}

.message-time {
  color: #999;
  font-size: 0.75rem;
}

.message-content {
  line-height: 1.5;
}

.choice-question {
  margin-bottom: 1rem;
}

.choice-options {
  margin: 1rem 0;
}

.choice-option {
  display: block;
  margin-bottom: 0.5rem;
}

.scale-question {
  margin-bottom: 1rem;
}

.scale-container {
  margin: 1rem 0;
}

.scale-option {
  display: block;
  margin-bottom: 0.5rem;
  width: 100%;
}

.scale-label {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.scale-value {
  font-weight: bold;
  color: #1a2980;
}

.scale-text {
  color: #666;
}

.submit-btn {
  margin-top: 1rem;
}

.input-section {
  background: white;
  padding: 1rem;
  border-top: 1px solid #e0e0e0;
}

.text-input-container {
  display: flex;
  gap: 1rem;
  align-items: flex-end;
}

.text-input {
  flex: 1;
}

.input-actions {
  display: flex;
  gap: 0.5rem;
}

.voice-input-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
}

.voice-btn {
  border-radius: 50%;
  width: 60px;
  height: 60px;
}

.voice-transcript {
  padding: 1rem;
  background: #f5f5f5;
  border-radius: 0.5rem;
  width: 100%;
  max-width: 400px;
}

.input-mode-switcher {
  position: fixed;
  bottom: 2rem;
  right: 2rem;
  background: white;
  padding: 0.5rem;
  border-radius: 2rem;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.typing-indicator {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 1rem;
}

.typing-dots {
  display: flex;
  gap: 0.25rem;
}

.typing-dots span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #1a2980;
  animation: typing 1.4s infinite;
}

.typing-dots span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-dots span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
  }
  30% {
    transform: translateY(-10px);
  }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .message-bubble {
    max-width: 80%;
  }

  .dimension-progress {
    display: none;
  }
}
</style>