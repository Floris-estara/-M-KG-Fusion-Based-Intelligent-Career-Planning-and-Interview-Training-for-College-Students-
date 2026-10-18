package com.course.c202312010708.coursedesign.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class UnifiedFeatureSnapshot {
    private Integer id;
    private Integer userId;
    private String careerName;
    private String dimScoresJson;
    private String assessmentText;
    private String abilityTagsJson;
    private Integer traceCount;
    private String modelProvider;
    private String modelName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createdAt;
}
