package com.course.c202312010708.coursedesign.model;

import lombok.Data;

@Data
public class UserDetail {
    private int id;
    private int u_id;
    private String role_type;
    private String education_background;
    private String internship_experience;
    private String professional_cert;
    private String industry_preference;
}
