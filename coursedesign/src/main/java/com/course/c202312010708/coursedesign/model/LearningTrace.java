package com.course.c202312010708.coursedesign.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class LearningTrace {
    private Integer id;
    private Integer userId;
    private Integer planId;
    private Integer decisionLogId;
    private String decisionVersion;
    private String taskTitle;
    private String eventType;
    private Integer progress;
    private Integer status;
    private String resourceUrl;
    private String metaJson;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createdAt;
}
