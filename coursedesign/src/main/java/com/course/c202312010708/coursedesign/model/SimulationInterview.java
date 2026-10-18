package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SimulationInterview {
    private Integer id;
    private Integer userId;

    // 面试基本信息
    private String interviewType; // 技术/HR/产品/运营/设计/综合
    private String difficulty; // 初级/中级/高级/专家级
    private Integer duration; // 面试时长（分钟）
    private String targetPosition; // 目标职位
    private String targetCompany; // 目标公司类型
    private String industry; // 行业领域

    // 面试过程信息
    private LocalDateTime interviewDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String interviewer; // AI面试官类型
    private String status; // 未开始/进行中/已完成/已暂停/已取消
    private Integer currentQuestionIndex; // 当前问题索引
    private Integer totalQuestions; // 总问题数

    // 面试评分
    private Integer totalScore; // 总分
    private Double averageScore; // 平均分
    private Integer technicalScore; // 技术得分
    private Integer communicationScore; // 沟通得分
    private Integer logicScore; // 逻辑得分
    private Integer expressionScore; // 表达得分
    private Integer attitudeScore; // 态度得分

    // 面试反馈
    private String overallFeedback; // 总体反馈
    private String strengths; // 优势分析
    private String weaknesses; // 不足分析
    private String suggestions; // 改进建议
    private String aiAnalysis; // AI深度分析

    // 系统字段
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String createdBy; // 创建者
    private Boolean isPublic; // 是否公开
    private Integer viewCount; // 查看次数

    // 面试配置
    private String questionBank; // 题库类型
    private Boolean enableRecording; // 是否启用录音
    private Boolean enableVideo; // 是否启用视频
    private String language; // 面试语言
    private Integer timeLimit; // 时间限制（分钟）

    // 统计信息
    private Integer pauseCount; // 暂停次数
    private Integer hintCount; // 提示使用次数
    private Long totalDuration; // 实际用时（秒）
}