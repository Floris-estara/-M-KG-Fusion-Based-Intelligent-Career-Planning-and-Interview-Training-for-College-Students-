package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.mapper.LearningTraceMapper;
import com.course.c202312010708.coursedesign.model.LearningTrace;
import com.course.c202312010708.coursedesign.service.LearningTraceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LearningTraceServiceImpl implements LearningTraceService {

    @Autowired
    private LearningTraceMapper learningTraceMapper;

    @Override
    public int addTrace(LearningTrace trace) {
        return learningTraceMapper.insertTrace(trace);
    }

    @Override
    public List<LearningTrace> getByUserId(Integer userId) {
        return learningTraceMapper.selectByUserId(userId);
    }

    @Override
    public List<LearningTrace> getRecentByPlanId(Integer planId, Integer limit) {
        int safeLimit = (limit == null || limit <= 0) ? 20 : limit;
        return learningTraceMapper.selectRecentByPlanId(planId, safeLimit);
    }
}
