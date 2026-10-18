package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.service.ReviewService;
import com.course.c202312010708.coursedesign.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/review")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    /**
     * 1. 初始化复评会话
     * POST /api/review/init
     * 请求体: {"userId": "123", "userName": "张三"}
     */
    @PostMapping("/init")
    public Result initReview(@RequestBody Map<String, String> request) {
        try {
            String userId = request.get("userId");
            String userName = request.get("userName");

            if (userId == null || userId.trim().isEmpty()) {
                return Result.error("用户ID不能为空");
            }

            Map<String, Object> serviceResult = reviewService.initReview(userId, userName);
            boolean success = (Boolean) serviceResult.get("success");

            if (success) {
                // 你的Result.ok(Object)方法会把参数放到"data"字段
                return Result.ok(serviceResult.get("data")).put("msg", serviceResult.get("message"));
            } else {
                return Result.error((String) serviceResult.get("message"));
            }
        } catch (Exception e) {
            return Result.error("初始化失败: " + e.getMessage());
        }
    }

    /**
     * 2. 获取下一个问题
     * POST /api/review/next-question
     * 请求体: {"sessionId": "...", "userId": "...", "dimension": "职业兴趣倾向"}
     */
    @PostMapping("/next-question")
    public Result getNextQuestion(@RequestBody Map<String, String> request) {
        try {
            String sessionId = request.get("sessionId");
            String userId = request.get("userId");
            String dimension = request.get("dimension");

            if (sessionId == null || userId == null || dimension == null) {
                return Result.error("缺少必要参数: sessionId, userId, dimension");
            }

            Map<String, Object> serviceResult = reviewService.getNextQuestion(sessionId, userId, dimension);
            boolean success = (Boolean) serviceResult.get("success");

            if (success) {
                return Result.ok(serviceResult.get("data")).put("msg", serviceResult.get("message"));
            } else {
                return Result.error((String) serviceResult.get("message"));
            }
        } catch (Exception e) {
            return Result.error("获取问题失败: " + e.getMessage());
        }
    }

    /**
     * 3. 提交答案
     * POST /api/review/submit-answer
     * 请求体: {"sessionId": "...", "questionId": "...", "userId": "...", "selectedOption": "A", "customAnswer": "..."}
     */
    @PostMapping("/submit-answer")
    public Result submitAnswer(@RequestBody Map<String, String> request) {
        try {
            String sessionId = request.get("sessionId");
            String questionId = request.get("questionId");
            String userId = request.get("userId");
            String selectedOption = request.get("selectedOption");
            String customAnswer = request.get("customAnswer"); // 可选

            if (sessionId == null || questionId == null || userId == null || selectedOption == null) {
                return Result.error("缺少必要参数: sessionId, questionId, userId, selectedOption");
            }

            Map<String, Object> serviceResult = reviewService.submitAnswer(
                    sessionId, questionId, userId, selectedOption, customAnswer);
            boolean success = (Boolean) serviceResult.get("success");

            if (success) {
                return Result.ok(serviceResult.get("data")).put("msg", serviceResult.get("message"));
            } else {
                return Result.error((String) serviceResult.get("message"));
            }
        } catch (Exception e) {
            return Result.error("提交答案失败: " + e.getMessage());
        }
    }

    /**
     * 4. 完成复评并获取分析结果
     * POST /api/review/complete
     * 请求体: {"sessionId": "..."}
     */
    @PostMapping("/complete")
    public Result completeReview(@RequestBody Map<String, String> request) {
        try {
            String sessionId = request.get("sessionId");

            if (sessionId == null) {
                return Result.error("会话ID不能为空");
            }

            Map<String, Object> serviceResult = reviewService.completeReview(sessionId);
            boolean success = (Boolean) serviceResult.get("success");

            if (success) {
                return Result.ok(serviceResult.get("data")).put("msg", serviceResult.get("message"));
            } else {
                return Result.error((String) serviceResult.get("message"));
            }
        } catch (Exception e) {
            return Result.error("完成复评失败: " + e.getMessage());
        }
    }

    /**
     * 5. 获取复评进度
     * GET /api/review/progress?sessionId=xxx&userId=xxx
     */
    @GetMapping("/progress")
    public Result getReviewProgress(@RequestParam String sessionId,
                                    @RequestParam String userId) {
        try {
            if (sessionId == null || userId == null) {
                return Result.error("缺少必要参数: sessionId, userId");
            }

            Map<String, Object> serviceResult = reviewService.getReviewProgress(sessionId, userId);
            boolean success = (Boolean) serviceResult.get("success");

            if (success) {
                return Result.ok(serviceResult.get("data")).put("msg", serviceResult.get("message"));
            } else {
                return Result.error((String) serviceResult.get("message"));
            }
        } catch (Exception e) {
            return Result.error("获取进度失败: " + e.getMessage());
        }
    }

    /**
     * 6. 简单测试接口 - 验证AI服务是否连通
     * GET /api/review/test-ai
     */
    @GetMapping("/test-ai")
    public Result testAIConnection() {
        try {
            // 测试生成一个简单的欢迎消息
            String welcomeMsg = reviewService.generateWelcomeMessage("test-user", "测试用户");
            // 使用Result.ok(String)方法
            return Result.ok(welcomeMsg).put("msg", "AI服务连接成功");
        } catch (Exception e) {
            return Result.error("AI服务连接失败: " + e.getMessage());
        }
    }
}