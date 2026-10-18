package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReviewSession {
    private String id;                    // 会话ID
    private String userId;                // 用户ID
    private String sessionCode;          // 会话编号
    private String title;                // 会话标题
    private String status;               // 状态: active, completed, cancelled
    private Integer totalQuestions;      // 总问题数
    private Integer completedQuestions;  // 已完成问题数
    private String aiModel;              // AI模型
    private String analysisResult;       // AI分析结果
    private LocalDateTime  startTime;     // 开始时间
    private LocalDateTime  endTime;       // 结束时间
    private LocalDateTime  createdAt;     // 创建时间
    private LocalDateTime updatedAt;     // 更新时间

    // 关联的问题列表
    private List<ReviewQuestion> questions;
}
