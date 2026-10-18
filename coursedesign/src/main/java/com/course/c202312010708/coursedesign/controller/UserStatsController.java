package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.service.UserStatsService;
import com.course.c202312010708.coursedesign.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@CrossOrigin
@RestController
@RequestMapping("user/stats")
public class UserStatsController {

    @Autowired
    private UserStatsService userStatsService;

    /**
     * 获取用户个人数据可视化所需的统计数据
     * GET /user/stats/dashboard?userId=xxx
     */
    @GetMapping("dashboard")
    public Result getDashboardStats(@RequestParam Integer userId) {
        if (userId == null) {
            return Result.error("用户ID不能为空");
        }
        return Result.ok().put("data", userStatsService.getDashboardStats(userId));
    }
}
