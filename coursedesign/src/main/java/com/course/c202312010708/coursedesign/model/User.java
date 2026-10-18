package com.course.c202312010708.coursedesign.model;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;


@Data
public class User {
    @JsonProperty("user_id")
    private int user_id;
    private String username;
    private String email;
    private int age;
    private String avatar;
    private Date created_at;
    @JsonIgnore
    private String password;
    private String role;
    private Integer status; // 1: 正常, 0: 禁用
    private UserPortrait portrait;
    private UserDetail  detail;
    private List<UserAssessment> userAssessment;
    private List<UserCareer> userCareer;

    private AssessmentReport  assessmentReport;
    private List<LearnPlan> learn_plan;

    private Career career;
    private Skill skill;
    private LearnDetail learn_detail;


}
