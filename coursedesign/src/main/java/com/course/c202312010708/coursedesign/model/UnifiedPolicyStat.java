package com.course.c202312010708.coursedesign.model;

import lombok.Data;

@Data
public class UnifiedPolicyStat {
    private Integer id;
    private String policyArm;
    private Integer pullCount;
    private Double avgReward;
}
