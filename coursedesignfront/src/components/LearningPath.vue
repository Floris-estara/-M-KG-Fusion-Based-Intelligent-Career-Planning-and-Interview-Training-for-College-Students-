<template>
  <div class="learning-path-page">
    <div class="lp-header">
      <div class="lp-header-content">
        <el-button type="text" @click="goBack" class="lp-back"><el-icon><ArrowLeft /></el-icon> 返回</el-button>
        <h1 class="lp-title">学习路径</h1>
        <div class="lp-user"><el-avatar :size="32" /> {{ username }}</div>
      </div>
    </div>

    <main class="lp-container">
      <div v-if="loading" class="lp-loading">
        <el-icon class="lp-spinner"><Loading /></el-icon>
        <p>正在为你生成个性化学习路径...</p>
      </div>

      <div v-else-if="pathData" class="lp-overview">
        <div class="lp-career-info">
          <div class="lp-career-title">
            <h2>{{ pathData.careerName }}</h2>
            <span class="lp-match-badge">{{ pathData.matchScore }}% 匹配</span>
          </div>
          <div class="lp-career-meta">
            <span><el-icon><OfficeBuilding /></el-icon> {{ pathData.industry }}</span>
            <span><el-icon><Money /></el-icon> {{ pathData.salaryRange }}</span>
            <span class="lp-rl-score">RL评分: {{ rlScore }}</span>
          </div>
        </div>

        <div v-if="weakDimensions.length" class="lp-weak-alert">
          <span class="lp-alert-icon">⚠️</span>
          <div class="lp-alert-content">
            <strong>检测到短板维度</strong>
            <p>{{ weakDimensions.join('、') }}，系统已为你优先排序相关技能</p>
          </div>
        </div>

        <div class="lp-evidence-panel">
          <div class="lp-evidence-item">
            <div class="lp-evidence-label">职业目标</div>
            <div class="lp-evidence-value">{{ pathData.careerName }}</div>
          </div>
          <div class="lp-evidence-item">
            <div class="lp-evidence-label">行业趋势</div>
            <div class="lp-evidence-value">{{ getTrendText(pathData.matchScore) }}</div>
          </div>
          <div class="lp-evidence-item">
            <div class="lp-evidence-label">路径依据</div>
            <div class="lp-evidence-value">岗位画像 + 能力画像 + 弱项优先排序</div>
          </div>
          <div class="lp-evidence-item">
            <div class="lp-evidence-label">评估周期</div>
            <div class="lp-evidence-value">双周复评 + 面试后调参</div>
          </div>
        </div>

        <div v-if="pathNodes.length" class="lp-path-section">
          <div class="lp-section-header">
            <h3><el-icon><Reading /></el-icon> 个性化学习路径</h3>
            <span class="lp-badge">{{ pathNodes.length }} 个技能节点</span>
          </div>

          <div class="lp-nodes-list">
            <div v-for="(node, idx) in pathNodes" :key="idx" class="lp-node-card" :class="{ 'is-weak': node.isWeakPoint }">
              <div class="lp-node-header" @click="toggleNode(idx)">
                <div class="lp-node-left">
                  <div class="lp-node-badge" :class="{ weak: node.isWeakPoint }">{{ node.isWeakPoint ? '🔥' : idx + 1 }}</div>
                  <div class="lp-node-info">
                    <div class="lp-node-step-label">第 {{ idx + 1 }} 步 · {{ getNodeStageText(idx) }}</div>
                    <div class="lp-node-title-row">
                      <div class="lp-node-title">
                        {{ node.skillName }}
                        <el-tag v-if="node.isWeakPoint" type="warning" size="small" effect="light">短板优先</el-tag>
                      </div>
                      <div class="lp-node-category">{{ node.category || '通用技能' }}</div>
                    </div>
                    <p class="lp-node-desc">{{ node.description }}</p>
                    <div class="lp-node-meta-text">
                      <span class="lp-meta-pill">建议熟练度：{{ node.proficiency || '掌握' }}</span>
                      <span class="lp-meta-pill">学习方向：{{ getNodeStageText(idx) }}</span>
                      <span class="lp-meta-pill">资源数量：{{ node.resources.length }}</span>
                    </div>
                  </div>
                </div>
                <div class="lp-node-right">
                  <span class="lp-priority" :class="{ high: node.isWeakPoint }">权重 {{ node.priority.toFixed(1) }}</span>
                  <span class="lp-res-count">{{ getNodeActionText(idx) }}</span>
                  <el-icon class="lp-expand-icon" :class="{ open: expandedNodes.has(idx) }"><ArrowDown /></el-icon>
                </div>
              </div>

              <transition name="lp-expand">
                <div v-if="expandedNodes.has(idx)" class="lp-resources-panel">
                  <div class="lp-res-header">📚 推荐学习资源</div>
                  <div v-if="!node.resources.length" class="lp-no-resources"><p>暂无匹配资源</p></div>
                  <div v-else class="lp-res-grid">
                    <div v-for="(res, rIdx) in node.resources" :key="rIdx" class="lp-res-card" @click="openResource(res)">
                      <div class="lp-res-type-badge" :class="getResClass(res.resource_type)">{{ getResIcon(res.resource_type) }} {{ res.resource_type }}</div>
                      <div class="lp-res-content">
                        <div class="lp-res-title">{{ res.resource_name }}</div>
                        <div class="lp-res-desc">{{ res.description }}</div>
                      </div>
                      <el-button type="primary" size="small" round class="lp-learn-btn">学习</el-button>
                    </div>
                  </div>
                </div>
              </transition>
            </div>
          </div>
        </div>

        <div v-else class="lp-empty-path">
          <el-empty description="未生成学习路径"><el-button type="primary" @click="goBack">返回重新选择</el-button></el-empty>
        </div>
      </div>

      <div v-else class="lp-empty-state">
        <el-empty description="未找到学习路径"><template #image><div class="lp-empty-icon">📚</div></template><el-button type="primary" @click="goBack">返回职业匹配</el-button></el-empty>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ArrowLeft, ArrowDown, OfficeBuilding, Money, Reading, Loading } from '@element-plus/icons-vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const username = ref(localStorage.getItem('username') || '用户')
const userId = ref(Number(localStorage.getItem('userId')) || 0)
const loading = ref(true)
const pathData = ref(null)
const pathNodes = ref([])
const rlScore = ref(0)
const weakDimensions = ref([])
const expandedNodes = ref(new Set())

const goBack = () => {
  if (route.query.from === 'userhome') {
    router.push('/userhome')
    return
  }
  router.push('/usercareermatch')
}
const toggleNode = (idx) => {
  const s = new Set(expandedNodes.value)
  s.has(idx) ? s.delete(idx) : s.add(idx)
  expandedNodes.value = s
}
const getResIcon = (type) => ({ '视频课程': '🎬', '文章教程': '📄', '文档手册': '📖', '项目实战': '💻' })[type] || '📌'
const getResClass = (type) => ({ '视频课程': 'video', '文章教程': 'article', '文档手册': 'doc', '项目实战': 'project' })[type] || 'default'
const getNodeStageText = (idx) => {
  if (idx <= 1) return '基础构建'
  if (idx <= 4) return '能力提升'
  return '实战冲刺'
}
const getNodeActionText = (idx) => {
  const labels = ['立即开始', '建议本周完成', '建议本阶段完成']
  return labels[Math.min(idx, labels.length - 1)]
}
const getTrendText = (score) => {
  const s = Number(score || 0)
  if (s >= 80) return '岗位匹配高，建议走垂直晋升链'
  if (s >= 60) return '岗位匹配中，建议边补短板边投递'
  return '岗位匹配偏低，建议先走转岗过渡链'
}
const openResource = (res) => {
  if (res.resource_url) window.open(res.resource_url, '_blank')
  else ElMessage.warning('该资源暂无链接')
}

const toSearchUrl = (keyword) => `https://search.bilibili.com/all?keyword=${encodeURIComponent(keyword || '职业技能学习')}`
const normalizeNodeResources = (node, careerName) => {
  const raw = Array.isArray(node?.resources) ? node.resources : []
  const normalized = raw.map((r, i) => {
    const name = r?.resource_name || r?.name || r?.title || `${node.skillName}学习资源${i + 1}`
    const desc = r?.description || r?.desc || `围绕 ${node.skillName} 的实战学习资源`
    const type = r?.resource_type || r?.type || '学习资源'
    const url = r?.resource_url || r?.url || r?.link || toSearchUrl(`${careerName} ${node.skillName}`)
    return {
      resource_name: name,
      description: desc,
      resource_type: type,
      resource_url: url
    }
  })
  if (normalized.length > 0) return normalized
  // 没有资源时也提供可点兜底资源，避免“空点位”
  return [
    {
      resource_name: `${node.skillName} 入门实战`,
      description: `按岗位 ${careerName} 要求补齐 ${node.skillName}，建议先做1个小项目`,
      resource_type: '视频课程',
      resource_url: toSearchUrl(`${careerName} ${node.skillName} 教程`)
    },
    {
      resource_name: `${node.skillName} 面试题与项目复盘`,
      description: `结合岗位技能差距进行面试题训练与项目复盘`,
      resource_type: '文章教程',
      resource_url: toSearchUrl(`${node.skillName} 面试题 项目`)
    }
  ]
}

/** 与首页统一引擎一致：五维测评分驱动短板检测与路径权重 */
const loadDimScoreParams = () => {
  try {
    const u = localStorage.getItem('username') || ''
    const raw = localStorage.getItem(`assessment_dim_scores_${u}`)
    if (raw) {
      const arr = JSON.parse(raw)
      if (Array.isArray(arr) && arr.length >= 5) {
        const n = (i) => Math.min(100, Math.max(0, Number(arr[i]) || 0))
        return {
          professionalScore: n(0),
          communicationScore: n(1),
          learningScore: n(2),
          pressureScore: n(3),
          logicScore: n(4)
        }
      }
    }
  } catch {
    /* ignore */
  }
  return {
    professionalScore: 70,
    communicationScore: 70,
    learningScore: 70,
    pressureScore: 70,
    logicScore: 70
  }
}

const loadPath = async () => {
  loading.value = true
  try {
    const careerNameParam = decodeURIComponent((route.query.career_name || '').toString()).trim()
    const dim = loadDimScoreParams()
    let careerName = careerNameParam
    let matchScore = parseInt(String(route.query.match_score || 0), 10) || 0

    if (!careerName) {
      const favKey = `favorites_${username.value}`
      const favorites = JSON.parse(localStorage.getItem(favKey) || '[]')
      if (!favorites.length) {
        ElMessage.warning('请先在「职业匹配」收藏目标职业')
        loading.value = false
        return
      }
      const found = favorites[0]
      careerName = found.careerName
      matchScore = Number(found.matchScore || 0)
    }

    const uid = Number(userId.value)
    if (!uid) {
      ElMessage.warning('请先登录')
      loading.value = false
      return
    }

    pathData.value = {
      careerId: route.query.career_id ? parseInt(String(route.query.career_id), 10) : null,
      careerName,
      industry: '综合评估',
      salaryRange: '薪资面议',
      matchScore
    }

    // 必须用「职业名称 → careers 表 id」映射；match_id 不是 career_id，且 adaptivePath 为 POST，此前 GET 易失败
    const res = await axios.get('http://127.0.0.1:8080/adaptivePathByName', {
      params: {
        userId: uid,
        careerName,
        ...dim,
        topN: 15
      }
    })

    if ((res.data.code === 0 || res.data.code === 200) && res.data.data) {
      const data = res.data.data
      pathNodes.value = (data.pathNodes || []).map((n) => ({
        ...n,
        resources: normalizeNodeResources(n, careerName),
        priority: Number(n?.priority || 0)
      }))
      const n0 = pathNodes.value[0]
      rlScore.value = Math.round(Number(n0?.rlRewardScore) || 0)
      weakDimensions.value = Array.isArray(n0?.weakDimensions) ? [...n0.weakDimensions] : []
      const s = new Set()
      pathNodes.value.slice(0, 3).forEach((_, i) => s.add(i))
      expandedNodes.value = s
      if (pathNodes.value.length > 0) {
        ElMessage.success(`已为你生成 ${pathNodes.value.length} 个学习节点`)
      } else {
        ElMessage.warning('职业名称未匹配到课程库职位，或该职位暂无技能图谱数据，请尝试在职业库中选择相近岗位名称')
      }
    } else {
      ElMessage.error(res.data.msg || '生成学习路径失败')
    }
  } catch (e) {
    ElMessage.error('加载失败：' + (e?.message || String(e)))
  } finally {
    loading.value = false
  }
}

onMounted(loadPath)
</script>

<style scoped>
* { box-sizing: border-box; }
.learning-path-page { min-height: 100vh; background: linear-gradient(135deg, #f5f7fa 0%, #e8f4ff 100%); font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif; }
.lp-header { background: #fff; border-bottom: 1px solid #e8eaed; position: sticky; top: 0; z-index: 100; box-shadow: 0 2px 8px rgba(0,0,0,0.04); }
.lp-header-content { max-width: 1000px; margin: 0 auto; padding: 0 24px; height: 64px; display: flex; align-items: center; justify-content: space-between; }
.lp-back { color: #6b7280 !important; }
.lp-title { font-size: 20px; font-weight: 600; color: #1f2937; margin: 0; }
.lp-user { display: flex; align-items: center; gap: 8px; font-size: 14px; color: #6b7280; }
.lp-container { max-width: 1000px; margin: 0 auto; padding: 32px 24px; }
.lp-loading { text-align: center; padding: 80px 0; }
.lp-spinner { font-size: 48px; color: #6366f1; animation: spin 2s linear infinite; }
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
.lp-loading p { margin-top: 16px; font-size: 16px; color: #6b7280; }
.lp-career-info { margin-bottom: 24px; }
.lp-career-title { display: flex; align-items: center; gap: 12px; margin-bottom: 8px; }
.lp-career-title h2 { font-size: 22px; font-weight: 700; color: #1f2937; margin: 0; }
.lp-match-badge { font-size: 12px; padding: 4px 12px; border-radius: 100px; background: rgba(26,41,128,0.1); color: #1a2980; font-weight: 600; }
.lp-career-meta { display: flex; gap: 20px; font-size: 13px; color: #6b7280; }
.lp-career-meta span { display: flex; align-items: center; gap: 4px; }
.lp-rl-score { color: #1a2980; font-weight: 600; }
.lp-weak-alert { display: flex; align-items: flex-start; gap: 12px; padding: 16px 20px; background: rgba(26,41,128,0.08); border: 1px solid rgba(26,41,128,0.15); border-radius: 12px; margin-bottom: 24px; }
.lp-alert-icon { font-size: 20px; flex-shrink: 0; }
.lp-alert-content { flex: 1; }
.lp-alert-content strong { color: #1a2980; display: block; margin-bottom: 4px; }
.lp-alert-content p { font-size: 14px; color: #1a2980; margin: 0; }
.lp-section-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; }
.lp-section-header h3 { font-size: 18px; font-weight: 600; color: #1f2937; display: flex; align-items: center; gap: 8px; margin: 0; }
.lp-badge { font-size: 12px; padding: 4px 12px; border-radius: 100px; background: rgba(26,41,128,0.1); color: #1a2980; font-weight: 600; }
.lp-node-card { background: #fff; border: 1px solid #e5e7eb; border-radius: 12px; margin-bottom: 12px; overflow: hidden; transition: all 0.2s; }
.lp-node-card:hover { border-color: #1a2980; box-shadow: 0 4px 12px rgba(26,41,128,0.1); }
.lp-node-card.is-weak { background: rgba(26,41,128,0.04); border-color: rgba(26,41,128,0.2); }
.lp-node-header { padding: 16px 20px; display: flex; justify-content: space-between; align-items: center; cursor: pointer; }
.lp-node-left { display: flex; align-items: flex-start; gap: 14px; flex: 1; min-width: 0; }
.lp-node-badge { width: 36px; height: 36px; border-radius: 50%; background: linear-gradient(135deg, #1a2980, #26d0ce); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 14px; font-weight: 700; flex-shrink: 0; }
.lp-node-badge.weak { background: linear-gradient(135deg, #1a2980, #26d0ce); font-size: 18px; }
.lp-node-info { min-width: 0; }
.lp-node-title { font-size: 15px; font-weight: 600; color: #1f2937; margin-bottom: 4px; display: flex; align-items: center; gap: 8px; }
.lp-node-desc { font-size: 13px; color: #6b7280; margin: 0; }
.lp-node-right { display: flex; align-items: center; gap: 16px; flex-shrink: 0; }
.lp-priority { font-size: 11px; padding: 4px 10px; border-radius: 100px; background: rgba(26,41,128,0.12); color: #1a2980; font-weight: 600; }
.lp-priority.high { background: rgba(26,41,128,0.15); color: #1a2980; }
.lp-res-count { font-size: 12px; color: #6b7280; }
.lp-expand-icon { color: #9ca3af; transition: transform 0.3s; }
.lp-expand-icon.open { transform: rotate(180deg); }
.lp-resources-panel { background: #f9fafb; border-top: 1px solid #e5e7eb; padding: 16px 20px; }
.lp-res-header { font-size: 13px; font-weight: 600; color: #94a3b8; margin-bottom: 12px; }
.lp-no-resources { text-align: center; padding: 20px; color: #9ca3af; font-size: 13px; }
.lp-res-grid { display: grid; gap: 10px; }
.lp-res-card { display: flex; align-items: center; gap: 12px; padding: 12px 14px; background: #fff; border: 1px solid #e5e7eb; border-radius: 10px; cursor: pointer; transition: all 0.2s; }
.lp-res-card:hover { border-color: #1a2980; box-shadow: 0 2px 8px rgba(26,41,128,0.1); transform: translateX(4px); }
.lp-res-type-badge { font-size: 11px; font-weight: 600; padding: 4px 10px; border-radius: 100px; white-space: nowrap; flex-shrink: 0; }
.lp-res-type-badge.video { background: rgba(239,68,68,0.15); color: #f87171; }
.lp-res-type-badge.article { background: rgba(16,185,129,0.15); color: #34d399; }
.lp-res-type-badge.doc { background: rgba(59,130,246,0.15); color: #60a5fa; }
.lp-res-type-badge.project { background: rgba(245,158,11,0.15); color: #fbbf24; }
.lp-res-content { flex: 1; min-width: 0; }
.lp-res-title { font-size: 14px; font-weight: 500; color: #1f2937; margin-bottom: 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.lp-res-desc { font-size: 12px; color: #9ca3af; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.lp-learn-btn { flex-shrink: 0; }
.lp-empty-state, .lp-empty-path { padding: 80px 0; text-align: center; }
.lp-empty-icon { font-size: 64px; margin-bottom: 16px; }
.lp-expand-enter-active, .lp-expand-leave-active { transition: all 0.3s ease; overflow: hidden; }
.lp-expand-enter-from, .lp-expand-leave-to { opacity: 0; max-height: 0; }
.lp-expand-enter-to, .lp-expand-leave-from { opacity: 1; max-height: 1000px; }
@media (max-width: 768px) { .lp-career-header { flex-direction: column; gap: 16px; } .lp-scores { width: 100%; justify-content: space-around; } .lp-container { padding: 20px 16px; } }

/* ===== 视觉优化补丁（不改业务逻辑）===== */
.learning-path-page {
  background:
    radial-gradient(1200px 500px at 20% -10%, rgba(59, 130, 246, 0.14), transparent 60%),
    radial-gradient(900px 500px at 100% 0%, rgba(99, 102, 241, 0.12), transparent 55%),
    linear-gradient(180deg, #f7faff 0%, #f1f5ff 100%);
}

.lp-header {
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #e2e8f0;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.06);
}

.lp-title {
  font-size: 22px;
  letter-spacing: 0.5px;
}

.lp-container {
  max-width: 1080px;
}

.lp-overview {
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 16px 40px rgba(30, 41, 59, 0.08);
}

.lp-career-title h2 {
  font-size: 28px;
  font-weight: 800;
  color: #0f172a;
}

.lp-match-badge {
  padding: 6px 14px;
  font-size: 13px;
  background: linear-gradient(135deg, rgba(37, 99, 235, 0.16), rgba(14, 165, 233, 0.12));
  color: #1d4ed8;
}

.lp-career-meta {
  gap: 24px;
  font-size: 14px;
  color: #475569;
}

.lp-weak-alert {
  background: linear-gradient(135deg, rgba(255, 247, 237, 0.9), rgba(254, 242, 242, 0.9));
  border: 1px solid #fed7aa;
}

.lp-alert-content strong {
  color: #9a3412;
}

.lp-alert-content p {
  color: #c2410c;
}

.lp-node-card {
  border-radius: 14px;
  border-color: #dbe5f2;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.05);
}

.lp-node-card:hover {
  border-color: #93c5fd;
  box-shadow: 0 10px 24px rgba(37, 99, 235, 0.13);
  transform: translateY(-1px);
}

.lp-node-card.is-weak {
  background: linear-gradient(135deg, rgba(239, 246, 255, 0.92), rgba(238, 242, 255, 0.9));
  border-color: #93c5fd;
}

.lp-node-header {
  padding: 18px 22px;
  align-items: flex-start;
}

.lp-node-badge {
  width: 40px;
  height: 40px;
  box-shadow: 0 6px 12px rgba(26, 41, 128, 0.25);
}

.lp-node-title {
  font-size: 17px;
}

.lp-node-desc {
  font-size: 14px;
  line-height: 1.65;
  color: #475569;
}

.lp-node-meta-text {
  margin-top: 8px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.lp-meta-pill {
  font-size: 12px;
  color: #334155;
  padding: 4px 10px;
  border-radius: 999px;
  background: #eef2ff;
  border: 1px solid #dbeafe;
}

.lp-priority {
  font-size: 12px;
  padding: 6px 12px;
}

.lp-resources-panel {
  padding: 18px 22px;
  background: linear-gradient(180deg, #f8fbff 0%, #f8fafc 100%);
}

.lp-res-header {
  color: #475569;
  font-size: 14px;
}

.lp-res-card {
  border-radius: 12px;
  border-color: #dbe5f2;
  padding: 12px 12px 12px 14px;
}

.lp-res-card:hover {
  border-color: #60a5fa;
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.15);
}

.lp-res-title {
  font-size: 14px;
  font-weight: 600;
}

.lp-res-desc {
  white-space: normal;
  line-height: 1.5;
}

.lp-learn-btn {
  border-radius: 999px;
  padding: 7px 14px;
  font-weight: 600;
  box-shadow: 0 4px 10px rgba(59, 130, 246, 0.3);
}

@media (max-width: 768px) {
  .lp-overview {
    border-radius: 14px;
    padding: 14px;
  }
  .lp-career-title h2 {
    font-size: 22px;
  }
  .lp-node-header {
    padding: 14px;
  }
  .lp-node-right {
    gap: 8px;
  }
  .lp-evidence-panel {
    grid-template-columns: 1fr;
  }
}

/* ===== 强对比比赛风（覆盖前面样式）===== */
.learning-path-page {
  background:
    radial-gradient(1200px 520px at 10% -10%, rgba(38, 208, 206, 0.22), transparent 62%),
    radial-gradient(900px 460px at 100% -10%, rgba(26, 41, 128, 0.20), transparent 58%),
    linear-gradient(180deg, #eef4ff 0%, #f4f8ff 100%) !important;
}

.lp-header {
  background: #ffffff !important;
  border-bottom: 1px solid #dbe7ff !important;
  box-shadow: 0 6px 24px rgba(26, 41, 128, 0.10) !important;
}

.lp-title {
  color: #1a2980 !important;
  font-weight: 800 !important;
}

.lp-overview {
  background: #ffffff !important;
  border: 1px solid #d6e2ff !important;
  box-shadow: 0 20px 48px rgba(26, 41, 128, 0.10) !important;
}

.lp-career-title h2 {
  color: #1a2980 !important;
  font-size: 30px !important;
}

.lp-match-badge {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%) !important;
  color: #ffffff !important;
  border: none !important;
  font-weight: 700 !important;
}

.lp-career-meta,
.lp-career-meta span {
  color: #3f4b66 !important;
}

.lp-weak-alert {
  background: linear-gradient(135deg, #fff6eb 0%, #fff1f1 100%) !important;
  border: 1px solid #ffd6ae !important;
}

.lp-evidence-panel {
  margin: 0 0 18px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.lp-evidence-item {
  padding: 10px 12px;
  border: 1px solid #dbe7ff;
  border-radius: 10px;
  background: #f8fbff;
}

.lp-evidence-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 4px;
}

.lp-evidence-value {
  font-size: 14px;
  color: #1e293b;
  font-weight: 600;
}

.lp-node-card {
  background: #ffffff !important;
  border: 1px solid #d6e2ff !important;
  box-shadow: 0 10px 22px rgba(15, 23, 42, 0.06) !important;
}

.lp-node-card:hover {
  transform: translateY(-3px) !important;
  border-color: #7fb2ff !important;
  box-shadow: 0 16px 30px rgba(26, 41, 128, 0.16) !important;
}

.lp-node-card.is-weak {
  background: linear-gradient(135deg, #f3f8ff 0%, #eef7ff 100%) !important;
  border-color: #9dc3ff !important;
}

.lp-node-step-label {
  color: #1a2980 !important;
  font-weight: 700 !important;
}

.lp-node-connector-text {
  color: #6a7aa1 !important;
}

.lp-node-badge {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%) !important;
  box-shadow: 0 8px 16px rgba(26, 41, 128, 0.26) !important;
}

.lp-node-title {
  color: #0f172a !important;
  font-weight: 700 !important;
}

.lp-node-step-label {
  display: inline-block;
  font-size: 12px;
  line-height: 1;
  margin-bottom: 8px;
  color: #1a2980;
  background: #e8efff;
  border: 1px solid #c9d8ff;
  border-radius: 999px;
  padding: 5px 10px;
  font-weight: 700;
}

.lp-node-category {
  color: #f59e0b !important;
  font-weight: 700 !important;
}

.lp-node-desc {
  color: #4b5c7a !important;
}

.lp-meta-pill {
  background: #f4f8ff !important;
  border: 1px solid #d6e2ff !important;
  color: #334155 !important;
}

.lp-priority {
  background: #e9f0ff !important;
  color: #1a2980 !important;
  font-weight: 700 !important;
}

.lp-res-count {
  color: #74809c !important;
}

.lp-resources-panel {
  background: #f8fbff !important;
  border-top: 1px solid #dbe7ff !important;
}

.lp-res-header {
  color: #1a2980 !important;
  font-weight: 700 !important;
}

.lp-res-card {
  background: #ffffff !important;
  border: 1px solid #dce8ff !important;
  box-shadow: 0 4px 10px rgba(15, 23, 42, 0.04) !important;
}

.lp-res-card:hover {
  border-color: #6fa8ff !important;
  transform: translateY(-1px) !important;
  box-shadow: 0 10px 18px rgba(26, 41, 128, 0.14) !important;
}

.lp-res-title {
  color: #0f172a !important;
  font-weight: 700 !important;
}

.lp-res-desc {
  color: #64748b !important;
}

.lp-learn-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%) !important;
  border: none !important;
  color: #fff !important;
  font-weight: 700 !important;
}

.lp-section-header h3 {
  color: #1a2980 !important;
  font-weight: 800 !important;
}
</style>

