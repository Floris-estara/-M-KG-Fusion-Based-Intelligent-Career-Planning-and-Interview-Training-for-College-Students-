package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.service.AdminDashboardService;
import com.course.c202312010708.coursedesign.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@CrossOrigin
@RestController
@RequestMapping("/admin")
public class AdminDashboardController {

    @Autowired
    private AdminDashboardService adminDashboardService;

    @GetMapping("dashboardStats")
    public Result dashboardStats() {
        return Result.ok(adminDashboardService.buildStats());
    }

    /** 测评记录审计列表（客服排障） */
    @GetMapping("recentAssessments")
    public Result recentAssessments(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) Integer userId) {
        return Result.ok().put("data", adminDashboardService.recentAssessmentsForOps(userId, limit));
    }

    /** 学习轨迹 / 调参相关写入 learning_trace 的只读列表 */
    @GetMapping("learningTraces")
    public Result learningTraces(
            @RequestParam(defaultValue = "80") int limit,
            @RequestParam(required = false) Integer userId) {
        return Result.ok().put("data", adminDashboardService.learningTracesForOps(userId, limit));
    }

    /** Node 画像库 user_graph_portrait 活跃记录摘要（与 Node 服务共用库时有效） */
    @GetMapping("graphPortraits")
    public Result graphPortraits(@RequestParam(defaultValue = "80") int limit) {
        return Result.ok().put("data", adminDashboardService.graphPortraitRows(limit));
    }
}
