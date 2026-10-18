package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QuestionOption {
    private String id;            // 选项ID
    private String questionId;    // 问题ID
    private String optionKey;     // 选项键: A,B,C,D
    private String optionText;    // 选项文本
    private Integer scoreValue;   // 分值
    private Integer sortOrder;    // 排序
    private LocalDateTime createdAt;
}