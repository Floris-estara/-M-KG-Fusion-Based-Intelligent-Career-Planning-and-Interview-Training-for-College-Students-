package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.util.List;


@Data
public class UserCareer {
    private Integer match_id;
    private Integer career_id;
    private Integer user_id;
    private Integer match_score;
    private String match_dimension;
    private String match_basis;
    private String recommend_reason;
    private Integer recommend_priority; // 改为Integer类型
    private Integer is_favorite;
    private String create_time;
    private String update_time;
    private Career career;
    private List<SkillGap> skillGap;
    private List<ReviewQuestion> questions;

    // 默认构造器
    public UserCareer() {}

    @Override
    public String toString() {
        return "UserCareer{" +
                "match_id=" + match_id +
                ", career_id=" + career_id +
                ", user_id=" + user_id +
                ", match_score=" + match_score +
                ", match_dimension='" + match_dimension + '\'' +
                ", match_basis='" + match_basis + '\'' +
                ", recommend_reason='" + recommend_reason + '\'' +
                ", recommend_priority=" + recommend_priority +
                ", is_favorite=" + is_favorite +
                ", create_time='" + create_time + '\'' +
                ", update_time='" + update_time + '\'' +
                '}';
    }
}
