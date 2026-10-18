package com.course.c202312010708.coursedesign.model;


import lombok.Data;

@Data
public class UserPortrait {
    private int portrait_id;
    private int user_id;
    private int ability_score;
    private String personality_trait;
    private String development_suggestion;
    private String comprehensive_analysis;

}
