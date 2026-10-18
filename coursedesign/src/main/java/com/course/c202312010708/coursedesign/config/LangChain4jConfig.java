package com.course.c202312010708.coursedesign.config;

import com.course.c202312010708.coursedesign.service.agent.CareerAdvisor;
import com.course.c202312010708.coursedesign.service.agent.CareerTools;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LangChain4jConfig {

    @Value("${ai.openai.api-key}")
    private String apiKey;

    @Value("${ai.openai.base-url}")
    private String baseUrl;

    @Value("${ai.openai.model}")
    private String modelName;

    @Value("${ai.openai.temperature:0.7}")
    private Double temperature;

    /** DeepSeek 通过 OpenAI 兼容接口接入 */
    @Bean
    public ChatModel chatModel() {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(temperature)
                .build();
    }

    /** 职业规划 Agent（AiServices + tool-calling + 多轮记忆） */
    @Bean
    public CareerAdvisor careerAdvisor(ChatModel chatModel, CareerTools careerTools) {
        return AiServices.builder(CareerAdvisor.class)
                .chatModel(chatModel)
                .tools(careerTools)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(20))
                .build();
    }
}
