package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.util.Date;

@Data
public class UserCareerSnapshot {
    private Integer user_id;
    private String snapshot_json;
    private String schema_version;
    private Date created_at;
    private Date updated_at;
}
