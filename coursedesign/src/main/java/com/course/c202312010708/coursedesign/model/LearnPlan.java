package com.course.c202312010708.coursedesign.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;
import java.util.List;

@Data
public class LearnPlan {


    private Integer id; // 主键（必须传递，用于定位更新数据）
    private Integer user_id;
    private Integer career_id;
    private String plan_name;

    // 日期字段：支持前端传递指定格式，不传则保持原样
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") // 表单提交适配
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") // JSON提交适配
    private Date start_time;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date end_time;

    private Integer progress;
    private Integer status;

    @JsonIgnore // 忽略前端传递的创建时间（不允许更新）
    private Date created_at;

    @JsonIgnore // 忽略前端传递的更新时间（后端自动生成）
    private Date updated_at;

    private User user;
    private Career career;

    private List<LearnDetail> learn_detail;
    private Skill skill;

}
