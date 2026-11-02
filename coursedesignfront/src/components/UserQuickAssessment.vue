<template>
  <div class="quick-assessment-page">
    <header class="assessment-header">
      <div class="header-content">
        <div class="header-left">
          <el-button @click="handleExit" :icon="Close" circle class="exit-btn" />
          <div class="header-title">
            <h1>职业倾向初测（潜能—职类映射）</h1>
            <div class="assessment-meta">
              <el-tag type="primary">可解释测评</el-tag>
              <el-tag type="success" effect="plain">六维潜能</el-tag>
              <span class="subtitle">10 题 · 约 4 分钟 · 输出八类职岗与画像联动提示</span>
            </div>
          </div>
        </div>
        <div class="header-right">
          <div class="progress-info">
            <span class="progress-text">{{ currentQuestion + 1 }}/{{ totalQuestions }}</span>
            <el-progress :percentage="progressPercentage" :stroke-width="8" :show-text="false" color="#1a2980" />
          </div>
        </div>
      </div>
    </header>

    <main class="assessment-main">
      <div v-if="!started && !completed" class="welcome-section">
        <div class="welcome-card">
          <div class="welcome-icon">
            <el-icon :size="80"><Compass /></el-icon>
          </div>
          <h2>科学初测，衔接 AI 深度测评与职业匹配</h2>
          <p class="welcome-desc">
            基于「探究分析 IA / 进取推动 EA / 构思设计 CD / 组织协调 OC / 稳定执行 ST / 人际共情 IN」六维潜能模型，
            10 道情境题累计计分后，由<strong>显式规则引擎</strong>映射至管理、研发、市场、运营、行政、设计、生产、顾问八类职轨，
            结果可复述、可答辩展示，并与个人档案交叉生成发展提示。
          </p>
          <div v-if="basicsLoading" class="basics-loading">正在读取你在个人中心填写的基础信息…</div>
          <ul v-else-if="basicsSummaryLines.length" class="basics-summary">
            <li v-for="(line, i) in basicsSummaryLines" :key="i">{{ line }}</li>
          </ul>
          <div class="career-types">
            <el-tag v-for="type in careerTypes" :key="type" effect="plain" size="large">{{ type }}</el-tag>
          </div>
          <el-button type="primary" size="large" @click="startAssessment" class="start-btn">
            <el-icon><Right /></el-icon>开始测评
          </el-button>
        </div>
      </div>

      <div v-if="started && !completed" class="question-section">
        <transition name="slide-fade" mode="out-in">
          <div :key="currentQuestion" class="question-card">
            <div class="question-header">
              <div class="question-tags">
                <el-tag :type="getDimensionColor(questions[currentQuestion].dimension)" effect="dark">
                  {{ questions[currentQuestion].dimension }}
                </el-tag>
                <el-tag v-if="questions[currentQuestion].facet" type="info" effect="plain" size="small">
                  {{ questions[currentQuestion].facet }}
                </el-tag>
              </div>
              <span class="question-number">问题 {{ currentQuestion + 1 }} / {{ totalQuestions }}</span>
            </div>
            <h3 class="question-text">{{ questions[currentQuestion].question }}</h3>
            <div class="options-grid">
              <div v-for="(option, index) in questions[currentQuestion].options" :key="index"
                class="option-card" :class="{ 'selected': selectedOption === index, 'disabled': isAnimating }"
                @click="selectOption(index)">
                <div class="option-icon">{{ getOptionIcon(index) }}</div>
                <div class="option-content">
                  <div class="option-label">{{ option.label }}</div>
                  <div class="option-desc">{{ option.description }}</div>
                </div>
                <div class="option-check" v-if="selectedOption === index">
                  <el-icon><Check /></el-icon>
                </div>
              </div>
            </div>
            <div class="question-footer">
              <el-button v-if="currentQuestion > 0" @click="previousQuestion" :disabled="isAnimating">
                <el-icon><ArrowLeft /></el-icon>上一题
              </el-button>
              <el-button type="primary" @click="nextQuestion" :disabled="selectedOption === null || isAnimating">
                {{ currentQuestion < totalQuestions - 1 ? '下一题' : '完成测评' }}
                <el-icon><ArrowRight /></el-icon>
              </el-button>
            </div>
          </div>
        </transition>
      </div>

      <div v-if="completed" class="result-section">
        <div class="result-card">
          <div class="result-icon">
            <el-icon :size="100" color="#1a2980"><TrophyBase /></el-icon>
          </div>
          <h2>测评完成！</h2>
          <div class="result-content">
            <div class="career-result">
              <div class="career-type">
                <span class="label">规则引擎推荐职轨</span>
                <span class="value">{{ result.careerType }}</span>
              </div>
              <div class="result-meta-tags">
                <el-tag :type="result.matchedByRule ? 'success' : 'warning'" size="small" effect="dark">
                  {{ result.matchedByRule ? '已命中八类判定规则' : '潜能拓扑推断（未命中阈值时）' }}
                </el-tag>
                <el-tag v-if="result.topTwoPotential?.length" type="info" size="small" effect="plain">
                  核心潜能 Top2：{{ result.topTwoPotential.join('、') }}
                </el-tag>
              </div>
              <el-alert type="info" :closable="false" show-icon class="track-disclaimer">
                测评以<strong>六维软实力（潜能）</strong>为主；上列职轨是可解释的倾向标签。与<strong>目标岗位</strong>的匹配度与能力差异，请在「个人能力画像 / 求职意向」与职业匹配中结合你填写的意向岗位查看。
              </el-alert>
              <div class="confidence">
                <span class="label">匹配置信度（规则强度 + 维度离散度）</span>
                <el-progress :percentage="result.confidence" :stroke-width="20" :color="getConfidenceColor(result.confidence)">
                  <span class="confidence-text">{{ result.confidence }}%</span>
                </el-progress>
              </div>
            </div>
            <div class="dimension-scores">
              <h4>六维潜能（相对满分的百分位）</h4>
              <div class="score-item" v-for="(score, dimension) in result.dimensionScores" :key="dimension">
                <span class="dimension-name">{{ dimension }}</span>
                <el-progress :percentage="score" :stroke-width="12" color="#26d0ce" />
              </div>
            </div>
            <div v-if="result.basicsHints?.length" class="basics-hints">
              <h4>结合档案的发展提示</h4>
              <el-alert v-for="(h, i) in result.basicsHints" :key="i" type="info" :closable="false" show-icon class="hint-alert">
                <template #default><span class="hint-text">{{ h }}</span></template>
              </el-alert>
            </div>
            <div class="result-description">
              <p class="desc-body">{{ result.description }}</p>
            </div>
          </div>
          <el-button type="primary" size="large" @click="proceedToDeepAssessment" class="proceed-btn">
            <el-icon><Right /></el-icon>继续深度测评
          </el-button>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import { Close, Compass, Right, ArrowLeft, ArrowRight, Check, TrophyBase } from '@element-plus/icons-vue'
import { assessmentQuestions, computeQuickAssessmentResult } from '../data/quickAssessmentQuestions.js'

const router = useRouter()
/** 个人中心已填写的背景，用于欢迎页与写入初测结果，深度测评 init 会再并入服务端 */
const userBasics = ref(null)
const basicsLoading = ref(false)

const started = ref(false)
const completed = ref(false)
const currentQuestion = ref(0)
const selectedOption = ref(null)
const answers = ref([])
const isAnimating = ref(false)
const result = ref(null)
const careerTypes = ['管理类', '研发类', '市场类', '运营类', '行政类', '设计类', '生产类', '顾问类']
const questions = ref(assessmentQuestions)

const basicsSummaryLines = computed(() => {
  const b = userBasics.value
  if (!b) return []
  const lines = []
  if (b.targetCareer) lines.push(`目标职业：${b.targetCareer}`)
  if (b.major) lines.push(`专业方向：${b.major}`)
  if (b.education) lines.push(`学历：${b.education}`)
  if (b.educationBackground) lines.push(`教育背景：${b.educationBackground}`)
  if (b.industryPreference) lines.push(`行业偏好：${b.industryPreference}`)
  return lines.slice(0, 5)
})

const loadUserBasics = async () => {
  const username = localStorage.getItem('username')
  if (!username) return
  basicsLoading.value = true
  try {
    const [detailRes, portraitRes] = await Promise.all([
      axios.get('http://127.0.0.1:8080/getuserdetailbyusername', { params: { username }, timeout: 8000 }),
      axios.get('http://127.0.0.1:8080/getuserportraitbyusername', { params: { username }, timeout: 8000 })
    ])
    const detail = detailRes.data?.data?.detail || detailRes.data?.detail
    let trait = {}
    try {
      const pt = portraitRes.data?.data?.portrait?.personality_trait || portraitRes.data?.portrait?.personality_trait
      if (pt && typeof pt === 'string') trait = JSON.parse(pt)
      else if (pt && typeof pt === 'object') trait = pt
    } catch {
      trait = {}
    }
    userBasics.value = {
      educationBackground: detail?.education_background || '',
      internshipExperience: detail?.internship_experience || '',
      industryPreference: detail?.industry_preference || '',
      targetCareer: trait.targetCareer || trait.target_career || '',
      major: trait.major || '',
      education: trait.education || trait.education_level || '',
      quickCareerType: trait.quickCareerType || trait.careerType || ''
    }
  } catch (e) {
    console.warn('加载用户基础信息失败', e)
    userBasics.value = null
  } finally {
    basicsLoading.value = false
  }
}

onMounted(() => {
  loadUserBasics()
})

const totalQuestions = computed(() => questions.value.length)
const progressPercentage = computed(() => Math.round(((currentQuestion.value + 1) / totalQuestions.value) * 100))

const startAssessment = () => { started.value = true }
const selectOption = (index) => { if (!isAnimating.value) selectedOption.value = index }
const previousQuestion = () => {
  if (currentQuestion.value > 0) {
    isAnimating.value = true
    setTimeout(() => {
      currentQuestion.value--
      selectedOption.value = answers.value[currentQuestion.value] ?? null
      isAnimating.value = false
    }, 300)
  }
}

const nextQuestion = () => {
  if (selectedOption.value === null) return
  answers.value[currentQuestion.value] = selectedOption.value
  isAnimating.value = true
  setTimeout(() => {
    if (currentQuestion.value < totalQuestions.value - 1) {
      currentQuestion.value++
      selectedOption.value = answers.value[currentQuestion.value] ?? null
    } else {
      calculateResult()
    }
    isAnimating.value = false
  }, 300)
}

const calculateResult = () => {
  const b = userBasics.value
  const computed = computeQuickAssessmentResult(answers.value, b)
  const scores = computed.rawScores
  const totalLegacy = Object.values(scores).reduce((a, x) => a + x, 0) || 1

  result.value = {
    ...computed,
    quickCareerType: computed.careerType,
    ...(b && {
      targetCareer: b.targetCareer || undefined,
      major: b.major || undefined,
      education: b.education || undefined,
      educationBackground: b.educationBackground || undefined,
      industryPreference: b.industryPreference || undefined
    })
  }
  completed.value = true
  localStorage.setItem('quickAssessmentResult', JSON.stringify(result.value))
  const username = localStorage.getItem('username') || ''
  if (username) {
    const dimArr = [
      Math.min(100, Math.round((scores.tech / totalLegacy) * 100)),
      Math.min(100, Math.round((scores.market / totalLegacy) * 100)),
      Math.min(100, Math.round((scores.design / totalLegacy) * 100)),
      Math.min(100, Math.round((scores.data / totalLegacy) * 100)),
      Math.min(100, Math.round((scores.management / totalLegacy) * 100))
    ]
    localStorage.setItem(`assessment_dim_scores_${username}`, JSON.stringify(dimArr))
  }
}

const proceedToDeepAssessment = () => {
  ElMessage.success('即将开始AI深度对话测评')
  localStorage.setItem('quickAssessmentResult', JSON.stringify(result.value))
  router.push({ name: 'UserAi', query: { fromQuick: 'true', careerType: result.value.careerType, confidence: result.value.confidence } })
}

const handleExit = () => { router.back() }
const getDimensionColor = (dimension) => {
  const colorMap = {
    底层驱动力: 'primary',
    信息处理风格: 'success',
    高压冲突应对: 'danger',
    精力分配: 'warning',
    团队角色认知: 'info',
    环境敏感度: 'success',
    反馈接收模式: 'danger',
    职业锚倾向: 'primary',
    任务中断忍耐力: 'warning',
    职业发展想象: 'success'
  }
  return colorMap[dimension] || 'primary'
}
const getOptionIcon = (index) => ['🎯', '💡', '🚀', '⭐'][index]
const getConfidenceColor = (confidence) => confidence >= 80 ? '#67c23a' : confidence >= 60 ? '#e6a23c' : '#f56c6c'
</script>

<style scoped lang="scss">
.quick-assessment-page { min-height: 100vh; background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%); }
.assessment-header { background: white; box-shadow: 0 2px 10px rgba(0, 0, 0, 0.08); padding: 20px 0; position: sticky; top: 0; z-index: 1000; }
.header-content { max-width: 1200px; margin: 0 auto; padding: 0 24px; display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 20px; }
.exit-btn { background: #f5f7fa; border: none; }
.header-title h1 { margin: 0; font-size: 24px; color: #1a2980; font-weight: 600; }
.assessment-meta { display: flex; align-items: center; gap: 12px; margin-top: 8px; }
.subtitle { color: #666; font-size: 14px; }
.progress-info { display: flex; flex-direction: column; align-items: flex-end; gap: 8px; }
.progress-text { font-size: 16px; font-weight: 600; color: #1a2980; }
.assessment-main { max-width: 900px; margin: 40px auto; padding: 0 24px; }
.welcome-card { background: white; border-radius: 20px; padding: 60px; text-align: center; box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08); }
.welcome-icon { margin-bottom: 24px; color: #1a2980; }
.welcome-card h2 { font-size: 32px; color: #1a2980; margin-bottom: 16px; font-weight: 600; }
.welcome-desc { font-size: 16px; color: #666; line-height: 1.8; margin-bottom: 32px; }
.career-types { display: flex; justify-content: center; gap: 12px; margin-bottom: 40px; flex-wrap: wrap; }
.start-btn { padding: 16px 48px; font-size: 18px; border-radius: 12px; background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%); border: none; }
.question-card { background: white; border-radius: 20px; padding: 40px; box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08); }
.question-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.question-tags { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
.question-number { color: #999; font-size: 14px; }
.question-text { font-size: 24px; color: #333; margin-bottom: 32px; line-height: 1.5; font-weight: 500; }
.options-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; margin-bottom: 32px; }
.option-card { border: 2px solid #e8f4ff; border-radius: 16px; padding: 20px; cursor: pointer; transition: all 0.3s; position: relative; background: #fafbfc; }
.option-card:hover { border-color: #1a2980; transform: translateY(-4px); box-shadow: 0 8px 24px rgba(26, 41, 128, 0.12); background: white; }
.option-card.selected { border-color: #1a2980; background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%); color: white; }
.option-card.selected .option-label,
.option-card.selected .option-desc { color: rgba(255, 255, 255, 0.95); }
.option-icon { font-size: 32px; margin-bottom: 12px; }
.option-label { font-size: 18px; font-weight: 600; color: #333; margin-bottom: 8px; }
.option-desc { font-size: 14px; color: #666; line-height: 1.5; }
.option-check { position: absolute; top: 16px; right: 16px; width: 28px; height: 28px; background: white; border-radius: 50%; display: flex; align-items: center; justify-content: center; color: #1a2980; }
.question-footer { display: flex; justify-content: space-between; }
.result-card { background: white; border-radius: 20px; padding: 60px; text-align: center; box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08); }
.result-icon { margin-bottom: 24px; }
.result-card h2 { font-size: 32px; color: #1a2980; margin-bottom: 40px; font-weight: 600; }
.result-content { text-align: left; }
.career-result { background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%); border-radius: 16px; padding: 32px; color: white; margin-bottom: 32px; }
.career-type { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.career-type .label { font-size: 16px; opacity: 0.9; }
.career-type .value { font-size: 32px; font-weight: 700; }
.dimension-scores { margin-bottom: 32px; }
.dimension-scores h4 { font-size: 18px; color: #333; margin-bottom: 16px; font-weight: 600; }
.score-item { margin-bottom: 16px; }
.dimension-name { display: block; margin-bottom: 8px; color: #666; font-size: 14px; }
.result-description { background: #f8fafc; border-radius: 12px; padding: 20px; margin-bottom: 32px; border-left: 4px solid #1a2980; }
.result-meta-tags { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0 0; justify-content: flex-end; }
.track-disclaimer { margin: 16px 0 0; text-align: left; line-height: 1.55; }
.track-disclaimer :deep(.el-alert__content) { font-size: 13px; color: #4a5568; }
.basics-hints { margin-bottom: 24px; }
.basics-hints h4 { font-size: 18px; color: #333; margin-bottom: 12px; font-weight: 600; }
.hint-alert { margin-bottom: 10px; align-items: flex-start; }
.hint-text { line-height: 1.65; font-size: 14px; }
.result-description .desc-body { margin: 0; color: #666; line-height: 1.8; font-size: 15px; white-space: pre-line; }
.proceed-btn { padding: 16px 48px; font-size: 18px; border-radius: 12px; background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%); border: none; }
.slide-fade-enter-active { transition: all 0.3s ease-out; }
.slide-fade-leave-active { transition: all 0.3s cubic-bezier(1, 0.5, 0.8, 1); }
.slide-fade-enter-from { transform: translateX(20px); opacity: 0; }
.slide-fade-leave-to { transform: translateX(-20px); opacity: 0; }
@media (max-width: 768px) { .header-content { flex-direction: column; gap: 16px; } .options-grid { grid-template-columns: 1fr; } .welcome-card { padding: 40px 24px; } .question-card { padding: 24px; } .result-card { padding: 40px 24px; } }
</style>
