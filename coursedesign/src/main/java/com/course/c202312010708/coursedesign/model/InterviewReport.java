package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class InterviewReport {
    private Integer id;
    private Integer interviewId;

    // 总体评分
    private Integer totalScore;
    private Double averageScore;
    private Integer maxScore;
    private String gradeLevel; // S/A/B/C/D等级
    private String performanceLevel; // 优秀/良好/一般/需改进

    // 详细评分
    private Integer technicalScore; // 技术能力得分
    private Integer communicationScore; // 沟通表达得分
    private Integer logicalScore; // 逻辑思维得分
    private Integer professionalScore; // 专业知识得分
    private Integer attitudeScore; // 面试态度得分
    private Integer potentialScore; // 发展潜力得分

    // 能力分析
    private String strengthAnalysis; // 优势分析
    private String weaknessAnalysis; // 不足分析
    private String skillGaps; // 技能差距分析
    private String improvementPlan; // 改进计划建议
    private String careerRecommendation; // 职业发展建议

    // 详细反馈
    private String conclusion; // 总体结论
    private String suggestion; // 改进建议
    private String aiDetailedAnalysis; // AI深度分析
    private String personalityAnalysis; // 性格特质分析
    private String stressResponse; // 压力应对分析
    private String problemSolving; // 问题解决能力分析

    // 竞争力分析
    private String competitiveAdvantages; // 竞争优势
    private String areasForImprovement; // 需改进领域
    private String marketFit; // 市场匹配度
    private String salaryExpectation; // 薪资期望建议
    private String careerPath; // 职业发展路径

    // 面试表现统计
    private Integer totalQuestions; // 总题数
    private Integer answeredQuestions; // 已答题数
    private Integer correctAnswers; // 正确答题数
    private Double answerAccuracy; // 答题准确率
    private Integer averageResponseTime; // 平均答题时间
    private Long totalDuration; // 总用时

    // 报告生成信息
    private LocalDateTime reportTime;
    private LocalDateTime updateTime;
    private String generatedBy; // 生成者（AI系统）
    private String reportVersion; // 报告版本
    private Double confidenceScore; // 评估置信度

    // 对比分析
    private String industryBenchmark; // 行业基准对比
    private String peerComparison; // 同行对比
    private String historicalTrend; // 历史趋势
    private String improvementRate; // 改进幅度

    // 学习建议
    private String recommendedCourses; // 推荐课程
    private String recommendedSkills; // 推荐技能
    private String readingList; // 推荐书单
    private String practiceProjects; // 实践项目建议

    // 报告状态
    private String status; // 草稿/已发布/已归档
    private Boolean isShared; // 是否已分享
    private Integer viewCount; // 查看次数
    private Integer downloadCount; // 下载次数
}