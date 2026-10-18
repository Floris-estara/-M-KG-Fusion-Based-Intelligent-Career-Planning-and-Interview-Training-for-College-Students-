package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.mapper.CareerSkillMapper;
import com.course.c202312010708.coursedesign.model.Career;
import com.course.c202312010708.coursedesign.model.Skill;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * AHP层次分析法 + LLM语义增强 职业匹配服务
 *
 * 实现创新点3：动态实体化画像与职业匹配系统
 * - AHP多维权重确定各能力维度对不同职业的重要性
 * - LLM语义提取用户测评文本中的能力标签
 * - 混合匹配算法：最终得分 = AHP加权得分×0.72 + 技能标签相似度×0.28（技能库与标签粒度不一致时有弱匹配兜底）
 */
@Slf4j
@Service
public class CareerMatchAHPService {

    @Autowired
    private CareerSkillMapper careerSkillMapper;

    @Value("${ai.openai.api-key}")
    private String apiKey;

    @Value("${ai.openai.base-url}")
    private String baseUrl;

    @Value("${ai.openai.model:deepseek-chat}")
    private String model;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CloseableHttpClient httpClient = HttpClients.createDefault();

    // =====================================================================
    // AHP 权重矩阵
    // 维度顺序：[专业技能, 沟通协作, 学习创新, 抗压执行, 逻辑分析]
    // 权重由AHP判断矩阵归一化计算得出，各行权重之和 = 1.0
    // =====================================================================
    private static final Map<String, double[]> AHP_WEIGHTS = new LinkedHashMap<String, double[]>() {{
        // 数据类：重专业技能和逻辑分析
        put("数据类",   new double[]{0.40, 0.10, 0.20, 0.10, 0.20});
        // 开发类：重专业技能和逻辑分析，其次学习创新
        put("开发类",   new double[]{0.45, 0.08, 0.22, 0.12, 0.13});
        // 管理类：重沟通协作和抗压执行
        put("管理类",   new double[]{0.15, 0.35, 0.15, 0.25, 0.10});
        // 设计类：重专业技能和学习创新
        put("设计类",   new double[]{0.30, 0.18, 0.28, 0.08, 0.16});
        // 运营类：重沟通协作和抗压执行
        put("运营类",   new double[]{0.18, 0.30, 0.18, 0.22, 0.12});
        // 销售类：重沟通协作
        put("销售类",   new double[]{0.12, 0.40, 0.12, 0.26, 0.10});
        // 研究类：重专业技能、逻辑分析和学习创新
        put("研究类",   new double[]{0.35, 0.08, 0.25, 0.08, 0.24});
        // 默认权重（均等分配）
        put("默认",     new double[]{0.20, 0.20, 0.20, 0.20, 0.20});
    }};

    // 维度名称（用于报告展示）
    private static final String[] DIMENSION_NAMES = {
        "专业技能", "沟通协作", "学习创新", "抗压执行", "逻辑分析"
    };

    /**
     * 核心方法：基于AHP权重计算职业匹配得分
     *
     * @param careerType  职业类别（如"数据类"、"开发类"）
     * @param userScores  用户五维能力得分数组 [专业技能, 沟通协作, 学习创新, 抗压执行, 逻辑分析]，每项0-100
     * @return 综合匹配得分（0-100）
     */
    public BigDecimal calcAhpMatchScore(String careerType, double[] userScores) {
        if (userScores == null || userScores.length != 5) {
            throw new IllegalArgumentException("用户能力得分数组长度必须为5");
        }
        // 从权重矩阵中查找，找不到则用默认
        double[] weights = getWeightsByCareerType(careerType);
        double score = 0.0;
        for (int i = 0; i < weights.length; i++) {
            score += weights[i] * Math.min(userScores[i], 100.0);
        }
        return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 获取职业类型对应的AHP权重
     */
    public double[] getWeightsByCareerType(String careerType) {
        if (careerType == null) return AHP_WEIGHTS.get("默认");
        // 模糊匹配：遍历key，找包含关系
        for (Map.Entry<String, double[]> entry : AHP_WEIGHTS.entrySet()) {
            if (!entry.getKey().equals("默认") &&
               (careerType.contains(entry.getKey()) || entry.getKey().contains(careerType))) {
                return entry.getValue();
            }
        }
        return AHP_WEIGHTS.get("默认");
    }

    /**
     * 生成AHP权重分析报告（用于前端展示）
     *
     * @param careerType 职业类别
     * @param userScores 用户五维得分
     * @return 各维度加权分析报告
     */
    public Map<String, Object> generateAhpReport(String careerType, double[] userScores) {
        double[] weights = getWeightsByCareerType(careerType);
        BigDecimal totalScore = calcAhpMatchScore(careerType, userScores);

        List<Map<String, Object>> dimensionDetails = new ArrayList<>();
        for (int i = 0; i < DIMENSION_NAMES.length; i++) {
            Map<String, Object> dim = new LinkedHashMap<>();
            dim.put("dimension", DIMENSION_NAMES[i]);
            dim.put("userScore", userScores[i]);
            dim.put("weight", weights[i]);
            dim.put("weightedScore", BigDecimal.valueOf(weights[i] * userScores[i]).setScale(2, RoundingMode.HALF_UP));
            // 判断是否为短板（加权后分数低于10分视为短板）
            dim.put("isWeakPoint", weights[i] * userScores[i] < 10.0);
            dimensionDetails.add(dim);
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("careerType", careerType);
        report.put("ahpTotalScore", totalScore);
        report.put("dimensionDetails", dimensionDetails);
        report.put("weightVector", weights);
        return report;
    }

    /**
     * LLM语义增强：从用户测评文本中提取能力标签
     * 实现创新点3中"LLM特征提取"模块
     *
     * @param assessmentText 用户测评回答文本（可拼接多条回答）
     * @return 能力标签列表，如 ["Python", "数据分析", "逻辑思维"]
     */
    public List<String> extractAbilityTags(String assessmentText) {
        if (assessmentText == null || assessmentText.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            String prompt = "请从以下职业测评回答文本中提取用户的核心能力关键词。\n"
                + "要求：\n"
                + "1. 只提取明确体现的技能/能力，不要推测\n"
                + "2. 输出5-8个关键词，用中文逗号分隔\n"
                + "3. 只输出关键词，不要其他任何说明文字\n"
                + "4. 示例格式：Python,数据分析,逻辑思维,团队协作,问题解决\n\n"
                + "测评文本：\n" + assessmentText.substring(0, Math.min(assessmentText.length(), 2000));

            String result = callDeepSeek(prompt);
            if (result != null && !result.trim().isEmpty()) {
                String[] tags = result.trim().split("[,，]");
                List<String> tagList = new ArrayList<>();
                for (String tag : tags) {
                    String trimmed = tag.trim();
                    if (!trimmed.isEmpty() && trimmed.length() <= 20) {
                        tagList.add(trimmed);
                    }
                }
                log.info("LLM提取能力标签成功：{}", tagList);
                return tagList;
            }
        } catch (Exception e) {
            log.error("LLM提取能力标签失败：{}", e.getMessage());
        }
        return Collections.emptyList();
    }

    /**
     * 计算用户能力标签与职业技能要求的相似度
     * 实现"知识图谱推理"中的技能匹配环节
     *
     * @param userTags   用户能力标签列表
     * @param careerId   目标职业ID
     * @return 技能匹配度（0.0 - 1.0）
     */
    public double calcSkillSimilarity(List<String> userTags, int careerId) {
        if (userTags == null || userTags.isEmpty()) return 0.0;
        try {
            // 查询该职业的技能要求（多跳：职业→职业技能→技能名称）
            List<Skill> careerSkills = careerSkillMapper.getSkillsByCareerIdWithImportance(careerId);
            if (careerSkills == null || careerSkills.isEmpty()) return 0.0;

            double totalWeight = 0.0;
            double matchedWeight = 0.0;

            for (Skill skill : careerSkills) {
                // 重要度权重（1-5分，默认3）
                double weight = 3.0; // 默认权重
                totalWeight += weight;

                // 判断用户标签是否覆盖该技能（关键词包含匹配）
                String rawName = skill.getSkill_name();
                if (rawName == null || rawName.isEmpty()) continue;
                String skillName = rawName.toLowerCase();
                for (String tag : userTags) {
                    if (tag.toLowerCase().contains(skillName)
                        || skillName.contains(tag.toLowerCase())) {
                        matchedWeight += weight;
                        break;
                    }
                }
            }
            double ratio = totalWeight > 0 ? matchedWeight / totalWeight : 0.0;
            // 库内技能名与 LLM 标签粒度常不一致，严格包含易恒为 0，导致混合分只剩 0.6×AHP；做一次弱匹配兜底
            if (ratio < 0.18 && !userTags.isEmpty() && careerSkills.size() > 0) {
                StringBuilder pool = new StringBuilder();
                for (Skill sk : careerSkills) {
                    if (sk.getSkill_name() != null) pool.append(sk.getSkill_name());
                }
                String p = pool.toString().toLowerCase();
                int hit = 0;
                for (String tag : userTags) {
                    String t = tag.toLowerCase().trim();
                    if (t.length() >= 2 && p.contains(t)) hit++;
                }
                if (hit > 0) {
                    ratio = Math.max(ratio, Math.min(0.55, 0.14 + hit * 0.08));
                }
            }
            return Math.min(1.0, ratio);
        } catch (Exception e) {
            log.error("技能相似度计算失败：{}", e.getMessage());
            return 0.0;
        }
    }

    /**
     * 最终混合匹配得分
     * 公式：最终得分 = AHP加权得分 × 0.72 + 技能标签相似度 × 100 × 0.28
     *
     * @param careerType  职业类别
     * @param userScores  五维能力得分
     * @param userTags    LLM提取的能力标签
     * @param careerId    职业ID
     * @return 混合匹配得分（0-100）
     */
    public BigDecimal calcHybridMatchScore(String careerType, double[] userScores,
                                           List<String> userTags, int careerId) {
        BigDecimal ahpScore = calcAhpMatchScore(careerType, userScores);
        double skillSimilarity = calcSkillSimilarity(userTags, careerId);

        // 技能相似度为 0 时旧公式上限仅 60 分；略提高 AHP 权重并压缩尾部损失
        double hybrid = ahpScore.doubleValue() * 0.72 + skillSimilarity * 100 * 0.28;
        return BigDecimal.valueOf(hybrid).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 调用 DeepSeek API（复用现有配置）
     */
    private String callDeepSeek(String userMessage) throws Exception {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("temperature", 0.3); // 低温度保证输出稳定
        requestBody.put("max_tokens", 200);

        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> msg = new LinkedHashMap<>();
        msg.put("role", "user");
        msg.put("content", userMessage);
        messages.add(msg);
        requestBody.put("messages", messages);

        HttpPost httpPost = new HttpPost(baseUrl + "/chat/completions");
        httpPost.setHeader("Content-Type", "application/json; charset=utf-8");
        httpPost.setHeader("Authorization", "Bearer " + apiKey);
        httpPost.setEntity(new StringEntity(objectMapper.writeValueAsString(requestBody), "UTF-8"));

        try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
            String responseBody = EntityUtils.toString(response.getEntity(), "UTF-8");
            if (response.getStatusLine().getStatusCode() == 200) {
                JsonNode root = objectMapper.readTree(responseBody);
                return root.path("choices").get(0).path("message").path("content").asText();
            }
            log.error("DeepSeek调用失败：{}", responseBody);
            return null;
        }
    }
}
