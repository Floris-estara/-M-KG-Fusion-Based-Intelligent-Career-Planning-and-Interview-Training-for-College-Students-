package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.model.UnifiedDecisionLog;
import com.course.c202312010708.coursedesign.service.UnifiedEngineService;
import com.course.c202312010708.coursedesign.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/unified-engine")
@CrossOrigin
public class UnifiedEngineController {

    @Autowired
    private UnifiedEngineService unifiedEngineService;

    @PostMapping("/execute")
    public Result execute(@RequestBody Map<String, Object> body) {
        try {
            Integer userId = body.get("userId") == null ? null : Integer.valueOf(String.valueOf(body.get("userId")));
            String careerName = body.get("careerName") == null ? "" : String.valueOf(body.get("careerName"));
            String assessmentText = body.get("assessmentText") == null ? "" : String.valueOf(body.get("assessmentText"));
            Integer topN = body.get("topN") == null ? 10 : Integer.valueOf(String.valueOf(body.get("topN")));

            if (userId == null) return Result.error("userId不能为空");
            if (careerName == null || careerName.trim().isEmpty()) return Result.error("careerName不能为空");

            double[] dimScores = parseDimScores(body.get("dimScores"));
            Map<String, Object> data = unifiedEngineService.execute(userId, careerName, dimScores, assessmentText, topN);
            return Result.ok().put("data", data);
        } catch (Exception e) {
            return Result.error("统一引擎执行失败: " + e.getMessage());
        }
    }

    @GetMapping("/decisions")
    public Result latestDecisions(@RequestParam Integer userId,
                                  @RequestParam(defaultValue = "10") Integer limit) {
        try {
            List<UnifiedDecisionLog> rows = unifiedEngineService.getLatestDecisionByUserId(userId, limit);
            return Result.ok().put("data", rows);
        } catch (Exception e) {
            return Result.error("查询统一决策日志失败: " + e.getMessage());
        }
    }

    @GetMapping("/metrics")
    public Result versionMetrics(@RequestParam(required = false) String decisionVersion,
                                 @RequestParam(defaultValue = "10") Integer limit) {
        try {
            List<Map<String, Object>> rows = unifiedEngineService.getVersionMetrics(decisionVersion, limit);
            return Result.ok().put("data", rows);
        } catch (Exception e) {
            return Result.error("查询统一引擎评估指标失败: " + e.getMessage());
        }
    }

    /** 竞赛/答辩：五大创新点与代码模块静态映射（无用户数据） */
    @GetMapping("/innovation-summary")
    public Result innovationSummary() {
        try {
            return Result.ok().put("data", unifiedEngineService.getInnovationSummary());
        } catch (Exception e) {
            return Result.error("获取创新点摘要失败: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private double[] parseDimScores(Object dimScoresObj) {
        if (!(dimScoresObj instanceof List<?> list) || list.size() != 5) return new double[]{70, 70, 70, 70, 70};
        double[] scores = new double[5];
        for (int i = 0; i < 5; i++) {
            Object v = list.get(i);
            scores[i] = v == null ? 70 : Double.parseDouble(String.valueOf(v));
        }
        return scores;
    }
}
