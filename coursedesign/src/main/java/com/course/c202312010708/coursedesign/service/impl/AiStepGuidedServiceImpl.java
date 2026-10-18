package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.utils.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 结构化分步引导AI测评服务实现
 * 核心逻辑：
 * 1. 动态难度调整 - 根据回答质量调整下一步难度
 * 2. 容错机制 - 回答不足时展示选项+示例
 * 3. 特征提取 - 从每步回答中提取COMET/OCEAN/Holland特征
 */
@Service
@Slf4j
public class AiStepGuidedServiceImpl {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 步骤配置库（技术类情境A示例）
     */
    private static final Map<String, Map<Integer, Map<String, Object>>> STEP_CONFIGS = new HashMap<>();

    static {
        // 初始化步骤配置
        initStepConfigs();
    }

    /**
     * 初始化步骤配置
     */
    private static void initStepConfigs() {
        // 第1题：情境选择
        Map<Integer, Map<String, Object>> question1 = new HashMap<>();
        
        Map<String, Object> step1 = new HashMap<>();
        step1.put("title", "请选择你要完成的任务");
        step1.put("description", "基于你的技术类倾向，选择一个任务开始深度测评");
        step1.put("type", "choice");
        step1.put("options", Arrays.asList(
            createOption("A. 情境A（技术方向）", "3天完成销售趋势数据可视化页面（目标用户：业务同事）", "tech_sales_viz"),
            createOption("B. 情境B（通用方向）", "2天策划部门团建（预算8000元，20人）", "general_team_build")
        ));
        step1.put("featureTag", "COMET-KF");
        question1.put(1, step1);

        // 第1题-步2：目标确认
        Map<String, Object> step2 = new HashMap<>();
        step2.put("title", "你认为这个可视化页面的核心目标是什么？");
        step2.put("description", "选择一个主要目标，可补充额外想法");
        step2.put("type", "mix");
        step2.put("options", Arrays.asList(
            createOption("A. 数据准确展示", "确保数据无误", "accuracy"),
            createOption("B. 操作简单易懂", "用户易上手", "simplicity"),
            createOption("C. 图表美观直观", "视觉效果好", "beauty")
        ));
        step2.put("inputPlaceholder", "补充你的额外目标（可选）");
        step2.put("fallback", createFallback(true, "没关系！推荐选A（数据准确展示），这是数据可视化的基础。你是否认同？"));
        step2.put("featureTag", "COMET-KF");
        question1.put(2, step2);

        // 第1题-步3：行动规划（动态难度）
        Map<String, Object> step3 = new HashMap<>();
        step3.put("title", "第一步行动是什么？");
        step3.put("description", "选择你倾向的行动方式，并说明理由");
        step3.put("type", "mix");
        step3.put("options", Arrays.asList(
            createOption("A. 联系业务同事确认数据字段", "确保数据符合需求", "confirm_data"),
            createOption("B. 用Figma画简单原型", "确定图表布局", "prototype"),
            createOption("C. 整理销售数据表格", "提前处理数据格式", "prepare_data")
        ));
        step3.put("inputPlaceholder", "说明你选择的理由（如选A，理由是确保数据符合需求）");
        step3.put("fallback", createFallback(true, "选A可确保数据符合需求，避免后续返工。你是否同意这个建议？"));
        step3.put("featureTag", "COMET-KP");
        question1.put(3, step3);

        // 第1题-步4：反思总结
        Map<String, Object> step4 = new HashMap<>();
        step4.put("title", "你认为完成这个任务最大的挑战是什么？");
        step4.put("description", "选择一个主要挑战，并说明如何应对");
        step4.put("type", "mix");
        step4.put("options", Arrays.asList(
            createOption("A. 数据不准确", "数据质量问题", "data_quality"),
            createOption("B. 图表不直观", "可视化效果不佳", "visualization"),
            createOption("C. 时间不够用", "时间压力", "time_pressure")
        ));
        step4.put("inputPlaceholder", "说明你的应对方案（如选A，方案是与业务部确认数据来源）");
        step4.put("fallback", createFallback(true, "常见挑战是数据准确性。你可以通过与业务部确认数据来源来应对。"));
        step4.put("featureTag", "COMET-KC");
        question1.put(4, step4);

        STEP_CONFIGS.put("tech_q1", question1);
    }

    /**
     * 创建选项对象
     */
    private static Map<String, Object> createOption(String label, String description, String value) {
        Map<String, Object> option = new HashMap<>();
        option.put("label", label);
        option.put("description", description);
        option.put("value", value);
        return option;
    }

    /**
     * 创建容错配置
     */
    private static Map<String, Object> createFallback(boolean showOptions, String tip) {
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("showOptions", showOptions);
        fallback.put("tip", tip);
        return fallback;
    }

    /**
     * 获取结构化问题
     */
    public Result getStepGuidedQuestion(Long assessmentId, Integer currentQuestion, 
                                       Integer currentStep, String lastAnswer, String answerQuality) {
        try {
            // 1. 获取问题配置
            String questionKey = "tech_q" + currentQuestion;
            Map<Integer, Map<String, Object>> questionConfig = STEP_CONFIGS.get(questionKey);
            
            if (questionConfig == null) {
                return Result.error("问题配置不存在");
            }

            Map<String, Object> stepConfig = questionConfig.get(currentStep);
            if (stepConfig == null) {
                return Result.error("步骤配置不存在");
            }

            // 2. 根据回答质量调整难度
            String nextDifficulty = "medium";
            if ("high".equals(answerQuality)) {
                nextDifficulty = "high"; // 深化提问
            } else if ("low".equals(answerQuality)) {
                nextDifficulty = "low"; // 简化提问
            }

            // 3. 构建返回数据
            Map<String, Object> data = new HashMap<>();
            data.put("questionId", questionKey + "_step" + currentStep);
            data.put("title", stepConfig.get("title"));
            data.put("description", stepConfig.get("description"));
            data.put("type", stepConfig.get("type"));
            data.put("options", stepConfig.get("options"));
            data.put("inputPlaceholder", stepConfig.getOrDefault("inputPlaceholder", ""));
            data.put("fallback", stepConfig.get("fallback"));
            data.put("featureTag", stepConfig.get("featureTag"));
            data.put("nextDifficulty", nextDifficulty);

            log.info("返回结构化问题，题序: {}, 步序: {}, 难度: {}", currentQuestion, currentStep, nextDifficulty);
            return Result.ok(data);

        } catch (Exception e) {
            log.error("获取结构化问题失败", e);
            return Result.error("获取问题失败: " + e.getMessage());
        }
    }

    /**
     * 提交步骤答案
     */
    public Result submitStepAnswer(Long assessmentId, Integer currentQuestion, Integer currentStep,
                                   String selectedOptions, String supplement, String answerQuality) {
        try {
            // 1. 评估回答质量
            String quality = evaluateAnswerQuality(selectedOptions, supplement);
            
            // 2. 提取特征标签
            List<String> featureTags = extractFeatureTags(currentQuestion, currentStep, selectedOptions);
            
            // 3. 保存答案到数据库
            Map<String, Object> answer = new HashMap<>();
            answer.put("step", currentStep);
            answer.put("selectedOptions", selectedOptions);
            answer.put("supplement", supplement);
            answer.put("quality", quality);
            answer.put("featureTags", featureTags);
            answer.put("timestamp", System.currentTimeMillis());
            
            // TODO: 保存到数据库
            log.info("保存步骤答案，题序: {}, 步序: {}, 质量: {}", currentQuestion, currentStep, quality);

            // 4. 判断是否进入下一步或下一题
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("quality", quality);
            result.put("featureTags", featureTags);
            
            if (currentStep < 4) {
                result.put("nextStep", currentStep + 1);
            } else if (currentQuestion < 5) {
                result.put("nextQuestion", currentQuestion + 1);
                result.put("nextStep", 1);
            } else {
                result.put("completed", true);
            }

            return Result.ok(result);

        } catch (Exception e) {
            log.error("提交步骤答案失败", e);
            return Result.error("提交失败: " + e.getMessage());
        }
    }

    /**
     * 评估回答质量
     */
    private String evaluateAnswerQuality(String selectedOptions, String supplement) {
        int supplementLength = supplement != null ? supplement.trim().length() : 0;
        int optionCount = selectedOptions != null ? selectedOptions.split(",").length : 0;

        if (supplementLength >= 20 && optionCount > 0) {
            return "high";
        } else if (supplementLength >= 10 || optionCount > 0) {
            return "medium";
        } else {
            return "low";
        }
    }

    /**
     * 提取特征标签（用于后续AI分析）
     */
    private List<String> extractFeatureTags(Integer currentQuestion, Integer currentStep, String selectedOptions) {
        List<String> tags = new ArrayList<>();
        
        // 根据题序和步序添加COMET维度标签
        if (currentQuestion == 1 && currentStep == 1) {
            tags.add("COMET-KF");
        } else if (currentQuestion == 1 && currentStep == 2) {
            tags.add("COMET-KF");
        } else if (currentQuestion == 1 && currentStep == 3) {
            tags.add("COMET-KP");
        } else if (currentQuestion == 1 && currentStep == 4) {
            tags.add("COMET-KC");
        }

        // 根据选项添加Holland职业兴趣标签
        if (selectedOptions != null && selectedOptions.contains("0")) {
            tags.add("Holland-研究型");
        } else if (selectedOptions != null && selectedOptions.contains("1")) {
            tags.add("Holland-艺术型");
        }

        return tags;
    }

    /**
     * 获取测评进度
     */
    public Result getStepProgress(Long assessmentId) {
        try {
            // TODO: 从数据库获取当前进度
            Map<String, Object> progress = new HashMap<>();
            progress.put("currentQuestion", 1);
            progress.put("currentStep", 1);
            progress.put("progressPercent", 5);
            progress.put("answeredCount", 0);
            progress.put("totalQuestions", 5);
            progress.put("totalSteps", 20); // 5题 × 4步

            return Result.ok(progress);

        } catch (Exception e) {
            log.error("获取进度失败", e);
            return Result.error("获取进度失败: " + e.getMessage());
        }
    }

    /**
     * 获取快捷示例
     */
    public Result getQuickExamples(Integer currentQuestion, Integer currentStep) {
        try {
            List<String> examples = new ArrayList<>();

            if (currentQuestion == 1 && currentStep == 2) {
                examples.add("选A，核心目标是数据准确展示");
                examples.add("选B和C，操作简单且美观");
            } else if (currentQuestion == 1 && currentStep == 3) {
                examples.add("选A，先确认数据字段避免返工");
                examples.add("选B，用原型确定布局");
            } else if (currentQuestion == 1 && currentStep == 4) {
                examples.add("选A，通过与业务部确认数据来源应对");
                examples.add("选C，通过提前规划时间应对");
            }

            return Result.ok(examples);

        } catch (Exception e) {
            log.error("获取快捷示例失败", e);
            return Result.error("获取示例失败: " + e.getMessage());
        }
    }
}
