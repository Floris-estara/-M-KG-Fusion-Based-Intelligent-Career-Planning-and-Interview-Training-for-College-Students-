package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.util.Date;

@Data
public class AssessmentReport {
    private Long report_id;                    // bigint
    private Long assessment_id;                // bigint
    private Integer user_id;                   // int
    private Integer user_feedback;             // tinyint
    private String report_title;

    // 直接使用String存储JSON
    private String personality_score;          // JSON字符串
    private String interest_score;             // JSON字符串
    private String skill_score;                // JSON字符串

    private String values_summary;
    private String career_recommendation;
    private String ai_interpretation;
    private Date report_generate_time;
    private Integer download_count;
    private Date create_time;
    private Date update_time;


}