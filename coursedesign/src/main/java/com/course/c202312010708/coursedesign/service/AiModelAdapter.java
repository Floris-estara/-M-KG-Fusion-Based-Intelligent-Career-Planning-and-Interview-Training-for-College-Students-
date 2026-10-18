package com.course.c202312010708.coursedesign.service;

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

import java.util.*;

/**
 * AI 模型适配器 - 支持多个 AI 服务商
 * 支持: DeepSeek, GLM-4, OpenAI, Claude 等
 */
@Slf4j
@Service
public class AiModelAdapter {

    @Value("${ai.openai.api-key}")
    private String apiKey;

    @Value("${ai.openai.base-url}")
    private String baseUrl;

    @Value("${ai.openai.model:deepseek-chat}")
    private String model;

    @Value("${ai.openai.temperature:0.7}")
    private Double temperature;

    @Value("${ai.model.provider:deepseek}")
    private String provider;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CloseableHttpClient httpClient = HttpClients.createDefault();

    /**
     * 调用 AI API (支持多个服务商)
     */
    public String callAI(Map<String, Object> requestBody) throws Exception {
        // 根据 provider 调整请求格式
        adjustRequestForProvider(requestBody);

        HttpPost httpPost = new HttpPost(this.baseUrl + "/chat/completions");
        httpPost.setHeader("Content-Type", "application/json; charset=utf-8");
        
        // 根据不同服务商设置认证头
        setAuthHeader(httpPost);

        String requestJson = objectMapper.writeValueAsString(requestBody);
        httpPost.setEntity(new StringEntity(requestJson, "UTF-8"));

        try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
            String responseBody = EntityUtils.toString(response.getEntity(), "UTF-8");
            int statusCode = response.getStatusLine().getStatusCode();

            log.info("AI API 响应 - 提供商: {}, 模型: {}, 状态码: {}", provider, model, statusCode);

            if (statusCode != 200) {
                log.error("AI API 调用失败 - 状态码: {}, 响应: {}", statusCode, responseBody);
                throw new RuntimeException("AI 服务调用失败: " + responseBody);
            }

            return responseBody;
        }
    }

    /**
     * 根据不同的 AI 提供商调整请求格式
     */
    private void adjustRequestForProvider(Map<String, Object> requestBody) {
        switch (provider.toLowerCase()) {
            case "deepseek":
                // DeepSeek 使用标准 OpenAI 格式，无需调整
                break;
            case "glm-4":
            case "zhipu":
                // 智谱 AI 也使用 OpenAI 兼容格式
                break;
            case "openai":
                // OpenAI 标准格式
                break;
            case "claude":
                // Claude 需要特殊处理（如果使用）
                adjustForClaude(requestBody);
                break;
            default:
                log.warn("未知的 AI 提供商: {}, 使用默认格式", provider);
        }
    }

    /**
     * 为 Claude 调整请求格式
     */
    private void adjustForClaude(Map<String, Object> requestBody) {
        // Claude 使用不同的 API 格式，这里可以添加转换逻辑
        log.debug("为 Claude 调整请求格式");
    }

    /**
     * 根据不同的 AI 提供商设置认证头
     */
    private void setAuthHeader(HttpPost httpPost) {
        switch (provider.toLowerCase()) {
            case "deepseek":
                httpPost.setHeader("Authorization", "Bearer " + this.apiKey);
                break;
            case "glm-4":
            case "zhipu":
                httpPost.setHeader("Authorization", "Bearer " + this.apiKey);
                break;
            case "openai":
                httpPost.setHeader("Authorization", "Bearer " + this.apiKey);
                break;
            case "claude":
                httpPost.setHeader("x-api-key", this.apiKey);
                httpPost.setHeader("anthropic-version", "2023-06-01");
                break;
            default:
                httpPost.setHeader("Authorization", "Bearer " + this.apiKey);
        }
    }

    /**
     * 获取模型信息
     */
    public Map<String, Object> getModelInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("provider", provider);
        info.put("model", model);
        info.put("temperature", temperature);
        info.put("baseUrl", baseUrl);
        
        // 添加提供商特定信息
        switch (provider.toLowerCase()) {
            case "deepseek":
                info.put("providerName", "DeepSeek");
                info.put("costPerMToken", 0.0014);
                info.put("costOutToken", 0.0028);
                info.put("speed", "快");
                break;
            case "glm-4":
            case "zhipu":
                info.put("providerName", "智谱 AI");
                info.put("costPerMToken", 0.01);
                info.put("costOutToken", 0.03);
                info.put("speed", "中等");
                break;
            case "openai":
                info.put("providerName", "OpenAI");
                info.put("costPerMToken", 0.03);
                info.put("costOutToken", 0.06);
                info.put("speed", "快");
                break;
            default:
                info.put("providerName", "未知");
        }
        
        return info;
    }

    /**
     * 验证 API 连接
     */
    public boolean validateConnection() {
        try {
            Map<String, Object> testRequest = new HashMap<>();
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "user", "content", "Hello"));
            testRequest.put("model", model);
            testRequest.put("messages", messages);
            testRequest.put("temperature", 0.1);
            testRequest.put("max_tokens", 10);

            String response = callAI(testRequest);
            JsonNode jsonNode = objectMapper.readTree(response);
            
            boolean success = jsonNode.has("choices") && jsonNode.get("choices").size() > 0;
            if (success) {
                log.info("AI 连接验证成功 - 提供商: {}, 模型: {}", provider, model);
            }
            return success;
        } catch (Exception e) {
            log.error("AI 连接验证失败", e);
            return false;
        }
    }
}
