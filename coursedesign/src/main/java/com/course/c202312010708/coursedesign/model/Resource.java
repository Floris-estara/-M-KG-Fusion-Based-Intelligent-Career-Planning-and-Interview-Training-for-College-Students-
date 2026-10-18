package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.util.Date;


@Data
public class Resource {
    private int id;
    private String resource_name;
    private String resource_type;
    private String description;
    private String cover_url;
    private String resource_url;
    private int upload_user_id;
    private int status; //0=待审核,1=已通过,2=已驳回,3=已下架
    private String validity_start;
    private String validity_end;

    private ResourceSkill resource_skill;
    private Skill skill;

}
