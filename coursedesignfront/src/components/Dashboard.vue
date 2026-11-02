<template>
  <div class="dashboard-container">
    <!-- 与 UserCareer / 用户账号等管理页一致的顶栏 + 指标 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon class="page-title-icon"><Odometer /></el-icon>
            系统仪表盘
          </h1>
          <p class="page-subtitle">{{ currentDate }} · 数据来自业务库聚合接口</p>
          <p v-if="lastRefreshText" class="page-meta">上次刷新：{{ lastRefreshText }}</p>
        </div>
        <div class="header-right">
          <el-button type="primary" size="large" :icon="Refresh" @click="refreshData">刷新数据</el-button>
        </div>
      </div>
      <div class="header-stats">
        <div class="stat-item">
          <div class="stat-number">{{ stats.totalUsers }}</div>
          <div class="stat-label">总用户数</div>
          <div class="stat-hint" :class="weekTrendClass(stats.newUserWeekOverWeekPercent)">
            近{{ trendDays }}日注册环比 {{ formatWeekPercentPlain(stats.newUserWeekOverWeekPercent) }}
          </div>
        </div>
        <div class="stat-item">
          <div class="stat-number">{{ stats.totalAssessments }}</div>
          <div class="stat-label">测评记录</div>
          <div class="stat-hint muted">全库累计</div>
        </div>
        <div class="stat-item">
          <div class="stat-number">{{ stats.totalMatches }}</div>
          <div class="stat-label">职业匹配</div>
          <div class="stat-hint muted">全库累计</div>
        </div>
        <div class="stat-item">
          <div class="stat-number">{{ stats.totalInterviews }}</div>
          <div class="stat-label">模拟面试</div>
          <div class="stat-hint muted">全库累计</div>
        </div>
      </div>
    </div>

    <div class="charts-section">
      <el-card class="panel-card panel-card-wide" shadow="never">
        <div class="card-header">
          <div class="header-left">
            <div class="header-icon user-icon">
              <el-icon><TrendCharts /></el-icon>
            </div>
            <div>
              <h3 class="card-title">近 {{ trendDays }} 日用户注册</h3>
              <p class="card-subtitle">按注册时间统计 · 本段合计 <strong class="accent-num">{{ trendRegisterSum }}</strong> 人 · 环比 {{ formatWeekPercentPlain(stats.newUserWeekOverWeekPercent) }}</p>
            </div>
          </div>
        </div>
        <div ref="userTrendChart" class="chart-body chart-body-tall"></div>
      </el-card>

      <el-card class="panel-card" shadow="never">
        <div class="card-header">
          <div class="header-left">
            <div class="header-icon career-icon">
              <el-icon><PieChart /></el-icon>
            </div>
            <div>
              <h3 class="card-title">职业 / 岗位分布</h3>
              <p class="card-subtitle">匹配库聚合 · 共 {{ careerPieTotal }} 条</p>
            </div>
          </div>
        </div>
        <div ref="careerPieChart" class="chart-body"></div>
      </el-card>

      <el-card class="panel-card" shadow="never">
        <div class="card-header">
          <div class="header-left">
            <div class="header-icon assess-icon">
              <el-icon><TrendCharts /></el-icon>
            </div>
            <div>
              <h3 class="card-title">近 {{ trendDays }} 日业务动态</h3>
              <p class="card-subtitle">测评 / 职业匹配 / 模拟面试 · 本段合计 <strong class="accent-num">{{ activityTotalSum }}</strong> 条次</p>
            </div>
          </div>
        </div>
        <div ref="assessmentTrendChart" class="chart-body"></div>
      </el-card>
    </div>

    <div class="users-section">
      <el-card class="panel-card" shadow="never">
        <div class="card-header simple">
          <div class="header-left">
            <div class="header-icon new-icon">
              <el-icon><UserFilled /></el-icon>
            </div>
            <div>
              <h3 class="card-title">最新注册</h3>
              <p class="card-subtitle">最近加入的用户</p>
            </div>
          </div>
        </div>
        <div class="user-list">
          <div v-for="user in recentUsers" :key="user.user_id" class="user-row">
            <el-avatar :src="getAvatarUrl(user.avatar)" :size="42">
              {{ user.username?.charAt(0) }}
            </el-avatar>
            <div class="user-info">
              <div class="user-name">{{ user.username }}</div>
              <div class="user-meta">{{ formatTime(user.create_time) }}</div>
            </div>
            <el-tag size="small" :type="user.role === '管理员' ? 'danger' : 'primary'" effect="plain">
              {{ user.role || '用户' }}
            </el-tag>
          </div>
        </div>
      </el-card>

      <el-card class="panel-card" shadow="never">
        <div class="card-header simple">
          <div class="header-left">
            <div class="header-icon active-icon">
              <el-icon><Odometer /></el-icon>
            </div>
            <div>
              <h3 class="card-title">测评活跃 Top</h3>
              <p class="card-subtitle">按 user_assessment 条数</p>
            </div>
          </div>
        </div>
        <div class="active-list">
          <div v-for="(user, index) in activeUsers" :key="user.user_id" class="active-row">
            <div class="rank-badge" :class="'rank-' + (index + 1)">{{ index + 1 }}</div>
            <el-avatar :src="getAvatarUrl(user.avatar)" :size="38">
              {{ user.username?.charAt(0) }}
            </el-avatar>
            <div class="user-info">
              <div class="user-name">{{ user.username }}</div>
              <div class="user-stats">
                <span>{{ user.assessmentCount }} 条测评</span>
              </div>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <el-card class="panel-card quick-actions-card" shadow="never">
      <template #header>
        <span class="quick-actions-title">快捷入口</span>
      </template>
      <div class="quick-actions">
        <div class="action-item" @click="goToPath('/users/accounts')">
          <div class="action-icon">
            <el-icon :size="24"><User /></el-icon>
          </div>
          <span>用户账号</span>
        </div>
        <div class="action-item" @click="goToPath('/operations')">
          <div class="action-icon">
            <el-icon :size="24"><Odometer /></el-icon>
          </div>
          <span>运营看板</span>
        </div>
        <div class="action-item" @click="goToPath('/careers/user-assessment')">
          <div class="action-icon">
            <el-icon :size="24"><Document /></el-icon>
          </div>
          <span>测评管理</span>
        </div>
        <div class="action-item" @click="goToPath('/careers/user-career')">
          <div class="action-icon">
            <el-icon :size="24"><Briefcase /></el-icon>
          </div>
          <span>职业匹配</span>
        </div>
        <div class="action-item" @click="goToPath('/interviews')">
          <div class="action-icon">
            <el-icon :size="24"><VideoCamera /></el-icon>
          </div>
          <span>面试管理</span>
        </div>
        <div class="action-item" @click="goToPath('/resource/career')">
          <div class="action-icon">
            <el-icon :size="24"><Setting /></el-icon>
          </div>
          <span>资源管理</span>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import * as echarts from 'echarts'
import {
  User, Document, Briefcase, VideoCamera, TrendCharts, PieChart,
  Odometer, UserFilled, Refresh, Setting
} from '@element-plus/icons-vue'
import { API_BASE } from '../config/api.js'

const router = useRouter()
const API = API_BASE

const currentDate = ref('')
const lastRefreshText = ref('')

// 统计数据（与 GET /admin/dashboardStats 对齐）
const stats = ref({
  totalUsers: 0,
  totalAssessments: 0,
  totalMatches: 0,
  totalInterviews: 0,
  newUserWeekOverWeekPercent: 0,
  trendDays: 30,
  registerByDay: [],
  assessmentByDay: [],
  careerMatchByDay: [],
  interviewByDay: [],
  newUsersLast7Days: [],
  assessmentsLast7Days: [],
  careerDistribution: [],
  topUsersByAssessment: []
})

const trendDays = computed(() => {
  const n = Number(stats.value.trendDays) || 30
  return n > 0 && n <= 90 ? n : 30
})

const trendRegisterSum = computed(() =>
  (stats.value.registerByDay?.length
    ? stats.value.registerByDay
    : stats.value.newUsersLast7Days || []
  ).reduce((a, b) => a + (Number(b) || 0), 0)
)

const activityTotalSum = computed(() => {
  const n = trendDays.value
  const sumArr = (arr) =>
    (arr || []).slice(0, n).reduce((a, b) => a + (Number(b) || 0), 0)
  return (
    sumArr(stats.value.assessmentByDay?.length ? stats.value.assessmentByDay : stats.value.assessmentsLast7Days) +
    sumArr(stats.value.careerMatchByDay) +
    sumArr(stats.value.interviewByDay)
  )
})

const careerPieTotal = computed(() => {
  const raw = stats.value.careerDistribution || []
  return raw.reduce((s, r) => s + (Number(r.value) || 0), 0)
})

const formatWeekPercentPlain = (pct) => {
  const n = Number(pct)
  if (Number.isNaN(n)) return '—'
  return `${n > 0 ? '+' : ''}${n}%`
}

// 活跃用户
const activeUsers = ref([])

// 最新用户
const recentUsers = ref([])

// 图表实例
let userTrendChartInstance = null
let careerPieChartInstance = null
let assessmentTrendChartInstance = null

// 图表DOM引用
const userTrendChart = ref(null)
const careerPieChart = ref(null)
const assessmentTrendChart = ref(null)

const weekTrendClass = (pct) => {
  const n = Number(pct)
  if (n > 0) return 'success'
  if (n < 0) return 'danger'
  return 'muted'
}

// 获取头像URL
const getAvatarUrl = (avatarPath) => {
  if (!avatarPath) return ''
  if (avatarPath.startsWith('http')) return avatarPath
  return `${API}${avatarPath}`
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return '-'
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))

  if (days === 0) return '今天'
  if (days === 1) return '昨天'
  if (days < 7) return `${days}天前`
  return date.toLocaleDateString('zh-CN')
}

// 路由跳转
const goToPath = (path) => {
  router.push(path)
}

// 加载统计数据（聚合接口）
const loadStats = async () => {
  try {
    const { data } = await axios.get(`${API}/admin/dashboardStats`)
    if (data.code !== 0) return
    const d = data.data || {}
    stats.value.totalUsers = Number(d.totalUsers) || 0
    stats.value.totalAssessments = Number(d.totalAssessments) || 0
    stats.value.totalMatches = Number(d.totalMatches) || 0
    stats.value.totalInterviews = Number(d.totalInterviews) || 0
    stats.value.newUserWeekOverWeekPercent = d.newUserWeekOverWeekPercent ?? 0
    const numArr = (x) => (Array.isArray(x) ? x.map((v) => Number(v) || 0) : [])
    stats.value.registerByDay = numArr(d.registerByDay)
    stats.value.assessmentByDay = numArr(d.assessmentByDay)
    stats.value.careerMatchByDay = numArr(d.careerMatchByDay)
    stats.value.interviewByDay = numArr(d.interviewByDay)
    stats.value.newUsersLast7Days = stats.value.registerByDay.length
      ? stats.value.registerByDay
      : numArr(d.newUsersLast7Days)
    stats.value.assessmentsLast7Days = stats.value.assessmentByDay.length
      ? stats.value.assessmentByDay
      : numArr(d.assessmentsLast7Days)
    const regLen = stats.value.registerByDay.length || stats.value.newUsersLast7Days.length
    stats.value.trendDays = regLen || Number(d.trendDays) || 30
    stats.value.careerDistribution = Array.isArray(d.careerDistribution) ? d.careerDistribution : []
    stats.value.topUsersByAssessment = Array.isArray(d.topUsersByAssessment) ? d.topUsersByAssessment : []
    lastRefreshText.value = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

// 测评次数 Top 用户（来自聚合接口）
const loadActiveUsers = async () => {
  const rows = stats.value.topUsersByAssessment || []
  activeUsers.value = rows.slice(0, 5).map((r) => ({
    user_id: r.userId,
    username: r.username,
    assessmentCount: r.assessmentCount
  }))
}

// 加载最新用户（按注册时间需单独接口；此处用测评活跃 Top 的占位 + 账号列表兜底）
const loadRecentUsers = async () => {
  try {
    const res = await axios.get(`${API}/getUserList`, { params: { pageNum: 1, pageSize: 5 } })
    const list = res.data.data?.list || []
    recentUsers.value = list.map((u) => ({
      ...u,
      create_time: u.created_at
    }))
  } catch (error) {
    console.error('加载最新用户失败:', error)
  }
}

/** 与后端 trend 顺序一致：从 (n-1) 天前到当天 */
const buildTrendLabels = (n) => {
  const labels = []
  const today = new Date()
  const days = Math.max(7, Math.min(90, Number(n) || 30))
  for (let i = days - 1; i >= 0; i--) {
    const d = new Date(today)
    d.setDate(today.getDate() - i)
    labels.push(`${d.getMonth() + 1}/${d.getDate()}`)
  }
  return labels
}

const registerSeries = () =>
  stats.value.registerByDay?.length ? stats.value.registerByDay : stats.value.newUsersLast7Days || []

const assessmentSeries = () =>
  stats.value.assessmentByDay?.length ? stats.value.assessmentByDay : stats.value.assessmentsLast7Days || []

// 用户注册趋势（近 trendDays 日）
const initUserTrendChart = () => {
  nextTick(() => {
    if (!userTrendChart.value) return
    if (!userTrendChartInstance) {
      userTrendChartInstance = echarts.init(userTrendChart.value)
    }

    const dates = buildTrendLabels(trendDays.value)
    const src = registerSeries()
    const newUsers = dates.map((_, idx) => Number(src[idx]) || 0)
    const sum = newUsers.reduce((a, b) => a + b, 0)
    const avg = dates.length ? sum / dates.length : 0
    const labelSkip = dates.length > 14 ? Math.floor(dates.length / 10) : 0

    const option = {
      color: ['#409EFF'],
      animationDuration: 900,
      animationEasing: 'cubicOut',
      grid: { left: '2%', right: '3%', bottom: '14%', top: '12%', containLabel: true },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'line', lineStyle: { color: '#dcdfe6', width: 1, type: 'dashed' } },
        formatter: (items) => {
          const it = items[0]
          return `<div style="font-weight:600;margin-bottom:4px">${it.axisValue}</div>新增注册 <b style="color:#409EFF">${it.data}</b> 人`
        }
      },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: dates,
        axisLine: { lineStyle: { color: '#e4e7ed' } },
        axisTick: { show: false },
        axisLabel: {
          color: '#909399',
          fontSize: 11,
          interval: labelSkip,
          rotate: dates.length > 18 ? 32 : 0
        }
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        splitLine: { lineStyle: { color: '#ebeef5', type: 'dashed' } },
        axisLabel: { color: '#909399', fontSize: 11 }
      },
      series: [
        {
          name: '新增用户',
          type: 'line',
          smooth: 0.25,
          data: newUsers,
          lineStyle: { width: 2.5, color: '#409EFF' },
          showSymbol: dates.length <= 16,
          symbolSize: 6,
          itemStyle: {
            color: '#fff',
            borderColor: '#409EFF',
            borderWidth: 2
          },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(64, 158, 255, 0.28)' },
              { offset: 1, color: 'rgba(91, 134, 229, 0.02)' }
            ])
          },
          markLine: avg > 0
            ? {
                silent: true,
                symbol: 'none',
                label: {
                  formatter: () => `日均 ${(Math.round(avg * 10) / 10).toFixed(1)}`,
                  color: '#909399',
                  fontSize: 11
                },
                lineStyle: { type: 'dashed', color: '#dcdfe6' },
                data: [{ yAxis: Math.round(avg * 10) / 10 }]
              }
            : undefined
        }
      ]
    }

    userTrendChartInstance.setOption(option, true)
  })
}

const PIE_COLORS = ['#36D1DC', '#5B86E5', '#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#606266']

// 初始化职业分布饼图（user_career_match 聚合）
const initCareerPieChart = async () => {
  nextTick(async () => {
    if (!careerPieChart.value) return
    if (!careerPieChartInstance) {
      careerPieChartInstance = echarts.init(careerPieChart.value)
    }
    const raw = stats.value.careerDistribution || []
    const data = raw
      .map((row, i) => ({
        value: Number(row.value) || 0,
        name: String(row.name || '未命名'),
        itemStyle: { color: PIE_COLORS[i % PIE_COLORS.length] }
      }))
      .filter((x) => x.value > 0)

    const total = data.reduce((s, d) => s + d.value, 0)

    const option = {
      animationDuration: 800,
      animationEasing: 'elasticOut',
      tooltip: {
        trigger: 'item',
        formatter: '{b}<br/>数量 <b>{c}</b> · 占比 <b>{d}%</b>'
      },
      series: [
        {
          type: 'pie',
          roseType: 'radius',
          radius: ['22%', '68%'],
          center: ['50%', '52%'],
          data: data.length ? data : [{ value: 1, name: '暂无数据', itemStyle: { color: '#e2e8f0' } }],
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: {
            show: true,
            color: '#475569',
            formatter: (p) => (p.name.length > 8 ? `${p.name.slice(0, 8)}…` : p.name) + '\n' + p.percent + '%'
          },
          labelLine: { length: 10, length2: 8, smooth: true },
          emphasis: {
            itemStyle: { shadowBlur: 16, shadowColor: 'rgba(91,134,229,0.35)' }
          }
        }
      ],
      graphic: total > 0
        ? [
            {
              type: 'text',
              left: 'center',
              top: '42%',
              style: {
                text: String(total),
                fill: '#303133',
                fontSize: 22,
                fontWeight: 700,
                fontFamily: 'ui-sans-serif, system-ui'
              }
            },
            {
              type: 'text',
              left: 'center',
              top: '54%',
              style: { text: '合计条数', fill: '#94a3b8', fontSize: 12 }
            }
          ]
        : []
    }

    careerPieChartInstance.setOption(option, true)
  })
}

// 测评 / 职业匹配 / 模拟面试（近 trendDays 日，多序列）
const initAssessmentTrendChart = () => {
  nextTick(() => {
    if (!assessmentTrendChart.value) return
    if (!assessmentTrendChartInstance) {
      assessmentTrendChartInstance = echarts.init(assessmentTrendChart.value)
    }

    const dates = buildTrendLabels(trendDays.value)
    const n = dates.length
    const assess = dates.map((_, idx) => Number(assessmentSeries()[idx]) || 0)
    const match = dates.map((_, idx) => Number((stats.value.careerMatchByDay || [])[idx]) || 0)
    const iv = dates.map((_, idx) => Number((stats.value.interviewByDay || [])[idx]) || 0)
    const labelSkip = n > 14 ? Math.floor(n / 10) : 0

    const option = {
      color: ['#5B86E5', '#36D1DC', '#E6A23C'],
      animationDuration: 800,
      legend: {
        data: ['测评', '职业匹配', '模拟面试'],
        top: 0,
        textStyle: { color: '#606266', fontSize: 12 }
      },
      grid: { left: '2%', right: '3%', bottom: '16%', top: '18%', containLabel: true },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'line' },
        formatter: (items) => {
          if (!items?.length) return ''
          const head = `<div style="font-weight:600;margin-bottom:6px">${items[0].axisValue}</div>`
          return (
            head +
            items
              .map((it) => `${it.marker}${it.seriesName} <b>${it.data}</b>`)
              .join('<br/>')
          )
        }
      },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: dates,
        axisLine: { lineStyle: { color: '#e4e7ed' } },
        axisTick: { show: false },
        axisLabel: {
          color: '#909399',
          fontSize: 11,
          interval: labelSkip,
          rotate: n > 18 ? 32 : 0
        }
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        splitLine: { lineStyle: { color: '#ebeef5', type: 'dashed' } },
        axisLabel: { color: '#909399', fontSize: 11 }
      },
      series: [
        {
          name: '测评',
          type: 'line',
          smooth: 0.2,
          data: assess,
          showSymbol: n <= 16,
          symbolSize: 6,
          lineStyle: { width: 2 }
        },
        {
          name: '职业匹配',
          type: 'line',
          smooth: 0.2,
          data: match,
          showSymbol: n <= 16,
          symbolSize: 6,
          lineStyle: { width: 2 }
        },
        {
          name: '模拟面试',
          type: 'line',
          smooth: 0.2,
          data: iv,
          showSymbol: n <= 16,
          symbolSize: 6,
          lineStyle: { width: 2 }
        }
      ]
    }

    assessmentTrendChartInstance.setOption(option, true)
  })
}

// 初始化所有图表
const initCharts = () => {
  nextTick(() => {
    initUserTrendChart()
    initCareerPieChart()
    initAssessmentTrendChart()
  })
}

// 刷新数据
const refreshData = async () => {
  await loadStats()
  loadActiveUsers()
  await loadRecentUsers()
  initCharts()
}

// 窗口大小改变时重绘图表
const handleResize = () => {
  userTrendChartInstance?.resize()
  careerPieChartInstance?.resize()
  assessmentTrendChartInstance?.resize()
}

onMounted(() => {
  const now = new Date()
  const options = { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }
  currentDate.value = now.toLocaleDateString('zh-CN', options)

  refreshData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  userTrendChartInstance?.dispose()
  careerPieChartInstance?.dispose()
  assessmentTrendChartInstance?.dispose()
})
</script>

<style scoped>
/* 与 UserCareer / UserAccountManagement 一致：浅灰底 + 渐变顶栏 + 白卡片 */
.dashboard-container {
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
  gap: 20px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.title-section .page-title {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 700;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 10px;
}

.page-title-icon {
  font-size: 30px;
}

.title-section .page-subtitle {
  margin: 0;
  font-size: 15px;
  opacity: 0.92;
  color: rgba(255, 255, 255, 0.95);
}

.page-meta {
  margin: 8px 0 0;
  font-size: 12px;
  opacity: 0.85;
}

.header-right {
  flex-shrink: 0;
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
  min-width: 112px;
}

.stat-number {
  font-size: 26px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.88);
  font-weight: 500;
}

.stat-hint {
  margin-top: 6px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.85);
  line-height: 1.35;
}

.stat-hint.muted {
  opacity: 0.75;
}

.stat-hint.success {
  color: #b9f6ca;
}

.stat-hint.danger {
  color: #ffcdd2;
}

.panel-card {
  margin-bottom: 20px;
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.panel-card :deep(.el-card__body) {
  padding: 20px 22px 22px;
}

.panel-card-wide {
  grid-column: 1 / -1;
}

.quick-actions-card :deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid #ebeef5;
}

.quick-actions-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.charts-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 20px;
  margin-bottom: 0;
}

.chart-body-tall {
  height: 300px;
}

.chart-body {
  width: 100%;
  height: 280px;
}

.accent-num {
  color: #409eff;
  font-weight: 700;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.card-header.simple {
  margin-bottom: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.user-icon,
.career-icon {
  background: linear-gradient(135deg, #36d1dc 0%, #5b86e5 100%);
}

.assess-icon {
  background: linear-gradient(135deg, #5b86e5 0%, #36d1dc 100%);
}

.new-icon {
  background: linear-gradient(135deg, #67c23a 0%, #95d475 100%);
}

.active-icon {
  background: linear-gradient(135deg, #e6a23c 0%, #f3d19e 100%);
  color: #5c4a2a;
}

.card-title {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.card-subtitle {
  margin: 0;
  font-size: 12px;
  color: #909399;
}

.users-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-bottom: 20px;
}

.users-section .panel-card {
  margin-bottom: 0;
}

.user-list,
.active-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.user-row,
.active-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  transition: background 0.2s;
}

.user-row:hover,
.active-row:hover {
  background: #f5f7fa;
}

.user-info {
  flex: 1;
  min-width: 0;
}

.user-name {
  font-weight: 500;
  color: #303133;
  margin-bottom: 2px;
}

.user-meta {
  font-size: 12px;
  color: #909399;
}

.user-stats {
  font-size: 12px;
  color: #606266;
}

.rank-badge {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 12px;
  flex-shrink: 0;
}

.rank-badge.rank-1 {
  background: linear-gradient(135deg, #ffd700 0%, #ffa500 100%);
  color: #fff;
}

.rank-badge.rank-2 {
  background: linear-gradient(135deg, #c0c0c0 0%, #808080 100%);
  color: #fff;
}

.rank-badge.rank-3 {
  background: linear-gradient(135deg, #cd7f32 0%, #8b4513 100%);
  color: #fff;
}

.rank-badge.rank-4,
.rank-badge.rank-5 {
  background: #ebeef5;
  color: #606266;
}

.quick-actions {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
  padding: 4px 0 0;
}

.action-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 14px 8px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.2s, box-shadow 0.2s;
  border: 1px solid transparent;
}

.action-item:hover {
  background: #f0f9ff;
  border-color: #d9ecff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.12);
}

.action-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: linear-gradient(135deg, #36d1dc 0%, #5b86e5 100%);
}

.action-item span {
  font-size: 13px;
  color: #606266;
  font-weight: 500;
}

@media (max-width: 1200px) {
  .charts-section {
    grid-template-columns: 1fr;
  }

  .panel-card-wide {
    grid-column: 1;
  }

  .users-section {
    grid-template-columns: 1fr;
  }

  .quick-actions {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 768px) {
  .header-stats {
    width: 100%;
    justify-content: flex-start;
  }

  .stat-item {
    flex: 1;
    min-width: calc(50% - 10px);
  }

  .quick-actions {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
