package com.course.c202312010708.coursedesign.model;

import lombok.Data;

@Data
public class Career {
    private int id;
    private String career_name;
    private String industry;
    private String description;
    private String salary_range;
    private String demand_trend;

    //关联技能
    private Skill skill;
    private CareerSkill careerSkill;

}
