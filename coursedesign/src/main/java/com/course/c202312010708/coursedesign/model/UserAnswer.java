package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserAnswer {
    private String id;                // 答案ID
    private String sessionId;         // 会话ID
    private String questionId;        // 问题ID
    private String userId;            // 用户ID
    private String selectedOption;    // 选择的选项
    private String customAnswer;      // 补充回答
    private LocalDateTime answerTime; // 回答时间
    private LocalDateTime createdAt;  // 创建时间
    private LocalDateTime updatedAt;  // 更新时间
}