package com.course.c202312010708.coursedesign.model;

import lombok.Data;

@Data
public class LearnDetail {
    int id;
    int plan_id;
    String module_name;
    String task_name;
    int task_type;
    int skill_id;
    int resource_id;
    String estimated_hours;
    int scheduled_month;
    int scheduled_week;
    String actual_complete_time;
    int score;
    int status;
    int progress_contribution;
    String notes;
    String created_at;
    String updated_at;

    String last_learn_time;
    String learn_duration;

    Skill skill;



}
