<template>
  <div class="user-portrait-container">
    <!-- 顶部导航栏 -->
    <header class="portrait-header">
      <div class="header-content">
        <div class="header-left">
          <el-button
            @click="goBack"
            class="back-btn"
            link
            circle
          >
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          
          <div class="logo-section">
            <el-icon class="logo-icon"><StarFilled /></el-icon>
            <div class="logo-text-group">
              <h1 class="logo-text">CogMirror</h1>
              <p class="logo-subtitle">个人能力画像</p>
            </div>
          </div>
        </div>

        <div class="header-right">
          <div class="user-info">
            <el-avatar :size="32" :src="userAvatar" />
            <span class="username">{{ username }}</span>
          </div>
        </div>
      </div>
    </header>

    <!-- 主内容区域 -->
    <div class="portrait-main">
      <!-- 加载状态 -->
      <div v-if="loading" class="loading-section">
        <el-skeleton :rows="6" animated />
      </div>
      
      <!-- 错误状态 -->
      <div v-else-if="error" class="error-section">
        <el-alert :title="error" type="error" show-icon />
      </div>

      <!-- 正常显示 -->
      <div v-else>
        <!-- 有数据时显示内容 -->
        <div v-if="hasData" class="content-section">
          <el-alert
            v-if="skillScoreExtras && (skillScoreExtras.source === 'fallback_mock' || skillScoreExtras.source === 'fallback_partial')"
            type="warning"
            show-icon
            :closable="false"
            class="report-quality-banner"
            title="当前为占位或降级测评结果"
            description="未经过完整实时大模型推断，分数与职业匹配仅供参考。请确认智谱 API 与网络正常后重新完成深度测评。"
          />
          <el-alert
            v-for="(w, wi) in (skillScoreExtras && skillScoreExtras.warnings) ? skillScoreExtras.warnings : []"
            :key="'vw-' + wi"
            type="info"
            show-icon
            :closable="false"
            class="report-quality-banner"
            :title="'校验提示'"
            :description="String(w)"
          />
          <!-- 用户概览 -->
          <div class="overview-section">
            <el-card class="overview-card" shadow="hover">
              <div class="overview-content">
                <div class="avatar-info">
                  <div class="avatar-wrapper">
                    <el-avatar :size="80" :src="userAvatar" />
                    <div class="avatar-status">
                      <el-icon><CircleCheck /></el-icon>
                    </div>
                  </div>
                  <div class="basic-info">
                    <h2>{{ username }}</h2>
                    <div class="info-meta">
                      <div class="meta-item">
                        <el-icon><User /></el-icon>
                        <span>ID: {{ userData.user_id || 'N/A' }}</span>
                      </div>
                      <div class="meta-item">
                        <el-icon><Calendar /></el-icon>
                        <span>注册: {{ formattedDate }}</span>
                      </div>
                      <div class="meta-item">
                        <el-icon><Clock /></el-icon>
                        <span>更新: {{ currentDate }}</span>
                      </div>
                    </div>
                    <div class="user-tags">
                      <el-tag 
                        v-for="(tag, index) in userTags" 
                        :key="index"
                        :type="tag.type"
                        effect="light"
                        size="small"
                      >
                        <el-icon v-if="tag.icon" :size="12"><component :is="tag.icon" /></el-icon>
                        {{ tag.label }}
                      </el-tag>
                    </div>
                  </div>
                </div>
                
                <div class="stat-cards">
                  <div class="stat-card">
                    <div class="stat-icon">
                      <el-icon><Document /></el-icon>
                    </div>
                    <div class="stat-content">
                      <div class="stat-number">{{ assessmentCompletedCount }}</div>
                      <div class="stat-label">已完成测评</div>
                      <div v-if="assessmentTotalCount !== assessmentCompletedCount" class="stat-sub">
                        共 {{ assessmentTotalCount }} 条记录（含进行中）
                      </div>
                    </div>
                  </div>
                  
                  <div class="stat-card">
                    <div class="stat-icon">
                      <el-icon><TrendCharts /></el-icon>
                    </div>
                    <div class="stat-content">
                      <div class="stat-number">{{ learnPlanCount }}</div>
                      <div class="stat-label">学习计划</div>
                    </div>
                  </div>
                  
                  <div class="stat-card">
                    <div class="stat-icon">
                      <el-icon><Star /></el-icon>
                    </div>
                    <div class="stat-content">
                      <div class="stat-number">{{ topSkillName }}</div>
                      <div class="stat-label">最强技能</div>
                    </div>
                  </div>
                </div>
              </div>
            </el-card>
          </div>

          <!-- 能力分析区域（图表优先，文字解读放后） -->
          <div class="ability-section">
            <div class="main-ability">
              <el-card class="ability-card" shadow="hover">
                <template #header>
                  <div class="card-header">
                    <h3><el-icon><Aim /></el-icon> 能力分析</h3>
                  </div>
                </template>

                <!-- 人格 / 能力雷达（优先大五；无则展示 COMET 八维） -->
                <div class="ability-item">
                  <h4 class="ability-title">{{ radarSectionTitle }}</h4>
                  <p v-if="radarKind === 'comet'" class="radar-hint">仅展示本次对话测评中有得分信号的维度（不再展示未出题的「环保性」等空维）。完成含大五字段的报告后将优先显示人格雷达。</p>
                  <div v-if="radarHasData">
                    <div ref="radarChartRef" class="echarts-container"></div>
                    <div v-if="skillScoreExtras?.evidence?.length" class="evidence-block">
                      <h4 class="ability-title">📎 对话证据摘要（可追溯）</h4>
                      <ul class="evidence-list">
                        <li v-for="(ev, ei) in skillScoreExtras.evidence" :key="ei">
                          <template v-if="ev && typeof ev === 'object'">
                            <strong>第{{ ev.seq }}轮附近</strong>
                            <span v-if="ev.signal_type"> · {{ ev.signal_type }}</span>
                            — {{ ev.excerpt }}
                            <span v-if="Array.isArray(ev.dimensions) && ev.dimensions.length" class="insight-muted">
                              （{{ ev.dimensions.join('、') }}）
                            </span>
                          </template>
                        </li>
                      </ul>
                    </div>
                    <div
                      v-if="skillScoreExtras?.radarRationale && radarKind === 'comet'"
                      class="evidence-block"
                    >
                      <h4 class="ability-title">八维分数：如何从对话推出</h4>
                      <ul class="evidence-list">
                        <li
                          v-for="(txt, dk) in skillScoreExtras.radarRationale"
                          :key="dk"
                        >
                          <strong>{{ dk }}</strong>：{{ txt }}
                        </li>
                      </ul>
                    </div>
                    <div v-if="personalityTraits.length > 0" class="personality-grid">
                      <div v-for="(trait, index) in personalityTraits" :key="index" class="trait-card">
                        <div class="trait-header">
                          <span class="trait-name">{{ trait.name }}</span>
                          <span class="trait-score">{{ trait.displayScore }}</span>
                        </div>
                        <el-progress :percentage="trait.percentage" :stroke-width="8" :color="getTraitColor(trait.percentage)" :show-text="false" />
                        <p class="trait-desc">{{ trait.description }}</p>
                        <p v-if="personalityDimensionNotes[trait.name]" class="trait-rationale insight-muted">
                          {{ personalityDimensionNotes[trait.name] }}
                        </p>
                      </div>
                    </div>
                  </div>
                  <div v-else class="no-chart-data"><el-icon><InfoFilled /></el-icon> 完成 AI 深度测评并生成报告后，将展示人格或能力雷达图</div>
                </div>

                <!-- 技能水平柱状图 -->
                <div class="ability-item" v-if="skillScoresDisplay && Object.keys(skillScoresDisplay).length > 0">
                  <h4 class="ability-title">⚡ 核心能力评估（技能维度）</h4>
                  <div ref="skillChartRef" class="echarts-container"></div>
                </div>

                <!-- 职业兴趣饼图 -->
                <div class="ability-item" v-if="interestScores && Object.keys(interestScores).length > 0">
                  <h4 class="ability-title">⭐ 职业兴趣分布</h4>
                  <div ref="interestChartRef" class="echarts-container echarts-pie"></div>
                </div>
              </el-card>
            </div>

            <div class="side-info">
              <el-card class="graph-card" shadow="hover">
                <template #header>
                  <div class="card-header">
                    <h3><el-icon><Document /></el-icon> 简历建像</h3>
                  </div>
                </template>
                <div class="graph-section">
                  <el-upload
                    :auto-upload="false"
                    :show-file-list="true"
                    accept=".pdf,application/pdf"
                    :on-change="onResumeFileChange"
                    :on-remove="onResumeFileRemove"
                  >
                    <el-button type="primary" plain>选择PDF简历</el-button>
                  </el-upload>
                  <el-form label-width="72px" style="margin-top: 12px;">
                    <el-form-item label="目标职业">
                      <el-input v-model="resumeForm.targetCareer" placeholder="如：前端开发工程师" />
                    </el-form-item>
                    <el-form-item label="目标城市">
                      <el-input v-model="resumeForm.targetCity" placeholder="如：深圳" />
                    </el-form-item>
                    <el-form-item label="专业">
                      <el-input v-model="resumeForm.major" placeholder="如：软件工程" />
                    </el-form-item>
                    <el-form-item label="学历">
                      <el-select v-model="resumeForm.education" style="width: 100%;">
                        <el-option label="大专" value="大专" />
                        <el-option label="本科" value="本科" />
                        <el-option label="硕士" value="硕士" />
                        <el-option label="博士" value="博士" />
                      </el-select>
                    </el-form-item>
                  </el-form>
                  <div class="resume-actions">
                    <el-button
                      type="primary"
                      :loading="resumeInitLoading"
                      :disabled="!resumeFile"
                      style="margin-top: 12px;"
                      @click="generatePortraitFromResume"
                    >
                      生成初步画像
                    </el-button>
                    <el-button
                      type="danger"
                      plain
                      :loading="clearingPortraitLoading"
                      style="margin-top: 12px;"
                      @click="clearAllPortraitAndAssessments"
                    >
                      清空画像与测评结果
                    </el-button>
                  </div>
                </div>
              </el-card>

              <!-- 就业能力画像（可解释性） -->
              <el-card
                v-if="employmentAbilityScoresPortrait"
                shadow="never"
                class="employment-ability-card panel"
              >
                <template #header>
                  <div class="card-header">
                    <h3><el-icon><Document /></el-icon> 学生就业能力画像（可解释）</h3>
                  </div>
                </template>
                <div class="graph-summary user-graph-grid" v-if="employmentAbilityOverview">
                  <div class="summary-item">
                    <div class="summary-title">完整度评分</div>
                    <p>{{ employmentAbilityOverview.completenessScore }}（{{ employmentAbilityOverview.levels?.completeness || '-' }}）</p>
                  </div>
                  <div class="summary-item">
                    <div class="summary-title">竞争力评分</div>
                    <p>{{ employmentAbilityOverview.competitivenessScore }}（{{ employmentAbilityOverview.levels?.competitiveness || '-' }}）</p>
                  </div>
                  <div class="summary-item">
                    <div class="summary-title">评分置信度</div>
                    <p>{{ employmentAbilityOverview.confidenceScore }}（{{ employmentAbilityOverview.levels?.confidence || '-' }}）</p>
                  </div>
                  <div class="summary-item">
                    <div class="summary-title">权重配置档位</div>
                    <p>{{ employmentAbilityOverview.weightProfile }}</p>
                  </div>
                </div>
                <div class="graph-section" v-if="employmentAbilityOverview">
                  <div class="graph-title">维度权重（可配置）</div>
                  <div class="tag-wall">
                    <el-tag size="small" effect="plain" class="tag-item">基础要求 {{ employmentAbilityOverview.dimensionWeights.basicRequirement ?? '-' }}</el-tag>
                    <el-tag size="small" effect="plain" class="tag-item">职业技能 {{ employmentAbilityOverview.dimensionWeights.occupationalSkill ?? '-' }}</el-tag>
                    <el-tag size="small" effect="plain" class="tag-item">职业素养 {{ employmentAbilityOverview.dimensionWeights.professionalQuality ?? '-' }}</el-tag>
                    <el-tag size="small" effect="plain" class="tag-item">发展潜力 {{ employmentAbilityOverview.dimensionWeights.developmentPotential ?? '-' }}</el-tag>
                  </div>
                </div>
                <el-table :data="employmentAbilityRows" size="small" border>
                  <el-table-column prop="name" label="维度" width="120" />
                  <el-table-column prop="score" label="得分" width="90" align="center" />
                  <el-table-column
                    prop="evidence"
                    label="数据依据（图谱/简历/关键词命中）"
                    min-width="220"
                    show-overflow-tooltip
                  />
                </el-table>
                <div class="graph-section" v-if="employmentAbilityOverview?.keyEvidenceItems?.length">
                  <div class="graph-title">评分命中证据条目</div>
                  <div class="evidence-cards">
                    <div v-for="(item, idx) in employmentAbilityOverview.keyEvidenceItems" :key="`ability-ev-${idx}`" class="evidence-card">
                      <div class="evidence-detail">{{ item }}</div>
                    </div>
                  </div>
                </div>
                <div class="graph-summary" v-if="employmentAbilityOverview">
                  <div class="summary-item">
                    <div class="summary-title">公式片段（完整度）</div>
                    <p>{{ employmentAbilityOverview.formula?.completeness || '暂无' }}</p>
                  </div>
                  <div class="summary-item">
                    <div class="summary-title">公式片段（竞争力）</div>
                    <p>{{ employmentAbilityOverview.formula?.competitiveness || '暂无' }}</p>
                  </div>
                  <div class="summary-item">
                    <div class="summary-title">公式片段（置信度）</div>
                    <p>{{ employmentAbilityOverview.formula?.confidence || '暂无' }}</p>
                  </div>
                </div>
              </el-card>

              <!-- 图谱证据（可解释性） -->
              <el-card class="graph-card" shadow="hover" v-if="graphEvidence">
                <template #header>
                  <div class="card-header">
                    <h3><el-icon><Aim /></el-icon> 图谱证据（初步画像）</h3>
                    <el-tag :type="graphEvidence.usedFallback ? 'warning' : 'success'" effect="light" size="small">
                      {{ graphEvidence.usedFallback ? '降级证据' : '实时图谱' }}
                    </el-tag>
                  </div>
                </template>

                <div class="graph-topline">
                  <div class="graph-gauge" ref="gapChartRef"></div>
                  <div class="graph-kpis">
                    <div class="kpi major">
                      <div class="kpi-label">缺口等级</div>
                      <el-tag size="small" effect="light">{{ graphEvidence.skillGapLevel || '—' }}</el-tag>
                    </div>
                    <div class="kpi">
                      <div class="kpi-label">目标职业</div>
                      <div class="kpi-value">{{ graphTargetCareer }}</div>
                    </div>
                    <div class="kpi">
                      <div class="kpi-label">目标城市</div>
                      <div class="kpi-value">{{ graphTargetCity }}</div>
                    </div>
                    <div class="kpi">
                      <div class="kpi-label">专业路径</div>
                      <div class="kpi-value">{{ graphMajor }}</div>
                    </div>
                  </div>
                </div>

                <div class="graph-summary" v-if="graphSummary">
                  <div class="summary-item">
                    <div class="summary-title">推荐理由</div>
                    <p>{{ graphSummary.recommendationReason }}</p>
                  </div>
                  <div class="summary-item">
                    <div class="summary-title">主要短板</div>
                    <p>{{ graphSummary.gapInsight }}</p>
                  </div>
                  <div class="summary-item">
                    <div class="summary-title">专业适配</div>
                    <p>{{ graphSummary.majorInsight }}</p>
                  </div>
                </div>

                <div class="graph-section" v-if="graphSummary?.evidenceCards?.length">
                  <div class="graph-title">证据卡片</div>
                  <div class="evidence-cards">
                    <div v-for="(card, index) in graphSummary.evidenceCards.slice(0, 6)" :key="index" class="evidence-card">
                      <div class="evidence-header">
                        <span class="evidence-name">{{ card.title }}</span>
                        <el-tag size="small" effect="dark">{{ card.metric }}</el-tag>
                      </div>
                      <div class="evidence-path">{{ card.relationPath }}</div>
                      <div class="evidence-detail">{{ card.detail }}</div>
                    </div>
                  </div>
                </div>

                <div class="graph-section" v-if="userGraphSnapshot">
                  <div class="graph-title">我的图谱关系</div>
                  <div class="graph-summary user-graph-grid">
                    <div class="summary-item">
                      <div class="summary-title">目标职业锚点</div>
                      <p>{{ (userGraphSnapshot.careers || []).join('、') || '暂无' }}</p>
                    </div>
                    <div class="summary-item">
                      <div class="summary-title">已入图技能</div>
                      <p>{{ (userGraphSnapshot.hasSkills || []).join('、') || '暂无' }}</p>
                    </div>
                    <div class="summary-item">
                      <div class="summary-title">待补齐技能</div>
                      <p>{{ (userGraphSnapshot.lacksSkills || []).join('、') || '暂无' }}</p>
                    </div>
                    <div class="summary-item">
                      <div class="summary-title">城市 / 专业</div>
                      <p>{{ (userGraphSnapshot.cities || []).join('、') || '未绑定城市' }} / {{ (userGraphSnapshot.majors || []).join('、') || '未绑定专业' }}</p>
                    </div>
                  </div>
                </div>

                <div class="graph-section">
                  <div class="graph-title">目标职业核心技能</div>
                  <div class="tag-wall">
                    <el-tag
                      v-for="s in (graphEvidence.targetCareerSkills || []).slice(0, 12)"
                      :key="s.name"
                      type="primary"
                      effect="plain"
                      size="small"
                      class="tag-item"
                    >{{ s.name }}<span class="tag-weight">·{{ s.weight }}</span></el-tag>
                    <el-empty v-if="!(graphEvidence.targetCareerSkills || []).length" description="暂无" :image-size="40" />
                  </div>
                </div>

                <div class="graph-section">
                  <div class="graph-title">同城热门技能</div>
                  <div class="tag-wall">
                    <el-tag
                      v-for="s in (graphEvidence.cityHotSkills || []).slice(0, 12)"
                      :key="`${s.name}-${s.demandCount}`"
                      type="success"
                      effect="plain"
                      size="small"
                      class="tag-item"
                    >{{ s.name }}<span class="tag-weight">·热度{{ s.demandCount }}</span></el-tag>
                    <el-empty v-if="!(graphEvidence.cityHotSkills || []).length" description="暂无" :image-size="40" />
                  </div>
                </div>

                <div class="graph-section">
                  <div class="graph-title">优先补齐技能</div>
                  <div class="tag-wall">
                    <el-tag
                      v-for="s in (graphEvidence.gapSkills || []).slice(0, 8)"
                      :key="`${s.skill}-${s.requiredWeight}`"
                      type="danger"
                      effect="plain"
                      size="small"
                      class="tag-item"
                    >{{ s.skill }}<span class="tag-weight">·{{ s.requiredWeight }}</span></el-tag>
                    <el-empty v-if="!(graphEvidence.gapSkills || []).length" description="暂无明显缺口" :image-size="40" />
                  </div>
                </div>

                <div class="graph-section" v-if="(graphEvidence.majorAdaptationPath || []).length">
                  <div class="graph-title">专业适配岗位路径</div>
                  <div class="path-list">
                    <div v-for="(item, index) in graphEvidence.majorAdaptationPath.slice(0, 4)" :key="index" class="path-item path-item-row">
                      <div class="path-item-main">
                        <div class="path-job">{{ item.job }}</div>
                        <div class="path-meta">覆盖技能 {{ item.skillCoverage }} · 平均权重 {{ item.avgSkillWeight }}</div>
                      </div>
                      <el-button link type="primary" @click="openCareerFromGraphJob(item.job)">职业资源</el-button>
                    </div>
                  </div>
                </div>

                <div class="graph-section" v-if="(graphEvidence.careerProgressionPaths || []).length">
                  <div class="graph-title">晋升 Top3</div>
                  <div class="path-list">
                    <div v-for="(item, index) in graphEvidence.careerProgressionPaths.slice(0, 3)" :key="`next-${index}`" class="path-item path-item-row">
                      <div class="path-item-main">
                        <div class="path-job">{{ item.career }}</div>
                        <div class="path-meta">权重 {{ item.weight }} · {{ item.reason }}</div>
                      </div>
                    </div>
                  </div>
                </div>

                <div class="graph-section" v-if="(graphEvidence.careerSwitchPaths || []).length">
                  <div class="graph-title">换岗 Top3</div>
                  <div class="path-list">
                    <div v-for="(item, index) in graphEvidence.careerSwitchPaths.slice(0, 3)" :key="`switch-${index}`" class="path-item path-item-row">
                      <div class="path-item-main">
                        <div class="path-job">{{ item.career }}</div>
                        <div class="path-meta">权重 {{ item.weight }} · {{ item.reason }}</div>
                      </div>
                    </div>
                  </div>
                </div>
              </el-card>

              <!-- 学习计划 -->
              <el-card class="plan-card" shadow="hover" v-if="hasLearnPlans">
                <template #header>
                  <div class="card-header">
                    <h3><el-icon><Calendar /></el-icon> 学习计划</h3>
                  </div>
                </template>
                
                <div class="plan-list">
                  <div 
                    v-for="plan in userData.learn_plan" 
                    :key="plan.id"
                    class="plan-item"
                  >
                    <div class="plan-header">
                      <h4>{{ plan.plan_name }}</h4>
                      <el-tag 
                        :type="getPlanStatusType(plan.status)"
                        size="small"
                      >
                        {{ getPlanStatusText(plan.status) }}
                      </el-tag>
                    </div>
                    
                    <div class="plan-progress">
                      <div class="progress-info">
                        <span>进度</span>
                        <span class="progress-percent">{{ plan.progress }}%</span>
                      </div>
                      <el-progress 
                        :percentage="plan.progress" 
                        :stroke-width="8"
                        :color="getProgressColor(plan.progress)"
                      />
                    </div>
                  </div>
                </div>
              </el-card>

            </div>
          </div>

          <!-- 画像解读（折叠摘要，减轻大段文字压力） -->
          <div v-if="hasPortraitInsight" class="insight-section">
            <el-card class="insight-card" shadow="hover">
              <template #header>
                <div class="card-header card-header-row">
                  <h3><el-icon><ChatDotSquare /></el-icon> 画像解读</h3>
                  <el-button
                    v-if="insightHasLongText"
                    link
                    type="primary"
                    @click="insightExpanded = !insightExpanded"
                  >
                    {{ insightExpanded ? '收起全文' : '展开全文' }}
                  </el-button>
                </div>
              </template>
              <div class="insight-grid">
                <div class="insight-col insight-main">
                  <h4 class="insight-subtitle">综合摘要</h4>
                  <p class="insight-text">{{ insightSummaryDisplay }}</p>
                  <template v-if="valuesSummaryRaw">
                    <h4 class="insight-subtitle">价值观与动机</h4>
                    <p class="insight-text insight-muted">{{ valuesSummaryDisplay }}</p>
                  </template>
                </div>
                <div v-if="skillAssessmentSummaryFromReport" class="insight-col">
                  <h4 class="insight-subtitle">能力特征（测评提炼）</h4>
                  <p class="insight-text">{{ skillSummaryDisplay }}</p>
                </div>
              </div>
            </el-card>
          </div>

          <!-- AI建议与职业推荐 -->
          <div class="recommendation-section">
            <div class="ai-suggestion">
              <el-card class="ai-card" shadow="hover" v-if="userData.assessmentReport">
                <template #header>
                  <div class="card-header">
                    <h3><el-icon><ChatDotSquare /></el-icon> AI分析与建议</h3>
                  </div>
                </template>
                
                <div class="ai-content">
                  <div class="value-summary" v-if="userData.assessmentReport.values_summary">
                    <h4 class="section-title">核心价值观</h4>
                    <p class="summary-text">{{ userData.assessmentReport.values_summary }}</p>
                  </div>

                  <div class="career-recommendation" v-if="userData.assessmentReport.career_recommendation">
                    <h4 class="section-title">职业推荐</h4>
                    <div class="recommendation-list">
                      <div 
                        v-for="(rec, index) in parseCareerRecommendations(userData.assessmentReport.career_recommendation)" 
                        :key="index"
                        class="recommendation-item"
                      >
                        <div class="career-name">{{ rec.career }}</div>
                        <div class="match-info">
                          <el-progress 
                            :percentage="rec.matchRate" 
                            :stroke-width="6"
                            :color="getMatchColor(rec.matchRate)"
                          />
                          <span class="match-rate">{{ rec.matchRate }}%</span>
                        </div>
                      </div>
                    </div>
                  </div>

                  <div class="ai-interpretation" v-if="userData.assessmentReport.ai_interpretation && !portraitInsightSummary">
                    <h4 class="section-title">发展建议</h4>
                    <div class="interpretation-content">
                      <p>{{ userData.assessmentReport.ai_interpretation }}</p>
                    </div>
                  </div>
                </div>
              </el-card>
            </div>

            <div class="career-info" v-if="userData.career">
              <el-card class="career-card" shadow="hover">
                <template #header>
                  <div class="card-header">
                    <h3><el-icon><Briefcase /></el-icon> 目标职业</h3>
                  </div>
                </template>
                
                <div class="career-content">
                  <div class="career-header">
                    <h4>{{ userData.career.career_name }}</h4>
                    <el-tag type="success" size="small">推荐职业</el-tag>
                  </div>
                  
                  <div class="career-details">
                    <div class="detail-item">
                      <span class="detail-label">行业:</span>
                      <span class="detail-value">{{ userData.career.industry || 'N/A' }}</span>
                    </div>
                    <div class="detail-item">
                      <span class="detail-label">薪资范围:</span>
                      <span class="detail-value salary">{{ userData.career.salary_range || 'N/A' }}</span>
                    </div>
                  </div>
                </div>
              </el-card>
            </div>
          </div>
        </div>
        
        <!-- 无数据时显示空状态 -->
        <div v-else class="empty-section">
          <el-empty description="暂无用户画像数据">
            <el-button type="primary" @click="fetchAllUserInfo">
              重新加载
            </el-button>
          </el-empty>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import * as echarts from 'echarts'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage, ElAlert, ElSkeleton, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  StarFilled,
  User,
  Document,
  TrendCharts,
  Star,
  Aim,
  Histogram,
  Monitor,
  Clock,
  ChatDotSquare,
  Calendar,
  Briefcase,
  CircleCheck,
  Download,
  Share,
  InfoFilled
} from '@element-plus/icons-vue'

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

// 合并后的用户数据
const userData = ref({
  user_id: null,
  username: null,
  avatar: null,
  created_at: null,
  userAssessment: [],
  assessmentReport: null,
  learn_plan: [],
  career: null,
  portrait: null
})

const loading = ref(false)
const error = ref('')
const exporting = ref(false)
const NODE_PORTRAIT_API = import.meta.env.VITE_NODE_API_URL || 'http://127.0.0.1:3000'
const resumeInitLoading = ref(false)
const clearingPortraitLoading = ref(false)
const nodePortraitDetail = ref(null)
const resumeFile = ref(null)
const resumeForm = ref({
  targetCareer: '',
  targetCity: '',
  major: '',
  education: '本科',
  weeklyHours: 10,
  userSkills: []
})

const seedResumeFormFromProfile = () => {
  const traitRaw = userData.value?.portrait?.personality_trait
  let traitObj = {}
  try {
    traitObj = traitRaw ? (typeof traitRaw === 'string' ? JSON.parse(traitRaw) : traitRaw) : {}
  } catch {
    traitObj = {}
  }

  resumeForm.value = {
    targetCareer: graphTargetCareer.value !== '—' ? graphTargetCareer.value : (traitObj.targetCareer || userData.value?.career?.career_name || ''),
    targetCity: graphTargetCity.value !== '—' ? graphTargetCity.value : (traitObj.targetCity || ''),
    major: graphMajor.value !== '—' ? graphMajor.value : (traitObj.major || ''),
    education: traitObj.education || '本科',
    weeklyHours: Number(traitObj.weeklyHours || 10),
    userSkills: Array.isArray(traitObj.userSkills) ? traitObj.userSkills : []
  }
}

const onResumeFileChange = (file) => {
  resumeFile.value = file?.raw || null
}

const onResumeFileRemove = () => {
  resumeFile.value = null
}

const generatePortraitFromResume = async () => {
  const uid = userData.value?.user_id
  if (!uid) return ElMessage.error('缺少用户ID，请刷新后重试')
  if (!resumeFile.value) return ElMessage.error('请先选择PDF简历')
  if (!resumeForm.value.targetCity) return ElMessage.error('请先补充目标城市')

  resumeInitLoading.value = true
  try {
    const fd = new FormData()
    fd.append('resume', resumeFile.value)
    fd.append('userId', String(uid))
    fd.append('quickCareerType', '')
    fd.append('targetCareer', resumeForm.value.targetCareer || '')
    fd.append('targetCity', resumeForm.value.targetCity || '')
    fd.append('major', resumeForm.value.major || '')
    fd.append('education', resumeForm.value.education || '')
    fd.append('weeklyHours', String(resumeForm.value.weeklyHours || 10))
    fd.append('userSkills', (resumeForm.value.userSkills || []).join(','))

    const { data } = await axios.post(`${NODE_PORTRAIT_API}/api/portrait/init-with-resume`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 90000
    })
    if (data.code !== 0) throw new Error(data.msg || '简历建像失败')

    // 立即用 Node 返回的画像填充 nodePortraitDetail，避免仅依赖 Spring 拉取时
    // comprehensive_analysis 未带上 graphEvidence 导致 parseGraphPayload 得到 evidence=null、图谱整块不显示
    const ip = data.data?.initialPortrait
    const portraitUserId = Number(uid)
    if (ip?.graphEvidence && portraitUserId) {
      const ev = ip.graphEvidence
      const bi = ip.basicInfo || {}
      nodePortraitDetail.value = {
        user_id: portraitUserId,
        target_career: bi.targetCareer || '',
        target_city: bi.targetCity || resumeForm.value.targetCity || '',
        major: bi.major || '',
        skill_gap_score: ev.skillGapScore,
        skill_gap_level: ev.skillGapLevel || '',
        target_career_skills_json: ev.targetCareerSkills || [],
        city_hot_skills_json: ev.cityHotSkills || [],
        major_adaptation_path_json: ev.majorAdaptationPath || [],
        report_json: {
          initialPortrait: ip,
          graphEvidence: ev,
          employmentAbilityScores: ip.employmentAbilityScores
        }
      }
    }

    ElMessage.success('简历建像成功，已刷新个人画像')
    await fetchAllUserInfo()
    seedResumeFormFromProfile()
  } catch (e) {
    ElMessage.error(e.message || '简历建像失败')
  } finally {
    resumeInitLoading.value = false
  }
}

const clearAllPortraitAndAssessments = async () => {
  const uid = Number(userData.value?.user_id || 0)
  if (!uid) return ElMessage.error('缺少用户ID，请刷新后重试')

  try {
    await ElMessageBox.confirm(
      '将仅清空当前用户的知识图谱画像数据（含简历建像与图谱关系），不会删除测评结果。该操作不可撤销，是否继续？',
      '确认清空',
      {
        confirmButtonText: '确认清空',
        cancelButtonText: '取消',
        type: 'warning',
        distinguishCancelAndClose: true
      }
    )
  } catch {
    return
  }

  clearingPortraitLoading.value = true
  try {
    const { data } = await axios.post(
      `${NODE_PORTRAIT_API}/api/portrait/clear-all`,
      { userId: uid, includeAssessments: false },
      { timeout: 30000 }
    )
    if (data.code !== 0) throw new Error(data.msg || '清空失败')
    ElMessage.success('已清空当前用户知识图谱画像数据')
    resumeFile.value = null
    await fetchAllUserInfo()
    seedResumeFormFromProfile()
  } catch (e) {
    ElMessage.error(e.message || '清空失败')
  } finally {
    clearingPortraitLoading.value = false
  }
}

/** 常见把「专业」误填进城市字段时的纠正（如意向城市显示为「软件工程」） */
const looksLikeMajorName = (s) => {
  const t = (s || '').trim()
  if (!t || t.length < 3) return false
  return /工程|科学|技术|学院|专业|学士|硕士|博士|学$|管理|设计|开发/.test(t) && !/[省市州县区旗岛]$/.test(t)
}
const looksLikeCityName = (s) => {
  const t = (s || '').trim()
  if (!t) return false
  return /[省市州县区旗岛]$|^北京|^上海|^天津|^重庆|^香港|^澳门|^深圳|^广州|^杭州|^南京|^武汉|^成都|^西安|^苏州|^长沙/.test(t)
    || (t.length <= 4 && !looksLikeMajorName(t))
}
const maybeFixCityMajor = (city, major) => {
  let c = (city || '').trim() || '—'
  let m = (major || '').trim() || '—'
  if (c !== '—' && m !== '—' && looksLikeMajorName(c) && (looksLikeCityName(m) || m.length <= 4)) {
    return { targetCity: m, major: c }
  }
  return { targetCity: c, major: m }
}

/** 画像字段在库里可能是 JSON 字符串；解析失败时返回 null，避免整块图谱被 try/catch 清空 */
const safeJsonRead = (raw) => {
  if (raw == null) return null
  if (typeof raw === 'object') return raw
  if (typeof raw !== 'string' || !String(raw).trim()) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

const parseGraphPayload = () => {
  try {
    const p = userData.value?.portrait || null
    if (!p && !nodePortraitDetail.value) return { evidence: null, summary: null, targetCareer: '—', targetCity: '—', major: '—' }

    let summary = null
    let evidence = null
    let targetCareer = '—'
    let targetCity = '—'
    let major = '—'
    let employmentAbilityScoresPortrait = null
    let userGraphSnapshotLocal = null

    if (p?.development_suggestion) {
      const obj = safeJsonRead(p.development_suggestion) || (typeof p.development_suggestion === 'object' ? p.development_suggestion : null)
      if (obj) {
        summary = obj?.summary || obj?.initialPortrait?.portraitSummary || null
        evidence = obj?.graphEvidence || obj?.initialPortrait?.graphEvidence || null
        const bi1 = obj?.initialPortrait?.basicInfo
        if (bi1) {
          if (bi1.targetCareer) targetCareer = String(bi1.targetCareer)
          if (bi1.targetCity) targetCity = String(bi1.targetCity)
          if (bi1.major) major = String(bi1.major)
        }
      }
    }

    if (p?.comprehensive_analysis) {
      const obj2 = safeJsonRead(p.comprehensive_analysis) || (typeof p.comprehensive_analysis === 'object' ? p.comprehensive_analysis : null)
      if (obj2) {
        evidence = evidence || obj2?.graphEvidence || obj2?.initialPortrait?.graphEvidence || null
        summary = summary || obj2?.initialPortrait?.portraitSummary || null
        const bi2 = obj2?.initialPortrait?.basicInfo
        if (bi2) {
          if (bi2.targetCareer) targetCareer = String(bi2.targetCareer)
          if (bi2.targetCity) targetCity = String(bi2.targetCity)
          if (bi2.major) major = String(bi2.major)
        }
        employmentAbilityScoresPortrait =
          employmentAbilityScoresPortrait ||
          obj2?.employmentAbilityScores ||
          obj2?.initialPortrait?.employmentAbilityScores ||
          null
        userGraphSnapshotLocal = obj2?.userGraphSnapshot || null
      }
    }

    if (p?.personality_trait) {
      const traitObj = safeJsonRead(p.personality_trait) || (typeof p.personality_trait === 'object' ? p.personality_trait : null)
      if (traitObj) {
        if (targetCareer === '—') targetCareer = traitObj?.targetCareer ? String(traitObj.targetCareer) : '—'
        if (targetCity === '—') targetCity = traitObj?.targetCity ? String(traitObj.targetCity) : '—'
        if (major === '—') major = traitObj?.major ? String(traitObj.major) : '—'
      }
    }

    const fixed = maybeFixCityMajor(targetCity, major)
    targetCity = fixed.targetCity
    major = fixed.major

    if (!evidence && nodePortraitDetail.value) {
      const row = nodePortraitDetail.value
      const rawReportJson = row?.report_json
      const reportObj =
        rawReportJson && typeof rawReportJson === 'object'
          ? rawReportJson
          : safeJsonRead(rawReportJson)
      const reportEvidence =
        reportObj?.graphEvidence ||
        reportObj?.initialPortrait?.graphEvidence ||
        null
      employmentAbilityScoresPortrait =
        employmentAbilityScoresPortrait ||
        reportObj?.employmentAbilityScores ||
        reportObj?.initialPortrait?.employmentAbilityScores ||
        null
      userGraphSnapshotLocal =
        userGraphSnapshotLocal ||
        reportObj?.userGraphSnapshot ||
        null
      evidence = {
        skillGapScore: Number(row?.skill_gap_score || 0),
        skillGapLevel: String(row?.skill_gap_level || ''),
        targetCareerSkills:
          Array.isArray(reportEvidence?.targetCareerSkills) && reportEvidence.targetCareerSkills.length
            ? reportEvidence.targetCareerSkills
            : (Array.isArray(row?.target_career_skills_json) ? row.target_career_skills_json : []),
        cityHotSkills:
          Array.isArray(reportEvidence?.cityHotSkills) && reportEvidence.cityHotSkills.length
            ? reportEvidence.cityHotSkills
            : (Array.isArray(row?.city_hot_skills_json) ? row.city_hot_skills_json : []),
        majorAdaptationPath:
          Array.isArray(reportEvidence?.majorAdaptationPath) && reportEvidence.majorAdaptationPath.length
            ? reportEvidence.majorAdaptationPath
            : (Array.isArray(row?.major_adaptation_path_json) ? row.major_adaptation_path_json : []),
        gapSkills: Array.isArray(reportEvidence?.gapSkills) ? reportEvidence.gapSkills : [],
        usedFallback: true
      }
      if (targetCareer === '—' && row?.target_career) targetCareer = String(row.target_career)
      if (targetCity === '—' && row?.target_city) targetCity = String(row.target_city)
      if (major === '—' && row?.major) major = String(row.major)
    }

    const normalizeSkillName = (item) => {
      if (!item) return ''
      if (typeof item === 'string') return item.trim()
      return String(item.skill || item.name || '').trim()
    }
    const normalizeWeight = (item) => {
      if (!item || typeof item !== 'object') return 0
      const n = Number(item.requiredWeight ?? item.weight ?? item.count ?? item.gap ?? 0)
      return Number.isFinite(n) ? n : 0
    }
    const toGapItem = (name, requiredWeight, hasSkill) => {
      const w = Math.max(0, Math.round(Number(requiredWeight || 0)))
      return {
        skill: name,
        requiredWeight: w,
        gap: hasSkill ? 0 : w,
        hasSkill: Boolean(hasSkill)
      }
    }

    if (evidence && (!Array.isArray(evidence.gapSkills) || !evidence.gapSkills.length)) {
      const required = Array.isArray(evidence.targetCareerSkills) ? evidence.targetCareerSkills : []
      const hasSet = new Set(
        (Array.isArray(userGraphSnapshotLocal?.hasSkills) ? userGraphSnapshotLocal.hasSkills : [])
          .map((x) => String(x || '').trim().toLowerCase())
          .filter(Boolean)
      )
      evidence.gapSkills = required
        .map((item) => {
          const name = normalizeSkillName(item)
          if (!name) return null
          const weight = normalizeWeight(item)
          const hasSkill = hasSet.has(name.toLowerCase())
          return toGapItem(name, weight, hasSkill)
        })
        .filter(Boolean)
        .filter((x) => !x.hasSkill && x.gap > 0)
        .sort((a, b) => b.gap - a.gap)
        .slice(0, 8)
    }

    if (targetCareer === '—') targetCareer = userData.value.career?.career_name || '—'
    const factualSummary = (() => {
      if (!evidence || typeof evidence !== 'object') return null
      const topCareerSkills = (Array.isArray(evidence.targetCareerSkills) ? evidence.targetCareerSkills : [])
        .map((x) => normalizeSkillName(x))
        .filter(Boolean)
        .slice(0, 4)
      const topGapSkills = (Array.isArray(evidence.gapSkills) ? evidence.gapSkills : [])
        .map((x) => normalizeSkillName(x))
        .filter(Boolean)
        .slice(0, 3)
      const topMajorPath = (Array.isArray(evidence.majorAdaptationPath) ? evidence.majorAdaptationPath : [])
        .map((x) => String(x?.job || x?.name || '').trim())
        .filter(Boolean)
        .slice(0, 2)

      if (!topCareerSkills.length && !topGapSkills.length && !topMajorPath.length) {
        return null
      }
      return {
        recommendationReason: topCareerSkills.length
          ? `基于图谱命中的目标岗位关键技能：${topCareerSkills.join('、')}`
          : `已命中目标岗位图谱节点（${targetCareer || '目标岗位'}）`,
        gapInsight: topGapSkills.length
          ? `当前最需优先补齐：${topGapSkills.join('、')}`
          : '未识别到明确的技能缺口（可能是当前技能与目标岗位匹配度较高）',
        majorInsight: topMajorPath.length
          ? `专业适配可优先关注：${topMajorPath.join('、')}`
          : `未提取到“${major || '当前专业'}”的稳定图谱适配路径`
      }
    })()

    const normalizedSummary =
      summary && typeof summary === 'object'
        ? summary
        : (typeof summary === 'string' && summary.trim()
            ? { recommendationReason: summary.trim(), gapInsight: '', majorInsight: '' }
            : null)

    return { evidence, summary: normalizedSummary || factualSummary, targetCareer, targetCity, major, employmentAbilityScoresPortrait }
  } catch {
    return { evidence: null, summary: null, targetCareer: '—', targetCity: '—', major: '—', employmentAbilityScoresPortrait: null }
  }
}

const graphPayload = computed(() => parseGraphPayload())
const graphEvidence = computed(() => graphPayload.value.evidence)
const graphSummary = computed(() => graphPayload.value.summary)
const graphTargetCareer = computed(() => graphPayload.value.targetCareer)
const graphTargetCity = computed(() => graphPayload.value.targetCity)
const graphMajor = computed(() => graphPayload.value.major)
const employmentAbilityScoresPortrait = computed(() => graphPayload.value.employmentAbilityScoresPortrait || null)

const employmentAbilityRows = computed(() => {
  const a = employmentAbilityScoresPortrait.value
  if (!a || typeof a !== 'object') return []
  const ss = a.subScores || {}
  const ev = a.evidenceSummary || {}

  const score = (n) => (typeof n === 'number' && Number.isFinite(n) ? Math.round(n) : '-')
  const hit = (n) => (typeof n === 'number' && Number.isFinite(n) ? n : '-')

  return [
    {
      name: '专业技能',
      score: score(ss.hardSkillScore),
      evidence: `硬技能条目数 ${ev.hardSkillCount || 0}；核心技能命中 ${(ev.matchedRequiredSkills || []).length}/${ev.requiredSkillCount || 0}`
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
      score: score(ss.internshipAbilityScore),
      evidence: `实习/项目相关命中 ${hit(ss.internshipHitCount)}；简历实习文本长度 ${ss.internshipSummaryLen ?? 0}`
    }
  ]
})
const employmentAbilityOverview = computed(() => {
  const a = employmentAbilityScoresPortrait.value
  if (!a || typeof a !== 'object') return null
  const n = (x) => (typeof x === 'number' && Number.isFinite(x) ? Math.round(x) : '-')
  return {
    completenessScore: n(a.completenessScore),
    competitivenessScore: n(a.competitivenessScore),
    confidenceScore: n(a.confidenceScore),
    levels: a.levels || {},
    weightProfile: a.weightProfile || 'general',
    dimensionWeights: a.dimensionWeights || {},
    keyEvidenceItems: Array.isArray(a?.explainabilityReport?.keyEvidenceItems) ? a.explainabilityReport.keyEvidenceItems : [],
    formula: a?.explainabilityReport?.scoringFormulaSnippet || {},
    explanation: a.explanation || {}
  }
})
const userGraphSnapshot = computed(() => {
  try {
    const p = userData.value?.portrait || null
    if (!p?.comprehensive_analysis) return null
    const obj = typeof p.comprehensive_analysis === 'string' ? JSON.parse(p.comprehensive_analysis) : p.comprehensive_analysis
    return obj?.userGraphSnapshot || null
  } catch {
    return null
  }
})

const gapChartRef = ref(null)

const renderGapChart = () => {
  const ev = graphEvidence.value
  if (!ev || !gapChartRef.value) return
  const score = Number(ev.skillGapScore ?? 0)
  const chart = echarts.init(gapChartRef.value)
  chart.setOption({
    tooltip: { formatter: '{b}: {c}' },
    series: [
      {
        type: 'gauge',
        startAngle: 210,
        endAngle: -30,
        min: 0,
        max: 100,
        splitNumber: 5,
        progress: { show: true, width: 10 },
        axisLine: { lineStyle: { width: 10 } },
        axisTick: { show: false },
        splitLine: { length: 10, lineStyle: { width: 2 } },
        axisLabel: { distance: 14, fontSize: 10 },
        pointer: { show: true, length: '55%', width: 4 },
        title: { show: true, offsetCenter: [0, '70%'], fontSize: 12 },
        detail: { valueAnimation: true, fontSize: 18, offsetCenter: [0, '35%'] },
        data: [{ value: score, name: '技能缺口' }]
      }
    ]
  })
}

// 用户信息
const username = computed(() => {
  return userData.value.username || localStorage.getItem('username') || '用户'
})

const userAvatar = computed(() => {
  const avatarFromData = userData.value?.avatar
  const localAvatar = localStorage.getItem('avatar')
  
  // 优先使用后端返回的头像
  if (avatarFromData) {
    // 处理可能的相对路径
    if (avatarFromData.startsWith('/')) {
      return `http://127.0.0.1:8080${avatarFromData}`
    }
    if (avatarFromData.startsWith('http')) {
      return avatarFromData
    }
    return avatarFromData
  }
  
  // 使用本地存储的头像
  if (localAvatar) {
    if (localAvatar.startsWith('/')) {
      return `http://127.0.0.1:8080${localAvatar}`
    }
    if (localAvatar.startsWith('http')) {
      return localAvatar
    }
    return localAvatar
  }
  
  // 默认头像
  return 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'
})

const formattedDate = computed(() => {
  if (!userData.value.created_at) return '未知'
  return new Date(userData.value.created_at).toLocaleDateString('zh-CN')
})

const currentDate = computed(() => {
  return new Date().toLocaleDateString('zh-CN')
})

// 判断是否有数据
const hasData = computed(() => {
  const data = userData.value
  return (
    data.user_id !== null ||
    data.username !== null ||
    data.userAssessment?.length > 0 ||
    data.assessmentReport !== null ||
    data.learn_plan?.length > 0 ||
    data.career !== null
  )
})

const isAssessmentRecordCompleted = (a) => {
  if (!a) return false
  const st = a.assessment_status
  if (['已完成', 'COMPLETED', 'completed', '完成'].includes(st)) return true
  if (a.end_time) {
    const t = new Date(a.end_time).getTime()
    return !Number.isNaN(t) && t > 0
  }
  return false
}

// 用户标签 - 根据真实数据生成（与「已完成测评」统计口径一致）
const userTags = computed(() => {
  const tags = []
  const ar = userData.value.assessmentReport
  const hasReportBody = ar && (
    (ar.ai_interpretation && String(ar.ai_interpretation).trim()) ||
    (ar.skill_score && String(ar.skill_score).trim())
  )
  const completedN = (userData.value.userAssessment || []).filter(isAssessmentRecordCompleted).length
  if (completedN > 0 || hasReportBody) {
    tags.push({ label: '测评报告已同步', type: 'success', icon: CircleCheck })
  }
  if (userData.value.portrait?.personality_trait) {
    try {
      const traitObj = JSON.parse(userData.value.portrait.personality_trait)
      const ct = traitObj?.quickCareerType || traitObj?.careerType
      if (ct) tags.push({ label: String(ct), type: 'primary' })
      const tc = traitObj?.targetCareer
      if (tc && String(tc) !== String(ct)) tags.push({ label: String(tc), type: 'success' })
    } catch {
      /* 非 JSON 的旧数据忽略 */
    }
  }
  if (userData.value.learn_plan?.length > 0) tags.push({ label: '学习中', type: 'warning' })
  if (tags.length === 0) tags.push({ label: '待完成测评', type: 'info' })
  return tags
})

// 统计数据计算（已完成 = 状态标记或已写 end_time，避免「有报告却显示 0」）
const assessmentCompletedCount = computed(() => {
  const list = userData.value.userAssessment || []
  return list.filter(isAssessmentRecordCompleted).length
})
const assessmentTotalCount = computed(() => (userData.value.userAssessment || []).length)

const learnPlanCount = computed(() => {
  if (!userData.value.learn_plan) return 0
  return userData.value.learn_plan.length
})

const topSkillName = computed(() => {
  const disp = skillScoresDisplay.value
  if (!disp) return 'N/A'
  const maxSkill = Object.entries(disp).reduce(
    (max, [key, value]) => (value > max.value ? { key, value } : max),
    { key: '', value: 0 }
  )
  return maxSkill.key || 'N/A'
})

// 解析JSON数据
const parseReportJsonField = (raw) => {
  if (raw == null) return null
  if (typeof raw === 'object') return raw
  if (typeof raw !== 'string') return null
  const t = raw.trim()
  if (!t || t === 'null') return null
  try {
    return JSON.parse(t)
  } catch {
    return null
  }
}

const extractNumericPersonalityMap = (parsed) => {
  if (!parsed || typeof parsed !== 'object') return null
  const result = {}
  for (const [k, v] of Object.entries(parsed)) {
    if (k === 'summary') continue
    const n = typeof v === 'number' ? v : (typeof v === 'string' && v !== '' && !Number.isNaN(Number(v)) ? Number(v) : null)
    if (n != null && typeof n === 'number') result[k] = n
  }
  return Object.keys(result).length > 0 ? result : null
}

/** 大五历史数据可能为 0–10，统一为 0–100 以便雷达图与进度条 */
const normalizeBigFiveTo100 = (map) => {
  if (!map || typeof map !== 'object') return null
  const nums = Object.values(map).filter((v) => typeof v === 'number' && !Number.isNaN(v))
  if (!nums.length) return null
  const maxv = Math.max(...nums)
  if (maxv <= 10) {
    const o = {}
    for (const [k, v] of Object.entries(map)) {
      if (typeof v === 'number' && !Number.isNaN(v)) o[k] = Math.min(100, Math.round(v * 10))
    }
    return Object.keys(o).length ? o : null
  }
  return { ...map }
}

const BIG5_KEYS = ['开放性', '尽责性', '外向性', '宜人性', '神经质']
/** 后端仍可能写入八维；前端雷达只取有信号维度，并排除几乎无题的「环保性」 */
const COMET_DIM_KEYS_LEGACY = ['直观性展示', '功能性', '使用价值导向', '经济性', '工作过程导向', '社会接受度', '环保性', '创造性']
const COMET_RADAR_CANDIDATES = ['功能性', '使用价值导向', '经济性', '工作过程导向', '创造性', '直观性展示', '社会接受度']
const COMET_DIM_SET = new Set(COMET_DIM_KEYS_LEGACY)

const personalityScores = computed(() => {
  try {
    const s = userData.value.assessmentReport?.personality_score
    const parsed = parseReportJsonField(s)
    if (parsed) {
      const inner = parsed.personality_analysis && typeof parsed.personality_analysis === 'object'
        ? parsed.personality_analysis
        : parsed
      const direct = extractNumericPersonalityMap(inner)
      if (direct) {
        const n = normalizeBigFiveTo100(direct)
        if (n && BIG5_KEYS.some((k) => n[k] != null)) return n
      }
    }
  } catch (e) { console.warn('解析personality_score失败', e) }
  try {
    const pt = userData.value.portrait?.personality_trait
    if (!pt) return null
    const o = typeof pt === 'string' ? JSON.parse(pt) : pt
    const cp = o?.cometPersonality
    if (cp && typeof cp === 'object') {
      const fromComet = extractNumericPersonalityMap(cp)
      if (fromComet) return normalizeBigFiveTo100(fromComet)
    }
  } catch (e) { console.warn('从画像 cometPersonality 解析人格分失败', e) }
  return null
})

/** 无大五时：只展示得分≥10 的维度（过滤未触达维度的 0 分针脚） */
const cometRadarScores = computed(() => {
  const raw = skillScores.value
  if (!raw || typeof raw !== 'object') return null
  const pairs = []
  for (const k of COMET_RADAR_CANDIDATES) {
    if (raw[k] == null || raw[k] === '') continue
    const n = Number(raw[k])
    if (Number.isNaN(n)) continue
    if (n < 10) continue
    pairs.push([k, Math.max(0, Math.min(100, n))])
  }
  pairs.sort((a, b) => b[1] - a[1])
  const top = pairs.slice(0, 6)
  return top.length >= 3 ? Object.fromEntries(top) : null
})

const radarKind = computed(() => {
  const p = personalityScores.value
  if (p && BIG5_KEYS.some((k) => p[k] != null)) return 'big5'
  if (cometRadarScores.value) return 'comet'
  return null
})

const radarSectionTitle = computed(() =>
  radarKind.value === 'comet' ? '📊 核心能力雷达（测评有分维度）' : '🧠 人格特质雷达（大五）'
)

const radarHasData = computed(() => radarKind.value != null)

const radarChartPayload = computed(() => {
  if (radarKind.value === 'big5' && personalityScores.value) {
    const m = {}
    for (const k of BIG5_KEYS) {
      if (personalityScores.value[k] != null) m[k] = personalityScores.value[k]
    }
    return Object.keys(m).length ? { kind: 'big5', scores: m } : null
  }
  if (radarKind.value === 'comet' && cometRadarScores.value) {
    return { kind: 'comet', scores: cometRadarScores.value }
  }
  return null
})

const interestScores = computed(() => {
  try {
    const parsed = parseReportJsonField(userData.value.assessmentReport?.interest_score)
    if (!parsed || typeof parsed !== 'object') return null
    const inner = parsed.career_interests && typeof parsed.career_interests === 'object'
      ? parsed.career_interests
      : parsed
    const result = {}
    for (const [k, v] of Object.entries(inner)) {
      if (k === 'summary') continue
      if (typeof v === 'number') result[k] = v
    }
    return Object.keys(result).length > 0 ? result : null
  } catch (e) { console.warn('解析interest_score失败', e) }
  return null
})

const skillScores = computed(() => {
  try {
    const parsed = parseReportJsonField(userData.value.assessmentReport?.skill_score)
    if (!parsed || typeof parsed !== 'object') return null
    let src = parsed
    if (parsed.radar_scores && typeof parsed.radar_scores === 'object') {
      src = parsed.radar_scores
    } else if (parsed.skill_assessment && typeof parsed.skill_assessment === 'object') {
      src = parsed.skill_assessment
    }
    const result = {}
    for (const [k, v] of Object.entries(src)) {
      if (k === 'summary') continue
      const n = typeof v === 'number' ? v : (typeof v === 'string' && v !== '' && !Number.isNaN(Number(v)) ? Number(v) : null)
      if (n != null) result[k] = n
    }
    return Object.keys(result).length > 0 ? result : null
  } catch (e) { console.warn('解析skill_score失败', e) }
  return null
})

/** 过滤报告里混入的非技能噪声项，避免柱状图像「硬编码演示」 */
const skillNoise = /升职|政治|人际|办公室|关系户|摸鱼|加班文化|画饼|团建$/i
const skillScoresDisplay = computed(() => {
  const raw = skillScores.value
  if (!raw || typeof raw !== 'object') return null
  const entries = Object.entries(raw).filter(([k, v]) => {
    if (typeof v !== 'number' || k === 'summary') return false
    if (skillNoise.test(k)) return false
    if (String(k).length > 20) return false
    if (k === '环保性') return false
    if (COMET_DIM_SET.has(k) && v < 8) return false
    return true
  })
  if (!entries.length) return null
  entries.sort((a, b) => b[1] - a[1])
  return Object.fromEntries(entries.slice(0, 8))
})

// 检查数据是否存在
const hasAssessmentReport = computed(() => {
  return userData.value.assessmentReport && Object.keys(userData.value.assessmentReport).length > 0
})

const hasLearnPlans = computed(() => {
  return userData.value.learn_plan && userData.value.learn_plan.length > 0
})

// 人格特质卡片：仅在大五雷达时使用（COMET 八维雷达不展示大五卡片）
const personalityTraits = computed(() => {
  const scores = personalityScores.value
  if (!scores || radarKind.value !== 'big5') return []
  return BIG5_KEYS.filter((k) => scores[k] != null).map((name) => {
    const pct = Math.min(100, Math.max(0, Number(scores[name]) || 0))
    return {
      name,
      score: scores[name],
      displayScore: `${Math.round(pct)}`,
      percentage: pct,
      description: getTraitDescription(name, pct)
    }
  })
})

const getTraitDescription = (trait, pct) => {
  const descriptions = {
    '外向性': pct > 70 ? '外向活跃，善于社交' : pct > 45 ? '适中，能独立能协作' : '偏内向，喜深度专注',
    '宜人性': pct > 70 ? '友善合作，容易相处' : pct > 45 ? '适中，能保持良好关系' : '较为独立直接',
    '尽责性': pct > 70 ? '责任心强，做事有条理' : pct > 45 ? '适中，能完成既定任务' : '较为灵活随性',
    '神经质': pct > 70 ? '情绪敏感，压力反应明显' : pct > 45 ? '适中，情绪较稳定' : '情绪稳定，抗压较好',
    '开放性': pct > 70 ? '思想开放，乐于接受新事物' : pct > 45 ? '适中，能接受合理变化' : '偏稳健，偏好熟悉方式'
  }
  return descriptions[trait] || '暂无描述'
}

const skillAssessmentSummaryFromReport = computed(() => {
  const p = parseReportJsonField(userData.value.assessmentReport?.skill_score)
  if (!p) return ''
  if (typeof p.summary === 'string' && p.summary.trim()) return p.summary.trim()
  const sa = p.skill_assessment
  if (sa && typeof sa === 'object' && typeof sa.summary === 'string') return sa.summary.trim()
  return ''
})

/** 报告人格 JSON 中的文字解读（overall_summary 缺失时的兜底） */
const personalityReportSummary = computed(() => {
  try {
    const p = parseReportJsonField(userData.value.assessmentReport?.personality_score)
    if (!p || typeof p !== 'object') return ''
    const inner = p.personality_analysis && typeof p.personality_analysis === 'object'
      ? p.personality_analysis
      : p
    const s = inner?.summary
    return typeof s === 'string' && s.trim() ? s.trim() : ''
  } catch {
    return ''
  }
})

/** 霍兰德兴趣 JSON 中的 summary */
const careerInterestReportSummary = computed(() => {
  try {
    const parsed = parseReportJsonField(userData.value.assessmentReport?.interest_score)
    if (!parsed || typeof parsed !== 'object') return ''
    const inner = parsed.career_interests && typeof parsed.career_interests === 'object'
      ? parsed.career_interests
      : parsed
    const s = inner?.summary
    return typeof s === 'string' && s.trim() ? s.trim() : ''
  } catch {
    return ''
  }
})

const portraitInsightSummary = computed(() => {
  const ar = userData.value.assessmentReport
  if (ar?.ai_interpretation && String(ar.ai_interpretation).trim()) {
    return String(ar.ai_interpretation).trim()
  }
  const sug = userData.value.portrait?.development_suggestion
  if (sug && String(sug).trim()) return String(sug).trim()
  const ca = userData.value.portrait?.comprehensive_analysis
  if (ca && String(ca).trim()) return String(ca).trim().slice(0, 900)
  const pn = personalityReportSummary.value
  if (pn) return pn
  const cn = careerInterestReportSummary.value
  if (cn) return cn
  return ''
})

const hasPortraitInsight = computed(() => !!(
  portraitInsightSummary.value ||
  userData.value.assessmentReport?.values_summary ||
  skillAssessmentSummaryFromReport.value
))

const INSIGHT_PREVIEW_LEN = 280
const insightExpanded = ref(false)

const valuesSummaryRaw = computed(() => {
  const v = userData.value.assessmentReport?.values_summary
  if (v == null) return ''
  return String(v).trim()
})

function truncateForInsight(text, expanded) {
  if (!text) return ''
  if (expanded || text.length <= INSIGHT_PREVIEW_LEN) return text
  return `${text.slice(0, INSIGHT_PREVIEW_LEN)}…`
}

const insightSummaryDisplay = computed(() =>
  truncateForInsight(portraitInsightSummary.value, insightExpanded.value)
)

const valuesSummaryDisplay = computed(() =>
  truncateForInsight(valuesSummaryRaw.value, insightExpanded.value)
)

const skillSummaryDisplay = computed(() =>
  truncateForInsight(skillAssessmentSummaryFromReport.value, insightExpanded.value)
)

const insightHasLongText = computed(() => {
  const over = (s) => s && s.length > INSIGHT_PREVIEW_LEN
  return (
    over(portraitInsightSummary.value) ||
    over(valuesSummaryRaw.value) ||
    over(skillAssessmentSummaryFromReport.value)
  )
})

/** skill_score JSON 中的可解释性与质量标记（由后端写入） */
const skillScoreExtras = computed(() => {
  const p = parseReportJsonField(userData.value.assessmentReport?.skill_score)
  if (!p || typeof p !== 'object') return null
  return {
    source: p._report_source || '',
    warnings: Array.isArray(p._validation_warnings) ? p._validation_warnings : [],
    evidence: Array.isArray(p._evidence_items) ? p._evidence_items : [],
    radarRationale:
      typeof p._radar_rationale === 'object' && p._radar_rationale && !Array.isArray(p._radar_rationale)
        ? p._radar_rationale
        : null
  }
})

/** 大五各维一句推断依据 */
const personalityDimensionNotes = computed(() => {
  const p = parseReportJsonField(userData.value.assessmentReport?.personality_score)
  if (!p || typeof p !== 'object') return {}
  const pr = p.per_dimension_rationale
  if (!pr || typeof pr !== 'object') return {}
  const o = {}
  for (const [k, v] of Object.entries(pr)) {
    if (typeof v === 'string' && v.trim()) o[k] = v.trim()
  }
  return o
})

// 获取并合并所有接口数据
const fetchAllUserInfo = async () => {
  loading.value = true
  error.value = ''
  
  const username = localStorage.getItem('username')
  
  if (!username) {
    error.value = '未获取到用户名，请先登录'
    ElMessage.error('请先登录')
    router.push('/login')
    loading.value = false
    return
  }
  
  try {
    const [portraitRes, reportRes, learnRes, detailRes] = await Promise.allSettled([
      axios.get('http://127.0.0.1:8080/getuserportraitbyusername', { 
        params: { username }, 
        timeout: 10000 
      }),
      axios.get('http://127.0.0.1:8080/getusereportbyusername', { 
        params: { username }, 
        timeout: 10000 
      }),
      axios.get('http://127.0.0.1:8080/getuserlearnbyusername', { 
        params: { username }, 
        timeout: 10000 
      }),
      axios.get('http://127.0.0.1:8080/getuserdetailbyusername', {
        params: { username },
        timeout: 10000
      })
    ])
    
    const mergedData = {}
    
    // 处理接口1数据
    if (portraitRes.status === 'fulfilled' && (portraitRes.value.data.code === 0 || portraitRes.value.data.code === 200)) {
      const data1 = portraitRes.value.data.data || portraitRes.value.data
      Object.assign(mergedData, {
        user_id: data1.user_id,
        username: data1.username,
        avatar: data1.avatar,
        created_at: data1.created_at,
        userAssessment: data1.userAssessment || [],
        portrait: data1.portrait
      })
    }
    
    // 处理接口2数据
    if (reportRes.status === 'fulfilled' && (reportRes.value.data.code === 0 || reportRes.value.data.code === 200)) {
      const data2 = reportRes.value.data.data || reportRes.value.data
      mergedData.assessmentReport = data2.assessmentReport || null
      const fromReport = data2.userAssessment || []
      const fromPortrait = mergedData.userAssessment || []
      const map = new Map()
      for (const a of [...fromReport, ...fromPortrait]) {
        if (a && a.id != null && !map.has(Number(a.id))) map.set(Number(a.id), a)
      }
      mergedData.userAssessment = [...map.values()].sort(
        (a, b) => new Date(b.start_time || 0) - new Date(a.start_time || 0)
      )
    }
    
    // 处理接口3数据
    if (learnRes.status === 'fulfilled' && (learnRes.value.data.code === 0 || learnRes.value.data.code === 200)) {
      const data3 = learnRes.value.data.data || learnRes.value.data
      mergedData.learn_plan = data3.learn_plan || []
      mergedData.career = data3.career || null
    }

    // 处理接口4数据（detail）
    if (detailRes.status === 'fulfilled' && (detailRes.value.data.code === 0 || detailRes.value.data.code === 200)) {
      const data4 = detailRes.value.data.data || detailRes.value.data
      mergedData.detail = data4.detail || null
    }

    // 如果没有获取到assessmentReport，尝试从第一个接口获取
    if (!mergedData.assessmentReport && portraitRes.status === 'fulfilled') {
      const data1 = portraitRes.value.data.data || portraitRes.value.data
      mergedData.assessmentReport = data1.assessmentReport || null
    }
    
    userData.value = mergedData

    const uid = Number(mergedData.user_id || 0)
    if (uid) {
      try {
        const { data } = await axios.get(`${NODE_PORTRAIT_API}/api/portrait/detail`, {
          params: { userId: uid },
          timeout: 10000
        })
        if (data?.code === 0 && data?.data) {
          nodePortraitDetail.value = data.data
        }
      } catch {
        // 保留已有 nodePortraitDetail（例如刚简历建像后已写入的本地快照），避免拉取失败导致图谱整块消失
      }
    } else {
      nodePortraitDetail.value = null
    }

    seedResumeFormFromProfile()
    
    if (Object.keys(mergedData).length > 0) {
      ElMessage.success('用户数据加载完成')
    } else {
      ElMessage.warning('暂无用户数据')
    }
    
  } catch (err) {
    console.error('数据请求失败:', err)
    error.value = '数据加载失败，请稍后重试'
    ElMessage.error(error.value)
  } finally {
    loading.value = false
  }
}

// 工具函数
const formatDate = (dateString) => {
  if (!dateString) return '未知'
  return new Date(dateString).toLocaleDateString('zh-CN')
}

const parseCareerRecommendations = (recommendation) => {
  if (!recommendation) return [];
  
  // 清理原始文本：匹配“职业 + 重复百分比”并保留一个百分比
  const cleanedText = recommendation
    .replace(/(\S+)\s+(\d+)%\s+\2%/g, '$1（匹配度$2%）') // 把“UI/UX设计师 95% 95%”转成“UI/UX设计师（匹配度95%）”
    .replace(/、\s*/g, '') // 去除多余逗号
    .trim();

  // 匹配整理后的职业推荐
  const matches = cleanedText.match(/([^（）]+)（匹配度(\d+)%）/g);
  if (!matches) return [];
  
  return matches.map(match => {
    const [, career, matchRate] = match.match(/([^（）]+)（匹配度(\d+)%）/);
    return {
      career: career.trim(),
      matchRate: parseInt(matchRate)
    };
  });
};

// 颜色获取函数
const getTraitColor = (percentage) => {
  if (percentage >= 72) return '#67c23a'
  if (percentage >= 48) return '#e6a23c'
  return '#409eff'
}

const getInterestTagType = (score) => {
  if (score >= 80) return 'success'
  if (score >= 60) return 'warning'
  return 'info'
}

const getSkillColor = (score) => {
  if (score >= 85) return 'linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)'
  if (score >= 70) return '#e6a23c'
  return '#909399'
}

const getPlanStatusType = (status) => {
  switch(status) {
    case 1: return 'success'
    case 0: return 'warning'
    default: return 'info'
  }
}

const getPlanStatusText = (status) => {
  switch(status) {
    case 1: return '进行中'
    case 0: return '未开始'
    default: return '未知'
  }
}

const getProgressColor = (percentage) => {
  if (percentage >= 80) return '#67c23a'
  if (percentage >= 50) return '#e6a23c'
  return 'linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)'
}

const getMatchColor = (percentage) => {
  if (percentage >= 90) return '#67c23a'
  if (percentage >= 75) return '#e6a23c'
  return 'linear-gradient(135deg, #1a2980 0%, #26d0ce 100%)'
}

// 导航函数
const goBack = () => {
  router.back()
}

const exportReport = () => {
  exporting.value = true
  setTimeout(() => {
    ElMessage.success('个人画像报告已生成PDF文件')
    exporting.value = false
  }, 1500)
}

const shareProfile = () => {
  ElMessage.info('分享功能已开启')
}

// 页面加载
const radarChartRef = ref(null)
const skillChartRef = ref(null)
const interestChartRef = ref(null)
let radarChart = null
let skillChart = null
let interestChart = null

const initRadarChart = () => {
  if (!radarChartRef.value) return
  const payload = radarChartPayload.value
  if (!payload?.scores || typeof payload.scores !== 'object') return
  const keys = Object.keys(payload.scores)
  const vals = keys.map((k) => payload.scores[k])
  const seriesName = payload.kind === 'comet' ? '核心能力(COMET)' : '人格特质(大五)'
  import('echarts').then(echarts => {
    if (radarChart) radarChart.dispose()
    radarChart = echarts.init(radarChartRef.value)
    radarChart.setOption({
      backgroundColor: 'transparent',
      radar: {
        indicator: keys.map(k => ({ name: k, max: 100 })),
        shape: 'circle',
        splitNumber: 4,
        axisName: { color: '#1a2980', fontSize: keys.length > 6 ? 10 : 12, fontWeight: 600 },
        splitLine: { lineStyle: { color: 'rgba(26,41,128,0.15)' } },
        splitArea: { areaStyle: { color: ['rgba(26,41,128,0.04)', 'rgba(38,208,206,0.04)'] } },
        axisLine: { lineStyle: { color: 'rgba(26,41,128,0.2)' } }
      },
      series: [{ type: 'radar',
        data: [{ value: vals, name: seriesName,
          areaStyle: { color: 'rgba(26,41,128,0.15)' },
          lineStyle: { color: '#1a2980', width: 2 },
          itemStyle: { color: '#26d0ce' }
        }]
      }],
      tooltip: { trigger: 'item' }
    })
  })
}

const initSkillChart = () => {
  if (!skillChartRef.value) return
  const scores = skillScoresDisplay.value
  if (!scores || Object.keys(scores).length === 0) return
  import('echarts').then(echarts => {
    if (skillChart) skillChart.dispose()
    skillChart = echarts.init(skillChartRef.value)
    const keys = Object.keys(scores)
    const vals = Object.values(scores)
    skillChart.setOption({
      backgroundColor: 'transparent',
      grid: { left: '3%', right: '8%', top: '5%', bottom: '3%', containLabel: true },
      xAxis: { type: 'value', max: 100, axisLabel: { color: '#666' }, splitLine: { lineStyle: { color: '#eee' } } },
      yAxis: { type: 'category', data: keys, axisLabel: { color: '#333', fontSize: 12 }, axisTick: { show: false } },
      series: [{ type: 'bar', data: vals, barMaxWidth: 18,
        itemStyle: { borderRadius: [0,8,8,0],
          color: (p) => { const v = p.value; return v >= 80 ? '#1a2980' : v >= 60 ? '#26d0ce' : '#90c0f8' }
        },
        label: { show: true, position: 'right', formatter: '{c}%', color: '#333', fontSize: 12 }
      }],
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } }
    })
  })
}

const initInterestChart = () => {
  if (!interestChartRef.value) return
  const scores = interestScores.value
  if (!scores || Object.keys(scores).length === 0) return
  import('echarts').then(echarts => {
    if (interestChart) interestChart.dispose()
    interestChart = echarts.init(interestChartRef.value)
    const entries = Object.entries(scores)
    interestChart.setOption({
      backgroundColor: 'transparent',
      tooltip: { trigger: 'item', formatter: '{b}: {c}%' },
      legend: { bottom: '0%', textStyle: { color: '#333', fontSize: 11 } },
      series: [{ type: 'pie', radius: ['40%', '70%'], center: ['50%', '45%'],
        data: entries.map(([k,v]) => ({ name: k, value: v })),
        itemStyle: { borderRadius: 6, borderWidth: 2, borderColor: '#fff' },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 13, fontWeight: 'bold' } }
      }],
      color: ['#1a2980','#26d0ce','#409eff','#67c23a','#e6a23c','#f56c6c','#9b59b6']
    })
  })
}

onMounted(() => {
  fetchAllUserInfo().then(() => {
    nextTick(() => {
      setTimeout(() => {
        initRadarChart()
        initSkillChart()
        initInterestChart()
        renderGapChart()
      }, 300)
    })
  })
})

watch(() => userData.value, () => {
  nextTick(() => {
    setTimeout(() => {
      initRadarChart()
      initSkillChart()
      initInterestChart()
    }, 300)
  })
}, { deep: true })

// 专门监听图表数据变化，确保 DOM 已渲染
watch([radarChartPayload, personalityScores, skillScoresDisplay, interestScores], () => {
  nextTick(() => {
    setTimeout(() => {
      initRadarChart()
      initSkillChart()
      initInterestChart()
    }, 500)
  })
})

// 暴露刷新方法
defineExpose({
  refresh: fetchAllUserInfo
})
</script>

<style scoped>
.user-portrait-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
  font-family: 'Segoe UI', 'PingFang SC', sans-serif;
  color: #333;
}

/* ====== 头部 ====== */
.portrait-header {
  background: white;
  box-shadow: 0 2px 10px rgba(26,41,128,0.08);
  position: sticky;
  top: 0;
  z-index: 1000;
}
.header-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 32px;
  height: 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.header-left { display: flex; align-items: center; gap: 20px; }
.back-btn {
  width: 36px; height: 36px; border-radius: 50%;
  background: #f0f4ff; border: 1px solid #d0dbff;
  color: #1a2980; cursor: pointer; display: flex; align-items: center; justify-content: center;
  transition: all 0.2s;
}
.back-btn:hover { background: #e0e8ff; }
.logo-section { display: flex; align-items: center; gap: 10px; }
.logo-icon { color: #1a2980; font-size: 22px; }
.logo-text { margin: 0; font-size: 18px; font-weight: 700; color: #1a2980; letter-spacing: 1px; }
.logo-subtitle { margin: 0; font-size: 11px; color: #999; }
.header-right { display: flex; align-items: center; gap: 12px; }
.username { color: #333; font-size: 14px; }

/* ECharts 容器 */
.echarts-container {
  width: 100%;
  height: 280px;
  margin: 8px 0 16px;
}
.echarts-pie {
  height: 300px;
}

/* ====== 主内容 ====== */
.portrait-main { max-width: 1400px; margin: 0 auto; padding: 32px 24px; }

.loading-section, .error-section {
  background: white; border-radius: 16px; padding: 40px;
  box-shadow: 0 2px 12px rgba(26,41,128,0.06);
}

/* ====== 概览卡片 ====== */
.overview-section { margin-bottom: 24px; }
.overview-card {
  background: linear-gradient(135deg, rgba(26,41,128,0.06) 0%, rgba(38,208,206,0.06) 100%) !important;
  border: 1px solid rgba(26,41,128,0.12) !important;
  border-radius: 16px !important;
}
.overview-content { display: flex; align-items: center; justify-content: space-between; gap: 24px; flex-wrap: wrap; }
.avatar-info { display: flex; align-items: center; gap: 20px; }
.avatar-wrapper { position: relative; }
.avatar-status {
  position: absolute; bottom: 2px; right: 2px;
  width: 20px; height: 20px; border-radius: 50%;
  background: #26d0ce; display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 12px;
}
.basic-info h2 { margin: 0 0 8px; font-size: 22px; font-weight: 700; color: #1a2980; }
.info-meta { display: flex; gap: 16px; margin-bottom: 12px; flex-wrap: wrap; }
.meta-item { display: flex; align-items: center; gap: 4px; font-size: 13px; color: #666; }
.user-tags { display: flex; gap: 8px; flex-wrap: wrap; }
.stat-cards { display: flex; gap: 16px; }
.stat-card {
  background: white; border: 1px solid #e8f0ff;
  border-radius: 14px; padding: 16px 20px;
  display: flex; align-items: center; gap: 12px; min-width: 130px;
  box-shadow: 0 2px 8px rgba(26,41,128,0.06);
}
.stat-icon { font-size: 24px; color: #1a2980; }
.stat-number { font-size: 26px; font-weight: 800; color: #1a2980; line-height: 1; }
.stat-label { font-size: 12px; color: #999; margin-top: 4px; }
.stat-sub { font-size: 11px; color: #94a3b8; margin-top: 6px; line-height: 1.35; max-width: 140px; }

/* ====== 画像解读（置顶） ====== */
.insight-section { margin-bottom: 24px; }
.insight-card {
  background: linear-gradient(135deg, #ffffff 0%, #f8faff 100%) !important;
  border: 1px solid rgba(26, 41, 128, 0.12) !important;
  border-radius: 20px !important;
  box-shadow: 0 8px 28px rgba(26, 41, 128, 0.07) !important;
}
.insight-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 24px;
  align-items: start;
}
@media (max-width: 900px) {
  .insight-grid { grid-template-columns: 1fr; }
}
.insight-subtitle {
  font-size: 13px;
  font-weight: 700;
  color: #1a2980;
  margin: 0 0 10px;
}
.insight-subtitle:not(:first-child) { margin-top: 18px; }
.insight-text {
  font-size: 14px;
  line-height: 1.75;
  color: #334155;
  margin: 0;
  white-space: pre-wrap;
}
.insight-muted { color: #64748b; font-size: 13px; }
.report-quality-banner { margin-bottom: 14px; }
.evidence-block { margin: 16px 0; padding: 12px 14px; background: #f8fafc; border-radius: 10px; border: 1px solid #e2e8f0; }
.evidence-list { margin: 8px 0 0; padding-left: 20px; line-height: 1.65; font-size: 13px; color: #334155; }
.trait-rationale { font-size: 12px; margin-top: 8px; line-height: 1.5; }
.radar-hint {
  font-size: 12px;
  color: #64748b;
  margin: -4px 0 12px;
  line-height: 1.5;
}

/* ====== 能力分析区 ====== */
.ability-section { display: flex; flex-direction: row; gap: 20px; align-items: flex-start; }
.main-ability { flex: 1; min-width: 0; }
.side-info { width: 360px; flex-shrink: 0; display: flex; flex-direction: column; gap: 20px; }
@media (max-width: 1100px) {
  .ability-section { flex-direction: column; }
  .side-info { width: 100%; }
  .stat-cards { flex-wrap: wrap; }
  .overview-content { flex-direction: column; align-items: flex-start; }
}
.ability-card, .plan-card {
  background: linear-gradient(180deg, #ffffff 0%, #fafcff 100%) !important;
  border: 1px solid rgba(26, 41, 128, 0.1) !important;
  border-radius: 20px !important;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08) !important;
  overflow: hidden;
}
.card-header { display: flex; align-items: center; gap: 8px; color: #1a2980; padding-bottom: 4px; border-bottom: 1px solid rgba(26, 41, 128, 0.08); margin-bottom: 8px; }
.card-header h3 { margin: 0; font-size: 16px; font-weight: 700; color: #1a2980; letter-spacing: -0.02em; }
.ability-title { font-size: 14px; font-weight: 600; color: #334155; margin: 0 0 12px; padding-top: 16px; border-top: 1px solid #eef2ff; }
.ability-item:first-child .ability-title { border-top: none; padding-top: 0; }
.no-chart-data {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 28px 20px;
  text-align: center;
  color: #64748b;
  font-size: 14px;
  background: linear-gradient(135deg, #f8fafc 0%, #f0f9ff 100%);
  border-radius: 14px;
  border: 1px dashed #cbd5e1;
}
.no-chart-data .el-icon { color: #94a3b8; flex-shrink: 0; }

/* 人格特质 */
.personality-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 12px; margin-top: 8px; }
.trait-card {
  background: linear-gradient(135deg, #f0f4ff 0%, #e8f9f9 100%);
  border: 1px solid #d0e4ff;
  border-radius: 12px; padding: 14px;
}
.trait-header { display: flex; justify-content: space-between; margin-bottom: 8px; }
.trait-name { font-size: 13px; color: #1a2980; font-weight: 600; }
.trait-score { font-size: 14px; font-weight: 700; color: #26d0ce; }
.trait-desc { font-size: 11px; color: #888; margin: 6px 0 0; }

/* ====== 图谱证据卡片 ====== */
.graph-card {
  background: linear-gradient(135deg, rgba(26,41,128,0.04) 0%, rgba(38,208,206,0.04) 100%) !important;
  border: 1px solid rgba(26,41,128,0.12) !important;
  border-radius: 16px !important;
  box-shadow: 0 2px 12px rgba(26,41,128,0.06) !important;
}
.graph-metrics {
  display: grid;
  grid-template-columns: 180px 1fr;
  gap: 14px;
  align-items: center;
  margin-bottom: 10px;
}
.graph-gauge {
  width: 180px;
  height: 140px;
}
.graph-kpis {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}
.kpi {
  background: #fff;
  border: 1px solid #e8f0ff;
  border-radius: 12px;
  padding: 10px 12px;
}
.kpi-label {
  font-size: 12px;
  color: #667;
  margin-bottom: 6px;
}
.kpi-value {
  font-size: 14px;
  font-weight: 700;
  color: #1a2980;
}
.graph-section { margin-top: 12px; }
.resume-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.graph-title {
  font-size: 13px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 8px;
}
.tag-wall { display: flex; flex-wrap: wrap; gap: 8px; }
.tag-item { border-radius: 999px; }
.tag-weight { margin-left: 4px; opacity: 0.8; }

@media (max-width: 1100px) {
  .graph-metrics { grid-template-columns: 1fr; }
  .graph-gauge { width: 100%; height: 160px; }
}


/* 学习计划 */
.plan-list { display: flex; flex-direction: column; gap: 14px; }
.plan-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.plan-header h4 { margin: 0; font-size: 13px; color: #333; }
.progress-info { display: flex; justify-content: space-between; margin-bottom: 6px; }
.progress-percent { font-size: 13px; font-weight: 600; color: #1a2980; }

/* AI建议 */
.recommendation-section { display: flex; flex-direction: column; gap: 20px; }
.ai-card {
  background: linear-gradient(135deg, rgba(26,41,128,0.04) 0%, rgba(38,208,206,0.04) 100%) !important;
  border: 1px solid rgba(26,41,128,0.12) !important;
  border-radius: 16px !important;
}
.ai-content { display: flex; flex-direction: column; gap: 20px; }
.section-title { font-size: 14px; font-weight: 600; color: #1a2980; margin: 0 0 10px; }
.summary-text { font-size: 14px; color: #555; line-height: 1.7; margin: 0; }
.value-summary, .career-recommendation { padding: 16px; background: #f8faff; border-radius: 10px; }
.recommendation-list { display: flex; flex-direction: column; gap: 12px; }
.recommendation-item { display: flex; flex-direction: column; gap: 6px; }
.career-name { font-size: 14px; font-weight: 600; color: #1a2980; }
.match-info { display: flex; align-items: center; gap: 10px; }
.match-rate { font-size: 13px; color: #26d0ce; font-weight: 600; white-space: nowrap; }
.content-section { display: flex; flex-direction: column; gap: 24px; }

/* 无数据 */
.no-data-section {
  background: white; border: 1px dashed #d0dbff;
  border-radius: 20px; padding: 60px; text-align: center;
  box-shadow: 0 2px 12px rgba(26,41,128,0.06);
}
.no-data-icon { font-size: 64px; margin-bottom: 20px; color: #c0ccff; }
.no-data-section h3 { color: #1a2980; margin: 0 0 10px; font-size: 18px; }
.no-data-section p { color: #999; font-size: 14px; margin: 0 0 24px; }

/* 自适应学习路径 */
.career-selector {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
  padding: 12px;
  background: #f8faff;
  border-radius: 10px;
  border: 1px solid #e0eaff;
  flex-wrap: wrap;
}
.selector-left {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 80px;
}
.selector-label {
  font-size: 12px;
  color: #666;
  font-weight: 600;
}
.adaptive-card {
  background: white !important;
  border: 1px solid #e8f0ff !important;
  border-radius: 16px !important;
  margin-top: 16px;
}
.adaptive-loading { padding: 8px 0; }
.rl-reward-bar {
  background: linear-gradient(135deg, rgba(26,41,128,0.04) 0%, rgba(38,208,206,0.04) 100%);
  border: 1px solid #d0e4ff;
  border-radius: 10px;
  padding: 12px 16px;
  margin-bottom: 16px;
}
.rl-header { display: flex; justify-content: space-between; margin-bottom: 8px; }
.rl-label { font-size: 13px; color: #555; font-weight: 600; }
.rl-score { font-size: 15px; color: #1a2980; font-weight: 700; }
.rl-algo { font-size: 11px; color: #aaa; margin-top: 6px; display: block; }
.adaptive-path-list { display: flex; flex-direction: column; gap: 10px; }
.path-node {
  padding: 12px 14px;
  border-radius: 10px;
  border: 1px solid #e8f0ff;
  background: #f8faff;
  transition: all 0.2s;
}
.path-node:hover { border-color: #1a2980; box-shadow: 0 2px 8px rgba(26,41,128,0.08); }
.weak-node {
  border-color: rgba(245,108,108,0.3);
  background: rgba(245,108,108,0.04);
}
.node-header {
  display: flex; align-items: center; gap: 8px; margin-bottom: 6px;
}
.node-index {
  width: 22px; height: 22px; border-radius: 50%;
  background: linear-gradient(135deg, #1a2980, #26d0ce);
  color: #fff; font-size: 11px; font-weight: 700;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.node-skill { font-size: 14px; font-weight: 600; color: #1a2980; flex: 1; }
.node-desc { font-size: 12px; color: #888; margin: 4px 0 8px; line-height: 1.5; }
.node-resources { display: flex; flex-wrap: wrap; align-items: center; gap: 4px; }
.res-label { font-size: 12px; color: #999; }
.node-no-res { font-size: 12px; color: #ccc; font-style: italic; }
.adaptive-empty {
  text-align: center; padding: 24px 16px;
  color: #999; font-size: 13px; line-height: 1.8;
}
:deep(.el-card) { background: white !important; }
:deep(.el-card__header) { border-bottom: 1px solid #f0f4ff !important; padding: 16px 20px; }
:deep(.el-progress-bar__outer) { background: #f0f4ff !important; }
:deep(.el-tag) { border-radius: 20px; font-size: 11px; }
:deep(.el-avatar) { border: 2px solid #d0e4ff; }

@media (max-width: 1024px) {
  .ability-section, .recommendation-section { grid-template-columns: 1fr; }
}
@media (max-width: 768px) {
  .overview-content { flex-direction: column; align-items: flex-start; }
  .stat-cards { flex-wrap: wrap; }
  .portrait-main { padding: 16px; }
  .echarts-container { height: 220px; }
}

/* 头部样式 */
.portrait-header {
  background: white;
  box-shadow: 0 2px 20px rgba(26, 41, 128, 0.08);
  position: sticky;
  top: 0;
  z-index: 1000;
  padding: 0;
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

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.back-btn {
  width: 40px;
  height: 40px;
  padding: 0;
  border: none;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white !important;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.15);
}

.back-btn:hover {
  transform: translateX(-2px) scale(1.05);
  box-shadow: 0 6px 20px rgba(26, 41, 128, 0.25);
}

.logo-section {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-left: 8px;
  border-left: 1px solid rgba(26, 41, 128, 0.1);
}

.logo-icon {
  color: #1a2980;
  font-size: 28px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.logo-text-group {
  display: flex;
  flex-direction: column;
}

.logo-text {
  margin: 0;
  font-size: 20px;
  font-weight: 800;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  letter-spacing: -0.5px;
}

.logo-subtitle {
  margin: 2px 0 0 0;
  font-size: 12px;
  color: rgba(26, 41, 128, 0.6);
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(26, 41, 128, 0.05);
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.user-info:hover {
  background: rgba(26, 41, 128, 0.1);
  border-color: rgba(26, 41, 128, 0.2);
}

.username {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

/* 主内容区域 */
.portrait-main {
  max-width: 1400px;
  margin: 0 auto;
  padding: 24px;
}

.loading-section,
.error-section,
.empty-section {
  background: white;
  border-radius: 16px;
  padding: 40px;
  margin: 20px 0;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

/* 概览卡片 */
.overview-section {
  margin-bottom: 24px;
}

.overview-card {
  border-radius: 16px;
  border: none;
}

.overview-content {
  padding: 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 40px;
}

.avatar-info {
  display: flex;
  align-items: center;
  gap: 24px;
}

.avatar-wrapper {
  position: relative;
}

.avatar-status {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 24px;
  height: 24px;
  background: #67c23a;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 2px solid white;
}

.avatar-status .el-icon {
  color: white;
  font-size: 12px;
}

.basic-info {
  flex: 1;
}

.basic-info h2 {
  margin: 0 0 12px 0;
  font-size: 28px;
  font-weight: 700;
  color: #1a2980;
}

.info-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 16px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: #666;
}

.meta-item .el-icon {
  color: #1a2980;
}

.user-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.user-tags .el-tag {
  border-radius: 12px;
  padding: 4px 12px;
}

.user-tags .el-tag .el-icon {
  margin-right: 4px;
}

.stat-cards {
  display: flex;
  gap: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  background: rgba(26, 41, 128, 0.05);
  border-radius: 12px;
  min-width: 160px;
}

.stat-icon {
  width: 48px;
  height: 48px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-icon .el-icon {
  color: white;
  font-size: 24px;
}

.stat-content {
  flex: 1;
}

.stat-number {
  font-size: 24px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

/* 能力分析区域 */
.ability-section {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 24px;
  margin-bottom: 24px;
}

/* 通用卡片样式 */
:deep(.el-card) {
  border-radius: 16px !important;
  border: none !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid rgba(26, 41, 128, 0.1) !important;
  padding: 20px 24px !important;
  background: white !important;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-header .el-icon {
  color: #1a2980;
}

:deep(.el-card__body) {
  padding: 24px !important;
}

/* 能力卡片 */
.ability-item {
  margin-bottom: 24px;
}

.ability-item:last-child {
  margin-bottom: 0;
}

.ability-title {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
  margin: 0 0 16px 0;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.personality-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.trait-card {
  padding: 16px;
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
  transition: all 0.3s;
}

.trait-card:hover {
  border-color: #1a2980;
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.1);
}

.trait-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.trait-name {
  font-size: 14px;
  color: #333;
}

.trait-score {
  font-size: 14px;
  font-weight: 700;
  color: #1a2980;
}

.trait-desc {
  margin: 8px 0 0 0;
  font-size: 12px;
  color: #666;
  line-height: 1.4;
}

.skill-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.skill-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.skill-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.skill-name {
  font-size: 14px;
  color: #333;
}

.skill-score {
  font-size: 14px;
  font-weight: 700;
  color: #1a2980;
}

.interest-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

/* 侧边栏卡片 */
.side-info {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.assessment-list,
.plan-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.assessment-item,
.plan-item {
  padding: 16px;
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.assessment-header,
.plan-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.assessment-type {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
  color: #1a2980;
}

.assessment-details {
  display: grid;
  grid-template-columns: 1fr;
  gap: 8px;
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #666;
}

.plan-header h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

.plan-progress {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.progress-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #666;
}

.progress-percent {
  font-weight: 600;
  color: #1a2980;
}

/* AI建议与职业推荐 */
.recommendation-section {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 24px;
}

.ai-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
  margin: 0 0 12px 0;
}

.summary-text {
  font-size: 14px;
  line-height: 1.6;
  color: #333;
  margin: 0;
}

.recommendation-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.recommendation-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.career-name {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

.match-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.match-rate {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
  min-width: 45px;
}

.interpretation-content p {
  font-size: 14px;
  line-height: 1.6;
  color: #333;
  margin: 0;
}

/* 职业信息卡片 */
.career-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.career-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.career-header h4 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #1a2980;
}

.career-details {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.detail-label {
  color: #666;
  min-width: 60px;
}

.detail-value {
  color: #333;
  font-weight: 500;
}

.detail-value.salary {
  color: #67c23a;
  font-weight: 600;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .ability-section,
  .recommendation-section {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .overview-content {
    flex-direction: column;
    gap: 24px;
  }
  
  .avatar-info {
    flex-direction: column;
    text-align: center;
    gap: 16px;
  }
  
  .info-meta {
    justify-content: center;
  }
  
  .stat-cards {
    flex-wrap: wrap;
    justify-content: center;
  }
  
  .stat-card {
    min-width: 140px;
  }
  
  .personality-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .header-content {
    padding: 0 12px;
  }
  
  .logo-text-group {
    display: none;
  }
  
  .logo-section {
    border-left: none;
    padding-left: 0;
  }
  
  .stat-card {
    min-width: 120px;
    padding: 16px;
  }
}

/* 图谱证据增强展示 */
.graph-topline {
  display: grid;
  grid-template-columns: 160px 1fr;
  gap: 16px;
  align-items: center;
  margin-bottom: 16px;
}

.graph-summary {
  display: grid;
  gap: 10px;
  margin-bottom: 16px;
}

.summary-item {
  padding: 12px 14px;
  background: linear-gradient(135deg, #f8fbff 0%, #eef6ff 100%);
  border-radius: 12px;
  border: 1px solid rgba(64, 158, 255, 0.12);
}

.summary-title {
  font-size: 13px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 6px;
}

.summary-item p {
  margin: 0;
  color: #475569;
  line-height: 1.7;
  font-size: 13px;
}

.evidence-cards {
  display: grid;
  gap: 10px;
}

.evidence-card {
  padding: 12px;
  border-radius: 12px;
  background: #f8fbff;
  border: 1px solid rgba(64, 158, 255, 0.12);
}

.evidence-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.evidence-name {
  color: #1a2980;
  font-size: 13px;
  font-weight: 700;
}

.evidence-path {
  font-size: 12px;
  color: #409eff;
  font-family: Consolas, monospace;
  margin-bottom: 6px;
  word-break: break-all;
}

.evidence-detail {
  font-size: 12px;
  color: #64748b;
  line-height: 1.6;
}

.path-list {
  display: grid;
  gap: 8px;
}

.path-item {
  padding: 12px;
  border-radius: 12px;
  background: #f8fafc;
  border-left: 4px solid #26d0ce;
}

.path-item-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
}

.path-item-main {
  min-width: 0;
}

.path-job {
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 4px;
}

.path-meta {
  font-size: 12px;
  color: #64748b;
}

.kpi.major {
  margin-bottom: 8px;
}

@media (max-width: 1200px) {
  .graph-topline {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .graph-summary,
  .evidence-cards,
  .path-list {
    gap: 8px;
  }
}

.user-graph-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

@media (max-width: 768px) {
  .user-graph-grid {
    grid-template-columns: 1fr;
  }
}
</style>