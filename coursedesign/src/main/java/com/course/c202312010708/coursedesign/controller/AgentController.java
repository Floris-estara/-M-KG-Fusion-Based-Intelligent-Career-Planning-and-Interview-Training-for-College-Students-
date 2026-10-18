package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.service.agent.CareerAdvisor;
import com.course.c202312010708.coursedesign.utils.Result;
import dev.langchain4j.service.tool.ToolExecution;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
@CrossOrigin
public class AgentController {

    @Autowired
    private CareerAdvisor careerAdvisor;

    @PostMapping("/chat")
    public Result chat(@RequestBody Map<String, String> body) {
        String message = body.get("message");
        if (message == null || message.isBlank()) {
            return Result.error("message 不能为空");
        }
        try {
            dev.langchain4j.service.Result<String> lcResult = careerAdvisor.chat(message);

            // 推理链：Agent 调用了哪些工具、传了什么参数
            List<Map<String, Object>> trace = new ArrayList<>();
            if (lcResult.toolExecutions() != null) {
                for (ToolExecution te : lcResult.toolExecutions()) {
                    Map<String, Object> step = new LinkedHashMap<>();
                    step.put("tool", te.request().name());
                    step.put("arguments", te.request().arguments());
                    trace.add(step);
                }
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("answer", lcResult.content());
            data.put("toolTrace", trace);
            if (lcResult.tokenUsage() != null) {
                data.put("totalTokens", lcResult.tokenUsage().totalTokenCount());
            }
            return Result.ok().put("data", data);
        } catch (Exception e) {
            return Result.error("Agent 调用失败: " + e.getMessage());
        }
    }
}
