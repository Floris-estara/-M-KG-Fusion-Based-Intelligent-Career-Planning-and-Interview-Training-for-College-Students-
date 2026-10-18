package com.course.c202312010708.coursedesign.service;

// src/main/java/com/course/c202312010708/coursedesi/service/AIService.java

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class AIService {
    // 使用 @Value 直接从 application.properties 注入配置
    @Value("${ai.openai.api-key}")
    private String apiKey;

    @Value("${ai.openai.base-url}")
    private String baseUrl;

    @Value("${ai.openai.model:glm-4}")  // 默认值 glm-4
    private String model;

    @Value("${ai.openai.temperature:0.7}")
    private Double temperature;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CloseableHttpClient httpClient = HttpClients.createDefault();

    /**
     * 调用AI API的核心方法
     */
    private String callAIAPI(Map<String, Object> requestBody) throws Exception {
        // 注意：智谱AI的完整端点就是 baseUrl + /chat/completions
        HttpPost httpPost = new HttpPost(this.baseUrl + "/chat/completions");

        httpPost.setHeader("Content-Type", "application/json");
        // 智谱AI使用 Bearer 认证，注意格式为 "Bearer {apiKey}"
        httpPost.setHeader("Authorization", "Bearer " + this.apiKey);

        String requestJson = objectMapper.writeValueAsString(requestBody);
        httpPost.setEntity(new StringEntity(requestJson, "UTF-8"));

        try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
            String responseBody = EntityUtils.toString(response.getEntity(), "UTF-8");

            if (response.getStatusLine().getStatusCode() != 200) {
                log.error("智谱AI API调用失败: {}", responseBody);
                throw new RuntimeException("AI服务调用失败: " + responseBody);
            }

            return responseBody;
        }
    }

    /**
     * 创建AI请求体
     */
    private Map<String, Object> createChatRequest(String prompt) {
        Map<String, Object> requestBody = new HashMap<>();

        requestBody.put("model", this.model);
        requestBody.put("temperature", this.temperature);

        // 智谱AI的消息格式与OpenAI完全兼容
        Map<String, String> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", "你是专业的职业规划顾问，负责用户的月度复评。");

        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", prompt);

        requestBody.put("messages", new Object[]{systemMessage, userMessage});

        return requestBody;
    }

    /**
     * 生成复评问题（供ReviewService调用）
     */
    public Map<String, Object> generateQuestion(String sessionId, Map<String, Object> previousAnswers, String dimension) {
        try {
            String prompt = String.format(
                    "基于以下信息，生成一个职业规划复评问题：\n" +
                            "维度：%s\n" +
                            "已完成的答案：%s\n\n" +
                            "要求：\n" +
                            "1. 生成一个具体、可衡量的问题\n" +
                            "2. 提供4个选项（A/B/C/D）\n" +
                            "3. 选项要覆盖典型情况\n" +
                            "4. 使用中文，语气亲切\n\n" +
                            "返回JSON格式：\n" +
                            "{\n" +
                            "  \"question\": \"问题文本\",\n" +
                            "  \"options\": [\"A. 选项A内容\", \"B. 选项B内容\", \"C. 选项C内容\", \"D. 选项D内容\"],\n" +
                            "  \"dimension\": \"%s\"\n" +
                            "}",
                    dimension,
                    objectMapper.writeValueAsString(previousAnswers),
                    dimension
            );

            Map<String, Object> requestBody = createChatRequest(prompt);
            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);

            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();

            // 解析AI返回的JSON
            return objectMapper.readValue(content, Map.class);

        } catch (Exception e) {
            log.error("生成问题失败: {}", e.getMessage());
            return getDefaultQuestion(dimension);
        }
    }

    /**
     * 生成欢迎消息
     */
    public String generateWelcomeMessage(String userId, String userName) {
        try {
            String prompt = String.format(
                    "你是一个专业的职业规划AI顾问。用户【%s】(ID: %s)需要完成月度轻量复评。\n" +
                            "请生成一个友好的开场白（100字以内），介绍本次复评的目的和流程。\n" +
                            "语气：亲切、专业、有鼓励性",
                    userName, userId
            );

            Map<String, Object> requestBody = createChatRequest(prompt);
            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);

            return jsonNode.path("choices").get(0).path("message").path("content").asText();

        } catch (Exception e) {
            log.error("生成欢迎消息失败: {}", e.getMessage());
            return "嗨～ 距离上次测评已经1个月啦！为了更新你的能力画像，我们准备了5个简单问题，3分钟即可完成。复评结果将帮助优化你的学习路径，让规划更贴合你的最新状态～ 现在开始吧！";
        }
    }

    /**
     * 分析答案
     */
    public String analyzeAnswers(String sessionId, Map<String, Object> allAnswers, String userId) {
        try {
            String prompt = String.format(
                    "分析用户的职业规划复评结果：\n\n" +
                            "本次复评答案：%s\n\n" +
                            "请提供专业分析，包括：\n" +
                            "1. 整体进展评估（100字）\n" +
                            "2. 主要发现（3-4点）\n" +
                            "3. 改进建议（3-4条具体建议）\n" +
                            "4. 学习路径调整方向\n\n" +
                            "语气：专业、鼓励、具体",
                    objectMapper.writeValueAsString(allAnswers)
            );

            Map<String, Object> requestBody = createChatRequest(prompt);
            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);

            return jsonNode.path("choices").get(0).path("message").path("content").asText();

        } catch (Exception e) {
            log.error("分析答案失败: {}", e.getMessage());
            return "基于你的复评结果，我们发现你在多个维度都有进步。建议继续按照当前学习路径推进，重点关注技能提升和实践应用。";
        }
    }


    /**
     * 默认问题（AI调用失败时使用）
     */
    private Map<String, Object> getDefaultQuestion(String dimension) {
        Map<String, Object> question = new HashMap<>();

        switch (dimension) {
            case "职业兴趣倾向":
                question.put("question", "这一个月，你对目标职业的兴趣有变化吗？");
                question.put("options", new String[]{
                        "A. 兴趣大幅提升，更坚定了这个方向",
                        "B. 兴趣基本不变，按计划推进中",
                        "C. 兴趣略有下降，遇到了一些困惑",
                        "D. 兴趣大幅下降，正在考虑其他方向"
                });
                break;
            case "技能掌握进度":
                question.put("question", "与上月相比，你在核心技能学习上的进展如何？");
                question.put("options", new String[]{
                        "A. 进展显著，掌握了关键技能",
                        "B. 稳步推进，完成预期目标",
                        "C. 进展缓慢，未达预期",
                        "D. 几乎没有进展，遇到较大阻碍"
                });
                break;
            case "目标清晰度":
                question.put("question", "你对当前的职业发展目标清晰度如何？");
                question.put("options", new String[]{
                        "A. 非常清晰，有明确的阶段目标",
                        "B. 比较清晰，大致知道方向",
                        "C. 不太清晰，需要进一步探索",
                        "D. 很模糊，正在重新思考"
                });
                break;
            case "学习满意度":
                question.put("question", "你对当前的学习路径和资源满意度如何？");
                question.put("options", new String[]{
                        "A. 非常满意，完全符合需求",
                        "B. 比较满意，基本符合需求",
                        "C. 不太满意，部分需要调整",
                        "D. 很不满意，需要大幅调整"
                });
                break;
            default:
                question.put("question", "接下来一个月，你最想提升的方向是？");
                question.put("options", new String[]{
                        "A. 专业硬技能（如工具使用、专业知识）",
                        "B. 通用软技能（如沟通、协作、思维）",
                        "C. 行业认知（如行业动态、岗位需求）",
                        "D. 职业规划（如目标细化、路径优化）"
                });
        }

        question.put("dimension", dimension);
        return question;
    }

    /**
     * 生成唯一ID
     */
    public String generateId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}