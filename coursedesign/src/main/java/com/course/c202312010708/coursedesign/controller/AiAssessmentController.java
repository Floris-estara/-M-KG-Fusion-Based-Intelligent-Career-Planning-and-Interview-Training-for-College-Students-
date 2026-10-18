package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.service.BasicProfileGraphService;
import com.course.c202312010708.coursedesign.service.AiAssessmentService;
import com.course.c202312010708.coursedesign.service.UserService;
import com.course.c202312010708.coursedesign.mapper.AssessmentReportMapper;
import com.course.c202312010708.coursedesign.utils.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;



@Slf4j
@CrossOrigin
@RestController
@RequestMapping("/aiassessment")  // 类级别的RequestMapping
public class AiAssessmentController {

    @Autowired
    private AiAssessmentService aiAssessmentService;

    @Autowired
    private AssessmentReportMapper reportMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private BasicProfileGraphService basicProfileGraphService;

    /**
     * 初始化AI测评
     */
    @PostMapping("/init")
    public Result initAiAssessment(@RequestParam("user_id") Integer userId,
                                   @RequestParam(value = "quick_result", required = false) String quickResult,
                                   HttpServletRequest request) {
        try {
            String ipAddress = getClientIp(request);
            String deviceType = request.getHeader("User-Agent").contains("Mobile") ? "MOBILE" : "PC";

            if (quickResult == null || quickResult.trim().isEmpty()) {
                try {
                    java.util.Map<String, Object> context = basicProfileGraphService.buildAssessmentContext(userId);
                    quickResult = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(context);
                } catch (Exception ignored) {
                }
            }

            log.info("初始化AI测评，用户ID: {}, IP: {}, 设备: {}, 初测结果: {}", 
                    userId, ipAddress, deviceType, quickResult != null ? "有" : "无");
            return aiAssessmentService.initAiAssessment(userId, ipAddress, deviceType, quickResult);
        } catch (Exception e) {
            log.error("初始化AI测评失败", e);
            return Result.error("初始化失败");
        }
    }

    /**
     * 提交AI测评答案
     */
    @PostMapping("/submit")
    public Result submitAiAnswer(@RequestParam("assessment_id") Long assessmentId,
                                 @RequestParam("user_answer") String userAnswer) {
        try {
            log.info("提交AI测评答案，测评ID: {}, 答案长度: {}", assessmentId, userAnswer.length());
            return aiAssessmentService.submitAnswer(assessmentId, userAnswer);
        } catch (Exception e) {
            log.error("提交答案失败", e);
            return Result.error("提交失败");
        }
    }

    /**
     * 生成AI测评报告
     */
    @PostMapping("/generatereport")
    public Result generateAiReport(@RequestParam("assessment_id") Long assessmentId) {
        try {
            log.info("生成AI测评报告，测评ID: {}", assessmentId);
            return aiAssessmentService.generateReport(assessmentId);
        } catch (Exception e) {
            log.error("生成报告失败", e);
            return Result.error("生成报告失败");
        }
    }

    /**
     * 根据报告ID查询测评报告
     */
    @GetMapping("/report")
    public Result getReportById(@RequestParam("report_id") Long reportId) {
        try {
            log.info("查询测评报告，报告ID: {}", reportId);
            com.course.c202312010708.coursedesign.model.AssessmentReport report =
                    reportMapper.getById(reportId);
            if (report == null) return Result.error("报告不存在");
            return Result.ok().put("data", report);
        } catch (Exception e) {
            log.error("查询报告失败", e);
            return Result.error("查询报告失败");
        }
    }

    /**
     * 根据用户名查询最新测评报告
     */
    @GetMapping("/latestReport")
    public Result getLatestReport(@RequestParam("username") String username) {
        try {
            com.course.c202312010708.coursedesign.model.User user =
                    userService.getUserByUserName(username);
            if (user == null) return Result.error("用户不存在");
            com.course.c202312010708.coursedesign.model.AssessmentReport report =
                    reportMapper.getLatestByUserId(user.getUser_id());
            if (report == null) return Result.ok().put("data", null);
            return Result.ok().put("data", report);
        } catch (Exception e) {
            log.error("查询最新报告失败", e);
            return Result.error("查询报告失败");
        }
    }

    /**
     * 获取当前测评会话状态（8维得分、进度、弱项）
     */
    @GetMapping("/session")
    public Result getSessionState(@RequestParam("assessment_id") Long assessmentId) {
        try {
            log.info("获取会话状态，测评ID: {}", assessmentId);
            return aiAssessmentService.getSessionState(assessmentId);
        } catch (Exception e) {
            log.error("获取会话状态失败", e);
            return Result.error("获取失败");
        }
    }

    /**
     * 获取用户AI测评历史
     */
    @GetMapping("/history")
    public Result getAiAssessmentHistory(@RequestParam("user_id") Integer userId) {
        try {
            log.info("获取AI测评历史，用户ID: {}", userId);
            return aiAssessmentService.getAiAssessmentHistory(userId);
        } catch (Exception e) {
            log.error("获取历史失败", e);
            return Result.error("获取历史失败");
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}