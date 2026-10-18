package com.course.c202312010708.coursedesign.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class UnifiedDecisionLog {
    private Integer id;
    private Integer userId;
    private Integer featureSnapshotId;
    private String decisionVersion;
    private String careerType;
    private BigDecimal ahpMatchScore;
    private String recommendedTopSkill;
    private BigDecimal baseReward;
    private BigDecimal enhancedReward;
    private String policyArm;
    private BigDecimal policyReward;
    private BigDecimal observedReward;
    private Integer feedbackApplied;
    private String decisionJson;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createdAt;
}
