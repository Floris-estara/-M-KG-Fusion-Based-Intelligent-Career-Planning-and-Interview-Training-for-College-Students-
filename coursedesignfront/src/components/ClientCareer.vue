<template>
  <div class="resource-page">
    <!-- 顶部导航栏 -->
    <header class="resource-header">
      <div class="header-content">
        <div class="logo-section">
          <el-icon size="28" color="#1a2980">
            <FolderOpened />
          </el-icon>
          <div>
            <h1 class="logo-text">CogMirror</h1>
            <p class="logo-subtitle">职业技能资源库</p>
          </div>
        </div>

        <div class="user-actions">
          <el-button link @click="goBack" class="back-btn">
            <el-icon><ArrowLeft /></el-icon>
            返回
          </el-button>
          
          <el-dropdown>
            <span class="user-dropdown">
              <el-avatar :size="40" :src="userAvatar" />
              <div class="user-info">
                <span class="username">{{ username }}</span>
                <span class="user-role">资源查看</span>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="refreshData">
                  <el-icon><Refresh /></el-icon>
                  刷新数据
                </el-dropdown-item>
                <el-dropdown-item @click="exportData">
                  <el-icon><Download /></el-icon>
                  导出数据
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
    <main class="resource-main" v-loading="loading">
      <!-- 页面标题与统计 -->
      <section class="page-header">
        <div class="header-content">
          <div class="title-section">
            <h1 class="page-title">职业技能资源库</h1>
            <p class="page-subtitle">
              探索不同职业所需的核心技能，找到最适合你的学习路径
            </p>
          </div>
          
          <div class="header-stats">
            <div class="stat-card">
              <div class="stat-value">{{ totalCount }}</div>
              <div class="stat-label">总资源数</div>
            </div>
            <div class="stat-card">
              <div class="stat-value">{{ uniqueCareers }}</div>
              <div class="stat-label">职业类型</div>
            </div>
            <div class="stat-card">
              <div class="stat-value">{{ uniqueSkills }}</div>
              <div class="stat-label">技能数量</div>
            </div>
          </div>
        </div>
      </section>

      <!-- 筛选控制区域 -->
      <section class="filter-section">
        <el-card shadow="hover">
          <div class="filter-content">
            <div class="filter-group">
              <div class="filter-item">
                <span class="filter-label">职业筛选:</span>
                <el-select 
                  v-model="selectedCareer" 
                  placeholder="选择职业" 
                  size="small" 
                  clearable
                  @change="filterResources"
                >
                  <el-option 
                    v-for="career in careerOptions" 
                    :key="career.id"
                    :label="career.name"
                    :value="career.id"
                  />
                </el-select>
              </div>
              
              <div class="filter-item">
                <span class="filter-label">技能类型:</span>
                <el-select 
                  v-model="selectedSkillType" 
                  placeholder="技能类型" 
                  size="small" 
                  clearable
                  @change="filterResources"
                >
                  <el-option label="全部" value="" />
                  <el-option label="硬技能" value="0" />
                  <el-option label="软技能" value="1" />
                </el-select>
              </div>
              
              <div class="filter-item">
                <span class="filter-label">重要性:</span>
                <el-select 
                  v-model="selectedImportance" 
                  placeholder="重要性" 
                  size="small" 
                  clearable
                  @change="filterResources"
                >
                  <el-option label="全部" value="" />
                  <el-option label="核心(高)" value="3" />
                  <el-option label="重要(中)" value="2" />
                  <el-option label="基础(低)" value="1" />
                </el-select>
              </div>
            </div>
            
            <div class="search-group">
              <el-input 
                v-model="searchKeyword" 
                placeholder="搜索技能或职业..." 
                size="small" 
                class="search-input"
                @input="filterResources"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
              </el-input>
              
              <el-button 
                type="primary" 
                size="small" 
                @click="resetFilters"
                class="reset-btn"
              >
                <el-icon><Refresh /></el-icon>
                重置筛选
              </el-button>
            </div>
          </div>
        </el-card>
      </section>

      <!-- 资源展示区域 -->
      <section class="resource-section">
        <div class="section-header">
          <h2><el-icon><DataAnalysis /></el-icon> 技能资源列表</h2>
          <div class="pagination-info">
            <span>显示 {{ currentStartRow }} - {{ currentEndRow }} 个职业，共 {{ totalCount }} 个职业</span>
          </div>
        </div>

        <!-- 资源卡片网格 -->
        <div class="resource-grid" v-if="pagedCareerLibraryCards.length > 0">
          <div 
            v-for="item in pagedCareerLibraryCards" 
            :key="item.career_name"
            class="resource-card"
            :class="{
              'high-importance': item.maxImportance >= 3,
              'medium-importance': item.maxImportance === 2,
              'low-importance': item.maxImportance <= 1
            }"
          >
            <!-- 卡片头部 -->
            <div class="card-header">
              <div class="career-tags">
                <el-tag 
                  :type="getCareerTagType(item.industry)" 
                  size="small" 
                  effect="dark"
                  class="industry-tag"
                >
                  <el-icon><OfficeBuilding /></el-icon>
                  {{ item.industry || '未分类' }}
                </el-tag>
                
                <el-tag 
                  :type="getSkillTypeTagType(item.primarySkillType)" 
                  size="small"
                  class="skill-type-tag"
                >
                  {{ getSkillTypeText(item.primarySkillType) }}
                </el-tag>
              </div>
              
              <div class="importance-badge" :class="`importance-${item.maxImportance || 1}`">
                <el-icon><Flag /></el-icon>
                <span>{{ getImportanceText(item.maxImportance) }}</span>
              </div>
            </div>

            <!-- 职业信息 -->
            <div class="career-info">
              <h3 class="career-title">
                <el-icon><Briefcase /></el-icon>
                {{ item.career_name || '未知职业' }}
              </h3>
              
              <div class="career-meta">
                <div class="meta-item">
                  <el-icon><Money /></el-icon>
                  <span>{{ item.salary_range || '薪资面议' }}</span>
                </div>
                <div class="meta-item">
                  <el-icon><TrendCharts /></el-icon>
                  <span>{{ item.demand_trend || '需求稳定' }}</span>
                </div>
              </div>
              
              <p class="career-description">
                {{ item.description || '暂无职业描述' }}
              </p>
            </div>

            <!-- 技能信息 -->
            <div class="skill-info">
              <div class="skill-header">
                <h4>
                  <el-icon><Cpu /></el-icon>
                  技能要求（合并视图）
                </h4>
                <el-tag :type="getCategoryTagType(item.primaryCategory)" size="small">
                  {{ item.primaryCategory || '未分类' }}
                </el-tag>
              </div>
              
              <div class="skill-content">
                <div class="skill-main">
                  <div class="career-link-row">
                    <el-tag v-if="item.userRelation.quickMatch" type="success" effect="dark" size="small">初测命中</el-tag>
                    <el-tag v-if="item.userRelation.favorite" type="warning" size="small">已收藏</el-tag>
                    <el-tag v-if="item.userRelation.matchScore != null" type="info" size="small">
                      匹配 {{ item.userRelation.matchScore }}%
                    </el-tag>
                  </div>
                  <div class="skill-chip-list">
                    <el-tag
                      v-for="(s, si) in item.skills.slice(0, 8)"
                      :key="`${item.career_name}-s-${si}`"
                      size="small"
                      effect="plain"
                      :type="s.importance >= 3 ? 'danger' : (s.importance === 2 ? 'warning' : 'info')"
                    >
                      {{ s.skillName }} · {{ getImportanceText(s.importance) }} · {{ s.requiredProficiency || '未指定' }}
                    </el-tag>
                  </div>
                </div>
              </div>
            </div>

            <!-- 技能匹配度 -->
            <div class="skill-match">
              <div class="match-header">
                <span>职业库关联</span>
                <span class="match-score">技能条目: {{ item.skills.length }}</span>
              </div>
              <el-progress 
                :percentage="Math.min(100, item.skills.length * 12)" 
                :stroke-width="10"
                :color="getImportanceColor(item.maxImportance)"
                :show-text="false"
              />
            </div>

            <!-- 操作按钮 -->
            <div class="action-buttons">
              <el-button type="primary" size="small" @click="viewCareerDetail(item)" class="detail-btn">
                <el-icon><Document /></el-icon>
                查看详情
              </el-button>
              
              <el-button type="default" size="small" @click="gotoCareerPortrait(item.career_name)">
                <el-icon><DataAnalysis /></el-icon>
                职业画像
              </el-button>
              
              <el-button type="default" size="small" @click="addToLearningPlan(item.sampleResource || item)">
                <el-icon><Plus /></el-icon>
                加入学习计划
              </el-button>

              <el-button link size="small" @click="shareResource(item)" class="share-btn">
                <el-icon><Share /></el-icon>
              </el-button>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-else class="empty-state">
          <el-empty description="暂无技能资源数据">
            <template #image>
              <el-icon size="60"><Search /></el-icon>
            </template>
            <el-button type="primary" @click="resetFilters">重置筛选</el-button>
          </el-empty>
        </div>

        <!-- 分页控件 -->
        <div class="pagination-section" v-if="userinfo && userinfo.total > 0">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[4, 8, 12, 20]"
            :total="userinfo.total"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            background
          />
        </div>
      </section>

      <!-- 统计分析 -->
      <section class="analysis-section">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <h3><el-icon><PieChart /></el-icon> 资源统计分析</h3>
            </div>
          </template>
          
          <div class="analysis-content">
            <div class="analysis-grid">
              <div class="analysis-item">
                <div class="analysis-header">
                  <h4>技能类型分布</h4>
                  <span class="analysis-value">{{ skillTypeDistribution.hardSkills }}硬 / {{ skillTypeDistribution.softSkills }}软</span>
                </div>
                <el-progress 
                  :percentage="skillTypeDistribution.hardSkillPercent" 
                  :stroke-width="12"
                  color="#1a2980"
                  :show-text="false"
                />
              </div>
              
              <div class="analysis-item">
                <div class="analysis-header">
                  <h4>重要性分布</h4>
                  <span class="analysis-value">
                    核心: {{ importanceDistribution.high }}, 重要: {{ importanceDistribution.medium }}, 基础: {{ importanceDistribution.low }}
                  </span>
                </div>
                <div class="importance-bars">
                  <div 
                    v-for="(count, level) in importanceDistribution" 
                    :key="level"
                    class="importance-bar"
                    :class="`level-${level}`"
                    :style="{ width: `${(count / totalCount) * 100}%` }"
                  />
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </section>
    </main>

    <!-- 底部信息 -->
    <footer class="resource-footer">
      <div class="footer-content">
        <p>© {{ currentYear }} CogMirror AI - 职业技能资源库</p>
        <div class="footer-links">
          <a href="#" @click.prevent="gotoHelp">
            <el-icon><QuestionFilled /></el-icon>
            使用帮助
          </a>
          <a href="#" @click.prevent="exportData">
            <el-icon><Download /></el-icon>
            导出数据
          </a>
          <a href="#" @click.prevent="contactAdvisor">
            <el-icon><Message /></el-icon>
            咨询顾问
          </a>
        </div>
      </div>
    </footer>

    <!-- 资源详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="selectedResource ? `${selectedResource.career_name} - ${selectedResource.skill?.skill_name}` : '资源详情'"
      width="1120px"
      top="4vh"
      :close-on-click-modal="false"
    >
      <div v-if="selectedResource" class="resource-detail-dialog">
        <div class="detail-grid">
          <!-- 左侧：职业信息 -->
          <div class="detail-section career-section">
            <h4><el-icon><Briefcase /></el-icon> 职业信息</h4>
            <div class="detail-content">
              <div class="detail-item">
                <span class="label">职业名称:</span>
                <span class="value">{{ selectedResource.career_name }}</span>
              </div>
              <div class="detail-item">
                <span class="label">所属行业:</span>
                <el-tag :type="getCareerTagType(selectedResource.industry)" size="small">
                  {{ selectedResource.industry }}
                </el-tag>
              </div>
              <div class="detail-item">
                <span class="label">薪资范围:</span>
                <span class="value highlight">{{ selectedResource.salary_range }}</span>
              </div>
              <div class="detail-item">
                <span class="label">需求趋势:</span>
                <span class="value">{{ selectedResource.demand_trend }}</span>
              </div>
              <div class="detail-item full-width">
                <span class="label">职业描述:</span>
                <p class="value description">{{ selectedResource.description }}</p>
              </div>
            </div>
          </div>

          <!-- 右侧：技能信息 -->
          <div class="detail-section skill-section">
            <h4><el-icon><Cpu /></el-icon> 技能信息</h4>
            <div class="detail-content">
              <div class="detail-item">
                <span class="label">技能名称:</span>
                <span class="value">{{ selectedResource.skill?.skill_name }}</span>
              </div>
              <div class="detail-item">
                <span class="label">技能类型:</span>
                <el-tag :type="getSkillTypeTagType(selectedResource.skill?.skill_type)" size="small">
                  {{ getSkillTypeText(selectedResource.skill?.skill_type) }}
                </el-tag>
              </div>
              <div class="detail-item">
                <span class="label">技能分类:</span>
                <span class="value">{{ selectedResource.skill?.category }}</span>
              </div>
              <div class="detail-item">
                <span class="label">重要性等级:</span>
                <el-tag :type="getImportanceTagType(selectedResource.careerSkill?.importance)" size="small" effect="dark">
                  等级{{ selectedResource.careerSkill?.importance }} - {{ getImportanceText(selectedResource.careerSkill?.importance) }}
                </el-tag>
              </div>
              <div class="detail-item">
                <span class="label">要求熟练度:</span>
                <span class="value highlight">{{ selectedResource.careerSkill?.required_proficiency }}</span>
              </div>
              <div class="detail-item full-width">
                <span class="label">技能描述:</span>
                <p class="value description">{{ selectedResource.skill?.description }}</p>
              </div>
            </div>
          </div>
        </div>

        <!-- 熟练度要求 -->
        <div class="proficiency-section">
          <h4><el-icon><StarFilled /></el-icon> 熟练度要求</h4>
          <div class="proficiency-chart">
            <div class="proficiency-labels">
              <span>入门</span>
              <span>中级</span>
              <span>高级</span>
              <span>专家</span>
            </div>
            <div class="proficiency-track">
              <div 
                class="proficiency-indicator"
                :style="{ left: getProficiencyPosition(selectedResource.careerSkill?.required_proficiency) }"
              >
                <div class="indicator-dot"></div>
                <div class="indicator-label">
                  要求: {{ selectedResource.careerSkill?.required_proficiency }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="proficiency-section career-path-section">
          <h4>
            <el-icon><Briefcase /></el-icon> 图谱岗位与职业发展路径
            <el-button
              link
              type="primary"
              size="small"
              @click="gotoCareerPortrait(selectedResource?.career_name)"
            >
              职业画像页
            </el-button>
          </h4>
          <p class="path-intro">
            以下岗位来自 Neo4j 中「职业 → 岗位」对齐关系；点击卡片可查看完整 JD 画像（技能、证书、实习标签等）。晋升 / 换岗边含可解释说明与目标方向样例岗位。
          </p>
          <el-alert
            v-if="careerPathInfo.mappingHint"
            :type="careerPathInfo.mappingStatus === 'ok' ? 'success' : 'warning'"
            :closable="false"
            show-icon
            :title="careerPathInfo.mappingHint"
            style="margin-bottom: 12px;"
          />
          <el-skeleton v-if="careerPathLoading" :rows="6" animated />
          <template v-else>
            <div class="detail-item full-width">
              <span class="label">关联岗位:</span>
              <div class="value description job-card-list">
                <div v-if="careerPathInfo.jobs.length" class="job-cards">
                  <div
                    v-for="(j, ji) in careerPathInfo.jobs"
                    :key="`job-${j.jobCode || ji}`"
                    class="job-preview-card"
                    role="button"
                    tabindex="0"
                    @click="openJobDetail(j)"
                    @keydown.enter="openJobDetail(j)"
                  >
                    <div class="job-preview-head">
                      <span class="job-preview-title">{{ j.jobName }}</span>
                      <el-tag size="small" type="info" effect="plain">匹配 {{ Math.round(Number(j.score || 0)) }}</el-tag>
                    </div>
                    <div class="job-preview-meta">
                      {{ j.company || '公司未填' }}<template v-if="j.city"> · {{ j.city }}</template>
                    </div>
                    <div class="job-preview-salary-row">
                      <span class="job-salary">{{ j.salary || '薪资见详情' }}</span>
                      <el-button type="primary" link size="small" @click.stop="openJobDetail(j)">
                        查看详情 <el-icon><ArrowRight /></el-icon>
                      </el-button>
                    </div>
                    <el-progress
                      :percentage="Math.max(0, Math.min(100, Number(j.score || 0)))"
                      :show-text="false"
                      :stroke-width="5"
                      class="job-preview-progress"
                    />
                    <p v-if="j.descriptionPreview" class="job-preview-desc">{{ j.descriptionPreview }}{{ String(j.description || '').length > 160 ? '…' : '' }}</p>
                    <div v-if="j.certificates?.length" class="job-preview-tags">
                      <el-tag
                        v-for="(c, ci) in j.certificates.slice(0, 4)"
                        :key="`pc-${ji}-${ci}`"
                        size="small"
                        type="warning"
                        effect="plain"
                      >{{ c }}</el-tag>
                    </div>
                    <div v-if="j.internshipProfiles?.length" class="job-preview-tags">
                      <el-tag
                        v-for="(p, pi) in j.internshipProfiles.slice(0, 3)"
                        :key="`pip-${ji}-${pi}`"
                        size="small"
                        type="success"
                        effect="plain"
                      >{{ p }}</el-tag>
                    </div>
                  </div>
                </div>
                <span v-else>暂无岗位映射（{{ careerPathInfo.mappingStatus || 'unknown' }}）</span>
              </div>
            </div>

            <div class="detail-item full-width path-block">
              <div class="path-block-header">
                <el-icon class="path-icon promotion"><Top /></el-icon>
                <span class="label inline">垂直晋升路径</span>
                <el-tag size="small" type="success" effect="plain">NEXT_ROLE</el-tag>
              </div>
              <div v-if="careerPathInfo.progression.length" class="path-timeline-wrap">
                <el-timeline>
                  <el-timeline-item
                    type="primary"
                    hollow
                    :timestamp="careerPathInfo.careerName || selectedResource?.career_name || '当前职业'"
                    placement="top"
                  >
                    <div class="timeline-node-title">当前职业（图谱节点）</div>
                    <p class="timeline-hint">以下为知识图谱中标注的垂直下一阶方向，权重越高表示模型中越常作为晋升去向。</p>
                  </el-timeline-item>
                  <el-timeline-item
                    v-for="(p, pi) in careerPathInfo.progression"
                    :key="'pr-' + pi"
                    type="success"
                    :timestamp="p.career"
                  >
                    <div class="path-target-head">
                      <span class="path-target-name">{{ p.career }}</span>
                      <el-tag size="small" type="success">权重 {{ p.weight }}</el-tag>
                      <el-tag size="small" effect="plain">{{ p.reason }}</el-tag>
                    </div>
                    <p class="path-explain">{{ p.explain }}</p>
                    <div v-if="p.sampleJobs?.length" class="sample-jobs">
                      <span class="sample-label">该方向样例 JD：</span>
                      <el-button
                        v-for="(sj, si) in p.sampleJobs"
                        :key="'sjp-' + pi + '-' + si"
                        link
                        type="primary"
                        size="small"
                        @click="openJobDetail(sj)"
                      >
                        {{ sj.jobName }}<template v-if="sj.city">（{{ sj.city }}）</template>
                      </el-button>
                    </div>
                  </el-timeline-item>
                </el-timeline>
              </div>
              <p v-else class="path-empty">暂无晋升路径数据</p>
            </div>

            <div class="detail-item full-width path-block switch-block">
              <div class="path-block-header">
                <el-icon class="path-icon switch"><Right /></el-icon>
                <span class="label inline">换岗 / 迁移路径</span>
                <el-tag size="small" type="warning" effect="plain">CAN_SWITCH_TO</el-tag>
              </div>
              <p class="switch-intro">横向迁移侧重「技能重叠、任务情境相近」；适合作为中期转型选项，建议结合样例 JD 对照补齐差距。</p>
              <div v-if="careerPathInfo.switching.length" class="switch-cards">
                <el-card
                  v-for="(s, si) in careerPathInfo.switching"
                  :key="'sw-' + si"
                  shadow="hover"
                  class="switch-card"
                >
                  <template #header>
                    <div class="switch-card-head">
                      <span>{{ careerPathInfo.careerName || selectedResource?.career_name }}</span>
                      <el-icon><ArrowRight /></el-icon>
                      <strong>{{ s.career }}</strong>
                      <el-tag size="small" type="warning" class="switch-weight">权重 {{ s.weight }}</el-tag>
                    </div>
                  </template>
                  <p class="path-explain">{{ s.explain }}</p>
                  <div class="switch-reason-row">
                    <span class="mono-label">图谱 reason</span>
                    <code>{{ s.reason }}</code>
                  </div>
                  <div v-if="s.sampleJobs?.length" class="sample-jobs">
                    <span class="sample-label">样例岗位：</span>
                    <el-button
                      v-for="(sj, sjix) in s.sampleJobs"
                      :key="'swj-' + si + '-' + sjix"
                      link
                      type="primary"
                      size="small"
                      @click="openJobDetail(sj)"
                    >
                      {{ sj.jobName }}
                    </el-button>
                  </div>
                </el-card>
              </div>
              <p v-else class="path-empty">暂无换岗路径数据</p>
            </div>
          </template>
        </div>
      </div>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="detailDialogVisible = false">关闭</el-button>
          <el-button type="primary" @click="addToLearningPlan(selectedResource)">
            加入学习计划
          </el-button>
        </span>
      </template>
    </el-dialog>

    <el-drawer
      v-model="jobDrawerVisible"
      :title="jobDetail?.jobName || '岗位详情'"
      direction="rtl"
      size="460px"
      destroy-on-close
      class="job-detail-drawer"
      @closed="closeJobDrawer"
    >
      <el-skeleton v-if="jobDetailLoading" :rows="10" animated />
      <div v-else-if="jobDetail" class="job-detail-drawer-body">
        <div class="job-detail-meta">
          <p class="job-detail-company">{{ jobDetail.company || '公司未标注' }}</p>
          <p class="job-detail-sub">{{ jobDetail.city }}<template v-if="jobDetail.jobCategory"> · {{ jobDetail.jobCategory }}</template><template v-if="jobDetail.industry"> · {{ jobDetail.industry }}</template></p>
          <div class="job-detail-chips">
            <el-tag v-if="jobDetail.salary" type="success" effect="plain">{{ jobDetail.salary }}</el-tag>
            <el-tag v-if="jobDetail.education" type="info" effect="plain">{{ jobDetail.education }}</el-tag>
            <el-tag v-if="jobDetail.experience" type="warning" effect="plain">{{ jobDetail.experience }}</el-tag>
            <el-tag v-if="jobDetail.jobCode" type="info" effect="plain" size="small">code {{ jobDetail.jobCode }}</el-tag>
          </div>
          <el-link
            v-if="jobDetail.sourceUrl"
            :href="jobDetail.sourceUrl"
            target="_blank"
            rel="noopener noreferrer"
            type="primary"
            class="job-source-link"
          >查看原始招聘页</el-link>
        </div>

        <section v-if="jobDetail.description" class="job-detail-section">
          <h5>岗位描述（JD）</h5>
          <div class="job-desc-text">{{ jobDetail.description }}</div>
        </section>

        <section v-if="jobDetail.skills?.length" class="job-detail-section">
          <h5>专业技能（SkillTag）</h5>
          <div class="tag-flow">
            <el-tag v-for="(s, i) in jobDetail.skills" :key="'sk-' + i" size="small" class="flow-tag">{{ s }}</el-tag>
          </div>
        </section>

        <section v-if="jobDetail.qualities?.length" class="job-detail-section">
          <h5>软素质 / 能力要求</h5>
          <div class="tag-flow">
            <el-tag v-for="(q, i) in jobDetail.qualities" :key="'q-' + i" size="small" type="success" effect="plain" class="flow-tag">{{ q }}</el-tag>
          </div>
        </section>

        <section v-if="jobDetail.certificates?.length" class="job-detail-section">
          <h5>证书 / 资格</h5>
          <div class="tag-flow">
            <el-tag v-for="(c, i) in jobDetail.certificates" :key="'ce-' + i" size="small" type="warning" effect="plain" class="flow-tag">{{ c }}</el-tag>
          </div>
        </section>

        <section v-if="jobDetail.internshipProfiles?.length" class="job-detail-section">
          <h5>实习 / 经验维度</h5>
          <div class="tag-flow">
            <el-tag v-for="(ip, i) in jobDetail.internshipProfiles" :key="'ip-' + i" size="small" type="danger" effect="plain" class="flow-tag">{{ ip }}</el-tag>
          </div>
        </section>
      </div>
      <div v-else class="job-detail-empty">暂无数据</div>
    </el-drawer>

  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'

// 导入图标
import {
  ArrowLeft, ArrowDown, Back, Refresh, Download, Search,
  StarFilled, Flag, OfficeBuilding, Briefcase, Money, TrendCharts,
  Cpu, Document, Plus, Share, DataAnalysis, PieChart,
  FolderOpened, QuestionFilled, Message, ArrowRight, Top, Right
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const CLIENT_CAREER_PREFETCH_KEY = 'clientCareerPrefetch'
const NODE_PORTRAIT_API = import.meta.env.VITE_NODE_API_URL || 'http://127.0.0.1:3000'

// 数据状态
const loading = ref(true)
const userinfo = ref(null)
const pageSize = ref(4)
const currentPage = ref(1)

// 筛选状态
const selectedCareer = ref('')
const selectedSkillType = ref('')
const selectedImportance = ref('')
const searchKeyword = ref('')
const userMatchMap = ref({})
const quickAssessmentCareer = ref('')
const favoriteCareerSet = ref(new Set())

// 对话框状态
const detailDialogVisible = ref(false)
const selectedResource = ref(null)
const careerPathLoading = ref(false)
const careerPathInfo = ref({
  careerName: '',
  jobs: [],
  progression: [],
  switching: [],
  mappingStatus: '',
  mappingHint: '',
  graphStats: null
})

const jobDrawerVisible = ref(false)
const jobDetailLoading = ref(false)
const jobDetail = ref(null)

// 计算属性
const currentYear = computed(() => new Date().getFullYear())

const totalCount = computed(() => {
  return groupedCareerCards.value.length || 0
})

const currentStartRow = computed(() => {
  if (!totalCount.value) return 0
  return (currentPage.value - 1) * pageSize.value + 1
})

const currentEndRow = computed(() => {
  if (!totalCount.value) return 0
  return Math.min(totalCount.value, currentPage.value * pageSize.value)
})

const uniqueCareers = computed(() => {
  if (!userinfo.value?.list) return 0
  const careers = new Set(userinfo.value.list.map(item => item.career_name))
  return careers.size
})

const uniqueSkills = computed(() => {
  if (!userinfo.value?.list) return 0
  const skills = new Set(userinfo.value.list.map(item => item.skill?.skill_name).filter(Boolean))
  return skills.size
})

const careerOptions = computed(() => {
  if (!userinfo.value?.list) return []
  const careers = userinfo.value.list.reduce((acc, item) => {
    if (item.career_name && !acc.some(c => c.id === item.career_name)) {
      acc.push({
        id: item.career_name,
        name: item.career_name
      })
    }
    return acc
  }, [])
  return careers
})

const filteredResources = computed(() => {
  if (!userinfo.value?.list) return []
  
  let filtered = userinfo.value.list
  
  // 职业筛选
  if (selectedCareer.value) {
    filtered = filtered.filter(item => String(item.career_name || '') === String(selectedCareer.value))
  }
  
  // 技能类型筛选
  if (selectedSkillType.value !== '') {
    filtered = filtered.filter(item => item.skill?.skill_type === selectedSkillType.value)
  }
  
  // 重要性筛选
  if (selectedImportance.value !== '') {
    filtered = filtered.filter(item => item.careerSkill?.importance === parseInt(selectedImportance.value))
  }
  
  // 关键词搜索
  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    filtered = filtered.filter(item => {
      const careerName = item.career_name?.toLowerCase() || ''
      const skillName = item.skill?.skill_name?.toLowerCase() || ''
      const skillDesc = item.skill?.description?.toLowerCase() || ''
      const careerDesc = item.description?.toLowerCase() || ''
      
      return (
        careerName.includes(keyword) ||
        skillName.includes(keyword) ||
        skillDesc.includes(keyword) ||
        careerDesc.includes(keyword)
      )
    })
  }
  
  return filtered
})

const groupedCareerCards = computed(() => {
  const groups = new Map()
  for (const row of filteredResources.value || []) {
    const name = String(row.career_name || '').trim()
    if (!name) continue
    if (!groups.has(name)) {
      groups.set(name, {
        id: row.id || row.career?.id || null,
        career_name: name,
        industry: row.industry || '',
        salary_range: row.salary_range || '',
        demand_trend: row.demand_trend || '',
        description: row.description || '',
        primarySkillType: row.skill?.skill_type || '',
        primaryCategory: row.skill?.category || '',
        maxImportance: Number(row.careerSkill?.importance || 1),
        skills: [],
        sampleResource: row
      })
    }
    const card = groups.get(name)
    card.maxImportance = Math.max(card.maxImportance, Number(row.careerSkill?.importance || 1))
    const skillName = String(row.skill?.skill_name || '').trim()
    if (skillName && !card.skills.some((s) => s.skillName === skillName)) {
      card.skills.push({
        id: row.skill?.id || null,
        skillName,
        importance: Number(row.careerSkill?.importance || 1),
        requiredProficiency: row.careerSkill?.required_proficiency || ''
      })
    }
  }
  return Array.from(groups.values())
    .map((card) => ({
      ...card,
      userRelation: {
        quickMatch: quickAssessmentCareer.value && card.career_name.includes(quickAssessmentCareer.value),
        favorite: favoriteCareerSet.value.has(card.career_name),
        matchScore: userMatchMap.value[card.career_name] ?? null
      }
    }))
    .sort((a, b) => {
      const am = a.userRelation.matchScore == null ? -1 : Number(a.userRelation.matchScore)
      const bm = b.userRelation.matchScore == null ? -1 : Number(b.userRelation.matchScore)
      if (bm !== am) return bm - am
      return b.maxImportance - a.maxImportance
    })
})

const pagedCareerLibraryCards = computed(() => {
  const start = Math.max(0, (currentPage.value - 1) * pageSize.value)
  const end = start + pageSize.value
  return groupedCareerCards.value.slice(start, end)
})

const skillTypeDistribution = computed(() => {
  if (!userinfo.value?.list) return { hardSkills: 0, softSkills: 0, hardSkillPercent: 0 }
  
  const hardSkills = userinfo.value.list.filter(item => item.skill?.skill_type === '0').length
  const softSkills = userinfo.value.list.filter(item => item.skill?.skill_type === '1').length
  const total = hardSkills + softSkills
  
  return {
    hardSkills,
    softSkills,
    hardSkillPercent: total > 0 ? Math.round((hardSkills / total) * 100) : 0
  }
})

const importanceDistribution = computed(() => {
  if (!userinfo.value?.list) return { high: 0, medium: 0, low: 0 }
  
  const distribution = { high: 0, medium: 0, low: 0 }
  
  userinfo.value.list.forEach(item => {
    const importance = item.careerSkill?.importance
    if (importance === 3) distribution.high++
    else if (importance === 2) distribution.medium++
    else if (importance === 1) distribution.low++
  })
  
  return distribution
})

// 常量
const proficiencyLevels = ['入门', '中级', '高级', '专家']
const username = ref(localStorage.getItem('username') || '用户')
const userAvatar = ref(localStorage.getItem('avatar') || 'https://picsum.photos/id/1005/40/40')

// 辅助方法
const getCareerTagType = (industry) => {
  const industryMap = {
    '互联网': 'primary',
    '科技': 'success',
    '金融': 'warning',
    '教育': 'info'
  }
  return industryMap[industry] || 'default'
}

const getSkillTypeTagType = (skillType) => {
  return skillType === '0' ? 'danger' : 'success'
}

const getSkillTypeText = (skillType) => {
  return skillType === '0' ? '硬技能' : skillType === '1' ? '软技能' : '未分类'
}

const getImportanceTagType = (importance) => {
  switch (importance) {
    case 3: return 'danger'
    case 2: return 'warning'
    case 1: return 'info'
    default: return 'default'
  }
}

const getImportanceText = (importance) => {
  switch (importance) {
    case 3: return '核心(高)'
    case 2: return '重要(中)'
    case 1: return '基础(低)'
    default: return '未指定'
  }
}

const getImportancePercentage = (importance) => {
  switch (importance) {
    case 3: return 100
    case 2: return 66
    case 1: return 33
    default: return 0
  }
}

const getImportanceColor = (importance) => {
  switch (importance) {
    case 3: return '#f56c6c'
    case 2: return '#e6a23c'
    case 1: return '#409eff'
    default: return '#909399'
  }
}

const getCategoryTagType = (category) => {
  const categoryMap = {
    '前端框架': 'primary',
    '前端技术': 'success',
    '后端语言': 'warning',
    '数据库': 'danger'
  }
  return categoryMap[category] || 'info'
}

const isProficiencyActive = (level, proficiency) => {
  if (!proficiency) return false
  const levels = proficiency.split('-')
  return levels.includes(level)
}

const isProficiencyRequired = (level, requiredProficiency) => {
  return requiredProficiency?.includes(level)
}

const getProficiencyPosition = (requiredProficiency) => {
  const positions = {
    '入门': '0%',
    '中级': '33%',
    '高级': '66%',
    '专家': '100%',
    '中级及以上': '33%',
    '高级及以上': '66%'
  }
  return positions[requiredProficiency] || '0%'
}

// 主要方法
const loadData = async () => {
  loading.value = true
  try {
    const res = await axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/carrerskillbypage',
      params: {
        pageNum: 1,
        pageSize: 2000
      }
    })
    if (res.data.code === 0) {
      const data = res.data.data || {}
      const list = Array.isArray(data.list) ? data.list : []
      userinfo.value = { ...data, list }
      ElMessage.success(`成功加载 ${userinfo.value.list?.length || 0} 条技能资源`)
    } else {
      ElMessage.error(res.data.msg || '数据加载失败')
    }
  } catch (err) {
    console.error('加载数据失败:', err)
    ElMessage.error('网络请求失败')
  } finally {
    loading.value = false
  }
}

const loadUserCareerRelations = async () => {
  const username = localStorage.getItem('username') || ''
  let quickType = ''
  try {
    const quick = JSON.parse(localStorage.getItem('quickAssessmentResult') || '{}')
    quickType = String(quick.careerType || quick.quickCareerType || '').trim()
  } catch {
    quickType = ''
  }
  quickAssessmentCareer.value = quickType
  try {
    const favRaw = JSON.parse(localStorage.getItem(`favorites_${username}`) || '[]')
    favoriteCareerSet.value = new Set((favRaw || []).map((x) => String(x.careerName || '').trim()).filter(Boolean))
  } catch {
    favoriteCareerSet.value = new Set()
  }
  if (!username) return
  try {
    const { data } = await axios.get('http://127.0.0.1:8080/getCareerMatchByUsername', { params: { username }, timeout: 12000 })
    const list = Array.isArray(data?.data) ? data.data : []
    const map = {}
    for (const item of list) {
      if (item.top1Job) map[String(item.top1Job).trim()] = Math.round(Number(item.matchScore || 0))
      if (item.top2Job && item.top2Score != null && item.top2Score !== '') map[String(item.top2Job).trim()] = Math.round(Number(item.top2Score || 0))
    }
    userMatchMap.value = map
  } catch {
    userMatchMap.value = {}
  }
}

function applyPrefetchFromSession() {
  const raw = sessionStorage.getItem(CLIENT_CAREER_PREFETCH_KEY)
  if (!raw) return false
  try {
    const p = JSON.parse(raw)
    const qId = route.query.careerId != null ? Number(route.query.careerId) : NaN
    if (Number.isNaN(qId) || p.careerId !== qId) return false
    sessionStorage.removeItem(CLIENT_CAREER_PREFETCH_KEY)
    const list = p.list || []
    userinfo.value = {
      list,
      total: list.length,
      pageNum: 1,
      pageSize: Math.max(list.length, pageSize.value),
      startRow: 1,
      endRow: list.length
    }
    selectedCareer.value = route.query.careerName ? String(route.query.careerName) : ''
    loading.value = false
    const label = route.query.careerName || list[0]?.career_name || ''
    ElMessage.success(label ? `已加载「${label}」关联技能` : '已加载关联技能')
    return true
  } catch {
    return false
  }
}

async function hydrateCareerFromQuery() {
  const qId = route.query.careerId != null ? Number(route.query.careerId) : NaN
  const qName = route.query.careerName ? String(route.query.careerName) : ''
  if (Number.isNaN(qId) || !qName) return
  try {
    const { data } = await axios.get('http://127.0.0.1:8080/careerlistbyname', { params: { name: qName } })
    if (data.code !== 0 || !Array.isArray(data.data) || !data.data.length) return
    const rowsForCareer = data.data.filter((r) => r.id === qId)
    const list = rowsForCareer.length ? rowsForCareer : data.data
    userinfo.value = {
      list,
      total: list.length,
      pageNum: 1,
      pageSize: Math.max(list.length, pageSize.value),
      startRow: 1,
      endRow: list.length
    }
    selectedCareer.value = qName
    ElMessage.success('已加载该职业关联技能')
  } catch (e) {
    console.warn(e)
  }
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
}

const handleCurrentChange = (page) => {
  currentPage.value = page
}

const filterResources = () => {
  // 筛选逻辑已在计算属性中实现
  currentPage.value = 1
  console.log('筛选条件:', selectedCareer.value, selectedSkillType.value, selectedImportance.value, searchKeyword.value)
}

const resetFilters = () => {
  selectedCareer.value = ''
  selectedSkillType.value = ''
  selectedImportance.value = ''
  searchKeyword.value = ''
}

const goBack = () => {
  router.back()
}

const refreshData = () => {
  loadData()
  ElMessage.info('正在刷新数据...')
}

const exportData = () => {
  ElMessage.success('正在导出数据...')
}

const viewCareerDetail = (item) => {
  selectedResource.value = item.sampleResource || item
  detailDialogVisible.value = true
  fetchCareerPathInfo(item?.career_name || item?.sampleResource?.career_name)
}

const fetchCareerPathInfo = async (careerName) => {
  const name = String(careerName || '').trim()
  if (!name) {
    careerPathInfo.value = { careerName: '', jobs: [], progression: [], switching: [], mappingStatus: '', mappingHint: '', graphStats: null }
    return
  }
  careerPathLoading.value = true
  try {
    const { data } = await axios.get(`${NODE_PORTRAIT_API}/api/career/path-info`, {
      params: { careerName: name, jobLimit: 12 },
      timeout: 20000
    })
    if (data.code !== 0) throw new Error(data.msg || '加载路径失败')
    careerPathInfo.value = {
      careerName: data.data?.careerName || name,
      jobs: data.data?.jobs || [],
      progression: data.data?.progression || [],
      switching: data.data?.switching || [],
      mappingStatus: data.data?.mappingStatus || '',
      mappingHint: data.data?.mappingHint || '',
      graphStats: data.data?.graphStats || null
    }
  } catch (e) {
    careerPathInfo.value = { careerName: '', jobs: [], progression: [], switching: [], mappingStatus: '', mappingHint: '', graphStats: null }
    ElMessage.warning(e.message || '职业路径加载失败')
  } finally {
    careerPathLoading.value = false
  }
}

async function openJobDetail(job) {
  const code = String(job?.jobCode || '').trim()
  if (!code) {
    ElMessage.warning('该岗位缺少编码，无法拉取详情')
    return
  }
  jobDrawerVisible.value = true
  jobDetailLoading.value = true
  jobDetail.value = null
  try {
    const { data } = await axios.get(`${NODE_PORTRAIT_API}/api/career/job-detail`, {
      params: { jobCode: code },
      timeout: 20000
    })
    if (data.code !== 0) throw new Error(data.msg || '加载失败')
    jobDetail.value = data.data
  } catch (e) {
    ElMessage.error(e.message || '岗位详情加载失败')
    jobDrawerVisible.value = false
  } finally {
    jobDetailLoading.value = false
  }
}

function closeJobDrawer() {
  jobDetail.value = null
}

function gotoCareerPortrait(name) {
  const c = String(name || '').trim()
  router.push({ path: '/career-portrait', query: { careerName: c } })
}

const addToLearningPlan = (item) => {
  ElMessage.success(`已将 ${item.skill?.skill_name} 加入学习计划`)
}

const shareResource = (item) => {
  ElMessage.info('分享功能开发中...')
}

const gotoHelp = () => {
  ElMessage.info('跳转帮助页面')
}

const contactAdvisor = () => {
  ElMessage.info('正在为您连接顾问...')
}

// 初始化（支持从知识图谱岗位跳转：query careerId + careerName，或 session 预取）
onMounted(async () => {
  await loadUserCareerRelations()
  if (applyPrefetchFromSession()) return
  await loadData()
  const qId = route.query.careerId != null ? Number(route.query.careerId) : NaN
  const qName = route.query.careerName ? String(route.query.careerName) : ''
  if (route.query.q) {
    searchKeyword.value = String(route.query.q)
  }
  if (!Number.isNaN(qId)) {
    const inList = userinfo.value?.list?.some((item) => item.id === qId)
    if (inList) {
      selectedCareer.value = qName || ''
    } else if (qName) {
      await hydrateCareerFromQuery()
    }
  }
})
</script>

<style scoped>
.resource-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f8fafc 0%, #f0f8ff 100%);
}

/* 顶部导航栏 */
.resource-header {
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
.resource-main {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  padding: 24px;
  box-sizing: border-box;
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

/* 筛选区域 */
.filter-section {
  margin-bottom: 24px;
}

.filter-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}


.filter-group {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  align-items: center;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-label {
  font-size: 14px;
  color: #666;
  min-width: 60px;
}

.search-group {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  flex: 1;
  max-width: 300px;
}

.reset-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 8px;
}

/* 资源展示区域 */
.resource-section {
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

.pagination-info {
  font-size: 14px;
  color: #666;
}

/* 资源卡片网格 */
.resource-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  gap: 24px;
  margin-bottom: 24px;
}

.resource-card {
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

.resource-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 20px 60px rgba(26, 41, 128, 0.12);
  border-color: rgba(26, 41, 128, 0.2);
}

.resource-card.high-importance {
  border-left: 4px solid #f56c6c;
}

.resource-card.medium-importance {
  border-left: 4px solid #e6a23c;
}

.resource-card.low-importance {
  border-left: 4px solid #409eff;
}

/* 卡片头部 */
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

.industry-tag,
.skill-type-tag {
  border-radius: 12px;
}

.importance-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.importance-badge.importance-3 {
  background: rgba(245, 108, 108, 0.1);
  color: #f56c6c;
  border: 1px solid rgba(245, 108, 108, 0.2);
}

.importance-badge.importance-2 {
  background: rgba(230, 162, 60, 0.1);
  color: #e6a23c;
  border: 1px solid rgba(230, 162, 60, 0.2);
}

.importance-badge.importance-1 {
  background: rgba(64, 158, 255, 0.1);
  color: #409eff;
  border: 1px solid rgba(64, 158, 255, 0.2);
}

/* 职业信息 */
.career-info {
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.career-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 700;
  color: #1a2980;
  margin: 0 0 12px 0;
}

.career-meta {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.career-meta .meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #666;
}

.career-meta .el-icon {
  color: #26d0ce;
  font-size: 14px;
}

.career-description {
  font-size: 14px;
  line-height: 1.6;
  color: #666;
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 技能信息 */
.skill-info {
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.skill-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.skill-header h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  margin: 0;
}

.skill-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.skill-main {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.career-link-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.skill-chip-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-name-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.skill-name {
  font-size: 16px;
  font-weight: 700;
  color: #333;
}

.proficiency-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 8px;
  background: rgba(26, 41, 128, 0.1);
  color: #1a2980;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
}

.skill-description {
  font-size: 14px;
  line-height: 1.6;
  color: #666;
  margin: 0;
}

.skill-proficiency {
  display: flex;
  align-items: center;
  gap: 12px;
}

.proficiency-label {
  font-size: 14px;
  color: #666;
  min-width: 80px;
}

.proficiency-levels {
  display: flex;
  gap: 8px;
}

.level-item {
  padding: 4px 12px;
  background: rgba(26, 41, 128, 0.05);
  color: #666;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  transition: all 0.3s;
}

.level-item.active {
  background: rgba(26, 41, 128, 0.1);
  color: #1a2980;
  font-weight: 600;
}

.level-item.required {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  box-shadow: 0 2px 8px rgba(26, 41, 128, 0.2);
}

/* 技能匹配度 */
.skill-match {
  padding: 16px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.02) 0%, rgba(38, 208, 206, 0.02) 100%);
  border-radius: 12px;
}

.match-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 14px;
  color: #666;
}

.match-score {
  font-weight: 600;
  color: #1a2980;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 12px;
  margin-top: auto;
  flex-wrap: wrap;
}

.detail-btn {
  flex: 1;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 12px;
}

.share-btn {
  width: 40px;
  padding: 0;
}

/* 空状态 */
.empty-state {
  padding: 60px 0;
  text-align: center;
}

/* 分页控件 */
.pagination-section {
  margin-top: 32px;
  text-align: center;
}

:deep(.el-pagination) {
  justify-content: center;
}

/* 统计分析 */
.analysis-section {
  margin-bottom: 32px;
}

.analysis-content {
  padding: 20px 0;
}

.analysis-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
}

.analysis-item {
  padding: 20px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.analysis-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.analysis-header h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

.analysis-value {
  font-size: 12px;
  color: #666;
}

.importance-bars {
  display: flex;
  height: 12px;
  border-radius: 6px;
  overflow: hidden;
  background: rgba(26, 41, 128, 0.1);
}

.importance-bar {
  height: 100%;
  transition: width 0.3s;
}

.importance-bar.level-high {
  background: linear-gradient(90deg, #f56c6c, #ff7b7b);
}

.importance-bar.level-medium {
  background: linear-gradient(90deg, #e6a23c, #f2c94c);
}

.importance-bar.level-low {
  background: linear-gradient(90deg, #409eff, #66b1ff);
}

/* 底部信息 */
.resource-footer {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 24px;
  text-align: center;
  margin-top: auto;
}

.resource-footer .footer-content {
  max-width: 1400px;
  margin: 0 auto;
}

.resource-footer p {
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

/* 资源详情对话框 */
.resource-detail-dialog {
  max-height: 70vh;
  overflow-y: auto;
  padding-right: 8px;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  margin-bottom: 24px;
}

.detail-section {
  padding: 20px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.detail-section h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #1a2980;
  margin-bottom: 16px;
  font-size: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.detail-item.full-width {
  flex-direction: column;
  align-items: stretch;
}

.detail-item .label {
  font-weight: 600;
  color: #333;
  min-width: 80px;
  flex-shrink: 0;
}

.detail-item .value {
  color: #666;
  flex: 1;
}

.detail-item .value.highlight {
  color: #1a2980;
  font-weight: 600;
}

.detail-item .value.description {
  line-height: 1.6;
  margin: 0;
}

/* 熟练度要求 */
.proficiency-section {
  margin-top: 24px;
}

.proficiency-section h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #1a2980;
  margin-bottom: 16px;
  font-size: 16px;
}

.proficiency-chart {
  padding: 20px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.02) 0%, rgba(38, 208, 206, 0.02) 100%);
  border-radius: 12px;
}

.proficiency-labels {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
  font-size: 14px;
  color: #666;
}

.proficiency-track {
  position: relative;
  height: 4px;
  background: linear-gradient(90deg, #909399, #409eff, #e6a23c, #67c23a);
  border-radius: 2px;
  margin: 0 8px;
}

.proficiency-indicator {
  position: absolute;
  top: -8px;
  transform: translateX(-50%);
  text-align: center;
  transition: left 0.3s;
}

.indicator-dot {
  width: 16px;
  height: 16px;
  background: #1a2980;
  border: 2px solid white;
  border-radius: 50%;
  margin: 0 auto 8px;
  box-shadow: 0 2px 8px rgba(26, 41, 128, 0.3);
}

.indicator-label {
  font-size: 12px;
  color: #1a2980;
  font-weight: 600;
  white-space: nowrap;
}

/* 职业图谱：岗位卡片 + 晋升/换岗 */
.career-path-section .path-intro {
  font-size: 13px;
  color: #64748b;
  line-height: 1.55;
  margin: 0 0 16px;
}

.job-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px;
}

.job-preview-card {
  border: 1px solid rgba(26, 41, 128, 0.12);
  border-radius: 12px;
  padding: 12px 14px;
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.95), rgba(248, 250, 252, 0.9));
  cursor: pointer;
  transition: box-shadow 0.2s, border-color 0.2s, transform 0.15s;
}

.job-preview-card:hover {
  border-color: rgba(26, 41, 128, 0.35);
  box-shadow: 0 8px 24px rgba(26, 41, 128, 0.08);
  transform: translateY(-1px);
}

.job-preview-card:focus-visible {
  outline: 2px solid #409eff;
  outline-offset: 2px;
}

.job-preview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
}

.job-preview-title {
  font-weight: 600;
  color: #0f172a;
  font-size: 15px;
}

.job-preview-meta {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 8px;
}

.job-preview-salary-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.job-salary {
  color: #0f766e;
  font-weight: 600;
  font-size: 13px;
}

.job-preview-progress {
  margin-bottom: 8px;
}

.job-preview-desc {
  font-size: 12px;
  color: #475569;
  line-height: 1.5;
  margin: 0 0 8px;
}

.job-preview-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.path-block {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid rgba(26, 41, 128, 0.08);
}

.path-block-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.path-block-header .label.inline {
  min-width: auto;
  font-size: 15px;
}

.path-icon {
  font-size: 20px;
  padding: 6px;
  border-radius: 8px;
  color: #fff;
}

.path-icon.promotion {
  background: linear-gradient(135deg, #10b981, #059669);
}

.path-icon.switch {
  background: linear-gradient(135deg, #f59e0b, #d97706);
}

.path-timeline-wrap {
  padding-left: 4px;
}

.timeline-node-title {
  font-weight: 600;
  color: #1a2980;
}

.timeline-hint {
  font-size: 12px;
  color: #64748b;
  margin: 6px 0 0;
  line-height: 1.5;
}

.path-target-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.path-target-name {
  font-weight: 600;
  color: #0f172a;
}

.path-explain {
  font-size: 13px;
  color: #475569;
  line-height: 1.65;
  margin: 0 0 10px;
  padding: 10px 12px;
  background: rgba(241, 245, 249, 0.7);
  border-radius: 8px;
  border-left: 3px solid #1a2980;
}

.sample-jobs {
  font-size: 12px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 10px;
}

.sample-label {
  color: #64748b;
}

.path-empty {
  font-size: 13px;
  color: #94a3b8;
  margin: 0;
}

.switch-intro {
  font-size: 12px;
  color: #64748b;
  margin: 0 0 14px;
  line-height: 1.55;
}

.switch-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px;
}

.switch-card {
  border-radius: 12px !important;
}

.switch-card-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 14px;
}

.switch-card-head strong {
  color: #1a2980;
}

.switch-weight {
  margin-left: auto;
}

.switch-reason-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 8px;
  font-size: 12px;
}

.switch-reason-row code {
  background: #f1f5f9;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
}

.mono-label {
  color: #94a3b8;
}

.job-detail-drawer-body {
  padding: 0 4px 24px;
}

.job-detail-meta {
  margin-bottom: 20px;
}

.job-detail-company {
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
  margin: 0 0 6px;
}

.job-detail-sub {
  font-size: 13px;
  color: #64748b;
  margin: 0 0 10px;
}

.job-detail-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.job-source-link {
  font-size: 13px;
}

.job-detail-section {
  margin-bottom: 20px;
}

.job-detail-section h5 {
  margin: 0 0 10px;
  font-size: 14px;
  color: #1a2980;
  font-weight: 600;
}

.job-desc-text {
  font-size: 13px;
  line-height: 1.7;
  color: #334155;
  white-space: pre-wrap;
  word-break: break-word;
}

.tag-flow {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.flow-tag {
  max-width: 100%;
}

.job-detail-empty {
  color: #94a3b8;
  font-size: 14px;
  padding: 24px;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  :deep(.el-dialog) {
    width: calc(100vw - 24px) !important;
    margin: 0 auto;
  }
  .analysis-grid {
    grid-template-columns: 1fr;
  }
  
  .detail-grid {
    grid-template-columns: 1fr;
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
  
  .filter-group {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .filter-item {
    width: 100%;
  }
  
  .search-group {
    width: 100%;
  }
  
  .search-input {
    max-width: none;
  }
  
  .resource-grid {
    grid-template-columns: 1fr;
  }
  
  .skill-name-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .skill-proficiency {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .proficiency-levels {
    width: 100%;
    justify-content: space-between;
  }
}

@media (max-width: 480px) {
  .header-content,
  .resource-main {
    padding: 16px;
  }
  
  .page-title {
    font-size: 24px;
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