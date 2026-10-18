package com.course.c202312010708.coursedesign.model;

import lombok.Data;

/**
 * 面试题库（来自 CS-Interview-Knowledge-Map 抽取）
 */
@Data
public class InterviewQuestionBank {
    private Integer id;
    private String category;
    private String difficulty;
    private String question;
    private String answer;
    private String tags;
    private String source;
}
