package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.constants.CareerTimelineEventType;
import com.course.c202312010708.coursedesign.mapper.UserCareerEventMapper;
import com.course.c202312010708.coursedesign.mapper.UserCareerSnapshotMapper;
import com.course.c202312010708.coursedesign.model.UserCareerEvent;
import com.course.c202312010708.coursedesign.model.UserCareerSnapshot;
import com.course.c202312010708.coursedesign.service.UserCareerTimelineService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class UserCareerTimelineServiceImpl implements UserCareerTimelineService {

    private static final String SCHEMA_VERSION = "v1";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private UserCareerSnapshotMapper snapshotMapper;

    @Autowired
    private UserCareerEventMapper eventMapper;

    @Override
    public UserCareerSnapshot getSnapshot(Integer userId) {
        if (userId == null) {
            return null;
        }
        return snapshotMapper.selectByUserId(userId);
    }

    @Override
    public List<UserCareerEvent> listRecentEvents(Integer userId, int limit) {
        if (userId == null) {
            return List.of();
        }
        int n = Math.min(Math.max(limit, 1), 200);
        return eventMapper.listByUserId(userId, n);
    }

    @Override
    public void onInitialPortraitSaved(Integer userId, Map<String, Object> initBasicData) {
        if (userId == null || initBasicData == null) {
            return;
        }
        try {
            Map<String, Object> patch = new LinkedHashMap<>();
            patch.put("initialPortraitAt", Instant.now().toString());
            Object ip = initBasicData.get("initialPortrait");
            if (ip instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> m = (Map<String, Object>) ip;
                patch.put("initialPortrait", m);
            }
            Object gs = initBasicData.get("userGraphSnapshot");
            if (gs instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> m = (Map<String, Object>) gs;
                patch.put("userGraphSnapshot", m);
            }
            mergeSnapshot(userId, patch);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("hasInitialPortrait", ip != null);
            payload.put("hasUserGraphSnapshot", gs != null);
            appendEvent(userId, CareerTimelineEventType.INITIAL_PORTRAIT, "user", String.valueOf(userId), payload);
        } catch (Exception e) {
            log.warn("职业时间线：初步画像落库失败 userId={}", userId, e);
        }
    }

    @Override
    public void onAiAssessmentInit(Integer userId, Long assessmentId, String sessionId) {
        if (userId == null || assessmentId == null) {
            return;
        }
        try {
            Map<String, Object> patch = new LinkedHashMap<>();
            patch.put("lastAssessmentId", assessmentId);
            patch.put("lastAssessmentSessionId", sessionId);
            patch.put("lastAssessmentStartedAt", Instant.now().toString());
            mergeSnapshot(userId, patch);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("assessmentId", assessmentId);
            payload.put("sessionId", sessionId);
            appendEvent(userId, CareerTimelineEventType.AI_ASSESSMENT_INIT, "assessment", String.valueOf(assessmentId), payload);
        } catch (Exception e) {
            log.warn("职业时间线：测评初始化事件失败 userId={}", userId, e);
        }
    }

    @Override
    public void onAiAssessmentReport(Integer userId, Long assessmentId, Long reportId, Map<String, Object> reportSummary) {
        if (userId == null) {
            return;
        }
        try {
            Map<String, Object> patch = new LinkedHashMap<>();
            patch.put("lastAssessmentReportId", reportId);
            patch.put("lastAssessmentId", assessmentId);
            patch.put("lastAssessmentReportAt", Instant.now().toString());
            if (reportSummary != null && !reportSummary.isEmpty()) {
                patch.put("lastAssessmentSummary", reportSummary);
            }
            mergeSnapshot(userId, patch);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("assessmentId", assessmentId);
            payload.put("reportId", reportId);
            if (reportSummary != null) {
                payload.putAll(reportSummary);
            }
            String ref = reportId != null ? String.valueOf(reportId) : (assessmentId != null ? String.valueOf(assessmentId) : "");
            appendEvent(userId, CareerTimelineEventType.AI_ASSESSMENT_REPORT, "report", ref, payload);
        } catch (Exception e) {
            log.warn("职业时间线：测评报告事件失败 userId={}", userId, e);
        }
    }

    @Override
    public void onMockInterviewReport(Integer userId, Integer interviewId, Map<String, Object> summary) {
        if (userId == null) {
            return;
        }
        try {
            Map<String, Object> patch = new LinkedHashMap<>();
            patch.put("lastInterviewId", interviewId);
            patch.put("lastInterviewAt", Instant.now().toString());
            if (summary != null) {
                if (summary.containsKey("totalScore")) {
                    patch.put("lastInterviewScore", summary.get("totalScore"));
                }
                patch.put("lastInterviewSummary", summary);
            }
            mergeSnapshot(userId, patch);

            Map<String, Object> payload = summary != null ? new LinkedHashMap<>(summary) : new LinkedHashMap<>();
            payload.put("interviewId", interviewId);
            appendEvent(userId, CareerTimelineEventType.MOCK_INTERVIEW_REPORT, "interview",
                    interviewId != null ? String.valueOf(interviewId) : "", payload);
        } catch (Exception e) {
            log.warn("职业时间线：模拟面试事件失败 userId={}", userId, e);
        }
    }

    @Override
    public void onLearningTrace(Integer userId, Integer planId, String eventType, Integer progress, String taskTitle) {
        if (userId == null) {
            return;
        }
        try {
            Map<String, Object> patch = new LinkedHashMap<>();
            patch.put("lastLearningPlanId", planId);
            patch.put("lastLearningProgress", progress);
            patch.put("lastLearningEventType", eventType);
            patch.put("lastLearningTaskTitle", taskTitle);
            patch.put("lastLearningAt", Instant.now().toString());
            mergeSnapshot(userId, patch);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("planId", planId);
            payload.put("eventType", eventType);
            payload.put("progress", progress);
            payload.put("taskTitle", taskTitle);
            appendEvent(userId, CareerTimelineEventType.LEARNING_TRACE, "plan", planId != null ? String.valueOf(planId) : "", payload);
        } catch (Exception e) {
            log.warn("职业时间线：学习轨迹事件失败 userId={}", userId, e);
        }
    }

    @SuppressWarnings("unchecked")
    private void mergeSnapshot(Integer userId, Map<String, Object> patch) throws Exception {
        UserCareerSnapshot existing = snapshotMapper.selectByUserId(userId);
        Map<String, Object> root = new LinkedHashMap<>();
        if (existing != null && existing.getSnapshot_json() != null && !existing.getSnapshot_json().isEmpty()) {
            root = objectMapper.readValue(existing.getSnapshot_json(), new TypeReference<Map<String, Object>>() {
            });
        }
        root.putAll(patch);
        root.put("snapshotMergedAt", Instant.now().toString());
        String json = objectMapper.writeValueAsString(root);
        snapshotMapper.upsert(userId, json, SCHEMA_VERSION);
    }

    private void appendEvent(Integer userId, String eventType, String refType, String refId, Map<String, Object> payload) throws Exception {
        UserCareerEvent row = new UserCareerEvent();
        row.setUser_id(userId);
        row.setEvent_type(eventType);
        row.setRef_type(refType);
        row.setRef_id(refId);
        row.setPayload_json(objectMapper.writeValueAsString(payload));
        eventMapper.insert(row);
    }
}
