package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class InterviewQuestion {
    private Integer id;
    private Integer interviewId;

    // 问题基本信息
    private String questionType; // 开放题/选择题/判断题/情景题
    private String category; // 技术能力/沟通能力/逻辑思维/专业知识/经验项目
    private String difficulty; // 简单/中等/困难
    private String question; // 题目内容
    private String questionContext; // 题目背景/情景
    private String[] options; // 选择题选项（JSON格式）
    private String correctAnswer; // 参考答案
    private Integer timeLimit; // 答题时间限制（秒）
    private Integer sortOrder; // 题目序号

    // 用户回答信息
    private String answer; // 用户回答
    private String answerType; // 文字/语音/视频
    private LocalDateTime answerTime; // 答题时间
    private Integer answerDuration; // 答题用时（秒）
    private Integer attemptCount; // 尝试次数

    // 评分信息
    private Integer score; // 得分
    private Integer maxScore; // 满分
    private Double accuracy; // 准确率
    private String comment; // 评语
    private String evaluationCriteria; // 评分标准

    // AI分析和建议
    private String aiAnalysis; // AI深度分析
    private String aiSuggestion; // AI改进建议
    private String aiKeywords; // 关键词提取（JSON格式）
    private Double aiConfidence; // AI评估置信度
    private String[] aiStrengths; // 优势点（JSON格式）
    private String[] aiWeaknesses; // 不足点（JSON格式）

    // 面试官反馈
    private String interviewerFeedback; // 面试官反馈
    private Integer interviewerScore; // 面试官评分
    private String interviewerNotes; // 面试官备注

    // 系统信息
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Boolean isRequired; // 是否必答
    private String questionSource; // 题目来源
    private String tags; // 标签（逗号分隔）
}
