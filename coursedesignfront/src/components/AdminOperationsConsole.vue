<template>
  <div class="ops-console">
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">运营与排障看板</h1>
          <p class="page-subtitle">只读 · Node 画像表、测评会话、学习轨迹统一入口；报告台依赖 Node + GLM</p>
          <p class="page-meta">Operations · 详见「报告台 / 复评 / Node」Tab</p>
        </div>
        <el-button type="primary" size="large" :loading="loadingAll" @click="reloadAll">全部刷新</el-button>
      </div>
      <div class="header-stats">
        <div class="stat-item">
          <div class="stat-number">{{ graphRows.length }}</div>
          <div class="stat-label">画像行</div>
        </div>
        <div class="stat-item">
          <div class="stat-number">{{ assessmentRows.length }}</div>
          <div class="stat-label">测评行</div>
        </div>
        <div class="stat-item">
          <div class="stat-number">{{ traceRows.length }}</div>
          <div class="stat-label">轨迹行</div>
        </div>
        <div class="stat-item stat-item-wide">
          <div class="stat-label node-label">Node 基址</div>
          <div class="node-base">{{ nodeBase }}</div>
        </div>
      </div>
    </div>

    <el-card class="tabs-card" shadow="never">
    <el-tabs v-model="activeTab" class="ops-tabs" @tab-change="onTabChange">
      <el-tab-pane label="Node 画像摘要" name="graph">
        <el-alert type="info" show-icon :closable="false" class="ops-alert"
          title="数据来自 Spring 所连库中的 user_graph_portrait（与 Node server.js 写入表一致时才有数据）。"
        />
        <div class="toolbar">
          <span class="toolbar-label">条数</span>
          <el-input-number v-model="limits.graph" :min="10" :max="200" controls-position="right" />
          <el-button type="primary" @click="loadGraph">刷新列表</el-button>
        </div>
        <el-card shadow="never" class="ops-table-card">
        <el-table :data="graphRows" v-loading="loading.graph" stripe size="small" class="ops-table" empty-text="暂无记录或当前库无该表">
          <el-table-column prop="userId" label="用户ID" width="90" />
          <el-table-column prop="targetCareer" label="目标职业" min-width="120" show-overflow-tooltip />
          <el-table-column prop="targetCity" label="目标城市" width="110" show-overflow-tooltip />
          <el-table-column prop="skillGapScore" label="差距分" width="90" />
          <el-table-column prop="updatedAt" label="更新时间" width="170" />
        </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="测评会话审计" name="assess">
        <div class="toolbar">
          <span class="toolbar-label">用户 ID</span>
          <el-input-number v-model="filterUserId" :min="0" :max="999999999" controls-position="right" />
          <span class="hint">0 = 不限</span>
          <span class="toolbar-label">条数</span>
          <el-input-number v-model="limits.assess" :min="10" :max="200" controls-position="right" />
          <el-button type="primary" @click="loadAssessments">查询</el-button>
        </div>
        <el-card shadow="never" class="ops-table-card">
        <el-table :data="assessmentRows" v-loading="loading.assess" stripe size="small" class="ops-table" empty-text="暂无测评记录">
          <el-table-column prop="assessmentId" label="测评ID" width="100" />
          <el-table-column prop="userId" label="用户ID" width="90" />
          <el-table-column prop="username" label="用户名" width="120" show-overflow-tooltip />
          <el-table-column prop="assessmentType" label="类型" width="140" show-overflow-tooltip />
          <el-table-column prop="assessmentStatus" label="状态" width="100" />
          <el-table-column prop="startTime" label="开始" width="160" />
          <el-table-column prop="endTime" label="结束" width="160" />
        </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="学习轨迹 / 调参" name="trace">
        <el-alert type="warning" show-icon :closable="false" class="ops-alert"
          title="learning_trace 由学习计划进度、引擎与部分 auto-tune-plan 调用写入；metaJson 可含弱项维度等扩展字段。"
        />
        <div class="toolbar">
          <span class="toolbar-label">用户 ID</span>
          <el-input-number v-model="filterUserId" :min="0" :max="999999999" controls-position="right" />
          <span class="hint">0 = 不限</span>
          <span class="toolbar-label">条数</span>
          <el-input-number v-model="limits.trace" :min="10" :max="200" controls-position="right" />
          <el-button type="primary" @click="loadTraces">查询</el-button>
        </div>
        <el-card shadow="never" class="ops-table-card">
        <el-table :data="traceRows" v-loading="loading.trace" stripe size="small" class="ops-table" empty-text="暂无轨迹">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="userId" label="用户" width="90" />
          <el-table-column prop="planId" label="计划" width="90" />
          <el-table-column prop="eventType" label="事件类型" width="140" show-overflow-tooltip />
          <el-table-column prop="taskTitle" label="任务标题" min-width="140" show-overflow-tooltip />
          <el-table-column prop="progress" label="进度" width="80" />
          <el-table-column prop="createdAt" label="时间" width="170" />
          <el-table-column label="meta" min-width="200">
            <template #default="{ row }">
              <span class="mono-clip">{{ clipJson(row.metaJson) }}</span>
            </template>
          </el-table-column>
        </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="报告台 / 复评 / Node" name="docs">
        <el-card shadow="never" class="ops-doc-card">
        <el-descriptions title="用户侧能力与依赖" :column="1" border>
          <el-descriptions-item label="职业生涯报告台 (/task)">
            一键生成报告调用 Node <code>POST /api/portrait/generate-report</code>（智谱 GLM），超时需适当放大；导出多为浏览器端生成。
          </el-descriptions-item>
          <el-descriptions-item label="Node 服务">
            默认 <code>{{ nodeBase }}</code>，环境变量 <code>VITE_NODE_AI_BASE</code> 可覆盖。
          </el-descriptions-item>
          <el-descriptions-item label="月度复评 (ReviewComment)">
            会话与部分草稿在浏览器 <code>localStorage</code>（如 reviewReports）；落库以 Spring <code>/api/review/*</code> 为准。本看板不提供历史复评 SQL 列表，如需可后续加表审计。
          </el-descriptions-item>
          <el-descriptions-item label="快速测评">
            写入 <code>user_assessment</code>，可在「测评会话审计」Tab 按类型筛选查看。
          </el-descriptions-item>
        </el-descriptions>
        <div class="toolbar doc-toolbar">
          <el-button type="primary" plain @click="probeNode">探测 Node（dataset-audit）</el-button>
        </div>
        <el-input v-model="nodeProbeResult" type="textarea" :rows="8" readonly class="probe-json" placeholder="点击探测后显示 JSON 摘要或错误信息" />
        </el-card>
      </el-tab-pane>
    </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { API_BASE } from '../config/api.js'

const API = API_BASE
const nodeBase = String(import.meta.env.VITE_NODE_AI_BASE || 'http://127.0.0.1:3000').replace(/\/$/, '')

const activeTab = ref('graph')
const filterUserId = ref(0)
const limits = reactive({ graph: 80, assess: 50, trace: 80 })
const loading = reactive({ graph: false, assess: false, trace: false })
const loadingAll = computed(() => loading.graph || loading.assess || loading.trace)

const graphRows = ref([])
const assessmentRows = ref([])
const traceRows = ref([])
const nodeProbeResult = ref('')

const uidParam = () => {
  const v = Number(filterUserId.value)
  return v > 0 ? v : undefined
}

const loadGraph = async () => {
  loading.graph = true
  try {
    const { data } = await axios.get(`${API}/admin/graphPortraits`, { params: { limit: limits.graph } })
    if (data.code !== 0) throw new Error(data.msg || '请求失败')
    graphRows.value = data.data || []
  } catch (e) {
    ElMessage.error(e.message || '加载失败')
    graphRows.value = []
  } finally {
    loading.graph = false
  }
}

const loadAssessments = async () => {
  loading.assess = true
  try {
    const params = { limit: limits.assess }
    const u = uidParam()
    if (u) params.userId = u
    const { data } = await axios.get(`${API}/admin/recentAssessments`, { params })
    if (data.code !== 0) throw new Error(data.msg || '请求失败')
    assessmentRows.value = data.data || []
  } catch (e) {
    ElMessage.error(e.message || '加载失败')
    assessmentRows.value = []
  } finally {
    loading.assess = false
  }
}

const loadTraces = async () => {
  loading.trace = true
  try {
    const params = { limit: limits.trace }
    const u = uidParam()
    if (u) params.userId = u
    const { data } = await axios.get(`${API}/admin/learningTraces`, { params })
    if (data.code !== 0) throw new Error(data.msg || '请求失败')
    traceRows.value = data.data || []
  } catch (e) {
    ElMessage.error(e.message || '加载失败')
    traceRows.value = []
  } finally {
    loading.trace = false
  }
}

const reloadAll = async () => {
  await Promise.all([loadGraph(), loadAssessments(), loadTraces()])
  ElMessage.success('已刷新')
}

const onTabChange = (name) => {
  if (name === 'graph' && !graphRows.value.length) loadGraph()
  if (name === 'assess' && !assessmentRows.value.length) loadAssessments()
  if (name === 'trace' && !traceRows.value.length) loadTraces()
}

const clipJson = (s) => {
  if (s == null || s === '') return '—'
  const t = String(s)
  return t.length > 160 ? `${t.slice(0, 160)}…` : t
}

const probeNode = async () => {
  nodeProbeResult.value = '请求中…'
  try {
    const { data } = await axios.get(`${nodeBase}/api/quality/dataset-audit`, { timeout: 12000 })
    nodeProbeResult.value = JSON.stringify(data, null, 2)
  } catch (e) {
    nodeProbeResult.value = `Node 探测失败：${e.message || e}\n请确认已执行 node server.js 且端口与 VITE_NODE_AI_BASE 一致。`
  }
}

loadGraph()
</script>

<style scoped>
.ops-console {
  padding: 0 0 24px;
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
}

.header-container {
  background: linear-gradient(135deg, #36d1dc 0%, #5b86e5 100%);
  border-radius: 16px;
  padding: 28px 32px;
  margin-bottom: 24px;
  color: #fff;
  box-shadow: 0 8px 32px rgba(102, 126, 234, 0.28);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.title-section .page-title {
  margin: 0 0 8px;
  font-size: 26px;
  font-weight: 700;
  color: #fff;
}

.title-section .page-subtitle {
  margin: 0;
  font-size: 15px;
  opacity: 0.92;
  max-width: 720px;
  line-height: 1.55;
}

.page-meta {
  margin: 8px 0 0;
  font-size: 12px;
  opacity: 0.85;
}

.header-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.stat-item {
  text-align: center;
  background: rgba(255, 255, 255, 0.14);
  padding: 14px 20px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  min-width: 100px;
}

.stat-item-wide {
  flex: 1;
  min-width: 220px;
  text-align: left;
}

.stat-number {
  font-size: 26px;
  font-weight: 700;
  color: #fff;
}

.stat-label {
  margin-top: 4px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.88);
}

.node-label {
  margin-top: 0;
}

.node-base {
  margin-top: 6px;
  font-family: ui-monospace, Menlo, monospace;
  font-size: 11px;
  word-break: break-all;
  color: rgba(255, 255, 255, 0.95);
  line-height: 1.4;
}

.tabs-card {
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.tabs-card :deep(.el-card__body) {
  padding: 16px 20px 20px;
}

.ops-tabs :deep(.el-tabs__header) {
  margin: 0 0 16px;
}

.ops-tabs :deep(.el-tabs__item) {
  font-weight: 600;
  font-size: 14px;
}

.ops-tabs :deep(.el-tabs__active-bar) {
  height: 3px;
  border-radius: 2px;
  background: linear-gradient(90deg, #36d1dc, #5b86e5);
}

.ops-alert {
  margin-bottom: 14px;
  border-radius: 12px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.toolbar-label {
  font-size: 12px;
  font-weight: 600;
  color: #606266;
}

.hint {
  font-size: 12px;
  color: #909399;
}

.ops-table-card {
  border-radius: 16px;
  border: 1px solid rgba(226, 232, 240, 0.95);
  overflow: hidden;
}

.ops-table-card :deep(.el-card__body) {
  padding: 0;
}

.ops-table :deep(th.el-table__cell) {
  background: #f8f9fa !important;
  color: #333;
  font-weight: 600;
  font-size: 12px;
}

.ops-table :deep(.el-table__row:hover > td.el-table__cell) {
  background: #f0f9ff !important;
}

.mono-clip {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px;
  color: #606266;
  line-height: 1.4;
}

.ops-doc-card {
  border-radius: 12px;
  border: 1px solid #ebeef5;
}

.doc-toolbar {
  margin-top: 8px;
}

.probe-json :deep(.el-textarea__inner) {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  line-height: 1.45;
  border-radius: 12px;
  background: #0f172a !important;
  color: #e2e8f0 !important;
  border-color: #334155 !important;
}
</style>
