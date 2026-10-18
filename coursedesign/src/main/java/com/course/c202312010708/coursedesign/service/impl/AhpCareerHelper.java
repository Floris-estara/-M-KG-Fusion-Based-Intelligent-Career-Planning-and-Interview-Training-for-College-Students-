package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.model.UserPortrait;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * AHP职业匹配辅助类（静态工具方法）
 * 供 AiAssessmentServiceImpl 调用，实现测评->职业匹配链路中的AHP增强
 */
@Slf4j
public class AhpCareerHelper {

    private static final ObjectMapper mapper = new ObjectMapper();

    /**
     * 深度测评 COMET→AHP 结果与简历侧 employmentAbilityScores 融合时，简历（硬实力证据）权重。
     */
    public static final double RESUME_MERGE_WEIGHT_WITH_COMET = 0.40;

    /**
     * 统一引擎 / 前端传入五维与简历融合时，简历侧权重（略低于测评，避免覆盖作答结果）。
     */
    public static final double RESUME_MERGE_WEIGHT_WITH_CLIENT_DIMS = 0.38;

    /**
     * smartCareerMatch 等手动录入五维与简历融合权重。
     */
    public static final double RESUME_MERGE_WEIGHT_WITH_MANUAL_DIMS = 0.38;

    /**
     * COMET 8维 → AHP 5维 得分转换
     * 映射规则：
     *   专业技能 = (直观性展示 + 功能性) / 2
     *   沟通协作 = (使用价值导向 + 社会接受度) / 2
     *   学习创新 = (创造性 + 工作过程导向) / 2
     *   抗压执行 = (经济性 + 环保性) / 2
     *   逻辑分析 = (使用价值导向 + 工作过程导向) / 2
     */
    @SuppressWarnings("unchecked")
    public static double[] convertCometToAhpScores(Object radarScores) {
        double[] def = {70.0, 65.0, 70.0, 65.0, 70.0};
        if (radarScores == null) return def;
        try {
            Map<String, Object> s;
            if (radarScores instanceof Map) {
                s = (Map<String, Object>) radarScores;
            } else {
                s = mapper.readValue(radarScores.toString(), Map.class);
            }
            double kf1 = getVal(s, "直观性展示", 70);
            double kf2 = getVal(s, "功能性", 70);
            double kp1 = getVal(s, "使用价值导向", 65);
            double kp2 = getVal(s, "经济性", 65);
            double kp3 = getVal(s, "工作过程导向", 65);
            double kc1 = getVal(s, "社会接受度", 65);
            double kc2 = getVal(s, "环保性", 65);
            double kc3 = getVal(s, "创造性", 70);
            return new double[]{
                (kf1 + kf2) / 2.0,
                (kp1 + kc1) / 2.0,
                (kc3 + kp3) / 2.0,
                (kp2 + kc2) / 2.0,
                (kp1 + kp3) / 2.0
            };
        } catch (Exception e) {
            log.warn("COMET→AHP转换失败，使用默认值", e);
            return def;
        }
    }

    /**
     * 将雷达/测评中的单维得分规范到 0–100。
     * 常见错误：模型输出 0.82 表示 82% 却被当作 0.82 分参与加权，导致 AHP 极低。
     */
    public static double toScore0To100(Object v, double d) {
        if (v == null) return d;
        double raw;
        try {
            if (v instanceof Number) {
                raw = ((Number) v).doubleValue();
            } else {
                String s = v.toString().trim().replace("%", "");
                if (s.isEmpty()) return d;
                raw = Double.parseDouble(s);
            }
        } catch (Exception e) {
            return d;
        }
        if (raw > 0 && raw <= 1.0) {
            return Math.min(100.0, raw * 100.0);
        }
        return Math.max(0.0, Math.min(100.0, raw));
    }

    private static double getVal(Map<String, Object> s, String k, double d) {
        return toScore0To100(s.get(k), d);
    }

    /**
     * 从职业名称推断职业类别（用于AHP权重矩阵选择）
     * 注意：「算法工程师」同时含「算法」与「工程师」，必须先判工程向，否则会误归为「数据类」。
     */
    public static String inferCareerType(String jobName) {
        if (jobName == null) return "默认";
        String j = jobName.trim();
        if (j.contains("管理") || j.contains("经理") || j.contains("总监")) return "管理类";
        if (j.contains("销售") || j.contains("客服") || j.contains("商务")) return "销售类";
        if (j.contains("设计") || j.contains("UI") || j.contains("UX")) return "设计类";
        if (j.contains("运营") || j.contains("市场") || j.contains("推广")) return "运营类";
        // 数开 / 大数据工程 → 开发类
        if ((j.contains("数据") && (j.contains("开发") || j.contains("工程"))) || j.contains("数据开发")) {
            return "开发类";
        }
        // 算法/ML 工程岗（简历与目标职业最常见）
        if ((j.contains("算法") || j.contains("机器学习") || j.contains("深度学习") || j.contains("机器智能"))
                && (j.contains("工程") || j.contains("工程师") || j.contains("研发") || j.contains("开发"))) {
            return "开发类";
        }
        // 算法/ML 研究向
        if ((j.contains("算法") || j.contains("机器学习")) && (j.contains("研究") || j.contains("科学家"))) {
            return "研究类";
        }
        if (j.contains("数据") || j.contains("分析")) return "数据类";
        if (j.contains("开发") || j.contains("工程师") || j.contains("程序")) return "开发类";
        if (j.contains("研究") || j.contains("科研") || j.contains("学术")) return "研究类";
        return "默认";
    }

    /**
     * AHP加权计算职业匹配得分
     * 权重矩阵由层次分析法归一化得出，各行之和=1.0
     */
    public static BigDecimal calcAhpScore(String careerType, double[] scores) {
        Map<String, double[]> w = new HashMap<>();
        w.put("数据类", new double[]{0.40, 0.10, 0.20, 0.10, 0.20});
        w.put("开发类", new double[]{0.45, 0.08, 0.22, 0.12, 0.13});
        w.put("管理类", new double[]{0.15, 0.35, 0.15, 0.25, 0.10});
        w.put("设计类", new double[]{0.30, 0.18, 0.28, 0.08, 0.16});
        w.put("运营类", new double[]{0.18, 0.30, 0.18, 0.22, 0.12});
        w.put("销售类", new double[]{0.12, 0.40, 0.12, 0.26, 0.10});
        w.put("研究类", new double[]{0.35, 0.08, 0.25, 0.08, 0.24});
        double[] wt = w.getOrDefault(careerType, new double[]{0.20, 0.20, 0.20, 0.20, 0.20});
        double r = 0;
        for (int i = 0; i < wt.length; i++) r += wt[i] * scores[i];
        return BigDecimal.valueOf(r).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * 将用户画像 JSON 中的 employmentAbilityScores 解析为 AHP 五维（与 CareerMatchAHPService 维度顺序一致）。
     * 映射依据 Node 端 computeEmploymentAbilityScores：四维 + subScores 子项。
     * 顺序：[专业技能, 沟通协作, 学习创新, 抗压执行, 逻辑分析]
     */
    @SuppressWarnings("unchecked")
    public static double[] convertEmploymentToAhpFive(Map<String, Object> employmentRoot) {
        if (employmentRoot == null || employmentRoot.isEmpty()) {
            return null;
        }
        Map<String, Object> dim = employmentRoot.get("dimensionScores") instanceof Map
                ? (Map<String, Object>) employmentRoot.get("dimensionScores")
                : Collections.emptyMap();
        Map<String, Object> sub = employmentRoot.get("subScores") instanceof Map
                ? (Map<String, Object>) employmentRoot.get("subScores")
                : Collections.emptyMap();

        double br = toScore0To100(dim.get("basicRequirementScore"), 68);
        double occ = toScore0To100(dim.get("occupationalSkillScore"), 68);
        double pq = toScore0To100(dim.get("professionalQualityScore"), 65);
        double dev = toScore0To100(dim.get("developmentPotentialScore"), 68);

        double skillMatch = sub.containsKey("skillMatchScore")
                ? toScore0To100(sub.get("skillMatchScore"), occ)
                : occ;
        double hardSkill = toScore0To100(sub.get("hardSkillScore"), 62);
        double communication = sub.containsKey("communicationScore")
                ? toScore0To100(sub.get("communicationScore"), pq * 0.86)
                : pq * 0.86;
        double pressure = sub.containsKey("pressureScore")
                ? toScore0To100(sub.get("pressureScore"), pq * 0.74)
                : pq * 0.74;
        double innovation = sub.containsKey("innovationScore")
                ? toScore0To100(sub.get("innovationScore"), dev * 0.88)
                : dev * 0.88;
        double learnC = toScore0To100(sub.get("learningCommitmentScore"), 66);
        double internAb = toScore0To100(sub.get("internshipAbilityScore"), 62);
        double proj = toScore0To100(sub.get("projectScore"), 62);

        communication = Math.max(communication, pq * 0.80);
        double d0 = 0.50 * occ + 0.26 * skillMatch + 0.14 * br + 0.10 * hardSkill;
        double d1 = communication;
        double d2 = 0.40 * dev + 0.32 * innovation + 0.28 * learnC;
        double d3 = 0.46 * pressure + 0.30 * internAb + 0.24 * proj;
        double d4 = 0.42 * occ + 0.30 * skillMatch + 0.28 * innovation;

        return new double[]{
                clamp100(d0), clamp100(d1), clamp100(d2), clamp100(d3), clamp100(d4)
        };
    }

    private static double clamp100(double x) {
        return Math.max(0.0, Math.min(100.0, x));
    }

    /**
     * 从 user_portrait.comprehensive_analysis / development_suggestion JSON 中取出 employmentAbilityScores 块。
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> extractEmploymentAbilityBlock(String json) {
        if (json == null || json.trim().isEmpty() || !json.trim().startsWith("{")) {
            return null;
        }
        try {
            Map<String, Object> root = mapper.readValue(json, Map.class);
            Object e = root.get("employmentAbilityScores");
            if (e instanceof Map) {
                return (Map<String, Object>) e;
            }
            Object ip = root.get("initialPortrait");
            if (ip instanceof Map) {
                Object e2 = ((Map<String, Object>) ip).get("employmentAbilityScores");
                if (e2 instanceof Map) {
                    return (Map<String, Object>) e2;
                }
            }
        } catch (Exception ex) {
            log.debug("extractEmploymentAbilityBlock parse skip: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 从用户画像行解析简历侧 AHP 五维；无有效 employmentAbilityScores 时返回 null。
     */
    public static double[] tryExtractResumeAhpFiveFromUserPortrait(UserPortrait portrait) {
        if (portrait == null) {
            return null;
        }
        Map<String, Object> block = extractEmploymentAbilityBlock(portrait.getComprehensive_analysis());
        if (block == null) {
            block = extractEmploymentAbilityBlock(portrait.getDevelopment_suggestion());
        }
        if (block == null || block.isEmpty()) {
            return null;
        }
        double[] five = convertEmploymentToAhpFive(block);
        if (five == null) {
            return null;
        }
        log.debug("employmentAbilityScores→AHP五维: [{},{},{},{},{}]", five[0], five[1], five[2], five[3], five[4]);
        return five;
    }

    /**
     * 将测评侧 AHP 五维与简历侧五维做凸组合。resume 为 null 时返回 primary 的拷贝。
     */
    public static double[] mergeAhpVectors(double[] primary, double[] resume, double resumeWeight) {
        double[] base = (primary != null && primary.length == 5)
                ? primary.clone()
                : new double[]{70.0, 68.0, 70.0, 66.0, 70.0};
        if (resume == null || resume.length != 5) {
            return base;
        }
        double w = Math.max(0.0, Math.min(1.0, resumeWeight));
        double[] out = new double[5];
        for (int i = 0; i < 5; i++) {
            out[i] = clamp100((1.0 - w) * base[i] + w * resume[i]);
        }
        return out;
    }
}
