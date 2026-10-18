package com.course.c202312010708.coursedesign.constants;

/**
 * 写入 user_career_event.event_type 的取值，便于检索与对账。
 */
public final class CareerTimelineEventType {

    private CareerTimelineEventType() {
    }

    /** 初步画像 + 图谱 init-basic 成功 */
    public static final String INITIAL_PORTRAIT = "INITIAL_PORTRAIT";
    /** AI 深度测评会话创建 */
    public static final String AI_ASSESSMENT_INIT = "AI_ASSESSMENT_INIT";
    /** AI 深度测评报告已生成 */
    public static final String AI_ASSESSMENT_REPORT = "AI_ASSESSMENT_REPORT";
    /** 模拟面试报告已生成 */
    public static final String MOCK_INTERVIEW_REPORT = "MOCK_INTERVIEW_REPORT";
    /** 学习轨迹记录（与 learning_trace 对应） */
    public static final String LEARNING_TRACE = "LEARNING_TRACE";
}
