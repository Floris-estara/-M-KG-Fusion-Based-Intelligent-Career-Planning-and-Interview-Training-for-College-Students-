package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.mapper.CareerSkillMapper;
import com.course.c202312010708.coursedesign.mapper.LearnPlanMapper;
import com.course.c202312010708.coursedesign.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 创新点2：知识图谱驱动的自适应生长式学习路径生成
 *
 * 核心机制：
 * 1. 多跳推理：职业 → 技能 → 资源，生成初始路径骨架
 * 2. 短板检测：根据用户测评各维度得分，识别弱项
 * 3. 注意力权重：对短板对应的技能节点赋予高权重，优先推荐
 * 4. RL奖励评分：reward = 完成率×0.3 + 测评提升×0.5 + 交互频次×0.2
 */
@Slf4j
@Service
public class AdaptiveLearnPathService {

    @Autowired
    private CareerSkillMapper careerSkillMapper;

    @Autowired
    private LearnPlanMapper learnPlanMapper;

    // 维度名称与技能关键词的映射（用于短板→技能节点的对应）
    private static final Map<String, List<String>> DIMENSION_SKILL_KEYWORDS = new LinkedHashMap<String, List<String>>() {{
        put("专业技能", Arrays.asList("编程", "开发", "算法", "数据", "技术", "框架", "语言"));
        put("沟通协作", Arrays.asList("沟通", "协作", "团队", "表达", "汇报"));
        put("学习创新", Arrays.asList("学习", "创新", "研究", "探索", "设计"));
        put("抗压执行", Arrays.asList("执行", "管理", "项目", "规划", "时间"));
        put("逻辑分析", Arrays.asList("分析", "逻辑", "推理", "统计", "建模"));
    }};

    /**
     * 核心方法：生成个性化自适应学习路径
     *
     * @param userId      用户ID
     * @param careerId    目标职业ID
     * @param dimScores   用户五维能力得分 [专业技能,沟通协作,学习创新,抗压执行,逻辑分析]（0-100）
     * @param topN        返回资源数量上限
     * @return 自适应学习路径节点列表（已按优先级排序）
     */
    public List<Map<String, Object>> generateAdaptivePath(int userId, int careerId,
                                                           double[] dimScores, int topN) {
        // Step1: 多跳推理 - 职业→技能→资源 初始路径骨架
        List<Skill> careerSkills = careerSkillMapper.getSkillsByCareerIdWithImportance(careerId);
        List<Resource> allResources = careerSkillMapper.getAllResouceSkill();

        if (careerSkills == null || careerSkills.isEmpty()) {
            log.warn("职业ID={}未找到关联技能，返回空路径", careerId);
            return Collections.emptyList();
        }

        // Step2: 短板检测 - 找出得分低于均值的维度
        Set<String> weakDimensions = detectWeakDimensions(dimScores);
        log.info("用户ID={}短板维度：{}", userId, weakDimensions);

        // Step3: 注意力权重分配 - 短板技能节点权重加倍
        Map<String, Double> skillWeightMap = assignAttentionWeights(careerSkills, weakDimensions);

        // Step4: 构建路径节点（技能→资源映射，含权重）
        List<Map<String, Object>> pathNodes = buildPathNodes(careerSkills, allResources, skillWeightMap);

        // Step5: 按权重排序（优先推荐短板相关资源）
        pathNodes.sort((a, b) -> Double.compare(
                (Double) b.get("priority"), (Double) a.get("priority")));

        // Step6: RL奖励评分 - 计算用户当前路径质量
        double rewardScore = calcRLReward(userId, dimScores);
        log.info("用户ID={}当前RL奖励得分：{}", userId, rewardScore);

        // 截取 topN 条
        List<Map<String, Object>> result = pathNodes.size() > topN
                ? pathNodes.subList(0, topN) : pathNodes;

        // 附加元信息（竞赛答辩：路径「生长」可追溯——随 careerId + 五维得分重算，短板注意力加权）
        if (!result.isEmpty()) {
            result.get(0).put("rlRewardScore", rewardScore);
            result.get(0).put("weakDimensions", new ArrayList<>(weakDimensions));
            result.get(0).put("totalSkills", careerSkills.size());
            result.get(0).put("pathGrowthSignature", Objects.hash(careerId, Arrays.hashCode(dimScores)));
            result.get(0).put("pathGrowthMechanism",
                    "职业→技能→资源多跳骨架；短板维度相关技能 priority×2；每次请求随 dimScores 与职业重算");
        }
        return result;
    }

    /**
     * Step2：短板检测
     * 低于平均分15分以上的维度视为短板
     */
    private Set<String> detectWeakDimensions(double[] dimScores) {
        if (dimScores == null || dimScores.length != 5) return Collections.emptySet();
        double avg = Arrays.stream(dimScores).average().orElse(60.0);
        String[] dimNames = {"专业技能", "沟通协作", "学习创新", "抗压执行", "逻辑分析"};
        Set<String> weak = new LinkedHashSet<>();
        for (int i = 0; i < dimScores.length; i++) {
            if (dimScores[i] < avg - 15) {
                weak.add(dimNames[i]);
            }
        }
        // 若无明显短板，取得分最低的一项
        if (weak.isEmpty()) {
            int minIdx = 0;
            for (int i = 1; i < dimScores.length; i++) {
                if (dimScores[i] < dimScores[minIdx]) minIdx = i;
            }
            weak.add(dimNames[minIdx]);
        }
        return weak;
    }

    /**
     * Step3：注意力权重分配
     * 短板相关技能权重 × 2.0，其余保持 importance 原始权重
     */
    private Map<String, Double> assignAttentionWeights(List<Skill> skills, Set<String> weakDims) {
        Map<String, Double> weightMap = new LinkedHashMap<>();
        for (Skill skill : skills) {
            double weight = 1.0;
            // 判断技能是否属于短板维度
            for (String weakDim : weakDims) {
                List<String> keywords = DIMENSION_SKILL_KEYWORDS.getOrDefault(weakDim, Collections.emptyList());
                for (String kw : keywords) {
                    if (skill.getSkill_name() != null &&
                        skill.getSkill_name().toLowerCase().contains(kw)) {
                        weight = 2.0; // 短板技能权重加倍
                        break;
                    }
                }
            }
            weightMap.put(skill.getSkill_name(), weight);
        }
        return weightMap;
    }

    /**
     * Step4：构建路径节点
     * 将技能与对应的学习资源组合，生成路径节点
     */
    private List<Map<String, Object>> buildPathNodes(List<Skill> skills,
                                                      List<Resource> resources,
                                                      Map<String, Double> weightMap) {
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (Skill skill : skills) {
            double weight = weightMap.getOrDefault(skill.getSkill_name(), 1.0);
            // 查找该技能相关的学习资源
            List<Map<String, Object>> matchedResources = new ArrayList<>();
            for (Resource res : resources) {
                if (res.getSkill() != null && res.getSkill().getSkill_name() != null &&
                    res.getSkill().getSkill_name().equals(skill.getSkill_name())) {
                    Map<String, Object> resNode = new LinkedHashMap<>();
                    resNode.put("resourceId", res.getId());
                    resNode.put("resourceName", res.getResource_name());
                    resNode.put("resourceType", res.getResource_type());
                    resNode.put("resourceUrl", res.getResource_url());
                    matchedResources.add(resNode);
                }
            }
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("skillName", skill.getSkill_name());
            node.put("skillType", skill.getSkill_type());
            node.put("description", skill.getDescription());
            node.put("priority", weight);
            node.put("isWeakPoint", weight > 1.0);
            node.put("resources", matchedResources);
            node.put("resourceCount", matchedResources.size());
            nodes.add(node);
        }
        return nodes;
    }

    /**
     * Step6：RL奖励函数
     * reward = 学习完成率×0.3 + 测评提升×0.5 + 交互频次×0.2
     * 当前用测评均分估算，后续可接入真实完成率和频次数据
     */
    public double calcRLReward(int userId, double[] dimScores) {
        if (dimScores == null || dimScores.length == 0) return 0.0;
        // 当前版本：用测评得分估算三个分量
        double avgScore = Arrays.stream(dimScores).average().orElse(60.0);
        // 完成率：用均分/100 估算（实际可从 learning_plan.progress 读取）
        double completionRate = avgScore / 100.0;
        // 测评提升：用最高分与最低分差值归一化（模拟提升空间）
        double maxScore = Arrays.stream(dimScores).max().orElse(100.0);
        double minScore = Arrays.stream(dimScores).min().orElse(0.0);
        double improvement = (maxScore - minScore) / 100.0;
        // 交互频次：固定0.5（后续可从用户行为日志读取）
        double interactionFreq = 0.5;
        double reward = completionRate * 0.3 + improvement * 0.5 + interactionFreq * 0.2;
        return Math.round(reward * 100.0) / 100.0;
    }

    /**
     * 按职业名称生成路径（前端直接传top1Job即可）
     */
    public List<Map<String, Object>> generateAdaptivePathByCareerName(
            int userId, String careerName, double[] dimScores, int topN) {
        Integer careerId = resolveCareerIdByName(careerName);
        if (careerId == null || careerId <= 0) {
            log.warn("职业名[{}]未匹配到careerId，返回空路径", careerName);
            return Collections.emptyList();
        }
        log.info("职业名[{}]映射careerId={}", careerName, careerId);
        return generateAdaptivePath(userId, careerId, dimScores, topN);
    }

    private Integer resolveCareerIdByName(String rawCareerName) {
        if (rawCareerName == null || rawCareerName.trim().isEmpty()) return null;
        String careerName = rawCareerName.trim();

        // 1) 精确匹配
        List<Career> exact = careerSkillMapper.searchCareerByName(careerName);
        if (exact != null && !exact.isEmpty() && exact.get(0).getId() > 0) {
            return exact.get(0).getId();
        }

        // 2) 对“算法工程师/研究员”这类复合职业名做切分匹配
        String[] parts = careerName.split("[/／|、,，\\s]+");
        for (String part : parts) {
            if (part == null || part.isBlank()) continue;
            List<Career> fuzzy = careerSkillMapper.searchCareerSkillByCareerName(part.trim());
            if (fuzzy != null && !fuzzy.isEmpty() && fuzzy.get(0).getId() > 0) {
                return fuzzy.get(0).getId();
            }
        }

        // 3) 关键词别名映射（解决“算法岗”名称与基础职业库不一致）
        String aliasTarget = mapAliasCareerName(careerName);
        if (aliasTarget != null) {
            List<Career> aliasMatch = careerSkillMapper.searchCareerByName(aliasTarget);
            if (aliasMatch != null && !aliasMatch.isEmpty() && aliasMatch.get(0).getId() > 0) {
                return aliasMatch.get(0).getId();
            }
            List<Career> aliasFuzzy = careerSkillMapper.searchCareerSkillByCareerName(aliasTarget);
            if (aliasFuzzy != null && !aliasFuzzy.isEmpty() && aliasFuzzy.get(0).getId() > 0) {
                return aliasFuzzy.get(0).getId();
            }
        }

        return null;
    }

    private String mapAliasCareerName(String careerName) {
        if (careerName == null) return null;
        String n = careerName.toLowerCase(Locale.ROOT);
        if (n.contains("算法") || n.contains("研究")) return "AI工程师";
        if (n.contains("机器学习") || n.contains("深度学习")) return "AI工程师";
        if (n.contains("数据科学")) return "数据科学家";
        if (n.contains("数据分析")) return "数据分析师";
        if (n.contains("前端")) return "前端开发工程师";
        if (n.contains("后端")) return "后端开发工程师";
        if (n.contains("全栈")) return "全栈开发工程师";
        return null;
    }

    /**
     * 获取用户历史学习计划进度（用于路径动态调整参考）
     */
    public List<LearnPlan> getUserLearnProgress(int userId) {
        return learnPlanMapper.selectByUserId(userId);
    }
}
