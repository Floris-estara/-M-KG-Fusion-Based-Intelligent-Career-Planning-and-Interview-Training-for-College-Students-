package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.UserCareerEvent;
import com.course.c202312010708.coursedesign.model.UserCareerSnapshot;

import java.util.List;
import java.util.Map;

/**
 * 用户职业快照 + 事件时间线（与各业务表并行，便于汇总展示与演进）。
 */
public interface UserCareerTimelineService {

    UserCareerSnapshot getSnapshot(Integer userId);

    List<UserCareerEvent> listRecentEvents(Integer userId, int limit);

    void onInitialPortraitSaved(Integer userId, Map<String, Object> initBasicData);

    void onAiAssessmentInit(Integer userId, Long assessmentId, String sessionId);

    void onAiAssessmentReport(Integer userId, Long assessmentId, Long reportId, Map<String, Object> reportSummary);

    void onMockInterviewReport(Integer userId, Integer interviewId, Map<String, Object> summary);

    void onLearningTrace(Integer userId, Integer planId, String eventType, Integer progress, String taskTitle);
}
