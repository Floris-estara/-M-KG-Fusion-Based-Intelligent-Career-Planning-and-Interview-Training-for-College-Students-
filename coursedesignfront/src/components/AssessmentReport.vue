<template>
  <div class="assessment-report">
    <!-- 报告头部 -->
    <header class="report-header">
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
              <Document />
            </el-icon>
            <div>
              <h1 class="logo-text">CogMirror</h1>
              <p class="logo-subtitle">AI测评报告</p>
            </div>
          </div>
        </div>

        <div class="right-actions">
          <el-button @click="shareReport" plain>
            <el-icon><Share /></el-icon>
            分享
          </el-button>
          <el-button @click="downloadPDF" type="primary">
            <el-icon><Download /></el-icon>
            下载PDF
          </el-button>
        </div>
      </div>
    </header>

    <!-- 主要内容 -->
    <main class="report-main" v-loading="loading">
      <div class="report-container" v-if="reportData">
        <el-alert
          v-if="reportData.reportSource === 'fallback_mock' || reportData.reportSource === 'fallback_partial'"
          type="warning"
          show-icon
          :closable="false"
          title="非实时完整 AI 报告"
          description="当前为系统占位或 JSON 解析降级结果，分数与推荐不具备完整测评效力，请恢复 AI 服务后重新测评。"
          style="margin-bottom: 20px"
        />
        <el-alert
          v-for="(vw, vwi) in reportData.validationWarnings || []"
          :key="'vw-' + vwi"
          type="info"
          show-icon
          :closable="false"
          :title="'校验提示'"
          :description="String(vw)"
          style="margin-bottom: 12px"
        />
        <!-- 自然语言解读 -->
        <section class="natural-interpretation">
          <div class="section-header">
            <h2>
              <el-icon><ChatDotRound /></el-icon>
              您的专属解读
            </h2>
          </div>
          <div class="interpretation-content">
            <div class="interpretation-card">
              <p>{{ reportData.natural_interpretation }}</p>
            </div>
          </div>
        </section>

        <section v-if="reportData.evidenceItems && reportData.evidenceItems.length" class="evidence-section">
          <div class="section-header">
            <h2><el-icon><Link /></el-icon> 对话证据摘要</h2>
          </div>
          <ul class="evidence-ul">
            <li v-for="(ev, idx) in reportData.evidenceItems" :key="idx">
              <template v-if="ev && typeof ev === 'object'">
                <strong>第 {{ ev.seq }} 轮附近</strong>
                <span v-if="ev.signal_type"> · {{ ev.signal_type }}</span>
                — {{ ev.excerpt }}
                <span v-if="ev.dimensions && ev.dimensions.length">（{{ ev.dimensions.join('、') }}）</span>
              </template>
            </li>
          </ul>
        </section>

        <!-- 初步画像 vs 深度画像 -->
        <section class="portrait-comparison" v-if="portraitComparison">
          <div class="section-header">
            <h2>
              <el-icon><DataAnalysis /></el-icon>
              初步画像 vs 深度画像
            </h2>
          </div>
          <div class="comparison-grid">
            <div class="comparison-card">
              <h3>初步画像</h3>
              <p><strong>目标职业：</strong>{{ portraitComparison.initial.targetCareer || '-' }}</p>
              <p><strong>技能缺口分：</strong>{{ portraitComparison.initial.skillGapScore ?? '-' }}</p>
              <p><strong>主要短板：</strong>{{ portraitComparison.initial.topGapSkills || '-' }}</p>
            </div>
            <div class="comparison-card deep">
              <h3>深度画像</h3>
              <p><strong>COMET层级：</strong>{{ portraitComparison.deep.cometLevel || '-' }}</p>
              <p><strong>Top职业：</strong>{{ portraitComparison.deep.topCareer || '-' }}</p>
              <p><strong>能力均分：</strong>{{ portraitComparison.deep.avgRadarScore ?? '-' }}</p>
            </div>
            <div class="comparison-card delta">
              <h3>变化解读</h3>
              <p><strong>方向收敛：</strong>{{ portraitComparison.delta.careerAligned ? '是' : '否' }}</p>
              <p><strong>能力提升信号：</strong>{{ portraitComparison.delta.growthSignal }}</p>
              <p><strong>建议：</strong>{{ portraitComparison.delta.suggestion }}</p>
            </div>
          </div>
        </section>

        <!-- 四维评估雷达图 -->
        <section class="dimensions-analysis">
          <div class="section-header">
            <h2>
              <el-icon><DataAnalysis /></el-icon>
              四维评估分析
            </h2>
          </div>
          <div class="dimensions-grid">
            <!-- 性格分析 -->
            <div class="dimension-card personality">
              <div class="card-header">
                <h3>性格特质分析</h3>
                <el-icon><User /></el-icon>
              </div>
              <div class="card-content">
                <div ref="personalityChart" class="chart-container"></div>
                <div class="dimension-summary">
                  <p>{{ reportData.personality?.summary || '正在分析中...' }}</p>
                </div>
              </div>
            </div>

            <!-- 技能评估 -->
            <div class="dimension-card skills">
              <div class="card-header">
                <h3>技能优势评估</h3>
                <el-icon><Trophy /></el-icon>
              </div>
              <div class="card-content">
                <div ref="skillsChart" class="chart-container"></div>
                <div class="dimension-summary">
                  <p>{{ reportData.skills?.summary || '正在分析中...' }}</p>
                </div>
              </div>
            </div>

            <!-- 兴趣分析 -->
            <div class="dimension-card interests">
              <div class="card-header">
                <h3>职业兴趣分布</h3>
                <el-icon><Star /></el-icon>
              </div>
              <div class="card-content">
                <div ref="interestsChart" class="chart-container"></div>
                <div class="dimension-summary">
                  <p>{{ reportData.interests?.summary || '正在分析中...' }}</p>
                </div>
              </div>
            </div>

            <!-- 价值观分析 -->
            <div class="dimension-card values">
              <div class="card-header">
                <h3>职业价值观</h3>
                <el-icon><Heart /></el-icon>
              </div>
              <div class="card-content">
                <div ref="valuesChart" class="chart-container"></div>
                <div class="dimension-summary">
                  <p>{{ reportData.values?.summary || '正在分析中...' }}</p>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 职业推荐 -->
        <section class="career-recommendations">
          <div class="section-header">
            <h2>
              <el-icon><Compass /></el-icon>
              个性化职业推荐
            </h2>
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
                <div class="career-tags">
                  <el-tag
                    v-for="tag in career.tags || []"
                    :key="tag"
                    size="small"
                    class="career-tag"
                  >
                    {{ tag }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 发展建议 -->
        <section class="development-suggestions">
          <div class="section-header">
            <h2>
              <el-icon><Guide /></el-icon>
              个性化发展建议
            </h2>
          </div>
          <div class="suggestions-timeline">
            <el-timeline>
              <el-timeline-item
                v-for="(suggestion, index) in reportData.development_suggestions"
                :key="index"
                :icon="getSuggestionIcon(index)"
                :type="getSuggestionType(index)"
              >
                <div class="suggestion-content">
                  <h4>{{ getSuggestionTitle(index) }}</h4>
                  <p>{{ suggestion }}</p>
                </div>
              </el-timeline-item>
            </el-timeline>
          </div>
        </section>

        <!-- 学习资源推荐 -->
        <section class="learning-resources">
          <div class="section-header">
            <h2>
              <el-icon><Reading /></el-icon>
              推荐学习资源
            </h2>
          </div>
          <div class="resources-grid">
            <div
              v-for="(resource, index) in reportData.learning_resources"
              :key="index"
              class="resource-card"
            >
              <div class="resource-type">
                <el-icon>
                  <component :is="getResourceIcon(resource.resource_type)" />
                </el-icon>
                <span>{{ getResourceTypeName(resource.resource_type) }}</span>
              </div>
              <h3>{{ resource.title }}</h3>
              <p class="resource-provider">{{ resource.provider }}</p>
              <div class="resource-meta">
                <el-tag size="small">{{ resource.difficulty }}</el-tag>
                <el-tag size="small" type="success">{{ resource.cost }}</el-tag>
                <span class="time-commitment">{{ resource.time_commitment }}</span>
              </div>
              <el-button type="primary" size="small" class="resource-btn">
                了解详情
              </el-button>
            </div>
          </div>
        </section>

        <!-- 报告总结 -->
        <section class="report-summary">
          <div class="summary-card">
            <h2>总结</h2>
            <p>{{ reportData.overall_summary }}</p>
            <div class="next-steps">
              <h4>下一步行动</h4>
              <ul>
                <li>完善个人技能提升计划</li>
                <li>了解目标行业的具体要求</li>
                <li>寻找相关实习或项目机会</li>
                <li>建立行业人脉网络</li>
              </ul>
            </div>
          </div>
        </section>
      </div>
    </main>
  </div>
</template>

<script>
import { ref, onMounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import api from '../api/axios'

// 图标组件
import {
  ArrowLeft,
  Document,
  Share,
  Download,
  ChatDotRound,
  DataAnalysis,
  User,
  Trophy,
  Star,
  Heart,
  Compass,
  Guide,
  Reading,
  Monitor,
  UserFilled,
  Link
} from '@element-plus/icons-vue'

export default {
  name: 'AssessmentReport',
  components: {
    ArrowLeft,
    Document,
    Share,
    Download,
    ChatDotRound,
    DataAnalysis,
    User,
    Trophy,
    Star,
    Heart,
    Compass,
    Guide,
    Reading,
    BookOpen,
    Monitor,
    UserFilled,
    Link
  },
  setup() {
    const router = useRouter()
    const route = useRoute()

    // 响应式数据
    const loading = ref(true)
    const reportData = ref(null)
    const portraitComparison = ref(null)
    const personalityChart = ref(null)
    const skillsChart = ref(null)
    const interestsChart = ref(null)
    const valuesChart = ref(null)

    // 获取报告数据
    const fetchReportData = async () => {
      try {
        const reportId = route.query.reportId
        const response = await api.get(`/aiassessment/report`, { params: { report_id: reportId } })

        if (response.data.code === 0 || response.data.code === 200) {
          const raw = response.data.data
          // 字段名适配：后端字段 → 前端字段
          const skillsParsed = raw.skill_score
            ? JSON.parse(typeof raw.skill_score === 'string' ? raw.skill_score : JSON.stringify(raw.skill_score))
            : null
          reportData.value = {
            ...raw,
            natural_interpretation: raw.ai_interpretation || raw.overall_summary || '',
            personality: raw.personality_analysis ? JSON.parse(typeof raw.personality_analysis === 'string' ? raw.personality_analysis : JSON.stringify(raw.personality_analysis)) : null,
            skills: skillsParsed,
            reportSource: skillsParsed && skillsParsed._report_source ? skillsParsed._report_source : '',
            validationWarnings: skillsParsed && Array.isArray(skillsParsed._validation_warnings) ? skillsParsed._validation_warnings : [],
            evidenceItems: skillsParsed && Array.isArray(skillsParsed._evidence_items) ? skillsParsed._evidence_items : [],
            radarRationale: skillsParsed && typeof skillsParsed._radar_rationale === 'object' && skillsParsed._radar_rationale ? skillsParsed._radar_rationale : null,
            interests: raw.interest_score ? JSON.parse(typeof raw.interest_score === 'string' ? raw.interest_score : JSON.stringify(raw.interest_score)) : null,
            overall_summary: raw.ai_interpretation || '',
            career_recommendations: raw.career_recommendation ? raw.career_recommendation.split('\n').filter(Boolean).map(line => {
              const match = line.match(/^(.+?)（匹配度(.+?)）：(.+)$/)
              return match ? { 职业: match[1], 匹配度: match[2], 理由: match[3] } : { 职业: line, 匹配度: '', 理由: '' }
            }) : [],
            development_suggestions: raw.values_summary ? [raw.values_summary] : []
          }
          await nextTick()
          initCharts()
        } else {
          ElMessage.error(response.data.msg || '获取报告失败')
        }
      } catch (error) {
        ElMessage.error('获取报告失败')
        console.error(error)
      } finally {
        loading.value = false
      }
    }

    // 初始化图表
    const initCharts = () => {
      initPersonalityChart()
      initSkillsChart()
      initInterestsChart()
      initValuesChart()
    }

    // 性格雷达图
    const initPersonalityChart = () => {
      if (!personalityChart.value || !reportData.value.personality) return
      const chart = echarts.init(personalityChart.value)
      const data = reportData.value.personality
      const keys = Object.keys(data).filter(
        k => k !== 'summary' && k !== 'per_dimension_rationale' && typeof data[k] === 'number'
      )
      const option = {
        radar: {
          indicator: keys.map(k => ({ name: k, max: 100 })),
          axisName: { color: '#666' }
        },
        series: [{
          type: 'radar',
          data: [{
            value: keys.map(k => data[k] || 0),
            name: '性格特质',
            areaStyle: { color: 'rgba(26, 41, 128, 0.2)' },
            lineStyle: { color: '#1a2980' }
          }]
        }]
      }
      chart.setOption(option)
    }

    // 技能条形图
    const initSkillsChart = () => {
      if (!skillsChart.value || !reportData.value.skills) return
      const chart = echarts.init(skillsChart.value)
      const data = reportData.value.skills
      const skills = []
      const values = []
      Object.keys(data).forEach(key => {
        if (key === 'summary' || key.startsWith('_')) return
        if (typeof data[key] === 'number') {
          skills.push(key)
          values.push(data[key])
        }
      })
      const option = {
        tooltip: {},
        xAxis: { type: 'category', data: skills, axisLabel: { rotate: 30, fontSize: 11 } },
        yAxis: { type: 'value', max: 100 },
        series: [{
          data: values,
          type: 'bar',
          itemStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#26d0ce' },
              { offset: 1, color: '#1a2980' }
            ])
          }
        }]
      }
      chart.setOption(option)
    }

    // 兴趣饼图
    const initInterestsChart = () => {
      if (!interestsChart.value || !reportData.value.interests) return
      const chart = echarts.init(interestsChart.value)
      const data = reportData.value.interests
      const interestData = Object.keys(data)
        .filter(key => key !== 'summary' && typeof data[key] === 'number')
        .map(key => ({ name: key, value: data[key] }))
      const option = {
        tooltip: { trigger: 'item' },
        series: [{
          type: 'pie',
          radius: ['40%', '70%'],
          data: interestData,
          emphasis: {
            itemStyle: {
              shadowBlur: 10,
              shadowOffsetX: 0,
              shadowColor: 'rgba(0, 0, 0, 0.5)'
            }
          }
        }]
      }
      chart.setOption(option)
    }
              shadowColor: 'rgba(0, 0, 0, 0.5)'
            }
          }
        }]
      }

      chart.setOption(option)
    }

    // 价值观雷达图
    const initValuesChart = () => {
      if (!valuesChart.value || !reportData.value.values) return

      const chart = echarts.init(valuesChart.value)
      const data = reportData.value.values

      const option = {
        radar: {
          indicator: [
            { name: '成就感', max: 100 },
            { name: '自主性', max: 100 },
            { name: '安全感', max: 100 },
            { name: '人际关系', max: 100 },
            { name: '工作生活平衡', max: 100 }
          ]
        },
        series: [{
          type: 'radar',
          data: [{
            value: [
              data.成就感 || 0,
              data.自主性 || 0,
              data.安全感 || 0,
              data.人际关系 || 0,
              data.工作生活平衡 || 0
            ],
            name: '职业价值观',
            areaStyle: {
              color: 'rgba(255, 107, 107, 0.2)'
            },
            lineStyle: {
              color: '#ff6b6b'
            }
          }]
        }]
      }

      chart.setOption(option)
    }

    // 工具方法
    const getSuggestionIcon = (index) => {
      const icons = ['Guide', 'Trophy', 'Star']
      return icons[index % icons.length]
    }

    const getSuggestionType = (index) => {
      const types = ['primary', 'success', 'warning']
      return types[index % types.length]
    }

    const getSuggestionTitle = (index) => {
      const titles = ['短期建议（3个月）', '中期计划（1年）', '长期规划（3年）']
      return titles[index % titles.length]
    }

    const getResourceIcon = (type) => {
      const iconMap = {
        'course': 'Reading',
        'book': 'Document',
        'project': 'Monitor',
        'mentorship': 'UserFilled',
        'online': 'Link'
      }
      return iconMap[type] || 'Document'
    }

    const getResourceTypeName = (type) => {
      const nameMap = {
        'course': '课程',
        'book': '书籍',
        'project': '项目',
        'mentorship': '导师',
        'online': '在线资源'
      }
      return nameMap[type] || '资源'
    }

    // 事件处理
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
      personalityChart,
      skillsChart,
      interestsChart,
      valuesChart,
      goBack,
      shareReport,
      downloadPDF,
      getSuggestionIcon,
      getSuggestionType,
      getSuggestionTitle,
      getResourceIcon,
      getResourceTypeName
    }
  }
}
</script>

<style scoped>
/* 保持主题配色 */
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

/* 通用区块样式 */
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

/* 自然语言解读 */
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

/* 四维分析网格 */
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

.chart-container {
  height: 250px;
  margin-bottom: 1rem;
}

.dimension-summary p {
  color: #666;
  line-height: 1.6;
  margin: 0;
}

/* 职业推荐 */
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
  margin-bottom: 1rem;
}

.career-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.career-tag {
  background: #f0f0f0;
  color: #666;
}

/* 发展建议时间线 */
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

/* 学习资源 */
.resources-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 2rem;
}

.resource-card {
  border: 1px solid #e0e0e0;
  border-radius: 1rem;
  padding: 1.5rem;
  transition: all 0.3s ease;
}

.evidence-section {
  margin: 1.5rem 0;
  padding: 1.25rem;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}
.evidence-ul {
  margin: 0.5rem 0 0;
  padding-left: 1.25rem;
  line-height: 1.7;
  color: #334155;
}

.resource-card:hover {
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.resource-type {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  color: #1a2980;
  font-weight: bold;
  margin-bottom: 1rem;
}

.resource-card h3 {
  margin: 0 0 0.5rem 0;
  color: #333;
}

.resource-provider {
  color: #666;
  font-size: 0.875rem;
  margin: 0 0 1rem 0;
}

.resource-meta {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 1rem;
}

.time-commitment {
  color: #666;
  font-size: 0.875rem;
}

.resource-btn {
  width: 100%;
}

/* 报告总结 */
.summary-card {
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
  border: 2px solid #1a2980;
  border-radius: 1rem;
  padding: 2rem;
}

.summary-card h2 {
  color: #1a2980;
  margin: 0 0 1rem 0;
}

.summary-card p {
  color: #666;
  line-height: 1.8;
  margin: 0 0 2rem 0;
}

.next-steps h4 {
  color: #1a2980;
  margin: 0 0 1rem 0;
}

.next-steps ul {
  list-style: none;
  padding: 0;
  margin: 0;
}

.next-steps li {
  position: relative;
  padding-left: 1.5rem;
  margin-bottom: 0.5rem;
  color: #666;
}

.next-steps li::before {
  content: '✓';
  position: absolute;
  left: 0;
  color: #1a2980;
  font-weight: bold;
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

  .resources-grid {
    grid-template-columns: 1fr;
  }
}
</style>