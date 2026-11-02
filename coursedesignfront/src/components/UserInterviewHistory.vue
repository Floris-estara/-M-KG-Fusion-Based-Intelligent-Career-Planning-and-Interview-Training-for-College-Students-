<template>
  <div class="interview-history-page">
    <header class="history-header">
      <div class="header-content">
        <div class="header-left">
          <el-button :icon="ArrowLeft" circle class="back-btn" @click="goBack" />
          <div class="header-title">
            <h1>AI 面试记录</h1>
            <p>按本机账号保存最近 50 场，报告需在同浏览器查看</p>
          </div>
        </div>
        <div class="header-right">
          <el-button type="primary" :icon="ChatDotRound" @click="goMockInterview">
            去模拟面试
          </el-button>
        </div>
      </div>
    </header>

    <main class="history-main">
      <el-card shadow="hover" class="history-card">
        <el-table
          v-if="rows.length > 0"
          :data="rows"
          stripe
          style="width: 100%"
        >
          <el-table-column label="时间" min-width="160">
            <template #default="{ row }">
              {{ formatTime(row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column prop="interviewType" label="类型" width="100" />
          <el-table-column prop="targetPosition" label="目标岗位" min-width="140" show-overflow-tooltip />
          <el-table-column prop="personality" label="面试官风格" width="120" />
          <el-table-column label="得分" width="90" align="center">
            <template #default="{ row }">
              <span v-if="row.totalScore != null">{{ row.totalScore }}</span>
              <span v-else class="muted">—</span>
            </template>
          </el-table-column>
          <el-table-column label="题数 / 时长" width="120" align="center">
            <template #default="{ row }">
              {{ row.questionCount ?? '—' }} / {{ row.duration != null ? row.duration + ' 分' : '—' }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right" align="center">
            <template #default="{ row }">
              <el-button type="primary" link @click="openReport(row)">
                查看报告
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div v-else class="empty-wrap">
          <el-empty description="还没有 AI 面试记录">
            <el-button type="primary" @click="goMockInterview">开始一场面试</el-button>
          </el-empty>
        </div>
      </el-card>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, ChatDotRound } from '@element-plus/icons-vue'
import { listInterviewHistory } from '../utils/aiInterviewStorage.js'

const router = useRouter()
const rows = ref([])

const refresh = () => {
  rows.value = listInterviewHistory()
}

onMounted(() => {
  refresh()
})

const formatTime = (ts) => {
  if (ts == null) return '—'
  const d = new Date(typeof ts === 'number' ? ts : Number(ts))
  if (Number.isNaN(d.getTime())) return '—'
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const openReport = (row) => {
  if (!row?.sessionId) return
  router.push({
    path: '/userAIInterviewReport',
    query: {
      sessionId: row.sessionId,
      fromHistory: 'true'
    }
  })
}

const goBack = () => {
  router.back()
}

const goMockInterview = () => {
  router.push('/userMockInterview')
}
</script>

<style scoped>
.interview-history-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
}

.history-header {
  background: #fff;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.08);
  position: sticky;
  top: 0;
  z-index: 10;
}

.header-content {
  max-width: 1100px;
  margin: 0 auto;
  padding: 0 20px;
  height: 72px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.back-btn {
  flex-shrink: 0;
}

.header-title h1 {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 600;
  color: #1e293b;
}

.header-title p {
  margin: 4px 0 0;
  font-size: 0.85rem;
  color: #64748b;
}

.history-main {
  max-width: 1100px;
  margin: 0 auto;
  padding: 24px 20px 48px;
}

.history-card {
  border-radius: 12px;
}

.muted {
  color: #94a3b8;
}

.empty-wrap {
  padding: 24px 0 8px;
}
</style>
