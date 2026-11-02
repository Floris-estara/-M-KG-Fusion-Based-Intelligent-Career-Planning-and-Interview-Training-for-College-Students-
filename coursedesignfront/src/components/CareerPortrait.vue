<template>

  <div class="career-portrait-page">

    <el-card shadow="never" class="panel">

      <template #header>

        <div class="header-row">

          <div>

            <h2>职业画像中心</h2>

            <p>查看职业对应岗位样例、能力画像、晋升与换岗路径（含可解释依据）</p>

          </div>

          <div class="header-actions">

            <el-button

              v-if="portrait"

              :loading="exporting"

              @click="exportReportPng"

            >导出报告 PNG</el-button>

            <el-button

              v-if="portrait"

              type="primary"

              :loading="exporting"

              @click="exportReportPdf"

            >导出报告 PDF</el-button>

            <el-button @click="goBack">返回</el-button>

          </div>

        </div>

      </template>



      <div class="toolbar">

        <el-input

          v-model="careerName"

          placeholder="输入职业名，如：前端开发工程师"

          clearable

          @keyup.enter="loadPortrait"

        />

        <el-button type="primary" :loading="loading" @click="loadPortrait">加载职业画像</el-button>

      </div>



      <el-alert

        v-if="portrait?.mappingHint"

        :type="portrait.mappingStatus === 'ok' ? 'success' : 'warning'"

        :closable="false"

        show-icon

        :title="portrait.mappingHint"

        style="margin-top: 12px"

      />

    </el-card>



    <div ref="reportExportRoot" class="report-export-root">

      <template v-if="portrait">

        <div class="report-title-block">

          <h1 class="report-h1">职业画像报告</h1>

          <p class="report-meta">

            <span>职业：{{ portrait.careerName }}</span>

            <span>生成时间：{{ reportGeneratedAt }}</span>

          </p>

        </div>



        <el-row :gutter="12" class="stat-grid">

          <el-col :span="6"><el-card shadow="never"><div class="k">岗位样例</div><div class="v">{{ portrait.jobs.length }}</div></el-card></el-col>

          <el-col :span="6"><el-card shadow="never"><div class="k">晋升路径</div><div class="v">{{ portrait.progression.length }}</div></el-card></el-col>

          <el-col :span="6"><el-card shadow="never"><div class="k">换岗路径</div><div class="v">{{ portrait.switching.length }}</div></el-card></el-col>

          <el-col :span="6"><el-card shadow="never"><div class="k">对齐边(ALIGNS)</div><div class="v">{{ portrait.graphStats?.alignCount || 0 }}</div></el-card></el-col>

        </el-row>

        <el-card shadow="never" class="panel story-panel">
          <template #header><div>职业详解图文卡</div></template>
          <div class="story-grid">
            <div class="story-card" v-for="(card, idx) in careerStoryCards" :key="`story_${idx}`">
              <div class="story-top">
                <div class="story-icon">{{ card.icon }}</div>
                <div class="story-head">
                  <h4>{{ card.title }}</h4>
                  <p>{{ card.subTitle }}</p>
                </div>
              </div>
              <div class="story-body">
                <p class="story-main">{{ card.main }}</p>
                <p class="story-desc">{{ card.desc }}</p>
              </div>
            </div>
          </div>
        </el-card>

        <el-card shadow="never" class="panel virtual-exp-panel">
          <template #header><div>虚拟职业体验流程（自动提取）</div></template>
          <div class="virtual-exp-grid">
            <div class="virtual-exp-main">
              <div class="virtual-exp-title-row">
                <el-tag type="primary" effect="dark">目标岗位</el-tag>
                <span class="virtual-exp-role">{{ portrait.careerName }}</span>
                <el-tag type="info" effect="plain">样本岗位 {{ portrait.jobs.length }} 个</el-tag>
              </div>
              <el-timeline>
                <el-timeline-item
                  v-for="(step, idx) in virtualExperience.steps"
                  :key="`ve_step_${idx}`"
                  :timestamp="`阶段 ${idx + 1}`"
                  placement="top"
                >
                  <div class="ve-step-title">{{ step.title }}</div>
                  <div class="ve-step-desc">{{ step.description }}</div>
                  <div class="ve-step-evidence" v-if="step.evidence.length">
                    <el-tag
                      v-for="(e, i) in step.evidence"
                      :key="`ve_e_${idx}_${i}`"
                      size="small"
                      effect="plain"
                    >{{ e }}</el-tag>
                  </div>
                </el-timeline-item>
              </el-timeline>
            </div>
            <div class="virtual-exp-side">
              <div class="ve-side-card">
                <h4>协作对象</h4>
                <div class="tag-wrap">
                  <el-tag v-for="(c, i) in virtualExperience.collaborators" :key="`ve_c_${i}`" type="success" effect="plain" size="small">
                    {{ c }}
                  </el-tag>
                </div>
              </div>
              <div class="ve-side-card">
                <h4>常用工具 / 技术栈</h4>
                <div class="tag-wrap">
                  <el-tag v-for="(t, i) in virtualExperience.tools" :key="`ve_t_${i}`" type="warning" effect="plain" size="small">
                    {{ t }}
                  </el-tag>
                </div>
              </div>
              <div class="ve-side-card">
                <h4>数据来源说明</h4>
                <p class="ve-source">
                  由职业图谱岗位样例中的 JD 描述、技能标签与素质标签自动提取生成，不使用预设职业模板。
                </p>
              </div>
            </div>
          </div>
        </el-card>


        <el-row :gutter="12" class="viz-grid">

          <el-col :span="14">

            <el-card shadow="never" class="panel">

              <template #header><div>职业-岗位-路径关系图谱（可解释）— 点击节点联动右侧详情</div></template>

              <div ref="graphChartRef" class="chart-box"></div>

            </el-card>

            <el-card shadow="never" class="panel graph-note-card">
              <template #header><div>图谱交互说明</div></template>
              <p class="graph-note-text">点击节点查看岗位/路径详情，点击连线查看关系类型与权重解释。</p>
              <p class="graph-note-text">当前选中：{{ selectedNode?.title || '未选择' }}</p>
              <p class="graph-note-text">说明：{{ selectedNode?.typeLabel || '请点击左侧图谱中的节点或连线' }}</p>
            </el-card>

            <el-card shadow="never" class="panel insight-card">
              <template #header><div>职业洞察与行动建议</div></template>
              <div class="insight-grid">
                <div class="insight-item">
                  <div class="insight-label">匹配强项</div>
                  <div class="insight-value">{{ topInsight.match }}</div>
                </div>
                <div class="insight-item">
                  <div class="insight-label">优先补齐</div>
                  <div class="insight-value">{{ topInsight.gap }}</div>
                </div>
                <div class="insight-item">
                  <div class="insight-label">优先路径</div>
                  <div class="insight-value">{{ topInsight.path }}</div>
                </div>
              </div>
              <p class="insight-desc">{{ topInsight.tip }}</p>
            </el-card>

          </el-col>

          <el-col :span="10">

            <el-card shadow="never" class="panel">

              <template #header><div>职业能力画像雷达</div></template>

              <div ref="radarChartRef" class="chart-box radar-box"></div>

              <p class="radar-note">

                基于岗位匹配、证书与实习标签、发展路径活跃度等多源证据综合估计，用于职业画像展示与答辩说明。

              </p>

            </el-card>



            <el-card shadow="never" class="panel score-detail-card">

              <template #header><div>评分依据明细表（可解释）</div></template>

              <el-table :data="radarBreakdownRows" border size="small" stripe class="score-table">

                <el-table-column prop="dimension" label="维度" min-width="108" />

                <el-table-column prop="score" label="得分" width="64" align="center" />

                <el-table-column prop="formula" label="计算方式" min-width="160" show-overflow-tooltip />

                <el-table-column prop="evidence" label="数据依据" min-width="200" show-overflow-tooltip />

              </el-table>

            </el-card>



            <el-card shadow="never" class="panel node-detail-card">

              <template #header><div>节点详情</div></template>

              <el-empty v-if="!selectedNode" description="点击左侧图谱中的节点查看说明" />

              <div v-else class="node-detail-body">

                <div class="node-detail-type">{{ selectedNode.typeLabel }}</div>

                <h3 class="node-detail-title">{{ selectedNode.title }}</h3>

                <p v-for="(line, i) in selectedNode.lines" :key="i" class="node-detail-line">{{ line }}</p>

                <el-button

                  v-if="selectedNode.job && selectedNode.job.jobCode"

                  type="primary"

                  link

                  @click="openJobDetail(selectedNode.job)"

                >打开完整岗位详情</el-button>

              </div>

            </el-card>

          </el-col>

        </el-row>



        <el-card shadow="never" class="panel">

          <template #header><div>岗位样例（点击看详情）</div></template>

          <el-empty v-if="!portrait.jobs.length" description="暂无岗位映射" />

          <div v-else class="jobs">

            <div class="job-card" v-for="j in portrait.jobs" :key="j.jobCode || j.jobName" @click="openJobDetail(j)">

              <div class="title">{{ j.jobName }}</div>

              <div class="meta">{{ j.company || '公司未填' }}<span v-if="j.city"> · {{ j.city }}</span></div>

              <div class="meta">{{ j.salary || '薪资未标注' }}</div>

            </div>

          </div>

        </el-card>



        <el-card shadow="never" class="panel">

          <template #header><div>垂直晋升路径</div></template>

          <el-timeline>

            <el-timeline-item v-for="(p, idx) in portrait.progression" :key="'p'+idx" :timestamp="p.career">

              <div>{{ p.explain || `${portrait.careerName} → ${p.career}` }}</div>

            </el-timeline-item>

          </el-timeline>

        </el-card>



        <el-card shadow="never" class="panel">

          <template #header><div>换岗路径</div></template>

          <el-timeline>

            <el-timeline-item v-for="(s, idx) in portrait.switching" :key="'s'+idx" :timestamp="s.career">

              <div>{{ s.explain || `${portrait.careerName} -> ${s.career}` }}</div>

            </el-timeline-item>

          </el-timeline>

        </el-card>

      </template>

    </div>



    <el-drawer v-model="jobDrawerVisible" :title="jobDetail?.jobName || '岗位详情'" size="480px" destroy-on-close>

      <el-skeleton v-if="jobLoading" :rows="8" animated />

      <template v-else-if="jobDetail">

        <p><strong>公司：</strong>{{ jobDetail.company || '未标注' }}</p>

        <p><strong>城市：</strong>{{ jobDetail.city || '未标注' }}</p>

        <p><strong>学历：</strong>{{ jobDetail.education || '未标注' }}</p>

        <p><strong>经验：</strong>{{ jobDetail.experience || '未标注' }}</p>

        <p><strong>证书：</strong>{{ (jobDetail.certificates || []).join('、') || '未提及' }}</p>

        <p><strong>实习/经验标签：</strong>{{ (jobDetail.internshipProfiles || []).join('、') || '未提及' }}</p>

        <p><strong>描述：</strong>{{ jobDetail.description || '未标注' }}</p>

      </template>

    </el-drawer>

  </div>

</template>



<script setup>

import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'

import { useRoute, useRouter } from 'vue-router'

import axios from 'axios'

import { ElMessage } from 'element-plus'

import * as echarts from 'echarts'

import html2canvas from 'html2canvas'

import { jsPDF } from 'jspdf'



const API = import.meta.env.VITE_NODE_API_URL || 'http://127.0.0.1:3000'

const route = useRoute()

const router = useRouter()

const quickLocal = (() => {

  try { return JSON.parse(localStorage.getItem('quickAssessmentResult') || '{}') } catch { return {} }

})()

const careerName = ref(String(route.query.careerName || quickLocal?.careerType || '').trim())

const loading = ref(false)

const exporting = ref(false)

const portrait = ref(null)

const jobDrawerVisible = ref(false)

const jobLoading = ref(false)

const jobDetail = ref(null)

const graphChartRef = ref(null)

const radarChartRef = ref(null)

const reportExportRoot = ref(null)

const selectedNode = ref(null)

let graphChart = null

let radarChart = null



const reportGeneratedAt = computed(() => {

  const d = new Date()

  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`

})



const radarBreakdownRows = computed(() => {

  if (!portrait.value) return []

  return computeRadarBreakdown(portrait.value).rows

})

const topInsight = computed(() => {

  if (!portrait.value) {

    return { match: '暂无数据', gap: '暂无数据', path: '暂无数据', tip: '加载职业画像后，将根据岗位、路径与图谱证据自动生成可解释建议。' }

  }

  const rows = radarBreakdownRows.value || []

  const strong = [...rows].sort((a, b) => Number(b.score || 0) - Number(a.score || 0))

  const weak = [...rows].sort((a, b) => Number(a.score || 0) - Number(b.score || 0))

  const path =
    portrait.value.progression?.[0]?.career ||
    portrait.value.switching?.[0]?.career ||
    '暂无明确路径'

  return {
    match: strong[0]?.dimension || '岗位匹配强度',
    gap: weak[0]?.dimension || '实习要求命中',
    path,
    tip: `建议优先围绕「${weak[0]?.dimension || '薄弱维度'}」制定 2-4 周冲刺计划，同时跟进「${path}」方向样例 JD 做技能对齐。`
  }

})

const careerStoryCards = computed(() => {
  if (!portrait.value) return []
  const jobs = Array.isArray(portrait.value.jobs) ? portrait.value.jobs : []
  const progression = Array.isArray(portrait.value.progression) ? portrait.value.progression : []
  const switching = Array.isArray(portrait.value.switching) ? portrait.value.switching : []
  const avgScore = jobs.length
    ? Math.round(jobs.reduce((s, x) => s + Number(x.score || 0), 0) / jobs.length)
    : 0
  const topJob = jobs[0]
  const topPath = progression[0]?.career || switching[0]?.career || '暂无明确方向'
  const certHit = jobs.filter((x) => Array.isArray(x.certificates) && x.certificates.length > 0).length

  return [
    {
      icon: '💼',
      title: '岗位需求概览',
      subTitle: `${jobs.length} 个岗位样例 · 平均匹配 ${avgScore}`,
      main: topJob
        ? `当前代表岗位：${topJob.jobName}${topJob.city ? `（${topJob.city}）` : ''}`
        : '当前暂无岗位样例',
      desc: topJob
        ? `企业侧更关注「${(topJob.skills || []).slice(0, 3).join('、') || '核心技术基础'}」等技能。`
        : '建议先补充职业-岗位映射数据，提升岗位画像可解释性。'
    },
    {
      icon: '📈',
      title: '行业趋势判断',
      subTitle: `图谱对齐状态：${portrait.value.mappingStatus || 'unknown'}`,
      main: avgScore >= 80 ? '岗位契合度较高，适合直接冲刺目标岗。' : avgScore >= 60 ? '处于可提升区间，建议边投递边补齐核心短板。' : '匹配度偏低，建议先走过渡岗位积累实战经验。',
      desc: `样本中证书要求命中 ${certHit}/${jobs.length || 0}，可结合证书与项目经历强化竞争力。`
    },
    {
      icon: '🧭',
      title: '发展路径建议',
      subTitle: `晋升 ${progression.length} 条 · 换岗 ${switching.length} 条`,
      main: `优先路径建议：${topPath}`,
      desc: '结合图谱关系和岗位样例，建议先夯实“专业技能 + 软素质”，再沿垂直链升级并预留横向迁移能力。'
    }
  ]
})

const virtualExperience = computed(() => {
  if (!portrait.value) return { steps: [], collaborators: [], tools: [] }
  const jobs = Array.isArray(portrait.value.jobs) ? portrait.value.jobs : []
  const descriptions = jobs.map((j) => String(j.description || j.descriptionPreview || '')).filter(Boolean)

  const collaboratorMap = new Map([
    ['产品', ['产品', '产品经理', '需求']],
    ['测试', ['测试', 'qa', '用例']],
    ['后端', ['后端', '接口', '服务端', 'spring']],
    ['前端', ['前端', '页面', 'vue', 'react']],
    ['运维', ['运维', '部署', '上线', '监控', 'docker', 'k8s']],
    ['设计', ['设计', 'ui', '交互', '视觉']],
    ['算法/数据', ['算法', '数据', '模型', '推荐', '分析']]
  ])

  const actionMap = new Map([
    ['需求理解与拆解', ['需求', '拆解', '评审', '方案', '设计']],
    ['开发实现与联调', ['开发', '编码', '实现', '联调', '接口', '模块']],
    ['测试验证与优化', ['测试', '验证', '优化', '修复', '性能']],
    ['发布上线与复盘', ['上线', '发布', '监控', '反馈', '复盘', '迭代']]
  ])

  const toolKeywords = [
    'Git', 'Vue', 'React', 'TypeScript', 'JavaScript', 'Java', 'Spring', 'Spring Boot',
    'MySQL', 'Redis', 'Docker', 'Kubernetes', 'Postman', 'JMeter', 'Linux', 'Python',
    'PyTorch', 'TensorFlow', 'Nginx'
  ]

  const hitCount = (text, keywords) => {
    const lower = text.toLowerCase()
    return keywords.reduce((s, k) => s + (lower.includes(String(k).toLowerCase()) ? 1 : 0), 0)
  }

  const allText = descriptions.join(' ')
  const skillTerms = jobs.flatMap((j) => (Array.isArray(j.skills) ? j.skills : []))
  const qualityTerms = jobs.flatMap((j) => (Array.isArray(j.qualities) ? j.qualities : []))

  const collaborators = Array.from(collaboratorMap.entries())
    .map(([name, kws]) => ({ name, score: hitCount(allText, kws) }))
    .filter((x) => x.score > 0)
    .sort((a, b) => b.score - a.score)
    .slice(0, 5)
    .map((x) => x.name)

  const toolsFromSkills = skillTerms
    .filter(Boolean)
    .map((s) => String(s).trim())
    .filter((s) => toolKeywords.some((k) => s.toLowerCase().includes(k.toLowerCase()) || k.toLowerCase().includes(s.toLowerCase())))
  const toolsFromDesc = toolKeywords
    .filter((k) => allText.toLowerCase().includes(k.toLowerCase()))
  const tools = [...new Set([...toolsFromSkills, ...toolsFromDesc])]
    .slice(0, 8)

  const baseEvidence = [...new Set([...skillTerms, ...qualityTerms].filter(Boolean).map((x) => String(x).trim()))].slice(0, 12)
  const steps = Array.from(actionMap.entries())
    .map(([title, kws]) => ({ title, score: hitCount(allText, kws), kws }))
    .sort((a, b) => b.score - a.score)
    .slice(0, 4)
    .map((x, idx) => ({
      title: x.title,
      description: `围绕「${portrait.value.careerName}」样本岗位中高频任务进行阶段化模拟，重点关注该阶段的交付目标与能力要求。`,
      evidence: baseEvidence.slice(idx * 3, idx * 3 + 3)
    }))

  return {
    steps,
    collaborators,
    tools
  }
})



function goBack() {

  router.back()

}



function computeRadarBreakdown(data) {

  const jobs = data?.jobs || []

  const progression = data?.progression || []

  const switching = data?.switching || []

  const alignCount = Number(data?.graphStats?.alignCount || 0)

  const sumScore = jobs.reduce((s, x) => s + Number(x.score || 0), 0)

  const avgJobScore = jobs.length ? sumScore / jobs.length : 0

  const certHitCount = jobs.filter((x) => (x.certificates || []).length > 0).length

  const internHitCount = jobs.filter((x) => (x.internshipProfiles || []).length > 0).length

  const certHit = jobs.length ? (certHitCount / jobs.length) * 100 : 0

  const internHit = jobs.length ? (internHitCount / jobs.length) * 100 : 0

  const getQualities = (job) => (Array.isArray(job?.qualities) ? job.qualities : [])
  const qualContainsAny = (q, keywords) => keywords.some((k) => String(q || '').trim() && String(q).includes(k))

  // qualities -> 题目软素质维度（基于图谱质量标签字符串归并；不做“岗位/职业名称”硬编码）
  const innovationKeywords = ['创新']
  const learningKeywords = ['学习', '持续学习', '自驱', '主动性', '研究', '探索']
  const pressureKeywords = ['抗压', '压力', '承压', '耐压', '应急', '故障', 'deadline']
  const communicationKeywords = ['沟通', '表达', '协作', '合作', '团队', '协调', '汇报', '人际']

  const innovationHitCount = jobs.filter((j) => getQualities(j).some((q) => qualContainsAny(q, innovationKeywords))).length
  const learningHitCount = jobs.filter((j) => getQualities(j).some((q) => qualContainsAny(q, learningKeywords))).length
  const pressureHitCount = jobs.filter((j) => getQualities(j).some((q) => qualContainsAny(q, pressureKeywords))).length
  const communicationHitCount = jobs.filter((j) => getQualities(j).some((q) => qualContainsAny(q, communicationKeywords))).length

  const innovationHit = jobs.length ? (innovationHitCount / jobs.length) * 100 : 0
  const learningHit = jobs.length ? (learningHitCount / jobs.length) * 100 : 0
  const pressureHit = jobs.length ? (pressureHitCount / jobs.length) * 100 : 0
  const communicationHit = jobs.length ? (communicationHitCount / jobs.length) * 100 : 0

  const topQualities = (keywords, max = 4) => {
    const cnt = new Map()
    for (const j of jobs) {
      for (const q of getQualities(j)) {
        if (!qualContainsAny(q, keywords)) continue
        const key = String(q || '').trim()
        if (!key) continue
        cnt.set(key, (cnt.get(key) || 0) + 1)
      }
    }
    return Array.from(cnt.entries())
      .sort((a, b) => b[1] - a[1])
      .slice(0, max)
      .map(([k]) => k)
  }

  const innovationTop = topQualities(innovationKeywords)
  const learningTop = topQualities(learningKeywords)
  const pressureTop = topQualities(pressureKeywords)
  const communicationTop = topQualities(communicationKeywords)

  const pathStrengthRaw = progression.length * 14 + switching.length * 11

  const pathStrength = Math.min(100, pathStrengthRaw)

  const graphEvidenceRaw = jobs.length * 7 + alignCount * 2.2

  const graphEvidence = Math.min(100, graphEvidenceRaw)



  const rows = [
    {
      dimension: '岗位匹配强度',
      score: Math.round(avgJobScore),
      formula: '各岗位样例 score 的算术平均，映射到 0–100',
      evidence: jobs.length
        ? `岗位数 ${jobs.length}；score 合计 ${sumScore.toFixed(1)} → 均值 ${avgJobScore.toFixed(1)}`
        : '无岗位样例，记为 0'
    },
    {
      dimension: '证书要求命中',
      score: Math.round(certHit),
      formula: '含证书字段的岗位数 / 岗位总数 × 100',
      evidence: jobs.length
        ? `命中 ${certHitCount}/${jobs.length}`
        : '无岗位样例'
    },
    {
      dimension: '实习要求命中',
      score: Math.round(internHit),
      formula: '含实习/经验标签的岗位数 / 岗位总数 × 100',
      evidence: jobs.length
        ? `命中 ${internHitCount}/${jobs.length}`
        : '无岗位样例'
    },
    {
      dimension: '创新能力要求命中',
      score: Math.round(innovationHit),
      formula: '含“创新类”qualities 的岗位数 / 岗位总数 × 100',
      evidence: jobs.length
        ? `命中 ${innovationHitCount}/${jobs.length}；常见标签 ${innovationTop.length ? innovationTop.join('、') : '—'}`
        : '无岗位样例'
    },
    {
      dimension: '学习能力要求命中',
      score: Math.round(learningHit),
      formula: '含“学习类”qualities 的岗位数 / 岗位总数 × 100',
      evidence: jobs.length
        ? `命中 ${learningHitCount}/${jobs.length}；常见标签 ${learningTop.length ? learningTop.join('、') : '—'}`
        : '无岗位样例'
    },
    {
      dimension: '抗压能力要求命中',
      score: Math.round(pressureHit),
      formula: '含“抗压类”qualities 的岗位数 / 岗位总数 × 100',
      evidence: jobs.length
        ? `命中 ${pressureHitCount}/${jobs.length}；常见标签 ${pressureTop.length ? pressureTop.join('、') : '—'}`
        : '无岗位样例'
    },
    {
      dimension: '沟通能力要求命中',
      score: Math.round(communicationHit),
      formula: '含“沟通类”qualities 的岗位数 / 岗位总数 × 100',
      evidence: jobs.length
        ? `命中 ${communicationHitCount}/${jobs.length}；常见标签 ${communicationTop.length ? communicationTop.join('、') : '—'}`
        : '无岗位样例'
    },
    {
      dimension: '路径发展潜力',
      score: Math.round(pathStrength),
      formula: 'min(100, 晋升条数×14 + 换岗条数×11)',
      evidence: `晋升 ${progression.length} 条、换岗 ${switching.length} 条；未加权前 ${pathStrengthRaw}`
    },
    {
      dimension: '图谱证据充足度',
      score: Math.round(graphEvidence),
      formula: 'min(100, 岗位数×7 + ALIGNS 边数×2.2)',
      evidence: `岗位 ${jobs.length}；alignCount ${alignCount}；未封顶前 ${graphEvidenceRaw.toFixed(1)}`
    }

  ]

  const values = rows.map((r) => r.score)

  return { rows, values }

}



async function loadPortrait() {

  const name = String(careerName.value || '').trim()

  if (!name) {

    ElMessage.warning('请先输入职业名')

    return

  }

  loading.value = true

  selectedNode.value = null

  try {

    const { data } = await axios.get(`${API}/api/career/path-info`, { params: { careerName: name, jobLimit: 12 } })

    if (data.code !== 0) throw new Error(data.msg || '加载失败')

    portrait.value = data.data

    await nextTick()

    renderCharts()

  } catch (e) {

    ElMessage.error(e.message || '加载职业画像失败')

  } finally {

    loading.value = false

  }

}



function buildGraphOption(data) {

  const centerName = data?.careerName || '职业'

  const jobs = data?.jobs || []

  const progression = data?.progression || []

  const switching = data?.switching || []

  const nodes = [

    {

      id: `career:${centerName}`,

      name: centerName,

      category: 0,

      symbolSize: 74,

      value: 100,

      nodeKind: 'center',

      centerName

    }

  ]

  const links = []

  const pushNode = (id, name, category, value = 50, symbolSize = 42, extra = {}) => {

    if (!nodes.some((n) => n.id === id)) nodes.push({ id, name, category, value, symbolSize, ...extra })

  }

  for (const j of jobs) {

    const id = `job:${j.jobCode || j.jobName}`

    pushNode(id, j.jobName, 1, Number(j.score || 50), 34, {

      nodeKind: 'job',

      jobCode: j.jobCode,

      jobPayload: j

    })

    links.push({

      source: `career:${centerName}`,

      target: id,

      value: Number(j.score || 0),

      label: { show: false },

      lineStyle: { width: 1 + Number(j.score || 0) / 35, color: '#3b82f6' }

    })

  }

  for (const p of progression) {

    const id = `pro:${p.career}`

    pushNode(id, p.career, 2, Number(p.weight || 60), 40, {

      nodeKind: 'progression',

      pathPayload: p

    })

    links.push({

      source: `career:${centerName}`,

      target: id,

      value: Number(p.weight || 0),

      lineStyle: { width: 1 + Number(p.weight || 0) / 30, color: '#10b981', type: 'solid' }

    })

  }

  for (const s of switching) {

    const id = `sw:${s.career}`

    pushNode(id, s.career, 3, Number(s.weight || 55), 38, {

      nodeKind: 'switching',

      pathPayload: s

    })

    links.push({

      source: `career:${centerName}`,

      target: id,

      value: Number(s.weight || 0),

      lineStyle: { width: 1 + Number(s.weight || 0) / 35, color: '#f59e0b', type: 'dashed' }

    })

  }

  return {

    tooltip: {

      trigger: 'item',

      formatter: (p) => {

        if (p.dataType === 'edge') return `权重：${Math.round(Number(p.data?.value || 0))}`

        return `${p.data?.name || ''}<br/>强度：${Math.round(Number(p.data?.value || 0))}`

      }

    },

    legend: [{ data: ['目标职业', '岗位样例', '晋升方向', '换岗方向'] }],

    series: [{

      type: 'graph',

      layout: 'force',

      roam: true,

      draggable: true,

      force: { repulsion: 380, edgeLength: [90, 160], gravity: 0.08 },

      label: { show: true, fontSize: 12, color: '#0f172a' },

      edgeSymbol: ['none', 'arrow'],

      edgeSymbolSize: [0, 8],

      categories: [

        { name: '目标职业', itemStyle: { color: '#1d4ed8' } },

        { name: '岗位样例', itemStyle: { color: '#3b82f6' } },

        { name: '晋升方向', itemStyle: { color: '#10b981' } },

        { name: '换岗方向', itemStyle: { color: '#f59e0b' } }

      ],

      nodes,

      links

    }]

  }

}



function buildRadarOption(data) {

  const { values } = computeRadarBreakdown(data)

  return {

    tooltip: {},

    radar: {

      indicator: [

        { name: '岗位匹配强度', max: 100 },

        { name: '证书要求命中', max: 100 },

        { name: '实习要求命中', max: 100 },

        { name: '创新能力要求命中', max: 100 },

        { name: '学习能力要求命中', max: 100 },

        { name: '抗压能力要求命中', max: 100 },

        { name: '沟通能力要求命中', max: 100 },

        { name: '路径发展潜力', max: 100 },

        { name: '图谱证据充足度', max: 100 }

      ],

      radius: 86

    },

    series: [{

      type: 'radar',

      data: [{

        value: values,

        name: data?.careerName || '职业画像',

        areaStyle: { color: 'rgba(59,130,246,0.24)' },

        lineStyle: { color: '#2563eb', width: 2 },

        itemStyle: { color: '#2563eb' }

      }]

    }]

  }

}



function resolveNodeFromGraphData(raw) {

  if (!portrait.value || !raw) return raw || {}

  if (raw.nodeKind) return raw

  const id = raw.id

  if (!id) {
    // ECharts 在某些场景下不会完整回传自定义字段，这里按 name 做兜底解析
    const n = String(raw.name || '').trim()
    if (!n) return raw
    const j = portrait.value.jobs?.find((x) => String(x.jobName || '').trim() === n)
    if (j) return { nodeKind: 'job', jobPayload: j, name: n }
    const p = portrait.value.progression?.find((x) => String(x.career || '').trim() === n)
    if (p) return { nodeKind: 'progression', pathPayload: p, name: n }
    const sw = portrait.value.switching?.find((x) => String(x.career || '').trim() === n)
    if (sw) return { nodeKind: 'switching', pathPayload: sw, name: n }
    const cn2 = String(portrait.value.careerName || '').trim()
    if (cn2 && n === cn2) return { nodeKind: 'center', name: cn2, centerName: cn2 }
    return raw
  }

  const s = String(id)

  if (s.startsWith('job:')) {

    const key = s.slice(4)

    const j = portrait.value.jobs?.find((x) => String(x.jobCode || x.jobName) === key)

    if (j) return { nodeKind: 'job', jobPayload: j }

  }

  if (s.startsWith('pro:')) {

    const name = s.slice(4)

    const p = portrait.value.progression?.find((x) => x.career === name)

    if (p) return { nodeKind: 'progression', pathPayload: p }

  }

  if (s.startsWith('sw:')) {

    const name = s.slice(4)

    const sw = portrait.value.switching?.find((x) => x.career === name)

    if (sw) return { nodeKind: 'switching', pathPayload: sw }

  }

  const cn = portrait.value.careerName

  if (s === `career:${cn}`) return { nodeKind: 'center', name: cn, centerName: cn }

  return raw

}



function onGraphNodeClick(params) {

  if (!portrait.value) return

  if (params?.dataType === 'edge') {
    const edge = params.data || {}
    const sourceId = String(
      edge?.source?.id ||
      edge?.source?.name ||
      edge?.source ||
      ''
    )
    const targetId = String(
      edge?.target?.id ||
      edge?.target?.name ||
      edge?.target ||
      ''
    )
    const sourceName = sourceId.startsWith('career:') ? sourceId.slice(7) : sourceId
    const targetRaw = resolveNodeFromGraphData({ id: targetId, name: params?.name || '' })
    const targetName = targetRaw?.name || targetRaw?.jobPayload?.jobName || targetRaw?.pathPayload?.career || targetId
    const weight = Math.round(Number(edge.value || 0))
    let relType = 'ALIGNS_WITH'
    let relHint = '职业与岗位样例的对齐关系，权重越高表示匹配强度越高。'
    if (targetId.startsWith('pro:')) {
      relType = 'NEXT_ROLE'
      relHint = '垂直晋升关系，表示该职业的常见上升方向。'
    } else if (targetId.startsWith('sw:')) {
      relType = 'CAN_SWITCH_TO'
      relHint = '换岗迁移关系，表示可迁移到的相近职业方向。'
    }
    selectedNode.value = {
      typeLabel: '关系详情',
      title: `${sourceName} → ${targetName}`,
      lines: [
        `关系类型：${relType}`,
        `关系权重：${weight}`,
        relHint
      ]
    }
    return
  }

  if (params?.dataType !== 'node') return

  const d = resolveNodeFromGraphData(params.data || {})

  const cn = portrait.value.careerName

  if (d.nodeKind === 'center') {

    selectedNode.value = {

      typeLabel: '目标职业',

      title: d.name,

      lines: [

        `当前分析中心职业为「${d.name}」，与岗位样例、晋升与换岗方向的关系见连线。`,

        `岗位样例 ${portrait.value.jobs.length} 个，晋升路径 ${portrait.value.progression.length} 条，换岗路径 ${portrait.value.switching.length} 条。`

      ]

    }

    return

  }

  if (d.nodeKind === 'job' && d.jobPayload) {

    const j = d.jobPayload

    selectedNode.value = {

      typeLabel: '岗位样例',

      title: j.jobName,

      lines: [

        `公司：${j.company || '未填'}；城市：${j.city || '未填'}`,

        `薪资：${j.salary || '未标注'}；匹配 score：${j.score != null ? j.score : '—'}`,

        `证书：${(j.certificates || []).length ? (j.certificates || []).join('、') : '未提及'}`,

        `实习标签：${(j.internshipProfiles || []).length ? (j.internshipProfiles || []).join('、') : '未提及'}`

      ],

      job: j

    }

    return

  }

  if (d.nodeKind === 'progression' && d.pathPayload) {

    const p = d.pathPayload

    selectedNode.value = {

      typeLabel: '垂直晋升方向',

      title: p.career,

      lines: [

        p.explain || `由「${cn}」向「${p.career}」发展的图谱边，权重 ${p.weight != null ? p.weight : '—'}。`,

        '说明：与下方「垂直晋升路径」时间线一致，可结合岗位能力要求理解跃迁条件。'

      ]

    }

    return

  }

  if (d.nodeKind === 'switching' && d.pathPayload) {

    const s = d.pathPayload

    selectedNode.value = {

      typeLabel: '换岗方向',

      title: s.career,

      lines: [

        s.explain || `由「${cn}」转向「${s.career}」的横向路径，权重 ${s.weight != null ? s.weight : '—'}。`,

        '说明：与下方「换岗路径」时间线一致，用于答辩时说明可迁移技能与角色差异。'

      ]

    }

  }

}



function bindGraphEvents() {

  if (!graphChart) return

  graphChart.off('click')

  graphChart.on('click', onGraphNodeClick)

}



function renderCharts() {

  if (!portrait.value) return

  if (graphChartRef.value) {

    graphChart?.dispose()

    graphChart = echarts.init(graphChartRef.value)

    graphChart.setOption(buildGraphOption(portrait.value))

    bindGraphEvents()

  }

  if (radarChartRef.value) {

    radarChart?.dispose()

    radarChart = echarts.init(radarChartRef.value)

    radarChart.setOption(buildRadarOption(portrait.value))

  }

  // 默认展示中心职业详情，避免右侧空白
  onGraphNodeClick({ dataType: 'node', data: { id: `career:${portrait.value?.careerName || ''}` } })

}



function onResize() {

  graphChart?.resize()

  radarChart?.resize()

}



async function openJobDetail(job) {

  const code = String(job?.jobCode || '').trim()

  if (!code) {

    ElMessage.warning('该岗位缺少编码')

    return

  }

  jobDrawerVisible.value = true

  jobLoading.value = true

  jobDetail.value = null

  try {

    const { data } = await axios.get(`${API}/api/career/job-detail`, { params: { jobCode: code } })

    if (data.code !== 0) throw new Error(data.msg || '岗位详情加载失败')

    jobDetail.value = data.data

  } catch (e) {

    ElMessage.error(e.message || '岗位详情加载失败')

    jobDrawerVisible.value = false

  } finally {

    jobLoading.value = false

  }

}



async function captureReportCanvas() {

  const el = reportExportRoot.value

  if (!el || !portrait.value) {

    ElMessage.warning('暂无可导出内容')

    return null

  }

  graphChart?.resize()

  radarChart?.resize()

  await nextTick()

  await new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r)))

  const canvas = await html2canvas(el, {

    scale: 2,

    useCORS: true,

    allowTaint: true,

    backgroundColor: '#f6f8fb',

    logging: false

  })

  return canvas

}



async function exportReportPng() {

  if (exporting.value) return

  exporting.value = true

  try {

    const canvas = await captureReportCanvas()

    if (!canvas) return

    const a = document.createElement('a')

    a.href = canvas.toDataURL('image/png')

    const safe = String(portrait.value.careerName || 'career').replace(/[/\\?%*:|"<>]/g, '_')

    a.download = `职业画像报告_${safe}.png`

    a.click()

    ElMessage.success('已导出 PNG')

  } catch (e) {

    ElMessage.error(e?.message || '导出 PNG 失败')

  } finally {

    exporting.value = false

  }

}



async function exportReportPdf() {

  if (exporting.value) return

  exporting.value = true

  try {

    const canvas = await captureReportCanvas()

    if (!canvas) return

    const imgData = canvas.toDataURL('image/png')

    const pdf = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' })

    const pageW = pdf.internal.pageSize.getWidth()

    const pageH = pdf.internal.pageSize.getHeight()

    const imgW = pageW

    const imgH = (canvas.height * pageW) / canvas.width

    let page = 0

    while (page * pageH < imgH) {

      if (page > 0) pdf.addPage()

      pdf.addImage(imgData, 'PNG', 0, -page * pageH, imgW, imgH)

      page++

    }

    const safe = String(portrait.value.careerName || 'career').replace(/[/\\?%*:|"<>]/g, '_')

    pdf.save(`职业画像报告_${safe}.pdf`)

    ElMessage.success('已导出 PDF')

  } catch (e) {

    ElMessage.error(e?.message || '导出 PDF 失败')

  } finally {

    exporting.value = false

  }

}



onMounted(() => {

  if (careerName.value) loadPortrait()

  window.addEventListener('resize', onResize)

})



onBeforeUnmount(() => {

  window.removeEventListener('resize', onResize)

  graphChart?.off('click')

  graphChart?.dispose()

  radarChart?.dispose()

  graphChart = null

  radarChart = null

})

</script>



<style scoped>

.career-portrait-page { padding: 20px; background: #f6f8fb; min-height: 100vh; }

.report-export-root { background: #f6f8fb; }

.report-title-block { margin-bottom: 12px; padding: 0 4px; }

.report-h1 { margin: 0 0 8px; font-size: 22px; color: #0f172a; }

.report-meta { margin: 0; font-size: 13px; color: #64748b; display: flex; flex-wrap: wrap; gap: 16px; }

.panel { margin-bottom: 12px; border-radius: 12px; }
.panel :deep(.el-card__header) {
  background: linear-gradient(180deg, rgba(37,99,235,0.05), rgba(37,99,235,0.01));
}

.header-row { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; }

.header-actions { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }

.header-row h2 { margin: 0 0 6px; }

.header-row p { margin: 0; color: #64748b; }

.toolbar { display: grid; grid-template-columns: 1fr auto; gap: 8px; }

.stat-grid { margin: 12px 0; }

.k { color: #64748b; font-size: 12px; }

.v { font-size: 24px; font-weight: 700; margin-top: 4px; color: #1f2d55; }

.jobs { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 10px; }

.job-card { border: 1px solid #e2e8f0; border-radius: 10px; padding: 10px; cursor: pointer; background: #fff; }

.job-card:hover { border-color: #93c5fd; box-shadow: 0 6px 18px rgba(37,99,235,.08); }

.title { font-weight: 600; color: #0f172a; margin-bottom: 4px; }

.meta { color: #64748b; font-size: 12px; line-height: 1.5; }

.viz-grid { margin-bottom: 12px; }

.chart-box { height: 360px; width: 100%; }

.radar-box { height: 260px; }

.radar-note { margin-top: 8px; font-size: 12px; color: #64748b; line-height: 1.6; }

.score-detail-card { margin-top: 12px; }

.score-table { width: 100%; }

.node-detail-card { margin-top: 12px; }

.node-detail-body { font-size: 13px; color: #334155; line-height: 1.65; }

.node-detail-type { font-size: 12px; color: #64748b; margin-bottom: 6px; }

.node-detail-title { margin: 0 0 10px; font-size: 16px; color: #0f172a; }

.node-detail-line { margin: 0 0 8px; }
.graph-note-card { margin-top: 12px; }
.graph-note-text { margin: 0 0 8px; font-size: 13px; color: #475569; line-height: 1.65; }
.insight-card { margin-top: 12px; }
.insight-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 10px;
}
.insight-item {
  border: 1px solid #dbeafe;
  background: linear-gradient(145deg, #f8fbff, #ffffff);
  border-radius: 10px;
  padding: 10px;
}
.insight-label { font-size: 12px; color: #64748b; margin-bottom: 4px; }
.insight-value { font-size: 14px; color: #0f172a; font-weight: 600; }
.insight-desc { margin: 0; font-size: 13px; color: #334155; line-height: 1.7; }
.story-panel { margin-bottom: 12px; }
.story-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}
.story-card {
  border: 1px solid rgba(26, 41, 128, 0.12);
  border-radius: 12px;
  padding: 12px;
  background: linear-gradient(145deg, #ffffff, #f8fbff);
}
.story-top {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}
.story-icon {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.12), rgba(38, 208, 206, 0.16));
}
.story-head h4 {
  margin: 0;
  font-size: 14px;
  color: #1a2980;
  font-weight: 700;
}
.story-head p {
  margin: 3px 0 0;
  font-size: 12px;
  color: #64748b;
}
.story-main {
  margin: 0 0 6px;
  color: #0f172a;
  font-weight: 600;
  line-height: 1.6;
  font-size: 13px;
}
.story-desc {
  margin: 0;
  color: #475569;
  line-height: 1.65;
  font-size: 12px;
}
.virtual-exp-panel { margin-bottom: 12px; }
.virtual-exp-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 12px;
}
.virtual-exp-main,
.virtual-exp-side {
  border: 1px solid rgba(26, 41, 128, 0.10);
  border-radius: 12px;
  background: linear-gradient(145deg, #ffffff, #f8fbff);
  padding: 12px;
}
.virtual-exp-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}
.virtual-exp-role {
  font-weight: 700;
  color: #1a2980;
}
.ve-step-title {
  color: #0f172a;
  font-weight: 700;
  margin-bottom: 4px;
}
.ve-step-desc {
  color: #475569;
  font-size: 13px;
  line-height: 1.65;
}
.ve-step-evidence {
  margin-top: 6px;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.ve-side-card {
  border: 1px solid rgba(26, 41, 128, 0.10);
  border-radius: 10px;
  padding: 10px;
  background: #fff;
}
.ve-side-card + .ve-side-card {
  margin-top: 8px;
}
.ve-side-card h4 {
  margin: 0 0 8px;
  color: #1a2980;
  font-size: 14px;
}
.ve-source {
  margin: 0;
  color: #64748b;
  line-height: 1.65;
  font-size: 12px;
}

@media (max-width: 1200px) {

  .viz-grid :deep(.el-col) { width: 100% !important; max-width: 100%; flex: 0 0 100%; }

  .chart-box { height: 300px; }
  .insight-grid { grid-template-columns: 1fr; }
  .story-grid { grid-template-columns: 1fr; }
  .virtual-exp-grid { grid-template-columns: 1fr; }

}

/* ===== Unified premium style with other pages ===== */
.career-portrait-page {
  background:
    radial-gradient(1100px 480px at 8% -10%, rgba(38, 208, 206, 0.16), transparent 58%),
    radial-gradient(900px 420px at 95% -5%, rgba(26, 41, 128, 0.14), transparent 56%),
    linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  position: relative;
}

.career-portrait-page::before {
  content: "";
  position: fixed;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(rgba(26, 41, 128, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(26, 41, 128, 0.035) 1px, transparent 1px);
  background-size: 34px 34px;
  mask-image: radial-gradient(circle at 40% 20%, black 28%, transparent 82%);
}

.panel {
  border: 1px solid rgba(26, 41, 128, 0.12);
  border-radius: 16px;
  box-shadow:
    0 8px 28px rgba(26, 41, 128, 0.10),
    inset 0 1px 0 rgba(255, 255, 255, 0.75);
  transition: transform .24s ease, box-shadow .24s ease, border-color .24s ease;
}

.panel:hover {
  transform: translateY(-3px);
  border-color: rgba(38, 208, 206, 0.45);
  box-shadow:
    0 18px 38px rgba(26, 41, 128, 0.14),
    inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.panel :deep(.el-card__header) {
  border-bottom: 1px solid rgba(26, 41, 128, 0.10);
  color: #1a2980;
  font-weight: 700;
  letter-spacing: .2px;
  background: linear-gradient(180deg, rgba(26, 41, 128, 0.045), rgba(38, 208, 206, 0.02));
}

.toolbar {
  gap: 10px;
}

.toolbar :deep(.el-input__wrapper) {
  border-radius: 10px;
  box-shadow: 0 0 0 1px #dbeafe inset;
}

.toolbar :deep(.el-button) {
  border-radius: 10px;
  border-color: rgba(26, 41, 128, 0.20);
}

.report-title-block {
  position: relative;
  padding: 14px 16px;
  border: 1px solid rgba(26, 41, 128, 0.15);
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(255,255,255,.93), rgba(240,248,255,.90));
  box-shadow: 0 10px 26px rgba(26, 41, 128, .10);
}

.report-title-block::after {
  content: "";
  position: absolute;
  right: 14px;
  top: 10px;
  width: 86px;
  height: 86px;
  background: radial-gradient(circle, rgba(56,189,248,.24), transparent 70%);
  pointer-events: none;
}

.report-h1 {
  font-size: 24px;
  font-weight: 800;
  letter-spacing: .3px;
  background: linear-gradient(135deg, #1a2980 0%, #2445b3 52%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.report-meta {
  color: #475569;
}

.stat-grid :deep(.el-card) {
  border-radius: 12px;
  border: 1px solid #e3edff;
  background: linear-gradient(160deg, #ffffff 0%, #f8fbff 100%);
}

.k {
  font-size: 12px;
  color: #64748b;
}

.v {
  font-size: 26px;
  font-weight: 800;
  color: #1a2980;
}

.chart-box {
  border: 1px solid rgba(26, 41, 128, 0.12);
  border-radius: 12px;
  background: linear-gradient(180deg, rgba(248,251,255,.92), rgba(255,255,255,.96));
}

.graph-note-card,
.insight-card,
.score-detail-card,
.node-detail-card {
  border-left: 3px solid #26d0ce;
}

.graph-note-text {
  color: #475569;
}

.insight-item {
  border: 1px solid #dbeafe;
  background: linear-gradient(145deg, #ffffff, #f8fbff);
}

.insight-label {
  color: #64748b;
}

.insight-value {
  color: #1a2980;
}

.jobs {
  gap: 12px;
}

.job-card {
  border: 1px solid rgba(26, 41, 128, 0.15);
  border-radius: 12px;
  padding: 12px;
  background: linear-gradient(145deg, #fff, #f8fbff);
}

.job-card:hover {
  border-color: rgba(38, 208, 206, 0.50);
  box-shadow: 0 12px 26px rgba(26, 41, 128, 0.14);
  transform: translateY(-1px);
}

.title {
  font-size: 15px;
  color: #0f172a;
  font-weight: 700;
}

.meta {
  color: #64748b;
}

:deep(.el-timeline-item__timestamp) {
  color: #1a2980;
  font-weight: 700;
}

:deep(.el-timeline-item__node--primary) {
  background: linear-gradient(135deg, #1a2980, #26d0ce);
}

:deep(.el-timeline-item__node--success) {
  background: linear-gradient(135deg, #26d0ce, #59d39b);
}

:deep(.el-drawer__header) {
  margin-bottom: 0;
  border-bottom: 1px solid #e2e8f0;
  padding-bottom: 12px;
}

/* unified button polish */
.panel :deep(.el-button--primary) {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
}

.panel :deep(.el-button--primary.is-plain) {
  color: #1a2980;
  border: 1px solid rgba(26, 41, 128, 0.26);
  background: rgba(255, 255, 255, 0.9);
}

</style>

