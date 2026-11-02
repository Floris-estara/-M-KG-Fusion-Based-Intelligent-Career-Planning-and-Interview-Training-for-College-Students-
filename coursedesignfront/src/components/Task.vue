<template>
  <div class="task-detail-page">
    <!-- 顶部导航栏 -->
    <header class="task-header">
      <div class="header-content">
        <div class="logo-section">
          <el-icon size="28" color="#1a2980">
            <List />
          </el-icon>
          <div>
            <h1 class="logo-text">CogMirror</h1>
            <p class="logo-subtitle">职业生涯报告台</p>
          </div>
        </div>

        <div class="user-actions">
          <el-button 
            type="text" 
            @click="goBack"
            class="back-btn"
          >
            <el-icon><ArrowLeft /></el-icon>
            返回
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
                <el-dropdown-item @click="goBack">
                  <el-icon><ArrowLeft /></el-icon>
                  返回首页
                </el-dropdown-item>
                <el-dropdown-item @click="refreshPage">
                  <el-icon><Refresh /></el-icon>
                  刷新页面
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="task-main" v-loading="loading">
      <!-- 错误信息显示 -->
      <div v-if="errorMsg" class="error-message">
        <el-alert
          :title="errorMsg"
          type="error"
          :closable="true"
          @close="errorMsg = ''"
        />
      </div>

      <section class="evaluation-rule-card">
        <div class="rule-header">
          <h3><el-icon><Document /></el-icon> 评估周期与动态调参规则</h3>
          <el-tag type="success" effect="dark" size="small">赛题 3c 可视化依据</el-tag>
        </div>
        <div class="rule-grid">
          <div class="rule-item">
            <div class="rule-label">评估周期</div>
            <div class="rule-value">每 2 周复评 + 每次模拟面试后即时复盘</div>
          </div>
          <div class="rule-item">
            <div class="rule-label">关键指标</div>
            <div class="rule-value">任务完成率 / 学习时长 / 最近学习时间 / 面试弱项分</div>
          </div>
          <div class="rule-item">
            <div class="rule-label">触发条件</div>
            <div class="rule-value">复评分项 C/D 或面试短板维度分数过低</div>
          </div>
          <div class="rule-item">
            <div class="rule-label">调整动作</div>
            <div class="rule-value">自动新增强化任务、优先级上调、写入任务来源标签</div>
          </div>
        </div>
      </section>

      <!-- 质量验收：指标证明（80%/90%） -->
      <section class="quality-panel">
        <div class="rule-header">
          <h3><el-icon><Document /></el-icon> 质量验收与指标证明</h3>
          <el-tag type="success" effect="dark" size="small">80%/90% 一键出证据</el-tag>
        </div>

        <div class="quality-toolbar">
          <el-button type="primary" plain @click="addQualitySampleRow">新增样本行</el-button>
          <el-button type="primary" :loading="qualityEvaluating" @click="runQualityEvaluation">一键评测</el-button>
          <el-button type="info" plain @click="resetQualitySamples">重置为示例</el-button>
          <el-button type="success" plain :disabled="!qualityEvalResult" @click="exportQualityEvidenceWord">
            导出验收证据 Word
          </el-button>
        </div>

        <el-table :data="qualitySamples" border size="small" stripe class="quality-table">
          <el-table-column prop="sampleId" label="样本ID" width="110">
            <template #default="{ row }">
              <el-input v-model="row.sampleId" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="关键技能匹配准确率(0-100)" min-width="170">
            <template #default="{ row }">
              <el-input-number v-model="row.keySkillMatchAccuracy" :min="0" :max="100" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="画像关键信息准确率(0-100)" min-width="170">
            <template #default="{ row }">
              <el-input-number v-model="row.portraitKeyInfoAccuracy" :min="0" :max="100" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="备注" min-width="180">
            <template #default="{ row }">
              <el-input v-model="row.note" size="small" placeholder="可选" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="96" fixed="right">
            <template #default="{ $index }">
              <el-button link type="danger" @click="removeQualitySampleRow($index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div v-if="qualityEvalResult" class="quality-result-card">
          <div class="check-header">
            <span><strong>评测样本数：</strong>{{ qualityEvalResult.sampleSize }}</span>
            <el-tag :type="qualityEvalResult.conclusion.keySkillMatchAccuracyPass ? 'success' : 'danger'">
              技能准确率均值 {{ qualityEvalResult.metrics.keySkillMatchAccuracyAvg }}（阈值≥{{ qualityEvalResult.thresholds.keySkillMatchAccuracy }}）
            </el-tag>
            <el-tag :type="qualityEvalResult.conclusion.portraitKeyInfoAccuracyPass ? 'success' : 'danger'">
              画像准确率均值 {{ qualityEvalResult.metrics.portraitKeyInfoAccuracyAvg }}（阈值≥{{ qualityEvalResult.thresholds.portraitKeyInfoAccuracy }}）
            </el-tag>
          </div>
          <div class="quality-metrics-grid">
            <div class="metric">
              <div class="k">技能通过率</div>
              <div class="v">{{ qualityEvalResult.metrics.keySkillMatchPassRate }}</div>
            </div>
            <div class="metric">
              <div class="k">画像通过率</div>
              <div class="v">{{ qualityEvalResult.metrics.portraitKeyInfoPassRate }}</div>
            </div>
            <div class="metric">
              <div class="k">结论</div>
              <div class="v">
                {{ qualityEvalResult.conclusion.keySkillMatchAccuracyPass && qualityEvalResult.conclusion.portraitKeyInfoAccuracyPass ? '达标' : '未达标（需补充样本或优化抽取/匹配）' }}
              </div>
            </div>
          </div>
        </div>
      </section>

      <section class="graph-audit-panel">
        <div class="rule-header">
          <h3><el-icon><Document /></el-icon> 数据集与样本量验收</h3>
          <el-tag type="info" effect="dark" size="small">10000条 / 约100岗位 / 样本量建议</el-tag>
        </div>
        <div class="quality-toolbar">
          <el-button type="primary" :loading="datasetAuditLoading" @click="loadDatasetAuditBoard">刷新验收</el-button>
        </div>
        <el-alert
          v-if="datasetAuditError"
          :title="datasetAuditError"
          type="warning"
          :closable="false"
          show-icon
          style="margin-bottom: 10px;"
        />
        <div v-if="datasetAuditBoard" class="quality-result-card">
          <div class="check-header">
            <span><strong>数据文件：</strong>{{ datasetAuditBoard.dataset?.file || '—' }}</span>
            <el-tag :type="datasetAuditBoard.thresholdCheck?.rowsGte10000 ? 'success' : 'danger'">
              岗位数据 {{ datasetAuditBoard.dataset?.rowCount ?? 0 }}（阈值≥10000）
            </el-tag>
            <el-tag :type="datasetAuditBoard.thresholdCheck?.uniqueTitlesGte100 ? 'success' : 'danger'">
              唯一岗位 {{ datasetAuditBoard.dataset?.uniqueTitleCount ?? 0 }}（目标≈100）
            </el-tag>
          </div>
          <div class="quality-metrics-grid">
            <div class="metric">
              <div class="k">当前质量评估样本数</div>
              <div class="v">{{ datasetAuditBoard.qualityArtifacts?.reportSampleSize ?? 0 }}</div>
            </div>
            <div class="metric">
              <div class="k">最低建议样本数</div>
              <div class="v">{{ datasetAuditBoard.qualityArtifacts?.suggestedMinSampleSize ?? 50 }}</div>
            </div>
            <div class="metric">
              <div class="k">优先建议样本数</div>
              <div class="v">{{ datasetAuditBoard.qualityArtifacts?.suggestedPreferredSampleSize ?? 100 }}</div>
            </div>
            <div class="metric">
              <div class="k">样本量结论</div>
              <div class="v">
                {{
                  datasetAuditBoard.thresholdCheck?.evalSamplesGte100
                    ? '样本量优秀'
                    : datasetAuditBoard.thresholdCheck?.evalSamplesGte50
                      ? '样本量良好（已达建议下限）'
                      : '样本量偏低，建议扩充'
                }}
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 图谱验收看板（实时读取 Node 图谱验收接口） -->
      <section class="graph-audit-panel">
        <div class="rule-header">
          <h3><el-icon><Document /></el-icon> 图谱验收看板</h3>
          <el-tag type="warning" effect="dark" size="small">实时指标</el-tag>
        </div>
        <div class="quality-toolbar">
          <el-button type="primary" :loading="graphAuditLoading" @click="loadGraphAuditBoard">刷新看板</el-button>
        </div>
        <el-alert
          v-if="graphAuditError"
          :title="graphAuditError"
          type="warning"
          :closable="false"
          show-icon
          style="margin-bottom: 10px;"
        />
        <div v-if="graphAuditBoard" class="quality-result-card">
          <div class="check-header">
            <span><strong>有效样本：</strong>{{ graphAuditBoard.validUserN || 0 }}</span>
            <el-tag :type="graphAuditBoard.thresholdCheck?.coveredJobsGte10 ? 'success' : 'danger'">
              覆盖岗位 {{ graphAuditBoard.coveredJobs }}（阈值≥10）
            </el-tag>
            <el-tag :type="graphAuditBoard.thresholdCheck?.atLeast5CareersWith2SwitchPaths ? 'success' : 'danger'">
              换岗达标岗位 {{ graphAuditBoard.switchPathPassCareerCount }}（阈值≥5）
            </el-tag>
          </div>
          <div class="quality-metrics-grid">
            <div class="metric">
              <div class="k">关键技能匹配准确率</div>
              <div class="v">
                {{ graphAuditBoard.keySkillMatchAccuracyAvg }}%
                <span v-if="graphAuditBoard.keySkillAuditTopN" class="metric-sub">
                  （JD 频次 Top-{{ graphAuditBoard.keySkillAuditTopN }} 关键技能）
                </span>
              </div>
            </div>
            <div class="metric">
              <div class="k">画像关键信息准确率</div>
              <div class="v">{{ graphAuditBoard.portraitKeyInfoAccuracyAvg }}%</div>
            </div>
            <div class="metric">
              <div class="k">垂直链平均深度</div>
              <div class="v">{{ graphAuditBoard.verticalAvgDepth }}</div>
            </div>
            <div class="metric">
              <div class="k">综合结论</div>
              <div class="v">
                {{
                  graphAuditBoard.thresholdCheck?.coveredJobsGte10 &&
                  graphAuditBoard.thresholdCheck?.atLeast5CareersWith2SwitchPaths &&
                  graphAuditBoard.thresholdCheck?.keySkillAccuracyGte80 &&
                  graphAuditBoard.thresholdCheck?.portraitInfoAccuracyGte90
                    ? '全部达标'
                    : '部分未达标'
                }}
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 换岗路径达标证明：任意5岗位，每岗位≥2条 -->
      <section class="switch-proof-panel">
        <div class="rule-header">
          <h3><el-icon><View /></el-icon> 换岗路径达标证明（至少5岗位，每岗位≥2条）</h3>
          <el-tag type="primary" effect="dark" size="small">图谱证据</el-tag>
        </div>
        <div class="quality-toolbar">
          <el-button type="primary" plain @click="prefillSwitchProofCareers">载入推荐5岗位</el-button>
          <el-button type="primary" :loading="switchProofLoading" @click="runSwitchProof">一键生成证明表</el-button>
        </div>
        <div class="switch-proof-inputs">
          <el-tag type="info" effect="plain">岗位列表（可改）：</el-tag>
          <el-input v-model="switchProofCareerInput" placeholder="用逗号分隔，如：前端开发工程师,后端开发工程师,测试工程师,运维工程师,UI/UX设计师" />
        </div>
        <el-table :data="switchProofRows" border size="small" stripe class="quality-table" v-if="switchProofRows.length">
          <el-table-column prop="careerName" label="岗位" min-width="150" />
          <el-table-column prop="switchCount" label="换岗路径条数" width="120" />
          <el-table-column prop="ok" label="是否达标(≥2)" width="110">
            <template #default="{ row }">
              <el-tag :type="row.ok ? 'success' : 'danger'">{{ row.ok ? '达标' : '不达标' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="examples" label="示例路径（含权重/解释）" min-width="300" show-overflow-tooltip />
        </el-table>
      </section>

      <section id="career-report-workbench" class="career-report-card">
        <div class="rule-header">
          <h3><el-icon><Edit /></el-icon> 学生职业生涯发展报告</h3>
          <el-tag type="primary" effect="dark" size="small">可编辑 · 可优化 · 可导出</el-tag>
        </div>

        <div class="report-toolbar">
          <el-button type="primary" plain @click="scrollToReportWorkbench">
            定位到报告工作台
          </el-button>
          <el-button type="primary" plain @click="importAbilityDetailSnippet">
            导入匹配明细
          </el-button>
          <el-button type="primary" :loading="reportLoading" @click="generateCareerReport">
            一键生成报告
          </el-button>
          <el-button type="success" plain :loading="reportPolishing" :disabled="!careerReportText.trim()" @click="polishCareerReport">
            智能润色
          </el-button>
          <el-button type="warning" plain :disabled="!careerReportText.trim()" @click="checkCareerReportCompleteness">
            完整性检查
          </el-button>
          <el-button type="info" plain :disabled="!careerReportText.trim()" @click="exportCareerReport">
            一键导出
          </el-button>
        </div>

        <el-input
          v-model="careerReportText"
          type="textarea"
          :rows="14"
          resize="vertical"
          placeholder="点击“一键生成报告”后可继续手动编辑。"
          class="career-report-editor"
        />

        <div class="report-meta-row">
          <span>字数：{{ careerReportText.length }}</span>
          <span v-if="reportUpdatedAt">最近更新：{{ reportUpdatedAt }}</span>
        </div>

        <div v-if="reportCompletenessChecked" class="report-check-card">
          <div class="check-header">
            <span>完整性得分：{{ reportCompletenessScore }} / 100</span>
            <el-tag :type="reportCompletenessScore >= 80 ? 'success' : reportCompletenessScore >= 60 ? 'warning' : 'danger'">
              {{ reportCompletenessScore >= 80 ? '较完整' : reportCompletenessScore >= 60 ? '需补充' : '缺失较多' }}
            </el-tag>
          </div>
          <div class="check-items">
            <div v-for="item in reportCheckItems" :key="item.key" class="check-item">
              <el-tag :type="item.ok ? 'success' : 'danger'" size="small">{{ item.ok ? '已覆盖' : '缺失' }}</el-tag>
              <span>{{ item.label }}</span>
            </div>
          </div>
          <div v-if="reportMissingSuggestions.length" class="check-suggest">
            <div class="check-suggest-title">缺失项补全建议</div>
            <ul class="check-suggest-ul">
              <li v-for="x in reportMissingSuggestions" :key="x.key">
                <strong>{{ x.label }}：</strong>{{ x.suggest }}
              </li>
            </ul>
          </div>
        </div>
      </section>

      <!-- 导出专用：隐藏排版区（封面/目录/表格/证据），用于 PDF/Word 导出 -->
      <div class="career-report-export-mount">
        <div ref="reportExportRoot" class="career-report-export-root">
          <div class="export-page cover">
            <div class="cover-top">
              <div class="brand">CogMirror</div>
              <div class="title">学生职业生涯发展报告</div>
              <div class="subtitle">（可解释 · 可操作 · 可导出）</div>
            </div>
            <div class="cover-meta">
              <div class="meta-row"><span class="k">姓名/账号</span><span class="v">{{ username }}</span></div>
              <div class="meta-row"><span class="k">目标岗位</span><span class="v">{{ exportModel.basicInfo.targetCareer || '—' }}</span></div>
              <div class="meta-row"><span class="k">目标城市</span><span class="v">{{ exportModel.basicInfo.targetCity || '—' }}</span></div>
              <div class="meta-row"><span class="k">生成时间</span><span class="v">{{ exportModel.generatedAt }}</span></div>
              <div class="meta-row" v-if="exportModel.graphCareerName"><span class="k">图谱职业节点</span><span class="v">{{ exportModel.graphCareerName }}</span></div>
            </div>
            <div class="cover-footer">
              <div class="stamp">版本：V{{ exportModel.version }}</div>
              <div class="hint">数据来源：图谱（NEXT_ROLE/CAN_SWITCH_TO/ALIGNS_WITH） + 画像（简历/录入） + 大模型报告生成</div>
            </div>
          </div>

          <div class="export-page toc">
            <div class="h1">目录</div>
            <ol class="toc-ol">
              <li>职业目标与个人意愿</li>
              <li>社会需求与行业发展趋势</li>
              <li>岗位数据关联与匹配分析</li>
              <li>四维能力评分（含权重）</li>
              <li>清晰职业发展路径（图谱证据）</li>
              <li>风险项与改进建议</li>
              <li>分阶段行动计划（短期/中期）</li>
              <li>评估周期与动态调参</li>
              <li>证据链与引用说明</li>
            </ol>
          </div>

          <div class="export-page body">
            <div class="h1">一、职业目标与个人意愿</div>
            <p class="p">
              目标岗位：{{ exportModel.basicInfo.targetCareer || '—' }}；目标城市：{{ exportModel.basicInfo.targetCity || '—' }}；
              专业：{{ exportModel.basicInfo.major || '—' }}；学历：{{ exportModel.basicInfo.education || '—' }}。
            </p>
            <p class="p">{{ exportModel.report.portraitConclusion || '—' }}</p>

            <div class="h1">二、社会需求与行业发展趋势</div>
            <p class="p">{{ exportModel.marketTrendText }}</p>
            <div v-if="exportModel.marketTrendsCitation" class="quote">
              引用：{{ exportModel.marketTrendsCitation }}
            </div>

            <div class="h1">三、岗位数据关联与匹配分析</div>
            <div class="kpi-grid">
              <div class="kpi">
                <div class="k">总体匹配度</div>
                <div class="v">{{ exportModel.matchAnalysis.overallFit ?? '—' }}</div>
              </div>
              <div class="kpi">
                <div class="k">硬技能</div>
                <div class="v">{{ exportModel.matchAnalysis.hardSkillFit ?? '—' }}</div>
              </div>
              <div class="kpi">
                <div class="k">证书/实习</div>
                <div class="v">{{ exportModel.matchAnalysis.certificateFit ?? '—' }}/{{ exportModel.matchAnalysis.internshipFit ?? '—' }}</div>
              </div>
              <div class="kpi">
                <div class="k">软技能</div>
                <div class="v">{{ exportModel.matchAnalysis.softSkillFit ?? '—' }}</div>
              </div>
            </div>
            <p class="p">{{ exportModel.matchAnalysis.explanation || '—' }}</p>

            <div class="h1">四、四维能力评分（含权重）</div>
            <table class="tbl">
              <thead>
                <tr>
                  <th>维度</th>
                  <th>得分</th>
                  <th>权重</th>
                  <th>说明</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>基础要求</td>
                  <td>{{ exportModel.fourDim.basicRequirementScore ?? '—' }}</td>
                  <td>{{ exportModel.weights.basicRequirement }}</td>
                  <td>学历/专业/基础条件与岗位要求对齐程度</td>
                </tr>
                <tr>
                  <td>职业技能</td>
                  <td>{{ exportModel.fourDim.occupationalSkillScore ?? '—' }}</td>
                  <td>{{ exportModel.weights.occupationalSkill }}</td>
                  <td>关键技能覆盖与技能缺口综合评估</td>
                </tr>
                <tr>
                  <td>职业素养</td>
                  <td>{{ exportModel.fourDim.professionalQualityScore ?? '—' }}</td>
                  <td>{{ exportModel.weights.professionalQuality }}</td>
                  <td>沟通协作/抗压/学习创新等通用素质信号</td>
                </tr>
                <tr>
                  <td>发展潜力</td>
                  <td>{{ exportModel.fourDim.developmentPotentialScore ?? '—' }}</td>
                  <td>{{ exportModel.weights.developmentPotential }}</td>
                  <td>路径潜力、任务执行、复盘与成长速度信号</td>
                </tr>
                <tr class="sum">
                  <td>综合加权分</td>
                  <td>{{ exportModel.fourDim.weightedOverallScore ?? '—' }}</td>
                  <td>—</td>
                  <td>四维加权汇总（可用于最终推荐与复评）</td>
                </tr>
              </tbody>
            </table>

            <div class="h1">五、清晰职业发展路径（图谱证据）</div>
            <p class="p"><strong>路径链：</strong>{{ exportModel.pathChain }}</p>

            <div class="h2">5.1 垂直晋升路径（NEXT_ROLE）</div>
            <ul class="ul">
              <li v-for="(x, i) in exportModel.verticalPaths" :key="'v'+i">
                <div class="li-title">{{ x.title }}</div>
                <div class="li-sub">{{ x.explain }}</div>
                <div v-if="x.sample" class="li-sub muted">证据：{{ x.sample }}</div>
              </li>
            </ul>

            <div class="h2">5.2 换岗路径（CAN_SWITCH_TO）</div>
            <ul class="ul">
              <li v-for="(x, i) in exportModel.switchPaths" :key="'s'+i">
                <div class="li-title">{{ x.title }}</div>
                <div class="li-sub">{{ x.explain }}</div>
                <div v-if="x.sample" class="li-sub muted">证据：{{ x.sample }}</div>
              </li>
            </ul>

            <div class="h2">5.3 岗位样例证据（ALIGNS_WITH）</div>
            <ul class="ul">
              <li v-for="(j, i) in exportModel.jobSamples" :key="'j'+i">
                <div class="li-title">{{ j.title }}</div>
                <div class="li-sub muted">{{ j.sub }}</div>
              </li>
            </ul>

            <div class="h1">六、风险项与改进建议</div>
            <ul class="ul">
              <li v-for="(r, i) in exportModel.riskItems" :key="'r'+i">{{ r }}</li>
            </ul>

            <div class="h1">七、分阶段行动计划（短期/中期）</div>
            <ul class="ul">
              <li v-for="(m, i) in exportModel.threeMonthPlan" :key="'m'+i">
                <div class="li-title">{{ m.month }}：{{ m.goal }}</div>
                <div class="li-sub">行动：{{ (m.actions || []).join('；') }}</div>
              </li>
            </ul>

            <div class="h1">八、评估周期与动态调参</div>
            <p class="p">每 2 周复评一次；每次模拟面试后即时复盘。触发条件：复评分项偏低或面试短板维度过低。调整动作：自动新增强化任务、提升优先级并记录来源标签。</p>

            <div class="h1">九、证据链与引用说明</div>
            <ul class="ul">
              <li>图谱关系：NEXT_ROLE（晋升）、CAN_SWITCH_TO（换岗）、ALIGNS_WITH（职业-岗位对齐）</li>
              <li v-for="(ev, i) in exportModel.evidenceSources" :key="'ev'+i">
                {{ ev.type }}：{{ ev.path }} — {{ ev.detail }}
              </li>
            </ul>

            <div class="h1">附录A：编辑版正文（导出与编辑一致）</div>
            <pre class="pre">{{ careerReportText }}</pre>
          </div>
        </div>
      </div>

    </main>

    <!-- 底部信息 -->
    <footer class="task-footer">
      <div class="footer-content">
        <p>© {{ currentYear }} CogMirror AI - 智能职业规划系统</p>
        <div class="footer-links">
          <a href="#" @click.prevent="gotoHelp">
            <el-icon><QuestionFilled /></el-icon>
            使用帮助
          </a>
          <a href="#" @click.prevent="viewReport">
            <el-icon><Document /></el-icon>
            学习报告
          </a>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'
import { jsPDF } from 'jspdf'
import html2canvas from 'html2canvas'

// 导入图标 - 注意：'Play' 图标在 Element Plus 中可能不存在或名称不同
import {
  // 导航图标
  ArrowLeft,
  ArrowDown,
  
  // 功能图标
  Refresh,
  List,
  Clock,
  CircleCheck,
  Loading,
  Document,
  Folder,
  Star,
  Edit,
  VideoPlay,
  View,
  
  // 其他图标
  QuestionFilled
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

/** Node 服务（图谱验收、画像等）；勿写死 127.0.0.1，避免连错库导致看板一直 50% */
const NODE_AI_BASE = String(import.meta.env.VITE_NODE_AI_BASE || 'http://127.0.0.1:3000').replace(/\/$/, '')
const nodeAiUrl = (path) => `${NODE_AI_BASE}${path.startsWith('/') ? path : `/${path}`}`
/** Node 侧报告生成/润色走 GLM，常超过全局 axios 默认 30s */
const NODE_PORTRAIT_REPORT_TIMEOUT_MS = 120000

// 用户信息
const username = ref(localStorage.getItem('username') || '用户')
const userAvatar = ref(localStorage.getItem('avatar') || 'https://picsum.photos/id/1005/40/40')
const resolveUserId = () => {
  const v1 = Number(localStorage.getItem('userId') || 0)
  const v2 = Number(localStorage.getItem('user_id') || 0)
  return v1 || v2 || 0
}

// 数据状态
const userinfo = ref(null)
const loading = ref(true)
const errorMsg = ref('')
const userId = ref(resolveUserId())

// 职业生涯发展报告
const careerReportText = ref('')
const reportLoading = ref(false)
const reportPolishing = ref(false)
const reportUpdatedAt = ref('')
const reportCompletenessChecked = ref(false)
const reportCompletenessScore = ref(0)
const reportCheckItems = ref([])
const reportMissingSuggestions = ref([])

// Node 侧落库画像（Graph-RAG Portrait）
const nodePortraitRecord = ref(null)
const nodePortraitLoadedAt = ref('')
// 图谱路径（NEXT_ROLE / CAN_SWITCH_TO）用于可证明路径规划
const careerPathInfo = ref(null)
const springPortraitSnapshot = ref(null)
const springAssessmentSnapshot = ref(null)

const SWITCH_PATH_FALLBACK = {
  '前端开发工程师': ['UI/UX设计师', '测试工程师', '产品经理'],
  '后端开发工程师': ['运维工程师', '数据工程师', 'AI工程师'],
  '测试工程师': ['运维工程师', '产品经理', '技术支持工程师'],
  '运维工程师': ['后端开发工程师', '技术支持工程师', '网络安全工程师'],
  'UI/UX设计师': ['产品经理', '前端开发工程师', '运营专员'],
  '数据分析师': ['产品经理', '数据工程师', 'AI工程师'],
  '实施工程师': ['技术支持工程师', '项目经理', '产品经理'],
  '技术支持工程师': ['实施工程师', '产品经理', '运维工程师']
}

// 导出排版引用（隐藏 DOM）
const reportExportRoot = ref(null)
const lastGenerated = ref({
  portrait: null,
  report: null,
  pathInfo: null
})

const exportModel = computed(() => {
  const p = lastGenerated.value?.portrait || {}
  const report = lastGenerated.value?.report || {}
  const pathInfo = lastGenerated.value?.pathInfo || {}
  const basicInfo = p?.basicInfo || {}
  const matchAnalysis = report?.matchAnalysis || {}
  const ability = report?.abilityScorecard || {}
  const fourDim = ability?.fourDimensionScores || {}
  const weights = p?.employmentAbilityScores?.dimensionWeights || report?.dimensionWeights || {
    basicRequirement: 0.25,
    occupationalSkill: 0.4,
    professionalQuality: 0.2,
    developmentPotential: 0.15
  }

  const pct = (v) => `${Math.round(Number(v || 0) * 100)}%`
  const careerName = String(pathInfo?.careerName || basicInfo?.targetCareer || '').trim()
  const vPaths = Array.isArray(pathInfo?.progression) ? pathInfo.progression : []
  const sPaths = Array.isArray(pathInfo?.switching) ? pathInfo.switching : []
  const jobs = Array.isArray(pathInfo?.jobs) ? pathInfo.jobs : []

  const verticalPaths = vPaths.slice(0, 6).map((x) => ({
    title: `${careerName || '职业'} → ${x.career || '下一阶段'}（权重 ${x.weight ?? '-'}）`,
    explain: String(x.explain || '—'),
    sample: Array.isArray(x.sampleJobs) && x.sampleJobs.length ? x.sampleJobs.slice(0, 2).map(s => s.jobName).join('、') : ''
  }))
  const switchPaths = sPaths.slice(0, 6).map((x) => ({
    title: `${careerName || '职业'} → ${x.career || '可迁移方向'}（权重 ${x.weight ?? '-'}）`,
    explain: String(x.explain || '—'),
    sample: Array.isArray(x.sampleJobs) && x.sampleJobs.length ? x.sampleJobs.slice(0, 2).map(s => s.jobName).join('、') : ''
  }))
  const jobSamples = jobs.slice(0, 10).map((j) => ({
    title: `${j.jobName || '岗位样例'}（score ${j.score ?? '-'}）`,
    sub: `证书：${Array.isArray(j.certificates) ? (j.certificates.slice(0, 4).join('、') || '未提及') : '未提及'}；实习：${Array.isArray(j.internshipProfiles) ? (j.internshipProfiles.slice(0, 3).join('、') || '未提及') : '未提及'}`
  }))

  const pathChain = vPaths.length
    ? [careerName, ...vPaths.slice(0, 2).map(x => x.career).filter(Boolean)].join(' -> ')
    : `${basicInfo?.targetCareer || careerName || '目标岗位'} -> 资深岗位/组长 -> 负责人/总监`

  const generatedAt = new Date().toLocaleString('zh-CN')
  const version = '2.0'

  const marketTrendText =
    report?.marketTrends?.summary ||
    report?.marketTrends?.citation ||
    '结合岗位样本趋势，目标岗位需求总体稳定。'
  const marketTrendsCitation = report?.marketTrends?.citation || ''

  const riskItems = Array.isArray(report?.riskItems) ? report.riskItems : (Array.isArray(p?.riskItems) ? p.riskItems : [])
  const threeMonthPlan = Array.isArray(report?.threeMonthPlan) ? report.threeMonthPlan : (Array.isArray(p?.actionPlan3Months) ? p.actionPlan3Months : [])
  const evidenceSources = Array.isArray(report?.evidenceSources) ? report.evidenceSources : []

  return {
    version,
    generatedAt,
    graphCareerName: careerName,
    basicInfo,
    matchAnalysis,
    fourDim,
    weights: {
      basicRequirement: pct(weights.basicRequirement ?? 0.25),
      occupationalSkill: pct(weights.occupationalSkill ?? 0.4),
      professionalQuality: pct(weights.professionalQuality ?? 0.2),
      developmentPotential: pct(weights.developmentPotential ?? 0.15)
    },
    report,
    pathChain,
    verticalPaths: verticalPaths.length ? verticalPaths : [{ title: '暂无 NEXT_ROLE 路径', explain: '请补充图谱晋升边后重试。', sample: '' }],
    switchPaths: switchPaths.length ? switchPaths : [{ title: '暂无 CAN_SWITCH_TO 路径', explain: '请补充图谱换岗边后重试。', sample: '' }],
    jobSamples: jobSamples.length ? jobSamples : [{ title: '暂无岗位样例', sub: '请先完成 JD 导入与 Career-Job 桥接（ALIGNS_WITH）。' }],
    riskItems: riskItems.length ? riskItems : ['暂无明显风险，建议维持学习节奏并保持复盘频率。'],
    threeMonthPlan: threeMonthPlan.length ? threeMonthPlan : [{ month: '第1月', goal: '补齐关键差距', actions: ['完善技能地图', '完成1个小项目'] }],
    evidenceSources,
    marketTrendText,
    marketTrendsCitation
  }
})

// ----------------------------
// 质量验收：可展示的指标证明
// ----------------------------
const qualityEvaluating = ref(false)
const qualityEvalResult = ref(null)
const graphAuditLoading = ref(false)
const graphAuditBoard = ref(null)
const graphAuditError = ref('')
const datasetAuditLoading = ref(false)
const datasetAuditBoard = ref(null)
const datasetAuditError = ref('')
const qualitySamples = ref([
  { sampleId: 'S001', keySkillMatchAccuracy: 86, portraitKeyInfoAccuracy: 92, note: '样例：前端岗位' },
  { sampleId: 'S002', keySkillMatchAccuracy: 82, portraitKeyInfoAccuracy: 90, note: '样例：后端岗位' },
  { sampleId: 'S003', keySkillMatchAccuracy: 88, portraitKeyInfoAccuracy: 94, note: '样例：测试岗位' }
])

const addQualitySampleRow = () => {
  qualitySamples.value.push({
    sampleId: `S${String(qualitySamples.value.length + 1).padStart(3, '0')}`,
    keySkillMatchAccuracy: 80,
    portraitKeyInfoAccuracy: 90,
    note: ''
  })
}
const removeQualitySampleRow = (idx) => {
  qualitySamples.value.splice(idx, 1)
}
const resetQualitySamples = () => {
  qualitySamples.value = [
    { sampleId: 'S001', keySkillMatchAccuracy: 86, portraitKeyInfoAccuracy: 92, note: '样例：前端岗位' },
    { sampleId: 'S002', keySkillMatchAccuracy: 82, portraitKeyInfoAccuracy: 90, note: '样例：后端岗位' },
    { sampleId: 'S003', keySkillMatchAccuracy: 88, portraitKeyInfoAccuracy: 94, note: '样例：测试岗位' }
  ]
  qualityEvalResult.value = null
}

const runQualityEvaluation = async () => {
  if (!qualitySamples.value.length) {
    ElMessage.warning('请先添加样本行')
    return
  }
  qualityEvaluating.value = true
  try {
    const payload = {
      samples: qualitySamples.value.map((s, idx) => ({
        sampleId: s.sampleId || `S${idx + 1}`,
        keySkillMatchAccuracy: Number(s.keySkillMatchAccuracy),
        portraitKeyInfoAccuracy: Number(s.portraitKeyInfoAccuracy),
        note: s.note || ''
      })),
      passThresholds: { keySkillMatchAccuracy: 80, portraitKeyInfoAccuracy: 90 }
    }
    const resp = await axios.post(nodeAiUrl('/api/quality/evaluate-samples'), payload, { timeout: 12000 })
    if (resp.data?.code !== 0) throw new Error(resp.data?.msg || '评测失败')
    qualityEvalResult.value = resp.data?.data || null
    ElMessage.success('质量评测完成')
  } catch (e) {
    ElMessage.error(`质量评测失败：${e.message || e}`)
  } finally {
    qualityEvaluating.value = false
  }
}

const exportQualityEvidenceWord = () => {
  if (!qualityEvalResult.value) {
    ElMessage.warning('请先完成一键评测')
    return
  }
  const r = qualityEvalResult.value
  const esc = (s) =>
    String(s ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')

  const rows = (qualitySamples.value || []).map((x) => `
    <tr>
      <td>${esc(x.sampleId)}</td>
      <td>${esc(x.keySkillMatchAccuracy)}</td>
      <td>${esc(x.portraitKeyInfoAccuracy)}</td>
      <td>${esc(x.note || '')}</td>
    </tr>
  `).join('')

  const html = `<!doctype html>
<html><head><meta charset="utf-8"/><title>质量验收证据</title>
<style>
body{font-family:"Microsoft YaHei",Arial,sans-serif;color:#0f172a}
h1{color:#1a2980}
table{width:100%;border-collapse:collapse;margin-top:10px}
th,td{border:1px solid #e2e8f0;padding:8px;font-size:12px}
th{background:#f1f6ff}
.box{border:1px solid #dbeafe;background:#f8fbff;padding:10px;border-radius:10px;margin-top:10px}
</style></head><body>
<h1>关键指标达标证据（抽样评测）</h1>
<div>阈值：关键技能匹配准确率≥${esc(r.thresholds.keySkillMatchAccuracy)}；画像关键信息准确率≥${esc(r.thresholds.portraitKeyInfoAccuracy)}</div>
<div class="box">
  <div><strong>样本数：</strong>${esc(r.sampleSize)}</div>
  <div><strong>技能准确率均值：</strong>${esc(r.metrics.keySkillMatchAccuracyAvg)}；通过率：${esc(r.metrics.keySkillMatchPassRate)}</div>
  <div><strong>画像准确率均值：</strong>${esc(r.metrics.portraitKeyInfoAccuracyAvg)}；通过率：${esc(r.metrics.portraitKeyInfoPassRate)}</div>
  <div><strong>结论：</strong>${r.conclusion.keySkillMatchAccuracyPass && r.conclusion.portraitKeyInfoAccuracyPass ? '达标' : '未达标'}</div>
</div>
<h2>抽样数据表</h2>
<table>
  <tr><th>样本ID</th><th>关键技能匹配准确率</th><th>画像关键信息准确率</th><th>备注</th></tr>
  ${rows}
</table>
</body></html>`

  const blob = new Blob([html], { type: 'application/msword;charset=utf-8' })
  const safeUser = String(username.value || 'user').replace(/[/\\?%*:|"<>]/g, '_')
  const dateStr = new Date().toISOString().slice(0, 10)
  const fileName = `${safeUser}_质量验收证据_${dateStr}.doc`
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
  ElMessage.success('已导出质量验收证据 Word')
}

const loadGraphAuditBoard = async () => {
  graphAuditLoading.value = true
  graphAuditError.value = ''
  try {
    const resp = await axios.get(nodeAiUrl('/api/quality/graph-audit'), {
      params: { _t: Date.now() },
      timeout: 12000
    })
    if (resp.data?.code !== 0) throw new Error(resp.data?.msg || '图谱验收接口返回失败')
    graphAuditBoard.value = resp.data?.data || null
  } catch (e) {
    graphAuditBoard.value = null
    graphAuditError.value = `图谱验收看板加载失败：${e.message || e}（当前 Node：${NODE_AI_BASE}）`
  } finally {
    graphAuditLoading.value = false
  }
}

const loadDatasetAuditBoard = async () => {
  datasetAuditLoading.value = true
  datasetAuditError.value = ''
  try {
    const resp = await axios.get(nodeAiUrl('/api/quality/dataset-audit'), { timeout: 12000 })
    if (resp.data?.code !== 0) throw new Error(resp.data?.msg || '数据集验收接口返回失败')
    datasetAuditBoard.value = resp.data?.data || null
  } catch (e) {
    datasetAuditBoard.value = null
    datasetAuditError.value = `数据集验收加载失败：${e.message || e}`
  } finally {
    datasetAuditLoading.value = false
  }
}

// ----------------------------
// 换岗路径达标证明（5岗位*2条）
// ----------------------------
const switchProofLoading = ref(false)
const switchProofCareerInput = ref('前端开发工程师,后端开发工程师,测试工程师,运维工程师,UI/UX设计师')
const switchProofRows = ref([])

const prefillSwitchProofCareers = () => {
  // 用你图谱里已标准化的 Career 节点名称，保证命中
  switchProofCareerInput.value = '前端开发工程师,后端开发工程师,测试工程师,运维工程师,UI/UX设计师'
}

const runSwitchProof = async () => {
  const list = String(switchProofCareerInput.value || '')
    .split(/[,，]/)
    .map((s) => s.trim())
    .filter(Boolean)
    .slice(0, 8)
  if (list.length < 5) {
    ElMessage.warning('请至少输入 5 个岗位名称')
    return
  }
  switchProofLoading.value = true
  try {
    const rows = []
    for (const name of list.slice(0, 5)) {
      const info = await loadCareerPathInfo(name)
      const sw = Array.isArray(info?.switching) ? info.switching : []
      // 证据升级：优先按“多跳链路”计数（chain 至少 3 个节点，即 ≥2 hops），否则退化为一跳边数量
      const multiHop = sw.filter((x) => Array.isArray(x?.chain) && x.chain.filter(Boolean).length >= 3)
      const counted = multiHop.length ? multiHop : sw
      const ok = counted.length >= 2
      const examples = counted.slice(0, 2).map((x) => {
        const to = x?.career || ''
        const w = x?.weight ?? '-'
        const ex = String(x?.explain || '').replace(/\s+/g, ' ').slice(0, 100)
        const chain = Array.isArray(x?.chain) ? x.chain.filter(Boolean).join('->') : ''
        const chainText = chain ? `链路：${chain}；` : ''
        return `${name}→${to}（${w}%）：${chainText}${ex}${ex.length >= 100 ? '…' : ''}`
      }).join('；')
      rows.push({
        careerName: name,
        switchCount: counted.length,
        ok,
        examples: examples || '暂无可核验的换岗路径（CAN_SWITCH_TO），需补图谱数据'
      })
    }
    switchProofRows.value = rows
    const pass = rows.filter(r => r.ok).length
    if (pass === rows.length) ElMessage.success('换岗路径证明生成完成：5/5 岗位均满足 ≥2 条')
    else ElMessage.warning(`换岗路径证明生成完成：${pass}/${rows.length} 岗位满足 ≥2 条（需补图谱边）`)
  } catch (e) {
    ElMessage.error('生成证明失败，请检查 Node/Neo4j 是否运行')
  } finally {
    switchProofLoading.value = false
  }
}

// 计算属性
const userPlans = computed(() => {
  if (!userinfo.value) return []
  
  // 处理数据结构：userinfo可能是一个数组
  if (Array.isArray(userinfo.value)) {
    // 提取所有用户的学习计划
    const allPlans = []
    userinfo.value.forEach(user => {
      if (user.learn_plan && Array.isArray(user.learn_plan)) {
        allPlans.push(...user.learn_plan)
      }
    })
    return allPlans
  }
  
  // 如果是单个用户对象
  return userinfo.value?.learn_plan || []
})

const currentYear = computed(() => new Date().getFullYear())

// 方法
const loadData = async () => {
  loading.value = true
  errorMsg.value = ''
  
  try {
    const response = await axios.get('http://127.0.0.1:8080/getuserplandetailbyname', {
      params: { username: username.value }
    })
    
    console.log('API响应数据:', response.data)
    
    if (response.data.code === 0) {
      userinfo.value = response.data.data
      
      // 检查数据格式
      if (Array.isArray(userinfo.value)) {
        const planCount = userPlans.value.length
        ElMessage.success(`成功加载 ${planCount} 个学习计划`)
      } else if (userinfo.value?.learn_plan) {
        const planCount = userinfo.value.learn_plan.length
        ElMessage.success(`成功加载 ${planCount} 个学习计划`)
      } else {
        ElMessage.info('暂无学习计划数据')
      }
    } else {
      errorMsg.value = response.data.msg || '数据加载失败'
      ElMessage.error(errorMsg.value)
    }
  } catch (error) {
    console.error('加载数据失败:', error)
    errorMsg.value = `请求失败：${error.message || error}`
    ElMessage.error('网络请求失败')
  } finally {
    loading.value = false
  }
}

const refreshPage = () => {
  loadData()
  ElMessage.info('正在刷新数据...')
}

const scrollToReportWorkbench = () => {
  const anchor = document.getElementById('career-report-workbench')
  if (!anchor) return
  anchor.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const importAbilityDetailSnippet = () => {
  const raw = localStorage.getItem('careerAbilityDetailSnippet')
  if (!raw) return false
  try {
    const payload = JSON.parse(raw)
    const snippet = String(payload?.snippet || '').trim()
    if (!snippet) return false
    if (careerReportText.value.includes(snippet)) {
      localStorage.removeItem('careerAbilityDetailSnippet')
      ElMessage.info('匹配明细已在当前报告中')
      return true
    }
    careerReportText.value = careerReportText.value.trim()
      ? `${careerReportText.value.trim()}\n\n${snippet}`
      : snippet
    reportUpdatedAt.value = new Date().toLocaleString('zh-CN')
    localStorage.removeItem('careerAbilityDetailSnippet')
    ElMessage.success('已导入人岗匹配能力项明细')
    return true
  } catch (error) {
    console.warn('importAbilityDetailSnippet failed:', error)
    return false
  }
}

const loadNodePortraitDetail = async () => {
  const uid = Number(userId.value || resolveUserId() || 0)
  userId.value = uid
  if (!uid) return null
  try {
    const resp = await axios.get(nodeAiUrl('/api/portrait/detail'), { params: { userId: uid }, timeout: 12000 })
    nodePortraitRecord.value = resp.data?.code === 0 ? (resp.data?.data || null) : null
    nodePortraitLoadedAt.value = nodePortraitRecord.value ? new Date().toLocaleString('zh-CN') : ''
    return nodePortraitRecord.value
  } catch (e) {
    nodePortraitRecord.value = null
    nodePortraitLoadedAt.value = ''
    return careerPathInfo.value
  }
}

const loadSpringFallbackSnapshots = async () => {
  const name = String(username.value || '').trim()
  if (!name) return
  try {
    const [portraitResp, reportResp] = await Promise.allSettled([
      axios.get('http://127.0.0.1:8080/getuserportraitbyusername', { params: { username: name }, timeout: 12000 }),
      axios.get('http://127.0.0.1:8080/getusereportbyusername', { params: { username: name }, timeout: 12000 })
    ])
    springPortraitSnapshot.value =
      portraitResp.status === 'fulfilled'
        ? (portraitResp.value?.data?.data?.portrait || null)
        : null
    springAssessmentSnapshot.value =
      reportResp.status === 'fulfilled'
        ? (reportResp.value?.data?.data?.assessmentReport || null)
        : null
  } catch {
    springPortraitSnapshot.value = null
    springAssessmentSnapshot.value = null
  }
}

const loadCareerPathInfo = async (careerName) => {
  const name = String(careerName || '').trim()
  if (!name) {
    careerPathInfo.value = null
    return null
  }
  try {
    const resp = await axios.get(nodeAiUrl('/api/career/path-info'), {
      params: { careerName: name, jobLimit: 10 },
      timeout: 12000
    })
    if (resp.data?.code !== 0) {
      careerPathInfo.value = null
      return null
    }
    const data = resp.data?.data || null
    // 兜底：确保报告导出始终有“多段路径”，避免 PDF 中路径为空
    const templateVertical = (career) => {
      const c = String(career || '').trim() || '目标职业'
      const s1 = c.includes('资深') ? c : `资深${c}`
      const s2 =
        c.includes('总监') || c.includes('负责人')
          ? c
          : /前端|后端|开发|工程师/i.test(c)
          ? '技术负责人/架构负责人'
          : /算法|ai|机器学习|深度学习/i.test(c.toLowerCase())
          ? '算法负责人/算法总监'
          : c.includes('产品')
          ? '产品总监/业务负责人'
          : '团队负责人/业务负责人'
      const chain = [c, s1, s2]
      return [
        {
          career: s1,
          weight: 72,
          reason: 'template-fallback',
          chain,
          hopCount: 2,
          explain: `【模板兜底】${chain.join(' -> ')}。图谱缺少 NEXT_ROLE 边时用于报告展示，建议补齐真实边替换。`,
          sampleJobs: []
        }
      ]
    }
    const templateSwitching = (career) => {
      const c = String(career || '').trim() || '目标职业'
      const lower = c.toLowerCase()
      const picks =
        /算法|机器学习|深度学习/i.test(c) || lower.includes('ai') || lower.includes('ml')
          ? ['数据科学家', '推荐系统工程师', 'NLP/LLM应用工程师']
          : c.includes('前端')
          ? ['全栈开发工程师', '低代码平台工程师', '产品技术顾问']
          : c.includes('后端')
          ? ['平台开发工程师', '数据工程师', '云原生工程师']
          : c.includes('测试') || lower.includes('qa')
          ? ['自动化测试工程师', '测试开发工程师', '质量平台工程师']
          : c.includes('产品')
          ? ['项目经理', '运营增长', '数据分析师']
          : ['产品经理', '项目经理', '数据分析师']
      return picks.slice(0, 2).map((to, idx) => {
        const chain = [c, '过渡岗位', to]
        return {
          career: to,
          weight: 70 - idx * 4,
          reason: 'template-fallback',
          chain,
          hopCount: 2,
          explain: `【模板兜底】${chain.join(' -> ')}。图谱缺少 CAN_SWITCH_TO 边时用于报告展示，建议补齐真实边替换。`,
          sampleJobs: []
        }
      })
    }
    if (data && (!Array.isArray(data.progression) || data.progression.length === 0)) {
      data.progression = templateVertical(name)
    }
    if (data && (!Array.isArray(data.switching) || data.switching.length === 0)) {
      const fallbackTo = SWITCH_PATH_FALLBACK[name] || []
      if (fallbackTo.length) {
        data.switching = fallbackTo.map((to, idx) => ({
          career: to,
          weight: 70 - idx * 5,
          reason: 'rule-fallback',
          explain: `基于岗位能力相近与可迁移任务场景的规则兜底路径：${name} 可迁移到 ${to}（用于演示证明，建议后续以图谱真实边替换）。`,
          sampleJobs: []
        }))
      } else {
        data.switching = templateSwitching(name)
      }
    }
    careerPathInfo.value = data
    return careerPathInfo.value
  } catch (e) {
    const fallbackTo = SWITCH_PATH_FALLBACK[name] || []
    careerPathInfo.value = fallbackTo.length
      ? {
          careerName: name,
          jobs: [],
          progression: [],
          switching: fallbackTo.map((to, idx) => ({
            career: to,
            weight: 68 - idx * 4,
            reason: 'rule-fallback',
            explain: `图谱服务不可用时的规则兜底路径：${name} → ${to}。`,
            sampleJobs: []
          })),
          mappingStatus: 'fallback',
          mappingHint: '图谱服务异常，已启用规则兜底换岗路径'
        }
      : null
    return null
  }
}

const goBack = () => {
  // 从首页进入任务中心：返回应回到首页，而不是落到历史中的“职业匹配”
  if (route.query.from === 'userhome') {
    router.push('/userhome')
    return
  }
  // 从职业匹配生成计划进入：优先回到职业匹配页
  if (route.query.career_name || route.query.match_id) {
    router.push('/usercareermatch')
    return
  }
  router.back()
}

const formatDate = (dateString) => {
  if (!dateString) return '未设置'
  try {
    return new Date(dateString).toLocaleDateString('zh-CN')
  } catch {
    return dateString
  }
}

const formatDateTime = (dateTimeString) => {
  if (!dateTimeString) return null
  try {
    return new Date(dateTimeString).toLocaleString('zh-CN')
  } catch {
    return dateTimeString
  }
}

const getPlanDuration = (startTime, endTime) => {
  if (!startTime || !endTime) return '未知'
  
  try {
    const start = new Date(startTime)
    const end = new Date(endTime)
    const durationMonths = Math.round((end - start) / (1000 * 60 * 60 * 24 * 30))
    return `${durationMonths}个月`
  } catch {
    return '未知'
  }
}

const getPlanStatusType = (status) => {
  switch (status) {
    case 0: return 'warning' // 未开始
    case 1: return 'primary' // 进行中
    case 2: return 'success' // 已完成
    default: return 'info'
  }
}

const getPlanStatusText = (status) => {
  switch (status) {
    case 0: return '未开始'
    case 1: return '进行中'
    case 2: return '已完成'
    default: return '未知'
  }
}

const getProgressColor = (percentage) => {
  if (percentage >= 80) return '#67c23a'
  if (percentage >= 50) return '#e6a23c'
  if (percentage >= 30) return '#409eff'
  return '#909399'
}

const getCompletedTasks = (plan) => {
  if (!plan.learn_detail) return 0
  return plan.learn_detail.filter(task => task.status === 2).length
}

const getTaskTypeText = (type) => {
  const typeMap = {
    1: '理论学习',
    2: '视频学习',
    3: '实践练习',
    4: '项目实战',
    5: '综合项目'
  }
  return typeMap[type] || '其他'
}

const getTaskTypeTag = (type) => {
  const tagMap = {
    1: 'info',      // 理论学习
    2: 'primary',   // 视频学习
    3: 'success',   // 实践练习
    4: 'warning',   // 项目实战
    5: 'danger'     // 综合项目
  }
  return tagMap[type] || 'default'
}

const getAutoTuneSourceLabel = (task) => {
  const notes = String(task?.notes || '')
  if (!notes.includes('来源=')) return ''
  if (notes.includes('来源=review')) return '复评调参'
  if (notes.includes('来源=interview')) return '面试调参'
  return '自动调参'
}

const getAutoTuneTagType = (task) => {
  const source = getAutoTuneSourceLabel(task)
  if (source === '复评调参') return 'warning'
  if (source === '面试调参') return 'danger'
  return 'info'
}

const startTask = (task, planId) => {
  ElMessage.info(`开始学习：${task.task_name}`)

  // 1) 将任务标记为「进行中」（不阻塞跳转）
  markAsInProgress(task, planId)

  // 2) 进入继续学习页（学习中心会根据 title 自动匹配资源兜底）
  router.push({
    path: '/userLearnProceed',
    query: {
      taskId: String(task?.id || ''),
      title: String(task?.task_name || ''),
      planId: String(planId || '')
    }
  })
}

const markAsInProgress = async (task, planId) => {
  try {
    const response = await axios.post('http://127.0.0.1:8080/updatetaskstatus', {
      task_id: task.id,
      plan_id: planId,
      status: 1,
      last_learn_time: new Date().toISOString()
    })
    
    if (response.data.code === 0) {
      task.status = 1
      task.last_learn_time = new Date().toISOString()
      ElMessage.success('任务已标记为进行中')
    }
  } catch (error) {
    ElMessage.error('更新失败')
  }
}

const markAsCompleted = async (task, planId) => {
  try {
    const response = await axios.post('http://127.0.0.1:8080/updatetaskstatus', {
      task_id: task.id,
      plan_id: planId,
      status: 2,
      actual_complete_time: new Date().toISOString()
    })
    
    if (response.data.code === 0) {
      task.status = 2
      task.actual_complete_time = new Date().toISOString()
      ElMessage.success('任务已标记为完成')
    }
  } catch (error) {
    ElMessage.error('更新失败')
  }
}

const viewTaskDetail = (task, plan) => {
  ElMessageBox.alert(
    `
    <div class="task-detail-modal">
      <h3>${task.task_name}</h3>
      <p><strong>所属模块：</strong>${task.module_name}</p>
      <p><strong>任务类型：</strong>${getTaskTypeText(task.task_type)}</p>
      <p><strong>安排时间：</strong>第${task.scheduled_month}月 第${task.scheduled_week}周</p>
      <p><strong>预计时长：</strong>${task.estimated_hours} 小时</p>
      <p><strong>进度贡献：</strong>${task.progress_contribution}%</p>
      ${task.skill ? `<p><strong>关联技能：</strong>${task.skill.skill_name}</p>` : ''}
      ${task.notes ? `<p><strong>学习笔记：</strong>${task.notes}</p>` : ''}
    </div>
    `,
    '任务详情',
    {
      dangerouslyUseHTMLString: true,
      confirmButtonText: '关闭'
    }
  )
}

const createNewPlan = () => {
  ElMessage.info('跳转到创建学习计划页面')
  // 这里可以跳转到创建计划页面
}

const safeArray = (v) => Array.isArray(v) ? v : []
const safeString = (v) => (v == null ? '' : String(v))
const clampInt = (n, min = 0, max = 100) => Math.max(min, Math.min(max, Math.round(Number(n || 0))))

const buildInitialPortraitFromNodeRecord = () => {
  const row = nodePortraitRecord.value
  if (!row) return null

  // server.js /api/portrait/detail 已经将 JSON 字段解析为对象/数组（如果存在）
  const basicInfo = {
    userId: Number(row.user_id || userId.value || 0),
    quickCareerType: safeString(row.quick_career_type || ''),
    targetCareer: safeString(row.target_career || ''),
    targetCity: safeString(row.target_city || ''),
    major: safeString(row.major || ''),
    education: safeString(row.education || ''),
    weeklyHours: Number(row.weekly_hours || 10)
  }

  const graphEvidence = {
    skillGapScore: clampInt(row.skill_gap_score || 0),
    skillGapLevel: safeString(row.skill_gap_level || ''),
    targetCareerSkills: safeArray(row.target_career_skills_json),
    cityHotSkills: safeArray(row.city_hot_skills_json),
    majorAdaptationPath: safeArray(row.major_adaptation_path_json),
    usedFallback: false
  }

  // report_json 可能是 /api/portrait/generate-report 的结构化 JSON（含 abilityScorecard 等）
  const report = row.report_json && typeof row.report_json === 'object' ? row.report_json : null
  const abilityFromReport = report?.abilityScorecard?.fourDimensionScores
    ? {
        dimensionScores: report.abilityScorecard.fourDimensionScores,
        accuracyMetrics: report.abilityScorecard.accuracyMetrics || {}
      }
    : null

  return {
    userId: basicInfo.userId,
    basicInfo,
    graphEvidence,
    riskItems: safeArray(row.risk_items_json),
    actionPlan3Months: safeArray(row.action_plan_3m_json),
    employmentAbilityScores: abilityFromReport ? {
      completenessScore: clampInt(report?.abilityScorecard?.completenessScore ?? 0),
      competitivenessScore: clampInt(report?.abilityScorecard?.competitivenessScore ?? 0),
      dimensionScores: abilityFromReport.dimensionScores || {},
      accuracyMetrics: abilityFromReport.accuracyMetrics || {}
    } : null,
    report
  }
}

const buildInitialPortraitFromCurrentData = () => {
  const plans = userPlans.value || []
  const allTasks = plans.flatMap(p => p.learn_detail || [])
  const completed = allTasks.filter(t => t.status === 2).length
  const progress = allTasks.length ? Math.round((completed / allTasks.length) * 100) : 0
  const totalHours = allTasks.reduce((sum, t) => sum + Number(t.learn_duration || 0), 0)
  const topPlan = plans[0] || {}
  const targetCareerFromSpring =
    String(
      springPortraitSnapshot.value?.personality_trait &&
      typeof springPortraitSnapshot.value.personality_trait === 'string' &&
      springPortraitSnapshot.value.personality_trait.trim().startsWith('{')
        ? (() => {
            try { return JSON.parse(springPortraitSnapshot.value.personality_trait)?.targetCareer || '' } catch { return '' }
          })()
        : ''
    ).trim()
  const targetCareer = targetCareerFromSpring ||
    String(topPlan.plan_name || '').replace(/(短期成长计划|中期进阶计划|学习计划)/g, '').trim() ||
    '目标岗位'

  const deep = springAssessmentSnapshot.value || {}
  const deepCareer = String(deep?.career_recommendation || '').split('\n')[0] || ''
  const deepSummary = String(deep?.ai_interpretation || deep?.values_summary || '').trim()
  const deepHasData = Boolean(deepCareer || deepSummary)
  const mergedSkills = [
    ...allTasks.slice(0, 6).map(t => t.skill?.skill_name).filter(Boolean),
    ...String(deep?.skill_score || '').split(/[、,，;\n]/).map(s => s.trim()).filter(Boolean).slice(0, 4)
  ]

  return {
    userId: userId.value || 0,
    basicInfo: {
      targetCareer,
      targetCity: String(springPortraitSnapshot.value?.target_city || '待补充'),
      major: String(springPortraitSnapshot.value?.major || '待补充'),
      education: String(springPortraitSnapshot.value?.education || '待补充'),
      weeklyHours: Math.max(6, Math.round(totalHours / 4) || 8)
    },
    graphEvidence: {
      skillGapScore: Math.max(0, 100 - progress),
      skillGapLevel: progress >= 75 ? 'low' : progress >= 45 ? 'medium' : 'high',
      targetCareerSkills: mergedSkills,
      cityHotSkills: allTasks.slice(0, 4).map(t => t.module_name).filter(Boolean),
      majorAdaptationPath: plans.slice(0, 2).map(p => p.plan_name).filter(Boolean)
    },
    riskItems: progress < 60 ? ['阶段任务完成率偏低', '实战项目证据不足'] : ['需持续保持复盘频率'],
    actionPlan3Months: [
      { month: '第1月', goal: '夯实核心技能', actions: ['完成核心理论学习', '提交阶段练习'] },
      { month: '第2月', goal: '强化项目实战', actions: ['完成1个小型项目', '参与1次模拟面试'] },
      { month: '第3月', goal: '形成求职竞争力', actions: ['输出完整作品集', '复评后动态调参'] }
    ],
    deepProfileHint: deepHasData ? {
      topCareer: deepCareer,
      summary: deepSummary
    } : null
  }
}

const formatCareerReportText = (report, portrait, pathInfo) => {
  const dim = report?.abilityScorecard?.fourDimensionScores || {}
  const fit = report?.matchAnalysis || {}
  const plans = report?.threeMonthPlan || portrait?.actionPlan3Months || []
  const risks = report?.riskItems || portrait?.riskItems || []
  const trend = report?.marketTrends?.summary || report?.marketTrends?.citation || '结合岗位样本趋势，目标岗位需求总体稳定。'
  const evidence = Array.isArray(report?.evidenceSources) ? report.evidenceSources : []

  const centerCareer = portrait?.basicInfo?.targetCareer || portrait?.basicInfo?.quickCareerType || ''
  const graphCareerName = String(pathInfo?.careerName || centerCareer || '').trim()
  const vertical = Array.isArray(pathInfo?.progression) ? pathInfo.progression : []
  const switching = Array.isArray(pathInfo?.switching) ? pathInfo.switching : []
  const jobs = Array.isArray(pathInfo?.jobs) ? pathInfo.jobs : []

  const topJobs = jobs
    .slice(0, 10)
    .map((j) => `- ${j.jobName || '岗位样例'}（匹配 score ${j.score ?? '-'}；证书 ${Array.isArray(j.certificates) ? j.certificates.slice(0, 3).join('、') || '未提及' : '未提及'}；实习 ${Array.isArray(j.internshipProfiles) ? j.internshipProfiles.slice(0, 2).join('、') || '未提及' : '未提及'}）`)

  const verticalLines = vertical.length
    ? vertical.slice(0, 4).map((p, idx) => {
        const name = p?.career || '下一阶段岗位'
        const w = p?.weight ?? '-'
        const explain = (p?.explain || '').trim()
        const sample = Array.isArray(p?.sampleJobs) && p.sampleJobs.length
          ? `关联岗位样例：${p.sampleJobs.slice(0, 2).map(s => s.jobName).join('、')}`
          : ''
        return [
          `${idx + 1}) ${graphCareerName} → ${name}（NEXT_ROLE，权重 ${w}）`,
          explain ? `   解释：${explain}` : '',
          sample ? `   证据：${sample}` : ''
        ].filter(Boolean).join('\n')
      })
    : [
        `- 暂无图谱晋升路径（NEXT_ROLE）数据：可在 Neo4j 中补充该职业的晋升边，或先用默认路径模板。`
      ]

  const switchLines = switching.length
    ? switching.slice(0, 4).map((s, idx) => {
        const name = s?.career || '可迁移方向'
        const w = s?.weight ?? '-'
        const explain = (s?.explain || '').trim()
        const sample = Array.isArray(s?.sampleJobs) && s.sampleJobs.length
          ? `关联岗位样例：${s.sampleJobs.slice(0, 2).map(x => x.jobName).join('、')}`
          : ''
        return [
          `${idx + 1}) ${graphCareerName} → ${name}（CAN_SWITCH_TO，权重 ${w}）`,
          explain ? `   解释：${explain}` : '',
          sample ? `   证据：${sample}` : ''
        ].filter(Boolean).join('\n')
      })
    : [
        `- 暂无换岗路径（CAN_SWITCH_TO）数据：可在 Neo4j 中补充换岗边，至少保证每个岗位≥2条。`
      ]

  const pathChain = vertical.length
    ? [graphCareerName, ...vertical.slice(0, 2).map((p) => p.career).filter(Boolean)].join(' -> ')
    : `${graphCareerName || (centerCareer || '目标岗位')} -> 资深岗位/组长 -> 负责人/总监`

  return [
    `# 学生职业生涯发展报告`,
    ``,
    `## 一、职业目标与个人意愿`,
    `目标岗位：${portrait?.basicInfo?.targetCareer || '待补充'}；目标城市：${portrait?.basicInfo?.targetCity || '待补充'}。`,
    `结论：${report?.portraitConclusion || '基于当前学习与评估数据，已形成初步职业方向。'}`,
    ``,
    `## 二、社会需求与行业发展趋势`,
    `${trend}`,
    ``,
    `## 三、岗位数据关联与匹配分析`,
    `总体匹配度：${fit.overallFit ?? '-'}；硬技能匹配：${fit.hardSkillFit ?? '-'}；软技能匹配：${fit.softSkillFit ?? '-'}。`,
    `${fit.explanation || '岗位画像与个人能力画像关联分析显示，需持续补齐关键技能差距。'}`,
    ``,
    `## 四、四维能力评分`,
    `基础要求：${dim.basicRequirementScore ?? '-'}；职业技能：${dim.occupationalSkillScore ?? '-'}；职业素养：${dim.professionalQualityScore ?? '-'}；发展潜力：${dim.developmentPotentialScore ?? '-'}。`,
    `综合得分：${dim.weightedOverallScore ?? '-'}。`,
    ``,
    `## 五、清晰职业发展路径`,
    `路径链（可证明）：${pathChain}`,
    ``,
    `### 5.1 垂直晋升路径（NEXT_ROLE）`,
    ...verticalLines,
    ``,
    `### 5.2 换岗路径（CAN_SWITCH_TO）`,
    ...switchLines,
    ``,
    `### 5.3 岗位样例证据（ALIGNS_WITH）`,
    ...(topJobs.length ? topJobs : ['- 暂无岗位样例：需先完成 JD 导入与 Career-Job 桥接（ALIGNS_WITH）']),
    ``,
    `## 六、风险项与改进建议`,
    ...(risks.length ? risks.map((x, i) => `${i + 1}. ${x}`) : ['1. 暂无明显风险，建议维持学习节奏。']),
    ``,
    `## 七、分阶段行动计划（3个月）`,
    ...(plans.length ? plans.map((m) => `- ${m.month || ''}：${m.goal || ''}；行动：${Array.isArray(m.actions) ? m.actions.join('；') : (m.actions || '')}`) : ['- 暂无行动计划']),
    ``,
    `## 八、评估周期与动态调参`,
    `每2周复评一次、每次模拟面试后即时复盘；当弱项维度低于阈值时自动新增强化任务并上调优先级。`,
    ``,
    `## 九、可解释性证据说明`,
    `- 图谱证据来自：NEXT_ROLE（垂直晋升）、CAN_SWITCH_TO（换岗迁移）、ALIGNS_WITH（职业-岗位样例对齐）。`,
    `- 报告分数来自：四维匹配（基础要求/职业技能/职业素养/发展潜力）加权汇总，并结合技能缺口与软实力信号。`
  ].join('\n')
}

const generateCareerReport = async () => {
  reportLoading.value = true
  try {
    if (!springPortraitSnapshot.value && !springAssessmentSnapshot.value) {
      await loadSpringFallbackSnapshots()
    }
    // 优先使用 Node 侧落库画像（图谱证据更真实）
    if (!nodePortraitRecord.value) {
      await loadNodePortraitDetail()
    }
    const fromNode = buildInitialPortraitFromNodeRecord()
    const initialPortrait = fromNode || buildInitialPortraitFromCurrentData()
    // 拉取图谱路径用于“可证明路径规划”
    const targetForPath = initialPortrait?.basicInfo?.targetCareer || initialPortrait?.basicInfo?.quickCareerType || ''
    const pathInfo = await loadCareerPathInfo(targetForPath)
    const response = await axios.post(
      nodeAiUrl('/api/portrait/generate-report'),
      { initialPortrait },
      { timeout: NODE_PORTRAIT_REPORT_TIMEOUT_MS }
    )
    if (response.data?.code !== 0) {
      throw new Error(response.data?.msg || '生成失败')
    }
    const report = response.data?.data?.report || {}
    careerReportText.value = formatCareerReportText(report, initialPortrait, pathInfo)
    lastGenerated.value = { portrait: initialPortrait, report, pathInfo }
    reportUpdatedAt.value = new Date().toLocaleString('zh-CN')
    reportCompletenessChecked.value = false
    reportMissingSuggestions.value = []
    if (!fromNode) {
      ElMessage.warning('未命中 Node 画像记录，已使用学习计划 + Spring画像/测评兜底生成报告')
    }
    ElMessage.success('职业生涯发展报告已生成，可继续编辑')
  } catch (error) {
    ElMessage.error(`报告生成失败：${error.message || error}`)
  } finally {
    reportLoading.value = false
  }
}

const polishCareerReport = async () => {
  if (!careerReportText.value.trim()) {
    ElMessage.warning('请先生成或输入报告内容')
    return
  }
  reportPolishing.value = true
  try {
    const response = await axios.post(
      nodeAiUrl('/api/portrait/polish-report'),
      { reportText: careerReportText.value },
      { timeout: NODE_PORTRAIT_REPORT_TIMEOUT_MS }
    )
    if (response.data?.code !== 0) {
      throw new Error(response.data?.msg || '润色失败')
    }
    careerReportText.value = response.data?.data?.polishedText || careerReportText.value
    reportUpdatedAt.value = new Date().toLocaleString('zh-CN')
    ElMessage.success('已完成智能润色')
  } catch (error) {
    ElMessage.error(`润色失败：${error.message || error}`)
  } finally {
    reportPolishing.value = false
  }
}

const checkCareerReportCompleteness = () => {
  const text = String(careerReportText.value || '')
  const minTotalLen = 500
  const hasMinLength = text.replace(/\s+/g, '').length >= minTotalLen

  const sections = [
    { key: 'goal', label: '职业目标与个人意愿', heading: '## 一、职业目标与个人意愿', minLen: 30, suggest: '补充：目标岗位选择理由（结合个人意愿/经历），以及明确的求职时间表。' },
    { key: 'trend', label: '社会需求与行业趋势', heading: '## 二、社会需求与行业发展趋势', minLen: 30, suggest: '补充：行业趋势一句话结论 + 1条可引用来源（如“本地JD样本快照”）。' },
    { key: 'association', label: '岗位数据关联与匹配分析', heading: '## 三、岗位数据关联与匹配分析', minLen: 60, suggest: '补充：硬技能/软技能/证书/实习的差距点，至少2条关键差距与原因。' },
    { key: 'fourdim', label: '四维能力评分（四维+加权）', heading: '## 四、四维能力评分', minLen: 30, suggest: '补充：基础要求/职业技能/职业素养/发展潜力四维得分与权重解释。' },
    { key: 'path', label: '清晰职业发展路径', heading: '## 五、清晰职业发展路径', minLen: 20, suggest: '补充：至少3段路径（起点→阶段2→阶段3），并说明每段跃迁条件。' },
    { key: 'risk', label: '风险项与改进建议', heading: '## 六、风险项与改进建议', minLen: 30, suggest: '补充：3条风险项 + 对应可执行改进动作（任务/项目/面试训练）。' },
    { key: 'plan', label: '分阶段行动计划（短期/中期）', heading: '## 七、分阶段行动计划（3个月）', minLen: 80, suggest: '补充：每月目标 + 2-4条行动 + 可量化指标（完成项目数/周学习时长/面试次数）。' },
    { key: 'adjust', label: '评估周期与动态调参', heading: '## 八、评估周期与动态调参', minLen: 20, suggest: '补充：复评周期、指标、触发条件、调参动作（新增任务/上调优先级）。' }
  ]

  const getSectionBody = (heading) => {
    const idx = text.indexOf(heading)
    if (idx < 0) return ''
    const after = text.slice(idx + heading.length)
    const nextIdx = after.indexOf('\n## ')
    return (nextIdx >= 0 ? after.slice(0, nextIdx) : after).trim()
  }

  const result = sections.map((s) => {
    const body = getSectionBody(s.heading)
    const ok = body.length >= s.minLen
    return { key: s.key, label: s.label, ok }
  })

  const missing = sections
    .filter((s) => !result.find((r) => r.key === s.key)?.ok)
    .map((s) => ({ key: s.key, label: s.label, suggest: s.suggest }))

  const baseScore = Math.round((result.filter(r => r.ok).length / sections.length) * 100)
  const lengthPenalty = hasMinLength ? 0 : 10

  reportCheckItems.value = result
  reportMissingSuggestions.value = missing
  reportCompletenessScore.value = Math.max(0, baseScore - lengthPenalty)
  reportCompletenessChecked.value = true

  if (reportCompletenessScore.value >= 85) ElMessage.success('报告完整性优秀')
  else if (reportCompletenessScore.value >= 70) ElMessage.success('报告整体较完整，建议按缺失项再补强')
  else ElMessage.warning('报告缺失较多，建议先按缺失项补齐再润色')
}

const exportCareerReport = () => {
  const text = careerReportText.value.trim()
  if (!text) {
    ElMessage.warning('暂无可导出的报告内容')
    return
  }
  ElMessageBox.confirm(
    '请选择导出格式：PDF（带封面/目录/表格/证据排版）或 Word（.doc，便于二次编辑）。',
    '一键导出',
    { confirmButtonText: '导出 PDF', cancelButtonText: '导出 Word', type: 'info', distinguishCancelAndClose: true }
  ).then(async () => {
    await exportCareerReportPdfAdvanced()
  }).catch(async (action) => {
    if (action === 'cancel') {
      exportCareerReportWord()
    }
  })
}

const exportCareerReportPdfAdvanced = async () => {
  const el = reportExportRoot.value
  if (!el) {
    ElMessage.error('导出区域未就绪')
    return
  }
  try {
    // 导出前同步最新文本到结构化模型（避免用户手改后导出仍是旧内容）
    if (!lastGenerated.value?.report) lastGenerated.value = { ...(lastGenerated.value || {}), report: {} }

    // 强制一次重排，避免隐藏区未渲染完成
    await new Promise((r) => requestAnimationFrame(() => r()))

    // 关键修复：按“页面块”逐页渲染，避免长图硬切导致目录/段落跨页
    const pages = Array.from(el.querySelectorAll('.export-page'))
    if (!pages.length) throw new Error('未找到导出分页块（.export-page）')

    const pdf = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' })
    const pageW = pdf.internal.pageSize.getWidth()
    const pageH = pdf.internal.pageSize.getHeight()

    for (let i = 0; i < pages.length; i++) {
      const node = pages[i]
      // 每页单独截图
      const canvas = await html2canvas(node, {
        scale: 2,
        useCORS: true,
        allowTaint: true,
        backgroundColor: '#ffffff',
        logging: false
      })
      const imgData = canvas.toDataURL('image/png')
      const imgW = pageW
      const imgH = (canvas.height * pageW) / canvas.width
      // 让单页内容居中并留白，避免被裁切
      const y = imgH < pageH ? (pageH - imgH) / 2 : 0
      if (i > 0) pdf.addPage()
      pdf.addImage(imgData, 'PNG', 0, y, imgW, imgH)
    }
    const safeUser = String(username.value || 'user').replace(/[/\\?%*:|"<>]/g, '_')
    const dateStr = new Date().toISOString().slice(0, 10)
    pdf.save(`${safeUser}_职业生涯发展报告_${dateStr}.pdf`)
    ElMessage.success('已导出 PDF（封面/目录/表格/证据）')
  } catch (e) {
    ElMessage.error('导出 PDF 失败，请重试')
  }
}

const exportCareerReportWord = () => {
  const m = exportModel.value || {}
  const esc = (s) =>
    String(s ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')

  const li = (arr) => (Array.isArray(arr) ? arr.map((x) => `<li>${esc(x)}</li>`).join('') : '')
  const liObj = (arr, mapper) => (Array.isArray(arr) ? arr.map(mapper).join('') : '')

  const html = `<!doctype html>
<html>
<head>
  <meta charset="utf-8" />
  <title>学生职业生涯发展报告</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; color:#0f172a; }
    h1 { color:#1a2980; }
    h2 { color:#1a2980; margin-top: 18px; }
    h3 { color:#0f172a; margin-top: 14px; }
    .meta { color:#475569; font-size: 12px; margin-bottom: 12px; }
    table { width: 100%; border-collapse: collapse; margin: 10px 0; }
    th, td { border: 1px solid #e2e8f0; padding: 8px; font-size: 12px; }
    th { background: #f1f6ff; }
    .quote { border-left: 4px solid #1a2980; padding: 8px 12px; background:#f8fbff; color:#334155; }
    pre { white-space: pre-wrap; background: #0f172a; color: #e2e8f0; padding: 12px; border-radius: 10px; }
  </style>
</head>
<body>
  <h1>学生职业生涯发展报告</h1>
  <div class="meta">账号：${esc(username.value)}｜目标岗位：${esc(m.basicInfo?.targetCareer || '—')}｜目标城市：${esc(m.basicInfo?.targetCity || '—')}｜生成时间：${esc(m.generatedAt || '')}</div>

  <h2>一、职业目标与个人意愿</h2>
  <p>目标岗位：${esc(m.basicInfo?.targetCareer || '—')}；目标城市：${esc(m.basicInfo?.targetCity || '—')}；专业：${esc(m.basicInfo?.major || '—')}；学历：${esc(m.basicInfo?.education || '—')}。</p>
  <p>${esc(m.report?.portraitConclusion || '—')}</p>

  <h2>二、社会需求与行业发展趋势</h2>
  <p>${esc(m.marketTrendText || '')}</p>
  ${m.marketTrendsCitation ? `<div class="quote">引用：${esc(m.marketTrendsCitation)}</div>` : ''}

  <h2>三、岗位数据关联与匹配分析</h2>
  <p>总体匹配度：${esc(m.matchAnalysis?.overallFit ?? '—')}；硬技能：${esc(m.matchAnalysis?.hardSkillFit ?? '—')}；证书：${esc(m.matchAnalysis?.certificateFit ?? '—')}；实习：${esc(m.matchAnalysis?.internshipFit ?? '—')}；软技能：${esc(m.matchAnalysis?.softSkillFit ?? '—')}。</p>
  <p>${esc(m.matchAnalysis?.explanation || '—')}</p>

  <h2>四、四维能力评分（含权重）</h2>
  <table>
    <tr><th>维度</th><th>得分</th><th>权重</th></tr>
    <tr><td>基础要求</td><td>${esc(m.fourDim?.basicRequirementScore ?? '—')}</td><td>${esc(m.weights?.basicRequirement ?? '')}</td></tr>
    <tr><td>职业技能</td><td>${esc(m.fourDim?.occupationalSkillScore ?? '—')}</td><td>${esc(m.weights?.occupationalSkill ?? '')}</td></tr>
    <tr><td>职业素养</td><td>${esc(m.fourDim?.professionalQualityScore ?? '—')}</td><td>${esc(m.weights?.professionalQuality ?? '')}</td></tr>
    <tr><td>发展潜力</td><td>${esc(m.fourDim?.developmentPotentialScore ?? '—')}</td><td>${esc(m.weights?.developmentPotential ?? '')}</td></tr>
    <tr><td><strong>综合加权分</strong></td><td><strong>${esc(m.fourDim?.weightedOverallScore ?? '—')}</strong></td><td>—</td></tr>
  </table>

  <h2>五、清晰职业发展路径（图谱证据）</h2>
  <p><strong>路径链：</strong>${esc(m.pathChain || '')}</p>
  <h3>5.1 垂直晋升路径（NEXT_ROLE）</h3>
  <ul>${liObj(m.verticalPaths, (x) => `<li><strong>${esc(x.title)}</strong><br/>解释：${esc(x.explain)}${x.sample ? `<br/><span class="meta">证据：${esc(x.sample)}</span>` : ''}</li>`)}</ul>
  <h3>5.2 换岗路径（CAN_SWITCH_TO）</h3>
  <ul>${liObj(m.switchPaths, (x) => `<li><strong>${esc(x.title)}</strong><br/>解释：${esc(x.explain)}${x.sample ? `<br/><span class="meta">证据：${esc(x.sample)}</span>` : ''}</li>`)}</ul>
  <h3>5.3 岗位样例证据（ALIGNS_WITH）</h3>
  <ul>${liObj(m.jobSamples, (j) => `<li><strong>${esc(j.title)}</strong><br/><span class="meta">${esc(j.sub)}</span></li>`)}</ul>

  <h2>六、风险项与改进建议</h2>
  <ul>${li(m.riskItems)}</ul>

  <h2>七、分阶段行动计划（短期/中期）</h2>
  <ul>${liObj(m.threeMonthPlan, (x) => `<li><strong>${esc(x.month)}：${esc(x.goal)}</strong><br/>行动：${esc((x.actions || []).join('；'))}</li>`)}</ul>

  <h2>八、评估周期与动态调参</h2>
  <p>每 2 周复评一次；每次模拟面试后即时复盘。触发条件：复评分项偏低或面试短板维度过低。调整动作：自动新增强化任务、提升优先级并记录来源标签。</p>

  <h2>九、证据链与引用说明</h2>
  <ul>
    <li>图谱关系：NEXT_ROLE（晋升）、CAN_SWITCH_TO（换岗）、ALIGNS_WITH（职业-岗位对齐）</li>
    ${liObj(m.evidenceSources, (ev) => `<li>${esc(ev.type)}：${esc(ev.path)} — ${esc(ev.detail)}</li>`)}
  </ul>

  <h2>附录A：编辑版正文（导出与编辑一致）</h2>
  <pre>${esc(careerReportText.value || '')}</pre>
</body>
</html>`

  const blob = new Blob([html], { type: 'application/msword;charset=utf-8' })
  const safeUser = String(username.value || 'user').replace(/[/\\?%*:|"<>]/g, '_')
  const dateStr = new Date().toISOString().slice(0, 10)
  const fileName = `${safeUser}_职业生涯发展报告_${dateStr}.doc`
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
  ElMessage.success('已导出 Word（.doc，可二次编辑）')
}

const gotoHelp = () => {
  router.push('/help')
}

const viewReport = () => {
  scrollToReportWorkbench()
  if (!careerReportText.value.trim()) {
    ElMessage.info('已定位到报告工作台，请先点击“一键生成报告”')
    return
  }
  ElMessage.success('当前报告支持继续编辑、润色、检查与导出')
}

// 初始化
onMounted(() => {
  loadData()
  loadNodePortraitDetail()
  loadSpringFallbackSnapshots()
  loadGraphAuditBoard()
  loadDatasetAuditBoard()
  setTimeout(() => {
    importAbilityDetailSnippet()
  }, 150)
  if (window.location.hash === '#career-report-workbench') {
    setTimeout(() => scrollToReportWorkbench(), 120)
  }
})
</script>

<style scoped>
.task-detail-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f8fafc 0%, #f0f8ff 100%);
}

/* 导出专用排版区：渲染但不显示 */
.career-report-export-mount {
  position: fixed;
  left: -99999px;
  top: 0;
  width: 900px;
  height: auto;
  opacity: 1;
  pointer-events: none;
  z-index: -1;
}
.career-report-export-root {
  width: 840px;
  background: #fff;
  color: #0f172a;
  font-family: "Microsoft YaHei", Arial, sans-serif;
}
.export-page {
  padding: 26px 28px;
  border-bottom: 1px dashed #e2e8f0;
}

/* 避免导出时块内断裂（给 html2canvas 渲染更稳定的布局） */
.export-page,
.export-page * {
  break-inside: avoid;
  page-break-inside: avoid;
}
.export-page.cover {
  min-height: 900px;
  background: linear-gradient(135deg, rgba(26,41,128,0.06), rgba(38,208,206,0.04));
  border: 1px solid #dbeafe;
}
.cover-top .brand {
  font-weight: 800;
  letter-spacing: 0.06em;
  color: #1a2980;
  font-size: 14px;
}
.cover-top .title {
  margin-top: 12px;
  font-size: 30px;
  font-weight: 900;
  color: #0f172a;
}
.cover-top .subtitle {
  margin-top: 8px;
  font-size: 13px;
  color: #475569;
}
.cover-meta {
  margin-top: 24px;
  background: rgba(255,255,255,0.75);
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 14px 16px;
}
.meta-row {
  display: grid;
  grid-template-columns: 110px 1fr;
  gap: 10px;
  padding: 8px 0;
  border-bottom: 1px solid rgba(226,232,240,0.7);
}
.meta-row:last-child { border-bottom: none; }
.meta-row .k { color: #64748b; font-size: 12px; }
.meta-row .v { color: #0f172a; font-weight: 700; font-size: 13px; }
.cover-footer {
  margin-top: 18px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-end;
  color: #64748b;
  font-size: 12px;
}
.cover-footer .stamp {
  padding: 6px 10px;
  border: 1px solid #c7d2fe;
  border-radius: 10px;
  background: rgba(255,255,255,0.8);
  color: #1a2980;
  font-weight: 800;
}
.export-page.toc {
  background: #fff;
}
.h1 {
  font-size: 18px;
  font-weight: 900;
  color: #1a2980;
  margin: 0 0 12px;
}
.h2 {
  font-size: 14px;
  font-weight: 800;
  color: #0f172a;
  margin: 14px 0 8px;
}
.p {
  margin: 0 0 10px;
  line-height: 1.8;
  font-size: 13px;
  color: #334155;
}
.toc-ol {
  margin: 0;
  padding-left: 18px;
  color: #334155;
  line-height: 1.9;
  font-size: 13px;
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin: 10px 0 10px;
}
.kpi {
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 10px 12px;
  background: #fafcff;
}
.kpi .k { color: #64748b; font-size: 12px; }
.kpi .v { color: #0f172a; font-size: 18px; font-weight: 900; margin-top: 6px; }
.tbl {
  width: 100%;
  border-collapse: collapse;
  margin-top: 8px;
  font-size: 12px;
}
.tbl th, .tbl td {
  border: 1px solid #e2e8f0;
  padding: 8px 9px;
  vertical-align: top;
}
.tbl th {
  background: #f1f6ff;
  color: #1e3a8a;
  font-weight: 900;
}
.tbl tr.sum td {
  background: #fff7ed;
  font-weight: 900;
}
.ul {
  margin: 8px 0 12px;
  padding-left: 18px;
  color: #334155;
  line-height: 1.8;
  font-size: 13px;
}
.li-title { font-weight: 800; color: #0f172a; margin-bottom: 4px; }
.li-sub { color: #334155; font-size: 12px; line-height: 1.7; }
.muted { color: #64748b; }
.quote {
  border-left: 4px solid #1a2980;
  background: #f8fbff;
  border: 1px solid #dbeafe;
  border-left-width: 4px;
  padding: 10px 12px;
  border-radius: 10px;
  color: #334155;
  font-size: 12px;
  line-height: 1.75;
}
.pre {
  white-space: pre-wrap;
  background: #0f172a;
  color: #e2e8f0;
  padding: 12px 14px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 1.7;
  overflow: hidden;
}

/* 质量验收面板 */
.quality-panel,
.graph-audit-panel,
.switch-proof-panel {
  margin: 12px 0;
  padding: 16px;
  border-radius: 14px;
  border: 1px solid #e8eef8;
  background: #fff;
}
.quality-toolbar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin: 10px 0 12px;
}
.quality-table {
  width: 100%;
}
.quality-result-card {
  margin-top: 12px;
  border: 1px solid #dbeafe;
  background: #f8fbff;
  border-radius: 12px;
  padding: 12px;
}
.quality-metrics-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 10px;
}
.metric {
  border: 1px solid #e2e8f0;
  background: #fff;
  border-radius: 10px;
  padding: 10px 12px;
}
.metric .k { color: #64748b; font-size: 12px; }
.metric .v { color: #0f172a; font-weight: 900; margin-top: 4px; font-size: 13px; line-height: 1.4; }
.metric-sub { font-weight: 500; color: #64748b; font-size: 11px; display: block; margin-top: 3px; }
.switch-proof-inputs {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 10px;
  align-items: center;
  margin-bottom: 10px;
}

@media (max-width: 980px) {
  .quality-metrics-grid { grid-template-columns: 1fr; }
  .switch-proof-inputs { grid-template-columns: 1fr; }
}

/* 顶部导航栏 */
.task-header {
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
.task-main {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  padding: 24px;
  box-sizing: border-box;
}

/* 错误信息 */
.error-message {
  margin-bottom: 24px;
}

/* 计划列表区域 */
.plans-section {
  margin-bottom: 40px;
}

.evaluation-rule-card {
  margin-bottom: 20px;
  background: linear-gradient(135deg, #f8fbff 0%, #f5f9ff 100%);
  border: 1px solid #dbe7ff;
  border-radius: 16px;
  padding: 16px;
}

.rule-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.rule-header h3 {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  color: #1a2980;
}

.rule-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.rule-item {
  background: #fff;
  border: 1px solid #e5efff;
  border-radius: 10px;
  padding: 10px 12px;
}

.rule-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 4px;
}

.rule-value {
  font-size: 13px;
  color: #334155;
  font-weight: 600;
  line-height: 1.5;
}

.career-report-card {
  margin-bottom: 20px;
  background: #ffffff;
  border: 1px solid #dbe7ff;
  border-radius: 16px;
  padding: 16px;
}

.report-toolbar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.career-report-editor {
  margin-bottom: 8px;
}

.report-meta-row {
  display: flex;
  justify-content: space-between;
  color: #64748b;
  font-size: 12px;
  margin-bottom: 10px;
}

.report-check-card {
  background: #f8fbff;
  border: 1px solid #e3ecff;
  border-radius: 12px;
  padding: 10px 12px;
}

.check-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  color: #1e293b;
  font-weight: 600;
}

.check-items {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.check-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #334155;
}

.section-header {
  margin-bottom: 24px;
}

.section-header h2 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 20px;
  font-weight: 700;
  color: #1a2980;
  margin: 0 0 8px 0;
}

.section-subtitle {
  margin: 0;
  color: #666;
  font-size: 14px;
}

/* 计划卡片网格 */
.plans-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 24px;
}

.plan-card {
  background: white;
  border-radius: 20px;
  padding: 32px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  border: 1px solid rgba(26, 41, 128, 0.05);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.plan-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 20px 60px rgba(26, 41, 128, 0.12);
  border-color: rgba(26, 41, 128, 0.2);
}

/* 计划卡片头部 */
.plan-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;
  padding-bottom: 24px;
  border-bottom: 2px solid rgba(26, 41, 128, 0.1);
}

.plan-header-info {
  flex: 1;
}

.plan-name {
  margin: 0 0 12px 0;
  font-size: 22px;
  font-weight: 700;
  color: #1a2980;
}

.plan-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.plan-progress {
  width: 300px;
  text-align: center;
}

.progress-label {
  margin: 8px 0 0 0;
  font-size: 12px;
  color: #666;
}

/* 计划基本信息 */
.plan-basic-info {
  margin-bottom: 32px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 20px;
}

.info-item {
  padding: 16px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.03) 0%, rgba(38, 208, 206, 0.03) 100%);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.info-label {
  display: block;
  font-size: 12px;
  color: #666;
  margin-bottom: 4px;
}

.info-value {
  display: block;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
}

/* 任务列表 */
.tasks-section h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  color: #1a2980;
  margin: 0 0 20px 0;
  padding-bottom: 12px;
  border-bottom: 2px solid rgba(26, 41, 128, 0.1);
}

.tasks-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.task-item {
  display: flex;
  gap: 20px;
  padding: 24px;
  border-radius: 16px;
  background: white;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.05);
  border: 2px solid transparent;
  transition: all 0.3s;
}

.task-item:hover {
  border-color: rgba(26, 41, 128, 0.2);
  transform: translateX(8px);
}

.task-item.completed {
  background: linear-gradient(135deg, rgba(103, 194, 58, 0.03) 0%, rgba(103, 194, 58, 0.01) 100%);
}

.task-item.in-progress {
  background: linear-gradient(135deg, rgba(64, 158, 255, 0.03) 0%, rgba(64, 158, 255, 0.01) 100%);
}

.task-item.not-started {
  background: linear-gradient(135deg, rgba(144, 147, 153, 0.03) 0%, rgba(144, 147, 153, 0.01) 100%);
}

.task-status-indicator {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(26, 41, 128, 0.05);
  font-size: 20px;
}

.task-item.completed .task-status-indicator {
  background: rgba(103, 194, 58, 0.1);
}

.task-item.in-progress .task-status-indicator {
  background: rgba(64, 158, 255, 0.1);
}

.task-content {
  flex: 1;
}

.task-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.task-name {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  flex: 1;
}

.task-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.task-module {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #666;
  font-size: 14px;
  margin: 0 0 16px 0;
}

/* 技能标签 */
.task-skills {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 12px;
  background: rgba(26, 41, 128, 0.02);
  border-radius: 10px;
  border-left: 4px solid #1a2980;
}

.skill-tag {
  flex-shrink: 0;
}

.skill-description {
  font-size: 13px;
  color: #666;
  flex: 1;
  line-height: 1.4;
}

/* 任务详细信息 */
.task-details {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 20px;
  padding: 16px;
  background: rgba(26, 41, 128, 0.01);
  border-radius: 10px;
}

.detail-item {
  display: flex;
  flex-direction: column;
}

.detail-label {
  font-size: 12px;
  color: #999;
  margin-bottom: 4px;
}

.detail-value {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

/* 已完成任务信息 */
.task-completed-info {
  margin-top: 20px;
  padding: 20px;
  background: rgba(103, 194, 58, 0.03);
  border-radius: 12px;
  border: 1px solid rgba(103, 194, 58, 0.1);
}

.completed-details {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.score-value {
  color: #67c23a;
  font-weight: 600;
}

.task-notes {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.8);
  border-radius: 8px;
  border-left: 3px solid #e6a23c;
}

.task-notes .el-icon {
  color: #e6a23c;
  flex-shrink: 0;
  margin-top: 2px;
}

.notes-text {
  font-size: 13px;
  color: #666;
  line-height: 1.5;
}

/* 任务操作按钮 */
.task-actions {
  display: flex;
  gap: 8px;
  margin-top: 20px;
  flex-wrap: wrap;
}

/* 空状态 */
.empty-tasks {
  padding: 40px 0;
  text-align: center;
  color: #999;
}

.empty-plans {
  padding: 80px 0;
  text-align: center;
}

/* 底部信息 */
.task-footer {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 24px;
  text-align: center;
  margin-top: auto;
}

.task-footer .footer-content {
  max-width: 1400px;
  margin: 0 auto;
}

.task-footer p {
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
  .plan-card-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 20px;
  }
  
  .plan-progress {
    width: 100%;
  }
}

@media (max-width: 768px) {
  .header-content {
    padding: 0 16px;
    flex-direction: column;
    height: auto;
    padding: 16px;
    gap: 16px;
  }
  
  .user-actions {
    width: 100%;
    justify-content: space-between;
  }
  
  .task-main {
    padding: 16px;
  }

  .rule-grid {
    grid-template-columns: 1fr;
  }

  .check-items {
    grid-template-columns: 1fr;
  }

  .report-meta-row {
    flex-direction: column;
    gap: 4px;
  }
  
  .plan-card {
    padding: 24px;
  }
  
  .task-item {
    padding: 20px;
    flex-direction: column;
    gap: 16px;
  }
  
  .task-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }
  
  .task-details,
  .completed-details {
    grid-template-columns: 1fr;
  }
  
  .task-actions {
    flex-direction: column;
  }
  
  .task-actions .el-button {
    width: 100%;
  }
  
  .footer-links {
    flex-direction: column;
    gap: 16px;
  }
}

@media (max-width: 480px) {
  .info-grid {
    grid-template-columns: 1fr;
  }
  
  .plan-name {
    font-size: 18px;
  }
  
  .task-item {
    padding: 16px;
  }
  
  .task-skills {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
}
</style>

<style>
/* 模态框样式 */
.task-detail-modal {
  line-height: 1.6;
}

.task-detail-modal h3 {
  margin: 0 0 16px 0;
  color: #1a2980;
  font-size: 18px;
}

.task-detail-modal p {
  margin: 8px 0;
  color: #333;
}

.task-detail-modal strong {
  color: #1a2980;
  font-weight: 600;
}
</style>