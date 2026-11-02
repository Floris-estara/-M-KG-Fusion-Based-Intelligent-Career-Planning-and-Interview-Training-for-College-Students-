<template>
  <div class="career-full-path-page">
    <header class="path-header">
      <div class="path-header-inner">
        <el-button text @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
          返回首页
        </el-button>
        <h1>职业目标设定与完整路径规划</h1>
        <span class="user-name">{{ username }}</span>
      </div>
    </header>

    <main class="path-main" v-loading="loading">
      <el-alert
        v-if="errorMsg"
        :title="errorMsg"
        type="warning"
        show-icon
        :closable="false"
        style="margin-bottom: 14px;"
      />

      <section class="panel">
        <div class="panel-title">1. 职业目标设定（结合探索结果与个人意愿）</div>
        <div class="goal-grid">
          <div class="goal-item">
            <div class="k">目标职业</div>
            <div class="v">{{ profile.careerName || '未设定' }}</div>
          </div>
          <div class="goal-item">
            <div class="k">当前匹配度</div>
            <div class="v">{{ profile.matchScore }}%</div>
          </div>
          <div class="goal-item">
            <div class="k">个人擅长方向</div>
            <div class="v">{{ profile.strengthDirection }}</div>
          </div>
          <div class="goal-item">
            <div class="k">目标建议</div>
            <div class="v">{{ profile.goalSuggestion }}</div>
          </div>
        </div>
      </section>

      <section class="panel">
        <div class="panel-title">2. 社会需求与行业趋势分析</div>
        <div class="trend-row">
          <el-tag type="success" effect="dark">岗位样本数：{{ jobs.length }}</el-tag>
          <el-tag type="primary" effect="plain">图谱对齐状态：{{ mappingStatusText }}</el-tag>
        </div>
        <p class="hint">{{ mappingHint || '基于图谱中职业-岗位映射生成趋势分析。' }}</p>
        <el-table :data="jobs.slice(0, 8)" border stripe size="small">
          <el-table-column prop="jobName" label="岗位" min-width="180" />
          <el-table-column prop="company" label="企业" min-width="160" />
          <el-table-column prop="city" label="城市" min-width="100" />
          <el-table-column prop="salary" label="薪资" min-width="120" />
          <el-table-column prop="score" label="关联分" width="90" />
        </el-table>
      </section>

      <section class="panel">
        <div class="panel-title">3. 企业岗位数据关联性分析</div>
        <div class="chips">
          <el-tag v-for="s in topSkills" :key="`s_${s}`" effect="plain">{{ s }}</el-tag>
        </div>
        <div class="chips">
          <el-tag v-for="q in topQualities" :key="`q_${q}`" type="info" effect="plain">{{ q }}</el-tag>
        </div>
        <p class="hint">
          以上关键词来源于目标职业关联岗位样本的高频技能与素质要求，可用于解释“企业用人需求”与“个人能力画像”之间的关联。
        </p>
      </section>

      <section class="panel">
        <div class="panel-title">4. 清晰发展路径（垂直晋升 + 横向换岗）</div>
        <div class="path-columns">
          <div class="path-card">
            <h3>垂直岗位图谱</h3>
            <p class="sub">岗位描述 + 岗位晋升链路</p>
            <div v-if="progression.length" class="chain-list">
              <div class="chain-item" v-for="(item, idx) in progression.slice(0, 6)" :key="`p_${idx}`">
                <div class="line">{{ chainText(item.chain, item.career) }}</div>
                <div class="meta">权重 {{ item.weight }} · {{ item.reason || 'vertical-growth' }}</div>
              </div>
            </div>
            <el-empty v-else description="暂无垂直路径数据" :image-size="56" />
          </div>

          <div class="path-card">
            <h3>换岗路径图谱</h3>
            <p class="sub">相关岗位血缘关系 + 转换路径</p>
            <div v-if="switching.length" class="chain-list">
              <div class="chain-item" v-for="(item, idx) in switching.slice(0, 6)" :key="`s_${idx}`">
                <div class="line">{{ chainText(item.chain, item.career) }}</div>
                <div class="meta">权重 {{ item.weight }} · {{ item.reason || 'switch' }}</div>
              </div>
            </div>
            <el-empty v-else description="暂无换岗路径数据" :image-size="56" />
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import axios from 'axios'

const route = useRoute()
const router = useRouter()
const username = ref(localStorage.getItem('username') || '用户')
const loading = ref(false)
const errorMsg = ref('')

const profile = ref({
  careerName: '',
  matchScore: 0,
  strengthDirection: '数据分析与问题拆解',
  goalSuggestion: '先夯实核心技能，再沿主晋升链推进'
})

const jobs = ref([])
const progression = ref([])
const switching = ref([])
const mappingStatus = ref('')
const mappingHint = ref('')

const mappingStatusText = computed(() => {
  if (mappingStatus.value === 'ok') return '职业与岗位映射正常'
  if (mappingStatus.value === 'career_not_found') return '职业节点未命中'
  if (mappingStatus.value === 'job_graph_empty') return '岗位图谱为空'
  if (mappingStatus.value === 'career_job_not_aligned') return '职业岗位未对齐'
  return '待分析'
})

const topSkills = computed(() => {
  const map = new Map()
  jobs.value.forEach((j) => {
    const arr = Array.isArray(j.skills) ? j.skills : []
    arr.forEach((s) => map.set(s, (map.get(s) || 0) + 1))
  })
  return [...map.entries()].sort((a, b) => b[1] - a[1]).slice(0, 8).map((x) => x[0])
})

const topQualities = computed(() => {
  const map = new Map()
  jobs.value.forEach((j) => {
    const arr = Array.isArray(j.qualities) ? j.qualities : []
    arr.forEach((s) => map.set(s, (map.get(s) || 0) + 1))
  })
  return [...map.entries()].sort((a, b) => b[1] - a[1]).slice(0, 8).map((x) => x[0])
})

const chainText = (chain, fallback) => {
  const arr = Array.isArray(chain) ? chain.filter(Boolean) : []
  if (arr.length > 1) return arr.join(' -> ')
  return `${profile.value.careerName} -> ${fallback || '相关岗位'}`
}

const goBack = () => {
  router.push('/userhome')
}

const loadFavoriteCareer = async () => {
  const fromQueryCareer = decodeURIComponent(String(route.query.career_name || '')).trim()
  const fromQueryScore = Number(route.query.match_score || 0)
  if (fromQueryCareer) {
    profile.value.careerName = fromQueryCareer
    profile.value.matchScore = Number.isFinite(fromQueryScore) ? fromQueryScore : 0
    return
  }
  const uname = username.value
  if (!uname) return
  const { data } = await axios.get('http://127.0.0.1:8080/getCareerMatchByUsername', { params: { username: uname } })
  const list = Array.isArray(data?.data) ? data.data : []
  const favored = list.find((m) => Number(m.isFavorite || m.is_favorite || 0) === 1) || list[0]
  if (!favored) return
  profile.value.careerName = favored.top1Job || favored.top1_job || favored.careerName || favored.career_name || ''
  profile.value.matchScore = Number(favored.matchScore || favored.match_score || 0)
}

const loadPathInfo = async () => {
  if (!profile.value.careerName) {
    errorMsg.value = '暂未找到目标职业，请先完成职业匹配。'
    return
  }
  const { data } = await axios.get('http://127.0.0.1:3000/api/career/path-info', {
    params: { careerName: profile.value.careerName, jobLimit: 12 }
  })
  const d = data?.data || {}
  jobs.value = Array.isArray(d.jobs) ? d.jobs : []
  progression.value = Array.isArray(d.progression) ? d.progression : []
  switching.value = Array.isArray(d.switching) ? d.switching : []
  mappingStatus.value = d.mappingStatus || ''
  mappingHint.value = d.mappingHint || ''

  if (topSkills.value.length) {
    profile.value.strengthDirection = topSkills.value.slice(0, 3).join('、')
  }
  if (profile.value.matchScore >= 80) {
    profile.value.goalSuggestion = '优先走垂直晋升路径，冲刺资深与管理岗位。'
  } else if (profile.value.matchScore >= 60) {
    profile.value.goalSuggestion = '垂直主线 + 横向换岗并行，先补齐关键短板。'
  } else {
    profile.value.goalSuggestion = '先通过过渡岗位积累项目经验，再回到目标主线。'
  }
}

onMounted(async () => {
  loading.value = true
  errorMsg.value = ''
  try {
    await loadFavoriteCareer()
    await loadPathInfo()
  } catch (e) {
    errorMsg.value = `加载职业路径失败：${e?.message || '请检查后端服务'}`
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.career-full-path-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fbff 0%, #eef5ff 100%);
}
.path-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: #fff;
  border-bottom: 1px solid #e6ecff;
}
.path-header-inner {
  max-width: 1180px;
  margin: 0 auto;
  padding: 12px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.path-header-inner h1 {
  margin: 0;
  font-size: 20px;
  color: #1a2980;
}
.user-name {
  font-size: 13px;
  color: #667085;
}
.path-main {
  max-width: 1180px;
  margin: 0 auto;
  padding: 18px;
}
.panel {
  background: #fff;
  border: 1px solid #e6ecff;
  border-radius: 14px;
  padding: 14px;
  margin-bottom: 14px;
}
.panel-title {
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 12px;
}
.goal-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.goal-item {
  border: 1px solid #eef3ff;
  border-radius: 10px;
  padding: 10px 12px;
  background: #f9fbff;
}
.goal-item .k {
  color: #64748b;
  font-size: 12px;
}
.goal-item .v {
  margin-top: 4px;
  color: #0f172a;
  font-weight: 600;
}
.trend-row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}
.hint {
  margin: 8px 0 10px;
  color: #475569;
  font-size: 13px;
}
.chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}
.path-columns {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
.path-card {
  border: 1px solid #eef3ff;
  border-radius: 12px;
  padding: 12px;
  background: #f9fbff;
}
.path-card h3 {
  margin: 0;
  color: #1e293b;
}
.path-card .sub {
  margin: 4px 0 10px;
  color: #64748b;
  font-size: 12px;
}
.chain-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.chain-item {
  border: 1px solid #e1e9ff;
  border-radius: 10px;
  padding: 8px 10px;
  background: #fff;
}
.line {
  color: #0f172a;
  font-size: 13px;
  font-weight: 600;
}
.meta {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}
@media (max-width: 880px) {
  .goal-grid,
  .path-columns {
    grid-template-columns: 1fr;
  }
}
</style>
