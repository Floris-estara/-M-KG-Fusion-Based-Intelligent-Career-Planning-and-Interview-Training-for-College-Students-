<template>
  <div class="assessment-report">
    <!-- 报告头部 -->
    <header class="report-header">
      <div class="header-content">
        <div class="left-section">
          <el-button icon="ArrowLeft" circle @click="goBack">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <div class="logo-section">
          <div>
            <h1 class="logo-text">CogMirror</h1>
            <p class="logo-subtitle">AI测评报告</p>
          </div>
        </div>
        </div>

        <div class="right-actions">
          <el-button @click="shareReport" plain>
            分享
          </el-button>
          <el-button @click="downloadPDF" type="primary">
            下载PDF
          </el-button>
        </div>
      </div>
    </header>

    <!-- 主要内容 -->
    <main class="report-main" v-loading="loading">
      <div class="report-container" v-if="reportData">
        <!-- 自然语言解读 -->
        <section class="natural-interpretation">
          <div class="section-header">
            <h2>🎯 您的专属解读</h2>
          </div>
          <div class="interpretation-content">
            <div class="interpretation-card">
              <p>{{ reportData.natural_interpretation }}</p>
            </div>
          </div>
        </section>

        <!-- 四维评估 -->
        <section class="dimensions-analysis">
          <div class="section-header">
            <h2>📊 四维评估分析</h2>
          </div>
          <div class="dimensions-grid">
            <!-- 性格分析 -->
            <div class="dimension-card">
              <div class="card-header">
                <h3>🧠 性格特质分析</h3>
              </div>
              <div class="card-content">
                <div class="dimension-summary">
                  <p>{{ reportData.personality?.summary || '正在分析中...' }}</p>
                  <div class="scores-grid">
                    <div class="score-item" v-for="(value, key) in reportData.personality" :key="key">
                      <span class="score-label">{{ key }}:</span>
                      <span class="score-value">{{ value }}%</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 技能评估 -->
            <div class="dimension-card">
              <div class="card-header">
                <h3>🏆 技能优势评估</h3>
              </div>
              <div class="card-content">
                <div class="dimension-summary">
                  <p>{{ reportData.skills?.summary || '正在分析中...' }}</p>
                  <div class="scores-grid">
                    <div class="score-item" v-for="(value, key) in reportData.skills" :key="key">
                      <span class="score-label">{{ key }}:</span>
                      <span class="score-value">{{ value }}%</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 兴趣分析 -->
            <div class="dimension-card">
              <div class="card-header">
                <h3>⭐ 职业兴趣分布</h3>
              </div>
              <div class="card-content">
                <div class="dimension-summary">
                  <p>{{ reportData.interests?.summary || '正在分析中...' }}</p>
                  <div class="scores-grid">
                    <div class="score-item" v-for="(value, key) in reportData.interests" :key="key">
                      <span class="score-label">{{ key }}:</span>
                      <span class="score-value">{{ value }}%</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 价值观分析 -->
            <div class="dimension-card">
              <div class="card-header">
                <h3>❤️ 职业价值观</h3>
              </div>
              <div class="card-content">
                <div class="dimension-summary">
                  <p>{{ reportData.values?.summary || '正在分析中...' }}</p>
                  <div class="scores-grid">
                    <div class="score-item" v-for="(value, key) in reportData.values" :key="key">
                      <span class="score-label">{{ key }}:</span>
                      <span class="score-value">{{ value }}%</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 职业推荐 -->
        <section class="career-recommendations">
          <div class="section-header">
            <h2>🧭 个性化职业推荐</h2>
          </div>
          <div class="careers-grid">
            <div
              v-for="(career, index) in reportData.career_recommendations"
              :key="index"
              class="career-card"
              :class="{ 'top-recommendation': index < 3 }"
            >
              <div class="career-rank" v-if="index < 3">
                <span class="rank-number">{{ index + 1 }}</span>
              </div>
              <div class="career-content">
                <h3>{{ career.职业 }}</h3>
                <div class="match-score">
                  <span class="score-label">匹配度</span>
                  <el-progress
                    :percentage="parseInt(career.匹配度?.replace('%', '') || '0')"
                    :stroke-width="8"
                    :show-text="true"
                    color="#1a2980"
                  />
                </div>
                <p class="career-reason">{{ career.理由 }}</p>
              </div>
            </div>
          </div>
        </section>

        <!-- 发展建议 -->
        <section class="development-suggestions">
          <div class="section-header">
            <h2>🚀 个性化发展建议</h2>
          </div>
          <div class="suggestions-timeline">
            <el-timeline>
              <el-timeline-item
                v-for="(suggestion, index) in reportData.development_suggestions"
                :key="index"
              >
                <div class="suggestion-content">
                  <h4>{{ getSuggestionTitle(index) }}</h4>
                  <p>{{ suggestion }}</p>
                </div>
              </el-timeline-item>
            </el-timeline>
          </div>
        </section>
      </div>
    </main>
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api/axios'

import {
  ArrowLeft,
  Document,
  Share,
  Download
} from '@element-plus/icons-vue'

export default {
  name: 'SimpleAssessmentReport',
  components: {
    ArrowLeft,
    Document,
    Share,
    Download
  },
  setup() {
    const router = useRouter()
    const route = useRoute()

    const loading = ref(true)
    const reportData = ref(null)

    const fetchReportData = async () => {
      try {
        const reportId = route.query.reportId
        const username = localStorage.getItem('username')
        if (reportId && reportId !== 'demo') {
          const resp = await fetch('http://127.0.0.1:8080/aiassessment/report?report_id=' + reportId)
          const json = await resp.json()
          if (json.code === 0 && json.data) { reportData.value = transformReport(json.data); return }
        }
        if (username) {
          const resp = await fetch('http://127.0.0.1:8080/aiassessment/latestReport?username=' + encodeURIComponent(username))
          const json = await resp.json()
          if (json.code === 0 && json.data) { reportData.value = transformReport(json.data); return }
        }
        reportData.value = getMockReportData()
      } catch (error) {
        ElMessage.error('获取报告失败，显示示例数据')
        // 尝试读取本地Node.js报告
        const local = localStorage.getItem('nodeReport')
        if (local) {
          try {
            const r = JSON.parse(local)
            reportData.value = {
              natural_interpretation: r.summary || '暂无解读',
              personality: { summary: r.traits?.join('、') || '' },
              skills: {},
              interests: {},
              values: { summary: '' },
              career_recommendations: (r.careers || []).map(c => ({ 职业: c['职业'] || c.career, 匹配度: (c['匹配度'] || '70') + '%', 理由: '' })),
              development_suggestions: r.suggestions || []
            }
            return
          } catch(e) {}
        }
        reportData.value = getMockReportData()
      } finally {
        loading.value = false
      }
    }

    const transformReport = (r) => {
      let personality = {}; let skills = {}; let interests = {}; let careers = []
      try { personality = JSON.parse(r.personality_score || '{}') } catch(e) {}
      try { skills = JSON.parse(r.skill_score || '{}') } catch(e) {}
      try { interests = JSON.parse(r.interest_score || '{}') } catch(e) {}
      if (r.career_recommendation) {
        const lines = r.career_recommendation.split('\n').filter(l => l.trim())
        careers = lines.map(line => {
          const m = line.match(/^(.+?)[((]匹配度(.+?)[))][:：](.*)$/)
          if (m) return { '职业': m[1].trim(), '匹配度': m[2].replace('%','') + '%', '理由': m[3] }
          return { '职业': line.substring(0,20), '匹配度': '70%', '理由': '' }
        }).filter(c => c['职业'])
      }
      const suggestions = []
      if (r.values_summary) suggestions.push(r.values_summary)
      if (r.ai_interpretation && r.ai_interpretation !== r.values_summary) suggestions.push(r.ai_interpretation.substring(0, 200))
      return {
        natural_interpretation: r.ai_interpretation || r.values_summary || '暂无解读',
        personality: Object.assign({}, personality, { summary: r.values_summary || '' }),
        skills: Object.assign({}, skills),
        interests: Object.assign({}, interests),
        values: { summary: r.values_summary || '' },
        career_recommendations: careers.length > 0 ? careers : getMockReportData().career_recommendations,
        development_suggestions: suggestions.length > 0 ? suggestions : getMockReportData().development_suggestions
      }
    }

    const getMockReportData = () => {
      return {
        natural_interpretation: "您是一个富有创新精神的专业人士，具备很强的学习能力和分析能力。基于测评结果，您展现了出色的逻辑思维和问题解决能力。建议您继续发挥技术优势，同时加强沟通协作能力的培养，这将为您的职业发展带来更多机会。",
        personality: {
          "开放性": 85,
          "尽责性": 78,
          "外向性": 65,
          "宜人性": 72,
          "神经质": 30,
          "summary": "具备创新思维和责任心，性格温和而富有创造力"
        },
        skills: {
          "逻辑分析": 82,
          "学习能力": 85,
          "沟通表达": 70,
          "summary": "逻辑分析和学习能力突出，具备良好的问题解决潜力"
        },
        interests: {
          "研究型": 85,
          "企业型": 75,
          "社会型": 65,
          "summary": "倾向于研究型和企业型职业，适合技术+管理的发展路径"
        },
        values: {
          "成就感": 90,
          "工作生活平衡": 80,
          "summary": "重视专业成长与技术深度，注重工作生活平衡"
        },
        career_recommendations: [
          {
            "职业": "数据分析师",
            "匹配度": "85%",
            "理由": "匹配您的分析能力和对数据的兴趣"
          },
          {
            "职业": "产品经理",
            "匹配度": "80%",
            "理由": "适合您的问题解决和跨团队协作潜力"
          },
          {
            "职业": "技术顾问",
            "匹配度": "75%",
            "理由": "结合您的专业知识和沟通能力"
          }
        ],
        development_suggestions: [
          "深入学习数据分析工具（Python/SQL）",
          "参与一个完整的项目实战",
          "建立个人专业品牌，输出技术文章",
          "参加行业会议和交流活动"
        ]
      }
    }

    const getSuggestionTitle = (index) => {
      const titles = ['短期建议（3个月）', '中期计划（1年）', '长期规划（3年）']
      return titles[index % titles.length]
    }

    const goBack = () => {
      router.back()
    }

    const shareReport = () => {
      const url = window.location.href
      if (navigator.share) {
        navigator.share({
          title: '我的AI测评报告',
          url: url
        })
      } else {
        navigator.clipboard.writeText(url)
        ElMessage.success('链接已复制到剪贴板')
      }
    }

    const downloadPDF = () => {
      ElMessage.info('PDF下载功能开发中...')
    }

    onMounted(() => {
      fetchReportData()
    })

    return {
      loading,
      reportData,
      goBack,
      shareReport,
      downloadPDF,
      getSuggestionTitle
    }
  }
}
</script>

<style scoped>
/* 保持原有样式 */
.assessment-report {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.report-header {
  background: white;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  padding: 1rem;
  position: sticky;
  top: 0;
  z-index: 10;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  max-width: 1200px;
  margin: 0 auto;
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

.right-actions {
  display: flex;
  gap: 1rem;
}

.report-main {
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem;
}

.report-container {
  display: flex;
  flex-direction: column;
  gap: 3rem;
}

section {
  background: white;
  border-radius: 1rem;
  padding: 2rem;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
}

.section-header {
  margin-bottom: 2rem;
}

.section-header h2 {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin: 0;
  color: #1a2980;
  font-size: 1.5rem;
}

.natural-interpretation {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
}

.interpretation-card {
  background: rgba(255, 255, 255, 0.1);
  border-radius: 1rem;
  padding: 2rem;
  backdrop-filter: blur(10px);
}

.interpretation-card p {
  font-size: 1.125rem;
  line-height: 1.8;
  margin: 0;
}

.dimensions-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 2rem;
}

.dimension-card {
  border: 2px solid #f0f0f0;
  border-radius: 1rem;
  overflow: hidden;
  transition: all 0.3s ease;
}

.dimension-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
}

.card-header {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 1rem;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header h3 {
  margin: 0;
  font-size: 1.125rem;
}

.card-content {
  padding: 1.5rem;
}

.dimension-summary p {
  color: #666;
  line-height: 1.6;
  margin-bottom: 1rem;
}

.scores-grid {
  display: grid;
  gap: 0.5rem;
}

.score-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.5rem;
  background: #f8f9fa;
  border-radius: 0.5rem;
}

.score-label {
  font-weight: 500;
  color: #333;
}

.score-value {
  font-weight: bold;
  color: #1a2980;
}

.careers-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 2rem;
}

.career-card {
  position: relative;
  border: 2px solid #e0e0e0;
  border-radius: 1rem;
  padding: 1.5rem;
  transition: all 0.3s ease;
}

.career-card:hover {
  border-color: #1a2980;
  transform: translateY(-3px);
}

.top-recommendation {
  border-color: #1a2980;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
}

.career-rank {
  position: absolute;
  top: -1rem;
  left: 1rem;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  width: 2rem;
  height: 2rem;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
}

.career-content h3 {
  margin: 0 0 1rem 0;
  color: #1a2980;
  font-size: 1.25rem;
}

.match-score {
  margin-bottom: 1rem;
}

.score-label {
  font-size: 0.875rem;
  color: #666;
  margin-right: 0.5rem;
}

.career-reason {
  color: #666;
  line-height: 1.6;
  margin: 0;
}

.suggestions-timeline {
  max-width: 800px;
  margin: 0 auto;
}

.suggestion-content h4 {
  color: #1a2980;
  margin: 0 0 0.5rem 0;
}

.suggestion-content p {
  color: #666;
  line-height: 1.6;
  margin: 0;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .report-main {
    padding: 1rem;
  }

  section {
    padding: 1.5rem;
  }

  .dimensions-grid {
    grid-template-columns: 1fr;
  }

  .careers-grid {
    grid-template-columns: 1fr;
  }
}
</style>