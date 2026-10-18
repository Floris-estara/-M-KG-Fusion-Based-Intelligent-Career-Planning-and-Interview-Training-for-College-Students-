package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.mapper.ReviewMapper;
import com.course.c202312010708.coursedesign.model.*;
import com.course.c202312010708.coursedesign.service.ReviewService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@Transactional
public class ReviewServiceImpl implements ReviewService {

    @Autowired
    private ReviewMapper reviewMapper;

    @Value("${ai.openai.api-key:}")
    private String apiKey;

    @Value("${ai.openai.base-url:https://open.bigmodel.cn/api/paas/v4}")
    private String baseUrl;

    @Value("${ai.openai.model:glm-4}")
    private String model;

    @Value("${ai.openai.temperature:0.7}")
    private Double temperature;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CloseableHttpClient httpClient = HttpClients.createDefault();

    // ============== 核心AI功能 ==============

    @Override
    public String generateWelcomeMessage(String userId, String userName) {
        try {
            log.info("生成欢迎消息，用户: {}", userName);

            String prompt = String.format(
                    "你是一个专业的职业规划AI顾问。用户【%s】(ID: %s)需要完成月度轻量复评。\n" +
                            "请用中文生成一个友好的开场白（100字以内），介绍本次复评的目的和流程。\n" +
                            "语气：亲切、专业、有鼓励性\n" +
                            "要求：只返回中文开场白内容，不要其他解释",
                    userName, userId
            );

            Map<String, Object> requestBody = createChatRequest(prompt);
            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);

            String welcomeMessage = jsonNode.path("choices").get(0).path("message").path("content").asText();
            log.info("生成的欢迎消息: {}", welcomeMessage);

            return welcomeMessage;

        } catch (Exception e) {
            log.error("生成欢迎消息失败: {}", e.getMessage());
            return "嗨～ 距离上次测评已经1个月啦！为了更新你的能力画像，我们准备了5个简单问题，3分钟即可完成。复评结果将帮助优化你的学习路径，让规划更贴合你的最新状态～ 现在开始吧！";
        }
    }

    @Override
    public Map<String, Object> generateQuestion(String sessionId, Map<String, Object> previousAnswers, String dimension) {
        log.info("=== 开始生成问题 ===");
        log.info("维度: {}, 会话ID: {}, 历史答案数: {}", dimension, sessionId, previousAnswers.size());

        try {
            // 1. 构建提示词
            String prompt = buildQuestionPrompt(dimension, previousAnswers);
            log.info("AI提示词长度: {}", prompt.length());

            // 2. 调用AI
            Map<String, Object> requestBody = createChatRequest(prompt);
            log.info("调用AI服务...");

            String rawResponse = callAIAPI(requestBody);
            log.info("AI原始响应长度: {}", rawResponse.length());

            // 3. 解析响应
            JsonNode jsonNode = objectMapper.readTree(rawResponse);
            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();
            log.info("AI返回内容长度: {}", content.length());
            log.info("AI返回内容前200字符: {}", content.substring(0, Math.min(200, content.length())));

            // 4. 清理和解析内容
            String cleanedContent = cleanAIResponse(content);
            log.info("清理后内容长度: {}", cleanedContent.length());

            Map<String, Object> aiQuestion = objectMapper.readValue(cleanedContent, Map.class);

            // 5. 验证必需字段
            validateQuestionData(aiQuestion, dimension);

            log.info("✅ AI问题生成成功: {}", aiQuestion.get("question"));
            return aiQuestion;

        } catch (Exception e) {
            log.error("❌ 生成AI问题失败: {}", e.getMessage(), e);
            log.info("使用默认问题作为降级方案");
            return getDefaultQuestion(dimension);
        }
    }

    @Override
    public String analyzeAnswers(String sessionId, Map<String, Object> allAnswers, String userId) {
        try {
            log.info("分析答案，会话ID: {}, 答案数: {}", sessionId, allAnswers.size());

            // 使用改进的提示词，现在只传入两个参数
            String prompt = buildFriendlyAnalysisPrompt(sessionId);

            log.info("分析提示词长度: {}", prompt.length());
            log.info("提示词前300字符: {}", prompt.substring(0, Math.min(300, prompt.length())));

            Map<String, Object> requestBody = createChatRequest(prompt);
            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);

            String analysis = jsonNode.path("choices").get(0).path("message").path("content").asText();

            log.info("AI分析报告长度: {}", analysis.length());
            log.info("报告预览: {}", analysis.substring(0, Math.min(200, analysis.length())));

            // 清理可能的markdown标记和JSON残留
            analysis = cleanAnalysisReport(analysis);

            // 验证是否是中文
            if (!isChineseContent(analysis)) {
                log.warn("AI返回的报告不是中文，重新生成或使用默认");
                return generateSpecificReport(sessionId);
            }

            // 验证报告质量
            if (isVagueAnalysis(analysis)) {
                log.warn("AI报告过于笼统，重新生成");
                return generateSpecificReport(sessionId);
            }

            return analysis;

        } catch (Exception e) {
            log.error("分析答案失败: {}", e.getMessage(), e);
            return generateSpecificReport(sessionId);
        }
    }

    /**
     * 构建友好分析提示词 - 基于具体问答数据
     */
    private String buildFriendlyAnalysisPrompt(String sessionId) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("你是一名亲切、专业的职业规划顾问，正在为一位用户进行月度职业复评。请基于用户的具体回答，用中文写一份具体、个性化的复评报告。\n\n");

        try {
            // 获取所有问题和对应的答案
            List<ReviewQuestion> questions = reviewMapper.getQuestionsBySessionId(sessionId);
            List<UserAnswer> answers = reviewMapper.getAnswersBySessionId(sessionId);

            if (questions.isEmpty() || answers.isEmpty()) {
                log.warn("问题或答案为空，使用简化提示词");
                return getDefaultAnalysisPrompt();
            }

            prompt.append("【用户的具体回答】\n");

            Map<String, String> questionMap = new HashMap<>();
            for (ReviewQuestion q : questions) {
                questionMap.put(q.getId(), q.getQuestionText());
            }

            int answerCount = 1;
            for (UserAnswer answer : answers) {
                String questionText = questionMap.get(answer.getQuestionId());
                if (questionText != null && answer.getSelectedOption() != null) {
                    prompt.append("问题").append(answerCount).append(": ").append(questionText).append("\n");
                    prompt.append("用户回答: 选择了选项 ").append(answer.getSelectedOption());

                    // 获取选项的具体内容
                    List<QuestionOption> options = reviewMapper.getOptionsByQuestionId(answer.getQuestionId());
                    if (options != null && !options.isEmpty()) {
                        for (QuestionOption option : options) {
                            if (option.getOptionKey().equals(answer.getSelectedOption())) {
                                prompt.append(" (").append(option.getOptionText()).append(")");
                                break;
                            }
                        }
                    }

                    if (StringUtils.isNotBlank(answer.getCustomAnswer()) && !"null".equals(answer.getCustomAnswer())) {
                        prompt.append("\n补充说明: ").append(answer.getCustomAnswer());
                    }
                    prompt.append("\n\n");
                    answerCount++;
                }
            }
        } catch (Exception e) {
            log.error("构建提示词时获取数据失败: {}", e.getMessage());
            return getDefaultAnalysisPrompt();
        }

        prompt.append("【报告要求】\n");
        prompt.append("1. 请用中文撰写报告，语言亲切自然\n");
        prompt.append("2. 报告必须是具体、个性化的，要基于上面的每个具体回答进行分析\n");
        prompt.append("3. 不要使用笼统、模糊的语言（如'在某些方面'、'在某些情况下'、'一般来说'）\n");
        prompt.append("4. 要针对用户的具体选择给出具体建议\n");
        prompt.append("5. 报告结构：\n");
        prompt.append("   - 开头：用🎉等表情符号欢迎，个性化问候\n");
        prompt.append("   - 详细分析：针对至少2个问题的回答进行分析，要提到具体的选项\n");
        prompt.append("   - 关键发现：2-3个基于具体回答的发现\n");
        prompt.append("   - 个性化建议：3-4条基于用户选择的建议\n");
        prompt.append("   - 结尾：用🚀或🌟等表情鼓励\n");
        prompt.append("6. 字数：300-400字\n");
        prompt.append("7. 重点：一定要引用具体的回答内容，比如'看到你在问题1中选择了...'\n");
        prompt.append("8. 不要使用JSON格式，不要有代码标记\n\n");

        prompt.append("【良好示例】\n");
        prompt.append("🎉 月度复评完成啦！\n\n");
        prompt.append("✨ 看到你在问题1中选择了'A. 兴趣大幅提升'，这说明你对目标职业的热情在增加，是个很好的信号！\n");
        prompt.append("而在问题2中你选择了'B. 稳步推进'，表明你的学习节奏保持得很好，能够按照计划前进。\n\n");
        prompt.append("📌 我的发现：\n");
        prompt.append("1. 你对职业方向越来越明确\n");
        prompt.append("2. 学习规划执行得很到位\n\n");
        prompt.append("💡 给你的建议：\n");
        prompt.append("1. 继续保持当前的学习热情\n");
        prompt.append("2. 可以把大目标分解成每周小任务\n");
        prompt.append("3. 多关注行业动态，拓展视野\n\n");
        prompt.append("🚀 接下来一个月，继续保持这个势头，你会越来越优秀的！加油！\n\n");

        prompt.append("现在请基于上面的用户具体回答，生成中文分析报告：");

        return prompt.toString();
    }

    /**
     * 检查内容是否是中文
     */
    private boolean isChineseContent(String text) {
        if (StringUtils.isBlank(text)) return false;

        int chineseCount = 0;
        int totalCount = 0;

        for (char c : text.toCharArray()) {
            if (c >= 0x4E00 && c <= 0x9FFF) { // 中文字符范围
                chineseCount++;
            }
            if (!Character.isWhitespace(c)) {
                totalCount++;
            }
        }

        // 如果中文字符占比超过30%，认为是中文
        return totalCount > 0 && (float) chineseCount / totalCount > 0.3;
    }

    /**
     * 清理分析报告，移除可能的技术格式标记
     */
    private String cleanAnalysisReport(String report) {
        if (report == null || report.trim().isEmpty()) {
            return generateSpecificReport("default");
        }

        String cleaned = report.trim();

        // 移除常见的代码块标记
        cleaned = cleaned.replaceAll("^```[\\s\\S]*?```", "");
        cleaned = cleaned.replaceAll("^```", "");
        cleaned = cleaned.replaceAll("```$", "");

        // 移除JSON格式的残留
        cleaned = cleaned.replaceAll("\\{\\s*\"[^\"]*\"\\s*:[^}]*\\}", "");
        cleaned = cleaned.replaceAll("\"overallProgress\"\\s*:", "");
        cleaned = cleaned.replaceAll("\"keyFindings\"\\s*:", "");
        cleaned = cleaned.replaceAll("\"improvementSuggestions\"\\s*:", "");
        cleaned = cleaned.replaceAll("\"learningPathAdjustments\"\\s*:", "");

        // 移除其他技术性词语
        cleaned = cleaned.replaceAll("\\[JSON\\]", "");
        cleaned = cleaned.replaceAll("JSON格式", "");

        // 如果清理后内容太短，用默认报告
        if (cleaned.length() < 100) {
            log.warn("清理后报告太短，使用默认报告");
            return getDefaultFriendlyReport();
        }

        return cleaned;
    }

    /**
     * 检查报告是否过于笼统
     */
    private boolean isVagueAnalysis(String analysis) {
        if (analysis == null || analysis.length() < 150) return true;

        // 检查是否包含常见笼统词汇
        String[] vagueKeywords = {
                "在某些方面", "在某些情况下", "一般来说", "通常来说",
                "根据您的回答", "基于您的选择", "笼统地说", "大概",
                "可能", "或许", "总的来说", "整体上", "一般来说"
        };

        String lowerAnalysis = analysis.toLowerCase();
        int vagueCount = 0;
        for (String keyword : vagueKeywords) {
            if (lowerAnalysis.contains(keyword)) {
                vagueCount++;
            }
        }

        // 如果有超过2个笼统词汇，或者没有具体问题引用
        boolean hasSpecificReference = lowerAnalysis.contains("问题") ||
                lowerAnalysis.contains("选择了") ||
                lowerAnalysis.contains("选项");

        return vagueCount > 2 || !hasSpecificReference;
    }

    /**
     * 生成具体报告 - 降级方案
     */
    private String generateSpecificReport(String sessionId) {
        try {
            // 获取具体的问答数据
            List<ReviewQuestion> questions = reviewMapper.getQuestionsBySessionId(sessionId);
            List<UserAnswer> answers = reviewMapper.getAnswersBySessionId(sessionId);

            if (questions.isEmpty() || answers.isEmpty()) {
                return getDefaultFriendlyReport();
            }

            StringBuilder report = new StringBuilder();
            report.append("🎉 月度复评完成！基于你的具体回答，我的分析如下：\n\n");

            // 总结每个问题的回答
            int analyzedCount = 0;
            for (int i = 0; i < Math.min(questions.size(), answers.size()); i++) {
                ReviewQuestion q = questions.get(i);
                UserAnswer a = answers.get(i);

                if (q != null && a != null && a.getSelectedOption() != null) {
                    report.append("📌 在问题").append(i + 1).append(" '").append(q.getQuestionText()).append("' 中，");
                    report.append("你选择了").append(a.getSelectedOption()).append("。");

                    // 根据选择给出具体分析
                    switch (a.getSelectedOption()) {
                        case "A":
                            report.append("这表明你有很强的积极性和明确的方向感。");
                            break;
                        case "B":
                            report.append("这说明你保持稳定，按计划推进。");
                            break;
                        case "C":
                            report.append("这可能意味着你遇到了一些挑战或困惑。");
                            break;
                        case "D":
                            report.append("这显示你正在重新思考或调整方向。");
                            break;
                    }
                    report.append("\n\n");
                    analyzedCount++;

                    if (analyzedCount >= 2) break; // 只分析前2个问题
                }
            }

            report.append("💡 具体建议：\n");
            report.append("1. 基于你的选择，建议你继续保持当前的学习节奏\n");
            report.append("2. 针对你的具体回答，可以尝试设定更细化的周目标\n");
            report.append("3. 根据你的进展，建议多关注实践项目\n\n");

            report.append("🚀 接下来的重点应该放在把学到的知识应用到实际项目中。继续加油！");

            return report.toString();

        } catch (Exception e) {
            log.error("生成具体报告失败: {}", e.getMessage());
            return getDefaultFriendlyReport();
        }
    }

    /**
     * 获取默认分析提示词
     */
    private String getDefaultAnalysisPrompt() {
        return "你是一名职业规划顾问。请用中文写一份月度复评报告，包含：\n" +
                "1. 亲切的开场问候\n" +
                "2. 整体进展评价\n" +
                "3. 2-3个具体发现\n" +
                "4. 3-4条实用建议\n" +
                "5. 鼓励的结尾\n" +
                "要求：语言亲切自然，用中文撰写，不要使用笼统词汇。";
    }

    /**
     * 获取默认友好报告
     */
    private String getDefaultFriendlyReport() {
        return "🎉 月度复评完成！\n\n" +
                "✨ 整体来看，你这个月在职业规划上保持了良好的进展，对自己的发展方向有明确的认识，也在稳步推进中。\n\n" +
                "📌 主要发现：\n" +
                "1. 你在目标设定方面思路清晰\n" +
                "2. 学习进度基本符合预期\n" +
                "3. 可以加强对行业动态的关注\n\n" +
                "💡 给你的建议：\n" +
                "1. 尝试将大目标分解为每周可执行的小任务\n" +
                "2. 多和同行交流，了解行业最新趋势\n" +
                "3. 定期记录学习心得，方便回顾调整\n\n" +
                "🚀 接下来一个月，可以重点关注1-2个核心技能的提升。继续加油，相信你会越来越棒！";
    }

    @Override
    public String generateId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    @Override
    public Map<String, Object> generateFriendlyAnalysis(String sessionId, Map<String, Object> allAnswers, String userId) {
        return Map.of();
    }

    // ============== 业务功能实现 ==============

    @Override
    public Map<String, Object> initReview(String userId, String userName) {
        try {
            log.info("初始化复评，用户ID: {}, 用户名: {}", userId, userName);

            // 检查是否有活跃会话
            ReviewSession activeSession = reviewMapper.getActiveReviewSessionByUserId(userId);
            if (activeSession != null) {
                log.info("发现活跃会话: {}", activeSession.getId());
                return createResponse(true, "继续现有会话", activeSession);
            }

            // 创建新会话
            String sessionId = generateId();
            String sessionCode = "REV" + System.currentTimeMillis() % 1000000;

            ReviewSession session = new ReviewSession();
            session.setId(sessionId);
            session.setUserId(userId);
            session.setSessionCode(sessionCode);
            session.setTitle("月度轻量复评");
            session.setStatus("active");
            session.setTotalQuestions(5);
            session.setAiModel(model);

            reviewMapper.addReviewSession(session);

            // 生成欢迎消息
            String welcomeMessage = generateWelcomeMessage(userId, userName);

            Map<String, Object> result = new HashMap<>();
            result.put("sessionId", sessionId);
            result.put("sessionCode", sessionCode);
            result.put("welcomeMessage", welcomeMessage);
            result.put("message", "复评会话已创建，请开始第一个问题");

            log.info("✅ 复评初始化成功，会话ID: {}", sessionId);
            return createResponse(true, "初始化成功", result);

        } catch (Exception e) {
            log.error("❌ 初始化复评失败: {}", e.getMessage(), e);
            return createResponse(false, "初始化失败: " + e.getMessage(), null);
        }
    }

    @Override
    public Map<String, Object> getNextQuestion(String sessionId, String userId, String dimension) {
        log.info("=== 获取下一个问题 ===");
        log.info("会话ID: {}, 用户ID: {}, 维度: {}", sessionId, userId, dimension);

        try {
            // 验证会话
            ReviewSession session = reviewMapper.getReviewSessionById(sessionId);
            if (session == null) {
                log.error("会话不存在: {}", sessionId);
                return createResponse(false, "会话不存在", null);
            }

            if (!session.getUserId().equals(userId)) {
                log.error("用户无权限访问会话");
                return createResponse(false, "无权访问此会话", null);
            }

            if ("completed".equals(session.getStatus())) {
                log.warn("会话已完成: {}", sessionId);
                return createResponse(false, "会话已完成", null);
            }

            // 获取之前的答案
            List<UserAnswer> answers = reviewMapper.getAnswersBySessionId(sessionId);
            Map<String, Object> previousAnswers = new HashMap<>();
            for (UserAnswer answer : answers) {
                previousAnswers.put(answer.getQuestionId(), answer);
            }
            log.info("历史答案数: {}", previousAnswers.size());

            // AI生成问题
            Map<String, Object> aiQuestion = generateQuestion(sessionId, previousAnswers, dimension);

            // 关键：确保question字段不为空
            String questionText = (String) aiQuestion.get("question");
            if (StringUtils.isBlank(questionText)) {
                log.error("AI生成的问题文本为空，使用默认问题");
                aiQuestion = getDefaultQuestion(dimension);
                questionText = (String) aiQuestion.get("question");
            }

            // 关键：确保options不为空
            @SuppressWarnings("unchecked")
            List<String> options = (List<String>) aiQuestion.get("options");
            if (options == null || options.isEmpty()) {
                log.warn("AI生成的选项为空，使用默认选项");
                options = Arrays.asList("A. 是", "B. 否", "C. 不确定", "D. 其他");
                aiQuestion.put("options", options);
            }

            // 保存问题到数据库
            String questionId = generateId();
            int questionNumber = reviewMapper.getNextQuestionNumber(sessionId);

            ReviewQuestion question = new ReviewQuestion();
            question.setId(questionId);
            question.setSessionId(sessionId);
            question.setQuestionNumber(questionNumber);

            // 关键：确保questionText不为空
            if (StringUtils.isBlank(questionText)) {
                questionText = "请分享你在" + dimension + "方面的近况？";
                log.warn("问题文本为空，使用默认文本: {}", questionText);
            }
            question.setQuestionText(questionText);

            // 确保dimension不为空
            String questionDimension = (String) aiQuestion.get("dimension");
            if (StringUtils.isBlank(questionDimension)) {
                questionDimension = dimension;
            }
            question.setDimension(questionDimension);

            question.setAiGenerated(true);

            log.info("保存问题到数据库: {}", questionText);
            int saveResult = reviewMapper.addReviewQuestion(question);
            log.info("数据库保存结果: {}", saveResult);

            // 保存选项到数据库
            List<QuestionOption> optionList = new ArrayList<>();
            for (int i = 0; i < options.size(); i++) {
                String optionText = options.get(i);
                String optionKey = String.valueOf((char) ('A' + i));

                QuestionOption option = new QuestionOption();
                option.setId(generateId());
                option.setQuestionId(questionId);
                option.setOptionKey(optionKey);
                option.setOptionText(optionText);
                option.setSortOrder(i);

                optionList.add(option);
            }

            if (!optionList.isEmpty()) {
                reviewMapper.batchAddQuestionOptions(optionList);
                log.info("保存{}个选项到数据库", optionList.size());
            }

            // 返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("questionId", questionId);
            result.put("questionNumber", questionNumber);
            result.put("question", questionText);
            result.put("options", options);
            result.put("dimension", questionDimension);
            result.put("sessionId", sessionId);

            log.info("✅ 问题获取成功");
            return createResponse(true, "获取问题成功", result);

        } catch (Exception e) {
            log.error("❌ 获取问题失败: {}", e.getMessage(), e);

            // 紧急降级方案
            try {
                Map<String, Object> emergencyResult = createEmergencyQuestion(sessionId, dimension);
                return createResponse(true, "使用紧急问题", emergencyResult);
            } catch (Exception ex) {
                log.error("紧急方案也失败: {}", ex.getMessage());
                return createResponse(false, "获取问题失败: " + e.getMessage(), null);
            }
        }
    }

    @Override
    public Map<String, Object> submitAnswer(String sessionId, String questionId,
                                            String userId, String selectedOption, String customAnswer) {
        try {
            log.info("提交答案，会话ID: {}, 问题ID: {}, 选项: {}", sessionId, questionId, selectedOption);

            ReviewSession session = reviewMapper.getReviewSessionById(sessionId);
            if (session == null) {
                log.error("会话不存在: {}", sessionId);
                return createResponse(false, "会话不存在", null);
            }

            if (!session.getUserId().equals(userId)) {
                log.error("用户无权限提交答案");
                return createResponse(false, "无权提交答案", null);
            }

            // 检查问题是否存在
            ReviewQuestion question = reviewMapper.getQuestionById(questionId);
            if (question == null) {
                log.error("问题不存在: {}", questionId);
                return createResponse(false, "问题不存在", null);
            }

            // 保存或更新答案
            UserAnswer existingAnswer = reviewMapper.getAnswerBySessionAndQuestion(sessionId, questionId);

            String answerId;
            if (existingAnswer != null) {
                log.info("更新现有答案");
                existingAnswer.setSelectedOption(selectedOption);
                existingAnswer.setCustomAnswer(customAnswer);
                existingAnswer.setAnswerTime(LocalDateTime.now());
                reviewMapper.updateUserAnswer(existingAnswer);
                answerId = existingAnswer.getId();
            } else {
                log.info("创建新答案");
                answerId = generateId();
                UserAnswer answer = new UserAnswer();
                answer.setId(answerId);
                answer.setSessionId(sessionId);
                answer.setQuestionId(questionId);
                answer.setUserId(userId);
                answer.setSelectedOption(selectedOption);
                answer.setCustomAnswer(customAnswer);
                answer.setAnswerTime(LocalDateTime.now());
                reviewMapper.addUserAnswer(answer);
            }

            // 更新进度
            int answeredCount = reviewMapper.countAnsweredQuestions(sessionId);
            log.info("当前已回答问题数: {}", answeredCount);

            // 使用updateSessionProgress方法
            reviewMapper.updateSessionProgress(sessionId, answeredCount);

            // 检查是否完成
            if (answeredCount >= session.getTotalQuestions()) {
                log.info("所有问题已回答，完成复评");
                completeReview(sessionId);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("answerId", answerId);
            result.put("answeredCount", answeredCount);
            result.put("totalQuestions", session.getTotalQuestions());

            log.info("✅ 答案提交成功");
            return createResponse(true, "答案已保存", result);

        } catch (Exception e) {
            log.error("❌ 提交答案失败: {}", e.getMessage(), e);
            return createResponse(false, "提交答案失败: " + e.getMessage(), null);
        }
    }

    @Override
    public Map<String, Object> completeReview(String sessionId) {
        try {
            log.info("完成复评，会话ID: {}", sessionId);

            ReviewSession session = reviewMapper.getReviewSessionById(sessionId);
            if (session == null) {
                log.error("会话不存在: {}", sessionId);
                return createResponse(false, "会话不存在", null);
            }

            // 获取所有答案
            List<UserAnswer> answers = reviewMapper.getAnswersBySessionId(sessionId);
            Map<String, Object> allAnswers = new HashMap<>();
            for (UserAnswer answer : answers) {
                Map<String, Object> answerMap = new HashMap<>();
                answerMap.put("selectedOption", answer.getSelectedOption());
                answerMap.put("customAnswer", answer.getCustomAnswer());
                allAnswers.put(answer.getQuestionId(), answerMap);
            }
            log.info("总答案数: {}", allAnswers.size());

            // AI分析 - 现在返回自然语言报告
            String analysis = analyzeAnswers(sessionId, allAnswers, session.getUserId());

            // 更新会话
            session.setStatus("completed");
            session.setAnalysisResult(analysis);  // 保存自然语言报告
            session.setEndTime(LocalDateTime.now());
            reviewMapper.updateReviewSession(session);

            Map<String, Object> result = new HashMap<>();
            result.put("sessionId", sessionId);
            result.put("analysis", analysis);  // 直接返回给前端
            result.put("completedAt", session.getEndTime());
            result.put("title", "月度复评完成报告");

            log.info("✅ 复评完成成功，报告长度: {}", analysis.length());
            return createResponse(true, "复评完成", result);

        } catch (Exception e) {
            log.error("❌ 完成复评失败: {}", e.getMessage(), e);
            return createResponse(false, "完成复评失败: " + e.getMessage(), null);
        }
    }

    @Override
    public Map<String, Object> getReviewProgress(String sessionId, String userId) {
        try {
            log.info("获取进度，会话ID: {}, 用户ID: {}", sessionId, userId);

            ReviewSession session = reviewMapper.getReviewSessionById(sessionId);
            if (session == null) {
                log.error("会话不存在: {}", sessionId);
                return createResponse(false, "会话不存在", null);
            }

            if (!session.getUserId().equals(userId)) {
                log.error("用户无权限查看进度");
                return createResponse(false, "无权访问", null);
            }

            List<ReviewQuestion> questions = reviewMapper.getQuestionsBySessionId(sessionId);
            List<UserAnswer> answers = reviewMapper.getAnswersBySessionId(sessionId);

            Map<String, Object> progress = new HashMap<>();
            progress.put("session", session);
            progress.put("totalQuestions", session.getTotalQuestions());
            progress.put("completedQuestions", session.getCompletedQuestions());
            progress.put("questions", questions);
            progress.put("answers", answers);

            int progressPercent = 0;
            if (session.getTotalQuestions() > 0) {
                progressPercent = (int) ((double) session.getCompletedQuestions() / session.getTotalQuestions() * 100);
            }
            progress.put("progressPercent", progressPercent);

            log.info("✅ 获取进度成功，完成度: {}%", progressPercent);
            return createResponse(true, "获取进度成功", progress);

        } catch (Exception e) {
            log.error("❌ 获取进度失败: {}", e.getMessage(), e);
            return createResponse(false, "获取进度失败: " + e.getMessage(), null);
        }
    }

    // ============== 私有辅助方法 ==============

    private String callAIAPI(Map<String, Object> requestBody) throws Exception {
        log.info("调用AI API，模型: {}", model);

        if (StringUtils.isBlank(apiKey)) {
            log.error("API Key未配置");
            throw new RuntimeException("API Key未配置");
        }

        HttpPost httpPost = new HttpPost(this.baseUrl + "/chat/completions");
        httpPost.setHeader("Content-Type", "application/json");
        httpPost.setHeader("Authorization", "Bearer " + this.apiKey);

        String requestJson = objectMapper.writeValueAsString(requestBody);
        log.info("AI请求体长度: {}", requestJson.length());

        httpPost.setEntity(new StringEntity(requestJson, "UTF-8"));

        try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
            int statusCode = response.getStatusLine().getStatusCode();
            String responseBody = EntityUtils.toString(response.getEntity(), "UTF-8");

            log.info("AI API响应状态码: {}", statusCode);
            log.info("AI API响应长度: {}", responseBody.length());

            if (statusCode != 200) {
                log.error("AI API调用失败，状态码: {}, 响应: {}", statusCode, responseBody);
                throw new RuntimeException("AI服务调用失败，状态码: " + statusCode);
            }
            return responseBody;
        } catch (Exception e) {
            log.error("AI API调用异常: {}", e.getMessage());
            throw e;
        }
    }

    private Map<String, Object> createChatRequest(String prompt) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", this.model);
        requestBody.put("temperature", this.temperature);

        Map<String, String> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", "你是一名专业的职业规划顾问，负责用户的月度复评。请用中文回复，语言亲切自然。");

        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", prompt);

        requestBody.put("messages", new Object[]{systemMessage, userMessage});
        return requestBody;
    }

    private String cleanAIResponse(String content) {
        if (StringUtils.isBlank(content)) {
            log.warn("AI返回内容为空");
            return "{\"question\": \"请分享你的近况？\", \"options\": [\"A. 很好\", \"B. 一般\", \"C. 需要改进\", \"D. 不确定\"]}";
        }

        log.info("清理前内容: [{}]", content);

        // 移除可能的markdown代码块
        String cleaned = content
                .replaceAll("^```json\\s*", "")
                .replaceAll("^```\\s*", "")
                .replaceAll("\\s*```$", "")
                .replaceAll("`", "")
                .trim();

        // 修复单引号
        cleaned = cleaned.replaceAll("'", "\"");

        // 修复缺少引号的键
        cleaned = cleaned.replaceAll("(?i)(\\s*)(\\w+)(\\s*):", "$1\"$2\"$3:");

        log.info("清理后内容: [{}]", cleaned);

        return cleaned;
    }

    private void validateQuestionData(Map<String, Object> questionData, String dimension) {
        // 1. 检查question字段
        if (!questionData.containsKey("question") || questionData.get("question") == null) {
            log.error("AI返回的数据缺少question字段: {}", questionData);
            throw new RuntimeException("AI返回的数据格式错误：缺少question字段");
        }

        String questionText = (String) questionData.get("question");
        if (StringUtils.isBlank(questionText)) {
            log.error("AI返回的question字段为空: {}", questionData);
            throw new RuntimeException("AI返回的question字段为空");
        }

        // 2. 确保dimension字段
        if (!questionData.containsKey("dimension") || questionData.get("dimension") == null) {
            questionData.put("dimension", dimension);
            log.info("补充dimension字段: {}", dimension);
        }

        // 3. 确保options字段
        if (!questionData.containsKey("options") || questionData.get("options") == null) {
            List<String> defaultOptions = Arrays.asList(
                    "A. 有明显进步",
                    "B. 保持稳定",
                    "C. 需要调整",
                    "D. 正在探索"
            );
            questionData.put("options", defaultOptions);
            log.info("补充默认options");
        }
    }

    private Map<String, Object> getDefaultQuestion(String dimension) {
        log.info("使用默认问题，维度: {}", dimension);

        Map<String, Object> question = new HashMap<>();

        // 根据维度设置具体问题
        String questionText;
        List<String> options;

        switch (dimension) {
            case "职业兴趣倾向":
                questionText = "这一个月，你对目标职业的兴趣有变化吗？";
                options = Arrays.asList(
                        "A. 兴趣大幅提升，更坚定了这个方向",
                        "B. 兴趣基本不变，按计划推进中",
                        "C. 兴趣略有下降，遇到了一些困惑",
                        "D. 兴趣大幅下降，正在考虑其他方向"
                );
                break;

            case "技能掌握进度":
                questionText = "与上月相比，你在核心技能学习上的进展如何？";
                options = Arrays.asList(
                        "A. 进展显著，掌握了关键技能",
                        "B. 稳步推进，完成预期目标",
                        "C. 进展缓慢，未达预期",
                        "D. 几乎没有进展，遇到较大阻碍"
                );
                break;

            case "目标清晰度":
                questionText = "你对当前的职业发展目标清晰度如何？";
                options = Arrays.asList(
                        "A. 非常清晰，有明确的阶段目标",
                        "B. 比较清晰，大致知道方向",
                        "C. 不太清晰，需要进一步探索",
                        "D. 很模糊，正在重新思考"
                );
                break;

            case "学习满意度":
                questionText = "你对当前的学习路径和资源满意度如何？";
                options = Arrays.asList(
                        "A. 非常满意，完全符合需求",
                        "B. 比较满意，基本符合需求",
                        "C. 不太满意，部分需要调整",
                        "D. 很不满意，需要大幅调整"
                );
                break;

            case "后续重点方向":
                questionText = "接下来一个月，你最想提升的方向是？";
                options = Arrays.asList(
                        "A. 专业硬技能（如工具使用、专业知识）",
                        "B. 通用软技能（如沟通、协作、思维）",
                        "C. 行业认知（如行业动态、岗位需求）",
                        "D. 职业规划（如目标细化、路径优化）"
                );
                break;

            default:
                questionText = "请描述你在" + dimension + "方面的近况？";
                options = Arrays.asList(
                        "A. 很好，有积极进展",
                        "B. 一般，保持稳定",
                        "C. 需要改进，遇到困难",
                        "D. 不确定，正在探索"
                );
        }

        question.put("question", questionText);
        question.put("options", options);
        question.put("dimension", dimension);

        log.info("默认问题: {}", questionText);
        return question;
    }

    private String buildQuestionPrompt(String dimension, Map<String, Object> previousAnswers) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("你是一名专业的职业顾问，正在进行月度复评。当前维度：").append(dimension).append("\n\n");

        if (!previousAnswers.isEmpty()) {
            prompt.append("用户的历史回答摘要：\n");
            int count = 0;
            for (Map.Entry<String, Object> entry : previousAnswers.entrySet()) {
                if (count < 3) {
                    prompt.append("- ").append(entry.getValue().toString()).append("\n");
                    count++;
                }
            }
            prompt.append("\n");
        }

        prompt.append("请生成一个适合月度复评的中文问题，要求：\n");
        prompt.append("1. 问题要简洁、具体，适合该维度\n");
        prompt.append("2. 生成4个选项，用A、B、C、D标记\n");
        prompt.append("3. 选项要有区分度，能反映不同状态\n");
        prompt.append("4. 只返回JSON格式，不要其他解释\n\n");
        prompt.append("JSON格式示例：\n");
        prompt.append("{\n");
        prompt.append("  \"question\": \"问题内容\",\n");
        prompt.append("  \"options\": [\"A. 选项1\", \"B. 选项2\", \"C. 选项3\", \"D. 选项4\"],\n");
        prompt.append("  \"dimension\": \"").append(dimension).append("\"\n");
        prompt.append("}\n\n");
        prompt.append("现在请生成问题：");

        return prompt.toString();
    }

    private Map<String, Object> createEmergencyQuestion(String sessionId, String dimension) {
        log.warn("创建紧急问题");

        String questionId = "emergency_" + System.currentTimeMillis();
        int questionNumber = 1;

        String questionText = "由于系统暂时无法生成个性化问题，请先回答这个通用问题：在" + dimension + "方面，你最近有什么感受或变化？";
        List<String> options = Arrays.asList(
                "A. 有积极变化",
                "B. 保持稳定",
                "C. 遇到挑战",
                "D. 正在调整"
        );

        // 尝试保存（但不强求）
        try {
            ReviewQuestion question = new ReviewQuestion();
            question.setId(questionId);
            question.setSessionId(sessionId);
            question.setQuestionNumber(questionNumber);
            question.setQuestionText(questionText);
            question.setDimension(dimension);
            question.setAiGenerated(false);

            reviewMapper.addReviewQuestion(question);
            log.info("紧急问题保存成功");
        } catch (Exception e) {
            log.error("紧急问题保存失败: {}", e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("questionId", questionId);
        result.put("questionNumber", questionNumber);
        result.put("question", questionText);
        result.put("options", options);
        result.put("dimension", dimension);
        result.put("sessionId", sessionId);

        return result;
    }

    private Map<String, Object> createResponse(boolean success, String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        response.put("message", message);
        response.put("data", data);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
}