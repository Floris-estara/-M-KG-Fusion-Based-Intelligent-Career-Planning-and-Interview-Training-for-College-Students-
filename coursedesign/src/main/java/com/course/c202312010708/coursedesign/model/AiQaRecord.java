package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.util.Date;

@Data
public class AiQaRecord {
    private Long id;
    private Long assessment_id;          // 关联测评ID
    private Integer question_sequence;   // 问题序号
    private String ai_question;          // AI生成的问题
    private String user_answer;          // 用户回答
    private String question_dimension;   // 问题维度（COMET 8项指标之一）
    private Integer difficulty_level;    // 难度等级 1=基础(KF) 2=过程(KP) 3=设计(KC)
    private String dimension_scores;     // AI对本题8维评分JSON {"直观性":80,"功能性":75,...}
    private Integer answer_time_seconds; // 用户答题耗时（秒）
    private String ai_evaluation;        // AI对本题答案的简短评价
    private Date created_at;
}
