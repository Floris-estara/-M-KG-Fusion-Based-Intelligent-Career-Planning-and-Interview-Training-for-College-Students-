package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.mapper.CareerMatchResultMapper;
import com.course.c202312010708.coursedesign.model.CareerMatchResult;
import com.course.c202312010708.coursedesign.model.LearningTrace;
import com.course.c202312010708.coursedesign.model.UnifiedDecisionLog;
import com.course.c202312010708.coursedesign.service.LearningTraceService;
import com.course.c202312010708.coursedesign.service.UnifiedEngineService;
import com.course.c202312010708.coursedesign.service.UserCareerTimelineService;
import com.course.c202312010708.coursedesign.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/learning")
@CrossOrigin
public class LearningTraceController {

    @Autowired
    private LearningTraceService learningTraceService;

    @Autowired
    private UnifiedEngineService unifiedEngineService;

    @Autowired
    private CareerMatchResultMapper careerMatchResultMapper;

    @Autowired(required = false)
    private UserCareerTimelineService userCareerTimelineService;

    @Value("${unified.engine.trigger.cooldown.minutes:10}")
    private int triggerCooldownMinutes;

    @PostMapping("/trace")
    public Result addTrace(@RequestBody Map<String, Object> body) {
        try {
            Integer userId = body.get("userId") == null ? null : Integer.valueOf(String.valueOf(body.get("userId")));
            Integer planId = body.get("planId") == null ? null : Integer.valueOf(String.valueOf(body.get("planId")));
            String eventType = body.get("eventType") == null ? "unknown" : String.valueOf(body.get("eventType"));
            Integer progress = body.get("progress") == null ? 0 : Integer.valueOf(String.valueOf(body.get("progress")));
            Integer status = body.get("status") == null ? 0 : Integer.valueOf(String.valueOf(body.get("status")));
            String taskTitle = body.get("taskTitle") == null ? "" : String.valueOf(body.get("taskTitle"));
            String resourceUrl = body.get("resourceUrl") == null ? "" : String.valueOf(body.get("resourceUrl"));
            String metaJson = body.get("meta") == null ? "{}" : String.valueOf(body.get("meta"));

            if (userId == null || planId == null) {
                return Result.error("userId和planId不能为空");
            }

            LearningTrace trace = new LearningTrace();
            trace.setUserId(userId);
            trace.setPlanId(planId);
            trace.setEventType(eventType);
            trace.setProgress(progress);
            trace.setStatus(status);
            trace.setTaskTitle(taskTitle);
            trace.setResourceUrl(resourceUrl);
            trace.setMetaJson(metaJson);
            trace.setCreatedAt(new Date());

            // 绑定当前用户最新统一决策版本（强制协同）
            List<UnifiedDecisionLog> latest = unifiedEngineService.getLatestDecisionByUserId(userId, 1);
            if (latest != null && !latest.isEmpty()) {
                trace.setDecisionLogId(latest.get(0).getId());
                trace.setDecisionVersion(latest.get(0).getDecisionVersion());
            }

            int rows = learningTraceService.addTrace(trace);

            if (rows > 0 && userCareerTimelineService != null) {
                try {
                    userCareerTimelineService.onLearningTrace(userId, planId, eventType, progress, taskTitle);
                } catch (Exception ignored) {
                }
            }

            // 回填真实反馈到Bandit策略统计（不影响主流程）
            if (rows > 0) {
                try {
                    unifiedEngineService.ingestRewardFeedback(userId);
                } catch (Exception ignored) {
                }
            }

            // 学习行为阈值触发统一引擎：完成事件或每20%进度里程碑触发，并带可配置冷却防抖
            if (rows > 0 && shouldTriggerUnifiedEngine(eventType, progress) && !isCoolingDown(userId, triggerCooldownMinutes)) {
                try {
                    String careerName = resolveLatestCareerName(userId);
                    String assessmentText = String.format("学习事件:%s; 任务:%s; 进度:%s", eventType, taskTitle, progress);
                    unifiedEngineService.execute(userId, careerName,
                            new double[]{70, 70, 70, 70, 70}, assessmentText, 8);
                } catch (Exception ignored) {
                    // 触发失败不影响主流程
                }
            }

            return rows > 0 ? Result.ok("记录成功") : Result.error("记录失败");
        } catch (Exception e) {
            return Result.error("记录失败: " + e.getMessage());
        }
    }

    private boolean shouldTriggerUnifiedEngine(String eventType, Integer progress) {
        if ("complete".equalsIgnoreCase(eventType)) return true;
        int p = progress == null ? 0 : progress;
        return Arrays.asList(20, 40, 60, 80, 100).contains(p);
    }

    private boolean isCoolingDown(Integer userId, int minutes) {
        try {
            List<UnifiedDecisionLog> latest = unifiedEngineService.getLatestDecisionByUserId(userId, 1);
            if (latest == null || latest.isEmpty() || latest.get(0).getCreatedAt() == null) return false;
            long diffMs = System.currentTimeMillis() - latest.get(0).getCreatedAt().getTime();
            return diffMs < minutes * 60L * 1000L;
        } catch (Exception e) {
            return false;
        }
    }

    private String resolveLatestCareerName(Integer userId) {
        try {
            List<CareerMatchResult> list = careerMatchResultMapper.getCareerMatchByUserId(userId);
            if (list != null && !list.isEmpty() && list.get(0).getTop1Job() != null && !list.get(0).getTop1Job().isEmpty()) {
                return list.get(0).getTop1Job();
            }
        } catch (Exception ignored) {
        }
        return "后端开发工程师";
    }

    @GetMapping("/traceByUser")
    public Result traceByUser(@RequestParam Integer userId) {
        try {
            List<LearningTrace> list = learningTraceService.getByUserId(userId);
            return Result.ok().put("data", list);
        } catch (Exception e) {
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    @GetMapping("/traceByPlan")
    public Result traceByPlan(@RequestParam Integer planId,
                              @RequestParam(defaultValue = "20") Integer limit) {
        try {
            List<LearningTrace> list = learningTraceService.getRecentByPlanId(planId, limit);
            return Result.ok().put("data", list);
        } catch (Exception e) {
            return Result.error("查询失败: " + e.getMessage());
        }
    }
}
