package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.util.Date;

@Data
public class LearningPath {
    private Integer pathId;
    private Integer userId;
    private Integer careerId;
    private String careerName;
    private Integer skillId;
    private String skillName;
    private Double priority;
    private Boolean isWeakPoint;
    private String weakDimensions;
    private Double rlRewardScore;
    private Integer completionStatus; // 0-未开始, 1-进行中, 2-已完成
    private Integer professionScore;
    private Integer communicationScore;
    private Integer learningScore;
    private Integer pressureScore;
    private Integer logicScore;
    private String interviewFeedback;
    private String reviewFeedback;
    private Date createTime;
    private Date updateTime;
    private Date lastAdjustTime;

    public LearningPath() {}
}
