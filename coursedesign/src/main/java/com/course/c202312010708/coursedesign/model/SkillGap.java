package com.course.c202312010708.coursedesign.model;

import lombok.Data;

@Data
public class SkillGap {
    int gap_id;
    int match_id;
    int gap_level;
    String hard_skill_gap;
    String required_course;
    String soft_skill_gap;
    String required_certificate;
    String gap_report_url;
    String analysis_time;
    String update_time;
}
