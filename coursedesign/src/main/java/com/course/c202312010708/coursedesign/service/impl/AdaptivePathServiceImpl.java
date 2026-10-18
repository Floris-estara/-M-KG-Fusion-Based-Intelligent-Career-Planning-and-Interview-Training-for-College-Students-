package com.course.c202312010708.coursedesign.service.impl;

import lombok.extern.slf4j.Slf4j;

import com.course.c202312010708.coursedesign.mapper.CareerSkillMapper;
import com.course.c202312010708.coursedesign.model.*;
import com.course.c202312010708.coursedesign.service.AdaptivePathService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AdaptivePathServiceImpl implements AdaptivePathService {

    @Autowired
    private CareerSkillMapper careerSkillMapper;

    @Override
    public Map<String, Object> generateAdaptivePath(
            Integer userId, Integer careerId, String careerName, Integer professionalScore,
            Integer communicationScore, Integer learningScore,
            Integer pressureScore, Integer logicScore, Integer topN) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            log.info("=== 生成自适应学习路径 ===");
            log.info("userId: " + userId + ", careerId: " + careerId + ", careerName: " + careerName);
            
            // 1. 查询职业的技能列表
            List<Skill> skills = careerSkillMapper.getSkillsByCareerIdWithImportance(careerId);
            log.info("按careerId查询到的技能数量: " + skills.size());
            
            // 如果没有技能，尝试按职业名关键词兜底匹配
            if (skills.isEmpty() && careerName != null && !careerName.isEmpty()) {
                log.info("按careerId未找到技能，尝试按职业名关键词兜底匹配...");
                skills = generateSkillsByCareerName(careerName);
                log.info("按职业名兜底匹配到的技能数量: " + skills.size());
            }
            
            if (skills.isEmpty()) {
                log.info("警告：该职业没有关联的技能");
                result.put("pathNodes", new ArrayList<>());
                result.put("rlRewardScore", 0);
                return result;
            }
            
            // 2. 检测短板维度
            Set<String> weakDimensions = detectWeakDimensions(
                professionalScore, communicationScore, learningScore, pressureScore, logicScore
            );
            log.info("检测到的短板维度: " + weakDimensions);
            
            // 3. 查询所有资源
            List<Resource> allResources = careerSkillMapper.getAllResouceSkill();
            log.info("查询到的资源总数: " + allResources.size());
            
            // 4. 为每个技能计算权重和资源
            List<PathNode> pathNodes = skills.stream()
                .map(skill -> {
                    boolean isWeak = isWeakSkill(skill, weakDimensions);
                    double priority = isWeak ? 2.0 : 1.0;
                    
                    List<Resource> skillResources = allResources.stream()
                        .filter(res -> res.getSkill() != null && 
                                skill.getSkill_name() != null &&
                                skill.getSkill_name().equals(res.getSkill().getSkill_name()))
                        .collect(Collectors.toList());
                    
                    log.info("技能: " + skill.getSkill_name() + ", 资源数: " + skillResources.size() + ", 是否短板: " + isWeak);
                    
                    return new PathNode(
                        skill.getId(),
                        skill.getSkill_name(),
                        skill.getDescription(),
                        skill.getCategory(),
                        skill.getProficiency(),
                        priority,
                        isWeak,
                        weakDimensions,
                        0.0,
                        skillResources
                    );
                })
                .sorted(Comparator.comparingDouble(PathNode::getPriority).reversed()
                        .thenComparingInt(node -> node.getIsWeakPoint() ? 0 : 1))
                .limit(topN)
                .collect(Collectors.toList());
            
            log.info("最终生成的路径节点数: " + pathNodes.size());
            
            // 5. 计算 RL 评分
            double rlScore = calculateRLScore(pathNodes, professionalScore, communicationScore, 
                                             learningScore, pressureScore, logicScore);
            
            log.info("RL评分: " + rlScore);
            
            pathNodes.forEach(node -> node.setRlRewardScore(rlScore));
            
            result.put("pathNodes", pathNodes);
            result.put("rlRewardScore", rlScore);
            result.put("weakDimensions", weakDimensions);
            
        } catch (Exception e) {
            log.info("生成学习路径异常: " + e.getMessage());
            e.printStackTrace();
            result.put("pathNodes", new ArrayList<>());
            result.put("rlRewardScore", 0);
        }
        
        return result;
    }

    /**
     * 兜底：按职业名关键词匹配技能
     */
    private List<Skill> generateSkillsByCareerName(String careerName) {
        List<Skill> allSkills = careerSkillMapper.getAllSkills();
        if (allSkills == null || allSkills.isEmpty()) {
            return new ArrayList<>();
        }
        
        // 关键词映射
        Map<String, List<String>> keywordMap = new HashMap<>();
        keywordMap.put("算法", Arrays.asList("机器学习", "深度学习", "Python", "数据分析"));
        keywordMap.put("数据", Arrays.asList("数据分析", "Python", "MySQL", "数据可视化"));
        keywordMap.put("前端", Arrays.asList("HTML/CSS", "JavaScript", "Vue.js", "React"));
        keywordMap.put("后端", Arrays.asList("Java", "Spring Boot", "MySQL", "Redis"));
        keywordMap.put("全栈", Arrays.asList("HTML/CSS", "JavaScript", "Java", "MySQL"));
        keywordMap.put("AI", Arrays.asList("Python", "机器学习", "深度学习", "数据分析"));
        keywordMap.put("机器学习", Arrays.asList("Python", "机器学习", "深度学习", "数据分析"));
        keywordMap.put("深度学习", Arrays.asList("Python", "深度学习", "机器学习", "数据分析"));
        keywordMap.put("设计", Arrays.asList("Figma", "UI设计", "HTML/CSS"));
        keywordMap.put("产品", Arrays.asList("需求分析", "项目管理", "沟通能力", "问题解决"));
        keywordMap.put("测试", Arrays.asList("自动化测试", "JavaScript", "MySQL", "问题解决"));
        keywordMap.put("运维", Arrays.asList("Linux运维", "Docker", "Redis", "MySQL"));
        keywordMap.put("安全", Arrays.asList("网络安全", "Linux运维", "问题解决"));
        keywordMap.put("中医", Arrays.asList("中医基础理论", "辨证论治", "中药鉴定与调剂", "针灸推拿基础"));
        keywordMap.put("中药", Arrays.asList("中医基础理论", "中药鉴定与调剂", "方剂学基础", "沟通能力"));
        keywordMap.put("针灸", Arrays.asList("经络腧穴基础", "针灸推拿基础", "辨证论治", "沟通能力"));
        keywordMap.put("推拿", Arrays.asList("针灸推拿基础", "经络腧穴基础", "康复评估", "沟通能力"));
        keywordMap.put("康复", Arrays.asList("康复评估", "针灸推拿基础", "沟通能力", "问题解决"));
        keywordMap.put("养生", Arrays.asList("中医养生指导", "中医基础理论", "沟通能力", "问题解决"));
        keywordMap.put("健康管理", Arrays.asList("中医养生指导", "沟通能力", "问题解决", "康复评估"));
        
        // 匹配关键词
        Set<String> matchedSkillNames = new HashSet<>();
        for (Map.Entry<String, List<String>> entry : keywordMap.entrySet()) {
            if (careerName.contains(entry.getKey())) {
                matchedSkillNames.addAll(entry.getValue());
            }
        }
        
        // 如果没有匹配到，返回通用技能
        if (matchedSkillNames.isEmpty()) {
            matchedSkillNames.addAll(Arrays.asList("Python", "问题解决", "沟通能力"));
        }
        
        // 从所有技能中筛选匹配的
        List<Skill> result = allSkills.stream()
            .filter(skill -> matchedSkillNames.contains(skill.getSkill_name()))
            .collect(Collectors.toList());
        
        log.info("兜底匹配到的技能: " + result.stream().map(Skill::getSkill_name).collect(Collectors.toList()));
        return result;
    }

    @Override
    public Map<String, Object> adjustPathByInterviewFeedback(
            Integer userId, Integer careerId, String interviewFeedback,
            Map<String, Integer> updatedScores) {
        
        return generateAdaptivePath(
            userId, careerId, null,
            updatedScores.getOrDefault("professionalScore", 70),
            updatedScores.getOrDefault("communicationScore", 70),
            updatedScores.getOrDefault("learningScore", 70),
            updatedScores.getOrDefault("pressureScore", 70),
            updatedScores.getOrDefault("logicScore", 70),
            15
        );
    }

    @Override
    public Map<String, Object> adjustPathByReviewFeedback(
            Integer userId, Integer careerId, String reviewFeedback,
            Map<String, Integer> updatedScores) {
        
        return generateAdaptivePath(
            userId, careerId, null,
            updatedScores.getOrDefault("professionalScore", 70),
            updatedScores.getOrDefault("communicationScore", 70),
            updatedScores.getOrDefault("learningScore", 70),
            updatedScores.getOrDefault("pressureScore", 70),
            updatedScores.getOrDefault("logicScore", 70),
            15
        );
    }

    @Override
    public int saveLearningPath(LearningPath learningPath) {
        return 0;
    }

    @Override
    public List<LearningPath> getUserLearningPathHistory(Integer userId, Integer careerId) {
        return new ArrayList<>();
    }

    private Set<String> detectWeakDimensions(int professional, int communication, 
                                            int learning, int pressure, int logic) {
        Set<String> weakDimensions = new HashSet<>();
        int threshold = 70;
        
        if (professional < threshold) weakDimensions.add("专业能力");
        if (communication < threshold) weakDimensions.add("沟通能力");
        if (learning < threshold) weakDimensions.add("学习能力");
        if (pressure < threshold) weakDimensions.add("抗压能力");
        if (logic < threshold) weakDimensions.add("逻辑思维");
        
        return weakDimensions;
    }

    private boolean isWeakSkill(Skill skill, Set<String> weakDimensions) {
        if (skill.getCategory() == null) return false;
        
        for (String weak : weakDimensions) {
            if (skill.getCategory().contains(weak)) {
                return true;
            }
        }
        return false;
    }

    private double calculateRLScore(List<PathNode> pathNodes, int professional, 
                                   int communication, int learning, int pressure, int logic) {
        double baseScore = (professional + communication + learning + pressure + logic) / 5.0;
        long weakCount = pathNodes.stream().filter(PathNode::getIsWeakPoint).count();
        double weakPenalty = weakCount * 5;
        double rlScore = Math.max(0, baseScore - weakPenalty);
        return Math.min(100, rlScore);
    }
}
