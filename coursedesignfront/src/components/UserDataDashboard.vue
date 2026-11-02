<template>
  <div class="dashboard-page">
    <header class="dashboard-header">
      <div class="header-content">
        <el-button @click="goBack" :icon="ArrowLeft" circle class="back-btn" />
        <div class="header-title">
          <h1>个人数据看板</h1>
          <p>技能 · 学习 · 面试 可视化</p>
        </div>
      </div>
    </header>

    <main class="dashboard-main" v-loading="loading">
      <template v-if="!loading && !error">
        <!-- 概览卡片 -->
        <section class="overview-cards">
          <div class="stat-card interview-card">
            <div class="stat-icon"><el-icon><VideoPlay /></el-icon></div>
            <div class="stat-info">
              <span class="stat-value">{{ stats.interviewStats?.totalCount ?? 0 }}</span>
              <span class="stat-label">面试场次</span>
            </div>
            <div class="stat-extra">平均 {{ stats.interviewStats?.avgScore ?? '-' }} 分</div>
          </div>
          <div class="stat-card learn-card">
            <div class="stat-icon"><el-icon><Reading /></el-icon></div>
            <div class="stat-info">
              <span class="stat-value">{{ stats.learnStats?.totalCount ?? 0 }}</span>
              <span class="stat-label">学习计划</span>
            </div>
            <div class="stat-extra">完成率 {{ stats.learnStats?.avgProgress ?? 0 }}%</div>
          </div>
          <div class="stat-card career-card">
            <div class="stat-icon"><el-icon><Briefcase /></el-icon></div>
            <div class="stat-info">
              <span class="stat-value">{{ stats.careerStats?.matchCount ?? 0 }}</span>
              <span class="stat-label">职业匹配</span>
            </div>
            <div class="stat-extra">{{ stats.careerStats?.skillGapCount ?? 0 }} 项待提升</div>
          </div>
        </section>

        <!-- 图表区域 -->
        <section class="charts-section">
          <el-row :gutter="20">
            <!-- 技能雷达图 -->
            <el-col :xs="24" :md="12">
              <el-card class="chart-card" shadow="hover">
                <template #header>
                  <h3><el-icon><Aim /></el-icon> 能力雷达</h3>
                </template>
                <div ref="radarRef" class="chart-container"></div>
              </el-card>
            </el-col>
            <!-- 面试成绩趋势 -->
            <el-col :xs="24" :md="12">
              <el-card class="chart-card" shadow="hover">
                <template #header>
                  <h3><el-icon><TrendCharts /></el-icon> 面试成绩趋势</h3>
                </template>
                <div ref="lineRef" class="chart-container"></div>
              </el-card>
            </el-col>
            <!-- 学习计划进度 -->
            <el-col :xs="24" :md="12">
              <el-card class="chart-card" shadow="hover">
                <template #header>
                  <h3><el-icon><List /></el-icon> 学习计划进度</h3>
                </template>
                <div ref="barRef" class="chart-container"></div>
              </el-card>
            </el-col>
            <!-- 面试类型分布 -->
            <el-col :xs="24" :md="12">
              <el-card class="chart-card" shadow="hover">
                <template #header>
                  <h3><el-icon><PieChart /></el-icon> 面试类型分布</h3>
                </template>
                <div ref="pieRef" class="chart-container"></div>
              </el-card>
            </el-col>
          </el-row>
        </section>
      </template>

      <div v-else-if="error" class="error-state">
        <el-empty :description="error">
          <el-button type="primary" @click="loadData">重试</el-button>
        </el-empty>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, VideoPlay, Reading, Briefcase, Aim, TrendCharts, List, PieChart } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import axios from 'axios'

const router = useRouter()
const BASE_URL = 'http://localhost:8080'

const loading = ref(true)
const error = ref('')
const stats = ref({})
const radarRef = ref(null)
const lineRef = ref(null)
const barRef = ref(null)
const pieRef = ref(null)
let radarChart = null
let lineChart = null
let barChart = null
let pieChart = null

const goBack = () => router.push('/userHome')

const loadData = async () => {
  const userId = localStorage.getItem('userId')
  if (!userId) {
    error.value = '请先登录'
    loading.value = false
    return
  }
  loading.value = true
  error.value = ''
  try {
    const res = await axios.get(`${BASE_URL}/user/stats/dashboard`, { params: { userId } })
    if (res.data?.code === 0 || res.data?.code === 200) {
      const data = res.data.data || res.data
      stats.value = data
      if (data?.error) {
        error.value = data.error
      } else {
        await nextTick()
        initCharts()
      }
    } else {
      error.value = res.data?.msg || '加载失败'
    }
  } catch (e) {
    error.value = e.message || '网络错误，请检查后端服务'
    ElMessage.error(error.value)
  } finally {
    loading.value = false
  }
}

const initCharts = () => {
  initRadar()
  initLine()
  initBar()
  initPie()
}

const initRadar = () => {
  if (!radarRef.value) return
  radarChart = echarts.init(radarRef.value)
  const radar = stats.value.skillRadar || []
  const indicators = radar.map(r => ({ name: r.dimension, max: 100 }))
  const values = radar.map(r => r.value)
  radarChart.setOption({
    tooltip: {},
    radar: {
      indicator: indicators.length ? indicators : [
        { name: '技术能力', max: 100 },
        { name: '沟通表达', max: 100 },
        { name: '逻辑思维', max: 100 },
        { name: '专业知识', max: 100 },
        { name: '学习能力', max: 100 },
        { name: '职业规划', max: 100 }
      ],
      splitArea: { areaStyle: { color: ['rgba(26,41,128,0.05)', 'rgba(38,208,206,0.05)'] } },
      axisLine: { lineStyle: { color: 'rgba(26,41,128,0.3)' } },
      splitLine: { lineStyle: { color: 'rgba(26,41,128,0.2)' } }
    },
    series: [{
      type: 'radar',
      data: [{
        value: values.length ? values : [60, 65, 70, 55, 75, 60],
        name: '能力评估',
        areaStyle: { color: 'rgba(26,41,128,0.3)' },
        lineStyle: { color: '#1a2980' },
        itemStyle: { color: '#26d0ce' }
      }]
    }]
  })
}

const initLine = () => {
  if (!lineRef.value) return
  lineChart = echarts.init(lineRef.value)
  const trend = stats.value.interviewStats?.scoreTrend || []
  const dates = trend.map(t => t.date)
  const scores = trend.map(t => t.score)
  lineChart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: dates.length ? dates : ['暂无数据'], boundaryGap: false },
    yAxis: { type: 'value', min: 0, max: 100, axisLabel: { formatter: '{value}分' } },
    series: [{
      type: 'line',
      data: scores.length ? scores : [0],
      smooth: true,
      areaStyle: { color: 'rgba(26,41,128,0.2)' },
      lineStyle: { color: '#1a2980' },
      itemStyle: { color: '#26d0ce' }
    }]
  })
}

const initBar = () => {
  if (!barRef.value) return
  barChart = echarts.init(barRef.value)
  const plans = stats.value.learnStats?.planProgress || []
  const names = plans.map(p => (p.name || '未命名').slice(0, 8))
  const progresses = plans.map(p => p.progress ?? 0)
  barChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '15%', right: '5%', bottom: '15%', top: '10%' },
    xAxis: { type: 'category', data: names.length ? names : ['暂无数据'], axisLabel: { rotate: 30 } },
    yAxis: { type: 'value', min: 0, max: 100, axisLabel: { formatter: '{value}%' } },
    series: [{
      type: 'bar',
      data: progresses.length ? progresses : [0],
      itemStyle: {
        color: {
          type: 'linear',
          x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: '#1a2980' },
            { offset: 1, color: '#26d0ce' }
          ]
        }
      }
    }]
  })
}

const initPie = () => {
  if (!pieRef.value) return
  pieChart = echarts.init(pieRef.value)
  const dist = stats.value.interviewStats?.typeDistribution || {}
  const data = Object.entries(dist).map(([name, value]) => ({ name, value }))
  pieChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', right: 10, top: 'center' },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['40%', '50%'],
      data: data.length ? data : [{ name: '暂无数据', value: 1 }],
      itemStyle: {
        borderRadius: 8,
        borderColor: '#fff',
        borderWidth: 2
      },
      color: ['#1a2980', '#26d0ce', '#ff9a3c', '#67c23a', '#e6a23c']
    }]
  })
}

const handleResize = () => {
  radarChart?.resize()
  lineChart?.resize()
  barChart?.resize()
  pieChart?.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  radarChart?.dispose()
  lineChart?.dispose()
  barChart?.dispose()
  pieChart?.dispose()
})
</script>

<style scoped>
.dashboard-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
}

.dashboard-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0,0,0,0.1);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 16px 20px;
  display: flex;
  align-items: center;
  gap: 16px;
}

.back-btn {
  border: 1px solid #e4e7ed;
  color: #606266;
}

.back-btn:hover {
  color: #1a2980;
  border-color: #1a2980;
}

.header-title h1 {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.header-title p {
  margin: 4px 0 0 0;
  font-size: 14px;
  color: #666;
}

.dashboard-main {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px 20px 80px;
}

.overview-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.stat-card {
  background: white;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.08);
  display: flex;
  align-items: center;
  gap: 16px;
  transition: transform 0.3s;
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}

.interview-card .stat-icon { background: linear-gradient(135deg, rgba(26,41,128,0.15), rgba(38,208,206,0.15)); color: #1a2980; }
.learn-card .stat-icon { background: linear-gradient(135deg, rgba(103,194,58,0.15), rgba(38,208,206,0.15)); color: #67c23a; }
.career-card .stat-icon { background: linear-gradient(135deg, rgba(255,154,60,0.15), rgba(26,41,128,0.15)); color: #ff9a3c; }

.stat-info {
  flex: 1;
}

.stat-value {
  display: block;
  font-size: 24px;
  font-weight: 700;
  color: #333;
}

.stat-label {
  font-size: 13px;
  color: #666;
}

.stat-extra {
  font-size: 12px;
  color: #999;
}

.charts-section {
  margin-top: 24px;
}

.chart-card {
  border-radius: 16px;
  margin-bottom: 20px;
}

.chart-card :deep(.el-card__header) {
  font-weight: 600;
  color: #333;
}

.chart-card h3 {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.chart-container {
  width: 100%;
  height: 280px;
}

.error-state {
  padding: 60px 20px;
  text-align: center;
}

@media (max-width: 768px) {
  .chart-container { height: 240px; }
}
</style>
