package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.InterviewReport;
import com.course.c202312010708.coursedesign.model.SimulationInterview;
import com.course.c202312010708.coursedesign.vo.InterviewVO;
import com.github.pagehelper.PageInfo;

import java.util.List;
import java.util.Map;

public interface InterviewService {

    SimulationInterview createInterviewWithQuestions(Integer userId, String interviewType);

    boolean submitQuestionAnswer(Integer interviewId, Integer questionId, String answer, Integer score);

    InterviewReport generateInterviewReport(Integer interviewId);

    List<InterviewVO> getInterviewsByUserId(Integer userId);

    InterviewVO getInterviewById(Integer interviewId);

    PageInfo<SimulationInterview> getInterviewsByPage(int pageNum, int pageSize, String interviewer, String status);

    boolean updateInterview(SimulationInterview interview);

    boolean deleteInterview(Integer interviewId);

    boolean batchDeleteInterviews(List<Integer> interviewIds);

    Map<String, Integer> getInterviewStats();
}