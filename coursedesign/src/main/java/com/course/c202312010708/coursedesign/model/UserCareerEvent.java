package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.util.Date;

@Data
public class UserCareerEvent {
    private Long id;
    private Integer user_id;
    private String event_type;
    private String ref_type;
    private String ref_id;
    private String payload_json;
    private Date created_at;
}
