package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.LearningTrace;

import java.util.List;

public interface LearningTraceService {
    int addTrace(LearningTrace trace);

    List<LearningTrace> getByUserId(Integer userId);

    List<LearningTrace> getRecentByPlanId(Integer planId, Integer limit);
}
