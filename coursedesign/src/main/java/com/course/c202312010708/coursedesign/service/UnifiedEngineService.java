package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.mapper.UnifiedEngineMapper;
import com.course.c202312010708.coursedesign.mapper.UserMapper;
import com.course.c202312010708.coursedesign.model.UserPortrait;
import com.course.c202312010708.coursedesign.model.LearningTrace;
import com.course.c202312010708.coursedesign.model.UnifiedDecisionLog;
import com.course.c202312010708.coursedesign.model.UnifiedFeatureSnapshot;
import com.course.c202312010708.coursedesign.model.UnifiedPolicyStat;
import com.course.c202312010708.coursedesign.service.impl.AhpCareerHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
public class UnifiedEngineService {
    private static final List<String> POLICY_ARMS = Arrays.asList("skill_first", "project_first", "review_first");

    @Autowired private AiModelAdapter aiModelAdapter;
    @Autowired private AdaptiveLearnPathService adaptiveLearnPathService;
    @Autowired private CareerMatchAHPService careerMatchAHPService;
    @Autowired private LearningTraceService learningTraceService;
    @Autowired private UnifiedEngineMapper unifiedEngineMapper;
    @Autowired private UserMapper userMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> execute(Integer userId, String careerName, double[] dimScores, String assessmentText, Integer topN) {
        int safeTopN = (topN == null || topN <= 0) ? 10 : topN;
        double[] safeScores = normalizeDimScores(dimScores);
        try {
            if (userId != null) {
                UserPortrait p = userMapper.getPortraitByUserId(userId);
                double[] resumeFive = AhpCareerHelper.tryExtractResumeAhpFiveFromUserPortrait(p);
                safeScores = AhpCareerHelper.mergeAhpVectors(safeScores, resumeFive, AhpCareerHelper.RESUME_MERGE_WEIGHT_WITH_CLIENT_DIMS);
            }
        } catch (Exception e) {
            log.debug("unified engine: skip resume merge ({})", e.getMessage());
        }
        List<String> abilityTags = (assessmentText == null || assessmentText.trim().isEmpty()) ? Collections.emptyList() : careerMatchAHPService.extractAbilityTags(assessmentText);
        Map<String, Object> modelInfo = aiModelAdapter.getModelInfo();
        List<Map<String, Object>> pathNodes = adaptiveLearnPathService.generateAdaptivePathByCareerName(userId, careerName, safeScores, safeTopN);

        double baseReward = adaptiveLearnPathService.calcRLReward(userId, safeScores);
        int traceCount = 0;
        try {
            List<LearningTrace> traces = learningTraceService.getByUserId(userId);
            traceCount = traces == null ? 0 : traces.size();
        } catch (Exception e) {
            log.warn("trace query failed", e);
        }
        double interactionFreq = Math.min(1.0, traceCount / 50.0);
        double enhancedReward = Math.round((baseReward * 0.8 + interactionFreq * 100 * 0.2) * 100.0) / 100.0;

        String selectedArm = selectPolicyArmByUcb();
        double policyReward = calcPolicyReward(selectedArm, enhancedReward, pathNodes);
        updatePolicyStat(selectedArm, policyReward);

        String careerType = AhpCareerHelper.inferCareerType(careerName);
        BigDecimal ahpScore = careerMatchAHPService.calcAhpMatchScore(careerType, safeScores);
        String topSkill = "";
        if (pathNodes != null && !pathNodes.isEmpty()) {
            int idx = resolveTopSkillIndexByArm(selectedArm, pathNodes.size());
            Object s = pathNodes.get(idx).get("skillName");
            topSkill = s == null ? "" : String.valueOf(s);
        }

        Map<String, Object> llm = new LinkedHashMap<>();
        llm.put("modelInfo", modelInfo);
        llm.put("abilityTags", abilityTags);
        llm.put("tagCount", abilityTags.size());

        Map<String, Object> kg = new LinkedHashMap<>();
        kg.put("careerName", careerName);
        kg.put("pathNodes", pathNodes);
        kg.put("nodeCount", pathNodes == null ? 0 : pathNodes.size());
        Map<String, Object> pathGrowth = new LinkedHashMap<>();
        if (pathNodes != null && !pathNodes.isEmpty()) {
            Map<String, Object> first = pathNodes.get(0);
            pathGrowth.put("signature", first.get("pathGrowthSignature"));
            pathGrowth.put("weakDimensions", first.get("weakDimensions"));
            pathGrowth.put("rlRewardScore", first.get("rlRewardScore"));
            pathGrowth.put("mechanism", first.getOrDefault("pathGrowthMechanism", ""));
        }
        kg.put("pathGrowth", pathGrowth);

        Map<String, Object> rl = new LinkedHashMap<>();
        rl.put("baseReward", baseReward);
        rl.put("interactionFreq", interactionFreq);
        rl.put("traceCount", traceCount);
        rl.put("enhancedReward", enhancedReward);
        rl.put("policyArm", selectedArm);
        rl.put("policyReward", policyReward);

        Map<String, Object> decision = new LinkedHashMap<>();
        decision.put("careerType", careerType);
        decision.put("ahpMatchScore", ahpScore);
        decision.put("recommendedTopSkill", topSkill);
        decision.put("policyArm", selectedArm);

        String decisionVersion = "v1.3-bandit-feedback";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("engine", "LLM-KG-RL Unified Engine");
        result.put("version", decisionVersion);
        result.put("llm", llm);
        result.put("kg", kg);
        result.put("rl", rl);
        result.put("decision", decision);
        result.put("timestamp", new Date());
        result.put("innovationBrief", buildRuntimeInnovationBrief(pathNodes, abilityTags, selectedArm, decisionVersion, traceCount));

        UnifiedDecisionLog saved = persistSnapshotAndDecision(userId, careerName, safeScores, assessmentText, abilityTags, traceCount, modelInfo, result, decision, baseReward, enhancedReward, selectedArm, policyReward, decisionVersion);
        if (saved != null && saved.getId() != null) {
            result.put("decisionLogId", saved.getId());
            result.put("decisionVersion", decisionVersion);
            decision.put("decisionLogId", saved.getId());
            decision.put("decisionVersion", decisionVersion);
        }
        return result;
    }

    public void ingestRewardFeedback(Integer userId) {
        try {
            UnifiedDecisionLog d = unifiedEngineMapper.selectLatestUnappliedDecisionByUserId(userId);
            if (d == null || d.getId() == null || d.getPolicyArm() == null || d.getCreatedAt() == null) return;
            List<LearningTrace> traces = learningTraceService.getByUserId(userId);
            if (traces == null || traces.isEmpty()) return;

            long start = d.getCreatedAt().getTime();
            long end = start + 7L * 24 * 60 * 60 * 1000;
            int total = 0, complete = 0, latestProgress = 0;
            for (LearningTrace t : traces) {
                if (t.getCreatedAt() == null) continue;
                long ts = t.getCreatedAt().getTime();
                if (ts < start || ts > end) continue;
                total++;
                latestProgress = Math.max(latestProgress, t.getProgress() == null ? 0 : t.getProgress());
                if ("complete".equalsIgnoreCase(t.getEventType()) || (t.getStatus() != null && t.getStatus() == 1)) complete++;
            }
            if (total == 0) return;

            double completionRate = complete * 1.0 / total;
            double progressRate = Math.min(1.0, latestProgress / 100.0);
            double observedReward = Math.round((completionRate * 0.6 + progressRate * 0.4) * 1000.0) / 1000.0;

            updatePolicyStat(d.getPolicyArm(), observedReward);
            unifiedEngineMapper.markDecisionFeedbackApplied(d.getId(), observedReward, 1);
        } catch (Exception e) {
            log.warn("feedback ingest failed", e);
        }
    }

    public List<UnifiedDecisionLog> getLatestDecisionByUserId(Integer userId, Integer limit) {
        int safeLimit = (limit == null || limit <= 0) ? 10 : limit;
        return unifiedEngineMapper.selectLatestDecisionByUserId(userId, safeLimit);
    }

    /**
     * 竞赛材料：五大创新点与系统模块的静态对应（不含用户隐私数据）
     */
    public Map<String, Object> getInnovationSummary() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("title", "CogMirror 五大创新点与实现映射");
        root.put("engineName", "LLM-KG-RL Unified Engine");
        root.put("decisionVersion", "v1.3-bandit-feedback");
        root.put("rlPositioning", "采用多臂老虎机（UCB）在线策略选择与学习轨迹反馈闭环，属于强化学习思想工程化落地，非深度策略网络离线训练。");
        root.put("innovationPoints", buildStaticInnovationPoints());
        Map<String, String> routes = new LinkedHashMap<>();
        routes.put("unifiedEngineDemo", "用户首页 → 运行统一引擎 /api/unified-engine/execute");
        routes.put("learningPath", "#/learning-path");
        routes.put("careerMatch", "#/usercareermatch");
        routes.put("aiInterview", "#/userMockInterviewV2");
        routes.put("aiAssessment", "#/userAi");
        routes.put("quickAssessment", "#/quick-assessment");
        root.put("frontendHashRoutes", routes);
        return root;
    }

    private List<Map<String, Object>> buildStaticInnovationPoints() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(point("1", "LLM-KG-Reinforce 三位一体统一引擎",
                "测评、匹配、规划、面试等模块数据割裂、策略不一致。",
                "以统一引擎编排：LLM 抽取语义标签；知识图谱支撑职业-技能-资源路径；UCB 策略臂协同推荐优先级，并写入决策日志可追溯。",
                "UnifiedEngineService / UnifiedEngineController / CareerMatchAHPService / AdaptiveLearnPathService / unified_engine 表"));
        list.add(point("2", "知识图谱驱动的自适应生长式学习路径",
                "静态路径无法随用户能力变化调整。",
                "职业→技能→资源多跳骨架；短板维度技能权重加倍；每次随五维得分重算并带 pathGrowthSignature；学习轨迹参与奖励。",
                "AdaptiveLearnPathService.generateAdaptivePath / LearningTraceController 触发引擎"));
        list.add(point("3", "动态实体化画像与职业匹配",
                "静态标签难反映状态变化；单一匹配维度不足。",
                "画像与测评回写 Neo4j 用户子图；Spring 侧 user_portrait；AHP 多维权重 + LLM 标签 +（可选）图谱技能相似度混合。",
                "AiAssessmentServiceImpl persistDeepPortraitToNeo4j / CareerMatchAHPService / UserProfile"));
        list.add(point("4", "个性化人格面试",
                "固定题库缺乏互动与风格差异。",
                "三种面试官人格提示词 + 结构化实时反馈 + 报告回写图谱。",
                "server.js PERSONALITY_* / UserMockInterviewV2"));
        list.add(point("5", "虚拟职业体验",
                "学生缺乏岗位体感。",
                "在职业匹配对比中提供情境化差距体验与测评摘要联动，引导进入学习路径。",
                "UserCareerMatch.vue 虚拟职业体验区块"));
        return list;
    }

    private Map<String, Object> point(String id, String title, String problem, String solution, String codeRefs) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("title", title);
        m.put("problem", problem);
        m.put("solution", solution);
        m.put("codeRefs", codeRefs);
        return m;
    }

    private Map<String, Object> buildRuntimeInnovationBrief(List<Map<String, Object>> pathNodes,
                                                            List<String> abilityTags,
                                                            String selectedArm,
                                                            String decisionVersion,
                                                            int traceCount) {
        Map<String, Object> brief = new LinkedHashMap<>();
        Map<String, Object> thisRun = new LinkedHashMap<>();
        thisRun.put("policyArm", selectedArm);
        thisRun.put("abilityTagCount", abilityTags == null ? 0 : abilityTags.size());
        thisRun.put("traceCount", traceCount);
        thisRun.put("decisionVersion", decisionVersion);
        brief.put("thisRun", thisRun);
        if (pathNodes != null && !pathNodes.isEmpty()) {
            Map<String, Object> first = pathNodes.get(0);
            Map<String, Object> pg = new LinkedHashMap<>();
            pg.put("signature", first.get("pathGrowthSignature"));
            pg.put("weakDimensions", first.get("weakDimensions"));
            brief.put("pathGrowth", pg);
        }
        brief.put("tip", "答辩时可打开本字段 + decisionLogId，说明「一次决策」如何融合 LLM 标签、KG 路径与策略臂。");
        return brief;
    }

    public List<Map<String, Object>> getVersionMetrics(String decisionVersion, Integer limit) {
        String safeVersion = (decisionVersion == null || decisionVersion.trim().isEmpty()) ? "v1.3-bandit-feedback" : decisionVersion;
        int safeLimit = (limit == null || limit <= 0) ? 10 : limit;
        return unifiedEngineMapper.selectVersionMetrics(safeVersion, safeLimit);
    }

    private String selectPolicyArmByUcb() {
        List<UnifiedPolicyStat> stats = unifiedEngineMapper.selectAllPolicyStats();
        Map<String, UnifiedPolicyStat> map = new HashMap<>();
        if (stats != null) for (UnifiedPolicyStat s : stats) map.put(s.getPolicyArm(), s);

        for (String arm : POLICY_ARMS) {
            if (!map.containsKey(arm)) {
                UnifiedPolicyStat init = new UnifiedPolicyStat();
                init.setPolicyArm(arm);
                init.setPullCount(1);
                init.setAvgReward(0.5);
                unifiedEngineMapper.insertPolicyStat(init);
                return arm;
            }
        }

        double total = map.values().stream().mapToInt(s -> s.getPullCount() == null ? 1 : s.getPullCount()).sum();
        String bestArm = POLICY_ARMS.get(0);
        double best = Double.NEGATIVE_INFINITY;
        for (String arm : POLICY_ARMS) {
            UnifiedPolicyStat s = map.get(arm);
            int n = s.getPullCount() == null ? 1 : s.getPullCount();
            double avg = s.getAvgReward() == null ? 0.0 : s.getAvgReward();
            double ucb = avg + Math.sqrt(2 * Math.log(Math.max(total, 1.0)) / n);
            if (ucb > best) {
                best = ucb;
                bestArm = arm;
            }
        }
        return bestArm;
    }

    private double calcPolicyReward(String arm, double enhancedReward, List<Map<String, Object>> pathNodes) {
        double base = Math.max(0.0, Math.min(1.0, enhancedReward / 100.0));
        int nodeCount = pathNodes == null ? 0 : pathNodes.size();
        double structureBonus = Math.min(0.2, nodeCount / 50.0);
        double armBias = "project_first".equals(arm) ? 0.03 : ("review_first".equals(arm) ? 0.02 : 0.01);
        double reward = base * 0.8 + structureBonus + armBias;
        return Math.round(Math.min(1.0, reward) * 1000.0) / 1000.0;
    }

    private void updatePolicyStat(String arm, double reward) {
        List<UnifiedPolicyStat> stats = unifiedEngineMapper.selectAllPolicyStats();
        if (stats == null) return;
        for (UnifiedPolicyStat s : stats) {
            if (arm.equals(s.getPolicyArm())) {
                int n = s.getPullCount() == null ? 0 : s.getPullCount();
                double avg = s.getAvgReward() == null ? 0.0 : s.getAvgReward();
                int newN = n + 1;
                double newAvg = (avg * n + reward) / newN;
                s.setPullCount(newN);
                s.setAvgReward(Math.round(newAvg * 1000.0) / 1000.0);
                unifiedEngineMapper.updatePolicyStat(s);
                return;
            }
        }
    }

    private int resolveTopSkillIndexByArm(String arm, int size) {
        if (size <= 1) return 0;
        if ("project_first".equals(arm)) return Math.min(1, size - 1);
        if ("review_first".equals(arm)) return Math.min(2, size - 1);
        return 0;
    }

    private UnifiedDecisionLog persistSnapshotAndDecision(Integer userId, String careerName, double[] scores, String assessmentText, List<String> abilityTags, Integer traceCount, Map<String, Object> modelInfo, Map<String, Object> result, Map<String, Object> decision, double baseReward, double enhancedReward, String policyArm, double policyReward, String decisionVersion) {
        try {
            UnifiedFeatureSnapshot snapshot = new UnifiedFeatureSnapshot();
            snapshot.setUserId(userId);
            snapshot.setCareerName(careerName);
            snapshot.setDimScoresJson(objectMapper.writeValueAsString(scores));
            snapshot.setAssessmentText(assessmentText == null ? "" : assessmentText);
            snapshot.setAbilityTagsJson(objectMapper.writeValueAsString(abilityTags));
            snapshot.setTraceCount(traceCount == null ? 0 : traceCount);
            snapshot.setModelProvider(String.valueOf(modelInfo.getOrDefault("provider", "")));
            snapshot.setModelName(String.valueOf(modelInfo.getOrDefault("model", "")));
            snapshot.setCreatedAt(new Date());
            unifiedEngineMapper.insertFeatureSnapshot(snapshot);

            UnifiedDecisionLog row = new UnifiedDecisionLog();
            row.setUserId(userId);
            row.setFeatureSnapshotId(snapshot.getId());
            row.setDecisionVersion(decisionVersion);
            row.setCareerType(String.valueOf(decision.getOrDefault("careerType", "")));
            Object ahp = decision.get("ahpMatchScore");
            if (ahp != null) row.setAhpMatchScore(new BigDecimal(String.valueOf(ahp)));
            row.setRecommendedTopSkill(String.valueOf(decision.getOrDefault("recommendedTopSkill", "")));
            row.setBaseReward(BigDecimal.valueOf(baseReward));
            row.setEnhancedReward(BigDecimal.valueOf(enhancedReward));
            row.setPolicyArm(policyArm);
            row.setPolicyReward(BigDecimal.valueOf(policyReward));
            row.setObservedReward(BigDecimal.ZERO);
            row.setFeedbackApplied(0);
            row.setDecisionJson(objectMapper.writeValueAsString(result));
            row.setCreatedAt(new Date());
            unifiedEngineMapper.insertDecisionLog(row);
            return row;
        } catch (Exception e) {
            log.warn("snapshot/decision persist failed", e);
            return null;
        }
    }

    private double[] normalizeDimScores(double[] scores) {
        if (scores == null || scores.length != 5) return new double[]{70, 70, 70, 70, 70};
        double[] out = new double[5];
        for (int i = 0; i < 5; i++) {
            double x = scores[i];
            if (x > 0 && x <= 1.0) {
                x = x * 100.0;
            }
            out[i] = Math.max(0, Math.min(100, x));
        }
        return out;
    }
}
