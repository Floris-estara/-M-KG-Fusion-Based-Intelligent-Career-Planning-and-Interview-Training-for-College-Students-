package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReviewQuestion {
    private String id;                // 问题ID
    private String sessionId;         // 会话ID
    private Integer questionNumber;   // 问题序号
    private String questionText;      // 问题内容
    private String dimension;         // 所属维度
    private Boolean aiGenerated;      // 是否AI生成
    private LocalDateTime createdAt;  // 创建时间

    // 选项列表
    private List<QuestionOption> options;
}