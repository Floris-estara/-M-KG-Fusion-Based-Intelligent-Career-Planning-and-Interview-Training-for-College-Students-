package com.course.c202312010708.coursedesign.model;


import lombok.Data;

@Data
public class AiAssessmentRequest {
    private Integer user_id;           // 用户ID
    private String user_answer;        // 用户答案（提交时用）
    private Long assessment_id;        // 测评ID（提交时用）
}
