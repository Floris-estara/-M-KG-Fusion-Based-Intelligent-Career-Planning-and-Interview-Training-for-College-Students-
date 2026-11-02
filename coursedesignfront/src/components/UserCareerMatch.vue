<template>
  <div class="career-page">
    <!-- 顶部导航栏 - 保持不变 -->
    <header class="career-header">
      <div class="header-content">
        <div class="logo-section">
          <el-icon size="28" color="#1a2980">
            <TrendCharts />
          </el-icon>
          <div>
            <h1 class="logo-text">CogMirror</h1>
            <p class="logo-subtitle">职业匹配</p>
          </div>
        </div>

        <div class="user-actions">
          <el-button type="text" @click="goBack" class="back-btn">
            <el-icon><ArrowLeft /></el-icon>
            返回首页
          </el-button>
          
          <el-dropdown>
            <span class="user-dropdown">
              <el-avatar :size="40" :src="userAvatar" />
              <div class="user-info">
                <span class="username">{{ username }}</span>
                <span class="user-role">用户</span>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="gotoProfile">
                  <el-icon><User /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item @click="refreshData">
                  <el-icon><Refresh /></el-icon>
                  刷新数据
                </el-dropdown-item>
                <el-dropdown-item @click="exportReport">
                  <el-icon><Download /></el-icon>
                  导出报告
                </el-dropdown-item>
                <el-dropdown-divider />
                <el-dropdown-item @click="goBack">
                  <el-icon><Back /></el-icon>
                  返回首页
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="career-main" v-loading="loading">
      <!-- 调试信息（可选） -->
      

      <!-- 标题与概览 -->
      <section class="page-header">
        <div class="header-content">
          <div class="title-section">
            <h1 class="page-title">职业匹配推荐</h1>
            <p class="page-subtitle">
              基于你的能力画像和兴趣测评，为你推荐最适合的职业发展路径
            </p>
          </div>
          
          <div class="header-stats">
            <div class="stat-card">
              <div class="stat-value">{{ careerMatches.length }}</div>
              <div class="stat-label">推荐岗位</div>
            </div>
            <div class="stat-card">
              <div class="stat-value">{{ topMatchScore }}%</div>
              <div class="stat-label">最高匹配度</div>
            </div>
            <div class="stat-card">
              <div class="stat-value">{{ avgMatchScore }}%</div>
              <div class="stat-label">平均匹配度</div>
            </div>
          </div>
        </div>
      </section>

      <el-alert
        v-if="portraitTargetCareer"
        type="info"
        show-icon
        :closable="false"
        class="target-career-hint"
      >
        <template #title>画像中的目标职业</template>
        您设定为「{{ portraitTargetCareer }}」。完成深度测评并<strong>生成报告</strong>后，该职位会固定为<strong>优先推荐</strong>；若当前列表仍是旧数据，请点击下方「重新测评」或刷新页面。
      </el-alert>

      <!-- 职业推荐卡片网格 -->
      <section class="career-grid-section">
        <div class="section-header">
          <h2><el-icon><Star /></el-icon> 推荐职业</h2>
          <div class="filter-controls">
            <el-select v-model="sortBy" placeholder="排序方式" size="small" @change="sortCareers">
              <el-option label="匹配度最高" value="score" />
              <el-option label="推荐优先级" value="priority" />
              <el-option label="更新时间" value="time" />
            </el-select>
            
            <el-select v-model="filterDimension" placeholder="匹配维度" size="small" @change="filterCareers">
              <el-option label="全部维度" value="all" />
              <el-option label="性格+兴趣" value="性格+兴趣" />
              <el-option label="技能匹配" value="技能匹配" />
              <el-option label="兴趣匹配" value="兴趣匹配" />
              <el-option label="技能+兴趣" value="技能+兴趣" />
            </el-select>
            
            <el-input v-model="searchKeyword" placeholder="搜索职业..." size="small" class="search-input" @input="filterCareers">
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </div>
        </div>

        <!-- 职业卡片网格 -->
        <div class="career-grid" v-if="filteredCareers.length > 0">
          <div 
            v-for="career in filteredCareers" 
            :key="career.match_id"
            class="career-card"
            :class="{
              'top-match': career.recommend_priority === '1',
              'favorite': career.is_favorite === 1
            }"
          >
            <!-- 卡片头部 -->
            <div class="card-header">
              <div class="career-tags">
                <el-tag :type="getPriorityTagType(career.recommend_priority)" size="small" effect="dark">
                  <el-icon><Flag /></el-icon>
                  {{ getPriorityText(career.recommend_priority) }}
                </el-tag>
                
                <el-tag :type="getDimensionTagType(career.match_dimension)" size="small">
                  {{ career.match_dimension }}
                </el-tag>
              </div>
              
              <div class="card-actions">
                <el-tooltip content="收藏" placement="top">
                  <el-button circle size="small" :type="career.is_favorite === 1 ? 'warning' : 'text'" @click="toggleFavorite(career)">
                    <el-icon><StarFilled v-if="career.is_favorite === 1" /><Star v-else /></el-icon>
                  </el-button>
                </el-tooltip>
                
                <el-tooltip content="查看详情" placement="top">
                  <el-button circle size="small" link @click="viewCareerDetail(career)">
                    <el-icon><More /></el-icon>
                  </el-button>
                </el-tooltip>
              </div>
            </div>

            <!-- 匹配度展示 -->
            <div class="match-score-section">
              <div class="score-display">
                <div class="score-circle">
                  <div class="score-value">{{ career.match_score }}%</div>
                  <div class="score-label">匹配度</div>
                </div>
                
                <div class="score-details">
                  <div class="match-basis">
                    <el-icon><Document /></el-icon>
                    <span>{{ career.match_basis }}</span>
                  </div>
                  <div class="match-dimension">
                    <el-icon><Compass /></el-icon>
                    <span>{{ career.match_dimension }}</span>
                  </div>
                </div>
              </div>
              
              <el-progress 
                :percentage="career.match_score" 
                :stroke-width="8"
                :color="getScoreColor(career.match_score)"
                :show-text="false"
                class="score-progress"
              />
            </div>

            <!-- 职业信息 - 使用 career.career 对象 -->
            <div class="career-info">
              <h3 class="career-title">{{ career.career?.career_name || '未知职业' }}</h3>
              <p class="career-industry">
                <el-icon><OfficeBuilding /></el-icon>
                {{ career.career?.industry || '行业未指定' }}
              </p>
              
              <div class="career-meta">
                <span class="meta-item">
                  <el-icon><Money /></el-icon>
                  {{ career.career?.salary_range || '薪资面议' }}
                </span>
                <span class="meta-item">
                  <el-icon><TrendCharts /></el-icon>
                  {{ career.career?.demand_trend || '需求稳定' }}
                </span>
              </div>
              
              <p class="career-description">
                {{ career.career?.description || '暂无详细描述' }}
              </p>
            </div>

            <!-- 推荐理由 -->
            <div class="recommendation-section">
              <h4><el-icon><ChatDotRound /></el-icon> 推荐理由</h4>
              <p class="recommend-reason">{{ career.recommend_reason }}</p>
              
              <div class="skill-gaps" v-if="career.match_score < 80">
                <el-alert title="需要提升的技能" type="warning" :closable="false" size="small">
                  <template #default>
                    <div class="gap-list">
                      <span>项目管理工具</span>
                      <span>团队协作</span>
                      <span>风险评估</span>
                    </div>
                  </template>
                </el-alert>
              </div>
            </div>

            <!-- 操作按钮 -->
            <div class="action-buttons">
              <el-button type="primary" size="small" @click="viewLearningPath(career)" class="view-path-btn">
                <el-icon><Reading /></el-icon>
                查看学习路径
              </el-button>

              <el-button type="success" size="small" plain @click="goReportWorkbench">
                <el-icon><Document /></el-icon>
                职业生涯报告工作台
              </el-button>
              
              <el-button type="default" size="small" @click="compareWithOthers(career)">
                <el-icon><PieChart /></el-icon>
                对比分析
              </el-button>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <div class="empty-state" v-else>
          <el-empty description="暂无匹配的职业推荐">
            <template #image>
              <el-icon size="60"><Search /></el-icon>
            </template>
            <el-button type="primary" @click="refreshData">重新匹配</el-button>
          </el-empty>
        </div>
      </section>

      <!-- 匹配维度分析 -->
      <section class="analysis-section">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <h3><el-icon><DataAnalysis /></el-icon> 匹配维度分析</h3>
              <el-button type="text" @click="viewFullAnalysis">详细分析</el-button>
            </div>
          </template>
          
          <div class="dimension-analysis">
            <div class="dimension-chart">
              <div class="chart-placeholder">
                <el-icon><PieChart /></el-icon>
                <p>匹配维度分布图</p>
              </div>
            </div>
            
            <div class="dimension-stats">
              <div v-for="stat in dimensionStats" :key="stat.name" class="dimension-item">
                <div class="dimension-header">
                  <h4>{{ stat.name }}</h4>
                  <span class="dimension-count">{{ stat.count }}个岗位</span>
                </div>
                <el-progress 
                  :percentage="stat.percentage" 
                  :stroke-width="6"
                  :color="getDimensionColor(stat.name)"
                />
                <p class="dimension-desc">{{ stat.description }}</p>
              </div>
            </div>
          </div>
        </el-card>
      </section>

      <!-- 底部操作区 -->
      <section class="action-section">
        <el-card shadow="hover">
          <div class="action-content">
            <div class="action-info">
              <h3><el-icon><Lightning /></el-icon> 下一步行动建议</h3>
              <p>基于你的匹配结果，我们建议优先关注高匹配度的职业方向</p>
            </div>
            
            <div class="action-buttons-group">
              <el-button type="primary" @click="generatePlan" class="generate-plan-btn">
                <el-icon><MagicStick /></el-icon>
                生成职业规划
              </el-button>
              
              <el-button type="success" @click="retakeAssessment">
                <el-icon><RefreshRight /></el-icon>
                重新测评
              </el-button>
              
              <el-button type="info" @click="viewAllCareers">
                <el-icon><List /></el-icon>
                查看所有职业
              </el-button>
            </div>
          </div>
        </el-card>
      </section>
    </main>

    <!-- 底部信息 -->
    <footer class="career-footer">
      <div class="footer-content">
        <p>© {{ currentYear }} CogMirror AI - 智能职业匹配系统</p>
        <div class="footer-links">
          <a href="#" @click.prevent="gotoHelp">
            <el-icon><QuestionFilled /></el-icon>
            使用帮助
          </a>
          <a href="#" @click.prevent="viewReport">
            <el-icon><Document /></el-icon>
            匹配报告
          </a>
          <a href="#" @click.prevent="contactAdvisor">
            <el-icon><Message /></el-icon>
            咨询顾问
          </a>
        </div>
      </div>
    </footer>

    <!-- 职业详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="selectedCareer ? `职业详情 - ${selectedCareer.career?.career_name || '未知职业'}` : '职业详情'"
      width="600px"
      :close-on-click-modal="false"
    >
      <div v-if="selectedCareer" class="career-detail-dialog">
        <div class="detail-section">
          <h4>匹配详情</h4>
          <div class="detail-item">
            <span class="label">匹配分数：</span>
            <div class="value">
              <el-progress 
                :percentage="selectedCareer.match_score" 
                :stroke-width="12"
                :color="getScoreColor(selectedCareer.match_score)"
                :text-inside="true"
                :format="() => `${selectedCareer.match_score}%`"
              />
            </div>
          </div>
          <div class="detail-item">
            <span class="label">匹配维度：</span>
            <el-tag :type="getDimensionTagType(selectedCareer.match_dimension)" size="small">
              {{ selectedCareer.match_dimension }}
            </el-tag>
          </div>
          <div class="detail-item">
            <span class="label">匹配依据：</span>
            <span class="value">{{ selectedCareer.match_basis }}</span>
          </div>
          <div class="detail-item">
            <span class="label">推荐理由：</span>
            <span class="value">{{ selectedCareer.recommend_reason }}</span>
          </div>
          <div class="detail-item">
            <span class="label">推荐优先级：</span>
            <el-tag :type="getPriorityTagType(selectedCareer.recommend_priority)" size="small">
              {{ getPriorityText(selectedCareer.recommend_priority) }}
            </el-tag>
          </div>
        </div>
        
        <div class="detail-section">
          <h4>职业信息</h4>
          <div class="detail-item">
            <span class="label">职业名称：</span>
            <span class="value">{{ selectedCareer.career?.career_name || '未知职业' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">所属行业：</span>
            <span class="value">{{ selectedCareer.career?.industry || '行业未指定' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">薪资范围：</span>
            <span class="value">{{ selectedCareer.career?.salary_range || '薪资面议' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">需求趋势：</span>
            <span class="value">{{ selectedCareer.career?.demand_trend || '需求稳定' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">岗位描述：</span>
            <p class="value description">{{ selectedCareer.career?.description || '暂无详细描述' }}</p>
          </div>
        </div>
      </div>
      
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="detailDialogVisible = false">关闭</el-button>
          <el-button type="primary" @click="viewLearningPath(selectedCareer)">
            查看学习路径
          </el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 新增：对比分析对话框 -->
    <el-dialog
      v-model="compareDialogVisible"
      title="技能差距对比分析"
      width="800px"
      :close-on-click-modal="false"
    >
      <div v-if="selectedCareerForCompare" class="compare-dialog">
        <!-- 职业基本信息 -->
        <div class="career-basic-info">
          <h3>{{ selectedCareerForCompare.career?.career_name || '未知职业' }}</h3>
          <div class="basic-details">
            <el-tag :type="getPriorityTagType(selectedCareerForCompare.recommend_priority)" size="small">
              {{ getPriorityText(selectedCareerForCompare.recommend_priority) }}
            </el-tag>
            <span class="match-score">匹配度: {{ selectedCareerForCompare.match_score }}%</span>
            <span class="industry">{{ selectedCareerForCompare.career?.industry || '未知行业' }}</span>
          </div>
        </div>

        <el-card class="four-dim-card" shadow="never">
          <template #header>
            <div class="card-header">
              <el-icon><DataAnalysis /></el-icon>
              <span>人岗匹配四维量化分析（数据驱动）</span>
            </div>
          </template>
          <div class="score-source-row">
            <el-tag size="small" :type="abilityDataSource.quick ? 'success' : 'info'">初测: {{ abilityDataSource.quick ? '已接入' : '未接入' }}</el-tag>
            <el-tag size="small" :type="abilityDataSource.upload ? 'success' : 'warning'">上传建档: {{ abilityDataSource.upload ? '已接入' : '未接入' }}</el-tag>
            <el-tag size="small" :type="abilityDataSource.deep ? 'success' : 'warning'">AI深测: {{ abilityDataSource.deep ? '已接入' : '未接入' }}</el-tag>
          </div>
          <div class="four-dim-grid">
            <div class="dim-item" v-for="item in getFourDimensionScores(selectedCareerForCompare)" :key="item.key">
              <div class="dim-title">{{ item.name }}（权重 {{ Math.round(item.weight * 100) }}%）</div>
              <el-progress :percentage="item.score" :stroke-width="10" :show-text="false" />
              <div class="dim-score">{{ item.score }}%</div>
            </div>
          </div>
          <div class="weighted-score-line">
            综合加权分：{{ getWeightedOverallScore(selectedCareerForCompare) }}（按四维权重汇总）
          </div>
          <div class="ability-detail-panel">
            <div class="ability-detail-header">
              <span>能力项评分明细（岗位要求分 vs 学生现状分 vs 差值）</span>
              <el-button size="small" type="primary" plain @click="copyAbilityDetailToReport(selectedCareerForCompare)">
                一键复制到报告
              </el-button>
            </div>
            <div class="ability-detail-table">
              <div class="ability-detail-row ability-detail-head">
                <span>能力项</span>
                <span>岗位要求分</span>
                <span>学生现状分</span>
                <span>差值</span>
                <span>证据</span>
              </div>
              <div class="ability-detail-row" v-for="row in getAbilityDetailRows(selectedCareerForCompare)" :key="row.key">
                <span>{{ row.name }}</span>
                <span>{{ row.required }}</span>
                <span>{{ row.current }}</span>
                <span :class="['ability-gap', row.gap > 15 ? 'high-gap' : row.gap > 8 ? 'mid-gap' : 'low-gap']">-{{ row.gap }}</span>
                <span class="ability-evidence">{{ row.evidence }}</span>
              </div>
            </div>
          </div>
          <div class="ability-diagnosis-panel">
            <div class="ability-diagnosis-header">
              <span>短板诊断与修改建议</span>
              <el-button size="small" type="warning" plain @click="pushImprovementPlan(selectedCareerForCompare)">
                按短板生成任务计划
              </el-button>
              <el-button size="small" type="success" plain @click="pushFirstTaskToHome(selectedCareerForCompare)">
                推送首条任务到首页学习
              </el-button>
            </div>
            <div class="ability-diagnosis-list">
              <div
                v-for="item in getAbilityDiagnosisItems(selectedCareerForCompare)"
                :key="item.key"
                class="ability-diagnosis-item"
              >
                <div class="diag-title">
                  <el-tag :type="item.level === 'high' ? 'danger' : item.level === 'mid' ? 'warning' : 'success'" size="small">
                    {{ item.level === 'high' ? '高优先级' : item.level === 'mid' ? '中优先级' : '低优先级' }}
                  </el-tag>
                  <span>{{ item.name }}（差值 {{ item.gap }}）</span>
                </div>
                <div class="diag-content">不足：{{ item.problem }}</div>
                <div class="diag-content">修改建议：{{ item.suggestion }}</div>
              </div>
            </div>
          </div>
        </el-card>

        <el-card class="path-goal-card" shadow="never">
          <template #header>
            <div class="card-header">
              <el-icon><Compass /></el-icon>
              <span>职业目标与路径规划</span>
            </div>
          </template>
          <p class="path-goal-text">
            目标岗位：{{ selectedCareerForCompare.career?.career_name || '未确定' }}。系统基于职业探索结果与个人意愿，
            结合岗位匹配分、技能差距和用户画像，生成清晰可执行的发展路径。
          </p>
          <div class="career-path-chain">
            <div v-for="(step, idx) in getCareerPathSteps(selectedCareerForCompare)" :key="step + idx" class="path-step">
              <span class="path-step-index">{{ idx + 1 }}</span>
              <span class="path-step-name">{{ step }}</span>
              <span v-if="idx < getCareerPathSteps(selectedCareerForCompare).length - 1" class="path-arrow">→</span>
            </div>
          </div>
          <div class="path-evidence-grid">
            <div class="path-evidence-item">
              <div class="evidence-label">社会需求与行业趋势</div>
              <div class="evidence-value">{{ getIndustryTrendText(selectedCareerForCompare) }}</div>
            </div>
            <div class="path-evidence-item">
              <div class="evidence-label">岗位数据关联性分析</div>
              <div class="evidence-value">{{ getAssociationEvidence(selectedCareerForCompare) }}</div>
            </div>
            <div class="path-evidence-item">
              <div class="evidence-label">个人擅长方向</div>
              <div class="evidence-value">{{ getPersonalStrengthText(selectedCareerForCompare) }}</div>
            </div>
          </div>
        </el-card>

        <!-- 加载状态 -->
        <div v-if="compareLoading" class="loading-state">
          <div class="loading-spinner">
            <el-icon class="loading-icon"><Loading /></el-icon>
            <span>正在分析技能差距...</span>
          </div>
        </div>

        <!-- 错误状态 -->
        <div v-else-if="compareError" class="error-state">
          <el-alert
            :title="compareError"
            type="error"
            :closable="false"
            show-icon
          />
        </div>

        <!-- 技能差距数据展示 -->
        <div v-else-if="skillGaps && skillGaps.length > 0" class="skill-gaps-content">
          <!-- 差距级别标签 -->
          <div class="gap-level-tabs">
            <el-radio-group v-model="activeGapLevel" size="small">
              <el-radio-button label="all">全部差距</el-radio-button>
              <el-radio-button :label="1">核心差距 (优先级: 高)</el-radio-button>
              <el-radio-button :label="2">次要差距 (优先级: 中)</el-radio-button>
            </el-radio-group>
          </div>

          <!-- 差距摘要卡片 -->
          <div class="gap-summary-cards">
            <el-card class="gap-summary-card">
              <template #header>
                <div class="card-header">
                  <el-icon><Warning /></el-icon>
                  <span>差距总览</span>
                </div>
              </template>
              <div class="summary-content">
                <div class="summary-item">
                  <span class="label">差距项总数:</span>
                  <span class="value">{{ filteredSkillGaps.length }} 项</span>
                </div>
                <div class="summary-item">
                  <span class="label">硬技能差距:</span>
                  <span class="value">{{ hardSkillCount }} 项</span>
                </div>
                <div class="summary-item">
                  <span class="label">软技能差距:</span>
                  <span class="value">{{ softSkillCount }} 项</span>
                </div>
                <div class="summary-item">
                  <span class="label">需要证书:</span>
                  <span class="value">{{ certificateCount }} 个</span>
                </div>
              </div>
            </el-card>
          </div>

          <!-- 差距详情列表 -->
          <div class="gap-details">
            <div v-for="(gap, index) in filteredSkillGaps" :key="gap.gap_id" class="gap-item">
              <!-- 差距级别标识 -->
              <div class="gap-level-badge" :class="`level-${gap.gap_level}`">
                <el-icon v-if="gap.gap_level === 1"><StarFilled /></el-icon>
                <el-icon v-else><Star /></el-icon>
                <span>差距级别 {{ gap.gap_level }}</span>
                <span class="level-desc">{{ getGapLevelDesc(gap.gap_level) }}</span>
              </div>

              <!-- 硬技能差距 -->
              <div class="skill-section" v-if="gap.hard_skill_gap">
                <div class="section-header">
                  <h4>
                    <el-icon><Cpu /></el-icon>
                    硬技能差距
                  </h4>
                  <el-tag type="danger" size="small">关键能力</el-tag>
                </div>
                <div class="skill-content">
                  <div class="gap-content">
                    <div class="gap-tags">
                      <el-tag 
                        v-for="(skill, idx) in parseSkills(gap.hard_skill_gap)" 
                        :key="idx"
                        type="danger"
                        effect="plain"
                        size="small"
                        class="skill-tag"
                      >
                        {{ skill }}
                      </el-tag>
                    </div>
                    
                    <!-- 推荐课程 -->
                    <div v-if="gap.required_course" class="recommendation">
                      <div class="recommend-title">
                        <el-icon><Reading /></el-icon>
                        <span>推荐课程</span>
                      </div>
                      <div class="course-list">
                        <div 
                          v-for="(course, idx) in parseCourses(gap.required_course)" 
                          :key="idx"
                          class="course-item"
                        >
                          <el-icon><VideoPlay /></el-icon>
                          <span>{{ course }}</span>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 软技能差距 -->
              <div class="skill-section" v-if="gap.soft_skill_gap">
                <div class="section-header">
                  <h4>
                    <el-icon><User /></el-icon>
                    软技能差距
                  </h4>
                  <el-tag type="warning" size="small">综合素质</el-tag>
                </div>
                <div class="skill-content">
                  <div class="gap-tags">
                    <el-tag 
                      v-for="(skill, idx) in parseSkills(gap.soft_skill_gap)" 
                      :key="idx"
                      type="warning"
                      effect="plain"
                      size="small"
                      class="skill-tag"
                    >
                      {{ skill }}
                    </el-tag>
                  </div>
                </div>
              </div>

              <!-- 需要证书 -->
              <div class="skill-section" v-if="gap.required_certificate">
                <div class="section-header">
                  <h4>
                    <el-icon><Document /></el-icon>
                    需要证书
                  </h4>
                  <el-tag type="success" size="small">资质认证</el-tag>
                </div>
                <div class="skill-content">
                  <div class="certificate-list">
                    <div 
                      v-for="(cert, idx) in parseCertificates(gap.required_certificate)" 
                      :key="idx"
                      class="certificate-item"
                    >
                      <div class="cert-badge">
                        <el-icon><Trophy /></el-icon>
                      </div>
                      <div class="cert-info">
                        <div class="cert-name">{{ cert }}</div>
                        <div class="cert-desc">国际认证，行业认可度高</div>
                      </div>
                      <el-button size="small" type="text" class="learn-more-btn">
                        了解详情
                        <el-icon><ArrowRight /></el-icon>
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 差距报告 -->
              <div class="gap-report" v-if="gap.gap_report_url">
                <div class="report-header">
                  <h4>
                    <el-icon><FolderOpened /></el-icon>
                    差距分析报告
                  </h4>
                  <span class="analysis-time">分析时间: {{ formatTime(gap.analysis_time) }}</span>
                </div>
                <div class="report-content">
                  <div class="report-preview">
                    <el-icon><Document /></el-icon>
                    <div class="report-info">
                      <div class="report-name">差距分析报告_{{ index + 1 }}.pdf</div>
                      <div class="report-size">约2.5MB</div>
                    </div>
                  </div>
                  <el-button 
                    type="primary" 
                    size="small" 
                    @click="downloadReport(gap.gap_report_url)"
                    class="download-btn"
                  >
                    <el-icon><Download /></el-icon>
                    下载报告
                  </el-button>
                </div>
              </div>

              <!-- 分隔线 -->
              <div class="gap-divider" v-if="index < filteredSkillGaps.length - 1"></div>
            </div>
          </div>

          <!-- 学习建议 -->
          <div class="learning-suggestion">
            <el-card>
              <template #header>
                <div class="card-header">
                  <el-icon><MagicStick /></el-icon>
                  <span>AI学习建议</span>
                </div>
              </template>
              <div class="suggestion-content">
                <p>基于您的技能差距分析，我们建议：</p>
                <div class="suggestion-list">
                  <div class="suggestion-item">
                    <el-icon><CircleCheck /></el-icon>
                    <span>优先学习核心差距(级别1)中的硬技能，建议学习时长: 3-4个月</span>
                  </div>
                  <div class="suggestion-item">
                    <el-icon><CircleCheck /></el-icon>
                    <span>软技能可结合日常工作实践逐步提升，建议每日练习30分钟</span>
                  </div>
                  <div class="suggestion-item">
                    <el-icon><CircleCheck /></el-icon>
                    <span>证书获取建议分阶段进行，先从基础认证开始</span>
                  </div>
                </div>
              </div>
            </el-card>
          </div>
        </div>

        <!-- 无结构化差距时：虚拟职业体验 + 测评摘要可解释性 -->
        <div v-else class="virtual-gap-fallback">
          <el-card class="virtual-career-card" shadow="never">
            <template #header>
              <div class="card-header virtual-header">
                <el-icon><Compass /></el-icon>
                <span>虚拟职业体验（创新点）</span>
              </div>
            </template>
            <p class="virtual-lead">
              先快速「体验」目标岗位在做什么，再对照自己的现状，比只看分数更有体感。
            </p>
            <div class="virtual-block">
              <h4>这个职业日常在做什么？</h4>
              <p>
                「{{ selectedCareerForCompare.career?.career_name || '该岗位' }}」通常需要：
                与业务/产品对齐目标、把问题拆成可执行任务、用工具与协作落地交付，并持续复盘指标与风险。
                不同公司侧重不同：有的偏执行与工程化，有的偏探索与方案设计。
              </p>
            </div>
            <div class="virtual-block">
              <h4>自测三个问题（可心里回答）</h4>
              <ol class="virtual-questions">
                <li>若明天就要承接该岗位的一个真实需求，你最担心的是「技术」「沟通」还是「业务理解」？</li>
                <li>你过去哪段经历最接近这个岗位的一天？缺了哪一块？</li>
                <li>你愿意为补齐短板投入的时间节奏是：每天一点 / 周末集中 / 假期冲刺？</li>
              </ol>
            </div>
            <div class="virtual-block" v-if="compareReportInsight">
              <h4>来自 AI 深度测评的摘要（可解释差距线索）</h4>
              <p class="report-insight-text">{{ compareReportInsight }}</p>
            </div>
            <div class="virtual-actions">
              <el-button type="primary" plain @click="refreshGapData">重新拉取差距数据</el-button>
              <span class="virtual-hint">完成测评并<strong>生成报告</strong>后，系统会把差距写入数据库；若列表 match_id 与报告不一致，已自动按岗位名解析重试。</span>
            </div>
          </el-card>
          <div v-if="!compareReportInsight" class="no-data-state">
            <el-empty description="暂无结构化技能差距条目；可先使用上方虚拟体验，或完成深度测评后重试">
              <el-button type="primary" @click="refreshGapData">重新分析</el-button>
            </el-empty>
          </div>
        </div>
      </div>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="compareDialogVisible = false">关闭</el-button>
          <el-button 
            type="primary" 
            @click="generateLearningPlan"
            :disabled="!canGenerateLearningPlan"
          >
            <el-icon><MagicStick /></el-icon>
            生成学习计划
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'

// 导入图标
import {
  ArrowLeft, ArrowDown, Back, User, Refresh, Download, Search,
  Star, StarFilled, More, Flag, Document, Compass, OfficeBuilding,
  Money, ChatDotRound, Reading, PieChart, DataAnalysis, Lightning,
  MagicStick, RefreshRight, List, TrendCharts, QuestionFilled, Message,
  // 新增图标
  Warning, Cpu, VideoPlay, Trophy, ArrowRight, FolderOpened, Loading, CircleCheck
} from '@element-plus/icons-vue'

const router = useRouter()

// 用户信息
const username = ref(localStorage.getItem('username') || '用户')
const userId = ref(Number(localStorage.getItem('userId')) || 0)
const portraitTargetCareer = ref('')
const userAvatar = ref(localStorage.getItem('avatar') || 'https://picsum.photos/id/1005/40/40')

// 数据状态
const loading = ref(true)
const careerMatches = ref([])
const apiResponseStatus = ref('')
const dataStructure = ref('')
const showDebug = ref(true) // 开发时可以设为true，生产环境设为false

// 筛选状态
const sortBy = ref('score')
const filterDimension = ref('all')
const searchKeyword = ref('')

// 对话框状态
const detailDialogVisible = ref(false)
const selectedCareer = ref(null)

// 新增：对比分析相关状态
const compareDialogVisible = ref(false)
const selectedCareerForCompare = ref(null)
const skillGaps = ref([])
/** 最新测评报告摘要：用于无结构化差距时的可解释性与生成学习计划兜底 */
const compareReportInsight = ref('')

const canGenerateLearningPlan = computed(() => {
  const hasGaps = skillGaps.value && skillGaps.value.length > 0
  const hasInsight = !!(compareReportInsight.value && compareReportInsight.value.trim())
  return hasGaps || hasInsight
})
const compareLoading = ref(false)
const compareError = ref('')
const activeGapLevel = ref('all')
const portraitAbilityData = ref(null)
const abilityDataSource = ref({
  quick: false,
  upload: false,
  deep: false
})

// 计算属性
const filteredCareers = computed(() => {
  let filtered = [...careerMatches.value]
  
  // 维度筛选
  if (filterDimension.value !== 'all') {
    filtered = filtered.filter(career => 
      career.match_dimension === filterDimension.value
    )
  }
  
  // 关键词搜索
  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    filtered = filtered.filter(career => {
      const careerName = career.career?.career_name?.toLowerCase() || ''
      const industry = career.career?.industry?.toLowerCase() || ''
      const reason = career.recommend_reason?.toLowerCase() || ''
      
      return (
        careerName.includes(keyword) ||
        industry.includes(keyword) ||
        reason.includes(keyword)
      )
    })
  }
  
  // 排序
  if (sortBy.value === 'score') {
    filtered.sort((a, b) => b.match_score - a.match_score)
  } else if (sortBy.value === 'priority') {
    filtered.sort((a, b) => parseInt(a.recommend_priority) - parseInt(b.recommend_priority))
  } else if (sortBy.value === 'time') {
    filtered.sort((a, b) => new Date(b.update_time) - new Date(a.update_time))
  }
  
  return filtered
})

const topMatchScore = computed(() => {
  if (careerMatches.value.length === 0) return 0
  return Math.max(...careerMatches.value.map(c => c.match_score))
})

const avgMatchScore = computed(() => {
  if (careerMatches.value.length === 0) return 0
  const sum = careerMatches.value.reduce((acc, c) => acc + c.match_score, 0)
  return Math.round(sum / careerMatches.value.length)
})

const dimensionStats = computed(() => {
  const stats = {}
  
  careerMatches.value.forEach(career => {
    const dim = career.match_dimension
    if (!stats[dim]) {
      stats[dim] = { count: 0, totalScore: 0 }
    }
    stats[dim].count++
    stats[dim].totalScore += career.match_score
  })
  
  return Object.entries(stats).map(([name, data]) => ({
    name,
    count: data.count,
    percentage: Math.round(data.totalScore / data.count),
    description: getDimensionDescription(name)
  }))
})

// 新增：技能差距计算属性
const filteredSkillGaps = computed(() => {
  if (!skillGaps.value) return []
  
  if (activeGapLevel.value === 'all') {
    return skillGaps.value
  }
  
  return skillGaps.value.filter(gap => gap.gap_level === activeGapLevel.value)
})

const hardSkillCount = computed(() => {
  return filteredSkillGaps.value.filter(gap => gap.hard_skill_gap).length
})

const softSkillCount = computed(() => {
  return filteredSkillGaps.value.filter(gap => gap.soft_skill_gap).length
})

const certificateCount = computed(() => {
  return filteredSkillGaps.value.filter(gap => gap.required_certificate).length
})

const getPortraitDimensionPayload = () => {
  const report = portraitAbilityData.value?.report_json || {}
  const byReport = report?.abilityScorecard?.fourDimensionScores
  const byInit = report?.employmentAbilityScores?.dimensionScores
  const byInitWeights = report?.employmentAbilityScores?.dimensionWeights
  if (byReport && typeof byReport === 'object') {
    return {
      scores: byReport,
      weights: byInitWeights || {
        basicRequirement: 0.25,
        occupationalSkill: 0.4,
        professionalQuality: 0.2,
        developmentPotential: 0.15
      }
    }
  }
  if (byInit && typeof byInit === 'object') {
    return {
      scores: byInit,
      weights: byInitWeights || {
        basicRequirement: 0.25,
        occupationalSkill: 0.4,
        professionalQuality: 0.2,
        developmentPotential: 0.15
      }
    }
  }
  return null
}

const getFourDimensionScores = (career) => {
  const portraitPayload = getPortraitDimensionPayload()
  if (portraitPayload) {
    const s = portraitPayload.scores
    const w = portraitPayload.weights
    return [
      { key: 'basic', name: '基础要求', score: Number(s.basicRequirementScore || 0), weight: Number(w.basicRequirement || 0.25) },
      { key: 'skill', name: '职业技能', score: Number(s.occupationalSkillScore || 0), weight: Number(w.occupationalSkill || 0.4) },
      { key: 'quality', name: '职业素养', score: Number(s.professionalQualityScore || 0), weight: Number(w.professionalQuality || 0.2) },
      { key: 'potential', name: '发展潜力', score: Number(s.developmentPotentialScore || 0), weight: Number(w.developmentPotential || 0.15) }
    ].map(item => ({ ...item, score: Math.max(0, Math.min(100, Math.round(item.score))) }))
  }

  const match = Number(career?.match_score || 0)
  const dim = String(career?.match_dimension || '')
  const boost = dim.includes('技能') ? 6 : dim.includes('素养') ? 5 : 4
  const base = {
    basic: Math.max(45, Math.min(98, Math.round(match * 0.9 + 8))),
    skill: Math.max(40, Math.min(98, Math.round(match + boost))),
    quality: Math.max(42, Math.min(98, Math.round(match * 0.92 + 6))),
    potential: Math.max(38, Math.min(96, Math.round(match * 0.84 + 7)))
  }
  return [
    { key: 'basic', name: '基础要求', score: base.basic, weight: 0.25 },
    { key: 'skill', name: '职业技能', score: base.skill, weight: 0.4 },
    { key: 'quality', name: '职业素养', score: base.quality, weight: 0.2 },
    { key: 'potential', name: '发展潜力', score: base.potential, weight: 0.15 }
  ]
}

const getWeightedOverallScore = (career) => {
  const items = getFourDimensionScores(career)
  const weighted = items.reduce((sum, item) => sum + Number(item.score || 0) * Number(item.weight || 0), 0)
  return Math.round(weighted)
}

const clampPercent = (n) => Math.max(0, Math.min(100, Math.round(Number(n || 0))))

const getAbilityDetailRows = (career) => {
  const report = portraitAbilityData.value?.report_json || {}
  const subScores = report?.employmentAbilityScores?.subScores || {}
  const ev = report?.employmentAbilityScores?.evidenceSummary || {}
  const profileHint = String(career?.match_dimension || '')
  const rows = [
    {
      key: 'hardSkill',
      name: '专业技能',
      required: 90,
      current: clampPercent(subScores.hardSkillScore ?? subScores.skillMatchScore ?? (profileHint.includes('技能') ? 78 : 68)),
      evidence: `命中核心技能 ${Number(ev.requiredSkillCount || 0)} 项`
    },
    {
      key: 'certificate',
      name: '证书',
      required: 75,
      current: clampPercent(subScores.certificateScore ?? (Number(ev.certificateCount || 0) > 0 ? 80 : 55)),
      evidence: `证书条目 ${Number(ev.certificateCount || 0)} 个`
    },
    {
      key: 'innovation',
      name: '创新能力',
      required: 70,
      current: clampPercent(subScores.projectScore ?? 60),
      evidence: '依据项目经历/创新关键词命中'
    },
    {
      key: 'learning',
      name: '学习能力',
      required: 78,
      current: clampPercent(subScores.learningCommitmentScore ?? 65),
      evidence: '依据周学习投入时长与持续性'
    },
    {
      key: 'pressure',
      name: '抗压能力',
      required: 72,
      current: clampPercent(subScores.softPowerScore ?? 62),
      evidence: '依据实习/项目文本中的抗压线索'
    },
    {
      key: 'communication',
      name: '沟通能力',
      required: 75,
      current: clampPercent(subScores.softPowerScore ?? 64),
      evidence: '依据沟通表达关键词与面试反馈'
    },
    {
      key: 'internship',
      name: '实习能力',
      required: 80,
      current: clampPercent(subScores.internshipScore ?? 58),
      evidence: `实习经历证据长度 ${Math.min(120, Number(ev.resumeTextLength || 0))}`
    }
  ]
  return rows.map((r) => ({ ...r, gap: clampPercent(r.required - r.current) }))
}

const copyAbilityDetailToReport = (career) => {
  const targetCareer = career?.career?.career_name || '目标岗位'
  const lines = getAbilityDetailRows(career).map((row) =>
    `- ${row.name}：岗位要求 ${row.required}，学生现状 ${row.current}，差值 ${row.gap}；证据：${row.evidence}`
  )
  const snippet = [
    '## 人岗匹配能力项评分明细',
    `目标岗位：${targetCareer}`,
    ...lines
  ].join('\n')

  localStorage.setItem('careerAbilityDetailSnippet', JSON.stringify({
    careerName: targetCareer,
    snippet,
    createdAt: Date.now()
  }))

  ElMessage.success('已复制到报告草稿队列，正在跳转报告工作台')
  router.push('/task#career-report-workbench')
}

const getAbilityDiagnosisItems = (career) => {
  const rows = getAbilityDetailRows(career)
  const diagnosisMap = {
    hardSkill: {
      problem: '核心技术栈覆盖不足，岗位要求技能命中偏低。',
      suggestion: '优先补齐岗位Top技能，完成2个针对性项目并沉淀作品说明。'
    },
    certificate: {
      problem: '证书或认证条目不足，客观能力背书偏弱。',
      suggestion: '补充1-2个岗位认可证书，并在简历中突出证书对应能力。'
    },
    innovation: {
      problem: '创新实践证据不足，项目优化与改进案例偏少。',
      suggestion: '为现有项目增加优化迭代记录，补充“问题-方案-效果”闭环。'
    },
    learning: {
      problem: '学习投入节奏不稳定，阶段性强化不足。',
      suggestion: '设定周学习时长底线并执行双周复评，形成可追踪学习日志。'
    },
    pressure: {
      problem: '抗压场景证据不足，复杂任务处理能力展示不够。',
      suggestion: '补充高压场景案例（deadline/故障处理），并输出复盘记录。'
    },
    communication: {
      problem: '沟通表达证据不足，跨团队协作案例偏少。',
      suggestion: '补充需求澄清、汇报表达和协作推进的可量化案例。'
    },
    internship: {
      problem: '实习/实战经历不足，岗位即战力证明较弱。',
      suggestion: '优先补充实习或真实项目经历，强调角色职责与产出结果。'
    }
  }
  return rows
    .filter((r) => r.gap > 8)
    .sort((a, b) => b.gap - a.gap)
    .map((r) => ({
      key: r.key,
      name: r.name,
      gap: r.gap,
      level: r.gap >= 16 ? 'high' : r.gap >= 10 ? 'mid' : 'low',
      problem: diagnosisMap[r.key]?.problem || '能力项与岗位要求仍存在差距。',
      suggestion: diagnosisMap[r.key]?.suggestion || '建议分阶段补齐短板并持续复评。'
    }))
}

const getWeakDimensionsFromDiagnosis = (career) => {
  const items = getAbilityDiagnosisItems(career)
  const map = {
    hardSkill: '技术能力',
    certificate: '技术能力',
    innovation: '逻辑思维',
    learning: '技能掌握进度',
    pressure: '沟通表达',
    communication: '沟通表达',
    internship: '技能掌握进度'
  }
  return Array.from(new Set(items.map((x) => map[x.key]).filter(Boolean)))
}

const pushImprovementPlan = async (career) => {
  const diagnosis = getAbilityDiagnosisItems(career)
  if (!diagnosis.length) {
    ElMessage.success('当前能力短板不明显，建议保持学习节奏并持续复评')
    return
  }

  const weakDimensions = getWeakDimensionsFromDiagnosis(career)
  try {
    await axios.post('http://127.0.0.1:8080/api/learning/auto-tune-plan', {
      username: username.value,
      source: 'ability_gap',
      weakDimensions
    })
    ElMessage.success(`已按短板生成调参任务（${weakDimensions.join('、')}）`)
  } catch (error) {
    console.warn('pushImprovementPlan failed:', error)
    ElMessage.warning('自动调参接口调用失败，已为你准备本地学习任务建议')
  }

  const first = diagnosis[0]
  const cachedTask = {
    title: `短板强化：${first.name}`,
    description: first.suggestion,
    resourceUrl: 'https://www.bilibili.com/',
    resourceType: 'article',
    source: 'ability_gap_diagnosis',
    createdAt: Date.now()
  }
  localStorage.setItem(`current_learning_task_${username.value}`, JSON.stringify(cachedTask))
}

const pushFirstTaskToHome = (career) => {
  const diagnosis = getAbilityDiagnosisItems(career)
  if (!diagnosis.length) {
    ElMessage.success('当前暂无明显短板，无需推送首页任务')
    return
  }
  const first = diagnosis[0]
  const task = {
    title: `短板强化：${first.name}`,
    description: first.suggestion,
    resourceUrl: 'https://www.bilibili.com/',
    resourceType: 'article',
    source: 'ability_gap_diagnosis',
    createdAt: Date.now()
  }
  localStorage.setItem(`current_learning_task_${username.value}`, JSON.stringify(task))
  ElMessage.success('已推送到首页学习任务入口，正在跳转继续学习')
  router.push('/userLearnProceed')
}

const loadPortraitAbilityData = async () => {
  try {
    const uid = userId.value
    const quickRaw = localStorage.getItem('quickAssessmentResult') || ''
    abilityDataSource.value.quick = !!quickRaw
    abilityDataSource.value.deep = !!sessionStorage.getItem(`ai_deep_assessment_${uid}`)
    if (!uid) return

    // Spring 深度测评报告（assessmentReport）也应视为“AI深测已接入”
    // 说明：sessionStorage 的 ai_deep_assessment_* 只是会话标记，刷新/换端会丢；
    // 以服务端已生成报告为准更符合验收口径。
    try {
      const rr = await axios.get('http://127.0.0.1:8080/getusereportbyusername', {
        params: { username: username.value },
        timeout: 12000
      })
      const rep = rr.data?.data?.assessmentReport || null
      const hasSpringDeep =
        !!rep &&
        (String(rep.ai_interpretation || rep.values_summary || rep.career_recommendation || '').trim().length > 0 ||
          Number(rep.personality_score || 0) > 0 ||
          Number(rep.interest_score || 0) > 0 ||
          String(rep.skill_score || '').trim().length > 0)
      if (hasSpringDeep) {
        abilityDataSource.value.deep = true
        try {
          sessionStorage.setItem(`ai_deep_assessment_${uid}`, JSON.stringify({ source: 'spring_report', ts: Date.now() }))
        } catch {
          /* ignore */
        }
      }
    } catch (e) {
      // ignore: deep 不应因报告拉取失败而阻断页面
    }

    const response = await axios.get('http://127.0.0.1:3000/api/portrait/detail', {
      params: { userId: uid }
    })
    const row = response.data?.data || null
    portraitAbilityData.value = row
    abilityDataSource.value.upload = !!row
    const report = row?.report_json || {}
    if (report?.abilityScorecard || report?.employmentAbilityScores) {
      abilityDataSource.value.deep = true
    }
  } catch (error) {
    console.warn('loadPortraitAbilityData failed:', error?.message || error)
  }
}

const getCareerPathSteps = (career) => {
  const role = String(career?.career?.career_name || '').trim() || '目标岗位'
  const roleLower = role.toLowerCase()
  if (roleLower.includes('ui') || role.includes('视觉') || role.includes('设计')) {
    return [role, '资深体验设计师/设计组长', '设计总监/创意总监']
  }
  if (role.includes('前端') || role.includes('后端') || role.includes('开发') || roleLower.includes('engineer')) {
    return [role, '资深工程师/技术负责人', '技术经理/架构负责人']
  }
  if (role.includes('测试') || roleLower.includes('qa')) {
    return [role, '测试专家/质量负责人', '测试经理/质量总监']
  }
  if (role.includes('产品')) {
    return [role, '资深产品经理', '产品总监/业务负责人']
  }
  return [role, `资深${role}`, `${role}负责人/总监`]
}

const getIndustryTrendText = (career) => {
  const score = Number(career?.match_score || 0)
  if (score >= 80) return '需求高、岗位扩张快，建议优先走垂直晋升路径'
  if (score >= 65) return '需求稳定、竞争中等，建议“核心技能 + 项目经历”双线推进'
  return '竞争较强、门槛偏高，建议先走过渡岗位并补齐关键短板'
}

const getAssociationEvidence = (career) => {
  const score = Number(career?.match_score || 0)
  const basis = String(career?.match_basis || 'AHP综合评分')
  return `当前岗位与个人画像匹配度 ${score}%，依据为${basis}，并结合技能差距条目自动确定优先补强模块。`
}

const getPersonalStrengthText = (career) => {
  const dim = String(career?.match_dimension || '综合维度')
  const priority = getPriorityText(String(career?.recommend_priority || '3'))
  return `你在「${dim}」维度表现更优，当前为「${priority}」，建议围绕该优势先做项目深化，再补齐短板。`
}

const currentYear = computed(() => new Date().getFullYear())

// 主要方法
const loadData = async () => {
  loading.value = true
  apiResponseStatus.value = '请求中...'
  await loadPortraitAbilityData()
  
  try {
    const response = await axios.get('http://127.0.0.1:8080/getCareerMatchByUsername', {
      params: { username: username.value }
    })
    
    console.log('完整的API响应:', response)
    apiResponseStatus.value = `状态码: ${response.status}, 业务码: ${response.data.code}`
    
    if (response.data.code === 0) {
      const list = response.data.data || []
      console.log('career_match_result列表:', list)

      try {
        const pr = await axios.get('http://127.0.0.1:8080/getuserportraitbyusername', {
          params: { username: username.value }
        })
        const pt = pr.data?.data?.portrait?.personality_trait
        if (pt && typeof pt === 'string' && pt.trim().startsWith('{')) {
          const o = JSON.parse(pt)
          portraitTargetCareer.value = String(o.targetCareer || '').trim()
        } else {
          portraitTargetCareer.value = ''
        }
      } catch {
        portraitTargetCareer.value = ''
      }
      
      if (list.length > 0) {
        const favKey = `favorites_${username.value}`
        const favorites = JSON.parse(localStorage.getItem(favKey) || '[]')
        const favCareerNames = new Set(favorites.map(f => f.careerName))
        const isFav = (job, serverFlag) => {
          if (serverFlag === 1 || serverFlag === true) return 1
          return favCareerNames.has(job) ? 1 : 0
        }
        const cards = []
        const reason = (job) =>
          `基于AI深度测评与能力画像，「${job}」为推荐岗位之一——请通过收藏确定最终目标职业。`
        let order = 0
        for (const item of list) {
          if (item.top1Job) {
            order += 1
            cards.push({
              match_id: item.matchId,
              match_score: item.matchScore != null ? Math.round(Number(item.matchScore)) : 0,
              match_dimension: '技能匹配',
              match_basis: `AHP综合评分: ${item.matchScore}分`,
              recommend_reason: reason(item.top1Job),
              recommend_priority: String(Math.min(order, 3)),
              is_favorite: isFav(item.top1Job, item.isFavorite ?? item.is_favorite),
              career: {
                career_name: item.top1Job,
                industry: '综合评估',
                description: '基于COMET能力模型与AHP层次分析法综合评估',
                salary_range: '薪资面议',
                demand_trend: '需求稳定'
              }
            })
          }
          if (item.top2Job && item.top2Score != null && item.top2Score !== '') {
            order += 1
            cards.push({
              match_id: item.matchId,
              match_score: Math.round(Number(item.top2Score)),
              match_dimension: '技能匹配',
              match_basis: `AHP综合评分: ${item.top2Score}分`,
              recommend_reason: reason(item.top2Job),
              recommend_priority: String(Math.min(order, 3)),
              is_favorite: isFav(item.top2Job, 0),
              career: {
                career_name: item.top2Job,
                industry: '综合评估',
                description: '同一条匹配记录中的次优岗位（与上一岗位共用差距分析）',
                salary_range: '薪资面议',
                demand_trend: '需求稳定'
              }
            })
          }
        }
        careerMatches.value = cards
        ElMessage.success(`成功加载 ${careerMatches.value.length} 个职业匹配结果`)
      } else {
        ElMessage.info('暂无职业匹配数据，请先完成AI测评')
        careerMatches.value = []
      }
    } else {
      ElMessage.error(response.data.msg || '数据加载失败')
      careerMatches.value = []
    }
  } catch (error) {
    console.error('加载数据失败:', error)
    apiResponseStatus.value = `请求异常: ${error.message}`
    ElMessage.error(`网络请求失败: ${error.message}`)
    careerMatches.value = []
  } finally {
    loading.value = false
    console.log('最终careerMatches数据:', careerMatches.value)
  }
}

// 辅助方法
const getPriorityTagType = (priority) => {
  switch (priority) {
    case '1': return 'danger'
    case '2': return 'warning'
    case '3': return 'info'
    default: return 'default'
  }
}

const getPriorityText = (priority) => {
  switch (priority) {
    case '1': return '优先推荐'
    case '2': return '次优推荐'
    case '3': return '一般推荐'
    default: return '待定'
  }
}

const getDimensionTagType = (dimension) => {
  const dimensionMap = {
    '性格+兴趣': 'success',
    '技能匹配': 'primary',
    '兴趣匹配': 'warning',
    '技能+兴趣': 'danger'
  }
  return dimensionMap[dimension] || 'info'
}

const getScoreColor = (score) => {
  if (score >= 85) return '#67c23a'
  if (score >= 70) return '#e6a23c'
  if (score >= 55) return '#409eff'
  return '#909399'
}

const getDimensionColor = (dimension) => {
  const colorMap = {
    '性格+兴趣': '#67c23a',
    '技能匹配': '#409eff',
    '兴趣匹配': '#e6a23c',
    '技能+兴趣': '#f56c6c'
  }
  return colorMap[dimension] || '#909399'
}

const getDimensionDescription = (dimension) => {
  const descMap = {
    '性格+兴趣': '基于你的性格特质和职业兴趣综合评估',
    '技能匹配': '主要考察你当前技能与岗位要求的匹配度',
    '兴趣匹配': '基于你的职业兴趣偏好进行推荐',
    '技能+兴趣': '综合技能水平和兴趣倾向的双重评估'
  }
  return descMap[dimension] || '多维评估结果'
}

// 新增：技能差距辅助方法
const parseSkills = (skillString) => {
  if (!skillString) return []
  // 假设技能用顿号、逗号或分号分隔
  return skillString.split(/[、,;]/).map(s => s.trim()).filter(s => s)
}

const parseCourses = (courseString) => {
  if (!courseString) return []
  // 假设课程用书名号《》包裹，用顿号分隔
  const matches = courseString.match(/《([^》]+)》/g)
  return matches ? matches.map(c => c.replace(/《|》/g, '')) : [courseString]
}

const parseCertificates = (certString) => {
  if (!certString) return []
  return certString.split(/[、,]/).map(c => c.trim()).filter(c => c)
}

const getGapLevelDesc = (level) => {
  const descMap = {
    1: '核心差距 - 需优先解决',
    2: '次要差距 - 可逐步提升',
    3: '附加差距 - 锦上添花'
  }
  return descMap[level] || '一般差距'
}

const formatTime = (timeString) => {
  if (!timeString) return '未知时间'
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 交互方法
const refreshData = () => {
  loadData()
  ElMessage.info('正在刷新数据...')
}

const goBack = () => {
  router.push('/userhome')
}

const gotoProfile = () => {
  router.push('/userprofile')
}

const exportReport = () => {
  ElMessage.success('正在生成职业匹配报告...')
}

const toggleFavorite = async (career) => {
  try {
    career.is_favorite = career.is_favorite === 1 ? 0 : 1
    const action = career.is_favorite === 1 ? '收藏' : '取消收藏'
    
    // 保存到 localStorage（key: favorites_${username}）
    const favKey = `favorites_${username.value}`
    let favorites = JSON.parse(localStorage.getItem(favKey) || '[]')
    
    if (career.is_favorite === 1) {
      // 收藏：添加到列表
      if (!favorites.find(f => f.careerName === career.career?.career_name)) {
       favorites.push({
          careerName: career.career?.career_name,
          matchScore: career.match_score,
          matchId: career.match_id,
          industry: career.career?.industry || '综合评估',
          salaryRange: career.career?.salary_range || '薪资面议',
          skillCount: 0
        })
      }
    } else {
      // 取消收藏：从列表移除
      favorites = favorites.filter(f => f.careerName !== career.career?.career_name)
    }
    
    localStorage.setItem(favKey, JSON.stringify(favorites))

    // 同步写入后端数据库（持久化）
    if (career.match_id) {
      try {
        await axios.post('http://127.0.0.1:8080/updateCareerFavorite', {
          matchId: career.match_id,
          isFavorite: career.is_favorite
        })
      } catch (e) {
        console.warn('收藏同步后端失败，已保存本地', e)
      }
    }

    ElMessage.success(`${action}成功`)
  } catch (error) {
    console.error('更新收藏状态失败:', error)
    ElMessage.error('操作失败，请重试')
  }
}

const viewCareerDetail = (career) => {
  selectedCareer.value = career
  detailDialogVisible.value = true
}

// 新增：对比分析功能
const compareWithOthers = async (career) => {
  selectedCareerForCompare.value = career
  compareDialogVisible.value = true
  await loadSkillGaps(career.match_id, career.career?.career_name)
}

const loadSkillGaps = async (match_id, careerJobName = '') => {
  compareLoading.value = true
  compareError.value = ''
  compareReportInsight.value = ''

  const applyGapPayload = (data) => {
    if (Array.isArray(data) && data.length > 0) {
      const firstItem = data[0]
      skillGaps.value = firstItem.skillGap || []
    } else if (data && data.skillGap) {
      skillGaps.value = data.skillGap
    } else {
      skillGaps.value = []
    }
  }

  try {
    const response = await axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/searchskillgapResolve',
      params: {
        username: username.value,
        match_id,
        career_name: careerJobName || undefined
      }
    })

    console.log('技能差距数据响应(resolve):', response.data)

    if (response.data.code === 0 && response.data.data) {
      applyGapPayload(response.data.data)
      if (skillGaps.value.length > 0) {
        ElMessage.success(`已加载 ${skillGaps.value.length} 条技能差距分析`)
      } else {
        ElMessage.info('数据库中暂无差距条目，已展示虚拟职业体验；可拉取测评摘要')
      }
    } else {
      compareError.value = response.data.msg || '数据加载失败'
      ElMessage.error(compareError.value)
      skillGaps.value = []
    }

    if (!skillGaps.value.length) {
      try {
        const rr = await axios.get('http://127.0.0.1:8080/getusereportbyusername', {
          params: { username: username.value },
          timeout: 12000
        })
        const rep = rr.data?.data?.assessmentReport
        const text = rep?.ai_interpretation || rep?.values_summary || ''
        compareReportInsight.value = typeof text === 'string' ? text.trim().slice(0, 1200) : ''
        if (compareReportInsight.value) {
          ElMessage.info('已加载测评报告摘要，可用于理解差距与生成学习计划')
        }
      } catch (e) {
        console.warn('拉取测评报告摘要失败', e)
      }
    }
  } catch (error) {
    console.error('加载技能差距失败:', error)
    compareError.value = `请求失败: ${error.message}`
    ElMessage.error('加载技能差距数据失败')
    skillGaps.value = []
    try {
      const rr = await axios.get('http://127.0.0.1:8080/getusereportbyusername', {
        params: { username: username.value },
        timeout: 12000
      })
      const rep = rr.data?.data?.assessmentReport
      const text = rep?.ai_interpretation || rep?.values_summary || ''
      compareReportInsight.value = typeof text === 'string' ? text.trim().slice(0, 1200) : ''
    } catch {
      /* ignore */
    }
  } finally {
    compareLoading.value = false
  }
}

const viewLearningPath = (career) => {
  // 获取真正的职业ID（从 career.career.id 或其他字段）
  const careerId = career.career?.id || career.match_id
  router.push({
    path: '/learning-path',
    query: {
      career_id: careerId,
      career_name: career.career?.career_name,
      match_score: career.match_score
    }
  })
}

const goReportWorkbench = () => {
  router.push('/task#career-report-workbench')
}

const sortCareers = () => {
  // 排序逻辑已在计算属性中实现
  console.log('排序方式:', sortBy.value)
}

const filterCareers = () => {
  // 筛选逻辑已在计算属性中实现
  console.log('筛选条件:', filterDimension.value, searchKeyword.value)
}

const generatePlan = () => {
  // 统一走结构化学习计划生成逻辑，避免跳转到不存在路由
  if (!selectedCareerForCompare.value && careerMatches.value.length > 0) {
    selectedCareerForCompare.value = careerMatches.value[0]
  }
  generateLearningPlan()
}

const retakeAssessment = () => {
  ElMessageBox.confirm(
    '重新测评将更新你的能力画像，可能需要10-15分钟，是否继续？',
    '重新测评',
    {
      confirmButtonText: '开始测评',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    router.push('/userAi')
  })
}

const viewAllCareers = () => {
  ElMessage.info('查看所有职业库')
}

const viewFullAnalysis = () => {
  ElMessage.info('查看详细分析报告')
}

const gotoHelp = () => {
  router.push('/help')
}

const viewReport = () => {
  exportReport()
}

const contactAdvisor = () => {
  ElMessage.info('正在为您连接职业顾问...')
}

// 新增：技能差距相关方法
const refreshGapData = () => {
  if (selectedCareerForCompare.value) {
    loadSkillGaps(
      selectedCareerForCompare.value.match_id,
      selectedCareerForCompare.value.career?.career_name
    )
  }
}

const downloadReport = (reportUrl) => {
  if (!reportUrl) {
    ElMessage.warning('暂无报告文件')
    return
  }
  
  // 如果是相对路径，转换为完整URL
  const fullUrl = reportUrl.startsWith('http') 
    ? reportUrl 
    : `http://127.0.0.1:8080${reportUrl}`
  
  // 创建下载链接
  const link = document.createElement('a')
  link.href = fullUrl
  link.target = '_blank'
  link.download = '技能差距分析报告.pdf'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  
  ElMessage.success('正在下载报告...')
}

const buildSyntheticSkillGapsFromInsight = () => {
  const c = selectedCareerForCompare.value
  const job = c?.career?.career_name || '目标岗位'
  const insight = compareReportInsight.value?.trim() || ''
  return [
    {
      gap_id: 0,
      match_id: c?.match_id ?? 0,
      gap_level: 1,
      hard_skill_gap: insight
        ? `【测评摘要转化】${insight.slice(0, 600)}${insight.length > 600 ? '…' : ''}`
        : `【虚拟体验】针对「${job}」请先列出 3 条你认为最难补齐的能力，再拆成周计划。`,
      required_course: '结合学校课程、官方文档与 1 个小项目闭环练习',
      soft_skill_gap: '沟通对齐、书面表达、时间管理',
      required_certificate: '按目标企业 JD 准备相关认证',
      gap_report_url: '',
      analysis_time: '',
      update_time: ''
    }
  ]
}

const buildPhasePlans = (careerName) => {
  const now = new Date()
  const shortEnd = new Date(now)
  shortEnd.setMonth(shortEnd.getMonth() + 3)
  const midEnd = new Date(now)
  midEnd.setMonth(midEnd.getMonth() + 6)
  const fmt = (d) => d.toISOString().slice(0, 19).replace('T', ' ')
  return [
    {
      plan_name: `${careerName}-短期成长计划（0-3个月）`,
      progress: 0,
      status: 0,
      start_time: fmt(now),
      end_time: fmt(shortEnd)
    },
    {
      plan_name: `${careerName}-中期进阶计划（3-6个月）`,
      progress: 0,
      status: 0,
      start_time: fmt(shortEnd),
      end_time: fmt(midEnd)
    }
  ]
}

const generateLearningPlan = async () => {
  if (!canGenerateLearningPlan.value) {
    ElMessage.warning('请先打开「对比分析」加载数据，或完成深度测评以生成报告摘要。')
    return
  }

  const gaps =
    skillGaps.value && skillGaps.value.length > 0
      ? skillGaps.value
      : buildSyntheticSkillGapsFromInsight()

  ElMessageBox.confirm(
    skillGaps.value && skillGaps.value.length > 0
      ? '将根据技能差距分析结果生成个性化学习计划，是否继续？'
      : '当前使用测评摘要与虚拟体验生成学习规划（结构化差距条目较少），是否继续？',
    '生成学习计划',
    {
      confirmButtonText: '生成',
      cancelButtonText: '取消',
      type: 'info'
    }
  ).then(async () => {
    const userId = Number(localStorage.getItem('userId') || 0)
    const selected = selectedCareerForCompare.value || {}
    const careerName = selected?.career?.career_name || '目标职业'
    const careerId = Number(selected?.career?.id || selected?.career_id || 0)

    if (!userId || !careerId) {
      ElMessage.error('缺少用户或职业信息，无法生成学习计划')
      return
    }

    // 将技能差距数据传递到学习任务页，供任务解释与复评联动使用
    const planData = {
      career: selected,
      skillGaps: gaps,
      timestamp: new Date().getTime()
    }
    localStorage.setItem('learningPlanData', JSON.stringify(planData))

    try {
      // 已存在该职业未完成计划时不重复创建
      const existingResp = await axios.get('http://127.0.0.1:8080/getplanbyuserid', {
        params: { userId }
      })
      const existing = Array.isArray(existingResp?.data?.data) ? existingResp.data.data : []
      const hasActivePlan = existing.some((p) => Number(p.career_id) === careerId && Number(p.status) !== 2)

      if (!hasActivePlan) {
        const phasePlans = buildPhasePlans(careerName)
        await Promise.all(phasePlans.map((phase) => {
          return axios.get('http://127.0.0.1:8080/adduserplan', {
            params: {
              user_id: userId,
              career_id: careerId,
              plan_name: phase.plan_name,
              progress: phase.progress,
              status: phase.status,
              start_time: phase.start_time,
              end_time: phase.end_time
            }
          })
        }))
      }

      ElMessage.success(hasActivePlan ? '已存在该职业学习计划，已跳转任务中心' : '学习计划生成成功，已创建短期/中期阶段计划')
      router.push({
        path: '/task',
        query: {
          career_name: careerName,
          match_id: selected.match_id || ''
        }
      })
    } catch (e) {
      console.error('生成学习计划失败:', e)
      ElMessage.error('学习计划生成失败，请稍后重试')
      router.push('/task')
    }
  }).catch(() => {
    /* 用户取消 */
  })
}

// 初始化
onMounted(() => {
  loadData()
})
</script>

<style scoped>
/* 原有CSS样式保持不变，只添加新的对比分析对话框样式 */

.career-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f8fafc 0%, #f0f8ff 100%);
}

/* 顶部导航栏 */
.career-header {
  background: white;
  box-shadow: 0 2px 20px rgba(26, 41, 128, 0.08);
  position: sticky;
  top: 0;
  z-index: 1000;
  width: 100%;
}

.header-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 24px;
  height: 72px;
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

.back-btn {
  color: #1a2980;
  font-weight: 500;
}

.back-btn:hover {
  color: #26d0ce;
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
.career-main {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  padding: 24px;
  box-sizing: border-box;
}

.target-career-hint {
  margin-bottom: 20px;
  border-radius: 12px;
}

/* 调试信息 */
.debug-info {
  margin-bottom: 24px;
  border-radius: 12px;
  overflow: hidden;
}

.debug-info :deep(.el-alert) {
  background: rgba(26, 41, 128, 0.05);
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.debug-info :deep(.el-alert__content) {
  font-size: 12px;
  line-height: 1.6;
}

.debug-info div {
  margin: 4px 0;
  font-family: monospace;
}

/* 页面头部 */
.page-header {
  margin-bottom: 32px;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 24px;
}

.title-section {
  flex: 1;
}

.page-title {
  margin: 0;
  font-size: 32px;
  font-weight: 800;
  color: #1a2980;
  margin-bottom: 8px;
}

.page-subtitle {
  margin: 0;
  color: #666;
  font-size: 14px;
  max-width: 600px;
}

.header-stats {
  display: flex;
  gap: 20px;
}

.stat-card {
  background: white;
  padding: 20px;
  border-radius: 16px;
  text-align: center;
  min-width: 120px;
  box-shadow: 0 4px 20px rgba(26, 41, 128, 0.08);
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.stat-value {
  font-size: 32px;
  font-weight: 800;
  color: #1a2980;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

/* 职业网格部分 */
.career-grid-section {
  margin-bottom: 40px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}

.section-header h2 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 20px;
  font-weight: 700;
  color: #1a2980;
  margin: 0;
}

.filter-controls {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  width: 200px;
}

/* 职业卡片网格 */
.career-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  gap: 24px;
}

.career-card {
  background: white;
  border-radius: 20px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  border: 1px solid rgba(26, 41, 128, 0.05);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.career-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 20px 60px rgba(26, 41, 128, 0.12);
  border-color: rgba(26, 41, 128, 0.2);
}

.career-card.top-match {
  border: 2px solid #1a2980;
  background: linear-gradient(135deg, #ffffff 0%, rgba(26, 41, 128, 0.02) 100%);
}

.career-card.favorite {
  border: 2px solid #e6a23c;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.career-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.card-actions {
  display: flex;
  gap: 4px;
}

/* 匹配度展示 */
.match-score-section {
  padding: 20px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.03) 0%, rgba(38, 208, 206, 0.03) 100%);
  border-radius: 12px;
}

.score-display {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 16px;
}

.score-circle {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  flex-shrink: 0;
}

.score-value {
  font-size: 24px;
  font-weight: 800;
  line-height: 1;
}

.score-label {
  font-size: 12px;
  opacity: 0.9;
}

.score-details {
  flex: 1;
}

.match-basis,
.match-dimension {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.match-basis .el-icon,
.match-dimension .el-icon {
  color: #1a2980;
}

.score-progress {
  margin-top: 12px;
}

:deep(.el-progress-bar__outer) {
  border-radius: 10px;
  background-color: rgba(26, 41, 128, 0.08);
}

:deep(.el-progress-bar__inner) {
  border-radius: 10px;
}

/* 职业信息 */
.career-info {
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.career-title {
  font-size: 18px;
  font-weight: 700;
  color: #1a2980;
  margin: 0 0 8px 0;
}

.career-industry {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #666;
  font-size: 14px;
  margin: 0 0 12px 0;
}

.career-industry .el-icon {
  color: #1a2980;
}

.career-meta {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #666;
}

.meta-item .el-icon {
  color: #26d0ce;
}

/* 推荐理由 */
.recommendation-section h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  margin: 0 0 8px 0;
}

.recommendation-section .el-icon {
  color: #67c23a;
}

.recommend-reason {
  font-size: 14px;
  line-height: 1.6;
  color: #666;
  margin: 0 0 16px 0;
}

.skill-gaps {
  margin-top: 12px;
}

.gap-list {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.gap-list span {
  background: rgba(230, 162, 60, 0.1);
  color: #e6a23c;
  padding: 4px 8px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 12px;
  margin-top: auto;
}

.view-path-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 12px;
  flex: 1;
}

/* 空状态 */
.empty-state {
  padding: 60px 0;
  text-align: center;
}

/* 分析部分 */
.analysis-section {
  margin-bottom: 32px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.card-header h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
  margin: 0;
}

.card-header .el-icon {
  color: #1a2980;
}

.dimension-analysis {
  display: grid;
  grid-template-columns: 1fr 2fr;
  gap: 32px;
}

.dimension-chart {
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(26, 41, 128, 0.02);
  border-radius: 12px;
  padding: 20px;
  min-height: 200px;
}

.chart-placeholder {
  text-align: center;
  color: #666;
}

.chart-placeholder .el-icon {
  font-size: 48px;
  color: #1a2980;
  margin-bottom: 12px;
}

.dimension-stats {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.dimension-item {
  padding: 16px;
  background: rgba(26, 41, 128, 0.02);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.dimension-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.dimension-header h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

.dimension-count {
  font-size: 14px;
  font-weight: 600;
  color: #26d0ce;
}

.dimension-desc {
  font-size: 12px;
  color: #666;
  margin: 8px 0 0 0;
}

/* 操作区 */
.action-section {
  margin-bottom: 40px;
}

.action-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 24px;
}

.action-info h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
  margin: 0 0 8px 0;
}

.action-info p {
  margin: 0;
  color: #666;
  font-size: 14px;
}

.action-buttons-group {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.generate-plan-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 12px;
}

/* 底部信息 */
.career-footer {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 24px;
  text-align: center;
  margin-top: auto;
}

.career-footer .footer-content {
  max-width: 1400px;
  margin: 0 auto;
}

.career-footer p {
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

/* 对话框样式 */
.career-detail-dialog {
  max-height: 60vh;
  overflow-y: auto;
}

.detail-section {
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #eee;
}

.detail-section h4 {
  color: #1a2980;
  margin-bottom: 16px;
  font-size: 16px;
}

.detail-item {
  display: flex;
  margin-bottom: 12px;
}

.detail-item .label {
  font-weight: 600;
  color: #333;
  min-width: 100px;
  flex-shrink: 0;
}

.detail-item .value {
  color: #666;
  flex: 1;
}

/* ========== 新增：对比分析对话框样式 ========== */
.compare-dialog {
  max-height: 70vh;
  overflow-y: auto;
  padding-right: 8px;
}

.virtual-gap-fallback {
  margin-top: 8px;
}
.virtual-career-card {
  border: 1px solid rgba(26, 41, 128, 0.12) !important;
  border-radius: 12px !important;
  background: linear-gradient(180deg, #fafcff 0%, #fff 100%) !important;
}
.virtual-header {
  font-weight: 700;
  color: #1a2980;
}
.virtual-lead {
  color: #475569;
  font-size: 14px;
  line-height: 1.7;
  margin: 0 0 16px;
}
.virtual-block {
  margin-bottom: 16px;
}
.virtual-block h4 {
  margin: 0 0 8px;
  font-size: 14px;
  color: #1a2980;
}
.virtual-block p {
  margin: 0;
  color: #555;
  font-size: 13px;
  line-height: 1.75;
}
.virtual-questions {
  margin: 0;
  padding-left: 20px;
  color: #555;
  font-size: 13px;
  line-height: 1.8;
}
.report-insight-text {
  white-space: pre-wrap;
  background: #f8fafc;
  border-radius: 8px;
  padding: 12px 14px;
  font-size: 13px;
  color: #334155;
  line-height: 1.75;
  max-height: 220px;
  overflow-y: auto;
}
.virtual-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
}
.virtual-hint {
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.6;
}

.career-basic-info {
  margin-bottom: 24px;
  padding: 16px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
  border-radius: 12px;
  border-left: 4px solid #1a2980;
}

.career-basic-info h3 {
  margin: 0 0 12px 0;
  font-size: 20px;
  font-weight: 700;
  color: #1a2980;
}

.basic-details {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.match-score {
  font-weight: 600;
  color: #67c23a;
  font-size: 14px;
}

.industry {
  color: #666;
  font-size: 14px;
  padding: 4px 12px;
  background: rgba(255, 255, 255, 0.8);
  border-radius: 6px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.four-dim-card,
.path-goal-card {
  margin-bottom: 16px;
  border: 1px solid #dbe7ff;
  background: #f8fbff;
}

.four-dim-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.score-source-row {
  margin-bottom: 10px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.dim-item {
  background: #fff;
  border: 1px solid #e3ecff;
  border-radius: 10px;
  padding: 10px 12px;
}

.dim-title {
  font-size: 13px;
  color: #334155;
  margin-bottom: 6px;
}

.dim-score {
  margin-top: 6px;
  text-align: right;
  color: #1a2980;
  font-weight: 700;
  font-size: 13px;
}

.path-goal-text {
  color: #475569;
  line-height: 1.7;
  margin: 0;
}

.weighted-score-line {
  margin-top: 10px;
  font-size: 13px;
  color: #1e293b;
  font-weight: 600;
}

.ability-detail-panel {
  margin-top: 12px;
  border: 1px solid #dbe7ff;
  border-radius: 10px;
  background: #fff;
  overflow: hidden;
}

.ability-detail-header {
  padding: 8px 10px;
  background: #f1f6ff;
  color: #1e3a8a;
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.ability-detail-table {
  display: flex;
  flex-direction: column;
}

.ability-detail-row {
  display: grid;
  grid-template-columns: 120px 90px 90px 80px 1fr;
  gap: 8px;
  padding: 8px 10px;
  font-size: 12px;
  color: #334155;
  border-top: 1px solid #edf2ff;
  align-items: center;
}

.ability-detail-head {
  font-weight: 700;
  color: #1e293b;
  background: #f8fbff;
  border-top: none;
}

.ability-gap {
  font-weight: 700;
}

.ability-gap.high-gap {
  color: #dc2626;
}

.ability-gap.mid-gap {
  color: #d97706;
}

.ability-gap.low-gap {
  color: #059669;
}

.ability-evidence {
  color: #64748b;
}

.ability-diagnosis-panel {
  margin-top: 12px;
  background: #fff;
  border: 1px solid #dbe7ff;
  border-radius: 10px;
  padding: 10px;
}

.ability-diagnosis-header {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-weight: 600;
  color: #1e3a8a;
  margin-bottom: 8px;
}

.ability-diagnosis-list {
  display: grid;
  gap: 8px;
}

.ability-diagnosis-item {
  border: 1px solid #edf2ff;
  border-radius: 8px;
  padding: 8px 10px;
  background: #f8fbff;
}

.diag-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #1f2937;
  margin-bottom: 4px;
}

.diag-content {
  font-size: 12px;
  color: #475569;
  line-height: 1.6;
}

.career-path-chain {
  margin-top: 12px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.path-step {
  display: flex;
  align-items: center;
  gap: 8px;
}

.path-step-index {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #1a2980;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.path-step-name {
  font-size: 13px;
  color: #1e293b;
  background: #ffffff;
  border: 1px solid #dbe7ff;
  border-radius: 999px;
  padding: 5px 10px;
}

.path-arrow {
  color: #1a2980;
  font-weight: 700;
}

.path-evidence-grid {
  margin-top: 12px;
  display: grid;
  gap: 10px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.path-evidence-item {
  background: #fff;
  border: 1px solid #e3ecff;
  border-radius: 10px;
  padding: 10px;
}

.evidence-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 4px;
}

.evidence-value {
  color: #334155;
  font-size: 13px;
  line-height: 1.6;
  font-weight: 600;
}

/* 加载状态 */
.loading-state {
  text-align: center;
  padding: 60px 0;
}

.loading-spinner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.loading-icon {
  font-size: 40px;
  color: #1a2980;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.loading-state span {
  color: #666;
  font-size: 14px;
}

/* 差距级别标签 */
.gap-level-tabs {
  margin-bottom: 24px;
}

/* 差距摘要卡片 */
.gap-summary-cards {
  margin-bottom: 24px;
}

.gap-summary-card {
  background: linear-gradient(135deg, #ffffff 0%, rgba(26, 41, 128, 0.02) 100%);
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.gap-summary-card .card-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.gap-summary-card .card-header .el-icon {
  color: #1a2980;
}

.summary-content {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 16px;
}

.summary-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.summary-item .label {
  font-size: 12px;
  color: #666;
}

.summary-item .value {
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
}

/* 差距详情 */
.gap-details {
  margin-bottom: 24px;
}

.gap-item {
  position: relative;
  padding: 24px;
  background: white;
  border-radius: 16px;
  border: 1px solid rgba(26, 41, 128, 0.1);
  margin-bottom: 20px;
  box-shadow: 0 4px 20px rgba(26, 41, 128, 0.05);
  transition: all 0.3s;
}

.gap-item:hover {
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.1);
  transform: translateY(-2px);
}

.gap-level-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 20px;
}

.gap-level-badge.level-1 {
  background: linear-gradient(135deg, rgba(245, 108, 108, 0.1) 0%, rgba(245, 108, 108, 0.2) 100%);
  color: #f56c6c;
  border: 1px solid rgba(245, 108, 108, 0.3);
}

.gap-level-badge.level-2 {
  background: linear-gradient(135deg, rgba(230, 162, 60, 0.1) 0%, rgba(230, 162, 60, 0.2) 100%);
  color: #e6a23c;
  border: 1px solid rgba(230, 162, 60, 0.3);
}

.level-desc {
  font-size: 12px;
  opacity: 0.8;
  margin-left: 4px;
}

.skill-section {
  margin-bottom: 24px;
  padding: 20px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.05);
}

.skill-section:last-child {
  margin-bottom: 0;
}

.skill-section .section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.skill-section .section-header h4 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  display: flex;
  align-items: center;
  gap: 8px;
}

.gap-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.gap-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-tag {
  transition: all 0.3s;
}

.skill-tag:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* 推荐课程 */
.recommendation {
  padding: 16px;
  background: rgba(26, 41, 128, 0.02);
  border-radius: 8px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.recommend-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 12px;
  font-size: 14px;
}

.course-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.course-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: white;
  border-radius: 8px;
  border: 1px solid rgba(26, 41, 128, 0.1);
  transition: all 0.3s;
}

.course-item:hover {
  border-color: #1a2980;
  transform: translateX(4px);
}

.course-item .el-icon {
  color: #26d0ce;
  font-size: 18px;
}

.course-item span {
  flex: 1;
  color: #333;
  font-size: 14px;
}

/* 证书列表 */
.certificate-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.certificate-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: linear-gradient(135deg, rgba(103, 194, 58, 0.05) 0%, rgba(103, 194, 58, 0.02) 100%);
  border-radius: 12px;
  border: 1px solid rgba(103, 194, 58, 0.2);
}

.cert-badge {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #67c23a 0%, #85ce61 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cert-badge .el-icon {
  color: white;
  font-size: 20px;
}

.cert-info {
  flex: 1;
}

.cert-name {
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 4px;
  font-size: 15px;
}

.cert-desc {
  font-size: 12px;
  color: #666;
}

.learn-more-btn {
  color: #26d0ce;
}

.learn-more-btn:hover {
  color: #1a2980;
}

/* 差距报告 */
.gap-report {
  margin-top: 24px;
  padding: 20px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.03) 0%, rgba(38, 208, 206, 0.03) 100%);
  border-radius: 12px;
}

.report-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.report-header h4 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  display: flex;
  align-items: center;
  gap: 8px;
}

.analysis-time {
  font-size: 12px;
  color: #666;
}

.report-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  background: white;
  border-radius: 8px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.report-preview {
  display: flex;
  align-items: center;
  gap: 16px;
}

.report-preview .el-icon {
  font-size: 32px;
  color: #f56c6c;
}

.report-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.report-name {
  font-weight: 600;
  color: #1a2980;
  font-size: 14px;
}

.report-size {
  font-size: 12px;
  color: #666;
}

.download-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 8px;
}

/* 分隔线 */
.gap-divider {
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(26, 41, 128, 0.2), transparent);
  margin: 24px 0;
}

/* 学习建议 */
.learning-suggestion {
  margin-top: 32px;
}

.learning-suggestion .suggestion-content p {
  color: #666;
  margin-bottom: 16px;
}

.suggestion-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.suggestion-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.suggestion-item .el-icon {
  color: #67c23a;
  font-size: 16px;
  margin-top: 2px;
}

.suggestion-item span {
  flex: 1;
  color: #333;
  line-height: 1.6;
}

/* 无数据状态 */
.no-data-state {
  text-align: center;
  padding: 60px 0;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .dimension-analysis {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  
  .chart-placeholder {
    min-height: 150px;
  }
}

@media (max-width: 768px) {
  .header-content,
  .action-content {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .header-stats {
    width: 100%;
    justify-content: space-around;
  }
  
  .stat-card {
    min-width: 100px;
    padding: 16px;
  }
  
  .section-header {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .filter-controls {
    width: 100%;
  }
  
  .search-input {
    flex: 1;
  }
  
  .career-grid {
    grid-template-columns: 1fr;
  }
  
  .action-buttons-group {
    width: 100%;
    justify-content: center;
  }
  
  .action-buttons-group .el-button {
    flex: 1;
    min-width: 120px;
  }
  
  /* 对比分析对话框响应式 */
  .compare-dialog {
    max-height: 80vh;
  }
  
  .basic-details {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .path-evidence-grid {
    grid-template-columns: 1fr;
  }

  .career-path-chain {
    align-items: flex-start;
  }

  .ability-detail-row {
    grid-template-columns: 1fr 1fr;
    row-gap: 6px;
  }

  .ability-detail-head {
    display: none;
  }
  
  .summary-content {
    grid-template-columns: 1fr;
  }
  
  .skill-section {
    padding: 16px;
  }
  
  .skill-section .section-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .report-content {
    flex-direction: column;
    gap: 16px;
    align-items: stretch;
  }
  
  .download-btn {
    width: 100%;
  }
}

@media (max-width: 480px) {
  .header-content,
  .career-main {
    padding: 16px;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .score-display {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }
  
  .career-meta {
    flex-direction: column;
    gap: 8px;
  }
  
  .footer-links {
    flex-direction: column;
    gap: 16px;
  }
}
</style>