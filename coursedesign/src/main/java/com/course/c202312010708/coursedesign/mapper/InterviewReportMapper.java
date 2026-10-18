package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.InterviewReport;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InterviewReportMapper {
    void insert(InterviewReport report);
    InterviewReport selectById(Integer id);
    InterviewReport selectByInterviewId(Integer interviewId);
    int deleteByInterviewId(Integer interviewId); // 按面试ID删除报告
}