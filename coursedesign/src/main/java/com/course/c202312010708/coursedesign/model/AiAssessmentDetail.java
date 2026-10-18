package com.course.c202312010708.coursedesign.model;

import lombok.Data;

import java.util.Date;

@Data
public class AiAssessmentDetail {
    private Long id;
    private Long assessment_id;          // 关联测评ID
    private String session_id;           // AI会话ID
    private String dialogue_history;     // 对话历史（JSON格式，含初测结果）
    private String ai_model;             // AI模型
    private Integer token_usage;         // token消耗量
    private Date created_at;

    // ===== 动态测评会话状态（JSON存储）=====
    // session_state 字段存储以下结构：
    // {
    //   "dimension_scores": {             // 当前8维累计得分
    //     "直观性展示": [80, 75, 85],     // 每次得分的数组
    //     "功能性": [70, 80],
    //     "使用价值导向": [60],
    //     "经济性": [],
    //     "工作过程导向": [75, 70],
    //     "社会接受度": [],
    //     "环保性": [],
    //     "创造性": [65]
    //   },
    //   "covered_dimensions": ["直观性展示","功能性","工作过程导向"],  // 已覆盖维度
    //   "weak_dimensions": ["社会接受度","环保性"],                    // 弱项维度
    //   "current_difficulty": 2,          // 当前难度 1=KF 2=KP 3=KC
    //   "question_count": 5,              // 已出题数量
    //   "stability_check": {              // 稳定性检测
    //     "直观性展示": true,
    //     "功能性": false
    //   },
    //   "comet_level": "过程性能力",       // 当前判定的COMET能力层次
    //   "should_end": false               // 是否应该结束测评
    // }
    private String session_state;        // 会话状态JSON
}
