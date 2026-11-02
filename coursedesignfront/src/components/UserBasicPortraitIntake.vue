<template>
  <div class="page">
    <section class="hero">
      <div>
        <p class="eyebrow">Graph-RAG Portrait</p>
        <h1>初步画像（知识图谱版）</h1>
        <p class="desc">
          让结论可追溯：目标岗位、城市热度、专业路径、技能缺口，都有对应图谱证据。
        </p>
      </div>
      <el-tag :type="isFallback ? 'warning' : 'success'" size="large" effect="dark">
        {{ isFallback ? '降级证据模式' : '实时知识图谱模式' }}
      </el-tag>
    </section>

    <el-card class="panel" shadow="never">
      <template #header>
        <div class="panel-title">输入画像条件</div>
      </template>

      <el-form :model="form" label-width="92px" class="form-grid">
        <el-form-item label="目标职业">
          <el-input v-model="form.targetCareer" placeholder="如：前端开发工程师" />
        </el-form-item>

        <el-form-item label="目标城市">
          <el-input v-model="form.targetCity" placeholder="如：深圳" />
        </el-form-item>

        <el-form-item label="专业">
          <el-input v-model="form.major" placeholder="如：计算机科学与技术" />
        </el-form-item>

        <el-form-item label="学历">
          <el-select v-model="form.education" style="width: 100%">
            <el-option label="大专" value="大专" />
            <el-option label="本科" value="本科" />
            <el-option label="硕士" value="硕士" />
            <el-option label="博士" value="博士" />
          </el-select>
        </el-form-item>

        <el-form-item label="每周投入">
          <el-input-number v-model="form.weeklyHours" :min="2" :max="60" :step="2" />
        </el-form-item>

        <el-form-item label="已有技能">
          <el-select
            v-model="form.userSkills"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="输入后回车"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="简历PDF" class="span-2">
          <div class="resume-box">
            <el-upload
              :auto-upload="false"
              :show-file-list="true"
              :limit="1"
              accept=".pdf,application/pdf"
              :on-change="onResumeChange"
              :on-remove="onResumeRemove"
            >
              <el-button>选择简历PDF</el-button>
            </el-upload>
            <span class="resume-tip">支持上传PDF简历；将与手填信息融合后构建更精准初步画像</span>
          </div>
        </el-form-item>
      </el-form>

      <div class="actions">
        <el-button type="primary" :loading="loadingInit" @click="generatePortrait">生成初步画像</el-button>
        <el-button type="primary" plain :loading="loadingResumeInit" :disabled="!resumeFile" @click="generatePortraitByResume">
          PDF+信息联合建像
        </el-button>
        <el-button :loading="loadingEvidence" @click="refreshEvidence">刷新图谱证据</el-button>
        <el-button type="success" :loading="loadingReport" :disabled="!initialPortrait" @click="generateReport">
          生成带依据报告
        </el-button>
        <el-button type="warning" :loading="loadingFusion" :disabled="!initialPortrait" @click="fuseFinalPortrait">
          融合初步+深度画像
        </el-button>
        <el-button
          type="info"
          plain
          :disabled="!(form.targetCareer || initialPortrait?.basicInfo?.targetCareer)"
          @click="openCareerPortraitPage"
        >
          打开职业画像页
        </el-button>
      </div>
    </el-card>

    <template v-if="initialPortrait">
      <section class="kpi-grid">
        <el-card shadow="never" class="kpi kpi-danger">
          <div class="kpi-label">技能缺口分</div>
          <div class="kpi-value">{{ evidence?.skillGapScore ?? '-' }}</div>
          <div class="kpi-sub">{{ evidence?.skillGapLevel || '未评估' }}</div>
        </el-card>
        <el-card shadow="never" class="kpi kpi-violet">
          <div class="kpi-label">完整度评分</div>
          <div class="kpi-value">{{ abilityScores?.completenessScore ?? '-' }}</div>
          <div class="kpi-sub">{{ abilityScores?.levels?.completeness || '未评估' }}</div>
        </el-card>
        <el-card shadow="never" class="kpi kpi-amber">
          <div class="kpi-label">竞争力评分</div>
          <div class="kpi-value">{{ abilityScores?.competitivenessScore ?? '-' }}</div>
          <div class="kpi-sub">{{ abilityScores?.levels?.competitiveness || '未评估' }}</div>
        </el-card>
        <el-card shadow="never" class="kpi kpi-primary">
          <div class="kpi-label">职业技能命中</div>
          <div class="kpi-value">{{ (evidence?.targetCareerSkills || []).length }}</div>
          <div class="kpi-sub">Career / Job 链路</div>
        </el-card>
        <el-card shadow="never" class="kpi kpi-success">
          <div class="kpi-label">城市热度命中</div>
          <div class="kpi-value">{{ (evidence?.cityHotSkills || []).length }}</div>
          <div class="kpi-sub">City / Job 链路</div>
        </el-card>
      </section>

      <section class="two-col">
        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-title">就业能力双评分说明</div>
          </template>
          <h3>完整度（Completeness）</h3>
          <p>{{ abilityScores?.explanation?.completeness || '根据基础信息、技能、证书、实习与项目证据进行综合评估。' }}</p>
          <h3>竞争力（Competitiveness）</h3>
          <p>{{ abilityScores?.explanation?.competitiveness || '根据目标岗位核心技能覆盖、城市热度对齐与软实力信号进行综合评估。' }}</p>
          <div class="tags">
            <el-tag class="mr" type="info">硬技能数 {{ abilityScores?.evidenceSummary?.hardSkillCount || 0 }}</el-tag>
            <el-tag class="mr" type="warning">证书数 {{ abilityScores?.evidenceSummary?.certificateCount || 0 }}</el-tag>
            <el-tag class="mr" type="success">核心技能命中 {{ abilityScores?.evidenceSummary?.matchedRequiredSkills?.length || 0 }}/{{ abilityScores?.evidenceSummary?.requiredSkillCount || 0 }}</el-tag>
            <el-tag class="mr" type="danger">主要缺口 {{ (abilityScores?.evidenceSummary?.primaryGaps || []).join('、') || '暂无' }}</el-tag>
          </div>

          <h3 style="margin-top:14px">学生就业能力画像（维度明细，可解释）</h3>
          <el-table :data="employmentAbilityRows" size="small" border>
            <el-table-column prop="name" label="维度" width="120" />
            <el-table-column prop="score" label="得分" width="90" align="center" />
            <el-table-column prop="evidence" label="数据依据（来自图谱/简历/关键词命中）" min-width="220" show-overflow-tooltip />
          </el-table>

          <h3 style="margin-top:14px">四维人岗匹配评分（加权）</h3>
          <el-table
            :data="[
              { name: '基础要求', score: abilityScores?.dimensionScores?.basicRequirementScore, weight: abilityScores?.dimensionWeights?.basicRequirement },
              { name: '职业技能', score: abilityScores?.dimensionScores?.occupationalSkillScore, weight: abilityScores?.dimensionWeights?.occupationalSkill },
              { name: '职业素养', score: abilityScores?.dimensionScores?.professionalQualityScore, weight: abilityScores?.dimensionWeights?.professionalQuality },
              { name: '发展潜力', score: abilityScores?.dimensionScores?.developmentPotentialScore, weight: abilityScores?.dimensionWeights?.developmentPotential }
            ]"
            size="small"
            border
          >
            <el-table-column prop="name" label="维度" width="110" />
            <el-table-column prop="score" label="得分" width="90" />
            <el-table-column label="权重" width="90">
              <template #default="{ row }">{{ Math.round(Number(row.weight || 0) * 100) }}%</template>
            </el-table-column>
          </el-table>
          <div class="tags" style="margin-top:8px">
            <el-tag class="mr" type="primary">四维综合分 {{ abilityScores?.dimensionScores?.weightedOverallScore ?? '-' }}</el-tag>
            <el-tag class="mr" :type="abilityScores?.qualityFlags?.skillMatchAccuracyPass ? 'success' : 'danger'">
              关键技能匹配准确率 {{ abilityScores?.accuracyMetrics?.keySkillMatchAccuracy ?? '-' }} / 目标≥{{ abilityScores?.qualityTargets?.skillMatchAccuracyTarget ?? 80 }}
            </el-tag>
            <el-tag class="mr" :type="abilityScores?.qualityFlags?.portraitKeyInfoAccuracyPass ? 'success' : 'danger'">
              画像关键信息准确率 {{ abilityScores?.accuracyMetrics?.portraitKeyInfoAccuracy ?? '-' }} / 目标≥{{ abilityScores?.qualityTargets?.portraitKeyInfoAccuracyTarget ?? 90 }}
            </el-tag>
          </div>
        </el-card>

        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-title">画像结论</div>
          </template>
          <h3>为什么推荐这条路径</h3>
          <p>{{ summary.recommendationReason }}</p>
          <h3>主要短板</h3>
          <p>{{ summary.gapInsight }}</p>
          <h3>专业适配判断</h3>
          <p>{{ summary.majorInsight }}</p>
        </el-card>

        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-title">图谱解释链路</div>
          </template>
          <el-timeline>
            <el-timeline-item v-for="(item, idx) in summary.evidenceNarrative" :key="idx">
              {{ item }}
            </el-timeline-item>
          </el-timeline>
          <el-alert
            v-if="isFallback"
            title="当前展示为降级证据，不是实时图谱结果"
            type="warning"
            :closable="false"
            show-icon
          />
        </el-card>
      </section>

      <section class="two-col">
        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-title">命中证据卡片</div>
          </template>
          <div class="evidence-list">
            <div v-for="(card, idx) in summary.evidenceCards" :key="idx" class="evidence-item">
              <div class="evidence-head">
                <strong>{{ card.title }}</strong>
                <el-tag size="small">{{ card.metric }}</el-tag>
              </div>
              <div class="path">{{ card.relationPath }}</div>
              <p>{{ card.detail }}</p>
            </div>
          </div>
        </el-card>

        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-title">缺口与市场重点</div>
          </template>
          <div class="block-title">优先补齐技能</div>
          <div class="tags">
            <el-tag v-for="s in evidence?.gapSkills || []" :key="s.skill" type="danger" class="mr">
              {{ s.skill }} · {{ s.requiredWeight }}
            </el-tag>
          </div>

          <div class="block-title">同城热门技能</div>
          <div class="tags">
            <el-tag v-for="s in evidence?.cityHotSkills || []" :key="s.name" type="success" class="mr">
              {{ s.name }} · 热度{{ s.demandCount }}
            </el-tag>
          </div>

          <div class="block-title">目标职业核心技能</div>
          <div class="tags">
            <el-tag v-for="s in evidence?.targetCareerSkills || []" :key="s.name" type="primary" class="mr">
              {{ s.name }} · {{ s.weight }}
            </el-tag>
          </div>
        </el-card>
      </section>

      <section class="two-col">
        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-title">专业适配岗位路径</div>
          </template>
          <el-table :data="evidence?.majorAdaptationPath || []" size="small">
            <el-table-column prop="job" label="岗位" />
            <el-table-column prop="skillCoverage" label="覆盖技能数" width="110" />
            <el-table-column prop="avgSkillWeight" label="平均权重" width="110" />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openCareerFromGraphJob(row.job)">职业资源</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="never" class="panel">
          <template #header>
            <div class="panel-title">三个月行动计划</div>
          </template>
          <el-timeline>
            <el-timeline-item
              v-for="(m, idx) in initialPortrait.actionPlan3Months || []"
              :key="idx"
              :timestamp="m.month"
            >
              <strong>{{ m.goal }}</strong>
              <ul>
                <li v-for="(act, i) in m.actions || []" :key="i">{{ act }}</li>
              </ul>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </section>

      <el-card v-if="report" shadow="never" class="panel">
        <template #header>
          <div class="panel-title">带依据画像报告</div>
        </template>
        <template v-if="typeof report === 'object'">
          <h3>画像结论</h3>
          <p>{{ report.portraitConclusion || report.conclusion || '暂无结论' }}</p>

          <h3>风险项</h3>
          <div class="tags">
            <el-tag v-for="(r, i) in (report.riskItems || report.risks || [])" :key="i" type="danger" class="mr">
              {{ r }}
            </el-tag>
          </div>

          <h3>证据来源</h3>
          <ul>
            <li v-for="(x, i) in (report.evidenceSources || [])" :key="i">{{ x.path }} - {{ x.detail }}</li>
          </ul>
        </template>
        <pre class="json">{{ stringify(report) }}</pre>
      </el-card>

      <el-card v-if="fusedPortrait" shadow="never" class="panel final-panel">
        <template #header>
          <div class="panel-title">最终融合画像（初步画像 + AI深度测评）</div>
        </template>
        <h3>最终结论</h3>
        <p>{{ fusedPortrait.finalConclusion || '暂无' }}</p>
        <h3>核心优势</h3>
        <div class="tags">
          <el-tag v-for="(x, i) in (fusedPortrait.coreStrengths || [])" :key="'s'+i" type="success" class="mr">{{ x }}</el-tag>
        </div>
        <h3>关键差距</h3>
        <div class="tags">
          <el-tag v-for="(x, i) in (fusedPortrait.keyGaps || [])" :key="'g'+i" type="danger" class="mr">{{ x }}</el-tag>
        </div>
        <h3>岗位推荐</h3>
        <el-table :data="fusedPortrait.jobRecommendations || []" size="small">
          <el-table-column prop="job" label="岗位" width="180" />
          <el-table-column prop="reason" label="推荐理由" />
          <el-table-column prop="matchScore" label="匹配度" width="100" />
        </el-table>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { suggestTargetCareerFromCareerTrack } from '../data/quickAssessmentQuestions.js'

const router = useRouter()
const CLIENT_CAREER_PREFETCH_KEY = 'clientCareerPrefetch'

async function openCareerFromGraphJob(jobName) {
  const name = (jobName || '').trim()
  if (!name) return
  try {
    const { data } = await axios.get('http://127.0.0.1:8080/careerlistbyname', { params: { name } })
    if (data.code !== 0 || !Array.isArray(data.data) || !data.data.length) {
      ElMessage.warning('职业库中暂无与该岗位名称匹配的记录，已打开职业资源库供手动搜索')
      router.push({ path: '/clientcareer', query: { q: name } })
      return
    }
    const list = data.data
    const careerId = list[0].id
    const careerName = list[0].career_name || name
    sessionStorage.setItem(CLIENT_CAREER_PREFETCH_KEY, JSON.stringify({ careerId, list }))
    router.push({ path: '/clientcareer', query: { careerId: String(careerId), careerName } })
  } catch (e) {
    console.warn(e)
    ElMessage.error('跳转失败，请检查后端是否可用')
  }
}

const API = import.meta.env.VITE_NODE_API_URL || 'http://127.0.0.1:3000'
const SPRING_BASE = import.meta.env.VITE_API_BASE_URL || 'http://127.0.0.1:8080'
/** Node 画像链路含 Neo4j/MySQL/Spring，适当放宽；避免无限等待 */
const NODE_PORTRAIT_TIMEOUT_MS = 120000

const isAxiosTimeout = (e) =>
  e?.code === 'ECONNABORTED' || /timeout/i.test(String(e?.message || ''))
const quick = (() => {
  try {
    return JSON.parse(localStorage.getItem('quickAssessmentResult') || '{}')
  } catch {
    return {}
  }
})()

const quickTarget =
  (quick?.targetCareer && String(quick.targetCareer).trim()) ||
  suggestTargetCareerFromCareerTrack(quick?.careerType || quick?.quickCareerType)

const form = ref({
  userId: Number(localStorage.getItem('userId') || localStorage.getItem('user_id') || 0),
  quickCareerType: quick?.careerType || quick?.quickCareerType || '',
  /** 优先档案/简历求职意向；否则用职轨→占位岗位名仅供图谱检索默认（非软实力结论、非人岗匹配最终岗位） */
  targetCareer: quickTarget,
  targetCity: '',
  major: '',
  education: '本科',
  weeklyHours: 10,
  userSkills: []
})

const loadingInit = ref(false)
const loadingResumeInit = ref(false)
const loadingEvidence = ref(false)
const loadingReport = ref(false)
const loadingFusion = ref(false)

const initialPortrait = ref(null)
const evidence = ref(null)
const report = ref(null)
const fusedPortrait = ref(null)
const resumeFile = ref(null)

const stringify = (o) => JSON.stringify(o, null, 2)

const summary = computed(() => {
  return initialPortrait.value?.portraitSummary || {
    recommendationReason: `系统已围绕“${form.value.targetCareer || '目标岗位'}”聚合职业要求、城市热度和专业路径证据。`,
    gapInsight: (evidence.value?.gapSkills || []).length
      ? `当前缺口集中在：${evidence.value.gapSkills.map(s => s.skill).join('、')}`
      : '暂无明显缺口。',
    majorInsight: (evidence.value?.majorAdaptationPath || []).length
      ? `专业路径已命中 ${(evidence.value.majorAdaptationPath || []).map(p => p.job).join('、')}`
      : '暂无明显专业路径证据。',
    evidenceNarrative: [
      (evidence.value?.targetCareerSkills || []).length
        ? `目标职业命中技能：${evidence.value.targetCareerSkills.map(s => s.name).join('、')}`
        : '暂无职业技能命中',
      (evidence.value?.cityHotSkills || []).length
        ? `目标城市热度技能：${evidence.value.cityHotSkills.map(s => s.name).join('、')}`
        : '暂无城市热度命中'
    ],
    evidenceCards: [
      ...(evidence.value?.targetCareerSkills || []).slice(0, 4).map(s => ({
        title: `目标职业技能：${s.name}`,
        metric: `${s.weight}`,
        relationPath: (s.evidence || []).join(' / ') || 'Career-REQUIRES',
        detail: '来自目标职业对应的技能要求关系。'
      })),
      ...(evidence.value?.cityHotSkills || []).slice(0, 3).map(s => ({
        title: `城市热度技能：${s.name}`,
        metric: `热度${s.demandCount}`,
        relationPath: 'City<-IN_CITY-Job-REQUIRES_SKILL-Skill',
        detail: '来自目标城市岗位热度关系。'
      }))
    ],
    graphStatus: evidence.value?.usedFallback ? 'fallback' : 'live'
  }
})

const isFallback = computed(() => summary.value.graphStatus === 'fallback' || evidence.value?.usedFallback)
const abilityScores = computed(() => initialPortrait.value?.employmentAbilityScores || null)

const employmentAbilityRows = computed(() => {
  const a = abilityScores.value
  if (!a) return []
  const ss = a.subScores || {}
  const ev = a.evidenceSummary || {}

  const score = (n) => (typeof n === 'number' && Number.isFinite(n) ? Math.round(n) : '-')
  const hit = (n) => (typeof n === 'number' && Number.isFinite(n) ? n : '-')

  return [
    {
      name: '专业技能',
      score: score(ss.hardSkillScore),
      evidence: `硬技能条目数 ${ev.hardSkillCount || 0}；核心技能命中 ${ev.matchedRequiredSkills?.length || 0}/${ev.requiredSkillCount || 0}`
    },
    {
      name: '证书能力',
      score: score(ss.certificateScore),
      evidence: `证书条目数 ${ev.certificateCount || 0}`
    },
    {
      name: '创新能力',
      score: score(ss.innovationScore),
      evidence: `创新/优化/竞赛等关键词命中 ${hit(ss.innovationHitCount)}；项目证据长度 ${ss.projectSummaryLen ?? 0} 字`
    },
    {
      name: '学习能力',
      score: score(ss.learningCommitmentScore),
      evidence: `每周投入小时数 ${ss.weeklyHours ?? '-'}；学习投入得分来自每周投入换算`
    },
    {
      name: '抗压能力',
      score: score(ss.pressureScore),
      evidence: `抗压/应急/故障等关键词命中 ${hit(ss.pressureHitCount)}`
    },
    {
      name: '沟通能力',
      score: score(ss.communicationScore),
      evidence: `沟通/协作/表达等关键词命中 ${hit(ss.communicationHitCount)}`
    },
    {
      name: '实习能力',
      score: score(ss.internshipScore),
      evidence: `简历实习/项目文本长度 ${ss.internshipSummaryLen ?? 0}；实习证据越充分得分越高`
    }
  ]
})

const payload = () => ({ ...form.value })

/** 从 Node MySQL 画像表恢复本页展示（个人中心保存后、或刷新浏览器后再进本页） */
async function loadExistingPortraitFromNode() {
  const uid = Number(form.value.userId || 0)
  if (!uid) return
  try {
    const { data } = await axios.get(`${API}/api/portrait/detail`, {
      params: { userId: uid },
      timeout: 20000
    })
    if (data.code !== 0 || !data.data) return
    const row = data.data
    const report = row.report_json
    if (!report?.initialPortrait) return
    const ip = report.initialPortrait
    initialPortrait.value = ip
    evidence.value = ip.graphEvidence || report.graphEvidence || null
    const b = ip.basicInfo
    if (b && typeof b === 'object') {
      if (b.targetCareer) form.value.targetCareer = b.targetCareer
      if (b.targetCity) form.value.targetCity = b.targetCity
      if (b.major) form.value.major = b.major
      if (b.education) form.value.education = b.education
      if (b.weeklyHours != null) form.value.weeklyHours = Number(b.weeklyHours) || form.value.weeklyHours
      if (Array.isArray(b.userSkills) && b.userSkills.length) form.value.userSkills = b.userSkills
    }
  } catch (e) {
    console.warn('loadExistingPortraitFromNode', e)
  }
}

onMounted(() => {
  loadExistingPortraitFromNode()
})

const onResumeChange = (file) => {
  resumeFile.value = file?.raw || null
}

const onResumeRemove = () => {
  resumeFile.value = null
}

const syncToSpringBoot = async () => {
  const username = localStorage.getItem('username') || ''
  if (!username || !initialPortrait.value) return
  const detailResp = await axios.get(`${SPRING_BASE}/getuserdetailbyusername`, {
    params: { username },
    timeout: 15000
  })
  const detail = detailResp.data?.data?.detail || null

  await axios.post(
    `${SPRING_BASE}/updateUserAndPortrait`,
    {
      user_id: form.value.userId,
      ability_score: Number(abilityScores.value?.competitivenessScore || Math.max(20, 100 - (evidence.value?.skillGapScore || 0))),
      personality_trait: JSON.stringify({
        quickCareerType: form.value.quickCareerType,
        targetCareer: initialPortrait.value.basicInfo?.targetCareer,
        targetCity: form.value.targetCity,
        major: form.value.major,
        education: form.value.education,
        userSkills: form.value.userSkills,
        employmentAbilityScores: abilityScores.value,
        detail
      }),
      development_suggestion: JSON.stringify({ summary: summary.value, graphEvidence: evidence.value }),
      comprehensive_analysis: JSON.stringify({ initialPortrait: initialPortrait.value, employmentAbilityScores: abilityScores.value })
    },
    { timeout: 30000 }
  )
}

/** Node 已成功落库时仍补充同步 Spring；不阻塞按钮 loading，避免「画像已出却仍在转圈」 */
const scheduleSyncToSpringBoot = () => {
  Promise.resolve(syncToSpringBoot()).catch((e) => {
    console.warn('同步画像到Spring Boot失败', e)
    ElMessage.warning('初步画像已展示；同步个人档案失败或超时，请稍后在「个人能力画像」刷新重试')
  })
}

const generatePortrait = async () => {
  if (!form.value.userId) return ElMessage.error('缺少userId，请重新登录')
  if (!form.value.targetCareer || !form.value.targetCity || !form.value.major || !form.value.education) {
    return ElMessage.error('请补全目标职业、城市、专业、学历')
  }

  loadingInit.value = true
  try {
    const { data } = await axios.post(`${API}/api/portrait/init-basic`, payload(), {
      timeout: NODE_PORTRAIT_TIMEOUT_MS
    })
    if (data.code !== 0) throw new Error(data.msg || '生成失败')

    initialPortrait.value = data.data.initialPortrait
    evidence.value = data.data.initialPortrait.graphEvidence
    report.value = null
    fusedPortrait.value = null

    ElMessage.success('知识图谱画像已生成')
    scheduleSyncToSpringBoot()
  } catch (e) {
    const msg = isAxiosTimeout(e)
      ? '请求超时，请确认 Node(3000)、Neo4j 与网络正常后重试'
      : e.message
    ElMessage.error(msg || '生成失败')
  } finally {
    loadingInit.value = false
  }
}

const generatePortraitByResume = async () => {
  if (!form.value.userId) return ElMessage.error('缺少userId，请重新登录')
  if (!resumeFile.value) return ElMessage.error('请先选择PDF简历')
  if (!form.value.targetCity) return ElMessage.error('请至少填写目标城市')

  loadingResumeInit.value = true
  try {
    const fd = new FormData()
    fd.append('resume', resumeFile.value)
    fd.append('userId', String(form.value.userId))
    fd.append('quickCareerType', form.value.quickCareerType || '')
    fd.append('targetCareer', form.value.targetCareer || '')
    fd.append('targetCity', form.value.targetCity || '')
    fd.append('major', form.value.major || '')
    fd.append('education', form.value.education || '')
    fd.append('weeklyHours', String(form.value.weeklyHours || 10))
    fd.append('userSkills', (form.value.userSkills || []).join(','))
    const { data } = await axios.post(`${API}/api/portrait/init-with-resume`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: NODE_PORTRAIT_TIMEOUT_MS
    })
    if (data.code !== 0) throw new Error(data.msg || '简历建像失败')
    const ip = data.data?.initialPortrait
    if (!ip || typeof ip !== 'object') {
      throw new Error('服务端未返回 initialPortrait，请查看 Node 控制台日志')
    }
    initialPortrait.value = ip
    evidence.value = ip.graphEvidence || null
    report.value = null
    fusedPortrait.value = null
    const b = initialPortrait.value?.basicInfo || {}
    form.value.targetCareer = b.targetCareer || form.value.targetCareer
    form.value.major = b.major || form.value.major
    form.value.education = b.education || form.value.education
    form.value.userSkills = b.userSkills || form.value.userSkills
    ElMessage.success('已融合PDF简历与个人信息，初步画像已生成')
    scheduleSyncToSpringBoot()
  } catch (e) {
    const msg = isAxiosTimeout(e)
      ? '请求超时，请确认 Node(3000)、Neo4j、大模型 API 与网络正常后重试'
      : e.message
    ElMessage.error(msg || '简历建像失败')
  } finally {
    loadingResumeInit.value = false
  }
}

const refreshEvidence = async () => {
  if (!form.value.targetCareer || !form.value.targetCity || !form.value.major) {
    return ElMessage.error('请补全目标职业、城市、专业')
  }

  loadingEvidence.value = true
  try {
    const { data } = await axios.post(`${API}/api/portrait/graph-evidence`, payload(), { timeout: 60000 })
    if (data.code !== 0) throw new Error(data.msg || '刷新失败')

    evidence.value = data.data
    if (initialPortrait.value) initialPortrait.value.graphEvidence = data.data
    ElMessage.success('图谱证据已刷新')
  } catch (e) {
    ElMessage.error(e.message || '刷新失败')
  } finally {
    loadingEvidence.value = false
  }
}

const generateReport = async () => {
  if (!initialPortrait.value) return ElMessage.error('请先生成初步画像')

  loadingReport.value = true
  try {
    const { data } = await axios.post(
      `${API}/api/portrait/generate-report`,
      { initialPortrait: initialPortrait.value },
      { timeout: 90000 }
    )
    if (data.code !== 0) throw new Error(data.msg || '生成失败')

    report.value = data.data.report
    ElMessage.success('画像报告已生成')
  } catch (e) {
    ElMessage.error(e.message || '生成失败')
  } finally {
    loadingReport.value = false
  }
}

const fuseFinalPortrait = async () => {
  if (!initialPortrait.value) return ElMessage.error('请先生成初步画像')
  loadingFusion.value = true
  try {
    const username = localStorage.getItem('username') || ''
    let deepProfile = {}
    if (username) {
      try {
        const rr = await axios.get('http://127.0.0.1:8080/getusereportbyusername', { params: { username }, timeout: 12000 })
        const rep = rr.data?.data?.assessmentReport || {}
        deepProfile = {
          overall_summary: rep.ai_interpretation || rep.values_summary || '',
          career_recommendation: rep.career_recommendation || '',
          skill_score: rep.skill_score || '',
          personality_score: rep.personality_score || '',
          interest_score: rep.interest_score || ''
        }
      } catch (_) {
        deepProfile = {}
      }
    }
    const { data } = await axios.post(`${API}/api/portrait/fuse-final`, {
      userId: form.value.userId,
      initialPortrait: initialPortrait.value,
      deepProfile
    }, { timeout: 90000 })
    if (data.code !== 0) throw new Error(data.msg || '融合失败')
    fusedPortrait.value = data.data.fusedPortrait
    ElMessage.success('已完成初步画像与深度测评融合')
  } catch (e) {
    ElMessage.error(e.message || '融合失败')
  } finally {
    loadingFusion.value = false
  }
}

function openCareerPortraitPage() {
  const c = String(initialPortrait.value?.basicInfo?.targetCareer || form.value.targetCareer || '').trim()
  router.push({ path: '/career-portrait', query: { careerName: c } })
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 24px;
  background: #f5f7fb;
}

.hero {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 22px;
  background: linear-gradient(120deg, #1d4ed8, #0ea5e9);
  border-radius: 16px;
  color: #fff;
  margin-bottom: 16px;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 12px;
  opacity: 0.9;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

h1 {
  margin: 0 0 8px;
}

.desc {
  margin: 0;
  opacity: 0.95;
}

.panel {
  border-radius: 14px;
  margin-bottom: 16px;
  border: 1px solid #e8eef8;
}

.panel-title {
  font-weight: 700;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 14px;
}
.span-2 { grid-column: span 2; }
.resume-box { display: flex; flex-direction: column; gap: 8px; }
.resume-tip { color: #64748b; font-size: 12px; }

.actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 10px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.kpi {
  border-radius: 14px;
  border: 1px solid #e8eef8;
}

.kpi-label {
  color: #64748b;
}

.kpi-value {
  font-size: 34px;
  font-weight: 800;
  margin: 8px 0 2px;
}

.kpi-sub {
  color: #94a3b8;
}

.kpi-primary { background: #eff6ff; }
.kpi-success { background: #ecfdf5; }
.kpi-danger { background: #fff1f2; }
.kpi-violet { background: #f5f3ff; }
.kpi-amber { background: #fffbeb; }

.two-col {
  display: grid;
  grid-template-columns: 1fr;
  gap: 14px;
  margin-bottom: 16px;
}

h3 {
  margin: 0 0 8px;
  color: #0f172a;
}

p {
  margin: 0 0 14px;
  line-height: 1.75;
  color: #334155;
}

.evidence-list {
  display: grid;
  gap: 10px;
}

.evidence-item {
  padding: 12px;
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  background: #fafcff;
}

.evidence-head {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.path {
  font-family: Consolas, monospace;
  font-size: 12px;
  color: #2563eb;
  margin-bottom: 6px;
}

.block-title {
  font-weight: 600;
  margin: 10px 0 8px;
}

.tags {
  margin-bottom: 12px;
}

.mr {
  margin: 0 8px 8px 0;
}

ul {
  margin: 8px 0 0;
  padding-left: 18px;
}

li {
  margin-bottom: 6px;
  color: #334155;
}

.json {
  background: #0f172a;
  color: #e2e8f0;
  padding: 12px;
  border-radius: 10px;
  overflow: auto;
}
.final-panel { border: 1px solid #f59e0b; background: #fffaf0; }

@media (max-width: 980px) {
  .form-grid,
  .kpi-grid,
  .two-col {
    grid-template-columns: 1fr;
  }

  .hero {
    flex-direction: column;
  }
}
</style>
