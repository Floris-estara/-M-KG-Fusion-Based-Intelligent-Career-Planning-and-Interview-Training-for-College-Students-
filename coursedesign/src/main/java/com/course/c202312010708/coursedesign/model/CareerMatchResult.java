package com.course.c202312010708.coursedesign.model;


import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;


@Data  // Lombok注解，自动生成getter/setter/toString
public class CareerMatchResult {
    private Integer matchId;       // 匹配ID（对应表中match_id）
    private Integer userId;        // 用户ID（对应表中user_id）
    private String top1Job;        // 匹配职业（对应表中top1_job）
    private BigDecimal matchScore; // 匹配分数（对应表中match_score）
    private String top2Job;        // 第2职业（对应表中top2_job）
    private BigDecimal top2Score;  // 第2职业分数（对应表中top2_score）
    private Date matchTime;        // 匹配时间（对应表中match_time）
    private Integer isFavorite;    // 是否收藏 0否1是

    // 关联差距分析（1对1嵌套，用于关联查询）
    private CareerGapAnalysis careerGapAnalysis;
}
