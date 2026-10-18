package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.util.List;
import java.util.Set;

@Data
public class PathNode {
    private Integer skillId;
    private String skillName;
    private String description;
    private String category;
    private String proficiency;
    private Double priority;
    private Boolean isWeakPoint;
    private Set<String> weakDimensions;
    private Double rlRewardScore;
    private List<Resource> resources;

    public PathNode() {}

    public PathNode(Integer skillId, String skillName, String description, String category,
                    String proficiency, Double priority, Boolean isWeakPoint,
                    Set<String> weakDimensions, Double rlRewardScore, List<Resource> resources) {
        this.skillId = skillId;
        this.skillName = skillName;
        this.description = description;
        this.category = category;
        this.proficiency = proficiency;
        this.priority = priority;
        this.isWeakPoint = isWeakPoint;
        this.weakDimensions = weakDimensions;
        this.rlRewardScore = rlRewardScore;
        this.resources = resources;
    }
}
