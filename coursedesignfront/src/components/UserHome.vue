<template>
  <div class="dashboard-page">
    <!-- 顶部导航栏 -->
    <header class="dashboard-header">
      <div class="header-content">
        <div class="logo-section">
          <el-icon size="28" color="#1a2980">
            <MagicStick />
          </el-icon>
          <div>
            <h1 class="logo-text">CogMirror</h1>
            <p class="logo-subtitle">你的专属职业规划助手</p>
          </div>
        </div>

        <div class="user-actions">
          <el-tooltip content="消息通知" placement="bottom">
            <el-badge :value="learningTasks.filter(t => !t.completed).length || null" class="notification-badge">
              <el-button circle>
                <el-icon><Bell /></el-icon>
              </el-button>
            </el-badge>
          </el-tooltip>
          
          <el-dropdown>
            <span class="user-dropdown">
              <el-avatar :size="40" :src="userInfo.avatar" />
              <div class="user-info">
                <span class="username">{{ userInfo.username }}</span>
                <span class="user-role">用户</span>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="gotoPerson">
                  <el-icon><User /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item @click="gotoSettings">
                  <el-icon><Setting /></el-icon>
                  系统设置
                </el-dropdown-item>
                <el-dropdown-item @click="gotoHelp">
                  <el-icon><QuestionFilled /></el-icon>
                  帮助中心
                </el-dropdown-item>
                <el-dropdown-item divided @click="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="dashboard-main">
      <!-- 1. 欢迎语与快捷入口 -->
      <section class="welcome-section">
        <div class="welcome-header">
          <div>
            <h2 class="welcome-title">下午好，{{ userInfo.username }} 👋</h2>
            <p class="welcome-subtitle">
              <template v-if="favoriteCareer">
                你的目标职业是「<span class="highlight">{{ favoriteCareer.careerName }}</span>」，继续学习以提升匹配度
              </template>
              <template v-else>
                还未设定目标职业，<span class="highlight" style="cursor:pointer;" @click="gotoCareerMatch">点击这里去职业匹配</span>
              </template>
            </p>
          </div>
          <div class="welcome-actions">
            <el-button
              type="primary" 
              @click="refreshPlan"
              class="refresh-btn"
              round
            >
              <el-icon><Refresh /></el-icon>
              更新我的规划
            </el-button>
            <el-button
              class="workbench-btn"
              size="small"
              plain
              round
              @click="gotoCareerWorkbench"
            >
              <el-icon><DataBoard /></el-icon>
              报告台
            </el-button>
          </div>
            <p v-if="!portraitReady" class="need-profile-hint">
              请先到「个人能力画像」上传简历并生成初步画像（或完成 AI 深度测评并生成报告），再开始测评与职业匹配
            </p>
        </div>

        <!-- 快捷功能入口 -->
        <div class="quick-actions-grid">
          <!-- 功能1：查看画像报告 -->
          <div class="function-card" @click="gotoProfile" :class="{ animated: animated }">
            <div class="function-icon">
              <el-icon><UserFilled /></el-icon>
            </div>
            <h3>个人能力画像</h3>
            <p>查看你的多维测评报告</p>
            <span class="function-badge">查看</span>
          </div>

          <!-- 功能2：继续学习 -->
          <div class="function-card" @click="gotoLearning" :class="{ animated: animated }">
            <div class="function-icon">
              <el-icon><Reading /></el-icon>
            </div>
            <h3>继续学习</h3>
            <p>{{ currentLearningTask ? currentLearningTask.title : (learningTasks.length > 0 ? learningTasks.find(t => !t.completed)?.title || '查看学习计划' : '先去生成学习计划') }}</p>
            <span class="function-badge">{{ currentLearningTask ? '继续' : '开始' }}</span>
          </div>

          <!-- 功能3：职业匹配 -->
          <div class="function-card" @click="gotoCareerMatch" :class="{ animated: animated }">
            <div class="function-icon">
              <el-icon><TrendCharts /></el-icon>
            </div>
            <h3>职业匹配</h3>
            <p>{{ favoriteCareer ? `目标：${favoriteCareer.careerName}` : '去选择你的目标职业' }}</p>
            <span class="function-badge new">新</span>
          </div>

          <!-- 功能4：模拟面试 -->
          <div class="function-card" @click="startMockInterview" :class="{ animated: animated }">
            <div class="function-icon">
              <el-icon><VideoPlay /></el-icon>
            </div>
            <h3>模拟面试</h3>
            <p>体验真实面试场景，提升面试技巧</p>
            <span class="function-badge new">新</span>
          </div>

          <!-- 功能5：重新测评 -->
          <div class="function-card" @click="startNewAssessment" :class="{ animated: animated }">
            <div class="function-icon">
              <el-icon><ChatDotRound /></el-icon>
            </div>
            <h3>重新测评</h3>
            <p>更新你的能力与兴趣数据</p>
            <span class="function-badge">开始</span>
          </div>

        </div>
      </section>

      <!-- 2. 核心内容区：双列布局 -->
      <section class="content-grid">
        <!-- 左侧列（2/3宽度） -->
        <div class="left-column">
          <!-- 2.1 整体规划进度 -->
          <el-card class="progress-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><DataAnalysis /></el-icon>
                  职业规划整体进度
                </h3>
                <el-button type="link" @click="viewPlanDetails">查看详情</el-button>
              </div>
            </template>

            <!-- 进度概览 -->
            <div class="overall-progress">
              <div class="progress-header">
                <span>{{ favoriteCareer ? `目标职业：${favoriteCareer.careerName}` : '暂未设定目标职业' }}</span>
                <span class="progress-percentage">{{ favoriteCareer ? `${favoriteCareer.matchScore}%` : '--' }}</span>
              </div>
              <el-progress 
                :percentage="favoriteCareer ? favoriteCareer.matchScore : 0" 
                :stroke-width="8" 
                color="linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)"
              />
              <div class="progress-stats" v-if="favoriteCareer">
                <span class="stat-item">
                  <el-icon><Timer /></el-icon>
                  {{ favoriteCareer.industry || '综合评估' }}
                </span>
                <span class="stat-item">
                  <el-icon><Flag /></el-icon>
                  {{ favoriteCareer.salaryRange || '薪资面议' }}
                </span>
                <span class="stat-item">
                  <el-icon><List /></el-icon>
                  {{ favoriteCareer.skillCount || 0 }}项技能
                </span>
              </div>
              <div class="progress-stats" v-else>
                <span style="color:#409eff;font-size:13px;cursor:pointer;" @click="gotoCareerMatch">
                  <el-icon><ArrowRight /></el-icon>
                  点击前往「职业匹配」选择你的目标职业
                </span>
              </div>
            </div>

            <!-- 分阶段进度 -->
            <div class="stage-progress" v-if="learningTasks.length > 0">
              <div class="stage-item" v-for="(stage, idx) in computedStages" :key="idx">
                <div class="stage-header">
                  <div class="stage-title">
                    <span class="stage-number">{{ String(idx+1).padStart(2,'0') }}</span>
                    <span>{{ stage.name }}</span>
                  </div>
                  <el-tag :type="stage.status === '已完成' ? 'success' : stage.status === '进行中' ? 'primary' : 'info'" size="small" effect="dark">
                    {{ stage.status }}
                  </el-tag>
                </div>
                <el-progress :percentage="stage.pct" :stroke-width="6" :color="stage.status === '已完成' ? '#67c23a' : stage.status === '进行中' ? 'linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)' : '#e6e6e6'" />
              </div>
            </div>
            <div class="action-loop-panel" v-if="learningTasks.length > 0">
              <div class="loop-header">
                <h4>3c 行动计划动态闭环（学-评-练-调）</h4>
                <el-button type="primary" size="small" :loading="replanLoading" @click="replanByDynamicSignals">计划重排</el-button>
              </div>
              <div class="loop-metrics">
                <el-tag type="info" effect="plain">学习时长：{{ learningCenterMetrics.durationHours }}h</el-tag>
                <el-tag type="success" effect="plain">完成率：{{ learningCenterMetrics.completionRate }}%</el-tag>
                <el-tag type="warning" effect="plain">最近学习：{{ learningCenterMetrics.lastLearnTime }}</el-tag>
                <el-tag type="primary" effect="plain">笔记数：{{ learningCenterMetrics.noteCount }}</el-tag>
              </div>
              <p class="loop-desc">
                复评信号：{{ dynamicSignals.reviewSummary }}；面试信号：{{ dynamicSignals.interviewSummary }}。
                当前将优先调整：{{ dynamicSignals.priorityFocus.join('、') || '暂无' }}。
              </p>
            </div>
            <div class="career-path-panel" v-if="favoriteCareer">
              <div class="path-panel-header">
                <h4>3b 目标与职业路径规划（可解释）</h4>
                <el-button type="primary" plain size="small" @click="viewPlanDetails">查看完整路径</el-button>
              </div>
              <div class="path-chain-block">
                <div class="path-label">垂直成长链</div>
                <div class="path-chain">
                  <span v-for="(node, idx) in careerPathPlan.verticalChain" :key="`v_${idx}`" class="path-node">
                    {{ node }}
                    <span v-if="idx < careerPathPlan.verticalChain.length - 1" class="path-arrow">→</span>
                  </span>
                </div>
              </div>
              <div class="path-chain-block">
                <div class="path-label">横向转岗链</div>
                <div class="path-branch-list">
                  <el-tag
                    v-for="(branch, idx) in careerPathPlan.lateralBranches"
                    :key="`l_${idx}`"
                    type="info"
                    effect="plain"
                  >
                    {{ branch }}
                  </el-tag>
                </div>
              </div>
              <div class="path-explain">
                <p><strong>个人擅长方向：</strong>{{ careerPathPlan.strengthDirection }}</p>
                <p><strong>路径建议：</strong>{{ careerPathPlan.suggestion }}</p>
                <p><strong>可解释依据：</strong>{{ careerPathPlan.evidence }}</p>
              </div>
            </div>
            <div class="stage-progress" v-else>
              <el-empty description="暂无规划阶段，先去生成学习计划" :image-size="60" />
            </div>
          </el-card>

          <!-- 2.2 待完成学习任务 -->
          <el-card class="tasks-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><List /></el-icon>
                  全部学习任务
                </h3>
                <div class="header-actions">
                  <el-button-group>
                    <el-button
                      size="small"
                      :type="taskFilter === 'all' ? 'primary' : 'default'"
                      :plain="taskFilter !== 'all'"
                      @click="taskFilter = 'all'"
                    >全部</el-button>
                    <el-button
                      size="small"
                      :type="taskFilter === 'week' ? 'primary' : 'default'"
                      :plain="taskFilter !== 'week'"
                      @click="taskFilter = 'week'"
                    >本周</el-button>
                    <el-button
                      size="small"
                      :type="taskFilter === 'month' ? 'primary' : 'default'"
                      :plain="taskFilter !== 'month'"
                      @click="taskFilter = 'month'"
                    >本月</el-button>
                  </el-button-group>
                </div>
              </div>
            </template>

            <!-- 任务列表 -->
            <div class="task-list" v-loading="tasksLoading">
              <div 
                v-for="task in filteredLearningTasks" 
                :key="task.id"
                class="task-item"
                :class="{ completed: task.completed }"
              >
                <el-checkbox v-model="task.completed" @change="toggleTask(task.id)" />
                <div class="task-info">
                  <h4>{{ task.title }}</h4>
                  <p>{{ task.description }}</p>
                  <div class="task-tags">
                    <el-tag size="small" effect="plain">
                      {{ getTaskCategory(task.title) }}
                    </el-tag>
                    <el-tag size="small" :type="task.completed ? 'success' : 'warning'" effect="light">
                      {{ task.completed ? '已完成' : '进行中' }}
                    </el-tag>
                  </div>
                </div>
                <div class="task-actions">
                  <el-tag 
                    :type="getTaskTagType(task.deadline)" 
                    size="small"
                    class="deadline-tag"
                  >
                    <el-icon><Calendar /></el-icon>
                    {{ task.deadline }}
                  </el-tag>
                  <el-button type="link" size="small" @click.stop="viewTaskDetail(task.id)">
                    详情
                  </el-button>
                </div>
              </div>
            </div>

            <el-empty
              v-if="!tasksLoading && filteredLearningTasks.length === 0"
              description="暂无学习任务，可先去生成学习计划"
              :image-size="72"
              style="margin-top: 8px;"
            />

            <div class="add-task">
              <el-button 
                type="primary" 
                link 
                @click="addCustomTask"
                icon="Plus"
                class="add-task-btn"
              >
                添加自定义任务
              </el-button>
            </div>
          </el-card>
        </div>

        <!-- 右侧列（1/3宽度） -->
        <div class="right-column">
          <!-- 3.1 近期复评提醒 -->
          <el-card class="review-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><Calendar /></el-icon>
                  近期复评提醒
                </h3>
                <el-tag type="danger" size="small" effect="dark">
                  <el-icon><Warning /></el-icon>
                  重要
                </el-tag>
              </div>
            </template>

            <!-- 主要提醒 -->
            <div class="main-reminder">
              <div class="reminder-header">
                <div class="reminder-icon">
                  <el-icon><RefreshRight /></el-icon>
                </div>
                <div class="reminder-info">
                  <h4>职业兴趣复评</h4>
                  <p>{{ favoriteCareer ? '已设定目标职业，建议定期复评' : '尚未完成测评，建议立即开始' }}</p>
                </div>
              </div>
              <p class="reminder-desc">
                定期复评可更新你的能力画像，确保职业推荐与学习规划的精准性
              </p>
              <el-button 
                type="primary" 
                @click="startReview"
                class="review-btn"
                :icon="Timer"
                round
              >
                立即复评（10分钟）
              </el-button>
            </div>

            <!-- 未来提醒 -->
            <div class="future-reminders">
              <div class="reminder-item" @click="scheduleSkillReview">
                <div class="item-icon">
                  <el-icon><TrendCharts /></el-icon>
                </div>
                <div class="item-info">
                  <h5>技能进度评估</h5>
                  <p>{{ learningTasks.filter(t => !t.completed).length > 0 ? `${learningTasks.filter(t => !t.completed).length}个任务待完成` : '所有任务已完成' }}</p>
                </div>
                <el-icon><ArrowRight /></el-icon>
              </div>
              <div class="reminder-item" @click="scheduleCareerUpdate">
                <div class="item-icon">
                  <el-icon><Briefcase /></el-icon>
                </div>
                <div class="item-info">
                  <h5>查看更多职业</h5>
                  <p>{{ favoriteCareer ? `当前目标：${favoriteCareer.careerName}` : '还未设定目标职业' }}</p>
                </div>
                <el-icon><ArrowRight /></el-icon>
              </div>
            </div>
          </el-card>

          <!-- 3.2 统一引擎洞察 -->
          <el-card class="engine-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><MagicStick /></el-icon>
                  LLM-KG-RL 统一引擎
                </h3>
                <el-button type="primary" plain size="small" @click="runUnifiedEngine" :loading="unifiedLoading">
                  刷新洞察
                </el-button>
              </div>
            </template>

            <div class="engine-hero" v-if="unifiedEngineResult">
              <div class="hero-left">
                <p class="hero-label">智能决策分</p>
                <h2>{{ unifiedEngineResult?.decision?.ahpMatchScore || '--' }}</h2>
                <p class="hero-sub">{{ unifiedEngineResult?.decision?.careerType || '等待计算职业类型' }}</p>
                  </div>
              <div class="hero-right">
                <div class="chip">RL {{ unifiedEngineResult?.rl?.enhancedReward ?? '--' }}</div>
                <div class="chip">标签 {{ unifiedEngineResult?.llm?.tagCount ?? 0 }}</div>
                <div class="chip">路径 {{ unifiedEngineResult?.kg?.nodeCount ?? 0 }}</div>
                </div>
                  </div>

            <div v-if="!favoriteCareer" class="engine-empty" style="text-align:center;padding:24px 0;color:#999">
              <el-icon size="40" style="color:#ddd"><MagicStick /></el-icon>
              <p style="margin:12px 0 4px;font-size:14px">请先选择目标职业</p>
              <p style="font-size:12px;color:#bbb;margin:0 0 16px">引擎需要目标职业才能运行智能决策</p>
              <el-button type="primary" size="small" round @click="gotoCareerMatch">去职业匹配</el-button>
              </div>

            <template v-else>
              <div v-if="unifiedEngineError" class="engine-error">{{ unifiedEngineError }}</div>

              <div class="engine-list" v-if="unifiedEngineResult">
                <div class="engine-item">
                  <span>推荐优先技能</span>
                  <strong>{{ unifiedEngineResult?.decision?.recommendedTopSkill || '暂无' }}</strong>
                </div>
                <div class="engine-item">
                  <span>策略臂（Bandit）</span>
                  <el-tag type="success" size="small" effect="dark">{{ unifiedEngineResult?.rl?.policyArm || '--' }}</el-tag>
                  </div>
                <div class="engine-item">
                  <span>策略奖励</span>
                  <strong>{{ unifiedEngineResult?.rl?.policyReward ?? '--' }}</strong>
                </div>
                <div class="engine-item">
                  <span>决策版本</span>
                  <el-tag type="info" size="small">{{ unifiedEngineResult?.decisionVersion || unifiedEngineResult?.version || '--' }}</el-tag>
              </div>
                <div class="engine-item" v-if="unifiedEngineResult?.decisionLogId">
                  <span>决策记录ID</span>
                  <strong>#{{ unifiedEngineResult?.decisionLogId }}</strong>
                </div>
                <div class="engine-item">
                  <span>能力标签</span>
                  <div class="tag-wrap">
                    <el-tag v-for="tag in (unifiedEngineResult?.llm?.abilityTags || []).slice(0, 4)" :key="tag" size="small" effect="plain">{{ tag }}</el-tag>
                  </div>
                </div>
              </div>
              <div v-else-if="!unifiedLoading" style="text-align:center;padding:16px 0;color:#999;font-size:13px">
                点击「刷新洞察」运行统一引擎
              </div>
            </template>
          </el-card>

          <!-- 3.3 个性化资源推荐 -->
          <el-card class="recommendations-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><Star /></el-icon>
                  为你推荐
                  <span v-if="favoriteCareer" style="font-size:12px;color:#999;font-weight:normal;margin-left:6px">基于「{{ favoriteCareer.careerName }}」</span>
                </h3>
                <el-button type="link" @click="viewMoreRecommendations" :icon="ArrowRight">更多</el-button>
              </div>
            </template>

            <div class="recommendations-list" v-loading="recommendLoading">
              <template v-if="recommendedResources.length > 0">
                <div
                  v-for="res in recommendedResources"
                  :key="res.id || res.name"
                  class="recommendation-item"
                  @click="openRecommendedResource(res)"
                >
                <div class="tool-icon">
                    <el-icon><Collection /></el-icon>
                </div>
                <div class="recommendation-info">
                    <h5>{{ res.name || res.title || '学习资源' }}</h5>
                  <div class="recommendation-meta">
                      <el-tag size="small" type="primary">{{ res.type || '资源' }}</el-tag>
                      <span v-if="res.description" style="color:#999;font-size:12px;margin-left:6px">{{ res.description.slice(0,20) }}...</span>
                  </div>
                </div>
              </div>
              </template>
              <el-empty v-else description="暂无推荐资源" :image-size="60" />
            </div>
          </el-card>

          <!-- 3.3 快速统计 -->
          <el-card class="stats-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><DataBoard /></el-icon>
                  学习统计
                </h3>
              </div>
            </template>
            <div class="stats-grid">
              <div class="stat-box">
                <div class="stat-value">{{ learningTasks.length }}</div>
                <div class="stat-label">学习任务总数</div>
              </div>
              <div class="stat-box">
                <div class="stat-value">{{ learningTasks.filter(t => t.completed).length }}</div>
                <div class="stat-label">已完成任务</div>
              </div>
              <div class="stat-box">
                <div class="stat-value">{{ learningTasks.length > 0 ? Math.round(learningTasks.filter(t => t.completed).length / learningTasks.length * 100) : 0 }}%</div>
                <div class="stat-label">任务完成率</div>
              </div>
              <div class="stat-box">
                <div class="stat-value">{{ favoriteCareer ? Math.round(favoriteCareer.matchScore) + '%' : '--' }}</div>
                <div class="stat-label">职业匹配度</div>
              </div>
            </div>
          </el-card>
        </div>
      </section>
    </main>

    <!-- 移动端底部导航 -->
    <nav class="mobile-nav">
      <div class="nav-item" :class="{ active: activeNav === 'home' }" @click="switchNav('home')">
        <el-icon><House /></el-icon>
        <span>首页</span>
      </div>
      <div class="nav-item" :class="{ active: activeNav === 'tasks' }" @click="switchNav('tasks')">
        <el-icon><List /></el-icon>
        <span>任务</span>
      </div>
      <div class="nav-item" :class="{ active: activeNav === 'learning' }" @click="switchNav('learning')">
        <el-icon><Reading /></el-icon>
        <span>学习</span>
      </div>
      <div class="nav-item" :class="{ active: activeNav === 'profile' }" @click="switchNav('profile')">
        <el-icon><User /></el-icon>
        <span>我的</span>
      </div>
    </nav>

    <!-- 底部信息 -->
    <footer class="dashboard-footer">
      <div class="footer-content">
        <p>© {{ currentYear }} CogMirror AI - 您的智能职业规划助手</p>
        <div class="footer-links">
          <a href="#" @click.prevent="gotoHelp">
            <el-icon><QuestionFilled /></el-icon>
            帮助中心
          </a>
          <a href="#" @click.prevent="gotoAbout">
            <el-icon><InfoFilled /></el-icon>
            关于我们
          </a>
          <a href="#" @click.prevent="gotoContact">
            <el-icon><Phone /></el-icon>
            联系我们
          </a>
          <a href="#" @click.prevent="gotoTerms">
            <el-icon><Document /></el-icon>
            服务条款
          </a>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'
import { getLatestInterviewReportBundle, hasInterviewDimensionScores } from '../utils/aiInterviewStorage.js'
import {
  // 顶部导航图标
  Bell,
  User,
  Setting,
  SwitchButton,
  QuestionFilled,
  ArrowDown,
  MagicStick,
  InfoFilled,
  Phone,
  Document,
  
  // 快捷功能图标
  UserFilled,
  Reading,
  TrendCharts,
  ChatDotRound,
  VideoPlay,
  
  // 进度图标
  DataAnalysis,
  Timer,
  Flag,
  List,
  CircleCheck,
  Loading,
  Clock,
  
  // 任务图标
  Calendar,
  Warning,
  
  // 推荐图标
  Star,
  StarFilled,
  Tools,
  Collection,
  
  // 移动导航
  House,
  
  // 其他图标
  Refresh,
  RefreshRight,
  Briefcase,
  ArrowRight,
  DataBoard,
  Plus,
  View
} from '@element-plus/icons-vue'

const router = useRouter()
const NODE_API_BASE = String(import.meta.env.VITE_NODE_API_URL || 'http://127.0.0.1:3000').replace(/\/$/, '')

// 用户信息
const userInfo = ref({
  username: localStorage.getItem('username') || '',
  avatar: localStorage.getItem('avatar') || 'https://picsum.photos/id/1005/40/40'
})

const portraitReady = ref(false)

const parseJsonSafe = (raw) => {
  if (raw == null || raw === '') return null
  try {
    return typeof raw === 'string' ? JSON.parse(raw) : raw
  } catch {
    return null
  }
}

/**
 * 与 UserProfile / Node 回写结构一致。
 * 注意：不再依赖 portrait_id（部分序列化/默认 0 会导致误判）；graphEvidence 在接口里多为「对象」而非数组。
 */
/**
 * 已完成 AI 深度测评并回写画像时，trait 中会合并 cometPersonality（与「简历+图谱初步画像」路径无关）。
 * 若仅用 hasPreliminaryResumePortrait，会出现「初测+深度都做了仍提示上传简历」的误判。
 */
const hasDeepAssessmentPortrait = (portrait) => {
  if (!portrait || typeof portrait !== 'object') return false
  const pt = parseJsonSafe(portrait.personality_trait ?? portrait.personalityTrait)
  if (!pt || typeof pt !== 'object') return false
  if (pt.cometPersonality && typeof pt.cometPersonality === 'object') return true
  if (typeof pt.cometPersonalityTop3 === 'string' && pt.cometPersonalityTop3.trim()) return true
  return false
}

const hasPreliminaryResumePortrait = (portrait) => {
  if (!portrait || typeof portrait !== 'object') return false

  const graphEvidenceLooksValid = (ge) => {
    if (!ge || typeof ge !== 'object') return false
    if (Array.isArray(ge)) return ge.length > 0
    if (Array.isArray(ge.targetCareerSkills) && ge.targetCareerSkills.length > 0) return true
    if (Array.isArray(ge.cityHotSkills) && ge.cityHotSkills.length > 0) return true
    if (typeof ge.skillGapScore === 'number' && Number.isFinite(ge.skillGapScore)) return true
    return false
  }

  const caRaw = portrait.comprehensive_analysis ?? portrait.comprehensiveAnalysis
  const ca = parseJsonSafe(caRaw)
  if (ca) {
    if (ca.employmentAbilityScores && typeof ca.employmentAbilityScores === 'object') return true
    if (ca.initialPortrait && typeof ca.initialPortrait === 'object') {
      const ip = ca.initialPortrait
      if (ip.employmentAbilityScores || ip.abilityScores) return true
      if (graphEvidenceLooksValid(ip.graphEvidence)) return true
    }
    if (graphEvidenceLooksValid(ca.graphEvidence)) return true
  }
  const dsRaw = portrait.development_suggestion ?? portrait.developmentSuggestion
  const ds = parseJsonSafe(dsRaw)
  if (ds?.initialPortrait && typeof ds.initialPortrait === 'object') return true
  if (graphEvidenceLooksValid(ds?.graphEvidence)) return true
  return false
}

// 学习任务（与学习计划保持一致：从后端 learning_plan 加载）
const learningTasks = ref([])
const tasksLoading = ref(false)

// 上次学习记录（从 localStorage 读取）
const currentLearningTask = ref(null)
const loadCurrentLearningTask = () => {
  try {
    const key = `current_learning_task_${userInfo.value.username}`
    const raw = localStorage.getItem(key)
    if (raw) {
      currentLearningTask.value = JSON.parse(raw)
    } else {
      currentLearningTask.value = null
    }
  } catch {
    currentLearningTask.value = null
  }
}

/** 任务缓存绑定「当前目标职业」，换收藏后自动重新向 AI 拉取，避免计划与职业错位 */
const favoriteCareerSlug = () =>
  (favoriteCareer.value?.careerName || 'none')
    .toString()
    .trim()
    .replace(/\s+/g, '_')
    .slice(0, 48)

const getTaskCacheKey = () =>
  `ai_learning_tasks_v3_${userInfo.value.username}_${favoriteCareerSlug()}`
const getTaskDoneKey = () =>
  `ai_learning_tasks_done_v3_${userInfo.value.username}_${favoriteCareerSlug()}`
const getInterviewTaskKey = () =>
  `interview_recommended_tasks_${userInfo.value.username}`

const taskIdentity = (task) => `${task.title || ''}__${task.deadline || ''}`

const getDoneSet = () => {
  try {
    return new Set(JSON.parse(localStorage.getItem(getTaskDoneKey()) || '[]'))
  } catch {
    return new Set()
  }
}

const saveDoneSet = (doneSet) => {
  localStorage.setItem(getTaskDoneKey(), JSON.stringify([...doneSet]))
}

const applyDoneState = (tasks) => {
  const doneSet = getDoneSet()
  return (Array.isArray(tasks) ? tasks : [])
    .map(task => ({ ...task, completed: doneSet.has(taskIdentity(task)) }))
    .sort((a, b) => Number(a.completed) - Number(b.completed))
}

const saveTaskCache = (tasks) => {
  const userId = localStorage.getItem('userId') || ''
  localStorage.setItem(getTaskCacheKey(), JSON.stringify({ tasks, generatedAt: Date.now(), userId }))
}

const readInterviewRecommendedTasks = () => {
  try {
    const raw = JSON.parse(localStorage.getItem(getInterviewTaskKey()) || '[]')
    if (!Array.isArray(raw)) return []
    return raw.slice(0, 12).map((t, idx) => ({
      id: t.id || `interview_cached_${idx}`,
      title: t.title || '面试改进任务',
      description: t.description || '根据模拟面试反馈自动生成的改进任务',
      deadline: t.deadline || '7天后截止',
      completed: false,
      planId: t.planId || '',
      resourceUrl: t.resourceUrl || 'https://www.bilibili.com/',
      provider: t.provider || 'interview-ai',
      resourceType: t.resourceType || 'article',
      source: 'interview_suggestion'
    }))
  } catch {
    return []
  }
}

const mergeInterviewTasks = (tasks) => {
  const base = Array.isArray(tasks) ? tasks : []
  const interviewTasks = readInterviewRecommendedTasks()
  if (!interviewTasks.length) return base
  const existing = new Set(base.map(t => taskIdentity(t)))
  const addon = interviewTasks.filter(t => !existing.has(taskIdentity(t)))
  return [...addon, ...base]
}

const readTaskCache = () => {
  try {
    const raw = JSON.parse(localStorage.getItem(getTaskCacheKey()) || '{}')
    const tasks = Array.isArray(raw.tasks) ? raw.tasks : []
    // 验证缓存的 userId 与当前登录用户一致，防止 userId 错乱导致数据污染
    const currentUserId = localStorage.getItem('userId') || ''
    if (raw.userId && currentUserId && raw.userId !== currentUserId) {
      console.warn('[任务缓存] userId不匹配，清除旧缓存', raw.userId, '!=', currentUserId)
      localStorage.removeItem(getTaskCacheKey())
      return []
    }
    return tasks.map(t => {
      if (t.resourceUrl) return t
      const resource = buildTaskResource(t)
      return { ...t, ...resource }
    })
  } catch {
    return []
  }
}

const formatDeadline = (dateStr) => {
  if (!dateStr) return '无截止时间'
  const end = new Date(dateStr)
  const now = new Date()
  const diff = Math.ceil((end - now) / (1000 * 60 * 60 * 24))
  if (diff < 0) return '已过期'
  if (diff === 0) return '今日截止'
  if (diff === 1) return '明日截止'
  if (diff <= 7) return `${diff}天后截止`
  return end.toLocaleDateString('zh-CN', { month: 'long', day: 'numeric' }) + '截止'
}

const buildTaskResource = (task) => {
  const title = task?.title || ''
  const desc = task?.description || ''
  const text = `${title} ${desc}`
  const textLower = text.toLowerCase()

  if (textLower.includes('axure') || text.includes('原型')) {
    return {
      resourceUrl: 'https://www.bilibili.com/video/BV19A1YBbEh9/',
      provider: 'bilibili',
      resourceType: 'video'
    }
  }
  if (textLower.includes('python') || text.includes('爬虫') || text.includes('数据分析') || textLower.includes('flask') || textLower.includes('django')) {
    return {
      resourceUrl: 'https://docs.python.org/zh-cn/3/tutorial/',
      provider: 'python',
      resourceType: 'article'
    }
  }
  if (textLower.includes('vue') || text.includes('前端') || text.includes('页面') || textLower.includes('vite') || textLower.includes('javascript')) {
    return {
      resourceUrl: 'https://cn.vuejs.org/guide/introduction.html',
      provider: 'vue',
      resourceType: 'article'
    }
  }
  if (textLower.includes('java') || textLower.includes('spring') || text.includes('后端') || text.includes('接口') || textLower.includes('springboot')) {
    return {
      resourceUrl: 'https://spring.io/guides/gs/spring-boot/',
      provider: 'spring',
      resourceType: 'article'
    }
  }
  if (textLower.includes('mybatis') || textLower.includes('sql') || text.includes('数据库') || textLower.includes('mysql') || textLower.includes('redis')) {
    return {
      resourceUrl: 'https://mybatis.org/mybatis-3/zh_CN/index.html',
      provider: 'mybatis',
      resourceType: 'article'
    }
  }

  return {
    resourceUrl: 'https://www.runoob.com/',
    provider: 'guide',
    resourceType: 'article'
  }
}

const inferResourceMetaByUrl = (url = '') => {
  if (url.includes('bilibili.com')) {
    return { provider: 'bilibili', resourceType: 'video' }
  }
  return { provider: 'article', resourceType: 'article' }
}

const resolveTaskResource = (task, aiResource = {}) => {
  const fallback = buildTaskResource(task)
  const url = aiResource.resourceUrl || aiResource.url || aiResource.link || ''
  if (!url) return fallback

  const text = `${task?.title || ''} ${task?.description || ''}`
  const textLower = text.toLowerCase()
  const aiMeta = {
    ...inferResourceMetaByUrl(url),
    provider: aiResource.provider || inferResourceMetaByUrl(url).provider,
    resourceType: aiResource.resourceType || inferResourceMetaByUrl(url).resourceType,
    resourceUrl: url
  }

  const isAxureTask = textLower.includes('axure') || text.includes('原型')
  const isBackendTask = textLower.includes('java') || textLower.includes('spring') || text.includes('后端') || text.includes('接口')
  const isDbTask = textLower.includes('mybatis') || textLower.includes('sql') || textLower.includes('mysql') || text.includes('数据库')
  const isPythonTask = textLower.includes('python') || text.includes('爬虫') || text.includes('数据分析') || textLower.includes('flask') || textLower.includes('django')
  const isFrontendTask = textLower.includes('vue') || text.includes('前端') || text.includes('页面')

  // 非 Axure 类任务一律不使用视频资源，避免“标题和视频完全不符”
  if (!isAxureTask && aiMeta.resourceType === 'video') return fallback

  // 产品经理文章类站点不再作为技术任务默认资源
  if (url.includes('woshipm.com')) return fallback

  // 技术任务资源域名兜底校验
  if (isBackendTask && !url.includes('spring.io')) return fallback
  if (isDbTask && !(url.includes('mybatis.org') || url.includes('runoob.com'))) return fallback
  if (isPythonTask && !url.includes('python.org')) return fallback
  if (isFrontendTask && !url.includes('vuejs.org')) return fallback

  return aiMeta
}

const loadLearningTasks = async (forceRefresh = false) => {
  try {
    const username = userInfo.value.username
    console.log('[任务加载] username:', username, 'forceRefresh:', forceRefresh)
    if (!username) {
      learningTasks.value = []
      tasksLoading.value = false
      return
    }

    // 首屏优先显示缓存，再后台静默刷新
    const cachedTasks = applyDoneState(mergeInterviewTasks(readTaskCache()))
    console.log('[任务加载] 缓存任务数:', cachedTasks.length, '缓存key:', getTaskCacheKey())
    if (cachedTasks.length > 0 && !forceRefresh) {
      learningTasks.value = cachedTasks
      tasksLoading.value = false
      return
    }
    tasksLoading.value = true

    const userId = localStorage.getItem('userId')
    console.log('[任务加载] userId:', userId)

    let plans = []
    if (userId) {
      const byIdResp = await axios.get('http://127.0.0.1:8080/getplanbyuserid', { params: { userId } })
      const idPlans = Array.isArray(byIdResp?.data?.data) ? byIdResp.data.data : []
      console.log('[任务加载] userId查询计划数:', idPlans.length, '计划用户名:', idPlans.map(p => p.user?.username))
      // 关联 user 为空时不过滤掉计划（否则接口未嵌套 user 会导致有计划却零任务）
      plans = idPlans.filter(p => !p.user?.username || p.user.username === username)
      console.log('[任务加载] 过滤后计划数:', plans.length)
    }

    if (plans.length === 0) {
      const planResp = await axios.get('http://127.0.0.1:8080/planlistbyname', { params: { name: username } })
      const namePlans = Array.isArray(planResp?.data?.data) ? planResp.data.data : []
      console.log('[任务加载] 用户名查询计划数:', namePlans.length)
      plans = namePlans.filter(p => !p.user?.username || p.user.username === username)
      console.log('[任务加载] 最终计划数:', plans.length)
    }

    if (plans.length === 0) {
      // 检查是否有缓存，有缓存说明是老用户接口抖动，保留缓存
      const existingCache = mergeInterviewTasks(readTaskCache())
      if (existingCache.length > 0 && !forceRefresh) {
        // 老用户：接口返回空但有缓存，保留缓存数据
        learningTasks.value = applyDoneState(existingCache)
      } else {
        // 真正的新用户：没有计划也没有缓存，显示空
        learningTasks.value = []
        if (forceRefresh) localStorage.removeItem(getTaskCacheKey())
      }
      tasksLoading.value = false
      return
    }

    let finalTasks = []
    try {
      const targetCareer = favoriteCareer.value?.careerName || plans?.[0]?.career?.career_name || ''
      // 有目标职业时才调 Node AI；没有职业时仍应用下面的「按学习计划拆任务」兜底，避免有计划却零任务
      if (targetCareer) {
        const aiResp = await axios.post('http://127.0.0.1:3000/api/learning/generate-tasks', {
          username,
          targetCareer,
          plans
        })

        const aiTasks = aiResp?.data?.data?.tasks
        if (Array.isArray(aiTasks) && aiTasks.length > 0) {
          finalTasks = aiTasks.map((t, idx) => {
            const baseTask = {
              id: t.id ?? (idx + 1),
              title: t.title || '学习任务',
              description: t.description || '核心技能：综合能力 | 预计耗时：1小时',
              deadline: t.deadline || '本周截止',
              completed: false,
              planId: t.planId || plans[idx % plans.length]?.id
            }

            const resource = resolveTaskResource(baseTask, t)
            return { ...baseTask, ...resource }
          })
        }
      } else {
        console.log('[任务加载] 未解析到目标职业，跳过 AI；将用学习计划生成默认任务', { plansCount: plans.length })
      }
    } catch (aiErr) {
      console.warn('AI任务生成失败，回退计划任务', aiErr)
    }

    if (finalTasks.length === 0) {
      finalTasks = plans.map(p => {
        const baseTask = {
          id: p.id,
          title: p.plan_name || '学习计划',
          description: `目标职业：${p.career?.career_name || '未指定'} | 进度：${p.progress || 0}%`,
          deadline: p.end_time ? formatDeadline(p.end_time) : '无截止时间',
          completed: false,
          planId: p.id
        }
        const resource = buildTaskResource(baseTask)
        return { ...baseTask, ...resource }
      })
    }

    finalTasks = mergeInterviewTasks(finalTasks)
    saveTaskCache(finalTasks)
    learningTasks.value = applyDoneState(finalTasks)

    // 同步当前任务缓存资源，避免“任务变了但继续学习页仍用旧资源”
    const currentTaskKey = `current_learning_task_${userInfo.value.username}`
    const currentTask = JSON.parse(localStorage.getItem(currentTaskKey) || 'null')
    if (currentTask?.title) {
      const matched = finalTasks.find(t => taskIdentity(t) === taskIdentity(currentTask))
      if (matched) {
        localStorage.setItem(currentTaskKey, JSON.stringify({ ...currentTask, ...matched }))
      }
    }
  } catch (e) {
    console.warn('加载学习任务失败', e)
    // 异常时回退到缓存，保证页面稳定显示
    learningTasks.value = applyDoneState(mergeInterviewTasks(readTaskCache()))
  } finally {
    tasksLoading.value = false
  }
}

// 动画状态
const animated = ref(false)

// 当前导航
const activeNav = ref('home')

// 当前年份
const currentYear = computed(() => new Date().getFullYear())
const taskFilter = ref('all')
const replanLoading = ref(false)
const dynamicSignals = ref({
  reviewSummary: '暂无复评记录',
  interviewSummary: '暂无模拟面试记录',
  weakDimensions: [],
  priorityFocus: []
})

const learningCenterMetrics = computed(() => {
  const uname = userInfo.value.username
  const traceKey = `learning_trace_${uname}`
  let trace = []
  try {
    trace = JSON.parse(localStorage.getItem(traceKey) || '[]')
  } catch {
    trace = []
  }
  const relevant = Array.isArray(trace) ? trace.slice(0, 200) : []
  const eventCount = relevant.filter(x => ['enter_task', 'play', 'switch_chapter', 'open_resource'].includes(x?.event)).length
  const durationHours = Math.max(0.5, Math.round((eventCount * 6) / 60 * 10) / 10)
  const completionRate = learningTasks.value.length ? Math.round(learningTasks.value.filter(t => t.completed).length / learningTasks.value.length * 100) : 0
  const last = relevant.length ? new Date(relevant[0].time || Date.now()).toLocaleString('zh-CN') : '暂无'
  let noteCount = 0
  for (let i = 0; i < localStorage.length; i++) {
    const k = localStorage.key(i) || ''
    if (k.startsWith('course_note_')) noteCount += 1
  }
  return {
    durationHours,
    completionRate,
    lastLearnTime: last,
    noteCount
  }
})
const getDeadlineDays = (deadlineText) => {
  if (!deadlineText) return 999
  if (deadlineText.includes('今日')) return 0
  if (deadlineText.includes('明日')) return 1
  if (deadlineText.includes('本周')) return 7
  const m = deadlineText.match(/(\d+)天后/)
  if (m?.[1]) return Number(m[1])
  return 999
}

const filteredLearningTasks = computed(() => {
  if (taskFilter.value === 'all') return learningTasks.value
  if (taskFilter.value === 'week') {
    return learningTasks.value.filter(task => getDeadlineDays(task.deadline) <= 7)
  }
  if (taskFilter.value === 'month') {
    return learningTasks.value.filter(task => getDeadlineDays(task.deadline) <= 30)
  }
  return learningTasks.value
})

// 从真实任务数据动态计算阶段进度
const computedStages = computed(() => {
  const tasks = learningTasks.value
  if (!tasks.length) return []
  const byStage = {
    base: [],
    core: [],
    project: []
  }
  tasks.forEach((task) => {
    const text = `${task.title || ''} ${task.description || ''}`.toLowerCase()
    if (text.includes('项目') || text.includes('实战') || text.includes('实践')) {
      byStage.project.push(task)
    } else if (text.includes('核心') || text.includes('算法') || text.includes('技能') || text.includes('面试')) {
      byStage.core.push(task)
    } else {
      byStage.base.push(task)
    }
  })
  if (!byStage.base.length) byStage.base = tasks.slice(0, Math.ceil(tasks.length / 3))
  if (!byStage.core.length) byStage.core = tasks.slice(Math.ceil(tasks.length / 3), Math.ceil(tasks.length * 2 / 3))
  if (!byStage.project.length) byStage.project = tasks.slice(Math.ceil(tasks.length * 2 / 3))

  const pct = (arr) => arr.length === 0 ? 0 : Math.round(arr.filter(t => t.completed).length / arr.length * 100)
  const weak = new Set(dynamicSignals.value.weakDimensions || [])
  const adjustBySignal = (name, value) => {
    let adjusted = value
    if (name.includes('基础') && weak.has('职业兴趣倾向')) adjusted = Math.max(0, adjusted - 10)
    if (name.includes('核心') && (weak.has('技术能力') || weak.has('技能掌握进度') || weak.has('逻辑思维'))) adjusted = Math.max(0, adjusted - 15)
    if (name.includes('项目') && (weak.has('沟通表达') || weak.has('抗压能力') || weak.has('技术能力'))) adjusted = Math.max(0, adjusted - 12)
    return adjusted
  }
  const status = (p) => p === 100 ? '已完成' : p > 0 ? '进行中' : '未开始'
  const p1 = adjustBySignal('基础能力构建', pct(byStage.base))
  const p2 = adjustBySignal('核心技能提升', pct(byStage.core))
  const p3 = adjustBySignal('项目实践积累', pct(byStage.project))
  return [
    { name: '基础能力构建', pct: p1, status: status(p1) },
    { name: '核心技能提升', pct: p2, status: status(p2) },
    { name: '项目实践积累', pct: p3, status: status(p3) }
  ]
})

const loadDynamicSignals = () => {
  const weak = new Set()
  let reviewSummary = '暂无复评记录'
  let interviewSummary = '暂无模拟面试记录'

  try {
    const lastReview = JSON.parse(localStorage.getItem('lastReview') || 'null')
    if (lastReview) {
      const answers = Array.isArray(lastReview.answers) ? lastReview.answers : []
      const qs = Array.isArray(lastReview.questions) ? lastReview.questions : []
      answers.forEach((ans, idx) => {
        const val = String(ans || '').trim().toUpperCase()
        const dim = qs[idx]?.dimension
        if ((val === 'C' || val === 'D') && dim) weak.add(dim)
      })
      reviewSummary = weak.size ? `识别到${weak.size}个待提升维度` : '复评结果整体稳定'
    }
  } catch {
    /* ignore */
  }

  try {
    const uid = localStorage.getItem('userId')
    let report = null

    const bundle = getLatestInterviewReportBundle()
    if (bundle?.report) {
      const rid = bundle.report.userId != null ? String(bundle.report.userId) : ''
      if (!uid || !rid || rid === String(uid)) {
        report = bundle.report
      }
    }

    if (!report) {
      const raw = sessionStorage.getItem('interviewReport')
      if (raw) {
        const r = JSON.parse(raw)
        const rid = r?.userId != null ? String(r.userId) : ''
        if (hasInterviewDimensionScores(r) && (!uid || !rid || rid === String(uid))) {
          report = r
        }
      }
    }

    if (report && hasInterviewDimensionScores(report)) {
      const communication = Number(report.communicationScore)
      const logic = Number(report.logicScore)
      const technical = Number(report.technicalScore)
      if (communication < 70) weak.add('沟通表达')
      if (logic < 70) weak.add('逻辑思维')
      if (technical < 70) weak.add('技术能力')
      interviewSummary = `面试评分：沟通${Math.round(communication)} / 逻辑${Math.round(logic)} / 技术${Math.round(technical)}（最近一次模拟面试）`
    }
  } catch {
    /* ignore */
  }

  const focus = []
  if (weak.has('职业兴趣倾向')) focus.push('基础能力构建')
  if (weak.has('技术能力') || weak.has('技能掌握进度') || weak.has('逻辑思维')) focus.push('核心技能提升')
  if (weak.has('沟通表达') || weak.has('抗压能力')) focus.push('项目实践积累')
  dynamicSignals.value = {
    reviewSummary,
    interviewSummary,
    weakDimensions: Array.from(weak),
    priorityFocus: Array.from(new Set(focus))
  }
}

const replanByDynamicSignals = async () => {
  replanLoading.value = true
  try {
    loadDynamicSignals()
    const uid = Number(localStorage.getItem('userId') || 0)
    const weakDimensions = dynamicSignals.value.weakDimensions || []
    if (uid && weakDimensions.length) {
      await axios.post('http://127.0.0.1:8080/api/learning/auto-tune-plan', {
        userId: uid,
        source: 'home_replan',
        weakDimensions
      })
    }

    const focusName = dynamicSignals.value.priorityFocus[0] || '核心技能提升'
    const customTask = {
      id: `replan_${Date.now()}`,
      title: `动态调参任务：${focusName}`,
      description: `根据学习记录、复评与模拟面试结果重排优先级，优先补齐${weakDimensions.join('、') || '关键短板'}。`,
      deadline: '3天后截止',
      completed: false,
      planId: learningTasks.value[0]?.planId || '',
      resourceUrl: 'https://www.bilibili.com/',
      provider: 'local',
      resourceType: 'article'
    }
    learningTasks.value = applyDoneState([customTask, ...learningTasks.value])
    saveTaskCache(learningTasks.value)
    localStorage.setItem(`current_learning_task_${userInfo.value.username}`, JSON.stringify(customTask))
    ElMessage.success('已完成计划重排：任务优先级已更新并推送到学习入口')
  } catch (e) {
    console.warn('replanByDynamicSignals failed:', e)
    ElMessage.warning('计划重排已本地执行，后端调参同步稍后重试')
  } finally {
    replanLoading.value = false
  }
}

// 方法
const refreshPlan = async () => {
  ElMessage.success('规划已更新')
  // 触发刷新动画
  animated.value = false
  setTimeout(() => {
    animated.value = true
  }, 100)
  await loadLearningTasks(true)
}

const gotoProfile = () => {
  router.push('/userprofile')
}

const gotoLearning = () => {
  if (currentLearningTask.value) {
    router.push({
      path: '/userLearnProceed',
      query: {
        taskId: String(currentLearningTask.value.id || ''),
        planId: currentLearningTask.value.planId ? String(currentLearningTask.value.planId) : '',
        resourceUrl: currentLearningTask.value.resourceUrl || '',
        resourceType: currentLearningTask.value.resourceType || '',
        title: currentLearningTask.value.title || ''
      }
    })
  } else {
  router.push('/userLearnProceed')
  }
}

const gotoCareerMatch = async () => {
  await checkPortraitReady()
  if (!portraitReady.value) {
    ElMessage.warning('请先到「个人能力画像」上传简历并生成初步画像')
    router.push('/userprofile')
    return
  }
  router.push('/usercareermatch')
}

const startMockInterview = async () => {
  await checkPortraitReady()
  if (!portraitReady.value) {
    ElMessage.warning('请先到「个人能力画像」上传简历并生成初步画像')
    router.push('/userprofile')
    return
  }
  router.push('/userMockInterview')
}

const startNewAssessment = async () => {
  await checkPortraitReady()
  if (!portraitReady.value) {
    ElMessage.warning('请先到「个人能力画像」上传简历并生成初步画像，再进行测评')
    router.push('/userprofile')
    return
  }
  router.push('/quick-assessment')
}

const gotoCareerWorkbench = () => {
  router.push('/task#career-report-workbench')
}

// 收藏的目标职业
const favoriteCareer = ref(null)
const unifiedLoading = ref(false)
const unifiedEngineResult = ref(null)
const unifiedEngineError = ref('')

const buildVerticalChain = (careerName) => {
  const role = String(careerName || '目标岗位')
  const lower = role.toLowerCase()
  if (role.includes('算法') || role.includes('机器学习') || role.includes('深度学习') || lower.includes('ml') || lower.includes('ai')) {
    // 适配“算法工程师（应用方向）”等更具体的晋升表达
    const base = role.replace(/工程师/g, '工程师').trim()
    return [
      base,
      base.includes('资深') ? base : `资深${base}`,
      base.includes('负责人') || base.includes('总监') ? base : `算法负责人/算法总监`
    ]
  }
  if (lower.includes('ui') || role.includes('设计')) {
    return [role, '资深体验设计师/设计组长', '设计总监/创意总监']
  }
  if (role.includes('前端') || role.includes('后端') || role.includes('开发') || lower.includes('engineer')) {
    return [role, '资深工程师/技术负责人', '技术经理/架构负责人']
  }
  if (role.includes('测试') || lower.includes('qa')) {
    return [role, '测试专家/质量负责人', '测试经理/质量总监']
  }
  if (role.includes('产品')) {
    return [role, '资深产品经理', '产品总监/业务负责人']
  }
  return [role, `资深${role}`, `${role}负责人/总监`]
}

const buildLateralBranches = (careerName) => {
  const role = String(careerName || '')
  if (role.includes('算法') || role.includes('机器学习') || role.includes('深度学习')) {
    return ['机器学习工程师', '推荐系统工程师', 'NLP/LLM应用工程师', '数据科学家', 'AI工程化/模型部署工程师'].slice(0, 3)
  }
  if (role.includes('前端')) return ['全栈开发工程师', '低代码平台工程师', '产品技术顾问']
  if (role.includes('后端')) return ['平台开发工程师', '数据工程师', '云原生工程师']
  if (role.includes('测试')) return ['自动化测试工程师', '质量平台工程师', '测试开发工程师']
  if (role.includes('设计')) return ['交互设计师', '产品经理', '用户研究员']
  return ['相关岗位A', '相关岗位B', '相关岗位C']
}

const careerPathPlan = computed(() => {
  const role = favoriteCareer.value?.careerName || '目标岗位'
  const tags = Array.isArray(unifiedEngineResult.value?.llm?.abilityTags) ? unifiedEngineResult.value.llm.abilityTags : []
  const topSkill = unifiedEngineResult.value?.decision?.recommendedTopSkill || ''
  const weak = dynamicSignals.value?.weakDimensions || []
  const strengthDirection = topSkill
    ? `${topSkill}（结合能力标签：${tags.slice(0, 3).join('、') || '待补充'}）`
    : `${tags.slice(0, 2).join('、') || '技能实践'}`
  const suggestion = weak.length
    ? `建议先沿垂直成长链推进，同时用横向分支补齐「${weak.join('、')}」短板。`
    : '建议优先走垂直成长链，并在第二阶段尝试横向岗位扩展。'
  const evidence = `目标岗位匹配度 ${Math.round(Number(favoriteCareer.value?.matchScore || 0))}%；` +
    `行业/岗位信息来自职业匹配结果；` +
    `个人画像标签 ${tags.slice(0, 3).join('、') || '暂无'}；` +
    `动态信号来自复评与模拟面试。`
  return {
    verticalChain: buildVerticalChain(role),
    lateralBranches: buildLateralBranches(role),
    strengthDirection,
    suggestion,
    evidence
  }
})

// 个性化推荐资源
const recommendedResources = ref([])
const recommendLoading = ref(false)

const openRecommendedResource = (res) => {
  const url = String(res?.url || res?.link || res?.resourceUrl || res?.resource_url || '').trim()
  if (!url) {
    ElMessage.warning('该推荐资源暂未配置可用链接')
    return
  }
  window.open(url, '_blank')
}

const normalizeRecommendedResource = (r) => ({
  id: r?.id,
  name: r?.resource_name || r?.name || r?.title || '学习资源',
  type: r?.resource_type || r?.type || '资源',
  description: r?.description || '',
  url: r?.resource_url || r?.url || r?.link || ''
})

const getRecommendKeywordsByCareer = (careerName = '') => {
  const role = String(careerName || '').toLowerCase()
  // 覆盖你页面里常见的目标职业类型，优先保证“相关性”
  if (role.includes('算法') || role.includes('ai') || role.includes('机器学习') || role.includes('深度学习')) {
    return ['算法', 'AI', '机器学习', '深度学习', '大模型', 'python', 'pytorch', 'tensorflow', 'nlp', 'cv', '数据']
  }
  if (role.includes('前端') || role.includes('web') || role.includes('frontend')) {
    return ['HTML', 'CSS', 'JavaScript', 'JS', 'ES6', 'Vue', 'React', 'Vite', 'TypeScript', 'TS', '工程化']
  }
  if (role.includes('后端') || role.includes('backend') || role.includes('java')) {
    return ['Java', 'Spring', 'Spring Boot', 'MyBatis', 'Redis', 'MySQL', 'SQL', 'JWT', '接口', '微服务', 'Docker']
  }
  if (role.includes('测试') || role.includes('qa')) {
    return ['测试', '自动化', 'Selenium', 'JMeter', 'Postman', '接口测试', '性能', '质量']
  }
  if (role.includes('产品') || role.includes('pm')) {
    return ['产品', '需求', '原型', 'Axure', 'PRD', '交互', '用户研究', '数据分析']
  }
  // 默认：用目标职业本身 + 通用基础能力
  return [careerName, '面试', '基础', '项目', '实战'].filter(Boolean)
}

const matchResourcesByKeywords = (resources, keywords) => {
  const list = Array.isArray(resources) ? resources : []
  const keys = (Array.isArray(keywords) ? keywords : [])
    .map(k => String(k || '').trim())
    .filter(Boolean)
  if (!keys.length) return list
  return list.filter(r => {
    const text = `${r.name || ''} ${r.description || ''} ${r.type || ''}`.toLowerCase()
    return keys.some(k => text.includes(String(k).toLowerCase()))
  })
}

const loadRecommendedResources = async () => {
  recommendLoading.value = true
  try {
    // 根据目标职业关键词搜索匹配资源
    const careerName = favoriteCareer.value?.careerName || ''
    const resp = await axios.get('http://127.0.0.1:8080/getresourcebypage', {
      params: { pageNum: 1, pageSize: 3 }
    })
    const rawList = resp?.data?.data?.list || resp?.data?.list || []
    const list = (Array.isArray(rawList) ? rawList : []).map(normalizeRecommendedResource)
    if (list.length > 0) {
      const keywords = getRecommendKeywordsByCareer(careerName || (learningTasks.value[0]?.title || ''))
      const matched = matchResourcesByKeywords(list, keywords)
      // “相关优先”，但保证有数据
      recommendedResources.value = (matched.length > 0 ? matched : list).slice(0, 3)
    } else {
      recommendedResources.value = []
    }
  } catch (e) {
    console.warn('加载推荐资源失败', e)
    recommendedResources.value = []
  } finally {
    recommendLoading.value = false
  }
}

const loadFavoriteCareer = async () => {
  try {
    const username = userInfo.value.username
    if (!username) return
    const { data } = await axios.get('http://127.0.0.1:8080/getCareerMatchByUsername', {
      params: { username }
    })
    const matchList = data?.data || []
    const favored = Array.isArray(matchList) ? matchList.filter(m => m.isFavorite === 1 || m.is_favorite === 1 || Number(m.isFavorite) === 1) : []
    const pick = favored[0] || (Array.isArray(matchList) ? matchList[0] : null)
    if (pick) {
      favoriteCareer.value = {
        careerName: pick.top1Job || pick.top1_job || pick.careerName || pick.career_name,
        matchScore: Number(pick.matchScore || pick.match_score || 0),
        industry: pick.industry || '',
        salaryRange: pick.salaryRange || pick.salary_range || '',
        skillCount: pick.skillCount || pick.skill_count || 0
      }
    } else {
      const favKey = `favorites_${username}`
      const loc = JSON.parse(localStorage.getItem(favKey) || '[]')
      const f = Array.isArray(loc) ? loc[0] : null
      if (f?.careerName) {
        favoriteCareer.value = {
          careerName: f.careerName,
          matchScore: Number(f.matchScore || 0),
          industry: f.industry || '',
          salaryRange: f.salaryRange || '',
          skillCount: Number(f.skillCount || 0)
        }
      }
    }
  } catch (e) {
    console.warn('加载职业匹配失败', e)
  }
}

const checkPortraitReady = async () => {
  try {
    const username = userInfo.value.username
    if (!username) return
    const { data } = await axios.get('http://127.0.0.1:8080/getuserportraitbyusername', { params: { username } })
    if (data?.code !== 0 && data?.code !== 200) {
      portraitReady.value = false
      return
    }
    const userPayload = data?.data
    const portrait = userPayload?.portrait || null
    let ready = hasPreliminaryResumePortrait(portrait) || hasDeepAssessmentPortrait(portrait)

    // Spring 侧未带上 comprehensive 时，仍以 Node 画像表为准（与个人能力画像页一致）
    if (!ready) {
      const userId = Number(localStorage.getItem('userId') || localStorage.getItem('user_id') || 0)
      if (userId) {
        try {
          const r = await axios.get(`${NODE_API_BASE}/api/portrait/detail`, {
            params: { userId },
            timeout: 12000
          })
          if (r.data?.code === 0 && r.data?.data) {
            const row = r.data.data
            const report = parseJsonSafe(row.report_json) || (row.report_json && typeof row.report_json === 'object' ? row.report_json : null)
            if (report?.initialPortrait?.graphEvidence || report?.graphEvidence) {
              ready = true
            }
          }
        } catch {
          /* 忽略 Node 不可用 */
        }
      }
    }

    // 深度测评报告在 assessment_report 表，getuserportrait 不带报告：避免 trait 解析异常时仍被拦在首页外
    if (!ready && username) {
      try {
        const rep = await axios.get('http://127.0.0.1:8080/getusereportbyusername', {
          params: { username },
          timeout: 10000
        })
        const ar = rep.data?.data?.assessmentReport
        if (ar && typeof ar === 'object') {
          const hasBody =
            (typeof ar.ai_interpretation === 'string' && ar.ai_interpretation.trim().length > 0) ||
            (typeof ar.skill_score === 'string' && ar.skill_score.trim().length > 2) ||
            ar.report_id != null
          if (hasBody) ready = true
        }
      } catch {
        /* 忽略 */
      }
    }

    portraitReady.value = ready
  } catch (e) {
    portraitReady.value = false
  }
}

const runUnifiedEngine = async () => {
  unifiedEngineError.value = ''
  unifiedLoading.value = true
  try {
    const userId = Number(localStorage.getItem('userId') || 0)
    if (!userId) {
      unifiedEngineError.value = '未检测到用户ID，无法运行统一引擎'
      return
    }

    // 必须有目标职业才运行引擎
    if (!favoriteCareer.value?.careerName) {
      unifiedEngineError.value = '请先去「职业匹配」选择你的目标职业，再运行统一引擎'
      return
    }

    if (!portraitReady.value) {
      unifiedEngineError.value = '请先在「个人能力画像」上传简历并生成初步画像，再运行统一引擎'
      return
    }

  // 从localStorage读取真实测评分数，没有则尝试从后端画像获取
    let dimScores
    try {
      const scoreRaw = localStorage.getItem(`assessment_dim_scores_${userInfo.value.username}`)
      dimScores = scoreRaw ? JSON.parse(scoreRaw) : null
    } catch { dimScores = null }

    // 没有本地分数时，尝试从后端用户画像获取
    if (!dimScores || !Array.isArray(dimScores) || dimScores.length === 0) {
      try {
        const portraitResp = await axios.get('http://127.0.0.1:8080/getuserportraitbyusername', {
          params: { username: userInfo.value.username }
        })
        const portrait = portraitResp?.data?.data?.portrait
        if (portrait?.ability_score && portrait.ability_score > 0) {
          // 用 ability_score 构造5维分数
          const base = Math.min(100, portrait.ability_score)
          dimScores = [base, Math.round(base*0.9), Math.round(base*1.05), Math.round(base*0.95), Math.round(base*0.85)].map(v => Math.min(100, v))
          // 存入 localStorage 供下次使用
          localStorage.setItem(`assessment_dim_scores_${userInfo.value.username}`, JSON.stringify(dimScores))
          unifiedEngineError.value = ''
        }
      } catch (e) {
        console.warn('获取用户画像分数失败', e)
      }
    } else {
      unifiedEngineError.value = ''
    }

    // 仍然没有分数时使用默认值
    if (!dimScores || !Array.isArray(dimScores) || dimScores.length === 0) {
      dimScores = [60, 60, 60, 60, 60]
      unifiedEngineError.value = '未检测到测评分数，已使用默认值。建议完成「智能测评」获取更精准结果'
    }

    const careerName = favoriteCareer.value.careerName
    const assessmentText = learningTasks.value.slice(0, 5).map(t => `${t.title} ${t.description}`).join('；')

    const resp = await axios.post('http://127.0.0.1:8080/api/unified-engine/execute', {
      userId,
      careerName,
      dimScores,
      assessmentText,
      topN: 8
    })

    const data = resp?.data?.data
    if (!data) {
      unifiedEngineError.value = '统一引擎暂无返回结果'
      return
    }
    unifiedEngineResult.value = data
  } catch (e) {
    unifiedEngineError.value = '统一引擎调用失败，请确认后端已启动'
  } finally {
    unifiedLoading.value = false
  }
}

const viewPlanDetails = () => {
  if (!favoriteCareer.value?.careerName) {
    ElMessage.warning('暂未找到目标职业')
    return
  }
  router.push({
    path: '/career-full-path',
    query: {
      from: 'userhome',
      career_name: favoriteCareer.value.careerName,
      match_score: favoriteCareer.value.matchScore || 0
    }
  })
}

const toggleTask = (taskId) => {
  const task = learningTasks.value.find(t => t.id === taskId)
  if (!task) return

  const doneSet = getDoneSet()
  const key = taskIdentity(task)

  if (task.completed) {
    doneSet.add(key)
    ElMessage.success(`任务"${task.title}"已完成`)
  } else {
    doneSet.delete(key)
    ElMessage.info(`任务"${task.title}"已恢复为进行中`)
  }

  saveDoneSet(doneSet)
  learningTasks.value = applyDoneState(learningTasks.value)
}

const addCustomTask = () => {
  ElMessage.info('打开添加任务对话框')
  // 这里可以打开弹窗添加任务
}

const viewTaskDetail = (taskId) => {
  const task = learningTasks.value.find(t => t.id === taskId)
  if (task) {
    ElMessageBox.alert(
      `
      <div style="text-align: left; line-height: 1.8;">
        <h3 style="margin: 0 0 16px 0; color: #1a2980; font-size: 18px;">${task.title}</h3>

        <div style="margin-bottom: 16px;">
          <strong style="color: #666;">任务描述：</strong><br>
          <span style="color: #333;">${task.description}</span>
        </div>

        <div style="margin-bottom: 16px;">
          <strong style="color: #666;">任务类型：</strong>
          <el-tag size="small" type="info" style="margin-left: 8px;">${getTaskCategory(task.title)}</el-tag>
        </div>

        <div style="margin-bottom: 16px;">
          <strong style="color: #666;">截止时间：</strong>
          <span style="color: ${task.deadline.includes('今日') ? '#f56c6c' : task.deadline.includes('明日') ? '#e6a23c' : '#67c23a'}; font-weight: 500; margin-left: 8px;">
            ${task.deadline}
          </span>
        </div>

        <div style="margin-bottom: 16px;">
          <strong style="color: #666;">完成状态：</strong>
          <span style="color: ${task.completed ? '#67c23a' : '#f56c6c'}; font-weight: 500; margin-left: 8px;">
            ${task.completed ? '已完成' : '进行中'}
          </span>
        </div>

        <div style="margin-bottom: 16px;">
          <strong style="color: #666;">相关资源：</strong><br>
          <div style="margin-top: 8px;">
            ${task.completed ?
              '<span style="color: #999;">任务已完成，可以查看相关的学习资源</span>' :
              '<span style="color: #333;">点击下方按钮开始学习：</span>'
            }
          </div>
        </div>

        <div style="display: flex; gap: 8px; margin-top: 16px;">
          ${getTaskActionButtons(task)}
        </div>
      </div>
      `,
      '任务详情',
      {
        dangerouslyUseHTMLString: true,
        confirmButtonText: task.completed ? '查看进度' : '开始任务',
        customClass: 'task-detail-dialog'
      }
    ).then(() => {
      // 跳转到相关页面
      navigateToTaskPage(task)
    }).catch(() => {
      // 用户点击了取消
    })
  }
}

const getTaskCategory = (title) => {
  if (title.includes('Axure')) return '工具学习'
  if (title.includes('需求')) return '案例分析'
  if (title.includes('阅读')) return '知识扩展'
  return '其他'
}

const getTaskActionButtons = (task) => {
  if (task.completed) {
    return '<el-button type="success" size="small" style="border-radius: 16px;">查看学习进度</el-button>'
  } else {
    if (task.title.includes('Axure')) {
      return '<el-button type="primary" size="small" style="border-radius: 16px;">开始学习Axure</el-button>'
    } else if (task.title.includes('需求')) {
      return '<el-button type="primary" size="small" style="border-radius: 16px;">开始案例分析</el-button>'
    } else if (task.title.includes('阅读')) {
      return '<el-button type="primary" size="small" style="border-radius: 16px;">开始阅读</el-button>'
    } else {
      return '<el-button type="primary" size="small" style="border-radius: 16px;">开始任务</el-button>'
    }
  }
}

const navigateToTaskPage = (task) => {
  const currentTaskPayload = {
    id: task.id,
    title: task.title,
    description: task.description,
    deadline: task.deadline,
    planId: task.planId,
    resourceUrl: task.resourceUrl,
    provider: task.provider,
    resourceType: task.resourceType
  }
  localStorage.setItem(`current_learning_task_${userInfo.value.username}`, JSON.stringify(currentTaskPayload))

  router.push({
    path: '/userLearnProceed',
    query: {
      taskId: String(task.id),
      planId: task.planId ? String(task.planId) : '',
      resourceUrl: task.resourceUrl || '',
      resourceType: task.resourceType || '',
      title: task.title || ''
    }
  })
}

const startReview = () => {
  router.push('/reviewcomment')
}

const gotoPerson = () => {
  router.push('/pesonCentre')
}

const scheduleSkillReview = () => {
  ElMessage.info('已安排技能进度评估提醒')
}

const scheduleCareerUpdate = () => {
  router.push('/clientcareer')
}

const viewMoreRecommendations = () => {
  router.push('/resource')
}

const viewCourse = (courseId) => {
  router.push(`/dashboard/course/${courseId}`)
}

const viewArticle = (articleId) => {
  router.push(`https://www.woshipm.com/share/6200427.html`)
}

const viewTool = (toolId) => {
  router.push(`/dashboard/tool/${toolId}`)
}

const switchNav = (nav) => {
  activeNav.value = nav
  switch(nav) {
    case 'home':
      // 回到首页
      break
    case 'tasks':
      router.push('/dashboard/tasks')
      break
    case 'learning':
      router.push('/dashboard/learning')
      break
    case 'profile':
      router.push('/Userprofile')
      break
  }
}

const getTaskTagType = (deadline) => {
  if (deadline.includes('今日')) return 'danger'
  if (deadline.includes('明日')) return 'warning'
  return 'info'
}

const gotoHelp = () => {
  router.push('/help')
}

const gotoAbout = () => {
  router.push('/about')
}

const gotoContact = () => {
  router.push('/contact')
}

const gotoSettings = () => {
  router.push('/dashboard/settings')
}

const gotoTerms = () => {
  router.push('/terms')
}

const clearUserLearningTaskKeys = (username) => {
  if (!username) return
  const pfx = [`ai_learning_tasks_v2_${username}`, `ai_learning_tasks_done_v2_${username}`,
    `ai_learning_tasks_v3_${username}_`, `ai_learning_tasks_done_v3_${username}_`]
  for (let i = localStorage.length - 1; i >= 0; i--) {
    const k = localStorage.key(i)
    if (!k) continue
    if (pfx.some((p) => k === p || k.startsWith(p))) localStorage.removeItem(k)
  }
}

const logout = () => {
  const username = userInfo.value.username
  // 清理用户相关缓存
  if (username) {
    clearUserLearningTaskKeys(username)
    localStorage.removeItem(`current_learning_task_${username}`)
    localStorage.removeItem(`favorites_${username}`)
    localStorage.removeItem(`assessment_dim_scores_${username}`)
  }
  localStorage.removeItem('username')
  localStorage.removeItem('role')
  localStorage.removeItem('token')
  localStorage.removeItem('userId')
  localStorage.removeItem('avatar')
  localStorage.removeItem('quickAssessmentResult')
  ElMessage.success('已退出登录')
  router.push('/login')
}

// 初始化
onMounted(async () => {
  console.log('Dashboard mounted')
  setTimeout(() => {
    animated.value = true
  }, 100)
  loadCurrentLearningTask()
  await checkPortraitReady()
  await loadFavoriteCareer()
  await loadRecommendedResources()
  await loadLearningTasks()
  loadDynamicSignals()
  await runUnifiedEngine()

  // 新用户引导：没有目标职业且没有学习任务
  const guideShown = localStorage.getItem(`new_user_guide_${userInfo.value.username}`)
  if (!guideShown && !favoriteCareer.value && learningTasks.value.length === 0) {
    setTimeout(() => {
      if (!portraitReady.value) {
        ElMessageBox.confirm(
          `<div style="text-align:left;line-height:2">
            <p><strong>请先完成简历建像</strong>，再开始测评与职业匹配：</p>
            <ol style="padding-left:20px;color:#555">
              <li>打开「<strong>个人能力画像</strong>」页面</li>
              <li>上传 PDF 简历并补充意向城市等信息，点击<strong>生成初步画像</strong></li>
              <li>返回首页即可开始测评、职业匹配等功能</li>
            </ol>
          </div>`,
          '先完善画像',
          {
            dangerouslyUseHTMLString: true,
            confirmButtonText: '去上传简历',
            cancelButtonText: '稍后',
            type: 'warning'
          }
        ).then(() => {
          router.push('/userprofile')
        }).catch(() => {})
        localStorage.setItem(`new_user_guide_${userInfo.value.username}`, '1')
        return
      }

      ElMessageBox.confirm(
        `<div style="text-align:left;line-height:2">
          <p><strong>欢迎使用 CogMirror！</strong> 建议按以下步骤开始：</p>
          <ol style="padding-left:20px;color:#555">
            <li>🎯 先完成<strong>「快速初测」</strong>（用于校准职业倾向，提升解释性）</li>
            <li>💼 去<strong>「职业匹配」</strong>选择你的目标职业</li>
            <li>📚 生成<strong>「学习计划」</strong>开始提升技能</li>
          </ol>
        </div>`,
        '新手引导',
        {
          dangerouslyUseHTMLString: true,
          confirmButtonText: '去完成测评',
          cancelButtonText: '先逛逛',
          type: 'info'
        }
      ).then(() => {
        router.push('/quick-assessment')
      }).catch(() => {})
      localStorage.setItem(`new_user_guide_${userInfo.value.username}`, '1')
    }, 1000)
  }
})
</script>

<style scoped>
/* 使用与之前页面一致的配色方案 */
.dashboard-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  position: relative;
}

/* 顶部导航栏 */
.dashboard-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 1000;
  width: 100%;
}

.header-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 20px;
  height: 70px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.logo-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo-text {
  margin: 0;
  font-size: 22px;
  font-weight: bold;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.logo-subtitle {
  margin: 2px 0 0 0;
  font-size: 12px;
  color: #666;
}

.user-actions {
  display: flex;
  align-items: center;
  gap: 20px;
}

.notification-badge {
  cursor: pointer;
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.3s;
}

.user-dropdown:hover {
  background-color: #f5f7fa;
}

.user-info {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.username {
  font-weight: 600;
  color: #333;
  font-size: 14px;
}

.user-role {
  font-size: 12px;
  color: #999;
}

/* 主要内容区域 */
.dashboard-main {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  padding: 24px 20px 80px;
  box-sizing: border-box;
}

/* 欢迎区域 */
.welcome-section {
  margin-bottom: 32px;
}

.welcome-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.welcome-title {
  margin: 0;
  font-size: 28px;
  font-weight: bold;
  color: #1a2980;
}

.welcome-subtitle {
  margin: 8px 0 0 0;
  color: #666;
  font-size: 14px;
}

.welcome-subtitle .highlight {
  color: #ff6b6b;
  font-weight: 600;
  background: linear-gradient(45deg, #ffd166, #ff6b6b);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  padding: 0 4px;
}

.refresh-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 25px;
  padding: 12px 24px;
  font-weight: 500;
  transition: all 0.3s;
}

.refresh-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(26, 41, 128, 0.2);
}

/* 快捷功能入口 - 增强样式 */
.quick-actions-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 20px;
}

.function-card {
  position: relative;
  background: white;
  border-radius: 20px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  overflow: hidden;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  opacity: 0;
  transform: translateY(20px);
}

.function-card.animated {
  opacity: 1;
  transform: translateY(0);
}

.function-card:nth-child(1) { transition-delay: 0.1s; }
.function-card:nth-child(2) { transition-delay: 0.2s; }
.function-card:nth-child(3) { transition-delay: 0.3s; }
.function-card:nth-child(4) { transition-delay: 0.4s; }
.function-card:nth-child(5) { transition-delay: 0.5s; }

.welcome-actions{
  display:flex;
  align-items:center;
  gap:10px;
}

.workbench-btn{
  border: 1px solid rgba(38, 208, 206, 0.55);
  color: #1a2980;
  background: rgba(255,255,255,0.85);
}

.workbench-btn:hover{
  border-color: rgba(38, 208, 206, 0.9);
  background: rgba(38, 208, 206, 0.08);
}

.function-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, 
    #1a2980 0%, 
    #26d0ce 33%, 
    #ff9a3c 66%, 
    #ff6b6b 100%
  );
  opacity: 0;
  transition: opacity 0.3s;
}

.function-card:hover::before {
  opacity: 1;
}

.function-card:hover {
  transform: translateY(-8px) scale(1.02);
  box-shadow: 0 20px 60px rgba(26, 41, 128, 0.15);
}

.function-icon {
  width: 64px;
  height: 64px;
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.1) 0%, rgba(38, 208, 206, 0.1) 100%);
  color: #1a2980;
  transition: all 0.3s;
  font-size: 28px;
}

.function-card:hover .function-icon {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  transform: scale(1.1) rotate(5deg);
}

.function-card h3 {
  margin: 0 0 8px 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.function-card p {
  margin: 0;
  font-size: 13px;
  color: #666;
  line-height: 1.5;
  margin-bottom: 12px;
}

.function-badge {
  position: absolute;
  top: 16px;
  right: 16px;
  background: rgba(26, 41, 128, 0.1);
  color: #1a2980;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  transition: all 0.3s;
}

.function-badge.new {
  background: linear-gradient(45deg, #ff6b6b, #ff9a3c);
  color: white;
}

.function-card:hover .function-badge {
  transform: scale(1.1);
}

/* 内容网格布局 */
.content-grid {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 24px;
}

.left-column {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.right-column {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 卡片样式 */
:deep(.el-card) {
  border-radius: 20px !important;
  border: none !important;
  overflow: hidden;
  transition: all 0.3s;
}

:deep(.el-card:hover) {
  transform: translateY(-4px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.12) !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid #f0f0f0 !important;
  padding: 20px 24px !important;
  background: white !important;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.card-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

:deep(.el-card__body) {
  padding: 24px !important;
}

/* 进度卡片 */
.overall-progress {
  margin-bottom: 32px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.progress-percentage {
  font-weight: 700;
  color: #1a2980;
  font-size: 20px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.progress-stats {
  display: flex;
  gap: 20px;
  margin-top: 16px;
  flex-wrap: wrap;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #666;
  font-size: 13px;
}

.stat-item .el-icon {
  color: #1a2980;
}

.stage-progress {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.action-loop-panel {
  margin-top: 16px;
  border: 1px solid #dbe7ff;
  border-radius: 12px;
  padding: 12px;
  background: linear-gradient(135deg, #f8fbff 0%, #f5fbff 100%);
}

.loop-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.loop-header h4 {
  margin: 0;
  color: #1a2980;
  font-size: 14px;
}

.loop-metrics {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}

.loop-desc {
  margin: 0;
  font-size: 13px;
  color: #475569;
  line-height: 1.7;
}

.career-path-panel {
  margin-top: 16px;
  border: 1px solid #dbe7ff;
  border-radius: 12px;
  padding: 12px;
  background: #ffffff;
}

.path-panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.path-panel-header h4 {
  margin: 0;
  color: #1a2980;
  font-size: 14px;
}

.path-chain-block {
  margin-bottom: 10px;
}

.path-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 6px;
}

.path-chain {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.path-node {
  font-size: 13px;
  color: #1e293b;
  background: #f8fbff;
  border: 1px solid #e3ecff;
  border-radius: 999px;
  padding: 4px 10px;
}

.path-arrow {
  margin-left: 6px;
  color: #1a2980;
  font-weight: 700;
}

.path-branch-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.path-explain p {
  margin: 6px 0 0;
  font-size: 13px;
  color: #475569;
  line-height: 1.7;
}

.stage-item {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stage-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stage-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.stage-number {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  width: 30px;
  height: 30px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
}

/* 任务卡片 */
.header-actions {
  display: flex;
  gap: 8px;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.task-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 20px;
  border-radius: 16px;
  background: #fafafa;
  transition: all 0.3s;
  border: 2px solid transparent;
}

.task-item:hover {
  background: #f5f7fa;
  border-color: rgba(26, 41, 128, 0.1);
  transform: translateX(4px);
}

.task-item.completed {
  opacity: 0.7;
}

.task-info {
  flex: 1;
}

.task-info h4 {
  margin: 0 0 6px 0;
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.task-item.completed .task-info h4 {
  text-decoration: line-through;
  color: #999;
}

.task-info p {
  margin: 0 0 8px 0;
  font-size: 12px;
  color: #666;
}

.task-tags {
  margin-top: 8px;
}

.task-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.deadline-tag {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}

.add-task {
  margin-top: 20px;
  text-align: center;
}

.add-task-btn {
  font-weight: 500;
}

/* 统一引擎卡片 */
.engine-card {
  position: relative;
  overflow: hidden;
}

.engine-card::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: radial-gradient(circle at 85% 15%, rgba(38, 208, 206, 0.15), transparent 45%);
}

.engine-hero {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: 16px;
  background: linear-gradient(135deg, #132a66 0%, #1a2980 55%, #26d0ce 100%);
  color: #fff;
  margin-bottom: 14px;
}

.hero-label {
  margin: 0;
  font-size: 12px;
  opacity: 0.86;
}

.hero-left h2 {
  margin: 2px 0;
  font-size: 30px;
  line-height: 1;
}

.hero-sub {
  margin: 0;
  font-size: 13px;
  opacity: 0.9;
}

.hero-right {
  display: grid;
  gap: 8px;
}

.chip {
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 999px;
  padding: 6px 12px;
  font-size: 12px;
  font-weight: 600;
  text-align: center;
  backdrop-filter: blur(4px);
}

.engine-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.engine-item {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  background: #f7faff;
  border-radius: 12px;
  padding: 10px 12px;
}

.engine-item span {
  font-size: 12px;
  color: #5c6b88;
}

.engine-item strong {
  color: #1b2d6b;
  font-size: 13px;
}

.tag-wrap {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.engine-error {
  margin: 8px 0 12px;
  font-size: 12px;
  color: #c0392b;
  background: #fff1f0;
  border: 1px solid #ffd0cc;
  border-radius: 10px;
  padding: 8px 10px;
}

/* 复评提醒卡片 */
.main-reminder {
  margin-bottom: 24px;
}

.reminder-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.reminder-icon {
  width: 56px;
  height: 56px;
  border-radius: 16px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 24px;
  flex-shrink: 0;
}

.reminder-info {
  flex: 1;
}

.reminder-info h4 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.reminder-info p {
  margin: 4px 0 0 0;
  font-size: 13px;
  color: #666;
}

.reminder-desc {
  margin: 0 0 20px 0;
  font-size: 13px;
  color: #666;
  line-height: 1.5;
}

.review-btn {
  width: 100%;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 12px;
  padding: 14px;
  font-weight: 500;
}

.future-reminders {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.reminder-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-radius: 16px;
  background: #fafafa;
  transition: all 0.3s;
  cursor: pointer;
}

.reminder-item:hover {
  background: #f5f7fa;
  transform: translateX(4px);
}

.item-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.1) 0%, rgba(38, 208, 206, 0.1) 100%);
  color: #1a2980;
  font-size: 20px;
  flex-shrink: 0;
}

.item-info {
  flex: 1;
}

.item-info h5 {
  margin: 0;
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.item-info p {
  margin: 4px 0 0 0;
  font-size: 12px;
  color: #666;
}

/* 推荐卡片 */
.recommendations-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.recommendation-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.3s;
  border: 2px solid transparent;
}

.recommendation-item:hover {
  background: #f5f7fa;
  border-color: rgba(26, 41, 128, 0.1);
}

.recommendation-image {
  position: relative;
  flex-shrink: 0;
}

.recommendation-image img {
  width: 80px;
  height: 60px;
  border-radius: 12px;
  object-fit: cover;
}

.image-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s;
}

.recommendation-item:hover .image-overlay {
  opacity: 1;
}

.tool-icon {
  width: 80px;
  height: 60px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.1) 0%, rgba(38, 208, 206, 0.1) 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1a2980;
  font-size: 24px;
  flex-shrink: 0;
}

.recommendation-info {
  flex: 1;
  min-width: 0;
}

.recommendation-info h5 {
  margin: 0 0 8px 0;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.4;
  display: -webkit-box;
  line-clamp: 2;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.recommendation-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: #666;
  flex-wrap: wrap;
}

.recommendation-meta .rating,
.recommendation-meta .students,
.recommendation-meta .reading-time,
.recommendation-meta .favorites {
  display: flex;
  align-items: center;
  gap: 4px;
}

.recommendation-meta .rating {
  color: #e6a23c;
}

.price-free {
  color: #67c23a;
  font-weight: 500;
}

/* 统计卡片 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.stat-box {
  text-align: center;
  padding: 16px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
  transition: all 0.3s;
}

.stat-box:hover {
  transform: translateY(-2px);
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.1) 0%, rgba(38, 208, 206, 0.1) 100%);
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: #666;
}

/* 移动端导航 */
.mobile-nav {
  display: none;
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: white;
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.1);
  padding: 12px 20px;
  z-index: 1000;
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  cursor: pointer;
  color: #666;
  transition: color 0.3s;
  flex: 1;
}

.nav-item.active {
  color: #1a2980;
  font-weight: 500;
}

.nav-item.active .el-icon {
  color: #1a2980;
}

.nav-item span {
  font-size: 12px;
}

/* 底部信息 */
.dashboard-footer {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 24px 20px;
  text-align: center;
}

.dashboard-footer .footer-content {
  max-width: 1400px;
  margin: 0 auto;
}

.dashboard-footer p {
  margin: 0 0 16px 0;
  opacity: 0.9;
  font-size: 14px;
}

.footer-links {
  display: flex;
  justify-content: center;
  gap: 32px;
  flex-wrap: wrap;
}

.footer-links a {
  color: rgba(255, 255, 255, 0.8);
  text-decoration: none;
  font-size: 14px;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 6px;
}

.footer-links a:hover {
  color: white;
  transform: translateY(-2px);
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
  
  .quick-actions-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .mobile-nav {
    display: flex;
    justify-content: space-around;
  }
  
  .dashboard-main {
    padding-bottom: 100px;
  }
  
  .dashboard-footer {
    display: none;
  }
  
  .welcome-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }
  
  .quick-actions-grid {
    grid-template-columns: 1fr;
  }
  
  .header-actions {
    flex-direction: column;
    gap: 4px;
  }
  
  .header-actions .el-button {
    width: 100%;
  }

  .loop-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .path-panel-header {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .function-card {
    padding: 20px 16px;
  }
  
  .function-icon {
    width: 56px;
    height: 56px;
    font-size: 24px;
  }
  
  .reminder-header {
    flex-direction: column;
    text-align: center;
    gap: 12px;
  }
  
  .reminder-icon {
    width: 48px;
    height: 48px;
    font-size: 20px;
  }
  
  .future-reminders {
    grid-template-columns: 1fr;
  }
  
  .footer-links {
    flex-direction: column;
    gap: 16px;
  }
  
  .stats-grid {
    grid-template-columns: 1fr;
  }
}

/* 任务详情弹窗样式 */
.task-detail-dialog {
  max-width: 500px;
}

.task-detail-dialog .el-message-box__content {
  padding: 20px;
  line-height: 1.6;
}

.task-detail-dialog .el-message-box__header {
  padding-bottom: 15px;
}

.task-detail-dialog .el-message-box__title {
  font-size: 18px;
  font-weight: 600;
  color: #1a2980;
}

.task-detail-dialog .el-message-box__message {
  text-align: left !important;
}

.task-detail-dialog .el-button--primary {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 16px;
  padding: 10px 20px;
  font-weight: 500;
}

.task-detail-dialog .el-button--primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.3);
}
</style>

