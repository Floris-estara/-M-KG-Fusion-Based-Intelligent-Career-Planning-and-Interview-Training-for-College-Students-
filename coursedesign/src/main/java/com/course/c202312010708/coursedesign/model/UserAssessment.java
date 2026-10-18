package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.util.Date;

@Data
public class UserAssessment {
    private Long id;  // 改成Long，与数据库一致
    private Integer user_id;
    private String assessment_type;
    private Date start_time;
    private Date end_time;
    private String assessment_status;
    private Long assessment_report_id;  // 新增
    private String device_type;
    private String ip_address;
    private String create_by;  // 新增
    private Date create_time;
    private Date update_time;

    // 以下是AI测评特有字段
    private String session_id;  // 新增
    private Integer current_question;  // 新增
    private Integer total_questions;  // 新增
    private String ai_model;  // 新增

    // 关联对象
    private User user;
    private AssessmentReport assessmentReport;

}