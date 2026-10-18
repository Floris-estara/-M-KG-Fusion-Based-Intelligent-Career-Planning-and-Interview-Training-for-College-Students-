package com.course.c202312010708.coursedesign.service;

import java.util.Map;

/**
 * 用户个人数据统计服务（用于数据可视化）
 */
public interface UserStatsService {
    /**
     * 获取用户仪表盘统计数据：技能、学习、面试
     * @param userId 用户ID
     * @return 包含 interviewStats, learnStats, careerStats, skillRadar 等
     */
    Map<String, Object> getDashboardStats(Integer userId);
}
