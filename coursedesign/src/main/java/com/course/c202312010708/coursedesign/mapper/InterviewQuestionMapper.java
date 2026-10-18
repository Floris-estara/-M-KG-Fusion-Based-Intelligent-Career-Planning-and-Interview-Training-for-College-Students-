package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.InterviewQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface InterviewQuestionMapper {
    void insert(InterviewQuestion question);
    void batchInsert(@Param("list") List<InterviewQuestion> questions);
    InterviewQuestion selectById(Integer id);
    List<InterviewQuestion> selectByInterviewId(Integer interviewId);
    int updateById(InterviewQuestion question);
    int deleteByInterviewId(Integer interviewId); // 按面试ID删除所有问题

}